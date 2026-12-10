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
