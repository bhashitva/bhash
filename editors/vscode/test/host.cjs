// SPDX-License-Identifier: Apache-2.0
const vscode=require('vscode');const assert=require('node:assert/strict');const path=require('node:path');const fs=require('node:fs/promises');const {execFile}=require('node:child_process');const {promisify}=require('node:util');
async function until(action,predicate,description){const deadline=Date.now()+45000;let last;while(Date.now()<deadline){last=await action();if(predicate(last))return last;await new Promise(r=>setTimeout(r,100));}throw new Error(`Timed out: ${description}; ${JSON.stringify(last)}`);}
exports.run=async()=>{
    console.log('Starting Bhash VS Code integration tests');
    const workspace=process.env.BHASH_TEST_WORKSPACE;let uri=vscode.Uri.file(path.join(workspace,'src','main.bhash'));
    const document=await vscode.workspace.openTextDocument(uri);uri=document.uri;await vscode.window.showTextDocument(document);
    assert.equal(document.languageId,'bhash');const extension=vscode.extensions.getExtension('bhashitva.bhash');assert.ok(extension);await extension.activate();
    console.log('Bhash extension activated, starting Python editor tests');
    await require('./python-host.cjs')(extension,workspace);await vscode.window.showTextDocument(document);
    console.log('Starting library editor tests');
    await require('./library-host.cjs')(extension);await vscode.window.showTextDocument(document);
    // Resolve the shipped task type, then exercise VS Code's real CustomExecution
    // dispatch. A provider-less task fails here on Windows before open() runs.
    // The terminal is synthetic: this regression needs no LLVM, SDK or compiler run.
    const nativeTools=(await vscode.tasks.fetchTasks({type:'bhash-native-tools'})).find(t=>t.definition.operation==='check');
    assert.ok(nativeTools,'configured native tools task resolves');
    assert.ok(nativeTools.execution instanceof (process.platform==='win32'?vscode.CustomExecution:vscode.ProcessExecution));
    let taskOpened=false;const taskWritten=new vscode.EventEmitter();const taskClosed=new vscode.EventEmitter();
    const probeTask=new vscode.Task(nativeTools.definition,vscode.workspace.workspaceFolders[0],
        'Native tools dispatch probe','Bhash',new vscode.CustomExecution(async()=>({
            onDidWrite:taskWritten.event,onDidClose:taskClosed.event,
            open(){taskOpened=true;taskWritten.fire('Bhash task provider dispatch passed.\r\n');setImmediate(()=>taskClosed.fire(0));},
            close(){}
        })));
    await new Promise((resolve,reject)=>{
        const timer=setTimeout(()=>{listener.dispose();reject(Error('Native tools custom task did not finish'));},15000);
        const listener=vscode.tasks.onDidEndTask(event=>{
            if(event.execution.task.name!==probeTask.name)return;
            clearTimeout(timer);listener.dispose();resolve();
        });
        vscode.tasks.executeTask(probeTask).catch(error=>{clearTimeout(timer);listener.dispose();reject(error);});
    });
    taskWritten.dispose();taskClosed.dispose();assert.ok(taskOpened,'native tools CustomExecution callback was opened');
    console.log('PASS native tools configured task resolution and real CustomExecution dispatch (no native tools required).');
    // Use the editor command (F9), which checks the language contribution.
    // debug.addBreakpoints bypasses this gate and missed the 0.8.0 regression.
    assert.equal(vscode.workspace.getConfiguration('debug',uri).get('allowBreakpointsEverywhere'),false);
    const breakpointEditor=await vscode.window.showTextDocument(document);
    breakpointEditor.selection=new vscode.Selection(3,0,3,0);
    await vscode.commands.executeCommand('editor.debug.action.toggleBreakpoint');
    const editorPoint=vscode.debug.breakpoints.find(b=>b instanceof vscode.SourceBreakpoint&&b.location.uri.toString()===uri.toString()&&b.location.range.start.line===3);
    assert.ok(editorPoint,'Bhash must permit normal gutter/F9 breakpoints with the override disabled');
    await vscode.commands.executeCommand('editor.debug.action.toggleBreakpoint');
    assert.ok(!vscode.debug.breakpoints.some(b=>b.id===editorPoint.id),'F9 removes the breakpoint');
    console.log('PASS Bhash editor breakpoint toggle with allowBreakpointsEverywhere=false.');
    const position=new vscode.Position(2,document.lineAt(2).text.indexOf("दोहरा"));
    const label=item=>typeof item.label==='string'?item.label:item.label.label;
    const completion=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,position),list=>list?.items?.some(i=>label(i)==='दोहरा'),'compiler keyword completion');
    assert.ok(completion.items.some(i=>label(i).startsWith('स्थिर')));
    assert.ok(completion.items.some(i=>label(i)==='फलन · function'));
    assert.ok(!completion.items.some(i=>label(i)==='कार्य · function'));
    const definition=await vscode.commands.executeCommand('vscode.executeDefinitionProvider',uri,position);
    assert.ok(definition.some(location=>location.uri && path.relative(path.join(workspace,'src','math.bhash'),location.uri.fsPath)===''),'cross-file definition');
    const outline=await vscode.commands.executeCommand('vscode.executeDocumentSymbolProvider',uri);assert.ok(outline.some(symbol=>symbol.name==='मुख्य'));
    const source=document.getText();const edit=new vscode.WorkspaceEdit();edit.replace(uri,new vscode.Range(0,0,document.lineCount,0),source.replace('क: पूर्णांक','क: तार्किक'));await vscode.workspace.applyEdit(edit);
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.some(d=>d.source==='bhash'&&d.severity===vscode.DiagnosticSeverity.Error),'unsaved semantic diagnostic');
    const restore=new vscode.WorkspaceEdit();restore.replace(uri,new vscode.Range(0,0,document.lineCount,0),source);await vscode.workspace.applyEdit(restore);await document.save();
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.filter(d=>d.source==='bhash').length===0,'diagnostic clearing');
    // Exercise new features through VS Code's actual provider adapters.
    const rich='फलन मुख्य() -> शून्य { स्थिर अंक: सूची<पूर्णांक> = नया सूची<पूर्णांक>(); अंक.जोड़ो(१); }';
    const change=new vscode.WorkspaceEdit();change.replace(uri,new vscode.Range(0,0,document.lineCount,0),rich);await vscode.workspace.applyEdit(change);
    const memberPosition=document.positionAt(rich.indexOf('अंक.जोड़ो')+'अंक.'.length);
    const memberList=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,memberPosition),list=>list?.items?.some(i=>label(i)==='जोड़ो'),'typed list member completion');
    assert.ok(memberList.items.some(i=>label(i)==='जोड़ो'&&i.detail.includes('पूर्णांक')));
    const signaturePosition=document.positionAt(rich.indexOf('जोड़ो(')+'जोड़ो('.length);
    const signature=await vscode.commands.executeCommand('vscode.executeSignatureHelpProvider',uri,signaturePosition,'(');
    assert.ok(signature?.signatures.some(s=>s.label.includes('पूर्णांक')),'typed list signature help');
    const standard='आयात मानक.पाठ्य; फलन मुख्य() -> शून्य { पाठ्य.बाँटो("अ", ","); }';
    const stdEdit=new vscode.WorkspaceEdit();stdEdit.replace(uri,new vscode.Range(0,0,document.lineCount,0),standard);await vscode.workspace.applyEdit(stdEdit);
    const stdPosition=document.positionAt(standard.indexOf('पाठ्य.बाँटो')+'पाठ्य.'.length);
    const stdItems=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,stdPosition),list=>list?.items?.some(i=>label(i)==='बाँटो'),'standard-library completion');
    assert.ok(stdItems.items.some(i=>label(i)==='बाँटो'&&i.detail.includes('सूची<पाठ>')));
    const stdDefinitions=await vscode.commands.executeCommand('vscode.executeDefinitionProvider',uri,document.positionAt(standard.indexOf('बाँटो(')));
    assert.ok(stdDefinitions.length>0,'standard-library F12');
    const stdDoc=await vscode.workspace.openTextDocument(stdDefinitions[0].uri);assert.ok(stdDoc.getText().includes('संकुल मानक;'));
    // Validate the new bundled authentication catalog through the real VS Code
    // adapters. Editing must only analyze this source, never execute its KDF.
    const authentication='आयात मानक.कूटशब्द; आयात मानक.सत्रप्रबंधक; फलन मुख्य() -> शून्य { स्थिर म: सत्रप्रबंधक = नया सत्रप्रबंधक("https://example.test"); स्थिर ह: पाठ = कूटशब्द.हैशबनाओ("सुरक्षित-कूटशब्द-भारत😀"); म.साफकरो(); }';
    const authEdit=new vscode.WorkspaceEdit();authEdit.replace(uri,new vscode.Range(0,0,document.lineCount,0),authentication);await vscode.workspace.applyEdit(authEdit);
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.filter(d=>d.source==='bhash').length===0,'authentication diagnostics');
    const passwordItems=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,document.positionAt(authentication.indexOf('कूटशब्द.हैशबनाओ')+'कूटशब्द.'.length)),list=>list?.items?.some(i=>label(i)==='हैशबनाओ'),'password hashing completion');
    assert.ok(passwordItems.items.some(i=>label(i)==='जाँचो'),'password verification completion');
    const authSignature=await vscode.commands.executeCommand('vscode.executeSignatureHelpProvider',uri,document.positionAt(authentication.indexOf('हैशबनाओ(')+'हैशबनाओ('.length),'(');
    assert.ok(authSignature?.signatures.some(s=>s.label.includes('पाठ')),'password signature help');
    const sessionItems=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,document.positionAt(authentication.indexOf('म.साफकरो')+'म.'.length)),list=>list?.items?.some(i=>label(i)==='सीएसआरएफजाँचो'),'session/CSRF member completion');
    assert.ok(sessionItems.items.some(i=>label(i)==='उपयोगकर्ताहटाओ'),'session revocation completion');
    const authDefinitions=await vscode.commands.executeCommand('vscode.executeDefinitionProvider',uri,document.positionAt(authentication.indexOf('हैशबनाओ(')));
    assert.ok(authDefinitions.length>0,'authentication F12');
    const authDoc=await vscode.workspace.openTextDocument(authDefinitions[0].uri);assert.ok(authDoc.getText().includes('हैशबनाओ'),'readable authentication declaration');
    const unimported=authentication.replace('आयात मानक.सत्रप्रबंधक; ','');const importEdit=new vscode.WorkspaceEdit();importEdit.replace(uri,new vscode.Range(0,0,document.lineCount,0),unimported);await vscode.workspace.applyEdit(importEdit);
    await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,document.positionAt(unimported.indexOf('सत्रप्रबंधक')+'सत्रप्रबंधक'.length)),list=>list?.items?.some(i=>label(i)==='सत्रप्रबंधक'&&i.additionalTextEdits?.some(e=>e.newText.includes('आयात मानक.सत्रप्रबंधक;'))),'session automatic import');
    console.log('PASS bundled authentication: diagnostics, crypto/session completion, signature help, F12 and automatic imports without executing code.');
    // Database completion must analyze declarations without connecting to a server.
    const database='आयात मानक.डेटा; आयात मानक.डेटासंबंध; आयात मानक.पोस्टग्रेसविन्यास; आयात मानक.माइग्रेशन; आयात मानक.माइग्रेशनयोजना; फलन मुख्य() -> शून्य { स्थिर व: पोस्टग्रेसविन्यास = नया पोस्टग्रेसविन्यास(); स्थिर ड: डेटासंबंध = डेटा.पोस्टग्रेस(व); स्थिर य: माइग्रेशनयोजना = नया माइग्रेशनयोजना(नया सूची<माइग्रेशन>()); य.लागूकरो(ड); ड.बंदकरो(); }';
    const dbEdit=new vscode.WorkspaceEdit();dbEdit.replace(uri,new vscode.Range(0,0,document.lineCount,0),database);await vscode.workspace.applyEdit(dbEdit);
    const dbItems=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,document.positionAt(database.indexOf('डेटा.पोस्टग्रेस')+'डेटा.'.length)),list=>list?.items?.some(i=>label(i)==='पोस्टग्रेस'),'PostgreSQL provider completion');
    assert.ok(dbItems.items.some(i=>label(i)==='एसक्यूलाइट'),'SQLite provider completion');
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.filter(d=>d.source==='bhash').length===0,'database provider diagnostics');
    const dbSignature=await vscode.commands.executeCommand('vscode.executeSignatureHelpProvider',uri,document.positionAt(database.indexOf('पोस्टग्रेस(')+'पोस्टग्रेस('.length),'(');
    assert.ok(dbSignature?.signatures.some(s=>s.label.includes('पोस्टग्रेसविन्यास')),'PostgreSQL signature help');
    const migrationItems=await until(()=>vscode.commands.executeCommand('vscode.executeCompletionItemProvider',uri,document.positionAt(database.indexOf('य.लागूकरो')+'य.'.length)),list=>list?.items?.some(i=>label(i)==='लागूकरो'),'migration completion');
    assert.ok(migrationItems.items.some(i=>label(i)==='स्थिति'),'migration status completion');
    const dbDefinitions=await vscode.commands.executeCommand('vscode.executeDefinitionProvider',uri,document.positionAt(database.indexOf('पोस्टग्रेस(')));
    assert.ok(dbDefinitions.length>0,'database provider F12');
    const dbDoc=await vscode.workspace.openTextDocument(dbDefinitions[0].uri);assert.ok(dbDoc.getText().includes('पोस्टग्रेस'),'readable provider declaration');
    console.log('PASS bundled databases: diagnostics, provider/migration completion, signature help and F12 without opening connections.');
    // Prove the bundled server accepts closures and reports errors inside lambda bodies.
    const closure='फलन बनाओ(आरंभ: पूर्णांक) -> फलन()->पूर्णांक { मान गिनती: पूर्णांक=आरंभ; लौटाओ फलन()->पूर्णांक { गिनती=गिनती+१; लौटाओ गिनती; }; } फलन मुख्य()->शून्य { स्थिर क: फलन()->पूर्णांक=बनाओ(४); लिखो(क()); }';
    const closureBad=closure.replace('लौटाओ गिनती;','लौटाओ "गलत";');
    const closureEdit=new vscode.WorkspaceEdit();closureEdit.replace(uri,new vscode.Range(0,0,document.lineCount,0),closureBad);await vscode.workspace.applyEdit(closureEdit);
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.some(d=>d.source==='bhash'&&d.severity===vscode.DiagnosticSeverity.Error),'lambda return type diagnostic');
    const closureRestore=new vscode.WorkspaceEdit();closureRestore.replace(uri,new vscode.Range(0,0,document.lineCount,0),closure);await vscode.workspace.applyEdit(closureRestore);
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.filter(d=>d.source==='bhash').length===0,'valid closure diagnostic clearing');
    console.log('PASS bundled closures: typed function values, mutable captures and lambda return diagnostics.');
    const original=new vscode.WorkspaceEdit();original.replace(uri,new vscode.Range(0,0,document.lineCount,0),source);await vscode.workspace.applyEdit(original);await document.save();
    await until(()=>vscode.languages.getDiagnostics(uri),ds=>ds.filter(d=>d.source==='bhash').length===0,'diagnostic clearing after provider tests');
    const tasks=await vscode.tasks.fetchTasks({type:'bhash'});const build=tasks.find(task=>task.definition.command==='build');assert.ok(build,'configured Bhash task resolves');
    await new Promise(async(resolve,reject)=>{const timer=setTimeout(()=>{listener.dispose();reject(new Error('Build task timed out'));},60000);const listener=vscode.tasks.onDidEndTaskProcess(event=>{if(event.execution.task.definition.type==='bhash'){clearTimeout(timer);listener.dispose();event.exitCode===0?resolve():reject(new Error(`Build task exit ${event.exitCode}`));}});try{await vscode.tasks.executeTask(build);}catch(error){clearTimeout(timer);listener.dispose();reject(error);}});
    const result=await promisify(execFile)('java',['-jar',path.join(workspace,'build','host-test.jar')],{encoding:'utf8'});assert.equal(result.stdout.trim(),'६');
    if(['linux','darwin'].includes(process.platform) && process.env.BHASH_TEST_NATIVE==='1') {
        // Resolve a configured task before first use: resolution itself must not install tools.
        const native=(await vscode.tasks.fetchTasks({type:'bhash'})).find(t=>t.definition.target==='native');
        assert.ok(native,'configured Native task resolves');
        assert.ok(native.execution instanceof vscode.ProcessExecution);
        assert.equal(path.basename(native.execution.args[0]),'native-task.js');
        await assert.rejects(fs.stat(process.env.BHASH_TOOLCHAIN_HOME),'task discovery must not install tools');
        await new Promise(async(resolve,reject)=>{
            const timer=setTimeout(()=>{listener.dispose();reject(Error('Native task timed out'));},300000);
            const listener=vscode.tasks.onDidEndTaskProcess(event=>{if(event.execution.task.definition.target==='native'){
                clearTimeout(timer);listener.dispose();event.exitCode===0?resolve():reject(Error(`Native task exit ${event.exitCode}`));
            }});
            try{await vscode.tasks.executeTask(native);}catch(error){clearTimeout(timer);listener.dispose();reject(error);}
        });
        // Execute the produced executable directly: it needs neither Java nor LLVM at runtime.
        const nativeResult=await promisify(execFile)(path.join(workspace,'build','host-test-native'),[],{encoding:'utf8'});
        assert.equal(nativeResult.stdout.trim(),'६');
        const status=await promisify(execFile)('java',['-jar',extension.extensionPath+'/server/bhash-compiler.jar','native','toolchain','status','--json']);
        assert.equal(JSON.parse(status.stdout).archiveSha256,require('../dist/native.js').sdk.sha256);
        console.log('PASS VS Code Native configured build: first-use GitHub SDK download, verified cache, and generated native execution.');
    }
    assert.equal(await fs.readFile(path.join(workspace,'src','main.bhash'),'utf8'),source);
    await require('./ai-host.cjs')(extension,workspace);
    console.log('PASS VS Code extension host: activation, completion, cross-file definition, outline, unsaved diagnostics, and JVM build task.');
};
