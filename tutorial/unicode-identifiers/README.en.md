<a id="पहचानकर्ता-और-हिन्दी-टंकण-identifiers-and-hindi-input"></a>

# Identifiers and Hindi input

[हिन्दी संस्करण](README.md)

Identifiers name variables, functions, classes, members or packages. Bhash compares names entered through different keyboards using profile `bhash-devanagari-1`, based on Unicode 18.0.0.

The [complete runnable example](identifiers.bhash) includes classes, records, closures, nukta, joiners and extended letters. Run it on JVM, CLR and native:

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/unicode-identifiers/identifiers.bhash
```

<a id="नाम-में-कौन-से-अक्षर-लिख-सकते-हैं"></a>

## Characters allowed in names

Starting characters must be accepted Devanagari letters or shared-script letters used with Devanagari. Subsequent characters may be accepted letters, vowel signs, marks, `०`–`९`, `0`–`9` and `_`. The profile includes Vedic/extended Devanagari. Existing digit-mixing rules for numeric literals remain separate.

```bhash
मान कुल_अंक२: पूर्णांक = ५;
लिखो(कुल_अंक२);
```

The profile has १०२ starting and २०५ ordinary continuation characters. Two invisible joiners are accepted in special contexts. See [identifier decisions](../../docs/unicode-identifiers-decisions.md) and the [complete changed-character list](../../docs/unicode-identifiers-repertoire-review.md) for exact details.

<a id="नुक़्ते-की-समतुल्य-वर्तनी-canonical-equivalence"></a>

## Canonical equivalence of nukta spellings

Some letters can be one Unicode code point or separate base-letter/nukta points. `क़` is U+0958; `क़` is U+0915 plus U+093C. Bhash treats them as the same name.

```bhash
स्थिर क़दम: पूर्णांक = ७;
लिखो(क़दम);
```

This prints `७`. Declaring both spellings in one scope gives a duplicate-declaration error. Ordinary inner-scope local-shadowing rules still apply.

NFC normalization equates only canonically equivalent spellings. `क्ष` contains `क`, virama and `ष`; `ज्ञ` contains `ज`, virama and `ञ`. Fonts may display these sequences as conjuncts. Visually similar letters do not automatically become the same identifier.

<a id="जोड़-चिह्न-zwj-and-zwnj"></a>

## ZWJ and ZWNJ

Some Hindi keyboards insert U+200D ZERO WIDTH JOINER or U+200C ZERO WIDTH NON-JOINER to control conjunct appearance. Within Bhash names they are accepted only in this sequence:

`accepted letter → optional nukta → virama → one joiner → accepted letter`

Names built from these code-point sequences denote the same name:

| Spelling | Initial code-point sequence |
| --- | --- |
| `क्षेत्र` | U+0915 U+094D U+0937 |
| `क्‍षेत्र` | U+0915 U+094D U+200D U+0937 |
| `क्‌षेत्र` | U+0915 U+094D U+200C U+0937 |

```bhash
स्थिर क्‍षेत्र: पूर्णांक = ९;
लिखो(क्षेत्र);
```

This prints `९`. Joiners at a word's beginning/end, without virama or doubled consecutively are errors. Diagnostics show the code point so invisible characters can be identified.

Equivalent keyword spellings stay reserved. `वर्‍ग` and `वर्ग` both declare classes. Inserting joiners cannot turn a keyword into a variable name.

<a id="पाठ-का-वास्तविक-मान-literal-text"></a>

## Literal text

Name comparison and text-value comparison are different language operations. Unicode characters written in text remain exactly as entered.

```bhash
लिखो("क़" == "क़");
लिखो("क्‍ष");
```

The first line prints `असत्य`; the second preserves its U+200D in output. Files, JSON, SQL parameters and HTTP bodies preserve text the same way.

<a id="त्रुटि-और-संपादक-सहायता-diagnostics-and-editor-assistance"></a>

## Diagnostics and editor assistance

| Code | Meaning |
| --- | --- |
| BH1002 | Invalid first character/mark in a name |
| BH1003 | Invalid ZWJ/ZWNJ position |
| BH1004 | Unsupported continuation character/invisible mark |
| BH6002 | Two project-source filenames have the same name identity |

VS Code underlines the original error position. Where available, a fix removes invalid joiners. Review names first if an equivalent declaration would conflict. Completion uses complete original-name boundaries, including joiners/supplementary Unicode. Watch also recognizes equivalent names.

Scalar names declared in one Jupyter cell are available in later cells through equivalent spellings. Changing a name's shape does not permit reassigning a `स्थिर` binding. Other cell-scope rules are in the [Jupyter guide](../../editors/jupyter/README.md).

<a id="फ़ाइलों-के-नाम-source-filenames"></a>

## Source filenames

Avoid two project-source paths whose names become identical under Unicode identity rules. Bhash reports both locations. Physical filenames and contents are preserved. Package imports resolve through names declared in source.

U+0953 DEVANAGARI GRAVE ACCENT and U+0954 DEVANAGARI ACUTE ACCENT retain previously accepted continuation status. U+02BC MODIFIER LETTER APOSTROPHE is an accepted shared letter. U+20F0 COMBINING ASTERISK ABOVE is a shared combining mark accepted only inside names. These differ from ASCII `'` and `*`, respectively.

Implementation details are in the [approved design](../../docs/unicode-identifiers-design.md), [final decisions](../../docs/unicode-identifiers-decisions.md) and [profile manifest](../../docs/identifier-profile.json). Unicode references are [UAX #31](https://www.unicode.org/reports/tr31/tr31-45.html), [UAX #15](https://www.unicode.org/reports/tr15/tr15-58.html) and [UTS #39](https://www.unicode.org/reports/tr39/tr39-34.html).
