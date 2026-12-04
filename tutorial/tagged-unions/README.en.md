<a id="विकल्पसमूह-मिलान-और-परिणाम-tagged-unions-pattern-matching-and-result"></a>

# Tagged unions, pattern matching and Result

[हिन्दी संस्करण](README.md)

<a id="विकल्पसमूह-tagged-union"></a>

## Tagged union

Choose `विकल्पसमूह` when a value has several fixed states with different associated information. A student search can find a student, find none or fail. A single boolean cannot safely represent all three states and their details.

```bhash
विकल्पसमूह छात्रखोज {
    मिला(विद्यार्थी: छात्र);
    अनुपस्थित();
    असफल(संदेश: पाठ);
}
```

`छात्रखोज.मिला(नया छात्र("आशा", ९०))` constructs a value. Payload-free cases also use parentheses: `छात्रखोज.अनुपस्थित()`. Do not use `नया छात्रखोज()`. The family is closed; another class cannot extend it. Payloads are immutable; references to ordinary mutable objects retain those objects' own rules.

<a id="मान-देने-वाला-मिलान-match-expression"></a>

## Match expression

See the [complete student-search/Result example](results.bhash) and [expected output](results.expected.txt). `मिलान` evaluates its selector once and returns the first accepted arm's value, top to bottom.

```bhash
लौटाओ मिलान (उत्तर) {
    विकल्प छात्रखोज.मिला(छात्र(स्थिर नाम, स्थिर अंक)) यदि (अंक >= ८०) => नाम + ": उत्कृष्ट",
    विकल्प छात्रखोज.मिला(स्थिर विद्यार्थी) => विद्यार्थी.नाम,
    विकल्प छात्रखोज.अनुपस्थित() => "छात्र नहीं मिला",
    विकल्प छात्रखोज.असफल(स्थिर संदेश) => संदेश,
};
```

`स्थिर नाम` declares a new immutable local binding available only in that arm. `छात्र(...)` deconstructs record fields in declaration order. `_` accepts any value there and binds no name; do not write `स्थिर _`.

`यदि (...)` is an additional guard. Guards can call functions and throw ordinary exceptions. A false guard proceeds to the next arm. Guarded arms do not count toward exhaustiveness; the second `मिला` above is therefore required. Even a guard written as `सत्य` does not change this rule.

<a id="कथन-वाला-मिलान-match-statement"></a>

## Match statement

For an arm performing multiple operations rather than returning one value, replace `=>` with `: { ... }`. Both forms must cover every possible value. There is no fall-through. `लौटाओ` returns from the function; `विराम` exits the match; `जारी` advances an enclosing loop.

```bhash
मिलान (उत्तर) {
    विकल्प मानक.परिणाम.सफल(स्थिर मूल्य): { लिखो("उत्तर:", मूल्य); }
    विकल्प मानक.परिणाम.असफल(स्थिर दोष): { लिखो("दोष:", दोष); }
}
```

<a id="सम्पूर्णता-और-प्रकार-प्रतिरूप-exhaustiveness-and-type-patterns"></a>

## Exhaustiveness and type patterns

Both forms support `रिक्त`, `सत्य`, `असत्य`, integers, text, enum members, records and nested union patterns. Decimal literals, arbitrary class/property/list patterns and OR/range patterns are unavailable. `शेष` is the final unguarded arm; use it deliberately because future added cases will also enter it.

`स्थिर उपलब्ध: छात्रखोज` accepts only that non-null type. Plain `स्थिर उपलब्ध` binds any value, including null. Strict-null-safety `छात्रखोज?` includes null as a separate possibility. Legacy reference behavior also requires handling null.

```bhash
स्थिर उत्तर: छात्रखोज? = रिक्त;
लिखो(मिलान (उत्तर) {
    विकल्प रिक्त => "अभी खोज नहीं हुई",
    विकल्प स्थिर उपलब्ध: छात्रखोज => विवरण(उपलब्ध),
});
```

