# AI assistance in VS Code

[हिन्दी संस्करण](ai-vscode.md)

The assistant is included in the [published VS Code 0.32.0 VSIX](https://github.com/bhashitva/bhash/releases/tag/vscode-0.32.0). Install that VSIX or a newer published package. Repository changes and GitHub VSIX releases do not by themselves publish a Marketplace update.

The assistant uses language models available to the VS Code Language Model API.
It does not require a separate Bhash API key or contact an AI provider directly.
Model access, consent, quotas and billing depend on your configured provider and
organization policy. Bhash editing and compilation still work without AI access.
No new model, speech engine or Copilot extension is installed automatically.

## Start with a text or dictated request

1. Open a `.bhash` file inside a trusted workspace. Java 17+ and the bundled Bhash
   language server are required for compiler validation.
2. Select code, or place the cursor where new code should be inserted.
3. Run a **Bhash AI** command from the Command Palette or editor context menu.
4. Type a Hindi, English or Hinglish request. You can use your operating system's
   dictation in the prompt field. Review the recognized text and press Enter.
5. Choose a model when multiple models are available.
6. Review the compiler-checked diff and explanation in **Output → Bhash AI**.
7. Run **Bhash AI: Apply Proposal** to update the buffer, or **Discard Proposal**.
   Applying does not save the file. One editor **Undo** restores the prior buffer.

This milestone accepts dictated **text**. It does not record microphones, invoke
VS Code Chat voice mode, transcribe audio, or provide a recording button. System
dictation availability and supported languages depend on your OS configuration.
On WSL, SSH and other remote hosts, dictate into the local editor prompt; Bhash
does not try to open the remote machine's microphone.

Command Palette actions use the active editor. Title and context-menu actions
use the clicked visible file, even if another editor group is active. The prompt
title names that file; a missing requested editor never falls back to another file.

| Command | Scope and result |
| --- | --- |
| Bhash AI: Generate Code | Insert at the cursor, or replace the selection. |
| Bhash AI: Edit Code | Revise the selection; an empty selection means the whole file. |
| Bhash AI: Explain Code | Explain the selection or whole file in Output; never edit source. |
| Bhash AI: Fix Code | Propose a repair using the request and diagnostics for the chosen file; an empty selection means the whole file. |
| Bhash AI: Apply Proposal | Revalidate the latest proposal and apply one undoable edit. |
| Bhash AI: Discard Proposal | Forget the pending proposal without changing source. |

For a first example, open this program, select the function and request “Print
two instead of one” or “एक की जगह दो लिखो”.

```bhash
फलन मुख्य() -> शून्य {
    लिखो(१);
}
```

The model response is a suggestion, not a promised result. Review the diff and
test the behavior. The extension does not run model-generated commands or tools.

## Context, privacy and validation

Submitting the prompt sends the **entire chosen file**, including unsaved text,
the selected range, up to 20 diagnostics for the chosen file, your request, the configured
`bhash.target`, and bundled syntax/library hints to the chosen VS Code model.
Selecting a small range does not restrict the uploaded source to that range.
Only submit files you are authorized to share with that provider. Bhash does not
upload sibling files, manifests, lockfiles, credentials or notebook contents as
additional context. Credentials written inside the active file are still part of
that file. Explanations and diffs stay in the editor; the extension does not add
prompt history, telemetry or provider credentials to the repository.

The model returns a bounded JSON edit. The extension checks the proposed **whole
file in its current project**, using the compiler's parser and semantic checker.
This includes saved sources and current unsaved sibling/manifest buffers known to
the language server. Validation does not apply the proposal, save files, install
dependencies, build executables, execute Python or run the program. Missing or
broken project dependencies can prevent validation.

The existing CLI `check` command checks syntax only. AI validation uses the new
read-only `bhash/validateProposal` language-server request to check types too.
Common semantic checks do not prove target-specific build support or runtime
correctness. Run the appropriate build and tests after reviewing the edit.

Any compiler error in the proposed project blocks the preview and application;
this can include errors in other project files. A failed model response, unavailable
server or invalid validation response also leaves source unchanged. There is no
automatic repair loop. Ask **Fix Code** with a revised request after addressing
other errors or missing context.

The file must retain its original editor version and contents during generation
and application. Edits, closing the source buffer, or removing its workspace can
invalidate a proposal. Application checks the project again, so a sibling change
cannot reuse an earlier successful validation. Changes to relevant project buffers or
files during validation or editor reveal also reject application; retry Apply after
those changes settle. Only the newest preview is retained; an older preview cannot
apply or discard a newer proposal. Clear stale previews with Discard
and generate again. Closing a diff tab alone does not discard the pending proposal.

Disk-change monitoring covers workspace folders. Local dependencies outside those
folders are rechecked on Apply, but a concurrent external disk change during or
after that check might not be detected. Add external dependency folders to the
workspace before generating proposals to include them in monitoring. Avoid changing
dependencies during review, and run the appropriate build and tests after Apply.

## Limits and troubleshooting

- One active request and one retained proposal per extension host; one file per edit.
- Active source: 128 KiB; prompt: 4,000 UTF-8 bytes; model response and proposed
  file: 256 KiB each; explanation: 16 KiB. Model input token limits are checked too.
- Generation/validation and application each have a two-minute cancellation deadline.
  Cancel the progress notification to stop waiting. Provider cancellation is best
  effort and may not prevent provider charges for work already started.
- No language model: configure an eligible model in VS Code, grant requested access,
  and check provider or organization restrictions. AI availability is not guaranteed
  by installing the Bhash VSIX.
- Validation unavailable: use Java 17+ and a compiler containing this milestone.
  An older configured `bhash.compilerPath` may lack the new request; clear it to
  use the bundled compiler. No unchecked edit is applied as a fallback.
- Context too large: choose a larger-context model or reduce the file size.
- Bad generation: improve the request and provide relevant declarations in the
  chosen file. Models may misunderstand Bhash or invent APIs despite the reference.

Automated tests use deterministic model responses, without provider accounts or
paid calls. They cover prompt/response bounds, failure and cancellation paths,
compiler syntax/type checks, project overlays, real editor diffs, application and
Undo. Live model quality and OS dictation accuracy require separate evaluation.
