#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Check every registered documentation edition at phone, tablet and desktop widths."""

import argparse
import json
from pathlib import Path

from playwright.sync_api import sync_playwright
from doc_paths import page_path

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--site', type=Path, default=ROOT / 'target/docs-site')
    parser.add_argument('--registry', type=Path, default=ROOT / 'docs/i18n/pairs.json')
    parser.add_argument('--output', type=Path, default=ROOT / 'target/documentation-layout-report.json')
    parser.add_argument('--browser-channel', help='Use an installed browser, for example msedge')
    args = parser.parse_args()
    registry = json.loads(args.registry.read_text(encoding='utf-8'))
    records = []
    with sync_playwright() as playwright:
        options = {'channel': args.browser_channel} if args.browser_channel else {}
        browser = playwright.chromium.launch(**options)
        try:
            for width in (320, 375, 768, 1280):
                page = browser.new_page(viewport={'width': width, 'height': 900})
                for language in ('hi', 'en'):
                    target = args.site.resolve() / f'catalog.{language}.html'
                    page.goto(target.as_uri())
                    page.evaluate('document.fonts.ready')
                    info = page.evaluate('''() => ({
                        language: document.documentElement.lang,
                        viewport: document.documentElement.clientWidth,
                        width: document.documentElement.scrollWidth,
                        paths: [...document.querySelectorAll('#catalog li')].map(row => row.dataset.path),
                        alternate: document.querySelector('link[rel="alternate"]').href
                    })''')
                    expected_paths = {pair[language] for pair in registry['pairs']}
                    assert info['language'] == language, info
                    assert set(info['paths']) == expected_paths, (language, info)
                    assert info['width'] <= info['viewport'], (target, width, info)
                    opposite = 'en' if language == 'hi' else 'hi'
                    assert info['alternate'] == (args.site.resolve() / f'catalog.{opposite}.html').as_uri()
                    page.locator('#search').fill(info['paths'][0])
                    assert page.locator('#catalog li:visible').count() > 0
                    page.locator('#search').fill('_no_such_document_')
                    assert page.locator('#catalog li:visible').count() == 0
                    assert page.locator('#search-status').inner_text().startswith('0 ')
                    records.append({'source': f'catalog.{language}.html', 'language': language,
                                    'viewport': width, 'document_width': info['width']})
                page.goto((args.site.resolve() / 'index.html').as_uri())
                assert page.locator('html').get_attribute('lang') == 'mul'
                assert page.evaluate('document.documentElement.scrollWidth <= document.documentElement.clientWidth')
                records.append({'source': 'index.html', 'language': 'mul', 'viewport': width,
                                'document_width': page.evaluate('document.documentElement.scrollWidth')})
                for pair in registry['pairs']:
                    for language, source in pair.items():
                        target = args.site.resolve() / page_path(source)
                        page.goto(target.as_uri())
                        page.evaluate('document.fonts.ready')
                        info = page.evaluate('''() => ({
                            language: document.documentElement.lang,
                            viewport: document.documentElement.clientWidth,
                            width: document.documentElement.scrollWidth,
                            alternates: [...document.querySelectorAll('link[rel="alternate"]')]
                                .map(a => ({language:a.hreflang, url:a.href})),
                            switches: [...document.querySelectorAll('article a')].map(a => a.href)
                            ,articleTop: document.querySelector('article').getBoundingClientRect().top
                            ,navigationTop: document.querySelector('.side-navigation').getBoundingClientRect().top
                        })''')
                        opposite = 'en' if language == 'hi' else 'hi'
                        expected = (args.site.resolve() / page_path(pair[opposite])).as_uri()
                        assert info['language'] == language, (source, info)
                        assert info['width'] <= info['viewport'], (source, width, info)
                        assert info['alternates'] == [{'language': opposite, 'url': expected}], (source, info)
                        assert expected in info['switches'], (source, 'missing rendered edition switch')
                        if width <= 768:
                            assert info['articleTop'] < info['navigationTop'], (source, 'mobile navigation precedes content')
                        records.append({'source': source, 'language': language, 'viewport': width,
                                        'document_width': info['width']})
                page.close()
        finally:
            browser.close()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(records, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Passed {len(records)} rendered edition/viewport checks; report: {args.output}')


if __name__ == '__main__':
    main()
