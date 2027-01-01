# Cercle 1 : la vallée des bambous (rizières, maison ronde, hameaux, rempart). Cercle 2 : les Huit Portes, huit épreuves marquées d'un trigramme.
y0, y1_ = L[0], L[1]
def case(n): x, z, hx, hz, y = ZONES[n]; return x, z + CZ, hx, hz, y
def aire(n, sol, bord="polished_blackstone_bricks"):
    """Sol d'une aire aux bords un peu cassés ; rend ses cases avec leur distance au bord."""
    cx, cz, hx, hz, y = case(n); out = []
    for x in range(cx - hx, cx + hx + 1):
        for z in range(cz - hz, cz + hz + 1):
            d = min(hx - abs(x - cx), hz - abs(z - cz)) - 1.6 * m3[x + X, z]
            if d < -.6 or min(hx - abs(x - cx), 9) + min(hz - abs(z - cz), 9) < 3: continue
            w.fill(x, y + 1, z, x, y + 5, z, None); w.put(x, y, z, bord if d < .4 else sol(x, z)); OCC1.add((x, z)); out.append((x, z, d))
    return out
def poteau(x, y, z, n, f="north"):
    if w.get(x, y + 1, z) is None and w.get(x, y, z): w.put(x, y + 1, z, MOD + n, facing=f)
# ---- la source tombe de la crête
for x, z, r, a in CEL:
    d = abs(arc_(a, CHUTE, r))
    if d < 1.7 and 142.2 <= r < 146: w.put(x, 98, z, "water", level="0"); w.put(x, 97, z, "stone"); w.fill(x, 99, z, x, 101, z, None)
for x, z, r, a in CEL:
    if 139 < r < 146 and w.name(x, 98, z) == "water" and w.get(x, 97, z) == "stone":
        for p, q in N4:
            if w.get(x + p, 98, z + q) is None: b_ = HYI[x + p + X, z + q]; (w.fill(x + p, b_ + 1, z + q, x + p, 98, z + q, "water", level="8") if math.hypot(x + p, z + q - CZ) < 142.6 else w.put(x + p, 98, z + q, "stone")); w.fill(x + p, b_ - 1, z + q, x + p, b_, z + q, "water", level="0") if b_ <= y0 else None
for x, z, r, a in CEL:                                                    # le bassin où elle tombe
    if ((r - 137.5) / 5.5) ** 2 + (arc_(a, CHUTE, r) / 6.5) ** 2 < 1.1 + .5 * (m3[x + X, z] - .5) and HYI[x + X, z] <= y0 and not PAVE[x + X, z] and (x, z) not in OCC1 and w.name(x, y0 + 1, z) in (None, "short_grass", "fern", "water"):
        w.put(x, y0, z, "water", level="0"); w.put(x, y0 - 1, z, "water", level="0"); w.put(x, y0 - 2, z, "tuff"); w.fill(x, y0 + 1, z, x, y0 + 1, z, None) if w.name(x, y0 + 1, z) != "water" else None; OCC1.add((x, z))
# ---- terrain d'entraînement
cx, cz, hx, hz, y = case("terrain")
aire("terrain", lambda x, z: "polished_andesite" if x % 4 == 0 and z % 4 == 0 else "packed_mud" if rn(x, z) < .8 else "mud_bricks")
s = Sub(cx - 2, y, cz + 2)
for u in range(-6, 7):
    for v in range(-6, 7):
        m = max(abs(u), abs(v)); s.put(u, 1, v, "polished_blackstone_bricks" if m == 6 else "dark_oak_planks" if m == 5 else "smooth_stone")
        if m == 6 and min(abs(u), abs(v)) < 2: s.put(u, 1, v, "dark_oak_stairs", facing="south" if v == -6 else "north" if v == 6 else "east" if u < 0 else "west", half="bottom")
for u in (-6, 6):
    for v in (-6, 6): s.put(u, 2, v, RED, axis="y"); s.put(u, 3, v, MOD + "floor_lamp", facing="north")
