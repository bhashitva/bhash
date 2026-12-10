#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Synchronize current book/package instructions from the published download catalog."""
import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GITHUB = "https://github.com/bhashitva/bhash/releases"
BEGIN = "<!-- release-docs:start -->"
END = "<!-- release-docs:end -->"
SECTIONS = {"compiler": "Standalone compiler", "vscode": "VS Code extension",
            "jupyter": "Jupyter kernel", "playground": "Playground container",
            "providers": "C-library providers"}


def release_versions(source=None):
    source = source if source is not None else (ROOT / "DOWNLOADS.md").read_text(encoding="utf-8")
    source = source.replace("\r\n", "\n")
    result = {}
    for key, title in SECTIONS.items():
        section = re.search(r"^## " + re.escape(title) + r"\n(.*?)(?=^## |\Z)", source, re.M | re.S)
        match = re.search(r"^\| \[(\d+\.\d+\.\d+)\]\((https://[^)]+)\)", section[1], re.M) if section else None
        if not match:
            raise ValueError(f"Missing current release in {title}")
        row = section[1][match.start():].split("\n", 1)[0]
        result[key] = {"version": match[1], "url": match[2], "pending": "Pending publication" in row}
    return result


def compiler_version():
    return release_versions()["compiler"]["version"]


def block(language, versions):
    version = versions["compiler"]["version"]
    base = f"{GITHUB}/download/bhash-{version}"
    if language == "en":
        lines = [f"This edition targets **Bhash compiler {version}**. Book exports use the compiler version; older independently numbered editions remain in the [download archive](../DOWNLOADS.md).",
                 "", "| Package | Published version |", "| --- | --- |"]
        labels = ("Compiler JAR", "VS Code VSIX", "Jupyter wheel", "Playground container", "C-library providers")
    else:
        lines = [f"यह संस्करण **भाष संकलक {version}** के लिए है। पुस्तक निर्यात संकलक का संस्करण अपनाते हैं; पुराने स्वतंत्र क्रमांक वाले संस्करण [डाउनलोड संग्रह](../DOWNLOADS-hi.md) में हैं।",
                 "", "| पैकेज | प्रकाशित संस्करण |", "| --- | --- |"]
        labels = ("संकलक JAR", "VS Code VSIX", "Jupyter wheel", "Playground कंटेनर", "C-संहिता प्रदाता")
    for label, key in zip(labels, SECTIONS):
        release = versions[key]
        lines.append(f"| {label} | [{release['version']}]({release['url']}) |")
    lines.append("")
    for lang, label in (("hi", "हिन्दी"), ("en", "English")):
        stem = f"bhash-book-{version}-{lang}"
        lines.append(f"- {label}: [PDF]({base}/{stem}.pdf) · [ZIP]({base}/{stem}-offline.zip)")
    lines.append(f"- API: [ZIP]({base}/bhash-api-reference-{version}.zip) · [SHA-256]({base}/bhash-documentation-{version}-SHA256SUMS)")
    if versions["compiler"].get("pending"):
        notice = ("Release preparation: the new packages are pending publication; use a source build until they are available."
                  if language == "en" else "प्रकाशन की तैयारी: नए पैकेज अभी प्रकाशित नहीं हुए हैं; उपलब्ध होने तक स्रोत से निर्माण करें।")
        lines.insert(0, notice)
        lines.insert(1, "")
        lines = [line.replace("Published version", "Package version").replace("प्रकाशित संस्करण", "पैकेज संस्करण") for line in lines]
    return BEGIN + "\n" + "\n".join(lines) + "\n" + END


