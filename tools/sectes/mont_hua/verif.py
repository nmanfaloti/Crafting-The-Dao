"""Relit le paquet comme le jeu : commandes, modèles, étiquettes, puis compare chaque étape."""
import gzip, json, pickle, re, struct, sys, numpy as np
from pathlib import Path
from collections import Counter
D=Path("datapack/data/mont_hua_v1"); F=D/"function"; NS="mont_hua_v1"
def nbt(b):
    p=[0]
    def u(f):
        v=struct.unpack_from(">"+f,b,p[0]); p[0]+=struct.calcsize(">"+f); return v[0]
    def s(): n=u("H"); v=b[p[0]:p[0]+n].decode(); p[0]+=n; return v
    def r(t):
        if t in (1,2,3,4,5,6): return u("bhiqfd"[t-1])
        if t==8: return s()
        if t==9: k=u("b"); return [r(k) for _ in range(u("i"))]
        if t==10:
            o={}
            while (k:=u("b")): n=s(); o[n]=r(k)
            return o
        if t==11: return [u("i") for _ in range(u("i"))]
        raise ValueError(t)
    u("b"); s(); return r(10)
E,P,o,*_=pickle.load(open("etats.pkl","rb")); key=lambda n,pr:(n.replace("minecraft:",""),tuple(sorted(pr)))
ids={key(p[0],p[1]):i for i,p in enumerate(P) if p}; W=np.zeros(E[0].shape,np.uint16); X=-o[0]; dz=2-o[2]; big=0
def rel(t): return int(t[1:] or 0)
def place(n,x,y,z):
    global big
    t=nbt(gzip.decompress((D/f"structure/{n}.nbt").read_bytes())); assert max(t["size"])<=48; big=max(big,len(t["blocks"]))
    loc=[]
    for q in t["palette"]:
        k=key(q["Name"],list(q.get("Properties",{}).items())); loc.append(0 if k[0]=="air" else ids.setdefault(k,len(ids)+1))
    a=np.array([b["pos"]+[loc[b["state"]]] for b in t["blocks"]]); W[a[:,0]+x+X,a[:,1]+y+1,a[:,2]+z-dz-o[2]+2*0+0 if False else a[:,2]+z-(dz+o[2])]=a[:,3]
def run(f):
    for l in (F/f"{f}.mcfunction").read_text().splitlines():
        m=re.match(r"place template \w+:(\w+) (\S+) (\S+) (\S+)$",l)
        if m: place(m[1],*map(rel,m.groups()[1:]))
n=0
while (F/f"etape/{n}_ici.mcfunction").exists(): run(f"etape/{n}_ici"); n+=1
def same(e): a=E[e].copy(); a[:,0]=0; b=W.copy(); b[:,0]=0; return int((a!=b).sum())
print("ruine",n,"différences",same(0)); k=0; steps=0
while (F/f"bloc/{k}.mcfunction").exists():
    run(f"bloc/{k}"); t=(F/f"bloc/{k}.mcfunction").read_text(); m=re.search(r"etape/fin_(\d)",t)
    if m: print("étape",m[1],"après",k+1,"pas, différences",same(int(m[1])),"échafaudages restants",int((W==ids.get(('scaffolding',),-1)).sum())+sum(int((W==i).sum()) for q,i in ids.items() if q[0]=="scaffolding"))
    k+=1
print("plus gros modèle",big)
# Références et syntaxe simple
fs={str(p.relative_to(F))[:-11] for p in F.rglob("*.mcfunction")}; miss=set(); verbs=Counter()
for p in F.rglob("*.mcfunction"):
    for l in p.read_text().splitlines():
        if l and l[0]!="#": verbs[l.lstrip("$").split()[0]]+=1; assert l[0]=="$" or "$(" not in l,(p,l)
        for m in re.findall(NS+r":([\w/]+)",l):
            if f"function {NS}:{m}" in l and m not in fs: miss.add(m)
        for m in re.findall(r"(\[\{.*\}\]|\[\"\".*\])$",l): json.loads(m)
print("fonctions",len(fs),"références perdues",miss,dict(verbs))
