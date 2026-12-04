<a id="सुरक्षित-टिप्पणियाँ-authenticated-notes"></a>

# Authenticated notes

[हिन्दी संस्करण](README.md)

This runnable example combines password hashing, secure sessions, CSRF, role-based authorization and each account's private notes in SQLite. Read the complete [tutorial](../../tutorial/authentication/README.en.md) and [security contract](../../docs/authentication.md) too.

<a id="बनाना-build"></a>

## Build

From this directory, choose JVM, CLR or native:

```sh
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar compile bhash.project --target jvm -o build/auth.jar
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar compile bhash.project --target clr -o build/auth-clr
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar compile bhash.project --target native -o build/auth
```

Prepare the appropriate Bhash SDK for native first. On Linux, password operations require the OpenSSL 3 `libcrypto.so.3` **runtime**, not C development packages. Windows CNG and macOS CommonCrypto already ship with the OS.

<a id="पहला-खाता-account-provisioning"></a>

## Account provisioning

There is no default account or password. Create an account before starting the server. Do not pass the password as a command-line argument. In Bash, read it without displaying it, pass it only to the provisioning process, then remove it from the environment:

```sh
read -r -s -p 'कूटशब्द (कम से कम १२ अक्षर): ' BHASH_INITIAL_PASSWORD
printf '\n'
export BHASH_INITIAL_PASSWORD
java -jar build/auth.jar --db=accounts.db --init-user=manoj --role=admin
unset BHASH_INITIAL_PASSWORD
```

In PowerShell, use `Read-Host -MaskInput`:

```powershell
$env:BHASH_INITIAL_PASSWORD = Read-Host 'कूटशब्द (कम से कम १२ अक्षर)' -MaskInput
java -jar build/auth.jar --db=accounts.db --init-user=manoj --role=admin
Remove-Item Env:BHASH_INITIAL_PASSWORD
```

Use `--role=reader` for an ordinary account. `--init-user` only adds a new account; it does not change an existing one. The १२-character password minimum counts Unicode code points; the maximum is १,०२४ UTF-8 bytes. In production, keep the entire provisioning process, including the environment, confidential; commit neither passwords nor databases to the repository.

<a id="स्थानीय-उपयोग-local-development"></a>

## Local development

```sh
java -jar build/auth.jar --local=true --port=8080 --db=accounts.db
```

Open `http://127.0.0.1:8080`. Do not substitute `localhost`: it is a different name for origin and Host security checks. For CLR, run `dotnet build/auth-clr/BhashProgram.dll --local=true --port=8080 --db=accounts.db`; for native, run `./build/auth --local=true --port=8080 --db=accounts.db`. On Windows native, build with `-o build/auth.exe` and run `./build/auth.exe`. This explicit local mode uses cookie `bhash-local-session` without Secure; do not use it on the public internet. Keep the listener on loopback.

In VS Code, open this directory and build with the compiler, then run the executable command above in the integrated terminal. Keep this directory as the working directory so the three static assets are found. To compile and execute directly from the CLI, use `run bhash.project -- --local=true --port=8080 --db=accounts.db`. See [command-line arguments](../../docs/cli.md#command-line-arguments).

<a id="https-पर-चलाना-deployment"></a>

## HTTPS deployment

```sh
./build/auth --port=8080 --origin=https://notes.example.org --db=/srv/bhash-notes/accounts.db
```

Configure a TLS proxy such as Caddy on the same machine with a real domain:

```caddyfile
notes.example.org {
    reverse_proxy 127.0.0.1:8080
}
```

The proxy must preserve the original Host. Do not expose the backend port publicly. Production mode sends the `__Host-bhash-session` cookie with Secure, HttpOnly, SameSite=Lax and Path=/. Sending `X-Forwarded-Proto` cannot alter these rules. Run the application binary for native distribution; generated applications need neither JVM nor .NET.

<a id="अनुरोध-क्रम-request-flow"></a>

## Request flow

1. `GET /session` provides an anonymous session and a CSRF token in JSON. The session ID remains only in the HttpOnly cookie. Keep the token in browser memory.
2. `POST /login` requires JSON `username`/`password`, the correct Origin, cookie and `X-CSRF-Token`. Successful login rotates both secrets.
3. `GET /api/notes` and `POST /api/notes` read/add the account's own notes. Supply `text` in POST JSON. A client-supplied `owner` grants no authorization.
4. `GET /api/admin/users` is exclusive to the `admin` role. Ordinary roles receive 403.
5. `POST /logout` with correct CSRF removes the session and deletes the cookie. GET does not log out.

Every state-changing request requires a CSRF token and exact Origin. Supply both explicitly with `curl` too; this requirement is not limited to browsers. Invalid credentials and absent accounts return the same response. The account limit of five attempts/five minutes applies before hashing. Also configure client/global limits at the proxy.

Sessions live in one process's memory: restarting requires login again. Accounts and notes remain in SQLite. This is not a shared multi-worker session store. On password/role changes, use `उपयोगकर्ताहटाओ` to remove all old sessions. This example provides neither password reset, public signup nor MFA.

<a id="जाँच-tests"></a>

## Tests

```sh
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar test tests --target jvm
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar test tests --target clr
java -jar ../../target/bhash-compiler-0.1.0-SNAPSHOT.jar test tests --target native
```

Repository CI also checks real HTTP login/logout, permission failures, CSRF, SQL parameters, separation of two accounts' data, persistence and native forced GC.
