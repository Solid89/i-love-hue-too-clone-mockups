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
EVENTS.forEach((e)=>{e.twist={green:'mirror',noon:'single',harvest:'memory',night:'lantern'}[e.id];});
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
// Twists: now and then a board plays differently.
const TWIST_ORDER=['memory','single','mirror','lantern'];
const TWISTS={memory:{name:'Memory',tip:'A few colors here are out of place on purpose. Look closely, then put them back from memory.'},
  mirror:{name:'Mirror',tip:'The two halves match, so most colors appear twice.'},
  single:{name:'One pigment',tip:'One pigment all over, from pale to deep and from dull to vivid.'},
  lantern:{name:'Lantern',tip:'Your finger carries the light. Slide it around to see.'}};
const roomFor=(shape,size)=>geo(shape,size).S.t.length-geo(shape,size).fix.length;
// Levels climb within a chapter, with an easier one after every fifth.
const LEVELS=CHAPTERS.flatMap((c,k)=>Array.from({length:PER},(_,i)=>{
  const rest=i===5||i===10,t=i/(PER-1);let loose=Math.round((c.from+(c.to-c.from)*t)*(rest?.7:1)),lay;
  if(k===0){lay=[STRIPS[i]];loose=STRIP_LOOSE[i];} else if(k===1) lay=[GRIDS[i]];
  else{const n=c.shapes.length,shape=n===1||i<2||i%2===1&&n<5?c.shapes[0]:c.shapes[(n<5?1:0)+(n<5?(i>>1)%(n-1):i%n)];let size=c.size;
    while(size<2&&roomFor(shape,size)<loose)size++;while(size>0&&!c.size&&roomFor(shape,size-1)>=loose)size--;lay=[shape,size];}
  if(k===2&&i>1&&i%2===0)lay=[i<8?'g44':'g54']; // the first mosaic takes turns with grids
  const tw=k<2?null:i===7?TWIST_ORDER[(k-2)%4]:i===12&&k>5?TWIST_ORDER[k%4]:null;
  if(tw==='memory'){loose=Math.min(9,4+Math.floor((k-2)/3));lay=k<6?['g44']:[lay[0],0];}
  if(tw==='mirror'||tw==='single')loose=Math.min(loose,tw==='mirror'?24:30);
  return{lay,loose:Math.max(2,loose),want:c.want*(rest?1.25:1),rest,ch:k,tw};}));
const NEW_SHAPES={};CHAPTERS.forEach((c,k)=>{if(k>1&&!CHAPTERS.slice(0,k).some((d)=>d.shapes&&d.shapes.includes(c.shapes[0])))NEW_SHAPES[c.shapes[0]]=k*PER+1;});
const PATH_GIFTS=[3,...Array.from({length:LAST/PER},(_,i)=>(i+1)*PER)];
const OPENS={shelf:3,mix:20,quick:45,event:75,main:120,long:180};
const OPEN_TEXT={3:'Your shelf is open. The pigments you find are kept there.',20:'Mix is open. Make boards from your own pigments.',45:'Today is open, with a small new board every day.',75:'Events are open. There is a small one every weekend and a big one each season.',120:'The main daily board is open.',180:'The long daily board is open.',300:'Endless is open. There is always another board.'};
const TIPS={1:'Two tiles are in the wrong place. Drag one onto the other so the colors change smoothly.',2:'Tiles with a dot are right and stay put. Sort the others.',3:'Stuck? Hold the peek button to see the finished board.',4:'As you drag, an outline shows which tile you will swap with.',5:'Find the tile closest to the dotted one, and work along from there.',
  6:'A lighter one. Every few levels there is a board to rest on.',16:'Now colors change across and down. Look at the neighbors on every side.',18:'Start beside a dotted tile, where there is most to compare.',31:'New shape, same idea: five-sided tiles.',34:'Place the odd ones out first. The close shades get easier once they are gone.',46:'From here a tile you place right is never locked, whatever the casual mode setting.',
  136:'More tiles from here, but many are already right.',226:'Fewer dots to lean on. Sort by area first, then fine-tune.',286:'The last chapter. Try another background if two shades look alike.'};
