#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Validate explicit Hindi/English documentation pairs and report migration coverage."""
import argparse
import json
import hashlib
from pathlib import Path, PurePosixPath
import posixpath
import subprocess
import sys
from urllib.parse import unquote, urlsplit

import mistune
from build_book import Book, HtmlLinks
from doc_paths import markdown_path

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = "docs/i18n/pairs.json"
GENERATED_CATALOGS = {
    f"catalog.{language}.html": (language, {"search", "search-status", "catalog", "document-list"})
    for language in ("en", "hi")
}

def read_text(value):
    return value.decode("utf-8") if isinstance(value, bytes) else value

def load_registry(files):
    config = json.loads(read_text(files[REGISTRY]))
    if config.get("version") != 1:
        raise ValueError("Unsupported documentation language registry version")
    index = {}
    for pair in config["pairs"]:
        if set(pair) != {"en", "hi"} or pair["en"] == pair["hi"]:
            raise ValueError(f"Invalid translation pair: {pair}")
        for lang, other_lang in (("en", "hi"), ("hi", "en")):
            path = pair[lang]
            if (not isinstance(path, str) or not path.endswith(".md")
                    or path.startswith("/") or posixpath.normpath(path) != path
                    or path.startswith("../") or path not in files or path in index):
                raise ValueError(f"Missing, invalid or duplicate paired document: {path}")
            index[path] = (lang, pair[other_lang])
    shared = set(config.get("shared", []))
    if any(p not in files or p in index or not p.endswith(".md") for p in shared):
        raise ValueError("Invalid shared documentation registry entry")
    return index, shared

def resolve(source, url, files):
    parsed = urlsplit(url)
    path = unquote(parsed.path)
    if parsed.scheme or parsed.netloc:
        if parsed.scheme != "https":
            return None, ""
        if parsed.netloc == "github.com" and path.startswith("/bhashitva/bhash/blob/main/"):
            path = path[len("/bhashitva/bhash/blob/main/"):]
        elif parsed.netloc == "bhashitva.github.io" and path.startswith("/bhash/") and path.endswith(".html"):
            generated = path[len("/bhash/"):]
            if generated in GENERATED_CATALOGS:
                return generated, unquote(parsed.fragment)
            path = markdown_path(path[len("/bhash/"):])
        else:
            return None, ""
    else:
        if not path:
            return source, unquote(parsed.fragment)
        if path.startswith("/"):
            return None, ""
        path = posixpath.normpath(posixpath.join(posixpath.dirname(source), path))
    if path == ".." or path.startswith("../"):
        return None, ""
    if path not in files and posixpath.join(path, "README.md") in files:
        path = posixpath.join(path, "README.md")
    return path, unquote(parsed.fragment)

def links(nodes):
    for node in nodes:
        if node["type"] == "link":
            yield node["attrs"]["url"]
        yield from links(node.get("children", []))


class AnchorDocument(Book):
    """Use the publication renderer without requiring a book contents fixture."""
    def __init__(self, files):
        self.files = {p: read_text(value).encode("utf-8") for p, value in files.items()
                      if p.endswith(".md")}

    def link(self, source, output, url, pdf=False):
        return url


def destinations(nodes):
    for node in nodes:
        if node["type"] in {"link", "image"}:
            yield node["attrs"]["url"]
        yield from destinations(node.get("children", []))


def code_examples(nodes):
    for node in nodes:
        if node["type"] == "block_code":
            yield node.get("attrs", {}).get("info", ""), node["raw"]
        yield from code_examples(node.get("children", []))


def audit_links(files, markdown):
    """Report source defects instead of silently dropping stale fragments."""
    renderer = AnchorDocument(files)
    anchors = {}
    errors = []
    directories = {str(parent) for p in files for parent in PurePosixPath(p).parents}
    for source in sorted(p for p in files if p.endswith(".md")):
        for url in destinations(markdown(read_text(files[source]))):
            target, fragment = resolve(source, url, files)
            if target is None:
                continue
            if target in GENERATED_CATALOGS:
                if fragment and fragment not in GENERATED_CATALOGS[target][1]:
                    errors.append(f"{source}: missing anchor {url}")
                continue
            if target not in files:
                if target not in directories:
                    errors.append(f"{source}: missing target {url}")
                continue
            if fragment and target.endswith(".md"):
                if target not in anchors:
                    anchors[target] = HtmlLinks(renderer.render(target, "").encode("utf-8")).ids
                if fragment not in anchors[target]:
                    errors.append(f"{source}: missing anchor {url}")
    return sorted(set(errors))

