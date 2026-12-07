#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Generate typed, JVM/CLR/browser Bhash wrappers without importing Python packages."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import tempfile
import unicodedata

ROOT = Path(__file__).resolve().parents[1]
PROFILE = json.loads((ROOT / "docs/identifier-profile.json").read_text(encoding="utf-8"))
KEYWORDS = set(re.findall(r"'([^']+)'", (ROOT / "src/main/antlr4/Bhash.g4").read_text(encoding="utf-8")))
PYTHON_NAME = re.compile(r"[A-Za-z_][A-Za-z_0-9]*\Z")
PREFIX = "आंतरिकपाइ_"
TYPES = {"text": "पाठ", "integer": "पूर्णांक", "number": "दशमलव",
         "boolean": "तार्किक", "json": "सर्ववस्तु", "handle": "पाइथनवस्तु", "void": "शून्य"}
RESERVED = set(TYPES.values()) | {"सरणी", "सूची", "मानचित्र", "बाइटबफ़र", "जेसन", "पाइथनबंधन", "अपवाद"}
MAX_BYTES = 1_048_576


def unique(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


def keys(value, required, optional=()):
    if not isinstance(value, dict) or not set(required) <= value.keys() or value.keys() - set(required) - set(optional):
        raise ValueError(f"expected fields {required}, optional {optional}")


def identifier(value):
    if not isinstance(value, str) or not value or unicodedata.normalize("NFC", value) != value:
        raise ValueError("expected a nonempty NFC Bhash identifier")
    if value in KEYWORDS or value in RESERVED or value.startswith(PREFIX):
        raise ValueError(f"reserved wrapper identifier: {value}")
    for index, char in enumerate(value):
        point = ord(char)
        if not any(lo <= point <= hi for lo, hi in PROFILE["start" if index == 0 else "continue"]):
            raise ValueError(f"unsupported wrapper identifier: {value!r}")
    return value


def python_name(value):
    if not isinstance(value, str) or not PYTHON_NAME.fullmatch(value):
        raise ValueError(f"expected a Python identifier: {value!r}")
    return value


def value_type(value, depth=0, nested=False, records=None, trail=(), budget=None):
    budget = [0] if budget is None else budget
    budget[0] += 1
    if budget[0] > 512:
        raise ValueError("wrapper type expansion exceeds 512 nodes")
    if depth > 6:
        raise ValueError("wrapper type nesting exceeds 6")
    if isinstance(value, str) and value in TYPES:
        if nested and value in ("handle", "void"):
            raise ValueError("handles and void cannot be nested in JSON containers")
        return (value,)
    if isinstance(value, dict) and set(value) == {"enum"}:
        name = value["enum"]
        definition = records.get(("enum", name)) if isinstance(name, str) and records is not None else None
        if definition is None:
            raise ValueError(f"unknown wrapper enum: {name!r}")
        return ("enum", name, definition["module"], definition["class"],
                tuple((m["name"], m["python"]) for m in definition["members"]))
    if isinstance(value, dict) and set(value) == {"record"}:
        name = value["record"]
        if not isinstance(name, str) or records is None or name not in records:
            raise ValueError(f"unknown wrapper record: {name!r}")
        if name in trail:
            raise ValueError("recursive wrapper records are not supported")
        definition = records[name]
        form = definition.get("kind", "record")
        fields = tuple((field["name"], field.get("python", str(i)),
                        value_type(field["type"], depth + 1, True, records, trail + (name,), budget))
                       for i, field in enumerate(definition["fields"]))
        return (form, name, fields) + ((definition["module"], definition["class"]) if form == "namedtuple" else ())
    if isinstance(value, dict) and set(value) in ({"array"}, {"array", "rank"}):
        if nested or value["array"] not in ("integer", "number"):
            raise ValueError("arrays require a top-level integer or number element type")
        rank = value.get("rank", 1)
        if type(rank) is not int or rank not in (1, 2):
            raise ValueError("array rank must be 1 or 2")
        return ("matrix" if rank == 2 else "array", (value["array"],))
    if isinstance(value, dict) and len(value) == 1 and next(iter(value)) in ("list", "map", "nullable"):
        kind = next(iter(value))
        child = value_type(value[kind], depth + 1, True, records, trail, budget)
        if kind == "nullable" and child[0] in ("nullable", "json"):
            raise ValueError("nullable requires a non-null JSON-valued type; json already permits null")
        return (kind, child)
    raise ValueError(f"unsupported wrapper type: {value!r}")


def bhash_type(kind, json_type="सर्ववस्तु"):
    if kind[0] in ("record", "tuple", "namedtuple", "enum"):
        return kind[1]
    if kind[0] in ("array", "matrix"):
        return bhash_type(kind[1], json_type) + ("[][]" if kind[0] == "matrix" else "[]")
    if kind[0] == "nullable":
        return bhash_type(kind[1], json_type) + "?"
    if kind[0] == "list":
        return f"सूची<{bhash_type(kind[1], json_type)}>"
    if kind[0] == "map":
        return f"मानचित्र<पाठ,{bhash_type(kind[1], json_type)}>"
    if kind[0] == "json":
        return json_type
    return TYPES[kind[0]]


def literal(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=True)


def wire_type(kind):
    if kind[0] in ("array", "matrix"):
        return ("int64_" if kind[1][0] == "integer" else "float64_") + kind[0]
    return "handle" if kind[0] == "handle" else "json"


def record_definitions(schema):
    definitions = schema.get("records", [])
    if not isinstance(definitions, list) or len(definitions) > 32:
        raise ValueError("expected at most 32 wrapper records")
    records = {}
    enums = schema.get("enums", [])
    if not isinstance(enums, list) or len(enums) > 32:
        raise ValueError("expected at most 32 wrapper enums")
    type_names = {schema["class"]}
    for definition in enums:
        keys(definition, ("name", "module", "class", "members"))
        name = identifier(definition["name"])
        if name in type_names:
            raise ValueError(f"duplicate wrapper type: {name}")
        type_names.add(name)
        python_target(definition)
        members = definition["members"]
        if not isinstance(members, list) or not 1 <= len(members) <= 64:
            raise ValueError("expected 1 to 64 enum members")
        names, python_names = set(), set()
        for member in members:
            keys(member, ("name", "python"))
            bname, pname = identifier(member["name"]), python_name(member["python"])
            if bname in ("नाम", "अंक"):
                raise ValueError(f"reserved enum property: {bname}")
            if bname in names or pname in python_names:
                raise ValueError("duplicate enum member name")
            names.add(bname); python_names.add(pname)
        records[("enum", name)] = definition
    for definition in definitions:
        form = definition.get("kind", "record") if isinstance(definition, dict) else None
        if form not in ("record", "tuple", "namedtuple"):
            raise ValueError("record kind must be record, tuple or namedtuple")
        keys(definition, ("name", "fields", "module", "class") if form == "namedtuple" else ("name", "fields"), ("kind",))
        if form == "namedtuple":
            python_target(definition)
        name = identifier(definition["name"])
        if name in type_names:
            raise ValueError(f"duplicate wrapper type: {name}")
        type_names.add(name)
        fields = definition["fields"]
        if not isinstance(fields, list) or not 1 <= len(fields) <= 32:
            raise ValueError("expected 1 to 32 record fields")
        names, python_names = set(), set()
        for field in fields:
            keys(field, ("name", "type") if form == "tuple" else ("name", "python", "type"))
            bname = identifier(field["name"])
            pname = bname if form == "tuple" else python_name(field["python"])
            if bname in names or pname in python_names:
                raise ValueError("duplicate record field name")
            names.add(bname)
            python_names.add(pname)
        records[name] = definition
    # Validate unused declarations too; forward references are allowed, cycles are not.
    for name in records:
        if isinstance(name, str):
            value_type({"record": name}, records=records)
    return records


def python_target(definition):
    module = definition["module"]
    if not isinstance(module, str):
        raise ValueError("expected a Python module")
    for part in module.split("."):
        python_name(part)
    python_name(definition["class"])


def structured_shape(kind):
    if kind[0] == "record":
        return {"record": {python: structured_shape(child) for _, python, child in kind[2]}}
    if kind[0] == "tuple":
        return {"tuple": [structured_shape(child) for _, _, child in kind[2]]}
    if kind[0] == "namedtuple":
        return {"namedtuple": {"module": kind[3], "class": kind[4],
                               "fields": {python: structured_shape(child) for _, python, child in kind[2]}}}
    if kind[0] == "enum":
        return {"enum": {"module": kind[2], "class": kind[3], "members": [python for _, python in kind[4]]}}
    if kind[0] in ("list", "map", "nullable"):
        return {kind[0]: structured_shape(kind[1])}
    return kind[0]


def needs_input_shape(kind):
    if kind[0] in ("tuple", "namedtuple", "enum"):
        return True
    if kind[0] == "record":
        return any(needs_input_shape(child) for _, _, child in kind[2])
    return kind[0] in ("list", "map", "nullable") and needs_input_shape(kind[1])


def validate(schema):
    keys(schema, ("schema", "class", "functions"), ("records", "enums"))
    if type(schema["schema"]) is not int or schema["schema"] != 1:
        raise ValueError("expected wrapper schema 1")
    identifier(schema["class"])
    records = record_definitions(schema)
    if not isinstance(schema["functions"], list) or not 1 <= len(schema["functions"]) <= 64:
        raise ValueError("expected 1 to 64 wrapper functions")
    functions, names = [], set()
    for item in schema["functions"]:
        keys(item, ("name", "function", "parameters", "result"), ("module", "operation"))
        name = identifier(item["name"])
        if name in names:
            raise ValueError(f"duplicate wrapper function: {name}")
        names.add(name)
        operation = item.get("operation", "call")
        if operation not in ("call", "construct", "method", "getattr", "setattr"):
            raise ValueError("unknown wrapper operation")
        python_name(item["function"])
        if operation in ("call", "construct"):
            module = item.get("module")
            if not isinstance(module, str):
                raise ValueError("module is required for calls and constructors")
            for component in module.split("."):
                python_name(component)
        elif "module" in item:
            raise ValueError("object operations must omit module")
        if not isinstance(item["parameters"], list) or len(item["parameters"]) > 32:
            raise ValueError("expected at most 32 wrapper parameters")
        parameters, parameter_names, keyword_names = [], set(), set()
        named = False
        required = len(item["parameters"])
        optional_seen = False
        for parameter in item["parameters"]:
            keys(parameter, ("name", "type"), ("keyword", "optional"))
            optional = parameter.get("optional", False)
            if type(optional) is not bool:
                raise ValueError("optional must be a boolean")
            if optional and not optional_seen:
                required = len(parameters)
                optional_seen = True
            elif not optional and optional_seen:
                raise ValueError("optional parameters must form a trailing suffix")
            pname = identifier(parameter["name"])
            if pname in parameter_names:
                raise ValueError(f"duplicate wrapper parameter: {pname}")
            parameter_names.add(pname)
            kind = value_type(parameter["type"], records=records)
            if kind[0] == "void":
                raise ValueError("void is only a result type")
            keyword = parameter.get("keyword")
            if "keyword" in parameter:
                python_name(keyword)
                if keyword in keyword_names:
                    raise ValueError(f"duplicate Python keyword: {keyword}")
                keyword_names.add(keyword)
                named = True
            elif named:
                raise ValueError("positional parameters must precede keywords")
            parameters.append((pname, kind, keyword))
        result = value_type(item["result"], records=records)
        if operation in ("method", "getattr", "setattr"):
            if not parameters or parameters[0][1] != ("handle",) or parameters[0][2] is not None:
                raise ValueError("object operations require a first positional handle")
            if required == 0:
                raise ValueError("the receiver handle cannot be optional")
        if operation == "construct" and result != ("handle",):
            raise ValueError("constructors must return a handle")
        if operation in ("getattr", "setattr"):
            if optional_seen:
                raise ValueError("attribute parameters cannot be optional")
            if len(parameters) != (1 if operation == "getattr" else 2) or keyword_names:
                raise ValueError("invalid attribute parameter contract")
            if operation == "setattr" and result != ("void",):
                raise ValueError("attribute writes must return void")
        binding = {"operation": operation, "function": item["function"], "parameters": [],
                   "result": "number" if result[0] == "number" else wire_type(result)}
        if "module" in item:
            binding["module"] = item["module"]
        containers, leaf = [], result
        while leaf[0] in ("list", "map", "nullable"):
            containers.append(leaf[0])
            leaf = leaf[1]
        if leaf[0] in ("record", "tuple", "namedtuple", "enum"):
            shape = structured_shape(result)
            # Bound expansion for shared subrecords as well as the source manifest.
            if len(literal(shape).encode("utf-8")) > 16_384:
                raise ValueError("record result shape exceeds 16 KiB")
            binding["resultShape"] = literal(shape)
        elif containers:
            binding["resultShape"] = "/".join(containers)
        for _, kind, keyword in parameters:
            wire = wire_type(kind)
            binding["parameters"].append(wire if keyword is None else {"name": keyword, "type": wire})
        for count in range(required, len(parameters) + 1):
            overload = {**binding, "parameters": binding["parameters"][:count]}
            shapes = [structured_shape(kind) if needs_input_shape(kind) else None for _, kind, _ in parameters[:count]]
            if any(shape is not None for shape in shapes):
                text = literal(shapes)
                if len(text.encode("utf-8")) > 16_384:
                    raise ValueError("argument shapes exceed 16 KiB")
                overload["argumentShapes"] = text
            functions.append((name, parameters[:count], result,
                              overload))
    return functions


def generate(schema):
    functions = validate(schema)
    records = record_definitions(schema)
    kinds = {}

    def register(kind):
        if kind[0] in ("array", "matrix"):
            return
        if kind[0] in ("record", "tuple", "namedtuple"):
            for _, _, child in kind[2]:
                register(child)
        elif len(kind) == 2:
            register(kind[1])
        if kind[0] not in ("handle", "void") and kind not in kinds:
            kinds[kind] = len(kinds)

    for _, parameters, result, _ in functions:
        for _, kind, _ in parameters:
            register(kind)
        register(result)
    for name in records:
        register(value_type({"record": name} if isinstance(name, str) else {"enum": name[1]}, records=records))

    def helper(mode, kind):
        return f"{PREFIX}{mode}{kinds[kind]}"

    strict_mode = any(kind[0] in ("nullable", "record", "tuple", "namedtuple", "enum") for kind in kinds) or any(
        result[0] in ("array", "matrix") or any(t[0] in ("array", "matrix") for _, t, _ in parameters)
        for _, parameters, result, _ in functions)
    json_type = "सर्ववस्तु?" if strict_mode else "सर्ववस्तु"
    def typename(kind):
        return bhash_type(kind, json_type)

    digest = hashlib.sha256(literal(schema).encode("utf-8")).hexdigest()
    lines = ["// SPDX-License-Identifier: Apache-2.0",
             "// Generated by scripts/generate_python_bindings.py; do not edit.",
             f"// Manifest SHA-256: {digest}",
             "आयात मानक.जेसन;", "आयात मानक.पाइथनबंधन;", "आयात मानक.पाइथनवस्तु;", "",
             f"सार्वजनिक वर्ग {schema['class']} {{", "    निजी निर्माता() {}"]
    if strict_mode:
        lines.insert(0, "// bhash:null-safety=strict")
    declarations = []
    for kind in kinds:
        if kind[0] in ("record", "tuple", "namedtuple"):
            fields = ", ".join(f"{n}: {typename(t)}" for n, _, t in kind[2])
            declarations.append(f"सार्वजनिक अभिलेख {kind[1]}({fields});")
        elif kind[0] == "enum":
            declarations.append(f"सार्वजनिक परिगणना {kind[1]} {{ " + ", ".join(n for n, _ in kind[4]) + " }")
    lines[-2:-2] = declarations + ([""] if declarations else [])
    for name, parameters, result, binding in functions:
        binary = result[0] in ("array", "matrix") or any(t[0] in ("array", "matrix") for _, t, _ in parameters)
        arguments = ", ".join(f"{n}: {typename(t)}" for n, t, _ in parameters)
        lines += ["", f"    सार्वजनिक साझा फलन {name}({arguments}) -> {typename(result)} {{",
                  f"        स्थिर {PREFIX}मान = नया सूची<{json_type}>();",
                  f"        स्थिर {PREFIX}वस्तुएँ = नया सूची<पाइथनवस्तु>();"]
        if binary:
            lines.append(f"        स्थिर {PREFIX}सरणियाँ = नया सूची<सर्ववस्तु>();")
        for pname, kind, _ in parameters:
            if kind[0] in ("array", "matrix"):
                lines.append(f"        {PREFIX}सरणियाँ.जोड़ो({pname});")
            elif kind[0] == "handle":
                lines += [f'        यदि ({pname} == रिक्त) {{ फेंको नया अपवाद("Python wrapper requires a non-null handle"); }}',
                          f"        {PREFIX}वस्तुएँ.जोड़ो({pname});"]
            else:
                lines.append(f"        {PREFIX}मान.जोड़ो({helper('लिख', kind)}({pname}));")
        lines.append(f"        स्थिर {PREFIX}बंधन = पाइथनबंधन.घोषितकरो({literal(literal(binding))});")
        call_args = f"{PREFIX}बंधन, जेसन.पाठबनाओ({PREFIX}मान), {PREFIX}वस्तुएँ"
        if binary:
            call_args += f", {PREFIX}सरणियाँ"
        if result[0] in ("array", "matrix"):
            entry = ("पूर्णांक" if result[1][0] == "integer" else "दशमलव") + ("आव्यूहपाओ" if result[0] == "matrix" else "सरणीपाओ")
            lines.append(f"        लौटाओ पाइथनबंधन.{entry}({call_args});")
        elif result[0] in ("handle", "number"):
            entry = "वस्तुपाओ" if result[0] == "handle" else "दशमलवपाओ"
            lines.append(f"        लौटाओ पाइथनबंधन.{entry}({call_args});")
        else:
            parsed = f"जेसन.पढ़ो(पाइथनबंधन.पाठपाओ({call_args}))"
            if result[0] == "void":
                lines.append(f'        यदि ({parsed} != रिक्त) {{ फेंको नया अपवाद("Python wrapper expected None"); }}')
            else:
                lines.append(f"        लौटाओ {helper('पढ़', result)}({parsed});")
        lines.append("    }")
    for kind in kinds:
        name, typ, value = kind[0], typename(kind), PREFIX + "मान"
        for mode in ("लिख", "पढ़"):
            encode = mode == "लिख"
            lines += ["", f"    निजी साझा फलन {helper(mode, kind)}({value}: {typ if encode else json_type}) -> {json_type if encode else typ} {{"]
            if name == "json":
                lines.append(f"        लौटाओ {value};")
            elif name == "nullable":
                lines.append(f"        यदि ({value} == रिक्त) {{ लौटाओ रिक्त; }}")
                argument = f"परिवर्तित<{typename(kind[1])}>({value})" if encode else value
                lines.append(f"        लौटाओ {helper(mode, kind[1])}({argument});")
            elif encode and name in ("integer", "number", "boolean", "text"):
                if name == "text":
                    lines.append(f'        यदि ({value} == रिक्त) {{ फेंको नया अपवाद("Python wrapper expected non-null text"); }}')
                lines.append(f"        लौटाओ {value};")
            elif not encode and name in ("integer", "number", "boolean", "text"):
                if name == "number":
                    lines.append(f"        यदि (प्रकारहै<पूर्णांक>({value})) {{ लौटाओ परिवर्तित<दशमलव>(परिवर्तित<पूर्णांक>({value})); }}")
                lines += [f'        यदि (!प्रकारहै<{typ}>({value})) {{ फेंको नया अपवाद("Python wrapper expected {name}"); }}',
                          f"        लौटाओ परिवर्तित<{typ}>({value});"]
            elif name == "enum":
                for member, python in kind[4]:
                    condition = f"{value} == {typ}.{member}" if encode else f"{value} == {literal(python)}"
                    returned = literal(python) if encode else f"{typ}.{member}"
                    lines.append(f"        यदि ({condition}) {{ लौटाओ {returned}; }}")
                lines.append(f'        फेंको नया अपवाद("Python wrapper expected mapped enum {typ}");')
            elif name == "tuple":
                if encode:
                    lines += [f'        यदि ({value} == रिक्त) {{ फेंको नया अपवाद("Python wrapper expected non-null tuple {typ}"); }}',
                              f"        स्थिर {PREFIX}फल = नया सूची<{json_type}>();"]
                    for field, _, child in kind[2]:
                        lines.append(f"        {PREFIX}फल.जोड़ो({helper(mode, child)}({value}.{field}));")
                    lines.append(f"        लौटाओ {PREFIX}फल;")
                else:
                    raw = "सूची<सर्ववस्तु>"
                    lines += [f'        यदि (!प्रकारहै<{raw}>({value})) {{ फेंको नया अपवाद("Python wrapper expected tuple {typ}"); }}',
                              f"        स्थिर {PREFIX}कच्चा = परिवर्तित<{raw}>({value});",
                              f'        यदि ({PREFIX}कच्चा.आकार != {len(kind[2])}) {{ फेंको नया अपवाद("Python wrapper tuple arity mismatch"); }}']
                    args = ", ".join(f"{helper(mode, child)}({PREFIX}कच्चा[{i}])" for i, (_, _, child) in enumerate(kind[2]))
                    lines.append(f"        लौटाओ नया {typ}({args});")
            elif name in ("record", "namedtuple"):
                raw = "मानचित्र<पाठ,सर्ववस्तु>"
                if encode:
                    lines += [f'        यदि ({value} == रिक्त) {{ फेंको नया अपवाद("Python wrapper expected non-null record {kind[1]}"); }}',
                              f"        स्थिर {PREFIX}फल = नया मानचित्र<पाठ,{json_type}>();"]
                    for field, python, child in kind[2]:
                        lines.append(f"        {PREFIX}फल.रखो({literal(python)}, {helper(mode, child)}({value}.{field}));")
                    lines.append(f"        लौटाओ {PREFIX}फल;")
                else:
                    lines += [f'        यदि (!प्रकारहै<{raw}>({value})) {{ फेंको नया अपवाद("Python wrapper expected record {kind[1]}"); }}',
                              f"        स्थिर {PREFIX}कच्चा = परिवर्तित<{raw}>({value});"]
                    args = ", ".join(f"{helper(mode, child)}({PREFIX}कच्चा[{literal(python)}])" for _, python, child in kind[2])
                    lines.append(f"        लौटाओ नया {kind[1]}({args});")
            else:
                # The JSON codec tags decoded containers with its existing
                # सर्ववस्तु element type, including when a value contains null.
                raw = typ if encode else ("सूची<सर्ववस्तु>" if name == "list" else "मानचित्र<पाठ,सर्ववस्तु>")
                if encode:
                    lines.append(f'        यदि ({value} == रिक्त) {{ फेंको नया अपवाद("Python wrapper expected non-null {name}"); }}')
                else:
                    lines.append(f'        यदि (!प्रकारहै<{raw}>({value})) {{ फेंको नया अपवाद("Python wrapper expected {name}"); }}')
                source = value if encode else PREFIX + "कच्चा"
                if not encode:
                    lines.append(f"        स्थिर {source} = परिवर्तित<{raw}>({value});")
                child = json_type if encode else typename(kind[1])
                out_type = f"सूची<{child}>" if name == "list" else f"मानचित्र<पाठ,{child}>"
                lines.append(f"        स्थिर {PREFIX}फल = नया {out_type}();")
                element_type = typename(kind[1]) if encode else json_type
                var = PREFIX + "तत्व"
                item = f"{helper(mode, kind[1])}({var})"
                if name == "list":
                    lines.append(f"        प्रत्येक ({source} में {var}: {element_type}) {{ {PREFIX}फल.जोड़ो({item}); }}")
                else:
                    lines.append(f"        प्रत्येक ({source} में {PREFIX}कुंजी: पाठ, {var}: {element_type}) {{ {PREFIX}फल.रखो({PREFIX}कुंजी, {item}); }}")
                lines += [f"        लौटाओ {PREFIX}फल;"]
            lines.append("    }")
    lines.append("}")
    result = "\n".join(lines) + "\n"
    if len(result.encode("utf-8")) > MAX_BYTES:
        raise ValueError("generated wrapper source exceeds 1 MiB")
    return result


def load(path):
    with path.open("rb") as stream:
        data = stream.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise ValueError("wrapper manifest exceeds 1 MiB")
    def invalid_constant(value):
        raise ValueError(f"invalid JSON constant: {value}")
    return json.loads(data.decode("utf-8"), object_pairs_hook=unique, parse_constant=invalid_constant)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--report", action="store_true", help="Machine-readable, read-only validation report (requires --check)")
    args = parser.parse_args()
    if args.report and not args.check:
        parser.error("--report requires --check")
    def report(status, message="", line=1, column=1):
        print(json.dumps(dict(schema=1,status=status,message=message,line=line,column=column),ensure_ascii=False))
    try:
        if args.manifest.resolve() == args.output.resolve():
            raise ValueError("manifest and output must be different files")
        source = generate(load(args.manifest))
        if args.check:
            actual = None
            if args.output.is_file():
                with args.output.open("rb") as stream:
                    data = stream.read(MAX_BYTES + 1)
                if len(data) <= MAX_BYTES:
                    try: actual = data.decode("utf-8").replace("\r\n", "\n").replace("\r", "\n")
                    except UnicodeDecodeError: pass
            if actual != source:
                if args.report:
                    report("stale", "Generated Python wrappers are missing or stale; regenerate them.")
                    parser.exit(1)
                raise ValueError("generated Python wrappers differ; regenerate them")
            if args.report: report("ok")
        else:
            args.output.parent.mkdir(parents=True, exist_ok=True)
            temporary = None
            try:
                with tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", newline="\n", dir=args.output.parent, delete=False) as stream:
                    temporary = Path(stream.name)
                    stream.write(source)
                temporary.replace(args.output)
            finally:
                if temporary is not None:
                    temporary.unlink(missing_ok=True)
    except (ValueError, TypeError, OSError, RecursionError) as error:
        if args.report:
            report("invalid", str(error)[:2048], getattr(error,"lineno",1), getattr(error,"colno",1))
            parser.exit(1)
        parser.exit(1, f"Python wrapper manifest error: {error}\n")


if __name__ == "__main__":
    main()