for(const k in NEW_SHAPES)if(!TIPS[NEW_SHAPES[k]])TIPS[NEW_SHAPES[k]]='A new shape: '+SHAPE_NAMES[k].toLowerCase()+'.';
const pathDone=(pl)=>{let n=0;while(n<LAST&&('p:'+(n+1))in pl.done)n++;return n;};
const isOpen=(pl,k)=>!!pl.open||!!(pl.had&&pl.had[k])||!(k in OPENS)||pathDone(pl)>=OPENS[k];
const tabOpen=(pl,t)=>isOpen(pl,t==='today'?'quick':t);
const shapeOpen=(pl,s)=>['hat','rhomb','seed','cairo','rose'].includes(s)||!!pl.open||pathDone(pl)>=NEW_SHAPES[s];
const endlessOpen=(pl)=>!!pl.open||pathDone(pl)>=LAST;
// Version 2 stretched the path from 60 levels to 300. Players keep what the shorter path had opened for them.
const OLD_OPENS={shelf:3,mix:12,quick:25,event:30,main:40,long:50};
function upgrade(pl){pl.star=pl.star||{};pl.jar=pl.jar||0;if(pl.pv===2)return pl;const n=pathDone(pl);pl.had=pl.had||{};for(const k in OLD_OPENS)if(n>=OLD_OPENS[k])pl.had[k]=1;for(const id in pl.prog)if(id.startsWith('p:'))delete pl.prog[id];pl.endless=pl.endless||0;pl.pv=2;return pl;}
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
  }else if(a[0]==='w'){return cache[id]=weekendBoard(id,a[1],+a[2]);
  }else if(a[0]==='e'){const e=EVENTS.find((x)=>x.id===a[1]),n=+a[3],t=(n-1)/11;shape=['seed','rhomb','hat','rose','cairo'][n%5];size=n<9?(n%3===0?1:n<4?0:1):2;
    const sh=(c,d)=>[c[0]+d,c[1],c[2]];L=[sh(ramp(e.stops,t-.12),-.08),ramp(e.stops,t+.2),ramp(e.stops,t-.2),sh(ramp(e.stops,t+.1),.1)];title=(e.id==='night'?'Night ':'Day ')+n;note=e.name;
    if(n%3===0){const g=geo(shape,size),r=rng(id),free=g.c.map((_,i)=>i).filter((i)=>!g.fix.includes(i));for(let i=free.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[free[i],free[j]]=[free[j],free[i]];}
      const o=twisted(g,e.twist==='single'?[ramp(e.stops,t)]:L,free,e.twist,9);return cache[id]=pack(id,g,o,{title,note,tw:e.twist,tip:TWISTS[e.twist].tip});}
  }else{shape=a[1];size=+(a[3]??1);names=a[2].split(',').map(Number);L=names.map((i)=>lab(PIGMENTS[i][1]));title='Your board';note='Mixed from your own shelf.';}
  const g=geo(shape,size),labs=blend(g,L);
  return cache[id]={id,shape,size,geo:g,labs,cols:labs.map(hex),fix:g.fix,names,title,note,n:g.S.t.length};}
// Orders tiles so that the first few are the easiest to tell apart. With strict, look-alike pairs are left out.
function spread(labs,free,strict){const out=[];for(const th of strict?[.06,.045,.034,.028]:[.09,.06,.045,.034,.026,.018,.012,0])for(const i of free)if(!out.includes(i)&&out.every((j)=>{const d=dist(labs[i],labs[j]);return d>=th||strict&&d<SAME*.7;}))out.push(i);return out;}
const inGamut=(c)=>{let q=c.slice();for(let i=0;i<30&&dist(lab(hex(q)),q)>.01;i++)q=[q[0],q[1]*.93,q[2]*.93];return q;};
// Colors for a twisted board, and its loose tiles from easiest to hardest.
function twisted(g,L,free,tw,cap){
  if(tw==='mirror'){const labs=g.uv.map(([u,v])=>{const f=Math.abs(2*u-1);return mix(mix(L[0],L[1],f),mix(L[2],L[3],f),v);});return{labs,order:spread(labs,free,true)};}
  if(tw==='single'){const[,a,b]=L[0],k=.17/Math.max(.05,Math.hypot(a,b)),c=(l,s)=>inGamut([l,a*k*s,b*k*s]),labs=blend(g,[c(.9,.12),c(.76,1),c(.36,.1),c(.44,.95)]);return{labs,order:spread(labs,free)};}
  const labs=blend(g,L),order=spread(labs,free);if(tw!=='memory')return{labs,order};
  const o=order.slice(0,cap),out=labs.slice(),s=Math.max(1,o.length>>1);o.forEach((x,i)=>{out[x]=labs[o[(i+s)%o.length]];});return{labs:out,order:o};}
