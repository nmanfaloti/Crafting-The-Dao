# Massifs, jardins derrière le grand hall (l'eau à l'ouest, la pierre à l'est) et cascade.
FLEURS = [MOD + n for n in ("scarlet_peony", "azure_orchid", "golden_chrysanthemum")]
fl_ = random.Random(21)
ng = noise(180, 6); nh = noise(181, 3)
def herbe(x, y, z): w.put(x, y, z, "moss_block" if ng[x + X, z] > .6 else "grass_block", **({} if ng[x + X, z] > .6 else {"snowy": "false"}))
def fleur(x, y, z, f): w.put(x, y, z, f, facing=fl_.choice(["north", "south", "east", "west"]))
def libre3(x, y, z): return w.get(x, y, z) is None and w.get(x, y + 1, z) is None


def massif(cx, cz, y, rx, rz, f, dens=.62, bord=True):
    """Massif arrondi : pierres basses autour, fleurs serrées au milieu, herbes sur les bords."""
    for x in range(int(cx - rx - 2), int(cx + rx + 3)):
        for z in range(int(cz - rz - 2), int(cz + rz + 3)):
            d = math.hypot((x - cx) / rx, (z - cz) / rz) + .45 * (nh[x + X, z] - .5)
            if d > 1.0 + 1.1 / min(rx, rz) or T(x, z) != y or not libre3(x, y + 1, z): continue
            if d > 1:
                if bord and rn(x, z * 3) > .3: w.put(x, y + 1, z, ("stone_slab", "andesite_slab", "mossy_cobblestone_slab")[int(rn(z, x) * 2.99)], **SL)
                continue
            herbe(x, y, z); q = fl_.random()
            if q < dens * (1.25 - d): fleur(x, y + 1, z, f)
            elif q < .8: w.put(x, y + 1, z, "fern" if fl_.random() < .4 else "short_grass")


def rocaille(cx, cz, y, r, h, seed, clair=False):
    """Rochers dressés : un grand et ses voisins, percés et moussus."""
    q = random.Random(seed); pics = [(cx, cz, r, h)] + [(cx + q.uniform(-1.6, 1.6) * r, cz + q.uniform(-1.3, 1.3) * r, r * q.uniform(.45, .7), h * q.uniform(.3, .6)) for _ in range(3)]
    for x in range(int(cx - 3 * r), int(cx + 3 * r) + 1):
        for z in range(int(cz - 3 * r), int(cz + 3 * r) + 1):
            for c in range(h + 2):
                v = max(1 - math.hypot(x - a - .5 * math.sin(c * .8 + seed), z - b) / (rr * (1 - .5 * c / hh) + .01) if c <= hh else -1 for a, b, rr, hh in pics) + .9 * (rn(x * 3 + c * 5, z * 3 - c * 7) - .5)
                if v > 0 and w.name(x, y + 1 + c, z) in (None, "short_grass", "fern"): w.put(x, y + 1 + c, z, "calcite" if clair and rn(x + c, z) > .45 else "moss_block" if rn(x, z + c) < .16 else "stone" if rn(x + c, z - c) > .5 else "andesite")


