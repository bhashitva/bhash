#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Package editors around an existing, verified compiler release."""
import argparse
import json
from pathlib import Path
import subprocess

from publish_python_release import publish_groups, verify
from publish_vscode_marketplace import verified_compiler, verify_vsix
from publish_jupyter_pypi import verify_wheel
from stage_platform_release import COMPILER, KERNEL, ROOT, editor_files, write_payload

PACKAGE = ROOT / "target/editor-release"
JAR = ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar"
VSIX = f"bhash-vscode-{COMPILER}.vsix"
WHEEL = f"bhash_jupyter-{KERNEL}-py3-none-any.whl"


def provenance(compiler):
    if compiler.get("compiler_only") is not True:
        raise ValueError("Expected a published standalone compiler")
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    return dict(compiler_version=COMPILER, kernel_version=KERNEL,
                compiler_sha256=compiler["compiler_sha256"], source_revision=compiler["source_revision"],
                package_revision=revision)


def publish(directory, compiler, upload):
    covered = verify(directory)
    info = json.loads((directory / "release-info.json").read_text(encoding="utf-8"))
    if info != provenance(compiler):
        raise ValueError("Editor package provenance does not match the compiler or checkout")
    digest = info["compiler_sha256"]
    verify_vsix((directory / VSIX).read_bytes(), COMPILER, digest)
    verify_wheel((directory / WHEEL).read_bytes(), KERNEL, digest)
    groups = [
        (f"vscode-{COMPILER}", f"Bhash VS Code extension {COMPILER}", directory, [VSIX, VSIX + ".sha256"]),
        (f"jupyter-{KERNEL}", f"Bhash Jupyter kernel {KERNEL}", directory,
         [WHEEL, "hindi-starter.ipynb", "compression.ipynb", "python.ipynb", "release-info.json"]),
    ]
    notes = f"""Bundles the exact [Bhash {COMPILER} compiler](https://github.com/bhashitva/bhash/releases/tag/bhash-{COMPILER}).

The compiler supports Devanagari labels, directives and comments in native x86-64 `--emit-hasm` listings.
See the [VS Code guide](https://github.com/bhashitva/bhash/blob/vscode-{COMPILER}/editors/vscode/README.md)
and [Jupyter guide](https://github.com/bhashitva/bhash/blob/jupyter-{KERNEL}/editors/jupyter/RELEASE.md).

Compiler revision `{info["source_revision"]}` and package revision `{info["package_revision"]}`.
Verify the downloads against SHA256SUMS.
"""
    publish_groups(groups, {directory: covered}, notes, info["package_revision"], upload)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["download", "stage", "check", "publish"])
    args = parser.parse_args()
    if args.action == "download":
        compiler = verified_compiler(COMPILER, JAR)
        print(f"Verified Bhash {COMPILER} / {compiler['compiler_sha256']}")
    elif args.action == "stage":
        compiler = verified_compiler(COMPILER)
        write_payload(PACKAGE, editor_files(compiler["compiler_sha256"]), provenance(compiler))
    else:
        publish(PACKAGE, verified_compiler(COMPILER), args.action == "publish")


if __name__ == "__main__":
    main()
