// SPDX-License-Identifier: Apache-2.0
import {parentOrigin} from './runner-config.js';
import {inputViews, MAX_LINE, submitInput} from './browser-console.js';

const interactiveAvailable = self.crossOriginIsolated && typeof SharedArrayBuffer === 'function';
let worker, nonce, stopping, input, waiting = false;
const send = data => parent.postMessage({...data, nonce}, parentOrigin);

function finish(result) {
  clearTimeout(stopping);
  worker?.terminate();
  worker = undefined;
  waiting = false;
  send({type: 'result', ...result});
}

addEventListener('message', event => {
  if (event.source !== parent || event.origin !== parentOrigin || !event.data) return;
  const message = event.data;
  if (message.type === 'stop' && worker) {
    if (waiting) {
      finish({exitCode: 1});
    } else {
      worker.postMessage({type: 'cancel'});
      clearTimeout(stopping);
      stopping = setTimeout(() => finish({exitCode: 1}), 1000);
    }
    return;
  }
  if (message.type === 'console-input' && message.nonce === nonce && waiting) {
    const value = message.value;
    if (value !== null && (typeof value !== 'string' || value.length > MAX_LINE || /[\r\n]/.test(value))) return;
    waiting = false;
    submitInput(input, value);
    return;
  }
  if (message.type !== 'start' || nonce || typeof message.nonce !== 'string' ||
      typeof message.input !== 'string' || message.input.length > MAX_LINE) return;
  nonce = message.nonce;
  try {
    if (message.interactive) {
      if (!interactiveAvailable) throw new Error('Live input is unavailable. Use the Input tab to enter input before running.');
      input = inputViews();
    }
    worker = new Worker(new URL('./playground-worker.js', import.meta.url), {type: 'module'});
    worker.onmessage = ({data}) => {
      if (data.type === 'console-read') {
        if (stopping) { finish({exitCode: 1}); return; }
        waiting = true;
        send(data);
      } else if (['running', 'loading', 'console-output'].includes(data.type)) {
        send(data);
      } else {
        finish(data);
      }
    };
    worker.onerror = event => finish({errors: event.message || 'WebAssembly failed to load', exitCode: 1});
    worker.postMessage({input: message.input, consoleBuffer: input?.buffer});
  } catch (error) {
    finish({errors: String(error), exitCode: 1});
  }
});
send({type: 'ready', interactiveAvailable});
