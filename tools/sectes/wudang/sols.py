# Sols, soutènements, escaliers et murs rouges.
_s = (HUA / "hua_sols.py").read_text(encoding="utf8")
for _a, _b in (('"stone_brick_wall"', '"diorite_wall"'), ('"chiseled_stone_bricks"', '"chiseled_quartz_block"'), ('"stone_brick_slab"', '"smooth_quartz_slab"')): _s = _s.replace(_a, _b)
for _a, _b in (("range(max(0, min(T(x + a, z + b) for a, b in side)), h + 1)", "range(max(0, min(T(x + a, z + b) for a, b in side), 0 if MACON[x + X, z] else h - 1 - int(3 * rn(x, z))), h + 1)"), ("if T(x + a, z + b) <= h - 5:", "if T(x + a, z + b) <= h - 5 and MACON[x + X, z]:")):
    assert _a in _s; _s = _s.replace(_a, _b)
exec(compile(_s, "hua_sols", "exec"), globals())


def taiji(x, z, r):
    """Vrai du côté noir. L'oeil de chaque côté est à r/2."""
    if math.hypot(x, z + r / 2) < r / 2: return True
    if math.hypot(x, z - r / 2) < r / 2: return False
    return x < 0


def dalle(x, z):
    f, q = rn(x, z), rn(z * 5 + 1, x * 3)
    return "polished_andesite" if x % 8 == 0 or z % 8 == 0 else "smooth_stone" if (x * 7919 ^ z * 104729) % 100 > 7 else "andesite" if q > .5 else "stone"


def allee(x, z):
    a = abs(x); return "polished_blackstone" if a == 4 else "chiseled_quartz_block" if a == 0 and z % 6 == 0 else "smooth_quartz" if a <= 1 else "polished_diorite" if a <= 3 else None


for x, z in zip(gx[kindof == 1].tolist(), gz[kindof == 1].tolist()): w.put(x, T(x, z), z, (allee(x, z) if abs(x) <= 4 and (150 <= z <= 262 or 304 <= z <= 334) else None) or dalle(x, z))
noise_g = noise(170, 9)
for x, z in zip(gx[kindof == 2].tolist(), gz[kindof == 2].tolist()):
    if abs(x) > 60 and T(x, z) in (WG, EG) and w.name(x, T(x, z), z): w.put(x, T(x, z), z, "moss_block" if noise_g[x + X, z] > .62 else "grass_block", **({} if noise_g[x + X, z] > .62 else {"snowy": "false"}))

flight(0, 194, 0, 11, L1, L2, False)
flight(0, 304, 0, 9, L2, L3, False)
flight(-65, 240, 1, 5, L2, WG, False); flight(68, 240, 1, 5, EG, L2, False)
flight(20, 358, 1, 5, L3, 76, False); flight(-18, 370, 3, 5, 76, LS, False)
for x in range(-7, 8): OPEN.add((x, 150))
PONT = [(x, z) for x in (-40, -62, -61) for z in range(338, 343)] + [(k * x, z) for k in (-1, 1) for x in (58, 59, 60) for z in range(238, 243)]; OPEN.update(PONT)
for z in range(355, 363): OPEN.update({(-19, z), (-20, z), (20, z), (19, z), (21, z)})
for z in range(366, 376): OPEN.update({(-19, z), (-18, z), (22, z), (21, z), (23, z)})
masonry(False)


def mur(cells, y, h=4):
    """Mur rouge coiffé de tuiles bleu-vert ; cells : [(x, z)], y : fonction du sol."""
    S_ = set(cells)
    for x, z in S_:
        b = y(x, z); w.fill(x, b, z, x, b + 1, z, "stone_bricks"); w.fill(x, b + 2, z, x, b + h, z, WALL if rn(x + z, b) > .2 else "bricks")
        w.put(x, b + h, z, "smooth_quartz"); w.put(x, b + h + 1, z, "dark_prismarine"); w.put(x, b + h + 2, z, "waxed_oxidized_cut_copper_slab", **SL)
        for (a, c), f in zip(N4, ("west", "east", "north", "south")):
            if (x + a, z + c) not in S_ and w.get(x + a, b + h + 1, z + c) is None: w.put(x + a, b + h + 1, z + c, "waxed_oxidized_cut_copper_stairs", facing=f, half="bottom")


# ---- montée aux murs rouges : demi-marches entre deux murs qui ondulent
for x in range(-30, 31):
    for z in range(100, 151):
        d, h = VD[x + X, z], VH[x + X, z]
        if d <= 3.2:
            y2 = int(round(h * 2)); y = y2 // 2; w.fill(x, y + 1, z, x, y + 8, z, None); w.fill(x, max(Y0, y - 3), z, x, y, z, "stone_bricks")
            w.put(x, y, z, "polished_andesite" if d > 2.4 else "smooth_stone" if rn(x, z) > .4 else "stone_bricks" if rn(z, x) > .4 else "andesite")
            if y2 % 2: w.put(x, y + 1, z, "polished_andesite_slab" if d > 2.4 else "smooth_stone_slab", **SL)
