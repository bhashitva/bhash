<a id="जेसन-डेटा-पढ़ना-और-बनाना-json-parsing-and-serialization"></a>

# JSON parsing and serialization

[हिन्दी संस्करण](04-json.md)

Split/join and JSON are available on native Linux x86-64. See [native scope, limits and GC behavior](../../docs/native-json-text.en.md). Byte buffers were outside the original native JSON milestone's profile; their subsequent implementation is documented separately in the [native bytes guide](../../docs/native-bytes.en.md).

JSON is a data format, not executable code. जेसन.पढ़ो returns सर्ववस्तु; check its actual type or cast explicitly before using it. Digits inside JSON text must be ASCII even if Bhash source code uses Devanagari digits.

[Standard-library index](README.en.md) · [Complete runnable example](examples/04-json.bhash) · [Complete example's expected output](examples/04-json.expected.txt)

Each small block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.जेसन;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="parse-json"></a>

## पढ़ो (Parse JSON)

Convert valid JSON text into Bhash values: object becomes मानचित्र<पाठ,सर्ववस्तु>, array सूची<सर्ववस्तु>, string पाठ, an integer lexeme पूर्णांक, fraction/exponent दशमलव, boolean तार्किक, and null रिक्त.

**Signature:**

- `जेसन.पढ़ो(मानक: पाठ) → सर्ववस्तु`

```bhash
स्थिर मूल: सर्ववस्तु = जेसन.पढ़ो("{\"नाम\":\"सीमा\",\"अंक\":[21,22]}");
स्थिर छात्र: मानचित्र<पाठ,सर्ववस्तु> = परिवर्तित<मानचित्र<पाठ,सर्ववस्तु>>(मूल);
स्थिर अंक: सूची<सर्ववस्तु> = परिवर्तित<सूची<सर्ववस्तु>>(छात्र["अंक"]);
लिखो(परिवर्तित<पाठ>(छात्र["नाम"]), अंक.आकार, परिवर्तित<पूर्णांक>(अंक[०]));
स्थिर प्रकार: सूची<सर्ववस्तु> = परिवर्तित<सूची<सर्ववस्तु>>(जेसन.पढ़ो("[1,1.0,true,null]"));
लिखो(प्रकारहै<पूर्णांक>(प्रकार[०]), प्रकारहै<दशमलव>(प्रकार[१]), प्रकारहै<तार्किक>(प्रकार[२]), प्रकार[३] == रिक्त);
```

**Expected output:**

```text
सीमा २ २१
सत्य सत्य सत्य सत्य
```

The JSON string contains 1 and 1.0 rather than the source literals १ and १.०. Invalid JSON, duplicate keys, trailing commas, extra tokens, non-ASCII digits, invalid Unicode, out-of-range integers and non-finite numbers are rejected. Signed 64-bit integers remain exact. Input is bounded to १,०४८,५७६ UTF-16 code units and recursive depth to ६४. An incorrect cast can also raise an exception; check external data types first.

<a id="stringify-json-serialize"></a>

## पाठबनाओ (Stringify JSON / Serialize)

Convert a supported Bhash value into JSON text. Strings receive quotes/escaping, booleans become true/false, and integers use exact ASCII digits.

**Signature:**

- `जेसन.पाठबनाओ(मानक: सर्ववस्तु) → पाठ`

```bhash
स्थिर वस्तु: मानचित्र<पाठ,सर्ववस्तु> = नया मानचित्र<पाठ,सर्ववस्तु>{"नाम":"सीमा", "अंक":नया सूची<पूर्णांक>{१,२}};
लिखो(जेसन.पाठबनाओ(वस्तु));
लिखो(जेसन.पाठबनाओ(नया सूची<सर्ववस्तु>{सत्य, असत्य, रिक्त}));
लिखो(जेसन.पाठबनाओ(९२२३३७२०३६८५४७७५८०७));
लिखो(प्रकारहै<दशमलव>(जेसन.पढ़ो(जेसन.पाठबनाओ(१.०))));
```

**Expected output:**

```text
{"नाम":"सीमा","अंक":[1,2]}
[true,false,null]
9223372036854775807
सत्य
```

Arrays, lists, byte buffers and text-keyed maps are supported. Map insertion order is retained; convert class instances, records and enums to supported values first. Cyclic collections raise an exception, while sharing one child in two places is valid. Output is bounded to १,०४८,५७६ UTF-16 code units and depth to ६४. Decimal spellings can differ across targets; this is not a canonical byte format. An external JavaScript Number can lose large-integer precision even when Bhash wrote the integer exactly.
