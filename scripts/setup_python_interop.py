# SPDX-License-Identifier: Apache-2.0
"""Create an opt-in, project-local CPython environment for Bhash data workflows."""

import argparse
import os
from pathlib import Path
import subprocess
import sys
import venv


NUMPY = ("numpy==2.2.6",)
EXCEL = (
    "pandas==2.3.3", "openpyxl==3.1.5", "et-xmlfile==2.0.0", "defusedxml==0.7.1",
    "python-dateutil==2.9.0.post0", "six==1.17.0", "pytz==2025.2", "tzdata==2025.2",
)
PLOT = (
    "matplotlib==3.11.2", "contourpy==1.3.3", "cycler==0.12.1", "fonttools==4.61.1",
    "kiwisolver==1.4.9", "packaging==25.0", "pillow==12.2.0", "pyparsing==3.3.2",
)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="new environment directory")
    parser.add_argument("--numpy", action="store_true", help="install the Phase 1 NumPy version")
    parser.add_argument("--excel", action="store_true", help="install pandas, openpyxl and their dependencies")
    parser.add_argument("--plot", action="store_true", help="install Matplotlib and Excel workflow dependencies")
    args = parser.parse_args()
    if sys.implementation.name != "cpython" or sys.version_info < (3, 10):
        parser.error("CPython 3.10 or newer is required")
    if args.plot and sys.version_info < (3, 11):
        parser.error("The Matplotlib environment requires CPython 3.11 or newer")
    directory = args.directory.absolute()
    try:
        directory.mkdir(parents=True)
    except FileExistsError:
        parser.error("choose a new directory, or reuse the interpreter from your existing environment")
    packages = NUMPY if args.numpy or args.excel or args.plot else ()
    if args.excel or args.plot:
        packages += EXCEL
    if args.plot:
        packages += PLOT
    venv.EnvBuilder(with_pip=bool(packages)).create(directory)
    executable = directory / ("Scripts/python.exe" if os.name == "nt" else "bin/python")
    if packages:
        subprocess.run(
            [str(executable), "-I", "-m", "pip", "--isolated", "install",
             "--only-binary=:all:", "--no-deps", *packages],
            check=True,
        )
    print(executable)


if __name__ == "__main__":
    main()
