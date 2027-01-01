# L'entrée : place, ravin et pont, puis un châtelet entre deux tours où s'enroulent deux serpents de cuivre.
y0 = L[0]
def cone(s, R, y, pente=.8, courbe=.05, bec=2.4, cx=0, cz=0, trou=0):
    """Toit rond à bord relevé, posé sur le centre de s ; renvoie le sommet."""
    R2 = R + bec; hm = 0
    for u in range(-int(R2) - 1, int(R2) + 2):
        for v in range(-int(R2) - 1, int(R2) + 2):
            r = math.hypot(u, v)
            if r > R2 or r < trou: continue
            h2 = round(2 * ((R2 - r) * pente + courbe * max(0, R * .85 - r) ** 1.7 + .07 * max(0, r - R + .5) ** 2)); yy = y + h2 // 2; hm = max(hm, yy)
            fam = "polished_blackstone_brick" if r > R2 - 1 or r < 1.5 else "deepslate_tile" if rn(u + s.p[0], v + s.p[2]) > .12 else "cobbled_deepslate"
            n = {"polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_tile": "deepslate_tiles", "cobbled_deepslate": "cobbled_deepslate"}[fam]
            s.put(u, yy - 1, v, n if r > R2 - 1 else "dark_oak_planks"); s.put(u, yy, v, n); s.put(u, yy + 1, v, fam + "_slab", **SL) if h2 % 2 else None
    return hm

PANNEAUX = {}
def panneau(x, y, z, turn, *t):
    if w.get(x, y, z) is not None: return
    w.put(x, y, z, "dark_oak_sign", rotation=str([8, 12, 0, 4][turn]), waterlogged="false")
    vide_ = {"messages": ['""'] * 4, "color": "black", "has_glowing_text": False}
    PANNEAUX[x, y, z] = {"id": "minecraft:sign", "is_waxed": True, "back_text": vide_, "front_text": {"messages": ['"' + q + '"' for q in ([""] + list(t) + ["", "", ""])[:4]], "color": "yellow", "has_glowing_text": True}}

# ---- ravin : pieux, brume verte au fond ; pont de pierre à trois arches
for i, k in np.argwhere(RAVIN).tolist():
    x, z = i - X, k; w.fill(x, y0 - 16, z, x, y0 + 12, z, None); q = rn(x, z); w.put(x, y0 - 17, z, "verdant_froglight" if q < .05 else "moss_block" if q < .4 else "mossy_cobblestone" if q < .7 else "deepslate", **({"axis": "y"} if q < .05 else {}))
    if .72 < q < .86 and abs(x) > 6:
        n = 2 + int(q * 97) % 4
        for c in range(n): w.put(x, y0 - 16 + c, z, "pointed_dripstone", thickness="tip" if c == n - 1 else "frustum" if c == n - 2 else "base" if c == 0 else "middle", vertical_direction="up", waterlogged="false")
for x in range(-16, 17):                                                  # la place, dallée en éventail
    for z in range(33, CZ - 169):
        r, a = math.hypot(x, z - CZ), ANG[x + X, z]
        if RAVIN[x + X, z] or r > 216: continue
        ax = abs(x); w.put(x, y0, z, "polished_blackstone" if ax == 6 else "polished_andesite" if ax < 2 else "stone_bricks" if ax < 6 and rn(x, z) < .6 else "andesite" if ax < 6 else "polished_andesite" if int(r) % 7 == 0 else "stone_bricks" if rn(x, z) < .5 else "tuff_bricks" if rn(z, x) < .5 else "mossy_stone_bricks")
        w.fill(x, y0 + 1, z, x, y0 + 14, z, None)
