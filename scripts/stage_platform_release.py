#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Verify identical, complete provider payloads before staging public packages."""
import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]
COMPILER, KERNEL = "0.36.0", "0.1.23"


def stage_container_compiler(directory, destination):
    """Give Docker the exact verified compiler without a version-pinned COPY."""
    metadata=json.loads((directory/"release-info.json").read_text(encoding="utf-8"))
    version=metadata["compiler_version"]
    if not isinstance(version,str) or not re.fullmatch(r"\d+\.\d+\.\d+",version):
        raise ValueError("Invalid container compiler version")
    payload=(directory/f"bhash-compiler-{version}.jar").read_bytes()
    if hashlib.sha256(payload).hexdigest()!=metadata["compiler_sha256"]:
        raise ValueError("Container compiler does not match release provenance")
    destination.mkdir(parents=True,exist_ok=True)
    target=destination/"bhash-compiler.jar"
    target.write_bytes(payload)
    return target


def python_examples(out):
    examples = out / f"bhash-python-examples-{COMPILER}.zip"
    with zipfile.ZipFile(examples, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        readme = f"""Bhash {COMPILER} Python examples / पाइथन उदाहरण

Extract next to bhash-compiler-{COMPILER}.jar. Use a full JDK 17+.
Set BHASH_PYTHON to the absolute path of trusted CPython before running.
BHASH_PYTHON में भरोसेमंद CPython का पूरा पथ दें।

java -jar bhash-compiler-{COMPILER}.jar compile examples/typed-wrappers --target jvm -o wrappers.jar
java -jar wrappers.jar

For .NET 10, compile the same project with --target clr -o wrappers-clr,
then run: dotnet wrappers-clr/BhashProgram.dll

For native desktop executables, install the verified LLVM 18 SDK, compile with
--target native -o wrappers-native, then run wrappers-native (.exe on Windows).
Use the same trusted CPython environment as JVM/CLR. Native executables do not
require Java or .NET at run time. See docs/native-parity.en.md in the source tree.

Regeneration / फिर स्रोत बनाना:
python scripts/generate_python_bindings.py examples/typed-wrappers/bindings.json --output examples/typed-wrappers/src/generated.bhash

Verification only / केवल जाँच:
python scripts/generate_python_bindings.py examples/typed-wrappers/bindings.json --output examples/typed-wrappers/src/generated.bhash --check

The pandas project needs a separate environment:
python scripts/setup_python_interop.py target/python --excel
Set BHASH_PYTHON to the printed interpreter, then compile examples/typed-wrappers-pandas.
पांडा उदाहरण के लिए नया परिवेश बनाकर छपे व्याख्याकार का पथ BHASH_PYTHON में दें।
"""
        info=zipfile.ZipInfo("README.txt", (2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
        archive.writestr(info,readme.encode("utf-8"))
        paths = [ROOT / "scripts/generate_python_bindings.py", ROOT / "scripts/setup_python_interop.py",
                 ROOT / "docs/identifier-profile.json", ROOT / "src/main/antlr4/Bhash.g4",
                 *[ROOT/name for name in ("LICENSE","NOTICE","LICENSING.md","THIRD_PARTY_NOTICES.md")]]
        for project in sorted((ROOT / "src/test/resources/python").glob("typed-wrappers*")):
            paths.extend(p for p in project.rglob("*") if p.is_file())
        for path in sorted(paths):
            name = path.relative_to(ROOT).as_posix().replace("src/test/resources/python/", "examples/")
            info=zipfile.ZipInfo(name, (2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
            archive.writestr(info,path.read_bytes())
    return examples


def editor_files(digest):
    from publish_vscode_marketplace import verify_vsix
    from publish_jupyter_pypi import verify_wheel

    vsix = ROOT / f"target/bhash-vscode-{COMPILER}.vsix"
    wheel = ROOT / f"target/jupyter-dist/bhash_jupyter-{KERNEL}-py3-none-any.whl"
    verify_vsix(vsix.read_bytes(), COMPILER, digest)
    with zipfile.ZipFile(vsix) as package:
        overview = package.read("extension/readme.md").decode("utf-8")
        assert f"What's new in {COMPILER}" in overview and "package search" in overview
    verify_wheel(wheel.read_bytes(), KERNEL, digest)
    with zipfile.ZipFile(wheel) as package:
        assert package.read("bhash_jupyter/assets/compression.ipynb") == (ROOT / "editors/jupyter/compression.ipynb").read_bytes()
        assert package.read("bhash_jupyter/assets/python.ipynb") == (ROOT / "editors/jupyter/python.ipynb").read_bytes()
    return {vsix.name: vsix, wheel.name: wheel,
            "hindi-starter.ipynb": ROOT / "editors/jupyter/पहली-नोटबुक.ipynb",
            "python.ipynb": ROOT / "editors/jupyter/python.ipynb",
            "compression.ipynb": ROOT / "editors/jupyter/compression.ipynb"}


def write_payload(out, files, provenance):
    out.mkdir(parents=True, exist_ok=True)
    (out / "release-info.json").write_text(json.dumps(provenance, indent=2) + "\n", encoding="utf-8")
    files["release-info.json"] = out / "release-info.json"
    rows = []
    for name, source in files.items():
        if source.resolve() != (out / name).resolve():
            shutil.copyfile(source, out / name)
        row = hashlib.sha256((out / name).read_bytes()).hexdigest() + "  " + name + "\n"
        rows.append(row)
        if name.endswith((".jar", ".vsix")):
            (out / (name + ".sha256")).write_text(row, encoding="ascii")
    for name in (filename + ".sha256" for filename in files if filename.endswith((".jar", ".vsix"))):
        rows.append(hashlib.sha256((out/name).read_bytes()).hexdigest()+"  "+name+"\n")
    (out / "SHA256SUMS").write_text("".join(rows), encoding="ascii")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--providers", type=Path, required=True)
    parser.add_argument("--compiler-only", action="store_true", help="Stage the standalone compiler and Python examples")
    args = parser.parse_args()
    out = ROOT / "target/platform-release"
    out.mkdir(parents=True, exist_ok=True)
    jar = ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar"
    payload = jar.read_bytes()
    with zipfile.ZipFile(jar) as compiler, zipfile.ZipFile(args.providers) as providers:
        catalog = json.loads(compiler.read("dev/bhash/ffi/compression-artifacts.json"))
        assert catalog == json.loads(providers.read("compression-artifacts.json"))
        assert {(x["target"], x["kind"]) for x in catalog["artifacts"]} == {
            (host, kind) for host in ("linux-x64", "windows-x64", "macos-arm64")
            for kind in ("static", "shared")}
        for item in catalog["artifacts"]:
            path = "artifacts/" + item["path"]
            data = compiler.read("dev/bhash/ffi/" + path)
            assert data == providers.read(path) and hashlib.sha256(data).hexdigest() == item["sha256"]
            assert compiler.read("dev/bhash/ffi/artifacts/" + item["license"])
    examples = python_examples(out)
    files = {f"bhash-compiler-{COMPILER}.jar": jar, examples.name: examples}
    if not args.compiler_only:
        files.update(editor_files(hashlib.sha256(payload).hexdigest()))
    provenance = {"compiler_version": COMPILER, "kernel_version": KERNEL,
                  "compiler_only": args.compiler_only,
                  "source_revision": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip(),
                  "compiler_sha256": hashlib.sha256(payload).hexdigest()}
    write_payload(out, files, provenance)
    print("Verified compiler and six provider artifacts" + ("" if args.compiler_only else ", notices and notebooks"))


if __name__ == "__main__":
    main()
