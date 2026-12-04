<a id="मूल-मशीन-गणित-और-यादृच्छिक-संख्याएँ-native-math-and-random-numbers"></a>

# Native math and random numbers

[हिन्दी संस्करण](native-math-random.md)

The experimental Linux x86-64 / LLVM 18 target supports all existing functions in `मानक.गणित` and `मानक.यादृच्छिक`: १३ math names/१६ signatures and ३ random signatures. No language keywords or API names are added. Applications are native executables and need neither JVM nor .NET. The Linux C library and `libm` are runtime dependencies; Java, LLVM and the .NET SDK used by cross-target tests are build/test dependencies only.

<a id="गणितीय-फलन-math-functions"></a>

## Math functions

```bhash
आयात मानक.गणित उपनाम ग;
फलन मुख्य() -> शून्य {
    लिखो(ग.निरपेक्ष(-४२), ग.निरपेक्ष(-२.५));
    लिखो(ग.न्यूनतम(३, ९), ग.न्यूनतम(३.०, ९.०));
    लिखो(ग.अधिकतम(३, ९), ग.अधिकतम(३.०, ९.०));
    लिखो(ग.वर्गमूल(८१.०), ग.घात(२.०, १०.०));
    लिखो(ग.फर्श(-२.२५), ग.छत(-२.२५));
    लिखो(ग.निकटतम(२.५), ग.निकटतम(३.५));
    लिखो(ग.ज्या(०.०), ग.कोज्या(०.०));
    लिखो(ग.लघुगणक(१.०), ग.घातांक(०.०), ग.पाई());
}
```

| Function (English name) | Signatures and meaning |
| --- | --- |
| निरपेक्ष (Absolute value) | `निरपेक्ष(पूर्णांक) -> पूर्णांक`, `निरपेक्ष(दशमलव) -> दशमलव`: magnitude; negative zero becomes positive zero |
| न्यूनतम (Minimum) | Two integers or two decimals; the smaller value of the same type |
| अधिकतम (Maximum) | Two integers or two decimals; the larger value of the same type |
| वर्गमूल (Square root) | `वर्गमूल(दशमलव) -> दशमलव` |
| घात (Power) | `घात(आधारक: दशमलव, घातक: दशमलव) -> दशमलव` |
| फर्श (Floor) | `फर्श(दशमलव) -> दशमलव`: integer-valued double rounded downward |
| छत (Ceiling) | `छत(दशमलव) -> दशमलव`: integer-valued double rounded upward |
| निकटतम (Round to even) | `निकटतम(दशमलव) -> दशमलव`: nearest integer, ties-to-even, such as 2.5→2 and 3.5→4 |
| ज्या (Sine) | `ज्या(दशमलव) -> दशमलव`: angle in radians |
| कोज्या (Cosine) | `कोज्या(दशमलव) -> दशमलव`: angle in radians |
| लघुगणक (Natural logarithm) | `लघुगणक(दशमलव) -> दशमलव`: base e |
| घातांक (Exponential) | `घातांक(दशमलव) -> दशमलव`: e raised to the input |
| पाई (Pi) | `पाई() -> दशमलव`: the same binary64 constant as other targets |

Integer and decimal arguments do not convert implicitly. For example, write `वर्गमूल(परिवर्तित<दशमलव>(८१))`. Module imports, aliases and fully qualified calls use the existing resolver. Arguments are evaluated once, from left to right; all arguments are evaluated before calculating the result.

<a id="सीमा-और-त्रुटियाँ-domains-and-errors"></a>

## Domains and errors

All decimal math inputs must be finite. NaN and both infinities produce `अपवाद("एक सीमित दशमलव मान आवश्यक है।")`. Nonfinite results from `वर्गमूल`, `घात`, `लघुगणक` and `घातांक` produce the same error. Examples include a negative square root, `लघुगणक(०.०)`, a negative base raised to a fractional power, zero raised to a negative power, and overflow. Underflow to finite zero/subnormal is allowed. `घात(०.०, ०.०)` returns `१.०`. This finite checking differs from ordinary decimal arithmetic: arithmetic may return Infinity for `१.० / ०.०`, but passing it to a math function produces a catchable error.

`निरपेक्ष(-2^63)` produces `निरपेक्ष पूर्णांक सीमा से बाहर है।`. Integer min/max work throughout the signed 64-bit range. Decimal min returns negative zero for two signed zeros if either input is negative zero; max favors positive zero. If both inputs are negative zero, max is also negative zero. Sign-sensitive zero results from square root, sine, rounding and powers are preserved.

```bhash
आयात मानक.गणित;
फलन मुख्य() -> शून्य {
    प्रयास { लिखो(गणित.वर्गमूल(-१.०)); }
    पकड़ो (क: अपवाद) { लिखो(क.संदेश); }
    अंततः { लिखो("साफ"); }
}
```

