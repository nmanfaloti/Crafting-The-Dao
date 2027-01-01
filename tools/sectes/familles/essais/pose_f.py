# pose les quatre familles sur une copie du monde : python pose_f.py <dossier> <port>
from essai import *
import shutil
SRC=P+'/run/backups/Builds des sectes avant les quatre familles'; X=dict(peng=7000,namgung=7700,yang=8400,taoistes=9100); L=sys.argv[3:] or list(X)
shutil.rmtree(D+'/world',ignore_errors=True); shutil.copytree(SRC,D+'/world',ignore=shutil.ignore_patterns('session.lock'))
for n in L: shutil.rmtree(D+f'/world/datapacks/{n}_v1',ignore_errors=True); shutil.copytree(S+f'/fam/{n}_v1',D+f'/world/datapacks/{n}_v1',ignore=shutil.ignore_patterns('plan.npz','infos.json'))
s=Srv()
for n in L:
    t0=time.time(); s.cmd(f'execute positioned {X[n]}.5 -60 0.5 run function {n}_v1:poser')
    while time.time()-t0<200:
        time.sleep(2); k=len(s.lines); s.cmd(f'execute if entity @e[type=marker,tag={n}_v1]'); time.sleep(1)
        if time.time()-t0>10 and 'Test failed' in ''.join(s.lines[k:]): break
    s.cmd('kill @e[type=item]'); print(n,'posé en',round(time.time()-t0),'s',flush=True)
print([l.strip()[:260] for l in s.lines if ('_v1' in l and ('rror' in l or 'ail' in l)) or '/ERROR' in l][:14])
time.sleep(1); s.cmd('save-all flush'); time.sleep(4); s.stop()
