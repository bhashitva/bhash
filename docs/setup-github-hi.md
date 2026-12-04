<a id="github-repository"></a>

# GitHub रिपॉज़िटरी

[English edition](setup-github.md)

परियोजना सार्वजनिक रिपॉज़िटरी `bhashitva/bhash` में है।

```bash
git clone https://github.com/bhashitva/bhash.git
cd bhash
mvn clean verify
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar check examples/hello.bhash
```

अपने पसंदीदा Git क्लाइंट से GitHub खाते में प्रमाणीकरण (Authentication) करें। `main` शाखा में JVM संकलक और संवादात्मक गुणनफल उदाहरण हैं। GitHub Actions पुश और पुल अनुरोध पर निर्माण, परीक्षण और संकुलबद्ध कमांड लाइन अंतरापृष्ठ (CLI) की जाँच चलाता है।
