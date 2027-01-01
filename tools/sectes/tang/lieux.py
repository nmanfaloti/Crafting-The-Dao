# Tour des Quatre Sceaux, étang, salle des ancêtres, dédale, jardin de poison, cour d'entraînement, trois maisons rondes, meubles.
lq = random.Random(12)
POISONS = [MOD + n for n in ("viper_lily", "widow_bell", "ghost_poppy")]
def fleur(x, y, z, f): w.put(x, y, z, f, facing=lq.choice(["north", "south", "east", "west"]))
def vide(x, y, z, n=1): return all(w.get(x, y + c, z) is None for c in range(n))
def tuile(n): return {"polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_tile": "deepslate_tiles", "cobbled_deepslate": "cobbled_deepslate"}[n]

# ---- étang : fond de verre, l'arène secrète est dessous
y3 = L[3]
for x, z, r, a in CEL:
    if r < 19.5 + 1.2 * math.sin(math.radians(a) * 3):
        if r < 8.2: w.fill(x, y3 - 5, z, x, y3, z, "polished_blackstone_bricks" if r > 7.2 else "deepslate_tiles")
        else:
            w.fill(x, y3 + 1, z, x, y3 + 4, z, None)
            verre = r < 18.4 and x * x % 7 != 1
            w.put(x, y3 - 4, z, ("lime_stained_glass" if rn(x, z) < .25 else "cyan_stained_glass" if rn(z, x) < .4 else "glass") if r < 18.4 else "deepslate_tiles")
            w.fill(x, y3 - 3, z, x, y3 - 1, z, "water", level="0"); w.put(x, y3, z, None)
for x, z, r, a in CEL:                                                    # margelle de l'étang
    if w.get(x, y3, z) is None and r < 22:
        for p, q in N4:
            n = w.name(x + p, y3, z + q)
            if n and w.name(x + p, y3 - 1, z + q) != "water" and math.hypot(x + p, z + q - CZ) > 15: w.put(x + p, y3, z + q, "polished_blackstone_bricks")
PONT = [(4, -23), (4, -15), (-3, -15), (-3, -8)]                          # pont en zigzag : les démons vont tout droit
for (a, b), (c, d) in zip(PONT, PONT[1:]):
    for x in range(min(a, c) - 1, max(a, c) + 2):
        for z in range(min(b, d) - 1, max(b, d) + 2):
            if math.hypot(x, z) > 8 and w.name(x, y3 - 1, CZ + z) == "water": w.put(x, y3, CZ + z, "dark_oak_planks"); 
for x in range(-7, 9):
    for z in range(-24, -7):
        if w.name(x, y3, CZ + z) == "dark_oak_planks":
            for p, q in N4:
                if w.name(x + p, y3 - 1, CZ + z + q) == "water" and w.get(x + p, y3, CZ + z + q) is None: w.put(x + p, y3, CZ + z + q, "dark_oak_slab", **ST); w.put(x + p, y3 + 1, CZ + z + q, "dark_oak_fence", waterlogged="false")
for i in range(26):                                                       # lotus et nénuphars, par groupes
    a, r = lq.choice([(40, 14), (128, 13), (200, 15), (238, 12), (310, 14)]); x, z = pol(r + lq.uniform(-3, 3), a + lq.uniform(-14, 14))
    if w.name(x, y3 - 1, z) == "water" and vide(x, y3, z): fleur(x, y3, z, MOD + "ink_lotus") if lq.random() < .6 else w.put(x, y3, z, "lily_pad")

