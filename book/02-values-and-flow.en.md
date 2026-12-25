<a id="२-मान-गणना-और-निर्णय-values-and-control-flow"></a>

# 2. Values, calculations, and decisions

[हिन्दी संस्करण](02-values-and-flow.md)

[← Previous chapter](01-start.en.md) · [Contents](README.en.md) · [Next chapter →](03-functions-and-collections.en.md)

There are six tasks on the list, and four are complete. Calculating the remaining tasks needs two numbers and a rule. Keep a fixed limit in `स्थिर` and a changing count in `मान`.

```bhash
स्थिर कुल: पूर्णांक = ६;
मान पूरे: पूर्णांक = ४;
पूरे = पूरे + १;
स्थिर शेषकार्य: पूर्णांक = कुल - पूरे;
```

These statements run in the Playground's Statements mode. They display a line only when you add `लिखो(शेषकार्य);`. The result is `१`. Use `पूर्णांक` for ordinary counts, `दशमलव` for approximate fractions, `पाठ` for names, and `तार्किक` for yes/no values. `दशमलव` is binary floating point. For exact money calculations, one option is to store a smaller currency unit, such as paise, as an integer. See the [type rules](../docs/types-conversions.md) for limits and explicit conversions.

For a value shared by several functions, declare a typed constant at the top of the file. In a full program, `स्थिर सीमा: पूर्णांक = 0xFF;` gives every file in the package access to the value 255. The `0x` prefix introduces hexadecimal digits. Add `निजी` to restrict the name to this file or `सार्वजनिक` to export it. The compiler evaluates these initializers before the program runs. See [constant declarations](../docs/language-spec.md#section-4). Try the [hexadecimal constants tutorial](../tutorial/hex-constants/README.en.md) in the Playground.

<a id="निर्णय-और-दोहराव-conditions-and-loops"></a>

## Conditions and loops

Test `शेषकार्य == ०` in `यदि`. `==` tests equality, while `=` assigns a value to a bound name. Print the remaining tasks in `अन्यथा`. Then run the [counting example](examples/count-tasks.bhash). Its `जबतक` increases the count by one on each iteration. See the [expected output](examples/count-tasks.expected.txt). If you forget the increment, the condition never changes. To understand this situation, trace the first three iterations on paper without removing the line.

`विराम` exits the nearest loop or selection. `जारी` advances to the next iteration. For separate branches on fixed values such as `"नया"`, `"चालू"`, and `"पूरा"`, use `चयन`. The [selection rules](../docs/switch.md) and [runnable selection example](../examples/switch-console.bhash) show `विकल्प` and `शेष`.

<a id="उपयोगकर्ता-से-मान-लें-console-input"></a>

## Console input

First use `लिखो` to explain what input is needed. Then choose `पढ़ो()` for an integer or `पाठपढ़ो()` for a line of text. Fill in the **इनपुट (Input)** tab before running in the Playground. Where **Live input** is available in the Output tab, enable it to send a line while the program waits; **End input** signals EOF. Browser sessions without live input use the prefilled Input tab. Run the [input and decisions lesson](../lessons/03-decisions/README.en.md), supplying `४`, a boundary value, and an out-of-range value separately.

**Try it yourself.** Set the total to `०` in `count-tasks.bhash`. Which lines will print? Then decrease `शेषकार्य` when one task is completed and predict the new result. For more practice, see the [loops lesson](../lessons/04-loops/README.en.md); for bits, see [bitwise operations](../docs/bitwise.md).
