<a id="विद्यार्थी-और-कक्षास्तर-orm-and-relationships"></a>

# Students and grade levels (ORM and relationships)

[हिन्दी संस्करण](README.md)

Object-relational mapping reads database rows as Bhash records. Suppose `student.gradelevel_id` holds a `gradelevel.id`. A student has a **reference** to a grade level. They are separate records; a student is not a grade-level subclass. This exercise reads both through explicit queries.

Prerequisites: the repository-built compiler JAR, Java 17+ and Python 3.10+ for generation. The same database behavior is checked on JVM, CLR and native. Ordinary .NET/native runtime/toolchain requirements apply. The [example directory](../../examples/orm/README.en.md) has concise commands and full sources.

<a id="१-तालिका-और-अभिलेख-जोड़ें-mapping"></a>

## 1. Map tables and records

[mapping.json](../../examples/orm/mapping.json) pairs SQL table names with meaningful Bhash names. Grade-level `id` is the identity. A student's `gradelevel_id` is optional; the student may not yet have a class.

```json
{
  "column": "gradelevel_id",
  "name": "कक्षास्तरपहचान",
  "type": "integer",
  "nullable": true
}
```

In the student mapping's `relationships`, declare which entity key that column references:

```json
{
  "name": "कक्षास्तरलो",
  "columns": ["gradelevel_id"],
  "target": "कक्षास्तर"
}
```

Generate from the repository root:

```sh
python scripts/generate_orm.py examples/orm/mapping.json --output examples/orm/models/src/generated.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/orm/app
```

Open [generated.bhash](../../examples/orm/models/src/generated.bhash). It contains records `कक्षास्तर`, `विद्यार्थी`, `दाखिला` and their async repositories. Change the mapping and regenerate instead of editing generated source. CI `--check` verifies this correspondence.

<a id="२-schema-स्पष्ट-बनाएँ-migrations"></a>

## 2. Define schemas explicitly

[schema.bhash](../../examples/orm/models/src/schema.bhash) defines tables, primary keys and foreign keys. `ON DELETE RESTRICT` prevents deleting a grade level while a student references it. Mapping explains the relationship; this SQL constraint enforces it in the database.

Passing `--init=true` to the [main program](../../examples/orm/app/src/main.bhash) applies migrations and adds grade five/student Seema in one transaction. It commits only if both succeed. Reruns check identity first.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/orm/app --target jvm -o target/school.jar
java -jar target/school.jar --init=true --db=school.db
```

```text
विद्यार्थी: सीमा
कक्षास्तर: कक्षा पाँच
```

For .NET, build with `--target clr -o target/school-clr` and run `dotnet target/school-clr/BhashProgram.dll --init=true --db=school.db`. For native, use `--target native -o target/school` and `target/school --init=true --db=school.db`; on Windows name the output `target/school.exe`.

<a id="३-विद्यार्थी-और-उसकी-कक्षा-पढ़ें-explicit-foreign-key-lookup"></a>

## 3. Read a student and grade level

Create a repository from an open connection. This excerpt belongs inside the main program's `असमकालिक संसाधन` block:

```bhash
स्थिर विद्यार्थीभंडार: विद्यार्थीसंग्रह=नया विद्यार्थीसंग्रह(संबंध);
स्थिर छात्र: विद्यार्थी=प्रतीक्षा विद्यार्थीभंडार.पहचानसेपाओ(१०१);
यदि (छात्र==रिक्त) { लिखो("विद्यार्थी नहीं मिला।"); लौटाओ; }

लिखो("विद्यार्थी:",छात्र.नाम);
स्थिर कक्षा: कक्षास्तर=प्रतीक्षा विद्यार्थीभंडार.कक्षास्तरलो(छात्र);
यदि (कक्षा==रिक्त) { लिखो("कक्षास्तर तय नहीं है।"); लौटाओ; }
लिखो("कक्षास्तर:",कक्षा.नाम);
```

Both queries use the same open `असमडेटासंबंध`. `कक्षास्तरलो` sends a separate query; merely reading a record field triggers no hidden query. Finish before closing the connection.

When the optional identity is present, `छात्र.कक्षास्तरपहचान.मूल्य` is its integer. Check `रिक्त` first. Passing `रिक्त` for a new student writes SQL NULL; passing grade identity ० writes ० and requires a real grade with that identity.

<a id="४-सुरक्षित-लेखन-करें-transactions-and-optimistic-updates"></a>

## 4. Write safely

Make related changes across repositories using the same connection/transaction. Import `मानक.असमडेटालेनदेन` for this excerpt:

```bhash
असमकालिक संसाधन (लेन: असमडेटालेनदेन=प्रतीक्षा संबंध.लेनदेन()) {
    स्थिर बदला: विद्यार्थी=प्रतीक्षा विद्यार्थीभंडार.बदलो(
        नया विद्यार्थी(छात्र.पहचान,"सीमा शर्मा",छात्र.कक्षास्तरपहचान,
                       छात्र.सक्रिय,छात्र.अंक,छात्र.टिप्पणी,छात्र.संस्करण));
    प्रतीक्षा लेन.सहेजो();
}
```

The mapping selects the student's `version` column for optimistic concurrency. If another caller changed the old student, `बदलो` throws `ओआरएमसंघर्ष`. Read the latest record, then decide whether to reapply or notify the user. Successful `बदलो` returns the new version. `हटाओ(पहचान,संस्करण)` checks similarly. Leaving a resource block without commit rolls back.

<a id="५-खोज-और-पृष्ठ-बनाएँ-named-queries-and-pagination"></a>

## 5. Named queries and pagination

In the school mapping, `कक्षाकेविद्यार्थीलो(५)` returns grade-five students. `नामसेपाओ(नाम)` binds `?` instead of concatenating names into SQL; quoted or Hindi names remain one value.

`सूचीलो(२०,०)` returns the first twenty rows; `सूचीलो(२०,२०)` the next twenty, ordered by primary key. The maximum limit is १०००. For larger/multi-table views, use named queries with projection-compatible SELECT. SQL joins fetch grade data without one query per student; use separate explicit SQL/records for differently shaped read models.

Ordinary calls use the current task's cancellation token. Supply a different token last: `प्रतीक्षा विद्यार्थीभंडार.पहचानसेपाओ(१०१,चिह्न)`. A pre-cancelled token throws before SQL is sent. Statement resources close in every case.

<a id="६-व्यवहार-जाँचें-cross-target-tests"></a>

## 6. Cross-target tests

```sh
python scripts/test_generate_orm.py
python examples/orm/verify.py --target jvm
python examples/orm/verify.py --target clr
python examples/orm/verify.py --target native
```

Read the [complete Bhash test](../../examples/orm/integration.test/src/main.bhash): nullable scalars, emoji, SQL-like names, byte documents, exact decimal text, composite keys, foreign-key errors, cancellation, rollback/commit and stale-version update/delete. Native checks forced GC and `live=0` at shutdown. Commands for three real PostgreSQL TLS tests are in the [example README](../../examples/orm/README.en.md).

Exercise: add student field `email`. Prepare suitable values for old students in a new migration, regenerate the mapping, refresh dependency locks and run all three targets. Changing only the record creates no database column.

See the [ORM contract](../../docs/orm.en.md) for mapping rules, CRUD signatures, result limits and distribution. [Live task-board storage](../../examples/live-task-board/src/storage.bhash) uses generated updates in a real service.
