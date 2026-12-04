# SPDX-License-Identifier: Apache-2.0
from pathlib import Path
import subprocess
import sys
import unittest

from unicode_review_languages import ROOT, review_editions


class UnicodeReviewLanguageTest(unittest.TestCase):
    def test_profile_generator_does_not_require_book_dependencies(self):
        result = subprocess.run([sys.executable, '-S', str(ROOT / 'scripts/generate_identifier_profile.py'), '--help'],
                                capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn('--data-dir', result.stdout)

    def test_regeneration_preserves_both_editions_and_audit_data(self):
        path = Path('docs/unicode-identifiers-repertoire-review.md')
        english = (ROOT / path).read_text(encoding='utf-8')
        raw = english.replace('\n\n[हिन्दी संस्करण](unicode-identifiers-repertoire-review-hi.md)', '', 1)
        editions = review_editions(raw, path)
        for output, actual in editions.items():
            self.assertEqual(actual, (ROOT / output).read_text(encoding='utf-8'))
        hindi = editions[path.with_name(path.stem + '-hi.md')]
        for token in ('U+11B0A', 'DEVANAGARI LETTER ALTERNATE DDDA', '41,209',
                      'b164011a7a96fdda2f38d839a2cc55b2f16abf268b9fa3b86452517466bfcae1'):
            self.assertIn(token, hindi)

    def test_new_narrative_requires_a_translation(self):
        with self.assertRaisesRegex(ValueError, 'Missing Hindi Unicode audit text'):
            review_editions('# New untranslated report\n', Path('report.md'))


if __name__ == '__main__':
    unittest.main()