for j in range(7): mannequin(cx + 10, y, cz - 13 + 4 * j)
for j, n in enumerate(("sword_rack", "sword_rack", "war_drum", "sword_rack", "sword_rack")): poteau(cx - 7 + 3 * j, y, cz - 14, n, "south")
panneau(cx - 10, y + 1, cz + 14, 3, "Terrain", "d'entraînement"); lieu("terrain d'entraînement", cx - 8, y + 1, cz)
# ---- la vraie maison ronde : trois étages en anneau, une cour, un puits
tx, tz, RT = TUL[0], TUL[1] + CZ, TUL[2]; s = Sub(tx, y0, tz)
def pl_(q, a): t = math.radians(a); return round(q * math.sin(t)), round(-q * math.cos(t))
for u in range(-RT - 3, RT + 4):
    for v in range(-RT - 3, RT + 4):
        q, a = math.hypot(u, v), math.degrees(math.atan2(u, -v)) % 360
        if q < RT + 2.5: s.box(u, 1, v, u, 26, v, None); OCC1.add((tx + u, tz + v))
        porche = u < 0 and abs(v) <= 2; arc = abs(a / 22.5 - round(a / 22.5)) * 22.5 * math.pi / 180 * q; cl = abs(a / 30 - .5 - round(a / 30 - .5)) * 30 * math.pi / 180 * q < .6
        if q < 11.5: s.put(u, 0, v, "polished_blackstone_bricks" if q > 10.4 else "polished_andesite" if abs(q - 6) < .6 or min(abs(u), abs(v)) < 1 else "stone_bricks" if rn(u, v) < .6 else "mossy_stone_bricks")
        elif q < RT + .5:
            s.put(u, 0, v, "polished_andesite" if porche else "spruce_planks"); s.put(u, 5, v, "dark_oak_planks"); s.put(u, 10, v, "dark_oak_planks")
        if 9.2 <= q < 11.5: s.put(u, 5, v, "dark_oak_planks"); s.put(u, 10, v, "dark_oak_planks"); [s.put(u, c, v, "dark_oak_fence", waterlogged="false") for c in (6, 11) if q < 10.2]
        if RT - 1.2 <= q < RT + .5:
            for c in range(0, 16):
                if porche and 0 < c < 5: continue
                s.put(u, c, v, pierre(u, c, v) if c < 3 + 2 * pn[tx + u + X, tz + v] else pise(tx + u, c, tz + v))
            if arc < .6 and not porche and round(a / 22.5) % 2: s.put(u, 12, v, "dark_oak_fence", waterlogged="false")
        elif 11.5 <= q < 12.6:
            for c in range(1, 16):
                e = c % 5
                if porche and c < 5 or e == 0: continue
                porte = arc > 1.8 and e < 4
                s.put(u, c, v, None if porte else RED if arc < .6 else "dark_oak_fence" if e in (2, 3) else "dark_oak_planks" if e == 4 else "stone_bricks" if c < 5 else "white_terracotta", **({} if porte else {"axis": "y"} if arc < .6 else {"waterlogged": "false"} if e in (2, 3) else {}))
        elif 12.6 <= q < RT - 1.2 and (cl and not porche or porche and False):
            for c in (1, 2, 3, 4, 6, 7, 8, 9, 11, 12, 13, 14): s.put(u, c, v, WALL)
        elif q < RT and u < 0 and abs(v) == 3 and q > 11.5: s.box(u, 1, v, u, 4, v, WALL)
for u in range(-RT - 3, RT + 4):
    for v in range(-RT - 3, RT + 4):
        q = math.hypot(u, v)
        if 8.4 <= q < RT + 3:
            h2 = round(2 * (20.5 - .72 * abs(q - 15.6) + .05 * max(0, abs(q - 15.6) - 4) ** 2)); yy = h2 // 2; b_ = q < 9.3 or q > RT + 2.1; n = "polished_blackstone_bricks" if b_ or abs(q - 15.6) < .7 else "deepslate_tiles" if rn(u, v) > .12 else "cobbled_deepslate"
            s.put(u, yy - 1, v, "dark_oak_planks" if not b_ else n); s.put(u, yy, v, n); s.put(u, yy + 1, v, {"polished_blackstone_bricks": "polished_blackstone_brick_slab", "deepslate_tiles": "deepslate_tile_slab", "cobbled_deepslate": "cobbled_deepslate_slab"}[n], **SL) if h2 % 2 else None
            if 11.5 <= q < 12.6 or RT - 1.2 <= q < RT + .5: s.box(u, 16 if q > 13 else 15, v, u, yy - 2, v, "dark_oak_planks")
for j in range(16): u, v = pl_(9.7, j * 22.5); s.box(u, 1, v, u, next(c for c in range(12, 24) if s.get(u, c, v)) - 1, v, RED, axis="y") if not (u < 0 and abs(v) <= 2) else None
for j in range(8):
    for c in (4, 9): u, v = pl_(10.9, j * 45 + 11); s.put(u, c, v, MOD + "palace_lantern", facing="south") if s.get(u, c, v) is None else None
