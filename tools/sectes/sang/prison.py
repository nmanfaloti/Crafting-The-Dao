# La grande prison : un puits de cellules sous une cage thoracique géante. Deux étages de cachots autour du vide, des cages qui se balancent au milieu.
PFOND = -9; CAGES_P = []
def prison(b):
    x0, y0, z0, t = b["x"], b["y"], b["z"], b["t"]; s = Sub(x0, y0, z0, t); pr_ = random.Random(31); F = PFOND
    mur = lambda u, y, v: "polished_blackstone_bricks" if rn(u * 3 + y, v * 3 - y) < .5 else "cracked_polished_blackstone_bricks" if rn(v + y, u) < .3 else "nether_bricks"
    N_ = 10; pas = 2 * math.pi / N_
    for u in range(-15, 16):
        for v in range(-15, 16):
            r = math.hypot(u, v); a = math.atan2(v, u); p, q = s.xz(u, v); OCC.add((x0 + p, z0 + q))
            if r < 13.6:
                s.box(u, 1, v, u, 24, v, None)
                sect = (a + math.pi / 2) / pas; bord_s = abs(sect - math.floor(sect) - .5) * pas * r; cloison = (.5 * pas * r - bord_s) if False else abs((sect + .5) % 1 - .5) * pas * r; milieu = pas * r / 2
                # la cloison tombe au milieu de deux cachots ; la travée d'entrée est centrée sur la façade (v négatif)
                cl = abs(((a + math.pi / 2) / pas) % 1 - .5) * pas * r < .75
                for f, h in ((F, 8), (0, 6)):
                    if f == 0 and r < 7.4: s.box(u, 0, v, u, 0, v, None); continue
                    s.put(u, f, v, "polished_granite" if 7.4 <= r < 10 and (u + v) % 4 else "red_nether_bricks" if r < 10 else "nether_bricks" if pr_.random() < .6 else "soul_soil")
                    if f == F: s.put(u, f - 1, v, "nether_bricks"); s.box(u, f + 1, v, u, f + h - (0 if r < 7.4 else 1), v, None)
                    if f == F and r >= 7.4: s.put(u, -1, v, "nether_bricks")
                    if r >= 12.6: [s.put(u, y, v, mur(u, y, v)) for y in range(f + 1, f + h + 2 if f else 8)]
                    elif r >= 10 and cl and not (f == 0 and v < -9 and abs(u) < 4): [s.put(u, y, v, mur(u, y, v)) for y in range(f + 1, f + h + (1 if f == 0 else 0))]
                    elif 10 <= r < 11 and not (f == 0 and v < -9 and abs(u) < 4):
                        porte = abs((((a + math.pi / 2) / pas + .5) % 1) - .5) * pas * r < 1.1
                        [s.put(u, y, v, "iron_bars", waterlogged="false") for y in range(f + (4 if porte else 1), f + h - 1)]; s.put(u, f + h - 1, v, "nether_bricks") if f == 0 else None
                if r >= 9.4: s.put(u, 7 + int((13.6 - r) * .8), v, "nether_bricks"); s.put(u, 8 + int((13.6 - r) * .8), v, "nether_brick_slab", **SL) if (13.6 - r) * .8 % 1 > .5 else None          # l'auvent au-dessus des cachots
                if 7.4 <= r < 8.3 and vide(x0 + p, y0 + 1, z0 + q): s.put(u, 1, v, "nether_brick_fence", waterlogged="false")
            elif r < 15 and not (v < -12 and abs(u) < 3): s.put(u, 1, v, "nether_brick_slab", **SL)
    for v in range(-15, -9):                                              # l'entrée : un couloir de cinq de large, bordé de crocs
        for u in range(-2, 3): s.box(u, 1, v, u, 5, v, None); s.put(u, 0, v, "polished_granite")
        for u in (-3, 3): s.box(u, 1, v, u, 6, v, "polished_blackstone_bricks") if v < -10 else None
        s.box(-3, 6, v, 3, 6, v, "nether_bricks")
    for u in range(-2, 3): s.put(u, 5, -14, "pointed_dripstone", thickness="tip", vertical_direction="down", waterlogged="false"); s.put(u, 5, -13, "iron_bars", waterlogged="false")
    for sg in (-1, 1): s.put(sg * 3, 4, -16, MOD + "demon_mask", facing="north"); s.put(sg * 5, 1, -15, None); s.put(sg * 5, 1, -15, MOD + "blood_brazier", facing="north", lit="true")
    # l'escalier descend le long du puits sur un peu plus d'un demi-tour ; il part à droite de l'entrée
    A0, A1 = -math.pi / 2 + .75, math.pi * .86
    for u in range(-8, 9):
        for v in range(-8, 9):
            r = math.hypot(u, v); a = math.atan2(v, u)
            if not 4.2 <= r < 7.6 or not A0 <= a <= A1 + .1: continue
            h2 = max(2 * F, round(-2 * -F * min(1, (a - A0) / (A1 - A0)))); y = h2 // 2
            if y <= F: continue
            s.put(u, y, v, "red_nether_bricks"); s.put(u, y - 1, v, "nether_bricks"); s.put(u, y + 1, v, "red_nether_brick_slab", **SL) if h2 % 2 else s.put(u, y + 1, v, None) if y < 0 else None
            if r < 5: s.put(u, y + 1, v, "nether_brick_fence", waterlogged="false")
    for u in range(-8, 9):                                                # le palier du haut s'ouvre sur l'escalier
        for v in range(-8, 9):
            r = math.hypot(u, v); a = math.atan2(v, u)
            if 7 <= r < 8.6 and A0 - .05 < a < A0 + .42: s.put(u, 1, v, None)
    for u in range(-3, 4):                                                # au fond, une mare de sang sous les cages
        for v in range(-3, 4):
            r = math.hypot(u, v)
            if 1 < r < 2.9: s.put(u, F, v, "water", level="0")
            elif r < 3.7: s.put(u, F, v, "bone_block", axis="y")
    # cachots
    for f in (F, 0):
        for i in range(N_):
            a = -math.pi / 2 + i * pas; e, g = math.cos(a), math.sin(a)
            if f == 0 and i == 0: continue
            fa = "west" if abs(e) > abs(g) and e > 0 else "east" if abs(e) > abs(g) else "north" if g > 0 else "south"; u, v = round(e * 11.7), round(g * 11.7); u2, v2 = round(e * 11.6 - g * 2), round(g * 11.6 + e * 2); u3, v3 = round(e * 11.6 + g * 2), round(g * 11.6 - e * 2)
            for (p, q), n in (((u, v), "chained_skeleton" if i % 3 else "soul_jar"), ((u2, v2), ":hay_block"), ((u3, v3), "skull")):
                if s.get(p, f + 1, q) is None and s.get(p, f, q): s.put(p, f + 1, q, "hay_block", axis="y") if n[0] == ":" else s.put(p, f + 1, q, "skeleton_skull", rotation="0", powered="false") if n == "skull" else s.put(p, f + 1, q, MOD + n, facing=fa)
            c, d = -math.pi / 2 + (i + .5) * pas, 9.2; p, q = round(math.cos(c) * d), round(math.sin(c) * d); yl = -2 if f else 6
            if s.get(p, yl, q) is None: s.put(p, yl, q, MOD + "palace_lantern", facing="south"); s.put(p, yl + 1, q, "nether_bricks") if s.get(p, yl + 1, q) is None else None
    b["haut"] = 7; s.esc = []; MAIS[b["nom"]] = (s, 13, 13, 7); PRISONS.append((s, b))
    p, q = s.xz(4, -16); panneau(x0 + p, y0 + 2, z0 + q, t, "Grande prison"); p, q = s.xz(0, -11); lieu("grande prison", x0 + p, y0 + 1, z0 + q); p, q = s.xz(-4, 4); lieu("fond de la prison", x0 + p, y0 + F + 1, z0 + q); p, q = s.xz(0, 9); lieu("galerie de la prison", x0 + p, y0 + 1, z0 + q)