def check(files):
    index, shared = load_registry(files)
    markdown = mistune.create_markdown(renderer="ast", plugins=["table", "strikethrough"])
    errors = []
    pending_edges = set()
    for source, (lang, counterpart) in sorted(index.items()):
        text = read_text(files[source])
        if not text.strip():
            errors.append(f"{source}: empty translation")
        has_switch = False
        for url in links(markdown(text)):
            target, fragment = resolve(source, url, files)
            if target is None or target == source:
                continue
            if target == counterpart and not fragment:
                has_switch = True
                continue
            if target in index and index[target][0] != lang:
                errors.append(f"{source}: wrong-language link {url}; use {index[target][1]}")
            elif target in GENERATED_CATALOGS and GENERATED_CATALOGS[target][0] != lang:
                errors.append(f"{source}: wrong-language catalog {url}; use catalog.{lang}.html")
            elif target.endswith(".md") and target in files and target not in index and target not in shared:
                pending_edges.add((source, target))
        if not has_switch:
            errors.append(f"{source}: missing reciprocal language switch to {counterpart}")
    unpaired = sorted(p for p in files if p.endswith(".md") and p not in index and p not in shared)
    link_errors = audit_links(files, markdown)
    code_errors = []
    for source, (lang, counterpart) in sorted(index.items()):
        if lang != "en":
            continue
        examples = lambda p: list(code_examples(markdown(read_text(files[p]).replace("\r\n", "\n"))))
        if examples(source) != examples(counterpart):
            code_errors.append(f"{source}: code examples differ from {counterpart}")
    inventory = []
    for path in sorted(p for p in files if p.endswith('.md')):
        # Canonical LF content keeps the inventory stable across Git's Windows checkouts.
        raw = read_text(files[path]).replace("\r\n", "\n").encode('utf-8')
        entry = {"path": path, "sha256": hashlib.sha256(raw).hexdigest(), "bytes": len(raw)}
        if path in index:
            entry.update(status="paired", language=index[path][0], counterpart=index[path][1])
        else:
            entry["status"] = "shared" if path in shared else "pending"
        inventory.append(entry)
    return {"markdown_documents": len(inventory), "inventory": inventory,
            "pairs": len(index) // 2, "paired_pages": len(index), "shared": sorted(shared),
            "unpaired": unpaired, "pending_edges": sorted(pending_edges), "errors": errors,
            "link_errors": link_errors, "code_errors": code_errors}

def main():
    # Windows redirected consoles may default to cp1252, which cannot report
    # Hindi filenames or fragments when a language/link validation fails.
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--require-complete", action="store_true",
                        help="Fail if any tracked Markdown file is not paired or explicitly shared")
    parser.add_argument("--report", type=Path,
                        help="Write a machine-readable full inventory, including pending links")
    args = parser.parse_args()
    paths = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT).decode("utf-8").split("\0")
    files = {path: ((ROOT / path).read_bytes() if path.endswith(".md") or path == REGISTRY else b"")
             for path in paths if path}
    report = check(files)
    print(f"{report['pairs']} registered translation pairs; {len(report['unpaired'])} unpaired Markdown documents")
    print(f"{len(report['pending_edges'])} links from registered documents to unpaired Markdown pages")
    print(f"{len(report['link_errors'])} source link/anchor defects; {len(report['code_errors'])} pairs with differing code examples")
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for error in report["errors"]:
        print(error)
    if args.require_complete:
        for path in report["unpaired"]:
            print(f"Unpaired: {path}")
        for error in report["link_errors"] + report["code_errors"]:
            print(error)
        if report["unpaired"] or report["link_errors"] or report["code_errors"]:
            raise SystemExit(1)
    if report["errors"]:
        raise SystemExit(1)

if __name__ == "__main__":
    main()
