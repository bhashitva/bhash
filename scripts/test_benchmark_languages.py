# SPDX-License-Identifier: Apache-2.0
import hashlib
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]


class BenchmarkLanguageTest(unittest.TestCase):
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
