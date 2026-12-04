# Bhash package index

[हिन्दी संस्करण](README-hi.md)

<a id="bhash-package-index--संकुल-सूची"></a>

[`index.json`](index.json) is a versioned, reviewable discovery index. It maps an
exact package name/version to a complete Git commit, package directory and
manifest/source fingerprints. It does not execute packages or grant native-code
capabilities. The compiler's default discovery URL points to this file on main.



[Publishing guide](../docs/package-distribution.en.md) ·
[Distribution tutorial](../tutorial/package-distribution/README.en.md)

<a id="contributions--योगदान"></a>

## Contributions

1. Commit a library with an exact semantic version, public Bhash declarations,
   `LICENSE` and preferably `README.md`.
2. Run `package publish` against a local copy of the index. Publish permanent
   release assets in the library repository if downloadable archives are wanted.
3. Open a PR containing only the new entry and its documentation. Reviewers check
   source ownership/license, immutable commit availability, description, version,
   fingerprints, transitive dependencies and any provider artifacts.
4. Existing name/version entries cannot change. Publish another version for any
   change. The index owner controls namespace allocation through repository reviews;
   a proposed name does not automatically establish ownership.



The example [`bhash-text-utils`](examples/text-utils/) is pinned to a permanent
`package-bhash-text-utils-1.0.1` tag's commit. Its distribution name is ASCII;
the imported namespace `उपयोगीपाठ` remains Devanagari. Index hashes are integrity
checks, not signatures or a guarantee that a package is safe to run.
