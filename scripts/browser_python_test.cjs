// SPDX-License-Identifier: Apache-2.0
// Real .NET WASM -> Pyodide tests. Run with and without BHASH_BROWSER_HOST.
const assert = require('node:assert/strict');
const {spawnSync} = require('node:child_process');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const http = require('node:http');
const {chromium} = require('playwright');
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'bhash-browser-python-'));
const fixture = 'src/test/resources/python/typed-wrappers';
const project = path.join(root, 'project');
fs.mkdirSync(path.join(project, 'src'), {recursive:true});
fs.copyFileSync(`${fixture}/bhash.project`,path.join(project,'bhash.project'));
fs.copyFileSync(`${fixture}/src/generated.bhash`,path.join(project,'src/generated.bhash'));
const original = fs.readFileSync(`${fixture}/src/main.bhash`,'utf8');
fs.writeFileSync(path.join(project,'src/main.bhash'), original.slice(0,original.lastIndexOf('}')) + `
    प्रयास { पाइउदाहरण.वर्गमूल(-१.०); } पकड़ो (द:अपवाद) { लिखो("python-error"); }
    प्रयास { पाइउदाहरण.जेसनसेसूची("[1,true]"); } पकड़ो (द:अपवाद) { लिखो("typed-error"); }
    प्रयास { पाइउदाहरण.पाइथनसेमानचित्र("{1:7}"); } पकड़ो (द:अपवाद) { लिखो("keys-error"); }
    प्रयास { पाइउदाहरण.जेसनसेअंक("9223372036854775808"); } पकड़ो (द:अपवाद) { लिखो("range-error"); }
    स्थिर बंद = पाइउदाहरण.सूचीबनाओ(नया सूची<पूर्णांक>());
    पाइथनवस्तु.बंदकरो(बंद); पाइथनवस्तु.बंदकरो(बंद);
    प्रयास { पाइउदाहरण.जोड़ो(बंद,१); } पकड़ो (द:अपवाद) { लिखो("released"); }
    लिखो(पाइउदाहरण.वर्गमूल(१६.०));
}
`);
function build(name,source) {
    const result=spawnSync('java',['-jar','target/bhash-compiler-0.1.0-SNAPSHOT.jar','compile',source,
        '--target','wasm-browser','-o',path.join(root,name)],{encoding:'utf8',timeout:660000});
    assert.equal(result.status,0,`${result.stdout}\n${result.stderr}\n${result.error||''}`);
}
build('typed',project);
const nullableFixture='src/test/resources/python/typed-wrappers-nullable';
build('nullable',nullableFixture);
const recordsFixture='src/test/resources/python/typed-wrappers-records';
build('records',recordsFixture);
const tuplesFixture='src/test/resources/python/typed-wrappers-tuples-enums';
build('tuples',tuplesFixture);
const arrayFixture='src/test/resources/python/typed-wrappers-arrays';
build('arrays',arrayFixture);
const matrixFixture='src/test/resources/python/typed-wrappers-matrices';
build('matrices',matrixFixture);
const environmentFixture='src/test/resources/python/project-environment';
build('environment',environmentFixture);
build('numpy','examples/python-browser.bhash');
const control=path.join(root,'control.bhash');
fs.writeFileSync(control, `आयात मानक.पाइथन;
फलन मुख्य()->शून्य {
    स्थिर संकेत:पूर्णांक=पढ़ो();
    यदि(संकेत==१) { पाइथन.आह्वान("builtins","exec","[\\\"while True: pass\\\"]"); }
    अन्यथा {
        प्रयास { पाइथन.आह्वान("builtins","eval","[\\\"'x'*1048576\\\"]"); }
        पकड़ो (द:अपवाद) { लिखो("bounded"); }
        लिखो(पाइथन.आह्वान("math","sqrt","[9]"));
    }
}`);
build('control',control);
const mime={'.html':'text/html','.js':'text/javascript','.json':'application/json','.wasm':'application/wasm'};
const server=http.createServer((request,response)=>{
    const relative=decodeURIComponent(new URL(request.url,'http://localhost').pathname);
    const file=path.resolve(root,'.'+relative,relative.endsWith('/')?'index.html':'');
    if(!file.startsWith(root+path.sep)){response.writeHead(403).end();return;}
    fs.readFile(file,(error,data)=>{
        if(error){response.writeHead(404).end();return;}
        response.setHeader('Content-Type',mime[path.extname(file)]||'application/octet-stream');
        response.setHeader('Content-Security-Policy',"default-src 'none'; script-src 'self' 'unsafe-eval' 'wasm-unsafe-eval' https://cdn.jsdelivr.net/pyodide/v0.29.3/full/; connect-src 'self' https://cdn.jsdelivr.net/pyodide/v0.29.3/full/; worker-src 'self'; style-src 'unsafe-inline'");
        response.end(data);
    });
});
(async()=>{
    let browser;
    try {
        await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));
        browser=await chromium.launch({headless:true,...(process.env.BHASH_BROWSER_CHANNEL?{channel:process.env.BHASH_BROWSER_CHANNEL}:{})});
        const page=await browser.newPage();
        const errors=[];page.on('pageerror',e=>errors.push(String(e)));
        const base=`http://127.0.0.1:${server.address().port}`;
        async function start(name,input='') {
            await page.goto(`${base}/${name}/`);await page.fill('#input',input);await page.click('#run');
        }
        async function finished(expected) {
            await page.waitForFunction(()=>{const status=document.querySelector('#status').textContent;return status.startsWith('Finished')||status==='Timed out'||status==='Stopped';},null,{timeout:150000});
            assert.equal(await page.textContent('#status'),'Finished (exit 0)',await page.textContent('#errors'));
            assert.equal((await page.textContent('#output')).replaceAll('\r\n','\n'),expected);
            assert.equal(await page.textContent('#errors'),'');
        }
        const expected=fs.readFileSync(`${fixture}/expected.txt`,'utf8').replaceAll('\r\n','\n')+
            'python-error\ntyped-error\nkeys-error\nrange-error\nreleased\n४.०\n';
        await start('typed');await finished(expected);
        // Run again starts a fresh interpreter, bindings and handle table.
        await page.click('#run');await finished(expected);
        const nullableExpected=fs.readFileSync(`${nullableFixture}/expected.txt`,'utf8').replaceAll('\r\n','\n');
        await start('nullable');await finished(nullableExpected);
        await page.click('#run');await finished(nullableExpected);
        const recordsExpected=fs.readFileSync(`${recordsFixture}/expected.txt`,'utf8').replaceAll('\r\n','\n');
        await start('records');await finished(recordsExpected);
        await page.click('#run');await finished(recordsExpected);
        console.log('PASS browser named records, dictionary inputs, nested dataclass outputs and field-error recovery');
        const tuplesExpected=fs.readFileSync(`${tuplesFixture}/expected.txt`,'utf8').replaceAll('\r\n','\n');
        await start('tuples');await finished(tuplesExpected);
        await page.click('#run');await finished(tuplesExpected);
        console.log('PASS browser typed tuples, named tuples, enums, nested nullable inputs and recovery');
        const arrayExpected=fs.readFileSync(`${arrayFixture}/expected.txt`,'utf8').replaceAll('\r\n','\n');
        await start('arrays');await finished(arrayExpected);
        await page.click('#run');await finished(arrayExpected);
        console.log('PASS browser int64/float64 arrays, raw binary limits, exact integers, signed zero and copying');
        const matrixExpected=fs.readFileSync(`${matrixFixture}/expected.txt`,'utf8').replaceAll('\r\n','\n');
        await start('matrices');await finished(matrixExpected);
        await page.click('#run');await finished(matrixExpected);
        console.log('PASS browser typed 2D matrices, multiplication, shapes and shared binary limits');
        await start('environment');await finished('सत्य\n');
        await page.click('#run');await finished('सत्य\n');
        await page.context().route('**/python-config.json',async route=>{
            const response=await route.fetch();const config=await response.json();
            config.environment.packages.packaging.version='99.0.0';
            await route.fulfill({response,json:config});
        });
        await page.click('#run');
        await page.waitForFunction(()=>document.querySelector('#status').textContent.startsWith('Finished'),null,{timeout:150000});
        assert.equal(await page.textContent('#status'),'Finished (exit 1)');
        assert.match(await page.textContent('#errors'),/Python package mismatch/);
        assert.equal(await page.textContent('#output'),'');
        await page.context().unroute('**/python-config.json');
        await page.click('#run');await finished('सत्य\n');
        console.log('PASS browser project package loading and exact version validation');
        await start('numpy');await finished('3.0\n२.०\n२.०\n०.६६६६६६६६६६६६६६६६\n');
        await start('control','0');await finished('bounded\n3.0\n');
        await start('control','1');
        await page.waitForFunction(()=>document.querySelector('#status').textContent==='Running…',null,{timeout:150000});
        await page.click('#stop');
        await page.waitForFunction(()=>document.querySelector('#status').textContent==='Stopped',null,{timeout:5000});
        await page.fill('#input','0');await page.click('#run');await finished('bounded\n3.0\n');
        // Parent-side timeout remains effective even while Python blocks its worker.
        await start('control','1');
        await page.waitForFunction(()=>document.querySelector('#status').textContent==='Timed out',null,{timeout:150000});
        assert.match(await page.textContent('#errors'),/Execution timed out/);
        await page.context().route('**/pyodide.mjs',route=>route.abort());
        await start('control','0');
        await page.waitForFunction(()=>document.querySelector('#status').textContent.startsWith('Finished'),null,{timeout:150000});
        assert.equal(await page.textContent('#status'),'Finished (exit 1)');
        assert.notEqual(await page.textContent('#errors'),'');
        await page.context().unroute('**/pyodide.mjs');
        await page.click('#run');await finished('bounded\n3.0\n');
        assert.deepEqual(errors,[]);
        console.log('PASS browser Python typed wrappers, nullable values, omitted defaults, binary arrays, NumPy, limits, recovery, Stop, timeout, loading failure and reset');
    } finally {await browser?.close();await new Promise(resolve=>server.close(resolve));}
})().catch(error=>{console.error(error);process.exitCode=1;});
