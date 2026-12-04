<a id="अनुप्रयोग-का-आधार-application-foundations"></a>

# Application foundations

[हिन्दी संस्करण](README.md)

These libraries simplify collection processing, files, configuration and program testing. The examples are complete programs; select **Full program** in the Playground. Run file, directory and environment examples on your own computer. All signatures and limits are in the [API reference](../../docs/application-foundations.md).

<a id="संग्रह-के-कार्य-collection-algorithms"></a>

## Collection algorithms

In `संग्रह<त>`, `त` is the element type. `तुलनाकार<त>.तुलना(क,ख)` returns a negative, zero or positive value. `पूर्णांकक्रम` provides ascending integer comparison. `चयनक<त>.चुनो(मानक)` decides whether to select an element.

| Function | Meaning |
| --- | --- |
| `प्रतिलिपि` (Copy) | New list in original order; objects inside remain shared |
| `उलटो` (Reverse) | New list in reverse order |
| `छाँटो` (Filter) | Elements matching the predicate |
| `कोई` (Any) | True at the first match; false on an empty list |
| `सभी` (All) | False at the first mismatch; true on an empty list |
| `खोजो` (Find index) | Index of the first match, or -१ |
| `गिनो` (Count matches) | Number of matching elements |
| `क्रमित` (Stable sort) | New sorted list, preserving relative order of equal elements |
| `द्विआधारीखोज` (Binary search) | Index of the first equal element in an already sorted list, or -१ |

`रूपांतरक<क,ख>.बदलो` transforms a value into another type/value. `संचायक<क,ख>.जोड़ो` produces a new accumulator from the previous accumulator and next element.

| Function | Meaning |
| --- | --- |
| `रूपांतरण<क,ख>.बदलो` (Map) | Transform each element |
| `रूपांतरण<क,ख>.संचित` (Fold) | Accumulate from left to right with an initial value |
| `समूहन<क,ख>.समूहित` (Group by) | Map of lists grouped by the selected key |

The [complete runnable example](../../examples/foundations/collections.test.bhash) calls every function. Running without an error means all expectations passed. Do not mutate the source list during comparison or selection. Before binary search, sort the list with the same comparator.

<a id="संसाधन-का-जीवनकाल-scoped-resource-cleanup"></a>

## Scoped resource cleanup

`बंदनीय.बंदकरो` (Close) is the resource-release contract. A `संसाधन` scope calls it automatically. Cleanup also happens on normal completion, `लौटाओ`, `विराम`, `जारी` and exceptions. Inner resources close first.

```bhash
आयात मानक.प्रवाह;
फलन मुख्य() -> शून्य {
    संसाधन (फ: प्रवाह = प्रवाह.लेखन("संदेश.txt")) {
        फ.पाठलिखो("नमस्ते, दुनिया!\n");
        फ.भेजो();
    }
}
```

This creates `संदेश.txt` or replaces its previous contents. Run it only at a path you choose. The [control-flow tests](../../examples/foundations/resources.test.bhash) show cleanup on exceptions and returns. If the main operation and cleanup both throw, the cleanup exception escapes, as with the existing `अंततः` behavior.

<a id="प्रवाह-streams"></a>

## Streams

| Function | Meaning |
| --- | --- |
| `प्रवाह.पठन` (Open read) | Stream reading an existing file |
| `प्रवाह.लेखन` (Open write) | Stream creating a file or replacing its contents |
| `पढ़ो` (Read bytes) | At most the requested bytes; empty buffer at end |
| `बाइटलिखो` (Write bytes) | Write the buffer's bytes |
| `पाठलिखो` (Write UTF-8 text) | Write text as UTF-8 |
| `भेजो` (Flush) | Flush buffered writes; does not guarantee durable disk storage |
| `बंदकरो` (Close) | Close the stream; repeated closure is safe |

Request at most १०४८५७६ bytes per read/write. The whole file can be larger. A zero-byte request is not an end-of-file test. A UTF-8 character can span buffers, so decoding arbitrary chunks separately is unsafe.

```bhash
आयात मानक.प्रवाह;
फलन मुख्य() -> शून्य {
    संसाधन (मूल: प्रवाह = प्रवाह.पठन("मूल.bin")) {
        संसाधन (फल: प्रवाह = प्रवाह.लेखन("प्रतिलिपि.bin")) {
            मान भाग: बाइटबफ़र = मूल.पढ़ो(८१९२);
            जबतक (भाग.आकार > ०) {
                फल.बाइटलिखो(भाग);
                भाग = मूल.पढ़ो(८१९२);
            }
        }
    }
}
```

Choose different source and destination files; this replaces the destination's contents. Use `संसाधन` to make file lifetimes explicit; memory garbage collection is no substitute for closing files promptly.

<a id="पथ-और-निर्देशिका-paths-and-directories"></a>

## Paths and directories

| Function | Meaning |
| --- | --- |
| `पथ.सामान्य` (Normalize lexical path) | Remove redundant `/` and `.`; retain `..` |
| `पथ.जोड़ो` (Join) | Append a relative name to the base path |
| `पथ.नाम` (Base name) | Last component |
| `पथ.जनक` (Parent) | Parent path |
| `निर्देशिका.है` (Directory exists) | Whether the directory exists |
| `निर्देशिका.बनाओ` (Create directory) | Create one directory; its parent must exist |
| `निर्देशिका.नाम` (List entries) | Immediate child names, in unspecified order |
| `निर्देशिका.फ़ाइलहटाओ` (Delete file) | Delete an existing regular file |
| `निर्देशिका.हटाओ` (Remove empty directory) | Remove an empty directory only |

