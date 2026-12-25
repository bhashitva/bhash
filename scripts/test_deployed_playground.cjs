// SPDX-License-Identifier: Apache-2.0
const assert = require('node:assert/strict');
const {readFileSync} = require('node:fs');
const {join} = require('node:path');
const {chromium} = require('playwright');
const origin = process.env.BHASH_PLAYGROUND_URL || 'http://localhost:8080';
(async () => {
  const browser = await chromium.launch({headless: true, ...(process.env.BHASH_BROWSER_CHANNEL ? {channel: process.env.BHASH_BROWSER_CHANNEL} : {})});
  try {
    const page = await browser.newPage();
    const response = await page.request.get(origin + '/version.json');
    assert.equal(response.status(), 200);
    const metadata = await response.json();
    assert.equal(metadata.compilerVersion, process.env.BHASH_EXPECTED_COMPILER);
    assert.equal(metadata.compilerSha256, process.env.BHASH_EXPECTED_COMPILER_SHA256);
    await page.goto(origin);
    await page.waitForFunction(() => !document.querySelector('#run').disabled);
    assert.equal(await page.getByRole('link', {name: /^Download the Bhash command-line compiler/}).textContent(), `CLI ${metadata.compilerVersion} ↗`);
    const hexOutput = readFileSync(join(__dirname, '../book/examples/hex-constants.expected.txt'), 'utf8').replaceAll('\r\n', '\n');
    const examples = [
      ['hello', 'नमस्ते, दुनिया!\n'],
      ['hex-constants', hexOutput],
      ['factorial', 'गुणनफल: १२०\n'],
      ['types', 'तैयार २ ३\nसत्य सत्य\n']
    ];
    for (const [example, expected] of examples) {
      await page.selectOption('#example', example);
      if (example === 'hex-constants') assert.equal(await page.locator('#mode').inputValue(), 'program');
      await page.click('#run');
      await page.waitForFunction(() => /^(Finished|Could not run|Execution stopped|Runtime loading timed out|Compilation timed out)/.test(document.querySelector('#status').textContent), null, {timeout: 240000});
      assert.ok((await page.locator('#status').textContent()).startsWith('Finished (exit 0)'), await page.locator('#errors').textContent());
      assert.equal((await page.locator('#output').textContent()).replaceAll('\r\n', '\n'), expected);
      console.log('PASS deployed Playground:', example);
    }
    await require('./playground_console_checks.cjs')(page);
    console.log('Verified live compiler identity and real browser WebAssembly execution:', JSON.stringify(metadata));
  } finally {
    await browser.close();
  }
})().catch(error => { console.error(error); process.exitCode = 1; });
