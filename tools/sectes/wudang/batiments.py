# Les bâtiments. Façade vers -v ; orientation 0 = nord, 1 = est, 3 = ouest.
halfs, lampe, F = W.halfs, W.lampe, W.F
LIEUX = []                                                                # (nom, x, y, z) : tout ce qu'on doit pouvoir atteindre à pied
def lieu(n, x, y, z): LIEUX.append((n, x, y, z))
def meuble(s, items):
    for u, y, v, n, *f in items: s.put(u, y, v, MOD + n, **({"facing": f[0]} if f else {}))
def banniere(s, u, y, v, f="north"): s.put(u, y, v, MOD + "temple_banner", facing=f)
def traverse(s, y, v0, v1, w2=2, h=4): s.box(-w2, y, v0, w2, y + h - 1, v0, None); s.box(-w2, y, v1, w2, y + h - 1, v1, None)
def marches(s, w2, v, y, n, f="north"):
    """Marches derrière un bâtiment : n marches qui descendent vers +v."""
    for k in range(n):
        for u in range(-w2, w2 + 1): s.box(u, 1, v + k, u, y - k - 1, v + k, "stone_bricks"); s.put(u, y - k, v + k, "smooth_quartz_stairs" if WHITE[0] else "polished_andesite_stairs", facing=f, half="bottom")


# ---------------------------------------------------------------- arrivée
def arche():
    """Arche de pierre à cinq passages, comme la porte Xuanyue."""
    s = Sub(0, 0, 18); cols = [-13, -8, -3, 3, 8, 13]; hh = {3: 12, 8: 9, 13: 6}
    for u in cols:
        t = hh[abs(u)]; s.box(u - 1, 0, -1, u + 1, 0, 1, "polished_andesite"); s.box(u, 1, 0, u, t, 0, "quartz_pillar", axis="y")
        for v, f in ((-1, "south"), (1, "north")): s.put(u, 1, v, "chiseled_quartz_block"); s.put(u, 2, v, "smooth_quartz_stairs", facing=f, half="bottom")
    for a, b, t in ((-3, 3, 11), (-8, -3, 8), (3, 8, 8), (-13, -8, 5), (8, 13, 5)):
        s.box(a + 1, t, 0, b - 1, t, 0, "smooth_quartz"); s.box(a + 1, t - 1, 0, b - 1, t - 1, 0, "chiseled_quartz_block")
        for u, f in ((a + 1, "west"), (b - 1, "east")): s.put(u, t - 2, 0, "smooth_quartz_stairs", facing=f, half="top")
        W.roof(s, a - 1, -2, b + 1, 2, t + 1, 3, 1, lift=2, reach=3)
    W.plaque(s, 0, 9, -1, 2)
    for u in (-6, 6): lion(u, 0, 13, u > 0)
    lieu("arche", 0, 1, 18)


def pavillon_lac(x, z, noir):
    """Pavillon ouvert sur un oeil du Taiji : noir sur blanc, blanc sur noir."""
    s = Sub(x, 0, z); c = "polished_blackstone" if noir else "quartz_pillar"
    for u in (-3, 3):
        for v in (-3, 3): s.box(u, 1, v, u, 5, v, c, **({} if noir else {"axis": "y"}))
    s.box(-3, 6, -3, 3, 6, 3, "warped_planks"); top = W.roof(s, -5, -5, 5, 5, 7, 8, lift=3, reach=4, start=.8); W.spire(s, max(top.values()) + 1, False)
    lampe(s, 0, 5, 0); meuble(s, [(0, 1, -2, "guqin_table" if noir else "tea_table", "south"), (0, 1, 0, "meditation_cushion", "north"), (-2, 1, 2, "penjing", "north")])
    lieu("pavillon " + ("noir" if noir else "blanc"), x, 1, z)


