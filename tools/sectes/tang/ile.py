# L'île des aînés, au-dessus de la tour, dans l'anneau d'un serpent géant qui se mord la queue. On y monte par le cercle du Conseil des anciens.
IT, EZ = 168, CZ                                                          # sol de l'île
i1, i2, i3 = noise(400, 9), noise(401, 4), noise(402, 14)
iq = random.Random(77)
def Ri(a): return 25 + 2.4 * math.sin(math.radians(a) * 3 + .7) + 1.6 * math.sin(math.radians(a) * 5)
ISOL = {}
def ih(x, z):
    q = z - CZ
    return IT + (3 if q <= -4 and abs(x) <= 10 + 3 * i2[x + X, z] else 1 if q < -4 else 0)
CHUTE_I = {(x, CZ + z) for x in (6, 7) for z in (18, 19)}                  # la source traverse l'île et tombe dans l'étang
for x, z, r, a in CEL:
    R_ = Ri(a) + 3 * (i2[x + X, z] - .5)
    if r >= R_: continue
    t = (r / R_) ** 1.35; ep = 3 + 25 * (1 - t) * (.45 + 1.0 * i1[x + X, z]) + 7 * max(0, i2[x + X, z] - .45) * (1.2 - t); y = ih(x, z); ISOL[x, z] = y
    for c in range(int(y - ep), y + 1):
        d = y - c
        w.put(x, c, z, "grass_block" if d == 0 else "dirt" if d < 3 else roche_i(x, c, z) if d < 9 + 6 * i3[x + X, z] else "deepslate" if rn(x + c, z) < .5 else "tuff", **({"snowy": "false"} if d == 0 else {}))
    if iq.random() < .13 and r > 6:                                        # racines et lianes sous l'île
        n = iq.randint(2, 7); b = int(y - ep)
        for k in range(n): w.put(x, b - 1 - k, z, "cave_vines" if k == n - 1 else "cave_vines_plant", berries="true" if iq.random() < .5 else "false", **({"age": "25"} if k == n - 1 else {}))
for a, r, dy, k in ((20, 27, -15, 3), (95, 29, -10, 2.4), (170, 27, -19, 3.2), (250, 28, -12, 2.6), (310, 29, -21, 2)):   # cailloux qui flottent autour
    cx, cz = pol(r, a)
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            q = math.hypot(x - cx, z - cz)
            if q < k:
                for c in range(IT + dy - int((k - q) * 2.4), IT + dy + 1): w.put(x, c, z, "moss_block" if c == IT + dy else roche_i(x, c, z))
# ---- allées, marches et terrasse d'arrivée
PI, ARR = set(), (0, 13)
def pave_i(x, z, n=None):
    if (x, z) in ISOL: w.put(x, ISOL[x, z], z, n or ("polished_andesite" if rn(x, z) < .45 else "stone_bricks" if rn(z, x) < .7 else "mossy_stone_bricks")); PI.add((x, z))
for x, z, r, a in CEL:
    q = z - CZ
    if r > 24: continue
    if abs(x) <= 1.6 + .8 * i2[x + X, z] and 0 <= q <= 10 or abs(q) <= 1.3 + .7 * i2[x + X, z] and abs(x) <= 9 or abs(x + 5) <= 1 and 0 <= q <= 11 or abs(q - 11) <= 1 and -9 <= x <= 0 or q == -4 and abs(x) <= 3: pave_i(x, z)
    d = math.hypot(x - ARR[0], q - ARR[1])
    if d < 5.4: pave_i(x, z, "polished_blackstone_bricks" if d > 4.3 else "purple_terracotta" if abs(d - 3.5) < .5 else "polished_deepslate" if (x + q) % 2 else "polished_blackstone")
for k in range(3):
    for x in range(-2, 3): w.put(x, IT + 3 - k, CZ - 3 + k, "stone_brick_stairs", facing="north", half="bottom"); w.fill(x, IT - 1, CZ - 3 + k, x, IT + 2 - k, CZ - 3 + k, "stone_bricks"); w.fill(x, IT + 4 - k, CZ - 3 + k, x, IT + 8, CZ - 3 + k, None); PI.add((x, CZ - 3 + k)); ISOL[x, CZ - 3 + k] = IT + 3 - k
    for x in (-3, 3): w.fill(x, IT, CZ - 3 + k, x, IT + 3, CZ - 3 + k, "polished_blackstone_bricks"); PI.add((x, CZ - 3 + k)); ISOL[x, CZ - 3 + k] = IT + 3
