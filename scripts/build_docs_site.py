# SPDX-License-Identifier: Apache-2.0
"""Build the public documentation site from a tracked repository revision."""

import argparse
from html import escape, unescape
from pathlib import Path, PurePosixPath
import posixpath
import re
from urllib.parse import quote, unquote, urlsplit

from build_book import Book, HtmlLinks, ROOT, check_links, git, relative, snapshot
from check_doc_languages import GENERATED_CATALOGS, load_registry


ROOT_PAGES = {"README.md", "DOWNLOADS.md", "SUPPORT.md", "CONTRIBUTING.md", "LICENSING.md"}
BHASH_ICON = "editors/vscode/images/bhash-icon.png"
DOC_TREES = ("docs/", "book/", "tutorial/", "lessons/", "editors/jupyter/", "editors/vscode/")
NAVIGATION = (
    ("सीखें / Learn", (
        ("अपना पहला प्रोग्राम / Your first program", "book/01-start.md"),
        ("हिन्दी पुस्तक / Hindi book", "book/README.md"),
        ("अभ्यास / Tutorials", "tutorial/README.md"),
        ("कक्षा के पाठ / Classroom lessons", "lessons/README.md"),
    )),
    ("अपने कंप्यूटर पर / On your computer", (
        ("डाउनलोड / Downloads", "DOWNLOADS.md"),
        ("VS Code", "editors/vscode/README.md"),
        ("Jupyter", "editors/jupyter/README.md"),
    )),
    ("संदर्भ / Reference", (
        ("मानक संहिता / Library reference", "tutorial/standard-library/reference/README.md"),
        ("Language specification (English)", "docs/language-spec.md"),
        ("भाष भाषा विनिर्देश (हिन्दी)", "docs/language-spec-hi.md"),
        ("पाइथन / Python", "docs/python-interop.md"),
    )),
)
LANGUAGE_NAVIGATION = {
    "en": (
        ("Start", (("Documentation index", "docs/index.en.md"),
                   ("Programming book", "book/README.en.md"),
                   ("Classroom lessons", "lessons/README.en.md"),
                   ("Tutorials", "tutorial/README.en.md"),
                   ("VS Code", "editors/vscode/README.md"),
                   ("Jupyter", "editors/jupyter/README.md"),
                   ("Introduction", "README.md"), ("Downloads", "DOWNLOADS.md"),
                   ("Command-line compiler", "docs/cli.md"), ("Support", "SUPPORT.md"))),
        ("Reference", (("Language specification", "docs/language-spec.md"),
                       ("Standard-library API", "tutorial/standard-library/reference/README.en.md"),
                       ("Package distribution", "docs/package-distribution.en.md"),
                       ("Typed C bindings", "docs/typed-c-library-bindings.en.md"),
                       ("Python interoperability", "docs/python-interop.en.md"))),
    ),
    "hi": (
        ("आरंभ", (("दस्तावेज़ सूची", "docs/index.hi.md"),
                    ("प्रोग्रामिंग पुस्तक", "book/README.md"),
                    ("कक्षा के पाठ", "lessons/README.md"),
                    ("अभ्यास", "tutorial/README.md"),
                    ("VS Code", "editors/vscode/README-hi.md"),
                    ("Jupyter", "editors/jupyter/README-hi.md"),
                    ("परिचय", "README-hi.md"), ("डाउनलोड", "DOWNLOADS-hi.md"),
                    ("कमांड लाइन संकलक", "docs/cli-hi.md"), ("सहायता", "SUPPORT-hi.md"))),
        ("संदर्भ", (("भाषा विनिर्देश", "docs/language-spec-hi.md"),
                     ("मानक संहिता API", "tutorial/standard-library/reference/README.md"),
                     ("संकुल वितरण", "docs/package-distribution.md"),
                     ("प्रकारयुक्त C बंधन", "docs/typed-c-library-bindings.md"),
                     ("पाइथन अंतरसंचालन", "docs/python-interop.md"))),
    ),
}

