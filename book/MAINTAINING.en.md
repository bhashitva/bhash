<a id="पुस्तक-का-रखरखाव-maintaining-the-book"></a>

# Maintaining the book

[हिन्दी संस्करण](MAINTAINING.md)

[Contents](README.en.md)

The book explains a learning sequence. Keep precise language behavior in `docs/`, topic references for functions and examples in `tutorial/`, and complete runnable source in `examples/` or `lessons/`. Link to those files with relative paths, choosing the matching language edition. This reduces the need to maintain two independent copies of an example. Keep small exercises specific to the book in `book/examples/`.

When a public feature changes, perform these checks in the same PR.

1. Identify the concepts the reader already needs to know. Choose the relevant chapter from the map below. For a new concept, add a short introduction, a runnable link, and an exercise.
2. Maintain independent Hindi and English editions. In Hindi, introduce established technical terms with their English equivalents in parentheses at first use. Use current syntax and actual API names in code. Explain temporary target limitations. Update both editions of directly linked references in the same change; preserve code, commands, API names, and existing section anchors. Follow the [documentation language policy](../docs/i18n-policy.md) and register reviewed pairs in `docs/i18n/pairs.json`.
3. Update chapter links, contents, and previous/next navigation together. Put a version number in an instruction only when the behavior starts with that release.
4. For a new example in `book/examples/`, add an `.expected.txt` file with the same base name. Replace an old example link only when the new link provides complete source for the same task.
5. Check links and examples. Run changed examples on the relevant target. State requirements for external services, databases, or tools in the instructions.

| Changing feature | Chapter |
| --- | --- |
| Installation, targets, diagnostics, Unicode, or notebooks | [1](01-start.en.md) |
| Basic types, calculations, decisions, or loops | [2](02-values-and-flow.en.md) |
| Functions, lambdas, collections, or recursion | [3](03-functions-and-collections.en.md) |
| Classes, records, enums, interfaces, or conversions | [4](04-modeling.en.md) |
| Standard APIs, binary data, exceptions, or cleanup | [5](05-libraries-and-resources.en.md) |
| Packages, testing, CLI, editors, or debuggers | [6](06-projects-and-testing.en.md) |
| HTTP clients, databases, migrations, or async | [7](07-io-and-async.en.md) |
| Servers, OpenAPI, authentication, or distribution | [8](08-build-an-application.en.md) |

```sh
python scripts/check_book.py
python scripts/check_book.py --target jvm
python scripts/check_book.py --target clr --target native
```

The first command checks local links and the expected-output fixture for each small example. The others run samples on the chosen target and compare UTF-8 output. They require a built compiler JAR and the corresponding target tools. The repository's managed CI checks links and JVM/CLR samples. Also review topic tutorials' own tests and external links.

## Release checks and automatic publication

Every compiler release must update the book, API reference and packaging guidance in the same change. `DOWNLOADS.md` is the package-version source; Jupyter, provider archives and native SDKs keep their independent versions. Update both editions of changed concepts, then refresh `docs/release-review.json` with the compiler version, reading paths and source/example evidence. This review covers all eight chapters; do not advance its version without reviewing feature and target changes.

```sh
python scripts/sync_release_docs.py --write
python scripts/sync_downloads_hi.py
python scripts/build_library_reference.py
python scripts/build_playground_library.py
python scripts/sync_release_docs.py
python scripts/build_library_reference.py --check --test-examples jvm --test-examples clr
python scripts/check_book.py --target jvm --target clr
```

Build the compiler first for API inspection. Both generated API editions must match its public declarations, descriptions and runnable examples. Never hand-edit generated reference pages. The always-running **Release documentation consistency** check rejects stale package instructions or a review left at the previous compiler version. The API workflow rejects missing public types, members, translations and example coverage. CI checks language parity and local links as well.

**Release documentation** runs on `main` updates, published release events, successful `Publish*` workflows and manual dispatch. A daily retry covers missed events, including releases made using `GITHUB_TOKEN`. Keep publisher workflow names beginning with `Publish`, or explicitly dispatch `release-documentation.yml` on `main` after publication. It waits until the catalog's compiler is the latest published compiler and its tag is merged into `main`. It downloads the released JAR, verifies SHA-256, checks the reference against that exact binary, runs book/reference/tutorial examples on JVM and CLR, builds both PDF/ZIP editions, and attaches them plus an offline API ZIP, provenance JSON and a dedicated checksum manifest to the compiler release. Exports use the compiler version; historical `book-hi-*` and `book-en-*` releases remain unchanged. Native and Android runtime tests remain in their platform workflows.

