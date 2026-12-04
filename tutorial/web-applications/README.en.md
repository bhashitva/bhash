<a id="वेब-सर्वर-और-कार्य-सूची-अनुप्रयोग-web-server-and-task-board"></a>

# Web server and task board

[हिन्दी संस्करण](README.md)

In this exercise we build a complete small Bhash application. The browser displays the page, Bhash's HTTP server handles requests, and SQLite stores tasks in a file. Tasks survive stopping and restarting the application.

[Full source and run instructions](../../examples/web-tasks/README.md) · [Server behavior and limits](../../docs/web-applications.md)

<a id="१-व्यवस्था-समझें-architecture"></a>

## 1. Architecture

Browser → HTTP request → Bhash server → routing → handler → SQLite → JSON response.

Each component has a separate responsibility:

- **Server:** listens on a port, reads requests and sends responses.
- **Router:** selects a handler from the method and path.
- **Request handler:** implements application operations; here, adding, reading, updating and deleting tasks.
- **Database:** persists data. The browser relies on the server's SQLite file rather than local memory.

This first version runs one Bhash handler at a time, keeping native GC and SQLite resource lifetimes explicit. It is a foundation for practice and small applications; long CPU work or many parallel requests still need another arrangement.

<a id="२-तैयारी-करें-prerequisites"></a>

## 2. Prerequisites

Build a new compiler containing this feature:

```sh
mvn clean package -DskipTests
```

The compiler requires Java 17 or newer. JVM applications require Java, CLR applications .NET 10, and native builds a supported native toolchain. A machine running the native executable needs no Java, .NET, LLVM or C compiler. The VS Code extension gets the feature after its next compiler-bundled release. Playground/browser WASM cannot run a listening HTTP server.

Source is `examples/web-tasks/src/main.bhash`, browser page `index.html`, route tests `tests/routes.test.bhash`, and deployment examples `deploy/`. `sources=src` in `bhash.project` separates application and tests.

<a id="३-पहला-निर्माण-और-प्रारंभ-build-and-run"></a>

## 3. Build and run

From the repository root:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/web-tasks --target jvm -o examples/web-tasks/tasks.jar
cd examples/web-tasks
java -jar tasks.jar
```

Open <http://127.0.0.1:8080/>. The terminal reports `READY 8080`. Enter a task and press **जोड़ें** (Add); check it to complete it or press **हटाएँ** (Delete). `tasks.db` is created in this folder. Stop with Ctrl+C and restart; remaining tasks reappear.

Alternative builds, from the repository root:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/web-tasks --target clr -o examples/web-tasks/tasks-clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/web-tasks --target native -o examples/web-tasks/web-tasks
```

Then run `dotnet tasks-clr/BhashProgram.dll` or `./web-tasks` in `examples/web-tasks`. On Windows name the native file `web-tasks.exe` and run `./web-tasks.exe`. `--page=/पूरा/पथ/index.html` allows another working directory. Direct Windows Java 17 command-line arguments may affect Hindi file paths; use simple ASCII paths. Hindi/emoji HTTP and database values use UTF-8.

<a id="४-चालक-बनाएँ-request-handler"></a>

## 4. Request handler

`वेबचालक` is an interface requiring only one function:

```bhash
आयात मानक.वेब;
आयात मानक.वेबचालक;
आयात मानक.वेबअनुरोध;
आयात मानक.वेबउत्तर;

वर्ग अभिवादन पालन वेबचालक {
    सार्वजनिक फलन संभालो(अनुरोध: वेबअनुरोध) -> वेबउत्तर {
        लौटाओ वेब.पाठउत्तर(२००, "नमस्ते!");
    }
}
```

`वेबअनुरोध` supplies input and `वेबउत्तर` the result. The handler is an ordinary Bhash class; no lambda or another runtime's callback is required. `वेब.पाठउत्तर`, `वेब.एचटीएमएल` and `वेब.जेसन` construct suitable Content-Type and UTF-8 content. Use `नया वेबउत्तर(२००, बफ़र)` for binary output. `उत्तर.शीर्षरखो("X-Example", "value")` sets an extra header; the server determines framing headers.

