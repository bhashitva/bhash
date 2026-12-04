<a id="vs-code-में-मूल-मशीन-डिबगिंग-native-debugging"></a>

# Native debugging in VS Code

[हिन्दी संस्करण](native-vscode-debug.md)

Set source breakpoints in Bhash programs on Windows x64, Linux x86-64 and WSL, enter functions (Step Into), advance to the next line (Step Over), return to the caller (Step Out), and inspect Hindi call stacks and variables. Generated applications need neither JVM nor .NET. The compiler still needs Java 17+. Native macOS build/run remains available; macOS editor debugging is not included yet.

<a id="तैयारी-setup"></a>

## Setup

1. Install the Bhash extension and Java 17+ on the Windows/Linux/WSL host where the folder is open.
2. Install Microsoft's **C/C++** extension (`ms-vscode.cpptools`) on that host. Its GDB adapter is used; a C/C++ compiler installation is unnecessary.
3. On Windows x64, leave `bhash.native.gdbPath` empty. The first debug launch automatically downloads pinned GDB and Python runtimes to a separate user cache and verifies SHA-256. Separate MSYS2, Python, WSL, Visual Studio or C development tools are unnecessary. Linux/WSL requires GDB 12+ with Python 3 support: on Ubuntu, use `sudo apt install gdb`. To choose your own debugger, set its absolute executable path in `bhash.native.gdbPath`.
4. In WSL, use **WSL: Open Folder in WSL**. Use Linux paths instead of Windows `C:\...` Java/GDB paths. Trust the folder.

The extension checks GDB/Python first, then uses ordinary managed SDK setup to build with `--target native --debug`; separate LLVM/C development packages are unnecessary. System toolchain mode works as with ordinary builds. Downloads/compilation occur on debug launch, not when opening the editor. The progress notification can cancel setup/build.

<a id="पहला-सत्र-first-session"></a>

## First session

Open [debug-inspection.bhash](../examples/native/debug-inspection.bhash). Click the left gutter at executable lines containing `DEBUG_BEFORE` and `DEBUG_AFTER`, or place the cursor on a line and press **F9**. This ordinary editor feature is enabled for Bhash files starting in 0.8.1. If breakpoints cannot be set in 0.8.0, update; as a temporary workaround, enable **Debug: Allow Breakpoints Everywhere** in workspace Settings. This setting is unnecessary in 0.8.1. Run **Bhash: Debug Native** from the Command Palette. Opening a source file inside a project builds the nearest `bhash.project`. Dirty Bhash project buffers are saved first; invalid source or a cancelled build does not launch an old executable.

Open Call Stack and Variables in Run and Debug. F11 enters a function, F10 advances a line, Shift+F11 returns to the caller, and F5 continues to the next breakpoint. Pause and Stop are ordinary VS Code debugger controls. Console input/output uses the integrated terminal. `stopAtEntry` may show a compiler-generated entry frame; set a breakpoint on an executable source line to stop directly in Bhash code.

A persistent `.vscode/launch.json` configuration is also supported:

```json
{
  "version": "0.2.0",
  "configurations": [{
    "type": "cppdbg",
    "request": "launch",
    "name": "Bhash: Native",
    "bhashNative": true,
    "bhashInput": "${workspaceFolder}/bhash.project",
    "program": "${workspaceFolder}/.bhash/debug/program",
    "cwd": "${workspaceFolder}",
    "stopAtEntry": false,
    "args": [],
    "environment": [
      {"name": "BHASH_GC_STRESS", "value": "1"},
      {"name": "BHASH_GC_STATS", "value": "1"}
    ]
  }]
}
```

`program` is a placeholder for the C/C++ configuration schema. With `bhashNative: true`, the Bhash provider replaces it with each launch's new temporary executable; it need not write a file at this path or overwrite an existing application. For a source file, set `bhashInput` to its path. The VS Code/GDB adapter handles arguments, environment, working directory and breakpoints. C/C++ configurations without `bhashNative` are unchanged. Session temporary build files are removed when the session ends.

<a id="मान-देखना-variable-inspection"></a>

## Variable inspection

- Scalars: signed integers, bytes, booleans and binary64 decimals appear in GDB's format; integer display usually uses ASCII digits.
- Text: UTF-8 Hindi/emoji and embedded NUL appear in safe previews. Previews are limited to the first 1,024 encoded bytes; longer text ends with `…`.
- Objects/records: dynamic class names, original Hindi field names and expandable field values. Inherited fields are included; duplicate field names show their layout offset. Null is `रिक्त`. Lazy expansion permits cycle inspection.
- Arrays/lists: size and indexed elements; maps: key/value pairs in insertion order; packed byte buffers: byte values. Each expansion shows the first 100 entries.
- `सर्ववस्तु`: expand `मूल्य` inside boxed scalars/text; boxed object references appear as their actual object/collection.

