#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Stage and verify the exact released VSIX; never rebuild or renumber at publication."""
import argparse
import gzip
import hashlib
import io
import json
import os
from pathlib import Path
import re
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

from deploy_playground import API, asset, checksum, fetch, read_json as public_read_json, version

GALLERY = 'https://marketplace.visualstudio.com/_apis/public/gallery'
LIMIT = 128 * 1024 * 1024


class NoApiRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, response, code, message, headers, new_url):
        raise ValueError('Unexpected GitHub API redirect')


def read_json(url):
    """Use the job's read-only token only for this repository's API metadata."""
    parsed = urllib.parse.urlsplit(url)
    token = os.environ.get('GH_TOKEN')
    if (not token or parsed.scheme != 'https' or parsed.netloc != 'api.github.com'
            or not parsed.path.startswith('/repos/bhashitva/bhash/')):
        return public_read_json(url)
    request = urllib.request.Request(url, headers={
        'Authorization': 'Bearer ' + token, 'Accept': 'application/vnd.github+json',
        'User-Agent': 'bhash-marketplace-release', 'X-GitHub-Api-Version': '2022-11-28'})
    # Never forward this credential to release-asset/CDN or Marketplace hosts.
    with urllib.request.build_opener(NoApiRedirects()).open(request, timeout=30) as response:
        data = response.read(2 * 1024 * 1024 + 1)
    if len(data) > 2 * 1024 * 1024:
        raise ValueError('Oversized GitHub release metadata')
    return json.loads(data)


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def vsix_compiler_digest(data, extension_version):
    version(extension_version)
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        required = ['extension/package.json', 'extension/server/bhash-compiler.jar', 'extension.vsixmanifest']
        for name in required:
            entries = [item for item in archive.infolist() if item.filename == name]
            if len(entries) != 1 or entries[0].file_size > LIMIT:
                raise ValueError('Missing, duplicate or oversized VSIX entry: ' + name)
        manifest = json.loads(archive.read(required[0]))
        identity = ET.fromstring(archive.read(required[2])).find('.//{*}Identity')
        if (manifest.get('version') != extension_version or manifest.get('publisher') != 'bhashitva'
                or manifest.get('name') != 'bhash' or identity is None
                or identity.get('Version') != extension_version or identity.get('Publisher') != 'bhashitva'
                or identity.get('Id') != 'bhash' or identity.get('TargetPlatform')):
            raise ValueError('VSIX identity/version does not match the extension release')
        return sha256(archive.read(required[1]))


def verify_vsix(data, extension_version, digest):
    if not re.fullmatch('[a-f0-9]{64}', digest):
        raise ValueError('Invalid compiler checksum')
    if vsix_compiler_digest(data, extension_version) != digest:
        raise ValueError('VSIX bundles a different compiler JAR')


def download(url):
    with fetch(url) as response:
        data = response.read(LIMIT + 1)
        if len(data) > LIMIT:
            raise ValueError('Oversized release download')
        if response.headers.get('Content-Encoding') == 'gzip':
            # Limit decompression too; Marketplace serves VSIX files gzip-encoded.
            with gzip.GzipFile(fileobj=io.BytesIO(data)) as compressed:
                data = compressed.read(LIMIT + 1)
        if len(data) > LIMIT:
            raise ValueError('Oversized decompressed release download')
        return data


def release_identity(release, prefix):
    if release.get('draft') or release.get('prerelease') or not release['tag_name'].startswith(prefix):
        raise ValueError('Expected a published stable release')
    return version(release['tag_name'][len(prefix):])


def verified_compiler(compiler, destination=None):
    release = read_json(API + '/tags/bhash-' + version(compiler))
    if release_identity(release, 'bhash-') != compiler:
        raise ValueError('Requested compiler release is missing')
    provenance = json.loads(download(asset(release, 'release-info.json')))
    if (provenance.get('compiler_version') != compiler
            or not re.fullmatch('[a-f0-9]{40}', provenance['source_revision'])):
        raise ValueError('Invalid compiler release provenance')
    digest = provenance['compiler_sha256']
    jar_name = f'bhash-compiler-{compiler}.jar'
    jar = download(asset(release, jar_name))
    if sha256(jar) != digest or checksum(download(asset(release, jar_name + '.sha256')).decode('ascii'), jar_name) != digest:
        raise ValueError('Published compiler checksum mismatch')
    if destination is not None:
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_bytes(jar)
    return provenance


def compiler_for_vsix(digest):
    # Extension patches and compiler-only releases have independent versions.
    # Use GitHub's asset digest to locate the tag, then verify the actual JAR.
    page = 1
    while True:
        releases = read_json(f'{API}?per_page=10&page={page}')
        for release in releases:
            if (release.get('draft') or release.get('prerelease')
                    or not re.fullmatch(r'bhash-\d+\.\d+\.\d+', release['tag_name'])):
                continue
            compiler = release_identity(release, 'bhash-')
            if any(a['name'] == f'bhash-compiler-{compiler}.jar' and a.get('digest') == 'sha256:' + digest
                   for a in release['assets']):
                return compiler
        if len(releases) < 10:
            raise ValueError('No stable compiler release matches the VSIX JAR')
        page += 1


