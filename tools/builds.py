"""
What is built in the lands of cultivation: the templates, where they stand, how often, and what their chests hold.

    python tools/builds.py          (plain Python)

The south side of each is its front, and (0, 0, 0) the middle of its lowest layer. Place one in the game to look at it:
/place template ctdmod:land/tea_pavilion. The code that chooses the sites is in worldgen/landmark.
"""
import gzip
import json
import math
import pathlib
import random
import struct

DATA = pathlib.Path(__file__).parent.parent / "src/main/resources/data/ctdmod"
DATA_VERSION = 3955  # 1.21.1
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
STEP = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}


# NBT

def text(value):
    data = value.encode()
    return struct.pack(">H", len(data)) + data


def tag(value):
    """(type, content)"""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, text(value)
    if isinstance(value, dict):
        out = b""
        for key, one in value.items():
            kind, content = tag(one)
            out += bytes([kind]) + text(key) + content
        return 10, out + b"\0"
    items = [tag(one) for one in value]
    return 9, bytes([items[0][0] if items else 0]) + struct.pack(">i", len(items)) + b"".join(content for _, content in items)


def smooth(x, y, z, scale, seed=0):
    """Noise from -1 to 1, in soft stains."""
    def corner(*at):
        return random.Random(hash((seed, *at))).uniform(-1, 1)
    x, y, z = x / scale, y / scale, z / scale
    x0, y0, z0 = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = (t * t * (3 - 2 * t) for t in (x - x0, y - y0, z - z0))
    total = 0
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1):
                total += corner(x0 + i, y0 + j, z0 + k) * (fx if i else 1 - fx) * (fy if j else 1 - fy) * (fz if k else 1 - fz)
    return max(-1, min(1, total * 1.6))


class Build:
    def __init__(self, name, seed=1):
        self.name, self.blocks, self.chance = name, {}, random.Random(seed)

    def put(self, x, y, z, name, nbt=None, **props):
        self.blocks[round(x), round(y), round(z)] = (name if ":" in name else f"minecraft:{name}", {key.rstrip("_"): str(value).lower() for key, value in props.items()}, nbt)

    def has(self, x, y, z):
        return self.blocks.get((x, y, z), ("minecraft:air",))[0] != "minecraft:air"

    def soft(self, x, y, z, name, nbt=None, **props):
        """Only where nothing is."""
        if not self.has(round(x), round(y), round(z)):
            self.put(x, y, z, name, nbt, **props)

    def box(self, x0, y0, z0, x1, y1, z1, name, **props):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.put(x, y, z, name(x, y, z) if callable(name) else name, **props)

    def log(self, x, y, z, name, axis="y"):
        self.put(x, y, z, name, axis=axis)

    def post(self, x, y0, y1, z, name):
        for y in range(y0, y1 + 1):
            self.log(x, y, z, name)

    def beam(self, x0, x1, y, z0, z1, name):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.log(x, y, z, name, "x" if x1 > x0 else "z")

    def slab(self, x, y, z, name, kind="bottom"):
        self.put(x, y, z, f"{name}_slab", type=kind)

    def stairs(self, x, y, z, name, facing, half="bottom"):
        self.put(x, y, z, f"{name}_stairs", facing=facing, half=half)

    def lantern(self, x, y, z, hanging=True, soul=False):
        self.put(x, y, z, "soul_lantern" if soul else "lantern", hanging=hanging)

    def chain(self, x, y0, y1, z):
        for y in range(y0, y1 + 1):
            self.put(x, y, z, "chain", axis="y")

    def chest(self, x, y, z, facing, loot, name="chest"):
        self.put(x, y, z, name, {"id": f"minecraft:{name}", "LootTable": f"ctdmod:chests/land/{loot}"}, facing=facing)

    def stone_lantern(self, x, y, z):
        """As in a garden: a foot, a light in a cage of stone, a hat."""
        self.put(x, y, z, "stone_brick_wall")
        self.put(x, y + 1, z, "chiseled_stone_bricks")
        self.lantern(x, y + 2, z, hanging=False)
        for side, (dx, dz) in STEP.items():
            self.soft(x + dx, y + 2, z + dz, "spruce_trapdoor", facing=side, half="bottom", open=True)
        self.slab(x, y + 3, z, "stone_brick")

    def roof(self, cx, cz, hx, hz, y, tile, edge, deepest=99, steep=5, ruin=None, finial=True):
        """
        A Chinese roof: nearly flat at the eaves, steeper and steeper towards the ridge, its corners turned up.

        deepest: how many steps in from the eaves it stops, for a skirt under a higher roof
        steep: from which step it climbs two blocks at a time
        ruin: whether the tile at x, y, z has fallen
        """
        def lay(what, x, y, z, *rest, **props):
            if not (ruin and ruin(x, y, z)):
                getattr(self, what)(x, y, z, *rest, **props)
        middle = min(hx, hz)
        for x in range(-hx, hx + 1):
            for z in range(-hz, hz + 1):
                dx, dz = hx - abs(x), hz - abs(z)
                d = min(dx, dz)
                if d > deepest:
                    continue
                at = cx + x, cz + z
                facing = ("west" if x > 0 else "east") if dx <= dz else ("north" if z > 0 else "south")
                up = y + d - 1 + max(0, d - steep)
                corner = abs(dx - dz) <= 1 and d == 0
                if d == 0:
                    lay("slab", at[0], y, at[1], tile, "top" if corner else "bottom")
                elif d == 1:
                    lay("slab", at[0], y, at[1], tile, "top")
                elif d == middle and hx != hz:
                    lay("put", at[0], up, at[1], edge)
                    lay("put", at[0], up - 1, at[1], solid(tile))
                    lay("slab", at[0], up + 1, at[1], edge)
                else:
                    lay("stairs", at[0], up, at[1], tile, facing)
                    if d > steep:
                        lay("put", at[0], up - 1, at[1], solid(tile))
                if dx == dz and 1 < d < min(middle, deepest + 1):
                    lay("slab", at[0], up + 1, at[1], edge)
        top = y + middle - 1 + max(0, middle - steep)
        for sx in (-1, 1):
            for sz in (-1, 1):
                x, z = cx + sx * hx, cz + sz * hz
                lay("put", x, y, z, f"{tile}_slab", type="double")
                lay("slab", x + sx, y + 1, z + sz, edge)
                if not (ruin and ruin(x, y - 1, z)):
                    self.lantern(x, y - 1, z)
        if deepest < middle or not finial:
            return
        if hx == hz:
            lay("put", cx, top, cz, edge)
            lay("put", cx, top + 1, cz, "polished_blackstone_wall")
            lay("slab", cx, top + 2, cz, "waxed_cut_copper")
        else:
            long = abs(hx - hz)
            for s in (-1, 1):
                x, z = (cx + s * long, cz) if hx > hz else (cx, cz + s * long)
                lay("put", x, top + 1, z, edge)
                lay("stairs", x, top + 2, z, edge, ("east" if s > 0 else "west") if hx > hz else ("south" if s > 0 else "north"))

    def frame(self, cx, cz, hx, hz, y0, y1, posts, wood, bracket, every=4):
        """Posts, a double beam above them, and brackets that carry the eaves."""
        for x in range(-hx, hx + 1):
            for z in range(-hz, hz + 1):
                if abs(x) != hx and abs(z) != hz:
                    continue
                along = "z" if abs(x) == hx else "x"
                corner = abs(x) == hx and abs(z) == hz
                if corner or (abs(x) != hx and (x + hx) % every == 0 and x + hx <= 2 * hx) or (abs(z) != hz and (z + hz) % every == 0):
                    self.post(cx + x, y0, y1 - 1, cz + z, posts)
                self.log(cx + x, y1, cz + z, wood, along)
                if not corner:
                    out = ("east" if x > 0 else "west") if along == "z" else ("south" if z > 0 else "north")
                    ox, oz = STEP[out]
                    if (x + z) % 2 == 0:
                        self.stairs(cx + x + ox, y1 - 1, cz + z + oz, bracket, OPPOSITE[out], "top")

    def clear(self, x0, y0, z0, x1, y1, z1):
        self.box(x0, y0, z0, x1, y1, z1, "air")

    def pine(self, x, y, z, high, leaves="ctdmod:cloud_pine_needles", wood="spruce_log"):
        way = self.chance.uniform(0, 6.28)
        px, pz = x, z
        for up in range(high):
            self.put(px, y + up, pz, wood, axis="y")
            px, pz = px + math.cos(way) * 0.45, pz + math.sin(way) * 0.45
            way += self.chance.uniform(-0.8, 0.8)
            if up == high - 1 or up >= high // 2 and up % 2:
                wide = 3 if up == high - 1 else 2
                ox, oz = (0, 0) if up == high - 1 else (math.cos(way + up * 2) * 2, math.sin(way + up * 2) * 2)
                for dx in range(-wide, wide + 1):
                    for dz in range(-wide, wide + 1):
                        for dy in (0, 1):
                            if math.hypot(dx, dz) + dy * 1.2 < wide + 0.3:
                                self.soft(px + ox + dx, y + up + dy, pz + oz + dz, leaves, persistent=True, distance=1)

    def save(self):
        half = [max(abs(at[i]) for at in self.blocks) for i in (0, 2)]
        low, high = min(at[1] for at in self.blocks), max(at[1] for at in self.blocks)
        size = [2 * half[0] + 1, high - low + 1, 2 * half[1] + 1]
        assert size[0] <= 48 and size[2] <= 48, size
        palette, known, entries = [], {}, []
        for (x, y, z), (name, props, nbt) in sorted(self.blocks.items(), key=lambda one: (one[0][1], one[0])):
            key = (name, tuple(sorted(props.items())))
            if key not in known:
                known[key] = len(palette)
                palette.append({"Name": name, **({"Properties": props} if props else {})})
            entries.append({"pos": [x + half[0], y - low, z + half[1]], "state": known[key], **({"nbt": nbt} if nbt else {})})
        root = {"DataVersion": DATA_VERSION, "size": size, "palette": palette, "blocks": entries, "entities": []}
        path = DATA / f"structure/land/{self.name}.nbt"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(gzip.compress(b"\x0a" + text("") + tag(root)[1], mtime=0))
        print(self.name, size, len(entries))


