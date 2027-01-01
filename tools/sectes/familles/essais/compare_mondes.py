# compare les deux mondes : memoire de la secte et blocs reellement poses
import gzip,struct,zlib,os,sys
def nbt(b):
    p=0
    def rd(f,n):
        nonlocal p; v=struct.unpack_from('>'+f,b,p); p+=n; return v[0]
    def st():
        nonlocal p; n=rd('H',2); v=b[p:p+n].decode('utf-8','replace'); p+=n; return v
    def val(t):
        nonlocal p
        if t==1: return rd('b',1)
        if t==2: return rd('h',2)
        if t==3: return rd('i',4)
        if t==4: return rd('q',8)
        if t==5: return rd('f',4)
        if t==6: return rd('d',8)
        if t in(7,11,12):
            n=rd('i',4); k,f={7:(1,'b'),11:(4,'i'),12:(8,'Q')}[t]; v=struct.unpack_from(f'>{n}{f}',b,p); p+=n*k; return v
        if t==8: return st()
        if t==9: k=rd('b',1); n=rd('i',4); return [val(k) for _ in range(n)]
        d={}
        while (k:=rd('b',1)): n=st(); d[n]=val(k)
        return d
    rd('b',1); st(); return val(10)
def sect(d): return nbt(gzip.open(d+'/world/data/ctdmod_sect.dat').read())['data']
def world(d):
    out={}
    R=d+'/world/region'
    for f in os.listdir(R):
        b=open(R+'/'+f,'rb').read()
        if not b: continue
        for i in range(1024):
            o=int.from_bytes(b[i*4:i*4+3],'big')*4096
            if o:
                n=int.from_bytes(b[o:o+4],'big'); c=nbt(zlib.decompress(b[o+5:o+4+n])); 
                if c['Status']=='minecraft:full': out[c['xPos'],c['zPos']]=c
    return out
def blocks(c):
    out={}
    for s in c['sections']:
        bs=s.get('block_states')
        if not bs: continue
        pal=[x['Name']+str(sorted(x.get('Properties',{}).items())) for x in bs['palette']]
        if 'data' not in bs: out[s['Y']]=[pal[0]]*4096; continue
        w=max(4,(len(pal)-1).bit_length()); k=64//w; m=(1<<w)-1
        out[s['Y']]=[pal[l>>(j*w)&m] for l in bs['data'] for j in range(k)][:4096]
    return out
if __name__=='__main__':
    a,b=sys.argv[1:3]; A,B=sect(a),sect(b)
    for k in ('phase','done','digest','finished','declines','origin'): print(k,A.get(k),B.get(k))
    oa={k:A['originalsNames'][v] for k,v in zip(A['keys'],A['originals'])}; ob={k:B['originalsNames'][v] for k,v in zip(B['keys'],B['originals'])}
    print('originaux',len(oa),len(ob),'cles differentes',len(oa.keys()^ob.keys()),'valeurs differentes',sum(oa[k]!=ob[k] for k in oa.keys()&ob.keys()))
    print('taille',[os.path.getsize(d+'/world/data/ctdmod_sect.dat') for d in (a,b)])
    wa,wb=world(a),world(b); from collections import Counter; c=Counter(); t=0
    for p in wa.keys()&wb.keys():
        x,y=blocks(wa[p]),blocks(wb[p])
        for s in x.keys()&y.keys():
            if x[s]!=y[s]:
                for u,v in zip(x[s],y[s]):
                    if u!=v: c[u[:60],v[:60]]+=1; t+=1
    print('morceaux',len(wa),len(wb),'blocs differents',t); [print(n,k) for k,n in c.most_common(12)]
