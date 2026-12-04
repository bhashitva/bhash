<a id="असमकालिक-http-और-डेटाबेस-asynchronous-http-and-database-io"></a>

# Asynchronous HTTP and database I/O

[हिन्दी संस्करण](README.md)

Async tasks help when other work can advance while awaiting a response. Merely declaring an `असमकालिक` function is insufficient: choose the asynchronous network/database adapters below. `प्रतीक्षा` suspends the current task, not the entire dispatcher. Long CPU computations do not automatically become parallel.

<a id="http-अनुरोध-http-request"></a>

## HTTP request

```bhash
आयात मानक.एचटीटीपी;
आयात मानक.एचटीटीपीउत्तर;
असमकालिक फलन मुख्य()->शून्य {
    स्थिर क:कार्यफल<एचटीटीपीउत्तर> = एचटीटीपी.पाओअसमकालिक("https://example.com/");
    स्थिर उत्तर:एचटीटीपीउत्तर=प्रतीक्षा क;
    लिखो(उत्तर.स्थिति());लिखो(उत्तर.पाठ्यांश());
}
```

For request configuration, create `एचटीटीपीअनुरोध` and call `भेजोअसमकालिक(अनुरोध)`. `समयसीमा`, `शीर्ष`, `सामग्री` and `अनुसरणसीमा` follow the old HTTP API rules. The request is copied when called; later mutation of its original buffer does not change the running request. Create two independent tasks first, then await both to let network operations advance together.

For cancellation, pass `चिह्नलो()` from a `निरस्तीकरणस्रोत` as the final argument. After `निरस्तकरो()`, await the task and catch `निरस्तअपवाद`. Cleanup completes after resources close. Changes already reaching a server are not guaranteed to roll back.

<a id="डेटाबेस-संबंध-database-connection"></a>

## Database connection

[`sqlite.bhash`](sqlite.bhash) is a complete runnable example. Run on JVM, CLR or native:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/async-io/sqlite.bhash
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/async-io/sqlite.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/async-io/sqlite.bhash --target native
```

Use `असमकालिक संसाधन` for resource scopes. Opening connections, preparing/executing statements, fetching the first row and closing are all awaitable. Reading values after a row arrives is local work; getters need no `प्रतीक्षा`.

Use `?` in parameterized SQL and bind values with `पूर्णांकरखो`, `पाठरखो`, etc. Do not concatenate user text into SQL. Binding indices start at १; columns at ०. `बाइटरखो` copies buffers. Await `रीसेट()` to reuse a statement; `बंधनमिटाओ()` removes prior bindings.

Transactions save multiple changes together. Report success only after successfully awaiting `सहेजो()`. Leaving scope without commit rolls back on close. Run only one operation at a time per connection; use separate connections for independent work.

For PostgreSQL, fill host, port, database, user, password and CA certificate in `पोस्टग्रेसविन्यास`, then call `प्रतीक्षा असमडेटा.पोस्टग्रेस(विन्यास)`. Statements/transactions then use the same API. Get passwords from environment/secure configuration rather than source. Retain secure TLS `verify-full`. The JVM driver is bundled; CLR/native require libpq 14+ runtime.

Unknown commit outcome differs from ordinary failure. Losing contact after sending commit may produce `लेनदेनपरिणामअज्ञातअपवाद`. Blindly repeating the transaction risks duplicate payments/entries. Check state through a durable identifier on a new connection.

Limits: a result holds at most १,०२४ rows and ८ MiB of logical values. Use SQL pagination for larger results. `स्तंभसंख्या()` and `स्तंभनाम()` become available after loading rows. This is not a streaming cursor. These desktop APIs are unavailable in browser/Playground; expose database access through your authenticated HTTP backend.

Full contract and distribution details: [async-io.md](../../docs/async-io.md).
