# La vie de cent personnes. Cercle 1 : loger, nourrir, soigner, entraîner. Cercle 2 : étudier et maîtriser. Cercle 3 : métiers secrets, anciens.
RA_ = [148.5, 111, 73, 33]
SOLS = ("grass_block", "moss_block", "podzol", "coarse_dirt", "gravel", "cobblestone", "dirt")
OCC1 = set()                                                              # cases déjà prises par un lieu
def dalle_ch(x, z): return "stone_bricks" if rn(x, z) < .35 else "andesite" if rn(z, x) < .5 else "tuff_bricks"
def lien(x0, z0, x1, z1, y, l=1.6):
    n = int(math.hypot(x1 - x0, z1 - z0) * 2) + 1
    for i in range(n + 1):
        cx, cz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
        for x in range(int(cx) - 3, int(cx) + 4):
            for z in range(int(cz) - 3, int(cz) + 4):
                if math.hypot(x - cx, z - cz) < l and w.name(x, y, z) in SOLS and (x, z) not in RESERVE: w.put(x, y, z, dalle_ch(x, z)); w.put(x, y + 1, z, None) if w.name(x, y + 1, z) in ("fern", "short_grass") else None
def meub(s, f, items):
    for u, v, n, *p in items:
        if n in ("barrel", "chest"): s.put(u, f, v, n, **({"facing": "up", "open": "false"} if n == "barrel" else {"facing": p[0] if p else "north", "type": "single", "waterlogged": "false"}))
        elif n == "log": s.put(u, f, v, "stripped_dark_oak_log", axis="y")
        else: s.put(u, f, v, MOD + n if n[0] != ":" else n[1:], **({"facing": p[0]} if p else {}))
