# प्रबंधित नेटिव टूलचेन (Managed native toolchain)

[English edition](managed-native-toolchain.en.md)

Windows 10+ x64 के managed SDK, setup और distribution के लिए [Windows native support](native-windows.md) देखें। नीचे के sysroot/glibc विवरण Linux SDK के लिए हैं।

यह आरंभिक चरण VS Code में मूल-मशीन समर्थन जोड़ने की तैयारी था; उस चरण में एक्सटेंशन UI नहीं बदला। बाद का एक्सटेंशन वितरण नीचे दर्ज है। Compiler के `compile --target native`, `run --target native`, `native doctor`, `native inspect` और `native package` एक user-local managed installation खोज सकते हैं।

## आवश्यकता और दायरा (Requirements and scope)

Managed bundle के लिए **Linux x86-64, host glibc 2.35+ और Java 17+** चाहिए। Windows पर VS Code/terminal को Ubuntu 22.04+ WSL workspace में चलाएँ। LLVM, GCC, binutils, C development headers या administrator/root access उपभोक्ता मशीन पर आवश्यक नहीं हैं। Java अभी Bhash compiler/language server के लिए आवश्यक है; बने हुए executable को Java/LLVM की जरूरत नहीं होती। यह bundle Linux के लिए है। [Windows x64](native-windows.md) और [macOS Apple Silicon](native-macos.md) के अलग managed SDK हैं; macOS पर Apple Command Line Tools भी चाहिए। Linux ARM और musl अभी समर्थित नहीं हैं। पुराने glibc वाले Linux पर compatible system toolchain विकल्प बना रहता है।

Bundle में matching LLVM 18 clang/opt, LLD linker, llvm-readelf, इन tools की private runtime संहिताएँ, Clang resource files तथा glibc/GCC/Linux headers और startup/link संहिताएँ का sysroot है। केवल LLVM संहिताएँ देना पर्याप्त नहीं होता। Tools की private संहिताएँ `LD_LIBRARY_PATH` में केवल उनके child process के लिए लगती हैं; generated application में LLVM dependency नहीं जुड़ती। Managed clang system include/संहिता override variables साफ करके अपने sysroot का प्रयोग करता है।

## स्थापना (Installation)

इस milestone का परीक्षण किया हुआ bundle और matching sources **Bhash managed native toolchain** CI artifact में बनते हैं। उस आरंभिक चरण का CI आर्टिफ़ैक्ट स्वतः सार्वजनिक टूलचेन प्रकाशन/सूची नहीं था। नीचे दर्ज बाद का स्थायी SDK और एक्सटेंशन वितरण उसी संस्थापक को स्थिर प्रकाशित URL और पिन किया सार देता है। CI artifact download करने के बाद compiler JAR, binary ZIP और उसकी `.sha256` file मिलेंगे। SHA-256 को trusted release/build output से मिलाएँ।

```sh
java -jar bhash-compiler.jar native toolchain install \
  --archive bhash-linux-x86_64-llvm18-v1-jammy.zip --sha256 <trusted-64-digit-sha256>
java -jar bhash-compiler.jar native toolchain status --json
java -jar bhash-compiler.jar native toolchain verify
java -jar bhash-compiler.jar native doctor --json
java -jar bhash-compiler.jar compile hello.bhash --target native -o hello
java -jar bhash-compiler.jar run hello.bhash --target native
```

Hosted release asset होने पर:

```sh
java -jar bhash-compiler.jar native toolchain install \
  --url https://your-publisher.example/releases/toolchain.zip --sha256 <trusted-64-digit-sha256>
```

यह illustrative URL है, available Bhash download endpoint नहीं। Installer HTTPS redirects को अधिकतम पाँच बार follow करता है; HTTP downgrade, credentials और fragments स्वीकार नहीं करता। TLS certificate verification चालू रहती है। Download size/time और ZIP extraction limits लागू होते हैं। Offline installation के लिए `--archive` है। स्थापित होने के बाद build/run/package कोई toolchain download नहीं करते।

## Cache और चयन (Cache and selection)

Default cache `$XDG_CACHE_HOME/bhash/toolchains` या `~/.cache/bhash/toolchains` है। `BHASH_TOOLCHAIN_HOME` से absolute private cache directory चुन सकते हैं। Extension भविष्य में अपने storage directory का path दे सकेगा। यह setting system directories में packages स्थापित नहीं करती।

| विकल्प | व्यवहार |
| --- | --- |
| `BHASH_NATIVE_TOOLCHAIN=auto` (default) | Installed managed toolchain, अन्यथा system tools। |
| `BHASH_NATIVE_TOOLCHAIN=managed` | Managed installation जरूरी; अनुपस्थित/corrupt installation पर स्पष्ट error। |
| `BHASH_NATIVE_TOOLCHAIN=system` | पहले वाला system clang-18/opt-18 workflow। |
| `BHASH_CLANG`, `BHASH_LLVM_OPT`, `BHASH_READELF` | Explicit overrides auto mode में system selection चुनते हैं; managed mode में ambiguity error मिलता है। |

