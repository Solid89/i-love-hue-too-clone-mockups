import sys,re,json,os
HERE=os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0,HERE)
src=open(os.path.join(HERE,'build.py')).read()
# reuse shape builders and pigment list from the mockup build
exec(src[:src.index('# ---- palettes')])
exec("P=lambda p:' '.join(f'{x},{y}' for x,y in p)\nSMALT='#3f5fb0'")
a=src.index("D='Daily board, '");b=src.index('assert len(PG)==len(ws)');exec(src[a:b].replace('ws,ww,wh=G[\'hatW\'];',''))
T={'Red lead':'Lead, heated until it turns orange-red. Its Latin name, minium, gave us the word miniature.',
'Cadmium red':'Made from cadmium, sulfur and selenium, and sold to artists since the early 1900s.',
"Dragon's blood":'A dark red resin from several tropical trees, including the dragon tree.',
'Venetian red':'A warm red made of iron oxide, named after Venice.',
'Quinacridone':'A vivid lab-made family of reds and violets, first sold in the 1950s and used in car paint.',
"Potter's pink":'Made with tin and chromium in the 1700s to color English pottery.',
'Realgar':'A red-orange arsenic mineral. Light slowly turns it yellow.',
'Lead-tin yellow':'Titian and Vermeer both used it. Then it was forgotten until the 1940s.',
'Cadmium yellow':'Strong, warm and opaque. Monet was fond of it.',
'Aureolin':'A clear yellow made with cobalt, prized by watercolor painters in the 1800s.',
'Weld':'A yellow dye from a wild plant. Dyers put it over blue to make green cloth.',
'Raw sienna':'A golden-brown earth, named after Siena in Italy.',
'Raw umber':'A brown earth with manganese in it, which helps oil paint dry faster.',
"Scheele's green":'An arsenic green from the 1770s. It colored wallpaper before people understood how poisonous it was.',
'Cobalt green':'Made with cobalt and zinc, and first described in 1780.',
'Sap green':'Pressed from unripe buckthorn berries and kept as a thick syrup.',
'Chromium oxide':'A quiet, opaque green that almost nothing can fade.',
'Egyptian blue':'Made in Egypt about 5,000 years ago. In visible light it gives off an infrared glow that our eyes cannot see.',
'Cerulean':'A sky blue made with cobalt and tin, popular with painters since the 1860s.',
'Cobalt blue':'Developed in France in 1802 as a cheaper rival to ultramarine.',
'Maya blue':'Indigo locked inside a clay. It has stayed bright through centuries of heat and rain.',
'Cobalt violet':'One of the first true violet pigments, from the mid 1800s.',
'Manganese violet':'Made in Germany in 1868. Before it, most purples were mixed from red and blue.',
'Han purple':'Made in ancient China and found on the Terracotta Army.',
'Lead white':'Strips of lead left beside vinegar until a white crust grew on them.',
'YInMn blue':'Found by chance in 2009 at Oregon State University. The name lists its elements: yttrium, indium and manganese.'}
pig=[]
for n,h,g,f,t in PG:
    t=T.get(n) or t; assert t,n; pig.append([n,h,g,t])
def seedsN(n): return norm(seeds(n))
def rosek(n,K,inner):
    pt=lambda r,a:(r*math.sin(a),-r*math.cos(a));d=math.pi/n;o=[];rad=inner
    for k in range(K):
        for i in range(n):
            a=2*d*i+(d if k%2 else 0)
            if k==0:
                if i%2==0:o.append([pt(0,0),pt(rad[1],a-d),pt(rad[2],a),pt(rad[1],a+d),pt(rad[2],a+2*d),pt(rad[1],a+3*d)])
            else:o.append([pt(rad[k],a),pt(rad[k+1],a+d),pt(rad[k+2],a),pt(rad[k+1],a-d)])
    return norm(o)
H=lambda x,y,s:norm(hats(lambda a,b:abs(a)<x and abs(b)<y,seed=s))
SH={'hat':[H(8.4,5.6,1),H(10.8,7.4,2),H(13.4,10.4,3)],
'rhomb':[norm(penrose(3,.62)),norm(penrose(4,.55)),norm(penrose(4,.72))],
'seed':[seedsN(24),seedsN(48),seedsN(82)],
'cairo':[norm(cairo2(4,3)),norm(cairo2(6,4)),norm(cairo2(7,6))],
'rose':[rosek(8,4,[0,1,1.8,2.6,3.3,3.3]),rosek(12,5,[0,1,1.8,2.65,3.5,4.2,4.2]),rosek(14,6,[0,1,1.75,2.6,3.5,4.4,5.2,5.2])]}
# ---- five more shapes
from scipy.spatial import Voronoi
def clean(q):
    o=[]
    for p in q:
        if not o or math.hypot(p[0]-o[-1][0],p[1]-o[-1][1])>1e-6:o.append(p)
    return o[:-1] if math.hypot(o[0][0]-o[-1][0],o[0][1]-o[-1][1])<1e-6 else o
def nearest(ps,n,ax=1.0):
    c=[cen(p) for p in ps];return norm([ps[i] for i in sorted(range(len(ps)),key=lambda i:((c[i][0]*ax)**2+c[i][1]**2,round(c[i][0],3)))[:n]])
