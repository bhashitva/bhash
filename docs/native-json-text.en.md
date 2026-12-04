<a id="मूल-मशीन-splitjoin-और-json-native-structured-text"></a>

# Native split/join and JSON (structured text)

[हिन्दी संस्करण](native-json-text.md)

The experimental Linux x86-64 / LLVM 18 target supports `पाठ्य.बाँटो`, `पाठ्य.जोड़ो`, `जेसन.पढ़ो` and `जेसन.पाठबनाओ`. Applications need neither JVM nor .NET. Existing [standard-library contracts](standard-library.md#json-data-model) and the [native profile](native-compilation-design.md) apply.

<a id="बाँटना-split-और-जोड़ना-join"></a>

## Split and join

```bhash
आयात मानक.पाठ्य उपनाम प;
फलन मुख्य() -> शून्य {
    स्थिर भाग: सूची<पाठ> = प.बाँटो("अ,,भारत😀,", ",");
    लिखो(भाग.आकार(), प.जोड़ो(भाग,"|")); // ४ अ||भारत😀|
    भाग.जोड़ो("अंत");
    लिखो(प.जोड़ो(भाग,""));
}
```

`बाँटो(मानक: पाठ, विभाजक: पाठ) -> सूची<पाठ>` selects nonoverlapping matches of a literal separator, not a regex. Leading, adjacent and trailing empty pieces are preserved. Empty input produces one empty piece. An empty separator is a catchable error: `विभाजक या बदलने वाला पाठ खाली नहीं हो सकता।`. The result is an ordinary mutable typed list.

`जोड़ो(मानक: सूची<पाठ>, विभाजक: पाठ) -> पाठ` places the separator between all pieces. An empty separator is allowed; an empty list produces empty text. A null list produces the ordinary null-reference error. Both operations preserve Unicode, supplementary characters and embedded NUL. Returned lists support ordinary indexing, mutation, iteration and runtime casts; chained calls are supported too.

<a id="पढ़ना-json-parsing"></a>

## JSON parsing

```bhash
आयात मानक.जेसन उपनाम ज;
फलन मुख्य() -> शून्य {
    स्थिर मूल: सर्ववस्तु = ज.पढ़ो("{\"नाम\":\"भारत😀\",\"अंक\":[1,2.5,true,null]}");
    स्थिर म: मानचित्र<पाठ,सर्ववस्तु> = परिवर्तित<मानचित्र<पाठ,सर्ववस्तु>>(मूल);
    स्थिर अ: सूची<सर्ववस्तु> = परिवर्तित<सूची<सर्ववस्तु>>(म["अंक"]);
    लिखो(परिवर्तित<पाठ>(म["नाम"]), परिवर्तित<दशमलव>(अ[१]), अ[३] == रिक्त);
}
```

`पढ़ो(मानक: पाठ) -> सर्ववस्तु` reads strict JSON. Runtime values are:

| JSON value | Bhash type |
| --- | --- |
| object | `मानचित्र<पाठ,सर्ववस्तु>` |
| array | `सूची<सर्ववस्तु>` |
| string | `पाठ` |
| integer lexeme | Signed 64-bit `पूर्णांक` |
| fractional/exponent lexeme | Finite binary64 `दशमलव` |
| true/false | `तार्किक` |
| null | `रिक्त` |

Parsed containers are ordinary typed collections. Even an array containing only integers has type `सूची<सर्ववस्तु>`; generic casts are invariant. Integer lexemes remain exact throughout the signed 64-bit range. Fraction/exponent lexemes round to binary64; negative zero and subnormal values are preserved. Underflow may produce signed zero.

Leading zeros, plus-prefixed numbers, non-ASCII number digits, trailing tokens/commas, duplicate keys, malformed escapes and out-of-range integers are rejected. JSON permits exponents, whereas ordinary `परिवर्तित<दशमलव>(पाठ)` has a separate strict grammar. Real overflow/nonfinite values produce the existing finite-value error.

<a id="लिखना-json-serialization"></a>

## JSON serialization

```bhash
आयात मानक.जेसन उपनाम ज;
फलन मुख्य() -> शून्य {
    स्थिर अ: सूची<सर्ववस्तु> = नया सूची<सर्ववस्तु>{१,१.०,"क😀",सत्य,रिक्त};
    स्थिर म: मानचित्र<पाठ,सर्ववस्तु> = नया मानचित्र<पाठ,सर्ववस्तु>{"डेटा":अ};
    लिखो(ज.पाठबनाओ(म));
}
```

`पाठबनाओ(मानक: सर्ववस्तु) -> पाठ` accepts null, supported scalars, arrays, lists and maps. Scalars enter ordinary `सर्ववस्तु` boxes when needed. Map keys must be text; boxed text keys in `मानचित्र<सर्ववस्तु,...>` are also available. Empty maps produce `{}` even with a different declared key type. Map insertion order is preserved.

Convert ordinary classes and exceptions to explicit data maps/lists first; there is no automatic object reflection. Records, enums and other numeric widths were outside this initial milestone; subsequent support is listed in the [native profile](native-compilation-design.md). Byte-buffer JSON support was not added by this milestone.

Real values retain a decimal/exponent marker so `१.०` is read back as `दशमलव`. Nonfinite reals are rejected. Floating-point spelling is not a canonical cross-target byte format: older Java, CLR and native formatters may differ in rare final digits or exponent presentation; values round-trip as binary64. Integer output is exact. See also [decimal formatting](native-decimals.en.md).

<a id="unicode-और-सीमाएँ-unicode-and-limits"></a>

## Unicode and limits

Native text uses UTF-8, but JSON input/output retains a **1,048,576 UTF-16 unit** limit for compatibility. A supplementary character such as 😀 occupies two units. This differs from the Unicode-scalar count of `लंबाई`. Limit failures use `जेसन पाठ सीमा से बाहर है।`.

Parser errors `अमान्य जेसन पाठ, स्थान N।` report zero-based **UTF-16** positions, not byte offsets or scalar indices. Unicode surrogate escapes must form correct pairs; an unmatched surrogate produces `अमान्य यूनिकोड पाठ।` after reading through the closing quote. Broken escape syntax/unterminated strings produce the ordinary JSON position error. Quotes/backslashes are escaped; control characters use lowercase `\u00xx`. Valid non-ASCII text and supplementary characters remain raw Unicode.

Value depth begins at 0 for the root and permits up to 64. Thus 65 nested empty containers are valid; reading a value at depth 65 is invalid JSON. Writer depth overflow uses `जेसन की गहराई सीमा पार हो गई।`. Active-path identity detects cycles: `चक्रीय संग्रह को जेसन में नहीं लिख सकते।`. Repeatedly writing a shared child in separate siblings is valid. Error precedence, boundary counts and messages are compared with managed targets.

<a id="gc-और-unwinding-precise-roots-and-cleanup"></a>

## Precise roots and cleanup

Parser input, partial maps/lists, the current key/value, scalar boxes and growing text buffers remain in precise writable roots. The writer's active path is rooted too. Managed interior pointers are not retained across allocations: offsets/scalars are preserved and source pointers are reread from root slots. Temporary buffers are managed; no unmanaged parser workspace needs manual freeing.

On failure, the C protection boundary removes abandoned parser/writer/helper root frames. The compiler also clears expression/local roots in the protected region. Outer live bindings survive. The pending exception remains rooted during allocations in `अंततः`. Unreachable partial graphs are reclaimed by the next collection rather than retained until program exit. This uses the existing precise, stop-the-world, nonmoving collector and future relocation/generation contracts.

Private ABI v9 supplies immutable structured metadata to the compiler: canonical list-of-text, list-of-universal and text-to-universal map descriptors, and four existing scalar-box GC/type descriptors. Runtime-created values use the same nominal IDs and layouts as source-created values. Existing heap layouts do not change.

<a id="जाँच-और-उदाहरण-validation-and-example"></a>

## Validation and example

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/json-text.bhash --target native -o target/json-text-native
BHASH_GC_STRESS=1 BHASH_GC_STATS=1 ./target/json-text-native
```

The example's standard output is:

```text
४ अ||भारत😀|
४४८५० ३००
{"नाम":"भारत😀","अंक":[1,2]}
[["साझा",1.0],["साझा",1.0]]
चक्रीय संग्रह को जेसन में नहीं लिख सकते।
```

On the third line, `मानचित्र` becomes a JSON object (`{}`) and the list in its `अंक` field becomes a JSON array (`[]`). The fourth line shows an array of shared nested lists.

The runnable example includes 300 nested parse/write/reparse iterations, repeated partial parse failures, split/join, shared children and cycle detection. Integration tests compare JVM/CLR output and exit status. For real JSON values, they compare numeric round-trip/type preservation rather than spelling. Forced-GC tests cover exact size/depth boundaries, supplementary characters, error offsets and allocating finally blocks during uncaught failure. Independent C tests check zero retained objects after 1,000 successful/failed nested parse cycles followed by explicit collection. Linux CI runs LLVM verification, ASan/UBSan and standalone execution in a clean container.

Native byte and buffer JSON serialization is also available: a byte becomes an integer number and a packed buffer becomes a numeric JSON array. Parsing always returns the existing integer/list types. See [native bytes](native-bytes.en.md).
