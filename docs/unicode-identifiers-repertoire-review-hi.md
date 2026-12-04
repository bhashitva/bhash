<a id="identifier-repertoire-changes-for-review"></a>

# अभिज्ञापक वर्ण-समुच्चय के परिवर्तनों की समीक्षा

[English edition](unicode-identifiers-repertoire-review.md)

स्थिति — मूल सूत्र की ऐतिहासिक तुलना। [स्वीकृत निर्णय](unicode-identifiers-decisions-hi.md) हटाए गए दोनों स्वराघातों को स्पष्ट अपवाद के रूप में रखते हैं।

तिथि — 5 नवम्बर 2026।

यह प्रतिवेदन मूल अभिकल्प सूत्र Unicode 18.0.0 पर लागू करके `identifier-profile-baseline.g4` में सुरक्षित परिवर्तन-पूर्व शाब्दिक विश्लेषक (lexer) खंडों से तुलना करता है। मशीन-पठनीय विधेय और जनन प्रक्रिया नीचे हैं। हर प्रभावित कोड बिंदु (code point) तालिका में है। फ़ॉन्ट वर्ण न दिखा पाए तो कोड बिंदु पहचान देता है।

<a id="counts"></a>

## गणनाएँ

| स्थान | मौजूदा | प्रस्तावित बिना शर्त | जुड़े | हटे |
| --- | --- | --- | --- | --- |
| पहला वर्ण | 79 | 102 | 23 | 0 |
| बाद का वर्ण | 135 | 203 | 70 | 2 |

प्रस्तावित रूपरेखा अभिज्ञापकों में 70 नए कोड बिंदु स्वीकारती है और पहले स्वीकृत 1 वर्ण को आरंभिक स्थान देती है। पहले स्वीकृत 2 वर्ण हटते हैं। U+200C और U+200D दो अतिरिक्त सशर्त अनुवर्ती वर्ण हैं, जो बिना शर्त की गणना में नहीं हैं। आरंभिक वर्ण अनुवर्ती समुच्चय में भी हैं, इसलिए स्थान-गणनाएँ जोड़नी नहीं चाहिए।

<a id="cases-requiring-attention"></a>

## ध्यान देने योग्य मामले

- U+0953 DEVANAGARI GRAVE ACCENT और U+0954 DEVANAGARI ACUTE ACCENT अभिज्ञापकों में अमान्य हो जाते। दोनों अभी अनुवर्ती चिह्न हैं। Unicode नाम में DEVANAGARI है, पर Script_Extensions में Deva नहीं। इससे NFC सामान्यीकरण के बाद भी मौजूदा वर्तनी अस्वीकार होगी।
- U+02BC MODIFIER LETTER APOSTROPHE आरंभ और भीतर मान्य होगा, क्योंकि Script_Extensions में Deva है। उसका दृश्य रूप विरामचिह्न जैसा हो सकता है।
- U+20F0 COMBINING ASTERISK ABOVE उसी साझा-लिपि नियम से अभिज्ञापक के भीतर मान्य होगा।
- वैदिक और विस्तारित देवनागरी जोड़ स्वीकृत वर्ण-समुच्चय सूत्र मानते हैं। इससे अभिज्ञापक आधुनिक हिन्दी के साधारण वर्णों से आगे बढ़ते हैं।
- U+11B0A पूरक वर्ण है, Unicode 18.0 में आया। स्वीकारने के लिए संपादकों में सही surrogate-युग्म प्रबंधन और समर्थित JDK पर सामान्यीकरण जाँच चाहिए।

मेरा सुझाव मौजूदा स्वीकृत वर्तनियाँ बचाने के लिए U+0953/U+0954 के स्पष्ट अनुवर्ती अपवादों की समीक्षा है। U+02BC और U+20F0 इच्छित भाषा-समुच्चय में आते हैं या नहीं, अलग तय करें। ऊपर की गणना ऐसे अपवादों से पहले के स्वीकृत सूत्र की है। दोनों स्वराघात रखने पर बिना शर्त अनुवर्ती संख्या 205 होगी। apostrophe हटाने पर आरंभ और अनुवर्ती दोनों से एक घटेगा। संयोजक asterisk हटाने पर अनुवर्ती से एक घटेगा।

<a id="every-newly-accepted-character"></a>

## हर नया स्वीकृत वर्ण

