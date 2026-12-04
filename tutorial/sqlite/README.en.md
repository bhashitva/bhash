<a id="sqlite-डेटाबेस-sqlite-database"></a>

# SQLite database

[हिन्दी संस्करण](README.md)

Tables help store data for small application files, local lists, school records or desktop tools. This library prepares SQL, binds values separately and reads rows without installing a separate database server. SQL words such as `SELECT`/`INSERT` remain SQLite's English keywords; Bhash APIs use Hindi. SQLite 3.54.1 is available on JVM, .NET CLR and native Linux/Windows x64/macOS ARM64. Opening databases in a browser is unavailable and raises catchable `अपवाद`.

<a id="खोलना-और-संसाधन-सँभालना-open-and-resource-cleanup"></a>

## Open and resource cleanup

`एसक्यूलाइट.खोलो(पथ: पाठ) -> डेटाबेस` opens/creates a local file. `":memory:"` creates a separate temporary database per connection. `नया डेटाबेस(पथ)` is equivalent. `एसक्यूलाइट.संस्करण() -> पाठ` returns `"3.54.1"`. Filenames such as `"विद्यालय.db"` resolve from the process working directory; parents must exist. Initial-version paths reject URI, `file:`, `jdbc:`, NUL, `?` and `#`.

`ड.तैयार(एसक्यूएल: पाठ) -> कथन` validates/prepares one statement. Use `?` values: bind the placeholder in `"SELECT name FROM student WHERE id=?"` later. Concatenating user text risks SQL injection. `?` cannot bind table/column identifiers; select those in trusted code.

`क.बंदकरो()` releases a statement; `ड.बंदकरो()` releases a connection. Repeated closure is safe. Closing connections closes statements and rolls back unfinished transactions. Further reads/SQL fail. `संसाधन` calls `बंदकरो` at scope end, return and exceptions. GC manages Bhash memory; database locks/transactions need resource scopes.

<a id="मान-बाँधना-parameter-binding"></a>

## Parameter binding

Indices start at **१**. `बंधनसंख्या() -> पूर्णांक` reports placeholder count. Bind every parameter, including explicit NULL. Binding is allowed only on new/reset statements.

| Method/example | Meaning |
| --- | --- |
| `क.पूर्णांकरखो(१,४२)` | Store signed 64-bit `पूर्णांक` as INTEGER |
| `क.दशमलवरखो(२,१.२५)` | Store binary64 `दशमलव`; reject NaN/infinities |
| `क.तार्किकरखो(३,सत्य)` | Store true as १, false as ० |
| `क.पाठरखो(४,"भारत😀")` | UTF-8 TEXT; quotes do not become SQL |
| `क.बाइटरखो(५,नया बाइटबफ़र(०))` | Copy bytes; empty buffers are not NULL |
| `क.रिक्तरखो(६)` | SQL NULL, distinct from empty text or numeric zero |

Text/bytes copy at binding, so later source-buffer mutation cannot alter SQL values. Column affinity may change actual storage classes; inspect `प्रकार` on reads. Store dates through a chosen ISO-text/epoch-integer policy; arbitrary objects do not serialize automatically.

<a id="चलाना-और-पढ़ना-execute-and-read"></a>

## Execute and read

`क.चलाओ() -> पूर्णांक` executes CREATE/INSERT/UPDATE/DELETE with no result columns. It returns the `total_changes64` difference including trigger/cascade changes, not a new row ID. For row-returning SQL, including `RETURNING`, call `क.अगला() -> तार्किक`. True exposes a current row; false ends iteration. Calling again after false does not reexecute SQL.

Column indices start at **०**. Metadata is available before rows arrive; value getters require a true `अगला()` first.

