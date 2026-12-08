// SPDX-License-Identifier: Apache-2.0
import {attachConsole} from './browser-console.js';
import {preparePython} from './browser-python.js';
import {dotnet} from './_framework/dotnet.js';
self.onmessage = async ({data}) => {
  self.onmessage = null;
  let flush;
  try {
    const {getAssemblyExports, getConfig, setModuleImports} = await dotnet.create();
    if (data.consoleBuffer) flush = attachConsole(setModuleImports, data.consoleBuffer);
    await preparePython(setModuleImports);
    const api = (await getAssemblyExports(getConfig().mainAssemblyName)).BhashBrowser;
    self.onmessage = ({data: message}) => { if(message?.type === 'cancel') api.Cancel(); };
    self.postMessage({type: 'running'});
    const exitCode = await (flush ? api.RunInteractive() : api.Run(data.input));
    flush?.();
    self.onmessage = null;
    self.postMessage({output: api.Output(), errors: api.Errors(), exitCode});
  } catch (error) {
    flush?.();
    self.postMessage({errors: String(error), exitCode: 1});
  }
};
