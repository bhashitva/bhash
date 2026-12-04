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

<a id="ऑफ़लाइन-संस्करण-बनाना"></a>

## Build the offline edition

Use Git, Python 3.12, and Node.js to build a PDF and offline ZIP from a committed Git revision. This example uses version `1.1.0`. The default export language is Hindi; `--language en` selects English. Use separate output directories when building both editions so each retains its own `SHA256SUMS`.

```sh
python -m pip install -r book/requirements.txt
python -m playwright install chromium
npm pack @fontsource/noto-sans-devanagari@5.3.0
python scripts/check_book.py
python scripts/build_book.py --version 1.1.0 --font-package fontsource-noto-sans-devanagari-5.3.0.tgz
python scripts/build_book.py --language en --version 1.1.0 --font-package fontsource-noto-sans-devanagari-5.3.0.tgz --output target/book-en
```

On Linux, use `python -m playwright install --with-deps chromium` for Chromium's system dependencies. Pass `--revision` to read another committed revision. Results appear in `target/book/`. The PDF and ZIP identify their source revision. PDF build-time metadata can vary.

In GitHub Actions, run **Hindi book exports** to obtain files for the same revision and version. Before publishing, inspect vowel marks, conjuncts, code, and page numbers in the PDF. Follow a contents link to a chapter, then a reference section, then a complete source example. The build checks every local PDF destination. External website links are marked as online.

Extract the ZIP and open tutorials and examples from `index.html` with the internet disconnected. Check each page's language and reciprocal edition link. In a PDF, a switch to another edition opens that edition's online source instead of appending its text in the other language. English files use `bhash-book-<version>-en`; Hindi filenames retain `bhash-book-<version>-hi`. Create a GitHub release at the same revision using `book-hi-<version>` and attach the PDF, ZIP, and `SHA256SUMS`. Leave the option to mark it as the latest compiler release unselected. When a new book is published, update both download links in the contents.
