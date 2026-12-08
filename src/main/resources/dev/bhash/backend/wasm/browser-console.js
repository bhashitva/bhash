// SPDX-License-Identifier: Apache-2.0
export const MAX_LINE = 16384;
// Only the execution iframe and its worker share this buffer.
const WAITING = -2;
const EOF = -1;

export function inputViews(buffer = new SharedArrayBuffer(4 + MAX_LINE * 2)) {
  return {buffer, state: new Int32Array(buffer, 0, 1), line: new Uint16Array(buffer, 4)};
}

export function submitInput({state, line}, value) {
  if (value !== null) {
    for (let i = 0; i < value.length; i++) line[i] = value.charCodeAt(i);
  }
  Atomics.store(state, 0, value === null ? EOF : value.length);
  Atomics.notify(state, 0, 1);
}

export function attachConsole(setModuleImports, buffer) {
  const {state, line} = inputViews(buffer);
  let output = '', errors = '', timer;
  let lastFlush = performance.now();
  function flush() {
    clearTimeout(timer);
    timer = undefined;
    if (output || errors) {
      self.postMessage({type: 'console-output', output, errors});
      output = errors = '';
    }
    lastFlush = performance.now();
  }
  setModuleImports('bhash-console', {
    readLine() {
      if (Atomics.load(state, 0) === EOF) return null;
      flush();
      Atomics.store(state, 0, WAITING);
      self.postMessage({type: 'console-read'});
      Atomics.wait(state, 0, WAITING);
      const length = Atomics.load(state, 0);
      return length === EOF ? null : String.fromCharCode(...line.subarray(0, length));
    },
    write(text, error) {
      if (error) errors += text;
      else output += text;
      // A tight WASM loop can keep timers from firing.
      if (performance.now() - lastFlush >= 50) flush();
      else timer ??= setTimeout(flush, 50);
    }
  });
  return flush;
}
