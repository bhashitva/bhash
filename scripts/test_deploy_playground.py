# SPDX-License-Identifier: Apache-2.0
import json
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from types import SimpleNamespace

import deploy_playground as deploy


class PlaygroundDeploymentTest(unittest.TestCase):
    def test_insufficient_disk_space_prevents_loading_an_image(self):
        with patch.object(deploy.shutil, 'disk_usage', return_value=SimpleNamespace(free=12 * 1024**3)):
            deploy.require_space(['/tmp', '/var/lib/docker'])
        with patch.object(deploy.shutil, 'disk_usage', return_value=SimpleNamespace(free=12 * 1024**3 - 1)):
            with self.assertRaisesRegex(ValueError, 'free space'):
                deploy.require_space(['/var/lib/docker'])

    def test_live_checks_reject_wrong_compiler_hash_version_and_frontend(self):
        metadata = {'compilerVersion': '0.33.0', 'compilerSha256': 'a' * 64, 'playgroundVersion': '0.33.1'}
        html = b'<a href="https://github.com/bhashitva/bhash/releases/tag/bhash-0.33.0">CLI 0.33.0</a>'
        with patch.object(deploy, 'read_json', side_effect=[{'status': 'ok'}, metadata]), patch.object(deploy, 'fetch', return_value=io.BytesIO(html)):
            self.assertEqual(deploy.verify_live('https://play.bhashitva.org', '0.33.0', 'a' * 64, '0.33.1'), metadata)
        for key, value in [('compilerVersion', '0.32.0'), ('compilerSha256', 'b' * 64), ('playgroundVersion', '0.33.0')]:
            with self.subTest(key=key), patch.object(deploy, 'read_json', side_effect=[{'status': 'ok'}, metadata | {key: value}]):
                with self.assertRaises(ValueError):
                    deploy.verify_live('https://play.bhashitva.org', '0.33.0', 'a' * 64, '0.33.1')
        with patch.object(deploy, 'read_json', side_effect=[{'status': 'ok'}, metadata]), patch.object(deploy, 'fetch', return_value=io.BytesIO(html.replace(b'0.33.0', b'0.32.0'))):
            with self.assertRaisesRegex(ValueError, 'Stale'):
                deploy.verify_live('https://play.bhashitva.org', '0.33.0', 'a' * 64, '0.33.1')

    def test_frontend_patch_does_not_pin_future_compiler_releases(self):
        channel = {'compilerVersion': '0.33.0', 'playgroundVersion': '0.33.1'}
        self.assertEqual(deploy.choose_playground('0.33.0', channel), '0.33.1')
        self.assertEqual(deploy.choose_playground('0.34.0', channel), '0.34.0')
        with self.assertRaises(ValueError):
            deploy.choose_playground('0.33.0', channel | {'playgroundVersion': '0.32.0'})
        with self.assertRaises(ValueError):
            deploy.choose_playground('0.33.0', channel | {'playgroundVersion': '../invalid'})

    def test_only_exact_release_assets_and_unambiguous_checksums_are_accepted(self):
        name = 'bhash-playground-0.33.1-linux-amd64.tar.gz'
        metadata = {'tag_name': 'playground-0.33.1', 'assets': [{'name': name, 'state': 'uploaded',
            'browser_download_url': f'https://github.com/bhashitva/bhash/releases/download/playground-0.33.1/{name}'}]}
        self.assertTrue(deploy.asset(metadata, name).startswith('https://github.com/'))
        metadata['assets'][0]['browser_download_url'] = 'https://unexpected.example/image'
        with self.assertRaises(ValueError):
            deploy.asset(metadata, name)
        row = 'a' * 64 + '  ' + name + '\n'
        self.assertEqual(deploy.checksum(row, name), 'a' * 64)
        for invalid in ('', row + row, 'invalid  ' + name):
            with self.assertRaises(ValueError):
                deploy.checksum(invalid, name)

    def test_failed_deployment_restores_running_image_and_original_override(self):
        for existing in (False, True):
            with self.subTest(existing=existing), tempfile.TemporaryDirectory() as temporary:
                root = Path(temporary)
                compose = root / 'compose.yaml'
                compose.write_text('services: {}\n')
                override = root / 'playground-release.override.json'
                original = b'{"operator":"preserve exact bytes"}\n'
                if existing:
                    override.write_bytes(original)
                commands = []
                selected_images = []
                def command(*args):
                    commands.append(args)
                    if 'up' in args:
                        selected_images.append(json.loads(override.read_text())['services']['service']['image'])
                    if 'inspect' in args:
                        return 'sha256:old-image'
                    if args[-3:] == ('ps', '-q', 'service'):
                        return 'existing-container'
                    return ''
                config = {'directory': str(root), 'composeFiles': [str(compose)], 'service': 'service', 'url': 'https://play.bhashitva.org'}
                with patch.object(deploy, 'command', side_effect=command), patch.object(deploy, 'verify_live', side_effect=ValueError('wrong compiler')), patch.object(deploy.time, 'sleep'):
                    with self.assertRaisesRegex(ValueError, 'wrong compiler'):
                        deploy.switch_service(config, 'sha256:new-image', '0.33.0', 'a' * 64, '0.33.1')
                updates = [args for args in commands if 'up' in args]
                self.assertEqual(len(updates), 2)
                self.assertEqual(selected_images, ['sha256:new-image', 'sha256:old-image'])
                self.assertTrue(all('--no-deps' in args and '--no-build' in args for args in updates))
                self.assertFalse(any('down' in args or 'prune' in args for args in commands))
                self.assertEqual(override.read_bytes() if override.exists() else None, original if existing else None)


if __name__ == '__main__':
    unittest.main()
