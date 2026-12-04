<a id="साझा-कार्यपट"></a>

# Shared task board

[हिन्दी संस्करण](README.md)

Alice and Bob see the same task board. When Alice adds a task, it appears in Bob's browser within moments. When Bob completes it, Alice sees its new state. Charlie has a separate board; his account cannot access the first board's data or notifications.

<a id="१-संकलन-और-स्थानीय-अभ्यास"></a>

## 1. Compilation and local practice

Build the compiler JAR and compile the board from the repository root. This example selects JVM.

```sh
mvn -DskipTests package
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile \
  examples/live-task-board/bhash.project --target jvm -o target/live-task-board.jar
```

Set three distinct passwords in the shell running the server, each with at least १२ characters. The values below are for local practice; use your own secrets on a public server.

```sh
export BHASH_BOARD_ALICE_PASSWORD='alice-local-example'
export BHASH_BOARD_BOB_PASSWORD='bob-local-example'
export BHASH_BOARD_CHARLIE_PASSWORD='charlie-local-example'
java -jar target/live-task-board.jar --local=true --port=8080 \
  --assets=examples/live-task-board --db=target/live-board.db
```

Open the [local board](http://127.0.0.1:8080) in two independent browser profiles. Log in as `alice` in one and `bob` in the other. Wait for **लाइव · जुड़े हुए** (live · connected) in both. Add a task as Alice and mark it complete as Bob. In a third profile, log in as `charlie` to see the studio's separate board. Two private-window tabs often share one cookie store.

For .NET, select `--target clr -o target/live-task-board-clr` and run `dotnet target/live-task-board-clr/BhashProgram.dll`. For native, select `--target native -o target/live-task-board` and run the resulting executable. On Windows, include `.exe` in the native output name. Server arguments are identical for all three targets. The `export` commands above are for Bash/WSL. In PowerShell, set environment variables using a form such as `$env:BHASH_BOARD_ALICE_PASSWORD = 'alice-local-example'`.

<a id="२-https-और-wss"></a>

## 2. HTTPS and WSS

[Linux deployment practice with Caddy, Nginx and Apache](deployment.en.md)

The server listens only on loopback. Use a trusted reverse proxy on the same machine for TLS. For example, configure Caddy with your real DNS name:

```caddy
board.example.org {
    reverse_proxy 127.0.0.1:8080
}
```

Pass `--origin=https://board.example.org --port=8080` to Bhash and remove `--local=true`. The proxy must preserve the browser's Host and Origin and forward WebSocket to Bhash as HTTP/1.1 Upgrade. HTTPS mode uses a `Secure`, `HttpOnly`, `SameSite=Lax` session cookie. Include neither passwords nor session cookies in request logs. The demo uses one Bhash process. Membership is fixed by the example and server restart ends login sessions. Tasks remain in the database. [Caddy reverse proxy](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy) · [Bhash WebSocket guide](../../docs/websocket.en.md)

<a id="३-बदलाव-कैसे-पहुँचता-है"></a>

## 3. How changes arrive

1. In [server registration](src/main.bhash), `असमवेबअनुप्रयोग` handles HTTP routes and `वेबसॉकेटमार्ग` opens `/live/:board` on the same listener. The session library checks Host, Origin, cookie and role. The [board controller](src/board.bhash) also checks account membership in that specific board.
2. New tasks arrive through `POST /api/boards/:board/tasks`. To complete or reopen one, the browser sends `PATCH /api/boards/:board/tasks/:id`. JSON fields and CSRF tokens are checked. [Storage](src/storage.bhash) saves the task and increasing board version in one transaction using parameterized SQL.
3. The server notifies changes only after `प्रतीक्षा लेन.सहेजो(चिह्न)` confirms commit. Each browser's send is a separate task. If more changes occur meanwhile, a slow client may receive the latest version; every intermediate version need not be sent. If commit acknowledgment is lost, reread the list to check persisted state. The browser does not automatically resubmit the change.
4. The [browser](app.js) first receives `{"v":1,"type":"ready"}`, then reads the current list over HTTP. The next `changed` notification contains the board and version. The browser rereads the full list only for a newer version. On reconnection, rereading after a new `ready` recovers missed changes.
5. File-backed SQLite is the default. For a separate PostgreSQL database, pass `--provider=postgresql`. Configure the connection with `BHASH_PG_HOST`, `BHASH_PG_PORT`, `BHASH_PG_DATABASE`, `BHASH_PG_USER`, `BHASH_PG_PASSWORD`, `BHASH_PG_SSLMODE` and `BHASH_PG_CA`. The default SSL policy is `verify-full`. Both providers apply migrations before the server starts listening.

<a id="४-ब्राउज़र-और-tls-परीक्षण"></a>

## 4. Browser and TLS tests

On Linux, provide Python 3.11 or later, OpenSSL and `libnss3-tools`. Run from the repository root:

```sh
python -m pip install playwright==1.58.0
python -m playwright install --with-deps chromium
python examples/live-task-board/verify.py java -jar target/live-task-board.jar
```

Each test run creates a new local certificate authority, trusted only by the temporary Chromium profile; HTTPS verification remains enabled. Three browser sessions with separate cookie stores log in over HTTPS and establish real WSS connections. The test checks frames/screens for both shared clients, isolation of the other board, CSRF rejection, rolled-back transactions, the list after reconnection and closure of the old socket on logout. For .NET or native builds, pass the appropriate executable and arguments in the final command. [CI](../../.github/workflows/live-task-board.yml) runs SQLite on all three targets and PostgreSQL on JVM.
