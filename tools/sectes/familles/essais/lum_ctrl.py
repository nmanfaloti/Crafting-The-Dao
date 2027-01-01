# au-dessus du plus haut bloc de chaque colonne, la lumière du ciel doit valoir 15 : compte les colonnes noires
import sys,zlib,numpy as np
from compare_mondes import nbt
bon=noir=sans=0
for r in (14,15):
    for rz in (0,1):
        b=open(sys.argv[1]+f'/region/r.{r}.{rz}.mca','rb').read()
        for i in range(0,1024,3):
            cx,cz=r*32+i%32,rz*32+i//32; o=int.from_bytes(b[4*i:4*i+3],'big')*4096
            if not o or not(461<=cx<=501 and cz<=35): continue
            l=int.from_bytes(b[o:o+4],'big'); c=nbt(zlib.decompress(b[o+5:o+4+l])); S={s['Y']:s for s in c['sections']}; h=np.array([int(v)&(2**64-1) for v in c['Heightmaps']['WORLD_SURFACE']],dtype=np.uint64)
            for x,z in ((3,3),(8,11),(13,5)):
                k=z*16+x; y=int((int(h[k//7])>>(9*(k%7)))&511)-64; s=S.get(y>>4); L=s and s.get('SkyLight')
                if L is None: sans+=1; continue
                j=(y&15)*256+z*16+x; v=(int(L[j//2])&255)>>(4*(j%2))&15; bon+=v>=14; noir+=v<14
print('colonnes éclairées',bon,'noires',noir,'sans donnée',sans)
