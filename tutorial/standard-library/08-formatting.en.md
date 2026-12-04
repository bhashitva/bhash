<a id="साँचे-से-पाठ-बनाना-string-formatting"></a>

# String formatting

[हिन्दी संस्करण](08-formatting.md)

[`पाठस्वरूप.बनाओ`](../../docs/standard-library.md#portable-contracts) (Format) takes a template and list of values. It replaces template placeholders with list values and returns new `पाठ`. You can print the result, write it to a file or pass it to another function.

<a id="पहला-उदाहरण-first-example"></a>

## First example

Suppose you need a two-column receipt, with names aligned left and amounts right. Save this example in `रसीद.bhash`. Run it normally on JVM, .NET or native. In the Playground, select **पूरा क्रमानुदेश (Full program)**, paste the complete example and press **चलाएँ**.

```bhash
आयात मानक.पाठस्वरूप;

फलन मुख्य() -> शून्य {
    स्थिर नाम: पाठ = "मीरा";
    स्थिर राशि: दशमलव = २.६२५;
    स्थिर मानक: सूची<सर्ववस्तु> = नया सूची<सर्ववस्तु>{नाम, राशि};
    स्थिर पंक्ति: पाठ = पाठस्वरूप.बनाओ("|{0,-6}|{1,6:F2}|", मानक);
    लिखो(पंक्ति);
    लिखो(पाठस्वरूप.बनाओ("{{रसीद}} {0} की राशि {1:F2} है।", मानक));
}
```

```text
|मीरा  |  2.62|
{रसीद} मीरा की राशि 2.62 है।
```

<a id="स्थानचिह्न-placeholders"></a>

## Placeholders

| Template part | Meaning |
| --- | --- |
| `{0}` | First list value; `{1}` is the second. Indexes may repeat or appear in a different order. |
| `{0,6}` | At least six Unicode code points. Spaces are added before the value if needed. |
| `{0,-6}` | The same minimum width, with spaces added after the value. |
| `{1:F2}` | Two decimal places. `F0` gives no decimal places. Lowercase `f` is also valid. |
| `{1,6:F2}` | Format the number first, then apply the width. |
| `{{` and `}}` | One literal `{` and `}` in the result. |

A value longer than the width is retained in full. `😀` is one code point, while a vowel mark is a separate code point, so this width can differ from visible terminal columns. Indexes, widths and decimal places accept ASCII or Devanagari digits. Mixing scripts within one number or inserting whitespace in a placeholder is invalid. The list may contain extra values.

<a id="संख्या-और-त्रुटियाँ-numbers-and-errors"></a>

## Numbers and errors

Ordinary placeholders accept `पाठ`, `पूर्णांक`, `लघुपूर्णांक`, `बाइट`, `दशमलव`, `तार्किक` and `रिक्त`. Numbers use ASCII digits and booleans become `सत्य` or `असत्य`. Without `F`, decimals use ordinary decimal-to-text conversion. To display a class or collection, construct its desired text first.

`F0` through `F15` produce exactly that many decimal places. Integer digits remain intact and required zeros are appended. A `दशमलव`'s stored binary64 value is rounded to nearest, choosing the even digit on an exact tie. Thus `२.६२५` with `F2` produces `2.62`. `F` requires finite numeric values. Negative zero retains its sign.

Invalid indexes, unbalanced braces, invalid directives and exceeded limits raise `अपवाद`. Templates allow at most ६५,५३६ code points, each placeholder at most ६४ UTF-8 bytes excluding braces, and results at most १०,४८,५७६ code points. Width ranges from −४,०९६ to ४,०९६.
