import runpy,sys
src=open('sang.py',encoding='utf8').read().replace('("relief.py", "batis.py", "arbre.py", "lieux.py", "nature.py", "fin.py")','("relief.py",)').split('if __name__')[0]
g={'__file__':__file__.replace('essai_relief','sang'),'__name__':'x'}; exec(compile(src,'sang','exec'),g)
import numpy as np, struct, zlib
H=g['H'];X=g['X'];im=np.zeros((H.shape[1],H.shape[0],3),float); h=H.T.astype(float); im[:]=(150,80,60); im*=(.45+h[...,None]/110)
sh=np.clip(1+(np.roll(h,1,1)-h)*-.08,.6,1.4); im*=sh[...,None]; im[g['EAU'].T]=(210,20,40); im[g['ROUTE'].T]=(235,215,170)
for b in g['BATIS']: im[b['z']-b['hz']:b['z']+b['hz']+1,b['x']+X-b['hx']:b['x']+X+b['hx']+1]=(40,20,90)
for p in g['PLACES'].values(): im[p[2]-2:p[2]+3,p[0]+X-2:p[0]+X+3]=(255,255,0)
im=np.clip(im,0,255).astype(np.uint8).repeat(2,0).repeat(2,1); raw=b''.join(b'\0'+r.tobytes() for r in im); ch=lambda t,d:struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
open(sys.argv[1],'wb').write(b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',im.shape[1],im.shape[0],8,2,0,0,0))+ch(b'IDAT',zlib.compress(raw,6))+ch(b'IEND',b''))
