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
    bad=[]
    for q in P:
        m=6 if min(q[7]-q[6],q[9]-q[8])>=24 else 4
        i0,j0=cell(q[6]+m,q[8]+m); i1,j1=cell(q[7]-m,q[9]-m)
        box=seen[max(0,q[4]+64):q[4]+64+12,min(i0,i1):max(i0,i1)+1,min(j0,j1):max(j0,j1)+1]
        if box.sum()<6: bad.append((q[0],q[1],q[2],q[3],q[4]))
    print(nom,'surface marchable',int(seen.sum()),'batiments',len(P),'non atteints',len(bad)); [print('  ',x) for x in bad]
ORDER=sys.argv[1]; COL=(lambda x,z:x*N+z) if ORDER=='x' else (lambda x,z:z*N+x)
for n in sys.argv[2:]: go(n)
