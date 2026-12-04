# भाष दस्तावेज़ों का प्रकाशन

[English](documentation-publishing.md)

[भाष दस्तावेज़ साइट](https://bhashitva.github.io/bhash/) इस रिपॉज़िटरी के Markdown से बनती है। जिस परिवर्तन का वर्णन हो उसी पुल अनुरोध में संबंधित मार्गदर्शिका, अभ्यास, पुस्तक अध्याय, संदर्भ या `DOWNLOADS-hi.md` का स्रोत अद्यतन करें। [भाषा-नीति](i18n-policy-hi.md) के अनुसार दोनों पंजीकृत संस्करण बदलें।

GitHub Actions स्रोत बदलने वाले पुल अनुरोध में दस्तावेज़ निर्माण जाँचता है और `main` अद्यतन होने पर वर्तमान `main` दस्तावेज़ प्रकाशित करता है। GitHub release प्रकाशन घटना भी `main` पर प्रकाशन कार्यप्रवाह आरंभ करती है। `github-pages` परिवेश केवल `main` से तैनाती स्वीकार करता है; पुराना टैग प्रकाशित करने से वेबसाइट पीछे नहीं जाती।

नए प्रकाशित संकुल की पंक्ति `DOWNLOADS.md` के उचित अनुभाग के आरंभ में जोड़ें, `python scripts/sync_downloads_hi.py` चलाएँ और दोनों डाउनलोड सूचियाँ commit करें। स्थापना मार्गदर्शिका से [हिन्दी डाउनलोड](../DOWNLOADS-hi.md) के अनुभागों को लिंक करें। आदेश उदाहरण में संस्करण-स्वतंत्र स्थानीय JAR नाम रखें। ऐतिहासिक विवरण और किसी निश्चित संस्करण की स्थापना वाले आदेश में निश्चित संस्करण रखें।

साइट का **Releases** लिंक GitHub की वर्तमान प्रकाशन सूची खोलता है। अंतर्निहित `GITHUB_TOKEN` से बनी अधिकांश घटनाओं पर GitHub कार्यप्रवाह आरंभ नहीं करता। उससे चलने वाला प्रकाशन कार्यप्रवाह आवश्यकता होने पर `main` में **Documentation on GitHub Pages** स्पष्ट रूप से आरंभ कर सकता है। [GitHub कार्यप्रवाह आरंभ नियम](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/trigger-a-workflow) देखें।

स्थानीय checkout से committed संशोधन का पूर्वावलोकन:

```sh
python -m pip install -r book/requirements.txt
python scripts/build_docs_site.py
python -m http.server 8000 --directory target/docs-site
```

<http://localhost:8000/> खोलें। निर्माण स्थानीय पृष्ठ, चित्र और अनुभाग लिंक जाँचता है। निष्पादन योग्य उदाहरण और अन्य रिपॉज़िटरी फ़ाइल के लिंक तैनाती में उपयोग किए गए संशोधन पर GitHub खोलते हैं।