const pack=(id,g,o,more)=>({id,geo:g,labs:o.labs,cols:o.labs.map(hex),order:o.order,fix:o.labs.map((_,i)=>i).filter((i)=>!o.order.includes(i)),names:null,n:o.labs.length,lock:more.tw==='memory',...more});

// ---- boards matched to the player: everyone gets the same colors and shape, with more tiles already placed for newer players
const REACH={quick:1,main:1.25,long:1.6};
function skill(pl){const n=pathDone(pl);if(pl.full||n>=LAST)return 1e9;return Math.max(...LEVELS.slice(Math.max(0,n-6),n+1).filter((l)=>!l.tw).map((l)=>l.loose));}
const room=(b)=>b.n-b.fix.length;
function looseFor(pl,id){const a=id.split(':'),b=board(id),k=a[0]==='d'?REACH[a[2]]:a[0]==='e'?.8+(a[3]-1)/11*.7:a[0]==='w'?[.8,1,1.25][a[2]-1]:a[0]==='x'?1.2:0;
  return k?Math.min(room(b),Math.max(4,Math.round(skill(pl)*k*(b.tw==='memory'?.4:1)))):room(b);}
function fitted(id,loose){const b=board(id);if(!(loose<room(b)))return b;const key=id+'/'+loose;if(cache[key])return cache[key];
  if(!b.order){const r=rng('order'+id),f=b.labs.map((_,i)=>i).filter((i)=>!b.fix.includes(i));for(let i=f.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[f[i],f[j]]=[f[j],f[i]];}b.order=spread(b.labs,f);}
  const mv=new Set(b.order.slice(0,loose));return cache[key]={...b,fix:b.labs.map((_,i)=>i).filter((i)=>!mv.has(i))};}
// The board as this player sees it. One already begun keeps the size it began with.
const myBoard=(pl,id)=>{const q=pl.prog[id];return fitted(id,q?q.l||1e9:looseFor(pl,id));};
// Every shuffle can be sorted in one move fewer than its loose tiles. The target leaves some slack.
const target=(b)=>{const n=room(b)-1;return n+Math.ceil(n*.4);};
const fits=(b,p)=>Array.isArray(p)&&p.length===b.n&&b.fix.every((i)=>p[i]===i);

function makeBoard(id,spec,more){const{lay,loose,want}=spec,g=geo(...lay),N=g.S.t.length,ends=[...new Set(lay[0][0]==='s'&&lay.length===1?[0,N-1]:g.fix)];
  const usable=PIGMENTS.map((_,i)=>i).filter((i)=>!['Lamp black','Lead white'].includes(PIGMENTS[i][0]));let best=-1e9,out;
  if(spec.tw&&spec.tw!=='lantern'){for(let c=0;c<12;c++){const r=rng(id+'/t'+c),pick=[];while(pick.length<4){const i=usable[Math.floor(r()*usable.length)];if(!pick.includes(i))pick.push(i);}
      const free=g.c.map((_,i)=>i).filter((i)=>!ends.includes(i));for(let i=free.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[free[i],free[j]]=[free[j],free[i]];}
      const o=twisted(g,pick.map((i)=>lab(PIGMENTS[i][1])),free,spec.tw,loose);o.order=o.order.slice(0,loose);
      const vivid=o.labs.reduce((s,c)=>s+Math.hypot(c[1],c[2]),0)/N,score=o.order.length/loose*3+(spec.tw==='mirror'?0:Math.min(closest(o.order.map((i)=>o.labs[i]))/want,1))+vivid*2;if(score>best){best=score;out=o;}}
    return pack(id,g,out,{tw:spec.tw,...more,lock:more.lock||spec.tw==='memory'});}
  for(let c=0;c<40;c++){const r=rng(id+'/'+c),pick=[];while(pick.length<4){const i=usable[Math.floor(r()*usable.length)];if(!pick.includes(i))pick.push(i);}
    const labs=blend(g,pick.map((i)=>lab(PIGMENTS[i][1]))),free=labs.map((_,i)=>i).filter((i)=>!ends.includes(i));
    for(let i=free.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[free[i],free[j]]=[free[j],free[i]];}
    const mv=free.slice(0,loose),near=closest(mv.map((i)=>labs[i])),vivid=labs.reduce((s,c)=>s+Math.hypot(c[1],c[2]),0)/N,score=Math.min(near/want,1)+vivid*2-(id==='p:1'&&Math.abs(mv[0]-mv[1])<2?9:0);
    if(score>best){best=score;out={labs,mv};}}
  return{id,geo:g,labs:out.labs,cols:out.labs.map(hex),fix:out.labs.map((_,i)=>i).filter((i)=>!out.mv.includes(i)),names:null,n:N,tip:'',tw:spec.tw,...more};}
