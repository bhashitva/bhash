<a id="३-फलन-और-संग्रह-functions-and-collections"></a>

# 3. Functions and collections

[हिन्दी संस्करण](03-functions-and-collections.md)

[Safer everyday programming](../tutorial/safer-everyday/README.en.md) has runnable examples of local type inference, generic methods, and their constraints.

[← Previous chapter](02-values-and-flow.en.md) · [Contents](README.en.md) · [Next chapter →](04-modeling.en.md)

A total alone does not tell you which tasks remain. First keep task names in a collection. Then put the counting rule in a function so that the console, tests, and a future web service can call the same rule.

```bhash
फलन बाकी(कुल: पूर्णांक, पूरे: पूर्णांक) -> पूर्णांक {
    लौटाओ कुल - पूरे;
}
```

The parentheses contain parameters. The value returned by `लौटाओ` must match the declared type. To run this function, call `लिखो(बाकी(६,४));` from a `मुख्य`. A name declared inside the function is visible within its block. In the [functions exercise](../lessons/05-functions/README.en.md), run the same rule with several inputs.

<a id="सही-संग्रह-चुनें-collections"></a>

## Choose the right collection

| Requirement | Type |
| --- | --- |
| A fixed number of slots | An array such as `पूर्णांक[]` |
| Add tasks and read them in order | A growable list such as `सूची<पाठ>` |
| Find a task directly by identifier | A key-value map such as `मानचित्र<पूर्णांक,पाठ>` |
| Keep each member once | A [set such as `समुच्चय<पाठ>`](../tutorial/standard-library/09-sets.en.md) |

The first position is `०`. To read in order, write `प्रत्येक (कामों में नाम: पाठ)`. Test an empty list before making decisions based on its size. Run the [arrays lesson](../lessons/07-arrays/README.en.md), [lists and maps lesson](../lessons/08-collections/README.en.md), and [multi-file collections example](../examples/collections/bhash.project). The [collections reference](../docs/collections.md) covers reading keys and values together, bounds checks, and mutation rules.

<a id="फलन-को-मान-की-तरह-दें-function-values"></a>

## Pass a function as a value

If each screen needs a different task filter, pass the filtering rule as a function value. A lambda need not have its own name. A closure can capture names from outside it. A captured mutable binding is shared, so the closure can see a new value after that binding changes. In the [lambda and closure tutorial](../tutorial/functions/README.en.md) and [complete callback example](../tutorial/functions/callbacks.bhash), predict the result first, then change the captured binding and run again.

**Try it yourself.** Read a task identifier from the list instead of its name, then find it in the map. Next, see the [recursion lesson](../lessons/06-recursion/README.en.md). Write the stopping condition first in a function that calls itself. For large counts, also try a loop and decide which form is easier to read.
