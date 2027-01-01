# L'arène sous l'étang : la lumière tombe à travers l'eau. On y entre par le mur de la salle des ancêtres.
AF, RA, RE, RX = 2, 19, 25, 34
gn = noise(190, 7); ar = random.Random(9)
for x, z, r, a in CEL:
    b = r / RX + .07 * math.sin(math.radians(a) * 5) + .14 * (gn[x + X, z] - .5)
    if b > 1.3: continue
    voute = y3 - 5 if r < 21.5 else min(y3 - 6, round(y3 - 5 - 16 * max(0, (b - .7) / .3) ** 1.6 + 2 * (rn(x, z) - .5)))
    for y in range(Y0, y3 - 3):
        if w.name(x, y, z) in ("water",) or y == y3 - 4 and r < 21.5: continue
        if b < 1 and AF < y <= voute: w.put(x, y, z, None)
        elif y < y3 - 4: w.put(x, y, z, "deepslate" if rn(x + y, z) < .5 else "tuff" if rn(z, x + y) < .4 else "cobbled_deepslate")
    if b < 1:
        t = math.radians(a)
        if r <= RA:                                                       # une fleur vénéneuse à huit pétales, dessinée dans le sol
            pet = 6 + 10.4 * abs(math.cos(4 * t)) ** .7; coeur = 3.6
            w.put(x, AF, z, "polished_blackstone_bricks" if r > RA - 1.1 else "verdant_froglight" if r < 1.2 else "purple_concrete" if r < coeur else "lime_terracotta" if abs(r - pet) < .7 else "green_concrete" if r < pet else "black_concrete", **({"axis": "y"} if r < 1.2 and r <= RA - 1.1 else {}))
        elif r < RE: w.put(x, AF - 2, z, "black_concrete"); w.fill(x, AF - 1, z, x, AF, z, "water", level="0")
        else:
            w.put(x, AF, z, "deepslate_tiles" if rn(x, z) > .5 else "polished_deepslate"); g = (b > .87) + (b > .94)
            if g: w.fill(x, AF + 1, z, x, AF + g, z, "polished_deepslate" if rn(z, x) > .3 else "deepslate_tiles")
for x, z, r, a in CEL:                                                    # quatre passerelles
    if RA <= r < RE + 1 and min(abs(x), abs(z - CZ)) <= 1: w.put(x, AF, z, "polished_blackstone_bricks")
# ---- le lotus de fer, arme cachée des Tang, fermé au nord de l'arène
LZ = CZ - 28; lo = Sub(0, AF, LZ)
for u in range(-8, 9):
    for v in range(-5, 6):
        r = math.hypot(u, v * 1.3)
        if r < 8.2 and w.get(u, AF, LZ + v): lo.box(u, 1, v, u, 1, v, "polished_blackstone_bricks")
for k, (R_, haut_, l, dec, n) in enumerate(((8, 5, 2, 0, "waxed_oxidized_cut_copper"), (5.6, 9, 1.4, 22.5, "waxed_weathered_cut_copper"), (3, 11, .9, 0, "waxed_oxidized_copper"))):
    for j in range(8):                                                    # trois rangs de pétales qui s'ouvrent, relevés à la pointe
        t = math.radians(j * 45 + dec)
        for i in range(41):
            q = i / 40; rho = 1 + (R_ - 1) * q; yy = 2 + k + (haut_ - 1 - k) * q ** 2.2; e = l * math.sin(math.pi * min(1, .25 + .75 * (1 - q))) ** .8
            for d in (-1, -.5, 0, .5, 1):
                u, v = round(rho * math.cos(t) - d * e * math.sin(t)), round(rho * math.sin(t) + d * e * math.cos(t)); lo.put(u, round(yy), v, n)
lo.box(0, 2, 0, 0, 9, 0, "verdant_froglight", axis="y")
for i in range(8):                                                        # huit lames plantées autour, pointe en bas
    a = i * 45 + 22.5; x, z = pol(28, a)
    if ecart(a, 0) < 30 or w.get(x, AF, z) is None: continue
    y = next(c for c in range(AF + 4, AF - 1, -1) if w.get(x, c, z)); w.fill(x, y + 1, z, x, y + 5, z, "polished_blackstone_wall"); w.put(x, y + 1, z, "iron_block"); w.put(x, y + 6, z, "waxed_oxidized_cut_copper"); w.put(x, y + 7, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 8, z, MOD + "crystal_lamp_wood", facing="south")
    for p, q in ((1, 0), (-1, 0)) if ecart(a, 0) < 45 or ecart(a, 180) < 45 else ((0, 1), (0, -1)): w.put(x + p, y + 6, z + q, "waxed_oxidized_cut_copper_slab", **SL)
