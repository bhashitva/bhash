<a id="त्रुटियाँ-और-संयुक्त-उपयोग-errors-and-recipes"></a>

# Errors and recipes

[हिन्दी संस्करण](07-errors-and-recipes.md)

[Standard-library index](README.en.md) · [Complete error example](examples/07-errors.bhash) · [Expected output](examples/07-errors.expected.txt)

<a id="अपवाद-सँभालना-exception-handling"></a>

## Exception handling

Catch `अपवाद` for external text, incorrect bounds, invalid dates and ordinary I/O failures. Never treat a known invalid condition as a successful result. Read the actual message through `गलती.संदेश`. Exact message text can differ across targets, so supplying your own fixed message is useful in tests.

```bhash
आयात मानक.गणित;
फलन मुख्य() -> शून्य {
    प्रयास {
        लिखो(गणित.वर्गमूल(-१.०));
    } पकड़ो (गलती: अपवाद) {
        लिखो("वर्गमूल के लिए गैर-ऋणात्मक मान दें।");
    }
}
```

The output is `वर्गमूल के लिए गैर-ऋणात्मक मान दें।`. The complete errors example checks invalid slices, empty separators, negative repetition, formatting bounds, integer overflow, math domains, random bounds, duplicate JSON keys, invalid JSON digits, cyclic collections, invalid dates and malformed UTF-8.

Not every error is a runtime exception. Supplying the wrong **integer** argument in `गणित.वर्गमूल(८१)` stops compilation; `प्रयास` cannot catch it. The correct decimal call is `गणित.वर्गमूल(८१.०)`. Fatal host allocation/process failures are not recoverable library errors.

<a id="json-से-माप-लेकर-परिणाम-दिखाना-parse-calculate-and-format"></a>

## Parse, calculate and format

Calculate with decimal measurements from JSON, then display the desired number of places. JSON numbers and `संख्यापाठ` text use ASCII; optionally convert digits to Devanagari at the end.

```bhash
आयात मानक.जेसन;
आयात मानक.पाठ्य;
फलन मुख्य() -> शून्य {
    स्थिर माप: मानचित्र<पाठ,सर्ववस्तु> = परिवर्तित<मानचित्र<पाठ,सर्ववस्तु>>(जेसन.पढ़ो("{\"लंबाई\":5.7,\"चौड़ाई\":4.2}"));
    स्थिर लंबाई: दशमलव = परिवर्तित<दशमलव>(माप["लंबाई"]);
    स्थिर चौड़ाई: दशमलव = परिवर्तित<दशमलव>(माप["चौड़ाई"]);
    लिखो("क्षेत्रफल = " + पाठ्य.अंकदेवनागरी(पाठ्य.संख्यापाठ(लंबाई * चौड़ाई, २)));
}
```

Expected output is `क्षेत्रफल = २३.९४`. For real external JSON, check required keys and value types first; both are known in this controlled example.

<a id="छोटे-दशमलव-अंतर-की-तुलना-floating-point-tolerance"></a>

## Floating-point tolerance

Do not generally expect natural logarithm, exponential and trigonometric results to agree to the last bit. Choose an explicit tolerance.

```bhash
आयात मानक.गणित;
फलन मुख्य() -> शून्य {
    स्थिर अंतर: दशमलव = गणित.निरपेक्ष(गणित.लघुगणक(गणित.घातांक(१.०)) - १.०);
    लिखो(अंतर < ०.०००००१);
}
```

This example expects `सत्य`. Choose a tolerance suited to the scale and required precision of each problem; ०.०००००१ is not universal.

<a id="एक-नाम-अलग-काम-namespacing-and-aliases"></a>

## Namespacing and aliases

`पाठ्य.अंश` extracts a slice; `यादृच्छिक.अंश` returns a random fraction. The module name makes that distinction clear. Keep aliases short but understandable.

```bhash
आयात मानक.पाठ्य उपनाम प;
आयात मानक.यादृच्छिक उपनाम य;
फलन मुख्य() -> शून्य {
    य.बीज(१);
    लिखो(प.अंश("ABCD", १, ३));
    स्थिर संख्या: दशमलव = य.अंश();
    लिखो(संख्या >= ०.० && संख्या < १.०);
}
```

Output is `BC`, then `सत्य` on the next line. Do not confuse these names with the global `अंश`.

<a id="फ़ाइल-क्षमता-और-failure-capability-check-and-io-errors"></a>

## Capability check and I/O errors

A particular operation can fail even when the capability is available. This example takes the unsupported branch in the browser and catches an empty-path error on desktop. It writes no real file.

```bhash
आयात मानक.फ़ाइल;
फलन मुख्य() -> शून्य {
    यदि (!फ़ाइल.समर्थित()) {
        लिखो("इस browser में फ़ाइल API उपलब्ध नहीं है।");
        लौटाओ;
    }
    प्रयास {
        फ़ाइल.पाठपढ़ो("");
    } पकड़ो (गलती: अपवाद) {
        लिखो("फ़ाइल पथ मान्य नहीं है।");
    }
}
```

<a id="याद-रखने-योग्य-सीमाएँ-limits-and-boundaries"></a>

## Limits and boundaries

| Topic | Contract |
| --- | --- |
| Scalar indexing | Zero-based; the slice end is excluded |
| Text repetition | At most १,०४८,५७६ UTF-16 code units in the result |
| Fixed formatting | ०–१५ fractional places; ties to even |
| Integer random | Lower bound included, upper excluded; positive signed 64-bit span |
| JSON | Input/output at most १,०४८,५७६ UTF-16 code units; recursive depth ६४ |
| Dates | Years 0001–9999; exactly three millisecond digits and UTC Z |
| Files | Read/write bound १६ MiB; parent directory must exist first |

These APIs do not include networking, streaming, async I/O, local timezone conversion, Unicode case folding, exact decimal arithmetic or a browser file picker. Those are separate features or topics. Do not confuse the meaning of currently available functions with possible future behavior.
