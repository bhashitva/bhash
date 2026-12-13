# भाष दस्तावेज़ों का प्रकाशन

[English](documentation-publishing.md)

[भाष दस्तावेज़ साइट](https://bhashitva.github.io/bhash/) इस रिपॉज़िटरी के Markdown से बनती है। जिस परिवर्तन का वर्णन हो उसी पुल अनुरोध में संबंधित मार्गदर्शिका, अभ्यास, पुस्तक अध्याय, संदर्भ या `DOWNLOADS-hi.md` का स्रोत अद्यतन करें। [भाषा-नीति](i18n-policy-hi.md) के अनुसार दोनों पंजीकृत संस्करण बदलें।

GitHub Actions स्रोत बदलने वाले पुल अनुरोध में दस्तावेज़ निर्माण जाँचता है और `main` अद्यतन होने पर वर्तमान `main` दस्तावेज़ प्रकाशित करता है। GitHub release प्रकाशन घटना भी `main` पर प्रकाशन कार्यप्रवाह आरंभ करती है। `github-pages` परिवेश केवल `main` से तैनाती स्वीकार करता है; पुराना टैग प्रकाशित करने से वेबसाइट पीछे नहीं जाती।

नए प्रकाशित संकुल की पंक्ति `DOWNLOADS.md` के उचित अनुभाग के आरंभ में जोड़ें, `python scripts/sync_downloads_hi.py` चलाएँ और दोनों डाउनलोड सूचियाँ commit करें। स्थापना मार्गदर्शिका से [हिन्दी डाउनलोड](../DOWNLOADS-hi.md) के अनुभागों को लिंक करें। आदेश उदाहरण में संस्करण-स्वतंत्र स्थानीय JAR नाम रखें। ऐतिहासिक विवरण और किसी निश्चित संस्करण की स्थापना वाले आदेश में निश्चित संस्करण रखें।

साइट का **Releases** लिंक GitHub की वर्तमान प्रकाशन सूची खोलता है। अंतर्निहित `GITHUB_TOKEN` से बनी अधिकांश घटनाओं पर GitHub कार्यप्रवाह आरंभ नहीं करता। उससे चलने वाला प्रकाशन कार्यप्रवाह आवश्यकता होने पर `main` में **Documentation on GitHub Pages** स्पष्ट रूप से आरंभ कर सकता है। [GitHub कार्यप्रवाह आरंभ नियम](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/trigger-a-workflow) देखें।

संकलक रिलीज़ पर **Release documentation** भी चलता है। वह प्रकाशित संकलक API मिलाता है, उदाहरण जाँचता है और दोनों पुस्तक संस्करण तथा ऑफ़लाइन API संदर्भ संकलक रिलीज़ में जोड़ता है। पुस्तक संस्करण और पैकेज तालिकाएँ डाउनलोड सूची से आते हैं। हर बदलाव पर चलने वाली रिलीज़ समानता जाँच प्रत्येक संकलक संस्करण की अद्यतन सुविधा समीक्षा माँगती है। निर्माण, प्रकाशन और पुनर्प्राप्ति के लिए [पुस्तक रखरखाव प्रक्रिया](../book/MAINTAINING.md) पढ़ें।

स्थानीय checkout से committed संशोधन का पूर्वावलोकन:

```sh
python -m pip install -r book/requirements.txt
python scripts/build_docs_site.py
python -m http.server 8000 --directory target/docs-site
```

<http://localhost:8000/> खोलें। निर्माण स्थानीय पृष्ठ, चित्र और अनुभाग लिंक जाँचता है। निष्पादन योग्य उदाहरण और अन्य रिपॉज़िटरी फ़ाइल के लिंक तैनाती में उपयोग किए गए संशोधन पर GitHub खोलते हैं।

## VS Code Marketplace प्रकाशन

**VS Code Marketplace release** मिलती संकलक रिलीज़ में संलग्न वही VSIX प्रकाशित
करता है; वह विस्तार फिर नहीं बनाता या अलग संस्करण नहीं देता। रिलीज़ builder और
Marketplace प्रकाशक, दोनों विस्तार के JSON और VSIX XML संस्करण को संकलक संस्करण
से तथा साथ दिए JAR को संकलक SHA-256 से मिलाते हैं। अपलोड से पहले प्रकाशित संकलक
और VSIX checksum जाँचे जाते हैं। सफल कार्यप्रवाह सार्वजनिक Marketplace पैकेज भी
डाउनलोड करके वही VSIX बाइट और संकलक हैश माँगता है। अनुपलब्ध पैकेज, संस्करण का
अंतर, पुराने संस्करण पर जाना, बदला मौजूदा संस्करण या सत्यापन की समय-सीमा समाप्त
होना कार्यप्रवाह विफल करते हैं; उन्हें सफल प्रकाशन नहीं बताया जाता।

कार्यप्रवाह `main` पर सफल `Publish verified *` कार्यप्रवाहों के बाद चलता है। संकलक
रिलीज़ घटनाएँ उसे `main` पर आरंभ करती हैं। प्रकाशक के अंतर्निहित token से रिलीज़
घटनाएँ नहीं निकलतीं, इसलिए कार्यप्रवाह पूरा होने की घटना वह स्थिति संभालती है।
हर 30 मिनट की जाँच छूटी घटनाएँ और अधूरे प्रकाशन फिर चलाती है। हस्तचालित आरंभ में
मौजूदा विस्तार प्रकाशित होने पर भी प्रमाणीकरण जाँचा जाता है। मिलते मौजूदा
संस्करण कभी बदले नहीं जाते।

प्रकाशन एक बार Marketplace **Trusted Publishing** से सक्षम करें। GitHub environment
`vscode-marketplace` में केवल `main` शाखा से deployment की अनुमति दें। फिर प्रकाशक
`bhashitva` पर repository owner `bhashitva`, repository `bhash`, workflow
`publish-vscode-marketplace.yml` और environment `vscode-marketplace` वाली नीति बनाएँ।
कार्यप्रवाह केवल publishing job में अल्पकालिक OIDC परिचय-पत्र माँगता है। pull
request को प्रकाशन अनुमति नहीं मिलती; उसमें केवल परीक्षण और सार्वजनिक पैकेज की
पठन-मात्र जाँच होती है। Marketplace personal access token संग्रहित नहीं होता।
Microsoft के [Trusted Publishing निर्देश](https://code.visualstudio.com/api/working-with-extensions/publishing-extension#publish-with-github-actions-and-trusted-publishing) देखें।

पुनर्प्राप्ति के लिए `main` पर **Actions → VS Code Marketplace release → Run workflow**
खोलें। नवीनतम स्थिर सार्वजनिक संकलक और मिलती VSIX अपने-आप चुने जाते हैं।
Marketplace सत्यापन में 20 मिनट से अधिक लगें तो उसे पूरा होने दें और फिर चलाएँ;
पहले अपलोड की VSIX दोबारा न बनाएँ, उसका संस्करण न बदलें या उसे प्रतिस्थापित न करें।

## PyPI पर Jupyter कर्नेल प्रकाशन

**Jupyter PyPI release** सफल `Publish verified *` कार्यप्रवाहों और संकलक रिलीज़
घटनाओं के बाद चलता है। हर 30 मिनट की पुनर्प्राप्ति जाँच और `main` पर हस्तचालित
आरंभ भी उपलब्ध हैं। यह संकलक की प्रकाशित `release-info.json` से `kernel_version`
लेकर वही GitHub Jupyter रिलीज़ चुनता है। कर्नेल और संकलक संस्करणों का क्रम अलग
है; मेल का अर्थ है दोनों रिलीज़ में वही संकलक संस्करण, स्रोत संशोधन और JAR
SHA-256 होना। संकलक की बाइट बदलने पर नया कर्नेल संस्करण चाहिए; पुराने कर्नेल
संस्करण फिर नहीं बनाए या बदले जाते।

कार्यप्रवाह स्वतंत्र संकलक का checksum, कर्नेल रिलीज़ के स्रोत-विवरण और checksum
सूची, wheel metadata, हर wheel RECORD हैश तथा साथ दिया संकलक JAR जाँचता है।
संकलक रिलीज़ की staging जाँच भी वही verifier उपयोग करती है। केवल परीक्षित wheel
PyPI पर जाता है। अपलोड के बाद सार्वजनिक PyPI wheel फिर डाउनलोड करके वही wheel
बाइट और संकलक हैश माँगा जाता है; तभी सफलता बताई जाती है। विरोधी या वापस लिया
संस्करण, पुराने संस्करण पर जाना, अनुपलब्ध पैकेज या असफल सत्यापन प्रकाशन रोकता
है। फिर चलाने पर मिलते मौजूदा संस्करण को जाँचा जाता है, बदला नहीं जाता।

GitHub environment `jupyter-pypi` में केवल `main` शाखा से deployment की अनुमति दें।
[PyPI खाते की publishing settings](https://pypi.org/manage/account/publishing/) में
pending GitHub Trusted Publisher जोड़ें: project name `bhash-jupyter`, owner
`bhashitva`, repository `bhash`, workflow `publish-jupyter-pypi.yml` और environment
`jupyter-pypi`। प्रकल्प पहले से हो तो उसकी publishing settings में वही विवरण
जोड़ें। API token संग्रहित नहीं होता; आधिकारिक PyPA publishing action अल्पकालिक
OIDC पहचान उपयोग करती है। pull request में केवल परीक्षण और पठन-मात्र रिलीज़
सत्यापन होता है। [PyPI Trusted Publishing](https://docs.pypi.org/trusted-publishers/creating-a-project-through-oidc/) देखें।

[PyPI प्रकल्प](https://pypi.org/project/bhash-jupyter/) इसी कार्यप्रवाह से प्रकाशित
होता है। [कर्नेल डाउनलोड सूची](../DOWNLOADS-hi.md#jupyter-kernel) में GitHub पर भी
वही सत्यापित wheel सुरक्षित है। Jupyter सर्वर के Python परिवेश में स्थापित या अद्यतन करें:

```sh
python -m pip install --upgrade "bhash-jupyter[lab]"
```

उसके बाद Jupyter सर्वर पुनः आरंभ करें और ब्राउज़र पुनः लोड करें। अधूरे प्रकाशन
की पुनर्प्राप्ति के लिए `main` पर **Jupyter PyPI release** चलाएँ; पुराने संस्करण
की जगह भरने के लिए wheel फिर न बनाएँ या दूसरा संकलक न रखें।