def solid(tile):
    """The whole block of the stairs and slabs of this name."""
    return tile + "s" if tile.endswith(("tile", "brick")) else tile + "_planks" if tile in ("spruce", "bamboo", "jungle") else tile


def worn(base, mossy, cracked, seed=0, scale=4):
    """Stone aged in stains, not block by block."""
    def of(x, y, z):
        n = smooth(x, y, z, scale, seed)
        return mossy if n > 0.3 else cracked if n < -0.45 else base
    return of


BRICKS = worn("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks")
RED = "stripped_mangrove_log"
DARK = "stripped_dark_oak_log"


# PLUM MOUNTAINS

def tea_pavilion():
    """Two roofs, open on all sides, its deck half over the void."""
    b = Build("tea_pavilion")
    b.clear(-6, 1, -6, 6, 12, 6)
    for x in range(-5, 6):
        for z in range(-5, 6):
            edge = max(abs(x), abs(z)) == 5
            b.put(x, 0, z, "dark_oak_planks" if edge else "spruce_planks" if (x + z) % 2 else "oak_planks")
    for x in (-5, 0, 5):
        for z in (-5, 0, 5):
            if x or z:
                b.log(x, 0, z, "dark_oak_log")
    for i in range(-5, 6):
        for x, z in ((i, 5), (5, i), (-5, i), (i, -5)):
            if z == -5 and abs(x) < 2:
                continue
            b.put(x, 1, z, "mangrove_fence")
    for x, z in ((5, 5), (-5, 5), (5, -5), (-5, -5), (2, -5), (-2, -5)):
        b.log(x, 1, z, RED)
        b.slab(x, 2, z, "deepslate_tile")
    b.frame(0, 0, 4, 4, 1, 5, RED, DARK, "dark_prismarine")
    b.roof(0, 0, 6, 6, 5, "deepslate_tile", "polished_blackstone", deepest=3)
    for i in range(-3, 4):
        for x, z, side in ((i, 3, "south"), (3, i, "east"), (-3, i, "west"), (i, -3, "north")):
            if abs(x) == abs(z):
                b.log(x, 8, z, RED)
            else:
                b.put(x, 8, z, "mangrove_trapdoor", facing=side, half="bottom", open=True)
    b.beam(-3, 3, 9, -3, -3, DARK), b.beam(-3, 3, 9, 3, 3, DARK), b.beam(-3, -3, 9, -3, 3, DARK), b.beam(3, 3, 9, -3, 3, DARK)
    b.roof(0, 0, 4, 4, 9, "deepslate_tile", "polished_blackstone", steep=3)
    b.chain(0, 7, 12, 0)
    b.lantern(0, 6, 0)
    # Tea for two, in front of the void
    for x in (-1, 0, 1):
        b.put(x, 1, 1, "dark_oak_trapdoor", facing="north", half="top", open=False)
    b.put(0, 2, 1, "flower_pot"), b.put(-1, 2, 1, "candle", candles=2, lit=True), b.put(1, 2, 1, "potted_pink_tulip")
    for x in (-2, 2):
        b.put(x, 1, 1, "red_carpet")
    b.put(0, 1, 3, "red_carpet"), b.put(0, 1, -1, "red_carpet")
    b.put(3, 1, -3, "decorated_pot", facing="north"), b.put(-3, 1, -3, "potted_cherry_sapling")
    b.chest(3, 1, -2, "west", "tea_pavilion", "barrel")
    b.save()


def plum_gate():
    """The gate at the foot of the stairs."""
    b = Build("plum_gate")
    b.clear(-3, 1, -1, 3, 6, 1)
    for x in range(-2, 3):
        for z in (-1, 0, 1):
            b.put(x, 0, z, BRICKS(x, 0, z))
    for x in (-4, 4):
        for z in (-1, 0, 1):
            b.put(x, 0, z, BRICKS(x, 0, z))
        b.put(x, 1, 0, "chiseled_stone_bricks")
        b.post(x, 2, 7, 0, RED)
        b.stairs(x, 1, 1, "stone_brick", "north"), b.stairs(x, 1, -1, "stone_brick", "south")
        b.stairs(x, 7, 1, "dark_prismarine", "north", "top"), b.stairs(x, 7, -1, "dark_prismarine", "south", "top")
    b.beam(-5, 5, 6, 0, 0, RED)
    for x in range(-3, 4):
        b.put(x, 7, 0, "dark_oak_planks" if abs(x) < 2 else "mangrove_fence")
    b.put(0, 7, 1, "dark_oak_trapdoor", facing="south", half="bottom", open=True)
    b.beam(-5, 5, 8, 0, 0, RED)
    b.lantern(-2, 5, 0), b.lantern(2, 5, 0)
    for x in range(-6, 7):
        end = abs(x) == 6
        for z, face in ((1, "north"), (-1, "south")):
            b.slab(x, 9 if end else 8, z * 2, "deepslate_tile", "bottom" if end else "top")
            b.stairs(x, 9, z, "deepslate_tile", face)
        b.put(x, 9, 0, "deepslate_tiles")
        b.slab(x, 10, 0, "polished_blackstone")
    for s in (-1, 1):
        b.put(s * 6, 10, 0, "polished_blackstone")
        b.stairs(s * 7, 10, 0, "polished_blackstone", "east" if s > 0 else "west")
    b.save()


