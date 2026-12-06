// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import com.google.gson.JsonPrimitive;
import com.google.gson.JsonNull;
import dev.bhash.python.PythonSession;
import dev.bhash.python.StatisticsBindings;
import dev.bhash.backend.CompilationException;
import dev.bhash.backend.ManagedEmitter;
import dev.bhash.backend.Target;
import dev.bhash.backend.jvm.JvmCompiler;
import dev.bhash.frontend.SourceFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;

import static dev.bhash.python.PythonSession.Argument.JSON;
import static dev.bhash.python.PythonSession.Argument.HANDLE;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PythonSessionTest {
    @Test
    void argumentMetadataAcceptsTheExactByteLimitAndRejectsOverflow() {
        String prefix="[{\"enum\":{\"module\":\"",suffix="\",\"class\":\"Status\",\"members\":[\"OK\"]}}]";
        String atLimit=prefix+"a".repeat(16_384-prefix.length()-suffix.length())+suffix;
        assertDoesNotThrow(()->new PythonSession.Binding("builtins","tuple",List.of(JSON),PythonSession.Result.JSON,
            PythonSession.Operation.CALL,List.of(""),"",atLimit));
        String overLimit=prefix+"a"+atLimit.substring(prefix.length());
        var error=assertThrows(IllegalArgumentException.class,()->new PythonSession.Binding("builtins","tuple",List.of(JSON),PythonSession.Result.JSON,
            PythonSession.Operation.CALL,List.of(""),"",overLimit));
        assertTrue(error.getMessage().contains("16 KiB"));
    }
    @Test
    void tupleEnumAndArgumentSchemasAreValidatedWithoutPython() {
        String enumeration="{\"enum\":{\"module\":\"http\",\"class\":\"HTTPStatus\",\"members\":[\"OK\"]}}";
        String tuple="{\"tuple\":[\"text\",{\"nullable\":"+enumeration+"}]}";
        assertDoesNotThrow(()->new PythonSession.Binding("builtins","tuple",List.of(JSON),PythonSession.Result.JSON,
            PythonSession.Operation.CALL,List.of(""),tuple,"["+tuple+"]"));
        for(String arguments:List.of("{}","[]","[{}]","[{\"tuple\":[]}]",
                "[{\"enum\":{\"module\":\"http\",\"class\":\"HTTPStatus\",\"members\":[\"OK\",\"OK\"]}}]")) {
            assertThrows(RuntimeException.class,()->new PythonSession.Binding("builtins","tuple",List.of(JSON),PythonSession.Result.JSON,
                PythonSession.Operation.CALL,List.of(""),"",arguments));
        }
        assertThrows(IllegalArgumentException.class,()->new PythonSession.Binding("builtins","tuple",List.of(HANDLE),PythonSession.Result.JSON,
            PythonSession.Operation.CALL,List.of(""),"","["+tuple+"]"));
    }
    @Test
    void structuredBindingShapesAreValidatedWithoutPython() {
        var valid="{\"record\":{\"count\":\"integer\",\"name\":{\"nullable\":\"text\"}}}";
        assertDoesNotThrow(()->new PythonSession.Binding("builtins","dict",List.of(),PythonSession.Result.JSON,
            PythonSession.Operation.CALL,List.of(),valid));
        for(String shape:List.of("{}","{\"record\":{}}","{\"record\":{\"x\":\"handle\"}}",
                "{\"record\":{\"a.b\":\"text\"}}","{\"list\":{\"map\":{\"nullable\":{\"list\":{\"list\":{\"list\":{\"list\":\"text\"}}}}}}}")) {
            assertThrows(RuntimeException.class,()->new PythonSession.Binding("builtins","dict",List.of(),PythonSession.Result.JSON,
                PythonSession.Operation.CALL,List.of(),shape),shape);
        }
        assertThrows(IllegalArgumentException.class,()->new PythonSession.Binding("builtins","dict",List.of(),PythonSession.Result.HANDLE,
            PythonSession.Operation.CALL,List.of(),valid));
    }
    @Test
    void matricesPreserveExactValuesShapeAndRecoverAfterInvalidInputs() throws Exception {
        assumeTrue("1".equals(System.getenv("BHASH_TEST_NUMPY")), "Set BHASH_TEST_NUMPY=1 to opt in");
        var integers=new PythonSession.Binding("numpy","copy",List.of(PythonSession.Argument.INT64_MATRIX),PythonSession.Result.INT64_MATRIX);
        var numbers=new PythonSession.Binding("numpy","copy",List.of(PythonSession.Argument.FLOAT64_MATRIX),PythonSession.Result.FLOAT64_MATRIX);
        try(var worker=session()) {
            long[][] input={{Long.MIN_VALUE,Long.MAX_VALUE},{7,8}};
            var result=(long[][])worker.call(integers,(Object)input);
            assertArrayEquals(input[0],result[0]);assertArrayEquals(input[1],result[1]);
            result[0][0]=9;assertEquals(Long.MIN_VALUE,input[0][0]);
            var floats=(double[][])worker.call(numbers,(Object)new double[][]{{-0.0,2.5}});
            assertEquals(Double.doubleToRawLongBits(-0.0),Double.doubleToRawLongBits(floats[0][0]));
            assertEquals(0,((long[][])worker.call(integers,(Object)new long[0][0])).length);
            assertEquals(3,((double[][])worker.call(numbers,(Object)new double[3][0])).length);
            assertThrows(IllegalArgumentException.class,()->worker.call(integers,(Object)new long[][]{{1},{2,3}}));
            assertThrows(IllegalArgumentException.class,()->worker.call(integers,(Object)new long[][]{null}));
            assertThrows(IllegalArgumentException.class,()->worker.call(integers,(Object)new long[1024][1025]));
            assertThrows(IllegalArgumentException.class,()->worker.call(numbers,(Object)new double[][]{{Double.NaN}}));
            assertEquals(1024,((long[][])worker.call(integers,(Object)new long[1024][1024])).length);
            assertArrayEquals(input[0],((long[][])worker.call(integers,(Object)input))[0]);
        }
    }
    private static final String PROGRAM = """
        आयात मानक.सांख्यिकी;
        आयात मानक.पाइथन;
        फलन मुख्य() -> शून्य {
            स्थिर नमूना: सूची<दशमलव> = नया सूची<दशमलव>{१.०, २.०, ६.०};
            लिखो(सांख्यिकी.माध्य(नमूना) == ३.०);
            लिखो(सांख्यिकी.माध्यिका(नमूना) == २.०);
            लिखो(पाइथन.आह्वान("builtins", "str", "[null]"));
            प्रयास { लिखो(पाइथन.आह्वान("builtins", "str", "[null,]")); }
            पकड़ो (दोष: अपवाद) { लिखो("invalid JSON"); }
        }
        """;

    private Path python() {
        String executable = System.getenv("BHASH_TEST_PYTHON");
        assumeTrue(executable != null && !executable.isBlank(), "Set BHASH_TEST_PYTHON to opt in");
        return Path.of(executable);
    }

    private PythonSession session() throws IOException {
        return new PythonSession(python(), Duration.ofSeconds(10));
    }

    @Test
    void numpyArraysUseBoundedRawFramesWithExactIntegersAndSignedZero() throws Exception {
        assumeTrue("1".equals(System.getenv("BHASH_TEST_NUMPY")), "Set BHASH_TEST_NUMPY=1 to opt in");
        var integers=new PythonSession.Binding("numpy","copy",List.of(PythonSession.Argument.INT64_ARRAY),PythonSession.Result.INT64_ARRAY);
        var decimals=new PythonSession.Binding("numpy","copy",List.of(PythonSession.Argument.FLOAT64_ARRAY),PythonSession.Result.FLOAT64_ARRAY);
        try(var worker=session()) {
            long[] exact={Long.MIN_VALUE,Long.MAX_VALUE,0,-1};
            assertArrayEquals(exact,(long[])worker.call(integers,exact));
            assertArrayEquals(new long[0],(long[])worker.call(integers,new long[0]));
            var result=(double[])worker.call(decimals,new double[]{-0.0,2.5});
            assertEquals(Double.doubleToRawLongBits(-0.0),Double.doubleToRawLongBits(result[0]));
            assertEquals(2.5,result[1]);
            long[] large=new long[200000];java.util.Arrays.fill(large,Long.MAX_VALUE);
            assertArrayEquals(large,(long[])worker.call(integers,large));
            assertThrows(IllegalArgumentException.class,()->worker.call(integers,new long[PythonSession.MAX_BINARY/8+1]));
            assertThrows(IllegalArgumentException.class,()->worker.call(decimals,new double[]{Double.NaN}));
            var wrong=new PythonSession.Binding("numpy","arange",List.of(JSON),PythonSession.Result.FLOAT64_ARRAY);
            assertThrows(PythonSession.PythonError.class,()->worker.call(wrong,new JsonPrimitive(2)));
            assertArrayEquals(exact,(long[])worker.call(integers,exact));
        }
    }

    @Test
    void arrayResultTimeoutInvalidatesTheTransport() throws Exception {
        try(var worker=new PythonSession(python(),Duration.ofSeconds(2))) {
            var slow=new PythonSession.Binding("builtins","eval",List.of(JSON),PythonSession.Result.INT64_ARRAY);
            assertThrows(IOException.class,()->worker.call(slow,new JsonPrimitive("(__import__('time').sleep(30), None)[1]")));
            assertThrows(IOException.class,()->worker.call(slow,new JsonPrimitive("None")));
        }
    }

    @Test
    void hindiStatisticsAndOptionalEnglishAliases() throws Exception {
        try (var worker = session()) {
            assertEquals(3, StatisticsBindings.calculate(worker, "माध्य", List.of(1, 2, 6), false));
            assertEquals(2, StatisticsBindings.calculate(worker, "median", List.of(1, 2, 6), true));
            assertThrows(IllegalArgumentException.class,
                () -> StatisticsBindings.calculate(worker, "median", List.of(1, 2, 6), false));
            assertThrows(PythonSession.PythonError.class,
                () -> StatisticsBindings.calculate(worker, "मानकविचलन", List.of(1), false));
            assertEquals(3, StatisticsBindings.calculate(worker, "माध्यिका", List.of(3), false));
        }
    }

    @Test
    void numpyResultsMatchReferenceValues() throws Exception {
        assumeTrue("1".equals(System.getenv("BHASH_TEST_NUMPY")), "Set BHASH_TEST_NUMPY=1 to opt in");
        try (var worker = session()) {
            assertEquals(3, StatisticsBindings.calculate(worker, "अंकगणितीयमाध्य", List.of(1, 2, 6), false));
            assertEquals(14.0 / 3, StatisticsBindings.calculate(worker, "प्रसरण", List.of(1, 2, 6), false), 1e-12);
        }
    }

    @Test
    void handlesStayInTheirSessionAndCanBeReleased() throws Exception {
        var list = new PythonSession.Binding("builtins", "list", List.of(JSON), PythonSession.Result.HANDLE);
        var length = new PythonSession.Binding("builtins", "len", List.of(HANDLE), PythonSession.Result.NUMBER);
        var print = new PythonSession.Binding("builtins", "print", List.of(JSON), PythonSession.Result.JSON);
        var string = new PythonSession.Binding("builtins", "str", List.of(JSON), PythonSession.Result.JSON);
        try (var worker = session(); var other = session()) {
            var unicode = new JsonPrimitive("माध्य");
            worker.call(print, unicode);
            assertEquals(unicode, worker.call(string, unicode));
            assertEquals(new JsonPrimitive("None"), worker.call(string, JsonNull.INSTANCE));
            var handle = (PythonSession.Handle) worker.call(list, unicode);
            assertEquals(5.0, worker.call(length, handle));
            assertThrows(IllegalArgumentException.class, () -> other.call(length, handle));
            handle.close();
            handle.close();
            assertThrows(IllegalArgumentException.class, () -> worker.call(length, handle));
        }
    }

    @Test
    void releasedObjectIsCollectibleWhileWorkerStaysAlive() throws Exception {
        var create = new PythonSession.Binding("collections", "UserList", List.of(), PythonSession.Result.HANDLE);
        var weak = new PythonSession.Binding("weakref", "proxy", List.of(HANDLE), PythonSession.Result.HANDLE);
        var length = new PythonSession.Binding("builtins", "len", List.of(HANDLE), PythonSession.Result.NUMBER);
        try (var worker = session();
             var object = (PythonSession.Handle) worker.call(create);
             var proxy = (PythonSession.Handle) worker.call(weak, object)) {
            object.close();
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(length, proxy))
                .getMessage().startsWith("ReferenceError:"));
            try (var replacement = (PythonSession.Handle) worker.call(create)) {
                assertEquals(0.0, worker.call(length, replacement));
            }
        }
    }

    @Test
    void timeoutClosesWorker() throws Exception {
        var sleep = new PythonSession.Binding("time", "sleep", List.of(JSON), PythonSession.Result.JSON);
        try (var worker = new PythonSession(python(), Duration.ofMillis(500))) {
            assertEquals("Python request timed out",
                assertThrows(IOException.class, () -> worker.call(sleep, new JsonPrimitive(60))).getMessage());
            assertEquals("Python session is closed",
                assertThrows(IOException.class, () -> worker.call(sleep, new JsonPrimitive(0))).getMessage());
        }
    }

    @Test
    void oversizedResponsesLeaveProtocolUsable() throws Exception {
        var repeat = new PythonSession.Binding("operator", "mul", List.of(JSON, JSON), PythonSession.Result.JSON);
        try (var worker = session()) {
            assertThrows(PythonSession.PythonError.class,
                () -> worker.call(repeat, new JsonPrimitive("x"), new JsonPrimitive(1_048_576)));
            assertEquals(new JsonPrimitive("xx"),
                worker.call(repeat, new JsonPrimitive("x"), new JsonPrimitive(2)));
        }
    }

    @Test
    void localJvmJarIncludesWorkerAndStatistics(@TempDir Path temp) throws Exception {
        var interpreter = python();
        boolean numpy = "1".equals(System.getenv("BHASH_TEST_NUMPY"));
        var output = temp.resolve("statistics.jar");
        var programSource = numpy ? PROGRAM.replace(
            "लिखो(सांख्यिकी.माध्य(नमूना) == ३.०);",
            "लिखो(सांख्यिकी.अंकगणितीयमाध्य(नमूना) == ३.०);") : PROGRAM;
        new JvmCompiler().compile("statistics.bhash", programSource, output);
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var builder = new ProcessBuilder(java, "-Dfile.encoding=UTF-8", "-jar", output.toString())
            .redirectErrorStream(true);
        builder.environment().put("BHASH_PYTHON", interpreter.toString());
        var program = builder.start();
        try {
            assertTrue(program.waitFor(30, TimeUnit.SECONDS));
            var result = new String(program.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(0, program.exitValue(), result);
            assertEquals("सत्य\nसत्य\n\"None\"\ninvalid JSON\n", result.replace("\r\n", "\n"));
        } finally {
            program.destroyForcibly();
        }
    }

    @Test
    void managedTargetsAcceptPythonAndUnsupportedTargetsRejectIt() {
        var source = List.of(new SourceFile("statistics.bhash", PROGRAM));
        String message = "Python bindings require a local JVM or CLR target";
        assertDoesNotThrow(() -> ManagedEmitter.emit(source, Target.CLR));
        assertDoesNotThrow(() -> ManagedEmitter.emitForBrowser(source));
        assertTrue(assertThrows(CompilationException.class,
            () -> ManagedEmitter.core(source)).getMessage().contains(message));
    }

    @Test
    void ordinaryJvmJarOmitsPython(@TempDir Path temp) throws Exception {
        var output = temp.resolve("plain.jar");
        new JvmCompiler().compile("plain.bhash",
            "फलन मुख्य() -> शून्य { लिखो(\"BhashPython.pythonCall\"); }", output);
        try (var jar = new JarFile(output.toFile())) {
            assertNull(jar.getJarEntry("dev/bhash/python/worker.py"));
            assertNull(jar.getJarEntry("dev/bhash/python/excel.py"));
            assertNull(jar.getJarEntry("dev/bhash/python/plot.py"));
            assertNull(jar.getJarEntry("BhashPython.class"));
        }
    }

    @Test
    void declarativeBindingsUseAndReleaseOpaqueHandles(@TempDir Path temp) throws Exception {
        assertEquals("३.०\n3\nreleased\n", runPythonFixture(temp, "bindings", 30_000));
    }

    @Test
    void excelCallsRejectNonJvmTargets() throws Exception {
        String fixture = Files.readString(Path.of("src/test/resources/python/excel-summary.bhash"));
        var source = List.of(new SourceFile("excel-summary.bhash", fixture));
        assertDoesNotThrow(() -> ManagedEmitter.emit(source, Target.CLR));
        assertThrows(CompilationException.class, () -> ManagedEmitter.emitForBrowser(source));
        assertThrows(CompilationException.class, () -> ManagedEmitter.core(source));
    }

    @Test
    void pandasFilterChecksArgumentTypesAndTarget(@TempDir Path temp) throws Exception {
        String fixture = Files.readString(Path.of("src/test/resources/python/pandas-workflow.bhash"));
        // Use only the filter so another Python operation cannot hide a missing target check.
        String filter = """
            आयात मानक.एक्सेल;
            आयात मानक.पाइथनवस्तु;
            फलन छाँटो(तालिका: पाइथनवस्तु) -> पाइथनवस्तु {
                लौटाओ एक्सेल.न्यूनतमचुनो(तालिका, "राशि", ७.०);
            }
            फलन मुख्य() -> शून्य {}
            """;
        new JvmCompiler().compile("workflow.bhash", fixture, temp.resolve("workflow.jar"));
        new JvmCompiler().compile("filter.bhash", filter, temp.resolve("filter.jar"));
        assertThrows(CompilationException.class, () -> new JvmCompiler().compile("bad.bhash",
            filter.replace("७.०", "\"seven\""), temp.resolve("bad.jar")));
        var source = List.of(new SourceFile("filter.bhash", filter));
        assertDoesNotThrow(() -> ManagedEmitter.emit(source, Target.CLR));
        assertThrows(CompilationException.class, () -> ManagedEmitter.emitForBrowser(source));
        assertThrows(CompilationException.class, () -> ManagedEmitter.core(source));
    }

    @Test
    void declarativeHandlesCannotSurviveWorkerTimeout(@TempDir Path temp) throws Exception {
        assertEquals("Python request timed out\nPython session is closed\nclosed\n",
            runPythonFixture(temp, "timeout", 3_000));
    }

    @Test
    void declarationRejectsDuplicateFieldsAndLongInvalidNamesWithoutPython(@TempDir Path temp) throws Exception {
        String source = """
            आयात मानक.पाइथनबंधन;
            आयात मानक.पाठ्य;
            फलन मुख्य() -> शून्य {
                प्रयास { पाइथनबंधन.घोषितकरो("{\\"module\\":\\"math\\",\\"module\\":\\"time\\",\\"function\\":\\"sleep\\",\\"parameters\\":[],\\"result\\":\\"json\\"}"); }
                पकड़ो (दोष: अपवाद) { लिखो(दोष.संदेश); }
                स्थिर मॉड्यूल = पाठ्य.दोहराओ("a.", २००००) + "!";
                प्रयास { पाइथनबंधन.घोषितकरो("{\\"module\\":\\"" + मॉड्यूल + "\\",\\"function\\":\\"f\\",\\"parameters\\":[],\\"result\\":\\"json\\"}"); }
                पकड़ो (दोष: अपवाद) { लिखो(दोष.संदेश); }
            }
            """;
        assertEquals("Duplicate Python binding field: module\nInvalid Python module or function name\n",
            runPythonProgram(temp, "declaration", source, null, 30_000));
    }

    @Test
    void fullHandleTableRejectsCallBeforeChangingPythonObject() throws Exception {
        var create = new PythonSession.Binding("builtins", "dict", List.of(), PythonSession.Result.HANDLE);
        var set = new PythonSession.Binding("operator", "setitem", List.of(HANDLE, JSON, JSON), PythonSession.Result.HANDLE);
        var length = new PythonSession.Binding("builtins", "len", List.of(HANDLE), PythonSession.Result.NUMBER);
        try (var worker = session(); var object = (PythonSession.Handle) worker.call(create)) {
            for (int count = 1; count < 1024; count++) worker.call(create);
            var error = assertThrows(PythonSession.PythonError.class,
                () -> worker.call(set, object, new JsonPrimitive("key"), new JsonPrimitive(1)));
            assertTrue(error.getMessage().contains("Python object limit reached"));
            assertEquals(0.0, worker.call(length, object));
        }
    }

    @Test
    void opaqueHandlesRequireFactoryAndLocalTarget(@TempDir Path temp) throws Exception {
        String fixture = Files.readString(Path.of("src/test/resources/python/bindings.bhash"));
        var source = List.of(new SourceFile("bindings.bhash", fixture));
        assertDoesNotThrow(() -> ManagedEmitter.emit(source, Target.CLR));
        assertDoesNotThrow(() -> ManagedEmitter.emitForBrowser(source));
        assertThrows(CompilationException.class, () -> ManagedEmitter.core(source));
        assertThrows(CompilationException.class, () -> new JvmCompiler().compile("construct.bhash", """
            आयात मानक.पाइथनवस्तु;
            फलन मुख्य() -> शून्य {
                स्थिर वस्तु = नया पाइथनवस्तु();
            }
            """, temp.resolve("invalid.jar")));
    }

    private String runPythonFixture(Path temp, String fixture, long timeout) throws Exception {
        return runPythonProgram(temp, fixture,
            Files.readString(Path.of("src/test/resources/python", fixture + ".bhash")), python(), timeout);
    }

    private String runPythonProgram(Path temp, String fixture, String source, Path interpreter,
                                    long timeout) throws Exception {
        Path output = temp.resolve(fixture + ".jar");
        new JvmCompiler().compile(fixture + ".bhash", source, output);
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var builder = new ProcessBuilder(java, "-Dfile.encoding=UTF-8", "-Dbhash.python.timeoutMillis=" + timeout,
            "-jar", output.toString()).redirectErrorStream(true);
        if (interpreter == null) builder.environment().remove("BHASH_PYTHON");
        else builder.environment().put("BHASH_PYTHON", interpreter.toString());
        var program = builder.start();
        try {
            assertTrue(program.waitFor(20, TimeUnit.SECONDS));
            var result = new String(program.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(0, program.exitValue(), result);
            return result.replace("\r\n", "\n");
        } finally {
            program.destroyForcibly();
        }
    }
}
