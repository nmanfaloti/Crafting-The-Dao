# L'arène de l'épée scellée, sous la montagne, derrière le temple de la falaise. Le mur du fond du temple est une illusion.
GX, GZ, SG, AF = -82, 388, L3 + 1, 34                                     # centre, sol du temple, sol de l'arène
RX, RZ, HC, RA, RE = 26, 29, 22, 15, 19.5                                 # demi-largeur, demi-longueur, hauteur ; rayon du combat, bord de l'eau
COEUR = (GX, 4, 381); NOM = "wudang_v2"                                  # la zone est le cercle des quatre drapeaux : 34 blocs, jusqu'au mur du fond
gr = random.Random(9); gn = noise(190, 7)
for x in range(GX - 18, GX + 19):                                         # la paroi vient toucher le dos du temple : rien ne trahit le passage
    for z in range(349, 364):
        haut_ = SG + 10 + round(5 * (gn[x + X, z] - .3) + 2 * rn(x, z)) - round(1.7 * max(0, abs(x - GX) - 10 - 2 * gn[x + X, z]))
        for y in range(L3 + 1, haut_ + 1):
            if w.get(x, y, z) is None: w.put(x, y, z, roc(x, y, z) if y < haut_ or rn(z, x) > .5 else "moss_block")
for x in range(GX - RX - 6, GX + RX + 7):
    for z in range(GZ - RZ - 6, GZ + RZ + 7):
        e = math.hypot((x - GX) / RX, (z - GZ) / RZ); bosse = .07 * math.sin(math.atan2(z - GZ, x - GX) * 5) + .16 * (gn[x + X, z] - .5)
        for y in range(AF - 5, AF + HC + 5):
            d = math.sqrt(e * e + ((y - AF) / HC) ** 2 * (y > AF)) + bosse + .1 * (rn(x + 2 * y, z - y) - .5)
            if d < 1 and y > AF: w.put(x, y, z, None)
            elif d < 1.13 or y <= AF and d < 1.13: w.put(x, y, z, "deepslate" if y < AF + 4 else "tuff" if rn(x + y, z) > .5 else "cobbled_deepslate" if rn(z, y + x) > .6 else "deepslate")
            elif d < 1.24 and w.get(x, y, z) is None: w.put(x, y, z, roc(x, y, z))
        if e + bosse < 1:                                                 # sol : combat, anneau d'eau noire, promenade et deux gradins
            r = math.hypot(x - GX, z - GZ)
            if r <= RA: w.put(x, AF, z, "polished_andesite" if r > RA - 1.2 else "black_concrete" if taiji(x - GX, z - GZ, RA - 1.2) else "white_concrete")
            elif r < RE: w.fill(x, AF - 3, z, x, AF - 3, z, "black_concrete"); w.fill(x, AF - 2, z, x, AF, z, "water", level="0")
            else:
                w.put(x, AF, z, "deepslate_tiles" if rn(x, z) > .5 else "polished_deepslate"); g = (e > .84) + (e > .92)
                if g: w.fill(x, AF + 1, z, x, AF + g, z, "polished_deepslate" if rn(z, x) > .3 else "deepslate_tiles")
for z in range(351, 375):                                                 # couloir, balcon, puis escalier jusqu'au cercle
    y = SG - max(0, z - 361); y = max(y, AF); h = 1 if z < 357 else 3
    for x in range(GX - h, GX + h + 1):
        w.fill(x, AF if z > 357 else SG - 1, z, x, y, z, "deepslate_bricks"); w.fill(x, y + 1, z, x, y + (3 if h == 1 else 6), z, None)
        if abs(x - GX) == 3:
            w.put(x, y + 1, z, "polished_blackstone_wall") if z < 373 else None
        elif z > 361 and y >= AF and z <= 373: w.put(x, y + 1, z, "polished_andesite_stairs" if abs(x - GX) == 2 else "smooth_quartz_stairs", facing="north", half="bottom")
        elif z <= 361: w.put(x, y, z, "smooth_quartz" if x == GX else "polished_blackstone_bricks")
    if h == 1:
        for x in (GX - 2, GX + 2): w.fill(x, SG, z, x, SG + 4, z, "deepslate_bricks")
        w.fill(GX - 2, SG + 4, z, GX + 2, SG + 4, z, "deepslate_bricks")
