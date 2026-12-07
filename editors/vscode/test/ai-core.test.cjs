// SPDX-License-Identifier: Apache-2.0
const {test}=require('node:test'),assert=require('node:assert/strict');
const core=require('../dist/ai-core.js');
const input={action:'generate',prompt:'नमस्ते दिखाओ',source:'// 😀\r\n',start:7,end:7,target:'jvm',diagnostics:['1:1: test'],reference:'Bundled syntax'};
test('Bhash prompts carry literal Unicode context, selected range, target and bounded diagnostics',()=>{
    const prompt=core.promptFor(input);assert.match(prompt,/Bhash uses Devanagari/);assert.match(prompt,/not the entire file/);assert.match(prompt,/नमस्ते दिखाओ/);assert.match(prompt,/UTF-16/);assert.match(prompt,/"target":"jvm"/);
    assert.match(core.promptFor({...input,action:'explain'}),/plain text only/);
    assert.throws(()=>core.promptFor({...input,prompt:' '}),/request/);assert.throws(()=>core.promptFor({...input,start:-1}),/selection/);
    assert.throws(()=>core.promptFor({...input,source:'क'.repeat(50000)}),/Active file/);
});
test('strict edit response parsing rejects instructions, malformed objects and excessive output',()=>{
    assert.deepEqual(core.parseEdit('{"code":"लिखो(१);","explanation":"ठीक"}'),{code:'लिखो(१);',explanation:'ठीक'});
    for(const response of ['```json\n{}\n```','{}','null','{"code":"x","explanation":"y","command":"rm"}','{"code":1,"explanation":"x"}'])assert.throws(()=>core.parseEdit(response));
    assert.throws(()=>core.parseEdit('x'.repeat(core.replyLimit+1)),/exceeds/);
    assert.throws(()=>core.parseEdit(JSON.stringify({code:'\0',explanation:''})),/invalid/);
});
test('replacement preserves unselected text, CRLF, supplementary characters and checks final byte size',()=>{
    const source='// 😀\r\nलिखो(१);\r\n';const start=source.indexOf('लिखो');
    assert.equal(core.proposalText(source,start,start+8,'लिखो(२);'),'// 😀\r\nलिखो(२);\r\n');
    assert.equal(core.proposalText(source,start,source.length,'लिखो(२);\n'),'// 😀\r\nलिखो(२);\r\n');
    assert.throws(()=>core.proposalText('',0,0,'क'.repeat(90000)),/Proposed file/);
});
test('library hints retrieve bundled matching public APIs with bounded size',()=>{
    const catalog={types:[{name:'पाठ्य',english:'Text',internal:false,members:[{name:'लंबाई'},{name:'गुप्त',internal:true}],examples:['example']},{name:'अंदर',english:'Text',internal:true}]};
    const result=core.libraryContext(catalog,'text');assert.match(result,/पाठ्य/);assert.match(result,/लंबाई/);assert.doesNotMatch(result,/गुप्त|अंदर/);assert.equal(core.libraryContext(catalog,'unmatched'),'');
    assert.match(core.libraryContext(catalog,'पाठ्य'),/लंबाई/);
});
