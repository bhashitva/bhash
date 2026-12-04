# Bhashitva GA4

[English edition](README.md)

साझा वेब-स्ट्रीम Measurement ID: `G-J31MR361WE` (सार्वजनिक पहचानकर्ता, रहस्य नहीं)।

`bhash-analytics.js` bhashitva.org, play.bhashitva.org और chess.bhashitva.org का प्रामाणिक टैग है। विकास होस्ट और run.bhashitva.org पर यह बंद है और ब्राउज़र Do Not Track / Global Privacy Control का पालन करता है। यह साझा bhashitva.org कुकी डोमेन उपयोग करता, Google Signals और विज्ञापन वैयक्तिकरण बंद करता और `site_area` मान website, playground या chess भेजता है।

पृष्ठ संदर्भ में केवल pathname और सीमित utm_source/utm_medium/utm_campaign मान आते हैं। साझा-कोड खंड, अन्य query क्षेत्र, स्रोत, निवेश, निष्पादन निर्गम, त्रुटियाँ और शतरंज स्थितियाँ अपने घटना क्षेत्र नहीं हैं। घटना आवरण केवल परिगणित प्राचल स्वीकार करता है; मुक्त पाठ कभी न जोड़ें। ब्राउज़र गोपनीयता ध्वज, अवरोधक और कुकी विकल्प मापा यातायात घटा सकते हैं। दूसरा टैग जोड़ने के बजाय टैग प्रारंभन से पहले साइट का सहमति प्रबंधक जोड़ें। इस ID के लिए Site Kit/GTM साथ न जोड़ें।

<a id="installation"></a>

## स्थापना (Installation)

- WordPress: `bhash-analytics.php` और `bhash-analytics.js` सीधे `wp-content/mu-plugins/` में रखें। सार्वजनिक पृष्ठों को टैग मिलता है; प्रवेश किए उपयोगकर्ताओं को नहीं।
- Playground: playground में `npm run build` स्क्रिप्ट की प्रति बनाता है; index.html उसे लोड करता है। Java सर्वर नामित Google स्क्रिप्ट और संग्रह endpoints केवल संपादक origin पर अनुमत करता है; निष्पादन-origin पृथक्करण नहीं बदलता।
- Chess: JS को परिनियोजित index.html के पास रखें; समीक्षा किए परिनियोजित अनुप्रयोग पर `chess-analytics.patch` लागू करें। पैच स्क्रिप्ट संदर्भ और खेल घटनाएँ जोड़ता है, स्थिति या चाल इतिहास भेजे बिना। वितरण के साथ शतरंज स्रोत भंडार के अपने लाइसेंस/सूचनाएँ रखें।

`chess_game_start` नए पृष्ठ/खेल में पहली सफल चाल के बाद उठता है, फिर शुरू किए खेल में भी। `chess_game_complete` ऐसे खेल सत्र में अधिकतम एक बार, सफल चाल से समाप्त स्थिति मिलने पर उठता है। केवल अंतिम FEN लोड होना खेल समाप्ति नहीं गिना जाता। `chess_restart` बटन क्रियाएँ गिनता है।

<a id="existing-vps-pilot"></a>

## मौजूदा VPS प्रारंभिक परीक्षण (Existing VPS Pilot)

प्रारंभिक परीक्षण अपनी मौजूदा ऑफ़लाइन संकलक इमेज रख सकता है। playground/, deploy/analytics/, src/main/antlr4/Bhash.g4, LICENSE, NOTICE और LICENSING.md सहित पिन किया स्रोत प्रकाशन निकालें। उस प्रकाशन में playground/ के भीतर `npm ci` और `npm run build` चलाएँ। फिर चलाएँ:

```sh
bash RELEASE/deploy/analytics/activate-playground.sh /opt/bhash RELEASE
```

यह stack विन्यास का बैकअप लेता, नया अग्रभाग केवल-पठनीय mount करता और पुराने Java सर्वर के लिए gateway CSP override उपयोग करता है। संकलक फिर बनाए बिना कंटेनर पुनः बनाने से पहले Caddy सत्यापित होता है। संक्षिप्त पुनः आरंभ होगा; मौजूदा अस्थायी संकलन परिणाम फिर बनाने पड़ सकते हैं। वापसी के लिए compose.override.yaml का नाम बदलकर हटाएँ और `docker compose up -d --no-build` चलाएँ। मूल इमेज और Caddyfile रहते हैं। भविष्य का पूरा इमेज पुनर्निर्माण अग्रभाग और CSP सीधे शामिल करता है; प्रारंभिक override केवल उसी समीक्षा किए परिनियोजन के भाग के रूप में हटाएँ।

