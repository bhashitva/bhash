// SPDX-License-Identifier: Apache-2.0
const {test}=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
const deferred=()=>{let resolve;const promise=new Promise(r=>resolve=r);return {promise,resolve};};
class CancellationTokenSource {
    constructor(){const listeners=new Set();this.token={isCancellationRequested:false,onCancellationRequested:callback=>{listeners.add(callback);return {dispose:()=>listeners.delete(callback)};}};this.listeners=listeners;}
    cancel(){this.token.isCancellationRequested=true;for(const listener of [...this.listeners])listener();}dispose(){this.listeners.clear();}
}
class CancellationError extends Error {constructor(){super('Cancelled');this.name='Canceled';}}
function harness(t){
    class Uri {constructor(scheme,authority='',filePath='/project/main.bhash'){Object.assign(this,{scheme,authority,path:filePath,fsPath:filePath});}toString(){return `${this.scheme}://${this.authority}${this.path}`;}static from(parts){return new Uri(parts.scheme,parts.authority,parts.path);}}
    const uri=(...args)=>new Uri(...args);
    const original='फलन मुख्य()->शून्य { लिखो(१); }\n',document={uri:uri('file'),languageId:'bhash',version:1,isClosed:false,text:original,getText(){return this.text;},offsetAt:p=>p.character,positionAt:n=>({line:0,character:n})};
    const editor={document,selection:{start:{character:0},end:{character:original.length}},edit:async callback=>{callback({replace:(_range,text)=>{document.text=text;document.version++;}});return true;}};
    const state={models:[],messages:[],validation:[],diffs:[],output:[],errors:[],commands:new Map(),trusted:true,member:true,progress:undefined,validationResult:{valid:true,diagnostics:{},context:{files:['/project/main.bhash'],roots:['/project']}},prompt:'request'};
    const disposable=()=>({dispose(){}});
    const vscode={CancellationTokenSource,CancellationError,Uri,Range:class{},LanguageModelChatMessage:{User:text=>({role:1,content:text})},ProgressLocation:{Notification:1},
        workspace:{textDocuments:[document],get isTrusted(){return state.trusted;},getWorkspaceFolder:()=>state.member?{}:undefined,getConfiguration:()=>({get:(_key,fallback)=>fallback}),registerTextDocumentContentProvider:(_scheme,provider)=>{state.provider=provider;return disposable();},onDidChangeWorkspaceFolders:callback=>{state.folders=callback;return disposable();},createFileSystemWatcher:()=>({dispose(){},onDidChange:callback=>{state.fileChanged=callback;return disposable();},onDidCreate:()=>disposable(),onDidDelete:()=>disposable()}),openTextDocument:async()=>document},
        window:{activeTextEditor:editor,visibleTextEditors:[editor],createOutputChannel:()=>({appendLine:text=>state.output.push(text),show(){},dispose(){}}),showErrorMessage:message=>state.errors.push(message),showInputBox:async options=>{state.inputOptions=options;return state.prompt;},showQuickPick:async choices=>choices[0],showTextDocument:async()=>{vscode.window.activeTextEditor=editor;return editor;},withProgress:async(_options,callback)=>{state.progress=new CancellationTokenSource();return callback({},state.progress.token);}},
        languages:{getDiagnostics:()=>[]},commands:{registerCommand:(id,callback)=>{state.commands.set(id,callback);return disposable();},executeCommand:async(...args)=>{state.diffs.push(args);vscode.window.activeTextEditor={document:{uri:args[2]}};}}};
    const model={name:'Test model',id:'test',vendor:'test',maxInputTokens:100000,countTokens:async()=>100,sendRequest:async messages=>{
        state.messages.push(messages);return {text:(async function*(){yield JSON.stringify({code:'फलन मुख्य()->शून्य { लिखो(२); }\n',explanation:'changed'});})()};}};
    state.models=[model];
    const module={exports:{}};vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../dist/ai.js'),'utf8'),{module,exports:module.exports,Buffer,console,process,setTimeout,clearTimeout,require:name=>name==='vscode'?vscode:require(name)});
    const assistant=new module.exports.AiAssistant({asAbsolutePath:file=>path.join(__dirname,'..',file)},{selectModels:async()=>state.models,validate:async(...args)=>{state.validation.push(args);return state.validate?state.validate(...args):state.validationResult;}});
    t.after(()=>assistant.dispose());return {state,document,editor,vscode,assistant,model,original,cancellable:module.exports.cancellable};
}
test('Generate/Edit/Fix preview validated edits without saving; apply revalidates and uses one editor edit',async t=>{
    for(const action of ['generate','edit','fix']){
        const h=harness(t);assert.equal((await h.assistant.run(action)).status,'preview');assert.match(h.state.inputOptions.prompt,/dictate/);assert.equal(h.document.text,h.original);
        assert.equal(h.state.validation.length,1);assert.equal(h.state.diffs[0][0],'vscode.diff');assert.equal((await h.assistant.apply()).status,'applied');assert.equal(h.state.validation.length,2);assert.match(h.document.text,/लिखो\(२\)/);await assert.rejects(h.assistant.apply(),/no pending/);
    }
});
test('Explain returns plain output without validation, preview or source changes',async t=>{
    const h=harness(t);h.model.sendRequest=async()=>({text:(async function*(){yield 'यह प्रोग्राम एक लिखता है।';})()});
    assert.equal((await h.assistant.run('explain','समझाओ')).status,'explained');assert.equal(h.document.text,h.original);assert.equal(h.state.validation.length,0);assert.equal(h.state.diffs.length,0);assert.match(h.state.output.join(''),/एक लिखता/);
});
test('invalid responses, unavailable models and token limits fail before any edit',async t=>{
    const h=harness(t);h.state.models=[];await assert.rejects(h.assistant.run('edit','change'),/No language model/);
    h.state.models=[h.model];h.model.maxInputTokens=1;await assert.rejects(h.assistant.run('edit','change'),/context window/);
    h.model.maxInputTokens=1000;h.model.sendRequest=async()=>({text:(async function*(){yield 'bad JSON';})()});await assert.rejects(h.assistant.run('edit','change'),/valid edit/);
    assert.equal(h.document.text,h.original);assert.equal(h.state.diffs.length,0);
});
test('compiler failures and malformed validation reports never offer an applicable edit',async t=>{
    const h=harness(t);for(const report of [{valid:false,diagnostics:{file:[{message:'wrong return type'}]}},null,{valid:true,diagnostics:{file:[{message:'error'}]}},{valid:true,diagnostics:{}}]){
        h.state.validationResult=report;await assert.rejects(h.assistant.run('fix','repair'),/validation failed|invalid project context/);await assert.rejects(h.assistant.apply(),/no pending/);
    }assert.equal(h.document.text,h.original);
});
test('changed buffers invalidate an in-flight request and later application; apply checks latest project errors',async t=>{
    const h=harness(t),hold=deferred(),entered=deferred(),send=h.model.sendRequest;
    h.model.sendRequest=async(...args)=>{entered.resolve();await hold.promise;return send(...args);};
    const pending=h.assistant.run('edit','change');await entered.promise;h.document.version++;hold.resolve();await assert.rejects(pending,/source or workspace changed/);assert.equal(h.document.text,h.original);
    h.model.sendRequest=send;await h.assistant.run('edit','change');h.document.version++;await assert.rejects(h.assistant.apply(),/source or workspace changed/);
    h.vscode.window.activeTextEditor=h.editor;await h.assistant.run('edit','change');h.state.validationResult={valid:false,diagnostics:{file:[{message:'sibling changed'}]}};await assert.rejects(h.assistant.apply(),/sibling changed/);
});
test('cancellation releases a hung provider and streaming response, blocks concurrent requests and keeps source unchanged',async t=>{
    const h=harness(t),entered=deferred();h.model.sendRequest=async()=>{entered.resolve();return new Promise(()=>{});};
    let pending=h.assistant.run('edit','change');await entered.promise;await assert.rejects(h.assistant.run('edit','other'),/already running/);h.state.progress.cancel();await assert.rejects(pending,/Cancelled/);
    const streaming=deferred();h.model.sendRequest=async()=>({text:{[Symbol.asyncIterator](){return {next:()=>{streaming.resolve();return new Promise(()=>{});}};}}});
    pending=h.assistant.run('edit','change');await streaming.promise;h.state.progress.cancel();await assert.rejects(pending,/Cancelled/);assert.equal(h.document.text,h.original);
});
test('workspace trust, ownership and removal prevent model access and stale writes',async t=>{
    const h=harness(t);h.state.trusted=false;await assert.rejects(h.assistant.run('generate','request'),/Trust/);await assert.rejects(h.assistant.apply(),/Trust/);assert.equal(h.state.messages.length,0);
    h.state.trusted=true;h.state.member=false;await assert.rejects(h.assistant.run('generate','request'),/workspace/);assert.equal(h.state.messages.length,0);
    h.state.member=true;await h.assistant.run('edit','request');h.state.member=false;h.state.folders();await assert.rejects(h.assistant.apply(),/no pending/);
});
test('superseded previews cannot apply a different proposal and discarded proposals cannot be applied',async t=>{
    const h=harness(t);await h.assistant.run('edit','request');const old=h.vscode.window.activeTextEditor;
    h.vscode.window.activeTextEditor=h.editor;await h.assistant.run('edit','request');h.vscode.window.activeTextEditor=old;await assert.rejects(h.assistant.apply(),/superseded/);
    h.vscode.window.activeTextEditor=h.editor;h.assistant.discard();await assert.rejects(h.assistant.apply(),/no pending/);assert.equal(h.document.text,h.original);
});
test('discard cancels validation already waiting to apply and prevents a late write',async t=>{
    const h=harness(t);await h.assistant.run('edit','request');const entered=deferred();h.state.validate=()=>{entered.resolve();return new Promise(()=>{});};
    const pending=h.assistant.apply();await entered.promise;h.assistant.discard();await assert.rejects(pending,/Cancelled/);assert.equal(h.document.text,h.original);
});
test('title commands use the clicked visible file and never fall back to another active document',async t=>{
    const h=harness(t),other={...h.document,uri:new h.vscode.Uri('file','','/project/private.bhash'),text:'private unrelated source'};
    h.vscode.window.activeTextEditor={document:other};h.vscode.window.visibleTextEditors.push(h.vscode.window.activeTextEditor);
    await h.state.commands.get('bhash.ai.explain')(h.document.uri);assert.equal(h.state.messages.length,1);assert.match(h.state.messages[0][0].content,/लिखो/);assert.doesNotMatch(h.state.messages[0][0].content,/private unrelated source/);
    await h.state.commands.get('bhash.ai.explain')(new h.vscode.Uri('file','','/project/closed.bhash'));assert.equal(h.state.messages.length,1);assert.match(h.state.errors.join(''),/workspace .bhash file/);
});
test('a title action on an older inactive preview cannot apply or discard the latest proposal',async t=>{
    const h=harness(t);await h.assistant.run('edit','request');const old=h.vscode.window.activeTextEditor.document.uri;
    h.vscode.window.activeTextEditor=h.editor;await h.assistant.run('edit','request');
    await h.state.commands.get('bhash.ai.apply')(old);assert.equal(h.document.text,h.original);assert.match(h.state.errors.join(''),/superseded/);
    await h.state.commands.get('bhash.ai.discard')(old);
    const newest=h.vscode.window.activeTextEditor;h.vscode.window.activeTextEditor={document:{uri:old}};
    await h.state.commands.get('bhash.ai.discard')();assert.match(h.state.errors.join(''),/superseded/);
    h.vscode.window.activeTextEditor=newest;assert.equal((await h.assistant.apply()).status,'applied');
});
test('sibling edits and project file events during validation or editor reveal prevent a stale Apply',async t=>{
    const h=harness(t),sibling={...h.document,uri:new h.vscode.Uri('file','','/project/helper.bhash')};h.vscode.workspace.textDocuments.push(sibling);
    await h.assistant.run('edit','request');const reveal=h.vscode.window.showTextDocument;
    h.vscode.window.showTextDocument=async()=>{sibling.version++;return reveal();};await assert.rejects(h.assistant.apply(),/changed after validation/);assert.equal(h.document.text,h.original);
    h.vscode.window.showTextDocument=reveal;h.state.validate=async()=>{h.state.fileChanged(sibling.uri);return h.state.validationResult;};await assert.rejects(h.assistant.apply(),/changed during validation/);assert.equal(h.document.text,h.original);
    h.state.validationResult.context.files.push('/project/bindings/contract.txt');h.state.validate=async()=>{h.state.fileChanged(new h.vscode.Uri('file','','/project/bindings/contract.txt'));return h.state.validationResult;};await assert.rejects(h.assistant.apply(),/changed during validation/);
});
test('unrelated editor metadata and other projects do not invalidate checked proposals',async t=>{
    const h=harness(t);await h.assistant.run('edit','request');const reveal=h.vscode.window.showTextDocument;
    h.vscode.window.showTextDocument=async()=>{h.state.fileChanged(new h.vscode.Uri('file','','/project/user-data/state.json'));h.vscode.workspace.textDocuments.push({uri:new h.vscode.Uri('file','','/other-project/main.bhash'),version:2});return reveal();};
    assert.equal((await h.assistant.apply()).status,'applied');
});