const levelBoard=(id,n)=>makeBoard(id,LEVELS[n-1],{level:n,title:'Level '+n,note:CHAPTERS[LEVELS[n-1].ch].name,lock:n<=LOCKS_UNTIL,tip:TIPS[n]||(LEVELS[n-1].tw?TWISTS[LEVELS[n-1].tw].tip:'')});
// Endless: every board can be made from its number alone. Five steps up, then back to an easier one.
function endlessSpec(n){const k=Object.keys(SHAPES),r=rng('order'+Math.floor((n-1)/10));for(let i=9;i>0;i--){const j=Math.floor(r()*(i+1));[k[i],k[j]]=[k[j],k[i]];}
  const step=(n-1)%5,shape=k[(n-1)%10],size=step<2?1:2;return{lay:[shape,size],loose:Math.min([24,34,46,58,72][step],roomFor(shape,size)),want:[.026,.022,.02,.018,.016][step]};}
const endlessBoard=(id,n)=>makeBoard(id,endlessSpec(n),{title:'Endless '+n,note:'Endless',endless:n});
// Weekend: three boards every Saturday and Sunday, with one twist for all three.
const saturday=(n)=>n-((n+5)%7);
function weekendState(today){const n=dayNum(today),s=saturday(n),live=n-s<2,sat=live?s:s+7;return{live,sat:numKey(sat),sun:numKey(sat+1),tw:weekendTwist(sat)};}
const weekendTwist=(sat)=>TWIST_ORDER[Math.floor((sat-2)/7)%4];
const weekendId=(w,n)=>'w:'+w.sat+':'+n;
const weekendCount=(pl,w)=>[1,2,3].filter((n)=>weekendId(w,n)in pl.done).length;
function weekendBoard(id,key,n){const tw=weekendTwist(dayNum(key)),k=Object.keys(SHAPES),r0=rng('week'+key);for(let i=9;i>0;i--){const j=Math.floor(r0()*(i+1));[k[i],k[j]]=[k[j],k[i]];}
  const g=geo(k[n],n===1||tw==='memory'?0:1),b=makeBoard(id,{lay:[k[n],n===1||tw==='memory'?0:1],loose:tw==='memory'?[5,7,9][n-1]:g.S.t.length-g.fix.length,want:.03,tw},{});
  return{...b,lock:tw==='memory',title:'Weekend '+n,note:'Weekend: '+TWISTS[tw].name,tip:TWISTS[tw].tip};}
