// SPDX-License-Identifier: Apache-2.0
const assert = require('node:assert/strict');
module.exports = async function checkLiveConsole(page) {
  await page.selectOption('#mode', 'scratch');
  assert.equal(await page.locator('#live-input').isEnabled(), true, 'Live input requires cross-origin isolation');
  await page.locator('#live-input').check();
  await page.locator('.cm-content').fill('लिखो("पहला"); स्थिर अंक: पूर्णांक = पढ़ो(); लिखो(अंक + १);');
  await page.click('#run');
  await page.locator('#console-form').waitFor({state: 'visible', timeout: 240000});
  assert.ok((await page.locator('#output').textContent()).includes('पहला'), 'Output must arrive before interactive input');
  await page.locator('#console-line').fill('५');
  await page.locator('#console-form button[type="submit"]').click();
  await page.waitForFunction(() => /^(Finished|Could not run|Execution stopped)/.test(document.querySelector('#status').textContent), null, {timeout: 30000});
  assert.ok((await page.locator('#status').textContent()).startsWith('Finished (exit 0)'), await page.locator('#errors').textContent());
  assert.equal((await page.locator('#output').textContent()).replaceAll('\r\n', '\n'), 'पहला\n६\n');
  await page.locator('#live-input').uncheck();
  console.log('PASS live console output, waiting input and Devanagari numeric input');
};
