// Keeps a full copy of the game on the device so it opens with no internet.
// Change VERSION whenever any file changes.
const VERSION='madder-15';
const FILES=['./','index.html','privacy.html','support.html','style.css','data.js','core.js','app.js','font.woff2','manifest.webmanifest','icon-180.png','icon-192.png','icon-512.png'];
self.addEventListener('install',(e)=>e.waitUntil(caches.open(VERSION).then((c)=>c.addAll(FILES.map((f)=>new Request(f,{cache:'reload'})))).then(()=>self.skipWaiting())));
self.addEventListener('activate',(e)=>e.waitUntil(caches.keys().then((k)=>Promise.all(k.filter((n)=>n.startsWith('madder-')&&n!==VERSION).map((n)=>caches.delete(n)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',(e)=>{ if(e.request.method!=='GET'||new URL(e.request.url).origin!==location.origin) return;
  e.respondWith(caches.open(VERSION).then((c)=>c.match(e.request,{ignoreSearch:true}).then((r)=>r||fetch(e.request).catch(()=>e.request.mode==='navigate'?c.match('index.html'):Response.error())))); });
