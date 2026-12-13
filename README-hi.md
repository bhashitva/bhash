# भाष

[English](README.md) · [हिन्दी दस्तावेज़ सूची](docs/index.hi.md)

संकलक (compiler), VS Code और Jupyter संकुल (packages) संहिता की खोज, निश्चित संस्करण, जाँची हुई तालाबंदी फ़ाइल (lockfile) तथा पुनरुत्पाद्य स्रोत प्रकाशन प्रदान करते हैं। [संकुल वितरण मार्गदर्शिका](docs/package-distribution.md) देखें।

[अनुज्ञप्ति: Apache 2.0](LICENSE) · [भाष के विकास में सहयोग](https://www.zeffy.com/en-US/donation-form/knowledge-without-language-barriers)

भाष देवनागरी-प्रथम प्रोग्रामिंग भाषा है जिसका संकलक Java में लिखा गया है। भाष स्रोत (`.bhash`) से **JVM निष्पादन योग्य JAR**, **.NET CLR प्रबंधित असेंबली**, **नेटिव निष्पादनयोग्य फ़ाइल** या **ब्राउज़र WebAssembly अनुप्रयोग** बनते हैं। चारों लक्ष्य एक ही गुणनफल स्रोत स्वीकार करते हैं।

डेस्कटॉप नेटिव निष्पादनयोग्य फ़ाइलें स्थानीय CPython के साथ [प्रकारयुक्त पाइथन बंधन](docs/python-interop.md#native-execution) उपयोग करती हैं।

<a id="download-and-run-bhash"></a>

## भाष डाउनलोड करें और चलाएँ

**भाष पहली बार उपयोग कर रहे हैं? [विनीत श्रीवास्तव के साथ Playground का परिचय देखें](https://bhashitva.org/index.php/playground-demo/)।**
विनीत ने यह वीडियो बनाया है और [WiByte](https://wibyte.in/) के माध्यम से बच्चों को ऑनलाइन प्रोग्रामिंग सिखाते हैं।
[YouTube पर देखें](https://www.youtube.com/watch?v=saZvubkgni4), फिर बिना स्थापना के [Playground आज़माएँ](https://play.bhashitva.org/)।

[प्रकाशन तिथि के अनुसार डाउनलोड](DOWNLOADS-hi.md) देखें।

| परिवेश | आरंभ |
| --- | --- |
| कमांड लाइन | [संकलक और चेकसम](DOWNLOADS-hi.md#standalone-compiler); पूरा JDK 17+ चाहिए। |
| VS Code | [VSIX](DOWNLOADS-hi.md#vs-code-extension) या [Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash)। |
| Jupyter | [PyPI से स्थापना](https://pypi.org/project/bhash-jupyter/) · [Notebook 7 और JupyterLab स्थापना](editors/jupyter/README-hi.md#install) · [नोटबुक और संस्करण वाले डाउनलोड](DOWNLOADS-hi.md#jupyter-kernel)। |
| हिन्दी पुस्तक | [PDF अथवा ऑफ़लाइन ZIP](DOWNLOADS-hi.md#hindi-programming-book)। |
| ब्राउज़र | [Playground खोलें](https://play.bhashitva.org/) अथवा [कंटेनर डाउनलोड](DOWNLOADS-hi.md#playground-container)। |

Jupyter कर्नेल में **⌨ शब्द/ढाँचे** से हिन्दी या अंग्रेज़ी में आरक्षित शब्द और संरचनाएँ खोजकर उनका पूर्वावलोकन और संपादन योग्य समावेश कर सकते हैं। JupyterLab/Notebook में मानक संहिता के वर्ग और फलन खोजें, पूर्ण नाम से आह्वान डालें और उदाहरण के नए कक्ष बनाएँ। [नोटबुक संहिता खोज](tutorial/jupyter-library-lookup/README.md) देखें।

चेकसम जाँचने के बाद JAR का नाम `bhash-compiler.jar` रखें। UTF-8 टर्मिनल में अपने स्रोत के साथ चलाएँ:

```sh
java -jar bhash-compiler.jar run hello.bhash --target jvm
java -jar bhash-compiler.jar compile hello.bhash --target jvm -o hello.jar
```

स्थापना, चेकसम और अन्य लक्ष्यों के लिए [कमांड लाइन मार्गदर्शिका](docs/cli-hi.md) देखें। पहले से बने JAR को चलाने के लिए पूरा JDK 17+ चाहिए; Maven केवल स्रोत से संकलक बनाने के लिए चाहिए।

<a id="community-and-support"></a>

## समुदाय और सहायता

अन्य उपयोगकर्ताओं के साथ सीखने, रचनाएँ साझा करने, सहयोग करने और सहायता पाने के लिए [भाष Discord समुदाय](https://discord.gg/qC5zdJy6Qw) से जुड़ें। सहायता और दोष रिपोर्ट के लिए [सहायता निर्देश](SUPPORT-hi.md) देखें।

<a id="learn-and-teach-bhash"></a>

## भाष सीखें और सिखाएँ

[भाष दस्तावेज़](https://bhashitva.github.io/bhash/docs/index.hi.html) में आरंभिक मार्गदर्शिकाएँ, हिन्दी पुस्तक, अभ्यास और खोज योग्य संदर्भ हैं।

[सुरक्षित दैनिक प्रोग्रामिंग](tutorial/safer-everyday/README.md) में निर्माता में अचल क्षेत्र, स्थानीय प्रकार-अनुमान (type inference), सामान्य प्रकार वाली विधियाँ (generic methods), सीमाएँ और VS Code नाम बदलने तथा संदर्भ खोजने की सुविधाएँ हैं। [रिक्त-सुरक्षा](tutorial/null-safety/README.md) में वैकल्पिक `T?`, सुरक्षित `?.` और `??`, प्रवाह विश्लेषण और स्मृति-संग्रहण (GC) सुरक्षा है। [स्वीकृत डिज़ाइन](docs/null-safety-design.md) निर्णय दर्ज करता है।

[भाष में प्रोग्रामिंग](book/README.md) हिन्दी पुस्तक पहले प्रोग्राम से परीक्षणयुक्त वेब API तक कार्यसूची का निर्माण सिखाती है। फलन `फलन` से और संग्रह पुनरावृत्ति `प्रत्येक (संग्रह में तत्व: प्रकार)` से लिखें। पुराने स्रोत के लिए [वाक्यरचना परिवर्तन](docs/hindi-syntax.md) देखें।

[12 कक्षा पाठ](lessons/README.md) हिन्दी पाठयोजनाएँ, भाष उदाहरण, अभ्यास और उत्तर देते हैं। [अवधारणा मानचित्र](lessons/concept-map-hi.md) से शिक्षक `यदि` और `लौटाओ` को `if` और `return` से जोड़कर Java/C# के लिए तैयारी करा सकते हैं।

[विषयवार अभ्यास](tutorial/README.md) में परिचित अंग्रेज़ी नाम, चलने वाले उदाहरण, अपेक्षित आउटपुट और API सीमाएँ हैं। [मानक संहिता संदर्भ](tutorial/standard-library/reference/README.md) अथवा [मानक संहिता अभ्यास](tutorial/standard-library/README.md) देखें। [हिन्दी टंकण और पहचानकर्ता](tutorial/unicode-identifiers/README.md), [डिज़ाइन](docs/unicode-identifiers-design-hi.md), [निर्णय](docs/unicode-identifiers-decisions-hi.md) और [वर्ण सूची समीक्षा](docs/unicode-identifiers-repertoire-review-hi.md) यूनिकोड, नुक़्ता, संयोजक तथा संपादक निदान बताते हैं। सटीक भाषा नियमों के लिए [भाषा विनिर्देश](docs/language-spec-hi.md) देखें।

<a id="build-from-source-and-try-the-interactive-factorial-program"></a>

## स्रोत से बनाएँ और गुणनफल उदाहरण चलाएँ

**JDK 17+** और **Maven 3.9+** स्थापित करें। UTF-8 टर्मिनल (PowerShell, Windows Terminal, macOS Terminal या Linux terminal) से चलाएँ:

```bash
git clone https://github.com/bhashitva/bhash.git
cd bhash
mvn clean verify
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/factorial-console.bhash
```

समर्थित JVM, .NET और नेटिव उदाहरणों के लिए संकलक बनाने के बाद `python scripts/build_examples.py` चलाएँ। परिणाम `target/examples/jvm`, `target/examples/dotnet` और `target/examples/native` में होंगे। [उदाहरण निर्माण](docs/building-examples-hi.md) में आवश्यकताएँ और रिपोर्ट हैं। संकेत पर `5` या `५` देकर Enter दबाएँ:

```text
० से २० तक एक पूर्णांक लिखें:
5
गुणनफल: १२०
```

एक बार संकलित करके अलग से चलाने के लिए:

```bash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/factorial-console.bhash -o target/factorial.jar
java -jar target/factorial.jar
```

बनी JAR को केवल **Java 17+** चाहिए; इसमें छोटा कंसोल निष्पादनकाल (runtime) है और इसे चलाने के लिए Maven, भाष संकलक या ANTLR आवश्यक नहीं। संकलन के लिए पूरा JDK चाहिए, क्योंकि जाँचे हुए भाष से Java स्रोत बनता है और JDK संकलक JVM बाइटकोड बनाता है। यह व्याकरण-वृक्ष की व्याख्या नहीं करता, बल्कि संकलित करता है। CLR और ब्राउज़र WebAssembly भी उपलब्ध हैं। नेटिव लक्ष्य Linux x86-64 (glibc), Windows x64 (UCRT) और Apple Silicon (ARM64) पर macOS 14+ में समर्थित है। [नेटिव डेस्कटॉप समता](docs/native-parity.md), [नेटिव डिज़ाइन](docs/native-compilation-design-hi.md), [Windows स्थापना](docs/native-windows.md) और [macOS स्थापना](docs/native-macos.md) देखें।

Android अनुप्रयोग के लिए [आरंभिक अभ्यास](tutorial/android/README.md) देखें। Windows में देवनागरी निवेश बिगड़े तो Java से पहले `chcp 65001` चलाएँ और देवनागरी समर्थित फ़ॉन्ट चुनें। पहले से बनी JAR और गुणनफल अनुप्रयोग सफल [GitHub Actions निर्माण](https://github.com/bhashitva/bhash/actions) की फ़ाइलों में मिलते हैं; चलाने से पहले ZIP निकालें।

<a id="run-the-same-program-under-net"></a>

## यही प्रोग्राम .NET पर चलाएँ

स्रोत से संकलक बनाने के Java/Maven के अतिरिक्त **.NET 10 SDK** स्थापित करें। अद्यतन स्रोत से:

```bash
git pull
mvn clean verify
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/factorial-console.bhash --target clr
```

`5` या `५` देने पर `गुणनफल: १२०` मिलता है। पुनः उपयोग योग्य CLR अनुप्रयोग बनाएँ:

```bash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/factorial-console.bhash --target clr -o target/factorial-clr
dotnet target/factorial-clr/BhashProgram.dll
```

आउटपुट निर्देशिका की `BhashProgram.dll`, `BhashProgram.deps.json` और `BhashProgram.runtimeconfig.json` साथ रखें। संकलित अनुप्रयोग को केवल **.NET 10 runtime** चाहिए; Java, Maven, .NET SDK या भाष की आवश्यकता नहीं। यह फ़्रेमवर्क-निर्भर है, नेटिव निष्पादन योग्य फ़ाइल या Windows .NET Framework असेंबली नहीं।

Java में लिखा संकलक जाँचे हुए भाष को C# में बदलकर `dotnet publish` चलाता है। NuGet संकुल निर्भरता नहीं है। .NET 10 SDK और संदर्भ संकुल स्थानीय रूप से स्थापित हों। PATH से अलग dotnet के लिए `BHASH_DOTNET` दें। डिफ़ॉल्ट CLI लक्ष्य JVM है; CLR के लिए `--target clr` दें।

<a id="multi-file-projects-and-packages"></a>

## बहु-फ़ाइल परियोजनाएँ और संकुल

परियोजना निर्देशिका में `bhash.project` बनाएँ:

```properties
name=my-application
sources=src,shared
```

`संकुल` घोषणा, `आयात` प्रकार या फलन के आयात, और वैकल्पिक `उपनाम` भेद के लिए हैं। अन्य संकुल को चाहिए तो ऊपरी घोषणा `सार्वजनिक` करें। समान संकुल की फ़ाइलें एक-दूसरे की घोषणाएँ स्वतः पहचानती हैं। वर्ग, अनुबंध (interfaces), वंशानुक्रम (inheritance), सामान्य प्रकार, अतिभारण (overloading) और साझा सदस्य (static members) पूरे प्रोजेक्ट में JVM, CLR और ब्राउज़र WebAssembly पर जाँचे जाते हैं।

[सात फ़ाइलों का गुणनफल उदाहरण](examples/multi-file/) चलाएँ:

```bash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/multi-file
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/multi-file --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/multi-file --target wasm-browser -o target/multi-file-web
```

[ब्राउज़र निर्देश](docs/wasm-browser-hi.md) के अनुसार HTTP से आउटपुट उपलब्ध कराएँ। [परियोजना और संकुल नियम](docs/projects-packages-hi.md) देखें। संस्करणयुक्त स्रोत संहिताओं में स्थानीय निर्भरताएँ, निश्चित Git commits और सत्यापित तालाबंदी फ़ाइलें हैं। [निर्भरता प्रबंधन](docs/source-packages-hi.md), [तीन संकुल उदाहरण](examples/packages/README-hi.md) और [अभ्यास](tutorial/packages/README.md) देखें। एकल फ़ाइल के आदेश पहले जैसे हैं। सामान्य Java/.NET संहिता अंतरसंचालन और विस्तृत बाहरी वितरण भावी सुविधाएँ हैं।

<a id="publishing-and-reusing-packages"></a>

### संकुल प्रकाशन और पुनः उपयोग

सूची पर खोज/जानकारी, निश्चित संस्करण जोड़ना/अद्यतन, नियतात्मक स्रोत संग्रह और अपरिवर्तनीय स्थानीय सूची प्रकाशन उपलब्ध हैं। [संकुल वितरण मार्गदर्शिका](docs/package-distribution.md), [हिन्दी अभ्यास](tutorial/package-distribution/README.md) और [चलने वाला उदाहरण](examples/package-reuse/) देखें। सुविधा युक्त संकलक आवश्यक है; प्रकाशित संकुल अलग से अद्यतन होते हैं। निर्माण के समय सूची या नेटवर्क नहीं खुलता; घोषणापत्र और तालाबंदी फ़ाइल commit करें।

<a id="bitwise-operations-and-chess-bitboards"></a>

## बिट-स्तरीय संक्रियाएँ और शतरंज बिटपट्ट

v0.6 से JVM, CLR और ब्राउज़र WebAssembly पर 64-बिट `पूर्णांक` के लिए `&`, `|`, `^`, `~`, `<<`, `>>`, `>>>` उपलब्ध हैं। `>>` चिह्न सुरक्षित रखता है; `>>>` शून्य भरता है। दूरी के निचले छह बिट उपयोग होते हैं। स्रोत अद्यतन कर संकलक बनाएँ:

```bash
git pull --ff-only
mvn clean package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/bitboards.bhash
```

प्राथमिकता, दूरी, सामान्य प्रकार का वाक्यविश्लेषण और CLR/ब्राउज़र आदेश के लिए [बिट-स्तरीय नियम](docs/bitwise-hi.md) देखें।

<a id="arrays-lists-maps-and-iteration"></a>

## सरणियाँ, सूचियाँ, मानचित्र और पुनरावृत्ति

v0.7 में शून्य से अनुक्रमित सरणियाँ (`पूर्णांक[]`), सामान्य सूचियाँ (`सूची<त>`), समावेश-क्रम वाले मानचित्र (`मानचित्र<क,व>`) और पुनरावृत्ति हैं:

```text
स्थिर अंक: सूची<पूर्णांक> = नया सूची<पूर्णांक>{१,२,३};
अंक.जोड़ो(४);
प्रत्येक (अंक में अ: पूर्णांक) { लिखो(अ); }
```

[बहु-फ़ाइल संग्रह उदाहरण](examples/collections/) तीनों लक्ष्यों पर चलता है:

```bash
git pull --ff-only
mvn clean package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/collections
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/collections --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/collections --target wasm-browser -o target/collections-web
```

[संग्रह नियम](docs/collections-hi.md) देखें। नेटिव डेस्कटॉप लक्ष्य में पूर्णांक, तार्किक, पाठ, वस्तु/अनुबंध संदर्भ और `सर्ववस्तु` के संग्रह तथा पुनरावृत्ति उपलब्ध हैं। [नेटिव संग्रह और GC](docs/native-collections-hi.md) देखें।

<a id="exception-handling"></a>

## अपवाद प्रबंधन

v0.8 से `प्रयास` (try), `पकड़ो` (catch), `अंततः` (finally), `फेंको` (throw/rethrow) और `अपवाद` का विस्तार करने वाले वर्ग उपलब्ध हैं। निष्पादनकालीन दोष भी उसी प्रकार से पकड़े जाते हैं; संदेश `.संदेश` से मिलता है।

```text
प्रयास { लिखो(१ / ०); }
पकड़ो (गलती: अपवाद) { लिखो(गलती.संदेश); }
अंततः { लिखो("कार्य समाप्त।"); }
```

पुनर्निर्माण के बाद [अपवाद गुणनफल](examples/exceptions.bhash) चलाएँ:

```bash
git pull --ff-only
mvn clean package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/exceptions.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/exceptions.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/exceptions.bhash --target wasm-browser -o target/exceptions-web
```

[अपवाद और सफ़ाई नियम](docs/exceptions-hi.md) तथा [नेटिव अपवाद](docs/native-exceptions-hi.md) देखें; नेटिव पर भी प्रयास/पकड़/अंतिम सफ़ाई, अपवाद प्रेषण और सुरक्षित GC मूलों का समापन है।

नेटिव लक्ष्य की विस्तृत सुविधाएँ:

- [दशमलव](docs/native-decimals.md): गणना, तुलना, जाँचा रूपांतरण, स्वरूपण और आवेष्टन/अनावेष्टन (boxing/unboxing); [उदाहरण](examples/native/decimals.bhash)।
- [गणित और यादृच्छिकता](docs/native-math-random.md): सभी `मानक.गणित` तथा `मानक.यादृच्छिक` फलन, समान बीज की समान धारा।
- [संरचित पाठ](docs/native-json-text.md): पाठ विभाजन/संयोजन, सख्त JSON, भीतर के प्रकारयुक्त संग्रह और आंशिक विफलता में सफ़ाई।
- [समय](docs/native-time.md): Linux पर सभी छह UTC फलन।
- [कंसोल निवेश](docs/native-console.md): UTF-8 `पाठपढ़ो()` और `पढ़ो()`।
- [नियंत्रण प्रवाह](docs/native-control-flow.md): बिट-स्तरीय संक्रियाएँ, विस्थापन और `चयन`।
- [लघुपूर्णांक](docs/native-int32.md): चिह्नित 32-बिट मान, रूपांतरण, आवेष्टन और संग्रह।
- [साझा सदस्य](docs/native-static-members.md): क्षेत्र, विधियाँ, आवश्यकता पर वर्ग आरंभ और स्थायी GC मूल।
- [परिगणना](docs/native-enums.md): रूपांतरण, प्रकारयुक्त चयन और एकल मान GC मूल।
- [अभिलेख](docs/native-records.md): अचल मान, संरचनात्मक समानता और मानचित्र कुंजी हैश।
- [सामान्य प्रकार](docs/native-generics.md): ठोस विशेषीकरण, प्रकारयुक्त स्मृति व्यवस्था और GC सत्यापन।
- [निदान](docs/native-diagnostics.md): अपवाद पुकार-क्रम, डिबग प्रतीक और GDB।
- [वितरण](docs/native-releases.md): स्थापना जाँच, पुनरुत्पाद्य निर्माण और निष्पादन योग्य फ़ाइल।
- [प्रबंधित Linux उपकरण-श्रृंखला](docs/managed-native-toolchain.md): प्रणाली के LLVM/C विकास संकुल के बिना निर्माण।
- [बाइट](docs/native-bytes.md): सघन बफ़र, UTF-8 और द्विआधारी फ़ाइल निवेश-निर्गम।
- [फ़ाइल](docs/native-files.md): `मानक.फ़ाइल` से UTF-8 पाठ।

<a id="typed-c-libraries-and-compression"></a>

## प्रकारयुक्त C संहिता और संपीड़न

संकलक/VS Code 0.28.0+ और Jupyter 0.1.14+ में Linux x64, Windows x64 और Apple Silicon के सत्यापित C प्रदाता हैं। सीमित zlib/gzip डेटा और प्रकारयुक्त परिणाम के लिए `मानक.संपीड़न` उपयोग करें। JVM/.NET अनुप्रयोगों को C विकास उपकरण नहीं चाहिए; नेटिव को समर्थित उपकरण-श्रृंखला चाहिए। [संपीड़न अभ्यास](tutorial/compression/README.md) और [बंधन लेखक मार्गदर्शिका](docs/typed-c-library-bindings.md) देखें। संकलन/संपादन में बाहरी कोड स्वतः डाउनलोड या लोड नहीं होता। ब्राउज़र और Android में C बंधन उपलब्ध नहीं; सामान्य संहिता सुविधाएँ बनी रहती हैं।

<a id="standard-library"></a>

## मानक संहिता

JVM, CLR और ब्राउज़र WASM पर संकलक `मानक` संकुल देता है:

```text
आयात मानक.पाठ्य;
आयात मानक.जेसन;
फलन मुख्य() -> शून्य {
    स्थिर शब्द: सूची<पाठ> = पाठ्य.बाँटो("भाष,भारत,ज्ञान", ",");
    लिखो(पाठ्य.जोड़ो(शब्द, " · "));
    लिखो(जेसन.पाठबनाओ(शब्द));
}
```

पाठ खोजना/बदलना/बाँटना/जोड़ना, संख्यात्मक स्वरूपण, गणित, बीज वाली यादृच्छिकता, JSON वाक्यविश्लेषण/क्रमांकन, UTC दिनांक और सीमित UTF-8/द्विआधारी फ़ाइल निवेश-निर्गम के प्रकारयुक्त API हैं। पाठ और द्विआधारी फ़ाइल JVM/CLR और नेटिव Linux पर उपलब्ध हैं; सुवाह्य प्रोग्राम में `मानक.फ़ाइल.समर्थित()` जाँचें। संकलित अनुप्रयोग को registry, Maven या NuGet निर्भरता नहीं चाहिए। [API और सुवाह्यता](docs/standard-library-hi.md) और [उदाहरण](examples/standard-library/portable.bhash) देखें।

<a id="sqlite-databases"></a>

### SQLite डेटाबेस

`मानक.एसक्यूलाइट`, `डेटाबेस`, `कथन` और `लेनदेन` से मापदंडयुक्त SQL, सख्त रूपांतरण, पंक्ति पुनरावृत्ति और दायरे में लेनदेन JVM, CLR, नेटिव Linux/Windows x64 और macOS ARM64 पर करें। SQLite संकलित डेटाबेस अनुप्रयोग में है; अलग डेटाबेस सर्वर या SQLite स्थापना नहीं चाहिए। [SQLite अनुबंध](docs/sqlite-hi.md), [अभ्यास](tutorial/sqlite/README.md) और [उदाहरण](examples/sqlite/README-hi.md) देखें। ब्राउज़र डेटाबेस पहुँच उपलब्ध नहीं है।

<a id="types-conversions-and-binary-data"></a>

## प्रकार, रूपांतरण और द्विआधारी डेटा

v0.9 में जाँचे संख्यात्मक रूपांतरण, अचिह्नित `बाइट`, चिह्नित 32-बिट `लघुपूर्णांक`, सघन `बाइटबफ़र`, `परिगणना` (enum), अचल सामान्य `अभिलेख` (record), `सर्ववस्तु` और निष्पादनकालीन प्रकार परीक्षण हैं।

```text
परिगणना स्थिति { लंबित, तैयार = ५ }
अभिलेख बिंदु(अ: पूर्णांक, ब: पूर्णांक);
फलन मुख्य() -> शून्य {
    स्थिर छोटा: बाइट = परिवर्तित<बाइट>(२५५);
    स्थिर मूल: सर्ववस्तु = नया बिंदु(२,३);
    लिखो(छोटा, प्रकारहै<बिंदु>(मूल), परिवर्तित<बिंदु>(मूल).अ);
}
```

`परिवर्तित<T>(value)` जाँचा रूपांतरण करता है; `प्रकारहै<T>(value)` वास्तविक प्रकार जाँचता है और `सुरक्षितरूप<T>(value)` विफल संदर्भ रूपांतरण पर रिक्त देता है। हर लक्ष्य पर सामान्य संग्रह के तत्व प्रकार अलग पहचाने जाते हैं। पुनर्निर्माण के बाद `examples/types` JVM/CLR पर चलाएँ या `--target wasm-browser` से बनाएँ। [प्रकार और बफ़र नियम](docs/types-conversions-hi.md), [बहु-फ़ाइल उदाहरण](examples/types/) देखें।

<a id="the-program"></a>

## गुणनफल प्रोग्राम

```text
फलन गुणनफल(संख्या: पूर्णांक) -> पूर्णांक {
    यदि (संख्या <= १) { लौटाओ १; }
    लौटाओ संख्या * गुणनफल(संख्या - १);
}

फलन मुख्य() -> शून्य {
    लिखो("० से २० तक एक पूर्णांक लिखें:");
    स्थिर संख्या: पूर्णांक = पढ़ो();
    यदि (संख्या < ० || संख्या > २०) {
        लिखो("कृपया ० से २० तक की संख्या दें।");
        लौटाओ;
    }
    लिखो("गुणनफल:", गुणनफल(संख्या));
}
```

`पढ़ो()` एक पंक्ति में ASCII अथवा देवनागरी अंकों वाला चिह्नित पूर्णांक पढ़ता है। अमान्य निवेश, EOF या 64-बिट सीमा से बाहर मान स्पष्ट त्रुटि और निर्गमन स्थिति 1 देते हैं। उदाहरण 0–20 स्वीकार करता है, क्योंकि `20!` सबसे बड़ा गुणनफल है जो `पूर्णांक` में समाता है। ऋणात्मक या 20 से अधिक मान सीमा का संदेश देकर सामान्य रूप से लौटते हैं। पूर्णांक आउटपुट देवनागरी अंकों में है।

<a id="objects-classes-and-inheritance"></a>

## वस्तुएँ, वर्ग और वंशानुक्रम

v0.2 से `वर्ग`, `निर्माता`, `नया`, क्षेत्र, वस्तु विधियाँ `फलन`, एकल `विस्तार`, स्पष्ट `अधिलेखन`, `यह`/`आधार`, पहुँच चिह्न और `रिक्त` संदर्भ हैं। JVM, CLR और ब्राउज़र WebAssembly पर ये संकलित होते हैं।

```bash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/objects.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/objects.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/factorial-objects.bhash --target clr
```

खाता उदाहरण तीनों लक्ष्यों पर `मनोज १५० १५ १६५` छापता है। वस्तु-आधारित गुणनफल कंसोल निवेश लेकर मूल वर्ग के संदर्भ से विधि चुनता है। [वस्तु नियम](docs/objects-hi.md) में वाक्यरचना, निर्माता, पहुँच और संदर्भ हैं।

<a id="commands"></a>

## आदेश

| आदेश | व्यवहार |
| --- | --- |
| `check file.bhash` | केवल वाक्यरचना जाँच |
| `parse file.bhash` | ANTLR वाक्यविश्लेषण वृक्ष |
| `compile file.bhash [-o output] [--target jvm\|clr\|wasm-browser]` | अर्थविज्ञान जाँच और JAR, CLR निर्देशिका या ब्राउज़र संकुल निर्माण |
| `run file.bhash [--target jvm\|clr]` | अस्थायी संकलन, कंसोल निष्पादन और सफ़ाई |
| `targets` | लागू और नियोजित लक्ष्य |

`-o` के बिना JVM स्रोत के पास `<source-stem>.jar` और CLR `<source-stem>-clr/` बनाता है। JVM मौजूदा आउटपुट बदलता है। CLR केवल पिछले भाष CLR निर्माण की `.bhash-clr-output` वाली निर्देशिका बदल सकता है; असंबद्ध फ़ाइल या निर्देशिका सुरक्षित रहती हैं और गंतव्य के रूप में अस्वीकार हैं। स्रोत आकस्मिक अधिलेखन से सुरक्षित है। विफल संकलन पुराना आउटपुट सुरक्षित रखता है। निर्गमन स्थिति: 0 सफलता, 1 स्रोत/निष्पादन त्रुटि, 2 उपयोग/फ़ाइल/उपकरण निवेश-निर्गम त्रुटि। `run` बनी प्रक्रिया की स्थिति लौटाता है।

<a id="implemented-language-core"></a>

## लागू मूल भाषा

- देवनागरी आरक्षित शब्द और NFC सामान्यीकृत पहचानकर्ता; ASCII/देवनागरी अंक।
- चिह्नित 64-बिट पूर्णांक, द्विआधारी64 दशमलव, तार्किक, अचल यूनिकोड पाठ और वर्ग संदर्भ।
- प्रकारयुक्त फलन, आगे के आह्वान, पुनरावर्तन, परिवर्तनीय/अचल स्थानीय बंधन और शब्दगत दायरा।
- [फलन मान, लैम्ब्डा और संवृति](docs/function-values-hi.md): JVM, CLR/WASM और नेटिव पर साझा परिवर्तनीय ग्रहण; [अभ्यास](tutorial/functions/README.md)।
- शर्त, चक्र, विराम/जारी, वापसी, लघुपथ संक्रियाएँ और पाठ समानता।
- प्रवेश बिंदु, नाम, प्रकार, वापसी-पथ, शाब्दिक सीमा और नियंत्रण प्रवाह जाँच।
- UTF-8 कंसोल निवेश-निर्गम, JVM और .NET 10 CLR पश्चभाग।

संकलक क्रमांकित निदान, हिन्दी मार्गदर्शन, अंग्रेज़ी विवरण और स्रोत स्थान देता है। स्वतंत्र शरीर त्रुटियाँ एक चक्र में अधिकतम 50 तक जमा होती हैं; अमान्य घोषणा/आयात अर्थविज्ञान पहले रोक सकते हैं। [निदान और संपादक सहायता](docs/developer-experience-hi.md) देखें। चक्र वापसी-पथ विश्लेषण रूढ़िवादी है; मान लौटाने वाले फलन को संभवतः शून्य बार चलने वाले चक्र के बाहर वापसी-पथ चाहिए। बड़े प्रोग्राम Java वर्ग/विधि की सामान्य सीमाओं तक पहुँच सकते हैं; अनुकूलन और डिबग स्रोत मानचित्र आगे का काम हैं।

<a id="project-map"></a>

## परियोजना मानचित्र

| पथ | प्रयोजन |
| --- | --- |
| `src/main/antlr4/Bhash.g4` | ANTLR व्याकरण |
| `src/main/java/dev/bhash/frontend/` | वाक्यविश्लेषक और पहचानकर्ता |
| `src/main/java/dev/bhash/backend/ManagedEmitter.java` | साझा अर्थविज्ञान जाँच और प्रबंधित स्रोत निर्माण |
| `src/main/java/dev/bhash/backend/jvm/` | JVM JAR निर्माण |
| `src/main/java/dev/bhash/backend/clr/` | CLR निर्माण और वितरण निर्देशिका |
| `src/main/resources/dev/bhash/backend/` | अनुप्रयोग में समाहित Java/C# निष्पादनकाल |
| `examples/factorial-console.bhash` | संवादात्मक गुणनफल |
| `examples/objects.bhash` / `examples/factorial-objects.bhash` | वर्ग, निर्माता, वंशानुक्रम और बहुरूपता |
| `src/test/java/dev/bhash/` | अग्रभाग और संपूर्ण परीक्षण |
| `scripts/build_examples.py` | JVM, .NET, नेटिव उदाहरण निर्माण |
| `scripts/smoke_test.py` | संकुल संकलक CI परीक्षण |
| [भाषा विनिर्देश](docs/language-spec-hi.md) | भाषा अनुबंध |
| [वास्तुकला](docs/architecture-hi.md) | वर्तमान निर्माण क्रम और भविष्य के लक्ष्य |
| [कार्ययोजना](docs/roadmap-hi.md) | अगले चरण |
| [विकल्पसमूह डिज़ाइन](docs/tagged-unions-pattern-matching-design.md) | स्वीकृत विकल्पसमूह, प्रतिरूप मिलान और परिणाम; [अभ्यास](tutorial/tagged-unions/README.md) |

GitHub Actions Windows और Linux पर .NET 10, Maven परीक्षण और JVM/CLR अनुप्रयोग जाँच चलाता है। .NET 10 न हो तो स्थानीय CLR परीक्षण छूटते हैं; `BHASH_REQUIRE_CLR=true` से अनुपलब्ध SDK परीक्षण विफलता बनता है। CI में यह आवश्यक है। बने स्रोत, वर्ग, JAR और CLR निर्देशिकाएँ `target/` में हैं। [CLR विवरण](docs/clr-target-hi.md) देखें।

<a id="browser-webassembly"></a>

### ब्राउज़र WebAssembly

.NET 10 WebAssembly निष्पादनकाल से बनाएँ:

```sh
dotnet workload install wasm-tools
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/factorial-objects.bhash --target wasm-browser -o target/factorial-web
python -m http.server 8000 --directory target/factorial-web
```

<http://localhost:8000> खोलें, `५` दें और **चलाएँ** पर `गुणनफल: १२०` देखें। वर्ग और वंशानुक्रम समर्थित हैं। निवेश पहले दें; निष्पादन रोककर दोहरा सकते हैं। [ब्राउज़र लक्ष्य](docs/wasm-browser-hi.md) में आवश्यकताएँ, वितरण और परीक्षण हैं।

<a id="interfaces-generics-overloads-and-static-members"></a>

### अनुबंध, सामान्य प्रकार, अतिभारण और साझा सदस्य

v0.3 में `अनुबंध`, `पालन`, `साझा` आए। सामान्य वर्ग/अनुबंध और वैश्विक फलन स्पष्ट प्रकार तर्क लेते हैं, जैसे `पात्र<पूर्णांक>` और `पहचान<पाठ>("नमस्ते")`। फलन, विधि और निर्माता मापदंड प्रकारों से अतिभारित हो सकते हैं। JVM, CLR और ब्राउज़र WebAssembly पर समान सुविधाएँ हैं।

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/contracts-generics.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/contracts-generics.bhash --target clr
```

[पूरा उदाहरण](examples/contracts-generics.bhash) और [v0.3 नियम](docs/contracts-generics-hi.md) देखें। वर्तमान नियमों में बाद में जोड़ा गया प्रकार-अनुमान भी है; भाषा विनिर्देश देखें।

<a id="selection-statements"></a>

### चयन कथन

`चयन`, `विकल्प` और `शेष` से पूर्णांक, पाठ या तार्किक मान चुनें। खंड स्वतः अगले खंड में नहीं जाते; लगातार लेबल शरीर साझा कर सकते हैं। `विराम` निकटतम चयन या चक्र से निकलता है।

```text
चयन (संख्या) {
    विकल्प १: लिखो("एक");
    विकल्प २: लिखो("दो");
    शेष: लिखो("अन्य");
}
```

[चलने वाला उदाहरण](examples/switch-console.bhash) और [v0.4 चयन नियम](docs/switch-hi.md) देखें।

<a id="license"></a>

## अनुज्ञप्ति

भाष **[Apache License, Version 2.0](LICENSE)** के अधीन है। संकलक, व्याकरण, निष्पादनकाल सहायक और उदाहरण शामिल हैं। अपने अनुप्रयोग की अनुज्ञप्ति आप चुनें; समाहित भाष निष्पादनकाल/सहायक कोड पर Apache अनुज्ञप्ति और सूचनाएँ बनी रहती हैं। [विवरण](LICENSING-hi.md), [श्रेय](NOTICE), [तृतीय-पक्ष सूचनाएँ](THIRD_PARTY_NOTICES.md) और [योगदान](CONTRIBUTING-hi.md) देखें।

<a id="support-bhash"></a>

## भाष का सहयोग करें

भाष **[Nij Bhasha Sanstha, Inc.](https://bhashitva.org/)** की परियोजना है। संस्था भारतीय भाषाओं में ज्ञान और उपकरण सुलभ बनाती है। मुक्त स्रोत संकलक के लिए **Knowledge Without Language Barriers** अभियान में सहयोग करें: [Zeffy से दान](https://www.zeffy.com/en-US/donation-form/knowledge-without-language-barriers)। दान स्वैच्छिक है; भाष सभी के लिए Apache 2.0 के अधीन उपलब्ध है।

<a id="self-hosted-browser-playground"></a>

## स्व-होस्टित ब्राउज़र Playground

फ़ोन-अनुकूल CodeMirror संपादक और कतारबद्ध संकलन API हैं। आगंतुक कथन लिखकर **चलाएँ** से Java/.NET स्थापित किए बिना बना .NET WebAssembly प्रोग्राम चला सकते हैं। स्थानीय प्रारूप, छोटे कोड अंश, उदाहरण, फ़ाइल आदान-प्रदान और ऑफ़लाइन संपादन समर्थित हैं। पहले निष्पादन में निष्पादनकाल डाउनलोड चाहिए; नया संकलन नेटवर्क चाहता है। Docker Compose पायलट खाली Ubuntu 24.04 VPS, 2 vCPU और 8 GB RAM के लिए है। [VPS तैनाती और सीमाएँ](deploy/playground/README-hi.md) देखें। रिपॉज़िटरी बदलने से Hostinger पर स्वतः स्थापना नहीं होती।

<a id="visual-studio-code"></a>

## Visual Studio Code

[भाष VS Code विस्तार](editors/vscode/README-hi.md) वाक्यरचना रंगांकन, देवनागरी/अंग्रेज़ी कोड अंश, संकलक-आधारित बहु-फ़ाइल निदान, पूर्ति, रूपरेखा, प्रकारयुक्त सदस्य पूर्ति, हस्ताक्षर सहायता, स्वतः आयात, घोषणा तक नेविगेशन और JVM/CLR/ब्राउज़र निर्माण देता है। [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=bhashitva.bhash) या सफल विस्तार निर्माण के VSIX से स्थापित करें। Java 17+ चाहिए; संकलक शामिल है, Maven नहीं चाहिए।

<a id="windows-native-builds"></a>

### Windows नेटिव निर्माण

Windows 10+ x64 के लिए स्वतः प्रबंधित LLVM 18/UCRT SDK है। WSL और Visual Studio आवश्यक नहीं। संकलक को Java 17+ चाहिए; बनी `.exe` को Java या .NET नहीं चाहिए। [Windows स्थापना और वितरण](docs/native-windows.md) देखें।

<a id="macos-apple-silicon-native-builds"></a>

### macOS Apple Silicon नेटिव निर्माण

macOS 14+ ARM64 पर प्रबंधित LLVM 18 SDK और स्थानीय Apple Command Line Tools उपयोग होते हैं। ARM64 VS Code और Java 17+ से बनाएँ; बने अनुप्रयोग को Java, .NET या LLVM नहीं चाहिए। [macOS स्थापना, वितरण और डिबगिंग](docs/native-macos.md) देखें।

<a id="windows-native-debugging"></a>

### Windows नेटिव दोष-निवारण

Windows 10 संस्करण 1903+ पर स्रोत विराम-बिंदु, चरणबद्ध निष्पादन, हिन्दी पुकार-क्रम और केवल-पठन हीप निरीक्षण हैं। **Bhash: Debug Native** चलाएँ; सत्यापित GDB/Python संकुल स्वतः स्थापित होता है। Java 17+ और Microsoft का C/C++ विस्तार चाहिए; WSL या पहले से स्थापित LLVM/C विकास उपकरण नहीं चाहिए। [नेटिव डिबगिंग](docs/native-vscode-debug.md) देखें।

<a id="authentication-and-sessions"></a>

### प्रमाणीकरण और सत्र

कूटशब्द हैश, अपारदर्शी सर्वर सत्र, सुरक्षित कुकी, अनुमति और CSRF सुरक्षा डेस्कटॉप JVM, CLR और नेटिव पर हैं। [अभ्यास](tutorial/authentication/README.md), [प्रमाणित SQLite नोट्स](examples/auth-sessions/README.md) और [सुरक्षा अनुबंध](docs/authentication-hi.md) देखें। सत्र प्रक्रिया-स्थानीय हैं; सार्वजनिक तैनाती को HTTPS चाहिए। Linux नेटिव कूटशब्द क्रियाओं को OpenSSL 3 का `libcrypto.so.3` चाहिए, विकास हेडर नहीं।

<a id="http-server-and-web-applications"></a>

### HTTP सर्वर और वेब अनुप्रयोग

सर्वर और मार्गनियोजक से वेब अनुप्रयोग बनाएँ: [कार्यपट्ट उदाहरण](examples/web-tasks/README-hi.md), [हिन्दी अभ्यास](tutorial/web-applications/README.md) और [प्रोटोकॉल/तैनाती अनुबंध](docs/web-applications-hi.md)। डेस्कटॉप JVM, CLR और नेटिव समर्थित हैं; ब्राउज़र/WASM HTTP अनुरोध सुन नहीं सकता।

<a id="postgresql-and-migrations"></a>

## PostgreSQL और डेटा स्थानांतरण

SQLite/PostgreSQL, मापदंडयुक्त SQL, लेनदेन और तैनाती के लिए [साझा डेटाबेस प्रदाता और माइग्रेशन अभ्यास](tutorial/database-providers/README.md) देखें।
