<a id="मूल-मशीन-बिट-क्रियाएँ-और-चयन-native-bitwise-operations-and-selection"></a>

# Native bitwise operations and selection

[हिन्दी संस्करण](native-control-flow.md)

Linux x86-64 / LLVM 18 supports bitwise operators, shifts and `चयन` statements. Generated executables need neither JVM nor .NET. See the [complete GC example](../examples/native/bitwise-selection.bhash), [bitboard example](../examples/bitboards.bhash) and [interactive selection](../examples/switch-console.bhash).

<a id="बिट-क्रियाएँ-bitwise-operations"></a>

## Bitwise operations

`&` (AND), `|` (OR), `^` (XOR) and `~` (NOT) operate on all bits of signed 64-bit `पूर्णांक`. `बाइट` operands are first promoted to `पूर्णांक`. Results are also `पूर्णांक`, so `~परिवर्तित<बाइट>(२५५)` returns `-२५६`. For boolean, decimal, text and object operands, the existing shared type checker gives the same errors.

```bhash
फलन मुख्य() -> शून्य {
    स्थिर पट्ट: पूर्णांक = (१ << ०) | (१ << ६३);
    लिखो((पट्ट & १)!=०,पट्ट >>> ६३,~०);
}
```

```text
सत्य १ -१
```

Binary bitwise operators evaluate both operands once, left to right. The existing short-circuit behavior of `&&`/`||` is separate. Precedence and associativity match the existing JVM/CLR Bhash parser/checker; parentheses can make intent explicit.

<a id="सरकाव-shifts"></a>

## Shifts

| Operator | Behavior |
| --- | --- |
| `<<` (Left Shift) | Shift left; discard high bits and fill low bits with zero |
| `>>` (Arithmetic Right Shift) | Shift right; replicate the sign bit |
| `>>>` (Logical Right Shift) | Shift right; fill high bits with zero |

Distance is always `गिनती & 63`, so `१ << ६४` = `१`, `१ << ६५` = `२`, and `१ << -१` = `-९२२३३७२०३६८५४७७५८०८`. `-१ >> १` = `-१`, whereas `-१ >>> १` = `९२२३३७२०३६८५४७७५८०७`. An explicit mask precedes the LLVM shift, defining even negative or very large counts. Left shifts receive no signed-overflow assumptions, preserving JVM/CLR behavior for all 64 bits.

<a id="चयन-selection--switch"></a>

## Selection / switch

`चयन` evaluates the selector only once. Supported selectors are `पूर्णांक`, `बाइट`, `पाठ` and `तार्किक`. `विकल्प` labels are constants; consecutive labels can share one body. Selection ends automatically when the chosen body finishes. `शेष` runs only when no case matches and may occur anywhere in the source. A selection with no match and no `शेष` continues normally. Even an empty selection evaluates its selector. Each section has its own local scope.

```bhash
फलन वर्णन(क: पूर्णांक) -> पाठ {
    चयन (क) {
        शेष: लौटाओ "अन्य";
        विकल्प १:
        विकल्प २: लौटाओ "एक या दो";
    }
}
फलन मुख्य() -> शून्य { लिखो(वर्णन(२)); }
```

Text matching uses exact ordinal value equality: heap and literal text match when their values are equal. Empty text, embedded NUL and emoji are safe; no normalization occurs. Duplicate labels, incompatible label types, duplicate defaults, scope leaks and invalid control flow retain existing JVM/CLR diagnostics. Enum declarations and user-defined generics were not part of this native milestone.

<a id="विराम-जारी-और-सफाई-break-continue-and-cleanup"></a>

## Break, continue and cleanup

`विराम` exits the nearest enclosing loop or selection. `जारी` advances the nearest loop; intervening selections are not its target. These rules also apply to nested `जबतक` and `प्रत्येक`. Existing completion rules for `लौटाओ`, `फेंको`, `पकड़ो` and `अंततः` apply; allocating cleanup protects a pending text return, and a new cleanup throw can replace the old completion. Returning from `अंततः` produces the existing shared-checker error.

The compiler maintains a separate selector binding and, for text, a writable GC root. Case locals and selector roots are cleared on normal exit and break/continue. Jumps leaving protected callbacks use existing completion dispatch so intervening `अंततः` blocks run and abandoned roots are removed. Selection accepts only break completion.

<a id="जाँच-validation"></a>

## Validation

Shared fixtures compare JVM/CLR/native output with golden results. Shift tests cover zero, signed limits, high-bit patterns and 96 value/count combinations. Other cases check precedence, eager left-to-right evaluation, grouped labels, default position, single selector evaluation, scopes, nested selection/loops and foreach targets.

The 1,000-iteration GC example combines text selection, returns, throws, catches, breaks and allocating finally blocks. Linux tests run LLVM verification and ASan/UBSan. The example runs without JVM/.NET in a clean deployment container.
