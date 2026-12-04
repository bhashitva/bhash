# Objects and inheritance — Bhash v0.2

[हिन्दी संस्करण](objects-hi.md)

Bhash now has a statically typed, class-based object model on JVM, CLR and browser WebAssembly.
Objects have identity, fields and instance methods. A class may extend one parent
class. This is not a JavaScript prototype or dynamic-property model.

## Vocabulary

| Bhash | Meaning |
| --- | --- |
| `वर्ग` | Class |
| `विस्तार` | Extend one parent class |
| `निर्माता` | Constructor |
| `नया` | Construct a new object |
| `यह` | Current instance (`this`) |
| `आधार` | Parent implementation / base-constructor initializer |
| `सार्वजनिक` | Public member |
| `निजी` | Private member |
| `संरक्षित` | Protected member |
| `अधिलेखन` | Override an inherited instance method |
| `रिक्त` | Null object reference |

Existing keywords are reused: `फलन` declares a member function; `मान` declares
a mutable field; `स्थिर` declares an immutable field or binding. `स्थिर` does
**not** mean a static class member; use `साझा` for that. `शून्य` continues to mean no return value.
The new words are reserved; longer names such as `वर्गीकरण` remain identifiers.

## A complete example

```text
वर्ग गणक {
    फलन गणना(संख्या: पूर्णांक) -> पूर्णांक { लौटाओ संख्या; }
}

वर्ग गुणनफलगणक विस्तार गणक {
    अधिलेखन फलन गणना(संख्या: पूर्णांक) -> पूर्णांक {
        यदि (संख्या <= १) { लौटाओ १; }
        लौटाओ संख्या * यह.गणना(संख्या - १);
    }
}

फलन मुख्य() -> शून्य {
    स्थिर वस्तु: गणक = नया गुणनफलगणक();
    लिखो(वस्तु.गणना(५));
}
```

This prints `१२०`: the base-typed variable dispatches to the derived method.
`examples/factorial-objects.bhash` adds console input and the existing 0–20 guard.
`examples/objects.bhash` demonstrates private/protected fields, constructors,
mutation, base calls and inheritance with a small account model.

## Fields and constructors

```text
वर्ग व्यक्ति {
    निजी मान नाम: पाठ;
    स्थिर सीमा: पूर्णांक = १०;

    निर्माता(नाम: पाठ) {
        यह.नाम = नाम;
    }

    फलन परिचय() -> पाठ { लौटाओ यह.नाम; }
}
```

- Members and constructors are public by default; access modifiers are optional.

## Methods, inheritance and visibility

- Methods use `फलन नाम(...) -> प्रकार { ... }`; `शून्य` remains valid for
  methods returning no value. Inside a method, fields and other methods can be
  named implicitly or through `यह`.

## References, access and lifetime

Class names can be used as variable, field, parameter and return types. A derived
instance can be assigned to a base-class binding or passed/returned where its base
type is expected. Implicit base-to-derived conversions are rejected; explicit checked casts were added later, as documented in [types and conversions](types-conversions.md).
`स्थिर` prevents rebinding a reference; it does not freeze the referenced object.

`.` accesses fields or calls methods and can be chained:
`पात्र.लो().स्वयं().संख्या`. Assignment targets must be mutable variables or fields.
Receivers evaluate once and are null-checked before call arguments or assignment
right-hand sides execute. A null dereference reports a concise runtime error and
returns exit status 1 on all three targets.

`रिक्त` is assignable only to class-reference types. Equality/inequality compare
object identity; comparisons with null and between related class types are allowed.
Unrelated class types cannot be compared. Text retains its existing value equality.
`लिखो` accepts primitive values, so print an object's field or method result rather
than the object reference itself. Memory is managed by the host JVM/.NET GC.

## Run the examples

```bash
mvn clean verify
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/objects.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/objects.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/factorial-objects.bhash --target clr
```

Interfaces, generics, overloads and static members are specified in [v0.3 extensions](contracts-generics.md).
Abstract/final classes, properties and JavaScript-style dynamic fields remain future extensions. Casts and arrays were added later; see [types](types-conversions.md) and [collections](collections.md).
