# SPDX-License-Identifier: Apache-2.0
import json
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

from build_book import Book, check_links


class BookLanguagesTest(unittest.TestCase):
    def test_binary_release_files_remain_downloadable_with_a_printed_checksum(self):
        import hashlib
        payload = b'\x00\x89\xffbinary-package'
        path = 'docs/provider.zip'
        for language in ('hi', 'en'):
            book = Book(self.files() | {path: payload}, 'abc123', '0.32.0', language)
            self.assertIn(hashlib.sha256(payload).hexdigest(), book.reference_body(path))
            self.assertEqual(book.companion()[path], payload)

    def files(self):
        texts = {
            'book/README.md': '# हिन्दी पुस्तक\n\n[English](README.en.md)\n\n| [१](01-start.md) | आरंभ |\n',
            'book/README.en.md': '# English book\n\n[हिन्दी](README.md)\n\n| [1](01-start.en.md) | Start |\n',
            'book/01-start.md': '# हिन्दी अध्याय\n\n[English](01-start.en.md)\n\n[संदर्भ](../docs/guide-hi.md)\n',
            'book/01-start.en.md': '# English chapter\n\n[हिन्दी](01-start.md)\n\n[Reference](../docs/guide.md)\n',
            'docs/guide.md': '# English reference\n\n[हिन्दी](guide-hi.md)\n',
            'docs/guide-hi.md': '# हिन्दी संदर्भ\n\n[English](guide.md)\n',
            'book/print.css': '',
            'docs/i18n/pairs.json': json.dumps({'pairs': [
                {'hi': 'book/README.md', 'en': 'book/README.en.md'},
                {'hi': 'book/01-start.md', 'en': 'book/01-start.en.md'},
                {'hi': 'docs/guide-hi.md', 'en': 'docs/guide.md'},
            ]}),
        }
        return {p: t.encode('utf-8') for p, t in texts.items()}

    def test_print_editions_keep_other_language_out_of_appendix(self):
        for language, title, other in [('hi', 'हिन्दी अध्याय', 'English chapter'),
                                       ('en', 'English chapter', 'हिन्दी अध्याय')]:
            book = Book(self.files(), 'abc123', '1.1.0', language)
            rendered = book.print_document()
            check_links({'print.html': rendered, 'assets/book.css': b''}, ['print.html'])
            self.assertIn(f'lang="{language}"', rendered.decode())
            self.assertIn(title, rendered.decode())
            self.assertNotIn(other, rendered.decode())
            for path in book.references:
                self.assertEqual(book.language_pairs[path][0], language)

    def test_companion_pages_have_their_own_language_and_local_switches(self):
        for language in ('hi', 'en'):
            files = Book(self.files(), 'abc123', '1.1.0', language).companion()
            files['assets/book.css'] = b''
            check_links(files, [p for p in files if p.endswith('.html')])
            self.assertIn(b'lang="en"', files['book/README.en.html'])
            self.assertIn(b'lang="hi"', files['book/README.html'])
            self.assertIn(f'lang="{language}"'.encode(), files['index.html'])

    def test_print_appendix_selects_localized_reference_data(self):
        files = self.files() | {
            'tutorial/data/notes.txt': b'HINDI_DATA_ONLY',
            'tutorial/data/notes.en.txt': b'ENGLISH_DATA_ONLY',
        }
        for language, included, excluded in [('hi', b'HINDI_DATA_ONLY', b'ENGLISH_DATA_ONLY'),
                                             ('en', b'ENGLISH_DATA_ONLY', b'HINDI_DATA_ONLY')]:
            rendered = Book(files, 'abc123', '1.1.0', language).print_document()
            self.assertIn(included, rendered)
            self.assertNotIn(excluded, rendered)

    def test_companion_includes_linked_python_workflow_source(self):
        path = 'src/test/resources/python/pandas-workflow.bhash'
        files = self.files() | {path: b'// complete Python workflow\n'}
        for chapter in ('book/01-start.md', 'book/01-start.en.md'):
            files[chapter] += f'\n[Source](../{path})\n'.encode()
        for language in ('hi', 'en'):
            companion = Book(files, 'abc123', '1.1.0', language).companion()
            companion['assets/book.css'] = b''
            self.assertEqual(companion[path], files[path])
            check_links(companion, [p for p in companion if p.endswith('.html')])

    def test_companion_python_generator_runs_with_packaged_dependencies(self):
        root = Path(__file__).resolve().parents[1]
        paths = ('scripts/generate_python_bindings.py', 'docs/identifier-profile.json',
                 'src/main/antlr4/Bhash.g4',
                 'src/test/resources/python/typed-wrappers/bindings.json',
                 'src/test/resources/python/typed-wrappers/src/generated.bhash')
        files = self.files() | {path: (root / path).read_bytes() for path in paths}
        companion = Book(files, 'abc123', '1.1.0', 'en').companion()
        with TemporaryDirectory() as directory:
            for path in paths:
                output = Path(directory) / path
                output.parent.mkdir(parents=True, exist_ok=True)
                output.write_bytes(companion[path])
            result = subprocess.run([sys.executable, paths[0], paths[3], '--output', paths[4], '--check'],
                                    cwd=directory, capture_output=True, timeout=20)
            self.assertEqual(result.returncode, 0, result.stderr.decode())


if __name__ == '__main__':
    unittest.main()
