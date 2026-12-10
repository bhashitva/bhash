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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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
    public static final List<String> WORKER_RESOURCES = List.of("files.py", "excel.py", "plot.py", "environment.py", "arrays.py", "worker.py");
    private static final int MAX_FRAME = 1_048_576;
    public static final int MAX_BINARY = 8 * 1024 * 1024;
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();

    public enum Result { JSON, NUMBER, HANDLE, INT64_ARRAY, FLOAT64_ARRAY, INT64_MATRIX, FLOAT64_MATRIX }
    public enum Operation { CALL, CONSTRUCT, METHOD, GETATTR, SETATTR }
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z_0-9]*");

    /** Empty keyword names mark positional parameters; object operations take the receiver first. */
    public record Binding(String module, String function, List<Argument> parameters, Result result,
                          Operation operation, List<String> keywordNames, String resultShape, String argumentShapes) {
        public Binding(String module, String function, List<Argument> parameters, Result result,
                       Operation operation, List<String> keywordNames, String resultShape) {
            this(module, function, parameters, result, operation, keywordNames, resultShape, "");
        }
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
            Objects.requireNonNull(argumentShapes);
            if (!argumentShapes.isEmpty()) {
                if (argumentShapes.getBytes(StandardCharsets.UTF_8).length > 16_384)
                    throw new IllegalArgumentException("Argument shapes exceed 16 KiB");
                var shapes = JsonParser.parseString(argumentShapes);
                if (!shapes.isJsonArray() || shapes.getAsJsonArray().size() != parameters.size())
                    throw new IllegalArgumentException("Expected one shape per Python parameter");
                for (int i = 0; i < parameters.size(); i++) {
                    var shape = shapes.getAsJsonArray().get(i);
                    if (!shape.isJsonNull()) {
                        if (parameters.get(i) != Argument.JSON) throw new IllegalArgumentException("Shapes require JSON arguments");
                        validateRecordShape(shape, 0, new int[]{0});
                    }
                }
            }
            Objects.requireNonNull(resultShape);
            if (!resultShape.isEmpty()) {
                if (resultShape.startsWith("{")) {
                    if (result != Result.JSON || resultShape.getBytes(StandardCharsets.UTF_8).length > 16_384)
                        throw new IllegalArgumentException("Invalid structured result shape");
                    validateRecordShape(JsonParser.parseString(resultShape), 0, new int[]{0});
                } else {
                    String[] containers = resultShape.split("/", -1);
                    if (result != Result.JSON || containers.length > 6)
                        throw new IllegalArgumentException("Result shapes require JSON and at most six container levels");
                    for (String container : containers)
                        if (!container.equals("list") && !container.equals("map") && !container.equals("nullable"))
                            throw new IllegalArgumentException("Result shape steps must be list, map or nullable");
                }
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

    public enum Argument { JSON, NUMBER_LIST, HANDLE, INT64_ARRAY, FLOAT64_ARRAY, INT64_MATRIX, FLOAT64_MATRIX }

    private static void validateRecordShape(JsonElement shape, int depth, int[] budget) {
        if (depth > 6 || ++budget[0] > 512)
            throw new IllegalArgumentException("Structured result shape exceeds limits");
        if (shape.isJsonPrimitive() && shape.getAsJsonPrimitive().isString()
                && List.of("text", "integer", "number", "boolean", "json").contains(shape.getAsString())) return;
        if (!shape.isJsonObject() || shape.getAsJsonObject().size() != 1)
            throw new IllegalArgumentException("Invalid structured result shape");
        var entry = shape.getAsJsonObject().entrySet().iterator().next();
        String kind = entry.getKey();
        JsonElement child = entry.getValue();
        if (kind.equals("namedtuple") || kind.equals("enum")) {
            if (!child.isJsonObject()) throw new IllegalArgumentException("Invalid structured Python type");
            var target = child.getAsJsonObject();
            String field = kind.equals("namedtuple") ? "fields" : "members";
            if (!target.keySet().equals(java.util.Set.of("module", "class", field)))
                throw new IllegalArgumentException("Invalid structured Python target fields");
            for (String key : List.of("module", "class")) {
                var name = target.get(key);
                if (!name.isJsonPrimitive() || !name.getAsJsonPrimitive().isString())
                    throw new IllegalArgumentException("Invalid structured Python target");
                for (String part : (key.equals("module") ? name.getAsString().split("\\.", -1) : new String[]{name.getAsString()}))
                    if (!IDENTIFIER.matcher(part).matches()) throw new IllegalArgumentException("Invalid structured Python target");
            }
            child = target.get(field);
            if (kind.equals("enum")) {
                if (!child.isJsonArray() || child.getAsJsonArray().size() < 1 || child.getAsJsonArray().size() > 64)
                    throw new IllegalArgumentException("Invalid enum members");
                var names = new HashSet<String>();
                for (var name : child.getAsJsonArray())
                    if (!name.isJsonPrimitive() || !name.getAsJsonPrimitive().isString()
                            || !IDENTIFIER.matcher(name.getAsString()).matches() || !names.add(name.getAsString()))
                        throw new IllegalArgumentException("Invalid enum members");
                return;
            }
        }
        if (kind.equals("record") || kind.equals("namedtuple")) {
            if (!child.isJsonObject()) throw new IllegalArgumentException("Invalid record fields");
            var fields = child.getAsJsonObject();
            if (fields.size() < 1 || fields.size() > 32) throw new IllegalArgumentException("Invalid record fields");
            for (var field : fields.entrySet()) {
                if (!IDENTIFIER.matcher(field.getKey()).matches()) throw new IllegalArgumentException("Invalid record field name");
                validateRecordShape(field.getValue(), depth + 1, budget);
            }
        } else if (kind.equals("tuple")) {
            if (!child.isJsonArray() || child.getAsJsonArray().size() < 1 || child.getAsJsonArray().size() > 32)
                throw new IllegalArgumentException("Invalid tuple fields");
            for (var field : child.getAsJsonArray()) validateRecordShape(field, depth + 1, budget);
        } else if (List.of("list", "map", "nullable").contains(kind)) {
            validateRecordShape(entry.getValue(), depth + 1, budget);
        } else throw new IllegalArgumentException("Invalid structured result kind");
    }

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
        var requirements=PythonRequirements.embedded();
        Path application;
        try{application=Path.of(PythonSession.class.getProtectionDomain().getCodeSource().getLocation().toURI());if(!Files.isDirectory(application))application=application.getParent();}
        catch(java.net.URISyntaxException error){throw new IOException("Cannot locate the Python-enabled application",error);}
        String override=System.getenv("BHASH_PYTHON"),project=System.getenv("BHASH_PYTHON_PROJECT");
        if((override==null||override.isBlank())&&project!=null&&!project.isBlank()){
            application=Path.of(project);if(!application.isAbsolute()||!Files.isDirectory(application))throw new IOException("Invalid Python project location");
        }
        return openConfigured(requirements,application,override);
    }

    public static PythonSession openConfigured(PythonRequirements requirements,Path application,String override) throws IOException {
        if(requirements==null&&(override==null||override.isBlank()))throw new IOException("Set BHASH_PYTHON to the absolute path of a trusted CPython interpreter.");
        Path interpreter=requirements==null?PythonRequirements.absolute(override==null?"":override):requirements.interpreter(application,override);
        long timeout=Long.parseLong(System.getProperty("bhash.python.timeoutMillis","30000"));
        var worker=new PythonSession(interpreter,Duration.ofMillis(timeout));
        try {
            if(requirements!=null)worker.exchange(Map.of("version",1,"op","environment","environment",requirements.desktop()));
            return worker;
        }catch(IOException|RuntimeException error){worker.close();throw error;}
        catch(InterruptedException interrupted){worker.close();Thread.currentThread().interrupt();throw new IOException("Python environment inspection interrupted",interrupted);}
    }

    public PythonSession(Path executable, Duration timeout) throws IOException {
        timeoutMillis = timeout.toMillis();
        if (timeoutMillis < 1) throw new IllegalArgumentException("Expected a positive timeout");
        if (!executable.isAbsolute() || !Files.isRegularFile(executable)) {
            throw new IllegalArgumentException("Expected an absolute path to CPython");
        }
        String bootstrap = workerBootstrap(WORKER_RESOURCES, "");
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

    public static String nativeBootstrap(PythonRequirements requirements) throws IOException {
        var resources = new ArrayList<>(WORKER_RESOURCES);
        resources.add("native.py");
        var identity = requirements == null ? "None" : "__import__('json').loads(__import__('base64').b64decode('"
            + Base64.getEncoder().encodeToString(requirements.desktop().toString().getBytes(StandardCharsets.UTF_8)) + "'))";
        return workerBootstrap(resources, "\nserve_native(" + identity + ")\n");
    }

    private static String workerBootstrap(List<String> resources, String tail) throws IOException {
        var source = new ByteArrayOutputStream();
        for (String name : resources) {
            try (var resource = PythonSession.class.getResourceAsStream(name)) {
                if (resource == null) throw new IOException("Missing CPython resource: " + name);
                resource.transferTo(source);
                source.write('\n');
            }
        }
        source.write(tail.getBytes(StandardCharsets.UTF_8));
        // Compression keeps the ASCII bootstrap below Windows' command-line limit.
        var compressed = new ByteArrayOutputStream();
        try (var deflater = new java.util.zip.DeflaterOutputStream(compressed)) {
            source.writeTo(deflater);
        }
        var worker = Base64.getEncoder().encodeToString(compressed.toByteArray());
        return "exec(__import__('zlib').decompress(__import__('base64').b64decode('" + worker
            + (tail.isEmpty() ? "')))" : "')),{'__name__':'bhash_native'})");
    }

    private static boolean arrayKind(Enum<?> kind) { return kind.name().endsWith("_ARRAY") || kind.name().endsWith("_MATRIX"); }
    private static boolean matrixKind(Enum<?> kind) { return kind.name().endsWith("_MATRIX"); }
    private static boolean integerKind(Enum<?> kind) { return kind.name().startsWith("INT64_"); }
    private static int[] matrixShape(Object value, boolean integers) {
        if (!(integers ? value instanceof long[][] : value instanceof double[][]))
            throw new IllegalArgumentException("Expected the declared matrix type");
        var rows=(Object[])value;
        if(rows.length>MAX_BINARY/8)throw new IllegalArgumentException("Python matrix dimension limit exceeded");
        int columns=rows.length==0?0:rows[0]==null?-1:java.lang.reflect.Array.getLength(rows[0]);
        if(columns<0||columns>MAX_BINARY/8||(long)rows.length*columns>MAX_BINARY/8)
            throw new IllegalArgumentException("Python matrix binary limit exceeded");
        for(Object row:rows)if(row==null||java.lang.reflect.Array.getLength(row)!=columns)
            throw new IllegalArgumentException("Expected a rectangular non-null matrix");
        return new int[]{rows.length,columns};
    }

    public synchronized Object call(Binding binding, Object... arguments)
            throws IOException, InterruptedException {
        if (binding.parameters().size() != arguments.length) {
            throw new IllegalArgumentException("Incorrect number of Python arguments");
        }
        var encoded = new ArrayList<JsonObject>(arguments.length);
        int total = 0;
        for (int i = 0; i < arguments.length; i++) {
            var kind = binding.parameters().get(i);
            if (arrayKind(kind)) {
                int length = matrixKind(kind) ? java.util.Arrays.stream(matrixShape(arguments[i],integerKind(kind))).reduce(1,(a,b)->a*b)
                    : kind == Argument.INT64_ARRAY && arguments[i] instanceof long[] values ? values.length
                    : kind == Argument.FLOAT64_ARRAY && arguments[i] instanceof double[] values ? values.length : -1;
                if (length < 0 || length > (MAX_BINARY - total) / 8)
                    throw new IllegalArgumentException("Invalid array type or Python binary limit exceeded");
                total += length * 8;
            }
        }
        var binary = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        var keywords = new LinkedHashMap<String, JsonObject>();
        JsonObject receiver = null;
        boolean object = binding.operation() == Operation.METHOD || binding.operation() == Operation.GETATTR
            || binding.operation() == Operation.SETATTR;
        var argumentShapes = binding.argumentShapes().isEmpty() ? null : JsonParser.parseString(binding.argumentShapes()).getAsJsonArray();
        for (int index = 0; index < arguments.length; index++) {
            var argument = arguments[index];
            var item = new JsonObject();
            var parameter = binding.parameters().get(index);
            if (arrayKind(parameter)) {
                var descriptor = new JsonObject();
                descriptor.addProperty("dtype", integerKind(parameter) ? "int64" : "float64");
                descriptor.addProperty("offset", binary.position());
                if (matrixKind(parameter)) {
                    int[] shape=matrixShape(argument,integerKind(parameter));
                    descriptor.add("shape",JSON.toJsonTree(shape));
                    if(integerKind(parameter))for(long[] row:(long[][])argument)for(long number:row)binary.putLong(number);
                    else for(double[] row:(double[][])argument)for(double number:row) {
                        if(!Double.isFinite(number))throw new IllegalArgumentException("Expected finite float64 matrix elements");
                        binary.putDouble(number);
                    }
                } else if (argument instanceof long[] values) {
                    descriptor.addProperty("length", values.length);
                    for (long value : values) binary.putLong(value);
                } else {
                    var values = (double[]) argument;
                    descriptor.addProperty("length", values.length);
                    for (double value : values) {
                        if (!Double.isFinite(value)) throw new IllegalArgumentException("Expected finite float64 array elements");
                        binary.putDouble(value);
                    }
                }
                item.add("array", descriptor);
            } else if (parameter == Argument.HANDLE) {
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
            if (argumentShapes != null && !argumentShapes.get(index).isJsonNull()) item.add("shape", argumentShapes.get(index));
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
        if (total != 0) request.put("binary", total);
        var reply = exchangeBinary(request, binary.array());
        JsonElement value = reply.header().get("value");
        if (arrayKind(binding.result())) {
            try {
                var descriptor = value.getAsJsonObject();
                String expected = integerKind(binding.result()) ? "int64" : "float64";
                boolean matrix=matrixKind(binding.result());int rows=0,columns=0;
                int length;
                if(matrix) {
                    var shape=descriptor.getAsJsonArray("shape");
                    if(shape.size()!=2)throw new IllegalArgumentException("Invalid matrix shape");
                    rows=boundedCount(shape.get(0),MAX_BINARY/8);columns=boundedCount(shape.get(1),MAX_BINARY/8);
                    long count=(long)rows*columns;
                    if(count>MAX_BINARY/8||rows==0&&columns!=0)throw new IllegalArgumentException("Invalid matrix dimensions");
                    length=(int)count;
                }else length=boundedCount(descriptor.get("length"), MAX_BINARY / 8);
                if (!descriptor.keySet().equals(java.util.Set.of("dtype", matrix?"shape":"length"))
                        || !expected.equals(descriptor.get("dtype").getAsString()) || reply.binary().length != length * 8
                        || !reply.header().has("binary")) throw new IllegalArgumentException("Invalid array result");
                var bytes = ByteBuffer.wrap(reply.binary()).order(ByteOrder.LITTLE_ENDIAN);
                if (integerKind(binding.result())) {
                    var result = new long[length];for (int i = 0; i < length; i++) result[i] = bytes.getLong();
                    if(matrix) {var output=new long[rows][columns];for(int i=0;i<rows;i++)System.arraycopy(result,i*columns,output[i],0,columns);return output;}
                    return result;
                }
                var result = new double[length];
                for (int i = 0; i < length; i++) {
                    result[i] = bytes.getDouble();
                    if (!Double.isFinite(result[i])) throw new IllegalArgumentException("Invalid non-finite array response");
                }
                if(matrix) {var output=new double[rows][columns];for(int i=0;i<rows;i++)System.arraycopy(result,i*columns,output[i],0,columns);return output;}
                return result;
            } catch (RuntimeException | IOException error) { close(); throw new IOException("Invalid Python array response", error); }
        }
        if (reply.header().has("binary")) { close(); throw new IOException("Unexpected Python binary response"); }
        if (binding.result() == Result.NUMBER) return value.getAsDouble();
        if (binding.result() == Result.HANDLE) return new Handle(value.getAsLong());
        return value;
    }

    private JsonElement exchange(Map<String, ?> request) throws IOException, InterruptedException {
        var reply = exchangeBinary(request, new byte[0]);
        if (reply.header().has("binary")) { close(); throw new IOException("Unexpected Python binary response"); }
        return reply.header().get("value");
    }

    private record Reply(JsonObject header, byte[] binary) {}

    private Reply exchangeBinary(Map<String, ?> request, byte[] binary) throws IOException, InterruptedException {
        if (closed) throw new IOException("Python session is closed");
        var frame = (JSON.toJson(request) + "\n").getBytes(StandardCharsets.UTF_8);
        if (frame.length > MAX_FRAME) throw new IOException("Python request exceeds the frame limit");
        try {
            var response = io.submit(() -> {
                process.getOutputStream().write(frame);
                process.getOutputStream().write(binary);
                process.getOutputStream().flush();
                return readResponse();
            }).get(timeoutMillis, TimeUnit.MILLISECONDS);
            if (response.header().has("error")) {
                if (response.header().has("binary")) { close(); throw new IOException("Invalid Python error response"); }
                throw new PythonError(response.header().get("error").getAsString() + ": "
                    + response.header().get("message").getAsString());
            }
            return response;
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

    private static int boundedCount(JsonElement value, int maximum) throws IOException {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !value.getAsString().matches("0|[1-9][0-9]{0,7}")) throw new IOException("Invalid Python binary size");
        long count = value.getAsLong();
        if (count > maximum) throw new IOException("Python binary limit exceeded");
        return (int) count;
    }

    private Reply readResponse() throws IOException {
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
                int count = response.has("binary") ? boundedCount(response.get("binary"), MAX_BINARY) : 0;
                byte[] binary = input.readNBytes(count);
                if (binary.length != count) throw new IOException("Truncated Python binary payload");
                return new Reply(response, binary);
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
