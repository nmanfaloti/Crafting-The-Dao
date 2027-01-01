# Anneau intérieur : plus de falaise ronde, des terrasses cassées (46, 41, 36, 31) autour d'un parvis dégagé. HY = sol de chaque case.
HY = np.full(H.shape, float(L[3])); PAVE = np.zeros(H.shape, int)         # PAVE : 1 ruelle ou axe, 2 cour
# îlot : niveau du sol, cour (x, z, rayon), dalles de la cour ; x, z depuis la tour
ILOTS = {"A": (41, (50, -28, 6), ("polished_andesite", "moss_block")), "B": (46, (57, 25, 4), ("mossy_cobblestone", "podzol")), "C": (36, (-3, 55, 4), ("tuff_bricks", "polished_deepslate")),
         "D": (41, (-60, 25, 5), ("gravel", "cobbled_deepslate")), "E": (36, (-62, -19, 5), ("moss_block", "spruce_planks")), "F": (46, (0, -58, 4), ("stone_bricks", "polished_andesite"))}
# îlot, nom, rectangle x0 z0 x1 z1, porte (0 nord, 1 est, 2 sud, 3 ouest), niveaux (0 = ouvert)
BATIS = [("A", "maison en L", 36, -64, 46, -56, 2, 2), ("A", "aile de la maison en L", 36, -55, 41, -47, 1, 1), ("A", "petite maison", 45, -49, 50, -41, 2, 1), ("A", "kiosque des anciens", 54, -44, 60, -38, 3, 0), ("A", "maison haute", 57, -34, 67, -24, 3, 3), ("A", "pavillon des anciens", 52, -20, 60, -12, 3, 0),
         ("B", "maison des poisons", 54, 14, 69, 21, 2, 1), ("B", "aile des poisons", 63, 22, 69, 32, 3, 2), ("B", "laboratoire", 52, 29, 59, 37, 0, 1), ("B", "séchoir", 40, 42, 50, 49, 1, 0), ("B", "serre", 34, 57, 44, 66, 0, 1),
         ("C", "alchimie", -8, 59, 10, 71, 0, 2), ("C", "réserve d'herbes", -7, 46, 4, 51, 2, 1), ("C", "galerie", -16, 50, -13, 68, 1, 0), ("C", "pavillon de repos", -28, 64, -20, 72, 0, 0),
         ("D", "forge", -60, 31, -46, 41, 0, 2), ("D", "fonderie", -72, 22, -64, 32, 1, 1), ("D", "appentis", -48, 46, -42, 56, 1, 0), ("D", "logis des forgerons", -73, 10, -63, 18, 2, 2), ("D", "atelier des armes cachées", -56, 14, -47, 23, 3, 1),
         ("E", "maison de thé", -64, -32, -53, -24, 2, 1), ("E", "kiosque sur l'eau", -55, -48, -49, -42, 2, 0), ("E", "galerie du jardin", -75, -24, -71, -10, 1, 0), ("E", "galerie du jardin, retour", -70, -14, -58, -10, 0, 0),
         ("F", "garde des sceaux", -10, -72, 4, -62, 2, 2), ("F", "tour des archives", 7, -73, 17, -63, 2, 3), ("F", "pavillon de garde", 3, -54, 11, -47, 2, 0)]
