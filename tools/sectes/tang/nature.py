# Sentier, forêt de bambous géants, sous-bois, lanternes.
for x in range(-20, 250):                                                 # sentier en lacets, demi-marches
    for z in range(8, 130):
        d, h = VD[x + X, z], VH[x + X, z]
        if d < 3 and kindof[x + X, z] != 1:
            y2_ = int(round(h * 2)); y = y2_ // 2; w.fill(x, y + 1, z, x, y + 8, z, None); w.fill(x, max(Y0, y - 4), z, x, y, z, "stone"); q = rn(x, z)
            w.put(x, y, z, "mossy_cobblestone" if d > 2.2 and q < .5 else "stone_bricks" if q < .3 else "andesite" if q < .6 else "tuff_bricks" if q < .85 else "mossy_stone_bricks")
            if y2_ % 2: w.put(x, y + 1, z, "andesite_slab" if q < .5 else "stone_brick_slab", **SL)
occ = np.zeros(H.shape, bool); occ |= RR < 171; occ |= VD < 5.5; occ |= (RR < 217) & (np.abs(ANG) < 15); occ |= (RR < 200) & (np.abs(ANG) < 35)
_o = occ.copy()
for a in (-1, 0, 1):
    for b in (-1, 0, 1): occ |= shift(_o, a, b)
def bambou_geant(x, y, z, q):
    """Un tronc de bambou, courbé vers le haut, avec des touffes claires."""
    h = q.randint(18, 34); e = q.uniform(0, 6.28); c_ = q.uniform(.6, 3.2); px, pz = x, z
    for c in range(1, h + 1):
        t = c / h; nx, nz = round(x + math.cos(e) * c_ * t ** 2.6), round(z + math.sin(e) * c_ * t ** 2.6)
        if (nx, nz) != (px, pz): w.put(nx, y + c - 1, nz, "bamboo_block", axis="y") if w.get(nx, y + c - 1, nz) is None else None
        w.put(nx, y + c, nz, "bamboo_block", axis="y"); px, pz = nx, nz
        if t > .45 and q.random() < .34 or c == h:
            r = 1.2 + 1.5 * math.sin(math.pi * min(1, (t - .4) / .6)) ; f = q.uniform(0, 6.28); ox, oz = nx + math.cos(f) * 1.1, nz + math.sin(f) * 1.1; n = "azalea_leaves" if q.random() < .35 else "jungle_leaves"
            for a in range(-3, 4):
                for b in range(-3, 4):
                    d = math.hypot(nx + a - ox, nz + b - oz)
                    if d < r and q.random() < .84: leaf(nx + a, y + c, nz + b, n)
                    if r - 1 < d < r + .6 and q.random() < .3: leaf(nx + a, y + c - 1, nz + b, n)
                    if d < r * .5: leaf(nx + a, y + c + 1, nz + b, n)
bois = fbm(150, 26)
def planter(n, gap, masque, make, seed):
    q = random.Random(seed); pts = []; cand = np.argwhere(masque & ~occ & soft & (np.minimum(np.minimum(gx + X, X - gx), np.minimum(gz, Z1 - gz)) > 6)).tolist(); q.shuffle(cand)
    for i, k in cand:
        x, z = i - X, k
        if any((x - a) ** 2 + (z - b) ** 2 < gap * gap for a, b in pts): continue
        make(x, T(x, z), z, q); pts.append((x, z)); occ[max(0, i - 1):i + 2, max(0, k - 1):k + 2] = True
        if len(pts) >= n: break
    return len(pts)
def touffe(x, y, z, q):
    """Bambou du jeu, en bouquet."""
    for _ in range(q.randint(3, 6)):
        a, b = x + q.randint(-1, 1), z + q.randint(-1, 1)
        if vide(a, y + 1, b) and w.name(a, y, b) in ("grass_block", "moss_block", "podzol", "coarse_dirt"):
            n = q.randint(7, 13)
            for c in range(1, n + 1):
                if w.get(a, y + c, b) is None: w.put(a, y + c, b, "bamboo", age="1", stage="1", leaves="large" if c >= n - 1 else "small" if c >= n - 3 else "none")
                else: break
nb = [planter(700, 4, bois > .5, bambou_geant, 2), planter(300, 6, bois > .3, bambou_geant, 3), planter(260, 5, bois <= .55, touffe, 4)]
tq = random.Random(6)
for x, z in touffe_i: touffe(x, HYI[x + X, z], z, tq)
for x, z in geant_i: bambou_geant(x, HYI[x + X, z], z, tq)
nf = noise(160, 5) + .4 * noise(161, 2)
for i, z in np.argwhere(soft & ~_o & (nf > .72)).tolist():
    x = i - X
    if vide(x, T(x, z) + 1, z) and w.name(x, T(x, z), z) in ("grass_block", "moss_block", "podzol"): w.put(x, T(x, z) + 1, z, "fern" if rn(x, z) > .45 else "azalea" if rn(z, x) > .85 else "short_grass")
for x, z, r, a in CEL:
    y = HYI[x + X, z]
    if 44 < r < 168 and w.name(x, y, z) in ("grass_block", "moss_block") and nf[x + X, z] > .74:
        if vide(x, y + 1, z) and (x, z) not in RESERVE: w.put(x, y + 1, z, "fern" if rn(x, z) > .5 else "short_grass")
for _ in range(90):                                                       # fleurs vénéneuses sauvages, dans les clairières
    x, z = tq.randint(-X + 10, X - 10), tq.randint(8, Z1 - 8)
    if soft[x + X, z] and not _o[x + X, z]:
        f = tq.choice(POISONS)
        for _ in range(6):
            a, b = x + tq.randint(-2, 2), z + tq.randint(-2, 2)
            if w.name(a, T(a, b), b) in ("grass_block", "moss_block") and w.name(a, T(a, b) + 1, b) in (None, "short_grass", "fern"): fleur(a, T(a, b) + 1, b, f)
def lampadaire(x, y, z, n="floor_lamp"):
    if vide(x, y + 1, z) and w.name(x, y, z) and (x, z) not in RESERVE: w.put(x, y + 1, z, MOD + n, facing="north")
for i in range(40, len(cx_) - 60, 58):                                    # le long du sentier
    k = 1 if (i // 58) % 2 else -1; dx, dz = cx_[i + 5] - cx_[i - 5], cz_[i + 5] - cz_[i - 5]; n = math.hypot(dx, dz); x, z = round(cx_[i] - k * dz / n * 4), round(cz_[i] + k * dx / n * 4)
    lampadaire(x, T(x, z), z)
def rang(i, r, pas, dec=0, n="floor_lamp"):
    for a in np.arange(dec, 360, pas):
        x, z = pol(r, a)
        if w.name(x, L[i], z) != "water": lampadaire(x, L[i], z, n)
rang(3, 36.5, 30, 15, "crystal_lamp_wood")
for u in (-9, 9):
    for z in range(38, CZ - 197, 8): lampadaire(u, L[0], z)
lieu("arrivée du sentier", 0, L[0] + 1, 42)
print("bambous", nb)
