// Game rules with no page code: colors, boards, daily puzzles, events, saved progress.
const SIZES={quick:0,main:1,long:2};
const SHAPE_NAMES={hat:'The hat',rhomb:'Rhombs',seed:'Sunflower',cairo:'Cairo',rose:'Rose'};
const SHAPE_NOTES={
  hat:'Every tile is the same shape, called the hat. It can cover a floor of any size and never fall into a repeating pattern.',
  rhomb:'Two diamonds, one wide and one narrow. Fitted together this way, they never settle into a repeating pattern.',
  seed:'The tiles spiral out the way seeds do in the head of a sunflower.',
  cairo:'Five-sided tiles, named after the paving on some streets in Cairo.',
  rose:'Rings of kites that open out like petals from the center.'};
const EVENTS=[
  {id:'green',name:'First Green',m:3,d:20,text:'Twelve boards for the first days of spring, from dark soil to blossom. Each one you finish colors a petal.',stops:['#2b3a33','#2f7d57','#8fbf4f','#f0df72','#f3a3b8'],gifts:['Sap green','Cobalt green','Aureolin']},
  {id:'noon',name:'High Noon',m:6,d:20,text:'Twelve boards for the longest days of the year, from noon to the last of the light. Each one you finish colors a petal.',stops:['#f6e27a','#f7a63a','#e8553a','#c23a7a','#3f3f9e'],gifts:['Cadmium yellow','Realgar','Cerulean']},
  {id:'harvest',name:'Harvest',m:9,d:22,text:'Twelve boards for shorter days, from ripe grain to dusk. Each one you finish colors a petal.',stops:['#f0c04a','#dd7a2c','#b33a2a','#7a2440','#4a3a78'],gifts:['Raw sienna',"Dragon's blood",'Weld']},
  {id:'night',name:'The Long Night',m:12,d:21,text:'Twelve boards, starting on the longest night of the year. Each one you finish lights a petal, a little brighter than the last.',stops:['#1f2558','#55368f','#b64a7e','#ef7a50','#f7cc62'],gifts:['Lamp black','Egyptian blue','Orpiment']}];
const GIFT_AT=[4,8,12], EVENT_DAYS=14;
const pigIndex=(n)=>PIGMENTS.findIndex((p)=>p[0]===n);
const EVENT_OF={}; EVENTS.forEach((e)=>e.gifts.forEach((g)=>{EVENT_OF[pigIndex(g)]=e;}));
const STARTERS=['Rose madder','Gamboge','Ultramarine','Verdigris'].map(pigIndex);

// ---- dates: plain "YYYY-MM-DD" keys from the phone's own calendar
const pad=(n)=>String(n).padStart(2,'0');
const dayKey=(d=new Date())=>d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate());
const dayNum=(k)=>{const[y,m,d]=k.split('-').map(Number);return Math.round(Date.UTC(y,m-1,d)/864e5);};
const numKey=(n)=>new Date(n*864e5).toISOString().slice(0,10);
const dateText=(k,o)=>new Date(k+'T00:00:00Z').toLocaleDateString('en-GB',{timeZone:'UTC',...o});

// ---- repeatable randomness, so everyone gets the same daily board
function rng(str){let h=2166136261;for(let i=0;i<str.length;i++){h^=str.charCodeAt(i);h=Math.imul(h,16777619);}
  return()=>{h=(h+0x6D2B79F5)|0;let t=Math.imul(h^h>>>15,1|h);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}

// ---- color mixing in OKLab
const toLin=(c)=>c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4), toS=(c)=>{c=Math.max(0,Math.min(1,c));return c<=.0031308?12.92*c:1.055*Math.pow(c,1/2.4)-.055;};
function lab(h){const f=(i)=>toLin(parseInt(h.slice(i,i+2),16)/255),r=f(1),g=f(3),b=f(5),
  l=Math.cbrt(.4122214708*r+.5363325363*g+.0514459929*b),m=Math.cbrt(.2119034982*r+.6806995451*g+.1073969566*b),s=Math.cbrt(.0883024619*r+.2817188376*g+.6299787005*b);
  return[.2104542553*l+.793617785*m-.0040720468*s,1.9779984951*l-2.428592205*m+.4505937099*s,.0259040371*l+.7827717662*m-.808675766*s];}