def hill_shrine():
    b = Build("hill_shrine")
    b.clear(-7, 1, -7, 7, 13, 7)
    b.box(-7, 0, -7, 7, 0, 7, BRICKS)
    b.box(-4, 1, -5, 4, 1, 3, "polished_andesite")
    for x in range(-5, 6):
        for z, face in ((4, "north"), (-6, "south")):
            b.stairs(x, 1, z, "stone_brick", face)
    for z in range(-5, 4):
        b.stairs(5, 1, z, "stone_brick", "west"), b.stairs(-5, 1, z, "stone_brick", "east")
    b.frame(0, -1, 3, 3, 2, 6, RED, DARK, "dark_prismarine", every=6)
    for i in range(-2, 3):
        for y in (2, 3, 4, 5):
            for x, z in ((i, -4), (3, -1 + i), (-3, -1 + i)):
                if y in (3, 4) and i in (-1, 0, 1) and z != -4:
                    b.put(x, y, z, "white_stained_glass_pane")
                else:
                    b.put(x, y, z, "dark_oak_planks" if y == 2 else "white_terracotta")
    for x in (-2, 2):
        b.put(x, 5, 2, "mangrove_trapdoor", facing="north", half="top", open=False)
        b.put(x, 2, 2, "mangrove_fence")
    b.roof(0, -1, 5, 5, 6, "deepslate_tile", "polished_blackstone", steep=3)
    # Someone has been here since the mountains
    b.box(-1, 2, -3, 1, 2, -3, "polished_blackstone")
    b.put(0, 3, -3, "chiseled_tuff_bricks"), b.put(0, 4, -3, "chiseled_tuff"), b.put(0, 5, -3, "tuff_wall")
    b.put(-1, 3, -3, "red_candle", candles=3, lit=True), b.put(1, 3, -3, "red_candle", candles=2, lit=True)
    b.put(0, 2, -1, "red_carpet"), b.put(-2, 2, -3, "decorated_pot", facing="south"), b.put(2, 2, 0, "potted_cherry_sapling")
    b.chest(2, 2, -3, "west", "hill_shrine")
    b.lantern(0, 7, -1)
    b.chain(0, 8, 10, -1)
    # An urn of incense in the court
    b.put(0, 1, 6, "polished_blackstone_wall"), b.put(0, 2, 6, "campfire", facing="south", lit=True)
    for x, z in ((-6, 6), (6, 6), (-6, -6), (6, -6)):
        b.stone_lantern(x, 1, z)
    b.save()


# BAMBOO SEA

def herbalist_hut():
    """On stilts, with a veranda where the herbs dry."""
    b = Build("herbalist_hut", 3)
    b.clear(-7, 1, -6, 7, 13, 8)
    for x in (-5, -2, 2, 5):
        for z in (-5, -1, 3):
            b.post(x, 0, 2, z, "jungle_log")
    b.box(-5, 3, -5, 5, 3, 3, "bamboo_mosaic")
    for i in range(-5, 6):
        b.log(i, 3, 3, "stripped_bamboo_block", "x"), b.log(i, 3, -5, "stripped_bamboo_block", "x")
    # Steps up to it
    for i in range(3):
        for x in (-1, 0, 1):
            b.stairs(x, 3 - i, 4 + i, "bamboo_mosaic", "north")
            if i < 2:
                b.put(x, 2 - i, 4, "jungle_planks") if i == 0 else None
    # Walls round the room, open veranda in front
    for x in range(-4, 5):
        for z in range(-4, 1):
            if abs(x) == 4 or z in (-4, 0):
                corner = abs(x) == 4 and z in (-4, 0)
                for y in range(4, 8):
                    if corner:
                        b.log(x, y, z, "bamboo_block")
                    else:
                        b.put(x, y, z, "bamboo_planks" if y in (4, 7) else "bamboo_mosaic")
    for x in (-4, 4):
        b.post(x, 4, 7, 3, "bamboo_block")
        b.beam(x, x, 8, -4, 3, "stripped_bamboo_block")
    b.beam(-4, 4, 8, 3, 3, "stripped_bamboo_block"), b.beam(-4, 4, 8, -4, -4, "stripped_bamboo_block")
    b.put(0, 4, 0, "bamboo_door", facing="north", half="lower"), b.put(0, 5, 0, "bamboo_door", facing="north", half="upper")
    for x, z, side in ((-2, 0, "south"), (2, 0, "south"), (-4, -2, "west"), (4, -2, "east"), (0, -4, "north")):
        b.put(x, 5, z, "bamboo_trapdoor", facing=side, half="bottom", open=True), b.put(x, 6, z, "bamboo_trapdoor", facing=side, half="bottom", open=True)
    for x in range(-5, 6):
        if abs(x) > 1:
            b.put(x, 4, 3, "bamboo_fence") if abs(x) != 4 else None
    for z in (1, 2):
        b.put(-5, 4, z, "bamboo_fence"), b.put(5, 4, z, "bamboo_fence")
    # An old thatch, moss in stains
    b.roof(0, -1, 6, 6, 8, "spruce", "jungle", steep=4, finial=False)
    b.put(0, 15, -1, "jungle_slab", type="bottom"), b.put(0, 14, -1, "jungle_planks")
    for (x, y, z), (name, props, _) in list(b.blocks.items()):
        if y > 8 and name.endswith("spruce_stairs") and smooth(x, y, z, 3, 5) > 0.25 and not b.has(x, y + 1, z):
            b.put(x, y, z, "mossy_cobblestone_stairs", **props)
    # Inside
    b.put(-3, 4, -3, "ctdmod:mortar"), b.put(-3, 4, -2, "barrel", facing="up"), b.put(-3, 5, -2, "ctdmod:insect_jar")
    b.put(3, 4, -3, "green_bed", facing="north", part="head"), b.put(3, 4, -2, "green_bed", facing="north", part="foot")
    b.chest(1, 4, -3, "south", "herbalist_hut"), b.put(-1, 4, -3, "bookshelf"), b.put(-1, 5, -3, "potted_fern")
    b.put(-2, 4, -3, "bookshelf"), b.put(-2, 5, -3, "potted_red_mushroom")
    b.lantern(0, 7, -2), b.put(0, 8, -2, "stripped_jungle_wood")
    # Veranda and what grows under the eaves
    b.put(-3, 4, 1, "ctdmod:drying_rack", facing="south"), b.put(-2, 4, 1, "ctdmod:drying_rack", facing="south")
    b.put(3, 4, 1, "composter", level=5), b.put(4, 4, 2, "potted_azalea_bush"), b.put(2, 4, 1, "decorated_pot", facing="south")
    for x in (-6, -5, -4, 4, 5, 6):
        for z in (5, 6, 7):
            rim = z in (5, 7) or abs(x) in (4, 6)
            b.put(x, 0, z, "moss_block")
            b.put(x, 1, z, "jungle_slab" if rim else "rooted_dirt", **({"type": "bottom"} if rim else {}))
    for x in (-5, 5):
        b.put(x, 2, 6, "azalea")
    b.put(-7, 1, 2, "water_cauldron", level=3), b.put(7, 1, -2, "hay_block", axis="y"), b.put(7, 1, -1, "barrel", facing="up")
    b.save()


