<a id="षोडशाधारी-पूर्णांक-और-स्थिरांक-hexadecimal-integers-and-constants"></a>

# Hexadecimal integers and top-level constants

[हिन्दी संस्करण](README.md)

In the [Bhash Playground](https://play.bhashitva.org/), choose **षोडशाधारी संख्या और स्थिरांक · Hex & constants** under **उदाहरण** (Examples). The editor switches to **पूरा क्रमानुदेश** (Full program). Press **चलाएँ** (Run). The program needs no input or imports.

The four bytes of `0xFFAD4567` encode opacity, red, green and blue in that order. The program prints the integer in decimal, then extracts the three color channels.

[hex-constants.bhash](../../book/examples/hex-constants.bhash)

```bhash
संकुल रंग;

निजी स्थिर मुखौटा: पूर्णांक = 0xFF;
स्थिर रंगमान: पूर्णांक = 0xFFAD4567;
सार्वजनिक स्थिर नीला: पूर्णांक = रंगमान & मुखौटा;

फलन मुख्य() -> शून्य {
    स्थिर लाल = (रंगमान >> १६) & मुखौटा;
    स्थिर हरा = (रंगमान >> ८) & मुखौटा;
    लिखो(रंगमान);
    लिखो("RGB", लाल, हरा, नीला);
}
```

Compare the two lines with the expected output.

[hex-constants.expected.txt](../../book/examples/hex-constants.expected.txt)

```text
४२८९५४५५७५
RGB १७३ ६९ १०३
```

## Reading the digits

Start a hexadecimal integer with `0x` or `0X`. Follow it with at least one ASCII digit (`0`–`9`) or letter (`A`–`F` or `a`–`f`). Each digit represents four bits. The two digits in `0xFF` represent eight bits set to one, giving `15 × 16 + 15 = 255`.

The mask `मुखौटा` keeps the lowest eight bits when you use `&`. That gives `0x67` (103) for blue. Shifting right by eight bits brings `0x45` (69) into the lowest byte. Shifting by sixteen brings `0xAD` (173) there. Try changing the last two digits to `00` and run again. Only blue changes among the three channels.

The prefix changes how you write the integer. The signed 64-bit range is still `-0x8000000000000000` through `0x7FFFFFFFFFFFFFFF`. A bare `0x`, a Devanagari digit after the prefix, or a value outside this range causes a compile-time error.

## Sharing a constant

Declare top-level constants outside functions. Each needs an explicit type and an initializer the compiler can evaluate, such as `रंगमान & मुखौटा`. The compiler can infer the types of the local bindings `लाल` and `हरा` inside `मुख्य`.

| Declaration | Where the name is available |
| --- | --- |
| `निजी स्थिर मुखौटा` | Only in the declaring file |
| `स्थिर रंगमान` | In every file of the `रंग` package |
| `सार्वजनिक स्थिर नीला` | In the package and in other packages that use it |

In a second file starting with `संकुल रंग;`, a function can read `रंगमान` directly. In a different package, use `रंग.नीला` or put `आयात रंग.नीला;` before the functions and use `नीला` directly. The public value can depend on private names while keeping those names local to their original file.

See the [declaration rules](../../docs/language-spec.md#section-4) and [bitwise operators](../../docs/bitwise.md).