The workflow builds with read-only credentials; a separate job receives permission to upload only after checks pass. Completed bundles are downloaded and checksum-verified on retries. It never replaces existing release assets or compiler tags. For an interrupted partial upload, recover the exact files from the saved `release-documentation-<version>` Actions artifact, verify its checksum manifest, and upload only the missing files. Review PDF layout when changing print styles, fonts or long tables.

## Required compiler release gates

`release-python.yml` always calls `compiler-release-gates.yml` for its exact
source commit. Release builds cannot opt out with path filters or a dispatch
input. The required suites cover JVM/CLR, the full Linux and Windows native
checks, macOS native checks, and decimal/Python parity on Linux, Windows and
macOS. Missing native or CLR tools fail their required suites. Platform-specific
limitations and external-service prerequisites still apply as documented in the
[native parity contract](../docs/native-parity.en.md).

The documentation gate inspects the exact packaged compiler, checks the book,
package catalog, feature review, translations, generated API and Playground
catalog, and runs book/reference/tutorial examples on JVM, CLR and native. Both
PDF/ZIP editions and the offline API bundle must build before publication. The
preflight artifact is retained for inspection; the post-publication export adds
the finalized publication times.

`Required compiler release gates v1` runs even when a prerequisite fails and
rejects failed, cancelled, skipped or missing gate groups. Final payload staging
requires that verdict. The publisher checks both jobs in the selected successful
build attempt, with the matching repository, workflow and source SHA. Historical
green builds without these gates are rejected. Direct use of
`publish_python_release.py --publish` also requires `--source-run` and verifies
the same gates before making any release changes. Fix a failed check and rerun
it; do not weaken the gates to publish. Changing the gate contract requires
updating the verifier and its rejection tests together.

Historical compiler publisher jobs have been removed; remaining archival builds have read-only tokens. Use the gated release builder and publisher for new compiler releases.

## Build the offline edition

Prepare the next package versions in `stage_platform_release.py`,
`publish_python_release.py`, the editor manifests and the release workflows. Add
clearly marked `Pending publication` catalog rows and complete
`docs/release-review.json`; `sync_release_docs.py --write` updates both book
editions. Build the exact merged commit with `release-python.yml`, then supply
that successful run and its SHA to `publish-python.yml`. Publication verifies
immutable payloads, fills actual GitHub publication times with
`finalize_release_catalog.py`, and commits the synchronized catalogs/books.
The successful publisher triggers the versioned book and API export workflow.
An unavailable release or a conflicting tag/asset fails this process rather than
inventing a publication date or replacing released bytes.

Use Git, Python 3.12 and Node.js with a committed revision. The export version defaults to the documented compiler version. Hindi is the default language; select English explicitly. Keep separate output directories for each edition's checksums.

```sh
python -m pip install -r book/requirements.txt
python -m playwright install chromium
npm pack @fontsource/noto-sans-devanagari@5.3.0
python scripts/check_book.py
python scripts/build_book.py --font-package fontsource-noto-sans-devanagari-5.3.0.tgz --output target/book-hi
python scripts/build_book.py --language en --font-package fontsource-noto-sans-devanagari-5.3.0.tgz --output target/book-en
```

On Linux, install Chromium system dependencies with `python -m playwright install --with-deps chromium`. An installed browser can be selected with `--browser-channel msedge`. Use `--revision` for a different committed source and `--version` for an explicitly numbered historical export. The PDF and ZIP record their documentation revision; release provenance also records the compiler revision and SHA-256. PDF build-time metadata can vary.

Before publishing a print-layout change, inspect vowel marks, conjuncts, code, tables and page numbers. Follow contents → chapter → reference → source links. The builder checks embedded fonts, bookmarks and every internal PDF destination. Extract the ZIP and open `index.html` with networking disabled; check both language editions and original runnable files. Documentation ZIPs contain source and guides, not runtime installations. Browser/Pyodide exercises may still require CDN downloads, and service exercises need their services. The standalone API ZIP includes the linked guides and source files so reference navigation works offline.
