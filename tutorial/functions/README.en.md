<a id="फलन-मान-लैम्ब्डा-और-संवृतियाँ-function-values-lambdas-and-closures"></a>

# Function values, lambdas and closures

[हिन्दी संस्करण](README.md)

Functions can now be stored in variables, passed as arguments and returned as results. A separate interface and class are therefore unnecessary for each small callback. The feature uses shared type checking and lowering for JVM, .NET and native targets. It does not automatically start asynchronous execution or a new thread.

<a id="फलन-का-प्रकार-function-type"></a>

## Function type

`फलन(पूर्णांक, पाठ) -> तार्किक` takes two arguments and returns a boolean. Parameter names are omitted from the type. `फलन() -> शून्य` takes no arguments and returns no result. Argument order/count and result type form the signature. Identical signatures at different locations denote the same type; types do not convert automatically through variance.

```bhash
फलन दुगुना(अंक: पूर्णांक) -> पूर्णांक { लौटाओ अंक * २; }
फलन मुख्य() -> शून्य {
    स्थिर क: फलन(पूर्णांक) -> पूर्णांक = दुगुना;
    लिखो(क(५));
}
```

`दुगुना` is its value; `दुगुना(५)` calls it immediately. Here `क(५)` returns `१०`. The compiler rejects incorrect argument counts, types or result types.

<a id="अनाम-फलन-lambda"></a>

## Lambda

A lambda creates a function without a name. This version requires explicit types for every parameter and the result. Its body is an ordinary block; use `लौटाओ` for a result.

```bhash
स्थिर बढ़ाओ: फलन(पूर्णांक) -> पूर्णांक =
    फलन(अंक: पूर्णांक) -> पूर्णांक { लौटाओ अंक + ३; };
लिखो(बढ़ाओ(५));
```

Place this snippet in `मुख्य`. Its result is `८`. Parameters are immutable, like ordinary function parameters. To change one, create a separate `मान` variable from it.

<a id="प्रतिपुष्टि-और-उच्चतर-फलन-callback-and-higher-order-function"></a>

## Callback and higher-order function

```bhash
फलन लगाओ(क: फलन(पूर्णांक) -> पूर्णांक, अंक: पूर्णांक) -> पूर्णांक {
    लौटाओ क(अंक);
}
```

Pass `दुगुना` or a suitable lambda to `लगाओ`. A callback runs in the same execution flow as an ordinary call. Exceptions reach the caller through normal `प्रयास` / `पकड़ो` / `अंततः` rules. Existing callback interfaces have no automatic conversion; write a small adapter class for them.

<a id="परिवेश-को-जीवित-रखना-closure-and-capture"></a>

## Closure and capture

```bhash
फलन गिनकबनाओ(आरंभ: पूर्णांक) -> फलन() -> पूर्णांक {
    मान गिनती: पूर्णांक = आरंभ;
    लौटाओ फलन() -> पूर्णांक {
        गिनती = गिनती + १;
        लौटाओ गिनती;
    };
}
```

A closure remembers outer local bindings used in its body. `गिनती` remains alive after `गिनकबनाओ` returns. Two callbacks capturing the same binding share the same mutable storage; outside changes are visible inside and vice versa. Separate `गिनकबनाओ` calls have independent counters.

`स्थिर` bindings and parameters are captured by value. Object references do not copy the object; they reference the same object. A `स्थिर` binding cannot change, but the object's mutable fields can. Nested closures retain outer captures. `यह` and enclosing-class members are also available; private/protected access follows enclosing-class rules.

<a id="संग्रह-और-लूप-collections-and-loop-bindings"></a>

## Collections and loop bindings

Callbacks can be stored in lists, maps, arrays or object fields. In an array type, parenthesize the entire function type: `(फलन() -> पूर्णांक)[]`. `फलन() -> पूर्णांक[]` instead means a function returning an integer array.

Each `प्रत्येक` iteration creates a separate immutable binding. In the example, callbacks capturing `अंक` return `१`, `४`, `९` respectively. If all callbacks capture one mutable variable declared outside the loop, they see the later value of that same binding.

<a id="सफाई-और-त्रुटियाँ-lifetime-and-errors"></a>

## Lifetime and errors

The native collector traces captures, shared mutable cells, nested environments and cycles. Users do not allocate/free memory manually. Reachable callbacks keep captures alive; cyclic closures can be collected after all references disappear. Capturing a file/database resource may extend its object lifetime, but leaving a `संसाधन` block still calls `बंदकरो()`. Do not use a closed resource later through a callback.

Calling a `रिक्त` function value produces the ordinary null-reference error. Reassigning a `स्थिर` capture is a compile-time error, as is assigning a function with a different signature. For overloaded named functions, use an explicitly typed lambda to call the correct overload. Generic global function specializations such as `पहचान<पाठ>` can be values. There is no separate bound-method-reference syntax: write `फलन()->पूर्णांक { लौटाओ वस्तु.गिनो(); }`. For direct `आधार` dispatch inside a lambda, put a helper method in the enclosing class and call it.

<a id="पूरा-उदाहरण-चलाना-running-the-example"></a>

## Running the example

[callbacks.bhash](callbacks.bhash) is a complete program with no imports required. Run from the repository root:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/functions/callbacks.bhash --target jvm
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/functions/callbacks.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/functions/callbacks.bhash --target native
```

Native requires the supported SDK/toolchain. Expected output is in [callbacks.expected.txt](callbacks.expected.txt). These examples make no asynchronous-scheduling, parallelism or thread-safety claims; those are separate milestones.
