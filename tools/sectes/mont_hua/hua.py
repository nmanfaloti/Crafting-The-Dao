"""Secte du Mont Hua : une secte ruinée qui se relève en 4 étapes. Minecraft 1.21.1 + ctdmod.

    python hua.py                -> datapack/  (montagne, chantiers et fonctions)
    python hua.py --mesh=N       -> out/       (aperçu 3D de l'étape N, 0 = ruines)

Entrée au nord, on monte vers le sud : portail, terrasse basse, grande cour, terrasse haute, prunier du sommet.
"""
import json, math, random, shutil, sys
import numpy as np
from pathlib import Path
import kit
from kit import Sub, lantern, lion, leaf, pine, round_tree, great_tree, FULL
from lib import World, OPP, is_full

random.seed(37)
X, Z0, Z1, TOP = 124, -14, 262, 175
w = kit.w = World(-X, 0, Z0, X, TOP, Z1)
gx, gz = np.meshgrid(np.arange(-X, X + 1), np.arange(Z0, Z1 + 1), indexing="ij")
L1, L2, L3, LS, WG, EG = 8, 18, 32, 62, 24, 22      # terrasse basse, grande cour, terrasse haute, sommet, jardins ouest, métiers est
RED, WALL, TRIM = "stripped_mangrove_log", "calcite", "stone_brick"
HERE = Path(__file__).parent
part = lambda n: exec(compile((HERE / n).read_text(), n, "exec"), globals())
SX, SZ = X + 700, 700


def noise(seed, cell, x=gx, z=gz):
    r = np.random.default_rng(seed).random((1400 // cell + 4, 1400 // cell + 4))
    a, b = (x + 600) / cell, (z + 500) / cell
    i, j = a.astype(int), b.astype(int); u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (r[i, j] * (1 - u) + r[i + 1, j] * u) * (1 - v) + (r[i, j + 1] * (1 - u) + r[i + 1, j + 1] * u) * v


def fbm(seed, cell, x=gx, z=gz): return (noise(seed, cell, x, z) * 4 + noise(seed + 1, cell // 2, x, z) * 2 + noise(seed + 2, max(2, cell // 4), x, z)) / 7
def smooth(t): t = np.clip(t, 0, 1); return t * t * (3 - 2 * t)
def rect(x0, x1, z0, z1): return (gx >= x0) & (gx <= x1) & (gz >= z0) & (gz <= z1)
def blob(cx, cz, rx, rz, j=.35, seed=40): return ((gx - cx) / rx) ** 2 + ((gz - cz) / rz) ** 2 < 1 + j * 2 * (fbm(seed, 12) - .5)


pn, pf = fbm(70, 14), noise(73, 4)
rn = lambda u, v: float(pf[(u * 3 + v + 700) % 230, (v * 3 + u + 900) % 270])
IN = lambda x, z: -X <= x <= X and Z0 <= z <= Z1
T = lambda x, z: int(H[x + X, z - Z0])
shift = lambda a, dx, dz: np.roll(a, (dx, dz), (0, 1))
part("hua_montagne.py")
part("hua_toits.py")
part("hua_sols.py")
part("hua_etapes.py")
part("hua_plans.py")
part("hua_secte.py")
part("hua_fin.py")
