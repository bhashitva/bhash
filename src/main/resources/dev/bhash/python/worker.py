# SPDX-License-Identifier: Apache-2.0
"""Private CPython worker protocol. Launch only for trusted local programs."""

import importlib
import json
import math
import numbers
import os
import re
import sys

VERSION = 1
MAX_FRAME = 1_048_576
MAX_HANDLES = 1024
IDENTIFIER = re.compile(r"[A-Za-z_][A-Za-z_0-9]*\Z")


def invoke(request, handles, providers, binary=b""):
    # Locals, especially bound methods and their receivers, must not outlive a request.
    def argument(item, path):
        if "shape" in item:
            if set(item) != {"value", "shape"}:
                raise ValueError("Structured arguments require a JSON value")
            record_shape(item["shape"])
            return record_result(item["value"], item["shape"], path, True)
        if "array" in item:
            return array_argument(item["array"], binary)
        return handles[item["handle"]] if "handle" in item else item["value"]

    operation = request["op"]
    name = request["function"]
    if not isinstance(name, str) or not IDENTIFIER.fullmatch(name):
        raise ValueError("Expected a Python function or member identifier")
    shapes = [item["shape"] for item in [*request["args"], *request.get("kwargs", {}).values()] if "shape" in item]
    if len(json.dumps(shapes, ensure_ascii=False, separators=(",", ":")).encode("utf-8")) > 16_384:
        raise ValueError("Argument shapes exceed 16 KiB")
    arguments = [argument(item, f"argument[{i}]") for i, item in enumerate(request["args"])]
    keywords = {key: argument(item, f"argument.{key}") for key, item in request.get("kwargs", {}).items()}
    if not all(IDENTIFIER.fullmatch(key) for key in keywords):
        raise ValueError("Expected Python keyword identifiers")
    if operation in ("call", "construct"):
        module = request["module"].split(".")
        if not all(IDENTIFIER.fullmatch(part) for part in module):
            raise ValueError("Expected a dotted Python module identifier")
        module_name = ".".join(module)
        function = (providers[module_name][name] if module_name in providers
                    else getattr(importlib.import_module(module_name), name))
        if operation == "construct" and not isinstance(function, type):
            raise TypeError("Expected a Python class constructor")
        return function(*arguments, **keywords)
    receiver = handles[request["receiver"]]
    if operation == "method":
        return getattr(receiver, name)(*arguments, **keywords)
    if keywords or len(arguments) != (1 if operation == "setattr" else 0):
        raise ValueError("Invalid Python attribute arguments")
    if operation == "getattr":
        return getattr(receiver, name)
    setattr(receiver, name, arguments[0])
    return None


def validate_result_shape(value, containers):
    if not containers:
        return
    if containers[0] == "nullable":
        if value is not None:
            validate_result_shape(value, containers[1:])
        return
    if containers[0] == "map":
        if not isinstance(value, dict) or not all(isinstance(key, str) for key in value):
            raise TypeError("Expected a Python dictionary with text keys")
        values = value.values()
    elif containers[0] == "list":
        if not isinstance(value, (list, tuple)):
            raise TypeError("Expected a Python list or tuple")
        values = value
    else:
        raise ValueError("Unknown result shape container")
    for item in values:
        validate_result_shape(item, containers[1:])


def record_shape(shape, depth=0, budget=None):
    budget = [0] if budget is None else budget
    budget[0] += 1
    if depth > 6 or budget[0] > 512:
        raise ValueError("Structured result shape exceeds limits")
    if isinstance(shape, str) and shape in ("text", "integer", "number", "boolean", "json"):
        return
    if not isinstance(shape, dict) or len(shape) != 1:
        raise ValueError("Invalid structured result shape")
    kind, child = next(iter(shape.items()))
    if kind in ("namedtuple", "enum"):
        field = "fields" if kind == "namedtuple" else "members"
        if not isinstance(child, dict) or set(child) != {"module", "class", field}:
            raise ValueError("Invalid structured Python type")
        if not isinstance(child["module"], str) or not all(IDENTIFIER.fullmatch(p) for p in child["module"].split(".")) or not isinstance(child["class"], str) or not IDENTIFIER.fullmatch(child["class"]):
            raise ValueError("Invalid structured Python target")
        if kind == "enum":
            names = child[field]
            if not isinstance(names, list) or not 1 <= len(names) <= 64 or any(not isinstance(n, str) or not IDENTIFIER.fullmatch(n) for n in names) or len(set(names)) != len(names):
                raise ValueError("Invalid enum members")
            return
        child = child[field]
    if kind in ("record", "namedtuple"):
        if not isinstance(child, dict) or not 1 <= len(child) <= 32 or any(not IDENTIFIER.fullmatch(k) for k in child):
            raise ValueError("Invalid record fields")
        for field in child.values():
            record_shape(field, depth + 1, budget)
    elif kind == "tuple":
        if not isinstance(child, list) or not 1 <= len(child) <= 32:
            raise ValueError("Invalid tuple fields")
        for field in child:
            record_shape(field, depth + 1, budget)
    elif kind in ("list", "map", "nullable"):
        record_shape(child, depth + 1, budget)
    else:
        raise ValueError("Invalid structured result kind")


