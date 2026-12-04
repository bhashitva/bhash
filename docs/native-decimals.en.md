<a id="मूल-मशीन-दशमलव-native-binary64"></a>

# Native decimals (binary64)

[हिन्दी संस्करण](native-decimals.md)

The experimental Linux x86-64 / LLVM 18 target compiles `दशमलव` directly as a machine IEEE 754 binary64 value. Applications need neither JVM nor .NET. Java and LLVM are needed only for the compiler/build.

<a id="संख्या-और-गणना-numbers-and-arithmetic"></a>

## Numbers and arithmetic

`दशमलव` is the same binary floating-point type as on other targets. It is not an exact base-10 decimal type: for example, `०.१ + ०.२ == ०.३` is false. Integers and decimals do not convert implicitly; write `परिवर्तित` explicitly.

```bhash
फलन मुख्य() -> शून्य {
    स्थिर लंबाई: दशमलव = ५.७;
    स्थिर चौड़ाई: दशमलव = ४.२;
    लिखो(लंबाई * चौड़ाई);
    लिखो(परिवर्तित<दशमलव>(३) / २.०);
}
```

Unary `+`, unary `-`, `+`, `-`, `*`, `/` and all six comparisons (`==`, `!=`, `<`, `<=`, `>`, `>=`) are available. `%` currently applies only to integers in the language. Arithmetic uses binary64 round-to-nearest, ties-to-even; LLVM may not use fast-math, reassociation or contraction. Negative zero is preserved. `१.० / ०.०` produces `Infinity`, `-१.० / ०.०` produces `-Infinity`, and `०.० / ०.०` produces `NaN`; these operations do not throw exceptions. Scalar `NaN == NaN` is false and `NaN != NaN` is true; all four ordering comparisons with NaN are false. Both zeros compare equal as scalars.

Decimal locals, parameters, return values, mutable/immutable fields, constructors, inheritance, virtual/interface calls and results returned through `अंततः` are available. New fields and array elements default to `०.०`.

<a id="परिवर्तन-conversions"></a>

## Conversions

```bhash
फलन मुख्य() -> शून्य {
    लिखो(परिवर्तित<दशमलव>(४२));
    लिखो(परिवर्तित<पूर्णांक>(-९.९)); // -९: शून्य की ओर काटना (truncate)
    लिखो(परिवर्तित<दशमलव>("-१२३.२५"));
    लिखो(परिवर्तित<दशमलव>("+42.125"));
    लिखो(परिवर्तित<पाठ>(१.२५)); // ASCII पाठ: 1.25
    प्रयास { लिखो(परिवर्तित<पूर्णांक>(१.० / ०.०)); }
    पकड़ो (ग: अपवाद) { लिखो(ग.संदेश); }
}
```

- `पूर्णांक → दशमलव`: nearest binary64; large integers may lose some low bits.
- `दशमलव → पूर्णांक`: truncate the fractional part toward zero. NaN, infinities, `value < -2^63` or `value >= 2^63` produce a catchable `अपवाद`. This check precedes LLVM integer conversion, so out-of-range conversion is not undefined.
- `पाठ → दशमलव`: optional ASCII `+`/`-`, then at least one digit; an optional decimal point must also be followed by at least one digit. All digits in a complete value must be either ASCII or Devanagari. Whitespace, exponents, hex, `NaN`, `Infinity`, embedded NUL, mixed digits, `.5` and `1.` are rejected. Overflow is an exception; very small values may become subnormal or signed zero. These are the existing managed parsing rules.
- `दशमलव → पाठ`: round-trip presentation using ASCII digits. `लिखो` presents numbers with Devanagari digits and writes text unchanged.

<a id="स्वरूपण-formatting"></a>

## Formatting

```bhash
आयात मानक.पाठ्य;
फलन मुख्य() -> शून्य {
    लिखो(पाठ्य.संख्यापाठ(२.६७५, २)); // 2.67: वास्तविक binary64 का rounding
    लिखो(पाठ्य.संख्यापाठ(२.५, ०)); // 2: ties-to-even
    लिखो(पाठ्य.संख्यापाठ(३.५, ०)); // 4
    लिखो(पाठ्य.संख्यापाठ(-०.०, ३)); // -0.000
    लिखो(पाठ्य.अंकदेवनागरी(पाठ्य.संख्यापाठ(१२.५, २))); // १२.५०
}
```

