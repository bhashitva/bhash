# Bhash Jupyter kernel 0.1.18

The Hindi standard-library lookup now uses **संहिता**. This release bundles Bhash compiler **0.30.1**, which uses the same terminology in its diagnostics.

**हिन्दी:** मानक संहिता खोज के लिए नोटबुक की टूलबार में **📚 संहिता** चुनें। इस रिलीज़ में भाष संकलक **0.30.1** शामिल है।

```sh
python -m pip install --upgrade "bhash-jupyter[lab] @ https://github.com/bhashitva/bhash/releases/download/jupyter-0.1.18/bhash_jupyter-0.1.18-py3-none-any.whl"
python -m bhash_jupyter.install
```

For Notebook 7, use `[notebook]` instead of `[lab]`. Restart the Jupyter server and reload your browser after installing. The [kernel guide](https://github.com/bhashitva/bhash/blob/jupyter-0.1.18/editors/jupyter/README.md) covers setup and use. The release includes the Hindi starter and compression notebooks, provenance and SHA-256 checksums.
