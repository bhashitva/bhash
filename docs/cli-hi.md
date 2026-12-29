# भाष कमांड लाइन संकलक

[English](cli.md)

[स्वतंत्र संकलक डाउनलोड](../DOWNLOADS-hi.md#standalone-compiler) की पहली प्रविष्टि से संकलक (compiler) की JAR फ़ाइल और SHA-256 चेकसम लें। पूरा JDK 17 या नया संस्करण स्थापित करें। `java -version` से जाँचें। JAR में संकलक, मानक संहिता (standard library) और निर्भरताएँ (dependencies) हैं। Maven केवल स्रोत से संकलक बनाने के लिए आवश्यक है।

मूल फ़ाइल नामों से चेकसम जाँचें। `VERSION` के स्थान पर डाउनलोड किया हुआ संस्करण दें।

| मंच | आदेश |
| --- | --- |
| Linux | `sha256sum -c bhash-compiler-VERSION.jar.sha256` |
| macOS | `shasum -a 256 -c bhash-compiler-VERSION.jar.sha256` |
| Windows PowerShell | `Get-FileHash .\bhash-compiler-VERSION.jar -Algorithm SHA256` का परिणाम प्रकाशित चेकसम से मिलाएँ। |

जाँच के बाद नीचे के उदाहरणों के लिए JAR का नाम `bhash-compiler.jar` रखें। स्रोत को UTF-8 में `hello.bhash` नाम से सहेजें।

```bhash
फलन मुख्य() -> शून्य {
    लिखो("नमस्ते, दुनिया!");
}
```

```sh
java -jar bhash-compiler.jar run hello.bhash --target jvm
java -jar bhash-compiler.jar compile hello.bhash --target jvm -o hello.jar
java -jar hello.jar
```

वाक्यरचना (syntax) की त्रुटियाँ जाँचने के लिए `check hello.bhash` और लक्ष्य सूची के लिए `targets` दें। स्रोत फ़ाइल के बजाय परियोजना निर्देशिका या `bhash.project` भी दे सकते हैं। संबंधित उपकरण-श्रृंखला (toolchain) के साथ अन्य लक्ष्य भी उपलब्ध हैं: [.NET](clr-target-hi.md), [नेटिव](managed-native-toolchain.md), [ब्राउज़र WebAssembly](wasm-browser-hi.md)।

<a id="command-line-arguments"></a>

## मूल मशीन कोड से पहले हिंदी असेंबली

Windows और Linux पर x86-64 के लिए संकलन करते समय `compile --target native`
के साथ `--emit-hasm` लगाएँ। इस सुविधा के लिए इस स्रोत से बना संकलक और
[LLVM 18 के मूल उपकरण](managed-native-toolchain.md) चाहिए। हिंदी निर्देशों की
सूची संकलक की JAR फ़ाइल में ही है।

```sh
java -jar bhash-compiler.jar compile examples/factorial.bhash --target native --debug --emit-hasm -o build/factorial
```

संकलक पहले `build/factorial.hasm` लिखता है और फिर `build/factorial` बनाता है।
Windows पर `-o build/factorial.exe` दें। असेंबली फ़ाइल का नाम वही रहेगा।
`-o` के बिना फ़ाइल सामान्य आउटपुट के साथ बनेगी। उसी नाम की पुरानी असेंबली
फ़ाइल बदल दी जाएगी।

संकलक UTF-8 फ़ाइल का शीर्षक, निर्देश, रजिस्टर, लेबल और टिप्पणियाँ सीधे
देवनागरी में लिखता है। क्रमगुणित का फलन `फलन०:` से और उसका दोहराव
`.खंड२_१:` से शुरू होता है। `सच्चिह्न-गुणा` खोजने पर गुणा करने वाला
निर्देश मिलेगा। `--debug` से मूल प्रोग्राम की पंक्तियों की जानकारी भी रहती है।
बिना इस विकल्प के LLVM कुछ गणनाएँ संकलन के समय ही कर सकता है।

हिंदी सूची और प्रोग्राम की ऑब्जेक्ट फ़ाइल एक ही असेंबली से बनती हैं। `;@` से
शुरू होने वाली पंक्तियों में असेंबलर के निर्देश और डेटा हैं। उदाहरण के लिए
`;@ .कोड` कोड का खंड शुरू करता है। साधारण टिप्पणियाँ `;` से शुरू होती हैं।
जिस नाम का हिंदी रूप उपलब्ध नहीं है, उसके मूल अक्षरों की संख्याएँ `चिह्न{…}`
में देवनागरी अंकों से लिखी जाती हैं। उद्धरण चिह्नों के भीतर `\{…}` इसी तरह
मूल अक्षरों को सुरक्षित रखता है। अलग से संकलित
रनटाइम और लाइब्रेरी का कोड बाद में जुड़ता है। अंतिम प्रोग्राम के निर्देश देखने
के लिए [Hi-Assembly का डिसअसेंबलर](https://github.com/bhashitva/Hi-Assembly-x86-64)
इस्तेमाल कर सकते हैं।

## कमांड लाइन तर्क

`फलन मुख्य(तर्क: पाठ[]) -> शून्य` में तर्क क्रम से मिलते हैं। अनुक्रमण शून्य से शुरू होता है। निष्पादन योग्य फ़ाइल, JAR या DLL का नाम शामिल नहीं होता। खाली पाठ सुरक्षित रहते हैं; तर्क न मिलने पर सरणी खाली होती है। असमकालिक (async) `असमकालिक फलन मुख्य` में भी यह मापदंड मान्य है। बिना तर्क वाले प्रवेश बिंदु के लिए `फलन मुख्य() -> शून्य` रखें।

```bhash
फलन मुख्य(तर्क: पाठ[]) -> शून्य {
    प्रत्येक (तर्क में तर्कांश: पाठ) {
        लिखो(तर्कांश);
    }
}
```

उदाहरण `args.bhash` में सहेजें। `--` से पहले संकलक विकल्प और उसके बाद प्रोग्राम तर्क दें। रिक्त स्थान वाला तर्क उद्धरण में रखें।

```sh
java -jar bhash-compiler.jar run args.bhash --target jvm -- input.txt 'two words'
java -jar bhash-compiler.jar compile args.bhash --target jvm -o args.jar
java -jar args.jar input.txt 'two words'
```

दोनों निष्पादन अलग पंक्तियों पर `input.txt` और `two words` छापते हैं। .NET में `dotnet path/to/BhashProgram.dll` के बाद तर्क दें; नेटिव में निष्पादन योग्य फ़ाइल के बाद। अकेला `--bhash-license` अथवा `--bhash-build-info` नेटिव आरंभक के आरक्षित विकल्प हैं। Playground और Jupyter खाली सरणी देते हैं। Windows में `java.exe` अपने सक्रिय कोड पृष्ठ से बाहर के अक्षर भाष तक पहुँचने से पहले बदल सकता है; सीधे आरंभ किए गए .NET और नेटिव निर्माण Windows की यूनिकोड कमांड लाइन स्वीकार करते हैं।

<a id="package-workflow"></a>

## संकुल कार्यप्रवाह

वर्तमान संकलक में `package search/info/add/update/pack/publish` उपलब्ध हैं। [संकुल वितरण मार्गदर्शिका](package-distribution.md) देखें। प्रकाशन स्थानीय सूची और वितरण फ़ाइलें बनाता है; उन्हें सार्वजनिक होस्ट पर चढ़ाना अलग चरण है।
