# Bhash command-line compiler

[हिन्दी संस्करण](cli-hi.md)

Download the compiler JAR and its SHA-256 checksum from the first entry in
[Standalone compiler downloads](../DOWNLOADS.md#standalone-compiler).
Install a full JDK 17 or newer and make sure `java -version` reports that JDK.
The JAR includes the compiler, standard library, and dependencies. Maven is
needed only when building the compiler from source.

Verify the checksum using the original filenames. Replace `VERSION` with the
version you downloaded.

| Platform | Command |
| --- | --- |
| Linux | `sha256sum -c bhash-compiler-VERSION.jar.sha256` |
| macOS | `shasum -a 256 -c bhash-compiler-VERSION.jar.sha256` |
| Windows PowerShell | `Get-FileHash .\bhash-compiler-VERSION.jar -Algorithm SHA256` and compare the result with the published checksum |

After verification, save the JAR as `bhash-compiler.jar` for the examples below.

Save this as `hello.bhash`:

```bhash
फलन मुख्य() -> शून्य {
    लिखो("नमस्ते, दुनिया!");
}
```

```sh
java -jar bhash-compiler.jar run hello.bhash --target jvm
java -jar bhash-compiler.jar compile hello.bhash --target jvm -o hello.jar
java -jar hello.jar
```

Use `check hello.bhash` for syntax diagnostics or `targets` to list the
targets. You can pass a project directory or `bhash.project` in place of
the source file. The same compiler supports additional targets with their
respective toolchains. See [.NET](clr-target.md),
[native](managed-native-toolchain.en.md), and [browser WebAssembly](wasm-browser.md).

## Emit Hindi assembly during native compilation

On Windows and Linux x86-64, add `--emit-hasm` to `compile --target native`.
Use a compiler built from this source tree and a working [native LLVM 18
toolchain](managed-native-toolchain.en.md). The Hindi vocabulary is bundled
in the compiler JAR.

```sh
java -jar bhash-compiler.jar compile examples/factorial.bhash --target native --debug --emit-hasm -o build/factorial
```

This writes `build/factorial.hasm` before assembling and linking
`build/factorial`. On Windows use `-o build/factorial.exe` for the same
listing name. If you leave out `-o`, the listing follows the default native
output path. An existing listing at that path is replaced.

The compiler writes the UTF-8 listing directly in Devanagari using the
[Hi-Assembly vocabulary](https://github.com/bhashitva/Hi-Assembly-x86-64).
The header, instructions, registers, labels, directives and comments use
Hindi names. In factorial, find `फलन०:` and the loop at `.खंड२_१:`.
Search for `सच्चिह्न-गुणा` to see the multiplication. The
`--debug` option keeps source locations and disables optimization. Without it,
LLVM can inline functions or fold constants before emitting the listing.

The compiler writes the listing from the same Intel assembly that Clang
assembles into the program object. The listing includes compiler-generated
helpers. Lines beginning with `;@` hold directives such as `;@ .कोड` and
literal data. Ordinary comments start with `;`. For names without a Hindi
alias, `चिह्न{…}` records the original character codes in Devanagari digits.
Inside quoted data, `\{…}` preserves the original characters the same way.
Separately compiled runtime code and linked libraries appear only in the
final executable.
The flag is available for native compilation on x86-64 only. Use the
[executable reader](https://github.com/bhashitva/Hi-Assembly-x86-64/blob/main/docs/PROGRAMS.md#start-with-an-existing-executable)
to inspect the linked code.

## Command-line arguments

Declare `फलन मुख्य(तर्क: पाठ[]) -> शून्य` to receive the arguments in order,
starting at index zero and excluding the executable, JAR or DLL name. Empty
strings are kept. Without arguments the array is empty. The same parameter is
available on `असमकालिक फलन मुख्य`. For an entry point that takes no arguments,
keep `फलन मुख्य() -> शून्य`.

```bhash
फलन मुख्य(तर्क: पाठ[]) -> शून्य {
    प्रत्येक (तर्क में तर्कांश: पाठ) {
        लिखो(तर्कांश);
    }
}
```

Save the example as `args.bhash`. Place compiler options before `--`, and quote a value that contains spaces.

```sh
java -jar bhash-compiler.jar run args.bhash --target jvm -- input.txt 'two words'
java -jar bhash-compiler.jar compile args.bhash --target jvm -o args.jar
java -jar args.jar input.txt 'two words'
```

Both launches print `input.txt` and `two words` on separate lines. For .NET, append
the arguments after `dotnet path/to/BhashProgram.dll`. For native, append them after
the executable. The native launcher reserves `--bhash-license` and
`--bhash-build-info` when supplied as the sole argument. The Playground and
Jupyter supply an empty array. On Windows,
`java.exe` can replace characters outside its active code page before Bhash receives
the arguments. A directly launched .NET or native build accepts Unicode arguments
through the Windows Unicode command line.

## Package workflow

`package search/info/add/update/pack/publish` is available in the current compiler. See the [Package distribution guide](package-distribution.en.md). Publishing creates a local index and distribution artifacts; uploading them to a public host is a separate step.

