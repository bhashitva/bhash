<a id="रिक्त-सुरक्षा-का-प्रस्ताव-null-safety-design"></a>

# Null-safety design

[हिन्दी संस्करण](null-safety-design.md)

Status: **Approved design; opt-in implementation is available in source.** Legacy remains the default. Published compiler, extension and kernel availability depends on their next package release.

<a id="उद्देश्य-goals"></a>

## Goals

Make absence explicit in types and require checking possibly null references before use. Rules must agree on JVM, CLR, browser and native. GC and deterministic resource cleanup retain their roles. This is not an ownership/borrow-checker proposal.

<a id="प्रकार-और-व्याकरण-types-and-syntax"></a>

## Types and syntax

Recommendation: in strict mode, values of `छात्र`, `सूची<छात्र>` and `फलन()->छात्र` cannot be null. `छात्र?` is optional; only nullable types accept `रिक्त`. Include nullable scalars such as `पूर्णांक?`; reject `शून्य?`.

```bhash
स्थिर नाम: पाठ = "सीमा";
मान छात्रवस्तु: छात्र? = खोजो(नाम);
यदि (छात्रवस्तु != रिक्त) {
    लिखो(छात्रवस्तु.नाम);
}
स्थिर नामपाठ: पाठ = छात्रवस्तु?.नाम ?? "अज्ञात";
```

This syntax is available in strict profiles. Evaluate the right operand of `??` only when the left is null; evaluate receivers once. Initially provide no unchecked null-forgiving `!` escape. Write explicit-check/exception helpers if needed. Distinguish `T[]?`, `T?[]` and `(फलन()->T)?`.

A successful `प्रकारहै<T>(व)` may narrow stable local `व` in that branch. `सुरक्षितरूप<T>(व)` must return `T?`; a failed cast must not be declared non-null.

<a id="प्रवाह-जाँच-flow-analysis"></a>

## Flow analysis

Track not-null, maybe-null and unreachable states per binding. Merge states through `यदि`, selection, loops, short circuits, early return, throw and try/catch/finally. Checking one branch must not make another safe. After `यदि (व == रिक्त) { लौटाओ; }`, `व` can be safe.

Initially limit smart casts to uncaptured locals and stable bindings. Do not reuse old checks on mutable fields/properties, closure-mutable locals or values that may change across callbacks/await. Snapshot them into stable locals and check. A non-null instance does not imply every field is non-null.

<a id="निर्माण-और-सरणियाँ-initialization-and-arrays"></a>

## Initialization and arrays

Initialize all non-null instance reference fields on every successful constructor path, not only immutable fields. Base this check on constructor-assigned immutable-field definite-assignment machinery. Retain restrictions on virtual calls and escape of partially built objects. Static references also need explicit initialization/cyclic-class-initialization contracts.

Do not let `नया छात्र[१०]` create `छात्र[]` with null entries. Alternatives are `छात्र?[]`, complete literals or an index-to-element factory array builder. Numeric/boolean zero defaults and empty-text defaults may remain. Check element nullability on collection insertion/update too.

<a id="सामान्य-प्रकार-generics"></a>

## Generics

`सूची<छात्र>` and `सूची<छात्र?>` must remain distinct invariant types. Preserve nullability through inference; infer neither local nor generic types from only `रिक्त`. Constraint `T: नामित` requires a non-null implementer. Add nullable bounds or separate not-null constraints only when real library use requires them. Do not allow overloads distinguished only by nullability, avoiding JVM erasure and null-literal ambiguity.

<a id="संहिता-और-विदेशी-सीमाएँ-libraries-and-foreign-boundaries"></a>

## Libraries and foreign boundaries

Audit no-search-result, missing-map-key, JSON null, SQL NULL, optional HTTP-field and ORM nullable-column contracts separately. Use `T?` for ordinary absence; malformed data and transport failures remain exceptions. Do not silently alter existing missing-key/fallback rules such as `मानचित्र.लो`.

Apply declared boundary checks to Java/.NET/C/JNI references; do not assume unknown foreign signatures non-null. Keep C ABI versioning, presence flags and buffer ownership explicit. Browser/WASM capability restrictions remain.

<a id="निरूपण-और-gc-representation-and-gc"></a>

## Representation and GC

Reference `T?` can remain a managed pointer or null. Specify nullable scalars with explicit presence tags and scalar payloads rather than zero, false or NaN sentinels. Backend storage may differ, but public boxing, equality, type-test, collection and serialization rules must agree. Nullable-scalar boxing preserves underlying scalar identity.

Native descriptors trace only actual reference slots. Force GC on present nullable references, boxed scalars, closure captures, suspended async frames and exception paths. Do not interpret integer bits as pointers or retain stale references in absent payloads unnecessarily.

<a id="संक्रमण-और-निदान-migration-and-diagnostics"></a>

## Migration and diagnostics

Recommend project-level `nullSafety=strict` opt-in first, preserving old projects. Version bundled-library strict signatures with the compiler; provide nullable-signature migration guidance. Review any default change separately. Give unsafe dereferences, invalid null assignments and uninitialized non-null fields separate diagnostic codes and Hindi fixes.

Editor diagnostics, hover, completion and rename must share the nullable type graph. Jupyter binding nullability forms part of signatures, requiring restart or explicit redeclaration policy to change. Playground wrappers preserve source locations.

<a id="स्वीकृति-की-जाँच-acceptance-tests"></a>

## Acceptance tests

- Accepted/rejected null assignments, branch narrowing and early exits on every target.
- Constructors, inherited fields, exceptions, finally and array factories.
- Generic constraints, nested collections, overload ambiguity and nullable scalars.
- SQL NULL, JSON null, safe casts and foreign-boundary rejection.
- Rejection of unsafe smart casts after callback mutation/await.
- Native forced GC, boxing/unboxing, async cleanup and browser isolation.
- Existing legacy projects and strict Hindi tutorials on JVM/CLR/native/browser/Jupyter.

<a id="कार्यान्वयन-के-व्यावहारिक-निर्णय-implementation-decisions"></a>

## Implementation decisions

Alongside project profiles, `--null-safety strict` selects one build and `// bhash:null-safety=strict` selects single files/notebooks. Present nullable scalars use existing typed boxing; absent ones use null pointers. `?.`, lazy `??` and lifted conversions lower to source-located helpers/closures. All targets share checked control flow and native GC-root machinery. Awaited fallbacks/member arguments branch directly in caller async states; skipped branches create no extra await/task. Existing always-yielding await and cancellation rules apply only on their actual execution paths.

This initial opt-in requires one profile across a compilation's source packages. Bundled-library JSON/missing-result signatures become nullable through separate audits. SQL typed getters and explicit `रिक्तहै()` policy remain unchanged. The existing C/JNI export ABI rejects nullable signatures rather than guessing new presence/ownership representation. The Hindi tutorial documents this restriction with migration guidance.

Mutable fields/captures get no unsafe smart casts. Stable immutable field chains may narrow after checking. Conservative loop/exception proofs sometimes require explicit local snapshots and rechecking. The [user tutorial](../tutorial/null-safety/README.en.md) gives executable rules.

<a id="स्वीकृत-निर्णय-approved-decisions"></a>

## Approved decisions

१. Accept non-null defaults, `T?` and flow analysis.
२. Include nullable scalars and `?.`/`??` in the first milestone.
३. Initially provide no null-forgiving escape.
४. Use opt-in migration; decide default changes separately.
५. Require complete initialization of non-null reference arrays.
