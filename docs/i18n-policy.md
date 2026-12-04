# Documentation language policy

[हिन्दी संस्करण](i18n-policy-hi.md)

The project maintains separate Hindi and English editions. A page is a translation pair only when both complete editions are tracked in [the pair registry](i18n/pairs.json). This registry is explicit because older files use several naming conventions. Existing public URLs must remain stable: new English companions to established Hindi pages normally use `.en.md`; new Hindi companions to established English pages normally use `-hi.md`. Existing pairs keep their filenames.

## Authoring rules

1. Write one language per document. In Hindi introduce technical terms in Hindi with the original English term in parentheses at first use. Use संहिता for library. Preserve identifiers, commands, source code, paths, version numbers and expected output. Do not treat an English term in a technical glossary as mixed-language narrative.
2. Maintain equivalent technical content, section ordering and code examples in both editions. Do not replace a full translation with a summary. Add a reciprocal language switch close to the title.
3. Link ordinary Markdown references to the matching-language edition using relative paths. Explicit language switches may link to the other edition of the **same** page; do not use them for ordinary navigation. Shared source files, examples, images, licenses and external sites retain their existing links.
4. Keep stable section anchors (explicit IDs where necessary) in both editions. Preserve established public URLs. Do not rely on a generated website redirect to repair a wrong GitHub Markdown link.
5. Register a pair after editorial review; update both editions in the same change. Every new documentation page needs a complete reviewed counterpart; never create an empty translation or silently discard text. The checker reports unregistered documents and rejects incorrect navigation between registered pairs. CI requires strict completion for every documentation change.
6. Generated references must be localized through their generator and data, not by hand-editing output. Maintain download rows in `DOWNLOADS.md`, then run `python scripts/sync_downloads_hi.py` and commit both catalogs.

## Check and preview

```sh
python -m pip install -r book/requirements.txt
python scripts/sync_downloads_hi.py --check
python scripts/check_doc_languages.py
python scripts/check_doc_languages.py --require-complete
python scripts/build_docs_site.py
python scripts/check_doc_layout.py
```

The strict completion command must pass before merging documentation changes. Automated checks do not establish translation accuracy; review terminology and semantic parity separately. The build publishes paired pages with language-specific navigation. The root page offers a language choice; separate searchable catalogs contain all Hindi and all English editions.

The checker report inventories every tracked Markdown document with its path, byte count, SHA-256 content hash, status, and registered counterpart. It also reports missing source targets and section anchors using the publication renderer, and differences between paired fenced examples. Strict completion rejects any of these defects as well as unpaired pages. Refresh `docs/i18n/inventory.json` with `--report docs/i18n/inventory.json` after staging new documents so Git includes them in the inventory. Code parity checks supplement a review of tables, inline identifiers, expected outputs, and technical meaning.

The layout checker opens every registered edition at widths of 320, 375, 768, and 1280 pixels. It rejects page-level horizontal overflow, an incorrect HTML language, or a missing rendered reciprocal switch/alternate, or navigation preceding article content on phones. It also checks language-specific catalogs and search. Install the pinned Playwright browser with `python -m playwright install --only-shell chromium`; alternatively, use `--browser-channel msedge` with an installed Microsoft Edge. Review rendered screenshots as well as these automated checks.

See the [English documentation index](index.en.md) and the [publishing instructions](documentation-publishing.md).
