# स्थानीय JVM पर एक्सेल पत्रक का सारांश

[English](python-excel.en.md) · [CPython और हैंडल](python-bindings.md)

`python scripts/setup_python_interop.py target/bhash-excel --excel` से
pandas और openpyxl के तय संस्करण अलग वातावरण में स्थापित करें। स्क्रिप्ट
से मिले निष्पादन योग्य पाइथन के पूरे पथ को `BHASH_PYTHON` में रखें।
विश्वसनीय कार्यपुस्तिकाएँ और पाइथन संहिताएँ ही उपयोग करें।

| भाष फलन | पाइथन क्रिया |
| --- | --- |
| `एक्सेल.पत्रकपढ़ो` | `pandas.read_excel` |
| `एक्सेल.समूहयोग` | `DataFrame.groupby` के बाद `sum(min_count=1)` |
| `एक्सेल.पुस्तिकालिखो` | `openpyxl.Workbook` में कक्ष भरना और सहेजना |

[चलने वाला उदाहरण](../src/test/resources/python/excel-summary.bhash) में
`बिक्री` पत्रक के `क्षेत्र` और `राशि` स्तंभ से नया `सारांश` पत्रक बनता है।
पहली पंक्ति में स्तंभ के नाम रखें। समूह और राशि के स्तंभ अलग रखें।
रिक्त समूह छोड़ दिए जाते हैं। रिक्त राशियाँ योग में शामिल नहीं होतीं।
किसी समूह में सभी राशियाँ रिक्त हों तो उसका योग भी रिक्त रहता है।

पढ़ने और योग निकालने से मिले `पाइथनवस्तु` हैंडल को `अंततः` में
`पाइथनवस्तु.बंदकरो` से छोड़ें। नई स्थानीय `.xlsx` फ़ाइल के लिए ऐसी
निर्देशिका चुनें जो पहले से मौजूद हो। Linux और macOS पर उस निर्देशिका में
हार्ड लिंक का समर्थन चाहिए।
मौजूदा गंतव्य फ़ाइल मिलने पर लिखने का प्रयास अपवाद देता है।

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/excel-summary.bhash --target jvm -o target/excel-summary.jar
java -jar target/excel-summary.jar input.xlsx summary.xlsx
```

Windows पर यदि Java कमांड-लाइन में किसी फ़ाइल का नाम ठीक से न पढ़े,
तो वहाँ ASCII नाम दें। पत्रक और कक्षों में हिन्दी पाठ रख सकते हैं।

सारांश का PNG बनाने के लिए [स्तंभ आलेख का उदाहरण](python-plot.md) देखें।
