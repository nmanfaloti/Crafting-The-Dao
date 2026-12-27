# Le Mont Hua, étape par étape.
KEEP = np.zeros(H.shape, bool)
def keep(x0, x1, z0, z1): KEEP[rect(x0, x1, z0, z1)] = True
def ligne(pts, l):
    h, out = l // 2, set()
    for (a, b), (c, d) in zip(pts, pts[1:]):
        n = max(abs(c - a), abs(d - b), 1)
        for i in range(n + 1):
            x, z = round(a + (c - a) * i / n), round(b + (d - b) * i / n); out |= {(x + p, z + q) for p in range(-h, h + 1) for q in range(-h, h + 1)}
    return {(x, z) for x, z in out if IN(x, z)}
R = {1: [[(0, Z0 + 1), (0, 16)], [(0, 31), (0, 73)], [(0, 40), (-13, 40)], [(0, 52), (35, 52), (35, 44)], [(0, 87), (0, 124)], [(-9, 104), (-28, 104)]],
     2: [[(0, 64), (-13, 64)], [(0, 40), (13, 40)], [(0, 64), (13, 64)], [(35, 52), (42, 52), (42, 58)], [(0, 118), (-53, 118), (-53, 106), (-57, 106)], [(0, 118), (53, 118), (53, 114), (57, 114)], [(-68, 106), (-77, 105)], [(66, 114), (72, 112), (74, 99)]],
     3: [[(-44, 118), (-44, 145)], [(44, 118), (44, 145)], [(-44, 167), (44, 167)], [(0, 167), (0, 170)], [(-29, 118), (-29, 124)], [(29, 118), (29, 124)], [(-71, 106), (-72, 122), (-76, 122)], [(-72, 122), (-71, 134)], [(-73, 105), (-78, 99)], [(70, 113), (72, 126), (75, 126)], [(0, -3), (17, -3)], [(-50, 167), (-50, 201)], [(-47, 92), (-20, 90), (0, 90)], [(47, 92), (20, 90), (0, 90)], [(0, 52), (-30, 52)]],
     4: [[(0, 13), (-14, 13), (-20, 18), (-24, 18)], [(0, 13), (14, 13), (20, 18), (24, 18)], [(-28, 167), (-28, 168)], [(29, 167), (29, 168)], [(13, 167), (13, 184), (9, 187), (9, 190)], [(-42, 52), (-42, 56)], [(-42, 52), (-42, 50)], [(-30, 52), (-42, 52)], [(74, 126), (74, 136), (77, 135)]]}
def routes(etape):
    al = [r for k in range(1, etape + 1) for r in R[k]]
    if etape < 3:
        for r in al: pave(ligne(r, 3), "terre" if etape == 1 else "gravier")
        return
    for r in al: pave(ligne(r, 5 if all(kindof[x + X, z - Z0] == 1 for x, z in r) else 3), "rue")
    if etape == 4:                                                       # la grande cour est dallée d'un bord à l'autre, sauf au pied des pruniers
        pave([(x, z) for x in range(-56, 57) for z in range(89, 146) if min((x - a) ** 2 + (z - b) ** 2 for a, b in PLUMS) > 11 + 3 * rn(x, z)], "cour")
        for r in ([(0, Z0 + 1), (0, 16)], [(0, 31), (0, 73)], [(0, 87), (0, 90)], [(0, 118), (0, 124)]): pave(ligne(r, 9 if r[0][1] != 118 else 5), "allee")


for k_ in R:
    for r in R[k_]:
        for x, z in ligne(r, 7): KEEP[x + X, z - Z0] = True
for n, (x, z, t, r) in P.items(): keep(x - r - 2, x + r + 2, z - r - 2, z + r + 2)
keep(-22, 22, 118, 146); keep(-10, 10, Z0, 90); KEEP |= False
for x, z in OPEN: KEEP[max(0, x + X - 2):x + X + 3, max(0, z - Z0 - 2):z - Z0 + 3] = True