```bhash
आयात मानक.पथ;
फलन मुख्य() -> शून्य {
    स्थिर नाम: पाठ = पथ.जोड़ो("काम/", "./फल.txt");
    लिखो(पथ.सामान्य(नाम), पथ.नाम(नाम), पथ.जनक(नाम));
}
```

Path helpers use `/` on every computer. `\\`, UNC paths, empty paths and NUL are rejected. They only transform text: they do not open files, resolve symlinks or check containment in a safe directory. Deletion can be irreversible; run examples only on paths your program created.

This example creates a new `भाष-निर्देशिका-उदाहरण` directory and finally deletes only its own file and empty directory. Creation fails if that name already exists; do not reuse an existing directory for this example.

```bhash
आयात मानक.पथ;
आयात मानक.निर्देशिका;
आयात मानक.फ़ाइल;
फलन मुख्य() -> शून्य {
    स्थिर मूल: पाठ = "भाष-निर्देशिका-उदाहरण";
    निर्देशिका.बनाओ(मूल);
    स्थिर नाम: पाठ = पथ.जोड़ो(मूल,"फल.txt");
    प्रयास {
        फ़ाइल.पाठलिखो(नाम,"भाष");
        लिखो(निर्देशिका.है(मूल));
        प्रत्येक (निर्देशिका.नाम(मूल) में अ: पाठ) { लिखो(अ); }
    } अंततः {
        यदि (फ़ाइल.है(नाम)) { निर्देशिका.फ़ाइलहटाओ(नाम); }
        निर्देशिका.हटाओ(मूल);
    }
}
```

<a id="विन्यास-configuration"></a>

## Configuration

| Function | Meaning |
| --- | --- |
| `नया विन्यास()` (Empty configuration) | Empty configuration |
| `रखो` (Set) | Set or replace a named value |
| `पढ़ो` (Get with default) | Default if absent; empty text is a real value |
| `जेसनपढ़ो` (Parse JSON configuration) | Read a JSON object containing text values only |
| `तर्कपढ़ो` (Parse arguments) | Read `--नाम=मान` from the supplied list |
| `तर्क` (Program arguments) | Read the actual program arguments |
| `परिवेश` (Environment variable) | Environment value or default |

```bhash
आयात मानक.विन्यास;
फलन मुख्य() -> शून्य {
    स्थिर व: विन्यास = विन्यास.जेसनपढ़ो("{\"स्थान\":\"भारत\"}");
    व.रखो("भाषा", "हिन्दी");
    स्थिर त: विन्यास = विन्यास.तर्कपढ़ो(नया सूची<पाठ>{"--नाम=भाष"});
    लिखो(व.पढ़ो("भाषा", ""), त.पढ़ो("नाम", ""));
}
```

Use `विन्यास.तर्क()` with `--नाम=मान` in a built executable/JAR/DLL. `विन्यास.परिवेश("BHASH_MODE", "development")` reads an optional environment setting. The program explicitly decides source precedence. The last value wins when a name is repeated.

<a id="लेखा-structured-logging"></a>

## Structured logging

`स्तर` (Threshold) uses ० debug, १ info, २ warning, ३ error and ४ off. `घटनालिखो` (Write event) writes a JSON line with the message and additional fields to stderr. `सूचना` (Info) logs without extra fields. Ordinary program stdout results remain separate.

```bhash
आयात मानक.लेखा;
फलन मुख्य() -> शून्य {
    लेखा.स्तर(१);
    लेखा.सूचना("काम शुरू");
    लेखा.घटनालिखो(२, "फिर प्रयास करें", नया मानचित्र<पाठ,सर्ववस्तु>{"प्रयास":२});
    लेखा.स्तर(४);
}
```

Do not automatically log passwords, tokens or private information. Logging is synchronous; this version provides neither file rotation nor background logging.

<a id="परीक्षण-testing"></a>

## Testing

`सत्यहै` (Assert condition) throws an exception with the supplied message if the condition is false. `बराबर` (Assert equal) provides separate overloads for integers, text and Boolean values. Exceptions can also be checked with `प्रयास`/`पकड़ो`.

```bhash
आयात मानक.परीक्षण;
फलन मुख्य() -> शून्य {
    परीक्षण.बराबर(४, २ + २);
    परीक्षण.बराबर("भारत", "भारत");
    परीक्षण.बराबर(सत्य, ३ > २);
    परीक्षण.सत्यहै(५ > १, "पाँच बड़ा होना चाहिए।");
}
```

Save this as `जोड़.test.bhash` and run the compiler's `test` command.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar test examples/foundations --target native --timeout 30
```

`--target jvm` and `--target clr` are also available. Each file/test project runs in a separate process. Others continue after one fails. Results report pass, fail and total program counts; assertions are not counted separately. A program that exceeds the timeout is terminated.

To test a shared library, create a test project with `नाम.test/bhash.project` and declare an ordinary package dependency. Processes are separate, but filesystems are not separate sandboxes; give tests controlled temporary paths.
