// SPDX-License-Identifier: Apache-2.0
const {test}=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs/promises'),path=require('node:path'),os=require('node:os'),vm=require('node:vm'),{EventEmitter}=require('node:events');
const delay=ms=>new Promise(r=>setTimeout(r,ms));
const deferred=()=>{let resolve;const promise=new Promise(r=>resolve=r);return {promise,resolve};};
async function harness(t){
    const root=await fs.realpath(await fs.mkdtemp(path.join(os.tmpdir(),'bhash-python-lifecycle-')));
    await fs.writeFile(path.join(root,'bhash.project'),'name=test\npython.version=3.11\n');
    await fs.writeFile(path.join(root,'bhash.python.json'),'{"schema":1,"wrappers":[]}');
    const commands=new Map(),events={},documents=[],diagnostics=new Map();let member=true,pause,child;
    const disposable=()=>({dispose(){}}),listen=name=>callback=>{events[name]=callback;return disposable();};
    const uri=file=>({scheme:'file',fsPath:file,toString:()=>file});
    const vscode={Uri:{file:uri},workspace:{isTrusted:true,textDocuments:documents,getWorkspaceFolder:()=>member?{uri:uri(root)}:undefined,
        getConfiguration:()=>({get:(_key,fallback)=>fallback}),onDidOpenTextDocument:listen('open'),onDidSaveTextDocument:listen('save'),onDidChangeTextDocument:listen('change'),onDidChangeConfiguration:listen('config'),onDidGrantWorkspaceTrust:listen('trust'),onDidChangeWorkspaceFolders:listen('folders'),
        createFileSystemWatcher:()=>({dispose(){},onDidChange:listen('fileChange'),onDidCreate:listen('create'),onDidDelete:listen('delete')})},
        commands:{registerCommand:(id,callback)=>{commands.set(id,callback);return disposable();}},
        window:{createOutputChannel:()=>({dispose(){},appendLine(){},show(){}}),showErrorMessage(){},withProgress:(_options,callback)=>callback({}, {onCancellationRequested:()=>disposable()})},
        languages:{createDiagnosticCollection:()=>({dispose(){},clear:()=>diagnostics.clear(),set:(file,list)=>diagnostics.set(file.fsPath,list)}),registerCodeActionsProvider:()=>disposable(),registerCodeLensProvider:()=>disposable()},
        CodeActionKind:{QuickFix:'quickfix'},ProgressLocation:{Notification:1},DiagnosticSeverity:{Information:2,Warning:1,Error:0},Range:class {constructor(...args){this.args=args;}},Diagnostic:class {constructor(range,message,severity){Object.assign(this,{range,message,severity});}}};
    const fileApi={...fs,open:async(...args)=>{if(pause){const held=pause;pause=undefined;held.entered.resolve();await held.release.promise;}return fs.open(...args);}};
    const spawn=()=>{child=new EventEmitter();child.stdout=new EventEmitter();child.stderr=new EventEmitter();for(const stream of [child.stdout,child.stderr])stream.setEncoding=()=>stream;return child;};
    const module={exports:{}};
    vm.runInNewContext(await fs.readFile(path.join(__dirname,'../dist/python.js'),'utf8'),{module,exports:module.exports,Buffer,TextDecoder,AbortController,console,process,setTimeout,clearTimeout,require:name=>name==='vscode'?vscode:name==='node:fs/promises'?fileApi:name==='node:child_process'?{spawn}:require(name)});
    const workflow=new module.exports.PythonWorkflow({asAbsolutePath:p=>p},{tools:()=>({java:'java',jar:'compiler.jar'})});
    workflow.nearest=async()=>member?root:undefined;
    t.after(async()=>{workflow.dispose();assert.equal(path.dirname(root),await fs.realpath(os.tmpdir()));assert.ok(path.basename(root).startsWith('bhash-python-lifecycle-'));await fs.rm(root,{recursive:true,force:true});});
    return {root,workflow,commands,events,documents,diagnostics,uri,setMember:value=>member=value,hold:()=>{pause={entered:deferred(),release:deferred()};return pause;},child:()=>child};
}
test('environment saves ignore broken wrappers, and wrapper saves use the corrected registry before new mappings',async t=>{
    const h=await harness(t),registry=path.join(h.root,'bhash.python.json'),mapping=path.join(h.root,'new.json');
    await fs.writeFile(registry,'invalid');await h.workflow.save(h.root,true);
    const saved=[];
    const dirty=(file,text)=>({uri:h.uri(file),isDirty:true,save:async function(){saved.push(file);await fs.writeFile(file,text);this.isDirty=false;return true;}});
    h.documents.push(dirty(mapping,'{}'),dirty(registry,JSON.stringify({schema:1,wrappers:[{name:'new',mapping:'new.json',output:'new.bhash'}]})));
    await h.workflow.save(h.root);assert.deepEqual(saved,[registry,mapping]);
});
test('cancelled generation starts a fresh read-only diagnostic refresh',async t=>{
    const h=await harness(t),refreshed=deferred();
    h.workflow.validate=async(_root,generate,_name,signal)=>{if(generate){h.workflow.states.get(h.root).controller.abort();throw Error('cancelled');}assert.equal(signal.aborted,false);refreshed.resolve();return [];};
    await h.commands.get('bhash.python.generateWrappers')(h.uri(path.join(h.root,'bhash.project')));
    await Promise.race([refreshed.promise,delay(3000).then(()=>{throw Error('refresh did not run');})]);
});
test('a paused automatic schedule cannot cancel an explicit operation or revive a removed workspace',async t=>{
    const h=await harness(t),manifest=h.uri(path.join(h.root,'bhash.project')),state=h.workflow.state(h.root);
    state.environment={file:manifest.fsPath,code:'BHPY8201',message:'old'};state.fingerprint=await fs.readFile(manifest.fsPath,'utf8');
    let held=h.hold(),pending=h.workflow.schedule(manifest);await held.entered.promise;
    const controller=new AbortController();state.busy=true;state.controller=controller;held.release.resolve();await pending;
    assert.equal(controller.signal.aborted,false);assert.equal(state.timer,undefined);
    state.busy=false;held=h.hold();pending=h.workflow.schedule(manifest);await held.entered.promise;
    h.setMember(false);h.events.folders();held.release.resolve();await pending;await delay(500);assert.equal(h.workflow.states.size,0);
});
test('manifest deletion clears cached diagnostics and cancels its pending validation',async t=>{
    const h=await harness(t),manifest=path.join(h.root,'bhash.project'),state=h.workflow.state(h.root);
    state.issues=[{file:manifest,code:'BHPY101',message:'obsolete'}];state.controller=new AbortController();const controller=state.controller;h.workflow.publish();assert.equal(h.diagnostics.size,1);
    await fs.unlink(manifest);h.workflow.nearest=async()=>undefined;h.events.delete(h.uri(manifest));await delay(20);
    assert.equal(controller.signal.aborted,true);assert.equal(h.workflow.states.size,0);assert.equal(h.diagnostics.size,0);
});
test('configuration changes discard an earlier doctor result',async t=>{
    const h=await harness(t),pending=h.workflow.environment(h.root,'doctor',{target:'wasm-browser'},new AbortController().signal);
    for(let i=0;!h.child()&&i<100;i++)await delay(10);assert.ok(h.child());
    h.events.config({affectsConfiguration:()=>true});h.child().stderr.emit('data','old interpreter failure');h.child().emit('close',1);
    assert.equal((await pending).status,'stale');assert.equal(h.workflow.states.get(h.root).environment,undefined);assert.equal(h.diagnostics.size,0);
});