<a id="५-मार्ग-जोड़ें-routing"></a>

## 5. Routing

In the main application:

```bhash
स्थिर अनुप्रयोग: वेबअनुप्रयोग = नया वेबअनुप्रयोग();
अनुप्रयोग.जोड़ो("GET", "/api/tasks", चालक);
अनुप्रयोग.जोड़ो("POST", "/api/tasks", चालक);
अनुप्रयोग.जोड़ो("GET", "/api/tasks/:id", चालक);
```

`:id` captures one path segment. `/api/tasks/one` gives `one` in `अनुरोध.पथमान["id"]`. Both method and path matter: wrong method at a matching path yields 405; unknown path yields 404. HEAD can use the GET handler, but the server sends no body. Routes are checked in registration order; place specific static routes before general `:id` routes.

For **query parameters**, `अनुरोध.प्रश्नमान("q")` returns a list. `?q=one&q=two` preserves both values. Query `+` becomes space; path `+` stays literal. Percent encoding is decoded once. Invalid UTF-8, control characters and encoded path separators are rejected.

<a id="६-json-पढ़ें-और-जाँचें-json-and-validation"></a>

## 6. JSON and validation

The browser POSTs `{ "id": "one", "title": "पहला कार्य" }`. `अनुरोध.जेसनलो()` checks Content-Type, then parses JSON. Malformed JSON returns 400; unsuitable Content-Type returns 415.

The demo's `वस्तुलो` checks for a root JSON object. `पाठलो` validates required text fields, emptiness and length. PUT requires a genuinely Boolean `done`. These are application rules; the framework does not infer them. Invalid fields cause the handler to throw `नया वेबत्रुटि(४२२, "...")`.

**Error responses** carry generic messages and status. Internal exception messages, SQL and file paths are never sent to users. Expected `वेबत्रुटि` and unexpected 500 failures have consistent treatment. Production can implement safe field-specific validation responses in a separate handler.

<a id="७-sqlite-में-सहेजें-parameterized-sql"></a>

## 7. Parameterized SQL

Startup creates the `tasks` table. Each row has text `id`, text `title` and 0/1 `done`. Consider this INSERT:

```bhash
संसाधन (क: कथन = डाटा.तैयार("INSERT INTO tasks(id,title,done) VALUES (?,?,0)")) {
    क.पाठरखो(१, पहचान);
    क.पाठरखो(२, शीर्षक);
    क.चलाओ();
}
```

Binding values separately to `?` is **parameterized SQL**. A title containing `'` or SQL-like text remains data. Never build queries by concatenating user values into SQL strings.

A **transaction** combines related changes into one unit. The demo checks duplicate IDs before INSERT within the same transaction. `ल.सहेजो()` commits on success. Exceptions cause rollback when the scope closes. PUT and DELETE also use transactions.

Use `संसाधन (...)` for **resource cleanup**. Statements close after each request; the database connection lives for the whole server. GC manages memory, but scopes specify when files/sockets close. Native unwinding also removes GC roots and resources in the correct order.

<a id="८-browser-का-काम-समझें-browser-ui"></a>

## 8. Browser UI

Page JavaScript calls the JSON API with `fetch`; the Bhash server executes business logic and SQL. The browser creates a new UUID when adding a task. Checkbox changes send PUT; deletion sends DELETE. The list displays the first 100 tasks. This is deliberately a small single-user demo without pagination or multi-user login.

Task titles go into DOM `textContent`; user text is never executed as HTML. The page fetches no external scripts/CDNs. Static serving exposes only `/` with the fixed `index.html` read at startup; no URL-to-filesystem-path facility is added.

<a id="९-api-अलग-से-चलाकर-देखें-api-requests"></a>