# --- ruines et nature
for i, (n, (x, z, t, r)) in enumerate(P.items()):
    if n in ("place", "portail", "terrain", "marche", "retraite", "prunier", "jardin", "puits", "tour_o", "tour_e", "ecurie", "dortoir_c", "meditation"): continue
    a, b = (r - 1, max(3, r - 3)) if n != "hall" else (12, 8)
    if t % 2: a, b = b, a
    ruine(x, LV(n), z, a, b, 100 + i)
for k in (-1, 1):                                                        # ancien portail effondré
    w.fill(k * 9, 1, 6, k * 9, 3 if k < 0 else 6, 6, "mossy_stone_bricks"); w.put(k * 9, 4 if k < 0 else 7, 6, "mossy_stone_brick_wall")
random.seed(21); done = []; WILD = {"grass_block", "moss_block", "coarse_dirt"}
def sol(x, z):
    y = min(TOP - 1, T(x, z) + 1)
    while y > 0 and soft_(w.name(x, y, z)): y -= 1
    return y
def plant(x0, x1, z0, z1, n, gap, r, make, tries, ymax=125):
    k = 0
    for _ in range(tries):
        if k >= n: break
        x, z = random.randint(x0, x1), random.randint(z0, z1)
        if not (Z0 + 4 < z < Z1 - 4 and abs(x) < X - 4) or any((x - a) ** 2 + (z - b) ** 2 < (gap + g) ** 2 / 4 for a, b, g in done): continue
        c = 2; ym = sol(x, z)
        if KEEP[x - c + X:x + c + 1 + X, z - c - Z0:z + c + 1 - Z0].any() or w.name(x, ym, z) not in WILD or ym > ymax: continue
        if r and any(abs(T(x + a, z + b) - ym) > 3 for a, b in N4): continue
        make(x, ym, z); done.append((x, z, gap)); k += 1
pin = lambda x, y, z: pine(x, y, z, random.randint(8, 14))
oak = lambda x, y, z: round_tree(x, y, z, random.randint(5, 8), random.uniform(3.2, 4.4), random.choice(["oak_leaves", "azalea_leaves"]), "oak_log")
def bush(x, y, z):
    L = random.choice(["azalea_leaves", "oak_leaves", "spruce_leaves", "spruce_leaves"])
    for a in range(-2, 3):
        for b in range(-2, 3):
            for c in range(3):
                if a * a + b * b + c * c * 1.6 < 3.2 + random.random(): leaf(x + a, y + 1 + c, z + b, L)
def rocher(x, y, z):
    r = random.uniform(1.3, 2.7)
    for a in range(-3, 4):
        for b in range(-3, 4):
            for c in range(-1, 4):
                if a * a + b * b * 1.3 + c * c * 1.5 < r * r and w.get(x + a, y + c, z + b) is None: w.put(x + a, y + c, z + b, "mossy_cobblestone" if rn(x + a, z + b) > .7 else "andesite" if rn(a + x, c + z) > .45 else "diorite")
def vieux(x, y, z, k): great_tree(x, y, z, *k, "cherry_leaves", "cherry_wood", x * 7 + z, low=3)
PLUMS = [(-50, 134), (50, 134), (-14, 91), (15, 91), (-52, 74 - 4), (53, 69), (-30, 166 + 20), (44, 176), (-90, 134), (91, 112), (-13, 26), (14, 25), (-70, 112), (70, 105), (-46, 26), (-52, 176), (22, 206), (-16, 217)]
def pruniers(k):
    """Les mêmes arbres, plus grands à chaque étape."""
    for i, (x, z) in enumerate(PLUMS):
        y = T(x, z)
        if k == 0 and i % 4: continue
        if k == 1 and i % 2: continue
        if not soft_(w.name(x, y + 1, z)) and k < 2: continue
        vieux(x, y, z, {0: (7, 3.4, .8), 1: (8, 4.2, .8), 2: (9, 4.8, .9), 3: (12, 6.2, 1.2), 4: (14, 7.6, 1.5)}[k])