function hex(L){const l=(L[0]+.3963377774*L[1]+.2158037573*L[2])**3,m=(L[0]-.1055613458*L[1]-.0638541728*L[2])**3,s=(L[0]-.0894841775*L[1]-1.291485548*L[2])**3;
  return'#'+[4.0767416621*l-3.3077115913*m+.2309699292*s,-1.2684380046*l+2.6097574011*m-.3413193965*s,-.0041960863*l-.7034186147*m+1.707614701*s].map((c)=>Math.round(toS(c)*255).toString(16).padStart(2,'0')).join('');}
const mix=(a,b,t)=>a.map((v,i)=>v*(1-t)+b[i]*t);
const dist=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1],a[2]-b[2]);
const ramp=(stops,t)=>{const x=Math.max(0,Math.min(1,t))*(stops.length-1),i=Math.min(stops.length-2,Math.floor(x));return mix(lab(stops[i]),lab(stops[i+1]),x-i);};

// ---- boards
const centers=new WeakMap();
function centerOf(q){let A=0,X=0,Y=0;for(let i=0;i<q.length;i+=2){const j=(i+2)%q.length,c=q[i]*q[j+1]-q[j]*q[i+1];A+=c;X+=(q[i]+q[j])*c;Y+=(q[i+1]+q[j+1])*c;}return[X/(3*A),Y/(3*A)];}
function geo(shape,size){const S=SHAPES[shape][size];if(!centers.has(S)){const c=S.t.map(centerOf),X=c.map((p)=>p[0]),Y=c.map((p)=>p[1]),x0=Math.min(...X),x1=Math.max(...X),y0=Math.min(...Y),y1=Math.max(...Y);
    const at=(u,v)=>{const x=x0+u*(x1-x0),y=y0+v*(y1-y0);let b=0;c.forEach((p,i)=>{if(Math.hypot(p[0]-x,p[1]-y)<Math.hypot(c[b][0]-x,c[b][1]-y))b=i;});return b;};
    const spots=[[0,0],[1,0],[0,1],[1,1]];if(S.t.length>60)spots.push([.5,0],[.5,1],[0,.5],[1,.5]);
    centers.set(S,{S,c,uv:c.map((p)=>[(p[0]-x0)/(x1-x0),(p[1]-y0)/(y1-y0)]),fix:[...new Set(spots.map((s)=>at(...s)))]});}
  return centers.get(S);}