CSS = """
:root{color-scheme:light dark;font-family:system-ui,"Noto Sans Devanagari","Nirmala UI",sans-serif}
body{margin:0;background:light-dark(#fdf8de,#0e103b);color:light-dark(#1c1942,#fdf8de);line-height:1.65}
a{color:light-dark(#15556d,#6beaf3);text-underline-offset:.2em}
header{border-bottom:2px solid #0df7fd;background:#090756;color:#fdf8de}
.header-inner{max-width:74rem;margin:auto;padding:.8rem 1.25rem;display:flex;align-items:center;justify-content:space-between;gap:.5rem 1.5rem;flex-wrap:wrap}
.brand{font-size:1.35rem;font-weight:750;text-decoration:none;color:inherit;display:inline-flex;align-items:center;gap:.6rem}
.brand img{width:2.15rem;height:2.15rem;border-radius:.35rem}
header nav{display:flex;gap:.5rem 1.3rem;flex-wrap:wrap}
header nav a{color:#0df7fd}
main,footer{margin:auto;max-width:74rem;padding:1.25rem}
.article-layout{display:grid;grid-template-columns:minmax(12rem,16rem) minmax(0,1fr);grid-template-areas:"topics article";gap:clamp(1.25rem,4vw,4rem)}
.side-navigation{grid-area:topics;border-inline-end:1px solid #77889950;padding-inline-end:1rem}
.side-navigation h2{font-size:1rem;margin:1.3rem 0 .35rem}.side-navigation ul{padding:0;margin:0;list-style:none}
.side-navigation li{margin:.4rem 0}.side-navigation a[aria-current=page]{font-weight:750}
article{grid-area:article;max-width:82ch;min-width:0;overflow-wrap:anywhere}
h1,h2,h3{line-height:1.25;text-wrap:balance}
h1{font-size:clamp(1.85rem,4vw,3.3rem);margin-top:.5em}
.welcome{background:light-dark(#e5f6fb,#171950);border-radius:1rem;padding:clamp(1.3rem,4vw,3.2rem);margin-bottom:2rem}
.welcome p{max-width:65ch}.welcome h1{margin:0}
.actions{display:flex;gap:.75rem;flex-wrap:wrap;margin-top:1.15rem;align-items:center}
.primary,.secondary{padding:.6rem 1rem;border-radius:.45rem;font-weight:700}
.primary{background:#090756;color:#fdf8de}.secondary{border:1px solid currentColor}
@media(prefers-color-scheme:dark){.primary{background:#0df7fd;color:#090756}}
.paths{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,17rem),1fr));gap:1rem;margin:1rem 0 2rem}
.paths section{border:1px solid #6b77a560;border-radius:.65rem;padding:1rem 1.2rem;background:light-dark(#fffdf1,#161846)}
.paths h3{margin-top:.2rem}.paths p{margin:.6rem 0}
pre,table{display:block;max-width:100%;box-sizing:border-box;overflow:auto;background:light-dark(#fffdf1,#161846);border:1px solid #77889955}
pre{padding:1rem;border-radius:.45rem}td,th{padding:.4rem .65rem;border-bottom:1px solid #77889955}
img{max-width:100%;height:auto}input{font:inherit;box-sizing:border-box;width:min(100%,38rem);padding:.5rem .7rem}
details{margin:1rem 0}summary{cursor:pointer;font-weight:700}
#catalog{padding-inline-start:1.4rem}#catalog li{margin:.2rem 0}
.skip{position:absolute;left:1rem;top:-4rem}.skip:focus{top:0;background:#fff;color:#111;padding:.5rem}
footer{border-top:1px solid #77889950}
@media(max-width:48rem){
  .article-layout{display:flex;flex-direction:column}
  .article-layout article{order:0}
  .side-navigation{order:1;border:0;border-top:1px solid #77889950;padding-top:.6rem}
}
"""
SEARCH = r"""
const input = document.querySelector('#search');
const catalog = document.querySelector('#document-list');
const rows = [...document.querySelectorAll('#catalog li')];
const normalize = value => value.normalize('NFC').toLocaleLowerCase();
input.addEventListener('input', () => {
  const terms = normalize(input.value).trim().split(/\s+/);
  if (input.value.trim()) catalog.open = true;
  let count = 0;
  for (const row of rows) {
    const text = normalize(row.textContent + ' ' + row.dataset.path);
    row.hidden = !terms.every(term => text.includes(term));
    if (!row.hidden) count++;
  }
  document.querySelector('#search-status').textContent = count + ' ' + input.dataset.countLabel;
});
"""


