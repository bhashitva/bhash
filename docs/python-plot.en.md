# Export a Matplotlib bar chart on JVM, CLR or native

[हिन्दी](python-plot.md) · [Excel worksheet summary](python-excel.en.md)

With CPython 3.11 or newer, run
`python scripts/setup_python_interop.py target/bhash-plot --plot` and set
`BHASH_PYTHON` to the absolute executable path it prints. This optional
environment includes the Excel workflow and Matplotlib 3.11.2.

PNG export also runs on desktop CLR. Compile with `--target clr` and execute the
published `BhashProgram.dll` with `dotnet`. See [CLR deployment](python-wrappers.en.md#clr-execution).
For a [native executable](python-interop.en.md#native-execution), use `--target native`.
Inline notebook display remains a feature of the JVM Jupyter kernel.

`चित्रण.स्तंभपीएनजी(summary, path, title, fontPath)` takes the handle of a
two-column worksheet summary. It uses the first column for the categories and
the second for bar heights. Rows with blank categories or totals are omitted.
It writes a new PNG with Matplotlib's headless Agg renderer. The output
directory must exist. On Linux and macOS it must support hard links.
An existing file is preserved.

Pass the path to a font with the characters in the title, headings, and
category names, such as [Noto Sans Devanagari](https://github.com/google/fonts/tree/main/ofl/notosansdevanagari).
Matplotlib 3.11 shapes conjuncts and vowel marks from the original Unicode text.
The font and workbook should come from trusted sources.

The [runnable example](../src/test/resources/python/excel-chart.bhash) reads
`बिक्री`, totals `राशि` by `क्षेत्र`, and exports the result. It releases
both DataFrame handles in `अंततः`. The renderer clears its figure on success
or failure.

For a direct export call, supply the summary, destination, title, and font path:

```bhash
चित्रण.स्तंभपीएनजी(सारांश, "sales.png", "क्षेत्रवार बिक्री", अक्षरपथ);
```

You can change the destination name and title:

```bhash
चित्रण.स्तंभपीएनजी(सारांश, "regional-totals.png", "क्षेत्र का कुल योग", अक्षरपथ);
```

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/excel-chart.bhash --target jvm -o target/excel-chart.jar
java -jar target/excel-chart.jar input.xlsx sales.png /path/to/NotoSansDevanagari.ttf
```

The Python equivalents are `Figure`, `FigureCanvasAgg`, `Axes.bar` and
`Figure.savefig`. Use ASCII filename arguments if your Windows Java launcher
cannot represent other characters. Hindi worksheet and chart text remains Unicode.
<a id="inline-charts-in-jupyter"></a>

## Inline charts in Jupyter

Start Jupyter with `BHASH_PYTHON` pointing to the optional `--plot` environment
and select the **Bhash (भाष)** kernel. Put the following three blocks in separate
cells. Replace the workbook and font paths with your local paths.

```bhash
आयात मानक.एक्सेल;
आयात मानक.चित्रण;
आयात मानक.पाइथनवस्तु;

स्थिर तालिका = एक्सेल.पत्रकपढ़ो("sales.xlsx", "बिक्री");
स्थिर चुनी = एक्सेल.न्यूनतमचुनो(तालिका, "राशि", ७.०);
स्थिर सारांश = एक्सेल.समूहयोग(चुनी, "क्षेत्र", "राशि");
```

```bhash
चित्रण.स्तंभदिखाओ(सारांश, "क्षेत्रवार बिक्री", "NotoSansDevanagari.ttf");
```

```bhash
पाइथनवस्तु.बंदकरो(सारांश);
पाइथनवस्तु.बंदकरो(चुनी);
पाइथनवस्तु.बंदकरो(तालिका);
```

The chart appears under the cell as a PNG. If the notebook is saved with its
outputs, the image is stored in the notebook. Python handles belong to the
live kernel session. After releasing them or restarting the kernel, rerun the
first cell to rebuild the summary. Images over 750 KiB are rejected. For a
file export, use `चित्रण.स्तंभपीएनजी`.

The filter keeps sales of at least `७.०` before grouping. See the
[complete workflow](python-excel.en.md#filter-group-and-plot) for filter rules and
an executable program with `अंततः` cleanup. In a notebook, run the cleanup cell
only when every handle it names exists. After an earlier error, restart the kernel
to release the session's handles.
