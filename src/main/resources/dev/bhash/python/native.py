# SPDX-License-Identifier: Apache-2.0
"""Native host adapter for the shared CPython dispatcher.

The private native channel has length-prefixed UTF-8 requests and byte responses.
Only the adapter and the executable see host-side binding and handle wrappers.
"""
import secrets
import struct

NATIVE_LIMIT = 32 * 1024 * 1024

_NATIVE_BOUND_RESULTS = {
    "Handle": "handle", "Json": "json", "Number": "number",
    "HandleArrays": "handle", "JsonArrays": "json", "NumberArrays": "number",
    "IntArray": "int64_array", "FloatArray": "float64_array",
    "IntMatrix": "int64_matrix", "FloatMatrix": "float64_matrix",
}
_NATIVE_HELPERS = {
    "pythonMean": ("statistics", "mean", (), "number"),
    "pythonMedian": ("statistics", "median", (), "number"),
    "pythonStdev": ("statistics", "stdev", (), "number"),
    "pythonNumpyMean": ("numpy", "mean", (), "number"),
    "pythonVariance": ("numpy", "var", (), "number"),
    "pythonExcelRead": ("_bhash_excel", "read_sheet", (), "handle"),
    "pythonExcelSum": ("_bhash_excel", "group_sum", (0,), "handle"),
    "pythonExcelFilterMinimum": ("_bhash_excel", "filter_minimum", (0,), "handle"),
    "pythonExcelWrite": ("_bhash_excel", "write_sheet", (0,), "json"),
    "pythonBarPng": ("_bhash_plot", "bar_png", (0,), "json"),
}


def native_json(text):
    def pairs(items):
        result = {}
        for name, value in items:
            if name in result:
                raise ValueError("Duplicate Python binding field: " + name)
            result[name] = value
        return result

    def invalid_constant(name):
        raise ValueError("Invalid JSON constant: " + name)

    return json.loads(text, object_pairs_hook=pairs, parse_constant=invalid_constant)


def native_declaration(text):
    value = native_json(text)
    operation = value.get("operation", "call")
    receiver = operation in ("method", "getattr", "setattr")
    keys = {"function", "parameters", "result"} | (set() if receiver else {"module"})
    if (set(value) - {"operation", "resultShape", "argumentShapes"} != keys
            or operation not in ("call", "construct", "method", "getattr", "setattr")):
        raise ValueError("Invalid fields for the Python binding operation")
    names = [value["function"]] + ([] if receiver else value["module"].split("."))
    if not all(IDENTIFIER.fullmatch(name) for name in names):
        raise ValueError("Invalid Python module or function name")
    result = value["result"]
    if result not in ("json", "number", "handle", *ARRAY_TYPES):
        raise ValueError("Invalid Python result type")
    if type(value["parameters"]) is not list:
        raise ValueError("Python parameters must be an array")
    parameters = []
    keyword_names = set()
    for parameter in value["parameters"]:
        name = ""
        if isinstance(parameter, dict):
            if set(parameter) != {"name", "type"}:
                raise ValueError("Python keyword parameters require name and type")
            name, parameter = parameter["name"], parameter["type"]
            if not IDENTIFIER.fullmatch(name) or name in keyword_names:
                raise ValueError("Invalid or duplicate Python keyword name")
            keyword_names.add(name)
        elif keyword_names:
            raise ValueError("Positional Python parameters must precede keywords")
        if parameter not in ("json", "handle", *ARRAY_TYPES):
            raise ValueError("Invalid Python parameter type")
        parameters.append((name, parameter))
    if receiver and (not parameters or parameters[0] != ("", "handle")):
        raise ValueError("Python object operations require a first positional handle and no module")
    if operation == "construct" and result != "handle":
        raise ValueError("Python constructors must return a handle")
    if operation in ("getattr", "setattr") and (
            keyword_names or len(parameters) != (1 if operation == "getattr" else 2)
            or operation == "setattr" and result != "json"):
        raise ValueError("Invalid Python attribute parameter or result contract")
    shapes = [None] * len(parameters)
    if "argumentShapes" in value:
        encoded = value["argumentShapes"]
        if not encoded or len(encoded.encode("utf-8")) > 16384:
            raise ValueError("Invalid Python argument shapes")
        shapes = native_json(encoded)
        if type(shapes) is not list or len(shapes) != len(parameters):
            raise ValueError("Expected one shape per Python parameter")
        for (_, kind), shape in zip(parameters, shapes):
            if shape is not None:
                if kind != "json":
                    raise ValueError("Shapes require JSON arguments")
                record_shape(shape)
    if "resultShape" in value:
        shape = value["resultShape"]
        if result != "json" or not shape or len(shape.encode("utf-8")) > 16384:
            raise ValueError("Invalid structured result shape")
        if shape.startswith("{"):
            record_shape(native_json(shape))
        elif len(shape.split("/")) > 6 or any(item not in ("list", "map", "nullable") for item in shape.split("/")):
            raise ValueError("Invalid result shape container")
    return value, operation, parameters, shapes


