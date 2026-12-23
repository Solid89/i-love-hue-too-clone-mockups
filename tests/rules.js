const fs=require('fs');const d=require('path').join(__dirname,'..')+'/';const m={exports:{}};new Function('module',fs.readFileSync(d+'data.js','utf8')+fs.readFileSync(d+'core.js','utf8'))(m);const M=m.exports;
const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
let lo=9,bad=0,N=0;const t0=M.dayNum('2026-12-22');
for(let i=0;i<120;i++)for(const s of['quick','main','long']){const b=M.board('d:'+M.numKey(t0+i)+':'+s),c=M.closest(b.labs);N++;lo=Math.min(lo,c);if(c<.006)bad++;}
console.log('daily boards',N,'closest pair',lo.toFixed(4),'with a near-identical pair',bad);
for(const e of M.EVENTS){const r=[];for(let n=1;n<=12;n++){const b=M.board(`e:${e.id}:2026:${n}`);r.push(b.n+'/'+M.closest(b.labs).toFixed(3));}console.log(e.id,r.join(' '));}
const p=M.newPlayer('a','2026-12-22');p.open=true;let day=t0;for(let i=0;i<40;i++){M.finish(p,'d:'+M.numKey(t0+i)+':main',50,'2026-12-22');}
ok('daily play finds all 30 non-event pigments',M.hidden(p).length===0&&Object.keys(p.found).length===34);
const q=M.newPlayer('b','2026-12-22');const g=[];for(let n=1;n<=12;n++)g.push(M.finish(q,`e:night:2026:${n}`,9,'2026-12-30').length);ok('event gifts at 4, 8, 12: '+g,g.join('')==='000100010001');
ok('replay gives nothing',M.finish(q,'e:night:2026:4',5,'x').length===0&&q.done['e:night:2026:4']===5);
const z=M.newPlayer('c','2026-12-22');z.open=true;ok('all three gives a second pigment',['quick','long','main'].map(s=>M.finish(z,'d:2026-12-23:'+s,5,'2026-12-23').length).join('')==='002');
for(const[k,l,n,o]of[['2026-12-20',false,'night',0],['2026-12-21',true,'night',1],['2027-01-01',true,'night',12],['2027-01-03',true,'night',12],['2027-01-04',false,'green',0],['2027-03-20',true,'green',1]]){const e=M.eventState(k);ok(`${k} ${e.live} ${e.e.id} ${e.open} year ${e.year}`,e.live===l&&e.e.id===n&&e.open===o);}
const r=M.readCode(M.packCode(q)),w=M.newPlayer('w','2026-12-25');ok('code moves progress',M.mergeInto(w,r)===3&&Object.keys(w.done).length===12&&w.since==='2026-12-22');
let th=0;for(const c of['','hello','MADDER1.xx',M.packCode(q).slice(0,60)])try{M.readCode(c)}catch(_){th++}ok('bad codes refused',th===4);
const s=M.board('d:2026-12-23:main');for(let i=0;i<200;i++)if(M.solved(s,M.shuffled(s)))ok('shuffle unsolved',false);
