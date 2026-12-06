// SPDX-License-Identifier: Apache-2.0
package dev.bhash.python;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Collections;
import java.util.regex.Pattern;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** One opt-in CPython process for trusted local code. Closing cancels in-flight work. */
public final class PythonSession implements AutoCloseable {
    public static final List<String> WORKER_RESOURCES = List.of("files.py", "excel.py", "plot.py", "worker.py");
    private static final int MAX_FRAME = 1_048_576;
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();

    public enum Result { JSON, NUMBER, HANDLE }
    public enum Operation { CALL, CONSTRUCT, METHOD, GETATTR, SETATTR }
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z_0-9]*");

    /** Empty keyword names mark positional parameters; object operations take the receiver first. */
    public record Binding(String module, String function, List<Argument> parameters, Result result,
                          Operation operation, List<String> keywordNames, String resultShape) {
        public Binding(String module, String function, List<Argument> parameters, Result result,
                       Operation operation, List<String> keywordNames) {
            this(module, function, parameters, result, operation, keywordNames, "");
        }

        public Binding(String module, String function, List<Argument> parameters, Result result) {
            this(module, function, parameters, result, Operation.CALL,
                Collections.nCopies(parameters.size(), ""));
        }

        public Binding {
            Objects.requireNonNull(module);
            Objects.requireNonNull(function);
            parameters = List.copyOf(parameters);
            Objects.requireNonNull(result);
            Objects.requireNonNull(operation);
            Objects.requireNonNull(resultShape);
            if (!resultShape.isEmpty()) {
                String[] containers = resultShape.split("/", -1);
                if (result != Result.JSON || containers.length > 6)
                    throw new IllegalArgumentException("Result shapes require JSON and at most six container levels");
                for (String container : containers)
                    if (!container.equals("list") && !container.equals("map") && !container.equals("nullable"))
                        throw new IllegalArgumentException("Result shape steps must be list, map or nullable");
            }
            keywordNames = List.copyOf(keywordNames);
            if (keywordNames.size() != parameters.size())
                throw new IllegalArgumentException("Expected one keyword name per Python parameter");
            if (!IDENTIFIER.matcher(function).matches())
                throw new IllegalArgumentException("Invalid Python module or function name");
            boolean object = operation == Operation.METHOD || operation == Operation.GETATTR
                || operation == Operation.SETATTR;
            if (object) {
                if (!module.isEmpty() || parameters.isEmpty() || parameters.get(0) != Argument.HANDLE
                        || !keywordNames.get(0).isEmpty())
                    throw new IllegalArgumentException("Python object operations require a first positional handle and no module");
            } else {
                for (String component : module.split("\\.", -1)) {
                    if (!IDENTIFIER.matcher(component).matches())
                        throw new IllegalArgumentException("Invalid Python module or function name");
                }
            }
            var seen = new HashSet<String>();
            boolean named = false;
            for (String name : keywordNames) {
                if (name.isEmpty()) {
                    if (named) throw new IllegalArgumentException("Positional Python parameters must precede keywords");
                } else {
                    named = true;
                    if (!IDENTIFIER.matcher(name).matches() || !seen.add(name))
                        throw new IllegalArgumentException("Invalid or duplicate Python keyword name");
                }
            }
            if (operation == Operation.CONSTRUCT && result != Result.HANDLE)
                throw new IllegalArgumentException("Python constructors must return a handle");
            if (operation == Operation.GETATTR || operation == Operation.SETATTR) {
                int expected = operation == Operation.GETATTR ? 1 : 2;
                if (parameters.size() != expected || named || operation == Operation.SETATTR
                        && (result != Result.JSON || parameters.get(1) == Argument.NUMBER_LIST))
                    throw new IllegalArgumentException("Invalid Python attribute parameter or result contract");
            }
        }
    }

    public enum Argument { JSON, NUMBER_LIST, HANDLE }

    public static final class PythonError extends IOException {
        private PythonError(String message) {
            super(message);
        }
    }

    public final class Handle implements AutoCloseable {
        private final long id;
        private boolean released;

        private Handle(long id) {
            this.id = id;
        }

        private PythonSession owner() {
            return PythonSession.this;
        }

        @Override
        public void close() throws IOException, InterruptedException {
            synchronized (PythonSession.this) {
                if (released) return;
                if (!closed) exchange(Map.of("version", 1, "op", "release", "handle", id));
                released = true;
            }
        }
    }

    private final Process process;
    private final BufferedInputStream input;
    private final ExecutorService io;
    private final long timeoutMillis;
    private volatile boolean closed;

    public static PythonSession openConfigured() throws IOException {
        String interpreter = System.getenv("BHASH_PYTHON");
        if (interpreter == null || interpreter.isBlank())
            throw new IOException("Set BHASH_PYTHON to the absolute path of a trusted CPython interpreter.");
        long timeout = Long.parseLong(System.getProperty("bhash.python.timeoutMillis", "30000"));
        return new PythonSession(Path.of(interpreter), Duration.ofMillis(timeout));
    }

    public PythonSession(Path executable, Duration timeout) throws IOException {
        timeoutMillis = timeout.toMillis();
        if (timeoutMillis < 1) throw new IllegalArgumentException("Expected a positive timeout");
        if (!executable.isAbsolute() || !Files.isRegularFile(executable)) {
            throw new IllegalArgumentException("Expected an absolute path to CPython");
        }
        var source = new ByteArrayOutputStream();
        for (String name : WORKER_RESOURCES) {
            try (var resource = PythonSession.class.getResourceAsStream(name)) {
                if (resource == null) throw new IOException("Missing CPython resource: " + name);
                resource.transferTo(source);
                source.write('\n');
            }
        }
        // A single ASCII argument avoids Windows command-line quoting of embedded Python source.
        var worker = Base64.getEncoder().encodeToString(source.toByteArray());
        String bootstrap = "exec(__import__('base64').b64decode('" + worker + "'))";
        var launcher = new ProcessBuilder(executable.toString(), "-I", "-X", "utf8", "-c", bootstrap)
            .redirectError(ProcessBuilder.Redirect.DISCARD);
        process = launcher.start();
        input = new BufferedInputStream(process.getInputStream());
        io = Executors.newSingleThreadExecutor(task -> {
            var thread = new Thread(task, "bhash-python");
            thread.setDaemon(true);
            return thread;
        });
    }

    public synchronized Object call(Binding binding, Object... arguments)
            throws IOException, InterruptedException {
        if (binding.parameters().size() != arguments.length) {
            throw new IllegalArgumentException("Incorrect number of Python arguments");
        }
        var encoded = new ArrayList<JsonObject>(arguments.length);
        var keywords = new LinkedHashMap<String, JsonObject>();
        JsonObject receiver = null;
        boolean object = binding.operation() == Operation.METHOD || binding.operation() == Operation.GETATTR
            || binding.operation() == Operation.SETATTR;
        for (int index = 0; index < arguments.length; index++) {
            var argument = arguments[index];
            var item = new JsonObject();
            var parameter = binding.parameters().get(index);
            if (parameter == Argument.HANDLE) {
                if (!(argument instanceof Handle handle) || handle.owner() != this || handle.released) {
                    throw new IllegalArgumentException("Expected a live handle from this session");
                }
                item.addProperty("handle", handle.id);
            } else if (parameter == Argument.NUMBER_LIST) {
                if (!(argument instanceof List<?> list) || list.stream().anyMatch(
                        value -> !(value instanceof Number number) || !Double.isFinite(number.doubleValue()))) {
                    throw new IllegalArgumentException("Expected a list of finite numbers");
                }
                item.add("value", JSON.toJsonTree(list));
            } else if (argument instanceof JsonElement value) {
                item.add("value", value);
            } else {
                throw new IllegalArgumentException("Expected a JSON value");
            }
            String name = binding.keywordNames().get(index);
            if (object && index == 0) receiver = item;
            else if (name.isEmpty()) encoded.add(item);
            else keywords.put(name, item);
        }
        var request = new LinkedHashMap<String, Object>();
        request.put("version", 1);
        request.put("op", binding.operation().name().toLowerCase(Locale.ROOT));
        request.put("module", binding.module());
        request.put("function", binding.function());
        request.put("args", encoded);
        request.put("kwargs", keywords);
        request.put("result", binding.result().name().toLowerCase(Locale.ROOT));
        if (!binding.resultShape().isEmpty()) request.put("resultShape", binding.resultShape());
        if (receiver != null) request.put("receiver", receiver.get("handle"));
        JsonElement value = exchange(request);
        if (binding.result() == Result.NUMBER) return value.getAsDouble();
        if (binding.result() == Result.HANDLE) return new Handle(value.getAsLong());
        return value;
    }

    private JsonElement exchange(Map<String, ?> request) throws IOException, InterruptedException {
        if (closed) throw new IOException("Python session is closed");
        var frame = (JSON.toJson(request) + "\n").getBytes(StandardCharsets.UTF_8);
        if (frame.length > MAX_FRAME) throw new IOException("Python request exceeds the frame limit");
        try {
            var response = io.submit(() -> {
                process.getOutputStream().write(frame);
                process.getOutputStream().flush();
                return readResponse();
            }).get(timeoutMillis, TimeUnit.MILLISECONDS);
            if (response.has("error")) {
                throw new PythonError(response.get("error").getAsString() + ": "
                    + response.get("message").getAsString());
            }
            return response.get("value");
        } catch (TimeoutException error) {
            close();
            throw new IOException("Python request timed out", error);
        } catch (InterruptedException error) {
            close();
            throw error;
        } catch (ExecutionException | RejectedExecutionException error) {
            close();
            throw new IOException("Python worker is unavailable", error);
        }
    }

    private JsonObject readResponse() throws IOException {
        var frame = new ByteArrayOutputStream();
        for (int index = 0; index < MAX_FRAME; index++) {
            int value = input.read();
            if (value < 0) throw new IOException("Python worker exited");
            if (value == '\n') {
                var response = JsonParser.parseString(frame.toString(StandardCharsets.UTF_8)).getAsJsonObject();
                if (response.get("version").getAsInt() != 1
                        || response.has("value") == response.has("error")) {
                    throw new IOException("Invalid Python response");
                }
                return response;
            }
            frame.write(value);
        }
        throw new IOException("Python response exceeds the frame limit");
    }

    @Override
    public void close() {
        closed = true;
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
        // Let submitted requests finish with EOF or a broken pipe, including queued tasks.
        io.shutdown();
    }
}
