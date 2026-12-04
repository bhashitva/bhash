<a id="मानक-संहिता-standard-library"></a>

# Standard library

[हिन्दी संस्करण](README.md)

The [complete type and API reference](reference/README.en.md) has a separate sheet for every class, interface and record. The chapters below help you run basic functions and understand their behavior.

Bhash's standard library ships with the compiler in the मानक package. No separate package download is needed; built programs carry their runtime support. This reference explains each function's meaning, correct invocation and limits, including for readers with some previous programming experience.

<a id="विषय-सूची-contents"></a>

## Contents

| Topic | Distinct functions |
| --- | --- |
| [Text and strings](01-text.en.md) | 17 |
| [String formatting](08-formatting.en.md) | 1 |
| [Mathematics](02-math.en.md) | 13 |
| [Python and statistics](10-python.en.md) | 6 |
| [Pseudorandom numbers](03-random.en.md) | 3 |
| [JSON parsing and serialization](04-json.en.md) | 2 |
| [UTC date and time](05-time.en.md) | 6 |
| [File I/O](06-files.en.md) | 6 |
| [Errors and recipes](07-errors-and-recipes.en.md) | Common mistakes and combined use |

The original library catalog covers **५३ distinct functions and ५६ signatures**. Including the separately added पाठस्वरूप.बनाओ gives **५४ functions and ५७ signatures** across these chapters. निरपेक्ष, न्यूनतम and अधिकतम each have integer and decimal overloads. The index below links directly to every function.

[Sets](09-sets.en.md) demonstrates membership, iteration and set operations with `मानक.समुच्चय<त>`.

<a id="शुरुआत-getting-started"></a>

## Getting started

