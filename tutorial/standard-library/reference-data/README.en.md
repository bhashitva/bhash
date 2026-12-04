<a id="प्रकार-संदर्भ-का-रखरखाव-maintaining-the-api-reference"></a>

# Maintaining the API reference

[हिन्दी संस्करण](README.md)

The [published source list of all types](../reference/README.md) and its pages are built from the compiler's actual exports. When a version changes, update the following material instead of editing generated pages directly.

- In `types.txt`, give each public type's English name and Hindi introduction. For compiler or library internal types, put `internal` in the last column.
- In `methods.txt`, give Hindi behavior descriptions and familiar English names. For different behavior, a `Type.function` entry takes precedence over an entry for the unqualified name. Parameter lists, result types, and overloads come from the compiler.
- In `fields.txt`, explain each public field. Use `Type.field` to override the meaning for one type.
- In `notes.txt`, record contracts such as targets, units, exceptions, bounds, and resource ownership.
- Use `examples.txt` to prefer a particular source for a type. Write `file::line excerpt` to select a specific passage. Keep small runnable examples in `examples/` with expected output. `runtime-uses.md` contains reference excerpts for internal APIs.

```sh
mvn --batch-mode --no-transfer-progress -DskipTests package
python scripts/build_library_reference.py
python scripts/build_library_reference.py --check --test-examples jvm
python scripts/build_library_reference.py --check --test-examples clr
```

The check stops for a new signature or type, or an entry with fewer than two examples. After selecting examples, review their excerpts and linked sources.
