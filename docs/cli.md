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

