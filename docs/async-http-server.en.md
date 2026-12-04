<a id="असमकालिक-http-सर्वर"></a>

# Asynchronous HTTP server

[हिन्दी संस्करण](async-http-server.md)

`मानक.असमएचटीटीपीसर्वर` lets another request advance while one waits for a database or network response. One Bhash dispatcher runs all tasks. A handler doing lengthy CPU work or using a blocking API can still block the other handlers.

<a id="चालक-और-मार्ग"></a>

## Handlers and routes

- `असमवेबचालक.संभालो(अनुरोध, चिह्न)` returns `कार्यफल<वेबउत्तर>`. An implementing `असमकालिक फलन` returns `वेबउत्तर` in source. Pass the request's `चिह्न` to awaited HTTP/database operations.
- `असमवेबअनुप्रयोग.जोड़ो(विधि, पथ, चालक)` registers a route. `समजोड़ो` registers an existing `वेबचालक`. Path values, HEAD fallback to GET and 404/405 follow the ordinary router.
- Create a server with `असमएचटीटीपीसर्वर(पता, पोर्ट[, चालकमिलीसेकंड[, संबंधसीमा]])`. `पोर्ट()` returns its actual port. `प्रतीक्षा सर्वर.चलाओ(चालक[, चिह्न])` owns the server until all active requests finish cleanup. Put the server in `संसाधन`. `रोको()` stops accepting and cancels active requests.
- `असमसुरक्षितवेब(सत्रप्रबंधक, चालक)` applies existing Host, Origin and CSRF policy before the handler. Recheck authorization immediately before protected mutations, especially after intervening `प्रतीक्षा`.

<a id="कनेक्शन-और-समयसीमा"></a>

## Connections and deadlines

HTTP/1.0 and HTTP/1.1 requests, fixed Content-Length, a 1 MiB body limit and one request per connection are supported. A server defaults to 16 active connections. The fourth constructor argument sets the limit from 1 to 64. Open WebSockets count toward the same limit. All servers and their listeners share 128 socket slots per process. Additional connections use the OS listen backlog. Socket readiness is checked at short intervals, allowing the dispatcher to run other tasks.

Request reading and response sending have separate 10-second deadlines. The default handler deadline is 10 seconds. After handler timeout and completed cleanup, an open connection receives 504. Once the complete request arrives, TCP read-side EOF during a waiting handler means request abandonment. Clients waiting for a response must therefore keep their write side open. Normally closed or cancelled tasks complete resource cleanup.

The API is the same on JVM, desktop .NET and supported native targets. Browser targets cannot open listening sockets. Use a trusted reverse proxy for public HTTPS. This milestone supports buffered HTTP requests/responses only.

<a id="उदाहरण"></a>

## Example

[`server.bhash`](../examples/async-web/server.bhash) demonstrates a waiting request, UTF-8 response and SQLite route on a loopback server. [`verify.py`](../examples/async-web/verify.py) starts a precompiled server and verifies that a second request completes before the SQLite lock is released.
