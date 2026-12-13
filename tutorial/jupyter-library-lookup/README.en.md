<a id="नोटबुक-में-मानक-संहिता-खोज-standard-library-lookup"></a>

# Standard-library lookup in notebooks

[हिन्दी संस्करण](README.md)

The standard library provides ready-made types and functions. Instead of memorizing names, open **📚 संहिता** in Jupyter. Search a type's Hindi name or English meaning, read its signature/examples and insert a call in the selected cell. This is the same reference catalog provided by Playground and the Bhash VS Code extension.

<a id="वातावरण-तैयार-करना-setup"></a>

## Setup

This feature starts with Bhash Jupyter **0.1.15**. Use JupyterLab **4.2 or newer 4.x**, or Jupyter Notebook **7.2 or newer 7.x**. Install the package in the **Python environment running the Jupyter server**; installation only in another kernel's environment does not change browser controls.

The prepared wheel includes the kernel, compiler, reference catalog and prebuilt browser extension. Users need neither Node.js, npm nor a JavaScript build. Running Bhash in the kernel requires JDK 17+. See [current installation and kernel registration](../../editors/jupyter/README.md#install). After updating, restart the Jupyter server and reload the browser page. Restarting only the kernel does not replace an already loaded browser extension.

This is a JupyterLab/Notebook 7 browser extension. Older Notebook 6/NbClassic does not provide the control. VS Code's notebook view does not load JupyterLab extensions; use **Bhash: Standard Library Lookup** in the Bhash VS Code extension there.

<a id="खोज-करना-search"></a>

## Search

1. Open a notebook and select kernel **Bhash (भाष)**.
2. Select the code cell to edit. Position the cursor or select text to replace.
3. Click **📚 संहिता** in the notebook toolbar. **Bhash: Standard Library Lookup · मानक संहिता** is also in the Command Palette.
4. Search `पाठ्य`, `split`, `text split`, `गणित`, `समुच्चय` or `मानक.पाठ्य.बाँटो`. Hindi and English words can be combined.
5. Narrow results using **प्रकार** (types), **सदस्य** (members) and topic filters. Overloads are separate results; for example, `निरपेक्ष` has separate `पूर्णांक` and `दशमलव` forms.

Details show constructors, methods, parameters, return types, inherited members and usage excerpts. Read target limits for files, databases/networking and strict null-safety notes. Not every referenced function is available on every target.

In JupyterLab, the reference opens in a second panel beside the notebook. In Notebook 7 it opens in the right sidebar, preserving the main notebook area.

<a id="कॉल-डालना-insert-call"></a>

## Insert call

**कॉल / नाम डालें** inserts the full `मानक` name into the selected cell; a separate import is unnecessary. The first argument or generic type is selected for replacement. Fill other arguments too and replace `वस्तु` in instance methods. Jupyter uses ordinary text editing; it does not create multiple Tab snippet stops as VS Code does.

For example, select the integer overload of `निरपेक्ष` and replace the first argument with `-३`:

```bhash
मानक.गणित.निरपेक्ष(-३)
```

Now **run the cell yourself**. Its final expression shows `३`. Insertion does not automatically compile, run or rerun earlier cells. **Undo** reverses the insertion edit. Use one cursor/selection; multiple cursors produce an explicit message.

If cell text changes while the reference remains open, select a fresh position in the correct cell and reopen the library from the toolbar. Text is not inserted into closed, deleted, read-only or other-language-kernel cells.

<a id="उदाहरण-से-सीखना-examples"></a>

## Examples

Read examples in type details. **उदाहरण नया कक्ष · New example cell** creates a code cell below the selected code cell. The old cell and its output remain. The new cell does not run automatically.

These are reference **code excerpts**. Some need previously declared values, imports or resources; open the complete guide for required preparation. Use examples to write an independent experiment such as:

```bhash
स्थिर शब्द: मानक.सूची<पाठ> = मानक.पाठ्य.बाँटो("भारत,नेपाल,भूटान", ",");
लिखो(मानक.पाठ्य.जोड़ो(शब्द, " | "));
```

The result is `भारत | नेपाल | भूटान`. Searching/viewing examples does not require running that cell. See more in [all text functions](../standard-library/reference/types/पाठ्य.en.md).

<a id="कॉपी-ऑफ़लाइन-और-थीम-clipboard-offline-and-theme"></a>

## Clipboard, offline and theme

**हस्ताक्षर कॉपी करें** copies the name-and-type signature to the clipboard. The full Hindi API reference and topic guide open in separate browser tabs. Those GitHub pages need internet; the catalog, search and included examples ship in the package.

With the local Jupyter server available, catalog search and call insertion work without external internet. An already loaded panel makes no additional network requests for search. Colors follow Jupyter's light/dark theme. Narrow panels separate results and details; **← खोज के नतीजे** returns to results. **Esc** or the close icon closes the reference.

<a id="नियंत्रण-नहीं-दिख-रहा-troubleshooting"></a>

## Troubleshooting

- In the server environment, check `python -m pip show bhash-jupyter` and `python -m jupyterlab.labextensions list`. `@bhashitva/library-lookup` should be enabled. These module commands use that Python environment directly.
- Restart the Jupyter server and reload the browser page. Select a code cell using the Bhash kernel; Markdown and other-language kernels have no toolbar control.
- Update older JupyterLab/Notebook to supported versions above. Notebook 6's `nbextension` command does not apply to this extension.
- If Jupyter itself cannot install under a very long Windows Python-environment path, use a shorter virtual-environment path. The feature needs no machine-security or policy changes.

<a id="शब्द-और-ढाँचे-keywords-and-constructs"></a>

## Keywords and constructs

A keyword is a reserved language word such as `वर्ग`, `यदि` or `फलन`. A construct template also supplies surrounding syntax such as parentheses, blocks and parameters. In **0.1.16**, toolbar **⌨ शब्द/ढाँचे** and Command Palette **Bhash: Keywords and Constructs · शब्द और ढाँचे** open this reference. The panel's top controls switch between **संहिता** and **शब्द और ढाँचे**.

This control ships in the published **0.1.16** wheel. Follow [installation/update instructions](../../editors/jupyter/README.md#install). Prepared wheels need no Node.js/npm. Restart the server and reload the browser after updating.

1. Select a Bhash-kernel code cell and position the cursor or select replacement text.
2. Open **⌨ शब्द/ढाँचे**. Search `class`, `वर्ग`, `foreach`, `प्रत्येक`, `async` or `मिलान`.
3. Select **शब्द** (keywords), **ढाँचे** (constructs) or both. Topic filters narrow conditions/loops, classes, errors or async. All 57 grammar/contextual words are available, including `मिलान` and `विकल्पसमूह`.
4. Select a result to see its Hindi meaning, English name and code. **शब्द डालें** inserts only the keyword; **ढाँचा डालें** inserts complete editable code.
5. Fill the first placeholder and edit remaining names/types/conditions. Run the cell yourself afterward. **Undo** removes inserted code in one step.

For example, search `print` in an empty cell, select **ढाँचे** and insert the `लिखो` construct. The cursor is inside its parentheses; enter `"नमस्ते!"`:

```bhash
लिखो("नमस्ते!");
```

Running now shows `नमस्ते!`. Inserting a construct alone produces no output. Inserting keyword `true` inside `लिखो()` creates `लिखो(सत्य);`. A necessary space is added beside another identifier to keep words separate.

Multiline templates preserve the current line's indentation. After inserting `while`, fill its condition and body. `foreach` uses Hindi order **collection में element**. `class` supplies a class with a constructor; a `main` cell runs as a separate full program. Read [notebook scope rules](../../editors/jupyter/README.md#cell-behavior) before combining them.

The 25 constructs include functions, lambdas/callbacks, main functions, classes, interfaces, records, enums, immutable/mutable values, if/else, while/foreach, selection, try/catch/finally, packages/imports, static methods, resource blocks, async/await, matching and tagged unions. Treat them as starting code: each becomes runnable only after filling placeholders, creating the correct enclosing scope and adding necessary imports/declarations.

The catalog works offline and follows light/dark themes. In narrow panels, return with **← खोज के नतीजे**. Esc closes the panel. Old selections do not insert into another kernel, Markdown, closed, changed or read-only cells. Use one selection rather than multiple cursors.
