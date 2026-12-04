# मानक संहिता (Standard Library)

[English edition](README.en.md)

[मानक के सभी प्रकार और उनके API (Complete Class Reference)](reference/README.md)
में प्रत्येक वर्ग, अनुबंध और अभिलेख की अलग संदर्भ शीट है। नीचे के अध्याय
मूल फलनों को चलाने और उनका व्यवहार समझने में मदद करते हैं।

भाष की मानक संहिता मानक संकुल में compiler के साथ आती है। अलग package download नहीं करना पड़ता; तैयार क्रमानुदेश अपने runtime support के साथ चलते हैं। यह संदर्भ पहले से थोड़ा प्रोग्रामिंग जानने वाले पाठक को भी हर फ़ंक्शन का अर्थ, सही call और सीमाएँ समझाता है।

## विषय-सूची (Contents)

| विषय | अलग फ़ंक्शन |
| --- | --- |
| [पाठ के साथ काम (Text and Strings)](01-text.md) | 17 |
| [साँचे से पाठ बनाना (String Formatting)](08-formatting.md) | 1 |
| [संख्यात्मक गणना (Mathematics)](02-math.md) | 13 |
| [पाइथन और सांख्यिकी (Python and Statistics)](10-python.md) | 6 |
| [यादृच्छिक अनुक्रम (Pseudorandom Numbers)](03-random.md) | 3 |
| [जेसन डेटा पढ़ना और बनाना (JSON Parsing and Serialization)](04-json.md) | 2 |
| [समय और दिनांक (UTC Date and Time)](05-time.md) | 6 |
| [फ़ाइलों के साथ काम (File I/O)](06-files.md) | 6 |
| [त्रुटियाँ और संयोजन (Errors and Recipes)](07-errors-and-recipes.md) | सामान्य गलतियाँ और संयुक्त उपयोग |

मूल संहिता सूची में **५३ अलग फलन और ५६ हस्ताक्षर** हैं। अलग से जोड़ा गया
पाठस्वरूप.बनाओ शामिल करने पर इन अध्यायों में कुल **५४ फलन और ५७ हस्ताक्षर** होते हैं।
निरपेक्ष, न्यूनतम और अधिकतम में पूर्णांक/दशमलव के दो-दो अधिभार हैं। नीचे का सूचकांक
हर फलन तक सीधे पहुँचाता है।

[समुच्चय (Set)](09-sets.md) में `मानक.समुच्चय<त>` की सदस्यता, पुनरावृत्ति
और समुच्चय क्रियाओं का उदाहरण है।

## शुरुआत (Getting Started)

