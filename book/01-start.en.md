<a id="१-अपना-पहला-क्रमानुदेश-getting-started"></a>

# 1. Your first program

[हिन्दी संस्करण](01-start.md)

[Contents](README.en.md) · [Next chapter →](02-values-and-flow.en.md)

Suppose you are making a list of household or classroom tasks. First, ask the computer to print one line. This confirms that the editor, compiler, and execution target work together.

```bhash
फलन मुख्य() -> शून्य {
    लिखो("मेरी कार्यसूची");
}
```

`फलन` defines a named operation. The program starts at `मुख्य`. `शून्य` says that the function returns no value. `लिखो` sends a line to the output. Text inside quotation marks is printed as written. The complete example is in [hello.bhash](examples/hello.bhash).

<a id="कहाँ-चलाएँ-choose-an-environment"></a>

## Choose an environment

- Paste the complete example into the [Playground](https://play.bhashitva.org/). Choose **पूरा क्रमानुदेश (Full program)** and press **चलाएँ**. In **सरल (Statements)** mode, enter only `लिखो("मेरी कार्यसूची");`.
- In [VS Code](../editors/vscode/README.md), install the Bhash extension and a full JDK 17+. Save the file as UTF-8 with a `.bhash` extension. Choose JVM before using **Bhash: Run Project or File**.
- Install the Bhash kernel for [Jupyter](../editors/jupyter/README.md) and choose **Bhash (भाष)**. Run the complete program above in one cell. Then, in a separate notebook, run the cells of the [Hindi introductory notebook](../editors/jupyter/पहली-नोटबुक.ipynb) in order to see how declarations persist within a kernel session.

For the local command line, download a full JDK 17+ and the [prebuilt Bhash compiler](https://github.com/bhashitva/bhash/releases/tag/bhash-0.32.0). Save the example above as UTF-8 in `hello.bhash` and run this command in the same folder. Maven is needed only to build the compiler from source.

```sh
java -jar bhash-compiler-0.32.0.jar run hello.bhash --target jvm
```

For later chapters, use a repository checkout with the released JAR saved at its root; paths such as `examples/` refer to that checkout. A source build uses `target/bhash-compiler-0.1.0-SNAPSHOT.jar` instead. The compiler, VSIX, wheel and container are separate downloads; installing one does not install the others. Verify downloads against their published SHA-256 files. The [current package versions](README.en.md#offline-edition) and [download catalog](../DOWNLOADS.md) identify each package. The offline book ZIP contains source and documentation, not Java, Python, .NET, native SDKs or a cached browser runtime.

To pass a filename or another argument when running the program, write `फलन मुख्य(तर्क: पाठ[]) -> शून्य`. Arguments appear in the array in the order supplied. The [command-line arguments example](../docs/cli.md#command-line-arguments) contains a complete program and execution commands.

<a id="लक्ष्य-का-चुनाव-compilation-targets"></a>

## Compilation targets

| Target | When to choose it |
| --- | --- |
| JVM | Getting started and running console programs. Building requires a full JDK; running the resulting JAR requires Java. |
| .NET CLR | Running in a .NET environment. See [installation and target instructions](../docs/clr-target.md). |
| Native | Generating machine code for Linux x64, Windows x64, or Apple Silicon macOS. See the [SDK instructions](../docs/managed-native-toolchain.en.md). |
| Android | Build a native library inside an Android app with the [standalone starter](../tutorial/android/README.en.md). Android SDK/NDK and Gradle are separate tools; desktop Python and C providers are unavailable. |
| Browser WebAssembly | Examples that run in a browser. See [browser builds](../docs/wasm-browser.md). Choose a desktop target for examples using local files and databases. |

<a id="पहली-त्रुटि-पढ़ें-diagnostics"></a>

## Read the first error

Remove the semicolon and run again. Look for the filename, line, column, and `BH…` code in the diagnostic. An error may appear at the next token; looking one line before the reported location can help. Restore the semicolon and put your name in the message.

Different Hindi keyboards can enter the nukta and conjunct characters differently. The [Unicode identifier guide](../tutorial/unicode-identifiers/README.en.md) shows equivalent spellings and permitted join controls. For `कार्य` or the older `प्रत्येक` order in old source files, see the [syntax changes](../docs/hindi-syntax.en.md).