# ---------------------------------------------------------------- cour des stèles
def portail():
    """Portail du Dragon et du Tigre : trois passages dans un mur rouge épais, un grand toit."""
    s = Sub(0, L1, 160); hu, v0, v1 = 17, -4, 4
    s.box(-hu - 1, 1, v0 - 1, hu + 1, 1, v1 + 1, "smooth_quartz"); s.box(-hu, 2, v0, hu, 2, v1, "stone_bricks"); s.box(-hu, 3, v0, hu, 9, v1, WALL)
    for c, h2, h in ((0, 3, 7), (-10, 2, 5), (10, 2, 5)):
        s.box(c - h2, 1, v0 - 1, c + h2, 1, v1 + 1, "smooth_stone")
        for u in range(c - h2, c + h2 + 1):
            t = h - (abs(u - c) == h2) - (abs(u - c) == h2 and h2 > 2)
            s.box(u, 2, v0, u, t, v1, None)
            for v, f in ((v0 - 2, "south"), (v1 + 2, "north")): s.put(u, 1, v, "smooth_quartz_stairs", facing=f, half="bottom")
        for u in (c - h2 - 1, c + h2 + 1):
            for v in (v0, v1): s.box(u, 2, v, u, h, v, "quartz_pillar", axis="y")
        for v in (v0, v1): s.box(c - h2, h + 1, v, c + h2, h + 1, v, "smooth_quartz")
        s.put(c, h, 0, MOD + "palace_lantern", facing="south")
    k = W.brackets(s, -hu, v0, hu, v1, 10, 2); s.box(-hu + 1, 10, v0 + 1, hu - 1, 12, v1 - 1, "warped_planks")
    W.roof(s, -hu - 4, v0 - 4, hu + 4, v1 + 4, 10 + k, 12, 5, lift=4)
    W.plaque(s, 0, 9, v0 - 1, 3)
    for u in (-6, 6): lion(u, L1, 153, u > 0); banniere(s, u, 6, v0 - 1)
    mur([(k * x, 160) for k in (-1, 1) for x in range(18, 44)], lambda x, z: L1 + 1, 4)
    lieu("portail", 0, L1 + 2, 160)


def stele(x, z, noir):
    """Pavillon de la stèle : une tortue de pierre porte la tablette."""
    s = Sub(x, L1, z); y = W.base(s, -6, -6, 6, 6, 1, 2, 2)
    s.box(-5, y, -5, 5, y + 6, 5, None)
    for u in range(-5, 6):
        for v in range(-5, 6):
            if max(abs(u), abs(v)) == 5 and (min(abs(u), abs(v)) > 2): s.box(u, y, v, u, y, v, "stone_bricks"); s.box(u, y + 1, v, u, y + 5, v, WALL)
            if max(abs(u), abs(v)) == 5 and min(abs(u), abs(v)) <= 2: s.put(u, y + 5, v, "smooth_quartz")
    m = "polished_blackstone" if noir else "polished_diorite"                # tortue : carapace, tête au nord, quatre pattes
    s.box(-2, y, -1, 2, y, 3, m); s.box(-1, y + 1, 0, 1, y + 1, 2, m); s.put(0, y, -2, m); s.put(0, y + 1, -2, m + "_stairs", facing="south", half="bottom"); s.put(0, y, 4, m + "_slab", **SL)
    for u in (-2, 2):
        for v in (-1, 3): s.put(u, y, v, m + "_slab", **SL)
    s.box(-1, y + 2, 1, 1, y + 4, 1, "chiseled_quartz_block" if noir else "polished_blackstone"); s.put(0, y + 5, 1, "gold_block")
    k = W.brackets(s, -5, -5, 5, 5, y + 6, 1); s.box(-4, y + 6, -4, 4, y + 6, 4, "warped_planks")
    top = W.roof(s, -8, -8, 8, 8, y + 6 + k, 13, lift=4, reach=6, start=.8); W.spire(s, max(top.values()) + 1, False)
    for u in (-3, 3): s.put(u, y, 3, MOD + "floor_lamp", facing="north")
    lieu("stèle", x, L1 + y, z - 4)


def tour(x, z, cloche):
    s, ys, top = W.etages(x, L1, z, 0, [(halfs(2, 5), 9, 6), (halfs(2, 4), 7, 5)], porch=2, over=2, nbase=2, rise=11, gable=3, lift=4, stair=2)
    f = ys[1]
    if cloche: s.put(0, f + 4, 0, "bell", attachment="ceiling", facing="north", powered="false")
    else: s.put(0, f, 0, MOD + "war_drum", facing="north")
    lampe(s, -2, f + 4, 1); lieu("tour de la " + ("cloche" if cloche else "caisse"), x, L1 + ys[0], z)


