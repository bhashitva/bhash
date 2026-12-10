<a id="५-संहिता-और-सुरक्षित-संसाधन-libraries-and-resources"></a>

# 5. Libraries and safe resources

[हिन्दी संस्करण](05-libraries-and-resources.md)

[← Previous chapter](04-modeling.en.md) · [Contents](README.en.md) · [Next chapter →](06-projects-and-testing.en.md)

A task title sometimes arrives with extra whitespace. Sending a task to an external service requires JSON. Some tasks are read from files. Bhash's standard library provides tools for all three. `आयात मानक.पाठ्य;` lets you use shorter names for text methods. Put imports at the beginning of the file.

To find the exact method on a class or another public type, open its page in the [API reference](../tutorial/standard-library/reference/README.en.md). It lists constructors, parameters, return values, and usage examples.

| Task | Read and run |
| --- | --- |
| Slice, find, split, and join text; format numbers | [Text](../tutorial/standard-library/01-text.en.md) |
| Mathematics, decimal results, and repeatable random values from a seed | [Math](../tutorial/standard-library/02-math.en.md), [Random](../tutorial/standard-library/03-random.en.md) |
| Read and write JSON | [JSON](../tutorial/standard-library/04-json.en.md) |
| Dates and time | [Time](../tutorial/standard-library/05-time.en.md) |
| UTF-8 text, byte buffers, and local files | [Files](../tutorial/standard-library/06-files.en.md), [binary example](../examples/native/bytes.bhash) |
| Streams, paths, directories, and common collection algorithms | [Application foundations](../tutorial/application-foundations/README.en.md) |

When JSON arrives from an API, check its shape and types first. JSON objects become `मानचित्र<पाठ,सर्ववस्तु>` and JSON arrays become `सूची<सर्ववस्तु>`. Building JSON by concatenating text can fail for titles containing quotation marks or newlines. Construct a map or list and pass it to `जेसन.पाठबनाओ`. In the [JSON example](../tutorial/standard-library/examples/04-json.bhash), replace a title with `भारत😀`, then read it back and compare.

<a id="विफलता-और-सफ़ाई-exceptions-and-resource-scopes"></a>

## Failure and cleanup

Malformed JSON, unavailable files, and invalid conversions are common failures. Put operations that may fail inside `प्रयास`. Handle an exception you can recover from in `पकड़ो`. You can raise your own exception with `फेंको`. `अंततः` holds work to perform when leaving the block. Study both exception and return paths in the [exception example](../examples/exceptions.bhash) and [rules](../docs/exceptions.md).

Streams, database connections, and statements also hold external resources. A `संसाधन` block calls `बंदकरो()` on exit, applying the same cleanup on success, early return, and exceptions. See these paths in the [resource tests](../examples/foundations/resources.test.bhash). Memory is cleaned up automatically, but specify a resource scope to close external handles promptly.

**Try it yourself.** Run the [files exercise](../tutorial/standard-library/examples/06-files.bhash) in a separate practice folder. Try an unavailable path as well as a valid file. Choose the JSON exercise in the Playground. Use desktop JVM, CLR, or native for local file operations.

<a id="संपीड़न-और-बाहरी-संहिता-compression-and-external-libraries"></a>

## Compression and external libraries

When storing or sending byte data, read the [compression tutorial](../tutorial/compression/README.en.md) and run the [complete example](../tutorial/compression/roundtrip.bhash). Set an explicit output limit when decompressing input and handle errors through a typed Result. For external C libraries, the [binding guide](../docs/typed-c-library-bindings.en.md) explains the contract for ownership, GC, and platform distribution.

For local Python data analysis, follow the [typed pandas workflow](../docs/python-excel.en.md#filter-group-and-plot)
and run its [complete source](../src/test/resources/python/pandas-workflow.bhash).
It reads an Excel sheet, filters numeric rows, groups totals and plots a chart.
This requires a local desktop JVM, CLR or native target and the optional CPython `--plot` environment.
Tables use `पाइथनवस्तु` handles; nested `अंततः` blocks release them on success and failure.
Try changing the minimum from `७.०` to `१०.०` and compare the regional totals.

To call a Python library's own constructors, methods and attributes, read
[object bindings](../docs/python-bindings.en.md#keywords-and-objects) and run the
[complete standard-library example](../src/test/resources/python/objects.bhash).
Declarations specify positional and keyword arguments while the existing entry
points return JSON, finite numbers or handles. Try changing the `reverse`
argument in the sorting call and compare the result. These operations require
local desktop JVM, CLR or native; release every returned handle in `अंततः`.

Next, follow [generated typed wrappers](../docs/python-wrappers.en.md) and run
the [typed project](../src/test/resources/python/typed-wrappers/bhash.project).
Its [mapping](../src/test/resources/python/typed-wrappers/bindings.json) generates
normal Bhash methods, so callers pass scalars, lists and maps directly.
Change the boolean argument of `पाइउदाहरण.क्रमित` and compare the order.
Try passing text to `पाइउदाहरण.वर्गमूल`: the compiler rejects it before Python
starts. Restore `९.०` and rerun the program.
Run the same project on [.NET/CLR](../docs/python-wrappers.en.md#clr-execution)
with `--target clr` and compare its output with the JVM example.

Generated wrappers also run [in browser/Pyodide programs](../docs/python-wrappers.en.md#browser-execution), including the hosted Playground. Try its Python / NumPy example without installing local Python.

## Python projects and typed data

Bhash 0.32.0 adds managed project environments. Declare exact Python package versions in `bhash.project`, run `python setup` explicitly, then `python doctor` before running the project. Compilation and doctor do not install packages. JVM, CLR and native discover the project's `.bhash/python`; a nonempty `BHASH_PYTHON` overrides that discovery. Jupyter and single-file programs still need the explicitly selected interpreter. Follow [project setup and offline wheels](../docs/python-interop.en.md#project-python-environments).

Generated wrappers now accept nullable values and trailing optional arguments, copied NumPy arrays and rectangular matrices, named records, tuples, named tuples and enums. A nullable value passes `रिक्त` as Python `None`; omitting an optional argument uses Python's default. Arrays and matrices use bounded binary copying, not shared NumPy storage. Records and tuples carry values; handles still require cleanup. Read the exact bounds and mappings in the [wrapper guide](../docs/python-wrappers.en.md).

Run the [matrix project](../examples/python-matrices/bhash.project) on JVM, CLR and native, then follow its [browser instructions](../docs/python-interop.en.md#project-python-environments). Browser requirements use the pinned Pyodide catalog; desktop wheels cannot be installed there. The hosted Playground accepts code rather than a project manifest. Bhash 0.33.0 adds the same desktop Python operations on native executables; use `--target native` and the [native environment instructions](../docs/python-interop.en.md#native-execution). Android and embedded native libraries have a separate capability profile. For [records](../src/test/resources/python/typed-wrappers-records/bhash.project) and [tuples/enums](../src/test/resources/python/typed-wrappers-tuples-enums/bhash.project), use a matching repository checkout: the 0.33.0 Python examples ZIP also includes the nullable, array, matrix, record and tuple/enum projects, with deterministic generator checks and expected output.

**Try it yourself.** Change one matrix element and predict the product. Then make the rows unequal and inspect the diagnostic. In a nullable wrapper, compare an omitted optional argument with an explicit `रिक्त` argument.
