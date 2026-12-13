# Publishing the Bhash documentation

[हिन्दी संस्करण](documentation-publishing-hi.md)

The [Bhash documentation site](https://bhashitva.github.io/bhash/) is generated
from the Markdown in this repository. Update the relevant guide, tutorial,
book chapter, reference, or `DOWNLOADS.md` in the same pull request as the
change it describes. Follow the [language policy](i18n-policy.md) and update both registered editions.

GitHub Actions checks the documentation build in pull requests that change
those sources and publishes the current `main` documentation after updates
to `main`. GitHub release publication events also request a refresh of
`main` by dispatching the publishing workflow there. The `github-pages`
environment continues to accept deployments only from `main`, and publishing
an older tag does not roll the site back.

Add new published packages to the top of their sections in `DOWNLOADS.md`, run `python scripts/sync_downloads_hi.py`, and commit both download catalogs.
Link setup guides to those sections and use a version-independent local JAR
name in command examples. Keep fixed version numbers for historical notes
and commands that intentionally install a specific release.

The site's **Releases** link opens GitHub's live release list.
GitHub does not start workflows for most
events generated using the built-in `GITHUB_TOKEN`. A release workflow using
that token can explicitly run **Documentation on GitHub Pages** on `main` if
another deployment is needed after publishing. [GitHub workflow trigger rules](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/trigger-a-workflow)

Compiler releases also run **Release documentation**, which verifies the shipped compiler API, tests examples and attaches both book editions and the offline API reference to the compiler release. Book versions and package tables come from the download catalog. The always-running release consistency check requires an updated feature review for each compiler version. See the [book maintenance procedure](../book/MAINTAINING.en.md) for generation, publication and recovery.

To preview a committed revision from a local checkout:

```sh
python -m pip install -r book/requirements.txt
python scripts/build_docs_site.py
python -m http.server 8000 --directory target/docs-site
```

Open <http://localhost:8000/> to browse the site. The build checks local
page, image and heading links. Links to executable examples and other
repository files open on GitHub at the revision used for that deployment.

## VS Code Marketplace releases

**VS Code Marketplace release** publishes the exact VSIX attached to the matching
compiler release; it never rebuilds the extension or assigns a separate version.
The release builder and Marketplace publisher both require the extension's JSON
and VSIX XML versions to equal the compiler version and its bundled JAR to match
the compiler SHA-256. Published compiler and VSIX checksums are checked before
upload. A successful run also downloads the public Marketplace package and
requires identical VSIX bytes and the same compiler hash. Missing packages,
version mismatches, downgrades, changed existing versions and verification
timeouts fail the workflow instead of reporting a successful release.

The workflow follows successful `Publish verified *` workflows on `main`.
Compiler release events dispatch it on `main`; the publisher's built-in token
does not generate release events, so the workflow-completion trigger covers that
case. A check every 30 minutes catches missed events and retries interrupted
publication. Manual dispatch exercises authentication even if the current
extension is already published. Existing matching versions are never replaced.

Enable publishing once with Marketplace **Trusted Publishing**. Configure the
GitHub environment `vscode-marketplace` to allow deployment from the branch
`main` only, then create a policy on publisher `bhashitva` with repository owner
`bhashitva`, repository `bhash`, workflow `publish-vscode-marketplace.yml` and
environment `vscode-marketplace`. The workflow requests a short-lived OIDC
credential only in its publishing job. Pull requests have no publishing
permission and run only tests plus read-only public-package verification.
No Marketplace personal access token is stored. Follow Microsoft's
[Trusted Publishing setup](https://code.visualstudio.com/api/working-with-extensions/publishing-extension#publish-with-github-actions-and-trusted-publishing).

For recovery, open **Actions → VS Code Marketplace release → Run workflow** on
`main`. It selects the latest stable public compiler and its matching VSIX
automatically. If Marketplace verification takes longer than 20 minutes, let it
finish and rerun; do not rebuild, renumber or replace the already uploaded VSIX.

## Jupyter kernel releases on PyPI

**Jupyter PyPI release** follows successful `Publish verified *` workflows and
compiler release events, with a 30-minute recovery check and manual dispatch on
`main`. It takes `kernel_version` from the compiler's published `release-info.json`
and selects that GitHub Jupyter release. Kernel and compiler version numbers have
separate histories; matching means that both releases declare the same compiler
version, source revision and JAR SHA-256. New compiler bytes require a new kernel
version; existing kernel versions are never rebuilt or replaced.

The workflow verifies the standalone compiler checksum, the kernel release's
provenance/checksum manifest, the wheel metadata, every wheel RECORD hash and the
bundled compiler JAR. The compiler-release staging gate uses the same verifier.
Only the exact tested wheel goes to PyPI. After upload, the workflow downloads
PyPI's public wheel and requires identical wheel bytes and compiler hash before
reporting success. A conflicting or yanked version, downgrade, missing package
or failed verification stops publication. Retries verify an existing matching
version instead of replacing it.

Configure the GitHub environment `jupyter-pypi` for deployment from branch `main`
only. In [PyPI account publishing settings](https://pypi.org/manage/account/publishing/),
add a pending GitHub Trusted Publisher with project name `bhash-jupyter`, owner
`bhashitva`, repository `bhash`, workflow `publish-jupyter-pypi.yml` and environment
`jupyter-pypi`. For an existing project, add those same details in that project's
publishing settings. No API token is stored; the official PyPA publishing action
uses a short-lived OIDC identity. Pull requests only run tests and read-only
release validation. See [PyPI Trusted Publishing](https://docs.pypi.org/trusted-publishers/creating-a-project-through-oidc/).

The first successful trusted publication creates the PyPI project. Until that
activation completes, use the GitHub wheel in the [kernel download catalog](../DOWNLOADS.md#jupyter-kernel).
After activation, install or upgrade in the Jupyter server's Python environment:

```sh
python -m pip install --upgrade "bhash-jupyter[lab]"
```

Restart the Jupyter server and reload its browser afterward. To recover an
interrupted publication, dispatch **Jupyter PyPI release** on `main`; do not
repackage a wheel or use a different compiler to fill an existing version.
