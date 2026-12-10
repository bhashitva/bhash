# Generated typed Python wrappers

[हिन्दी](python-wrappers.md) · [Python setup](python-interop.en.md) · [Binding protocol](python-bindings.en.md)

Generate ordinary Bhash source from an explicit JSON mapping. Callers pass typed
values; generated code supplies the binding declarations, JSON conversion and
handle argument lists. The compiler checks arguments and return types through
its normal resolver. Python results are checked at runtime, including nested
collection elements.

The generator requires Python, but does not import or inspect target packages.
Generated source compiles to JVM, CLR and native without an installed Python interpreter.
Desktop execution requires the trusted local
CPython environment described in [setup](python-interop.en.md), selected through
the [project environment](python-interop.en.md#project-python-environments) or
an explicit `BHASH_PYTHON` override. Wrappers work on desktop JVM, CLR and
[native executables](python-interop.en.md#native-execution), as well as JVM Jupyter
and browser/Pyodide.
In Jupyter, generated class declarations, scalar values and Python handles
persist across cells. Lists and maps remain cell-local, as described in the
[kernel's state model](../editors/jupyter/README.md).

## Generate and run

Create `target/my-python-wrappers` and save this mapping there as `bindings.json`:

```json
{"schema":1,"class":"पाइउदाहरण","functions":[{"name":"वर्गमूल","module":"math","function":"sqrt","parameters":[{"name":"इनपुट","type":"number"}],"result":"number"}]}
```

Use the generator and compiler from Bhash 0.32.0. The
[Python examples ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.32.0/bhash-python-examples-0.32.0.zip)
includes the generator and its identifier profile/grammar, plus the standard-library
and pandas wrapper projects under `examples/`. For all examples linked here,
use a 0.32.0 repository checkout; the ZIP contains only those two projects.
The commands below use the released `bhash-compiler-0.32.0.jar` at the repository
root, as described in [setup](python-interop.en.md#project-python-environments).
Run the [generator](../scripts/generate_python_bindings.py) from that root:

```sh
python scripts/generate_python_bindings.py target/my-python-wrappers/bindings.json --output target/my-python-wrappers/src/generated.bhash
python scripts/generate_python_bindings.py target/my-python-wrappers/bindings.json --output target/my-python-wrappers/src/generated.bhash --check
```

The generated class exposes `वर्गमूल(इनपुट: दशमलव) -> दशमलव` as a public static
method. Put the caller in the same multi-file project:

```bhash
फलन मुख्य() -> शून्य {
    लिखो(पाइउदाहरण.वर्गमूल(९.०));
}
```

Inside `target/my-python-wrappers`, save the caller as `src/main.bhash` and create
this `bhash.project`:

```properties
name=python-wrappers
sources=src
```

Compile and run that project from the repository root:

```sh
java -jar bhash-compiler-0.32.0.jar compile target/my-python-wrappers --target jvm -o target/my-python-wrappers.jar
java -jar target/my-python-wrappers.jar
```

For a ready-to-run example, see the complete
[standard-library project](../src/test/resources/python/typed-wrappers/bhash.project),
its [mapping](../src/test/resources/python/typed-wrappers/bindings.json),
[generated class](../src/test/resources/python/typed-wrappers/src/generated.bhash),
[caller](../src/test/resources/python/typed-wrappers/src/main.bhash) and
[expected output](../src/test/resources/python/typed-wrappers/expected.txt).

```sh
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers --target jvm -o target/typed-wrappers.jar
java -jar target/typed-wrappers.jar
```

Check generated source into version control. Regenerate explicitly after editing
the mapping; compilation does not run the generator. `--check` fails on missing
or stale output. The output has a canonical manifest hash, no timestamp or local
path, and stable UTF-8 content. Validation failures preserve existing output;
successful writes replace it atomically.

<a id="clr-execution"></a>

## CLR/.NET execution

Use the same manifests and generated source with the [CLR compiler](clr-target.md).
Compilation requires the .NET 10 SDK; execution requires the .NET 10 runtime and
the CPython environment selected by `BHASH_PYTHON`.

```sh
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers --target clr -o target/typed-wrappers-clr
dotnet target/typed-wrappers-clr/BhashProgram.dll
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-pandas --target clr -o target/typed-wrappers-pandas-clr
dotnet target/typed-wrappers-pandas-clr/BhashProgram.dll
```

The pandas project needs pandas in that interpreter. Copy the entire published
output directory when deploying. Python-enabled assemblies embed the shared
worker and helpers; runtime execution needs no Java installation, source
checkout, generator or working-directory-relative Python script. CPython and
its packages remain external dependencies. Ordinary programs omit the worker.

On CLR, `BHASH_PYTHON_TIMEOUT_MS` sets a positive int32 per-request timeout in
milliseconds, including worker startup for the first call; its default is
`30000`. The JVM retains its `bhash.python.timeoutMillis` system property.
Timeouts, worker exit and malformed transport responses close the session;
restart the application to create another session. Ordinary Python exceptions
and typed-result mismatches permit later calls. Normal CLR application exit
stops the worker and its descendant processes. Explicit handle release remains
idempotent and does not invoke the Python object's cleanup methods.

CI executes the unchanged standard and pandas wrapper projects on both managed
targets on Linux, Windows and macOS. CLR tests also cover configuration errors,
bounded UTF-8 frames, recovery, timeout invalidation, worker/child cleanup and
relocated deployment. Excel, PNG and combined pandas workflow tests accept
`--target clr` as well as their default `--target jvm`.

<a id="browser-execution"></a>

## Browser and Playground execution

The same generated source and manifests run on `wasm-browser`, including typed
scalars, recursive lists/maps, keywords, constructors, methods and attributes.
Compile and serve the standard-library wrapper example:

```sh
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers --target wasm-browser -o target/typed-wrappers-web
python -m http.server 8000 --directory target/typed-wrappers-web
```

Open <http://localhost:8000> and select **Run**. No local Python installation or
`BHASH_PYTHON` is needed. Python-enabled programs download pinned Pyodide 0.29.3
and NumPy from `https://cdn.jsdelivr.net/pyodide/v0.29.3/full/`. The loading status
appears before execution. Ordinary programs skip Python downloads. Initial Python
loading needs a network connection; browser caching does not promise offline use.
The [NumPy example](../examples/python-browser.bhash) also compiles with the same
browser target. In the hosted Playground, paste its source in program mode;
generated wrapper declarations and their caller can likewise be submitted together,
with all imports at the top of the single submitted source file.

The existing execution Web Worker hosts both .NET and Pyodide, keeping synchronous
wrapper calls off the UI thread. There is no extra worker or shared-memory bridge,
so cross-origin isolation headers are unnecessary. **Stop** terminates a blocked
worker after a short grace period. Standalone pages enforce a 30-second execution
budget and 120-second loading budget; the Playground retains its 15-second execution
and 90-second loading budgets. These are whole-run budgets, not per-call desktop
timeouts. Run again creates a fresh interpreter, bindings and handle table.

The 1 MiB JSON frame and 1024 live-handle limits remain. Python exceptions and typed
result errors allow later calls; fatal runtime errors require Run again. Released
handles cannot be reused, and repeated release is harmless. Closing or replacing
the worker clears every remaining Python object.

This milestone preloads only NumPy in addition to Pyodide's standard library.
Desktop pandas/Excel and chart helpers, native extensions built for desktop Python,
host filesystem/process access and arbitrary package installation are outside this
browser contract. Python has a worker-local virtual filesystem. The worker is not
a security sandbox for trusted Python code: Python/JavaScript interop can access
browser worker capabilities. The Playground keeps execution on a separate origin;
its CSP allows same-origin assets and only the pinned Pyodide CDN path for scripts
and connections. It does not grant access to the compiler host or editor storage.
Custom static deployments must permit those CDN script/fetch URLs and WebAssembly.

CI runs `node scripts/browser_python_test.cjs` through standalone publishing and
the prebuilt host. It checks wrapper parity, exact integers, Unicode, recursive
types, Python-error recovery, released handles, bounded responses, NumPy, Stop,
timeout and interpreter reset.

## Mapping and types

The required top-level fields are `schema` (integer `1`), `class` (Bhash class name)
and `functions` (nonempty array); `records` and `enums` are optional. Each function requires `name` (Bhash method),
`function` (Python member), `parameters` and `result`; `module` and `operation`
depend on the operation. Each parameter requires `name` and `type`, with an
optional `keyword` specifying the Python keyword name and boolean `optional`
(default false) requesting overloads that omit this trailing parameter.

| Mapping type | Bhash type | Contract |
| --- | --- | --- |
| `text` | `पाठ` | Non-null text; callers pass text directly, without JSON quoting |
| `integer` | `पूर्णांक` | Exact signed 64-bit integer; booleans and fractional JSON numbers are rejected |
| `number` | `दशमलव` | Finite real number; use a decimal argument such as `९.०` |
| `boolean` | `तार्किक` | Boolean only |
| `{"list":T}` | `सूची<T>` | Non-null list; elements converted and checked recursively |
| `{"map":T}` | `मानचित्र<पाठ,T>` | Non-null map with text keys; values converted and checked recursively |
| `{"record":"पठन"}` | `पठन` | Named record declared in `records`; dictionary inputs, dictionary/dataclass outputs |
| `{"enum":"स्थिति"}` | `स्थिति` | Named enum declared in `enums`; explicit Python member-name mappings |
| `json` | `सर्ववस्तु` (`सर्ववस्तु?` in strict generated files) | Dynamic JSON-compatible value, including null; no inferred shape |
| `{"nullable":T}` | `T?` | Python `None` ↔ Bhash `रिक्त`; otherwise the usual checked conversion for `T` |
| `{"array":"integer"}` | `पूर्णांक[]` | Non-null 1D NumPy `int64`, exact signed 64-bit elements; copying binary transfer |
| `{"array":"number"}` | `दशमलव[]` | Non-null 1D NumPy `float64`, finite elements; copying binary transfer |
| `{"array":"integer","rank":2}` | `पूर्णांक[][]` | Rectangular 2D NumPy `int64`; bounded copying binary transfer |
| `{"array":"number","rank":2}` | `दशमलव[][]` | Rectangular 2D finite NumPy `float64`; bounded copying binary transfer |
| `handle` | `पाइथनवस्तु` | Non-null opaque handle in the current Python session |
| `void` | `शून्य` | Result only; Python must return `None` |

Returned lists and maps are rebuilt with their declared Bhash element types.
Generated container bindings check the Python container shape and text dictionary
keys before serialization, including typed maps nested inside lists or maps.
Non-text keys are rejected instead of being coerced into JSON strings.
The generated `resultShape` binding metadata supplies these container checks;
scalar and element checks remain in the generated Bhash code.
For a `number` element, an integer JSON result is converted to `दशमलव`.
Integer results do not accept `3.0`, even when mathematically integral, and
out-of-range integers fail rather than round. JSON codec limits also apply to
dynamic values, cycles, depth and non-finite numbers. Handles and `void` cannot
appear inside JSON containers. A typed result mismatch raises a Bhash exception;
it does not change the Python function's side effects.

## Keywords and objects

`operation` defaults to `call`. `call` and `construct` require a dotted `module`;
other operations omit it. Python member and keyword names are single ASCII
identifiers; each module component follows the same rule.

| Operation | Parameters and result |
| --- | --- |
| `call` | Module function with positional arguments followed by keywords |
| `construct` | Same arguments; result must be `handle` |
| `method` | First positional parameter is the receiver `handle`, then method arguments |
| `getattr` | Exactly one receiver `handle`; result has the declared type |
| `setattr` | Receiver `handle`, then value; result must be `void` |

For example, `{"name":"उलटा","type":"boolean","keyword":"reverse"}`
generates a Bhash parameter called `उलटा` passed as Python's `reverse` keyword.
Keyword handles use the same argument packing as positional handles. Attribute
operations do not accept keyword parameters. Required parameters need values;
optional parameters generate the overloads described below. To always use a
Python default, leave that parameter out of the mapping entirely. Records and
Python-class-specific handle types are not generated.

<a id="nullable-values-and-python-defaults"></a>

## Nullable values and Python defaults

These additions are available in Bhash 0.32.0. Use the 0.32.0 generator
and compiler together. JVM, desktop CLR and browser/Pyodide use
the same mapping and generated source.

Wrap `text`, `integer`, `number`, `boolean`, `list` or `map` with
`{"nullable":T}`. It accepts and returns `None` as `रिक्त`, while non-null values
retain their existing type, integer-range and finite-number checks. Nullability
is recursive: `{"list":{"nullable":"integer"}}` allows null elements;
`{"nullable":{"list":"integer"}}` allows a null list but rejects null elements.
Map keys remain non-null text. `json` already permits null; wrapping `json`,
`void`, `handle` or an already nullable type is rejected. Handles remain non-null
and retain their explicit ownership rules.

Generated files containing nullable types start with `// bhash:null-safety=strict`
and use nullable dynamic JSON intermediates. Use `nullSafety=strict` in the
calling project or the same directive at the start of a single-file/browser
program for static null checks. Guard nullable results or use `??` before passing
them to a non-null parameter. Combine browser sources with the generated file
first so the directive remains at the start.

Mark a trailing group of parameters `"optional":true`. The generator emits one
overload for each supplied prefix, including the full parameter list. Shorter
overloads send only supplied arguments; Python applies its own defaults.
The generator never imports the library, inspects signatures or copies default
values. This works for positional and keyword arguments on `call`, `construct`
and `method`. Required parameters cannot follow optional ones; receivers and
attribute parameters cannot be optional. Omit only a trailing suffix: choosing
arbitrary subsets of optional keywords is not supported. A manifest that marks
a required Python argument optional fails in Python when that overload is called.

```json
{"schema":1,"class":"पाइपाठ","functions":[{"name":"बनाओ","module":"builtins","function":"str","parameters":[{"name":"इनपुट","type":{"nullable":"text"},"optional":true}],"result":"text"}]}
```

```bhash
// bhash:null-safety=strict
फलन मुख्य() -> शून्य {
    लिखो(पाइपाठ.बनाओ() == "");
    लिखो(पाइपाठ.बनाओ(रिक्त) == "None");
    लिखो(पाइपाठ.बनाओ("नमस्ते") == "नमस्ते");
}
```

All three comparisons print true: omitted, explicit null and a supplied value
are distinct. The [complete strict project](../src/test/resources/python/typed-wrappers-nullable/bhash.project)
also covers nested nullable containers, keyword defaults, constructor overloads,
method omission versus explicit null, invalid results and session recovery.
`PythonTypedWrapperTest` and `ClrPythonTypedWrapperTest` execute it on desktop;
`scripts/browser_python_test.cjs` executes it in standalone and prebuilt browser
hosts, and the hosted Playground smoke test executes the combined source.

From a built checkout, verify generation and compile the same strict project
for each target. Set `BHASH_PYTHON` before desktop execution; serve the browser
output over HTTP as described under browser execution.

```sh
python scripts/generate_python_bindings.py src/test/resources/python/typed-wrappers-nullable/bindings.json --output src/test/resources/python/typed-wrappers-nullable/src/generated.bhash --check
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-nullable --target jvm -o target/python-nullable.jar
java -jar target/python-nullable.jar
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-nullable --target clr -o target/python-nullable-clr
dotnet target/python-nullable-clr/BhashProgram.dll
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-nullable --target wasm-browser -o target/python-nullable-web
```

The standard example exercises keywords, constructors, methods, attributes,
mixed handle/JSON arguments and recursive collections. The optional pandas
[mapping](../src/test/resources/python/typed-wrappers-pandas/bindings.json),
[generated class](../src/test/resources/python/typed-wrappers-pandas/src/generated.bhash)
and [caller](../src/test/resources/python/typed-wrappers-pandas/src/main.bhash)
construct a DataFrame, read `shape`, sum columns and convert the result to a
typed numeric list. Use the pandas environment from [Excel setup](python-excel.en.md)
and compile its [project](../src/test/resources/python/typed-wrappers-pandas/bhash.project)
with the same JVM command. Its [expected output](../src/test/resources/python/typed-wrappers-pandas/expected.txt)
records the result.

<a id="typed-numpy-arrays"></a>

## Typed NumPy arrays and bounded binary transfer

Array wrappers are available in Bhash 0.32.0. Use its matching generator and
compiler. Array wrappers work on JVM,
desktop CLR and browser/Pyodide. Compilation and generation do not import NumPy.
For desktop execution, prepare the [optional NumPy environment](python-interop.en.md)
with `scripts/setup_python_interop.py ... --numpy`, then set `BHASH_PYTHON` to the
printed absolute interpreter path. Browser Python already preloads NumPy.

```json
{"schema":1,"class":"पाइसरणी","functions":[{"name":"पूर्णांकप्रतिलिपि","module":"numpy","function":"copy","parameters":[{"name":"इनपुट","type":{"array":"integer"}}],"result":{"array":"integer"}}]}
```

```bhash
// bhash:null-safety=strict
फलन मुख्य() -> शून्य {
    स्थिर अंक = नया पूर्णांक[]{९२२३३७२०३६८५४७७५८०७,-९२२३३७२०३६८५४७७५८०८};
    स्थिर प्रति = पाइसरणी.पूर्णांकप्रतिलिपि(अंक);
    लिखो(प्रति[०] == ९२२३३७२०३६८५४७७५८०७, प्रति[१] == -९२२३३७२०३६८५४७७५८०८);
}
```

Array mappings are top-level parameters or results, including keyword arguments,
optional parameters, calls, constructors and object operations where their
existing contracts permit them. Arrays inside JSON containers, nullable arrays,
nullable elements, ranks above two and other element types are rejected.
Generated array files also enable strict null safety. Callers receive ordinary
Bhash arrays; no Python handle cleanup is needed for an array result.

Each direction of a call permits **8 MiB of raw array data**, or 1,048,576
eight-byte elements. All input arrays share that budget; it is not a per-array
allowance. JSON control metadata keeps its separate 1 MiB limit. Empty arrays
retain their dtype. Binary payloads are little-endian int64 or IEEE-754 float64;
integer elements never pass through JSON numbers or JavaScript `Number`.
Signed zero is preserved. Float arrays reject NaN and infinities.

Python receives a writable, owned ndarray copy. Returned arrays must be ordinary
`numpy.ndarray` values of the declared rank (one or two), signed-integer/float
kind and eight-byte dtype. Lists, scalar/zero-dimensional results, masked arrays,
subclasses, bool, unsigned, object, int32 and float32 dtypes are rejected rather
than silently coerced. Non-contiguous, reversed and opposite-endian ndarray views
are copied into contiguous little-endian storage. Mutating a Python argument or
a returned Bhash array does not mutate the original array on the other side.
This is copying transfer, not shared memory or zero-copy access; intermediate
copies mean that the transport cap is not a whole-program memory quota.

Desktop workers read a bounded JSON header and exact raw byte payload under the
existing call deadline. Browser CLR passes byte spans through synchronous
MemoryViews to Pyodide in the same disposable execution worker; no array element
is marshaled as a JavaScript number. Stop, timeout and reset end that worker.
Wrong dtype/shape/size, Python errors and request descriptor coverage errors leave
a correctly framed session usable. Truncated frames, invalid frame byte counts,
malformed responses, worker exit and timeouts close the session and invalidate
its handles.

The [array project](../src/test/resources/python/typed-wrappers-arrays/bhash.project)
tests empty arrays, int64 extrema, signed zero, keywords/defaults, mixed handles,
copy isolation, non-contiguous/endian results, the exact binary cap and recovery.
Its 200,000-element int64 example transfers 1,600,000 raw bytes, exceeding the
JSON frame limit without increasing that limit. Run it on all three targets:

```sh
python scripts/generate_python_bindings.py src/test/resources/python/typed-wrappers-arrays/bindings.json --output src/test/resources/python/typed-wrappers-arrays/src/generated.bhash --check
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-arrays --target jvm -o target/python-arrays.jar
java -jar target/python-arrays.jar
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-arrays --target clr -o target/python-arrays-clr
dotnet target/python-arrays-clr/BhashProgram.dll
java -jar bhash-compiler-0.32.0.jar compile src/test/resources/python/typed-wrappers-arrays --target wasm-browser -o target/python-arrays-web
```

CI runs the project on JVM, CLR and native on Windows, Linux and macOS, and in standalone,
prebuilt-host and hosted Playground browser flows. `scripts/test_python_arrays.py`
additionally checks malformed descriptors, overlapping/gapped payloads, truncated
frames, byte bounds, exact values and owned copies with the NumPy interpreter.

<a id="typed-numpy-matrices"></a>

## Typed 2D NumPy matrices

Use `{"array":"integer","rank":2}` for `पूर्णांक[][]` and
`{"array":"number","rank":2}` for `दशमलव[][]`. Omitting `rank` retains the
existing 1D mapping; only integer ranks 1 and 2 are accepted. Matrices are
top-level parameters/results and work with the existing keyword/default and
object operations. Nested JSON containers and nullable rows/elements remain
unsupported. Rows must be non-null, rectangular and of the declared element type.

The same 8 MiB budget covers all 1D and 2D inputs together; results have a separate
8 MiB budget. Shape dimensions are each limited to 1,048,576, and their product
must not exceed 1,048,576 elements. Data is copied in row-major little-endian
order. Exact int64 values, finite float64 values and signed zero retain the 1D
contract. Strided, transposed, Fortran-order and opposite-endian NumPy results
are normalized into independent Bhash rows. Ragged input and mismatched ranks,
dtypes or shapes raise recoverable errors before returning an array.

An empty outer Bhash array means shape `[0,0]`; N empty rows preserve `[N,0]`.
Python `[0,N]` results with N > 0 are rejected because nested Bhash arrays cannot
preserve their column count. The binary limit bounds transfer, not total memory.
NumPy `matmul` retains NumPy arithmetic, including int64 overflow behavior.

The [matrix multiplication project](../examples/python-matrices/bhash.project)
contains an explicit [mapping](../examples/python-matrices/bindings.json),
generated typed wrappers and a [caller](../examples/python-matrices/src/main.bhash)
for a 2×3 by 3×2 integer product and a float64 product. Desktop execution uses the
NumPy environment above; browser/Pyodide loads NumPy automatically.

```sh
python scripts/generate_python_bindings.py examples/python-matrices/bindings.json --output examples/python-matrices/src/generated.bhash --check
java -jar bhash-compiler-0.32.0.jar compile examples/python-matrices --target jvm -o target/python-matrices.jar
java -jar target/python-matrices.jar
java -jar bhash-compiler-0.32.0.jar compile examples/python-matrices --target clr -o target/python-matrices-clr
dotnet target/python-matrices-clr/BhashProgram.dll
java -jar bhash-compiler-0.32.0.jar compile examples/python-matrices --target wasm-browser -o target/python-matrices-web
```

The [matrix test project](../src/test/resources/python/typed-wrappers-matrices/bhash.project)
runs on JVM/CLR/native and standalone, prebuilt and hosted browser paths. It covers
multiplication, mixed 1D/2D inputs, exact bounds, shape rejection, independent
copies, strided/endian results and recovery. Protocol tests also validate shape
metadata, overflow, signed zero and empty dimensions.

<a id="named-records"></a>

## Named records and structured Python values

Bhash 0.32.0 supports named Bhash records on JVM, CLR and
browser/Pyodide. Add optional top-level `records` definitions and reference them
with `{"record":"पठन"}` in parameters, results or nested JSON-compatible
types. Generation remains offline and does not import the target package.

```json
{"schema":1,"class":"पाइपठन","records":[{"name":"पठन","fields":[{"name":"नाम","python":"label","type":"text"},{"name":"गणना","python":"count","type":"integer"},{"name":"टिप्पणी","python":"note","type":{"nullable":"text"}}]}],"functions":[{"name":"प्रतिलिपि","module":"builtins","function":"dict","parameters":[{"name":"इनपुट","type":{"record":"पठन"}}],"result":{"record":"पठन"}}]}
```

This generates a public `अभिलेख पठन(नाम: पाठ, गणना: पूर्णांक, टिप्पणी: पाठ?);`
and enables strict null safety. Set `nullSafety=strict` in `bhash.project`, or
mark every caller strict as below. Call it with a named record, not a map:

```bhash
// bhash:null-safety=strict
फलन मुख्य() -> शून्य {
    स्थिर इनपुट = नया पठन("भारत😀", २, रिक्त);
    स्थिर परिणाम = पाइपठन.प्रतिलिपि(इनपुट);
    लिखो(परिणाम.नाम, परिणाम.गणना, परिणाम.टिप्पणी == रिक्त);
}
```

Each field requires a Bhash `name`, an ASCII Python identifier `python` and a
`type`. Record names share the generated class's top-level namespace. Forward
references work; recursive record definitions do not. Fields can contain named
records, scalars, dynamic `json`, lists, text-keyed maps and nullable values.
Handles, `void` and NumPy arrays cannot occur inside records.

Inputs become newly serialized dictionaries using the declared Python field
names; this does not instantiate a Python dataclass. Results can be dictionaries
or dataclass **instances**, including frozen/slotted dataclasses. The mapping is
structural and does not require a particular Python class. Every declared field
must be present, including nullable fields; extra fields are rejected. Dataclass
fields follow `dataclasses.fields` (excluding `ClassVar` and `InitVar`). Arbitrary
objects and dataclass classes are not record results. Named tuples use the
[explicit tuple mappings below](#typed-tuples-and-enums). Attribute
access on a trusted dataclass can execute its Python code.

The worker converts only declared fields, recursively, before JSON encoding;
it does not call `dataclasses.asdict`. Errors identify the Python field path,
such as `result.customer.age` or `result.items[0].count`. Integers are exact signed
64-bit values, booleans are distinct from integers, and numbers must be finite.
Ordinary conversion failures preserve the session. Python side effects already
performed by the call are not rolled back.

Returned collections are independent copies. Bhash records have immutable fields;
collections inside them retain their normal mutable behavior. The 1 MiB JSON frame,
8 MiB separate binary budget and handle limits are unchanged. A manifest permits
32 records, each with 1–32 fields. Expanded types permit six nesting levels and
512 nodes; structured result metadata is limited to 16 KiB. Existing mappings
without `records` keep their generated output unchanged. Use matching 0.32.0
generator/compiler versions for this feature.

The [complete record project](../src/test/resources/python/typed-wrappers-records/bhash.project)
includes [mapping](../src/test/resources/python/typed-wrappers-records/bindings.json),
dictionary input, nested dictionary/dataclass outputs, Unicode, exact integer
bounds, collection copies, nullable fields, lists/maps of records, invalid-field
recovery and expected output. CI runs the same project on JVM, CLR and both
standalone and prebuilt browser paths; no third-party Python package is needed.

<a id="typed-tuples-and-enums"></a>

## Typed tuples, named tuples and enums

Bhash 0.32.0 adds these mappings to JVM, CLR and browser/Pyodide.
They compose with records, lists, text-keyed maps and `nullable`. The generator
does not import Python packages; use matching generator and compiler versions.

For a fixed-length heterogeneous tuple, add `kind: "tuple"` to a `records`
definition. Its fields require only Bhash `name` and `type`; field order is the
Python tuple order. Reference it with the usual `{"record":"खंड"}` type.
Enums have separate top-level `enums` definitions with a Python `module`, `class`
and explicit Bhash/Python member names:

```json
{"schema":1,"class":"पाइप्रकार","records":[{"name":"खंड","kind":"tuple","fields":[{"name":"अंश","type":"number"},{"name":"घात","type":"integer"}]}],"enums":[{"name":"स्थिति","module":"http","class":"HTTPStatus","members":[{"name":"सफल","python":"OK"},{"name":"अनुपलब्ध","python":"NOT_FOUND"}]}],"functions":[{"name":"विभाजित","module":"math","function":"frexp","parameters":[{"name":"इनपुट","type":"number"}],"result":{"record":"खंड"}},{"name":"स्थिति","module":"http","function":"HTTPStatus","parameters":[{"name":"इनपुट","type":"integer"}],"result":{"enum":"स्थिति"}}]}
```

```bhash
// bhash:null-safety=strict
फलन मुख्य() -> शून्य {
    स्थिर ख = पाइप्रकार.विभाजित(८.०);
    लिखो(ख.अंश == ०.५, ख.घात);
    लिखो(पाइप्रकार.स्थिति(२००) == स्थिति.सफल);
}
```

Generated tuple types are named public Bhash records. Inputs become actual Python
tuples; results must be plain Python tuples of exactly the declared length.
Lists, named tuples, wrong lengths and incorrect element types are rejected.
Elements are checked individually, including signed 64-bit bounds and finite
numbers; errors identify paths such as `result[1]`.

For a named tuple, use `kind: "namedtuple"` with `module`, `class` and fields
containing `name`, `python` and `type`. The Python target must be a tuple subclass
whose `_fields` tuple exactly matches the declared Python field names. Results
must have that exact class. Inputs construct that class by keyword, so declaration
order may differ from the Python constructor order. Ordinary tuples, dictionaries
and another named-tuple class are rejected as named-tuple results. Defaults do not
make individual fields optional; nullable fields must still be supplied.
The [complete mapping](../src/test/resources/python/typed-wrappers-tuples-enums/bindings.json)
uses `urllib.parse.ParseResult`, `urlparse` and `urlunparse` with Hindi field names.

`{"enum":"स्थिति"}` generates a public Bhash enum. Input members become actual
members of the declared Python Enum class; results must belong to that exact
class and the declared member set. This supports ordinary Enum, IntEnum, StrEnum
(when available), and explicitly named Flag/IntFlag members. Integers, strings,
unknown members and unnamed flag combinations are rejected. Python aliases must
be mapped by their canonical `.name`; alias spellings are rejected in the mapping
at runtime. The Bhash enum's `.अंक` is its own ordinal, not the Python backing
value. To obtain the backing value of an ordinary Enum, use a Python helper
returning `member.value` with an appropriate typed result. For IntEnum, a wrapper
for `builtins.int` also works. Bhash member names `नाम` and `अंक` are reserved enum
properties and cannot be declared as mapped members. Enum and named-tuple classes are looked up only during execution; missing
modules, classes or declared members fail without installing packages. Target
lookup failures include the current result or argument value path.

Nested inputs are reconstructed recursively before the target operation runs,
including keyword, constructor, method and attribute-write arguments. Nullable
types convert `रिक्त` and `None` without creating a Python instance; omitted
optional arguments still use Python defaults. Returned collections are independent
copies. Conversion errors preserve the session, though Python side effects already
performed by a result-producing operation are not rolled back.

The existing 1 MiB JSON frame, separate 8 MiB binary budgets, six type levels and
512 expanded shape nodes remain. Tuples/named tuples allow 1–32 fields; there are
at most 32 record definitions and 32 enum definitions with 1–64 members each.
`argumentShapes` and `resultShape` metadata each have a 16 KiB UTF-8 limit.
Handles and NumPy arrays remain top-level types. Existing manifests without these
types retain their generated source. Bhash identifiers follow the pinned Devanagari
profile; Python module, class, field and member names remain ASCII identifiers.

The [runnable project](../src/test/resources/python/typed-wrappers-tuples-enums/bhash.project)
and [caller](../src/test/resources/python/typed-wrappers-tuples-enums/src/main.bhash)
cover `math.frexp`, URL parsing, HTTP statuses, nested nullable round trips,
copying, malformed schemas and recovery. CI runs it on both desktop targets on
Linux/Windows/macOS and through standalone/prebuilt browser publishing. It needs
only Python's standard library.

## Ownership and limits

Callers own every returned handle. Release it with `पाइथनवस्तु.बंदकरो` in
`अंततः`, including error paths. Input handles are borrowed. Releasing a handle
drops the bridge reference; it does not call the Python object's `close()`.
The existing session ownership, 1 MiB JSON control frame, 1024-handle and default
30-second request limits still apply. Nullable markers count toward the six-level
mapping/shape depth limit. Each optional parameter adds one overload; generated
source still has a 1 MiB limit. See [binding cleanup](python-bindings.en.md).

Mappings are trusted code configuration: they select Python operations running
with the user's permissions. Generation validates structure and identifiers,
not whether a package provides a member or whether a handle has the expected
Python class. Those errors occur at execution.

The generator accepts up to 64 mapped methods, 32 parameters per method, six nested
type wrappers (including nullable markers) and 1 MiB each for the manifest and generated source. Duplicate
JSON keys, unknown fields, duplicate method/parameter/keyword names and
positional parameters after keywords are rejected. Bhash names must follow the
repository's NFC identifier profile; keywords, imported/builtin type names and
the private helper prefix `आंतरिकपाइ_` are reserved.

CI checks reproducible generation, invalid mappings and output preservation,
compiler rejection of incorrect arguments, strict result conversion, handle
cleanup, Python error recovery, the standard and pandas projects, and typed
wrapper calls across Jupyter cells and kernel restart.
