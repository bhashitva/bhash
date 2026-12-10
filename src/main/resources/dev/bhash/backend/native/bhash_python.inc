/* SPDX-License-Identifier: Apache-2.0 */
#include "bhash_python_bootstrap.h"
#ifdef _WIN32
#include <bcrypt.h>
typedef wchar_t py_char;
#define PY_TEXT(x) L##x
#define py_length wcslen
#define py_env(x) _wgetenv(L##x)
#else
#include <fcntl.h>
#include <poll.h>
#include <signal.h>
#include <spawn.h>
#include <sys/socket.h>
#include <sys/wait.h>
#ifdef __APPLE__
#include <mach-o/dyld.h>
#endif
extern char **environ;
typedef char py_char;
#define PY_TEXT(x) x
#define py_length strlen
#define py_env(x) getenv(x)
#endif
#define PY_PATH 32768
#define PY_JSON_LIMIT (4u * 1024u * 1024u)
#define PY_BINARY_LIMIT (8u * 1024u * 1024u)

static int py_separator(py_char c) {
#ifdef _WIN32
    return c=='/' || c=='\\';
#else
    return c=='/';
#endif
}

static int py_absolute(const py_char *p) {
#ifdef _WIN32
    return (p[0] && p[1]==':' && py_separator(p[2]))
        || (py_separator(p[0]) && py_separator(p[1]));
#else
    return p[0]=='/';
#endif
}

static int py_file(const py_char *path) {
#ifdef _WIN32
    DWORD flags=GetFileAttributesW(path);
    return flags!=INVALID_FILE_ATTRIBUTES && !(flags & FILE_ATTRIBUTE_DIRECTORY);
#else
    struct stat info;
    return stat(path,&info)==0 && S_ISREG(info.st_mode);
#endif
}

static int py_application(py_char *path) {
#ifdef _WIN32
    DWORD size=GetModuleFileNameW(NULL,path,PY_PATH);
    return size>0 && size<PY_PATH;
#elif defined(__APPLE__)
    uint32_t size=PY_PATH;
    return _NSGetExecutablePath(path,&size)==0;
#else
    ssize_t n=readlink("/proc/self/exe",path,PY_PATH-1);
    if(n<1 || n>=PY_PATH-1)return 0;
    path[n]=0;
    return 1;
#endif
}

static int py_join(py_char *path, const py_char *directory, size_t n, const py_char *suffix) {
    size_t m=py_length(suffix);
    if(n+m>=PY_PATH)return 0;
    memcpy(path,directory,n*sizeof *path);
    memcpy(path+n,suffix,(m+1)*sizeof *path);
    return 1;
}

static int py_receipt_equal(void *actual,void *expected) {
    bh_object *expected_object=expected?find_object(expected):NULL;
    if(!expected_object || expected_object->type!=&collection_type)
        return collection_same(BH_ANY,pointer_bits(actual),pointer_bits(expected));
    bh_object *actual_object=actual?find_object(actual):NULL;
    if(!actual_object || actual_object->type!=&collection_type)return 0;
    bh_collection *left=actual,*right=expected;
    if(left->info->kind!=BH_MAP || right->info->kind!=BH_MAP || left->size!=right->size)return 0;
    for(uint64_t i=0;i<right->size;++i){
        uint64_t key=right->data[i*4];
        uint64_t slot=map_find(left,key,collection_hash(BH_TEXT,key));
        if(slot==UINT64_MAX || !py_receipt_equal(bits_pointer(left->data[slot*4+1]),bits_pointer(right->data[i*4+1])))return 0;
    }
    return 1;
}

/* Validate the project receipt before executing its selected interpreter. */
static int py_ready(const py_char *path,const void *location) {
    unsigned char bytes[65537];
#ifdef _WIN32
    HANDLE marker=CreateFileW(path,GENERIC_READ,FILE_SHARE_READ,NULL,OPEN_EXISTING,
                              FILE_FLAG_OPEN_REPARSE_POINT,NULL);
    if(marker==INVALID_HANDLE_VALUE)return 0;
    BY_HANDLE_FILE_INFORMATION info;
    DWORD count=0;
    int ok=GetFileInformationByHandle(marker,&info)
        && !(info.dwFileAttributes & (FILE_ATTRIBUTE_DIRECTORY|FILE_ATTRIBUTE_REPARSE_POINT))
        && ReadFile(marker,bytes,sizeof bytes,&count,NULL);
    CloseHandle(marker);
    if(!ok)return 0;
#else
    int descriptor=open(path,O_RDONLY|O_CLOEXEC|O_NOFOLLOW|O_NONBLOCK);
    if(descriptor<0)return 0;
    struct stat info;
    size_t count=0;
    int ok=fstat(descriptor,&info)==0 && S_ISREG(info.st_mode) && info.st_size<=65536;
    FILE *file=ok?fdopen(descriptor,"rb"):NULL;
    if(file){count=fread(bytes,1,sizeof bytes,file);fclose(file);}
    else close(descriptor);
#endif
    if(!count || count>65536 || !valid_utf8(bytes,count))return 0;
    void *slots[3]={NULL,NULL,NULL};bh_root_frame frame;bh_roots_push(&frame,slots,3);
    slots[0]=new_text(count,location);
    memcpy(text_data(slots[0]),bytes,count);
    slots[1]=bh_data_json_read(slots[0],location);
    slots[0]=new_text(sizeof python_receipt-1,location);
    memcpy(text_data(slots[0]),python_receipt,sizeof python_receipt-1);
    slots[2]=bh_data_json_read(slots[0],location);
    int equal=py_receipt_equal(slots[1],slots[2]);
    bh_roots_pop(&frame);
    return equal;
}

