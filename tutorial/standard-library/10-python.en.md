<a id="पाइथन-और-सांख्यिकी-python-and-statistics"></a>

# Python and statistics

[हिन्दी संस्करण](10-python.md)

Complete [Python setup for local JVM or CLR](../../docs/python-interop.en.md) and choose the NumPy option. The [complete program](examples/jvm/python.bhash) uses a sample containing १.०, २.० and ३.०. Run it on the JVM or CLR target; [CLR execution](../../docs/python-wrappers.en.md#clr-execution) uses the same source.

<a id="mean"></a>

## माध्य (Mean)

Return the list's arithmetic mean.

- `सांख्यिकी.माध्य(मानक: सूची<दशमलव>) → दशमलव`

```bhash
लिखो(सांख्यिकी.माध्य(नमूना));
```

<a id="median"></a>

## माध्यिका (Median)

Return the median of ordered data.

- `सांख्यिकी.माध्यिका(मानक: सूची<दशमलव>) → दशमलव`

```bhash
लिखो(सांख्यिकी.माध्यिका(नमूना));
```

<a id="sample-standard-deviation"></a>

## मानकविचलन (Sample standard deviation)

Return the sample standard deviation. Supply at least two values.

- `सांख्यिकी.मानकविचलन(मानक: सूची<दशमलव>) → दशमलव`

```bhash
लिखो(सांख्यिकी.मानकविचलन(नमूना));
```

<a id="numpy-mean"></a>

## अंकगणितीयमाध्य (NumPy mean)

Calculate the arithmetic mean using NumPy.

- `सांख्यिकी.अंकगणितीयमाध्य(मानक: सूची<दशमलव>) → दशमलव`

```bhash
लिखो(सांख्यिकी.अंकगणितीयमाध्य(नमूना));
```

<a id="population-variance"></a>

## प्रसरण (Population variance)

Calculate the population variance using NumPy.

- `सांख्यिकी.प्रसरण(मानक: सूची<दशमलव>) → दशमलव`

```bhash
लिखो(सांख्यिकी.प्रसरण(नमूना));
```

<a id="python-call"></a>

## आह्वान (Python call)

Pass JSON-array arguments to an original Python function and return JSON text.

- `पाइथन.आह्वान(मॉड्यूल: पाठ, फलननाम: पाठ, तर्क: पाठ) → पाठ`

```bhash
लिखो(पाइथन.आह्वान("math", "sqrt", "[9]"));
```

For browser execution without local CPython, see [Pyodide and the Playground](../../docs/python-wrappers.en.md#browser-execution). The Python / NumPy example is available in the Playground example picker.
