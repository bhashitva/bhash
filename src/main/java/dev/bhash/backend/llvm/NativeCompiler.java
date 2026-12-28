// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend.llvm;

import dev.bhash.backend.*;
import dev.bhash.frontend.SourceFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Linux/Windows x86-64 and macOS ARM64 executable backend using LLVM 18 directly. */
public final class NativeCompiler {

    private final boolean sanitize, debug;
    private final Path sourceRoot;
    public NativeCompiler(){this(false);}
    /** Internal conformance-build option; normal CLI builds have no sanitizer dependency. */
    public NativeCompiler(boolean sanitize){this(sanitize,false);}
    public NativeCompiler(boolean sanitize,boolean debug){this(sanitize,debug,null);}
    public NativeCompiler(boolean sanitize,boolean debug,Path sourceRoot){this.sanitize=sanitize;this.debug=debug;this.sourceRoot=sourceRoot;}
    public static List<SourceFile> normalizeSources(List<SourceFile> sources,Path root)throws IOException{
        Path base=root.toRealPath();var mapped=new ArrayList<SourceFile>();
        for(var source:sources){Path file=Path.of(source.name()).toRealPath();if(!file.startsWith(base))throw new IOException("Native source is outside --source-root: "+source.name());mapped.add(new SourceFile("/bhash/source/"+base.relativize(file).toString().replace('\\','/'),source.text(),source.strictNulls(),source.foreign(),source.python()));}
        return List.copyOf(mapped);
    }
    private static List<String> mapped(Path work,Path sdk,List<String> command){
        var flags=new ArrayList<>(command);
        var roots=new LinkedHashMap<Path,String>();roots.put(work,"/bhash/build");if(sdk!=null)roots.put(sdk,"/bhash/sdk");
        for(var root:roots.entrySet())for(String spelling:new LinkedHashSet<>(List.of(root.getKey().toString(),root.getKey().toString().replace('\\','/')))){
            flags.add("-ffile-prefix-map="+spelling+"="+root.getValue());flags.add("-fdebug-prefix-map="+spelling+"="+root.getValue());
        }
        flags.add("-fdebug-compilation-dir=/bhash/build");return flags;
    }
    private List<String> clangCommand(List<String> args){
        var command=new ArrayList<>(args);
        command.addAll(NativePlatform.macos()?List.of("--target="+NativeBuildInfo.TARGET,"-mcpu=apple-m1"):List.of("--target="+NativeBuildInfo.TARGET,"-march=x86-64","-mtune=generic"));
        if(debug)command.addAll(List.of("-g","-fno-omit-frame-pointer","-fno-optimize-sibling-calls"));
        if(NativePlatform.windows())command.addAll(List.of("-gno-record-command-line","-fno-record-command-line"));
        if(sanitize)command.addAll(List.of("-fsanitize=address,undefined","-fno-omit-frame-pointer"));
        return command;
    }
    public static Path hasmPath(Path output) {
        String name = output.getFileName().toString();
        if (NativePlatform.windows() && name.toLowerCase(Locale.ROOT).endsWith(".exe"))
            name = name.substring(0, name.length() - 4);
        return output.resolveSibling(name + ".hasm");
    }

    public void compile(List<SourceFile> sources,Path output) throws IOException,CompilationException {
        compile(sources, output, null);
    }

