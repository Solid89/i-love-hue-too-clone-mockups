// Runs the web game's rules (core.js) and records what they do. The Swift tests must produce the same.
const fs=require('fs'),path=require('path'),R=path.join(__dirname,'..','..');
const mod={exports:{}};
new Function('module',fs.readFileSync(path.join(R,'data.js'),'utf8')+fs.readFileSync(path.join(R,'core.js'),'utf8')+';module.exports.pigIndex=pigIndex;module.exports.hex=hex;module.exports.lab=lab;module.exports.rng=rng;module.exports.ramp=ramp;module.exports.hidden=hidden;module.exports.stopsLeft=stopsLeft;module.exports.imports=1;')(mod);
const C=mod.exports;
const snap=(b)=>({n:b.n,fix:b.fix,cols:b.cols,order:b.order||null,tw:b.tw||null,title:b.title||'',note:b.note||'',tip:b.tip||'',lock:!!b.lock,names:b.names||null,geoN:b.geo.S.t.length,geoFix:b.geo.fix,lab0:b.labs[0],labLast:b.labs[b.labs.length-1]});
const out={};
// ---- boards
const ids=[];
for(let n=1;n<=300;n++)ids.push('p:'+n);
for(let n=1;n<=40;n++)ids.push('n:'+n);
const dates=['2026-03-02','2026-12-20','2026-12-26','2026-12-27','2026-12-28','2027-01-05','2027-06-15','2028-02-29'];
for(const d of dates)for(const s of['quick','main','long'])ids.push('d:'+d+':'+s);
for(const w of['2026-12-26','2027-01-02','2027-01-09','2027-01-16','2027-03-13'])for(const n of[1,2,3])ids.push('w:'+w+':'+n);
for(const e of C.EVENTS)for(let n=1;n<=12;n++)ids.push('e:'+e.id+':2026:'+n);
for(const x of['x:seed:1,3,0,2:0','x:hat:5,9,20,40:1','x:glass:0,10,20,30:2','x:scale:4,7,11,45:1','x:brick:1,2,3,4'])ids.push(x);
out.boards={};for(const id of ids)out.boards[id]=snap(C.board(id));
// ---- fitted
out.fitted={};for(const [id,l] of [['d:2026-12-28:main',9],['d:2026-12-28:long',25],['w:2026-12-26:2',6],['e:night:2026:5',7],['x:seed:1,3,0,2:0',5],['n:12',30],['p:200',50]]){const f=C.fitted(id,l);out.fitted[id+'/'+l]={fix:f.fix,order:C.board(id).order||null};}
// ---- shapes and calendar
out.shapes={};for(let d=20700;d<20860;d+=3)out.shapes[d]=C.dailyShapes(d);
out.days={};for(const k of['2026-12-26','2027-01-01','2024-02-29','1999-12-31','2026-03-20','2026-06-19'])out.days[k]=C.dayNum(k);
out.events={};out.weekends={};
for(let n=20600;n<21500;n+=11){const k=C.numKey(n);const ev=C.eventState(k);out.events[k]={live:ev.live,id:ev.e.id,year:ev.year,start:ev.start,open:ev.open,ends:ev.ends,last:ev.last};out.weekends[k]=C.weekendState(k);}
out.endless={};for(let n=1;n<=40;n++){const s=C.endlessSpec(n);out.endless[n]={lay:s.lay,loose:s.loose,want:s.want};}
out.colors={};for(const h of['#cf3a68','#1a3a63','#f1efe8','#0d0d0d','#7db04f','#3338ad']){const L=C.lab(h);out.colors[h]={lab:L,back:C.hex(L)};}
out.rng={};for(const s of['a','gift1','p:1/0','week2026-12-26','ten1']){const r=C.rng(s);out.rng[s]=[r(),r(),r(),r()];}
// ---- a long play-through: ops in, gifts out
const ops=[];let day=20800,w=0;
const sats=['2026-12-26','2027-01-02','2027-01-09','2027-01-16','2027-01-23','2027-01-30','2027-02-06','2027-02-13'];
for(let n=1;n<=300;n++){ops.push(['p:'+n,n%7+3,n%3===0?1:0,C.numKey(day+Math.floor(n/3))]);
  if(n%4===0)ops.push(['d:'+C.numKey(day+n)+':'+['quick','main','long'][n%3],12,n%2,C.numKey(day+n)]);
  if(n%9===0){const s=sats[(n/9|0)%8];for(const k of[1,2,3])ops.push(['w:'+s+':'+k,10+k,1,s]);}
  if(n%25===0)for(let k=1;k<=12;k++)ops.push(['e:night:2026:'+k,9,k%2,'2026-12-'+String(21+Math.min(k,9)).padStart(2,'0')]);}
