import subprocess,sys,os,threading,time,re,glob
ICI=os.path.dirname(os.path.abspath(__file__)); S=os.environ['SECTE_ESSAIS'].replace('\\','/'); P=os.path.abspath(ICI+'/../../../..')
name,port=sys.argv[1],sys.argv[2]; D=os.path.join(S,name); os.makedirs(D,exist_ok=True)
open(D+'/server.properties','w').write(f'level-seed=4242\nonline-mode=false\nserver-ip=127.0.0.1\nserver-port={port}\nspawn-protection=0\nmax-tick-time=-1\nspawn-monsters=false\nspawn-animals=false\n')
J=glob.glob(os.path.expanduser('~/.gradle/jdks/eclipse*.2/bin/java.exe'))[0]
mods=';'.join('ctdmod%%'+P+x for x in [r'\build\classes\java\main',r'\build\resources\main'])
T=time.time()
def log(*a): print(f'[{name} {time.time()-T:.0f}s]',*a,flush=True)
class Srv:
    def __init__(s):
        s.lines=[]; s.p=subprocess.Popen([J,'-Xmx4g','-Dfml.modFolders='+mods,'-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','@'+P+r'\build\moddev\serverRunVmArgs.txt','@'+S+'/cp.txt','net.neoforged.devlaunch.Main','@'+P+r'\build\moddev\serverRunProgramArgs.txt'],cwd=D,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,encoding='utf-8',errors='replace')
        threading.Thread(target=s.read,daemon=True).start(); s.wait(r'Done \(',240)
    def read(s):
        for l in s.p.stdout:
            s.lines.append(l)
            if re.search(r'/ERROR|/FATAL|Exception|secte|terrain|Jour |EULA|overloaded',l): log(l.strip()[:230])
    def wait(s,rx,t):
        e=time.time()+t
        while time.time()<e:
            if any(re.search(rx,l) for l in s.lines): return True
            if s.p.poll() is not None: log('MORT',''.join(s.lines[-15:])); sys.exit(1)
            time.sleep(.2)
        log('DELAI',rx); return False
    def cmd(s,c): log('>',c); s.p.stdin.write(c+'\n'); s.p.stdin.flush()
    def stop(s): s.cmd('stop'); s.p.wait(120)
    def etat(s):
        n=len(s.lines); s.cmd('ctd secte etat'); time.sleep(1.5); return ''.join(s.lines[n:])
