#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Deploy verified public Playground images; preserve Compose services and roll back failures."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request

REPOSITORY = 'bhashitva/bhash'
API = 'https://api.github.com/repos/' + REPOSITORY + '/releases'
CHANNEL = 'https://raw.githubusercontent.com/' + REPOSITORY + '/main/deploy/playground/channel.json'


def version(value):
    if not isinstance(value, str) or not re.fullmatch(r'\d+\.\d+\.\d+', value):
        raise ValueError('Invalid release version')
    return value


def fetch(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers={
        'User-Agent': 'bhash-playground-deployer/1.0', 'Cache-Control': 'no-cache'}), timeout=30)


def read_json(url):
    with fetch(url) as response:
        data = response.read(2 * 1024 * 1024 + 1)
    if len(data) > 2 * 1024 * 1024:
        raise ValueError('Unexpectedly large release metadata')
    return json.loads(data)


def asset(release, name):
    matches = [entry for entry in release['assets'] if entry['name'] == name]
    expected = f'https://github.com/{REPOSITORY}/releases/download/{release["tag_name"]}/{name}'
    if len(matches) != 1 or matches[0]['browser_download_url'] != expected or matches[0]['state'] != 'uploaded':
        raise ValueError('Missing verified release asset: ' + name)
    return expected


def choose_playground(compiler, channel):
    compiler = version(compiler)
    if channel.get('compilerVersion') == compiler:
        selected = version(channel['playgroundVersion'])
        if tuple(map(int, selected.split('.'))) < tuple(map(int, compiler.split('.'))):
            raise ValueError('Playground channel attempts a version downgrade')
        return selected
    return compiler


def checksum(text, name):
    matches = [line.split()[0] for line in text.splitlines()
               if len(line.split()) == 2 and line.split()[1] == name]
    if len(matches) != 1 or not re.fullmatch('[a-f0-9]{64}', matches[0]):
        raise ValueError('Missing or duplicate image checksum')
    return matches[0]


def require_space(paths, minimum=12 * 1024**3):
    for path in paths:
        if shutil.disk_usage(path).free < minimum:
            raise ValueError('At least 12 GiB free space is required before loading a new Playground image')


def verify_live(url, compiler, digest, playground):
    url = url.rstrip('/')
    if read_json(url + '/api/health').get('status') != 'ok':
        raise ValueError('Playground health check failed')
    metadata = read_json(url + '/version.json')
    for key, expected in [('compilerVersion', compiler), ('compilerSha256', digest), ('playgroundVersion', playground)]:
        if metadata.get(key) != expected:
            raise ValueError('Live Playground does not match release: ' + key)
    with fetch(url + '/') as response:
        html = response.read(1024 * 1024).decode('utf-8')
    if f'CLI {compiler}' not in html or f'/releases/tag/bhash-{compiler}"' not in html or '__BHASH_' in html:
        raise ValueError('Stale Playground compiler labels')
    return metadata


def command(*args):
    return subprocess.check_output(args, text=True, encoding='utf-8').strip()


def compile_smoke(url):
    data = urllib.parse.urlencode({'source': 'लिखो("परिनियोजन जाँच");', 'mode': 'scratch'}).encode()
    request = urllib.request.Request(url.rstrip('/') + '/api/compile', data=data, headers={
        'Origin': url.rstrip('/'), 'X-Bhash-Playground': '1', 'Content-Type': 'application/x-www-form-urlencoded'})
    with urllib.request.urlopen(request, timeout=30) as response:
        job = json.load(response)
    identifier = job.get('id', '')
    if not re.fullmatch('[a-f0-9]{32}', identifier):
        raise ValueError('Invalid compiler job response')
    for _ in range(100):
        status = read_json(url.rstrip('/') + '/api/jobs/' + identifier)
        if status['status'] == 'ready':
            return
        if status['status'] not in ('queued', 'compiling'):
            raise ValueError('Deployed compiler smoke check failed: ' + status['status'])
        time.sleep(2)
    raise TimeoutError('Deployed compiler smoke check timed out')


