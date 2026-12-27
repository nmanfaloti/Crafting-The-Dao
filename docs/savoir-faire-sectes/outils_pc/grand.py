import sys; sys.path.insert(0, sys.argv[3])
from pathlib import Path
from compare import nbt
import zlib
from multiprocessing import Pool
# zone x -132..251, z -312..71 ; y -64..255 ; valeur = genre | lumiere<<4
CX=range(-20,26); CZ=range(-31,15)
THIN=("torch","carpet","flower","grass","fern","petals","bluet","orchid","tulip","button","pressure","rail","vine","snow","sign","banner","dandelion","poppy","allium","daisy","roots","sapling","mushroom","chain","lantern","candle","azalea","bush","lichen","dripleaf","lily","kelp","sugar")
def kind(n):
    n=n.split(":")[1]
    if n in("air","cave_air","void_air"): return 0
    if n in("water","lava"): return 5
    if n.endswith("leaves"): return 2
    if n.endswith("_log") or n.endswith("_wood") or "mushroom_block" in n or n=="mushroom_stem": return 1
    if n.endswith("grass_block"): return 3
    if any(k in n for k in THIN) and not n.endswith("block") and n!="snow_block": return 6
    if n in("stone","dirt","coarse_dirt","podzol","gravel","sand","andesite","diorite","granite","deepslate","tuff","clay","sandstone","mud","calcite") or n.endswith("_ore") or "terracotta" in n: return 3
    if n.endswith(("slab","stairs","fence","wall","pane","door","gate","bars","trapdoor","bed","chest")): return 7
    return 4
def one(f):
    b=Path(f).read_bytes(); out=[]; rx,rz=map(int,Path(f).name.split(".")[1:3])
    for i in range(1024):
        cx=rx*32+(i&31); cz=rz*32+(i>>5)
        if cx not in CX or cz not in CZ: continue
        o=int.from_bytes(b[4*i:4*i+3],"big")*4096
        if not o: continue
        c=nbt(zlib.decompress(b[o+5:o+4+int.from_bytes(b[o:o+4],"big")])); v=bytearray(16*16*320)
        for s in c["sections"]:
            Y=s["Y"]
            if not 0<=Y<16 or "block_states" not in s: continue
            q=s["block_states"]; p=[kind(x["Name"]) for x in q["palette"]]; a=q.get("data"); L=s.get("BlockLight"); k=max(4,(len(p)-1).bit_length()); n=64//k; m=(1<<k)-1; B=(Y+4)*4096
            for j in range(4096):
                g=p[a[j//n]>>k*(j%n)&m] if a else p[0]
                v[B+j]=g|((L[j>>1]>>4*(j&1)&15)<<4 if L else 0)
        out.append((cx,cz,bytes(v)))
    return out
if __name__=="__main__":
    A=bytearray(b"\x03"*(736*736*64)+bytes(736*736*256))
    with Pool(4) as P: R=[x for l in P.map(one,[str(f) for f in Path(sys.argv[1]).glob("*.mca")]) for x in l]
    for cx,cz,v in R:
        for y in range(64,320):
            for z in range(16):
                o=(y*736+(cz+31)*16+z)*736+(cx+20)*16; A[o:o+16]=v[y*256+z*16:y*256+z*16+16]
    open(sys.argv[2],"wb").write(A); print(len(R),"chunks")
