<a id="microsoft-sql-server-से-जुड़ें"></a>

# Connect to Microsoft SQL Server

[हिन्दी संस्करण](sqlserver.md)

Pass the complete target-specific connection string to `डेटा.एसक्यूएलसर्वर(संबंधपाठ)` or `असमडेटा.एसक्यूएलसर्वर(संबंधपाठ)`. Applications may construct it, obtain it from a function or read configuration. This example reads `BHASH_SQLSERVER_URL`. Keep password-bearing connection strings out of source, Git and logs.

| Target | Example connection string |
| --- | --- |
| JVM | `jdbc:sqlserver://sql.example.org:1433;databaseName=school;user=school_app;password={replace-me};encrypt=true;trustServerCertificate=false` |
| .NET | `Server=tcp:sql.example.org,1433;Database=school;User ID=school_app;Password=replace-me;Encrypt=true;TrustServerCertificate=false` |
| Native Linux x64, Windows x64 and macOS Apple Silicon | `Driver={ODBC Driver 18 for SQL Server};Server=tcp:sql.example.org,1433;Database=school;UID=school_app;PWD=replace-me;Encrypt=yes;TrustServerCertificate=no` |

The driver must trust the server certificate and its name must match the connection-string host. Quote passwords containing special characters according to driver rules. [JDBC connection strings](https://learn.microsoft.com/sql/connect/jdbc/building-the-connection-url) · [.NET connection strings](https://learn.microsoft.com/sql/connect/ado-net/connection-string-syntax) · [Linux ODBC installation](https://learn.microsoft.com/sql/connect/odbc/linux/installing-the-microsoft-odbc-driver-for-sql-server-on-linux) · [Windows ODBC download](https://learn.microsoft.com/sql/connect/odbc/download-odbc-driver-for-sql-server#download-for-windows)

```bhash
आयात मानक.डेटा;
आयात मानक.डेटासंबंध;
आयात मानक.डेटाकथन;
आयात मानक.विन्यास;

फलन विद्यार्थीछापो(संबंधपाठ: पाठ, पहचान: पूर्णांक) -> शून्य {
    संसाधन (ड: डेटासंबंध = डेटा.एसक्यूएलसर्वर(संबंधपाठ)) {
        संसाधन (क: डेटाकथन = ड.तैयार("SELECT name FROM student WHERE id=?")) {
            क.पूर्णांकरखो(१, पहचान);
            यदि (क.अगला()) { लिखो(क.पाठलो(०)); }
        }
    }
}

फलन मुख्य() -> शून्य {
    विद्यार्थीछापो(विन्यास.परिवेश("BHASH_SQLSERVER_URL", ""), १०);
}
```

Use `BIGINT` for `id` and `NVARCHAR` for Hindi text. Drivers receive `?` values separately from SQL. `संसाधन` closes connections/statements. If `सहेजो()` is not called on `डेटालेनदेन`, closing rolls changes back. SQL Server result columns are discovered on the first `अगला()`.

Put Microsoft's `jre11` JDBC JAR on the Java 17+ classpath. Compile for JVM and run with both JARs. Separate classpath paths with `;` on Windows.

```sh
java -jar bhash-compiler.jar compile example.bhash --target jvm -o example.jar
java -cp "example.jar:/path/to/mssql-jdbc-12.10.2.jre11.jar" BhashProgram
```

<a id="net-चालक"></a>

### .NET driver

Publish `Microsoft.Data.SqlClient` and its dependencies into one directory. This example is Linux x64; on Windows x64 replace `linux-x64` with `win-x64` and set the full DLL path in `BHASH_SQLSERVER_DOTNET_DRIVER`.

```sh
dotnet new console --framework net10.0 -o sqlserver-driver-project
dotnet add sqlserver-driver-project package Microsoft.Data.SqlClient --version 6.1.7
dotnet publish sqlserver-driver-project -r linux-x64 --self-contained false -o sqlserver-driver
export BHASH_SQLSERVER_DOTNET_DRIVER="$PWD/sqlserver-driver/Microsoft.Data.SqlClient.dll"
java -jar bhash-compiler.jar compile example.bhash --target clr -o example-clr
dotnet example-clr/BhashProgram.dll
```

<a id="नेटिव-linux-x64-चालक"></a>

### Native Linux x64 driver

Install unixODBC and Microsoft ODBC Driver 18 on the Linux application host. Check its registered name with `odbcinst -q -d`.

```sh
java -jar bhash-compiler.jar compile example.bhash --target native -o example
./example
```

<a id="नेटिव-windows-x64-चालक"></a>

### Native Windows x64 driver

Install the x64 Microsoft ODBC Driver 18 on the Windows machine running the application. The Windows ODBC manager is used automatically. For SQL Server logins, use the ODBC string above. For a server using Windows accounts, replace `UID`/`PWD` with `Trusted_Connection=yes`.

```powershell
$env:BHASH_SQLSERVER_URL = 'Driver={ODBC Driver 18 for SQL Server};Server=tcp:sql.example.org,1433;Database=school;Trusted_Connection=yes;Encrypt=yes;TrustServerCertificate=no'
java -jar bhash-compiler.jar compile example.bhash --target native -o example.exe
.\example.exe
```

Windows CI checks parameterized queries, rollback and generated ORM repositories against SQL Server 2022 Express LocalDB (16.x) with this provider.

<a id="नेटिव-macos-apple-silicon-चालक"></a>

### Native macOS Apple Silicon driver

Install Microsoft ODBC Driver 18 through Homebrew in an ARM64 Terminal. It works with unixODBC.

```sh
brew tap microsoft/mssql-release https://github.com/microsoft/homebrew-mssql-release
# Homebrew 6 या बाद के संस्करण में
brew trust microsoft/mssql-release
brew install msodbcsql18
export BHASH_UNIXODBC="$(brew --prefix unixodbc)/lib/libodbc.2.dylib"
java -jar bhash-compiler.jar compile example.bhash --target native -o example
./example
```

Use the driver's registered name in the ODBC string above. `BHASH_UNIXODBC` is optional for an ordinary Apple Silicon Homebrew installation; set the absolute unixODBC library path for other locations. [Microsoft macOS installation instructions](https://learn.microsoft.com/sql/connect/odbc/linux-mac/install-microsoft-odbc-driver-sql-server-macos)

Weekly macOS CI uses a dedicated SQL Server 2022 test server for full integration. Configure repository Actions secrets `MACOS_SQLSERVER_HOST`, `MACOS_SQLSERVER_USER` and `MACOS_SQLSERVER_PASSWORD`. The host must be reachable from GitHub runners and match its TLS certificate. The test account needs permission to create temporary databases and delete its own databases. CI creates a new database per runner and removes it afterward. If all three secrets are absent, CI checks native compilation and ODBC loading and reports skipping the live test.

<a id="orm-से-विद्यार्थी-और-उसकी-कक्षा-पढ़ें"></a>

## Read a student and grade level through ORM

Set `"sqlserver": true` at the ORM mapping root. `सूचीलो` uses key-ordered `OFFSET … FETCH` on SQL Server and `LIMIT … OFFSET` on SQLite/PostgreSQL. Provider-specific named queries must have `sqlite`, `postgresql` and `sqlserver` entries in their `sql` object, with identical `?` parameters and result columns. Use `TOP` or `OFFSET … FETCH` to impose server-side limits in SQL Server named queries.

This example generates `विद्यार्थीसंग्रह` from the [school mapping](../../src/test/resources/sqlserver/mapping.json). The [integration example](../../src/test/resources/sqlserver/src/main.bhash) also covers pagination, writes, transactions and version conflicts.

```bhash
असमकालिक संसाधन (ड: असमडेटासंबंध = प्रतीक्षा असमडेटा.एसक्यूएलसर्वर(संबंधपाठ)) {
    स्थिर छात्र: विद्यार्थीसंग्रह = नया विद्यार्थीसंग्रह(ड);
    स्थिर मिला: विद्यार्थी = प्रतीक्षा छात्र.पहचानसेपाओ(१०);
    यदि (मिला != रिक्त) {
        स्थिर कक्षा: कक्षास्तर = प्रतीक्षा छात्र.कक्षास्तरलो(मिला);
        यदि (कक्षा != रिक्त) { लिखो(मिला.नाम, कक्षा.नाम); }
    }
}
```

The SQL Server provider covers `SELECT`, `INSERT`, `UPDATE` and `DELETE`. Create SQL Server schemas using its own tools. SQL Server support in `मानक.माइग्रेशन` remains outstanding.