# CELESTIAL PEAKS

def meditation_platform():
    """The two halves of the world under who sits in the middle."""
    b = Build("meditation_platform")
    for x in range(-8, 9):
        for z in range(-8, 9):
            far = math.hypot(x, z)
            if far > 8.4:
                continue
            for y in range(1, 9):
                b.put(x, y, z, "air")
            if far > 7.4:
                b.put(x, 0, z, BRICKS(x, 0, z))
                if abs(x) > 1 and abs(z) > 1:
                    b.put(x, 1, z, "stone_brick_wall") if (x + z) % 2 else b.slab(x, 1, z, "stone_brick")
            elif far > 6.3:
                b.put(x, 0, z, "polished_andesite")
            else:
                r = 6.3
                dark = x > 0
                if math.hypot(x, z - r / 2) < r / 2:
                    dark = True
                if math.hypot(x, z + r / 2) < r / 2:
                    dark = False
                if math.hypot(x, z - r / 2) < 0.9:
                    dark = False
                if math.hypot(x, z + r / 2) < 0.9:
                    dark = True
                b.put(x, 0, z, "polished_blackstone" if dark else "calcite")
    for i, (x, z) in enumerate(((-5, -5), (5, -5), (-5, 5), (5, 5))):
        high = (7, 5, 6, 3)[i]
        b.put(x, 1, z, "chiseled_stone_bricks")
        for y in range(2, high):
            b.put(x, y, z, BRICKS(x, y, z))
        if i < 3:
            b.put(x, high, z, "chiseled_stone_bricks")
            for side, (dx, dz) in STEP.items():
                b.stairs(x + dx, high, z + dz, "stone_brick", OPPOSITE[side], "top")
            b.slab(x, high + 1, z, "deepslate_tile")
            sx = -1 if x > 0 else 1
            b.chain(x + sx, high - 2, high - 1, z), b.lantern(x + sx, high - 3, z)
        else:
            b.slab(x, high, z, "mossy_stone_brick")
            b.put(x - 1, 1, z + 1, "cracked_stone_bricks"), b.slab(x - 2, 1, z, "stone_brick")
    b.put(0, 1, 0, "cyan_carpet")
    b.put(0, 1, -2, "polished_blackstone_wall"), b.put(0, 2, -2, "campfire", facing="south", lit=True)
    b.put(-1, 1, -2, "white_candle", candles=3, lit=True), b.put(1, 1, -2, "black_candle", candles=3, lit=True)
    b.chest(0, 1, -5, "south", "meditation_platform")
    b.save()


ISLAND_ROCK = ("deepslate", "tuff", "stone", "andesite")


def sky_temple():
    """A temple that broke away with its hill, long ago."""
    b = Build("sky_temple", 9)
    ground, wide = 22, 21
    tops = {}
    for x in range(-wide, wide + 1):
        for z in range(-wide, wide + 1):
            angle = math.atan2(z, x)
            r = wide * (0.86 + 0.07 * math.sin(3 * angle + 1) + 0.06 * math.sin(5 * angle))
            far = math.hypot(x, z) / r
            if far >= 1:
                continue
            top = ground + (round(1.6 * smooth(x, 0, z, 7, 2)) if far > 0.72 else 0) - (1 if far > 0.93 else 0)
            deep = (1 - far) ** 0.85 * 19 + 9 * smooth(x, 0, z, 4, 3) * (1 - far) + 2 + 2.5 * max(0, smooth(x, 0, z, 2, 13))
            low = max(0, round(top - deep))
            tops[x, z] = top
            for y in range(low, top + 1):
                tone = 3.4 * (y - low + 1) / (deep + 1) + 0.9 * smooth(x, y * 0.5, z, 5, 4)
                b.put(x, y, z, ("grass_block" if smooth(x, 0, z, 5, 6) < 0.2 else "moss_block") if y == top else "dirt" if y == top - 1 else ISLAND_ROCK[max(0, min(3, int(tone)))])
            if far > 0.9 and b.chance.random() < 0.16:
                for down in range(1, b.chance.randrange(3, 9)):
                    if low - down >= 0:
                        b.put(x, low - down, z, "ctdmod:cloud_pine_needles", persistent=True, distance=1)
    fallen = lambda x, y, z: smooth(x, y, z, 5, 11) + (x - 2) * 0.09 + (y - ground - 9) * 0.03 > 0.35
    # The court, its paving taken back by the grass
    for x in range(-3, 4):
        for z in range(5, 20):
            if (x, z) in tops and smooth(x, 0, z, 3, 8) < 0.35:
                b.put(x, tops[x, z], z, BRICKS(x, 1, z))
    for i, z in enumerate((9, 13, 17)):
        for x in (-5, 5):
            if (x, z) not in tops:
                continue
            y, high = tops[x, z], (6, 3, 7, 1, 2, 5)[2 * i + (x > 0)]
            b.put(x, y + 1, z, "chiseled_stone_bricks")
            for up in range(2, high + 1):
                b.put(x, y + up, z, "quartz_pillar" if up % 4 else "chiseled_quartz_block", **({"axis": "y"} if up % 4 else {}))
            if high > 5:
                b.put(x, y + high + 1, z, "chiseled_stone_bricks"), b.lantern(x, y + high + 2, z, hanging=False)
            elif high < 3:
                # The rest of it lies next to its foot
                for k in range(4):
                    b.soft(x + (1 if x > 0 else -1), y + 1, z - 1 + k, "quartz_pillar", axis="z")
    # Terrace
    g = ground
    b.box(-9, g, -13, 9, g + 1, 4, lambda x, y, z: BRICKS(x, y, z))
    for x in range(-3, 4):
        b.stairs(x, g + 1, 5, "stone_brick", "north")
    b.box(-8, g + 2, -12, 8, g + 2, 3, lambda x, y, z: "polished_andesite" if smooth(x, 0, z, 4, 12) < 0.4 else "mossy_cobblestone")
    for x in range(-3, 4):
        b.stairs(x, g + 2, 4, "stone_brick", "north")
    b.clear(-8, g + 3, -12, 8, g + 18, 3)
    # Hall: 13 by 9
    def pillar(x, z):
        broken = fallen(x, g + 9, z)
        high = 3 + b.chance.randrange(3) if broken else 7
        b.put(x, g + 3, z, "chiseled_stone_bricks")
        b.post(x, g + 4, g + 2 + high, z, RED)
        return broken
    standing = {(x, z): not pillar(x, z) for x in (-6, -2, 2, 6) for z in (-9, -5, 0)}
    for x in range(-6, 7):
        for z in (-9, 0):
            if not fallen(x, g + 9, z):
                b.log(x, g + 10, z, DARK, "x")
                if x % 2:
                    b.stairs(x, g + 9, z + (1 if z == 0 else -1), "dark_prismarine", "north" if z == 0 else "south", "top")
        for y in range(g + 3, g + 9):
            if not fallen(x + 3, y + 4, -9) and not b.has(x, y, -9):
                b.put(x, y, -9, "white_terracotta" if y > g + 3 else "dark_oak_planks")
    for z in range(-9, 1):
        for x in (-6, 6):
            if not fallen(x, g + 9, z):
                b.log(x, g + 10, z, DARK, "z")
            for y in range(g + 3, g + 9):
                if z < -4 and not fallen(x + 2, y + 3, z) and not b.has(x, y, z):
                    b.put(x, y, z, "white_terracotta" if y > g + 3 else "dark_oak_planks")
    b.roof(0, -5, 9, 7, g + 10, "deepslate_tile", "polished_blackstone", steep=4, ruin=fallen, finial=False)
    # What fell
    for _ in range(46):
        x, z = b.chance.randrange(0, 9), b.chance.randrange(-11, 3)
        y = g + 3
        while b.has(x, y, z) and y < g + 6:
            y += 1
        name = b.chance.choice(("deepslate_tiles", "deepslate_tile_slab", "cracked_deepslate_tiles", "deepslate_tile_slab", "mossy_cobblestone"))
        if y < g + 5:
            b.put(x, y, z, name, **({"type": "bottom"} if name.endswith("slab") else {}))
    # The one who sat here, broken at the waist, still lit
    b.box(-2, g + 3, -8, 2, g + 3, -7, "polished_blackstone")
    b.put(-1, g + 4, -8, "calcite"), b.put(0, g + 4, -8, "calcite"), b.put(1, g + 4, -8, "calcite"), b.put(0, g + 5, -8, "calcite"), b.put(-1, g + 5, -8, "calcite")
    b.stairs(1, g + 5, -8, "quartz", "west"), b.put(0, g + 6, -8, "chiseled_quartz_block")
    b.put(-2, g + 4, -7, "white_candle", candles=4, lit=True), b.put(2, g + 4, -7, "white_candle", candles=3, lit=True)
    b.chest(0, g + 4, -7, "south", "sky_temple")
    # The great bell
    b.put(-7, g + 3, 1, "stone_brick_wall"), b.put(-4, g + 3, 1, "stone_brick_wall")
    for x in (-7, -4):
        b.post(x, g + 4, g + 5, 1, DARK)
    b.beam(-7, -4, g + 6, 1, 1, DARK)
    b.put(-5, g + 5, 1, "bell", attachment="ceiling", facing="south")
    for x, z, high in ((-13, 5, 7), (13, 8, 6), (-11, -14, 8), (12, -11, 6), (15, -2, 5)):
        if (x, z) in tops:
            b.pine(x, tops[x, z] + 1, z, high)
    for (x, z), y in tops.items():
        if not b.has(x, y + 1, z) and b.blocks[x, y, z][0] in ("minecraft:grass_block", "minecraft:moss_block"):
            n = b.chance.random()
            if n < 0.3:
                b.put(x, y + 1, z, "short_grass" if n < 0.17 else "fern" if n < 0.24 else "azalea" if n < 0.27 else "oxeye_daisy")
    b.save()


