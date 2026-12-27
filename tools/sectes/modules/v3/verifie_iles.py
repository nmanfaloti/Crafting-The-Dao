import sys,struct,re,numpy as np
from collections import deque
N=736
def go(nom):
    f=open(f'/tmp/k/{nom}.bin','rb').read(); p=4; n=struct.unpack('>i',f[:4])[0]; pal=[]
    for _ in range(n): l=struct.unpack('>H',f[p:p+2])[0]; pal.append(f[p+2:p+2+l].decode()); p+=2+l
    a=np.frombuffer(f,np.dtype([('h','>i2'),('w','u1')]),N*N,p); p+=3*N*N
    b=np.frombuffer(f,np.dtype([('k','>i4'),('b','>u2')]),-1,p); k=b['k'].astype(np.int64)
    Y=320; S=np.arange(-64,Y-64)[:,None]<=a['h'].astype(int)[None,:]
    S=S.copy(); W=a['w']>0
    soft=re.compile(r'air$|_door|gate|carpet|petals|short_grass|tall_grass|fern|orchid|bluet|dandelion|poppy|tulip|torch|button|sign|banner|rail$|vine|water|lichen|ladder|flower|lever|pressure|lantern\[hanging=true|chain|wheat|carrots|potatoes|beetroots|sapling|snow$|candle')
    ps=np.array([not soft.search(q.split('[')[0]) and not 'hanging=true' in q for q in pal])
    names=np.array(pal,dtype=object); S[k//(N*N),k%(N*N)]=ps[b['b']]
    S=S.reshape(Y,N,N); # index z?,x? : col = key%(N*N)
    plots=[l.strip().split(';')[1:] for l in open(f'{nom}.txt',errors='replace') if l.startswith('PLOT')]
    free=~S; stand=np.zeros_like(S); stand[1:-2]=S[:-3]&free[1:-2]&free[2:-1]
    green=re.compile('grass_block|moss_block|podzol|leaves|azalea')
    gs=np.array([bool(green.search(q)) for q in pal]); G=np.zeros((Y,N*N),bool); h0=a['h'].astype(int)+64; G[h0,np.arange(N*N)]=True
    G[k//(N*N),k%(N*N)]=gs[b['b']]; G=G.reshape(Y,N,N); stand[1:]&=~G[:-1]
    seen=np.zeros_like(S)
    P=[(q[0],int(q[1]),*map(int,q[2:10]),q[10]) for q in plots]
    def cell(x,z): return divmod(COL(x,z),N)
    port=next(q for q in P if q[0]=='portail'); 
    # départ : devant le portail
    turn=port[5]; rot=[(0,-1),(1,0),(0,1),(-1,0)][turn]
    d=deque()
    for e in range(8,22):
        i,j=cell(port[2]+rot[0]*e,port[3]+rot[1]*e)
        ys=np.nonzero(stand[:,i,j])[0]; ys=[y for y in ys if abs(y-64-port[4])<5]
        if ys: seen[ys[0],i,j]=1; d.append((ys[0],i,j)); break
    while d:
        y,i,j=d.popleft()
        for di,dj in ((1,0),(-1,0),(0,1),(0,-1)):
            I,J=i+di,j+dj
            if not(0<=I<N and 0<=J<N): continue
            for h in (0,1,-1,-2,-3):
                if stand[y+h,I,J] and (h<=0 or free[y+2,i,j]):
                    if h<0 and not free[y+1,I,J]: break
                    if not seen[y+h,I,J]: seen[y+h,I,J]=1; d.append((y+h,I,J))
                    break

    I=[tuple(map(int,l.split(';')[1:])) for l in open(f'{nom}.txt',errors='replace') if l.startswith('ILE')]
    out=[]
    for x,z,y,half in I:
        i,j=cell(x,z); r=half; s=seen[y+64-1:y+64+4,max(0,i-r):i+r+1,max(0,j-r):j+r+1]; out.append(int(s.sum()))
    print(nom,'cases atteintes par ile',out)
    # eau : une source ne doit toucher aucun vide, sauf une cascade
    V=np.zeros((Y+1,N*N),np.uint8); V[:Y]=np.where(np.arange(-64,Y-64)[:,None]<=a['h'].astype(int)[None,:],1,0); V[:Y][(np.arange(-64,Y-64)[:,None]<=62)&W[None,:]&(V[:Y]==0)]=9
    code=np.array([0 if q.split('[')[0].endswith('air') else 3 if 'level=8' in q or 'level=1]' in q and 'water' in q else 2 if q.startswith(('minecraft:water[','minecraft:water')) and 'cauldron' not in q else 1 for q in pal],np.uint8); V[k//(N*N),k%(N*N)]=code[b['b']]; V=V.reshape(Y+1,N,N)
    src=V[1:-1,1:-1,1:-1]==2; bad=np.zeros_like(src)
    for q in (V[:-2,1:-1,1:-1],V[1:-1,2:,1:-1],V[1:-1,:-2,1:-1],V[1:-1,1:-1,2:],V[1:-1,1:-1,:-2]): bad|=src&(q==0)
    c=np.argwhere(bad)
    for p in c[:0 if len(sys.argv)<4 else 99]:
        yy,xx,zz=p+1; near=[pal[b['b'][t]] for t in np.flatnonzero(k==(yy)*N*N+xx*N+zz)]
        print(xx,yy-64,zz,near,[q[0] for q in P if q[6]<=xx<=q[7] and q[8]<=zz<=q[9]],'vide',[d for d,g in (('bas',V[yy-1,xx,zz]),('x+',V[yy,xx+1,zz]),('x-',V[yy,xx-1,zz]),('z+',V[yy,xx,zz+1]),('z-',V[yy,xx,zz-1])) if g==0])
    print(nom,'sources',int(src.sum()),'qui fuient',len(c),[(int(p[1])+1,int(p[0])-63,int(p[2])+1) for p in c[:6]])
COL=lambda x,z:x*N+z
for n in sys.argv[2:3]: go(n)
