<a id="साझा-डेटाबेस-और-माइग्रेशन"></a>

# Shared databases and migrations

[हिन्दी संस्करण](README.md)

<a id="प्रदाता-database-provider"></a>

## Database provider

`डेटासंबंध` is a shared contract. Use `डेटा.एसक्यूलाइट("tasks.db")` for a local file and `डेटा.पोस्टग्रेस(विन्यास)` for a server. Resources, statements and transactions retain the same usage; the SQL dialects do not become identical. PostgreSQL, for example, has explicit types.

<a id="संबंध-विन्यास-connection-configuration"></a>

## Connection configuration

```bhash
आयात मानक.पोस्टग्रेसविन्यास;
आयात मानक.विन्यास;
स्थिर व: पोस्टग्रेसविन्यास = नया पोस्टग्रेसविन्यास();
व.मेज़बान="db.example.org";
व.डेटाबेस="tasks";
व.उपयोगकर्ता="tasks_app";
व.गुप्तशब्द=विन्यास.परिवेश("TASKS_DB_PASSWORD","");
व.प्रमाणपत्र="/etc/tasks/database-ca.pem";
```

Place this block in the main function. Defaults are port `५४३२`, connection timeout `१०` seconds and statement timeout `३००००` milliseconds. Default `सुरक्षा` value `verify-full` checks both certificate and host. Choose explicit `disable` only for an isolated local test server. Keep passwords out of source, Git and logs. Browser Playground cannot connect directly to databases; keep them behind an HTTP service.

<a id="मापदंड-वाले-कथन-parameterized-statements"></a>

## Parameterized statements

`ड.तैयार(SQL)` returns a statement. Use `?` instead of concatenating SQL values. Binding indices start at **१**, result columns at **०**. `बंधनसंख्या()`, `स्तंभसंख्या()` and `स्तंभनाम(क्रम)` provide metadata.

| Value | Binding | Result |
| --- | --- | --- |
| Integer | `पूर्णांकरखो(१,४२)` | `पूर्णांकलो(०)` |
| Decimal | `दशमलवरखो(१,१.२५)` | `दशमलवलो(०)` |
| Boolean | `तार्किकरखो(१,सत्य)` | `तार्किकलो(०)` |
| Text | `पाठरखो(१,"भारत😀")` | `पाठलो(०)` |
| Byte buffer | `बाइटरखो(१,बफ़र)` | `बाइटलो(०)` |
| SQL NULL | `रिक्तरखो(१)` | `रिक्तहै(०)` |

`प्रकार(०)` returns the current value's type. PostgreSQL identifies `NUMERIC` as `सटीकदशमलव`; `पाठलो` returns its exact original digits, without automatic binary floating-point conversion. Date/time returns as `समय` and text. Cast special PostgreSQL types explicitly in SQL.

`चलाओ()` returns affected-row counts for INSERT/UPDATE/DELETE. For SELECT or RETURNING, move to a row with `अगला()`, then read values. `रीसेट()` permits reuse and retains bindings; `बंधनमिटाओ()` clears them. Every parameter must be bound. Leaving `संसाधन` automatically calls `बंदकरो()`. Returned byte buffers remain independent after statement closure.

<a id="लेनदेन-transaction"></a>

## Transaction

```bhash
संसाधन (ल: डेटालेनदेन = ड.लेनदेन()) {
    संसाधन (क: डेटाकथन = ड.तैयार("INSERT INTO tasks(id,title) VALUES (?,?)")) {
        क.पूर्णांकरखो(१,२); क.पाठरखो(२,"नया काम"); क.चलाओ();
    }
    ल.सहेजो();
}
```

`सहेजो()` commits; `वापसलो()` rolls back. Leaving without commit rolls back, including on exceptions. Committing a failed PostgreSQL transaction is rejected. Use this API instead of sending BEGIN/COMMIT in SQL. Nested transactions are unsupported.

<a id="क्रमबद्ध-बदलाव-migrations"></a>

## Migrations

[migrations.bhash](migrations.bhash) is a complete runnable example. Its first migration creates a table; the second adds a column. Keep both versions in Git.

1. Create `माइग्रेशन(संस्करण,नाम,कथनोंकीसूची)`. Versions must be positive and increasing.
2. `माइग्रेशनयोजना` retains an independent copy of the list.
3. `स्थिति(ड)` reports applied/pending changes; `जाँचो(ड)` checks history names, order and SHA-256. Both may create the history table initially.
4. `लागूकरो(ड)` commits all pending changes/history in one transaction. Errors roll back the entire new batch. PostgreSQL advisory locks and SQLite write locks preserve application order across two processes.
5. Do not edit applied statements; add a version. Changed checksums or history newer than the application stop the operation. There is no automatic downgrade.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/database-providers/migrations.bhash --target jvm
```

Use `--target clr` or `--target native` on the same file. Data remains in `tasks.db`; a second run applies zero changes. For PostgreSQL, replace the connection line and add configuration. Back up before production and run migrations on a test copy.

<a id="वितरण-runtime-distribution"></a>

## Runtime distribution

JVM JARs include the verified PostgreSQL JDBC driver and license notices. .NET/native need PostgreSQL 14+ `libpq` client runtime. Install `libpq5` on Linux, a PostgreSQL client package on macOS, or PostgreSQL client DLLs on Windows. If needed, set `BHASH_LIBPQ` to the absolute library path. Native needs neither JVM/.NET nor development headers. Full contracts/limits are in [database-providers.md](../../docs/database-providers.md).
