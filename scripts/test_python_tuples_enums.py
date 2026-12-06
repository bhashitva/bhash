# SPDX-License-Identifier: Apache-2.0
"""Actual worker conversions, input rejection, bounded schemas and recovery."""
import enum
import http
import json
from pathlib import Path
import sys
import types
import unittest
import urllib.parse

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/dev/bhash/python'


class PythonTupleEnumTest(unittest.TestCase):
    def setUp(self):
        self.scope={'__name__':'tuple_enum_tests'}
        for name in ('environment.py','arrays.py','worker.py'):
            exec(compile((ROOT/name).read_text(encoding='utf-8'),str(ROOT/name),'exec'),self.scope)
        self.state={'handles':{},'next_handle':1}
        self.enum={'enum':dict(module='http',**{'class':'HTTPStatus'},members=['OK','NOT_FOUND'])}
        self.named={'namedtuple':dict(module='urllib.parse',**{'class':'ParseResult'},
                                     fields={k:'text' for k in reversed(urllib.parse.ParseResult._fields)})}

    def call(self,function,args=(),shape=None,kwargs=None):
        request=dict(version=1,op='call',module='tests',function='run',args=list(args),kwargs=kwargs or {},result='json')
        if shape is not None:request['resultShape']=json.dumps(shape)
        header,body=self.scope['dispatch_binary'](json.dumps(request),self.state,{'tests':{'run':function}})
        self.assertEqual(b'',body)
        return json.loads(header)

    def test_fixed_tuple_inputs_and_outputs_have_exact_arity_and_types(self):
        shape={'tuple':['text','integer']}
        def identity(value):
            self.assertIs(type(value),tuple)
            return value
        self.assertEqual(['भारत😀',2**63-1],self.call(identity,[dict(value=['भारत😀',2**63-1],shape=shape)],shape)['value'])
        for value in ([],['x'],['x',1,2],['x',True],['x',2**63]):
            called=[]
            result=self.call(lambda x:called.append(x),[dict(value=value,shape=shape)])
            self.assertIn('argument[0]',result['message']);self.assertFalse(called)
        for value in (['x',1],('x',),('x',1,2),('x',True),('x',2**63),None):
            self.assertIn('result',self.call(lambda:value,shape=shape)['message'])
        self.assertEqual(['x',1],self.call(lambda:('x',1),shape=shape)['value'])

    def test_named_tuples_use_exact_class_and_field_names_in_both_directions(self):
        value=urllib.parse.urlparse('https://example.org/भारत?q=1#end')
        def identity(value):
            self.assertIs(type(value),urllib.parse.ParseResult)
            return value
        wire=dict(value._asdict())
        self.assertEqual(wire,self.call(identity,[dict(value=wire,shape=self.named)],self.named)['value'])
        for bad in (tuple(value),value._asdict(),urllib.parse.urlsplit('https://example.org'),None):
            self.assertIn('declared named tuple',self.call(lambda:bad,shape=self.named)['message'])
        for wire in ({},dict(value._asdict(),extra='x')):
            self.assertIn('argument[0]',self.call(identity,[dict(value=wire,shape=self.named)],self.named)['message'])

    def test_enums_are_checked_by_identity_and_canonical_member_name(self):
        def identity(value):
            self.assertIs(value,http.HTTPStatus.OK)
            return value
        self.assertEqual('OK',self.call(identity,[dict(value='OK',shape=self.enum)],self.enum)['value'])
        for value in ('CREATED',200,True,None):
            called=[]
            error=self.call(lambda x:called.append(x),[dict(value=value,shape=self.enum)])
            self.assertIn('argument[0]',error['message']);self.assertFalse(called)
        for value in (200,'OK',http.HTTPStatus.CREATED,None):
            self.assertIn('result',self.call(lambda:value,shape=self.enum)['message'])
        self.assertIsNone(self.call(lambda:None,shape={'nullable':self.enum})['value'])
        self.assertEqual('NOT_FOUND',self.call(lambda:http.HTTPStatus.NOT_FOUND,shape=self.enum)['value'])

    def test_plain_and_text_enums_aliases_flags_and_wrong_classes(self):
        class Plain(enum.Enum):A=1;B=None
        class Text(str,enum.Enum):A='a'
        class Alias(enum.Enum):A=1;B=1
        class Flags(enum.Flag):A=1;B=2
        module=types.ModuleType('_bhash_enum_test')
        for cls in (Plain,Text,Alias,Flags):setattr(module,cls.__name__,cls)
        sys.modules[module.__name__]=module
        self.addCleanup(sys.modules.pop,module.__name__)
        for cls in (Plain,Text,Flags):
            shape={'enum':dict(module=module.__name__,**{'class':cls.__name__},members=['A'])}
            self.assertEqual('A',self.call(lambda x:x,[dict(value='A',shape=shape)],shape)['value'])
            wrong=Plain.A if cls is Flags else Flags.A
            self.assertIn('error',self.call(lambda:wrong,shape=shape))
        shape={'enum':dict(module=module.__name__,**{'class':'Alias'},members=['B'])}
        self.assertIn('error',self.call(lambda:Alias.A,shape=shape))
        shape={'enum':dict(module=module.__name__,**{'class':'Flags'},members=['A','B'])}
        self.assertIn('error',self.call(lambda:Flags.A|Flags.B,shape=shape))
        shape={'enum':dict(module=module.__name__,**{'class':'Plain'},members=['A'])}
        self.assertEqual(1,self.call(lambda x:x.value,[dict(value='A',shape=shape)])['value'])
        self.assertIn('error',self.call(lambda x:int(x),[dict(value='A',shape=shape)]))

    def test_missing_targets_keep_nested_value_paths_and_nullable_none(self):
        for original,value,wire in ((self.enum,http.HTTPStatus.OK,'OK'),
                                    (self.named,urllib.parse.urlparse('https://example.org'),urllib.parse.urlparse('https://example.org')._asdict())):
            for key,replacement in (('class','MissingPythonType'),('module','_bhash_missing_python_package')):
                shape=json.loads(json.dumps(original));next(iter(shape.values()))[key]=replacement
                nested={'record':{'nested':shape}}
                result=self.call(lambda:{'nested':value},shape=nested)
                self.assertIn('result.nested: cannot resolve',result['message'])
                called=[]
                result=self.call(lambda x:called.append(x),[dict(value={'nested':wire},shape=nested)])
                self.assertIn('argument[0].nested: cannot resolve',result['message']);self.assertFalse(called)
                self.assertIsNone(self.call(lambda:None,shape={'nullable':shape})['value'])
                self.assertEqual('OK',self.call(lambda:http.HTTPStatus.OK,shape=self.enum)['value'])

    def test_nested_nullable_values_and_keywords_round_trip(self):
        shape={'record':{'packet':{'tuple':[self.enum,{'nullable':self.named},{'list':{'nullable':{'tuple':['number','integer']}}}]},
                         'choices':{'map':{'nullable':self.enum}}}}
        value={'packet':['OK',None,[[0.5,4],None]],'choices':{'yes':'NOT_FOUND','none':None}}
        def identity(*,value):
            self.assertIs(type(value['packet']),tuple)
            self.assertIs(value['packet'][0],http.HTTPStatus.OK)
            self.assertIs(type(value['packet'][2][0]),tuple)
            return value
        self.assertEqual(value,self.call(identity,shape=shape,kwargs={'value':dict(value=value,shape=shape)})['value'])
        value['packet'][0]='CREATED'
        self.assertIn('argument.value.packet[0]',self.call(identity,shape=shape,kwargs={'value':dict(value=value,shape=shape)})['message'])

    def test_schema_bounds_and_control_frame_bounds_recover(self):
        bad=[{'tuple':[]},{'tuple':['text']*33}, {'enum':dict(module='bad..module',**{'class':'Type'},members=['A'])},
             {'enum':dict(module='http',**{'class':'HTTPStatus'},members=['OK','OK'])}]
        deep={'tuple':['integer']}
        for _ in range(7):deep={'nullable':deep}
        bad.append(deep)
        for shape in bad:self.assertIn('error',self.call(lambda:None,shape=shape))
        # Large valid metadata must be rejected before any target function runs.
        shape={'enum':dict(module='a'*17000,**{'class':'Type'},members=['A'])}
        called=[]
        self.assertIn('16 KiB',self.call(lambda x:called.append(x),[dict(value='A',shape=shape)])['message'])
        self.assertFalse(called)
        self.assertIn('error',self.call(lambda:('x'*1_048_576,1),shape={'tuple':['text','integer']}))
        self.assertEqual(['ok',1],self.call(lambda:('ok',1),shape={'tuple':['text','integer']})['value'])


if __name__=='__main__':unittest.main()