# ---- la tour : un étage par cercle, un coeur de formation à chaque étage
tw = Sub(0, 0, CZ)
def octo(u, v, m, c): return max(abs(u), abs(v)) <= m and abs(u) + abs(v) <= c
TOURNE = [(3, v) for v in range(-3, 3)] + [(u, 3) for u in range(3, -3, -1)] + [(-3, v) for v in range(3, -3, -1)] + [(u, -3) for u in range(-3, 3)]
for i in (3, 2, 1, 0):
    y = L[i]
    for u in range(-7, 8):
        for v in range(-7, 8):
            if octo(u, v, 7, 10) and (i < 3 or octo(u, v, 7, 9)): tw.put(u, y, v, "polished_blackstone_bricks" if not octo(u, v, 6, 9) else "dark_oak_planks" if not octo(u, v, 2, 3) else "polished_andesite")
            if not octo(u, v, 5, 8): continue
            mur_ = not octo(u, v, 4, 7)
            for c in range(1, 10):
                if not mur_: tw.put(u, y + c, v, None); continue
                coin = abs(u) == 5 and abs(v) == 3 or abs(u) == 3 and abs(v) == 5 or abs(u) + abs(v) == 8
                if coin: tw.put(u, y + c, v, RED, axis="y")
                elif abs(u) <= 1 and abs(v) == 5 or abs(v) <= 1 and abs(u) == 5: tw.put(u, y + c, v, None if c <= 3 and (i < 3 or v < 0) else "dark_oak_planks" if c in (4, 9) else "dark_oak_fence" if c in (6, 7) else pise(u, y + c, v + CZ), **({"waterlogged": "false"} if c in (6, 7) else {}))
                else: tw.put(u, y + c, v, "stone_bricks" if c == 1 else "dark_oak_planks" if c == 9 else pise(u, y + c, v + CZ))
    if i < 3:                                                             # balcon autour, au niveau du cercle
        for u in range(-7, 8):
            for v in range(-7, 8):
                if octo(u, v, 7, 10) and not octo(u, v, 6, 9): tw.put(u, y + 1, v, "dark_oak_fence", waterlogged="false")
    D.roof(tw, -9, -9, 9, 9, y + 7, 5, hole=(-5, -5, 5, 5), lift=3, reach=5)
    for u, v in ((5, 5), (5, -5), (-5, 5), (-5, -5), (5, 4), (4, 5), (-5, 4), (-4, 5), (5, -4), (4, -5), (-5, -4), (-4, -5)):
        for c in range(7, 10): tw.put(u, y + c, v, "deepslate_tiles") if tw.get(u, y + c, v) is None else None
    for u in (-2, 2):
        for v in (-2, 2): tw.put(u, y + 1, v, MOD + ("crystal_lamp_wood", "crystal_lamp_wood", "crystal_lamp_qi", "crystal_lamp_fire")[i if i else 0] if False else MOD + ["crystal_lamp_wood", "crystal_lamp_qi", "crystal_lamp_fire", "soul_brazier"][i], facing="south")
for i in (3, 2, 1):                                                       # un seul escalier, le long des murs
    y = L[i]; d0_ = {3: 2, 2: 14, 1: 2}[i]
    for k in range(1, 11):
        (u, v), (a, b) = TOURNE[(d0_ + k) % 24], TOURNE[(d0_ + k - 1) % 24]; f = {(0, 1): "south", (0, -1): "north", (1, 0): "east", (-1, 0): "west"}[(u - a, v - b)]
        if k >= 7: tw.put(u, L[i - 1], v, None)
        tw.put(u, y + k, v, "dark_oak_stairs", facing=f, half="bottom")
        if k > 1: tw.put(u, y + k - 1, v, "dark_oak_planks")
    for k in range(6, 10):                                                # garde-corps autour de la trémie
        u, v = TOURNE[(d0_ + k) % 24]
        for a, b in N4:
            if octo(u + a, v + b, 2, 3) and tw.get(u + a, L[i - 1] + 1, v + b) is None: tw.put(u + a, L[i - 1] + 1, v + b, "dark_oak_fence", waterlogged="false")
D.roof(tw, -9, -9, 9, 9, L[0] + 10, 15, lift=5, reach=6); D.spire(tw, max(k for k in range(L[0] + 10, TOP) if tw.get(0, k, 0)) + 1)
for i in range(4): lieu(f"sceau {i}", 0, L[i] + 1, CZ - 1)

# ---- formations : un coeur au centre et quatre coins sur chaque cercle
FORMATIONS = [("illusion_mist", 54, 0, 24, "rune"), ("labyrinth", 42, 450, 9, "rune"), ("ten_thousand_swords", 28, 2700, 9, "flag"), ("immortal_extermination", 17, 13500, 9, "flag")]
def coins(i): d = FORMATIONS[i][1]; return [(a * d, L[i] + 1, CZ + b * d) for a in (-1, 1) for b in (-1, 1)]
RESERVE = {(x + a, z + b) for i in range(4) for x, _, z in coins(i) for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)}
def socle():
    for i in range(4):
        for x, y, z in coins(i):
            for a in range(-2, 3):
                for b in range(-2, 3):
                    if abs(a) + abs(b) < 4:
                        w.fill(x + a, y, z + b, x + a, y + 2, z + b, None)
                        if w.name(x + a, y - 1, z + b) != "water": w.put(x + a, y - 1, z + b, "polished_blackstone_bricks" if abs(a) + abs(b) == 3 or max(abs(a), abs(b)) == 2 else "chiseled_polished_blackstone" if a or b else "polished_blackstone")

