#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Build or check independent Hindi and English references from one compiler API inventory."""

import argparse
from collections import defaultdict
from dataclasses import dataclass
from functools import lru_cache
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import textwrap
import unicodedata
from sync_release_docs import compiler_version

ROOT = Path(__file__).resolve().parents[1]
TUTORIAL = ROOT / "tutorial/standard-library"
DATA = TUTORIAL / "reference-data"
RUNTIME_EXAMPLES = DATA / "runtime-uses.md"
OUTPUT = TUTORIAL / "reference"
DEFAULT_JAR = ROOT / "target/bhash-compiler-0.1.0-SNAPSHOT.jar"
INTRO = "<!-- scripts/build_library_reference.py से बनाया गया। बदलाव reference-data में करें। -->\n\n"

# Source names are supplied by the compiler's catalog loader.
GROUPS = {
    "__bhash_standard_library__.bhash": ("मूल फलन और रनटाइम बंधन", "tutorial/standard-library/README.md"),
    "__bhash_foundations__.bhash": ("संग्रह और अनुप्रयोग का आधार", "tutorial/application-foundations/README.md"),
    "__bhash_networking__.bhash": ("HTTP क्लाइंट", "tutorial/networking/README.md"),
    "__bhash_sqlite__.bhash": ("SQLite", "tutorial/sqlite/README.md"),
    "__bhash_database__.bhash": ("साझा डेटाबेस प्रदाता", "tutorial/database-providers/README.md"),
    "__bhash_migrations__.bhash": ("डेटाबेस माइग्रेशन", "tutorial/database-providers/README.md"),
    "__bhash_web__.bhash": ("HTTP सर्वर और वेब अनुप्रयोग", "tutorial/web-applications/README.md"),
    "__bhash_auth__.bhash": ("प्रमाणीकरण और सत्र", "tutorial/authentication/README.md"),
    "__bhash_tasks__.bhash": ("असमकालिक कार्य और निरस्तीकरण", "tutorial/async/README.md"),
    "__bhash_async_database__.bhash": ("असमकालिक डेटाबेस", "tutorial/async-io/README.md"),
    "__bhash_async_web__.bhash": ("असमकालिक HTTP सर्वर और धाराएँ", "docs/async-http-server.md"),
    "__bhash_websocket__.bhash": ("WebSocket सर्वर और संदेश", "docs/websocket.md"),
    "__bhash_results__.bhash": ("विकल्पसमूह और प्रकारयुक्त परिणाम", "tutorial/tagged-unions/README.md"),
    "__bhash_compression_types__.bhash": ("संपीड़न के परिणाम और दोष", "tutorial/compression/README.md"),
    "__bhash_compression__.ffi": ("संपीड़न प्रदाता", "tutorial/compression/README.md"),
}
GUIDES = {
    "पाठस्वरूप": "tutorial/standard-library/08-formatting.md",
    "समुच्चय": "tutorial/standard-library/09-sets.md",
    "सांख्यिकी": "docs/python-interop.md",
    "पाइथन": "docs/python-interop.md",
    "पाइथनबंधन": "docs/python-bindings.md",
    "पाइथनवस्तु": "docs/python-bindings.md",
    "एक्सेल": "docs/python-excel.md",
    "चित्रण": "docs/python-plot.md",
    "कूटशब्द": "tutorial/authentication/README.md",
    "सुरक्षा": "tutorial/authentication/README.md",
}
KINDS = {"class": "वर्ग", "interface": "अनुबंध", "record": "अभिलेख", "union": "विकल्पसमूह"}
ENGLISH_GROUPS = (
    "Basic functions and runtime bindings", "Collections and application foundations", "HTTP client",
    "SQLite", "Shared database providers", "Database migrations", "HTTP server and web applications",
    "Authentication and sessions", "Asynchronous tasks and cancellation", "Asynchronous databases",
    "Asynchronous HTTP server and streams", "WebSocket server and messages", "Tagged unions and typed results",
    "Compression results and errors", "Compression provider",
)


def tx(language, hindi, english):
    return hindi if language == "hi" else english


def heading(level, hindi, english, language):
    if language == "hi" or hindi == english:
        return "#" * level + " " + hindi
    # Keep all public Hindi destinations usable in the companion edition too.
    anchor = "".join("-" if ch == " " else ch for ch in hindi.lower()
                     if ch in " -_" or unicodedata.category(ch)[0] in "LMN")
    return f'<a id="{anchor}"></a>\n\n' + "#" * level + " " + english