static int py_interpreter(py_char *path, int *managed,const void *location) {
    const py_char *override=py_env("BHASH_PYTHON");
    if(override && *override)
        return py_absolute(override) && py_join(path,override,py_length(override),PY_TEXT("")) && py_file(path);
    if(!python_has_project)return 0;
    py_char directory[PY_PATH];
    const py_char *project=py_env("BHASH_PYTHON_PROJECT");
    size_t length;
    if(project && *project){
        if(!py_absolute(project) || !py_join(directory,project,py_length(project),PY_TEXT("")))return 0;
        length=py_length(directory);
        while(length>0 && py_separator(directory[length-1]))--length;
    }else{
        if(!py_application(directory))return 0;
        length=py_length(directory);
        while(length>0 && !py_separator(directory[length-1]))--length;
        if(length>0)--length;
    }
    while(1){
        if(!py_join(path,directory,length,PY_TEXT("/.bhash/python/bhash-python.json")))return 0;
        if(py_file(path)){
            if(!py_ready(path,location)){*managed=-1;return 0;}
#ifdef _WIN32
            const wchar_t *suffix=L"/.bhash/python/Scripts/python.exe";
#else
            const char *suffix="/.bhash/python/bin/python";
#endif
            *managed=1;
            return py_join(path,directory,length,suffix) && py_file(path);
        }
        if(!py_join(path,directory,length,PY_TEXT("/bhash.project")) || py_file(path) || length==0)return 0;
        while(length>0 && !py_separator(directory[length-1]))--length;
        if(length>0)--length;
    }
}

static uint32_t py_u32(const unsigned char *p) {
    return (uint32_t)p[0]|((uint32_t)p[1]<<8)|((uint32_t)p[2]<<16)|((uint32_t)p[3]<<24);
}
static uint64_t py_u64(const unsigned char *p) {
    return py_u32(p)|((uint64_t)py_u32(p+4)<<32);
}

#ifdef _WIN32
static HANDLE py_process, py_job, py_pipe;

static void py_shutdown(void) {
    if(py_job){CloseHandle(py_job);py_job=NULL;}
    if(py_process){
        TerminateProcess(py_process,1);
        WaitForSingleObject(py_process,5000);
        CloseHandle(py_process);py_process=NULL;
    }
    if(py_pipe){CloseHandle(py_pipe);py_pipe=NULL;}
}

