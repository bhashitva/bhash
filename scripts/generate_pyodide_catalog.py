# SPDX-License-Identifier: Apache-2.0
"""Generate offline browser requirements metadata from the pinned upstream lockfile."""
import argparse
import json
from pathlib import Path
import re

VERSION='0.29.3'
SOURCE=f'https://cdn.jsdelivr.net/pyodide/v{VERSION}/full/pyodide-lock.json'
OUTPUT=Path(__file__).resolve().parents[1]/'src/main/resources/dev/bhash/python/pyodide-packages.json'

def catalog(lock):
    packages={}
    for load,value in sorted(lock['packages'].items()):
        if value.get('package_type')!='package' or value.get('install_dir')!='site' or not value.get('file_name','').endswith('.whl'):continue
        if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]*',load) or not re.fullmatch(r'[0-9a-f]{64}',value['sha256']):
            raise ValueError('Invalid Pyodide package identity or hash')
        name=re.sub(r'[-_.]+','-',load.lower())
        if name in packages:raise ValueError('Duplicate normalized Pyodide package: '+name)
        packages[name]=dict(version=value['version'],sha256=value['sha256'],load=load)
    return dict(pyodide=VERSION,source=SOURCE,python=lock['info']['python'],packages=packages)

def render(value):
    header={key:value[key] for key in ('pyodide','source','python')}
    start=json.dumps(header,indent=2)[:-2]+',\n  "packages": {\n'
    entries=[f'    {json.dumps(name)}: {json.dumps(item,separators=(",",":"))}' for name,item in sorted(value['packages'].items())]
    return start+',\n'.join(entries)+'\n  }\n}\n'

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('input',type=Path,help=f'upstream lockfile downloaded from {SOURCE}')
    parser.add_argument('--check',action='store_true')
    args=parser.parse_args()
    expected=render(catalog(json.loads(args.input.read_text(encoding='utf-8-sig'))))
    if args.check:
        if OUTPUT.read_text(encoding='utf-8')!=expected:parser.error('Pyodide catalog differs from the supplied lockfile')
    else:OUTPUT.write_text(expected,encoding='utf-8')

if __name__=='__main__':main()
