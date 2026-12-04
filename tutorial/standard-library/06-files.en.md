<a id="फ़ाइलों-के-साथ-काम-file-io"></a>

# File I/O

[हिन्दी संस्करण](06-files.md)

Run these examples in an empty practice folder. They create or replace files with fixed names under target/tutorial-files; an old file with the same name is overwritten. Parent directories are not created automatically. JVM/CLR and native Linux text operations follow OS permissions and ordinary path/symlink behavior. In browser WASM, समर्थित() is false and every other file operation raises an exception before accessing a file.

[Standard-library index](README.en.md) · [Complete runnable example](examples/06-files.bhash) · [Complete example's expected output](examples/06-files.expected.txt)

Each small code block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.फ़ाइल;
आयात मानक.पाठ्य;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="file-capability-is-supported"></a>

## समर्थित (File Capability / Is Supported)

Report whether the current target provides the file API. Use this capability check to isolate file-related work safely.

**Signature:**

- `फ़ाइल.समर्थित() → तार्किक`

```bhash
लिखो(फ़ाइल.समर्थित());
```

**Expected output — JVM/CLR:**

```text
सत्य
```

This output is for JVM/CLR; Playground/browser returns false. Support does not imply permission for every path. The complete example prints an explanatory message and returns in the browser.

<a id="file-exists-is-regular-file"></a>

## है (File Exists / Is Regular File)

Check whether a path identifies a regular file. Directories return false. Missing or inaccessible files can return false according to the OS; invalid paths raise an exception.

**Signature:**

- `फ़ाइल.है(पथ: पाठ) → तार्किक`

```bhash
फ़ाइल.पाठलिखो("target/tutorial-files/exists.txt", "नमस्ते");
लिखो(फ़ाइल.है("target/tutorial-files/exists.txt"));
लिखो(फ़ाइल.है("target/tutorial-files"));
```

**Expected output — JVM/CLR:**

```text
सत्य
असत्य
```

The first line only creates the example fixture. The file can change between है() and the next operation; handle exceptions on actual reads/writes too.

<a id="read-text-file"></a>

## पाठपढ़ो (Read Text File)

Read the entire file as strict UTF-8 text. Newlines are not changed automatically; invalid UTF-8 bytes raise an exception.

**Signature:**

- `फ़ाइल.पाठपढ़ो(पथ: पाठ) → पाठ`

```bhash
फ़ाइल.पाठलिखो("target/tutorial-files/read.txt", "नमस्ते😀");
लिखो(फ़ाइल.पाठपढ़ो("target/tutorial-files/read.txt"));
```

**Expected output — JVM/CLR:**

```text
नमस्ते😀
```

This example writes its own fixture first. Reading is bounded to १६ MiB. A UTF-8 BOM in the file is retained in decoded text.

<a id="write-text-file"></a>

## पाठलिखो (Write Text File)

Write strict UTF-8 text into a new or existing file, replacing old contents rather than appending. No value is returned.

**Signature:**

- `फ़ाइल.पाठलिखो(पथ: पाठ, मानक: पाठ) → शून्य`

```bhash
फ़ाइल.पाठलिखो("target/tutorial-files/write.txt", "पुराना");
फ़ाइल.पाठलिखो("target/tutorial-files/write.txt", "नया😀");
लिखो(फ़ाइल.पाठपढ़ो("target/tutorial-files/write.txt"));
```

**Expected output — JVM/CLR:**

```text
नया😀
```

No BOM or newline is added automatically. Encoded bytes are bounded to १६ MiB; create the parent directory first. Data rejected during validation leaves the old file unchanged, but an I/O failure during writing can leave partial output.

<a id="read-bytes"></a>

## बाइटपढ़ो (Read Bytes)

Return the complete file as a raw byte buffer. Each element is a byte and size counts bytes, not characters.

**Signature:**

- `फ़ाइल.बाइटपढ़ो(पथ: पाठ) → बाइटबफ़र`

```bhash
स्थिर मूल: बाइटबफ़र = नया बाइटबफ़र{परिवर्तित<बाइट>(०), परिवर्तित<बाइट>(२५५)};
फ़ाइल.बाइटलिखो("target/tutorial-files/read.bin", मूल);
स्थिर पढ़ी: बाइटबफ़र = फ़ाइल.बाइटपढ़ो("target/tutorial-files/read.bin");
लिखो(पढ़ी.आकार, पढ़ी[०], पढ़ी[१]);
```

**Expected output — JVM/CLR:**

```text
२ ० २५५
```

Reading is bounded to १६ MiB. No encoding is inferred; decode explicitly with पाठ्य.यूटीएफ८पाठ when UTF-8 is required.

<a id="write-bytes"></a>

## बाइटलिखो (Write Bytes)

Write a byte buffer unchanged into a file. A new file may be created and existing contents are replaced. No value is returned.

**Signature:**

- `फ़ाइल.बाइटलिखो(पथ: पाठ, मानक: बाइटबफ़र) → शून्य`

```bhash
स्थिर बाइटें: बाइटबफ़र = पाठ्य.यूटीएफ८("भारत😀");
फ़ाइल.बाइटलिखो("target/tutorial-files/write.bin", बाइटें);
लिखो(पाठ्य.यूटीएफ८पाठ(फ़ाइल.बाइटपढ़ो("target/tutorial-files/write.bin")));
```

**Expected output — JVM/CLR:**

```text
भारत😀
```

The bound is १६ MiB. This is not an atomic-replacement, streaming or append API. File handles close on success and failure.

<a id="मूल-मशीन-लक्ष्य-native-target"></a>

## Native target

On native Linux, `समर्थित`, `है`, `पाठपढ़ो` and `पाठलिखो` provide the same text behavior. `बाइटबफ़र` and binary operations are also available on native Linux; see the [native bytes guide](../../docs/native-bytes.en.md). See the [native text-only example](../../examples/native/files.bhash) and [limits and errors](../../docs/native-files.en.md).