`आरंभ + अनुवर्ती` का अर्थ दोनों स्थानों पर नया स्वीकृत कोड बिंदु है। `अनुवर्ती` पहले वर्ण के रूप में अमान्य रहता है। Mn और Mc चिह्न बिंदुयुक्त वृत्त पर दिखते हैं; वृत्त केवल दृष्टांत है, अभिज्ञापक का भाग नहीं। Lo अन्य अक्षर, Lm विशेषक अक्षर, Mn अंतरालरहित चिह्न, Mc अंतरालयुक्त संयोजक चिह्न और Cf प्रारूप वर्ण है।

| कोड बिंदु | दृश्य रूप | Unicode नाम | श्रेणी | आगमन | नए स्थान | व्याख्या |
| --- | --- | --- | --- | --- | --- | --- |
| U+02BC | ʼ | MODIFIER LETTER APOSTROPHE | Lm | 1.1 | आरंभ + अनुवर्ती | XID_Start विशेषक अक्षर, जिसके स्पष्ट Script_Extensions में Deva है। यह U+02BC है, ASCII apostrophe U+0027 से अलग। |
| U+0950 | ॐ | DEVANAGARI OM | Lo | 1.1 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+1CD0 | ◌᳐ | VEDIC TONE KARSHANA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD1 | ◌᳑ | VEDIC TONE SHARA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD2 | ◌᳒ | VEDIC TONE PRENKHA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD4 | ◌᳔ | VEDIC SIGN YAJURVEDIC MIDLINE SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD5 | ◌᳕ | VEDIC TONE YAJURVEDIC AGGRAVATED INDEPENDENT SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD6 | ◌᳖ | VEDIC TONE YAJURVEDIC INDEPENDENT SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD7 | ◌᳗ | VEDIC TONE YAJURVEDIC KATHAKA INDEPENDENT SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD8 | ◌᳘ | VEDIC TONE CANDRA BELOW | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CD9 | ◌᳙ | VEDIC TONE YAJURVEDIC KATHAKA INDEPENDENT SVARITA SCHROEDER | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDA | ◌᳚ | VEDIC TONE DOUBLE SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDB | ◌᳛ | VEDIC TONE TRIPLE SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDC | ◌᳜ | VEDIC TONE KATHAKA ANUDATTA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDD | ◌᳝ | VEDIC TONE DOT BELOW | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDE | ◌᳞ | VEDIC TONE TWO DOTS BELOW | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CDF | ◌᳟ | VEDIC TONE THREE DOTS BELOW | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE0 | ◌᳠ | VEDIC TONE RIGVEDIC KASHMIRI INDEPENDENT SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE1 | ◌᳡ | VEDIC TONE ATHARVAVEDIC INDEPENDENT SVARITA | Mc | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE2 | ◌᳢ | VEDIC SIGN VISARGA SVARITA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE3 | ◌᳣ | VEDIC SIGN VISARGA UDATTA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE4 | ◌᳤ | VEDIC SIGN REVERSED VISARGA UDATTA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE5 | ◌᳥ | VEDIC SIGN VISARGA ANUDATTA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE6 | ◌᳦ | VEDIC SIGN REVERSED VISARGA ANUDATTA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE7 | ◌᳧ | VEDIC SIGN VISARGA UDATTA WITH TAIL | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE8 | ◌᳨ | VEDIC SIGN VISARGA ANUDATTA WITH TAIL | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CE9 | ᳩ | VEDIC SIGN ANUSVARA ANTARGOMUKHA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CEA | ᳪ | VEDIC SIGN ANUSVARA BAHIRGOMUKHA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CEB | ᳫ | VEDIC SIGN ANUSVARA VAMAGOMUKHA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CEC | ᳬ | VEDIC SIGN ANUSVARA VAMAGOMUKHA WITH TAIL | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CED | ◌᳭ | VEDIC SIGN TIRYAK | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CEE | ᳮ | VEDIC SIGN HEXIFORM LONG ANUSVARA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CEF | ᳯ | VEDIC SIGN LONG ANUSVARA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF0 | ᳰ | VEDIC SIGN RTHANG LONG ANUSVARA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF1 | ᳱ | VEDIC SIGN ANUSVARA UBHAYATO MUKHA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF2 | ᳲ | VEDIC SIGN ARDHAVISARGA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF3 | ᳳ | VEDIC SIGN ROTATED ARDHAVISARGA | Lo | 6.1 | आरंभ + अनुवर्ती | XID विधेय मानने वाला साझा वैदिक अक्षर, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF4 | ◌᳴ | VEDIC TONE CANDRA ABOVE | Mn | 6.1 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF8 | ◌᳸ | VEDIC TONE RING ABOVE | Mn | 7.0 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+1CF9 | ◌᳹ | VEDIC TONE DOUBLE RING ABOVE | Mn | 7.0 | अनुवर्ती | XID विधेय मानने वाला साझा वैदिक संयोजक चिह्न, जिसके Script_Extensions में Deva स्पष्ट है। |
| U+20F0 | ◌⃰ | COMBINING ASTERISK ABOVE | Mn | 5.1 | अनुवर्ती | XID_Continue संयोजक चिह्न, जिसके स्पष्ट Script_Extensions में Deva है। ASCII asterisk U+002A संकारक रहता है। |
| U+A8E0 | ◌꣠ | COMBINING DEVANAGARI DIGIT ZERO | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E1 | ◌꣡ | COMBINING DEVANAGARI DIGIT ONE | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E2 | ◌꣢ | COMBINING DEVANAGARI DIGIT TWO | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E3 | ◌꣣ | COMBINING DEVANAGARI DIGIT THREE | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E4 | ◌꣤ | COMBINING DEVANAGARI DIGIT FOUR | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E5 | ◌꣥ | COMBINING DEVANAGARI DIGIT FIVE | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E6 | ◌꣦ | COMBINING DEVANAGARI DIGIT SIX | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E7 | ◌꣧ | COMBINING DEVANAGARI DIGIT SEVEN | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E8 | ◌꣨ | COMBINING DEVANAGARI DIGIT EIGHT | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8E9 | ◌꣩ | COMBINING DEVANAGARI DIGIT NINE | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8EA | ◌꣪ | COMBINING DEVANAGARI LETTER A | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8EB | ◌꣫ | COMBINING DEVANAGARI LETTER U | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8EC | ◌꣬ | COMBINING DEVANAGARI LETTER KA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8ED | ◌꣭ | COMBINING DEVANAGARI LETTER NA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8EE | ◌꣮ | COMBINING DEVANAGARI LETTER PA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8EF | ◌꣯ | COMBINING DEVANAGARI LETTER RA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F0 | ◌꣰ | COMBINING DEVANAGARI LETTER VI | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F1 | ◌꣱ | COMBINING DEVANAGARI SIGN AVAGRAHA | Mn | 5.2 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F2 | ꣲ | DEVANAGARI SIGN SPACING CANDRABINDU | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F3 | ꣳ | DEVANAGARI SIGN CANDRABINDU VIRAMA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F4 | ꣴ | DEVANAGARI SIGN DOUBLE CANDRABINDU VIRAMA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F5 | ꣵ | DEVANAGARI SIGN CANDRABINDU TWO | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F6 | ꣶ | DEVANAGARI SIGN CANDRABINDU THREE | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8F7 | ꣷ | DEVANAGARI SIGN CANDRABINDU AVAGRAHA | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8FB | ꣻ | DEVANAGARI HEADSTROKE | Lo | 5.2 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8FD | ꣽ | DEVANAGARI JAIN OM | Lo | 8.0 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8FE | ꣾ | DEVANAGARI LETTER AY | Lo | 11.0 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+A8FF | ◌ꣿ | DEVANAGARI VOWEL SIGN AY | Mn | 11.0 | अनुवर्ती | XID विधेय मानने वाला Devanagari Script संयोजक चिह्न, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |
| U+11B0A | 𑬊 | DEVANAGARI LETTER ALTERNATE DDDA | Lo | 18.0 | आरंभ + अनुवर्ती | XID विधेय मानने वाला Devanagari Script अक्षर, संबंधित मौजूदा व्याकरण सीमाओं के बाहर। |

