"""How the buildings of the plains change for another land: other blocks, and flat roofs where it never rains."""
from kit import change


def flat_roof(s, x0, z0, x1, z1, y, axis="x", over=(2, 2), side=1, hip=0, **_):
    """Instead of tiles: earth with a low rim around. What stood on posts past the eaves is still covered."""
    lo, hi = max(over[0] - 2, 0), max(over[1] - 2, 0)
    if axis == "x":
        z0, z1 = z0 - lo, z1 + hi
    else:
        x0, x1 = x0 - lo, x1 + hi
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rim = x in (x0, x1) or z in (z0, z1)
            s.put(x, y, z, "smooth_sandstone" if rim else "rammed_earth")
            if rim:
                s.put(x, y + 1, z, "rammed_earth" if x in (x0, x1) and z in (z0, z1) else "smooth_sandstone_slab", **({} if x in (x0, x1) and z in (z0, z1) else {"type": "bottom"}))


# They do not live on sand
PLANTS = ("short_grass", "tall_grass", "fern", "poppy", "dandelion", "azure_bluet", "cornflower", "oxeye_daisy", "pink_petals", "lily_of_the_valley", "allium", "orchid", "_tulip", "peony")


def dressed(draw, swap, flat=False, tiles=None):
    """The same building of other blocks. flat: a roof of earth. tiles: their colour, when they are not gray."""
    def drawn(s):
        roof = s.roof
        if flat:
            s.roof = lambda *a, **k: flat_roof(s, *a, **k)
        draw(s)
        s.tile()
        s.roof = roof
        if tiles:
            s.b = {p: (n.replace("ctdmod:gray_", "ctdmod:" + tiles + "_"), *m) for p, (n, *m) in s.b.items()}
        change(s, swap)
        for (x, y, z), (name, *_) in list(s.b.items()):
            if name.endswith(PLANTS) and s.b.get((x, y - 1, z), ("",))[0].endswith("sand"):
                del s.b[x, y, z]
    return drawn


def stocked(draw, land, tables):
    """What is found in these kinds of furniture is that of the land."""
    def drawn(s):
        draw(s), s.tile()
        for p, (name, props, *more) in s.b.items():
            table = more[0].get("LootTable", "").split("/")[-1] if more else ""
            if table in tables:
                s.b[p] = (name, props, {**more[0], "LootTable": f"ctdmod:chests/village/{land}/{table}"})
    return drawn