def halle(nom, i, a, r, cu, depth, titre, h=5, rise=11, tiers=1, porch=2):
    """Une salle rectangulaire dont la porte regarde l'allée du cercle."""
    x, z, t, y = POS[nom][:4]; z += CZ; wmax = max(cu)
    s0 = Sub(x, y, z, t)
    for u in range(-wmax - 6, wmax + 7):
        for v in range(-depth // 2 - porch - 6, depth - depth // 2 + 7): p, q = s0.xz(u, v); OCC1.add((x + p, z + q)); s0.box(u, 1, v, u, 9, v, None)
    s, f, top = D.hall(x, y, z, t, D.halfs(*cu), depth, h, porch, tiers, rise, 4, over=3, nbase=1, lift=3, stair=2, lamps=False)
    for u in (-wmax // 2, wmax // 2) if wmax > 6 else (0,): D.lampe(s, u, f + h - 1, 0)
    for u in (-3, 3): D.lampe(s, u, f + h - 1, -depth // 2 - 1) if porch else None
    fond = (depth - 1) // 2
    for u in range(-wmax + 1, wmax):                                      # poutres au plafond, frise de bois et bannières au fond
        if (u + wmax) % 4 == 0:
            for v in range(-(depth // 2) + 1, fond + 1): s.put(u, f + h - 1, v, RED, axis="z") if s.get(u, f + h - 1, v) is None else None
        if s.get(u, f, fond + 1): s.put(u, f + 1, fond + 1, "dark_oak_planks")
        if abs(u) in (4, 9) and s.get(u, f + 2, fond) is None and s.get(u, f + 2, fond + 1): s.put(u, f + 2, fond, MOD + "temple_banner", facing="north")
    p, q = s0.xz(5, -depth // 2 - porch - 5); panneau(x + p, HYI[x + p + X, z + q] + 1, z + q, t, *titre); p, q = s0.xz(0, -1); lieu(nom, x + p, y + f, z + q); return s, f
def ronde(nom, i, a, r, titre, sol="spruce_planks"):
    """Maison ronde de terre, toit conique, une grande pièce ; la porte regarde l'allée."""
    cx, cz, porte, y = POS[nom][:4]; cz += CZ; s = Sub(cx, y, cz); R = 9; a = porte
    for u in range(-13, 14):
        for v in range(-13, 14):
            q = math.hypot(u, v); b = math.degrees(math.atan2(u, -v)) % 360; x, z = cx + u, cz + v
            if q < 12.4: s.box(u, 1, v, u, 9, v, None); OCC1.add((x, z))
            if q < 11: s.put(u, 0, v, dalle_ch(x, z) if q >= R else "polished_andesite" if q > R - 1.3 else sol)
            if R <= q < R + 1.1:
                f = b / 30; arc = abs(f - round(f)) * 30 * math.pi / 180 * R; pt = ecart(b, porte) * math.pi / 180 * R
                for c in range(1, 7):
                    if pt < 1.9 and c < 4: continue
                    if pt < 2.7 and c < 5: s.put(u, c, v, "dark_oak_planks"); continue
                    fen = abs(arc - 2.3) < .6 and c in (3, 4)
                    s.put(u, c, v, RED if arc < .5 else "stone_bricks" if c == 1 else "dark_oak_fence" if fen else pise(x, c, z), **({"axis": "y"} if arc < .5 else {"waterlogged": "false"} if fen else {}))
    top = cone(s, R, 7, .72, .05, 3.4); s.box(0, top, 0, 0, top + 2, 0, "polished_blackstone"); s.put(0, top + 3, 0, "lightning_rod", facing="up", powered="false", waterlogged="false")
    for u, v in ((-4, -4), (4, -4), (-4, 4), (4, 4)): c = next(c for c in range(5, 30) if s.get(u, c, v)); s.box(u, 7, v, u, c - 1, v, "chain", axis="y", waterlogged="false"); s.put(u, 6, v, MOD + "palace_lantern", facing="south")
    e = math.radians(porte + 28); panneau(round(cx + 12.6 * math.sin(e)), HYI[round(cx + 12.6 * math.sin(e)) + X, round(cz - 12.6 * math.cos(e))] + 1, round(cz - 12.6 * math.cos(e)), int(((a + 45) % 360) // 90), *titre); lieu(nom, cx + 1, y + 1, cz + 2); return s, porte
def garni(s, porte, items):
    """items : (rayon, angle depuis la porte, bloc)."""
    for r, a, n in items:
        a += porte; x, z = round(r * math.sin(math.radians(a))), round(-r * math.cos(math.radians(a)))
        if s.get(x, 1, z) is None: s.put(x, 1, z, MOD + n if n[0] != ":" else n[1:], **({"facing": face(a)} if n[0] != ":" else {}))
def secteur(i, a0, a1, r0, r1):
    """Cases d'un arc de cercle, avec leur distance au bord."""
    for x, z, r, a in CEL:
        if r0 <= r <= r1 and (a - a0) % 360 <= (a1 - a0) % 360 and (x, z) not in RESERVE: OCC1.add((x, z)); yield x, z, r, a, min(r - r0, r1 - r, ((a - a0) % 360) * math.pi / 180 * r, ((a1 - a) % 360) * math.pi / 180 * r)
def mannequin(x, y, z, k=0):
    if not vide(x, y + 1, z, 3): return
    w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 2, z, "target" if k else "hay_block", **({"power": "0"} if k else {"axis": "y"})); w.put(x, y + 3, z, "carved_pumpkin", facing="north") if not k else None
def table(s, f, u0, u1, v):
    for u in range(u0, u1 + 1): s.put(u, f, v, "spruce_slab", **ST); [s.put(u, f, v + d, "dark_oak_slab", **SL) for d in (-1, 1)]; s.put(u, f + 1, v, MOD + "fruit_offering", facing="north") if (u - u0) % 4 == 2 else None

# ================================================================ l'eau : une source en haut, trois chutes, un canal par cercle
EAU = [set() for _ in SEG]
PONTS = [0, 0, 0, 58, 33]
for i, (bas, haut_r, y) in enumerate(SEG):
    for x, z, r, a in CEL:
        if not bas <= r < haut_r: continue
        d = abs(arc_(a, canal_a(i, r), r)); bassin = i and r > haut_r - 9 and math.hypot(d / 6.5, (haut_r - r) / 8.5) < (1 if i != 3 else 1.1) or not i and math.hypot(d / 9, (r - 133) / 8) < 1 + .3 * (gb[x + X, z] - .5)
        if d < 1.7 or bassin and (i != 2 or r < 79): EAU[i].add((x, z))
    for x, z in EAU[i]:
        if w.name(x, y - 1, z) == "water": continue
        w.fill(x, y, z, x, y + 3, z, None); w.fill(x, y - 2, z, x, y - 1, z, "water", level="0"); w.put(x, y - 3, z, "gravel" if rn(x, z) < .4 else "tuff"); OCC1.add((x, z))
    for x, z in EAU[i]:
        for p, q in N4:
            k = (x + p, z + q)
            if k in EAU[i] or w.name(x + p, y - 1, z + q) == "water": continue
            if i < 4 and math.hypot(x + p, z + q - CZ) < bas: continue       # le bord de la chute
            w.fill(k[0], y - 2, k[1], k[0], y - 1, k[1], "stone"); w.put(k[0], y, k[1], "mossy_cobblestone" if rn(*k) < .45 else "stone" if rn(k[1], k[0]) < .5 else "moss_block"); OCC1.add(k)
    if i:                                                                 # la chute
        h0 = SEG[i - 1][2] - 1
        for x, z, r, a in CEL:
            if haut_r - 1.6 <= r < haut_r and (abs(arc_(a, CHUTE, r)) < 1.9 or any((x + p, z + q) in EAU[i - 1] for p, q in N4)): w.fill(x, y, z, x, h0, z, "water", level="8"); w.fill(x, h0 + 1, z, x, h0 + 3, z, None)
    for x, z in EAU[i]:                                                   # ponts plats
        r = math.hypot(x, z - CZ)
        if abs(r - PONTS[i]) < 2.7 or PAVE[x + X, z]: w.put(x, y, z, "dark_oak_planks")
for k in (-1, 1):                                                         # source : rochers, puis lavoir au bord de l'eau
    for j in range(3):
        x, z = pol(134 + 4 * j - 3, CHUTE + k * (4.6 - .6 * j)); h = [5, 3, 2][j]
        for a in range(-3, 4):
            for b in range(-3, 4):
                for c in range(h + 1):
                    if math.hypot(a, b) < (2.6 - .4 * j) * (1 - .6 * c / (h + 1)) + .7 * (rn(x + a + c, z + b) - .3) and (x + a, z + b) not in EAU[0]: w.put(x + a, L[0] + 1 + c, z + b, "moss_block" if rn(a + x, c + z) < .25 else "stone" if rn(b, c + x) < .5 else "andesite"); OCC1.add((x + a, z + b))
panneau(*(lambda p: (p[0], L[0] + 1, p[1]))(pol(143, CHUTE + 3.2)), 3, "Source", "et lavoir")
for j in range(4): x, z = pol(142.6, CHUTE - 2 - j * .9); w.put(x, L[0] + 1, z, "barrel" if j % 2 else "smooth_stone_slab", **({"facing": "up", "open": "false"} if j % 2 else SL)) if vide(x, L[0] + 1, z) and w.get(x, L[0], z) else None

# ================================================================ cercle 1
for x in range(-8, 9):                                                    # cour d'honneur, de la porte au belvédère qui domine tout le puits
    for z in range(CZ - 154, CZ - 120):
        r = math.hypot(x, z - CZ)
        if r < 121.3: continue
        w.fill(x, L[0] + 1, z, x, L[0] + 5, z, None); OCC1.add((x, z)); ax = abs(x)
        w.put(x, L[0], z, "polished_blackstone" if ax == 8 or r < 122.4 else "polished_andesite" if ax < 2 or int(r) % 7 == 0 else "stone_bricks" if rn(x, z) < .6 else "andesite")
for sg in (-1, 1):
    for z in (CZ - 146, CZ - 136, CZ - 126): w.put(sg * 7, L[0] + 1, z, MOD + ("penjing" if z != CZ - 126 else "crystal_lamp_wood"), facing="east" if sg < 0 else "west")
for x in range(-8, 9):
    for z in range(CZ - 122, CZ - 118): w.fill(x, L[0] + 2, z, x, L[0] + 3, z, None)      # la rambarde s'abaisse pour laisser voir le puits
lieu("belvédère", 0, L[0] + 1, CZ - 124)
s, f = halle("accueil", 0, 22, 132, (3, 8), 10, ("Accueil", "Déclare ton nom"))
meub(s, f, [(0, 3, "ink_scroll", "north"), (0, 1, "tea_table", "north"), (0, 2, "meditation_cushion", "north"), (-6, 3, "scroll_rack", "north"), (6, 3, "scroll_rack", "north"), (-6, -2, "penjing", "east"), (6, -2, "penjing", "west"), (-4, 0, "meditation_cushion", "east"), (4, 0, "meditation_cushion", "west")])
s, f = halle("salle d'armes", 0, 100, 131, (3, 8), 10, ("Salle d'armes",), h=6)
meub(s, f, [(u, 4, "sword_rack", "north") for u in (-6, -4, -2, 2, 4, 6)] + [(0, 4, "war_drum", "north"), (-7, 0, "smith_rack", "east"), (7, 0, "smith_rack", "west"), (-7, 2, "barrel"), (7, 2, "barrel"), (-7, -2, "barrel")])
s, p = ronde("infirmerie", 0, 124, 131, ("Infirmerie",))
garni(s, p, [(7, 150, "apothecary_cabinet"), (7, 180, "pill_shelf"), (7, 210, "apothecary_cabinet"), (0, 0, "incense_burner"), (4, 180, "tea_table"), (7, 60, "herb_rack")])
for a in (90, 115, 245, 270, 295): b = (a + p) % 360; x, z = round(6.4 * math.sin(math.radians(b))), round(-6.4 * math.cos(math.radians(b))); D.lit(s, x, 1, z, OPP[face(b)], "white") if s.get(x, 1, z) is None else None
s, f = halle("réfectoire", 0, 158, 131, (3, 8, 13), 14, ("Réfectoire",), h=6, rise=13)
for v in (-4, 1): table(s, f, -11, -3, v); table(s, f, 3, 11, v)
table(s, f, -11, -3, 5) if False else None; meub(s, f, [(u, 6, "barrel") for u in (-11, -10, 10, 11)] + [(-1, 6, "tea_table", "north"), (0, 6, "fruit_offering", "north"), (1, 6, "tea_table", "north")])
s, f = halle("cuisines", 0, 199, 131, (3, 8), 12, ("Cuisines",), h=6)
for u in (-6, -5, -3, -2): s.put(u, f, 5, "smoker" if u % 2 else "furnace", facing="north", lit="true"); s.put(u, f + 1, 5, "brick_wall", waterlogged="false")
for u in (2, 5): s.put(u, f, 5, "water_cauldron", level="3")
meub(s, f, [(3, 5, "barrel"), (4, 5, "barrel"), (6, 5, "barrel"), (-7, 1, "herb_rack", "east"), (7, 1, "herb_rack", "west"), (7, 3, "barrel")])
for u in range(-4, 5): s.put(u, f, 1, "smooth_stone_slab", **ST) if abs(u) > 0 else None
for u in (-5, 5): s.put(u, f, -2, "hay_block", axis="y")
s, p = ronde("grenier", 0, 213, 131, ("Grenier",))
for r, n in ((7.6, 15), (6.4, 11)):
    for j in range(n):
        a = 45 + j * 270 / n + p; x, z = round(r * math.sin(math.radians(a))), round(-r * math.cos(math.radians(a)))
        if s.get(x, 1, z) is None: s.box(x, 1, z, x, 1 + (rn(x + 9, z + 9) > .4), z, "hay_block" if j % 3 == 0 else "barrel", **({"axis": "y"} if j % 3 == 0 else {"facing": "up", "open": "false"}))
s, f = halle("bains", 0, 277, 131, (3, 8), 12, ("Bains",))
s.box(-6, f - 2, 0, 6, f - 1, 4, "polished_diorite"); s.box(-5, f - 1, 1, 5, f - 1, 3, "water", level="0")
meub(s, f, [(-7, 4, "folding_screen", "east"), (7, 4, "folding_screen", "west"), (-7, -3, "barrel"), (7, -3, "barrel"), (-4, -4, "floor_lamp", "south"), (4, -4, "floor_lamp", "south")])
s, p = ronde("atelier", 0, 303, 131, ("Atelier", "bois et tissu"))
garni(s, p, [(0, 0, ":crafting_table"), (1, 90, ":crafting_table"), (7, 180, ":loom"), (7, 160, ":loom"), (7, 200, ":loom"), (7, 90, ":stripped_dark_oak_log"), (7, 100, ":stripped_dark_oak_log"), (6, 95, ":stripped_dark_oak_log"), (7, 260, ":white_wool"), (7, 270, ":green_wool"), (7, 280, ":purple_wool"), (4, 250, "tea_table")])
# ================================================================ cercle 2
s, f = halle("salle des arts martiaux", 1, 18, 97, (3, 8, 12), 13, ("Arts martiaux",), h=7, rise=13)
s.box(-10, f - 1, -4, 10, f - 1, 4, "stripped_spruce_wood", axis="x")
meub(s, f, [(u, 6, "sword_rack", "north") for u in (-9, -6, 6, 9)] + [(0, 6, "ink_scroll", "north"), (-2, 6, "war_drum", "north"), (2, 6, "incense_burner", "north"), (-11, 0, "arhat_statue", "east"), (11, 0, "arhat_statue", "west"), (-11, -3, "meditation_cushion", "east"), (-11, 3, "meditation_cushion", "east"), (11, -3, "meditation_cushion", "west"), (11, 3, "meditation_cushion", "west")])
s, f = halle("école", 1, 110, 97, (3, 8), 12, ("École", "des poisons"))
for v in (-2, 1):
    for u in (-5, -3, 3, 5): s.put(u, f, v, "dark_oak_slab", **ST); s.put(u, f, v - 1, MOD + "meditation_cushion", facing="south")
meub(s, f, [(0, 4, ":lectern"), (-7, 5, "poison_shelf", "north"), (-5, 5, "poison_shelf", "north"), (5, 5, "herb_rack", "north"), (7, 5, "herb_rack", "north"), (0, 5, "ink_scroll", "north")]); s.put(0, f, 4, "lectern", facing="north", has_book="false", powered="false")
s, p = ronde("méditation", 1, 153, 96, ("Méditation",))
garni(s, p, [(0, 0, "incense_burner")] + [(5, a, "meditation_cushion") for a in range(30, 360, 60)] + [(7.4, 180, "guqin_table"), (7.4, 140, "qi_geode"), (7.4, 220, "qi_geode")])
s, f = halle("salle des formations", 1, 200, 97, (3, 8, 12), 13, ("Formations", "théorie"), h=6, rise=13)
meub(s, f, [(0, 0, "formation_table", "north"), (-5, 0, "formation_table", "north"), (5, 0, "formation_table", "north")] + [(u, -2, "meditation_cushion", "south") for u in (-5, 0, 5)] + [(u, 6, "scroll_rack", "north") for u in (-10, -8, -6, 6, 8, 10)] + [(0, 6, "ink_scroll", "north"), (-11, 2, "spirit_stones", "east"), (11, 2, "spirit_stones", "west")])
# ================================================================ cercle 3 : les îlots, puis les quartiers des cercles 1 et 2
part("ilots.py"); part("quartiers.py")
for a in (45, 135, 225, 300): lieu(f"tour de l'étang {a}", *(lambda p: (p[0], L[3] + 1, p[1]))(pol(33, a)))

# ================================================================ les pièces des parois et de la maison ronde
LITS = [0]
def poser(R, dr, da, a, y, n, coul="green"):
    """dr depuis la façade, da en blocs le long du mur."""
    a = a + da / (R + dr) * 180 / math.pi; x, z = pol(R + dr, a)
    if n == "lit":
        f = OPP[face(a)]; dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[f]
        if (x + X) // 48 != (x + dx + X) // 48 or z // 48 != (z + dz) // 48: return      # un lit coupé entre deux morceaux casse à la pose
        if vide(x, y + 1, z) and vide(x + dx, y + 1, z + dz) and w.get(x, y, z) and w.get(x + dx, y, z + dz): D.lit(Sub(0, 0, 0), x, y + 1, z, f, coul); LITS[0] += 1
        return
    if not vide(x, y + 1, z) or w.get(x, y, z) is None: return
    nu = n in ("barrel", "chest", "hay_block", "loom", "crafting_table", "white_wool", "bookshelf")
    w.put(x, y + 1, z, n if nu else MOD + n, **({"facing": "up", "open": "false"} if n == "barrel" else {"facing": face(a), "type": "single", "waterlogged": "false"} if n == "chest" else {"axis": "y"} if n == "hay_block" else {} if n in ("crafting_table", "white_wool", "bookshelf") else {"facing": face(a)}))
P = {"dortoir": [(6.5, -8, "lit"), (6.5, -5, "lit"), (6.5, 5, "lit"), (6.5, 8, "lit"), (7.6, -2, "chest"), (7.6, 2, "chest"), (7.6, 0, "sword_rack"), (3, 7, "tea_table"), (3, 6, "meditation_cushion"), (3, -7, "folding_screen"), (4.5, 0, "floor_lamp"), (7.6, -9.4, "barrel"), (7.6, 9.4, "barrel")],
     "garde": [(8, -6, "sword_rack"), (8, -3, "sword_rack"), (8, 3, "smith_rack"), (4, 0, "tea_table"), (6.5, 7, "lit"), (3, -7, "barrel")],
     "ecurie": [(8, -8, "hay_block"), (8, -7, "hay_block"), (8, 0, "hay_block"), (8, 7, "hay_block"), (7, 8, "barrel"), (7, -8, "barrel")],
     "reserve": [(8, d, "barrel") for d in (-8, -7, -5, -4, 4, 5, 7, 8)] + [(6, -8, "hay_block"), (6, 8, "barrel")],
     "linge": [(8, -7, "loom"), (8, -4, "white_wool"), (8, -3, "white_wool"), (8, 4, "loom"), (8, 7, "chest"), (4, 0, "folding_screen")],
     "etude": [(8, -7, "scroll_rack"), (8, -4, "bookshelf"), (8, -3, "bookshelf"), (8, 4, "scroll_rack"), (5, 0, "tea_table"), (5, 3, "tea_table"), (4, 0, "meditation_cushion"), (4, 3, "meditation_cushion")],
     "maitre": [(6.5, -6, "lit"), (7.6, -3, "chest"), (8, 2, "scroll_rack"), (5, 5, "tea_table"), (5, -1, "folding_screen")]}
for j in range(NB // 4):
    a = (j + .5) * 1440 / NB; d0 = ecart(a, 0)
    if ecart(a, 0) > ARC - 3 or passage(a, 161, 13) or d0 < 8 or any(ecart(a, piece(b)) < 3 for b in MONTEES): continue
    sous = "garde" if d0 < 20 else "ecurie" if 320 < a < 341 else "reserve" if 140 < a < 222 else "linge" if 262 < a < 292 else "etude" if 40 < a < 60 else "dortoir" if j % 2 else "reserve" if a > 222 else "etude"
    for e, t in ((0, sous), (5, "dortoir" if d0 > 25 else "garde"), (10, "maitre" if j % 4 == 0 else "etude" if j % 4 == 2 else "reserve")):
        for q in P[t]: poser(R0 + .4, *q[:2], a, L[0] + e, q[2])
PP = {"cellule": [(4.5, -4, "lit"), (4.5, 4, "lit"), (5.6, -1, "chest"), (5.6, 1, "scroll_rack")], "armes": [(5.6, -4, "sword_rack"), (5.6, -1, "smith_rack"), (5.6, 3, "sword_rack"), (2, 5, "barrel")],
      "poison": [(5.6, -4, "poison_shelf"), (5.6, 0, "poison_cauldron"), (5.6, 4, "herb_rack"), (2, 5, "soul_jar")], "archives": [(5.6, -4, "scroll_rack"), (5.6, -1, "bookshelf"), (5.6, 0, "bookshelf"), (5.6, 3, "scroll_rack"), (3, 0, "tea_table")],
      "medit": [(4, 0, "meditation_cushion"), (5.6, 0, "incense_burner"), (5.6, -4, "qi_geode"), (5.6, 4, "penjing")], "tresor": [(5.6, -4, "chest"), (5.6, -1, "chest"), (5.6, 1, "spirit_stones"), (5.6, 4, "qi_geode")]}
CYCLE = {1: (("medit", "armes", "archives"), ("cellule", "cellule", "medit")), 2: (("poison", "armes", "poison"), ("archives", "cellule", "poison")), 3: (("tresor", "archives", "medit"), ("archives", "tresor", "medit"))}
for k, (i, a, l) in enumerate(SALLES):
    if pres_escalier(a, i, MUR[i], 15) or i == 3 and any(ecart(a, b) * math.pi / 180 * MUR[3] < 20 for b in (0, 90, 180)): continue
    for e in (0, 1):
        for q in PP[CYCLE[i][e][k % 3]]: poser(MUR[i] + .4, *q[:2], a, L[i] + 5 * e, q[2], "purple" if i == 2 else "green")
for i, angs in ((2, (30, 130, 210, 300)),):      # escaliers vers les galeries
    n3 = TRAVEES[i] // 3
    for a in angs:
        a = (round(a * n3 / 360 - .5) + .5) * 360 / n3; x, z = pol(MUR[i] + 4, a); w.fill(x - 1, L[i] + 1, z - 1, x + 1, L[i] + 4, z + 1, None); D.spirale(Sub(x, 0, z), 0, 0, L[i] + 1, L[i] + 5); p = pol(MUR[i] - 1, a); lieu(f"galerie {i} {round(a)}", p[0], L[i] + 6, p[1])
print("lits", LITS[0], "+ infirmerie, anciens et patriarche")