# ---- salle des ancêtres, creusée au sud du dernier cercle : c'est elle qui cache le passage
an = Sub(0, y3, CZ, 2)                                                    # -v = sud
an.box(-10, 1, -45, 10, 9, -26, None); an.box(-10, 0, -44, 10, 0, -28, "polished_blackstone_bricks"); an.box(-11, 1, -45, 11, 9, -45, "stone_bricks")
for u in range(-11, 12):
    for v in range(-45, -29):
        if abs(u) == 11: an.box(u, 0, v, u, 9, v, "stone_bricks")
        elif v > -45: an.put(u, 9, v, "dark_oak_planks"); an.put(u, 0, v, "smooth_stone" if abs(u) < 2 else "polished_blackstone_bricks" if (u + v) % 3 else "deepslate_tiles")
an.box(-10, 1, -45, 10, 8, -45, WALL); an.box(-10, 1, -44, -10, 8, -30, WALL); an.box(10, 1, -44, 10, 8, -30, WALL)
for u in range(-10, 11):
    for c in range(1, 10): an.put(u, c, -30, "dark_oak_planks" if c >= 7 else RED if u in (-10, -5, 5, 10) else None if abs(u) < 5 else "dark_oak_fence" if c in (3, 4, 5) else WALL, **({"axis": "y"} if u in (-10, -5, 5, 10) and c < 7 else {"waterlogged": "false"} if abs(u) > 5 and c in (3, 4, 5) else {}))
for u in (-7, 7):
    for v in (-41, -36, -32): an.box(u, 1, v, u, 8, v, RED, axis="y"); an.put(u - (1 if u > 0 else -1), 5, v, MOD + "palace_lantern", facing="south"); an.put(u - (1 if u > 0 else -1), 6, v, "dark_oak_planks"); an.box(u - (1 if u > 0 else -1), 7, v, u - (1 if u > 0 else -1), 8, v, "chain", axis="y", waterlogged="false")
for k in range(3):                                                        # autel en gradins, au fond ; le passage est derrière le paravent de droite
    an.box(-5 + k, 1 + k, -44, 4 - k, 1 + k, -42 + -k, "polished_blackstone_bricks" if k < 2 else "dark_oak_planks")
for u in range(-3, 3): an.put(u, 4 if -3 <= u <= 2 else 3, -44, MOD + "ancestor_tablet", facing="south") if u != -4 else None
for u in (-4, 3): an.put(u, 3, -43, MOD + "crystal_lamp_wood", facing="south")
an.put(0, 2, -42, MOD + "incense_burner", facing="south") if an.get(0, 2, -42) is None else None
an.put(-1, 1, -40, MOD + "incense_burner", facing="south")
for u in (-3, 2): an.put(u, 1, -40, MOD + "fruit_offering", facing="south"); an.put(u, 1, -38, MOD + "prayer_cushion", facing="north")
for u in (-9, 9): [an.put(u, 1, v, MOD + n, facing="east" if u < 0 else "west") for v, n in ((-39, "sword_rack"), (-34, "scroll_rack"))]
for v in (-43, -42): an.put(9, 5, v, None)
for x, z, r, a in CEL:                                                    # l'auvent du cercle continue au-dessus de l'entrée
    if 25 <= r < 31 and abs(x) <= 10 and z > CZ: w.fill(x, y3 + 1, z, x, y3 + 6, z, None) if r < 29.4 else None
lieu("salle des ancêtres", 0, y3 + 1, CZ + 35)

