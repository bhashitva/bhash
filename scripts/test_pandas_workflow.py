# SPDX-License-Identifier: Apache-2.0
"""Validate typed Bhash read/filter/group/plot calls and pandas filter semantics."""

import argparse
import os
from pathlib import Path
import sys
from tempfile import TemporaryDirectory

from test_excel_interop import EXAMPLES, ROOT, make_input, run


def verify_filter():
    from pandas import DataFrame, to_datetime, to_timedelta
    from pandas.testing import assert_frame_equal

    helpers = {}
    source = ROOT / "src/main/resources/dev/bhash/python/excel.py"
    exec(compile(source.read_bytes(), str(source), "exec"), helpers)
    select = helpers["_filter_minimum"]
    frame = DataFrame({"region": ["उत्तर", "दक्षिण", "पूर्व", "उत्तर"],
                       "amount": [None, "7", 6.5, 12], "extra": [1, 2, 3, 4]})
    original = frame.copy(deep=True)
    selected = select(frame, "amount", 7.0)
    assert_frame_equal(selected, frame.iloc[[1, 3]])
    selected.iloc[0, 2] = 99
    assert_frame_equal(frame, original)
    assert select(frame, "amount", 13.0).empty
    assert_frame_equal(select(frame.iloc[:0], "amount", 7.0), frame.iloc[:0])
    for invalid in (float("inf"), float("-inf"), float("nan"), "7", True):
        try:
            select(frame, "amount", invalid)
        except ValueError:
            pass
        else:
            raise AssertionError(f"Accepted invalid minimum {invalid!r}")
    for invalid in ("invalid", float("inf"), float("-inf")):
        try:
            select(DataFrame({"amount": [invalid]}), "amount", 7.0)
        except ValueError:
            pass
        else:
            raise AssertionError(f"Accepted invalid amount {invalid!r}")
    for value, column, error in ((frame, "missing", KeyError), ([], "amount", TypeError)):
        try:
            select(value, column, 7.0)
        except error:
            pass
        else:
            raise AssertionError("Expected an invalid table/column to fail")
    for values in (to_datetime(["2024-01-01", None]),
                   to_datetime(["2024-01-01", None], utc=True),
                   to_timedelta(["1 day", None])):
        for minimum in (7.0, -1e19):
            try:
                select(DataFrame({"amount": values}), "amount", minimum)
            except ValueError as error:
                assert "Expected a numeric column" in str(error)
            else:
                raise AssertionError("Temporal values or NaT were treated as numbers")


def verify_summary(path):
    from openpyxl import load_workbook

    workbook = load_workbook(path, read_only=True, data_only=False)
    try:
        assert workbook.sheetnames == ["सारांश"]
        rows = list(workbook["सारांश"].values)
        assert rows == [("क्षेत्र", "राशि"), ("उत्तर", 20.5), ("=2+2", 7)], rows
        assert workbook["सारांश"]["A3"].data_type == "s"
    finally:
        workbook.close()


def main():
    from datetime import datetime
    from openpyxl import Workbook
    from PIL import Image

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--font", required=True, type=Path)
    parser.add_argument("--jar", type=Path, default=ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar")
    parser.add_argument("--java", default="java")
    args = parser.parse_args()
    verify_filter()
    with TemporaryDirectory(prefix="bhash-pandas-") as directory:
        temp = Path(directory)
        source, summary, chart = (temp / name for name in ("sales.xlsx", "summary.xlsx", "sales.png"))
        make_input(source)
        original = source.read_bytes()
        jar = temp / "workflow.jar"
        run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(args.jar), "compile",
            str(EXAMPLES / "pandas-workflow.bhash"), "--target", "jvm", "-o", str(jar))
        env = {**os.environ, "BHASH_PYTHON": sys.executable, "MPLCONFIGDIR": str(temp / "matplotlib")}
        run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(jar), str(source), str(summary),
            str(chart), str(args.font.resolve()), env=env)
        verify_summary(summary)
        assert source.read_bytes() == original
        dates = temp / "dates.xlsx"
        workbook = Workbook()
        try:
            worksheet = workbook.active
            worksheet.title = "बिक्री"
            for row in [("क्षेत्र", "राशि"), ("उत्तर", datetime(2024, 1, 1)),
                        ("उत्तर", None), ("दक्षिण", datetime(2024, 1, 2))]:
                worksheet.append(row)
            workbook.save(dates)
        finally:
            workbook.close()
        try:
            run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(jar), str(dates),
                str(temp / "invalid.xlsx"), str(temp / "invalid.png"),
                str(args.font.resolve()), env=env)
        except RuntimeError as error:
            assert "Expected a numeric column" in str(error), str(error)
        else:
            raise AssertionError("The packaged worker accepted a date column")
        assert not (temp / "invalid.xlsx").exists()
        assert not (temp / "invalid.png").exists()
        with Image.open(chart) as image:
            assert image.format == "PNG" and image.size == (1152, 648)
            colors = {color: count for count, color in image.convert("RGB").getcolors(1152 * 648)}
            assert colors.get((54, 92, 141), 0) > 1000, "Missing chart bars"
        # The filtered data must also drive the chart, rather than the original table.
        helpers = {}
        resources = ROOT / "src/main/resources/dev/bhash/python"
        for name in ("files.py", "excel.py", "plot.py"):
            exec(compile((resources / name).read_bytes(), name, "exec"), helpers)
        data = helpers["_group_sum"](
            helpers["_filter_minimum"](helpers["_read_sheet"](str(source), "बिक्री"), "राशि", 7.0),
            "क्षेत्र", "राशि")
        with helpers["_bar_figure"](data, "क्षेत्रवार बिक्री", str(args.font.resolve())) as figure:
            axis = figure.axes[0]
            assert [tick.get_text() for tick in axis.get_xticklabels()] == ["उत्तर", "=2+2"]
            assert [bar.get_height() for bar in axis.patches] == [20.5, 7.0]
        assert not list(temp.glob(".bhash-*")), "Temporary output leaked"
    print("PASS typed pandas read/filter/group/plot, boundary values, blank rows and source preservation")


if __name__ == "__main__":
    main()
