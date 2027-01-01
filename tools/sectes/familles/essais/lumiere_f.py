# refait la lumière de toute la zone : on la déclare fausse dans les chunks, puis un serveur les recharge et les sauvegarde
import sys,re,zlib,json
from essai import *
I=json.load(open(S+'/fam/namgung_v1/infos.json',encoding='utf8')); X0,X1,Z0,Z1=7376>>4,8031>>4,0,575>>4; n=0
for r in (14,15):
    for rz in (0,1):
        f=D+f'/world/region/r.{r}.{rz}.mca'; b=bytearray(open(f,'rb').read())
        for i in range(1024):
            cx,cz=r*32+i%32,rz*32+i//32; o=int.from_bytes(b[4*i:4*i+3],'big')*4096; k=b[4*i+3]
            if not o or not(X0-1<=cx<=X1+1 and cz<=Z1+1): continue
            l=int.from_bytes(b[o:o+4],'big'); d=zlib.decompress(bytes(b[o+5:o+4+l])); e=d.replace(b'\x01\x00\x09isLightOn\x01',b'\x01\x00\x09isLightOn\x00'); n+=e!=d; c=zlib.compress(e,6); assert len(c)+5<=k*4096,(cx,cz,'trop grand'); b[o:o+5+len(c)]=(len(c)+1).to_bytes(4,'big')+b'\x02'+c
        open(f,'wb').write(b)
print(n,'chunks à rallumer',flush=True); s=Srv(); t=time.time()
B=[(x,z) for x in range(X0,X1+1,8) for z in range(Z0,Z1+1,12)]
for x,z in B: s.cmd(f'forceload add {x*16} {z*16} {min(x+7,X1)*16} {min(z+11,Z1)*16}')
P=[(x*16,z*16) for x in range(X0,X1+1,3) for z in range(Z0,Z1+1,3)]
while time.time()-t<400:
    time.sleep(4); k=len(s.lines); s.cmd('scoreboard objectives add lum dummy'); [s.cmd(f'execute unless loaded {x} 0 {z} run say PASENCORE') for x,z in P[::3]]; s.cmd('say FINTEST'); u=time.time()
    while 'FINTEST' not in ''.join(s.lines[k:]) and time.time()-u<60: time.sleep(.5)
    if 'PASENCORE' not in ''.join(s.lines[k:]).replace('run say PASENCORE',''): break
print('chargé en',round(time.time()-t),'s',flush=True); time.sleep(15); s.cmd('save-all flush'); time.sleep(10); s.cmd('scoreboard objectives remove lum'); s.cmd('forceload remove all'); time.sleep(2); s.cmd('save-all flush'); time.sleep(8); s.stop()
m=0
for r in (14,15):
    for rz in (0,1):
        b=open(D+f'/world/region/r.{r}.{rz}.mca','rb').read()
        for i in range(1024):
            cx,cz=r*32+i%32,rz*32+i//32; o=int.from_bytes(b[4*i:4*i+3],'big')*4096
            if o and X0<=cx<=X1 and cz<=Z1: l=int.from_bytes(b[o:o+4],'big'); m+=b'isLightOn\x01' not in zlib.decompress(b[o+5:o+4+l])
print('chunks encore sombres',m)
