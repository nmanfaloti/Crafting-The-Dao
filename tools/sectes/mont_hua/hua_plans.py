# Les plans des bâtiments. Chaque plan : (x, niveau du sol, z, orientation).
MOD = "ctdmod:"
ETG = []
def halfs(*h): return sym(h)
def put_all(s, items):
    for u, y, v, n, *p in items: s.put(u, y, v, n, **(p[0] if p else {}))
F = lambda f: {"facing": f}
def lampe(s, u, y, v): s.put(u, y, v, "chain", axis="y", waterlogged="false"); s.put(u, y - 1, v, MOD + "palace_lantern", facing="south")
def lit(s, u, y, v, f="south", c="red"):
    du, dv = {"south": (0, 1), "north": (0, -1), "east": (1, 0), "west": (-1, 0)}[f]
    s.put(u, y, v, c + "_bed", facing=f, part="foot", occupied="false"); s.put(u + du, y, v + dv, c + "_bed", facing=f, part="head", occupied="false")


def spirale(s, u, v, y, f):
    """Escalier tournant de 3 x 3 autour d'un poteau, du plancher y au plancher f."""
    ring = [(1, 1), (1, 0), (1, -1), (0, -1), (-1, -1), (-1, 0), (-1, 1), (0, 1)]; n = f - y + 1
    s.box(u - 1, y, v - 1, u + 1, f + 3, v + 1, None); s.box(u, y, v, u, f, v, RED, axis="y"); s.put(u, f + 1, v, "mangrove_fence")
    for i in range(n):
        a, b = ring[i % 8]; p = ring[(i - 1) % 8]; d = (a - p[0], b - p[1]); face = {(0, -1): "north", (0, 1): "south", (1, 0): "east", (-1, 0): "west"}[d]
        s.put(u + a, y + i, v + b, "dark_oak_stairs", facing=face, half="bottom")
        if i < n - 5 and i >= n - 8: s.put(u + a, f, v + b, "dark_oak_planks")
    a, b = ring[n % 8]; s.put(u + a, f + 1, v + b, "mangrove_fence") if n > 0 and s.get(u + a, f, v + b) is None else None


