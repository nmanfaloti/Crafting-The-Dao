cd /tmp/modules
timeout 58 python3 -c "
import cProfile,pstats,sys,runpy
sys.argv=['moteur.py']+'$1'.split()
p=cProfile.Profile()
try: p.runcall(runpy.run_path,'moteur.py',run_name='__main__')
finally: pstats.Stats(p).sort_stats('tottime').print_stats(6)
"