Hindi names and original source locations come from DWARF. The call-stack filter hides runtime plumbing; protected Bhash callbacks retain `प्रयास/पकड़ो/अंततः` labels so their locals remain available. Breakpoints stop only on executable lines. For comments, blank lines or generated constructor paths, GDB may choose a nearby executable location. Display of same-name locals in different lexical scopes remains subject to existing compiler debug-scope limits.

Protected `प्रयास`/`पकड़ो`/`अंततः` bodies run in generated callbacks. Set source breakpoints inside them to inspect locals. Ordinary GDB stepping at a runtime boundary may execute the entire protected body. Exact lexical-scope reconstruction remains limited.

<a id="भाष-अभिव्यक्तियाँ-watch-expressions"></a>

## Bhash Watch expressions

Starting in 0.10.0 on Windows x64 and Linux/WSL, click **+** in **Watch** and enter a Bhash expression. Stop at a source breakpoint first. At the example's `DEBUG_BEFORE` or `DEBUG_AFTER` stop, try:

| Expression | Meaning / result |
| --- | --- |
| `वस्तु.अंक + अंक[१]` | Add a member and list value: `84` |
| `शब्द["साझा"].विरासत` | Map lookup by text key, then an inherited field: `9` |
| `सरणी[१]` | Second element with zero-based indexing: `11` |
| `बफ़र[०] + १` | Add the first byte and an integer: `66` |
| `अभिलेखमान.व` | Immutable record field: `55` |
| `वस्तु.अगली` | Return a reference; expand to inspect fields |
| `रिक्तमान == रिक्त` | Null comparison: `true` |
| `भिन्न * २.०` | Decimal arithmetic: `7` |

Locals/parameters and their fields from the selected Call Stack frame are available. Watch/hover supports ASCII or Devanagari numbers, `सत्य`, `असत्य`, `रिक्त`, quoted text, parentheses, `+ - * / %`, comparisons, `! && ||`, bitwise operators and shifts. Integer wrap, division and shift-count rules match Bhash. Mixed integer/decimal arithmetic has no implicit conversion. `&&`/`||` short-circuit. Text equality compares the full value, including UTF-8/NUL, not the preview. Boxed values are not arithmetic operands without separate Bhash casts; inspect their value through variable expansion. Reference expression results are expandable too.

Function/method calls, assignments, object creation, casts/type tests, text concatenation, text indexing, static access and structural equality of separate record instances are not yet supported and produce explicit errors. Record keys in maps have the same limitation. Missing variables/keys, null dereferences and out-of-range indices display errors without throwing exceptions in the program.

Each evaluation is limited to 4096 UTF-8 bytes, 256 syntax nodes, 48 nesting levels, 1 MiB heap reads and at most 1000 entries for map lookup. Exceeding a limit produces an error. The target performs no function call, write or allocation. Each new stop rereads values; managed addresses are not cached between stops.

Linux/WSL Bhash sessions use type `bhash-native`; Windows uses `bhash-native-windows`. Existing `cppdbg` + `bhashNative: true` launches automatically select the correct bridge. Ordinary C/C++ session behavior is unchanged.

<a id="संग्रहकर्ता-सुरक्षा-gc-safety"></a>

## GC safety

Printers only read stopped-process memory. They call no inferior functions, allocate nothing in the target, run no collection, add/change no GC roots and write no reference slots. Mutable managed addresses are not cached between stops; after continue/step, GDB creates printers from fresh values. Only immutable executable schemas are cached, cleared on executable/exit events.

Automatic Watch evaluation uses the bundled parser; user expressions are sent to neither the GDB/C parser nor Python eval. Inferior function calls are disabled. Debug Console and conditional breakpoints still use advanced GDB/C syntax. Manual debugger commands can change the program. GDB code-memory writes remain enabled for software breakpoints.

Debug-only immutable schema version 1, runtime ABI 18 and retained reference typedefs identify field layouts. Normal release executables lack this schema. Allocation layout, collector policy, runtime fingerprint and application ownership contract are unchanged. A custom `bhash.compilerPath` needs a compiler containing this debug schema.

<a id="सत्यापन-validation"></a>

## Validation

