<a id="http-से-sqlite-संग्रह-तक-http--sqlite"></a>

# From HTTP to a SQLite cache

[हिन्दी संस्करण](README.md)

Fetch a JSON article list over HTTP, save it in a SQLite file and read it through SQL. Subsequent runs can read saved articles offline. The complete runnable program is [`examples/http-sqlite/main.bhash`](../../examples/http-sqlite/main.bhash); this tutorial explains its steps and decisions.

Use Bhash compiler/VS Code extension 0.11.0 or later, JDK 17+ for JVM, .NET 10 for CLR and a supported managed/system native toolchain. SQLite needs no separate installation. Identical source runs on JVM, CLR and native Linux/WSL, Windows x64 and macOS ARM64. SQLite is unavailable in Playground/browser. Run all commands from the repository root.

<a id="पहले-स्थानीय-api-चलाएँ-local-http-fixture"></a>

## Start a local API first

[`posts.json`](../../examples/http-sqlite/posts.json) contains two articles with **text** `id` and `title`. IDs deliberately use JSON strings, avoiding number-to-integer conversion. One title has Hindi/emoji; the other apostrophe/SQL-like text.

In the first terminal, use Python 3 to serve only loopback:

```sh
python -m http.server 8080 --bind 127.0.0.1 --directory examples/http-sqlite
```

The list is now at `http://127.0.0.1:8080/posts.json`; no public API, API key or external internet is needed. If port 8080 is occupied, choose another and give the application its matching `--url=...`.

<a id="तीन-targets-पर-चलाना-build-and-run"></a>

## Build and run on three targets

In a second terminal, build the compiler JAR if needed, then JVM output:

```sh
mvn package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/http-sqlite/main.bhash --target jvm -o target/http-sqlite/cache.jar
java -jar target/http-sqlite/cache.jar --db=article-cache.db
```

Build/run the same source for .NET/CLR:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/http-sqlite/main.bhash --target clr -o target/http-sqlite/clr
dotnet target/http-sqlite/clr/BhashProgram.dll --db=article-cache.db
```

Native Linux/WSL/macOS:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/http-sqlite/main.bhash --target native -o target/http-sqlite/cache
./target/http-sqlite/cache --db=article-cache.db
```

Windows PowerShell native outputs need `.exe`:

```powershell
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/http-sqlite/main.bhash --target native -o target/http-sqlite/cache.exe
& .\target\http-sqlite\cache.exe --db=article-cache.db
```

All three targets produce identical results. `id` retains JSON text; counts print as Bhash Devanagari numbers:

```text
सहेजी गई पंक्तियाँ: २
1 | नमस्ते, भारत😀
2 | O'Brien; DROP TABLE cached_posts; --
कुल पंक्तियाँ: २
```

`विन्यास.तर्क()` reads command-line arguments. Defaults are the local fixture URL and `article-cache.db`; relative database paths resolve from the application's working directory. `--url=https://...` can select another compatible HTTP/HTTPS API with the same JSON schema. `--db=...` and `--offline=true` are arguments of the **built application**; this tutorial does not claim they are compiler `run` arguments.

On some Windows Java 17 installations, direct non-ASCII application arguments can be changed by the Java launcher. Use an ASCII filename such as default `article-cache.db` here. This does not limit Hindi/emoji **data** in HTTP/JSON/databases, checked identically on all targets.

In VS Code, keep Python serving, open `main.bhash` and select JVM/CLR/Native with **Bhash: Run Project or File**. The default URL requires no launch arguments. Use the executable commands above for offline/custom-path experiments.

<a id="हर-चरण-क्या-करता-है-walkthrough"></a>

## Walkthrough

`लाओ` creates `एचटीटीपीअनुरोध("GET", पता)`, sets a five-second timeout and calls `एचटीटीपी.भेजो`. HTTP 404/500 are not automatic exceptions, so it checks `उत्तर.स्थिति() == २००`. `पाठ्यांश()` decodes strict UTF-8; `जेसन.पढ़ो` parses JSON. Non-list roots throw explicitly. Network/JSON parsing finish **before** the transaction starts.

