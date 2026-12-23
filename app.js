// Screens and touch handling.
const $=(s,r=document)=>r.querySelector(s), app=$('#app');
const esc=(s)=>String(s).replace(/[&<>"']/g,(c)=>'&#'+c.charCodeAt(0)+';');
let store=null, canSave=true, today=dayKey(), playing=null, from='path', shelfAt=null, shelfGroup=-1, corner=0, petalAll=false, chapOpen=null, installer=null, flash='';

function load(){ let d=null; try{ d=JSON.parse(localStorage.getItem(KEY)); }catch(_){ }
  if(!d||!d.players||!d.players[d.cur]) d={players:{p1:newPlayer('Me',today)},cur:'p1'};
  // Players from before the path existed keep everything they already had open.
  for(const p of Object.values(d.players)){ if(p.open===undefined) p.open=Object.keys(p.done).length>0; if(p.mix.size===undefined) p.mix.size=0; upgrade(p); }
  store=d; try{ localStorage.setItem(KEY+':t','1'); localStorage.removeItem(KEY+':t'); }catch(_){ canSave=false; } }
const me=()=>store.players[store.cur];
function save(){ try{ localStorage.setItem(KEY,JSON.stringify(store)); }catch(_){ canSave=false; } }
const standalone=()=>matchMedia('(display-mode: standalone)').matches||navigator.standalone===true;

// ---- drawing
// A wide board turns sideways when the space for it is tall.
function pts(q,W,turn){ let s=''; for(let i=0;i<q.length;i+=2) s+=(turn?(W.h-q[i+1])+','+q[i]:q[i]+','+q[i+1])+' '; return s; }
function mosaic(b,p,turn,dots){ const S=b.geo.S,w=turn?S.h:S.w,h=turn?S.w:S.h; let s=`<svg viewBox="-6 -6 ${w+12} ${h+12}" aria-hidden="true">`;
  S.t.forEach((q,i)=>{ const c=b.cols[p?p[i]:i]; s+=`<polygon points="${pts(q,S,turn)}" fill="${c}" stroke="${c}" stroke-width="1.5"/>`; });
  return s+'</svg>'; }
const hat=(c,open)=>`<svg viewBox="-6 -6 ${HAT.w+12} ${HAT.h+12}" aria-hidden="true"><polygon points="${pts(HAT.t,HAT)}" fill="${c}" ${open?'stroke="#6a6a6a" stroke-width="3" stroke-dasharray="12 10"':''}/></svg>`;
const preview={};
function look(id){ const pl=me(),b=board(id); if(id in pl.done&&!pl.prog[id]) return null; if(pl.prog[id]) return pl.prog[id].p; return preview[id]||(preview[id]=shuffled(b)); }
const wide=()=>innerWidth>=820;
function mini(id,label,sub){ const b=board(id),done=id in me().done; return `<button class="mini" data-go="${id}" aria-label="${label}. ${sub||(done?'Finished':'Open')}"><span class="pic">${mosaic(b,look(id),false)}</span><span><b>${label}</b>${sub?'<br>'+sub:''}</span></button>`; }
const TABS=[['path','Path'],['today','Today'],['event','Event'],['shelf','Shelf'],['mix','Mix'],['you','You']];
function frame(cur,html,cls=''){ app.innerHTML=`<nav aria-label="Main"><b>Madder</b><div>${TABS.filter(([k])=>tabOpen(me(),k)).map(([k,t])=>`<button data-nav="${k}" ${k===cur?'aria-current="page"':''}>${t}</button>`).join('')}</div></nav><main class="${cls}">${html}</main>`; }
function skin(c){ document.body.className=c; const col=c==='night'?'#14152a':c==='g1'?'#0d0d0d':c==='g2'?'#ffffff':'#c9c9c9'; $('meta[name=theme-color]').content=col; }

// ---- screens
const VIEWS={
 path(){ skin(''); const pl=me(),d=pathDone(pl),all=d>=LAST,n=all?LAST:d+1,id=all?'n:'+(pl.endless+1):'p:'+n,b=board(id),S=b.geo.S,ch=LEVELS[n-1].ch,turn=!wide()&&S.w>S.h*1.05;
  const nextOpen=pl.open?null:Object.entries(OPENS).filter(([k])=>!isOpen(pl,k)).sort((a,c)=>a[1]-c[1])[0],what={shelf:'your shelf',mix:'the mixer',quick:'daily boards',event:'seasonal events',main:'the main daily board',long:'the long daily board'};
  const at=chapOpen??ch, chapters=CHAPTERS.map((c,k)=>{ const first=k*PER+1,fin=Array.from({length:PER},(_,i)=>('p:'+(first+i))in pl.done).filter(Boolean).length,on=k===at&&k<=ch,locked=k>ch;
   const head=`<button class="chead" data-chap="${k}" aria-expanded="${on}" ${locked?'disabled':''}><span class="dot" style="background:${locked?'transparent':c.stops[0]}"></span><b>${c.name}</b><span>${locked?'Levels '+first+' to '+(first+PER-1):fin+' of '+PER}</span></button>`; if(!on) return head;
   const cell=c&&Array.from({length:PER},(_,i)=>{ const m=first+i,done=('p:'+m)in pl.done,now=m===d+1,row=Math.floor(i/5)+1,x=row%2?i%5+1:5-i%5,col=hex(ramp(c.stops,i/(PER-1)));
     return `<button class="lv${done?' done':now?' now':''}" style="grid-area:${row}/${x};${done?`background:${col};color:${lab(col)[0]>.66?'#161616':'#fff'}`:''}" ${done||now?`data-go="p:${m}"`:'disabled'} aria-label="Level ${m}${done?', finished':now?', play next':', locked'}">${m}</button>`; }).join('');
   return head+`<div class="trail"><svg viewBox="0 0 100 300" preserveAspectRatio="none" aria-hidden="true"><path d="M10 50H90V150H10V250H90" fill="none" stroke="var(--line)" stroke-width="3" vector-effect="non-scaling-stroke"/></svg>${cell}</div>`; }).join('');
  frame('path',`<section class="col"><h1>${b.title}</h1><p class="b">${all?'You finished all '+LAST+' levels.':CHAPTERS[ch].name+', '+d+' of '+LAST+' levels finished'}</p>
   <button class="pic hero ph lvpic" data-go="${id}" aria-label="Play ${b.title}">${mosaic(b,look(id),turn)}</button><button class="btn fill" data-go="${id}">${pl.prog[id]?'Continue':d||all?'Play '+b.title.toLowerCase():'Start'}</button>
   ${!all&&endlessOpen(pl)?`<button class="btn" data-go="n:${pl.endless+1}">Play endless ${pl.endless+1}</button>`:''}${nextOpen?`<p>Finish level ${nextOpen[1]} to open ${what[nextOpen[0]]}.</p>`:''}<button class="pic hero dt" data-go="${id}" aria-label="Play ${b.title}">${mosaic(b,look(id),false)}</button></section>
   <section class="chaps">${chapters}${endlessOpen(pl)?'':`<button class="chead" disabled><span class="dot"></span><b>Endless</b><span>After level ${LAST}</span></button>`}</section>`); },
 today(){ skin(''); const pl=me(),hs=heroSize(pl),id='d:'+today+':'+hs,b=board(id),done=id in pl.done,ev=eventState(today),S=b.geo.S;
  const gift=dailyGift(pl,today),turn=!wide()&&S.w>S.h*1.05,days=[];
  for(let n=Math.max(dayNum(pl.since),dayNum(today)-7);n<dayNum(today);n++) days.push(numKey(n));
  const sz=(s)=>{ const i='d:'+today+':'+s; return mini(i,s==='quick'?'Quick':'Long',i in pl.done?'Done':board(i).n+' tiles'); };
  const rest=['quick','long'].filter((s)=>s!==hs&&isOpen(pl,s)); const all=['quick','main','long'].every((s)=>('d:'+today+':'+s)in pl.done);
  frame('today',`<section class="col"><h1>${dateText(today,{weekday:'long'})},<br>${dateText(today,{day:'numeric',month:'long'})}</h1>
   <button class="pic hero ph" data-go="${id}" aria-label="Open today's board">${mosaic(b,look(id),turn)}</button>
   <button class="btn fill" data-go="${id}">${done?'See today\u2019s board':pl.prog[id]?'Continue':'Play today\u2019s board'}</button>
   <p>${done?(all||gift<0?'All of today\u2019s pigments are on your shelf. New boards arrive at midnight.':isOpen(pl,'long')?'Finish the quick and long boards too, and you find one more pigment.':'A new board arrives at midnight.'):gift<0?'You have found every daily pigment.':'Finish it to find a new pigment for your shelf.'}</p>
   <p class="dt">${b.note}</p><div class="chips">${b.names.map((i)=>`<span class="chip"><span class="dot" style="background:${PIGMENTS[i][1]}"></span>${PIGMENTS[i][0]}</span>`).join('')}</div>
   ${rest.length?`<div class="two">${rest.map(sz).join('')}</div>`:''}${isOpen(pl,'long')?'':`<p>${hs==='quick'?'The main daily board opens after level '+OPENS.main+' on the path.':'The long daily board opens after level '+OPENS.long+' on the path.'}</p>`}${standalone()?'':'<button class="btn sm" data-nav="you">Put Madder on your phone</button>'}</section>
   <section class="big col"><button class="pic hero dt" data-go="${id}" aria-label="Open today's board">${mosaic(b,look(id),false)}</button>
   ${days.length?`<h2>Earlier this week</h2><div class="week">${days.reverse().map((k)=>mini('d:'+k+':'+hs,dateText(k,{weekday:'short',day:'numeric'}))).join('')}</div>`:''}
   ${!tabOpen(pl,'event')?'':`<button class="ev" data-nav="event"><b>${ev.e.name}</b><span>${ev.live?`${eventCount(pl,ev)} of 12 finished. Ends ${dateText(ev.ends,{day:'numeric',month:'long'})}.`:`Starts ${dateText(numKey(ev.start),{day:'numeric',month:'long'})}.`}</span></button>`}</section>`); },

 event(){ skin('night'); const pl=me(),ev=eventState(today),e=ev.e,word=e.id==='night'?'night':'day',c=eventCount(pl,ev);
  const next=[...Array(ev.open)].map((_,i)=>i+1).find((n)=>!(eventId(ev,n)in pl.done));
  const dim=lab('#1b1c36'); let rose='<svg viewBox="-75 -75 1150 1150" role="group" aria-label="Twelve petals, one for each board">';
  const tiles=ROSE.map(([n,k,q])=>{ const c0=ramp(e.stops,n/11),f=k/5,L=[c0[0]+.05-.1*(1-f)+((k*7+n*3)%3-1)*.014,c0[1]*(1+.15*f),c0[2]*(1+.15*f)],on=petalAll||eventId(ev,n+1)in pl.done,open=n<ev.open;
   return {hot:open&&!on,s:`<polygon class="petal" data-petal="${n+1}" points="${pts(q,{})}" fill="${on?hex(L):open?'#2f3160':hex(mix(dim,L,.28))}" stroke="${on?hex(L):open?'#fff':'#14152a'}" stroke-width="${on?1:open?3:1.5}" stroke-linejoin="round"/>`}; });
  rose+=tiles.sort((a,b)=>a.hot-b.hot).map((t)=>t.s).join('');
  for(let n=0;n<12;n++){ const a=Math.PI*(2*n+1.5)/12; rose+=`<text x="${Math.round(500+545*Math.sin(a))}" y="${Math.round(512-545*Math.cos(a))}" text-anchor="middle" font-size="36" font-weight="600" fill="${n<ev.open?'#fff':'#9a9cc0'}">${n+1}</text>`; }
  frame('event',`<section class="big"><div class="rose stick">${rose}</svg></div></section><section class="col"><h1>${e.name}</h1><p>${e.text}</p>
   <p class="b">${ev.live?`A new petal opens each ${word} until ${dateText(ev.last,{day:'numeric',month:'long'})}. The event closes at the end of ${dateText(ev.ends,{day:'numeric',month:'long'})}.`:`Opens ${dateText(numKey(ev.start),{day:'numeric',month:'long'})} and runs for two weeks.`}</p>
   ${ev.live?`<button class="btn fill" ${next?`data-go="${eventId(ev,next)}"`:'disabled'}>${next?'Play '+word+' '+next:c===12?'All twelve finished':'Next petal opens tomorrow'}</button>`:''}
   <button class="btn" data-act="petals" aria-pressed="${petalAll}">${petalAll?'Back to my progress':'See the whole rose'}</button>
   ${e.gifts.map((g,k)=>{ const p=PIGMENTS[pigIndex(g)],got=pigIndex(g)in pl.found; return `<div class="row" style="align-items:flex-start"><span class="dot" style="width:44px;height:44px;background:${p[1]}"></span><p><b style="color:var(--ink)">${g}</b> ${got?'is on your shelf.':'after '+GIFT_AT[k]+' petals.'}<br>${p[3]}</p></div>`; }).join('')}
   <p>Missed one? It waits for you until the event closes. These pigments come back next year.</p></section>`,'flip'); },

 shelf(){ skin(''); const pl=me(); if(shelfAt===null){ const f=Object.entries(pl.found).sort((a,b)=>a[1]<b[1]?1:-1); shelfAt=+f[0][0]; }
  const turn=!wide(),W=WALL,p=PIGMENTS[shelfAt],got=shelfAt in pl.found,ev=EVENT_OF[shelfAt];
  const cells=W.t.map((q,i)=>{ const k=W.a[i],g=k in pl.found,s=k===shelfAt; return {s,h:`<polygon data-pig="${k}" style="cursor:pointer" points="${pts(q,W,turn)}" fill="${g?PIGMENTS[k][1]:'#bdbdbd'}" stroke="${s?'#161616':g?PIGMENTS[k][1]:'#a0a0a0'}" stroke-width="${s?8:1.5}" stroke-linejoin="round" opacity="${s||shelfGroup<0||PIGMENTS[k][2]===shelfGroup?1:.18}"/>`}; }).sort((a,b)=>a.s-b.s).map((c)=>c.h).join('');
  const when=pl.found[shelfAt];
  frame('shelf',`<section class="big col"><div class="wall stick"><svg viewBox="-8 -8 ${(turn?W.h:W.w)+16} ${(turn?W.w:W.h)+16}" role="group" aria-label="Your pigments, one per tile">${cells}</svg></div>
   <div class="filters">${['All','Earth and mineral','Plant and animal','Made by people'].map((t,i)=>`<button class="btn sm" data-group="${i-1}" aria-pressed="${shelfGroup===i-1}">${t}</button>`).join('')}</div></section>
   <section class="col phonefirst2"><p class="b">${Object.keys(pl.found).length} of ${PIGMENTS.length} found</p><div class="col detail"><div class="hat">${hat(got?p[1]:'#bdbdbd',!got)}</div><div class="col" style="gap:8px"><h1 class="pname">${p[0]}</h1>
   <p>${got?p[3]:'Its color and story stay hidden until you find it.'}</p><p class="b">${got?(when?'Found '+dateText(when,{day:'numeric',month:'long',year:'numeric'}):'You started with this one'):ev?`Only in ${ev.name}, from ${ev.d} ${dateText('2024-'+pad(ev.m)+'-01',{month:'long'})}`:'Turns up in daily boards'}</p></div></div>
   ${got?'<button class="btn fill push" data-act="mixwith">Mix a board with it</button>':ev?'<button class="btn push" data-nav="event">See the event</button>':''}</section>`,'flip'); },

 mix(){ skin(''); const pl=me(),m=pl.mix,id='x:'+m.shape+':'+m.cs.join(',')+(m.size===1?'':':'+m.size),b=board(id),S=b.geo.S,mine=Object.keys(pl.found).map(Number).sort((x,y)=>{ const h=(i)=>{ const l=lab(PIGMENTS[i][1]); return (Math.atan2(l[2],l[1])+6.28)%6.28; }; return h(x)-h(y); });
  const pic=(t)=>mosaic(b,null,t);
  frame('mix',`<section class="col"><h1>Mix your own board</h1><p>Pick a corner, then a pigment from your shelf.</p><div class="pic hero ph">${pic(S.w>S.h*1.05)}</div>
   <div class="two" style="gap:10px">${m.cs.map((k,i)=>`<button class="slot" data-corner="${i}" aria-pressed="${corner===i}"><span class="dot" style="width:30px;height:30px;background:${PIGMENTS[k][1]}"></span>${PIGMENTS[k][0]}</button>`).join('')}</div>
   <div class="pigs">${mine.map((k)=>`<button class="sw" data-use="${k}" aria-label="${esc(PIGMENTS[k][0])}" aria-pressed="${m.cs[corner]===k}" style="background:${PIGMENTS[k][1]}"></button>`).join('')}</div>
   <h2>Tile shape</h2><div class="shapes">${Object.keys(SHAPES).filter((k)=>shapeOpen(pl,k)).map((k)=>{ const g=geo(k,0),S0=g.S,mid=g.c.map((c,i)=>[Math.hypot(c[0]-S0.w/2,c[1]-S0.h/2),i]).sort((a,c)=>a[0]-c[0]).slice(0,{hat:3,rhomb:9,seed:12,cairo:8,rose:28,brick:8,scale:8,floret:7,spiral:25,glass:9}[k]).map((x)=>S0.t[x[1]]),X=mid.flatMap((q)=>q.filter((_,i)=>!(i%2))),Y=mid.flatMap((q)=>q.filter((_,i)=>i%2)),x=Math.min(...X),y=Math.min(...Y),w=Math.max(Math.max(...X)-x,Math.max(...Y)-y);
    return `<button class="shape" data-shape="${k}" aria-pressed="${m.shape===k}"><svg viewBox="${x-w*.03} ${y-w*.03} ${w*1.06} ${w*1.06}" aria-hidden="true">${mid.map((q)=>`<polygon points="${pts(q,{})}" fill="none" stroke="#161616" stroke-width="${w*.03}" stroke-linejoin="round"/>`).join('')}</svg>${{hat:'Hat',rhomb:'Rhomb',seed:'Seed',cairo:'Cairo',rose:'Rose',brick:'Brick',scale:'Scale',floret:'Floret',spiral:'Spiral',glass:'Glass'}[k]}</button>`; }).join('')}</div>
   <h2>Size</h2><div class="filters">${['Small','Medium','Large'].map((t,i)=>`<button class="btn sm" data-size="${i}" aria-pressed="${m.size===i}">${t}</button>`).join('')}</div>
   <button class="btn fill" data-go="${id}">${pl.prog[id]?'Continue':'Shuffle and play'}</button></section><section class="big dt"><div class="stick">${pic(false)}</div></section>`); },

 you(){ skin(''); const pl=me(),ids=Object.keys(store.players),n=Object.keys(pl.done).length,ios=/iPhone|iPad|iPod/.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
  frame('you',`<h1>${esc(pl.name)}</h1><p class="b">${n} board${n===1?'':'s'} finished, ${Object.keys(pl.found).length} of ${PIGMENTS.length} pigments found</p>${flash?`<p class="b msg" role="status">${esc(flash)}</p>`:''}
   ${canSave?'':'<p class="b">This browser is not letting Madder save. Turn off private browsing, or open it from your Home Screen.</p>'}
   ${standalone()?'':`<section class="note"><h2>Put Madder on your Home Screen</h2><p>${ios?'In Safari, tap Share, then Add to Home Screen. Open Madder from its new icon and play there: the icon keeps its own progress, separate from Safari.':'In Chrome, open the menu and tap Add to Home screen or Install app. Then open Madder from its new icon.'} After it has opened once, it works with no internet.</p>${installer?'<button class="btn fill" data-act="install">Install Madder</button>':''}</section>`}
   <section class="note"><h2>Moving tiles</h2><div class="filters"><button class="btn sm" data-tap="0" aria-pressed="${!pl.tap}">Drag</button><button class="btn sm" data-tap="1" aria-pressed="${!!pl.tap}">Tap</button></div><p>${pl.tap?'Tap one tile, then another, to swap them. Dragging still works too.':'Drag a tile onto another to swap them.'}</p></section>
   <section class="note"><h2>Players on this device</h2><p>Each player has their own shelf and boards. Someone with their own phone doesn't need to be added here.</p>
   ${ids.map((k)=>`<button class="slot" data-player="${k}" aria-pressed="${k===store.cur}">${esc(store.players[k].name)}<span style="margin-left:auto;font-weight:400">${Object.keys(store.players[k].found).length} pigments</span></button>`).join('')}
   <label for="pname">Name</label><input id="pname" maxlength="24" autocomplete="off"><div class="two"><button class="btn sm" data-act="rename">Rename ${esc(pl.name)}</button><button class="btn sm" data-act="add">Add player</button></div></section>
   ${pl.open?'':`<section class="note"><h2>Skip the path</h2><p>Daily boards, events, the shelf and the mixer open as you finish levels. You can open them all now and still play the path.</p><button class="btn sm" data-act="openall">Open everything</button></section>`}
   <section class="note"><h2>Move or back up progress</h2><p>Progress lives on this device only. Copy your code and keep it somewhere safe, or load it on another phone. Loading adds to what is there and never removes anything.</p>
   <button class="btn sm" data-act="copy">Copy my code</button><label for="code">Load a code</label><textarea id="code" autocapitalize="off" autocorrect="off" spellcheck="false"></textarea><button class="btn sm" data-act="loadcode">Load into ${esc(pl.name)}</button></section>`,'one'); flash=''; },

 play(){ if(!playing) return go('path'); const pl=me(),b=playing.b; skin(['','g1','g2'][pl.bg]||''); const done=playing.done,got=playing.got;
  let side; if(done){ const next=nextBoard(); side=`<div class="col ${playing.fresh?'reward':''}">${got.length?got.map((i)=>`<div class="won"><div class="hat">${hat(PIGMENTS[i][1])}</div><h1>${PIGMENTS[i][0]}</h1></div><p>${PIGMENTS[i][3]}</p>`).join('')+`<p class="b">${got.length>1?'Both are':'It is'} on your shelf now.</p>`:`<h1>${playing.fresh?'Finished':b.title}</h1>`}<p>${playing.fresh?'Solved in '+playing.m+(playing.m===1?' move.':' moves.'):'Best: '+(pl.done[b.id]??playing.m)+(pl.done[b.id]===1?' move.':' moves.')}</p>${playing.news.map((t)=>`<p class="b">${t}</p>`).join('')}</div><div class="col push">${next?`<button class="btn fill" data-go="${next[0]}">${next[1]}</button>`:got.length?'<button class="btn fill" data-nav="shelf">See your shelf</button>':''}<button class="btn" data-act="again">Play it again</button></div>`; }
  else side=`<h1 class="dt">${b.title}</h1>${b.level?(b.tip?`<p class="b tip">${b.tip}</p>`:''):`<p class="dt">${pl.tap?'Tap one tile, then another, to swap them.':'Drag a tile onto another to swap them.'} Dotted tiles are already right.</p>`}<p class="b dt" id="mv"></p>
   ${b.level&&b.level<3?'':`<div class="row sp push${b.level&&b.level<11?' gone':''}"><h2>Background</h2><div class="row" style="gap:18px;padding:4px 6px">${['Gray','Black','White'].map((t,i)=>`<button class="sw" data-bg="${i}" aria-label="${t} background" aria-pressed="${pl.bg===i}" style="background:${['#c9c9c9','#0d0d0d','#fff'][i]}"></button>`).join('')}</div></div>
   <div class="two" style="gap:10px"><button class="btn sm" id="peek">Hold to peek</button><button class="btn sm" data-act="place">Place one</button></div><button class="btn sm dt" data-act="again">Shuffle again</button>`}`;
  app.innerHTML=`<main class="play"><div class="row sp ph"><h2 style="font-size:24px">${b.title}</h2><b id="mv2"></b><button class="btn sm" data-act="close">Close</button></div><div class="board" id="board"></div><section class="col side"><button class="btn sm dt" style="align-self:flex-end" data-act="close">Close</button>${side}</section></main>`;
  drawBoard(); }
};
function nextBoard(){ const pl=me(),a=playing.b.id.split(':'); if(a[0]==='p'){ const n=+a[1]+1; return n>LAST?['n:'+(pl.endless+1),'Play endless']:n<=pathDone(pl)+1?['p:'+n,'Next level']:null; }
  if(a[0]==='n') return ['n:'+(pl.endless+1),'Next board'];
  if(a[0]==='d') for(const s of['main','quick','long']){ const i='d:'+a[1]+':'+s; if(isOpen(pl,s)&&!(i in pl.done)) return [i,s==='main'?'Play the main board':'Play the '+s+' board']; }
  if(a[0]==='e'){ const ev=eventState(today); if(ev.live&&isOpen(pl,'event')) for(let n=1;n<=ev.open;n++) if(!(eventId(ev,n)in pl.done)) return [eventId(ev,n),'Play '+(ev.e.id==='night'?'night ':'day ')+n]; } return null; }

// ---- the board in play
let svg,polys=[],liftEl,turn=false,sel=-1,drag=null,peek=false;
function drawBoard(){ const box=$('#board'); if(!box) return; const b=playing.b,S=b.geo.S,r=box.getBoundingClientRect(); if(!playing.pop) turn=Math.abs(S.w/S.h-1)>.05&&(S.w>S.h)!==(r.width>r.height);
  const w=turn?S.h:S.w,h=turn?S.w:S.h; sel=-1; drag=null; peek=false;
  box.innerHTML=`<svg viewBox="-6 -6 ${w+12} ${h+12}" role="img" aria-label="Puzzle board with ${b.n} tiles">${S.t.map((q,i)=>`<polygon data-i="${i}" points="${pts(q,S,turn)}" stroke-width="1.5"/>`).join('')}<g id="dots" pointer-events="none"></g><polygon id="aim" pointer-events="none" fill="none" stroke="var(--ink)" stroke-width="7" stroke-linejoin="round" visibility="hidden"/><polygon id="lift" pointer-events="none" stroke="var(--ink)" stroke-width="7" stroke-linejoin="round" visibility="hidden"/></svg>`;
  svg=box.firstChild; polys=[...svg.querySelectorAll('[data-i]')]; liftEl=$('#lift');
  svg.onpointerdown=down; svg.onpointermove=move; svg.onpointerup=up; svg.onpointercancel=()=>{ drag=null; paint(); }; const nudge=b.level<3&&!playing.done; dots(); if(nudge&&!playing.m) polys.forEach((e,i)=>{ if(!stuck(i)) e.classList.add('nudge'); }); paint();
  if(playing.pop){ playing.pop=false; const L=b.geo.c[playing.last||0]; polys.forEach((e,i)=>{ const c=b.geo.c[i]; e.style.animationDelay=Math.hypot(c[0]-L[0],c[1]-L[1])*.9+'ms'; e.classList.add('pop'); }); } }
// Early levels also pin a tile, with a dot, as soon as it lands in the right place.
const stuck=(i)=>playing.b.fix.includes(i)||(playing.b.lock&&inPlace(playing.b,playing.p,i));
function dots(){ const b=playing.b,S=b.geo.S; let s=''; if(!playing.done) for(let i=0;i<b.n;i++) if(stuck(i)){ const c=b.geo.c[i],x=turn?S.h-c[1]:c[0],y=turn?c[0]:c[1]; s+=`<circle cx="${x}" cy="${y}" r="${b.n<21?14:b.fix.length>12?7:9}" fill="${b.labs[i][0]>.45?'#161616':'#fff'}"/>`; }
  $('#dots').innerHTML=s; polys.forEach((e,i)=>e.setAttribute('class',stuck(i)?'fix':'tile')); }
function paint(){ const b=playing.b,off=drag&&drag.moved?drag.i:-1,a=drag?drag.i:sel;
  polys.forEach((e,i)=>{ const c=i===off?'var(--g)':b.cols[peek?i:playing.p[i]]; if(e._c!==c){ e._c=c; e.style.fill=c; e.style.stroke=c; } });
  if(a>=0&&!peek&&!playing.done){ liftEl.setAttribute('points',polys[a].getAttribute('points')); liftEl.style.fill=b.cols[playing.p[a]]; liftEl.setAttribute('transform',`translate(${drag?drag.dx:0} ${drag?drag.dy:0})`); liftEl.setAttribute('visibility','visible'); } else liftEl.setAttribute('visibility','hidden');
  const aim=$('#aim'),j=drag&&drag.moved?drag.over:-1; if(j>=0){ aim.setAttribute('points',polys[j].getAttribute('points')); aim.setAttribute('visibility','visible'); } else aim.setAttribute('visibility','hidden');
  for(const q of['#mv','#mv2']){ const m=$(q); if(m) m.textContent=playing.done?'':playing.m+(playing.m===1?' move':' moves'); } }
function down(e){ if(playing.done||drag) return; const i=+(e.target.dataset.i??-1); if(i<0||stuck(i)) return; e.preventDefault(); try{ svg.setPointerCapture(e.pointerId); }catch(_){ }
  const k=svg.getScreenCTM().a||1; drag={i,over:-1,id:e.pointerId,x:e.clientX,y:e.clientY,dx:0,dy:0,k,moved:false}; paint(); }
// The movable tile under the finger, or -1.
function under(e,i){ const t=document.elementFromPoint(e.clientX,e.clientY),j=t&&t.dataset&&t.dataset.i!==undefined?+t.dataset.i:-1; return j>=0&&j!==i&&!stuck(j)?j:-1; }
// Slides the other tile into the spot the dragged tile left.
function slide(to,from){ if(matchMedia('(prefers-reduced-motion: reduce)').matches||!polys[to].animate) return; const v=(i)=>{ const c=playing.b.geo.c[i],S=playing.b.geo.S; return turn?[S.h-c[1],c[0]]:c; },a=v(from),b=v(to),el=polys[to],g=el.cloneNode(); g.removeAttribute('data-i'); g.setAttribute('pointer-events','none'); svg.insertBefore(g,$('#dots')); el.style.visibility='hidden';
  const end=()=>{ g.remove(); el.style.visibility=''; },an=g.animate([{transform:`translate(${a[0]-b[0]}px,${a[1]-b[1]}px)`},{transform:'none'}],{duration:220,easing:'ease-out'}); an.onfinish=an.oncancel=end; }
function move(e){ if(!drag||e.pointerId!==drag.id) return; const dx=e.clientX-drag.x,dy=e.clientY-drag.y; if(Math.hypot(dx,dy)>8) drag.moved=true; drag.dx=dx/drag.k; drag.dy=dy/drag.k; drag.over=drag.moved?under(e,drag.i):-1; paint(); }
function up(e){ if(!drag||e.pointerId!==drag.id) return; const d=drag; drag=null; if(!d.moved){ if(!me().tap) return paint(); if(sel>=0&&sel!==d.i) return swap(sel,d.i); sel=sel===d.i?-1:d.i; return paint(); }
  const j=under(e,d.i); sel=-1; if(j>=0){ swap(d.i,j); if(!playing.done) slide(d.i,j); return; } paint(); }
function swap(a,b){ const P=playing.p; [P[a],P[b]]=[P[b],P[a]]; playing.m++; playing.last=b; sel=-1; if(navigator.vibrate) try{ navigator.vibrate(8); }catch(_){ }
  const pl=me(),id=playing.b.id; if(solved(playing.b,P)){ playing.p=P.map((_,i)=>i); const was=pathDone(pl); playing.got=finish(pl,id,playing.m,today); const now=pathDone(pl); playing.news=now>was&&!pl.open?[...(OPEN_TEXT[now]&&!(pl.had&&Object.keys(OPENS).some((k)=>OPENS[k]===now&&pl.had[k]))?[OPEN_TEXT[now]]:[]),...Object.keys(NEW_SHAPES).filter((k)=>NEW_SHAPES[k]===now&&isOpen(pl,'mix')&&!['hat','rhomb','seed','cairo','rose'].includes(k)).map((k)=>SHAPE_NAMES[k]+(/s$/.test(SHAPE_NAMES[k])&&k!=='glass'?' are':' is')+' in the mixer now.')]:[]; if(now>was) chapOpen=null; playing.done=playing.fresh=playing.pop=true; if(playing.got.length) shelfAt=playing.got[0]; save(); VIEWS.play(); return; }
  pl.prog[id]={p:P.slice(),m:playing.m,d:dayNum(today)}; save(); dots(); paint(); }
function openBoard(id,again){ const pl=me(),b=board(id),q=pl.prog[id],done=(id in pl.done||b.endless<=pl.endless)&&!q&&!again,ok=q&&q.p.length===b.n&&!again;
  playing={b,p:done?b.cols.map((_,i)=>i):ok?q.p.slice():(!again&&preview[id])||shuffled(b),m:ok?q.m:0,done,got:[],news:[],fresh:false}; delete preview[id]; if(again) delete pl.prog[id]; save(); }

// ---- moving between screens
const view=()=>{ const v=location.hash.slice(1); const home=pathDone(me())<LAST||!tabOpen(me(),'today')?'path':'today'; return VIEWS[v]&&tabOpen(me(),v)?v:home; };
function render(){ const v=view(); if(v!=='play') playing=null; VIEWS[v](); }
function go(v){ if(view()===v) render(); else location.hash=v; }
function keep(){ const m=$('main'),y=m?m.scrollTop:0; render(); const n=$('main'); if(n) n.scrollTop=y; }
app.addEventListener('click',(e)=>{ const t=e.target.closest('[data-nav],[data-go],[data-act],[data-pig],[data-group],[data-corner],[data-use],[data-shape],[data-size],[data-player],[data-bg],[data-tap],[data-chap],[data-petal]'); if(!t||t.disabled) return; const d=t.dataset,pl=me();
  if(d.nav){ if(d.nav==='shelf'&&!playing) shelfAt=null; go(d.nav); }
  else if(d.go){ const v=view(); if(v!=='play') from=v; openBoard(d.go); go('play'); }
  else if(d.petal){ const ev=eventState(today),n=+d.petal; if(ev.live&&n<=ev.open){ from='event'; openBoard(eventId(ev,n)); go('play'); } }
  else if(d.pig){ shelfAt=+d.pig; keep(); } else if(d.group){ shelfGroup=+d.group; keep(); }
  else if(d.corner){ corner=+d.corner; keep(); } else if(d.use){ pl.mix.cs[corner]=+d.use; save(); keep(); } else if(d.size){ pl.mix.size=+d.size; save(); keep(); } else if(d.shape){ pl.mix.shape=d.shape; save(); keep(); }
  else if(d.player){ store.cur=d.player; shelfAt=null; chapOpen=null; for(const k in preview) delete preview[k]; save(); keep(); }
  else if(d.chap){ const k=+d.chap,cur=chapOpen??LEVELS[Math.min(pathDone(pl),LAST-1)].ch; chapOpen=k===cur?-1:k; keep(); }
  else if(d.tap){ pl.tap=d.tap==='1'; save(); keep(); }
  else if(d.bg){ pl.bg=+d.bg; save(); render(); }
  else act(d.act,pl); });
function act(a,pl){
  if(a==='close') go(from); else if(a==='again'){ openBoard(playing.b.id,true); render(); }
  else if(a==='place'){ const P=playing.p,b=playing.b,i=P.findIndex((_,k)=>!inPlace(b,P,k)); if(i>=0) swap(P.indexOf(i),i); }
  else if(a==='openall'){ pl.open=true; save(); flash='Everything is open.'; render(); }
  else if(a==='petals'){ petalAll=!petalAll; keep(); }
  else if(a==='mixwith'){ pl.mix.cs[corner]=shelfAt; save(); go('mix'); }
  else if(a==='install'&&installer){ installer.prompt(); installer=null; }
  else if(a==='rename'||a==='add'){ const n=$('#pname').value.trim(); if(!n){ $('#pname').focus(); return; } if(a==='rename') pl.name=n; else { let k=2; while(store.players['p'+k]) k++; store.players['p'+k]=newPlayer(n,today); store.cur='p'+k; shelfAt=null; } save(); flash=a==='add'?n+' is playing now.':''; keep(); }
  else if(a==='copy'){ const c=packCode(pl),show=()=>{ const x=$('#code'); x.value=c; x.focus(); x.select(); }; (navigator.clipboard?navigator.clipboard.writeText(c):Promise.reject()).then(()=>{ flash='Code copied. Paste it into a note or a message to yourself.'; render(); },show); }
  else if(a==='loadcode'){ try{ const n=mergeInto(pl,readCode($('#code').value)); save(); shelfAt=null; flash=n?`Loaded. ${n} more pigment${n===1?'':'s'} on the shelf.`:'Loaded. Your shelf already had all of those pigments.'; render(); }catch(_){ flash='That code did not work. Copy the whole code, from MADDER1 to the end.'; render(); } } }
const peekOn=(v)=>{ if(playing&&!playing.done&&peek!==v){ peek=v; sel=-1; paint(); } };
app.addEventListener('pointerdown',(e)=>{ if(e.target.id==='peek'){ e.preventDefault(); peekOn(true); } });
for(const n of['pointerup','pointercancel','blur']) addEventListener(n,()=>peekOn(false));
app.addEventListener('keydown',(e)=>{ if(e.target.id==='peek'&&(e.key===' '||e.key==='Enter')){ e.preventDefault(); peekOn(true); } }); app.addEventListener('keyup',()=>peekOn(false));
app.addEventListener('contextmenu',(e)=>{ if(e.target.closest('.board,#peek')) e.preventDefault(); });
addEventListener('hashchange',render);
let rs; addEventListener('resize',()=>{ clearTimeout(rs); rs=setTimeout(()=>{ const f=document.activeElement; if(f&&/INPUT|TEXTAREA/.test(f.tagName)) return; if(view()==='play') drawBoard(); else keep(); },150); });
function newDay(){ const k=dayKey(); if(k!==today){ today=k; tidy(me(),today); save(); if(view()!=='play') render(); } }
addEventListener('visibilitychange',()=>{ if(!document.hidden) newDay(); }); setInterval(newDay,30000);
addEventListener('beforeinstallprompt',(e)=>{ e.preventDefault(); installer=e; if(view()==='you') keep(); });
load(); tidy(me(),today); save(); render();
if(navigator.storage&&navigator.storage.persist) navigator.storage.persist().catch(()=>{});
if('serviceWorker'in navigator) navigator.serviceWorker.register('sw.js').catch(()=>{});
