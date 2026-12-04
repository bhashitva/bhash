# SPDX-License-Identifier: Apache-2.0
import re
import unittest
from unittest.mock import patch

import build_library_reference as reference


class LibraryReferenceLanguagesTest(unittest.TestCase):
    def test_translations_cover_identical_keys_and_keep_metadata(self):
        hindi = reference.localized_data('hi')
        english = reference.localized_data('en')
        for original, translated in zip(hindi, english):
            self.assertEqual(set(original), set(translated))
        for name in hindi[0]:
            self.assertEqual(hindi[0][name][0], english[0][name][0])
            self.assertEqual(hindi[0][name][2:], english[0][name][2:])
        for name in hindi[1]:
            self.assertEqual(hindi[1][name][0], english[1][name][0])

    def test_missing_description_fails_before_generating_either_edition(self):
        original_rows = reference.rows
        def incomplete(name, minimum, maximum):
            result = original_rows(name, minimum, maximum)
            if name == 'methods.en.txt':
                result.pop('पढ़ो')
            return result
        with patch.object(reference, 'rows', side_effect=incomplete):
            for language in ('hi', 'en'):
                with self.assertRaisesRegex(ValueError, 'methods.en.txt: missing='):
                    reference.localized_data(language)

    def test_real_descriptions_render_with_shared_code_and_independent_navigation(self):
        api_type = {'name': 'प्रवाह', 'source': '__bhash_foundations__.bhash',
                    'kind': 'class', 'typeParameters': [], 'parents': [], 'members': [
                        {'name': 'पढ़ो', 'kind': 'method', 'parameters': [{'name': 'गिनती', 'type': 'पूर्णांक'}],
                         'result': 'बाइटबफ़र', 'shared': False, 'async': True},
                        {'name': 'पहचान', 'kind': 'field', 'parameters': [], 'result': 'पूर्णांक',
                         'shared': False, 'mutable': False},
                    ]}
        excerpt = 'लिखो("साझा, सदस्य, असमकालिक");'
        examples = [reference.Example(0, 0, False, -1, 'examples/hello.bhash', 0, 0, excerpt)] * 2
        pages = {}
        for language in ('hi', 'en'):
            page = reference.OUTPUT / 'types' / ('प्रवाह.en.md' if language == 'en' else 'प्रवाह.md')
            pages[language] = reference.render_type(page, api_type, {'प्रवाह': api_type},
                                                  *reference.localized_data(language), examples, language)
        fenced = lambda text: re.findall(r'^```bhash\n(.*?)^```', text, re.M | re.S)
        self.assertEqual(fenced(pages['hi']), fenced(pages['en']))
        self.assertEqual(fenced(pages['en']), [excerpt + '\n'] * 2)
        self.assertIn('[English edition](प्रवाह.en.md)', pages['hi'])
        self.assertIn('[हिन्दी संस्करण](प्रवाह.md)', pages['en'])
        self.assertIn('[All types](../README.en.md)', pages['en'])
        self.assertIn('`गिनती: पूर्णांक`', pages['en'])
        self.assertIn('read-only', pages['en'])
        self.assertIn('instance, async', pages['en'])
        self.assertIn('<a id="सार्वजनिक-फलन-methods"></a>', pages['en'])

    def test_links_select_guide_language_without_rewriting_switch(self):
        page = reference.OUTPUT / 'types/चित्रण.en.md'
        self.assertIn('python-plot.en.md', reference.link(page, 'docs/python-plot.md', 'Guide'))
        self.assertIn('(चित्रण.md)', reference.link(page, 'tutorial/standard-library/reference/types/चित्रण.md', 'हिन्दी', True))


if __name__ == '__main__':
    unittest.main()
