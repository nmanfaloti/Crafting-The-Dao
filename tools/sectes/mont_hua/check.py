import pickle, sys, numpy as np
from collections import Counter, deque
from lib import is_full
E,P,o,CIB,ETG,VOL,H,K,PAR=pickle.load(open('etats.pkl','rb')); k=int(sys.argv[1]); a=E[k]; A=a.shape; X,_,Z0=[-v for v in o]; Z0=-Z0
nm=[p[0] if p else '' for p in P]
SOFTN=('carpet','grass','fern','ladder','button','vine','trapdoor','pink_petals','azure_bluet','oxeye_daisy','allium','carrots','beetroots','potatoes','_bed_')
GATE=('fence_gate',)
soft=np.array([not n or (n!='grass_block' and (n=='light' or n.endswith(SOFTN+GATE))) for n in nm]); tall=np.array([n.endswith(('_wall','_fence','fence_gate')) for n in nm]); liq=np.array([n in('water','lava') for n in nm]); lad=np.array([n=='ladder' for n in nm])
half=np.array([bool(p) and (p[0].endswith('_slab') and dict(p[1]).get('type')=='bottom' or p[0].endswith(('_bed','cushion'))) for p in P])
F=(soft|half)[a]; F[:,1:]&=True
F=soft[a]; TL=(tall|liq)[a]; LD=lad[a]; S=np.zeros(A,bool); S[:,1:-1]=F[:,1:-1]&F[:,2:]&((~F[:,:-2]&~TL[:,:-2])|LD[:,1:-1]|LD[:,:-2])
i=lambda x,y,z:(x+X,y,z-Z0); seen=np.zeros(A,bool); s0=i(0,1,-12); assert S[s0]; seen[s0]=1; q=deque([s0])
while q:
    x,y,z=q.popleft(); c=[(x+dx,y+d,z+dz) for dx,dz in((1,0),(-1,0),(0,1),(0,-1)) for d in(1,0,-1,-2)]
    if LD[x,y,z] or LD[x,y-1,z]: c+=[(x,y+1,z),(x,y-1,z)]
    for p in c:
        if 0<p[0]<A[0]-1 and 0<p[1]<A[1]-1 and 0<p[2]<A[2]-1 and not seen[p] and S[p] and not(p[1]>y and not F[x,min(y+2,A[1]-1),z] and not LD[x,y,z]): seen[p]=1; q.append(p)
def near(x,y,z,r=2,h=3): p=i(x,y,z); return bool(seen[p[0]-r:p[0]+r+1,p[1]:p[1]+h,p[2]-r:p[2]+r+1].any())
last={}
for e,n,x,y,z in CIB:
    if e<=k: last[n]=(x,y,z)
no=[n for n,(x,y,z) in last.items() if not near(x,y+1,z + (12 if n=='retraite' else 0), 4 if n in('puits','prunier') else 3)]
if not near(*[PAR['prunier'][0]-10,63,205],3): no.append('sommet')
print(k,'bâtiments',len(last),'inaccessibles',no)
if k==4: print(k,'étages non atteints',[(x,z,f) for x,z,ys in ETG for f in ys if not near(x,f,z,3,1)],'sur',sum(len(e[2]) for e in ETG))
bad=Counter(); ex=[]
for g,p in enumerate(P):
    if not p: continue
    n,d=p[0],dict(p[1])
    if n in('lantern','ladder','short_grass','fern','pink_petals','chain','campfire','bell','carrots','potatoes','beetroots') or n.endswith(('_bed','carpet')) or n.startswith('ctdmod:'):
        for x,y,z in np.argwhere(a==g):
            if n=='chain' or d.get('hanging')=='true' or 'palace_lantern' in n: u=(x,y+1,z)
            elif n=='ladder': u={'north':(x,y,z+1),'south':(x,y,z-1),'west':(x+1,y,z),'east':(x-1,y,z)}[d['facing']]
            elif n=='ctdmod:ink_scroll': u={'north':(x,y,z+1),'south':(x,y,z-1),'west':(x+1,y,z),'east':(x-1,y,z)}[d['facing']]
            else: u=(x,y-1,z)
            m=nm[a[u]]; up=dict(P[a[u]][1]) if m else {}
            if not m or soft[a[u]] or liq[a[u]] or (u[1]<y and up.get('type')=='bottom'): bad[n]+=1; ex.append((n,int(x-X),int(y),int(z+Z0),m))
beds=sum(1 for g,p in enumerate(P) if p and p[0].endswith('_bed') and dict(p[1])['part']=='foot' for x,y,z in np.argwhere(a==g) if not nm[a[(x+{'south':0,'north':0,'east':1,'west':-1}[dict(p[1])['facing']]),y,z+{'south':1,'north':-1,'east':0,'west':0}[dict(p[1])['facing']]]].endswith('_bed'))
print(k,'sans support',dict(bad),ex[:14],'lits cassés',beds)
leak=[]
for g,p in enumerate(P):
    if p and p[0]=='water':
        for x,y,z in np.argwhere(a==g):
            for u in((x,y-1,z),(x+1,y,z),(x-1,y,z),(x,y,z+1),(x,y,z-1)):
                if soft[a[u]] : leak.append((int(x-X),int(y),int(z+Z0),nm[a[u]]))
print(k,'eau ouverte',len(leak),leak[:6])
# blocs flottants : tout ce qui n'est relié à rien
from scipy import ndimage
lab,nb=ndimage.label(a>0,structure=np.ones((3,3,3))); c=np.bincount(lab.ravel()); fl=[(int(c[q]),)+tuple(int(v) for v in (np.argwhere(lab==q)[0]+np.array(o))) for q in np.nonzero(c<2000)[0] if q][:12]
print(k,'morceaux flottants',int(((c<2000)&(c>0)).sum()),fl)
bl=np.array([15 if n in('shroomlight','ctdmod:palace_lantern','ctdmod:floor_lamp','campfire','lantern') else int(dict(p[1]).get('level',0)) if n=='light' else 0 for n,p in zip(nm,P)])