prunier(P["prunier"][0], LS, P["prunier"][1], 0); 
with_ = [plant(-X, X, Z0, 60, 60, 9, 1, pin, 1500), plant(-X, X, Z0, 200, 26, 10, 1, oak, 1200), plant(-X, X, 60, Z1, 210, 7, 1, pin, 6000), plant(-X, X, Z0, Z1, 190, 5, 0, bush, 4000), plant(-X, X, Z0, 220, 46, 7, 0, rocher, 1500)]
AVANT = w.a.copy(); pruniers(0)
for x in range(-X, X + 1):
    for z in range(Z0, Z1 + 1):
        y, r = sol(x, z), random.random()
        if w.name(x, y, z) not in ("grass_block",) or w.get(x, y + 1, z): continue
        if r < .16: w.put(x, y + 1, z, "short_grass")
        elif r < .21: w.put(x, y + 1, z, "fern")
        elif r < .218: w.put(x, y + 1, z, random.choice(["azure_bluet", "oxeye_daisy", "allium"]))
        elif r < .5 and min((x - a) ** 2 + (z - b) ** 2 for a, b in PLUMS[::4] + [P["prunier"][:2]]) < 40: w.put(x, y + 1, z, "pink_petals", facing=random.choice(kit.TURN), flower_amount=str(random.randint(1, 4)))
finir()

TITRES = dict(portail="le portail", place="la place", hall="le grand hall", dortoir_a="les logements des disciples", dortoir_b="un dortoir", dortoir_c="un troisième dortoir", puits="le puits", terrain="le terrain d'entraînement", cuisine="la cuisine", missions="le hall des missions", entrepot="l'entrepôt", meditation="le pavillon de méditation", forge="la forge",
    maitre="la résidence du maître", ancien_o="une maison d'ancien", ancien_e="une maison d'ancien", bibliotheque="la bibliothèque des techniques", alchimie="la salle d'alchimie", jardin="le jardin d'herbes", formations="la salle des formations", marche="le marché", tour_o="une tour de guet", tour_e="une tour de guet", arene="l'arène de duel", ancetres="la salle des ancêtres", retraite="la grotte de retraite", bains="les bains", caserne="la caserne", ecurie="l'écurie", prison="la prison", pagode="la pagode d'épreuves", prunier="le grand prunier")
NOPAVE = set()
CIBLES = []
def batir(etape, n, plan, sc=True):
    x, z, t, r = P[n]; r += 1 if n != "hall" else 2; y = L3 if n == "retraite" else LV(n)
    rx = 12 if n == "portail" else r + 1; rz = 14 if n == "hall" else r + 1
    with chantier(n, TITRES[n], etape, (x - rx, x + rx, z - rz, z + rz) if sc else None):
        if n not in ("retraite", "prunier"): nettoie(x - rx, x + rx, z - rz, z + rz, max(0, y - 3), y + 60)
        plan(x, y, z, t); CIBLES.append((etape, n, x, y, z))
    if n in ("place", "terrain", "arene", "jardin"): NOPAVE.update((a, b) for a in range(x - r + 1, x + r) for b in range(z - r + 1, z + r) if n != "arene" or math.hypot(a - x, b - z) < 11.4)
