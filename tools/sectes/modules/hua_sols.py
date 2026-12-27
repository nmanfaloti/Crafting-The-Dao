# Sols, murs de soutènement et escaliers : en ruine d'abord, restaurés ensuite.
N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
SOFT = ("short_grass", "fern", "pink_petals", "azure_bluet", "oxeye_daisy", "allium", "moss_carpet", "dead_bush", "tall_grass", "vine", "leaf_litter")
soft_ = lambda n: n is None or n in SOFT or n.endswith("_leaves")
OPEN = set()                                                             # ouvertures dans les murets (escaliers)
def old_brick(x, y, z): f = rn(x + 2 * y, z + y); return "mossy_stone_bricks" if f < .4 else "cracked_stone_bricks" if f < .62 else "mossy_cobblestone" if f < .72 else "stone_bricks"
def new_brick(x, y, z): f = rn(x + 2 * y, z + y); return "stone_bricks" if f < .72 else "andesite" if f < .82 else "polished_andesite"


def masonry(ruin):
    """Murs de soutènement et murets des terrasses. En ruine : pierre moussue et muret troué."""
    mas = set(zip(gx[kindof == 1].tolist(), gz[kindof == 1].tolist())); low = {}
    for x, z in mas:
        h = T(x, z); d = [(a, b) for a in (-1, 0, 1) for b in (-1, 0, 1) if (a or b) and IN(x + a, z + b) and T(x + a, z + b) <= h - 2]
        if d: low[x, z] = d
    for (x, z), d in low.items():
        h = T(x, z); side = [q for q in d if q in N4]
        if side:
            for y in range(max(0, min(T(x + a, z + b) for a, b in side)), h + 1): w.put(x, y, z, old_brick(x, y, z) if ruin else "polished_andesite" if y == h else new_brick(x, y, z))
        if (x, z) in OPEN: continue
        if ruin:
            f = rn(x, z * 2 + 3)
            if f > .45: w.put(x, h + 1, z, "mossy_stone_brick_wall" if f > .6 else "cobblestone_wall")
            elif f > .38: w.put(x, h + 1, z, "mossy_cobblestone_slab", type="bottom", waterlogged="false")
            continue
        w.put(x, h, z, "polished_andesite"); w.put(x, h + 1, z, "stone_brick_wall"); pil = (x + z) % 7 == 0 and len(side) == 1 or len(side) == 2
        if pil: w.put(x, h + 1, z, "chiseled_stone_bricks"); w.put(x, h + 2, z, "stone_brick_slab", type="bottom", waterlogged="false")
        elif w.name(x, h + 2, z) == "stone_brick_slab": w.put(x, h + 2, z, None)
        if len(side) == 1 and (x + z) % 7 == 0:
            a, b = side[0]
            if T(x + a, z + b) <= h - 5: w.fill(x + a, T(x + a, z + b) + 1, z + b, x + a, h - 3, z + b, "stone_bricks"); w.put(x + a, h - 2, z + b, "stone_brick_stairs", facing={(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[a, b], half="bottom")


VOLEES = []
def flight(cx, cz, turn, width, y0, y1, ruin, run=6, rest=2):
    """Volée droite avec paliers, qui monte vers l'avant du repère tourné. En ruine : marches moussues, rampe perdue."""
    s = Sub(cx, 0, cz, turn); y, v, h = y0, 0, width // 2
    def cell(u, v, y, step):
        x, z = s.xz(u, v); x += cx; z += cz
        if not IN(x, z): return
        for yy in range(max(0, min(T(x, z), y)), y + 1): w.put(x, yy, z, old_brick(x, yy, z) if ruin else "stone_bricks")
        w.fill(x, y + 1, z, x, y + 9, z, None); OPEN.add((x, z)); f = rn(x, z + y)
        if step: s.put(u, y + 1, v, ("mossy_stone_brick_stairs" if f < .45 else "cobblestone_stairs" if f < .6 else "stone_brick_stairs") if ruin else "polished_andesite_stairs" if abs(u) == h else "stone_brick_stairs", facing="south", half="bottom")
    def rail(u, v, y, post):
        if ruin and rn(u * 7 + v, y * 3) < .6: return
        s.put(u, y, v, ("mossy_stone_brick_wall" if ruin else "chiseled_stone_bricks" if post else "stone_brick_wall"))
        if post and not ruin: s.put(u, y + 1, v, "stone_brick_slab", type="bottom", waterlogged="false")
    for u in (-h - 1, h + 1): cell(u, -1, y, False); rail(u, -1, y + 1, True)
    while y < y1:
        for _ in range(run):
            if y == y1: break
            for u in range(-h, h + 1): cell(u, v, y, True)
            for u in (-h - 1, h + 1): cell(u, v, y + 1, False); rail(u, v, y + 2, False)
            y += 1; v += 1
        for _ in range(rest if y < y1 else 2):
            for u in range(-h, h + 1): cell(u, v, y, False)
            for u in (-h - 1, h + 1): cell(u, v, y if y == y1 else y + 1, False); rail(u, v, y + 1 if y == y1 else y + 2, _ == 0)
            v += 1
    VOLEES.append((cx, cz, turn, h, y0, y1, v))


def stairs_all(ruin):
    VOLEES.clear()
    flight(0, 18, 0, 9, 0, L1, ruin)
    flight(0, 74, 0, 9, L1, L2, ruin)
    for k in (-1, 1): flight(k * 44, 146, 0, 5, L2, L3, ruin)
    flight(-58, 106, 1, 5, L2, WG, ruin); flight(58, 114, 3, 5, L2, EG, ruin)
    flight(-50, 202, 3, 5, L3, LS, ruin)


def pave(cells, style):
    """Remplace le sol : terre, gravier, dalles claires ou grande allée."""
    for x, z in cells:
        if (x, z) in globals().get("NOPAVE", ()) and style != "battue": continue
        y = T(x, z)
        while y < TOP and w.name(x, y + 1, z) in ("grass_block", "moss_block", "dirt"): y += 1
        n, up = w.name(x, y, z), w.name(x, y + 1, z)
        if not soft_(up) or not n or (x, z) in OPEN: continue
        f, q = rn(x, z), rn(z * 5 + 1, x * 3)
        b = {"terre": lambda: "dirt_path" if f > .35 else "coarse_dirt" if q > .4 else "rooted_dirt", "battue": lambda: "packed_mud" if f > .5 else "dirt_path" if q > .4 else "coarse_dirt",
             "gravier": lambda: "gravel" if f > .45 else "andesite" if q > .6 else "dirt_path" if f < .2 else "gravel",
             "rue": lambda: "polished_andesite" if x % 6 == 0 or z % 6 == 0 else "smooth_stone" if f > .4 else "stone_bricks" if q > .25 else "stone",
             "cour": lambda: "polished_andesite" if x % 7 == 0 or z % 7 == 0 else "smooth_stone" if f > .3 else "stone_bricks" if q > .3 else "cracked_stone_bricks",
             "allee": lambda: "chiseled_stone_bricks" if x == 0 and z % 4 == 0 else "smooth_stone" if abs(x) <= 1 else "polished_diorite" if abs(x) == 2 else "polished_andesite" if abs(x) == 4 or z % 8 == 0 else "smooth_stone"}[style]()
        w.put(x, y, z, b)
        if up: w.put(x, y + 1, z, None)
