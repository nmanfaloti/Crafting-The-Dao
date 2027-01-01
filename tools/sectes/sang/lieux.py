# Embarcadère, côtes et sutures, entraînement, bassins, autel, cimetière, arène secrète, formations.
os_b = lambda x, y, z: "bone_block" if rn(x + y, z) < .86 else "smooth_quartz"
def sol_y(x, z): return int(H[x + X, z])
# ---- embarcadère, puis la porte du démon
ex, ez = -298, ZC(-298)
for x in range(ex - 5, ex + 6):
    for z in range(ez - 20, ez - 5): w.put(x, SOL0, z, "mangrove_planks" if (x + z) % 7 else "stripped_mangrove_log", **({} if (x + z) % 7 else {"axis": "x"})) if abs(x - ex) < 3 or z < ez - 13 else None; OCC.add((x, z))
for z in range(ez - 12, ez - 5, 3):
    for sg in (-3, 3): w.fill(ex + sg, EAU_Y - 2, z, ex + sg, SOL0 + 1, z, "mangrove_log", axis="y"); w.put(ex + sg, SOL0 + 2, z, MOD + "floor_lamp", facing="south") if z == ez - 12 else None
lieu("embarcadère", ex, SOL0 + 1, ez - 8); panneau(ex + 4, SOL0 + 1, ez - 15, 0, "Secte du Sang", "Prends une barque,", "suis la rivière")
# ---- les côtes : la cage thoracique au-dessus de la rivière, juste avant l'arbre
for i, (x, sg) in enumerate(COTES):
    c = ZC(x); s0 = float(riv(x)) + 15; h = 26 + 5 * math.sin((x + 46) / 66 * math.pi); y = sol_y(x, round(c + sg * s0))
    tube([(x, y - 3, c + sg * s0), (x - 1, y + h * .75, c + sg * (s0 + 7)), (x + 3, y + h * 1.12, c + sg * s0 * .55), (x + 4, y + h * .8, c + sg * 3)], 2.3, .9, os_b)
# ---- les sutures : trois points d'os géants recousent le canyon
for x, dx in ((-178, 9), (-104, -8), (150, 8)):
    c = ZC(x); a, b = c - larg(x) - 14, c + larg(x) + 14; ya, yb_ = cime(x - dx, round(a)), cime(x + dx, round(b))
    tube([(x - dx, ya - 14, a - 7), (x - dx, ya + 13, a + 3), (x, (ya + yb_) / 2 + 13, c), (x + dx, yb_ + 13, b - 3), (x + dx, yb_ - 14, b + 7)], 2.8, 2.8, os_b)
    for u, yy_, zz in ((x - dx, ya, a), (x + dx, yb_, b)): boule(u, yy_ - 1, zz, 5.4, lambda *p: "nether_wart_block" if rn(p[0] + p[1], p[2]) < .75 else "red_concrete", True)

