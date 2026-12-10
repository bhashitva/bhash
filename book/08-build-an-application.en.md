<a id="८-पूरी-वेब-सेवा-और-वितरण-build-and-ship-an-application"></a>

# 8. A complete web service and distribution

[हिन्दी संस्करण](08-build-an-application.md)

[← Previous chapter](07-io-and-async.en.md) · [Contents](README.en.md)

You now have a task record, validation rules, collections, a database, and tests. In this chapter, connect them as an HTTP API. Run it locally first so you can observe its behavior without affecting another user or server.

<a id="काम-बनाएँ-पढ़ें-और-जाँचें-typed-web-api"></a>

## Create, read, and validate tasks

The [typed task API](../examples/typed-api/README.en.md) is divided into five small packages. Its [contract](../examples/typed-api/schema.json) generates Bhash records, JSON validation, routes, and OpenAPI documentation. Database and HTTP code read records of the same type. Explore it through these ordered checks.

1. Run the SQLite service using the commands in the [API tutorial](../tutorial/typed-api/README.en.md). Send the [sample JSON](../tutorial/typed-api/task.json) to `POST /api/tasks`. After receiving `201`, read the same task with `GET /api/tasks/1`.
2. Send priority `9` and check that you receive `422`. How does sending the same identifier twice differ from sending invalid JSON?
3. Inspect the priority limit in `GET /openapi.json`. Then complete the tutorial's exercise for adding a field. Check both the default for old data and rejection of an invalid new value.
4. Run the same tests on JVM, CLR, and native wherever the tools are available. Router tests execute real SQL and JSON. HTTP tests also send actual loopback requests.

```sh
java -jar bhash-compiler-0.32.0.jar test examples/typed-api --target jvm
```

The [small record-based version](../tutorial/typed-api/models.bhash) runs in the browser and Jupyter. The full project with its HTTP server and database requires a desktop target.

<a id="प्रकारयुक्त-डेटाबेस-और-संबंध-orm"></a>

## Typed databases and relationships

Object-relational mapping reads and writes SQL rows as Bhash records. In the school example, `student.gradelevel_id` relates to `gradelevel.id`. One row contains the student's name; the other contains the grade level's name. Several students can share one grade level. The [complete mapping](../examples/orm/mapping.json) specifies which SQL column corresponds to each Bhash field and type.

Source generation produces the `विद्यार्थी` and `कक्षास्तर` records, plus `विद्यार्थीसंग्रह` and `कक्षास्तरसंग्रह`. Repository functions for reading, adding, updating, and deleting use parameterized SQL. The school's [migration](../examples/orm/models/src/schema.bhash) creates tables and a foreign key. Grade level is optional in this example, so its identifier has type `ओआरएमवैकल्पिक<पूर्णांक>` in the record. SQL `NULL` becomes Bhash `रिक्त`. Read a present identifier using `.मूल्य`.

<a id="एक-विद्यार्थी-और-उसकी-कक्षा-पढ़ें"></a>

### Read a student and their grade level

Look at this excerpt from the `असमकालिक संसाधन` block in the [runnable program](../examples/orm/app/src/main.bhash). Here, `संबंध` is an open SQLite connection.

```bhash
स्थिर विद्यार्थीभंडार: विद्यार्थीसंग्रह=नया विद्यार्थीसंग्रह(संबंध);
स्थिर छात्र: विद्यार्थी=प्रतीक्षा विद्यार्थीभंडार.पहचानसेपाओ(१०१);
यदि (छात्र==रिक्त) { लिखो("विद्यार्थी नहीं मिला।"); लौटाओ; }

लिखो("विद्यार्थी:",छात्र.नाम);
स्थिर कक्षा: कक्षास्तर=प्रतीक्षा विद्यार्थीभंडार.कक्षास्तरलो(छात्र);
यदि (कक्षा==रिक्त) { लिखो("कक्षास्तर तय नहीं है।"); लौटाओ; }
लिखो("कक्षास्तर:",कक्षा.नाम);
```

