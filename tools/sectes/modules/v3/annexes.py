# --- annexes : petites dépendances collées à un bâtiment (le dos est vers +v) et poumons entre les bâtiments
def _toit(s, u0, v0, u1, v1, y, bois="spruce"):
    """Appentis : pente simple, haute contre l'hôte, basse devant."""
    for i, v in enumerate(range(v0, v1 + 1)):
        for u in range(u0, u1 + 1): s.put(u, y + i // 2, v, bois + "_slab", type="top" if i % 2 else "bottom", waterlogged="false")
def _poteaux(s, us, vs, h, bois="spruce"):
    for u in us:
        for v in vs: s.box(u, 1, v, u, h, v, f"stripped_{bois}_log", axis="y")
def _sol(s, u0, v0, u1, v1, bloc="mix"):
    for u in range(u0, u1 + 1):
        for v in range(v0, v1 + 1):
            f = rn(u * 5 + 3, v * 7 + 1)
            if bloc == "mix": s.put(u, 0, v, "cobblestone" if f > .62 else "gravel" if f > .36 else "coarse_dirt")
            elif bloc == "pave": s.put(u, 0, v, "polished_andesite" if f > .6 else "stone_bricks" if f > .3 else "andesite")
            else: s.put(u, 0, v, bloc)
def _lumiere(s, u, v, y=1): s.put(u, y, v, "stone_brick_wall"); s.put(u, y + 1, v, "chiseled_stone_bricks"); s.put(u, y + 2, v, "lantern", hanging="false", waterlogged="false")
def _rocher(s, u, v, k=1):
    s.put(u, 1, v, "mossy_cobblestone"); s.put(u + 1, 1, v, "andesite"); s.put(u, 1, v + 1, "stone")
    if k > 1: s.put(u, 2, v, "andesite"); s.put(u + 1, 2, v, "andesite_slab", **SL); s.put(u - 1, 1, v, "mossy_cobblestone_slab", **SL)
def _arbre(s, u, v, g=11, k=(6, 3, .8)): a, b = s.xz(u, v); great_tree(s.p[0] + a, s.p[1], s.p[2] + b, *k, "cherry_leaves", "cherry_wood", g, low=3, roots=False)
def _herbe(s, u, v): s.put(u, 1, v, "short_grass" if rn(u * 3, v * 5) > .4 else "fern")

def a_remise(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -3, -1, 3, 2); _poteaux(s, (-3, 0, 3), (-1,), 3); s.box(-3, 1, 2, 3, 4, 2, "spruce_planks"); s.box(-3, 1, 0, -3, 3, 1, "spruce_planks"); _toit(s, -4, -2, 4, 2, 4)
    for u, h in ((-2, 2), (-1, 1)): s.box(u, 1, 1, u, h, 1, "barrel", facing="up", open="false")
    s.put(1, 1, 1, "chest", facing="north", type="single", waterlogged="false"); s.put(2, 1, 1, "hay_block", axis="y"); s.put(2, 2, 1, "hay_block", axis="x"); s.put(0, 3, 0, "lantern", hanging="true", waterlogged="false")
def a_bois(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -2, -1, 2, 1); _poteaux(s, (-2, 2), (-1,), 2); s.box(-2, 1, 1, 2, 3, 1, "spruce_planks"); _toit(s, -3, -1, 3, 1, 3)
    s.box(-1, 1, 0, 1, 1, 0, "spruce_log", axis="z"); s.box(-1, 2, 0, 0, 2, 0, "spruce_log", axis="z"); s.put(1, 2, 0, "composter", level="0")
def a_potager(x, y, z, t):
    s = Sub(x, y, z, t); s.box(-3, 0, -2, 3, 0, 2, "farmland", moisture="7"); s.box(-3, 0, 0, 3, 0, 0, "water", level="0")
    for u in range(-3, 4):
        for v, c in ((-2, "carrots"), (-1, "potatoes"), (1, "beetroots"), (2, "wheat")): s.put(u, 1, v, c, age={"beetroots": "3"}.get(c, "7"))
    for u in range(-4, 5):
        for v in range(-3, 4):
            if abs(u) == 4 or v == -3: s.put(u, 0, v, "mossy_cobblestone" if rn(u, v) > .5 else "cobblestone"); (u or v != -3) and s.put(u, 1, v, "spruce_fence")
def a_autel(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -2, -2, 2, 1, "pave"); s.box(-2, 1, 1, 2, 1, 1, "stone_bricks"); s.box(-1, 1, 0, 1, 1, 0, "stone_brick_stairs", facing="south", half="bottom"); _poteaux(s, (-2, 2), (1,), 4, "mangrove"); s.box(-1, 2, 1, 1, 4, 1, WALL); s.put(0, 2, 0, "polished_andesite") if 0 else None
    MO(s, 0, 2, 0, "ancestor_tablet"); MO(s, 0, 1, -2, "incense_burner")
    for u in range(-3, 4): s.put(u, 5, 0, "deepslate_tile_stairs", facing="south", half="bottom"); s.put(u, 5, 1, "deepslate_tiles"); s.put(u, 6, 1, TRIM + "_slab", **SL)
    for u in (-2, 2): s.put(u, 1, -2, "stone_brick_wall"); s.put(u, 2, -2, "lantern", hanging="false", waterlogged="false")
def a_cour(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -4, -3, 4, 3, "pave")
    for u in range(-4, 5):
        for v in range(-3, 4):
            if (abs(u) == 4 or v == -3) and abs(u) > 1: s.put(u, 1, v, "stone_brick_slab", **SL)
    MO(s, 0, 1, 0, "tea_table"); [MO(s, a, 1, 0, "meditation_cushion", "east" if a < 0 else "west") for a in (-1, 1)]; MO(s, -3, 1, 2, "penjing"); MO(s, 3, 1, 2, "lotus_vase"); _lumiere(s, -4, -3); _lumiere(s, 4, -3)
def a_etal(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -2, -2, 2, 1); _poteaux(s, (-2, 2), (-2, 1), 3); s.box(-1, 1, -1, 1, 1, -1, "barrel", facing="up", open="false"); s.put(-1, 2, -1, "melon"); s.put(1, 2, -1, "pumpkin")
    for u in range(-3, 4):
        for v in range(-3, 3): s.put(u, 4 + (v > -2), v, ("red" if u % 2 else "white") + "_wool") if v < 2 else None
    s.put(0, 3, 0, "lantern", hanging="true", waterlogged="false"); s.box(0, 4, 0, 0, 4, 0, "spruce_planks")
def a_abri(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -3, -2, 3, 2); _poteaux(s, (-3, 0, 3), (-2,), 3); s.box(-3, 1, 2, 3, 4, 2, "spruce_planks"); _toit(s, -4, -3, 4, 2, 4)
    for u in (-3, 0, 3): s.box(u, 1, -1, u, 1, 1, "spruce_fence")
    s.put(-2, 1, 1, "hay_block", axis="y"); s.put(2, 1, 1, "hay_block", axis="y"); s.put(1, 1, 1, "water_cauldron", level="3")
def a_banc(x, y, z, t):
    s = Sub(x, y, z, t); _sol(s, -2, -1, 2, 1, "pave"); s.box(-1, 1, 0, 1, 1, 0, "spruce_stairs", facing="south", half="bottom"); _lumiere(s, 2, 0); s.put(-2, 1, 0, "flower_pot") if 0 else MO(s, -2, 1, 0, "penjing")
def a_rocaille(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        for v in range(-2, 3):
            if (u / 3.6) ** 2 + (v / 2.6) ** 2 < 1.05: s.put(u, 0, v, "gravel" if (u + v) % 3 else "andesite")
    _rocher(s, -1, 0, 2); _rocher(s, 2, 1); [_herbe_sol(s, u, v) for u, v in ((-3, -1), (0, 2), (2, -1), (-2, 2))]; _lumiere(s, 0, -2)
def _herbe_sol(s, u, v): s.put(u, 0, v, "grass_block", snowy="false"); _herbe(s, u, v)
def a_bassin(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-3, 4):
        for v in range(-3, 4):
            d = math.hypot(u, v) + .5 * rn(u, v)
            if d < 2.6: s.put(u, 0, v, "water", level="0"); s.put(u, -1, v, "clay"); rn(v * 3, u * 2) > .7 and s.put(u, 1, v, "lily_pad")
            elif d < 3.9: s.put(u, 0, v, "stone_bricks" if rn(v, u) > .5 else "mossy_stone_bricks"); rn(v, u) > .55 and s.put(u, 1, v, "mossy_stone_brick_slab", **SL)
def a_arbre(x, y, z, t):
    s = Sub(x, y, z, t)
    for p, q, f, i in bord(-2, -2, 2, 2): s.put(p, 0, q, "stone_bricks"); s.put(p, 1, q, "stone_brick_slab", **SL)
    _arbre(s, 0, 0, 11)
def a_placette(x, y, z, t):
    s = Sub(x, y, z, t)
    for u in range(-5, 6):
        for v in range(-5, 6):
            d = math.hypot(u, v)
            if d < 5.4: s.put(u, 0, v, "polished_andesite" if 4.3 < d or 2.2 < d < 3.1 else "stone_bricks" if rn(u, v) > .35 else "andesite")
    stele(s, 0, 0)
    for a, b in ((-4, 0), (4, 0)): s.put(a, 1, b, "spruce_stairs", facing="west" if a < 0 else "east", half="bottom"); [s.put(a, 1, k, "spruce_stairs", facing="west" if a < 0 else "east", half="bottom") for k in (-1, 1)]
    for a in (-3, 3):
        for b in (-3, 3): _lumiere(s, a, b)
def a_jardin(x, y, z, t):
    """Poumon : pelouse, chemin de dalles, mare, rochers et deux arbres."""
    s = Sub(x, y, z, t)
    for u in range(-7, 8): v = round(1.6 * math.sin(u / 2.4)); s.put(u, 0, v, "stone_bricks" if rn(u, 3) > .5 else "andesite"); s.put(u, 0, v + 1, "gravel")
    for u in range(-3, 4):
        for v in range(-3, 1):
            d = math.hypot((u - 3) / 1.3, v + 3.4)
            if d < 1.9: s.put(u + 1, 0, v - 1, "water", level="0"); s.put(u + 1, -1, v - 1, "clay"); rn(u, v) > .6 and s.put(u + 1, 1, v - 1, "lily_pad")
    _rocher(s, 6, -4, 2); _rocher(s, -6, 4, 2); _arbre(s, -4, -3, 11, (7, 3.4, .8)); _arbre(s, 4, 4, 7, (6, 3, .8)); _lumiere(s, 0, 4); _lumiere(s, -7, -1)
    [_herbe(s, u, v) for u, v in ((-6, -4), (-2, -4), (6, 2), (2, 5), (-3, 4), (-5, 2), (6, 5), (-7, 3))]
def a_bosquet(x, y, z, t):
    s = Sub(x, y, z, t)
    for u, v, g, k in ((-3, -2, 11, (7, 3.4, .8)), (3, 2, 7, (6, 3, .8))): _arbre(s, u, v, g, k)
    _rocher(s, 2, -3, 2); _rocher(s, -3, 3); [_herbe(s, u, v) for u, v in ((-1, 1), (0, -3), (4, -1), (-4, 1), (1, 4), (4, 4), (0, 0), (-5, -4))]
def a_kiosque(x, y, z, t):
    """Kiosque sur pilotis, posé sur l'eau : le niveau 0 est la surface."""
    s = Sub(x, y, z, t)
    for u in (-3, 3):
        for v in (-3, 3): s.box(u, -3, v, u, 0, v, "polished_andesite"); s.box(u, 1, v, u, 5, v, RED, axis="y")
    s.box(-3, 1, -3, 3, 1, 3, "dark_oak_planks"); s.box(-2, 1, -2, 2, 1, 2, "spruce_planks")
    for u in (-3, 3):
        for v in (-3, 3): s.box(u, 1, v, u, 1, v, "polished_andesite")
    for q in range(-2, 3):
        s.put(q, 2, 3, "mangrove_fence"); s.put(-3, 2, q, "mangrove_fence"); s.put(3, 2, q, "mangrove_fence")
        if abs(q) == 2: s.put(q, 2, -3, "mangrove_fence")
    k = brackets(s, -3, -3, 3, 3, 6, 1); s.box(-2, 6, -2, 2, 6, 2, "dark_oak_planks"); tp = roof(s, -4, -4, 4, 4, 6 + k, 7, lift=2, reach=4, start=.8); spire(s, max(tp.values()) + 1, False)
    lampe(s, 0, 5, 0); put_all(s, [(0, 2, 1, MOD + "meditation_cushion", F("north")), (-2, 2, 1, MOD + "meditation_cushion", F("east")), (2, 2, 1, MOD + "meditation_cushion", F("west"))])
