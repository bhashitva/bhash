# Native desktop parity

[हिन्दी](native-parity.md)

Bhash 0.33.0 supports native desktop executables on Linux x86-64 with glibc,
Windows x64 with UCRT, and macOS 14+ on Apple Silicon. Use the verified LLVM 18
SDK for the host. A source checkout includes these changes before the 0.33.0
packages are published; the [download catalog](../DOWNLOADS.md) distinguishes
pending packages from published versions. Compiler 0.32.0 does not include native Python.

Native, JVM and CLR share the parser, type checker, overload resolution and
language lowering. Native has its own precise garbage collector and runtime;
applications do not need Java or .NET. The compiler still needs Java 17+.

| Contract | Implementation and verification |
| --- | --- |
| Scalars, text, collections, records, enums, classes, inheritance and interfaces | Native backend conformance tests compare JVM/CLR results and stress native roots and cleanup. |
| Generics, closures, strict nullable types, tagged unions and Result | Shared lowering feeds all three backends; feature tests and native examples exercise the lowered programs. |
| Exceptions, finally, async tasks and cancellation | Shared ordering contracts; native tests cover unwinding, GC roots and asynchronous resource cleanup. |
| Files, console, JSON, HTTP/WebSocket, databases, authentication and typed C bindings | Existing provider and native integration gates exercise actual applications, deployment artifacts and cleanup. External provider libraries retain their documented prerequisites. |
| Decimal output | Desktop targets use the same binary64 rendering contract, tested on Linux, Windows and macOS. Transcendental math follows the documented [native math tolerance](native-math-random.en.md). |
| Python | Standalone native executables support direct calls, statistics, handles, nullable/defaulted arguments, arrays, matrices, records, tuples, enums, pandas, Excel and PNG charts through the shared CPython dispatcher. |

Bindings are validated without starting Python. A worker starts on the first
invocation. Native uses the same 1 MiB public JSON frame limit, 8 MiB copying
binary budgets, bounded handle registry, timeout and closed-session rules as the
managed adapters. Project environments use `python setup`/`python doctor` and
the readiness receipt; `BHASH_PYTHON` explicitly selects a trusted interpreter.
See the [Python deployment instructions](python-interop.en.md#native-execution).

Parity concerns the documented Bhash contracts for standalone desktop
applications. Notebook inline charts need a Jupyter display host. Android and
embedded C ABI libraries have separate capability and owning-thread contracts;
Python calls remain unavailable in embedded native libraries. OS APIs, database
providers, filesystem behavior and host architecture requirements remain explicit
deployment constraints. The native internal runtime ABI is versioned, rather
than a promise that arbitrary compiler/runtime object files can be mixed.

## Gates for changes and releases

- [Desktop Python parity](../.github/workflows/native-python-parity.yml) runs
  the shared positive and negative wrapper fixtures on all three hosts, plus
  native Excel and chart export.
- [Decimal parity](../.github/workflows/decimal-parity.yml) checks all three
  desktop targets on all three hosts.
- [Native Linux](../.github/workflows/native.yml),
  [Windows](../.github/workflows/windows-native.yml) and
  [macOS](../.github/workflows/native-macos.yml) retain their runtime, deployment,
  debugger and provider checks. The full macOS suite remains scheduled/manual;
  the focused parity matrices run for relevant pull requests.
- `scripts/build_examples.py --target native --require-native` requires every
  example application to compile. `BH9001` is a failure, never an allowed skip.
- The release consumer matrix installs verified SDKs and runs the public Python
  examples with the exact JAR shipped in the standalone, VSIX, wheel and container
  packages. Book/API review and documentation exports accompany the compiler release.

These gates preserve the supported contracts as implementation changes. They do
not establish correctness for every possible input or erase target-specific host
capabilities. New gaps should gain a shared regression case before being fixed.