PRISONS = []
def cage_os(s):
    """La cage thoracique qui ferme le puits ; à poser quand les outils de l'arbre existent."""
    loc = lambda u, y, v: (s.p[0] + s.xz(u, v)[0], s.p[1] + y, s.p[2] + s.xz(u, v)[1]); T_ = 21
    for i in range(12):
        a = (i + .5) * math.pi / 6; e, g = math.cos(a), math.sin(a)
        tube([loc(e * 15, -2, g * 15), loc(e * 18.5, 11, g * 18.5), loc(e * 13, T_ + 2, g * 13), loc(e * 2, T_, g * 2)], 1.6, .9, os_b)
    boule(*loc(0, T_, 0), 3, os_b); tube([loc(0, -1, 15), loc(0, 16, 21), loc(0, T_ + 9, 10), loc(0, T_, 0)], 2.4, 1.8, os_b)          # la colonne, à l'arrière
    for i in range(9): t = i / 8; u = np.array(loc(0, -1, 15)) * (1 - t) ** 3 + 3 * t * (1 - t) ** 2 * np.array(loc(0, 16, 21)) + 3 * t * t * (1 - t) * np.array(loc(0, T_ + 9, 10)) + t ** 3 * np.array(loc(0, T_, 0)); boule(*u, 2.9, "calcite")
    for (u, v), y in zip(((0, 0), (2, -2), (-2, 2), (-3, -2), (3, 2)), (2, 7, 5, 9, 11)): CHAINES.append((*loc(u, y, v), T_ + s.p[1]))
