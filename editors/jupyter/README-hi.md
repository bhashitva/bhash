<a id="bhash-for-jupyter"></a>

# Jupyter के लिए भाष (Bhash for Jupyter)

[English edition](README.md)

पहला भाष कर्नेल अवस्थायुक्त अदिश/पाठ बंधन, नामित फलन, आयात, कथन और अंतिम व्यंजक परिणाम समर्थित करता है। वह स्थानीय JVM worker में भाष चलाता और मानक Jupyter कर्नेल प्रोटोकॉल उपयोग करता है।

<a id="package-distribution--पैकेज-वितरण"></a>

<a id="package-distribution"></a>

## पैकेज वितरण (Package Distribution)

बंडल संकलक टर्मिनल से पैकेज खोज, स्थापना और प्रकाशन समर्थित करता है। [मार्गदर्शिका](../../docs/package-distribution.md) और [अभ्यास](../../tutorial/package-distribution/README.md) देखें।

<a id="keywords-and-constructs--शब्द-और-ढाँचे"></a>

<a id="keywords-and-constructs"></a>

## शब्द और ढाँचे (Keywords and Constructs)

पैकेज **0.1.17** नोटबुक औज़ारपट्ट में **⌨ शब्द/ढाँचे** और Command Palette में **Bhash: Keywords and Constructs · शब्द और ढाँचे** जोड़ता है। उसी संदर्भ पैनल में Library/Language बटन हैं। हिन्दी/अंग्रेज़ी खोजें, शब्द/ढाँचे और विषय फ़िल्टर करें, कोड देखें और चुने भाष कोड कक्ष में डालें। सभी 57 व्याकरण/संदर्भाधीन शब्द और 25 ढाँचे ऑफ़लाइन बंडल हैं। ढाँचे VS Code snippets पुनः उपयोग करके while, if/else, async/await, प्रतिरूप मिलान और विकल्पसमूह जोड़ते हैं।

शब्द या पूरा ढाँचा डालें; कक्ष स्वतः नहीं चलता। पास के पहचानकर्ता अलग रहते हैं। बहुपंक्ति ढाँचे वर्तमान indentation रखते और पहला स्थानचिह्न चुनते हैं। अपने मान भरें; Undo पूरा संपादन वापस लेता है। बदला, बंद, केवल-पठनीय या अन्य भाषा-कर्नेल कक्ष सुरक्षित रहता है। ये आरंभिक ढाँचे हैं; फलन/वर्ग सदस्य, async और संसाधन ढाँचों को उचित बाहरी कार्यक्षेत्र, घोषणाएँ और आयात चाहिए।

