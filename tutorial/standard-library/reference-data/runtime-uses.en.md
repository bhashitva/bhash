<a id="रनटाइम-में-प्रकारों-का-उपयोग-runtime-usage"></a>

# Runtime usage of types

[हिन्दी संस्करण](runtime-uses.md)

The excerpts below explain library or compiler internals. Their handles, deadlines and resource ownership come from those internals. When writing applications, start with the linked higher-level APIs and their complete examples.

<a id="http-परिवहन"></a>

## HTTP transport

The synchronous transport reads a response through its handle and cleans it up. See the [complete transport implementation](../../../src/main/resources/dev/bhash/stdlib/networking.bhash).

```bhash
संसाधन (उत्तर: जालउत्तरप्रवाह = नया जालउत्तरप्रवाह()) {
    उत्तर.पहचान = जालतंत्र.भेजो(विधि, पता, शीर्ष, शरीर, समयसीमा);
    लिखो(जालतंत्र.स्थिति(उत्तर.पहचान));
}
```

The asynchronous transport manages a long-lived operation by its identifier.

```bhash
फलन वर्तमान(धारा: असमजालप्रवाह) -> पूर्णांक {
    लौटाओ धारा.पहचान;
}
```

The async client's internal operation starts with a cancellation token and end time.

```bhash
स्थिर परिणाम: एचटीटीपीउत्तर = प्रतीक्षा असमजाल.चलाओ(अनुरोध, चिह्न, समाप्ति);
लिखो(परिणाम.स्थिति());
```

<a id="कार्य-अनुसूचक"></a>

## Task scheduler

See the [task scheduler source](../../../src/main/resources/dev/bhash/stdlib/tasks.bhash) and [async tasks tutorial](../../async/README.en.md).

The scheduler starts an await wrapper that respects a cancellation token.

```bhash
स्थिर प्रतीक्षी: प्रतीक्षाकार्य<पूर्णांक> = नया प्रतीक्षाकार्य<पूर्णांक>(गणना, रोक);
कार्यतंत्र.आरम्भ(प्रतीक्षी);
```

When entering an asynchronous resource, the compiler creates a new structured scope.

```bhash
स्थिर सीमा: कार्यसीमा = नया कार्यसीमा();
कार्यतंत्र.सीमाआरम्भ(सीमा);
वर्तमान.आंतरिकसीमा = सीमा;
```

When closing the scope, the compiler first observes the dependent work's result.

```bhash
फलन पूर्णताजाँच(सीमा: कार्यसीमा) -> शून्य {
    सीमा.आंतरिकपरिणामजाँचो();
}
```

The group callback is queued as an independent task and its result is observed.

```bhash
स्थिर समूह: समूहकार्य = नया समूहकार्य(काम);
कार्यतंत्र.आरम्भ(समूह);
प्रतीक्षा समूह;
```

For delays, the scheduler retains both the target time and cancellation.

```bhash
स्थिर सोता: विलंबकार्य = नया विलंबकार्य(१०, रोक);
कार्यतंत्र.आरम्भ(सोता);
प्रतीक्षा सोता;
```

<a id="डेटाबेस-का-पृष्ठभूमि-परिणाम"></a>

## Background database result

The [asynchronous database implementation](../../../src/main/resources/dev/bhash/stdlib/async-database.bhash) creates an awaitable integer result from a raw operation handle.

```bhash
स्थिर पूरा: असमडेटाप्रतीक्षा = नया असमडेटाप्रतीक्षा(पहचान, चिह्न, प्रतिबद्ध, पहलेनिरस्त);
कार्यतंत्र.आरम्भ(पूरा);
स्थिर गिनती: पूर्णांक = प्रतीक्षा पूरा;
```

<a id="http-upgrade-और-websocket"></a>

## HTTP upgrade and WebSocket

In the [HTTP upgrade source](../../../src/main/resources/dev/bhash/stdlib/async-web.bhash), an accepted connection and its remaining bytes become a new stream.

```bhash
संसाधन (धारा: असमसॉकेटधारा = नया असमसॉकेटधारा(खुला, आगमन.बचाखंड)) {
    स्थिर उपलब्ध: बाइटबफ़र = धारा.पढ़ो();
    यदि (उपलब्ध != रिक्त) { लिखो(उपलब्ध.आकार); }
}
```

A WebSocket send slot is closed as a scoped resource. The [session source](../../../src/main/resources/dev/bhash/stdlib/websocket.bhash) creates it after successful send admission.

```bhash
फलन जगहछोड़ो(प्रवेश: वेबसॉकेटप्रेषणप्रवेश) -> शून्य {
    प्रवेश.बंदकरो();
}
```

The upgrade response and subsequent session task are available separately.

```bhash
असमकालिक फलन सत्रचलाओ(उन्नयन: वेबसॉकेटउन्नयन, धारा: द्विदिशधारा, रोक: निरस्तीकरणचिह्न) -> शून्य {
    // HTTP उन्नयन के सभी उत्तर बाइट पहले भेजे जा चुके हैं।
    प्रतीक्षा उन्नयन.चलाओ(धारा, रोक);
}
```
