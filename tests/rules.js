const fs=require('fs');const d=require('path').join(__dirname,'..')+'/';const m={exports:{}};new Function('module',fs.readFileSync(d+'data.js','utf8')+fs.readFileSync(d+'core.js','utf8'))(m);const M=m.exports;
const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
let lo=9,bad=0,N=0;const t0=M.dayNum('2026-12-22');
for(let i=0;i<120;i++)for(const s of['quick','main','long']){const b=M.board('d:'+M.numKey(t0+i)+':'+s),c=M.closest(b.labs);N++;lo=Math.min(lo,c);if(c<.006)bad++;}
console.log('daily boards',N,'closest pair',lo.toFixed(4),'with a near-identical pair',bad);
for(const e of M.EVENTS){const r=[];for(let n=1;n<=12;n++){const b=M.board(`e:${e.id}:2026:${n}`);r.push(b.n+'/'+M.closest(b.labs).toFixed(3));}console.log(e.id,r.join(' '));}
const p=M.newPlayer('a','2026-12-22');p.open=true;let day=t0;for(let i=0;i<400;i++)M.finish(p,'d:'+M.numKey(t0+i)+':main',50,'2026-12-22');
ok('daily play leaves the path its pigments',M.hidden(p).length===21&&M.stopsLeft(p)===21);const at=[];for(let n=1;n<=300;n++)if(M.finish(p,'p:'+n,5,'2026-12-22').length)at.push(n);ok('path pigments run to the last level: '+at,at.length===21&&at[20]===300&&!M.hidden(p).length);
const v=M.newPlayer('v','2026-12-22');M.hidden(v).slice(0,22).forEach(i=>v.found[i]='2026-12-22');const vt=[];for(let n=1;n<=300;n++){const nx=M.nextGift(v);if(M.finish(v,'p:'+n,5,'2026-12-22').length){vt.push(n);if(nx!==n)ok('next gift is announced right',false)}}ok('a nearly full shelf still spreads out: '+vt,vt.length===8&&vt[7]===300&&vt[0]<90);
const q=M.newPlayer('b','2026-12-22');const g=[];for(let n=1;n<=12;n++)g.push(M.finish(q,`e:night:2026:${n}`,9,'2026-12-30').length);ok('event gifts at 4, 8, 12: '+g,g.join('')==='000100010001');
ok('replay gives nothing',M.finish(q,'e:night:2026:4',5,'x').length===0&&q.done['e:night:2026:4']===5);
const z=M.newPlayer('c','2026-12-22');z.open=true;ok('six boards fill the jar',[1,2,3,4,5,6,7].map(i=>M.finish(z,'d:2026-12-2'+i+':quick',5,'2026-12-23').length).join('')==='0000010');
for(const[k,l,n,o]of[['2026-12-20',false,'night',0],['2026-12-21',true,'night',1],['2027-01-01',true,'night',12],['2027-01-03',true,'night',12],['2027-01-04',false,'green',0],['2027-03-20',true,'green',1]]){const e=M.eventState(k);ok(`${k} ${e.live} ${e.e.id} ${e.open} year ${e.year}`,e.live===l&&e.e.id===n&&e.open===o);}
const r=M.readCode(M.packCode(q)),w=M.newPlayer('w','2026-12-25');ok('code moves progress',M.mergeInto(w,r)===3&&Object.keys(w.done).length===12&&w.since==='2026-12-22');
let th=0;for(const c of['','hello','MADDER1.xx',M.packCode(q).slice(0,60)])try{M.readCode(c)}catch(_){th++}ok('bad codes refused',th===4);
const s=M.board('d:2026-12-23:main');for(let i=0;i<200;i++)if(M.solved(s,M.shuffled(s)))ok('shuffle unsolved',false);

// sets, stars, weekends, matched boards
const inSet=M.SETS.flatMap(x=>x.has);ok('every pigment is in a set',new Set(inSet).size===M.PIGMENTS.length&&inSet.length===M.PIGMENTS.length&&!inSet.includes(-1));
const y=M.newPlayer('y','2026-12-22');M.SETS[1].has.forEach(i=>y.found[i]='2026-12-22');ok('a set opens its background',M.bgOpen(y,4)&&!M.bgOpen(y,3)&&M.earned(y).length===1);
for(const[k,l,sat]of[['2026-12-25',false,'2026-12-26'],['2026-12-26',true,'2026-12-26'],['2026-12-27',true,'2026-12-26'],['2026-12-28',false,'2027-01-02']]){const w=M.weekendState(k);ok('weekend on '+k,w.live===l&&w.sat===sat)}
for(let i=1;i<=3;i++)M.finish(y,'w:2026-12-26:'+i,5,'2026-12-26',i===1);ok('a weekend earns a finish',M.weekendsDone(y)===1&&M.finOpen(y,1)&&!M.finOpen(y,2)&&y.star['w:2026-12-26:1']===1);
const back=M.readCode(M.packCode(y)),nw=M.newPlayer('n','2026-12-26');M.mergeInto(nw,back);ok('code carries stars, jar and weekends',nw.star['w:2026-12-26:1']===1&&nw.jar===3&&M.weekendsDone(nw)===1);
let odd=0,pairs=0,lost=0;const ids=[];for(let i=0;i<8;i++)for(let n=1;n<4;n++)ids.push('w:'+M.numKey(20813+7*i)+':'+n);for(const e of M.EVENTS)for(let n=1;n<=12;n++)ids.push(`e:${e.id}:2027:${n}`);for(let i=0;i<20;i++)for(const x of['quick','main','long'])ids.push('d:'+M.numKey(t0+i)+':'+x);
for(const lv of[0,45,120,200])for(const id of ids){const pl=M.newPlayer('q','2026-12-26');for(let i=1;i<=lv;i++)pl.done['p:'+i]=1;const b=M.myBoard(pl,id),full=M.board(id),sh=M.shuffled(b);if(M.room(b)>M.room(full)||b.cols.join()!==full.cols.join()||!full.fix.every(i=>b.fix.includes(i))||!M.fits(b,sh))odd++;
 const mv=b.labs.map((_,i)=>i).filter(i=>!b.fix.includes(i));if(b.tw==='mirror')for(const i of mv)for(const j of mv)if(i<j){const g=M.dist(b.labs[i],b.labs[j]);if(g>=M.SAME&&g<.027)pairs++}
 const P=sh.slice();let m=0;for(let h;h=M.helpMove(b,P);m++)[P[h[0]],P[h[1]]]=[P[h[1]],P[h[0]]];if(!M.solved(b,P)||m>M.target(b))lost++}
ok('matched boards keep colors and add only placed tiles',!odd);ok('mirror twins never look alike yet count as different',!pairs);ok('every board can be finished inside its target',!lost);
