# maillage du résultat du moteur : python vue_bin.py A  -> iles/m_A
import re, struct, sys, numpy as np, mesh
from lib import World
N=736; nom=sys.argv[1]; f=open(f'/tmp/k/{nom}.bin','rb').read(); p=4; n=struct.unpack('>i',f[:4])[0]; pal=[]
for _ in range(n): l=struct.unpack('>H',f[p:p+2])[0]; pal.append(f[p+2:p+2+l].decode()); p+=2+l
a=np.frombuffer(f,np.dtype([('h','>i2'),('w','u1')]),N*N,p); p+=3*N*N; H=a['h'].reshape(N,N).astype(int); W=a['w'].reshape(N,N)>0
b=np.frombuffer(f,np.dtype([('k','>i4'),('b','>u2')]),-1,p); k=b['k'].astype(np.int64); y=k//(N*N)-64; x=k%(N*N)//N; z=k%N
isl=y>np.percentile(y,99.5)-1
X0,X1,Z0,Z1=map(int,sys.argv[2:6]); LO=max(-64,int(H[X0:X1,Z0:Z1].min())-3); top=int(y[(x>=X0)&(x<X1)&(z>=Z0)&(z<Z1)].max())+3
w=World(0,0,0,X1-X0-1,top-LO,Z1-Z0-1); HH=H[X0:X1,Z0:Z1]-LO; ys=np.arange(w.a.shape[1])[None,:,None]
w.a[:]=np.where(ys<HH[:,None,:],w.id('stone'),0); i,j=np.indices(HH.shape); w.a[i,HH,j]=np.where(W[X0:X1,Z0:Z1],w.id('gravel'),w.id('grass_block',(('snowy','false'),)))
m=(ys>HH[:,None,:])&(ys<=62-LO)&W[X0:X1,None,Z0:Z1]; w.a[np.broadcast_to(m,w.a.shape)]=w.id('water',(('level','0'),))
ids=[]
for s in pal:
    q=re.match(r'([a-z0-9_:]+)(?:\[(.*)\])?',s); nm=q[1].replace('minecraft:',''); pr=[tuple(e.split('=')) for e in (q[2] or '').split(',') if e]
    if nm=='lantern': pr.append(('waterlogged','false'))
    if nm=='water' and not pr: pr=[('level','0')]
    ids.append(0 if nm=='air' else w.id(nm,tuple(pr)))
m=(x>=X0)&(x<X1)&(z>=Z0)&(z<Z1)&(y>=LO); w.a[x[m]-X0,y[m]-LO,z[m]-Z0]=np.array(ids,np.uint16)[b['b'][m]]
w.connect(); w.o=(X0,LO,Z0); mesh.build(w,'iles/m_'+nom); print('bas',LO,'haut',top)
