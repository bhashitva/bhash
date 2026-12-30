#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Publish-ready Jupyter wheels must contain the exact compiler from their release."""
import argparse
import base64
import csv
from email.parser import BytesParser
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import time
import tomllib
import urllib.error
import urllib.parse
import zipfile

from deploy_playground import API, asset, checksum, version
from publish_vscode_marketplace import LIMIT, download, read_json, release_identity, sha256, verified_compiler

PYPI = 'https://pypi.org/pypi/bhash-jupyter/json'


def verify_wheel(data, kernel, digest):
    version(kernel)
    if not re.fullmatch('[a-f0-9]{64}', digest):
        raise ValueError('Invalid compiler checksum')
    with zipfile.ZipFile(io.BytesIO(data)) as wheel:
        entries = wheel.infolist()
        names = [entry.filename for entry in entries]
        if (len(names) != len(set(names)) or sum(entry.file_size for entry in entries) > LIMIT
                or any(name.startswith('/') or '\\' in name or '..' in PurePosixPath(name).parts for name in names)):
            raise ValueError('Duplicate, oversized or unsafe wheel entries')
        base = f'bhash_jupyter-{kernel}.dist-info/'
        metadata = BytesParser().parsebytes(wheel.read(base + 'METADATA'))
        if metadata.get_all('Name') != ['bhash-jupyter'] or metadata.get_all('Version') != [kernel]:
            raise ValueError('Wheel metadata does not match the kernel release')
        if BytesParser().parsebytes(wheel.read(base + 'WHEEL')).get_all('Tag') != ['py3-none-any']:
            raise ValueError('Expected the universal pure-Python kernel wheel')
        if sha256(wheel.read('bhash_jupyter/assets/bhash-compiler.jar')) != digest:
            raise ValueError('Wheel bundles a different compiler JAR')
        rows = list(csv.reader(io.StringIO(wheel.read(base + 'RECORD').decode('utf-8'))))
        if any(len(row) != 3 for row in rows) or len({row[0] for row in rows}) != len(rows):
            raise ValueError('Invalid or duplicate wheel RECORD entries')
        recorded = {row[0]: row[1:] for row in rows}
        if set(recorded) != {entry.filename for entry in entries if not entry.is_dir()}:
            raise ValueError('Wheel RECORD does not cover its files')
        for name, (encoded, size) in recorded.items():
            if name == base + 'RECORD':
                if encoded or size:
                    raise ValueError('Invalid RECORD self-entry')
                continue
            payload = wheel.read(name)
            expected = 'sha256=' + base64.urlsafe_b64encode(bytes.fromhex(sha256(payload))).decode().rstrip('=')
            if encoded != expected or size != str(len(payload)):
                raise ValueError('Wheel RECORD checksum mismatch: ' + name)


def pypi_project():
    try:
        return json.loads(download(PYPI))
    except urllib.error.HTTPError as error:
        if error.code == 404:
            return None
        raise


def verify_pypi(metadata, required=True):
    project = pypi_project()
    kernel = version(metadata['kernelVersion'])
    if project is None:
        if required:
            raise LookupError('PyPI publication is still pending')
        return False
    if re.sub(r'[-_.]+', '-', project['info']['name']).lower() != 'bhash-jupyter':
        raise ValueError('Unexpected PyPI project identity')
    for release, files in project['releases'].items():
        if (files and any(not item.get('yanked') for item in files)
                and re.fullmatch(r'\d+\.\d+\.\d+', release)
                and tuple(map(int, release.split('.'))) > tuple(map(int, kernel.split('.')))):
            raise ValueError('Refusing a PyPI kernel version downgrade')
    files = project['releases'].get(kernel, [])
    if not files:
        if required:
            raise LookupError('PyPI publication is still pending')
        return False
    matches = [item for item in files if item['filename'] == metadata['package']]
    if len(matches) != 1:
        raise ValueError('PyPI release does not contain the expected universal wheel')
    item = matches[0]
    url = urllib.parse.urlsplit(item['url'])
    if (item.get('yanked') or item.get('packagetype') != 'bdist_wheel'
            or url.scheme != 'https' or url.netloc != 'files.pythonhosted.org'
            or item['digests']['sha256'] != metadata['wheelSha256']):
        raise ValueError('PyPI wheel differs from the verified GitHub release')
    data = download(item['url'])
    if sha256(data) != metadata['wheelSha256']:
        raise ValueError('Downloaded PyPI wheel checksum mismatch')
    verify_wheel(data, kernel, metadata['compilerSha256'])
    print(f'PyPI kernel {kernel} bundles exact compiler {metadata["compilerVersion"]}; wheel bytes verified')
    return True