def etages(ox, oy, oz, turn, niv, porch=2, over=2, nbase=1, rise=11, gable=4, lift=3, stair=2, esc=True, skirt=5):
    """Bâtiment à plusieurs étages : un toit de tuiles entre chaque étage, un escalier tournant au fond."""
    s = Sub(ox, oy, oz, turn); cu, depth, h = niv[0]; v0, v1 = -depth // 2, depth - depth // 2; y = base(s, cu[0] - 2, v0 - porch - 2, cu[-1] + 2, v1 + 2, 1, nbase, stair); ys = []
    s.box(cu[0], y - 1, v0, cu[-1], y - 1, v1, "dark_oak_planks"); sp = []
    for i, (cu, depth, h) in enumerate(niv):
        u0, u1, v0, v1 = cu[0], cu[-1], -depth // 2, depth - depth // 2; walls(s, cu, v0, v1, y, h, door=i == 0); f = v0; ys.append(y)
        if i and True:
            c = [q for q in cu if q > 0][0]
        if i == 0 and porch:
            f = v0 - porch
            for u in cu: s.put(u, y, f, "chiseled_stone_bricks"); s.box(u, y + 1, f, u, y + h - 1, f, RED, axis="y")
        s.box(u0, y + h, f, u1, y + h, v1, "dark_oak_planks")
        for u in range(u0 + 2, u1, 5): s.put(u, y + 3, (v0 + v1) // 2, "light", level="13", waterlogged="false")
        lampe(s, 0, y + h - 1, (v0 + v1) // 2 - 1)
        k = brackets(s, u0, f, u1, v1, y + h, 1)
        if i == len(niv) - 1: top = roof(s, u0 - over, f - over, u1 + over, v1 + over, y + h + k, rise, gable, lift=lift); break
        nu, nd, nh = niv[i + 1]; a, b, c, d = nu[0], -nd // 2, nu[-1], nd - nd // 2; z = y + h + k
        s.box(u0 + 1, y + h + 1, f + 1, u1 - 1, z - 1, v1 - 1, None)
        roof(s, u0 - over, f - over, u1 + over, v1 + over, z, skirt, hole=(a, b, c, d), lift=lift, reach=6); F_ = z + 2
        s.box(a, z, b, c, F_ - 1, d, WALL); s.box(a + 1, z, b + 1, c - 1, F_ - 1, d - 1, None); s.box(a, F_, b, c, F_, d, "dark_oak_planks")
        for u in nu: s.box(u, z, b, u, F_, b, RED, axis="y"); s.box(u, z, d, u, F_, d, RED, axis="y")
        sp.append((nu[0] + 2 if i % 2 == 0 else nu[-1] - 2, d - 2, y, F_)); y = F_ + 1
    for u, v, y0, f in sp if esc else ():
        s.box(u - 2, y0 + 5, v - 1, u + 2, f - 1, v + 1, "mangrove_planks") if 0 else None
        spirale(s, u, v, y0, f)
    ETG.append((ox, oz, [oy + q for q in ys])); return s, ys, top


# ---------------------------------------------------------------- constructions pauvres de la première étape
def chaume(s, u0, v0, u1, v1, y, a="spruce", b="dark_oak"):
    """Toit à deux pentes en planches et mousse, faîtage dans la longueur."""
    n = (v1 - v0) // 2
    for u in range(u0, u1 + 1):
        for i in range(n + 1):
            for v, f in ((v0 + i, "south"), (v1 - i, "north")):
                q = rn(u * 3 + v, y + i * 5); m = b if u in (u0, u1) or q < .22 else a
                if v0 + i == v1 - i or i == n and (v1 - v0) % 2: s.put(u, y + i, v, b + "_slab", **SL) if v0 + i == v1 - i else s.put(u, y + i, v, b + "_stairs", facing=f, half="bottom")
                else: s.put(u, y + i, v, m + "_stairs", facing=f, half="bottom")
                if u in (u0 + 1, u1 - 1):
                    for vv in range(v0 + i + 1, v1 - i): s.put(u, y + i, vv, a + "_planks")
            if i and rn(u + 9, i * 7) < .12: s.put(u, y + i, v0 + i - 1, "moss_carpet") if 0 else None


def cabane(ox, oy, oz, turn, hu, hv, h=3, mur="mud_bricks", ouvert=False):
    s = Sub(ox, oy, oz, turn); s.box(-hu, 0, -hv, hu, 0, hv, "spruce_planks"); s.box(-hu, 1, -hv, hu, h, hv, None)
    for u in range(-hu, hu + 1):
        for v in range(-hv, hv + 1):
            if max(abs(u) - hu, abs(v) - hv): continue
            for y in range(1, h + 1):
                if abs(u) == hu and abs(v) == hv or abs(v) == hv and hu > 3 and u % 4 == 0 and u: s.put(u, y, v, "spruce_log", axis="y")
                elif not ouvert: s.put(u, y, v, "cobblestone" if y == 1 and rn(u, v) > .5 else mur if rn(u * 5 + y, v) > .25 else "packed_mud")
    s.box(-hu, h + 1, -hv, hu, h + 1, -hv, "stripped_spruce_log", axis="x"); s.box(-hu, h + 1, hv, hu, h + 1, hv, "stripped_spruce_log", axis="x")
    for v in range(-hv + 1, hv):
        for u in (-hu, hu): s.put(u, h + 1, v, "stripped_spruce_log", axis="z")
    if ouvert: s.box(0, h + 1, -hv, 0, h + 1, hv, "stripped_spruce_log", axis="z")
    if not ouvert:
        s.box(0, 1, -hv, 0, 2, -hv, None)
        if hu >= 3:
            for k in (-1, 1): s.put(k * 2, 2, -hv, "spruce_fence")
        for u in (-hu, hu): s.put(u, 2, 0, "spruce_fence")
    chaume(s, -hu - 1, -hv - 1, hu + 1, hv + 1, h + 1 if not ouvert else h + 1); s.put(0, h, 0, "lantern", hanging="false", waterlogged="false") if 0 else None
    return s


def feu(x, y, z, lit_="true"):
    w.put(x, y + 1, z, "campfire", facing="north", lit=lit_, signal_fire="false", waterlogged="false")
    for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        if w.get(x + a, y + 1, z + b) is None: w.put(x + a, y + 1, z + b, "stripped_spruce_log", axis="z" if a else "x")


def mannequin(s, u, v): s.put(u, 1, v, "spruce_fence"); s.put(u, 2, v, "hay_block", axis="y"); s.put(u, 3, v, "carved_pumpkin", facing="north")
def ruine(cx, y, cz, hu, hv, seed):
    """Socle d'un ancien bâtiment : pierre moussue, colonnes brisées, tuiles tombées."""
    q = random.Random(seed)
    for a in range(-hu, hu + 1):
        for b in range(-hv, hv + 1):
            x, z = cx + a, cz + b; rim = abs(a) == hu or abs(b) == hv
            if T(x, z) != y or w.get(x, y + 1, z): continue
            if rim and q.random() < .62: w.put(x, y + 1, z, q.choice(["mossy_stone_bricks", "cracked_stone_bricks", "mossy_stone_brick_slab", "mossy_stone_brick_slab", "stone_brick_slab"]), **({}))
            elif not rim and q.random() < .34: w.put(x, y, z, q.choice(["mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks", "mossy_cobblestone"]))
            elif not rim and q.random() < .05: w.put(x, y + 1, z, q.choice(["deepslate_tile_slab", "cobbled_deepslate_slab", "deepslate_tile_slab"]), **SL)
            n = w.name(x, y + 1, z)
            if n and n.endswith("_slab"): w.put(x, y + 1, z, n, **SL)
    for a in (-hu + 1, 0, hu - 1):
        for b in (-hv + 1, hv - 1):
            h = q.choice([0, 0, 1, 2, 3, 5]) if hu > 4 else q.choice([0, 0, 1, 2])
            if T(cx + a, cz + b) == y and h: w.put(cx + a, y + 1, cz + b, "mossy_stone_bricks"); w.fill(cx + a, y + 2, cz + b, cx + a, y + 1 + h, cz + b, q.choice(["mangrove_log", "stripped_mangrove_log"]), axis="y")
    if hu > 4:
        b = q.randint(-2, 2)
        for a in range(-3, 3):
            if T(cx + a, cz + b) == y and w.get(cx + a, y + 1, cz + b) is None: w.put(cx + a, y + 1, cz + b, "stripped_mangrove_log", axis="x")


def vieillir(x0, x1, z0, z1, y0, y1):
    """Vieux bâtiment réparé avec ce qu'on trouve : tuiles dépareillées, murs de terre, mousse."""
    M = {"deepslate_tile_slab": ("cobbled_deepslate_slab", .3), "deepslate_brick_slab": ("spruce_slab", .2), "deepslate_tile_stairs": ("spruce_stairs", .22), "deepslate_brick_stairs": ("cobbled_deepslate_stairs", .35), "deepslate_tiles": ("spruce_planks", .2), "calcite": ("packed_mud", .3), "stone_bricks": ("mossy_stone_bricks", .5), "polished_andesite": ("cracked_stone_bricks", .4),
         "stone_brick_slab": ("mossy_stone_brick_slab", .45), "stone_brick_stairs": ("mossy_stone_brick_stairs", .5), "polished_andesite_stairs": ("mossy_stone_brick_stairs", .5), "mangrove_planks": ("spruce_planks", .25), "dark_oak_fence": ("spruce_fence", .3)}
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(y0, y1 + 1):
                b = w.get(x, y, z)
                if b and b[0] in M and rn(x // 2 * 3 + y, z // 2 * 5 + y) < M[b[0]][1] + .1: w.put(x, y, z, M[b[0]][0], **dict(b[1]))


# ---------------------------------------------------------------- étape 1
def portail_1(x, y, z, t):
    s = Sub(x, y, z, t)
    for k in (-1, 1): s.put(k * 4, 1, 0, "mossy_stone_bricks"); s.box(k * 4, 2, 0, k * 4, 6, 0, "spruce_log", axis="y"); s.put(k * 5, 1, 0, "mossy_cobblestone_slab", **SL)
    s.box(-5, 7, 0, 5, 7, 0, "stripped_spruce_log", axis="x"); s.box(-1, 5, 0, 1, 5, 0, "dark_oak_planks"); s.put(-1, 6, 0, "chain", axis="y", waterlogged="false"); s.put(1, 6, 0, "chain", axis="y", waterlogged="false")
    for u in (-3, 3): s.put(u, 6, 0, "lantern", hanging="true", waterlogged="false")
def place_1(x, y, z, t):
    pave([(x + a, z + b) for a in range(-10, 11) for b in range(-10, 11) if a * a + b * b < 92 + 26 * (rn(a, b) - .5)], "battue"); feu(x, y, z)
    s = Sub(x, y, z); s.box(-9, 1, -4, -9, 5, -4, "spruce_log", axis="y"); s.put(-9, 6, -4, "spruce_fence"); s.put(-8, 5, -4, "pink_wool"); s.put(-8, 4, -4, "pink_wool"); s.put(-7, 5, -4, "pink_wool")
    for u, v, n in ((8, 5, "barrel"), (9, 5, "barrel"), (8, 6, "hay_block")): s.put(u, 1, v, n, **({"facing": "up", "open": "false"} if n == "barrel" else {"axis": "y"}))
def hall_1(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 9, 5, 2, 1, 13, 4, over=3, nbase=1, lift=3, stair=2, lamps=False); vieillir(x - 12, x + 12, z - 12, z + 12, y + 1, y + 24)
    lampe(s, 0, f + 4, 0); put_all(s, [(0, f, 3, MOD + "tea_table", F("north")), (0, f, 1, MOD + "meditation_cushion", F("south")), (-4, f, 3, MOD + "scroll_rack", F("north")), (4, f, 3, "barrel", dict(facing="up", open="false")), (5, f, 0, "chest", dict(facing="west", type="single", waterlogged="false"))])
    lit(s, -5, f, 0)
def huttes(x, y, z, t):
    s = Sub(x, y, z, t)
    for u, v, k in ((-4, 2, 0), (4, 3, 0)):
        a, b = s.xz(u, v); q = cabane(x + a, y, z + b, t, 2, 2, 3); lit(q, -1, 1, 0); q.put(1, 1, 1, "barrel", facing="up", open="false"); q.put(1, 2, 1, "lantern", hanging="false", waterlogged="false")
    a, b = s.xz(0, -4); feu(x + a, y, z + b); s.box(6, 1, -5, 7, 1, -4, "spruce_log", axis="x"); s.put(6, 2, -5, "spruce_log", axis="x")
def puits_1(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-2, 3):
        for v in range(-2, 3): s.put(u, 0, v, old_brick(u, y, v))
    for u in range(-1, 2):
        for v in range(-1, 2):
            if u or v: s.put(u, 1, v, "mossy_cobblestone" if (u + v) % 2 else "cobblestone"); s.box(u, -3, v, u, 0, v, "cobblestone")
    s.put(0, 1, 0, None); s.put(0, 0, 0, None); s.box(0, -2, 0, 0, -1, 0, "water", level="0"); s.put(0, -3, 0, "stone")
    for k in (-1, 1): s.box(k, 2, 0, k, 3, 0, "spruce_fence")
    s.box(-1, 4, 0, 1, 4, 0, "stripped_spruce_log", axis="x"); s.put(0, 3, 0, "chain", axis="y", waterlogged="false"); s.put(2, 1, 0, "water_cauldron", level="3")
def terrain_1(x, y, z, t):
    pave([(x + a, z + b) for a in range(-8, 9) for b in range(-8, 9) if abs(a) + abs(b) < 15 and not (max(abs(a), abs(b)) == 8 and rn(a, b) < .4)], "battue"); s = Sub(x, y, z, t)
    for u in (-5, 0, 5): mannequin(s, u, 5)
    s.box(-7, 1, 1, -7, 2, 1, "spruce_fence"); s.box(-7, 1, 4, -7, 2, 4, "spruce_fence"); s.box(-7, 2, 2, -7, 2, 3, "spruce_fence"); s.put(7, 1, 3, MOD + "sword_rack", facing="west"); s.box(6, 1, -5, 7, 1, -5, "hay_block", axis="x")


# ---------------------------------------------------------------- étape 2
def maison(x, y, z, t, c="red"):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 8, 5, 2, 1, 11, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); lampe(s, 0, f + 4, 0)
    for u in (-4, -2, 2, 4): lit(s, u, f, 2, "south", c)
    put_all(s, [(0, f, 3, "barrel", dict(facing="up", open="false")), (-4, f, -2, MOD + "tea_table", F("east")), (4, f, -2, "chest", dict(facing="west", type="single", waterlogged="false"))])
def cuisine_1(x, y, z, t):
    s = cabane(x, y, z, t, 5, 3, 3, ouvert=True)
    for u in (-2, 0): s.put(u, 1, 2, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"); s.put(u, 2, 2, "cauldron") if 0 else None
    s.box(-3, 1, 3, 1, 2, 3, "bricks"); s.put(2, 1, 2, "water_cauldron", level="3"); s.put(4, 1, 2, "smoker", facing="west", lit="false"); s.box(3, 1, -1, 3, 1, -1, "barrel", facing="up", open="false")
    for u in (-3, 0): s.put(u, 1, -1, "spruce_slab", type="top", waterlogged="false"); s.put(u, 1, 0, "spruce_stairs", facing="south", half="bottom"); s.put(u, 1, -2, "spruce_stairs", facing="north", half="bottom")
    s.put(-4, 1, 2, "hay_block", axis="y"); s.put(0, 3, 0, "lantern", hanging="true", waterlogged="false")
def entrepot_1(x, y, z, t):
    s = cabane(x, y, z, t, 4, 3, 4, "spruce_planks")
    for u, v, h in ((-3, 2, 3), (-2, 2, 2), (-1, 2, 1), (3, 2, 2), (2, 2, 1), (3, 1, 1), (-3, 1, 1)):
        for c in range(h): s.put(u, 1 + c, v, "barrel", facing="north", open="false")
    s.put(3, 1, -1, "chest", facing="west", type="single", waterlogged="false"); s.put(-3, 1, -1, "chest", facing="east", type="single", waterlogged="false"); s.box(6, 1, 0, 6, 1, 2, "spruce_log", axis="z"); s.put(6, 2, 1, "spruce_log", axis="z")
def pavillon(x, y, z, t):
    s = Sub(x, y, z, t); yy = base(s, -4, -4, 4, 4, 1, 1, 1); s.box(-3, yy - 1, -3, 3, yy - 1, 3, "dark_oak_planks")
    for u in (-3, 3):
        for v in (-3, 3): s.box(u, yy, v, u, yy + 4, v, RED, axis="y")
    for q in range(-2, 3):
        for u, v in ((q, 3), (-3, q), (3, q)): s.put(u, yy, v, "mangrove_fence")
    k = brackets(s, -3, -3, 3, 3, yy + 5, 1); s.box(-2, yy + 5, -2, 2, yy + 5, 2, "dark_oak_planks"); tp = roof(s, -5, -5, 5, 5, yy + 5 + k, 9, lift=3, reach=5, start=.8); spire(s, max(tp.values()) + 1, False)
    lampe(s, 0, yy + 4, 0); put_all(s, [(0, yy, 1, MOD + "meditation_cushion", F("north")), (0, yy, -1, MOD + "incense_burner", F("north")), (-2, yy, 1, MOD + "meditation_cushion", F("north")), (2, yy, 1, MOD + "meditation_cushion", F("north"))])
def forge_1(x, y, z, t):
    s = cabane(x, y, z, t, 5, 4, 4, ouvert=True); s.box(-5, 0, -4, 5, 0, 4, "cobblestone")
    s.box(-3, 1, 3, 3, 3, 4, "stone_bricks"); s.box(0, 1, 3, 0, 1, 3, None); s.put(0, 1, 3, MOD + "forge_hearth", facing="north"); s.box(0, 4, 4, 0, 11, 4, "bricks"); s.box(-1, 4, 4, 1, 5, 4, "bricks"); s.put(0, 12, 4, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    put_all(s, [(0, 1, 0, MOD + "spirit_anvil", F("north")), (-3, 1, 0, MOD + "quenching_trough", F("east")), (4, 1, 1, MOD + "smith_rack", F("west")), (4, 1, -2, "barrel", dict(facing="up", open="false")), (-4, 1, 2, "coal_block"), (-4, 1, 3, "coal_block"), (-4, 2, 3, "coal_block")])
def missions(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 8, 5, 3, 1, 12, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); lampe(s, 0, f + 4, 0); plaque(s, 0, f + 4, -8, 2) if 0 else None
    s.box(-3, f, 1, 3, f, 1, "dark_oak_planks"); s.put(-3, f, 1, None); s.box(-3, f + 1, 3, 3, f + 2, 3, "spruce_planks")
    for u in (-3, -1, 1, 3): s.put(u, f + 2, 2, MOD + "ink_scroll", facing="north")
    put_all(s, [(4, f, -2, MOD + "tea_table", F("west")), (-4, f, 2, MOD + "scroll_rack", F("east")), (0, f, 2, "lectern", dict(facing="south", has_book="false", powered="false"))])


# ---------------------------------------------------------------- étape 3
def portail_2(x, y, z, t):
    s = Sub(x, y, z, t)
    for k in (-1, 1): s.box(k * 5 - 1, 1, -1, k * 5 + 1, 2, 1, "stone_bricks"); s.box(k * 5, 3, 0, k * 5, 9, 0, RED, axis="y"); s.put(k * 5, 3, 0, "chiseled_stone_bricks")
    s.box(-6, 8, 0, 6, 8, 0, "dark_oak_planks"); s.box(-4, 7, 0, 4, 7, 0, "mangrove_slab", **ST); k = brackets(s, -5, -1, 5, 1, 9, 1); s.box(-5, 9, 0, 5, 10, 0, "mangrove_planks"); roof(s, -8, -4, 8, 4, 9 + k, 9, 3, lift=3); plaque(s, 0, 9, -2, 3)
    for u in (-3, 3): lampe(s, u, 6, 0)
def grille(x, y, z, hx, hz):
    """Grande dalle de combat claire, quadrillée, avec bordure et mâts, comme dans le manhwa."""
    s = Sub(x, y, z)
    for u in range(-hx, hx + 1):
        for v in range(-hz, hz + 1):
            a, b = hx - abs(u), hz - abs(v); m = min(a, b)
            if m == 0: s.put(u, 1, v, "polished_andesite_slab", **SL) if 0 else s.put(u, 1, v, "polished_andesite_stairs", facing=("east" if u < 0 else "west") if a < b else ("south" if v < 0 else "north"), half="bottom")
            else: s.put(u, 1, v, "polished_andesite" if m in (1, 3) else "smooth_stone" if m == 2 else "polished_andesite" if u % 3 == 0 or v % 3 == 0 else "polished_diorite")
def mat(x, y, z, h=9, k=1):
    w.put(x, y + 1, z, "chiseled_stone_bricks"); w.fill(x, y + 2, z, x, y + h, z, "stripped_mangrove_log", axis="y"); w.put(x, y + h + 1, z, "stone_brick_wall")
    for i in range(1, 4):
        for c in range(4 - i if i < 3 else 1): w.put(x + k * i, y + h - c, z, "red_wool" if i < 3 else "pink_wool")
def place_2(x, y, z, t):
    grille(x, y, z, 11, 11)
    for a in (-1, 1):
        for b in (-1, 1): mat(x + a * 13, y, z + b * 11, 10, a)
def hall_2(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(3, 7, 10), 11, 6, 3, 2, 17, 5, over=3, nbase=2, lift=4, stair=3); plaque(s, 0, f + 7, -10, 3); trone(s, f, 4)
def trone(s, f, v):
    s.box(-3, f, v - 1, 3, f, v, "polished_andesite"); s.put(0, f + 1, v, "dark_oak_stairs", facing="south", half="bottom"); s.box(-1, f + 1, v + 1, 1, f + 3, v + 1, "cherry_planks") if s.get(0, f + 1, v + 1) is None else None
    for k in (-1, 1): put_all(s, [(k * 2, f + 1, v, MOD + "floor_lamp", F("north")), (k * 5, f, v - 2, MOD + "tea_table", F("north")), (k * 5, f, v - 4, MOD + "meditation_cushion", F("south")), (k * 7, f, v, MOD + "sword_rack", F("north")), (k * 2, f, v - 4, MOD + "meditation_cushion", F("south"))])
    s.put(0, f, v - 3, MOD + "incense_burner", facing="north")
def maison_jardin(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(1, 3) if 0 else [-3, -1, 1, 3], 5, 4, 1, 1, 8, 3, over=2, nbase=1, lift=2, stair=1, lamps=False); lampe(s, 0, f + 3, 0); lit(s, 2, f, 0)
    put_all(s, [(-2, f, 1, MOD + "tea_table", F("east")), (-2, f, -1, MOD + "scroll_rack", F("east"))]); s.box(0, f, -3, 0, f + 1, -3, None)
def maitre_1(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 9, 5, 2, 1, 13, 4, over=3, nbase=1, lift=4, stair=2, lamps=False); lampe(s, 0, f + 4, 0); lit(s, 5, f, 1, "south", "pink")
    put_all(s, [(0, f, 2, MOD + "guqin_table", F("north")), (-5, f, 2, MOD + "scroll_rack", F("east")), (-5, f, 0, MOD + "scroll_rack", F("east")), (-3, f, 3, MOD + "penjing", F("north")), (3, f, 2, MOD + "folding_screen", F("north")), (2, f, -2, MOD + "tea_table", F("north"))])
def biblio_1(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 10, 6, 2, 1, 12, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); rayons(s, f, 4); lampe(s, 0, f + 5, 0)
def rayons(s, f, vb, h=4):
    for u in (-4, 4):
        for v in range(-2, vb): s.box(u, f, v, u, f + h - 1, v, "bookshelf") if v % 3 else s.put(u, f, v, MOD + "scroll_rack", facing="east" if u < 0 else "west")
    s.put(0, f, 1, "lectern", facing="north", has_book="false", powered="false"); s.put(2, f, -1, MOD + "tea_table", facing="north"); s.put(2, f, 0, MOD + "meditation_cushion", facing="north")
def alchimie_1(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 9, 6, 2, 1, 12, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); chaudron(s, f)
def chaudron(s, f, hl=5):
    s.box(-1, f - 1, -1, 1, f - 1, 1, "polished_deepslate"); s.put(0, f - 1, 0, "magma_block"); s.put(0, f, 0, MOD + "bronze_cauldron", formed="false")
    for u in (-4, 4): put_all(s, [(u, f, 2, MOD + "herb_rack", F("east" if u < 0 else "west")), (u, f, 0, MOD + "pill_shelf", F("east" if u < 0 else "west")), (u, f, -2, MOD + "herb_rack", F("east" if u < 0 else "west"))])
    s.put(-2, f, 3, "brewing_stand", has_bottle_0="true", has_bottle_1="false", has_bottle_2="true"); s.put(2, f, 3, "water_cauldron", level="3"); lampe(s, 0, f + hl, 0)
def jardin_1(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-6, 7):
        for v in range(-6, 7):
            a, b = abs(u), abs(v)
            if max(a, b) == 6:
                if not (b == 6 and a < 2 and v < 0): s.put(u, 1, v, "bamboo_fence" if (a + b) % 3 else "spruce_fence")
            elif a < 2 or b == 0: s.put(u, 0, v, "gravel")
            elif a == 4 and b in (2, 3, 4) and b == 3: s.put(u, 0, v, "water", level="0"); s.put(u, -1, v, "clay")
            else: s.put(u, 0, v, "farmland", moisture="7"); s.put(u, 1, v, *(("wheat",) if 0 else (random.Random(u // 3 * 9 + v // 3).choice(["carrots", "beetroots", "potatoes"]),)), age="3")
def formations(x, y, z, t):
    s = Sub(x, y, z, t); yy = base(s, -4, -4, 4, 4, 1, 1, 1); s.box(-3, yy - 1, -3, 3, yy - 1, 3, "polished_deepslate"); walls(s, [-4, -2, 2, 4], -4, 4, yy, 5); k = brackets(s, -4, -4, 4, 4, yy + 5, 1); s.box(-3, yy + 5, -3, 3, yy + 5, 3, "dark_oak_planks"); tp = roof(s, -6, -6, 6, 6, yy + 5 + k, 10, lift=3, reach=5, start=.8); spire(s, max(tp.values()) + 1, False)
    for u in range(-2, 3):
        for v in range(-2, 3):
            if 4 <= u * u + v * v <= 5: s.put(u, yy - 1, v, "calcite")
    s.put(0, yy - 1, 0, "lodestone"); s.put(0, yy, 2, MOD + "formation_table", facing="north"); lampe(s, 0, yy + 4, 0); s.put(3, yy, 3, MOD + "scroll_rack", facing="north")
def marche_1(x, y, z, t):
    s = Sub(x, y, z, t)
    for u, c in ((-5, "red"), (0, "white"), (5, "pink")):
        for a in (-2, 2) if u != 0 else (-1, 1):
            for v in (0, 3): s.box(u + a, 1, v, u + a, 3 if v else 2, v, "spruce_fence")
        w2 = 2 if u else 1
        for a in range(-w2, w2 + 1):
            for v, h in ((-1, 3), (0, 3), (1, 4), (2, 4), (3, 4)): s.put(u + a, h, v, (c if a % 2 == 0 else "white" if c != "white" else "light_gray") + "_wool") if v != 0 or True else None
            s.put(u + a, 1, 0, "barrel" if a % 2 else "spruce_planks", **({"facing": "up", "open": "false"} if a % 2 else {})); s.put(u + a, 1, 3, "barrel", facing="north", open="false") if a == 0 else None
def tour_1(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in (-2, 2):
        for v in (-2, 2): s.box(u, 1, v, u, 13, v, "spruce_log", axis="y"); s.put(u, 1, v, "cobblestone")
    for h in (4, 8):
        for q in (-1, 0, 1):
            for u, v in ((q, -2), (q, 2), (-2, q), (2, q)): s.put(u, h, v, "stripped_spruce_log", axis="x" if abs(v) == 2 else "z")
    s.box(-3, 9, -3, 3, 9, 3, "spruce_planks")
    for q in range(-3, 4):
        for u, v in ((q, -3), (q, 3), (-3, q), (3, q)): s.put(u, 10, v, "spruce_fence")
    s.box(0, 1, 1, 0, 9, 1, "ladder", facing="north", waterlogged="false"); s.box(0, 1, 2, 0, 9, 2, "spruce_planks"); s.put(0, 9, 0, None) if 0 else None
    chaume(s, -3, -3, 3, 3, 14); s.put(0, 14, 0, "lantern", hanging="true", waterlogged="false") if 0 else None; s.put(-1, 10, -1, "bell", facing="north", attachment="floor", powered="false")
def puits_2(x, y, z, t):
    puits_1(x, y, z, t); s = Sub(x, y, z, t); s.box(-2, 0, -2, 2, 0, 2, "polished_andesite"); s.box(0, 0, 0, 0, 0, 0, None)
    for u in (-1, 0, 1):
        for v in (-1, 0, 1):
            if u or v: s.put(u, 1, v, "stone_bricks"); 
    s.box(-1, 2, -1, 1, 4, 1, None)
    for u in (-2, 2):
        for v in (-2, 2): s.box(u, 1, v, u, 4, v, RED, axis="y")
    s.put(2, 1, 0, None); k = brackets(s, -2, -2, 2, 2, 5, 1); s.box(-1, 5, -1, 1, 5, 1, "dark_oak_planks"); tp = roof(s, -4, -4, 4, 4, 5 + k, 7, lift=2, reach=4, start=.8); s.box(0, 3, 0, 0, 4, 0, "chain", axis="y", waterlogged="false")
def terrain_2(x, y, z, t):
    grille(x, y, z, 7, 7); s = Sub(x, y, z, t); s0 = Sub(x, y + 1, z, t)
    for u in (-4, 0, 4): mannequin(s0, u, 4)
    for k in (-1, 1): s0.put(k * 5, 1, 0, MOD + "sword_rack", facing="east" if k < 0 else "west")


# ---------------------------------------------------------------- étape 4
def portail_3(x, y, z, t):
    s = Sub(x, y, z, t); cols = (-10, -5, 5, 10)
    for u in cols: s.box(u - 1, 1, -1, u + 1, 2, 1, "stone_bricks"); s.put(u, 3, 0, "chiseled_stone_bricks"); s.box(u, 4, 0, u, 12 if abs(u) == 5 else 8, 0, RED, axis="y")
    for a, b in ((-10, -5), (5, 10)):
        s.box(a, 8, 0, b, 8, 0, "dark_oak_planks"); k = brackets(s, a, -1, b, 1, 9, 1); s.box(a, 9, 0, b, 10, 0, "mangrove_planks"); roof(s, a - 3, -4, b + 3, 4, 9 + k, 8, 3, lift=2, flare=False)
        lampe(s, (a + b) // 2, 7, 0)
    s.box(-5, 11, 0, 5, 12, 0, "dark_oak_planks"); s.box(-4, 10, 0, 4, 10, 0, "mangrove_slab", **ST); k = brackets(s, -6, -1, 6, 1, 13, 2); s.box(-6, 13, 0, 6, 15, 0, "mangrove_planks"); roof(s, -10, -5, 10, 5, 13 + k, 11, 4, lift=4); plaque(s, 0, 13, -3, 4)
    for u in (-3, 3): lampe(s, u, 9, 0)
    for k in (-1, 1): lion(x + k * 5, y, z - 5, 0)
def hall_3(x, y, z, t):
    s, ys, top = etages(x, y, z, t, [(halfs(3, 8, 12), 15, 7), (halfs(3, 9), 9, 5)], porch=3, over=4, nbase=2, rise=17, gable=5, lift=4, stair=3, skirt=7); f = ys[0]; plaque(s, 0, f + 8, -13, 4); trone(s, f, 5)
    for u in (-10, 10): s.box(u, f + 1, -6, u, f + 4, -6, None) if 0 else None
    for u in (-8, -4, 4, 8): s.box(u, f, 1, u, f + 6, 1, RED, axis="y") if abs(u) == 8 else None
    put_all(s, [(5, ys[1], 0, MOD + "guqin_table", F("north")), (0, ys[1], 2, MOD + "tea_table", F("north")), (0, ys[1], 0, MOD + "meditation_cushion", F("south"))])
def dortoir_3(x, y, z, t):
    s, ys, top = etages(x, y, z, t, [(halfs(2, 5), 8, 5), (halfs(2, 5), 6, 4)], porch=2, over=2, rise=10, gable=3, lift=3)
    for f, us in ((ys[0], (2, 4)), (ys[1], (0, 2, 4))):
        for u in us: lit(s, u, f, 1, "south", "white" if u == 2 else "red")
    s.put(4, ys[0], -2, MOD + "tea_table", facing="west"); s.put(4, ys[1], -1, "chest", facing="west", type="single", waterlogged="false")
def cuisine_2(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 9, 5, 3, 1, 12, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); lampe(s, 0, f + 4, 0)
    for u in (-4, -3): s.put(u, f, 3, "smoker" if u == -4 else "furnace", facing="north", lit="false")
    s.put(-2, f, 3, "water_cauldron", level="3"); s.box(3, f, 3, 4, f + 1, 3, "barrel", facing="north", open="false")
    for v in (-2, 1):
        for u in (-3, 3): s.put(u, f, v, "dark_oak_slab", **ST); s.put(u, f, v + 1, "dark_oak_stairs", facing="south", half="bottom") if s.get(u, f, v + 1) is None else None; s.put(u, f, v - 1, "dark_oak_stairs", facing="north", half="bottom")
def entrepot_2(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 8, 5, 0, 1, 11, 3, over=2, nbase=1, lift=2, stair=2, lamps=False); lampe(s, 0, f + 4, 0)
    for u in (-4, -3, 3, 4):
        for v in (0, 2, 3): s.box(u, f, v, u, f + (2 if v == 3 else 1), v, "barrel", facing="north", open="false")
    s.put(0, f, 3, "chest", facing="north", type="single", waterlogged="false")
def meditation_2(x, y, z, t):
    s = Sub(x, y, z, t); yy = base(s, -5, -5, 5, 5, 1, 2, 1); s.box(-4, yy - 1, -4, 4, yy - 1, 4, "dark_oak_planks"); walls(s, [-4, -2, 2, 4], -4, 4, yy, 5); k = brackets(s, -4, -4, 4, 4, yy + 5, 1); s.box(-3, yy + 5, -3, 3, yy + 5, 3, "dark_oak_planks")
    tp = roof(s, -7, -7, 7, 7, yy + 5 + k, 13, lift=4, reach=6, start=.8); spire(s, max(tp.values()) + 1); lampe(s, 0, yy + 4, 0)
    for u, v in ((-2, 0), (2, 0), (-2, 2), (2, 2), (0, 2)): s.put(u, yy, v, MOD + "meditation_cushion", facing="north")
    s.put(0, yy, -1, MOD + "incense_burner", facing="north")
def forge_2(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 10, 6, 2, 1, 13, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); s.box(-5, f - 1, -4, 5, f - 1, 4, "polished_deepslate")
    s.box(-3, f, 3, 3, f + 4, 4, "bricks"); s.box(-1, f, 3, 1, f + 1, 3, None); s.put(0, f, 3, MOD + "forge_hearth", facing="north"); s.box(-1, f + 5, 3, 1, f + 14, 4, "bricks"); s.box(0, f + 15, 3, 0, f + 15, 3, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    put_all(s, [(0, f, 0, MOD + "spirit_anvil", F("north")), (-3, f, 0, MOD + "quenching_trough", F("east")), (5, f, 1, MOD + "smith_rack", F("west")), (5, f, -2, MOD + "smith_rack", F("west")), (-5, f, 2, "coal_block"), (-5, f, 1, "barrel", dict(facing="up", open="false"))]); lampe(s, 3, f + 5, -1)
def biblio_2(x, y, z, t):
    s, ys, top = etages(x, y, z, t, [(halfs(2, 5), 10, 6), (halfs(2, 5), 8, 5)], porch=2, over=2, rise=12, gable=3, lift=3); s.put(4, ys[0], 3, MOD + "scroll_rack", facing="west")
    for f in ys:
        for v in (-2, -1, 0, 1): s.box(4, f, v, 4, f + 3, v, "bookshelf")
        s.box(-1, f, 3, 3, f + 2, 3, "bookshelf"); s.put(1, f, 0, "lectern", facing="north", has_book="false", powered="false")
def alchimie_2(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 10, 7, 2, 2, 14, 4, over=2, nbase=2, lift=4, stair=2, lamps=False); chaudron(s, f, 6)
def tour_2(x, y, z, t):
    s = Sub(x, y, z, t); s.box(-3, 1, -3, 3, 10, 3, "stone_bricks"); s.box(-2, 1, -2, 2, 10, 2, None); s.box(0, 1, -3, 0, 3, -3, None); s.box(-3, 1, -3, -3, 10, -3, "polished_andesite")
    for a in (-3, 3):
        for b in (-3, 3): s.box(a, 1, b, a, 10, b, "polished_andesite")
    for h in (5, 8):
        for u, v in ((0, 3), (-3, 0), (3, 0), (0, -3)): s.box(u, h, v, u, h, v, "stone_brick_wall")
    s.box(-4, 11, -4, 4, 11, 4, "dark_oak_planks")
    for q in range(-4, 5):
        for u, v in ((q, -4), (q, 4), (-4, q), (4, q)): s.put(u, 12, v, "mangrove_fence")
    for u in (-3, 3):
        for v in (-3, 3): s.box(u, 12, v, u, 15, v, RED, axis="y")
    s.box(-2, 12, -2, 2, 15, 2, None); k = brackets(s, -3, -3, 3, 3, 16, 1); s.box(-2, 16, -2, 2, 16, 2, "dark_oak_planks"); tp = roof(s, -6, -6, 6, 6, 16 + k, 10, lift=3, reach=5, start=.8); spire(s, max(tp.values()) + 1, False); spirale(s, 0, 1, 1, 11); lampe(s, 0, 15, -1); s.put(-2, 12, -2, "bell", facing="north", attachment="floor", powered="false")
def arene(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-11, 12):
        for v in range(-11, 12):
            d = math.hypot(u, v)
            if d > 11.3: continue
            if d > 9.4:
                if abs(u) < 2 or abs(v) < 2 and u > 0: s.put(u, 0, v, "polished_andesite"); continue
                s.put(u, 1, v, "stone_bricks"); s.put(u, 2, v, "polished_andesite_slab", **SL)
                if d > 10.4: s.put(u, 2, v, "polished_andesite"); s.put(u, 3, v, "stone_brick_wall")
            elif d > 8.2: s.put(u, 0, v, "polished_andesite")
            else: s.put(u, 0, v, "smooth_sandstone" if d > 7 else "chiseled_stone_bricks" if d < 1 else "polished_andesite" if 3.4 < d < 4.6 else "smooth_stone")
    for a in range(8):
        e = a * math.pi / 4 + math.pi / 8; u, v = round(10.6 * math.cos(e)), round(10.6 * math.sin(e)); s.box(u, 3, v, u, 8, v, RED, axis="y"); s.put(u, 9, v, "shroomlight"); s.put(u, 10, v, "stone_brick_slab", **SL)
def ancetres(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 9, 6, 2, 2, 14, 4, over=3, nbase=2, lift=4, stair=2, lamps=False); lampe(s, 0, f + 5, -1); s.box(-4, f, 3, 4, f, 3, "dark_oak_planks"); s.box(-3, f + 1, 3, 3, f + 1, 3, None)
    for u in range(-4, 5, 2): s.put(u, f + 1, 3, MOD + "ancestor_tablet", facing="north")
    put_all(s, [(0, f, 1, MOD + "incense_burner", F("north")), (-2, f, -1, MOD + "prayer_cushion", F("south")), (2, f, -1, MOD + "prayer_cushion", F("south")), (0, f, -1, MOD + "prayer_cushion", F("south")), (-5, f, 3, MOD + "lotus_vase", F("north")), (5, f, 3, MOD + "lotus_vase", F("north"))])
def bains(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 5), 8, 5, 1, 1, 10, 3, over=2, nbase=2, lift=2, stair=2, lamps=False); lampe(s, 0, f + 4, 0)
    s.box(-3, f - 2, 0, 3, f - 2, 3, "smooth_quartz"); s.box(-3, f - 1, 0, 3, f - 1, 3, "polished_diorite"); s.box(-2, f - 1, 1, 2, f - 1, 2, "water", level="0"); s.box(-2, f - 2, 1, 2, f - 2, 2, "smooth_quartz"); s.put(-4, f, 3, MOD + "folding_screen", facing="north"); s.put(4, f, 3, MOD + "folding_screen", facing="north")
def caserne(x, y, z, t):
    s, f, top = hall(x, y, z, t, halfs(2, 6), 8, 5, 2, 1, 11, 4, over=2, nbase=1, lift=3, stair=2, lamps=False); lampe(s, 0, f + 4, 0)
    for u in (-5, -3, 3, 5): lit(s, u, f, 2, "south", "gray")
    for k in (-1, 1): s.put(k * 5, f, -1, MOD + "sword_rack", facing="east" if k < 0 else "west")
    s.put(0, f, 3, MOD + "war_drum", facing="north")
def ecurie(x, y, z, t):
    s = cabane(x, y, z, t, 7, 4, 4, ouvert=True); s.box(-7, 0, -4, 7, 0, 4, "coarse_dirt"); s.box(-7, 1, 4, 7, 4, 4, "spruce_planks")
    for u in (-7, -3, 1, 5): 
        s.box(u, 1, 0, u, 2, 3, "spruce_fence")
    for u in range(-6, 7):
        if s.get(u, 1, 0) is None: s.put(u, 1, 0, "spruce_fence_gate" if u in (-5, -1, 3) else "spruce_fence", **({"facing": "north", "open": "false", "powered": "false", "in_wall": "false"} if u in (-5, -1, 3) else {}))
    for u in (-6, -2, 2): s.put(u, 1, 3, "hay_block", axis="y")
    s.put(6, 1, 2, "water_cauldron", level="3"); s.put(6, 1, 3, "barrel", facing="up", open="false")
def prison(x, y, z, t):
    s = Sub(x, y, z, t); s.box(-4, 1, -4, 4, 5, 4, "stone_bricks"); s.box(-3, 1, -3, 3, 4, 3, None); s.box(0, 1, -4, 0, 2, -4, None); s.box(-3, 1, 0, 3, 4, 0, "iron_bars"); s.box(0, 1, 1, 0, 4, 3, "stone_bricks")
    for u in (-2, 2): s.box(u, 1, 0, u, 2, 0, None); s.put(u, 1, 0, "iron_bars"); s.put(u, 2, 0, "iron_bars"); s.put(u, 1, 3, "hay_block", axis="x"); s.put(u, 4, 4, "iron_bars")
    for a in (-4, 4):
        for b in (-4, 4): s.box(a, 1, b, a, 5, b, "polished_andesite")
    k = brackets(s, -4, -4, 4, 4, 6, 1); roof(s, -6, -6, 6, 6, 6 + k, 8, lift=2, reach=5); s.box(-3, 6, -3, 3, 6, 3, "dark_oak_planks"); s.put(0, 4, -2, "lantern", hanging="true", waterlogged="false"); s.put(3, 1, -2, "barrel", facing="up", open="false")
def pagode(x, y, z, t):
    n = [([-5, -2, 2, 5], 10, 5), ([-5, -2, 2, 5], 8, 4), ([-4, -2, 2, 4], 8, 4), ([-4, -2, 2, 4], 6, 4), ([-3, -1, 1, 3], 6, 4)]
    n = [(c, 2 * c[-1], h) for c, d, h in n]; s, ys, top = etages(x, y, z, t, n, porch=0, over=3, nbase=2, rise=13, gable=None, lift=4, stair=2, skirt=5); spire(s, max(top.values()) + 1)
    for i, f in enumerate(ys[:-1]): s.put(n[i][0][-1] - 1, f, -n[i][1] // 2 + 1, MOD + "sword_rack", facing="west")
    s.put(-2, ys[-1], -2, MOD + "incense_burner", facing="north")
def prunier(x, y, z, k):
    if k == 0:                                                           # souche foudroyée, une seule branche vivante
        great_tree(x, y, z, 17, 7, 2.2, "air_leaves", "dark_oak_wood", 5, low=8)
        for q in (i for i, p in enumerate(w.palette) if p and p[0] == "air_leaves"): w.a[w.a == q] = 0
        for a in range(-2, 3):
            for b in range(-2, 3):
                for c in range(0, 2):
                    if a * a + b * b + c * c < 5: leaf(x + 4 + a, y + 11 + c, z + 1 + b, "cherry_leaves")
    else: great_tree(x, y, z, *{2: (15, 8, 1.8), 3: (24, 13, 2.7), 4: (36, 20, 4.0)}[k], "cherry_leaves", "cherry_wood", 5, low={2: 4, 3: 5, 4: 9}[k])
def retraite(x, y, z, t):
    """Grotte de retraite creusée dans la falaise, sous le prunier."""
    zf = next(q for q in range(186, 206) if all(T(x + a, q) >= y + 8 for a in (-1, 0, 1))); s = Sub(x, y, zf)
    for u in range(-7, 8):
        for v in range(3, 18):
            for c in range(1, 8):
                if (u / 7) ** 2 + ((v - 10) / 7) ** 2 + ((c - 1) / 7) ** 2 < 1: s.put(u, c, v, None)
            if (u / 7) ** 2 + ((v - 10) / 7) ** 2 < 1: s.put(u, 0, v, "polished_andesite" if rn(u, v) > .5 else "smooth_stone")
    s.box(-1, 1, -4, 1, 4, 5, None); s.box(-1, 0, -4, 1, 0, 5, "polished_andesite")
    for k in (-1, 1): s.box(k * 2, 1, -1, k * 2, 5, -1, RED, axis="y"); s.put(k * 2, 1, -1, "chiseled_stone_bricks"); s.put(k * 3, 1, -2, "stone_brick_wall"); s.put(k * 3, 2, -2, "lantern", hanging="false", waterlogged="false")
    s.box(-3, 6, -1, 3, 6, -1, "dark_oak_planks")
    for u in range(-4, 5): s.put(u, 7, -1, "deepslate_tiles"); s.put(u, 7, -2, "deepslate_tile_stairs", facing="south", half="bottom"); s.put(u, 8, -1, "stone_brick_slab", **SL)
    s.box(-2, 1, 0, 2, 5, 0, "calcite"); s.box(-1, 1, 0, 1, 4, 0, None)
    for u, v in ((-3, 12), (3, 12), (-3, 13), (3, 13), (-4, 11), (4, 11)): s.put(u, 0, v, "water", level="0"); s.put(u, -1, v, "stone")
    put_all(s, [(0, 1, 13, MOD + "meditation_cushion", F("north")), (0, 1, 11, MOD + "incense_burner", F("north")), (-2, 1, 14, MOD + "floor_lamp", F("north")), (2, 1, 14, MOD + "floor_lamp", F("north")), (0, 5, 9, "light", dict(level="12", waterlogged="false"))])


def lanterne(x, y, z):
    if not soft_(w.name(x, y + 1, z)): return
    w.put(x, y + 1, z, "chiseled_stone_bricks"); w.put(x, y + 2, z, "stone_brick_wall"); w.put(x, y + 3, z, "shroomlight"); w.put(x, y + 4, z, "stone_brick_slab", **SL)
    for a, b, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        if w.get(x + a, y + 3, z + b) is None: w.put(x + a, y + 3, z + b, "dark_oak_trapdoor", facing=f, half="bottom", open="true", powered="false", waterlogged="false")
