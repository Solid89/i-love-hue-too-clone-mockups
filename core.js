// Game rules with no page code: colors, boards, daily puzzles, events, saved progress.
const SIZES={quick:0,main:1,long:2};
const SHAPE_NAMES={hat:'The hat',rhomb:'Rhombs',seed:'Sunflower',cairo:'Cairo',rose:'Rose',brick:'Herringbone',scale:'Scales',floret:'Florets',spiral:'Spiral',glass:'Glass'};
const SHAPE_NOTES={
  hat:'Every tile is the same shape, called the hat. It can cover a floor of any size and never fall into a repeating pattern.',
  rhomb:'Two diamonds, one wide and one narrow. Fitted together this way, they never settle into a repeating pattern.',
  seed:'The tiles spiral out the way seeds do in the head of a sunflower.',
  cairo:'Five-sided tiles, named after the paving on some streets in Cairo.',
  rose:'Rings of kites that open out like petals from the center.',
  brick:'Bricks laid in a zigzag, the way old wooden floors often are.',
  scale:'Rounded tiles that overlap in rows, like the scales of a fish.',
  floret:'Five-sided petals, set six to a flower.',
  spiral:'Curved tiles that wind out from a round center.',
  glass:'No two tiles are alike, as in a stained glass window.'};
const EVENTS=[
  {id:'green',name:'First Green',m:3,d:20,text:'Twelve boards for the first days of spring, from dark soil to blossom. Each one you finish colors a petal.',stops:['#2b3a33','#2f7d57','#8fbf4f','#f0df72','#f3a3b8'],gifts:['Sap green','Cobalt green','Aureolin']},
  {id:'noon',name:'High Noon',m:6,d:20,text:'Twelve boards for the longest days of the year, from noon to the last of the light. Each one you finish colors a petal.',stops:['#f6e27a','#f7a63a','#e8553a','#c23a7a','#3f3f9e'],gifts:['Cadmium yellow','Realgar','Cerulean']},
  {id:'harvest',name:'Harvest',m:9,d:22,text:'Twelve boards for shorter days, from ripe grain to dusk. Each one you finish colors a petal.',stops:['#f0c04a','#dd7a2c','#b33a2a','#7a2440','#4a3a78'],gifts:['Raw sienna',"Dragon's blood",'Weld']},
  {id:'night',name:'The Long Night',m:12,d:21,text:'Twelve boards, starting on the longest night of the year. Each one you finish lights a petal, a little brighter than the last.',stops:['#1f2558','#55368f','#b64a7e','#ef7a50','#f7cc62'],gifts:['Lamp black','Egyptian blue','Orpiment']}];
const GIFT_AT=[4,8,12], EVENT_DAYS=14;
const pigIndex=(n)=>PIGMENTS.findIndex((p)=>p[0]===n);
const EVENT_OF={}; EVENTS.forEach((e)=>e.gifts.forEach((g)=>{EVENT_OF[pigIndex(g)]=e;}));
const STARTERS=['Rose madder','Gamboge','Ultramarine','Verdigris'].map(pigIndex);

// ---- tile layouts
const centers=new WeakMap();
function centerOf(q){let A=0,X=0,Y=0;for(let i=0;i<q.length;i+=2){const j=(i+2)%q.length,c=q[i]*q[j+1]-q[j]*q[i+1];A+=c;X+=(q[i]+q[j])*c;Y+=(q[i+1]+q[j+1])*c;}return[X/(3*A),Y/(3*A)];}
const plain={};
function layout(k){ if(plain[k])return plain[k];const t=[];let w=1000,h;
  if(k[0]==='s'){const n=+k.slice(1),s=60,x=(w-s)/n;h=Math.min(420,x*2.1);for(let i=0;i<n;i++)t.push([i*x,0,(i+1)*x,0,(i+1)*x+s,h/2,(i+1)*x,h,i*x,h,i*x+s,h/2]);}
  else{const c=+k[1],r=+k[2],x=w/c;h=x*r;for(let j=0;j<r;j++)for(let i=0;i<c;i++)t.push([i*x,j*x,(i+1)*x,j*x,(i+1)*x,(j+1)*x,i*x,(j+1)*x]);}
  return plain[k]={w,h,t};}
