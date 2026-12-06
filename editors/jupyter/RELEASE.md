# Bhash Jupyter kernel 0.1.19

[हिन्दी संस्करण](RELEASE-hi.md)

Bundles Bhash compiler **0.31.0** with generated typed Python wrappers, keyword arguments, constructors, methods and attributes. Local JVM/CLR programs use trusted CPython; browser programs use Pyodide. The JVM notebook supports persistent Python handles and inline charts. Python packages are optional external dependencies. See the [Python guide](../../docs/python-interop.en.md).

Select **📚 संहिता** in the notebook toolbar to open the standard-library lookup.

```sh
python -m pip install --upgrade "bhash-jupyter[lab] @ https://github.com/bhashitva/bhash/releases/download/jupyter-0.1.19/bhash_jupyter-0.1.19-py3-none-any.whl"
python -m bhash_jupyter.install
```

For Notebook 7, use `[notebook]` instead of `[lab]`. Restart the Jupyter server and reload your browser after installing. The [kernel guide](https://github.com/bhashitva/bhash/blob/jupyter-0.1.19/editors/jupyter/README.md) covers setup and use. The release includes the Hindi starter and compression notebooks, provenance and SHA-256 checksums.
