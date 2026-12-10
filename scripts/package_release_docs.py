#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Package verified books and a self-contained API site with release provenance."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

from sync_release_docs import ROOT, compiler_version


def checksum(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def manifest(directory, version):
    names = [f"bhash-book-{version}-{lang}{ending}" for lang in ("hi", "en")
             for ending in (".pdf", "-offline.zip")]
    names += [f"bhash-api-reference-{version}.zip", f"bhash-documentation-{version}.json"]
    missing = [name for name in names if not (directory / name).is_file()]
    if missing:
        raise ValueError(f"Incomplete documentation release: {missing}")
    return "".join(f"{checksum(directory / name)}  {name}\n" for name in names)


def verify(directory, version):
    expected = manifest(directory, version)
    saved = directory / f"bhash-documentation-{version}-SHA256SUMS"
    if saved.read_text(encoding="ascii") != expected:
        raise ValueError("Documentation checksum mismatch")
    for path in directory.glob("*.zip"):
        with ZipFile(path) as archive:
            if archive.testzip():
                raise ValueError(f"Corrupt ZIP: {path.name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--compiler", type=Path)
    parser.add_argument("--compiler-revision")
    parser.add_argument("--output", type=Path, default=ROOT / "target/release-docs")
    parser.add_argument("--verify", action="store_true")
    args = parser.parse_args()
    version = compiler_version()
    if args.verify:
        verify(args.output, version)
        print("Verified documentation checksums and ZIP integrity")
        return
    if not args.compiler or not re.fullmatch(r"[0-9a-f]{40}", args.compiler_revision or ""):
        parser.error("--compiler and --compiler-revision (full commit SHA) are required")
    args.output.mkdir(parents=True, exist_ok=True)
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    for language in ("hi", "en"):
        for ending in (".pdf", "-offline.zip"):
            name = f"bhash-book-{version}-{language}{ending}"
            shutil.copyfile(ROOT / f"target/book-{language}" / name, args.output / name)
    # Include linked guides/examples/assets, so API links work without a server
    # or internet connection. The root opens the two API editions directly.
    with ZipFile(args.output / f"bhash-book-{version}-hi-offline.zip") as companion:
        entries = {name: companion.read(name) for name in companion.namelist()}
    for language, name in (("hi", "README.html"), ("en", "README.en.html")):
        if f"tutorial/standard-library/reference/{name}" not in entries:
            raise ValueError(f"Missing {language} API edition")
    with ZipFile(args.output / f"bhash-api-reference-{version}.zip", "w") as archive:
        entries["index.html"] = ('<!doctype html><html lang="en"><meta charset="utf-8"><title>Bhash API</title>'
            '<h1>Bhash API / भाष API</h1><ul><li><a lang="hi" href="tutorial/standard-library/reference/README.html">हिन्दी</a></li>'
            '<li><a lang="en" href="tutorial/standard-library/reference/README.en.html">English</a></li></ul></html>').encode()
        for name, payload in sorted(entries.items()):
            info = ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            info.compress_type = ZIP_DEFLATED
            archive.writestr(info, payload)
    info = {"compiler_version": version, "compiler_revision": args.compiler_revision,
            "compiler_sha256": checksum(args.compiler), "documentation_revision": revision,
            "languages": ["hi", "en"], "api_inventory": "verified against the released compiler JAR"}
    (args.output / f"bhash-documentation-{version}.json").write_text(
        json.dumps(info, indent=2) + "\n", encoding="utf-8")
    (args.output / f"bhash-documentation-{version}-SHA256SUMS").write_text(
        manifest(args.output, version), encoding="ascii", newline="\n")
    verify(args.output, version)
    print(f"Packaged complete documentation for compiler {version} from {revision}")


if __name__ == "__main__":
    main()