# ---- terrain d'entraînement : sable, mannequins, une grande faux plantée au milieu
def faux(x, y, z, h, sens, lame=None, grand=False):
    """Une faux plantée : manche de bois, lame d'os."""
    w.fill(x, y + 1, z, x, y + h, z, "mangrove_fence" if not grand else "stripped_mangrove_log", **({"waterlogged": "false"} if not grand else {"axis": "y"}))
    dx, dz = sens; n = lame or max(2, h // 2)
    f = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[sens]
    w.put(x, y + h + 1, z, "smooth_quartz_slab", **SL) if not grand else w.put(x, y + h + 1, z, "bone_block", axis="y")
    for i in range(1, n + 1):
        d = int((i / n) ** 2 * n * .45)
        if grand: w.fill(x + dx * i, y + h - d - (1 if i < n * .7 else 0), z + dz * i, x + dx * i, y + h - d + (1 if i < n / 2 else 0), z + dz * i, "smooth_quartz"); w.put(x + dx * i, y + h - d - (2 if i < n * .7 else 1), z + dz * i, "red_nether_brick_slab", **ST)
        else: w.put(x + dx * i, y + h - d, z + dz * i, "smooth_quartz_stairs" if i == n else "smooth_quartz_slab", **({"facing": f, "half": "top"} if i == n else ST))
part("porte.py")
yx, yz, yr, yy = YARD
for a in range(-yr, yr + 1):
    for b in range(-yr, yr + 1):
        r = math.hypot(a, b)
        if r < yr - .5: w.put(yx + a, yy, yz + b, "bone_block" if r > yr - 1.6 else "nether_wart_block" if 6 < r < 7 else "terracotta", **({"axis": "y"} if r > yr - 1.6 else {})); OCC.add((yx + a, yz + b))
faux(yx, yy, yz, 13, (1, 0), 8, True)
for i in range(10):
    a = i * math.pi / 5 + .3; x, z = round(yx + 11 * math.cos(a)), round(yz + 11 * math.sin(a))
    if vide(x, yy + 1, z, 3): w.put(x, yy + 1, z, "mangrove_fence", waterlogged="false"); w.put(x, yy + 2, z, "hay_block" if i % 2 else "target", **({"axis": "y"} if i % 2 else {"power": "0"}))
for a in (-13, 13): w.put(yx + a, yy + 1, yz, MOD + "bone_weapon_rack", facing="west" if a > 0 else "east"); w.put(yx, yy + 1, yz + a, MOD + "blood_brazier", facing="south", lit="true")
lieu("terrain d'entraînement", yx + 4, yy + 1, yz + 4)
# ---- trois bassins de sang ; une rigole les vide vers la raffinerie
bx, bz = BASSINS
for x, z, r in ((bx - 9, bz - 3, 5), (bx + 1, bz + 4, 6), (bx + 10, bz - 4, 4.6)):
    for a in range(-8, 9):
        for b in range(-8, 9):
            q = math.hypot(a, b)
            if q < r: w.put(x + a, yb, z + b, "water", level="0"); w.put(x + a, yb - 1, z + b, "red_nether_bricks"); w.fill(x + a, yb + 1, z + b, x + a, yb + 3, z + b, None)
            elif q < r + 1.2 and w.name(x + a, yb, z + b) != "water": w.put(x + a, yb, z + b, "smooth_quartz"); w.put(x + a, yb + 1, z + b, "smooth_quartz_slab", **SL) if (a + b) % 3 == 0 and vide(x + a, yb + 1, z + b) else None
            if q < r + 1.2: OCC.add((x + a, z + b))
    w.fill(x, yb - 1, z, x, yb + 1, z, "bone_block", axis="y"); w.put(x, yb + 2, z, MOD + "blood_candles", facing="north", lit="true")
    tube([(x - r - 1, yb, z), (x - r - 2, yb + 8, z), (x, yb + 11, z), (x + r + 2, yb + 8, z), (x + r + 1, yb, z)], .8, .8, "bone_block", True)
    w.put(x, yb + 8, z, MOD + "hanging_cage", facing="north") if w.get(x, yb + 9, z) else None
lieu("bassins de sang", bx - 1, yb + 1, bz - 7)

# ---- l'autel, sur son île ronde : gradins d'os, piliers en côtes
for a in range(-17, 18):
    for b in range(-17, 18):
        r = math.hypot(a, b); x, z = OX + a, OZ + b
        if r >= 16.5: continue
        OCC.add((x, z)); met(x, SOL0, z, "red_nether_bricks" if (int(r) % 4) else "bone_block")
        if r < 9.6: met(x, SOL0 + 1, z, "bone_block" if r > 8.5 else "polished_granite")
        if r < 6.6: met(x, SOL0 + 2, z, "bone_block" if r > 5.5 else "red_nether_bricks")
        for r0, y in ((10.4, SOL0 + 1), (7.4, SOL0 + 2)):
            if r0 - .8 <= r < r0 + .1 and vide(x, y, z): w.put(x, y, z, "smooth_quartz_slab", **SL)
for i in range(8):
    a = (i + .5) * math.pi / 4; e, f = math.cos(a), math.sin(a); tube([(OX + e * 12.5, SOL0, OZ + f * 12.5), (OX + e * 17, SOL0 + 12, OZ + f * 17), (OX + e * 6, SOL0 + 17, OZ + f * 6)], 1.4, .6, "bone_block")
w.put(OX, SOL0 + 3, OZ, MOD + "blood_altar", facing="west")
for a, b in ((-4, -4), (4, -4), (-4, 4), (4, 4)): w.put(OX + a, SOL0 + 3, OZ + b, MOD + "blood_brazier", facing="west", lit="true") if vide(OX + a, SOL0 + 3, OZ + b) else None
lieu("autel de sacrifice", OX - 2, SOL0 + 3, OZ)

for s, b in PRISONS: cage_os(s)
part("ancetre.py"); part("artere.py")
# ---- cimetière des faux : chaque mort a la sienne
tr = random.Random(12); tx0, tz0 = TOMBES; nt = 0
for _ in range(900):
    x, z = tr.randint(212, 290), tr.randint(ZC(250) - 58, ZC(250) - 8); 
    if VD[x + X, z] < 1.2 or bloc[x + X, z] or (x, z) in OCC or EAU[x + X, z] or gH[x + X, z] > 1 or d_[x + X, z] > W[x + X, z] - 1 or math.hypot(x - OX, z - OZ) < 30 or FIXE[x + X, z] > 0: continue
    if any((x + a, z + b) in OCC for a in (-2, 0, 2) for b in (-2, 0, 2)): continue
    h = tr.choice((3, 3, 4, 4, 5, 7)); y = sol_y(x, z); sens = tr.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
    if not all(vide(x + sens[0] * i, y + h // 2, z + sens[1] * i, 5) for i in range(5)): continue
    faux(x, y, z, h, sens, grand=h > 6); nt += 1; OCC.update((x + a, z + b) for a in range(-2, 3) for b in range(-2, 3))
    w.put(x - sens[0], y + 1, z - sens[1], "skeleton_skull" if tr.random() < .3 else MOD + "blood_candles", **({"rotation": "4", "powered": "false"} if w.name(0, 0, 0) == "" else {"facing": "south", "lit": "true"})) if False else None
    if tr.random() < .35 and vide(x - sens[0], y + 1, z - sens[1]) and sol_y(x - sens[0], z - sens[1]) == y: w.put(x - sens[0], y + 1, z - sens[1], MOD + "blood_candles", facing="south", lit="true")
    if nt > 70: break
print("tombes", nt)
cherche_c = min(((x, z) for x, z in RES if x > 225 and z < OZ), key=lambda p: math.hypot(p[0] - 246, p[1] - (OZ - 34))); panneau(cherche_c[0], sol_y(*cherche_c) + 1, cherche_c[1] - 5, 0, "Cimetière", "des faux")

# ---- l'arène secrète : une artère sous la rive sud, puis un ventre d'os et de sang
BX, BZ, BY, BR = 74, AZ + 146, 1, 30
s0_, s1_ = AZ + 26, BZ - BR + 5
def dep(z): return AX + (BX - AX) * smooth((z - s0_) / (s1_ - s0_)) + 5 * math.sin((z - s0_) / 17) * smooth((z - s0_) / 14) * smooth((s1_ - z) / 14)
for z in range(s0_, s1_ + 1):
    c = dep(z)
    for x in range(int(c) - 6, int(c) + 8):
        u = x - c
        for y in range(BY - 1, BY + 9):
            q = math.hypot(u / 4.2, (y - BY - 2.4) / 4.4)
            if q < 1 and y > BY: w.put(x, y, z, None)
            elif q < 1.35: met(x, y, z, "bone_block" if z % 7 == 0 and y > BY else "red_nether_bricks" if y <= BY else "shroomlight" if z % 7 == 3 and y == BY + 7 and abs(u) < 1 else chair(x, y, z))
for z in (s0_ + 2, (s0_ + s1_) // 2, s1_ - 2): lieu("artère de l'arène", round(float(dep(z))), BY + 1, z)
for x in range(BX - BR - 5, BX + BR + 6):
    for z in range(BZ - BR - 5, BZ + BR + 6):
        r = math.hypot(x - BX, z - BZ); a = math.atan2(z - BZ, x - BX); R = BR + 1.5 * math.sin(a * 5)
        for y in range(BY - 1, BY + 32):
            e = math.hypot(r / R, max(0, y - BY - 6) / 23)
            if y > BY and e < 1: w.put(x, y, z, None)
            elif e < 1.12 and (y <= BY or e >= 1) and r < R + 3.4: met(x, y, z, chair(x, y, z) if y > BY else "nether_wart_block")
        if r < R:                                                          # sol : piste, fossé de sang, promenoir ; gradins au-dessus
            met(x, BY, z, "terracotta" if r < 15 else "bone_block" if r < 16.2 or 19.4 < r < 20.6 else "polished_granite")
            if 16.2 <= r <= 19.4 and not (abs(z - BZ) < 3 or abs(x - BX) < 3): w.put(x, BY, z, "water", level="0"); w.put(x, BY - 1, z, "red_nether_bricks")
            if r < 15 and (5.5 < r < 6.5 or r < 1.5): met(x, BY, z, "nether_wart_block")
            for k, r0 in enumerate((23.5, 25.5, 27.5)):
                if r > r0 and not (z < BZ and abs(x - BX) < 5): met(x, BY + 1 + k, z, "bone_block" if r < r0 + 1 else "crimson_planks")
for z in range(s1_ - 16, s1_ + 1):                                         # la paroi du ventre a refermé l'artère : on la rouvre
    c = dep(z)
    for x in range(int(c) - 5, int(c) + 7):
        for y in range(BY + 1, BY + 8):
            if math.hypot((x - c) / 4.2, (y - BY - 2.4) / 4.4) < 1: w.put(x, y, z, None)
        if abs(x - c) < 4: met(x, BY, z, "red_nether_bricks")
for i in range(12):
    a = (i + .5) * math.pi / 6; e, f = math.cos(a), math.sin(a); tube([(BX + e * 29, BY, BZ + f * 29), (BX + e * 29, BY + 17, BZ + f * 29), (BX + e * 17, BY + 26, BZ + f * 17), (BX + e * 2, BY + 27, BZ + f * 2)], 1.5, 1, "bone_block"); w.put(round(BX + e * 21.7), BY + 1, round(BZ + f * 21.7), MOD + "blood_brazier", facing="north", lit="true") if vide(round(BX + e * 21.7), BY + 1, round(BZ + f * 21.7)) else None
boule(BX, BY + 27, BZ, 3.4, lambda x, y, z: "shroomlight" if rn(x + y, z) < .5 else "nether_wart_block")
for u in (-3, 0, 3): w.put(BX + u, BY + 4, BZ + 28, MOD + ("demon_throne" if u == 0 else "blood_brazier"), facing="north", **({} if u == 0 else {"lit": "true"})) if vide(BX + u, BY + 4, BZ + 28, 2) and w.get(BX + u, BY + 3, BZ + 28) else None
for u in (-8, 8): w.put(BX + u, BY + 1, BZ - 20, MOD + "bone_weapon_rack", facing="south") if vide(BX + u, BY + 1, BZ - 20) else None
lieu("arène secrète", BX + 3, BY + 1, BZ); lieu("gradins de l'arène", BX + 8, BY + 4, BZ + 27)

for a in range(-13, 14):                                                   # le cercle des gardiens : dalles, anneau d'os, quatre grandes faux
    for b in range(-13, 14):
        r = math.hypot(a, b); x, z = GARD[0] + a, GARD[1] + b
        if r < 12.4: met(x, yg, z, "bone_block" if r > 11.4 or 4.6 < r < 5.6 else "polished_granite" if (a + b) % 5 else "red_nether_bricks"); OCC.add((x, z))
for a, b, s_ in ((-10, 0, (0, 1)), (10, 0, (0, -1)), (0, -10, (-1, 0)), (0, 10, (1, 0))):
    if not (b == 10): faux(GARD[0] + a, yg, GARD[1] + b, 9, s_, 5, True)
lieu("cercle des gardiens", GARD[0] + 3, yg + 1, GARD[1] + 3)
# ---- formations : un coeur, quatre drapeaux
CENTRES, DONNEES = World(-X, 0, 0, X, 60, Z1), {}
def plan_(f): return {"Inventory": {"Size": 2, "Items": [{"Slot": 0, "id": "ctdmod:formation_plan", "count": 1, "components": {"ctdmod:formation": MOD + f}}]}}
def formation(nom, f, x, y, z, r, h, xp):
    """Le coeur et ses drapeaux sont encastrés dans le sol, un bloc sous les pieds ; ils y sont à l'abri."""
    assert w.get(x, y, z), nom; CENTRES.put(x, y, z, MOD + "formation_core", lit="true"); w.put(x, y, z, None)
    for a in (-r, r):
        for b in (-r, r):
            if w.name(x + a, y, z + b) == "water": w.put(x + a, y - 1, z + b, "red_nether_bricks")
            w.put(x + a, y, z + b, MOD + "formation_flag", lit="true"); w.put(x + a, y - 1, z + b, "red_nether_bricks") if w.get(x + a, y - 1, z + b) is None else None
    DONNEES[x, y, z] = {"id": MOD + "formation_core", "Ancient": True, "OwnerName": "", "OwnerXp": xp, "Radius": r, "Height": h, "Zone": "square" if f == "five_elements_prison" else "round", "CornerLost": ("long", -1), "Breached": False, "Depth": 1, **plan_(f)}
gp = next(b for b in BATIS if b["nom"] == "grande prison")
FORMS = [("portes d'eau", "illusion_mist", -200, EAU_Y - 4, ZC(-200), 16, 18, 2700), ("prisons", "five_elements_prison", gp["x"], gp["y"] - 9, gp["z"], 9, 20, 2700), ("autel", "blood_sacrifice", OX, SOL0 + 1, OZ, 9, 14, 13500), ("cimetière", "puppet_army", GARD[0], yg, GARD[1], 8, 16, 2700)]
for i, (n_, f, x, y, z, r, h, xp) in enumerate(FORMS):
    if n_ == "portes d'eau": y = EAU_Y - 4
    formation(n_, f, x, y, z, r, h + 4, xp); FORMS[i] = (n_, f, x, y, z, r, h, xp)
print("formations", [(f[0], f[2:5]) for f in FORMS])
