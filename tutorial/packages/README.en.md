<a id="पुनः-उपयोग-योग्य-संकुल-और-निर्भरताएँ-reusable-packages-and-dependencies"></a>

# Reusable packages and dependencies

[हिन्दी संस्करण](README.md)

A package distributes library sources with a name and version. A dependency declares use of that library by a program. Libraries can now remain separate instead of copying source directories. This reference tutorial explains local libraries, pinned Git sources, lockfiles and common errors.

<a id="स्थानीय-संहिता-local-library"></a>

## Local library

The [runnable example](../../examples/packages/README.md) has three packages: `app` → `greetings` → `core`. `core` doubles a number; `greetings` uses it in a greeting.

In [core/bhash.project](../../examples/packages/core/bhash.project):

```properties
name=example-core
kind=library
version=1.0.0
sources=src
```

`kind=library` identifies shared sources. Libraries require `name` and an exact version. `1.0.0` is accepted; `^1.0.0`, `latest` and `1.*` are not. A library must not declare a top-level `मुख्य` entry function. Its consumer application supplies its own `मुख्य`.

[core/src/math.bhash](../../examples/packages/core/src/math.bhash):

```text
संकुल उदाहरण.गणना;

सार्वजनिक फलन दुगुना(अंक: पूर्णांक) -> पूर्णांक {
    लौटाओ अंक * २;
}
```

Here `संकुल उदाहरण.गणना` is a language namespace. Manifest `name=example-core` is the distribution identity. The two names need not match. Declarations used from another namespace must be `सार्वजनिक`.

<a id="निर्भरता-की-घोषणा-dependency-declaration"></a>

## Dependency declaration

In [greetings/bhash.project](../../examples/packages/greetings/bhash.project):

```properties
dependency.core.path=../core
dependency.core.version=1.0.0
```

`core` is the declaration's local alias. `path` is relative to this manifest's directory. Use `/` even on Windows. This does not create a language import alias. Use an ordinary import for the library function:

```text
आयात उदाहरण.गणना.दुगुना;
```

Transitive dependencies join automatically: `app` declares only `greetings`, yet its `core` also joins the build. Reaching one library through two paths includes its sources once. The same package name in different locations, wrong versions and dependency cycles are errors. At this stage, every public declaration in the build can be imported; there is no separate direct-dependencies-only import restriction.

<a id="लॉकफ़ाइल-lockfile"></a>

## Lockfile

`bhash.lock` records SHA-256 identities of dependency manifests and sources. Do not author it manually. Create the first lock from the repository root:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/packages/app --offline
```

`deps lock` deliberately accepts current dependencies and replaces the old lockfile only on success. `--offline` prevents network access. The example's lockfile is already committed, so verification and execution can run directly:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps verify examples/packages/app
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/packages/app
```

Expected output:

```text
नमस्ते, दुनिया! उत्तर: ४२
```

Changing a local library invalidates the consumer's old lockfile. Review changes and rerun `deps lock`; commit sources and the new lockfile together. Application-source changes do not require a new dependency lock. LF/CRLF line endings and an initial UTF-8 BOM do not change source identity. The lock works across computers when relative directory structure is preserved.

<a id="git-संशोधन-पिन-करना-pinned-git-revision"></a>

## Pinned Git revision

For a library in another repository, replace `path` with `git` and a full `rev`. Uppercase values below are placeholders; replace them with a real URL and full commit hash:

```properties
dependency.core.git=https://github.com/OWNER/REPOSITORY.git
dependency.core.rev=FULL_40_OR_64_CHARACTER_COMMIT_HASH
dependency.core.dir=packages/core
dependency.core.version=1.0.0
```

`dir` is the package directory within the repository, defaulting to `.`. `git rev-parse HEAD` can obtain the current full commit hash. Branches, tag names and short hashes are rejected. `version` must match the package at the selected commit. Initially run `deps lock` without `--offline`. Git must be installed. This version supports public HTTPS and local `file:` Git URIs; SSH, private repositories and sign-in-based access remain unsupported. Choose HTTPS for shared projects; `file:` URIs contain a machine's absolute local path.

<a id="बहाली-और-सत्यापन-restore-and-verify"></a>

## Restore and verify

On a new computer, restore Git dependencies before building:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps restore examples/packages/app
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/packages/app
```

`restore` accepts only sources matching the lock and does not change it. Local `path` directories must already exist. `verify` only checks. `restore --offline` and `verify` neither use the network nor change files. Ordinary builds and editor analysis do not automatically download dependencies either.

Downloaded sources live in the `.bhash/` cache. Do not commit the cache; commit `bhash.project` and `bhash.lock`. Changes to a cached copy fail verification. Use a local `path` while developing a library. Move a corrupt cache entry aside and run `restore` to retrieve the original source again.

<a id="संपादक-और-त्रुटियाँ-editor-and-diagnostics"></a>

## Editor and diagnostics

In a trusted VS Code workspace, run **Bhash: Update Dependencies Lock**, **Bhash: Restore Dependencies** or **Bhash: Verify Dependencies** from the Command Palette. Verified libraries support completion, automatic imports, signature help and F12. Unsaved editor sources may appear in analysis, but dependencies saved on disk must match the lock.

| Code | Meaning | Remedy |
| --- | --- | --- |
| `BH8001` | Invalid package declaration or library source | Correct the relevant declaration/source |
| `BH8002` | Missing, stale or invalid lock | Review changes and run `deps lock` |
| `BH8003` | Source differs from lock | Restore original source or accept changes and relock |
| `BH8004` | Cycle, wrong version or name conflict | Correct dependency declarations |
| `BH8005` | Git, cache or source-path issue | Check full commit, URL, Git availability and cache |

This initial dependency milestone did not add a public registry, version-range selection or separately compiled libraries. Dependencies join the same compilation as source. Browser-target limits apply; adding a library grants no local-file access. Reproduction means the same verified source set; identical binaries also need fixed compiler, JDK/.NET and build options.

Detailed rules and limits are in the [package reference](../../docs/source-packages.md). Subsequent [package discovery and distribution](../../docs/package-distribution.en.md) is documented separately.
