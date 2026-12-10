# सभी उदाहरणों का निर्माण

[English](building-examples.md)

रिपॉज़िटरी की जड़ से पहले संकलक बनाएँ, फिर उदाहरण संकलित करें:

```sh
mvn clean package -DskipTests
python scripts/build_examples.py
```

स्क्रिप्ट `examples/` में हर `.bhash` फ़ाइल खोजती है। `bhash.project` वाली निर्देशिका एक संकलन इकाई (compilation unit) है; उसके स्रोत साथ बनते हैं, सहायक वर्ग अलग से नहीं। `packages/core` और `packages/greetings` जैसे संहिता संकुल अनुप्रयोग निर्भरताएँ हैं और उनका स्वतंत्र निष्पादन योग्य आउटपुट नहीं है। `packages/app` दोनों को committed तालाबंदी फ़ाइल (lockfile) के अनुसार उपयोग करता है। खोज में निर्भरता कैश और निर्मित निर्देशिकाएँ छूटती हैं।

उदाहरण **संकलित होते हैं, चलाए नहीं जाते**। संवादात्मक उदाहरण कंसोल निवेश की प्रतीक्षा नहीं करते; फ़ाइल लिखने वाले उदाहरण अपनी प्रदर्शन फ़ाइलें नहीं बनाते। पाठ और अभ्यास के अपेक्षित निर्गम की अलग सत्यापन स्क्रिप्ट हैं।

<a id="output-directories"></a>

## आउटपुट निर्देशिकाएँ

```text
target/examples/
  jvm/
    hello.jar
    native/hello.jar
    multi-file.jar
    packages/app.jar
  dotnet/
    hello/BhashProgram.dll
    native/hello/BhashProgram.dll
    multi-file/BhashProgram.dll
    packages/app/BhashProgram.dll
  native/
    hello
    native/hello
    packages/app
  logs/                 # compiler diagnostics, separated by target and example
  build-report.json     # every selected target/unit and its result
```

स्रोत के सापेक्ष पथ सुरक्षित रहते हैं; `examples/hello.bhash` और `examples/native/hello.bhash` के आउटपुट अलग हैं। .NET निर्देशिका में DLL, निष्पादनकाल विन्यास और अनुज्ञप्ति फ़ाइलें हैं। रिपोर्ट का `artifact` पथ `output_root` के सापेक्ष है और `sources` में समूहित परियोजना फ़ाइलें हैं। सफल संकलक निर्गमन के साथ अपेक्षित JAR, DLL या निष्पादन योग्य फ़ाइल भी बननी चाहिए।

```sh
java -jar target/examples/jvm/native/hello.jar
dotnet target/examples/dotnet/native/hello/BhashProgram.dll
./target/examples/native/native/hello
```

<a id="target-availability-and-failures"></a>

## लक्ष्य उपलब्धता और विफलताएँ

JVM के लिए JDK 17+ और .NET के लिए .NET 10 SDK चाहिए। SDK न मिलने या संकलन त्रुटि पर निर्माण विफल है। `JAVA_HOME` और `BHASH_DOTNET` से उपकरण चुन सकते हैं।

नेटिव निर्माण के लिए समर्थित होस्ट और LLVM 18 उपकरण-श्रृंखला (toolchain) चाहिए। वर्तमान समर्थित होस्ट Linux x64, Windows x64 और Apple Silicon macOS हैं। प्रबंधित SDK या उपयुक्त प्रणाली उपकरण चुनें; Linux पर `clang-18`, `opt-18` अथवा `BHASH_CLANG`/`BHASH_LLVM_OPT` उपयोग हो सकते हैं। नेटिव उपकरण न मिलने पर डिफ़ॉल्ट आदेश नेटिव अनुपलब्ध दर्ज कर JVM/.NET निर्माण जारी रखता है। अनिवार्य नेटिव उपलब्धता के लिए:

```sh
python3 scripts/build_examples.py --require-native
```

समर्थित नेटिव होस्ट पर हर अनुप्रयोग बनाने का प्रयास होता है। सामान्य उदाहरण में केवल स्पष्ट `BH9001` नेटिव-प्रोफ़ाइल निदान उसे असमर्थित चिह्नित कर सकता है। वाक्यरचना, अर्थविज्ञान, निर्भरता तालाबंदी और उपकरण/लिंकर समस्याएँ विफलताएँ हैं। `examples/native/` का हर अनुप्रयोग बनना चाहिए। पाइथन उदाहरण CPython के बिना संकलित होते हैं और चलने पर [तैयार पाइथन परिवेश](python-interop.md#native-execution) उपयोग करते हैं।

संकलक अस्थायी परियोजनाएँ `output_root/.tmp` के भीतर बनाता और साफ़ करता है, जिससे निर्माण मध्यवर्ती फ़ाइलें कार्यक्षेत्र में रहती हैं।

रिपोर्ट में `built`, `unsupported`, `unavailable`, `library` और `failed` परिणाम हैं। संकलक लॉग प्रत्येक विफलता समझाते हैं। छोड़े गए या विफल निर्माण पुराने आउटपुट बचाते हैं; पुराने आउटपुट को नया न मानें, नवीनतम रिपोर्ट देखें। `mvn clean` डिफ़ॉल्ट आउटपुट हटाकर स्वच्छ निर्माण तैयार करता है।

<a id="selecting-targets-and-ci"></a>

## लक्ष्य चयन और CI

```sh
python scripts/build_examples.py --target jvm --target clr
python3 scripts/build_examples.py --target native --require-native
python scripts/build_examples.py --output-root target/example-build
```

CLI में `clr` आउटपुट `dotnet` निर्देशिका में जाता है। `--compiler` और `--examples` अन्य संकुलबद्ध संकलक या उदाहरण निर्देशिका चुनते हैं। आउटपुट वृक्ष स्रोत से अलग हो; टकराने वाले नाम अस्वीकार होते हैं।

प्रबंधित CI `smoke_test.py` से JVM/.NET के हर अनुप्रयोग को बनाकर उन्हीं फ़ाइलों पर अपेक्षित निर्गम/अनुज्ञप्ति जाँच चलाता है। नेटिव CI लागू उदाहरण बनाता है, सभी निष्पादन योग्य फ़ाइलों की निर्भरताएँ देखता है और स्वच्छ कंटेनर में निर्गम/GC जाँच रखता है। दोनों कार्य पूरे आउटपुट वृक्ष और रिपोर्ट को GitHub Actions निर्माण फ़ाइलों में चढ़ाते हैं। नेटिव द्विआधारी फ़ाइलें Linux नेटिव कार्य से मिलती हैं।

उदाहरण निर्माण के बाद स्थानीय त्वरित जाँच:

```sh
python scripts/smoke_test.py --skip-example-build
```