# ---------------------------------------------------------------- grande cour
def dix_directions():
    s, y, top = W.hall(0, L2, 218, 0, halfs(3, 8, 13), 9, 7, 2, 2, 13, 5, over=3, nbase=2, lift=4, stair=3)
    traverse(s, y, -5, 5, 2, 5); marches(s, 3, 8, 2, 2)
    for u in (-1, 1):                                                     # gardiens : dragon d'azur, tigre blanc
        c = "prismarine" if u < 0 else "polished_diorite"
        s.box(u * 9, y, 1, u * 11, y, 3, "chiseled_quartz_block"); s.box(u * 10, y + 1, 2, u * 10, y + 3, 2, c); s.put(u * 10, y + 1, 1, c); s.put(u * 10, y + 4, 2, "gold_block"); s.put(u * 9, y + 2, 2, c + "_wall" if u < 0 else "diorite_wall"); s.put(u * 11, y + 2, 2, c + "_wall" if u < 0 else "diorite_wall")
        meuble(s, [(u * 5, y, 3, "penjing", "north"), (u * 11, y, -3, "floor_lamp", "south")])
    W.plaque(s, 0, y + 6, -7, 3); lieu("salle des Dix Directions", 0, L2 + y, 218)


def grand_hall():
    """Grand hall du Nuage pourpre : trois terrasses blanches, double toit."""
    WHITE[0] = True
    for k, (hu, a, b) in enumerate(((34, 256, 301), (31, 259, 299), (28, 262, 297))):
        y = L2 + 1 + 2 * k; w.fill(-hu, y, a, hu, y + 1, b, "quartz_bricks"); w.fill(-hu, y + 1, a, hu, y + 1, b, "smooth_quartz")
        for x in range(-hu + 1, hu):
            for z in range(a + 1, b): w.put(x, y + 1, z, dalle(x, z))
        for x, z in [(x, z) for x in range(-hu, hu + 1) for z in (a, b)] + [(x, z) for x in (-hu, hu) for z in range(a, b + 1)]:
            if abs(x) <= 6 and z in (a, b): continue
            p = (x + z) % 5 == 0 or abs(x) == hu and z in (a, b); w.put(x, y + 2, z, "chiseled_quartz_block" if p else "diorite_wall")
            if p: w.put(x, y + 3, z, "smooth_quartz_slab", **SL)
        for x in range(-6, 7):                                            # deux marches par terrasse, devant et derrière
            for j in range(2):
                c = "chiseled_quartz_block" if abs(x) == 6 else "polished_diorite_stairs" if abs(x) <= 1 else "smooth_quartz_stairs"
                for z, f in ((a - 1 + j, "south"), (b + 1 - j, "north")):
                    if c == "chiseled_quartz_block": w.put(x, y + j, z, c)
                    else: w.put(x, y + j, z, c, facing=f, half="bottom")
    s, ys, top = W.etages(0, L2 + 6, 281, 0, [(halfs(3, 9, 15, 20), 17, 9), (halfs(3, 9, 15), 11, 4)], porch=4, over=4, nbase=2, rise=20, gable=6, lift=6, stair=4, skirt=8); f = ys[0]
    s.box(-2, f, 9, 2, f + 4, 9, None); marches(s, 3, 12, 2, 2)              # porte arrière vers les ancêtres
    s.box(-7, f, 4, -3, f, 7, "smooth_quartz"); s.box(3, f, 4, 7, f, 7, "smooth_quartz")
    for u in (-5, 5):                                                     # Zhenwu en noir, Laozi en blanc, de chaque côté du passage
        c, d = ("polished_blackstone", "black_concrete") if u < 0 else ("quartz_block", "white_concrete")
        s.box(u - 1, f + 1, 5, u + 1, f + 2, 6, d); s.box(u - 1, f + 3, 6, u + 1, f + 5, 6, d); s.box(u - 1, f + 3, 5, u + 1, f + 3, 5, c); s.box(u, f + 6, 6, u, f + 7, 6, "smooth_sandstone" if u < 0 else "white_terracotta"); s.put(u, f + 8, 6, "gold_block"); s.box(u - 2, f + 3, 7, u + 2, f + 7, 7, "gold_block"); s.box(u - 1, f + 3, 7, u + 1, f + 6, 7, c)
    for u in (-9, 9): s.box(u, f, 2, u, f + 8, 2, RED, axis="y"); s.box(u, f, -3, u, f + 8, -3, RED, axis="y")
    meuble(s, [(-5, f, 2, "incense_burner", "north"), (5, f, 2, "incense_burner", "north"), (-5, f, 0, "prayer_cushion", "south"), (5, f, 0, "prayer_cushion", "south"), (-7, f, 0, "prayer_cushion", "south"), (7, f, 0, "prayer_cushion", "south"),
               (13, f, 6, "sword_rack", "north"), (-15, f, 3, "floor_lamp", "east"), (15, f, 3, "floor_lamp", "west"), (-15, f, -4, "lotus_vase", "east"), (15, f, -4, "lotus_vase", "west"), (0, ys[1], 0, "formation_table", "north"), (3, ys[1], 0, "meditation_cushion", "west"), (-3, ys[1], 0, "meditation_cushion", "east")])
    s.put(-13, f, 6, MOD + "scroll_rack", facing="north", top="bare")
    for u in (-12, -5, 5, 12): lampe(s, u, f + 8, -1)
    W.plaque(s, 0, f + 8, -14, 4); WHITE[0] = False
    lieu("grand hall", 0, L2 + 6 + f, 281); lieu("étage du grand hall", 0, L2 + 6 + ys[1], 282)
    b = Sub(0, L2, 254)                                                   # grand brûle-parfum de bronze devant les marches
    for u in (-9, 9): b.box(u - 1, 1, -1, u + 1, 1, 1, "polished_andesite"); b.put(u, 2, 0, MOD + "incense_burner", facing="north")