def inbox(ps,w,h):
    return norm([p for p in ps if abs(cen(p)[0])<w and abs(cen(p)[1])<h])
def herring(w,h):
    r=math.sqrt(.5);o=[]
    for x in range(-14,15):
        for y in range(-14,15):
            k=(x-y)%4
            if k==0:q=[(x,y),(x+2,y),(x+2,y+1),(x,y+1)]
            elif k==2:q=[(x,y-1),(x+1,y-1),(x+1,y+1),(x,y+1)]
            else:continue
            o.append([((a-b)*r,(a+b)*r) for a,b in q])
    return inbox(o,w,h)
def scales(nx,ny):
    o=[];arc=lambda cx,cy,a,b:[(cx+math.cos(math.radians(a+(b-a)*t/6)),cy+math.sin(math.radians(a+(b-a)*t/6))) for t in range(7)]
    for j in range(ny):
        for i in range(nx-(j%2)):
            x=2*i+(j%2);o.append(clean(arc(x,j,0,90)+arc(x,j,90,180)+arc(x-1,j-1,90,0)+arc(x+1,j-1,180,90)))
    return norm(o)
def floret(n):
    P=[(a+b/2,b*S3/2) for a in range(-16,17) for b in range(-16,17) if (a-2*b)%7]
    v=Voronoi(P);o=[]
    for i in range(len(P)):
        if math.hypot(*P[i])<8:o.append(clean([tuple(v.vertices[k]) for k in v.regions[v.point_region[i]]]))
    return nearest(o,n)
def swirl(n,K,r0):
    tw=lambda r:1.1*math.log(r/r0);pt=lambda r,a:(r*math.cos(a+tw(r)),r*math.sin(a+tw(r)));o=[];d=2*math.pi/n
    o.append([(r0*math.cos(2*math.pi*t/(2*n)),r0*math.sin(2*math.pi*t/(2*n))) for t in range(2*n)])
    for k in range(K):
        a0,a1=r0+k,r0+k+1
        for i in range(n):
            A=d*i;S=[a0+(a1-a0)*t/3 for t in range(4)]
            o.append([pt(r,A) for r in S]+[pt(a1,A+d/2)]+[pt(r,A+d) for r in S[::-1]]+[pt(a0,A+d/2)])
    return norm(o)
def glass(n,ax,seed):
    import random as R
    r=R.Random(seed);b=box(0,0,ax,1);P=[(r.random()*ax,r.random()) for _ in range(n)]
    for it in range(4):
        far=[(-9,-9),(9+ax,-9),(-9,9),(9+ax,9)];v=Voronoi(P+far);C=[Polygon([v.vertices[k] for k in v.regions[v.point_region[i]]]).intersection(b) for i in range(n)]
        P=[(c.centroid.x,c.centroid.y) for c in C]
    return norm([list(c.exterior.coords)[:-1] for c in C])
SH.update({'brick':[herring(3.7,3.4),herring(5.8,4.5),herring(7.2,6.1)],'scale':[scales(5,5),scales(8,7),scales(9,10)],
'floret':[floret(27),floret(54),floret(84)],'spiral':[swirl(8,3,1.1),swirl(10,5,1.4),swirl(14,6,2)],'glass':[glass(26,1.3,4),glass(52,1.35,7),glass(86,1.2,11)]})
def check(k,x):
    q=[Polygon(p) for p in x[0]];assert all(p.is_valid and p.area>0 for p in q),k
    tot=sum(p.area for p in q);u=unary_union([p.buffer(.8) for p in q]).buffer(-.8);print(k,len(q),'overlap',round((tot-unary_union(q).area)/tot,4),'one piece',u.geom_type=='Polygon','holes',0 if u.geom_type!='Polygon' else len(u.interiors),'smallest',round(min(p.area for p in q)/tot*len(q),2))
for k in ('brick','scale','floret','spiral','glass'):
    for x in SH[k]:check(k,x)
out={}
for k,v in SH.items():
    print(k,[(len(x[0]),x[1],x[2]) for x in v])
    out[k]=[{'w':w,'h':h,'t':[[c for p in q for c in p] for q in ps]} for ps,w,h in v]
ws,ww,wh=G['hatW'];assert len(ws)==len(PG)
tg=[lab(c) for c in grad(ws,ww,wh,['#f6d24a','#5f9a4a','#c23a35','#2b3aa8'])]
_,asg=linear_sum_assignment(np.array([[np.sum((t-lab(p[1]))**2*np.array([.6,1,1])) for p in PG] for t in tg]))
wall={'w':ww,'h':wh,'t':[[c for p in q for c in p] for q in ws],'a':[int(x) for x in asg]}
rs,meta=rose24();rn,rw,rh=norm(rs)
rose=[[int(i),int(k),[c for p in q for c in p]] for (k,i),q in zip(meta,rn)]
one=norm([[hp(*p) for p in HAT]],400,400)
J=lambda o:json.dumps(o,separators=(',',':'),ensure_ascii=False)
open(os.path.join(HERE,'..','data.js'),'w').write(f"// Generated puzzle geometry and pigment data.\nconst PIGMENTS={J(pig)};\nconst SHAPES={J(out)};\nconst WALL={J(wall)};\nconst ROSE={J(rose)};\nconst HAT={J({'w':one[1],'h':one[2],'t':[c for p in one[0][0] for c in p]})};\n")
