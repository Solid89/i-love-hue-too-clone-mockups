// Watches real drags frame by frame: nothing may jump, and the win waits for the last tile to land.
const {chromium,devices}=require('playwright'),fs=require('fs'),path=require('path'),http=require('http');const R=path.join(__dirname,'..'),O=__dirname+'/output/';fs.mkdirSync(O,{recursive:true});
const T={html:'text/html',js:'text/javascript',css:'text/css',woff2:'font/woff2'},ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
(async()=>{const srv=http.createServer((q,r)=>{const f=q.url==='/'?'/index.html':q.url;fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(e?'':d)})});await new Promise(r=>srv.listen(8127,r));const b=await chromium.launch();const{defaultBrowserType,...ip}=devices['iPhone 13'];
const run=async(n,o)=>{const c=await b.newContext(o),p=await c.newPage();p.on('pageerror',e=>ok(n+' page error '+e.message,false));await p.goto('http://localhost:8127/');const E=(f,a)=>p.evaluate(f,a);
 const open=async id=>{await E(id=>{for(let i=1;i<60;i++)me().done['p:'+i]=5;from='path';openBoard(id);go('play')},id);await p.waitForFunction(()=>document.querySelector('#board svg'));await p.waitForTimeout(1100)};
 const at=i=>E(i=>{const m=svg.getScreenCTM(),q=spot(i);return[q[0]*m.a+m.e,q[1]*m.d+m.f]},i);
 // records where the moving tiles are drawn on every frame
 const watch=()=>E(()=>{window.log=[];const t0=performance.now();const f=()=>{const g=[...document.querySelectorAll('.ghost')].map(e=>{const r=e.getBoundingClientRect();return[r.x+r.width/2,r.y+r.height/2]});log.push({t:performance.now()-t0,g,won:!!document.querySelector('.reward')});if(performance.now()-t0<1900)requestAnimationFrame(f)};requestAnimationFrame(f)});
 const drag=async(a,z,frac=1)=>{const A=await at(a),Z=await at(z),q=[A[0]+(Z[0]-A[0])*frac+4,A[1]+(Z[1]-A[1])*frac+4];await p.mouse.move(...A);await p.mouse.down();await p.mouse.move((A[0]+q[0])/2,(A[1]+q[1])/2);await p.mouse.move(...q);await watch();await p.mouse.up();return{A,Z,q}};
 await open('p:60');const L=await E(()=>playing.p.map((_,i)=>i).filter(i=>!stuck(i)));let far=[L[0],L[1]],d=0;for(const x of L)for(const y of L){const A=await at(x),B=await at(y),k=Math.hypot(A[0]-B[0],A[1]-B[1]);if(k>d&&await E(([x,y])=>{const P=playing.p.slice();[P[x],P[y]]=[P[y],P[x]];return !solved(playing.b,P)},[x,y])){d=k;far=[x,y]}}
 const pos=await drag(...far);await p.waitForTimeout(150);await p.screenshot({path:O+n+'-glide.png'});await p.waitForTimeout(1900);
 const l=await E(()=>log),fl=l.filter(f=>f.g.length===2),life=fl.at(-1).t-fl[0].t;const all=l.filter(f=>f.g.length),hop=all.map(f=>f.g[0]),lead=fl.map(f=>f.g[1]),D=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1]);
 ok(`${n} both tiles travel, ${Math.round(life)} ms over ${fl.length} frames`,life>380&&life<950);
 ok(`${n} hop starts where it was`,D(hop[0],pos.Z)<d*.12);ok(`${n} hop ends in the empty spot`,D(hop.at(-1),pos.A)<6);ok(`${n} dropped tile starts under the finger`,D(lead[0],pos.q)<8);
 ok(`${n} hop lasts ${Math.round(all.at(-1).t-all[0].t)} ms`,all.at(-1).t-all[0].t>500);const v=[];for(let i=0,j=0;j<all.length;j++){while(all[j].t-all[i].t>90)i++;if(all[j].t-all[i].t>60)v.push(D(hop[j],hop[i])/(all[j].t-all[i].t))}ok(`${n} top speed ${Math.max(...v).toFixed(2)} px/ms for ${Math.round(d)} px (was ${(d/220*2).toFixed(2)})`,Math.max(...v)<d/220*1.6);
 ok(n+' board is clean after',await E(()=>!document.querySelector('.ghost')&&!flights.size));
 // let go over nothing: it glides home
 const i0=await E(()=>playing.p.map((_,i)=>i).find(i=>!stuck(i))),A=await at(i0);await p.mouse.move(...A);await p.mouse.down();await p.mouse.move(A[0]+20,A[1]+20);await p.mouse.move(3,3);await p.mouse.up();ok(n+' missed drop glides home',await E(()=>flights.size===1&&playing.m===1));
 // grab a tile that is still gliding
 await p.mouse.move(...A);await p.mouse.down();ok(n+' a gliding tile can be caught',await E(i=>drag&&drag.i===i&&!flights.has(i),i0));await p.mouse.up();
 // last move
 await E(()=>{while(true){const h=helpMove(playing.b,playing.p),P=playing.p.slice();[P[h[0]],P[h[1]]]=[P[h[1]],P[h[0]]];if(solved(playing.b,P)){window.last=h;break}swap(...h)}});await p.waitForTimeout(1100);await drag(...await E(()=>last));ok(n+' win is saved at once',await E(()=>'p:60'in me().done&&playing.done));await p.waitForTimeout(2000);
 const w=await E(()=>log),won=w.find(f=>f.won);ok(`${n} win waits for the landing, ${Math.round(won&&won.t)} ms`,won&&won.t>500&&won.t<1300);await p.screenshot({path:O+n+'-won.png'});
 const jump=await E(()=>{openBoard('p:60',true);render();const r=()=>{const q=polys.map(e=>e.getBoundingClientRect());return[Math.min(...q.map(x=>x.left)),Math.min(...q.map(x=>x.top)),Math.max(...q.map(x=>x.right)),Math.max(...q.map(x=>x.bottom))]};document.getAnimations().forEach(a=>a.finish());while(!playing.done)swap(...helpMove(playing.b,playing.p));document.getAnimations().forEach(a=>a.finish());const x=r();settle();const y=r();return Math.max(...x.map((v,i)=>Math.abs(v-y[i])))});ok(`${n} board does not jump when won, ${jump.toFixed(1)} px`,jump<4);
 // leaving during the pause
 await open('p:1');await E(()=>{openBoard('p:1',true);render();while(!playing.done)swap(...helpMove(playing.b,playing.p));document.querySelector('[data-act=close]').click()});await p.waitForTimeout(1300);ok(n+' leaving mid-landing is safe',await E(()=>!playing&&!!document.querySelector('.chaps')))};
await Promise.all([run('mo',ip),run('mopad',{viewport:{width:1180,height:820}})]);await b.close();srv.close()})().catch(e=>{console.log('ERR',e.message.slice(0,500));process.exit(1)})
