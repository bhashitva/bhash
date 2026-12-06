#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Stage six verified release groups; publish without replacing tags or existing bytes."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

COMPILER="0.31.0"
KERNEL="0.1.19"
BOOK="1.4.0"

def run(*args,check=True):
    return subprocess.run(args,check=check,capture_output=True,text=True,encoding="utf-8")

def verify(directory):
    rows=(directory/"SHA256SUMS").read_text().splitlines()
    assert rows,"Empty checksums"
    names=set()
    for row in rows:
        digest,name=row.split()
        assert re.fullmatch(r"[a-f0-9]{64}",digest) and Path(name).name==name,name
        assert name not in names,name
        assert hashlib.sha256((directory/name).read_bytes()).hexdigest()==digest,name
        names.add(name)
    return names

def tag_sha(tag):
    result=run("git","ls-remote","--tags","origin",f"refs/tags/{tag}",f"refs/tags/{tag}^{{}}")
    rows=[line.split() for line in result.stdout.splitlines()]
    return next((sha for sha,ref in rows if ref.endswith("^{}")),rows[0][0] if rows else None)

def recoverable_starter(release, asset):
    if asset["state"] == "uploaded":
        return False
    assert release["draft"] and asset["state"] == "starter" and asset["size"] == 0 and type(asset["id"]) is int and asset["id"] > 0, f"Unsafe incomplete asset: {asset['name']}"
    return True

def release_metadata(tag):
    # The by-tag REST endpoint excludes drafts. gh resolves both draft and
    # published releases and supplies their stable numeric REST URL.
    view=json.loads(run("gh","release","view",tag,"--json","apiUrl").stdout)
    return json.loads(run("gh","api",view["apiUrl"]).stdout)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    parser.add_argument("--source-sha",required=True)
    parser.add_argument("--publish",action="store_true")
    args=parser.parse_args()
    assert re.fullmatch(r"[a-f0-9]{40}",args.source_sha)
    root=args.directory;packages=root/"python-release-packages"
    covered={root/name:verify(root/name) for name in ("python-release-packages","python-release-playground","python-release-book-hi","python-release-book-en")}
    info=json.loads((packages/"release-info.json").read_text())
    assert info["source_revision"]==args.source_sha
    assert info["compiler_version"]==COMPILER and info["kernel_version"]==KERNEL
    notes=f"Python interoperability release from `{args.source_sha}`. Generated typed wrappers support JVM, .NET and browser/Pyodide, including keywords, constructors, methods and attributes. NumPy/pandas, Excel and notebook charts are documented. Desktop CPython and packages remain external dependencies; browser Python downloads pinned Pyodide/NumPy. Native and Android Python interoperability are unsupported. See the [Python guide](https://github.com/bhashitva/bhash/blob/{args.source_sha}/docs/python-interop.en.md)."
    groups=[
        (f"bhash-{COMPILER}",f"Bhash compiler {COMPILER}",packages,[f"bhash-compiler-{COMPILER}.jar",f"bhash-compiler-{COMPILER}.jar.sha256",f"bhash-python-examples-{COMPILER}.zip","release-info.json"]),
        (f"vscode-{COMPILER}",f"Bhash VS Code extension {COMPILER}",packages,[f"bhash-vscode-{COMPILER}.vsix",f"bhash-vscode-{COMPILER}.vsix.sha256"]),
        (f"jupyter-{KERNEL}",f"Bhash Jupyter kernel {KERNEL}",packages,[f"bhash_jupyter-{KERNEL}-py3-none-any.whl","hindi-starter.ipynb","compression.ipynb","python.ipynb","release-info.json"]),
        (f"playground-{COMPILER}",f"Bhash Playground {COMPILER}",root/"python-release-playground",[f"bhash-playground-{COMPILER}-linux-amd64.tar.gz"]),
        *[(f"book-{lang}-{BOOK}",f"Programming with Bhash {BOOK} ({lang})",root/f"python-release-book-{lang}",[f"bhash-book-{BOOK}-{lang}.pdf",f"bhash-book-{BOOK}-{lang}-offline.zip"]) for lang in ("hi","en")]
    ]
    with tempfile.TemporaryDirectory(prefix="bhash-release-publication-") as temporary:
        work=Path(temporary);staged=[]
        for tag,title,source,names in groups:
            assert set(names)<=covered[source],f"Unverified files in {tag}"
            directory=work/tag;directory.mkdir()
            for name in names:shutil.copyfile(source/name,directory/name)
            (directory/"SHA256SUMS").write_text("".join(hashlib.sha256((directory/name).read_bytes()).hexdigest()+"  "+name+"\n" for name in names),encoding="ascii")
            verify(directory);staged.append((tag,title,directory))
        if not args.publish:
            print("Verified release plan:",", ".join(tag for tag,_,_ in staged));return
        # Check every existing tag before creating anything. Never force a tag.
        for tag,_,_ in staged:assert tag_sha(tag) in (None,args.source_sha),f"Conflicting tag: {tag}"
        for tag,_,_ in staged:
            if tag_sha(tag) is None:
                pushed=run("git","push","origin",f"{args.source_sha}:refs/tags/{tag}",check=False)
                assert pushed.returncode==0 or tag_sha(tag)==args.source_sha,pushed.stderr
            assert tag_sha(tag)==args.source_sha
        # Prepare all drafts and compare existing remote bytes before uploading.
        starters=[]
        for tag,title,directory in staged:
            existing=run("gh","release","view",tag,"--json","assets,isDraft",check=False)
            if existing.returncode:
                assert "release not found" in existing.stderr.lower(),existing.stderr
                note=work/(tag+".md");note.write_text(notes,encoding="utf-8")
                run("gh","release","create",tag,"--verify-tag","--draft","--title",title,"--notes-file",str(note))
            # REST exposes upload state, which gh release view omits.
            release=release_metadata(tag)
            assets=release["assets"]
            expected={p.name for p in directory.iterdir()}
            saved=work/(tag+"-remote");saved.mkdir()
            for asset in assets:
                name=asset["name"];assert name in expected,f"Unexpected asset {tag}/{name}"
                if recoverable_starter(release,asset):
                    starters.append((tag,asset["id"],name,directory,saved));continue
                run("gh","release","download",tag,"--pattern",name,"--dir",str(saved))
                assert (saved/name).read_bytes()==(directory/name).read_bytes(),f"Conflicting asset {tag}/{name}"
        # A 502 can leave an empty starter. Recheck before deleting only that
        # unfinished draft upload; completed assets always require equal bytes.
        for tag,asset_id,name,directory,saved in starters:
            release=release_metadata(tag)
            asset=next((a for a in release["assets"] if a["id"]==asset_id),None)
            if asset is None:continue
            assert asset["name"]==name
            if recoverable_starter(release,asset):
                run("gh","api",f"repos/{{owner}}/{{repo}}/releases/assets/{asset_id}","--method","DELETE")
            else:
                run("gh","release","download",tag,"--pattern",name,"--dir",str(saved))
                assert (saved/name).read_bytes()==(directory/name).read_bytes(),f"Conflicting asset {tag}/{name}"
        for tag,_,directory in staged:
            saved=work/(tag+"-remote")
            for path in directory.iterdir():
                if not (saved/path.name).exists():run("gh","release","upload",tag,str(path))
        # Publish only after every group is complete. Mark the compiler latest last.
        for tag,_,_ in staged[1:]+staged[:1]:
            assert tag_sha(tag)==args.source_sha
            run("gh","release","edit",tag,"--draft=false","--latest" if tag==f"bhash-{COMPILER}" else "--latest=false")
            print("Published",tag)

if __name__=="__main__":main()
