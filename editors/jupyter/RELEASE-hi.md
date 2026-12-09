<a id="bhash-jupyter-kernel-0118"></a>

# भाष Jupyter कर्नेल 0.1.20

[English edition](RELEASE.md)

इसमें भाष संकलक **0.32.0**, प्रकारयुक्त पाइथन आवरण, नामित तर्क, निर्माता, विधियाँ और गुण हैं। स्थानीय JVM/CLR में भरोसेमंद CPython और ब्राउज़र में Pyodide चलता है। JVM नोटबुक में पाइथन हैंडल और सीधे आलेख समर्थित हैं। पाइथन पैकेज वैकल्पिक बाहरी निर्भरताएँ हैं। [पाइथन मार्गदर्शिका](../../docs/python-interop.md) देखें।

```sh
python -m pip install --upgrade "bhash-jupyter[lab] @ https://github.com/bhashitva/bhash/releases/download/jupyter-0.1.20/bhash_jupyter-0.1.20-py3-none-any.whl"
python -m bhash_jupyter.install
```

Notebook 7 के लिए `[lab]` के स्थान पर `[notebook]` उपयोग करें। स्थापना के बाद Jupyter सर्वर फिर शुरू करें और ब्राउज़र पुनः लोड करें। [कर्नेल मार्गदर्शिका](https://github.com/bhashitva/bhash/blob/jupyter-0.1.20/editors/jupyter/README.md) में स्थापना और उपयोग हैं। रिलीज़ में हिन्दी आरंभिक और संपीड़न नोटबुक, स्रोत-प्रामाणिकता (Provenance) और SHA-256 जाँच-योग हैं।
