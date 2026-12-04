<a id="संकुल-प्रकाशन-वितरण-और-पुनः-उपयोग-package-publishing-distribution-and-reuse"></a>

# Package publishing, distribution and reuse

[हिन्दी संस्करण](README.md)

[Reference guide](../../docs/package-distribution.en.md)

A package is a versioned Bhash source library, optionally with typed C bindings. New `package` commands search names, inspect details, add/update dependencies, create archives and publish to a local index. A small JSON index can live on GitHub or another HTTPS location; no separate registry server is required. Both the [official index](../../packages/index.json) and organizational indexes work.

These commands ship in the standalone compiler, VS Code extension 0.30.0 and the compiler bundled with Jupyter kernel 0.1.17. [Download the prepared JAR](https://github.com/bhashitva/bhash/releases/tag/bhash-0.30.0). Below, `bhash-compiler.jar` abbreviates that JAR name.

<a id="१-संहिता-खोजना-discovery"></a>

## 1. Discovery

```sh
java -jar bhash-compiler.jar package search text
java -jar bhash-compiler.jar package info bhash-text-utils
java -jar bhash-compiler.jar package info bhash-text-utils@1.0.1
```

Search uses names and Hindi/English descriptions. It displays each package's latest stable version. `info` shows source repository, full commit, directory, license and source/manifest fingerprints. Versions use semantic-version ordering rather than lexical order. Specify a complete version for prereleases. Version ranges and silent upgrades are outside this milestone.

For your own index, pass `--index https://example.org/index.json` or a local file. `--index-sha256 HASH` pins its exact bytes. A previously fetched HTTPS index opens from cache with `--offline`; missing cache is an error. Java system property `bhash.packages.cache` changes the cache directory.

<a id="२-निश्चित-संस्करण-जोड़ना-add-an-exact-version"></a>

## 2. Add an exact version

Place the Bhash code below in `my-app/src/main.bhash`. Configure a compatible strict profile in `my-app/bhash.project`:

```properties
name=my-app
sources=src
nullSafety=strict
```

Add the dependency and run:

```sh
java -jar bhash-compiler.jar package add bhash-text-utils@1.0.1 --project my-app --alias text
java -jar bhash-compiler.jar deps verify my-app --offline
java -jar bhash-compiler.jar run my-app --target jvm
```

Add selects the correct index entry, fetches pinned Git sources and checks manifest/source fingerprints. It writes an ordinary exact Git dependency and `bhash.lock`. Transitive dependencies use the existing resolver. C providers retain host, checksum, HTTPS artifact URL and license checks. An HTTPS index cannot authorize local `file:` repositories. An explicit local test index may use `file:` Git repositories.

Write ordinary Bhash in the application:

```bhash
आयात उपयोगीपाठ.अभिवादन;
आयात उपयोगीपाठ.दोहराओ;
फलन मुख्य() -> शून्य {
    लिखो(अभिवादन("भारत"));
    लिखो(दोहराओ("भाष!", ३));
}
```

```text
नमस्ते, भारत!
भाष!भाष!भाष!
```

Review and commit **both** `bhash.project` and `bhash.lock`. Properties are written in deterministic order preserving manifest values, but not comments/layout. The previously locked graph must be valid. Resolution, fingerprint or provider-restore failure restores prior bytes of both files; downloaded cache may remain. Rollback does not erase intervening external-editor changes. A process crash between replacements may leave a stale lock; deliberately run `deps lock` after review. Installation executes no source/build hooks. Running the application is separate.

<a id="३-जानबूझकर-संस्करण-बदलना-update-and-reproducibility"></a>

## 3. Update and reproducibility

```sh
java -jar bhash-compiler.jar package update bhash-text-utils@1.1.0 --project my-app --alias text
java -jar bhash-compiler.jar deps restore my-app
java -jar bhash-compiler.jar deps verify my-app --offline
```

Example `1.1.0` must first be published in the selected index. Update preserves the existing alias's repository, directory and package identity. Even manually changing the index cannot redirect an installed exact version to another commit. Review the new lock diff before accepting. Compilation/editor analysis neither open the index nor update. In a new checkout, `deps restore` retrieves sources from manifest/lock without the index. Add `--offline` if source/provider caches are populated.

<a id="४-अपनी-स्रोत-संहिता-बनाना-authoring-and-packing"></a>

## 4. Authoring and packing

See the [complete library](../../packages/examples/text-utils/) and [consumer application](../../examples/package-reuse/). Manifest:

```properties
name=bhash-text-utils
kind=library
version=1.0.1
sources=src
nullSafety=strict
```

Distribution names use lowercase ASCII, at most ६४ characters; hyphens/dots are allowed. Source package/import names remain Devanagari. `LICENSE` is required; `README.md` is desirable. Externally visible declarations must be `सार्वजनिक`. Consumer/library null-safety profiles must be compatible.

```sh
java -jar bhash-compiler.jar package pack packages/examples/text-utils -o target/text-utils-release
```

Pack creates a ZIP, `SHA256SUMS` and `release-info.json` in a new directory. Only the manifest, discovered Bhash sources, binding manifest, license, optional README/NOTICE and declared provider licenses are included. `.env`, `.git`, build outputs and install scripts are not swept in with the whole directory. UTF-8 text is normalized to LF; time is fixed and every file hash is inventoried. Identical input produces identical ZIPs. Existing output directories are not overwritten. Limits are १०,००० source files, १६ MiB per file and ६४ MiB total text.

The ZIP is for reading, downloading and manual vendoring. The resolver installs **pinned Git sources**, not ZIPs or precompiled Bhash libraries. To vendor an archive, verify its checksum, extract into a local library directory and declare a path dependency. Checksums identify bytes, not publisher trust or code safety.

<a id="५-अपरिवर्तनीय-संस्करण-प्रकाशित-करना-publishing"></a>

## 5. Publishing immutable versions

Commit source, README and license first. Use a full commit hash rather than a branch/tag. Replace `OWNER`, `REPOSITORY` and `FULL_COMMIT` with real values:

```sh
java -jar bhash-compiler.jar package publish packages/examples/text-utils --index target/my-index.json --git https://github.com/OWNER/REPOSITORY.git --rev FULL_COMMIT --dir packages/examples/text-utils --description "Text helpers" --license Apache-2.0 -o target/text-utils-published
```

On Windows, place Hindi descriptions in a UTF-8 file and pass `--description-file description.txt` instead of `--description` to avoid Java command-line encoding corruption.

Publish compares local source, release text and licenses with the commit. Git repository boundaries are checked over the transitive graph. Assets are created and an entry joins the **local** index atomically. Source/metadata of the same name/version cannot change; publish a new version. Repeating an identical entry with a fresh output directory is accepted. Uncommitted source/licenses are rejected. Relative dependencies must stay in the same pinned repository; use exact Git dependencies for another repository.

Hosting is explicitly separate: publish ZIP/checksum as permanent GitHub Release assets, then submit an index-update PR/commit to the index owner's repository. The CLI creates no repository, release, push or publisher authority automatically. With an already authenticated GitHub CLI, fill in real values:

```sh
gh release create package-text-utils-1.0.1 target/text-utils-published/bhash-text-utils-1.0.1.zip target/text-utils-published/SHA256SUMS target/text-utils-published/release-info.json --repo OWNER/REPOSITORY --target FULL_COMMIT --title "bhash-text-utils 1.0.1"
```

The index owner controls publishing through Git permissions/reviews. Host the index on GitHub raw HTTPS or your own HTTPS host. Contributions to the official index use PRs. This milestone adds no central account service, publisher signatures, registry-owned namespaces, version-range solving, automatic advisories or package execution isolation.

<a id="६-निजी-सूची-और-repository-private-sources"></a>

## 6. Private indexes and sources

From a secret manager, set hostname only in `BHASH_PACKAGES_HOST` and token in `BHASH_PACKAGES_TOKEN`. Bearer credentials go only to that host/original port, not another redirect origin. Private HTTPS Git uses `BHASH_GIT_HOST` and `BHASH_GIT_TOKEN`. Git tokens enter a scoped environment, not URLs, command arguments or lockfiles. Authenticated Git redirects are disabled. Dependencies cannot select their own credentials. Do not commit tokens; grant minimum read permission. SSH/interactive helpers are not included. Index tokens do not authenticate provider artifact URLs; existing download rules apply separately.

<a id="७-लक्ष्य-और-परीक्षण-targets-and-validation"></a>

## 7. Targets and validation

Source libraries run on JVM, CLR, native and browser when their APIs/capabilities are available there. Native GC root/ownership rules are unchanged. Installation does not make C bindings available in browser/Android; matching host artifacts are required. Git sources need Git. Application programmers using complete prebuilt JVM/CLR providers need no C compiler.

```sh
python scripts/test_package_distribution.py --target jvm --target clr
python scripts/test_package_distribution.py --target native
```

The test publishes a local Git fixture/index, searches, adds, runs the application, restores elsewhere and checks offline reuse. Native uses forced GC. Linux/Windows CI and the existing weekly macOS workflow run the same example. See [existing dependency rules](../../docs/source-packages.md) for graph, lock and boundary details.
