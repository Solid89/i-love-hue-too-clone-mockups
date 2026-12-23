// Checks that the level path really gets harder step by step.
const fs=require('fs'),d=require('path').join(__dirname,'..')+'/';const m={exports:{}};new Function('module',fs.readFileSync(d+'data.js','utf8')+fs.readFileSync(d+'core.js','utf8'))(m);const M=m.exports;
const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
const near=[];for(let n=1;n<=M.LAST;n++){const b=M.board('p:'+n),mv=b.labs.map((_,i)=>i).filter(i=>!b.fix.includes(i));near.push(M.closest(mv.map(i=>b.labs[i])));if(mv.length!==M.LEVELS[n-1][1])ok(`level ${n} loose ${mv.length}`,false);for(let k=0;k<20;k++)if(M.solved(b,M.shuffled(b)))ok('level '+n+' starts solved',false);}
for(let c=0;c<6;c++)console.log(M.CHAPTERS[c].name.padEnd(16),'loose',M.CHAPTERS[c].levels.map(l=>l[1]).join(' '),'| closest shades',near.slice(c*10,c*10+10).map(x=>x.toFixed(3)).join(' '));
ok('each chapter only adds loose tiles',M.CHAPTERS.every(c=>c.levels.every((l,i)=>!i||l[1]>=c.levels[i-1][1])));
const avg=(c)=>near.slice(c*10,c*10+10).reduce((a,b)=>a+b)/10;ok('shades get closer each chapter',[1,2,3,4,5].every(c=>avg(c)<avg(c-1)));
const p=M.newPlayer('a','2026-12-23');ok('new player sees only path and you',['path','you'].every(t=>M.tabOpen(p,t))&&!['today','event','shelf','mix'].some(t=>M.tabOpen(p,t)));
const opened={};let gifts=0;for(let n=1;n<=60;n++){gifts+=M.finish(p,'p:'+n,3,'2026-12-23').length;for(const k in M.OPENS)if(!opened[k]&&M.isOpen(p,k))opened[k]=n;}ok('opens on schedule '+JSON.stringify(opened),JSON.stringify(Object.entries(opened).sort())===JSON.stringify(Object.entries(M.OPENS).sort()));
ok('path gives '+gifts+' pigments',gifts===M.PATH_GIFTS.length);const w=M.newPlayer('w','2026-12-24');M.mergeInto(w,M.readCode(M.packCode(p)));ok('code carries the path',M.pathDone(w)===60);