def aile(x, z, t, nom):
    s, y, top = W.hall(x, L2, z, t, halfs(2, 6, 10), 9, 6, 2, 1, 12, 4, over=2, nbase=1, lift=3, stair=2, lamps=False)
    if nom == "salle des formations":                                      # la spécialité de la secte
        for u in range(-3, 4):
            for v in range(-3, 4):
                d = math.hypot(u, v)
                if d <= 3.4: s.put(u, y - 1, v, "black_concrete" if taiji(u, v, 3.4) else "white_concrete")
        meuble(s, [(-6, y, 3, "formation_table", "north"), (6, y, 3, "formation_table", "north"), (0, y, 3, "folding_screen", "north"), (-9, y, 1, "floor_lamp", "east"), (9, y, 1, "floor_lamp", "west"), (0, y, 0, "meditation_cushion", "north")])
        for u in (-8, 8): s.put(u, y, 3, MOD + "scroll_rack", facing="north", top="bare")
    elif nom == "dortoir":
        for u in range(-9, 10, 3): W.lit(s, u, y, 2, "south", "white" if u % 2 else "black") if abs(u) > 1 else None
        meuble(s, [(-8, y, -2, "tea_table", "north"), (8, y, -2, "tea_table", "north")]); s.put(0, y, 3, "chest", facing="north", type="single", waterlogged="false")
    elif nom == "réfectoire":
        for u in (-9, -8): s.put(u, y, 3, "smoker" if u == -9 else "furnace", facing="north", lit="false")
        s.put(-7, y, 3, "water_cauldron", level="3"); s.box(8, y, 3, 9, y + 1, 3, "barrel", facing="north", open="false")
        for u in (-5, 5):
            for d in (-1, 0, 1): s.put(u + d, y, 0, "dark_oak_slab", **ST); s.put(u + d, y, 1, "dark_oak_stairs", facing="south", half="bottom"); s.put(u + d, y, -1, "dark_oak_stairs", facing="north", half="bottom")
    else:                                                                 # salle du thé et des hôtes
        meuble(s, [(0, y, 1, "tea_table", "north"), (-2, y, 1, "meditation_cushion", "east"), (2, y, 1, "meditation_cushion", "west"), (-7, y, 2, "guqin_table", "north"), (7, y, 2, "folding_screen", "north"), (9, y, 0, "penjing", "west"), (-9, y, 0, "penjing", "east")])
    for u in (-6, 0, 6): lampe(s, u, y + 5, 0)
    lieu(nom, x, L2 + y, z)


