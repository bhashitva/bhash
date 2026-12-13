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
