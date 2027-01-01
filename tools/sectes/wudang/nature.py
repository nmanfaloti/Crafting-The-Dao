# Cascade, sentiers des terrasses, arbres et lanternes.
def sentier(pts, y, l=1.7):
    for (x0, z0), (x1, z1) in zip(pts, pts[1:]):
        n = int(math.hypot(x1 - x0, z1 - z0) * 2) + 1
        for i in range(n + 1):
            cx, cz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
            for x in range(int(cx - 3), int(cx + 4)):
                for z in range(int(cz - 3), int(cz + 4)):
                    if math.hypot(x - cx, z - cz) <= l and T(x, z) == y and (w.name(x, y + 1, z) is None): w.put(x, y, z, "smooth_stone" if rn(x, z) > .6 else "stone_bricks" if rn(z, x) > .5 else "andesite" if rn(x, z) > .25 else "gravel")
sentier([(-74, 240), (-84, 238), (-88, 226), (-90, 224)], WG); sentier([(-84, 238), (-88, 250), (-90, 257)], WG)
sentier([(69, 240), (80, 240)], EG); sentier([(92, 228), (92, 222)], EG)

occ = np.zeros(H.shape, bool)
occ[(kindof == 1) | (kindof == 3)] = True
occ |= (VD < 9) | (np.hypot(gx, gz - LAC) < R + 5) | ((np.abs(gx) < 9) & (gz < 112)) | (np.hypot(gx - 92, gz - 240) < 16)
occ |= (np.abs(gx + 52) < 11) & (gz > 322) & (gz < 372)
bat = np.zeros(H.shape, bool)
top_ = w.a.shape[1] - 1 - (w.a[:, ::-1, :] > 0).argmax(1) + Y0; occ |= top_ > H + 1
for d in range(3): occ |= shift(occ, 1, 0) | shift(occ, -1, 0) | shift(occ, 0, 1) | shift(occ, 0, -1)
def planter(n, gap, masque, make, seed):
    q = random.Random(seed); pts = []; cand = np.argwhere(masque & ~occ & soft & (edge > 5) & (gz > 6)).tolist(); q.shuffle(cand)
    for i, k in cand:
        x, z = i - X, k + Z0
        if any((x - a) ** 2 + (z - b) ** 2 < gap * gap for a, b in pts): continue
        make(x, T(x, z), z, q); pts.append((x, z)); occ[max(0, i - 2):i + 3, max(0, k - 2):k + 3] = True
        if len(pts) >= n: break
    return len(pts)
bois = fbm(150, 28)
nb = [planter(9, 20, (H < 45) & (np.abs(gx) > 40), lambda x, y, z, q: great_tree(x, y, z, q.randint(11, 14), 7, 1.4, "cherry_leaves", "cherry_wood", x * 7 + z, low=3), 1),
      planter(260, 5, bois > .47, lambda x, y, z, q: pine(x, y, z, q.randint(9, 15)), 2),
      planter(150, 4, bois > .42, lambda x, y, z, q: cypress(x, y, z, q.randint(9, 14)), 3),
      planter(26, 9, (H < 40) & (bois <= .47), lambda x, y, z, q: great_tree(x, y, z, q.randint(8, 10), 5, 1.05, "cherry_leaves", "cherry_wood", x * 5 + z, low=3), 4)]
for x, z in np.argwhere(soft & ~occ & (noise(160, 5) + .4 * noise(161, 2) > .78)).tolist():
    x -= X
    if w.get(x, T(x, z) + 1, z) is None and w.name(x, T(x, z), z) in ("grass_block", "moss_block"): w.put(x, T(x, z) + 1, z, "fern" if rn(x, z) > .6 else "azalea" if rn(z, x) > .82 else "short_grass")

