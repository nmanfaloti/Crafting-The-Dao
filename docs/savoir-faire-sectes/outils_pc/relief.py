import sys; sys.path.insert(0, sys.argv[2])
from pathlib import Path
from compare import nbt
import zlib, struct, pickle
from multiprocessing import Pool
def one(f):
    b=Path(f).read_bytes(); out=[]
    for i in range(1024):
        o=int.from_bytes(b[4*i:4*i+3],"big")*4096
        if not o: continue
        n=int.from_bytes(b[o:o+4],"big")
        if b[o+4]!=2: continue
        c=nbt(zlib.decompress(b[o+5:o+4+n])); hm=c.get("Heightmaps",{})
        def un(k):
            a=hm.get(k); return [(a[j//7]>>(9*(j%7))&511)-65 for j in range(256)] if a else None
        out.append((c["xPos"],c["zPos"],un("OCEAN_FLOOR"),un("MOTION_BLOCKING_NO_LEAVES"),c.get("Status")))
    return out
if __name__=="__main__":
    with Pool(4) as p: r=[x for l in p.map(one,[str(f) for f in Path(sys.argv[1]).glob("*.mca")]) for x in l]
    pickle.dump(r,open(sys.argv[3],"wb")); print(len(r),"chunks",sum(x[2] is None for x in r),"sans carte")
