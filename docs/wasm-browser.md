# Browser WebAssembly target

[हिन्दी संस्करण](wasm-browser-hi.md)

Bhash can publish the current language, including classes, constructors, single inheritance and virtual methods, as a browser application backed by the .NET 10 WebAssembly runtime. The compiler remains Java. The browser runs the generated application; it does not compile Bhash source.

## Build and run

Install JDK 17+, Maven and the .NET 10 SDK. Install the WebAssembly workload once:

```sh
dotnet workload install wasm-tools
mvn package
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/factorial-objects.bhash --target wasm-browser -o target/factorial-web
python -m http.server 8000 --directory target/factorial-web
```

Open <http://localhost:8000>, enter `५` and select **Run / चलाएँ**. The output includes `गुणनफल: १२०`. Both factorial examples work without source changes. Enter `20` to verify the exact 64-bit result `२४३२९०२००८१७६६४००००`.

`--target wasm` is an alias. The default output directory is `<source-stem>-web`. `BHASH_DOTNET` can select the dotnet executable. Builds require the SDK/workload, and initial restores may need NuGet access. Users of the published page need only a modern browser with WebAssembly and module workers; no installed Java or .NET runtime is needed.

The entire output directory is deployable static content. Serve JavaScript as `text/javascript` and WASM as `application/wasm`. Use HTTP locally or HTTPS remotely; opening `index.html` through `file://` does not work. Blazor, a backend server and cross-origin isolation headers are not required by this single-threaded target.

On Linux/WSL, generated browser directories have mode `0755` and files have mode
`0644`, so a separate HTTP-server user can read the bundle. Build as your normal
user, without `sudo`; output belongs to the account running the compiler. In
VS Code Remote WSL, launch VS Code from a normal-user terminal (`code .`). If an
earlier root build left your project's `build` directory owned by root, run the
following once from the project root, as your normal user:

```sh
sudo chown -R "$(id -un):$(id -gn)" build
```

Parent directories must also permit the server account to traverse them. The
compiler only sets permissions within its generated output directory.

## Input, output and execution

Supply all input before running, with one integer per line for each `पढ़ो()` call. ASCII and Devanagari digits follow the same validation as JVM/CLR. Exhausted input produces the existing Bhash EOF diagnostic; it does not wait for more input.

Each run starts a fresh worker and managed runtime. **Stop** terminates that worker, including a program in an infinite loop. Output and errors are captured as text and displayed after the program finishes. Output before a stopped run is not available. Reruns start with fresh program state. The host transfers strings and exit codes, so 64-bit Bhash values never pass through JavaScript numbers.

The output is a .NET runtime/application bundle, not a standalone WASI module. This initial target uses the managed interpreter on the WebAssembly runtime, with AOT and native relinking disabled. There is no browser DOM API in Bhash yet. `run --target wasm-browser` reports the compile/serve instructions instead of launching a command-line process.

Generated output has a `.bhash-wasm-output` asset manifest. Rebuilds replace only unchanged Bhash-managed output; added or edited files cause replacement to be refused. Keep custom hosting files outside this generated directory.

## Verification

The browser workflow builds the compiler and eight browser applications, then executes Chromium tests covering both factorial programs, Devanagari input, 20!, input errors, EOF, constructors/inheritance, virtual dispatch, null errors, division, signed arithmetic, exact 64-bit values, text rendering, reruns and stop. The combined v0.3 example also exercises generic
interfaces/classes/functions, overloads and static members. Selection examples cover grouped
labels, default behavior, 64-bit values, Unicode, booleans and nested break/continue. Its artifact includes runnable bundles and the compiler JAR.

To run locally after `mvn package`:

```sh
npm install --no-save --package-lock=false playwright@1.56.1
npx playwright install chromium
node scripts/browser_smoke_test.cjs
```

Published bundles include Bhash `LICENSE`, `NOTICE` and `LICENSING.md` files. Preserve
these and applicable platform notices when redistributing; see [licensing](../LICENSING.md).

## Self-hosted interactive playground

The [playground package](../deploy/playground/README.md) adds an editable,
mobile-friendly UI and an asynchronous compilation API around this backend.
Statement mode supplies the entry function automatically. The API compiles on
the server and the resulting program runs in an isolated browser worker.

Browser output is capped at 65,536 UTF-16 code units and errors at 8,192 to bound
common print loops. Reaching the output limit raises a Bhash failure. This limit
applies to browser bundles; console JVM/CLR output is unchanged. Output remains
buffered until completion. The playground adds a 15-second execution timeout
and a separate 90-second runtime-load deadline; it does not provide live stdin.

`BHASH_WASM_OFFLINE=true` disables NuGet package sources during publication.
Matching SDK/workload/reference packages must already be installed/restored.
The deployment image warms those dependencies before disabling runtime egress.

## Python

Python bindings, generated typed wrappers and statistics run through Pyodide in the
execution worker. See [browser Python](python-wrappers.en.md#browser-execution)
for the NumPy example, pinned CDN loading, time budgets and capability limits.
Python-enabled standalone builds retain JSON serialization metadata and are larger
than ordinary builds. No local CPython or cross-origin isolation headers are needed.
