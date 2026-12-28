# SPDX-License-Identifier: Apache-2.0
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile
from unittest.mock import patch

SCRIPT=Path(__file__).with_name('publish_python_release.py')
spec=importlib.util.spec_from_file_location('publisher',SCRIPT)
publisher=importlib.util.module_from_spec(spec);spec.loader.exec_module(publisher)

class ReleasePublicationTest(unittest.TestCase):
    def test_publication_cannot_bypass_release_gates(self):
        with patch.object(sys, 'argv', [str(SCRIPT), 'missing-payloads', '--source-sha', 'a'*40, '--publish']), patch.object(publisher, 'run') as command:
            with self.assertRaises(SystemExit):
                publisher.main()
            command.assert_not_called()
        with patch.object(sys, 'argv', [str(SCRIPT), 'missing-payloads', '--source-sha', 'a'*40, '--source-run', '123', '--publish']), patch.object(publisher, 'run', side_effect=ValueError('Missing required release job')) as command:
            with self.assertRaisesRegex(ValueError, 'Missing required release job'):
                publisher.main()
            self.assertEqual(command.call_count, 1)
            self.assertIn('verify_release_gates.py', command.call_args.args[1])
            self.assertEqual(command.call_args.args[-4:], ('--run', '123', '--source-sha', 'a'*40))

    def test_container_uses_the_provenance_version_and_exact_compiler_bytes(self):
        stage_spec=importlib.util.spec_from_file_location('container_stage',SCRIPT.with_name('stage_platform_release.py'))
        stage=importlib.util.module_from_spec(stage_spec);stage_spec.loader.exec_module(stage)
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary);payload=b'verified compiler'
            for version in ('0.33.0','0.40.0'):
                (root/f'bhash-compiler-{version}.jar').write_bytes(payload)
                metadata={'compiler_version':version,'compiler_sha256':hashlib.sha256(payload).hexdigest()}
                (root/'release-info.json').write_text(json.dumps(metadata))
                actual=stage.stage_container_compiler(root,root/'context')
                self.assertEqual('bhash-compiler.jar',actual.name)
                self.assertEqual(payload,actual.read_bytes())
            metadata['compiler_sha256']='0'*64
            (root/'release-info.json').write_text(json.dumps(metadata))
            with self.assertRaisesRegex(ValueError,'provenance'):
                stage.stage_container_compiler(root,root/'context')
            metadata['compiler_version']='../invalid'
            (root/'release-info.json').write_text(json.dumps(metadata))
            with self.assertRaisesRegex(ValueError,'version'):
                stage.stage_container_compiler(root,root/'context')

    def test_documentation_assets_do_not_break_compiler_publication_retries(self):
        version = publisher.COMPILER
        expected = {f'bhash-compiler-{version}.jar', 'SHA256SUMS'}
        self.assertTrue(publisher.compiler_payload_asset(f'bhash-{version}', 'SHA256SUMS', expected))
        names = {f'bhash-book-{version}-{language}{ending}' for language in ('hi', 'en')
                 for ending in ('.pdf', '-offline.zip')}
        names |= {f'bhash-api-reference-{version}.zip', f'bhash-documentation-{version}.json',
                  f'bhash-documentation-{version}-SHA256SUMS'}
        self.assertEqual(len(names), 7)
        for name in names:
            self.assertFalse(publisher.compiler_payload_asset(f'bhash-{version}', name, expected))
            with self.assertRaisesRegex(AssertionError, 'Unexpected asset'):
                publisher.compiler_payload_asset(f'vscode-{version}', name, expected)
        for name in ('unexpected.zip', 'bhash-book-999.0.0-hi.pdf', '../bhash-documentation.json'):
            with self.assertRaisesRegex(AssertionError, 'Unexpected asset'):
                publisher.compiler_payload_asset(f'bhash-{version}', name, expected)

    def test_draft_metadata_uses_the_numeric_release_url(self):
        url='https://api.github.com/repos/bhashitva/bhash/releases/123'
        responses=[subprocess.CompletedProcess([],0,json.dumps({'apiUrl':url}),''),
                   subprocess.CompletedProcess([],0,json.dumps({'draft':True,'assets':[]}), '')]
        with patch.object(publisher,'run',side_effect=responses) as command:
            self.assertEqual({'draft':True,'assets':[]},publisher.release_metadata('bhash-0.32.0'))
            self.assertEqual(('gh','api',url),command.call_args.args)

    def test_only_empty_draft_starters_can_be_recovered(self):
        asset={'name':'payload','state':'starter','size':0,'id':123}
        self.assertTrue(publisher.recoverable_starter({'draft':True},asset))
        self.assertFalse(publisher.recoverable_starter({'draft':False},{**asset,'state':'uploaded','size':42}))
        for release,changes in [({'draft':False},{}),({'draft':True},{'size':1}),({'draft':True},{'state':'unknown'}),({'draft':True},{'id':0})]:
            with self.subTest(release=release,changes=changes),self.assertRaises(AssertionError):
                publisher.recoverable_starter(release,{**asset,**changes})

    def test_examples_archive_runs_the_generator_without_a_checkout(self):
        stage_spec=importlib.util.spec_from_file_location('platform_stage',SCRIPT.with_name('stage_platform_release.py'))
        stage=importlib.util.module_from_spec(stage_spec);stage_spec.loader.exec_module(stage)
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary);archive=stage.python_examples(root);original=archive.read_bytes()
            self.assertEqual(original,stage.python_examples(root).read_bytes())
            with zipfile.ZipFile(archive) as bundle:bundle.extractall(root/'consumer')
            consumer=root/'consumer'
            projects=sorted((consumer/'examples').glob('typed-wrappers*'))
            self.assertEqual(7,len(projects))
            for project in projects:
                result=subprocess.run([sys.executable,str(consumer/'scripts/generate_python_bindings.py'),
                    str(project/'bindings.json'),'--output',str(project/'src/generated.bhash'),'--check'],capture_output=True)
                self.assertEqual(0,result.returncode,result.stderr.decode('utf-8',errors='replace'))
            self.assertTrue((consumer/'LICENSE').is_file())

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
                'python-release-packages':['bhash-compiler-0.32.0.jar','bhash-compiler-0.32.0.jar.sha256','bhash-python-examples-0.32.0.zip','release-info.json','bhash-vscode-0.32.0.vsix','bhash-vscode-0.32.0.vsix.sha256','bhash_jupyter-0.1.20-py3-none-any.whl','hindi-starter.ipynb','compression.ipynb','python.ipynb'],
                'python-release-playground':['bhash-playground-0.32.0-linux-amd64.tar.gz'],
            }
            groups={name:[file.replace('0.32.0',publisher.COMPILER).replace('0.1.20',publisher.KERNEL)
                          for file in files] for name,files in groups.items()}
            for name,files in groups.items():
                folder=root/name;folder.mkdir()
                for file in files:(folder/file).write_bytes(b'payload')
                if name=='python-release-packages':(folder/'release-info.json').write_text(json.dumps({'source_revision':'a'*40,'compiler_version':publisher.COMPILER,'kernel_version':publisher.KERNEL,'compiler_sha256':hashlib.sha256(b'payload').hexdigest()}))
                (folder/'SHA256SUMS').write_text(''.join(hashlib.sha256((folder/f).read_bytes()).hexdigest()+'  '+f+'\n' for f in files))
            with patch.object(sys,'argv',[str(SCRIPT),str(root),'--source-sha','a'*40]),patch.object(publisher,'run',side_effect=AssertionError('Remote action during dry run')):publisher.main()
            with patch.object(sys,'argv',[str(SCRIPT),str(root),'--source-sha','b'*40]),patch.object(publisher,'run',side_effect=AssertionError('Remote action before source validation')):
                with self.assertRaises(AssertionError):publisher.main()

    def test_compiler_only_plan_requires_matching_provenance_and_jar(self):
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary)
            folder=root/'python-release-packages'
            folder.mkdir()
            jar=folder/f'bhash-compiler-{publisher.COMPILER}.jar'
            jar.write_bytes(b'compiler')
            (folder/(jar.name+'.sha256')).write_text(hashlib.sha256(jar.read_bytes()).hexdigest()+'  '+jar.name)
            (folder/f'bhash-python-examples-{publisher.COMPILER}.zip').write_bytes(b'examples')
            metadata={'source_revision':'a'*40,'compiler_version':publisher.COMPILER,'kernel_version':publisher.KERNEL,
                      'compiler_sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'compiler_only':True}
            def write_inventory():
                (folder/'release-info.json').write_text(json.dumps(metadata))
                (folder/'SHA256SUMS').write_text(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n'
                                                         for p in folder.iterdir() if p.name!='SHA256SUMS'))
            write_inventory()
            with patch.object(sys,'argv',[str(SCRIPT),str(root),'--source-sha','a'*40,'--compiler-only']),patch.object(publisher,'run',side_effect=AssertionError('Unexpected remote action')):
                publisher.main()
                for field,value in [('compiler_only',False),('compiler_sha256','b'*64)]:
                    original=metadata[field]
                    metadata[field]=value
                    write_inventory()
                    with self.assertRaises(AssertionError):publisher.main()
                    metadata[field]=original

if __name__=='__main__':unittest.main()
