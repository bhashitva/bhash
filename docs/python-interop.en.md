# Python interoperability on JVM, CLR, native and browsers

[हिन्दी](python-interop.md)

Use JVM, CLR or native with a [project environment](#project-python-environments),
or set `BHASH_PYTHON` to the absolute path of a trusted CPython 3.10+ executable.
For browser programs, use the
[Pyodide execution guide](python-wrappers.en.md#browser-execution) without local Python. On desktop, Bhash starts one persistent CPython worker on the first operation that uses it. Browser Python initializes during runtime loading, before any Bhash statement
executes. Other programs run without Python.

To create a manually selected environment with the existing helper, run
`python scripts/setup_python_interop.py target/bhash-python`. Add `--numpy`
for a pinned NumPy wheel and set `BHASH_PYTHON` to the path printed by the
script. CPython 3.11 is the CI interpreter for the pinned wheel.

<a id="project-python-environments"></a>

## Project environments and dependencies

Bhash 0.32.0 supports Python requirements in `bhash.project`, including the
`python setup` and `python doctor` commands. Download the
[released compiler JAR](https://github.com/bhashitva/bhash/releases/tag/bhash-0.32.0)
and use a full JDK 17+. The commands below run from a repository checkout with
`bhash-compiler-0.32.0.jar` saved at its root; no compiler build is needed.
For a source build, substitute `target/bhash-compiler-0.1.0-SNAPSHOT.jar`.
The [matrix example](../examples/python-matrices/bhash.project) declares:

```properties
name=python-matrix-multiplication
sources=src
python.version=3.11
python.package.numpy=2.2.6
python.browser.package.numpy=2.2.5
```

`python.version` pins a CPython major/minor (3.10 or newer), not its patch version.
`python.package.<distribution>` pins an exact installed distribution version.
Names are normalized without case and with runs of `.`, `_`, `-` treated alike;
duplicates, unknown keys, URLs, extras and version ranges are rejected. Up to 64
requirements per target are supported. Explicit release, prerelease, post and
development versions are accepted; local/epoch versions are not. Source-library
requirements are merged, and conflicting interpreter or package pins fail.
Supported version spellings follow installer equivalence: numeric leading zeros
and suffix case normalize, and `25`, `25.0` and `25.0.0` compare equally.
Prerelease, post and development releases remain distinct from a final release.
If the project already has a Bhash source-package lock, changing its manifest
also requires the existing explicit `deps lock` workflow.

Set up the project explicitly, then run doctor. Replace the interpreter placeholder
with a trusted absolute CPython path (on Windows, for example,
`C:\Python311\python.exe`). Without `--python`, setup uses `BHASH_PYTHON`, then
`python` on Windows or `python3` on Unix. Setup never installs into that base
interpreter; it creates or reuses `.bhash/python` inside the project.

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --python /absolute/path/to/python3.11
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target jvm --json
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target clr
java -jar bhash-compiler-0.32.0.jar run examples/python-matrices --target jvm
java -jar bhash-compiler-0.32.0.jar run examples/python-matrices --target clr
```

JVM, CLR and native share this environment. Setup installs **wheels only**, with no
dependency resolution: declare the full pinned dependency closure when packages
need other distributions. `pip check` detects missing/incompatible transitive
dependencies. There are no source builds or manifest lifecycle commands. Setup
is the only installation command; compilation and doctor do not install or
download packages. Doctor checks interpreter/version, declared package versions,
setup state and all installed dependency health, even with no declared packages.
Doctor requires pip in the selected desktop interpreter. `--json` gives a machine-readable
success report; errors return exit code 2 with a diagnostic.

For offline setup, provide compatible wheels for every declared distribution:

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --python /absolute/path/to/python3.11 --offline --wheelhouse /absolute/path/to/wheels
```

Repeated setup reuses a Bhash-managed environment and applies the declared pins.
It refuses directories it does not own. Failed installation leaves setup marked
incomplete; correct the declaration/wheels and rerun setup. A retry repairs missing
pip through CPython's `ensurepip`; if the OS lacks venv/ensurepip support, install
that OS component and retry. A failed interpreter probe also invalidates readiness
in an existing managed environment. Changing the required
Python minor needs a fresh environment: move the old `.bhash/python` aside before
setup. Existing undeclared packages are not pruned. Pins constrain versions,
not identical wheel bytes across operating systems; this is not a general pip
resolver or a cross-platform hash lock.

Python-enabled JVM/CLR/native artifacts embed the merged requirements, without an
absolute development interpreter path. At the first Python operation they check
CPython and package metadata before invoking application Python code. A nonempty
`BHASH_PYTHON` overrides environment discovery and is checked against the same
requirements. Otherwise artifacts search their own directory and ancestors for
`.bhash/python`, stopping at the nearest `bhash.project`. They do not borrow an
environment above a nested project. `bhash run` selects the source project's
environment even though its output is temporary. Discovery does not depend on
the shell's working directory. After deployment outside the project, provide
`BHASH_PYTHON`; recreate venvs on the destination rather than copying them.

Projects without these properties and single-file programs retain their existing
`BHASH_PYTHON` behavior. Programs that never use Python still need no interpreter.
Jupyter cells continue using the kernel's explicitly configured `BHASH_PYTHON`;
they do not select a project automatically.

### Browser/Pyodide packages

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --target wasm-browser --offline
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target wasm-browser --json
java -jar bhash-compiler-0.32.0.jar compile examples/python-matrices --target wasm-browser -o target/python-matrices-web
```

Browser setup works without desktop Python or network access. It checks the
bundled [Pyodide 0.29.3 inventory](../src/main/resources/dev/bhash/python/pyodide-packages.json)
and writes `.bhash/python-browser.json`; doctor checks that receipt without
writing. Browser compilation also validates requirements offline, even without
a setup receipt. Direct desktop pins are used unless explicitly replaced by
`python.browser.package.<name>`. For example, desktop NumPy 2.2.6 maps explicitly
to the runtime's bundled 2.2.5. The desktop interpreter minor does not constrain
Pyodide's separately pinned CPython runtime.

Only packages in that catalog, at those exact versions, are supported in this
milestone. Desktop wheels, arbitrary PyPI downloads and custom browser wheel
URLs are rejected. Pyodide loads its bundled dependency graph on the first Run
and checks installed distribution versions before any Bhash statement executes.
Normal browser downloads still require access to the pinned CDN; browser setup
does not pre-cache wheels or provide an offline browser runtime. Existing NumPy
preloading remains. This applies to project compilation through standalone and
prebuilt browser hosts. The code-only hosted Playground keeps its NumPy preset;
it does not accept a `bhash.project` manifest.

<a id="built-in-statistics"></a>

## Built-in statistics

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

<a id="native-execution"></a>

## Native executables

Use compiler 0.33.0 or build this checkout to use Python with `--target native` on
Linux x64, Windows x64 or macOS Apple Silicon. For a project with pinned wheels,
its setup and doctor commands select the same environment as JVM and CLR.
Supply the actual absolute CPython path for your operating system.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar python setup examples/python-matrices --target native --python /absolute/path/to/python3.11
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar python doctor examples/python-matrices --target native
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/python-matrices --target native
```

Native compilation embeds the CPython worker in the executable. At runtime it
uses the absolute `BHASH_PYTHON` override or discovers the prepared project
environment. Set `BHASH_PYTHON_PROJECT` to the absolute project directory when
running an executable outside the project tree. Bhash CLI `run` supplies it
automatically for temporary outputs. The standalone executable needs CPython
and the declared Python packages for Python calls. Its worker starts on the
first invocation; declaring and validating a binding does not start CPython. The default request
timeout is 30 seconds and `BHASH_PYTHON_TIMEOUT_MS` overrides it. A timeout
closes the session and invalidates its handles.

## Source integration

The [data science terminology](#data-science-terminology)
records the names for future statistics and machine learning bindings.

The standard-library catalog supplies signatures and types through the existing
resolver and type checker. JVM, CLR and native package their respective adapters and
the shared worker when a program uses Python. The existing typed C interop pipeline has separate manifests and
target-specific native adapters.

See [declarative bindings and object handles](python-bindings.en.md) for
binding schemas, typed results and resource cleanup.

See [Excel summaries with pandas and openpyxl](python-excel.en.md) for the
optional spreadsheet workflow.

See [Matplotlib chart export](python-plot.en.md) to turn a worksheet summary
into a PNG on local JVM, CLR or native.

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
milestones include Yantra workflows, richer wrapper types and arrays above rank two.
Bhash 0.32.0 includes [VS Code Python project workflows](python-vscode.en.md) for
setup/doctor, bundled wrapper generation/checking, diagnostics and navigation.
Bhash 0.32.0 adds [nullable wrapper values and optional arguments
using Python defaults](python-wrappers.en.md#nullable-values-and-python-defaults)
on JVM, CLR and browser/Pyodide; these additions require matching 0.32.0 versions
of the generator and compiler.
The worker currently exposes bounded
JSON frames. Bhash 0.32.0 also supports [typed 1D NumPy arrays](python-wrappers.en.md#typed-numpy-arrays)
with a separate 8 MiB copying binary payload in each direction on JVM, CLR and
browser/Pyodide. The JSON limit stays 1 MiB. [Typed 2D matrices](python-wrappers.en.md#typed-numpy-matrices) also support
int64/float64 with the same shared 8 MiB input budget and independent output
budget, explicit shape checks and a matrix multiplication example. Higher-rank
and shared-memory arrays and finer host capability controls need separate implementations.
Bhash 0.32.0 also adds [named record wrappers](python-wrappers.en.md#named-records):
Bhash records become dictionary inputs, and dictionary/dataclass outputs become
checked records on JVM, CLR and browser/Pyodide.
Typed [tuples, named tuples and enum mappings](python-wrappers.en.md#typed-tuples-and-enums)
also support nested and nullable values on those targets. Tuple length and element
types, named-tuple class identity and explicit enum members are checked at runtime.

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