`scripts/test_native_inspection.py` checks real GDB breakpoints, step/next/finish, Hindi names, text/NUL/emoji, cycles, arrays/lists/maps/buffers, boxing and null. Valid/invalid Watch expressions are checked repeatedly at both stops. Allocation/collection counters and exact root-slot snapshots must match before/after every inspection. There are 300 forced collections before the second stop; shutdown must report `live=0`. Prohibition of inferior calls is also checked.

`editors/vscode/test/debug-run.cjs` opens the packaged VSIX in a Hindi/quoted path, starts actual VS Code and Microsoft's GDB adapter, checks DAP breakpoints/step-in/next/step-out and Variables/Call Stack requests, then verifies forced-GC execution and per-session build cleanup. Dedicated CI runs on Ubuntu 22.04 and 24.04. Existing native runtime sanitizer tests remain the collector's memory-safety gates.

Debugger architecture: [VS Code debug configuration providers](https://code.visualstudio.com/api/references/vscode-api#DebugConfigurationProvider), [Microsoft GDB launch settings](https://code.visualstudio.com/docs/cpp/launch-json-reference), and [GDB Python printers](https://sourceware.org/gdb/current/onlinedocs/gdb.html/Pretty-Printing-API.html).

<a id="windows-पर-स्वतः-स्थापना-automatic-windows-setup"></a>

## Automatic Windows setup

Compiler SDK and debugger caches are separate. Build/run does not download the debugger. Debug launch sets up only after checking workspace trust and Microsoft's C/C++ extension. Both the GDB/Python archive and every installed file are SHA-256 verified; failed repair preserves the previous active installation. The next launch uses the offline cache. Cancelling setup does not launch a new application.

The default debugger cache is `%LOCALAPPDATA%\Bhash\debuggers`; with a custom compiler-toolchain cache location, it uses sibling `debuggers`. On CLI/remote hosts, set an absolute `BHASH_DEBUGGER_HOME` path. Leaving `bhash.native.gdbPath` empty selects the verified managed debugger, not an arbitrary gdb on PATH.

Check status and integrity from the CLI:

```powershell
java -jar bhash-compiler.jar native debugger status --json
java -jar bhash-compiler.jar native debugger verify --json
```

The GDB/Python package contains neither compiler nor C headers. It is built from MSYS2 Windows packages; licenses, package lock and corresponding source archives live in a separate GitHub debugger release. GDB's GPL licensing does not make applications dependent on JVM/.NET; generated Bhash applications retain their ordinary runtime contract. The Windows debugger uses PE/DWARF symbols; PDB/MSVC debugging is outside this integration.

Debugger Python ignores its environment and writes no bytecode cache. User/system GDB initialization and executable auto-load are disabled; only the bundled Bhash inspector is loaded explicitly. Watch keeps inferior function calls disabled. Existing Bhash-expression and protected-body stepping limits also apply on Windows.

GDB's process manifest enables UTF-8 for Hindi paths; Windows 10 version 1903+ is required. The manifest-patch script is in the corresponding-source archive. Debugger instructions and other upstream binaries are unchanged.

<a id="सुरक्षा-जाँच-के-दौरान-प्रतीक्षा-security-scan-startup-wait"></a>

## Security scan startup wait

In 0.9.1, the ordinary GDB startup limit is five minutes. Norton or another security product may pause `gdb.exe` during its first scan. The progress notification can cancel launch during this time. For a longer wait, increase `bhash.native.debuggerStartupTimeoutSeconds` in Settings up to 600. This applies to both installer and preflight; it changes neither antivirus approval nor file-checksum verification.

Retry launch after the security scan completes. If a file is actually blocked or quarantined, increasing the timeout does not change that decision. Norton's official false-positive review route is [Submit a file or URL for review](https://support.norton.com/sp/en/us/home/current/solutions/kb20090410134005EN).

<a id="windows-में-टर्मिनल-चयन-terminal-selection"></a>

## Windows terminal selection

Starting in 0.9.2, the extension creates its own integrated terminal for Windows native debugging. Microsoft's C/C++ `WindowsDebugLauncher.exe` runs directly inside it, so the Windows debugger starts on the correct host even when the default terminal is WSL, Git Bash or PowerShell. Neither `terminal.integrated.defaultProfile.windows` nor `automationProfile.windows` needs changing. The extension neither writes nor temporarily modifies those settings. Existing `cppdbg` + `bhashNative: true` launch configurations automatically use Bhash's Windows adapter bridge; ordinary C/C++ sessions are unaffected. View application output and enter input for `पाठपढ़ो()`/`पढ़ो()` in the terminal. Windows displays session type `bhash-native-windows`; actual breakpoints, stepping and inspection still use Microsoft's GDB adapter. A WSL window uses the Linux extension host and its GDB.