const inPlace=(b,p,i)=>p[i]===i||dist(b.labs[p[i]],b.labs[i])<SAME;
// The swap that puts one more tile right: [from, to]. Prefers a misplaced twin over breaking a finished spot.
function helpMove(b,p){const i=p.findIndex((_,k)=>!inPlace(b,p,k));if(i<0)return null;const k=p.findIndex((t,j)=>j!==i&&!inPlace(b,p,j)&&dist(b.labs[t],b.labs[i])<SAME);return[k<0?p.indexOf(i):k,i];}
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
const newPlayer=(name,today)=>({name,pv:2,endless:0,jar:0,star:{},since:today,found:Object.fromEntries(STARTERS.map((i)=>[i,''])),done:{},prog:{},mix:{shape:'seed',size:0,cs:[1,3,0,2].map((i)=>STARTERS[i])},bg:0});
const eventCount=(pl,ev)=>{let c=0;for(let i=1;i<=12;i++)if(pl.done[eventId(ev,i)])c++;return c;};
const hidden=(pl)=>PIGMENTS.map((_,i)=>i).filter((i)=>!(i in pl.found)&&!EVENT_OF[i]);
function dailyGift(pl,seed){const h=hidden(pl);return h.length?h[Math.floor(rng('gift'+seed)()*h.length)]:-1;}
// The path's pigments are held back for it, so the last one is found at level 300. Everything else fills the jar.
const JAR=6;
const stopsLeft=(pl)=>PATH_GIFTS.filter((n)=>!(('p:'+n)in pl.done)).length;
const spare=(pl)=>hidden(pl).length-stopsLeft(pl);
// With fewer pigments left than gift levels, the gifts are spread out evenly.
const giftDue=(left,stops)=>{if(left<1)return false;const c=Math.ceil(stops/left);return c===1||stops%c===1;};
function nextGift(pl){let left=hidden(pl).length,stops=stopsLeft(pl);for(const n of PATH_GIFTS){if(('p:'+n)in pl.done)continue;if(giftDue(left,stops))return n;stops--;}return 0;}
// Records a finished board and returns the pigments it earned.
function finish(pl,id,moves,today,star){const a=id.split(':'),got=[],stops=stopsLeft(pl);delete pl.prog[id];if(star)pl.star[id]=1;
  let first;if(a[0]==='n'){first=+a[1]>pl.endless;if(first)pl.endless=+a[1];}else{first=!(id in pl.done);if(first||moves<pl.done[id])pl.done[id]=moves;}
  if(!first)return got;
  const give=(i)=>{if(i>=0&&!(i in pl.found)){pl.found[i]=today;got.push(i);}};
  if(a[0]==='p'&&PATH_GIFTS.includes(+a[1])&&giftDue(hidden(pl).length,stops))give(dailyGift(pl,'path'+a[1]));
  if('dwn'.includes(a[0])&&spare(pl)>0){pl.jar++;if(pl.jar>=JAR){pl.jar=0;give(dailyGift(pl,id));}}
  if(a[0]==='e'){const ev={e:EVENTS.find((x)=>x.id===a[1]),year:a[2]},c=eventCount(pl,ev);GIFT_AT.forEach((n,k)=>{if(c>=n)give(pigIndex(ev.e.gifts[k]));});}
  return got;}

// ---- things to earn: sets of pigments open backgrounds, weekends open finishes, endless opens the last few backgrounds
const SETS=[
  {name:'From the ground',text:'Earth, dug up and washed.',has:['Red ochre','Yellow ochre','Raw umber','Burnt sienna','Green earth','Venetian red']},
  {name:'The dye pot',text:'Colors from roots, leaves, insects and sea snails.',has:['Rose madder','Carmine','Indigo','Tyrian purple']},
  {name:'Ground stone',text:'Bright minerals, crushed to powder.',has:['Vermilion','Malachite','Azurite','Ultramarine']},
  {name:'Handle with care',text:'Beautiful and poisonous.',has:['Red lead','Naples yellow',"Scheele's green",'Lead white']},
  {name:'Cobalt',text:'One metal, very different colors.',has:['Smalt','Cobalt blue','Cobalt violet']},
  {name:'Old workshops',text:'Made by hand, long before chemistry had a name.',has:['Verdigris','Maya blue','Han purple']},
  {name:'From the lab',text:'Colors that chemists made, some of them by accident.',has:['Prussian blue','Viridian','Manganese violet','Quinacridone','YInMn blue','Cadmium red']},
  {name:'The paint box',text:'Good company for any other color.',has:["Potter's pink",'Lead-tin yellow','Gamboge','Chromium oxide']},
  {name:'Four seasons',text:'All twelve pigments from the seasonal events.',has:EVENTS.flatMap((e)=>e.gifts)}].map((s)=>({...s,has:s.has.map(pigIndex)}));
const setDone=(pl,k)=>SETS[k].has.every((i)=>i in pl.found);
const BGS=[['Gray','#c9c9c9'],['Black','#0d0d0d'],['White','#ffffff'],
  ['Clay','#d6c6b4',{set:0}],['Linen','#e9e0cf',{set:1}],['Slate','#383f46',{set:2}],['Bottle','#17322b',{set:3}],['Midnight','#171f3b',{set:4}],['Terracotta','#4b2d26',{set:5}],['Fog','#b9c2c9',{set:6}],['Parchment','#efe7cd',{set:7}],['Plum','#2f1d36',{set:8}],
  ['Moss','#2c3522',{endless:10}],['Mist','#cfd8d2',{endless:25}],['Dusk','#3b3350',{endless:50}],['Blush','#e6d2ce',{endless:100}]];
