# SPDX-License-Identifier: Apache-2.0
"""Structured value checks through the actual bounded worker dispatch."""
import dataclasses
import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/dev/bhash/python'


class PythonRecordTest(unittest.TestCase):
    def setUp(self):
        self.scope={'__name__':'record_tests'}
        for name in ('environment.py','arrays.py','worker.py'):
            exec(compile((ROOT/name).read_text(encoding='utf-8'),str(ROOT/name),'exec'),self.scope)
        self.state={'handles':{},'next_handle':1}
        self.shape={'record':{'name':'text','details':{'record':{'count':'integer'}},
                              'values':{'list':{'nullable':'number'}}}}

    def call(self,value,shape=None):
        request=dict(version=1,op='call',module='records',function='run',args=[],result='json',
                     resultShape=json.dumps(self.shape if shape is None else shape))
        header,body=self.scope['dispatch_binary'](json.dumps(request),self.state,{'records':{'run':lambda:value}})
        self.assertEqual(b'',body)
        return json.loads(header)

    def value(self):
        return dict(name='भारत😀',details=dict(count=2**63-1),values=[None,1,2.5,-0.0])

    def test_dictionaries_dataclasses_and_nested_collections_are_copies(self):
        @dataclasses.dataclass(slots=True,frozen=True)
        class Details:
            count:int
        @dataclasses.dataclass
        class Data:
            name:str
            details:Details
            values:list
        original=self.value()
        self.assertEqual(original,self.call(original)['value'])
        self.assertEqual(original,self.call(Data(original['name'],Details(2**63-1),original['values']))['value'])
        self.assertEqual([original],self.call([original],{'list':self.shape})['value'])
        self.assertEqual({'a':original},self.call({'a':original},{'map':self.shape})['value'])
        self.assertIsNone(self.call(None,{'nullable':self.shape})['value'])
        self.assertEqual(2**63-1,original['details']['count'])

    def test_field_paths_missing_extra_null_and_scalar_mismatches_recover(self):
        for value,path in [({},'missing='),({**self.value(),'extra':0},'extra='),
                           ({**self.value(),'details':{}},'result.details'),
                           ({**self.value(),'details':{'count':True}},'result.details.count'),
                           ({**self.value(),'details':{'count':2**63}},'result.details.count'),
                           ({**self.value(),'values':[False]},'result.values[0]'),
                           ({**self.value(),'values':[float('inf')]},'result.values[0]'),
                           ({**self.value(),'values':[10**1000]},'result.values[0]'),
                           ({**self.value(),'details':None},'result.details'),
                           ({1:0},'result'),(DetailsClass,'result'),(object(),'result')]:
            with self.subTest(value=value):
                result=self.call(value);self.assertIn('error',result);self.assertIn(path,result['message'])
                self.assertIn('value',self.call(self.value()))

    def test_invalid_shapes_depth_expansion_and_frame_bounds(self):
        deep='integer'
        for _ in range(8):deep={'list':deep}
        wide={'record':{f'f{i}':'integer' for i in range(33)}}
        for shape in ({'record':{}},{'record':{'a.b':'integer'}},{'record':{'a':'handle'}},deep,wide):
            self.assertIn('error',self.call({},shape))
        large=self.value();large['name']='x'*1_048_576
        self.assertIn('error',self.call(large))
        cycle=self.value();cycle['values']=[cycle]
        self.assertIn('result.values[0]',self.call(cycle)['message'])
        self.assertIn('value',self.call(self.value()))


@dataclasses.dataclass
class DetailsClass:
    count:int


if __name__=='__main__':unittest.main()