# ---------------------------------------------------------------- terrasse de l'étude (ouest) et des armes (est)
def etude():
    s, ys, top = W.etages(-98, WG, 224, 1, [(halfs(2, 6, 9), 10, 6), (halfs(2, 6), 8, 5), (halfs(2, 5), 6, 4)], porch=2, over=2, nbase=2, rise=12, gable=3, lift=4, stair=2)
    for f in ys:
        for u in (3, 4): s.box(u, f, -1, u, f + 2, 0, "bookshelf") if f != ys[2] else None
        s.put(0, f, 0, "lectern", facing="north", has_book="false", powered="false"); lampe(s, 0, f + 3, -2) if f != ys[0] else lampe(s, 0, f + 5, -2)
    for u in (-6, -4, 4, 6): s.put(u, ys[0], 4, MOD + "scroll_rack", facing="north", top="bare")
    lieu("bibliothèque", -98, WG + ys[0], 224); lieu("haut de la bibliothèque", -98, WG + ys[2], 224)
    s, y, top = W.hall(-98, WG, 257, 1, halfs(2, 6), 10, 6, 2, 1, 13, 4, over=2, nbase=1, lift=3, stair=2, lamps=False)
    s.box(-1, y - 1, -1, 1, y - 1, 1, "polished_deepslate"); s.put(0, y - 1, 0, "magma_block"); s.put(0, y, 0, MOD + "bronze_cauldron", formed="false")
    meuble(s, [(-5, y, 1, "herb_rack", "east"), (5, y, 1, "herb_rack", "west"), (-5, y, -2, "pill_shelf", "east"), (5, y, -2, "pill_shelf", "west")]); s.put(-3, y, 4, MOD + "apothecary_cabinet", facing="north", top="bare"); s.put(3, y, 4, MOD + "apothecary_cabinet", facing="north", top="bare"); lampe(s, 0, y + 5, 2)
    lieu("salle d'alchimie", -98, WG + y, 257)


def armes():
    s = Sub(92, EG, 240)                                                   # cercle d'épée : on tourne autour de l'adversaire
    for u in range(-13, 14):
        for v in range(-13, 14):
            d = math.hypot(u, v)
            if d <= 12.6: s.put(u, 0, v, "polished_blackstone" if d > 11.5 else "smooth_quartz" if 7.4 < d < 8.6 or 3 < d < 4 else "polished_andesite" if (u + v) % 6 else "smooth_stone"); s.box(u, 1, v, u, 9, v, None)
            if 12.6 < d <= 13.6 and abs(v) > 2 and abs(u) > 2: s.put(u, 1, v, "diorite_wall")
    for u, v in ((-6, -9), (6, -9), (-6, 9), (6, 9)): s.put(u, 1, v, "spruce_fence"); s.put(u, 2, v, "hay_block", axis="y"); s.put(u, 3, v, "carved_pumpkin", facing="north" if v > 0 else "south")
    s, y, top = W.hall(92, EG, 215, 2, halfs(2, 6), 7, 5, 2, 1, 11, 4, over=2, nbase=1, lift=3, stair=2, lamps=False)
    meuble(s, [(-4, y, 2, "sword_rack", "north"), (0, y, 2, "sword_rack", "north"), (4, y, 2, "sword_rack", "north"), (-5, y, 0, "smith_rack", "east"), (5, y, 0, "smith_rack", "west")]); lampe(s, 0, y + 4, 0)
    lieu("salle des épées", 92, EG + y, 215); lieu("cercle d'épée", 92, EG + 1, 240)


