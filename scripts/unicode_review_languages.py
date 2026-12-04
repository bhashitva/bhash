# SPDX-License-Identifier: Apache-2.0
"""Render independent editions of the historical Unicode repertoire audit."""
import json
from pathlib import Path
import re
from html import unescape
import unicodedata

ROOT = Path(__file__).resolve().parents[1]


def slug(text):
    # Match published heading IDs while keeping the Unicode CLI independent of
    # the book renderer and its optional third-party dependencies.
    text = unescape(re.sub(r'<[^>]*>', '', text)).lower()
    return ''.join('-' if char == ' ' else char for char in text
                   if char in ' -_' or unicodedata.category(char)[0] in 'LMN')


def review_editions(text, english_path):
    catalog = json.loads((ROOT / 'docs/i18n/unicode-review-hi.json').read_text(encoding='utf-8'))
    english_path = Path(english_path)
    hindi_path = english_path.with_name(english_path.stem + '-hi.md')
    english = text.splitlines()
    hindi = []
    fenced = False
    for line in english:
        if line.startswith('```'):
            fenced = not fenced
            hindi.append(line)
        elif fenced or not line:
            hindi.append(line)
        elif line.startswith('|'):
            # Unicode names, category codes, property values and hashes are
            # technical data; translate the descriptive cells independently.
            hindi.append('| ' + ' | '.join(catalog.get(cell.strip(), cell.strip())
                                          for cell in line.strip('|').split('|')) + ' |')
        else:
            if line not in catalog:
                raise ValueError('Missing Hindi Unicode audit text: ' + line)
            translated = catalog[line]
            if line.startswith('#') and slug(line.lstrip('# ')) != slug(translated.lstrip('# ')):
                hindi.extend([f'<a id="{slug(line.lstrip("# "))}"></a>', ''])
            hindi.append(translated)
    # Put the switch immediately below the title, including when an old heading
    # alias precedes the Hindi title.
    english[1:1] = ['', f'[हिन्दी संस्करण]({hindi_path.name})']
    title_index = next(i for i, line in enumerate(hindi) if line.startswith('# '))
    hindi[title_index + 1:title_index + 1] = ['', f'[English edition]({english_path.name})']
    registry = json.loads((ROOT / 'docs/i18n/pairs.json').read_text(encoding='utf-8'))
    for pair in registry['pairs']:
        en = Path(pair['en'])
        if en.parent == Path('docs'):
            hindi = [re.sub(r'\]\(' + re.escape(en.name) + r'([#)])',
                            '](' + Path(pair['hi']).name + r'\1', line)
                     if not line.startswith('[English edition]') else line for line in hindi]
    return {english_path: '\n'.join(english).rstrip() + '\n',
            hindi_path: '\n'.join(hindi).rstrip() + '\n'}
