# SPDX-License-Identifier: Apache-2.0
"""Keep regenerated benchmark prose in independent English and Hindi editions."""
from pathlib import Path
import re


COMPARE_TEXT = {
    '# Bhash JVM / .NET / native comparison': '# भाष JVM / .NET / native तुलना',
    '**Initial performance baseline; no compiler/runtime optimizations.**': '**आरंभिक प्रदर्शन आधार; संकलक/निष्पादनकाल अनुकूलन नहीं।**',
    '**Conformance/short run only. Do not use these numbers as a performance baseline.**': '**केवल अनुरूपता/छोटा रन। ये संख्याएँ प्रदर्शन आधार नहीं हैं।**',
    '## Fresh-process startup and deployment': '## नई प्रक्रिया का आरंभ और वितरण',
    'Minimal program, measured from launch to exit. Lower is better. Generated payload excludes installed shared runtimes/SDKs.': 'न्यूनतम क्रमानुदेश, आरंभ-से-निकास मापा। कम बेहतर। जनित सामग्री में स्थापित साझा निष्पादनकाल/SDK नहीं।',
    '| Target | Startup ms | CPU ms | Peak RSS MiB | Application KiB | Compile s |': '| लक्ष्य | आरंभ ms | CPU ms | अधिकतम RSS MiB | अनुप्रयोग KiB | संकलन s |',
    '## Sustained execution': '## सतत निष्पादन',
    'Calls/s are whole workload invocations, including validation/checksum overhead; compare targets within the same row/size. CPU/task is process CPU, including runtime threads, from available measured-phase snapshots. Memory is sampled RSS during measured phases, not live heap. Values are medians across independent process trials.': 'आह्वान/s पूरे काम के आह्वान हैं, सत्यापन/जाँचयोग लागत सहित; उसी पंक्ति/आकार के लक्ष्य मिलाएँ। CPU/कार्य उपलब्ध मापित-चरण प्रतियों का प्रक्रिया CPU है, निष्पादनकाल थ्रेड सहित। स्मृति मापित चरण का नमूना RSS है, जीवित हीप नहीं। मान स्वतंत्र प्रक्रिया रनों की माध्यिकाएँ हैं।',
    '### Small inputs': '### छोटे निवेश', '### Medium inputs': '### मध्यम निवेश', '### Large inputs': '### बड़े निवेश',
    '| Workload | Target | Calls/s ↑ | CPU µs/call ↓ | Measured RSS MiB ↓ | Throughput CV % |': '| कार्य | लक्ष्य | आह्वान/s ↑ | CPU µs/आह्वान ↓ | मापित RSS MiB ↓ | प्रवाह दर CV % |',
    '## Native throughput relative to managed targets': '## प्रबंधित लक्ष्यों की तुलना में native प्रवाह दर',
    'Ratios above 1 mean more completed calls per second for native in this experiment. Ratios below 1 favor the other target. These are ratios of medians, not confidence intervals or causal explanations.': '1 से बड़े अनुपात इस प्रयोग में native के अधिक पूरे आह्वान/सेकंड हैं। 1 से छोटे अनुपात दूसरे लक्ष्य के पक्ष में। ये माध्यिका अनुपात हैं, विश्वास अंतराल या कारण व्याख्या नहीं।',
    '| Workload | Size | Native / JVM | Native / .NET |': '| कार्य | आकार | Native / JVM | Native / .NET |',
    '## Compilation scaling': '## संकलन विस्तार',
    'New output directory per trial; package/filesystem caches are warm. CPU includes waited-for backend subprocesses. Peak RSS is the largest process high-water value, not simultaneous summed tree memory.': 'प्रति रन नई निर्गम निर्देशिका; संकुल/फ़ाइल-तंत्र कैश गरम हैं। CPU में प्रतीक्षित पश्चांत उपप्रक्रियाएँ हैं। अधिकतम RSS सबसे बड़ा प्रक्रिया high-water मान है, एकसाथ पूरे प्रक्रिया-वृक्ष की स्मृति का योग नहीं।',
    '| Files | Target | Compile s | Compile CPU s | Compiler peak MiB | Application KiB |': '| फ़ाइलें | लक्ष्य | संकलन s | संकलन CPU s | संकलक अधिकतम MiB | अनुप्रयोग KiB |',
    '## Interpretation and limits': '## अर्थ और सीमाएँ',
    '- Shared hosted hardware, runtime heuristics and fixed warm-up windows limit generalization. Repeat on dedicated hardware before accepting an optimization; review per-batch rates for JIT stabilization.': '- साझा होस्ट हार्डवेयर, निष्पादनकाल अनुमानी नियम और निश्चित पूर्वतापन अवधि सामान्य निष्कर्ष सीमित करते हैं। अनुकूलन स्वीकारने से पहले समर्पित हार्डवेयर पर दोहराएँ; JIT स्थिरता के लिए प्रति-समूह दर देखें।',
    '- File tests use buffered warm-cache UTF-8 I/O; no physical-disk/fsync claim is made.': '- फ़ाइल परीक्षण बफ़रयुक्त गरम-कैश UTF-8 निवेश/निर्गम लेते हैं; भौतिक डिस्क/fsync का दावा नहीं।',
    '- Overall process CPU/time includes startup and warm-up. Use sustained throughput and measured CPU/task for equivalent useful work.': '- कुल प्रक्रिया CPU/समय में आरंभ/पूर्वतापन हैं। समान उपयोगी काम के लिए सतत प्रवाह दर और मापित CPU/कार्य लें।',
    '- JVM uses Java 17-compatible bytecode/default JIT; CLR uses framework-dependent .NET 10 Release/default tiering; native uses LLVM -O2 and the existing collector.': '- JVM में Java 17-संगत बाइटकोड/सामान्य JIT; CLR में framework-dependent .NET 10 Release/सामान्य tiering; native में LLVM -O2 और मौजूदा संग्रहक।',
    '- RSS includes runtime/JIT/stacks/mapped pages. It is not PSS/USS, exclusive heap occupancy, total installation size or allocation rate.': '- RSS में निष्पादनकाल/JIT/स्टैक/mapped पृष्ठ हैं। यह PSS/USS, अनन्य हीप भराव, कुल स्थापना आकार या आवंटन दर नहीं।',
    '- Native GC counters are in separate untimed diagnostic logs. Comparable allocation bytes and GC pause distributions are not yet measured; forced-GC safety settings are absent from timings.': '- Native GC गणक अलग अमापित निदान लेखों में हैं। तुलनीय आवंटन बाइट और GC विराम वितरण अभी नहीं मापे; मापन में बलपूर्वक-GC सुरक्षा विकल्प नहीं।',
    '- Seven trials support descriptive medians, min/max and CV; this report does not invent p95/p99 values or declare statistically significant wins.': '- सात रन वर्णनात्मक माध्यिका, न्यूनतम/अधिकतम और CV देते हैं; प्रतिवेदन p95/p99 नहीं गढ़ता या सांख्यिकीय महत्त्वपूर्ण जीत घोषित नहीं करता।',
    '- Full source hashes, exact tool versions, launch-floor observations, effective configuration and CPU snapshot coverage accompany the raw data.': '- मूल आँकड़ों के साथ पूर्ण स्रोत हैश, सटीक उपकरण संस्करण, आरंभ न्यूनतम-लागत अवलोकन, प्रभावी विन्यास और CPU प्रति कवरेज हैं।',
}