const bgOpen=(pl,i)=>{const n=BGS[i]&&BGS[i][2];return !!BGS[i]&&(!n||(n.set!==undefined?setDone(pl,n.set):pl.endless>=n.endless));};
const FINISHES=[['Ripple',0],['Sweep',1],['Bloom',3],['Turn',6]];
function weekendsDone(pl){const c={};for(const id in pl.done)if(id[0]==='w'){const k=id.split(':')[1];c[k]=(c[k]||0)+1;}return Object.values(c).filter((n)=>n===3).length;}
const finOpen=(pl,i)=>!!FINISHES[i]&&weekendsDone(pl)>=FINISHES[i][1];
// What a player has opened, by name, so a win can say what is new.
const earned=(pl)=>[...SETS.map((s,k)=>setDone(pl,k)?`Set finished: ${s.name}. The ${BGS.find((b)=>b[2]&&b[2].set===k)[0]} background is yours.`:0),
  ...BGS.map((b,i)=>b[2]&&b[2].endless&&bgOpen(pl,i)?`The ${b[0]} background is yours.`:0),...FINISHES.map((f,i)=>i&&finOpen(pl,i)?`A new finish is yours: ${f[0]}. Choose it on the You screen.`:0)].filter(Boolean);
function tidy(pl,today){const n=dayNum(today);for(const id in pl.prog){const a=id.split(':');if(a[0]==='d'&&dayNum(a[1])<n-7||a[0]==='x'&&n-(pl.prog[id].d||0)>30||a[0]==='w'&&dayNum(a[1])<n-7||a[0]==='e'&&+a[2]<+today.slice(0,4)-1)delete pl.prog[id];}}
// Moving to another phone: a text code. Loading one adds to what is there and never removes anything.
const packCode=(pl)=>'MADDER1.'+btoa(unescape(encodeURIComponent(JSON.stringify({name:pl.name,since:pl.since,pv:pl.pv,had:pl.had,endless:pl.endless,jar:pl.jar,star:pl.star,open:!!pl.open,found:pl.found,done:pl.done,prog:pl.prog}))));
function readCode(txt){const t=String(txt).replace(/\s+/g,'');if(!t.startsWith('MADDER1.'))throw Error('code');const o=JSON.parse(decodeURIComponent(escape(atob(t.slice(8)))));
  const day=/^\d{4}-\d\d-\d\d$/,idOk=/^(d:\d{4}-\d\d-\d\d:(quick|main|long)|e:(green|noon|harvest|night):\d{4}:([1-9]|1[0-2])|x:(hat|rhomb|seed|cairo|rose|brick|scale|floret|spiral|glass):\d+,\d+,\d+,\d+(:[02])?|w:\d{4}-\d\d-\d\d:[123]|p:([1-9]|[1-9]\d|[12]\d\d|300)|n:[1-9]\d{0,4})$/,r={pv:o.pv===2?2:1,had:{},endless:Number.isInteger(o.endless)&&o.endless>0&&o.endless<1e5?o.endless:0,since:day.test(o.since)?o.since:null,open:o.open===undefined?Object.keys(o.done||{}).length>0:o.open===true,found:{},done:{},prog:{},star:{},jar:Number.isInteger(o.jar)&&o.jar>0&&o.jar<JAR?o.jar:0};
  const ok=(id)=>idOk.test(id)&&(id[0]!=='w'||dayNum(id.split(':')[1])%7===2)&&(id[0]!=='x'||id.split(':')[2].split(',').every((i)=>+i<PIGMENTS.length));
  for(const k in o.found)if(/^\d+$/.test(k)&&PIGMENTS[k]&&(o.found[k]===''||day.test(o.found[k])))r.found[k]=o.found[k];
  for(const k in o.done)if(ok(k)&&Number.isInteger(o.done[k]))r.done[k]=o.done[k];
  for(const k in o.star)if(ok(k)&&o.star[k])r.star[k]=1;
  for(const k in OLD_OPENS)if(o.had&&o.had[k])r.had[k]=1;
  for(const k in o.prog){const q=o.prog[k];if(!(r.pv!==2&&k.startsWith('p:'))&&ok(k)&&q&&Array.isArray(q.p)){const b=board(k);if(q.p.length===b.n&&new Set(q.p).size===b.n&&q.p.every((v)=>Number.isInteger(v)&&v>=0&&v<b.n)&&b.fix.every((i)=>q.p[i]===i)){const v={p:q.p,m:q.m|0,d:q.d|0,u:Math.min(3,Math.max(0,q.u|0)),k:q.k?1:0};if(Number.isInteger(q.l)&&q.l>1)v.l=q.l;if(!v.l||fits(fitted(k,v.l),v.p))r.prog[k]=v;}}}
  return upgrade(r);}
