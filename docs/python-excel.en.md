# Summarize an Excel worksheet on the local JVM

[हिन्दी](python-excel.md) · [CPython and handles](python-bindings.en.md)

Use `python scripts/setup_python_interop.py target/bhash-excel --excel` to
install the pinned pandas and openpyxl wheels in a project-local environment.
Set `BHASH_PYTHON` to the absolute interpreter path printed by the script.
Workbooks and Python packages should come from trusted sources. The worker
runs with the local account's permissions.

| Bhash API | Python equivalent |
| --- | --- |
| `एक्सेल.पत्रकपढ़ो(path, sheet)` | `pandas.read_excel(..., sheet_name=sheet, engine="openpyxl")` |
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

Both reading and grouping return `पाइथनवस्तु` handles. Use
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