def localize_compare(text):
    lines = []
    for line in text.splitlines():
        if line in COMPARE_TEXT:
            translated = COMPARE_TEXT[line]
        elif not line or line.startswith('|'):
            translated = line  # Numeric observations and workload/target IDs.
        elif line.startswith('Compiler SHA-256: '):
            translated = line.replace('Compiler SHA-256: ', 'संकलक SHA-256: ', 1)
        elif line.startswith('Host: '):
            translated = re.sub(r'^Host: (.*?) · CPU: (.*?) · logical CPUs: (\d+)$',
                                r'होस्ट: \1 · CPU: \2 · तार्किक CPU: \3', line)
        elif line.startswith('Trials: '):
            translated = re.sub(r'^Trials: (\d+) process launches per case/target; (\d+) fresh-output compilations\. Each sustained trial warms up for (\d+) ms in the same process, then measures (\d+) × (\d+) ms batches\.$',
                                r'रन: प्रति मामला/लक्ष्य \1 प्रक्रिया आरंभ; \2 नए-निर्गम संकलन। हर सतत रन उसी प्रक्रिया में \3 ms पूर्वतापन के बाद \4 × \5 ms समूह मापता है।', line)
        elif line.startswith('Validated cases: '):
            translated = re.sub(r'^Validated cases: (\d+); runtime trials: (\d+); compile trials: (\d+)\. Every result passed an independent deterministic checksum\.$',
                                r'सत्यापित मामले: \1; निष्पादन रन: \2; संकलन रन: \3। हर परिणाम स्वतंत्र निश्चित जाँचयोग में सफल।', line)
        elif line.startswith('[Measurement run and downloadable raw artifacts]('):
            translated = line.replace('[Measurement run and downloadable raw artifacts]', '[मापन रन और डाउनलोड मूल कलाकृतियाँ]', 1)
        elif line.startswith('Observer launch floor '):
            translated = re.sub(r'^Observer launch floor \(`/bin/true`, seven trials\): median ([0-9.]+) ms\. It is recorded, not subtracted\. Tiny timing differences and missing/zero kernel RSS readings are inconclusive\.$',
                                r'पर्यवेक्षक आरंभ न्यूनतम लागत (`/bin/true`, सात रन): माध्यिका \1 ms। दर्ज है, घटाई नहीं। बहुत छोटे समय अंतर और अनुपस्थित/शून्य kernel RSS निष्कर्षहीन हैं।', line)
        elif line.startswith('Throughput CV >10%: '):
            translated = line.replace('Throughput CV >10%: ', 'प्रवाह दर CV >10%: ', 1).replace(' cases. ', ' मामले। ', 1)
            translated = translated.replace('Repeat these observations before drawing conclusions: ', 'निष्कर्ष से पहले ये अवलोकन दोहराएँ: ', 1)
            translated = translated.replace('No cases crossed this descriptive noise flag.', 'किसी मामले ने यह वर्णनात्मक अस्थिरता संकेत पार नहीं किया।')
        else:
            raise ValueError('Missing benchmark translation: ' + line)
        if translated == line and line and not line.startswith('|') and line not in COMPARE_TEXT:
            raise ValueError('Benchmark template changed: ' + line)
        lines.append(translated)
    return '\n'.join(lines).rstrip() + '\n'