# EMBER VALLEY

def hot_spring_inn():
    """Two floors behind, a steaming pool in front. Its first layer is under the ground."""
    b = Build("hot_spring_inn", 4)
    b.clear(-12, 2, -12, 12, 20, 12)
    b.box(-10, 0, -11, 10, 0, 1, "cobblestone")
    b.box(-10, 1, -11, 10, 1, 1, BRICKS)
    b.box(-9, 2, -10, 9, 2, 0, lambda x, y, z: "spruce_planks")
    for x in range(-2, 3):
        b.stairs(x, 2, 1, "stone_brick", "north")
    # Ground floor
    def walls(hx, z0, z1, y0, y1, door):
        for x in range(-hx, hx + 1):
            for z in range(z0, z1 + 1):
                if abs(x) != hx and z not in (z0, z1):
                    continue
                along = z if abs(x) == hx else x
                post = (abs(x) == hx and z in (z0, z1)) or (along % 4 == 0 if abs(x) != hx else (z - z0) % 4 == 0)
                for y in range(y0, y1 + 1):
                    if post:
                        b.log(x, y, z, "dark_oak_log")
                    elif y == y0 or y == y1:
                        b.put(x, y, z, "dark_oak_planks" if y == y0 else "white_terracotta")
                    else:
                        b.put(x, y, z, "white_stained_glass_pane" if along % 4 == 2 else "white_terracotta")
                if z == z1 and door and abs(x) in (1, 2, 3) and abs(x) < 3:
                    for y in range(y0, y1):
                        b.put(x, y, z, "air")
    walls(8, -9, -2, 3, 6, True)
    for x in (-1, 0, 1):
        for y in (3, 4, 5):
            b.put(x, y, -2, "air")
        b.put(x, 5, -2, "red_wool" if x else "white_wool")
    # Veranda
    for x in range(-9, 10, 3):
        b.post(x, 3, 6, 0, RED)
    b.beam(-9, 9, 7, 0, 0, DARK)
    for x in range(-9, 10):
        if abs(x) > 2 and x % 3:
            b.put(x, 3, 0, "dark_oak_fence")
        if x % 3 == 1:
            b.stairs(x, 6, 1, "dark_prismarine", "north", "top")
    for x in (-9, 9):
        for z in range(-10, 0):
            b.log(x, 7, z, DARK, "z")
    b.beam(-9, 9, 7, -10, -10, DARK)
    b.roof(0, -5, 11, 7, 7, "deepslate_tile", "polished_blackstone", deepest=3)
    # Upper floor
    b.box(-7, 8, -8, 7, 8, -2, "spruce_planks")
    for x in range(-7, 8):
        for z in (-9, -8, -2, -1):
            pass
    walls(6, -8, -3, 9, 12, False)
    b.box(-6, 8, -8, 6, 8, -3, "spruce_planks")
    b.beam(-6, 6, 13, -3, -3, DARK), b.beam(-6, 6, 13, -8, -8, DARK)
    for x in (-6, 6):
        b.beam(x, x, 13, -8, -3, DARK)
    b.roof(0, -5, 8, 5, 13, "deepslate_tile", "polished_blackstone", steep=3)
    for x in range(-6, 7):
        for z in (-6, -5):
            if not b.has(x, 13, z):
                b.put(x, 13, z, "air")
    # Inside, below: the counter, the hearth, the stairs
    for x in range(-6, -2):
        b.put(x, 3, -5, "dark_oak_planks"), b.put(x, 4, -5, "spruce_slab", type="bottom")
    b.put(-6, 3, -8, "barrel", facing="up"), b.put(-5, 3, -8, "barrel", facing="south"), b.put(-5, 4, -8, "decorated_pot", facing="south")
    b.put(-3, 3, -8, "smoker", facing="south"), b.put(-4, 3, -8, "water_cauldron", level=3)
    b.chest(-7, 3, -8, "east", "hot_spring_inn")
    for i in range(5):
        x = 2 + i
        b.box(x, 3, -8, x, 8 + 2, -8, "air") if i < 5 else None
        b.stairs(x, 3 + i, -8, "spruce", "east")
        for y in range(3, 3 + i):
            b.put(x, y, -8, "spruce_planks")
        b.put(x, 8, -8, "air")
    b.stairs(6, 7, -8, "spruce", "east"), b.put(7, 8, -8, "spruce_planks"), b.put(6, 8, -7, "spruce_planks")
    for x, z in ((3, -4), (6, -4)):
        b.put(x, 3, z, "spruce_trapdoor", facing="north", half="top", open=False), b.put(x, 4, z, "candle", candles=2, lit=True)
        for dx in (-1, 1):
            b.put(x + dx, 3, z, "red_carpet")
    b.lantern(-4, 7, -4), b.lantern(4, 7, -4), b.lantern(0, 7, -6)
    # Above: three rooms
    for x in (-2, 2):
        for y in (9, 10, 11, 12):
            for z in (-7, -6):
                b.put(x, y, z, "white_terracotta" if y > 9 else "dark_oak_planks")
    for x, colour in ((-4, "red"), (0, "orange")):
        b.put(x, 9, -7, f"{colour}_bed", facing="north", part="head"), b.put(x, 9, -6, f"{colour}_bed", facing="north", part="foot")
        b.put(x + 1, 9, -7, "potted_dead_bush" if x else "potted_red_tulip")
    for x in (-4, 0, 4):
        b.lantern(x, 12, -5), b.put(x, 13, -5, "dark_oak_planks")
    # The pool: a rim of pale stones, water over the hot ones, rocks and a maple
    for x in range(-11, 12):
        for z in range(2, 13):
            far = math.hypot((x - 1) / 9.2, (z - 7.4) / 4.6) + 0.09 * math.sin(3 * math.atan2(z - 7, x - 1))
            if far < 0.86:
                b.put(x, 0, z, "ctdmod:hot_spring_stone"), b.put(x, 1, z, "water", level=0)
            elif far < 1.06:
                b.put(x, 0, z, "stone"), b.put(x, 1, z, "calcite" if b.chance.random() < 0.6 else "smooth_quartz")
                n = smooth(x, 0, z, 3, 20)
                if n > 0.15 and z > 3:
                    b.put(x, 2, z, "tuff" if n < 0.45 else "andesite")
                    if n > 0.55:
                        b.slab(x, 3, z, "andesite")
            else:
                b.put(x, 0, z, "dirt"), b.put(x, 1, z, "spruce_planks" if abs(x) < 3 and z < 5 else "smooth_sandstone" if (x * 7 + z * 3) % 5 == 0 else "grass_block")
    for x in range(-1, 2):
        b.put(x, 1, 2, "stone_bricks"), b.put(x, 1, 3, "smooth_quartz")
    # A screen of bamboo round it
    for z in range(2, 13):
        for x in (-12, 12):
            b.put(x, 0, z, "cobblestone"), b.put(x, 1, z, "stone_bricks"), b.put(x, 2, z, "bamboo_planks"), b.put(x, 3, z, "bamboo_fence")
            if z in (2, 7, 12):
                b.post(x, 2, 4, z, DARK), b.lantern(x, 5, z, hanging=False)
    b.pine(-9, 2, 11, 6, "ctdmod:red_maple_leaves", "dark_oak_log")
    b.stone_lantern(9, 2, 3), b.stone_lantern(-9, 2, 3)
    b.save()


