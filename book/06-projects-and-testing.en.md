<a id="६-परियोजना-परीक्षण-और-डिबगिंग-projects-and-testing"></a>

# 6. Projects, testing, and debugging

[हिन्दी संस्करण](06-projects-and-testing.md)

[← Previous chapter](05-libraries-and-resources.en.md) · [Contents](README.en.md) · [Next chapter →](07-io-and-async.en.md)

A small exercise is easy to read in one file. As the data, rules, and user interaction grow, keep them in separate source files. `संकुल` groups names. `आयात` brings in a public name from another package. `bhash.project` specifies the sources and dependencies included in one build.

```sh
java -jar bhash-compiler-0.32.0.jar run examples/multi-file --target jvm
java -jar bhash-compiler-0.32.0.jar deps verify examples/packages/app
java -jar bhash-compiler-0.32.0.jar run examples/packages/app --target jvm
```

Find the separate source files in the first project. In the second, the app and its two source libraries are separate packages. Verified versions, paths, and content values are recorded in `bhash.lock`. After changing a local library, review the changes first, then deliberately run `deps lock`. For an unfamiliar dependency, see the local and exact Git revision examples in the [packages tutorial](../tutorial/packages/README.en.md).

## Find, reuse and publish packages

The [package distribution guide](../docs/package-distribution.en.md) covers `package search`, `info`, `add`, `update`, `pack` and `publish`. Search reads an index; add/update deliberately change the manifest and lockfile. `deps restore` fetches locked dependencies and `deps verify --offline` checks cached inputs. Compiling does not silently install or update dependencies. Packing/publishing prepares local assets and index entries; remote upload is a separate step. Try the [package reuse example](../examples/package-reuse/bhash.project).

In VS Code, [Python project commands](../docs/python-vscode.en.md) expose setup, doctor and wrapper generation. The [AI assistant](../docs/ai-vscode.en.md) proposes a compiler-checked diff; review it before applying, and use Undo to restore the previous buffer. Model availability depends on the editor's configured provider.

<a id="जाँच-लिखें-assertions-and-test-runner"></a>

## Write checks

If a task's priority ranges from 1 to 5, `१`, `५`, and `६` are separate tests. Running only the easiest case can miss boundary errors. `परीक्षण.बराबर` compares actual and expected results. `परीक्षण.सत्यहै` checks a required condition. Give `*.test.bhash` or `*.test/bhash.project` its own `मुख्य`.

```sh
java -jar bhash-compiler-0.32.0.jar test examples/foundations --target jvm
```

You can repeat this with `--target clr` or `--target native`. [Testing and application foundations](../docs/application-foundations.md) explains timeouts, separate processes, and failure output. It also shows reading arguments and environment values using `विन्यास` and writing structured logs using `लेखा`. Avoid logging passwords or private data.

<a id="रुककर-मान-देखें-debugger"></a>

## Pause and inspect values

Set a breakpoint before the line producing an incorrect result. Open the [native debugging example](../examples/native/debugging.bhash) in VS Code. On a supported host, choose **Bhash: Debug Native**. As you step, observe function entry, changed values, and the return line. Read the expression being evaluated in Watch and compare it with your prediction. The [VS Code setup](../editors/vscode/README.md) and [debugging instructions](../docs/native-vscode-debug.en.md) describe host, debugger, and Watch limitations.

**Try it yourself.** Deliberately change the expected number in an existing test. Read the failure and restore the correct expectation. Then add a boundary case to that test. When returning to old examples with a new compiler, use the [batch build instructions](../docs/building-examples.md).
