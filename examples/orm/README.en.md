<a id="विद्यालय-का-प्रकारयुक्त-डेटाबेस-typed-database-example"></a>

# Typed school database example

[हिन्दी संस्करण](README.md)

Read the [complete tutorial](../../tutorial/orm/README.en.md) to understand the relationship between students and grade levels. [mapping.json](mapping.json) generates immutable records and async repositories. The [migration](models/src/schema.bhash) creates tables. The [main program](app/src/main.bhash) reads a student and their grade level.

With a built compiler JAR, Java 17+ and Python 3.10+:

```sh
python scripts/generate_orm.py examples/orm/mapping.json --output examples/orm/models/src/generated.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/orm/app
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/orm/app --target jvm -o target/school.jar
java -jar target/school.jar --init=true --db=school.db
```

Run the first command when the mapping changes, then refresh the dependency lock. The example's expected output is:

```text
विद्यार्थी: सीमा
कक्षास्तर: कक्षा पाँच
```

`--init=true` prepares migrations and sample data. Running again against the same database does not duplicate the student. Omit `--init` for ordinary reading.

For .NET, use `--target clr -o target/school-clr` and run `dotnet target/school-clr/BhashProgram.dll --init=true --db=school.db`. For native, use `--target native -o target/school` and run `target/school --init=true --db=school.db`; name the file `school.exe` on Windows. Existing requirements for the relevant native SDK and SQLite runtime apply. Running the application does not need Python.

<a id="परीक्षण-validation"></a>

## Validation

```sh
python scripts/test_generate_orm.py
python examples/orm/verify.py --target jvm
python examples/orm/verify.py --target clr
python examples/orm/verify.py --target native
```

This check creates a new temporary SQLite database. Native enables forced GC and checks zero live allocations at the end.

For PostgreSQL, provide a **separate empty test database**; the test creates fixed table names. Set `BHASH_PG_HOST`, `BHASH_PG_PORT`, `BHASH_PG_DATABASE`, `BHASH_PG_USER`, `BHASH_PG_PASSWORD`, `BHASH_PG_CA` and `BHASH_PG_SSLMODE=verify-full`, then run:

```sh
python examples/orm/verify.py --target jvm --provider postgresql
python examples/orm/verify.py --target clr --provider postgresql
python examples/orm/verify.py --target native --provider postgresql
```

CI runs these same six combinations, with verified TLS for PostgreSQL. Do not supply an active application's database for testing.
