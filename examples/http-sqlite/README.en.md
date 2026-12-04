<a id="http-और-sqlite-का-साझा-उदाहरण-http--sqlite"></a>

# Combined HTTP and SQLite example

[हिन्दी संस्करण](README.md)

`main.bhash` reads JSON articles over HTTP, updates a local SQLite store using parameterized SQL and a transaction, then displays an SQL query result. With `--offline=true`, it reads the same store without making an HTTP request.

The [reference tutorial](../../tutorial/http-sqlite/README.en.md) contains the full explanation, commands for all three targets, expected results, and rollback experiment. Use Bhash 0.11.0 or a newer compiler. SQLite is unavailable in Playground/browser environments.

From the repository root, run the fixture in one terminal:

```sh
python -m http.server 8080 --bind 127.0.0.1 --directory examples/http-sqlite
```

In a second terminal:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/http-sqlite/main.bhash --target jvm -o target/http-sqlite/cache.jar
java -jar target/http-sqlite/cache.jar
java -jar target/http-sqlite/cache.jar --offline=true
```

The default database, `article-cache.db`, is created in the current working directory. This example changes stored data: every successful import replaces the old rows in `cached_posts`. Use a separate file rather than an existing application database.
