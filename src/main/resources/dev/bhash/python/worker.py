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


def serve():
    providers = {"_bhash_excel": EXCEL_BINDINGS, "_bhash_plot": PLOT_BINDINGS}
    # Keep library output and accidental reads away from the protocol pipes.
    with os.fdopen(os.dup(0), "rb") as requests, os.fdopen(os.dup(1), "wb") as responses:
        os.set_inheritable(requests.fileno(), False)
        os.set_inheritable(responses.fileno(), False)
        with open(os.devnull, "r+b") as discard:
            for fd in (0, 1, 2):
                os.dup2(discard.fileno(), fd)
        handles = {}
        next_handle = 1
        while frame := requests.readline(MAX_FRAME + 1):
            if len(frame) > MAX_FRAME or not frame.endswith(b"\n"):
                return
            created = None
            try:
                request = json.loads(frame)
                if request["version"] != VERSION:
                    raise ValueError("Unsupported protocol version")
                if request["op"] == "release":
                    del handles[request["handle"]]
                    value = None
                elif request["op"] == "call":
                    module = request["module"].split(".")
                    name = request["function"]
                    if not all(IDENTIFIER.fullmatch(part) for part in [*module, name]):
                        raise ValueError("Expected a dotted module and a function identifier")
                    kind = request["result"]
                    if kind not in ("json", "number", "handle"):
                        raise ValueError("Unknown result type")
                    if kind == "handle" and len(handles) >= MAX_HANDLES:
                        raise ValueError("Python object limit reached")
                    module_name = ".".join(module)
                    function = (providers[module_name][name] if module_name in providers
                                else getattr(importlib.import_module(module_name), name))
                    value = function(*(
                        handles[arg["handle"]] if "handle" in arg else arg["value"]
                        for arg in request["args"]
                    ))
                    if kind == "handle":
                        created = next_handle
                        handles[created] = value
                        next_handle += 1
                        value = created
                    elif kind == "number":
                        if isinstance(value, bool) or not isinstance(value, numbers.Real):
                            raise TypeError("Expected a real number")
                        value = float(value)
                        if not math.isfinite(value):
                            raise ValueError("Expected a finite number")
                else:
                    raise ValueError("Unknown operation")
                payload = encode({"value": value})
            except Exception as error:
                if created is not None:
                    del handles[created]
                payload = encode({"error": type(error).__name__, "message": str(error)[:2048]})
            # A response must not retain an extra reference between requests.
            value = None
            responses.write(payload)
            responses.flush()


def encode(body):
    payload = json.dumps({"version": VERSION, **body}, allow_nan=False).encode("ascii") + b"\n"
    if len(payload) > MAX_FRAME:
        raise ValueError("Python response exceeds the frame limit")
    return payload


if __name__ == "__main__":
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        sys.exit("CPython 3.10 or newer is required")
    serve()