PUBLISH_TEXT = {
    '# Prebuilt browser host: controlled before/after comparison': '# पूर्वनिर्मित ब्राउज़र होस्ट: नियंत्रित पहले/बाद तुलना',
    '**These are controlled loopback measurements, not a new public Edge/WAN measurement.** The live baseline remains in `benchmarks/playground-profiling/report.md`. No network compression or throttling is applied here. Baseline runs precede prebuilt runs; warming and hosted-runner variability limit extrapolation to other machines.': '**ये नियंत्रित loopback मापन हैं, नया सार्वजनिक Edge/WAN मापन नहीं।** सजीव आधार `benchmarks/playground-profiling/report-hi.md` में है। यहाँ नेटवर्क संपीड़न/मंदन नहीं। आधार रन पूर्वनिर्मित रनों से पहले; पूर्वतापन और hosted runner परिवर्तनशीलता दूसरे होस्टों के निष्कर्ष सीमित करते हैं।',
    '## Publishing profile': '## प्रकाशन प्रोफ़ाइल',
    '| Operation | Elapsed seconds |': '| कार्य | बीते सेकंड |',
    '## End-to-end summaries': '## आरंभ-से-अंत सारांश',
    '| Case | Samples per path | Baseline seconds | Prebuilt seconds |': '| मामला | प्रति मार्ग नमूने | आधार सेकंड | पूर्वनिर्मित सेकंड |',
    'Values are medians. A source miss requires compilation; it does not imply an empty HTTP cache. The first case uses a fresh browser context. Later source misses can reuse shared runtime URLs in the prebuilt path. Cached reruns reuse the compiled program while creating a fresh worker/runtime.': 'मान माध्यिकाएँ हैं। स्रोत अनुपलब्धता में संकलन चाहिए; खाली HTTP कैश सिद्ध नहीं। पहला मामला नया ब्राउज़र संदर्भ लेता है। बाद की स्रोत अनुपलब्धता पूर्वनिर्मित मार्ग के साझा निष्पादनकाल URL फिर ले सकती है। कैश दोहराव नया worker/निष्पादनकाल बनाते हुए संकलित क्रमानुदेश फिर लेते हैं।',
    'Per-publish SDK task times (milliseconds); nested targets overlap and are not added to these task durations.': 'प्रति-publish SDK कार्य समय (मिलीसेकंड); अंतर्निहित लक्ष्य अतिव्यापित हैं और इन कार्य अवधियों में नहीं जोड़े जाते।',
    '| Sample | Restore | C# compile | Trimming | Brotli | Gzip | WebCIL |': '| नमूना | Restore | C# संकलन | छँटाई | Brotli | Gzip | WebCIL |',
    'Host preparation happens once per image. Program-only builds skip MSBuild, restore, runtime publishing, trimming, WebCIL conversion and compression. Queue/build durations below are monotonic server timings; cached samples report the original build duration, not another compilation.': 'प्रति image होस्ट एक बार तैयार है। केवल-क्रमानुदेश निर्माण MSBuild, restore, निष्पादनकाल प्रकाशन, छँटाई, WebCIL रूपांतरण और संपीड़न छोड़ते हैं। नीचे कतार/निर्माण एकदिश सर्वर समय हैं; कैश नमूने मूल निर्माण अवधि बताते हैं, नया संकलन नहीं।',
    '## Run-to-output samples': '## Run-से-निर्गम नमूने',
    '| Path | Sample | Total s | Ready API s | Queue ms | Build ms | Frame s | Worker initialization s | Running → output s | Asset request span s | Reported HTTP response bytes |': '| मार्ग | नमूना | कुल s | तैयार API s | कतार ms | निर्माण ms | फ्रेम s | worker आरंभ s | Running → निर्गम s | संसाधन अनुरोध अवधि s | बताए HTTP उत्तर बाइट |',
    'The ready API interval includes the existing one-second polling delay. Frame and worker intervals follow readiness; worker initialization includes program download/loading and runtime startup. Asset downloads overlap initialization, so they are not added as another elapsed phase. Running → output includes buffered program execution and result delivery. Response-size counters are not physical wire-byte measurements; use network-panel cache flags and transfer sizes for public-WAN bandwidth claims. Raw resource events, API events and timing data remain alongside this report.': 'तैयार API अंतराल में मौजूदा एक-सेकंड स्थिति-जाँच विलंब है। फ्रेम/worker अंतराल तत्परता के बाद; worker आरंभ में क्रमानुदेश डाउनलोड/लोड और निष्पादनकाल आरंभ हैं। संसाधन डाउनलोड आरंभ से अतिव्यापित हैं, इसलिए अतिरिक्त चरण न जोड़ें। Running → निर्गम में बफ़रयुक्त निष्पादन/परिणाम वितरण है। उत्तर-आकार गणक वास्तविक तार-बाइट मापन नहीं; सार्वजनिक WAN दावे में नेटवर्क फलक कैश ध्वज/स्थानांतरण आकार लें। मूल संसाधन/API घटनाएँ और समय आँकड़े साथ सुरक्षित हैं।',
    '## Download and compatibility tradeoff': '## डाउनलोड और संगतता का संतुलन',
    'The prepared host retains library code for future programs by disabling managed trimming. Its first download can be larger than the source-specific trimmed application. Versioned runtime URLs permit reuse across different programs; runtime state itself is never reused. The original standalone publisher remains available.': 'तैयार होस्ट प्रबंधित छँटाई बंद करके भावी क्रमानुदेशों का संहिता कोड रखता है। पहला डाउनलोड स्रोत-विशिष्ट छँटे अनुप्रयोग से बड़ा हो सकता है। संस्करणित निष्पादनकाल URL अलग क्रमानुदेशों में फिर लिए जा सकते हैं; निष्पादनकाल अवस्था कभी साझा नहीं। मूल स्वतंत्र publisher उपलब्ध रहता है।',
    'Full browser semantic tests exercise both paths, including collections, generics, records, exceptions, conversions and the standard library. Playground tests cover source diagnostics, cached static-state isolation, execution-origin asset isolation, Stop during download/execution, output limits and recovery. The container check uses a non-root, read-only container with outbound networking disabled.': 'पूर्ण ब्राउज़र अर्थगत परीक्षण दोनों मार्गों में संग्रह, प्राचलित प्रकार, अभिलेख, अपवाद, रूपांतरण और मानक संहिता जाँचते हैं। Playground परीक्षण स्रोत निदान, कैश स्थैतिक-अवस्था पृथक्करण, निष्पादन-origin संसाधन पृथक्करण, डाउनलोड/निष्पादन में Stop, निर्गम सीमा/सुधार जाँचते हैं। कंटेनर जाँच गैर-root केवल-पठन कंटेनर, बाहरी नेटवर्क बंद रखकर लेती है।',
}