def jardin(k):
    """k = -1 : étang, pont en zigzag et pavillon. k = 1 : jardin sec, sable ratissé et pierres."""
    zone_ = lambda x, z: (math.hypot((k * x - 35) / 21, (z - 312) / 8.2) + .22 * (ng[x + X, z] - .5) < 1 or math.hypot((k * x - 47) / 8.5, (z - 293) / 15) + .22 * (ng[x + X, z] - .5) < 1) and not (abs(x) <= 37 and z <= 304) and abs(x) <= 55
    cel = [(x, z) for x in range(-56, 57) for z in range(276, 321) if x * k > 9 and zone_(x, z)]; S_ = set(cel)
    dedans = lambda x, z, n=1: all((x + a, z + b) in S_ for a in range(-n, n + 1) for b in range(-n, n + 1))
    for x, z in cel: herbe(x, L2, z) if dedans(x, z) else w.put(x, L2, z, "polished_andesite")
    if k < 0:
        eau_ = {(x, z) for x, z in cel if dedans(x, z, 2) and min(math.hypot((x + 33) / 12, (z - 312) / 5), math.hypot((x + 46) / 6, (z - 303) / 9)) + .5 * (nh[x + X, z] - .5) < 1}
        for x, z in eau_: w.put(x, L2 - 2, z, "tuff"); w.fill(x, L2 - 1, z, x, L2, z, "water", level="0")
        for x, z in cel:
            if (x, z) not in eau_ and any((x + a, z + b) in eau_ for a, b in N4): w.put(x, L2, z, "mossy_cobblestone" if rn(x, z) > .55 else "stone" if rn(x, z) > .3 else "moss_block")
        for x in range(-48, -18):                                          # pont en zigzag au ras de l'eau
            z = 312 + (0 if (x // 5) % 2 else 2)
            for zz in ([312, 313, 314, 315] if x % 5 == 0 else [z, z + 1]):
                if (x, zz) in eau_: w.put(x, L2 + 1, zz, "dark_oak_slab", **SL)
        s = Sub(-47, L2, 291)
        for u in (-3, 3):
            for v in (-3, 3): s.box(u, 1, v, u, 5, v, RED, axis="y")
        s.box(-3, 0, -3, 3, 0, 3, "dark_oak_planks"); s.box(-3, 6, -3, 3, 6, 3, "warped_planks"); tp = W.roof(s, -5, -5, 5, 5, 7, 8, lift=3, reach=4, start=.8); W.spire(s, max(tp.values()) + 1, False); lampe(s, 0, 5, 0)
        meuble(s, [(0, 1, 0, "tea_table", "north"), (-2, 1, 0, "meditation_cushion", "east"), (2, 1, 0, "meditation_cushion", "west")]); lieu("pavillon du jardin", -47, L2 + 1, 289)
        for x, z, r, h, sd in ((-22, 316, 2.6, 7, 3), (-41, 317, 2, 5, 4), (-52, 311, 2.2, 6, 5), (-25, 307, 1.4, 3, 6)): rocaille(x, z, L2, r, h, sd)
        for x, z in sorted(eau_):
            if fl_.random() < .07 and w.get(x, L2 + 1, z) is None: fleur(x, L2 + 1, z, MOD + "ink_lotus") if fl_.random() < .6 else w.put(x, L2 + 1, z, "lily_pad")
        for x, z, f in ((-17, 311, 0), (-50, 281, 1), (-43, 282, 0), (-30, 319, 1), (-53, 299, 0)): massif(x, z, L2, 3, 2.4, FLEURS[f], bord=False)
        pine(-14, L2, 316, 8); great_tree(-52, L2, 305, 9, 5, 1.05, "cherry_leaves", "cherry_wood", 77, low=3)
    else:
        ps = [(22, 314, 2.2, 5, 11), (33, 309, 1.6, 3, 12), (43, 315, 2.6, 7, 13), (47, 300, 1.7, 4, 14), (45, 286, 2.2, 5, 15)]
        for x, z in cel:
            if not dedans(x, z): continue
            d, r = min((math.hypot(x - a, z - b), c) for a, b, c, *_ in ps); w.put(x, L2, z, "moss_block" if d < r + 1.6 + .8 * nh[x + X, z] else "white_concrete_powder" if int(d - r if d < r + 6 else z * .5) % 2 else "calcite")
        for a, b, r, h, sd in ps: rocaille(a, b, L2, r, h, sd, True)
        great_tree(52, L2, 309, 10, 6, 1.05, "cherry_leaves", "cherry_wood", 91, low=4)
        s = Sub(16, L2, 309); meuble(s, [(0, 1, 0, "guqin_table", "south"), (0, 1, 2, "meditation_cushion", "north"), (3, 1, 1, "floor_lamp", "north")])
        for x, z, f in ((15, 315, 2), (52, 292, 0), (51, 280, 2), (31, 318, 2)): massif(x, z, L2, 3, 2, FLEURS[f], bord=False)
        lieu("jardin sec", 28, L2 + 1, 312)


jardin(-1); jardin(1)
for k in (-1, 1):                                                         # fleurs ailleurs, par taches
    massif(k * 11, 175, L1, 2.4, 4, FLEURS[0]); massif(k * 24, 236, L2, 3.4, 2.4, FLEURS[2]); massif(k * 24, 246, L2, 3, 2.2, FLEURS[0 if k < 0 else 1])
for x, z, f in ((-83, 252, 0), (-80, 261, 1), (-84, 268, 2), (-78, 226, 1), (-82, 218, 0), (84, 258, 2), (80, 222, 0)): massif(x, z, WG if x < 0 else EG, 4.2, 2.8, FLEURS[f], .7)
for x, z, f in ((-19, 388, 2), (19, 388, 2), (-18, 408, 1), (18, 408, 1)): massif(x, z, LS, 3.4, 2.6, FLEURS[f])
for x, z in ((-20, 393), (20, 405), (-13, 413)): herbe(x, LS, z); pine(x, LS, z, 7)

# ---------------------------------------------------------------- cascade : deux chutes, un filet large et un filet mince
YA, YB, ZA = 82, 61, 352
roc = lambda x, y, z: "moss_block" if rn(x + y * 3, z) < .12 else "mossy_cobblestone" if rn(x, z + y * 2) < .2 else "stone" if rn(x + y, z - y) > .5 else "andesite"
def plein_(x, y, z): n = w.name(x, y, z); return bool(n) and n not in ("water", "short_grass", "fern") and not n.endswith("_leaves")
for x in range(-66, -38):                                                 # la niche où tombe l'eau, creusée dans la falaise
    for y in range(YB - 1, YA + 12):
        for z in range(338, ZA + 1):
            if math.hypot((x + 51.5) / (7.5 + 3 * rn(y, x)), (z - 344) / 8.5) + .4 * (rn(x + y, z + 2 * y) - .5) < 1: w.put(x, y, z, None)
def masse(cx, cy, cz, rx, ry, rz, garde=lambda x, y, z: True):
    for x in range(int(cx - rx - 2), int(cx + rx + 3)):
        for y in range(int(cy - ry - 2), int(cy + ry + 3)):
            for z in range(int(cz - rz - 2), int(cz + rz + 3)):
                if garde(x, y, z) and ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2 + .7 * (rn(x * 2 + y, z * 2 - y) - .5) < 1: w.put(x, y, z, roc(x, y, z))
masse(-51.5, YA - 14, ZA + 5, 11, 20, 5.2); masse(-51.5, YB - 9, 350.5, 10, 11, 6.5, lambda x, y, z: y <= YB)      # paroi derrière l'eau, puis corniche
masse(-51.5, YB - 3, 347.5, 8, 5, 4, lambda x, y, z: y <= YB and z > 343); masse(-59.5, YA - 6, 350, 3, 10, 4); masse(-44, YA - 9, 350, 3, 12, 4); masse(-49.6, YA - 3, 351, 1.4, 6, 2.2)
bassin = [(x, z) for x in range(-58, -44) for z in range(344, 352) if math.hypot((x + 51.5) / 5.6, (z - 348) / 3.2) + .3 * (rn(x, z) - .5) < 1]
for x, z in bassin: w.fill(x, YB - 2, z, x, YB - 2, z, "stone"); w.fill(x, YB - 1, z, x, YB, z, "water", level="0"); w.fill(x, YB + 1, z, x, YB + 6, z, None)
def chute(x, z, haut_, bas):
    """Une colonne d'eau : la source est derrière, posée sur la roche."""
    w.put(x, haut_ - 1, z + 1, roc(x, haut_, z)); w.put(x, haut_, z + 1, "water", level="0"); w.fill(x, haut_ + 1, z, x, haut_ + 4, z + 1, None); w.fill(x, bas, z, x, haut_, z, "water", level="8")
HAUTES = {-55: 0, -54: 1, -53: 1, -52: 0, -47: 0}
for x, a in HAUTES.items():
    zc = next((z for z in range(ZA - a, 340, -1) if not plein_(x, YB + 9, z) and not plein_(x, YB + 4, z)), ZA - 2)
    HAUTES[x] = zc; chute(x, zc, YA - (x == -47) * 3, YB + 1)
    for z in range(min(zc, 349), zc + 1): w.put(x, YB - 1, z, "stone"); w.put(x, YB, z, "water", level="0")
RU = {}                                                                   # ruisseau du plateau : il serpente depuis une petite mare
for z in range(ZA - 2, ZA + 17):
    cx = -53.5 + 2.6 * math.sin((z - ZA) / 3.6) * min(1, max(0, z - ZA) / 5); r = 1.7 + .5 * math.sin(z) + (3 if z > ZA + 13 else 0)
    for x in range(-64, -42):
        if abs(x - cx) <= r and z > HAUTES.get(x, ZA) + 1: RU[x, z] = YA
RU.update({(x, z): YA - 3 for x in (-47,) for z in range(HAUTES[-47] + 1, HAUTES[-47] + 3)})
for (x, z), y in RU.items(): w.put(x, y - 1, z, "gravel" if rn(x, z) > .5 else "stone"); w.put(x, y, z, "water", level="0"); w.fill(x, y + 1, z, x, y + 9, z, None)
MARE = [(x, z) for x in range(-63, -41) for z in range(330, 349) if math.hypot((x + 52) / 8.8, (z - 340) / 7.6) + .35 * (nh[x + X, z] - .5) < 1]
for x, z in MARE: w.fill(x, GO + 1, z, x, L3 - 11, z, None); w.put(x, GO - 3, z, "tuff"); w.fill(x, GO - 2, z, x, GO, z, "water", level="0")
for x, dz in ((-55, 0), (-54, 0), (-53, 1), (-49, 0)):                   # seconde chute, depuis le bord du bassin
    z = 343 - dz
    for zz in range(z + 1, 348): w.put(x, YB - 1, zz, "stone"); w.put(x, YB, zz, "water", level="0")
    w.fill(x, YB + 1, z, x, YB + 3, z, None); w.fill(x, GO + 1, z, x, YB, z, "water", level="8"); w.fill(x, GO - 2, z, x, GO, z, "water", level="0"); w.put(x, GO - 3, z, "tuff")
for x, z, r, h, sd in ((-59, 344, 2, 4, 31), (-46, 345, 2.2, 5, 32), (-51, 346, 1.3, 2, 33), (-60, 334, 1.6, 2, 34)): rocaille(x, z, GO, r, h, sd)
for _ in range(3):                                                        # toute source garde sa berge
    for x, y, z in (np.argwhere(np.isin(w.a, [i for i, p in enumerate(w.palette) if p and p[0] == "water" and dict(p[1]).get("level") == "0"])) + [-X, Y0, 0]).tolist():
        if not (-70 < x < -36 and 325 < z < 372): continue
        for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0)):
            if not plein_(x + a, y + b, z + c) and w.name(x + a, y + b, z + c) != "water": w.put(x + a, y + b, z + c, roc(x + a, y + b, z + c))