function geo(shape,size){const S=size===undefined?layout(shape):SHAPES[shape][size];if(!centers.has(S)){const c=S.t.map(centerOf),X=c.map((p)=>p[0]),Y=c.map((p)=>p[1]),x0=Math.min(...X),x1=Math.max(...X),y0=Math.min(...Y),y1=Math.max(...Y);
    const at=(u,v)=>{const x=x0+u*(x1-x0),y=y0+v*(y1-y0);let b=0;c.forEach((p,i)=>{if(Math.hypot(p[0]-x,p[1]-y)<Math.hypot(c[b][0]-x,c[b][1]-y))b=i;});return b;};
    const spots=[[0,0],[1,0],[0,1],[1,1]];if(S.t.length>60)spots.push([.5,0],[.5,1],[0,.5],[1,.5]);
    centers.set(S,{S,c,uv:c.map((p)=>[(p[0]-x0)/(x1-x0),y1-y0<1?0:(p[1]-y0)/(y1-y0)]),fix:[...new Set(spots.map((s)=>at(...s)))]});}
  return centers.get(S);}

// ---- the level path: 300 levels in twenty chapters of 15.
// Each chapter: name, loose tiles at its start and end, how far apart its closest shades should be, and the mosaics it uses.
// The mosaic it introduces comes first. Layouts: 's5' is a strip of 5, 'g43' a grid 4 wide and 3 tall, 'hat0' a mosaic and its size.
const PER=15;
const CHAPTERS=[
  ['First colors',2,7,.1],['Across and down',3,10,.08],['Cairo',5,11,.062,['cairo']],['Sunflower',6,12,.056,['seed','cairo']],
  ['Herringbone',7,14,.052,['brick','seed','cairo']],['The hat',8,15,.048,['hat','brick','seed']],['Rhombs',9,16,.045,['rhomb','hat','cairo','brick']],
  ['Scales',10,17,.042,['scale','rhomb','seed','hat']],['Rose',11,19,.04,['rose','scale','brick','rhomb']],['Bigger boards',12,22,.036,['cairo','hat','seed','brick','scale'],1],
  ['Florets',13,24,.033,['floret','rose','rhomb','brick'],1],['Wide open',15,26,.031,['hat','floret','scale','seed','cairo'],1],['Spiral',17,28,.029,['spiral','floret','rose','rhomb'],1],
  ['Turning',19,31,.027,['brick','spiral','scale','seed','floret'],1],['Glass',21,34,.025,['glass','spiral','cairo','rhomb'],1],['Fewer dots',24,38,.024,['rose','glass','floret','brick','seed'],1],
  ['Long roads',28,46,.022,['scale','rhomb','glass','spiral','hat'],2],['Hundreds of hues',34,54,.02,['floret','cairo','rose','brick','seed'],2],['Almost bare',40,64,.018,['glass','spiral','scale','rhomb','cairo'],2],['Fine shades',46,76,.016,['seed','floret','brick','glass','rhomb'],2]
 ].map(([name,from,to,want,shapes,size=0],k)=>({name,from,to,want,shapes,size,stops:[k,k+1].map((x)=>['#f3b32a','#e4472f','#cf3a68','#7a3f9c','#3338ad','#3b93c6','#43a99a','#7db04f'][x%8])}));
