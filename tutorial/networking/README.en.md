<a id="http--https-से-संपर्क-networking"></a>

# HTTP / HTTPS networking

[हिन्दी संस्करण](README.md)

This reference tutorial demonstrates HTTP requests/responses, headers, bodies, timeouts, redirects and TLS certificate verification. One Bhash API runs on JVM, CLR and native Linux/Windows/macOS. See the [reference](../../docs/networking.md) for all contracts and limits.

<a id="अनुरोध-और-उत्तर-request-and-response"></a>

## Request and response

`एचटीटीपी.पाओ` (GET) retrieves the complete response. Status 404 or 500 is still an ordinary HTTP response; connection/TLS failures produce `अपवाद`.

```bhash
आयात मानक.एचटीटीपी;
फलन मुख्य() -> शून्य {
    प्रयास {
        स्थिर उ: मानक.एचटीटीपीउत्तर = एचटीटीपी.पाओ("https://example.com/");
        लिखो(उ.स्थिति());
        लिखो(उ.अंतिमपता());
        लिखो(उ.पाठ्यांश());
        लिखो(उ.सामग्री().आकार);
        प्रत्येक (उ.शीर्षमान("Content-Type") में व: पाठ) { लिखो(व); }
    } पकड़ो (ग: अपवाद) { लिखो(ग.संदेश); }
}
```

`स्थिति` returns the status number. `अंतिमपता` gives the URI after redirects. `पाठ्यांश` strictly decodes UTF-8, rejecting other encodings/invalid UTF-8. `सामग्री` returns raw byte buffers. `शीर्षमान` returns a new list of all values, case-insensitively; missing headers yield an empty list. Responses are fully buffered and need no `बंदकरो`.

<a id="अनुरोध-बनाना-request-builder"></a>

## Request builder

Give a method and full URI to `नया एचटीटीपीअनुरोध`. `एचटीटीपी.भेजो` sends it. `/echo` below must be your own server returning the submitted body; replace the example address.

```bhash
आयात मानक.एचटीटीपी;
आयात मानक.एचटीटीपीअनुरोध;
फलन मुख्य() -> शून्य {
    स्थिर अ: एचटीटीपीअनुरोध = नया एचटीटीपीअनुरोध("POST","http://127.0.0.1:8080/echo");
    अ.पाठरखो("नमस्ते, भारत😀");
    अ.शीर्षजोड़ो("X-Tag","first");
    अ.शीर्षजोड़ो("X-Tag","second");
    अ.शीर्षरखो("Content-Type","text/plain; charset=utf-8");
    अ.समयसीमा = ५०००;
    अ.अनुसरणसीमा = ३;
    स्थिर उ: मानक.एचटीटीपीउत्तर = एचटीटीपी.भेजो(अ);
    लिखो(उ.स्थिति(),उ.पाठ्यांश());
}
```

`पाठरखो` creates UTF-8 bytes and sets text/plain Content-Type. `शीर्षजोड़ो` preserves earlier values with that name. `शीर्षरखो` replaces all existing values. Names are case-insensitive. CR/LF, non-ASCII request headers and transport-controlled headers such as Host/Content-Length are rejected. If needed, replace Content-Type after setting JSON text:

```bhash
आयात मानक.एचटीटीपी;
आयात मानक.एचटीटीपीअनुरोध;
आयात मानक.जेसन;
फलन मुख्य() -> शून्य {
    स्थिर अ: एचटीटीपीअनुरोध = नया एचटीटीपीअनुरोध("POST","http://127.0.0.1:8080/echo");
    स्थिर वस्तु: मानचित्र<पाठ,सर्ववस्तु> = नया मानचित्र<पाठ,सर्ववस्तु>{"नाम":"भारत😀"};
    अ.पाठरखो(जेसन.पाठबनाओ(वस्तु));
    अ.शीर्षरखो("Content-Type","application/json; charset=utf-8");
    स्थिर उत्तर: सर्ववस्तु = जेसन.पढ़ो(एचटीटीपी.भेजो(अ).पाठ्यांश());
    लिखो(जेसन.पाठबनाओ(उत्तर));
}
```

