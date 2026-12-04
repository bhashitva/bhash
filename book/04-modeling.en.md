<a id="४-डेटा-और-वस्तु-का-रूप-data-modeling"></a>

# 4. Modeling data and objects

[हिन्दी संस्करण](04-modeling.md)

[← Previous chapter](03-functions-and-collections.en.md) · [Contents](README.en.md) · [Next chapter →](05-libraries-and-resources.en.md)

Each task now needs an identifier, priority, and completion status as well as a name. With four separate lists, changing one list can put the others at the wrong positions. Keep these four values together in a named type.

```bhash
अभिलेख कार्यविवरण(पहचान: पूर्णांक, शीर्षक: पाठ, प्राथमिकता: पूर्णांक, पूर्ण: तार्किक);

फलन मुख्य() -> शून्य {
    स्थिर पहला: कार्यविवरण = नया कार्यविवरण(१, "पुस्तक पढ़ें", ३, असत्य);
    लिखो(पहला.शीर्षक, पहला.प्राथमिकता);
}
```

Run the [record example](examples/task-record.bhash). A record's fields cannot be reassigned after construction. Create a new record with the changed priority. Records with equal field values can be compared using structural equality. Read [types and conversions](../docs/types-conversions.md) and run the [records and enums project](../examples/types/bhash.project).

<a id="रूप-और-व्यवहार-अलग-करें-records-enums-and-objects"></a>

## Separate shape and behavior

An enum is useful when a status has only a fixed set of forms, such as new, in progress, and complete. You choose a named value rather than accidentally inventing a status through a different text spelling. Use `चयन` to decide what happens next based on the status.

Choose `वर्ग` when an object must manage its own changing state or rules. `निर्माता` establishes initial state, and `यह` refers to the current object. Change `निजी` fields through public methods. A `साझा` member belongs to the whole class. `स्थिर` prevents a binding from being changed. See `विस्तार`, `आधार`, and `अधिलेखन` in the [object example](../examples/objects.bhash) and [inheritance rules](../docs/objects.md).

<a id="अलग-कार्यान्वयन-एक-व्यवहार-interfaces-and-generics"></a>

## Different implementations, one behavior

Imagine that the task list sometimes lives in memory and sometimes in a database. Code that reads it can request the same methods from both. An `अनुबंध` describes those methods' shape, and a class using `पालन` supplies the behavior. Generics let you use one shape with different element types, such as `सूची<पाठ>` and `सूची<कार्यविवरण>`. Run the [interfaces and generics example](../examples/contracts-generics.bhash) and read the [overload and interface rules](../docs/contracts-generics.md).

Where the type is already known, keep that type. At an open boundary such as JSON, you receive `सर्ववस्तु`. Check it using `प्रकारहै<T>` before reading it. `परिवर्तित<T>` performs a checked conversion. The [type reference](../docs/types-conversions.md) explains `सुरक्षितरूप<T>` and `रिक्त` for references with examples.

**Try it yourself.** Add a second task to `task-record.bhash` and put both in a `सूची<कार्यविवरण>`. Print only incomplete tasks. Then sketch how to replace `पूर्ण` with your own enum.

<a id="अनुपस्थिति-को-प्रकार-में-लिखना-null-safety"></a>

## Express absence in the type

If a task's owner has not yet been assigned, do not represent that absence as a real student or owner. In the strict profile, `छात्र` is always a present student; `छात्र?` is a student or `रिक्त`. You can read members inside the `यदि (स्वामी != रिक्त)` branch. `स्वामी?.नाम ?? "अज्ञात"` supplies safe fallback text. In `पूर्णांक?`, `०` is a present value, not absence.

Read the opt-in, constructor, and generic collection rules in the [null-safety tutorial](../tutorial/null-safety/README.en.md). Then run the complete [student lookup example](../tutorial/null-safety/null-safety.bhash) and compare its [expected output](../tutorial/null-safety/null-safety.expected.txt).

**Try it yourself.** Change `खोजो(सत्य)` to `खोजो(असत्य)`. First predict which fallback name will print. Then replace `?.` with `.` and read the compiler's null-safety diagnostic.

<a id="विकल्पसमूह-और-अपेक्षित-विफलता-tagged-unions-and-result"></a>

## Tagged unions and expected failures

When an operation has a fixed set of distinct states, give each state a separate variant with its required payload. The compiler checks all match possibilities. Make expected errors explicit with `मानक.परिणाम<त, द>`; exceptions and cancellation retain separate meanings. Read and run the [detailed tutorial](../tutorial/tagged-unions/README.en.md), [student lookup and Result program](../tutorial/tagged-unions/results.bhash), and [async Result program](../tutorial/tagged-unions/async-result.bhash).
