# Bhash for Jupyter

[हिन्दी संस्करण](README-hi.md)

The first Bhash kernel supports stateful scalar/text bindings, named functions, imports, statements and trailing expression results. It executes Bhash in a local JVM worker and speaks the standard Jupyter kernel protocol.

<a id="package-distribution--पैकेज-वितरण"></a>

## Package distribution

The bundled compiler supports package search, installation and publishing from a terminal. See the [guide](../../docs/package-distribution.en.md) and [tutorial](../../tutorial/package-distribution/README.en.md).

<a id="keywords-and-constructs--शब्द-और-ढाँचे"></a>

## Keywords and constructs

Package **0.1.17** adds toolbar **⌨ शब्द/ढाँचे** and Command Palette **Bhash: Keywords and Constructs · शब्द और ढाँचे**. The same reference pane has Library/Language buttons. Search Hindi/English, filter keywords/constructs and topics, preview code and insert into the selected Bhash code cell. All 57 grammar/contextual keywords and 25 construct templates ship offline. Templates reuse VS Code snippets and add while, if/else, async/await, pattern matching and tagged unions.

Insert a word or complete construct; the cell does not run automatically. Adjacent identifiers remain separate. Multiline templates retain current indentation and select the first placeholder. Fill in your values; Undo reverses the whole edit. Changed, closed, read-only and other-language-kernel cells are protected. These are starting templates: function/class members, async and resource constructs need appropriate enclosing scopes, declarations and imports.

