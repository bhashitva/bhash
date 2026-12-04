# SPDX-License-Identifier: Apache-2.0
import unittest

from sync_downloads_hi import render


class DownloadLanguageTest(unittest.TestCase):
    def test_regeneration_routes_new_counterparts_and_keeps_release_assets(self):
        source = "# Downloads\n\n## Editor\n\n| 1.0 | [VSIX](https://example.org/1.0.vsix) |\n"
        config = {"labels": {}, "sections": [{"en": "Editor", "hi": "संपादक",
                  "anchor": "editor", "description": "[स्थापना](editor/README.md#setup)"}]}
        result = render(source, config, [{"en": "editor/README.md", "hi": "editor/README-hi.md"}])
        self.assertIn("[स्थापना](editor/README-hi.md#setup)", result)
        self.assertIn("[VSIX](https://example.org/1.0.vsix)", result)
        self.assertIn("[English](DOWNLOADS.md)", result)
        self.assertTrue(result.endswith("\n"))
        self.assertFalse(result.endswith("\n\n"))


if __name__ == "__main__":
    unittest.main()
