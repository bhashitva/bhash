# Implementation roadmap

[हिन्दी संस्करण](roadmap-hi.md)

## Package publishing, distribution and reuse

Implemented in source: index-backed discovery, exact-version add/update,
immutable local-index publication, deterministic source ZIPs and host-scoped
private HTTPS credentials. [Guide](package-distribution.en.md) ·
[Tutorial](../tutorial/package-distribution/README.en.md). Builds remain offline
and source-based; a central registry service, signatures, version ranges and
separately compiled libraries remain future work. Public package releases follow
separately after validation/merge.

## Typed external-library interoperability and compression

The [approved design](typed-c-interop-design.en.md) is implemented in compiler/VS Code 0.28.0 and Jupyter 0.1.14. Verified provider distribution covers Linux x64, Windows x64 and Apple Silicon. See the [compression tutorial](../tutorial/compression/README.en.md), [binding guide](typed-c-library-bindings.en.md) and [validation record](typed-c-interop-validation.md). Typed C bindings preserve GC-safe ownership and resource cleanup with bounded zlib/gzip compression. Providers ship in public packages; analysis and compilation never automatically download code. Browser/Android C bindings remain unsupported.



## Tagged unions, pattern matching and typed results

The [approved design](tagged-unions-pattern-matching-design.en.md) is implemented and released
in compiler/VS Code 0.27.0 and Jupyter 0.1.13.
See the [tutorial](../tutorial/tagged-unions/README.en.md) and
[validation record](tagged-unions-validation.en.md) for the shared lowering, GC and host checks.
The public packages and Playground include this milestone. Matching must handle every possibility; native runtime ABI is 18.



## Asynchronous task core

The [approved design](async-await-design.md) records the implemented task-core decisions. The
[implementation contract](task-core-implementation.md) describes checked async
lowering, timers, cancellation, structured resource cleanup and browser driving.
See the [tutorial](../tutorial/async/README.en.md) for examples. Asynchronous
HTTP/database transports are documented as a separate subsequent milestone in [async I/O](async-io.md).

## Completed: syntax, JVM, CLR and browser WebAssembly backends

- ANTLR grammar, Java parser, CLI and syntax diagnostics.
- Function signature collection, normalized symbol resolution and lexical scopes.
- Multi-file executable projects, packages, file-local imports/aliases, public exports,
  qualified references and cross-file checking on all three implemented targets.
- Interfaces, explicit generic types/global functions, overload resolution and static members.
- Fixed and jagged arrays, indexing, generic growable lists, insertion-ordered maps,
  portable key equality and collection iteration with structural-mutation checks.
- Checked numeric conversions, 8-bit unsigned bytes, 32-bit integers, packed byte buffers,
  UTF-8/binary I/O, typed enums, immutable generic records and reified runtime type tests/casts.
- Bundled मानक package: text, math, seeded PRNG, JSON, UTC timestamps and capability-gated UTF-8/binary file I/O, with editor discovery.
- Typed exceptions, custom exception subclasses, ordered catch handlers, throw/rethrow
  and finally cleanup across all three managed targets.
- Selection statements with typed literal cases, grouped labels, default, scopes and nested loop control.
- Integer bitwise AND/OR/XOR/complement and three portable 64-bit shifts, including
  generic syntax compatibility and a chess bitboard example.
- Classes, constructors, typed fields, member methods, single inheritance, access
  control, explicit overrides, virtual dispatch, object references and null checks.
- Type checking, entry-point and argument validation, immutable bindings,
  return/control-flow checks, literal decoding and range validation.
- Shared managed semantic checker, Java lowering and executable JVM JAR generation.
- C# lowering, .NET 10 CLR DLL/deployment metadata generation and console runtime.
- Browser WebAssembly runtime bundles, pre-supplied input, output/error display,
  worker isolation, Stop/restart and Chromium execution checks.