Errors use the existing native exception mechanism with source locations. `अंततः` runs and abandoned GC roots are cleared. Unhandled errors return status 1 after cleanup. Math operations themselves perform no managed allocation during normal execution; boxing/formatting or error construction allocate when needed.

<a id="पुनरुत्पादनीय-random-अनुक्रम-seeded-random-sequences"></a>

## Seeded random sequences

```bhash
आयात मानक.यादृच्छिक उपनाम य;
फलन मुख्य() -> शून्य {
    य.बीज(०);
    लिखो(य.पूर्णांकचुनो(-१०, १०)); // -३
    लिखो(य.अंश()); // 0.0 <= value < 1.0
    य.बीज(०);
    लिखो(य.पूर्णांकचुनो(-१०, १०)); // फिर -३
}
```

- Seed: `बीज(मानक: पूर्णांक) -> शून्य` resets the process-wide stream. Zero, negative seeds and minimum/maximum signed 64-bit seeds are all available.
- Bounded integer: `पूर्णांकचुनो(निम्न: पूर्णांक, ऊपरी: पूर्णांक) -> पूर्णांक` draws uniformly from `[निम्न, ऊपरी)`, lower inclusive and upper exclusive. Width must be 1 through `2^63-1`; empty, reversed and wider intervals produce `यादृच्छिक पूर्णांक की सीमा अमान्य है।`. Invalid ranges consume no draw. A valid width-1 call consumes a draw.
- Unit fraction: `अंश() -> दशमलव` satisfies `0.0 <= value < 1.0`. The upper 53 bits of the next draw are multiplied by `2^-53`, so the result is exact binary64.

Native, JVM and CLR use the same SplitMix64 stream and bounded rejection sampling. The same explicit seed and ordered calls produce **exactly the same integer and unit-fraction values**. Integer and fraction calls share one state. Rejected candidates advance state too; changing only a range can therefore change later results. Calls from different modules/packages use the same process-wide stream. Without an explicit seed, best-effort initialization uses the startup clock; no cross-run/cross-target sequence equality is promised. This is not a cryptographic generator. The existing native runtime is single-threaded; concurrent stream access is not a new feature.

<a id="संख्यात्मक-समानता-cross-target-numerical-agreement"></a>

## Cross-target numerical agreement

Integer operations, pi, signed-zero rules, ties-to-even rounding, seeded randomness and error messages have exact contracts. Native `libm`, JVM `StrictMath` and CLR `Math` implement transcendental calculations differently. A few final bits may differ; universal bit-for-bit equality is not promised.

Tests compare representative square-root, power, sine, cosine, logarithm and exponential results with JVM and CLR within **four ULP**. A ULP is the spacing between adjacent binary64 numbers at that magnitude. This tolerance applies to selected conformance vectors; it does not specify a libm error bound for every possible input. Zero signs are compared exactly and separately. No numerical tolerance applies to the other exact contracts. See the [decimal guide](native-decimals.en.md) for separate formatting rules.

<a id="runtime-और-validation-runtime-and-validation"></a>

## Runtime and validation

Private native ABI v9 adds typed numeric intrinsics; the object, decimal, collection and root-frame layouts described relative to v7 remain unchanged by this math milestone. The LLVM compiler emits `double`/`i64` argument and result types directly. The native linker adds `libm`. State updates, multiplication and shifts in the C generator use unsigned 64-bit values to avoid C signed-overflow undefined behavior. Range width is checked with unsigned subtraction; the rejection condition matches the managed wraparound contract. Mathematical rounding assumes the process's initial nearest/ties-to-even mode; the supported native Bhash profile exposes no API to change it. Future foreign interoperability must preserve this contract.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/native/math-random.bhash --target native -o target/math-random-native
BHASH_GC_STRESS=1 BHASH_GC_STATS=1 ./target/math-random-native
```

The runnable example combines math, seeded sampling, decimal boxing, collections and exception cleanup. Native/JVM/CLR tests check all १९ signatures, signed zeros, rounding, mixed sequences, negative/extreme seeds, rejection-prone ranges, invalid bounds, single evaluation and caught/unhandled failures. Independent C tests include separate golden vectors, ४०,००० mixed bounded/unit iterations, domain errors, root unwinding and restart. Debug, optimized and Linux ASan/UBSan builds run. CI executes the example in a clean Linux container without the compiler/JVM/.NET.

UTC time, file operations, the remaining byte-buffer helpers and other numeric widths were outside this milestone's [native profile](native-compilation-design.md).

[Native structured text](native-json-text.en.md) subsequently added split/join and JSON.