def synchronize(write=False):
    versions = release_versions()
    version = versions["compiler"]["version"]
    stage = (ROOT / "scripts/stage_platform_release.py").read_text(encoding="utf-8")
    declared = re.search(r'COMPILER, KERNEL = "([^"]+)", "([^"]+)"', stage)
    if not declared or declared.groups() != (version, versions["jupyter"]["version"]):
        raise ValueError("Release packaging and DOWNLOADS.md disagree; update the release catalog before building documentation")
    review = json.loads((ROOT / "docs/release-review.json").read_text(encoding="utf-8"))
    if review["compiler_version"] != version:
        raise ValueError("Review the book and API for the new compiler and update docs/release-review.json")
    pairs = json.loads((ROOT / "docs/i18n/pairs.json").read_text(encoding="utf-8"))["pairs"]
    paired = {pair[key] for pair in pairs for key in ("hi", "en")}
    for feature in review["features"]:
        for path in feature["reading"]:
            if path not in paired or not (ROOT / path).is_file():
                raise ValueError(f"Missing reviewed documentation edition: {path}")
        for path in feature["evidence"]:
            if not (ROOT / path).is_file():
                raise ValueError(f"Missing review evidence: {path}")
    changed = []
    catalog = (ROOT / "DOWNLOADS.md").read_text(encoding="utf-8")
    compiler_row = re.search(r"^\| \[" + re.escape(version) + r"\]\([^\n]+?\) \| ([^|]+) \|", catalog, re.M)
    if not compiler_row:
        raise ValueError("Missing compiler publication time in DOWNLOADS.md")
    published = compiler_row[1].strip()
    for language, title in (("en", "English programming book"), ("hi", "Hindi programming book")):
        heading = "## " + title + "\n"
        if heading not in catalog:
            raise ValueError(f"Missing {title} download section")
        before, section = catalog.split(heading, 1)
        first_row = re.search(r"^\| \[([^]]+)\]", section, re.M)
        if not first_row:
            raise ValueError(f"Missing {title} download rows")
        if first_row[1] != version:
            base = f"{GITHUB}/download/bhash-{version}"
            stem = f"bhash-book-{version}-{language}"
            row = (f"| [{version}]({GITHUB}/tag/bhash-{version}) | {published} | "
                   f"[PDF]({base}/{stem}.pdf) · [Offline ZIP]({base}/{stem}-offline.zip) · "
                   f"[SHA-256]({base}/bhash-documentation-{version}-SHA256SUMS) |\n")
            section = section[:first_row.start()] + row + section[first_row.start():]
            catalog = before + heading + section
    if catalog != (ROOT / "DOWNLOADS.md").read_text(encoding="utf-8"):
        changed.append("DOWNLOADS.md")
        if write:
            (ROOT / "DOWNLOADS.md").write_text(catalog, encoding="utf-8", newline="\n")
    for page in sorted((ROOT / "book").glob("*.md")):
        original = page.read_text(encoding="utf-8")
        text = original
        # Examples use the released JAR. The source-build alternative is prose.
        if page.name != "MAINTAINING.md" and page.name != "MAINTAINING.en.md":
            text = text.replace("java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar", f"java -jar bhash-compiler-{version}.jar")
            text = re.sub(r"bhash-compiler-\d+\.\d+\.\d+\.jar", f"bhash-compiler-{version}.jar", text)
            text = re.sub(r"/releases/tag/bhash-\d+\.\d+\.\d+", f"/releases/tag/bhash-{version}", text)
        if page.name in ("README.md", "README.en.md"):
            language = "en" if ".en." in page.name else "hi"
            text, count = re.subn(re.escape(BEGIN) + r".*?" + re.escape(END),
                                  lambda _: block(language, versions), text, flags=re.S)
            if count != 1:
                raise ValueError(f"Expected one release-docs block in {page}")
        if text != original:
            changed.append(page.relative_to(ROOT).as_posix())
            if write:
                page.write_text(text, encoding="utf-8", newline="\n")
    if changed and not write:
        raise ValueError("Stale release instructions; run python scripts/sync_release_docs.py --write: " + ", ".join(changed))
    return changed


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true")
    parser.add_argument("--version", action="store_true", help="print only the current compiler version")
    args = parser.parse_args()
    if args.version:
        print(compiler_version())
    else:
        changed = synchronize(args.write)
        print(f"Release documentation synchronized ({compiler_version()}): {len(changed)} updated files")


if __name__ == "__main__":
    main()
