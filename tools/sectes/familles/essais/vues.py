# vues : caméra (x,y,z) -> cible, en coordonnées de la maquette ; écrit les angles du jeu
import sys,math,json
n=sys.argv[1]; I=json.load(open(f'{sys.argv[2]}/{n}_v1/infos.json',encoding='utf8')); X=dict(peng=7000,namgung=7700,yang=8400,taoistes=9100)[n]
for l in sys.stdin:
    if not l.strip(): continue
    q=l.split(); nom=q[0]; a=list(map(float,q[1:4])); b=list(map(float,q[4:7])); dx,dy,dz=[v-u for u,v in zip(a,b)]
    yaw=math.degrees(math.atan2(-dx,dz)); pitch=-math.degrees(math.atan2(dy,math.hypot(dx,dz)))
    print(f"{n}_{nom} {a[0]+I['dx']+I['ox']+X+.5:.1f} {a[1]-61:.1f} {a[2]+I['dz']+I['oz']+.5:.1f} {yaw:.1f} {pitch:.1f}")
