// Screens and touch handling.
const $=(s,r=document)=>r.querySelector(s), app=$('#app');
const esc=(s)=>String(s).replace(/[&<>"']/g,(c)=>'&#'+c.charCodeAt(0)+';');
let store=null, canSave=true, today=dayKey(), playing=null, from='path', shelfAt=null, shelfGroup=-1, corner=0, petalAll=false, chapOpen=null, installer=null, flash='', shelfTab='pigs', galKind='', galMore=24;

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
function look(id){ const pl=me(),b=myBoard(pl,id); if((id in pl.done||id[0]==='n'&&+id.slice(2)<=pl.endless)&&!pl.prog[id]) return null; if(pl.prog[id]&&fits(b,pl.prog[id].p)) return pl.prog[id].p; return preview[id]||(preview[id]=shuffled(b)); }
const wide=()=>innerWidth>=820;
function mini(id,label,sub){ const b=board(id),done=id in me().done; return `<button class="mini" data-go="${id}" aria-label="${label}. ${sub||(done?'Finished':'Open')}"><span class="pic">${mosaic(b,look(id),false)}</span><span><b>${label}</b>${sub?'<br>'+sub:''}</span></button>`; }
const TABS=[['path','Path'],['today','Today'],['event','Event'],['shelf','Shelf'],['mix','Mix'],['you','You']];
function frame(cur,html,cls=''){ app.innerHTML=`<nav aria-label="Main"><b>Madder</b><div>${TABS.filter(([k])=>tabOpen(me(),k)).map(([k,t])=>`<button data-nav="${k}" ${k===cur?'aria-current="page"':''}>${t}</button>`).join('')}</div></nav><main class="${cls}">${html}</main>`; }
const STAR='<svg class="star" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 1.8l3.1 6.6 7.2.9-5.3 5 1.4 7.1L12 17.9l-6.4 3.5L7 14.3l-5.3-5 7.2-.9z" fill="currentColor"/></svg>';
const stars=(pl)=>Object.keys(pl.star).length;
function skin(c,bg){ const B=bg===undefined?null:BGS[bg]||BGS[0],dark=B&&lab(B[1])[0]<.6; if(B) c=dark?'g1':bg===0?'':'g2'; document.body.className=c;
  const st=document.body.style; for(const k of['--g','--sub','--line']) st.removeProperty(k); if(B&&bg>2){ st.setProperty('--g',B[1]); st.setProperty('--sub',dark?'#dcdcdc':'#454545'); st.setProperty('--line',dark?'#a2a2a2':'#777'); }
  const col=B?B[1]:c==='night'?'#14152a':'#c9c9c9'; $('meta[name=theme-color]').content=col; }

// ---- screens
const jar=(pl,on)=>on?`<div class="jar" role="img" aria-label="Pigment jar, ${pl.jar} of ${JAR} full"><span>${Array.from({length:JAR},(_,i)=>`<i class="${i<pl.jar?'in':''}"></i>`).join('')}</span></div><p>Pigment jar: ${pl.jar} of ${JAR}. Each daily, weekend or endless board adds one. Fill it to find a pigment.</p>`:hidden(pl).length?'<p>The rest of your pigments are waiting on the path.</p>':'';
const longDay=(k)=>dateText(k,{weekday:'long',day:'numeric',month:'long'});
function weekendCard(pl){ const w=weekendState(today),c=weekendCount(pl,w); return `<button class="ev wk" data-nav="event"><b>Weekend: ${TWISTS[w.tw].name}</b><span>${w.live?(c===3?'All three finished.':`${c} of 3 finished. Ends ${longDay(w.sun)}.`):`Starts ${longDay(w.sat)}.`}</span></button>`; }
function weekendPart(pl){ const w=weekendState(today); return `<section class="note"><h2>Weekend: ${TWISTS[w.tw].name}</h2><p>${TWISTS[w.tw].tip}</p>${w.live?`<div class="three">${[1,2,3].map((n)=>mini(weekendId(w,n),'Board '+n,weekendId(w,n)in pl.done?'Done':room(myBoard(pl,weekendId(w,n)))+' to sort')).join('')}</div><p>Ends at the end of ${longDay(w.sun)}.</p>`:`<p class="b">Three boards, from ${longDay(w.sat)}.</p>`}</section>`; }
const shelfTabs=()=>`<div class="filters">${[['pigs','Pigments'],['sets','Sets'],['awards','Awards'],['gallery','Gallery']].map(([k,t])=>`<button class="btn sm" data-stab="${k}" aria-pressed="${shelfTab===k}">${t}</button>`).join('')}</div>`;
const streakLine=(pl)=>{ const n=streak(pl,today); return n>0?`<p class="streak"><span class="tgt" aria-hidden="true">${n}</span><b>day streak. ${playedOn(pl,today)?'Today is done.':'Finish a board today to keep it.'}</b></p>`:''; };
function awardsView(pl){ const list=achievements(pl),got=list.filter((x)=>x.done).length,best=pl.run?pl.run.best:0;
  frame('shelf',`${shelfTabs()}<div class="col" style="gap:6px"><h1>Awards</h1><p class="b">${got} of ${list.length} earned. Best streak ${best} ${best===1?'day':'days'}, now ${streak(pl,today)}.</p></div><div class="cards">${list.map((x)=>`<section class="note ${x.done?'got':''}" aria-label="${esc(x.name)}. ${esc(x.text)} ${x.done?'Earned':Math.min(x.value,x.goal)+' of '+x.goal}"><div class="row sp"><h2>${esc(x.name)}</h2>${x.done?STAR:`<span>${Math.min(x.value,x.goal)} of ${x.goal}</span>`}</div><p>${esc(x.text)}</p><div class="bar" role="img" aria-hidden="true"><i style="width:${x.percent}%"></i></div></section>`).join('')}</div>`,'one full'); }
function howView(){ frame('you',`<div class="col" style="gap:6px"><h1>How to play</h1><p class="b">Short answers. Nothing here is needed to start.</p></div><div class="cards">${HOWTO.map(([t,x])=>`<section class="note"><h2>${esc(t)}</h2><p>${esc(x)}</p></section>`).join('')}</div><button class="btn" data-nav="you" style="align-self:flex-start">Back to You</button>`,'one full'); }
function setsView(pl){ const open=SETS.filter((_,k)=>setDone(pl,k)).length;
  frame('shelf',`${shelfTabs()}<div class="col" style="gap:6px"><h1>Sets</h1><p class="b">${open} of ${SETS.length} finished. Each one opens a new background to play on.</p></div><div class="cards">${SETS.map((s,k)=>{ const n=s.has.filter((i)=>i in pl.found).length,b=BGS.find((x)=>x[2]&&x[2].set===k),done=n===s.has.length;
   return `<section class="note"><div class="row sp"><h2>${s.name}</h2><b>${n} of ${s.has.length}</b></div><p>${s.text}</p><div class="setdots">${s.has.map((i)=>i in pl.found?`<span class="dot" role="img" aria-label="${esc(PIGMENTS[i][0])}" style="background:${PIGMENTS[i][1]}"></span>`:'<span class="dot no" role="img" aria-label="Not found yet"></span>').join('')}</div><div class="row"><span class="dot" style="background:${b[1]};border-radius:7px"></span><span>${b[0]} background${done?', yours to use':''}</span></div></section>`; }).join('')}
   <section class="note"><h2>Endless</h2><p>${endlessOpen(pl)?pl.endless+' endless board'+(pl.endless===1?'':'s')+' finished.':'Opens after level '+LAST+'.'}</p>${BGS.filter((b)=>b[2]&&b[2].endless).map((b)=>`<div class="row"><span class="dot" style="background:${b[1]};border-radius:7px"></span><span>${b[0]} background${pl.endless>=b[2].endless?', yours to use':' after '+b[2].endless+' boards'}</span></div>`).join('')}</section></div>`,'one full'); }
// Boards can be redrawn from their names alone, so the gallery needs no storage of its own.
const KINDS={p:'Path',d:'Daily',w:'Weekend',e:'Seasons',x:'Mixed',n:'Endless'};
function galleryView(pl){ const all={}; for(const id of Object.keys(pl.done)) (all[id[0]]=all[id[0]]||[]).push(id); if(pl.endless) all.n=Array.from({length:pl.endless},(_,i)=>'n:'+(i+1)); const kinds=Object.keys(KINDS).filter((k)=>all[k]); if(!all[galKind]) galKind=kinds[0]||'';
  const ids=(all[galKind]||[]).slice().reverse(),label=(id)=>{ const a=id.split(':'); return a[0]==='p'?'Level '+a[1]:a[0]==='n'?'Endless '+a[1]:a[0]==='x'?SHAPE_NAMES[a[1]]:a[0]==='e'?EVENTS.find((e)=>e.id===a[1]).name+' '+a[3]:dateText(a[1],{day:'numeric',month:'short'})+(a[0]==='w'?', '+a[2]:', '+a[2]); };
  frame('shelf',`${shelfTabs()}<div class="col" style="gap:6px"><h1>Gallery</h1><p class="b">${ids.length?'Every board you finish hangs here.':'Finish a board and it hangs here.'}</p></div>${kinds.length>1?`<div class="filters">${kinds.map((k)=>`<button class="btn sm" data-kind="${k}" aria-pressed="${k===galKind}">${KINDS[k]}</button>`).join('')}</div>`:''}
   <div class="gal">${ids.slice(0,galMore).map((id)=>`<button class="mini" data-go="${id}"><span class="pic">${mosaic(board(id),null,false)}</span><span>${label(id)}${pl.star[id]?' '+STAR:''}</span></button>`).join('')}</div>${ids.length>galMore?`<button class="btn" data-act="more">Show more</button>`:''}`,'one full'); }
const VIEWS={
 how(){ skin(''); howView(); },
 path(){ skin(''); const pl=me(),d=pathDone(pl),all=d>=LAST,n=all?LAST:d+1,id=all?'n:'+(pl.endless+1):'p:'+n,b=myBoard(pl,id),S=b.geo.S,ch=LEVELS[n-1].ch,turn=!wide()&&S.w>S.h*1.05;
  const nextOpen=pl.open?null:Object.entries(OPENS).filter(([k])=>!isOpen(pl,k)).sort((a,c)=>a[1]-c[1])[0],what={shelf:'your shelf',mix:'the mixer',quick:'daily boards',event:'seasonal events',main:'the main daily board',long:'the long daily board'};
  const at=chapOpen??ch, chapters=CHAPTERS.map((c,k)=>{ const first=k*PER+1,fin=Array.from({length:PER},(_,i)=>('p:'+(first+i))in pl.done).filter(Boolean).length,on=k===at&&k<=ch,locked=k>ch;
   const head=`<button class="chead" data-chap="${k}" aria-expanded="${on}" ${locked?'disabled':''}><span class="dot" style="background:${locked?'transparent':c.stops[0]}"></span><b>${c.name}</b><span>${locked?'Levels '+first+' to '+(first+PER-1):fin+' of '+PER}</span></button>`; if(!on) return head;
   const cell=c&&Array.from({length:PER},(_,i)=>{ const m=first+i,done=('p:'+m)in pl.done,now=m===d+1,row=Math.floor(i/5)+1,x=row%2?i%5+1:5-i%5,col=hex(ramp(c.stops,i/(PER-1)));
     return `<button class="lv${done?' done':now?' now':''}${pl.star['p:'+m]?' starred':''}" style="grid-area:${row}/${x};${done?`background:${col};color:${lab(col)[0]>.66?'#161616':'#fff'}`:''}" ${done||now?`data-go="p:${m}"`:'disabled'} aria-label="Level ${m}${pl.star['p:'+m]?', star':''}${done?', finished':now?', play next':', locked'}">${m}</button>`; }).join('');
   return head+`<div class="trail"><svg viewBox="0 0 100 300" preserveAspectRatio="none" aria-hidden="true"><path d="M10 50H90V150H10V250H90" fill="none" stroke="var(--line)" stroke-width="3" vector-effect="non-scaling-stroke"/></svg>${cell}</div>`; }).join('');
  frame('path',`<section class="col"><h1>${b.title}</h1><p class="b">${all?'You finished all '+LAST+' levels.':CHAPTERS[ch].name+', '+d+' of '+LAST+' levels finished'}</p>${stars(pl)?`<p class="row" style="gap:6px">${STAR}${stars(pl)} star${stars(pl)===1?'':'s'} for finishing within the target</p>`:''}
   <button class="pic hero ph lvpic" data-go="${id}" aria-label="Play ${b.title}">${mosaic(b,look(id),turn)}</button><button class="btn fill" data-go="${id}">${pl.prog[id]?'Continue':d||all?'Play '+b.title.toLowerCase():'Start'}</button>
   ${!all&&endlessOpen(pl)?`<button class="btn" data-go="n:${pl.endless+1}">Play endless ${pl.endless+1}</button>`:''}${nextOpen?`<p>Finish level ${nextOpen[1]} to open ${what[nextOpen[0]]}.</p>`:''}${isOpen(pl,'shelf')&&nextGift(pl)?`<p>Your next pigment on the path is at level ${nextGift(pl)}.</p>`:''}<button class="pic hero dt" data-go="${id}" aria-label="Play ${b.title}">${mosaic(b,look(id),false)}</button></section>
   <section class="chaps">${chapters}${endlessOpen(pl)?'':`<button class="chead" disabled><span class="dot"></span><b>Endless</b><span>After level ${LAST}</span></button>`}</section>`); },
 today(){ skin(''); const pl=me(),hs=heroSize(pl),id='d:'+today+':'+hs,b=myBoard(pl,id),done=id in pl.done,ev=eventState(today),S=b.geo.S;
  const more=spare(pl)>0,turn=!wide()&&S.w>S.h*1.05,days=[];
  for(let n=Math.max(dayNum(pl.since),dayNum(today)-7);n<dayNum(today);n++) days.push(numKey(n));
  const sz=(s)=>{ const i='d:'+today+':'+s; return mini(i,s==='quick'?'Quick':'Long',i in pl.done?'Done':room(myBoard(pl,i))+' to sort'); };
  const rest=['quick','long'].filter((s)=>s!==hs&&isOpen(pl,s)); const all=['quick','main','long'].every((s)=>('d:'+today+':'+s)in pl.done);
  frame('today',`<section class="col"><h1>${dateText(today,{weekday:'long'})},<br>${dateText(today,{day:'numeric',month:'long'})}</h1>${streakLine(pl)}
   <button class="pic hero ph" data-go="${id}" aria-label="Open today's board">${mosaic(b,look(id),turn)}</button>
   <button class="btn fill" data-go="${id}">${done?'See today\u2019s board':pl.prog[id]?'Continue':'Play today\u2019s board'}</button>
   <p>${all?'You finished all of today\u2019s boards. New ones arrive at midnight.':done?'New boards arrive at midnight.':`${room(b)} tiles to sort${pl.full?'':', matched to your level'}.`}</p>${jar(pl,more)}
   <p class="dt">${b.note}</p><div class="chips">${b.names.map((i)=>`<span class="chip"><span class="dot" style="background:${PIGMENTS[i][1]}"></span>${PIGMENTS[i][0]}</span>`).join('')}</div>
   ${rest.length?`<div class="two">${rest.map(sz).join('')}</div>`:''}${isOpen(pl,'long')?'':`<p>${hs==='quick'?'The main daily board opens after level '+OPENS.main+' on the path.':'The long daily board opens after level '+OPENS.long+' on the path.'}</p>`}${standalone()?'':'<button class="btn sm" data-nav="you">Put Madder on your phone</button>'}</section>
   <section class="big col"><button class="pic hero dt" data-go="${id}" aria-label="Open today's board">${mosaic(b,look(id),false)}</button>
   ${days.length?`<h2>Earlier this week</h2><div class="week">${days.reverse().map((k)=>mini('d:'+k+':'+hs,dateText(k,{weekday:'short',day:'numeric'}))).join('')}</div>`:''}
   ${!tabOpen(pl,'event')?'':weekendCard(pl)+`<button class="ev" data-nav="event"><b>${ev.e.name}</b><span>${ev.live?`${eventCount(pl,ev)} of 12 finished. Ends ${dateText(ev.ends,{day:'numeric',month:'long'})}.`:`Starts ${dateText(numKey(ev.start),{day:'numeric',month:'long'})}.`}</span></button>`}</section>`); },

 event(){ skin('night'); const pl=me(),ev=eventState(today),e=ev.e,word=e.id==='night'?'night':'day',c=eventCount(pl,ev);
  const next=[...Array(ev.open)].map((_,i)=>i+1).find((n)=>!(eventId(ev,n)in pl.done));
  const dim=lab('#1b1c36'); let rose='<svg viewBox="-75 -75 1150 1150" role="group" aria-label="Twelve petals, one for each board">';
  const tiles=ROSE.map(([n,k,q])=>{ const c0=ramp(e.stops,n/11),f=k/5,L=[c0[0]+.05-.1*(1-f)+((k*7+n*3)%3-1)*.014,c0[1]*(1+.15*f),c0[2]*(1+.15*f)],on=petalAll||eventId(ev,n+1)in pl.done,open=n<ev.open;
   return {hot:open&&!on,s:`<polygon class="petal" data-petal="${n+1}" points="${pts(q,{})}" fill="${on?hex(L):open?'#2f3160':hex(mix(dim,L,.28))}" stroke="${on?hex(L):open?'#fff':'#14152a'}" stroke-width="${on?1:open?3:1.5}" stroke-linejoin="round"/>`}; });
  rose+=tiles.sort((a,b)=>a.hot-b.hot).map((t)=>t.s).join('');
  for(let n=0;n<12;n++){ const a=Math.PI*(2*n+1.5)/12; rose+=`<text x="${Math.round(500+545*Math.sin(a))}" y="${Math.round(512-545*Math.cos(a))}" text-anchor="middle" font-size="36" font-weight="600" fill="${n<ev.open?'#fff':'#9a9cc0'}">${n+1}</text>`; }
  frame('event',`<section class="big"><div class="rose stick">${rose}</svg></div></section><section class="col">${ev.live&&!weekendState(today).live?'':weekendPart(pl)}<h1>${e.name}</h1><p>${e.text} Every third one has a twist: ${TWISTS[e.twist].name.toLowerCase()}.</p>
   <p class="b">${ev.live?`A new petal opens each ${word} until ${dateText(ev.last,{day:'numeric',month:'long'})}. The event closes at the end of ${dateText(ev.ends,{day:'numeric',month:'long'})}.`:`Opens ${dateText(numKey(ev.start),{day:'numeric',month:'long'})} and runs for two weeks.`}</p>
   ${ev.live?`<button class="btn fill" ${next?`data-go="${eventId(ev,next)}"`:'disabled'}>${next?'Play '+word+' '+next:c===12?'All twelve finished':'Next petal opens tomorrow'}</button>`:''}
   <button class="btn" data-act="petals" aria-pressed="${petalAll}">${petalAll?'Back to my progress':'See the whole rose'}</button>
   ${e.gifts.map((g,k)=>{ const p=PIGMENTS[pigIndex(g)],got=pigIndex(g)in pl.found; return `<div class="row" style="align-items:flex-start"><span class="dot" style="width:44px;height:44px;background:${p[1]}"></span><p><b style="color:var(--ink)">${g}</b> ${got?'is on your shelf.':'after '+GIFT_AT[k]+' petals.'}<br>${p[3]}</p></div>`; }).join('')}
   <p>Missed one? It waits for you until the event closes. These pigments come back next year.</p>${ev.live&&!weekendState(today).live?weekendPart(pl):''}</section>`,'flip'); },

 shelf(){ skin(''); const pl=me(); if(shelfTab==='sets') return setsView(pl); if(shelfTab==='awards') return awardsView(pl); if(shelfTab==='gallery') return galleryView(pl); if(shelfAt===null){ const f=Object.entries(pl.found).sort((a,b)=>a[1]<b[1]?1:-1); shelfAt=+f[0][0]; }
  const turn=!wide(),W=WALL,p=PIGMENTS[shelfAt],got=shelfAt in pl.found,ev=EVENT_OF[shelfAt];
  const cells=W.t.map((q,i)=>{ const k=W.a[i],g=k in pl.found,s=k===shelfAt; return {s,h:`<polygon data-pig="${k}" style="cursor:pointer" points="${pts(q,W,turn)}" fill="${g?PIGMENTS[k][1]:'#bdbdbd'}" stroke="${s?'#161616':g?PIGMENTS[k][1]:'#a0a0a0'}" stroke-width="${s?8:1.5}" stroke-linejoin="round" opacity="${s||shelfGroup<0||PIGMENTS[k][2]===shelfGroup?1:.18}"/>`}; }).sort((a,b)=>a.s-b.s).map((c)=>c.h).join('');
  const when=pl.found[shelfAt];
  frame('shelf',`<section class="big col">${shelfTabs()}<div class="wall stick"><svg viewBox="-8 -8 ${(turn?W.h:W.w)+16} ${(turn?W.w:W.h)+16}" role="group" aria-label="Your pigments, one per tile">${cells}</svg></div>
   <div class="filters">${['All','Earth and mineral','Plant and animal','Man-made'].map((t,i)=>`<button class="btn sm" data-group="${i-1}" aria-pressed="${shelfGroup===i-1}">${t}</button>`).join('')}</div></section>
   <section class="col phonefirst2"><p class="b">${Object.keys(pl.found).length} of ${PIGMENTS.length} found</p><div class="col detail"><div class="hat">${hat(got?p[1]:'#bdbdbd',!got)}</div><div class="col" style="gap:8px"><h1 class="pname">${p[0]}</h1>
   <p>${got?p[3]:'Its color and story stay hidden until you find it.'}</p><p class="b">${got?(when?'Found '+dateText(when,{day:'numeric',month:'long',year:'numeric'}):'You started with this one'):ev?`Only in ${ev.name}, from ${ev.d} ${dateText('2024-'+pad(ev.m)+'-01',{month:'long'})}`:'Waiting on the path, or in your pigment jar'}</p></div></div>
   ${got?'<button class="btn fill push" data-act="mixwith">Mix a board with it</button>':ev?'<button class="btn push" data-nav="event">See the event</button>':''}</section>`,'flip'); },

 mix(){ skin(''); const pl=me(),m=pl.mix,id='x:'+m.shape+':'+m.cs.join(',')+(m.size===1?'':':'+m.size),b=myBoard(pl,id),S=b.geo.S,mine=Object.keys(pl.found).map(Number).sort((x,y)=>{ const h=(i)=>{ const l=lab(PIGMENTS[i][1]); return (Math.atan2(l[2],l[1])+6.28)%6.28; }; return h(x)-h(y); });
  const pic=(t)=>mosaic(b,null,t);
  frame('mix',`<section class="col"><h1>Mix your own board</h1><p>Pick a corner, then a pigment from your shelf.</p><div class="pic hero ph">${pic(S.w>S.h*1.05)}</div>
   <div class="two" style="gap:10px">${m.cs.map((k,i)=>`<button class="slot" data-corner="${i}" aria-pressed="${corner===i}"><span class="dot" style="width:30px;height:30px;background:${PIGMENTS[k][1]}"></span>${PIGMENTS[k][0]}</button>`).join('')}</div>
   <div class="pigs">${mine.map((k)=>`<button class="sw" data-use="${k}" aria-label="${esc(PIGMENTS[k][0])}" aria-pressed="${m.cs[corner]===k}" style="background:${PIGMENTS[k][1]}"></button>`).join('')}</div>
   <h2>Tile shape</h2><div class="shapes">${Object.keys(SHAPES).filter((k)=>shapeOpen(pl,k)).map((k)=>{ const g=geo(k,0),S0=g.S,mid=g.c.map((c,i)=>[Math.hypot(c[0]-S0.w/2,c[1]-S0.h/2),i]).sort((a,c)=>a[0]-c[0]).slice(0,{hat:3,rhomb:9,seed:12,cairo:8,rose:28,brick:8,scale:8,floret:7,spiral:25,glass:9}[k]).map((x)=>S0.t[x[1]]),X=mid.flatMap((q)=>q.filter((_,i)=>!(i%2))),Y=mid.flatMap((q)=>q.filter((_,i)=>i%2)),x=Math.min(...X),y=Math.min(...Y),w=Math.max(Math.max(...X)-x,Math.max(...Y)-y);
    return `<button class="shape" data-shape="${k}" aria-pressed="${m.shape===k}"><svg viewBox="${x-w*.03} ${y-w*.03} ${w*1.06} ${w*1.06}" aria-hidden="true">${mid.map((q)=>`<polygon points="${pts(q,{})}" fill="none" stroke="#161616" stroke-width="${w*.03}" stroke-linejoin="round"/>`).join('')}</svg>${{hat:'Hat',rhomb:'Rhomb',seed:'Seed',cairo:'Cairo',rose:'Rose',brick:'Brick',scale:'Scale',floret:'Floret',spiral:'Spiral',glass:'Glass'}[k]}</button>`; }).join('')}</div>
   <h2>Size</h2><div class="filters">${['Small','Medium','Large'].map((t,i)=>`<button class="btn sm" data-size="${i}" aria-pressed="${m.size===i}">${t}</button>`).join('')}</div>
   <button class="btn fill" data-go="${id}">${pl.prog[id]?'Continue':'Shuffle and play'}</button><p>${room(b)} tiles to sort${pl.full?'':', matched to your level'}.</p></section><section class="big dt"><div class="stick">${pic(false)}</div></section>`); },

 you(){ skin(''); const pl=me(),ids=Object.keys(store.players),n=Object.keys(pl.done).length,ios=/iPhone|iPad|iPod/.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
  frame('you',`<h1>${esc(pl.name)}</h1><p class="b">${n} board${n===1?'':'s'} finished, ${Object.keys(pl.found).length} of ${PIGMENTS.length} pigments found</p>${flash?`<p class="b msg" role="status">${esc(flash)}</p>`:''}
   ${canSave?'':'<p class="b">This browser is not letting Madder save. Turn off private browsing, or open it from your Home Screen.</p>'}
   <section class="note"><h2>How to play</h2><p>The goal, the controls, stars, pigments and everything else, in short.</p><button class="btn fill" data-nav="how">How to play</button></section>
   ${standalone()?'':`<section class="note"><h2>Put Madder on your Home Screen</h2><p>${ios?'In Safari, tap Share, then Add to Home Screen. Open Madder from its new icon and play there: the icon keeps its own progress, separate from Safari.':'In Chrome, open the menu and tap Add to Home screen or Install app. Then open Madder from its new icon.'} After it has opened once, it works with no internet.</p>${installer?'<button class="btn fill" data-act="install">Install Madder</button>':''}</section>`}
   <section class="note"><h2>Moving tiles</h2><div class="filters"><button class="btn sm" data-tap="0" aria-pressed="${!pl.tap}">Drag</button><button class="btn sm" data-tap="1" aria-pressed="${!!pl.tap}">Tap</button></div><p>${pl.tap?'Tap one tile, then another, to swap them. Dragging still works too.':'Drag a tile onto another to swap them.'}</p></section>
   <section class="note"><h2>Casual mode</h2>${casualChips(pl)}<p>${casualText(pl)}</p></section>
   <section class="note"><h2>Tile sounds</h2><div class="filters"><button class="btn sm" data-sound="1" aria-pressed="${!pl.mute}">On</button><button class="btn sm" data-sound="0" aria-pressed="${!!pl.mute}">Off</button></div></section>
   <section class="note"><h2>Music</h2><div class="filters">${['Off','Soft','Fuller'].map((t,i)=>`<button class="btn sm" data-music="${i}" aria-pressed="${(pl.music??1)===i}">${t}</button>`).join('')}</div></section>
   ${tabOpen(pl,'mix')?`<section class="note"><h2>Board size</h2><div class="filters"><button class="btn sm" data-full="0" aria-pressed="${!pl.full}">Match my level</button><button class="btn sm" data-full="1" aria-pressed="${!!pl.full}">Always full</button></div><p>${pl.full?'Daily, event and mixed boards leave every tile for you to sort.':'Daily, event and mixed boards start with more tiles in place, and grow as you move along the path.'}</p></section>`:''}
   ${tabOpen(pl,'event')?`<section class="note"><h2>Finish</h2><p>How a board celebrates when you solve it.</p><div class="filters">${FINISHES.map((f,i)=>finOpen(pl,i)?`<button class="btn sm" data-fin="${i}" aria-pressed="${(pl.fin||0)===i}">${f[0]}</button>`:'').join('')}</div>${FINISHES.some((_,i)=>!finOpen(pl,i))?`<p>${(()=>{ const f=FINISHES.find((_,i)=>!finOpen(pl,i)),k=f[1]-weekendsDone(pl); return `Finish all three boards on ${k} ${weekendsDone(pl)?'more ':''}weekend${k===1?'':'s'} to earn ${f[0]}.`; })()}</p>`:''}</section>`:''}
   <section class="note"><h2>Players on this device</h2><p>Each player has their own shelf and boards. Someone with their own phone doesn't need to be added here.</p>
   ${ids.map((k)=>`<button class="slot" data-player="${k}" aria-pressed="${k===store.cur}">${esc(store.players[k].name)}<span style="margin-left:auto;font-weight:400">${Object.keys(store.players[k].found).length} pigments</span></button>`).join('')}
   <label for="pname">Name</label><input id="pname" maxlength="24" autocomplete="off"><div class="two"><button class="btn sm" data-act="rename">Rename ${esc(pl.name)}</button><button class="btn sm" data-act="add">Add player</button></div></section>
   ${pl.open?'':`<section class="note"><h2>Skip the path</h2><p>Daily boards, events, the shelf and the mixer open as you finish levels. You can open them all now and still play the path.</p><button class="btn sm" data-act="openall">Open everything</button></section>`}
   <section class="note"><h2>Privacy and support</h2><p>Madder keeps your progress on this device. No ads, no tracking.</p><div class="two"><a class="btn sm" href="privacy.html" target="_blank" rel="noopener">Privacy</a><a class="btn sm" href="support.html" target="_blank" rel="noopener">Support</a></div></section>
   <section class="note"><h2>Move or back up progress</h2><p>Progress lives on this device only. Copy your code and keep it somewhere safe, or load it on another phone. Loading adds to what is there and never removes anything.</p>
   <button class="btn sm" data-act="copy">Copy my code</button><label for="code">Load a code</label><textarea id="code" autocapitalize="off" autocorrect="off" spellcheck="false"></textarea><button class="btn sm" data-act="loadcode">Load into ${esc(pl.name)}</button></section>`,'one'); flash=''; },

 play(){ if(!playing) return go('path'); if(playing.landing){ clearTimeout(playing.landing); playing.landing=0; playing.pop=true; fanfare(); } const old=playing.pop&&svg&&svg.isConnected&&!calm()?svg.getScreenCTM():null; const pl=me(),b=playing.b; skin('',bgOpen(pl,pl.bg)?pl.bg:0); const done=playing.done,got=playing.got;
  let side; if(done){ const next=nextBoard(); side=`<div class="col txt ${playing.fresh?'reward':''}">${got.length?got.map((i)=>`<div class="won"><div class="hat">${hat(PIGMENTS[i][1])}</div><h1>${PIGMENTS[i][0]}</h1></div><p>${PIGMENTS[i][3]}</p>`).join('')+`<p class="b">${got.length>1?'Both are':'It is'} on your shelf now.</p>`:`<h1>${playing.fresh?'Finished':b.title}</h1>`}${pl.star[b.id]?`<p class="b row" style="gap:8px">${STAR}${playing.fresh&&playing.star?'Within the target of '+target(b):'Finished within the target'}</p>`:''}<p>${playing.fresh?'Solved in '+playing.m+(playing.m===1?' move.':' moves.')+(playing.star?'':playing.u||playing.k?' Finish without help to earn a star.':' The target is '+target(b)+'.'):'Best: '+(pl.done[b.id]??playing.m)+(pl.done[b.id]===1?' move.':' moves.')}</p>${playing.fresh&&streak(pl,today)>=2?`<p class="b">${streak(pl,today)} days in a row.</p>`:''}${playing.news.map((t)=>`<p class="b">${t}</p>`).join('')}${playing.fresh&&!got.length&&'dwn'.includes(b.id[0])?jar(pl,spare(pl)>0):''}</div><div class="col push">${next?`<button class="btn fill" data-go="${next[0]}">${next[1]}</button>`:got.length?'<button class="btn fill" data-nav="shelf">See your shelf</button>':''}<button class="btn" data-act="again">Play it again</button></div>`; }
  else side=`<h1 class="dt">${b.title}</h1>${b.tip?`<p class="b tip">${b.tip}</p>`:b.level?'':`<p class="dt">${pl.tap?'Tap one tile, then another, to swap them.':'Drag a tile onto another to swap them.'} Dotted tiles are already right.</p>`}<p class="b dt" id="mv"></p>
   ${playing.show?'<button class="btn fill push" data-act="ready">I\u2019m ready</button>':b.level&&b.level<3?'':`<div class="row sp push${b.level&&b.level<11?' gone':''}"><h2>Background</h2><div class="bgs">${BGS.map(([t,c],i)=>bgOpen(pl,i)?`<button class="sw" data-bg="${i}" aria-label="${t} background" aria-pressed="${pl.bg===i}" style="background:${c}"></button>`:'').join('')}</div></div>
   ${room(b)>looseFor(pl,b.id)?`<button class="btn sm" data-act="again">Start again with ${looseFor(pl,b.id)} tiles to sort</button>`:''}<div class="tools"><button class="btn sm" id="undo" data-act="undo">Undo</button><button class="btn sm" id="peek">Hold to peek</button><button class="btn sm" id="place" data-act="place">Place one</button></div><button class="btn sm dt" data-act="again">Shuffle again</button>`}`;
  app.innerHTML=`<main class="play"><div class="row sp ph"><h2 style="font-size:24px">${b.title}</h2><b id="mv2"></b><button class="btn sm" data-act="close">Close</button></div><div class="board" id="board"></div><section class="col side"><button class="btn sm dt" style="align-self:flex-end" data-act="close">Close</button>${side}</section></main>`;
  const on=$('.bgs [aria-pressed=true]'),row=$('.bgs'); if(on) row.scrollLeft=on.offsetLeft-row.offsetLeft-row.clientWidth/2+23;
  drawBoard(); if(old){ const n=svg.getScreenCTM(),o=$('#board').getBoundingClientRect(),z=old.a/n.a; svg.animate([{transform:`translate(${old.e-o.left-z*(n.e-o.left)}px,${old.f-o.top-z*(n.f-o.top)}px) scale(${z})`},{transform:'none'}],{duration:700,easing:'cubic-bezier(.4,0,.2,1)'}); } }
};
function nextBoard(){ const pl=me(),a=playing.b.id.split(':'); if(a[0]==='p'){ const n=+a[1]+1; return n>LAST?['n:'+(pl.endless+1),'Play endless']:n<=pathDone(pl)+1?['p:'+n,'Next level']:null; }
  if(a[0]==='n') return ['n:'+(pl.endless+1),'Next board'];
  if(a[0]==='w'){ const w=weekendState(today),n=[1,2,3].find((k)=>!(weekendId(w,k)in pl.done)); return w.live&&w.sat===a[1]&&n?[weekendId(w,n),'Play weekend board '+n]:null; }
  if(a[0]==='d') for(const s of['main','quick','long']){ const i='d:'+a[1]+':'+s; if(isOpen(pl,s)&&!(i in pl.done)) return [i,s==='main'?'Play the main board':'Play the '+s+' board']; }
  if(a[0]==='e'){ const ev=eventState(today); if(ev.live&&isOpen(pl,'event')) for(let n=1;n<=ev.open;n++) if(!(eventId(ev,n)in pl.done)) return [eventId(ev,n),'Play '+(ev.e.id==='night'?'night ':'day ')+n]; } return null; }

// ---- the board in play
let svg,polys=[],liftEl,turn=false,sel=-1,drag=null,peek=false;
function drawBoard(){ const box=$('#board'); if(!box) return; const b=playing.b,S=b.geo.S,r=box.getBoundingClientRect(); if(!playing.pop) turn=Math.abs(S.w/S.h-1)>.05&&(S.w>S.h)!==(r.width>r.height);
  const w=turn?S.h:S.w,h=turn?S.w:S.h; sel=-1; drag=null; peek=false; polys=[]; flights.clear();
  box.innerHTML=`<svg viewBox="-6 -6 ${w+12} ${h+12}" role="img" aria-label="Puzzle board with ${b.n} tiles">${S.t.map((q,i)=>`<polygon data-i="${i}" points="${pts(q,S,turn)}" stroke-width="1.5"/>`).join('')}<g id="dots" pointer-events="none"></g><polygon id="aim" pointer-events="none" fill="none" stroke="var(--ink)" stroke-width="7" stroke-linejoin="round" visibility="hidden"/><g id="liftg" pointer-events="none"><polygon id="lift" stroke="var(--ink)" stroke-width="7" stroke-linejoin="round" visibility="hidden"/></g></svg>`;
  for(const n of['touchstart','touchmove']) box.addEventListener(n,(e)=>{ if(e.cancelable) e.preventDefault(); },{passive:false});
  svg=box.firstChild; polys=[...svg.querySelectorAll('[data-i]')]; liftEl=$('#lift');
  svg.onpointerdown=(e)=>{ polys.forEach((q)=>q.classList.remove('wobble')); light(e); down(e); }; svg.onpointermove=(e)=>{ light(e); move(e); }; svg.onpointerup=up; svg.onpointercancel=()=>{ const d=drag; drag=null; paint(); home(d); }; const nudge=b.level<3&&!playing.done; dots(); if(nudge&&!playing.m){ if(b.level===1){ const w=polys.findIndex((e,i)=>!stuck(i)&&!inPlace(b,playing.p,i)); if(w>=0) polys[w].classList.add('wobble'); } else polys.forEach((e,i)=>{ if(!stuck(i)) e.classList.add('nudge'); }); }
  if(playing.was&&!calm()){ polys.forEach((e,i)=>{ e._c=playing.was[i]; e.style.fill=e.style.stroke=e._c; }); svg.classList.add('slow'); getComputedStyle(polys[0]).fill; const v=svg; setTimeout(()=>v.classList.remove('slow'),1000); } playing.was=null; paint();
  if(playing.pop){ playing.pop=false; const L=b.geo.c[playing.last||0]; polys.forEach((e,i)=>{ const c=b.geo.c[i]; const f=finOpen(me(),me().fin)?me().fin||0:0; e.style.animationDelay=250+[Math.hypot(c[0]-L[0],c[1]-L[1])*1.1,(c[0]+c[1])*.65,(Math.atan2(c[1]-S.h/2,c[0]-S.w/2)+Math.PI)*200,Math.hypot(c[0]-S.w/2,c[1]-S.h/2)*1.5][f]+'ms'; e.classList.add(f===3?'turn':'pop'); }); shards(box); }
  if(playing.b.tw==='lantern'&&!playing.done) shine(playing.lamp||b.geo.c[playing.b.fix[0]]);
  if(playing.enter){ playing.enter=false; if(!playing.done) arrive(); } }
// Lantern boards: only tiles near the last touch are bright.
function light(e){ if(playing.b.tw!=='lantern'||playing.done) return; const m=svg.getScreenCTM(),x=(e.clientX-m.e)/m.a,y=(e.clientY-m.f)/m.d,S=playing.b.geo.S; shine(turn?[y,S.h-x]:[x,y]); }
function shine(at){ playing.lamp=at; const S=playing.b.geo.S,R=Math.max(S.w,S.h)*.3; polys.forEach((e,i)=>{ const c=playing.b.geo.c[i],d=Math.hypot(c[0]-at[0],c[1]-at[1]); e.style.opacity=peek?1:Math.max(.07,Math.min(1,2.1-d/R*1.2)); }); }
// A burst of small tiles in the board's own colors.
function shards(box){ if(matchMedia('(prefers-reduced-motion: reduce)').matches||!box.animate) return; const b=playing.b,W=box.clientWidth,H=box.clientHeight; for(let i=0;i<26;i++){ const s=document.createElement('i'),k=Math.floor(i/26*b.n),x=W*(.1+.8*Math.random()),y=H*(.35+.5*Math.random()),z=8+Math.random()*12; s.className='shard'; s.style.cssText=`left:${x}px;top:${y}px;width:${z}px;height:${z}px;background:${b.cols[k]}`; box.append(s);
    s.animate([{transform:'scale(0)',opacity:1},{transform:`translate(${(x-W/2)*.25}px,${-60-Math.random()*90}px) rotate(${Math.random()*300-150}deg) scale(1)`,opacity:1,offset:.5},{transform:`translate(${(x-W/2)*.45}px,${40+Math.random()*120}px) rotate(${Math.random()*600-300}deg) scale(.7)`,opacity:0}],{duration:2300+Math.random()*900,delay:500+Math.random()*900,easing:'cubic-bezier(.3,.1,.4,1)',fill:'backwards'}).onfinish=()=>s.remove(); } }
// Early levels also pin a tile, with a dot, as soon as it lands in the right place.
const home=(d)=>{ if(d&&d.moved&&!calm()) fly(d.i,d.dx,d.dy,false); };
const stuck=(i)=>playing.b.fix.includes(i)||(playing.b.lock&&me().lock&&inPlace(playing.b,playing.p,i));
function dots(){ const b=playing.b,S=b.geo.S; let s=''; const had=playing.pins,pins=new Set(); if(!playing.done) for(let i=0;i<b.n;i++) if(stuck(i)){ pins.add(i); const c=b.geo.c[i],x=turn?S.h-c[1]:c[0],y=turn?c[0]:c[1]; s+=`<circle ${had&&!had.has(i)?'class="in" ':''}cx="${x}" cy="${y}" r="${b.n<21?14:b.fix.length>12?7:9}" fill="${b.labs[i][0]>.45?'#161616':'#fff'}"/>`; }
  playing.pins=pins; $('#dots').innerHTML=s; polys.forEach((e,i)=>e.setAttribute('class',stuck(i)?'fix':'tile')); }
function paint(){ const b=playing.b,off=drag&&drag.moved?drag.i:-1,a=drag?drag.i:sel;
  polys.forEach((e,i)=>{ const c=i===off?'var(--g)':b.cols[peek||playing.show?i:playing.p[i]]; if(e._c!==c){ e._c=c; e.style.fill=c; e.style.stroke=c; } });
  if(a>=0&&!peek&&!playing.done){ liftEl.setAttribute('points',polys[a].getAttribute('points')); liftEl.style.fill=b.cols[playing.p[a]]; $('#liftg').setAttribute('transform',`translate(${drag?drag.dx:0} ${drag?drag.dy:0})`); liftEl.setAttribute('visibility','visible'); } else liftEl.setAttribute('visibility','hidden');
  const aim=$('#aim'),j=drag&&drag.moved?drag.over:-1; if(j>=0){ aim.setAttribute('points',polys[j].getAttribute('points')); aim.setAttribute('visibility','visible'); } else aim.setAttribute('visibility','hidden');
  for(const q of['#mv','#mv2']){ const m=$(q); if(m) m.innerHTML=playing.done?'':playing.m+(playing.m===1?' move':' moves')+'<span class="tgt" role="img" aria-label="Target '+target(b)+' moves">'+target(b)+'</span>'; }
  const un=$('#undo'),pc=$('#place'); if(un) un.disabled=!playing.h.length; if(pc){ const n=PLACES-playing.u; pc.disabled=n<1; pc.textContent=n<1?'None left':'Place one ('+n+')'; } }
function down(e){ if(playing.done||playing.show||drag) return; const i=+(e.target.dataset.i??-1); if(i<0||stuck(i)) return; e.preventDefault(); try{ svg.setPointerCapture(e.pointerId); }catch(_){ }
  const k=svg.getScreenCTM().a||1; drag={i,over:-1,id:e.pointerId,x:e.clientX,y:e.clientY,dx:0,dy:0,k,moved:false}; ground(i); note(playing.p[i],.014); paint(); if(!calm()) liftEl.animate([{transform:'none',strokeWidth:'1.5px'},{transform:'scale(1.06)',strokeWidth:'7px'}],{duration:200,easing:'ease-out',fill:'forwards'}); }
// The movable tile under the finger, or -1.
function under(e,i){ const t=document.elementFromPoint(e.clientX,e.clientY),j=t&&t.dataset&&t.dataset.i!==undefined?+t.dataset.i:-1; return j>=0&&j!==i&&!stuck(j)?j:-1; }
// ---- motion. The board itself changes at once; these only carry the eye from the old place to the new one.
const calm=()=>matchMedia('(prefers-reduced-motion: reduce)').matches||!document.body.animate;
const flights=new Map();
function ground(i){ const f=flights.get(i); if(!f) return; flights.delete(i); f.an.onfinish=f.an.oncancel=null; f.an.cancel(); f.g.remove(); f.el.style.fillOpacity=f.el.style.strokeOpacity=''; }
const spot=(i)=>{ const c=playing.b.geo.c[i],S=playing.b.geo.S; return turn?[S.h-c[1],c[0]]:c; };
// Glides the tile now in spot i from an offset to rest. The one you moved settles with a soft bounce. The other hops over in an arc.
function fly(i,dx,dy,hop){ ground(i); const el=polys[i],far=Math.hypot(dx,dy),dur=(hop?540:440)+Math.min(260,far*.32),ink=getComputedStyle(document.body).color,own=el._c,g=el.cloneNode(); g.removeAttribute('data-i'); g.setAttribute('class','ghost'); g.setAttribute('pointer-events','none'); svg.insertBefore(g,hop?svg.querySelector('.ghost')||$('#dots'):$('#dots')); el.style.fillOpacity=el.style.strokeOpacity='0';
  const side=dx>0?1:-1,k=[]; for(let n=0;n<=24;n++){ const t=n/24,arc=Math.sin(Math.PI*t);
    const p=hop?t*t*(3-2*t):1-Math.exp(-5.2*t)*Math.cos(4.2*t)*(1-t**4), r=1-p, z=hop?1-.16*arc+.05*Math.sin(Math.PI*2*t)*t:1+.06*Math.exp(-5*t)*Math.cos(9*t)*(1-t);
    const lift=hop?Math.min(90,far*.2)*arc:0,ux=far?-dy/far:0,uy=far?dx/far:0,w=Math.max(0,1-t*2.2);
    k.push({transform:`translate(${dx*r+ux*lift*side}px,${dy*r+uy*lift*side}px) rotate(${hop?7*side*arc:0}deg) scale(${z})`,...(hop?{}:{strokeWidth:1.5+5.5*w+'px',stroke:w>.35?ink:own})}); }
  const an=g.animate(k,{duration:dur,easing:'linear',fill:'both'}); flights.set(i,{g,an,el}); an.onfinish=an.oncancel=()=>ground(i); return dur; }
// Tiles beside a landing give a little.
function jiggle(i,after){ const a=playing.b.geo.c[i],near=playing.b.geo.c.map((c,k)=>[Math.hypot(c[0]-a[0],c[1]-a[1]),k]).sort((x,y)=>x[0]-y[0]).slice(1,6); for(const [d,k] of near) if(!flights.has(k)) polys[k].animate([{transform:'none'},{transform:'scale(.955)',offset:.35},{transform:'scale(1.015)',offset:.7},{transform:'none'}],{duration:480,delay:after+d*.25,easing:'ease-in-out'}); }
// Both tiles of a swap. The offset is how far the first one was already dragged.
function trade(a,b,off){ if(calm()||!svg||!svg.isConnected) return 0; const A=spot(a),B=spot(b),o=off||[0,0],t=fly(b,A[0]+o[0]-B[0],A[1]+o[1]-B[1],!off),u=fly(a,B[0]-A[0],B[1]-A[1],true); jiggle(b,t*.3); return Math.max(t,u); }
// Tiles arrive one after another when a board opens.
function arrive(){ if(calm()) return; const S=playing.b.geo.S; polys.forEach((e,i)=>{ const c=playing.b.geo.c[i]; e.animate([{transform:'scale(.5)',opacity:0},{transform:'scale(1.03)',opacity:e.style.opacity||1,offset:.7},{transform:'none',opacity:e.style.opacity||1}],{duration:520,delay:Math.hypot(c[0]-S.w/2,c[1]-S.h/2)*.5,easing:'ease-out',fill:'backwards'}); }); }
// The last tile lands before the celebration starts.
function settle(){ const p=playing; if(!p||!p.landing) return; clearTimeout(p.landing); p.landing=0; p.pop=true; if(view()==='play'){ VIEWS.play(); coach(); } fanfare(); }
function move(e){ if(!drag||e.pointerId!==drag.id) return; const dx=e.clientX-drag.x,dy=e.clientY-drag.y; if(Math.hypot(dx,dy)>8) drag.moved=true; drag.dx=dx/drag.k; drag.dy=dy/drag.k; drag.over=drag.moved?under(e,drag.i):-1; paint(); }
function up(e){ if(!drag||e.pointerId!==drag.id) return; const d=drag; drag=null; if(!d.moved){ if(!me().tap){ paint(); return; } if(sel>=0&&sel!==d.i) return swap(sel,d.i); sel=sel===d.i?-1:d.i; return paint(); }
  const j=under(e,d.i); sel=-1; if(j>=0) return swap(d.i,j,false,[d.dx,d.dy]); paint(); home(d); }
const PLACES=3; // how many times one board will place a tile for you
function swap(a,b,helped,off){ const P=playing.p; [P[a],P[b]]=[P[b],P[a]]; playing.m++; if(helped){ playing.u++; playing.h=[]; } else playing.h.push([a,b]); playing.last=b; sel=-1;
  const pl=me(),id=playing.b.id; if(solved(playing.b,P)){ playing.p=P.map((_,i)=>i); const was=pathDone(pl),had=earned(pl),hadA=new Set(achievements(pl).filter((x)=>x.done).map((x)=>x.id)); playedToday(pl,today); playing.star=playing.m<=target(playing.b)&&!playing.u&&!playing.k; playing.got=finish(pl,id,playing.m,today,playing.star); const now=pathDone(pl); playing.news=now>was&&!pl.open?[...(OPEN_TEXT[now]&&!(pl.had&&Object.keys(OPENS).some((k)=>OPENS[k]===now&&pl.had[k]))?[OPEN_TEXT[now]]:[]),...Object.keys(NEW_SHAPES).filter((k)=>NEW_SHAPES[k]===now&&isOpen(pl,'mix')&&!['hat','rhomb','seed','cairo','rose'].includes(k)).map((k)=>SHAPE_NAMES[k]+(/s$/.test(SHAPE_NAMES[k])&&k!=='glass'?' are':' is')+' in the mixer now.')]:[]; playing.news.push(...earned(pl).filter((t)=>!had.includes(t))); playing.news.push(...achievements(pl).filter((x)=>x.done&&!hadA.has(x.id)).map((x)=>'Achievement: '+x.name)); if(now>was) chapOpen=null; playing.done=playing.fresh=true; if(playing.got.length) shelfAt=playing.got[0]; save(); playing.landing=1; dots(); paint(); note(b,.026,false,.16); const t=trade(a,b,off); if(t) playing.landing=setTimeout(settle,t+160); else settle(); return; }
  note(P[b],.026,stuck(b),.16); keepPlace(); dots(); paint(); trade(a,b,off); stuckCard(); }
function keepPlace(){ const b=playing.b; me().prog[b.id]={p:playing.p.slice(),m:playing.m,d:dayNum(today),u:playing.u,k:playing.k,l:room(b)}; save(); }
function undo(){ const q=playing.h.pop(); if(!q||playing.done) return; const P=playing.p; [P[q[0]],P[q[1]]]=[P[q[1]],P[q[0]]]; playing.m--; sel=-1; note(P[q[0]],.02,false,.16); keepPlace(); dots(); paint(); trade(q[1],q[0]); }
// Memory boards show the answer first.
function startLook(){ const p=playing; p.show=true; p.timer=setTimeout(()=>{ if(playing===p) endLook(); },3500+room(p.b)*600); }
function endLook(){ if(!playing||!playing.show) return; clearTimeout(playing.timer); playing.show=false; playing.was=playing.b.cols; if(view()==='play') VIEWS.play(); }

// ---- sound: every tile has a note, higher for lighter colors
let ac=null; const SCALE=[0,2,4,7,9,12,14,16,19,21,24];
function wake(music){ if(me().mute&&!music) return null; try{ if(!ac){ if(navigator.audioSession) navigator.audioSession.type='ambient'; ac=new (window.AudioContext||window.webkitAudioContext)(); } if(ac.state!=='running') ac.resume().catch(()=>{}); }catch(_){ return null; } return ac; }
function tone(step,at,v,len){ const c=wake(); if(!c) return; const t=c.currentTime+at,f=196*2**(step/12); for(const [k,g] of [[1,1],[2,.22],[3,.06]]){ const o=c.createOscillator(),a=c.createGain(); o.type='sine'; o.frequency.value=f*k; a.gain.setValueAtTime(0,t); a.gain.linearRampToValueAtTime(v*g,t+.045); a.gain.exponentialRampToValueAtTime(.0001,t+len/k**.5); o.connect(a).connect(c.destination); o.start(t); o.stop(t+len+.05); } }
const step=(i)=>{ const l=playing.b.labs[i][0]; return SCALE[Math.max(0,Math.min(10,Math.round((l-.25)*14)))]; };
function note(i,v,right,at=0){ tone(step(i),at,v,.8); if(right) tone(step(i)+7,at+.14,v*.7,1); }
function fanfare(){ const b=playing.b,n=7,order=b.labs.map((l,i)=>[l[0],i]).sort((x,y)=>x[0]-y[0]); let last=-1; for(let k=0;k<n;k++){ let s=Math.max(SCALE.indexOf(step(order[Math.floor(k/(n-1)*(b.n-1))][1])),last+1); s=Math.min(10,s); last=s; tone(SCALE[s],.2+k*.15,.036,1.7); } if(playing.star) for(const [s,t] of [[28,1.4],[31,1.55],[36,1.7]]) tone(s,t,.018,1.8); }
// ---- music: slow chords and stray bells, made up as it plays, in the same key as the tile notes (G)
const CHORDS=[[-24,-5,2,4,11],[-27,-3,4,7,14],[-19,-7,0,4,11],[-17,-5,2,9,14],[-24,-1,7,9,14],[-19,-3,4,7,16]]; // steps from G
const NEXT=[[1,2,5],[2,3,5],[0,3,4],[0,1,4],[1,2,5],[0,3,4]], LEVELS_M=[0,.17,.36];
// The echo is worked out once, while the game is idle, so starting the music never interrupts a move.
let echo=null; function makeEcho(){ if(echo) return echo; const n=144000; return echo=[0,1].map(()=>{ const d=new Float32Array(n); let y=0; for(let i=0;i<n;i++){ y+=((Math.random()*2-1)-y)*.35; d[i]=y*(1-i/n)**3*Math.min(1,i/900); } return d; }); }
function hall(c){ const e=makeEcho(),b=c.createBuffer(2,e[0].length,c.sampleRate); e.forEach((d,k)=>b.copyToChannel(d,k)); const v=c.createConvolver(); v.buffer=b; return v; }
function studio(c,level){ const out=c.createGain(),soft=c.createBiquadFilter(),wet=c.createGain(),room=hall(c); soft.type='lowpass'; soft.frequency.value=1500; soft.Q.value=.3; wet.gain.value=.8; out.gain.value=level; soft.connect(out); soft.connect(room).connect(wet).connect(out); out.connect(c.destination); return {out,bus:soft}; }
function hum(c,bus,step,at,v,rise,hold,fall,type){ for(const cents of type?[-5,5]:[0]){ const o=c.createOscillator(),g=c.createGain(); o.type=type||'sine'; o.frequency.value=196*2**(step/12); o.detune.value=cents; g.gain.setValueAtTime(0,at); g.gain.linearRampToValueAtTime(v,at+rise); g.gain.setValueAtTime(v,at+rise+hold); g.gain.setTargetAtTime(0,at+rise+hold,fall/4); o.connect(g).connect(bus); o.start(at); o.stop(at+rise+hold+fall*1.8); } }
// Plays one chord and returns how long until the next should begin.
function phrase(c,bus,k,at){ const len=9+Math.random()*4; CHORDS[k].forEach((s,i)=>hum(c,bus,s,at+i*.35,i?.028:.05,3.6,len-4.2,6,i?'triangle':'')); const n=Math.floor(Math.random()*4); for(let i=0;i<n;i++){ const t=at+2.5+Math.random()*(len-3),s=[12,14,16,19,21,24][Math.floor(Math.random()*6)]; hum(c,bus,s,t,.022,.06,0,3.4); if(Math.random()<.35) hum(c,bus,s+(s%12===4?3:-5),t+.7,.013,.08,0,3.2); } return len; }
let band=null;
const musicLevel=()=>LEVELS_M[me().music??1]??LEVELS_M[1];
function music(){ const v=document.hidden?0:musicLevel(); if(!v&&!band) return; const c=wake(true); if(!c) return; if(!band){ band={...studio(c,0),k:0,at:0}; const go=()=>{ if(band.on&&c.state==='running'){ if(band.at<c.currentTime) band.at=c.currentTime+.1; if(band.at-c.currentTime<3){ band.at+=phrase(c,band.bus,band.k,band.at); const q=NEXT[band.k]; band.k=q[Math.floor(Math.random()*q.length)]; } } }; band.go=go; setInterval(go,1000); }
  band.on=v>0; const g=band.out.gain; g.cancelScheduledValues(c.currentTime); g.setTargetAtTime(v,c.currentTime,v?1.2:.35); band.go(); }
function openBoard(id,again){ const pl=me(); if(playing) clearTimeout(playing.timer); if(again||pl.prog[id]&&!fits(myBoard(pl,id),pl.prog[id].p)) delete pl.prog[id]; const b=myBoard(pl,id),q=pl.prog[id],done=(id in pl.done||b.endless<=pl.endless)&&!q&&!again,ok=!!q;
  playing={b,p:done?b.cols.map((_,i)=>i):ok?q.p.slice():(!again&&fits(b,preview[id])&&preview[id])||shuffled(b),m:ok?q.m:0,u:ok?q.u||0:0,k:ok?q.k||0:0,h:[],done,got:[],news:[],fresh:false,enter:!again,was:again&&polys.length===b.n&&svg&&svg.isConnected?polys.map((e)=>e._c):null}; delete preview[id]; save(); if(b.tw==='memory'&&!done&&!playing.m) startLook(); }

// ---- moving between screens
const view=()=>{ const v=location.hash.slice(1); const home=pathDone(me())<LAST||!tabOpen(me(),'today')?'path':'today'; return VIEWS[v]&&tabOpen(me(),v)?v:home; };
const casualChips=(pl)=>`<div class="filters"><button class="btn sm" data-lock="1" aria-pressed="${!!pl.lock}">Off</button><button class="btn sm" data-lock="0" aria-pressed="${!pl.lock}">On</button></div>`;
const casualText=(pl)=>pl.lock?'Casual mode is off. On early boards, a tile you move into the right place gets a dot and stays there.':'Casual mode is on. A tile you move into the right place stays free to move again, with no dot and nothing to show it is right. Turn it off if you want correct tiles to lock in place.';
function casualPop(){ const pl=me(); if(view()!=='path'||pathDone(pl)<5||pl.cas) return; app.insertAdjacentHTML('beforeend',`<div class="pop" id="pop"><section role="dialog" aria-modal="true" aria-labelledby="pt"><h2 id="pt">Casual mode</h2><p>Tiles you move into the right place stay free, with no dot and no lock. You can move them again any time, and nothing tells you they are right.</p><p>Turn casual mode off and a correct tile gets a dot and locks in place on early boards.</p>${casualChips(pl)}<button class="btn fill" data-act="casualdone" id="popok">Done</button><p class="sm">You can change this any time in You, under Casual mode.</p></section></div>`); const ok=$('#popok'); if(ok) ok.focus(); }
function showCard(id){ if($('#pop')) return; const [t,...ps]=CARDS[id]; app.insertAdjacentHTML('beforeend',`<div class="pop" id="pop"><section role="dialog" aria-modal="true" aria-labelledby="pt"><h2 id="pt">${esc(t)}</h2>${ps.map((p)=>`<p>${esc(p)}</p>`).join('')}<button class="btn fill" id="popok">Got it</button></section></div>`); const ok=$('#popok'); ok.focus(); ok.onclick=()=>{ seenOf(me())[id]=1; save(); const q=$('#pop'); if(q) q.remove(); }; }
// A card only for a genuinely new first: nothing here shows for someone who has already done the thing.
function coach(){ const pl=me(),v=view(),sn=seenOf(pl); if(v==='today'&&!sn.daily&&firstOf(pl,'d:')) return showCard('daily'); if(v==='event'&&!sn.event&&firstOf(pl,'e:')&&firstOf(pl,'w:')) return showCard('event');
  if(v==='play'&&playing&&playing.done&&playing.fresh){ const p=playing,id=!sn.star&&p.star&&Object.keys(pl.star).length===1?'star':!sn.pigment&&p.got.length&&Object.values(pl.found).filter(Boolean).length===p.got.length?'pigment':''; if(id) setTimeout(()=>{ if(view()==='play'&&playing===p&&p.done) showCard(id); },1600); } }
function stuckCard(){ const pl=me(),b=playing&&playing.b; if(!b||playing.done||seenOf(pl).stuck||playing.u||playing.k||playing.m<2*target(b)) return; const p=playing; setTimeout(()=>{ if(view()==='play'&&playing===p&&!p.done&&!drag) showCard('stuck'); },700); }
function render(){ const v=view(); if(v!=='play'){ if(playing) clearTimeout(playing.timer); playing=null; } VIEWS[v](); casualPop(); coach(); }
function go(v){ if(view()===v) render(); else location.hash=v; }
function keep(){ const m=$('main'),y=m?m.scrollTop:0; render(); const n=$('main'); if(n) n.scrollTop=y; }
app.addEventListener('click',(e)=>{ const t=e.target.closest('[data-nav],[data-go],[data-act],[data-pig],[data-group],[data-corner],[data-use],[data-shape],[data-size],[data-player],[data-bg],[data-tap],[data-lock],[data-music],[data-sound],[data-full],[data-fin],[data-stab],[data-kind],[data-chap],[data-petal]'); if(!t||t.disabled) return; const d=t.dataset,pl=me();
  if(d.nav){ if(d.nav==='shelf'&&!playing) shelfAt=null; if(d.nav==='shelf') shelfTab='pigs'; go(d.nav); }
  else if(d.go){ const v=view(); if(v!=='play') from=v; openBoard(d.go); go('play'); }
  else if(d.petal){ const ev=eventState(today),n=+d.petal; if(ev.live&&n<=ev.open){ from='event'; openBoard(eventId(ev,n)); go('play'); } }
  else if(d.pig){ shelfAt=+d.pig; keep(); } else if(d.group){ shelfGroup=+d.group; keep(); }
  else if(d.corner){ corner=+d.corner; keep(); } else if(d.use){ pl.mix.cs[corner]=+d.use; save(); keep(); } else if(d.size){ pl.mix.size=+d.size; save(); keep(); } else if(d.shape){ pl.mix.shape=d.shape; save(); keep(); }
  else if(d.player){ store.cur=d.player; shelfAt=null; chapOpen=null; for(const k in preview) delete preview[k]; save(); music(); keep(); }
  else if(d.chap){ const k=+d.chap,cur=chapOpen??LEVELS[Math.min(pathDone(pl),LAST-1)].ch; chapOpen=k===cur?-1:k; keep(); }
  else if(d.music){ pl.music=+d.music; save(); music(); keep(); }
  else if(d.sound){ pl.mute=d.sound==='0'; save(); if(!pl.mute) [0,7,12].forEach((s,i)=>tone(s,i*.1,.05,.8)); keep(); }
  else if(d.full){ pl.full=d.full==='1'; for(const k in preview) delete preview[k]; save(); keep(); }
  else if(d.fin){ pl.fin=+d.fin; save(); keep(); }
  else if(d.stab){ shelfTab=d.stab; galMore=24; render(); } else if(d.kind){ galKind=d.kind; galMore=24; render(); }
  else if(d.tap){ pl.tap=d.tap==='1'; save(); keep(); }
  else if(d.lock){ pl.lock=d.lock==='1'; save(); keep(); }
  else if(d.bg){ pl.bg=+d.bg; save(); render(); }
  else act(d.act,pl); });
function act(a,pl){
  if(a==='close') go(from); else if(a==='again'){ openBoard(playing.b.id,true); render(); }
  else if(a==='place'){ seenOf(me()).stuck=1; const q=helpMove(playing.b,playing.p); if(q&&playing.u<PLACES&&!playing.show) swap(q[0],q[1],true); }
  else if(a==='undo') undo(); else if(a==='ready') endLook(); else if(a==='more'){ galMore+=24; keep(); }
  else if(a==='casualdone'){ me().cas=true; save(); render(); }
  else if(a==='openall'){ pl.open=true; save(); flash='Everything is open.'; render(); }
  else if(a==='petals'){ petalAll=!petalAll; keep(); }
  else if(a==='mixwith'){ pl.mix.cs[corner]=shelfAt; save(); go('mix'); }
  else if(a==='install'&&installer){ installer.prompt(); installer=null; }
  else if(a==='rename'||a==='add'){ const n=$('#pname').value.trim(); if(!n){ $('#pname').focus(); return; } if(a==='rename') pl.name=n; else { let k=2; while(store.players['p'+k]) k++; store.players['p'+k]=newPlayer(n,today); store.cur='p'+k; shelfAt=null; } save(); flash=a==='add'?n+' is playing now.':''; keep(); }
  else if(a==='copy'){ const c=packCode(pl),show=()=>{ const x=$('#code'); x.value=c; x.focus(); x.select(); }; (navigator.clipboard?navigator.clipboard.writeText(c):Promise.reject()).then(()=>{ flash='Code copied. Paste it into a note or a message to yourself.'; render(); },show); }
  else if(a==='loadcode'){ try{ const n=mergeInto(pl,readCode($('#code').value)); save(); shelfAt=null; flash=n?`Loaded. ${n} more pigment${n===1?'':'s'} on the shelf.`:'Loaded. Your shelf already had all of those pigments.'; render(); }catch(_){ flash='That code did not work. Copy the whole code, from MADDER1 to the end.'; render(); } } }
const peekOn=(v)=>{ if(playing&&!playing.done&&peek!==v&&!playing.show){ if(v) seenOf(me()).stuck=1; peek=v; sel=-1; if(v&&playing.b.tw==='memory') playing.k=1; paint(); if(playing.b.tw==='lantern') shine(playing.lamp); } };
app.addEventListener('pointerdown',(e)=>{ if(e.target.id==='peek'){ e.preventDefault(); peekOn(true); } });
for(const n of['pointerup','pointercancel','blur']) addEventListener(n,()=>peekOn(false));
app.addEventListener('keydown',(e)=>{ if(e.target.id==='peek'&&(e.key===' '||e.key==='Enter')){ e.preventDefault(); peekOn(true); } }); app.addEventListener('keyup',()=>peekOn(false));
addEventListener('touchmove',(e)=>{ if(drag&&e.cancelable) e.preventDefault(); },{passive:false});
app.addEventListener('contextmenu',(e)=>{ if(e.target.closest('.board,#peek')) e.preventDefault(); });
addEventListener('hashchange',()=>{ render(); const m=$('main'); if(m) m.classList.add('enter'); });
let rs; addEventListener('resize',()=>{ clearTimeout(rs); rs=setTimeout(()=>{ const f=document.activeElement; if(f&&/INPUT|TEXTAREA/.test(f.tagName)) return; if(view()==='play') drawBoard(); else keep(); },150); });
function newDay(){ const k=dayKey(); if(k!==today){ today=k; tidy(me(),today); save(); if(view()!=='play') render(); } }
addEventListener('visibilitychange',()=>{ if(!document.hidden) newDay(); if(ac){ if(document.hidden) ac.suspend().catch(()=>{}); else music(); } });
// Phones only allow sound after a touch.
for(const n of['pointerup','keyup']) addEventListener(n,()=>{ if(!band&&!musicWait){ if(musicLevel()) wake(true); musicWait=setTimeout(()=>{ musicWait=0; music(); },1300); } else if(band&&ac.state!=='running') music(); });
let musicWait=0; setTimeout(makeEcho,600); setInterval(newDay,30000);
addEventListener('beforeinstallprompt',(e)=>{ e.preventDefault(); installer=e; if(view()==='you') keep(); });
load(); tidy(me(),today); save(); render(); splash();
if(navigator.storage&&navigator.storage.persist) navigator.storage.persist().catch(()=>{});
if('serviceWorker'in navigator) navigator.serviceWorker.register('sw.js').catch(()=>{});

// The title page: shown for a moment when the game opens. Tap, Enter or Space goes straight in.
function splash(){ const el=document.getElementById('splash'); if(!el) return; const box=el.querySelector('.sh'),cols=['#f3b32a','#e4472f','#d9477f','#3338ad'],calm=matchMedia('(prefers-reduced-motion: reduce)').matches; let k=0,gone=false;
  const draw=()=>{ box.innerHTML=hat(cols[k%cols.length]); }; draw();
  const tick=calm?0:setInterval(()=>{ k++; draw(); },450),end=()=>{ if(gone) return; gone=true; clearInterval(tick); el.classList.add('out'); setTimeout(()=>el.remove(),calm?0:450); };
  el.addEventListener('pointerdown',end); el.addEventListener('keydown',(e)=>{ if(e.key==='Enter'||e.key===' '){ e.preventDefault(); end(); } }); setTimeout(end,calm?900:1800); el.focus(); }
