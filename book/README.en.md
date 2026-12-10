<a id="भाष-में-प्रोग्रामिंग-programming-with-bhash"></a>

# Programming with Bhash

[हिन्दी संस्करण](README.md)

This book follows one journey, from writing your first program in Devanagari to running a tested web service. We start with a small task list: calculations and decisions first, then lists and records, then JSON data, and finally an HTTP service backed by a database.

If you are programming for the first time, read the chapters in order. In each chapter, predict a result, run the example, and make a small change. If you know another language, the English names in parentheses in the Hindi edition help identify familiar concepts. Write two tests of your own before looking at exercise answers.

<a id="ऑफ़लाइन-संस्करण"></a>

## Offline edition

<!-- release-docs:start -->
Release preparation: the new packages are pending publication; use a source build until they are available.

This edition targets **Bhash compiler 0.33.0**. Book exports use the compiler version; older independently numbered editions remain in the [download archive](../DOWNLOADS.md).

| Package | Package version |
| --- | --- |
| Compiler JAR | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/bhash-0.33.0) |
| VS Code VSIX | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/vscode-0.33.0) |
| Jupyter wheel | [0.1.21](https://github.com/bhashitva/bhash/releases/tag/jupyter-0.1.21) |
| Playground container | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/playground-0.33.0) |
| C-library providers | [1.0.0](https://github.com/bhashitva/bhash/releases/tag/ffi-providers-1.0.0) |

- हिन्दी: [PDF](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-hi.pdf) · [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-hi-offline.zip)
- English: [PDF](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-en.pdf) · [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-en-offline.zip)
- API: [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-api-reference-0.33.0.zip) · [SHA-256](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-documentation-0.33.0-SHA256SUMS)
<!-- release-docs:end -->

Both editions include the Python interoperability release. The PDF contains chapters and their references, the API reference in the corresponding language, tutorials, and complete code examples. Chapter links lead directly to the correct appendix section or file. For original runnable files, extract the ZIP and open `index.html` in a browser.

<a id="विषय-सूची"></a>

## Contents

| Chapter | What you will build or understand |
| --- | --- |
| [1. Your first program](01-start.en.md) | First results in Playground, VS Code, CLI, and Jupyter |
| [2. Values, calculations, and decisions](02-values-and-flow.en.md) | Types, input, conditions, loops, and selection |
| [3. Functions and collections](03-functions-and-collections.en.md) | Dividing work, recursion, lists, maps, lambdas, and closures |
| [4. Modeling data and objects](04-modeling.en.md) | Records, enums, classes, interfaces, generics, conversions, and null safety |
| [5. Libraries and safe resources](05-libraries-and-resources.en.md) | Text, math, time, JSON, bytes, files, exceptions, and cleanup |
| [6. Projects, testing, and debugging](06-projects-and-testing.en.md) | Packages, lockfiles, configuration, automated tests, and the VS Code debugger |
| [7. Networking, databases, and asynchronous work](07-io-and-async.en.md) | HTTP, SQL, migrations, awaiting, timeouts, and cancellation |
| [8. A complete web service and distribution](08-build-an-application.en.md) | Typed APIs, ORM, OpenAPI, authentication, testing, and publishing |

To find a type's constructors, methods, parameters, and return values, open the [standard-library API reference](../tutorial/standard-library/reference/README.en.md). Choose a topic, open the type's page, and inspect its examples. For step-by-step learning, read the [topic tutorials](../tutorial/README.en.md). More introductory exercises are in the [classroom lessons](../lessons/README.en.md). Precise language rules are in the [language specification](../docs/language-spec.md).

Practice mean, median, and variance on decimal lists with [Python on a local JVM](../docs/python-interop.en.md).

This is a living book. Review the effects of new public features, changed syntax, and new targets in the order described in the [book maintenance instructions](MAINTAINING.en.md).

[Start the first chapter →](01-start.en.md)
