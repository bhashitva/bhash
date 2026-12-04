<a id="macos-apple-silicon-मूल-मशीन-संकलन-native-compilation"></a>

# macOS Apple Silicon native compilation

[हिन्दी संस्करण](native-macos.md)

<a id="लक्ष्य-और-आवश्यकताएँ-target-and-prerequisites"></a>

## Target and prerequisites

On Apple Silicon Macs running macOS 14 or later, Bhash directly builds ARM64 executables. The target is `arm64-apple-macosx14.0.0`. Intel Macs, x64 extension hosts under Rosetta, iOS and cross-compilation are outside this milestone. Use ARM64 VS Code and ARM64 Java 17+. The compiler needs Java; generated applications need neither JVM, .NET, LLVM nor Apple development tools. Applications link to macOS `libSystem`.

Install Apple's Command Line Tools once:

```sh
xcode-select --install
xcrun --sdk macosx --show-sdk-path
```

Complete Apple's installation and license prompts yourself. Full Xcode can also provide a suitable SDK. Bhash does not redistribute the Apple SDK, system headers or Apple linker in its downloads. Managed setup supplies only official LLVM 18.1.8 ARM64 tools, resource headers/libraries, licenses and provenance.

<a id="vs-code-और-cli-build-and-run"></a>

## VS Code and CLI (build and run)

In VS Code, select **Native** and Build or Run. The extension first checks the macOS version and Command Line Tools, then installs the Bhash LLVM SDK with a pinned SHA-256. The cache is `~/Library/Caches/Bhash/toolchains`. Later builds reuse that verified cache; `Bhash: Repair Native Tools` can repair it. `bhash.native.toolchainHome` or `BHASH_TOOLCHAIN_HOME` can change its location.

```sh
java -jar bhash-compiler.jar native doctor --json
java -jar bhash-compiler.jar compile hello.bhash --target native -o hello
./hello
java -jar bhash-compiler.jar run hello.bhash --target native
java -jar bhash-compiler.jar native inspect ./hello --json --require-runtime-match
```

For offline setup, use the ZIP from the [versioned SDK release](https://github.com/bhashitva/bhash/releases/tag/native-sdk-macos-1.0.0) and its published SHA-256:

```sh
java -jar bhash-compiler.jar native toolchain install \
  --archive bhash-macos-arm64-llvm18-v1.zip --sha256 c92917d04e8514ed497173326fafa138ba1b9767ac17a0f88b568d6b6ee3e22d
```

System mode (`BHASH_NATIVE_TOOLCHAIN=system`) requires matching LLVM 18 `clang-18`, `opt-18`, `llvm-readobj`, and `dsymutil` for debug builds. `BHASH_CLANG`, `BHASH_LLVM_OPT`, `BHASH_READELF` and `BHASH_DSYMUTIL` select their paths. Apple's Clang and LLVM 18 are different versions; `xcode-select --install` alone does not satisfy system mode's LLVM 18 requirement.

<a id="abi-और-स्मृति-प्रबंधन-runtime-contract"></a>

## ABI and memory management (runtime contract)

Existing native language features retain the same semantics on ARM64. Integers and references are 64-bit; runtime interfaces use fixed-width C types and LLVM's Darwin ARM64 calling convention. The precise, stop-the-world, nonmoving collector retains the same ABI and root contract. Static references, nested collections, text, boxing, exceptions and exception traces must remain safe under forced collection. `setjmp`/`longjmp` restore roots, resource cleanup and trace frames. JVM/CLR/native conformance tests and optimized/sanitized C runtime tests check these contracts.

<a id="वितरण-और-debugging-distribution-and-symbols"></a>

## Distribution and debugging (symbols)

```sh
java -jar bhash-compiler.jar native package hello.bhash \
  --name hello --version 1.0.0 -o hello-macos-arm64.tar.gz
tar -xzf hello-macos-arm64.tar.gz
cd hello-1.0.0-macos-arm64
shasum -a 256 -c SHA256SUMS
./run.sh
```

The archive contains the executable, manifest, source/runtime fingerprints, notices, host check and checksums. Static Mach-O inspection accepts the target, deployment minimum, runtime ABI and only the `/usr/lib/libSystem.B.dylib` dependency. Release distribution rejects sanitized binaries, embedded library search paths and incompatible targets. `--max-glibc` is exclusive to Linux. Reproducibility applies to identical compiler, LLVM and Apple SDK/linker inputs; identical bytes across different Apple SDK versions are not claimed.

`--debug` produces an adjacent `<executable>.dwarf` symbol file. Keep it with the executable. Debug packages place it at `symbols/<name>.dwarf`. For a direct debug build:

```sh
java -jar bhash-compiler.jar compile hello.bhash --target native --debug --source-root . -o hello
```

Supply symbols and source mapping in LLDB:

```text
target create ./hello
target symbols add ./hello.dwarf
settings set target.source-map /bhash/source /absolute/source/root
breakpoint set --file hello.bhash --line 1
run
```

Local executables and SDK tools are ad-hoc signed. This is neither Developer ID signing nor Apple notarization. For public downloads, distributors must separately use their Apple credentials and Apple's signing/notarization process. Bhash changes neither Gatekeeper settings nor quarantine protection. Checksums do not replace signatures.

Native/JVM/CLR conformance, forced GC and release/debug packaging have been checked on the minimum macOS 14. Following retirement of GitHub's macOS 14 runner, ongoing CI runs on macOS 15 and 26. SDK and linker come from the local Apple installation; byte-for-byte identical executables across different SDK versions are not claimed.

### macOS 26 sanitizer validation

The LLVM 18 AddressSanitizer runtime can [deadlock before `main()`](https://github.com/llvm/llvm-project/issues/200447) on macOS 26.4+. Ordinary Bhash applications do not link this sanitizer. macOS 26 CI requires both normal builds of the complete runtime suite using managed LLVM 18 and ASan/UBSan builds of the same suite using current Apple Clang (Xcode/Command Line Tools 26.4+). LLVM 18 sanitizer validation continues on macOS 15. Neither forced-GC nor sanitizer checks are skipped because of this issue.

All Bhash/JVM/CLR conformance cases on macOS 26 also run in production LLVM 18 mode, retaining forced-GC and live-root assertions. Those generated programs do not link the older LLVM ASan. Generated-program sanitizer coverage remains on macOS 14/15 and Linux.