for(let n=1;n<=60;n++)ops.push(['n:'+n,20,n%2,C.numKey(day+400+n)]);
out.ops=ops;out.steps=[];
const pl=C.newPlayer('Me','2026-12-26');
ops.forEach(([id,mv,st,t],i)=>{const got=C.finish(pl,id,mv,t,!!st);const row={got,jar:pl.jar};
  if(i%20===0){row.snap={found:Object.keys(pl.found).length,done:Object.keys(pl.done).length,endless:pl.endless,pathDone:C.pathDone(pl),next:C.nextGift(pl),stops:C.stopsLeft(pl),spare:C.spare(pl),skill:C.skill(pl),
    loose:['d:2026-12-28:main','w:2026-12-26:2','e:night:2026:5','x:seed:1,3,0,2:0','n:5','p:1'].map((x)=>C.looseFor(pl,x)),earned:C.earned(pl),open:['shelf','mix','quick','event','main','long'].map((k)=>C.isOpen(pl,k)),
    shapes:C.board&&Object.keys(C.NEW_SHAPES).map((s)=>C.shapeOpen(pl,s)),bg:C.BGS.map((_,j)=>C.bgOpen(pl,j)),fin:C.FINISHES.map((_,j)=>C.finOpen(pl,j)),wk:C.weekendsDone(pl),endlessOpen:C.endlessOpen(pl)};}
  out.steps.push(row);});
out.final=JSON.parse(JSON.stringify(pl));
// ---- codes
const rich=JSON.parse(JSON.stringify(pl));rich.had={shelf:1,mix:1};
const b1=C.board('d:2026-12-28:main'),sh=C.shuffled(b1);rich.prog={'d:2026-12-28:main':{p:sh,m:7,d:20810,u:2,k:1,l:C.room(b1)},'x:seed:1,3,0,2:0':{p:C.shuffled(C.board('x:seed:1,3,0,2:0')),m:3,d:20811,u:0,k:0}};
delete rich.prog['x:seed:1,3,0,2:0'];rich.prog['x:seed:1,3,0,2:0']={p:C.shuffled(C.board('x:seed:1,3,0,2:0')),m:3,d:20811,u:0,k:0};
out.code={text:C.packCode(rich),pl:JSON.parse(JSON.stringify(rich))};
const back=C.readCode(out.code.text);out.code.read=JSON.parse(JSON.stringify(back));
// hostile codes: what the web game accepts and refuses
const enc=(o)=>'MADDER1.'+Buffer.from(JSON.stringify(o)).toString('base64');
const bad=[{done:{'p:301':5,'p:12':4,'zzz':3,'w:2026-12-27:1':3,'x:hat:1,2,3,99:0':2},found:{'3':'2026-01-02','99':'2026-01-02','05':'2026-01-02','4':'bad','7':''},star:{'p:12':1,'p:13':0},jar:9,endless:3.5,since:'nope'},
 {pv:2,done:{'p:1':4},prog:{'p:1':{p:[0,1,2],m:1},'d:2026-12-28:quick':{p:[0],m:1}},open:'yes',jar:3,endless:200,star:{'p:1':'x'},had:{shelf:1,bogus:1}},
 {pv:1,done:{'p:1':4,'p:2':5},prog:{'p:1':{p:[1,0],m:1}},found:{'0':'2026-02-03'}}];
out.hostile=bad.map((o)=>{const t=enc(o);let r;try{r=JSON.parse(JSON.stringify(C.readCode(t)));}catch(e){r='error';}return{text:t,read:r};});
// merge
const A=C.newPlayer('A','2026-12-26'),B=C.newPlayer('B','2026-12-20');A.done={'p:1':9,'p:2':4};A.found['3']='2026-12-30';A.prog['d:2026-12-28:main']={p:sh,m:2,d:1,u:0,k:0};A.jar=1;
B.done={'p:1':5,'p:3':8,'d:2026-12-28:main':6};B.found['3']='2026-12-27';B.found['5']='2026-12-28';B.endless=4;B.jar=4;B.star={'p:1':1};B.prog['n:2']={p:[0],m:1,d:1,u:0,k:0};
const gained=C.mergeInto(A,B);out.merge={gained,result:JSON.parse(JSON.stringify(A)),a:'A',since:A.since};
// helpers on boards
out.help={};for(const id of['p:20','p:100','d:2026-12-28:quick','w:2026-12-26:3']){const b=C.board(id);const p=[...Array(b.n).keys()];const free=p.filter((i)=>!b.fix.includes(i));const q=p.slice();for(let i=0;i<free.length;i++)q[free[i]]=free[(i+1)%free.length];
  out.help[id]={q,move:C.helpMove(b,q),solved:C.solved(b,q),solvedId:C.solved(b,p),target:C.target(b),room:C.room(b),fits:C.fits(b,q)};}
fs.writeFileSync(path.join(__dirname,'..','Tests','MadderCoreTests','golden.json'),JSON.stringify(out));
console.log('ids',ids.length,'ops',ops.length,'bytes',fs.statSync(path.join(__dirname,'..','Tests','MadderCoreTests','golden.json')).size);