def stage(output, extension_version):
    version(extension_version)
    extension = read_json(API + '/tags/vscode-' + extension_version)
    if release_identity(extension, 'vscode-') != extension_version:
        raise ValueError('Requested extension release is missing')
    name = f'bhash-vscode-{extension_version}.vsix'
    vsix = download(asset(extension, name))
    expected = checksum(download(asset(extension, name + '.sha256')).decode('ascii'), name)
    if sha256(vsix) != expected:
        raise ValueError('Published VSIX checksum mismatch')
    digest = vsix_compiler_digest(vsix, extension_version)
    compiler = compiler_for_vsix(digest)
    provenance = verified_compiler(compiler)
    if provenance['compiler_sha256'] != digest:
        raise ValueError('VSIX bundles a different compiler JAR')
    output.mkdir(parents=True, exist_ok=True)
    (output / name).write_bytes(vsix)
    metadata = dict(extensionVersion=extension_version, compilerVersion=compiler, compilerSha256=digest, vsixSha256=expected,
                    package=name, sourceRevision=provenance['source_revision'])
    (output / 'publication.json').write_text(json.dumps(metadata, indent=2) + '\n', encoding='utf-8')
    # Refuse an existing version with different bytes before an idempotent retry.
    published = verify_marketplace(metadata, required=False)
    if os.environ.get('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as stream:
            stream.write(f'version={extension_version}\npackage={output.as_posix()}/{name}\nneeded={str(not published).lower()}\n')
    print(f'Verified extension {extension_version} with compiler {compiler} ({digest})')
    return metadata


def marketplace_versions():
    body = json.dumps({'filters': [{'criteria': [{'filterType': 7, 'value': 'bhashitva.bhash'}]}],
                       'flags': 49}).encode()  # Versions + properties + exclude unvalidated; no latest-only flag.
    request = urllib.request.Request(GALLERY + '/extensionquery', data=body, headers={
        'Content-Type': 'application/json', 'Accept': 'application/json;api-version=7.2-preview.1',
        'User-Agent': 'bhash-marketplace-release', 'Cache-Control': 'no-cache'})
    with urllib.request.urlopen(request, timeout=30) as response:
        data = response.read(2 * 1024 * 1024)
        if response.headers.get('Content-Encoding') == 'gzip':
            data = gzip.decompress(data)
    extensions = [entry for result in json.loads(data)['results'] for entry in result['extensions']
                  if entry['publisher']['publisherName'] == 'bhashitva' and entry['extensionName'] == 'bhash']
    if len(extensions) != 1:
        raise ValueError('Marketplace extension identity is missing or ambiguous')
    return extensions[0]['versions']


def verify_marketplace(metadata, required=True):
    extension_version = version(metadata['extensionVersion'])
    versions = marketplace_versions()
    numbers = lambda value: tuple(map(int, version(value).split('.')))
    stable = [entry for entry in versions if re.fullmatch(r'\d+\.\d+\.\d+', entry['version'])
              and not any(p.get('key') == 'Microsoft.VisualStudio.Code.PreRelease' and p.get('value') == 'true'
                          for p in entry.get('properties', []))]
    if any(numbers(entry['version']) > numbers(extension_version) for entry in stable):
        raise ValueError('Refusing a Marketplace version downgrade')
    if not any(entry['version'] == extension_version for entry in stable):
        if required:
            raise LookupError('Marketplace verification is still pending')
        return False
    package = download(f'{GALLERY}/publishers/bhashitva/vsextensions/bhash/{extension_version}/vspackage')
    verify_vsix(package, extension_version, metadata['compilerSha256'])
    if sha256(package) != metadata['vsixSha256']:
        raise ValueError('Marketplace VSIX differs from the verified release asset')
    print(f'Marketplace extension {extension_version} matches the published VSIX and compiler')
    return True


def wait_for_marketplace(metadata, timeout):
    deadline = time.monotonic() + timeout
    while True:
        try:
            return verify_marketplace(metadata)
        except LookupError:
            if time.monotonic() >= deadline:
                raise TimeoutError('Marketplace did not publish the verified package in time')
            time.sleep(min(30, max(0, deadline - time.monotonic())))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--extension-version')
    parser.add_argument('--output', type=Path, default=Path('target/marketplace-release'))
    parser.add_argument('--verify', action='store_true')
    parser.add_argument('--timeout', type=int, default=1200)
    args = parser.parse_args()
    if args.verify:
        wait_for_marketplace(json.loads((args.output / 'publication.json').read_text()), args.timeout)
    else:
        if not args.extension_version:
            parser.error('--extension-version is required when staging a release')
        stage(args.output, args.extension_version)


if __name__ == '__main__':
    main()
