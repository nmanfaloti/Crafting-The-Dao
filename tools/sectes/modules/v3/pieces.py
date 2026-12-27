"""Extrait chaque bâtiment en module indépendant : un jeu de blocs par niveau et par orientation, plus sa parcelle.

    python pieces.py   -> pieces.pkl
"""
import math, pickle, random, sys
import numpy as np
from pathlib import Path
import kit
from kit import Sub, lantern, lion, leaf, pine, round_tree, great_tree, FULL
from lib import World, OPP, is_full

HERE = Path(__file__).parent; X, Z0, Z1, TOP, BAS = 48, -48, 48, 86, -5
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
for f in ("hua_toits.py", "hua_sols.py", "hua_plans.py", "grand.py", "grand_plans.py", "annexes.py"): exec(compile((HERE / f).read_text(), f, "exec"), globals())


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

# --- murailles : un morceau droit fait 7 blocs, un pilier ou une tour se pose entre deux morceaux. L'extérieur est vers -v.
def brique(s, u, y, v): f = rn(u * 3 + y * 2, v * 5 + y); s.put(u, y, v, "stone_bricks" if f < .62 else "andesite" if f < .76 else "cracked_stone_bricks" if f < .88 else "mossy_stone_bricks")
def palissade(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        h = 4 + (u % 2); s.box(u, 1, 0, u, h, 0, "spruce_log" if u % 3 else "stripped_spruce_log", axis="y"); s.put(u, h + 1, 0, "spruce_fence")
        s.put(u, 3, 1, "spruce_slab", type="top", waterlogged="false")
    for u in (-3, 3): s.box(u, 1, 1, u, 2, 1, "spruce_fence")
def palissade_poteau(x, y, z, t):
    s = Sub(x, y, z, t); s.box(0, 1, 0, 0, 7, 0, "dark_oak_log", axis="y"); s.put(0, 8, 0, "lantern", hanging="false", waterlogged="false"); s.put(0, 1, -1, "cobblestone"); s.put(0, 1, 1, "cobblestone")
def mur_blanc(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        for v in (-1, 0, 1): brique(s, u, 1, v)
        for v, f in ((-1, "south"), (1, "north")): s.put(u, 2, v, "stone_brick_stairs", facing=f, half="bottom")
        s.put(u, 2, 0, "stone_bricks"); s.box(u, 3, 0, u, 5, 0, WALL); s.put(u, 6, 0, "mangrove_planks")
        for v, f in ((-1, "south"), (1, "north")): s.put(u, 6, v, "dark_oak_slab", **ST); s.put(u, 7, v, "deepslate_tile_stairs", facing=f, half="bottom")
        s.put(u, 7, 0, "deepslate_tiles"); s.put(u, 8, 0, TRIM + "_slab", **SL)
    for a in (-1, 0, 1): s.put(a, 4, 0, "dark_oak_fence")
def mur_blanc_pilier(x, y, z, t):
    s = Sub(x, y, z, t)
    for a in (-1, 0, 1):
        for b in (-1, 0, 1): s.box(a, 1, b, a, 2, b, "stone_bricks"); s.box(a, 3, b, a, 7, b, "polished_andesite" if a and b else RED, **({} if a and b else {"axis": "y"}))
    s.box(-1, 8, -1, 1, 8, 1, "deepslate_tiles")
    for q in range(-2, 3):
        for u, v, f in ((q, -2, "south"), (q, 2, "north"), (-2, q, "east"), (2, q, "west")): s.put(u, 8, v, "deepslate_tile_stairs", facing=f, half="bottom")
    s.box(-1, 9, -1, 1, 9, 1, TRIM + "_slab", **SL); s.put(0, 9, 0, "polished_blackstone"); s.put(0, 10, 0, "lantern", hanging="false", waterlogged="false")
def rempart(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        for v in range(-2, 3):
            for h in range(1, 9): brique(s, u, h, v)
        s.put(u, 1, -3, "stone_brick_stairs", facing="south", half="bottom"); s.put(u, 8, -3, "stone_brick_stairs", facing="south", half="top"); s.put(u, 8, 3, "stone_brick_stairs", facing="north", half="top")
        for v in range(-1, 3): s.put(u, 8, v, "polished_andesite" if (u + v) % 4 else "smooth_stone")
        s.put(u, 9, -3, "stone_bricks"); s.put(u, 9, 3, "stone_brick_wall")
        s.put(u, 10, -3, "stone_brick_slab" if u % 3 == 0 else "stone_bricks", **(SL if u % 3 == 0 else {})); u % 3 and s.put(u, 11, -3, "deepslate_tile_slab", **SL)
    for u in (-2, 2): s.box(u, 4, -2, u, 5, -2, "stone_brick_wall")
    s.box(0, 6, -3, 0, 6, -3, "red_wool"); s.box(0, 5, -3, 0, 5, -3, "red_wool"); s.put(0, 4, -3, "red_wool"); s.put(0, 7, -3, "dark_oak_planks")
def rempart_joint(x, y, z, t):
    s = Sub(x, y, z, t)
    for v in range(-3, 4):
        for h in range(1, 9): brique(s, 0, h, v)
    for h in (9, 10): s.put(0, h, -3, "stone_bricks"); s.put(0, 9, 3, "chiseled_stone_bricks")
    s.put(0, 11, -3, "lantern", hanging="false", waterlogged="false"); s.box(0, 8, -1, 0, 8, 2, "polished_andesite")
def rempart_tour(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-4, 5):
        for v in range(-4, 5):
            for h in range(1, 13):
                if max(abs(u), abs(v)) == 4 or h in (1, 8, 12): brique(s, u, h, v)
    for a in (-4, 4):
        for b in (-4, 4): s.box(a, 1, b, a, 12, b, "polished_andesite")
    for q in (-2, 2): s.box(q, 5, -4, q, 6, -4, "stone_brick_wall"); s.box(-4, 5, q, -4, 6, q, "stone_brick_wall"); s.box(4, 5, q, 4, 6, q, "stone_brick_wall")
    for a in (-4, 4): s.box(a, 9, -1, a, 11, 1, None)
    s.box(-1, 9, 4, 1, 11, 4, None); s.box(0, 1, 4, 0, 3, 4, None); s.box(3, 1, 3, 3, 12, 3, "ladder", facing="north", waterlogged="false")
    for q in range(-5, 6):
        for u, v, f in ((q, -5, "south"), (q, 5, "north"), (-5, q, "east"), (5, q, "west")): s.put(u, 12, v, "stone_brick_stairs", facing=f, half="top")
    for q in range(-4, 5):
        for u, v in ((q, -4), (q, 4), (-4, q), (4, q)): s.put(u, 13, v, "stone_brick_wall" if q % 2 else "stone_bricks")
    for a in (-3, 3):
        for b in (-3, 3): s.box(a, 13, b, a, 16, b, RED, axis="y")
    s.put(3, 13, 3, None); s.box(2, 13, 2, 2, 16, 2, RED, axis="y"); s.box(3, 13, 3, 3, 16, 3, None)
    k = brackets(s, -3, -3, 3, 3, 17, 1); s.box(-2, 17, -2, 2, 17, 2, "dark_oak_planks"); tp = roof(s, -6, -6, 6, 6, 17 + k, 10, lift=3, reach=5, start=.8); spire(s, max(tp.values()) + 1, False)
    lampe(s, 0, 16, 0); s.put(0, 11, 0, "lantern", hanging="true", waterlogged="false"); s.put(0, 6, 0, "light", level="12", waterlogged="false")
def rempart_angle(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        for v in range(-3, 4):
            for h in range(1, 9): brique(s, u, h, v)
            m = max(abs(u), abs(v)); s.put(u, 8, v, "polished_andesite") if m < 3 else (s.put(u, 9, v, "stone_bricks"), (u + v) % 3 and s.put(u, 10, v, "stone_brick_slab", **SL)) if min(abs(u), abs(v)) > 1 else None
    s.put(0, 9, 0, "stone_brick_wall"); s.put(0, 10, 0, "lantern", hanging="false", waterlogged="false")
def porte_bois(x, y, z, t):
    s = Sub(x, y, z, t)
    for k in (-1, 1):
        s.box(k * 4, 1, -1, k * 4, 8, 1, "spruce_log", axis="y"); s.box(k * 7, 1, -1, k * 7, 8, 1, "spruce_log", axis="y"); s.box(k * 5, 1, 0, k * 6, 6, 0, "stripped_spruce_log", axis="y"); s.put(k * 4, 1, -2, "cobblestone"); s.put(k * 7, 1, -2, "cobblestone")
        s.put(k * 3, 5, -1, "lantern", hanging="true", waterlogged="false")
    s.box(-7, 7, -1, 7, 7, 1, "spruce_planks"); s.box(-3, 6, -1, 3, 6, -1, "stripped_spruce_log", axis="x")
    for u in range(-7, 8): s.put(u, 8, -1, "spruce_fence"); s.put(u, 8, 1, "spruce_fence")
    chaume(s, -8, -2, 8, 2, 11); s.box(-7, 9, 0, -7, 11, 0, "spruce_log", axis="y"); s.box(7, 9, 0, 7, 11, 0, "spruce_log", axis="y")
def porte_pierre(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-11, 12):
        for v in range(-4, 5):
            for h in range(1, 11):
                if abs(u) <= 3 and h <= (6 if abs(u) < 2 else 5 if abs(u) == 2 else 4): continue
                brique(s, u, h, v)
    s.box(-11, 11, -4, 11, 11, 4, "polished_andesite")
    for u in range(-12, 13):
        s.put(u, 11, -5, "stone_brick_stairs", facing="south", half="top"); s.put(u, 11, 5, "stone_brick_stairs", facing="north", half="top"); s.put(u, 12, -5, "stone_bricks"); s.put(u, 12, 5, "stone_brick_wall")
        s.put(u, 13, -5, "stone_brick_slab" if u % 3 == 0 else "stone_bricks", **(SL if u % 3 == 0 else {}))
    for a in (-11, 11): s.box(a, 9, -1, a, 10, 1, None); s.box(a, 9, 0, a, 11, 0, None) if 0 else None
    for u in (-4, 4): s.box(u, 1, -5, u, 7, -5, RED, axis="y"); s.put(u, 8, -5, "chiseled_stone_bricks")
    s.box(-4, 7, -5, 4, 8, -5, "dark_oak_planks"); plaque(s, 0, 9, -5, 3)
    for u in (-3, 3): lampe(s, u, 6 if 0 else 5, -5) if 0 else None
    for u in (-7, 7): s.box(u, 4, -5, u, 9, -5, "red_wool"); s.put(u, 10, -5, "dark_oak_planks")
    cu = [-8, -4, -2, 2, 4, 8]; walls(s, cu, -3, 3, 12, 5); s.box(-7, 17, -2, 7, 17, 2, "dark_oak_planks"); k = brackets(s, -8, -3, 8, 3, 17, 1); roof(s, -11, -6, 11, 6, 17 + k, 11, 4, lift=4)
    lampe(s, 0, 16, 0); s.box(9, 12, 3, 9, 13, 3, None); s.box(10, 1, 3, 11, 2, 3, None)
    s.box(9, 1, 3, 9, 11, 3, "ladder", facing="north", waterlogged="false"); s.put(-6, 12, 1, MOD + "war_drum", facing="north")
    for u in (-2, 2): s.put(u, 5, 0, "lantern", hanging="true", waterlogged="false")


def finition():
    """Prolonge les chaînes jusqu'au plafond et met un appui derrière chaque échelle."""
    A = w.a; nm = [p[0] if p else "" for p in w.palette]; ch = [i for i, p in enumerate(w.palette) if p and (p[0] == "chain" and dict(p[1]).get("axis") == "y" or p[0] == "ctdmod:palace_lantern" or p[0] == "lantern" and dict(p[1]).get("hanging") == "true")]; ci = w.id("chain", (("axis", "y"), ("waterlogged", "false"))) if ch else 0
    for x, y, z in np.argwhere(np.isin(A, ch)):
        if A[x, y + 1, z]: continue
        up = np.flatnonzero(A[x, y + 1:y + 26, z])
        if len(up): A[x, y + 1:y + 1 + up[0], z] = ci
    for x, y, z in np.argwhere(np.isin(A, [i for i, n in enumerate(nm) if n == "ladder"])):
        a, b = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[dict(w.palette[A[x, y, z]][1])["facing"]]; q = w.palette[A[x + a, y, z + b]]
        if not q or not is_full(q[0], dict(q[1])): A[x + a, y, z + b] = w.id("spruce_planks")


# nom -> (rayon en bloc de recherche, plans par niveau)
PLANS = dict(
    hall=[hall_1, hall_2, hall_3], place=[place_1, place_2], portail=[portail_1, portail_2, portail_3], puits=[puits_1, puits_2], dortoir=[huttes, maison, dortoir_3],
    cuisine=[cuisine_1, cuisine_2], entrepot=[entrepot_1, entrepot_2], entrainement=[terrain_1, terrain_2], missions=[missions], meditation=[pavillon, meditation_2], forge=[forge_1, forge_2],
    alchimie=[alchimie_1, alchimie_2], bibliotheque=[biblio_1, biblio_2], jardin=[jardin_1], formations=[formations], ancien=[maison_jardin], maitre=[maitre_1], tour=[tour_1, tour_2],
    ancetres=[ancetres], pagode=[pagode], bains=[bains], caserne=[caserne], ecurie=[ecurie], prison=[prison], arene=[arene],
    prunier=[bosquet((7, 3.4, .8)), bosquet((10, 5.2, 1)), bosquet((14, 7.2, 1.5))], bassin=[etang],
    maison_a=[maison_a], maison_b=[maison_b], maison_c=[maison_c], ferme=[ferme], marche=[marche_1], auberge=[auberge], puits_ville=[puits_ville],
    mur_1=[palissade], pilier_1=[palissade_poteau], mur_2=[mur_blanc], pilier_2=[mur_blanc_pilier], mur_3=[rempart], pilier_3=[rempart_joint], angle_3=[rempart_angle], tour_3=[rempart_tour], porte_ville=[porte_bois, porte_pierre],
    a_remise=[a_remise], a_bois=[a_bois], a_potager=[a_potager], a_autel=[a_autel], a_kiosque=[a_kiosque], a_cour=[a_cour], a_etal=[a_etal], a_abri=[a_abri], a_banc=[a_banc], a_rocaille=[a_rocaille], a_bassin=[a_bassin], a_arbre=[a_arbre], a_placette=[a_placette], a_jardin=[a_jardin], a_bosquet=[a_bosquet])

if __name__ == "__main__":
    mesh_ = "--voir" in sys.argv; out = {}; names = [a for a in sys.argv[1:] if a[0] != "-"] or list(PLANS)
    w.fill(-X, BAS, Z0, X, -1, Z1, "dirt"); w.fill(-X, 0, Z0, X, 0, Z1, "grass_block", snowy="false"); nu = w.a.copy()
    if mesh_:                                                          # aperçu rapide d'un seul bâtiment : python pieces.py --voir hall:3
        import mesh; n, i = names[0].split(":"); w.a[:] = nu; random.seed(7); PLANS[n][int(i) - 1](0, 0, 0, 0); finition(); w.a[:, :-BAS] = np.where(w.a[:, :-BAS] == w.id("dirt"), 0, w.a[:, :-BAS]); w.connect(); w.o = (0, 0, 0); mesh.build(w, f"out_{n}{i}"); sys.exit()
    for n in names:
        lv = {}; ext = None; tailles = []
        for i, plan in enumerate(PLANS[n]):
            for t in range(4):
                w.a[:] = nu; random.seed(7); ETG.clear(); plan(0, 0, 0, t); finition(); p = np.argwhere(w.a != nu); v = w.a[tuple(p.T)]; p = p + np.array(w.o); lv[i, t] = [p, v]
                if t == 0:   # taille réelle de ce niveau, toit compris (pour les arbres : le pied seulement)
                    e = p[p[:, 1] >= 0] if n not in ('prunier', 'a_arbre', 'a_bosquet', 'a_jardin') else p[(p[:, 1] >= 0) & (p[:, 1] <= 2)]
                    tailles.append((e[:, 0].min(), e[:, 0].max(), e[:, 2].min(), e[:, 2].max()))
                if t == 0: q = p[p[:, 1] <= 2]; q = q if n != "prunier" else q[(np.abs(q[:, [0, 2]]) <= 2).all(1)]; b = (q[:, 0].min(), q[:, 0].max(), q[:, 2].min(), q[:, 2].max()); ext = b if ext is None else (min(ext[0], b[0]), max(ext[1], b[1]), min(ext[2], b[2]), max(ext[3], b[3]))
        out[n] = dict(ext=tuple(map(int, ext)), lv=lv, tailles=[tuple(map(int, q)) for q in tailles]); print(n, out[n]["ext"], [len(lv[i, 0][0]) for i in range(len(PLANS[n]))])
    pickle.dump((out, w.palette), open("pieces.pkl", "wb"), 4)
