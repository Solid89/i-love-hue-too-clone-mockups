import sys,json,random,math,os,datetime
HERE=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,HERE)
import geo
from geo import *
from scipy.optimize import linear_sum_assignment
R=os.path.join(HERE,'..','mockups','')
def cairo2(nx,ny):
    from scipy.spatial import Voronoi
    L=math.sqrt(1.5);d=1/math.sqrt(2);P={}
    for i in range(-2,nx+3):
        for j in range(-2,ny+3):
            sg=1 if (i+j)%2==0 else -1
            for q in range(4):
                a=math.radians(45+90*q+15*sg);x=i*L+d*math.cos(a);y=j*L+d*math.sin(a);P[(round(x,4),round(y,4))]=1
    pts=list(P);v=Voronoi(pts);o=[]
    for n,(x,y) in enumerate(pts):
        if -.2<x<nx*L-.2 and -.2<y<ny*L-.2:o.append([tuple(v.vertices[k]) for k in v.regions[v.point_region[n]]])
    return o
def rose24(n=24,K=6):
    pt=lambda r,a:(r*math.sin(a),-r*math.cos(a))
    rad=[.55*1.36**i for i in range(K+2)];rad[0]=.3;d=math.pi/n;o=[];meta=[]
    for k in range(K):
        for i in range(n):
            a=2*d*(i+.5)+(d if k%2 else 0)
            o.append([pt(rad[k],a),pt(rad[k+1],a+d),pt(rad[k+2],a),pt(rad[k+1],a-d)] )
            meta.append((k,i//2))
    return o,meta
G=json.load(open(geo.__file__.replace('geo.py','geo.json')))
G['cairo']=norm(cairo2(6,6))
def rose14(n=14,K=6):
    pt=lambda r,a:(r*math.sin(a),-r*math.cos(a));rad=[0,1]+[1.42**i for i in range(1,K+1)];d=math.pi/n;o=[]
    rad=[.0,1.0,1.75,2.6,3.5,4.4,5.2,5.2]
    for k in range(K):
        for i in range(n):
            a=2*d*i+(d if k%2 else 0)
            if k==0:
                if i%2==0:o.append([pt(0,0),pt(rad[1],a-d),pt(rad[2],a),pt(rad[1],a+d),pt(rad[2],a+2*d),pt(rad[1],a+3*d)])
            else:o.append([pt(rad[k],a),pt(rad[k+1],a+d),pt(rad[k+2],a),pt(rad[k+1],a-d)])
    return o
G['rose']=norm(rose14())
# ---- palettes
DAY=[('Gamboge','#f3b32a'),('Vermilion','#e4472f'),('Rose madder','#d9477f'),('Ultramarine','#3338ad')]
c4=lambda pal:[x[1] for x in pal]
def corners(ps,extra=0):
    cs=[cen(p) for p in ps];X=[c[0] for c in cs];Y=[c[1] for c in cs]
    f=[]
    for cx,cy in((min(X),min(Y)),(max(X),min(Y)),(min(X),max(Y)),(max(X),max(Y))):
        f.append(min(range(len(cs)),key=lambda i:(cs[i][0]-cx)**2+(cs[i][1]-cy)**2))
    return f
def perm(n,fix,k,seed):
    r=random.Random(seed);free=[i for i in range(n) if i not in fix];ch=r.sample(free,min(k,len(free)));p=list(range(n))
    for a,b in zip(ch,ch[1:]+ch[:1]):p[a]=b
    return p
P=lambda p:' '.join(f'{x},{y}' for x,y in p)
def board(ps,w,h,cols,p=None,fix=(),style='',label='',dots=False):
    p=p or list(range(len(ps)))
    s=f'<svg viewBox="-4 -4 {w+8} {h+8}" role="img" aria-label="{label}" style="display: block; {style}">'
    for i,q in enumerate(ps):
        s+=f'<polygon points="{P(q)}" fill="{cols[p[i]]}" stroke="{cols[p[i]]}" stroke-width="1.5"></polygon>'
    for i in fix:
        x,y=cen(ps[i]);s+=f'<circle cx="{x:.0f}" cy="{y:.0f}" r="{w/170:.1f}" fill="#161616"></circle>'
    return s+'</svg>'
FONT='<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Familjen+Grotesk:wght@400..700&amp;display=swap">'
FF="font-family: 'Familjen Grotesk', system-ui, sans-serif"
INK='#161616';SUB='#454545';GR='#c9c9c9'
def page(name,title,w,h,body,script='',props=None,css='',bg=GR,ink=INK):
    pr=json.dumps({**(props or {}),"$preview":{"width":w,"height":h}})
    script=script or 'class Component extends DCLogic {\n  renderVals() { return {}; }\n}'
    open(R+name,'w').write(f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>{title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
{FONT}
<style>
body{{margin:0}}
a{{color:inherit}}a:hover{{opacity:.75}}
button:focus-visible,a:focus-visible{{outline:3px solid currentColor;outline-offset:3px}}
{css}</style>
</helmet>
<div style="width: {w}px; height: {h}px; box-sizing: border-box; position: relative; overflow: hidden; background: {bg}; color: {ink}; {FF}; -webkit-user-select: none; user-select: none">
{body}
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{pr}'>
{script}
</script>
</body>
</html>
''')
NAV=[('Today','Main.dc.html'),('Long Night','Event.dc.html'),('Shelf','Shelf.dc.html'),('Mix','Mix.dc.html')]
def header(cur,right='',line='#161616'):
    n=''.join(f'<a href="{h}" style="display: flex; align-items: center; height: 44px; font-size: 20px; font-weight: {700 if t==cur else 500}; text-decoration: {"underline" if t==cur else "none"}; text-decoration-thickness: 3px; text-underline-offset: 8px">{t}</a>' for t,h in NAV)
    return f'''<header style="position: absolute; left: 48px; right: 48px; top: 28px; display: flex; align-items: center; justify-content: space-between">
<div style="font-size: 30px; font-weight: 700; letter-spacing: -0.03em">Madder</div>
<nav aria-label="Main" style="display: flex; gap: 36px">{n}</nav>
</header>'''
BTN=f'display: flex; align-items: center; justify-content: center; box-sizing: border-box; height: 60px; padding: 0 32px; border: 0; border-radius: 30px; background: {INK}; color: #ffffff; font: inherit; font-size: 21px; font-weight: 600; text-decoration: none; cursor: pointer'
def chip(n,c,s=26,fs=19): return f'<div style="display: flex; align-items: center; gap: 12px; font-size: {fs}px; font-weight: 500"><span style="width: {s}px; height: {s}px; flex: none; border-radius: 50%; background: {c}"></span>{n}</div>'

# ================= TODAY
ps,w,h=G['hatL'];dc=grad(ps,w,h,c4(DAY));fx=corners(ps);pm=perm(len(ps),fx,18,4)
qs,qw,qh=G['hatS'];qc=grad(qs,qw,qh,['#9fd8c4','#2f86b8','#f0e07c','#3e8f5a']);qp=perm(len(qs),corners(qs),99,2)
ls,lw,lh=G['penrose'];lc=grad(ls,lw,lh,['#f0c3a4','#d9566b','#c58bc4','#4a2f86']);lp=perm(len(ls),corners(ls),99,9)
wk=[('Wed 16','seeds',['#c9dc6c','#2a8c7c','#f2c14a','#2b6cae'],0),('Thu 17','cairo',['#f5a65b','#a0315f','#f6de7a','#d8603c'],0),('Fri 18','hatW',['#8fd3c8','#2b45a8','#a9d66e','#6b3fa0'],0),('Sat 19','penrose',['#f3cf5a','#e0683a','#b9cf62','#a03a50'],1),('Sun 20','rose',['#f0b7c4','#8a3a8c','#f4c06a','#c8354e'],0),('Mon 21','seeds',['#1f2a5c','#5a3f94','#2f7fa8','#c86a9c'],0)]
wkh=''
for i,(d,g,pal,missed) in enumerate(wk):
    a,b,c=G[g];col=grad(a,b,c,pal)
    wkh+=f'<div style="width: 98px; display: flex; flex-direction: column; align-items: center; gap: 10px">'+board(a,b,c,col,perm(len(a),corners(a),99,i) if missed else None,style='width: 92px; height: 92px',label=f'{d}, {"not finished" if missed else "finished"}')+f'<span style="font-size: 16px; font-weight: 500">{d}{" · open" if missed else ""}</span></div>'
body=header('Today')+f'''
<main>
<section style="position: absolute; left: 48px; top: 124px; width: 372px; display: flex; flex-direction: column">
<h1 style="margin: 0; font-size: 63px; line-height: 0.98; font-weight: 700; letter-spacing: -0.04em">Tuesday,<br>22 December</h1>
<p style="margin: 22px 0 0; font-size: 20px; line-height: 1.4; color: {SUB}">Every tile today is the same shape, called the hat. It can cover a floor of any size and never fall into a repeating pattern.</p>
<div style="margin-top: 24px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">{''.join(chip(*x) for x in DAY)}</div>
<a href="Play.dc.html" style="{BTN}; margin-top: 28px">Continue</a>
<p style="margin: 14px 0 0; font-size: 18px; line-height: 1.4; color: {SUB}">Finish it to find Smalt, a new pigment for your shelf.</p>
<div style="margin-top: 32px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px">
<div style="display: flex; flex-direction: column; gap: 10px">{board(qs,qw,qh,qc,qp,style='width: 164px; height: 148px',label='Quick board, not started')}<span style="font-size: 18px"><strong>Quick</strong><br>{len(qs)} tiles</span></div>
<div style="display: flex; flex-direction: column; gap: 10px">{board(ls,lw,lh,lc,lp,style='width: 164px; height: 148px',label='Long board, not started')}<span style="font-size: 18px"><strong>Long</strong><br>{len(ls)} tiles</span></div>
</div>
</section>
<a href="Play.dc.html" aria-label="Continue today's board" style="position: absolute; left: 468px; top: 100px; width: 850px">{board(ps,w,h,dc,pm,fx,'width: 850px; height: 724px',"Today's board, partly sorted")}</a>
<section style="position: absolute; left: 468px; right: 48px; top: 850px; display: flex; align-items: flex-start; justify-content: space-between">
{wkh}
<a href="Event.dc.html" style="width: 178px; height: 134px; box-sizing: border-box; padding: 16px 18px; border-radius: 16px; background: #14152a; color: #ffffff; text-decoration: none; display: flex; flex-direction: column; justify-content: space-between"><strong style="font-size: 21px; line-height: 1.1">The Long Night</strong><span style="font-size: 16px; line-height: 1.3; color: #cfd0e6">Night 2 is open.<br>Ends 3 January.</span></a>
</section>
</main>'''
page('Main.dc.html','Today, iPad',1366,1024,body)

# ================= ENGINE
ENG='''  tiles(){ return this.B().t; }
  start(p){ this.setState({p:p,sel:-1,drag:null,moves:0,done:false,peek:false}); }
  mixed(k){ const B=this.B(),n=B.t.length,f=[]; for(let i=0;i<n;i++) if(!B.fix.includes(i)) f.push(i);
    for(let i=f.length-1;i>0;i--){ const j=Math.floor(Math.random()*(i+1)); [f[i],f[j]]=[f[j],f[i]]; }
    const c=f.slice(0,k||f.length),p=B.t.map((_,i)=>i); c.forEach((a,i)=>{ p[a]=c[(i+1)%c.length]; }); return p; }
  swap(a,b){ if(a===b||a<0||b<0) return; const p=this.state.p.slice(); [p[a],p[b]]=[p[b],p[a]];
    const done=p.every((v,i)=>v===i); this.setState({p:p,sel:-1,drag:null,moves:this.state.moves+1,done:done,last:b}); }
  pt(e){ const s=e.currentTarget.ownerSVGElement||e.currentTarget,m=s.getScreenCTM().inverse(); return {x:e.clientX*m.a+m.e,y:e.clientY*m.d+m.f}; }
  hit(e){ const el=document.elementFromPoint(e.clientX,e.clientY),v=el&&el.getAttribute&&el.getAttribute('data-i'); return v===null||v===undefined||v===false?-1:+v; }
  down(i,e){ if(this.state.done||this.state.p===null||this.B().fix.includes(i)) return; const q=this.pt(e);
    try{ e.currentTarget.setPointerCapture(e.pointerId); }catch(_){}
    this.setState({drag:{i:i,x:q.x,y:q.y,dx:0,dy:0}}); }
  move(e){ const d=this.state.drag; if(!d) return; const q=this.pt(e); this.setState({drag:{...d,dx:q.x-d.x,dy:q.y-d.y}}); }
  up(e){ const d=this.state.drag; if(!d) return;
    if(Math.hypot(d.dx,d.dy)<14){ const s=this.state.sel; if(s>=0&&s!==d.i) this.swap(s,d.i); else this.setState({drag:null,sel:s===d.i?-1:d.i}); return; }
    const j=this.hit(e); if(j>=0&&j!==d.i&&!this.B().fix.includes(j)) this.swap(d.i,j); else this.setState({drag:null}); }
  place(){ const p=this.state.p,i=p.findIndex((v,k)=>v!==k); if(i>=0) this.swap(p.indexOf(i),i); }
  boardVals(ground){ const B=this.B(),s=this.state,p=s.p||B.t.map((_,i)=>i),d=s.drag,L=B.t[s.last||0].c;
    const tiles=B.t.map((t,i)=>{ const c=B.col[s.peek?i:p[i]],off=d&&d.i===i&&Math.hypot(d.dx,d.dy)>=14;
      return {i:i,pts:t.p,fill:off?ground:c,line:off?ground:c,down:(e)=>this.down(i,e),
        cls:s.done?'pop':'',delay:(Math.hypot(t.c[0]-L[0],t.c[1]-L[1])*0.9)+'ms',cur:B.fix.includes(i)?'default':'grab'}; });
    const a=d?d.i:s.sel, lift=(a>=0&&!s.peek&&!s.done)?[{pts:B.t[a].p,fill:B.col[p[a]],tf:'translate('+(d?d.dx:0)+' '+(d?d.dy:0)+')'}]:[];
    return {tiles:tiles,lift:lift,dots:s.done?[]:B.fix.map((i)=>({x:B.t[i].c[0],y:B.t[i].c[1]})),vb:B.vb,move:(e)=>this.move(e),up:(e)=>this.up(e),cancel:()=>this.setState({drag:null})}; }
'''
POP='''@keyframes pop{0%{transform:scale(1)}40%{transform:scale(.72)}100%{transform:scale(1)}}
.pop{transform-box:fill-box;transform-origin:center;animation:pop 700ms cubic-bezier(.3,0,.2,1) backwards}
@media (prefers-reduced-motion:reduce){.pop{animation:none}}
'''
def svgT(style,ink='{{ink}}',n=56,label='Puzzle board'): return f'''<svg viewBox="{{{{vb}}}}" role="img" aria-label="{label}" onPointerMove="{{{{move}}}}" onPointerUp="{{{{up}}}}" onPointerCancel="{{{{cancel}}}}" style="display: block; overflow: visible; touch-action: none; {style}">
<sc-for list="{{{{tiles}}}}" as="t" hint-placeholder-count="{n}"><polygon data-i="{{{{t.i}}}}" class="{{{{t.cls}}}}" points="{{{{t.pts}}}}" fill="{{{{t.fill}}}}" stroke="{{{{t.line}}}}" stroke-width="1.5" onPointerDown="{{{{t.down}}}}" style="cursor: {{{{t.cur}}}}; animation-delay: {{{{t.delay}}}}"></polygon></sc-for>
<sc-for list="{{{{dots}}}}" as="d" hint-placeholder-count="4"><circle cx="{{{{d.x}}}}" cy="{{{{d.y}}}}" r="6" fill="#161616" pointer-events="none"></circle></sc-for>
<sc-for list="{{{{lift}}}}" as="l" hint-placeholder-count="0"><polygon points="{{{{l.pts}}}}" fill="{{{{l.fill}}}}" stroke="{ink}" stroke-width="5" stroke-linejoin="round" transform="{{{{l.tf}}}}" pointer-events="none"></polygon></sc-for>
</svg>'''
def tdata(g):
    ps,w,h=g;return {'t':[{'p':P(q),'c':[round(v) for v in cen(q)]} for q in ps],'fix':corners(ps),'vb':f'-6 -6 {w+12} {h+12}'}
J=lambda o:json.dumps(o,separators=(',',':'))
HAT1=norm([[hp(*p) for p in HAT]],400,400)
def hat(c,s,extra=''): return f'<svg viewBox="-6 -6 {HAT1[1]+12} {HAT1[2]+12}" aria-hidden="true" style="width: {s}px; height: {s}px; display: block; {extra}"><polygon points="{P(HAT1[0][0])}" fill="{c}"></polygon></svg>'
SMALT='#3f5fb0'
def play(name,title,g,cols,init,W,H,phone):
    D={**tdata(g),'col':cols}
    n=len(g[0])
    script=f'''class Component extends DCLogic {{
  D = {J(D)};
  state = {{p:{J(init)},sel:-1,drag:null,moves:12,done:false,peek:false,last:0,bg:0}};
  B(){{ return this.D; }}
{ENG}  renderVals(){{
    const G=[['#c9c9c9','#161616','#454545','Gray'],['#0d0d0d','#ffffff','#bdbdbd','Black'],['#ffffff','#161616','#555555','White']],g=G[this.state.bg];
    return {{...this.boardVals(g[0]),ground:g[0],ink:g[1],sub:g[2],moves:this.state.moves,done:this.state.done,playing:!this.state.done,peeking:this.state.peek,
      peekOn:()=>this.setState({{peek:true,sel:-1,drag:null}}),peekOff:()=>this.setState({{peek:false}}),
      place:()=>this.place(),again:()=>this.start(this.mixed()),
      grounds:G.map((x,i)=>({{c:x[0],name:x[3],on:i===this.state.bg,ring:i===this.state.bg?'0 0 0 3px '+g[0]+', 0 0 0 6px '+g[1]:'0 0 0 1.5px #8a8a8a',pick:()=>this.setState({{bg:i}})}}))}};
  }}
}}'''
    ob='box-sizing: border-box; height: %dpx; border: 2px solid {{ink}}; border-radius: 30px; background: transparent; color: {{ink}}; font: inherit; font-size: %dpx; font-weight: 600; cursor: pointer; touch-action: none'
    gsw=lambda s:f'<sc-for list="{{{{grounds}}}}" as="g" hint-placeholder-count="3"><button type="button" aria-label="{{{{g.name}}}} background" aria-pressed="{{{{g.on}}}}" onClick="{{{{g.pick}}}}" style="width: {s}px; height: {s}px; padding: 0; border: 0; border-radius: 50%; background: {{{{g.c}}}}; box-shadow: {{{{g.ring}}}}; cursor: pointer"></button></sc-for>'
    inv='background: {{ink}}; color: {{ground}}'
    if not phone:
        o=ob%(60,20)
        b=f'''<div style="position: absolute; left: 0; top: 0; width: 1366px; height: 1024px; background: {{{{ground}}}}; color: {{{{ink}}}}; transition: background 250ms">
<div style="position: absolute; left: 44px; top: 80px; width: 990px">{svgT('width: 990px; height: 864px',n=n)}</div>
<aside style="position: absolute; right: 48px; top: 28px; bottom: 48px; width: 250px; display: flex; flex-direction: column">
<a href="Main.dc.html" style="align-self: flex-end; height: 44px; display: flex; align-items: center; font-size: 20px; font-weight: 600; text-underline-offset: 6px">Close</a>
<sc-if value="{{{{playing}}}}" hint-placeholder-val="{{{{true}}}}">
<h1 style="margin: 44px 0 0; font-size: 52px; line-height: 1; font-weight: 700; letter-spacing: -0.04em">The hat</h1>
<p style="margin: 16px 0 0; font-size: 20px; line-height: 1.4; color: {{{{sub}}}}">Drag a tile onto another to swap them, or tap one and then the other. Dotted tiles are already right.</p>
<div style="margin-top: 32px; font-size: 20px; font-weight: 600">{{{{moves}}}} moves</div>
<div style="margin-top: auto; display: flex; flex-direction: column; gap: 14px">
<div style="font-size: 18px; font-weight: 600">Background</div>
<div style="display: flex; gap: 18px; margin-bottom: 26px">{gsw(48)}</div>
<button type="button" onPointerDown="{{{{peekOn}}}}" onPointerUp="{{{{peekOff}}}}" onPointerLeave="{{{{peekOff}}}}" onPointerCancel="{{{{peekOff}}}}" style="{o}">Hold to peek</button>
<button type="button" onClick="{{{{place}}}}" style="{o}">Place one for me</button>
<button type="button" onClick="{{{{again}}}}" style="{o}">Shuffle all</button>
</div>
</sc-if>
<sc-if value="{{{{done}}}}" hint-placeholder-val="{{{{false}}}}">
<div style="margin-top: 56px">{hat(SMALT,180)}</div>
<h1 style="margin: 24px 0 0; font-size: 64px; line-height: 1; font-weight: 700; letter-spacing: -0.04em">Smalt</h1>
<p style="margin: 18px 0 0; font-size: 20px; line-height: 1.4; color: {{{{sub}}}}">Blue glass, colored with cobalt and ground to a powder. Painters used it when they could not afford ultramarine.</p>
<p style="margin: 18px 0 0; font-size: 20px; line-height: 1.4; font-weight: 600">Solved in {{{{moves}}}} moves. It is on your shelf now.</p>
<div style="margin-top: auto; display: flex; flex-direction: column; gap: 14px">
<a href="Shelf.dc.html" style="{BTN}; {inv}; padding: 0">See your shelf</a>
<button type="button" onClick="{{{{again}}}}" style="{o}">Play it again</button>
</div>
</sc-if>
</aside>
</div>'''
    else:
        o=ob%(52,17)
        b=f'''<div style="position: absolute; left: 0; top: 0; width: 390px; height: 844px; background: {{{{ground}}}}; color: {{{{ink}}}}; transition: background 250ms">
<div style="position: absolute; left: 20px; right: 20px; top: 52px; display: flex; align-items: center; justify-content: space-between"><h1 style="margin: 0; font-size: 26px; font-weight: 700; letter-spacing: -0.03em">The hat</h1><span style="font-size: 17px; font-weight: 600">{{{{moves}}}} moves</span><a href="PhoneToday.dc.html" style="height: 44px; display: flex; align-items: center; font-size: 17px; font-weight: 600; text-underline-offset: 5px">Close</a></div>
<div style="position: absolute; left: 12px; top: 116px; width: 366px">{svgT('width: 366px; height: 464px',n=n)}</div>
<div style="position: absolute; left: 20px; right: 20px; bottom: 40px; height: 188px">
<sc-if value="{{{{playing}}}}" hint-placeholder-val="{{{{true}}}}">
<div style="height: 100%; display: flex; flex-direction: column; justify-content: flex-end; gap: 14px">
<div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px"><span style="font-size: 17px; font-weight: 600">Background</span><div style="display: flex; gap: 18px">{gsw(44)}</div></div>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
<button type="button" onPointerDown="{{{{peekOn}}}}" onPointerUp="{{{{peekOff}}}}" onPointerLeave="{{{{peekOff}}}}" onPointerCancel="{{{{peekOff}}}}" style="{o}">Hold to peek</button>
<button type="button" onClick="{{{{place}}}}" style="{o}">Place one</button>
</div>
</div>
</sc-if>
<sc-if value="{{{{done}}}}" hint-placeholder-val="{{{{false}}}}">
<div style="height: 100%; display: flex; flex-direction: column; justify-content: space-between">
<div style="display: flex; gap: 16px; align-items: center">{hat(SMALT,92,'flex: none')}<div><div style="font-size: 34px; line-height: 1; font-weight: 700; letter-spacing: -0.03em">Smalt</div><p style="margin: 6px 0 0; font-size: 16px; line-height: 1.35; color: {{{{sub}}}}">Cobalt-blue glass, ground to a powder. It is on your shelf now.</p></div></div>
<button type="button" onClick="{{{{again}}}}" style="{o}">Play it again</button>
</div>
</sc-if>
</div>
</div>'''
    page(name,title,W,H,b,script,css=POP)
play('Play.dc.html','Playing, iPad',G['hatL'],dc,pm,1366,1024,False)
pg=G['hatP'];pc=grad(*pg,c4(DAY));pfx=corners(pg[0]);pp=perm(len(pg[0]),pfx,10,6)
play('PhonePlay.dc.html','Playing, phone',pg,pc,pp,390,844,True)

# ================= EVENT
rs,meta=rose24();rn,rw,rh=norm(rs)
NC=['#1b2150','#28286a','#3c2f80','#55368f','#743c93','#95418d','#b64a7e','#d2586b','#e56e58','#ef8a4c','#f4aa4c','#f7cc62']
tl=[]
for (k,i),q in zip(meta,rn):
    c=lab(NC[i]);nx=lab(NC[min(i+1,11)]);f=(k/5)
    j=((k*7+i*3+hash((k,i,q[0]))%5)%3-1)*.012
    L=c*(1-.0)+0;L=np.array([c[0]+(.5-f)*-.10+ (0.10-0.16*(1-f)) + j,c[1]*(1+.15*f),c[2]*(1+.15*f)])
    tl.append({'p':P(q),'n':i,'c':hx(L),'d':hx(lab('#1b1c36')*.72+L*.28)})
nums=[]
for i in range(12):
    a=2*math.pi*(2*i+1.0)/24+math.pi/24*1.0
    nums.append({'n':i+1,'x':round(500+545*math.sin(a)),'y':round(500-545*math.cos(a)+12),'i':i})
rew=[('Lamp black','#26262b','Soot, collected from burning oil lamps.','After night 4'),('Egyptian blue','#2f66c8','Made in Egypt about 5,000 years ago. It glows under infrared light.','After night 8'),('Orpiment','#f2b22c','A golden mineral that contains arsenic.','After night 12')]
rh_=''.join(f'<div style="display: flex; gap: 18px; align-items: center"><span style="width: 52px; height: 52px; flex: none; border-radius: 50%; background: {c}; box-shadow: 0 0 0 1.5px #6c6e94"></span><div style="font-size: 18px; line-height: 1.35; color: #cfd0e6"><strong style="color: #ffffff; font-size: 21px">{n}</strong> &nbsp;{w}<br>{t}</div></div>' for n,c,t,w in rew)
body=header('Long Night')+f'''
<main>
<svg viewBox="-70 -70 1140 1140" role="img" aria-label="A rose of twelve petals, one for each night. Night 1 is lit." style="position: absolute; left: 24px; top: 104px; width: 880px; height: 880px; display: block">
<sc-for list="{{{{tiles}}}}" as="t" hint-placeholder-count="144"><polygon points="{{{{t.p}}}}" fill="{{{{t.fill}}}}" stroke="{{{{t.line}}}}" stroke-width="{{{{t.sw}}}}" stroke-linejoin="round" style="transition: fill 500ms; transition-delay: {{{{t.delay}}}}"></polygon></sc-for>
<sc-for list="{{{{nums}}}}" as="m" hint-placeholder-count="12"><text x="{{{{m.x}}}}" y="{{{{m.y}}}}" text-anchor="middle" font-size="30" font-weight="{{{{m.w}}}}" fill="{{{{m.f}}}}">{{{{m.n}}}}</text></sc-for>
</svg>
<section style="position: absolute; right: 48px; top: 124px; width: 390px; height: 852px; display: flex; flex-direction: column">
<h1 style="margin: 0; font-size: 84px; line-height: 0.94; font-weight: 700; letter-spacing: -0.045em">The Long Night</h1>
<p style="margin: 24px 0 0; font-size: 21px; line-height: 1.4; color: #cfd0e6">Twelve boards, starting on the longest night of the year. Each one you finish lights a petal, a little brighter than the last.</p>
<p style="margin: 16px 0 0; font-size: 21px; line-height: 1.4; font-weight: 600">A new petal opens each evening until 1 January. The event closes on 3 January.</p>
<div style="margin-top: 36px; display: flex; flex-direction: column; gap: 22px">{rh_}</div>
<div style="margin-top: auto; display: flex; flex-direction: column; gap: 14px">
<a href="Play.dc.html" style="{BTN}; background: #ffffff; color: #14152a">Play night 2</a>
<button type="button" onClick="{{{{toggle}}}}" aria-pressed="{{{{all}}}}" style="box-sizing: border-box; height: 60px; border: 2px solid #ffffff; border-radius: 30px; background: transparent; color: #ffffff; font: inherit; font-size: 21px; font-weight: 600; cursor: pointer">{{{{label}}}}</button>
<p style="margin: 4px 0 0; font-size: 17px; line-height: 1.4; color: #cfd0e6">Missed a night? It waits for you. After the event, these three pigments come back next December.</p>
</div>
</section>
</main>'''
script=f'''class Component extends DCLogic {{
  T = {J(tl)};
  N = {J(nums)};
  state = {{all:false}};
  renderVals(){{ const all=this.state.all;
    return {{all:all,label:all?'Back to tonight':'See the whole rose lit',toggle:()=>this.setState({{all:!all}}),
      tiles:this.T.map((t)=>{{ const lit=all||t.n<1,now=!all&&t.n===1; return {{p:t.p,fill:lit?t.c:now?'#2f3160':t.d,line:lit?t.c:now?'#ffffff':'#14152a',sw:lit?1:now?3:1.5,delay:all?(t.n*70)+'ms':'0ms'}}; }}).sort((a,b)=>a.sw===3?1:b.sw===3?-1:0),
      nums:this.N.map((m)=>({{...m,f:all||m.i<2?'#ffffff':'#9a9cc0',w:m.i===1&&!all?700:500}}))}};
  }}
}}'''
page('Event.dc.html','The Long Night event, iPad',1366,1024,body,script,bg='#14152a',ink='#ffffff')

# ================= SHELF
# name, hex, group(0 mineral/earth,1 plant/animal,2 made), found date or None, text
D='Daily board, '
PG=[('Rose madder','#cf3a68',1,'3 December','From the root of the madder plant. Dyers have used it for thousands of years.'),
('Carmine','#9b1b3a',1,'8 December','Made from cochineal, a small insect that lives on prickly pear cactus.'),
('Vermilion','#e4472f',0,'1 December','Mercury and sulfur. Ground from the mineral cinnabar, or cooked up in a workshop.'),
('Red lead','#ea6a34',2,0,''),('Cadmium red','#c9281f',2,0,''),
('Red ochre','#9c4530',0,'5 December','Earth stained with iron. One of the oldest pigments people have used.'),
("Dragon's blood",'#8a2624',1,0,''),('Venetian red','#b5503a',0,0,''),('Quinacridone','#a8286f',2,0,''),("Potter's pink",'#c98f8e',2,0,''),
('Realgar','#e27430',0,0,''),('Orpiment','#f2b22c',0,-1,'A golden mineral that contains arsenic.'),('Lead-tin yellow','#f1dc70',2,0,''),
('Naples yellow','#f1d08a',2,'11 December','A lead and antimony yellow, also found in ancient glass.'),
('Gamboge','#f0a81f',1,'2 December','A tree resin from Southeast Asia, named after Cambodia.'),
('Yellow ochre','#c7953f',0,'4 December','Clay colored by iron. It was used on cave walls and is still sold today.'),
('Cadmium yellow','#f8c91e',2,0,''),('Aureolin','#eed24a',2,0,''),('Weld','#d3c03c',1,0,''),('Raw sienna','#b87f3f',0,0,''),
('Burnt sienna','#8f4a2a',0,'14 December','Raw sienna earth, roasted until it turns a deep red-brown.'),
('Raw umber','#6e5a3e',0,0,''),
('Verdigris','#43a99a',2,'7 December','The green crust on copper, grown on purpose with vinegar and scraped off.'),
('Malachite','#3c9a6b',0,'10 December','A copper mineral. The finer you grind it, the paler it gets.'),
('Viridian','#1f7f6c',2,'17 December','A clear, cool green patented in Paris in 1859.'),
('Green earth','#7f9a78',0,'12 December','A soft green clay. Medieval painters put it under skin tones.'),
("Scheele's green",'#7db04f',2,0,''),('Cobalt green','#4fa58c',2,0,''),('Sap green','#5c7a2e',1,0,''),('Chromium oxide','#5e7f4a',2,0,''),
('Smalt',SMALT,2,'22 December','Blue glass, colored with cobalt and ground to a powder. Painters used it when they could not afford ultramarine.'),
('Azurite','#2f78b8',0,'15 December','A blue copper mineral, often found right beside malachite.'),
('Egyptian blue','#2f66c8',2,-1,'Made in Egypt about 5,000 years ago. It glows under infrared light.'),
('Ultramarine','#3338ad',0,'6 December','Ground from lapis lazuli mined in Afghanistan. The name means beyond the sea.'),
('Cerulean','#3b93c6',2,0,''),('Cobalt blue','#2a56b5',2,0,''),
('Prussian blue','#1a3a63',2,'9 December','Made by accident in Berlin around 1706, by a color maker who wanted red.'),
('Maya blue','#5fb0cc',2,0,''),
('Indigo','#33436c',1,'18 December','Pressed from the leaves of the indigo plant. It turns blue when it meets air.'),
('Tyrian purple','#6b1f4e',1,'20 December','Taken from sea snails, thousands of them for a little dye.'),
('Cobalt violet','#9a66b4',2,0,''),('Manganese violet','#7a4a9c',2,0,''),('Han purple','#5a49b0',2,0,''),
('Lamp black','#26262b',2,-1,'Soot, collected from burning oil lamps.'),('Lead white','#f1efe8',2,0,''),('YInMn blue','#2745c0',2,0,'')]
ws,ww,wh=G['hatW'];assert len(PG)==len(ws),(len(PG),len(ws))
tg=[lab(c) for c in grad(ws,ww,wh,['#f6d24a','#5f9a4a','#c23a35','#2b3aa8'])]
cost=np.array([[np.sum((t-lab(p[1]))**2*np.array([.6,1,1])) for p in PG] for t in tg])
_,asg=linear_sum_assignment(cost)
SH=[]
for i,q in enumerate(ws):
    n,c,g,f,t=PG[asg[i]];SH.append({'p':P(q),'c':[round(v) for v in cen(q)],'n':n,'h':c,'g':g,'f':f,'t':t})
nf=sum(1 for p in PG if isinstance(p[3],str));print('found',nf,'of',len(PG),[sum(1 for p in PG if p[2]==k) for k in range(3)])
first=next(i for i,s in enumerate(SH) if s['n']=='Smalt')
body=header('Shelf')+f'''
<main>
<svg viewBox="-8 -8 {ww+16} {wh+16}" aria-label="Your pigments. Each tile is one pigment." role="group" style="position: absolute; left: 44px; top: 112px; width: 900px; height: {round(900*(wh+16)/(ww+16))}px; display: block">
<sc-for list="{{{{tiles}}}}" as="t" hint-placeholder-count="46"><polygon points="{{{{t.p}}}}" fill="{{{{t.fill}}}}" stroke="{{{{t.line}}}}" stroke-width="{{{{t.sw}}}}" stroke-linejoin="round" onClick="{{{{t.pick}}}}" style="cursor: pointer; opacity: {{{{t.op}}}}; transition: opacity 200ms"></polygon></sc-for>
</svg>
<div style="position: absolute; left: 48px; top: 896px; width: 896px; display: flex; align-items: center; justify-content: space-between">
<div style="display: flex; gap: 12px"><sc-for list="{{{{groups}}}}" as="g" hint-placeholder-count="4"><button type="button" onClick="{{{{g.pick}}}}" aria-pressed="{{{{g.on}}}}" style="height: 52px; padding: 0 22px; border: 2px solid #161616; border-radius: 26px; background: {{{{g.bg}}}}; color: {{{{g.fg}}}}; font: inherit; font-size: 18px; font-weight: 600; cursor: pointer">{{{{g.n}}}}</button></sc-for></div>
<div style="font-size: 20px; font-weight: 600">{nf} of {len(PG)} found</div>
</div>
<section aria-live="polite" style="position: absolute; right: 48px; top: 124px; width: 326px; height: 824px; display: flex; flex-direction: column">
<svg viewBox="-6 -6 {HAT1[1]+12} {HAT1[2]+12}" aria-hidden="true" style="width: 300px; height: 300px; display: block"><polygon points="{P(HAT1[0][0])}" fill="{{{{fill}}}}" stroke="{{{{line}}}}" stroke-width="3" stroke-dasharray="{{{{dash}}}}"></polygon></svg>
<h1 style="margin: 28px 0 0; font-size: 58px; line-height: 0.98; font-weight: 700; letter-spacing: -0.04em">{{{{name}}}}</h1>
<p style="margin: 18px 0 0; font-size: 21px; line-height: 1.4; color: {SUB}">{{{{text}}}}</p>
<p style="margin: 18px 0 0; font-size: 21px; line-height: 1.4; font-weight: 600">{{{{where}}}}</p>
<div style="margin-top: auto"><sc-if value="{{{{found}}}}" hint-placeholder-val="{{{{true}}}}"><a href="Mix.dc.html" style="{BTN}">Mix a board with it</a></sc-if><sc-if value="{{{{ev}}}}" hint-placeholder-val="{{{{false}}}}"><a href="Event.dc.html" style="{BTN}">Go to The Long Night</a></sc-if></div>
</section>
</main>'''
script=f'''class Component extends DCLogic {{
  S = {J(SH)};
  state = {{i:{first},g:-1}};
  renderVals(){{ const s=this.state,x=this.S[s.i],got=(t)=>typeof t.f==='string';
    const tiles=this.S.map((t,i)=>({{p:t.p,fill:got(t)?t.h:'#bdbdbd',line:i===s.i?'#161616':got(t)?t.h:'#a3a3a3',sw:i===s.i?7:1.5,op:s.g<0||s.g===t.g||i===s.i?1:0.18,pick:()=>this.setState({{i:i}}),z:i===s.i}}));
    tiles.sort((a,b)=>(a.z?1:0)-(b.z?1:0));
    return {{tiles:tiles,fill:got(x)?x.h:'#bdbdbd',line:got(x)?x.h:'#6a6a6a',dash:got(x)?'0':'12 10',name:x.n,
      text:got(x)?x.t:x.f===-1?x.t:'You have not found this one yet. Its story and color stay hidden until you do.',
      where:got(x)?'Found '+x.f:x.f===-1?'Only in The Long Night, until 3 January':'Turns up in daily boards',found:got(x),ev:x.f===-1,
      groups:['All','Earth and mineral','Plant and animal','Made by people'].map((n,k)=>({{n:n,on:s.g===k-1,bg:s.g===k-1?'#161616':'transparent',fg:s.g===k-1?'#ffffff':'#161616',pick:()=>this.setState({{g:k-1}})}}))}};
  }}
}}'''
page('Shelf.dc.html','Pigment shelf, iPad',1366,1024,body,script)

# ================= MIX
own=[[p[0],p[1]] for p in sorted([p for p in PG if isinstance(p[3],str)],key=lambda p:(math.atan2(lab(p[1])[2],lab(p[1])[1])-.0)%(2*math.pi))]
ix={n:i for i,(n,_) in enumerate(own)}
SHP=[('Hat','hatL'),('Rhomb','penrose'),('Seed','seeds'),('Cairo','cairo'),('Rose','rose')]
shp=[{'n':n,**tdata(G[k])} for n,k in SHP]
ic=[]
for n,k in SHP:
    a,b,c=G[k];mid=sorted(range(len(a)),key=lambda i:(cen(a[i])[0]-b/2)**2+(cen(a[i])[1]-c/2)**2)
    if k=='rose': sel=range(len(a));
    else: sel=mid[:{'hatL':3,'penrose':9,'seeds':12,'cairo':8}[k]]
    q,qw_,qh_=norm([a[i] for i in sel],100,100);ic.append({'vb':f'-4 -4 {qw_+8} {qh_+8}','d':' '.join('M'+' L'.join(f'{x} {y}' for x,y in z)+'Z' for z in q)})
for s,i in zip(shp,ic): s['ic']=i
body=header('Mix')+f'''
<main>
<section style="position: absolute; left: 48px; top: 124px; width: 404px; height: 852px; display: flex; flex-direction: column">
<h1 style="margin: 0; font-size: 60px; line-height: 0.98; font-weight: 700; letter-spacing: -0.04em">Mix your own board</h1>
<p style="margin: 16px 0 0; font-size: 20px; line-height: 1.4; color: {SUB}">Pick a corner, then a pigment from your shelf.</p>
<div style="margin-top: 24px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px"><sc-for list="{{{{corners}}}}" as="c" hint-placeholder-count="4"><button type="button" onClick="{{{{c.pick}}}}" aria-pressed="{{{{c.on}}}}" style="height: 60px; padding: 0 12px; display: flex; align-items: center; gap: 12px; border: 2px solid {{{{c.bd}}}}; border-radius: 14px; background: transparent; color: #161616; font: inherit; font-size: 18px; font-weight: 600; text-align: left; cursor: pointer"><span style="width: 32px; height: 32px; flex: none; border-radius: 50%; background: {{{{c.h}}}}"></span>{{{{c.n}}}}</button></sc-for></div>
<div style="margin-top: 24px; display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 12px"><sc-for list="{{{{pigs}}}}" as="p" hint-placeholder-count="19"><button type="button" aria-label="{{{{p.n}}}}" title="{{{{p.n}}}}" onClick="{{{{p.pick}}}}" style="width: 46px; height: 46px; padding: 0; border: 0; border-radius: 50%; background: {{{{p.h}}}}; box-shadow: {{{{p.ring}}}}; cursor: pointer"></button></sc-for></div>
<h2 style="margin: 30px 0 0; font-size: 20px; font-weight: 600">Tile shape</h2>
<div style="margin-top: 12px; display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 8px"><sc-for list="{{{{shapes}}}}" as="s" hint-placeholder-count="5"><button type="button" onClick="{{{{s.pick}}}}" aria-pressed="{{{{s.on}}}}" style="height: 96px; padding: 8px 0 0; display: flex; flex-direction: column; align-items: center; justify-content: space-between; border: 2px solid {{{{s.bd}}}}; border-radius: 14px; background: transparent; color: #161616; font: inherit; font-size: 16px; font-weight: 600; cursor: pointer"><svg viewBox="{{{{s.vb}}}}" aria-hidden="true" style="width: 46px; height: 46px; display: block"><path d="{{{{s.d}}}}" fill="none" stroke="#161616" stroke-width="3.5" stroke-linejoin="round"></path></svg><span style="padding-bottom: 8px">{{{{s.n}}}}</span></button></sc-for></div>
<div style="margin-top: auto; display: flex; flex-direction: column; gap: 12px">
<button type="button" onClick="{{{{go}}}}" style="{BTN}">{{{{goLabel}}}}</button>
<p style="margin: 0; min-height: 24px; font-size: 18px; color: {SUB}">{{{{status}}}}</p>
</div>
</section>
<div style="position: absolute; left: 500px; top: 124px; width: 818px; height: 836px; display: flex; align-items: center; justify-content: center">{svgT('width: 818px; height: 836px',ink=INK,n=56,label='Your board')}</div>
</main>'''
script=f'''class Component extends DCLogic {{
  P = {J(own)};
  S = {J(shp)};
  state = {{k:2,cs:{J([ix['Naples yellow'],ix['Verdigris'],ix['Rose madder'],ix['Ultramarine']])},at:0,p:null,sel:-1,drag:null,moves:0,done:false,peek:false,last:0}};
  lab(h){{ const f=(i)=>{{ const c=parseInt(h.slice(i,i+2),16)/255; return c<=0.04045?c/12.92:Math.pow((c+0.055)/1.055,2.4); }},r=f(1),g=f(3),b=f(5),
    l=Math.cbrt(0.4122214708*r+0.5363325363*g+0.0514459929*b),m=Math.cbrt(0.2119034982*r+0.6806995451*g+0.1073969566*b),s=Math.cbrt(0.0883024619*r+0.2817188376*g+0.6299787005*b);
    return [0.2104542553*l+0.793617785*m-0.0040720468*s,1.9779984951*l-2.428592205*m+0.4505937099*s,0.0259040371*l+0.7827717662*m-0.808675766*s]; }}
  hex(L){{ const l=Math.pow(L[0]+0.3963377774*L[1]+0.2158037573*L[2],3),m=Math.pow(L[0]-0.1055613458*L[1]-0.0638541728*L[2],3),s=Math.pow(L[0]-0.0894841775*L[1]-1.291485548*L[2],3);
    return 'rgb('+[4.0767416621*l-3.3077115913*m+0.2309699292*s,-1.2684380046*l+2.6097574011*m-0.3413193965*s,-0.0041960863*l-0.7034186147*m+1.707614701*s].map((c)=>{{ c=Math.max(0,Math.min(1,c)); return Math.round(255*(c<=0.0031308?12.92*c:1.055*Math.pow(c,1/2.4)-0.055)); }}).join(',')+')'; }}
  B(){{ const s=this.state,key=s.k+'|'+s.cs.join(); if(this.ck===key) return this.cb;
    const S=this.S[s.k],X=S.t.map((t)=>t.c[0]),Y=S.t.map((t)=>t.c[1]),x0=Math.min(...X),x1=Math.max(...X),y0=Math.min(...Y),y1=Math.max(...Y),C=s.cs.map((i)=>this.lab(this.P[i][1]));
    const col=S.t.map((t)=>{{ const u=(t.c[0]-x0)/(x1-x0),v=(t.c[1]-y0)/(y1-y0); return this.hex([0,1,2].map((k)=>(C[0][k]*(1-u)+C[1][k]*u)*(1-v)+(C[2][k]*(1-u)+C[3][k]*u)*v)); }});
    this.ck=key; this.cb={{t:S.t,fix:S.fix,vb:S.vb,col:col}}; return this.cb; }}
{ENG}  renderVals(){{ const s=this.state,reset={{p:null,sel:-1,drag:null,done:false,moves:0}},on=(b)=>b?'#161616':'#a0a0a0',v=this.boardVals('#c9c9c9'),n=this.S[s.k].t.length;
    if(!s.p) v.tiles=v.tiles.map((t)=>({{...t,down:()=>{{}},cur:'default'}}));
    return {{...v,
      corners:s.cs.map((c,i)=>({{n:this.P[c][0],h:this.P[c][1],on:s.at===i,bd:on(s.at===i),pick:()=>this.setState({{at:i}})}})),
      pigs:this.P.map((p,i)=>({{n:p[0],h:p[1],ring:s.cs[s.at]===i?'0 0 0 3px #c9c9c9, 0 0 0 6px #161616':'none',pick:()=>{{ const cs=s.cs.slice(); cs[s.at]=i; this.setState({{...reset,cs:cs}}); }}}})),
      shapes:this.S.map((x,i)=>({{n:x.n,vb:x.ic.vb,d:x.ic.d,on:s.k===i,bd:on(s.k===i),pick:()=>this.setState({{...reset,k:i}})}})),
      go:()=>s.p&&!s.done?this.setState(reset):this.start(this.mixed()),goLabel:s.p&&!s.done?'Show me the answer':'Shuffle and play',
      status:s.done?'Solved in '+s.moves+' moves.':s.p?s.moves+' moves. Drag tiles to sort them.':n+' tiles, '+(n-this.S[s.k].fix.length)+' to sort.'}};
  }}
}}'''
page('Mix.dc.html','Mix your own board, iPad',1366,1024,body,script,css=POP)

# ================= PHONE TODAY
wkp=''
for d,g,pal,m in wk[1:]:
    a,b,c=G[g];col=grad(a,b,c,pal);i=[x[0] for x in wk].index(d)
    wkp+='<div style="display: flex; flex-direction: column; align-items: center; gap: 6px">'+board(a,b,c,col,perm(len(a),corners(a),99,i) if m else None,style='width: 58px; height: 58px',label=f'{d}, {"not finished" if m else "finished"}')+f'<span style="font-size: 15px; font-weight: 500">{d[:3]}</span></div>'
tabs=''.join(f'<span style="font-size: 16px; font-weight: {700 if t=="Today" else 500}; text-decoration: {"underline" if t=="Today" else "none"}; text-decoration-thickness: 2px; text-underline-offset: 6px">{t}</span>' if t=="Today" else f'<a href="{h}" style="font-size: 16px; font-weight: 500; text-decoration: none; height: 44px; display: flex; align-items: center">{t}</a>' for t,h in NAV)
body=f'''<main>
<h1 style="position: absolute; left: 20px; top: 56px; margin: 0; font-size: 44px; line-height: 0.98; font-weight: 700; letter-spacing: -0.04em">Tuesday,<br>22 December</h1>
<a href="PhonePlay.dc.html" aria-label="Continue today's board" style="position: absolute; left: 34px; top: 160px; width: 322px">{board(*pg[:3],pc,pp,pfx,'width: 322px; height: 406px',"Today's board, partly sorted")}</a>
<a href="PhonePlay.dc.html" style="{BTN}; position: absolute; left: 20px; right: 20px; top: 584px; height: 56px; font-size: 19px">Continue</a>
<section style="position: absolute; left: 20px; right: 20px; top: 662px; display: flex; justify-content: space-between">{wkp}</section>
<nav aria-label="Main" style="position: absolute; left: 24px; right: 24px; bottom: 28px; height: 44px; display: flex; align-items: center; justify-content: space-between">{tabs}</nav>
</main>'''
page('PhoneToday.dc.html','Today, phone',390,844,body)

W=1366;gx=80
fr={'Main.dc.html':(0,0,W,1024,'Today'),'Play.dc.html':(W+gx,0,W,1024,'Playing'),'Event.dc.html':(2*(W+gx),0,W,1024,'The Long Night'),'Shelf.dc.html':(0,1144,W,1024,'Shelf'),'Mix.dc.html':(W+gx,1144,W,1024,'Mix'),'PhoneToday.dc.html':(2*(W+gx),1144,390,844,'Today on a phone'),'PhonePlay.dc.html':(2*(W+gx)+470,1144,390,844,'Playing on a phone')}
bd={k:{'x':x,'y':y,'w':w,'h':h,'title':t,**({'is_interactive':True})} for k,(x,y,w,h,t) in fr.items()}
json.dump({"v":3,"createdOnFiles":{"v":1,"at":datetime.datetime.utcnow().strftime('%Y-%m-%dT%H:%M:%SZ')},"title":"Color puzzle game mockups","launch":{"view":"canvas"},"pages":[],"boards":bd,"order":list(fr),"notes":{},"designSystems":[]},open(R+'canvas.json','w'),indent=1)
for f in sorted(os.listdir(R)): print(f,os.path.getsize(R+f))
