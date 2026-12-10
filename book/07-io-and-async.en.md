<a id="७-नेटवर्क-डेटाबेस-और-असमकालिक-काम-io-and-async"></a>

# 7. Networking, databases, and asynchronous work

[हिन्दी संस्करण](07-io-and-async.md)

[← Previous chapter](06-projects-and-testing.en.md) · [Contents](README.en.md) · [Next chapter →](08-build-an-application.en.md)

Suppose the task list comes from another service and must remain readable without internet access next time. Fetch data over HTTP, check the JSON types, and save only accepted tasks to the database. Keep networking, validation, and persistence separate. Then you can still read existing local data if the online operation fails.

<a id="http-और-sql-http-and-database-access"></a>

## HTTP and SQL

In the [HTTP tutorial](../tutorial/networking/README.en.md), inspect the request method, status, headers, and body. A successful `200` does not mean the JSON matches your record's shape. Check both status and content.

Run the [HTTP and SQLite example](../examples/http-sqlite/README.en.md) in local-file mode first. Its [tutorial](../tutorial/http-sqlite/README.en.md) also shows online mode. Put `?` placeholders in SQL and bind values separately. This keeps a title as data even when it contains quotation marks. Group changes that must be saved together in a transaction. Call `सहेजो()` on success. Closing before committing rolls changes back. The [SQLite tutorial](../tutorial/sqlite/README.en.md) has separate examples of parameters, types, and rollback.

When adding a priority column to a table, existing tasks must survive. Number migrations, and add a new change rather than editing an already applied one. The [shared providers and migrations tutorial](../tutorial/database-providers/README.en.md) demonstrates this with SQLite and PostgreSQL. Use tests to establish whether SQL and types behave the same on another provider.

SQL Server on JVM needs Microsoft's JDBC driver and a connection string. The [SQL Server exercise](../tutorial/database-providers/sqlserver.en.md) shows parameterized queries, transactions, and reading a student's grade level through the ORM.

MySQL also uses the [shared provider contract](../tutorial/database-providers/mysql.en.md). Driver/runtime requirements differ by target; a compiler JAR alone does not supply every database service or client runtime.

For streaming servers and bidirectional messages, continue with [async HTTP](../docs/async-http-server.en.md), [WebSocket](../docs/websocket.en.md) and [HTTP/2](../deploy/http2-websocket/README.en.md). These server examples need a desktop target; browser code acts as a client. Check target and protocol limitations before choosing a deployment.

<a id="प्रतीक्षा-के-दौरान-दूसरे-काम-tasks-and-cancellation"></a>

## Other work while waiting

Calling an `असमकालिक फलन` returns `कार्यफल<T>`. Applying `प्रतीक्षा` yields its result or original exception and gives other ready tasks a chance to run. Start with `मानक.कार्य.विलंब`. Run the [task result example](../tutorial/async/tasks.bhash) and use the [async tutorial](../tutorial/async/README.en.md) to understand timeouts, cancellation, and `असमकालिक संसाधन`.

Putting a synchronous HTTP or SQL call inside an async function does not automatically make the call asynchronous. Choose the designated async methods in the [asynchronous HTTP and database tutorial](../tutorial/async-io/README.en.md). Cancellation is cooperative. It does not undo work already performed on a remote server. Transactions and cleanup scopes are still needed for incomplete local changes.

**Try it yourself.** Run the [asynchronous SQLite example](../tutorial/async-io/sqlite.bhash) on a desktop target. Then add a timeout and test the success and cancellation paths. Practice time delays in the browser. See the [target contract](../docs/async-io.md) for desktop database and network adapter limitations.