static int py_start(const wchar_t *path,int managed) {
    unsigned char nonce[16];
    if(BCryptGenRandom(NULL,nonce,sizeof nonce,BCRYPT_USE_SYSTEM_PREFERRED_RNG)!=0)return 0;
    wchar_t name[100]=L"\\\\.\\pipe\\bhash-python-";
    size_t at=wcslen(name);
    const wchar_t digits[]=L"0123456789abcdef";
    for(size_t i=0;i<sizeof nonce;++i){name[at++]=digits[nonce[i]>>4];name[at++]=digits[nonce[i]&15];}
    name[at]=0;
    HANDLE server=CreateNamedPipeW(name,PIPE_ACCESS_DUPLEX|FILE_FLAG_OVERLAPPED|FILE_FLAG_FIRST_PIPE_INSTANCE,
        PIPE_TYPE_BYTE|PIPE_READMODE_BYTE|PIPE_WAIT|PIPE_REJECT_REMOTE_CLIENTS,1,65536,65536,0,NULL);
    if(server==INVALID_HANDLE_VALUE)return 0;
    SECURITY_ATTRIBUTES inherit={sizeof inherit,NULL,TRUE};
    HANDLE client=CreateFileW(name,GENERIC_READ|GENERIC_WRITE,0,&inherit,OPEN_EXISTING,0,NULL);
    HANDLE discard=CreateFileW(L"NUL",GENERIC_WRITE,FILE_SHARE_READ|FILE_SHARE_WRITE,&inherit,OPEN_EXISTING,0,NULL);
    HANDLE event=CreateEventW(NULL,TRUE,FALSE,NULL);
    wchar_t *command=malloc(32768*sizeof *command);
    SIZE_T bytes=0;
    InitializeProcThreadAttributeList(NULL,1,0,&bytes);
    LPPROC_THREAD_ATTRIBUTE_LIST attributes=malloc(bytes);
    int initialized=attributes && InitializeProcThreadAttributeList(attributes,1,0,&bytes);
    int success=0;
    if(client!=INVALID_HANDLE_VALUE && discard!=INVALID_HANDLE_VALUE && event && command && initialized){
        OVERLAPPED connect={0};connect.hEvent=event;
        int connected=ConnectNamedPipe(server,&connect) || GetLastError()==ERROR_PIPE_CONNECTED;
        HANDLE inherited[]={client,discard};
        int written=swprintf(command,32768,L"python -I -X utf8 -c \"%hs\" %ls",python_bootstrap,managed?L"managed":L"override");
        if(!connected){
            CancelIoEx(server,&connect);
            DWORD transferred;
            GetOverlappedResult(server,&connect,&transferred,TRUE);
        }
        if(connected && written>0 && UpdateProcThreadAttribute(attributes,0,PROC_THREAD_ATTRIBUTE_HANDLE_LIST,
                inherited,sizeof inherited,NULL,NULL)){
            STARTUPINFOEXW startup={0};startup.StartupInfo.cb=sizeof startup;
            startup.StartupInfo.dwFlags=STARTF_USESTDHANDLES;
            startup.StartupInfo.hStdInput=client;startup.StartupInfo.hStdOutput=client;
            startup.StartupInfo.hStdError=discard;startup.lpAttributeList=attributes;
            PROCESS_INFORMATION process;
            if(CreateProcessW(path,command,NULL,NULL,TRUE,CREATE_NO_WINDOW|EXTENDED_STARTUPINFO_PRESENT|CREATE_SUSPENDED,
                    NULL,NULL,&startup.StartupInfo,&process)){
                py_process=process.hProcess;py_pipe=server;
                HANDLE job=CreateJobObjectW(NULL,NULL);
                JOBOBJECT_EXTENDED_LIMIT_INFORMATION limits={0};
                limits.BasicLimitInformation.LimitFlags=JOB_OBJECT_LIMIT_KILL_ON_JOB_CLOSE;
                if(job && SetInformationJobObject(job,JobObjectExtendedLimitInformation,&limits,sizeof limits)
                        && AssignProcessToJobObject(job,process.hProcess))py_job=job;
                else if(job)CloseHandle(job);
                success=ResumeThread(process.hThread)!=(DWORD)-1;
                CloseHandle(process.hThread);
            }
        }
    }
    if(initialized)DeleteProcThreadAttributeList(attributes);
    free(attributes);free(command);
    if(event)CloseHandle(event);
    if(client!=INVALID_HANDLE_VALUE)CloseHandle(client);
    if(discard!=INVALID_HANDLE_VALUE)CloseHandle(discard);
    if(!success){if(py_process)py_shutdown();else CloseHandle(server);}
    return success;
}

static uint64_t py_now(void) {return GetTickCount64();}

static int py_transfer(unsigned char *buffer,size_t length,int writing,uint64_t deadline) {
    HANDLE event=CreateEventW(NULL,TRUE,FALSE,NULL);
    if(!event)return 0;
    int ok=1;
    while(length){
        if(py_now()>=deadline){ok=0;break;}
        OVERLAPPED request={0};request.hEvent=event;
        ResetEvent(event);
        DWORD count=0,chunk=(DWORD)(length>65536?65536:length);
        BOOL done=writing?WriteFile(py_pipe,buffer,chunk,&count,&request):ReadFile(py_pipe,buffer,chunk,&count,&request);
        if(!done && GetLastError()==ERROR_IO_PENDING){
            uint64_t now=py_now();
            if(now>=deadline || WaitForSingleObject(event,(DWORD)(deadline-now))!=WAIT_OBJECT_0){
                CancelIoEx(py_pipe,&request);
                GetOverlappedResult(py_pipe,&request,&count,TRUE);
                ok=0;break;
            }
            done=GetOverlappedResult(py_pipe,&request,&count,FALSE);
        }
        if(!done || !count){ok=0;break;}
        buffer+=count;length-=count;
    }
    CloseHandle(event);
    return ok;
}
#else
static pid_t py_process;
static int py_pipe=-1;

static void py_shutdown(void) {
    if(py_pipe>=0){close(py_pipe);py_pipe=-1;}
    if(py_process){
        kill(-py_process,SIGKILL);
        while(waitpid(py_process,NULL,0)<0 && errno==EINTR){}
        py_process=0;
    }
}

