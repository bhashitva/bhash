# Summarize an Excel worksheet on JVM, CLR or native

[हिन्दी](python-excel.md) · [CPython and handles](python-bindings.en.md)

Use `python scripts/setup_python_interop.py target/bhash-excel --excel` to
install the pinned pandas and openpyxl wheels in a project-local environment.
Set `BHASH_PYTHON` to the absolute interpreter path printed by the script.
Workbooks and Python packages should come from trusted sources. The worker
runs with the local account's permissions.

The same calls run on desktop CLR with the .NET 10 SDK/runtime. Compile with
`--target clr -o target/excel-summary-clr` and run
`dotnet target/excel-summary-clr/BhashProgram.dll` with the same application
arguments. See [CLR setup and deployment](python-wrappers.en.md#clr-execution).
For a [native executable](python-interop.en.md#native-execution), use `--target native`.

| Bhash API | Python equivalent |
| --- | --- |
| `एक्सेल.पत्रकपढ़ो(path, sheet)` | `pandas.read_excel(..., sheet_name=sheet, engine="openpyxl")` |
| `एक्सेल.न्यूनतमचुनो(frame, column, minimum)` | Convert a column to finite numbers and copy rows whose values are at least the minimum |
| `एक्सेल.समूहयोग(frame, group, amount)` | Select the two columns and run `DataFrame.groupby(...).sum(min_count=1)` on numeric amounts |
| `एक्सेल.पुस्तिकालिखो(frame, path, sheet)` | Create a new `openpyxl.Workbook`, populate cells and save it |

The first row supplies column names. The group column and amount column must
be different. Group order follows first appearance. Blank group keys are
omitted, blank amounts are skipped, and groups containing only blank amounts
have a blank total. Invalid amounts and non-finite totals raise a Bhash
exception. Text such as `NA` or `=2+2` remains text in the output workbook.

Reads use local `.xlsx` files. Writing creates a new workbook with one sheet
and fails if the destination already exists. The output directory must exist.
On Linux and macOS it must support hard links to publish the complete workbook.

Reading, filtering and grouping return `पाइथनवस्तु` handles. Use
`पाइथनवस्तु.बंदकरो` in `अंततः` to release each handle on success or failure.
The [example program](../src/test/resources/python/excel-summary.bhash) expects
an input sheet named `बिक्री` with headers `क्षेत्र` and `राशि` and creates a
sheet named `सारांश`.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/excel-summary.bhash --target jvm -o target/excel-summary.jar
java -jar target/excel-summary.jar input.xlsx summary.xlsx
```

Use ASCII filenames in these command-line arguments on Windows if the Java
launcher cannot represent your filenames. The worksheet and cell text can
still contain Hindi and other Unicode.

From the spreadsheet environment, run `python scripts/test_excel_interop.py`
to generate a Hindi workbook fixture and check the complete round trip.

To plot the totals instead, see [Matplotlib chart export](python-plot.en.md).

<a id="filter-group-and-plot"></a>

## Filter, group and plot

The [complete typed Bhash program](../src/test/resources/python/pandas-workflow.bhash)
reads the `बिक्री` sheet, keeps rows where `राशि` is at least `७.०`, groups by
`क्षेत्र`, and writes a summary workbook and a PNG. All operations use typed Bhash
calls; pandas tables stay in the Python worker behind `पाइथनवस्तु` handles.
The new filter signature is
`एक्सेल.न्यूनतमचुनो(तालिका: पाइथनवस्तु, संख्यास्तंभ: पाठ, न्यूनतम: दशमलव) -> पाइथनवस्तु`.

The filter includes values equal to the minimum and excludes blank numeric cells.
Numeric text is accepted for comparison. Invalid numeric text, infinite values,
a non-finite minimum, a missing column or a handle that is not a DataFrame raises
a Bhash exception. Date and duration columns are rejected, including their blank
cells. Filtering returns an independent copy with the original column
values and row order; it does not change the input table. Release all three table
handles in `अंततः`, as the complete program demonstrates.

Prepare the optional `--plot` environment from the [chart guide](python-plot.en.md)
and set `BHASH_PYTHON` to its interpreter. Supply a local `.xlsx` workbook with
headers `क्षेत्र` and `राशि`, and a font covering the Hindi chart labels. For example,
rows `उत्तर, 12`, `दक्षिण, 5`, `उत्तर, 8.5` produce only `उत्तर, 20.5` after filtering
and grouping. Both output paths must be new files in existing directories.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/pandas-workflow.bhash --target jvm -o target/pandas-workflow.jar
java -jar target/pandas-workflow.jar sales.xlsx summary.xlsx sales.png /path/to/NotoSansDevanagari.ttf
```

Outputs are written separately: if chart rendering fails after the summary is
saved, the summary remains. Choose new output paths before rerunning.

For a reproducible fixture and checks of the filtered totals, chart, invalid
values and input preservation, run the following with the plot environment's Python:

```sh
python scripts/test_pandas_workflow.py --font /path/to/NotoSansDevanagari.ttf
```

The Python interoperability CI runs this check on Windows, Linux and macOS.
For the same workflow across notebook cells, see
[inline charts in Jupyter](python-plot.en.md#inline-charts-in-jupyter).
