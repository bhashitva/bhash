#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Stage the immutable published compiler for a separate Playground frontend release."""
import argparse
import hashlib
import json
from pathlib import Path

from deploy_playground import API, asset, choose_playground, fetch, read_json, version
from stage_platform_release import stage_container_compiler
from sync_release_docs import ROOT, compiler_version


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--playground-version', default='')
    parser.add_argument('--output', type=Path, default=ROOT / 'target/published-compiler')
    args = parser.parse_args()
    compiler = compiler_version()
    release = read_json(API + '/latest')
    if release['tag_name'] != 'bhash-' + compiler or release.get('draft') or release.get('prerelease'):
        raise ValueError('Documented compiler is not the latest stable published compiler')
    channel = json.loads((ROOT / 'deploy/playground/channel.json').read_text())
    playground = version(args.playground_version) if args.playground_version else choose_playground(compiler, channel)
    if tuple(map(int, playground.split('.'))) < tuple(map(int, compiler.split('.'))):
        raise ValueError('Playground release must not downgrade the compiler version')
    args.output.mkdir(parents=True, exist_ok=True)
    for name in ('release-info.json', f'bhash-compiler-{compiler}.jar'):
        with fetch(asset(release, name)) as response:
            (args.output / name).write_bytes(response.read())
    info = json.loads((args.output / 'release-info.json').read_text())
    if info['compiler_version'] != compiler:
        raise ValueError('Published compiler provenance version mismatch')
    staged = stage_container_compiler(args.output, ROOT / 'target/container-compiler')
    digest = hashlib.sha256(staged.read_bytes()).hexdigest()
    (ROOT / 'target/playground-build.env').write_text(
        f'COMPILER_VERSION={compiler}\nCOMPILER_SHA256={digest}\nPLAYGROUND_VERSION={playground}\n', encoding='ascii')
    print(f'Playground {playground} uses published compiler {compiler}, SHA-256 {digest}')


if __name__ == '__main__':
    main()