Install the current published wheel using [upgrade instructions](#install). No Node/npm is required; restart the Jupyter server and reload the browser after upgrading. See the [walkthrough](../../tutorial/jupyter-library-lookup/README.en.md#%E0%A4%B6%E0%A4%AC%E0%A5%8D%E0%A4%A6-%E0%A4%94%E0%A4%B0-%E0%A4%A2%E0%A4%BE%E0%A4%81%E0%A4%9A%E0%A5%87-keywords-and-constructs).

<a id="standard-library-lookup--मानक-संहिता-खोज"></a>

## Standard-library lookup

Package 0.1.21 includes a prebuilt browser extension for JupyterLab 4.2+ (4.x) and Notebook 7.2+ (7.x). In a Bhash notebook, click **📚 संहिता** or run **Bhash: Standard Library Lookup · मानक संहिता** from the Command Palette. Search Hindi/English names; inspect classes, constructors, methods, signatures, parameters, return types and examples; insert a call into the selected code cell or an example into a new cell. The first argument is selected for editing. Nothing runs automatically. Changed, closed and read-only cells are protected. Offline browsing, clipboard copy, theme colors and narrow panes are supported. Read the [complete tutorial](../../tutorial/jupyter-library-lookup/README.en.md).

Install the wheel in the Python environment running the Jupyter **server**, then restart it and reload the browser. No Node.js/npm or JupyterLab rebuild is needed. Java is still required to execute Bhash cells. Classic Notebook 6/NbClassic and VS Code do not load JupyterLab extensions; use the Bhash VS Code extension's lookup in VS Code. Full documentation links require internet; the catalog and examples are bundled.

<a id="compression-tagged-unions-and-result--संपीड़न-विकल्पसमूह-और-परिणाम"></a>

## Compression, tagged unions and Result

The kernel includes typed C bindings and bounded zlib/gzip compression through `मानक.संपीड़न` in 0.1.17, with verified Linux x64, Windows x64 and Apple Silicon providers; no separate C development tools are required. Download `compression.ipynb` from the [current Jupyter release](../../DOWNLOADS.md#jupyter-kernel) or read the [compression tutorial](../../tutorial/compression/README.en.md). For closed tagged unions (`विकल्पसमूह`), exhaustive matching (`मिलान`) and `मानक.परिणाम<त, द>`, separating success and expected failure into distinct types, see the [tutorial](../../tutorial/tagged-unions/README.en.md). Type/class/union and function declarations persist across cells; object bindings remain cell-local. Create and match a Result in one cell or use a persistent factory function. Restart the kernel after upgrading.

<a id="null-safety--रिक्त-सुरक्षा"></a>

## Null safety

Restart the kernel and put `// bhash:null-safety=strict` at the start of the first cell before binding declarations. The profile and nullable scalar bindings persist across later cells. After `मान विकल्प: पूर्णांक? = रिक्त;`, `विकल्प ?? ७` in a later cell returns `७`. Read the [null-safety tutorial](../../tutorial/null-safety/README.en.md) for behavior and limits.

## Install

Use Python **3.11 or 3.12** and a full **JDK 17 or newer** with `java` on PATH. Run `python --version` and `java -version` to check. The [PyPI package](https://pypi.org/project/bhash-jupyter/) includes the matching compiler, starter notebook and prebuilt browser controls. Maven, Node.js and npm are needed only for source development.

Use the same Python environment to install, register and launch Jupyter. **Before re-registering an existing kernel, record its custom settings.** Repeat any previous `--compiler`, `--java`, `--mysql-driver` and `--sqlserver-driver` options. Registration replaces the user kernelspec; `--compiler` keeps a custom JAR instead of using the matching bundled compiler.

### Jupyter Notebook 7

```sh
python -m pip install --upgrade "bhash-jupyter[notebook]"
python -m bhash_jupyter.install
python -m notebook
```

Open the local URL printed by Jupyter, create a notebook and select **Bhash (भाष)**. Enter `लिखो("नमस्ते");` in a code cell and press **Shift+Enter**; it should print `नमस्ते`. The package installs a supported Notebook 7 frontend and the Bhash kernel together.

### JupyterLab

Use this alternative if you prefer JupyterLab:

```sh
python -m pip install --upgrade "bhash-jupyter[lab]"
python -m bhash_jupyter.install
python -m jupyterlab
```

Notebook 7.2+ (7.x) and JupyterLab 4.2+ (4.x) load the bundled **⌨ शब्द/ढाँचे** and **📚 संहिता** controls. Notebook 6/NbClassic and VS Code do not load this browser extension; use the Bhash VS Code extension's lookup in VS Code.

### A separate Python environment

From a working directory, create a virtual environment to keep the installation separate. On Windows PowerShell, call its Python directly:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade "bhash-jupyter[notebook]"
.\.venv\Scripts\python.exe -m bhash_jupyter.install
.\.venv\Scripts\python.exe -m notebook
```

On macOS/Linux:

```sh
python3 -m venv .venv
.venv/bin/python -m pip install --upgrade "bhash-jupyter[notebook]"
.venv/bin/python -m bhash_jupyter.install
.venv/bin/python -m notebook
```

Use `[lab]` and `-m jupyterlab` for JupyterLab. In these examples, use that environment's Python for the verification and upgrade commands too.

### Upgrade and verify

Stop the Jupyter server, repeat the installation command for your chosen frontend and re-register the kernel with any custom options preserved. Restart the server and reload the browser; restarting only the kernel does not refresh the browser controls. Check the installation with:

```sh
python -m pip show bhash-jupyter
python -m jupyter_client.kernelspecapp list
```

The list should include `bhash`. These module commands use the selected Python directly, including when a different Jupyter installation is on PATH. If `bhash` is missing, register with the Python that launches the server. The kernel and compiler have separate version numbers; [automatic publication](../../docs/documentation-publishing.md#jupyter-kernel-releases-on-pypi) checks the bundled JAR against the corresponding compiler release.

### Starter notebook and versioned downloads

Download the Hindi, compression and Python notebooks from [Jupyter downloads](../../DOWNLOADS.md#jupyter-kernel). You can also copy the bundled Hindi starter to a **new** filename while registering:

```sh
python -m bhash_jupyter.install --notebook first-bhash.ipynb
```

An existing file is not overwritten. For a specific GitHub release, follow its wheel/checksum links in the catalog. This example intentionally installs kernel 0.1.21 with compiler 0.33.0:

```sh
python -m pip install --upgrade "bhash-jupyter[notebook] @ https://github.com/bhashitva/bhash/releases/download/jupyter-0.1.21/bhash_jupyter-0.1.21-py3-none-any.whl"
python -m bhash_jupyter.install
```

Choose the current catalog entry for later releases. For offline installation, download the wheel and all required Python dependencies beforehand, and keep a full JDK available. Read the [identifier guide](../../tutorial/unicode-identifiers/README.en.md) for Devanagari equivalence and joiner diagnostics.

### Build from source

Build the compiler with full JDK 17+ and Maven. Building the browser extension from source additionally needs Node.js 22/npm and JupyterLab. In the Python environment running Jupyter, build/install the wheel and register its kernelspec. Prepared-wheel users do not need these build tools.

```sh
mvn package -DskipTests
python -m pip install build "jupyterlab==4.6.6"
python scripts/package_jupyter.py
python -m pip install ./editors/jupyter
bhash-jupyter-install --compiler target/bhash-compiler-0.1.0-SNAPSHOT.jar
python -m jupyter_client.kernelspecapp list
```

Use `--java /path/to/jdk/bin/java` if JDK is outside PATH. Create a notebook in JupyterLab/Notebook and select **Bhash (भाष)**. In VS Code, use the Jupyter extension's kernel picker on the host where the kernelspec was registered. For a terminal, run `jupyter console --kernel bhash`.

<a id="पहली-नोटबुक"></a>

## First notebook

Open [पहली-नोटबुक.ipynb](पहली-नोटबुक.ipynb) and run cells in order. Declare a value in the first cell; it is available in later cells:

```bhash
मान कुल: पूर्णांक = ०;
```

Run the second cell. Its final expression appears in output; running again displays `४` because the previous value persists in this session.

```bhash
कुल = कुल + २;
कुल
```

Await can wait for a timed task:

```bhash
प्रतीक्षा मानक.कार्य.विलंब(२५);
लिखो("तैयार");
```

<a id="inline-matplotlib-charts--प्रकोष्ठ-में-matplotlib-आलेख"></a>

## Inline Matplotlib charts

Install the optional plotting environment and set `BHASH_PYTHON` before starting Jupyter. Load the sales workbook in one Bhash cell and call `चित्रण.स्तंभदिखाओ` to display the grouped summary in a later cell. See the [plotting guide](../../docs/python-plot.en.md#inline-charts-in-jupyter).

## Cell behavior

Put imports first, then named functions/type declarations. Follow with declarations/statements in execution order and an optional final scalar expression. Types declared with `वर्ग`, `अभिलेख`, `अनुबंध` or `परिगणना` are available to later cells. Identical declarations can be rerun. Restart the kernel to edit an existing type or clear the session.

Top-level scalar bindings persist, including declarations after statements and awaited initializers. Initializers execute in source order. Early return skips later declarations and preserves prior values of skipped redeclarations. Block declarations follow ordinary scope. Top-level Python object handles and declarative Python bindings also persist. Other object, array, collection and function-value bindings are cell-local. Compatible scalar redeclarations reinitialize a slot. Replacing a function with identical parameter/return types affects later calls.

A cell containing `मुख्य` or `संकुल` runs as a standalone single-file program. Put its imports/declarations in that cell. It has separate scope and notebook output.

Compile errors execute nothing. Runtime errors preserve updates already made to existing scalar bindings and external resources, but discard new declarations/imports from that cell. Earlier executable cells never replay.

The kernel recompiles declarations per cell and copies scalar state and opaque Python tokens into a fresh class loader. Class static state starts fresh in each cell. The optional Python session owns handles until explicit release or session end. Persisting other objects, collections, closures and provider handles would need a shared runtime. Diagnostics currently refer to generated cell-source lines. Interrupting the worker clears the session. Completion/inspection cover committed session names and scalar values.

The adapter runs with the Jupyter user's permissions. Notebooks can save source/output; keep credentials out of cells/output. After installing the adapter, run the protocol smoke test from the repository root:

```sh
python editors/jupyter/test_kernel.py target/bhash-compiler-0.1.0-SNAPSHOT.jar
```

[Design and planned stages](../../docs/jupyter-notebook-design.md)

<a id="jupyter-में-mysql-84"></a>

## MySQL 8.4 in Jupyter

Download a trusted [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) JAR and register the kernel in Jupyter's Python environment:

```sh
python -m bhash_jupyter.install --mysql-driver "/path/to/mysql-connector-j-9.3.0.jar"
```

Set `BHASH_MYSQL_PASSWORD` before starting Jupyter. For a private certificate authority, put its certificate in the kernel JDK's truststore. Create database `bhash` in MySQL and grant the appropriate user read permission. Select **Bhash (भाष)** and run this cell, replacing host/user for your server:

```bhash
आयात मानक.डेटा;
आयात मानक.माईएसक्यूएलविन्यास;
आयात मानक.डेटासंबंध;
आयात मानक.डेटाकथन;
आयात मानक.विन्यास;

{
    स्थिर विकल्प: माईएसक्यूएलविन्यास = नया माईएसक्यूएलविन्यास();
    विकल्प.मेज़बान = "db.example.org";
    विकल्प.डेटाबेस = "bhash";
    विकल्प.उपयोगकर्ता = "bhash";
    विकल्प.गुप्तशब्द = विन्यास.परिवेश("BHASH_MYSQL_PASSWORD", "");
    विकल्प.सुरक्षा = "verify-full";
    संसाधन (संबंध: डेटासंबंध = डेटा.माईएसक्यूएल(विकल्प)) {
        संसाधन (कथन: डेटाकथन = संबंध.तैयार("SELECT ?")) {
            कथन.पाठरखो(१, "नमस्ते, MySQL!");
            यदि (कथन.अगला()) {
                लिखो(कथन.पाठलो(०));
            }
        }
    }
}
```

`?` reserves the first parameter. `पाठरखो` binds its value; `पाठलो(०)` reads the first result column. The connection and statement close in the cell. See the [MySQL tutorial](../../tutorial/database-providers/mysql.en.md) for transaction commit/rollback.

<a id="jupyter-में-sql-server-2022"></a>

## SQL Server 2022 in Jupyter

Download a trusted `jre11` JAR from [Microsoft JDBC Driver for SQL Server](https://learn.microsoft.com/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server). Reregister in Jupyter's Python environment. If also using MySQL, include `--mysql-driver` and its JAR path in this command too.

```sh
python -m bhash_jupyter.install --sqlserver-driver "/path/to/mssql-jdbc-12.10.2.jre11.jar"
```

Before starting Jupyter, set `BHASH_SQLSERVER_URL` to a Microsoft JDBC connection string, filling in host/database/user. Keep password-bearing connection strings out of notebooks, logs and Git. The server certificate must be in Java's trusted certificate store.

```text
jdbc:sqlserver://sql.example.org:1433;databaseName=school;user=school_app;password={replace-me};encrypt=true;trustServerCertificate=false
```

Restart Jupyter, select **Bhash (भाष)** and run:

```bhash
आयात मानक.डेटा;
आयात मानक.डेटासंबंध;
आयात मानक.डेटाकथन;
आयात मानक.विन्यास;

{
    स्थिर पता: पाठ = विन्यास.परिवेश("BHASH_SQLSERVER_URL", "");
    संसाधन (ड: डेटासंबंध = डेटा.एसक्यूएलसर्वर(पता)) {
        संसाधन (क: डेटाकथन = ड.तैयार("SELECT CAST(? AS NVARCHAR(120)) AS संदेश")) {
            क.पाठरखो(१, "नमस्ते, SQL Server!");
            यदि (क.अगला()) { लिखो(क.पाठलो(०)); }
        }
    }
}
```

`?` reserves the first parameter; `पाठरखो` supplies it and `पाठलो(०)` reads the first column of the first row. For changes, open `डेटालेनदेन` in `संसाधन` and call `सहेजो()` to retain them. Otherwise leaving the scope rolls changes back. The [complete SQL Server tutorial](../../tutorial/database-providers/sqlserver.en.md) covers drivers, connection strings and ORM.
