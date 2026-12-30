#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Stage four verified release groups; publish without replacing tags or existing bytes."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile

COMPILER="0.36.0"
KERNEL="0.1.23"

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


def compiler_payload_asset(tag, name, expected):
    """Leave independently verified documentation assets to their own workflow."""
    if name in expected:
        return True
    documentation = {f"bhash-book-{COMPILER}-{language}{ending}"
                     for language in ("hi", "en") for ending in (".pdf", "-offline.zip")}
    documentation |= {f"bhash-api-reference-{COMPILER}.zip",
                      f"bhash-documentation-{COMPILER}.json",
                      f"bhash-documentation-{COMPILER}-SHA256SUMS"}
    if tag == f"bhash-{COMPILER}" and name in documentation:
        return False
    raise AssertionError(f"Unexpected asset {tag}/{name}")

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    parser.add_argument("--source-sha",required=True)
    parser.add_argument("--publish",action="store_true")
    parser.add_argument("--compiler-only", action="store_true", help="Publish only the standalone compiler release")
    parser.add_argument("--source-run",type=int,help="successful release build with all required gates")
    args=parser.parse_args()
    if args.publish:
        if not args.source_run:
            parser.error("--publish requires --source-run with parity and documentation gates")
        # Keep the protection in the tool as well as the workflow: direct CLI
        # publication must not bypass the release gate provenance check.
        run(sys.executable,str(Path(__file__).with_name('verify_release_gates.py')),
            '--repository',os.environ.get('GH_REPO','bhashitva/bhash'),
            '--run',str(args.source_run),'--source-sha',args.source_sha)
    assert re.fullmatch(r"[a-f0-9]{40}",args.source_sha)
    root=args.directory;packages=root/"python-release-packages"
    covered={packages:verify(packages)}
    if not args.compiler_only:
        covered[root/"python-release-playground"]=verify(root/"python-release-playground")
    info=json.loads((packages/"release-info.json").read_text())
    assert info["source_revision"]==args.source_sha
    assert info["compiler_version"]==COMPILER and info["kernel_version"]==KERNEL
    assert info.get("compiler_only",False)==args.compiler_only
    assert hashlib.sha256((packages/f"bhash-compiler-{COMPILER}.jar").read_bytes()).hexdigest()==info["compiler_sha256"]
    notes=f"""Built from `{args.source_sha}`.

Bhash 0.36.0 writes labels, directives and comments in Devanagari with `--emit-hasm` on Windows and Linux x86-64. The compiler writes the UTF-8 listing before assembly and linking. Use `--debug` to see the factorial loop under `.खंड२_१:` in `फलन०:`. The [factorial showcase](https://github.com/bhashitva/Hi-Assembly-x86-64/blob/main/docs/PROGRAMS.md#run-the-bhash-showcase) reads the compiler output directly.

```sh
java -jar bhash-compiler-{COMPILER}.jar compile examples/factorial.bhash --target native --debug --emit-hasm -o build/factorial
```

On Windows use `-o build/factorial.exe`. Both commands write `build/factorial.hasm`. See the [command-line guide](https://github.com/bhashitva/bhash/blob/{args.source_sha}/docs/cli.md) and [Hindi guide](https://github.com/bhashitva/bhash/blob/{args.source_sha}/docs/cli-hi.md). Verify the downloads against SHA256SUMS.
"""
    groups=[
        (f"bhash-{COMPILER}",f"Bhash compiler {COMPILER}",packages,[f"bhash-compiler-{COMPILER}.jar",f"bhash-compiler-{COMPILER}.jar.sha256",f"bhash-python-examples-{COMPILER}.zip","release-info.json"]),
        (f"vscode-{COMPILER}",f"Bhash VS Code extension {COMPILER}",packages,[f"bhash-vscode-{COMPILER}.vsix",f"bhash-vscode-{COMPILER}.vsix.sha256"]),
        (f"jupyter-{KERNEL}",f"Bhash Jupyter kernel {KERNEL}",packages,[f"bhash_jupyter-{KERNEL}-py3-none-any.whl","hindi-starter.ipynb","compression.ipynb","python.ipynb","release-info.json"]),
        (f"playground-{COMPILER}",f"Bhash Playground {COMPILER}",root/"python-release-playground",[f"bhash-playground-{COMPILER}-linux-amd64.tar.gz"]),
    ]
    if args.compiler_only:
        groups = groups[:1]
    publish_groups(groups, covered, notes, args.source_sha, args.publish)


def publish_groups(groups, covered, notes, source_sha, publish):
    with tempfile.TemporaryDirectory(prefix="bhash-release-publication-") as temporary:
        work=Path(temporary);staged=[]
        for tag,title,source,names in groups:
            assert set(names)<=covered[source],f"Unverified files in {tag}"
            directory=work/tag;directory.mkdir()
            for name in names:shutil.copyfile(source/name,directory/name)
            (directory/"SHA256SUMS").write_text("".join(hashlib.sha256((directory/name).read_bytes()).hexdigest()+"  "+name+"\n" for name in names),encoding="ascii")
            verify(directory);staged.append((tag,title,directory))
        if not publish:
            print("Verified release plan:",", ".join(tag for tag,_,_ in staged));return
        # Check every existing tag before creating anything. Never force a tag.
        for tag,_,_ in staged:assert tag_sha(tag) in (None,source_sha),f"Conflicting tag: {tag}"
        for tag,_,_ in staged:
            if tag_sha(tag) is None:
                pushed=run("git","push","origin",f"{source_sha}:refs/tags/{tag}",check=False)
                assert pushed.returncode==0 or tag_sha(tag)==source_sha,pushed.stderr
            assert tag_sha(tag)==source_sha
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
                name=asset["name"]
                if not compiler_payload_asset(tag,name,expected):
                    continue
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
        for tag,_,_ in sorted(staged, key=lambda item: item[0] == f"bhash-{COMPILER}"):
            assert tag_sha(tag)==source_sha
            run("gh","release","edit",tag,"--draft=false","--latest" if tag==f"bhash-{COMPILER}" else "--latest=false")
            print("Published",tag)

if __name__=="__main__":main()
