# भाष में प्रोग्रामिंग (Programming with Bhash)

[English edition](README.en.md)

देवनागरी में अपना पहला क्रमानुदेश लिखने से लेकर जाँची हुई वेब सेवा चलाने तक
यह पुस्तक एक ही यात्रा दिखाती है। हम छोटी कार्यसूची से शुरू करेंगे। पहले
उसकी गणना और निर्णय लिखेंगे, फिर सूची और अभिलेख बनाएँगे, JSON में डेटा
लेंगे और अंत में उसे डेटाबेस वाली HTTP सेवा में बदलेंगे।

पहली बार प्रोग्रामिंग कर रहे हैं तो अध्याय क्रम से पढ़ें। हर अध्याय में
किसी परिणाम का पहले अनुमान लगाएँ, उदाहरण चलाएँ और फिर एक छोटा बदलाव करें।
दूसरी भाषा जानते हैं तो कोष्ठक में दिए अंग्रेज़ी नामों से परिचित अवधारणाएँ
पहचान सकते हैं। अभ्यास के उत्तर देखने से पहले अपने दो परीक्षण लिखें।

## ऑफ़लाइन संस्करण


<!-- release-docs:start -->
प्रकाशन की तैयारी: नए पैकेज अभी प्रकाशित नहीं हुए हैं; उपलब्ध होने तक स्रोत से निर्माण करें।

यह संस्करण **भाष संकलक 0.33.0** के लिए है। पुस्तक निर्यात संकलक का संस्करण अपनाते हैं; पुराने स्वतंत्र क्रमांक वाले संस्करण [डाउनलोड संग्रह](../DOWNLOADS-hi.md) में हैं।

| पैकेज | पैकेज संस्करण |
| --- | --- |
| संकलक JAR | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/bhash-0.33.0) |
| VS Code VSIX | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/vscode-0.33.0) |
| Jupyter wheel | [0.1.21](https://github.com/bhashitva/bhash/releases/tag/jupyter-0.1.21) |
| Playground कंटेनर | [0.33.0](https://github.com/bhashitva/bhash/releases/tag/playground-0.33.0) |
| C-संहिता प्रदाता | [1.0.0](https://github.com/bhashitva/bhash/releases/tag/ffi-providers-1.0.0) |

- हिन्दी: [PDF](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-hi.pdf) · [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-hi-offline.zip)
- English: [PDF](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-en.pdf) · [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-book-0.33.0-en-offline.zip)
- API: [ZIP](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-api-reference-0.33.0.zip) · [SHA-256](https://github.com/bhashitva/bhash/releases/download/bhash-0.33.0/bhash-documentation-0.33.0-SHA256SUMS)
<!-- release-docs:end -->

PDF में अध्यायों के साथ उनके संदर्भ, हिन्दी API संदर्भ, ट्यूटोरियल और पूरे कोड उदाहरण हैं।
अध्यायों के लिंक सीधे परिशिष्ट में सही अनुभाग या फ़ाइल पर ले जाते हैं।
चलाने के लिए मूल फ़ाइलें चाहिए तो ZIP निकालें और ब्राउज़र में `index.html` खोलें।

## विषय सूची

| अध्याय | आप क्या बना या समझ पाएँगे |
| --- | --- |
| [१. अपना पहला क्रमानुदेश](01-start.md) | Playground, VS Code, CLI और Jupyter में पहला परिणाम |
| [२. मान, गणना और निर्णय](02-values-and-flow.md) | प्रकार, इनपुट, शर्तें, चक्र और चयन |
| [३. फलन और संग्रह](03-functions-and-collections.md) | कार्य बाँटना, पुनरावृत्ति, सूची, मानचित्र, लैम्ब्डा और संवृतियाँ |
| [४. डेटा और वस्तु का रूप](04-modeling.md) | अभिलेख, परिगणना, वर्ग, अनुबंध, सामान्य प्रकार, रूपांतरण और रिक्त-सुरक्षा |
| [५. संहिता और सुरक्षित संसाधन](05-libraries-and-resources.md) | पाठ, गणित, समय, JSON, बाइट, फ़ाइल, अपवाद और सफ़ाई |
| [६. परियोजना, परीक्षण और डिबगिंग](06-projects-and-testing.md) | संकुल, लॉकफ़ाइल, विन्यास, स्वचालित परीक्षण और VS Code डिबगर |
| [७. नेटवर्क, डेटाबेस और असमकालिक काम](07-io-and-async.md) | HTTP, SQL, माइग्रेशन, प्रतीक्षा, समयसीमा और निरस्तीकरण |
| [८. पूरी वेब सेवा और वितरण](08-build-an-application.md) | प्रकारयुक्त API, ORM, OpenAPI, प्रमाणीकरण, परीक्षण और प्रकाशन |

किसी प्रकार के निर्माता (constructors), विधियाँ, मापदंड और लौटाए गए मान
ढूँढने के लिए [मानक संहिता का हिन्दी API संदर्भ](../tutorial/standard-library/reference/README.md) खोलें।
विषय चुनें, फिर उस प्रकार का पृष्ठ खोलकर उसके उदाहरण देखें। किसी काम को
चरणों में सीखने के लिए [विषयवार ट्यूटोरियल](../tutorial/README.md) पढ़ें। अधिक शुरुआती अभ्यास
[कक्षा पाठों](../lessons/README.md) में हैं। भाषा के सटीक नियम
[भाषा विनिर्देश](../docs/language-spec-hi.md) में हैं।

दशमलव सूचियों पर माध्य, माध्यिका और प्रसरण का अभ्यास
[स्थानीय JVM पर पाइथन](../docs/python-interop.md) की मदद से करें।

यह एक जीवित पुस्तक है। नए सार्वजनिक फीचर, बदली हुई वाक्यरचना और नए
लक्ष्य का असर [पुस्तक के रखरखाव निर्देश](MAINTAINING.md) में दिए क्रम से
जाँचा जाता है।

[पहला अध्याय शुरू करें →](01-start.md)
