// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import com.google.gson.Gson;
import dev.bhash.backend.clr.ClrCompiler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@EnabledIf("dotnetAvailable")
class ClrPythonInteropTest {
    @TempDir Path directory;
    private static final Gson JSON=new Gson();
    private static final Path EXAMPLES=Path.of("src/test/resources/python");
    static boolean dotnetAvailable() { return ClrCompilerTest.dotnetAvailable(); }
    private String python() {
        String value=System.getenv("BHASH_TEST_PYTHON");
        assumeTrue(value!=null&&!value.isBlank(),"Set BHASH_TEST_PYTHON to opt in");
        return value;
    }
    private Path compile(String source) throws Exception {
        Path output=directory.resolve("application");new ClrCompiler().compile("test.bhash",source,output);return output;
    }
    private String run(Path output,String python,Map<String,String> environment) throws Exception {
        var builder=new ProcessBuilder(ClrCompiler.executable(),output.resolve("BhashProgram.dll").toAbsolutePath().toString())
            .directory(directory.toFile()).redirectErrorStream(true);
        builder.environment().remove("BHASH_PYTHON");builder.environment().remove("BHASH_PYTHON_TIMEOUT_MS");
        if(python!=null)builder.environment().put("BHASH_PYTHON",python);
        builder.environment().putAll(environment);
        var process=builder.start();
        try {
            assertTrue(process.waitFor(60,TimeUnit.SECONDS),"CLR Python application timed out");
            String text=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8).replace("\r\n","\n");
            assertEquals(0,process.exitValue(),text);return text;
        } finally { process.destroyForcibly(); }
    }
    private void stopped(long pid) throws Exception {
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false)&&System.nanoTime()<end)Thread.sleep(25);
        assertFalse(ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false),"Python process survived application exit: "+pid);
    }
    @Test void workerIsEmbeddedOnlyWhenUsedAndPublishedOutputIsPortable() throws Exception {
        String interpreter=python();var compiler=new ClrCompiler();Path output=directory.resolve("application");
        String plain="फलन मुख्य() -> शून्य { लिखो(\"BhashPython.pythonCall\"); }";
        compiler.compile("plain.bhash",plain,output);
        assertFalse(new String(Files.readAllBytes(output.resolve("BhashProgram.dll")),StandardCharsets.ISO_8859_1).contains("BhashPython.worker"));
        compiler.compile("python.bhash","""
            आयात मानक.पाइथन;
            फलन मुख्य() -> शून्य { लिखो(पाइथन.आह्वान("math","sqrt","[9]")); }
            """,output);
        assertTrue(new String(Files.readAllBytes(output.resolve("BhashProgram.dll")),StandardCharsets.ISO_8859_1).contains("BhashPython.worker"));
        Path relocated=directory.resolve("relocated");Files.move(output,relocated);
        assertEquals("3.0\n",run(relocated,interpreter,Map.of()));
        compiler.compile("plain.bhash",plain,relocated);
        assertFalse(new String(Files.readAllBytes(relocated.resolve("BhashProgram.dll")),StandardCharsets.ISO_8859_1).contains("BhashPython.worker"));
    }
    @Test void existingObjectBindingsExecuteOnClr() throws Exception {
        String interpreter=python();
        assertEquals("\"नमस्ते\"\n[1,2,3]\n७.०\nnull\n३.०\nmissing\nreleased\n",
            run(compile(Files.readString(EXAMPLES.resolve("objects.bhash"))),interpreter,Map.of()));
    }
    @Test void statisticsUseConfiguredCPythonAndOptionalNumpy() throws Exception {
        String interpreter=python();
        String numpy="1".equals(System.getenv("BHASH_TEST_NUMPY"))
            ? "लिखो(सांख्यिकी.अंकगणितीयमाध्य(नमूना) == ३.०); लिखो(सांख्यिकी.प्रसरण(नमूना) > ४.०);" : "";
        assertEquals("सत्य\nसत्य\nसत्य\n"+(numpy.isEmpty()?"":"सत्य\nसत्य\n"),run(compile("""
            आयात मानक.सांख्यिकी;
            फलन मुख्य() -> शून्य {
                स्थिर नमूना = नया सूची<दशमलव>{१.०,२.०,६.०};
                लिखो(सांख्यिकी.माध्य(नमूना) == ३.०);
                लिखो(सांख्यिकी.माध्यिका(नमूना) == २.०);
                लिखो(सांख्यिकी.मानकविचलन(नमूना) > २.०);
                NUMPY
            }
            """.replace("NUMPY",numpy)),interpreter,Map.of()));
    }
    @Test void pandasObjectBindingsExecuteOnClr() throws Exception {
        String interpreter=python();assumeTrue("1".equals(System.getenv("BHASH_TEST_PANDAS")));
        assertEquals("[2,2]\n[{\"क्षेत्र\":\"उत्तर\",\"राशि\":20},{\"क्षेत्र\":\"दक्षिण\",\"राशि\":5}]\n",
            run(compile(Files.readString(EXAMPLES.resolve("objects-pandas.bhash"))),interpreter,Map.of()));
    }
    @Test void declarationsAreStrictAndDoNotRequirePython() throws Exception {
        var invalid=List.of(
            "{\"module\":\"math\",\"module\":\"time\",\"function\":\"sqrt\",\"parameters\":[],\"result\":\"json\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[],\"result\":\"json\",\"extra\":1}",
            "{\"module\":\"math\",\"function\":\"sqrt.x\",\"parameters\":[],\"result\":\"json\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[{\"name\":\"x\",\"name\":\"y\",\"type\":\"json\"}],\"result\":\"json\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[{\"name\":\"x\",\"type\":\"json\"},\"json\"],\"result\":\"json\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[{\"name\":\"x\",\"type\":\"json\"},{\"name\":\"x\",\"type\":\"json\"}],\"result\":\"json\"}",
            "{\"operation\":\"construct\",\"module\":\"builtins\",\"function\":\"list\",\"parameters\":[],\"result\":\"json\"}",
            "{\"operation\":\"method\",\"function\":\"sort\",\"parameters\":[\"json\"],\"result\":\"json\"}",
            "{\"operation\":\"getattr\",\"module\":\"builtins\",\"function\":\"x\",\"parameters\":[\"handle\"],\"result\":\"json\"}",
            "{\"operation\":\"setattr\",\"function\":\"x\",\"parameters\":[\"handle\",\"json\"],\"result\":\"handle\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[],\"result\":\"number\",\"resultShape\":\"map\"}",
            "{\"module\":\"math\",\"function\":\"sqrt\",\"parameters\":[],\"result\":\"json\",\"resultShape\":\"list//map\"}"
        );
        var source=new StringBuilder("आयात मानक.पाइथनबंधन; फलन मुख्य() -> शून्य {\n");
        for(String value:invalid)source.append("प्रयास { पाइथनबंधन.घोषितकरो(").append(JSON.toJson(value))
            .append("); लिखो(\"accepted\"); } पकड़ो (दोष: अपवाद) { लिखो(\"rejected\"); }\n");
        source.append("पाइथनबंधन.घोषितकरो(\"{\\\"module\\\":\\\"math\\\",\\\"function\\\":\\\"sqrt\\\",\\\"parameters\\\":[\\\"json\\\"],\\\"result\\\":\\\"number\\\"}\"); लिखो(\"declared\"); }");
        assertEquals("rejected\n".repeat(invalid.size())+"declared\n",run(compile(source.toString()),null,Map.of()));
    }
    @Test void configurationErrorsAndMethodTimeoutFailClosed() throws Exception {
        String interpreter=python();
        var output=compile("""
            आयात मानक.पाइथन; आयात मानक.पाइथनबंधन; आयात मानक.पाइथनवस्तु;
            फलन मुख्य() -> शून्य {
                प्रयास {
                    लिखो(पाइथन.आह्वान("os","getpid","[]"));
                    स्थिर बनाओ = पाइथनबंधन.घोषितकरो("{\\"operation\\":\\"construct\\",\\"module\\":\\"threading\\",\\"function\\":\\"Event\\",\\"parameters\\":[],\\"result\\":\\"handle\\"}");
                    स्थिर रुको = पाइथनबंधन.घोषितकरो("{\\"operation\\":\\"method\\",\\"function\\":\\"wait\\",\\"parameters\\":[\\"handle\\",{\\"name\\":\\"timeout\\",\\"type\\":\\"json\\"}],\\"result\\":\\"json\\"}");
                    स्थिर वस्तु = पाइथनबंधन.वस्तुपाओ(बनाओ,"[]",नया सूची<पाइथनवस्तु>());
                    प्रयास { पाइथनबंधन.पाठपाओ(रुको,"[60]",नया सूची<पाइथनवस्तु>{वस्तु}); }
                    अंततः { पाइथनवस्तु.बंदकरो(वस्तु); }
                } पकड़ो (दोष: अपवाद) { लिखो(दोष.संदेश); }
                प्रयास { पाइथन.आह्वान("math","sqrt","[9]"); }
                पकड़ो (दोष: अपवाद) { लिखो(दोष.संदेश); }
            }
            """);
        assertTrue(run(output,null,Map.of()).contains("Set BHASH_PYTHON"));
        assertTrue(run(output,"relative/python",Map.of()).contains("absolute path"));
        assertTrue(run(output,interpreter,Map.of("BHASH_PYTHON_TIMEOUT_MS","0")).contains("positive int32"));
        var lines=run(output,interpreter,Map.of("BHASH_PYTHON_TIMEOUT_MS","5000")).lines().toList();
        assertEquals(3,lines.size(),lines.toString());
        assertEquals("Python request timed out",lines.get(1));assertEquals("Python session is closed",lines.get(2));
        stopped(Long.parseLong(lines.get(0)));
    }
    @Test void frameLimitsAndWorkerErrorsAllowRecovery() throws Exception {
        String interpreter=python();
        String deep="[".repeat(64)+"0"+"]".repeat(64);
        assertEquals("request\nresponse\nerror\n3.0\ndeep request\n"+deep+"\n",run(compile("""
            आयात मानक.पाइथन; आयात मानक.पाठ्य;
            फलन मुख्य() -> शून्य {
                प्रयास { पाइथन.आह्वान("builtins","str","[\\""+पाठ्य.दोहराओ("अ",४०००००)+"\\"]"); }
                पकड़ो (दोष: अपवाद) { लिखो("request"); }
                प्रयास { पाइथन.आह्वान("operator","mul","[\\"x\\",1048576]"); }
                पकड़ो (दोष: अपवाद) { लिखो("response"); }
                प्रयास { पाइथन.आह्वान("math","sqrt","[-1]"); }
                पकड़ो (दोष: अपवाद) { लिखो("error"); }
                लिखो(पाइथन.आह्वान("math","sqrt","[9]"));
                पाइथन.आह्वान("builtins","str",DEEP_ARGUMENTS);
                लिखो("deep request");
                लिखो(पाइथन.आह्वान("json","loads",DEEP_RESULT));
            }
            """.replace("DEEP_ARGUMENTS",JSON.toJson(deep))
                .replace("DEEP_RESULT",JSON.toJson(JSON.toJson(List.of(deep))))),interpreter,Map.of()));
    }
    private String childProgram(String interpreter,boolean crash) {
        String arguments=JSON.toJson(List.of(List.of(interpreter,"-I","-c","import time; time.sleep(60)")));
        String source="""
            आयात मानक.पाइथन; आयात मानक.पाइथनबंधन; आयात मानक.पाइथनवस्तु;
            फलन मुख्य() -> शून्य {
                लिखो(पाइथन.आह्वान("os","getpid","[]"));
                स्थिर बनाओ = पाइथनबंधन.घोषितकरो("{\\"operation\\":\\"construct\\",\\"module\\":\\"subprocess\\",\\"function\\":\\"Popen\\",\\"parameters\\":[\\"json\\"],\\"result\\":\\"handle\\"}");
                स्थिर पहचान = पाइथनबंधन.घोषितकरो("{\\"operation\\":\\"getattr\\",\\"function\\":\\"pid\\",\\"parameters\\":[\\"handle\\"],\\"result\\":\\"json\\"}");
                स्थिर बालक = पाइथनबंधन.वस्तुपाओ(बनाओ,ARGUMENTS,नया सूची<पाइथनवस्तु>());
                लिखो(पाइथनबंधन.पाठपाओ(पहचान,"[]",नया सूची<पाइथनवस्तु>{बालक}));
                पाइथनवस्तु.बंदकरो(बालक);
                WORKER_EXIT
            }
            """.replace("ARGUMENTS",JSON.toJson(arguments)).replace("WORKER_EXIT",crash?"""
                प्रयास { पाइथन.आह्वान("os","_exit","[17]"); }
                पकड़ो (दोष: अपवाद) { लिखो("closed"); }
                """:"");
        return source;
    }
    @Test void normalApplicationExitStopsWorkerAndItsChildren() throws Exception {
        String interpreter=python();String source=childProgram(interpreter,false);
        var lines=run(compile(source),interpreter,Map.of()).lines().toList();assertEquals(2,lines.size());
        for(String line:lines)stopped(Long.parseLong(line));
    }
    @Test void earlyWorkerExitAlsoStopsItsChildren() throws Exception {
        String interpreter=python();
        var lines=run(compile(childProgram(interpreter,true)),interpreter,Map.of()).lines().toList();
        assertEquals(3,lines.size(),lines.toString());assertEquals("closed",lines.get(2));
        for(String line:lines.subList(0,2))stopped(Long.parseLong(line));
    }
    @Test void workerExitInvalidatesTheSession() throws Exception {
        String interpreter=python();
        assertEquals("unavailable\nclosed\n",run(compile("""
            आयात मानक.पाइथन;
            फलन मुख्य() -> शून्य {
                प्रयास { पाइथन.आह्वान("os","_exit","[17]"); }
                पकड़ो (दोष: अपवाद) { लिखो("unavailable"); }
                प्रयास { पाइथन.आह्वान("math","sqrt","[9]"); }
                पकड़ो (दोष: अपवाद) { लिखो("closed"); }
            }
            """),interpreter,Map.of()));
    }
    @Test void asynchronousMainAlsoClosesThePythonWorker() throws Exception {
        String interpreter=python();
        var output=run(compile("""
            आयात मानक.पाइथन; आयात मानक.कार्य;
            असमकालिक फलन मुख्य() -> शून्य {
                प्रतीक्षा कार्य.विलंब(१);
                लिखो(पाइथन.आह्वान("os","getpid","[]"));
            }
            """),interpreter,Map.of());
        stopped(Long.parseLong(output.strip()));
    }
    @Test void repeatedStartupSupportsVirtualEnvironmentRedirectors() throws Exception {
        String interpreter=python();
        var output=compile("""
            आयात मानक.पाइथन;
            फलन मुख्य() -> शून्य { लिखो(पाइथन.आह्वान("os","getpid","[]")); }
            """);
        for(int attempt=0;attempt<8;attempt++)
            stopped(Long.parseLong(run(output,interpreter,Map.of()).strip()));
    }
}
