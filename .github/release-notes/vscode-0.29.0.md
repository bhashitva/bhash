# VS Code extension 0.29.0

[हिन्दी संस्करण](vscode-0.29.0-hi.md)

Open **Bhash: Standard Library Lookup** from the Command Palette, the editor's book icon, or **Bhash Library** in the status bar.

Search 131 standard-library types and 940 declared/inherited members in Hindi or English. Browse constructors, overloads, parameters, return types, Hindi descriptions and examples; insert qualified calls/types with editable Tab placeholders and isolated Undo.

The reference shares its catalog and renderer with the Playground, follows VS Code's theme, fits narrow panes, and works offline and in Restricted Mode. Browsing does not need a compiler connection. Source text is never sent to the reference webview. Full tutorial links open in the browser.

This extension retains the verified **Bhash compiler 0.28.0**, including its bundled compression providers. Compiler, SDK and Jupyter releases are unchanged.

<a id="हिन्दी"></a>

## Usage details

Search `split`, `गणित` or the full `मानक.पाठ्य.बाँटो` name. **कॉल / नाम डालें** inserts the full name into code; fill selected arguments and use **Tab** to advance. **Undo** reverses the edit. Java remains necessary for compilation and analysis. If the source changed after opening lookup, choose a fresh position in the editor before inserting again.