static int py_start(const char *path,int managed) {
    int pair[2];
    if(socketpair(AF_UNIX,SOCK_STREAM,0,pair))return 0;
    int parent=fcntl(pair[0],F_DUPFD_CLOEXEC,3),child=fcntl(pair[1],F_DUPFD_CLOEXEC,3);
    close(pair[0]);close(pair[1]);
    if(parent<0 || child<0){
        if(parent>=0)close(parent);
        if(child>=0)close(child);
        return 0;
    }
    int error=fcntl(parent,F_SETFL,O_NONBLOCK);
#ifdef __APPLE__
    int enabled=1;
    if(!error)error=setsockopt(parent,SOL_SOCKET,SO_NOSIGPIPE,&enabled,sizeof enabled);
#endif
    posix_spawn_file_actions_t actions;
    posix_spawnattr_t settings;
    int have_actions=posix_spawn_file_actions_init(&actions)==0;
    int have_settings=posix_spawnattr_init(&settings)==0;
    if(!have_actions || !have_settings)error=1;
    if(!error)error=posix_spawn_file_actions_adddup2(&actions,child,STDIN_FILENO);
    if(!error)error=posix_spawn_file_actions_adddup2(&actions,child,STDOUT_FILENO);
    if(!error)error=posix_spawn_file_actions_addopen(&actions,STDERR_FILENO,"/dev/null",O_WRONLY,0);
#ifndef __APPLE__
    /* Supported Linux hosts have glibc 2.35+. Close application descriptors
       after constructing the private stdin/stdout/stderr channel. */
    if(!error)error=posix_spawn_file_actions_addclosefrom_np(&actions,3);
#endif
    if(!error)error=posix_spawnattr_setpgroup(&settings,0);
    short flags=POSIX_SPAWN_SETPGROUP;
#ifdef __APPLE__
    flags|=POSIX_SPAWN_CLOEXEC_DEFAULT;
#endif
    if(!error)error=posix_spawnattr_setflags(&settings,flags);
    char *args[]={(char *)path,"-I","-X","utf8","-c",(char *)python_bootstrap,managed?"managed":"override",NULL};
    pid_t pid=0;
    if(!error)error=posix_spawn(&pid,path,&actions,&settings,args,environ);
    if(have_settings)posix_spawnattr_destroy(&settings);
    if(have_actions)posix_spawn_file_actions_destroy(&actions);
    close(child);
    if(error){close(parent);return 0;}
    py_process=pid;py_pipe=parent;return 1;
}

static uint64_t py_now(void) {
    struct timespec now;
    if(clock_gettime(CLOCK_MONOTONIC,&now))return 0;
    return (uint64_t)now.tv_sec*1000+(uint64_t)now.tv_nsec/1000000;
}

static int py_transfer(unsigned char *buffer,size_t length,int writing,uint64_t deadline) {
    while(length){
        uint64_t now=py_now();
        if(now>=deadline)return 0;
        struct pollfd fd={py_pipe,writing?POLLOUT:POLLIN,0};
        int ready=poll(&fd,1,(int)(deadline-now));
        if(ready<0 && errno==EINTR)continue;
        if(ready<=0)return 0;
        ssize_t count;
#ifdef __APPLE__
        const int flags=0;
#else
        const int flags=MSG_NOSIGNAL;
#endif
        if(writing)count=send(py_pipe,buffer,length,flags);
        else count=recv(py_pipe,buffer,length,0);
        if(count<0 && (errno==EINTR || errno==EAGAIN || errno==EWOULDBLOCK))continue;
        if(count<=0)return 0;
        buffer+=count;length-=(size_t)count;
    }
    return 1;
}
#endif

static int py_failed;
static unsigned char *py_exchange(void *request,void *binary,uint32_t *length,const void *location) {
    if(py_failed)runtime_error(location,"Python session is closed");
    uint64_t timeout=30000;
    const char *setting=getenv("BHASH_PYTHON_TIMEOUT_MS");
    if(setting){
        char *end;errno=0;
        unsigned long parsed=strtoul(setting,&end,10);
        if(*setting<'0'||*setting>'9'||*end||errno||parsed==0||parsed>INT_MAX)
            runtime_error(location,"BHASH_PYTHON_TIMEOUT_MS must be a positive int32 number of milliseconds");
        timeout=parsed;
    }
    if(!py_process){
        int managed=0;
        py_char path[PY_PATH];
        if(!py_interpreter(path,&managed,location))
            runtime_error(location,managed<0?"Python environment is incomplete or requirements changed. Run python setup."
                :"Set BHASH_PYTHON to the absolute path of a trusted CPython interpreter or run python setup.");
        if(!py_start(path,managed))runtime_error(location,"Cannot start the CPython worker.");
    }
    uint64_t deadline=py_now()+timeout;
    uint32_t size=(uint32_t)text_length(request),binary_size=(uint32_t)text_length(binary);
    unsigned char header[]={(unsigned char)size,(unsigned char)(size>>8),(unsigned char)(size>>16),(unsigned char)(size>>24),
        (unsigned char)binary_size,(unsigned char)(binary_size>>8),(unsigned char)(binary_size>>16),(unsigned char)(binary_size>>24)};
    if(py_transfer(header,sizeof header,1,deadline)
            && py_transfer(text_data(request),size,1,deadline)
            && py_transfer(text_data(binary),binary_size,1,deadline)
            && py_transfer(header,4,0,deadline)){
        *length=py_u32(header);
        if(*length && *length<=PY_BINARY_LIMIT+17u){
            unsigned char *body=malloc(*length);
            if(body && py_transfer(body,*length,0,deadline))return body;
            free(body);
        }
    }
    py_failed=1;py_shutdown();
    runtime_error(location,py_now()>=deadline?"Python request timed out":"CPython worker returned no valid response");
}

