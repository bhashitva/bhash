# SPDX-License-Identifier: Apache-2.0
import hashlib
import contextlib
import io
import json
from pathlib import Path
import re
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'benchmarks'))
from compare import render
from report_languages import localize_compare, write_editions
from analyze_playground_performance import analyze


class BenchmarkLanguageTest(unittest.TestCase):
    def test_comparison_regeneration_covers_full_and_noisy_profiles(self):
        data = {'configuration': {'trials': 7, 'compile_trials': 3, 'warmup_ms': 1500,
                                 'batch_ms': 300, 'batches': 5},
                'environment': {'platform': 'test OS', 'cpu': 'test CPU', 'logical_cpus': 4,
                                'observer_launch_wall_s': [0.001] * 7},
                'compiler_sha256': 'a' * 64, 'results': []}
        for target in ('jvm', 'clr', 'native'):
            for name, size in (('startup', 'minimal'), ('math', 'small'), ('project', 'small')):
                keys = ('wall_s', 'cpu_s', 'peak_rss_bytes', 'compile_wall_s', 'compile_cpu_s',
                        'compile_peak_rss_bytes', 'measured_cpu_s_per_call', 'measured_rss_median_bytes', 'calls_per_s')
                data['results'].append({'name': name, 'size': size, 'target': target, 'files': 11,
                                        'application_bytes': 1024, 'runtime': [{}] * 7, 'compile': [{}] * 3,
                                        'summary': {key: {'median': 1, 'cv_percent': 12} for key in keys}})
        english = render(data, 'https://example.org/run')
        hindi = localize_compare(english)
        self.assertIn('आरंभिक प्रदर्शन आधार', hindi)
        self.assertIn('माध्यिका 1.000 ms', hindi)
        self.assertIn('math/small/native (12.0%)', hindi)
        self.assertIn('https://example.org/run', hindi)
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / 'comparison.md'
            write_editions(path, english, hindi)
            self.assertIn('[हिन्दी संस्करण](comparison-hi.md)', path.read_text(encoding='utf-8'))
            self.assertIn('[English edition](comparison.md)', path.with_name('comparison-hi.md').read_text(encoding='utf-8'))

    def test_publish_report_generates_two_editions_from_saved_measurements(self):
        with tempfile.TemporaryDirectory() as temporary:
            folder = Path(temporary) / 'measurements'; folder.mkdir()
            publish = Path(temporary) / 'publish'; publish.mkdir()
            runs = []
            labels = ['hello-cold-1', 'hello-cold-2', 'hello-cold-3', 'hello-warm-1',
                      'hello-warm-2', 'hello-warm-3', 'cpu-cold', 'cpu-warm-1', 'cpu-warm-2', 'cpu-warm-3']
            for kind in ('baseline', 'prebuilt'):
                resources = []
                for i, label in enumerate(labels):
                    click = i * 10000
                    runs.append({'kind': kind, 'label': label, 'click': click, 'timeOrigin': 1000,
                                 'output': click + (500 if kind == 'baseline' else 400),
                                 'api': [{'t': click + 100, 'job': {'status': 'ready',
                                          'timings': {'queueMs': 1, 'compileMs': 2}}}],
                                 'messages': [{'type': 'ready', 't': click + 120},
                                              {'type': 'running', 't': click + 150}]})
                    resources.append({'timing': {'startTime': 1000 + click + 100, 'responseEnd': 10},
                                      'sizes': {'responseBodySize': 1, 'responseHeadersSize': 2}})
                (folder / (kind + '-resources.json')).write_text(json.dumps(resources), encoding='utf-8')
            (folder / 'measurements.json').write_text(json.dumps({'runs': runs, 'environment': 'Test OS'}), encoding='utf-8')
            (publish / 'results.json').write_text(json.dumps({'sdk': '10.0', 'platform': 'Test OS',
                    'logicalCPUs': 4, 'compilerSHA256': 'b' * 64,
                    'runs': [{'label': 'baseline-' + str(i), 'seconds': 1} for i in range(3)]}), encoding='utf-8')
            for i in range(3):
                log = publish / ('baseline-' + str(i)); log.mkdir()
                (log / 'publish.log').write_text('Task Performance Summary:\n1 ms RestoreTask 1 calls\n', encoding='utf-8')
            with contextlib.redirect_stdout(io.StringIO()):
                analyze(publish, folder)
            english = (folder / 'comparison.md').read_text(encoding='utf-8')
            hindi = (folder / 'comparison-hi.md').read_text(encoding='utf-8')
            self.assertIn('controlled before/after comparison', english)
            self.assertIn('नियंत्रित पहले/बाद तुलना', hindi)
            self.assertIn('**0.500 s → 0.400 s**', hindi)
            self.assertNotIn('A cached run still starts', hindi)
            summary = json.loads((folder / 'summary.json').read_text(encoding='utf-8'))
            self.assertEqual(len(summary['rows']), 20)

    def test_documentation_and_unchanged_evidence_match_manifests(self):
        for suffix in ('', '/after-prebuilt'):
            folder = ROOT / ('benchmarks/playground-profiling' + suffix)
            for line in (folder / 'SHA256SUMS').read_text(encoding='utf-8').splitlines():
                digest, name = line.split('  ', 1)
                with self.subTest(folder=suffix, name=name):
                    self.assertEqual(hashlib.sha256((folder / name).read_bytes()).hexdigest(), digest)

    def test_translated_tables_retain_every_recorded_number(self):
        for suffix in ('', '/after-prebuilt'):
            folder = ROOT / ('benchmarks/playground-profiling' + suffix)
            def numbers(name):
                tables = '\n'.join(line for line in (folder / name).read_text(encoding='utf-8').splitlines()
                                   if line.startswith('|'))
                return re.findall(r'[0-9][0-9,.]*', tables)
            with self.subTest(folder=suffix):
                self.assertEqual(numbers('report.md'), numbers('report-hi.md'))


if __name__ == '__main__':
    unittest.main()
