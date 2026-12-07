// SPDX-License-Identifier: Apache-2.0
const {test}=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
test('restricted workspaces register navigation but never validate or run Python commands',async()=>{
    const commands=new Map(),events=[],errors=[];let spawned=0,tools=0,codeLens;
    const disposable=()=>({dispose(){}}),listen=callback=>{events.push(callback);return disposable();};
    const vscode={workspace:{isTrusted:false,textDocuments:[],onDidOpenTextDocument:listen,onDidSaveTextDocument:listen,onDidChangeTextDocument:listen,onDidChangeConfiguration:listen,onDidGrantWorkspaceTrust:listen,onDidChangeWorkspaceFolders:listen,
        createFileSystemWatcher:()=>({dispose(){},onDidChange:listen,onDidCreate:listen,onDidDelete:listen})},
        commands:{registerCommand:(id,callback)=>{commands.set(id,callback);return disposable();}},
        window:{createOutputChannel:()=>({dispose(){},appendLine(){},show(){}}),showErrorMessage:message=>errors.push(message)},
        languages:{createDiagnosticCollection:()=>({dispose(){},clear(){}}),registerCodeActionsProvider:()=>disposable(),registerCodeLensProvider:(_selector,provider)=>{codeLens=provider;return disposable();}},
        CodeActionKind:{QuickFix:'quickfix'}};
    const module={exports:{}};
    vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../dist/python.js'),'utf8'),{module,exports:module.exports,Buffer,TextDecoder,AbortController,console,process,setTimeout,clearTimeout,require:name=>name==='vscode'?vscode:name==='node:child_process'?{spawn(){spawned++;throw Error('must not execute');}}:require(name)});
    const workflow=new module.exports.PythonWorkflow({asAbsolutePath:p=>p},{tools(){tools++;throw Error('must not select tools');}});
    for(const id of ['setup','doctor','generateWrappers','checkWrappers','configureWrappers'])await commands.get('bhash.python.'+id)();
    assert.equal(errors.length,5);assert.ok(errors.every(e=>e.includes('Trust this workspace')));assert.equal(spawned,0);assert.equal(tools,0);
    assert.deepEqual(Array.from(await codeLens.provideCodeLenses({uri:{scheme:'file'}})),[]);
    workflow.dispose();
});
