# SPDX-License-Identifier: Apache-2.0
"""Inspect installed metadata without importing application packages."""

def environment_report(requirements):
    import importlib.metadata
    import sys
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        raise RuntimeError("CPython 3.10 or newer is required")
    expected = requirements.get("version", "")
    actual = "%d.%d" % sys.version_info[:2]
    if expected and expected != actual:
        raise RuntimeError("Python interpreter mismatch: expected %s, found %s" % (expected, actual))
    installed = {}
    for name, expected in requirements.get("packages", {}).items():
        try:
            actual = importlib.metadata.version(name)
        except importlib.metadata.PackageNotFoundError:
            raise RuntimeError("Missing Python package %s==%s; run bhash python setup" % (name, expected)) from None
        if actual != expected:
            raise RuntimeError("Python package mismatch: %s expected %s, found %s; run bhash python setup" % (name, expected, actual))
        installed[name] = actual
    return {"implementation": sys.implementation.name, "version": sys.version.split()[0], "executable": sys.executable, "packages": installed}
