<a id="समय-और-दिनांक-utc-date-and-time"></a>

# UTC date and time

[हिन्दी संस्करण](05-time.md)

All time values are signed 64-bit counts of milliseconds since the Unix epoch, 1970-01-01T00:00:00.000Z. Calendar operations use Gregorian UTC; local timezones and daylight-saving conversion are not provided here. Fixed examples use the leap day in 2000.

[Standard-library index](README.en.md) · [Complete runnable example](examples/05-time.bhash) · [Complete example's expected output](examples/05-time.expected.txt)

Each small block below is a separate example. Put it inside मुख्य() in this structure; use the complete file above to run all examples together.

```bhash
आयात मानक.समय;
फलन मुख्य() -> शून्य {
    // नीचे दिए गए किसी एक उदाहरण का कोड यहाँ रखें।
}
```

<a id="current-time-now"></a>

## अभी (Current time / Now)

Return current epoch milliseconds from the host clock. The value can change on every call. This is not a monotonic stopwatch; the system clock can be changed.

**Signature:**

- `समय.अभी() → पूर्णांक`

```bhash
स्थिर क्षण: पूर्णांक = समय.अभी();
लिखो(क्षण > ०);
```

**Expected output:**

```text
सत्य
```

This checks that the current era is after the epoch, not a fixed timestamp. To display actual UTC text, use लिखो(समय.पाठबनाओ(क्षण)); its result depends on execution time.

<a id="parse-utc-timestamp"></a>

## पढ़ो (Parse UTC timestamp)

Convert ASCII date text in exactly yyyy-MM-ddTHH:mm:ss.SSSZ format to epoch milliseconds. The month and day must be valid calendar values.

**Signature:**

- `समय.पढ़ो(मानक: पाठ) → पूर्णांक`

```bhash
लिखो(समय.पढ़ो("1970-01-01T00:00:00.000Z"));
स्थिर क्षण: पूर्णांक = समय.पढ़ो("2000-02-29T12:34:56.789Z");
लिखो(समय.पाठबनाओ(क्षण));
```

**Expected output:**

```text
०
2000-02-29T12:34:56.789Z
```

The final Z and exactly three fractional digits are required. Offsets such as +05:30, omitted milliseconds, leap seconds and invalid dates such as 1900-02-29 are rejected. Valid years are 0001 through 9999.

<a id="format-utc-timestamp"></a>

## पाठबनाओ (Format UTC timestamp)

Convert epoch milliseconds to the same fixed UTC format. Result digits are ASCII and three millisecond places are always present.

**Signature:**

- `समय.पाठबनाओ(मानक: पूर्णांक) → पाठ`

```bhash
लिखो(समय.पाठबनाओ(०));
लिखो(समय.पाठबनाओ(-१));
```

**Expected output:**

```text
1970-01-01T00:00:00.000Z
1969-12-31T23:59:59.999Z
```

The valid timestamp range is -६२१३५५९६८००००० through २५३४०२३००७९९९९९ milliseconds. Values outside it raise an exception.

<a id="year"></a>

## वर्ष (Year)

Return the timestamp's UTC calendar year, not the number of years elapsed since the epoch.

**Signature:**

- `समय.वर्ष(मानक: पूर्णांक) → पूर्णांक`

```bhash
स्थिर क्षण: पूर्णांक = समय.पढ़ो("2000-02-29T12:34:56.789Z");
लिखो(समय.वर्ष(क्षण));
```

**Expected output:**

```text
२०००
```

The same valid date range applies. A local timezone may have a different year boundary, but this function always returns the UTC year.

<a id="month"></a>

## माह (Month)

Return the timestamp's UTC month from १ to १२. January is १, not ०.

**Signature:**

- `समय.माह(मानक: पूर्णांक) → पूर्णांक`

```bhash
स्थिर क्षण: पूर्णांक = समय.पढ़ो("2000-02-29T12:34:56.789Z");
लिखो(समय.माह(क्षण));
```

**Expected output:**

```text
२
```

Remember this distinction when comparing with zero-based APIs such as JavaScript Date.getMonth.

<a id="day-of-month"></a>

## दिन (Day of month)

Return the day of the UTC month for the supplied timestamp, not the weekday or day of year.

**Signature:**

- `समय.दिन(मानक: पूर्णांक) → पूर्णांक`

```bhash
स्थिर क्षण: पूर्णांक = समय.पढ़ो("2000-02-29T12:34:56.789Z");
लिखो(समय.दिन(क्षण));
```

**Expected output:**

```text
२९
```

Depending on the month and leap year, the day ranges from १ through २८, २९, ३० or ३१.

<a id="मूल-मशीन-लक्ष्य-native-target"></a>

## Native target

All six functions have the same UTC behavior on native Linux. The [native time guide](../../docs/native-time.en.md) covers ranges, errors, memory safety and the [complete native example](../../examples/native/time.bhash). Year `0000` produces `अमान्य UTC समय पाठ।`; null text produces the ordinary null-reference exception.
