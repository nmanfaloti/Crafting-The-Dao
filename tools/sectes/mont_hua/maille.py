import pickle, sys, mesh
from lib import World
E, p, o = pickle.load(open("etats.pkl" if len(sys.argv[1]) == 1 else "vues.pkl", "rb"))[:3]; k = sys.argv[1]; E = E if isinstance(E, dict) else {str(i): e for i, e in enumerate(E)}; w = World(0, 0, 0, 1, 1, 1); w.o = o; w.palette = p; w.a = E[k]; mesh.build(w, f"out{k}")
