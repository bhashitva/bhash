# SPDX-License-Identifier: Apache-2.0
"""Map repository documents to public paths accepted by Pages packaging."""


def page_path(source):
    if source.startswith('.github/release-notes/'):
        source = source.removeprefix('.github/')
    return source[:-3] + '.html'


def markdown_path(output):
    if output.startswith('release-notes/'):
        output = '.github/' + output
    return output[:-5] + '.md'