def native_arguments(text):
    if len(text.encode("utf-8")) > MAX_FRAME:
        raise ValueError("Python arguments exceed the frame limit")
    result = native_json(text)
    if type(result) is not list:
        raise ValueError("Python arguments must be a JSON array")
    return result


class NativePython:
    def __init__(self):
        self.state = {"handles": {}, "next_handle": 1}
        self.generation = secrets.token_hex(16)
        self.providers = {"_bhash_excel": EXCEL_BINDINGS, "_bhash_plot": PLOT_BINDINGS}

    def handle(self, token):
        if not isinstance(token, str) or not token.startswith(self.generation + ":"):
            raise ValueError("Python object belongs to another session or is closed")
        handle = int(token.split(":", 1)[1])
        if handle not in self.state["handles"]:
            raise ValueError("Python object has been released")
        return handle

    def dispatch(self, op, args):
        binary = bytearray()
        if op == "pythonDeclare":
            native_declaration(args[0])
            return args[0].encode("utf-8")
        if op == "pythonRelease":
            request = dict(version=1, op="release", handle=self.handle(args[0]))
            result = "json"
        elif op == "pythonCall":
            module, name, text = args
            request = dict(version=1, op="call", module=module, function=name, result="json",
                           args=[{"value": v} for v in native_arguments(text)])
            result = "json"
        elif op.startswith("pythonBound"):
            binding, operation, parameters, shapes = native_declaration(args[0])
            result = binding["result"]
            if _NATIVE_BOUND_RESULTS[op.removeprefix("pythonBound")] != result:
                raise ValueError("Python invocation does not match the declared result")
            values = {"json": iter(native_arguments(args[1])), "handle": iter(args[2]),
                      "array": iter(args[3] if len(args) > 3 else ())}
            request = dict(version=1, op=operation, function=binding["function"], result=result, args=[], kwargs={})
            if "module" in binding:
                request["module"] = binding["module"]
            if "resultShape" in binding:
                request["resultShape"] = binding["resultShape"]
            for index, ((name, kind), shape) in enumerate(zip(parameters, shapes)):
                try:
                    item = next(values[kind if kind in ("json", "handle") else "array"])
                except StopIteration:
                    raise ValueError("Missing Python argument for declared parameter") from None
                if kind == "handle":
                    item = {"handle": self.handle(item)}
                    if index == 0 and operation in ("method", "getattr", "setattr"):
                        request["receiver"] = item["handle"]
                        continue
                elif kind == "json":
                    item = {"value": item, **({"shape": shape} if shape is not None else {})}
                else:
                    actual, data = item
                    if actual != kind:
                        raise ValueError("Expected the declared numeric array type")
                    matrix = kind.endswith("_matrix")
                    if matrix:
                        columns = len(data[0]) if data else 0
                        if any(type(row) is not list or len(row) != columns for row in data):
                            raise ValueError("Expected a rectangular Python matrix")
                        length = matrix_shape([len(data), columns])
                        if len(binary) + length * 8 > MAX_BINARY:
                            raise ValueError("Python binary arguments exceed the limit")
                        elements = (element for row in data for element in row)
                        dimensions = {"shape": [len(data), columns]}
                    else:
                        length = len(data)
                        if len(binary) + length * 8 > MAX_BINARY:
                            raise ValueError("Python binary arguments exceed the limit")
                        elements, dimensions = iter(data), {"length": length}
                    dtype = ARRAY_TYPES[kind]
                    offset = len(binary)
                    formatter = struct.Struct("<q" if dtype == "int64" else "<d")
                    for element in elements:
                        binary.extend(formatter.pack(element))
                    item = {"array": {"dtype": dtype, "offset": offset, **dimensions}}
                if name:
                    request["kwargs"][name] = item
                else:
                    request["args"].append(item)
            sentinel = object()
            if any(next(items, sentinel) is not sentinel for items in values.values()):
                raise ValueError("Too many arguments for the Python binding")
        else:
            module, function, handles, result = _NATIVE_HELPERS[op]
            if result == "number":
                values = args[0]
                if not values or any(type(item) not in (int, float) or not math.isfinite(item) for item in values):
                    raise ValueError("Expected a nonempty list of finite numbers")
            request = dict(version=1, op="call", module=module, function=function, result=result,
                           args=[{"handle": self.handle(v)} if i in handles else {"value": v}
                                 for i, v in enumerate(args)])
        if binary:
            request["binary"] = len(binary)
        frame = encode(request)
        header, payload = dispatch_binary(frame, self.state, self.providers, binary)
        response = json.loads(header)
        if "error" in response:
            raise RuntimeError(response["error"] + ": " + response["message"])
        value = response["value"]
        if result == "handle":
            return (self.generation + ":" + str(value)).encode("ascii")
        if result in ARRAY_TYPES:
            shape = value.get("shape", [value.get("length"), 0])
            return struct.pack("<QQ", *shape) + payload
        return json.dumps(value, ensure_ascii=False, separators=(",", ":"), allow_nan=False).encode("utf-8")


