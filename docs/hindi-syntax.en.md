<a id="फलन-और-संग्रह-प्रथम-पुनरावृत्ति-functions-and-collection-first-iteration"></a>

# Functions and collection-first iteration

[हिन्दी संस्करण](hindi-syntax.md)

Bhash now declares functions with **`फलन` (Function)**. Collection iteration places the collection before its element, following Hindi word order: “संख्याएँ में प्रत्येक अंक”.

```bhash
फलन दुगुना(अंक: पूर्णांक) -> पूर्णांक { लौटाओ अंक * २; }

फलन मुख्य() -> शून्य {
    स्थिर संख्याएँ: सूची<पूर्णांक> = नया सूची<पूर्णांक>{१,२,३};
    प्रत्येक (संख्याएँ में अंक: पूर्णांक) { लिखो(दुगुना(अंक)); }

    स्थिर तालिका: मानचित्र<पाठ,पूर्णांक> = नया मानचित्र<पाठ,पूर्णांक>{"भारत":१};
    प्रत्येक (तालिका में कुंजी: पाठ, मूल्य: पूर्णांक) { लिखो(कुंजी, मूल्य); }
}
```

**Function** — `फलन` is used for top-level functions, instance members, static members, overrides and interface signatures. It is now reserved and cannot name a variable or type. Longer names such as `फलनमान` remain ordinary identifiers. `कार्य` is no longer reserved.

**For-each** — Arrays, lists, byte buffers and maps place the collection first. A function call or any other collection-valued expression may occur there. One map binding yields keys; two yield keys and values respectively. Both bindings follow `में`.

The collection expression executes only once, before loop variables are declared. Variables are available only in the loop body. Iteration order, element types, mutation rules, `विराम`, `जारी`, exceptions and memory management are unchanged.

<a id="पुराना-स्रोत-बदलना-source-migration"></a>

## Source migration

This is an intentional source-breaking change. Old forms are rejected and have no compatibility mode:

| Old form | New form |
| --- | --- |
| `कार्य जोड़ो(...) -> पूर्णांक { ... }` | `फलन जोड़ो(...) -> पूर्णांक { ... }` |
| `प्रत्येक (अ: पूर्णांक में अंक) { ... }` | `प्रत्येक (अंक में अ: पूर्णांक) { ... }` |
| `प्रत्येक (क: पाठ, व: पूर्णांक में तालिका) { ... }` | `प्रत्येक (तालिका में क: पाठ, व: पूर्णांक) { ... }` |

Update both your source and source dependencies. `कार्य` need not be replaced in messages, comments, ordinary Hindi prose or within longer names. If local package sources change, regenerate their lockfile using the ordinary dependency workflow; do not manually remove old integrity hashes to disable checks.

Rebuild the compiler with `mvn clean verify`. Update VS Code and Playground with the new compiler too; older published versions do not recognize the new keyword. Existing JARs, .NET assemblies or native executables need no source changes just to run again; the next compilation requires the new form. Update old saved Playground drafts and shared source links too.

The shared parser accepts only `फलन` declarations and `प्रत्येक (collectionExpression में binding: Type[, value: Type])`. All backends receive the same checked loop representation; this introduces no new runtime ABI or execution semantics. Rebuild the compiler, bundled library, editor tooling and browser host together when deploying the new syntax.