<a id="existing-character-newly-allowed-at-the-start"></a>

## पहले से स्वीकृत वर्ण जिसे नया आरंभिक स्थान मिला

| कोड बिंदु | दृश्य रूप | Unicode नाम | श्रेणी | व्याख्या |
| --- | --- | --- | --- | --- |
| U+093D | ऽ | DEVANAGARI SIGN AVAGRAHA | Lo | पहले वर्ण के बाद पहले से मान्य। XID_Start और Devanagari Script अब आरंभ में भी अनुमति देते हैं। |

<a id="every-removed-character"></a>

## हर हटाया गया वर्ण

| कोड बिंदु | दृश्य रूप | Unicode नाम | श्रेणी | मौजूदा स्थान | व्याख्या |
| --- | --- | --- | --- | --- | --- |
| U+0953 | ◌॓ | DEVANAGARI GRAVE ACCENT | Mn | अनुवर्ती | XID_Continue सत्य है, पर Script_Extensions का प्रारंभिक मान Inherited है और Deva शामिल नहीं। NFC समतुल्य प्रतिस्थापन नहीं देता। |
| U+0954 | ◌॔ | DEVANAGARI ACUTE ACCENT | Mn | अनुवर्ती | XID_Continue सत्य है, पर Script_Extensions का प्रारंभिक मान Inherited है और Deva शामिल नहीं। NFC समतुल्य प्रतिस्थापन नहीं देता। |

