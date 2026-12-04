<a id="भाष-से-mysql-का-उपयोग"></a>

# Using MySQL from Bhash

[हिन्दी संस्करण](mysql.md)

Open a MySQL 8.4 connection using `माईएसक्यूएल` from `मानक.डेटा`. Use the same Bhash source on JVM, desktop .NET and native Linux x64, installing the driver for each target. [Database-provider contract](../../docs/database-providers.md)

<a id="डेटाबेस-तैयार-करें"></a>

## Prepare the database

Ask an administrator to create database `bhash` and a separate application user. First create a table such as:

```sql
CREATE TABLE items (
  id BIGINT PRIMARY KEY,
  body VARCHAR(200) CHARACTER SET utf8mb4,
  payload VARBINARY(32),
  extra INT NULL
) ENGINE=InnoDB;
```

Grant necessary table permissions to the application user. Supply its password in `BHASH_MYSQL_PASSWORD`. Default security is `verify-full`. The server certificate name must match the host and Java must trust its chain. For a private CA, install its certificate in the Java truststore. Only isolated local tests may select `BHASH_MYSQL_TLS=disable`. [Connector/J certificate configuration](https://dev.mysql.com/doc/connector-j/en/connector-j-server-authentication.html)

<a id="उदाहरण-चलाएँ"></a>

## Run the example

Compile from the repository root. Separate classpath paths with `:` on Linux and `;` on Windows.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile \
  src/test/resources/mysql/integration.bhash --target jvm -o target/mysql-demo.jar
java -cp 'target/mysql-demo.jar:/path/to/mysql-connector-j.jar' BhashProgram
```

### .NET

Compile with `--target clr -o target/mysql-clr`. Put MySqlConnector and its DLL dependencies in one directory. Set the full `MySqlConnector.dll` path in `BHASH_MYSQL_DOTNET_DRIVER`. Run `dotnet target/mysql-clr/BhashProgram.dll`. Certificate verification uses the machine's trusted certificates.

<a id="linux-x64-नेटिव"></a>

### Native Linux x64

Compile with `--target native -o target/mysql-native`. On Ubuntu, install `unixodbc` and `odbc-mariadb`. The default driver name is `MariaDB Unicode`. If `odbcinst -q -d` lists another name, supply it through `BHASH_MYSQL_ODBC_DRIVER`. Set `BHASH_MYSQL_CA` to your CA's PEM path, then run `target/mysql-native`.

```bhash
स्थिर विन्यासमान: माईएसक्यूएलविन्यास = नया माईएसक्यूएलविन्यास();
विन्यासमान.डेटाबेस = "bhash";
विन्यासमान.उपयोगकर्ता = "bhash";
विन्यासमान.गुप्तशब्द = विन्यास.परिवेश("BHASH_MYSQL_PASSWORD","");
```

The [complete example](../../src/test/resources/mysql/integration.bhash) first prepares `INSERT INTO items VALUES (?,?,?,?)`. `पूर्णांकरखो`, `पाठरखो`, `बाइटरखो` and `रिक्तरखो` bind each value by index. The driver sends values separately. Use this same approach for Hindi, emoji and quoted text.

Run against an empty `items` table. It commits a test row, so remove that row or reset the test database before rerunning.

Leaving `संसाधन` closes statements/connections. `सहेजो()` commits a transaction. Leaving an open transaction scope without committing rolls changes back. The example inserts a row, rolls back a deletion attempt, then reads and checks the row.

The initial MySQL API accepts one `SELECT`, `INSERT`, `UPDATE` or `DELETE` at a time. Remove semicolons from SQL text and supply values as parameters. Many MySQL DDL statements implicitly commit; create schemas using separate SQL tooling. [MySQL DDL behavior](https://dev.mysql.com/doc/refman/8.4/en/implicit-commit.html)