The first query, Find by key, looks up student १०१. The second query, Relationship lookup, uses the record's foreign key to find the grade level. The code thus makes the difference between reading `छात्र.नाम` and querying the database through `कक्षास्तरलो` visible. The resource block closes the connection when its work is done.

Run from the repository root with a built compiler JAR. The example's [generated repositories](../examples/orm/models/src/generated.bhash) and lockfile are already prepared.

```sh
java -jar bhash-compiler-0.32.0.jar compile examples/orm/app --target jvm -o target/school.jar
java -jar target/school.jar --init=true --db=school.db
```

`--init=true` runs migrations and inserts sample rows in one transaction. Omit `--init=true` to read the same file next time.

```text
विद्यार्थी: सीमा
कक्षास्तर: कक्षा पाँच
```

<a id="बदलाव-सहेजें-और-जाँचें"></a>

### Save changes and test them

With optimistic concurrency, `बदलो` checks both the identifier and the record's old version. If another update has changed the version, it returns `ओआरएमसंघर्ष`. Perform related writes in an `असमकालिक संसाधन` transaction and call `प्रतीक्षा लेन.सहेजो()` on success. Leaving the block without saving rolls changes back.

The [ORM tutorial](../tutorial/orm/README.en.md) shows writing, searching, pagination, and cancelling a query. The [school execution and test commands](../examples/orm/README.en.md) cover JVM, .NET, and native. The SQLite example uses a local file. PostgreSQL tests need a separate database and its TLS configuration. The [ORM reference](../docs/orm.en.md) describes types, composite keys, and query limitations.

**Exercise.** Call `कक्षाकेविद्यार्थीलो(५)` on the same connection and print the returned names. Then set a student's grade-level identifier to `रिक्त` and check that the student is found while the grade level is absent.

<a id="उपयोगकर्ता-की-पहचान-और-अधिकार-authentication-and-authorization"></a>

## Authentication and authorization

The task API is a local learning example. When adding users, identity (who someone is) and authorization (what they may do) are separate questions. The [authentication tutorial](../tutorial/authentication/README.en.md) covers password hashes, secure cookies, sessions, permissions, and CSRF. In the [notes application](../examples/auth-sessions/README.en.md), make the same request as a signed-in and signed-out user. Then compare results for ordinary and administrator roles. The [web applications tutorial](../tutorial/web-applications/README.en.md) covers HTTP server and routing fundamentals.

<a id="निर्माण-से-वितरण-तक-packaging-and-deployment"></a>

## From builds to distribution

Once you have chosen a target, use `compile` to create the output. JAR files require Java, CLR output requires an appropriate .NET runtime, and native output requires the appropriate operating system and architecture. Test on a separate machine. The [distribution guide](../docs/native-releases.en.md) covers `native package`, manifests, and host checks for native distribution. Read the separate [Windows](../docs/native-windows.en.md) and [Apple Silicon](../docs/native-macos.en.md) requirements.

Configure database paths, credentials, and TLS certificates in the deployment environment. For a public HTTP service, check the reverse proxy, HTTPS, access control, and limits against the [server contract](../docs/web-applications.md) and [sample deployment](../examples/web-tasks/README.md). Back up existing tables, then run migrations on a test copy first.

For a phone app, follow the [Android starter and device workflow](../tutorial/android/README.en.md) and [signed APK/AAB release guide](../tutorial/android/release.en.md). The starter copies and checksums its compiler; upgrading a desktop extension does not update that embedded compiler. Desktop native SDKs are host-specific downloads, while Android builds use the Android NDK. Keep the compiler, runtime/provider payloads and required notices together when redistributing.

**Final exercise.** Add a task field, migrate old data, add tests for two invalid requests, and run the service from its package in a clean environment. Give a colleague only your README and OpenAPI document. If they can construct a valid API request, your documentation has passed a test too.
