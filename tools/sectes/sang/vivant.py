# Ce qui bouge : la peau du coeur, l'onde dans les artères, les cages suspendues, le sang qui goutte. Dessiné par le bloc ctdmod:living_build.
VIVANTS = {}
def etat(n): p = {"axis": "y"} if n.endswith(("hyphae", "bone_block", "_wood", "chain")) else {"facing": "south"} if n.startswith(MOD) else {}; return {"Name": n if ":" in n else "minecraft:" + n, **({"Properties": p} if p else {})}
def vivant(x, y, z, morceaux, gouttes=(), bat=False):
    """morceaux : (mouvement, pivot, axe, retard en tics, force, {case: bloc}). Le bloc est caché dans la masse."""
    assert w.get(x, y, z), ("bloc vivant à découvert", x, y, z); pal = sorted({n for m in morceaux for n in m[5].values()}); num = {n: i for i, n in enumerate(pal)}
    code = lambda p: (p[0] - x + 512) << 20 | (p[1] - y + 512) << 10 | (p[2] - z + 512); parts_ = []
    for mv, piv, axe, ret, force, cases in morceaux:
        cases = {p: n for p, n in cases.items() if w.get(*p) is None and p[1] <= TOP}
        if cases: assert all(abs(p[i] - (x, y, z)[i]) < 512 for p in cases for i in range(3)); parts_.append({"Motion": mv, "Pivot": [float(piv[i] + .5 - (x, y, z)[i]) for i in range(3)], "Axis": [float(c) for c in axe], "Delay": float(ret), "Strength": float(force), "Places": np.array([code(p) for p in cases]), "States": np.array([num[n] for n in cases.values()])})
    w.put(x, y, z, MOD + "living_build"); VIVANTS[x, y, z] = {"id": MOD + "living_build", "Palette": [etat(n) for n in pal], "Parts": parts_, "Drips": np.array([code(p) for p in gouttes], int), "Heard": bat}
    print("vivant", (x, y, z), len(parts_), "morceaux", sum(len(p["Places"]) for p in parts_), "blocs", len(gouttes), "gouttes")
def gaine(pts, r, col, l=9, force=.13, ret0=0., garde=lambda p: True):
    """La peau d'un tube, en tronçons ; chacun gonfle un peu après le précédent."""
    P = np.array(_bez(pts, 160)); s_ = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))]); morts = {}; k = int(r) + 2
    for i, p in enumerate(P):
        c = np.round(p).astype(int)
        for a in range(-k, k + 1):
            for b in range(-k, k + 1):
                for e in range(-k, k + 1):
                    q = (int(c[0]) + a, int(c[1]) + b, int(c[2]) + e); d = math.dist(q, p)
                    if d <= r and d < morts.get(q, (9e9,))[0]: morts[q] = d, i
    tr_ = {}
    for q, (d, i) in morts.items():
        if garde(q): tr_.setdefault(int(s_[i] // l), {})[q] = col(*q)
    out = []
    for n, cases in tr_.items():
        i = int(np.argmin(abs(s_ - (n + .5) * l))); ax_u = P[min(160, i + 1)] - P[max(0, i - 1)]; out.append(("wave", P[i], ax_u / np.linalg.norm(ax_u), ret0 + (n * l) / 4.5, force, cases))
    return out
def cacher(p0):
    """Une case pleine, entourée de cases pleines, près de p0."""
    return min((q for q in ((round(p0[0]) + a, round(p0[1]) + b, round(p0[2]) + c) for a in range(-9, 10) for b in range(-9, 10) for c in range(-9, 10)) if w.get(*q) and all(w.get(q[0] + i, q[1] + j, q[2] + k) for i, j, k in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)))), key=lambda q: math.dist(q, p0))
ij = lambda p: (p[0] - CX0, p[1] - CY0, p[2] - CZ0)
ventr = {p: n for p, n in PEAU.items() if sV[ij(p)] <= sO[ij(p)]}; oreil = {p: n for p, n in PEAU.items() if p not in ventr}
vivant(*cacher((AX, 60, AZ)), [("beat", (48, 88, AZ + 6), (0, 1, 0), 0, .032, ventr), ("beat", (56, 120, AZ), (0, 1, 0), 30, .035, oreil)], [p for p in GOUTTES if sd(*p) < 14] + PLAIE[::5], True)
for pts, r in ARTERES: vivant(*cacher(pts[3]), gaine(pts, r, chair, 9, .16, 4))
vivant(*cacher((322, 40, RZ_)), [m for m in gaine(AO, 11, lambda x, y, z: PEAU_A.get((x, y, z), "red_terracotta"), 7, .05, 6, lambda q: q in PEAU_A)][::-1], [(280 + a, 42, RZ_ + b) for a in (0, 2) for b in range(-9, 10, 3)])
vivant(*cacher(MB), [], GOUTTES[::4])
def balance(n, c):
    """Une chaîne et sa cage, pendues à la première masse au-dessus."""
    x, y, z = c[:3]; yt = next((v for v in range(y + 1, y + 40) if w.get(x, v, z)), None)
    if yt is None or yt < y + 2 or w.get(x, y, z): return None
    return "sway", (x, yt - .5, z), (0, 0, 1) if n % 2 else (1, 0, 0), n * 37 % 120, min(.12, 1.3 / (yt - y)), {(x, y, z): MOD + "hanging_cage", **{(x, v, z): "chain" for v in range(y + 1, yt)}}
_g = [m for m in (balance(i, c) for i, c in enumerate(CHAINES)) if m]; pres_p = lambda m: m[1][0] > -150
vivant(*cacher((KX + 20, EAU_Y + 60, KZ)), [m for m in _g if not pres_p(m)], [(KX - 8, y, KZ + a) for a, y in ((-10, 22), (10, 22), (-5, 30), (5, 30), (2, 30), (-2, 30))])
for s, b in PRISONS: vivant(b["x"], b["y"] + PFOND - 1, b["z"] + 6, [m for m in _g if pres_p(m)], [])
# ---- la couronne fait 160 blocs : dessous il ferait nuit noire. Une trame de lumières invisibles éclaire le coeur, la faux et les salles.
nl_ = 0
for x in range(AX - 88, AX + 90, 10):
    for z in range(AZ - 84, AZ + 86, 10):
        for y in range(44, 170, 10):
            p = x + (y // 10 % 2) * 5, y, z + (y // 10 % 2) * 5; r = math.hypot(p[0] - AX, p[2] - AZ); s_ = sd(*p)
            if r < 90 and w.get(*p) is None and p not in PEAU: w.put(*p, "light", level="11" if s_ < 0 else "15", waterlogged="false"); nl_ += 1
print("lumières", nl_)
