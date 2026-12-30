<a id="bhash-jupyter-kernel-0123"></a>

# भाष Jupyter कर्नेल 0.1.23

[English edition](RELEASE.md)

कर्नेल भाष के सेल स्थानीय JVM में चलाता है। साथ दिया गया संकलक टर्मिनल से मूल प्रोग्राम बनाते समय देवनागरी में असेंबली भी लिख सकता है। इसमें भाष संकलक **0.36.0**, मेल खाती मानक संहिता सूची और Notebook 7 तथा JupyterLab 4 के लिए पूर्वनिर्मित शब्द/संहिता नियंत्रण हैं। नोटबुक कर्नेल स्थानीय JVM worker में भाष चलाता है; प्रकारयुक्त पाइथन आवरण, स्थायी पाइथन हैंडल और सीधे आलेख अपनी बताई निर्भरताओं के साथ उपलब्ध हैं। [पाइथन मार्गदर्शिका](../../docs/python-interop.md) देखें।

[PyPI](https://pypi.org/project/bhash-jupyter/) से स्थापित या अद्यतन करें। Python 3.11 या 3.12 और पूरा JDK 17+ PATH पर रखकर Jupyter सर्वर वाले Python परिवेश में चलाएँ:

```sh
python -m pip install --upgrade "bhash-jupyter[notebook]"
python -m bhash_jupyter.install
python -m notebook
```

JupyterLab के लिए `[lab]` और `python -m jupyterlab` उपयोग करें। नोटबुक के कर्नेल चयन में **Bhash (भाष)** चुनें। अद्यतन में अपने संकलक, Java और JDBC-driver पंजीकरण विकल्प बचाएँ; फिर सर्वर और ब्राउज़र पृष्ठ पुनः खोलें। [स्थापना मार्गदर्शिका](README-hi.md#install) में अलग परिवेश के आदेश, जाँच और समस्या-समाधान हैं।

निश्चित संस्करण डाउनलोड करने के लिए इस रिलीज़ की [GitHub wheel, उदाहरण नोटबुक और checksum](https://github.com/bhashitva/bhash/releases/tag/jupyter-0.1.23) उपलब्ध हैं। PyPI wheel परीक्षित GitHub wheel के समान है; स्वचालित प्रकाशन साथ दिए संकलक को संकलक रिलीज़ से मिलाता है। अगली रिलीज़ के लिए [वर्तमान डाउनलोड सूची](../../DOWNLOADS-hi.md#jupyter-kernel) देखें।
