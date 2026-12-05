# SPDX-License-Identifier: Apache-2.0
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

SCRIPT=Path(__file__).with_name('publish_python_release.py')
spec=importlib.util.spec_from_file_location('publisher',SCRIPT)
publisher=importlib.util.module_from_spec(spec);spec.loader.exec_module(publisher)

class ReleasePublicationTest(unittest.TestCase):
    def test_checksums_reject_tampered_and_omitted_payloads(self):
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary);(root/'payload').write_bytes(b'expected')
            (root/'SHA256SUMS').write_text(hashlib.sha256(b'expected').hexdigest()+'  payload\n')
            self.assertEqual({'payload'},publisher.verify(root))
            (root/'payload').write_bytes(b'changed')
            with self.assertRaises(AssertionError):publisher.verify(root)
            (root/'SHA256SUMS').write_text('')
            with self.assertRaises(AssertionError):publisher.verify(root)

    def test_annotated_tags_are_compared_to_their_commit(self):
        response=subprocess.CompletedProcess([],0,'a'*40+'\trefs/tags/test\n'+'b'*40+'\trefs/tags/test^{}\n','')
        with patch.object(publisher,'run',return_value=response):self.assertEqual('b'*40,publisher.tag_sha('test'))

    def test_dry_run_validates_every_release_without_remote_actions(self):
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary)
            groups={
                'python-release-packages':['bhash-compiler-0.31.0.jar','bhash-compiler-0.31.0.jar.sha256','bhash-python-examples-0.31.0.zip','release-info.json','bhash-vscode-0.31.0.vsix','bhash-vscode-0.31.0.vsix.sha256','bhash_jupyter-0.1.19-py3-none-any.whl','hindi-starter.ipynb','compression.ipynb','python.ipynb'],
                'python-release-playground':['bhash-playground-0.31.0-linux-amd64.tar.gz'],
                **{f'python-release-book-{lang}':[f'bhash-book-1.4.0-{lang}.pdf',f'bhash-book-1.4.0-{lang}-offline.zip'] for lang in ('hi','en')}
            }
            for name,files in groups.items():
                folder=root/name;folder.mkdir()
                for file in files:(folder/file).write_bytes(b'payload')
                if name=='python-release-packages':(folder/'release-info.json').write_text(json.dumps({'source_revision':'a'*40,'compiler_version':'0.31.0','kernel_version':'0.1.19'}))
                (folder/'SHA256SUMS').write_text(''.join(hashlib.sha256((folder/f).read_bytes()).hexdigest()+'  '+f+'\n' for f in files))
            with patch.object(sys,'argv',[str(SCRIPT),str(root),'--source-sha','a'*40]),patch.object(publisher,'run',side_effect=AssertionError('Remote action during dry run')):publisher.main()
            with patch.object(sys,'argv',[str(SCRIPT),str(root),'--source-sha','b'*40]),patch.object(publisher,'run',side_effect=AssertionError('Remote action before source validation')):
                with self.assertRaises(AssertionError):publisher.main()

if __name__=='__main__':unittest.main()
