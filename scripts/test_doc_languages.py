# SPDX-License-Identifier: Apache-2.0
import json
import io
import unittest
from unittest.mock import patch

from check_doc_languages import check, main, REGISTRY

class DocumentationLanguageTest(unittest.TestCase):
    def test_published_release_note_urls_resolve_to_original_sources(self):
        files = self.files()
        data = json.loads(files[REGISTRY])
        data['pairs'].append({'en': '.github/release-notes/release.md', 'hi': '.github/release-notes/release-hi.md'})
        files[REGISTRY] = json.dumps(data)
        files['.github/release-notes/release.md'] = '# Release\n\n[हिन्दी](release-hi.md)'
        files['.github/release-notes/release-hi.md'] = '# विमोचन\n\n[English](release.md)'
        files['README.md'] += '\n\n[Release](https://bhashitva.github.io/bhash/release-notes/release.html#release)'
        result = check(files)
        self.assertEqual(result['errors'], [])
        self.assertEqual(result['link_errors'], [])

    def test_generated_catalog_links_validate_language_and_anchors(self):
        files = self.files()
        files['README.md'] += '\n\n[Search](https://bhashitva.github.io/bhash/catalog.en.html#search)'
        report = check(files)
        self.assertEqual(report['errors'], [])
        self.assertEqual(report['link_errors'], [])
        files['README.md'] += '\n\n[Wrong](https://bhashitva.github.io/bhash/catalog.hi.html#missing)'
        report = check(files)
        self.assertTrue(any('wrong-language catalog' in message for message in report['errors']))
        self.assertTrue(any('missing anchor' in message for message in report['link_errors']))

    def test_cli_reports_hindi_diagnostics_on_windows_redirected_output(self):
        output = io.BytesIO()
        console = io.TextIOWrapper(output, encoding="cp1252")
        report = {"pairs": 0, "unpaired": [], "pending_edges": [],
                  "link_errors": [], "code_errors": [],
                  "errors": ["wrong-language link #मार्गदर्शिका"]}
        with patch("sys.stdout", console), patch("sys.argv", ["check_doc_languages.py"]), \
                patch("check_doc_languages.subprocess.check_output", return_value=b""), \
                patch("check_doc_languages.check", return_value=report):
            with self.assertRaises(SystemExit) as result:
                main()
            self.assertEqual(result.exception.code, 1)
        console.flush()
        self.assertIn("#मार्गदर्शिका", output.getvalue().decode("utf-8"))

    def files(self):
        return {
            REGISTRY: json.dumps({"version": 1, "pairs": [
                {"en": "README.md", "hi": "README-hi.md"},
                {"en": "docs/guide.en.md", "hi": "docs/guide.md"}],
                "shared": ["NOTICE.md"]}),
            "README.md": "# English\n\n[हिन्दी](README-hi.md)\n\n[Guide](docs/guide.en.md)",
            "README-hi.md": "# हिन्दी\n\n[English](README.md)\n\n[मार्गदर्शिका](docs/guide.md)",
            "docs/guide.en.md": "# Guide\n\n[हिन्दी](guide.md)\n\n[Home](../README.md)",
            "docs/guide.md": "# मार्गदर्शिका\n\n[English](guide.en.md)\n\n[आरंभ](../README-hi.md)",
            "NOTICE.md": "Shared notice",
            "docs/legacy.md": "Unpaired guide",
        }

    def test_good_navigation_and_backlog(self):
        files = self.files()
        files["README.md"] += "\n\n[Legacy](docs/legacy.md)"
        report = check(files)
        self.assertEqual(report["errors"], [])
        self.assertEqual(report["unpaired"], ["docs/legacy.md"])
        self.assertEqual(report["pending_edges"], [("README.md", "docs/legacy.md")])

    def test_wrong_language_in_table_and_reference_style(self):
        files = self.files()
        files["README.md"] += "\n\n| Page |\n| --- |\n| [Wrong][wrong] |\n\n[wrong]: docs/guide.md\n"
        errors = check(files)["errors"]
        self.assertTrue(any("wrong-language" in error for error in errors), errors)

    def test_fenced_code_ignored(self):
        files = self.files()
        files["README.md"] += "\n\n```text\n[Example](docs/guide.md)\n```\n"
        self.assertEqual(check(files)["errors"], [])

    def test_missing_reciprocal_link(self):
        files = self.files()
        files["README-hi.md"] = "# हिन्दी\n\n[मार्गदर्शिका](docs/guide.md)"
        self.assertTrue(any("missing reciprocal" in error for error in check(files)["errors"]))

    def test_inventory_tracks_every_document_and_content_revision(self):
        files = self.files()
        report = check(files)
        self.assertEqual(report["markdown_documents"], 6)
        entries = {entry["path"]: entry for entry in report["inventory"]}
        self.assertEqual(entries["README.md"]["counterpart"], "README-hi.md")
        self.assertEqual(entries["NOTICE.md"]["status"], "shared")
        self.assertEqual(entries["docs/legacy.md"]["status"], "pending")
        files["README.md"] += "\nNew material"
        updated = {entry["path"]: entry for entry in check(files)["inventory"]}
        self.assertNotEqual(entries["README.md"]["sha256"], updated["README.md"]["sha256"])

    def test_absolute_published_link_and_fragment(self):
        files = self.files()
        files["README-hi.md"] += "\n\n[गलत](https://bhashitva.github.io/bhash/docs/guide.en.html#part)"
        self.assertTrue(any("wrong-language" in error for error in check(files)["errors"]))

    def test_registry_rejects_missing_pair(self):
        files = self.files()
        del files["docs/guide.en.md"]
        with self.assertRaises(ValueError):
            check(files)

    def test_source_anchor_and_image_validation(self):
        files = self.files()
        files["docs/guide.en.md"] += '\n\n## Repeated\n\n## Repeated\n\n<a id="stable"></a>\n'
        files["README.md"] += '\n\n[One](docs/guide.en.md#repeated-1)\n\n[Stable](docs/guide.en.md#stable)\n'
        self.assertEqual(check(files)["link_errors"], [])
        files["README.md"] += '\n\n[Missing](docs/guide.en.md#gone)\n\n![Image](missing.png)\n'
        errors = check(files)["link_errors"]
        self.assertEqual(len(errors), 2, errors)
        self.assertTrue(any("missing anchor" in error for error in errors))
        self.assertTrue(any("missing target" in error for error in errors))

    def test_code_parity_ignores_prose_and_preserves_output(self):
        files = self.files()
        files["README.md"] += '\n\n```text\n४२\n```\n'
        files["README-hi.md"] += '\n\n```text\n४२\n```\n'
        self.assertEqual(check(files)["code_errors"], [])
        files["README-hi.md"] = files["README-hi.md"].replace('४२', '42')
        self.assertEqual(len(check(files)["code_errors"]), 1)

    def test_inventory_and_code_parity_are_stable_on_windows(self):
        files = self.files()
        files["README.md"] += '\n\n> ```text\n> ४२\n> ```\n'
        files["README-hi.md"] += '\n\n> ```text\n> ४२\n> ```\n'
        before = check(files)
        windows = {p: value.replace('\n', '\r\n').encode('utf-8') for p, value in files.items()}
        after = check(windows)
        self.assertEqual(before['inventory'], after['inventory'])
        self.assertEqual(after['code_errors'], [])
        windows['README-hi.md'] = windows['README-hi.md'].replace('४२'.encode('utf-8'), b'42')
        self.assertEqual(len(check(windows)['code_errors']), 1)

if __name__ == "__main__":
    unittest.main()
