<a id="मूल-मशीन-फ़ाइलें-native-file-io"></a>

# Native file I/O

[हिन्दी संस्करण](native-files.md)

The text operations of `मानक.फ़ाइल` are available on Linux x86-64 / LLVM 18. Generated executables require neither JVM nor .NET. The [complete example](../examples/native/files.bhash) reads/writes a UTF-8 JSON file and executes `अंततः` on failures.

## समर्थित (Is supported), है (Is regular file)

`फ़ाइल.समर्थित() -> तार्किक` returns true on native. `फ़ाइल.है(पथ: पाठ) -> तार्किक` returns true for a regular file and false for a directory or missing path. Symlinks follow ordinary OS rules. Inaccessible paths can also return false according to the OS. A file can change between `है` and the next operation. In the browser, समर्थित is false and other file operations raise a catchable unsupported error.

## पाठपढ़ो (Read text), पाठलिखो (Write text)

```bhash
आयात मानक.फ़ाइल उपनाम फ;
फलन मुख्य() -> शून्य {
    फ.पाठलिखो("state.txt", "भारत😀\r\n");
    लिखो(फ.पाठपढ़ो("state.txt"));
}
```

`पाठपढ़ो(पथ: पाठ) -> पाठ` reads the complete file as strict UTF-8. `पाठलिखो(पथ: पाठ, मानक: पाठ) -> शून्य` creates a file or replaces its old contents. It does not append or perform atomic replacement. BOM/newline characters are neither added nor removed automatically; CRLF, embedded NUL and supplementary Unicode characters are preserved. Unicode paths are valid, but empty paths and embedded NUL are invalid. Relative paths resolve against the process's working directory. Create the parent directory first.

The bound is **16 MiB of encoded bytes**, not characters; exactly 16 MiB is valid. The read limit applies to the actual stream, not just its initially reported file size. Write input/path validation precedes truncation. OS write/close failure can leave partial output; durability/fsync is not guaranteed. OS permissions and symlink behavior apply; this API is not a filesystem sandbox.

<a id="त्रुटियाँ-errors"></a>

## Errors

These catchable `अपवाद` messages match JVM/CLR:

| Condition | Message |
| --- | --- |
| Empty/NUL path | `अमान्य फ़ाइल पथ।` |
| Missing/inaccessible/unreadable source | `फ़ाइल पढ़ी नहीं जा सकी।` |
| Invalid UTF-8 file | `अमान्य UTF-8 बाइटबफ़र।` |
| Encoded file >16 MiB | `फ़ाइल १६ MiB सीमा से बड़ी है।` |
| Destination/open/write/close failure | `फ़ाइल लिखी नहीं जा सकी।` |

OS-specific permissions, special files and concurrent changes can affect outcomes. Error categories/messages are portable; host OS error strings are not part of the public contract.

<a id="स्मृति-और-handles-memory-and-handles"></a>

<a id="स्मृति-और-हैंडल-memory-and-handles"></a>

## Memory and handles

Read buffers and path copies are GC-managed and protected by precise writable roots. A read handle is registered on the exception-cleanup stack and closes on limit/validation failures and unwinding. For writes, validation/allocation completes before open; no GC allocation occurs between write and close. Handles close on success and failure. User code never receives these handles and needs no manual close/free.

`बाइटपढ़ो`, `बाइटलिखो` and `बाइटबफ़र` are now also available on native; see the [bytes and binary I/O guide](native-bytes.en.md). The same 16 MiB, path and error rules apply.

<a id="जाँच-validation"></a>

## Validation

Linux CI compares native/JVM/CLR output, Unicode filenames, BOM/NUL/CRLF, overwritten/empty files, missing paths, directories, malformed UTF-8 and exact/over-limit byte sizes. Runtime tests cover strict UTF-8 rejection, repeated oversized reads, `/dev/full` close failures, descriptor counts and forced-GC cleanup in debug/optimized builds and ASan/UBSan. The standalone JSON/file example runs without JVM/.NET in a clean container.