def structured_target(spec, path):
    target = spec["module"] + "." + spec["class"]
    try:
        return getattr(importlib.import_module(spec["module"]), spec["class"])
    except (ImportError, AttributeError) as error:
        raise TypeError(f"{path}: cannot resolve {target}: {error}") from None


def record_result(value, shape, path="result", input_value=False):
    def fail(expected):
        raise TypeError(f"{path}: expected {expected}")
    if isinstance(shape, str):
        if shape == "json":
            return value
        valid = {"text": lambda: isinstance(value, str), "boolean": lambda: type(value) is bool,
                 "integer": lambda: type(value) is int and -(2**63) <= value < 2**63,
                 "number": lambda: not isinstance(value, bool) and isinstance(value, numbers.Real)}
        if not valid[shape]():
            fail(shape)
        if shape == "number":
            try:
                value = float(value)
            except OverflowError:
                fail("finite number")
            if not math.isfinite(value):
                fail("finite number")
        return value
    kind, child = next(iter(shape.items()))
    if kind == "nullable":
        return None if value is None else record_result(value, child, path, input_value)
    if kind == "enum":
        import enum
        cls = structured_target(child, path)
        if not isinstance(cls, type) or not issubclass(cls, enum.Enum):
            fail("Enum class")
        if any(n not in cls.__members__ or cls[n].name != n for n in child["members"]):
            fail("existing canonical enum members")
        if input_value:
            if type(value) is not str or value not in child["members"]:
                fail("mapped enum member name")
            return cls[value]
        if type(value) is not cls or value.name not in child["members"]:
            fail("mapped enum member of " + child["module"] + "." + child["class"])
        return value.name
    if kind == "tuple":
        if type(value) is not (list if input_value else tuple) or len(value) != len(child):
            fail(f"tuple with {len(child)} elements")
        items = [record_result(v, s, f"{path}[{i}]", input_value) for i, (v, s) in enumerate(zip(value, child))]
        return tuple(items) if input_value else items
    if kind in ("record", "namedtuple"):
        import dataclasses
        cls = None
        if kind == "namedtuple":
            cls = structured_target(child, path)
            child = child["fields"]
            names = getattr(cls, "_fields", None)
            if not isinstance(cls, type) or not issubclass(cls, tuple) or type(names) is not tuple or len(names) != len(child) or set(names) != set(child):
                fail("named tuple class with declared fields")
        if cls is not None and not input_value:
            if type(value) is not cls:
                fail("instance of declared named tuple class")
            fields, read = set(cls._fields), lambda key: getattr(value, key)
        elif not input_value and dataclasses.is_dataclass(value) and not isinstance(value, type):
            fields = {f.name for f in dataclasses.fields(value)}
            read = lambda key: getattr(value, key)
        elif isinstance(value, dict) and all(isinstance(k, str) for k in value):
            fields, read = set(value), value.__getitem__
        else:
            fail("dictionary or dataclass instance")
        missing, extra = set(child) - fields, fields - set(child)
        if missing or extra:
            raise TypeError(f"{path}: record fields missing={sorted(missing)} extra={sorted(extra)}")
        converted = {k: record_result(read(k), s, f"{path}.{k}", input_value) for k, s in child.items()}
        return cls(**converted) if cls is not None and input_value else converted
    if kind == "list":
        if not isinstance(value, (list, tuple)):
            fail("list or tuple")
        return [record_result(v, child, f"{path}[{i}]", input_value) for i, v in enumerate(value)]
    if not isinstance(value, dict) or not all(isinstance(k, str) for k in value):
        fail("dictionary with text keys")
    return {k: record_result(v, child, f"{path}[{k!r}]", input_value) for k, v in value.items()}


