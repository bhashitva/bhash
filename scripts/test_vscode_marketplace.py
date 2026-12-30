# SPDX-License-Identifier: Apache-2.0
import gzip
import io
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import publish_vscode_marketplace as publisher


def package(version='0.33.0', compiler=b'published compiler', publisher_name='bhashitva', xml_version=None):
    output = io.BytesIO()
    with zipfile.ZipFile(output, 'w') as archive:
        archive.writestr('extension/package.json', json.dumps(dict(name='bhash', publisher=publisher_name, version=version)))
        archive.writestr('extension/server/bhash-compiler.jar', compiler)
        archive.writestr('extension.vsixmanifest', f'<PackageManifest xmlns="http://schemas.microsoft.com/developer/vsx-schema/2011"><Metadata><Identity Id="bhash" Publisher="{publisher_name}" Version="{xml_version or version}"/></Metadata></PackageManifest>')
    return output.getvalue()


class MarketplaceTest(unittest.TestCase):
    def setUp(self):
        self.compiler = b'published compiler'
        self.digest = publisher.sha256(self.compiler)
        self.vsix = package()
        self.metadata = dict(extensionVersion='0.33.0', compilerVersion='0.33.0',
                             compilerSha256=self.digest, vsixSha256=publisher.sha256(self.vsix))

    def test_matching_current_and_future_versions(self):
        for version in ('0.33.0', '0.40.0', '1.0.0'):
            publisher.verify_vsix(package(version), version, self.digest)

    def test_stale_manifest_xml_publisher_and_compiler_are_rejected(self):
        for data in (package('0.32.0'), package(xml_version='0.32.0'),
                     package(publisher_name='another'), package(compiler=b'another compiler')):
            with self.subTest(data=publisher.sha256(data)), self.assertRaises(ValueError):
                publisher.verify_vsix(data, '0.33.0', self.digest)

    def test_duplicate_entries_are_rejected(self):
        output = io.BytesIO(self.vsix)
        with zipfile.ZipFile(output, 'a') as archive:
            archive.writestr('extension/package.json', '{}')
        with self.assertRaisesRegex(ValueError, 'duplicate'):
            publisher.verify_vsix(output.getvalue(), '0.33.0', self.digest)

    def test_draft_prerelease_and_foreign_tags_are_rejected(self):
        for values in (dict(draft=True), dict(prerelease=True), dict(tag_name='vscode-0.33.0')):
            release = dict(tag_name='bhash-0.33.0', draft=False, prerelease=False)
            release.update(values)
            with self.subTest(values=values), self.assertRaises(ValueError):
                publisher.release_identity(release, 'bhash-')

    def test_staging_checks_both_download_checksums_and_provenance(self):
        extension_version = '0.33.1'
        def release(prefix):
            tag = prefix + ('0.33.0' if prefix == 'bhash-' else extension_version)
            names = (['release-info.json', 'bhash-compiler-0.33.0.jar', 'bhash-compiler-0.33.0.jar.sha256']
                     if prefix == 'bhash-' else [f'bhash-vscode-{extension_version}.vsix', f'bhash-vscode-{extension_version}.vsix.sha256'])
            return dict(tag_name=tag, draft=False, prerelease=False,
                        assets=[dict(name=name, state='uploaded', browser_download_url=f'https://github.com/bhashitva/bhash/releases/download/{tag}/{name}') for name in names])
        vsix = package(extension_version)
        info = dict(compiler_version='0.33.0', compiler_sha256=self.digest, source_revision='a'*40)
        payloads = {'bhash-compiler-0.33.0.jar': self.compiler, f'bhash-vscode-{extension_version}.vsix': vsix,
                    'release-info.json': json.dumps(info).encode()}
        def download(url):
            name = url.rsplit('/', 1)[1]
            if name.endswith('.sha256'):
                name = name[:-7]
                return f'{publisher.sha256(payloads[name])}  {name}\n'.encode()
            return payloads[name]
        def read_json(url):
            if url == publisher.API + '?per_page=10&page=1':
                newer = dict(tag_name='bhash-0.36.0', assets=[dict(
                    name='bhash-compiler-0.36.0.jar', digest='sha256:' + '0'*64)])
                matching = release('bhash-')
                matching['assets'][1]['digest'] = 'sha256:' + self.digest
                return [newer, matching]
            if url == publisher.API + '/tags/vscode-' + extension_version:
                return release('vscode-')
            self.assertEqual(url, publisher.API + '/tags/bhash-0.33.0')
            return release('bhash-')
        with tempfile.TemporaryDirectory() as directory, patch.object(publisher, 'read_json', side_effect=read_json), patch.object(publisher, 'download', side_effect=download), patch.object(publisher, 'marketplace_versions', return_value=[]):
            result = publisher.stage(Path(directory), extension_version)
            self.assertEqual((result['extensionVersion'], result['compilerVersion']), (extension_version, '0.33.0'))
            self.assertEqual((Path(directory) / result['package']).read_bytes(), vsix)
            with patch.object(publisher, 'marketplace_versions', return_value=[dict(version=extension_version)]), patch.object(publisher, 'download', return_value=vsix) as marketplace_download:
                self.assertTrue(publisher.verify_marketplace(result))
                marketplace_download.assert_called_once_with(f'{publisher.GALLERY}/publishers/bhashitva/vsextensions/bhash/{extension_version}/vspackage')
            payloads['bhash-compiler-0.33.0.jar'] = b'tampered'
            with self.assertRaisesRegex(ValueError, 'compiler checksum'):
                publisher.stage(Path(directory), extension_version)

    def test_unpublished_or_unmatched_compiler_cannot_be_selected(self):
        release = dict(tag_name='bhash-0.34.0', assets=[dict(
            name='bhash-compiler-0.34.0.jar', digest='sha256:' + self.digest)])
        for changes in (dict(draft=True), dict(prerelease=True), dict(assets=[])):
            with patch.object(publisher, 'read_json', return_value=[{**release, **changes}]):
                with self.assertRaisesRegex(ValueError, 'No stable compiler'):
                    publisher.compiler_for_vsix(self.digest)

    def test_missing_version_waits_but_downgrade_or_different_bytes_fail(self):
        with patch.object(publisher, 'marketplace_versions', return_value=[dict(version='0.32.1')]):
            self.assertFalse(publisher.verify_marketplace(self.metadata, required=False))
            with self.assertRaises(TimeoutError):
                publisher.wait_for_marketplace(self.metadata, 0)
        with patch.object(publisher, 'marketplace_versions', return_value=[dict(version='0.34.0')]):
            with self.assertRaisesRegex(ValueError, 'downgrade'):
                publisher.verify_marketplace(self.metadata, required=False)
        for data in (package(compiler=b'tampered'), self.vsix + b'changed bytes'):
            with patch.object(publisher, 'marketplace_versions', return_value=[dict(version='0.33.0')]), patch.object(publisher, 'download', return_value=data), self.assertRaises(ValueError):
                publisher.verify_marketplace(self.metadata, required=False)

    def test_existing_version_is_verified_and_safe_to_retry(self):
        with patch.object(publisher, 'marketplace_versions', return_value=[dict(version='0.33.0')]), patch.object(publisher, 'download', return_value=self.vsix):
            self.assertTrue(publisher.verify_marketplace(self.metadata))

    def test_gzip_marketplace_transport_is_decoded_before_checksum(self):
        response = io.BytesIO(gzip.compress(self.vsix))
        response.headers = {'Content-Encoding': 'gzip'}
        with patch.object(publisher, 'fetch', return_value=response):
            self.assertEqual(publisher.download('https://example.test/package'), self.vsix)

    def test_api_token_is_scoped_to_exact_repository_host_and_cannot_redirect(self):
        response = io.BytesIO(b'{"tag_name":"bhash-0.33.0"}')
        with patch.dict(os.environ, {'GH_TOKEN': 'test-only-token'}), patch.object(publisher.urllib.request, 'build_opener') as opener:
            opener.return_value.open.return_value = response
            self.assertEqual(publisher.read_json(publisher.API + '/latest')['tag_name'], 'bhash-0.33.0')
            request = opener.return_value.open.call_args.args[0]
            self.assertEqual(request.get_header('Authorization'), 'Bearer test-only-token')
            self.assertIsInstance(opener.call_args.args[0], publisher.NoApiRedirects)
        with self.assertRaisesRegex(ValueError, 'redirect'):
            publisher.NoApiRedirects().redirect_request(None, None, 302, '', {}, 'https://another.test')
        with patch.dict(os.environ, {'GH_TOKEN': 'test-only-token'}), patch.object(publisher, 'public_read_json', return_value={}) as public, patch.object(publisher.urllib.request, 'build_opener') as opener:
            for url in ('https://github.com/bhashitva/bhash/releases/download/file',
                        'https://marketplace.visualstudio.com/',
                        'https://api.github.com.attacker.test/repos/bhashitva/bhash/releases/latest',
                        'https://api.github.com/repos/another/repository/releases/latest',
                        'http://api.github.com/repos/bhashitva/bhash/releases/latest'):
                publisher.read_json(url)
            self.assertEqual(public.call_count, 5)
            opener.assert_not_called()

    def test_public_asset_download_never_uses_the_api_credential(self):
        response = io.BytesIO(self.vsix)
        response.headers = {}
        with patch.dict(os.environ, {'GH_TOKEN': 'test-only-token'}), patch.object(publisher, 'fetch', return_value=response) as fetch:
            self.assertEqual(publisher.download('https://github.com/public.vsix'), self.vsix)
            fetch.assert_called_once_with('https://github.com/public.vsix')


if __name__ == '__main__':
    unittest.main()