def localize_publish(text):
    lines = []
    labels = {'First Hello in a fresh browser': 'नए ब्राउज़र का पहला Hello',
              'Hello source misses': 'Hello स्रोत अनुपलब्धता', 'Hello cached reruns': 'Hello कैश दोहराव',
              'Loop source miss': 'चक्र स्रोत अनुपलब्धता', 'Loop cached reruns': 'चक्र कैश दोहराव'}
    environment_suffix = '. Each path uses a fresh browser context and a fresh service cache. All twenty runs check the expected output. A cached run still starts a new runtime and worker.'
    for line in text.splitlines():
        if line in PUBLISH_TEXT:
            translated = PUBLISH_TEXT[line]
        elif not line:
            translated = line
        elif line.startswith('|'):
            cells = [labels.get(cell.strip(), cell.strip()).replace('not exposed', 'उपलब्ध नहीं')
                     for cell in line.strip('|').split('|')]
            translated = '| ' + ' | '.join(cells) + ' |'
        elif line.startswith('Changed Hello programs: '):
            translated = re.sub(r'^Changed Hello programs: median Run-to-output \*\*([0-9.]+) s → ([0-9.]+) s\*\* \(\*\*([0-9.]+)% lower\*\*, ([0-9.]+)× as fast in this test\)\.$',
                                r'बदले Hello क्रमानुदेश: Run-से-निर्गम माध्यिका **\1 s → \2 s** (**\3% कम**, इस परीक्षण में \4× तेज़)।', line)
        elif line.endswith(environment_suffix):
            translated = line[:-len(environment_suffix)] + '। हर मार्ग नया ब्राउज़र संदर्भ/सेवा कैश लेता है। सभी बीस रन अपेक्षित निर्गम जाँचते हैं। कैश रन भी नया निष्पादनकाल और worker शुरू करता है।'
        elif line.startswith('SDK: '):
            translated = line.replace('; platform: ', '; मंच: ', 1).replace('; logical CPUs: ', '; तार्किक CPU: ', 1)
        elif line.startswith('Compiler SHA-256: '):
            translated = line.replace('Compiler SHA-256: ', 'संकलक SHA-256: ', 1)
        else:
            raise ValueError('Missing publishing-profile translation: ' + line)
        if translated == line and line and not line.startswith('|') and line not in PUBLISH_TEXT:
            raise ValueError('Publishing-profile template changed: ' + line)
        lines.append(translated)
    return '\n'.join(lines).rstrip() + '\n'


def write_editions(path, english, hindi):
    """Retain the requested English URL and place its counterpart alongside it."""
    path = Path(path)
    other = path.with_name(path.stem + '-hi' + path.suffix)
    for output, text, switch in ((path, english, f'[हिन्दी संस्करण]({other.name})'),
                                  (other, hindi, f'[English edition]({path.name})')):
        lines = text.splitlines()
        lines[1:1] = ['', switch]
        output.write_text('\n'.join(lines).rstrip() + '\n', encoding='utf-8', newline='\n')