# ---- dédale de bambou du deuxième cercle : trois haies rondes, des brèches décalées, des cloisons
y1 = L[1]; HAIES = [(51.5, (20, 78, 135, 205, 262, 330)), (56, (48, 108, 160, 232, 298, 350)), ]
cl_ = [(52.5, 56, a) for a in (34, 150, 246)] + [(57, 60.4, a) for a in (72, 190, 318)]
for x, z, r, a in CEL:
    if not 46 < r < 62 or (x, z) in RESERVE or pres_escalier(a, 1, r, 7) or pres_escalier(a, 2, r, 7): continue
    haie = any(R <= r < R + 1.1 and all(ecart(a, b) * math.pi / 180 * r > 1.9 for b in br) for R, br in HAIES) or any(r0 <= r < r1 and ecart(a, b) * math.pi / 180 * r < .75 for r0, r1, b in cl_)
    if haie:
        h = 4 + (rn(x, z) > .6)
        for c in range(1, h + 1): w.put(x, y1 + c, z, "bamboo_block" if c < h and rn(x * 5 + z, 3) < .75 else "azalea_leaves", **({"axis": "y"} if c < h and rn(x * 5 + z, 3) < .75 else {"persistent": "true", "distance": "7", "waterlogged": "false"}))
        w.put(x, y1, z, "coarse_dirt")
for R, br in HAIES:
    for j, b in enumerate(br):
        x, z = pol(R + .5, b + 180 / R * 1.9 / math.pi * 1.25)
        w.put(x, y1 + 6, z, MOD + "crystal_lamp_qi", facing="south") if w.get(x, y1 + 5, z) else None

# ---- jardin de nuit du troisième cercle : massifs vénéneux, mares noires, fils tendus entre des pieux
y2 = L[2]; nm_ = noise(310, 5)
MASSIFS = [(42.2, a, lq.uniform(3.2, 5.2), POISONS[j % 3]) for j, a in enumerate((22, 48, 70, 116, 142, 163, 200, 222, 243, 296, 320, 345))] + [(33.4, a, 2.6, POISONS[(j + 1) % 3]) for j, a in enumerate((10, 60, 130, 168, 212, 310, 340))]
for r0, a0, l, f in MASSIFS:
    cx, cz = r0 * math.sin(math.radians(a0)), CZ - r0 * math.cos(math.radians(a0))
    for x in range(int(cx - 7), int(cx + 8)):
        for z in range(int(cz - 7), int(cz + 8)):
            r = math.hypot(x, z - CZ); a = math.degrees(math.atan2(x, CZ - z)) % 360
            if not 30.3 < r < 43.8 or (x, z) in RESERVE or pres_escalier(a, 3, r, 7) or pres_escalier(a, 2, r, 7) or abs(r - allee_r(2, a)) < 2.3 or not vide(x, y2 + 1, z): continue
            d = math.hypot(ecart(a, a0) * math.pi / 180 * r / l, (r - r0) / 2.7) + .5 * (nm_[x + X, z] - .5)
            if d > 1.15: continue
            if d > .95: w.put(x, y2 + 1, z, ("cobbled_deepslate_slab", "mossy_cobblestone_slab", "tuff_slab")[int(rn(x, z) * 2.99)], **SL) if rn(z, x) < .7 else None; continue
            w.put(x, y2, z, "moss_block" if rn(x, z) < .5 else "podzol", **({} if rn(x, z) < .5 else {"snowy": "false"})); q = lq.random()
            if q < .5 * (1.35 - d): fleur(x, y2 + 1, z, f)
            elif q < .75: w.put(x, y2 + 1, z, "fern" if q < .6 else "short_grass")
for a0, r0 in ((35, 41.5), (212, 42), (283, 41.6)):                       # mares
    for x, z, r, a in CEL:
        if ecart(a, a0) * math.pi / 180 * r < 3.4 - abs(r - r0) * .8 and abs(r - r0) < 2.4 and vide(x, y2 + 1, z) and (x, z) not in RESERVE and not pres_escalier(a, 3, r, 7):
            w.put(x, y2 - 1, z, "black_concrete"); w.put(x, y2, z, "water", level="0")
            for p, q in N4:
                if w.name(x + p, y2, z + q) in ("grass_block", "podzol", "moss_block", "coarse_dirt", "gravel"): w.put(x + p, y2, z + q, "polished_blackstone_bricks" if rn(x + p, z) < .6 else "moss_block")
