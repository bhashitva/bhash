# SPDX-License-Identifier: Apache-2.0
"""Binary framing and NumPy conversion contracts; run with the optional NumPy environment."""
import json
from pathlib import Path
import struct
import subprocess
import sys
import unittest
from unittest.mock import patch

import numpy as np

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/dev/bhash/python'
SOURCES='EXCEL_BINDINGS=PLOT_BINDINGS={}\n'+''.join((ROOT/name).read_text(encoding='utf-8')+'\n' for name in ('arrays.py','worker.py'))


class PythonBinaryArrayTest(unittest.TestCase):
    def setUp(self):
        self.scope={'__name__':'bhash_array_tests'}
        exec(SOURCES,self.scope)
        self.state={'handles':{},'next_handle':1}

    def call(self,value=None,kind='int64_array',arguments=None,payload=b'',**extra):
        request=dict(version=1,op='call',module='arraytests',function='run',args=arguments or [],kwargs={},result=kind,binary=len(payload))
        request.update(extra)
        header,body=self.scope['dispatch_binary'](json.dumps(request),self.state,{'arraytests':{'run':value if callable(value) else lambda:value}},payload)
        return json.loads(header),body

    def test_large_exact_integer_transfer_uses_raw_bytes(self):
        values=np.full(200000,2**63-1,dtype='<i8');values[1]=-(2**63)
        payload=values.tobytes();args=[{'array':dict(dtype='int64',length=values.size,offset=0)}]
        header,body=self.call(lambda x:x,arguments=args,payload=payload)
        self.assertLess(len(json.dumps(header)),256)
        self.assertGreater(len(body),1048576)
        self.assertEqual(payload,body)
        self.assertEqual({'dtype':'int64','length':200000},header['value'])

    def test_empty_signed_zero_endianness_and_strides(self):
        for kind,value in [('int64_array',np.array([],dtype='int64')),
                           ('float64_array',np.array([-0.0,2.5],dtype='float64')),
                           ('int64_array',np.arange(9,dtype='>i8')[::-2]),
                           ('float64_array',np.arange(9,dtype='>f8')[::2])]:
            with self.subTest(kind=kind,value=value):
                header,body=self.call(value,kind)
                self.assertNotIn('error',header)
                expected=value.astype('<i8' if kind=='int64_array' else '<f8').tobytes()
                self.assertEqual(expected,body)
                self.assertEqual(len(body),header['binary'])

    def test_input_is_an_owned_writable_copy(self):
        payload=struct.pack('<qq',7,8)
        def mutate(value):
            self.assertTrue(value.flags.owndata and value.flags.writeable)
            value[0]=99
            return value
        header,body=self.call(mutate,arguments=[{'array':dict(dtype='int64',length=2,offset=0)}],payload=payload)
        self.assertNotIn('error',header)
        self.assertEqual(struct.pack('<qq',7,8),payload)
        self.assertEqual(struct.pack('<qq',99,8),body)

    def test_invalid_result_shapes_dtypes_and_nonfinite_values_recover(self):
        bad=[np.array([1],dtype='int32'),np.array([1],dtype='uint64'),np.array([True]),
             np.array([1],dtype=object),np.array([[1]],dtype='int64'),np.array(1,dtype='int64'),
             np.ma.array([1],dtype='int64'),[1,2]]
        for value in bad:
            with self.subTest(value=value):
                header,body=self.call(value)
                self.assertIn('error',header);self.assertEqual(b'',body)
                self.assertNotIn('error',self.call(np.array([7],dtype='int64'))[0])
        for value in (np.array([np.nan]),np.array([np.inf]),np.array([1],dtype='float32')):
            self.assertIn('error',self.call(value,'float64_array')[0])
        self.assertIn('error',self.call(lambda x:x,'float64_array',arguments=[{'array':dict(dtype='float64',length=1,offset=0)}],payload=struct.pack('<d',float('inf')))[0])

    def test_finite_validation_checks_the_transmitted_copy(self):
        source=np.array([1.0],dtype='float64')
        copy_array=np.array
        def changed_during_copy(*args,**kwargs):
            result=copy_array(*args,**kwargs)
            result[0]=np.nan
            return result
        with patch.object(np,'array',side_effect=changed_during_copy):
            header,body=self.call(source,'float64_array')
        self.assertEqual('ValueError',header['error'])
        self.assertEqual(b'',body)
        self.assertEqual(1.0,source[0])

    def test_binary_cap_and_malformed_metadata(self):
        maximum=self.scope['MAX_BINARY']
        header,body=self.call(np.zeros(maximum//8,dtype='int64'))
        self.assertEqual(maximum,len(body));self.assertEqual(maximum,header['binary'])
        self.assertIn('error',self.call(np.zeros(maximum//8+1,dtype='int64'))[0])
        valid=dict(dtype='int64',length=1,offset=0)
        for changes in ({'length':True},{'length':-1},{'length':maximum//8+1},{'offset':1},
                        {'offset':-8},{'dtype':'float32'},{'unknown':0}):
            header,body=self.call(lambda x:x,arguments=[{'array':{**valid,**changes}}],payload=b'\0'*8)
            self.assertIn('error',header);self.assertEqual(b'',body)
        for ranges in ([valid,valid],[{**valid,'offset':8}]):
            self.assertIn('error',self.call(lambda *x:x,arguments=[{'array':r} for r in ranges],payload=b'\0'*16)[0])
        for count in (True,-1,maximum+1,1.5):
            self.assertIn('error',self.call(np.array([],dtype='int64'),binary=count)[0])

    def test_truncated_or_oversized_binary_frames_end_the_transport(self):
        for count,data in ((8,b'\0'*4),(self.scope['MAX_BINARY']+1,b'')):
            request=dict(version=1,op='call',module='numpy',function='copy',args=[],result='int64_array',binary=count)
            child=subprocess.Popen([sys.executable,'-I','-X','utf8','-c',SOURCES],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.PIPE)
            try:
                output,_=child.communicate(json.dumps(request).encode()+b'\n'+data,timeout=10)
                self.assertEqual(b'',output)
                self.assertEqual(0,child.returncode)
            finally:
                if child.poll() is None:child.kill();child.wait()

    def test_matrix_shape_layout_and_exact_values(self):
        for kind,value in [('int64_matrix',np.array([[2**63-1,-2**63]],dtype='int64')),
                           ('float64_matrix',np.array([[-0.0,2.5]],dtype='float64')),
                           ('int64_matrix',np.arange(12,dtype='>i8').reshape(3,4).T[::-1]),
                           ('int64_matrix',np.asfortranarray(np.arange(12,dtype='int64').reshape(3,4))),
                           ('float64_matrix',np.arange(12,dtype='>f8').reshape(3,4)[:,::-2]),
                           ('int64_matrix',np.empty((0,0),dtype='int64')),
                           ('float64_matrix',np.empty((3,0),dtype='float64'))]:
            with self.subTest(kind=kind,shape=value.shape):
                header,body=self.call(value,kind)
                self.assertNotIn('error',header)
                self.assertEqual(list(value.shape),header['value']['shape'])
                self.assertEqual(value.astype('<i8' if kind=='int64_matrix' else '<f8').tobytes(),body)
                argument={'array':dict(dtype=header['value']['dtype'],shape=list(value.shape),offset=0)}
                def owned_copy(value):
                    self.assertTrue(value.flags.owndata and value.flags.writeable)
                    return value
                copied,raw=self.call(owned_copy,kind,arguments=[argument],payload=body)
                self.assertEqual(header,copied);self.assertEqual(body,raw)

    def test_matrix_bounds_rank_and_descriptor_validation_recover(self):
        maximum=self.scope['MAX_BINARY']
        header,body=self.call(np.zeros((1024,1024),dtype='int64'),'int64_matrix')
        self.assertEqual(maximum,len(body));self.assertEqual([1024,1024],header['value']['shape'])
        for shape in ([True,1],[-1,1],[1.0,1],[1],[1,1,1],[0,1],[2**63,0],[1024,1025]):
            self.assertIn('error',self.call(lambda x:x,'int64_matrix',arguments=[{'array':dict(dtype='int64',shape=shape,offset=0)}])[0])
        for value in (np.zeros((1024,1025),dtype='int64'),np.empty((0,2),dtype='int64'),
                      np.empty((maximum//8+1,0),dtype='int64'),np.zeros((1,),dtype='int64'),
                      np.zeros((1,1,1),dtype='int64'),np.zeros((1,1),dtype='int32')):
            self.assertIn('error',self.call(value,'int64_matrix')[0])
        self.assertIn('error',self.call(np.array([[float('inf')]]),'float64_matrix')[0])
        self.assertNotIn('error',self.call(np.array([[7]],dtype='int64'),'int64_matrix')[0])


if __name__=='__main__':unittest.main()
