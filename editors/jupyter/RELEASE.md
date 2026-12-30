# Bhash Jupyter kernel 0.1.23

[हिन्दी संस्करण](RELEASE-hi.md)

The kernel runs Bhash cells in a local JVM. The bundled compiler also supports Devanagari assembly listings for native builds from a terminal. It bundles Bhash compiler **0.36.0**, the matching standard-library catalog and prebuilt keyword/library controls for Notebook 7 and JupyterLab 4. The notebook kernel executes Bhash in a local JVM worker; typed Python wrappers, persistent Python handles and inline charts remain available with their documented dependencies. See the [Python guide](../../docs/python-interop.en.md).

Install or upgrade from [PyPI](https://pypi.org/project/bhash-jupyter/). With Python 3.11 or 3.12 and a full JDK 17+ on PATH, run these commands in the Python environment that will run the Jupyter server:

```sh
python -m pip install --upgrade "bhash-jupyter[notebook]"
python -m bhash_jupyter.install
python -m notebook
```

For JupyterLab, use `[lab]` and `python -m jupyterlab`. Select **Bhash (भाष)** in the notebook's kernel picker. Preserve custom compiler, Java and JDBC-driver registration options when upgrading, then restart the server and reload the browser. The [installation guide](README.md#install) includes separate-environment commands, verification and troubleshooting.

This release's [GitHub wheel, example notebooks and checksums](https://github.com/bhashitva/bhash/releases/tag/jupyter-0.1.23) remain available for a versioned download. The PyPI wheel is identical to the tested GitHub wheel; automated publication verifies its bundled compiler against the compiler release. See the [current download catalog](../../DOWNLOADS.md#jupyter-kernel) for subsequent releases.
