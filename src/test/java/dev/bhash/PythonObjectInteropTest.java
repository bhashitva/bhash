// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import com.google.gson.Gson;
import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.bhash.backend.CompilationException;
import dev.bhash.backend.ManagedEmitter;
import dev.bhash.backend.Target;
import dev.bhash.backend.jvm.JvmCompiler;
import dev.bhash.frontend.SourceFile;
import dev.bhash.python.PythonSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static dev.bhash.python.PythonSession.Argument.*;
import static dev.bhash.python.PythonSession.Operation.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PythonObjectInteropTest {
    private static final PythonSession.Result R_JSON = PythonSession.Result.JSON;
    private static final PythonSession.Result R_HANDLE = PythonSession.Result.HANDLE;
    private static final PythonSession.Result R_NUMBER = PythonSession.Result.NUMBER;
    private PythonSession session(Duration timeout) throws IOException {
        String executable = System.getenv("BHASH_TEST_PYTHON");
        assumeTrue(executable != null && !executable.isBlank(), "Set BHASH_TEST_PYTHON to opt in");
        return new PythonSession(Path.of(executable), timeout);
    }

    private PythonSession session() throws IOException { return session(Duration.ofSeconds(30)); }

    private static PythonSession.Binding binding(PythonSession.Operation operation, String module, String member,
            List<PythonSession.Argument> arguments, PythonSession.Result result, String... names) {
        return new PythonSession.Binding(module, member, arguments, result, operation, List.of(names));
    }

    @Test
    void resultShapesRejectMapKeyCoercionAndPreserveLegacyJson() throws Exception {
        for (String shape : List.of("map", "list/map", "map/map")) {
            var binding = new PythonSession.Binding("ast", "literal_eval", List.of(JSON), R_JSON,
                CALL, List.of(""), shape);
            String invalid = shape.equals("map") ? "{1:7}" : shape.equals("list/map") ? "[{1:7}]" : "{'x':{1:7}}";
            String valid = invalid.replace("1:", "'one':");
            try (var worker = session()) {
                assertTrue(assertThrows(IOException.class, () -> worker.call(binding, new JsonPrimitive(invalid)))
                    .getMessage().contains("text keys"));
                assertNotNull(worker.call(binding, new JsonPrimitive(valid)));
                assertThrows(IOException.class, () -> worker.call(binding, new JsonPrimitive("None")));
                assertNotNull(worker.call(binding, new JsonPrimitive(valid)));
            }
        }
        var legacy = binding(CALL, "ast", "literal_eval", List.of(JSON), R_JSON, "");
        try (var worker = session()) {
            assertEquals(JsonParser.parseString("{\"1\":7}"), worker.call(legacy, new JsonPrimitive("{1:7}")));
        }
        for (String shape : List.of("list//map", "array", "map/", "list/list/list/list/list/list/list")) {
            assertThrows(IllegalArgumentException.class, () -> new PythonSession.Binding("builtins", "dict",
                List.of(), R_JSON, CALL, List.of(), shape));
        }
        assertThrows(IllegalArgumentException.class, () -> new PythonSession.Binding("builtins", "dict",
            List.of(), R_HANDLE, CALL, List.of(), "map"));
    }

    @Test
    void constructorsKeywordsMethodsAndAttributesShareObjects() throws Exception {
        var list = binding(CONSTRUCT, "builtins", "list", List.of(JSON), R_HANDLE, "");
        var key = binding(CONSTRUCT, "operator", "attrgetter", List.of(JSON), R_HANDLE, "");
        var sort = binding(METHOD, "", "sort", List.of(HANDLE, HANDLE, JSON), R_JSON, "", "key", "reverse");
        var make = binding(CONSTRUCT, "types", "SimpleNamespace", List.of(HANDLE, JSON), R_HANDLE, "items", "label");
        var get = binding(GETATTR, "", "items", List.of(HANDLE), R_HANDLE, "");
        var set = binding(SETATTR, "", "items", List.of(HANDLE, HANDLE), R_JSON, "", "");
        var length = binding(METHOD, "", "__len__", List.of(HANDLE), R_NUMBER, "");
        var sorted = binding(CALL, "builtins", "sorted", List.of(HANDLE, JSON), R_JSON, "", "reverse");
        try (var worker = session();
             var data = (PythonSession.Handle) worker.call(list, JsonParser.parseString("[3,1,2]"));
             var callable = (PythonSession.Handle) worker.call(key, new JsonPrimitive("real"));
             var object = (PythonSession.Handle) worker.call(make, data, new JsonPrimitive("नमस्ते"))) {
            assertEquals(JsonNull.INSTANCE, worker.call(sort, data, callable, new JsonPrimitive(true)));
            assertEquals(new JsonPrimitive("नमस्ते"), worker.call(
                binding(GETATTR, "", "label", List.of(HANDLE), R_JSON, ""), object));
            assertEquals(JsonNull.INSTANCE, worker.call(set, object, data));
            try (var alias = (PythonSession.Handle) worker.call(get, object)) {
                assertEquals(3.0, worker.call(length, alias));
                assertEquals(JsonParser.parseString("[3,2,1]"), worker.call(sorted, alias, new JsonPrimitive(true)));
                assertEquals(JsonNull.INSTANCE, worker.call(
                    binding(SETATTR, "", "items", List.of(HANDLE, JSON), R_JSON, "", ""), object, JsonNull.INSTANCE));
                assertEquals(JsonNull.INSTANCE, worker.call(binding(GETATTR, "", "items", List.of(HANDLE), R_JSON, ""), object));
                data.close();
                assertEquals(3.0, worker.call(length, alias), "An independently returned handle remains live");
            }
            assertEquals(JsonNull.INSTANCE, worker.call(
                binding(SETATTR, "", "count", List.of(HANDLE, JSON), R_JSON, "", ""), object, new JsonPrimitive(7)));
            assertEquals(7.0, worker.call(binding(GETATTR, "", "count", List.of(HANDLE), R_NUMBER, ""), object));
        }
    }

    @Test
    void pythonFailuresLeaveTheSessionUsable() throws Exception {
        var date = binding(CONSTRUCT, "datetime", "date", List.of(JSON, JSON, JSON), R_HANDLE, "", "", "");
        try (var worker = session();
             var object = (PythonSession.Handle) worker.call(date, new JsonPrimitive(2026), new JsonPrimitive(12), new JsonPrimitive(5))) {
            var year = binding(GETATTR, "", "year", List.of(HANDLE), R_NUMBER, "");
            assertEquals(2026.0, worker.call(year, object));
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(GETATTR, "", "missing", List.of(HANDLE), R_JSON, ""), object)).getMessage().startsWith("AttributeError:"));
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(SETATTR, "", "year", List.of(HANDLE, JSON), R_JSON, "", ""), object,
                new JsonPrimitive(2000))).getMessage().startsWith("AttributeError:"));
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(METHOD, "", "year", List.of(HANDLE), R_JSON, ""), object)).getMessage().startsWith("TypeError:"));
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(CONSTRUCT, "math", "sqrt", List.of(JSON), R_HANDLE, ""), new JsonPrimitive(9)))
                .getMessage().contains("class constructor"));
            assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(CALL, "builtins", "len", List.of(JSON), R_NUMBER, "unknown"), new JsonPrimitive(1)));
            assertEquals(2026.0, worker.call(year, object));
            assertThrows(PythonSession.PythonError.class, () -> worker.call(
                binding(GETATTR, "", "isoformat", List.of(HANDLE), R_JSON, ""), object));
            assertEquals(new JsonPrimitive("2026-12-05"), worker.call(
                binding(METHOD, "", "isoformat", List.of(HANDLE), R_JSON, ""), object));
        }
    }

    @Test
    void receiverAndKeywordHandlesMustBeLiveAndLocal() throws Exception {
        var make = binding(CONSTRUCT, "types", "SimpleNamespace", List.of(), R_HANDLE);
        var keyword = binding(CONSTRUCT, "types", "SimpleNamespace", List.of(HANDLE), R_HANDLE, "value");
        var set = binding(SETATTR, "", "value", List.of(HANDLE, HANDLE), R_JSON, "", "");
        var get = binding(GETATTR, "", "value", List.of(HANDLE), R_JSON, "");
        try (var worker = session(); var other = session();
             var object = (PythonSession.Handle) worker.call(make);
             var foreign = (PythonSession.Handle) other.call(make);
             var released = (PythonSession.Handle) worker.call(make)) {
            released.close();
            assertThrows(IllegalArgumentException.class, () -> worker.call(get, released));
            assertThrows(IllegalArgumentException.class, () -> worker.call(get, foreign));
            assertThrows(IllegalArgumentException.class, () -> worker.call(keyword, foreign));
            assertThrows(IllegalArgumentException.class, () -> worker.call(set, object, released));
            assertThrows(PythonSession.PythonError.class, () -> worker.call(get, object));
        }
    }

    @Test
    void boundMethodsAndErrorsDoNotRetainReleasedReceivers() throws Exception {
        var make = binding(CONSTRUCT, "collections", "UserList", List.of(), R_HANDLE);
        var weak = new PythonSession.Binding("weakref", "proxy", List.of(HANDLE), R_HANDLE);
        var length = binding(METHOD, "", "__len__", List.of(HANDLE), R_NUMBER, "");
        try (var worker = session()) {
            for (boolean fail : List.of(false, true)) {
                try (var object = (PythonSession.Handle) worker.call(make);
                     var proxy = (PythonSession.Handle) worker.call(weak, object)) {
                    var method = binding(METHOD, "", fail ? "remove" : "append", List.of(HANDLE, JSON), R_JSON, "", "");
                    if (fail) assertThrows(PythonSession.PythonError.class, () -> worker.call(method, object, new JsonPrimitive(9)));
                    else assertEquals(JsonNull.INSTANCE, worker.call(method, object, new JsonPrimitive(9)));
                    object.close();
                    assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(length, proxy))
                        .getMessage().startsWith("ReferenceError:"));
                }
            }
        }
    }

    @Test
    void handleLimitIsCheckedBeforeMethodSideEffects() throws Exception {
        var create = binding(CONSTRUCT, "builtins", "list", List.of(), R_HANDLE);
        var append = binding(METHOD, "", "append", List.of(HANDLE, JSON), R_HANDLE, "", "");
        try (var worker = session(); var object = (PythonSession.Handle) worker.call(create)) {
            for (int i = 1; i < 1024; i++) worker.call(create);
            assertTrue(assertThrows(PythonSession.PythonError.class,
                () -> worker.call(append, object, new JsonPrimitive(1))).getMessage().contains("object limit"));
            assertEquals(0.0, worker.call(binding(METHOD, "", "__len__", List.of(HANDLE), R_NUMBER, ""), object));
        }
    }

    @Test
    void returnedBoundAttributeOwnsItsReceiverUntilReleased() throws Exception {
        var make = binding(CONSTRUCT, "collections", "UserList", List.of(), R_HANDLE);
        var weak = new PythonSession.Binding("weakref", "proxy", List.of(HANDLE), R_HANDLE);
        var length = binding(METHOD, "", "__len__", List.of(HANDLE), R_NUMBER, "");
        try (var worker = session(); var object = (PythonSession.Handle) worker.call(make);
             var proxy = (PythonSession.Handle) worker.call(weak, object);
             var method = (PythonSession.Handle) worker.call(
                 binding(GETATTR, "", "append", List.of(HANDLE), R_HANDLE, ""), object)) {
            object.close();
            assertEquals(0.0, worker.call(length, proxy));
            method.close();
            assertTrue(assertThrows(PythonSession.PythonError.class, () -> worker.call(length, proxy))
                .getMessage().startsWith("ReferenceError:"));
        }
    }

    @Test
    void methodTimeoutInvalidatesTheSession() throws Exception {
        var create = binding(CONSTRUCT, "threading", "Event", List.of(), R_HANDLE);
        var wait = binding(METHOD, "", "wait", List.of(HANDLE, JSON), R_JSON, "", "timeout");
        try (var worker = session(Duration.ofSeconds(2)); var object = (PythonSession.Handle) worker.call(create)) {
            assertEquals("Python request timed out", assertThrows(IOException.class,
                () -> worker.call(wait, object, new JsonPrimitive(60))).getMessage());
            assertEquals("Python session is closed", assertThrows(IOException.class,
                () -> worker.call(wait, object, new JsonPrimitive(0))).getMessage());
        }
    }

    @Test
    void malformedDeclarationsFailWithoutStartingPython(@TempDir Path temp) throws Exception {
        var cases = List.of(
            "{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[],\"result\":\"json\",\"resultShape\":false}",
            "{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[],\"result\":\"json\",\"resultShape\":\"\"}",
            "{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[],\"result\":\"json\",\"resultShape\":\"map//list\"}",
            "{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[],\"result\":\"handle\",\"resultShape\":\"map\"}",
            "{\"operation\":\"unknown\",\"function\":\"x\",\"parameters\":[],\"result\":\"json\"}",
            "{\"operation\":\"construct\",\"module\":\"builtins\",\"function\":\"list\",\"parameters\":[],\"result\":\"json\"}",
            "{\"operation\":\"method\",\"function\":\"sort\",\"parameters\":[\"json\"],\"result\":\"json\"}",
            "{\"operation\":\"getattr\",\"function\":\"real\",\"parameters\":[\"handle\",\"json\"],\"result\":\"number\"}",
            "{\"operation\":\"setattr\",\"function\":\"x\",\"parameters\":[\"handle\",\"json\"],\"result\":\"handle\"}",
            "{\"operation\":\"method\",\"module\":\"builtins\",\"function\":\"sort\",\"parameters\":[\"handle\"],\"result\":\"json\"}",
            "{\"module\":\"builtins\",\"function\":\"sorted\",\"parameters\":[{\"name\":\"reverse\",\"type\":\"json\"},\"json\"],\"result\":\"json\"}",
            "{\"module\":\"builtins\",\"function\":\"sorted\",\"parameters\":[{\"name\":\"x\",\"type\":\"json\"},{\"name\":\"x\",\"type\":\"json\"}],\"result\":\"json\"}",
            "{\"module\":\"builtins\",\"function\":\"sorted\",\"parameters\":[{\"name\":\"x\",\"name\":\"y\",\"type\":\"json\"}],\"result\":\"json\"}",
            "{\"module\":\"builtins\",\"function\":\"sorted\",\"parameters\":[{\"name\":\"x\",\"type\":\"json\",\"type\":\"handle\"}],\"result\":\"json\"}",
            "{\"operation\":\"method\",\"function\":\"sort\",\"parameters\":[{\"name\":\"self\",\"type\":\"handle\"}],\"result\":\"json\"}",
            "{\"operation\":\"getattr\",\"function\":\"x.y\",\"parameters\":[\"handle\"],\"result\":\"json\"}",
            "{\"module\":\"builtins\",\"function\":\"dict\",\"parameters\":[{\"name\":\"\",\"type\":\"json\"}],\"result\":\"json\"}"
        );
        var source = new StringBuilder("आयात मानक.पाइथनबंधन; फलन मुख्य() -> शून्य {\n");
        var gson = new Gson();
        for (String declaration : cases) source.append("प्रयास { पाइथनबंधन.घोषितकरो(")
            .append(gson.toJson(declaration)).append("); लिखो(\"accepted\"); } पकड़ो (दोष: अपवाद) { लिखो(\"rejected\"); }\n");
        source.append("}");
        assertEquals("rejected\n".repeat(cases.size()), execute(temp, source.toString(), null));
    }

    @Test
    void sourceBindingsExecuteAndKeepLocalTargetRestrictions(@TempDir Path temp) throws Exception {
        String fixture = Files.readString(Path.of("src/test/resources/python/objects.bhash"));
        var sources = List.of(new SourceFile("objects.bhash", fixture));
        assertThrows(CompilationException.class, () -> ManagedEmitter.emit(sources, Target.CLR));
        assertThrows(CompilationException.class, () -> ManagedEmitter.emitForBrowser(sources));
        assertThrows(CompilationException.class, () -> ManagedEmitter.core(sources));
        String interpreter = System.getenv("BHASH_TEST_PYTHON");
        assumeTrue(interpreter != null && !interpreter.isBlank(), "Set BHASH_TEST_PYTHON to opt in");
        assertEquals("\"नमस्ते\"\n[1,2,3]\n७.०\nnull\n३.०\nmissing\nreleased\n", execute(temp, fixture, interpreter));
    }

    @Test
    void pandasUsesOriginalConstructorsMethodsKeywordsAndAttributes(@TempDir Path temp) throws Exception {
        assumeTrue("1".equals(System.getenv("BHASH_TEST_PANDAS")), "Set BHASH_TEST_PANDAS=1 to opt in");
        String fixture = Files.readString(Path.of("src/test/resources/python/objects-pandas.bhash"));
        assertEquals("[2,2]\n[{\"क्षेत्र\":\"उत्तर\",\"राशि\":20},{\"क्षेत्र\":\"दक्षिण\",\"राशि\":5}]\n",
            execute(temp, fixture, System.getenv("BHASH_TEST_PYTHON")));
    }

    private String execute(Path temp, String source, String interpreter) throws Exception {
        Path jar = temp.resolve("objects.jar");
        new JvmCompiler().compile("objects.bhash", source, jar);
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Dfile.encoding=UTF-8", "-jar", jar.toString()).redirectErrorStream(true);
        if (interpreter == null) builder.environment().remove("BHASH_PYTHON");
        else builder.environment().put("BHASH_PYTHON", interpreter);
        var process = builder.start();
        try {
            assertTrue(process.waitFor(60, TimeUnit.SECONDS));
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), output);
            return output;
        } finally { process.destroyForcibly(); }
    }
}
