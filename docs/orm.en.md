<a id="प्रकारयुक्त-डेटाबेस-मानचित्रण-generated-orm"></a>

# Typed database mapping (generated ORM)

[हिन्दी संस्करण](orm.md)

This first object-relational-mapping milestone generates ordinary Bhash source from JSON: immutable records, async CRUD repositories, explicit relationship lookups and named parameterized queries. JVM, CLR and native run the same source on SQLite/PostgreSQL, using existing `मानक.असमडेटा` as their runtime foundation.

Start with the [runnable school example](../examples/orm/README.en.md) and [step-by-step tutorial](../tutorial/orm/README.en.md).

<a id="स्रोत-निर्माण-source-generation"></a>

## Source generation

```sh
python scripts/generate_orm.py examples/orm/mapping.json --output examples/orm/models/src/generated.bhash
python scripts/generate_orm.py examples/orm/mapping.json --output examples/orm/models/src/generated.bhash --check
```

`--check` changes no file and fails on drift/missing output. Ordinary generation validates the entire mapping before replacing output through a temporary file. Duplicate JSON keys, unknown fields, name conflicts, wrong types/foreign keys and parameter-count mismatches are rejected. Commit generated source. After mapping changes, regenerate and run `deps lock` for dependent projects.

SQL table/column names are ASCII `[A-Za-z_][A-Za-z0-9_]{0,62}` and quoted in SQL. Bhash names must be NFC and within the compiler identifier repertoire; invisible joiners are rejected in mapping names. Package names are single identifiers. Limits are ६४ entities and ६४ columns per entity. Generated-helper and imported-type names are reserved.

<a id="मानचित्र-mapping"></a>

## Mapping

```json
{
  "package": "विद्यालय",
  "entities": [{
    "table": "gradelevel",
    "name": "कक्षास्तर",
    "repository": "कक्षास्तरसंग्रह",
    "columns": [
      {"column": "id", "name": "पहचान", "type": "integer"},
      {"column": "name", "name": "नाम", "type": "text"}
    ],
    "key": ["id"]
  }]
}
```

Give `key` at least one required column; multiple columns form a composite key. Callers supply identities; no special database-generated-identity retrieval API exists yet. Define actual `PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE`, `CHECK` and indexes in migrations. Mapping does not alter schemas automatically.

| Mapping type | Bhash type | Storage and meaning |
| --- | --- | --- |
| `integer` | `पूर्णांक` | Signed 64-bit |
| `boolean` | `तार्किक` | Provider boolean or SQLite ०/१ |
| `text` | `पाठ` | UTF-8 text |
| `real` | `दशमलव` | Finite binary double |
| `bytes` | `बाइटबफ़र` | SQLite BLOB / PostgreSQL BYTEA |
| `decimal` | `पाठ` | Exact decimal text; example uses TEXT |
| `datetime` | `पाठ` | Explicit time text; example uses ISO-8601 TEXT |

Callers validate decimal/datetime text semantics. Mapping provides no automatic decimal arithmetic, timezone conversion or date validation. PostgreSQL NUMERIC/time columns retain provider text representations and SQL casts; the portable example uses TEXT. Result column count/order/names and required values are checked; actual getters perform provider type validation. Byte buffers are mutable; immutable records prevent field reassignment, not buffer-content mutation.

`"nullable": true` makes a column `ओआरएमवैकल्पिक<T>`. `रिक्त` represents SQL NULL; present values use `नया ओआरएमवैकल्पिक<T>(मूल्य)`. Check `रिक्त` before `.मूल्य`, distinguishing zero, false and empty text from SQL NULL.

<a id="संग्रह-repository-api"></a>

## Repository API

Pass an open `असमडेटासंबंध` to repository constructors. Repositories on one connection share its transaction. Repositories do not close the connection; each operation closes its own statement through `असमकालिक संसाधन`.

| API | Result |
| --- | --- |
| `पहचानसेपाओ(कुंजी...)` (Find by key) | Record, or `रिक्त` when absent |
| `जोड़ो(अभिलेख)` (Insert) | Affected-row count |
| `बदलो(अभिलेख)` (Update) | Saved record; conflict unless exactly one row changes |
| `हटाओ(कुंजी...)` (Delete) | Affected-row count |
| `सूचीलो(सीमा, अंतर)` (Page) | Key-ordered list; limit १–१०००, offset ≥ ० |

