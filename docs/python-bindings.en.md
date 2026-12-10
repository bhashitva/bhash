# Declarative Python bindings and object handles

[हिन्दी](python-bindings.md) · [Python setup](python-interop.en.md)

Bindings also run in browser/Pyodide programs; see [browser execution](python-wrappers.en.md#browser-execution).

For typed calls without handwritten JSON and handle lists, use
[generated wrappers](python-wrappers.en.md). They compile as ordinary Bhash
source and use the binding protocol described here.

`पाइथनबंधन.घोषितकरो` reads a JSON declaration and returns a typed Bhash
binding value. Keep the declaration in Bhash source or read it from a file.
Declaring a binding checks its shape. JVM, CLR and native executables validate the declaration
in the Bhash runtime without starting CPython. A worker starts on the first invocation.
Use declarations from trusted sources. The declaration selects which Python
function runs with your account's permissions.

```json
{"module":"operator","function":"getitem","parameters":["handle","json"],"result":"json"}
```

These four fields describe a module function call; existing declarations keep
working. `module` is a dotted Python module name and `function` is a function
name. Scalar/object parameters use `json` or `handle`; their results use `json`,
`number` or `handle`. Array kinds are described below. Pass JSON values in
one JSON array string and handles in a separate Bhash `सूची<पाइथनवस्तु>`.
The binding consumes the next value from the appropriate input for each
parameter. Choose the entry point that matches the declared result.

| Bhash entry point | Result |
| --- | --- |
| `पाइथनबंधन.वस्तुपाओ` | Opaque `पाइथनवस्तु` |
| `पाइथनबंधन.दशमलवपाओ` | Finite `दशमलव` |
| `पाइथनबंधन.पाठपाओ` | JSON `पाठ` |
| `पाइथनबंधन.पूर्णांकसरणीपाओ` | Copying 1D int64 `पूर्णांक[]` |
| `पाइथनबंधन.दशमलवसरणीपाओ` | Copying 1D finite float64 `दशमलव[]` |

Bhash 0.32.0 adds `int64_array` and `float64_array` parameter/result
kinds. Bindings with array parameters use a fourth argument,
`सूची<सर्ववस्तु>`, containing the typed Bhash arrays in declaration order.
The JSON-value and handle lists remain separate. The three existing call methods
have corresponding four-argument overloads for array inputs; the two array-result
methods always take four arguments. No JSON serialization of array elements occurs.

Desktop control frames remain JSON lines bounded to 1 MiB. A `binary` byte count
announces raw bytes immediately after that line, bounded to 8 MiB in each direction
per call. Array argument items have an `array` descriptor with exactly `dtype`
(`int64` or `float64`), element `length` and byte `offset`. Eight-byte-aligned,
contiguous, disjoint ranges must cover the input payload exactly. Results have
a `value` descriptor containing dtype and length, plus the outer `binary` count.
All array bytes are little-endian, with no element conversion to JSON numbers.
Zero-length arrays remain typed. Browser CLR/Pyodide uses synchronous byte-span
MemoryViews for the equivalent bounded payload, not base64 or numeric JSON arrays.
See [typed NumPy array setup, contracts and tests](python-wrappers.en.md#typed-numpy-arrays).

Bhash 0.32.0 also adds `int64_matrix` and `float64_matrix` parameter/result kinds.
Use `पाइथनबंधन.पूर्णांकआव्यूहपाओ` / `पाइथनबंधन.दशमलवआव्यूहपाओ` to return
`पूर्णांक[][]` / `दशमलव[][]`; both take the same four arguments. Matrices share
the numeric-array input list and aggregate 8 MiB budget with 1D arrays. A matrix
descriptor uses `shape: [rows, columns]` instead of `length`, with exactly
`dtype`, `shape`, `offset` on input and `dtype`, `shape` on output. Each dimension
and their product are bounded to 1,048,576. `[0,0]` and `[N,0]` are supported;
`[0,N]` for N > 0 is rejected. Shape metadata counts toward the JSON frame limit.
Bytes are row-major, little-endian, without strides on the wire. See the
[matrix guide and example](python-wrappers.en.md#typed-numpy-matrices).

Generated wrappers can add optional `resultShape` metadata for `result: "json"`.
It is a slash-separated chain of one to six steps, `list`, `map` or `nullable`;
for example `list/map` checks a sequence of dictionaries before JSON encoding.
`list` accepts Python lists and tuples; `map` requires dictionaries whose keys
are already text, preventing JSON's numeric-key coercion. Each level checks all
items or dictionary values. Leaf scalar checks belong to the generated wrapper.
Omitting this field preserves the existing JSON behavior.

Bhash 0.32.0 adds `nullable`: `None` stops validation
at that step, while a non-null value must satisfy the remaining steps.
For example, `list/nullable/map` accepts null list elements and otherwise checks
text-keyed dictionaries. A nullable outer container is different from nullable
elements. See [nullable wrappers and defaults](python-wrappers.en.md#nullable-values-and-python-defaults).

<a id="keywords-and-objects"></a>

Bhash 0.32.0 also permits a JSON-encoded structured shape string beginning with
`{`, for example `{"record":{"count":"integer","label":"text"}}`. Leaves are
`text`, `integer`, `number`, `boolean` or `json`; one-key `list`, `map` and
`nullable` objects wrap another shape, and `record` maps Python field identifiers
to shapes. These shapes check scalar values in the worker and convert nested
dictionary/dataclass instances into dictionaries before serialization. Missing
and extra record fields are errors. Limits are 16 KiB of UTF-8 metadata, six
nesting levels, 512 expanded nodes and 1–32 fields per record. JVM, CLR and
browser adapters validate the schema before sending it. Existing slash-separated
shapes and declarations without metadata retain their behavior. See
[named record wrappers](python-wrappers.en.md#named-records).

Structured shapes also accept `{"tuple":[T1,T2]}` for fixed-position tuples,
`{"namedtuple":{"module":"urllib.parse","class":"ParseResult","fields":{...}}}`
for a named-tuple class and `{"enum":{"module":"http","class":"HTTPStatus","members":["OK"]}}`
for explicitly mapped canonical enum names. Tuple results become JSON arrays,
named-tuple results become dictionaries, and enum results become member-name
strings. Actual classes, arity, field names and members are checked in Python;
the generated wrappers reconstruct the corresponding Bhash records/enums.

Optional `argumentShapes` is a string containing a JSON array with one element
per declared parameter, including the receiver and keyword parameters. A null
element keeps the previous conversion; a non-null shape requires a `json`
parameter. The metadata is limited to 16 KiB UTF-8. Each shape has the same
depth/node/field limits as result shapes. The managed adapters attach shapes to
individual positional/keyword JSON values, and the worker reconstructs tuples,
named tuples and enums recursively before invoking the operation. Handles and
binary arrays cannot have shapes. Generated optional overloads truncate both
parameter and shape arrays. Existing bindings without this field are unchanged.
See [typed tuples and enums](python-wrappers.en.md#typed-tuples-and-enums).

## Keyword arguments and object operations

An optional `operation` selects the operation below. Its default is `call`.
`function` names a single Python function, class, method or attribute, depending
on that operation. Names use ASCII letters, digits and underscores, starting
with a letter or underscore. Only `module` may contain dots. These names are
looked up directly; they are not Python expressions.

| Operation | Declaration contract |
| --- | --- |
| `call` | Requires `module`; calls the module's named callable |
| `construct` | Requires `module` and `result: "handle"`; instantiates a Python class |
| `method` | Omits `module`; the first parameter must be positional `handle`, the receiver |
| `getattr` | Omits `module`; exactly one positional `handle`, the receiver; reads an attribute or property |
| `setattr` | Omits `module`; positional receiver `handle` followed by `json` or `handle`; `result` must be `json` |

All declarations require `function`, `parameters` and `result`. Unknown fields,
duplicate fields, unknown operations and incompatible contracts are rejected
when declared, without starting Python. `construct` checks that the target is a
class when invoked; use `call` with a handle result for factory functions.

In `parameters`, use `{"name":"reverse","type":"json"}` instead of a string
to declare a keyword argument. The type can be `json` or `handle`. Put every
positional parameter before keyword parameters, and give each keyword a unique
name. Every declared parameter needs a value. To use a Python default, leave
that parameter out of the declaration.

```json
{"operation":"method","function":"sort","parameters":["handle",{"name":"key","type":"handle"},{"name":"reverse","type":"json"}],"result":"json"}
```

The existing entry points still take a JSON array string and a handle list.
Walk the declaration from left to right: each `json` consumes the next JSON-array
value, and each `handle` consumes the next handle. Keyword names come from the
declaration, not an extra JSON object. For this `sort` declaration, pass `[true]`
as the JSON text and `[listHandle, keyHandle]` as the handles. This calls
`listHandle.sort(key=keyHandle, reverse=True)`; the receiver is not passed again
as a Python argument. Missing or extra inputs are rejected.

```json
{"operation":"construct","module":"types","function":"SimpleNamespace","parameters":[{"name":"label","type":"json"}],"result":"handle"}
```

Construct with JSON text `["नमस्ते"]` and an empty handle list. To read and
change the resulting object's `label`, declare:

```json
{"operation":"getattr","function":"label","parameters":["handle"],"result":"json"}
```

```json
{"operation":"setattr","function":"label","parameters":["handle","json"],"result":"json"}
```

Read with JSON text `[]` and the object handle. Write with JSON text `["नया"]`
and the same handle. `setattr` returns JSON text `null`, matching Python's
`None`; method calls that return `None` do too. Use a second handle parameter
to assign a Python object, or a `handle` result to retain a non-JSON attribute.
Attribute access follows Python descriptor/property behavior, so getters and
setters may run Python code. Missing/read-only attributes, non-callable methods,
unsupported keywords, constructor errors and non-JSON results become Bhash
exceptions. Ordinary Python exceptions leave the session usable. Numeric results
must be finite real numbers; booleans are not numeric results.

The [complete object example](../src/test/resources/python/objects.bhash)
combines constructors, keyword values and handles, methods, attribute reads and
writes, and `अंततः` cleanup using only the Python standard library. The
[pandas example](../src/test/resources/python/objects-pandas.bhash) constructs a
`DataFrame`, calls `groupby`, `sum` and `to_dict` with keyword arguments, and
reads `shape`. For pandas, prepare the optional `--excel` environment from the
[Excel guide](python-excel.en.md).

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/objects.bhash --target jvm -o target/python-objects.jar
java -jar target/python-objects.jar
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile src/test/resources/python/objects-pandas.bhash --target jvm -o target/python-objects-pandas.jar
java -jar target/python-objects-pandas.jar
```

The pandas example prints shape `[2,2]`, then regional totals of 20 for `उत्तर`
and 5 for `दक्षिण`. The Python interoperability CI runs these examples on
Windows, Linux and macOS and checks object use across Jupyter cells. Set
`BHASH_TEST_PYTHON` to the interpreter path and `BHASH_TEST_PANDAS=1` to opt into
the pandas test; run `mvn "-Dtest=PythonSessionTest,PythonObjectInteropTest" test`.

## Ownership and limits

The [standard-library example](../src/test/resources/python/bindings.bhash)
creates a Python list, uses it in two calls, and releases it with
`पाइथनवस्तु.बंदकरो`. Use `अंततः` when cleanup must happen on errors.
Closing is idempotent and invalidates every alias of the handle. JVM, CLR and native
application cleanup closes the worker and frees its remaining objects.
Receivers and keyword handles must be live handles from the same session.
`पाइथनवस्तु.बंदकरो` releases a bridge handle; it does not invoke the Python
object's `close` method. For an object that owns external resources, call its
Python cleanup method first, then release the handle in `अंततः`.
Each newly returned handle has independent ownership, even when Python returns
the same underlying object; close each one. Worker temporaries do not keep a
receiver alive after the request; returned Python objects may themselves retain
references, such as a bound method retaining its receiver. The existing 1 MiB frame, 1024-handle and
request-timeout limits also apply to the new operations. A handle-producing
operation is rejected before invocation if the handle table is full.

Bindings and handles can be reused across cells of the same Bhash Jupyter
kernel. Releasing a handle invalidates its aliases; restarting the kernel ends
the session and requires recreating objects. After an early cell error, restart
the kernel if the handles needed for cleanup were not all created.

The [timeout example](../src/test/resources/python/timeout.bhash) shows that a
timeout closes the worker and invalidates the session's handles. Bhash reports
errors as exceptions. Restart the program to create a fresh session. The JVM
system property `bhash.python.timeoutMillis` sets the positive per-call timeout
in milliseconds and defaults to 30000.
CLR and native use `BHASH_PYTHON_TIMEOUT_MS` with the same default. See
[CLR deployment and lifecycle](python-wrappers.en.md#clr-execution).

These bindings run on local JVM, CLR and native executables with an explicitly configured, trusted
CPython interpreter. The worker has the local account's permissions.