sol_a = lambda x, z: next((y for y in range(AF + 3, AF - 1, -1) if w.get(x, y, z) is not None and w.name(x, y, z) != "water"), None)
for a, n in ((70, "meditation_cushion"), (82, "meditation_cushion"), (278, "meditation_cushion"), (290, "meditation_cushion"), (100, "sword_rack"), (260, "sword_rack"), (125, "qi_geode"), (235, "qi_geode"), (40, "qi_geode"), (320, "qi_geode")):
    x, z = pol(30, a); y = sol_a(x, z)
    if y is not None and w.get(x, y + 1, z) is None: w.put(x, y + 1, z, MOD + n, facing=face(a))

# ---- le passage : derrière le faux mur, une gueule de serpent ; on descend dans son corps jusqu'à l'arène
PX = -7                                                                   # en x ; la salle regarde le nord, l'autel est au sud
ZP = CZ + RS + 16                                                          # épaisseur du mur du fond
VB = ZP + 10                                                               # paroi de la gueule
assert min(HYI[x + X, z] for x in range(PX - 6, PX + 7) for z in range(ZP + 1, VB + 6)) >= y3 + 10, "le vestibule crève le sol"
for x in range(PX - 6, PX + 7):                                            # vestibule : allée dallée entre deux rigoles de venin
    for z in range(ZP + 1, VB + 3):
        d = abs(x - PX); w.fill(x, y3 - 2, z, x, y3 + 9, z, "deepslate_bricks")
        if d == 6 or z > VB: continue
        w.fill(x, y3 + 1, z, x, y3 + 7, z, None)
        if d in (3, 4) and ZP + 2 < z < VB - 1: w.put(x, y3 - 2, z, "verdant_froglight", axis="y"); w.put(x, y3 - 1, z, "verdant_froglight", axis="y"); w.put(x, y3, z, "lime_stained_glass" if rn(x, z) < .7 else "green_stained_glass")
        else: w.put(x, y3, z, "waxed_weathered_cut_copper" if d < 1 else "polished_blackstone_bricks" if d < 3 else "deepslate_tiles")
        if d == 5 and (z - ZP) % 4 == 2: w.fill(x, y3 + 1, z, x, y3 + 7, z, "polished_blackstone_bricks"); w.put(x, y3 + 4, z, "waxed_oxidized_cut_copper")
        w.put(x, y3 + 7, z, "dark_oak_planks") if (z - ZP) % 4 == 2 else None
for z, n in ((ZP + 4, "sword_rack"), (ZP + 8, "poison_shelf")):
    for sx in (-1, 1): w.put(PX + 5 * sx, y3 + 1, z, MOD + n, facing="east" if sx < 0 else "west")
for z in (ZP + 2, ZP + 6):
    for sx in (-1, 1): w.put(PX + 4 * sx, y3 + 6, z, MOD + "palace_lantern", facing="south")
for x in range(PX - 6, PX + 7):                                            # la tête, en relief sur toute la paroi
    for c in range(1, 9):
        u = abs(x - PX); e = (u / 6.2) ** 2 + ((c - 3.6) / 5.4) ** 2; g = (u / 3.5) ** 4 + ((c - 2.6) / 3.45) ** 4
        if g < 1: w.fill(x, y3 + c, VB - 2, x, y3 + c, VB + 2, None); continue
        av = 0 if e > 1.02 else 1 if g > 3.6 or u > 4 else 2
        for k in range(av + 1):
            n = "dark_prismarine" if c > 6 or u < 1 and c > 6 else "magenta_terracotta" if g < 1.9 and k == av else "waxed_oxidized_copper" if (x + c) % 3 == 0 else "waxed_oxidized_cut_copper"
            if w.get(x, y3 + c, VB - k) is None or k == 0: w.put(x, y3 + c, VB - k, n)
