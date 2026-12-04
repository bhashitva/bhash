<a id="असमकालिक-फलन-और-कार्यफल"></a>

# Asynchronous functions and tasks

[हिन्दी संस्करण](README.md)

Asynchronous execution lets a program run other ready work while waiting. Bhash functions run on one execution thread. This feature does not automatically parallelize CPU-heavy work.

<a id="फलन-को-रोककर-बाद-में-आगे-बढ़ाना"></a>

## Suspend a function and resume later

Prefix functions with `असमकालिक`. The declared result type describes the value returned by the body; calling returns `कार्यफल<T>` (Task). Its body runs on the next available turn.

```bhash
असमकालिक फलन दोगुना(अंक: पूर्णांक) -> पूर्णांक {
    प्रतीक्षा मानक.कार्य.विलंब(१०);
    लौटाओ अंक * २;
}

असमकालिक फलन मुख्य() -> शून्य {
    स्थिर उत्तर: कार्यफल<पूर्णांक> = दोगुना(२१);
    लिखो("काम आरम्भ हुआ");
    लिखो(प्रतीक्षा उत्तर);
}
```

Await gives other ready work a turn even when its task already completed. Tasks can be awaited repeatedly; failure rethrows the original exception. `कार्यफल<शून्य>` has no result. Store, return or await function task results; silently discarding one is a compiler error.

`प्रतीक्षा अ + ब` means `(प्रतीक्षा अ) + ब`. Constructors and ordinary synchronous functions cannot await. Async programs use entry point `असमकालिक फलन मुख्य() -> शून्य`.

<a id="समय-और-दूसरे-कार्यों-को-अवसर-देना"></a>

## Time and yielding

`मानक.कार्य.विलंब(मिलीसेकंड)` delays without blocking the execution thread. Durations range from ० through २१४७४८३६४७ milliseconds, measured from invocation; actual resumption may be later because of ready tasks/cleanup.

Yield with `प्रतीक्षा मानक.कार्य.छोड़ो();`. Use it at suitable intervals in long computations. Infinite loops without awaits do not give cooperative cancellation a turn either.

<a id="निरस्तीकरण-और-समयसीमा"></a>

## Cancellation and deadlines

A cancellation source requests; its token observes. Requests do not forcibly kill threads. `चिह्न.जाँचो()` accepts cancellation at a safe point.

```bhash
आयात मानक.निरस्तअपवाद;

असमकालिक फलन मुख्य() -> शून्य {
    संसाधन (स्रोत: निरस्तीकरणस्रोत = नया निरस्तीकरणस्रोत()) {
        स्थिर काम: कार्यफल<शून्य> = मानक.कार्य.विलंब(१०००, स्रोत.चिह्नलो());
        स्रोत.निरस्तकरो();
        प्रयास { प्रतीक्षा काम; }
        पकड़ो (दोष: निरस्तअपवाद) { लिखो("काम निरस्त हुआ"); }
    }
}
```

`नया निरस्तीकरणस्रोत(१०००)` sets a one-second deadline. Expiry raises `मानक.समयसीमाअपवाद`, distinct from ordinary cancellation. Monotonic time keeps duration independent of wall-clock changes. A linked `नया निरस्तीकरणस्रोत(पूर्वचिह्न)` also observes its parent's requests.

`मानक.कार्य.वर्तमानचिह्न()` returns the current task-lifetime token. Delays without explicit tokens join that lifetime. Source `बंदकरो()` unregisters; it does not automatically cancel. Previously issued requests remain observable on tokens.

To cancel only your wait, use `प्रतीक्षा कार्यफल.साथप्रतीक्षा(चिह्न)`. The original task is not cancelled; its owner retains its lifetime and waits for completion before leaving.

<a id="संसाधन-और-सफ़ाई"></a>

## Resources and cleanup

Structured lifetime prevents functions from completing before their started tasks finish. Resource scopes also join children before closing resources. Escaping exceptions request child cancellation. Dropping a task binding does not create detached, uncontrolled background work.

For async disposal, `बंदकरो()` itself returns a task:

```bhash
वर्ग साधन {
    सार्वजनिक असमकालिक फलन बंदकरो() -> शून्य {
        प्रतीक्षा मानक.कार्य.विलंब(१);
        लिखो("सफ़ाई पूरी");
    }
}

असमकालिक फलन मुख्य() -> शून्य {
    असमकालिक संसाधन (स: साधन = नया साधन()) {
        लिखो("संसाधन उपयोग में है");
    }
}
```

Cleanup runs once. Its task chain is shielded from lifetime cancellation so necessary closure is not skipped. Explicit cancelled tokens are still checked. Cleanup exceptions replace pending returns/exceptions as ordinary `अंततः` does. Catch/finally can await; returning from finally remains invalid. GC does not automatically close resources.

<a id="लक्ष्य-और-सीमाएँ"></a>

## Targets and limits

JVM, .NET and native share ordering/exception rules. Native suspended locals live safely on the heap and precise GC finds them. Browser entry points run tasks without blocking JavaScript. Stop first requests cooperative cancellation; if unresponsive, the worker terminates after one second. Forced termination cannot guarantee cleanup.

Applications normally permit at most १०२४ live tasks, with ३२ extra cleanup slots. Exhaustion is catchable. Synchronous HTTP/database calls remain synchronous; placing them in an async function does not make them nonblocking. Async HTTP/database transport was a separate subsequent milestone; see the [async I/O tutorial](../async-io/README.en.md).

See the [approved design](../../docs/async-await-design.md) for complete decisions and GC contracts.

<a id="कार्यसमूह-और-तैयार-परिणाम-task-groups-and-settled-results"></a>

## Task groups and settled results

`मानक.कार्यसमूह.चलाओ()` accepts `फलन()->कार्यफल<शून्य>`. The callback runs queued; the group's result arrives after all children finish. Await the group; starting children and dropping them creates no separate background lifetime.

```bhash
प्रतीक्षा मानक.कार्यसमूह.चलाओ(असमकालिक फलन()->शून्य {
    स्थिर पहला: कार्यफल<शून्य> = मानक.कार्य.विलंब(१०);
    स्थिर दूसरा: कार्यफल<शून्य> = मानक.कार्य.विलंब(२०);
    प्रतीक्षा पहला;
    प्रतीक्षा दूसरा;
});
```

`कार्यफल<पूर्णांक>.पूरा(४२)` creates an already successful task; `कार्यफल<पूर्णांक>.असफल(नया अपवाद("दोष"))` an already failed one. `मानक.कार्य.पूरा()` returns successful void work. Awaiting these still yields to other ready work. There is no public promise resolver for later completion yet.