Corrupt managed installation पर auto mode silently system tools पर नहीं जाता। `native toolchain verify` पूरी file inventory/hash/permissions जाँचता है। Doctor tools के versions/target और वास्तविक C17 compilation/linking जाँचता है। हर ordinary build में पूरी बड़ी SDK को फिर hash नहीं किया जाता; manifest receipt और actual tool versions जाँचे जाते हैं। Cache user-owned होना चाहिए; checksums publisher signatures या दूसरे local users के विरुद्ध security boundary नहीं हैं।

## अखंडता और recovery (Integrity and recovery)

Installer archive SHA-256 जाँचने के बाद एक temporary directory में files निकालता है। Absolute paths, traversal, reserved/duplicate files, missing/extra files, wrong targets और mismatched file hashes अस्वीकार होते हैं। ZIP symlinks बनाए नहीं जाते। सभी files verify होने पर candidate toolchain का doctor चलता है। उसके सफल होने के बाद एक नया installation directory और atomic `active.json` replacement इस्तेमाल होता है।

Failed download, extraction या doctor पुराना active pointer नहीं बदलते। उसी trusted archive को फिर install करके corrupt cache से recovery कर सकते हैं। पुराने installation directories रखे जाते हैं ताकि चल रही builds प्रभावित न हों; इस milestone में automatic garbage collection/uninstall नहीं है। Unused directories तभी हटाएँ जब कोई build उन्हें इस्तेमाल न कर रही हो।

`BH9110` installation/cache/integrity errors का code है। `BH9111` managed tools के लिए बहुत पुराने host glibc का code है। LLVM/system setup के existing `BH9101`–`BH9108` diagnostics भी लागू हैं।

## Bundle निर्माण और licenses (Building and redistribution)

```sh
docker build -f scripts/native-toolchain.Dockerfile -t bhash-toolchain-builder .
mkdir -p target/managed-toolchain
docker run --rm -v "$PWD/target/managed-toolchain:/out" bhash-toolchain-builder
```

Builder Ubuntu package snapshot `20261001T000000Z` पर dependencies resolve करता है, package/source versions दर्ज करता है और हर copied file का hash रखता है। LLVM patch versions clang/opt में match होने चाहिए। ZIP ordering, permissions metadata और timestamps स्थिर हैं; builder समान payload दो बार archive करके hashes compare करता है। यह पूरा Docker image byte-for-byte reproducible होने का दावा नहीं है। Bundle byte identity verified artifact SHA से pin होती है।

Binary ZIP के साथ **matching `-sources.zip`** और checksum files बनते हैं। Source archive में bundled third-party package versions के corresponding upstream/Ubuntu sources आते हैं। `licenses/`, `packages.json` और `sources.json` notices और source archive digest रखते हैं। Public release/extension distribution में दोनों archives और notices साथ उपलब्ध रखें; Bhash का Apache license third-party licenses को replace नहीं करता। Source archive install/runtime के लिए नहीं चाहिए। CI artifacts अस्थायी हैं; production extension delivery से पहले permanent release assets प्रकाशित करना जरूरी है।

## Clean-machine सत्यापन (Clean-machine validation)

CI consumer Ubuntu image में केवल Java runtime स्थापित करता है, root से अलग user चलता है और container network disabled रहता है। Test पहले system clang/opt/GCC/ld/readelf और C headers/development packages की अनुपस्थिति assert करता है। फिर archive install करके native build/run/package, inspection, real text/objects/generics/records/JSON/bytes/files/math/exceptions programs तथा forced-GC cleanup जाँचता है। अलग cache path पर debug executable के identical bytes और failed installation के बाद पुराने active pointer का बने रहना भी जाँचा जाता है।

Executable वितरण की जानकारी [native releases](native-releases.md) में है।

<a id="permanent-sdk-distribution-and-vs-code"></a>

## स्थायी SDK वितरण और VS Code (Permanent SDK Distribution and VS Code)