NIV = {"pavillon de repos": 41, "serre": 41, "séchoir": 41, "kiosque des anciens": 41}
def niv(b): return NIV.get(b[1], ILOTS[b[0]][0])
def cel_in(r0=38, r1=82): return [c for c in CEL if r0 <= c[2] < r1]
GRA = [((b[2] + b[4]) / 2, (b[3] + b[5]) / 2, niv(b)) for b in BATIS] + [(*c[1][:2], c[0]) for c in ILOTS.values()] + [(50, 0, 46), (66, 0, 46), (78, 0, 46), (26, -58, 46), (28, -48, 41), (24, 58, 41), (22, 48, 36), (-34, 44, 31), (-34, 56, 36), (-30, -44, 36), (-22, -62, 46), (-22, -48, 41), (36, 34, 36), (46, 22, 41), (44, -20, 36), (-48, 2, 36), (-66, 0, 41), (-44, -28, 31), (32, -36, 31)]
n1, n2, n3_, n4_ = noise(320, 9), noise(321, 9), noise(322, 4), noise(323, 12)
for x, z, r, a in cel_in():
    k = (x + X, z); px, pz = x + 15 * (n1[k] - .5) + 5 * (n3_[k] - .5), z - CZ + 15 * (n2[k] - .5) - 5 * (n3_[k] - .5)
    y = min(GRA, key=lambda g: (g[0] - px) ** 2 + (g[1] - pz) ** 2)[2]
    if r > 77 + 2 * n1[k]: y = 46                                         # au pied de la grande paroi : la galerie reste de plain-pied
    if r < 42.5 + 6 * (n4_[k] - .3): y = 26
    HY[k] = y
def salle_dessous(x, z): return any(p <= x <= q and s_ <= z <= t for p, q, s_, t in ((-13, 13, 44, 62), (-13, 13, -62, -44), (44, 62, -13, 13)))
for x, z, r, a in cel_in():                                               # les trois salles creusées gardent leur toit et leur façade
    k, q = (x + X, z), z - CZ
    if salle_dessous(x, q): HY[k] = max(36, HY[k])
    elif r < 45 and (abs(x) < 14 and abs(q) < 44 or abs(q) < 14 and 0 < x < 44): HY[k] = 26
for b in BATIS:
    y = niv(b)
    for x in range(b[2] - 3, b[4] + 4):
        for q in range(b[3] - 3, b[5] + 4):
            r = math.hypot(x, q); bord_ = max(b[2] - x, x - b[4], b[3] - q, q - b[5])
            if 43 < r < 79 and (bord_ <= 1 or n3_[x + X, q + CZ] > .35): HY[x + X, q + CZ] = y
for i, (y, (cx, cz, R), _) in ILOTS.items():
    for x, z, r, a in cel_in(43, 79):
        if math.hypot(x - cx, z - CZ - cz) < R + 2.5 * (n3_[x + X, z] - .4): HY[x + X, z] = y; PAVE[x + X, z] = 2
for sx in (-1, 1):                                                        # les coins de la formation sont sur des rochers à la hauteur du cœur
    for sz in (-1, 1):
        for x, z, r, a in cel_in():
            d = math.hypot(x - 53 * sx, z - CZ - 53 * sz)
            if d < (5 if sx + sz == -2 else 10): HY[x + X, z] = max(HY[x + X, z], 46 - max(0, math.floor((3 if sx + sz == -2 else 1) * (d - 2.5))))   # au nord-ouest, un piton au bord du bassin
# ---- l'eau : trois biefs dans l'anneau, chacun à plat (rayon du bas, rayon du haut, sol)
RP_ = 24
SEG = [(MUR[1], 141, L[0]), (MUR[2], MUR[1], L[1]), (68, MUR[2], 46), (46, 68, 36), (RP_ - 3, 46, L[3])]
def canal_a(i, r): b, h = SEG[i][:2]; return 325 + 3.5 * math.sin(r * .13 + i) * min(1, abs(r - b) / 9 if i < 4 else 1) * min(1, abs(r - h) / 9 if i else 1)
for x, z, r, a in cel_in():
    i = 2 if r >= 68 else 3 if r >= 46 else 4; d = abs(arc_(a, canal_a(i, r), r))
    if d < 5.5 + 3 * n3_[x + X, z] or i == 3 and r > 57 and d < 9: HY[x + X, z] = SEG[i][2]
