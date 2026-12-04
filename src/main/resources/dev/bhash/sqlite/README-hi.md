<a id="pinned-sqlite-runtime-inputs"></a>

# पिन किए SQLite निष्पादन निवेश (Pinned SQLite Runtime Inputs)

[English edition](README.md)

SQLite 3.54.1 आधिकारिक amalgamation संग्रह से आता है, जिसका नाम `sqlite.lock.json` में है। निकालने से पहले संग्रह और `sqlite3.c`, दोनों के SHA3-256 सार जाँचे जाते हैं। SQLite सार्वजनिक डोमेन सॉफ़्टवेयर है; https://www.sqlite.org/copyright.html और उसके स्रोत की सूचनाएँ देखें।

`python scripts/build_sqlite_runtime.py --output DIRECTORY` वर्तमान मंच के लिए मूल-मशीन साझा निष्पादन फिर बनाता है। CI दो बार निर्माण करके हैश मिलाता है। समर्थित वितरण लक्ष्य Linux x86-64 (glibc 2.35+), Windows x64 और macOS ARM64 हैं। Windows स्थिर MSVC निष्पादन उपयोग करता है; बनी संहिता (library) चलाते समय विकास औज़ार नहीं चाहिए। संकलक SQLite उपयोग करने वाले CLR अनुप्रयोगों के साथ ये संहिताएँ पैकेज करता है। मूल-मशीन निष्पादनयोग्य यही स्रोत स्थिर रूप से संकलित करते हैं; JVM अनुप्रयोग पिन किया SQLite JDBC ड्राइवर बंडल करते हैं।

वितरण manifests स्रोत पहचान, संकलन विकल्प, निर्गम हैश और मंच दर्ज करते हैं। बाइनरी केवल अनुप्रयोग निर्गम निर्देशिका से लोड होती हैं। मूल-मशीन/CLR निर्माण में लोड किए जा सकने वाले SQLite एक्सटेंशन बंद हैं।
