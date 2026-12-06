# Python interoperability on JVM, CLR and browsers

[हिन्दी](python-interop.md)

Use the JVM or CLR target and set `BHASH_PYTHON` to the absolute path of a trusted
CPython 3.10+ executable. For browser programs, use the
[Pyodide execution guide](python-wrappers.en.md#browser-execution) without local Python. On desktop JVM/CLR, Bhash starts one persistent worker on the first Python
call. Browser Python initializes during runtime loading, before any Bhash statement
executes. Other programs run without Python.

To create a project-local environment, run
`python scripts/setup_python_interop.py target/bhash-python`. Add `--numpy`
for a pinned NumPy wheel and set `BHASH_PYTHON` to the path printed by the
script. CPython 3.11 is the CI interpreter for the pinned wheel.

| Hindi API | Python function | Meaning |
|---|---|---|
| `सांख्यिकी.माध्य` | `statistics.mean` | Arithmetic mean |
| `सांख्यिकी.माध्यिका` | `statistics.median` | Median |
| `सांख्यिकी.मानकविचलन` | `statistics.stdev` | Sample standard deviation |
| `सांख्यिकी.अंकगणितीयमाध्य` | `numpy.mean` | Arithmetic mean with NumPy |
| `सांख्यिकी.प्रसरण` | `numpy.var` | Population variance |

The statistics functions accept `सूची<दशमलव>` and return `दशमलव`.
Python errors and non-finite results raise a Bhash exception. Call an original
English Python function using `पाइथन.आह्वान(module, function, arguments)`.
Provide the positional arguments as a JSON array in a string. The return value
is a JSON string. For example, `पाइथन.आह्वान("math", "sqrt", "[9]")` returns
the text `3.0`.

Run the examples with `bhash run उदाहरण.bhash --target jvm` or `--target clr`.
CLR needs the [.NET 10 SDK for compilation](clr-target.md). This first program computes the mean and median of a sample:

```bhash
आयात मानक.सांख्यिकी;
फलन मुख्य() -> शून्य {
    स्थिर नमूना: सूची<दशमलव> = नया सूची<दशमलव>{१.०, २.०, ६.०};
    लिखो(सांख्यिकी.माध्य(नमूना));
    लिखो(सांख्यिकी.माध्यिका(नमूना));
}
```

Use `सांख्यिकी.मानकविचलन` for sample standard deviation. These functions compute the arithmetic mean and population variance using NumPy:

```bhash
आयात मानक.सांख्यिकी;
फलन मुख्य() -> शून्य {
    स्थिर नमूना: सूची<दशमलव> = नया सूची<दशमलव>{१.०, २.०, ६.०};
    लिखो(सांख्यिकी.अंकगणितीयमाध्य(नमूना));
    लिखो(सांख्यिकी.प्रसरण(नमूना));
}
```

Calls by the original Python module and function names pass and return JSON text:

```bhash
आयात मानक.पाइथन;
फलन मुख्य() -> शून्य {
    लिखो(पाइथन.आह्वान("math", "sqrt", "[9]"));
}
```

```bhash
आयात मानक.पाइथन;
फलन मुख्य() -> शून्य {
    लिखो(पाइथन.आह्वान("statistics", "median", "[[1, 2, 6]]"));
}
```

## Execution model

The worker uses isolated Python startup and a versioned, one-megabyte UTF-8
request/response protocol. Library console output is discarded. Python runs with
the current account's filesystem and network permissions. Run these bindings
only with trusted programs, interpreters and packages.

The JVM program uses a 30-second timeout per request. A timeout or interrupted
call terminates the worker and ends the session. Starting a fresh program opens
a fresh session. Java integrations can close a session to cancel active
requests. The bridge's Java binding API supports finite numeric lists, JSON
values, and worker-owned object handles. Handles stay within a session and can
be closed explicitly. The Bhash JSON call exposes values representable in JSON.

## Source integration

The [data science terminology](#data-science-terminology)
records the names for future statistics and machine learning bindings.

The standard-library catalog supplies signatures and types through the existing
resolver and type checker. The managed emitters bind calls to target-specific
adapters. The JVM and CLR compilers package the adapter and worker only when a program
uses them. The existing typed C interop pipeline has separate manifests and
target-specific native adapters.

See [declarative bindings and object handles](python-bindings.en.md) for
binding schemas, typed results and resource cleanup.

See [Excel summaries with pandas and openpyxl](python-excel.en.md) for the
optional spreadsheet workflow.

See [Matplotlib chart export](python-plot.en.md) to turn a worksheet summary
into a PNG on local JVM or CLR.

Inline PNG display in Jupyter is implemented; see [notebook charts](python-plot.en.md#inline-charts-in-jupyter).
The [typed pandas workflow](python-excel.en.md#filter-group-and-plot) reads a worksheet,
filters numeric rows, groups totals and plots them without handwritten JSON.
Keyword arguments, constructors, object methods and attribute reads/writes are
implemented through [declarative bindings](python-bindings.en.md#keywords-and-objects).
Generated typed wrappers are implemented; see the [wrapper guide](python-wrappers.en.md)
for typed scalars, recursive collections, keywords and object operations.
CLR parity is implemented; the [CLR wrapper guide](python-wrappers.en.md#clr-execution)
covers deployment, timeouts and tests. Browser/Pyodide support is implemented for the hosted Playground and static browser
output; see [browser execution](python-wrappers.en.md#browser-execution). Remaining
milestones include VS Code and Yantra workflows, richer wrapper types and arrays above rank two.
Development after 0.31.0 adds [nullable wrapper values and optional arguments
using Python defaults](python-wrappers.en.md#nullable-values-and-python-defaults)
on JVM, CLR and browser/Pyodide; these additions require matching source versions
of the generator and compiler.
The worker currently exposes bounded
JSON frames. Development also supports [typed 1D NumPy arrays](python-wrappers.en.md#typed-numpy-arrays)
with a separate 8 MiB copying binary payload in each direction on JVM, CLR and
browser/Pyodide. The JSON limit stays 1 MiB. [Typed 2D matrices](python-wrappers.en.md#typed-numpy-matrices) also support
int64/float64 with the same shared 8 MiB input budget and independent output
budget, explicit shape checks and a matrix multiplication example. Higher-rank
and shared-memory arrays and finer host capability controls need separate implementations.

Run the optional integration tests with `BHASH_TEST_PYTHON` set to the
interpreter path and `mvn "-Dtest=PythonSessionTest,PythonObjectInteropTest,PythonTypedWrapperTest,ClrPythonTypedWrapperTest,ClrPythonInteropTest" test`.
CLR tests need the .NET 10 SDK; `BHASH_REQUIRE_CLR=true` prevents an absent SDK
from silently skipping them.
Set `BHASH_TEST_NUMPY=1` to include NumPy tests and `BHASH_TEST_PANDAS=1` to
include the optional pandas object workflow.

<a id="data-science-terminology"></a>

## Data science terminology

The Hindi API identifiers below follow the project terminology for future statistics and machine learning libraries.

| English | Hindi identifier |
| --- | --- |
| Regression | समाश्रयण |
| Model | निदर्श |
| Prediction | प्रागुक्ति |
| Clustering | गुच्छन |

Terminology references: [NCERT statistics exercises](https://ncert.nic.in/pdf/publication/exemplarproblem/classXI/mathematics%28hindi%29/khep215.pdf) and [CSTT mathematics glossary](https://www.cstt.education.gov.in/sites/default/files/learners-glossary-mathematics-eng-hindi.pdf#page=84).