static bh_collection *py_collection(void *,uint64_t,const void *);
static int py_text_is(const void *value,const char *text) {
    return value&&boxed_kind((void *)value)==BH_TEXT&&text_length(bits_pointer(box_payload((void *)value)))==strlen(text)&&
        !memcmp(text_data(bits_pointer(box_payload((void *)value))),text,strlen(text));
}
static void *py_get(void *map,const char *key,const void *location) {
    bh_collection *object=py_collection(map,BH_MAP,location);size_t n=strlen(key);
    for(uint64_t i=0;i<object->size;++i){void *name=bits_pointer(object->data[i*4]);
        if(text_length(name)==n&&!memcmp(text_data(name),key,n))return bits_pointer(object->data[i*4+1]);}
    return NULL;
}
static void *py_text(void *value,const void *location) {
    if(!value||boxed_kind(value)!=BH_TEXT)runtime_error(location,"Expected Python protocol text");
    return bits_pointer(box_payload(value));
}
static int py_has(void *map,const char *key,const void *location) {
    bh_collection *object=py_collection(map,BH_MAP,location);size_t n=strlen(key);
    for(uint64_t i=0;i<object->size;++i){void *name=bits_pointer(object->data[i*4]);if(text_length(name)==n&&!memcmp(text_data(name),key,n))return 1;}return 0;
}
static int py_name_text(void *name,int module) {
    if(!name||!text_length(name))return 0;int first=1;
    for(uint64_t i=0;i<text_length(name);++i){unsigned c=text_data(name)[i];
        if(c=='.'&&module&&!first){first=1;continue;}
        if(!(c=='_'||(c>='A'&&c<='Z')||(c>='a'&&c<='z')||(!first&&c>='0'&&c<='9')))return 0;first=0;}
    return !first;
}
static int py_is(void *value,const char *text){return value&&text_length(value)==strlen(text)&&!memcmp(text_data(value),text,strlen(text));}
static int py_kind(void *value,const void *location) {
    void *name=py_text(value,location);const char *kinds[]={"json","handle","int64_array","float64_array","int64_matrix","float64_matrix","number"};
    for(int i=0;i<7;++i)if(py_is(name,kinds[i]))return i;runtime_error(location,"Invalid Python parameter or result type");
}
static void py_shape(void *shape,unsigned depth,unsigned *budget,const void *location) {
    if(depth>6||++*budget>512)runtime_error(location,"Structured result shape exceeds limits");
    if(py_text_is(shape,"text")||py_text_is(shape,"integer")||py_text_is(shape,"number")||py_text_is(shape,"boolean")||py_text_is(shape,"json"))return;
    bh_collection *map=py_collection(shape,BH_MAP,location);if(map->size!=1)runtime_error(location,"Invalid structured result shape");
    void *key=bits_pointer(map->data[0]),*child=bits_pointer(map->data[1]);
    if(py_is(key,"nullable")||py_is(key,"list")||py_is(key,"map")){py_shape(child,depth+1,budget,location);return;}
    if(py_is(key,"enum")||py_is(key,"namedtuple")){
        bh_collection *target=py_collection(child,BH_MAP,location);
        if(target->size!=3||!py_name_text(py_text(py_get(child,"module",location),location),1)||!py_name_text(py_text(py_get(child,"class",location),location),0))runtime_error(location,"Invalid structured Python target");
        child=py_get(child,py_is(key,"enum")?"members":"fields",location);
        if(py_is(key,"enum")){
            bh_collection *members=py_collection(child,BH_LIST,location);if(!members->size||members->size>64)runtime_error(location,"Invalid enum members");
            for(uint64_t i=0;i<members->size;++i){void *name=py_text(bits_pointer(members->data[i]),location);if(!py_name_text(name,0))runtime_error(location,"Invalid enum member");
                for(uint64_t j=0;j<i;++j)if(bh_text_equal(name,py_text(bits_pointer(members->data[j]),location)))runtime_error(location,"Duplicate enum member");}return;
        }
    }else if(!py_is(key,"record")&&!py_is(key,"tuple"))runtime_error(location,"Invalid structured result shape");
    if(py_is(key,"tuple")){
        bh_collection *fields=py_collection(child,BH_LIST,location);if(!fields->size||fields->size>32)runtime_error(location,"Invalid tuple fields");
        for(uint64_t i=0;i<fields->size;++i)py_shape(bits_pointer(fields->data[i]),depth+1,budget,location);
    }else{
        bh_collection *fields=py_collection(child,BH_MAP,location);if(!fields->size||fields->size>32)runtime_error(location,"Invalid record fields");
        for(uint64_t i=0;i<fields->size;++i){if(!py_name_text(bits_pointer(fields->data[i*4]),0))runtime_error(location,"Invalid record field name");py_shape(bits_pointer(fields->data[i*4+1]),depth+1,budget,location);}
    }
}
static void py_declaration(void *text,const void *location) {
    void *slots[5]={text,NULL,NULL,NULL,NULL};bh_root_frame frame;bh_roots_push(&frame,slots,5);
    slots[1]=bh_data_json_read(slots[0],location);bh_collection *map=py_collection(slots[1],BH_MAP,location);
    const char *allowed[]={"operation","module","function","parameters","result","resultShape","argumentShapes"};
    for(uint64_t i=0;i<map->size;++i){void *key=bits_pointer(map->data[i*4]);int known=0;for(unsigned j=0;j<7;++j)known|=py_is(key,allowed[j]);if(!known)runtime_error(location,"Invalid fields for the Python binding operation");}
    void *op=py_has(slots[1],"operation",location)?py_text(py_get(slots[1],"operation",location),location):NULL;
    int object=op&&(py_is(op,"method")||py_is(op,"getattr")||py_is(op,"setattr"));
    if(op&&!py_is(op,"call")&&!py_is(op,"construct")&&!object)runtime_error(location,"Unknown Python binding operation");
    if(!py_name_text(py_text(py_get(slots[1],"function",location),location),0)||
       (object?py_has(slots[1],"module",location):!py_name_text(py_text(py_get(slots[1],"module",location),location),1)))runtime_error(location,"Invalid Python module or function name");
    bh_collection *parameters=py_collection(py_get(slots[1],"parameters",location),BH_LIST,location);
    int result=py_kind(py_get(slots[1],"result",location),location),first_kind=-1,first_named=0,named=0;
    slots[4]=bh_collection_new(data_info->object,0,location);
    for(uint64_t i=0;i<parameters->size;++i){void *parameter=bits_pointer(parameters->data[i]);
        if(parameter&&boxed_kind(parameter)==BH_REFERENCE){bh_collection *value=py_collection(parameter,BH_MAP,location);
            if(value->size!=2)runtime_error(location,"Python keyword parameters require name and type");
            void *name=py_text(py_get(parameter,"name",location),location);parameter=py_get(parameter,"type",location);
            if(!py_name_text(name,0))runtime_error(location,"Invalid Python keyword name");
            if(bh_collection_call(slots[4],BH_CONTAINS,pointer_bits(name),0,NULL,location))runtime_error(location,"Duplicate Python keyword name");
            bh_collection_call(slots[4],BH_SET,pointer_bits(name),0,NULL,location);named=1;
        }else if(named)runtime_error(location,"Positional Python parameters must precede keywords");
        int kind=py_kind(parameter,location);if(i==0){first_kind=kind;first_named=named;}if(kind==6)runtime_error(location,"Invalid Python parameter type");
    }
    if(object&&(!parameters->size||first_kind!=1||first_named))runtime_error(location,"Python object operations require a first positional handle and no module");
    if(op&&py_is(op,"construct")&&result!=1)runtime_error(location,"Python constructors must return a handle");
    if(op&&(py_is(op,"getattr")||py_is(op,"setattr"))&&(parameters->size!=(py_is(op,"getattr")?1:2)||named||(py_is(op,"setattr")&&result!=0)))runtime_error(location,"Invalid Python attribute parameter or result contract");
    if(py_has(slots[1],"resultShape",location)){
        slots[2]=py_text(py_get(slots[1],"resultShape",location),location);uint64_t n=text_length(slots[2]);
        if(result||!n||n>16384)runtime_error(location,"Invalid Python result shape");
        if(text_data(slots[2])[0]=='{'){slots[3]=bh_data_json_read(slots[2],location);unsigned count=0;py_shape(slots[3],0,&count,location);}
        else{uint64_t at=0;unsigned depth=0;while(at<n){uint64_t end=at;while(end<n&&text_data(slots[2])[end]!='/')++end;
            uint64_t width=end-at;const unsigned char *part=text_data(slots[2])+at;
            if(++depth>6||!((width==4&&!memcmp(part,"list",4))||(width==3&&!memcmp(part,"map",3))||(width==8&&!memcmp(part,"nullable",8))))runtime_error(location,"Invalid Python result shape");
            at=end+1;if(end==n-1)runtime_error(location,"Invalid Python result shape");}
        }
    }
    if(py_has(slots[1],"argumentShapes",location)){
        slots[2]=py_text(py_get(slots[1],"argumentShapes",location),location);if(!text_length(slots[2])||text_length(slots[2])>16384)runtime_error(location,"Argument shapes exceed 16 KiB");
        slots[3]=bh_data_json_read(slots[2],location);bh_collection *shapes=py_collection(slots[3],BH_LIST,location);
        if(shapes->size!=parameters->size)runtime_error(location,"Expected one shape per Python parameter");
        for(uint64_t i=0;i<shapes->size;++i)if(shapes->data[i]){void *parameter=bits_pointer(parameters->data[i]);if(boxed_kind(parameter)==BH_REFERENCE)parameter=py_get(parameter,"type",location);if(py_kind(parameter,location))runtime_error(location,"Shapes require JSON arguments");unsigned count=0;py_shape(bits_pointer(shapes->data[i]),0,&count,location);}
    }
    bh_roots_pop(&frame);
}

