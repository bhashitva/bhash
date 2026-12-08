// SPDX-License-Identifier: Apache-2.0
import * as vscode from 'vscode';
import * as path from 'node:path';
import * as fs from 'node:fs/promises';
import {boundedText,environmentOperation,Issue,loadProject,projectAt,PythonOptions,PythonTarget,registryName,wrapperOperation} from './python-project';

interface Services {tools(folder?:vscode.WorkspaceFolder):{java:string;jar:string};}
interface Selection {wrapper?:string;target?:PythonTarget;}
interface State {controller?:AbortController;timer?:ReturnType<typeof setTimeout>;busy:boolean;epoch:number;issues:Issue[];environment?:Issue;fingerprint?:string;target?:PythonTarget;}
function sameFile(a:string,b:string){return path.relative(a,b)==='';}
const commands={setup:'bhash.python.setup',doctor:'bhash.python.doctor',generate:'bhash.python.generateWrappers',check:'bhash.python.checkWrappers',configure:'bhash.python.configureWrappers',manifest:'bhash.python.openManifest',mapping:'bhash.python.openMapping',generated:'bhash.python.openGenerated'};

export class PythonWorkflow implements vscode.Disposable {
    private readonly diagnostics=vscode.languages.createDiagnosticCollection('bhash-python');
    private readonly output=vscode.window.createOutputChannel('Bhash Python');
    private readonly states=new Map<string,State>();
    private readonly subscriptions:vscode.Disposable[]=[];
    private disposed=false;
    private configurationGeneration=0;
    constructor(private readonly context:vscode.ExtensionContext,private readonly services:Services){
        for(const operation of Object.keys(commands) as (keyof typeof commands)[]){
            this.subscriptions.push(vscode.commands.registerCommand(commands[operation],async(uri?:vscode.Uri,selection:Selection={})=>{
                try {
                    if(!vscode.workspace.isTrusted)throw Error('Trust this workspace to use Python project commands.');
                    const root=await this.project(uri);if(!root)return;
                    if(['manifest','mapping','generated','configure'].includes(operation))return this.open(root,operation,selection);
                    await this.save(root,operation==='setup'||operation==='doctor');
                    const state=this.state(root);
                    if(state.busy)throw Error('A Python operation is already running for this project.');
                    state.controller?.abort();clearTimeout(state.timer);state.busy=true;
                    const controller=new AbortController();state.controller=controller;
                    try{return await vscode.window.withProgress({location:vscode.ProgressLocation.Notification,title:`Bhash Python: ${operation}`,cancellable:true},async(_progress,token)=>{
                        const cancel=token.onCancellationRequested(()=>controller.abort());
                        try {
                            if(operation==='setup'||operation==='doctor')return await this.environment(root,operation,selection,controller.signal);
                            return await this.validate(root,operation==='generate',selection.wrapper,controller.signal);
                        }finally{cancel.dispose();}
                    });}finally{state.busy=false;if(state.controller===controller)state.controller=undefined;void this.schedule(vscode.Uri.file(path.join(root,'bhash.project')));}
                }catch(error){if(!this.disposed&&!String(error).includes('cancelled')&&(error as Error).name!=='AbortError')void vscode.window.showErrorMessage(`Bhash Python: ${String(error)}`);return undefined;}
            }));
        }
        const changed=(uri:vscode.Uri)=>{void this.schedule(uri);};
        this.subscriptions.push(vscode.workspace.onDidOpenTextDocument(doc=>changed(doc.uri)),vscode.workspace.onDidSaveTextDocument(doc=>changed(doc.uri)),
            vscode.workspace.onDidChangeTextDocument(event=>changed(event.document.uri)),
            vscode.workspace.onDidChangeConfiguration(event=>{if(event.affectsConfiguration('bhash.python')){this.configurationGeneration++;for(const state of this.states.values())state.environment=undefined;this.publish();for(const doc of vscode.workspace.textDocuments)changed(doc.uri);}}),
            vscode.workspace.onDidGrantWorkspaceTrust(()=>{for(const doc of vscode.workspace.textDocuments)changed(doc.uri);}));
        this.subscriptions.push(vscode.workspace.onDidChangeWorkspaceFolders(()=>{
            for(const [root,state]of this.states)if(!vscode.workspace.getWorkspaceFolder(vscode.Uri.file(root))){state.controller?.abort();clearTimeout(state.timer);this.states.delete(root);}this.publish();
        }));
        const watcher=vscode.workspace.createFileSystemWatcher('**/*.{json,bhash,project}');
        this.subscriptions.push(watcher,watcher.onDidChange(changed),watcher.onDidCreate(changed),watcher.onDidDelete(uri=>{
            if(path.basename(uri.fsPath)==='bhash.project'){
                const root=[...this.states.keys()].find(root=>sameFile(root,path.dirname(uri.fsPath)));
                if(root){const state=this.states.get(root)!;state.controller?.abort();clearTimeout(state.timer);this.states.delete(root);this.publish();}
            }
            changed(uri);
        }));
        const selector=[{scheme:'file',language:'json'},{scheme:'file',language:'bhash'},{scheme:'file',language:'bhash-project'}];
        this.subscriptions.push(vscode.languages.registerCodeActionsProvider(selector,{provideCodeActions:(doc,_range,ctx)=>{
            return ctx.diagnostics.filter(d=>d.source==='Bhash Python').flatMap(d=>{
                const root=[...this.states].find(([,s])=>s.issues.some(i=>sameFile(i.file,doc.uri.fsPath))||s.environment&&sameFile(s.environment.file,doc.uri.fsPath))?.[0];
                if(!root)return [];
                const environment=String(d.code).startsWith('BHPY82');
                const command=d.code==='BHPY8202'?commands.doctor:d.code==='BHPY8201'?commands.setup:d.code==='BHPY202'?commands.generate:commands.check;
                const action=new vscode.CodeAction(d.code==='BHPY8202'?'Bhash: Run Python Doctor':d.code==='BHPY8201'?'Bhash: Set Up Python Environment':d.code==='BHPY202'?'Bhash: Generate Python Wrappers':'Bhash: Check Python Wrappers',vscode.CodeActionKind.QuickFix);
                action.command={command,title:action.title,arguments:[vscode.Uri.file(path.join(root,'bhash.project')),environment?{target:this.states.get(root)?.target}:{}]};action.diagnostics=[d];
                const open=new vscode.CodeAction(environment?'Bhash: Open Python Project Manifest':'Bhash: Configure Python Wrappers',vscode.CodeActionKind.QuickFix);
                open.command={command:environment?commands.manifest:commands.configure,title:open.title,arguments:[vscode.Uri.file(path.join(root,'bhash.project'))]};
                return [action,open];
            });
        }},{providedCodeActionKinds:[vscode.CodeActionKind.QuickFix]}));
        this.subscriptions.push(vscode.languages.registerCodeLensProvider(selector,{provideCodeLenses:async doc=>{
            if(!vscode.workspace.isTrusted)return [];
            try {
                const root=await this.nearest(doc.uri);if(!root)return [];
                const project=await loadProject(root),wrapper=project.wrappers.find(w=>sameFile(w.mapping,doc.uri.fsPath)||sameFile(w.output,doc.uri.fsPath));
                const uri=vscode.Uri.file(path.join(root,'bhash.project'));
                const range=new vscode.Range(0,0,0,0);
                if(wrapper)return [new vscode.CodeLens(range,{title:'Check Python wrapper',command:commands.check,arguments:[uri,{wrapper:wrapper.name}]}),
                    new vscode.CodeLens(range,{title:'Generate Python wrapper',command:commands.generate,arguments:[uri,{wrapper:wrapper.name}]}),
                    new vscode.CodeLens(range,{title:sameFile(doc.uri.fsPath,wrapper.mapping)?'Open generated source':'Open Python mapping',command:sameFile(doc.uri.fsPath,wrapper.mapping)?commands.generated:commands.mapping,arguments:[uri,{wrapper:wrapper.name}]})];
                if(path.basename(doc.uri.fsPath)===registryName)return [new vscode.CodeLens(range,{title:'Check Python wrappers',command:commands.check,arguments:[uri]}),new vscode.CodeLens(range,{title:'Open project manifest',command:commands.manifest,arguments:[uri]})];
                if(path.basename(doc.uri.fsPath)==='bhash.project')return [new vscode.CodeLens(range,{title:'Python Doctor',command:commands.doctor,arguments:[uri]}),new vscode.CodeLens(range,{title:'Configure Python wrappers',command:commands.configure,arguments:[uri]})];
                return [];
            }catch{return [];}
        }}));
        for(const doc of vscode.workspace.textDocuments)changed(doc.uri);
    }
    private state(root:string):State {let state=this.states.get(root);if(!state){state={busy:false,epoch:0,issues:[]};this.states.set(root,state);}return state;}
    private async nearest(uri:vscode.Uri):Promise<string|undefined>{
        if(uri.scheme!=='file')return undefined;
        const folder=vscode.workspace.getWorkspaceFolder(uri);if(!folder||folder.uri.scheme!=='file')return undefined;
        return projectAt(uri.fsPath,folder.uri.fsPath);
    }
    private async project(uri?:vscode.Uri):Promise<string|undefined>{
        if(uri){const root=await this.nearest(uri);if(!root)throw Error('Open a file in a Bhash workspace project.');return root;}
        const active=vscode.window.activeTextEditor?.document.uri;
        if(active){const root=await this.nearest(active);if(root)return root;}
        const found=await vscode.workspace.findFiles('**/bhash.project','**/{.bhash,node_modules,build,target}/**',64);
        const choices=found.filter(u=>u.scheme==='file').map(u=>({
            label:path.basename(path.dirname(u.fsPath)),
            description:vscode.workspace.asRelativePath(u,true),
            uri:u
        }));
        if(choices.length===1)return this.nearest(choices[0].uri);
        if(choices.length>1){
            const browse={label:'Browse for Project Folder…',description:'',uri:undefined};
            const selected=await vscode.window.showQuickPick([...choices,browse],{title:'Select a Bhash Python project'});
            if(!selected)return undefined;
            if(selected.uri)return this.nearest(selected.uri);
        }
        const folders=await vscode.window.showOpenDialog({
            title:'Select the folder containing bhash.project',
            openLabel:'Select Bhash Project',
            canSelectFolders:true,
            canSelectFiles:false,
            canSelectMany:false
        });
        const folder=folders?.[0];
        if(!folder)return undefined;
        if(folder.scheme!=='file')throw Error('Select a Bhash project folder on disk.');
        const manifest=vscode.Uri.joinPath(folder,'bhash.project');
        if(!await projectAt(manifest.fsPath,folder.fsPath))throw Error('The selected folder must contain a bhash.project file.');
        if(vscode.workspace.getWorkspaceFolder(manifest))return this.nearest(manifest);

        const action='Open Project Folder';
        const selected=await vscode.window.showInformationMessage(
            'Open this Bhash project in a new VS Code window, then run the Python command again.',action
        );
        if(selected===action)await vscode.commands.executeCommand('vscode.openFolder',folder,{forceNewWindow:true});
        return undefined;
    }
    private options(root:string):PythonOptions{
        const uri=vscode.Uri.file(path.join(root,'bhash.project')),config=vscode.workspace.getConfiguration('bhash',uri);
        return {...this.services.tools(vscode.workspace.getWorkspaceFolder(uri)),
            python:config.get<string>('python.executable','')||(process.platform==='win32'?'python':'python3'),
            generator:this.context.asAbsolutePath('server/python/scripts/generate_python_bindings.py'),
            interpreter:config.get<string>('python.interpreterPath',''),offline:config.get<boolean>('python.offline',false),wheelhouse:config.get<string>('python.wheelhouse','')};
    }
    private async save(root:string,environment=false){
        const saveFiles=async(files:string[])=>{
            for(const doc of vscode.workspace.textDocuments)if(doc.uri.scheme==='file'&&files.some(file=>sameFile(file,doc.uri.fsPath))&&doc.isDirty&&!await doc.save())throw Error('Save the selected Python project files before running this command.');
        };
        await saveFiles([path.join(root,'bhash.project')]);if(environment)return;
        const registry=path.join(root,registryName);
        try{if((await fs.lstat(registry)).isSymbolicLink())throw Error('Python wrapper registry must not be a symbolic link.');}catch(error){if((error as NodeJS.ErrnoException).code!=='ENOENT')throw error;}
        await saveFiles([registry]);
        const project=await loadProject(root);
        await saveFiles(project.wrappers.flatMap(w=>[w.mapping,w.output]));
    }
    private async open(root:string,operation:string,selection:Selection){
        let file=path.join(root,'bhash.project');
        if(operation==='configure'){
            file=path.join(root,registryName);
            try{if((await fs.lstat(file)).isSymbolicLink())throw Error('Python wrapper registry must not be a symbolic link.');}catch(error){if((error as NodeJS.ErrnoException).code!=='ENOENT')throw error;}
            try{await fs.writeFile(file,JSON.stringify({schema:1,wrappers:[{name:'main',mapping:'bindings.json',output:'src/generated.bhash'}]},null,2)+'\n',{encoding:'utf8',flag:'wx'});}
            catch(error){if((error as NodeJS.ErrnoException).code!=='EEXIST')throw error;}
        }else if(operation!=='manifest'){
            const project=await loadProject(root);
            const wrapper=selection.wrapper?project.wrappers.find(w=>w.name===selection.wrapper):project.wrappers.length===1?project.wrappers[0]:await vscode.window.showQuickPick(project.wrappers.map(w=>({label:w.name,...w})),{title:'Select Python wrapper'});
            if(!wrapper)throw Error('Configure a Python wrapper first.');file=operation==='mapping'?wrapper.mapping:wrapper.output;
        }
        await vscode.window.showTextDocument(await vscode.workspace.openTextDocument(file));
    }
    private async schedule(uri:vscode.Uri){
        if(this.disposed||!vscode.workspace.isTrusted)return;
        let root;try{root=await this.nearest(uri);}catch{return;}if(!root||this.disposed||!vscode.workspace.getWorkspaceFolder(vscode.Uri.file(root)))return;
        const state=this.state(root);if(state.busy)return;
        const current=()=>!this.disposed&&vscode.workspace.isTrusted&&!state.busy&&this.states.get(root!)===state&&!!vscode.workspace.getWorkspaceFolder(vscode.Uri.file(root!));
        if(path.basename(uri.fsPath)==='bhash.project'&&state.environment){
            let stale=false;try{stale=vscode.workspace.textDocuments.some(d=>d.uri.toString()===uri.toString()&&d.isDirty)||await boundedText(uri.fsPath,65_536)!==state.fingerprint;}catch{stale=true;}
            if(!current())return;
            if(stale){state.environment=undefined;this.publish();}
        }
        if(!current())return;
        state.controller?.abort();clearTimeout(state.timer);const epoch=++state.epoch;
        state.timer=setTimeout(()=>{
            if(!current()||state.epoch!==epoch)return;
            const controller=new AbortController();state.controller=controller;
            void this.validate(root,false,undefined,controller.signal).catch(error=>{
                if(!controller.signal.aborted&&state.epoch===epoch){state.issues=[{file:path.join(root,registryName),message:String(error),code:'BHPY101'}];this.publish();}
            }).finally(()=>{if(state.controller===controller)state.controller=undefined;});
        },400);
    }
    private async validate(root:string,generate:boolean,name?:string,signal?:AbortSignal):Promise<Issue[]>{
        if(!vscode.workspace.isTrusted||this.disposed)throw Error('Trust this workspace before checking Python wrappers.');
        const state=this.state(root),project=await loadProject(root),options=this.options(root),issues:Issue[]=[];
        if(name&&!project.wrappers.some(w=>w.name===name))throw Error('Unknown registered Python wrapper.');
        for(const wrapper of project.wrappers){
            if(name&&name!==wrapper.name)continue;
            signal?.throwIfAborted();if(!vscode.workspace.isTrusted)throw Error('Workspace trust is required.');
            const dirty=vscode.workspace.textDocuments.find(d=>d.uri.scheme==='file'&&d.isDirty&&[wrapper.mapping,wrapper.output,project.registry].some(file=>sameFile(file,d.uri.fsPath)));
            if(dirty){issues.push({file:dirty.uri.fsPath,code:'BHPY200',message:'Save this file to validate its Python wrappers.'});continue;}
            try{issues.push(...await wrapperOperation(project,wrapper,options,generate,signal));}
            catch(error){if(signal?.aborted)throw error;issues.push({file:wrapper.mapping,code:'BHPY203',message:String(error)});}
        }
        signal?.throwIfAborted();
        // Keep diagnostics for wrappers not selected by an explicit single-wrapper command.
        state.issues=name?[...state.issues.filter(i=>!project.wrappers.filter(w=>w.name===name).some(w=>sameFile(i.file,w.mapping)||sameFile(i.file,w.output))),...issues]:issues;
        this.publish();if(generate||state.busy){this.output.appendLine(`${generate?'Generate':'Check'} wrappers: ${root}\n${!project.wrappers.length?'No wrappers registered. Run Bhash: Configure Python Wrappers.':issues.length?issues.map(i=>i.message).join('\n'):'OK'}`);this.output.show(true);}
        return issues;
    }
    private async environment(root:string,operation:'setup'|'doctor',selection:Selection,signal:AbortSignal){
        const config=vscode.workspace.getConfiguration('bhash',vscode.Uri.file(path.join(root,'bhash.project')));
        const configured=config.get<PythonTarget>('python.target','jvm');
        const preferred=(['jvm','clr','wasm-browser'].includes(configured)?configured:'jvm') as PythonTarget;
        const choices=[preferred,...(['jvm','clr','wasm-browser'] as PythonTarget[]).filter(t=>t!==preferred)];
        const target=selection.target||await vscode.window.showQuickPick(choices,{title:`Python ${operation}: target`,placeHolder:'Select the target to check or set up'});
        if(!target)return;
        if(!vscode.workspace.isTrusted)throw Error('Workspace trust is required.');
        const generation=this.configurationGeneration,state=this.state(root);
        const file=path.join(root,'bhash.project'),before=await boundedText(file,65_536);
        const result=await environmentOperation(operation,root,target as PythonTarget,this.options(root),signal);
        const text=await boundedText(file,65_536);
        if(this.disposed||signal.aborted||this.states.get(root)!==state)return;
        if(generation!==this.configurationGeneration)return {status:'stale',target};
        state.target=target as PythonTarget;state.fingerprint=text;
        if(text!==before){state.environment={file,code:'BHPY8202',message:'Python requirements changed during this operation; run Python Doctor again.'};this.publish();return {status:'stale',target};}
        state.environment=result.code?{file,code:'BHPY8201',message:`Python ${operation} (${target}): ${(result.stderr||result.stdout).trim().slice(0,4096)}`,line:Math.max(1,text.split(/\r?\n/).findIndex(l=>/^python\./.test(l))+1)}:undefined;
        this.publish();this.output.appendLine(`Python ${operation} (${target}): ${root}\n${result.stdout}${result.stderr}`);this.output.show(true);
        if(result.code)return {status:'error',target};
        try{return JSON.parse(result.stdout);}catch{throw Error('The compiler returned an invalid Python environment report.');}
    }
    private publish(){
        this.diagnostics.clear();const all=new Map<string,vscode.Diagnostic[]>();
        for(const state of this.states.values())for(const issue of [...state.issues,...(state.environment?[state.environment]:[])]){
            let line=Number.isSafeInteger(issue.line)&&issue.line!>0?Math.min(issue.line!-1,1_048_576):0;
            let column=Number.isSafeInteger(issue.column)&&issue.column!>0?Math.min(issue.column!-1,1_048_576):0;
            const document=vscode.workspace.textDocuments.find(d=>d.uri.scheme==='file'&&sameFile(d.uri.fsPath,issue.file));
            if(document){line=Math.min(line,Math.max(0,document.lineCount-1));column=[...document.lineAt(line).text].slice(0,column).join('').length;}
            const severity=issue.code==='BHPY200'||issue.code==='BHPY8202'?vscode.DiagnosticSeverity.Information:issue.code==='BHPY202'?vscode.DiagnosticSeverity.Warning:vscode.DiagnosticSeverity.Error;
            const diagnostic=new vscode.Diagnostic(new vscode.Range(line,column,line,column+1),issue.message.slice(0,4096),severity);
            diagnostic.source='Bhash Python';diagnostic.code=issue.code;
            const list=all.get(issue.file)||[];list.push(diagnostic);all.set(issue.file,list);
        }
        for(const [file,list]of all)this.diagnostics.set(vscode.Uri.file(file),list);
    }
    dispose(){this.disposed=true;for(const state of this.states.values()){state.controller?.abort();clearTimeout(state.timer);}this.subscriptions.forEach(s=>s.dispose());this.diagnostics.dispose();this.output.dispose();}
}
export function registerPython(context:vscode.ExtensionContext,services:Services){context.subscriptions.push(new PythonWorkflow(context,services));}
