import sys; sys.path.insert(0,sys.argv[1])
from compare import nbt
from pathlib import Path
import zlib
from collections import Counter,defaultdict,deque
from multiprocessing import Pool
def one(f):
    b=Path(f).read_bytes(); W={}; I={}
    for i in range(1024):
        o=int.from_bytes(b[4*i:4*i+3],"big")*4096
        if not o: continue
        c=nbt(zlib.decompress(b[o+5:o+4+int.from_bytes(b[o:o+4],"big")])); cx,cz=c["xPos"],c["zPos"]
        for s in c["sections"]:
            Y=s["Y"]
            if Y<3 or "block_states" not in s: continue
            q=s["block_states"]; pal=q["palette"]; L=[]
            for e in pal:
                n=e["Name"][10:]; L.append(int(e["Properties"]["level"]) if n=="water" else 0 if e.get("Properties",{}).get("waterlogged")=="true" else -1)
            if max(L)<0: continue
            a=q.get("data"); k=max(4,(len(pal)-1).bit_length()); n=64//k; m=(1<<k)-1
            for j in range(4096):
                l=L[a[j//n]>>k*(j%n)&m] if a else L[0]
                if l>=0: W[(cx*16+(j&15),Y*16+(j>>8),cz*16+(j>>4&15))]=l
    return W
if __name__=="__main__":
    with Pool(8) as P: r=P.map(one,[str(f) for d in sys.argv[2:4] for f in sorted(Path(d).glob("*.mca"))])
    A={};B={}
    for w in r[:4]: A.update(w)
    for w in r[4:]: B.update(w)
    N={k:v for k,v in B.items() if k not in A and -300<k[0]<250 and -430<k[2]<160}
    print("eau avant",len(A),"apres",len(B),"ajoutee",len(N),"sources",sum(v==0 for v in N.values()),"coule 1-7",sum(0<v<8 for v in N.values()),"tombe",sum(v>=8 for v in N.values()))
    seen=set(); G=[]
    for s in N:
        if s in seen: continue
        q=deque([s]); seen.add(s); c=[]
        while q:
            p=q.popleft(); c.append(p)
            for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                t=(p[0]+d[0],p[1]+d[1],p[2]+d[2])
                if t in N and t not in seen: seen.add(t); q.append(t)
        G.append(c)
    G=[c for c in G if any(N[p]>0 for p in c)]; G.sort(key=lambda c:-sum(N[p]>0 for p in c))
    for c in G[:14]:
        r=[(min(p[i] for p in c),max(p[i] for p in c)) for i in range(3)]; l=Counter("source" if N[p]==0 else "coule" if N[p]<8 else "tombe" for p in c); print(len(c),"x",r[0],"y",r[1],"z",r[2],dict(l))
    print("groupes",len(G)); c=G[0]; y=Counter((p[1],"s" if N[p]==0 else "c" if N[p]<8 else "t") for p in c); print(sorted(y.items(),reverse=True)[:60])