| Method/example | Meaning |
| --- | --- |
| `क.स्तंभसंख्या()` | Result-column count |
| `क.स्तंभनाम(०)` | Column name, including SQL aliases |
| `क.प्रकार(०)` | `पूर्णांक`, `दशमलव`, `पाठ`, `बाइटबफ़र` or `रिक्त` storage class |
| `क.रिक्तहै(५)` | Test SQL NULL |
| `क.पूर्णांकलो(०)` | INTEGER only; no automatic `"42"`/REAL conversion |
| `क.दशमलवलो(१)` | REAL/INTEGER as binary64; large integers may round |
| `क.तार्किकलो(२)` | INTEGER ०/१; even २ is an error |
| `क.पाठलो(३)` | Strict UTF-8 TEXT; invalid bytes fail |
| `क.बाइटलो(४)` | Independent BLOB copy, valid after statement closure |

NULL getters fail. Check `रिक्तहै` and choose an application fallback. Explicit SQL `CAST` requests conversion, but SQLite conversion policy differs from strict Bhash getters. `दशमलव` is not exact financial decimal arithmetic.

`क.रीसेट()` releases the cursor and prepares reuse with bindings retained. `क.बंधनमिटाओ()` clears all bindings on prepared/reset statements; rebind every parameter. SQL errors require reset. The complete example exercises every bind/read API, metadata, reset and close; also run [values.bhash](../../examples/sqlite/values.bhash).

```bhash
// SPDX-License-Identifier: Apache-2.0
आयात मानक.एसक्यूलाइट; आयात मानक.डेटाबेस; आयात मानक.कथन;
फलन मुख्य() -> शून्य {
    लिखो(एसक्यूलाइट.संस्करण());
    संसाधन (ड: डेटाबेस = एसक्यूलाइट.खोलो(":memory:")) {
        संसाधन (क: कथन = ड.तैयार("SELECT ? AS अंक, ?, ?, ?, ?, ?")) {
            लिखो(क.बंधनसंख्या(),क.स्तंभसंख्या(),क.स्तंभनाम(०));
            क.पूर्णांकरखो(१,४२); क.दशमलवरखो(२,१.२५); क.तार्किकरखो(३,सत्य);
            क.पाठरखो(४,"भारत😀"); क.बाइटरखो(५,नया बाइटबफ़र(०)); क.रिक्तरखो(६);
            जबतक (क.अगला()) {
                लिखो(क.पूर्णांकलो(०),क.दशमलवलो(१),क.तार्किकलो(२),क.पाठलो(३));
                लिखो(क.प्रकार(४),क.बाइटलो(४).आकार,क.रिक्तहै(५));
            }
            क.रीसेट(); क.बंधनमिटाओ();
            क.रिक्तरखो(१); क.रिक्तरखो(२); क.रिक्तरखो(३);
            क.रिक्तरखो(४); क.रिक्तरखो(५); क.रिक्तरखो(६);
            यदि (क.अगला()) { लिखो(क.प्रकार(०)); }
        }
    }
    स्थिर अलग: डेटाबेस = नया डेटाबेस(":memory:");
    स्थिर कथ: कथन = अलग.तैयार("CREATE TABLE t(id INTEGER)");
    लिखो(कथ.चलाओ()); कथ.बंदकरो(); अलग.बंदकरो();
}
```

Expected output:

```text
3.54.1
६ ६ अंक
४२ १.२५ सत्य भारत😀
बाइटबफ़र ० सत्य
रिक्त
०
```

<a id="लेनदेन-transactions"></a>

## Transactions

`ड.लेनदेन() -> लेनदेन` starts **BEGIN DEFERRED**. Keep one active transaction per connection; nested transactions/savepoints are unavailable. `ल.सहेजो() -> शून्य` commits; `ल.वापसलो() -> शून्य` rolls back; `ल.बंदकरो() -> शून्य` rolls back unfinished work. Commit explicitly; scope end does not commit. Failed commit keeps scope active for cleanup rollback. Closing old completed scopes does not roll back newer transactions. Recommitting/rolling back completed scopes fails.

Starting/ending transactions invalidates cursors of already executed statements; reset before reuse. Unexecuted statements remain prepared. Below, १ commits while २, ३ and ४ roll back. See [transactions.bhash](../../examples/sqlite/transactions.bhash).

