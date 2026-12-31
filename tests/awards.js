// Title page, day streak and awards. The rules are checked against the Swift app's list too.
const {chromium,devices}=require('playwright'),fs=require('fs'),path=require('path'),http=require('http');const R=path.join(__dirname,'..');
const T={html:'text/html',js:'text/javascript',css:'text/css',woff2:'font/woff2'};const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
const m={exports:{}};new Function('module',fs.readFileSync(R+'/data.js','utf8')+fs.readFileSync(R+'/core.js','utf8'))(m);const M=m.exports;
// ---- rules
const swift=fs.readFileSync(R+'/ios/Sources/MadderCore/Services.swift','utf8');
const sw=[...swift.matchAll(/AchievementDef\(id: "([^"]+)", name: "([^"]+)", text: "([^"]+)", goal: (\d+), metric: \.(\w+)\)/g)].map(x=>[x[1],x[2],x[3],+x[4],x[5]]);
ok('web and Swift list the same 21 achievements',JSON.stringify(sw)===JSON.stringify(M.ACHIEVEMENTS)&&sw.length===21);
let pl=M.newPlayer('T','2026-12-01');
ok('no streak at the start',M.streak(pl,'2026-12-01')===0);
M.playedToday(pl,'2026-12-01');M.playedToday(pl,'2026-12-01');ok('two boards on one day count once',M.streak(pl,'2026-12-01')===1);
M.playedToday(pl,'2026-12-02');M.playedToday(pl,'2026-12-03');ok('three days in a row',M.streak(pl,'2026-12-03')===3);
ok('still alive the next morning',M.streak(pl,'2026-12-04')===3);ok('over after a missed day',M.streak(pl,'2026-12-05')===0);
M.playedToday(pl,'2026-12-05');ok('a new run starts and the best is kept',pl.run.n===1&&pl.run.best===3&&M.playedOn(pl,'2026-12-05'));
const q=M.newPlayer('Q','2026-12-30');for(const d of['2026-12-30','2026-12-31','2027-01-01'])M.playedToday(q,d);ok('across the year end',q.run.n===3);
ok('streak achievement',M.achievements(pl).find(x=>x.id==='madder.streak3').done);
const a=M.newPlayer('A','2026-12-01'),b=M.newPlayer('B','2026-12-01');for(const d of['2026-12-01','2026-12-02','2026-12-03'])M.playedToday(a,d);M.playedToday(b,'2026-12-10');M.mergeInto(a,b);
ok('merge keeps the newer run and the best',a.run.last===M.dayNum('2026-12-10')&&a.run.best===3);
const p2=M.newPlayer('P','2026-12-01');p2.done['p:1']=3;for(let i=2;i<=20;i++)p2.done['p:'+i]=3;const A=Object.fromEntries(M.achievements(p2).map(x=>[x.id,x]));
ok('boards and path achievements',A['madder.first'].done&&A['madder.path15'].done&&Math.abs(A['madder.path75'].percent-20*100/75)<1e-9);
// ---- screens
(async()=>{const srv=http.createServer((rq,r)=>{const f=rq.url==='/'?'/index.html':rq.url;fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(d)})}).listen(0);const u='http://localhost:'+srv.address().port+'/';
const b=await chromium.launch();const {defaultBrowserType,...d}=devices['iPhone 13'];const c=await b.newContext(d);const p=await c.newPage();p.on('pageerror',e=>ok('page error '+e.message,false));
await p.goto(u);
ok('title page shows first',await p.locator('#splash').isVisible()&&(await p.textContent('#splash')).includes('Madder'));
await p.screenshot({path:__dirname+'/output/title.png'});
await p.click('#splash');await p.waitForTimeout(600);ok('a tap goes straight in',await p.locator('#splash').count()===0);
await p.reload();await p.waitForTimeout(2600);ok('it leaves by itself',await p.locator('#splash').count()===0);
// streak on Today, awards tab, win line
await p.evaluate(()=>{const pl=me();pl.open=true;for(let i=1;i<=60;i++)pl.done['p:'+i]=6;pl.run={last:dayNum(today)-1,n:4,best:4};save();from='path';go('today')});await p.waitForTimeout(200);
ok('Today shows the streak with a prompt',(await p.textContent('.streak')).includes('4')&&(await p.textContent('.streak')).includes('Finish a board today'));
await p.screenshot({path:__dirname+'/output/streak.png'});
await p.evaluate(()=>{window.SOLVE=()=>{if(playing.show)endLook();for(let i=0;i<200&&!playing.done;i++)swap(...helpMove(playing.b.p?playing.b.p:playing.b,playing.p));};openBoard('p:61');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await p.evaluate(()=>{for(let i=0;i<200&&!playing.done;i++)swap(...helpMove(playing.b,playing.p));settle()});await p.waitForTimeout(900);
const win=await p.textContent('.side');
ok('win panel says days in a row',win.includes('5 days in a row.'));
ok('streak of 3 achievement not repeated, no stale line',!win.includes('Achievement: Three days running'));
await p.evaluate(()=>{shelfTab='awards';go('shelf')});await p.waitForTimeout(200);
ok('Awards tab lists 21',await p.locator('.cards .note').count()===21);
ok('the streak award shows earned',(await p.locator('.note.got').allTextContents()).join().includes('Three days running'));
await p.screenshot({path:__dirname+'/output/awards.png'});
// a first win shows the achievement line
const c2=await b.newContext(d);const p2_=await c2.newPage();await p2_.goto(u);await p2_.click('#splash');await p2_.waitForTimeout(500);
await p2_.evaluate(()=>{from='path';openBoard('p:1');go('play');if(view()==='play')render()});await p2_.waitForTimeout(300);
await p2_.evaluate(()=>{for(let i=0;i<200&&!playing.done;i++)swap(...helpMove(playing.b,playing.p));settle()});await p2_.waitForTimeout(900);
ok('first board earns First board',(await p2_.textContent('.side')).includes('Achievement: First board'));
ok('and starts the streak at one with no line yet',!(await p2_.textContent('.side')).includes('days in a row'));
await b.close();srv.close()})();