const LAST=CHAPTERS.length*PER, LOCKS_UNTIL=45;
const STRIPS=['s5','s5','s6','s6','s6','s6','s7','s7','s7','s8','s7','s8','s8','s9','s9'],STRIP_LOOSE=[2,3,3,4,4,3,4,5,5,6,4,5,6,6,7];
const GRIDS=['g33','g33','g43','g43','g43','g33','g43','g44','g44','g44','g43','g44','g54','g54','g54'];
const roomFor=(shape,size)=>geo(shape,size).S.t.length-geo(shape,size).fix.length;
// Levels climb within a chapter, with an easier one after every fifth.
const LEVELS=CHAPTERS.flatMap((c,k)=>Array.from({length:PER},(_,i)=>{
  const rest=i===5||i===10,t=i/(PER-1);let loose=Math.round((c.from+(c.to-c.from)*t)*(rest?.7:1)),lay;
  if(k===0){lay=[STRIPS[i]];loose=STRIP_LOOSE[i];} else if(k===1) lay=[GRIDS[i]];
  else{const n=c.shapes.length,shape=n===1||i<2||i%2===1&&n<5?c.shapes[0]:c.shapes[(n<5?1:0)+(n<5?(i>>1)%(n-1):i%n)];let size=c.size;
    while(size<2&&roomFor(shape,size)<loose)size++;while(size>0&&!c.size&&roomFor(shape,size-1)>=loose)size--;lay=[shape,size];}
  if(k===2&&i>1&&i%2===0)lay=[i<8?'g44':'g54']; // the first mosaic takes turns with grids
  return{lay,loose:Math.max(2,loose),want:c.want*(rest?1.25:1),rest,ch:k};}));
const NEW_SHAPES={};CHAPTERS.forEach((c,k)=>{if(k>1&&!CHAPTERS.slice(0,k).some((d)=>d.shapes&&d.shapes.includes(c.shapes[0])))NEW_SHAPES[c.shapes[0]]=k*PER+1;});
const PATH_GIFTS=[3,...Array.from({length:LAST/PER},(_,i)=>(i+1)*PER)];
const OPENS={shelf:3,mix:20,quick:45,event:75,main:120,long:180};
const OPEN_TEXT={3:'Your shelf is open. The pigments you find are kept there.',20:'Mix is open. Make boards from your own pigments.',45:'Today is open, with a small new board every day.',75:'Seasonal events are open.',120:'The main daily board is open.',180:'The long daily board is open.',300:'Endless is open. There is always another board.'};
const TIPS={1:'Two tiles are in the wrong place. Drag one onto the other so the colors change smoothly.',2:'Tiles with a dot are right and stay put. Sort the others.',3:'Stuck? Hold the peek button to see the finished board.',4:'As you drag, an outline shows which tile you will swap with.',5:'Find the tile closest to the dotted one, and work along from there.',
  6:'A lighter one. Every few levels there is a board to rest on.',16:'Now colors change across and down. Look at the neighbors on every side.',18:'Start beside a dotted tile, where there is most to compare.',31:'New shape, same idea: five-sided tiles.',34:'Place the odd ones out first. The close shades get easier once they are gone.',46:'From here a tile no longer gets a dot when you place it right.',
  136:'More tiles from here, but many are already right.',226:'Fewer dots to lean on. Sort by area first, then fine-tune.',286:'The last chapter. Try another background if two shades look alike.'};
for(const k in NEW_SHAPES)if(!TIPS[NEW_SHAPES[k]])TIPS[NEW_SHAPES[k]]='A new shape: '+SHAPE_NAMES[k].toLowerCase()+'.';
const pathDone=(pl)=>{let n=0;while(n<LAST&&('p:'+(n+1))in pl.done)n++;return n;};
const isOpen=(pl,k)=>!!pl.open||!!(pl.had&&pl.had[k])||!(k in OPENS)||pathDone(pl)>=OPENS[k];
const tabOpen=(pl,t)=>isOpen(pl,t==='today'?'quick':t);
const shapeOpen=(pl,s)=>['hat','rhomb','seed','cairo','rose'].includes(s)||!!pl.open||pathDone(pl)>=NEW_SHAPES[s];
const endlessOpen=(pl)=>!!pl.open||pathDone(pl)>=LAST;
// Version 2 stretched the path from 60 levels to 300. Players keep what the shorter path had opened for them.
const OLD_OPENS={shelf:3,mix:12,quick:25,event:30,main:40,long:50};
function upgrade(pl){if(pl.pv===2)return pl;const n=pathDone(pl);pl.had=pl.had||{};for(const k in OLD_OPENS)if(n>=OLD_OPENS[k])pl.had[k]=1;for(const id in pl.prog)if(id.startsWith('p:'))delete pl.prog[id];pl.endless=pl.endless||0;pl.pv=2;return pl;}
const heroSize=(pl)=>isOpen(pl,'main')?'main':'quick';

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
function blend(g,L){return g.uv.map(([u,v])=>mix(mix(L[0],L[1],u),mix(L[2],L[3],u),v));}
function closest(cols){let m=9;for(let i=0;i<cols.length;i++)for(let j=0;j<i;j++)m=Math.min(m,dist(cols[i],cols[j]));return m;}
const SAME=.011; // colors nearer than this count as the same tile
// From 27 December 2026 the daily boards use all ten shapes. Earlier days keep the boards they always had.
const TEN_FROM=20814;
function dailyShapes(day){if(day>=TEN_FROM){const r=rng('ten'+Math.floor((day-TEN_FROM)/10)),k=Object.keys(SHAPES);for(let i=9;i>0;i--){const j=Math.floor(r()*(i+1));[k[i],k[j]]=[k[j],k[i]];}const o=(day-TEN_FROM)%10;return{main:k[o],quick:k[(o+3)%10],long:k[(o+7)%10]};}
  const r=rng('shapes'+Math.floor(day/5)),k=Object.keys(SHAPES).slice(0,5);for(let i=4;i>0;i--){const j=Math.floor(r()*(i+1));[k[i],k[j]]=[k[j],k[i]];}const o=((day%5)+5)%5;return{main:k[o],quick:k[(o+2)%5],long:k[(o+3)%5]};}
