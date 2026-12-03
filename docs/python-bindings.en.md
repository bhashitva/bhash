# Declarative Python bindings and object handles

[हिन्दी](python-bindings.md) · [Python setup](python-interop.en.md)

`पाइथनबंधन.घोषितकरो` reads a JSON declaration and returns a typed Bhash
binding value. Keep the declaration in Bhash source or read it from a file.
Declaring a binding checks its shape and does not start Python.
Use declarations from trusted sources. The declaration selects which Python
function runs with your account's permissions.

```json
{"module":"operator","function":"getitem","parameters":["handle","json"],"result":"json"}
```

The four fields are required. `module` is a dotted Python module name and
`function` is a function name. Each positional parameter is `json` or
`handle`. The result is `json`, `number` or `handle`. Pass JSON values in
one JSON array string and handles in a separate Bhash `सूची<पाइथनवस्तु>`.
The binding consumes the next value from the appropriate input for each
parameter. Choose the entry point that matches the declared result.

| Bhash entry point | Result |
| --- | --- |
| `पाइथनबंधन.वस्तुपाओ` | Opaque `पाइथनवस्तु` |
| `पाइथनबंधन.दशमलवपाओ` | Finite `दशमलव` |
| `पाइथनबंधन.पाठपाओ` | JSON `पाठ` |

The [standard-library example](../src/test/resources/python/bindings.bhash)
creates a Python list, uses it in two calls, and releases it with
`पाइथनवस्तु.बंदकरो`. Use `अंततः` when cleanup must happen on errors.
Closing is idempotent and invalidates every alias of the handle. The JVM
program's shutdown hook closes the worker and frees its remaining objects.

The [timeout example](../src/test/resources/python/timeout.bhash) shows that a
timeout closes the worker and invalidates the session's handles. Bhash reports
errors as exceptions. Restart the program to create a fresh session. The JVM
system property `bhash.python.timeoutMillis` sets the positive per-call timeout
in milliseconds and defaults to 30000.

These bindings run on the local JVM with an explicitly configured, trusted
CPython interpreter. The worker has the local account's permissions.
