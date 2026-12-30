# Bhash (भाष) for Visual Studio Code

[हिन्दी संस्करण](README-hi.md)

Write Bhash on Windows, macOS, Linux, WSL, or a remote VS Code host. This extension
bundles the Bhash compiler and a Java language server. Source analysis stays on
the extension host; it does not send code to the public playground or execute
programs while you edit.

## What's new in 0.36.0

The extension bundles Bhash compiler 0.36.0. On Windows and Linux x86-64, use `--emit-hasm` with `compile --target native` in the terminal to write a Hindi assembly listing before linking. Labels, directives and comments use Devanagari. See the [command-line guide](https://github.com/bhashitva/bhash/blob/bhash-0.36.0/docs/cli.md).

## What's new in 0.34.0

The bundled compiler accepts hexadecimal integers such as `0xFFAD4567` and typed top-level constants. Use `निजी स्थिर` for file scope, `स्थिर` for package scope and `सार्वजनिक स्थिर` for exports.

## Security update in 0.33.1

Upgrade Bhash for VS Code to **0.33.1 or later**. Version 0.33.1 bundles
`semver` 7.8.6, which fixes a denial-of-service vulnerability in version range
parsing (CVE-2026-137201). This release bundles Bhash compiler 0.33.0.
[Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash) ·
[VSIX and SHA-256](https://github.com/bhashitva/bhash/releases/tag/vscode-0.33.1) ·
[Security advisory](https://github.com/advisories/GHSA-rfgr-cjwv-66j6)

<a id="hindi-documentation--हिन्दी-प्रलेखन"></a>

## Documentation

Version 0.32.0 includes the [Bhash AI Assistant](../../docs/ai-vscode.en.md):
Generate/Edit/Explain/Fix with typed or system-dictated text, VS Code model access,
compiler validation, diff preview, explicit Apply/Discard and single-step Undo.
Submitting a prompt sends the chosen file and diagnostics to the selected model;
ordinary compiler analysis stays local. Dedicated microphone recording is not included.

Version 0.32.0 includes [Python project workflows](../../docs/python-vscode.en.md):
setup/doctor for JVM, CLR and browser/Pyodide, a bundled wrapper generator,
automatic saved-file diagnostics and mapping/generated-source navigation. Opening
a project never installs Python packages; setup and generation are explicit commands.

- [Safer everyday programming](https://github.com/bhashitva/bhash/blob/main/tutorial/safer-everyday/README.en.md): constructor-assigned immutable fields, local/call inference, generic methods/constraints, **F2** rename and **Shift+F12** references. Review the editor preview before renaming; shadowing or dependency edits can cause rejection.
- [Null safety](https://github.com/bhashitva/bhash/blob/main/tutorial/null-safety/README.en.md): choose `nullSafety=strict`; `T?`, `?.`, `??` and flow diagnostics agree across compiler targets.
- [Programming in Bhash](https://github.com/bhashitva/bhash/blob/main/book/README.en.md): guided chapters, downloadable PDF and offline companion ZIP.
- [Standard-library API reference](https://github.com/bhashitva/bhash/blob/main/tutorial/standard-library/reference/README.en.md): types, constructors, methods, parameters, return values and examples.

The Command Palette commands **Bhash: Open Hindi Book** and **Bhash: Open Hindi API Reference** open the Hindi resources indicated by their names. Use each document's language switch for the other edition.

<a id="whats-new-in-0302--इस-रिलीज़-में"></a>

## What's new in 0.33.0

This package bundles compiler 0.33.0 with native desktop Python interoperability and consistent desktop decimal text. Select native for Python setup/doctor and compile the same typed wrapper projects for JVM, CLR or a native executable. See the [parity contract](../../docs/native-parity.en.md) and [download catalog](../../DOWNLOADS.md) for publication status.

## What's new in 0.32.0

Bhash AI Assistant previews compiler-checked edits before you apply them and supports one-step Undo. Python project commands set up environments, generate wrappers, and surface mapping diagnostics. The bundled compiler adds typed NumPy arrays and matrices, records, tuples, enums, and optional arguments. See [the Python guide](https://github.com/bhashitva/bhash/blob/main/docs/python-interop.en.md).

## What's new in 0.31.0

This release bundles compiler 0.31.0, which supports generated typed Python wrappers for JVM, .NET and browser/Pyodide, including keyword arguments and object operations. Download the generator and example projects separately in the [Python examples ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.31.0/bhash-python-examples-0.31.0.zip). See the [Python guide](https://github.com/bhashitva/bhash/blob/main/docs/python-interop.en.md) for trusted CPython setup, NumPy/pandas workflows, charts and browser limits. Existing security fixes and package search remain included.

## What's new in 0.30.2

This security update bundles patched `minimatch` 11.0.10 and includes Bhash compiler 0.30.1.

<a id="whats-new-in-0301--इस-रिलीज़-में"></a>

## What's new in 0.30.1

The Hindi library lookup uses **संहिता**. This release bundles Bhash compiler 0.30.1, which uses the same terminology in its diagnostics.

<a id="whats-new-in-0300--इस-रिलीज़-में"></a>

## What's new in 0.30.0

The bundled compiler adds package discovery, exact-version installation and updates, reproducible source archives, and publishing to a local package index. Run `java -jar <compiler.jar> package search` in a terminal; `package info`, `add`, `update`, `pack` and `publish` complete the workflow. Git is required for Git packages. Existing project build/run commands use the saved dependency declarations and lockfile; they do not silently query an index or publish anything. The Playground remains isolated and cannot install arbitrary dependencies.

[Package guide](https://github.com/bhashitva/bhash/blob/main/docs/package-distribution.en.md) · [Package tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/package-distribution/README.en.md)

<a id="standard-library-lookup--मानक-संहिता-खोज"></a>

## Standard library lookup

Run **Bhash: Standard Library Lookup** from the Command Palette, use the book icon in a Bhash editor's title bar, or click **Bhash Library** in the status bar. The reference opens beside your source. Search Hindi or English names (including `मानक.पाठ्य.बाँटो`), filter types/members/topics, and inspect constructors, overloads, parameters, return types, Hindi explanations and examples. The same catalog and interface are shared with the Playground. The initial 0.29.0 lookup catalog included 131 types and 940 declared/inherited members; the catalog follows the bundled compiler version. Search `split`, `गणित`, `database` or a qualified name.

![Bhash standard library lookup — Hindi/English search and function details](images/library-lookup.png)

Select an insertion point or source text before opening the lookup. **कॉल / नाम डालें** inserts a qualified call or type name there; fill the selected placeholders and press **Tab** for the next argument. Instance calls include a `वस्तु` placeholder for your variable. Undo restores the previous source in one step. Insertion does not build or run anything. If the source changed elsewhere while you were browsing, select a fresh insertion point before trying again.

The catalog ships in the extension and works offline, in Restricted Mode, on local/WSL/SSH hosts and in untitled Bhash documents. Browsing needs no compiler connection; Java remains required for language-server analysis and compiler commands. **हस्ताक्षर कॉपी करें** copies a signature. Full reference/tutorial links open in your browser and need internet access. The catalog describes the bundled compiler with default legacy signatures; read the strict null-safety and target-availability notes. A custom compiler may expose different APIs.

<a id="compression-in-0280--संपीड़न"></a>

## Compression in 0.28.0

The bundled compiler adds typed C-library bindings and `मानक.संपीड़न`: bounded zlib/gzip compression, typed errors and GC-safe resource ownership on JVM, desktop .NET and native targets. Verified providers are bundled for Linux x64 (glibc 2.35+), Windows x64 and macOS 14+ Apple Silicon. Users of compression do not need zlib headers, a C compiler or a separate system zlib installation. Native application compilation still needs the supported native SDK. Providers are bundled, not downloaded implicitly. Browser/Playground and Android reject C bindings with BH8103. Native runtime ABI remains 18; the separate C-binding ABI is 1. See the [compression tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/compression/README.en.md) and [typed C-binding guide](https://github.com/bhashitva/bhash/blob/main/docs/typed-c-library-bindings.en.md).

<a id="tagged-unions-in-0270--विकल्पसमूह"></a>

## Tagged unions in 0.27.0

The bundled compiler adds closed tagged unions (`विकल्पसमूह`), exhaustive pattern matching (`मिलान`), nested case/record patterns, guards, and typed `मानक.परिणाम<त, द>` / `मानक.इकाई`. Match expressions and statements work across JVM, .NET, native and browser targets, including async guards and resource cleanup. The compiler diagnoses missing and unreachable branches. See the [tagged-union and result tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/tagged-unions/README.en.md). Editor assistance includes case factories, pattern bindings, navigation/rename, and missing-case Quick Fixes with explicit placeholders.

Native runtime ABI is now 18. Rebuild native libraries when linking them with the updated runtime. Direct tagged-union C/JNI exports are rejected; use the documented supported wrapper types.

<a id="null-safety-in-0260--रिक्त-सुरक्षा"></a>

## Null safety in 0.26.0

The bundled compiler adds opt-in null safety: nullable types (`T?`), safe access (`?.`), lazy fallback (`??`), flow checks, and GC-safe nullable scalars. Set `nullSafety=strict` in `bhash.project`, or put `// bhash:null-safety=strict` at the start of a single file. Existing projects keep legacy behavior. Also includes constructor-assigned immutable fields, type inference, constrained generic member methods, and rename/find references.

## Apple Silicon SQL Server support in 0.25.7

The bundled compiler adds native SQL Server support on macOS Apple Silicon. Use an ODBC connection string for parameterized queries, transactions, and generated ORM repositories. Install Microsoft ODBC Driver 18 and unixODBC on the Apple Silicon application host. [SQL Server tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/database-providers/sqlserver.en.md)

<a id="mysql-support-in-0253--mysql-समर्थन"></a>

## MySQL support in 0.25.3

MySQL 8.4 joins the Bhash database providers on JVM, desktop .NET, and native Linux x64. Install the client driver for your target to use prepared statements and transactions. [MySQL tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/database-providers/mysql.en.md)

<a id="android-native-debugging-in-0252--android-नेटिव-डीबगिंग"></a>

## Android native debugging in 0.25.2

Bundles Bhash compiler 0.25.2, which preserves local reference variable locations for Android native debugging.

## 0.24.2

Native HTTP servers can restart on the same port while old TCP connections expire. Rebuild existing native server executables to pick up the fix. Restart was verified on Linux behind Caddy, Nginx, and Apache.

<a id="android-launch-timeout-recovery--android-लॉन्च-समयसीमा"></a>

## Android launch timeout recovery

**Bhash: Android Run** now reports success if Android's launch wait times out after the requested app window has appeared. If the app window cannot be confirmed, the command still reports the launch error.

<a id="android-project-wizard--नया-android-प्रोजेक्ट"></a>

## Android project wizard

- Run **Bhash: New Android Project** from the Command Palette and choose **Hindi Offline Task List** or **Hello World**.
- The wizard uses the bundled compiler, creates a new folder, and opens it in VS Code. Use **Bhash: Android Run** and **Bhash: Android Logcat** to try the app. Start with the [Android task-list tutorial](https://github.com/bhashitva/bhash/blob/main/tutorial/android/task-list.en.md).

<a id="compiler-0220-highlights--संकलक-0220-की-मुख्य-बातें"></a>

## Compiler 0.22.0 highlights

- Format values with positional placeholders, alignment, and numeric precision using [`मानक.पाठस्वरूप.बनाओ`](../../tutorial/standard-library/08-formatting.en.md).
- Use [`मानक.समुच्चय<त>`](../../tutorial/standard-library/09-sets.en.md) for unique values, insertion-order iteration, union, intersection, and difference.
- Missing-semicolon diagnostics point to the insertion location and explain the fix in Hindi.

See [Bhash Downloads](https://github.com/bhashitva/bhash/blob/main/DOWNLOADS.md) for standalone compiler releases and the [changelog](CHANGELOG.md) for extension releases.

<a id="hindi-syntax--नया-हिन्दी-शब्दक्रम"></a>

## Hindi syntax

Declare functions with **`फलन`**
and write the collection first in **`प्रत्येक`** loops:

```bhash
फलन मुख्य() -> शून्य {
    स्थिर अंक: पूर्णांक[] = नया पूर्णांक[]{१,२,३};
    प्रत्येक (अंक में मानक: पूर्णांक) { लिखो(मानक); }
}
```

**Source update required:** change function declarations from `कार्य` to `फलन`,
and change `प्रत्येक (तत्व: प्रकार में संग्रह)` to
`प्रत्येक (संग्रह में तत्व: प्रकार)`. Map key/value bindings both follow `में`.
The old declaration and loop forms are rejected. Update source dependencies too;
regenerate their lockfiles through the normal dependency workflow when needed.

Comments, messages and ordinary Hindi prose do not need `कार्य` changed. Already-built applications continue to run.

See the [Hindi syntax and migration guide](../../docs/hindi-syntax.en.md).
Highlighting, snippets, completion, project templates and the bundled compiler
use the same syntax. Java 17+ and the existing target/toolchain requirements apply.

<a id="community-and-support--समुदाय-और-सहायता"></a>

## Community and support

Join the [Bhash Discord community](https://discord.gg/qC5zdJy6Qw) to learn with other Bhash users,
share projects, collaborate, and reach Bhashitva support for questions, issues or help.

In VS Code, run **Bhash: Community & Support (Discord)** from the Command Palette.

## Install

1. Install **Bhash (भाष)** from the [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash).

2. For offline installation, get a `.vsix` from [Bhash Downloads](https://github.com/bhashitva/bhash/blob/main/DOWNLOADS.md#vs-code-extension) and choose **Extensions → … → Install from VSIX…**.

3. Install **Java 17 or later** on the computer running the extension host.
   A full JDK is needed for JVM build/run. In WSL, SSH, or Codespaces, install Java
   on that remote host and install the extension there.

4. Open a folder containing `bhash.project`, or open a standalone `.bhash` file.
   Trust the workspace to enable analysis and compiler tasks.

No Maven or Node installation is needed to use the packaged extension. The extension is
available on the [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash).
A locally packaged or Actions-built version can be installed before its Marketplace update is published.

## Android projects

Run **Bhash: New Android Project** from the Command Palette and select **Hindi Offline Task List** or **Hello World**. Choose a parent folder, enter a name for the new folder and an Android application ID. The extension creates the project using its bundled compiler and opens it in a new VS Code window. You can also open a project created with `bhash android init`.

On Windows or Linux x86-64, use the Android SDK, NDK and JDK 17 or 21 on the VS Code extension host to build the app. Start the emulator in Android Studio or connect an authorized phone. [Android setup guide](https://github.com/bhashitva/bhash/blob/main/tutorial/android/README.en.md)

| Command Palette command | What it does |
| --- | --- |
| **Bhash: Android Check Setup** | Runs the CLI checks for the JDK, SDK, pinned compiler and ADB. |
| **Bhash: Android Select Device** | Chooses a ready emulator or phone for the open project. Run and Logcat reuse the selection while that device is connected. |
| **Bhash: Android Build** | Saves project files and builds the debug APK with the project's Gradle wrapper. |
| **Bhash: Android Run** | Saves, builds, installs and launches the app on the selected device. With one ready device, the extension can select it automatically. |
| **Bhash: Android Logcat** | Streams logs from the running app's main process into a task terminal. Use **Tasks: Terminate Task** or Ctrl+C to stop. Restart the Logcat task after restarting the app. |

## Native debugging on Linux and WSL

Run **Bhash: Debug Native** to save and compile the active Bhash project
with source debug information, then launch VS Code's GDB debugger. Install Microsoft's
**C/C++** extension and **GDB 12+ with Python 3 support** on the Linux/WSL extension
host (`sudo apt install gdb` on Ubuntu). Java 17+ remains required for compilation;
the ordinary managed native SDK supplies LLVM automatically.

Source breakpoints, step into/over/out, Hindi call stacks and scalar/text/object/
collection inspection are supported. Inspection reads memory without calling program
functions or changing GC roots. Windows debugging is also available; macOS editor debugging remains pending. See the [debugging guide](../../docs/native-vscode-debug.en.md)
for launch configurations, limits, GC safety and troubleshooting.

## Features

- Highlighting generated from the current ANTLR keyword definitions, with
  Devanagari-aware word boundaries, comments, strings, and both numeric scripts.

- Brackets, indentation, comment toggling, folding, and English/Devanagari snippets:
  `main`, `class`, `interface`, `record`, `enum`, `foreach`, `try`, `switch`, etc.

- Keyword completion with English search aliases, built-ins, lexical declarations,
  same-package types/functions, and explicitly imported names/aliases.

- Whole-project syntax and semantic diagnostics in Problems, including unsaved
  source/manifest buffers and newly created source buffers. Imports and types are
  checked using the same semantic checker as all three managed/browser targets.

- Typed member completion for declared receivers, inherited and generic members,
  records, enums, lists/maps/arrays and byte buffers. Private/protected visibility
  and instance/static receiver rules filter suggestions.

- Signature help on `(` and `,` for functions, overloads, methods and constructors,
  including parameter types and the active argument. Nested calls are tracked.

- Completion of an unimported public type/function adds a file-local `आयात`.
  Existing aliases and name conflicts are respected; unresolved names also offer
  an import Quick Fix when a matching public declaration exists in the project.

- Hover and F12 for lexical, top-level and resolved receiver members. Overloaded
  navigation lists declarations rather than choosing a call's resolved overload.
  Outline and workspace symbols include types, records, enums, interfaces, functions and members.

- Coded diagnostics with Hindi guidance and English detail. Independent body errors
  are collected in one pass (up to 50); declaration/import/type-graph failures stop
  the semantic pass to avoid misleading follow-on errors.

- Independent manifests and multi-root workspaces remain separate compilation
  units. Discovery ignores `.bhash`, `.git`, `node_modules`, `target`, `build`, and `dist`.

- Build JVM, CLR, Native, or browser WebAssembly; run JVM/CLR/Native in an integrated terminal
  with console input. File paths are passed as process arguments, never a shell
  command. Builds use saved files and prompt for the target.

- **Bhash: New Project**, **Bhash: Restart Language Server**, and
  **Bhash: Open Browser Playground** commands.

`स्थिर` means a constant binding. Static class members use **`साझा`**.

## Native on Windows, Linux and WSL

Native builds use the compiler bundled with the extension. Choose `native` from
**Bhash: Build Project or File** or **Bhash: Run Project or File**. The first task
downloads the [versioned SDK](https://github.com/bhashitva/bhash/releases/tag/native-sdk-1.1.0)
(110 MiB), checks its bundled SHA-256, verifies the installation, and activates it
in your user cache. Later builds reuse it, including offline. No separate LLVM,
Maven or Node installation is required. Java 17+ is still required to run the compiler.
On macOS, install Apple’s Command Line Tools separately for the local SDK and linker.

Supported hosts:

- **Windows 10+ x64**: ordinary Windows VS Code, Java 17+, and Bhash are sufficient.
  WSL and Visual Studio are not required. The extension downloads the pinned
  [Windows SDK](https://github.com/bhashitva/bhash/releases/tag/native-sdk-windows-1.0.0)
  (71 MiB) and produces `.exe` applications using Windows UCRT.

- **Linux x86-64, glibc 2.35+**, including Ubuntu 22.04+ in WSL. Install Bhash and
  Java inside WSL when using a WSL workspace; its SDK runs inside that distribution.

- **macOS 14+ Apple Silicon ARM64**: use ARM64 VS Code, ARM64 Java 17+, and Apple’s
  Command Line Tools (`xcode-select --install`). Bhash downloads a pinned LLVM 18
  SDK; Apple’s SDK and linker are not redistributed. See [macOS setup and distribution](https://github.com/bhashitva/bhash/blob/main/docs/native-macos.en.md).

Intel Macs, other ARM hosts, and musl/Alpine are not supported. Each SDK builds
for its own host; this release does not add cross compilation. Generated applications
need neither Java nor .NET nor LLVM. The compiler continues to require Java 17+.

- **Bhash: Set Up Native Tools** installs tools before the first build.

- **Bhash: Check Native Setup** diagnoses the current installation without downloading.

- **Bhash: Repair Native Tools** downloads and verifies a fresh copy; failed setup
  preserves the previously active SDK. Cancel through the task terminal.

- `bhash.native.toolchainHome` optionally chooses an absolute cache path on the extension host.
  Empty shares the CLI cache (`BHASH_TOOLCHAIN_HOME`, otherwise
  `%LOCALAPPDATA%\Bhash\toolchains` on Windows;
    `$XDG_CACHE_HOME/bhash/toolchains` or `~/.cache/bhash/toolchains` on Linux). Allow about
  1 GB of free disk space during installation; repairs retain previous generations.

- `bhash.native.toolchainMode = system` opts into an existing LLVM 18 toolchain.
  On Windows, system mode requires LLVM-MinGW 18/UCRT, not an MSVC-only LLVM installation.
    In managed mode, ambient `BHASH_CLANG`, `BHASH_LLVM_OPT`, and `BHASH_READELF`
  overrides are ignored for these tasks so they cannot mix incompatible tools.

Native tasks support console input (`पाठपढ़ो()` and `पढ़ो()`) in the integrated
terminal. No SDK download occurs while editing, discovering tasks, or in
Restricted Mode. Dependencies still follow the ordinary lock/restore rules.
Example `.vscode/tasks.json` entry:

```json
{"type":"bhash","label":"Native build","command":"build","project":"bhash.project","target":"native"}
```

Version 0.5.2 replaces the Ubuntu 24.04 SDK shipped in 0.5.0/0.5.1 with a
Jammy-built SDK for glibc 2.35+. Existing installs migrate through the normal
checksum-verified installer; the earlier release assets remain available.

The SDK and corresponding third-party sources are GitHub **Release assets**,
not files committed to Git. Copyright and redistribution notices are retained;
see [managed toolchain details](../../docs/managed-native-toolchain.en.md).
Generated Linux executables do not require Java or LLVM; their supported runtime
still depends on the recorded Linux/glibc compatibility requirements. Debugger
integration and native compilation of every language feature are separate work.

<a id="हिन्दी-में-शुरुआत"></a>

### Quickstart

Install Ubuntu 22.04+ and Java 17+ in Linux/WSL. Open the WSL folder in VS Code and install Bhash in the same WSL host. Choose `native` in **Bhash: Run Project or File**. The first run downloads and verifies tools; subsequent builds work offline. Use **Bhash: Check Native Setup** to diagnose tools and **Bhash: Repair Native Tools** to reinstall a damaged setup.

## Standard library

The bundled compiler includes text, math/random, JSON, dates/time, file I/O and
UTF-8/binary data support. It also includes collection algorithms, streams,
paths/directories, scoped resource cleanup (`संसाधन`), configuration, logging,
a Bhash test runner, HTTP client/server networking, a small web application framework
and SQLite database access, plus password hashing, authentication and sessions.

Use imports such as `आयात मानक.पाठ्य;` or `आयात मानक.एसक्यूलाइट;`, or fully
qualified names. Completion, signature help and automatic imports use the same
catalog as compiler checking; F12 opens a readable declaration document.

SQLite supports parameterized SQL, typed values, transactions and deterministic
cleanup on JVM, CLR and native. The compiler bundles the SQLite driver/source and
verified runtime libraries needed for supported Windows x64, Linux x64 and macOS
ARM64 targets; users do not install SQLite separately. Normal Java/.NET/native
toolchain prerequisites still apply. Generated database applications can run
offline. SQLite is unavailable in browser WASM; local file operations are also
unavailable there, and browser networking follows browser security restrictions.

See [the standard library guide](../../docs/standard-library.md) and the Hindi
reference tutorials for [application foundations](../../tutorial/application-foundations/README.en.md),
[networking](../../tutorial/networking/README.en.md) and [SQLite](../../tutorial/sqlite/README.en.md).

## HTTP servers and web applications

The bundled compiler supports `मानक.वेब`, `वेबअनुप्रयोग`, `वेबचालक` and
`एचटीटीपीसर्वर` on JVM, CLR and native Linux/Windows x64 and macOS ARM64.
Use the existing build/run target choices; the same Bhash source provides routing,
path/query values, UTF-8 JSON, validation, logging, resource cleanup and cooperative
shutdown. Completion, signature help, automatic imports and F12 include these APIs.

Start with the [SQLite task-board example](../../examples/web-tasks/README.md)
and its [step-by-step walkthrough](../../tutorial/web-applications/README.en.md).
Open the example folder containing `bhash.project` and `index.html`, then build/run
with the desired target. The example serves <http://127.0.0.1:8080/> and keeps data
in a local SQLite file. Running the compiled application from another directory
requires an explicit `--page` path as documented in the example.

The initial server runs one handler at a time, accepts fixed-length bodies up to
1 MiB, and closes each connection after its response. Use a reverse proxy for
HTTPS; listening is unavailable in browser/WASM. The demo is a single-user
teaching app; the supplied proxy template adds access control for deployment.
See the [server contract and deployment limits](../../docs/web-applications.md).

A separate [HTTP and SQLite cache example](../../examples/http-sqlite/README.en.md)
shows importing remote JSON into a transactional offline cache.

## Authentication and sessions

The bundled compiler supports `मानक.कूटशब्द`, `सुरक्षा`, `सत्रप्रबंधक`,
`सुरक्षितवेब`, `अधिकृतचालक` and `प्रवेशरक्षक` on desktop JVM, CLR and native
Linux/Windows x64 and macOS ARM64. The APIs provide provider-backed PBKDF2 password
hashing, cryptographic tokens, secure cookies, bounded server-side sessions,
idle/absolute expiry, rotation and revocation, role authorization, CSRF protection
and login attempt limits. Completion, signature help, automatic imports and F12
use the bundled library declarations.

Start with the [authentication reference](../../tutorial/authentication/README.en.md)
and [HTTP/SQLite login and notes application](../../examples/auth-sessions/README.en.md).
The walkthrough explains explicit account provisioning, parameterized SQL,
transactions, resource cleanup and per-user data access. Build using the existing
target choices, then run the generated application with the arguments documented
in the example; build/run tasks do not forward application arguments.

Public deployments require an HTTPS reverse proxy. Sessions and login attempt
counters are process-local; restarting signs users out. Plain HTTP is available
only through the explicit loopback development mode. Windows uses OS CNG and
macOS uses CommonCrypto; native Linux password operations require the OpenSSL 3
`libcrypto.so.3` runtime (no development headers). Server authentication is
unavailable in browser/WASM. See the [security and runtime contract](../../docs/authentication.md).

## Reusable source packages

Use **Bhash: Update Dependencies Lock** after intentionally changing dependency
metadata or local library contents. **Bhash: Restore Dependencies** fetches missing
exact Git snapshots without updating the lock; **Bhash: Verify Dependencies**
checks existing local/cached sources offline. These commands require workspace
trust, save Bhash buffers and refresh analysis on success. Ordinary analysis,
build and run do not fetch dependencies or modify locks. Dependency declarations
are highlighted in `bhash.project`; changes to `bhash.lock` refresh diagnostics.
Verified library sources participate in completion, auto-import, signature help
and navigation. Add external local-library folders to the workspace to observe
changes made outside the editor. See [the package guide](../../docs/source-packages.md)
and [Tutorial](../../tutorial/packages/README.en.md).

## Projects and tasks

Run **Bhash: New Project** from the Command Palette. It creates a new directory
with `bhash.project` and `src/main.bhash`, without overwriting an existing folder.
Opening a file beneath a manifest automatically selects the nearest containing
project for analysis/build/run. Files outside the manifest's source roots are
standalone compilation units.

For a repeatable team build, add a VS Code task:

```json
{
  "version": "2.0.0",
  "tasks": [
    {
      "type": "bhash",
      "label": "Build Bhash JVM",
      "command": "build",
      "project": "bhash.project",
      "target": "jvm",
      "group": { "kind": "build", "isDefault": true }
    }
  ]
}
```

`project` is relative to that workspace folder. `target` accepts `jvm`, `clr`, `native`, or
`wasm-browser`; `command` accepts `build` or `run`. Browser programs must be built
and served over HTTP. CLR/browser builds require .NET 10; browser builds also
require the `wasm-tools` workload. A library-only project can be analyzed without
`मुख्य`; executable builds still require exactly one valid entry point.

## Settings

| Setting | Default | Purpose |
| --- | --- | --- |
| `bhash.javaPath` | `java` | Java executable on the extension host |
| `bhash.compilerPath` | bundled JAR | Optional absolute path to an alternate compiler |
| `bhash.target` | `jvm` | Default target for configured tasks |
| `bhash.trace.server` | `off` | LSP tracing for troubleshooting; verbose traces can contain source |

Java/compiler paths are machine settings. Highlighting and snippets work in
Restricted Mode; the server and tasks require workspace trust. Virtual file
systems have syntax/snippets only. Unsaved untitled documents have syntax/snippets
until saved to a `.bhash` path. No Java runtime is downloaded automatically.

## Current limits

The editor resolves declared types and common expression chains conservatively;
unknown or ambiguous receiver types produce no member suggestions. It is not a
complete semantic binding graph. Semantic rename/references and generic member methods are available; formatting and source
debugging for JVM/CLR remain pending; Linux/WSL native debugging is described above.
Signature help lists overloads and selects a signature
with enough parameters; it does not promise full overload selection while a call
is incomplete. Generic member methods follow the bundled compiler’s constraints and inference rules.

Syntax diagnostics are collected first. If syntax is invalid, semantic diagnostics
wait until it is repaired; completion can still use recovered declarations.
Declaration/import/generic-expansion failures can still stop at the first error.
Independent statement, function, constructor and field-initializer errors are
recovered without emitting an executable. See [diagnostic codes and behavior](../../docs/developer-experience.md).

Unchanged project indexes are reused. Changed projects are analyzed as a whole;
incremental semantic compilation is pending. Automatic imports search the current
compilation project, not other workspace roots or external binary libraries.
Builds use saved files. No code is executed during completion or diagnostics.

## Development

Use JDK 17+, Maven and Node.js 22 or later with its bundled npm. In WSL,
use Linux installations of Java, Node and npm (check `command -v node` and
`command -v npm`; they should not resolve under `/mnt/c/`).

From the repository root:

```sh
mvn package -DskipTests
npm ci --prefix editors/vscode
npm run build --prefix editors/vscode
npm test --prefix editors/vscode
npm run test:integration --prefix editors/vscode
npm run package --prefix editors/vscode
```

The extension now pins minimatch 11.0.10; the initial 11.0.1 update addressed GHSA-g3hv-75wg-m249. `npm ci` applies
`patches/vscode-languageclient+9.0.1.patch`: the client's three validity checks use
Minimatch's `comment`/`empty` flags instead of the removed `makeRe()` API; matching
still uses the patched library. Keep this patch until the client supports
minimatch 11 upstream. A failed patch stops installation.

Linux integration tests need an X display (CI uses `xvfb-run -a`). The tests launch
VS Code 1.95.3 by default, exercise the actual extension host and compiler task,
and can target another version with `VSCODE_VERSION`. The Java stdio protocol tests
also cover cross-file unsaved edits, aliases, multi-root isolation, diagnostic
clearing, and UTF-16 positions after supplementary Unicode characters.

The VSIX includes Apache-2.0 Bhash code, ANTLR BSD-3-Clause notices, LSP4J's
EDL-1.0/BSD-3-Clause license option, Gson/Error Prone Apache-2.0 notices, and
Microsoft's MIT client-library notices. See the included license files.

If `npm ci` says no lockfile exists, verify that
`editors/vscode/package-lock.json` is present and readable in your checkout.
The lockfile is committed; do not regenerate it just to bypass the error.
Try installing directly from the extension directory:

```sh
cd editors/vscode
node --version
npm --version
node -p "require('./package-lock.json').lockfileVersion"
npm ci
```

The lockfile version should be `3`. If the same error persists, inspect
`type -a node npm` and the npm debug log for the underlying load error.

## Native debugging on Windows x64

Version 0.9.0 extends native debugging to ordinary Windows VS Code on Windows 10 version 1903 or later. Install Java 17+
(JDK for JVM builds) and Microsoft's C/C++ extension on that host, leave
`bhash.native.gdbPath` empty, then run **Bhash: Debug Native**. The first debug launch
installs a separate checksum-pinned GDB/Python runtime; later launches reuse the
verified cache offline. No WSL, MSYS2, Python, LLVM or C development installation is
required. The existing managed compiler SDK is downloaded only if needed.

Click the gutter or press F9 on executable Bhash lines, then use F10/F11/Shift+F11
for stepping. Hindi stacks and read-only scalar/text/object/collection inspection
share the Linux implementation and GC safety contract. Windows/macOS build/run
support is unchanged; macOS debugger integration remains pending. See the
[debugger guide](../../docs/native-vscode-debug.en.md).

The Windows GDB process manifest enables UTF-8 for Hindi paths (Windows 10 1903+).
The manifest patch script is retained with the corresponding sources; debugger
instructions and other upstream binaries are unchanged.

### Windows debug terminals

Version 0.9.2 creates a dedicated integrated terminal for Bhash Windows debugging and starts Microsoft’s Windows debugger launcher directly. WSL, Git Bash, PowerShell, and custom default/automation profiles do not need to be changed. User and workspace terminal settings remain untouched. Existing `cppdbg` configurations with `bhashNative: true` automatically use this path on Windows; ordinary C/C++ sessions keep their existing adapters. Application output and interactive input remain in the integrated terminal.

## Bhash Watch expressions on Windows and Linux/WSL

Version 0.10.0 accepts Bhash syntax in the **Watch** pane and debugger hover. Pause at a
Bhash breakpoint, click **+** under Watch, and enter expressions such as
`वस्तु.अंक + अंक[१]`, `शब्द["साझा"].विरासत`, `सरणी[१]`, or `भिन्न * २.०`.
Fields, arrays/lists/maps/byte buffers, numeric and boolean operators, text equality,
`सत्य`/`असत्य`/`रिक्त`, ASCII/Devanagari literals and parentheses are supported.
Reference results remain expandable. Values refresh in the selected stopped frame.

Evaluation reads the paused process and computes in the debugger. Calls, assignments,
construction, casts, text concatenation, text indexing, static member access and
structural comparisons of distinct records are rejected. There are limits of 4,096
UTF-8 expression bytes, 256 syntax nodes, 48 nesting levels, 1 MiB of heap reads and
1,000 map entries per lookup. Missing variables/keys and invalid indices report errors.
The explicit **Debug Console** continues to accept advanced GDB/C syntax; it does not
use the Bhash Watch grammar. Inferior calls remain disabled. Conditional breakpoints
also retain GDB syntax.

Linux/WSL Bhash sessions now use type `bhash-native`; Windows retains
`bhash-native-windows`. Existing `cppdbg` configurations with `bhashNative: true` route
automatically; no terminal settings need changing. See the
[Watch reference](../../docs/native-vscode-debug.en.md#%E0%A4%AD%E0%A4%BE%E0%A4%B7-%E0%A4%85%E0%A4%AD%E0%A4%BF%E0%A4%B5%E0%A5%8D%E0%A4%AF%E0%A4%95%E0%A5%8D%E0%A4%A4%E0%A4%BF%E0%A4%AF%E0%A4%BE%E0%A4%81-watch-expressions).
