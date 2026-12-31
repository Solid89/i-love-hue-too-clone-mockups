const NOSPLASH=()=>document.addEventListener('DOMContentLoaded',()=>{const s=document.getElementById('splash');if(s)s.remove()}); // the title page is tested in awards.js
const {chromium,devices}=require('playwright'),http=require('http'),fs=require('fs'),path=require('path');const R=path.join(__dirname,'..'),O=__dirname+'/output/';fs.mkdirSync(O,{recursive:true});
const SOLVE=()=>{window.solveAll=(stop=0)=>{if(playing.show)endLook();for(let i=0;i<200&&!playing.done;i++)swap(...helpMove(playing.b,playing.p));settle()}};
const T={html:'text/html',js:'text/javascript',css:'text/css',png:'image/png',woff2:'font/woff2',webmanifest:'application/manifest+json'};
const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
const kill=setTimeout(()=>{console.log('TIMEOUT');process.exit(1)},85000);
(async()=>{const srv=http.createServer((q,r)=>{let f=q.url.split('?')[0].replace(/^\/madder/,'');if(f==='/')f='/index.html';fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(e?'':d)})});await new Promise(r=>srv.listen(8123,r));const U='http://localhost:8123/madder/';
const b=await chromium.launch();const mk=async(o)=>{const c=await b.newContext(o);await c.clock?.install?.({time:new Date('2026-12-23T10:00:00')});const p=await c.newPage().then(async(q_)=>{await q_.addInitScript(NOSPLASH);return q_});await p.addInitScript(SOLVE);p.on('pageerror',e=>ok('page error '+e.message+(e.stack||'').slice(0,200),false));p.on('console',m=>{if(m.type()==='error'&&!/ERR_CONNECTION|Failed to load/.test(m.text()))console.log('console',m.text().slice(0,200))});await p.goto(U);await p.waitForSelector('h1');if(!o.fresh){await p.evaluate(()=>{me().open=true;save();render()});await p.waitForSelector('nav [data-nav=today]')}return[c,p]};
const moves=p=>p.evaluate(()=>playing.m);const nav=(p,k)=>p.click(`nav [data-nav=${k}]`);
const over=async(p,n)=>{const w=await p.evaluate(()=>{const m=document.querySelector('main');return[document.documentElement.scrollWidth-innerWidth,m.scrollWidth-m.clientWidth]});ok(n+' no sideways overflow '+w,w[0]<=0&&w[1]<=0)};
async function tour(p,n){for(const k of['path','today','event','shelf','mix','you']){await nav(p,k);await p.waitForTimeout(80);await over(p,n+' '+k);await p.screenshot({path:O+n+'-'+k+'.png'})}}
async function phone(){const{defaultBrowserType,...d}=devices['iPhone 13'];const[c,p]=await mk(d);await tour(p,'ph');
 await nav(p,'today');await p.click('.btn[data-go]');await p.waitForSelector('#board svg');await p.screenshot({path:O+'ph-play.png'});await over(p,'ph play');
 const t=await p.evaluate(()=>{const f=playing.b.fix,c=(i)=>{const m=svg.getScreenCTM(),q=playing.b.geo.c[i],S=playing.b.geo.S,x=turn?S.h-q[1]:q[0],y=turn?q[0]:q[1];return[x*m.a+m.e,y*m.d+m.f]};const L=playing.p.map((_,i)=>i).filter(i=>!f.includes(i));const a=L[0],z=L[2];return{a,z,A:c(a),Z:c(z),F:c(f[0]),pa:playing.p[a],pz:playing.p[z]}});
 const cdp=await c.newCDPSession(p);const tch=(type,q)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:q?[{x:q[0],y:q[1]}]:[]});
 await tch('touchStart',t.A);await tch('touchMove',[(t.A[0]+t.Z[0])/2,(t.A[1]+t.Z[1])/2]);await p.screenshot({path:O+'ph-drag.png'});await tch('touchMove',t.Z);await p.waitForTimeout(80);ok('target is outlined',await p.evaluate(t=>drag.over===t.z&&document.querySelector('#aim').getAttribute('visibility')==='visible',t));await p.screenshot({path:O+'ph-drag.png'});await tch('touchEnd');
 ok('finger drag swaps',await p.evaluate(t=>playing.p[t.a]===t.pz&&playing.p[t.z]===t.pa&&playing.m===1,t));
 await p.touchscreen.tap(...t.A);await p.touchscreen.tap(...t.Z);ok('tapping does nothing by default',await p.evaluate(()=>playing.m===1&&sel===-1&&document.querySelector('#lift').getAttribute('visibility')==='hidden'));
 await p.waitForTimeout(900);ok('glide leaves the board clean',await p.evaluate(()=>!document.querySelector('.ghost')&&!flights.size&&polys.every(e=>e.style.fillOpacity==='')));
 await p.click('[data-act=close]');await p.waitForTimeout(60);await nav(p,'you');await p.click('[data-tap="1"]');await p.screenshot({path:O+'ph-tap.png'});await nav(p,'today');await p.waitForTimeout(60);await p.click('.btn.fill');await p.waitForSelector('#board svg');
 await p.touchscreen.tap(...t.A);await p.touchscreen.tap(...t.Z);ok('tap option swaps',await p.evaluate(t=>playing.p[t.a]===t.pa&&playing.m===2,t));
 await tch('touchStart',t.A);await tch('touchMove',t.F);await tch('touchEnd');ok('fixed tile refuses',await moves(p)===2);
 const pos=await p.evaluate(()=>playing.p.join());await p.waitForFunction(()=>navigator.serviceWorker.controller);
 return{c,p,pos}}
