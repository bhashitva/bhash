<a id="संख्यात्मक-गणना-mathematics"></a>

# Mathematics

[हिन्दी संस्करण](02-math.md)

This entire module is also available on the experimental native Linux x86-64 target. See [native behavior, errors and cross-target validation](../../docs/native-math-random.en.md).

Math functions operate on finite numbers. Integers and decimals are distinct types: supply २.० rather than २ for a decimal parameter. पाठ्य.संख्यापाठ displays decimal results consistently here without changing the underlying calculation.

[Standard-library index](README.en.md) · [Complete runnable example](examples/02-math.bhash) · [Complete example's expected output](examples/02-math.expected.txt)

Each small code block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.गणित;
आयात मानक.पाठ्य;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="absolute-value-abs"></a>

## निरपेक्ष (Absolute Value / Abs)

Return a number's magnitude without its negative sign. Integer and decimal overloads are distinct; the result has the input type.

**Signature:**

- `गणित.निरपेक्ष(मानक: पूर्णांक) → पूर्णांक`
- `गणित.निरपेक्ष(मानक: दशमलव) → दशमलव`

```bhash
लिखो(गणित.निरपेक्ष(-७));
लिखो(पाठ्य.संख्यापाठ(गणित.निरपेक्ष(-७.५), १));
```

**Expected output:**

```text
७
7.5
```

The positive magnitude of the smallest signed 64-bit integer, -९२२३३७२०३६८५४७७५८०८, does not fit in an integer and raises an exception.

<a id="minimum-min"></a>

## न्यूनतम (Minimum / Min)

Return the smaller of two values. Both must be integers or both decimals; mixed types are not converted automatically.

**Signature:**

- `गणित.न्यूनतम(क: पूर्णांक, ख: पूर्णांक) → पूर्णांक`
- `गणित.न्यूनतम(क: दशमलव, ख: दशमलव) → दशमलव`

```bhash
लिखो(गणित.न्यूनतम(७, २));
लिखो(पाठ्य.संख्यापाठ(गणित.न्यूनतम(७.५, २.२५), २));
```

**Expected output:**

```text
२
2.25
```

Equal inputs return that same value. Decimal inputs must be finite.

<a id="maximum-max"></a>

## अधिकतम (Maximum / Max)

Return the larger of two values. Useful for selecting an upper bound, best score or largest measurement.

**Signature:**

- `गणित.अधिकतम(क: पूर्णांक, ख: पूर्णांक) → पूर्णांक`
- `गणित.अधिकतम(क: दशमलव, ख: दशमलव) → दशमलव`

```bhash
लिखो(गणित.अधिकतम(-१, २));
लिखो(पाठ्य.संख्यापाठ(गणित.अधिकतम(-१.५, २.२५), २));
```

**Expected output:**

```text
२
2.25
```

Integer and decimal overloads are available. This does not inspect an entire list automatically; compare its elements in order to do that.

<a id="square-root-sqrt"></a>

## वर्गमूल (Square Root / Sqrt)

Return the square root of a nonnegative decimal. The result is decimal even when the mathematical answer is an integer.

**Signature:**

- `गणित.वर्गमूल(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.वर्गमूल(८१.०), २));
```

**Expected output:**

```text
9.00
```

A negative value has no real square root and raises an exception. Supply ८१.० rather than the integer ८१.

<a id="power-pow"></a>

## घात (Power / Pow)

Raise the base to the supplied power. Both parameters and the result are decimals.

**Signature:**

- `गणित.घात(आधारक: दशमलव, घातक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.घात(२.०, १०.०), १));
```

**Expected output:**

```text
1024.0
```

An out-of-domain result, such as an incompatible fractional power of a negative base, or non-finite overflow raises an exception. This is not arbitrary-precision integer exponentiation.

<a id="floor"></a>

## फर्श (Floor)

Return the nearest integral decimal value not greater than the input. For negative values, this differs from truncating toward zero.

**Signature:**

- `गणित.फर्श(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.फर्श(२.७), १));
लिखो(पाठ्य.संख्यापाठ(गणित.फर्श(-२.७), १));
```

**Expected output:**

```text
2.0
-3.0
```

The result remains decimal; this function does not cast to integer.

<a id="ceiling-ceil"></a>

## छत (Ceiling / Ceil)

Return the nearest integral decimal value not less than the input.

**Signature:**

- `गणित.छत(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.छत(२.२), १));
लिखो(पाठ्य.संख्यापाठ(गणित.छत(-२.२), १));
```

**Expected output:**

```text
3.0
-2.0
```

The actual function name is छत. The result is decimal, with rounding toward positive infinity.

<a id="round-to-nearest-ties-to-even"></a>

## निकटतम (Round to Nearest / Ties to Even)

Round to the nearest integral decimal value. Exact ties choose the even integer.

**Signature:**

- `गणित.निकटतम(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.निकटतम(२.५), १));
लिखो(पाठ्य.संख्यापाठ(गणित.निकटतम(३.५), १));
```

**Expected output:**

```text
2.0
4.0
```

This does not always round .५ upward. For text with fixed decimal places, use the separate पाठ्य.संख्यापाठ function.

<a id="sine-sin"></a>

## ज्या (Sine / Sin)

Return the sine of an angle in radians. For degrees, first calculate degrees × पाई() / १८०.०.

**Signature:**

- `गणित.ज्या(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.ज्या(गणित.पाई() / २.०), ३));
```

**Expected output:**

```text
1.000
```

Trigonometric results can be approximate in binary64. Use a tolerance instead of exact equality for nontrivial results.

<a id="cosine-cos"></a>

## कोज्या (Cosine / Cos)

Return the cosine of an angle in radians. The cosine of zero radians is one.

**Signature:**

- `गणित.कोज्या(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.कोज्या(०.०), ३));
```

**Expected output:**

```text
1.000
```

Inputs are not in degrees. The final binary64 bits can differ slightly across targets.

<a id="natural-logarithm-log"></a>

## लघुगणक (Natural Logarithm / Log)

Return a positive decimal's natural logarithm, with base e rather than base १०.

**Signature:**

- `गणित.लघुगणक(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.लघुगणक(१.०), ३));
लिखो(पाठ्य.संख्यापाठ(गणित.लघुगणक(गणित.घातांक(१.०)), ३));
```

**Expected output:**

```text
0.000
1.000
```

Zero or negative inputs raise an exception. For another base, use log(x) / log(base) and check both domains.

<a id="exponential-exp"></a>

## घातांक (Exponential / Exp)

Raise e to the supplied decimal power. Useful for understanding its inverse relationship with the natural logarithm.

**Signature:**

- `गणित.घातांक(मानक: दशमलव) → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.घातांक(०.०), ३));
लिखो(पाठ्य.संख्यापाठ(गणित.घातांक(१.०), ३));
```

**Expected output:**

```text
1.000
2.718
```

A sufficiently large input causing non-finite overflow raises an exception. Very small results can underflow to zero in binary64.

<a id="pi"></a>

## पाई (Pi)

Return the binary64 approximation of the circle constant π. This is a parameterless function, so parentheses are required.

**Signature:**

- `गणित.पाई() → दशमलव`

```bhash
लिखो(पाठ्य.संख्यापाठ(गणित.पाई(), ६));
```

**Expected output:**

```text
3.141593
```

This is not an exact value with infinitely many digits. Account for decimal limitations when calculating angles and circles.
