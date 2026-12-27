"""Vue de dessus, ombrée : python plan_java.py A B C -> plan_X.png"""
import sys, struct, numpy as np
from PIL import Image
N=736
C=[('water',(60,100,180)),('grass',(110,160,75)),('fern',(90,150,65)),('leaves',(235,170,205)),('red_',(190,40,40)),('cyan',(40,160,170)),('white',(235,235,235)),('calcite',(235,235,235)),('quartz',(235,235,235)),('deepslate',(62,62,70)),('blackstone',(50,45,55)),('prismarine',(50,95,85)),('dirt_path',(165,135,80)),('coarse_dirt',(120,85,55)),('packed_mud',(145,110,80)),('dirt',(130,95,65)),('gravel',(140,135,130)),('smooth_stone',(200,200,200)),('polished_andesite',(170,172,172)),('mossy',(115,125,100)),('stone_brick',(150,150,150)),('andesite',(140,140,140)),('cobble',(130,130,130)),('stone',(135,135,135)),('oak',(180,145,85)),('spruce',(115,85,50)),('birch',(200,180,125)),('mangrove',(120,45,45)),('wheat',(210,190,70)),('hay',(205,170,40)),('carrots',(80,160,40)),('potato',(80,160,40)),('beet',(100,140,50)),('farmland',(95,65,40)),('sand',(215,205,160)),('lantern',(255,200,90))]
def go(nom):
    f=open(f'/tmp/k/{nom}.bin','rb').read(); p=4; n=struct.unpack('>i',f[:4])[0]; pal=[]
    for _ in range(n): l=struct.unpack('>H',f[p:p+2])[0]; pal.append(f[p+2:p+2+l].decode()); p+=2+l
    a=np.frombuffer(f,np.dtype([('h','>i2'),('w','u1')]),N*N,p); p+=3*N*N; H=a['h'].astype(int); W=a['w']>0
    b=np.frombuffer(f,np.dtype([('k','>i4'),('b','>u2')]),-1,p); k=b['k'].astype(np.int64); col=k%(N*N); y=k//(N*N)-64; air=np.array(['minecraft:air'==q for q in pal])[b['b']]
    rgb=np.array([next((c for m,c in C if m in q.split('[')[0]),(150,120,110)) for q in pal],float)
    im=np.where(W[:,None],(60,100,180),(116,165,80)).astype(float); top=np.where(W,62,H)
    s=~air; o=np.lexsort((y[s],col[s])); c=col[s][o]; last=np.r_[c[1:]!=c[:-1],True]; c=c[last]; top[c]=y[s][o][last]; im[c]=rgb[b['b'][s][o][last]]
    top=top.reshape(N,N); im=im.reshape(N,N,3); g=np.gradient(top.astype(float)); l=np.clip(1-.10*(g[0]+g[1]),.45,1.45)
    sh=np.zeros((N,N),bool)
    for d in range(1,14): t=np.roll(np.roll(top,d,0),d,1); sh|=t>top+d*1.2
    im=np.clip(im*l[...,None]*np.where(sh,.62,1)[...,None],0,255).astype(np.uint8)
    m=np.abs(top-top[5,5])>0; Image.fromarray(im[20:716,20:716].transpose(1,0,2)).resize((1392,1392),0).save(f'plan_{nom}.png')
for n in sys.argv[1:]: go(n)
