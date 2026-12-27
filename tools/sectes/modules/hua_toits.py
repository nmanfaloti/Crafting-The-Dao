# Toits, consoles, murs et salles (repris du temple Shaolin, aux couleurs du Mont Hua).
SL = dict(type="bottom", waterlogged="false")
ST = dict(type="top", waterlogged="false")


def roof(s, u0, v0, u1, v1, y, rise, gable=None, hole=None, lift=5, reach=None, start=.7, trim=TRIM, flare=True):
    """Toit courbe : pente douce au bord, plus raide au faîtage, coins relevés, bordure claire, rangs de tuiles."""
    D = min(u1 - u0, v1 - v0) // 2
    if hole: D = max(hole[1] - v0, 1)
    reach = reach or max(6, min(u1 - u0, v1 - v0) * .45)
    H, L = {}, {}
    for u in range(u0, u1 + 1):
        for v in range(v0, v1 + 1):
            if hole and hole[0] <= u <= hole[2] and hole[1] <= v <= hole[3]: continue
            a, b = min(u - u0, u1 - u), min(v - v0, v1 - v)
            d = b if gable is not None and a >= gable else min(a, b)
            H[u, v] = max(1, round(1 + start * d + max(0, rise - 1 - start * D) * (d / D) ** 1.8 + lift * max(0, 1 - max(a, b) / reach) ** 2))
            L[u, v] = a, b
    top = {}
    for (u, v), h in H.items():
        a, b = L[u, v]
        near = {f: H.get((u + dx, v + dz)) for f, dx, dz in (("north", 0, -1), ("south", 0, 1), ("west", -1, 0), ("east", 1, 0))}
        low = min([h] + [n for n in near.values() if n is not None]); t = (h - 1) // 2
        side = b if gable is not None and a >= gable else min(a, b)
        hip = a == b and (gable is None or a <= gable); rim = min(a, b) == 0
        verge = gable is not None and a == gable and b > gable
        q = rn(u, v)
        fam = trim if rim or verge else "deepslate_brick" if (u if side == b else v) % 3 == 0 else "polished_deepslate" if q > .8 and side < D * .5 else "deepslate_tile"
        fullb = fam if fam == "polished_deepslate" else FULL(fam)
        for c in range(max(0, min((low - 1) // 2, t)), t):
            s.put(u, y + c, v, "calcite" if gable is not None and a == gable and b > gable else fullb)
        if hip and not rim: s.put(u, y + t, v, "polished_blackstone_bricks"); s.put(u, y + t + 1, v, trim + "_slab", **SL)
        elif rim and h % 2 == 0: s.put(u, y + t, v, fam + "_slab", **ST)
        elif h % 2: s.put(u, y + t, v, fam + "_slab", **SL)
        else:
            down = [(n, f) for f, n in near.items() if n is not None and n <= h - 2]
            if down: s.put(u, y + t, v, fam + "_stairs", facing=OPP[min(down)[1]], half="bottom")
            else: s.put(u, y + t, v, fullb)
        top[u, v] = y + t
        if rim and t >= 1: s.put(u, y + t - 1, v, "polished_blackstone_brick_slab", **ST)
    if flare:                                            # pointes relevées aux quatre coins
        for u, du in ((u0, -1), (u1, 1)):
            for v, dv in ((v0, -1), (v1, 1)):
                t = top[u, v]; s.put(u, t, v, FULL(trim)); s.put(u + du, t, v + dv, trim + "_slab", **ST); s.put(u + du, t + 1, v + dv, trim + "_slab", **SL)
    if gable is not None:
        v = (v0 + v1) // 2; a, b = u0 + gable, u1 - gable; big = u1 - u0 > 34
        for u in range(a, b + 1):
            s.put(u, top[u, v], v, "deepslate_tiles"); s.put(u, top[u, v] + 1, v, "polished_blackstone_bricks"); s.put(u, top[u, v] + 2, v, trim + "_slab", **SL)
        for u, f, k in ((a, "west", -1), (b, "east", 1)):
            t = top[u, v] + 1
            s.put(u, t + 1, v, trim + "_stairs", facing=f, half="bottom"); s.put(u + k, t + 1, v, FULL(trim)); s.put(u + k, t + 2, v, trim + "_stairs", facing=f, half="bottom")
            s.put(u + k, t, v, trim + "_stairs", facing=OPP[f], half="top")
            if big: s.put(u + k, t + 3, v, "polished_blackstone"); s.put(u, t + 2, v, trim + "_slab", **SL)
        if big:
            m = (a + b) // 2; t = top[m, v] + 2
            s.put(m, t, v, "polished_blackstone"); s.put(m, t + 1, v, "polished_blackstone"); s.put(m, t + 2, v, "lightning_rod", facing="up", powered="false", waterlogged="false")
            for o in (-1, 1): s.put(m + o, t, v, trim + "_stairs", facing="east" if o < 0 else "west", half="bottom")
    return top


def spire(s, y, big=True):
    for i, b in enumerate(("polished_blackstone_bricks", "polished_blackstone", "polished_blackstone_brick_wall", "polished_blackstone") if big else ("polished_blackstone_brick_wall", "polished_blackstone")): s.put(0, y + i, 0, b); y0 = y + i
    s.put(0, y0 + 1, 0, "lightning_rod", facing="up", powered="false", waterlogged="false")


def brackets(s, u0, v0, u1, v1, y, n=2):
    """Consoles peintes sous le toit : une poutre, puis n rangs qui débordent. Renvoie la hauteur occupée."""
    def ring(o):
        for u in range(u0 - o, u1 + o + 1): yield u, v0 - o, "south", u - u0; yield u, v1 + o, "north", u - u0
        for v in range(v0 - o + 1, v1 + o): yield u0 - o, v, "east", v - v0; yield u1 + o, v, "west", v - v0
    for r in range(n + 1):
        for u, v, f, i in ring(0): s.put(u, y + r, v, ("dark_oak_planks" if i % 4 else "mangrove_planks") if r == 0 else "mangrove_planks" if r % 2 else "dark_oak_planks")
        for o in range(1, r + 1):
            for u, v, f, i in ring(o):
                if o == r:
                    if i % 2 == 0: s.put(u, y + r, v, "mangrove_stairs" if i % 4 else "dark_oak_stairs", facing=f, half="top")
                    elif r == n: s.put(u, y + r, v, "dark_oak_slab", **ST)
                else: s.put(u, y + r, v, "dark_oak_planks" if i % 2 == 0 else "mangrove_planks")
    return n + 1


def sym(half): return sorted({k * c for c in half for k in (-1, 1)})


def walls(s, cu, v0, v1, y, h, door=True, back_open=False):
    """Colonnes à écart variable, panneaux à treillis devant, murs jaunes unis derrière."""
    u0, u1 = cu[0], cu[-1]
    s.box(u0 + 1, y, v0 + 1, u1 - 1, y + h - 1, v1 - 1, None)
    for u in range(u0, u1 + 1):
        for c in range(h):
            if u in cu: s.put(u, y + c, v0, RED, axis="y"); s.put(u, y + c, v1, RED, axis="y"); continue
            k = min(abs(u - q) for q in cu); mid = c in (0, 1) or c == h - 1
            out_ = len(cu) >= 4 and abs(u) > sorted({abs(q) for q in cu})[-2]                     # travée du bord : mur blanc et fenêtre ronde
            if out_:
                b_ = sorted({abs(q) for q in cu})[-2:]; m_ = sum(b_) / 2; s.put(u, y + c, v0, "stone_bricks" if c == 0 else "mangrove_planks" if c == h - 1 else "dark_oak_fence" if abs(abs(u) - m_) < 1.1 and c in (2, 3) else WALL); s.put(u, y + c, v1, "stone_bricks" if c == 0 else WALL); continue
            s.put(u, y + c, v0, "mangrove_planks" if mid else "dark_oak_fence" if k != 1 or (u + c) % 2 else "mangrove_fence")
            s.put(u, y + c, v1, "stone_bricks" if c == 0 else WALL)
        if u not in cu and not (len(cu) >= 4 and abs(u) > sorted({abs(q) for q in cu})[-2]):
            s.put(u, y + 1, v0 - 1, "mangrove_trapdoor", facing="north", half="bottom", open="true", powered="false", waterlogged="false")
    for v in range(v0 + 1, v1):
        for u in (u0, u1):
            for c in range(h): s.put(u, y + c, v, "stone_bricks" if c == 0 else WALL)
    n = max(1, round((v1 - v0) / 7))
    for i in range(1, n):
        v = v0 + round(i * (v1 - v0) / n)
        for u in (u0, u1): s.box(u, y, v, u, y + h - 1, v, RED, axis="y")
    for u, f in ((u0, "west"), (u1, "east")):            # une fenêtre ronde par pignon
        m = (v0 + v1) // 2
        if v1 - v0 >= 8:
            for a in range(-2, 3):
                for b in range(-2, 3):
                    if a * a + b * b <= 5: s.put(u, y + h // 2 + b, m + a, "dark_oak_fence" if a * a + b * b <= 2 else "mangrove_planks")
    if door:
        c = [q for q in cu if q > 0][0]; w2 = min(c - 1, 2)
        s.box(-w2, y, v0, w2, y + min(h - 2, 4), v0, None); s.box(-w2, y + 1, v0 - 1, w2, y + 1, v0 - 1, None)


def base(s, u0, v0, u1, v1, y, n, stair=3, white=False):
    """Socle de pierre à moulures, avec un escalier devant."""
    A, B = ("polished_diorite", "diorite") if white else ("polished_andesite", "stone_bricks")
    for c in range(n):
        o = 1 if c == 0 and n > 1 else 0
        s.box(u0 - o, y + c, v0 - o, u1 + o, y + c, v1 + o, A if c in (0, n - 1) else B)
        for u in range(-stair, stair + 1): 
            for k in range(1, n - c): s.put(u, y + c, v0 - k, A)
            s.put(u, y + c, v0 - (n - c), A + "_stairs", facing="south", half="bottom")
        for u in (-stair - 1, stair + 1):
            for k in range(1, n - c + 1): s.put(u, y + c, v0 - k, "chiseled_stone_bricks" if k == n - c else A)
    return y + n


def plaque(s, u, y, v, w2=3, vert=False):
    s.box(u - w2, y - 1, v, u + w2, y + 1, v, "stripped_dark_oak_log", axis="x"); s.box(u - w2 + 1, y, v, u + w2 - 1, y, v, "black_concrete")


def red_lamp(s, u, y, v, chain=2):
    for c in range(chain): s.put(u, y - c, v, "chain", axis="y", waterlogged="false")
    y -= chain
    s.put(u, y, v, "mangrove_slab", **SL); s.put(u, y - 1, v, "shroomlight"); s.put(u, y - 2, v, "mangrove_slab", **ST)
    for a, b, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")): s.put(u + a, y - 1, v + b, "mangrove_trapdoor", facing=f, half="bottom", open="true", powered="false", waterlogged="false")


def hall(ox, oy, oz, turn, cu, depth, h, porch, tiers, rise, gable, over=4, nbase=2, lift=4, lamps=True, stair=3, start=.7):
    """Salle à un toit : socle, galerie de façade, murs, consoles, toit."""
    s = Sub(ox, oy, oz, turn); u0, u1 = cu[0], cu[-1]; v0, v1 = -depth // 2, depth - depth // 2
    y = base(s, u0 - 2, v0 - porch - 2, u1 + 2, v1 + 2, 1, nbase, stair)
    s.box(u0, y - 1, v0, u1, y - 1, v1, "dark_oak_planks")
    walls(s, cu, v0, v1, y, h)
    for u in cu:
        if porch: s.put(u, y, v0 - porch, "chiseled_stone_bricks"); s.box(u, y + 1, v0 - porch, u, y + h - 1, v0 - porch, RED, axis="y")
    f = v0 - porch
    s.box(u0, y + h, f, u1, y + h, v1, "dark_oak_planks")
    for u in range(u0 + 3, u1 - 1, 5): s.put(u, y + 3, (v0 + v1) // 2, "light", level="13", waterlogged="false")
    k = brackets(s, u0, f, u1, v1, y + h, tiers)
    if tiers > 1: s.box(u0 + 1, y + h + 1, f + 1, u1 - 1, y + h + tiers, v1 - 1, None)
    top = roof(s, u0 - over, f - over, u1 + over, v1 + over, y + h + k, rise, gable, lift=lift, start=start)
    if lamps:
        for a, b in zip(cu, cu[1:]): red_lamp(s, (a + b) // 2, y + h - 1, (f + v0) // 2 if porch > 1 else f - 1, 1) if b - a > 4 else None
        for u in cu[1:-1:2]: lantern(s, u + 1, y + h - 1, (v0 + v1) // 2, 1)
    return s, y, top


