# SPDX-License-Identifier: Apache-2.0
import json
import unittest

from check_doc_languages import check, REGISTRY

class DocumentationLanguageTest(unittest.TestCase):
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

if __name__ == "__main__":
    unittest.main()