def serve_native(requirements):
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        sys.exit("CPython 3.10 or newer is required")
    with os.fdopen(os.dup(0), "rb") as requests, os.fdopen(os.dup(1), "wb") as responses:
        with open(os.devnull, "r+b") as discard:
            for fd in (0, 1, 2):
                os.dup2(discard.fileno(), fd)
        worker = NativePython()
        startup_error = None
        if requirements is not None:
            try:
                if len(sys.argv) > 1 and sys.argv[1] == "managed":
                    from pathlib import Path
                    marker = Path(sys.prefix) / "bhash-python.json"
                    if marker.is_symlink() or marker.stat().st_size > 65536:
                        raise ValueError("Invalid Python environment marker")
                    metadata = native_json(marker.read_text(encoding="utf-8"))
                    if (metadata.get("managedBy") != "bhash-python" or metadata.get("ready") is not True
                            or metadata.get("requirements") != requirements):
                        raise ValueError("Python environment is incomplete or requirements changed. Run python setup.")
                environment_report(requirements)
            except Exception as error:
                startup_error = str(error)
        while size := requests.read(4):
            if len(size) != 4 or (length := int.from_bytes(size, "little")) > NATIVE_LIMIT:
                return
            payload = requests.read(length)
            if len(payload) != length:
                return
            try:
                if startup_error is not None:
                    raise ValueError(startup_error)
                op, args = native_json(payload)
                body = b"\0" + worker.dispatch(op, args)
            except Exception as error:
                body = b"\1" + str(error)[:2048].encode("utf-8", "replace")
            responses.write(struct.pack("<I", len(body)))
            responses.write(body)
            responses.flush()