function blend(g,L){return g.uv.map(([u,v])=>mix(mix(L[0],L[1],u),mix(L[2],L[3],u),v));}
function closest(cols){let m=9;for(let i=0;i<cols.length;i++)for(let j=0;j<i;j++)m=Math.min(m,dist(cols[i],cols[j]));return m;}
const SAME=.011; // colors nearer than this count as the same tile
function dailyShapes(day){const r=rng('shapes'+Math.floor(day/5)),k=Object.keys(SHAPES);for(let i=4;i>0;i--){const j=Math.floor(r()*(i+1));[k[i],k[j]]=[k[j],k[i]];}const o=((day%5)+5)%5;return{main:k[o],quick:k[(o+2)%5],long:k[(o+3)%5]};}
const cache={};
function board(id){ if(cache[id])return cache[id];
  const a=id.split(':');let shape,size,L,names=null,title,note;
  if(a[0]==='d'){const day=dayNum(a[1]);shape=dailyShapes(day)[a[2]];size=SIZES[a[2]];const g=geo(shape,size);
    const usable=PIGMENTS.map((_,i)=>i).filter((i)=>!['Lamp black','Lead white'].includes(PIGMENTS[i][0]));let best=-1;
    for(let k=0;k<14;k++){const r=rng(id+'/'+k),pick=[];while(pick.length<4){const i=usable[Math.floor(r()*usable.length)];if(!pick.includes(i))pick.push(i);}
      const l=pick.map((i)=>lab(PIGMENTS[i][1])),cols=blend(g,l),vivid=cols.reduce((s,c)=>s+Math.hypot(c[1],c[2]),0)/cols.length,score=Math.min(closest(cols),.022)+vivid*.12;
      if(score>best){best=score;L=l;names=pick;}}
    title=SHAPE_NAMES[shape];note=SHAPE_NOTES[shape];
  }else if(a[0]==='e'){const e=EVENTS.find((x)=>x.id===a[1]),n=+a[3],t=(n-1)/11;shape=['seed','rhomb','hat','rose','cairo'][n%5];size=n<9?(n%3===0?1:n<4?0:1):2;
    const sh=(c,d)=>[c[0]+d,c[1],c[2]];L=[sh(ramp(e.stops,t-.12),-.08),ramp(e.stops,t+.2),ramp(e.stops,t-.2),sh(ramp(e.stops,t+.1),.1)];title=(e.id==='night'?'Night ':'Day ')+n;note=e.name;
  }else{shape=a[1];size=1;names=a[2].split(',').map(Number);L=names.map((i)=>lab(PIGMENTS[i][1]));title='Your board';note='Mixed from your own shelf.';}
  const g=geo(shape,size),labs=blend(g,L);
  return cache[id]={id,shape,size,geo:g,labs,cols:labs.map(hex),fix:g.fix,names,title,note,n:g.S.t.length};}
const inPlace=(b,p,i)=>p[i]===i||dist(b.labs[p[i]],b.labs[i])<SAME;
const solved=(b,p)=>p.every((_,i)=>inPlace(b,p,i));
function shuffled(b){const f=[];for(let i=0;i<b.n;i++)if(!b.fix.includes(i))f.push(i);let p;
  do{const s=f.slice();for(let i=s.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[s[i],s[j]]=[s[j],s[i]];}p=Array.from({length:b.n},(_,i)=>i);s.forEach((x,i)=>{p[x]=s[(i+1)%s.length];});}while(solved(b,p)&&f.some((i)=>dist(b.labs[i],b.labs[f[0]])>=SAME));
  return p;}

// ---- events
function eventState(today){const n=dayNum(today),y=+today.slice(0,4);let next=null;
  for(const yy of[y-1,y,y+1])for(const e of EVENTS){const s=dayNum(yy+'-'+pad(e.m)+'-'+pad(e.d));
    if(n>=s&&n<s+EVENT_DAYS)return{live:true,e,year:yy,start:s,open:Math.min(12,n-s+1),ends:numKey(s+EVENT_DAYS-1),last:numKey(s+11)};
    if(s>n&&(!next||s<next.start))next={live:false,e,year:yy,start:s,open:0,ends:numKey(s+EVENT_DAYS-1),last:numKey(s+11)};}
  return next;}
const eventId=(ev,n)=>['e',ev.e.id,ev.year,n].join(':');

// ---- saved progress
const KEY='madder:v1';
const newPlayer=(name,today)=>({name,since:today,found:Object.fromEntries(STARTERS.map((i)=>[i,''])),done:{},prog:{},mix:{shape:'seed',cs:[1,3,0,2].map((i)=>STARTERS[i])},bg:0});
const eventCount=(pl,ev)=>{let c=0;for(let i=1;i<=12;i++)if(pl.done[eventId(ev,i)])c++;return c;};
const hidden=(pl)=>PIGMENTS.map((_,i)=>i).filter((i)=>!(i in pl.found)&&!EVENT_OF[i]);
function dailyGift(pl,seed){const h=hidden(pl);return h.length?h[Math.floor(rng('gift'+seed)()*h.length)]:-1;}
// Records a finished board and returns the pigments it earned.
function finish(pl,id,moves,today){const first=!(id in pl.done),got=[];if(first||moves<pl.done[id])pl.done[id]=moves;delete pl.prog[id];if(!first)return got;
  const give=(i)=>{if(i>=0&&!(i in pl.found)){pl.found[i]=today;got.push(i);}},a=id.split(':');
  if(a[0]==='d'){if(a[2]==='main')give(dailyGift(pl,a[1]));if(['main','quick','long'].every((s)=>('d:'+a[1]+':'+s)in pl.done))give(dailyGift(pl,a[1]+'+'));}
  if(a[0]==='e'){const ev={e:EVENTS.find((x)=>x.id===a[1]),year:a[2]},c=eventCount(pl,ev);GIFT_AT.forEach((n,k)=>{if(c>=n)give(pigIndex(ev.e.gifts[k]));});}
  return got;}