def old_forge():
    """Nobody has struck here for a long time. The coals still are not cold."""
    b = Build("old_forge", 6)
    fallen = lambda x, y, z: smooth(x, y, z, 4, 31) + (x + 1) * 0.10 + (z - 1) * 0.04 > 0.4
    stone = worn("deepslate_bricks", "cobbled_deepslate", "cracked_deepslate_bricks", 14)
    b.clear(-8, 2, -7, 8, 14, 7)
    b.box(-7, 0, -6, 7, 0, 6, "cobblestone")
    b.box(-7, 1, -6, 7, 1, 6, lambda x, y, z: "polished_blackstone_bricks" if max(abs(x) / 7, abs(z) / 6) == 1 else "coarse_dirt" if smooth(x, 0, z, 3, 15) > 0.4 else "polished_tuff" if smooth(x, 0, z, 3, 15) > -0.3 else "tuff")
    for x in range(-6, 7):
        for z in range(-5, 6):
            side = abs(x) == 6 or z == -5
            if not side and z != 5:
                continue
            post = (abs(x) == 6 and z in (-5, 0, 5)) or (z == -5 and x in (-2, 2)) or (z == 5 and x in (-2, 2))
            high = 6 if not fallen(x, 7, z) else 2 + round(2 + 2 * smooth(x, 0, z, 3, 16))
            for y in range(2, high + 1):
                if post:
                    b.log(x, y, z, "dark_oak_log")
                elif side:
                    if y in (4, 5) and (z if abs(x) == 6 else x) % 5 == 3 and high == 6:
                        b.put(x, y, z, "iron_bars")
                    else:
                        b.put(x, y, z, stone(x, y, z))
            if high == 6 and (side or z == 5):
                b.log(x, 7, z, DARK, "z" if abs(x) == 6 else "x")
    b.roof(0, 0, 8, 7, 7, "mud_brick", "polished_blackstone", ruin=fallen, finial=False)
    for x in (-2, 2):
        for z in range(-4, 5):
            if not fallen(x, 6, z):
                b.log(x, 7, z, "dark_oak_log", "z")
    # The hearth and its chimney, that still stand
    for y in range(2, 16):
        r = 2 if y < 6 else 1
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if y > 5 and x == 0 and z == 0:
                    b.put(-4 + x, y, -4 + z + 1, "air")
                elif not (y in (3, 4) and z == r and abs(x) < 2) and not (y in (3, 4, 5) and abs(x) < 2 and z > -r):
                    n = smooth(x, y, z, 3, 17)
                    b.put(-4 + x, y, -4 + z + (0 if y < 6 else 1), "bricks" if n > -0.2 else "polished_blackstone_bricks" if n > -0.6 else "mud_bricks")
    for x in (-5, -4, -3):
        b.put(x, 2, -3, "magma_block")
        b.put(x, 2, -4, "magma_block")
    b.put(-4, 1, -3, "netherrack"), b.put(-4, 16, -3, "air")
    for side, (dx, dz) in STEP.items():
        b.stairs(-4 + 2 * dx, 14, -3 + 2 * dz, "brick", OPPOSITE[side], "top")
    # Tools left where they were
    b.put(-1, 2, -1, "damaged_anvil", facing="east"), b.log(-1, 1, -1, "dark_oak_log")
    b.put(1, 2, -4, "blast_furnace", facing="south"), b.put(2, 2, -4, "smithing_table"), b.put(3, 2, -4, "grindstone", face="floor", facing="south")
    b.put(-1, 2, -4, "water_cauldron", level=1), b.put(-5, 2, 2, "barrel", facing="up"), b.put(-5, 2, 3, "barrel", facing="east")
    b.chest(-5, 2, 1, "east", "old_forge")
    for x, y in ((0, 6), (1, 5), (-1, 5)):
        if not b.has(x, 7, 0):
            b.log(x, 7, 0, "dark_oak_log", "x")
        b.chain(x, y, 6, 0)
    for _ in range(40):
        x, z = b.chance.randrange(1, 8), b.chance.randrange(-4, 7)
        if not b.has(x, 2, z) or b.chance.random() < 0.2 and not b.has(x, 3, z):
            y = 3 if b.has(x, 2, z) else 2
            name = b.chance.choice(("mud_bricks", "mud_brick_slab", "cobbled_deepslate_slab", "cobbled_deepslate", "gravel", "mud_brick_slab"))
            b.put(x, y, z, name, **({"type": "bottom"} if name.endswith("slab") else {}))
    # The last work: a blade as long as a man is tall, never finished
    b.put(4, 2, 1, "polished_blackstone"), b.put(5, 2, 1, "polished_blackstone")
    for i in range(5):
        b.put(3 + i, 3, 1, "smooth_stone_slab" if i < 4 else "polished_blackstone_slab", type="bottom")
    b.save()


