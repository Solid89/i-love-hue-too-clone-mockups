// The tutorial: the trembling tile on level 1, How to play, and one-time cards that only show for new firsts.
const {chromium,devices}=require('playwright'),fs=require('fs'),path=require('path'),http=require('http');const R=path.join(__dirname,'..');
const T={html:'text/html',js:'text/javascript',css:'text/css',woff2:'font/woff2',png:'image/png'};const ok=(n,c)=>{console.log(c?'ok  ':'FAIL',n);if(!c)process.exitCode=1};
const m={exports:{}};new Function('module',fs.readFileSync(R+'/data.js','utf8')+fs.readFileSync(R+'/core.js','utf8'))(m);const M=m.exports;
ok('level 46 tip no longer promises a dot',!/dot/.test(M.TIPS[46])&&/never locked/.test(M.TIPS[46]));
ok('How to play has the sections we promised',['The goal','Moving tiles','Dotted tiles','Moves, target and stars','Undo, peek and place one','Pigments','Daily and weekend boards','Events','Streak and awards','Casual mode','Twists'].every((t,i)=>M.HOWTO[i]&&M.HOWTO[i][0]===t));
ok('twists section names all four twists',['Memory','Mirror','One pigment','Lantern'].every(t=>M.HOWTO[10][1].includes(t)));
// ---- the Swift app says the same words
const swift=fs.readFileSync(R+'/ios/Sources/MadderCore/Constants.swift','utf8');
const strs=(l)=>[...l.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(x=>x[1]);
const sw={};for(const l of swift.split('\n')){const w=l.match(/^\s*"(memory|mirror|single|lantern)": Twist\(name: "([^"]*)", tip: "([^"]*)"\)/);if(w)sw[w[1]]=[w[2],w[3]];}
const howIdx=swift.indexOf('public let HOWTO'),cardIdx=swift.indexOf('public let CARD_TEXT');
const howLines=swift.slice(howIdx,cardIdx).split('\n').filter(l=>/^\s*\("/.test(l));
const swiftHow=howLines.map(l=>strs(l));
swiftHow[10]=[swiftHow[10][0],'Now and then a board plays differently. '+['memory','mirror','single','lantern'].map(k=>sw[k][0]+': '+sw[k][1]).join(' ')];
ok('Swift How to play says the same as the web, section by section',JSON.stringify(swiftHow)===JSON.stringify(M.HOWTO));
const cards={};for(const l of swift.slice(cardIdx).split('\n')){const c=l.match(/^\s*"(\w+)": \[/);if(c)cards[c[1]]=strs(l.slice(l.indexOf('[')));}
ok('Swift one-time cards say the same as the web',JSON.stringify(cards)===JSON.stringify(M.CARDS));
const tipLines=swift.slice(swift.indexOf('public let TIP_TEXT'),swift.indexOf('public let OLD_OPENS')).split('\n').map(l=>l.match(/^\s*(\d+): "(.*)"[,\]]*\s*$/)).filter(Boolean);
ok('Swift level tips match the web tips',tipLines.length>=14&&tipLines.every(([,n,x])=>M.TIPS[+n]===x.replace(/\\"/g,'"')));
(async()=>{const srv=http.createServer((q,r)=>{const f=q.url==='/'?'/index.html':q.url.split('?')[0];fs.readFile(path.join(R,f),(e,d)=>{r.writeHead(e?404:200,{'content-type':T[f.split('.').pop()]||'text/plain'});r.end(d)})}).listen(0);const u='http://localhost:'+srv.address().port+'/';
const b=await chromium.launch();const {defaultBrowserType,...d}=devices['iPhone 13'];
const fresh=async(opt={})=>{const c=await b.newContext({...d,...opt});const p=await c.newPage();p.on('pageerror',e=>ok('page error '+e.message,false));await p.goto(u);await p.evaluate(()=>document.getElementById('splash')&&document.getElementById('splash').remove());return p};
const solve=(p)=>p.evaluate(()=>{for(let i=0;i<300&&!playing.done;i++)swap(...helpMove(playing.b,playing.p));settle()});
// ---- level 1: one tile trembles, and settles when grabbed
let p=await fresh();await p.evaluate(()=>{from='path';openBoard('p:1');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
ok('exactly one tile trembles on level 1',await p.locator('polygon.wobble').count()===1);
ok('it is a tile that needs moving',await p.evaluate(()=>{const i=+document.querySelector('polygon.wobble').dataset.i;return !inPlace(playing.b,playing.p,i)&&!stuck(i)}));
ok('and it really animates',await p.evaluate(()=>getComputedStyle(document.querySelector('polygon.wobble')).animationName==='wobble'));
await p.evaluate(()=>{const e=document.querySelector('polygon.wobble').getBoundingClientRect();window._c=[e.x+e.width/2,e.y+e.height/2]});const [cx,cy]=await p.evaluate(()=>window._c);
await p.mouse.move(cx,cy);await p.mouse.down();await p.waitForTimeout(100);
ok('it settles once you grab it',await p.locator('polygon.wobble').count()===0);await p.mouse.up();
// level 2 keeps its old pulse, no trembling
await p.evaluate(()=>{me().done['p:1']=1;save();openBoard('p:2');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
ok('level 2 does not tremble',await p.locator('polygon.wobble').count()===0);
// reduced motion: no animation, an outline instead
const c2=await b.newContext({...d,reducedMotion:'reduce'});const q=await c2.newPage();await q.goto(u);await q.evaluate(()=>document.getElementById('splash')&&document.getElementById('splash').remove());
await q.evaluate(()=>{from='path';openBoard('p:1');go('play');if(view()==='play')render()});await q.waitForTimeout(300);
ok('reduced motion: outline, no animation',await q.evaluate(()=>{const e=document.querySelector('polygon.wobble');const s=getComputedStyle(e);return !!e&&s.animationName==='none'&&parseFloat(s.strokeWidth)>=5}));
// ---- How to play from You
p=await fresh();await p.evaluate(()=>{me().open=true;go('you')});await p.waitForTimeout(200);
ok('You offers How to play',await p.locator('button[data-nav="how"]').count()===1);
await p.click('button[data-nav="how"]');await p.waitForTimeout(300);
ok('How to play shows all 11 sections',await p.locator('.cards .note').count()===11);
ok('How to play has no sideways scroll',await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
await p.screenshot({path:__dirname+'/output/howto.png',fullPage:true});
await p.click('button[data-nav="you"]');await p.waitForTimeout(200);ok('Back to You works',(await p.textContent('h1')).length>0&&await p.locator('button[data-nav="how"]').count()===1);
// ---- cards: daily (new player vs returning)
p=await fresh();await p.evaluate(()=>{const pl=me();for(let i=1;i<=45;i++)pl.done['p:'+i]=8;save();go('today')});await p.waitForTimeout(300);
ok('daily card shows for a first daily board',await p.locator('#pop').count()===1&&(await p.textContent('#pop')).includes('Daily boards'));
await p.click('#popok');ok('Got it closes it and saves it',await p.locator('#pop').count()===0&&await p.evaluate(()=>me().seen.daily===1));
await p.reload();await p.evaluate(()=>document.getElementById('splash')&&document.getElementById('splash').remove());await p.evaluate(()=>go('path'));await p.evaluate(()=>go('today'));await p.waitForTimeout(300);ok('and does not come back',await p.locator('#pop').count()===0);
p=await fresh();await p.evaluate(()=>{const pl=me();for(let i=1;i<=45;i++)pl.done['p:'+i]=8;pl.done['d:2026-12-01:quick']=5;save();go('today')});await p.waitForTimeout(300);
ok('no daily card for someone who already played one',await p.locator('#pop').count()===0);
// event card
p=await fresh();await p.evaluate(()=>{const pl=me();for(let i=1;i<=75;i++)pl.done['p:'+i]=8;save();go('event')});await p.waitForTimeout(300);
ok('event card shows for a first visit',await p.locator('#pop').count()===1&&(await p.textContent('#pop')).includes('Events'));
p=await fresh();await p.evaluate(()=>{const pl=me();for(let i=1;i<=75;i++)pl.done['p:'+i]=8;pl.done['e:x:1:1']=4;save();go('event')});await p.waitForTimeout(300);
ok('no event card for someone who already did one',await p.locator('#pop').count()===0);
// star and pigment cards on the first wins
p=await fresh();await p.evaluate(()=>{from='path';openBoard('p:1');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await solve(p);await p.waitForTimeout(2200);
const star1=await p.evaluate(()=>({star:Object.keys(me().star).length}));
ok('first win: star card if a star was earned, else none',star1.star===1?(await p.locator('#pop').count()===1&&(await p.textContent('#pop')).includes('first star')):await p.locator('#pop').count()===0);
if(star1.star===1){await p.click('#popok');}
await p.evaluate(()=>{me().done['p:2']=3;me().star['p:2']=1;save();from='path';openBoard('p:3');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await solve(p);await p.waitForTimeout(2200);
const g=await p.evaluate(()=>({got:playing.got.length,found:Object.keys(me().found).length}));
ok('level 3 gives a first pigment, with its card',g.got>0&&await p.locator('#pop').count()===1&&(await p.textContent('#pop')).includes('A pigment for your shelf'));
// a returning player who already has pigments and stars sees neither
p=await fresh();await p.evaluate(()=>{const pl=me();pl.found['0']='2026-12-01';pl.found['1']='2026-12-01';pl.star['p:1']=1;pl.star['p:2']=1;save();from='path';openBoard('p:4');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await solve(p);await p.waitForTimeout(2200);ok('no first-time cards for a returning player',await p.locator('#pop').count()===0);
// stuck card: too many moves, no help; helpers count as knowing it
p=await fresh();await p.evaluate(()=>{from='path';openBoard('p:2');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await p.evaluate(()=>{const t=target(playing.b);const loose=[...Array(playing.b.n).keys()].filter(i=>!stuck(i));for(let k=0;k<2*t&&!playing.done;k++){swap(loose[0],loose[1]);} });await p.waitForTimeout(1200);
ok('stuck card after twice the target',await p.locator('#pop').count()===1&&(await p.textContent('#pop')).includes('Stuck?'));
p=await fresh();await p.evaluate(()=>{me().seen={stuck:1};from='path';openBoard('p:2');go('play');if(view()==='play')render()});await p.waitForTimeout(300);
await p.evaluate(()=>{const t=target(playing.b);const loose=[...Array(playing.b.n).keys()].filter(i=>!stuck(i));for(let k=0;k<2*t&&!playing.done;k++){swap(loose[0],loose[1]);} });await p.waitForTimeout(1200);
ok('no stuck card once seen',await p.locator('#pop').count()===0);
await b.close();srv.close()})();
