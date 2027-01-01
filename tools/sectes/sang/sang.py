"""Secte du Sang : un canyon, blessure laissée par une faux géante ; au milieu de la rivière, un arbre-veine porte le palais-coeur du chef.

    py -3.12 sang.py [dossier]     -> datapack « sang_v2 » (numpy suffit)

Ouest = entrée par la rivière, est = l'artère tranchée. Au sud, un ancêtre géant entaille le coeur avec sa faux. Rive nord : la chair (vivre, soigner). Rive sud : l'os (forger, combattre, enfermer).
Reprend les outils du Mont Hua (lib, kit, toits), et la lumière et les contrôles de Wudang.
"""
import heapq, math, random, sys, time
import numpy as np
from pathlib import Path

HERE = Path(__file__).parent
HUA, WUDANG = HERE.parent / "mont_hua", HERE.parent / "wudang"
sys.path[:0] = [str(HERE), str(HUA)]
import kit
from kit import Sub, leaf
from lib import World, OPP, is_full

random.seed(77)
X, Z0, Z1, TOP, Y0 = 350, 0, 500, 222, -2
w = kit.w = World(-X, Y0, Z0, X, TOP, Z1)
NOM = "sang_v2"
gx, gz = np.meshgrid(np.arange(-X, X + 1), np.arange(Z0, Z1 + 1), indexing="ij")
RED, WALL, TRIM, MOD = "stripped_mangrove_log", "calcite", "nether_brick", "ctdmod:"
_w = (WUDANG / "wudang.py").read_text(encoding="utf8")
exec(compile(_w[_w.index("WHITE = "):_w.index("BLANC = ")], "outils", "exec"))        # noise, fbm, smooth, rn, T, style...
def FULL(t): return "mangrove_planks" if t == "mangrove" else "smooth_quartz" if t == "smooth_quartz" else t + "s"
_swap = [('fam if fam == "polished_deepslate" else FULL(fam)', "FULL(fam)"), ("warped", "crimson"), ("dark_oak", "mangrove"), ("polished_blackstone_brick", "nether_brick"), ('"polished_blackstone"', '"nether_bricks"'), ("polished_deepslate", "mangrove"), ("deepslate_tiles", "red_nether_bricks"), ("deepslate_brick", "red_nether_brick"), ("deepslate_tile", "mangrove"), ('"calcite"', "WALL")]
D = style(_swap); DOS = style(_swap, TRIM="smooth_quartz"); DCH = style(_swap, TRIM="red_nether_brick")      # toits simples, bordés d'os, bordés de rouge
N4 = ((-1, 0), (1, 0), (0, -1), (0, 1))
def part(n, clock=time.time): t0 = clock(); exec(compile((HERE / n).read_text(encoding="utf8"), n, "exec"), globals()); print(n, round(clock() - t0, 1), "s", flush=True)


for _p in ("relief.py", "batis.py", "arbre.py", "lieux.py", "nature.py", "vivant.py", "fin.py"): part(_p)
if __name__ == "__main__": exporte(sys.argv[1] if len(sys.argv) > 1 else HERE / "datapack")
