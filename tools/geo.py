import math,json,itertools,random
import numpy as np
from shapely.geometry import Polygon,Point,box
from shapely.ops import unary_union
S3=math.sqrt(3)
def hp(x,y): return (x+.5*y, S3/2*y)
HAT=[(0,0),(-1,-1),(0,-2),(2,-2),(2,-1),(4,-2),(5,-1),(4,0),(3,0),(2,2),(0,3),(0,2),(-1,2)]
def rot(p): return (-p[1],p[0]+p[1])       # 60deg in hex coords
def ref(p): return (p[0]+p[1],-p[1])       # mirror
A=(2,2);B=(-2,4)
def kites_at(c):
    out=[]
    a=(2,2);b=(-2,4)
    # center->edge midpoint has length sqrt3: half of centre lattice vectors
    m=(1,1)
    for k in range(6):
        n=rot(m)
        # vertex: distance 2 between m and n directions
        v=((m[0]+n[0])*2/3,(m[1]+n[1])*2/3)
        out.append([c,(c[0]+m[0],c[1]+m[1]),(c[0]+v[0],c[1]+v[1]),(c[0]+n[0],c[1]+n[1])])
        m=n
    return out
def hats(region_fn,R=14,seed=1):
    from pysat.solvers import Cadical153
    from pysat.card import CardEnc
    hatp=Polygon([hp(*p) for p in HAT])
    best=None
    for ox in range(-3,4):
        for oy in range(-3,4):
            ks=[]
            for i in range(-3,4):
                for j in range(-3,4):
                    c=(ox+2*i-2*j,oy+2*i+4*j)
                    for k in kites_at(c):
                        P=Polygon([hp(*q) for q in k]); a=P.intersection(hatp).area/P.area
                        if a>.01: ks.append(a)
            if len(ks)==8 and min(ks)>.99: best=(ox,oy)
        if best:break
    ox,oy=best
    base=[(x-ox,y-oy) for x,y in HAT]
    cells={}
    key=lambda poly:(round(sum(hp(*q)[0] for q in poly)/4,2),round(sum(hp(*q)[1] for q in poly)/4,2))
    allk={}
    N=9
    for i in range(-N,N+1):
        for j in range(-N,N+1):
            for k in kites_at((2*i-2*j,2*i+4*j)): allk[key(k)]=k
    keys=list(allk); arr=np.array(keys)
    region=set(k for k in keys if region_fn(*k))
    pl=[];cover={k:[] for k in keys}
    orients=[]
    for f in range(2):
        q=[ref(p) for p in base] if f else base
        for r in range(6):
            orients.append(q); q=[rot(p) for p in q]
    ocells=[]
    near=[k for k in keys if abs(k[0])<9 and abs(k[1])<9]
    for o in orients:
        P=Polygon([hp(*p) for p in o]).buffer(1e-6)
        ocells.append([k for k in near if P.contains(Point(k))]); assert len(ocells[-1])==8
    ks=set(keys)
    rk={}
    for k in keys: rk[(round(k[0]*50),round(k[1]*50))]=k
    def look(x,y):
        a,b=round(x*50),round(y*50)
        for da in(0,1,-1):
            for db in(0,1,-1):
                if (a+da,b+db) in rk: return rk[(a+da,b+db)]
    for i in range(-N,N+1):
        for j in range(-N,N+1):
            t=(2*i-2*j,2*i+4*j);tx,ty=hp(*t)
            for oi,o in enumerate(orients):
                cs=[look(k[0]+tx,k[1]+ty) for k in ocells[oi]]
                if any(c is None for c in cs): continue
                if not any(c in region for c in cs): continue
                pl.append(([ (p[0]+t[0],p[1]+t[1]) for p in o],oi))
                for c in cs: cover[c].append(len(pl))
    s=Cadical153()
    rnd=random.Random(seed)
    for k in keys:
        L=cover[k]
        if k in region: s.add_clause(L)
        for a,b in itertools.combinations(L,2): s.add_clause([-a,-b])
    assert s.solve()
    m=set(x for x in s.get_model() if x>0)
    return [[hp(*p) for p in pl[i-1][0]] for i in sorted(m) if i<=len(pl)]
def penrose(n=4,R=1):
    phi=(1+5**.5)/2; T=[]
    import cmath
    for i in range(10):
        b=cmath.rect(1,(2*i-1)*math.pi/10);c=cmath.rect(1,(2*i+1)*math.pi/10)
        if i%2==0:b,c=c,b
        T.append((0,0j,b,c))
    for _ in range(n):
        O=[]
        for t,a,b,c in T:
            if t==0:
                p=a+(b-a)/phi; O+=[(0,c,p,b),(1,p,c,a)]
            else:
                q=b+(a-b)/phi; r=b+(c-b)/phi; O+=[(1,r,c,a),(1,q,r,b),(0,r,q,a)]
        T=O
    d={}
    for t,a,b,c in T:
        m=(b+c)/2; d.setdefault((round(m.real,5),round(m.imag,5)),[]).append((a,b,c))
    out=[]
    for v in d.values():
        if len(v)==2:
            (a,b,c),(a2,_,_)=v; out.append([(z.real,z.imag) for z in (a,b,a2,c)])
    return [p for p in out if math.hypot(*np.mean(p,axis=0))<R]
