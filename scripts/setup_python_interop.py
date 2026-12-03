# SPDX-License-Identifier: Apache-2.0
"""Create an opt-in, project-local CPython environment for Bhash statistics."""

import argparse
import os
from pathlib import Path
import subprocess
import sys
import venv


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="new environment directory")
    parser.add_argument("--numpy", action="store_true", help="install the Phase 1 NumPy version")
    args = parser.parse_args()
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        parser.error("CPython 3.10 or newer is required")
    directory = args.directory.absolute()
    try:
        directory.mkdir(parents=True)
    except FileExistsError:
        parser.error("choose a new directory, or reuse the interpreter from your existing environment")
    venv.EnvBuilder(with_pip=args.numpy).create(directory)
    executable = directory / ("Scripts/python.exe" if os.name == "nt" else "bin/python")
    if args.numpy:
        subprocess.run(
            [str(executable), "-I", "-m", "pip", "--isolated", "install",
             "--only-binary=:all:", "--no-deps", "numpy==2.2.6"],
            check=True,
        )
    print(executable)


if __name__ == "__main__":
    main()
