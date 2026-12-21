<a id="शिक्षक-मार्गदर्शिका--teacher-guide"></a>

# Teacher guide

[हिन्दी संस्करण](teacher-guide.md)

<a id="पाठ-पढ़ाने-का-क्रम"></a>

## Teaching sequence

Explain the problem aloud or with a drawing first. Ask students to predict the result, run the program, and understand any difference. Finally introduce the English name for the same idea. Devanagari should support learning decisions, state, types, and reuse, rather than merely memorizing English keywords.

Use working example → small change → challenge → explanation in every lesson. Lessons १–६ form the basic unit, ७–९ the collections/selection unit, and १०–१२ the organization/errors unit. Split a lesson across two classes when needed.

<a id="उपकरण-और-पहुँच"></a>

## Tools and accessibility

- If two students share a machine, swap writer and reviewer roles.
- On mobile, use the browser classroom and run one small file at a time.
- With unreliable internet, teachers should prepare a local JDK and compiler JAR in advance.
- Let students choose their Devanagari input method; test it by writing a comment and message first.
- Allow copy and paste at the start, then ask students to change a name or condition themselves.
- Use words and error messages alongside colors; do not explain meaning through syntax coloring alone.

## Classroom release baseline

Before class, install or upgrade the VS Code extension to **0.33.1 or later** on teacher and student machines. Get the update from the [Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash) or use the [current VSIX and SHA-256 checksum](../DOWNLOADS.md#vs-code-extension) for offline installation. See the [extension installation guide](../editors/vscode/README.md) for VSIX steps.

The standalone compiler and Jupyter kernel used in the December 2026 course are **0.32.0** and **0.1.20**, respectively. Their packages and SHA-256 checksums are in [Downloads](../DOWNLOADS.md). Local JVM lessons need a full JDK 17+. Maven is needed only when building from source. The introductory lessons need no Python installation.

For notebooks, install the wheel in the Jupyter server's Python environment, register the kernel, restart the server, and select **Bhash (भाष)**. Follow the [Jupyter installation guide](../editors/jupyter/README.md#install); retain any custom compiler, Java, or database-driver registration options when upgrading.

For optional Python activities, use the released [Python environment guide](../docs/python-interop.en.md#project-python-environments) and [VS Code guide](../docs/python-vscode.en.md). Desktop Python work needs CPython 3.10+ and the activity's packages; browser Python uses Pyodide and needs network access for initial downloads. pandas/Excel and Matplotlib activities run locally on JVM/CLR, not in the browser. Python interoperability is unavailable on native and Android targets. Programming books **1.4.0** remain useful for the introductory course; use the updated guides for 0.32.0 Python features.

The [eight-program classroom ZIP](../classroom-downloads/Bhash_Classroom_Examples.zip) includes updated installation guidance and expected results. Before class, run each chosen example on the actual classroom machine. Keep the compiler, examples and expected results together so the session can run offline. In the browser, check the network and supply all input before execution.

<a id="इनपुट-त्रुटि-और-परीक्षण"></a>

## Input, errors, and testing

In the console, enter a number when prompted. In the browser, supply each number on a separate line before running. All numeric input in these lessons is integer input. Distinguish typing, type, and logic errors: successful compilation does not guarantee a correct answer. The unfinished exercises deliberately compile.

`catalog.json` records expected example/solution results for teachers and automated checks. Students should make their own test tables. Discuss equal values, zero, negative values, and boundaries as well as the supplied cases.

<a id="दस-अंकों-का-मूल्यांकन"></a>

## Ten-point assessment

| Aspect | Points | Evidence |
| --- | --- | --- |
| Predicting the result | २ | A prediction written before running |
| Correct behavior | ३ | Results for ordinary and boundary cases |
| Understanding | ३ | An oral explanation of a decision, changing values, or return |
| Concept transfer | २ | Identifying the equivalent English concept and suggesting a new test |

Because solutions are public, this material alone is not a secure examination question bank. Supply new inputs and ask students to explain the solution.

<a id="सहायता-और-अतिरिक्त-अभ्यास"></a>

## Support and additional practice

For more support, ask students to order function lines, fill in a loop trace table, or complete only a missing condition. Advanced students can add a test, another function, or a two-file version. If they encounter a compiler limitation, do not treat it as a gap in their understanding; [file an issue](https://github.com/bhashitva/bhash/issues).

<a id="javac-की-ओर-अगला-कदम"></a>

## Next steps toward Java/C#

Place lesson ३'s decision and lesson ५'s function alongside the equivalent English forms in the [concept map](concept-map.md). Ask students to mark the changed words and explain which logic remains the same. Then compare lesson १२'s two-file organization with a Java package or C# namespace.

Explain the differences explicitly: Bhash's `पूर्णांक` is 64-bit, `स्थिर` does not mean static, `चयन` has no automatic fall-through, and not every Java/C# library is directly available from Bhash. For further topics, see the main repository's examples of interfaces/generics, bitwise operations, and richer types.

<a id="सामग्री-इसी-रिपॉज़िटरी-में-क्यों-है"></a>

## Why the material lives in this repository

Keywords, documentation, and lessons can change together; CI compiles the source, and teachers can pin the course to a Git commit. Contribution practices and the Apache-2.0 license are shared too. A separate repository could help if translations, a teacher community, or publishing cycles eventually need independent management. For now, keeping material with the corresponding language version has greater value.