# DEMONIC WASTES

def curve(b, points, thick, thin, name):
    """A horn along a bent line. points: from, bend, to"""
    (ax, ay, az), (bx, by, bz), (cx, cy, cz) = points
    for i in range(121):
        t = i / 120
        x, y, z = ((1 - t) ** 2 * p + 2 * t * (1 - t) * q + t * t * r for p, q, r in ((ax, bx, cx), (ay, by, cy), (az, bz, cz)))
        r = thick + (thin - thick) * t
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                for dz in range(-2, 3):
                    if math.sqrt(dx * dx + dy * dy + dz * dz) <= r and y + dy >= 0:
                        one = name(round(x + dx), round(y + dy), round(z + dz))
                        b.put(x + dx, y + dy, z + dz, one, **({"axis": "y"} if one in ("bone_block", "basalt") else {}))


def blood_altar():
    """Three rings, six horns, and what they feed. Its first layer is under the ground."""
    b = Build("blood_altar", 8)
    black = worn("polished_blackstone_bricks", "blackstone", "cracked_polished_blackstone_bricks", 21, 3)
    for x in range(-11, 12):
        for z in range(-11, 12):
            far = math.hypot(x, z)
            if far > 11 or far > 9.6 and smooth(x, 0, z, 3, 22) > 0.1:
                continue
            for y in range(2, 17):
                b.put(x, y, z, "air")
            b.put(x, 0, z, "blackstone")
            # Blood runs from the middle to the outer ring, lit from under
            channel = (x == 0 or z == 0) and 2 < far < 9 or 8.4 < far < 9.4 and smooth(x, 0, z, 4, 23) < 0.35
            level = 1 if far > 7.5 else 2 if far > 4.6 else 3
            for y in range(1, level):
                b.put(x, y, z, "blackstone")
            if channel:
                b.put(x, level - 1, z, "shroomlight")
                b.put(x, level, z, "red_stained_glass")
            else:
                b.put(x, level, z, "crimson_nylium" if far > 9.6 else black(x, level, z))
    for x in range(-8, 9):
        for z in range(-8, 9):
            far = math.hypot(x, z)
            for edge, level in ((7.5, 2), (4.6, 3)):
                if edge - 0.9 < far <= edge and x and z and (abs(x) + abs(z)) % 3 == 0 and abs(x) != 0:
                    b.slab(x, level + 1, z, "polished_blackstone_brick") if smooth(x, 0, z, 2, 24) > 0.2 else None
    for i in range(6):
        a = math.pi / 6 + i * math.pi / 3
        c, s = math.cos(a), math.sin(a)
        curve(b, ((c * 9, 1, s * 9), (c * 12, 9, s * 12), (c * 4.6, 14 - i % 2, s * 4.6)), 1.25, 0.5,
              lambda x, y, z: "bone_block" if y > 10 else "blackstone" if smooth(x, y, z, 3, 25) > -0.2 else "basalt")
        b.put(c * 6.4, 3, s * 6.4, "soul_campfire" if i % 2 else "red_candle", **({"lit": True} if i % 2 else {"candles": 4, "lit": True}))
    # What they feed: a heart of blood, held in the air
    for x in range(-2, 3):
        for y in range(-2, 3):
            for z in range(-2, 3):
                far = math.sqrt(x * x + y * y + z * z)
                if far < 2.4:
                    b.put(x, 10 + y, z, "shroomlight" if far < 1.1 else "red_stained_glass" if smooth(x, y, z, 1.5, 26) > -0.3 else "red_nether_bricks")
    b.chain(0, 6, 7, 0)
    b.box(-1, 4, -1, 1, 4, 1, "polished_blackstone")
    b.put(0, 4, 0, "chiseled_polished_blackstone"), b.put(0, 5, 0, "lodestone")
    for x, z in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        b.put(x, 5, z, "skeleton_skull", rotation={(-1, -1): 14, (1, -1): 2, (-1, 1): 10, (1, 1): 6}[x, z])
    b.chest(0, 4, 2, "south", "blood_altar")
    b.put(0, 3, 2, "polished_blackstone")
    b.save()


METAL = ("polished_diorite", "smooth_stone", "polished_andesite", "andesite")
SUNK = 4


