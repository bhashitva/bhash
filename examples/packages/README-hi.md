<a id="three-package-application"></a>

# तीन संकुलों वाला अनुप्रयोग

[English edition](README.md)

`app`, `greetings` संस्करण 1.0.0 उपयोग करता है और `greetings`, `core` संस्करण 1.0.0 उपयोग करता है। सभी निर्भरताएँ साथ की स्थानीय निर्देशिकाएँ हैं; अनुप्रयोग की प्रतिबद्ध लॉकफ़ाइल (Lockfile) दोनों संहिताएँ (Libraries) दर्ज करती है। संकलक रिपॉज़िटरी की जड़ से:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps verify examples/packages/app
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/packages/app
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/packages/app --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/packages/app --target wasm-browser -o target/packages-web
```

अपेक्षित निर्गम:

```text
नमस्ते, दुनिया! उत्तर: ४२
```

JVM को JDK, CLR को .NET 10 और ब्राउज़र संकलन को अतिरिक्त `wasm-tools` चाहिए। ब्राउज़र निर्गम [ब्राउज़र लक्ष्य मार्गदर्शिका](../../docs/wasm-browser-hi.md) के अनुसार HTTP से परोसें।

संहिता जानबूझकर बदलने के बाद:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/packages/app --offline
```

स्रोत बदलाव और `app/bhash.lock` की समीक्षा करके साथ commit करें। निश्चित Git संशोधनों और अन्य नियमों के लिए [संकुल मार्गदर्शिका](../../docs/source-packages-hi.md) या [हिन्दी ट्यूटोरियल](../../tutorial/packages/README.md) पढ़ें।