function tidy(pl,today){const n=dayNum(today);for(const id in pl.prog){const a=id.split(':');if(a[0]==='d'&&dayNum(a[1])<n-7||a[0]==='x'&&n-(pl.prog[id].d||0)>30||a[0]==='e'&&+a[2]<+today.slice(0,4)-1)delete pl.prog[id];}}
// Moving to another phone: a text code. Loading one adds to what is there and never removes anything.
const packCode=(pl)=>'MADDER1.'+btoa(unescape(encodeURIComponent(JSON.stringify({name:pl.name,since:pl.since,found:pl.found,done:pl.done,prog:pl.prog}))));
function readCode(txt){const t=String(txt).replace(/\s+/g,'');if(!t.startsWith('MADDER1.'))throw Error('code');const o=JSON.parse(decodeURIComponent(escape(atob(t.slice(8)))));
  const day=/^\d{4}-\d\d-\d\d$/,idOk=/^(d:\d{4}-\d\d-\d\d:(quick|main|long)|e:(green|noon|harvest|night):\d{4}:([1-9]|1[0-2])|x:(hat|rhomb|seed|cairo|rose):\d+,\d+,\d+,\d+)$/,r={since:day.test(o.since)?o.since:null,found:{},done:{},prog:{}};
  const ok=(id)=>idOk.test(id)&&(id[0]!=='x'||id.split(':')[2].split(',').every((i)=>+i<PIGMENTS.length));
  for(const k in o.found)if(/^\d+$/.test(k)&&PIGMENTS[k]&&(o.found[k]===''||day.test(o.found[k])))r.found[k]=o.found[k];
  for(const k in o.done)if(ok(k)&&Number.isInteger(o.done[k]))r.done[k]=o.done[k];
  for(const k in o.prog){const q=o.prog[k];if(ok(k)&&q&&Array.isArray(q.p)){const b=board(k);if(q.p.length===b.n&&new Set(q.p).size===b.n&&q.p.every((v)=>Number.isInteger(v)&&v>=0&&v<b.n)&&b.fix.every((i)=>q.p[i]===i))r.prog[k]={p:q.p,m:q.m|0,d:q.d|0};}}
  return r;}
function mergeInto(pl,o){const n0=Object.keys(pl.found).length;for(const k in o.found)if(!(k in pl.found)||(o.found[k]&&o.found[k]<pl.found[k]))pl.found[k]=o.found[k];
  for(const k in o.done)if(!(k in pl.done)||o.done[k]<pl.done[k])pl.done[k]=o.done[k];
  for(const k in o.prog)if(!(k in pl.done)&&(!pl.prog[k]||pl.prog[k].m<o.prog[k].m))pl.prog[k]=o.prog[k];
  for(const k in pl.done)if(k in o.done)delete pl.prog[k];if(o.since&&o.since<pl.since)pl.since=o.since;return Object.keys(pl.found).length-n0;}
if(typeof module!=='undefined')module.exports={PIGMENTS,SHAPES,EVENTS,board,closest,solved,shuffled,eventState,eventId,newPlayer,finish,packCode,readCode,mergeInto,dayKey,dayNum,numKey,dailyShapes,hidden,tidy,inPlace,EVENT_OF};
