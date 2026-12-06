# SPDX-License-Identifier: Apache-2.0
"""Bounded, copying 1D/2D ndarray protocol. NumPy is imported only for array calls."""

MAX_BINARY = 8 * 1024 * 1024
ARRAY_TYPES = {"int64_array": "int64", "float64_array": "float64", "int64_matrix": "int64", "float64_matrix": "float64"}


def binary_count(value):
    if type(value) is not int or not 0 <= value <= MAX_BINARY:
        raise ValueError("Invalid Python binary byte count")
    return value


def matrix_shape(shape):
    if type(shape) is not list or len(shape) != 2 or any(type(n) is not int or not 0 <= n <= MAX_BINARY // 8 for n in shape):
        raise ValueError("Invalid Python matrix shape")
    rows, columns = shape
    if rows * columns > MAX_BINARY // 8 or rows == 0 and columns != 0:
        raise ValueError("Python matrix shape exceeds the limit or cannot be represented")
    return rows * columns


def array_descriptor(value, payload_size):
    if not isinstance(value, dict) or set(value) not in ({"dtype", "length", "offset"}, {"dtype", "shape", "offset"}):
        raise ValueError("Invalid Python array descriptor")
    dtype, length, offset = value["dtype"], matrix_shape(value["shape"]) if "shape" in value else value["length"], value["offset"]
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
    if "shape" in descriptor:
        result.shape = descriptor["shape"]
    return result


def array_result(value, dtype, rank=1):
    import numpy as np
    # Reject masked/object/subclass semantics rather than silently discarding them.
    if type(value) is not np.ndarray or value.ndim != rank:
        raise TypeError("Expected a NumPy ndarray of the declared rank")
    if value.dtype.kind != ("i" if dtype == "int64" else "f") or value.dtype.itemsize != 8:
        raise TypeError("Python array dtype does not match the binding")
    if rank == 2:
        matrix_shape(list(value.shape))
    if value.size > MAX_BINARY // 8:
        raise ValueError("Python array exceeds the binary limit")
    normalized = np.array(value, dtype="<i8" if dtype == "int64" else "<f8", order="C", copy=True, subok=False)
    if dtype == "float64" and not np.isfinite(normalized).all():
        raise ValueError("Expected finite float64 array elements")
    return {"dtype": dtype, **({"shape": list(normalized.shape)} if rank == 2 else {"length": int(normalized.size)})}, normalized.tobytes(order="C")
