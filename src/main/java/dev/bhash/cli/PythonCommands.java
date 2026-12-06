// SPDX-License-Identifier: Apache-2.0
package dev.bhash.cli;

import com.google.gson.*;
import dev.bhash.frontend.ProjectLoader;
import dev.bhash.python.*;
import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Explicit installation only; doctor never installs packages or writes project files. */
public final class PythonCommands {
    private PythonCommands(){}
    public static int run(String[] args,Path launchDirectory,PrintStream out,PrintStream err) {
        try {
            if(args.length<3||!Set.of("setup","doctor").contains(args[1]))throw new IOException("Usage: bhash python setup|doctor <project> [--target jvm|clr|wasm-browser] [--python PATH] [--offline --wheelhouse PATH] [--json]");
            String executable=null,target="jvm";boolean offline=false,json=false;Path wheels=null;
            var seen=new HashSet<String>();
            for(int i=3;i<args.length;i++) {
                String option=args[i];if(!seen.add(option))throw new IOException("Duplicate Python option: "+option);
                if(option.equals("--offline"))offline=true;
                else if(option.equals("--json"))json=true;
                else if(Set.of("--python","--target","--wheelhouse").contains(option)&&i+1<args.length){
                    String value=args[++i];if(option.equals("--python"))executable=value;
                    else if(option.equals("--target"))target=value;
                    else wheels=resolve(launchDirectory,value);
                }else throw new IOException("Unknown or incomplete Python option: "+option);
            }
            if(!Set.of("jvm","clr","wasm-browser").contains(target))throw new IOException("Python target must be jvm, clr or wasm-browser");
            boolean setup=args[1].equals("setup"),browser=target.equals("wasm-browser");
            if((offline||wheels!=null)&&!setup)throw new IOException("--offline and --wheelhouse are setup options");
            if(wheels!=null&&(!offline||!Files.isDirectory(wheels)))throw new IOException("--wheelhouse requires --offline and an existing wheel directory");
            if(browser&&(executable!=null||wheels!=null))throw new IOException("Browser Python uses Pyodide, not a desktop interpreter or wheelhouse");
            Path manifest=ProjectLoader.manifest(resolve(launchDirectory,args[2])).toAbsolutePath().normalize();
            var requirements=PythonProjects.requirements(manifest);Path root=manifest.getParent();
            JsonObject report;
            if(browser) {
                report=BrowserPythonPackages.resolve(requirements);report.addProperty("target",target);
                Path receipt=root.resolve(".bhash/python-browser.json");
                var expected=new JsonObject();expected.add("resolved",report.deepCopy());
                if(setup){cache(root);write(receipt,expected);}
                else if(!Files.isRegularFile(receipt,LinkOption.NOFOLLOW_LINKS)||Files.size(receipt)>65536||!expected.equals(JsonParser.parseString(Files.readString(receipt))))
                    throw new IOException("Browser Python setup is missing or stale; run 'bhash python setup <project> --target wasm-browser'.");
                report.addProperty("downloads","Bundled packages load when the browser program starts; no desktop wheels are installed.");
            }else {
                Path selected;
                if(setup){var result=setup(root,requirements,executable,offline,wheels);selected=result.interpreter();report=result.report();}
                else {
                    selected=requirements.interpreter(root,executable!=null?executable:System.getenv("BHASH_PYTHON"));
                    report=probe(selected.toString(),requirements);health(selected);
                }
                report.addProperty("target",target);report.addProperty("interpreter",selected.toString());
            }
            report.addProperty("status","ok");
            if(json)out.println(report);
            else {out.println("Python "+args[1]+" OK ("+target+"): "+root);out.println(report);}
            return 0;
        }catch(IOException|IllegalArgumentException|IllegalStateException|JsonParseException error){err.println("[BH8201] "+error.getMessage());return 2;}
    }
    private static Path resolve(Path launch,String value){var path=Path.of(value);return launch==null||path.isAbsolute()?path:launch.resolve(path);}
    private static void cache(Path root) throws IOException {
        Path cache=root.resolve(".bhash");
        if(Files.exists(cache,LinkOption.NOFOLLOW_LINKS)&&(!Files.isDirectory(cache,LinkOption.NOFOLLOW_LINKS)||!cache.toRealPath().startsWith(root.toRealPath())))throw new IOException("Python setup cache must remain inside the project");
        Files.createDirectories(cache);
    }
    private record DesktopSetup(Path interpreter,JsonObject report){}
    private static void health(Path executable) throws IOException {
        process(List.of(executable.toString(),"-I","-B","-m","pip","--isolated","--disable-pip-version-check","check"),120);
    }
    private static DesktopSetup setup(Path root,PythonRequirements requirements,String requested,boolean offline,Path wheels) throws IOException {
        cache(root);Path environment=root.resolve(PythonRequirements.ENVIRONMENT);
        try(var channel=FileChannel.open(root.resolve(".bhash/python-setup.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE)){
            FileLock lock;try{lock=channel.tryLock();}catch(OverlappingFileLockException busy){lock=null;}
            if(lock==null)throw new IOException("Another Python setup is active for this project");
            final var acquired=lock;
            try(acquired) {
                boolean exists=Files.exists(environment,LinkOption.NOFOLLOW_LINKS);
                if(exists) {
                    Path marker=environment.resolve(PythonRequirements.MARKER);
                    if(!Files.isDirectory(environment,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(environment)||!environment.toRealPath().startsWith(root.toRealPath())
                            ||!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS)||Files.size(marker)>65536)
                        throw new IOException("Refusing to modify an unmanaged Python environment: "+environment);
                    try{if(!"bhash-python".equals(JsonParser.parseString(Files.readString(marker)).getAsJsonObject().get("managedBy").getAsString()))throw new IllegalArgumentException();}
                    catch(RuntimeException invalid){throw new IOException("Refusing to modify an unmanaged Python environment: "+environment);}
                }
                Path executable=PythonRequirements.executable(environment);
                String base=requested!=null?PythonRequirements.absolute(requested).toString():System.getenv("BHASH_PYTHON");
                if(base!=null&&!base.isBlank())base=PythonRequirements.absolute(base).toString();
                else base=System.getProperty("os.name").startsWith("Windows")?"python":"python3";
                // Invalidate an owned environment before any operation that can fail.
                if(exists)stamp(environment,requirements,false);
                // A new environment probes its base before creating the directory.
                if(!Files.isRegularFile(executable))probe(base,new PythonRequirements(requirements.version(),new TreeMap<>(),new TreeMap<>()));
                else if(Files.isRegularFile(executable))probe(executable.toString(),new PythonRequirements(requirements.version(),new TreeMap<>(),new TreeMap<>()));
                if(!exists){Files.createDirectories(environment);stamp(environment,requirements,false);}
                if(!Files.isRegularFile(executable))process(List.of(base,"-I","-B","-m","venv",environment.toString()),300);
                // A failed/interrupted ensurepip can leave a valid interpreter without pip.
                String available=process(List.of(executable.toString(),"-I","-B","-c","import importlib.util;print(importlib.util.find_spec('pip') is not None)"),60).strip();
                if(!available.equals("True"))process(List.of(executable.toString(),"-I","-B","-m","ensurepip","--upgrade"),300);
                if(!requirements.packages().isEmpty()) {
                    var command=new ArrayList<>(List.of(executable.toString(),"-I","-B","-m","pip","--isolated","--disable-pip-version-check","install","--only-binary=:all:","--no-deps"));
                    if(offline){command.add("--no-index");if(wheels!=null){command.add("--find-links");command.add(wheels.toString());}}
                    requirements.packages().forEach((name,version)->command.add(name+"=="+version));
                    process(command,600);
                }
                var report=probe(executable.toString(),requirements);health(executable);
                stamp(environment,requirements,true);return new DesktopSetup(executable,report);
            }
        }
    }
    private static void stamp(Path environment,PythonRequirements requirements,boolean ready) throws IOException {
        var value=new JsonObject();value.addProperty("managedBy","bhash-python");value.addProperty("ready",ready);value.add("requirements",requirements.desktop());write(environment.resolve(PythonRequirements.MARKER),value);
    }
    private static void write(Path path,JsonObject value) throws IOException {
        if(Files.isSymbolicLink(path))throw new IOException("Python setup files must not be symbolic links");
        Path temporary=Files.createTempFile(path.getParent(),".python-",".json");
        try{Files.writeString(temporary,value+"\n");Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        finally{Files.deleteIfExists(temporary);}
    }
    private static JsonObject probe(String executable,PythonRequirements requirements) throws IOException {
        String source;try(var input=PythonCommands.class.getResourceAsStream("/dev/bhash/python/environment.py")){
            if(input==null)throw new IOException("Missing Python environment inspection resource");source=new String(input.readAllBytes(),StandardCharsets.UTF_8);
        }
        String expected=Base64.getEncoder().encodeToString(requirements.desktop().toString().getBytes(StandardCharsets.UTF_8));
        source+="\nimport json,base64\nprint(json.dumps(environment_report(json.loads(base64.b64decode('"+expected+"')))))\n";
        String bootstrap="exec(__import__('base64').b64decode('"+Base64.getEncoder().encodeToString(source.getBytes(StandardCharsets.UTF_8))+"'))";
        String result=process(List.of(executable,"-I","-B","-X","utf8","-c",bootstrap),60);
        try{return JsonParser.parseString(result.strip()).getAsJsonObject();}catch(RuntimeException invalid){throw new IOException("Invalid Python environment inspection response",invalid);}
    }
    private static String process(List<String> command,int seconds) throws IOException {
        var process=new ProcessBuilder(command).redirectErrorStream(true).start();
        var captured=new ByteArrayOutputStream();
        var reader=new Thread(()->{try(var input=process.getInputStream()){byte[] buffer=new byte[4096];int count;while((count=input.read(buffer))>=0){synchronized(captured){if(captured.size()+count>65536)captured.reset();captured.write(buffer,0,count);}}}catch(IOException ignored){}},"bhash-python-setup-output");
        reader.setDaemon(true);reader.start();
        try {
            if(!process.waitFor(seconds,TimeUnit.SECONDS))throw new IOException("Python environment command timed out after "+seconds+" seconds");
            reader.join(5000);String output;synchronized(captured){output=captured.toString(StandardCharsets.UTF_8);}
            if(process.exitValue()!=0)throw new IOException("Python environment command failed (exit "+process.exitValue()+"): "+output.strip());return output;
        }catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IOException("Python environment command interrupted",interrupted);}
        finally{if(process.isAlive()){process.descendants().forEach(child->child.destroyForcibly());process.destroyForcibly();}}
    }
}
