<a id="मूल-मशीन-समय-और-दिनांक-native-utc-date-and-time"></a>

# Native UTC date and time

[हिन्दी संस्करण](native-time.md)

All six `मानक.समय` functions are available on Linux x86-64 / LLVM 18. Values are signed 64-bit **milliseconds** since the Unix epoch `1970-01-01T00:00:00.000Z`. Calendar operations use proleptic Gregorian UTC. Local timezone, locale, daylight saving and host calendar APIs do not change their results. Applications require neither JVM nor .NET.

See the [complete runnable example](../examples/native/time.bhash) and [standard-library tutorial](../tutorial/standard-library/05-time.en.md).

## अभी (Current time / Now)

`समय.अभी() -> पूर्णांक` returns current epoch milliseconds from the OS UTC wall clock. It is not a monotonic stopwatch; the system clock can change. Native reads the clock with `timespec_get` and reduces nanoseconds to milliseconds. An unavailable OS clock raises the catchable `वर्तमान समय उपलब्ध नहीं है।`.

## पढ़ो (Parse UTC timestamp)

`समय.पढ़ो(मानक: पाठ) -> पूर्णांक` accepts only the 24-character ASCII format `yyyy-MM-ddTHH:mm:ss.SSSZ`. `T`/`Z` must be uppercase and the fractional part must contain exactly three digits. Years range from 0001–9999, hours from 00–23 and minutes/seconds from 00–59. The Gregorian leap-year rule applies: years divisible by 4 are leap years, except centuries must be divisible by 400. Leap days in 1600/2000/2400 are therefore valid, and those in 1700/1800/1900/2100 are invalid.

Empty/extra text, whitespace, offsets, Devanagari digits, omitted milliseconds, leap seconds, invalid days/months and year `0000` produce `अमान्य UTC समय पाठ।`. Null input raises the ordinary `रिक्त वस्तु के सदस्य का उपयोग नहीं किया जा सकता।`. JVM's year-zero error and null handling on both managed targets have been aligned with this portable behavior.

## पाठबनाओ (Format UTC timestamp)

`समय.पाठबनाओ(मानक: पूर्णांक) -> पाठ` returns new immutable text in the same fixed ASCII UTC format. The inclusive calendar range is `-62135596800000` through `253402300799999`: `0001-01-01T00:00:00.000Z` through `9999-12-31T23:59:59.999Z`. Integers outside it produce `समय सीमा से बाहर है।`; no integer overflow or calendar wrapping occurs.

Fractional seconds before the epoch are preserved: `-1` formats as `1969-12-31T23:59:59.999Z`. Formatting uses ASCII digits; printing an integer directly with `लिखो` uses ordinary Bhash/Devanagari numeric display.

## वर्ष (Year), माह (Month), दिन (Day of month)

- `समय.वर्ष(मानक: पूर्णांक) -> पूर्णांक`: UTC year 1–9999.
- `समय.माह(मानक: पूर्णांक) -> पूर्णांक`: UTC month 1–12.
- `समय.दिन(मानक: पूर्णांक) -> पूर्णांक`: UTC day of month 1–31.

All three use the same inclusive calendar range and `समय सीमा से बाहर है।` error.

```bhash
आयात मानक.समय उपनाम स;
फलन मुख्य() -> शून्य {
    स्थिर त: पूर्णांक = स.पढ़ो("2000-02-29T12:34:56.789Z");
    लिखो(स.पाठबनाओ(त));
    लिखो(स.वर्ष(त),स.माह(त),स.दिन(त));
}
```

```text
2000-02-29T12:34:56.789Z
२००० २ २९
```

<a id="स्मृति-और-जाँच-memory-and-validation"></a>

## Memory and validation

Calendar arithmetic uses fixed-size scalar working values. It does not depend on host `gmtime`, local-timezone conversion or 32-bit `time_t` calendar ranges. Formatted text uses the existing precise GC heap. The compiler holds its result and nested-call inputs in writable roots; return values remain safe in allocating `अंततः` blocks.

Independent C checks cover components of all **3,652,059 calendar days** and parse formatted text for the first/last day of every month to compare with the expected date. Forced collection, repeated parse/range failures and zero retained objects are checked in debug/optimized builds and Linux ASan/UBSan. Bhash tests compare every year 0001–9999, pre-1970 milliseconds, leap centuries, malformed timestamps, range extremes and Hindi messages against JVM/CLR. Current-clock checks do not depend on cross-process equality of one timestamp: they check the OS clock against host-time bounds and validate each target's parse/format round trip. The standalone stress example runs without JVM/.NET in a clean container.