@lru_cache
def documentation_pairs():
    registry = json.loads((ROOT / "docs/i18n/pairs.json").read_text(encoding="utf-8"))
    return {pair[lang]: (lang, pair["hi" if lang == "en" else "en"])
            for pair in registry["pairs"] for lang in ("hi", "en")}


def localized_data(language):
    schemas = {"types": (3, 4), "methods": (3, 3), "fields": (2, 2), "notes": (2, 2)}
    result = []
    for name, bounds in schemas.items():
        original = rows(name + ".txt", *bounds)
        translated = rows(name + ".en.txt", 2, 2)
        if set(original) != set(translated):
            raise ValueError(f"{name}.en.txt: missing={set(original) - set(translated)} extra={set(translated) - set(original)}")
        if language == "hi":
            result.append(original)
        elif name == "types":
            result.append({key: (value[0], translated[key][0], *value[2:]) for key, value in original.items()})
        elif name == "methods":
            result.append({key: (value[0], translated[key][0]) for key, value in original.items()})
        else:
            result.append(translated)
    return result


@dataclass(order=True)
class Example:
    preference: int
    source_rank: int
    documentation: bool
    negative_score: int
    source: str
    block: int
    line: int
    excerpt: str


def inventory(jar, *, include_enums=False):
    if not jar.is_file():
        raise SystemExit(f"Build the compiler first or pass --jar: {jar}")
    (ROOT / "target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="library-api-", dir=ROOT / "target") as scratch:
        raw = subprocess.check_output(
            ["java", f"-Djava.io.tmpdir={scratch}", "-cp", str(jar),
             str(ROOT / "scripts/StandardLibraryApi.java"), scratch,
             *(["--include-enums"] if include_enums else [])],
            cwd=ROOT,
        )
    return json.loads(raw)


def rows(name, minimum, maximum):
    result = {}
    path = DATA / name
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.lstrip().startswith("#"):
            continue
        cells = tuple(cell.strip() for cell in line.split("|"))
        key, *values = cells
        if not minimum <= len(cells) <= maximum or not all(cells) or key in result:
            raise ValueError(f"{path}:{number}: invalid or duplicate entry for {key}")
        result[key] = tuple(values)
    return result


def link(page, target, label, edition_switch=False):
    target = Path(target).as_posix()
    if not edition_switch:
        language = "en" if page.name.endswith(".en.md") else "hi"
        if target.startswith(OUTPUT.relative_to(ROOT).as_posix() + "/"):
            if language == "en" and not target.endswith(".en.md"):
                target = target[:-3] + ".en.md"
        elif target in documentation_pairs() and documentation_pairs()[target][0] != language:
            target = documentation_pairs()[target][1]
    path = ROOT / target
    if not path.is_file() and not path.is_relative_to(OUTPUT):
        raise ValueError(f"Missing reference target: {target}")
    relative = Path(os.path.relpath(path, page.parent)).as_posix()
    return f"[{label}]({relative})"


def code(text):
    return "\x60" + text.replace("|", "\\|") + "\x60"


def parameters(member):
    return ", ".join(f"{p['name']}: {p['type']}" for p in member["parameters"])


def describe(methods, owner, member):
    key = f"{owner}.{member['name']}"
    return methods.get(key) or methods[member["name"]]


def plain_type(declaration):
    return declaration.split("<", 1)[0]


def split_type_arguments(declaration):
    head, separator, tail = declaration.partition("<")
    if not separator:
        return head, []
    parts = []
    start = depth = 0
    tail = tail[:-1]
    for offset, character in enumerate(tail):
        if character in "<(":
            depth += 1
        elif character in ">)" and not (character == ">" and offset and tail[offset - 1] == "-"):
            depth -= 1
        elif character == "," and depth == 0:
            parts.append(tail[start:offset])
            start = offset + 1
    return head, parts + [tail[start:]]


def inherited(api_type, types):
    seen = {(m["kind"], m["name"], tuple(p["type"] for p in m["parameters"])) for m in api_type["members"]}

    def walk(declaration):
        name, arguments = split_type_arguments(declaration)
        if name == "अपवाद":
            yield name, {"kind": "field", "name": "संदेश", "result": "पाठ",
                         "mutable": False, "shared": False}
            return
        if name not in types:
            return
        parent = types[name]
        substitutions = dict(zip(parent["typeParameters"], arguments))

        def substitute(text):
            return re.sub(r"[\w\u0900-\u097f]+", lambda match: substitutions.get(match[0], match[0]), text)

        for member in parent["members"]:
            if member["kind"] == "constructor":
                continue
            params = [dict(p, type=substitute(p["type"])) for p in member["parameters"]]
            key = member["kind"], member["name"], tuple(p["type"] for p in params)
            if key not in seen:
                seen.add(key)
                yield name, dict(member, parameters=params, result=substitute(member["result"]))
        for ancestor in parent["parents"]:
            yield from walk(substitute(ancestor))

    for parent in api_type["parents"]:
        yield from walk(parent)


def method_row(methods, owner, member, inherited_from="", language="hi"):
    english, description = describe(methods, owner, member)
    name = f"{code(member['name'])} ({english})"
    modifiers = [tx(language, "साझा", "static") if member["shared"] else tx(language, "सदस्य", "instance")]
    result = code(member["result"])
    if member["async"]:
        modifiers.append(tx(language, "असमकालिक", "async"))
        result += tx(language, " · प्रतीक्षा का फल", " · awaited result")
    if member["name"].startswith("आंतरिक"):
        modifiers.append(tx(language, "रनटाइम", "runtime"))
    if inherited_from:
        description = inherited_from + " · " + description
    return f"| {name} | {', '.join(modifiers)} | {code(parameters(member)) if member['parameters'] else '—'} | {result} | {description} |"


def field_row(descriptions, owner, member, origin="", language="hi"):
    access = tx(language, "पढ़ना और लिखना", "read/write") if member["mutable"] else tx(language, "केवल पढ़ना", "read-only")
    shared = tx(language, "साझा", "static") if member["shared"] else tx(language, "सदस्य", "instance")
    if member["name"].startswith("आंतरिक"):
        access += tx(language, " · रनटाइम के लिए", " · runtime only")
    name = member["name"]
    description = (descriptions.get(f"{owner}.{name}") or descriptions[name])[0]
    return f"| {code(name)} | {code(member['result'])} | {shared} | {access}{origin} | {description} |"


def example_sources():
    roots = ["tutorial", "examples", "book", "src/test/resources", "docs", "src/main/resources/dev/bhash/stdlib"]
    paths = []
    for rank, folder in enumerate(roots):
        paths.extend((5 if path == RUNTIME_EXAMPLES else rank, path) for path in sorted((ROOT / folder).rglob("*"))
                     if not path.is_relative_to(OUTPUT) and path.suffix in {".bhash", ".md"}
                     and not path.name.endswith(".en.md"))
    for rank, path in paths:
        text = path.read_text(encoding="utf-8-sig")
        blocks = [text] if path.suffix == ".bhash" else re.findall(r"^\x60{3}bhash[^\n]*\n([\s\S]*?)^\x60{3}\s*$", text, re.M)
        for number, block in enumerate(blocks):
            yield rank, path.relative_to(ROOT).as_posix(), number, block, block.splitlines()


@lru_cache
def mentions(name):
    return re.compile(r"(?<![\w\u0900-\u097f])" + re.escape(name) + r"(?![\w\u0900-\u097f])")


def excerpt_score(name, line):
    if not mentions(name).search(line) or line.startswith(("आयात ", "संकुल ", "//", "/*", "*")):
        return 0
    if re.search(r"(वर्ग|अनुबंध|अभिलेख)\s+" + re.escape(name) + r"(?:\s|[<{(]|$)", line):
        return 0
    if re.search(re.escape(name) + r"(?:<[^;]*?>)?\s*\.\s*[\w\u0900-\u097f]+\s*\(", line):
        return 10
    if re.search(r"नया\s+" + re.escape(name) + r"\s*[<(]", line):
        return 9
    if line.startswith("पकड़ो") or "पकड़ो" in line or re.search(r"(पालन|विस्तार)\s+" + re.escape(name), line):
        return 7
    return 5


def examples_for(name, sources, prefer):
    candidates = []
    for rank, source, block, text, lines in sources:
        selectors = [(i, marker) for i, (file, marker) in enumerate(prefer) if file == source]
        if not selectors and not mentions(name).search(text):
            continue
        for index, raw in enumerate(lines):
            line = raw.strip()
            preferred = next((i for i, marker in selectors if not marker or marker in line), len(prefer))
            selected_line = preferred < len(prefer) and prefer[preferred][1]
            score = 20 if selected_line else excerpt_score(name, line)
            if not score or len(line) > 420:
                continue
            # Keep a short block intact and include the operation following a binding.
            variable = re.search(r"(?:स्थिर\s+|मान\s+|संसाधन\s*\(\s*)([\w\u0900-\u097f]+)\s*:", line)
            excerpt = [raw]
            if line.endswith("{"):
                indent = raw[:len(raw) - len(raw.lstrip())]
                for end in range(index + 1, min(index + 15, len(lines))):
                    if re.fullmatch(re.escape(indent) + r"\}[);,]*", lines[end]):
                        block_lines = lines[index:end + 1]
                        if max(map(len, block_lines)) <= 280:
                            excerpt = block_lines
                            score += 2
                        break
            elif variable:
                variable_use = mentions(variable[1])
                for follow in lines[index + 1:index + 5]:
                    if not follow.strip() or len(follow.strip()) > 280:
                        break
                    excerpt.append(follow)
                    if variable_use.search(follow):
                        score += 3
                        break
                if not any(variable_use.search(follow) for follow in excerpt[1:]):
                    excerpt = [raw]
            candidates.append(Example(preferred, rank, source.endswith(".md"), -score, source,
                                      block, index, textwrap.dedent("\n".join(excerpt))))
    candidates.sort()
    selected = []
    for candidate in candidates:
        if (not selected or candidate.source != selected[0].source
                or selected[0].preference < candidate.preference < len(prefer)):
            selected.append(candidate)
            if len(selected) == 2:
                return selected
    if selected:
        first = selected[0]
        for candidate in candidates:
            if (candidate.excerpt != first.excerpt and
                    (candidate.block != first.block or abs(candidate.line - first.line) > 1)):
                return [first, candidate]
    return selected


def type_link(page, name, label=None):
    return link(page, OUTPUT.relative_to(ROOT) / "types" / f"{name}.md", label or code(name))


def render_type(page, api_type, types, meta, methods, descriptions, notes, examples, language="hi"):
    name = api_type["name"]
    english, introduction, *internal = meta[name]
    generic = "<" + ", ".join(api_type["typeParameters"]) + ">" if api_type["typeParameters"] else ""
    title = name + generic
    members = api_type["members"]
    ancestors = list(inherited(api_type, types))
    other = page.with_name(page.name.replace(".en.md", ".md") if language == "en" else page.stem + ".en.md")
    intro = tx(language, INTRO.rstrip(), "<!-- Generated by scripts/build_library_reference.py. Edit reference-data instead. -->")
    out = [intro, "", f"# {code(title)} ({english})", "",
           link(page, other.relative_to(ROOT), tx(language, "English edition", "हिन्दी संस्करण"), True), "",
           link(page, OUTPUT.relative_to(ROOT) / "README.md", tx(language, "सभी प्रकार", "All types")), "",
           tx(language, f"संकलक संस्करण: **{compiler_version()}**।", f"Compiler version: **{compiler_version()}**."), "",
           introduction, "", f"**{tx(language, 'प्रकार', 'Type')}** · {tx(language, KINDS[api_type['kind']], api_type['kind'])} · {code('मानक.' + title)}", ""]
    if internal:
        out += [tx(language, "**रनटाइम का सहायक प्रकार।** इसके सीधे उपयोग के लिए नीचे संहिता के कार्यान्वयन के अंश देखें।", "**Runtime helper type.** For direct use, see the library implementation excerpts below."), ""]
    if api_type["parents"]:
        base_links = []
        for parent in api_type["parents"]:
            base = plain_type(parent)
            base_links.append(type_link(page, base, code(parent)) if base in types else link(page, "docs/exceptions.md", code(parent)))
        out += [tx(language, "**आधार प्रकार और अनुबंध** · ", "**Base types and interfaces** · ") + ", ".join(base_links), ""]
    guide = GUIDES.get(name, GROUPS[api_type["source"]][1])
    out += [link(page, guide, tx(language, "व्यवहार, लक्ष्य और चलाने की तैयारी", "Behavior, targets and execution setup")), ""]
    if name in notes:
        out += [tx(language, "**उपयोग का अनुबंध** · ", "**Usage contract** · ") + notes[name][0], ""]
    out += [heading(2, "निर्माता (Constructors)", "Constructors", language), ""]
    constructors = [m for m in members if m["kind"] == "constructor"]
    if constructors:
        out += [tx(language, "| निर्माण | मापदंड (नाम और प्रकार) | बना मान |", "| Construction | Parameters (names and types) | Created value |"), "| --- | --- | --- |"]
        for member in constructors:
            args = parameters(member)
            call = "नया " + title + "(" + ", ".join(p["name"] for p in member["parameters"]) + ")"
            out.append(f"| {code(call)} | {code(args) if args else '—'} | {code(title)} |")
        out.append("")
    elif api_type["kind"] == "interface":
        out += [tx(language, "इस अनुबंध को किसी वर्ग में लागू करें।", "Implement this interface in a class."), ""]
    else:
        out += [tx(language, "यहाँ कोई सार्वजनिक निर्माता उपलब्ध नहीं है। साझा फलन या संबंधित फ़ैक्टरी से शुरू करें।", "No public constructor is available here. Start with a static method or the appropriate factory."), ""]
    out += [heading(2, "सार्वजनिक फलन (Methods)", "Public methods", language), ""]
    own_methods = [m for m in members if m["kind"] == "method"]
    inherited_methods = [(origin, m) for origin, m in ancestors if m["kind"] == "method"]
    if own_methods or inherited_methods:
        out += [tx(language, "| फलन | बुलाने का रूप | मापदंड (नाम और प्रकार) | फल (प्रकार) | व्यवहार |", "| Method | Invocation | Parameters (names and types) | Result (type) | Behavior |"), "| --- | --- | --- | --- | --- |"]
        out += [method_row(methods, name, m, language=language) for m in own_methods]
        out += [method_row(methods, origin, m, type_link(page, origin), language) for origin, m in inherited_methods]
        out.append("")
        if any(m["result"] == "शून्य" for m in own_methods) or any(m["result"] == "शून्य" for _, m in inherited_methods):
            out += [code('शून्य') + tx(language, " वाले फलन कोई मान नहीं लौटाते।", " methods do not return a value."), ""]
    else:
        out += [tx(language, "यह प्रकार कोई सार्वजनिक फलन घोषित या प्राप्त नहीं करता।", "This type declares or inherits no public methods."), ""]
    fields = [field_row(descriptions, name, m, language=language) for m in members if m["kind"] == "field"]
    fields += [field_row(descriptions, origin, m, " · " + (type_link(page, origin) if origin in types else
               link(page, "docs/exceptions.md", code(origin))), language) for origin, m in ancestors if m["kind"] == "field"]
    if fields:
        out += [heading(2, "सार्वजनिक क्षेत्र (Fields)", "Public fields", language), "", tx(language, "| क्षेत्र | प्रकार | रूप | पहुँच | अर्थ |", "| Field | Type | Form | Access | Meaning |"),
                "| --- | --- | --- | --- | --- |", *fields, ""]
    out += [heading(2, "उपयोग के उदाहरण (Usage examples)", "Usage examples", language), "",
            tx(language, "ये कोड अंश हैं। आयात, आरंभिक मान और चलाने की तैयारी के लिए जुड़ा स्रोत या मार्गदर्शिका खोलें।", "These are code excerpts. Open the linked source or guide for imports, initial values and execution setup."), ""]
    for index, example in enumerate(examples, 1):
        role = tx(language, "रनटाइम का अंश", "Runtime excerpt") if example.source_rank == 5 else tx(language, "संबंधित पूरा स्रोत या ट्यूटोरियल", "Related complete source or tutorial")
        label = f"{role} · {Path(example.source).name}"
        out += [heading(3, f"उदाहरण {index}", f"Example {index}", language), "", link(page, example.source, label), "",
                "\x60\x60\x60bhash", example.excerpt, "\x60\x60\x60", ""]
    return "\n".join(out)


def render_index(page, types, meta, language="hi"):
    groups = defaultdict(list)
    for api_type in types:
        groups[api_type["source"]].append(api_type)
    intro = tx(language, INTRO.rstrip(), "<!-- Generated by scripts/build_library_reference.py. Edit reference-data instead. -->")
    other = OUTPUT / ("README.en.md" if language == "hi" else "README.md")
    group_names = [name for name, _ in GROUPS.values()] if language == "hi" else ENGLISH_GROUPS
    out = [intro, "", heading(1, "मानक संहिता की प्रकार सूची (Standard Library API)", "Standard-library API", language), "",
           link(page, other.relative_to(ROOT), tx(language, "English edition", "हिन्दी संस्करण"), True), "",
           tx(language, f"यह संदर्भ **भाष संकलक {compiler_version()}** के सार्वजनिक API से बनाया गया है।", f"This reference is generated from the public API of **Bhash compiler {compiler_version()}**."), "",
           tx(language, f"भाष संकलक के {code('मानक')} संकुल में {len(types)} सार्वजनिक प्रकार हैं। हर नाम से उसके निर्माता, फलन, मापदंड, फल, क्षेत्र और कोड उदाहरण खोलें।", f"The Bhash compiler's {code('मानक')} package exports {len(types)} public types. Open each type for its constructors, methods, parameters, results, fields and code examples."), "",
           tx(language, f"आम तौर पर {code('आयात मानक.प्रकार;')} से नाम आयात करें। साझा फलन के लिए प्रकार का नाम, और सदस्य फलन के लिए बनी वस्तु का नाम उपयोग करें।", f"Normally import names with {code('आयात मानक.प्रकार;')}. Use the type name for static methods and an object name for instance methods."), "",
           tx(language, "यह सूची default legacy profile के हस्ताक्षर दिखाती है। Strict profile में अनुपस्थित परिणाम और सर्ववस्तु सीमा nullable होते हैं; JSON null का प्रकार सर्ववस्तु? है। ", "This list shows default legacy-profile signatures. In the strict profile, absent results and universal-value boundaries are nullable; JSON null has type सर्ववस्तु?. ") + link(page, "tutorial/null-safety/README.md", tx(language, "रिक्त-सुरक्षा और migration के नियम", "Null-safety and migration rules")) + tx(language, " भी पढ़ें।", " provide more detail."), "",
           tx(language, "**रनटाइम** चिह्न वाले प्रकार संकलक या संहिता की अंदरूनी व्यवस्था के लिए हैं।", "Types marked **runtime** serve compiler or library internals."), "",
           heading(2, "विषय (Topics)", "Topics", language), ""]
    for index, name in enumerate(group_names, 1):
        out.append(f"- [{name}](#विषय-{index})")
    out += ["", heading(2, "भाषा में पहले से मिले प्रकार (Built-in Types)", "Built-in types", language), "",
            link(page, "docs/collections.md", tx(language, "सरणी, सूची, मानचित्र और बाइटबफ़र", "Arrays, lists, maps and byte buffers")) + " · " + link(page, "docs/exceptions.md", tx(language, "अपवाद", "Exceptions")), ""]
    for index, (source, (name, guide)) in enumerate(GROUPS.items(), 1):
        out += [f'<a id="विषय-{index}"></a>', "", heading(2, name, ENGLISH_GROUPS[index - 1], language), "", link(page, guide, tx(language, "विषय की मार्गदर्शिका", "Topic guide")), "",
                tx(language, "| नाम (English) | रूप | काम |", "| Name (English) | Kind | Purpose |"), "| --- | --- | --- |"]
        for api_type in groups[source]:
            name = api_type["name"]
            english, summary, *internal = meta[name]
            label = type_link(page, name, f"{code(name)} ({english})")
            kind = tx(language, KINDS[api_type["kind"]], api_type["kind"]) + (tx(language, " · रनटाइम", " · runtime") if internal else "")
            out.append(f"| {label} | {kind} | {summary} |")
        out.append("")
    return "\n".join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, default=DEFAULT_JAR)
    parser.add_argument("--check", action="store_true", help="fail if checked-in pages differ")
    parser.add_argument("--test-examples", action="append", choices=("jvm", "clr", "native"), default=[],
                        metavar="TARGET", help="run the new reference example programs on this target")
    args = parser.parse_args()
    api = inventory(args.jar.resolve())
    types = {t["name"]: t for t in api}
    if len(types) != len(api):
        raise ValueError("Duplicate exported types in compiler inventory")
    editions = {language: localized_data(language) for language in ("hi", "en")}
    meta, methods, descriptions, notes = editions["hi"]
    if set(meta) != set(types):
        raise ValueError(f"Update types.txt: missing={set(types) - set(meta)} extra={set(meta) - set(types)}")
    for values in meta.values():
        if len(values) == 3 and values[2] != "internal":
            raise ValueError(f"Unknown reference audience: {values}")
    preferences = {name: [(source.split("::", 1) + [""])[:2] for source in examples]
                   for name, examples in rows("examples.txt", 2, 3).items()}
    if (set(notes) | set(preferences)) - set(types):
        raise ValueError("Notes or examples reference a type that is no longer public")
    for choices in preferences.values():
        for path, marker in choices:
            if not (ROOT / path).is_file():
                raise ValueError(f"Missing preferred example: {path}")
            if marker and marker not in (ROOT / path).read_text(encoding="utf-8-sig"):
                raise ValueError(f"Missing example selector {marker!r} in {path}")
    sources = list(example_sources())
    pages = {}
    for language, (metadata, _, _, _) in editions.items():
        page = OUTPUT / ("README.md" if language == "hi" else "README.en.md")
        pages[page] = render_index(page, api, metadata, language)
    missing = []
    for api_type in api:
        name = api_type["name"]
        examples = examples_for(name, sources, preferences.get(name, ()))
        if len(examples) != 2:
            missing.append(f"{name} ({len(examples)})")
        for language, (metadata, method_data, field_data, note_data) in editions.items():
            page = OUTPUT / "types" / (name + (".md" if language == "hi" else ".en.md"))
            pages[page] = render_type(page, api_type, types, metadata, method_data, field_data, note_data, examples, language)
    if missing:
        raise ValueError("Two usage examples required per type: " + ", ".join(missing))
    existing = {p for p in OUTPUT.rglob("*.md")}
    stale = sorted(existing - set(pages))
    if stale:
        raise ValueError("Remove obsolete API pages: " + ", ".join(str(p.relative_to(ROOT)) for p in stale))
    changed = []
    for path, content in pages.items():
        if not path.is_file() or path.read_text(encoding="utf-8") != content:
            changed.append(path)
            if not args.check:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(content, encoding="utf-8", newline="\n")
    if args.check and changed:
        raise SystemExit("Regenerate the API reference: " + ", ".join(str(p.relative_to(ROOT)) for p in changed))
    register_generated_pairs(pages, args.check)
    members = sum(len(t["members"]) for t in api)
    print(f"Standard library reference: {len(types)} types, {members} declared public members, {len(types) * 2} usage excerpts.")
    for target in args.test_examples:
        test_examples(args.jar.resolve(), target)


