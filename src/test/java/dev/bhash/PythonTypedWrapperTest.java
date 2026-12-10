// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import dev.bhash.backend.CompilationException;
import dev.bhash.backend.ManagedEmitter;
import dev.bhash.backend.Target;
import dev.bhash.backend.jvm.JvmCompiler;
import dev.bhash.backend.clr.ClrCompiler;
import dev.bhash.frontend.ProjectLoader;
import dev.bhash.frontend.SourceFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PythonTypedWrapperTest {
    boolean clr() { return false; }
    boolean nativeTarget() { return false; }

    private void check(List<SourceFile> sources) throws CompilationException {
        if(nativeTarget())ManagedEmitter.core(sources);
        else ManagedEmitter.emit(sources,clr()?Target.CLR:Target.JVM);
    }
    private static final Path EXAMPLES = Path.of("src/test/resources/python");

    private List<SourceFile> sources(String body) throws Exception {
        String generated = Files.readString(EXAMPLES.resolve("typed-wrappers/src/generated.bhash"));
        return List.of(new SourceFile("generated.bhash", generated),
            new SourceFile("main.bhash", "आयात मानक.पाइथनवस्तु; फलन मुख्य() -> शून्य { " + body + " }"));
    }

    @Test
    void typedSignaturesRejectIncorrectArgumentsAndPrivateHelperAccess(@TempDir Path temp) throws Exception {
        for (String call : List.of(
                "पाइउदाहरण.वर्गमूल(\"nine\");",
                "पाइउदाहरण.वर्गमूल(९);",
                "पाइउदाहरण.क्रमित(नया सूची<पाठ>{\"one\"}, सत्य);",
                "पाइउदाहरण.क्रमित(नया सूची<पूर्णांक>{१}, १);",
                "पाइउदाहरण.जोड़ो(\"handle\", १);",
                "पाइउदाहरण.प्रतिलिपि(नया मानचित्र<पाठ,सूची<पाठ>>());",
                "पाइउदाहरण.आंतरिकपाइ_लिख0(९.०);")) {
            assertThrows(CompilationException.class,
                () -> check(sources(call)), call);
        }
    }

    @Test
    void generatedProjectsCompileWithoutStartingPython(@TempDir Path temp) throws Exception {
        var project = ProjectLoader.load(EXAMPLES.resolve("typed-wrappers"));
        if(nativeTarget()) {
            Path artifact=temp.resolve("typed-wrappers"+dev.bhash.backend.llvm.NativePlatform.executableSuffix());
            new dev.bhash.backend.llvm.NativeCompiler().compile(project.sources(), artifact);
            assertTrue(Files.isRegularFile(artifact));
        }else if(clr()) {
            new ClrCompiler().compile(project.sources(),temp.resolve("clr"));
            assertTrue(Files.isRegularFile(temp.resolve("clr/BhashProgram.dll")));
        }else {
            new JvmCompiler().compile(project.sources(), temp.resolve("valid.jar"));
            assertTrue(Files.isRegularFile(temp.resolve("valid.jar")));
        }
        assertTrue(ManagedEmitter.emit(project.sources(),Target.CLR).startsWith(ManagedEmitter.PYTHON_RUNTIME_HEADER));
        assertTrue(ManagedEmitter.emitForBrowser(project.sources()).startsWith(ManagedEmitter.PYTHON_RUNTIME_HEADER));
        assertTrue(ManagedEmitter.core(project.sources()).python());
    }

    @Test
    void bindingDeclarationsValidateWithoutAnInterpreter(@TempDir Path temp) throws Exception {
        var gson=new com.google.gson.Gson();
        String valid="{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[],\"result\":\"json\"}";
        var body=new StringBuilder("आयात मानक.पाइथनबंधन; फलन मुख्य()->शून्य {\n");
        body.append("स्थिर बंधन=पाइथनबंधन.घोषितकरो(").append(gson.toJson(valid)).append("); लिखो(\"declared\");\n");
        var invalid=List.of("{}", valid.replace("builtins", "bad-name"),
            valid.replace("\"parameters\":[]", "\"parameters\":[\"number\"]"),
            valid.replace("\"result\":\"json\"", "\"result\":\"json\",\"resultShape\":\"map//list\""),
            valid.replace("\"result\":\"json\"", "\"result\":\"json\",\"operation\":\"construct\""),
            valid.replace("\"parameters\":[]", "\"parameters\":[{\"name\":\"x\",\"type\":\"json\"},\"json\"]"));
        for(String declaration:invalid)body.append("प्रयास { पाइथनबंधन.घोषितकरो(")
            .append(gson.toJson(declaration)).append("); लिखो(\"accepted\"); } पकड़ो (दोष:अपवाद) { लिखो(\"rejected\"); }\n");
        body.append("}");
        assertEquals("declared\n"+"rejected\n".repeat(invalid.size()),
            execute(temp,List.of(new SourceFile("declarations.bhash",body.toString())),null,false));
    }

    @Test
    void typedStandardLibraryExampleExecutes(@TempDir Path temp) throws Exception {
        requirePython();
        assertEquals(expected("typed-wrappers"), execute(temp, ProjectLoader.load(EXAMPLES.resolve("typed-wrappers")).sources()));
    }

    @Test
    void directPythonCallsAndStatisticsMatchDesktopContracts(@TempDir Path temp) throws Exception {
        requirePython();
        var source = new SourceFile("direct.bhash", """
            आयात मानक.पाइथन;
            आयात मानक.सांख्यिकी;
            फलन मुख्य() -> शून्य {
                लिखो(पाइथन.आह्वान("math", "sqrt", "[9]"));
                लिखो(सांख्यिकी.माध्य(नया सूची<दशमलव>{१.०, २.०, ३.०}));
                प्रयास { पाइथन.आह्वान("math", "sqrt", "[]"); }
                पकड़ो (दोष: अपवाद) { लिखो("rejected"); }
                लिखो(पाइथन.आह्वान("math", "sqrt", "[16]"));
            }
            """);
        assertEquals("3.0\n२.०\nrejected\n4.0\n", execute(temp, List.of(source)));
    }

    @Test
    void timedOutWorkerInvalidatesHandlesAndAllowsIdempotentRelease(@TempDir Path temp) throws Exception {
        requirePython();
        var fixture = EXAMPLES.resolve("timeout.bhash");
        var source = new SourceFile(fixture.toString(), Files.readString(fixture));
        assertEquals("Python request timed out\nPython session is closed\nclosed\n",
            execute(temp, List.of(source), "3000"));
    }

    @Test
    void nullableValuesAndPythonDefaultsExecuteWithStrictTypes(@TempDir Path temp) throws Exception {
        requirePython();
        assertEquals(expected("typed-wrappers-nullable"),
            execute(temp, ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-nullable")).sources()));
    }

    @Test
    void structuredRecordsCopyDictionariesAndReadDataclassesWithRecovery(@TempDir Path temp) throws Exception {
        requirePython();
        assertEquals(expected("typed-wrappers-records"),
            execute(temp,ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-records")).sources()));
    }

    @Test
    void tuplesNamedTuplesAndEnumsConvertNestedNullableValues(@TempDir Path temp) throws Exception {
        requirePython();
        assertEquals(expected("typed-wrappers-tuples-enums"),
            execute(temp,ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-tuples-enums")).sources()));
    }

    @Test
    void tupleAndEnumSignaturesRejectWrongRecordsNumbersAndNull() throws Exception {
        var generated=ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-tuples-enums")).sources().stream()
            .filter(s->s.name().endsWith("generated.bhash")).findFirst().orElseThrow();
        for(String call:List.of("पाइप्रकार.अंक(२००);", "पाइप्रकार.अंक(रिक्त);",
                "पाइप्रकार.पतापाठ(नया खंड(१.०,२));", "पाइप्रकार.पतापाठ(रिक्त);",
                "स्थिर फल:पूर्णांक=पाइप्रकार.स्थिति(२००);")) {
            var sources=List.of(generated,new SourceFile("main.bhash","फलन मुख्य()->शून्य {"+call+"}",true));
            assertThrows(CompilationException.class,()->check(sources),call);
        }
        assertTrue(ManagedEmitter.emitForBrowser(ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-tuples-enums")).sources())
            .startsWith(ManagedEmitter.PYTHON_RUNTIME_HEADER));
    }

    @Test
    void namedRecordsRejectMapsWrongRecordsAndNullAtCompileTime() throws Exception {
        var generated=ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-records")).sources().stream()
            .filter(s->s.name().endsWith("generated.bhash")).findFirst().orElseThrow();
        for(String call:List.of("पाइअभिलेख.प्रतिलिपि(नया मानचित्र<पाठ,सर्ववस्तु>());",
                "पाइअभिलेख.प्रतिलिपि(नया बिंदु(१.०,२.०));", "पाइअभिलेख.प्रतिलिपि(रिक्त);",
                "स्थिर फल:बिंदु=पाइअभिलेख.पढ़ो(\"{}\");")) {
            var sources=List.of(generated,new SourceFile("main.bhash","फलन मुख्य()->शून्य {"+call+"}",true));
            assertThrows(CompilationException.class,()->check(sources),call);
        }
        assertTrue(ManagedEmitter.emitForBrowser(ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-records")).sources())
            .startsWith(ManagedEmitter.PYTHON_RUNTIME_HEADER));
    }

    @Test
    void typedNumpyArraysExecuteWithBinaryBoundsAndCopying(@TempDir Path temp) throws Exception {
        requirePython();
        assumeTrue("1".equals(System.getenv("BHASH_TEST_NUMPY")), "Set BHASH_TEST_NUMPY=1 to opt in");
        assertEquals(expected("typed-wrappers-arrays"),
            execute(temp,ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-arrays")).sources()));
    }

    @Test
    void typedArraysRejectWrongElementTypesAndNestedOrNullableInputs() throws Exception {
        var generated=ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-arrays")).sources().stream()
            .filter(s->s.name().endsWith("generated.bhash")).findFirst().orElseThrow();
        for(String call:List.of("पाइसरणी.पूर्णांकप्रतिलिपि(नया दशमलव[०]);",
                "पाइसरणी.पूर्णांकप्रतिलिपि(नया पूर्णांक[०][०]);",
                "पाइसरणी.पूर्णांकप्रतिलिपि(नया सूची<पूर्णांक>());",
                "पाइसरणी.पूर्णांकप्रतिलिपि(रिक्त);",
                "पाइसरणी.दशमलवप्रतिलिपि(नया पूर्णांक[०]);")) {
            var sources=List.of(generated,new SourceFile("main.bhash","फलन मुख्य()->शून्य {"+call+"}",true));
            assertThrows(CompilationException.class,()->check(sources),call);
        }
    }

    @Test
    void typedNumpyMatricesExecuteAcrossShapesAndBinaryBounds(@TempDir Path temp) throws Exception {
        requirePython();
        assumeTrue("1".equals(System.getenv("BHASH_TEST_NUMPY")), "Set BHASH_TEST_NUMPY=1 to opt in");
        assertEquals(expected("typed-wrappers-matrices"),
            execute(temp,ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-matrices")).sources()));
        var example=Path.of("examples/python-matrices");
        assertEquals(Files.readString(example.resolve("expected.txt")).replace("\r\n","\n"),
            execute(Files.createDirectories(temp.resolve("example")),ProjectLoader.load(example).sources()));
    }

    @Test
    void projectRequirementsAreEmbeddedAndCheckedOnExecution(@TempDir Path temp) throws Exception {
        requirePython();
        assumeTrue("1".equals(System.getenv("BHASH_TEST_PANDAS")), "Use the pinned plotting environment with packaging==25.0");
        assertEquals(expected("project-environment"),execute(temp,ProjectLoader.load(EXAMPLES.resolve("project-environment")).sources()));
    }

    @Test
    void typedMatricesRejectWrongRankElementsAndNullRows() throws Exception {
        var generated=ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-matrices")).sources().stream()
            .filter(s->s.name().endsWith("generated.bhash")).findFirst().orElseThrow();
        for(String call:List.of("पाइआव्यूह.अंकप्रतिलिपि(नया पूर्णांक[०]);",
                "पाइआव्यूह.अंकप्रतिलिपि(नया दशमलव[][]{});",
                "पाइआव्यूह.अंकप्रतिलिपि(नया पूर्णांक[][][]{});",
                "पाइआव्यूह.अंकप्रतिलिपि(रिक्त);",
                "पाइआव्यूह.अंकप्रतिलिपि(नया पूर्णांक[][]{रिक्त});")) {
            var sources=List.of(generated,new SourceFile("main.bhash","फलन मुख्य()->शून्य {"+call+"}",true));
            assertThrows(CompilationException.class,()->check(sources),call);
        }
    }

    @Test
    void nullableSignaturesAndOptionalOverloadsRejectIncorrectCalls() throws Exception {
        var generated=ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-nullable")).sources().stream()
            .filter(s->s.name().endsWith("generated.bhash")).findFirst().orElseThrow();
        for(String call:List.of("पाइवैकल्पिक.अंक();", "पाइवैकल्पिक.पाठबनाओ(१);",
                "पाइवैकल्पिक.जटिल(रिक्त);", "पाइवैकल्पिक.जटिल(१.०,२.०,३.०);",
                "पाइवैकल्पिक.क्रमित(नया सूची<पूर्णांक>(),रिक्त);",
                "पाइवैकल्पिक.निकालो();", "स्थिर अंक:पूर्णांक=पाइवैकल्पिक.अंक(\"null\");")) {
            var sources=List.of(generated,new SourceFile("main.bhash",
                "फलन मुख्य()->शून्य {"+call+"}",true));
            assertThrows(CompilationException.class,()->check(sources),call);
        }
    }

    @Test
    void typedPandasExampleExecutes(@TempDir Path temp) throws Exception {
        requirePython();
        assumeTrue("1".equals(System.getenv("BHASH_TEST_PANDAS")), "Set BHASH_TEST_PANDAS=1 to opt in");
        assertEquals(expected("typed-wrappers-pandas"),
            execute(temp, ProjectLoader.load(EXAMPLES.resolve("typed-wrappers-pandas")).sources()));
    }

    @Test
    void resultContractsRejectWrongTypesRangesAndNestedElementsWithoutLosingTheSession(@TempDir Path temp) throws Exception {
        requirePython();
        var invalid = List.of(
            "पाइउदाहरण.जेसनसेअंक(\"true\")",
            "पाइउदाहरण.जेसनसेअंक(\"3.0\")",
            "पाइउदाहरण.जेसनसेअंक(\"null\")",
            "पाइउदाहरण.जेसनसेअंक(\"9223372036854775808\")",
            "पाइउदाहरण.जेसनसेसूची(\"[1,true]\")",
            "पाइउदाहरण.जेसनसेसूची(\"[null]\")",
            "पाइउदाहरण.जेसनसेसूची(\"{}\")",
            "पाइउदाहरण.जेसनसेमानचित्र(\"{\\\"x\\\":false}\")",
            "पाइउदाहरण.जेसनसेमानचित्र(\"[]\")",
            "पाइउदाहरण.पाइथनसेमानचित्र(\"{1:7}\")",
            "पाइउदाहरण.पाइथनसेमानचित्र(\"{True:7}\")",
            "पाइउदाहरण.पाइथनसेमानचित्र(\"{None:7}\")",
            "पाइउदाहरण.पाइथनसेमानचित्र(\"{1.5:7}\")",
            "पाइउदाहरण.पाइथनसेमानचित्र(\"{1:7,'1':8}\")",
            "पाइउदाहरण.पाइथनसेसूची(\"[{1:7}]\")",
            "पाइउदाहरण.पाइथनसेसमूह(\"{'x':{1:7}}\")",
            "पाइउदाहरण.जेसनसेपाठ(\"null\")",
            "पाइउदाहरण.जेसनसेशून्य(\"0\")",
            "पाइउदाहरण.क्रमित(खालीसूची, सत्य)",
            "पाइउदाहरण.प्रतिलिपि(खालीमानचित्र)",
            "पाइउदाहरण.जोड़ो(खालीवस्तु, १)",
            "पाइउदाहरण.वर्गमूल(-१.०)"
        );
        var body = new StringBuilder("""
            स्थिर खालीसूची: सूची<पूर्णांक> = रिक्त;
            स्थिर खालीमानचित्र: मानचित्र<पाठ,सूची<पूर्णांक>> = रिक्त;
            स्थिर खालीवस्तु: पाइथनवस्तु = रिक्त;
            """);
        for (String call : invalid) body.append("प्रयास { ").append(call)
            .append("; लिखो(\"accepted\"); } पकड़ो (दोष: अपवाद) { लिखो(\"rejected\"); }\n");
        body.append("""
            लिखो(पाइउदाहरण.जेसनसेअंक("-9223372036854775808"));
            लिखो(पाइउदाहरण.पाठलो("a\\\"b\\nहिन्दी") == "a\\\"b\\nहिन्दी");
            लिखो(पाइउदाहरण.वर्गमूल(९.०));
            लिखो(पाइउदाहरण.पाइथनसेसूची("[{'x':7}]")[०]["x"] == ७);
            स्थिर वस्तु = पाइउदाहरण.सूचीबनाओ(नया सूची<पूर्णांक>());
            पाइथनवस्तु.बंदकरो(वस्तु);
            प्रयास { पाइउदाहरण.जोड़ो(वस्तु, १); }
            पकड़ो (दोष: अपवाद) { लिखो("released"); }
            """);
        assertEquals("rejected\n".repeat(invalid.size()) + "-९२२३३७२०३६८५४७७५८०८\nसत्य\n३.०\nसत्य\nreleased\n",
            execute(temp, sources(body.toString())));
    }

    private void requirePython() {
        String python = System.getenv("BHASH_TEST_PYTHON");
        assumeTrue(python != null && !python.isBlank(), "Set BHASH_TEST_PYTHON to opt in");
    }

    private String expected(String example) throws Exception {
        return Files.readString(EXAMPLES.resolve(example).resolve("expected.txt")).replace("\r\n", "\n");
    }

    private String execute(Path directory, List<SourceFile> sources) throws Exception {
        return execute(directory,sources,null);
    }

    private String execute(Path directory, List<SourceFile> sources, String timeout) throws Exception {
        return execute(directory,sources,timeout,true);
    }

    private String execute(Path directory, List<SourceFile> sources, String timeout, boolean python) throws Exception {
        Path jar = directory.resolve("typed-wrappers.jar");
        ProcessBuilder builder;
        if(nativeTarget()) {
            Path artifact=directory.resolve("typed-wrappers"+dev.bhash.backend.llvm.NativePlatform.executableSuffix());
            new dev.bhash.backend.llvm.NativeCompiler().compile(sources, artifact);
            builder=new ProcessBuilder(artifact.toString());
            builder.environment().put("BHASH_GC_STRESS","1");
        }else if(clr()) {
            Path output=directory.resolve("clr");new ClrCompiler().compile(sources,output);
            builder=new ProcessBuilder(ClrCompiler.executable(),output.resolve("BhashProgram.dll").toString());
        }else {
            new JvmCompiler().compile(sources, jar);
            builder=new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dfile.encoding=UTF-8", "-jar", jar.toString());
        }
        builder.redirectErrorStream(true);
        builder.environment().remove("BHASH_PYTHON_TIMEOUT_MS");
        if(timeout!=null){
            builder.environment().put("BHASH_PYTHON_TIMEOUT_MS",timeout);
            if(!clr() && !nativeTarget())builder.command().add(1,"-Dbhash.python.timeoutMillis="+timeout);
        }
        if(python)builder.environment().put("BHASH_PYTHON", System.getenv("BHASH_TEST_PYTHON"));
        else {builder.environment().remove("BHASH_PYTHON");builder.environment().remove("BHASH_PYTHON_PROJECT");}
        var process = builder.start();
        try {
            assertTrue(process.waitFor(60, TimeUnit.SECONDS));
            String result = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), result);
            return result;
        } finally { process.destroyForcibly(); }
    }
}