for x in (-3, 3): w.put(x, IT + 4, CZ - 1, MOD + "crystal_lamp_qi", facing="south")
for x, z in list(ISOL):                                                    # la terrasse haute tient par un mur
    if ISOL[x, z] == IT + 3 and any(ISOL.get((x + p, z + q), 999) < IT + 3 for p, q in N4): w.fill(x, IT, z, x, IT + 2, z, "stone_bricks")
# ---- le pavillon des aînés, leurs demeures, le kiosque de la source
ILOTS["I"] = (IT, (0, 0, 0), ("polished_andesite", "stone_bricks")); MURS["I"] = "deepslate_bricks"
NIV["pavillon des aînés"] = IT + 3
BI = [("I", "pavillon des aînés", -6, -14, 6, -6, 2, 3), ("I", "demeure du premier aîné", -18, -4, -10, 4, 1, 2), ("I", "demeure de l'aînée des poisons", 10, -4, 18, 4, 3, 2), ("I", "demeure du gardien", -17, 8, -11, 14, 1, 1), ("I", "kiosque de la source", 11, 10, 17, 16, 0, 0)]
OCC_I = set()
for b in BI:
    for x in range(b[2] - 2, b[4] + 3):
        for z in range(b[3] - 2, b[5] + 3): OCC_I.add((x, z + CZ))
    MAIS[b[1]] = batir(b)
for n_ in ("demeure du premier aîné", "demeure de l'aînée des poisons"):
    meu(n_, [(0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_), (-9, 9, "scroll_rack", N_), (0, 9, "ink_scroll", N_), (9, -9, "penjing", S_), (-9, -9, "poison_shelf", S_)]); meu(n_, [(-9, 0, "lit", S_), (-9, -9, "chest", S_), (0, 9, "folding_screen", N_), (-1, -9, "scroll_rack", S_)], 1)
meu("demeure du gardien", [(9, 9, "lit", N_), (-9, 9, "sword_rack", N_), (9, -9, "sword_rack", S_), (0, 0, "tea_table", N_)]); meu("kiosque de la source", [(0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_), (1, 0, "meditation_cushion", E_), (9, 9, "guqin_table", N_)])
P_A = "pavillon des aînés"
meu(P_A, [(0, 0, "war_table", N_), *((u, v, "meditation_cushion", S_ if v < 0 else N_) for u in (-3, 0, 3) for v in (-2, 2)), (-9, 9, "scroll_rack", N_), (-3, 9, "sword_rack", N_), (0, 9, "ink_scroll", N_), (-9, -9, "lotus_vase", S_), (9, -9, "lotus_vase", S_)])
meu(P_A, [(-9, 9, "scroll_rack", N_), (-3, 9, "scroll_rack", N_), (0, 9, "scroll_rack", N_), (3, 9, "apothecary_cabinet", N_), (-3, 0, "tea_table", N_), (-3, -1, "meditation_cushion", S_), (0, 0, "formation_table", N_)], 1); meu(P_A, [(0, 0, "incense_burner", N_), (0, 9, "ancestor_tablet", N_), (-2, 1, "prayer_cushion", N_), (2, 1, "prayer_cushion", N_), (-9, 9, "soul_brazier", N_), (9, 9, "soul_brazier", N_)], 2)
def plaque(x, z, turn, *t): panneau(x, ISOL[x, z] + 1, z, turn, *t)
plaque(4, CZ - 4, 2, "Pavillon", "des aînés")
# ---- la source : un bassin, puis une colonne d'eau jusqu'à l'étang
BAS_I = {(x, z) for x, z, r, a in CEL if ((x - 7) / 3.6) ** 2 + ((z - CZ - 18) / 2.7) ** 2 < 1 + .3 * (i2[x + X, z] - .5) and (x, z) in ISOL and (x, z) not in OCC_I}
for x, z in BAS_I: w.fill(x, IT + 1, z, x, IT + 4, z, None); w.put(x, IT, z, "water", level="0"); w.fill(x, IT - 2, z, x, IT - 1, z, "tuff"); PI.add((x, z))
for x, z in BAS_I:
    for p, q in N4:
        k = (x + p, z + q)
        if k not in BAS_I: w.fill(k[0], IT - 2, k[1], k[0], IT - 1, k[1], "stone"); w.put(k[0], IT, k[1], "moss_block" if rn(*k) < .5 else "mossy_cobblestone"); PI.add(k); ISOL.setdefault(k, IT)
