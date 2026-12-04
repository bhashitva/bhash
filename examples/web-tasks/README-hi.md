<a id="bhash-task-board"></a>

# भाष कार्यपट (Bhash Task Board)

[English edition](README.md)

वास्तविक भाष HTTP सर्वर, मार्गक, UTF-8 JSON API और SQLite का बनाने/पढ़ने/बदलने/हटाने (CRUD) वाला अनुप्रयोग। [पूरा अभ्यास](../../tutorial/web-applications/README.md) · [HTTP अनुबंध और परिनियोजन सीमाएँ](../../docs/web-applications-hi.md)

नए संकलक से भंडार की मुख्य निर्देशिका में निर्माण करें:

```sh
mvn clean package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/web-tasks --target jvm -o examples/web-tasks/tasks.jar
cd examples/web-tasks
java -jar tasks.jar
```

<http://127.0.0.1:8080/> खोलें। निष्पादनयोग्य इसी निर्देशिका से चलाएँ ताकि `index.html` मिले, या `--page=/absolute/path/index.html` दें। Windows PowerShell में curl उदाहरणों के लिए `curl.exe` उपयोग करें।

सभी विकल्प ASCII `--name=value` तर्क हैं: `--host=127.0.0.1`, `--port=8080`, `--db=tasks.db`, `--page=index.html`। `--requests=0` पर Ctrl+C/SIGTERM तक सेवा चलती है; धनात्मक मान सीमित परीक्षण निष्पादन है। पोर्ट 0 प्रचालन तंत्र से खाली पोर्ट माँगता है; stdout पर `READY <ASCII-port>` आता है।

| विधि | पथ | व्यवहार |
| --- | --- | --- |
| GET / HEAD | `/` | हिन्दी ब्राउज़र अंतरापृष्ठ |
| GET / HEAD | `/health` | स्वास्थ्य जाँच |
| GET / HEAD | `/api/tasks` | id क्रम में पहले 100 कार्य |
| POST | `/api/tasks` | `{ "id": "one", "title": "पहला कार्य" }` बनाना |
| GET / HEAD | `/api/tasks/:id` | एक कार्य पढ़ना |
| PUT | `/api/tasks/:id` | शीर्षक और पूर्णता स्थिति बदलना `{ "title": "कार्य", "done": true }` |
| DELETE | `/api/tasks/:id` | एक कार्य हटाना |

JSON अनुरोध में `Content-Type: application/json` चाहिए। अनुपस्थित id पर 404, दोहराव पर 409 और अमान्य क्षेत्र पर 422 मिलता है। ब्राउज़र कार्य शीर्षकों के लिए `textContent` उपयोग करता है। id सहित SQL मान बँधे प्राचल हैं। परिवर्तन संसाधन कार्यक्षेत्र में commit होते हैं; अपवाद वापस लेते और statements छोड़ते हैं। SQLite फ़ाइल पुनः आरंभ के बाद बचती है। यह जानबूझकर छोटा **एक-उपयोगकर्ता शिक्षण अनुप्रयोग** है, जिसमें प्रवेश व्यवस्था नहीं है। परिनियोजन प्रॉक्सी उदाहरण सार्वजनिक करने से पहले अभिगम नियंत्रण जोड़ता है।

पोर्ट खोले बिना परीक्षण करें:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/web-tasks/tests --target jvm
# Repeat with --target clr or --target native.
```

प्रबंधित और मूल-मशीन एकीकरण परीक्षण वास्तविक सॉकेट, विकृत framing, समय-सीमा, JSON, SQLite, पुनः आरंभ पर स्थायित्व और बाध्य संग्रह भी जाँचते हैं। `WebServerFixture` देखें। Linux परिनियोजन के लिए मौजूदा `native package` आदेश से मूल-मशीन निष्पादनयोग्य पैकेज करें, उसे `index.html` के साथ `/opt/bhash-tasks` में रखें और `deploy/` की फ़ाइलें अनुकूलित करें। उत्पन्न मूल-मशीन अनुप्रयोग को Java या .NET नहीं चाहिए; निर्माण के लिए Java और समर्थित मूल-मशीन उपकरण-शृंखला अब भी चाहिए। प्राप्तकर्ता मशीन पर LLVM/C औज़ार आवश्यक नहीं हैं।