for x in (GX - 3, GX + 3):
    for z, y in ((361, SG), (373, AF)): w.put(x, y + 1, z, "polished_blackstone"); w.put(x, y + 2, z, MOD + "floor_lamp", facing="north")
w.put(GX, SG + 3, 354, MOD + "palace_lantern", facing="south")
w.fill(GX - 1, SG + 1, 348, GX + 1, SG + 3, 350, None); w.fill(GX - 1, SG, 349, GX + 1, SG, 350, "deepslate_bricks")
EZ = GZ + 20                                                              # l'épée du fondateur veille sur l'arène, au fond, sur son île
for x in range(GX - 6, GX + 7):
    for z in range(EZ - 6, EZ + 7):
        r = math.hypot(x - GX, z - EZ)
        for k in range(3):
            if r <= 5.6 - 1.3 * k: w.fill(x, AF - 2 if not k else AF + k, z, x, AF + k, z, "polished_blackstone_bricks" if r > 4.4 - 1.3 * k else "smooth_quartz" if k == 2 else "polished_andesite")
        if r <= 5.6:
            for y in range(AF + 3, AF + 17):
                if w.get(x, y, z) is not None and r < 4.6: w.put(x, y, z, None)
b = AF + 3
w.put(GX, b, EZ, "polished_blackstone"); w.fill(GX, b + 1, EZ, GX, b + 6, EZ, "smooth_quartz")
for x in (-1, 1): w.fill(GX + x, b + 2, EZ, GX + x, b + 6, EZ, "diorite_wall"); w.put(GX + x, b, EZ, "polished_blackstone_stairs", facing="east" if x < 0 else "west", half="bottom")
w.fill(GX - 3, b + 7, EZ, GX + 3, b + 7, EZ, "waxed_exposed_cut_copper"); w.put(GX, b + 7, EZ, "waxed_chiseled_copper")
for x, f in ((-3, "west"), (3, "east")): w.put(GX + x, b + 8, EZ, "waxed_exposed_cut_copper_stairs", facing=f, half="bottom")
w.fill(GX, b + 8, EZ, GX, b + 10, EZ, "stripped_dark_oak_log", axis="y"); w.put(GX, b + 11, EZ, "sea_lantern")
sol_a = lambda x, z: next((y for y in range(AF + 3, AF - 1, -1) if w.get(x, y, z) is not None and w.name(x, y, z) != "water"), None)
def pose_(x, z, n, f, **k):
    y = sol_a(x, z)
    if y is not None and w.get(x, y + 1, z) is None: w.put(x, y + 1, z, MOD + n, facing=f, **k)
for i, tri in enumerate(TRI):                                             # huit bornes de scellement au bord de l'eau
    a = (i + .5) * math.pi / 4; x, z = round(GX + 21 * math.sin(a)), round(GZ - 21 * math.cos(a)); y = sol_a(x, z)
    if y is not None and w.get(x, y + 1, z) is None:
        for j, c in enumerate(tri): w.put(x, y + 1 + j, z, "smooth_quartz" if c == "1" else "polished_blackstone")
        w.put(x, y + 4, z, MOD + "floor_lamp", facing="north")
