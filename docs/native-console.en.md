<a id="मूल-मशीन-कंसोल-इनपुट-native-console-input"></a>

# Native console input

[हिन्दी संस्करण](native-console.md)

The existing global functions `पाठपढ़ो()` and `पढ़ो()` are available on Linux x86-64 / LLVM 18. Applications require neither JVM nor .NET. The [complete example](../examples/native/console.bhash) and [interactive factorial](../examples/factorial-console.bhash) can be built as native executables.

## पाठपढ़ो (Read text line)

`पाठपढ़ो() -> पाठ` returns the next UTF-8 line from standard input. Spaces, tabs, emoji, combining characters, embedded NUL and a leading BOM are preserved. LF, CRLF and CR line endings are removed; an empty line returns empty text. The final line is returned even without a line ending. Every subsequent call raises the catchable `इनपुट समाप्त: पाठ अपेक्षित था।`. Output is flushed before reading input so prompts are visible. A call returns immediately on CR; it need not wait for the next byte to recognize CRLF.

Malformed UTF-8 or an I/O failure produces `UTF-8 पाठ पढ़ा नहीं जा सका।`. UTF-8 decoding applies only to the complete line read. A malformed line is consumed; the next call can read the following line. JVM/CLR use the same line-local decoding: previously, buffered decoders could fail an earlier valid read because a later line was malformed. Browser CLR input still reads decoded text supplied by its host.

## पढ़ो (Read integer line)

`पढ़ो() -> पूर्णांक` reads a signed 64-bit integer from one complete line. ASCII `+`/`-` signs are optional. Digits must be entirely ASCII (`0–9`) or entirely Devanagari (`०–९`): `+42`, `-१२३` and `०` are valid; `1२`, `१2`, `1.5`, `0x10`, underscores and Arabic-Indic digits are invalid. The inclusive range is `-9223372036854775808` through `9223372036854775807`. Leading zeros are accepted. Printing directly with `लिखो` uses the ordinary Devanagari numeric display.

Whitespace is stripped from both ends according to Java `Character.isWhitespace`. NBSP (U+00A0), figure space (U+2007), narrow NBSP (U+202F) and BOM are not whitespace. Internal whitespace is rejected. This is the existing JVM/CLR console contract, distinct from the Unicode White_Space contract of standard-library text trimming.

| Condition | Catchable Hindi error |
| --- | --- |
| Empty line, invalid syntax or mixed digit scripts | `अमान्य इनपुट: एक पंक्ति में एक पूर्णांक लिखें (0-9 या ०-९)।` |
| Value outside signed 64-bit range | `पूर्णांक 64-बिट सीमा से बाहर है।` |
| EOF with no next line | `इनपुट समाप्त: एक पूर्णांक अपेक्षित था।` |
| Malformed UTF-8 or input I/O failure | `कंसोल से UTF-8 इनपुट पढ़ा नहीं जा सका।` |

Syntax is checked before range: an invalid character after a very large sequence of digits produces a syntax error. A failed numeric read still consumes the complete line.

```bhash
फलन मुख्य() -> शून्य {
    लिखो("नाम लिखें:");
    स्थिर नाम: पाठ = पाठपढ़ो();
    प्रयास {
        स्थिर संख्या: पूर्णांक = पढ़ो();
        लिखो(नाम,संख्या);
    } पकड़ो (गलती: अपवाद) {
        लिखो(गलती.संदेश);
    }
}
```

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/console.bhash --target native -o target/console
printf 'भारत😀\n+४२\n' | ./target/console
```

<a id="स्मृति-और-जाँच-memory-and-validation"></a>

## Memory and validation

The native reader's growable UTF-8 buffer is held in precise GC roots. Live text stays safe through buffer growth, returned text, nested calls and allocating `अंततः` blocks. Temporary roots unwind on exceptions; raw malloc scratch storage and borrowed interior pointers do not survive across allocation. The application owns stdin; the runtime does not close it. No arbitrary line-length limit is added; available memory and existing text limits apply.

Shared exact-output fixtures test line endings, EOF, malformed UTF-8, recovery, digit scripts, whitespace and integer boundaries on JVM/CLR/native. A 100,000-code-point line and 1,000 successful/failed reads run with forced GC. A separate pipe test waits for output after CR without sending another byte, detecting interactive blocking. C runtime tests cover closed-stdin failures and root cleanup in debug/optimized builds and Linux ASan/UBSan. Redirected input runs without JVM/.NET in a clean deployment container.
