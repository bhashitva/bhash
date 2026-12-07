// SPDX-License-Identifier: Apache-2.0
import * as vscode from 'vscode';
import * as fs from 'node:fs/promises';
import * as path from 'node:path';
import {AiAction,bounded,libraryContext,parseEdit,promptFor,proposalText,replyLimit,sourceLimit} from './ai-core';

interface ProjectContext {files:string[];roots:string[];}
interface Stamp {revision:number;buffers:Map<string,number>;context:ProjectContext;}
export interface Validation {valid:boolean;diagnostics:Record<string,{message:string;range?:{start:{line:number;character:number}}}[]>;context:ProjectContext;}
interface Services {validate(uri:string,text:string,token:vscode.CancellationToken):Promise<Validation>;selectModels?():Thenable<vscode.LanguageModelChat[]>;}
interface Proposal {id:string;uri:vscode.Uri;version:number;before:string;after:string;explanation:string;}
export function cancellable<T>(value:Thenable<T>,token:vscode.CancellationToken):Promise<T>{
    return new Promise((resolve,reject)=>{
        let listener:vscode.Disposable|undefined;
        const cancel=()=>{listener?.dispose();reject(new vscode.CancellationError());};
        listener=token.onCancellationRequested(cancel);
        Promise.resolve(value).then(value=>{listener?.dispose();resolve(value);},error=>{listener?.dispose();reject(error);});
        if(token.isCancellationRequested)cancel();
    });
}
export class AiAssistant implements vscode.Disposable {
    private readonly output=vscode.window.createOutputChannel('Bhash AI');
    private readonly subscriptions:vscode.Disposable[]=[];
    private readonly previews=new Map<string,Proposal>();
    private readonly requests=new Set<vscode.CancellationTokenSource>();
    private sequence=0;private disposed=false;private busy=false;private fileRevision=0;
    private readonly fileEvents:{revision:number;file:string}[]=[];
    constructor(private readonly context:vscode.ExtensionContext,private readonly services:Services,private readonly prefix='bhash.ai',private readonly scheme='bhash-ai'){
        const command=(name:string,action:(...args:any[])=>unknown)=>this.subscriptions.push(vscode.commands.registerCommand(`${prefix}.${name}`,async(...args:any[])=>{
            try{return await action(...args);}catch(error){if(!this.disposed&&(error as Error).name!=='Canceled')void vscode.window.showErrorMessage(`Bhash AI: ${(error as Error).message||String(error)}`);return undefined;}
        }));
        for(const action of ['generate','edit','explain','fix'] as AiAction[])command(action,(resource?:unknown)=>this.run(action,undefined,this.resource(resource)));
        command('apply',(resource?:unknown)=>this.apply(resource));command('discard',(resource?:unknown)=>this.discard(resource));
        this.subscriptions.push(vscode.workspace.registerTextDocumentContentProvider(scheme,{provideTextDocumentContent:uri=>{
            const proposal=this.previews.get(uri.authority);return proposal?(uri.path==='/before.bhash'?proposal.before:proposal.after):'';
        }}));
        this.subscriptions.push(vscode.workspace.onDidChangeWorkspaceFolders(()=>{
            this.fileRevision++;
            for(const [id,p]of this.previews)if(!vscode.workspace.getWorkspaceFolder(p.uri))this.previews.delete(id);
            for(const request of this.requests)request.cancel();
        }));
        const watcher=vscode.workspace.createFileSystemWatcher('**/*'),changed=(uri:vscode.Uri)=>{
            const revision=++this.fileRevision;
            if(this.requests.size){this.fileEvents.push({revision,file:uri.fsPath});if(this.fileEvents.length>512)this.fileEvents.shift();}else this.fileEvents.length=0;
        };
        this.subscriptions.push(watcher,watcher.onDidChange(changed),watcher.onDidCreate(changed),watcher.onDidDelete(changed));
    }
    private resource(value:unknown):vscode.Uri|undefined{
        if(value===undefined)return undefined;
        if(!(value instanceof vscode.Uri))throw Error('The requested editor resource is invalid.');return value;
    }
    private bufferVersions(){return new Map(vscode.workspace.textDocuments.filter(doc=>doc.uri.scheme==='file').map(doc=>[doc.uri.fsPath,doc.version]));}
    private changed(stamp:Stamp){
        const relevant=(file:string)=>stamp.context.files.some(known=>path.relative(known,file)==='')||
            (file.endsWith('.bhash')||path.basename(file)==='bhash.project'||path.basename(file)==='bhash.lock')&&stamp.context.roots.some(root=>{const relative=path.relative(root,file);return relative!=='..'&&!relative.startsWith('..'+path.sep)&&!path.isAbsolute(relative);});
        const events=this.fileEvents.filter(event=>event.revision>stamp.revision);
        if(events.length!==this.fileRevision-stamp.revision||events.some(event=>relevant(event.file)))return true;
        const current=this.bufferVersions();return [...new Set([...stamp.buffers.keys(),...current.keys()])].some(file=>relevant(file)&&current.get(file)!==stamp.buffers.get(file));
    }
    private trusted(){if(this.disposed||!vscode.workspace.isTrusted)throw Error('Trust this workspace to use the Bhash AI Assistant.');}
    private unchanged(proposal:Proposal,document:vscode.TextDocument){
        this.trusted();if(document.isClosed||document.version!==proposal.version||document.getText()!==proposal.before||!vscode.workspace.getWorkspaceFolder(proposal.uri))throw Error('The source or workspace changed. Generate a fresh proposal.');
    }
    private async validate(proposal:Proposal,token:vscode.CancellationToken){
        this.trusted();const before={revision:this.fileRevision,buffers:this.bufferVersions()},result=await cancellable(this.services.validate(proposal.uri.toString(),proposal.after,token),token);
        if(token.isCancellationRequested)throw new vscode.CancellationError();
        if(!result||result.valid!==true||!result.diagnostics||Object.values(result.diagnostics).some(items=>!Array.isArray(items)||items.length)){
            const messages=result?.diagnostics?Object.values(result.diagnostics).flat().slice(0,12).map(d=>d.message).join('\n'):'';
            throw Error(`Compiler validation failed. The source was not changed.\n${messages}`);
        }
        if(!result.context||![result.context.files,result.context.roots].every(values=>Array.isArray(values)&&values.every(value=>typeof value==='string'&&path.isAbsolute(value)))||!result.context.files.some(file=>path.relative(file,proposal.uri.fsPath)===''))throw Error('The compiler returned an invalid project context. No edit was applied.');
        const stamp={...before,context:result.context};
        if(this.changed(stamp))throw Error('Project buffers or files changed during validation. Try again.');
        return stamp;
    }
    async run(action:AiAction,providedPrompt?:string,resource?:vscode.Uri){
        this.trusted();if(this.busy)throw Error('A Bhash AI request is already running. Cancel it or wait for it to finish.');
        const editor=resource?vscode.window.visibleTextEditors.find(editor=>editor.document.uri.toString()===resource.toString()):vscode.window.activeTextEditor,document=editor?.document;
        if(!editor||!document||document.uri.scheme!=='file'||document.languageId!=='bhash'||!vscode.workspace.getWorkspaceFolder(document.uri))throw Error('Open a workspace .bhash file first.');
        const before=bounded(document.getText(),sourceLimit,'Active file');
        const snapshot:Proposal={id:String(++this.sequence),uri:document.uri,version:document.version,before,after:'',explanation:''};
        let start=document.offsetAt(editor.selection.start),end=document.offsetAt(editor.selection.end);
        if(start===end&&action!=='generate'){start=0;end=before.length;}
        this.busy=true;const cancellation=new vscode.CancellationTokenSource();this.requests.add(cancellation);
        try{
            const prompt=providedPrompt??await vscode.window.showInputBox({title:`Bhash AI: ${action} (${path.basename(document.uri.fsPath)})`,prompt:'Type or dictate a request. Sends this file, its diagnostics and bundled reference to your selected model. Review the text, then press Enter.',placeHolder:'हिन्दी, English or Hinglish request',ignoreFocusOut:true,validateInput:value=>Buffer.byteLength(value,'utf8')>4000?'Use at most 4000 UTF-8 bytes.':undefined});
            if(prompt===undefined)return;
            const available=this.services.selectModels?await this.services.selectModels():await vscode.lm?.selectChatModels();
            if(!available?.length)throw Error('No language model is available. Configure a model in VS Code and allow this extension access. Normal Bhash features remain available.');
            const selected=available.length===1?available[0]:(await vscode.window.showQuickPick(available.map(model=>({label:model.name,description:`${model.vendor} / ${model.id}`,model})),{title:'Bhash AI: select model'}))?.model;
            if(!selected)return;
            this.unchanged(snapshot,document);
            return await vscode.window.withProgress({location:vscode.ProgressLocation.Notification,title:`Bhash AI: ${action} (${selected.name})`,cancellable:true},async(_progress,token)=>{
                const listener=token.onCancellationRequested(()=>cancellation.cancel());
                const timeout=setTimeout(()=>cancellation.cancel(),120000);
                try{
                    const reference=await fs.readFile(this.context.asAbsolutePath('resources/ai-reference.txt'),'utf8');
                    const catalog=JSON.parse(await fs.readFile(this.context.asAbsolutePath('dist/library.json'),'utf8'));
                    const diagnostics=vscode.languages.getDiagnostics(document.uri).map(d=>`${d.range.start.line+1}:${d.range.start.character+1}: ${d.message}`);
                    const target=vscode.workspace.getConfiguration('bhash',document.uri).get<string>('target','jvm');
                    const message=vscode.LanguageModelChatMessage.User(promptFor({action,prompt,source:before,start,end,target,diagnostics,reference:reference+'\n'+libraryContext(catalog,prompt+' '+before.slice(start,end))}));
                    if(await cancellable(selected.countTokens(message,cancellation.token),cancellation.token)>selected.maxInputTokens)throw Error('This file exceeds the selected model context window. Select a larger model or use a smaller file.');
                    if(cancellation.token.isCancellationRequested)throw new vscode.CancellationError();this.unchanged(snapshot,document);
                    const response=await cancellable(selected.sendRequest([message],{},cancellation.token),cancellation.token);let text='';
                    const iterator=response.text[Symbol.asyncIterator]();
                    try{for(;;){const next=await cancellable(iterator.next(),cancellation.token);if(next.done)break;text+=next.value;bounded(text,replyLimit,'Model response');}}
                    finally{if(iterator.return)void Promise.resolve(iterator.return()).catch(()=>{});}
                    if(cancellation.token.isCancellationRequested)throw new vscode.CancellationError();this.unchanged(snapshot,document);
                    if(action==='explain'){this.output.appendLine(`Explain: ${path.basename(document.uri.fsPath)}\n${text}\n`);this.output.show();return {status:'explained'};}
                    const edit=parseEdit(text);snapshot.after=proposalText(before,start,end,edit.code);snapshot.explanation=edit.explanation;
                    if(snapshot.before===snapshot.after)throw Error('The model proposed no changes.');
                    await this.validate(snapshot,cancellation.token);this.unchanged(snapshot,document);
                    // Bound retained source snapshots; the most recent proposal replaces earlier previews.
                    this.previews.clear();this.previews.set(snapshot.id,snapshot);
                    const left=vscode.Uri.from({scheme:this.scheme,authority:snapshot.id,path:'/before.bhash'}),right=vscode.Uri.from({scheme:this.scheme,authority:snapshot.id,path:'/after.bhash'});
                    await vscode.commands.executeCommand('vscode.diff',left,right,`Bhash AI: ${path.basename(document.uri.fsPath)} (compiler checked)`,{preview:true});
                    this.output.appendLine(`${action}: ${path.basename(document.uri.fsPath)}\n${edit.explanation}\nCompiler syntax and semantic checks passed. Target build and program execution were not run.\nReview the diff, then run Bhash AI: Apply Proposal or Discard Proposal.\n`);this.output.show(true);
                    return {status:'preview',id:snapshot.id};
                }finally{listener.dispose();clearTimeout(timeout);}
            });
        }finally{this.busy=false;this.requests.delete(cancellation);cancellation.cancel();cancellation.dispose();}
    }
    async apply(resource?:unknown){
        this.trusted();const proposal=[...this.previews.values()][0];if(!proposal)throw Error('There is no pending AI proposal.');
        const active=this.resource(resource)||vscode.window.activeTextEditor?.document.uri;
        if(active?.scheme===this.scheme&&active.authority!==proposal.id)throw Error('This preview has been superseded. Open the latest proposal before applying.');
        if(this.busy)throw Error('Wait for the active AI operation to finish.');this.busy=true;
        const cancellation=new vscode.CancellationTokenSource();this.requests.add(cancellation);
        try{return await vscode.window.withProgress({location:vscode.ProgressLocation.Notification,title:'Bhash AI: validate and apply',cancellable:true},async(_progress,token)=>{
            const listener=token.onCancellationRequested(()=>cancellation.cancel()),timeout=setTimeout(()=>cancellation.cancel(),120000);
            try{
                const document=await vscode.workspace.openTextDocument(proposal.uri);this.unchanged(proposal,document);
                const stamp=await this.validate(proposal,cancellation.token);this.unchanged(proposal,document);
                const editor=await vscode.window.showTextDocument(document);this.unchanged(proposal,document);
                if(cancellation.token.isCancellationRequested)throw new vscode.CancellationError();
                if(this.changed(stamp))throw Error('Project buffers or files changed after validation. Try again.');
                if(this.previews.get(proposal.id)!==proposal)throw Error('This proposal has been discarded. Generate a fresh proposal.');
                if(!await editor.edit(edit=>edit.replace(new vscode.Range(document.positionAt(0),document.positionAt(document.getText().length)),proposal.after),{undoStopBefore:true,undoStopAfter:true}))throw Error('The edit could not be applied. Generate a fresh proposal.');
                this.previews.delete(proposal.id);this.output.appendLine('Applied AI proposal. Use the editor Undo command to revert it.');return {status:'applied'};
            }finally{listener.dispose();clearTimeout(timeout);}
        });
        }finally{this.busy=false;this.requests.delete(cancellation);cancellation.cancel();cancellation.dispose();}
    }
    discard(resource?:unknown){
        const active=this.resource(resource)||vscode.window.activeTextEditor?.document.uri,proposal=[...this.previews.values()][0];
        if(active?.scheme===this.scheme&&active.authority!==proposal?.id)throw Error('This preview has been superseded. Open the latest proposal before discarding.');
        for(const request of this.requests)request.cancel();this.previews.clear();return {status:'discarded'};
    }
    dispose(){this.disposed=true;for(const request of this.requests){request.cancel();request.dispose();}this.requests.clear();this.previews.clear();this.subscriptions.forEach(s=>s.dispose());this.output.dispose();}
}
export function registerAi(context:vscode.ExtensionContext,services:Services){context.subscriptions.push(new AiAssistant(context,services));}
