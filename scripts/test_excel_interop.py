# SPDX-License-Identifier: Apache-2.0
"""Test the optional pandas/openpyxl workflow through packaged JVM or CLR programs."""

import argparse
import os
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
EXAMPLES = ROOT / "src/test/resources/python"


def run(*command, env=None):
    result = subprocess.run(command, env=env, check=False, capture_output=True,
                            encoding="utf-8", timeout=120)
    if result.returncode:
        raise RuntimeError(f"{command}\n{result.stdout}\n{result.stderr}")
    return result.stdout


def compile_program(args, source, output):
    destination = output.with_suffix(".jar") if args.target == "jvm" else output
    if args.target == "native" and os.name == "nt":
        destination = output.with_suffix(".exe")
    environment = {**os.environ, "BHASH_DOTNET": args.dotnet} if args.target == "clr" else None
    run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(args.jar), "compile",
        str(source), "--target", args.target, "-o", str(destination), env=environment)
    if args.target == "native":
        return [str(destination)]
    return ([args.java, "-Dfile.encoding=UTF-8", "-jar", str(destination)] if args.target == "jvm"
            else [args.dotnet, str(destination / "BhashProgram.dll")])


def target_arguments(parser):
    parser.add_argument("--target", choices=("jvm", "clr", "native"), default="jvm")
    parser.add_argument("--dotnet", default=os.environ.get("BHASH_DOTNET", "dotnet"))


def make_input(path):
    from openpyxl import Workbook

    workbook = Workbook()
    sheet = workbook.active
    sheet.title = "बिक्री"
    for row in [
        ("क्षेत्र", "राशि"), ("उत्तर", 12), ("दक्षिण", 5), ("उत्तर", None),
        ("उत्तर", 8.5), ("पूर्व", None), (None, 90), ("NA", 3), ("=2+2", 7),
    ]:
        sheet.append(row)
    sheet["A9"].data_type = "s"
    workbook.save(path)
    workbook.close()


def main():
    from openpyxl import load_workbook

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, default=ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar")
    parser.add_argument("--java", default="java")
    target_arguments(parser)
    args = parser.parse_args()

    with TemporaryDirectory(prefix="bhash-excel-") as directory:
        temp = Path(directory)
        source = temp / "input.xlsx"
        destination = temp / "summary.xlsx"
        make_input(source)
        original = source.read_bytes()
        env = {**os.environ, "BHASH_PYTHON": sys.executable}

        jars = {}
        for fixture in ("excel-summary", "excel-failures"):
            jars[fixture] = compile_program(args, EXAMPLES / f"{fixture}.bhash", temp / fixture)

        run(*jars["excel-summary"],
            str(source), str(destination), env=env)
        result = load_workbook(destination, read_only=True, data_only=False)
        try:
            assert result.sheetnames == ["सारांश"], result.sheetnames
            rows = list(result["सारांश"].values)
            assert rows == [
                ("क्षेत्र", "राशि"), ("उत्तर", 20.5), ("दक्षिण", 5),
                ("पूर्व", None), ("NA", 3), ("=2+2", 7),
            ], rows
            assert result["सारांश"]["A6"].data_type == "s"
        finally:
            result.close()

        output = run(*jars["excel-failures"],
                     str(source), str(source), env=env)
        assert output == "read failed\ninput released\nwrite failed\noutput released\n", output
        assert source.read_bytes() == original, "An existing workbook was modified"
        assert not list(temp.glob(".bhash-excel-*")), "Temporary workbook leaked"
        print("PASS Excel round trip, literal text, blank cells, no overwrite and handle cleanup")


if __name__ == "__main__":
    main()
