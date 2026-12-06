# SPDX-License-Identifier: Apache-2.0
"""Metadata inspection and recoverable worker errors; no third-party packages needed."""
import importlib.metadata
import json
from pathlib import Path
import sys
import unittest
from unittest.mock import patch
from generate_pyodide_catalog import catalog,render,OUTPUT,VERSION

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/dev/bhash/python'
SOURCES='EXCEL_BINDINGS=PLOT_BINDINGS={}\n'+''.join((ROOT/name).read_text(encoding='utf-8')+'\n' for name in ('environment.py','arrays.py','worker.py'))

class PythonEnvironmentTest(unittest.TestCase):
    def setUp(self):
        self.scope={'__name__':'environment_tests'}
        exec(SOURCES,self.scope)
    def test_metadata_is_checked_without_importing_application_packages(self):
        with patch.object(importlib.metadata,'version',return_value='1.2.3') as version,patch('importlib.import_module') as application_import:
            report=self.scope['environment_report']({'version':'%d.%d'%sys.version_info[:2],'packages':{'some-package':'1.2.3'}})
        self.assertEqual({'some-package':'1.2.3'},report['packages'])
        version.assert_called_once_with('some-package');application_import.assert_not_called()
    def test_missing_or_wrong_versions_are_actionable(self):
        with patch.object(importlib.metadata,'version',side_effect=importlib.metadata.PackageNotFoundError('missing')):
            with self.assertRaisesRegex(RuntimeError,'Missing Python package missing==1.0.0'):
                self.scope['environment_report']({'packages':{'missing':'1.0.0'}})
        with patch.object(importlib.metadata,'version',return_value='2.0.0'):
            with self.assertRaisesRegex(RuntimeError,'expected 1.0.0, found 2.0.0'):
                self.scope['environment_report']({'packages':{'changed':'1.0.0'}})
    def test_interpreter_minor_is_checked(self):
        with self.assertRaisesRegex(RuntimeError,'interpreter mismatch'):
            self.scope['environment_report']({'version':'3.99','packages':{}})
    def test_worker_frames_environment_errors_and_remains_usable(self):
        state={'handles':{},'next_handle':1}
        bad={'version':1,'op':'environment','environment':{'version':'3.99','packages':{}}}
        header,body=self.scope['dispatch_binary'](json.dumps(bad),state,{})
        self.assertIn('error',json.loads(header));self.assertEqual(b'',body)
        good={**bad,'environment':{'version':'','packages':{}}}
        header,body=self.scope['dispatch_binary'](json.dumps(good),state,{})
        self.assertNotIn('error',json.loads(header));self.assertEqual(b'',body)
    def test_browser_catalog_is_canonical_and_bound_to_the_pinned_runtime(self):
        value=json.loads(OUTPUT.read_text(encoding='utf-8'))
        self.assertEqual(VERSION,value['pyodide'])
        self.assertEqual('2.2.5',value['packages']['numpy']['version'])
        self.assertEqual('24.2',value['packages']['packaging']['version'])
        self.assertEqual(OUTPUT.read_text(encoding='utf-8'),render(value))
    def test_catalog_normalizes_names_and_rejects_collisions(self):
        package=dict(package_type='package',install_dir='site',version='1.0.0',sha256='0'*64,file_name='some_package-1.0.0-py3-none-any.whl')
        lock=dict(info=dict(python='3.13.2'),packages={'Some_Package':package})
        self.assertEqual('Some_Package',catalog(lock)['packages']['some-package']['load'])
        lock['packages']['some-package']=package
        with self.assertRaises(ValueError):catalog(lock)
        self.assertEqual({},catalog(dict(info=lock['info'],packages={'tests':{**package,'file_name':'tests.tar'}}))['packages'])

if __name__=='__main__':unittest.main()
