# SQLite examples

[हिन्दी संस्करण](README-hi.md)

`values.bhash` covers all bind/read methods, NULL, empty blobs, metadata, reset and close.
`transactions.bhash` demonstrates commit, rollback, scope cleanup and exception cleanup.
`offline.test.bhash` runs with `bhash test examples/sqlite --target jvm|clr|native`.
The examples use independent in-memory databases and need no network or pre-existing data.
See [Hindi tutorial](../../tutorial/sqlite/README.en.md) and [contract](../../docs/sqlite.md).

For fetching JSON over HTTP, saving it in SQLite, reading offline, and observing rollback, see the [combined HTTP + SQLite example](../http-sqlite/README.en.md).