for k in (-1, 1):                                                         # au bord : armes, places des anciens, géodes
    f = "east" if k < 0 else "west"
    for z in (GZ - 5, GZ, GZ + 5): pose_(GX + k * 23, z, "meditation_cushion", f)
    pose_(GX + k * 21, GZ - 3, "tea_table", f); pose_(GX + k * 21, GZ + 3, "guqin_table", f)
    for z in (EZ - 3, EZ - 1): pose_(GX + k * 9, z, "sword_rack", "north")
    pose_(GX + k * 3, EZ - 3, "incense_burner", "north"); pose_(GX + k * 13, EZ + 1, "qi_geode", "north"); pose_(GX + k * 22, GZ - 11, "qi_geode", f); pose_(GX + k * 22, GZ + 10, "qi_geode", f)
    w.fill(GX + k * 20, AF, GZ, GX + k * RA, AF, GZ, "smooth_quartz"); w.fill(GX + k * 20, AF, GZ - 1, GX + k * RA, AF, GZ - 1, "polished_blackstone_bricks"); w.fill(GX + k * 20, AF, GZ + 1, GX + k * RA, AF, GZ + 1, "polished_blackstone_bricks")
pose_(GX, EZ - 3, "formation_table", "north")
for _ in range(900):                                                      # pendentifs de pierre et lianes lumineuses, jamais assez bas pour gêner le combat
    x, z = GX + gr.randint(-RX, RX), GZ + gr.randint(-RZ, RZ); y = AF + 4
    if w.get(x, y, z) is not None or abs(x - GX) < 6 and (z < 378 or abs(z - EZ) < 6): continue
    while w.get(x, y, z) is None and y < AF + 26: y += 1
    n = gr.randint(2, 6)
    j = Y0 + 48                                                           # le paquet est coupé à cette hauteur : un pendentif à cheval casserait à la pose
    if y >= j > y - n: n = y - j
    if n < 2 or y - n < AF + 6 or w.get(x, y, z) is None or w.name(x, y, z) in ("pointed_dripstone", "cave_vines", "cave_vines_plant"): continue
    if gr.random() < .45:
        for i in range(n): w.put(x, y - 1 - i, z, "pointed_dripstone", thickness="tip" if i == n - 1 else "frustum" if i == n - 2 else "base" if i == 0 else "middle", vertical_direction="down", waterlogged="false")
    else:
        for i in range(n): w.put(x, y - 1 - i, z, "cave_vines" if i == n - 1 else "cave_vines_plant", berries="true" if gr.random() < .6 else "false", **({"age": "25"} if i == n - 1 else {}))
for a, c in ((-24, -24), (-24, 24), (24, -24), (24, 24)):                 # sans ses quatre drapeaux, la formation s'éteint
    p = COEUR[0] + a, COEUR[1], COEUR[2] + c; assert all(plein_(p[0], p[1] + d, p[2]) for d in (-1, 0, 1)), ("drapeau à l'air libre", p)
    w.put(*p, MOD + "formation_flag", lit="true")
CENTRE = World(*COEUR, *COEUR); CENTRE.put(*COEUR, MOD + "formation_core", lit="true")   # posé en dernier : sans ses drapeaux déjà là, il s'éteint
FERME = World(GX - 1, SG + 1, 348, GX + 1, SG + 3, 350)                   # ce que voient ceux qui sont loin : le mur de la salle
for x in range(GX - 1, GX + 2):
    for y in range(SG + 1, SG + 4):
        for z in (348, 349, 350): FERME.put(x, y, z, "stone_bricks" if z > 348 or y == SG + 1 else WALL)
DONNEES = {COEUR: {"id": "ctdmod:formation_core", "Ancient": True, "OwnerName": "", "OwnerXp": 13500, "Radius": 24, "Height": 64, "Zone": "round", "CornerLost": ("long", -1), "Breached": False,
                   "EffectData": {"Disguise": {"Template": NOM + ":secret_ferme", "X": -1, "Y": SG + 1 - COEUR[1], "Z": 348 - COEUR[2]}},
                   "Inventory": {"Size": 2, "Items": [{"Slot": 0, "id": "ctdmod:formation_plan", "count": 1, "components": {"ctdmod:formation": "ctdmod:concealment"}}]}}}
lieu("arène de l'épée", GX, AF + 1, GZ); lieu("promenade de l'arène", GX + 21, AF + 1, GZ)
