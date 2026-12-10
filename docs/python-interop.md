# JVM, CLR, नेटिव और ब्राउज़र में पाइथन

[English](python-interop.en.md)

[पाइथन बंधन और वस्तुएँ](python-bindings.md)

ब्राउज़र में स्थानीय Python के बिना [Pyodide निष्पादन](python-wrappers.md#browser-execution) उपयोग करें।

[एक्सेल पत्रक का सारांश](python-excel.md) · [Matplotlib आलेख](python-plot.md)

JVM, CLR या नेटिव लक्ष्य के साथ [परियोजना परिवेश](#project-python-environments) चुनें,
या `BHASH_PYTHON` में विश्वसनीय CPython 3.10 या नए संस्करण की निष्पादन योग्य
फ़ाइल का पूरा पथ दें। डेस्कटॉप पर पहले पाइथन उपयोग के समय भाष एक अलग CPython
कार्यकर्ता शुरू करता है। अगली कॉल उसी प्रक्रिया में जाती हैं।

ब्राउज़र में पाइथन रनटाइम लोड होने के समय, भाष के कथन चलने से पहले तैयार होता है।
पाइथन न उपयोग करने वाले क्रमानुदेशों को पाइथन की आवश्यकता नहीं है।

वर्तमान सहायक से अपने चुने अलग वातावरण के लिए
`python scripts/setup_python_interop.py target/bhash-python` चलाएँ।
NumPy के तय संस्करण के लिए `--numpy` जोड़ें। स्क्रिप्ट से मिले पूरे पथ
को `BHASH_PYTHON` में रखें। उदाहरण को `bhash run उदाहरण.bhash --target jvm` या `--target clr` से चलाएँ।
CLR संकलन के लिए [.NET 10 SDK](clr-target-hi.md) चाहिए।

<a id="project-python-environments"></a>

## परियोजना के पाइथन परिवेश और निर्भरताएँ

भाष 0.32.0 में `bhash.project` की पाइथन आवश्यकताएँ और `python setup` तथा
`python doctor` आदेश उपलब्ध हैं।
[प्रकाशित संकलक JAR](https://github.com/bhashitva/bhash/releases/tag/bhash-0.32.0)
और पूरा JDK 17+ लें। नीचे के आदेश भंडार के checkout के मूल से चलते हैं;
वहाँ `bhash-compiler-0.32.0.jar` रखें। संकलक बनाना आवश्यक नहीं है।
स्रोत से बने संकलक के लिए उसकी जगह `target/bhash-compiler-0.1.0-SNAPSHOT.jar` दें।
[आव्यूह उदाहरण](../examples/python-matrices/bhash.project) की घोषणा:

```properties
name=python-matrix-multiplication
sources=src
python.version=3.11
python.package.numpy=2.2.6
python.browser.package.numpy=2.2.5
```

`python.version` CPython का मुख्य/लघु संस्करण (3.10 या नया) तय करता है,
patch संस्करण नहीं। `python.package.<distribution>` स्थापित वितरण का ठीक
संस्करण तय करता है। नाम में बड़े/छोटे अक्षर और `.`, `_`, `-` की शृंखलाएँ समान
हैं। दोहराए नाम, अज्ञात कुंजियाँ, URL, extras और संस्करण सीमाएँ अस्वीकृत हैं।
हर लक्ष्य में अधिकतम 64 आवश्यकताएँ हैं। release, prerelease, post और development
संस्करण स्वीकार हैं; local/epoch संस्करण नहीं। स्रोत पुस्तकालयों की आवश्यकताएँ
मिलती हैं; व्याख्याकार या संकुल के विरोधी संस्करण पर त्रुटि आती है।
समर्थित संस्करणों में अंक के शुरू के शून्य और suffix के बड़े/छोटे अक्षर
सामान्य किए जाते हैं; `25`, `25.0` और `25.0.0` installer की तरह समान हैं।
Prerelease, post और development संस्करण अंतिम release से अलग रहते हैं।
परियोजना की भाष स्रोत-संकुल lock पहले से हो तो घोषणा बदलने पर वर्तमान स्पष्ट
`deps lock` कार्यप्रवाह भी चलाएँ।

पहले स्पष्ट रूप से setup, फिर doctor चलाएँ। व्याख्याकार के उदाहरण पथ को
विश्वसनीय CPython के पूरे पथ से बदलें (Windows पर जैसे `C:\Python311\python.exe`)।
`--python` न देने पर setup पहले `BHASH_PYTHON`, फिर Windows पर `python` या
Unix पर `python3` लेता है। वह मूल व्याख्याकार में स्थापना नहीं करता; परियोजना
के भीतर `.bhash/python` बनाता या पुनः उपयोग करता है।

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --python /absolute/path/to/python3.11
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target jvm --json
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target clr
java -jar bhash-compiler-0.32.0.jar run examples/python-matrices --target jvm
java -jar bhash-compiler-0.32.0.jar run examples/python-matrices --target clr
```

JVM, CLR और नेटिव यही परिवेश साझा करते हैं। Setup केवल **wheel** स्थापित करता है,
निर्भरता के संस्करण नहीं खोजता: अन्य वितरण चाहिए तो पूरा तय निर्भरता समूह
घोषित करें। `pip check` गायब या असंगत परोक्ष निर्भरताएँ पहचानता है। स्रोत build
या घोषणा के lifecycle आदेश नहीं चलते। स्थापना केवल setup से होती है; संकलन
और doctor संकुल स्थापित या डाउनलोड नहीं करते। Doctor व्याख्याकार/संस्करण,
घोषित संकुल, setup की स्थिति और सभी स्थापित निर्भरताओं का स्वास्थ्य जाँचता है,
भले कोई संकुल घोषित न हो। चुने डेस्कटॉप व्याख्याकार में doctor के लिए pip चाहिए।
`--json` मशीन-पठनीय सफलता रिपोर्ट देता है; त्रुटि का निकास कोड 2 है।

ऑफ़लाइन setup में हर घोषित वितरण के संगत wheel दें:

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --python /absolute/path/to/python3.11 --offline --wheelhouse /absolute/path/to/wheels
```

बार-बार setup भाष के अपने परिवेश में घोषित संस्करण लागू करता है। वह किसी
अन्य के परिवेश में बदलाव से मना करता है। स्थापना विफल होने पर setup अधूरा
चिह्नित होता है; घोषणा/wheel सुधारकर फिर चलाएँ। पुनः setup CPython के
`ensurepip` से गायब pip सुधारता है। प्रचालन तंत्र में venv/ensurepip न हो तो
वह घटक स्थापित करके फिर चलाएँ। व्याख्याकार की जाँच विफल होने पर भी मौजूदा
प्रबंधित परिवेश अधूरा चिह्नित होता है। Python का लघु संस्करण बदलने
के लिए पुराना `.bhash/python` दूसरी जगह रखकर नया परिवेश बनाएँ। अघोषित स्थापित
संकुल हटाए नहीं जाते। Pins संस्करण तय करते हैं, हर प्रचालन तंत्र में समान
wheel बाइट नहीं; यह सामान्य pip resolver या सभी मंचों की hash lock नहीं है।

पाइथन उपयोग करने वाले JVM/CLR/नेटिव आउटपुट मिली आवश्यकताएँ रखते हैं, विकास मशीन के
व्याख्याकार का पूरा पथ नहीं। पहले पाइथन आह्वान पर वे क्रमानुदेश की पाइथन
संहिता से पहले CPython और संकुल विवरण जाँचते हैं। गैर-खाली `BHASH_PYTHON`
परिवेश खोज पर प्राथमिकता रखता है, पर वही आवश्यकताएँ उस पर भी जाँची जाती हैं।
अन्यथा आउटपुट अपने और ऊपर के फ़ोल्डर में `.bhash/python` खोजता है और निकटतम
`bhash.project` पर रुकता है। भीतर की परियोजना ऊपर की परियोजना का परिवेश नहीं
लेती। `bhash run` अस्थायी आउटपुट के लिए भी स्रोत परियोजना का परिवेश लेता है।
खोज shell के वर्तमान फ़ोल्डर पर निर्भर नहीं है। परियोजना के बाहर परिनियोजन
में `BHASH_PYTHON` दें; venv कॉपी करने के बजाय गंतव्य पर फिर बनाएँ।

बिना इन कुंजियों वाली परियोजना और एकल फ़ाइल में पुराना `BHASH_PYTHON` व्यवहार
रहता है। पाइथन न लेने वाले क्रमानुदेश को व्याख्याकार नहीं चाहिए। Jupyter
कोष्ठ kernel में स्पष्ट चुना `BHASH_PYTHON` लेते हैं; परियोजना स्वयं नहीं चुनते।

### ब्राउज़र/Pyodide संकुल

```sh
java -jar bhash-compiler-0.32.0.jar python setup examples/python-matrices --target wasm-browser --offline
java -jar bhash-compiler-0.32.0.jar python doctor examples/python-matrices --target wasm-browser --json
java -jar bhash-compiler-0.32.0.jar compile examples/python-matrices --target wasm-browser -o target/python-matrices-web
```

ब्राउज़र setup को स्थानीय Python या नेटवर्क नहीं चाहिए। वह संलग्न
[Pyodide 0.29.3 सूची](../src/main/resources/dev/bhash/python/pyodide-packages.json)
जाँचकर `.bhash/python-browser.json` लिखता है; doctor बिना लिखे उसे जाँचता है।
ब्राउज़र संकलन setup की रसीद के बिना भी आवश्यकताएँ ऑफ़लाइन जाँचता है। स्पष्ट
`python.browser.package.<name>` न हो तो डेस्कटॉप के संस्करण लिए जाते हैं। जैसे
डेस्कटॉप NumPy 2.2.6 को रनटाइम के 2.2.5 से स्पष्ट बदला गया है। डेस्कटॉप Python
का लघु संस्करण Pyodide के अलग तय CPython रनटाइम को सीमित नहीं करता।

इस चरण में केवल उस सूची के संकुल, उन्हीं ठीक संस्करणों पर समर्थित हैं।
डेस्कटॉप wheel, मनमाने PyPI डाउनलोड और अपने ब्राउज़र wheel URL अस्वीकृत हैं।
Pyodide पहले Run पर अपना तय निर्भरता समूह लोड करता है और भाष का कोई कथन
चलने से पहले वितरण संस्करण जाँचता है। सामान्य ब्राउज़र डाउनलोड को तय CDN
तक पहुँच चाहिए; browser setup wheel पहले से कैश या ऑफ़लाइन ब्राउज़र रनटाइम
नहीं बनाता। वर्तमान NumPy पूर्वलोड बना रहता है। यह standalone और prebuilt
ब्राउज़र होस्ट से परियोजना संकलन पर लागू है। केवल संहिता लेने वाला hosted
Playground अपना NumPy पूर्वनिर्धारण रखता है; वह `bhash.project` नहीं लेता।

<a id="built-in-statistics"></a>

## मानक सांख्यिकी

| हिन्दी API | पाइथन फलन | अर्थ |
| --- | --- | --- |
| `सांख्यिकी.माध्य` | `statistics.mean` | अंकगणितीय माध्य |
| `सांख्यिकी.माध्यिका` | `statistics.median` | माध्यिका |
| `सांख्यिकी.मानकविचलन` | `statistics.stdev` | नमूने का मानक विचलन |
| `सांख्यिकी.अंकगणितीयमाध्य` | `numpy.mean` | NumPy से अंकगणितीय माध्य |
| `सांख्यिकी.प्रसरण` | `numpy.var` | समष्टि प्रसरण |

```bhash
आयात मानक.सांख्यिकी;
फलन मुख्य() -> शून्य {
    स्थिर नमूना: सूची<दशमलव> = नया सूची<दशमलव>{१.०, २.०, ६.०};
    लिखो(सांख्यिकी.माध्य(नमूना));
    लिखो(सांख्यिकी.माध्यिका(नमूना));
}
```

नमूने का मानक विचलन `सांख्यिकी.मानकविचलन` से मिलता है। NumPy से
अंकगणितीय माध्य और समष्टि प्रसरण निकालने के लिए ये फलन उपयोग करें।

```bhash
आयात मानक.सांख्यिकी;
फलन मुख्य() -> शून्य {
    स्थिर नमूना: सूची<दशमलव> = नया सूची<दशमलव>{१.०, २.०, ६.०};
    लिखो(सांख्यिकी.अंकगणितीयमाध्य(नमूना));
    लिखो(सांख्यिकी.प्रसरण(नमूना));
}
```

मूल अंग्रेज़ी नाम से फलन बुलाने के लिए मॉड्यूल और फलन का नाम दें।
तर्क JSON सूची के पाठ में दें। प्राप्त मान भी JSON पाठ होता है।

सामान्य हस्ताक्षर `पाइथन.आह्वान(module, function, arguments)` है; स्थितिक तर्क (Positional arguments) JSON सरणी के पाठ में दें। उदाहरण के लिए `पाइथन.आह्वान("math", "sqrt", "[9]")` से पाठ `3.0` मिलता है।

```bhash
आयात मानक.पाइथन;
फलन मुख्य() -> शून्य {
    लिखो(पाइथन.आह्वान("math", "sqrt", "[9]"));
}
```

```bhash
आयात मानक.पाइथन;
फलन मुख्य() -> शून्य {
    लिखो(पाइथन.आह्वान("statistics", "median", "[[1, 2, 6]]"));
}
```

पाइथन को उसी उपयोगकर्ता की फ़ाइल और नेटवर्क अनुमतियाँ मिलती हैं। इस
सुविधा में केवल विश्वसनीय प्रोग्राम और पैकेज चलाएँ। एक आह्वान को अधिकतम
३० सेकंड मिलते हैं। समय सीमा पार होने पर प्रक्रिया बंद हो जाती है। नया
सत्र खोलने के लिए प्रोग्राम फिर से चलाएँ।

## निष्पादन प्रतिमान (Execution model)

कार्यकर्ता पृथक पाइथन आरंभ और संस्करणयुक्त, एक मेगाबाइट की सीमा वाले UTF-8 अनुरोध/उत्तर प्रोटोकॉल का उपयोग करता है। संहिता का कंसोल आउटपुट छोड़ दिया जाता है। समयसीमा या बाधित आह्वान कार्यकर्ता और सत्र समाप्त करता है। Java समाकलन सक्रिय अनुरोध निरस्त करने हेतु सत्र बंद कर सकता है। Java बंधन API सीमित संख्यात्मक सूचियाँ, JSON मान और कार्यकर्ता-स्वामित्व वाले वस्तु हैंडल स्वीकार करता है। हैंडल सत्र के भीतर रहते हैं और स्पष्ट रूप से बंद हो सकते हैं; भाष का JSON आह्वान केवल JSON में निरूपित होने वाले मान उजागर करता है। सांख्यिकी फलन `सूची<दशमलव>` लेते हैं और `दशमलव` लौटाते हैं; पाइथन त्रुटि या असीमित संख्यात्मक परिणाम भाष अपवाद देते हैं। निश्चित NumPy wheel के लिए CI में CPython 3.11 है।

<a id="native-execution"></a>

## नेटिव निष्पादनयोग्य फ़ाइलें

संकलक 0.33.0 लें या इस चेकआउट से बनाएँ और Linux x64, Windows x64 या Apple Silicon macOS पर
`--target native` के साथ पाइथन चलाएँ। निश्चित wheel वाली परियोजना के setup और
doctor आदेश JVM और CLR का साझा परिवेश चुनते हैं। अपने तंत्र में स्थापित CPython
का वास्तविक पूरा पथ दें।

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar python setup examples/python-matrices --target native --python /absolute/path/to/python3.11
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar python doctor examples/python-matrices --target native
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/python-matrices --target native
```

नेटिव संकलन CPython कार्यकर्ता को निष्पादनयोग्य फ़ाइल में रखता है। रनटाइम
`BHASH_PYTHON` का पूरा पथ लेता है या तैयार परियोजना परिवेश ढूँढ़ता है। परियोजना से
बाहर रखी फ़ाइल चलाते समय `BHASH_PYTHON_PROJECT` में परियोजना निर्देशिका का पूरा पथ
दें। अस्थायी निर्माण के लिए भाष का `run` आदेश यह पथ स्वतः देता है। पाइथन आह्वान के
लिए CPython और घोषित संकुल चाहिए। बंधन घोषणा और जाँच CPython शुरू नहीं करती; पहला आह्वान कार्यकर्ता
शुरू करता है। हर अनुरोध की सामान्य समय-सीमा 30 सेकंड है। इसे
`BHASH_PYTHON_TIMEOUT_MS` बदलता है। समय-सीमा पार होने पर सत्र और हैंडल बंद हो जाते हैं।

## स्रोत समाकलन (Source integration)

[डेटा विज्ञान की शब्दावली](#data-science-terminology) में आगामी सांख्यिकी और यंत्र अधिगम (Machine learning) बंधनों के नाम हैं।

मानक संहिता सूची वर्तमान समाधानकर्ता और प्रकार जाँचकर्ता को हस्ताक्षर तथा प्रकार देती है। JVM, CLR और नेटिव संकलक पाइथन उपयोग करने वाले प्रोग्राम के साथ अपना अनुकूलक और साझा कार्यकर्ता जोड़ते हैं। प्रकारयुक्त C अंतरसंचालन के अलग घोषणापत्र और लक्ष्य-विशिष्ट नेटिव अनुकूलक हैं।

जुपिटर में प्रकोष्ठ के नीचे PNG दिखाना लागू है; [नोटबुक आलेख](python-plot.md#inline-charts-in-jupyter)
देखें। [प्रकारयुक्त pandas कार्यप्रवाह](python-excel.md#filter-group-and-plot) पत्रक पढ़ता,
संख्यात्मक पंक्तियाँ छाँटता, समूह योग निकालता और आलेख बनाता है; हाथ से JSON लिखना आवश्यक नहीं है।
नामित तर्क, निर्माता, वस्तु विधियाँ और गुण पढ़ना/लिखना
[घोषणात्मक बंधनों](python-bindings.md#keywords-and-objects) से लागू हैं।
अपने-आप बनने वाले प्रकारयुक्त आवरण लागू हैं; प्रकारयुक्त अदिश, पुनरावर्ती संग्रह,
नामित तर्क और वस्तु क्रियाओं के लिए [आवरण मार्गदर्शिका](python-wrappers.md) देखें।
CLR समानता लागू है; वितरण, समय-सीमा और परीक्षण के लिए
[CLR आवरण मार्गदर्शिका](python-wrappers.md#clr-execution) देखें। ब्राउज़र/Pyodide समर्थन होस्ट किए गए Playground और स्थिर ब्राउज़र आउटपुट में
उपलब्ध है; [ब्राउज़र निष्पादन](python-wrappers.md#browser-execution) देखें। शेष चरणों
में Yantra कार्यप्रवाह, अधिक आवरण प्रकार और दो से अधिक आयाम की सरणियाँ
हैं।
भाष 0.32.0 [VS Code पाइथन प्रकल्प कार्यप्रवाह](python-vscode.md) में setup/doctor,
बंडल आवरण जनरेशन/जाँच, निदान और नेविगेशन देता है।
भाष 0.32.0 में JVM, CLR और ब्राउज़र/Pyodide के लिए
[रिक्त-योग्य आवरण मान और पाइथन के पूर्वनिर्धारित मान लेने वाले वैकल्पिक तर्क](python-wrappers.md#nullable-values-and-python-defaults)
जुड़े हैं। इनके लिए 0.32.0 का जनक और संकलक लें।
वर्तमान worker सीमित JSON फ़्रेम उपयोग करता है। भाष 0.32.0 JVM, CLR और
ब्राउज़र/Pyodide में [प्रकारयुक्त एक-आयामी NumPy सरणियाँ](python-wrappers.md#typed-numpy-arrays)
भी देता है, जिनके लिए हर दिशा में अलग 8 MiB प्रतिलिपि वाला बाइनरी स्थानांतरण है।
JSON की 1 MiB सीमा बनी रहती है। [प्रकारयुक्त दो-आयामी आव्यूह](python-wrappers.md#typed-numpy-matrices)
भी int64/float64, वही साझा 8 MiB इनपुट सीमा, अलग परिणाम सीमा, आकार जाँच और
आव्यूह गुणन उदाहरण देते हैं। अधिक आयाम/साझा स्मृति सरणियाँ और होस्ट क्षमताओं
के अधिक सूक्ष्म नियंत्रण अलग कार्यान्वयन चाहते हैं।
भाष 0.32.0 [नामित अभिलेख आवरण](python-wrappers.md#named-records) भी देता है:
भाष अभिलेख शब्दकोश इनपुट बनते हैं तथा शब्दकोश/dataclass परिणाम जाँचे हुए
अभिलेख बनते हैं। JVM, CLR और browser/Pyodide पर समान व्यवहार है।
[प्रकारयुक्त टपल, नामित टपल और परिगणना मानचित्रण](python-wrappers.md#typed-tuples-and-enums)
भी इन लक्ष्यों पर भीतर के और रिक्त-योग्य मान देते हैं। टपल लंबाई/तत्व प्रकार,
नामित टपल का वास्तविक वर्ग और स्पष्ट परिगणना सदस्य रनटाइम पर जाँचे जाते हैं।

`BHASH_TEST_PYTHON` में व्याख्याकार का पथ देकर `mvn "-Dtest=PythonSessionTest,PythonObjectInteropTest,PythonTypedWrapperTest,ClrPythonTypedWrapperTest,ClrPythonInteropTest" test` चलाएँ। CLR परीक्षण के लिए .NET 10 SDK चाहिए; `BHASH_REQUIRE_CLR=true` देने पर SDK न होने से परीक्षण चुपचाप नहीं छूटते। NumPy परीक्षण के लिए `BHASH_TEST_NUMPY=1` और वैकल्पिक pandas वस्तु कार्यप्रवाह के लिए `BHASH_TEST_PANDAS=1` दें।

शब्दावली के लिए [NCERT की सांख्यिकी अभ्यास सामग्री](https://ncert.nic.in/pdf/publication/exemplarproblem/classXI/mathematics%28hindi%29/khep215.pdf)
और [CSTT की गणित शब्दावली](https://www.cstt.education.gov.in/sites/default/files/learners-glossary-mathematics-eng-hindi.pdf#page=84) देखें।

<a id="data-science-terminology"></a>

## डेटा विज्ञान की शब्दावली

आगामी सांख्यिकी और मशीन लर्निंग संहिताओं में ये नाम उपयोग करें।

| English | हिन्दी |
| --- | --- |
| Regression | समाश्रयण |
| Model | निदर्श |
| Prediction | प्रागुक्ति |
| Clustering | गुच्छन |