for a0 in (14, 58, 125, 155, 208, 235, 305, 335):                         # fils à couper : deux pieux, un fil au travers de l'allée
    (xa, za), (xb, zb) = pol(35, a0), pol(41, a0)
    ang = min((0, 90, 180, 270), key=lambda b: ecart(a0, b)); hz = ang in (90, 270)
    x, z = pol(38, a0); pts = [(x + k, z) if hz else (x, z + k) for k in range(-3, 4)]
    if all(vide(p, y2 + 1, q, 2) and w.name(p, y2, q) not in (None, "water") and (p, q) not in RESERVE for p, q in pts):
        for k, (p, q) in enumerate(pts):
            if k in (0, 6): w.fill(p, y2 + 1, q, p, y2 + 2, q, "dark_oak_fence", waterlogged="false"); w.put(p, y2 + 3, q, MOD + "crystal_lamp_wood", facing="south")
            else: w.put(p, y2 + 1, q, "tripwire", attached="false", disarmed="false", powered="false", **({"east": "true", "west": "true", "north": "false", "south": "false"} if hz else {"north": "true", "south": "true", "east": "false", "west": "false"}))
lieu("jardin de poison", *(pol(38, 330)[0], y2 + 1, pol(38, 330)[1])); lieu("jardin de poison sud", *(pol(38, 190)[0], y2 + 1, pol(38, 190)[1]))
for a in (60, 100, 175, 225, 300, 340): lieu(f"dédale {a}", pol(54.6, a)[0], y1 + 1, pol(54.6, a)[1])
for a in (15, 120, 250): lieu(f"paroi du dédale {a}", pol(63, a)[0], y1 + 1, pol(63, a)[1])

# ---- premier cercle : pieux d'entraînement, cibles, puits, séchoirs, thé
y0 = L[0]
for j in range(26):                                                       # pieux de l'équilibriste
    r, a = lq.uniform(69.5, 78), lq.uniform(48, 70); x, z = pol(r, a)
    if vide(x, y0 + 1, z, 4) and (x, z) not in RESERVE and all(w.get(x + p, y0 + 2, z + q) is None for p in (-1, 0, 1) for q in (-1, 0, 1)): w.fill(x, y0 + 1, z, x, y0 + lq.randint(1, 3), z, "stripped_dark_oak_log", axis="y")
for a in (84, 89, 94, 99):                                                # cibles pour les aiguilles
    x, z = pol(78.5, a); w.put(x, y0 + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, y0 + 2, z, "target", power="0")
    x, z = pol(68.6, a); w.put(x, y0, z, "polished_andesite")
mobil(70, 104, y0 + 1, MOD + "war_drum") if False else None
for a in (32, 217):                                                       # les deux puits du tulou
    x, z = pol(70, a); s = Sub(x, y0, z); s.box(-2, 1, -2, 2, 1, 2, "polished_blackstone_bricks"); s.box(-1, -1, -1, 1, 1, 1, None); s.box(-1, -2, -1, 1, -2, 1, "stone_bricks"); s.box(-1, -1, -1, 1, -1, 1, "water", level="0")
    for u in range(-2, 3):
        for v in range(-2, 3):
            if max(abs(u), abs(v)) == 2: s.box(u, -2, v, u, 0, v, "stone_bricks")
            s.put(u, 5, v, "deepslate_tile_slab", **SL)
    for u, v in ((-2, -2), (2, -2), (-2, 2), (2, 2)): s.box(u, 2, v, u, 4, v, "dark_oak_fence", waterlogged="false")
    s.box(-1, 5, -1, 1, 5, 1, "deepslate_tiles"); s.put(0, 6, 0, "deepslate_tile_slab", **SL); s.put(0, 4, 0, MOD + "palace_lantern", facing="south")
for a in (112, 118, 124, 130):
    for r in (69, 77.6): mobil(r, a, y0 + 1, MOD + "herb_rack")
for j, a0 in enumerate((282, 291, 300, 309)):                             # carrés de thé en arcs
    for x, z, r, a in CEL:
        if ecart(a, a0) < 3 and (68.4 < r < 70.6 or 76.6 < r < 78.6) and vide(x, y0 + 1, z) and (x, z) not in RESERVE: w.put(x, y0, z, "coarse_dirt"); w.put(x, y0 + 1, z, "flowering_azalea" if rn(x, z) < .15 else "azalea")
