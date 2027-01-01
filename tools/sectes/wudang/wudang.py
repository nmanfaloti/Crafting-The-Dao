"""Secte Wudang : grande secte construite (pas de croissance). Minecraft 1.21.1 + blocs ctdmod.

    py -3.12 wudang.py [dossier]     -> datapack « wudang_v2 » (numpy suffit)

Entrée au nord, on monte vers le sud : arche, lac Taiji, montée aux murs rouges, portail, cour des stèles,
grande cour, grand hall, jardins, ancêtres, temple de la falaise (et sa grotte cachée), Sommet d'Or.
Reprend la boîte à outils du Mont Hua (lib, kit, toits, sols) en changeant ses couleurs.
"""
import math, random, sys
import numpy as np
from pathlib import Path

HERE = Path(__file__).parent
HUA = HERE.parent / "mont_hua"
sys.path[:0] = [str(HERE), str(HUA)]
import kit
from kit import Sub, lantern, lion, leaf, pine, cypress, great_tree
from lib import World, OPP, is_full

random.seed(49)
X, Z0, Z1, TOP, Y0 = 130, 0, 446, 172, -2
w = kit.w = World(-X, Y0, Z0, X, TOP, Z1)
gx, gz = np.meshgrid(np.arange(-X, X + 1), np.arange(Z0, Z1 + 1), indexing="ij")
L1, L2, L3, LS, WG, EG, GO = 22, 32, 46, 106, 38, 26, 14    # cour des stèles, grande cour, ancêtres, Sommet d'Or, étude à l'ouest, armes à l'est, gorge
LAC, R = 70, 33
RED, WALL, TRIM = "stripped_mangrove_log", "red_terracotta", "polished_blackstone_brick"
MOD = "ctdmod:"
WHITE = [False]
SL, ST = dict(type="bottom", waterlogged="false"), dict(type="top", waterlogged="false")


def FULL(t): return "smooth_quartz" if t == "smooth_quartz" else t if t.endswith(("copper", "prismarine", "mosaic")) else t + "s"


def noise(seed, cell, x=gx, z=gz):
    r = np.random.default_rng(seed).random((1400 // cell + 4, 1400 // cell + 4))
    a, b = (x + 600) / cell, (z + 500) / cell
    i, j = a.astype(int), b.astype(int); u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (r[i, j] * (1 - u) + r[i + 1, j] * u) * (1 - v) + (r[i, j + 1] * (1 - u) + r[i + 1, j + 1] * u) * v


def fbm(seed, cell, x=gx, z=gz): return (noise(seed, cell, x, z) * 4 + noise(seed + 1, cell // 2, x, z) * 2 + noise(seed + 2, max(2, cell // 4), x, z)) / 7
def smooth(t): t = np.clip(t, 0, 1); return t * t * (3 - 2 * t)
def rect(x0, x1, z0, z1): return (gx >= x0) & (gx <= x1) & (gz >= z0) & (gz <= z1)


pf = noise(73, 4)
rn = lambda u, v: float(pf[(u * 3 + v + 700) % 230, (v * 3 + u + 900) % 270])
IN = lambda x, z: -X <= x <= X and Z0 <= z <= Z1
T = lambda x, z: int(H[x + X, z - Z0])
shift = lambda a, dx, dz: np.roll(a, (dx, dz), (0, 1))


def style(swap, **values):
    """Les toits, murs et étages du Mont Hua, avec d'autres blocs."""
    toits = (HUA / "hua_toits.py").read_text(encoding="utf8")
    plans = (HUA / "hua_plans.py").read_text(encoding="utf8").split("# ------")[0]
    toits = toits.replace("if white else", "if WHITE[0] else")
    a, b = toits.index("def brackets"), toits.index("def sym")
    toits = toits[:a] + toits[a:b].replace("dark_oak", "warped") + toits[b:]          # consoles peintes en bleu-vert, comme là-bas
    for old, new in swap: toits = toits.replace(old, new); plans = plans.replace(old, new)
    ns = {**globals(), **values}
    exec(compile(toits + "\n" + plans, "toits", "exec"), ns)
    ns.update(values)
    return type("Style", (), {k: staticmethod(v) if callable(v) else v for k, v in ns.items() if not k.startswith("__")})


BLANC = [('"polished_diorite", "diorite"', '"smooth_quartz", "quartz_bricks"')]
W = style(BLANC + [("deepslate_tiles", "dark_prismarine"), ("polished_deepslate", "waxed_weathered_cut_copper"), ("deepslate_brick", "dark_prismarine"), ("deepslate_tile", "waxed_oxidized_cut_copper"), ('"calcite"', "WALL")])
B = style(BLANC + [("deepslate_tiles", "waxed_cut_copper"), ("polished_blackstone_bricks", "waxed_exposed_cut_copper"), ("polished_deepslate", "waxed_exposed_cut_copper"), ("deepslate_brick", "waxed_exposed_cut_copper"), ("deepslate_tile", "waxed_cut_copper"),
                   ('"calcite"', "WALL"), ("mangrove", "spruce"), ("warped", "dark_oak")], RED="stripped_dark_oak_log", WALL="waxed_exposed_chiseled_copper", TRIM="waxed_exposed_cut_copper")


def part(n): exec(compile((HERE / n).read_text(encoding="utf8"), n, "exec"), globals())


part("terrain.py")
part("sols.py")
part("batiments.py")
part("jardins.py")
part("grotte.py")
part("nature.py")
part("fin.py")
if __name__ == "__main__": exporte(sys.argv[1] if len(sys.argv) > 1 else HERE / "datapack")
