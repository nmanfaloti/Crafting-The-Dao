import gzip,struct
b=gzip.decompress(open("src/main/resources/data/ctdmod/sect/pieces.bin","rb").read()); p=0
def u(f):
    global p; v=struct.unpack_from(">"+f,b,p)[0]; p+=struct.calcsize(">"+f); return v
def s():
    global p; n=u("H"); v=b[p:p+n].decode(); p+=n; return v
pal=[s() for _ in range(u("H"))]; P={}
for _ in range(u("H")):
    n=s(); sz=[[u("b") for _ in range(4)] for _ in range(u("B"))]; L=[]
    for _ in sz:
        for t in range(4):
            m=u("i"); f=struct.unpack_from(f">{3*m}b{m}H" if 0 else f">{3*m}b",b,p); q=struct.unpack_from(f">{m}H",b,p+3*m); p+=5*m
            if t==0: L.append({(f[i],f[m+i],f[2*m+i]):pal[q[i]].split(":")[-1] for i in range(m)})
    P[n]=L
assert p==len(b)
if __name__=="__main__":
    print(len(P)); import re
    for n,L in P.items():
        for i,v in enumerate(L):
            for c,q in v.items():
                if "_door[" not in q or "half=lower" not in q: continue
                x,y,z=c; ax=(1,0) if re.search("facing=(north|south)",q) else (0,1)
                miss=[]
                for d in(-1,1):
                    a=(x+d*ax[0],z+d*ax[1])
                    g=[v.get((a[0],y+k,a[1]),"air") for k in(0,1)]
                    if all(e=="air" or "carpet" in e or e.startswith("light") for e in g): miss.append((a[0],y,a[1]))
                if miss: print("OUVERT a cote",n,"niv",i+1,"porte",c,re.search("facing=\w+",q)[0],re.search("hinge=\w+",q)[0],"vide",miss)
    print({n:[sum("_door[" in q and "lower" in q for q in v.values()) for v in L] for n,L in P.items() if any("_door[" in q for v in L for q in v.values())})
    v=P["maison_a"][0]; ds=[c for c,q in v.items() if "_door[" in q]
    if ds:
        z=ds[0][2]
        for y in range(5,-1,-1): print(y," ".join(v.get((x,y,z),"-")[:12].ljust(12) for x in range(-6,7)))
