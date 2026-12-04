<a id="windows-x64-मूल-मशीन-संकलन-native-compilation"></a>

# Windows x64 native compilation

[हिन्दी संस्करण](native-windows.md)

<a id="लक्ष्य-और-निर्णय-target-and-decisions"></a>

## Target and decisions

On Windows 10 and later x64 Windows, Bhash can now build `.exe` files directly. The compiler needs Java 17+; generated applications need neither JVM, .NET, LLVM, WSL nor Visual Studio. Linux/WSL support continues. macOS, ARM and cross-compilation were not part of this milestone.

- The target is `x86_64-w64-windows-gnu`. The SDK uses official LLVM-MinGW `20240619`, LLVM `18.1.8` and Windows UCRT. It does not repackage the Microsoft SDK.
- Windows uses the LLP64 C data model: `long` may be 32-bit. Runtime interfaces use fixed-width `int64_t`, `uint64_t` and 64-bit pointers. The Windows target selects the LLVM/C calling convention; the Linux calling convention is not imposed.
- The precise, stop-the-world, nonmoving collector and root contracts are unchanged. References, static roots, exception traces and nested collections are tested under allocation stress.
- Exception boundaries use C `setjmp`/`longjmp`. Returning from a protected callback restores roots, resource cleanups and Bhash trace frames. LLVM generates Windows unwind information; the Linux unwind implementation is not copied.
- The Windows SDK has no separate `opt`. LLVM IR compilation runs Clang's `-Xclang -llvm-verify-each` verifier. Existing Linux `opt` verification is retained too.

<a id="स्वतः-स्थापना-automatic-setup"></a>

## Automatic setup

Select Native in VS Code and Build or Run. On first use, the extension downloads the Windows SDK's permanent GitHub Release asset and verifies its pinned SHA-256 and every file hash. Tools live in the user cache `%LOCALAPPDATA%\Bhash\toolchains`. Administrator access, PATH changes and separate C development packages are unnecessary. A WSL workspace selects the Linux SDK. Failed repair preserves the previously active SDK.

Offline installation is also available from the CLI:

```powershell
java -jar bhash-compiler.jar native toolchain install --archive bhash-windows-x86_64-llvm18-v1.zip --sha256 b0d5934ea134e500ff598f737c40b3076400e85e5760a22bfcc28f7aaf321f3f
java -jar bhash-compiler.jar native doctor --json
java -jar bhash-compiler.jar compile hello.bhash --target native
.\hello-native.exe
java -jar bhash-compiler.jar run hello.bhash --target native
```

`BHASH_TOOLCHAIN_HOME` or VS Code `bhash.native.toolchainHome` can change the cache. System mode needs a matching LLVM-MinGW 18/UCRT toolchain. An MSVC-targeting `clang` alone is insufficient; doctor reports a target mismatch. `BHASH_CLANG` and `BHASH_READELF` can select compiler and `llvm-readobj.exe` paths in system mode. Mixing tool overrides with managed mode is forbidden.

The VS Code launcher sends compiler arguments in a UTF-8 JSON/ASCII envelope. This prevents Windows Java launcher's ANSI code-page conversion from changing Hindi paths. The compiler JAR is launched by relative name from its directory, preserving the application's original working directory. Windows regional settings need no changes. Windows cache directory names include a short checksum prefix and unique ID to keep executable paths short; receipts and verification retain the full SHA-256.

<a id="पाठ-और-फ़ाइलें-text-and-files"></a>

## Text and files

Bhash text remains UTF-8. Windows console input/output uses the UTF-8 code page; redirected streams use binary mode to preserve bytes and LF line endings. `पाठपढ़ो()` also accepts CRLF input. At the OS boundary, Unicode file paths are converted to UTF-16 and passed to `_wfopen`/Windows wide APIs. File contents remain UTF-8 or the requested binary bytes. Temporary path buffers are freed before raising exceptions.

<a id="वितरण-और-जाँच-distribution-and-validation"></a>

## Distribution and validation

```powershell
java -jar bhash-compiler.jar native inspect hello-native.exe --json --require-runtime-match
java -jar bhash-compiler.jar native package hello.bhash -o hello.zip --name hello --version 1.0 --source-root .
```

Windows packages are deterministic ZIPs; Linux packages remain `.tar.gz`. ZIPs include the `.exe`, manifest, hashes, Bhash licenses and MinGW runtime notices. `--max-glibc` is exclusive to Linux. MinGW runtime notices are also embedded in the executable and available through `--bhash-licenses`.

The inspector reads the PE32+ x64 console executable, Windows/UCRT imports, Bhash metadata and runtime fingerprints without executing the input program. Release binaries with JVM/.NET, LLVM or MinGW private DLL dependencies are rejected. SDK tools' private DLLs remain inside the SDK; generated applications do not depend on them.

The PE timestamp is removed, build/source paths are mapped and command-line paths are omitted from the debug producer. `--debug` retains Windows GNU/DWARF symbols. On Windows 10 version 1903+, VS Code extension 0.9.0 provides [Windows native debugging](native-vscode-debug.en.md) with source breakpoints, stepping and read-only variable inspection. GDB/Python install automatically in a separate verified cache. PDB/MSVC debugger delivery is not included yet.

CI builds the SDK twice using pinned Python 3.11.9 and compares the catalog SHA. Windows JVM/CLR/native conformance tests, standalone C runtime tests and forced-GC examples run. A separate Windows Server Core container asserts the absence of WSL, LLVM, Visual Studio and C development headers, then checks SDK setup, build/run, Unicode paths/input, offline cache reuse and failed-install rollback. A third container runs the generated `.exe` without mounting Java/.NET/Node/SDK.

Builder: `python scripts/build_windows_toolchain.py upstream.zip target/windows-sdk`. The upstream binary archive is first verified against the pinned SHA; redistribution preserves LLVM and MinGW license notices. SDK provenance records upstream download and source locations. Changing the toolchain version requires a new immutable asset and catalog hash.
