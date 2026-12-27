# vue iso d'une zone : python vue.py D80 x0 x1 z0 z1 sortie
import sys,numpy as np
from PIL import Image
a=sys.argv; nom=a[1]; x0,x1,z0,z1=map(int,a[2:6]); sys.argv=['c',nom,'0','0','0','0']; exec(open('/tmp/k/col.py').read().split('x=int(')[0])
src=open('/tmp/m3/plan_java.py').read(); C=eval(src[src.index('C=[')+2:src.index(')]\n')+2])
def rgb(q): return next((c for m_,c in C if m_ in q),(150,120,110))
air={i for i,q in enumerate(pal) if q.startswith('minecraft:air') or 'light[' in q}
W=(x1-x0+z1-z0)*4+40; im=np.zeros((900,W,3),np.uint8); im[:]=(150,185,225)
base=int(min(h[x*N+z] for x in range(x0,x1,3) for z in range(z0,z1,3)))-2
raw=open(f'/tmp/k/{nom}.bin','rb').read()
def blk(x,y,z):
    k=(y+64)*N*N+x*N+z
    if k in m: return None if m[k] in air else rgb(pal[m[k]].split('[')[0])
    return (110,160,75) if y==h[x*N+z] else (135,135,135) if y<h[x*N+z] else None
for x in range(x0,x1):
  for z in range(z0,z1):
    for y in range(base,base+60):
      c=blk(x,y,z)
      if c is None or (blk(x,y+1,z) is not None and x+1<x1 and z+1<z1 and blk(x+1,y,z) is not None and blk(x,y,z+1) is not None): continue
      sx=(x-x0-z+z0)*4+(z1-z0)*4+16; sy=860-(y-base)*5-((x1-x)+(z1-z))*2
      if 0<=sy<890 and 4<=sx<W-8:
        t=np.array(c); im[sy-2:sy+2,sx-4:sx+4]=np.minimum(255,t*1.1); im[sy+2:sy+7,sx-4:sx]=t*.72; im[sy+2:sy+7,sx:sx+4]=t*.88
Image.fromarray(im).save(a[6])
