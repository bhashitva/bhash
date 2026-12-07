// SPDX-License-Identifier: Apache-2.0
const vscode=require('vscode'),assert=require('node:assert/strict'),fs=require('node:fs/promises'),path=require('node:path');
module.exports=async function(extension,workspace){
    const {AiAssistant}=require('../dist/ai.js'),root=path.join(workspace,'ai-project');await fs.mkdir(root);
    await fs.writeFile(path.join(root,'bhash.project'),'name=ai-host\nsources=src\n');await fs.mkdir(path.join(root,'src'));
    const file=path.join(root,'src/main.bhash'),original='// 😀\r\nफलन मुख्य()->शून्य { लिखो(१); }\r\n';await fs.writeFile(file,original);
    const document=await vscode.workspace.openTextDocument(file);let editor=await vscode.window.showTextDocument(document);
    let replacement='फलन मुख्य()->शून्य { लिखो(२); }\r\n';const transcript='दिखाई गई संख्या दो करो';let lastPrompt;
    const model={name:'Deterministic host test',id:'bhash-test',vendor:'test',maxInputTokens:100000,countTokens:async()=>100,sendRequest:async messages=>{lastPrompt=messages[0];return {text:(async function*(){yield JSON.stringify({code:replacement,explanation:'संख्या बदली।'});})()};}};
    const assistant=new AiAssistant({asAbsolutePath:file=>path.join(extension.extensionPath,file)},{selectModels:async()=>[model],validate:extension.exports.validateProposal},'bhash.aiHost','bhash-ai-host');
    const checked=async(action,prompt)=>{
        // New fixture file notifications may arrive after the compiler read them.
        // Retry only the documented stale-validation outcome, without changing source.
        const deadline=Date.now()+10000;
        for(;;){try{return await assistant.run(action,prompt);}catch(error){if(!/Project buffers or files changed during validation/.test(error.message)||Date.now()>deadline)throw error;assert.equal(document.getText(),original);await new Promise(resolve=>setTimeout(resolve,100));}}
    };
    try{
        // Keep the supplementary comment outside the selected range and preserve CRLF.
        editor.selection=new vscode.Selection(new vscode.Position(1,0),document.positionAt(original.length));
        const preview=await checked('edit',transcript);assert.equal(preview.status,'preview');assert.equal(document.getText(),original);assert.equal(await fs.readFile(file,'utf8'),original);
        assert.ok(lastPrompt.content.some(part=>typeof part.value==='string'&&part.value.includes(transcript)));
        const virtual=await vscode.workspace.openTextDocument(vscode.Uri.parse(`bhash-ai-host://${preview.id}/after.bhash`));assert.equal(virtual.getText(),'// 😀\r\n'+replacement);
        assert.equal((await assistant.apply()).status,'applied');assert.equal(document.getText(),'// 😀\r\n'+replacement);assert.equal(document.isDirty,true);assert.equal(await fs.readFile(file,'utf8'),original);
        await vscode.commands.executeCommand('undo');assert.equal(document.getText(),original,'one Undo restores the exact original buffer');
        editor=await vscode.window.showTextDocument(document);editor.selection=new vscode.Selection(0,0,0,0);
        replacement='फलन गलत()->पूर्णांक { लौटाओ सत्य; }';await assert.rejects(assistant.run('fix','सुधारो'),/Compiler validation failed/);assert.equal(document.getText(),original);
        replacement='// नई टिप्पणी\r\n';assert.equal((await checked('generate','बनाओ')).status,'preview');assistant.discard();await assert.rejects(assistant.apply(),/no pending/);
        assert.equal(document.getText(),original);
        console.log('PASS Bhash AI real host: streamed proposal, compiler RPC validation, Unicode/CRLF diff, explicit apply, single Undo, invalid edit rejection and discard.');
    }finally{
        const tabs=vscode.window.tabGroups.all.flatMap(group=>group.tabs).filter(tab=>tab.input instanceof vscode.TabInputTextDiff&&tab.input.original.scheme==='bhash-ai-host');
        if(tabs.length)await vscode.window.tabGroups.close(tabs);
        assistant.dispose();
    }
};
