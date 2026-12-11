// SPDX-License-Identifier: Apache-2.0
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {compilerRelease, releaseHtml} from './release-version.mjs';

test('compiler labels follow the compiler catalog rather than another package version', () => {
  for (const version of ['0.33.0', '0.40.0']) {
    const catalog = `## Standalone compiler\n\n| [${version}](https://github.com/bhashitva/bhash/releases/tag/bhash-${version}) | pending |\n\n## Playground container\n| [9.8.7](https://example.org) |`;
    assert.equal(compilerRelease(catalog), version);
    assert.equal(releaseHtml('<a href="bhash-__BHASH_COMPILER_VERSION__">CLI __BHASH_COMPILER_VERSION__</a>', compilerRelease(catalog)), `<a href="bhash-${version}">CLI ${version}</a>`);
  }
  assert.throws(() => compilerRelease('## Playground container\n| [0.33.0](https://example.org) |'));
  assert.throws(() => releaseHtml('CLI 0.32.0', '0.33.0'));
  assert.throws(() => releaseHtml('__BHASH_COMPILER_VERSION__', '<script>'));
});