def stage(output, kernel=None):
    if kernel is None:
        manifest = Path(__file__).resolve().parents[1] / 'editors/jupyter/pyproject.toml'
        kernel = tomllib.loads(manifest.read_text(encoding='utf-8'))['project']['version']
    kernel = version(kernel)
    release = read_json(API + '/tags/jupyter-' + kernel)
    if release_identity(release, 'jupyter-') != kernel:
        raise ValueError('Matching kernel release is missing')
    sums = download(asset(release, 'SHA256SUMS')).decode('ascii')
    kernel_info = download(asset(release, 'release-info.json'))
    if sha256(kernel_info) != checksum(sums, 'release-info.json'):
        raise ValueError('Kernel release provenance checksum mismatch')
    info = json.loads(kernel_info)
    if info.get('kernel_version') != kernel:
        raise ValueError('Kernel release provenance version mismatch')
    compiler = version(info['compiler_version'])
    provenance = verified_compiler(compiler)
    digest = provenance['compiler_sha256']
    for key in ('compiler_version', 'compiler_sha256', 'source_revision'):
        if info.get(key) != provenance[key]:
            raise ValueError('Kernel/compiler release provenance mismatch: ' + key)
    # A compiler-only release records the kernel current at the time, not a wheel.
    if provenance.get('compiler_only') is True:
        if not re.fullmatch('[a-f0-9]{40}', info.get('package_revision', '')):
            raise ValueError('Missing independent kernel package revision')
    elif provenance.get('kernel_version') != kernel:
        raise ValueError('Kernel/compiler release provenance mismatch: kernel_version')
    name = f'bhash_jupyter-{kernel}-py3-none-any.whl'
    wheel = download(asset(release, name))
    expected = checksum(sums, name)
    if sha256(wheel) != expected:
        raise ValueError('Published wheel checksum mismatch')
    verify_wheel(wheel, kernel, digest)
    metadata = dict(compilerVersion=compiler, kernelVersion=kernel, compilerSha256=digest,
                    wheelSha256=expected, package=name, sourceRevision=provenance['source_revision'])
    published = verify_pypi(metadata, required=False)
    output.mkdir(parents=True, exist_ok=True)
    (output / 'dist').mkdir(exist_ok=True)
    # Only this wheel is handed to the uploader; the receipt is outside dist/.
    existing = list((output / 'dist').iterdir())
    if any(path.name != name for path in existing):
        raise ValueError('Unexpected files in the PyPI upload directory')
    (output / 'dist' / name).write_bytes(wheel)
    (output / 'publication.json').write_text(json.dumps(metadata, indent=2) + '\n', encoding='utf-8')
    if os.environ.get('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as stream:
            stream.write(f'kernel={kernel}\ncompiler={compiler}\nneeded={str(not published).lower()}\n')
    print(f'Verified kernel {kernel}, exact compiler {compiler} / {digest}')
    return metadata


def wait_for_pypi(metadata, timeout):
    deadline = time.monotonic() + timeout
    while True:
        try:
            return verify_pypi(metadata)
        except LookupError:
            if time.monotonic() >= deadline:
                raise TimeoutError('PyPI did not serve the verified wheel in time')
            time.sleep(min(30, max(0, deadline - time.monotonic())))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=Path('target/jupyter-pypi-release'))
    parser.add_argument('--verify', action='store_true')
    parser.add_argument('--timeout', type=int, default=600)
    args = parser.parse_args()
    if args.verify:
        wait_for_pypi(json.loads((args.output / 'publication.json').read_text()), args.timeout)
    else:
        stage(args.output)


if __name__ == '__main__':
    main()