def register_generated_pairs(pages, check):
    path = ROOT / "docs/i18n/pairs.json"
    registry = json.loads(path.read_text(encoding="utf-8"))
    indexed = {p for pair in registry["pairs"] for p in pair.values()}
    additions = []
    for page in sorted(pages):
        if not page.name.endswith(".en.md"):
            continue
        en = page.relative_to(ROOT).as_posix()
        hi = en[:-6] + ".md"
        pair = {"en": en, "hi": hi}
        if pair in registry["pairs"]:
            continue
        if en in indexed or hi in indexed:
            raise ValueError(f"Conflicting API translation pair: {pair}")
        additions.append(pair)
    if additions and check:
        raise ValueError("API translation pairs are missing; regenerate the reference")
    if additions:
        registry["pairs"].extend(additions)
        path.write_text(json.dumps(registry, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def test_examples(jar, target):
    examples = DATA / "examples"
    for program in sorted(examples.glob("*.bhash")):
        expected = program.with_suffix(".expected.txt").read_text(encoding="utf-8")
        with tempfile.TemporaryDirectory(prefix="library-example-", dir=ROOT / "target") as scratch:
            run = subprocess.run(
                ["java", "-Dfile.encoding=UTF-8", f"-Djava.io.tmpdir={scratch}",
                 "-jar", str(jar), "run", str(program), "--target", target],
                cwd=scratch, capture_output=True, timeout=180,
            )
        actual = run.stdout.decode("utf-8").replace("\r\n", "\n")
        if run.returncode or actual != expected:
            raise ValueError(f"{program.name} ({target}): {actual!r} != {expected!r}\n"
                             + run.stderr.decode("utf-8", errors="replace"))
        print(f"PASS {target}: {program.name}")


if __name__ == "__main__":
    main()