कोई मौजूदा आरंभिक वर्ण नहीं हटता।

<a id="conditional-additions"></a>

## सशर्त जोड़

| कोड बिंदु | Unicode नाम | श्रेणी | व्याख्या |
| --- | --- | --- | --- |
| U+200C | ZERO WIDTH NON-JOINER | Cf | केवल संदर्भगत अपवाद: विराम के बाद और स्वीकृत अक्षर से पहले। सत्यापन के बाद अभिज्ञापक तुलना-कुंजी से हटता है। |
| U+200D | ZERO WIDTH JOINER | Cf | केवल संदर्भगत अपवाद: विराम के बाद और स्वीकृत अक्षर से पहले। सत्यापन के बाद अभिज्ञापक तुलना-कुंजी से हटता है। |

ये नियंत्रण केवल अभिकल्प के मूल-कोड-बिंदु क्रम `accepted letter [U+093C] U+094D JOINER accepted letter` में मान्य हैं। आरंभ, अंत, दोहराव और अन्य स्थान अमान्य हैं। संदर्भ सत्यापित होने के बाद ही तुलना-कुंजियों में दोनों नियंत्रण छोड़े जाते हैं। इसलिए आकृति-भेद पहले घोषित बिना आकृति-भेद वाले अभिज्ञापक से टकरा सकता है। पाठ में वास्तविक नियंत्रण बने रहते हैं।

<a id="exact-script_extensions-evidence-for-the-disputed-cases"></a>

## विवादित मामलों का सटीक Script_Extensions प्रमाण

| कोड बिंदु | XID_Start | XID_Continue | Script_Extensions |
| --- | --- | --- | --- |
| U+02BC | True | True | Beng Cyrl Deva Latn Lisu Thai Toto |
| U+0953 | False | True | Inherited (Script default) |
| U+0954 | False | True | Inherited (Script default) |
| U+20F0 | False | True | Deva Gran Latn |

<a id="normalization-review"></a>

## सामान्यीकरण समीक्षा

निश्चित canonical decomposition, combining-class और composition-exclusion आँकड़ों से सभी 203 बिना शर्त अनुवर्ती वर्ण एकल-वर्ण NFC समुच्चय जाँच में सफल हैं। सभी 41,209 क्रमित युग्म अनुवर्ती-सदस्यता जाँच में सफल हैं। लेखापरीक्षा कोड स्वीकृत समुच्चय सँभालता है; सामान्य Hangul सामान्यीकरण लागू नहीं करता। रूपरेखा में Hangul वर्ण या Hangul canonical decomposition नहीं हैं।

मौजूदा आठ पूर्वसंयोजित नुक़्ता अक्षर आरंभ और अनुवर्ती दोनों में स्वीकार रहते हैं। उनकी NFC तुलना वर्तनी नीचे के मौजूदा स्वीकृत क्रमों में फैलती है।

| मूल | Unicode नाम | NFC तुलना वर्तनी |
| --- | --- | --- |
| U+0958 क़ | DEVANAGARI LETTER QA | U+0915 U+093C |
| U+0959 ख़ | DEVANAGARI LETTER KHHA | U+0916 U+093C |
| U+095A ग़ | DEVANAGARI LETTER GHHA | U+0917 U+093C |
| U+095B ज़ | DEVANAGARI LETTER ZA | U+091C U+093C |
| U+095C ड़ | DEVANAGARI LETTER DDDHA | U+0921 U+093C |
| U+095D ढ़ | DEVANAGARI LETTER RHA | U+0922 U+093C |
| U+095E फ़ | DEVANAGARI LETTER FA | U+092B U+093C |
| U+095F य़ | DEVANAGARI LETTER YYA | U+092F U+093C |

U+0953 और U+0954 स्वयं में सामान्यीकृत होते हैं। उन्हें हटाने का canonical वर्तनी विकल्प नहीं। एकल-वर्ण और युग्म जाँच ये समुच्चय गुण सिद्ध करती हैं; पूर्ण सामान्यीकरण अनुरूपता और निष्पादनकालीन JDK जाँच कार्यान्वयन उपलब्धि में अभी आवश्यक हैं।

<a id="reproducing-the-comparison"></a>

## तुलना दोहराना

