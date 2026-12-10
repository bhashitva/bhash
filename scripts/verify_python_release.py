#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Exercise generated wrappers from the public examples archive using the shipped JAR."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    args=parser.parse_args()
    version=json.loads((args.directory/"release-info.json").read_text())["compiler_version"]
    jar=(args.directory/f"bhash-compiler-{version}.jar").resolve()
    env={**os.environ,"BHASH_PYTHON":sys.executable}
    with tempfile.TemporaryDirectory(prefix="bhash-python-release-") as temporary:
        root=Path(temporary)
        with zipfile.ZipFile(args.directory/f"bhash-python-examples-{version}.zip") as archive:
            for name in archive.namelist():
                assert not Path(name).is_absolute() and ".." not in Path(name).parts
            archive.extractall(root)
        projects=sorted((root/"examples").glob("typed-wrappers*"))
        assert len(projects)>=7,"Missing typed Python feature examples"
        for project in projects:
            name=project.name
            subprocess.run([sys.executable,str(root/"scripts/generate_python_bindings.py"),str(project/"bindings.json"),
                "--output",str(project/"src/generated.bhash"),"--check"],check=True)
            expected=(project/"expected.txt").read_text(encoding="utf-8").replace("\r\n","\n")
            for target in ("jvm","clr","native"):
                suffix=".jar" if target=="jvm" else ".exe" if target=="native" and os.name=="nt" else ""
                output=root/(name+"-"+target+suffix)
                subprocess.run(["java","-jar",str(jar),"compile",str(project),"--target",target,"-o",str(output)],check=True,env=env,timeout=180)
                command=(["java","-jar",str(output)] if target=="jvm" else [str(output)] if target=="native"
                         else [os.environ.get("BHASH_DOTNET","dotnet"),str(output/"BhashProgram.dll")])
                result=subprocess.run(command,check=True,capture_output=True,env=env,timeout=90)
                assert result.stdout.decode("utf-8").replace("\r\n","\n")==expected,(name,target,result.stdout)
    print("PASS shipped Python examples: JVM/CLR/native, defaults, arrays, matrices, records, tuples/enums and pandas")

if __name__=="__main__":main()