    public void compile(List<SourceFile> sources,Path output,Path hasm) throws IOException,CompilationException {
        var core=ManagedEmitter.core(sources); // Diagnose source before invoking external tools.
        NativeToolchain.requirePlatform();
        if (hasm != null && NativePlatform.macos())
            throw new CompilationException("--emit-hasm supports only x86-64 native builds.");
        if(sourceRoot!=null)core=ManagedEmitter.core(normalizeSources(sources,sourceRoot));
        var foreign=new LinkedHashMap<String,dev.bhash.ffi.ForeignManifest>();
        var foreignArchives=new LinkedHashMap<String,Path>();
        for(var call:core.foreignCalls()) {
            var module=call.declaration().module();String identity=module.fingerprint();
            if(foreign.putIfAbsent(identity,module)!=null)continue;
        }
        dev.bhash.ffi.ForeignArtifacts.validateStaticLinkage(foreign.values());
        Path destination=output.toAbsolutePath().normalize();
        if(destination.getParent()==null || Files.isSymbolicLink(destination) || Files.isDirectory(destination))
            throw new IOException("Native output must be an executable file, not a directory or symbolic link.");
        if (hasm != null) {
            hasm = hasm.toAbsolutePath().normalize();
            if (hasm.equals(destination) || Files.isSymbolicLink(hasm) || Files.isDirectory(hasm)
                    || Files.exists(hasm) && Files.exists(destination) && Files.isSameFile(hasm, destination))
                throw new IOException("Hindi assembly output must be a separate regular file: " + hasm);
        }
        Path work=Files.createTempDirectory("bhash-native-");
        if(NativePlatform.macos())work=work.toRealPath();
        Path staged=null,stagedSymbols=null;
        Path symbols=destination.resolveSibling(destination.getFileName()+".dwarf");
        if(NativePlatform.macos() && debug && (Files.isSymbolicLink(symbols) || Files.isDirectory(symbols)))throw new IOException("Debug symbol output must be a regular file: "+symbols);
        try {
            for(var module:foreign.values()){
                Path archive=dev.bhash.ffi.ForeignArtifacts.resolve(module,dev.bhash.ffi.ForeignArtifacts.host(),"static",work);
                try(var input=Files.newInputStream(archive)){if(!Arrays.equals(input.readNBytes(8),"!<arch>\n".getBytes(StandardCharsets.US_ASCII)))throw new CompilationException("[BH8102] Expected a prebuilt native static archive: "+archive);}
                foreignArchives.put(module.fingerprint(),archive);
            }
            var tools=NativeToolchain.require(work);String clang=tools.clang(),opt=tools.opt();
            Path sdk=tools.managed()?Path.of(clang).getParent().getParent():null;
            String buildInfo=NativeBuildInfo.describe(debug,sanitize,tools.version(),tools.linkerVersion(),tools.libcVersion());
            var networkInfo=com.google.gson.JsonParser.parseString(buildInfo).getAsJsonObject();
            networkInfo.addProperty("networking",core.networking());
            networkInfo.addProperty("sqlite",core.database());
            networkInfo.addProperty("postgresql",core.postgresql());
            networkInfo.addProperty("http_server",core.server());
            networkInfo.addProperty("authentication",core.authentication());
            if(!foreign.isEmpty()){
                var bindings=new com.google.gson.JsonArray();
                for(var module:foreign.values()){
                    var binding=new com.google.gson.JsonObject();var artifact=dev.bhash.ffi.ForeignArtifacts.select(module,dev.bhash.ffi.ForeignArtifacts.host(),"static");
                    binding.addProperty("package",module.packageName());binding.addProperty("contract_sha256",module.fingerprint());
                    binding.addProperty("artifact_sha256",artifact.sha256());binding.addProperty("source_sha256",artifact.sourceSha256());bindings.add(binding);
                }
                networkInfo.add("foreign_bindings",bindings);networkInfo.addProperty("foreign_abi",1);
                networkInfo.addProperty("foreign_core_sha256",dev.bhash.ffi.ForeignRuntimeInfo.coreHash());
            }
            if(core.database()){networkInfo.addProperty("sqlite_version",SqliteAssets.VERSION);networkInfo.add("sqlite_source_sha3_256",SqliteAssets.lock().get("source_sha3_256"));}
            if(core.networking())networkInfo.addProperty("network_runtime",NativePlatform.windows()?"winhttp":"system-libcurl");
            buildInfo=NativeBuildInfo.JSON.toJson(networkInfo);
            if(tools.managed()){
                var metadata=com.google.gson.JsonParser.parseString(buildInfo).getAsJsonObject();metadata.addProperty("toolchain_id",tools.toolchainId());metadata.addProperty("toolchain_sha256",tools.toolchainSha256());buildInfo=NativeBuildInfo.JSON.toJson(metadata);
            }
            StringBuilder notices=new StringBuilder();
            for(String name:Licensing.APPLICATION_FILES)try(var in=NativeCompiler.class.getResourceAsStream("/META-INF/bhash/"+name)){
                if(in==null)throw new IOException("Missing native licensing resource: "+name);
                notices.append("\n--- ").append(name).append(" ---\n").append(new String(in.readAllBytes(),StandardCharsets.UTF_8));
            }
            if(NativePlatform.windows())notices.append("\n--- MinGW-w64 runtime notices ---\n").append(new String(NativeBuildInfo.resource("/dev/bhash/backend/native/MINGW_RUNTIME_NOTICES.txt"),StandardCharsets.UTF_8));
            for(var module:foreign.values()){
                var artifact=dev.bhash.ffi.ForeignArtifacts.select(module,dev.bhash.ffi.ForeignArtifacts.host(),"static");
                notices.append("\n--- ").append(module.packageName()).append(" provider ---\n").append(new String(dev.bhash.ffi.ForeignArtifacts.license(module,artifact),StandardCharsets.UTF_8));
            }
            Files.writeString(work.resolve("program.ll"),LlvmEmitter.emit(core,notices.toString(),debug,buildInfo),StandardCharsets.UTF_8);
            for(String name:List.of("bhash_runtime.c","bhash_runtime.h","bhash_ffi.inc","bhash_http.inc","bhash_sqlite.inc","bhash_postgres.inc","bhash_mysql.inc","bhash_async_database.inc","bhash_server.inc","bhash_auth.inc"))try(var in=NativeCompiler.class.getResourceAsStream("/dev/bhash/backend/native/"+name)){
                if(in==null)throw new IOException("Missing native runtime: "+name);
                Files.copy(in,work.resolve(name));
            }
            if(core.python()){
                var requirements=dev.bhash.python.PythonProjects.requirements(sources);
                String bootstrap=dev.bhash.python.PythonSession.nativeBootstrap(requirements);
                if(bootstrap.length()>30000)throw new CompilationException("Embedded Python bootstrap is too large.");
                var header=new StringBuilder("static const char python_bootstrap[] =\n");
                for(int offset=0;offset<bootstrap.length();offset+=100)
                    header.append('"').append(bootstrap,offset,Math.min(offset+100,bootstrap.length())).append("\"\n");
                header.append(";\nstatic const int python_has_project = ").append(requirements==null?0:1).append(";\n");
                byte[] receipt=requirements==null?new byte[0]:(requirements.marker(true)+"\n").getBytes(StandardCharsets.UTF_8);
                header.append("static const unsigned char python_receipt[] = {");
                for(byte value:receipt)header.append(Byte.toUnsignedInt(value)).append(',');
                header.append("0};\n");
                Files.writeString(work.resolve("bhash_python_bootstrap.h"),header,StandardCharsets.US_ASCII);
                Files.write(work.resolve("bhash_python.inc"),NativeBuildInfo.resource("/dev/bhash/backend/native/bhash_python.inc"));
            }
            if(core.foreignRuntime()) {
                for(String name:List.of("bhffi.h","bhffi.c"))try(var input=NativeCompiler.class.getResourceAsStream("/dev/bhash/ffi/"+name)){
                    if(input==null)throw new IOException("Missing FFI runtime: "+name);Files.copy(input,work.resolve(name));
                }
                NativeToolchain.run(work,mapped(work,sdk,clangCommand(List.of(clang,"-std=c17","-O2","-Wall","-Wextra","-Werror","-c","bhffi.c","-o","bhffi.o"))));
                for(var module:foreign.values()){
                    String prefix=dev.bhash.ffi.ForeignCGenerator.prefix(module);
                    Files.writeString(work.resolve(prefix+".c"),dev.bhash.ffi.ForeignCGenerator.generate(module),StandardCharsets.UTF_8);
                    NativeToolchain.run(work,mapped(work,sdk,clangCommand(List.of(clang,"-std=c17","-O2","-Wall","-Wextra","-Werror","-c",prefix+".c","-o",prefix+".o"))));
                }
            }
            if(core.database())SqliteAssets.copySource(work);
            if(!NativePlatform.windows())NativeToolchain.run(work,List.of(opt,"-passes=verify","-disable-output","program.ll"));
            // Clang verifies its input IR; POSIX builds also run opt's verifier above.
            // Re-verifying the whole module after every optimization pass makes the
            // generated async state machines exceed the tool deadline unnecessarily.
            if (hasm == null) {
                NativeToolchain.run(work,mapped(work,sdk,clangCommand(List.of(clang,debug?"-O0":"-O2","-c","program.ll","-o","program.o"))));
            } else {
                // Use the same instruction stream for the listing and the executable.
                NativeToolchain.run(work, mapped(work, sdk, clangCommand(List.of(clang, debug ? "-O0" : "-O2",
                        "-S", "-masm=intel", "-fno-addrsig", "program.ll", "-o", "program.s"))));
                HindiAssembly.write(work.resolve("program.s"), hasm);
                NativeToolchain.run(work, mapped(work, sdk, clangCommand(List.of(clang, "-c", "program.s", "-o", "program.o"))));
            }
            var runtimeCommand=new ArrayList<>(List.of(clang,"-std=c17",debug?"-O0":"-O2","-Wall","-Wextra","-Werror","-c","bhash_runtime.c","-o","runtime.o"));
            if(core.foreignRuntime())runtimeCommand.add("-DBHASH_FFI=1");
            if(core.database())runtimeCommand.add("-DBHASH_SQLITE=1");
            if(core.networking())runtimeCommand.add("-DBHASH_NETWORKING=1");
            if(core.python())runtimeCommand.add("-DBHASH_PYTHON=1");
            if(core.server())runtimeCommand.add("-DBHASH_SERVER=1");
            if(core.authentication())runtimeCommand.add("-DBHASH_AUTHENTICATION=1");
            NativeToolchain.run(work,mapped(work,sdk,clangCommand(runtimeCommand)));
            if(core.database()){
                var sqliteCommand=new ArrayList<>(List.of(clang,"-std=c17","-O2","-c","sqlite3.c","-o","sqlite3.o"));
                for(var define:SqliteAssets.lock().getAsJsonArray("defines"))sqliteCommand.add("-D"+define.getAsString());
                NativeToolchain.run(work,mapped(work,sdk,clangCommand(sqliteCommand)));
            }
            if(NativePlatform.macos() && debug){
                if(core.database())Files.setLastModifiedTime(work.resolve("sqlite3.o"),java.nio.file.attribute.FileTime.fromMillis(0));
                for(String object:List.of("program.o","runtime.o"))Files.setLastModifiedTime(work.resolve(object),java.nio.file.attribute.FileTime.fromMillis(0));
            }
            var link=new ArrayList<>(List.of(clang,"program.o","runtime.o","-lm"));
            if(core.foreignRuntime()){
                link.add("bhffi.o");for(var module:foreign.values())link.add(dev.bhash.ffi.ForeignCGenerator.prefix(module)+".o");
                for(var archive:foreignArchives.values())link.add(archive.toString());
                if(!NativePlatform.windows())link.add("-pthread");
            }
            if(core.database()){link.add("sqlite3.o");if(!NativePlatform.windows())link.add("-pthread");}
            if(NativePlatform.windows()){link.add("-lshell32");if(core.networking())link.add("-lwinhttp");if(core.server()||core.database())link.add("-lws2_32");if(core.authentication()||core.python())link.add("-lbcrypt");}
            else if(!NativePlatform.macos()&&(core.networking()||core.authentication()||core.database()))link.add("-ldl");
            // Darwin's content-derived UUID is required by current dyld, including release builds.
            if(NativePlatform.macos()){
                if(debug)link.add("-Wl,-no_deduplicate,-oso_prefix,"+work+"/");
            }else link.add(NativePlatform.windows()?"-Wl,--no-insert-timestamp":"-Wl,--build-id=sha1");
            link.addAll(List.of("-o","program"+NativePlatform.executableSuffix()));
            NativeToolchain.run(work,clangCommand(link));
            if(NativePlatform.macos() && debug){
                String dsym=tools.managed()?Path.of(clang).resolveSibling("dsymutil").toString():System.getenv().getOrDefault("BHASH_DSYMUTIL","dsymutil");
                String symbolsLog=NativeToolchain.run(work,List.of(dsym,"--flat","--oso-prepend-path="+work,"-o","program.dwarf","program"));
                MacosToolchain.requireDebugInfo(work.resolve("program.dwarf"),symbolsLog);
                NativeToolchain.run(work,List.of("/usr/bin/strip","-S","program"));
                NativeToolchain.run(work,List.of("/usr/bin/codesign","--force","--sign","-","--timestamp=none","program"));
            }
            Files.createDirectories(destination.getParent());
            if(NativePlatform.macos() && debug){
                stagedSymbols=Files.createTempFile(destination.getParent(),".bhash-symbols-",".tmp");
                Files.copy(work.resolve("program.dwarf"),stagedSymbols,StandardCopyOption.REPLACE_EXISTING);
                Files.move(stagedSymbols,symbols,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }
            staged=Files.createTempFile(destination.getParent(),".bhash-native-",".tmp");
            Files.copy(work.resolve("program"+NativePlatform.executableSuffix()),staged,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.COPY_ATTRIBUTES);
            if(!NativePlatform.windows() && !staged.toFile().setExecutable(true,false))throw new IOException("Cannot set executable permissions: "+staged);
            try{Files.move(staged,destination,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(staged,destination,StandardCopyOption.REPLACE_EXISTING);}
        } finally {
            if(staged!=null)Files.deleteIfExists(staged);
            if(stagedSymbols!=null)Files.deleteIfExists(stagedSymbols);
            try(var files=Files.walk(work)){
                for(Path p:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);
            }
        }
    }
}