`पाठ्य.संख्यापाठ(मानक: दशमलव, स्थान: पूर्णांक) -> पाठ` returns ASCII fixed-point text. Places range from ० to १५. The exact binary64 value is rounded to nearest, ties-to-even; infinity, NaN and invalid places produce catchable exceptions. The sign of negative zero is preserved. Even the maximum finite binary64 can be formatted.

Ordinary `लिखो` and `परिवर्तित<पाठ>` preserve fractional `.0` and use `E` notation outside decimal exponents -3 through 6, such as `1.0E7`. NaN and infinities are spelled `NaN`, `Infinity`, `-Infinity`. The native runtime selects significant-digit candidates by round-trip checks with C `snprintf` and `strtod`, then applies Bhash presentation. This is not `%.6f` truncation. Some rare final digits may differ from older Java or CLR formatters while recovering the same binary64. Do not treat this presentation as an exact cross-target serialization format. Fixed-formatting rules and finite-value results are target-independent. The runtime retains the process's initial C locale and rounding mode; the supported native Bhash profile exposes no API to change them. Future foreign interoperability must respect these contracts.

<a id="सर्ववस्तु-और-संग्रह-boxing-and-collections"></a>

## Boxing and collections

```bhash
फलन मुख्य() -> शून्य {
    स्थिर क: सर्ववस्तु = १.२५;
    लिखो(प्रकारहै<दशमलव>(क), परिवर्तित<दशमलव>(क));
    स्थिर स: सूची<दशमलव> = नया सूची<दशमलव>{१.२५, २.५};
    स्थिर म: मानचित्र<दशमलव, पाठ> = नया मानचित्र<दशमलव, पाठ>{};
    म.रखो(-०.०, "पहला"); म.रखो(०.०, "बदला");
    लिखो(स[१], म.आकार(), म.लो(-०.०));
}
```

Unboxing requires the exact runtime type: a boxed integer cannot be unboxed directly as a decimal. Extract the integer first, then apply numeric conversion. Null and the wrong boxed kind produce catchable cast failures. Arrays, lists, maps, snapshots and iteration all support decimals. In `सर्ववस्तु` equality and collection equality, NaNs equal one another and both signed zeros are equal; hashing follows the same rules. This is existing collection/value equality, distinct from scalar NaN comparison.

<a id="स्मृति-और-निजी-अनुबंध-gc-and-private-abi"></a>

## GC and private ABI

Private native ABI v9 represents decimal scalars with LLVM type `double`, occupying eight bytes. Function arguments/results and fields carry doubles directly. Slots of collection kind 6 (`BH_REAL`) hold raw binary64 bits, not GC references. A decimal box has nominal membership `-6`, and `सर्ववस्तु` membership is `-4`. Its 16-byte payload contains an eight-byte metadata pointer and an eight-byte double; its GC descriptor contains no managed reference. Existing exception ID `-5` and other layouts are unchanged. Boxing, parsing and formatting allocations follow precise-root and existing exception-unwind contracts. Collections canonicalize NaN hashes and ignore the sign of zero when hashing. Compiler/runtime must be rebuilt together; this is not a public foreign ABI.

<a id="जाँच-और-चलाना-validation-and-execution"></a>

## Validation and execution

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/decimals.bhash --target native -o target/decimals-native
BHASH_GC_STRESS=1 BHASH_GC_STATS=1 ./target/decimals-native
```

The runnable example covers formatting, object fields/methods, boxing, lists/maps, parsing, finally and catchable conversion failures. Native tests compare JVM output and exit status. Independent C tests check 20,000 bit-pattern round trips, minimum subnormal/maximum finite values, fixed rounding, invalid input, checked conversions, NaN/zero hashing and GC precision for scalar pointer bits in debug/optimized and Linux sanitizer builds. CI runs the executable in a clean Linux container without JVM/.NET/build tools.

Other numeric widths, exact decimal arithmetic and then-unsupported standard-library time/file APIs were not added by this milestone. See the [native profile](native-compilation-design.md) for subsequent native scope.

[Native math and seeded randomness](native-math-random.en.md) subsequently added all existing functions in those two modules.

[Native JSON](native-json-text.en.md) can now read/write boxed numeric values and nested collections.
