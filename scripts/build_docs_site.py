# SPDX-License-Identifier: Apache-2.0
"""Build the public documentation site from a tracked repository revision."""

import argparse
from html import escape, unescape
from pathlib import Path, PurePosixPath
import posixpath
import re
from urllib.parse import quote, unquote, urlsplit

from build_book import Book, HtmlLinks, ROOT, check_links, git, relative, snapshot


ROOT_PAGES = {"README.md", "DOWNLOADS.md", "SUPPORT.md", "CONTRIBUTING.md", "LICENSING.md"}
DOC_TREES = ("docs/", "book/", "tutorial/", "lessons/", "editors/jupyter/", "editors/vscode/")
NAVIGATION = (
    ("शुरू करें / Get started", "docs/cli.md"),
    ("डाउनलोड / Downloads", "DOWNLOADS.md"),
    ("हिन्दी पुस्तक / Hindi book", "book/README.md"),
    ("अभ्यास / Tutorials", "tutorial/README.md"),
    ("मानक संहिता / Library reference", "tutorial/standard-library/reference/README.md"),
    ("भाषा / Language reference", "docs/language-spec.md"),
    ("पाइथन / Python", "docs/python-interop.md"),
)
CSS = """
:root{color-scheme:light dark;font-family:system-ui,"Noto Sans Devanagari","Nirmala UI",sans-serif}
body{margin:0;background:light-dark(#f5f7fa,#101821);color:light-dark(#182536,#e5edf7);line-height:1.65}
a{color:light-dark(#14577a,#8dd6fb);text-underline-offset:.2em}
header{background:#172e44;color:#f4f8fc;padding:1rem max(1rem,calc((100% - 76rem)/2))}
header a{color:inherit}header strong{font-size:1.3rem}header nav{display:flex;gap:.4rem 1.15rem;flex-wrap:wrap}
main,footer{margin:auto;max-width:74rem;padding:1rem}article{max-width:82ch}
h1,h2,h3{line-height:1.25;text-wrap:balance}h1{font-size:clamp(1.85rem,4vw,3rem)}
pre,table{display:block;overflow:auto;background:light-dark(#fff,#182738);border:1px solid #77889955}
pre{padding:1rem;border-radius:.45rem}td,th{padding:.4rem .65rem;border-bottom:1px solid #77889955}
img{max-width:100%;height:auto}input{font:inherit;box-sizing:border-box;width:min(100%,38rem);padding:.5rem .7rem}
.cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(15rem,100%),1fr));gap:.7rem;padding:0;list-style:none}
.cards a{display:block;padding:.65rem 1rem;border:1px solid #77889966;border-radius:.45rem;background:light-dark(#fff,#182738)}
#catalog{padding-inline-start:1.4rem}#catalog li{margin:.2rem 0}
.skip{position:absolute;left:1rem;top:-4rem}.skip:focus{top:0;background:#fff;color:#111;padding:.5rem}
"""
SEARCH = """
const input = document.querySelector('#search');
const rows = [...document.querySelectorAll('#catalog li')];
const normalize = value => value.normalize('NFC').toLocaleLowerCase();
input.addEventListener('input', () => {
  const terms = normalize(input.value).trim().split(/\s+/);
  let count = 0;
  for (const row of rows) {
    const text = normalize(row.textContent + ' ' + row.dataset.path);
    row.hidden = !terms.every(term => text.includes(term));
    if (!row.hidden) count++;
  }
  document.querySelector('#search-status').textContent = count + ' दस्तावेज़ / documents';
});
"""


def page_path(source):
    return source[:-3] + ".html"