for a in (60, 300): u, v = pl_(15, a); [D.spirale(s, u, v, f + 1, f + 5) for f in (0, 5)]
s.box(-1, 0, -1, 1, 0, 1, "stone_bricks"); s.box(0, -2, 0, 0, 0, 0, "water", level="0"); s.put(0, -3, 0, "stone"); [s.put(u, 1, v, "stone_brick_wall") for u, v in ((1, 1), (1, -1), (-1, 1), (-1, -1))]; [s.put(u, 2, v, "dark_oak_fence", waterlogged="false") for u, v in ((1, 1), (1, -1), (-1, 1), (-1, -1))]; s.box(-1, 3, -1, 1, 3, 1, "deepslate_tile_slab", **SL)
ref = {"dortoir": ("lit", "lit", "chest", "tea_table"), "cuisine": ("barrel", "barrel", "herb_rack", "crafting_table"), "travail": ("loom", "scroll_rack", "tea_table", "chest"), "etude": ("scroll_rack", "tea_table", "meditation_cushion", "floor_lamp")}
def poser_l(q, a, c, n):
    u, v = pl_(q, a); x, z = tx + u, tz + v; yy = y0 + c
    if n == "lit":
        f = OPP[face(a)]; dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[f]
        if (x + X) // 48 != (x + dx + X) // 48 or z // 48 != (z + dz) // 48 or not (vide(x, yy, z) and vide(x + dx, yy, z + dz) and w.get(x, yy - 1, z) and w.get(x + dx, yy - 1, z + dz)): return
        D.lit(Sub(0, 0, 0), x, yy, z, f, "green"); LITS_Q[0] += 1; return
    if vide(x, yy, z) and w.get(x, yy - 1, z): w.put(x, yy, z, n if n in ("barrel", "loom", "chest", "crafting_table") else MOD + n, **({"facing": "up", "open": "false"} if n == "barrel" else {"facing": face(a), "type": "single", "waterlogged": "false"} if n == "chest" else {} if n == "crafting_table" else {"facing": face(a)}))
LITS_Q = [0]
for j in range(12):
    a = j * 30
    if j in (2, 9, 10): continue
    for k, c in enumerate((1, 6, 11)):
        kind_ = ("cuisine" if j % 3 == 0 else "travail") if k == 0 else "dortoir" if k == 1 or j % 3 else "etude"
        for (q, da), n in zip(((16.4, -8), (16.4, 8), (17.6, 0), (14.4, 2)), ref[kind_]): poser_l(q, a + da, c, n)
lieu("cour de la maison ronde", tx - 7, y0 + 1, tz); lieu("maison ronde, étage 1", tx, y0 + 6, tz + 11); lieu("maison ronde, étage 2", tx, y0 + 11, tz + 11); panneau(tx - 23, HYI[tx - 23 + X, tz + 5] + 1, tz + 5, 3, "Maison ronde", "du clan")
# ---- rizières : une marche d'eau, une marche de blé
for x, z, r, a in cel2:
    k = (x + X, z)
    if not RIZ[k] or (x, z) in OCC1 or PAVE[k]: continue
    y = HYI[k]; vois = [HYI[x + p + X, z + q] for p, q in N4]; OCC1.add((x, z)); w.fill(x, y + 1, z, x, y + 3, z, None)
    if min(vois) < y or r > 161 or any(PAVE[x + p + X, z + q] for p, q in N4): w.put(x, y, z, "packed_mud" if rn(x, z) < .5 else "coarse_dirt" if rn(z, x) < .6 else "moss_block"); continue
    eau_ = ((y - 86) // 2 + int(m1[k] * 5)) % 3 == 0 or m3[k] > .7
    if eau_: w.put(x, y, z, "water", level="0"); w.put(x, y - 1, z, "mud"); w.put(x, y + 1, z, "lily_pad") if rn(x, z) < .05 else None
    else: n = ("wheat", "wheat", "carrots", "potatoes")[int(m2[k] * 40) % 4]; w.put(x, y, z, "farmland", moisture="7"); w.put(x, y - 1, z, "dirt"); w.put(x, y + 1, z, n, age=str(7 - int(rn(x, z) * 3)))
for x, z in ((-118, 40), (-132, 66), (-104, 86)):
    z += CZ; y = HYI[x + X, z]
    if RIZ[x + X, z]: w.put(x, y, z, "coarse_dirt"); w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 2, z, "hay_block", axis="y"); w.put(x, y + 3, z, "carved_pumpkin", facing="east")
