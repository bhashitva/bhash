#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Replace pending catalog dates only with verified GitHub publication times."""
from datetime import datetime, timezone
import json
import subprocess

import sync_release_docs as docs
import sync_downloads_hi as hindi


def finalize(catalog, releases):
    versions = docs.release_versions(catalog)
    for release in versions.values():
        if not release['pending']:
            continue
        tag = release['url'].rsplit('/', 1)[1]
        metadata = releases[tag]
        if metadata['isDraft'] or not metadata.get('publishedAt'):
            raise ValueError('Release is not published: ' + tag)
        published = datetime.fromisoformat(metadata['publishedAt'].replace('Z', '+00:00'))
        if published.tzinfo is None:
            raise ValueError('Publication time has no timezone: ' + tag)
        stamp = published.astimezone(timezone.utc).strftime('%Y-%m-%d %H:%M')
        prefix = f"| [{release['version']}]({release['url']}) | "
        if prefix + 'Pending publication |' not in catalog:
            raise ValueError('Missing pending release row: ' + tag)
        catalog = catalog.replace(prefix + 'Pending publication |', prefix + stamp + ' |')
    if 'Pending publication' in catalog:
        raise ValueError('Unrecognized pending catalog entry')
    return catalog


def main():
    path = docs.ROOT / 'DOWNLOADS.md'
    catalog = path.read_text(encoding='utf-8')
    releases = {}
    for release in docs.release_versions(catalog).values():
        if release['pending']:
            tag = release['url'].rsplit('/', 1)[1]
            result = subprocess.run(['gh', 'release', 'view', tag, '--json', 'publishedAt,isDraft'],
                                    check=True, capture_output=True, text=True, encoding='utf-8')
            releases[tag] = json.loads(result.stdout)
    catalog = finalize(catalog, releases)
    path.write_text(catalog, encoding='utf-8', newline='\n')
    docs.synchronize(write=True)
    config = json.loads((docs.ROOT / hindi.CONFIG).read_text(encoding='utf-8'))
    pairs = json.loads((docs.ROOT / 'docs/i18n/pairs.json').read_text(encoding='utf-8'))['pairs']
    (docs.ROOT / 'DOWNLOADS-hi.md').write_text(hindi.render(path.read_text(encoding='utf-8'), config, pairs),
                                             encoding='utf-8', newline='\n')


if __name__ == '__main__':
    main()
