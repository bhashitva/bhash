<a id="यादृच्छिक-अनुक्रम-pseudorandom-numbers"></a>

# Pseudorandom numbers

[हिन्दी संस्करण](03-random.md)

This entire module is also available on the experimental native Linux x86-64 target. See [native behavior, errors and cross-target validation](../../docs/native-math-random.en.md).

These functions use the SplitMix64 pseudorandom sequence. They are useful for games and simulations, not passwords, security tokens or cryptography. Seeding changes the library state of the entire running program. The same seed and sequence of calls produce the same sequence on JVM, CLR and the browser.

[Standard-library index](README.en.md) · [Complete runnable example](examples/03-random.bhash) · [Complete example's expected output](examples/03-random.expected.txt)

Each small block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.यादृच्छिक;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="seed"></a>

## बीज (Seed)

Set the pseudorandom generator's initial state. This returns no value. Supply the same seed again to repeat results in a test.

**Signature:**

- `यादृच्छिक.बीज(मानक: पूर्णांक) → शून्य`

```bhash
यादृच्छिक.बीज(४२);
स्थिर पहला: पूर्णांक = यादृच्छिक.पूर्णांकचुनो(१, ७);
यादृच्छिक.बीज(४२);
लिखो(पहला == यादृच्छिक.पूर्णांकचुनो(१, ७));
```

**Expected output:**

```text
सत्य
```

The seed is a signed 64-bit integer; negative seeds are valid too. Do not rely on a fixed output from the default, unseeded state.

<a id="random-integer-next-int"></a>

## पूर्णांकचुनो (Random integer / Next int)

Choose an integer uniformly from the inclusive lower bound to the exclusive upper bound. Supply १ and ७ for a die; ७ is never returned.

**Signature:**

- `यादृच्छिक.पूर्णांकचुनो(निम्न: पूर्णांक, ऊपरी: पूर्णांक) → पूर्णांक`

```bhash
यादृच्छिक.बीज(०);
लिखो(यादृच्छिक.पूर्णांकचुनो(०, १००), यादृच्छिक.पूर्णांकचुनो(०, १००), यादृच्छिक.पूर्णांकचुनो(०, १००));
```

**Expected output:**

```text
६७ ५० ३९
```

The lower bound must be less than the upper bound and their difference must fit in the positive signed 64-bit range. Equal or reversed bounds raise an exception. This example reseeds the generator, making it independent of the preceding example.

<a id="random-fraction-next-double"></a>

## अंश (Random fraction / Next double)

Return a decimal from ०.० inclusive to १.० exclusive. १.० is not included. This differs from पाठ्य.अंश; read calls with their module name.

**Signature:**

- `यादृच्छिक.अंश() → दशमलव`

```bhash
यादृच्छिक.बीज(७);
स्थिर संख्या: दशमलव = यादृच्छिक.अंश();
लिखो(संख्या >= ०.० && संख्या < १.०);
यादृच्छिक.बीज(७);
लिखो(संख्या == यादृच्छिक.अंश());
```

**Expected output:**

```text
सत्य
सत्य
```

The value is not displayed automatically. This checks bounds and repeatability instead of a fixed decimal spelling. Calling the function also advances the sequence state.
