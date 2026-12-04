<a id="websocket-सर्वर"></a>

# WebSocket server

[हिन्दी संस्करण](websocket.md)

Ordinary web requests and WebSocket connections can share one HTTP/1.1 listener. Ordinary requests go to your `असमवेबचालक`. WebSocket requests pass through `वेबसॉकेटमार्ग` first. After successful checks, the server returns HTTP 101 and starts exchanging messages on that same connection.

<a id="मार्ग-बनाएँ"></a>

## Create routes

```bhash
आयात मानक.वेबसॉकेटमार्ग;
आयात मानक.वेबसॉकेटचालक;
आयात मानक.वेबसॉकेटसंदर्भ;
आयात मानक.वेबसॉकेटसंबंध;
आयात मानक.वेबसॉकेटसंदेश;
आयात मानक.निरस्तीकरणचिह्न;

वर्ग प्रतिध्वनि पालन वेबसॉकेटचालक {
    सार्वजनिक असमकालिक फलन संभालो(संदर्भ: वेबसॉकेटसंदर्भ,
        संबंध: वेबसॉकेटसंबंध, चिह्न: निरस्तीकरणचिह्न) -> शून्य {
        जबतक (सत्य) {
            स्थिर संदेश: वेबसॉकेटसंदेश = प्रतीक्षा संबंध.पाओ(चिह्न);
            यदि (संदेश.प्रकार == "बंद") { लौटाओ; }
            यदि (संदेश.प्रकार == "पाठ") {
                प्रतीक्षा संबंध.पाठभेजो(संदेश.पाठ्यांश, चिह्न);
            } अन्यथा {
                प्रतीक्षा संबंध.बाइटभेजो(संदेश.बाइटें, चिह्न);
            }
        }
    }
}
```

Register a handler with `मार्ग.जोड़ो("/echo/:नाम", सत्रप्रबंधकमान, भूमिका, नया प्रतिध्वनि())`. If a subprotocol is required, pass its name between role and handler. The client proposal must contain that exact case-sensitive name. Start the listener with `प्रतीक्षा श्रोता.उन्नयनचलाओ(एचटीटीपीचालक, मार्ग)`.

The [complete server example](../examples/websocket/server.bhash) creates a local test session. The [independent client test](../examples/websocket/verify.py) accepts a compiled server for any supported target through its launch command. The example's local session and printed session line are test-only. Public use requires an HTTPS/WSS proxy and secure session cookie. Configure the proxy to forward HTTP/1.1 Upgrade.

<a id="संबंध-का-जीवनचक्र"></a>

## Connection lifecycle

- `पाओ` returns a complete text or binary message. The server combines fragments, validates UTF-8 and handles Ping/Pong. Closing messages expose status/reason through `कोड` and `पाठ्यांश`. A Close without status has `कोड` zero.
- Await task results from `पाठभेजो` and `बाइटभेजो`. One read and one send can be active at a time. Binary sends copy the buffer for transmission.
- `बंदकरो()` starts normal closure. `बंदकरो(कोड, कारण)` sends your valid code and UTF-8 reason. Disconnection gives pending work an error or cancellation.
- Upgrade requires one trusted `Origin`, a valid session cookie and the route's role. Session expiry/revocation closes with 1008. The handler decides message-level business authorization.
- Limits are 256 KiB per message and 128 fragments per fragmented message. Incomplete frames, stalled messages and waiting for Pong have deadlines. Normal closure waits at most three seconds for the client's Close.

<a id="कनेक्शन-की-क्षमता"></a>

## Connection capacity

`वेबसॉकेटमार्ग()` defaults to eight active upgrades per route collection. `वेबसॉकेटमार्ग(सीमा)` chooses 1 through 63. At capacity, valid new upgrades receive HTTP 503. Ending a connection releases its slot.

Open WebSockets also count against the [async HTTP server](async-http-server.en.md) total connection limit. Keep upgrade capacity below total capacity to leave room for ordinary HTTP requests. The example permits 48 total connections and 32 WebSockets; open WebSockets can occupy at most 32 slots.

```bhash
स्थिर सर्वर: असमएचटीटीपीसर्वर = नया असमएचटीटीपीसर्वर("127.0.0.1",८०८०,१००००,४८);
स्थिर उन्नयन: वेबसॉकेटमार्ग = नया वेबसॉकेटमार्ग(३२);
```

<a id="अपना-परिवहन-जोड़ें"></a>

## Add your own transport

`वेबसॉकेटसंबंध` takes a `द्विदिशधारा`. `पढ़ो()` returns a new byte chunk of at most 8 KiB; `रिक्त` means no bytes currently available, and a zero-length buffer means EOF. `भेजो(खंड)` returns the accepted prefix byte count; zero means retry later. Both return immediately. `बंदकरो()` releases stream resources and is safe to repeat. `वेबसॉकेटसंबंध.चलाओ` releases the transport on completion.

The [memory-stream example](../examples/websocket/stream.bhash) runs this same session without networking. The same Bhash implementation runs on JVM, .NET and native. HTTP/1.1 has a built-in socket transport. HTTP/2 Extended CONNECT is available through a separate [TLS gateway and exercise](../deploy/http2-websocket/README.en.md), translating HTTP/2 streams into private HTTP/1.1 Upgrade connections.

The [shared task-board exercise](../examples/live-task-board/README.en.md) shows two browsers observing changes to one board over HTTPS/WSS.

[RFC 6455](https://www.rfc-editor.org/rfc/rfc6455.html)