static void *py_payload(void *wrapper,const void *location) {
    bh_instance(wrapper,location);
    void *payload=bits_pointer(box_payload(wrapper));
    if(!payload)runtime_error(location,"Invalid or closed Python value");
    return payload;
}

static bh_collection *py_collection(void *pointer,uint64_t kind,const void *location) {
    bh_object *header=pointer?find_object(pointer):NULL;
    if(!header || header->type!=&collection_type)
        runtime_error(location,"Expected a Python argument collection");
    bh_collection *collection=pointer;
    if(collection->info->kind!=kind)runtime_error(location,"Expected the declared numeric array type");
    return collection;
}

/* The supported native targets store int64 and binary64 little-endian. Copy
   from a rooted array after reserving capacity so its storage is never borrowed
   across a collection. */
static void py_array_bytes(data_buffer *binary,void **array) {
    uint64_t length=((bh_collection *)*array)->size*8;
    buffer_reserve(binary,length,length);
    if(length)memcpy(text_data(binary->slots[0])+binary->size,((bh_collection *)*array)->data,(size_t)length);
    binary->size+=length;
    binary->units+=length;
}

static void py_numeric_array(json_writer *writer,data_buffer *binary,void *value) {
    const void *location=writer->location;
    void *slots[2]={value,NULL};bh_root_frame roots_frame;bh_roots_push(&roots_frame,slots,2);
    bh_collection *outer=py_collection(slots[0],BH_ARRAY,location);
    const bh_collection_info *info=outer->info;
    int matrix=info->element!=NULL;
    uint64_t kind=matrix?info->element->value_kind:info->value_kind;
    if((kind!=BH_INT && kind!=BH_REAL) || (matrix && info->element->element))
        runtime_error(location,"Expected the declared numeric array type");
    uint64_t rows=outer->size,columns=0,elements=rows;
    if(matrix){
        if(rows>PY_BINARY_LIMIT/8)runtime_error(location,"Python matrix dimension limit exceeded");
        for(uint64_t row=0;row<rows;++row){
            bh_collection *child=py_collection(bits_pointer(outer->data[row]),BH_ARRAY,location);
            if(child->info!=info->element || (row>0 && columns!=child->size))
                runtime_error(location,"Expected a rectangular Python matrix");
            columns=child->size;
        }
        if(columns && rows>(PY_BINARY_LIMIT/8)/columns)
            runtime_error(location,"Python matrix exceeds the binary limit");
        elements=rows*columns;
    }
    if(elements>(PY_BINARY_LIMIT-binary->size)/8)
        runtime_error(location,"Python binary arguments exceed the limit");
    const char *tag=matrix?(kind==BH_INT?"int64_matrix":"float64_matrix")
                          :(kind==BH_INT?"int64_array":"float64_array");
    char description[128];
    int count=matrix?snprintf(description,sizeof description,"[\"%s\",[%llu,%llu],%llu]",tag,
                    (unsigned long long)rows,(unsigned long long)columns,(unsigned long long)binary->size)
                    :snprintf(description,sizeof description,"[\"%s\",%llu,%llu]",tag,
                    (unsigned long long)rows,(unsigned long long)binary->size);
    if(count<0 || (size_t)count>=sizeof description)runtime_error(location,"Invalid Python array descriptor");
    buffer_bytes(&writer->buffer,description,(size_t)count,(size_t)count);
    if(matrix){
        for(uint64_t row=0;row<rows;++row){
            slots[1]=bits_pointer(((bh_collection *)slots[0])->data[row]);
            py_array_bytes(binary,&slots[1]);
        }
    }else py_array_bytes(binary,&slots[0]);
    bh_roots_pop(&roots_frame);
}

