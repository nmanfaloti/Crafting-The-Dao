# compare_f.py <monde> <secte> : le monde posé contre le plan
import sys,json; from collections import Counter
from compare_mondes import nbt; import zlib,numpy as np
n_=sys.argv[2]; I=json.load(open(f'fam/{n_}_v1/infos.json',encoding='utf8')); P=I['palette']; A=np.load(f'fam/{n_}_v1/plan.npz')['A']; X=dict(peng=7000,namgung=7700,yang=8400,taoistes=9100)[n_]
ox,oy,oz=X+I['ox'],-61,I['oz']; names=[(('' if ':' in p[0] else 'minecraft:')+p[0],p[1]) if p else None for p in P]; diff=Counter(); ex={}; tot=hors=0
for r,rz in [(a,b) for a in range(ox>>9,((ox+A.shape[0])>>9)+1) for b in range(oz>>9,((oz+A.shape[2])>>9)+1)]:
    b=open(sys.argv[1]+f'/region/r.{r}.{rz}.mca','rb').read()
    for i in range(1024):
        o=int.from_bytes(b[i*4:i*4+3],'big')*4096
        if not o: continue
        X0,Z0=(r*32+i%32)*16,(rz*32+i//32)*16
        if X0+15<ox or X0>=ox+A.shape[0] or Z0+15<oz or Z0>=oz+A.shape[2]: continue
        n=int.from_bytes(b[o:o+4],'big'); c=nbt(zlib.decompress(b[o+5:o+4+n])); assert (c['xPos']*16,c['zPos']*16)==(X0,Z0)
        for s in c['sections']:
            bs=s.get('block_states'); y0=s['Y']*16
            if not bs or y0+15<oy or y0>oy+A.shape[1]-1: continue
            pal=[(p['Name'],p.get('Properties',{})) for p in bs['palette']]
            if 'data' in bs: w=max(4,(len(pal)-1).bit_length()); k=64//w; d=np.array(bs['data'],dtype=np.uint64); arr=((d[:,None]>>(np.arange(k,dtype=np.uint64)*np.uint64(w)))&np.uint64((1<<w)-1)).reshape(-1)[:4096].astype(int)
            else: arr=np.zeros(4096,int)
            arr=arr.reshape(16,16,16); xs=np.arange(X0,X0+16)-ox; ys=np.arange(y0,y0+16)-oy; zs=np.arange(Z0,Z0+16)-oz
            mx,my,mz=[(v>=0)&(v<m) for v,m in zip((xs,ys,zs),A.shape)]; pl=A[np.ix_(xs[mx],ys[my],zs[mz])].astype(int); mo=arr[np.ix_(my,mz,mx)].transpose(2,0,1); tot+=int((pl>0).sum())
            for m_,q_ in enumerate(pal):
                if q_[0]=='minecraft:water': hors+=int(((pl==0)&(mo==m_)).sum())
            for q,nb in zip(*np.unique(pl*100000+mo,return_counts=True)):
                a,m=divmod(int(q),100000)
                if a and (names[a][0]!=pal[m][0] or any(str(v)!=pal[m][1].get(k_) for k_,v in names[a][1] if k_!='distance')):
                    key=(names[a][0].split(':')[1],pal[m][0].split(':')[1]); diff[key]+=int(nb); t=np.argwhere((pl==a)&(mo==m))[0]; ex[key]=(int(xs[mx][t[0]])-I['dx'],int(ys[my][t[1]]),int(zs[mz][t[2]])-I['dz'],names[a][1],pal[m][1])
print(n_,'blocs du plan',tot,'differents',sum(diff.values()),'eau hors du plan',hors)
for k,n in diff.most_common(9): print('  ',n,k,str(ex[k])[:230])