Paste a complete example file into the [Playground](https://play.bhashitva.org/) and select **पूरा क्रमानुदेश · Full program** in the second dropdown, **लेखन**. Supplying a program with imports and मुख्य() in Statements mode wraps it inside मुख्य() again and fails. When writing statements alone, you can use fully qualified names such as मानक.गणित.वर्गमूल(८१.०).

```bhash
आयात मानक.पाठ्य;
आयात मानक.गणित;
फलन मुख्य() -> शून्य {
    लिखो(पाठ्य.संख्यापाठ(गणित.वर्गमूल(८१.०), २));
}
```

The output is **9.00**. लिखो displays ordinary numbers using Devanagari digits; संख्यापाठ and JSON serialization return ASCII digits. The explanations deliberately distinguish these forms.

Create an alias with आयात मानक.पाठ्य उपनाम प; and then use प.लंबाई("क😀ख"). These are static library methods; constructing नया पाठ्य() is neither needed nor supported. The ordinary global लंबाई/अंश functions and library methods occupy separate namespaces.

<a id="स्थानीय-उपयोग-local-execution"></a>

## Local execution

Use the Bhash extension with standard-library support and JDK 17+ in VS Code. Open a .bhash example, choose **Bhash: Run Project or File**, and select JVM. CLR additionally requires the .NET 10 SDK. Building the compiler from source requires Maven 3.9+. Run these commands from the repository root:

```sh
mvn package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/01-text.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/02-math.bhash --target clr
```

Create the parent directory first for the file chapter. These examples can replace files with fixed names, so use an empty practice directory:

```sh
mkdir -p target/tutorial-files
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/06-files.bhash
```

In PowerShell, replace the first line with:

```powershell
New-Item -ItemType Directory -Force target/tutorial-files
```

<a id="target-के-अंतर-target-differences"></a>

## Target differences

Text, math, random, JSON and UTC time are available on JVM, CLR and browser WASM. फ़ाइल.समर्थित() is true on JVM/CLR and false in the browser; other file methods raise an exception in the browser. Browser programs cannot use this API to access their server's disk or your computer's disk.

Local browser builds require the .NET 10 SDK and wasm-tools workload. For example:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile tutorial/standard-library/examples/01-text.bhash --target wasm-browser -o target/tutorial-web
python -m http.server 8000 --directory target/tutorial-web
```

Then open http://localhost:8000 and press Run on the generated page. Module workers do not run when opened directly through file://. The Playground requires no runtime installation.

<a id="उदाहरणों-की-जाँच-verification"></a>

## Verification

Use Node.js to check the catalog and snippets, or build the compiler and compare output from the seven example programs and eight complete narrative programs. The runner writes files in a separate temporary sandbox without changing real user files.

```sh
node tutorial/standard-library/verify.mjs --coverage-only
node tutorial/standard-library/verify.mjs --target jvm
node tutorial/standard-library/verify.mjs --target clr
```

The default compiler path is target/bhash-compiler-0.1.0-SNAPSHOT.jar. Override executables/paths with BHASH_COMPILER, BHASH_JAVA and BHASH_DOTNET. JVM/CLR expected files are compared exactly; a separate message is expected for the file chapter in the browser.

<a id="पूरा-फ़ंक्शन-सूचकांक-complete-function-index"></a>

## Complete function index

| Module | Function (English) |
| --- | --- |
| मानक.सांख्यिकी | [माध्य (Mean)](10-python.en.md#mean) |
| मानक.सांख्यिकी | [माध्यिका (Median)](10-python.en.md#median) |
| मानक.सांख्यिकी | [मानकविचलन (Sample Standard Deviation)](10-python.en.md#sample-standard-deviation) |
| मानक.सांख्यिकी | [अंकगणितीयमाध्य (NumPy Mean)](10-python.en.md#numpy-mean) |
| मानक.सांख्यिकी | [प्रसरण (Population Variance)](10-python.en.md#population-variance) |
| मानक.पाइथन | [आह्वान (Python Call)](10-python.en.md#python-call) |
| मानक.पाठ्य | [लंबाई (Length)](01-text.en.md#%E0%A4%B2%E0%A4%82%E0%A4%AC%E0%A4%BE%E0%A4%88-length) |
| मानक.पाठ्य | [अंश (Substring / Slice)](01-text.en.md#%E0%A4%85%E0%A4%82%E0%A4%B6-substring--slice) |
| मानक.पाठ्य | [खोजो (Index Of / Find)](01-text.en.md#%E0%A4%96%E0%A5%8B%E0%A4%9C%E0%A5%8B-index-of--find) |
| मानक.पाठ्य | [है (Contains)](01-text.en.md#%E0%A4%B9%E0%A5%88-contains) |
| मानक.पाठ्य | [आरंभ (Starts With)](01-text.en.md#%E0%A4%86%E0%A4%B0%E0%A4%82%E0%A4%AD-starts-with) |
| मानक.पाठ्य | [अंत (Ends With)](01-text.en.md#%E0%A4%85%E0%A4%82%E0%A4%A4-ends-with) |
| मानक.पाठ्य | [बदलो (Replace)](01-text.en.md#%E0%A4%AC%E0%A4%A6%E0%A4%B2%E0%A5%8B-replace) |
| मानक.पाठ्य | [बाँटो (Split)](01-text.en.md#%E0%A4%AC%E0%A4%BE%E0%A4%81%E0%A4%9F%E0%A5%8B-split) |
| मानक.पाठ्य | [जोड़ो (Join)](01-text.en.md#%E0%A4%9C%E0%A5%8B%E0%A4%A1%E0%A4%BC%E0%A5%8B-join) |
| मानक.पाठ्य | [छाँटो (Trim)](01-text.en.md#%E0%A4%9B%E0%A4%BE%E0%A4%81%E0%A4%9F%E0%A5%8B-trim) |
| मानक.पाठ्य | [बड़ाअक्षर (To Upper Case)](01-text.en.md#%E0%A4%AC%E0%A4%A1%E0%A4%BC%E0%A4%BE%E0%A4%85%E0%A4%95%E0%A5%8D%E0%A4%B7%E0%A4%B0-to-upper-case) |
| मानक.पाठ्य | [छोटाअक्षर (To Lower Case)](01-text.en.md#%E0%A4%9B%E0%A5%8B%E0%A4%9F%E0%A4%BE%E0%A4%85%E0%A4%95%E0%A5%8D%E0%A4%B7%E0%A4%B0-to-lower-case) |
| मानक.पाठ्य | [दोहराओ (Repeat)](01-text.en.md#%E0%A4%A6%E0%A5%8B%E0%A4%B9%E0%A4%B0%E0%A4%BE%E0%A4%93-repeat) |
| मानक.पाठ्य | [संख्यापाठ (Fixed Decimal Formatting / To Fixed)](01-text.en.md#%E0%A4%B8%E0%A4%82%E0%A4%96%E0%A5%8D%E0%A4%AF%E0%A4%BE%E0%A4%AA%E0%A4%BE%E0%A4%A0-fixed-decimal-formatting--to-fixed) |
| मानक.पाठस्वरूप | [बनाओ (Format)](08-formatting.en.md) |
| मानक.पाठ्य | [अंकदेवनागरी (Convert Digits to Devanagari)](01-text.en.md#%E0%A4%85%E0%A4%82%E0%A4%95%E0%A4%A6%E0%A5%87%E0%A4%B5%E0%A4%A8%E0%A4%BE%E0%A4%97%E0%A4%B0%E0%A5%80-convert-digits-to-devanagari) |
| मानक.पाठ्य | [यूटीएफ८ (Encode UTF-8)](01-text.en.md#%E0%A4%AF%E0%A5%82%E0%A4%9F%E0%A5%80%E0%A4%8F%E0%A4%AB%E0%A5%AE-encode-utf-8) |
| मानक.पाठ्य | [यूटीएफ८पाठ (Decode UTF-8)](01-text.en.md#%E0%A4%AF%E0%A5%82%E0%A4%9F%E0%A5%80%E0%A4%8F%E0%A4%AB%E0%A5%AE%E0%A4%AA%E0%A4%BE%E0%A4%A0-decode-utf-8) |
| मानक.गणित | [निरपेक्ष (Absolute Value / Abs)](02-math.en.md#%E0%A4%A8%E0%A4%BF%E0%A4%B0%E0%A4%AA%E0%A5%87%E0%A4%95%E0%A5%8D%E0%A4%B7-absolute-value--abs) |
| मानक.गणित | [न्यूनतम (Minimum / Min)](02-math.en.md#%E0%A4%A8%E0%A5%8D%E0%A4%AF%E0%A5%82%E0%A4%A8%E0%A4%A4%E0%A4%AE-minimum--min) |
| मानक.गणित | [अधिकतम (Maximum / Max)](02-math.en.md#%E0%A4%85%E0%A4%A7%E0%A4%BF%E0%A4%95%E0%A4%A4%E0%A4%AE-maximum--max) |
| मानक.गणित | [वर्गमूल (Square Root / Sqrt)](02-math.en.md#%E0%A4%B5%E0%A4%B0%E0%A5%8D%E0%A4%97%E0%A4%AE%E0%A5%82%E0%A4%B2-square-root--sqrt) |
| मानक.गणित | [घात (Power / Pow)](02-math.en.md#%E0%A4%98%E0%A4%BE%E0%A4%A4-power--pow) |
| मानक.गणित | [फर्श (Floor)](02-math.en.md#%E0%A4%AB%E0%A4%B0%E0%A5%8D%E0%A4%B6-floor) |
| मानक.गणित | [छत (Ceiling / Ceil)](02-math.en.md#%E0%A4%9B%E0%A4%A4-ceiling--ceil) |
| मानक.गणित | [निकटतम (Round to Nearest / Ties to Even)](02-math.en.md#%E0%A4%A8%E0%A4%BF%E0%A4%95%E0%A4%9F%E0%A4%A4%E0%A4%AE-round-to-nearest--ties-to-even) |
| मानक.गणित | [ज्या (Sine / Sin)](02-math.en.md#%E0%A4%9C%E0%A5%8D%E0%A4%AF%E0%A4%BE-sine--sin) |
| मानक.गणित | [कोज्या (Cosine / Cos)](02-math.en.md#%E0%A4%95%E0%A5%8B%E0%A4%9C%E0%A5%8D%E0%A4%AF%E0%A4%BE-cosine--cos) |
| मानक.गणित | [लघुगणक (Natural Logarithm / Log)](02-math.en.md#%E0%A4%B2%E0%A4%98%E0%A5%81%E0%A4%97%E0%A4%A3%E0%A4%95-natural-logarithm--log) |
| मानक.गणित | [घातांक (Exponential / Exp)](02-math.en.md#%E0%A4%98%E0%A4%BE%E0%A4%A4%E0%A4%BE%E0%A4%82%E0%A4%95-exponential--exp) |
| मानक.गणित | [पाई (Pi)](02-math.en.md#%E0%A4%AA%E0%A4%BE%E0%A4%88-pi) |
| मानक.यादृच्छिक | [बीज (Seed)](03-random.en.md#%E0%A4%AC%E0%A5%80%E0%A4%9C-seed) |
| मानक.यादृच्छिक | [पूर्णांकचुनो (Random Integer / Next Int)](03-random.en.md#%E0%A4%AA%E0%A5%82%E0%A4%B0%E0%A5%8D%E0%A4%A3%E0%A4%BE%E0%A4%82%E0%A4%95%E0%A4%9A%E0%A5%81%E0%A4%A8%E0%A5%8B-random-integer--next-int) |
| मानक.यादृच्छिक | [अंश (Random Fraction / Next Double)](03-random.en.md#%E0%A4%85%E0%A4%82%E0%A4%B6-random-fraction--next-double) |
| मानक.जेसन | [पढ़ो (Parse JSON)](04-json.en.md#%E0%A4%AA%E0%A4%A2%E0%A4%BC%E0%A5%8B-parse-json) |
| मानक.जेसन | [पाठबनाओ (Stringify JSON / Serialize)](04-json.en.md#%E0%A4%AA%E0%A4%BE%E0%A4%A0%E0%A4%AC%E0%A4%A8%E0%A4%BE%E0%A4%93-stringify-json--serialize) |
| मानक.समय | [अभी (Current Time / Now)](05-time.en.md#%E0%A4%85%E0%A4%AD%E0%A5%80-current-time--now) |
| मानक.समय | [पढ़ो (Parse UTC Timestamp)](05-time.en.md#%E0%A4%AA%E0%A4%A2%E0%A4%BC%E0%A5%8B-parse-utc-timestamp) |
| मानक.समय | [पाठबनाओ (Format UTC Timestamp)](05-time.en.md#%E0%A4%AA%E0%A4%BE%E0%A4%A0%E0%A4%AC%E0%A4%A8%E0%A4%BE%E0%A4%93-format-utc-timestamp) |
| मानक.समय | [वर्ष (Year)](05-time.en.md#%E0%A4%B5%E0%A4%B0%E0%A5%8D%E0%A4%B7-year) |
| मानक.समय | [माह (Month)](05-time.en.md#%E0%A4%AE%E0%A4%BE%E0%A4%B9-month) |
| मानक.समय | [दिन (Day of Month)](05-time.en.md#%E0%A4%A6%E0%A4%BF%E0%A4%A8-day-of-month) |
| मानक.फ़ाइल | [समर्थित (File Capability / Is Supported)](06-files.en.md#%E0%A4%B8%E0%A4%AE%E0%A4%B0%E0%A5%8D%E0%A4%A5%E0%A4%BF%E0%A4%A4-file-capability--is-supported) |
| मानक.फ़ाइल | [है (File Exists / Is Regular File)](06-files.en.md#%E0%A4%B9%E0%A5%88-file-exists--is-regular-file) |
| मानक.फ़ाइल | [पाठपढ़ो (Read Text File)](06-files.en.md#%E0%A4%AA%E0%A4%BE%E0%A4%A0%E0%A4%AA%E0%A4%A2%E0%A4%BC%E0%A5%8B-read-text-file) |
| मानक.फ़ाइल | [पाठलिखो (Write Text File)](06-files.en.md#%E0%A4%AA%E0%A4%BE%E0%A4%A0%E0%A4%B2%E0%A4%BF%E0%A4%96%E0%A5%8B-write-text-file) |
| मानक.फ़ाइल | [बाइटपढ़ो (Read Bytes)](06-files.en.md#%E0%A4%AC%E0%A4%BE%E0%A4%87%E0%A4%9F%E0%A4%AA%E0%A4%A2%E0%A4%BC%E0%A5%8B-read-bytes) |
| मानक.फ़ाइल | [बाइटलिखो (Write Bytes)](06-files.en.md#%E0%A4%AC%E0%A4%BE%E0%A4%87%E0%A4%9F%E0%A4%B2%E0%A4%BF%E0%A4%96%E0%A5%8B-write-bytes) |

See the [technical reference](../../docs/standard-library.md) for detailed machine-level contracts and the original catalog. These tutorials are language-specific, example-based companions to that reference.
