// SPDX-License-Identifier: Apache-2.0
import {build} from 'esbuild';
import {readFile, mkdir, cp, rm, writeFile} from 'node:fs/promises';
import {contextualKeywords} from './src/keywords.mjs';
import {createHash} from 'node:crypto';
import {compilerRelease, releaseHtml} from './src/release-version.mjs';
const grammar = await readFile('../src/main/antlr4/Bhash.g4', 'utf8');
const hexConstantsExample = await readFile('../book/examples/hex-constants.bhash', 'utf8');
const pythonExample = await readFile('../examples/python-browser.bhash', 'utf8');
const words = [...grammar.matchAll(/^([A-Z][A-Z_0-9]*)\s*:\s*'([^']+)'/gm)]
  .filter(([, , value]) => /\p{L}/u.test(value)).map(([, token, value]) => ({token, value}));
words.push(...contextualKeywords);
await rm('dist', {recursive: true, force: true});
await mkdir('dist', {recursive: true});
await cp('public', 'dist', {recursive: true});
const compilerVersion = compilerRelease(await readFile('../DOWNLOADS.md', 'utf8'));
await writeFile('dist/index.html', releaseHtml(await readFile('public/index.html', 'utf8'), compilerVersion));
await writeFile('dist/version.json', JSON.stringify({schema: 1, compilerVersion, playgroundVersion: process.env.BHASH_PLAYGROUND_VERSION || compilerVersion,
  compilerSha256: '__BHASH_COMPILER_SHA256__', playgroundRevision: '__BHASH_PLAYGROUND_REVISION__'}, null, 2) + '\n');
await cp('../deploy/analytics/bhash-analytics.js', 'dist/bhash-analytics.js');
await build({entryPoints: ['src/app.js'], bundle: true, minify: true, target: ['es2022'], outfile: 'dist/app.js',
  define: {BHASH_KEYWORDS: JSON.stringify(words), BHASH_PYTHON_EXAMPLE: JSON.stringify(pythonExample),
    BHASH_HEX_CONSTANTS_EXAMPLE: JSON.stringify(hexConstantsExample)}, legalComments: 'eof'});
const cache = createHash('sha256');
for (const file of ['index.html', 'app.js', 'style.css', 'library.json']) cache.update(await readFile('dist/' + file));
await writeFile('dist/sw.js', (await readFile('public/sw.js', 'utf8')).replace('__BHASH_WEB_CACHE__', cache.digest('hex').slice(0, 20)));
const lock = JSON.parse(await readFile('package-lock.json', 'utf8'));
const licenses = [];
for (const [directory, info] of Object.entries(lock.packages)) {
  if (!directory.startsWith('node_modules/') || info.dev) continue;
  let license;
  for (const name of ['LICENSE', 'LICENSE.md', 'LICENSE.txt', 'LICENSE-MIT']) {
    try { license = await readFile(`${directory}/${name}`, 'utf8'); break; } catch {}
  }
  if (!license) throw new Error(`Missing redistributable license for ${directory}`);
  licenses.push(`${directory.slice(13)} ${info.version}\n${license}`);
}
await writeFile('dist/THIRD_PARTY_LICENSES.txt', licenses.join('\n\n'));
for (const file of ['LICENSE', 'NOTICE', 'LICENSING.md', 'THIRD_PARTY_NOTICES.md']) await cp(`../${file}`, `dist/${file}`);
