<a id="पाठ-के-साथ-काम-text-and-strings"></a>

# Text and strings

[हिन्दी संस्करण](01-text.md)

Split/join and JSON are available on native Linux x86-64. See [native scope, limits and GC behavior](../../docs/native-json-text.en.md). Byte buffers were outside the original native JSON milestone's profile; their subsequent implementation is documented separately in the [native bytes guide](../../docs/native-bytes.en.md).

Text is more than a count of visible letters. Bhash counts lengths and positions in Unicode scalar values. Positions start at zero; vowel marks can be separate scalars. Searching is literal, without automatic Unicode normalization or regular expressions.

[Standard-library index](README.en.md) · [Complete runnable example](examples/01-text.bhash) · [Complete example's expected output](examples/01-text.expected.txt)

Each small code block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.पाठ्य;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="length"></a>

## लंबाई (Length)

Return the number of Unicode scalar values in text. An emoji counts as one scalar even when UTF-16 uses two code units. A Devanagari vowel mark is a separate scalar; this does not count visible letters or grapheme clusters.

**Signature:**

- `पाठ्य.लंबाई(मानक: पाठ) → पूर्णांक`

```bhash
लिखो(पाठ्य.लंबाई("क😀ख"));
लिखो(पाठ्य.लंबाई("कि"));
```

**Expected output:**

```text
३
२
```

Empty text has length ०. Use this definition when calculating positions.

<a id="substring-slice"></a>

## अंश (Substring / Slice)

Return text from the inclusive start to the exclusive end without changing the original.

**Signature:**

- `पाठ्य.अंश(मानक: पाठ, आरंभ: पूर्णांक, अंत: पूर्णांक) → पाठ`

```bhash
लिखो(पाठ्य.अंश("a😀भारत", १, २));
लिखो(पाठ्य.अंश("ABCD", १, ३));
```

**Expected output:**

```text
😀
BC
```

Require ० ≤ आरंभ ≤ अंत ≤ लंबाई. Equal start and end return empty text; invalid bounds raise a catchable exception.

<a id="index-of-find"></a>

## खोजो (Index Of / Find)

Return the zero-based scalar position of the first occurrence, or -१ when the search text is absent.

**Signature:**

- `पाठ्य.खोजो(मानक: पाठ, खोज: पाठ) → पूर्णांक`

```bhash
लिखो(पाठ्य.खोजो("a😀भारत", "भारत"));
लिखो(पाठ्य.खोजो("भारत", "XYZ"));
लिखो(पाठ्य.खोजो("भारत", ""));
```

**Expected output:**

```text
२
-१
०
```

An empty search matches at ०. Check for -१ before passing the result to अंश.

<a id="contains"></a>

## है (Contains)

Report whether a smaller text occurs anywhere in a larger text. This is case-sensitive substring matching, not a whole-word search.

**Signature:**

- `पाठ्य.है(मानक: पाठ, खोज: पाठ) → तार्किक`

```bhash
लिखो(पाठ्य.है("भारत", "रत"));
लिखो(पाठ्य.है("भारत", ""));
लिखो(पाठ्य.है("ABC", "abc"));
```

**Expected output:**

```text
सत्य
सत्य
असत्य
```

An empty search always matches. Check its length first when empty input must be rejected; this matters when validating chess pieces.

<a id="starts-with"></a>

## आरंभ (Starts With)

Check whether text starts with the supplied prefix. Useful for recognizing filenames, markers or commands.

**Signature:**

- `पाठ्य.आरंभ(मानक: पाठ, खोज: पाठ) → तार्किक`

```bhash
लिखो(पाठ्य.आरंभ("नमस्ते भारत", "नमस्ते"));
लिखो(पाठ्य.आरंभ("report.txt", "REPORT"));
```

**Expected output:**

```text
सत्य
असत्य
```

An empty prefix returns true. Comparison is case-sensitive and literal.

<a id="ends-with"></a>

## अंत (Ends With)

Check whether text ends with the supplied suffix. Recognizing extensions is a common use.

**Signature:**

- `पाठ्य.अंत(मानक: पाठ, खोज: पाठ) → तार्किक`

```bhash
लिखो(पाठ्य.अंत("क्रमानुदेश.bhash", ".bhash"));
लिखो(पाठ्य.अंत("क्रमानुदेश.bhash", ".txt"));
```

**Expected output:**

```text
सत्य
असत्य
```

An empty suffix returns true. A matching suffix alone does not make a path safe or a valid file.

<a id="replace"></a>

## बदलो (Replace)

Return new text replacing every literal occurrence of the old text with the new text. The original value remains unchanged.

**Signature:**

- `पाठ्य.बदलो(मानक: पाठ, पुराना: पाठ, नवीन: पाठ) → पाठ`

```bhash
लिखो(पाठ्य.बदलो("क.*ख.*ग", ".*", " + "));
```

**Expected output:**

```text
क + ख + ग
```

The old text cannot be empty. Here .* means two actual characters, not a regular expression; empty replacement text removes matched portions.

<a id="split"></a>

## बाँटो (Split)

Split text into सूची<पाठ> using a literal separator. Empty middle and trailing portions are retained.

**Signature:**

- `पाठ्य.बाँटो(मानक: पाठ, विभाजक: पाठ) → सूची<पाठ>`

```bhash
स्थिर भाग: सूची<पाठ> = पाठ्य.बाँटो("क,,ख,", ",");
लिखो(भाग.आकार);
लिखो("[" + पाठ्य.जोड़ो(भाग, "|") + "]");
```

**Expected output:**

```text
४
[क||ख|]
```

The separator cannot be empty and is not a regular expression. Multiple spaces are not automatically treated as one separator.

<a id="join"></a>

## जोड़ो (Join)

Combine list text values with a separator between them. A useful companion to Split.

**Signature:**

- `पाठ्य.जोड़ो(मानक: सूची<पाठ>, विभाजक: पाठ) → पाठ`

```bhash
स्थिर शब्द: सूची<पाठ> = नया सूची<पाठ>{"भाष", "भारत", "ज्ञान"};
लिखो(पाठ्य.जोड़ो(शब्द, " · "));
```

**Expected output:**

```text
भाष · भारत · ज्ञान
```

The parameter is सूची<पाठ>, not an array. An empty list returns empty text; the separator may be empty.

<a id="trim"></a>

## छाँटो (Trim)

Remove Unicode White_Space characters from both ends without changing internal whitespace.

**Signature:**

- `पाठ्य.छाँटो(मानक: पाठ) → पाठ`

```bhash
लिखो("[" + पाठ्य.छाँटो("\t  नमस्ते भारत  \n") + "]");
```

**Expected output:**

```text
[नमस्ते भारत]
```

Unicode whitespace such as NBSP is removed too. Not all invisible characters are White_Space; this performs no general Unicode normalization.

<a id="to-upper-case"></a>

## बड़ाअक्षर (To Upper Case)

Convert only ASCII a–z to A–Z. Other scalars, including Devanagari and emoji, remain unchanged.

**Signature:**

- `पाठ्य.बड़ाअक्षर(मानक: पाठ) → पाठ`

```bhash
लिखो(पाठ्य.बड़ाअक्षर("e2 हिन्दी 😀"));
```

**Expected output:**

```text
E2 हिन्दी 😀
```

This is not Unicode case mapping for every language. Behavior is deterministic for ASCII markers such as chess coordinates.

<a id="to-lower-case"></a>

## छोटाअक्षर (To Lower Case)

Convert only ASCII A–Z to a–z. Devanagari text has no case change.

**Signature:**

- `पाठ्य.छोटाअक्षर(मानक: पाठ) → पाठ`

```bhash
लिखो(पाठ्य.छोटाअक्षर("HELLO हिन्दी"));
```

**Expected output:**

```text
hello हिन्दी
```

This performs neither locale-sensitive conversion nor Unicode case folding.

<a id="repeat"></a>

## दोहराओ (Repeat)

Create new text by concatenating the specified number of copies. No separator is inserted automatically.

**Signature:**

- `पाठ्य.दोहराओ(मानक: पाठ, गिनती: पूर्णांक) → पाठ`

```bhash
लिखो(पाठ्य.दोहराओ("भा", ३));
लिखो("[" + पाठ्य.दोहराओ("क", ०) + "]");
```

**Expected output:**

```text
भाभाभा
[]
```

The count cannot be negative. Results are bounded to १,०४८,५७६ UTF-16 code units. Repeating empty text returns empty text.

<a id="fixed-decimal-formatting-to-fixed"></a>

## संख्यापाठ (Fixed Decimal Formatting / To Fixed)

Format a decimal using ASCII digits and exactly the requested decimal places. This is for display; it does not convert the number to an exact decimal type.

**Signature:**

- `पाठ्य.संख्यापाठ(मानक: दशमलव, स्थान: पूर्णांक) → पाठ`

```bhash
लिखो(पाठ्य.संख्यापाठ(१२.५, २));
लिखो(पाठ्य.संख्यापाठ(०.१२५, २));
लिखो(पाठ्य.संख्यापाठ(०.३७५, २));
लिखो(पाठ्य.संख्यापाठ(-०.०, २));
```

**Expected output:**

```text
12.50
0.12
0.38
-0.00
```

Places range from ० to १५. The actual binary64 value is rounded to nearest, ties to even: ०.१२५ → 0.12 and ०.३७५ → 0.38. Other decimal literals can be approximate in binary64.

<a id="convert-digits-to-devanagari"></a>

## अंकदेवनागरी (Convert Digits to Devanagari)

Convert ASCII 0–9 in text to Devanagari ०–९. Decimal points, negative signs and other characters remain unchanged.

**Signature:**

- `पाठ्य.अंकदेवनागरी(मानक: पाठ) → पाठ`

```bhash
लिखो(पाठ्य.अंकदेवनागरी("Order 12: -3.50"));
```

**Expected output:**

```text
Order १२: -३.५०
```

This does not parse a number. Apply it to संख्यापाठ output to display fixed decimal places in Hindi.

<a id="encode-utf-8"></a>

## यूटीएफ८ (Encode UTF-8)

Encode text into a byte buffer of strict UTF-8 bytes. This is the encoding step for files or other byte-oriented data.

**Signature:**

- `पाठ्य.यूटीएफ८(मानक: पाठ) → बाइटबफ़र`

```bhash
स्थिर बाइटें: बाइटबफ़र = पाठ्य.यूटीएफ८("A😀");
लिखो(बाइटें.आकार, बाइटें[०]);
```

**Expected output:**

```text
५ ६५
```

A uses one byte and 😀 four bytes. No new BOM is added; invalid Unicode raises an exception.

<a id="decode-utf-8"></a>

## यूटीएफ८पाठ (Decode UTF-8)

Decode a UTF-8 byte buffer into text. Invalid bytes are not silently replaced with replacement characters.

**Signature:**

- `पाठ्य.यूटीएफ८पाठ(मानक: बाइटबफ़र) → पाठ`

```bhash
स्थिर बाइटें: बाइटबफ़र = पाठ्य.यूटीएफ८("नमस्ते😀");
लिखो(पाठ्य.यूटीएफ८पाठ(बाइटें));
```

**Expected output:**

```text
नमस्ते😀
```

Invalid UTF-8 raises an exception. An existing input BOM is retained in the text; encoding and decoding do not remove it automatically.
