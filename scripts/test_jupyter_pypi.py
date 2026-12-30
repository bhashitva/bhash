# SPDX-License-Identifier: Apache-2.0
import base64
import copy
import csv
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import urllib.error
import zipfile

import publish_jupyter_pypi as publisher
import publish_vscode_marketplace as compiler


def wheel(kernel='0.1.21', compiler=b'published compiler', name='bhash-jupyter', corrupt_record=False):
    base = f'bhash_jupyter-{kernel}.dist-info/'
    files = {'bhash_jupyter/assets/bhash-compiler.jar': compiler,
             base + 'METADATA': f'Metadata-Version: 2.1\nName: {name}\nVersion: {kernel}\n'.encode(),
             base + 'WHEEL': b'Wheel-Version: 1.0\nRoot-Is-Purelib: true\nTag: py3-none-any\n'}
    record = io.StringIO()
    writer = csv.writer(record)
    for path, data in files.items():
        digest = base64.urlsafe_b64encode(bytes.fromhex(publisher.sha256(data))).decode().rstrip('=')
        writer.writerow([path, 'sha256=' + ('invalid' if corrupt_record else digest), str(len(data))])
    writer.writerow([base + 'RECORD', '', ''])
    files[base + 'RECORD'] = record.getvalue().encode()
    output = io.BytesIO()
    with zipfile.ZipFile(output, 'w') as archive:
        for path, data in files.items():
            archive.writestr(path, data)
    return output.getvalue()


