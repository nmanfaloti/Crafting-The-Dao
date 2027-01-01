# quatre maisons blanches seules, sous quatre angles : écrit ms0.png à ms3.png dans le dossier courant
import sys; from pathlib import Path; sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import maquette,pieces as P,numpy as np,base64
if __name__=='__main__':
    q=maquette.Maquette(130,60,70,3); q.v[:,:10]=maquette.m('herbe')
    for x,l,p,n,f in ((20,27,15,2,'s'),(55,17,13,2,'s'),(83,23,15,2,'n'),(110,17,13,1,'s')): P.blanche(q,x,35,l,p,10,n,face=f)
    st=maquette.Studio(q.v,'.','ms',("#7fb0dc","#e9f2f8","#8fa9bf"))
    for i,c in enumerate((((-14,26,62),(20,17,35),55),((66,24,4),(38,16,35),75),((120,26,66),(95,16,35),65),((-12,18,35),(6,18,35),75))): im,_=st.vue(900,560,c); open(f'ms{i}.png','wb').write(base64.b64decode(maquette.png(im).split(',',1)[1]))
    st.pool.close()