# ---------------------------------------------------------------- hauteurs
def ancetres():
    WHITE[0] = True
    s, ys, top = W.etages(0, L3, 341, 0, [(halfs(3, 8, 12), 11, 7), (halfs(3, 8), 7, 4)], porch=3, over=3, nbase=3, rise=14, gable=5, lift=5, stair=3, skirt=6); f = ys[0]
    meuble(s, [(u, f, 4, "ancestor_tablet", "north") for u in (-4, -2, 0, 2, 4)] + [(0, f, 2, "incense_burner", "north"), (-2, f, 2, "fruit_offering", "north"), (2, f, 2, "fruit_offering", "north"), (-2, f, 0, "prayer_cushion", "south"), (0, f, 0, "prayer_cushion", "south"), (2, f, 0, "prayer_cushion", "south"), (-10, f, 0, "floor_lamp", "east"), (10, f, 0, "floor_lamp", "west")])
    lampe(s, 0, f + 6, -2); W.plaque(s, 0, f + 6, -9, 3); WHITE[0] = False; lieu("salle des Ancêtres", 0, L3 + f, 341)
    for x in (-27, 27):
        s = Sub(x, L3, 338); y = W.base(s, -5, -5, 5, 5, 1, 1, 1); W.walls(s, [-4, -2, 2, 4], -4, 4, y, 5); k = W.brackets(s, -4, -4, 4, 4, y + 5, 1); s.box(-3, y + 5, -3, 3, y + 5, 3, "warped_planks"); s.box(-3, y - 1, -3, 3, y - 1, 3, "dark_oak_planks")
        tp = W.roof(s, -6, -6, 6, 6, y + 5 + k, 11, lift=4, reach=5, start=.8); W.spire(s, max(tp.values()) + 1); lampe(s, 0, y + 4, 0)
        meuble(s, [(u, y, v, "meditation_cushion", "north") for u in (-2, 2) for v in (0, 2)] + [(0, y, 3, "incense_burner", "north")]); lieu("méditation", x, L3 + y, 338)


def pont_gorge():
    for x in range(-61, -40):
        t = (x + 51) / 10
        for z in range(338, 343):
            w.put(x, L3, z, "polished_andesite" if z in (338, 342) else dalle(x, z)); a = L3 - 2 - int(7 * t * t)
            w.fill(x, a, z, x, L3 - 1, z, "stone_bricks"); w.fill(x, L3 + 1, z, x, L3 + 8, z, None)
            if z in (338, 342): p = (x + 51) % 5 == 0; w.put(x, L3 + 1, z, "chiseled_quartz_block" if p else "diorite_wall"); w.put(x, L3 + 2, z, "smooth_quartz_slab", **SL) if p else None


def falaise():
    """Temple de la falaise : deux salles sous un surplomb, et la pierre du dragon au-dessus du vide."""
    s, ys, top = W.etages(-82, L3, 344, 0, [(halfs(2, 6, 10), 8, 6), (halfs(2, 6), 6, 4)], porch=2, over=2, nbase=1, rise=10, gable=4, lift=4, stair=2)
    f = ys[0]; meuble(s, [(-4, f, 2, "incense_burner", "north"), (4, f, 2, "incense_burner", "north"), (-4, f, 0, "prayer_cushion", "south"), (4, f, 0, "prayer_cushion", "south"), (-8, f, 2, "sword_rack", "north"), (-9, f, 0, "floor_lamp", "east"), (0, ys[1], 0, "meditation_cushion", "north")]); lampe(s, 0, f + 5, -1)
    lieu("temple de la falaise", -82, L3 + f, 344)
    for i in range(14):                                                   # la pierre du dragon : corps, crinière, tête, encens au bout
        z = 331 - i; y = L3 + (0 if i < 10 else 1 if i < 12 else 2)
        w.fill(-82, y - 1, z, -82, y, z, "polished_diorite" if i % 3 else "chiseled_quartz_block")
        if i < 11: w.fill(-83, L3 - 1, z, -81, L3 - 1, z, "diorite")
    for x in (-83, -81): w.put(x, L3 + 2, 319, "diorite_wall"); w.put(x, L3 + 2, 320, "polished_diorite"); w.put(x, L3 + 3, 320, "lightning_rod", facing="up", powered="false", waterlogged="false")
    w.put(-82, L3 + 3, 318, MOD + "incense_burner", facing="north"); w.put(-82, L3 + 1, 331, None); w.put(-82, L3 + 2, 331, None)
    lieu("pierre du dragon", -82, L3 + 1, 330)