for x, z in CHUTE_I:
    assert w.name(x, y3 - 1, z) == "water", ("la source tombe hors de l'étang", x, z)
    assert all(w.name(x, c, z) in (None, "water", "lily_pad", MOD + "ink_lotus", "light") for c in range(y3 - 1, 128)), ("toit sous la source", x, z)
    w.put(x, IT - 1, z, "water", level="0"); w.fill(x, y3, z, x, IT - 2, z, "water", level="8")
    for c in range(IT - 12, IT):
        for p, q in N4:
            k = (x + p, z + q)
            if k not in CHUTE_I and w.get(k[0], c, k[1]) is None: w.put(k[0], c, k[1], roche_i(k[0], c, k[1]))
# ---- jardin de poisons, bambous, lampes et garde-fous de pierre
def lib_i(x, z): return (x, z) in ISOL and (x, z) not in PI and (x, z) not in OCC_I and w.name(x, ISOL[x, z], z) == "grass_block"
for x, z in [k for k in ISOL if lib_i(*k)]:
    y = ISOL[x, z]; v = i3[x + X, z]; n = rn(x * 7, z)
    if v > .56 and n < .5: w.put(x, y, z, "moss_block"); fleur(x, y + 1, z, POISONS[int(i1[x + X, z] * 30) % 3])
    elif n < .3: w.put(x, y + 1, z, "fern" if n < .1 else "short_grass")
def bord_i(x, z): return any((x + p, z + q) not in ISOL for p, q in N4)
for x, z in [k for k in ISOL if bord_i(*k) and k not in PI]:
    y = ISOL[x, z]
    if i2[x + X, z] > .42: [w.put(x, y + c, z, roche_i(x, y + c, z)) for c in range(0, 1 + round(5 * (i2[x + X, z] - .3)))]
    elif vide(x, y + 1, z): w.put(x, y + 1, z, "polished_blackstone_brick_wall")
for x, z in ((-8, -19), (9, -18), (-20, 6), (20, 6), (-8, 19), (19, -9), (-20, -8)):
    z += CZ
    if (x, z) in ISOL and (x, z) not in OCC_I: touffe(x, ISOL[x, z], z, iq)
for x, z in ((-3, 3), (3, 6), (-7, 9), (8, 3), (-8, 3), (-4, -16), (-5, 17), (5, 11), (13, 7), (-12, -10), (12, -10)):
    z += CZ
    if (x, z) in ISOL and w.get(x, ISOL[x, z], z) != "water" and (x, z) not in OCC_I or (x, z) in ISOL and vide(x, ISOL[x, z] + 1, z, 3) and w.name(x, ISOL[x, z], z) != "water": y = ISOL[x, z]; w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 2, z, MOD + "crystal_lamp_qi", facing="south")

# ================================================================ l'ouroboros
A0 = 338                                                                  # la tête mord au-dessus de l'entrée
def anneau(a):
    t = np.radians(a); return 41 + 1.6 * np.sin(4 * t), IT + 4 + 9 * np.cos(t - math.radians(20)) + 1.8 * np.sin(5 * t)