## 9. API requests

In another terminal:

```sh
curl http://127.0.0.1:8080/health
curl -X POST http://127.0.0.1:8080/api/tasks -H 'Content-Type: application/json' -d '{"id":"one","title":"पहला कार्य"}'
curl http://127.0.0.1:8080/api/tasks/one
curl -X PUT http://127.0.0.1:8080/api/tasks/one -H 'Content-Type: application/json' -d '{"title":"पहला कार्य","done":true}'
curl -X DELETE http://127.0.0.1:8080/api/tasks/one
```

These are POSIX shell examples. On Windows PowerShell use `curl.exe` and its shell quoting rules; a UTF-8 file supplied as `--data-binary @request.json` is convenient for Hindi bodies. Expected status: create 201, successful PUT/DELETE 204, duplicate ID 409, missing task 404.

<a id="१०-परीक्षण-करें-testing"></a>

## 10. Testing

From the repository root, without opening a port:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/web-tasks/tests --target jvm
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/web-tasks/tests --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/web-tasks/tests --target native
```

The example test constructs request objects and passes them directly to the router, making handler/routing tests fast and deterministic. Repository JUnit integration tests run real generated servers to check HTTP, JSON, bad framing, timeouts, requests after exceptions, SQLite persistence and native forced GC.

```sh
mvn '-Dtest=WebCoreTest,JvmWebTest,ClrWebTest' test
mvn '-Dtest=NativeBackendTest#nativeWeb*' test
```

Automation uses `--port=0` and `--requests=N` for an independent port and bounded request count. Keep `--requests=0` for ordinary operation.

<a id="११-प्रकाशित-करें-deployment"></a>

## 11. Deployment

First build the native executable for the target OS/architecture. Use existing `native package` to bundle with runtime compatibility checks:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar native package examples/web-tasks -o tasks-release.tar.gz --name web-tasks --version 1.0.0 --max-glibc 2.35
```

Extract the executable into `/opt/bhash-tasks` alongside `index.html`. Provide a separate writable `/var/lib/bhash-tasks` for SQLite. The compiler's native deployment documentation covers builds/runtime compatibility; copying a binary built with newer glibc cannot make it run on older Linux.

`deploy/bhash-tasks.service` is a systemd example: separate user/database directory and time for SIGTERM cleanup. `deploy/Caddyfile` demonstrates your domain, HTTPS and authentication. Fill in a real password hash and your domain. Keep Bhash's default `127.0.0.1` binding; the proxy handles TLS/external access. Templates are not installed or deployed automatically.

For containers, put the Linux executable `web-tasks` and `index.html` beside the supplied Dockerfile. It expects Ubuntu 22.04 / glibc 2.35-compatible output. Mount a persistent `/data` volume and publish the port on host loopback, behind the same authenticated HTTPS proxy.

**Shutdown:** Ctrl+C or POSIX SIGTERM sets a stop flag. After the active request completes, acceptance stops and resource scopes close. User handlers are not aborted arbitrarily. Force-kill cannot run cleanup; give supervisors sufficient grace periods.

<a id="१२-वर्तमान-सीमाएँ-याद-रखें-limits"></a>

## 12. Limits

Body limit is 1 MiB, at most 64 request headers, with a total accepted-connection socket deadline of 10 seconds. One handler runs at a time; requested listen backlog is 16, with actual queuing controlled by the OS. Very slow clients close after timeout. A response is not guaranteed after the deadline. Every response closes its connection. Chunked request bodies, WebSocket, HTTP/2, streaming and direct Bhash-server TLS are outside this milestone. Proxies should buffer request bodies and forward Content-Length. Browser WASM cannot listen. Authentication/session libraries were added separately later; see the [authentication tutorial](../authentication/README.en.md).

This runnable foundation combines development, direct routing tests, HTTP integration, persistent data and native distribution. Read `मुख्य` first, then `कार्यचालक.संभालो`, then `index.html`.
