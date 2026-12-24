# Bhash Language Specification

[हिन्दी संस्करण](language-spec-hi.md)

Edition: 2026-12-05. Released compiler baseline: [0.31.0](https://github.com/bhashitva/bhash/releases/tag/bhash-0.31.0). This reference also identifies development-branch features separately in §22. Editor and kernel versions are independent; see [Downloads](../DOWNLOADS.md).

## Contents

- [0. Scope and conformance](#section-0)
- [1. Source and lexical rules](#section-1)
- [2. Vocabulary](#section-2)
- [3. Functions and program structure](#section-3)
- [4. Bindings, scope and control flow](#section-4)
- [5. Operators and portable behavior](#section-5)
- [6. Runtime surface](#section-6)
- [7. Object model](#section-7)
- [8. Interfaces, generics, overloads and static members](#section-8)
- [9. Selection statements](#section-9)
- [10. Arrays, collections and iteration](#section-10)
- [11. Exception handling](#section-11)
- [12. Types, conversions and binary data](#section-12)
- [13. Resource scopes](#section-13)
- [14. Deferred design questions](#section-14)
- [15. Function values, lambdas and closures](#section-15)
- [16. Null safety](#section-16)
- [17. Async functions and tasks](#section-17)
- [18. Tagged unions, exhaustive matching and typed results](#section-18)
- [19. Task scheduling, cancellation and asynchronous I/O](#section-19)
- [20. Typed C-library interoperability and runtime ownership](#section-20)
- [21. Standard library and developer documentation](#section-21)
- [22. Package distribution and Python interoperability](#section-22)
- [23. Grammar summary](#section-23)

<a id="section-0"></a>

## 0. Scope and conformance

This document specifies source syntax, static semantics and observable execution behavior. A conforming program shall satisfy the lexical grammar and static constraints for its selected profile and target. A conforming implementation shall preserve the specified observable behavior; target-specific library capabilities are not implied by acceptance of core syntax. “Shall” denotes a requirement; “may” denotes permission. Examples are informative. Linked detailed feature contracts supplement the rules below; historical version labels do not determine current availability. Implementation limits and target dependencies are explicitly identified.

[`Bhash.g4`](../src/main/antlr4/Bhash.g4) defines syntax. `compile` and `run`
validate names, types and control flow; `check` validates syntax only. JVM output
uses Java source lowering; CLR uses C#; `wasm-browser` uses CLR lowering and the
.NET WebAssembly runtime. Native compilation uses LLVM IR and the bundled Bhash
runtime. Shared checking/lowering defines the language contract; hosting and
library availability still depend on the target.

| Target | Execution and scope |
| --- | --- |
| `jvm` | Java 17+; generated application requires a JVM |
| `clr` | .NET 10; generated application requires its .NET runtime |
| `native` | Linux x86-64/glibc, Windows x64/UCRT, macOS Apple Silicon ARM64; executables need neither JVM nor .NET |
| `wasm-browser` | .NET WebAssembly; prepared input and restricted desktop filesystem/server/database access |

Native supports objects, interfaces, generics, collections, exceptions, closures,
async, null safety and tagged unions; it is no longer the initial Linux integer/
literal-text subset. The compiler itself still needs Java. Native builds require
a target toolchain; selected libraries require providers or system dependencies.
Android libraries have a separate C/JNI boundary, not unrestricted desktop API
availability. See [native distribution](native-releases.en.md), [Windows](native-windows.en.md),
[macOS](native-macos.en.md), [Android](android-native-mobile-design.md) and
[browser hosting](wasm-browser.md).

<a id="section-1"></a>

## 1. Source and lexical rules

Function declarations use `फलन`; collection iteration is
`प्रत्येक (sourceExpression में element: Type[, value: Type])`.
The previous `कार्य` function keyword and binding-first loop forms are no longer accepted.
See [Hindi syntax and migration examples](hindi-syntax.en.md).

- UTF-8 source files; `.bhash` extension. The CLI accepts one optional leading BOM.

- Keywords and identifiers are case-sensitive and use Devanagari. No English keyword aliases.

- Identifiers use the pinned Unicode 18.0.0 `bhash-devanagari-1` profile with
  102 starting characters, 205 unconditional continuation characters, and two
  contextual joiners. ASCII digits, Devanagari digits and underscore continue
  names. U+0953/U+0954 remain explicit continuation exceptions.

- ZWJ/ZWNJ are valid only after a virama preceded by an accepted letter and
  optional nukta, and immediately before an accepted letter. Valid joiners are
  removed from identifier comparison spelling before NFC. Bidi controls and
  other default-ignorables are rejected in names. Canonical keyword spellings
  retain their keyword token type and original source spelling.
  See the [identifier decisions](unicode-identifiers-decisions.md),
  [exact generated ranges](identifier-profile.json), and
  [Hindi guide](../tutorial/unicode-identifiers/README.en.md).

- Symbol tables must use NFC-normalized identifier keys via `Identifiers.key`.
  Canonically equivalent names refer to the same symbol and duplicate definitions
  are rejected. The parser preserves original token spelling;
  strings and comments are not normalized as a side effect of name handling.

- Numeric literals use ASCII digits (`123`) or Devanagari digits (`१२३`).
  A single literal cannot mix scripts. Different literals in one file may use either.

- Integers may be decimal or hexadecimal. Hexadecimal literals start with `0x` or
  `0X` followed by one or more ASCII digits or letters `A`–`F` or `a`–`f`.
  `0xFFAD4567` equals `4289545575`. The signed 64-bit limits are
  `-0x8000000000000000` and `0x7FFFFFFFFFFFFFFF`. The same rules apply to
  enum values, selection labels and integer match patterns.
  Real literals require decimal digits on both sides of `.`, as in `१२.५` or
  `12.5`. Exponents and digit separators are invalid.

- String literals use double quotes and allow arbitrary Unicode text. Escapes:
  `\"`, `\\`, `\n`, `\r`, `\t`, and `\uXXXX` with four hexadecimal digits.
  Literal newlines in strings are forbidden. The semantic literal decoder
  rejects unpaired surrogate escapes; supplementary characters can be typed
  directly or represented with a valid escaped surrogate pair.

- Whitespace is insignificant. `//` begins a line comment; `/* ... */` is a
  non-nesting block comment. Unterminated comments and invalid tokens are errors.

- Braces delimit blocks; semicolons terminate simple statements. Danda `।`
  does not substitute for a semicolon.

<a id="section-2"></a>

## 2. Vocabulary

| Spelling | Role | Example |
| --- | --- | --- |
| `संकुल` | Package declaration | `संकुल संस्था.गणित;` |
| `आयात` / `उपनाम` | Import / import alias | `आयात संस्था.गणित.गणक उपनाम गणना;` |
| `प्रत्येक` / `में` | Collection iteration | `प्रत्येक (अंक में अ: पूर्णांक) { ... }` |
| `फलन` | Function declaration | `फलन जोड़(...) -> पूर्णांक { ... }` |
| `अनुबंध` / `पालन` | Interface / implementation | `वर्ग क पालन ख { ... }` |
| `साझा` | Static member | `साझा मान गिनती: पूर्णांक = ०;` |
| `मान` | Mutable binding | `मान गिनती: पूर्णांक = ०;` |
| `स्थिर` | Immutable binding | `स्थिर सीमा: पूर्णांक = १०;` |
| `यदि` / `अन्यथा` | If / else | `यदि (सत्य) { ... } अन्यथा { ... }` |
| `चयन` / `विकल्प` / `शेष` | Selection / case / default | `चयन (संख्या) { विकल्प १: ... शेष: ... }` |
| `प्रयास` / `पकड़ो` / `अंततः` | Try / catch / finally | `प्रयास { ... } पकड़ो (ग: अपवाद) { ... } अंततः { ... }` |
| `फेंको` | Throw / rethrow | `फेंको नया अपवाद("त्रुटि");` / `फेंको;` |
| `अपवाद` | Predeclared exception base class | `गलती.संदेश` |
| `जबतक` | While | `जबतक (गिनती < सीमा) { ... }` |
| `लौटाओ` | Return | `लौटाओ परिणाम;` |
| `विराम` / `जारी` | Break / continue | `विराम;` |
| `लिखो` | Console output statement | `लिखो("उत्तर", परिणाम);` |
| `पढ़ो` | Predeclared integer input function | `स्थिर संख्या: पूर्णांक = पढ़ो();` |
| `बाइट` / `लघुपूर्णांक` | Unsigned 8-bit / signed 32-bit | `परिवर्तित<बाइट>(२५५)` |
| `परिगणना` / `अभिलेख` | Enum / immutable record | `अभिलेख बिंदु(अ: पूर्णांक);` |
| `सर्ववस्तु` | General boxed/reference value | `स्थिर क: सर्ववस्तु = १;` |
| `परिवर्तित` / `प्रकारहै` / `सुरक्षितरूप` | Convert/cast / type test / safe reference cast | `प्रकारहै<बिंदु>(क)` |
| `बाइटबफ़र` | Packed mutable byte sequence | `नया बाइटबफ़र(८)` |
| `पूर्णांक` | Signed 64-bit integer | `४२` |
| `दशमलव` | IEEE 754 binary64 floating-point | `३.१४` |
| `तार्किक` | Boolean | `सत्य`, `असत्य` |
| `पाठ` | Immutable Unicode string | `"भाष"` |
| `शून्य` | No return value (void) | `फलन मुख्य() -> शून्य { ... }` |
| `वर्ग` / `विस्तार` | Class / single class inheritance | `वर्ग छात्र विस्तार व्यक्ति { ... }` |
| `निर्माता` / `नया` | Constructor / allocation | `निर्माता() { ... }`, `नया छात्र()` |
| `यह` / `आधार` | Current instance / base implementation | `यह.नाम`, `आधार.नाम()` |
| `सार्वजनिक` / `निजी` / `संरक्षित` | Access control | `निजी मान अंक: पूर्णांक;` |
| `अधिलेखन` | Explicit virtual override | `अधिलेखन फलन नाम() -> पाठ { ... }` |
| `रिक्त` | Absent value (null) | `स्थिर नाम: पाठ? = रिक्त;` |
| `सत्य` / `असत्य` | Boolean literals | `स्थिर तैयार: तार्किक = सत्य;` |
| `संसाधन` | Deterministic cleanup scope | `संसाधन (क: प्रकार = व्यंजक) { ... }` |
| `असमकालिक` / `प्रतीक्षा` | Async / await | `प्रतीक्षा मानक.कार्य.विलंब(१);` |
| `विकल्पसमूह` / `मिलान` | Contextual union / pattern matching | `विकल्पसमूह उत्तर { मिला(अंक: पूर्णांक); }` |
| `पाठपढ़ो` | Predeclared text input function | `स्थिर पंक्ति: पाठ = पाठपढ़ो();` |

`दशमलव` is IEEE 754 binary floating point, not an exact decimal or financial type.
`शून्य` is a return-type marker, not null and not a value or variable type.

The vocabulary includes reserved tokens and predeclared/contextual names.
`पढ़ो`, `पाठपढ़ो`, `अपवाद` and collection type names are predeclared;
`विकल्पसमूह` and `मिलान` are contextual identifiers, not globally reserved
keywords. `_` is a pattern wildcard, not a declaration name.

<a id="section-3"></a>

## 3. Functions and program structure

```bhash
फलन जोड़(पहला: पूर्णांक, दूसरा: पूर्णांक) -> पूर्णांक {
    लौटाओ पहला + दूसरा;
}

फलन मुख्य() -> शून्य {
    लिखो(जोड़(२, ३));
}
```

A compilation unit has an optional `संकुल` declaration, then zero or more `आयात`
declarations, then top-level constants, functions, classes, interfaces, enums, records and tagged unions. Project builds collect
all source files from `bhash.project` source roots. Top-level declarations are
package-private unless marked `सार्वजनिक`; imports are scoped to their file.
Qualified names and `उपनाम` aliases resolve cross-file references. See the
[project and package rules](projects-packages.md) for source discovery, resolution,
visibility and commands. No top-level executable statements, mutable globals or nested
class declarations are supported. Executables must define exactly one `मुख्य`
returning `शून्य` across the whole project. It can take zero parameters or one
`पाठ[]` parameter containing the [command-line arguments](cli.md#command-line-arguments).
Empty source is syntactically valid but is not a
valid executable. Functions may overload by parameter types; return-type-only overloads are rejected. Classes have their own
member scopes, described in [Objects and inheritance](objects.md). Forward calls
and recursion are permitted; collect function signatures before resolving bodies.
Declared function/lambda parameters and return types are explicit. Local types
and generic call arguments may be inferred. Parameters are immutable bindings.
Arguments evaluate left to right and must match the signature in count and type.

The entry point may also be `असमकालिक फलन मुख्य(...) -> शून्य`; its declared
return remains `शून्य`, while the host drives its task and structured cleanup.
Notebook/scratch hosts additionally support top-level executable statements and
a final expression. In Jupyter, reached top-level scalar bindings persist across
cells even when declared after executable statements; block locals remain local,
and early `लौटाओ;` skips unreached declarations. Non-scalar lifetime restrictions
are documented in the [kernel guide](../editors/jupyter/README.md).

<a id="section-4"></a>

## 4. Bindings, scope and control flow

A top-level `स्थिर` declaration requires an explicit type and a compile-time
initializer. Use `निजी` for file scope, omit the modifier for package scope,
or use `सार्वजनिक` to export the constant.

```bhash
संकुल रंग;
निजी स्थिर मुखौटा: पूर्णांक = 0xFFAD4567;
स्थिर सीमा: पूर्णांक = मुखौटा & 0xFF;
सार्वजनिक स्थिर सफ़ेद: पूर्णांक = 0xFFFFFF;
```

The type must be `पूर्णांक`, `दशमलव`, `तार्किक` or `पाठ`. Initializers may
combine literals and visible constants using grouping, unary operators,
arithmetic, bitwise operations, comparisons, boolean operators and text
concatenation. The result must match the declared type. Calls, object creation,
cyclic references, integer division by zero and nonfinite real results are
compile-time errors. Forward references work across files. Parameters, fields
and local bindings take precedence over unqualified constant names.

Local bindings require an initializer; an omitted type is inferred from it. Public signatures and fields
retain explicit types. Class fields follow the object-model
initialization rules. `मान` allows later assignment;
`स्थिर` prevents rebinding but is not restricted to compile-time constants.
Blocks introduce lexical scopes. Duplicate names within one scope, including
parameters in a function's outermost body scope, are errors. A nested block may
shadow an outer binding. A variable is not in scope within its own initializer.

Conditions must be `तार्किक`; integers are not truthy. `विराम` exits the nearest
loop or selection. `जारी` is legal only within a loop and continues the innermost loop. A void function may
fall through or use `लौटाओ;`. A value-returning function must return a compatible
value on every reachable path. Analysis conservatively assumes a loop can execute
zero times, even for a literal true condition. Code after an unconditional return,
break or continue is rejected as unreachable. Only function calls may be standalone expression
statements, although the grammar intentionally accepts a wider expression here.
Assignments are statements, not expressions; targets may be mutable bindings, fields
or checked collection indices.

An instance `स्थिर` field can have a declaration initializer or be assigned
exactly once on every successful constructor path in its declaring class.
Reading before assignment, reassigning it, assigning through another object or
from an ordinary method is rejected. Throwing paths need not finish initialization.
Base fields belong to their base constructor. Static immutable fields still need
declaration initializers. Field initializers remain constant expressions;
constructor bodies can allocate and call functions.

```bhash
वर्ग व्यक्ति {
    निजी स्थिर नामपाठ: पाठ;
    निर्माता(नाम: पाठ) { यह.नामपाठ = नाम; }
    फलन नाम() -> पाठ { लौटाओ नामपाठ; }
}
फलन मुख्य() -> शून्य {
    स्थिर छात्र = नया व्यक्ति("सीमा");
    लिखो(छात्र.नाम());
}
```

<a id="section-5"></a>

## 5. Operators and portable behavior

Precedence, highest to lowest; binary operators associate left to right except
`??`, which associates right to left. Prefix unary operators nest from the right:

| Level | Operators | Meaning |
| --- | --- | --- |
| 1 | `(...)`, calls, `.`, `?.`, `[...]` | Grouping, invocation, member/safe-member access, indexing |
| 2 | `!`, `~`, unary `-`, unary `+`, `प्रतीक्षा` | Negation / bitwise complement / sign / await |
| 3 | `*`, `/`, `%` | Multiply / divide / remainder |
| 4 | `+`, `-` | Add / subtract |
| 5 | `<<`, `>>`, `>>>` | Left / arithmetic right / logical right shift |
| 6 | `<`, `<=`, `>`, `>=` | Numeric comparison |
| 7 | `==`, `!=` | Value equality |
| 8 | `&` | Bitwise AND |
| 9 | `^` | Bitwise XOR |
| 10 | `\|` | Bitwise OR |
| 11 | `&&` | Short-circuit AND |
| 12 | `\|\|` | Short-circuit OR |
| 13 | `??` | Lazy null coalescing; right-associative |

- Integer/real mixing requires `परिवर्तित<T>(value)`. `बाइट` and `लघुपूर्णांक`
  operands promote to `पूर्णांक` in integer expressions; assignment/argument
  conversions remain explicit. See [conversion rules](types-conversions.md).

- Integer range: −2^63 through 2^63−1. Out-of-range literals are compile-time
  errors. The constant checker handles unary minus before range validation
  so that the minimum signed integer can be expressed.

- Integer arithmetic wraps in two's complement. Integer division truncates
  toward zero; remainder has the dividend's sign. Division/remainder by zero
  raises a catchable `अपवाद`; an uncaught failure terminates execution. MIN / −1 yields MIN; MIN % −1 yields zero.

- `&`, `|`, `^`, `~`, `<<`, `>>` and `>>>` accept integers only. Bitwise results
  preserve 64-bit two's-complement representation. Shift distance is `count & 63`,
  including negative and wide counts. `>>` sign-extends; `>>>` zero-fills, while
  retaining a signed result (a zero-distance shift preserves its input).
  Shift characters must be adjacent. Nested generic closers remain supported.
  See [bitwise rules and the bitboard example](bitwise.md).

- Real operations use binary64; division by zero and NaN follow IEEE 754.
  `%` is integer-only. Native backends must avoid unsafe fast-math assumptions.

- `&&` and `||` evaluate the right operand only when needed. Other operands
  evaluate left to right. `!` accepts booleans only; unary signs accept numbers.

- Ordering comparisons require numbers. Equality accepts matching numeric,
  boolean or text types. Text equality compares Unicode scalar sequences with
  no normalization. `पाठ + पाठ` concatenates text; other values are not implicitly
  converted to text. Records/unions have structural equality; ordinary class and
  collection references use identity. Boxing preserves exact scalar kinds.

- Chained comparisons such as `१ < २ < ३` parse, but fail type checking because
  the first comparison produces a boolean. Use `१ < २ && २ < ३`.

Implementations shall preserve these rules independently of host-platform defaults.

<a id="section-6"></a>

## 6. Runtime surface

`पढ़ो()` is a predeclared, zero-argument function returning `पूर्णांक`. Its name
cannot be redeclared as a function. Each call reads one UTF-8 line from stdin,
strips leading/trailing whitespace using Java `String.strip`, and accepts an
optional ASCII `+` or `-` followed by one or more ASCII digits or one or more
Devanagari digits. Scripts cannot be mixed within an input integer. Empty lines,
multiple values on one line, malformed UTF-8, EOF and out-of-range values raise
`अपवाद`. An uncaught input failure is reported on stderr with exit status 1. Multiple calls
consume successive lines. This is integer input only, not arbitrary text input.

`पाठपढ़ो()` reads the next UTF-8 line as text, excluding its line terminator;
EOF and invalid UTF-8 are errors. Browser input comes from the prepared input
field instead of an interactive terminal.

`लिखो` accepts zero or more printable scalar arguments, prints them separated by a
single space, then appends a newline and flushes stdout. `लिखो();` prints a blank
line. Output is UTF-8. Integers use Devanagari digits; booleans use `सत्य` /
`असत्य`. JVM, CLR and native use the same [binary64 text rules](native-decimals.en.md#स्वरूपण-formatting).
Console output uses Devanagari digits. Conversions to text and finite JSON numbers
use ASCII digits. Punctuation, exponent markers, `NaN` and `Infinity` are retained
in console and text conversion. Text arguments are printed unchanged.

Integer arithmetic retains wrapping behavior; no arbitrary-precision integer type is defined.

General-purpose formatting uses `मानक.पाठ्य.स्वरूप` with indexed placeholders,
alignment and numeric precision; this is a library function, not interpolation
syntax. See the [Hindi formatting guide](../tutorial/standard-library/08-formatting.en.md).

Strings are immutable sequences of Unicode scalars; their physical representation
may differ by backend. Text has no indexing or character type yet. Manual memory-management syntax is not implemented. Managed targets use host GC; native
uses precise, stop-the-world, nonmoving mark-and-sweep with traced descriptors
and compiler-maintained roots. Deterministic resource cleanup is separate from
GC; use explicit close/resource scopes for external resources.

<a id="section-7"></a>

## 7. Object model

Classes, fields, constructors, instance methods, single inheritance, explicit virtual
method overrides, public/private/protected access and nullable class references are
implemented on JVM, CLR/browser and native. Class types can appear in locals, fields,
parameters and return positions; derived-to-base assignment is implicit. Text is
still a primitive value, while class equality uses reference identity.

Reserved object-model keywords: `वर्ग`, `विस्तार`, `निर्माता`, `नया`, `यह`, `आधार`,
`सार्वजनिक`, `निजी`, `संरक्षित`, `अधिलेखन` and `रिक्त`. Existing `फलन`, `मान`
and `स्थिर` are reused for members. `स्थिर` denotes immutability, not static storage.
All detailed syntax, initialization order, constructor-safety constraints and access
rules are specified in [Objects and inheritance](objects.md).

Strict null safety changes reference/default-initialization rules; do not apply
legacy nullable-field assumptions to strict code. Abstract classes, user-defined
final/sealed modifiers, properties/indexers and user-defined operators are absent.

<a id="section-8"></a>

## 8. Interfaces, generics, overloads and static members

`अनुबंध` declares an interface; classes use `पालन` to implement one or more contracts.
`साझा` marks static fields/methods. Classes, interfaces, global functions and
member methods support type parameters and arguments (`पात्र<पूर्णांक>`, `पहचान<पाठ>("नमस्ते")`). Functions,
methods and constructors can overload by their parameter type lists. All targets use the
same overload resolution, specialization and interface-validation rules.
See [contracts/static-member rules](contracts-generics.md) for the original model
and [current generic-method/inference rules](../tutorial/safer-everyday/README.en.md) for additions.

Generic function/method calls infer type arguments from actual arguments,
including nested generic/array structure, not the expected return type.
Ambiguous/conflicting arguments require explicit types. Class type arguments and
lambda signatures remain explicit. Generic parameters are invariant; variance,
wildcards and default arguments are absent. `<त: नामित & मानक.बंदनीय>` requires
nominal conformance to both bounds. Closed types/calls check constraints; bodies
are checked for used concrete specializations, not fully at an unused template's
definition site. Class and member type-parameter names must not collide.

```bhash
अनुबंध नामित { फलन नाम() -> पाठ; }
वर्ग छात्र पालन नामित {
    फलन नाम() -> पाठ { लौटाओ "आशा"; }
    फलन पहचान<त>(मूल्य: त) -> त { लौटाओ मूल्य; }
}
फलन नामलो<त: नामित>(वस्तु: त) -> पाठ { लौटाओ वस्तु.नाम(); }
फलन मुख्य() -> शून्य {
    स्थिर विद्यार्थी = नया छात्र();
    लिखो(नामलो(विद्यार्थी), विद्यार्थी.पहचान(७));
}
```

Static members belong to the declaring class; explicit access uses a type receiver.
Static methods do not dispatch virtually and cannot be overridden. Static field
initializers remain constant-only; no user-defined static constructor exists.
Native static references are precise GC roots.

<a id="section-9"></a>

## 9. Selection statements

`चयन (expression) { विकल्प literal: statements शेष: statements }` supports integer,
text, boolean and enum selectors. A visible top-level constant may label an integer, text or boolean case. Typed enum labels belong to the selector family;
raw integral labels do not substitute for enum members. The selector evaluates once; sections have independent scopes
and do not fall through. Consecutive case labels may share a body. `विराम` exits the
nearest loop or selection; `जारी` continues the enclosing loop. See [selection rules](switch.md).

<a id="section-10"></a>

## 10. Arrays, collections and iteration

`त[]` (also `सरणी<त>`) is an invariant fixed-length array. `सूची<त>` and
`मानचित्र<क,व>` are predeclared invariant reference types. Collections support
indexing, checked writes and typed initializers; lists grow and maps preserve
insertion order. `प्रत्येक (source में element: type)` iterates elements or map
keys, and a second typed binding iterates map values alongside their keys.
See [collection rules](collections.md) for APIs, equality, mutation checks,
array dimensions, evaluation order and multi-file examples.

`मानक.समुच्चय<त>` is an invariant, insertion-ordered Set from the library,
not a reserved keyword. `जोड़ो`, `हटाओ` and `है` return booleans; `संघ`,
`प्रतिच्छेद` and `अंतर` produce new sets. `प्रत्येक` accepts one typed element
binding. Equality/hashing follow the scalar, structural record/union and ordinary
reference-identity rules. See the [Hindi Set guide](../tutorial/standard-library/09-sets.en.md)
and [complete API](../tutorial/standard-library/reference/types/समुच्चय.en.md).

```bhash
आयात मानक.समुच्चय;
फलन मुख्य() -> शून्य {
    स्थिर नाम = नया समुच्चय<पाठ>();
    नाम.जोड़ो("आशा");
    नाम.जोड़ो("आशा");
    प्रत्येक (नाम में सदस्य: पाठ) { लिखो(सदस्य); }
}
```

<a id="section-11"></a>

## 11. Exception handling

`प्रयास block पकड़ो (name: type) block ... अंततः block` supports ordered typed
handlers and optional cleanup; try/finally without a catch is also valid.
`अपवाद` is the predeclared exception base class with a readonly `संदेश: पाठ`.
`फेंको expression;` throws an exception; `फेंको;` inside a catch rethrows its
current exception. Runtime failures are also catchable as `अपवाद`.
Exceptions are unchecked. Finally executes across normal and abrupt completion;
control cannot return or jump out of finally. See [exception semantics](exceptions.md)
for subtype matching, scopes, replacement exceptions and host limitations.

<a id="section-12"></a>

## 12. Types, conversions and binary data

`बाइट` is unsigned 8-bit and `लघुपूर्णांक` is signed 32-bit. Explicit numeric
conversions are checked; fractional-to-integer conversions truncate toward zero.
Small integral expression operands promote to `पूर्णांक`; assignments and
arguments still require explicit conversion. `सर्ववस्तु` stores boxed scalars
and references while preserving runtime type identity. `प्रकारहै<T>`,
`परिवर्तित<T>` and `सुरक्षितरूप<T>` implement tests, checked conversions/casts
and nullable reference casts, including invariant generic collections.

`परिगणना` introduces typed enum members/codes and named switch labels.
`अभिलेख` introduces sealed immutable records with generic parameters,
structural equality and hashing. `बाइटबफ़र` provides packed bytes, indexed
access/iteration, binary64/signed-64 binary reads/writes with explicit endianness,
copying and strict UTF-8 encoding/decoding. See [complete type rules](types-conversions.md).

<a id="section-13"></a>

## 13. Resource scopes

`संसाधन (name: Type = expression) { ... }` introduces an immutable local resource
binding. `संसाधन` is reserved. Evaluate the initializer once, check assignment
compatibility and reject null before entering the body. Type must expose an
accessible instance `बंदकरो() -> शून्य`; `मानक.बंदनीय` supplies the common interface.
The binding is visible only in the body, not its initializer or subsequent code.

Invoke close when the body exits normally, returns, breaks, continues or throws.
An initializer that fails has acquired no resource to close. Nested scopes close
in reverse order. Cleanup follows the existing `अंततः` exception-precedence rule:
a close failure replaces a pending exception or return; there is no suppressed
exception list in this edition. Fatal process/host failures are outside the
cleanup guarantee. See [application foundations](application-foundations.md) for
stream ownership, GC-root handling and target restrictions.

<a id="section-14"></a>

## 14. Deferred design questions

Not implemented: exact decimal/arbitrary-precision numeric types, abstract
classes and user-defined final/sealed modifiers, generic variance/wildcards,
full definition-site generic checking, user-defined operators/properties,
user-defined iteration protocols, general shared-memory threads, and a public
package registry. Native support does not imply arbitrary host-library access,
WASI or identical OS-specific library availability. Record bodies and richer
list/property/range/OR patterns remain future work. Tail-call optimization is not
guaranteed; deep recursion can exhaust the host stack.

Generic member methods, record/case patterns, async I/O and typed C bindings are
implemented, even where an older linked milestone document uses future tense.

<a id="section-15"></a>

## 15. Function values, lambdas and closures

Function types use `फलन(T1, T2) -> R`; lambdas use
`फलन(नाम: प्रकार) -> परिणाम { ... }`. Signatures are structural and invariant;
parameters and returns remain explicit. Functions can be passed, returned, stored
and invoked. Unambiguous named functions and closed generic specializations can
be values. An explicit typed lambda resolves ambiguous overloaded function or method callbacks.
No implicit single-method-interface conversion is provided.

Immutable bindings are captured by value (object references retain identity);
mutable locals share a heap cell. Each declaration execution and foreach iteration
has its own binding. Escaping closures retain captures; capturing a resource does
not postpone its close. Captured `यह` retains its object; direct `आधार` in a
lambda is rejected. See [function-value rules](function-values.md) and the
[Hindi tutorial](../tutorial/functions/README.en.md).

```bhash
फलन मुख्य() -> शून्य {
    मान गिनती = ०;
    स्थिर अगला: फलन() -> पूर्णांक = फलन() -> पूर्णांक {
        गिनती = गिनती + १;
        लौटाओ गिनती;
    };
    लिखो(अगला(), अगला());
}
```

<a id="section-16"></a>

## 16. Null safety

Legacy behavior remains the default. Enable strict checking through
`nullSafety=strict` in `bhash.project`, `--null-safety strict`, or an initial
`// bhash:null-safety=strict` source directive. A strict source directive is not
disabled by a legacy CLI flag. Source dependencies must use the same profile.
In Jupyter select the directive before creating bindings; restart the kernel
to change an established profile.

In strict mode `T` is non-null and `T?` permits absence, including nullable scalars.
`शून्य?` is invalid. `T?[]` and `T[]?` distinguish nullable elements from a nullable
array. `(फलन()->पूर्णांक)?` is a nullable callback; `फलन()->पूर्णांक?` is a non-null
callback returning a nullable integer. Collections preserve invariant nullability.
An initializer containing only `रिक्त` cannot infer a type.

`?.` evaluates its receiver once and skips member/method-argument evaluation when
absent; its result is nullable. `??` evaluates fallback only if needed. Null tests
narrow eligible locals on each flow path. Writes, mutable captures, loops,
exceptions and suspension invalidate unsafe proofs; snapshot mutable fields into
immutable locals before narrowing. Non-null references require successful
constructor initialization; non-null static references need initializers.
Numeric/boolean/empty-text defaults remain. Non-null reference arrays need full
initializers or nullable element types. Overloads cannot differ only by nullability.

Strict safe casts such as `सुरक्षितरूप<पूर्णांक>(value)` return `पूर्णांक?`;
failed checked casts to non-null types raise `अपवाद`. There is no postfix
null-forgiving `!`; prefix `!` is boolean negation. Missing lookup/JSON/database
values have explicit library contracts, not an automatic non-null conversion.
See the [Hindi guide](../tutorial/null-safety/README.en.md) and
[design decisions](null-safety-design.en.md).

```bhash
// bhash:null-safety=strict
अभिलेख छात्र(नाम: पाठ);
फलन मुख्य() -> शून्य {
    स्थिर विद्यार्थी: छात्र? = रिक्त;
    लिखो(विद्यार्थी?.नाम ?? "अज्ञात");
}
```

<a id="section-17"></a>

## 17. Async functions and tasks

The task-core contract is specified in [task-core-implementation.md](task-core-implementation.md).
An `असमकालिक फलन` returns `कार्यफल<T>` to callers while its body returns T.
`प्रतीक्षा` suspends only inside async bodies. An async `मुख्य` drives
structured task completion. `असमकालिक संसाधन` awaits `बंदकरो()->कार्यफल<शून्य>`;
both sync and async resources drain children before disposal. See the
[Hindi tutorial](../tutorial/async/README.en.md) and [approved design](async-await-design.md).

<a id="section-18"></a>

## 18. Tagged unions, exhaustive matching and typed results

`विकल्पसमूह` and `मिलान` are contextual identifiers. A union has one or more
named cases, each with parenthesized immutable payload fields and a semicolon.
The family is closed and nominal. Construct `Family<types>.Case(values)`, including
`Case()` without payload. Cases are not public source types; the family cannot
be directly instantiated or extended.

`मिलान(selector)` evaluates once and tries arms in order. Expression arms use
`विकल्प pattern यदि(guard) => expression` separated by commas; statement arms
use `विकल्प pattern यदि(guard): { statements }`. Guards are optional. `_` is a
wildcard; `स्थिर name` binds an immutable arm-local value; `स्थिर name: NonNullType`
performs a non-null type test. Null, boolean, integral, text and typed enum
constants, nested record patterns and nested case patterns are supported.
Decimal literal, OR/range/list/property patterns are absent. Generic case patterns
can omit owner arguments only when the selector supplies a closed family;
universal selectors require explicit closed arguments. Record type arguments
remain explicit.

Both forms require exhaustive coverage. Guards do not establish coverage.
An unguarded final `शेष` is a catch-all; fully covered later arms are errors.
Nullable/legacy reference domains include null. Analysis is limited to 10,000
coverage states and nesting depth 64; excessive complexity is rejected. Branch
results need a common assignable type or explicit expected type. Return/throw/
break/continue follow the enclosing function/control-flow rules. Await in guards
or results requires async context and preserves cancellation/resource cleanup.

Equality/hashing require the same closed family and case; payloads use record
rules: exact scalar kinds, ordinal text, structural nested record/union values
and identity for ordinary mutable references. Traversal is iterative and memoizes
shared values. Numeric enum semantics and non-exhaustive `चयन` remain unchanged.

`मानक.परिणाम<त, द>` has `सफल(मूल्य:त)` and `असफल(दोष:द)`.
`मानक.इकाई` is an empty immutable record for success without useful payload;
union arguments cannot be `शून्य`. Result does not implicitly unwrap, propagate
errors or convert exceptions, task faults, cancellation, SQL NULL or not-found
values. Direct C/JNI union/Result exports are rejected; supported wrappers can
use them internally. See the [Hindi tutorial](../tutorial/tagged-unions/README.en.md)
and [design](tagged-unions-pattern-matching-design.en.md).

```bhash
// bhash:null-safety=strict
फलन दुगुना(अंक: पूर्णांक) -> मानक.परिणाम<पूर्णांक, पाठ> {
    यदि (अंक < ०) { लौटाओ मानक.परिणाम<पूर्णांक, पाठ>.असफल("ऋणात्मक अंक"); }
    लौटाओ मानक.परिणाम<पूर्णांक, पाठ>.सफल(अंक * २);
}
फलन मुख्य() -> शून्य {
    स्थिर उत्तर: मानक.परिणाम<पूर्णांक, पाठ> = दुगुना(३);
    स्थिर विवरण: पाठ = मिलान (उत्तर) {
        विकल्प मानक.परिणाम.सफल(स्थिर मूल्य) => परिवर्तित<पाठ>(मूल्य),
        विकल्प मानक.परिणाम.असफल(स्थिर दोष) => दोष,
    };
    लिखो(विवरण);
}
```

<a id="section-19"></a>

## 19. Task scheduling, cancellation and asynchronous I/O

Tasks use a cooperative dispatcher; async does not make CPU work parallel.
Await evaluates its operand once and yields through the scheduler, including
for a settled task. Invocations own child tasks; resource scopes drain children
before close. Faults request cancellation; cleanup is shielded from implicit
cancellation, while explicit tokens remain effective. No public synchronous
blocking wait or implicit task/Result conversion exists.

`मानक.कार्य.विलंब` and `छोड़ो` provide timers/yielding. Tokens/sources support
cooperative cancellation and deadlines. Cancelling a wait does not automatically
cancel its producer. Await-free loops and blocking synchronous calls cannot stop
cooperatively until yielding. Browser Stop allows a bounded cleanup grace period
before forced termination; forced termination cannot guarantee cleanup.

Asynchronous HTTP/database adapters are implemented; older task-core designs
are not current availability lists. Use explicit asynchronous operations to avoid
blocking the dispatcher. Browser networking obeys CORS/capability restrictions;
database drivers and server APIs remain target-dependent. See [async I/O](../tutorial/async-io/README.en.md),
[task semantics](task-core-implementation.md) and the [API reference](../tutorial/standard-library/reference/README.en.md).

```bhash
असमकालिक फलन मुख्य() -> शून्य {
    प्रतीक्षा मानक.कार्य.विलंब(१);
    लिखो("कार्य पूरा हुआ");
}
```

<a id="section-20"></a>

## 20. Typed C-library interoperability and runtime ownership

C bindings use a reviewed `bhash.ffi.json` manifest, generated typed declarations,
validated ABI contracts and checksummed per-target artifacts. Native uses the C
boundary, JVM uses JNI, and CLR uses generated interop. Supported wire types
include fixed-width scalars, UTF-8/byte buffers and opaque owned resources.
Call-scoped borrowed/copied buffers cannot be retained. Owned results use the
declared release function, including when conversion fails.

No Bhash heap pointer escapes to C. Managed arguments/results remain rooted
across conversion. Explicit close is idempotent and invalidates resource aliases.
Finalization queues reserved cleanup records; the owner thread runs vendor
destructors. Reentry, cross-runtime/thread use and busy resources are rejected.
No raw-pointer syntax, callbacks, varargs, C++ ABI, arbitrary struct exports or
general Java/.NET foreign-object model is provided. Direct union/Result exports
are excluded; use supported wrappers. Browser builds reject unsupported provider
capabilities. See [binding contracts and packaging](typed-c-library-bindings.en.md).

`मानक.संपीड़न` provides bounded zlib/gzip with typed results through verified
bundled providers on supported desktop targets. Source packages use local or
pinned-Git dependencies, `bhash.project` declarations and `bhash.lock`. Restore
is explicit; compilation/editor lookup does not silently download binding
artifacts. See [compression](../tutorial/compression/README.en.md) and
[package management](source-packages.md).

<a id="section-21"></a>

## 21. Standard library and developer documentation

This specification defines language rules. The standard library also provides
text/formatting, math/random, JSON, dates/time, streams/files/paths,
configuration/logging/testing, HTTP/TLS/WebSockets, authentication, database
providers, ORM and migrations. Their APIs and installation/capability limits are
library contracts, not new language keywords. Begin with the
[complete Hindi API index](../tutorial/standard-library/reference/README.en.md),
[Hindi book](../book/README.en.md) and [tutorial index](../tutorial/README.en.md).


<a id="section-22"></a>

## 22. Package distribution and Python interoperability

Package distribution is a tooling contract distinct from source-level package declarations. The released package workflow supports exact semantic versions, explicit add/update, pinned Git source, checked lockfiles and deterministic source archives. Compilation and editor analysis shall not silently resolve newer versions or download providers. See [distribution rules](package-distribution.en.md) and [source packages](source-packages.md). An index is not a general-purpose public registry.

**Released Python library support (0.31.0).** JVM and desktop CLR use trusted CPython 3.10+ selected by the absolute `BHASH_PYTHON` path. Their persistent worker starts on first use; bounded requests time out after 30 seconds by default. Python-enabled browser programs preload Pyodide and NumPy in the disposable execution worker before Bhash statements run; the host enforces a whole-run budget. Generated typed wrappers support scalars, recursive collections, keywords, constructors, methods and attributes. These are library/tooling interfaces, not new grammar. Desktop Python runs with the current account's permissions; browser execution has the capabilities of its separate-origin worker. Native desktop executables support the same typed bindings through a distinct [CPython worker adapter](python-interop.en.md#native-execution). Android deployments have a separate embedding contract. See [setup](python-interop.en.md), [wrappers](python-wrappers.en.md), [bindings](python-bindings.en.md), [Excel](python-excel.en.md) and [plotting](python-plot.en.md).

<a id="section-23"></a>

## 23. Grammar summary

The following abbreviated EBNF is informative; the complete [ANTLR grammar](../src/main/antlr4/Bhash.g4) defines the recognized syntax. Quoted words denote terminals, brackets optional constructs, braces repetition, and vertical bars alternatives. Static constraints in this specification apply after parsing.

```text
program = [packageDecl] {importDecl} {["सार्वजनिक"] declaration} EOF ;
packageDecl = "संकुल" qualifiedName ";" ;
importDecl = "आयात" qualifiedName ["उपनाम" identifier] ";" ;
declaration = functionDecl | classDecl | interfaceDecl | enumDecl
            | recordDecl | unionDecl ;
functionDecl = ["असमकालिक"] "फलन" identifier [typeParameters]
               "(" [parameters] ")" "->" returnType (block | ";") ;
parameter = identifier ":" valueType ;
parameters = parameter {"," parameter} ;
block = "{" {statement} "}" ;
variableDecl = ("मान" | "स्थिर") identifier [":" valueType]
               "=" expression ";" ;
foreach = "प्रत्येक" "(" expression "में" parameter ["," parameter] ")" block ;
returnType = valueType | "शून्य" ;
```
A semicolon-only function declaration is subject to interface/member semantic rules; grammar acceptance alone does not establish validity.