P0, P1 = CZ - 196, CZ - 178
for z in range(P0, P1 + 1):
    t = (z - P0) / (P1 - P0); h2 = round(2 * 1.6 * math.sin(math.pi * t)); arche_ = 5 - 7 * abs(math.sin(math.pi * t * 3)) ** .6
    for x in range(-6, 7):
        bas = y0 - 3 + int(arche_ * .5) - (0 if abs(math.sin(math.pi * t * 3)) > .25 else 16)
        w.fill(x, max(y0 - 17, min(bas, y0 - 1)), z, x, y0 + h2 // 2, z, "polished_blackstone_bricks" if abs(x) > 4 else "stone_bricks")
        if abs(x) == 6: w.put(x, y0 + h2 // 2 + 1, z, "polished_blackstone_bricks" if z % 6 == 0 else "polished_blackstone_brick_wall"); w.put(x, y0 + h2 // 2 + 2, z, MOD + "crystal_lamp_wood", facing="north") if z % 6 == 0 else None
        else: w.put(x, y0 + h2 // 2, z, "polished_andesite" if abs(x) < 2 else "stone_bricks"); w.put(x, y0 + h2 // 2 + 1, z, "stone_brick_slab" if abs(x) > 1 else "polished_andesite_slab", **SL) if h2 % 2 else None

# ---- châtelet
g = Sub(0, y0, CZ - 162)                                                  # -v = dehors
g.box(-13, 1, -12, 13, 46, 12, None)
for u in range(-13, 14):
    for v in range(-8, 9):
        ent = abs(u) <= 5
        for c in range(0, 17):
            voute = c <= 11 - (0 if abs(u) < 3 else abs(u) - 2) and ent
            if c and voute: g.put(u, c, v, None); continue
            if c == 0: g.put(u, 0, v, "polished_andesite" if abs(u) < 2 else "polished_blackstone" if abs(u) == 5 else "stone_bricks"); continue
            x, z = g.xz(u, v); g.put(u, c, v, "polished_blackstone_bricks" if ent or abs(u) == 6 or c > 14 else pierre(u, c, v) if c < 6 + (abs(u) % 3 == 0) else pise(x, c, z + CZ - 162) if IN(x, z + CZ - 162) else "packed_mud")
for v in (-9, 9):                                                         # encadrement de pierre noire, linteau, bannières
    for u in (-7, 7): g.box(u, 1, v, u, 13, v, "polished_blackstone_bricks"); g.put(u, 14, v, "chiseled_polished_blackstone")
    g.box(-8, 13, v, 8, 13, v, "polished_blackstone_bricks"); g.box(-5, 12, v, 5, 12, v, "dark_oak_planks")
    for u in (-10, 10): g.put(u, 11, v, MOD + "temple_banner", facing="north" if v < 0 else "south"); g.put(u, 7, v, MOD + "temple_banner", facing="north" if v < 0 else "south")
for u, f in ((-5, "east"), (5, "west")):                                  # vantaux ouverts, cloutés de cuivre
    for v in range(-6, 0):
        for c in range(1, 9): g.put(u, c, v, "waxed_oxidized_cut_copper" if c % 3 == 0 and v % 2 == 0 else "dark_oak_planks")
for v in (-4, 0, 4): g.put(0, 11, v, "chain", axis="y", waterlogged="false"); g.put(0, 10, v, MOD + "palace_lantern", facing="south")
def etage_bois(b, d, y1, h):
    """Un étage à colonnes et fenêtres au-dessus de la porte."""
    for u in range(-b, b + 1):
        for v in range(-d, d + 1):
            if max(abs(u) - b, abs(v) - d) < 0: g.put(u, y1, v, "dark_oak_planks"); continue
            for c in range(h):
                p = (abs(v) == d and u % 4 == 0) or (abs(u) == b and v % 4 == 0) or abs(u) == b and abs(v) == d
                g.put(u, y1 + c, v, RED if p else "dark_oak_fence" if 1 <= c < h - 1 else "dark_oak_planks", **({"axis": "y"} if p else {"waterlogged": "false"} if 1 <= c < h - 1 else {}))
D.roof(g, -18, -13, 18, 13, 17, 7, hole=(-12, -7, 12, 7), lift=5, reach=7); g.box(-12, 17, -7, 12, 20, 7, "dark_oak_planks"); etage_bois(12, 7, 20, 6)
D.roof(g, -16, -11, 16, 11, 26, 5, hole=(-9, -5, 9, 5), lift=4, reach=6); g.box(-9, 26, -5, 9, 28, 5, "dark_oak_planks"); etage_bois(9, 5, 28, 5)
D.roof(g, -14, -10, 14, 10, 33, 15, 5, lift=5, reach=7)
for u in range(-12, 13, 6):
    for v in (-10, 10): g.put(u, 17, v, "chain", axis="y", waterlogged="false") if g.get(u, 17, v) is None else None
g.box(-3, 22, -8, 3, 25, -8, "polished_blackstone"); g.box(-2, 23, -8, 2, 24, -8, "waxed_oxidized_cut_copper"); g.put(0, 23, -8, "verdant_froglight", axis="y"); g.put(0, 24, -8, "verdant_froglight", axis="y")

# ---- deux tours rondes et leurs serpents
def boule(x, y, z, r, n):
    k = int(r + 1)
    for a in range(-k, k + 1):
        for b in range(-k, k + 1):
            for c in range(-k, k + 1):
                if a * a + b * b + c * c <= r * r + .2: w.put(round(x) + a, round(y) + b, round(z) + c, n(b) if callable(n) else n)
for sg in (-1, 1):
    tx, tz = sg * 22, CZ - 166; t = Sub(tx, y0, tz)
    for u in range(-13, 14):
        for v in range(-13, 14):
            r = math.hypot(u, v); a = math.degrees(math.atan2(u, -v)) % 360
            if r < 11: t.box(u, 1, v, u, 48, v, None)
            for c in range(-6, 33):
                rr = 8.2 + max(0, 7 - c) * .34
                if r <= rr and (r > rr - 2.2 or c < 26): t.put(u, c, v, pierre(tx + u, c, tz + v) if c < 9 + 3 * pn[(tx + u) + X, tz + v] else pise(tx + u, c, tz + v))
            if 7.2 < r <= 8.6 and 27 <= c + 0 and False: pass
            if r <= 8.4 and min(a % 45, 45 - a % 45) * math.pi / 180 * r > 1.2: t.box(u, 28, v, u, 30, v, None) if r > 6 else None
    for a in range(0, 360, 45): (px, pz) = (round(8 * math.sin(math.radians(a))), round(-8 * math.cos(math.radians(a)))); t.box(px, 27, pz, px, 32, pz, RED, axis="y")
    for u in range(-6, 7):
        for v in range(-6, 7):
            if math.hypot(u, v) < 6.2: t.box(u, 28, v, u, 31, v, None); t.put(u, 27, v, "dark_oak_planks")
    t.put(0, 28, 0, MOD + "soul_brazier", facing="north") ; cone(t, 9, 33, .95, .06, 3); top_ = max(c for c in range(30, 60) if t.get(0, c, 0)); t.box(0, top_, 0, 0, top_ + 2, 0, "polished_blackstone"); t.put(0, top_ + 3, 0, "lightning_rod", facing="up", powered="false", waterlogged="false")
    n = 520; pts = []
    for i in range(n + 1):                                                # le corps monte en spirale, puis la tête sort vers le visiteur
        q = i / n; a = math.pi * (.2 + 4.55 * q); rr = 10 + max(0, 7 - 25 * q) * .34
        pts.append((tx + sg * rr * math.sin(a), y0 + 1.5 + 21.5 * q, tz + rr * math.cos(a), .7 + 1.15 * min(1, q * 2.4)))
    ex, ey, ez, _ = pts[-1]; hx, hy, hz = tx - sg * 5, y0 + 21, tz - 19
    for i in range(41):
        q = i / 40; pts.append((ex + (hx - ex) * q, ey + 4.5 * math.sin(math.pi * q) + (hy - ey) * q, ez + (hz - ez) * q, 1.85))
    for i, (px, py, pz, r) in enumerate(pts): boule(px, py, pz, r, lambda b, i=i, r=r: "dark_prismarine" if b >= r - .6 else "waxed_weathered_cut_copper" if b <= -r + .8 else "waxed_oxidized_cut_copper" if (i // 9) % 3 else "waxed_oxidized_copper")
    for a in range(-3, 4):                                                # tête : museau large, yeux verts, crocs
        for b in range(-2, 4):
            for c in range(-5, 4):
                if (a / 3.2) ** 2 + ((b - .4) / 2.5) ** 2 + (c / 5) ** 2 <= 1: w.put(round(hx) + a, round(hy) + b, round(hz) + c, "dark_prismarine" if b > 1 else "waxed_oxidized_cut_copper" if b > -1 else "waxed_weathered_cut_copper")
    hx, hy, hz = round(hx), round(hy), round(hz)
    for a in (-3, 3): w.put(hx + a, hy + 1, hz - 2, "verdant_froglight", axis="y"); w.put(hx + (a // 3) * 2, hy + 3, hz + 1, "dark_prismarine"); w.put(hx + (a // 3) * 2, hy + 4, hz + 2, "dark_prismarine_slab", **SL)
    for a in (-1, 1): w.fill(hx + a, hy - 4, hz - 3, hx + a, hy - 2, hz - 3, "quartz_pillar", axis="y")
    w.put(hx, hy - 1, hz - 5, "redstone_block"); w.put(hx, hy - 1, hz - 6, "red_nether_brick_wall")
    lion(sg * 10, y0, CZ - 205, sg > 0)
panneau(8, y0 + 1, CZ - 198, 0, "Clan Tang", "Regarde où", "tu marches"); lieu("place", 0, y0 + 1, CZ - 204); lieu("sous le châtelet", 0, y0 + 1, CZ - 162); lieu("pont du ravin", 0, y0 + 2, CZ - 187)
