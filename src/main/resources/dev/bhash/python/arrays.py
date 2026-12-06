# SPDX-License-Identifier: Apache-2.0
"""Bounded, copying 1D ndarray protocol. NumPy is imported only for array calls."""

MAX_BINARY = 8 * 1024 * 1024
ARRAY_TYPES = {"int64_array": "int64", "float64_array": "float64"}


def binary_count(value):
    if type(value) is not int or not 0 <= value <= MAX_BINARY:
        raise ValueError("Invalid Python binary byte count")
    return value


def array_descriptor(value, payload_size):
    if not isinstance(value, dict) or set(value) != {"dtype", "length", "offset"}:
        raise ValueError("Invalid Python array descriptor")
    dtype, length, offset = value["dtype"], value["length"], value["offset"]
    if dtype not in ("int64", "float64") or type(length) is not int or not 0 <= length <= MAX_BINARY // 8:
        raise ValueError("Invalid Python array dtype or length")
    if type(offset) is not int or offset < 0 or offset % 8 or offset + length * 8 > payload_size:
        raise ValueError("Invalid Python array payload range")
    return dtype, length, offset


def validate_binary_request(request, payload):
    if binary_count(request.get("binary", 0)) != len(payload):
        raise ValueError("Python binary payload length mismatch")
    ranges = []
    for item in [*request.get("args", []), *request.get("kwargs", {}).values()]:
        if "array" in item:
            if set(item) != {"array"}:
                raise ValueError("Invalid Python array argument")
            _, length, offset = array_descriptor(item["array"], len(payload))
            ranges.append((offset, offset + length * 8))
    end = 0
    for start, stop in sorted(ranges):
        if start != end:
            raise ValueError("Python array payloads must be contiguous and disjoint")
        end = stop
    if end != len(payload):
        raise ValueError("Unreferenced Python binary payload")


def array_argument(descriptor, payload):
    import numpy as np
    dtype, length, offset = array_descriptor(descriptor, len(payload))
    result = np.frombuffer(payload, dtype="<i8" if dtype == "int64" else "<f8", count=length, offset=offset).copy()
    if dtype == "float64" and not np.isfinite(result).all():
        raise ValueError("Expected finite float64 array elements")
    return result


def array_result(value, dtype):
    import numpy as np
    # Reject masked/object/subclass semantics rather than silently discarding them.
    if type(value) is not np.ndarray or value.ndim != 1:
        raise TypeError("Expected a one-dimensional NumPy ndarray")
    if value.dtype.kind != ("i" if dtype == "int64" else "f") or value.dtype.itemsize != 8:
        raise TypeError("Python array dtype does not match the binding")
    if value.size > MAX_BINARY // 8:
        raise ValueError("Python array exceeds the binary limit")
    normalized = np.array(value, dtype="<i8" if dtype == "int64" else "<f8", order="C", copy=True, subok=False)
    if dtype == "float64" and not np.isfinite(normalized).all():
        raise ValueError("Expected finite float64 array elements")
    return {"dtype": dtype, "length": int(normalized.size)}, normalized.tobytes(order="C")
