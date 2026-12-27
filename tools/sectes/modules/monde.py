"""Construit le monde en blocs d'un état simulé, puis le contrôle et en fait un aperçu 3D.

    python monde.py TERRAIN JOUR [--mesh]
"""
import json, math, pickle, random, sys
import numpy as np
from collections import Counter, deque
from scipy import ndimage as nd
import kit, mesh, moteur
from kit import pine, round_tree, great_tree, leaf
from lib import World, is_full
from moteur import N, PIECES, PPAL, REG, MOD, noise, fbm
SL = dict(type="bottom", waterlogged="false"); D4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
ORE = ("deepslate_tile", "deepslate_brick", "polished_deepslate", "stripped_mangrove_log", "mangrove", "dark_oak", "red_", "pink_", "white_bed")


def renomme(n, blocs):
    for a, b in blocs.items():
        if n.startswith(a):
            m = b + n[len(a):]; m = {"dark_prismarines": "dark_prismarine", "polished_dark_prismarine": "dark_prismarine"}.get(m, m)
            return m
    return n


def batis(sim, jour, arbres=True):
    v = sim["vues"][jour]; kind = sim["kind"]; S = REG["sectes"][sim["type"]]; H, eau = v["H"], sim["eau"]; rng = random.Random(sim["seed"]); w = kit.w = World(0, 0, 0, N - 1, int(H.max()) + 58, N - 1); w.o = (0, 0, 0); gx, gz = moteur.gx, moteur.gz
    # --- sol
    f1, f2 = fbm(60, 9), fbm(63, 20); slope = np.maximum(np.abs(np.gradient(H.astype(float), axis=0)), np.abs(np.gradient(H.astype(float), axis=1))); I = lambda n, **p: w.id(n, p.items())
    rock = np.array([I(n) for n in (("andesite", "stone", "diorite", "calcite", "diorite", "stone", "tuff") if kind == "montagne" else ("stone", "stone", "andesite", "stone", "andesite", "stone", "stone"))], np.uint16)
    for y in range(int(H.max()) + 1):
        m = H >= y; q = f1 + .28 * (np.roll(f2, (y // 5, y // 3), (0, 1)) - .5); w.a[:, y, :] = np.where(m, rock[np.digitize(q, (.33, .42, .48, .55, .61, .69))], 0)
    ix, iz = np.indices(H.shape); drop = np.max([H - np.roll(H, q, a) for q in (1, -1) for a in (0, 1)], 0); soft = slope < (2 if kind == "montagne" else 3.2); wild = noise(66, 9) + .5 * noise(67, 3)
    for d in (1, 2): m = soft & (H - d >= 0) & (drop <= d + 1); w.a[ix[m], (H - d)[m], iz[m]] = I("dirt")
    top = np.where(wild > 1.12, I("moss_block"), np.where((wild < .36) & (kind == "montagne"), I("coarse_dirt"), I("grass_block", snowy="false"))); nearw = H <= eau; top = np.where(nearw, np.where(noise(5, 6) > .5, I("sand"), I("gravel")), top)
    w.a[ix[soft | nearw], H[soft | nearw], iz[soft | nearw]] = top[soft | nearw]
    if eau:
        for y in range(1, eau + 1): m = H < y; w.a[:, y, :][m] = I("water", level="0")
    # --- arbres du biome : un arbre disparaît seulement si un module ou une route a besoin de la place
    pris = v["OCC"] | (v["ROAD"] > 0); dp, dr = nd.distance_transform_edt(~v["OCC"]), nd.distance_transform_edt(v["ROAD"] == 0); H0 = sim["H0"]; dens = fbm(90 + sim["seed"], 40)
    pts = []; cel = {}
    for _ in range({"montagne": 2600, "plaine": 1700, "lac": 2000}[kind]):
        x, z = rng.randint(8, N - 9), rng.randint(8, N - 9); g = 6 if kind != "plaine" else 7; r = rng.random(); se = rng.randint(0, 1 << 30)
        if H0[x, z] <= eau or H0[x, z] > 78 or slope[x, z] > 2.6 or r > dens[x, z] * 1.7 - .35: continue
        c = (x // g, z // g)
        if any((x - a) ** 2 + (z - b) ** 2 < g * g for i in (-1, 0, 1) for j in (-1, 0, 1) for a, b in cel.get((c[0] + i, c[1] + j), ())): continue
        cel.setdefault(c, []).append((x, z)); pts.append((x, z, se, r))
    if arbres:
        for x, z, se, r in pts:
            if dp[x, z] < 5 or dr[x, z] < 4: continue
            random.seed(se); y = int(H[x, z]); q = se % 100
            if kind == "montagne": great_tree(x, y, z, 8, 4.2, .8, "cherry_leaves", "cherry_wood", se % 997, low=3) if q < 9 else pine(x, y, z, 7 + se % 7)
            elif kind == "plaine": round_tree(x, y, z, 5 + se % 3, 3.2 + (q % 10) / 9, "oak_leaves" if q < 70 else "birch_leaves", "oak_log" if q < 70 else "birch_log")
            else: round_tree(x, y, z, 5 + se % 3, 3.2 + (q % 10) / 9, "birch_leaves" if q < 45 else "azalea_leaves" if q < 65 else "oak_leaves", "birch_log" if q < 45 else "oak_log")
    # --- routes : le sol change avec le niveau du grand hall
    hl = max([p["niv"] for p in v["par"] if p["mod"] == "hall"], default=1); R = v["ROAD"] > 0; ry = v["ry"]; rn = noise(73, 3); bois = REG["bois_ville"][kind]
    for x, z in np.argwhere(R):
        y = int(ry[x, z]); w.a[x, y + 1:y + 6, z] = 0; f, main = rn[x, z], v["main"][x, z]; pont = H[x, z] < eau
        if pont:
            w.put(x, y, z, bois + "_planks")
            if (x + z) % 4 == 0: w.fill(x, int(H[x, z]) + 1, z, x, y - 1, z, bois + "_log", axis="y") if any(not R[x + a, z + b] for a, b in D4) else None
            if any(not R[x + a, z + b] and H[x + a, z + b] <= y - 1 for a, b in D4): w.put(x, y + 1, z, bois + "_fence")
            continue
        n = {1: "dirt_path" if f > .3 else "coarse_dirt", 2: "gravel" if f > .42 else "dirt_path" if f < .2 else "andesite", 3: ("polished_andesite" if (x + z) % 5 == 0 else "smooth_stone" if f > .4 else "stone_bricks") if main else "stone_bricks" if f > .62 else "andesite" if f > .42 else "gravel" if f > .25 else "polished_andesite"}[hl]
        w.put(x, y, z, n)
        if w.name(x, y - 1, z) in (None, "water", "gravel", "grass_block"): w.put(x, y - 1, z, "dirt")
    for (x, z), (f, _) in v["stair"].items():
        if H[x, z] >= eau and R[x, z]: w.put(x, int(ry[x, z]), z, {1: "cobblestone_stairs", 2: "cobblestone_stairs", 3: "stone_brick_stairs"}[hl], facing=f, half="bottom")
        elif R[x, z]: w.put(x, int(ry[x, z]), z, bois + "_stairs", facing=f, half="bottom")
    # --- murs de soutènement au bord des parcelles et des routes hautes
    plat = v["OCC"] | R; Y = np.where(v["OCC"], H, np.where(R, ry, 0))
    for x, z in np.argwhere(plat):
        if R[x, z] and H[x, z] < eau: continue
        lo = min(int(H[x + a, z + b]) for a, b in D4 if 0 <= x + a < N and 0 <= z + b < N); y = int(Y[x, z])
        if y - lo >= 2:
            for q in range(max(lo, 1), y + (0 if R[x, z] else 1)): w.put(x, q, z, "mossy_stone_bricks" if rn[x, (z + q * 5) % N] < .3 else "stone_bricks" if rn[x, (z + q * 5) % N] < .75 else "andesite")
            if y - lo >= 3 and v["OCC"][x, z] and w.get(x, y + 1, z) is None: w.put(x, y + 1, z, "stone_brick_wall")
    # --- modules
    ville = {"stripped_mangrove_log": f"stripped_{bois}_log", "stripped_spruce": f"stripped_{bois}", "spruce": bois, "mangrove": bois}
    pal = {}
    for p in v["par"]:
        a, b, c, d = p["box"]; y = p["y"]; z_ = MOD[p["mod"]]["zone"]
        deco = MOD[p["mod"]].get("decor"); bl = ville if z_ == "ville" else S["blocs"]
        for q in range(y + 1, w.a.shape[1]):
            s_ = w.a[a:b + 1, q, c:d + 1]
            if deco: s_[np.isin(s_, [i for i, k in enumerate(w.palette) if k and k[0].endswith("_leaves")])] *= 1
            else: keep = s_ == I("stone_brick_wall"); s_[~keep if q == y + 1 else slice(None)] = 0
        pos, val = PIECES[p["piece"]]["lv"][p["niv"] - 1, p["t"]]
        if (z_, 0) not in pal: pal[z_, 0] = np.array([0] + [w.id(renomme(k[0], bl), k[1]) for k in PPAL[1:]], np.uint16)
        q = pos + np.array([p["x"], y, p["z"]]); m = (q[:, 0] >= 0) & (q[:, 0] < N) & (q[:, 2] >= 0) & (q[:, 2] < N) & (q[:, 1] < w.a.shape[1]) & (q[:, 1] >= 0); q = q[m]; w.a[tuple(q.T)] = pal[z_, 0][val[m]]
    # une clôture de bord ne barre jamais la porte
    for p in v["par"]:
        if MOD[p["mod"]].get("decor"): continue
        for ar in ((False, True) if p["mod"] == "portail" else (False,)):
            dx, dz = moteur.porte(p["piece"], p["t"], ar); ux, uz = moteur.ROT[p["t"]](1, 0); fx, fz = moteur.ROT[p["t"]](0, 1 if not ar else -1)
            for k in (-1, 0, 1):
                for i in range(1, 3):
                    x, z = p["x"] + dx + k * ux + fx * i, p["z"] + dz + k * uz + fz * i
                    if w.name(x, p["y"] + 1, z) == "stone_brick_wall": w.put(x, p["y"] + 1, z, None)
        if p["mod"] == "portail":                                          # la route passe sous le portail
            a, b, c, d = MOD and p["box"]; ux, uz = moteur.ROT[p["t"]](1, 0); fx, fz = moteur.ROT[p["t"]](0, 1)
            for i in range(-14, 12):
                for k in range(-2, 3):
                    x, z = p["x"] + ux * k + fx * i, p["z"] + uz * k + fz * i
                    if a <= x <= b and c <= z <= d: w.put(x, p["y"], z, {1: "dirt_path", 2: "gravel", 3: "smooth_stone"}[hl]); w.name(x, p["y"] + 1, z) == "stone_brick_wall" and w.put(x, p["y"] + 1, z, None)
    # --- lanternes le long des routes, herbe
    if hl > 1:
        pose = []
        for x, z in np.argwhere((dr == 1) & (dp > 2) & (H > eau)):
            if all(abs(x - a) + abs(z - b) > 15 for a, b in pose) and abs(int(H[x, z]) - max(int(ry[x + a, z + b]) for a, b in D4)) <= 1 and w.get(x, int(H[x, z]) + 1, z) is None:
                y = int(H[x, z]); w.put(x, y, z, "stone_bricks"); w.put(x, y + 1, z, bois + "_fence" if hl < 3 else "stone_brick_wall"); w.put(x, y + 2, z, bois + "_fence" if hl < 3 else "stone_brick_wall"); w.put(x, y + 3, z, "lantern", hanging="false", waterlogged="false"); pose.append((x, z))
    g = I("grass_block", snowy="false"); random.seed(4)
    for x, z in np.argwhere((dp > 0) & ~R):
        y = int(H[x, z]); r = random.random()
        if r < (.24 if kind != "montagne" else .16) and w.a[x, y, z] == g and w.a[x, y + 1, z] == 0: w.put(x, y + 1, z, "short_grass" if r < .13 else "fern" if r < .15 and kind != "plaine" else random.choice(["oxeye_daisy", "azure_bluet", "short_grass", "allium"]) if r > .22 else "short_grass")
    # l'herbe sous un bloc plein devient de la terre
    full = np.array([bool(p) and is_full(p[0], dict(p[1])) for p in w.palette]); m = (w.a[:, :-1] == g) & full[w.a[:, 1:]]; w.a[:, :-1][m] = I("dirt"); w.connect(); return w, v


def controle(w, v, eau):
    nm = [p[0] if p else "" for p in w.palette]; soft = np.array([not n or n.endswith(("carpet", "grass", "fern", "ladder", "button", "pink_petals", "azure_bluet", "daisy", "allium", "carrots", "beetroots", "potatoes", "wheat", "_bed", "fence_gate", "cushion")) or n == "light" for n in nm]); tall = np.array([n.endswith(("_wall", "_fence")) or n in ("water", "lava") for n in nm]); F = soft[w.a]; TL = tall[w.a]
    S = np.zeros(F.shape, bool); S[:, 1:-1] = F[:, 1:-1] & F[:, 2:] & ~F[:, :-2] & ~TL[:, :-2]; bord = [(int(x), int(v["ry"][x, z]) + 1, int(z)) for x, z in np.argwhere((v["ROAD"] > 0) & v["main"]) if min(x, z, N - 1 - x, N - 1 - z) <= 5]
    seen = np.zeros(F.shape, bool); q = deque(p for p in bord if S[p]);
    for p in q: seen[p] = True
    while q:
        x, y, z = q.popleft()
        for a, b in D4:
            for d in (0, 1, -1, -2, -3):
                p = (x + a, y + d, z + b)
                if 0 <= p[0] < N and 0 <= p[2] < N and 0 < p[1] < F.shape[1] - 2 and S[p] and not seen[p] and not (d > 0 and not F[x, y + 2, z]): seen[p] = True; q.append(p)
    rate = [(p["mod"], p["x"], p["z"]) for p in v["par"] if not MOD[p["mod"]].get("decor") and not seen[p["x"] - 4:p["x"] + 5, p["y"] + 1:p["y"] + 5, p["z"] - 4:p["z"] + 5].any()]
    bx = [p["box"] for p in v["par"]]; ch = sum(1 for i, a in enumerate(bx) for b in bx[:i] if a[0] <= b[1] and b[0] <= a[1] and a[2] <= b[3] and b[2] <= a[3])
    return rate, ch


if __name__ == "__main__":
    k, j = sys.argv[1], int(sys.argv[2]); sim = pickle.load(open(f"sim_{k}.pkl", "rb")); w, v = batis(sim, j); r, ch = controle(w, v, sim["eau"]); print(k, "jour", j, "modules", len(v["par"]), "inaccessibles", r, "parcelles qui se touchent", ch)
    h = [p for p in v["par"] if p["mod"] in ("hall", "portail")]; print([(p["mod"], p["x"], p["y"], p["z"], p["t"]) for p in h])
    if "--mesh" in sys.argv: mesh.build(w, f"out_{k}{j}")
