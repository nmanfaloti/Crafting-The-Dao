"""Secte Tang : forteresse ronde en puits, quatre terrasses qui descendent, une formation plus forte à chaque cercle.
Cent personnes y vivent : vie quotidienne en haut, études et entraînement, métiers secrets et anciens, puis le chef et les ancêtres.

    py -3.12 tang.py [dossier]     -> datapack « tang_v4 » (numpy suffit)

Nord = entrée. Portes : nord (cercle 1), sud (vers 2), est (vers 3), ouest (vers 4) : jamais en face.
Reprend les outils du Mont Hua (lib, kit, toits) et le volume rocheux, la lumière et les contrôles de Wudang.
"""
import math, random, sys, time
import numpy as np
from pathlib import Path

HERE = Path(__file__).parent
HUA, WUDANG = HERE.parent / "mont_hua", HERE.parent / "wudang"
sys.path[:0] = [str(HERE), str(HUA)]
import kit
from kit import Sub, lantern, lion, leaf, great_tree
from lib import World, OPP, is_full

random.seed(77)
X, Z0, Z1, TOP, Y0, CZ = 250, 0, 500, 222, -2, 250
w = kit.w = World(-X, Y0, Z0, X, TOP, Z1)
L = [86, 66, 46, 26]                                    # sol de chaque cercle, du haut vers le fond
MUR = [169, 120, 82, 44]                                  # rayon où chaque cercle s'arrête, contre la paroi du cercle au-dessus
NOM = "tang_v4"
gx, gz = np.meshgrid(np.arange(-X, X + 1), np.arange(Z0, Z1 + 1), indexing="ij")
RED, WALL, TRIM = "stripped_dark_oak_log", "packed_mud", "polished_blackstone_brick"
MOD = "ctdmod:"
_w = (WUDANG / "wudang.py").read_text(encoding="utf8")
exec(compile(_w[_w.index("WHITE = "):_w.index("BLANC = ")], "outils", "exec"))        # noise, fbm, smooth, rn, T, style...
TX, TZ = gx, gz - CZ
RR, TH = np.hypot(TX, TZ), np.degrees(np.arctan2(TX, -TZ)) % 360                      # rayon et angle (0 = nord, 90 = est)
D = style([("mangrove", "dark_oak"), ("deepslate_tiles", "deepslate_tiles"), ('"calcite"', "WALL")])
N4 = ((-1, 0), (1, 0), (0, -1), (0, 1))
def part(n, clock=time.time): t0 = clock(); exec(compile((HERE / n).read_text(encoding="utf8"), n, "exec"), globals()); print(n, round(clock() - t0, 1), "s")


for _p in ("terrain.py", "anneaux.py", "terrasses.py", "quartiers_sol.py", "entree.py", "centre.py", "vie.py", "arene.py", "nature.py", "ile.py", "fin.py"): part(_p)
if __name__ == "__main__": exporte(sys.argv[1] if len(sys.argv) > 1 else HERE / "datapack")
