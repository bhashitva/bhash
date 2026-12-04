<a id="मूल-मशीन-लघुपूर्णांक-native-signed-32-bit-integer"></a>

# Native signed 32-bit integers

[हिन्दी संस्करण](native-int32.md)

`लघुपूर्णांक` is available on Linux x86-64 / LLVM 18 with the inclusive range **−2,147,483,648 through 2,147,483,647**. It is a distinct logical type from `पूर्णांक` (signed 64-bit) and `बाइट` (unsigned 8-bit). Generated executables require neither JVM nor .NET. See the [complete GC example](../examples/native/int32.bhash).

<a id="परिवर्तन-conversions"></a>

## Conversions

Smaller integer types require explicit conversion. Integer literals remain `पूर्णांक`; `स्थिर क: लघुपूर्णांक = १;` produces the existing shared type error.

```bhash
फलन मुख्य() -> शून्य {
    स्थिर छोटा: लघुपूर्णांक = परिवर्तित<लघुपूर्णांक>("-२१४७४८३६४८");
    स्थिर बड़ा: पूर्णांक = परिवर्तित<पूर्णांक>(छोटा);
    लिखो(छोटा,बड़ा,परिवर्तित<पाठ>(छोटा));
    लिखो(परिवर्तित<लघुपूर्णांक>(३.९),परिवर्तित<लघुपूर्णांक>(-०.९));
}
```

```text
-२१४७४८३६४८ -२१४७४८३६४८ -2147483648
३ ०
```

Narrowing from `पूर्णांक`/`बाइट` checks range. Widening `लघुपूर्णांक` to `पूर्णांक` is safe for every value; conversion to `बाइट` is valid only for 0–255. Conversion from `लघुपूर्णांक` to `दशमलव` is exact because binary64 represents every signed 32-bit integer. Text conversion produces ASCII digits; direct `लिखो` uses ordinary Devanagari display.

A decimal first **truncates toward zero** to a signed 64-bit integer, then undergoes a 32-bit range check. Thus `2147483647.9` and `-2147483648.9` are accepted. NaN, infinity and decimals outside signed 64-bit bounds first produce the existing numeric error.

Text first passes through the existing integer grammar and 64-bit parser, then narrows. An optional ASCII sign and a single digit script (ASCII or Devanagari) are accepted. Whitespace, decimal points and mixed scripts are rejected. An invalid suffix after very large digits produces a syntax error before overflow, matching JVM/CLR.

| Condition | Catchable error |
| --- | --- |
| 64-bit integer outside 32-bit range | `लघुपूर्णांक परिवर्तन सीमा से बाहर है।` |
| Initial decimal-to-64-bit conversion fails | `संख्यात्मक परिवर्तन सीमा से बाहर है।` |
| Invalid text integer grammar | `अमान्य पूर्णांक पाठ।` |
| Valid integer text outside signed 64-bit range | `पूर्णांक 64-बिट सीमा से बाहर है।` |
| Converting a small integer outside 0–255 to byte | `बाइट परिवर्तन सीमा से बाहर है।` |

<a id="गणना-और-चयन-promotion-and-selection"></a>

## Promotion and selection

Arithmetic, bitwise and unary numeric operations promote small integers to `पूर्णांक`. `2147483647 + 1` produces `2147483648`, not 32-bit wrapping. Storing the result back in `लघुपूर्णांक` requires explicit checked conversion. Shifts use the 64-bit `count & 63` rule. Function parameters and returns retain declared types; overload resolution also distinguishes `लघुपूर्णांक` from `पूर्णांक`.

`चयन` accepts a signed 32-bit selector and constant labels in that range. An out-of-range label is a compile-time error. Existing grouped-label, default and scope rules apply.

<a id="सर्ववस्तु-और-संग्रह-boxing-unboxing-and-collections"></a>

## Boxing, unboxing and collections

```bhash
फलन मुख्य() -> शून्य {
    स्थिर छोटा: सर्ववस्तु = परिवर्तित<लघुपूर्णांक>(२);
    स्थिर बड़ा: सर्ववस्तु = २;
    लिखो(प्रकारहै<लघुपूर्णांक>(छोटा),प्रकारहै<पूर्णांक>(छोटा),छोटा==बड़ा);
    लिखो(परिवर्तित<लघुपूर्णांक>(छोटा));
}
```

```text
सत्य असत्य असत्य
२
```

Boxed `लघुपूर्णांक`, `पूर्णांक` and `बाइट` are distinct runtime types. Two boxed small integers with the same value are value-equal, but boxes of small and 64-bit integers are unequal. Universal map keys retain this distinction. Unboxing requires the exact type: `परिवर्तित<पूर्णांक>(छोटा)` produces `रनटाइम प्रकार परिवर्तन असफल हुआ।`. Unbox first, then perform numeric conversion if needed. Primitive unboxing of null also fails.

Fields, constructors, virtual/interface methods, parameters, returns, arrays, jagged arrays, lists, map keys/values and snapshots preserve the type. Default fields/array elements are zero. `सूची<लघुपूर्णांक>` and `सूची<पूर्णांक>` are different collection types. JSON writing serializes small integers and their boxes as integer numbers. JSON parsing's existing numeric-type contract is unchanged; parsed numbers retain their previous types.

<a id="स्मृति-और-जाँच-memory-layout-and-validation"></a>

## Memory layout and validation

Private ABI v11 reserves scalar kind 8 and boxed membership ID −8. Current native ABI registers, fields and scalar collection elements use eight-byte carriers; a small integer is sign-extended and its logical value stays in 32-bit range. This does not promise packed four-byte array/field storage. Layout optimization may be a separate future milestone.

Small-integer payloads are scalar and are not traced as references. Boxes, reference-valued maps and universal containers use existing precise GC metadata. Returned boxes remain safe through allocating `अंततः`. C runtime checks force collection during range failures, boxed-key identity, JSON output, map growth and snapshots.

Shared JVM/CLR/native fixtures cover signed boundaries, fractional truncation, malformed input, promotion, type identity, fields, calls, selection and typed collections. The example runs 300 retained nodes and 1,000 cyclic-container/wrong-unboxing iterations. Linux CI checks LLVM verification, ASan/UBSan and clean-container execution without JVM/.NET.