def page_path(source):
    return source[:-3] + ".html"


class Site(Book):
    def __init__(self, files, revision):
        super().__init__(files, revision, "")
        self.language_pairs, _ = load_registry(files)
        self.pages = {name for name in files if name.endswith(".md")
                      and (name in ROOT_PAGES or name in self.language_pairs or name.startswith(DOC_TREES))}
        self.media = {name for name in files if name.startswith(DOC_TREES)
                      and PurePosixPath(name).suffix.lower() in {".png", ".jpg", ".jpeg", ".webp", ".gif"}}
        self.anchors = {}
        self.stale_fragments = set()

    def link(self, source, output, url, pdf=False):
        parsed = urlsplit(url)
        if parsed.scheme or parsed.netloc:
            catalog = parsed.path.removeprefix('/bhash/')
            if parsed.netloc == 'bhashitva.github.io' and catalog in GENERATED_CATALOGS:
                return relative(output, catalog) + ('#' + quote(unquote(parsed.fragment)) if parsed.fragment else '')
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

    def sidebar(self, output, source=None):
        groups = []
        lang = self.language_pairs[source][0] if source in self.language_pairs else None
        navigation = LANGUAGE_NAVIGATION[lang] if lang else NAVIGATION
        for heading, links in navigation:
            items = []
            for label, path in links:
                url = relative(output, page_path(path))
                current = ' aria-current="page"' if output == page_path(path) else ""
                items.append(f'<li><a href="{url}"{current}>{escape(label)}</a></li>')
            groups.append(f"<h2>{escape(heading)}</h2><ul>{''.join(items)}</ul>")
        label = "दस्तावेज़" if lang == "hi" else "Documentation" if lang == "en" else "दस्तावेज़ / Documentation"
        summary = "विषय" if lang == "hi" else "Topics" if lang == "en" else "विषय / Topics"
        return (f'<nav class="side-navigation" aria-label="{label}">'
                f'<details open><summary>{summary}</summary>{"".join(groups)}</details></nav>')

    def document(self, body, output, title, source=None, language="hi", edition=None):
        paired = source in self.language_pairs or edition is not None
        home_page = ("docs/index.hi.html" if language == "hi" else "docs/index.en.html") if paired else "index.html"
        home = relative(output, home_page)
        catalog = relative(output, f"catalog.{language}.html") if paired else relative(output, "index.html")
        localized = {
            "hi": ("स्रोत", "सामग्री पर जाएँ", "मुख्य मार्ग", "ब्राउज़र में चलाएँ", "सभी दस्तावेज़", "दस्तावेज़", "प्रकाशन"),
            "en": ("Source", "Skip to content", "Main navigation", "Try online", "All documentation", "Documentation", "Releases"),
        }
        labels = localized[language] if paired else ("स्रोत / Source", "सामग्री पर जाएँ / Skip to content", "मुख्य मार्ग / Main navigation", "ब्राउज़र में चलाएँ / Try online", "खोजें / Search", "दस्तावेज़ / Documentation", "Releases")
        alternate = ""
        if paired:
            if edition is not None:
                other_lang, other_output = edition
            else:
                other = self.language_pairs[source][1]
                other_lang, other_output = self.language_pairs[other][0], page_path(other)
            alternate = f'<link rel="alternate" hreflang="{other_lang}" href="{relative(output, other_output)}">'
        css = relative(output, "assets/docs.css")
        icon = relative(output, "assets/bhash-icon.png")
        source_link = f' · <a href="{self.repository_url(source)}">{labels[0]}</a>' if source else ""
        layout = ' class="article-layout"' if source else ""
        sidebar = self.sidebar(output, source) if source else ""
        return (f'<!doctype html><html lang="{language}"><head><meta charset="utf-8">'
                '<meta name="viewport" content="width=device-width, initial-scale=1">'
                f'<title>{escape(title)} · Bhash</title><link rel="icon" href="{icon}">'
                f'<link rel="stylesheet" href="{css}">{alternate}</head><body>'
                f'<a class="skip" href="#content">{labels[1]}</a>'
                f'<header><div class="header-inner"><a class="brand" href="{home}">'
                f'<img src="{icon}" alt="" width="34" height="34">भाष · Bhash</a>'
                f'<nav aria-label="{labels[2]}">'
                f'<a href="https://play.bhashitva.org/">{labels[3]}</a>'
                f'<a href="{catalog}#search">{labels[4]}</a></nav></div></header>'
                f'<main id="content"{layout}>{body}{sidebar}</main><footer><a href="{home}">{labels[5]}</a>'
                f' · <a href="https://github.com/bhashitva/bhash/releases">{labels[6]}</a>{source_link}</footer></body></html>\n').encode()

    def catalog_body(self, titles, language):
        labels = {
            "en": ("All English documentation", "Search by title or path", "documents", "All documentation", "हिन्दी सूची"),
            "hi": ("सभी हिन्दी दस्तावेज़", "शीर्षक या पथ से खोजें", "दस्तावेज़", "सभी दस्तावेज़", "English catalog"),
        }[language]
        other = "hi" if language == "en" else "en"
        listings = "".join(f'<li data-path="{escape(source)}"><a href="{quote(page_path(source))}">'
                           f'{escape(title)}</a></li>' for source, title in sorted(titles.items(), key=lambda pair: pair[1].casefold())
                           if self.language_pairs.get(source, (None,))[0] == language)
        return (f'<article><h1>{labels[0]}</h1><p><a lang="{other}" hreflang="{other}" '
                f'href="catalog.{other}.html">{labels[4]}</a></p>'
                f'<label for="search">{labels[1]}</label><br><input id="search" type="search" data-count-label="{labels[2]}">'
                '<p id="search-status" role="status"></p>'
                f'<details id="document-list" open><summary>{labels[3]}</summary>'
                f'<ul id="catalog">{listings}</ul></details></article><script src="assets/search.js" defer></script>')

    def build(self):
        rendered = {source: self.render(source, page_path(source)) for source in sorted(self.pages)}
        self.anchors = {source: HtmlLinks(body.encode()).ids for source, body in rendered.items()}
        titles = {}
        result = {"assets/docs.css": CSS.encode(), "assets/search.js": SEARCH.encode(), ".nojekyll": b"",
                  "assets/bhash-icon.png": self.files[BHASH_ICON]}
        for source, first_render in rendered.items():
            heading = re.search(r"<h1[^>]*>(.*?)</h1>", first_render, re.S)
            title = unescape(re.sub(r"<[^>]+>", "", heading[1])) if heading else PurePosixPath(source).stem
            titles[source] = title
            output = page_path(source)
            body = f"<article>{self.render(source, output)}</article>"
            language = self.language_pairs[source][0] if source in self.language_pairs else ("hi" if re.search(r"[\u0900-\u097f]", title) and not source.endswith(".en.md") else "en")
            result[output] = self.document(body, output, title, source, language)
        for language, title in (("hi", "हिन्दी दस्तावेज़ सूची"), ("en", "English documentation catalog")):
            other = "en" if language == "hi" else "hi"
            output = f"catalog.{language}.html"
            result[output] = self.document(self.catalog_body(titles, language), output, title, language=language,
                                           edition=(other, f"catalog.{other}.html"))
        result["index.html"] = self.document(
            '<section class="welcome"><h1>भाष दस्तावेज़ / Bhash documentation</h1>'
            '<div class="actions"><a class="primary" lang="hi" href="docs/index.hi.html">हिन्दी दस्तावेज़</a>'
            '<a class="secondary" lang="en" href="docs/index.en.html">English documentation</a></div></section>'
            '<section id="search" class="paths">'
            '<section lang="hi"><h2>हिन्दी</h2><p><a href="catalog.hi.html">सभी हिन्दी दस्तावेज़ खोजें</a></p></section>'
            '<section lang="en"><h2>English</h2><p><a href="catalog.en.html">Search all English documentation</a></p></section>'
            '</section>', "index.html", "Documentation", language="mul")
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
