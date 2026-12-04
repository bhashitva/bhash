<a id="मूल-मशीन-निदान-और-स्रोत-डिबगिंग-native-diagnostics-and-source-debugging"></a>

# Native diagnostics and source debugging

[हिन्दी संस्करण](native-diagnostics.md)

Linux x86-64 / LLVM 18 executables now print a stack trace for uncaught Bhash exceptions, with function names and original `.bhash` file/line/column. This requires neither JVM/.NET, a debugger nor debug symbols. Caught exceptions retain existing behavior; the trace is printed to stderr only for uncaught failures.

<a id="अपवाद-स्टैक-exception-stack"></a>

## Exception stack

The [example](../examples/native/diagnostics.bhash) propagates a division failure through a virtual interface call, a generic function and allocating `अंततः`. It deliberately exits 1 and prints `साफ😀` to stdout. Trace names from inner to outer are `भाग`, `गणक.लो`, `परत`, `मुख्य`. The first stderr line retains the existing `भाष: file:line:column: message` format; subsequent lines use `  में नाम (file:line:column)`.

- The trace is captured on the **first throw**, not exception construction. Later throws/rethrows of the same exception retain the original stack, including cached class-initialization failures.
- If `अंततः` throws a new exception, it gets its own stack.
- Constructor and class-initialization frames have meaningful names. Generated factory, try/catch/finally callback and runtime helper names are absent from the user-facing trace.
- Original Hindi declaration names and source locations survive package lowering and generic specialization. Overloads/specializations may share a source name; declaration/call-site locations distinguish them.
- The nearest **256 frames** are retained; greater depth produces an explicit truncation line. This is exception tracing; the milestone does not add a portable crash reporter for native signals, stack overflow or fatal allocation failures.

<a id="डिबग-निर्माण-debug-build"></a>

## Debug build

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/debugging.bhash --target native --debug -o build/debugging
# run भी --debug स्वीकार करता है:
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/native/debugging.bhash --target native --debug
```

`--debug` is exclusive to the native target. It emits LLVM DWARF metadata, original source files, Hindi function/variable names, scalar parameter/local descriptions and unoptimized code. Functions and protected callbacks are noinline/optnone; normal builds remain optimized and still provide exception traces. Debug information remains in the executable after the compiler removes temporary IR. Original source files must be available for source listings.

<a id="स्रोत-स्तर-पर-चलाना-source-level-debugging"></a>

## Source-level debugging

```text
gdb build/debugging
(gdb) set pagination off
(gdb) skip -rfu ^bh_
(gdb) break debugging.bhash:4
(gdb) run
(gdb) info args
(gdb) info locals
(gdb) next
(gdb) finish
(gdb) backtrace
(gdb) continue
```

At this breakpoint, `मूल = 21` and `उत्तर = 42` appear. Use `step`, `next` and `finish` to enter a call, advance to the next source line and return to the caller. `skip` avoids unnecessary stepping through runtime helpers. Debugger expression parsing for Hindi names can vary; `info locals`/`info args` show names and values without entering an expression.

If the source tree has moved, use GDB's `set substitute-path OLD NEW`. Debug metadata stores source paths; source files are not embedded in the executable.

Named scalar parameters/locals and reference slots are available in DWARF. Windows/Linux/WSL VS Code integration adds read-only text previews, pretty-printers for object fields, collections and boxing, and bounded Bhash Watch expressions; see [native VS Code debugging](native-vscode-debug.en.md) for setup, Watch examples, limits and forced-GC validation. Function calls, assignments and reference editing are unsupported. Generated protected callbacks may appear as artificial helper frames in a machine backtrace; VS Code displays their Bhash labels. Lexically shadowed locals currently appear at function/helper scope.

<a id="स्मृति-अनुबंध-memory-contract"></a>

## Memory contract

Logical frame records live on the native stack and hold only compiler-owned immortal name/location text. Protected C boundaries restore this chain before unwinding. The exception's immutable snapshot is on the managed heap, traced through a precise reference in the exception header; caught/stored exceptions keep snapshots alive. Snapshot entries are precise text references (usually compiler-owned immortal text); dynamic location text is also traced. Arbitrary native stack memory is not scanned. Before capture allocation, the pending exception becomes a global root and is reloaded after allocation. The location argument to capture is also rooted during allocation.

Internal ABI **v14** adds a header reference and trace-frame calls. Payload exception fields and user layouts do not change. Future relocation/generations must update/barrier the header reference like payload reference slots. Rebuild native source with the matching bundled runtime.

<a id="जाँच-validation"></a>

## Validation

C runtime tests check forced-GC retention, first-stack preservation, rethrow, 300-level recursion, 256-frame truncation and shutdown cleanup. Native program tests check virtual/generic calls, finally replacement and source names. Linux CI runs sanitizers, LLVM verification and actual GDB breakpoint/step/next/finish and named-variable checks in `scripts/test_native_debugger.py`; the transcript is at `target/native-debugger/gdb.log`.
