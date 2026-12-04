<a id="ट्यूटोरियल-लिखने-की-परंपराएँ-tutorial-authoring-guide"></a>

# Tutorial authoring guide

[हिन्दी संस्करण](CONTRIBUTING.md)

Tutorials are references consulted while doing a task. Give each new topic its own subfolder under `tutorial/`; do not repeat the sequence, duration, exercises, or teacher plans from `lessons/`. Link the topic README from this folder's index.

- Maintain separate, complete Hindi and English narratives. At the beginning of each chapter and function description in Hindi, give its familiar English name in parentheses, such as **लंबाई (Length)**. This helps readers familiar with the English concept identify their topic. Use संहिता for library in Hindi.
- Explain what the function does, when it is useful, its parameter/return types, and its overloads. Use names from the actual library catalog.
- Provide a complete runnable `.bhash` example alongside small code snippets. Explain where to put each snippet and which imports it needs; do not omit setup.
- Keep expected output in a separate `.expected.txt` file. Explain changing time/random results using a seed or property checks rather than presenting a fixed answer.
- Where applicable, explain error cases, encoding, Unicode, numeric limits, and target differences. Do not guess rounding behavior or half-open bounds.
- Run file-writing examples in a separate practice directory and explain overwrite behavior first. Show capability checks for features unavailable in the browser.
- Do not add a compiler feature solely for a tutorial. Document supported behavior.
- Keep examples and documentation snippets aligned; verify output on JVM/CLR and record browser testing or its explicit limits.

For the standard library, `coverage.json` lists current signatures. `verify.mjs` compares it with the library catalog, checks that snippets match complete example files, and runs examples and compares output when a suitable compiler is available. When the library grows, update the narratives, examples, and inventory together. Register reviewed editions in the [translation-pair registry](../docs/i18n/pairs.json), add reciprocal switches, preserve section anchors, and route ordinary links to the matching language.