Updates do not change keys. Entities with only key columns and no version get no update method. Supply a new record containing the new values.

For optimistic concurrency, select a required non-key integer column such as `"version": "version"`. Update matches key/old version, increments version in one SQL statement and returns the new-version record. For `हटाओ`, pass expected version after keys. Both throw `ओआरएमसंघर्ष` on zero rows. Callers reread the latest record and decide. Maximum signed-64-bit versions and negative update versions are rejected. Unversioned updates have no lost-update protection.

Callers open `संबंध.लेनदेन()` and `प्रतीक्षा लेन.सहेजो()` after success. Closure without commit rolls back. ORM adds no automatic retry, commit, nested transaction or rollback. After cancellation/connection failure, applications may need to determine whether commit occurred. Database constraint failures remain existing provider exceptions.

Every method has two overloads: ordinary arguments or those arguments followed by `निरस्तीकरणचिह्न`. The former uses `कार्य.वर्तमानचिह्न()`; the latter forwards the supplied token through prepare, execute and row reads. Pre-cancelled tokens execute no SQL. Resources use existing provider cleanup contracts. Avoid parallel operations on one connection; use separate connections for independent work.

<a id="संबंध-और-नामित-queries-relationships-and-named-queries"></a>

## Relationships and named queries

Add `{"name":"कक्षास्तरलो","columns":["gradelevel_id"],"target":"कक्षास्तर"}` to an entity. Local columns must match the complete target key's order/types. `कक्षास्तरलो(विद्यार्थी)` is an explicit async lookup. Any NULL component in an optional foreign key returns `रिक्त` without SQL. Loaded records never load targets implicitly. Use JOIN named queries or separate bounded queries for groups; loop lookups can make many requests.

Named `queries` specify `name`, `sql`, `parameters` and `cardinality` (`one`/`many`). At most ६४ column-like parameter objects determine method-argument and `?` binding order. SQL must return complete entity columns in correct order/names. `sql` can be text or `{"sqlite": "...", "postgresql": "..."}`; callers write provider-specific SQL explicitly.

`one` reads at most two rows and errors on more than one. `many` requests at most १००१ rows and errors above १०००. Generated SQL wraps the original SELECT as a subquery. Put `ORDER BY` in your SELECT for stable ordering. Use limit/offset named-query parameters for larger results.

SQL supports SELECT only and anonymous `?` parameters; parameter counts account for quotes/nested comments. Multiple statements, dollar quoting and parameter formats outside provider APIs are rejected. This is not a complete SQL syntax/type parser; run real database integration tests. Mapping/named SQL are trusted application sources, not request-supplied SQL. User values always use bound parameters.

<a id="लक्ष्य-वितरण-और-जाँच-targets-distribution-and-validation"></a>

## Targets, distribution and validation

Generated source is an ordinary local library package. It adds neither runtime reflection, a Python ORM dependency nor a new database driver. Existing JVM/CLR/native SQLite/PostgreSQL runtime requirements apply. Playground/browser cannot open direct database connections; call deployed HTTP APIs there. Desktop Jupyter can use the same library with compiler/database runtime.

`scripts/test_generate_orm.py` checks rejected mappings, parameter counts, Unicode profiles, output drift and preservation of old output on generation failure. `examples/orm/verify.py` checks real SQL insert/read/update/delete, composite keys, nullable scalars, boolean/real/text/bytes, exact decimal text, foreign keys, cancellation, rollback, commit and optimistic conflicts. Six CI jobs run SQLite/PostgreSQL on JVM/CLR/native, requiring verified PostgreSQL TLS, native forced GC and zero live allocations at shutdown. Weekly macOS native runs the same SQLite checks.

[Live task-board storage](../examples/live-task-board/src/storage.bhash) updates tasks through generated repositories. Board revision locking, bounded insertion, a consistent snapshot and post-commit events remain explicit application SQL/transactions. A separate two-browser TLS test checks this usage.