class Site(Book):
    def __init__(self, files, revision):
        super().__init__(files, revision, "")
        self.pages = {name for name in files if name.endswith(".md")
                      and (name in ROOT_PAGES or name.startswith(DOC_TREES))}
        self.media = {name for name in files if name.startswith(DOC_TREES)
                      and PurePosixPath(name).suffix.lower() in {".png", ".jpg", ".jpeg", ".webp", ".gif"}}
        self.anchors = {}
        self.stale_fragments = set()

    def link(self, source, output, url, pdf=False):
        parsed = urlsplit(url)
        if parsed.scheme or parsed.netloc:
            return url if parsed.scheme in {"https", "http", "mailto"} else ""
        target = posixpath.normpath(posixpath.join(posixpath.dirname(source), unquote(parsed.path))) if parsed.path else source
        if target == ".." or target.startswith(("../", "/")):
            return ""
        readme = posixpath.join("" if target == "." else target, "README.md")
        if target not in self.files and readme in self.pages:
            target = readme
        fragment = unquote(parsed.fragment)
        if target in self.pages:
            suffix = "#" + quote(fragment) if fragment else ""
            if self.anchors and fragment and fragment not in self.anchors[target]:
                # Some historical guides link to heading spellings from older revisions.
                self.stale_fragments.add((target, fragment))
                suffix = ""
            return relative(output, page_path(target)) + suffix
        if target in self.media:
            return relative(output, target)
        return self.repository_url(target, "#" + quote(fragment) if fragment else "")

    def navigation(self, output, css_class=None):
        links = [f'<a href="{relative(output, page_path(path))}">{escape(label)}</a>'
                 for label, path in NAVIGATION]
        return (f'<ul class="{css_class}">' + "".join(f"<li>{link}</li>" for link in links) + "</ul>"
                if css_class else "".join(links))

    def document(self, body, output, title, source=None, language="hi"):
        home = relative(output, "index.html")
        css = relative(output, "assets/docs.css")
        source_link = f' · <a href="{self.repository_url(source)}">स्रोत / Source</a>' if source else ""
        return (f'<!doctype html><html lang="{language}"><head><meta charset="utf-8">'
                '<meta name="viewport" content="width=device-width, initial-scale=1">'
                f'<title>{escape(title)} · Bhash</title><link rel="stylesheet" href="{css}"></head><body>'
                '<a class="skip" href="#content">सामग्री पर जाएँ / Skip to content</a>'
                f'<header><strong><a href="{home}">भाष · Bhash</a></strong>'
                f'<nav aria-label="मुख्य मार्ग / Main navigation">{self.navigation(output)}</nav></header>'
                f'<main id="content">{body}</main><footer><a href="{home}">दस्तावेज़ / Documentation</a>'
                f' · <a href="https://github.com/bhashitva/bhash/releases">Releases</a>{source_link}</footer></body></html>\n').encode()

    def build(self):
        rendered = {source: self.render(source, page_path(source)) for source in sorted(self.pages)}
        self.anchors = {source: HtmlLinks(body.encode()).ids for source, body in rendered.items()}
        titles = {}
        result = {"assets/docs.css": CSS.encode(), "assets/search.js": SEARCH.encode(), ".nojekyll": b""}
        for source, first_render in rendered.items():
            heading = re.search(r"<h1[^>]*>(.*?)</h1>", first_render, re.S)
            title = unescape(re.sub(r"<[^>]+>", "", heading[1])) if heading else PurePosixPath(source).stem
            titles[source] = title
            output = page_path(source)
            body = f"<article>{self.render(source, output)}</article>"
            language = "hi" if re.search(r"[\u0900-\u097f]", title) and not source.endswith(".en.md") else "en"
            result[output] = self.document(body, output, title, source, language)
        listings = "".join(f'<li data-path="{escape(source)}"><a href="{quote(page_path(source))}">'
                           f'{escape(title)}</a></li>' for source, title in sorted(titles.items(), key=lambda pair: pair[1].casefold()))
        result["index.html"] = self.document(
            '<h1>भाष दस्तावेज़ / Bhash Documentation</h1>'
            '<p lang="hi">भाष प्रोग्रामिंग सीखें, उदाहरण चलाएँ और मानक संहिता खोजें।</p>'
            '<p lang="en">Learn Bhash, run examples, and browse the language and library references.</p>'
            + self.navigation("index.html", "cards")
            + '<h2>सभी दस्तावेज़ / All documentation</h2>'
            '<label for="search">शीर्षक खोजें / Search by title</label><br><input id="search" type="search">'
            '<p id="search-status" role="status"></p>'
            f'<ul id="catalog">{listings}</ul><script src="assets/search.js" defer></script>',
            "index.html", "Documentation")
        result.update({name: self.files[name] for name in sorted(self.media)})
        check_links(result, [name for name in result if name.endswith(".html")])
        return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--revision", default="HEAD")
    parser.add_argument("--output", type=Path, default=ROOT / "target" / "docs-site")
    args = parser.parse_args()
    revision = git("rev-parse", "--verify", args.revision + "^{commit}").decode().strip()
    site = Site(snapshot(revision), revision)
    files = site.build()
    for name, data in files.items():
        target = args.output / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    print(f"Built and checked {sum(name.endswith('.html') for name in files)} HTML pages in {args.output}")
    if site.stale_fragments:
        print(f"{len(site.stale_fragments)} outdated heading links open the destination page instead.")


if __name__ == "__main__":
    main()