[Playground](https://play.bhashitva.org/) में पूरी example file चिपकाएँ और दूसरे dropdown **लेखन** में **पूरा क्रमानुदेश · Full program** चुनें। imports और मुख्य() सहित क्रमानुदेश को Statements मोड में देने पर वह दोबारा मुख्य() में लपेटा जाएगा और त्रुटि आएगी। केवल कथन लिखते समय fully qualified नाम, जैसे मानक.गणित.वर्गमूल(८१.०), इस्तेमाल कर सकते हैं।

```bhash
आयात मानक.पाठ्य;
आयात मानक.गणित;
फलन मुख्य() -> शून्य {
    लिखो(पाठ्य.संख्यापाठ(गणित.वर्गमूल(८१.०), २));
}
```

आउटपुट **9.00** है। लिखो आम संख्याएँ देवनागरी अंकों में दिखाता है; संख्यापाठ और JSON serialization ASCII अंक लौटाते हैं। कथाओं में दोनों का अंतर जानबूझकर दिखाया गया है।

आयात मानक.पाठ्य उपनाम प; से alias बनाया जा सकता है। उसके बाद प.लंबाई("क😀ख") मान्य है। ये static library methods हैं; नया पाठ्य() बनाना आवश्यक या समर्थित नहीं है। साधारण global लंबाई/अंश और library के methods अलग नाम-स्थान में हैं।

## स्थानीय उपयोग (Local Execution)

VS Code में standard-library वाला Bhash extension और JDK 17+ रखें। .bhash example खोलकर **Bhash: Run Project or File** से JVM चुनें। CLR के लिए .NET 10 SDK भी चाहिए। source से compiler बनाने के लिए Maven 3.9+ चाहिए। नीचे के आदेश repository root से हैं:

```sh
mvn package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/01-text.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/02-math.bhash --target clr
```

फ़ाइल वाले अध्याय के लिए पहले parent directory बनाएँ। ये निश्चित नामों की फ़ाइलें बदल सकते हैं; खाली अभ्यास directory इस्तेमाल करें:

```sh
mkdir -p target/tutorial-files
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/standard-library/examples/06-files.bhash
```

PowerShell में पहली पंक्ति का विकल्प:

```powershell
New-Item -ItemType Directory -Force target/tutorial-files
```

## Target के अंतर (Target Differences)

पाठ, गणित, यादृच्छिक, JSON और UTC समय JVM, CLR और browser WASM में उपलब्ध हैं। फ़ाइल.समर्थित() JVM/CLR पर सत्य और browser पर असत्य है; बाकी फ़ाइल methods browser पर अपवाद देती हैं। browser क्रमानुदेश अपने सर्वर या आपके computer की disk तक इस API से नहीं पहुँचते।

ब्राउज़र के लिए स्थानीय build में .NET 10 SDK और wasm-tools workload चाहिए। उदाहरण:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile tutorial/standard-library/examples/01-text.bhash --target wasm-browser -o target/tutorial-web
python -m http.server 8000 --directory target/tutorial-web
```

फिर http://localhost:8000 खोलें और तैयार पृष्ठ का Run दबाएँ। सीधे file:// से खोलने पर module workers नहीं चलते। Playground में runtime installation की आवश्यकता नहीं है।

## उदाहरणों की जाँच (Verification)

Node.js के साथ सूची और छोटे कोड अंश जाँचें, या संकलक बनाकर सात उदाहरण क्रमानुदेश
और विवरणों में दिए आठ पूरे क्रमानुदेशों के निर्गम मिलाएँ। धावक अलग अस्थायी अभ्यास
परिवेश में फ़ाइलें लिखता है और उपयोगकर्ता की वास्तविक फ़ाइलें नहीं बदलता।

```sh
node tutorial/standard-library/verify.mjs --coverage-only
node tutorial/standard-library/verify.mjs --target jvm
node tutorial/standard-library/verify.mjs --target clr
```

Compiler का default पथ target/bhash-compiler-0.1.0-SNAPSHOT.jar है। BHASH_COMPILER, BHASH_JAVA और BHASH_DOTNET से executables/पथ बदले जा सकते हैं। JVM/CLR expected files ठीक-ठीक मिलाई जाती हैं; browser में फ़ाइल अध्याय का अलग संदेश अपेक्षित है।

## पूरा फ़ंक्शन सूचकांक (Complete Function Index)

| module | फ़ंक्शन (English) |
| --- | --- |
| मानक.सांख्यिकी | [माध्य (Mean)](10-python.md#mean) |
| मानक.सांख्यिकी | [माध्यिका (Median)](10-python.md#median) |
| मानक.सांख्यिकी | [मानकविचलन (Sample Standard Deviation)](10-python.md#sample-standard-deviation) |
| मानक.सांख्यिकी | [अंकगणितीयमाध्य (NumPy Mean)](10-python.md#numpy-mean) |
| मानक.सांख्यिकी | [प्रसरण (Population Variance)](10-python.md#population-variance) |
| मानक.पाइथन | [आह्वान (Python Call)](10-python.md#python-call) |
| मानक.पाठ्य | [लंबाई (Length)](01-text.md#लंबाई-length) |
| मानक.पाठ्य | [अंश (Substring / Slice)](01-text.md#अंश-substring--slice) |
| मानक.पाठ्य | [खोजो (Index Of / Find)](01-text.md#खोजो-index-of--find) |
| मानक.पाठ्य | [है (Contains)](01-text.md#है-contains) |
| मानक.पाठ्य | [आरंभ (Starts With)](01-text.md#आरंभ-starts-with) |
| मानक.पाठ्य | [अंत (Ends With)](01-text.md#अंत-ends-with) |
| मानक.पाठ्य | [बदलो (Replace)](01-text.md#बदलो-replace) |
| मानक.पाठ्य | [बाँटो (Split)](01-text.md#बाँटो-split) |
| मानक.पाठ्य | [जोड़ो (Join)](01-text.md#जोड़ो-join) |
| मानक.पाठ्य | [छाँटो (Trim)](01-text.md#छाँटो-trim) |
| मानक.पाठ्य | [बड़ाअक्षर (To Upper Case)](01-text.md#बड़ाअक्षर-to-upper-case) |
| मानक.पाठ्य | [छोटाअक्षर (To Lower Case)](01-text.md#छोटाअक्षर-to-lower-case) |
| मानक.पाठ्य | [दोहराओ (Repeat)](01-text.md#दोहराओ-repeat) |
| मानक.पाठ्य | [संख्यापाठ (Fixed Decimal Formatting / To Fixed)](01-text.md#संख्यापाठ-fixed-decimal-formatting--to-fixed) |
| मानक.पाठस्वरूप | [बनाओ (Format)](08-formatting.md) |
| मानक.पाठ्य | [अंकदेवनागरी (Convert Digits to Devanagari)](01-text.md#अंकदेवनागरी-convert-digits-to-devanagari) |
| मानक.पाठ्य | [यूटीएफ८ (Encode UTF-8)](01-text.md#यूटीएफ८-encode-utf-8) |
| मानक.पाठ्य | [यूटीएफ८पाठ (Decode UTF-8)](01-text.md#यूटीएफ८पाठ-decode-utf-8) |
| मानक.गणित | [निरपेक्ष (Absolute Value / Abs)](02-math.md#निरपेक्ष-absolute-value--abs) |
| मानक.गणित | [न्यूनतम (Minimum / Min)](02-math.md#न्यूनतम-minimum--min) |
| मानक.गणित | [अधिकतम (Maximum / Max)](02-math.md#अधिकतम-maximum--max) |
| मानक.गणित | [वर्गमूल (Square Root / Sqrt)](02-math.md#वर्गमूल-square-root--sqrt) |
| मानक.गणित | [घात (Power / Pow)](02-math.md#घात-power--pow) |
| मानक.गणित | [फर्श (Floor)](02-math.md#फर्श-floor) |
| मानक.गणित | [छत (Ceiling / Ceil)](02-math.md#छत-ceiling--ceil) |
| मानक.गणित | [निकटतम (Round to Nearest / Ties to Even)](02-math.md#निकटतम-round-to-nearest--ties-to-even) |
| मानक.गणित | [ज्या (Sine / Sin)](02-math.md#ज्या-sine--sin) |
| मानक.गणित | [कोज्या (Cosine / Cos)](02-math.md#कोज्या-cosine--cos) |
| मानक.गणित | [लघुगणक (Natural Logarithm / Log)](02-math.md#लघुगणक-natural-logarithm--log) |
| मानक.गणित | [घातांक (Exponential / Exp)](02-math.md#घातांक-exponential--exp) |
| मानक.गणित | [पाई (Pi)](02-math.md#पाई-pi) |
| मानक.यादृच्छिक | [बीज (Seed)](03-random.md#बीज-seed) |
| मानक.यादृच्छिक | [पूर्णांकचुनो (Random Integer / Next Int)](03-random.md#पूर्णांकचुनो-random-integer--next-int) |
| मानक.यादृच्छिक | [अंश (Random Fraction / Next Double)](03-random.md#अंश-random-fraction--next-double) |
| मानक.जेसन | [पढ़ो (Parse JSON)](04-json.md#पढ़ो-parse-json) |
| मानक.जेसन | [पाठबनाओ (Stringify JSON / Serialize)](04-json.md#पाठबनाओ-stringify-json--serialize) |
| मानक.समय | [अभी (Current Time / Now)](05-time.md#अभी-current-time--now) |
| मानक.समय | [पढ़ो (Parse UTC Timestamp)](05-time.md#पढ़ो-parse-utc-timestamp) |
| मानक.समय | [पाठबनाओ (Format UTC Timestamp)](05-time.md#पाठबनाओ-format-utc-timestamp) |
| मानक.समय | [वर्ष (Year)](05-time.md#वर्ष-year) |
| मानक.समय | [माह (Month)](05-time.md#माह-month) |
| मानक.समय | [दिन (Day of Month)](05-time.md#दिन-day-of-month) |
| मानक.फ़ाइल | [समर्थित (File Capability / Is Supported)](06-files.md#समर्थित-file-capability--is-supported) |
| मानक.फ़ाइल | [है (File Exists / Is Regular File)](06-files.md#है-file-exists--is-regular-file) |
| मानक.फ़ाइल | [पाठपढ़ो (Read Text File)](06-files.md#पाठपढ़ो-read-text-file) |
| मानक.फ़ाइल | [पाठलिखो (Write Text File)](06-files.md#पाठलिखो-write-text-file) |
| मानक.फ़ाइल | [बाइटपढ़ो (Read Bytes)](06-files.md#बाइटपढ़ो-read-bytes) |
| मानक.फ़ाइल | [बाइटलिखो (Write Bytes)](06-files.md#बाइटलिखो-write-bytes) |

विस्तृत मशीन-स्तरीय अनुबंध और मूल सूची के लिए [तकनीकी संदर्भ](../../docs/standard-library-hi.md)
देखें। ये ट्यूटोरियल उस संदर्भ की भाषा-विशिष्ट, उदाहरण-आधारित साथी सामग्री हैं।