const cache={};
function board(id){ if(cache[id])return cache[id];
  const a=id.split(':');if(a[0]==='p')return cache[id]=levelBoard(id,+a[1]);if(a[0]==='n')return cache[id]=endlessBoard(id,+a[1]);let shape,size,L,names=null,title,note;
  if(a[0]==='d'){const day=dayNum(a[1]);shape=dailyShapes(day)[a[2]];size=SIZES[a[2]];const g=geo(shape,size);
    const usable=PIGMENTS.map((_,i)=>i).filter((i)=>!['Lamp black','Lead white'].includes(PIGMENTS[i][0]));let best=-1;
    for(let k=0;k<14;k++){const r=rng(id+'/'+k),pick=[];while(pick.length<4){const i=usable[Math.floor(r()*usable.length)];if(!pick.includes(i))pick.push(i);}
      const l=pick.map((i)=>lab(PIGMENTS[i][1])),cols=blend(g,l),vivid=cols.reduce((s,c)=>s+Math.hypot(c[1],c[2]),0)/cols.length,score=Math.min(closest(cols),.022)+vivid*.12;
      if(score>best){best=score;L=l;names=pick;}}
    title=SHAPE_NAMES[shape];note=SHAPE_NOTES[shape];
  }else if(a[0]==='e'){const e=EVENTS.find((x)=>x.id===a[1]),n=+a[3],t=(n-1)/11;shape=['seed','rhomb','hat','rose','cairo'][n%5];size=n<9?(n%3===0?1:n<4?0:1):2;
    const sh=(c,d)=>[c[0]+d,c[1],c[2]];L=[sh(ramp(e.stops,t-.12),-.08),ramp(e.stops,t+.2),ramp(e.stops,t-.2),sh(ramp(e.stops,t+.1),.1)];title=(e.id==='night'?'Night ':'Day ')+n;note=e.name;
  }else{shape=a[1];size=+(a[3]??1);names=a[2].split(',').map(Number);L=names.map((i)=>lab(PIGMENTS[i][1]));title='Your board';note='Mixed from your own shelf.';}
  const g=geo(shape,size),labs=blend(g,L);
  return cache[id]={id,shape,size,geo:g,labs,cols:labs.map(hex),fix:g.fix,names,title,note,n:g.S.t.length};}
