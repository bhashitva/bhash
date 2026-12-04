<a id="सुरक्षित-दैनिक-प्रोग्रामिंग-safer-everyday-programming"></a>

# Safer everyday programming

[हिन्दी संस्करण](README.md)

Set a person's name on construction, prevent later changes and work with that person without repeating unnecessary types. The [complete example](../../examples/safer-everyday.bhash) has the same meaning on JVM, .NET, native and browser.

<a id="निर्माता-में-अचल-क्षेत्र-constructor-assigned-immutable-fields"></a>

## Constructor-assigned immutable fields

```bhash
वर्ग व्यक्ति {
    निजी स्थिर नामपाठ: पाठ;
    निर्माता(नाम: पाठ) { यह.नामपाठ = नाम; }
    फलन नाम() -> पाठ { लौटाओ नामपाठ; }
}
```

A `स्थिर` field may have a declaration initializer or be assigned in every constructor of its own class. The compiler requires exactly one assignment on every successful path. Reading before assignment, writing twice, assigning another object's immutable field or changing it later through a method are errors. Inherited fields are assigned by their own base constructors.

Separate initializers in both `यदि` branches are valid. A path ending with `फेंको` before initialization needs no assignment; a successful constructor exit through `लौटाओ` does. Checking occurs after `अंततः`. Checks deliberately remain conservative for assignments in loops and possible second assignments through try/catch. Static immutable fields still require declaration initializers.

<a id="स्थानीय-प्रकार-अनुमान-local-type-inference"></a>

## Local type inference

```bhash
स्थिर नाम = "सीमा";       // पाठ
मान गिनती = १;           // पूर्णांक
स्थिर अंक = नया सूची<पूर्णांक>{१,२,३};
```

The initializer determines type **at compile time**. `गिनती = "दो";` remains an error. Mutability of `स्थिर` and `मान` does not change. Continue declaring explicit types in public signatures, parameters, results, fields and foreach bindings. `स्थिर व = रिक्त;` does not infer a type; give an explicit reference type. Lambda parameter/result types remain explicit too.

<a id="सामान्य-विधियाँ-और-अनुमान-generic-methods-and-call-inference"></a>

## Generic methods and call inference

```bhash
वर्ग सहायक {
    फलन पहचान<त>(मूल्य: त) -> त { लौटाओ मूल्य; }
}
```

Call through `सहायकवस्तु.पहचान(१)` or `सहायकवस्तु.पहचान<पूर्णांक>(१)`. Class instance, static and interface methods may have their own type parameters. Generic-class and method type parameters need different names. Virtual/interface dispatch works on concrete specializations; existing `अधिलेखन` rules remain.

Global generic functions also allow `पहचान(१)`. Inference uses arguments, not the expected return type. Types are matched through structures such as `सूची<त>` and `त[]`. For conflicting arguments or types ambiguous from only `रिक्त`, use explicit arguments or typed lambdas. Generic-class arguments remain explicit: `नया पात्र<पाठ>()`.

<a id="प्रकार-की-सीमाएँ-generic-constraints"></a>

## Generic constraints

```bhash
अनुबंध नामित { फलन नाम() -> पाठ; }
फलन नामलो<त: नामित>(वस्तु: त) -> पाठ {
    लौटाओ वस्तु.नाम();
}
```

`नामलो(छात्र)` is accepted only if the student's type implements `नामित`. Merely having a same-named method is insufficient: the contract is nominal. Combine constraints with `<त: नामित & बंदनीय>`. Generic classes may declare the same constraints. Checks occur at calls and closed-type construction. Under the existing specialization model, generic bodies are checked for every used concrete type; full definition-site checking of unused templates is outside this milestone. Variance, wildcards and default type arguments are not included.

<a id="नाम-बदलना-और-उपयोग-ढूँढना-rename-and-find-references"></a>

## Rename and find references

In VS Code, use **F2** on a name to rename and **Shift+F12** for references. Rename proposes Workspace Edits only within the current project; it does not write files itself. Open unsaved buffers retain versions in edits. Comments, string literals, unrelated same-name locals and package portions of imports are unchanged.

Import aliases can be renamed separately. Renaming a type updates the real import target while preserving its alias. Function-overload groups and related interface/override method-name families rename together. A rename capturing another binding is rejected even if the changed code compiles. Dependency caches and other projects are untouched. Fix project errors first; incomplete/ambiguous code may have no safe rename.

<a id="उदाहरण-चलाएँ-run-the-example"></a>

## Run the example

```sh
java -jar bhash-compiler.jar run examples/safer-everyday.bhash --target jvm
java -jar bhash-compiler.jar run examples/safer-everyday.bhash --target clr
java -jar bhash-compiler.jar run examples/safer-everyday.bhash --target native
```

For browser output, use `compile ... --target wasm-browser -o target/safer-web` and serve according to the [browser guide](../../docs/wasm-browser.md). After deployment updates, Playground can run the complete example in Full Program mode.

```text
सीमा २
नमस्ते, भारत!
```

Inferred scalar notebook types persist across cells like earlier explicit scalar bindings. Existing notebook lifetime limits for object bindings do not change. Source order, early return and block scope rules are unchanged.

The separate subsequent [null-safety design](../../docs/null-safety-design.en.md) introduced the proposal for `T?`, `?.` and `??`; they were not implemented by this earlier milestone. See the [null-safety tutorial](../null-safety/README.en.md) for their later implementation.