<a id="बाइनरी-सामग्री-binary-body"></a>

## Binary body

`बाइटरखो` sends byte buffers, preserving zero and bytes 128–255. It sets no Content-Type itself.

```bhash
आयात मानक.एचटीटीपी;
आयात मानक.एचटीटीपीअनुरोध;
फलन मुख्य() -> शून्य {
    स्थिर ब: बाइटबफ़र = नया बाइटबफ़र(३);
    ब[०] = परिवर्तित<बाइट>(०); ब[१] = परिवर्तित<बाइट>(१२८); ब[२] = परिवर्तित<बाइट>(२५५);
    स्थिर अ: एचटीटीपीअनुरोध = नया एचटीटीपीअनुरोध("PUT","http://127.0.0.1:8080/echo");
    अ.बाइटरखो(ब); अ.शीर्षरखो("Content-Type","application/octet-stream");
    स्थिर उ: मानक.एचटीटीपीउत्तर = एचटीटीपी.भेजो(अ);
    लिखो(उ.सामग्री().आकार);
}
```

Requests and each response are limited to 8 MiB. This initial version provides neither streaming downloads nor automatic gzip decompression. Large files would need a separate future streaming API.

<a id="uri-घटक-कूटित-करना-percent-encoding"></a>

## Percent encoding

`कूटित` encodes a query value or path segment as UTF-8 percent encoding. Do not encode a complete URL; `/`, `:` and `?` would also be encoded.

```bhash
आयात मानक.एचटीटीपी;
फलन मुख्य() -> शून्य {
    स्थिर खोज: पाठ = एचटीटीपी.कूटित("भारत + भाषा😀");
    लिखो("https://example.com/search?q="+खोज);
}
```

`समयसीमा` defaults to 10,000 milliseconds total, covering all redirect hops and response reads. `अनुसरणसीमा` defaults to 5; zero returns the original 3xx response. 301/302 turn POST into GET; 303 turns every method except HEAD into GET. 307/308 retain original method/body.

Cross-origin redirects remove custom headers; non-GET/HEAD bodies are not automatically forwarded to another origin. HTTPS-to-HTTP downgrade is rejected. TLS 1.2+ always checks chain, hostname and dates; there is no disable switch.

<a id="उत्तर-का-परीक्षण-response-test-double"></a>

## Response test double

`एचटीटीपीउत्तर` constructs responses in tests without a server:

```bhash
आयात मानक.एचटीटीपीउत्तर;
आयात मानक.पाठ्य;
आयात मानक.परीक्षण;
फलन मुख्य() -> शून्य {
    स्थिर उ: एचटीटीपीउत्तर = नया एचटीटीपीउत्तर(२००,"https://example.com/",नया सूची<पाठ>{"x-tag","one","X-Tag","two"},पाठ्य.यूटीएफ८("ठीक😀"));
    परीक्षण.बराबर(२००,उ.स्थिति()); परीक्षण.बराबर("ठीक😀",उ.पाठ्यांश());
    परीक्षण.बराबर(२,उ.शीर्षमान("x-tag").आकार);
}
```

The complete CLI example is [client.bhash](../../examples/networking/client.bhash); set its URI through `--url=https://example.com/`. [validation.test.bhash](../../examples/networking/validation.test.bhash) runs without networking. Synchronous HTTP remains unsupported in the browser runner; `भेजो`/`पाओ` throw explicit exceptions without fetching. Browser support needs a future asynchronous API and host/CORS policy.

Request fields `विधि`, `पता`, `समयसीमा`, `अनुसरणसीमा`, `शीर्ष` and `सामग्री` are mutable, for example `अ.विधि = "PATCH";` and `अ.पता = "https://example.com/api";`. Even direct header-list mutation is revalidated by `भेजो` for structure/values.

For fetching JSON over HTTP, saving in SQLite, reading offline and observing rollback, see the [combined HTTP + SQLite example](../http-sqlite/README.en.md).