जाँचा हुआ Linux SDK [native-sdk-1.1.0](https://github.com/bhashitva/bhash/releases/tag/native-sdk-1.1.0) के रूप में प्रकाशित है। बाइनरी संग्रह का SHA-256 `52e8a1c7bd1b71082c0c9d7364776a53f5d7a3b8b87d6501f1cf0894ed09e844` है। संगत स्रोत संग्रह का SHA-256 `5b6c13538b4748b21182ec71d2165a1fcac089370efa987f56295d37991d8627` है। दोनों संग्रह और साथ की checksum फ़ाइलें Release assets हैं; साधारण भंडार फ़ाइलों में निर्माण स्क्रिप्ट, सूचनाएँ और विश्वसनीय एक्सटेंशन सूची है। बाइनरी और संगत स्रोत साथ रखें; प्रकाशित SDK संस्करण न बदलें। बाइनरी संग्रह GitHub की साधारण 100 MiB फ़ाइल सीमा से बड़ा है और स्रोत उससे भी बड़े हैं, इसलिए ये डाउनलोड Releases में आते हैं, Git इतिहास में नहीं। VPS होस्टिंग आवश्यक नहीं है।

VS Code एक्सटेंशन 0.5.2 Linux x86-64/glibc 2.35+ एक्सटेंशन होस्ट पर मूल-मशीन निर्माण/निष्पादन और स्वतः स्थापना देता है, WSL Ubuntu 22.04+ सहित। यह उसी सत्यापित, परमाण्विक CLI संस्थापक को स्थापना सौंपता है और उसका कैश साझा करता है। कार्य निर्धारण और कार्यक्षेत्र खोलने से औज़ार डाउनलोड नहीं होते। संकलन में Java 17+ आवश्यक रहता है; अनुप्रयोग Java या LLVM के बिना चलते हैं। [एक्सटेंशन मार्गदर्शिका](../editors/vscode/README-hi.md#native-on-windows-linux-and-wsl) देखें।

पिन किया प्रकाशन कार्यप्रवाह सफल SDK निर्माण का निष्पादन और अपेक्षित हैश दर्ज करता है। नए SDK प्रकाशन के लिए जाँचे आर्टिफ़ैक्ट का उद्गम, हैश और टैग एक्सटेंशन सूची के साथ बदलें। प्रकाशन मौजूदा assets बदलने से इनकार करता है। CI भेजे गए लॉन्चर को कम अधिकार वाले केवल Java/Node Linux कंटेनर में जाँचता है: पहले स्थायी HTTPS asset से स्थापना, फिर नेटवर्क बंद करके निर्माण/निष्पादन। Linux VS Code होस्ट समूह वास्तविक निर्धारित Native कार्य और उससे बना निष्पादनयोग्य भी चलाता है। WSL उसी Linux कार्यक्षेत्र एक्सटेंशन का उपयोग करता है; ये CI जाँच Windows WSL वितरण आरंभ करने का दावा नहीं करतीं।

<a id="ubuntu-2204--wsl-compatibility"></a>

## Ubuntu 22.04 और WSL संगतता (Ubuntu 22.04 / WSL Compatibility)

प्रतिस्थापन SDK Ubuntu 22.04 (Jammy), glibc 2.35 और पिन किए Ubuntu snapshot के GCC 11 headers/startup फ़ाइलों से बनता है। LLVM 18.1.8 आधिकारिक LLVM Jammy भंडार से आता है; पूरे Debian पैकेज संस्करण (epoch सहित) को पिन किया जाता है और प्रकाशित LLVM हस्ताक्षर-कुंजी फ़िंगरप्रिंट से भंडार हस्ताक्षर सत्यापित होता है। पैकेजिंग से पहले `libexec/` और `lib/` के प्रत्येक होस्ट ELF में 2.35 से ऊपर के GLIBC symbol versions की जाँच होती है।

टूलचेन प्रारूप ID `bhash-linux-x86_64-llvm18-v1` रहता है; यह संगत विन्यास और LLVM मुख्य संस्करण बताता है, संग्रह की सामग्री नहीं। नए प्रकाशन के अलग `-jammy.zip` / `-jammy-sources.zip` asset नाम और नया संग्रह हैश है। मौजूदा कैश स्थापना उसी परमाण्विक, checksum-पिन संस्थापक से बदलती है। मूल SDK 1.0.0 संग्रह उपलब्ध रहते हैं और अब भी glibc 2.39 चाहते हैं। एक्सटेंशन की प्रारंभिक जाँच बदल देने से वे मूल बाइनरी पुराने होस्ट पर संगत नहीं हो जाते।

स्वच्छ उपभोक्ता और एक्सटेंशन CI Ubuntu 22.04 तथा 24.04, दोनों जाँचते हैं। स्रोत संग्रह नए पेलोड के लिए दर्ज ठीक वही LLVM और Ubuntu स्रोत रखते हैं। होस्ट अपना glibc/loader उपयोग करता है; SDK सिस्टम संहिताएँ प्रतिस्थापित या उन्नत नहीं करता।

LLVM Jammy पैकेज पूर्वनिर्धारित रूप से DWARF निर्माता स्ट्रिंग में संकलक आदेश-पंक्तियाँ दर्ज करता है। प्रबंधित clang आवरण आदेश-पंक्ति रिकॉर्डिंग बंद करता है, स्रोत/पंक्ति दोषान्वेषण सूचना और पथ-उपसर्ग मानचित्रण बचाते हुए। इससे स्थान बदलने के बाद निजी SDK कैश पथ और अस्थायी निर्माण निर्देशिकाएँ निष्पादनयोग्य बाइट नहीं बदलतीं। CI ASCII कैश और रिक्त स्थान तथा हिन्दी वर्ण वाले कैश के पूरे दोषान्वेषण निष्पादनयोग्य मिलाता है।
