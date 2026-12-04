<a id="प्रकारयुक्त-वेब-api-typed-web-api"></a>

# Typed web API

[हिन्दी संस्करण](README.md)

Create tasks from JSON, save them in a database and read them back over HTTP. Incoming JSON first becomes a `नयाकार्य` record; SQL/business rules then use named typed fields such as `नया_कार्य.प्राथमिकता`.

<a id="१-अभिलेख-और-json-record-and-json"></a>

## 1. Record and JSON

The [contract source](../../examples/typed-api/schema.json) uses JSON names `id`, `title`, `priority`, mapped to Bhash `पहचान`, `शीर्षक`, `प्राथमिकता`. Priority is an integer from १ through ५: `2` is accepted, decimal `2.0` rejected. Titles contain १–२०० Unicode characters. Every field is required; extra fields, `null` and wrong types are rejected. Responses also include server-assigned `done`.

First run the server-free example from the repository root using full JDK 17+ and a built compiler JAR. Adjust the JAR path if needed.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/typed-api/model-demo --target jvm
```

`--target clr` needs .NET 10; `--target native` needs your host's [native SDK](../../docs/managed-native-toolchain.en.md). All produce:

```json
{"id":1,"title":"भारत😀","priority":3,"done":false}
```

- **Playground:** paste all of [models.bhash](models.bhash), select **Full program** and run.
- **Jupyter:** run all of [models.bhash](models.bhash) in one new Bhash cell, as a complete program. Use kernel 0.1.4 or later.
- **Browser WebAssembly:** install .NET 10 `wasm-tools`, run the commands below and open the local HTTP page.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/typed-api/model-demo --target wasm-browser -o target/typed-models-web
python -m http.server 8000 --bind 127.0.0.1 --directory target/typed-models-web
```

Use JVM, desktop .NET or native for HTTP/database tests. Browser examples cover only JSON/records because listening sockets/local databases are unavailable there.

<a id="२-sqlite-सेवा-local-api"></a>

## 2. Local SQLite API

[app](../../examples/typed-api/app/bhash.project) directly depends on [service](../../examples/typed-api/service/bhash.project), which imports JSON records from [contract](../../examples/typed-api/contract/bhash.project). Lockfiles are included; retain all three directories' relative positions. In VS Code, open app `src/main.bhash` and select a target through **Bhash: Run Project or File**.

Choose the target's build/run pair below. Windows PowerShell uses `curl.exe` rather than `curl`; Windows native outputs need `.exe` names.

```sh
# JVM
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/typed-api/app --target jvm -o target/tasks-api.jar
java -jar target/tasks-api.jar --db=typed-tasks.db --port=8080

# .NET
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/typed-api/app --target clr -o target/tasks-api-clr
dotnet target/tasks-api-clr/BhashProgram.dll --db=typed-tasks.db --port=8080

# Native Linux / macOS
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/typed-api/app --target native -o target/tasks-api
./target/tasks-api --db=typed-tasks.db --port=8080

# Native Windows
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/typed-api/app --target native -o target/tasks-api.exe
./target/tasks-api.exe --db=typed-tasks.db --port=8080
```

The service prints `READY 8080` and listens only on `127.0.0.1`. Initial migrations create tables; subsequent starts do not reapply them. This unauthenticated service is for local practice only. For public service, add [authentication/sessions](../authentication/README.en.md) and an HTTPS reverse proxy.

In another terminal, inspect OpenAPI and create a task using the [UTF-8 file](task.json):

```json
{"id":1,"title":"भारत😀","priority":3}
```

```sh
curl http://127.0.0.1:8080/openapi.json
curl -i -H "Content-Type: application/json" --data-binary "@tutorial/typed-api/task.json" http://127.0.0.1:8080/api/tasks
curl -i http://127.0.0.1:8080/api/tasks/1
```

The first POST returns `201`; GET returns `200` and the same task. Reposting that ID returns `409`. Send a new ID with `priority` `9`; it returns `422` and saves nothing. Malformed JSON gives `400`; wrong `Content-Type` gives `415`.

<a id="३-एकीकरण-परीक्षण-integration-testing"></a>

## 3. Integration testing

`routes.test` creates the production service's router and passes HTTP request objects directly. Real SQLite, SQL, JSON, migrations and HTTP statuses can therefore be checked without an open port. Every test program starts with a fresh in-memory database. It inserts an old task in the first migration and checks priority `3` after the second.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/typed-api --target jvm
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/typed-api --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/typed-api --target native
```

For socket tests, run `python examples/typed-api/verify.py --target jvm --target clr --target native` with Python 3.10+. It sends four HTTP requests and lets the server shut down normally. Native forces GC on every allocation and checks zero live allocations at the end. Without port-binding permission, use `--routes-only` for router/database tests.

<a id="४-postgresql-और-वितरण-provider-and-packaging"></a>

## 4. PostgreSQL and packaging

Create a PostgreSQL database/role with table-creation permission. Supply `BHASH_PG_DATABASE`, `BHASH_PG_USER`, `BHASH_PG_PASSWORD`; use `BHASH_PG_HOST`/`BHASH_PG_PORT` for nondefault host/port. TLS defaults to `verify-full`; set `BHASH_PG_CA` for a private CA. Keep credentials out of source, lockfiles and command arguments.

Add `--provider=postgresql` to the launch command above. .NET/native also need PostgreSQL `libpq` client libraries. For each target, set `BHASH_TYPED_API_TEST_PROVIDER=postgresql` and run `test` against a separate **empty test database**. Reusing it for another run fails the initial-migration check. See [PostgreSQL provider configuration](../../docs/database-providers.md).

Supply a common `--source-root` to include both source packages in Linux native packaging:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native package examples/typed-api/app --source-root examples/typed-api --name tasks-api --version 1.0.0 -o target/tasks-api-1.0.0.tar.gz
```

On the destination, extract, verify checksum/run `check-host.sh`, then start `run.sh --provider=postgresql`. Provide `libpq` for PostgreSQL. See [native distribution](../../docs/native-releases.en.md) for Windows/macOS.

<a id="५-एक-नया-क्षेत्र-जोड़ें-schema-evolution"></a>

## 5. Add a field

The `priority` evolution is complete in the example. Next add integer `estimate` at the end of `CreateTask` and `Task` `fields` lists:

```json
{"key":"estimate","name":"अनुमान","type":"integer","minimum":0,"maximum":40}
```

1. Preserve old migrations. Add version ३ in [service](../../examples/typed-api/service/src/tasks.bhash) with default `0` for old tasks, for example `ALTER TABLE typed_tasks ADD COLUMN estimate INTEGER NOT NULL DEFAULT 0 CHECK(estimate BETWEEN 0 AND 40)`.
2. Add the field to parameterized `INSERT`/`SELECT` and record construction there, and to request JSON/response records in the [model example](../../examples/typed-api/model-demo/src/main.bhash). Test old-row `0` and `422` for new value `41`.
3. Run `python examples/typed-api/generate.py` to update records, JSON readers/writers, OpenAPI and Playground source together. Also update sample `task.json` and expected output with `estimate`.
4. Regenerate local dependency locks below and repeat tests. `generate.py --check` verifies generated files against the source contract.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/typed-api/service --offline
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/typed-api/app --offline
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/typed-api/routes.test --offline
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar deps lock examples/typed-api/model-demo --offline
```

This initial example has required text, integer and boolean JSON fields. SQL/migrations remain explicit. Add JSON rules, Bhash representation and tests together when adding types.
