<a id="मूल-मशीन-साझा-सदस्य-और-वर्ग-आरंभीकरण-native-static-members-and-class-initialization"></a>

# Native static members and class initialization

[हिन्दी संस्करण](native-static-members.md)

`साझा` fields and methods are available on Linux x86-64 / LLVM 18. Generated executables require neither JVM nor .NET. The [complete GC example](../examples/native/static-members.bhash) demonstrates shared-reference lifetime, replacement, exception unwinding and clearing.

<a id="साझा-सदस्य-static-members"></a>

## Static members

```bhash
वर्ग गणक {
    निजी साझा मान कुल: पूर्णांक;
    सार्वजनिक साझा स्थिर नाम: पाठ = "गणक😀";
    सार्वजनिक साझा फलन जोड़ो(न: पूर्णांक) -> पूर्णांक {
        कुल=कुल+न;
        लौटाओ कुल;
    }
}
फलन मुख्य() -> शून्य {
    लिखो(गणक.नाम,गणक.जोड़ो(२),गणक.जोड़ो(३));
}
```

Output is `गणक😀 २ ५`. All instances see the same shared storage. `साझा मान` is mutable; `साझा स्थिर` requires an initializer and rejects later assignment. Shared fields support native scalar, text, object/interface, `सर्ववस्तु`, array, list, map and byte-buffer types. Defaults match instance fields: zero, false, empty text, or `रिक्त` for nullable references.

Methods can be overloaded. Access checks, inherited member lookup and static/instance receiver restrictions come from the shared checker. A type receiver is required outside the class, such as `गणक.जोड़ो(२)`. Shared methods have no `यह` or instance fields. They take no virtual-dispatch/interface slots; static method hiding remains rejected. An inherited member uses its **declaring class**'s storage and initializer.

<a id="आरंभीकरण-अनुबंध-initialization-contract"></a>

## Initialization contract

Initialization is lazy on all three targets. The first static field read/write, static method execution or instance construction initializes the class. Type tests/casts and unused declarations do not. The parent initializes first, then that class's shared fields initialize in declaration order. Even a class without shared fields respects parent initialization and failure.

Side-effect order is explicit:

- `नया क(तर्क())`: class initialization **first**, constructor arguments afterward.
- `क.लो(तर्क())`: arguments first, declaring-class initialization at method entry.
- `क.क्षेत्र=मान()`: right-hand side first, declaring-class initialization before the store.
- `क.क्षेत्र`: initialization before the load, including immutable fields.

Each class has four internal states: unseen, initializing, ready and failed. After success, the initializer never runs again. Failure caches the original Bhash exception object; subsequent uses rethrow that same object. Parent failure also marks the child failed. `प्रयास`/`पकड़ो`/`अंततः` and custom exception identity follow ordinary rules. The runtime permits same-mutator recursive initialization; source initializers still cannot use names, calls or `नया`, so source-level circular initialization is not a new feature of this milestone. Explicit `साझा निर्माता` remains rejected.

JVM and CLR host initialization could otherwise supply different wrappers/retry behavior and constant inlining. Generated managed code now uses explicit Bhash guards, field accessors and cached failures. The language checker enforces shared immutability; generated backing fields are not host `final`/`readonly` constants. Immutable field access therefore cannot bypass class initialization. Infrastructure failures are not converted into Bhash exceptions. This is a single-mutator contract; concurrency/synchronization is a separate milestone.

<a id="सटीक-स्थायी-मूल-संदर्भ-precise-persistent-gc-roots"></a>

## Precise persistent GC roots

Native shared fields do not enter instance payloads or virtual tables. Each field has separate typed global storage. Only **writable slot addresses** of reference fields and cached initialization failures register in the persistent root table. Numeric/boolean fields are never scanned; address-like integers do not retain objects.

Registration happens before program entry and allocates nothing. Each collection reads current slot values; slot addresses remain available for future relocation. Shared-reference writes use a dedicated nonallocating barrier, keeping the compiler/runtime boundary explicit for a future generational collector.

Persistent roots are separate from unwindable stack roots. `फेंको` can remove stack frames while shared graphs and cached failures remain safe. Replacing/clearing makes old unreachable graphs collectible, including cycles. Shutdown clears every persistent slot, removes registrations and performs final collection; `BHASH_GC_STATS=1` expects `live=0` even when the application did not clear fields itself. Internal native ABI v12.

<a id="जाँच-validation"></a>

## Validation

Exact `NativeStaticFixtures` outputs are compared across JVM, CLR and native. Fixtures cover lazy/inherited initialization, overloads, defaults, declaration-order failures, constructor/argument/store ordering, repeated failure identity and allocating `अंततः`. Native runs use `BHASH_GC_STRESS=1` and bounded peak/live checks. The C runtime suite separately checks root replacement/clearing, scalar precision, recursive guards, partial initialization, abandoned stack roots, cached failures and shutdown reclamation. Linux CI also checks LLVM 18 verification, optimized execution, ASan/UBSan and clean-container execution without JVM/.NET.