<a id="account-configuration-and-verification"></a>

## खाता विन्यास और सत्यापन (Account Configuration and Verification)

GA4 वेब स्ट्रीम में तीनों होस्ट पर यही एक ID उपयोग करें। कुकी Domain=.bhashitva.org सत्यापित करें और सामान्य ब्राउज़िंग में Reports > Realtime देखें। होस्टनाम विवरण के लिए अंतर्निर्मित Host name आयाम उपयोग करें। आवश्यकता पर `site_area`, `destination`, `mode`, `example`, `outcome` और `stage` घटना-कार्यक्षेत्र वाले अपने आयाम पंजीकृत करें। उपयोगी हो तो `donation_click` प्रमुख घटना करें; यह रुचि दर्ज करता है, पूरा दान नहीं। दोहरे page-view टैग न बनाएँ।

स्थापना में उन्नत Site search, Form interactions, Outbound clicks और ब्राउज़र-इतिहास page views बंद किए गए: खोज और फ़ॉर्म सामग्री इस मापन के इच्छित कार्यक्षेत्र से बाहर हैं। अपने `resource_click` और `donation_click` पूरे लक्ष्य URL के बजाय निश्चित श्रेणियाँ उपयोग करते हैं। विज्ञापन सुविधाएँ बंद रखें। लिंक attribution के लिए सीमाबद्ध डोमेन नियमित व्यंजक bhashitva.org, www.bhashitva.org, play.bhashitva.org और chess.bhashitva.org शामिल करता है; जाँचें कि नेविगेशन में वही आगंतुक कुकी बनी रहती है।

अपने घटनाक्रम: playground_run, playground_compile_success, playground_run_complete (success/error), playground_run_failed (compile), playground_stop, playground_example_select, playground_download, playground_share, chess_game_start, chess_game_complete, chess_restart, donation_click, resource_click।

भंडार की मुख्य निर्देशिका से `node --test scripts/analytics_test.cjs` चलाएँ। परीक्षण URL हटाना, अनुमत घटना मान, दोहरा प्रारंभन, गोपनीयता अस्वीकृति और विकास/निष्पादन होस्ट पर रोक सत्यापित करते हैं। प्रत्येक परिनियोजन के बाद ब्राउज़र और Realtime जाँच अब भी आवश्यक हैं।

<a id="deployment-record-2026-10-26"></a>

## परिनियोजन अभिलेख (Deployment Record, 2026-10-26)

- WordPress: दो must-use प्लगइन फ़ाइलें जोड़ीं; सार्वजनिक मुखपृष्ठ में स्क्रिप्ट शामिल होना जाँचा।
- Chess: index.html/app.js और साझा टैग बदले; वैध e2-e4 चाल पूरी हुई। स्रोत bhashitva/js-chess-engine की bhash शाखा, commit fe559bda58b8346e72c598a95784c017c5681f7d में है। उसका निर्माण टैग वितरण फ़ाइलों में कॉपी करता है।
- Playground: commit 279425934e1915602e162441b1a0a4f915fe30d7 का अग्रभाग `/opt/bhash/analytics-release-2794259` पर केवल-पठनीय analytics-web mount से परिनियोजित हुआ। संकलक 8180c48 पर रहता है। Caddy सत्यापित, सेवा स्वस्थ, hello प्रोग्राम स्थिति 0 पर समाप्त हुआ।
- वापसी विन्यास: /opt/bhash/analytics-backup-20261026T135738Z।
- GA4 खाता 335743816, property 466329429, stream 9915340912; ID UI में सत्यापित हुई। डोमेन नियम और उन्नत मापन settings सहेजी गईं। टैग UI ने डेटा भेजना बताया।

Realtime सत्यापन ने Bhash Playground और Bhash Chess page views, playground_run, playground_compile_success, playground_run_complete और chess_game_start की पुष्टि की। छह घटना-कार्यक्षेत्र आयाम सहेजे गए: site_area, destination, mode, example, outcome और stage। सार्वजनिक WordPress टैग शामिल होना जाँचा गया; प्रवेश किए WordPress आगंतुक जानबूझकर बाहर हैं।