static void py_argument(json_writer *writer,data_buffer *binary,unsigned kind,uint64_t value) {
    const void *location=writer->location;
    if(kind==9){
        json_write_string(writer,py_payload(bits_pointer(value),location));
    }else if(kind==10 || kind==11){
        bh_collection *list=py_collection(bits_pointer(value),BH_LIST,location);
        buffer_bytes(&writer->buffer,"[",1,1);
        for(uint64_t i=0;i<list->size;++i){
            if(i)buffer_bytes(&writer->buffer,",",1,1);
            if(kind==10)json_write_string(writer,py_payload(bits_pointer(list->data[i]),location));
            else py_numeric_array(writer,binary,bits_pointer(list->data[i]));
        }
        buffer_bytes(&writer->buffer,"]",1,1);
    }else{
        json_write_value(writer,kind,value,0);
    }
}

static void *py_array_result(const bh_collection_info *info,const unsigned char *body,size_t length,
                             const void *location) {
    if(length<16)runtime_error(location,"Invalid Python array response");
    uint64_t rows=py_u64(body),columns=py_u64(body+8);
    int matrix=info->element!=NULL;
    uint64_t limit=PY_BINARY_LIMIT/8;
    if(rows>limit || columns>limit || (!matrix && columns) || (matrix && !rows && columns)
            || (columns && rows>limit/columns)
            || length!=16+8*(matrix?rows*columns:rows))
        runtime_error(location,"Invalid Python array response");
    const unsigned char *data=body+16;
    void *slots[2]={NULL,NULL};bh_root_frame frame;bh_roots_push(&frame,slots,2);
    slots[0]=bh_collection_new(info,(int64_t)rows,location);
    if(matrix){
        for(uint64_t row=0;row<rows;++row){
            slots[1]=bh_collection_new(info->element,(int64_t)columns,location);
            for(uint64_t column=0;column<columns;++column,data+=8)
                ((bh_collection *)slots[1])->data[column]=py_u64(data);
            bh_collection_call(slots[0],BH_SET,row,pointer_bits(slots[1]),NULL,location);
        }
    }else{
        for(uint64_t i=0;i<rows;++i,data+=8)((bh_collection *)slots[0])->data[i]=py_u64(data);
    }
    void *result=slots[0];
    bh_roots_pop(&frame);
    return result;
}