def sommet():
    """Sommet d'Or : petite salle de cuivre doré à double toit, sur deux terrasses blanches ; du vide et des pins autour."""
    ring2 = [(x, z) for x in range(-31, 32) for z in range(373, 424) if .8 < math.hypot(x / 32, (z - 398) / 25) < .86]
    porte = lambda x, z: abs(x) <= 3 or abs(z - 398) <= 3
    mur([p for p in ring2 if not porte(*p)], lambda x, z: LS + 1, 3)
    for x, z, t in ((0, 377, 0), (0, 419, 0), (-27, 398, 1), (27, 398, 1)):
        s = Sub(x, LS, z, t)
        for u in (-3, 3): s.box(u, 1, 0, u, 1, 0, "chiseled_quartz_block"); s.box(u, 2, 0, u, 5, 0, RED, axis="y")
        s.box(-3, 6, 0, 3, 6, 0, "warped_planks"); s.put(-2, 5, 0, "mangrove_stairs", facing="west", half="top"); s.put(2, 5, 0, "mangrove_stairs", facing="east", half="top"); W.roof(s, -5, -2, 5, 2, 7, 4, 1, lift=3, reach=4)
    for k, (hu, hv) in enumerate(((14, 12), (12, 10))):
        y = LS + 1 + k; octo = lambda x, z, c: abs(x) <= hu - c and abs(z) <= hv - c and abs(x) + abs(z) <= hu + hv - 5 - 2 * c
        for x in range(-hu, hu + 1):
            for z in range(-hv, hv + 1):
                if not octo(x, z, 0): continue
                bord = not all(octo(x + a, z + b, 0) for a, b in N4); w.put(x, y, 398 + z, "smooth_quartz" if bord else "polished_andesite" if (x + z) % 2 else "smooth_stone")
                if bord and abs(x) > 3 and not (z < 0 and abs(x) <= 3): w.put(x, y + 1, 398 + z, "chiseled_quartz_block" if (x + z) % 4 == 0 else "diorite_wall")
        for x in range(-3, 4): w.put(x, y, 398 - hv - 1, "smooth_quartz_stairs", facing="south", half="bottom")
    WHITE[0] = True; s, ys, top = B.etages(0, LS + 2, 398, 0, [(B.halfs(2, 5, 8), 8, 5), (B.halfs(2, 5), 5, 3)], porch=2, over=3, nbase=1, rise=10, gable=4, lift=5, stair=2, esc=False, skirt=5); WHITE[0] = False
    y = ys[0]; s.box(-1, y, 2, 1, y, 3, "polished_blackstone"); s.box(0, y + 1, 3, 0, y + 2, 3, "black_concrete"); s.put(0, y + 3, 3, "gold_block"); s.box(-2, y, 3, -2, y + 2, 3, "waxed_copper_grate", waterlogged="false"); s.box(2, y, 3, 2, y + 2, 3, "waxed_copper_grate", waterlogged="false")
    meuble(s, [(0, y, 0, "incense_burner", "north"), (-2, y, -1, "prayer_cushion", "south"), (2, y, -1, "prayer_cushion", "south"), (-6, y, 2, "sword_rack", "north"), (6, y, 2, "sword_rack", "north"), (-7, y, -1, "floor_lamp", "east"), (7, y, -1, "floor_lamp", "west")])
    for u in (-6, 6): s.put(u, 1, -10, MOD + "penjing", facing="north")
    lieu("Sommet d'Or", 0, LS + 2 + y, 398)


arche(); pavillon_lac(0, LAC - R // 2 - 1, False); pavillon_lac(0, LAC + R // 2 + 1, True)
portail(); stele(-26, 174, True); stele(26, 174, False); tour(-33, 192, True); tour(33, 192, False)
dix_directions(); grand_hall()
for x, z, t, n in ((-45, 224, 1, "salle des formations"), (-45, 260, 1, "salle des hôtes"), (45, 224, 3, "dortoir"), (45, 260, 3, "réfectoire")): aile(x, z, t, n)
etude(); armes(); ancetres(); pont_gorge(); falaise(); sommet()
