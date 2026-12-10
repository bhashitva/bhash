// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import dev.bhash.cli.Main;
import dev.bhash.frontend.*;
import dev.bhash.python.*;
import dev.bhash.backend.jvm.JvmCompiler;
import dev.bhash.backend.clr.ClrCompiler;
import dev.bhash.backend.wasm.WasmCompiler;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PythonProjectEnvironmentTest {
    private static final String PROGRAM="आयात मानक.पाइथन; फलन मुख्य()->शून्य { लिखो(पाइथन.आह्वान(\"bhash_env_fixture\",\"value\",\"[]\") == \"7\"); }";
    private record Result(int status,String output){}
    private static Result cli(String...args){var bytes=new ByteArrayOutputStream();var output=new PrintStream(bytes,true,StandardCharsets.UTF_8);int code=Main.run(args,output,output);return new Result(code,bytes.toString(StandardCharsets.UTF_8));}
    private static Path project(Path directory,String requirements) throws Exception {
        Files.createDirectories(directory.resolve("src"));Files.writeString(directory.resolve("src/main.bhash"),PROGRAM);
        Files.writeString(directory.resolve("bhash.project"),"name=python-environment\nsources=src\n"+requirements);return directory;
    }
    @Test void validatesExactPinsAndNormalizesDistributionNames(@TempDir Path temp) throws Exception {
        var root=project(temp,"python.version=3.11\npython.package.Some_Package=01.02.003\npython.browser.package.numpy=2.2.5\n");
        var spec=PythonProjects.requirements(root);
        assertEquals("1.2.3",spec.packages().get("some-package"));assertEquals("2.2.5",spec.browser().get("numpy"));
        assertEquals(spec,PythonRequirements.parse(spec.json().toString()));
        assertEquals(spec,ProjectLoader.load(root).sources().get(0).python());
        assertTrue(PythonRequirements.versionsEqual("025.0","25.0.0"));
        assertTrue(PythonRequirements.versionsEqual("01.2RC01.post00.dev000","1.2rc1.post0.dev0"));
        for(String other:List.of("25.1","25.0rc1","25.0.post0","25.0.dev0","25.0+local"))assertFalse(PythonRequirements.versionsEqual("25.0",other));
        for(String invalid:List.of("python.version=\n","python.version=3.9\n","python.version=>=3.11\n","python.package.numpy=>=2\n",
                "python.package.numpy=https://example.org/package.whl\n","python.package.numpy=2.2.6\npython.package.NumPy=2.2.6\n",
                "python.unknown=1\n","python.package.=1.0.0\n","python.package.numpy=1.0.0\npython.package.numpy=2.0.0\n")) {
            Files.writeString(root.resolve("bhash.project"),"name=invalid\nsources=src\n"+invalid);
            assertThrows(IOException.class,()->PythonProjects.requirements(root),invalid);
        }
    }
    @Test void conflictingLibraryRequirementsAreRejected() {
        var first=new PythonRequirements("3.11",new TreeMap<>(Map.of("numpy","2.2.6")),new TreeMap<>());
        var second=new PythonRequirements("3.11",new TreeMap<>(Map.of("numpy","2.2.5")),new TreeMap<>());
        assertThrows(IllegalArgumentException.class,()->PythonRequirements.merge(List.of(first,second)));
        assertEquals(first,PythonRequirements.merge(List.of(first,first)));
        assertThrows(IllegalArgumentException.class,()->PythonRequirements.merge(List.of(first,new PythonRequirements("3.12",new TreeMap<>(),new TreeMap<>()))));
    }
    @Test void lockedSourceLibrariesContributeTheirPythonRequirements(@TempDir Path temp) throws Exception {
        var root=project(temp.resolve("app"),"python.version=3.11\npython.package.numpy=2.2.6\npython.package.packaging=25.0\ndependency.helper.path=../lib\ndependency.helper.version=1.0.0\n");
        Path library=Files.createDirectories(temp.resolve("lib/src"));Files.writeString(library.resolve("helper.bhash"),"सार्वजनिक वर्ग सहायक {}");
        Path manifest=temp.resolve("lib/bhash.project");
        String metadata="name=python-env-helper\nkind=library\nversion=1.0.0\nsources=src\npython.package.packaging=25.0\n";
        Files.writeString(manifest,metadata);SourcePackages.manage(root,"lock",true);
        assertEquals(Map.of("numpy","2.2.6","packaging","25.0"),PythonProjects.requirements(root).packages());
        Files.writeString(manifest,metadata.replace("25.0","24.2"));SourcePackages.manage(root,"lock",true);
        assertTrue(assertThrows(IOException.class,()->PythonProjects.requirements(root)).getMessage().contains("Conflicting Python package versions"));
    }
    @Test void compilationEmbedsRequirementsWithoutSettingUpPython(@TempDir Path temp) throws Exception {
        var root=project(temp,"python.version=3.99\npython.package.missing-package=1.0.0\n");
        Path output=root.resolve("build/app.jar");new JvmCompiler().compile(ProjectLoader.load(root).sources(),output);
        assertFalse(Files.exists(root.resolve(".bhash")));
        try(var jar=new java.util.jar.JarFile(output.toFile());var input=jar.getInputStream(jar.getJarEntry("dev/bhash/python/project.json"))){
            assertEquals(PythonProjects.requirements(root),PythonRequirements.parse(new String(input.readAllBytes(),StandardCharsets.UTF_8)));
        }
    }
    @Test void nestedProjectsNeverBorrowAnAncestorEnvironment(@TempDir Path temp) throws Exception {
        var root=project(temp,"python.version=3.11\n");var spec=PythonProjects.requirements(root);
        Path environment=Files.createDirectories(root.resolve(PythonRequirements.ENVIRONMENT));
        Path interpreter=PythonRequirements.executable(environment);Files.createDirectories(interpreter.getParent());Files.writeString(interpreter,"not executed");
        Files.writeString(environment.resolve(PythonRequirements.MARKER),"{\"managedBy\":\"bhash-python\",\"ready\":true,\"requirements\":"+spec.desktop()+"}");
        assertEquals(interpreter,spec.interpreter(root,null));
        var child=project(root.resolve("child"),"python.version=3.11\n");
        assertThrows(IOException.class,()->spec.interpreter(child,null));
    }
    @Test void browserSetupAndDoctorAreOfflineAndDetectStaleOrUnavailablePackages(@TempDir Path temp) throws Exception {
        assertThrows(IOException.class,()->BrowserPythonPackages.resolve(new PythonRequirements("",new TreeMap<>(Map.of("affine-tests","2.4.0")),new TreeMap<>())));
        var root=project(temp,"python.version=3.11\npython.package.numpy=2.2.6\n");
        var bad=cli("python","doctor",root.toString(),"--target","wasm-browser");
        assertEquals(2,bad.status);assertTrue(bad.output.contains("python.browser.package.numpy=2.2.5"),bad.output);
        assertFalse(Files.exists(root.resolve(".bhash")));
        Files.writeString(root.resolve("bhash.project"),"name=browser\nsources=src\npython.package.numpy=2.2.6\npython.browser.package.numpy=02.02.005.0\n");
        assertEquals(0,cli("python","setup",root.toString(),"--target","wasm-browser","--offline").status);
        Path receipt=root.resolve(".bhash/python-browser.json");var before=Files.readString(receipt);
        assertEquals(0,cli("python","doctor",root.toString(),"--target","wasm-browser","--json").status);assertEquals(before,Files.readString(receipt));
        Files.writeString(receipt,"{");assertEquals(2,cli("python","doctor",root.toString(),"--target","wasm-browser").status);Files.writeString(receipt,before);
        assertFalse(Files.exists(root.resolve(PythonRequirements.ENVIRONMENT)));
        Files.writeString(root.resolve("bhash.project"),"name=browser\nsources=src\npython.package.not-a-pyodide-package=1.0.0\n");
        var failure=assertThrows(IOException.class,()->new WasmCompiler().compile(ProjectLoader.load(root).sources(),root.resolve("web")));
        assertTrue(failure.getMessage().contains("not bundled"));assertFalse(Files.exists(root.resolve("web")));
        Files.writeString(root.resolve("bhash.project"),"name=browser\nsources=src\npython.package.packaging=24.2\n");
        assertEquals(2,cli("python","doctor",root.toString(),"--target","wasm-browser").status);
    }
    @Test void desktopSetupIsOfflineReusableAndRunsSelectedTargets(@TempDir Path temp) throws Exception {
        String base=System.getenv("BHASH_TEST_PYTHON");assumeTrue(base!=null&&!base.isBlank(),"Set BHASH_TEST_PYTHON to opt in");
        var root=project(temp.resolve("project"),"python.version=3.11\npython.package.bhash-env-fixture=01.00.000\n");
        Path wheels=Files.createDirectories(temp.resolve("wheels"));wheel(wheels,"1.0.0",false);
        var setup=cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString());
        assertEquals(0,setup.status,setup.output);
        var spec=PythonProjects.requirements(root);Path executable=PythonRequirements.executable(root.resolve(PythonRequirements.ENVIRONMENT));
        assertEquals(executable,spec.interpreter(root,null));
        assertEquals(0,cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString()).status);
        assertEquals(0,cli("python","doctor",root.toString(),"--python",executable.toString(),"--target","clr").status);
        Path outside=Files.createDirectories(temp.resolve("outside"));Path jar=root.resolve("build/app.jar");
        new JvmCompiler().compile(ProjectLoader.load(root).sources(),jar);
        var jvm=run(outside,null,java(),"-Dfile.encoding=UTF-8","-jar",jar.toString());assertEquals(0,jvm.status,jvm.output);assertEquals("सत्य\n",jvm.output);
        var cliJvm=run(outside,null,java(),"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),"dev.bhash.cli.Main","run",root.toString(),"--target","jvm","--null-safety","strict");
        assertEquals(0,cliJvm.status,cliJvm.output);assertEquals("सत्य\n",cliJvm.output);
        if(ClrCompilerTest.dotnetAvailable()) {
            Path output=root.resolve("build/clr");new ClrCompiler().compile(ProjectLoader.load(root).sources(),output);
            var clr=run(outside,null,ClrCompiler.executable(),output.resolve("BhashProgram.dll").toString());assertEquals(0,clr.status,clr.output);assertEquals("सत्य\n",clr.output);
            var cliClr=run(outside,null,java(),"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),"dev.bhash.cli.Main","run",root.toString(),"--target","clr");
            assertEquals(0,cliClr.status,cliClr.output);assertEquals("सत्य\n",cliClr.output);
        }
        if(Boolean.parseBoolean(System.getenv("BHASH_REQUIRE_NATIVE"))){
            var nativeOutput=root.resolve("build/app"+dev.bhash.backend.llvm.NativePlatform.executableSuffix());
            assertEquals(0,cli("python","doctor",root.toString(),"--target","native").status);
            new dev.bhash.backend.llvm.NativeCompiler().compile(ProjectLoader.load(root).sources(),nativeOutput);
            var nativeResult=run(outside,null,nativeOutput.toString());
            assertEquals(0,nativeResult.status,nativeResult.output);
            assertEquals("सत्य\n",nativeResult.output);
            var cliNative=run(outside,null,java(),"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),
                "dev.bhash.cli.Main","run",root.toString(),"--target","native");
            assertEquals(0,cliNative.status,cliNative.output);
            assertEquals("सत्य\n",cliNative.output);
        }
        Files.writeString(root.resolve("bhash.project"),"name=changed\nsources=src\npython.version=3.11\npython.package.bhash-env-fixture=1.0.1\n");
        assertThrows(IOException.class,()->PythonProjects.requirements(root).interpreter(root,null));
        var mismatch=cli("python","doctor",root.toString(),"--python",executable.toString());assertEquals(2,mismatch.status);assertTrue(mismatch.output.contains("mismatch"),mismatch.output);
        new JvmCompiler().compile(ProjectLoader.load(root).sources(),jar);
        var stale=run(outside,null,java(),"-Dfile.encoding=UTF-8","-jar",jar.toString());assertNotEquals(0,stale.status);assertTrue(stale.output.contains("requirements changed"),stale.output);
        var overridden=run(outside,executable.toString(),java(),"-Dfile.encoding=UTF-8","-jar",jar.toString());assertNotEquals(0,overridden.status);assertTrue(overridden.output.contains("mismatch"),overridden.output);
        wheel(wheels,"1.0.1",true);
        var broken=cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString());assertEquals(2,broken.status);assertTrue(broken.output.contains("missing"),broken.output);
        assertThrows(IOException.class,()->PythonProjects.requirements(root).ready(root.resolve(PythonRequirements.ENVIRONMENT)));
        Files.writeString(root.resolve("bhash.project"),"name=empty\nsources=src\npython.version=3.11\n");
        var emptyDoctor=cli("python","doctor",root.toString(),"--python",executable.toString());assertEquals(2,emptyDoctor.status);assertTrue(emptyDoctor.output.contains("missing-bhash-dependency"),emptyDoctor.output);
        var emptySetup=cli("python","setup",root.toString(),"--python",base,"--offline");assertEquals(2,emptySetup.status);assertTrue(emptySetup.output.contains("missing-bhash-dependency"),emptySetup.output);
        assertThrows(IOException.class,()->PythonProjects.requirements(root).ready(root.resolve(PythonRequirements.ENVIRONMENT)));
        Files.writeString(root.resolve("bhash.project"),"name=recovered\nsources=src\npython.version=3.11\npython.package.bhash-env-fixture=1.0.0\n");
        var recovered=cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString());assertEquals(0,recovered.status,recovered.output);
        PythonProjects.requirements(root).ready(root.resolve(PythonRequirements.ENVIRONMENT));
    }
    @Test void interruptedVenvRepairsPipAndProbeFailuresInvalidateReadiness(@TempDir Path temp) throws Exception {
        String base=System.getenv("BHASH_TEST_PYTHON");assumeTrue(base!=null&&!base.isBlank(),"Set BHASH_TEST_PYTHON to opt in");
        var root=project(temp.resolve("partial"),"python.version=3.11\npython.package.bhash-env-fixture=1.0.0\n");
        var spec=PythonProjects.requirements(root);Path environment=root.resolve(PythonRequirements.ENVIRONMENT);
        // This is the interpreter-without-pip state left by failed/interrupted ensurepip.
        var creation=run(temp,null,base,"-I","-B","-m","venv","--without-pip",environment.toString());assertEquals(0,creation.status,creation.output);
        Files.writeString(environment.resolve(PythonRequirements.MARKER),"{\"managedBy\":\"bhash-python\",\"ready\":false,\"requirements\":"+spec.desktop()+"}");
        Path wheels=Files.createDirectories(temp.resolve("wheels"));wheel(wheels,"1.0.0",false);
        var recovered=cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString());assertEquals(0,recovered.status,recovered.output);
        spec.ready(environment);
        Files.writeString(root.resolve("bhash.project"),"name=mismatch\nsources=src\npython.version=3.99\npython.package.bhash-env-fixture=1.0.0\n");
        var mismatch=cli("python","setup",root.toString(),"--python",base,"--offline","--wheelhouse",wheels.toString());assertEquals(2,mismatch.status);assertTrue(mismatch.output.contains("interpreter mismatch"),mismatch.output);
        assertThrows(IOException.class,()->spec.ready(environment));
    }
    @Test void setupRefusesUnmanagedEnvironmentsAndDoctorDoesNotCreateThem(@TempDir Path temp) throws Exception {
        var root=project(temp,"python.version=3.11\n");
        assertEquals(2,cli("python","doctor",root.toString()).status);assertFalse(Files.exists(root.resolve(".bhash")));
        Files.createDirectories(root.resolve(PythonRequirements.ENVIRONMENT));Files.writeString(root.resolve(PythonRequirements.ENVIRONMENT).resolve("keep.txt"),"user data");
        assertEquals(2,cli("python","setup",root.toString()).status);assertEquals("user data",Files.readString(root.resolve(PythonRequirements.ENVIRONMENT).resolve("keep.txt")));
    }
    private static String java(){return Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"java.exe":"java").toString();}
    private static Result run(Path directory,String interpreter,String...command) throws Exception {
        var builder=new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true);builder.environment().remove("BHASH_PYTHON");builder.environment().remove("BHASH_PYTHON_PROJECT");if(interpreter!=null)builder.environment().put("BHASH_PYTHON",interpreter);
        Path log=Files.createTempFile(directory,"application-",".log");builder.redirectOutput(log.toFile());var process=builder.start();
        try {assertTrue(process.waitFor(90,TimeUnit.SECONDS));return new Result(process.exitValue(),Files.readString(log).replace("\r\n","\n"));}finally{process.destroyForcibly();}
    }
    private static void wheel(Path directory,String version,boolean broken) throws Exception {
        String prefix="bhash_env_fixture-"+version+".dist-info/";var entries=new LinkedHashMap<String,String>();
        entries.put("bhash_env_fixture/__init__.py","def value():\n    return 7\n");
        entries.put(prefix+"METADATA","Metadata-Version: 2.1\nName: bhash-env-fixture\nVersion: "+version+"\n"+(broken?"Requires-Dist: missing-bhash-dependency==1.0.0\n":""));
        entries.put(prefix+"WHEEL","Wheel-Version: 1.0\nGenerator: Bhash-tests\nRoot-Is-Purelib: true\nTag: py3-none-any\n");
        String record=String.join("",entries.keySet().stream().map(name->name+",,\n").toList())+prefix+"RECORD,,\n";entries.put(prefix+"RECORD",record);
        try(var zip=new ZipOutputStream(Files.newOutputStream(directory.resolve("bhash_env_fixture-"+version+"-py3-none-any.whl")))){for(var entry:entries.entrySet()){zip.putNextEntry(new ZipEntry(entry.getKey()));zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));zip.closeEntry();}}
    }
}
