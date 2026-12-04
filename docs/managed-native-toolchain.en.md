<a id="प्रबंधित-नेटिव-टूलचेन-managed-native-toolchain"></a>

# Managed native toolchain

[हिन्दी संस्करण](managed-native-toolchain.md)

For managed SDKs, setup and distribution on Windows 10+ x64, see [Windows native support](native-windows.en.md). The sysroot/glibc details below apply to the Linux SDK.

This initial milestone prepared native support for VS Code without changing the extension UI at that stage. Compiler commands `compile --target native`, `run --target native`, `native doctor`, `native inspect` and `native package` can discover a user-local managed installation. Subsequent extension delivery is documented below.

<a id="आवश्यकता-और-दायरा-requirements-and-scope"></a>

## Requirements and scope

The managed bundle needs **Linux x86-64, host glibc 2.35+ and Java 17+**. On Windows, use VS Code/terminal inside an Ubuntu 22.04+ WSL workspace for this Linux bundle. The consumer machine needs neither LLVM, GCC, binutils, C development headers nor administrator/root access. Java remains necessary for the Bhash compiler/language server; generated executables need neither Java nor LLVM. This bundle is for Linux. [Windows x64](native-windows.en.md) and [macOS Apple Silicon](native-macos.en.md) have separate managed SDKs; macOS also needs Apple Command Line Tools. Linux ARM and musl remain unsupported. Compatible system toolchains remain an option on Linux with older glibc.

The bundle contains matching LLVM 18 clang/opt, the LLD linker, llvm-readelf, their private runtime libraries, Clang resource files and a sysroot containing glibc/GCC/Linux headers and startup/link libraries. LLVM libraries alone are insufficient. Tools' private libraries enter `LD_LIBRARY_PATH` only for their child process; generated applications gain no LLVM dependency. Managed clang clears system include/library override variables and uses its own sysroot.

<a id="स्थापना-installation"></a>

## Installation

The initial milestone's tested bundle and matching sources are produced in the **Bhash managed native toolchain** CI artifact. That initial artifact was not an automatic public toolchain release/catalog; the permanent published SDK and subsequent extension installation are described below. Downloading the CI artifact provides the compiler JAR, binary ZIP and its `.sha256` file. Compare SHA-256 through trusted release/build output.

```sh
java -jar bhash-compiler.jar native toolchain install \
  --archive bhash-linux-x86_64-llvm18-v1-jammy.zip --sha256 <trusted-64-digit-sha256>
java -jar bhash-compiler.jar native toolchain status --json
java -jar bhash-compiler.jar native toolchain verify
java -jar bhash-compiler.jar native doctor --json
java -jar bhash-compiler.jar compile hello.bhash --target native -o hello
java -jar bhash-compiler.jar run hello.bhash --target native
```

For a hosted release asset:

```sh
java -jar bhash-compiler.jar native toolchain install \
  --url https://your-publisher.example/releases/toolchain.zip --sha256 <trusted-64-digit-sha256>
```

This URL is illustrative, not an available Bhash download endpoint. The installer follows at most five HTTPS redirects and rejects HTTP downgrades, credentials and fragments. TLS certificate verification stays enabled. Download size/time and ZIP extraction limits apply. Use `--archive` for offline installation. Once installed, build/run/package do not download a toolchain.

<a id="cache-और-चयन-cache-and-selection"></a>

## Cache and selection

The default cache is `$XDG_CACHE_HOME/bhash/toolchains` or `~/.cache/bhash/toolchains`. `BHASH_TOOLCHAIN_HOME` selects an absolute private cache directory. The extension can supply its storage path; this setting does not install packages in system directories.

| Option | Behavior |
| --- | --- |
| `BHASH_NATIVE_TOOLCHAIN=auto` (default) | Installed managed toolchain, otherwise system tools. |
| `BHASH_NATIVE_TOOLCHAIN=managed` | Require a managed installation; clearly report missing/corrupt installations. |
| `BHASH_NATIVE_TOOLCHAIN=system` | Previous system clang-18/opt-18 workflow. |
| `BHASH_CLANG`, `BHASH_LLVM_OPT`, `BHASH_READELF` | Explicit overrides select system tools in auto mode; managed mode reports ambiguity. |

Auto mode does not silently fall back to system tools for a corrupt managed installation. `native toolchain verify` checks the complete file inventory/hashes/permissions. Doctor checks tool versions/targets and real C17 compilation/linking. Ordinary builds do not rehash the entire large SDK; they check the manifest receipt and actual tool versions. The cache must be user-owned; checksums are neither publisher signatures nor a security boundary against other local users.

<a id="अखंडता-और-recovery-integrity-and-recovery"></a>

## Integrity and recovery

After checking archive SHA-256, the installer extracts files into a temporary directory. It rejects absolute paths, traversal, reserved/duplicate files, missing/extra files, wrong targets and mismatched file hashes. ZIP symlinks are not created. Once every file is verified, doctor runs against the candidate toolchain. Only after success does installation use a new directory and atomically replace `active.json`.

Failed download, extraction or doctor leaves the old active pointer unchanged. Reinstalling the same trusted archive can recover a corrupt cache. Old installation directories remain so running builds are unaffected; this milestone includes no automatic garbage collection/uninstall. Remove unused directories only when no build is using them.

`BH9110` identifies installation/cache/integrity errors. `BH9111` identifies host glibc too old for managed tools. Existing LLVM/system diagnostics `BH9101`–`BH9108` also apply.

