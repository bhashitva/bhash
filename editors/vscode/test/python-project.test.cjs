// SPDX-License-Identifier: Apache-2.0
const {test}=require('node:test'),assert=require('node:assert/strict');
const fs=require('node:fs/promises'),path=require('node:path'),os=require('node:os');
const {setTimeout:delay}=require('node:timers/promises');
const core=require('../dist/python-project.js');
const extension=path.resolve(__dirname,'..');
const python=process.env.BHASH_TEST_PYTHON||(process.platform==='win32'?'python':'python3');
const options={python,generator:path.join(extension,'server/python/scripts/generate_python_bindings.py'),java:'java',jar:path.join(extension,'server/bhash-compiler.jar')};
const mapping={schema:1,class:'पाइपरीक्षण',functions:[{name:'वर्गमूल',module:'math',function:'sqrt',parameters:[{name:'इनपुट',type:'number'}],result:'number'}]};
async function fixture(t){const root=await fs.realpath(await fs.mkdtemp(path.join(os.tmpdir(),'bhash-python-editor-भारत ')));t.after(async()=>{
    assert.equal(path.dirname(root),await fs.realpath(os.tmpdir()));assert.ok(path.basename(root).startsWith('bhash-python-editor-'));await fs.rm(root,{recursive:true,force:true});
});await fs.mkdir(path.join(root,'src'));await fs.writeFile(path.join(root,'bhash.project'),'name=editor-test\nsources=src\n');await fs.writeFile(path.join(root,'src/main.bhash'),'फलन मुख्य()->शून्य { लिखो(१); }\n');
await fs.writeFile(path.join(root,'bindings.json'),JSON.stringify(mapping));await registry(root);return root;}
async function registry(root,wrappers=[{name:'main',mapping:'bindings.json',output:'src/generated.bhash'}]){await fs.writeFile(path.join(root,core.registryName),JSON.stringify({schema:1,wrappers}));}

test('bundled generator validates offline, generates reproducibly and reports invalid/stale files read-only',async t=>{
    const root=await fixture(t),project=await core.loadProject(root),wrapper=project.wrappers[0];
    assert.equal((await core.wrapperOperation(project,wrapper,options))[0].code,'BHPY202');
    assert.deepEqual(await core.wrapperOperation(project,wrapper,options,true),[]);
    const original=await fs.readFile(wrapper.output,'utf8');assert.match(original,/सार्वजनिक साझा फलन वर्गमूल/);
    assert.deepEqual(await core.wrapperOperation(project,wrapper,options),[]);
    await fs.appendFile(wrapper.output,'// stale\n');assert.equal((await core.wrapperOperation(project,wrapper,options))[0].code,'BHPY202');
    assert.ok((await fs.readFile(wrapper.output,'utf8')).endsWith('// stale\n'),'check does not replace output');
    await fs.writeFile(wrapper.mapping,'{\n"schema": }');const issue=(await core.wrapperOperation(project,wrapper,options))[0];assert.equal(issue.code,'BHPY201');assert.equal(issue.line,2);
    assert.ok((await fs.readFile(wrapper.output,'utf8')).endsWith('// stale\n'));
});
test('generation protects handwritten and oversized files and checks mapping byte bounds',async t=>{
    const root=await fixture(t),p=await core.loadProject(root),w=p.wrappers[0];
    await fs.writeFile(w.output,'// handwritten source\n');await assert.rejects(core.wrapperOperation(p,w,options,true),/Refusing to replace/);assert.equal(await fs.readFile(w.output,'utf8'),'// handwritten source\n');
    await fs.writeFile(w.output,'x'.repeat(1_048_577));await assert.rejects(core.wrapperOperation(p,w,options,true),/exceeds/);
    await fs.writeFile(w.mapping,'x'.repeat(1_048_577));await assert.rejects(core.wrapperOperation(p,w,options),/exceeds/);
});
test('registry rejects escapes, duplicate outputs, unknown fields and linked paths outside the project',async t=>{
    const root=await fixture(t);
    for(const mapping of ['../bindings.json','/tmp/bindings.json','C:/bindings.json','src/../bindings.json','src\\bindings.json']){
        await registry(root,[{name:'a',mapping,output:'src/a.bhash'}]);await assert.rejects(core.loadProject(root),/relative|escapes/);
    }
    await registry(root,[{name:'a',mapping:'bindings.json',output:'src/a.bhash'},{name:'b',mapping:'bindings.json',output:'src/a.bhash'}]);await assert.rejects(core.loadProject(root),/unique/);
    await fs.writeFile(path.join(root,core.registryName),JSON.stringify({schema:1,wrappers:[],command:'not allowed'}));await assert.rejects(core.loadProject(root),/Expected/);
    const outside=await fs.realpath(await fs.mkdtemp(path.join(os.tmpdir(),'bhash-python-editor-outside-')));
    t.after(async()=>{assert.equal(path.dirname(outside),await fs.realpath(os.tmpdir()));assert.ok(path.basename(outside).startsWith('bhash-python-editor-'));await fs.rm(outside,{recursive:true,force:true});});
    await fs.symlink(outside,path.join(root,'linked'),process.platform==='win32'?'junction':'dir');
    await registry(root,[{name:'a',mapping:'bindings.json',output:'linked/a.bhash'}]);await assert.rejects(core.loadProject(root),/outside/);
});
test('project ownership chooses the nearest manifest and honors the workspace boundary',async t=>{
    const root=await fixture(t);await fs.mkdir(path.join(root,'nested'));await fs.writeFile(path.join(root,'nested/bhash.project'),'name=nested\n');
    assert.equal(await core.projectAt(path.join(root,'nested/not-created.bhash'),root),path.join(root,'nested'));
    assert.deepEqual((await core.loadProject(path.join(root,'nested'))).wrappers,[]);
    assert.equal(await core.projectAt(path.join(root,'src/missing.bhash'),path.join(root,'src')),undefined);
    assert.equal(await core.projectAt(path.dirname(root),root),undefined);
    await registry(root,[{name:'a',mapping:'nested/bindings.json',output:'src/a.bhash'}]);await assert.rejects(core.loadProject(root),/nested project/);
    await registry(root,[{name:'a',mapping:'bindings.json',output:'nested/generated.bhash'}]);await assert.rejects(core.loadProject(root),/nested project/);
    await fs.symlink(path.join(root,'nested'),path.join(root,'nested-alias'),process.platform==='win32'?'junction':'dir');
    await registry(root,[{name:'a',mapping:'bindings.json',output:'nested-alias/generated.bhash'}]);await assert.rejects(core.loadProject(root),/nested project/);
});

