<a id="मूल-मशीन-परिगणना-native-enums"></a>

# Native enums

[हिन्दी संस्करण](native-enums.md)

`परिगणना` is available on Linux x86-64 / LLVM 18. Generated executables require neither JVM nor .NET. See the [complete forced-GC example](../examples/native/enums.bhash).

<a id="नामित-सदस्य-named-members"></a>

## Named members

```bhash
परिगणना रंग { लाल, हरा=५, नीला }
फलन मुख्य() -> शून्य {
    स्थिर र: रंग=परिवर्तित<रंग>(५);
    लिखो(र.नाम,र.अंक,र==रंग.हरा);
    चयन (र) {
        विकल्प रंग.लाल: लिखो("लाल");
        विकल्प रंग.हरा: विकल्प रंग.नीला: लिखो("हरा या नीला");
        शेष: लिखो("अन्य");
    }
}
```

Output is `हरा ५ सत्य`, followed by `हरा या नीला`. The first implicit code is zero; each subsequent implicit code adds one to the preceding code. Explicit codes are signed 64-bit integers, including the full `पूर्णांक` range. The shared checker rejects duplicate names/codes, reserved properties `नाम`/`अंक`, overflow, member/property assignment, direct construction and enum inheritance. Implicit increment after the maximum code is rejected; a following explicitly numbered member may be valid.

<a id="पहचान-और-परिवर्तन-identity-and-conversions"></a>

## Identity and conversions

Each member is an immutable singleton object of its enum type. `.नाम` returns its canonical member name and `.अंक` its `पूर्णांक` code. Equal codes in different enum types do not make values equal. Enum-typed arrays default to `रिक्त`.

- Integer/byte/int32-to-enum conversion succeeds only for declared codes.
- Text conversion first performs strict integer parsing; member names such as `"हरा"` are not numeric-conversion input. Existing ASCII/Devanagari digit rules apply.
- Decimal conversion first performs checked signed 64-bit truncation toward zero, then looks up the declared code. NaN/infinity/out-of-range errors follow existing rules.
- Enum conversion to `पूर्णांक`, `लघुपूर्णांक`, `बाइट` or `दशमलव` uses the code, retaining narrowing range checks. Conversion to `पाठ` returns the **name**.
- Explicit conversion between enum types goes through the code. A missing destination code produces `अमान्य गणना अंक।`.
- In `सर्ववस्तु`, enums retain nominal object identity. Checked casts/type tests/safe casts back to an enum follow ordinary reference rules; boxed integers do not automatically become enums, nor boxed enums integers.

Same-type conversion preserves identity, including for nullable enums. Reading name/code/numeric/text from a typed-null enum raises the existing null-member error. Generic runtime cast errors, integer parsing errors and numeric range errors match JVM/CLR. Native invalid-code errors also retain the conversion use site's source location.

<a id="चयन-और-संग्रह-selection-and-collections"></a>

## Selection and collections

Case labels must be named members of the selector's **same enum type**. Integer labels, labels from another enum and duplicate labels are rejected. The selector evaluates once. Grouped labels, default in any position, section scope, break/continue, return and allocating `अंततः` follow existing `चयन` rules. There is no implicit fall-through. A nullable selector matches no named member and runs default if present.

Enums can be stored in arrays, lists, maps, object fields, shared fields, function arguments/returns and `सर्ववस्तु`. Enum map keys use singleton identity; code lookup returns the same singleton and therefore updates the same key. Distinct enum types and ordinary boxed integer keys remain separate. Package imports/aliases and typed case-label resolution use the shared resolver.

<a id="स्मृति-और-जाँच-memory-and-validation"></a>

## Memory and validation

Native payloads use ordinary precise object layouts: a nominal metadata pointer, name reference and 64-bit code. Named members are created by a lazy class initializer and rooted in persistent writable static slots. Earlier members remain alive during later member allocations. Codes are scalar and are not traced as references. Enum references need no new scalar box.

Numeric lookup lives in generated checked-core code. Allocation, initialization, equality, hashing, exceptions and shutdown use existing runtime contracts. Runtime ABI v12 is unchanged. Shutdown clears singleton roots and expects `live=0` after final collection. Writable roots and reference-store barriers for future relocation are the same as for other shared references.

Cross-target fixtures compare exact JVM/CLR/native output. Tests cover the full code range, implicit numbering, conversions/failures, nulls, nominal casts, collections, typed selection, side effects and finally unwinding. A stress example with a 256-member initializer and cyclic containers/failed conversions forces GC on every allocation. Linux CI also checks LLVM 18 verification, ASan/UBSan, all-example builds and clean-container execution. Native records are described in the [record guide](native-records.en.md). User-defined generics followed this milestone and are now documented in the [native generics guide](native-generics.en.md).