def gros(q): return np.where(q < .1, 4.6 + 1.6 * np.sin(np.clip(q / .1, 0, 1) * math.pi / 2), 6.2 - 4.4 * np.clip((q - .1) / .9, 0, 1) ** 1.7)   # q : 0 derrière la tête, 1 au bout de la queue
m_ = np.argwhere((RR > 30) & (RR < 52)); xs, zs = m_[:, 0] - X, m_[:, 1]; rr, aa = RR[m_[:, 0], m_[:, 1]], TH[m_[:, 0], m_[:, 1]]
qq = ((A0 - aa) % 360) / 352; R1_, Y1_ = anneau(aa); ep_ = gros(np.minimum(qq, 1)); ep_ = np.where(qq > 1, np.maximum(ep_, 1.8), ep_)
for x, z, r, a, q, Rc, Yc, e in zip(xs.tolist(), zs.tolist(), rr.tolist(), aa.tolist(), qq.tolist(), R1_.tolist(), Y1_.tolist(), ep_.tolist()):
    h2 = e * e - (r - Rc) ** 2
    if h2 <= 0: continue
    s_ = q * 252; cr = 2.6 * max(0, 1 - abs((s_ % 7) - 3.5) / 2.2) if abs(r - Rc) < .8 and .02 < q < .93 else 0; h = math.sqrt(h2)
    for c in range(math.ceil(Yc - h), math.floor(Yc + h + cr) + 1):
        v = (c - Yc) / e; t_ = math.degrees(math.atan2(abs(r - Rc), c - Yc)); los = abs((s_ / 5) % 2 - 1) + t_ / 62
        n = "dark_prismarine" if c > Yc + h or los < .85 else ("waxed_exposed_cut_copper" if int(s_ / 2) % 2 else "waxed_weathered_cut_copper") if v < -.55 else "waxed_oxidized_copper" if int(s_ / 1.5 + t_ / 20) % 4 == 0 else "waxed_oxidized_cut_copper"
        w.put(x, c, z, n)
# la tête, dans son propre repère : avant, haut, côté
am = math.radians(A0 + 7); (Rm, Ym) = (float(v) for v in anneau(A0 + 7)); f_ = (math.cos(am), math.sin(am)); lat = (math.sin(am), -math.cos(am)); O_ = (Rm * lat[0], Ym, Rm * lat[1] + CZ)
def tourne(p, h, d): return p * math.cos(d) + h * math.sin(d), -p * math.sin(d) + h * math.cos(d)
OUV_H, OUV_B = math.radians(17), math.radians(-17)
for x in range(round(O_[0]) - 25, round(O_[0]) + 26):
    for z in range(round(O_[2]) - 25, round(O_[2]) + 26):
        dx, dz = x - O_[0], z - O_[2]; p, c_ = dx * f_[0] + dz * f_[1], dx * lat[0] + dz * lat[1]
        if abs(c_) > 11 or not -14 < p < 24: continue
        for y in range(round(Ym) - 15, round(Ym) + 20):
            h = y - Ym; n = None; ac = abs(c_)
            ph, hh = tourne(p + 2, h - 1, OUV_H); pb, hb = tourne(p + 2, h + 1, OUV_B)
            lh = 6.6 * (1 - .38 * max(0, ph) / 18); lb = 5.8 * (1 - .34 * max(0, pb) / 16)
            if ((p + 5) / 8.5) ** 2 + ((h - .8) / 6.6) ** 2 + (ac / 8) ** 2 <= 1 and not (p > -1 and -2.6 < h < 2.6 and ac < 4.4): n = "dark_prismarine" if h > 4 or ac < 1.2 and h > 3 else "waxed_weathered_cut_copper" if h < -3.4 else "waxed_oxidized_cut_copper"
            if 0 <= ph <= 18 and ac <= lh and 1 <= hh <= 1 + 4.8 * math.sqrt(max(0, 1 - (ac / lh) ** 2)) * (1 - .45 * ph / 18) * min(1, (18.8 - ph) / 3): n = "magenta_terracotta" if hh < 2 and ac < lh - 1.2 else "dark_prismarine" if hh > 4 or ac < 1 else "waxed_oxidized_copper" if (int(ph) + int(ac)) % 4 == 0 else "waxed_oxidized_cut_copper"
            if 0 <= pb <= 16 and ac <= lb and -1 >= hb >= -1 - 3.2 * math.sqrt(max(0, 1 - (ac / lb) ** 2)) * (1 - .35 * pb / 16) * min(1, (16.8 - pb) / 3): n = "magenta_terracotta" if hb > -2 and ac < lb - 1.2 else "waxed_weathered_cut_copper" if hb < -2.6 else "waxed_oxidized_cut_copper"
            for q0, co, lg, s_ in ((14.5, 3.2, 7.5, 1), (10, 4.4, 3.5, 1), (6, 5, 2.6, 1), (13, 2.8, 3.6, -1), (8.5, 3.8, 2.4, -1)):                     # crocs
                pp, hp = (ph, 1 - hh) if s_ > 0 else (pb, hb + 1)
                if 0 <= hp <= lg and math.hypot(pp - q0 + .25 * hp, ac - co) <= (1.25 if lg > 5 else .8) * (1 - .75 * hp / lg) + .25: n = "smooth_quartz"
            o_ = math.sqrt((p - 1.5) ** 2 + (h - 4.4) ** 2 + (ac - 5.8) ** 2)                                                             # yeux et arcades
            if o_ < 2.1: n = "black_concrete" if abs(p - 1.9) < .6 and ac > 6.3 else "verdant_froglight"
            elif o_ < 3.1 and h > 5.6: n = "dark_prismarine"
            for k_, (c0, l_) in enumerate(((4.2, 11), (6.6, 8))):                                                                      # cornes couchées
                t_ = (-4 - p) / l_
                if 0 <= t_ <= 1 and math.hypot(h - (5 - 2.5 * k_ + 5 * t_ - 1.5 * t_ * t_), ac - c0 - 2.2 * t_) <= 1.35 * (1 - .75 * t_): n = "polished_blackstone" if t_ > .5 else "dark_prismarine"
            if n: w.put(x, y, z, n, **({"axis": "y"} if n == "verdant_froglight" else {}))
