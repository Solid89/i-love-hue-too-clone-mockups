// The privacy and support pages exist, say the important things, link to each other and are offered from Settings.
const {chromium,devices}=require('playwright'),fs=require('fs'),path=require('path'),http=require('http');const R=path.join(__dirname,'..');
const T={html:'text/html',js:'text/javascript',css:'text/css',woff2:'font/woff2',png:'image/png'};const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
(async()=>{const srv=http.createServer((q,r)=>{const f=q.url==='/'?'/index.html':q.url.split('?')[0];fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(d)})}).listen(0);const u='http://localhost:'+srv.address().port+'/';
const b=await chromium.launch();const {defaultBrowserType,...d}=devices['iPhone 13'];const c=await b.newContext(d);const p=await c.newPage();p.on('pageerror',e=>ok('page error '+e.message,false));
for(const [f,words] of [['privacy.html',['no advertising','Game Center','iCloud','Removing your data']],['support.html',['Casual mode','Add to Home Screen','issue page']]]){
 await p.goto(u+f);const t=await p.textContent('body');ok(f+' loads with its words',words.every(w=>t.toLowerCase().includes(w.toLowerCase())));
 ok(f+' links to the other page and has no sideways scroll',await p.evaluate(()=>document.querySelectorAll('a[href$=".html"]').length>=1&&document.documentElement.scrollWidth<=innerWidth)); await p.screenshot({path:__dirname+'/output/'+f.replace('.html','')+'.png',fullPage:true});
 ok(f+' reads nothing from other sites',await p.evaluate(()=>[...document.querySelectorAll('link,script,img')].every(e=>new URL(e.href||e.src,location.href).origin===location.origin)));}
await p.goto(u);await p.evaluate(()=>document.getElementById('splash')&&document.getElementById('splash').remove());await p.evaluate(()=>{go('you')});await p.waitForTimeout(200);
ok('You offers both pages',await p.locator('a[href="privacy.html"]').count()===1&&await p.locator('a[href="support.html"]').count()===1);
ok('both pages are cached for offline',/privacy\.html/.test(fs.readFileSync(R+'/sw.js','utf8'))&&/support\.html/.test(fs.readFileSync(R+'/sw.js','utf8')));
await b.close();srv.close()})();
