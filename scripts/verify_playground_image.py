#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Check public image metadata and startup rejection against the actual compiler bytes."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile


def output(*args):
    return subprocess.check_output(args, text=True, encoding='utf-8')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--container', default='playground')
    parser.add_argument('--compiler', type=Path, required=True)
    parser.add_argument('--version', required=True)
    parser.add_argument('--playground-version')
    args = parser.parse_args()
    digest = hashlib.sha256(args.compiler.read_bytes()).hexdigest()
    def inside(*command):
        return output('docker', 'exec', args.container, *command)
    metadata = json.loads(inside('curl', '-fsS', 'http://localhost:8080/version.json'))
    for key, expected in [('compilerVersion', args.version), ('compilerSha256', digest),
                          ('playgroundVersion', args.playground_version or args.version)]:
        if metadata.get(key) != expected:
            raise ValueError('Image public metadata mismatch: ' + key)
    if inside('sha256sum', '/opt/bhash/compiler.jar').split()[0] != digest:
        raise ValueError('Image compiler is not the verified compiler')
    html = inside('curl', '-fsS', 'http://localhost:8080/')
    if f'CLI {args.version}' not in html or f'/releases/tag/bhash-{args.version}"' not in html or '__BHASH_' in html:
        raise ValueError('Image has stale compiler labels')
    image = output('docker', 'inspect', '--format', '{{.Image}}', args.container).strip()
    with tempfile.TemporaryDirectory() as temporary:
        wrong = Path(temporary) / 'wrong.jar'
        wrong.write_bytes(b'not the verified compiler')
        wrong.chmod(0o644)
        rejected = subprocess.run(['docker', 'run', '--rm', '--read-only', '--network', 'none',
            '--mount', f'type=bind,src={wrong},dst=/opt/bhash/compiler.jar,readonly', image],
            capture_output=True, text=True, timeout=30)
        if rejected.returncode == 0 or 'does not match its public version metadata' not in rejected.stderr:
            raise ValueError('Image did not reject a compiler/frontend identity mismatch: ' + rejected.stderr)
    print('Verified image compiler, public labels, metadata and startup mismatch rejection: ' + digest)


if __name__ == '__main__':
    main()
