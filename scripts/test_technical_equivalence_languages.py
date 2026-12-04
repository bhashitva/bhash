# SPDX-License-Identifier: Apache-2.0
"""Guard technical material that link and fenced-example checks cannot detect."""
from collections import Counter
import json
from pathlib import Path
import unittest

import mistune

ROOT = Path(__file__).resolve().parents[1]


def structure(nodes):
    result = Counter()
    for node in nodes:
        result[node['type']] += 1
        result.update(structure(node.get('children', [])))
    return result


class TechnicalEquivalenceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        parse = mistune.create_markdown(renderer='ast', plugins=['table', 'strikethrough'])
        cls.pairs = json.loads((ROOT / 'docs/i18n/pairs.json').read_text(encoding='utf-8'))['pairs']
        cls.counts = {path: structure(parse((ROOT / path).read_text(encoding='utf-8')))
                      for pair in cls.pairs for path in pair.values()}

    def test_every_translation_preserves_table_and_row_counts(self):
        for pair in self.pairs:
            for kind in ('table', 'table_row'):
                with self.subTest(document=pair['en'], structure=kind):
                    self.assertEqual(self.counts[pair['en']][kind], self.counts[pair['hi']][kind])

    def test_interleaved_summary_removal_preserves_reference_lists(self):
        references = {'docs/objects.md', 'docs/web-applications.md', 'docs/async-io.md',
                      'docs/collections.md', 'editors/vscode/README.md'}
        for pair in self.pairs:
            if pair['en'] in references:
                with self.subTest(document=pair['en']):
                    self.assertEqual(self.counts[pair['en']]['list_item'],
                                     self.counts[pair['hi']]['list_item'])


if __name__ == '__main__':
    unittest.main()