[अद्यतन निर्देशों](#install) से वर्तमान प्रकाशित wheel लगाएँ। Node/npm नहीं चाहिए; अद्यतन के बाद Jupyter सर्वर और ब्राउज़र पृष्ठ पुनः खोलें। [पूरा अभ्यास](../../tutorial/jupyter-library-lookup/README.md#शब्द-और-ढाँचे-keywords-and-constructs) देखें।

<a id="standard-library-lookup--मानक-संहिता-खोज"></a>

<a id="standard-library-lookup"></a>

## मानक संहिता खोज (Standard-library Lookup)

0.1.21 पैकेज में JupyterLab 4.2+ (4.x) और Notebook 7.2+ (7.x) का पूर्वनिर्मित ब्राउज़र विस्तार है। भाष नोटबुक में **📚 संहिता** या Command Palette का **Bhash: Standard संहिता Lookup · मानक संहिता** खोलें। हिन्दी/अंग्रेज़ी नाम खोजें; वर्ग, निर्माता, फलन, हस्ताक्षर, प्राचल, परिणाम प्रकार और उदाहरण पढ़ें; चुने कोड कक्ष में आह्वान या नए कक्ष में उदाहरण डालें। पहला तर्क संपादन के लिए चुना जाता है। कुछ स्वतः नहीं चलता। बदले, बंद और केवल-पठनीय कक्ष सुरक्षित हैं। ऑफ़लाइन देखना, clipboard प्रतिलिपि, थीम रंग और संकरे पैनल समर्थित हैं। [पूरा अभ्यास](../../tutorial/jupyter-library-lookup/README.md) पढ़ें।

wheel Jupyter **सर्वर** वाले Python परिवेश में लगाएँ, फिर सर्वर और पृष्ठ पुनः खोलें। Node.js/npm या JupyterLab पुनर्निर्माण नहीं चाहिए। भाष कक्ष चलाने में Java आवश्यक है। Classic Notebook 6/NbClassic और VS Code JupyterLab विस्तार नहीं लोड करते; VS Code में भाष एक्सटेंशन का lookup उपयोग करें। पूरे दस्तावेज़ लिंक को इंटरनेट चाहिए; सूची और उदाहरण बंडल हैं।

<a id="compression-tagged-unions-and-result--संपीड़न-विकल्पसमूह-और-परिणाम"></a>

<a id="compression-tagged-unions-and-result"></a>

## संपीडन, विकल्पसमूह और परिणाम (Compression, Tagged Unions and Result)

कर्नेल में प्रकारयुक्त C बंधन और 0.1.17 के `मानक.संपीड़न` से सीमित जेडलिब/गज़िप संपीडन है। Linux x64, Windows x64 और Apple Silicon के सत्यापित प्रदाता हैं; अलग C विकास औज़ार नहीं चाहिए। [वर्तमान Jupyter प्रकाशन](../../DOWNLOADS-hi.md#jupyter-kernel) से `compression.ipynb` लें या [संपीडन अभ्यास](../../tutorial/compression/README.md) पढ़ें। बंद विकल्पसमूह (`विकल्पसमूह`), सर्वावस्था प्रतिरूप मिलान (`मिलान`) और सफलता/अपेक्षित दोष अलग प्रकारों में रखने वाले `मानक.परिणाम<त, द>` के लिए [अभ्यास](../../tutorial/tagged-unions/README.md) देखें। प्रकार/वर्ग/विकल्पसमूह और फलन घोषणाएँ अगले कक्षों में रहती हैं; ऑब्जेक्ट बंधन कक्ष-स्थानीय हैं। परिणाम उसी कक्ष में बनाएँ और मिलाएँ या स्थायी कारखाना फलन उपयोग करें। अद्यतन के बाद कर्नेल पुनः शुरू करें।

<a id="null-safety--रिक्त-सुरक्षा"></a>

<a id="null-safety"></a>

## रिक्त-सुरक्षा (Null Safety)

कर्नेल पुनः शुरू करके पहले कक्ष के आरंभ में, बंधन घोषणा से पहले, `// bhash:null-safety=strict` लिखें। रूपरेखा और रिक्त-योग्य अदिश बंधन अगले कक्षों में रहते हैं। `मान विकल्प: पूर्णांक? = रिक्त;` के बाद अगले कक्ष का `विकल्प ?? ७` परिणाम `७` है। व्यवहार और सीमाएँ [रिक्त-सुरक्षा अभ्यास](../../tutorial/null-safety/README.md) में हैं।

<a id="install"></a>

## स्थापना (Install)

Python **3.11 या 3.12** और पूरा **JDK 17 या नया** उपयोग करें; `java` PATH पर होना चाहिए। `python --version` और `java -version` से जाँचें। [PyPI पैकेज](https://pypi.org/project/bhash-jupyter/) में मेल खाता संकलक, आरंभिक नोटबुक और पूर्वनिर्मित ब्राउज़र नियंत्रण हैं। Maven, Node.js और npm केवल स्रोत विकास के लिए चाहिए।

स्थापना, पंजीकरण और Jupyter चलाने के लिए वही Python परिवेश उपयोग करें। **मौजूदा कर्नेल फिर पंजीकृत करने से पहले उसके अपने विन्यास दर्ज करें।** पुराने `--compiler`, `--java`, `--mysql-driver` और `--sqlserver-driver` विकल्प दोहराएँ। पंजीकरण उपयोगकर्ता का kernelspec बदलता है; `--compiler` मिलते बंडल संकलक के बजाय अपना JAR बनाए रखता है।

### Jupyter Notebook 7

```sh
python -m pip install --upgrade "bhash-jupyter[notebook]"
python -m bhash_jupyter.install
python -m notebook
```

Jupyter का बताया स्थानीय URL खोलें, नोटबुक बनाएँ और **Bhash (भाष)** चुनें। कोड कक्ष में `लिखो("नमस्ते");` लिखकर **Shift+Enter** दबाएँ; `नमस्ते` छपना चाहिए। पैकेज समर्थित Notebook 7 अग्रभाग और भाष कर्नेल साथ स्थापित करता है।

### JupyterLab

JupyterLab पसंद हो तो यह विकल्प उपयोग करें:

```sh
python -m pip install --upgrade "bhash-jupyter[lab]"
python -m bhash_jupyter.install
python -m jupyterlab
```

Notebook 7.2+ (7.x) और JupyterLab 4.2+ (4.x) में बंडल **⌨ शब्द/ढाँचे** और **📚 संहिता** नियंत्रण खुलते हैं। Notebook 6/NbClassic और VS Code इस ब्राउज़र विस्तार को नहीं लोड करते; VS Code में भाष एक्सटेंशन का lookup उपयोग करें।

### अलग Python परिवेश

किसी कार्य फ़ोल्डर में virtual environment बनाकर स्थापना अलग रख सकते हैं। Windows PowerShell में उसके Python को सीधे चलाएँ:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade "bhash-jupyter[notebook]"
.\.venv\Scripts\python.exe -m bhash_jupyter.install
.\.venv\Scripts\python.exe -m notebook
```

macOS/Linux पर:

```sh
python3 -m venv .venv
.venv/bin/python -m pip install --upgrade "bhash-jupyter[notebook]"
.venv/bin/python -m bhash_jupyter.install
.venv/bin/python -m notebook
```

JupyterLab के लिए `[lab]` और `-m jupyterlab` उपयोग करें। इन उदाहरणों में जाँच और अद्यतन आदेश भी उसी परिवेश के Python से चलाएँ।

### अद्यतन और जाँच (Upgrade and Verify)

Jupyter सर्वर रोकें, चुने अग्रभाग का स्थापना आदेश दोहराएँ और अपने विकल्प बचाकर कर्नेल फिर पंजीकृत करें। सर्वर फिर चलाएँ और ब्राउज़र पुनः लोड करें; केवल कर्नेल पुनः शुरू करने से ब्राउज़र नियंत्रण ताज़ा नहीं होते। स्थापना जाँचें:

```sh
python -m pip show bhash-jupyter
python -m jupyter_client.kernelspecapp list
```

सूची में `bhash` होना चाहिए। ये module आदेश चुने Python को सीधे उपयोग करते हैं, भले ही PATH पर दूसरी Jupyter स्थापना हो। `bhash` न हो तो सर्वर चलाने वाले Python से पंजीकरण करें। कर्नेल और संकलक के संस्करण क्रम अलग हैं; [स्वचालित प्रकाशन](../../docs/documentation-publishing-hi.md#pypi-पर-jupyter-कर्नेल-प्रकाशन) बंडल JAR को संबंधित संकलक रिलीज़ से मिलाता है।

### आरंभिक नोटबुक और संस्करण वाले डाउनलोड (Starter Notebook and Versioned Downloads)

[Jupyter डाउनलोड](../../DOWNLOADS-hi.md#jupyter-kernel) से हिन्दी, संपीड़न और पाइथन नोटबुक लें। पंजीकरण के समय बंडल हिन्दी आरंभिक नोटबुक **नए** फ़ाइल नाम पर कॉपी भी कर सकते हैं:

```sh
python -m bhash_jupyter.install --notebook first-bhash.ipynb
```

मौजूदा फ़ाइल नहीं बदली जाती। किसी निश्चित GitHub रिलीज़ के लिए सूची की wheel/checksum कड़ियाँ अपनाएँ। यह उदाहरण जानबूझकर कर्नेल 0.1.21 और संकलक 0.33.0 स्थापित करता है:

```sh
python -m pip install --upgrade "bhash-jupyter[notebook] @ https://github.com/bhashitva/bhash/releases/download/jupyter-0.1.21/bhash_jupyter-0.1.21-py3-none-any.whl"
python -m bhash_jupyter.install
```

अगली रिलीज़ के लिए सूची की वर्तमान प्रविष्टि चुनें। ऑफ़लाइन स्थापना के लिए wheel तथा सभी आवश्यक Python निर्भरताएँ पहले डाउनलोड करें और पूरा JDK उपलब्ध रखें। देवनागरी समतुल्यता और योजक निदान के लिए [पहचानकर्ता मार्गदर्शिका](../../tutorial/unicode-identifiers/README.md) पढ़ें।

### स्रोत से निर्माण (Build from Source)

पूरा JDK 17+ और Maven से संकलक बनाएँ। स्रोत से ब्राउज़र विस्तार बनाने को Node.js 22/npm और JupyterLab भी चाहिए। Jupyter वाले Python परिवेश में wheel बनाएँ/लगाएँ और kernelspec पंजीकृत करें। तैयार wheel के उपयोगकर्ताओं को ये निर्माण औज़ार नहीं चाहिए।

```sh
mvn package -DskipTests
python -m pip install build "jupyterlab==4.6.6"
python scripts/package_jupyter.py
python -m pip install ./editors/jupyter
bhash-jupyter-install --compiler target/bhash-compiler-0.1.0-SNAPSHOT.jar
python -m jupyter_client.kernelspecapp list
```

JDK PATH में न हो तो `--java /path/to/jdk/bin/java` दें। JupyterLab/Notebook में नोटबुक बनाकर **Bhash (भाष)** चुनें। VS Code में उसी होस्ट पर Jupyter एक्सटेंशन का kernel picker उपयोग करें जहाँ kernelspec पंजीकृत है। टर्मिनल में `jupyter console --kernel bhash` चलाएँ।

<a id="पहली-नोटबुक"></a>

<a id="first-notebook"></a>

## पहली नोटबुक (First Notebook)

[पहली-नोटबुक.ipynb](पहली-नोटबुक.ipynb) खोलकर कक्ष क्रम से चलाएँ। पहले कक्ष में मान घोषित करें; आगे के कक्षों में उपलब्ध रहेगा:

```bhash
मान कुल: पूर्णांक = ०;
```

दूसरा कक्ष चलाएँ। अंतिम व्यंजक का मान निर्गम में आता है; फिर चलाने पर `४` मिलता है क्योंकि पुराना मान उसी सत्र में बचता है।

```bhash
कुल = कुल + २;
कुल
```

प्रतीक्षा समयबद्ध काम पूरा होने तक रोक सकती है:

```bhash
प्रतीक्षा मानक.कार्य.विलंब(२५);
लिखो("तैयार");
```

<a id="inline-matplotlib-charts--प्रकोष्ठ-में-matplotlib-आलेख"></a>

<a id="inline-matplotlib-charts"></a>

## कक्ष में Matplotlib आलेख (Inline Matplotlib Charts)

वैकल्पिक चित्रण परिवेश स्थापित करके Jupyter शुरू करने से पहले `BHASH_PYTHON` दें। एक भाष कक्ष में विक्रय कार्यपुस्तिका लोड करें और बाद के कक्ष में समूहित सार दिखाने के लिए `चित्रण.स्तंभदिखाओ` बुलाएँ। [चित्रण मार्गदर्शिका](../../docs/python-plot.md#जुपिटर-में-आलेख-दिखाएँ) देखें।

<a id="cell-behavior"></a>

## कक्ष व्यवहार (Cell Behavior)

पहले आयात, फिर नामित फलन/प्रकार घोषणाएँ रखें। उसके बाद निष्पादन क्रम में घोषणाएँ/कथन और वैकल्पिक अंतिम अदिश व्यंजक रखें। `वर्ग`, `अभिलेख`, `अनुबंध` या `परिगणना` से घोषित प्रकार आगे के कक्षों में उपलब्ध हैं। समान घोषणा फिर चला सकते हैं। मौजूदा प्रकार बदलने या सत्र साफ करने के लिए कर्नेल पुनः शुरू करें।

शीर्ष-स्तरीय अदिश बंधन बने रहते हैं, कथनों के बाद घोषणा और प्रतीक्षित प्रारंभक सहित। प्रारंभक स्रोत क्रम में चलते हैं। जल्दी वापसी बाद की घोषणा छोड़ती और छूटी पुनर्घोषणा का पुराना मान बचाती है। खंड घोषणाएँ साधारण कार्यक्षेत्र मानती हैं। शीर्ष-स्तरीय Python ऑब्जेक्ट हैंडल और घोषणात्मक Python बंधन भी बने रहते हैं। अन्य ऑब्जेक्ट, सरणी, संग्रह और फलन-मान बंधन कक्ष-स्थानीय हैं। संगत अदिश पुनर्घोषणा स्थान फिर प्रारंभ करती है। समान प्राचल/वापसी प्रकार वाला नया फलन बाद के आह्वान बदलता है।

`मुख्य` या `संकुल` वाला कक्ष स्वतंत्र एकल-फ़ाइल प्रोग्राम की तरह चलता है। उसके आयात/घोषणा उसी कक्ष में रखें। उसका अलग कार्यक्षेत्र और नोटबुक निर्गम है।

संकलन त्रुटि पर कुछ नहीं चलता। निष्पादन त्रुटि मौजूदा अदिश बंधन और बाहरी संसाधनों में हो चुके अद्यतन बचाती है, पर उसी कक्ष की नई घोषणाएँ/आयात छोड़ देती है। पुराने निष्पादित कक्ष कभी दोबारा नहीं चलते।

कर्नेल प्रत्येक कक्ष के लिए घोषणाएँ फिर संकलित करके अदिश अवस्था और अपारदर्शी Python टोकन नए class loader में कॉपी करता है। वर्ग स्थिर अवस्था प्रत्येक कक्ष में नई होती है। वैकल्पिक Python सत्र अपने हैंडल स्पष्ट विमोचन या सत्र समाप्ति तक रखता है। अन्य ऑब्जेक्ट, संग्रह, संवृति और प्रदाता हैंडल स्थायी रखने को साझा निष्पादन चाहिए होगा। निदान अभी उत्पन्न कक्ष-स्रोत पंक्तियाँ बताते हैं। worker बाधित करने पर सत्र साफ होता है। पूर्णता/निरीक्षण स्वीकृत सत्र नाम और अदिश मान देखते हैं।

adapter Jupyter उपयोगकर्ता की अनुमतियों से चलता है। नोटबुक स्रोत/निर्गम सहेज सकती हैं; कक्ष/निर्गम में परिचय-पत्र न रखें। adapter स्थापना के बाद मुख्य भंडार से प्रोटोकॉल जाँच चलाएँ:

```sh
python editors/jupyter/test_kernel.py target/bhash-compiler-0.1.0-SNAPSHOT.jar
```

[अभिकल्प और नियोजित चरण](../../docs/jupyter-notebook-design-hi.md)

<a id="jupyter-में-mysql-84"></a>

<a id="mysql-84-in-jupyter"></a>

## Jupyter में MySQL 8.4 (MySQL in Jupyter)

विश्वसनीय [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) JAR लेकर Jupyter के Python परिवेश में कर्नेल पंजीकृत करें:

```sh
python -m bhash_jupyter.install --mysql-driver "/path/to/mysql-connector-j-9.3.0.jar"
```

Jupyter शुरू करने से पहले `BHASH_MYSQL_PASSWORD` दें। अपनी प्रमाणपत्र संस्था हो तो उसका प्रमाणपत्र कर्नेल JDK के truststore में रखें। MySQL में `bhash` डेटाबेस बनाकर उपयुक्त उपयोगकर्ता को पढ़ने की अनुमति दें। **Bhash (भाष)** चुनें और अपने सर्वर के होस्ट/उपयोगकर्ता बदलकर यह कक्ष चलाएँ:

```bhash
आयात मानक.डेटा;
आयात मानक.माईएसक्यूएलविन्यास;
आयात मानक.डेटासंबंध;
आयात मानक.डेटाकथन;
आयात मानक.विन्यास;

{
    स्थिर विकल्प: माईएसक्यूएलविन्यास = नया माईएसक्यूएलविन्यास();
    विकल्प.मेज़बान = "db.example.org";
    विकल्प.डेटाबेस = "bhash";
    विकल्प.उपयोगकर्ता = "bhash";
    विकल्प.गुप्तशब्द = विन्यास.परिवेश("BHASH_MYSQL_PASSWORD", "");
    विकल्प.सुरक्षा = "verify-full";
    संसाधन (संबंध: डेटासंबंध = डेटा.माईएसक्यूएल(विकल्प)) {
        संसाधन (कथन: डेटाकथन = संबंध.तैयार("SELECT ?")) {
            कथन.पाठरखो(१, "नमस्ते, MySQL!");
            यदि (कथन.अगला()) {
                लिखो(कथन.पाठलो(०));
            }
        }
    }
}
```

`?` पहला प्राचल आरक्षित करता है। `पाठरखो` उसका मान बाँधता और `पाठलो(०)` परिणाम का पहला स्तंभ पढ़ता है। संबंध और कथन कक्ष में बंद होते हैं। लेनदेन सहेजना/वापस लेना [MySQL अभ्यास](../../tutorial/database-providers/mysql.md) में है।

<a id="jupyter-में-sql-server-2022"></a>

<a id="sql-server-2022-in-jupyter"></a>

## Jupyter में SQL Server 2022 (SQL Server in Jupyter)

[Microsoft JDBC Driver for SQL Server](https://learn.microsoft.com/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server) से विश्वसनीय `jre11` JAR लें। Jupyter के Python परिवेश में फिर पंजीकरण करें। MySQL भी हो तो उसी आदेश में `--mysql-driver` और उसका JAR पथ दें।

```sh
python -m bhash_jupyter.install --sqlserver-driver "/path/to/mssql-jdbc-12.10.2.jre11.jar"
```

Jupyter शुरू करने से पहले `BHASH_SQLSERVER_URL` में Microsoft JDBC संबंधपाठ दें, होस्ट/डेटाबेस/उपयोगकर्ता भरकर। कूटशब्द वाला संबंधपाठ नोटबुक, लॉग या Git में न रखें। सर्वर प्रमाणपत्र Java के विश्वसनीय प्रमाणपत्र भंडार में हो।

```text
jdbc:sqlserver://sql.example.org:1433;databaseName=school;user=school_app;password={replace-me};encrypt=true;trustServerCertificate=false
```

Jupyter पुनः शुरू करके **Bhash (भाष)** चुनें और चलाएँ:

```bhash
आयात मानक.डेटा;
आयात मानक.डेटासंबंध;
आयात मानक.डेटाकथन;
आयात मानक.विन्यास;

{
    स्थिर पता: पाठ = विन्यास.परिवेश("BHASH_SQLSERVER_URL", "");
    संसाधन (ड: डेटासंबंध = डेटा.एसक्यूएलसर्वर(पता)) {
        संसाधन (क: डेटाकथन = ड.तैयार("SELECT CAST(? AS NVARCHAR(120)) AS संदेश")) {
            क.पाठरखो(१, "नमस्ते, SQL Server!");
            यदि (क.अगला()) { लिखो(क.पाठलो(०)); }
        }
    }
}
```

`?` पहला प्राचल आरक्षित करता; `पाठरखो` मान देता और `पाठलो(०)` पहली पंक्ति का पहला स्तंभ पढ़ता है। बदलाव के लिए `संसाधन` में `डेटालेनदेन` खोलकर उन्हें बचाने को `सहेजो()` बुलाएँ। उसके बिना कार्यक्षेत्र छोड़ने पर बदलाव वापस होते हैं। [पूरा SQL Server अभ्यास](../../tutorial/database-providers/sqlserver.md) चालक, संबंधपाठ और ORM बताता है।
