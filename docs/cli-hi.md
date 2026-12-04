# भाष कमांड लाइन संकलक

[English](cli.md)

[स्वतंत्र संकलक डाउनलोड](../DOWNLOADS.md#standalone-compiler) की पहली प्रविष्टि से संकलक (compiler) की JAR फ़ाइल और SHA-256 चेकसम लें। पूरा JDK 17 या नया संस्करण स्थापित करें। `java -version` से जाँचें। JAR में संकलक, मानक संहिता (standard library) और निर्भरताएँ (dependencies) हैं। Maven केवल स्रोत से संकलक बनाने के लिए आवश्यक है।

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

वाक्यरचना (syntax) की त्रुटियाँ जाँचने के लिए `check hello.bhash` और लक्ष्य सूची के लिए `targets` दें। स्रोत फ़ाइल के बजाय परियोजना निर्देशिका या `bhash.project` भी दे सकते हैं। संबंधित उपकरण-श्रृंखला (toolchain) के साथ अन्य लक्ष्य भी उपलब्ध हैं: [.NET](clr-target.md), [नेटिव](managed-native-toolchain.md), [ब्राउज़र WebAssembly](wasm-browser.md)।

<a id="command-line-arguments"></a>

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

वर्तमान संकलक में `package search/info/add/update/pack/publish` उपलब्ध हैं। [संकुल वितरण अभ्यास](../tutorial/package-distribution/README.md) देखें। प्रकाशन स्थानीय सूची और वितरण फ़ाइलें बनाता है; उन्हें सार्वजनिक होस्ट पर चढ़ाना अलग चरण है।