def seeds(n=90):
    from scipy.spatial import Voronoi
    g=math.pi*(3-5**.5)
    pts=[(math.sqrt(i+.5)*math.cos(i*g),math.sqrt(i+.5)*math.sin(i*g)) for i in range(n*3)]
    v=Voronoi(pts);out=[]
    for i in range(n):
        out.append([tuple(v.vertices[j]) for j in v.regions[v.point_region[i]]])
    return out
def cairo(nx=5,ny=5):
    out=[];k=(math.sqrt(3)-1)/2/ (math.sqrt(3)) ; 
    # cairo from basket of crossing hexagons: build on 2x2 square cell
    a=.5*(math.tan(math.radians(30)))  # edge offset
    from shapely.geometry import MultiPoint
    # dual of snub square tiling
    s=1;h=S3/2
    from scipy.spatial import Voronoi
    L=(1+S3)/math.sqrt(2)
    c=math.cos(math.radians(15))/math.sqrt(2)
    P=[]
    d=1/math.sqrt(2)
    th=math.radians(15)
    for i in range(-1,nx+2):
        for j in range(-1,ny+2):
            for q in range(4):
                sg=1 if (i+j)%2==0 else -1
                an=math.radians(45+90*q)+sg*th
                P.append((i*L+d*math.cos(an),j*L+d*math.sin(an),i,j))
    v=Voronoi([p[:2] for p in P])
    for n,p in enumerate(P):
        if 0<=p[2]<nx and 0<=p[3]<ny:
            out.append([tuple(v.vertices[j]) for j in v.regions[v.point_region[n]]])
    return out
def rose(rings=(6,12,18,24),step=1.0):
    # concentric interlocking kites
    out=[]
    n=16;K=6
    def pt(r,a): return (r*math.sin(a),-r*math.cos(a))
    rad=[0]+[1.0*1.42**i for i in range(K+1)]
    d=math.pi/n
    for k in range(K):
        for i in range(n):
            a=2*d*i+(d if k%2 else 0)
            r0=rad[k];r1=rad[k+1];r2=rad[k+2] if k+2<len(rad) else rad[k+1]
            if k==K-1: r2=r1*1.0
            out.append([pt(r0,a),pt(r1,a+d),pt(r2,a),pt(r1,a-d)] if k<K-1 else [pt(r0,a),pt(r1,a+d),pt(r1,a-d)])
    return out
def norm(ps,W=1000,H=1000,fit=True):
    a=np.concatenate([np.array(p) for p in ps]);lo=a.min(0);hi=a.max(0)
    s=min(W/(hi[0]-lo[0]),H/(hi[1]-lo[1]))
    w,h=(hi-lo)*s
    return [[(round((x-lo[0])*s),round((y-lo[1])*s)) for x,y in p] for p in ps],round(w),round(h)
def lin(c): return c/12.92 if c<=.04045 else ((c+.055)/1.055)**2.4
def unl(c): c=max(0,min(1,c)); return 12.92*c if c<=.0031308 else 1.055*c**(1/2.4)-.055
def lab(h):
    r,g,b=[lin(int(h[i:i+2],16)/255) for i in(1,3,5)]
    l,m,s=[x**(1/3) for x in(.4122214708*r+.5363325363*g+.0514459929*b,.2119034982*r+.6806995451*g+.1073969566*b,.0883024619*r+.2817188376*g+.6299787005*b)]
    return np.array([.2104542553*l+.793617785*m-.0040720468*s,1.9779984951*l-2.428592205*m+.4505937099*s,.0259040371*l+.7827717662*m-.808675766*s])
def hx(L):
    l=(L[0]+.3963377774*L[1]+.2158037573*L[2])**3;m=(L[0]-.1055613458*L[1]-.0638541728*L[2])**3;s=(L[0]-.0894841775*L[1]-1.291485548*L[2])**3
    rgb=(4.0767416621*l-3.3077115913*m+.2309699292*s,-1.2684380046*l+2.6097574011*m-.3413193965*s,-.0041960863*l-.7034186147*m+1.707614701*s)
    return '#%02x%02x%02x'%tuple(round(unl(c)*255) for c in rgb)
def cen(p):
    q=Polygon(p).centroid; return q.x,q.y
def grad(ps,W,H,c4):
    C=[lab(c) for c in c4];cs=[cen(p) for p in ps]
    x0=min(c[0] for c in cs);x1=max(c[0] for c in cs);y0=min(c[1] for c in cs);y1=max(c[1] for c in cs)
    o=[]
    for x,y in cs:
        u=(x-x0)/(x1-x0);v=(y-y0)/(y1-y0)
        o.append(hx((C[0]*(1-u)+C[1]*u)*(1-v)+(C[2]*(1-u)+C[3]*u)*v))
    return o
if __name__=='__main__':
    G={}
    G['hatL']=norm(hats(lambda x,y:abs(x)<13.4 and abs(y)<10.4,seed=3))
    G['hatP']=norm(hats(lambda x,y:abs(x)<7.2 and abs(y)<10.2,seed=5),1000,1500)
    G['hatW']=norm(hats(lambda x,y:abs(x)<11.6 and abs(y)<9.6,seed=8))
    G['hatS']=norm(hats(lambda x,y:x*x+y*y<52,seed=2))
    G['penrose']=norm(penrose(4,.80))
    G['seeds']=norm(seeds(80))
    G['cairo']=norm(cairo(4,5))
    G['rose']=norm(rose())
    for k,v in G.items(): print(k,len(v[0]),v[1],v[2])
    json.dump(G,open(__file__.replace('geo.py','geo.json'),'w'))