# ================================================================ cercle 2 : les Huit Portes
cx, cz, hx, hz, y = case("aiguilles"); aire("aiguilles", lambda x, z: "coarse_dirt" if rn(x, z) < .5 else "grass_block" if rn(z, x) < .6 else "packed_mud")
for j in range(4): mannequin(cx + hx - 2, y, cz - 4 + 3 * j, 1); mannequin(cx + 3, y, cz - 3 + 5 * (j % 2), 1) if j < 2 else None
poteau(cx - hx + 2, y, cz + 3, "sword_rack", "east"); poteau(cx - hx + 2, y, cz - 3, "sword_rack", "east"); lieu("tir d'aiguilles", cx - hx + 3, y + 1, cz)
cx, cz, hx, hz, y = case("pièges")
for x, z, d in aire("pièges", lambda x, z: "packed_mud"):
    k = x - cx + hx
    if k % 5 == 0 and d > .4 and abs(z - cz - (4 if k // 5 % 2 else -4)) > 1: w.fill(x, y + 1, z, x, y + 2, z, "bamboo_block", axis="y")
    elif k % 5 == 3 and d > 1 and rn(x, z) < .35: w.put(x, y + 1, z, "stone_pressure_plate", powered="false")
lieu("parcours des pièges", cx - hx + 2, y + 1, cz + 3)
cx, cz, hx, hz, y = case("pieux"); aire("pieux", lambda x, z: "sand" if rn(x, z) < .7 else "smooth_sandstone"); mq = random.Random(4); POT = []
for _ in range(400):
    x, z = mq.randint(cx - hx + 2, cx + hx - 2), mq.randint(cz - hz + 2, cz + hz - 2)
    if all(math.hypot(x - a, z - b) > 2.2 for a, b in POT) and len(POT) < 26: POT.append((x, z)); w.fill(x, y + 1, z, x, y + mq.randint(1, 4), z, "stripped_dark_oak_log", axis="y")
lieu("pieux", cx, y + 1, cz + hz - 1)
cx, cz, hx, hz, y = case("dédale")
PLAN_D = ["###########..#############", "#.......#....#...........#", "#.#####.#.##.#.#########.#", "#.#...#.#.#..#.#.......#.#", "#.#.#.#.#.#.##.#.#####.#.#", "#...#.#...#....#.#...#...#", "#####.#####.####.#.#.#####", "#.....#...#.#....#.#.....#", "#.#####.#.#.#.####.#####.#", "#.......#...#......#.....#", "##########.##########.####"]
for x, z, d in aire("dédale", lambda x, z: "moss_block" if rn(x, z) < .5 else "podzol", "moss_block"):
    c = PLAN_D[min(10, (z - cz + hz) // 2)][min(25, x - cx + hx)]
    if c == "#" and (x - cx + hx < 26):
        h = 4 + (rn(x, z) > .6)
        for e in range(1, h + 1): b_ = e < h and rn(x * 5 + z, 3) < .8; w.put(x, y + e, z, "bamboo_block" if b_ else "azalea_leaves", **({"axis": "y"} if b_ else {"persistent": "true", "distance": "7", "waterlogged": "false"}))
lieu("dédale", cx - 1, y + 1, cz + 2)
for j, n_ in enumerate(("cour 1", "cour 2", "cour 3")):                   # pratique des formations : coeur éteint, quatre drapeaux
    cx, cz, hx, hz, y = case(n_); s = Sub(cx, y, cz); rr = (3, 5, 4)[j]
    for u in range(-9, 10):
        for v in range(-9, 10):
            q = math.hypot(u, v)
            if q < 9.4: OCC1.add((cx + u, cz + v)); s.box(u, 1, v, u, 4, v, None); s.put(u, 0, v, "polished_blackstone_bricks" if q > 8.4 else "purple_terracotta" if abs(q - rr * 1.414) < .5 else "polished_deepslate" if abs(q - 3) < .5 else "smooth_stone")
    s.put(0, 1, 0, MOD + "formation_core", lit="false")
    for u in (-rr, rr):
        for v in (-rr, rr): s.put(u, 1, v, MOD + "formation_flag", lit="false")
    lieu(f"cour de formation {j + 1}", cx, y + 1, cz - 1)
# ---- maisons, bibliothèque, tours de guet, rempart
PLANCHER = {(x, z + CZ): NIV.get(b[1], ILOTS[b[0]][0]) for b in GRANDS + TOURS_G + MAISONS for x in range(b[2], b[4] + 1) for z in range(b[3], b[5] + 1)}   # le rempart s'arrête sous les maisons
def crete_l(a): return 164 + 2.2 * math.sin(math.radians(a) * 5) + 1.2 * math.sin(math.radians(a) * 11 + 1)
hc = [0] * 720
for x, z, r, a in cel2:
    if abs(r - crete_l(a)) < 2: hc[int(a * 2)] = max(hc[int(a * 2)], HYI[x + X, z])
hs = [round(max(hc[(i + d) % 720] for d in range(-7, 8)) * .5 + .5 * sum(hc[(i + d) % 720] for d in range(-12, 13)) / 25) for i in range(720)]
for x, z, r, a in cel2:                                                   # rempart de terre sur la crête
    if ecart(a, 0) < ARC - .5 or math.hypot(x - tx, z - tz) < RT + .5: continue
    e = r - crete_l(a); top = hs[int(a * 2)] + 5; y = HYI[x + X, z]
    if (x, z) in PLANCHER:
        if abs(e) < 1.5: [w.put(x, c, z, pierre(x, c, z) if c < y + 3 else pise(x, c, z)) for c in range(y + 1, min(top, PLANCHER[x, z] - 1) + 1)]
    elif abs(e) < 1.5:
        for c in range(y + 1, top + 1): w.put(x, c, z, pierre(x, c, z) if c < y + 3 else pise(x, c, z))
        w.put(x, top + 1, z, "polished_blackstone_bricks" if abs(e) < .5 else "deepslate_tiles")
        w.put(x, top + 2, z, "polished_blackstone_brick_slab", **SL) if abs(e) < .5 else None; OCC1.add((x, z))
    elif abs(e) < 2.5 and w.get(x, top + 1, z) is None: w.put(x, top + 1, z, "deepslate_tile_slab", **SL)
TIT = {"bibliothèque": ("Bibliothèque",), "maison des copistes": ("Copistes",), "atelier des mécanismes": ("Mécanismes",), "maison des élèves": ("Élèves",), "herboristerie": ("Herboristerie",), "écuries": ("Écuries",), "ferme haute": ("Ferme",)}
for b in GRANDS + TOURS_G + MAISONS: MAIS[b[1]] = batir(b, TIT.get(b[1], ()))
for x, z, r, a in cel2:                                                   # aucun toit ne coupe une ruelle
    if PAVE[x + X, z] == 1:
        for c in range(HYI[x + X, z] + 1, HYI[x + X, z] + 5):
            if (w.name(x, c, z) or "").startswith(("deepslate_tile", "cobbled_deepslate", "polished_blackstone_brick")): w.put(x, c, z, None)
for i, b in enumerate(MAISONS):
    meu(b[1], [(-9, 9, "lit", N_), (9, 9, "lit", N_), (-9, -9, "chest", S_), (0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_), (9, 0, ("sword_rack", "herb_rack", "scroll_rack", "poison_shelf")[i % 4], E_), (0, 9, ("folding_screen", "ink_scroll", "penjing")[i % 3], N_), (9, -9, "barrel", S_)] if b[7] == 1 else [(-9, 0, "barrel", W_), (-9, 9, "herb_rack", N_), (-2, 9, "smith_rack", N_), (-9, -9, "tea_table", S_), (9, -9, "barrel", S_)])
    if b[7] == 2: meu(b[1], [(-9, 0, "lit", S_), (-9, -9, "chest", S_), (0, -9, "scroll_rack", S_), (-1, 0, "lit", S_), (9, -9, "sword_rack", S_)], 1)
for k in range(3): meu("bibliothèque", [(u, 9, "scroll_rack", N_) for u in (-9, -6, -4, -2, 0)] + [(9, -9, "scroll_rack", S_), (-9, -9, "scroll_rack", S_), (-3, 0, "tea_table", N_), (-3, -1, "meditation_cushion", S_), (2, 0, "tea_table", N_), (2, -1, "meditation_cushion", S_)], k)
s, B, Dv = MAIS["bibliothèque"]
for u in (-5, -3):
    for v in (-3, -2, 1, 2): s.box(u, 2, v, u, 4, v, "bookshelf") if s.get(u, 2, v) is None else None
meu("maison des copistes", [(-3, 0, "tea_table", N_), (-3, -1, "meditation_cushion", S_), (0, 0, "tea_table", N_), (0, -1, "meditation_cushion", S_), (-9, 9, "scroll_rack", N_), (-2, 9, "ink_scroll", N_)]); meu("maison des copistes", [(-9, 0, "lit", S_), (-2, 0, "lit", S_), (-9, -9, "chest", S_)], 1)
meu("atelier des mécanismes", [(0, 0, "smith_rack", N_), (-3, 0, "formation_table", N_), (-9, 9, "smith_rack", N_), (-2, 9, "sword_rack", N_), (0, 9, "sword_rack", N_), (-9, -9, "barrel", S_), (9, -9, "crafting_table", S_) if False else (9, -9, "barrel", S_)]); meu("atelier des mécanismes", [(-9, 0, "scroll_rack", W_), (-3, 0, "tea_table", N_), (-1, 9, "smith_rack", N_), (-9, 9, "sword_rack", N_)], 1)
meu("maison des élèves", [(-9, 9, "scroll_rack", N_), (0, 9, "folding_screen", N_), (-3, 0, "tea_table", N_), (-9, -9, "chest", S_)]); meu("maison des élèves", [(-9, 0, "lit", S_), (-1, 0, "lit", S_), (1, -9, "chest", S_)], 1)
meu("herboristerie", [(-9, 9, "herb_rack", N_), (0, 9, "apothecary_cabinet", N_), (9, 9, "pill_shelf", N_), (0, 0, "poison_cauldron", N_), (9, 0, "herb_rack", E_), (-9, 0, "herb_rack", W_)])
meu("kiosque de l'étang", [(0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_), (1, 0, "meditation_cushion", E_)]); meu("ferme haute", [(-9, 9, "lit", N_), (9, 9, "lit", N_), (0, 9, "barrel", N_), (0, 0, "tea_table", N_), (9, 0, "barrel", E_)])
s, B, Dv = MAIS["écuries"]
for u in range(-B + 1, B, 3): s.put(u, 2, Dv - 1, "hay_block", axis="y") if s.get(u, 2, Dv - 1) is None else None; [s.put(u, 2, v, "dark_oak_fence", waterlogged="false") for v in range(0, Dv - 1) if s.get(u, 2, v) is None]
for b in TOURS_G: meu(b[1], [(-9, 9, "sword_rack", N_), (-9, -9, "barrel", S_)]); meu(b[1], [(-9, -9, "war_drum", S_)], 2)
# ---- le serpent de cuivre
def tete(hx, hy, hz):
    for a in range(-3, 4):
        for b in range(-2, 4):
            for c in range(-5, 4):
                if (a / 3.2) ** 2 + ((b - .4) / 2.5) ** 2 + (c / 5) ** 2 <= 1: w.put(hx + a, hy + b, hz + c, "dark_prismarine" if b > 1 else "waxed_oxidized_cut_copper" if b > -1 else "waxed_weathered_cut_copper")
    for a in (-3, 3): w.put(hx + a, hy + 1, hz - 2, "verdant_froglight", axis="y"); w.put(hx + (a // 3) * 2, hy + 3, hz + 1, "dark_prismarine"); w.put(hx + (a // 3) * 2, hy + 4, hz + 2, "dark_prismarine_slab", **SL)
    for a in (-1, 1): w.fill(hx + a, hy - 4, hz - 3, hx + a, hy - 2, hz - 3, "quartz_pillar", axis="y")
for i, (px, py, pz, r) in enumerate(SERP):
    if i % 2 == 0: boule(px, py, pz + CZ, r, lambda b, i=i, r=r: "dark_prismarine" if b >= r - .6 else "waxed_weathered_cut_copper" if b <= -r + .8 else "waxed_oxidized_cut_copper" if (i // 12) % 3 else "waxed_oxidized_copper")
tete(round(SERP[-1][0]), round(SERP[-1][1]), round(SERP[-1][2]) + CZ)
# ---- la grande roue, poussée par la chute, et ses engrenages
ur, ut = (math.sin(math.radians(CHUTE)), -math.cos(math.radians(CHUTE))), (math.cos(math.radians(CHUTE)), math.sin(math.radians(CHUTE)))
def roue(rc, tc, yc, R, ep, jante, rayon_, dents):
    for i in range(int(R * 26)):
        t = i / (R * 26) * 2 * math.pi
        for q in np.arange(0, R + 1.6, .5):
            ray = abs(((t * 4 / math.pi) + .5) % 1 - .5) * math.pi / 4 * q < .5; n = jante if R - 1.2 <= q <= R else rayon_ if q < R and (ray or q < 1.3) else jante if q > R and (t * dents / math.pi) % 1 < .3 else None
            if n:
                for e in range(-ep, ep + 1):
                    if q < R - 1.2 and abs(e) == ep and ep > 1: continue
                    a, b = rc + q * math.cos(t), tc + e; x, z = round(ur[0] * a + ut[0] * b), round(ur[1] * a + ut[1] * b) + CZ; yy = round(yc + q * math.sin(t))
                    if w.name(x, yy, z) in (None, "water", "short_grass", "fern", "stripped_spruce_wood"): w.put(x, yy, z, n, **({"axis": "y"} if n.endswith(("_log", "_wood")) else {}))
roue(111.5, 0, 74, 6.4, 1, "spruce_planks", "stripped_dark_oak_log", 12); roue(111.5, 5, 74, 3, 0, "waxed_oxidized_cut_copper", "waxed_oxidized_copper", 6); roue(108.2, 5, 70.5, 1.8, 0, "waxed_weathered_cut_copper", "waxed_oxidized_copper", 5)
for b in np.arange(-3.5, 6.5, .5): x, z = round(ur[0] * 111.5 + ut[0] * b), round(ur[1] * 111.5 + ut[1] * b) + CZ; w.put(x, 74, z, "stripped_dark_oak_log", axis="x")
for b in (-3.4, 3.2, 6.4):
    x, z = round(ur[0] * 111.5 + ut[0] * b), round(ur[1] * 111.5 + ut[1] * b) + CZ; w.fill(x, 62, z, x, 74, z, RED, axis="y"); w.put(x, 75, z, "polished_blackstone_bricks")
# ---- les huit trigrammes, à l'entrée de chaque quartier
TRI = [("Ciel", "arts martiaux", (1, 1, 1), 3, -88), ("Vent", "tir d'aiguilles", (0, 1, 1), 48, -72), ("Eau", "les pièges", (0, 1, 0), 74, -42), ("Montagne", "l'école", (1, 0, 0), 84, 40), ("Terre", "méditation", (0, 0, 0), 38, 88), ("Tonnerre", "les formations", (0, 0, 1), -52, 78), ("Feu", "bibliothèque", (1, 0, 1), -88, 8), ("Lac", "le dédale", (1, 1, 0), -70, -50)]
for n_, sous, tr, x0, z0 in TRI:
    best = None
    for x in range(x0 - 12, x0 + 13):
        for z in range(z0 + CZ - 12, z0 + CZ + 13):
            if not 85.5 < math.hypot(x, z - CZ) < 118: continue
            cel_ = [(x + u, z + v) for u in range(-3, 4) for v in (-1, 0, 1)]
            if any(PAVE[c[0] + X, c[1]] or c in OCC1 or c in RESERVE or HYI[c[0] + X, c[1]] != HYI[x + X, z] for c in cel_): continue
            pv = min((math.hypot(p, q) for p in range(-6, 7) for q in range(-6, 7) if PAVE[x + p + X, z + q]), default=20); e = pv * 2 + math.hypot(x - x0, z - z0 - CZ)
            if best is None or e < best[0]: best = (e, x, z)
    if not best: print("trigramme sans place", n_); continue
    _, x, z = best; y = HYI[x + X, z]; OCC1.update((x + u, z + v) for u in range(-4, 5) for v in (-2, -1, 0, 1, 2)); w.fill(x - 3, y + 1, z - 1, x + 3, y + 10, z + 1, None)
    w.fill(x - 3, y, z - 1, x + 3, y, z + 1, "polished_blackstone_bricks"); w.fill(x - 3, y + 1, z, x + 3, y + 8, z, "polished_blackstone"); [w.fill(x + u, y + 1, z, x + u, y + 8, z, "polished_blackstone_bricks") for u in (-3, 3)]
    for j, plein_t in enumerate(tr):
        for u in range(-2, 3):
            if plein_t or u: w.put(x + u, y + 3 + 2 * j, z, "verdant_froglight", axis="y")
    for u in range(-4, 5): w.put(x + u, y + 9, z, "polished_blackstone_bricks"); w.put(x + u, y + 10, z, "polished_blackstone_brick_slab", **SL); [w.put(x + u, y + 9, z + v, "deepslate_tile_slab", **SL) for v in (-1, 1)]
    panneau(x + 1, y + 1, z + (1 if z < CZ else -1), 2 if z < CZ else 0, "Porte", n_, sous); lieu(f"porte {n_}", x, y + 1, z + (1 if z < CZ else -1))
# ---- jardins, bambous, rochers, lampes
print("étangs", [bassin_j(*b) for b in ((65, 73, 9, 8), (-108, 14, 0, 0) if False else (-40, -86, 5, 4), (-22, 88, 4, 3), (-30, -128, 6, 4), (100, -96, 4, 3), (24, 134, 4, 4), (-60, -132, 0, 0) if False else (-24, 140, 4, 3))])
gq = random.Random(21); PL = []; geant_i = []
def libre_q(x, z, m=1): return not (math.hypot(x, z - CZ) > 145 and z < CZ - 110) and 85 < math.hypot(x, z - CZ) < 161 and not escalier_est(x, z) and not any(PAVE[x + p + X, z + q] or (x + p, z + q) in OCC1 or (x + p, z + q) in RESERVE for p in range(-m, m + 1) for q in range(-m, m + 1)) and w.name(x, HYI[x + X, z], z) in SOLS
bq = noise(340, 16)
for _ in range(9000):
    r, a = gq.uniform(86, 160), gq.uniform(0, 360); x, z = pol(r, a); b_ = bq[x + X, z]
    if b_ < .42 or not libre_q(x, z) or any((x - p) ** 2 + (z - q) ** 2 < (9 if b_ > .6 else 26) for p, q in PL): continue
    if r > 122 and gq.random() < .5: geant_i.append((x, z))
    else: touffe_i.append((x, z))
    PL.append((x, z)); OCC1.add((x, z))
    if len(PL) >= 330: break
def rocher_q(cx, cz, R, h):
    y = HYI[cx + X, cz]
    for x in range(cx - R - 1, cx + R + 2):
        for z in range(cz - R - 1, cz + R + 2):
            if not libre_q(x, z, 0): continue
            for c in range(-1, h + 1):
                if math.sqrt(((x - cx) / (R + .4)) ** 2 + ((z - cz) / (R - .3)) ** 2 + (max(0, c) / h) ** 2) < .92 + .5 * (m3[x + X, z] - .5): w.put(x, y + c, z, "moss_block" if rn(x, z + c) < .2 else roche_i(x, c, z)); OCC1.add((x, z))
nr = 0
for _ in range(1500):
    x, z = pol(gq.uniform(87, 158), gq.uniform(0, 360))
    if nr < 46 and libre_q(x, z, 2): rocher_q(x, z, *gq.choice(((2, 2), (3, 2), (3, 3), (4, 3), (4, 4), (5, 4)))); nr += 1
for i in range(26):
    x, z = pol(gq.uniform(88, 150), gq.uniform(0, 360))
    for u in range(-4, 5):
        for v in range(-4, 5):
            if math.hypot(u, v) < 4 * (.6 + .7 * m3[x + u + X, z + v]) and libre_q(x + u, z + v, 0):
                y = HYI[x + u + X, z + v]; w.put(x + u, y, z + v, "moss_block")
                if vide(x + u, y + 1, z + v): fleur(x + u, y + 1, z + v, POISONS[i % 3]) if rn(x + 7 * u, z + v) < .5 else w.put(x + u, y + 1, z + v, "fern")
LAMP = []; ordre = [c for c in cel2 if not PAVE[c[0] + X, c[1]] and 85 < c[2] < 161 and any(PAVE[c[0] + p + X, c[1] + q] for p, q in N4)]; gq.shuffle(ordre)
for x, z, r, a in ordre:
    y = HYI[x + X, z]
    if any((x - p) ** 2 + (z - q) ** 2 < 110 for p, q in LAMP) or (x, z) in RESERVE or (x, z) in OCC1 or not vide(x, y + 1, z, 3) or w.name(x, y, z) not in (*SOLS, "stone", "andesite", "tuff") or escalier_est(x, z): continue
    LAMP.append((x, z)); w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 2, z, MOD + ("floor_lamp" if r > 118 else "crystal_lamp_wood"), facing="south"); OCC1.add((x, z))
for (x, z) in ((0, 150), (0, 119), (0, 104), (108, 0)): lieu(f"axe {x} {z}", x, HYI[x + X, z + CZ] + 1, z + CZ)
print("lits des hameaux", LITS_Q[0], "+", sum(2 if b[7] == 1 else 1 for b in MAISONS), "| lampes", len(LAMP), "| bambous", len(PL), "| rochers", nr)