async function tablet(){const[c,p]=await mk({viewport:{width:1366,height:1024}});await tour(p,'pad');await nav(p,'today');await p.click('.btn[data-go]');await p.waitForSelector('#board svg');await p.screenshot({path:O+'pad-play.png'});await p.keyboard.press('Tab');
 await p.hover('#peek');await p.mouse.down();ok('peek shows answer',await p.evaluate(()=>peek&&polys.every((e,i)=>e._c===playing.b.cols[i])));await p.mouse.up();ok('peek ends',await p.evaluate(()=>!peek));
 const{defaultBrowserType,...d}=devices['Pixel 7'];const[c2,q]=await mk(d);await over(q,'android');await q.setViewportSize({width:360,height:640});await q.waitForTimeout(250);await tour(q,'sm');await q.click('nav [data-nav=today]');await q.click('.btn[data-go]');await q.screenshot({path:O+'sm-play.png'});ok('second phone starts fresh',await q.evaluate(()=>Object.keys(me().prog).length===0&&Object.keys(me().done).length===0));
 ok('both phones get the same board',(await q.evaluate(()=>playing.b.cols.join()))===(await p.evaluate(()=>playing.b.cols.join())));
 const s=await q.evaluate(()=>{const r=document.querySelector('#board svg').getBoundingClientRect(),z=document.querySelector('.side').getBoundingClientRect();return[r.bottom,z.top,z.bottom,innerHeight]});ok('small phone controls fit '+s.map(Math.round),s[0]<=s[1]+1&&s[2]<=s[3])}
const[{c,p,pos}]=await Promise.all([phone(),tablet()]);
srv.closeAllConnections();await new Promise(r=>srv.close(r));await c.setOffline(true);await p.waitForTimeout(100);
await p.goto(U);await p.waitForSelector('h1');ok('opens with server off',(await p.textContent('h1'))==='Level 1');await nav(p,'today');await p.waitForFunction(()=>document.querySelector('nav [aria-current]').dataset.nav==='today');ok('board waits to be continued',(await p.textContent('.btn.fill'))==='Continue');
ok('font offline',await p.evaluate(async()=>{await document.fonts.ready;return document.fonts.check('16px Familjen')}));
await p.click('.btn.fill');ok('mid-puzzle progress survived',(await p.evaluate(()=>playing.p.join()+playing.m))===pos+'2');
const win=async()=>{await p.click('[data-act=place]');await p.evaluate(()=>solveAll());return p.evaluate(()=>playing.got.length)};
await win();ok('daily fills the jar',await p.evaluate(()=>me().jar===1&&playing.done&&!playing.star));await p.waitForTimeout(1500);await p.screenshot({path:O+'ph-win.png'});
await p.click('.side .fill');await win();await p.click('.side .fill');await win();ok('all three count',await p.evaluate(()=>me().jar===3));
await p.click('[data-act=close]');await nav(p,'event');await p.click('.btn.fill');ok('event board '+await p.evaluate(()=>playing.b.id),await p.evaluate(()=>playing.b.id==='e:night:2026:1'));await win();await p.click('[data-act=close]');await p.screenshot({path:O+'ph-event1.png'});
await nav(p,'shelf');await p.screenshot({path:O+'ph-shelf2.png'});await nav(p,'mix');await p.click('[data-use]:last-child');await p.click('[data-shape=rose]');await p.click('[data-size="1"]');await p.click('.btn.fill');ok('mixed board plays',await p.evaluate(()=>playing.b.id.startsWith('x:rose')));await p.click('[data-act=close]');
await nav(p,'you');await p.fill('#pname','<b>Sam</b>');await p.click('[data-act=add]');ok('added player starts fresh, name is plain text',await p.evaluate(()=>Object.keys(me().done).length===0&&!document.querySelector('h1 b')));
const code=await p.evaluate(()=>packCode(store.players.p1));await p.fill('#code',code);await p.click('[data-act=loadcode]');ok('code loads',await p.evaluate(()=>Object.keys(me().found).length===4&&me().jar===3));
await p.evaluate(()=>{location.reload()});await p.waitForSelector('h1');ok('saved after reload',await p.evaluate(()=>Object.keys(store.players.p1.done).length===4));
await b.close();clearTimeout(kill)})().catch(e=>{console.log('ERR',e.message.slice(0,500));process.exit(1)})
