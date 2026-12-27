import pickle,sys,struct,statistics
r=pickle.load(open(sys.argv[1],"rb")); G={}
from_=lambda c:c
import array
W=1024; h=array.array("i",[63]*W*W); w=bytearray(W*W); t=array.array("i",[0]*W*W)
for cx,cz,o,n,_ in r:
    if o is None: continue
    for j in range(256):
        x=cx*16+512+(j&15); z=cz*16+512+(j>>4)
        if not(0<=x<W and 0<=z<W): continue
        i=x*W+z
        if n[j]>o[j]: w[i]=1; t[i]=n[j]; h[i]=o[j]
        else: h[i]=min(o[j],n[j])
k=array.array("i",h)
for x in range(2,W-2):
    for z in range(2,W-2):
        i=x*W+z; m=sorted(h[i+a*W+b] for a in(-2,0,2) for b in(-2,0,2))[4]
        if h[i]-m>3 and min(h[i-W],h[i+W],h[i-1],h[i+1])<=m+1: k[i]=m
with open(sys.argv[2],"wb") as f: f.write(struct.pack(f">{W*W}h",*k)); f.write(w); f.write(struct.pack(f">{W*W}h",*t))
print("eau",sum(w)/W/W, "y", min(k),max(k))
