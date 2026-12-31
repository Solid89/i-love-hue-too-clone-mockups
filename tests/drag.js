// Dragging a tile must not move the page, at phone and iPad sizes, in every direction.
const NOSPLASH=()=>document.addEventListener('DOMContentLoaded',()=>{const s=document.getElementById('splash');if(s)s.remove()}); // the title page is tested in awards.js
const {chromium,devices}=require('playwright'),fs=require('fs'),path=require('path'),http=require('http');const R=path.join(__dirname,'..');
const T={html:'text/html',js:'text/javascript',css:'text/css',woff2:'font/woff2'};const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
(async()=>{const srv=http.createServer((q,r)=>{const f=q.url==='/'?'/index.html':q.url;fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(d)})}).listen(0);const u='http://localhost:'+srv.address().port+'/';
const b=await chromium.launch();
for(const [name,dev] of [['phone','iPhone 13'],['ipad','iPad (gen 7)']]){const {defaultBrowserType,...d}=devices[dev];const c=await b.newContext({...d});const p=await c.newPage().then(async(q_)=>{await q_.addInitScript(NOSPLASH);return q_});p.on('pageerror',e=>ok(name+' page error '+e.message,false));await p.goto(u);await p.waitForFunction(()=>window.playing!==undefined||typeof openBoard==='function');
 await p.evaluate(()=>{from='path';openBoard('p:60');go('play');if(view()==='play')render()});await p.waitForTimeout(400);
 ok(name+' board is touch-action none',await p.evaluate(()=>{const e=document.querySelector('.board svg polygon[data-i]');return getComputedStyle(e).touchAction==='none'&&getComputedStyle(document.querySelector('.board')).touchAction==='none'}));
 const g=await p.evaluate(()=>{const r=document.querySelector('.board').getBoundingClientRect();const L=playing.b.geo.c.map((_,i)=>i).filter(i=>!stuck(i));const e=polys[L[0]].getBoundingClientRect();return{x:e.x+e.width/2,y:e.y+e.height/2,top:r.top,bottom:r.bottom}});
 // real touch events: the browser must not scroll or overscroll the page
 const cdp=await c.newCDPSession(p);
 for(const [dx,dy] of [[0,160],[0,-160],[160,0],[-160,0],[120,120]]){
  await cdp.send('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:g.x,y:g.y}]});
  for(let k=1;k<=8;k++)await cdp.send('Input.dispatchTouchEvent',{type:'touchMove',touchPoints:[{x:g.x+dx*k/8,y:g.y+dy*k/8}]});
  const mid=await p.evaluate(()=>({sy:scrollY,sx:scrollX,drag:!!drag&&drag.moved,top:document.querySelector('.board').getBoundingClientRect().top}));
  await cdp.send('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]});
  ok(name+' drag '+dx+','+dy+': page stays put',mid.sy===0&&mid.sx===0&&Math.abs(mid.top-g.top)<1);
 }
 // a touch that starts on a gap or a fixed tile must not pull the page either
 const ev=await p.evaluate(()=>{const box=document.querySelector('.board');const t=new Touch({identifier:1,target:box,clientX:5,clientY:box.getBoundingClientRect().top+5});const e=new TouchEvent('touchmove',{touches:[t],cancelable:true,bubbles:true});box.dispatchEvent(e);return e.defaultPrevented});
 ok(name+' touch on the board never scrolls the page',ev);
 await c.close();}
await b.close();srv.close()})();