function mergeInto(pl,o){pl.star={...pl.star,...o.star};pl.jar=Math.max(pl.jar||0,o.jar||0);if(o.open)pl.open=true;pl.had={...pl.had,...o.had};pl.endless=Math.max(pl.endless||0,o.endless||0);if(o.run){const l=pl.run;if(!l)pl.run={...o.run};else{const w=o.run.last>l.last||(o.run.last===l.last&&o.run.n>l.n)?o.run:l;pl.run={last:w.last,n:w.n,best:Math.max(l.best,o.run.best)};}}const n0=Object.keys(pl.found).length;for(const k in o.found)if(!(k in pl.found)||(o.found[k]&&o.found[k]<pl.found[k]))pl.found[k]=o.found[k];
  for(const k in o.done)if(!(k in pl.done)||o.done[k]<pl.done[k])pl.done[k]=o.done[k];
  for(const k in o.prog)if(!(k in pl.done)&&(!pl.prog[k]||pl.prog[k].m<o.prog[k].m))pl.prog[k]=o.prog[k];
  for(const k in pl.done)if(k in o.done)delete pl.prog[k];for(const k in pl.prog)if(k.startsWith('n:')&&+k.slice(2)<=pl.endless)delete pl.prog[k];if(o.since&&o.since<pl.since)pl.since=o.since;return Object.keys(pl.found).length-n0;}


