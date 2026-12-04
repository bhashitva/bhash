<a id="संपीड़न-और-प्रकारयुक्त-बाहरी-संहिता-compression-and-typed-c-libraries"></a>

# Compression and typed C libraries

[हिन्दी संस्करण](README.md)

Compression stores data in fewer bytes. Bhash `मानक.संपीड़न` creates/decodes zlib and gzip data on JVM, .NET and native through one zlib 1.4 provider. It works on byte buffers only; buffers from files, HTTP and databases can use the same API.

Compiler distributions must contain verified provider assets for your target. Check with `java -jar bhash-compiler.jar ffi doctor compression`; this command executes no native code. If an incomplete developer build reports BH8102, obtain a provider-equipped distribution; the compiler does not automatically fetch code from the internet.

<a id="पहला-पूरा-उदाहरण-complete-example"></a>

## Complete example

The [runnable example](roundtrip.bhash) turns text into a UTF-8 buffer, compresses it with gzip and recovers the original text. Handle every Result case; an empty buffer on error is not success.

```bhash
// bhash:null-safety=strict
आयात मानक.संपीड़न;
आयात मानक.संपीड़नप्रारूप;
फलन मुख्य() -> शून्य {
    स्थिर मूल = यूटीएफ८बफ़र("नमस्ते भारत 😀");
    मिलान (संपीड़न.संपीड़ितकरो(मूल, संपीड़नप्रारूप.गज़िप, ६)) {
        विकल्प मानक.परिणाम.असफल(स्थिर दोष): { लिखो(दोष.संदेश); }
        विकल्प मानक.परिणाम.सफल(स्थिर पैक): {
            मिलान (संपीड़न.विसंपीड़ितकरो(पैक, संपीड़नप्रारूप.गज़िप, १०२४)) {
                विकल्प मानक.परिणाम.असफल(स्थिर दोष): { लिखो(दोष.संदेश); }
                विकल्प मानक.परिणाम.सफल(स्थिर खुला): { लिखो(यूटीएफ८पाठ(खुला)); }
            }
        }
    }
}
```

```sh
java -jar bhash-compiler.jar run tutorial/compression/roundtrip.bhash --target jvm
java -jar bhash-compiler.jar run tutorial/compression/roundtrip.bhash --target clr
java -jar bhash-compiler.jar run tutorial/compression/roundtrip.bhash --target native
```

<a id="विधियाँ-और-मापदंड-methods-and-parameters"></a>

## Methods and parameters

`संपीड़ितकरो(डेटा: बाइटबफ़र, प्रारूप: संपीड़नप्रारूप, स्तर: पूर्णांक)` returns `परिणाम<बाइटबफ़र, संपीड़नदोष>`. Input is limited to 8 MiB; empty buffers are valid. Levels range from 0 through 9: 0 adds framing without compression, 9 attempts greater compression. Output is limited to 16 MiB. Returned buffers belong to ordinary Bhash GC and need no C release API.

`विसंपीड़ितकरो(डेटा: बाइटबफ़र, प्रारूप: संपीड़नप्रारूप, अधिकतम: पूर्णांक)` returns the same Result type. The maximum is a **byte limit** from 1 through 16 MiB, not a character count. Choose a small required limit for untrusted compressed data. Empty decoded data is successful, but empty compressed input is corrupt.

Formats are `संपीड़नप्रारूप.जेडलिब` and `संपीड़नप्रारूप.गज़िप`. Gzip headers use time 0, OS 255 and no filename/comment; identical input, level and provider produce identical output. This is neither a ZIP archive nor a raw DEFLATE API. Exactly one stream/member is accepted; trailing bytes, a second gzip member, bad checksums and truncated input are errors.

<a id="त्रुटियाँ-errors"></a>

## Errors

`संपीड़नदोष` is an immutable record with `कोड: संपीड़नदोषकोड` and `संदेश: पाठ`. Branch on the code and show the message to users.

| Code | Meaning |
| --- | --- |
| अवैधतर्क | Invalid level, limit or format; null input in legacy mode |
| आगतसीमा | Input exceeds 8 MiB |
| निर्गतसीमा | Decoded/encoded output limit exceeded |
| दूषितडेटा | Framing, checksum, trailing bytes or truncated stream |
| शब्दकोशअसमर्थित | Stream requires a preset dictionary |
| संसाधनसीमा | Provider's bounded memory budget is unavailable |

For a second error-handling example, run the same match on `विसंपीड़ितकरो(पैक, प्रारूप, १)`. Original text longer than one byte produces `निर्गतसीमा` with no partial output. Invalid input is never automatically retried in another format. Installation/ABI/contract problems are BH8102/BH8105 diagnostics, not business errors in Result.

An error presenter is also in the [second complete example](errors.bhash):

```bhash
फलन दिखाओ(दोष: संपीड़नदोष) -> शून्य {
    लिखो(दोष.कोड.नाम, ": ", दोष.संदेश);
}
```

<a id="प्लेटफ़ॉर्म-और-जीवनकाल-platforms-and-lifetime"></a>

## Platforms and lifetime

Run the [file-compression example](files.bhash) from an empty practice directory. It creates/replaces `compression-demo-input.txt` and `compression-demo-output.gz`. It reads up to 1 MiB and checks the limit with one extra byte instead of loading a whole unknown file. Keep input/output separate. `संसाधन` closes the read handle on success, error and exceptions. This is bounded whole-buffer compression; no public streaming compression API exists yet.

Open the [compression notebook](../../editors/jupyter/compression.ipynb) with the Bhash kernel and run cells in order. Buffers remain local to functions; only scalar notebook bindings persist across cells at this stage.

Distribution targets are Linux x64 (glibc 2.35+), Windows x64 (UCRT) and macOS 14+ Apple Silicon. JVM requires Java 17+; .NET requires its supported runtime. Native executables need neither JVM nor .NET. Jupyter uses the JVM provider. External C calls are unavailable in Android and Playground/browser; imports/editing load no native module and actual calls produce explicit diagnostics. This is a synchronous bounded operation; calling inside an async function still occupies the dispatcher for the call.

GC safety copies all bytes at the boundary. C receives no Bhash heap pointer. Provider memory is limited to 32 MiB per call and 64 MiB per runtime. On opaque resources, explicit `बंदकरो()` closes every alias; GC cleanup of forgotten resources queues to the owner thread instead of running vendor destructors inside the collector.

Library authors should read the [external binding guide](../../docs/typed-c-library-bindings.en.md) and [approved design](../../docs/typed-c-interop-design.en.md).