`CREATE TABLE IF NOT EXISTS` creates only example table `cached_posts`. `id` is its primary key; duplicate IDs fail import. Successful imports replace the whole snapshot: delete old articles, insert the new list. Use a separate practice database, not live application data.

`INSERT INTO cached_posts(id, title) VALUES (?, ?)` keeps SQL structure fixed. `पाठरखो(१, ...)`/`पाठरखो(२, ...)` bind values rather than concatenating API text into SQL. Apostrophes or `DROP TABLE` titles stay data. Binding indices start at **१**, query columns at **०**. After each row, `रीसेट()` and `बंधनमिटाओ()` prepare for the next. Parameters bind values; table/column identifiers remain fixed.

Inside `सहेजो`, `ड.लेनदेन()` makes snapshot deletion/all new inserts one unit. Each article must be a map with text `id`/`title`. `ल.सहेजो()` commits only after the complete loop succeeds. A bad second row or duplicate key also prevents the first new row persisting. Empty list `[]` is a valid **empty snapshot**, clearing the old cache.

`संसाधन` calls `बंदकरो()` on statements, transactions and connections, including exceptions. Leaving before commit rolls back. The `पकड़ो` block can therefore display old data through the same open connection. `फेंको ग` then propagates the original error: the application exits unsuccessfully and closes the connection. `एचटीटीपीउत्तर` is already buffered and needs no separate close.

`दिखाओ` executes `SELECT ... ORDER BY id`. `अगला()` returns `सत्य` per row; `पाठलो(०)`/`पाठलो(१)` read SQLite TEXT. Scope closes the statement afterward. SQL `ORDER BY`, not HTTP-list order, determines ordering.

<a id="सर्वर-बंद-करके-पढ़ें-offline-cache"></a>

## Read after stopping the server

Complete one successful online run, then press Ctrl+C in the server terminal:

```sh
java -jar target/http-sqlite/cache.jar --db=article-cache.db --offline=true
dotnet target/http-sqlite/clr/BhashProgram.dll --db=article-cache.db --offline=true
```

Native takes the same `--db=article-cache.db --offline=true`. No HTTP request occurs; output contains only articles and `कुल पंक्तियाँ: २`, not `सहेजी गई पंक्तियाँ`. If the database did not exist, the example creates an empty table and reports `कुल पंक्तियाँ: ०`.

<a id="विफल-import-देखें-rollback-experiment"></a>

## Observe a failed import

In a fixture copy, set the second `id` to `"1"` too and restart the server. Use a database from a successful import. The next online run fails on the duplicate key. The catch block prints `पिछला संग्रह:` and both old articles; then stderr gets the exception/stack trace and exit status fails. Making `title` numeric also rolls back everything. Restore the original fixture afterward.

Try 404 with `--url=http://127.0.0.1:8080/missing.json`. Old articles still appear and import fails. Invalid JSON or root `{}` never starts a transaction. Timeout/connection/TLS failures are not successful imports. Offline mode skips every HTTP attempt.

<a id="स्वचालित-सत्यापन-validation"></a>

## Automated validation

`HttpSqliteExampleFixture` uses loopback rather than public services and compiles/runs **this unchanged main.bhash**. It checks Hindi/emoji/SQL-like text, reimport, offline reads, duplicate keys, mid-list wrong types, HTTP 500, malformed JSON, wrong roots and successful snapshot replacement. Reading old data through the same connection in failure handlers proves rollback. Offline tests also run with the server stopped.

```sh
mvn "-Dtest=JvmSqliteTest#combinedHttpSqliteExampleCachesAndRollsBack,ClrSqliteTest#combinedHttpSqliteExampleCachesAndRollsBack" test
mvn "-Dtest=NativeBackendTest#nativeSqliteHttpExampleCachesAndRollsBackWithForcedGc" test
```

Native tests force GC and check zero live Bhash heap objects after successful and failed processes. Native CI applies platform sanitizer policy. HTTP fixtures/child processes close after every test; databases live in JUnit temporary directories.

See [HTTP](../networking/README.en.md), [SQLite](../sqlite/README.en.md) and [resources/configuration](../application-foundations/README.en.md) for full APIs. This is a small synchronous client/cache example, not background refresh, ORM, migrations or browser SQLite.