// ---- the tutorial: the words are the same in the Swift app (a test compares them)
const HOWTO=[
['The goal','Drag the tiles until the colors blend smoothly from one side to the other. Some tiles are already in the right place. The rest are mixed up.'],
['Moving tiles','Drag a tile onto another one to swap them. An outline shows which tile you will swap with. If you prefer, choose Tap in You, then tap one tile and another.'],
['Dotted tiles','A tile with a dot is already right and never moves. Use the dotted tiles as your guide. Work out from them.'],
['Moves, target and stars','The count shows your moves. The black number is the target. Finish within the target, without help, and you earn a star.'],
['Undo, peek and place one','Undo takes back your last swap. Hold to peek shows the finished board while you hold it. On Memory boards, peeking counts as help. Place one puts a tile where it belongs, up to three times a board, and then the board earns no star.'],
['Pigments','Some boards give you a pigment, a real historical color with its own story. Your Shelf keeps them. Pigments fill sets, and a finished set opens a new background.'],
['Daily and weekend boards','Today opens after level 45 with a new board every day. Longer boards open later. Each weekend has three boards of its own.'],
['Events','Events open after level 75 and stay for a short time. Their boards give pigments that come only from events.'],
['Streak and awards','Finish a board each day to build your streak. It ends if a whole day passes with none. Awards on the Shelf track how far you have come.'],
['Casual mode','On by default. A tile you place stays free, with no dot and no lock. Turn it off in You, and on early boards a correct tile gets a dot and locks.'],
['Twists','Now and then a board plays differently. '+Object.values(TWISTS).map((t)=>t.name+': '+t.tip).join(' ')]];
// One-time cards. Each shows once, and only for a first the player has not had yet.
const CARDS={star:['Your first star','A star means you finished within the target number of moves, without help.','The target is the black number beside your moves. Stars add up to awards.'],
pigment:['A pigment for your shelf','You found a pigment. Pigments are real historical colors, each with a story.','They are kept on your Shelf. Pigments fill sets, and a finished set opens a new background.'],
daily:['Daily boards','A new board arrives every day, matched to your level.','Finish one each day to build your streak.'],
event:['Events','Events stay open for a short time. Their boards give pigments that come only from events.','Finish the boards before the event closes.'],
stuck:['Stuck?','Hold to peek shows the finished board while you hold it. Place one puts a tile where it belongs, but then the board earns no star.','Undo takes back your last swap.']};
const seenOf=(pl)=>pl.seen||(pl.seen={});
const firstOf=(pl,prefix)=>!Object.keys(pl.done).some((id)=>id.startsWith(prefix));
// ---- streak and achievements (same ids and goals as the Swift app)
const ACHIEVEMENTS=[['madder.first','First board','Finish a board.',1,'boards'],['madder.boards100','A hundred boards','Finish 100 boards.',100,'boards'],['madder.boards500','Five hundred boards','Finish 500 boards.',500,'boards'],['madder.path15','First colors','Finish the first chapter of the path.',15,'path'],['madder.path75','A quarter of the way','Finish 75 levels.',75,'path'],['madder.path150','Halfway','Finish 150 levels.',150,'path'],['madder.path300','The whole path','Finish all 300 levels.',300,'path'],['madder.stars10','Ten stars','Earn 10 stars for finishing within the target.',10,'stars'],['madder.stars50','Fifty stars','Earn 50 stars.',50,'stars'],['madder.stars150','A hundred and fifty stars','Earn 150 stars.',150,'stars'],['madder.pigments10','Ten pigments','Find 10 pigments.',10,'pigments'],['madder.pigments25','Twenty-five pigments','Find 25 pigments.',25,'pigments'],['madder.pigments46','Every pigment','Find all 46 pigments.',46,'pigments'],['madder.set1','First set','Finish a pigment set.',1,'sets'],['madder.sets9','Every set','Finish all 9 pigment sets.',9,'sets'],['madder.weekend1','A weekend','Finish all three boards of a weekend.',1,'weekends'],['madder.weekend6','Six weekends','Finish six weekends.',6,'weekends'],['madder.streak3','Three days running','Finish a board three days in a row.',3,'streak'],['madder.streak7','A week running','Finish a board seven days in a row.',7,'streak'],['madder.streak30','A month running','Finish a board thirty days in a row.',30,'streak'],['madder.endless25','Endless','Finish 25 endless boards.',25,'endless']];
const achValue=(pl,m)=>m==='streak'?(pl.run?pl.run.best:0):m==='boards'?Object.keys(pl.done).length+(pl.endless||0):m==='path'?pathDone(pl):m==='stars'?Object.keys(pl.star).length:m==='pigments'?Object.keys(pl.found).length:m==='sets'?SETS.filter((_,k)=>setDone(pl,k)).length:m==='endless'?(pl.endless||0):weekendsDone(pl);
const achievements=(pl)=>ACHIEVEMENTS.map(([id,name,text,goal,metric])=>{ const value=achValue(pl,metric); return{id,name,text,goal,value,percent:Math.min(100,value*100/goal),done:value>=goal}; });
// Call when a board is finished. A day counts once, however many boards are finished.
function playedToday(pl,today){ const d=dayNum(today),r=pl.run||{last:-1,n:0,best:0}; if(r.last===d) return; r.n=r.last===d-1?r.n+1:1; r.last=d; r.best=Math.max(r.best,r.n); pl.run=r; }
// The run holds through today and tomorrow, and is over after that.
const streak=(pl,today)=>pl.run&&dayNum(today)-pl.run.last<=1?pl.run.n:0;
const playedOn=(pl,today)=>!!pl.run&&pl.run.last===dayNum(today);
if(typeof module!=='undefined')module.exports={HOWTO,CARDS,TIPS,seenOf,firstOf,ACHIEVEMENTS,achievements,playedToday,streak,playedOn,helpMove,PIGMENTS,SHAPES,EVENTS,board,closest,solved,shuffled,eventState,eventId,newPlayer,finish,packCode,readCode,mergeInto,dayKey,dayNum,numKey,dailyShapes,hidden,tidy,inPlace,EVENT_OF,LEVELS,LAST,CHAPTERS,pathDone,isOpen,tabOpen,OPENS,PATH_GIFTS,dist,NEW_SHAPES,upgrade,shapeOpen,endlessOpen,endlessSpec,geo,PER,JAR,spare,nextGift,stopsLeft,SETS,BGS,FINISHES,bgOpen,finOpen,earned,weekendsDone,weekendState,weekendId,weekendCount,looseFor,fitted,myBoard,target,room,skill,TWISTS,fits,SAME};
