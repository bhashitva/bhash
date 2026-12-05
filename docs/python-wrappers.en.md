# Generated typed Python wrappers

[हिन्दी](python-wrappers.md) · [Python setup](python-interop.en.md) · [Binding protocol](python-bindings.en.md)

Generate ordinary Bhash source from an explicit JSON mapping. Callers pass typed
values; generated code supplies the binding declarations, JSON conversion and
handle argument lists. The compiler checks arguments and return types through
its normal resolver. Python results are checked at runtime, including nested
collection elements.

The generator requires Python, but does not import or inspect target packages.
JVM and CLR compilation of the generated source works without Python installed.
Desktop execution requires the trusted local
CPython environment described in [setup](python-interop.en.md), selected through
`BHASH_PYTHON`. These wrappers support local JVM and CLR programs, plus the JVM
Jupyter kernel and browser/Pyodide execution. Native targets remain unsupported.
In Jupyter, generated class declarations, scalar values and Python handles
persist across cells. Lists and maps remain cell-local, as described in the
[kernel's state model](../editors/jupyter/README.md).

## Generate and run

Create `target/my-python-wrappers` and save this mapping there as `bindings.json`:

```json
{"schema":1,"class":"पाइउदाहरण","functions":[{"name":"वर्गमूल","module":"math","function":"sqrt","parameters":[{"name":"इनपुट","type":"number"}],"result":"number"}]}
```

Run the [generator](../scripts/generate_python_bindings.py) from the repository root:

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
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile target/my-python-wrappers --target jvm -o target/my-python-wrappers.jar
java -jar target/my-python-wrappers.jar
```

For a ready-to-run example, see the complete
[standard-library project](../src/test/resources/python/typed-wrappers/bhash.project),
its [mapping](../src/test/resources/python/typed-wrappers/bindings.json),
[generated class](../src/test/resources/python/typed-wrappers/src/generated.bhash),
[caller](../src/test/resources/python/typed-wrappers/src/main.bhash) and
[expected output](../src/test/resources/python/typed-wrappers/expected.txt).

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/typed-wrappers --target jvm -o target/typed-wrappers.jar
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
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/typed-wrappers --target clr -o target/typed-wrappers-clr
dotnet target/typed-wrappers-clr/BhashProgram.dll
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/typed-wrappers-pandas --target clr -o target/typed-wrappers-pandas-clr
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
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/typed-wrappers --target wasm-browser -o target/typed-wrappers-web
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

The top-level fields are exactly `schema` (integer `1`), `class` (Bhash class name)
and `functions` (nonempty array). Each function requires `name` (Bhash method),
`function` (Python member), `parameters` and `result`; `module` and `operation`
depend on the operation. Each parameter requires `name` and `type`, with an
optional `keyword` specifying the Python keyword name.

| Mapping type | Bhash type | Contract |
| --- | --- | --- |
| `text` | `पाठ` | Non-null text; callers pass text directly, without JSON quoting |
| `integer` | `पूर्णांक` | Exact signed 64-bit integer; booleans and fractional JSON numbers are rejected |
| `number` | `दशमलव` | Finite real number; use a decimal argument such as `९.०` |
| `boolean` | `तार्किक` | Boolean only |
| `{"list":T}` | `सूची<T>` | Non-null list; elements converted and checked recursively |
| `{"map":T}` | `मानचित्र<पाठ,T>` | Non-null map with text keys; values converted and checked recursively |
| `json` | `सर्ववस्तु` | Dynamic JSON-compatible value, including null; no inferred shape |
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
operations do not accept keyword parameters. Every generated method requires all
of its declared parameters. To use a Python default, omit that parameter from
the mapping. There are no generated overloads, defaults, records, nullable
types, array types or Python-class-specific handle types in this milestone.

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

## Ownership and limits

Callers own every returned handle. Release it with `पाइथनवस्तु.बंदकरो` in
`अंततः`, including error paths. Input handles are borrowed. Releasing a handle
drops the bridge reference; it does not call the Python object's `close()`.
The existing session ownership, 1 MiB protocol frame, 1024-handle and default
30-second request limits still apply. See [binding cleanup](python-bindings.en.md).

Mappings are trusted code configuration: they select Python operations running
with the user's permissions. Generation validates structure and identifiers,
not whether a package provides a member or whether a handle has the expected
Python class. Those errors occur at execution.

The generator accepts up to 64 methods, 32 parameters per method, six nested
container levels and 1 MiB each for the manifest and generated source. Duplicate
JSON keys, unknown fields, duplicate method/parameter/keyword names and
positional parameters after keywords are rejected. Bhash names must follow the
repository's NFC identifier profile; keywords, imported/builtin type names and
the private helper prefix `आंतरिकपाइ_` are reserved.

CI checks reproducible generation, invalid mappings and output preservation,
compiler rejection of incorrect arguments, strict result conversion, handle
cleanup, Python error recovery, the standard and pandas projects, and typed
wrapper calls across Jupyter cells and kernel restart.
