<a id="विकल्पसमूह-का-सत्यापन-tagged-union-validation"></a>

# Tagged-union validation

[हिन्दी संस्करण](tagged-unions-validation.md)

This is a local validation record from १९ November २०२६, not a claim that GitHub Actions passed. The approved contract has independent editions; read the [contract](tagged-unions-pattern-matching-design.en.md) and use its language switch for Hindi. Runnable examples are in the [tutorial](../tutorial/tagged-unions/README.en.md).

<a id="कार्यान्वयन-implementation"></a>

## Implementation

A shared pass turns closed families and immutable case payloads into ordinary checked classes. Specialization performs typed pattern planning and bounded constructor-matrix coverage checking. Private block values for expression matches work with async-frame lowering; synchronous blocks ultimately become ordinary immediately invoked closures. Statement matching selects one arm first, then runs exhaustive selection. Selectors run once and guards follow source order. Existing return/throw/loop-control, cleanup and precise-root contracts are reused.

Native cases have distinct static GC layouts. The new private structural-value membership marker is `-10`; internal runtime ABI is **18**. Descriptors/hashes/provenance, runtime link guards and read-only debugging recognize that ABI. Direct C/JNI union exports produce `BH3320`; use existing supported wrapper boundaries. The LLVM toolchain version did not change.

<a id="परीक्षण-सामग्री-test-artifacts"></a>

## Test artifacts

- [TaggedUnionTest.java](../src/test/java/dev/bhash/TaggedUnionTest.java): construction, generic/nominal types, nested records, finite boolean products, guards, nullable coverage, unreachable arms, typed Result/Unit, expected-type inference, contextual identifiers, async, cancellation, escaping captures, cleanup, deep/shared graphs and all three tutorials. JVM and .NET execution check output.
- [NativeBackendTest.java](../src/test/java/dev/bhash/NativeBackendTest.java): `taggedUnionsAndAwaitedMatchingSurviveForcedGc` and `nativeTaggedUnionTutorialsSurviveForcedGc` check `BHASH_GC_STRESS=1`, actual collections and zero live heap at shutdown. Original `nativeRecordFixturesMatchJvmClrAndForcedGc` also checks JVM/.NET/native regressions in the shared equality/hash engine.
- [NativeEmbeddingTest.java](../src/test/java/dev/bhash/NativeEmbeddingTest.java): rejection of direct union exports. [NativeReleaseTest.java](../src/test/java/dev/bhash/NativeReleaseTest.java): ABI/provenance/link-guard consistency.
- [EditorIntelligenceTest.java](../src/test/java/dev/bhash/lsp/EditorIntelligenceTest.java) and [RefactoringsTest.java](../src/test/java/dev/bhash/lsp/RefactoringsTest.java): factories, generic payload bindings, references/rename and missing-case placeholders.
- [Browser smoke test](../scripts/browser_smoke_test.cjs): runs `results` and `async-result` in an isolated browser worker on the same runtime revision.
- [Real Jupyter smoke test](../editors/jupyter/test_kernel.py): successful execution coverage of ५७ keywords/contextual keywords, use of declarations/functions in later cells, Result and incomplete-match diagnostics.

<a id="स्थानीय-परिणाम-और-सीमाएँ-local-results-and-limits"></a>

## Local results and limits

JVM, .NET 10 and LLVM 18 native execution, forced GC and existing record regressions passed on Windows x64. Focused editor, frontend/Unicode, generic/null-safety and native release checks also passed. Generated Hindi Result/Unit reference appears in a catalog of १२७ types, ७३५ declared public members and २५४ usage excerpts. Book links and example fixtures were checked.

The actual framed kernel-worker protocol checked the language corpus, all ५७ keywords and union/Result cross-cell declaration/function cases. In this session, the full Jupyter client stalled on Windows loopback socket initialization (`asyncio`/`socketpair`), before Bhash execution. Real-client Linux/Windows/macOS CI was therefore still required. The existing kernel preserves only scalar bindings between cells; object bindings are cell-local. This milestone does not change that storage limit.

Browser CLR generation/type checking passed, but NuGet networking and WebAssembly MSBuild task-host launch were unavailable in this session. Packaged standalone and prebuilt-host browser runtime checks therefore needed completion in CI; local browser execution was not reported as successful.

This session's Git could not resolve `github.com`. Linux native and other remote CI results were not yet part of this local record. Existing Linux/Windows native workflows and the full Jupyter matrix would run on changes. Apple Silicon native tests remained in the existing weekly/manual workflow; no per-PR macOS native trigger was added.

<a id="github-actions-परिणाम-remote-validation"></a>

## GitHub Actions results

All ५० applicable checks passed at final revision `3fc143c` of [PR #141](https://github.com/bhashitva/bhash/pull/141). This includes JVM/.NET, Linux/Windows native forced GC/distribution, standalone/prebuilt browser hosts and full real-client Jupyter tests on Linux/Windows/macOS. Three release-only jobs skipped as expected. These remote checks addressed the local host limits above.

<a id="फिर-चलाना-reproduction"></a>

## Reproduction

<a id="समीक्षा-के-सीमांत-मामले-review-regressions"></a>

### Review regressions

Additional regressions treat subtype-only arms on strict base-class selectors as incomplete, omit wildcard recursive-payload columns while checking remaining finite columns, and infer expected match types from assignment/applicable overloads. Tests also cover byte/int32 literal boundaries, private case layouts of the २५६th generic family, and generic patterns with unrelated same-name packages. `reviewedEdgeCasesExecuteOnJvm`, the CLR fixture and `reviewedMatchEdgeCasesSurviveForcedGc` share these executable edge cases.

Editor tests check exact nested-match diagnostic positions, untouched-case placeholders with partial coverage, generic-pattern type-argument navigation, separate identities for equal owner/case names, inferred-binding hover and rename scope. Quick Fix is tied to the document version. Old topic anchors are preserved in the generated reference. Cases named like their family or type parameter are valid; regression tests accept them.

```sh
mvn -Dtest=TaggedUnionTest,NativeReleaseTest,NativeEmbeddingTest,RefactoringsTest,EditorIntelligenceTest test
mvn '-Dtest=NativeBackendTest#taggedUnionsAndAwaitedMatchingSurviveForcedGc+nativeTaggedUnionTutorialsSurviveForcedGc+nativeRecordFixturesMatchJvmClrAndForcedGc+reviewedMatchEdgeCasesSurviveForcedGc' test
python scripts/build_library_reference.py --check
python scripts/check_book.py
mvn -DskipTests package
python editors/jupyter/test_kernel.py target/bhash-compiler-0.1.0-SNAPSHOT.jar --notebook editors/jupyter/पहली-नोटबुक.ipynb
node scripts/browser_smoke_test.cjs
```

Prepare Jupyter's Python dependencies, .NET wasm-tools and Playwright for browser checks, and the appropriate LLVM 18 toolchain for native checks. In CI, use `BHASH_REQUIRE_NATIVE=true` to prevent native tests from silently skipping.