class JupyterPyPITest(unittest.TestCase):
    def setUp(self):
        self.compiler = b'published compiler'
        self.digest = publisher.sha256(self.compiler)
        self.wheel = wheel()
        self.name = 'bhash_jupyter-0.1.21-py3-none-any.whl'
        self.metadata = dict(kernelVersion='0.1.21', compilerVersion='0.33.0',
                             compilerSha256=self.digest, wheelSha256=publisher.sha256(self.wheel), package=self.name)
        self.project = dict(info=dict(name='bhash-jupyter'), releases={'0.1.21': [dict(
            filename=self.name, yanked=False, packagetype='bdist_wheel',
            url='https://files.pythonhosted.org/packages/wheel.whl', digests=dict(sha256=publisher.sha256(self.wheel)))]})

    def test_matching_current_and_future_kernel_versions(self):
        for kernel in ('0.1.21', '0.1.22', '1.0.0'):
            publisher.verify_wheel(wheel(kernel), kernel, self.digest)

    def test_wrong_compiler_identity_version_and_record_are_rejected(self):
        for data in (wheel(compiler=b'wrong compiler'), wheel(name='foreign-package'),
                     wheel(corrupt_record=True)):
            with self.subTest(data=publisher.sha256(data)), self.assertRaises(ValueError):
                publisher.verify_wheel(data, '0.1.21', self.digest)
        with self.assertRaises(KeyError):
            publisher.verify_wheel(self.wheel, '0.1.22', self.digest)

    def test_duplicate_and_unsafe_archive_members_are_rejected(self):
        for name in ('bhash_jupyter/assets/bhash-compiler.jar', '../outside.txt'):
            output = io.BytesIO(self.wheel)
            with zipfile.ZipFile(output, 'a') as archive:
                archive.writestr(name, b'bad')
            with self.assertRaisesRegex(ValueError, 'Duplicate, oversized or unsafe'):
                publisher.verify_wheel(output.getvalue(), '0.1.21', self.digest)

    def test_missing_pypi_project_can_be_published_but_is_not_reported_as_verified(self):
        with patch.object(publisher, 'pypi_project', return_value=None):
            self.assertFalse(publisher.verify_pypi(self.metadata, required=False))
            with self.assertRaises(TimeoutError):
                publisher.wait_for_pypi(self.metadata, 0)

    def test_pypi_404_is_pending_but_auth_or_server_errors_fail(self):
        for status in (404, 403, 500):
            with patch.object(publisher, 'download', side_effect=urllib.error.HTTPError(publisher.PYPI, status, '', {}, None)):
                if status == 404:
                    self.assertIsNone(publisher.pypi_project())
                else:
                    with self.assertRaises(urllib.error.HTTPError):
                        publisher.pypi_project()

    def test_identical_published_wheel_is_idempotent(self):
        with patch.object(publisher, 'pypi_project', return_value=self.project), patch.object(publisher, 'download', return_value=self.wheel):
            self.assertTrue(publisher.verify_pypi(self.metadata))

    def test_yanked_changed_or_foreign_downloads_are_rejected(self):
        for changes in (dict(yanked=True), dict(url='https://another.test/wheel.whl'),
                        dict(digests=dict(sha256='0'*64)), dict(packagetype='sdist')):
            project = copy.deepcopy(self.project)
            project['releases']['0.1.21'][0].update(changes)
            with self.subTest(changes=changes), patch.object(publisher, 'pypi_project', return_value=project), self.assertRaises(ValueError):
                publisher.verify_pypi(self.metadata, required=False)
        with patch.object(publisher, 'pypi_project', return_value=self.project), patch.object(publisher, 'download', return_value=b'tampered'), self.assertRaisesRegex(ValueError, 'checksum'):
            publisher.verify_pypi(self.metadata)

    def test_a_later_pypi_release_cannot_be_downgraded(self):
        project = copy.deepcopy(self.project)
        project['releases']['0.1.22'] = [dict(yanked=False)]
        with patch.object(publisher, 'pypi_project', return_value=project), self.assertRaisesRegex(ValueError, 'downgrade'):
            publisher.verify_pypi(self.metadata, required=False)

    def test_stage_binds_kernel_provenance_and_wheel_to_compiler_release(self):
        for compiler_version, kernel in (('0.33.0', '0.1.21'), ('0.36.0', '0.1.23'), ('0.40.0', '0.1.30')):
            info = dict(compiler_version=compiler_version, kernel_version=kernel,
                        compiler_sha256=self.digest, source_revision='a'*40)
            name = f'bhash_jupyter-{kernel}-py3-none-any.whl'
            jar_name = f'bhash-compiler-{compiler_version}.jar'
            payloads = {'release-info.json': json.dumps(info).encode(), name: wheel(kernel), jar_name: self.compiler}
            kernel_info = payloads['release-info.json']
            if compiler_version == '0.36.0':
                info['package_revision'] = 'c'*40
                kernel_info = payloads['release-info.json'] = json.dumps(info).encode()
            sums = ''.join(f'{publisher.sha256(data)}  {filename}\n' for filename, data in payloads.items()).encode()
            def release(tag, names):
                return dict(tag_name=tag, draft=False, prerelease=False, assets=[dict(
                    name=filename, state='uploaded', browser_download_url=f'https://github.com/bhashitva/bhash/releases/download/{tag}/{filename}') for filename in names])
            compiler_release = release('bhash-' + compiler_version, ['release-info.json', jar_name, jar_name + '.sha256'])
            kernel_release = release('jupyter-' + kernel, ['release-info.json', name, 'SHA256SUMS'])
            def download(url):
                filename = url.rsplit('/', 1)[1]
                if filename == 'SHA256SUMS':
                    return sums
                if filename.endswith('.sha256'):
                    return f'{self.digest}  {jar_name}\n'.encode()
                if filename == 'release-info.json' and '/jupyter-' in url:
                    return kernel_info
                if filename == 'release-info.json' and compiler_version == '0.36.0':
                    return json.dumps({**info, 'compiler_only': True, 'kernel_version': '0.1.22'}).encode()
                return payloads[filename]
            def read_json(url):
                if url == publisher.API + '/tags/jupyter-' + kernel:
                    return kernel_release
                self.assertEqual(url, publisher.API + '/tags/bhash-' + compiler_version)
                return compiler_release
            with (self.subTest(compiler=compiler_version), tempfile.TemporaryDirectory() as directory,
                  patch.object(publisher, 'read_json', side_effect=read_json),
                  patch.object(compiler, 'read_json', side_effect=read_json),
                  patch.object(compiler, 'download', side_effect=download),
                  patch.object(publisher, 'download', side_effect=download),
                  patch.object(publisher, 'pypi_project', return_value=None)):
                result = publisher.stage(Path(directory), kernel)
                self.assertEqual(result['compilerVersion'], compiler_version)
                self.assertEqual(result['kernelVersion'], kernel)
                self.assertEqual((Path(directory) / 'dist' / name).read_bytes(), payloads[name])
                payloads[name] = wheel(kernel, compiler=b'wrong compiler')
                with self.assertRaisesRegex(ValueError, 'wheel checksum'):
                    publisher.stage(Path(directory), kernel)
                payloads[name] = wheel(kernel)
                kernel_info = json.dumps({**info, 'source_revision': 'b'*40}).encode()
                sums = ''.join(f'{publisher.sha256(data)}  {filename}\n' for filename, data in {**payloads, 'release-info.json': kernel_info}.items()).encode()
                with self.assertRaisesRegex(ValueError, 'provenance mismatch'):
                    publisher.stage(Path(directory), kernel)


if __name__ == '__main__':
    unittest.main()
