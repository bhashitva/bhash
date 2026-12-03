# SPDX-License-Identifier: Apache-2.0
"""Verify the local JVM Excel chart, Hindi shaping and Matplotlib figure cleanup."""

import argparse
import os
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
from unittest.mock import patch

from test_excel_interop import EXAMPLES, ROOT, make_input, run


def verify_cleanup(source, directory, font):
    from matplotlib import rc_context, rcParams
    from matplotlib.figure import Figure
    from matplotlib.ft2font import FT2Font
    from matplotlib.backends.backend_agg import FigureCanvasAgg
    from PIL import Image

    face = FT2Font(font)
    face.set_size(14, 144)
    conjunct = "क्षि"
    assert len(face.set_text(conjunct, language="hi")) < len(conjunct), "Devanagari was not shaped"

    resources = ROOT / "src/main/resources/dev/bhash/python"
    helpers = {}
    for name in ("files.py", "excel.py", "plot.py"):
        exec(compile((resources / name).read_bytes(), name, "exec"), helpers)
    frame = helpers["_group_sum"](helpers["_read_sheet"](str(source), "बिक्री"), "क्षेत्र", "राशि")
    cleared = []
    original = Figure.clear

    def clear(figure, *args, **kwargs):
        if getattr(figure, "_axstack", None) is not None and figure.axes:
            axis = figure.axes[0]
            cleared.append((axis.get_title(), axis.get_xlabel(), axis.get_ylabel(),
                            [tick.get_text() for tick in axis.get_xticklabels()],
                            [bar.get_height() for bar in axis.patches]))
            assert isinstance(figure.canvas, FigureCanvasAgg)
        original(figure, *args, **kwargs)
        assert not figure.axes

    destination = directory / "cleanup.png"
    with rc_context({"text.usetex": True, "savefig.bbox": "tight"}), patch.object(Figure, "clear", clear):
        helpers["_bar_png"](frame, str(destination), "क्षेत्रवार बिक्री", str(font))
        assert rcParams["text.usetex"] and rcParams["savefig.bbox"] == "tight"
        with Image.open(destination) as image:
            assert image.size == (1152, 648)
        original_png = destination.read_bytes()
        try:
            helpers["_bar_png"](frame, str(destination), "क्षेत्रवार बिक्री", str(font))
        except FileExistsError:
            pass
        else:
            raise AssertionError("Expected an existing PNG to be protected")
        assert destination.read_bytes() == original_png
        with patch.object(Figure, "savefig", side_effect=OSError("write interrupted")):
            try:
                helpers["_bar_png"](frame, str(directory / "failed.png"), "क्षेत्रवार बिक्री", str(font))
            except OSError as error:
                assert str(error) == "write interrupted"
            else:
                raise AssertionError("Expected the rendering error")
    assert cleared == [
        ("क्षेत्रवार बिक्री", "क्षेत्र", "राशि", ["उत्तर", "दक्षिण", "NA", "=2+2"], [20.5, 5, 3, 7])
    ] * 3, cleared
    assert not (directory / "failed.png").exists()
    assert not list(directory.glob(".bhash-chart-*")), "Staged PNG leaked"


def main():
    from PIL import Image

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--font", required=True, type=Path)
    parser.add_argument("--jar", type=Path, default=ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar")
    parser.add_argument("--java", default="java")
    args = parser.parse_args()
    with TemporaryDirectory(prefix="bhash-chart-") as directory:
        temp = Path(directory)
        source = temp / "sales.xlsx"
        png = temp / "sales.png"
        jar = temp / "sales-chart.jar"
        font = args.font.resolve()
        os.environ["MPLCONFIGDIR"] = str(temp / "matplotlib")
        make_input(source)
        run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(args.jar), "compile",
            str(EXAMPLES / "excel-chart.bhash"), "--target", "jvm", "-o", str(jar))
        run(args.java, "-Dfile.encoding=UTF-8", "-jar", str(jar),
            str(source), str(png), str(font), env={**os.environ, "BHASH_PYTHON": sys.executable})
        with Image.open(png) as image:
            assert image.format == "PNG" and image.size == (1152, 648)
            chart = image.convert("RGB")
            colors = {color: count for count, color in chart.getcolors(chart.width * chart.height)}
            assert colors.get((54, 92, 141), 0) > 1000, "Missing blue bars"
        verify_cleanup(source, temp, font)
        print("PASS Excel chart, Devanagari shaping, figure cleanup and no overwrite")


if __name__ == "__main__":
    main()