- `पढ़ो()` integer console input, UTF-8 output, interactive factorial example.
- Frontend tests plus independent-process JVM/CLR execution and error-case tests.

## Next: frontend structure and developer experience

- Extract a source-located typed AST from combined semantic checking/Java lowering.
- Completed initial diagnostic codes, Hindi guidance and bounded recovery across independent bodies/statements.
- Completed declaration-based member completion, signature help, automatic imports and import Quick Fixes.
- Extend recovery through declaration/type-graph failures; runtime source mapping remains pending.
- Expand standard input support beyond integers; extend numeric parsing and formatting.
- Maintain Apache 2.0 licensing, contribution guidance and third-party notices.

## Project and library follow-ups

- Completed versioned Bhash source packages with local paths, exact Git revisions,
  deterministic integrity lockfiles, explicit restore/verify commands and editor integration.
  See [source packages](source-packages.md) and the [tutorial](../tutorial/packages/README.en.md).
- Index discovery/publication and authenticated private HTTPS Git are implemented; central registry accounts/signatures and version-range resolution remain follow-ups.
- Incremental compilation, stable exported signatures and separately compiled libraries.
- Explicit target-specific Java JAR and .NET assembly/NuGet interoperability.

## Shared IR and portability

- Introduce typed basic-block IR and a verifier; refactor JVM emission to consume it.
- Extend the current arithmetic, text and I/O golden tests into a backend corpus.
- Specify target triples, runtime linkage and backend diagnostics.

## Native and standalone WASI

An experimental direct-LLVM implementation and approved automatic-memory-management
design are under development. See [native compilation](native-compilation-design.md)
for the Linux x86-64 scope and required validation gates. Native now supports the current
scalar, text, object, collection, exception, standard-library, enum and record milestones,
including [user-defined generics](native-generics.en.md). Native exception traces and initial [DWARF/source debugging](native-diagnostics.en.md) are
implemented. Windows x64 and Linux/WSL [VS Code native debugging](native-vscode-debug.en.md) adds GDB
breakpoints, stepping, Hindi stacks and read-only scalar/text/object/collection inspection.
Bounded Bhash Watch expressions are implemented in [native VS Code debugging](native-vscode-debug.en.md). macOS editor debugging, additional platforms and further deployment/toolchain improvements remain follow-ups.

- Prototype LLVM IR emission from Java and pin an external LLVM toolchain.
- x86-64 Linux assembly/object/executable pipeline, then AArch64 cross-build.
- WASM/WASI runtime, memory and I/O support; execute using a chosen WASI engine.
- Match JVM behavior on overflow, division, Unicode, errors and evaluation order.

## CLR follow-ups

- Additional target-framework and deployment options, including self-contained publishing.
- Debug/source mapping and runtime Bhash stack traces.
- Exact cross-target binary64 decimal rendering; current JVM and .NET runtimes can
  choose different shortest last-digit spellings for some double values.

## Later language growth

Generic member methods, constraints, local/call inference, constructor-assigned immutable fields,
and project-scoped rename/references are implemented; see [the tutorial](../tutorial/safer-everyday/README.en.md).
[Null safety](null-safety-design.en.md) is implemented and released in compiler/VS Code
0.26.0 and Jupyter 0.1.12; strict mode remains opt-in.
Abstract/final members, record bodies and richer patterns, collection slices/copy constructors/custom iterators, arbitrary-precision arithmetic, broader standard
library coverage, debugger support, editor tooling, dependency package management and FFI. Changes require a spec update,
examples and tests. Generated code, JVM JARs, CLR deployment folders and browser bundles remain build products.

## Native deployment milestone

Linux x86-64 release tooling now includes LLVM setup checks, source-root mapping, embedded ABI/runtime provenance, static ELF/glibc inspection and deterministic distribution archives. See [native releases](native-releases.en.md). Remaining deployment work includes signed/public releases, fully pinned builder images, additional architectures and platforms.
