# SPDX-License-Identifier: Apache-2.0
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import package_release_docs as package
import sync_release_docs as sync


class ReleaseDocsTest(unittest.TestCase):
    def fixture(self, directory):
        root = Path(directory)
        for name in ('book', 'scripts', 'docs/i18n'):
            (root / name).mkdir(parents=True)
        catalog = '\n\n'.join(f'## {title}\n\n| [0.40.0](https://example.com/{key}) | now | download |'
                              for key, title in (sync.SECTIONS | {'en': 'English programming book', 'hi': 'Hindi programming book'}).items())
        (root / 'DOWNLOADS.md').write_text(catalog, encoding='utf-8')
        (root / 'scripts/stage_platform_release.py').write_text('COMPILER, KERNEL = "0.40.0", "0.40.0"')
        (root / 'docs/release-review.json').write_text(json.dumps({'compiler_version': '0.40.0', 'features': []}))
        (root / 'docs/i18n/pairs.json').write_text('{"pairs": []}')
        for lang in ('hi', 'en'):
            suffix = '.en.md' if lang == 'en' else '.md'
            (root / ('book/README' + suffix)).write_text(sync.BEGIN + '\nold\n' + sync.END)
            (root / ('book/01-start' + suffix)).write_text(
                'java -jar bhash-compiler-0.22.0.jar run hello.bhash\n'
                'java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples\n'
                'Source alternative: `target/bhash-compiler-0.1.0-SNAPSHOT.jar`\n')
        return root

    def test_sync_fails_for_stale_pins_then_updates_both_editions_idempotently(self):
        with TemporaryDirectory() as directory:
            root = self.fixture(directory)
            with patch.object(sync, 'ROOT', root):
                with self.assertRaisesRegex(ValueError, 'Stale release instructions'):
                    sync.synchronize()
                self.assertEqual(len(sync.synchronize(write=True)), 4)
                self.assertEqual(sync.synchronize(), [])
                for suffix in ('.md', '.en.md'):
                    start = (root / ('book/01-start' + suffix)).read_text()
                    self.assertNotIn('0.22.0', start)
                    self.assertIn('java -jar bhash-compiler-0.40.0.jar test', start)
                    self.assertIn('`target/bhash-compiler-0.1.0-SNAPSHOT.jar`', start)
                    contents = (root / ('book/README' + suffix)).read_text(encoding='utf-8')
                    self.assertIn('bhash-book-0.40.0-hi.pdf', contents)
                    self.assertIn('bhash-book-0.40.0-en.pdf', contents)

    def test_packaging_drift_fails_without_writing(self):
        with TemporaryDirectory() as directory:
            root = self.fixture(directory)
            (root / 'scripts/stage_platform_release.py').write_text('COMPILER, KERNEL = "0.41.0", "0.40.0"')
            with patch.object(sync, 'ROOT', root):
                with self.assertRaisesRegex(ValueError, 'packaging.*disagree'):
                    sync.synchronize(write=True)
            self.assertIn('0.22.0', (root / 'book/01-start.md').read_text())

    def test_pending_release_is_never_described_as_published(self):
        with TemporaryDirectory() as directory:
            root = self.fixture(directory)
            catalog = (root / 'DOWNLOADS.md').read_text().replace(' | now |', ' | Pending publication |')
            versions = sync.release_versions(catalog)
            self.assertTrue(versions['compiler']['pending'])
            for language in ('hi', 'en'):
                text = sync.block(language, versions)
                self.assertNotIn('Published version', text)
                self.assertIn('pending publication' if language == 'en' else 'प्रकाशित नहीं', text)

    def test_new_compiler_requires_a_feature_review(self):
        with TemporaryDirectory() as directory:
            root = self.fixture(directory)
            (root / 'docs/release-review.json').write_text('{"compiler_version": "0.39.0"}')
            with patch.object(sync, 'ROOT', root):
                with self.assertRaisesRegex(ValueError, 'Review the book and API'):
                    sync.synchronize()

    def test_published_packages_keep_independent_versions(self):
        versions = sync.release_versions()
        catalog = (sync.ROOT / 'DOWNLOADS.md').read_text(encoding='utf-8')
        self.assertEqual(versions, sync.release_versions(catalog.replace('\n', '\r\n')))
        self.assertNotEqual(versions['compiler']['version'], versions['jupyter']['version'])
        for language in ('hi', 'en'):
            text = sync.block(language, versions)
            for release in versions.values():
                self.assertIn(release['url'], text)

    def test_incomplete_or_tampered_documentation_never_verifies(self):
        version = '0.40.0'
        with TemporaryDirectory() as directory:
            root = Path(directory)
            with self.assertRaisesRegex(ValueError, 'Incomplete'):
                package.manifest(root, version)
            for lang in ('hi', 'en'):
                for ending in ('.pdf', '-offline.zip'):
                    (root / f'bhash-book-{version}-{lang}{ending}').write_bytes(b'original')
            for ending in ('.json',):
                (root / f'bhash-documentation-{version}{ending}').write_bytes(b'original')
            (root / f'bhash-api-reference-{version}.zip').write_bytes(b'original')
            saved = package.manifest(root, version)
            (root / f'bhash-documentation-{version}-SHA256SUMS').write_text(saved)
            (root / f'bhash-book-{version}-hi.pdf').write_bytes(b'tampered')
            with self.assertRaisesRegex(ValueError, 'checksum mismatch'):
                package.verify(root, version)


if __name__ == '__main__':
    unittest.main()