q = random.Random(11)                                                     # quelques nénuphars, par petits groupes
for a in (.5, 2.2, 3.6, 5.3):
    cx, cz2 = 26 * math.cos(a), LAC + 26 * math.sin(a)
    for _ in range(5):
        x, z = round(cx + q.uniform(-3, 3)), round(cz2 + q.uniform(-3, 3))
        if w.name(x, 0, z) == "water" and w.get(x, 1, z) is None: fleur(x, 1, z, MOD + "ink_lotus") if q.random() < .55 else w.put(x, 1, z, "lily_pad")
def cypres_cour(x, y, z):
    for a in range(-1, 2):
        for b in range(-1, 2): w.put(x + a, y + 1, z + b, "smooth_quartz_slab" if a or b else "grass_block", **(SL if a or b else {"snowy": "false"}))
    cypress(x, y + 1, z, 11)
for k in (-1, 1):
    cypres_cour(k * 24, L2, 210); cypres_cour(k * 32, L2, 241)
    for z in (167, 184): cypres_cour(k * 13, L1, z)
def lampadaire(x, y, z):
    if w.get(x, y + 1, z) is None and w.name(x, y, z): w.put(x, y + 1, z, MOD + "floor_lamp", facing="north" if z % 2 else "south")
for k in (-1, 1):
    for z in (4, 10, 26, 33): lampadaire(k * 6, 0, z)
    for z in range(168, 193, 8): lampadaire(k * 7, L1, z)
    for z in (209, 230, 250): lampadaire(k * 20, L2, z)
    for z in range(262, 302, 9): lampadaire(k * 38, L2, z)
    for z in (326, 332): lampadaire(k * 7, L3, z)
    for x in (12, 20): lampadaire(k * x, LS, 384); lampadaire(k * x, LS, 411)
print("arbres", nb)

# ---- petits détails de roche : arêtes adoucies en demi-blocs, lianes, touffes sur les corniches, fleurs sauvages
dq = random.Random(33); DALLES = {"stone": "stone_slab", "andesite": "andesite_slab", "tuff": "tuff_slab", "diorite": "diorite_slab", "moss_block": "mossy_cobblestone_slab", "deepslate": "cobbled_deepslate_slab"}
nd = {k: 0 for k in ("dalles", "lianes", "touffes")}
for a, b, c in CORNICHES.tolist():
    x, y, z = a - X, b + Y0, c + Z0; n = w.name(x, y, z)
    if not IN(x + 1, z + 1) or not IN(x - 1, z - 1) or w.get(x, y + 1, z) is not None: continue
    voisins = [(p, r, w.name(x + p, y + 1, z + r)) for p, r in N4]
    if n in DALLES and any(v in DALLES or v == "calcite" for *_, v in voisins) and dq.random() < .3: w.put(x, y + 1, z, DALLES[n], **SL); nd["dalles"] += 1
    elif n in ("moss_block", "grass_block") and dq.random() < .3: w.put(x, y + 1, z, dq.choice(["fern", "short_grass", "short_grass", "moss_carpet", "azalea"])); nd["touffes"] += 1
    if y > 12 and dq.random() < .035:
        for (p, r), face in zip(N4, ("west", "east", "north", "south")):    # la liane pend devant la face, accrochée à la roche
            if w.get(x + p, y, z + r) is None:
                for d in range(dq.randint(2, 7)):
                    if w.get(x + p, y - d, z + r) is not None or w.name(x, y - d, z) not in (*DALLES, "calcite", "grass_block"): break
                    w.put(x + p, y - d, z + r, "vine", **{f: str(f == face).lower() for f in ("north", "south", "east", "west", "up")}); nd["lianes"] += 1
                break
for _ in range(70):
    x, z = dq.randint(-X + 8, X - 8), dq.randint(8, 300)
    if soft[x + X, z] and not occ[x + X, z] and kindof[x + X, z] == 0:
        f = dq.choice(FLEURS)
        for _ in range(7):
            a, b = x + dq.randint(-2, 2), z + dq.randint(-2, 2)
            if w.name(a, T(a, b), b) in ("grass_block", "moss_block") and w.name(a, T(a, b) + 1, b) in (None, "short_grass", "fern"): fleur(a, T(a, b) + 1, b, f)
print(nd)
