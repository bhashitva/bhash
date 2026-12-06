// SPDX-License-Identifier: Apache-2.0
// Both VMs live in the disposable execution worker, never on the UI thread.
export const pythonBase = 'https://cdn.jsdelivr.net/pyodide/v0.29.3/full/';
const limit = 1_048_576;
const utf8 = new TextEncoder();
export async function preparePython(setModuleImports) {
    const config = await fetch(new URL('./python-config.json', import.meta.url));
    if (!config.ok) throw new Error('Missing browser Python configuration');
    const configuration=await config.json();
    if (!configuration.enabled) return;
    self.postMessage({type:'loading', message:'Loading Python / पाइथन लोड हो रहा है…'});
    const {loadPyodide} = await import(pythonBase + 'pyodide.mjs');
    const python = await loadPyodide({indexURL:pythonBase, stdout:()=>{}, stderr:()=>{}});
    self.postMessage({type:'loading', message:'Loading NumPy / NumPy लोड हो रहा है…'});
    const requirements=configuration.environment;
    if(requirements && python.version!==requirements.pyodide)throw new Error('Python runtime does not match the project Pyodide version');
    const requested=Object.values(requirements?.packages??{}).map(value=>value.load);
    await python.loadPackage([...new Set(['numpy',...requested])]);
    const response = await fetch(new URL('./python-worker.py', import.meta.url));
    if (!response.ok) throw new Error('Missing browser Python protocol');
    const scope = python.toPy({__name__:'bhash_browser'});
    python.runPython(await response.text(), {globals:scope});
    python.runPython('_browser_state = {"handles": {}, "next_handle": 1}', {globals:scope});
    if(requirements) {
        const packages=Object.fromEntries(Object.entries(requirements.packages).map(([name,value])=>[name,value.version]));
        const expected=python.toPy({version:'',packages});
        try {
            try {scope.set('_browser_environment',expected);python.runPython('environment_report(_browser_environment); None',{globals:scope});}
            finally {scope.delete('_browser_environment');expected.destroy();}
        } catch(error) {scope.destroy();throw error;}
    }
    let closed = false, disposed = false;
    setModuleImports('bhash-python', {
        exchange(request, input, output) {
            if (closed) throw new Error('Python session is closed');
            if (utf8.encode(request).length >= limit) throw new Error('Python request exceeds the frame limit');
            scope.set('_browser_request', request);
            let incoming, outgoing, buffer;
            try {
                const bytes = input.slice();
                if (bytes.byteLength > 8 * 1024 * 1024) throw new Error('Python binary input exceeds the limit');
                incoming = python.toPy(bytes);
                scope.set('_browser_binary', incoming);
                python.runPython('_browser_header, _browser_output = dispatch_binary(_browser_request, _browser_state, {}, bytes(_browser_binary))', {globals:scope});
                const result = python.runPython('_browser_header.decode("ascii")', {globals:scope});
                if (typeof result !== 'string' || utf8.encode(result).length > limit) throw new Error('Invalid Python response');
                outgoing = scope.get('_browser_output');
                buffer = outgoing.getBuffer('u8');
                const count = JSON.parse(result).binary ?? 0;
                if (!Number.isInteger(count) || count < 0 || count > 8 * 1024 * 1024 || count !== buffer.data.byteLength)
                    throw new Error('Invalid Python binary response');
                if (count) output.set(buffer.data);
                return result;
            } catch (error) { closed = true; throw error; }
            finally {
                buffer?.release(); outgoing?.destroy(); incoming?.destroy();
                for (const name of ['_browser_request','_browser_binary','_browser_header','_browser_output']) scope.delete(name);
            }
        },
        close() {
            closed = true;
            if (!disposed) { disposed = true; scope.destroy(); }
        }
    });
}