for sx in (-1, 1):
    for u, c in ((5, 6), (5, 7), (4, 7)): w.put(PX + u * sx, y3 + c, VB - 2, "verdant_froglight", axis="y")
    w.put(PX + 5 * sx, y3 + 6, VB - 3, "polished_blackstone_button", face="wall", facing="north", powered="false")
    w.fill(PX + 3 * sx, y3 + 4, VB - 2, PX + 3 * sx, y3 + 6, VB - 2, "smooth_quartz"); w.put(PX + 3 * sx, y3 + 3, VB - 2, "diorite_wall"); w.put(PX + 3 * sx, y3 + 1, VB - 2, "smooth_quartz"); w.put(PX + sx, y3 + 6, VB - 2, "smooth_quartz")
# la gorge : demi-tour vers le nord, puis tout droit ; côtes d'os, écailles et échine lumineuse
CX, CZ_, RT_ = PX + 11, VB + 2, 11; GOR = [(PX, z) for z in (VB, VB + 1)]
GOR += [(CX - RT_ * math.cos(math.pi * i / 70), CZ_ + RT_ * math.sin(math.pi * i / 70)) for i in range(71)]
GOR += [(CX + RT_, CZ_ - .5 * i) for i in range(1, 200) if math.hypot(CX + RT_, CZ_ - .5 * i - CZ) > 29]
gs = [0]
for (a, b), (c, d) in zip(GOR, GOR[1:]): gs.append(gs[-1] + math.hypot(c - a, d - b))
i_ar = next(i for i, p in enumerate(GOR) if i > 75 and math.hypot(p[0], p[1] - CZ) < RX + 1); s0, s1 = 3, gs[i_ar] - 2
def pente(s): return round(2 * (y3 - (y3 - AF) * min(1, max(0, (s - s0) / (s1 - s0))))) / 2
GC = {}
for x in range(PX - 5, CX + RT_ + 6):
    for z in range(CZ + 27, CZ_ + RT_ + 6):
        d, i = min((math.hypot(x - p[0], z - p[1]), i) for i, p in enumerate(GOR))
        if d < 4.6 and not (z <= VB + 1 and x < CX) and not (i >= len(GOR) - 1): GC[x, z] = (d, gs[i], pente(gs[i]))
arene_ = lambda x, z: math.hypot(x, z - CZ) < RX - 1
for (x, z), (d, s, h) in GC.items():                                       # d'abord la coque
    y = math.floor(h); cote = s % 5 < 1.1
    for c in range(-2, 9):
        if arene_(x, z) and (w.get(x, y + c, z) is None or c < 1): continue
        w.put(x, y + c, z, "bone_block" if cote and c > 0 else "dark_prismarine" if c > 5 or (s + c * 2) % 6 < 1.6 else "waxed_oxidized_cut_copper" if c > 1 else "deepslate_tiles", **({"axis": "y"} if cote and c > 0 else {}))
for (x, z), (d, s, h) in GC.items():                                       # puis le vide, et le sol en demi-marches
    y = math.floor(h); cote = s % 5 < 1.1; larg = 2.45 if cote else 3.2
    if d > larg: continue
    top = 6 - (1 if d > 1.6 else 0) - (1 if d > 2.4 else 0) - (1 if cote and d < 1 else 0)
    w.fill(x, y + 1, z, x, y + max(top, 5 if d < 2 else 4), z, None)
    if not arene_(x, z):
        ventre = d < 1.1; w.put(x, y, z, "waxed_weathered_cut_copper" if ventre else "polished_blackstone_bricks")
        if h > y: w.put(x, y + 1, z, "waxed_weathered_cut_copper_slab" if ventre else "polished_blackstone_brick_slab", **SL)
        if d < .8 and 2 < s % 5 < 3.2:
            c = next(c for c in range(4, 10) if w.get(x, y + c, z)); w.put(x, y + c, z, "verdant_froglight", axis="y"); w.put(x, y + 4, z, "light", level="13", waterlogged="false")
for z in (ZP,): w.fill(PX - 2, y3 + 1, z, PX + 2, y3 + 5, z, None); w.fill(PX - 2, y3, z, PX + 2, y3, z, "polished_blackstone_bricks")
FERME = World(PX - 2, y3 + 1, ZP, PX + 2, y3 + 5, ZP)
for x in range(PX - 2, PX + 3):
    for y in range(y3 + 1, y3 + 6): FERME.put(x, y, ZP, WALL)
