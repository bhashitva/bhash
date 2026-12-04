<a id="भाष-में-प्रोग्रामिंग-सीखें--teach-programming-with-bhash"></a>

# Teach programming with Bhash

[हिन्दी संस्करण](README.md)

This introductory course has १२ lessons, each lasting about ४५ minutes; adjust the timing to students' experience. You can start with the first six lessons and teach the rest in a second unit. No prior programming knowledge is required; reading Devanagari and basic arithmetic are useful.

**Student programs are entirely in Bhash:** Devanagari keywords, names, comments, and messages. English code appears only in the [teacher's concept map](concept-map.md) for comparison. Lessons and solutions use the repository's Apache-2.0 license.

| Lesson | Topic | English concept |
| --- | --- | --- |
| 1 | [Your first program](01-output/README.en.md) | फलन → function; लिखो → print |
| 2 | [Values and calculations](02-values/README.en.md) | मान → mutable variable; स्थिर → constant binding |
| 3 | [Input and decisions](03-decisions/README.en.md) | यदि / अन्यथा → if / else |
| 4 | [Repetition and accumulation](04-loops/README.en.md) | जबतक → while |
| 5 | [Functions and return values](05-functions/README.en.md) | फलन / लौटाओ → function / return |
| 6 | [Factorial and recursion](06-recursion/README.en.md) | recursive call → calling itself |
| 7 | [Arrays and indexing](07-arrays/README.en.md) | सरणी / प्रत्येक → array / foreach |
| 8 | [Lists and maps](08-collections/README.en.md) | सूची / मानचित्र → List / Map |
| 9 | [Choosing among several alternatives](09-selection/README.en.md) | चयन / विकल्प / शेष → switch / case / default |
| 10 | [Objects and state](10-objects/README.en.md) | वर्ग / निर्माता / यह → class / constructor / this |
| 11 | [Recovering from errors](11-exceptions/README.en.md) | प्रयास / पकड़ो / अंततः → try / catch / finally |
| 12 | [Files, packages, and imports](12-packages/README.en.md) | संकुल / आयात → package / import |

<a id="शुरू-कैसे-करें"></a>

## Getting started

Without installing anything, paste the entire contents of one `.bhash` file from the first ११ lessons into the [browser classroom](https://play.bhashitva.org/). For a complete program, choose program mode rather than statements-only mode. Supply input first, then press **चलाएँ**. Provide one integer on a separate line for every `पढ़ो()`. The browser does not prompt for further input during execution. Run lesson १२'s multi-file project locally in VS Code or the CLI.

For local use, install the [VS Code extension](../editors/vscode/README.md) and JDK 17+. Open a `.bhash` file in the extension, run **Bhash: Run Project or File**, and choose JVM. Building the compiler from source also requires Maven:

```sh
mvn package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run lessons/03-decisions/example.bhash
```

Run this command and those below from the repository root. Supply `४` for this example. The compiler accepts ASCII and Devanagari integer input; numeric output uses Devanagari. Avoid invisible zero-width characters and save as UTF-8.

<a id="हर-पाठ-का-उपयोग"></a>

## Using each lesson

- `README.md` / `README.en.md`: objectives, prerequisites, timed plan, challenge, and assessment in the chosen edition.
- `example.bhash`: a complete example to read and run first.
- `challenge.bhash`: an unfinished exercise that compiles; its result is not yet correct.
- `solution.bhash`: a solution to consult after a teacher or student attempts the exercise.
- Lesson १२ uses separate project folders for these roles.

Each standalone file has its own independent `मुख्य`. Do not compile the whole `lessons` folder as one unit. Solutions are public; assessment should ask for predictions, reasoning, and new tests as well as a final answer.

<a id="शिक्षक-के-लिए"></a>

## For teachers

The [concept map](concept-map.md) connects directly to familiar English forms such as if/return/while. The [teacher guide](teacher-guide.en.md) covers delivery, support, assessment, and next steps toward Java/C#. This is introductory teaching material, not a complete Java/C# course or a reference for every Bhash feature.

<a id="सामग्री-की-जाँच-और-योगदान"></a>

## Checking and contributing material

```sh
python scripts/check_lessons.py --target jvm
python scripts/check_lessons.py --target clr
```

The second command requires the .NET 10 SDK. Both targets compile all examples, challenges, and solutions and check the outputs of examples and solutions. CI checks both targets on Linux and Windows. You can build a browser bundle from the same source:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile lessons/06-recursion/solution.bhash --target wasm -o target/lesson-factorial-web
python3 -m http.server 8000 --bind 127.0.0.1 --directory target/lesson-factorial-web
```

Then open `http://localhost:8000/`. Full browser testing is not part of the lesson checker; no claim is made that all lessons have been tested in a browser.

For a new lesson, supply a plan, Devanagari example, unfinished exercise, solution, and explicit input/output cases in `catalog.json`. Include small and boundary cases. See the [contribution instructions](../CONTRIBUTING.md) too.