for a in (20, 65, 120, 160, 200, 245, 290, 340): lieu(f"premier cercle {a}", pol(74, a)[0], y0 + 1, pol(74, a)[1])

# ---- trois maisons rondes hors les murs, à l'ouest
def ronde(cx, cz, nom, porte):
    """Petite maison ronde : mur de terre, toit conique en tuiles à lanterneau, une grande pièce."""
    s = Sub(cx, L[0], cz + CZ); R = 9
    for u in range(-13, 14):
        for v in range(-13, 14):
            r = math.hypot(u, v); a = math.degrees(math.atan2(u, -v)) % 360; x, z = cx + u, cz + CZ + v
            if r < 11.5: s.box(u, 1, v, u, 22, v, None); s.put(u, 0, v, "stone_bricks" if rn(x, z) < .5 else "andesite")
            if r < R: s.put(u, 0, v, "polished_andesite" if r > R - 1.3 else "spruce_planks" if nom != "forge" else "deepslate_tiles")
            if R <= r < R + 1.1:
                f = a / 30; arc = abs(f - round(f)) * 30 * math.pi / 180 * R; pt = ecart(a, porte) * math.pi / 180 * R
                for c in range(1, 7):
                    if pt < 1.9 and c < 4: continue
                    if pt < 2.7 and c < 5: s.put(u, c, v, "dark_oak_planks"); continue
                    s.put(u, c, v, *((RED,) if arc < .5 else ("stone_bricks",) if c == 1 else ("dark_oak_fence",) if abs(arc - 2.3) < .6 and c in (3, 4) else (pise(x, c, z),)), **({"axis": "y"} if arc < .5 else {"waterlogged": "false"} if abs(arc - 2.3) < .6 and c in (3, 4) and c != 1 else {}))
            if r < 12.4:
                h2 = round(2 * (7 + (12.4 - r) * .72 + .05 * max(0, 8 - r) ** 1.7 + .06 * max(0, r - 9) ** 2)); yy = h2 // 2
                fam = "polished_blackstone_brick" if r >= 11.4 or r < 1.5 else "deepslate_tile" if rn(x, z) > .12 else "cobbled_deepslate"
                if r < 11.4: s.put(u, yy - 1, v, "dark_oak_planks")
                s.put(u, yy, v, tuile(fam)); s.put(u, yy + 1, v, fam + "_slab", **SL) if h2 % 2 else None
    top = max(c for c in range(5, 30) if s.get(0, c, 0)); s.box(0, top, 0, 0, top + 2, 0, "polished_blackstone"); s.put(0, top + 3, 0, "lightning_rod", facing="up", powered="false", waterlogged="false")
    for u, v in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
        c = next(c for c in range(5, 30) if s.get(u, c, v)); s.box(u, 7, v, u, c - 1, v, "chain", axis="y", waterlogged="false"); s.put(u, 6, v, MOD + "palace_lantern", facing="south")
    lieu("maison " + nom, cx + 1, L[0] + 1, cz + CZ + 2); return s
def garni(s, items):
    for r, a, n in items: x, z = round(r * math.sin(math.radians(a))), round(-r * math.cos(math.radians(a))); s.put(x, 1, z, n if ":" in n else n, **({"facing": face(a)} if n.startswith(MOD) else {}))
s = ronde(-114, -40, "forge", 100)
garni(s, [(0, 0, MOD + "spirit_anvil"), (7, 0, MOD + "smith_rack"), (7, 35, MOD + "sword_rack"), (7, 310, MOD + "sword_rack"), (7, 180, MOD + "quenching_trough"), (7, 215, MOD + "smith_rack"), (4, 200, "smithing_table"), (7, 150, "iron_block"), (7, 160, "grindstone") if False else (7, 160, "cobbled_deepslate"), (4, 300, "blast_furnace") if False else (4, 300, MOD + "spirit_stones")])
for u in range(-8, -4):                                                   # le foyer, contre le mur du fond
    for v in range(-2, 3):
        if math.hypot(u, v) < 8.6: s.box(u, 1, v, u, 2, v, "deepslate_bricks"); s.put(u, 2, v, "magma_block") if abs(v) < 2 and u > -8 else None
