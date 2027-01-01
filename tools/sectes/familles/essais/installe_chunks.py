"""Remplace, dans le vrai monde, les seuls chunks de Namgung par ceux du monde d'essai (SECTE_ESSAIS)."""
import os,sys,shutil,subprocess,filecmp
R=os.path.abspath(__file__+'/../../../../../run').replace(os.sep,'/')+'/'; W=R+'saves/Builds des sectes'; B=R+'backups/Builds des sectes avant Namgung v3'; N=os.environ['SECTE_ESSAIS']+'/posef/world'
assert 'Minecraft' not in subprocess.run(['powershell','-c','Get-Process java,javaw -EA 0 | % MainWindowTitle'],capture_output=True,text=True).stdout,'jeu ouvert'
assert not os.path.exists(B),'sauvegarde déjà là'; shutil.copytree(W,B)
def pareil(a,b): c=filecmp.dircmp(a,b); return not(c.left_only or c.right_only) and filecmp.cmpfiles(a,b,c.common_files,False)[1:]==([],[]) and all(pareil(a+'/'+d,b+'/'+d) for d in c.common_dirs)
assert pareil(W,B),'sauvegarde différente'; print('sauvegarde identique')
def lit(f):
    b=open(f,'rb').read() if os.path.exists(f) else b''
    if len(b)<8192: return {}
    o={}
    for i in range(1024):
        e=int.from_bytes(b[4*i:4*i+4],'big'); p,n=e>>8,e&255
        if p: l=int.from_bytes(b[p*4096:p*4096+4],'big'); o[i]=(b[p*4096:p*4096+4+l],b[4096+4*i:4100+4*i])
    return o
def ecrit(f,o):
    t,d,c,p=bytearray(4096),bytearray(4096),[],2
    for i,(x,h) in sorted(o.items()): n=-(-len(x)//4096); assert n<256; t[4*i:4*i+4]=(p<<8|n).to_bytes(4,'big'); d[4*i:4*i+4]=h; c.append(x.ljust(n*4096,b'\0')); p+=n
    open(f,'wb').write(bytes(t+d)+b''.join(c))
for d in ('region','entities','poi'):
    for r,rz in ((14,0),(15,0),(14,1),(15,1)):
        f=f'/{d}/r.{r}.{rz}.mca'; a,b=lit(W+f),lit(N+f); k=lambda i: 457<=r*32+i%32<=504 and rz*32+i//32<=36; u={i:x for i,x in a.items() if not k(i)}|{i:x for i,x in b.items() if k(i)}
        if u: ecrit(W+f,u); assert lit(W+f)==u
        print(f,'gardés',sum(not k(i) for i in u),'remplacés',sum(k(i) for i in u))
shutil.rmtree(W+'/datapacks/namgung_v1'); shutil.copytree(N+'/datapacks/namgung_v1',W+'/datapacks/namgung_v1'); print('installé')