<a id="bundle-निर्माण-और-licenses-building-and-redistribution"></a>

## Building and redistribution

```sh
docker build -f scripts/native-toolchain.Dockerfile -t bhash-toolchain-builder .
mkdir -p target/managed-toolchain
docker run --rm -v "$PWD/target/managed-toolchain:/out" bhash-toolchain-builder
```

The builder resolves dependencies from Ubuntu package snapshot `20261001T000000Z`, records package/source versions and hashes every copied file. clang/opt LLVM patch versions must match. ZIP ordering, permissions metadata and timestamps are fixed; the builder archives the same payload twice and compares hashes. This does not claim byte-for-byte reproducibility of the entire Docker image. Bundle byte identity is pinned through the verified artifact SHA.

The binary ZIP is accompanied by **matching `-sources.zip`** and checksum files. The source archive contains corresponding upstream/Ubuntu sources for bundled third-party package versions. `licenses/`, `packages.json` and `sources.json` retain notices and the source-archive digest. Public release/extension distribution must make both archives and notices available together; Bhash's Apache license does not replace third-party licenses. Source archives are unnecessary for installation/runtime. CI artifacts are temporary; permanent release assets must be published before production extension delivery.

<a id="clean-machine-सत्यापन-clean-machine-validation"></a>

## Clean-machine validation

CI installs only the Java runtime in the Ubuntu consumer image, runs a non-root user and disables container networking. It first asserts that system clang/opt/GCC/ld/readelf and C headers/development packages are absent. It then installs the archive and checks native build/run/package, inspection, real text/objects/generics/records/JSON/bytes/files/math/exceptions programs and forced-GC cleanup. It also checks identical debug-executable bytes across different cache paths and preservation of the old active pointer after failed installation.

See [native releases](native-releases.en.md) for executable distribution.

<a id="स्थायी-sdk-वितरण-और-vs-code-permanent-sdk-distribution-and-vs-code"></a>

## Permanent SDK distribution and VS Code

The tested Linux SDK is published as [native-sdk-1.1.0](https://github.com/bhashitva/bhash/releases/tag/native-sdk-1.1.0).
The binary archive SHA-256 is `52e8a1c7bd1b71082c0c9d7364776a53f5d7a3b8b87d6501f1cf0894ed09e844`.
The corresponding source archive SHA-256 is `5b6c13538b4748b21182ec71d2165a1fcac089370efa987f56295d37991d8627`.
Both archives and checksum sidecars are Release assets; ordinary repository files
hold the build scripts, notices, and trusted extension catalog. Keep binary and
corresponding sources together; do not overwrite a published SDK version.
The binary archive exceeds GitHub's ordinary 100 MiB file limit and the sources
are larger still, so these downloads belong in Releases rather than Git history.
No VPS hosting is needed.



VS Code extension 0.5.2 offers Native build/run and automatic setup on Linux
x86-64/glibc 2.35+ extension hosts, including WSL Ubuntu 22.04+. It delegates
installation to this same verified, atomic CLI installer and shares its cache.
Task resolution and opening a workspace do not download tools. Java 17+ remains
required for compilation; applications run without Java or LLVM.
See the [extension guide](../editors/vscode/README.md#native-on-windows-linux-and-wsl).



The pinned publication workflow records the successful SDK build run and expected
hashes. For a new SDK release, update its tested artifact provenance, hashes and
tag together with the extension catalog. Publishing refuses to overwrite assets.
CI tests the shipped launcher in an unprivileged Java/Node-only Linux container,
first installing from the permanent HTTPS asset and then building/running with
network access disabled. The Linux VS Code host suite also executes a configured
Native task and its generated executable. WSL uses that Linux workspace extension;
these CI checks do not claim to launch a Windows WSL distribution.



<a id="ubuntu-2204-और-wsl-संगतता-ubuntu-2204--wsl-compatibility"></a>

## Ubuntu 22.04 / WSL compatibility

The replacement SDK is built on Ubuntu 22.04 (Jammy), with glibc 2.35 and GCC 11
headers/startup files from the pinned Ubuntu snapshot. LLVM 18.1.8 comes from
the official LLVM Jammy repository, with the complete Debian package version
(including its epoch) pinned and its repository signature verified using the
published LLVM signing-key fingerprint. Every host-side ELF in `libexec/` and
`lib/` is inspected for GLIBC symbol versions above 2.35 before packaging.



The toolchain format ID remains `bhash-linux-x86_64-llvm18-v1`; this identifies
the compatible layout and LLVM major version, not the archive contents. The new
release uses distinct `-jammy.zip` / `-jammy-sources.zip` asset names and a new
archive hash. Existing cache installations migrate through the same atomic,
checksum-pinned installer. The original SDK 1.0.0 archives remain available and
continue to require glibc 2.39. Changing an extension preflight check cannot make
those original binaries compatible with an older host.



Clean-consumer and extension CI cover both Ubuntu 22.04 and 24.04. Source archives
include the exact LLVM and Ubuntu sources recorded for the new payload. The host
uses its own glibc/loader; the SDK does not replace or upgrade system libraries.



The LLVM Jammy package records compiler command lines in DWARF producer strings
by default. The managed clang wrapper disables command-line recording while
retaining source/line debug information and path-prefix mappings. This prevents
private SDK cache paths and temporary build directories from changing executable
bytes after relocation. CI compares complete debug executables across an ASCII
cache and a cache containing spaces and Hindi characters.