function makeBoard(id,spec,more){const{lay,loose,want}=spec,g=geo(...lay),N=g.S.t.length,ends=[...new Set(lay[0][0]==='s'&&lay.length===1?[0,N-1]:g.fix)];
  const usable=PIGMENTS.map((_,i)=>i).filter((i)=>!['Lamp black','Lead white'].includes(PIGMENTS[i][0]));let best=-1e9,out;
  for(let c=0;c<40;c++){const r=rng(id+'/'+c),pick=[];while(pick.length<4){const i=usable[Math.floor(r()*usable.length)];if(!pick.includes(i))pick.push(i);}
    const labs=blend(g,pick.map((i)=>lab(PIGMENTS[i][1]))),free=labs.map((_,i)=>i).filter((i)=>!ends.includes(i));
    for(let i=free.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[free[i],free[j]]=[free[j],free[i]];}
    const mv=free.slice(0,loose),near=closest(mv.map((i)=>labs[i])),vivid=labs.reduce((s,c)=>s+Math.hypot(c[1],c[2]),0)/N,score=Math.min(near/want,1)+vivid*2-(id==='p:1'&&Math.abs(mv[0]-mv[1])<2?9:0);
    if(score>best){best=score;out={labs,mv};}}
  return{id,geo:g,labs:out.labs,cols:out.labs.map(hex),fix:out.labs.map((_,i)=>i).filter((i)=>!out.mv.includes(i)),names:null,n:N,tip:'',...more};}
const levelBoard=(id,n)=>makeBoard(id,LEVELS[n-1],{level:n,title:'Level '+n,note:CHAPTERS[LEVELS[n-1].ch].name,lock:n<=LOCKS_UNTIL,tip:TIPS[n]||''});
// Endless: every board can be made from its number alone. Five steps up, then back to an easier one.
function endlessSpec(n){const k=Object.keys(SHAPES),r=rng('order'+Math.floor((n-1)/10));for(let i=9;i>0;i--){const j=Math.floor(r()*(i+1));[k[i],k[j]]=[k[j],k[i]];}
  const step=(n-1)%5,shape=k[(n-1)%10],size=step<2?1:2;return{lay:[shape,size],loose:Math.min([24,34,46,58,72][step],roomFor(shape,size)),want:[.026,.022,.02,.018,.016][step]};}
const endlessBoard=(id,n)=>makeBoard(id,endlessSpec(n),{title:'Endless '+n,note:'Endless',endless:n});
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
const newPlayer=(name,today)=>({name,pv:2,endless:0,since:today,found:Object.fromEntries(STARTERS.map((i)=>[i,''])),done:{},prog:{},mix:{shape:'seed',size:0,cs:[1,3,0,2].map((i)=>STARTERS[i])},bg:0});
const eventCount=(pl,ev)=>{let c=0;for(let i=1;i<=12;i++)if(pl.done[eventId(ev,i)])c++;return c;};
const hidden=(pl)=>PIGMENTS.map((_,i)=>i).filter((i)=>!(i in pl.found)&&!EVENT_OF[i]);
function dailyGift(pl,seed){const h=hidden(pl);return h.length?h[Math.floor(rng('gift'+seed)()*h.length)]:-1;}
// Records a finished board and returns the pigments it earned.
function finish(pl,id,moves,today){if(id.startsWith('n:')){const n=+id.slice(2),got=[];delete pl.prog[id];if(n>pl.endless){pl.endless=n;if(n%10===0){const i=dailyGift(pl,'endless'+n);if(i>=0){pl.found[i]=today;got.push(i);}}}return got;}
  const first=!(id in pl.done),got=[];if(first||moves<pl.done[id])pl.done[id]=moves;delete pl.prog[id];if(!first)return got;
  const give=(i)=>{if(i>=0&&!(i in pl.found)){pl.found[i]=today;got.push(i);}},a=id.split(':');
  if(a[0]==='p'&&PATH_GIFTS.includes(+a[1]))give(dailyGift(pl,'path'+a[1]));
  if(a[0]==='d'){if(a[2]===heroSize(pl))give(dailyGift(pl,a[1]));if(['main','quick','long'].every((s)=>('d:'+a[1]+':'+s)in pl.done))give(dailyGift(pl,a[1]+'+'));}
  if(a[0]==='e'){const ev={e:EVENTS.find((x)=>x.id===a[1]),year:a[2]},c=eventCount(pl,ev);GIFT_AT.forEach((n,k)=>{if(c>=n)give(pigIndex(ev.e.gifts[k]));});}
  return got;}
