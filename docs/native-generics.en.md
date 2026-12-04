<a id="मूल-मशीन-उपयोगकर्ता-जेनेरिक-native-user-defined-generics"></a>

<a id="मूल-मशीन-उपयोगकर्ता-परिभाषित-सामान्य-प्रकार-native-user-defined-generics"></a>

# Native user-defined generics

[हिन्दी संस्करण](native-generics.md)

The Linux x86-64 / LLVM 18 target now compiles generic global functions, classes, interfaces and `अभिलेख` with explicit type arguments. Generated executables require neither JVM nor .NET; compiler and build-toolchain requirements remain unchanged.

<a id="ठोस-रूपांतरण-specialization"></a>

## Specialization

```bhash
अभिलेख पात्र<त>(व: त);
फलन पहचान<त>(व: त) -> त { लौटाओ व; }
फलन मुख्य() -> शून्य {
    स्थिर क: पात्र<पूर्णांक> = नया पात्र<पूर्णांक>(७);
    स्थिर प: पात्र<पाठ> = पहचान<पात्र<पाठ>>(नया पात्र<पाठ>("भारत😀"));
    लिखो(क.व,प.व);
}
```

Output: `७ भारत😀`. The shared generic expander creates a concrete definition for each used closed type/function, then the shared checker and native lowering run. The same closed specialization is reused; nested arguments and recursive closed types follow the same rules. This is not runtime type erasure or hidden boxing. Ordinary boxing rules apply when existing `सर्ववस्तु` conversions are required.

<a id="प्रकार-और-अनुबंध-types-and-contracts"></a>

## Types and contracts

- The original native milestone required explicit arguments at every use. Current generic classes still require explicit type arguments; argument-based inference for generic functions/methods follows the safer everyday programming rules linked below. Raw generics and variance are not supported.
- Primitive types, text, enums, objects/interfaces, records, arrays, buffers and built-in collections can be arguments; `शून्य` and `रिक्त` cannot be type arguments.
- Generic types are invariant: `पात्र<पाठ>` and `पात्र<सर्ववस्तु>` are different nominal types. Casts, type tests, safe casts and collection element-type checks retain that distinction.
- Generic base classes, interface inheritance/implementation, overloads and virtual overrides follow existing managed rules. Generic member methods now use shared specialization and constraint rules.
- Record equality/hash is structural over the fields of the same closed record type. Records with different closed arguments are unequal even if their field values appear equal. The [existing shallow-immutability contract](native-records.en.md) applies.
- Packages, qualified names and file-local import aliases resolve before specialization. Diagnostics and runtime failure locations retain original source files/lines.

<a id="स्मृति-और-स्थिर-क्षेत्र-memory-and-static-fields"></a>

<a id="स्मृति-और-साझा-क्षेत्र-memory-and-static-fields"></a>

## Memory and static fields

Each specialization's field layouts, GC descriptors, nominal metadata and dispatch tables derive from its concrete types. Scalar fields in `पात्र<पूर्णांक>` are not traced; reference fields in `पात्र<पाठ>` are protected by precise writable roots/store barriers. Type-parameter storage requires neither conservative scanning nor a new collector.

Each closed generic class has separate static fields and class-initialization state. Static reference fields enter the existing persistent root table; scalar fields do not. Specialized values retain the existing root-unwinding contract through exceptions and allocating `अंततः`. Internal runtime ABI v13 is sufficient; this milestone adds no ABI.

<a id="सीमाएँ-और-जाँच-limits-and-validation"></a>

## Limits and validation

Unused template bodies parse, but, as on managed targets, are not semantically checked until instantiated. Each instantiated body is checked for its actual types. The shared limit for expanding recursive definitions is **256 distinct specializations**, combined across functions and types rather than separate for each type.

Specialization can increase generated-code size. Runtime generic reflection, dynamic instantiation and separate generic library compilation are not yet available. Constraints, generic member methods and call inference now use the shared [safer everyday programming rules](../tutorial/safer-everyday/README.en.md). Existing source packages expand at build time.

The [complete example](../examples/native/generics.bhash) runs generic records, functions and separate closed static storage through failures and allocating finally blocks. Shared JVM/CLR/native fixtures test scalar/reference layouts, recursive types, dispatch, casts, structural keys and forced collection. Native CI checks debug/optimized execution, LLVM verification, sanitizers and example output in a deployment container without JVM/.NET.