def dispatch_binary(frame, state, providers, binary=b""):
    handles = state["handles"]
    created = None
    try:
        request = json.loads(frame)
        if request["version"] != VERSION:
            raise ValueError("Unsupported protocol version")
        validate_binary_request(request, binary)
        output = b""
        if request["op"] == "environment":
            value = environment_report(request["environment"])
        elif request["op"] == "release":
            del handles[request["handle"]]
            value = None
        elif request["op"] in ("call", "construct", "method", "getattr", "setattr"):
            kind = request["result"]
            if kind not in ("json", "number", "handle", *ARRAY_TYPES):
                raise ValueError("Unknown result type")
            if kind == "handle" and len(handles) >= MAX_HANDLES:
                raise ValueError("Python object limit reached")
            value = invoke(request, handles, providers, binary)
            if "resultShape" in request:
                shape = request["resultShape"]
                if kind != "json" or not isinstance(shape, str) or len(shape.encode("utf-8")) > 16_384:
                    raise ValueError("Invalid result shape")
                if shape.startswith("{"):
                    shape = json.loads(shape)
                    record_shape(shape)
                    value = record_result(value, shape)
                else:
                    containers = shape.split("/")
                    if not 1 <= len(containers) <= 6 or any(s not in ("list", "map", "nullable") for s in containers):
                        raise ValueError("Invalid result shape")
                    validate_result_shape(value, containers)
            if kind in ARRAY_TYPES:
                value, output = array_result(value, ARRAY_TYPES[kind], 2 if kind.endswith("_matrix") else 1)
            elif kind == "handle":
                created = state["next_handle"]
                handles[created] = value
                state["next_handle"] += 1
                value = created
            elif kind == "number":
                if isinstance(value, bool) or not isinstance(value, numbers.Real):
                    raise TypeError("Expected a real number")
                value = float(value)
                if not math.isfinite(value):
                    raise ValueError("Expected a finite number")
        else:
            raise ValueError("Unknown operation")
        payload = encode({"value": value, **({"binary": len(output)} if output or request.get("result") in ARRAY_TYPES else {})})
    except Exception as error:
        if created is not None:
            del handles[created]
        payload = encode({"error": type(error).__name__, "message": str(error)[:2048]})
        output = b""
    return payload, output


def dispatch(frame, state, providers):
    return dispatch_binary(frame, state, providers)[0]


def serve():
    providers = {"_bhash_excel": EXCEL_BINDINGS, "_bhash_plot": PLOT_BINDINGS}
    # Keep library output and accidental reads away from the protocol pipes.
    with os.fdopen(os.dup(0), "rb") as requests, os.fdopen(os.dup(1), "wb") as responses:
        os.set_inheritable(requests.fileno(), False)
        os.set_inheritable(responses.fileno(), False)
        with open(os.devnull, "r+b") as discard:
            for fd in (0, 1, 2):
                os.dup2(discard.fileno(), fd)
        state = {"handles": {}, "next_handle": 1}
        while frame := requests.readline(MAX_FRAME + 1):
            if len(frame) > MAX_FRAME or not frame.endswith(b"\n"):
                return
            try:
                count = binary_count(json.loads(frame).get("binary", 0))
            except (ValueError, TypeError, AttributeError):
                return
            binary = bytearray()
            while len(binary) < count:
                chunk = requests.read(count - len(binary))
                if not chunk:
                    return
                binary.extend(chunk)
            payload, output = dispatch_binary(frame, state, providers, binary)
            # A response must not retain an extra reference between requests.
            value = None
            responses.write(payload)
            responses.write(output)
            responses.flush()
            binary = output = None


def encode(body):
    payload = json.dumps({"version": VERSION, **body}, allow_nan=False).encode("ascii") + b"\n"
    if len(payload) > MAX_FRAME:
        raise ValueError("Python response exceeds the frame limit")
    return payload


if __name__ == "__main__":
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        sys.exit("CPython 3.10 or newer is required")
    serve()