# ---- sous l'île, le ciel n'éclaire plus : des lumières invisibles gardent l'étang et le parvis clairs
for x in range(-36, 37, 6):
    for z in range(CZ - 36, CZ + 37, 6):
        if 12 < math.hypot(x, z - CZ) < 37:
            for y in (y3 + 6, y3 + 20, y3 + 40):
                if w.get(x, y, z) is None and (x, z) not in CHUTE_I: w.put(x, y, z, "light", level="15", waterlogged="false")

# ================================================================ les deux cercles de téléportation, liés
CB = (RS + 12, y3 + 1, CZ)                                              # au fond du Conseil : hors de portée de l'extermination, qui interdit toute téléportation
CH = (ARR[0], IT + 1, CZ + ARR[1])
for x in range(CB[0] - 5, CB[0] + 6):
    for z in range(CB[2] - 5, CB[2] + 6):
        d = math.hypot(x - CB[0], z - CB[2])
        if d < 5.4 and x <= CB[0] + 3: w.fill(x, y3 + 1, z, x, y3 + 6, z, None); w.put(x, y3, z, "polished_blackstone_bricks" if d > 4.3 else "purple_terracotta" if abs(d - 3.5) < .5 else "polished_deepslate" if (x + z) % 2 else "polished_blackstone")
for a in (45, 135, 225, 315):                                              # quatre petits serpents dressés autour du cercle
    for (cx, cy, cz), haut in ((CB, 5), (CH, 3)):
        x, z = round(cx + 4.4 * math.sin(math.radians(a))), round(cz - 4.4 * math.cos(math.radians(a))); w.put(x, cy, z, "polished_blackstone_bricks"); w.fill(x, cy + 1, z, x, cy + haut - 1, z, "waxed_oxidized_cut_copper"); w.put(x, cy + haut, z, "verdant_froglight", axis="y"); w.put(x, cy + haut + 1, z, "dark_prismarine")
panneau(CB[0] - 4, CB[1], CB[2] - 5, 3, "Île des aînés", "main vide", "sur le centre")
FREQ = [1413828167, 77, 168, 34]
for ici, la, f in ((CB, CH, "west"), (CH, CB, "north")):
    CENTRES.put(*ici, MOD + "formation_center_rune", lit="true")
    for a in (-2, 2):
        for b in (-2, 2): w.put(ici[0] + a, ici[1], ici[2] + b, MOD + "formation_rune", lit="true")
    w.put(*ici, None)
    DONNEES[ici] = {"id": MOD + "formation_center_rune", **nbt_f(2, 4, 450), "Zone": "square", "Depth": 1, "Formation": MOD + "teleportation", "EffectData": {"Link": {"frequency": FREQ, "other": {"dimension": "minecraft:overworld", "pos": list(la)}, "facing": f}}}
lieu("cercle du conseil", CB[0] - 3, CB[1], CB[2]); lieu("cercle de l'île", CH[0], CH[1], CH[2] - 3)