Missing arms produce `BH3312`, completely covered/unreachable arms `BH3311`, invalid patterns `BH3310`, and incompatible arm values `BH3314`. Arms need one compatible result type. For intentionally different types, specify a common type such as `सर्ववस्तु`. Bounded checking of very complex patterns can produce `BH3313`; split the match into smaller pieces.

<a id="सामान्य-और-बन्द-प्रकार-generics-and-closed-types"></a>

## Generics and closed types

```bhash
विकल्पसमूह खोज<त> { मिला(मूल्य: त); अनुपस्थित(); }
स्थिर उत्तर = खोज<पूर्णांक>.मिला(७);
```

Construct using closed type `खोज<पूर्णांक>`. When the selector's closed family is known, `खोज.मिला(...)` suffices in a pattern. For a `सर्ववस्तु` selector, specify the complete closed type, such as `खोज<पूर्णांक>.मिला(स्थिर अंक)`. Different type arguments form different nominal families. Generic-record patterns also require explicit type arguments.

<a id="प्रकारयुक्त-परिणाम-typed-result"></a>

## Typed Result

`मानक.परिणाम<त, द>` has cases `सफल(मूल्य: त)` and `असफल(दोष: द)`. Use it to represent expected business failure as explicit data. In the example, division by zero returns `असफल`; callers handle both arms. It does not automatically change ordinary exceptions, cancellation or database API errors.

`मानक.इकाई` is an immutable fieldless record. If success has no useful value, use `मानक.परिणाम<मानक.इकाई, पाठ>` and `नया मानक.इकाई()`. `परिणाम<शून्य, पाठ>` is invalid. An automatically unwrapping/error-propagating `?` operator is outside this feature.

<a id="असमकालिक-परिणाम-asynchronous-result"></a>

## Asynchronous Result

See the [runnable async example](async-result.bhash) and [output](async-result.expected.txt). `असमकालिक फलन ... -> मानक.परिणाम<पाठ, पाठ>` returns ordinary `कार्यफल<परिणाम<...>>`. Await the task first, then match its Result. Async guards and arm values also support `प्रतीक्षा`.

A task completed with `असफल` is a successfully completed task whose domain result is failure. A thrown exception faults the task; cancellation is a separate task state. Existing resource-cleanup, `अंततः` and cancellation rules apply.

<a id="समानता-और-स्मृति-सुरक्षा-equality-and-gc-safety"></a>

## Equality and GC safety

Values are equal with the same closed family, case and equal payloads. Text compares ordinally, nested records/cases structurally, and ordinary mutable objects by identity. Equal immutable results can therefore be map/set keys. Do not use raw hashes, internal class IDs or case order as JSON/database/wire formats; define explicit versioned external mappings.

Shared semantics apply to JVM, .NET, native Linux/Windows and weekly Apple Silicon validation. Every native case has its own fixed GC layout. Selector, payload, capture and async-frame references remain safe through collection and exception cleanup. Application programmers do not allocate/free manually. Internal native runtime ABI is now 18; do not mix old native runtimes with newly generated compiler code.

<a id="उदाहरण-चलाना-running-the-examples"></a>

## Running the examples

Each file is a complete program. With the standalone compiler:

```sh
java -jar bhash-compiler.jar compile tutorial/tagged-unions/results.bhash --target jvm -o results.jar
java -jar results.jar
java -jar bhash-compiler.jar compile tutorial/tagged-unions/results.bhash --target clr -o out/results-clr
java -jar bhash-compiler.jar compile tutorial/tagged-unions/results.bhash --target native -o out/results
```

Run .NET `BhashProgram.dll` with `dotnet`; use `.exe` names for native Windows outputs. Both files also run through VS Code Build/Run and Playground **Full Program** mode. In Jupyter, run union/record/function declarations first, then statements from `मुख्य` in a separate cell; scalar bindings persist. Current object bindings are cell-local. Keep case values and matching in one cell, or define a factory function in a declaration cell and match its return in a later cell. See [build instructions](../../README.md) for host/toolchain setup.

Complete decisions/limits are in the [design](../../docs/tagged-unions-pattern-matching-design.en.md), with its language switch providing the other edition.
