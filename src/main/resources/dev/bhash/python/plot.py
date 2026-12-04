# SPDX-License-Identifier: Apache-2.0
"""Optional headless Matplotlib export for grouped worksheet data."""

from base64 import b64encode
from contextlib import contextmanager
from io import BytesIO
from pathlib import Path


@contextmanager
def _bar_figure(value, title, font_path):
    from matplotlib import rc_context
    from matplotlib.backends.backend_agg import FigureCanvasAgg
    from matplotlib.figure import Figure
    from matplotlib.font_manager import FontProperties
    from matplotlib.ft2font import FT2Font
    from numpy import isfinite
    from pandas import to_numeric

    frame = _dataframe(value)
    if len(frame.columns) != 2:
        raise ValueError("Expected a summary with a group column and a numeric column")
    rows = frame.dropna()
    amounts = to_numeric(rows.iloc[:, 1], errors="raise").astype(float)
    if not isfinite(amounts).all():
        raise ValueError("Chart amounts must be finite")
    labels = [str(item) for item in rows.iloc[:, 0]]
    group, amount = map(str, frame.columns)

    font = FontProperties(fname=font_path)
    charmap = FT2Font(font_path).get_charmap()
    for label in [title, group, amount, *labels]:
        if any(ord(char) not in charmap for char in label if char not in "\n\u200c\u200d"):
            raise ValueError("The chart font does not cover all label characters")
    text = dict(fontproperties=font, language="hi")

    with rc_context({"text.usetex": False, "text.parse_math": False, "savefig.bbox": None}):
        figure = Figure(figsize=(8, 4.5), dpi=144, layout="constrained")
        try:
            FigureCanvasAgg(figure)
            axes = figure.subplots()
            positions = range(len(labels))
            axes.bar(positions, amounts, color="#365c8d")
            axes.set_xticks(positions, labels, **text)
            axes.set_title(title, **text)
            axes.set_xlabel(group, **text)
            axes.set_ylabel(amount, **text)
            yield figure
        finally:
            figure.clear()


def _bar_png(value, path, title, font_path):
    destination = Path(path)
    if destination.suffix.lower() != ".png":
        raise ValueError("Expected a local .png output path")
    with _bar_figure(value, title, font_path) as figure:
        _publish_file(destination, ".bhash-chart-", lambda file: figure.savefig(file, format="png"))


def _bar_inline(value, title, font_path):
    with _bar_figure(value, title, font_path) as figure, BytesIO() as output:
        figure.savefig(output, format="png")
        # Leave room for base64 and protocol fields in each 1 MiB frame.
        if output.tell() > 750 * 1024:
            raise ValueError("Inline PNG exceeds the notebook limit")
        return b64encode(output.getbuffer()).decode("ascii")


PLOT_BINDINGS = {"bar_png": _bar_png, "bar_inline": _bar_inline}