def switch_service(config, image, compiler, digest, playground):
    directory = Path(config['directory']).resolve()
    files = [Path(name).resolve() for name in config['composeFiles']]
    service = config['service']
    if not files or not all(path.is_file() for path in files) or not re.fullmatch('[a-zA-Z0-9_-]+', service):
        raise ValueError('Invalid existing Compose configuration')
    override = directory / 'playground-release.override.json'
    base = ['docker', 'compose', '--project-directory', str(directory)]
    for path in files:
        base += ['-f', str(path)]
    # Record the running image ID, not a mutable tag. Preserve the exact previous
    # override bytes so rollback also restores the operator's configuration.
    active = base + (['-f', str(override)] if override.exists() else [])
    container = command(*active, 'ps', '-q', service)
    if not container or '\n' in container:
        raise ValueError('Expected one running Playground service')
    previous_image = command('docker', 'inspect', '--format', '{{.Image}}', container)
    previous_override = override.read_bytes() if override.exists() else None
    def write_image(value):
        temporary = override.with_suffix('.tmp')
        temporary.write_text(json.dumps({'services': {service: {'image': value, 'pull_policy': 'never'}}}) + '\n', encoding='utf-8')
        temporary.replace(override)
    selected = base + ['-f', str(override)]
    try:
        write_image(image)
        command(*selected, 'up', '-d', '--no-build', '--no-deps', service)
        for attempt in range(18):
            try:
                metadata = verify_live(config['url'], compiler, digest, playground)
                break
            except (ValueError, OSError):
                if attempt == 17:
                    raise
                time.sleep(5)
        compile_smoke(config['url'])
        return metadata
    except Exception:
        write_image(previous_image)
        command(*selected, 'up', '-d', '--no-build', '--no-deps', service)
        if previous_override is None:
            override.unlink()
        else:
            override.write_bytes(previous_override)
        raise


def deploy(config):
    release = read_json(API + '/latest')
    if release.get('draft') or release.get('prerelease') or not release['tag_name'].startswith('bhash-'):
        raise ValueError('Latest public release is not a stable compiler')
    compiler = version(release['tag_name'][6:])
    info = read_json(asset(release, 'release-info.json'))
    digest = info['compiler_sha256']
    if info['compiler_version'] != compiler or not re.fullmatch('[a-f0-9]{64}', digest):
        raise ValueError('Invalid published compiler provenance')
    playground = choose_playground(compiler, read_json(CHANNEL))
    try:
        existing = read_json(config['url'].rstrip('/') + '/version.json')
    except (OSError, ValueError):
        existing = {}
    current = existing.get('compilerVersion', '')
    if re.fullmatch(r'\d+\.\d+\.\d+', current) and tuple(map(int, current.split('.'))) > tuple(map(int, compiler.split('.'))):
        raise ValueError('Refusing an automatic compiler downgrade')
    try:
        verify_live(config['url'], compiler, digest, playground)
        print(f'Already current: Playground {playground}, compiler {compiler} / {digest}')
        return
    except (OSError, ValueError):
        pass
    image_release = read_json(API + '/tags/playground-' + playground)
    if image_release.get('draft') or image_release.get('prerelease') or image_release['tag_name'] != 'playground-' + playground:
        raise ValueError('Matching Playground image is not published')
    require_space([tempfile.gettempdir(), command('docker', 'info', '--format', '{{.DockerRootDir}}')])
    name = f'bhash-playground-{playground}-linux-amd64.tar.gz'
    with fetch(asset(image_release, 'SHA256SUMS')) as response:
        expected = checksum(response.read(16384).decode('ascii'), name)
    # Keep the old image and all volumes. Only this newly downloaded temporary
    # archive is automatically removed; Compose never receives down/prune flags.
    with tempfile.TemporaryDirectory(prefix='bhash-playground-release-') as temporary:
        archive = Path(temporary) / name
        hasher = hashlib.sha256()
        with fetch(asset(image_release, name)) as response, archive.open('wb') as output:
            size = 0
            while block := response.read(1024 * 1024):
                size += len(block)
                if size > 4 * 1024**3:
                    raise ValueError('Unexpectedly large Playground image')
                hasher.update(block)
                output.write(block)
        if hasher.hexdigest() != expected:
            raise ValueError('Playground archive checksum mismatch')
        command('docker', 'load', '--input', str(archive))
    image = 'bhash-playground:' + playground
    actual = command('docker', 'run', '--rm', '--network', 'none', '--read-only', '--entrypoint', 'sha256sum', image, '/opt/bhash/compiler.jar').split()[0]
    if actual != digest:
        raise ValueError('Image does not contain the published compiler JAR')
    metadata = json.loads(command('docker', 'run', '--rm', '--network', 'none', '--read-only', '--entrypoint', 'cat', image, '/opt/bhash/web/version.json'))
    if any(metadata.get(key) != value for key, value in [('compilerVersion', compiler), ('compilerSha256', digest), ('playgroundVersion', playground)]):
        raise ValueError('Image release metadata does not match the published compiler')
    immutable_image = command('docker', 'image', 'inspect', '--format', '{{.Id}}', image)
    result = switch_service(config, immutable_image, compiler, digest, playground)
    print(json.dumps(result, indent=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--config', type=Path)
    parser.add_argument('--verify-url')
    parser.add_argument('--compiler-version')
    parser.add_argument('--compiler-sha256')
    parser.add_argument('--playground-version')
    args = parser.parse_args()
    if args.verify_url:
        print(json.dumps(verify_live(args.verify_url, args.compiler_version, args.compiler_sha256, args.playground_version), indent=2))
    elif args.config:
        deploy(json.loads(args.config.read_text(encoding='utf-8')))
    else:
        parser.error('--config or --verify-url is required')


if __name__ == '__main__':
    main()
