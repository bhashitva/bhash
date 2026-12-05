// SPDX-License-Identifier: Apache-2.0
// Both VMs live in the disposable execution worker, never on the UI thread.
export const pythonBase = 'https://cdn.jsdelivr.net/pyodide/v0.29.3/full/';
const limit = 1_048_576;
const utf8 = new TextEncoder();
export async function preparePython(setModuleImports) {
    const config = await fetch(new URL('./python-config.json', import.meta.url));
    if (!config.ok) throw new Error('Missing browser Python configuration');
    if (!(await config.json()).enabled) return;
    self.postMessage({type:'loading', message:'Loading Python / पाइथन लोड हो रहा है…'});
    const {loadPyodide} = await import(pythonBase + 'pyodide.mjs');
    const python = await loadPyodide({indexURL:pythonBase, stdout:()=>{}, stderr:()=>{}});
    self.postMessage({type:'loading', message:'Loading NumPy / NumPy लोड हो रहा है…'});
    await python.loadPackage('numpy');
    const response = await fetch(new URL('./python-worker.py', import.meta.url));
    if (!response.ok) throw new Error('Missing browser Python protocol');
    const scope = python.toPy({__name__:'bhash_browser'});
    python.runPython(await response.text(), {globals:scope});
    python.runPython('_browser_state = {"handles": {}, "next_handle": 1}', {globals:scope});
    let closed = false, disposed = false;
    setModuleImports('bhash-python', {
        exchange(request) {
            if (closed) throw new Error('Python session is closed');
            if (utf8.encode(request).length >= limit) throw new Error('Python request exceeds the frame limit');
            scope.set('_browser_request', request);
            try {
                const result = python.runPython('dispatch(_browser_request, _browser_state, {}).decode("ascii")', {globals:scope});
                if (typeof result !== 'string' || utf8.encode(result).length > limit) throw new Error('Invalid Python response');
                return result;
            } catch (error) { closed = true; throw error; }
            finally { scope.delete('_browser_request'); }
        },
        close() {
            closed = true;
            if (!disposed) { disposed = true; scope.destroy(); }
        }
    });
}
