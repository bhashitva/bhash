# SPDX-License-Identifier: Apache-2.0
import unittest
from finalize_release_catalog import finalize, record_playground
from sync_release_docs import SECTIONS


class CatalogPublicationTest(unittest.TestCase):
    def test_frontend_patch_keeps_compiler_and_other_packages_unchanged(self):
        catalog = finalize(self.catalog(), self.metadata())
        metadata = {'isDraft': False, 'publishedAt': '2026-12-12T09:10:11Z'}
        actual = record_playground(catalog, '1.0.1', metadata)
        self.assertIn('[1.0.1](https://github.com/bhashitva/bhash/releases/tag/playground-1.0.1) | 2026-12-12 09:10', actual)
        self.assertIn('bhash-playground-1.0.1-linux-amd64.tar.gz', actual)
        self.assertEqual(record_playground(actual, '1.0.1', metadata), actual)
        self.assertEqual(actual.count('2026-12-10 17:23'), 6)
        with self.assertRaises(ValueError):
            record_playground(actual, '1.0.0', metadata)
        with self.assertRaises(ValueError):
            record_playground(catalog, '1.0.1', metadata | {'isDraft': True})

    def catalog(self):
        rows = '\n'.join(f'## {title}\n| [1.0.0](https://github.com/a/b/releases/tag/{key}) | Pending publication | file |'
                         for key, title in SECTIONS.items())
        return rows + '\n## English programming book\n| [1.0.0](https://github.com/a/b/releases/tag/compiler) | Pending publication | book |\n'

    def metadata(self):
        return {key: {'isDraft': False, 'publishedAt': '2026-12-10T17:23:45Z'} for key in SECTIONS}

    def test_uses_publication_times_for_packages_and_matching_book_rows(self):
        actual = finalize(self.catalog(), self.metadata())
        self.assertNotIn('Pending publication', actual)
        self.assertEqual(actual.count('2026-12-10 17:23'), 6)
        self.assertEqual(finalize(actual, {}), actual)

    def test_drafts_and_absent_publication_times_never_become_published_rows(self):
        for changed in ({'isDraft': True}, {'publishedAt': None}, {'publishedAt': '2026-12-10T17:23:45'}):
            metadata = self.metadata()
            metadata['compiler'].update(changed)
            with self.assertRaises(ValueError):
                finalize(self.catalog(), metadata)

    def test_missing_release_and_unknown_pending_rows_fail(self):
        with self.assertRaises(KeyError):
            finalize(self.catalog(), {})
        with self.assertRaises(ValueError):
            finalize(self.catalog()+'\nPending publication: unknown', self.metadata())


if __name__ == '__main__':
    unittest.main()