s = ronde(-124, 4, "des poisons", 90)
garni(s, [(0, 0, MOD + "poison_cauldron"), (7, 0, MOD + "poison_shelf"), (7, 25, MOD + "poison_shelf"), (7, 330, MOD + "poison_shelf"), (7, 180, MOD + "herb_rack"), (7, 205, MOD + "herb_rack"), (7, 155, MOD + "poison_shelf"), (7, 260, MOD + "soul_jar"), (7, 285, MOD + "soul_jar"), (4, 60, MOD + "poison_cauldron"), (4, 240, MOD + "poison_cauldron")])
s = ronde(-112, 50, "des disciples", 80)
for k in range(9):
    a = 125 + k * 33 if k < 9 else 0; a %= 360
    if ecart(a, 80) < 30: continue
    x, z = round(6.6 * math.sin(math.radians(a))), round(-6.6 * math.cos(math.radians(a))); f = face(a); D.lit(s, x, 1, z, f, "green") if s.get(x, 1, z) is None else None
garni(s, [(0, 0, MOD + "tea_table"), (2, 0, MOD + "meditation_cushion"), (2, 180, MOD + "meditation_cushion")])

# ---- meubles des pièces : chacune son usage
def salle(i, a, l, themes, R, y, k):
    if pres_escalier(a, i, R, 9) or (i == 3 and ecart(a, 180) < 28): return
    for (dr, da), n in zip(((5, -.62), (5, -.3), (5, 0), (5, .3), (5, .62), (2.2, .68)), themes):
        x, z = pol(R + dr + .4, a + da * l)
        if n and vide(x, y + 1, z) and w.get(x, y, z): 
            if n == "lit": D.lit(Sub(0, 0, 0), x, y + 1, z, face(a), "green")
            else: w.put(x, y + 1, z, n, **({"facing": face(a)} if n.startswith(MOD) or n in ("chest",) else {"facing": "up", "open": "false"} if n == "barrel" else {}), **({"type": "single", "waterlogged": "false"} if n == "chest" else {}))
M_ = lambda *n: [MOD + q if q and q not in ("lit", "barrel", "chest", "hay_block") else q for q in n]
THEMES = {1: [M_("sword_rack", "smith_rack", "sword_rack", None, "barrel"), M_("lit", None, "chest", None, "lit"), M_("scroll_rack", "scroll_rack", "tea_table", "scroll_rack")],
          2: [M_("poison_shelf", "poison_cauldron", "poison_shelf"), M_("herb_rack", None, "apothecary_cabinet", None, "herb_rack"), M_("soul_jar", "poison_shelf", "soul_jar")],
          3: [M_("scroll_rack", "tea_table", "scroll_rack"), M_("lit", "folding_screen", "chest"), M_("sword_rack", "formation_table", "sword_rack")]}
for k, (i, a, l) in enumerate(SALLES):
    for e in (0, 5): salle(i, a, l, THEMES[i][(k + e // 5) % 3], MUR[i], L[i] + e, k)
for i, angs in ((1, (18, 128, 232, 322)), (2, (30, 200, 320)), (3, (52, 318))):      # vers la galerie du haut
    n3 = TRAVEES[i] // 3
    for a in angs:
        a = (round(a * n3 / 360 - .5) + .5) * 360 / n3; x, z = pol(MUR[i] + 4, a); w.fill(x - 1, L[i] + 1, z - 1, x + 1, L[i] + 4, z + 1, None); D.spirale(Sub(x, 0, z), 0, 0, L[i] + 1, L[i] + 5); p = pol(MUR[i] - 1, a); lieu(f"galerie {i} {round(a)}", p[0], L[i] + 6, p[1])
MAISON = [M_("lit", None, "chest", None, "lit"), M_("barrel", "hay_block", "barrel", None, "barrel"), M_("tea_table", "folding_screen", None, "herb_rack"), M_("sword_rack", "war_drum", "sword_rack"), M_("scroll_rack", None, "scroll_rack")]
for j in range(NB // 4):
    a = (j + .5) * 1440 / NB
    if passage(a, 88, 13) or any(ecart(a, (round(b / 360 * NB / 4 - .5) + .5) * 1440 / NB) < 3 for b in MONTEES): continue
    for e in (0, 5, 10): salle(0, a, 7.5, MAISON[(j * 2 + e // 5) % 5], 86, L[0] + e, j)
