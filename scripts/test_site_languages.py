# SPDX-License-Identifier: Apache-2.0
import unittest

from build_docs_site import Site, page_path


class SiteLanguagesTest(unittest.TestCase):
    def test_release_notes_survive_pages_artifact_exclusions(self):
        source = '.github/release-notes/vscode.md'
        counterpart = '.github/release-notes/vscode-hi.md'
        self.assertEqual(page_path(source), 'release-notes/vscode.html')
        site = self.site()
        site.files = {source: b'', counterpart: b''}
        site.pages = set(site.files)
        site.anchors = {}
        self.assertEqual(site.link(source, page_path(source), 'vscode-hi.md'), 'vscode-hi.html')

    def test_published_catalog_links_work_in_local_previews(self):
        site = self.site()
        self.assertEqual(site.link('docs/guide.en.md', 'docs/guide.en.html',
                                  'https://bhashitva.github.io/bhash/catalog.en.html#search'),
                         '../catalog.en.html#search')

    def site(self):
        site = Site.__new__(Site)
        site.language_pairs = {
            "docs/guide.en.md": ("en", "docs/guide.md"),
            "docs/guide.md": ("hi", "docs/guide.en.md"),
        }
        return site

    def test_catalog_contains_only_selected_edition(self):
        site = self.site()
        titles = {"docs/guide.en.md": "English guide", "docs/guide.md": "हिन्दी मार्गदर्शिका",
                  "docs/pending.md": "Pending translation"}
        for language, included, excluded in (("en", "English guide", "हिन्दी मार्गदर्शिका"),
                                              ("hi", "हिन्दी मार्गदर्शिका", "English guide")):
            body = site.catalog_body(titles, language)
            self.assertIn(included, body)
            self.assertNotIn(excluded, body)
            self.assertNotIn("Pending translation", body)
            self.assertIn('id="search"', body)
            self.assertIn('data-count-label=', body)

    def test_catalog_navigation_and_switch_are_localized(self):
        site = self.site()
        for language, other in (("en", "hi"), ("hi", "en")):
            output = f"catalog.{language}.html"
            html = site.document(site.catalog_body({}, language), output, "Catalog", language=language,
                                 edition=(other, f"catalog.{other}.html")).decode()
            self.assertIn(f'<html lang="{language}">', html)
            self.assertIn(f'href="catalog.{language}.html#search"', html)
            self.assertIn(f'hreflang="{other}" href="catalog.{other}.html"', html)
            self.assertNotIn("Full catalog (both languages)", html)


if __name__ == "__main__":
    unittest.main()