COEUR = (PX, -1, ZP + 33)                                               # loin au sud : le bord de sa zone tombe juste sur le mur de la salle
for a in (-24, 24):
    for b in (-24, 24):
        p = COEUR[0] + a, COEUR[1], COEUR[2] + b; assert all(w.get(p[0], p[1] + d, p[2]) for d in (0, 1)), ("drapeau à l'air libre", p)
        w.put(*p, MOD + "formation_flag", lit="true")
w.put(COEUR[0], COEUR[1] + 1, COEUR[2], "deepslate")
def nbt_f(rayon, haut, xp): return {"Ancient": True, "OwnerName": "", "OwnerXp": xp, "Radius": rayon, "Height": haut, "Zone": "round", "CornerLost": ("long", -1), "Breached": False}
def plan_(f): return {"Inventory": {"Size": 2, "Items": [{"Slot": 0, "id": "ctdmod:formation_plan", "count": 1, "components": {"ctdmod:formation": MOD + f}}]}}
socle()
CENTRES = World(PX, -1, CZ, 60, TOP, COEUR[2]); DONNEES = {}
CENTRES.put(*COEUR, MOD + "formation_core", lit="true")
DONNEES[COEUR] = {"id": MOD + "formation_core", **nbt_f(24, y3 + 5, 13500), **plan_("concealment"), "EffectData": {"Disguise": {"Template": NOM + ":secret_ferme", "X": PX - 2 - COEUR[0], "Y": y3 + 1 - COEUR[1], "Z": ZP - COEUR[2]}}}
for i, (f, d, xp, h, sup, prof_) in enumerate(FORMATIONS):
    c = (0, L[i] + 1, CZ)
    for p in coins(i):
        if w.name(p[0], p[1] - 1, p[2]) in (None, "water"): w.put(p[0], p[1] - 1, p[2], "polished_blackstone")
        w.put(*p, MOD + ("formation_rune" if sup == "rune" else "formation_flag"), lit="true"); lieu(f"coin tier {i}", *p) if i > 1 and (i, p[0], p[2]) != (2, -53, CZ - 53) else None
    w.put(0, L[i], CZ, "polished_blackstone"); w.put(*c, None)
    CENTRES.put(*c, MOD + ("formation_center_rune" if sup == "rune" else "formation_core"), lit="true")
    DONNEES[c] = {"id": MOD + ("formation_center_rune" if sup == "rune" else "formation_core"), **nbt_f(d, h, xp), "Depth": prof_, **({"Formation": MOD + f} if sup == "rune" else plan_(f))}
for _ in range(1100):                                                      # pendentifs et lianes lumineuses, au bord seulement : l'eau reste visible au plafond
    x, z = ar.randint(-RX, RX), CZ + ar.randint(-RX, RX); r = math.hypot(x, z - CZ)
    if not (r < 10 or 21.8 < r) or w.get(x, AF + 5, z) is not None or w.get(x, AF + 4, z) is not None: continue
    y = AF + 5
    while w.get(x, y, z) is None and y < y3 + 2: y += 1
    n = min(ar.randint(2, 6), y - AF - 6)
    if n < 2 or w.name(x, y, z) in ("pointed_dripstone", "cave_vines", "cave_vines_plant") or "glass" in w.name(x, y, z): continue
    if ar.random() < .4 and w.name(x, y, z) in ("deepslate", "tuff", "cobbled_deepslate"):
        for i in range(n): w.put(x, y - 1 - i, z, "pointed_dripstone", thickness="tip" if i == n - 1 else "frustum" if i == n - 2 else "base" if i == 0 else "middle", vertical_direction="down", waterlogged="false")
    else:
        for i in range(n): w.put(x, y - 1 - i, z, "cave_vines" if i == n - 1 else "cave_vines_plant", berries="true" if ar.random() < .6 else "false", **({"age": "25"} if i == n - 1 else {}))
lieu("couloir secret", PX, y3 + 1, ZP + 3); lieu("arène", 0, AF + 1, CZ); lieu("promenade de l'arène", 28, AF + 1, CZ)