# ---- axes et ruelles : une ligne qui serpente et monte ou descend en pente douce
CHEM = []
def chemin(pts, h0, h1, l=2.0, plat=2):
    pts = [np.array(p, float) for p in pts]; vp_ = [pts[0], *pts, pts[-1]]; c = []
    for p, q, r, s in zip(vp_, vp_[1:], vp_[2:], vp_[3:]):
        for t in np.linspace(0, 1, 60, endpoint=False): c.append(.5 * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - s) * t * t + (3 * q - p - 3 * r + s) * t ** 3))
    c.append(pts[-1]); c = np.array(c); al_ = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(c, axis=0).T))]); n = al_[-1]
    h0 = HY[round(c[0][0]) + X, round(c[0][1]) + CZ] if h0 is None else h0; h1 = HY[round(c[-1][0]) + X, round(c[-1][1]) + CZ] if h1 is None else h1
    assert abs(h1 - h0) <= n - 2 * plat, ("trop raide", pts[0], pts[-1], h0, h1, n)
    hh = np.round(2 * (h0 + (h1 - h0) * np.clip((al_ - plat) / max(n - 2 * plat, .01), 0, 1))) / 2
    for x in range(int(c[:, 0].min() - l) - 3, int(c[:, 0].max() + l) + 4):
        for z in range(int(c[:, 1].min() - l) - 3, int(c[:, 1].max() + l) + 4):
            q = np.hypot(c[:, 0] - x, c[:, 1] - z); i = int(q.argmin()); r = math.hypot(x, z)
            if q[i] > l + 2 or not 38 <= r < 82: continue
            k = (x + X, z + CZ)
            if q[i] <= l: HY[k] = hh[i]; PAVE[k] = 1
            elif r >= 46 and not PAVE[k] and not salle_dessous(x, z): HY[k] = min(max(HY[k], math.floor(hh[i]) - 2), math.floor(hh[i]) + 2 + (3 if q[i] > l + 1 else 0))
    CHEM.append((c, hh, l))
def axe(ang, r0, r1, h0, h1):
    p = []
    for r in np.linspace(r0, r1, 6): t = math.radians(ang) + 5 * math.sin(r * .12 + ang) / r; p.append((r * math.sin(t), -r * math.cos(t)))
    chemin(p, h0, h1); return p[-1]
chemin([(82, 0), (66, 0), (48, 0)], 46, 46, 5.2)                          # est : la promenade d'arrivée, à plat, jusqu'au belvédère
PROF = [(-82, 46), (-74, 46), (-67, 41), (-59, 41), (-52, 36), (-49, 36), (-39, 26), (-37, 26)]
for x in range(-81, -36):                                                 # ouest : la seule descente vers la tour, deux paliers
    hx = float(round(2 * np.interp(x, *zip(*PROF))) / 2)
    for d in range(-8, 9):
        k = (x + X, CZ + d)
        if not 38 <= math.hypot(x, d) < 82: continue
        if abs(d) <= 5: HY[k] = hx; PAVE[k] = 1
        elif not PAVE[k]: HY[k] = min(max(HY[k], math.floor(hx) - 1), math.floor(hx) + 2 * (abs(d) - 5))
CHEM.append((np.array([(x, 0) for x in np.linspace(-80, -38, 170)]), np.interp(np.linspace(-80, -38, 170), *zip(*PROF)), 5.2))
BELV = [axe(23, 79, 50, 46, 41), axe(160, 79, 50, 46, 41), axe(215, 79, 50, 46, 36), axe(340, 79, 50, 46, 41)]
def pt_axe(ang, r): t = math.radians(ang) + 5 * math.sin(r * .12 + ang) / r; return (r * math.sin(t), -r * math.cos(t))
for pts in ([(50, -28), (49, -14), (54, -4)], [(50, -30), (43, -36), pt_axe(23, 56)], [(50, -30), (52, -38), (53, -46), (50, -53)],
            [(57, 25), (49, 20), (50, 4)], [(57, 25), (49, 34), (50, 40), (53, 46)], [(53, 46), (46, 53), (39, 54), pt_axe(160, 60)],
            [(-3, 54), (6, 53), pt_axe(160, 55)], [(-3, 54), (-10, 53), (-19, 58), pt_axe(215, 66)], [(-24, 60), (-24, 62)],
            [(-60, 25), (-59, 16), (-60, 4)], [(-60, 25), (-52, 27), (-42, 33), (-38, 44), pt_axe(215, 58)],
            [(-62, -19), (-55, -14), (-51, -4)], [(-62, -19), (-51, -20), (-49, -32), (-51, -40)], [(-49, -34), (-41, -42), (-33, -49), pt_axe(340, 57)],
            [(0, -58), (-8, -57), pt_axe(340, 62)], [(0, -58), (12, -59), pt_axe(23, 64)]):
    chemin(pts, None, None, 1.7, 1)
