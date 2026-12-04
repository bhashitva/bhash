<a id="१२-फ़ाइलें-संकुल-और-आयात"></a>

# 12. Files, packages, and imports

[हिन्दी संस्करण](README.md)

Duration: ४५ minutes. Prerequisites: lesson 5; creating files and folders.

<a id="उद्देश्य-और-अंग्रेज़ी-से-सेतु"></a>

## Objective and English concept bridge

`संकुल` → package/namespace, `आयात` → import/using, `सार्वजनिक` → public. Learn to define a function in one file and call it from another. A package's name comes from its declaration; a folder name does not automatically create a package.

<a id="कक्षा-की-योजना"></a>

## Lesson plan

- ०–५ minutes: discuss how two teachers could write separate files in the same project.
- ५–१५ minutes: read `example/bhash.project` and both source files.
- १५–२५ minutes: run the example project; the result is `२५`. Find the import and public declaration.
- २५–४० minutes: complete the challenge in pairs; one student explains the math file and the other the main file.
- ४०–४५ minutes: rename the function and read the compiler error, then fix the name in both files.

<a id="चुनौती"></a>

## Challenge

Complete `वर्गफल` in `challenge/src/गणित/गणना.bhash`. The main function reads input and prints its square. Keep exercise inputs between -१०० and १००. `३` → `९`, `०` → `०`, `-४` → `१६`.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run lessons/12-packages/challenge
```

Run from the repository root. `example`, `challenge`, and `solution` are three separate projects; do not treat the whole `12-packages` folder as one project.

Look at the [reference solution](solution/src/गणित/गणना.bhash) after attempting the challenge.

<a id="मूल्यांकन-और-विस्तार"></a>

## Assessment and extension

The student should pass all three test cases and explain which declaration the import reaches. Extension: add a public `घनफल` function and import it into the main file. Then see the [existing multi-file example](../../examples/multi-file) to import a public class from another file. These are source imports; a manager for downloading externally published binary packages is not yet available.

[Return to the course](../README.en.md)
