<a id="मूल-मशीन-बाइट-और-बाइटबफ़र-native-bytes-and-buffers"></a>

# Native bytes and byte buffers

[हिन्दी संस्करण](native-bytes.md)

Linux x86-64 / LLVM 18 supports unsigned `बाइट`, packed `बाइटबफ़र`, UTF-8 encoding/decoding and binary file I/O. The resulting executable needs neither JVM nor .NET. The [complete example](../examples/native/bytes.bhash) writes a UTF-8 buffer to a binary file, reads it back and runs an allocating `अंततः` on failures.

<a id="बाइट-unsigned-byte"></a>

## Unsigned byte

`बाइट` ranges from ० to २५५. `परिवर्तित<बाइट>(मान)` performs checked conversion from an integer, decimal or integer text. Decimals are truncated first; NaN/Infinity and inputs outside the integer range are rejected. Values outside the byte range produce `बाइट परिवर्तन सीमा से बाहर है।`. Existing mixed-script integer-text rules apply.

```bhash
स्थिर ब: बाइट = परिवर्तित<बाइट>(२५५);
लिखो(ब, ब+ब, -ब, परिवर्तित<दशमलव>(ब)); // २५५ ५१० -२५५ २५५.०
स्थिर वस्तु: सर्ववस्तु = ब;
लिखो(प्रकारहै<बाइट>(वस्तु), प्रकारहै<पूर्णांक>(वस्तु)); // सत्य असत्य
```

Arithmetic and unary `+`/`-` promote bytes to `पूर्णांक`. Boxing preserves distinct byte and integer types; a boxed byte cannot be unboxed directly as an integer. Unbox it as a byte, then apply numeric conversion. Fields default to zero; byte arrays, lists, map keys/values and `सर्ववस्तु` collections are supported. JSON writes a byte as an integer number.

<a id="बाइटबफ़र-packed-byte-buffer"></a>

## Packed byte buffer

```bhash
स्थिर ब: बाइटबफ़र = नया बाइटबफ़र(८); // शून्य से भरा
ब[०] = परिवर्तित<बाइट>(२५५);
स्थिर क: बाइटबफ़र = नया बाइटबफ़र{परिवर्तित<बाइट>(१), परिवर्तित<बाइट>(२)};
प्रत्येक (क में व: बाइट) { लिखो(व); }
```

| Operation | Behavior |
| --- | --- |
| `आकार`, `लंबाई`, `आकार()`, `लंबाई()`, global `लंबाई(ब)` | Byte count |
| `खाली()` | Whether the size is zero |
| `[इ]`, `लो(इ)`, `रखो(इ,बाइट)` | Checked indexed read/write |
| `है(बाइट)` | Find a byte |
| `भरो(बाइट)` | Replace every byte |
| `काटो(आरंभ,अंत)` | Independent buffer copy, end exclusive |
| `सरणी()` | Independent `बाइट[]` copy |
| `प्रत्येक` | Bytes in index order; value mutation does not change size |

Size ranges from ० to २१४७४८३६४७ and is limited by available memory. Buffers have a fixed size; list operations such as append/insert/remove are unavailable. The length error is `सरणी की लंबाई सीमा से बाहर है।`; the index error is `संग्रह सूचकांक सीमा से बाहर है।`. Buffer reference equality, runtime casts and storage in `सर्ववस्तु` follow ordinary reference rules. JSON represents a buffer as a numeric array of bytes; JSON parsing returns an ordinary list.

<a id="बाइनरी-मान-binary-integer-and-decimal-layout"></a>

## Binary integer and decimal layout

`पूर्णांकपढ़ो(offset,bigEndian)` and `पूर्णांकलिखो(offset,value,bigEndian)` read/write signed 64-bit two’s-complement bits. `दशमलवपढ़ो` and `दशमलवलिखो` use binary64 bits. True means big-endian; false means little-endian. Unaligned offsets are valid; each operation needs eight bytes starting at the offset. Raw representation preserves NaN payloads, infinity and negative zero. The slice/span error is `बाइटबफ़र सीमा से बाहर है।`.

<a id="यूटीएफ८-utf-8-encoding-और-यूटीएफ८पाठ-utf-8-decoding"></a>

## UTF-8 encoding and decoding

```bhash
आयात मानक.पाठ्य उपनाम प;
स्थिर ब: बाइटबफ़र = प.यूटीएफ८("भारत😀\u0000");
लिखो(प.यूटीएफ८पाठ(ब));
```

`पाठ्य.यूटीएफ८` returns packed UTF-8 bytes and `पाठ्य.यूटीएफ८पाठ` decodes strictly. Legacy globals `यूटीएफ८बफ़र` and `यूटीएफ८पाठ` are also available. BOM and line endings are preserved; text may contain embedded NUL. Invalid continuation bytes, overlong sequences, surrogate encodings, truncation and values above U+10FFFF produce `अमान्य UTF-8 बाइटबफ़र।`. A null buffer produces the ordinary null-reference exception.

<a id="बाइटपढ़ो-read-bytes-और-बाइटलिखो-write-bytes"></a>

## Reading and writing bytes

`मानक.फ़ाइल.बाइटपढ़ो(पथ)` returns a raw buffer; `बाइटलिखो(पथ,बफर)` writes bytes without encoding. The limit is **16 MiB of encoded/raw bytes**; exactly the limit is valid. The read limit applies to the actual stream; oversized-write validation finishes before destination truncation. Read/write/close failures and path rules follow the [file guide](native-files.en.md). This is not an append, atomic-replacement or streaming API.

<a id="संग्रह-और-स्मृति-garbage-collection"></a>

## Garbage collection

Private ABI v10 uses the ordinary collection header and GC-managed packed scalar storage for buffers. Each byte occupies one byte; the raw payload contains no managed reference. Pointer-like bytes do not keep objects alive. Byte boxes have nominal membership `-7`; their eight-byte scalar payload is not traced.

Compiler/runtime helpers maintain writable roots and reload pointers after allocations. Slice/array/UTF-8/file results remain safe during partial failure or allocating finally blocks. The exception cleanup stack closes open file handles. Programmers need not allocate/free memory or close handles manually.

Cross-target tests compare all २५६ values, conversions/boxing, typed collections, copies, byte order, UTF-8, 16 MiB boundaries and errors with JVM/CLR. C runtime tests check forced GC, pointer-like scalar bytes, repeated failed decoding and zero retained objects in debug/optimized builds and Linux ASan/UBSan.
