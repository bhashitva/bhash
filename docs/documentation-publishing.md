# Publishing the Bhash documentation

The [Bhash documentation site](https://bhashitva.github.io/bhash/) is generated
from the Markdown in this repository. Update the relevant guide, tutorial,
book chapter, reference, or `DOWNLOADS.md` in the same pull request as the
change it describes.

GitHub Actions checks the documentation build in pull requests that change
those sources and publishes the current `main` documentation after updates
to `main`. GitHub release publication events also request a refresh of
`main` by dispatching the publishing workflow there. The `github-pages`
environment continues to accept deployments only from `main`, and publishing
an older tag does not roll the site back.

The download guide is maintained in `DOWNLOADS.md`, and the site's **Releases**
link opens GitHub's live release list. GitHub does not start workflows for most
events generated using the built-in `GITHUB_TOKEN`. A release workflow using
that token can explicitly run **Documentation on GitHub Pages** on `main` if
another deployment is needed after publishing. [GitHub workflow trigger rules](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/trigger-a-workflow)

To preview a committed revision from a local checkout:

```sh
python -m pip install -r book/requirements.txt
python scripts/build_docs_site.py
python -m http.server 8000 --directory target/docs-site
```

Open <http://localhost:8000/> to browse the site. The build checks local
page, image and heading links. Links to executable examples and other
repository files open on GitHub at the revision used for that deployment.