function tidy(pl,today){const n=dayNum(today);for(const id in pl.prog){const a=id.split(':');if(a[0]==='d'&&dayNum(a[1])<n-7||a[0]==='x'&&n-(pl.prog[id].d||0)>30||a[0]==='e'&&+a[2]<+today.slice(0,4)-1)delete pl.prog[id];}}
// Moving to another phone: a text code. Loading one adds to what is there and never removes anything.
const packCode=(pl)=>'MADDER1.'+btoa(unescape(encodeURIComponent(JSON.stringify({name:pl.name,since:pl.since,pv:pl.pv,had:pl.had,endless:pl.endless,open:!!pl.open,found:pl.found,done:pl.done,prog:pl.prog}))));
function readCode(txt){const t=String(txt).replace(/\s+/g,'');if(!t.startsWith('MADDER1.'))throw Error('code');const o=JSON.parse(decodeURIComponent(escape(atob(t.slice(8)))));
  const day=/^\d{4}-\d\d-\d\d$/,idOk=/^(d:\d{4}-\d\d-\d\d:(quick|main|long)|e:(green|noon|harvest|night):\d{4}:([1-9]|1[0-2])|x:(hat|rhomb|seed|cairo|rose|brick|scale|floret|spiral|glass):\d+,\d+,\d+,\d+(:[02])?|p:([1-9]|[1-9]\d|[12]\d\d|300)|n:[1-9]\d{0,4})$/,r={pv:o.pv===2?2:1,had:{},endless:Number.isInteger(o.endless)&&o.endless>0&&o.endless<1e5?o.endless:0,since:day.test(o.since)?o.since:null,open:o.open===undefined?Object.keys(o.done||{}).length>0:o.open===true,found:{},done:{},prog:{}};
  const ok=(id)=>idOk.test(id)&&(id[0]!=='x'||id.split(':')[2].split(',').every((i)=>+i<PIGMENTS.length));
  for(const k in o.found)if(/^\d+$/.test(k)&&PIGMENTS[k]&&(o.found[k]===''||day.test(o.found[k])))r.found[k]=o.found[k];
  for(const k in o.done)if(ok(k)&&Number.isInteger(o.done[k]))r.done[k]=o.done[k];
  for(const k in OLD_OPENS)if(o.had&&o.had[k])r.had[k]=1;
  for(const k in o.prog){const q=o.prog[k];if(!(r.pv!==2&&k.startsWith('p:'))&&ok(k)&&q&&Array.isArray(q.p)){const b=board(k);if(q.p.length===b.n&&new Set(q.p).size===b.n&&q.p.every((v)=>Number.isInteger(v)&&v>=0&&v<b.n)&&b.fix.every((i)=>q.p[i]===i))r.prog[k]={p:q.p,m:q.m|0,d:q.d|0};}}
  return upgrade(r);}
function mergeInto(pl,o){if(o.open)pl.open=true;pl.had={...pl.had,...o.had};pl.endless=Math.max(pl.endless||0,o.endless||0);const n0=Object.keys(pl.found).length;for(const k in o.found)if(!(k in pl.found)||(o.found[k]&&o.found[k]<pl.found[k]))pl.found[k]=o.found[k];
  for(const k in o.done)if(!(k in pl.done)||o.done[k]<pl.done[k])pl.done[k]=o.done[k];
  for(const k in o.prog)if(!(k in pl.done)&&(!pl.prog[k]||pl.prog[k].m<o.prog[k].m))pl.prog[k]=o.prog[k];
  for(const k in pl.done)if(k in o.done)delete pl.prog[k];for(const k in pl.prog)if(k.startsWith('n:')&&+k.slice(2)<=pl.endless)delete pl.prog[k];if(o.since&&o.since<pl.since)pl.since=o.since;return Object.keys(pl.found).length-n0;}
if(typeof module!=='undefined')module.exports={PIGMENTS,SHAPES,EVENTS,board,closest,solved,shuffled,eventState,eventId,newPlayer,finish,packCode,readCode,mergeInto,dayKey,dayNum,numKey,dailyShapes,hidden,tidy,inPlace,EVENT_OF,LEVELS,LAST,CHAPTERS,pathDone,isOpen,tabOpen,OPENS,PATH_GIFTS,dist,NEW_SHAPES,upgrade,shapeOpen,endlessOpen,endlessSpec,geo,PER};