जनित्र सुरक्षित आधार व्याकरण सीधे पढ़ता है। आरंभ विधेय `XID_Start ∩ Deva_Script_Extensions − exclusions` है। अनुवर्ती विधेय `XID_Continue ∩ Deva_Script_Extensions − exclusions` से L और M श्रेणियाँ चुनता है, फिर ASCII अंक, देवनागरी अंक और underscore जोड़ता है। अपवर्जन `Default_Ignorable_Code_Point ∪ Bidi_Control` हैं। स्पष्ट Script_Extensions अभिलेख Script के प्रारंभिक मान को प्रतिस्थापित करते हैं। ऐसे अभिलेख के बिना वर्ण अपनी Script संपत्ति लेते हैं।

संस्करणित Unicode निर्देशिका की नीचे की आठ फ़ाइलें लें और repository मूल से चलाएँ।

```sh
python scripts/audit_unicode_identifiers.py --data-dir target/unicode-18-audit --output docs/unicode-identifiers-repertoire-review.md
```

इस प्रतिवेदन के निवेश ब्राउज़र में प्रदर्शित साधारण पाठ फ़ाइलों से UTF-8 पाठ के रूप में सहेजे गए थे। SHA-256 मान नई-पंक्ति अंत सहित उन्हीं स्थानीय प्रतियों की पहचान हैं। ये हैश लेखापरीक्षा स्रोत-इतिहास हैं, विक्रेता-प्रकाशित जाँचयोग नहीं। अलग कूटन या नई-पंक्ति अंत का डाउनलोड समान वर्ण समुच्चय देकर भी अलग फ़ाइल हैश दे सकता है।

| निवेश | स्थानीय निवेश का SHA-256 |
| --- | --- |
| [ReadMe.txt](https://www.unicode.org/Public/18.0.0/ucd/ReadMe.txt) | `b0ea442f29dee90584aacd3665a6e1ce87ffc917a4d31f34e1916d2d6f7f9205` |
| [UnicodeData.txt](https://www.unicode.org/Public/18.0.0/ucd/UnicodeData.txt) | `0736451de439ae7baf1425136617da495e09ee5afbe6e394374db7009ea08950` |
| [DerivedCoreProperties.txt](https://www.unicode.org/Public/18.0.0/ucd/DerivedCoreProperties.txt) | `09c928886a178fcafd93c29e4bd59073a058e5a100b716d425cb563ab50f68c9` |
| [Scripts.txt](https://www.unicode.org/Public/18.0.0/ucd/Scripts.txt) | `0071fd81b6aeae25f6e8bce8efec3066a6476a91b49bdb2f52dc76e817862a6a` |
| [ScriptExtensions.txt](https://www.unicode.org/Public/18.0.0/ucd/ScriptExtensions.txt) | `5c9d34a922f687726f2a8bcf57d49f905987e51f1b21b58c95a00fbe255cec23` |
| [PropList.txt](https://www.unicode.org/Public/18.0.0/ucd/PropList.txt) | `f438f532e8737bb8a2702126cdf9c4af5e357c58c7acf9d9eb2fc7c1a1d955d6` |
| [DerivedNormalizationProps.txt](https://www.unicode.org/Public/18.0.0/ucd/DerivedNormalizationProps.txt) | `98ac7f67d985fe781e317f6182e885e94cabb0c314769e6dd73e48b226931ccd` |
| [DerivedAge.txt](https://www.unicode.org/Public/18.0.0/ucd/DerivedAge.txt) | `58b04334e3a31f9612694bbc3f6bff4a302b7d424565bca9c47e30aa74f8dbac` |

UTF-8 और LF नई-पंक्ति अंत में सहेजे विकोडित आधार व्याकरण का SHA-256 `b164011a7a96fdda2f38d839a2cc55b2f16abf268b9fa3b86452517466bfcae1` है। तुलना केवल अभिज्ञापक खंड पढ़ती है। [स्वीकृत अभिकल्प](unicode-identifiers-design-hi.md) और [लेखापरीक्षा जनित्र](../scripts/audit_unicode_identifiers.py) देखें।

<a id="approved-follow-up"></a>

## स्वीकृत अनुवर्ती निर्णय

स्वीकृत रूपरेखा U+0953/U+0954 को स्पष्ट अनुवर्ती अपवाद रखती है और U+02BC तथा U+20F0 सहित सूचीबद्ध जोड़ स्वीकारती है। अंतिम गणना 102 आरंभ, 205 बिना शर्त अनुवर्ती और दो संदर्भगत जोड़नियंत्रक हैं। अंतिम नियम निर्णय दस्तावेज़ में हैं। ऊपर मूल-सूत्र के विलोपन लेखापरीक्षा इतिहास के रूप में रहते हैं।
