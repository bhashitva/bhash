<a id="भाष-में-http2-पर-websocket"></a>

# WebSocket over HTTP/2 in Bhash

[हिन्दी संस्करण](README.md)

This exercise runs ordinary HTTP requests and multiple WebSockets over one HTTPS connection. The gateway handles TLS and HTTP/2. For each accepted WebSocket, it opens a separate HTTP/1.1 Upgrade connection to the Bhash server on the same machine. Bhash's existing `वेबसॉकेटमार्ग` checks cookie, Origin, role and subprotocol. Application handlers, message frames and session cleanup retain their existing behavior on all three compilation targets. [RFC 8441](https://www.rfc-editor.org/rfc/rfc8441.html) · [Bhash WebSocket guide](../../docs/websocket.en.md)

<a id="१-स्वचालित-अभ्यास"></a>

## 1. Automated exercise

On Linux or WSL, provide Python 3.11+, OpenSSL, Java and Maven. Run from the repository root:

```sh
python3 -m venv .venv-http2
. .venv-http2/bin/activate
python -m pip install -r deploy/http2-websocket/requirements.txt
mvn -DskipTests package
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile \
  examples/websocket/server.bhash --target jvm -o target/http2-echo.jar
python examples/websocket/verify_http2.py java -jar target/http2-echo.jar
```

The test creates a temporary TLS certificate and the client trusts that same certificate. The client selects ALPN `h2` and waits for `SETTINGS_ENABLE_CONNECT_PROTOCOL=1`. After opening two WebSocket streams, it stalls the response window of one. On the same connection, health requests, Hindi text on the second WebSocket and Ping/Pong continue. The second WebSocket continues even after resetting the stalled stream. The test also checks responses to invalid authority, Origin, cookie and version.

For .NET, select `--target clr -o target/http2-echo-clr` and pass `dotnet target/http2-echo-clr/BhashProgram.dll` to the test. For native, select `--target native -o target/http2-echo` and pass the resulting executable. [CI checks for all three targets](../../.github/workflows/websocket-http2.yml)

<a id="२-अपने-भाष-ऐप-के-आगे-प्रवेशद्वार-लगाएँ"></a>

## 2. Put the gateway in front of your Bhash application

Run the [shared task board](../../examples/live-task-board/README.en.md) or another Bhash WebSocket application at `127.0.0.1:8080`. Configure its session manager with a public Origin such as `https://board.example.org:8443`, using your real name and port. Supply the gateway with that same authority and a TLS certificate for that name.

```sh
python deploy/http2-websocket/gateway.py \
  --authority board.example.org:8443 --backend-port 8080 \
  --bind 0.0.0.0 --port 8443 --cert fullchain.pem --key privkey.pem
```

External clients should reach only the gateway. Keep the application's HTTP port private. The gateway always connects to the configured port on `127.0.0.1`; the client's `:authority` does not select another server address. This gateway accepts ALPN `h2` over TLS. Clients must support RFC 8441. Retain the existing HTTPS reverse-proxy path for older HTTP/1.1 clients. The gateway is a separate process, so it adds no JVM/.NET dependency to native application executables.

<a id="३-एक-websocket-धारा-कैसे-खुलती-है"></a>

## 3. How a WebSocket stream opens

1. The client sends `CONNECT` with `:protocol = websocket`, `:scheme`, `:authority` and `:path`, plus Origin, session cookie, version 13 and optionally a subprotocol proposal.
2. The gateway validates HTTPS authority and headers. It generates a separate WebSocket key for the private HTTP/1.1 connection. Only after checking the Bhash server's `101` and correct acceptance does it send HTTP/2 `200` to the client. The HTTP/2 response omits HTTP/1.1 key, acceptance and Upgrade headers.
3. WebSocket frames travel within HTTP/2 DATA. Each stream tracks its own flow window. The gateway returns the shared connection window so one stalled stream does not block the others. Reset closes only that stream's private socket.
4. Ordinary HTTP requests may use the same connection. Ordinary HTTP bodies are limited to 1 MiB. The example gateway accepts at most 16 streams per connection and 16 active HTTP/2 connections in total. The Bhash server's own admission limits also apply.

This HTTP/2 gateway serves one fixed Bhash application and authority. Multi-application routing, HTTP/3 and WebSocket compression are separate capabilities. [HTTP/2 streams and flow control](https://www.rfc-editor.org/rfc/rfc9113.html#section-5)
