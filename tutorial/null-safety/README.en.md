<a id="रिक्त-सुरक्षा-null-safety"></a>

# Null safety

[हिन्दी संस्करण](README.md)

Null safety makes absence part of a value's type. `छात्र` must contain a real student; `छात्र?` may contain a student or `रिक्त`. Accessing an absent student's members can therefore be caught before execution. The [approved design](../../docs/null-safety-design.en.md) explains the decisions.

<a id="सुविधा-चालू-करना-strict-profile"></a>

## Strict profile

In project `bhash.project`:

```properties
name=सुरक्षितअनुप्रयोग
sources=src
nullSafety=strict
```

For one file, Playground Full Program or Jupyter's first cell, put `// bhash:null-safety=strict` at the beginning. Jupyter retains it for later cells; restart before selecting it if bindings already exist. All project source dependencies must use the same profile. Migrate differing packages first and regenerate the dependency lock. Existing projects retain `legacy` behavior without opt-in.

CLI `--null-safety strict` can select one build's profile. A file's strict directive keeps safety enabled; even `--null-safety legacy` does not disable it. Run:

```sh
java -jar bhash-compiler.jar run tutorial/null-safety/null-safety.bhash --target jvm
java -jar bhash-compiler.jar run tutorial/null-safety/null-safety.bhash --target clr
java -jar bhash-compiler.jar run tutorial/null-safety/null-safety.bhash --target native
java -jar bhash-compiler.jar compile tutorial/null-safety/null-safety.bhash --target wasm-browser -o build/null-safety-web
```

Serve browser output over HTTP. JVM needs Java; CLR/browser builds need .NET; native builds need the target toolchain. Older downloaded compiler/extension/kernel versions gain the feature when a new package is published.

<a id="वैकल्पिक-प्रकार-nullable-types"></a>

## Nullable types

```bhash
स्थिर नाम: पाठ = "सीमा";
मान उपनाम: पाठ? = रिक्त;
स्थिर शून्यअंक: पूर्णांक? = ०;
स्थिर अनुपस्थितअंक: पूर्णांक? = रिक्त;
```

The final two values differ. `०`, `असत्य` and `०.०` do not represent absence. `पूर्णांक?`, `दशमलव?`, `तार्किक?`, `बाइट?` and `लघुपूर्णांक?` are supported; `शून्य?` is invalid. New nullable-text array entries are `रिक्त`; ordinary text entries retain default `""`.

`छात्र?[]` is a real array with student-or-null entries. `छात्र[]?` is an optional array whose entries, when present, are real students. `(फलन()->पूर्णांक)?` is an optional callback; `फलन()->पूर्णांक?` is a real callback returning an optional integer.

<a id="जाँच-और-प्रकार-का-संकुचन-flow-narrowing"></a>

## Flow narrowing

```bhash
फलन अगला(अंक: पूर्णांक?) -> पूर्णांक {
    यदि (अंक == रिक्त) { लौटाओ ०; }
    लौटाओ अंक + १;
}
```

The early-return path handles absence; on the remaining path the compiler knows `अंक` exists. Checks also apply in `!= रिक्त` branches, the right side of `&&` and false branches of `||`. Reassignment invalidates old facts. Nonnull initializers/assignments also prove local bindings present. The compiler is conservative about mutable proofs at loops, exception handlers and `प्रतीक्षा`. Do not derive proofs from repeated reads of mutable captures or fields; snapshot into a local `स्थिर` binding and check it.

<a id="सुरक्षित-सदस्य-और-विकल्प-safe-access-and-coalescing"></a>

## Safe access and coalescing

```bhash
स्थिर नाम: पाठ = छात्रवस्तु?.नाम ?? "अज्ञात";
```

`?.` reads the receiver once. If absent, it evaluates neither member nor method arguments. Its result is nullable. `??` evaluates the right expression only when the left is absent. It associates right: `अ ?? ब ?? स` means `अ ?? (ब ?? स)`. Use `?.` again for a subsequent independent access on a nullable receiver.

An awaited right expression or method argument runs only in the chosen branch too. With `अंक ?? प्रतीक्षा अगलामान()`, a present integer neither calls `अगलामान` nor suspends because of the skipped branch.

<a id="संग्रह-और-निर्माता-collections-and-initialization"></a>

## Collections and initialization

`सूची<छात्र>` and `सूची<छात्र?>` are different invariant types. Insertion, assignment and generic calls preserve nullability. `रिक्त` alone cannot infer a type; declare it explicitly. Nullable arguments cannot satisfy non-null class/interface constraints. Do not overload solely by nullability.

Assign reference fields on every successful constructor path. A constructor failing with `फेंको` is not successful initialization. Non-null static references need initializers. Existing numeric, boolean and text zero/empty defaults remain.

```bhash
स्थिर खालीस्थान: छात्र?[] = नया छात्र?[१०];
स्थिर तैयार: छात्र[] = नया छात्र[]{नया छात्र("सीमा")};
```

`नया छात्र[१०]` cannot guarantee ten non-null students, so strict mode rejects it. Choose nullable entries or a complete initializer.

<a id="परिवर्तन-json-और-डेटाबेस-casts-and-missing-values"></a>

## Casts and missing values

In strict mode, `सुरक्षितरूप<पूर्णांक>(मूल)` returns `पूर्णांक?`, null on a wrong runtime type. `परिवर्तित<पूर्णांक>(मूल)` is checked conversion; wrong types or null-to-non-null targets throw. There is no null-forgiving `!`; `!` retains boolean meaning.

JSON `null` is nullable `सर्ववस्तु?`. In SQL, check NULL with `रिक्तहै()` and call typed getters only appropriately; existing getter/transaction/ORM NULL/error policies are unchanged. Missing map keys and invalid JSON retain their contracts rather than silently becoming null everywhere. Map keys and set members cannot be `रिक्त`; this existing runtime validation still applies with nullable generic arguments.

Common diagnostics: `BH3201` needs a null check; `BH3202` stores null in a non-null type; `BH3203` indicates incomplete non-null field/array initialization.

<a id="gc-और-विदेशी-सीमा-runtime-representation-and-boundary"></a>

## Runtime representation and foreign boundary

A present nullable scalar uses the existing typed `सर्ववस्तु` box; absence is a null pointer. This preserves underlying scalar identity and GC roots. Nullable references retain existing reference representation. Async frames, closures and collection slots follow the same rule; there is no sentinel number.

The current C/JNI export ABI does not publish nullable signatures; the compiler rejects them. Before passing optional values to foreign APIs, create wrappers with explicit status and non-null payloads. A future nullable export ABI needs explicit versioned presence/ownership contracts.

See the [complete runnable example](null-safety.bhash) and [expected output](null-safety.expected.txt). Tests include JVM/CLR/native parity, native forced GC, async lowering and browser/notebook smoke coverage.
