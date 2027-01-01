# Un arbre pâle comme l'os serre un vrai coeur : ventricules, oreillettes, aorte. L'escalier monte dans le tronc jusque dans les cavités.
F0, FT, FC, PAS, FI0 = 13, 89, 109, 23.2, .35                             # sol du bas, salle du trône, chambre ; montée par tour ; départ de l'escalier
veine = lambda x, y, z: abs(math.sin(x * .23 + math.sin(y * .17) * 2.1 + z * .11) + math.sin(z * .29 - y * .13 + math.sin(x * .19) * 1.7)) < .16
def chair(x, y, z):
    if veine(x, y, z): return "red_concrete"
    q = rn(x * 2 + y, z * 2 - y); return "crimson_hyphae" if q < .4 else "nether_wart_block" if q < .85 else "red_terracotta"
def ecorce(x, y, z):
    """Bois mort et pâle, à grain vertical, plus sombre au pied."""
    g = math.sin(math.atan2(z - AZ, x - AX) * 17 + math.sin(y * .11) * 2); q = rn(x * 2 + y // 3, z * 2 - y // 4)
    if y < 26 and q > (y - 12) / 16: return "crimson_hyphae" if q < .8 else "nether_wart_block"
    return "light_gray_terracotta" if g < -.86 else "bone_block" if q < .4 else "stripped_birch_wood" if q < .72 else "calcite" if q < .9 else "white_terracotta"
def met(x, y, z, n): w.put(x, y, z, n, **({"axis": "y"} if n.endswith(("hyphae", "bone_block", "_wood")) else {}))
def boule(x, y, z, r, n, garde=False):
    k = int(r + 1); rx, ry, rz = round(x), round(y), round(z)
    for a in range(-k, k + 1):
        for b in range(-k, k + 1):
            for c in range(-k, k + 1):
                if a * a + b * b + c * c <= r * r + .2 and ry + b >= Y0 and not (garde and w.get(rx + a, ry + b, rz + c)): met(rx + a, ry + b, rz + c, n(rx + a, ry + b, rz + c) if callable(n) else n)
def tube(pts, r0, r1, n, garde=False):
    """Un tube courbe (Bézier) qui s'affine."""
    P = np.array(pts, float); L_ = sum(math.dist(a, b) for a, b in zip(pts, pts[1:])); m = int(L_ / max(.7, min(r0, r1) * .5)) + 2
    for i in range(m + 1):
        t = i / m; Q_ = P.copy()
        while len(Q_) > 1: Q_ = Q_[:-1] * (1 - t) + Q_[1:] * t
        boule(*Q_[0], r0 + (r1 - r0) * t, n, garde)
    return Q_[0]
phi = lambda x, z: math.atan2(-(z - AZ), -(x - AX)) % (2 * math.pi)       # 0 = ouest, puis nord, est, sud
part("crane.py")
# ---- racines, puis tronc
ar = random.Random(3)
for i in range(11):
    a = i * 2 * math.pi / 11 + ar.uniform(-.15, .15); e, f = math.cos(a), math.sin(a); l = ar.uniform(30, 40)
    if min(abs((a - math.radians(k) + math.pi) % (2 * math.pi) - math.pi) for k in (180, 135, 225, 45, 315)) < .24: continue
    tube([(AX + e * 13, 32, AZ + f * 13), (AX + e * 21, 17, AZ + f * 21), (AX + e * (l - 8), 17, AZ + f * (l - 8)), (AX + e * l, 8, AZ + f * l)], 4.8, 1.6, ecorce)
for y in range(F0 - 6, FT + 12):
    for x in range(AX - 34, AX + 35):
        for z in range(AZ - 34, AZ + 35):
            r = math.hypot(x - AX, z - AZ); a = phi(x, z); R = 16.8 + 9 * math.exp(-(y - F0) / 7) * (.55 + .45 * math.sin(5 * a + 1.2)) + 1.2 * math.sin(7 * a + y * .11)
            if r < R and (y >= F0 or r < 24): met(x, y, z, ecorce(x, y, z) if r > 14.4 else chair(x, y, z) if r > 12.6 else "red_nether_bricks")
for i in range(7):                                                        # les veines montent de la rivière vers le coeur, en s'enroulant
    a = i * .9 + .5; tube([(AX + (26 - 9.4 * min(1, k / 3)) * math.cos(a + k * .16), F0 + k * 8.6, AZ + (26 - 9.4 * min(1, k / 3)) * math.sin(a + k * .16)) for k in range(10)], 1.5, 1.1, lambda x, y, z: "red_concrete" if rn(x + y, z) < .5 else "nether_wart_block")

# ---- le coeur, en volumes d'anatomie : la pointe en bas à droite quand on arrive par la rivière
VG, VD_, OD, OG = ((50, 104, AZ + 2), (45, 50, AZ + 25), 31, 8), ((44, 99, AZ - 16), (42, 62, AZ + 8), 23, 9), ((53, 122, AZ - 25), 17), ((63, 124, AZ + 20), 16)
CX0, CX1, CY0, CY1, CZ0, CZ1 = 6, 98, 34, 150, AZ - 56, AZ + 60
_P = np.meshgrid(np.arange(CX0, CX1), np.arange(CY0, CY1), np.arange(CZ0, CZ1), indexing="ij"); _P = [p.astype(float) for p in _P]
sVG, sVD = _cap(_P, *VG), _cap(_P, *VD_); sV = _smin(sVG, sVD, 3.5)
sO = np.minimum(np.minimum(_ell(_P, OD[0], (15, 15, 17)), _ell(_P, OG[0], (15, 14, 17))), np.minimum(_cap(_P, (44, 120, AZ - 26), (32, 114, AZ - 14), 9, 5), _cap(_P, (52, 121, AZ + 27), (34, 116, AZ + 26), 7, 4.5)))
SD = _smin(sV, sO, 3); SD += .5 * np.sin(_P[1] * .5 + _P[2] * .35 + _P[0] * .2)        # légers plis du muscle
def sd(x, y, z): i, j, k = x - CX0, y - CY0, z - CZ0; return SD[i, j, k] if 0 <= i < SD.shape[0] and 0 <= j < SD.shape[1] and 0 <= k < SD.shape[2] else 99.
EP = 4.2                                                                   # épaisseur de la paroi
def dseg(z, y, pts):
    """Distance, vue de face, à une ligne brisée ; la largeur diminue vers le bout."""
    best = 99.
    for (a, b), (c, d) in zip(pts, pts[1:]):
        l = (c - a) ** 2 + (d - b) ** 2; t_ = max(0, min(1, ((z - a) * (c - a) + (y - b) * (d - b)) / l)); best = min(best, math.hypot(z - a - t_ * (c - a), y - b - t_ * (d - b)))
    return best
CORO = [([(AZ + 2, 118), (AZ - 1, 104), (AZ + 7, 84), (AZ + 17, 64), (AZ + 24, 50)], 1.6), ([(AZ, 100), (AZ + 14, 92), (AZ + 23, 78), (AZ + 27, 66)], 1.1), ([(AZ + 3, 92), (AZ - 8, 82), (AZ - 6, 70)], .9), ([(AZ - 2, 112), (AZ - 20, 108), (AZ - 32, 96), (AZ - 28, 80)], 1.4), ([(AZ - 24, 104), (AZ - 20, 90), (AZ - 9, 78)], .9), ([(AZ + 4, 114), (AZ + 22, 109), (AZ + 32, 98), (AZ + 30, 84)], 1.3), ([(AZ + 26, 104), (AZ + 20, 92), (AZ + 23, 82)], .8)]
VEIN = [([(AZ + 5, 116), (AZ + 3, 104), (AZ + 11, 84), (AZ + 20, 65)], 1.), ([(AZ - 8, 113), (AZ - 26, 104), (AZ - 34, 90)], .9)]
def muscle(x, y, z):
    i, j, k = x - CX0, y - CY0, z - CZ0; a, b, c = sVG[i, j, k], sVD[i, j, k], sO[i, j, k]; q = rn(x * 2 + y, z * 2 - y); face_ = x < 54
    if face_:
        for p, r in CORO:
            if dseg(z, y, p) < r: return "redstone_block" if q < .25 else "red_wool"
        for p, r in VEIN:
            if dseg(z, y, p) < r: return "purple_terracotta" if q < .7 else "blue_terracotta"
    sil = min(abs(a - b), 9) if c > 4 else 9; gr = 2.6 + 2.6 * q
    if sil < gr * .8 or abs(c - min(a, b)) < gr or face_ and min(dseg(z, y, p) - r for p, r in CORO) < 1.4 * q + .3: return "smooth_sandstone" if q < .45 else "white_terracotta" if q < .8 else "pink_terracotta"         # la graisse suit les sillons
    fib = math.sin((y + z * (.8 if a < b else -.6)) * .55 + math.sin(x * .3))
    if c < min(a, b): return "pink_terracotta" if fib > .55 else "crimson_hyphae" if q < .35 else "red_terracotta"
    return "red_wool" if fib > .6 else "red_concrete" if fib > -.3 or q < .3 else "nether_wart_block"
# branches et gros vaisseaux d'abord : le coeur se creuse ensuite, rien n'entre dans les salles
for pts, r0, r1 in (([(AX, 50, AZ - 13), (AX - 2, 74, AZ - 48), (AX - 6, 112, AZ - 52), (AX + 2, 152, AZ - 34)], 7, 4.6), ([(AX, 50, AZ + 13), (AX - 2, 72, AZ + 52), (AX - 4, 112, AZ + 54), (AX + 4, 154, AZ + 36)], 7, 4.6),
                    ([(AX + 13, 84, AZ), (AX + 32, 112, AZ - 4), (AX + 26, 142, AZ), (AX + 8, 170, AZ + 2)], 12, 7), ([(AX + 10, 78, AZ - 12), (AX + 26, 104, AZ - 38), (AX + 12, 140, AZ - 40), (AX + 6, 164, AZ - 14)], 6, 4), ([(AX + 10, 78, AZ + 12), (AX + 28, 104, AZ + 40), (AX + 14, 140, AZ + 42), (AX + 6, 164, AZ + 16)], 6, 4),
                    ([(AX - 12, 42, AZ - 11), (AX - 46, 50, AZ - 26), (AX - 50, 80, AZ - 32), (AX - 41, 98, AZ - 26)], 5, 1.2), ([(AX - 11, 40, AZ + 12), (AX - 40, 38, AZ + 34), (AX - 48, 70, AZ + 44), (AX - 38, 92, AZ + 34)], 5, 1.2)):
    tube(pts, r0, r1, ecorce)
# les gros vaisseaux
rouge_v = lambda x, y, z: "red_wool" if rn(x + y, z - y) < .45 else "red_concrete" if (x + y * 2 + z) % 9 else "pink_terracotta"
bleu_v = lambda x, y, z: "purple_terracotta" if rn(x + y, z - y) < .6 else "blue_terracotta" if rn(z, x + y) < .35 else "magenta_terracotta"
tube([(52, 120, AZ + 2), (46, 146, AZ - 6), (52, 164, AZ + 4), (74, 160, AZ + 20), (82, 126, AZ + 24)], 8.6, 6.4, rouge_v)
tube([(38, 110, AZ + 4), (32, 128, AZ + 8), (42, 140, AZ + 20), (56, 138, AZ + 40)], 7.4, 4.6, bleu_v); tube([(38, 128, AZ + 9), (52, 138, AZ - 8), (62, 136, AZ - 36)], 5.6, 4.2, bleu_v)
tube([(54, 128, AZ - 26), (56, 146, AZ - 30), (62, 166, AZ - 26)], 6.6, 5, bleu_v); tube([(60, 112, AZ - 30), (72, 96, AZ - 26), (76, 70, AZ - 12)], 5.4, 5, bleu_v)

PEAU = {}                                                                 # la couche du dehors : elle n'est pas posée, elle bat (voir vivant.py)
for i, j, k in np.argwhere(SD < 1.3).tolist():
    x, y, z = i + CX0, j + CY0, k + CZ0; s_ = SD[i, j, k]
    if s_ < -EP:
        creux = -(s_ + EP); vo = FT + 7
        if y <= FT: met(x, y, z, "red_nether_bricks" if y < FT else "bone_block" if creux < 1.2 else "polished_granite" if (x // 3 + z // 3) % 2 else "red_nether_bricks")
        elif y < FC: met(x, y, z, chair(x, y, z)) if y >= FC - 1 or y > vo and creux < 8 * ((y - vo) / (FC - 1 - vo)) ** 2 else w.put(x, y, z, None)      # le plafond est une voûte, pas une dalle
        elif y == FC: w.put(x, y, z, "crimson_planks" if (x + z) % 5 else "stripped_crimson_stem", **({} if (x + z) % 5 else {"axis": "x"}))
        else: w.put(x, y, z, None)
    elif s_ < -1.3: met(x, y, z, "shroomlight" if rn(x * 5 + y, z * 3 - y) < .035 and s_ < -3 else chair(x, y, z))
    elif s_ < 0: PEAU[x, y, z] = muscle(x, y, z)
    elif x < 54 and min(dseg(z, y, p) - r for p, r in CORO + VEIN) < 0: PEAU[x, y, z] = muscle(x, y, z)          # les coronaires en relief

# ---- l'escalier : une rampe large de six blocs qui tourne autour de l'aorte, du sol à la chambre du chef
def marche(x, z, k): return F0 + PAS * (phi(x, z) + 2 * math.pi * k - FI0) / (2 * math.pi)
FIN = (FC - F0) / PAS * 2 * math.pi + FI0; PHT = ((FT - F0) / PAS * 2 * math.pi + FI0) % (2 * math.pi); PHC = FIN % (2 * math.pi)
ec_ = lambda a, b: abs((a - b + math.pi) % (2 * math.pi) - math.pi)
COL = [(x, z, math.hypot(x - AX, z - AZ), phi(x, z)) for x in range(AX - 19, AX + 20) for z in range(AZ - 19, AZ + 20)]
for x, z, r, a in COL:                                                    # le puits, qui s'évase en arrivant dans le coeur
    for y in range(F0 + 1, FC + 7):
        ri = 12.6 + (4.6 * smooth((y - FT + 13) / 13) if y <= FT else 0)
        if 5.5 < r < ri and (y <= FT or r < 12.6): w.put(x, y, z, None)
        elif ri <= r < ri + 1.6 and FT - 14 < y <= FT and w.get(x, y, z): met(x, y, z, "bone_block" if y == FT else "red_wool" if math.sin(a * 11 + y * .3) > .55 else "nether_wart_block")
        elif r <= 5.5: met(x, y, z, "shroomlight" if rn(x * 5 + y, z * 5 - y) < .1 and r > 4.4 else "nether_wart_block" if not veine(x * 2, y, z * 2) else "red_concrete")
    if 5.5 < r < 12.6: met(x, F0, z, "polished_granite" if r < 11.6 else "bone_block")
    elif r <= 5.5: met(x, F0, z, "nether_wart_block")
for x, z, r, a in COL:                                                    # trois valves au bord du puits ; l'escalier débouche sur la première
    for v in range(3):
        e = ec_(a, PHT + v * 2.0944 + (.32 if v == 0 else 0))
        if v == 0 and 12.4 <= r < 17.6 and e < .72: w.put(x, FT, z, "red_nether_bricks" if e < .6 else "smooth_quartz"); w.put(x, FT - 1, z, "nether_wart_block")
        elif v and 13 + 9 * e * e <= r < 17.6 and e < .75: y = FT - round((17.6 - r) * .55); met(x, y, z, "pink_terracotta" if r < 14.4 + 9 * e * e else "red_wool"); met(x, y - 1, z, "nether_wart_block")
MARCHES = []
for x, z, r, a in COL:
    if not 5.5 < r < 12.6: continue
    for k in range(6):
        if a + 2 * math.pi * k < FI0 or a + 2 * math.pi * k > FIN: continue
        h2 = int(round(marche(x, z, k) * 2)); y = h2 // 2; bord_ = r > 11.6 and y > FT - 14 or r < 6.4
        w.fill(x, y + 1, z, x, y + 6, z, None); w.put(x, y - 1, z, "crimson_planks"); met(x, y, z, "bone_block" if bord_ else "red_nether_bricks" if (int(a * 9)) % 2 else "nether_bricks")
        if bord_ and r > 11.6: w.put(x, y + 1, z, "nether_brick_fence", waterlogged="false") if not (ec_(a, PHT + .32) < .72 and abs(y - FT) < 4) else w.put(x, y + 1, z, "red_nether_brick_slab", **SL) if h2 % 2 else None
        elif h2 % 2: w.put(x, y + 1, z, "red_nether_brick_slab", **SL)
        MARCHES.append((x, y, z))
for i in range(0, 80):                                                    # veilleuses dans la paroi, le long de la montée
    a = FI0 + i * .33; y = F0 + PAS * (a - FI0) / (2 * math.pi)
    if y < FT - 15: w.put(round(AX - 13.4 * math.cos(a)), round(y) + 4, round(AZ - 13.4 * math.sin(a)), "shroomlight")
for x, z, r, a in COL:                                                    # à l'étage, un palier au bout de l'escalier, le reste du puits reste ouvert
    if 5.5 < r < 12.6 and (a - PHC) % (2 * math.pi) < 1.25: w.put(x, FC, z, "crimson_planks"); w.put(x, FC - 1, z, "nether_wart_block")
_open = lambda x, z, y: w.get(x, y, z) is None and w.get(x, y - 1, z) is None
for y, r0, r1 in ((FT, 17.2, 18.4), (FC, 12.4, 13.6)):
    for x, z, r, a in COL:
        if r0 <= r < r1 and vide(x, y + 1, z) and w.get(x, y, z) and any(_open(x + p, z + q, y) for p, q in N4) and not (y == FT and ec_(a, PHT + .32) < .7): w.put(x, y + 1, z, "nether_brick_fence", waterlogged="false")
        if y == FC and 11 < r < 12.6 and w.get(x, y, z) and vide(x, y + 1, z) and any(_open(x + p, z + q, y) for p, q in N4) and (a - PHC) % (2 * math.pi) > .5: w.put(x, y + 1, z, "nether_brick_fence", waterlogged="false")
def ouvre(x0, x1, y0, y1, z0, z1): w.fill(x0, y0, z0, x1, y1, z1, None)
# ---- grande porte, à l'ouest : une bouche bordée de crocs
ouvre(AX - 34, AX - 12, F0 + 1, F0 + 7, AZ - 3, AZ + 3); w.fill(AX - 25, F0, AZ - 3, AX - 12, F0, AZ + 3, "polished_granite")
for z in range(AZ - 3, AZ + 4):
    n = 2 if z % 2 else 1
    for c in range(n): w.put(AX - 19, F0 + 7 - c, z, "pointed_dripstone", thickness="tip" if c == n - 1 else "frustum", vertical_direction="down", waterlogged="false")
    if not w.get(AX - 19, F0 + 8, z): w.put(AX - 19, F0 + 8, z, "bone_block", axis="y")
for sg in (-1, 1): tube([(AX - 24, F0, AZ + sg * 5), (AX - 27, F0 + 9, AZ + sg * 6), (AX - 22, F0 + 14, AZ)], 1.6, .8, "bone_block")
lieu("porte de l'arbre", AX - 14, F0 + 1, AZ); lieu("salle du trône", AX - 20, FT + 1, AZ - 4)
# ---- ponts-artères : une branche épaisse, un chemin plat dessus
def bras(sg, k, cible, yc):
    a = math.pi / 2 if sg < 0 else 3 * math.pi / 2; ya = round(F0 + PAS * (a + 2 * math.pi * k - FI0) / (2 * math.pi)); z0, z1 = AZ + sg * 11, cible[1]; n = abs(z1 - z0)
    for i in range(0, n + 1):
        z = z0 + sg * i; h2 = round(2 * (ya + (yc - ya) * min(1, i / (n - 3)))); y = h2 // 2; r = 5.2 - 1.2 * math.sin(math.pi * i / n)
        if 7 < i < n - 2: boule(AX + .6 * math.sin(i / 7), y - r + .4, z, r, ecorce if i < n * .55 else chair)
    for i in range(0, n + 1):
        z = z0 + sg * i; h2 = round(2 * (ya + (yc - ya) * min(1, i / (n - 3)))); y = h2 // 2
        ouvre(AX - 3, AX + 3, y + 1, y + 6, z, z)
        for u in range(-3, 4):
            met(AX + u, y, z, "bone_block" if abs(u) == 3 else "red_nether_bricks" if rn(u * 7, z) < .8 else "nether_wart_block"); w.put(AX + u, y - 1, z, "crimson_planks") if w.get(AX + u, y - 1, z) is None else None
            if abs(u) == 3: w.put(AX + u, y + 1, z, "nether_brick_fence", waterlogged="false") if 8 < i < n - 3 else None
            elif h2 % 2: w.put(AX + u, y + 1, z, "red_nether_brick_slab", **SL)
        if i > 9 and i % 11 == 0 and i < n - 5:                            # une côte au-dessus du chemin
            tube([(AX - 4, y, z), (AX - 7, y + 9, z), (AX, y + 12, z), (AX + 7, y + 9, z), (AX + 4, y, z)], 1, 1, "bone_block"); w.put(AX, y + 7, z, "shroomlight")
    lieu("pont-artère", AX, yc + 1, z1); lieu("pont-artère, côté tronc", AX, ya + 1, z0 + sg * 5)
bras(-1, 1, PIED_N, YN); bras(1, 0, PIED_S, YS)

# ---- les branches serrent le coeur comme des doigts, puis portent la couronne
def feuillage(x, y, z, R, seed):
    q = random.Random(seed); k = int(R) + 1
    for a in range(-k, k + 1):
        for b in range(-k, k + 1):
            for c in range(-int(R * .5) - 1, int(R * .5) + 2):
                e = (a * a + b * b) / (R * R) + (c / (R * .5)) ** 2
                if .45 < e < .86 + .3 * rn(round(x) + a, round(z) + b + c):
                    p = round(x) + a, round(y) + c, round(z) + b
                    if p[1] <= TOP and w.get(*p) is None: (w.put(*p, "nether_wart_block") if q.random() < .12 else leaf(*p, "mangrove_leaves")) if q.random() < .97 else w.put(*p, "shroomlight")
    boule(x, y - R * .1, z, R * .3, ecorce, True)
cr = random.Random(8); fe = []
for i in range(15):
    a = i * 2 * math.pi / 15 + cr.uniform(-.18, .18); l = cr.uniform(38, 66); h = cr.uniform(168, 194); e, f = math.cos(a), math.sin(a)
    b = tube([(AX + 6, 160, AZ), (AX + e * l * .45, 170, AZ + f * l * .45), (AX + e * l * .8, h - 10, AZ + f * l * .8), (AX + e * l, h, AZ + f * l)], 4, 1.3, ecorce); fe.append((*b, cr.uniform(13, 18)))
    p2 = (AX + e * l * .6 + cr.uniform(-7, 7), h - cr.uniform(0, 7), AZ + f * l * .6 + cr.uniform(-7, 7)); fe.append((*p2, cr.uniform(11, 14))); tube([(AX + e * l * .45, 170, AZ + f * l * .45), p2], 1.8, 1, ecorce)
tube([(AX + 6, 160, AZ), (AX + 8, 186, AZ), (AX, 202, AZ + 4)], 5, 1.6, ecorce); fe += [(AX, 204, AZ + 4, 17), (AX + 14, 198, AZ - 12, 14)]
for i, p in enumerate(fe): feuillage(*p, i)
def cime(x, z): return int(H[max(0, min(2 * X, x + X)), max(0, min(Z1, z))])
ARTERES = []                                                              # les grandes artères tiennent le coeur aux falaises ; une onde les parcourt (vivant.py)
for dep_, dx, sg in (((56, 132, AZ - 30), -62, -1), ((60, 134, AZ - 32), 20, -1), ((66, 124, AZ - 36), 76, -1), ((44, 132, AZ + 30), -58, 1), ((60, 136, AZ + 38), 26, 1), ((70, 118, AZ + 36), 70, 1)):
    zz = ZC(AX + dx) + sg * (float(larg(AX + dx)) + 27); yy_ = cime(AX + dx, round(zz)) - 5
    pts = [dep_, (AX + dx * .4, 104, AZ + sg * 66), (AX + dx, yy_ + 18, zz - sg * 16), (AX + dx, yy_ - 8, zz)]; ARTERES.append((pts, 3.2)); tube(pts, 1.6, 1.6, "nether_wart_block", True)

# ---- salle du trône
dedans = lambda x, y, z: sd(x, y, z) < -EP
tx = next(x for x in range(CX0, 60) if dedans(x, FT + 4, AZ - 4)); TZ_ = AZ - 4
for u in range(0, 7):
    for z in range(TZ_ - 5, TZ_ + 6):
        if u < 5 and abs(z - TZ_) <= 5 - (u > 3): w.put(tx + u, FT + 1, z, "bone_block", axis="y") if u < 4 else w.put(tx + u, FT + 1, z, "smooth_quartz_slab", **SL)
w.put(tx + 2, FT + 2, TZ_, MOD + "demon_throne", facing="east")
for z in (-4, 4): w.put(tx + 2, FT + 2, TZ_ + z, MOD + "blood_brazier", facing="east", lit="true"); w.put(tx + 8, FT + 1, TZ_ + z * 2, MOD + "demon_statue", facing="east") if vide(tx + 8, FT + 1, TZ_ + z * 2, 3) else None
for i in range(-3, 4): tube([(tx + 1, FT + 2, TZ_ + i * 1.5), (tx - 1, FT + 9, TZ_ + i * 2.6), (tx + 5, FT + 15, TZ_ + i * 3)], .8, .5, "bone_block")                  # les os s'ouvrent en éventail derrière le trône
for x in range(tx + 5, AX - 17):
    for z in range(TZ_ - 1, TZ_ + 2):
        if vide(x, FT + 1, z) and w.get(x, FT, z): w.put(x, FT + 1, z, "red_carpet")
def meuble_c(y, items):
    for x, z, n, f in items:
        while not dedans(x, y + 1, z) and x < AX: x += 1
        if vide(x, y + 1, z) and w.get(x, y, z): w.put(x, y + 1, z, MOD + n, facing=f, **({"lit": "true"} if n in ("blood_brazier", "blood_candles", "skull_lantern") else {}))
meuble_c(FT, [(tx + 9 + i * 2, TZ_ + s_, "blood_cushion", "west") for i in range(3) for s_ in (-4, 4)] + [(40, AZ - 24, "bone_weapon_rack", "south"), (46, AZ - 26, "blood_brazier", "south"), (44, AZ + 24, "bone_weapon_rack", "north"), (50, AZ + 27, "blood_brazier", "north"), (54, AZ + 26, "war_drum", "north"), (52, AZ - 26, "soul_jar", "south")])
for y0, y1 in ((FT, FC - 4), (FC, FC + 22)):                               # des tendons le long de la paroi, des lustres
    for i in range(12):
        a = (i + .5) * math.pi / 6; e, f = math.cos(a), math.sin(a)
        for y in range(y0 + 1, y1 + 1):
            r = next((r for r in np.arange(44, 14, -.5) if dedans(round(50 + e * r), y, round(AZ + 2 + f * r)) and w.get(round(50 + e * r), y, round(AZ + 2 + f * r)) is None), None)
            if r and math.hypot(50 + e * r - AX, AZ + 2 + f * r - AZ) > 19: boule(50 + e * (r + .6), y, AZ + 2 + f * (r + .6), .7, "bone_block" if y % 7 else "pink_terracotta")
    for i in range(12):
        a = i * math.pi / 6; x, z = round(AX + 21 * math.cos(a)), round(AZ + 21 * math.sin(a))
        if dedans(x, y0 + 2, z) and vide(x, y0 + 2, z): yt = next((y for y in range(y0 + 3, y0 + 40) if w.get(x, y, z)), None); (w.fill(x, y0 + 7, z, x, yt - 1, z, "chain", axis="y", waterlogged="false"), w.put(x, y0 + 6, z, MOD + "palace_lantern", facing="south")) if yt and yt > y0 + 8 else None
# ---- chambre du chef : le lit au-dessus du trône, l'étude au nord, les armes au sud
cx_ = next(x for x in range(CX0, 60) if dedans(x, FC + 3, AZ - 3)) + 8
for x in range(cx_ - 7, cx_ + 6):
    for z in range(AZ - 9, AZ + 4):
        q = ((x - cx_ + 1) / 5.6) ** 2 + ((z - AZ + 3) / 5.4) ** 2
        if q < 1 and vide(x, FC + 1, z) and w.get(x, FC, z): w.put(x, FC + 1, z, "red_carpet" if q < .55 else "black_carpet")
for u in (0, 1): D.lit(Sub(cx_ - 1 + u, FC, AZ - 4, 0), 0, 1, 0, "south")
meuble_c(FC, [(cx_ - 4, AZ - 2, "blood_candles", "east"), (cx_ + 3, AZ - 2, "blood_candles", "west"), (40, AZ - 22, "scroll_rack", "south"), (43, AZ - 23, "forbidden_tome", "south"), (46, AZ - 24, "scroll_rack", "south"), (49, AZ - 25, "scroll_rack", "south"), (44, AZ - 17, "tea_table", "south"), (44, AZ - 16, "blood_cushion", "north"), (42, AZ + 22, "bone_weapon_rack", "north"), (46, AZ + 24, "bone_weapon_rack", "north"), (50, AZ + 26, "demon_mask", "north"), (46, AZ + 17, "war_table", "north"), (56, AZ + 24, "pill_shelf", "north"), (60, AZ - 24, "soul_jar", "south"), (54, AZ - 26, "blood_altar", "south"), (30, AZ + 10, "demon_statue", "east")])
for z in list(range(AZ - 13, AZ - 11)) + list(range(AZ + 10, AZ + 12)):    # deux paravents d'os séparent la chambre
    for x in range(26, 42):
        if dedans(x, FC + 1, z) and vide(x, FC + 1, z) and z in (AZ - 13, AZ + 11) and x % 5: w.put(x, FC + 1, z, "crimson_planks"); w.put(x, FC + 2, z, "red_stained_glass_pane", waterlogged="false"); w.put(x, FC + 3, z, "red_stained_glass_pane", waterlogged="false"); w.put(x, FC + 4, z, "crimson_planks")
lieu("chambre du chef", cx_ + 5, FC + 1, AZ - 6)

# ---- le passage de l'arène : dans la salle du bas, un bassin et un rideau de lianes devant une veine ouverte
for z in range(AZ + 12, AZ + 28):
    y = max(1, F0 - max(0, z - AZ - 13)); ouvre(AX - 2, AX + 2, y + 1, y + 6, z, z)
    for u in range(-3, 4):
        met(AX + u, y, z, "red_nether_bricks"); met(AX + u, y + 7, z, "nether_wart_block") if y + 7 < F0 - 1 or z < AZ + 17 else None
        if abs(u) == 3: w.fill(AX + u, y, z, AX + u, min(y + 7, 9) if z > AZ + 17 else y + 7, z, "nether_wart_block")
    if y < F0 and y > 1: [w.put(AX + u, y, z, "red_nether_brick_stairs", facing="north", half="bottom") for u in range(-2, 3)]
for u in range(-3, 4):
    w.fill(AX + u, F0 + 7, AZ + 10, AX + u, F0 + 8, AZ + 12, "nether_wart_block")
    if abs(u) == 3: w.fill(AX + u, F0 + 1, AZ + 11, AX + u, F0 + 8, AZ + 12, "nether_wart_block"); continue
    b_ = F0 + 1 + (u % 2); w.fill(AX + u, b_, AZ + 11, AX + u, F0 + 6, AZ + 11, "weeping_vines_plant"); w.put(AX + u, b_, AZ + 11, "weeping_vines", age="25")      # pas d'eau ici : elle coulait dans l'escalier
for u in range(-4, 5):
    for v in range(8, 12):
        if math.hypot(u, v) < 12.6: eau_ = abs(u) < 4 and v > 8 or abs(u) < 3; w.put(AX + u, F0, AZ + v, "water" if eau_ else "bone_block", **({"level": "0"} if eau_ else {"axis": "y"})); w.put(AX + u, F0 - 1, AZ + v, "red_nether_bricks")
lieu("derrière le rideau", AX, F0 + 1, AZ + 13)
