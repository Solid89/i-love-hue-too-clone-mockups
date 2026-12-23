// Checks that the level path gets harder in order, and that older saves upgrade safely.
const fs=require('fs'),d=require('path').join(__dirname,'..')+'/';const m={exports:{}};new Function('module',fs.readFileSync(d+'data.js','utf8')+fs.readFileSync(d+'core.js','utf8'))(m);const M=m.exports;
const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
const near=[];let bad=0;const looseOf=b=>b.labs.map((_,i)=>i).filter(i=>!b.fix.includes(i));
for(let n=1;n<=M.LAST;n++){const b=M.board('p:'+n),mv=looseOf(b);near.push(M.closest(mv.map(i=>b.labs[i])));if(mv.length!==M.LEVELS[n-1].loose){bad++;console.log('level',n,M.LEVELS[n-1],mv.length)}for(let k=0;k<5;k++)if(M.solved(b,M.shuffled(b)))bad++;}
const avg=a=>a.reduce((x,y)=>x+y)/a.length,cut=(k,a)=>a.slice(k*M.PER,k*M.PER+M.PER).filter((_,i)=>!M.LEVELS[k*M.PER+i].tw),L=M.LEVELS.map(l=>l.loose);
M.CHAPTERS.forEach((c,k)=>console.log(c.name.padEnd(17),cut(k,L).join(' ').padEnd(46),'closest shades',avg(cut(k,near)).toFixed(3),[...new Set(cut(k,M.LEVELS).map(l=>l.lay.join('')))].join(' ')));
ok('300 levels, all built as planned',M.LAST===300&&!bad);
ok('every chapter has more to sort than the last',M.CHAPTERS.every((c,k)=>!k||avg(cut(k,L))>avg(cut(k-1,L))));
const plainNear=a=>near.slice(a,a+60).filter((_,i)=>!M.LEVELS[a+i].tw);
ok('shades get closer across the path',[1,2,3,4].every(q=>avg(plainNear(q*60))<avg(plainNear(q*60-60))));
ok('no jump over 45% more tiles, except the first few',M.LEVELS.every((l,i)=>i<20||M.LEVELS[i-1].rest||M.LEVELS[i-1].tw||l.loose<=Math.max(L[i-1]*1.45,L[i-1]+3)));
ok('twists: '+M.LEVELS.map((l,i)=>l.tw?i+1+' '+l.tw:'').filter(Boolean).join(', '),M.LEVELS.filter(l=>l.tw).length===32);
ok('rests are lighter',M.LEVELS.every((l,i)=>!l.rest||l.loose<L[i-1]));
ok('nothing repeats three times running after the grids',M.LEVELS.every((l,i)=>i<45||!(l.lay[0]===M.LEVELS[i-1].lay[0]&&l.lay[0]===M.LEVELS[i-2].lay[0])));
const p=M.newPlayer('a','2026-12-23');ok('new player sees only path and you',!['today','event','shelf','mix'].some(t=>M.tabOpen(p,t))&&!M.endlessOpen(p));
const opened={};let gifts=0;for(let n=1;n<=300;n++){gifts+=M.finish(p,'p:'+n,3,'2026-12-23').length;for(const k in M.OPENS)if(!opened[k]&&M.isOpen(p,k))opened[k]=n;}ok('opens on schedule '+JSON.stringify(opened),JSON.stringify(Object.entries(opened).sort())===JSON.stringify(Object.entries(M.OPENS).sort()));
ok('path gives '+gifts+' pigments',gifts===21&&M.hidden(p).length===9);ok('endless opens at the end',M.endlessOpen(p));
let eb=0,order=[];for(let n=1;n<=300;n++){const b=M.board('n:'+n),s=M.endlessSpec(n);if(looseOf(b).length!==s.loose||M.solved(b,M.shuffled(b)))eb++;order.push(s.lay[0]);}ok('300 endless boards build',!eb);ok('endless uses all ten shapes',new Set(order).size===10);
for(let n=1;n<=100;n++)M.finish(p,'n:'+n,9,'2027-01-01');ok('endless counts and finds the last pigments',p.endless===100&&M.hidden(p).length===0);
const w=M.newPlayer('w','2026-12-24');M.mergeInto(w,M.readCode(M.packCode(p)));ok('code carries path and endless',M.pathDone(w)===300&&w.endless===100);console.log('code length',M.packCode(p).length);
const old=M.newPlayer('o','2026-12-23');delete old.pv;delete old.endless;for(let n=1;n<=26;n++)old.done['p:'+n]=4;old.prog={'p:27':{p:[0],m:1,d:0},'x:seed:0,1,2,3':{p:[],m:1,d:0}};const oldCode=M.packCode(old);M.upgrade(old);
ok('older save keeps levels and what it had opened',M.pathDone(old)===26&&M.isOpen(old,'quick')&&M.isOpen(old,'mix')&&!M.isOpen(old,'event')&&!old.prog['p:27']&&!!old.prog['x:seed:0,1,2,3']);
const z=M.newPlayer('z','2026-12-24');M.mergeInto(z,M.readCode(oldCode));ok('older code does too',M.isOpen(z,'quick')&&M.pathDone(z)===26);
const O={};{const m2={};new Function('m','module',fs.readFileSync(d+'data.js','utf8')+fs.readFileSync(d+'core.js','utf8')+';m.f=dailyShapes')(m2,{});const was={20810:null};ok('boards before 27 December keep five shapes',[20805,20809,20810,20813].every(x=>['hat','rhomb','seed','cairo','rose'].includes(m2.f(x).main)));const s=new Set();for(let i=0;i<10;i++){const f=m2.f(20814+i);s.add(f.main);if(new Set(Object.values(f)).size!==3)ok('three different shapes a day',false)}ok('all ten shapes in ten days',s.size===10)}
