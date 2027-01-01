# photo.py <dossier monde> <fichier vues> : ouvre un jeu caché et prend les vues ; coordonnées du plan (x, y, z) converties
import subprocess,sys,os,glob,shutil,time
ICI=os.path.dirname(os.path.abspath(__file__)); S=os.environ['SECTE_ESSAIS'].replace('\\','/'); P=os.path.abspath(ICI+'/../../../..'); D=S+'/jeu_f'; MOD=sys.argv[3] if len(sys.argv)>3 else P+r'\build'
os.makedirs(D+'/saves',exist_ok=True); shutil.rmtree(D+'/saves/w',ignore_errors=True); shutil.copytree(sys.argv[1],D+'/saves/w',ignore=shutil.ignore_patterns('session.lock','arrivee'))
shutil.rmtree(D+'/screenshots',ignore_errors=True)
o=open(P+'/run/options.txt',encoding='utf8').read().splitlines(); f=dict(l.split(':',1) for l in o if ':' in l); f.update(renderDistance='28',simulationDistance='12',soundCategory_master='0.0',fullscreen='false',overrideWidth='1280',overrideHeight='760',maxFps='120',pauseOnLostFocus='false',fov='0.0',guiScale='2',gamma='0.5',tutorialStep='none',onboardAccessibility='false')
open(D+'/options.txt','w',encoding='utf8').write('\n'.join(k+':'+v for k,v in f.items()))
out=[]
for l in open(sys.argv[2],encoding='utf8'):
    if l.strip() and l[0]!='#': n,x,y,z,a,b=l.split(); out.append(l.strip())
open(D+'/shots.txt','w').write('\n'.join(out))
J=glob.glob(os.path.expanduser('~/.gradle/jdks/eclipse*.2/bin/java.exe'))[0]
args=open(P+r'\build\moddev\clientRunProgramArgs.txt',encoding='utf8').read().split('# User')[0]; open(D+'/args.txt','w').write(args+'\n--quickPlaySingleplayer\nw\n--width\n1280\n--height\n760\n')
t=time.time(); p=subprocess.Popen([J,'-Xmx5g','-Dfml.earlyWindowControl=false','-Dfml.modFolders=ctdmod%%'+MOD+r'\classes\java\main;ctdmod%%'+MOD+r'\resources\main;ctdcam%%'+S+r'\cam\out','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','@'+P+r'\build\moddev\clientRunVmArgs.txt','@'+S+'/cpc.txt','net.neoforged.devlaunch.Main','@'+D+'/args.txt'],cwd=D,stdout=open(D+'/sortie.log','w',encoding='utf8'),stderr=subprocess.STDOUT)
try: p.wait(520)
except subprocess.TimeoutExpired: p.kill(); print('trop long')
print('fin',round(time.time()-t),'s',sorted(os.listdir(D+'/screenshots')) if os.path.exists(D+'/screenshots') else 'aucune photo')
