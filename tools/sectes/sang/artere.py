# L'artère tranchée : un vaisseau géant sort de la butte, s'arrondit au-dessus du bassin et se vide par sa coupe déchirée.
RX_, RZ_ = 285, ZC(284); AO = [(332, 26, RZ_), (330, 68, RZ_ + 5), (306, 66, RZ_ - 3), (274, 47, RZ_)]
_a = np.meshgrid(np.arange(268, 346), np.arange(20, 96), np.arange(RZ_ - 28, RZ_ + 29), indexing="ij"); _a = [q.astype(float) for q in _a]
DA = _arc(_a, AO, 0, 0, 26); ang = np.arctan2(_a[2] - RZ_, _a[0] - RX_)
RT = 10 + .7 * np.sin(_a[0] * .45 + _a[1] * .3); lev = 283 + ((_a[2] - RZ_) / 6.) ** 2 * 1.6 + 1.6 * np.sin(np.arctan2(_a[1] - 51, _a[2] - RZ_) * 5) + (_a[1] - 51) * .25      # bord déchiré
PEAU_A, LUM = {}, {}
for i, j, k in np.argwhere(DA < RT + 1).tolist():
    x, y, z = i + 268, j + 20, k + RZ_ - 28; r = DA[i, j, k]; q = rn(x * 2 + y, z * 2 - y)
    if x < lev[i, j, k] + (1.6 if r > 8 else 0): continue
    vas = abs(math.sin(z * .4 + math.sin(y * .25 + x * .3) * 1.8)) < .13
    if r > RT[i, j, k]: PEAU_A[x, y, z] = "purple_terracotta" if vas else "pink_terracotta" if q < .5 else "red_terracotta" if q < .8 else "red_wool"; continue
    if r < 6.4: w.put(x, y, z, None) if x < 318 else None; (LUM.setdefault(z, []).append((x, y)))
    else: w.put(x, y, z, "white_terracotta" if r < 7.2 else "pink_terracotta" if r < 8 else "red_wool" if q < .6 else "red_concrete")
for z, cs in sorted(LUM.items()):                                         # le sang remplit le bas du vaisseau et bascule par-dessus la lèvre
    xm = min(x for x, y in cs if y <= 51) if any(y <= 51 for x, y in cs) else None
    if xm is None or xm > 292: continue
    bas = min(y for x, y in cs if x == xm); h_ = 50
    for x, y in cs:
        if y <= h_ and w.get(x, y, z) is None: w.put(x, y, z, "water", level="0")
    w.fill(xm - 1, EAU_Y + 1, z, xm - 1, h_, z, "water", level="8")
for x, y, z in [(x, y, z) for z, cs in LUM.items() for x, y in cs if y <= 50 and w.name(x, y, z) == "water"]:      # rien ne doit fuir sur les côtés
    for a, b, c in ((1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0)):
        if w.get(x + a, y + b, z + c) is None: w.put(x + a, y + b, z + c, "white_terracotta")
for i in range(7):                                                        # quelques lambeaux pendent de la lèvre
    a = math.pi * (1.08 + .84 * i / 6); f, e = math.cos(a), math.sin(a); l = 3 + 5 * rn(i, 3); z = RZ_ + f * 9; x = 285 + (f * 9 / 6) ** 2 * 1.6; y = 51 + e * 9
    if abs(f) > .35: tube([(x, y, z), (x - 2.5, y - 1, z + f * 1.5), (x - 2, y - 2 - l, z + f)], 1.4, .5, lambda x, y, z: "pink_terracotta" if rn(x + y, z) < .5 else "red_wool")
ax_ = random.Random(6)
for i in range(16):                                                       # l'artère prend racine dans la butte : ses veines courent sur la pente jusqu'au bassin
    a = math.pi * (.5 + (i + .5) / 16) if i % 2 else -math.pi * (.5 + (i + .5) / 16); x, z = 312., float(RZ_) + 5 * math.sin(a); pts = []
    for s_ in range(46):
        x += math.cos(a); z += math.sin(a); a += ax_.uniform(-.34, .34)
        if not (262 < x < 340) or EAU[round(x) + X, round(z)]: break
        boule(x, sol_y(round(x), round(z)) + .2, z, 2 * (1 - s_ / 60), lambda *p: "red_concrete" if rn(p[0], p[1] + p[2]) < .5 else "nether_wart_block"); OCC.add((round(x), round(z)))
for i in range(26):                                                       # berge en chair et en caillots
    a = i * 2 * math.pi / 26; x, z = 284 + 15.5 * math.cos(a), RZ_ + 13 * math.sin(a)
    if x < 274 and abs(z - RZ_) < 7: continue
    boule(x, SOL0 - 1 + rn(i, 2), z, 1.6 + 1.6 * rn(i, 9), lambda *p: "nether_wart_block" if rn(p[0] + p[1], p[2]) < .6 else "crimson_hyphae" if rn(p[2], p[0]) < .5 else "red_terracotta")