mur([(x, z) for x in range(-30, 31) for z in range(113, 144) if 3.2 < VD[x + X, z] <= 4.4], lambda x, z: int(VH[x + X, z]), 4)

# ---- murs du palais, le long de la grande cour ; portes d'abord, puis murs jusqu'aux piliers
for k in (-1, 1):
    mur([(k * 57, z) for z in range(211, 301) if abs(z - 240) > 5], lambda x, z: L2 + 1, 5)
    s = Sub(k * 57, L2, 240, 1 if k > 0 else 3)
    for u in (-5, -4, 4, 5): s.box(u, 1, -1, u, 7, 1, "bricks" if abs(u) == 5 else RED, **({} if abs(u) == 5 else {"axis": "y"}))
    s.box(-5, 7, -1, 5, 7, 1, "warped_planks"); s.box(-3, 6, 0, 3, 6, 0, "mangrove_planks")
    W.roof(s, -7, -4, 7, 4, 8, 6, 2, lift=3, reach=4)
    mur([(k * 43, z) for z in range(154, 192)], lambda x, z: L1 + 1, 4)

# ---- lac Taiji : lit noir et lit blanc sous deux blocs d'eau, chaussée sur la courbe en S
def rive(x, z): return R + 1.6 * (noise_(x, z) - .5)
nr = noise(140, 6); noise_ = lambda x, z: nr[x + X, z - Z0]
for x in range(-R - 5, R + 6):
    for z in range(LAC - R - 5, LAC + R + 6):
        dz = z - LAC; d = math.hypot(x, dz)
        if d > R + 4: continue
        w.fill(x, 1, z, x, 12, z, None)
        s_ = (abs(math.hypot(x, dz + R / 2) - R / 2) if x >= 0 and dz <= 0 else abs(math.hypot(x, dz - R / 2) - R / 2) if x <= 0 and dz >= 0 else 99)
        ox, oz_ = (0, -R / 2) if dz < 0 else (0, R / 2); eye = math.hypot(x - ox, dz - oz_); noir = taiji(x, dz, R)
        pont = abs(dz - oz_) <= 1.2 and (0 < x < R / 2 if dz < 0 else -R / 2 < x < 0)
        if d > R:
            w.put(x, 0, z, "polished_blackstone_bricks" if noir and d < R + 1.3 else "smooth_quartz" if d < R + 1.3 else "gravel" if rn(x, z) > .5 else "moss_block")
        elif s_ <= 2.6:
            w.put(x, -1, z, "stone_bricks"); w.put(x, 0, z, "smooth_stone" if s_ < 1.6 else "polished_andesite")
            if s_ > 1.7 and d < R - 2 and not (pont or abs(abs(dz) - R / 2) < 1.6 and abs(x) > R / 2 - 4 and abs(x) < R / 2): w.put(x, 1, z, "polished_blackstone_brick_wall" if noir else "diorite_wall")
        elif eye <= 5.4: w.put(x, -1, z, "stone"); w.put(x, 0, z, ("smooth_quartz" if noir else "polished_blackstone") if eye > 4.4 else "quartz_bricks" if noir else "polished_blackstone_bricks")
        elif pont: w.put(x, -1, z, "stone_bricks"); w.put(x, 0, z, "polished_andesite")
        else: w.put(x, -2, z, "black_concrete" if noir else "white_concrete"); w.fill(x, -1, z, x, 0, z, "water", level="0")

# ---- route d'arrivée, puis place du Taiji
for x in range(-7, 8):
    for z in [*range(0, LAC - R), *range(LAC + R + 1, 109)]:
        if abs(x) <= 3.6 + 1.6 * noise_(x, z) and T(x, z) == 0 and VD[x + X, z] > 3.2: w.fill(x, 1, z, x, 9, z, None); w.put(x, 0, z, "smooth_stone" if rn(x, z) > .55 else "andesite" if rn(z, x) > .5 else "stone_bricks" if rn(x + z, z) > .3 else "gravel")
TC, TR = 240, 12
TRI = ("111", "011", "101", "001", "000", "100", "010", "110")
for x in range(-19, 20):
    for z in range(TC - 13, TC + 14):
        dz = z - TC; d = math.hypot(x, dz)
        if d > TR + .5: continue
        noir = taiji(x, dz, TR - 2); eye = min(math.hypot(x, dz + (TR - 2) / 2), math.hypot(x, dz - (TR - 2) / 2))
        w.put(x, L2, z, "gold_block" if TR - .6 < d else "polished_andesite" if d > TR - 1.6 else ("white_concrete" if noir else "black_concrete") if eye < 1.6 else "black_concrete" if noir else "white_concrete")
for i, tri in enumerate(TRI):                                             # huit bornes : un trigramme de trois traits chacune
    a = (i + .5) * math.pi / 4; x, z = round(15 * math.sin(a)), round(TC - 15 * math.cos(a))
    w.put(x, L2, z, "chiseled_quartz_block")
    for j, c in enumerate(tri): w.put(x, L2 + 1 + j, z, "smooth_quartz" if c == "1" else "polished_blackstone")
    w.put(x, L2 + 4, z, "sea_lantern"); w.put(x, L2 + 5, z, "dark_prismarine_slab", **SL)