for (bx, bz) in BELV:                                                     # au bout des ruelles, un balcon au-dessus du parvis
    y = HY[round(bx) + X, round(bz) + CZ]
    for x in range(int(bx) - 5, int(bx) + 6):
        for z in range(int(bz) - 5, int(bz) + 6):
            if math.hypot(x - bx, z - bz) < 4 and math.hypot(x, z) > 43.5: HY[x + X, z + CZ] = y; PAVE[x + X, z + CZ] = 1

# ---- dessin du sol et des parois
def roche_i(x, y, z): q = rn(x + y * 3, z - y * 2); return "stone" if q < .45 else "andesite" if q < .7 else "tuff" if q < .88 else "mossy_cobblestone"
COURS = {i: v[1:] for i, v in ILOTS.items()}
def ground(x, z, y):
    k, q = (x + X, z), rn(x, z)
    if PAVE[k] == 1: return "stone_bricks" if q < .35 else "andesite" if q < .6 else "tuff_bricks" if q < .85 else "mossy_stone_bricks"
    if PAVE[k] == 2: c = min(COURS.values(), key=lambda c: (c[0][0] - x) ** 2 + (c[0][1] + CZ - z) ** 2)[1]; return c[0] if q < .72 else c[1]
    if y <= 26: return "polished_blackstone_bricks" if q < .3 else "deepslate_tiles" if q < .7 else "polished_deepslate"
    return "moss_block" if ga[k] > .58 else "coarse_dirt" if ga[k] < .2 and q < .6 else "podzol" if q < .3 and ga[k] < .42 else "grass_block"
for x, z, r, a in cel_in():
    k = (x + X, z); h = HY[k]; y = int(math.floor(h)); bas = min([y] + [int(math.floor(HY[x + p + X, z + q])) for p, q in N4 if 38 <= math.hypot(x + p, z + q - CZ) < 82])
    w.fill(x, y + 1, z, x, 47 + 2, z, None) if y < 49 else None
    for c in range(min(bas, y - 2), y): w.put(x, c, z, roche_i(x, c, z))
    n = ground(x, z, y)
    if PAVE[k] == 0 and y - bas >= 3 and rn(z, x) < .55: n = roche_i(x, y, z)
    w.put(x, y, z, n, **({"snowy": "false"} if n in ("grass_block", "podzol") else {}))
    if h > y: w.put(x, y + 1, z, "stone_brick_slab" if rn(x, z) < .6 else "andesite_slab", **SL)
HYI = np.floor(HY).astype(int)
for x, z, r, a in cel_in(40, 80):                                         # corniches de mousse sur les parois
    y = HYI[x + X, z]
    for p, q in N4:
        k = (x + p + X, z + q)
        if HYI[k] - y >= 4:
            for c in range(y + 2, HYI[k] - 1):
                if roche_n[(x * 3 + z) % 480, (c * 5 + x) % 480] > .68 and w.get(x, c, z) is None and not PAVE[x + X, z]: w.put(x, c, z, "moss_block" if rn(x, c + z) < .5 else roche_i(x, c, z))
