<a id="नेटिव-निर्माण-और-वितरण-native-builds-and-distribution"></a>

# Native builds and distribution

[हिन्दी संस्करण](native-releases.md)

Python-enabled applications (compiler 0.33.0+) additionally need a trusted CPython
interpreter and their declared Python packages. A native archive embeds the worker,
not CPython or a virtual environment. Configure the destination environment as
described in [native Python deployment](python-interop.en.md#native-execution).
`check-host.sh` checks the OS/ABI prerequisites; it does not install or validate Python wheels.

Bhash native targets are Linux x86-64 + glibc, [Windows x64 + UCRT](native-windows.en.md), and [macOS 14+ Apple Silicon ARM64](native-macos.en.md). This page explains the Linux release workflow. The compiler needs Java 17+ and matching LLVM 18 tools; generated applications need neither Java, .NET nor LLVM. macOS builds require local Apple Command Line Tools.

<a id="स्थापना-की-जाँच-toolchain-doctor"></a>

## Toolchain doctor

On Ubuntu 24.04:

```sh
sudo apt-get update
sudo apt-get install clang-18 llvm-18 build-essential binutils
mvn --batch-mode --no-transfer-progress package
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native doctor
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native doctor --json
```

Doctor checks host/target, the full `18.x.y` versions of clang and opt, runtime ABI, linker, glibc and C17 headers/math-library linking. Both LLVM tools must match even at patch level. If needed, set executable names or full paths in `BHASH_CLANG`, `BHASH_LLVM_OPT` and `BHASH_READELF`. Relative paths resolve from the compiler's temporary working directory; use absolute paths to select a particular installation. Doctor does not run the program.

| Code | Meaning / next step |
| --- | --- |
| BH9101 | Unsupported host; use Linux x86-64. |
| BH9102 | Tool missing/cannot run; check installation and executable path. |
| BH9103 | Wrong LLVM version or different clang/opt versions; select one installation. |
| BH9104 | clang target is not Linux x86-64 glibc. |
| BH9105 | C headers/system linker/math-library probe failed; check build-essential/libc development files. |
| BH9106 | Incompatible executable, dependencies, metadata or glibc limit. |
| BH9108 | Wrong ABI in the compiler's bundled runtime; rebuild/reinstall the compiler. |

<a id="दोहराने-योग्य-निर्माण-reproducible-builds"></a>

## Reproducible builds

```sh
export SOURCE_DATE_EPOCH=1700000000
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/hello.bhash \
  --target native --source-root "$PWD" -o target/hello
```

`--source-root` names all loaded source files `/bhash/source/<relative-path>`. Runtime stack traces and optional DWARF use these stable names. Sources outside the root, including sources reached through escaping symlinks, are rejected; choose a common root containing all sources for such dependencies. Pin dependencies in the lockfile and run `deps verify` before release. This flag is optional for ordinary compile/run; `native package` applies it automatically using the project root.

The compiler's temporary paths become `/bhash/build`. The CPU baseline is `x86-64`; build-host-specific instructions are not selected automatically. The ELF build ID is a deterministic SHA-1 linker ID, not an integrity/security signature. The compiler JAR's archive timestamp is fixed in the POM; package timestamps come from `SOURCE_DATE_EPOCH` (default `0`, allowed 0..8589934591).

**Limit:** identical bytes are the goal with the same source, compiler JAR, JDK, LLVM patch, linker, glibc/sysroot and flags. Identical bytes across different toolchains/sysroots are not promised. For releases, pin the builder container by immutable image digest and dependency/tool package versions. Current CI uses an Ubuntu 24.04 integration builder; this does not automatically make it hermetic or its package repository permanently identical. Downloading mutable latest packages and changing only the timestamp is insufficient.

CI checks byte-for-byte equality of release/debug executables and archives built in different workspace paths, including spaces and Hindi.

<a id="runtime-संगतता-compatibility-inspection"></a>

## Compatibility inspection

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native inspect target/hello --json
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native inspect target/hello --require-runtime-match
./target/hello --bhash-build-info
```

The inspector uses `readelf` to read the ELF header, loader, dynamic libraries, GLIBC symbol requirements and `.bhash.build` section. It runs neither the input executable nor `ldd`. `--bhash-build-info` is an option of the executable itself: it emits JSON provenance without running the user's main program.

Metadata includes format/target, internal ABI **18**, runtime C/header SHA-256, compiler version/JAR SHA-256, LLVM patch, linker, build glibc and debug/release mode. The C runtime is embedded; a separate shared Bhash runtime installation is unnecessary. The `bh_runtime_abi_v18` link guard prevents mismatched compiler/runtime versions at link time. When the ABI changes, rebuild old executables instead of inspecting/packaging them with the current compiler.

Allowed system dependencies are libc, libm, libgcc_s, libpthread, libdl and librt. Distribution rejects sanitizer builds, embedded RPATH/RUNPATH and unfamiliar GLIBC version extensions; inspection does not guess a minimum version. Runtime fingerprint differences are reported in ordinary inspection and rejected by `--require-runtime-match` and packaging. Metadata/checksums establish provenance, not publisher authentication; they are not digital signatures. The inspector checks loader/dependencies/ABI, not arbitrary-program safety or compatibility with every Linux kernel.

<a id="वितरण-पैकेज-distribution-package"></a>

## Distribution package

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native package examples/native/hello.bhash \
  --name hello --version 1.0.0 -o target/hello-1.0.0-linux-x86_64.tar.gz
# किसी project के लिए: native package ./my-app ...
# Debug archive: ऊपर के command में --debug जोड़ें।
```

Before creating the archive, the executable's static compatibility and bundled-runtime fingerprints are checked. `--max-glibc` defaults to `2.39`. A build fails if it requires a newer glibc; for older Linux, build in an appropriate older sysroot/builder and select a suitable limit. This option does not change the executable's actual dependencies.

Distribution names/versions contain 1–32 ASCII letters/digits/dot/dash/underscore; versions also allow `+`. These name the archive/binary; source identifiers and filenames may remain Hindi. The archive includes the executable, manifest, source/executable hashes, licenses, `SHA256SUMS`, `check-host.sh` and `run.sh`. Entry order, modes, uid/gid and timestamps are fixed. On success the CLI also prints the entire `.tar.gz` SHA-256. Failed builds/packages leave existing output unchanged. Compiler/package output cannot overwrite source files.

On the receiving Linux machine:

```sh
tar -xzf hello-1.0.0-linux-x86_64.tar.gz
cd hello-1.0.0-linux-x86_64
sha256sum -c SHA256SUMS
./check-host.sh
./run.sh
```

The launcher checks Linux/x86-64, the glibc loader and minimum glibc version, then runs the program with arguments. Java/.NET/LLVM are unnecessary. glibc remains a system dependency; the executable is not fully static. Compare the archive's top-level SHA-256 through a trusted channel; internal checksums detect corruption. Signing, automatic installers/updates, public binary releases, cross-compilation and a fully pinned builder image remain future work. CI archives are review/testing artifacts; they do not perform production deployment or automatic public releases.

For debug source paths:

```gdb
set substitute-path /bhash/source /absolute/path/to/source-root
```

Further debugger details are in [native diagnostics](native-diagnostics.en.md).

Managed Linux toolchains can provide these compiler/linker/header dependencies without system development packages. See [managed native toolchain](managed-native-toolchain.en.md).