def enceinte():
    """Mur blanc à toit de tuiles, du portail jusqu'aux pentes, terminé par un pilier."""
    for k in (-1, 1):
        for i in range(12, 100):
            x = k * i; g = max(T(k * j, 6) for j in range(i // 6 * 6, i // 6 * 6 + 6))
            if g > 9: break
            for z in (5, 6, 7): w.fill(x, T(x, z), z, x, g + 8, z, None) if 0 else None
            w.fill(x, min(T(x, 6), g), 6, x, g + 1, 6, "stone_bricks"); w.fill(x, g + 2, 6, x, g + 4, 6, WALL)
            if i % 6 == 0: w.fill(x, g + 1, 6, x, g + 5, 6, RED, axis="y")
            w.put(x, g + 5, 6, "deepslate_tiles"); w.put(x, g + 6, 6, TRIM + "_slab", **SL)
            for q, f in ((-1, "south"), (1, "north")): w.put(x, g + 5, 6 + q, "deepslate_tile_stairs", facing=f, half="bottom")
        x = k * (i // 6 * 6); g = T(x, 6); w.fill(x - 1, g, 5, x + 1, g + 7, 7, "stone_bricks"); w.fill(x - 1, g + 8, 5, x + 1, g + 8, 7, "stone_brick_slab", **SL)


# --- étape 1 : le campement
for n, f in dict(place=place_1, puits=puits_1, dortoir_a=huttes, hall=hall_1, terrain=terrain_1, portail=portail_1).items(): batir(1, n, f, n in ("hall", "dortoir_a", "portail"))
with chantier("pruniers", "les jeunes pruniers", 1): pruniers(1)
with chantier("chemins", "les sentiers", 1, rang=-1): routes(1)
finir()
# --- étape 2 : la petite secte
for n, f in dict(cuisine=cuisine_1, entrepot=entrepot_1, dortoir_b=maison, missions=missions, forge=forge_1, meditation=pavillon).items(): batir(2, n, f)
with chantier("pruniers", "les pruniers", 2): pruniers(2); 
with chantier("prunier", "le prunier du sommet, qui renaît", 2): nettoie(-13, 15, 199, 225, LS - 1, LS + 45); prunier(1, LS, 212, 2)
with chantier("chemins", "les chemins de gravier", 2, rang=-1): routes(2)
finir()
# --- étape 3 : la secte
with chantier("murs", "les murs et les escaliers", 3): stairs_all(False); masonry(False); stairs_all(False)
for n, f in dict(place=place_2, puits=puits_2, hall=hall_2, dortoir_a=maison, terrain=terrain_2, bibliotheque=biblio_1, alchimie=alchimie_1, jardin=jardin_1, formations=formations, ancien_o=maison_jardin, ancien_e=maison_jardin, maitre=maitre_1, marche=marche_1, tour_o=tour_1, tour_e=tour_1, portail=portail_2).items(): batir(3, n, f)
with chantier("enceinte", "le mur d'enceinte", 3): enceinte()
def lanternes(e):
    for x, z in [(k * 6, q) for k in (-1, 1) for q in ((34, 52, 70, 121) if e == 3 else (-10, 0, 12, 34, 43, 52, 61, 70, 121))] + [(k * 40, 121) for k in (-1, 1)] + [(k * 40, 142) for k in (-1, 1)] + [(k * 20, 164) for k in (-1, 1)] + [(-69, 118), (69, 121), (-46, 164), (46, 164), (57, 109), (-57, 111)]:
        if T(x, z) in (0, L1, L2, L3, WG, EG): lanterne(x, T(x, z), z)
with chantier("lanternes", "les lanternes et les pruniers", 3): lanternes(3); pruniers(3)
with chantier("prunier", "le prunier du sommet", 3): nettoie(-13, 15, 199, 225, LS - 1, LS + 45); prunier(1, LS, 212, 3)
with chantier("chemins", "les rues pavées", 3, rang=-1): routes(3)
finir()
# --- étape 4 : la grande secte
for n, f in dict(portail=portail_3, hall=hall_3, dortoir_a=dortoir_3, dortoir_b=dortoir_3, cuisine=cuisine_2, entrepot=entrepot_2, caserne=caserne, bains=bains, ecurie=ecurie, dortoir_c=maison, arene=arene, tour_o=tour_2, tour_e=tour_2, meditation=meditation_2, bibliotheque=biblio_2, forge=forge_2, alchimie=alchimie_2, prison=prison, ancetres=ancetres, pagode=pagode, retraite=retraite).items(): batir(4, n, f, n != "retraite")
with chantier("lanternes", "les lanternes et les vieux pruniers", 4): lanternes(4); pruniers(4)
with chantier("enceinte", "le mur d'enceinte", 4): enceinte()
with chantier("prunier", "le prunier géant", 4): nettoie(-13, 15, 199, 225, LS - 1, LS + 45); prunier(1, LS, 212, 4)
with chantier("chemins", "la grande allée", 4, rang=-1): routes(4)
finir()