test('registry rejects output aliases before either wrapper can replace the other',async t=>{
    const root=await fixture(t);await fs.symlink(path.join(root,'src'),path.join(root,'alias'),process.platform==='win32'?'junction':'dir');
    const wrappers=[{name:'a',mapping:'bindings.json',output:'src/generated.bhash'},{name:'b',mapping:'bindings.json',output:'alias/generated.bhash'}];
    await registry(root,wrappers);await assert.rejects(core.loadProject(root),/unique/);
    wrappers[1].output='alias/distinct.bhash';await registry(root,wrappers);assert.equal((await core.loadProject(root)).wrappers.length,2);
});
test('environment plans preserve targets/offline selection and ignore desktop settings for browser',()=>{
    const opts={...options,interpreter:path.resolve('Python With Spaces/python'),offline:true,wheelhouse:path.resolve('Wheel House')};
    const args=core.environmentArguments('setup',path.resolve('Project भारत'),'clr',opts);assert.ok(args.includes('--offline'));assert.ok(args.includes(opts.interpreter));assert.ok(args.includes(opts.wheelhouse));
    assert.ok(!core.environmentArguments('doctor','project','jvm',opts).includes('--offline'));
    assert.deepEqual(core.environmentArguments('setup','project','wasm-browser',opts),['python','setup','project','--target','wasm-browser','--json']);
    assert.deepEqual(core.environmentArguments('doctor','project','native',opts),['python','doctor','project','--target','native','--json','--python',opts.interpreter]);
    assert.throws(()=>core.environmentArguments('doctor','project','jvm',{...opts,interpreter:'relative'}),/absolute/);
});
test('actual setup/doctor commands cover managed desktop environments and browser receipts without installs on check', {timeout:120000},async t=>{
    const root=await fixture(t);const probe=await core.runProcess(python,['-I','-c','import sys,json;print(json.dumps(dict(executable=sys.executable,version="%d.%d"%sys.version_info[:2])))'],root);
    assert.equal(probe.code,0);const selected=JSON.parse(probe.stdout);await fs.appendFile(path.join(root,'bhash.project'),`python.version=${selected.version}\n`);
    const opts={...options,interpreter:selected.executable,offline:true};
    const initial=await core.environmentOperation('doctor',root,'wasm-browser',options);assert.notEqual(initial.code,0);assert.match(initial.stderr,/BH8201/);
    const browserSetup=await core.environmentOperation('setup',root,'wasm-browser',options);assert.equal(browserSetup.code,0,browserSetup.stderr);
    const receipt=path.join(root,'.bhash/python-browser.json'),before=await fs.readFile(receipt,'utf8');
    assert.equal((await core.environmentOperation('doctor',root,'wasm-browser',options)).code,0);assert.equal(await fs.readFile(receipt,'utf8'),before);
    const desktopSetup=await core.environmentOperation('setup',root,'jvm',opts);assert.equal(desktopSetup.code,0,desktopSetup.stderr);
    for(const target of ['jvm','clr','native']){const report=await core.environmentOperation('doctor',root,target,options);assert.equal(report.code,0,report.stderr);assert.ok(JSON.parse(report.stdout).interpreter.includes(path.join('.bhash','python')));}
    await fs.appendFile(path.join(root,'bhash.project'),'python.version=3.99\n');assert.notEqual((await core.environmentOperation('doctor',root,'clr',options)).code,0);
});
test('process runner keeps arguments literal and bounds output, timeout and cancellation', {timeout:30000},async t=>{
    const root=await fixture(t),literal='भारत😀 ; $(echo injected) "quoted"';
    const result=await core.runProcess(process.execPath,['-e','console.log(JSON.stringify(process.argv.slice(1)))',literal],root);
    assert.deepEqual(JSON.parse(result.stdout),[literal]);
    await assert.rejects(core.runProcess(process.execPath,['-e','console.log("x".repeat(1048577))'],root),/1 MiB/);
    await assert.rejects(core.runProcess(process.execPath,['-e','setInterval(()=>{},1000)'],root,undefined,100),/timed out/);
    const controller=new AbortController(),pidFile=path.join(root,'pid');
    const pending=core.runProcess(process.execPath,['-e','require("fs").writeFileSync(process.argv[1],String(process.pid));setInterval(()=>{},1000)',pidFile],root,controller.signal);
    const rejected=assert.rejects(pending,/cancelled/);
    for(let i=0;i<100;i++){try{await fs.access(pidFile);break;}catch{await delay(20);}}
    const pid=Number(await fs.readFile(pidFile,'utf8'));controller.abort();await rejected;
    assert.throws(()=>process.kill(pid,0));
});
