#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Replace pending catalog dates only with verified GitHub publication times."""
from datetime import datetime, timezone
import argparse
import json
import re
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


def record_playground(catalog, version, metadata):
    if not re.fullmatch(r'\d+\.\d+\.\d+', version):
        raise ValueError('Invalid Playground version')
    heading = '## Playground container\n'
    before, section = catalog.split(heading, 1)
    first = re.search(r'^\| \[([^]]+)\]', section, re.M)
    if not first:
        raise ValueError('Missing Playground release table')
    if tuple(map(int, first[1].split('.'))) > tuple(map(int, version.split('.'))):
        raise ValueError('Refusing to downgrade the Playground catalog')
    tag = 'playground-' + version
    if first[1] != version:
        base = docs.GITHUB
        row = (f'| [{version}]({base}/tag/{tag}) | Pending publication | '
               f'[Linux x64 container]({base}/download/{tag}/bhash-playground-{version}-linux-amd64.tar.gz) · '
               f'[SHA-256]({base}/download/{tag}/SHA256SUMS) |\n')
        section = section[:first.start()] + row + section[first.start():]
    return finalize(before + heading + section, {tag: metadata})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--playground-version')
    args = parser.parse_args()
    path = docs.ROOT / 'DOWNLOADS.md'
    catalog = path.read_text(encoding='utf-8')
    if args.playground_version:
        result = subprocess.run(['gh', 'release', 'view', 'playground-' + args.playground_version,
                                 '--json', 'publishedAt,isDraft'], check=True, capture_output=True, text=True, encoding='utf-8')
        catalog = record_playground(catalog, args.playground_version, json.loads(result.stdout))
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
