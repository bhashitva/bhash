<a id="मूल-मशीन-अपरिवर्तनीय-अभिलेख-native-immutable-records"></a>

# Native immutable records

[हिन्दी संस्करण](native-records.md)

`अभिलेख` is available on Linux x86-64 / LLVM 18, including [generic records](native-generics.en.md). Generated executables require neither JVM nor .NET. See the [complete GC example](../examples/native/records.bhash).

<a id="निर्माण-और-क्षेत्र-construction-and-fields"></a>

## Construction and fields

```bhash
अभिलेख बिंदु(अ: पूर्णांक, ब: पूर्णांक);
अभिलेख स्थान(नाम: पाठ, केंद्र: बिंदु);
अभिलेख खाली();
फलन मुख्य() -> शून्य {
    स्थिर क: स्थान=नया स्थान("भारत😀",नया बिंदु(२,३));
    स्थिर ख: स्थान=नया स्थान("भारत"+"😀",नया बिंदु(२,३));
    लिखो(क.नाम,क.केंद्र.अ,क==ख,नया खाली()==नया खाली());
    स्थिर म: मानचित्र<स्थान,पाठ> = नया मानचित्र<स्थान,पाठ>{क:"मिला"};
    लिखो(म[ख]);
}
```

Output is `भारत😀 २ सत्य सत्य`, followed by `मिला`. Constructor arguments fill fields in declaration order and evaluate once, left to right. Fields are public and immutable. The shared checker rejects constructor arity/type errors, duplicate fields, field assignment and record inheritance. Empty records are valid too.

Native scalar, text, enum, record, ordinary object/interface, `सर्ववस्तु`, array, list, map and byte-buffer fields are supported. Nullable reference fields can hold `रिक्त`. Existing text non-nullability applies. Fields can contain [user-defined generics](native-generics.en.md) and built-in generic collections.

<a id="समानता-और-हैशिंग-equality-and-hashing"></a>

## Equality and hashing

Record `==`/`!=` is structural for **the same nominal record type**. Fields compare individually; different declared record types are unequal even with equal fields.

- Text compares by ordinal value; nested records compare by their fields.
- Integers, booleans and numeric widths retain existing exact-type rules. Boxed `पूर्णांक`, `लघुपूर्णांक` and `बाइट` remain distinct types in `सर्ववस्तु`.
- Record-field decimals use collection equality: NaNs compare equal to one another, and `-0.0` equals `+0.0`. This does not change standalone decimal `NaN == NaN`.
- Enums, ordinary objects, arrays, lists, maps and buffers compare by identity.
- Null fields match equal null fields; member access through a null record reference raises the existing Hindi null-member error.

Immutable fields do not imply deep immutability. A record's list/array/map, buffer or ordinary object can change. Because their comparison/hash uses identity, mutation does not prevent finding the record as a map key.

Records are structural keys in typed and `सर्ववस्तु` maps; equal replacement keys update existing entries. Hashing incorporates nominal type and declaration-order fields. Equal values have equal hashes on one target; raw hash numbers are neither portable across processes/targets nor a public serialization format. Nested records are hashed; referenced mutable objects/collections are not traversed by content.

`सर्ववस्तु` round trips, checked casts, type tests and safe casts follow nominal reference rules. This milestone adds no automatic reflective text/JSON serialization of records; use explicit data maps/lists or primitive fields.

<a id="स्मृति-अनुबंध-memory-contract"></a>

## Memory contract

Records are ordinary heap objects: a nominal metadata pointer followed by an 8-byte carrier per field. Only the low bit matters in boolean fields, so equality/hash ignores padding bits. Only reference fields appear in precise GC descriptors. Constructor arguments, the new receiver and returned records use writable roots, including through allocating `अंततः` and exceptions. Reference fields use the existing nonallocating store barrier.

Internal ABI v13 extends record metadata with field kinds after the existing class-info prefix. Private nominal marker `-9` identifies record metadata. Ordinary classes, enums, collection descriptors and dispatch retain their existing prefix. Rebuild native source with its matching bundled runtime.

The shared runtime value-equality and hashing engine applies identical rules to direct comparisons, `सर्ववस्तु` and collections. It performs no managed allocations or GC triggers. Temporary native work tables traverse iteratively and are freed when a call ends. Memoization prevents exponentially expanding shared immutable graphs. Nested record chains do not recurse on the C call stack. Immutable construction cannot create direct record cycles; cycles through mutable collections/objects retain identity semantics and can be collected normally.

<a id="जाँच-validation"></a>

## Validation

Cross-target fixtures compare JVM/CLR/native output, casts, nulls, NaN/zero, field order, nested records, structural map growth, snapshots, mutable referenced values and finally returns. The standalone stress example replaces cyclic values and runs GC at every allocation even during failures; shutdown expects `live=0`.

C runtime tests cover 5,000-level chains, heavily shared 80-level graphs, null/boxed fields, nominal distinctions, scalar precision and typed/universal map-key hashing. Native program tests also cover deep/shared graphs, package aliases and failure locations. Linux CI runs LLVM 18 verification, debug/optimized ASan/UBSan, example builds and clean-container execution without JVM/.NET.