```bhash
// SPDX-License-Identifier: Apache-2.0
आयात मानक.एसक्यूलाइट; आयात मानक.डेटाबेस; आयात मानक.कथन; आयात मानक.लेनदेन;
फलन जोड़ो(ड: डेटाबेस, अंक: पूर्णांक) -> शून्य {
    संसाधन (क: कथन = ड.तैयार("INSERT INTO account VALUES (?,?)")) {
        क.पूर्णांकरखो(१,अंक); क.पाठरखो(२,"मनोज"); क.चलाओ();
    }
}
फलन मुख्य() -> शून्य {
    संसाधन (ड: डेटाबेस = एसक्यूलाइट.खोलो(":memory:")) {
        संसाधन (क: कथन = ड.तैयार("CREATE TABLE account(id INTEGER PRIMARY KEY, name TEXT)")) { क.चलाओ(); }
        संसाधन (ल: लेनदेन = ड.लेनदेन()) { जोड़ो(ड,१); ल.सहेजो(); }
        संसाधन (ल: लेनदेन = ड.लेनदेन()) { जोड़ो(ड,२); ल.वापसलो(); }
        स्थिर ल: लेनदेन = ड.लेनदेन(); जोड़ो(ड,३); ल.बंदकरो();
        प्रयास {
            संसाधन (रद्द: लेनदेन = ड.लेनदेन()) { जोड़ो(ड,४); फेंको नया अपवाद("रद्द करें"); }
        } पकड़ो (ग: अपवाद) { लिखो(ग.संदेश); }
        संसाधन (क: कथन = ड.तैयार("SELECT id, name FROM account ORDER BY id")) {
            जबतक (क.अगला()) { लिखो(क.पूर्णांकलो(०),क.पाठलो(१)); }
        }
    }
}
```

Expected output:

```text
रद्द करें
१ मनोज
```

<a id="चलाना-और-वितरण-run-and-distribution"></a>

## Run and distribution

After building the compiler:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/sqlite/values.bhash --target jvm
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/sqlite/values.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run examples/sqlite/values.bhash --target native
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/sqlite --target native
```

JVM JARs include JDBC/platform libraries and need Java 17+ plus a writable temporary directory. Ship the whole CLR output with verified SQLite libraries; .NET 10 runtime is required. Native embeds SQLite, needing neither separate SQLite, JVM nor .NET. Compilation still needs the normal target toolchain. Browser opening produces `ब्राउज़र लक्ष्य पर SQLite उपलब्ध नहीं है।`.

<a id="सीमाएँ-और-त्रुटियाँ-limits-and-errors"></a>

## Limits and errors

One process permits ३२ connections, १२८ statements, ९९९ parameters/statement and २५६ columns. SQL is limited to ६४ KiB; values and combined row text/blob to ८ MiB; SQLite record limits also apply. Busy databases wait up to ५ seconds. This synchronous API can block UI threads on long SQL. Closed resources release capacity.

All targets return the same Hindi `अपवाद` for constraints, busy databases, wrong types, NULL, limits, indices and closed resources. Handle with `प्रयास`/`पकड़ो` and read `ग.संदेश`; do not rely on complete engine-specific English messages. [offline.test.bhash](../../examples/sqlite/offline.test.bhash) tests parameter-injection protection. Full contracts, distribution checksums and cleanup are in the [SQLite reference](../../docs/sqlite.md). `डेटानियम`, `डेटाअवस्था` and `डाटातंत्र` are internal; applications should use the four public types above.

An engine execution error inside a transaction makes the scope rollback-only. Call `वापसलो`/`बंदकरो` before further SQL/commit. Automatic SQLite rollback never makes the next SQL silently autocommit; statement reset alone is insufficient.

Shared SQL includes SQLite core SQL, JSON, FTS5 and R*Tree. Some extra JDBC compile-time options are not shared across targets. Equal versions do not imply identical optional SQL extensions; inspect `PRAGMA compile_options` if needed.

See the [combined HTTP + SQLite example](../http-sqlite/README.en.md) for fetching JSON, caching, offline reads and rollback.