uint64_t bh_python_call(void *op,uint64_t a,uint64_t b,uint64_t c,uint64_t d,uint32_t count,uint32_t kinds,
                         const bh_type *wrapper,const bh_class_info *wrapper_info,
                         const bh_collection_info *collection,const void *location) {
    static const char declare[]="pythonDeclare";
    if(text_length(op)==sizeof declare-1 && !memcmp(text_data(op),declare,sizeof declare-1)){
        void *slots[2]={bits_pointer(a),NULL};bh_root_frame frame;bh_roots_push(&frame,slots,2);
        py_declaration(slots[0],location);
        slots[1]=bh_alloc(wrapper,wrapper->minimum_size);
        memcpy(slots[1],&wrapper_info,8);bh_reference_store(slots[1],8,slots[0]);
        uint64_t result=pointer_bits(slots[1]);bh_roots_pop(&frame);return result;
    }
    const uint64_t arguments[]={a,b,c,d};
    static const char release[]="pythonRelease";
    int releasing=text_length(op)==sizeof release-1 && !memcmp(text_data(op),release,sizeof release-1);
    if(releasing && a){
        if(!box_payload(bits_pointer(a)))return 0;
        if(py_failed){bh_reference_store(bits_pointer(a),8,NULL);return 0;}
    }
    void *slots[4]={NULL,NULL,NULL,NULL};
    bh_root_frame frame;bh_roots_push(&frame,slots,4);
    data_buffer binary;
    buffer_init(&binary,PY_BINARY_LIMIT,"Python binary arguments exceed the limit",location);
    json_writer writer={0};writer.location=location;
    buffer_init(&writer.buffer,PY_JSON_LIMIT,"Python request exceeds the frame limit",location);
    bh_roots_push(&writer.frame,writer.active,65);
    buffer_bytes(&writer.buffer,"[",1,1);
    json_write_string(&writer,op);
    buffer_bytes(&writer.buffer,",[",2,2);
    for(uint32_t i=0;i<count;++i){
        if(i)buffer_bytes(&writer.buffer,",",1,1);
        py_argument(&writer,&binary,(kinds>>(4*i))&15,arguments[i]);
    }
    buffer_bytes(&writer.buffer,"]]",2,2);
    bh_roots_pop(&writer.frame);
    slots[0]=buffer_finish(&writer.buffer);
    if(text_length(slots[0])>PY_JSON_LIMIT)runtime_error(location,"Python request exceeds the frame limit");
    slots[3]=buffer_finish(&binary);
    uint32_t length=0;
    unsigned char *response=py_exchange(slots[0],slots[3],&length,location);
    bh_cleanup cleanup={cleanups,response,free};cleanups=&cleanup;
    unsigned status=response[0];
    unsigned char *body=response+1;--length;
    uint64_t result=0;
    unsigned result_kind=kinds>>16;
    if(!status && collection)result=pointer_bits(py_array_result(collection,body,length,location));
    else if(status || result_kind==BH_REAL || result_kind==BH_TEXT || wrapper){
        if(!valid_utf8(body,length))runtime_error(location,"Invalid UTF-8 in Python response");
        slots[1]=new_text(length,location);
        memcpy(text_data(slots[1]),body,length);
        if(status){
            raise_failure_text(slots[1],location);
        }else if(wrapper){
            slots[2]=bh_alloc(wrapper,wrapper->minimum_size);
            memcpy(slots[2],&wrapper_info,8);
            bh_reference_store(slots[2],8,slots[1]);
            result=pointer_bits(slots[2]);
        }else if(result_kind==BH_REAL){
            json_reader reader={slots[1],location,0,0};
            void *number=json_number(&reader);
            if(reader.at!=length)runtime_error(location,"Invalid Python number response");
            if(boxed_kind(number)==BH_REAL)result=box_payload(number);
            else {
                int64_t integer=(int64_t)box_payload(number);
                double real=(double)integer;
                memcpy(&result,&real,8);
            }
        }else result=pointer_bits(slots[1]);
    }
    if(releasing)bh_reference_store(bits_pointer(a),8,NULL);
    cleanups=cleanup.previous;free(response);
    bh_roots_pop(&frame);
    return result;
}
