# Python projects in VS Code

[हिन्दी](python-vscode.md) · [Python environments](python-interop.en.md) · [Typed wrappers](python-wrappers.en.md)

Bhash VS Code 0.32.0 adds editor commands, wrapper diagnostics and navigation.
Install the released extension from the [installation guide](../editors/vscode/README.md).
Use 0.32.1 or newer for the project-folder picker fix when no `bhash.project`
is discovered in the workspace. The extension bundles its compiler, generator,
identifier profile and grammar. A separate repository checkout is not needed
when using that VSIX.

Use a trusted workspace on Windows, Linux, macOS, WSL or a remote extension host
with files on disk. Java 17+ runs the compiler. Python 3.10+ on the extension host
runs the offline wrapper generator. Browser setup/doctor need Java but do not
need a desktop Python interpreter; regenerating wrappers still needs Python.
Restricted Mode and virtual workspaces do not run these workflows. Yantra
integration remains a separate follow-up.

## Register and generate wrappers

Create a normal project with `bhash.project` and a `src` directory:

```properties
name=python-editor-example
sources=src
python.version=3.11
```

Choose the version of the desktop interpreter you intend to use. Package pins
and browser overrides belong in this manifest, as described in the environment
guide. The editor does not resolve version ranges or install packages while
opening a project.

Run **Bhash: Configure Python Wrappers** from the Command Palette or the project
manifest's CodeLens/context menu. It creates this `bhash.python.json` beside the
nearest project manifest, or opens the existing file:

```json
{
  "schema": 1,
  "wrappers": [
    {"name": "main", "mapping": "bindings.json", "output": "src/generated.bhash"}
  ]
}
```

Save this mapping as `bindings.json`:

```json
{"schema":1,"class":"पाइएडिटर","functions":[{"name":"वर्गमूल","module":"math","function":"sqrt","parameters":[{"name":"इनपुट","type":"number"}],"result":"number"}]}
```

Run **Bhash: Generate Python Wrappers** to generate registered outputs, or use
the mapping's CodeLens. A missing output is initially a warning, with a Generate
Quick Fix. Add this caller as `src/main.bhash`:

```bhash
फलन मुख्य() -> शून्य {
    लिखो(पाइएडिटर.वर्गमूल(९.०));
}
```

**Bhash: Check Python Wrappers** validates mappings and checks deterministic output
without writing files. The same bundled generator checks saved mappings
automatically when registered project files are opened, saved or changed on disk.
It does not import target packages. Invalid JSON/schema errors point to the mapping;
missing/stale outputs have Generate actions. Unsaved buffers ask you to save before
checking. Explicit commands save the selected manifest, registry and registered
mapping/output buffers first; unrelated projects are not saved.

Generation uses the generator's atomic per-file replacement and refuses to replace
an existing file without its generated-source marker. Commit mappings and generated
source. If a generated file contains changes you want to keep, move them into a
handwritten caller before regenerating. Generation is explicit, never an automatic
build/save action. Nullable/record/tuple/enum/array mappings require strict callers
or `nullSafety=strict` in the project, as documented in the wrapper guide.

## Set up and diagnose environments

Run **Bhash: Set Up Python Environment** or **Bhash: Python Doctor**, then select
`jvm`, `clr`, `native` or `wasm-browser`. The configured preferred target is offered first.
Setup runs the existing compiler setup command; it is the only editor command
that installs pinned desktop wheels. Doctor is read-only. Desktop setup owns
`.bhash/python`; browser setup writes `.bhash/python-browser.json` and validates
the pinned Pyodide inventory without downloading browser assets.

Results appear in **Output → Bhash Python**. Doctor/setup failures attach a
diagnostic to the project manifest, with actions to open the manifest or retry
setup. Requirement syntax errors still come from the compiler language server;
actual environment compatibility is checked when you run Doctor. Changing a
manifest clears an outdated environment result. A non-Python project must first
declare `python.version` or exact Python package requirements.

| Setting | Meaning |
| --- | --- |
| `bhash.python.executable` | Generator Python executable on the extension host; empty uses `python` on Windows or `python3` elsewhere |
| `bhash.python.interpreterPath` | Optional absolute desktop interpreter override for setup/doctor; empty uses project selection / `BHASH_PYTHON` / the CLI's base selection |
| `bhash.python.target` | Preferred `jvm`, `clr`, `native` or `wasm-browser` target |
| `bhash.python.offline` | Explicit desktop setup uses offline package installation |
| `bhash.python.wheelhouse` | Optional absolute wheel directory for offline desktop setup |

Executable/interpreter/wheelhouse settings are machine settings on the local or
remote extension host, not executable commands supplied by a project. Browser
setup/doctor ignore desktop interpreter and wheelhouse settings. The existing
`bhash.javaPath` and `bhash.compilerPath` settings also apply; an older configured
compiler may not support the new Python CLI. Cancellation stops the operation's
process tree; cancelled desktop setup may need Setup again to recover its
incomplete environment.

## Navigation, ownership and limits

Commands **Open Python Project Manifest**, **Open Python Wrapper Mapping** and
**Open Generated Python Wrappers**, plus CodeLens links, open the selected project's
files. Multiple registered wrappers can be checked/generated together; navigation
prompts for a wrapper when needed. The nearest manifest within the chosen workspace
folder owns each file. Nested projects do not inherit an ancestor wrapper registry.
Commands can also select a project when no Bhash editor is active.

`bhash.python.json` is editor configuration, not a compiler dependency manifest or
replacement for `bhash.project`/`bhash.lock`. It permits up to 32 entries with unique
names and outputs. Paths are project-relative, use `/`, and cannot contain `.` or
`..` components, absolute paths or links escaping the project. The registry is
limited to 64 KiB, mappings/generated sources to 1 MiB, and captured process output
to 1 MiB. Wrapper subprocesses have a 30-second limit; Doctor has three minutes and
Setup twenty minutes. The existing runtime JSON/binary transfer limits are unchanged.

The extension tests exercise actual generation, offline desktop/browser setup and
doctor, malformed/stale diagnostics, Unicode paths, bounds, literal argument
passing, cancellation and trust gating. Real VS Code host tests also cover save
refresh, Code Actions/CodeLens, navigation and nested project ownership on all
extension CI platforms.
