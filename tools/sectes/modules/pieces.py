"""Extrait chaque bâtiment en module indépendant : un jeu de blocs par niveau et par orientation, plus sa parcelle.

    python pieces.py   -> pieces.pkl
"""
import math, pickle, random, sys
import numpy as np
from pathlib import Path
import kit
from kit import Sub, lantern, lion, leaf, pine, round_tree, great_tree, FULL
from lib import World, OPP, is_full

HERE = Path(__file__).parent; X, Z0, Z1, TOP, BAS = 26, -26, 26, 60, -5
RED, WALL, TRIM = "stripped_mangrove_log", "calcite", "stone_brick"
w = kit.w = World(-X, BAS, Z0, X, TOP, Z1)
gx, gz = np.meshgrid(np.arange(-X, X + 1), np.arange(Z0, Z1 + 1), indexing="ij"); H = np.zeros(gx.shape, int); kindof = np.zeros(gx.shape, int)
def noise(seed, cell, n=300):
    r = np.random.default_rng(seed).random((n // cell + 3, n // cell + 3)); a, b = np.meshgrid(np.arange(n) / cell, np.arange(n) / cell, indexing="ij"); i, j = a.astype(int), b.astype(int); u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v); return (r[i, j] * (1 - u) + r[i + 1, j] * u) * (1 - v) + (r[i, j + 1] * (1 - u) + r[i + 1, j + 1] * u) * v
pf = noise(73, 4); rn = lambda u, v: float(pf[(u * 3 + v + 700) % 230, (v * 3 + u + 900) % 270])
IN = lambda x, z: -X <= x <= X and Z0 <= z <= Z1
T = lambda x, z: 0
SX = SZ = 0
for f in ("hua_toits.py", "hua_sols.py", "hua_plans.py"): exec(compile((HERE / f).read_text(), f, "exec"), globals())


# --- modules nouveaux
def bosquet(k):
    def plan(x, y, z, t): great_tree(x, y, z, *k, "cherry_leaves", "cherry_wood", 11, low=3)
    return plan
def bassin(r):
    def plan(x, y, z, t):
        q = random.Random(5)
        for a in range(-r - 1, r + 2):
            for b in range(-r - 1, r + 2):
                d = math.hypot(a, b * 1.15) + .7 * rn(a, b)
                if d < r: s_ = "water"; w.put(a, 0, b, "water", level="0"); w.put(a, -1, b, "water", level="0"); w.put(a, -2, b, "clay"); q.random() < .22 and w.put(a, 1, b, "lily_pad")
                elif d < r + 1.3: w.put(a, 0, b, "polished_andesite" if rn(a, b) > .5 else "stone_bricks"); rn(b, a) > .62 and w.put(a, 1, b, "stone_brick_slab", **SL)
    return plan
def maison_v(hu, hv, h, mur):
    def plan(x, y, z, t):
        s = cabane(x, y, z, t, hu, hv, h, mur); lit(s, -hu + 1, 1, 0); s.put(hu - 1, 1, hv - 1, "barrel", facing="up", open="false"); s.put(hu - 1, 2, hv - 1, "lantern", hanging="false", waterlogged="false"); s.put(hu - 1, 1, 0, "crafting_table")
        if hu > 3: s.put(-hu + 1, 1, hv - 1, "chest", facing="north", type="single", waterlogged="false"); s.box(hu - 1, 1, hv, hu - 1, h + hv + 2, hv, "bricks"); s.put(hu - 1, h + hv + 3, hv, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
        for k in (-1, 1): s.put(k * 2, 1, -hv - 1, "composter", level="7") if k > 0 else s.put(-2, 1, -hv - 1, "barrel", facing="up", open="false")
    return plan
def ferme(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-6, 7):
        for v in range(-5, 6):
            if abs(u) == 6 or abs(v) == 5: s.put(u, 0, v, "stripped_spruce_log", axis="x" if abs(v) == 5 else "z")
            elif u in (-2, 2): s.put(u, 0, v, "water", level="0")
            else: s.put(u, 0, v, "farmland", moisture="7"); s.put(u, 1, v, "wheat" if u < -2 else "carrots" if u < 2 else "potatoes", age="7")
    s.put(0, 1, -5, "composter", level="4"); s.put(5, 1, 5, "spruce_fence"); s.put(5, 2, 5, "hay_block", axis="y"); s.put(5, 3, 5, "carved_pumpkin", facing="north")
def auberge(x, y, z, t):
    s, ys, top = etages(x, y, z, t, [(halfs(2, 6), 9, 5), (halfs(2, 6), 7, 4)], porch=2, over=2, rise=11, gable=4, lift=2)
    for u in (-4, 3): s.put(u, ys[0], -1, "dark_oak_slab", **ST); s.put(u, ys[0], 0, "dark_oak_stairs", facing="south", half="bottom"); s.put(u, ys[0], -2, "dark_oak_stairs", facing="north", half="bottom")
    s.put(4, ys[0], 3, "barrel", facing="north", open="false"); s.put(5, ys[0], 3, "smoker", facing="north", lit="false")
    for u in (0, 2, 4): lit(s, u, ys[1], 0, "south", "brown")


# nom -> (rayon en bloc de recherche, plans par niveau)
PLANS = dict(
    hall=[hall_1, hall_2, hall_3], place=[place_1, place_2], portail=[portail_1, portail_2, portail_3], puits=[puits_1, puits_2], dortoir=[huttes, maison, dortoir_3],
    cuisine=[cuisine_1, cuisine_2], entrepot=[entrepot_1, entrepot_2], entrainement=[terrain_1, terrain_2], missions=[missions], meditation=[pavillon, meditation_2], forge=[forge_1, forge_2],
    alchimie=[alchimie_1, alchimie_2], bibliotheque=[biblio_1, biblio_2], jardin=[jardin_1], formations=[formations], ancien=[maison_jardin], maitre=[maitre_1], tour=[tour_1, tour_2],
    ancetres=[ancetres], pagode=[pagode], bains=[bains], caserne=[caserne], ecurie=[ecurie], prison=[prison], arene=[arene],
    prunier=[bosquet((7, 3.4, .8)), bosquet((10, 5.2, 1)), bosquet((14, 7.2, 1.5))], bassin=[bassin(5)],
    maison_a=[maison_v(3, 3, 3, "white_terracotta")], maison_b=[maison_v(5, 3, 3, "calcite")], maison_c=[maison_v(4, 4, 4, "packed_mud")], ferme=[ferme], marche=[marche_1], auberge=[auberge], puits_ville=[puits_2])

if __name__ == "__main__":
    out = {}; names = sys.argv[1:] or list(PLANS)
    w.fill(-X, BAS, Z0, X, -1, Z1, "dirt"); w.fill(-X, 0, Z0, X, 0, Z1, "grass_block", snowy="false"); nu = w.a.copy()
    for n in names:
        lv = {}; ext = None
        for i, plan in enumerate(PLANS[n]):
            for t in range(4):
                w.a[:] = nu; random.seed(7); ETG.clear(); plan(0, 0, 0, t); p = np.argwhere(w.a != nu); v = w.a[tuple(p.T)]; p = p + np.array(w.o); lv[i, t] = [p, v]
                if t == 0: q = p[p[:, 1] <= 2]; q = q if n != "prunier" else q[(np.abs(q[:, [0, 2]]) <= 2).all(1)]; b = (q[:, 0].min(), q[:, 0].max(), q[:, 2].min(), q[:, 2].max()); ext = b if ext is None else (min(ext[0], b[0]), max(ext[1], b[1]), min(ext[2], b[2]), max(ext[3], b[3]))
        out[n] = dict(ext=tuple(map(int, ext)), lv=lv); print(n, out[n]["ext"], [len(lv[i, 0][0]) for i in range(len(PLANS[n]))])
    pickle.dump((out, w.palette), open("pieces.pkl", "wb"), 4)