def sword(name, seed, long, wide, lean, broken=False, guard="waxed_weathered_cut_copper"):
    """Driven into the ground by someone much taller than we are. It stands in SUNK blocks of earth."""
    b = Build(name, seed)
    sin, cos = math.sin(lean), math.cos(lean)
    blade = long * 0.7
    snapped = blade * 0.62
    reach = math.ceil(abs(sin) * long + 2 * wide + 5)
    for x in range(-reach, reach + 1):
        for y in range(0, math.ceil(long * cos + wide) + 3):
            along, across = x * sin + y * cos, x * cos - y * sin
            side = abs(across)
            for z in (-1, 0, 1):
                if along < blade:
                    if broken and along > snapped + 2.5 * smooth(across * 2, 0, 0, 2, seed) or side > wide or z and side > wide - 1.4:
                        continue
                    n = smooth(across, along, 0, 5, seed)
                    b.put(x, y, z, "waxed_oxidized_cut_copper" if n > 0.6 else "polished_diorite" if side > wide - 1 else "andesite" if side < 0.6 else "smooth_stone" if n < 0 else "polished_andesite")
                elif broken:
                    continue
                elif along < blade + 2.2 + 0.05 * side * side:
                    if along > blade + 0.05 * side * side and side < 2 * wide + 1.5:
                        b.put(x, y, z, guard)
                elif along < long - 1.5:
                    if side < (1 if wide > 2 else 0.6) and (z == 0 or wide > 2 and side < 0.6):
                        b.put(x, y, z, "red_nether_bricks" if int(along) // 2 % 2 else "stripped_crimson_hyphae")
                elif math.hypot(side, along - long, z) < (1.8 if wide > 2 else 1.2):
                    b.put(x, y, z, guard)
    if not broken:
        x, y = round(blade * sin + (2 * wide + 0.6) * cos), round(blade * cos - (2 * wide + 0.6) * sin)
        while not b.has(x, y, 0) and y > 0:
            y += 1 if b.has(x, y + 1, 0) else -1
        for down in range(1, 6):
            b.soft(x, y - down, 0, "chain", axis="y")
    b.save()


def torn_banner():
    b = Build("torn_banner", 12)
    for y in range(0, 15):
        b.put(round(y * 0.12), y, 0, "stripped_dark_oak_wood", axis="y")
    b.beam(-2, 5, 14, 0, 0, "stripped_dark_oak_log")
    for x in range(-2, 6):
        for down in range(1, 8 - round(2.4 * smooth(x, 0, 0, 1.4, 30)) - abs(x - 1) // 2):
            if smooth(x, down, 0, 2, 31) < 0.6:
                b.soft(x, 14 - down, 0, "red_wool" if 2 < down < 6 and abs(x - 1.5) < 1.6 else "black_wool")
    b.put(1, 15, 0, "polished_blackstone_wall"), b.put(1, 16, 0, "wither_skeleton_skull", rotation=0)
    b.save()


def fallen_mound():
    """Those who stayed: ribs, skulls, and what one of them carried."""
    b = Build("fallen_mound", 13)
    for x in range(-5, 6):
        for z in range(-5, 6):
            far = math.hypot(x, z * 1.1)
            top = SUNK + round(2.4 * (1 - far / 5.5) + 0.7 * smooth(x, 0, z, 2, 33))
            for y in range(0, top + 1):
                if far < 5:
                    b.put(x, y, z, "soul_soil" if smooth(x, y, z, 2, 34) < 0.2 else "coarse_dirt")
    for i in range(3):
        z = -3 + 3 * i
        for s in (-1, 1):
            curve(b, ((s, SUNK + 1, z), (s * 5, SUNK + 5, z), (s * 1.6, SUNK + 6, z + 0.4)), 0.4, 0.4, lambda x, y, z: "bone_block")
    for x, z, turn in ((3, 4, 5), (-3, 3, 11), (4, -2, 3)):
        y = SUNK + 4
        while not b.has(x, y - 1, z) and y > 1:
            y -= 1
        b.put(x, y, z, "skeleton_skull", rotation=turn)
    b.chest(0, SUNK, 0, "south", "battlefield")
    b.save()


# WHERE THEY ARE

LANDS = {
    "plum_mountains": {"tea_pavilion": ("cliff", ("tea_pavilion",)), "hill_stairway": ("stairway", ("plum_gate", "hill_shrine"))},
    "bamboo_sea": {"herbalist_hut": ("flat", ("herbalist_hut",)), "rope_bridge": ("rope_bridge", ())},
    "celestial_peaks": {"meditation_platform": ("pillar", ("meditation_platform",)), "sky_temple": ("sky", ("sky_temple",)), "chain_bridge": ("chain_bridge", ())},
    "ember_valley": {"hot_spring_inn": ("flat", ("hot_spring_inn",), 1), "old_forge": ("flat", ("old_forge",), 1)},
    "demonic_wastes": {"blood_altar": ("flat", ("blood_altar",), 1), "battlefield": ("scatter", ("great_sword", "leaning_sword", "broken_sword", "torn_banner", "fallen_mound"), SUNK)},
}


def write(path, content):
    path = DATA / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2) + "\n")


def places():
    for i, (land, builds) in enumerate(LANDS.items()):
        for name, (site, templates, *sink) in builds.items():
            write(f"worldgen/structure/{name}", {
                "type": "ctdmod:landmark", "biomes": [f"ctdmod:{land}"], "step": "surface_structures", "spawn_overrides": {},
                "terrain_adaptation": "beard_thin" if site == "flat" else "none", "site": site,
                "templates": [f"ctdmod:land/{one}" for one in templates], "sink": sink[0] if sink else 0})
        write(f"worldgen/structure_set/{land}", {
            "structures": [{"structure": f"ctdmod:{name}", "weight": 1} for name in builds],
            "placement": {"type": "minecraft:random_spread", "spacing": 13, "separation": 6, "salt": 2417001 + 7919 * i}})


def loot():
    def some(name, weight, low=1, high=1):
        return {"type": "minecraft:item", "name": name if ":" in name else f"ctdmod:{name}", "weight": weight,
                **({"functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]} if high > 1 else {})}
    scroll = {"type": "minecraft:item", "name": "ctdmod:recipe_scroll", "weight": 1, "functions": [{"function": "ctdmod:random_recipe", "min_rank": 1, "max_rank": 2}]}
    chests = {
        "tea_pavilion": ((3, 5), some("spirit_tea_leaves", 6, 2, 5), some("spirit_tea_seeds", 4, 1, 3), some("spirit_honey", 2), some("spirit_dew_grass", 4, 1, 3), some("minecraft:paper", 3, 2, 5)),
        "hill_shrine": ((3, 5), some("spirit_peach", 3, 1, 2), some("ginseng", 4, 1, 3), some("spirit_crystal", 3, 1, 3), some("peach_pit", 2), some("minecraft:red_candle", 3, 1, 4), scroll),
        "herbalist_hut": ((4, 7), some("ginseng_seeds", 4, 1, 3), some("spirit_dew_grass_seeds", 4, 1, 3), some("spirit_tea_seeds", 3, 1, 2), some("jade_vial", 4, 1, 4), some("heartbreak_grass", 2, 1, 2), some("herbalist_manual", 1), scroll),
        "meditation_platform": ((3, 4), some("spirit_crystal", 5, 2, 4), some("qi_recovery_pill", 3, 1, 2), some("accumulation_pill", 1), some("thunder_essence_fruit", 2)),
        "sky_temple": ((5, 8), some("spirit_crystal", 6, 3, 7), some("ice_soul_flower", 3, 1, 2), some("thunder_essence_fruit", 3, 1, 2), some("purifying_pill", 2), some("accumulation_pill", 2, 1, 2), some("minecraft:gold_ingot", 4, 2, 6), scroll),
        "hot_spring_inn": ((4, 6), some("jade_bread", 5, 1, 4), some("spirit_honey", 3, 1, 2), some("healing_pill", 3, 1, 3), some("millennial_ginger", 3, 1, 2), some("minecraft:gold_nugget", 5, 3, 12), some("spirit_tea_leaves", 3, 1, 4)),
        "old_forge": ((4, 7), some("minecraft:iron_ingot", 6, 2, 7), some("minecraft:coal", 5, 3, 9), some("void_stone", 1), some("minecraft:diamond", 1), some("spirit_crystal", 2, 1, 3), some("minecraft:gold_ingot", 3, 1, 4)),
        "blood_altar": ((4, 6), some("primordial_blood_ginger", 3, 1, 2), some("blood_lingzhi", 3, 1, 2), some("toxic_sludge", 4, 1, 3), some("spirit_crystal", 4, 2, 5), some("hundred_venoms_pill", 1), some("minecraft:bone", 4, 2, 6), scroll),
        "battlefield": ((4, 6), some("spirit_crystal", 5, 2, 5), some("healing_pill", 3, 1, 3), some("minecraft:iron_ingot", 4, 2, 6), some("minecraft:bone", 5, 2, 7), some("shadow_pill", 1), some("minecraft:gold_ingot", 3, 1, 4)),
    }
    for name, ((low, high), *entries) in chests.items():
        write(f"loot_table/chests/land/{name}", {"type": "minecraft:chest", "random_sequence": f"ctdmod:chests/land/{name}", "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": low, "max": high}, "bonus_rolls": 0, "entries": entries}]})


if __name__ == "__main__":
    tea_pavilion(), plum_gate(), hill_shrine(), herbalist_hut(), meditation_platform(), sky_temple(), hot_spring_inn(), old_forge(), blood_altar()
    sword("great_sword", 40, 44, 3.2, 0.14), sword("leaning_sword", 41, 27, 1.7, -0.32, guard="polished_blackstone"), sword("broken_sword", 42, 34, 2.4, 0.2, broken=True)
    torn_banner(), fallen_mound()
    places(), loot()
