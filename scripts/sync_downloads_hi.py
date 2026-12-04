#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Keep the Hindi release catalog synchronized with the English release data."""
import argparse
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
CONFIG = "docs/i18n/downloads-hi.json"

def render(source, config, pairs=()):
    sections = config["sections"]
    labels = config["labels"]
    hindi_paths = {pair["en"]: pair["hi"] for pair in pairs}

    def localized_links(text):
        # Descriptions use repository-root-relative Markdown URLs. Resolve their
        # current edition at generation time as more pages gain Hindi editions.
        def replace(match):
            path, separator, fragment = match[1].partition("#")
            return "](" + hindi_paths.get(path, path) + separator + fragment + ")"
        return re.sub(r"\]\(([^)]+)\)", replace, text)
    parts = [
        "# भाष डाउनलोड", "", "[English](DOWNLOADS.md)", "",
        "हर अनुभाग में प्रकाशन समय (UTC) के अनुसार नवीनतम संस्करण पहले हैं।", "",
        "<!-- scripts/sync_downloads_hi.py द्वारा निर्मित; संस्करण पंक्तियाँ DOWNLOADS.md में बदलें। -->", "",
        *[f"- [{section['hi']}](#{section['anchor']})" for section in sections], "",
    ]
    chunks = re.split(r"^## ", source, flags=re.M)[1:]
    if len(chunks) != len(sections):
        raise ValueError("Download section inventory changed: update the Hindi localization")
    for section, chunk in zip(sections, chunks):
        if chunk.splitlines()[0] != section["en"]:
            raise ValueError("Download heading changed: update the Hindi localization")
        rows = [line for line in chunk.splitlines()
                if line.startswith("|") and "https://" in line]
        if not rows:
            raise ValueError(f"No release rows in {section['en']}")
        rows = [re.sub(r"\[([^\]]+)\]\(", lambda m: "[" + labels.get(m[1], m[1]) + "](", row)
                for row in rows]
        parts.extend([f'<a id="{section["anchor"]}"></a>', "", f'## {section["hi"]}', ""])
        if section["description"]:
            parts.extend([localized_links(section["description"]), ""])
        parts.extend(["| संस्करण | प्रकाशित (UTC) | डाउनलोड |", "| --- | --- | --- |", *rows, ""])
    return "\n".join(parts).rstrip() + "\n"

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    target = ROOT / "DOWNLOADS-hi.md"
    result = render((ROOT / "DOWNLOADS.md").read_text(encoding="utf-8"),
                    json.loads((ROOT / CONFIG).read_text(encoding="utf-8")),
                    json.loads((ROOT / "docs/i18n/pairs.json").read_text(encoding="utf-8"))["pairs"])
    if args.check:
        if not target.exists() or target.read_text(encoding="utf-8") != result:
            raise SystemExit("Hindi downloads are stale: run python scripts/sync_downloads_hi.py")
        print("Hindi download catalog is synchronized.")
    else:
        target.write_text(result, encoding="utf-8", newline="\n")

if __name__ == "__main__":
    main()
