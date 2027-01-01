"""
Everything the game reads about the blocks of the murim villages, but their textures: models, states, loot, recipes, tags.
The names are in the lang files, and the blocks themselves in CTDMurim.

    python tools/village/murim/blocks.py            (plain Python)
"""
import json
import math
import pathlib

ROOT = pathlib.Path(__file__).parents[3] / "src/main/resources"
ASSETS, DATA, TAGS = ROOT / "assets/ctdmod", ROOT / "data/ctdmod", ROOT / "data/minecraft/tags"
TEX = "ctdmod:block/murim/"
MODEL = "ctdmod:block/murim/"
CLOTHS = {"red": "red", "blue": "blue", "green": "green", "ochre": "yellow"}  # and the wool each is made of
SIGNS = {"inn": "glass_bottle", "tea": "bowl", "apothecary": "brown_mushroom", "forge": "iron_ingot", "escort": "leather", "treasure": "gold_ingot", "dojo": "stick"}
SECTS = ("mont_hua", "wudang", "shaolin", "peng", "yang", "tang", "taoistes", "namgung", "dongying")
# What eight tiles are made from, around what gives them their colour
ROOFS = {"gray": ("minecraft:brick", "gray_dye"), "brown": ("minecraft:brick", "brown_dye"), "snowy": ("gray_roof_tiles", "snow_block", "gray"), "black": ("minecraft:brick", "black_dye")}
WOODS = {"murim": "brown_dye", "lacquer": "red_dye"}
# Turn of a model that looks to the east
TURN = {"east": 0, "south": 90, "west": 180, "north": 270}
# Of the pictures with holes
CUTOUT = {"render_type": "minecraft:cutout"}
SIDES = ("down", "up", "north", "south", "west", "east")


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(data if isinstance(data, str) else json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def model(name, textures=None, elements=None, parent="minecraft:block/block", **more):
    data = {"parent": parent}
    if textures:
        data["textures"] = {k: v if ":" in v else TEX + v for k, v in textures.items()}
    if elements:
        data["elements"] = elements
    write(ASSETS / f"models/block/murim/{name}.json", data | more)


def states(name, data):
    write(ASSETS / f"blockstates/{name}.json", data)


def variants(name, table):
    states(name, {"variants": table})


def at(name, turn=0, x=0):
    return {"model": MODEL + name} | ({"x": x} if x else {}) | ({"y": turn % 360} if turn % 360 else {})


def item(name, parent=None, flat=None, **more):
    data = {"parent": "minecraft:item/generated", "textures": {"layer0": flat}} if flat else {"parent": MODEL + (parent or name)}
    write(ASSETS / f"models/item/{name}.json", data | more)


def box(a, b, texture, only=SIDES, uv=None, turn=None, cull=True):
    """uv and turn: of the sides that need their own."""
    faces = {}
    edge = {"down": a[1] == 0, "up": b[1] == 16, "north": a[2] == 0, "south": b[2] == 16, "west": a[0] == 0, "east": b[0] == 16}
    for side in only:
        face = {"texture": texture if isinstance(texture, str) else texture.get(side, texture["all"])}
        if uv and side in uv:
            face["uv"] = uv[side]
        if turn and side in turn:
            face["rotation"] = turn[side]
        if cull and edge[side]:
            face["cullface"] = side
        faces[side] = face
    return {"from": a, "to": b, "faces": faces}


def plain(a, b, texture):
    """A box whose sides all start at the corner of their picture."""
    wide, high, deep = (b[i] - a[i] for i in range(3))
    size = {"north": (wide, high), "south": (wide, high), "east": (deep, high), "west": (deep, high), "up": (wide, deep), "down": (wide, deep)}
    return box(a, b, texture, uv={side: [0, 0, min(16, u), min(16, v)] for side, (u, v) in size.items()}, cull=False)


# --- Loot, recipes and tags

def loot(name, kind="one", named=False):
    """named: it keeps the name it was given on an anvil."""
    entry = {"type": "minecraft:item", "name": f"ctdmod:{name}"}
    pool = {"rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if kind == "slab":
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [
            {"condition": "minecraft:block_state_property", "block": f"ctdmod:{name}", "properties": {"type": "double"}}]}]
    if kind == "door":
        entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"ctdmod:{name}", "properties": {"half": "lower"}}]
    if kind == "bed":
        entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"ctdmod:{name}", "properties": {"part": "head"}}]
    if named:
        entry["functions"] = [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_name"]}]
    write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [pool], "random_sequence": f"ctdmod:blocks/{name}"})


def ingredient(name):
    return {"tag": name[1:]} if name[0] == "#" else {"item": name if ":" in name else f"ctdmod:{name}"}


def craft(result, count, rows, **keys):
    write(DATA / f"recipe/murim/{result}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows,
          "key": {k: ingredient(v) for k, v in keys.items()}, "result": {"id": f"ctdmod:{result}", "count": count}})


def cut(result, count, source):
    write(DATA / f"recipe/murim/{result}_from_stonecutting.json", {"type": "minecraft:stonecutting", "ingredient": ingredient(source), "result": {"id": f"ctdmod:{result}", "count": count}})


def tag(path, names):
    """Adds to what is there."""
    file = TAGS / f"{path}.json"
    data = json.loads(file.read_text(encoding="utf-8")) if file.exists() else {"replace": False, "values": []}
    data["values"] += [f"ctdmod:{n}" for n in names if f"ctdmod:{n}" not in data["values"]]
    write(file, data)


# --- Shapes out of the reach of boxes. Sixteenths of a block; the high side is to the east

class Obj:
    def __init__(self, name):
        self.name, self.lines, self.count = name, [], 0

    def face(self, material, *points):
        """Points (x, y, z, u, v), counterclockwise seen from outside."""
        self.lines.append(f"usemtl {material}")
        for x, y, z, u, v in points:
            self.lines += [f"v {x / 16:.5f} {y / 16:.5f} {z / 16:.5f}", f"vt {u / 16:.5f} {1 - v / 16:.5f}"]
        self.lines.append("f " + " ".join(f"{self.count + i + 1}/{self.count + i + 1}" for i in range(len(points))))
        self.count += len(points)

    def towards(self, material, hint, *points):
        """The same, in any order: it is seen from the side the hint points to."""
        a, b, c = (p[:3] for p in points[:3])
        u, v = [b[i] - a[i] for i in range(3)], [c[i] - a[i] for i in range(3)]
        normal = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
        self.face(material, *(points if sum(n * h for n, h in zip(normal, hint)) >= 0 else points[::-1]))

    def save(self):
        write(ASSETS / f"models/block/murim/{self.name}.obj", f"mtllib murim.mtl\no {self.name}\n" + "\n".join(self.lines) + "\n")


def obj_model(name, shape, textures, **more):
    model(name, textures, loader="neoforge:obj", model=f"ctdmod:models/block/murim/{shape}.obj", flip_v=True, **more)


HIGH = {"": lambda x, z: x, "_outer": lambda x, z: min(x, z), "_inner": lambda x, z: max(x, z)}


def surface(obj, material, height, n, up=True, lift=lambda x, z: 0):
    """The top (or the underside) of a roof: the tiles run down each side of the fold of a corner."""
    step = 16 // n
    for i in range(n):
        for j in range(n):
            x0, z0, x1, z1 = i * step, j * step, (i + 1) * step, (j + 1) * step
            # Cut along the diagonal, where the two sides of a corner meet
            for tri, along_x in ((((x0, z0), (x0, z1), (x1, z1)), None), (((x0, z0), (x1, z1), (x1, z0)), None)):
                cx, cz = sum(p[0] for p in tri) / 3, sum(p[1] for p in tri) / 3
                e = .01
                by_x = abs(height(cx + e, cz) - height(cx, cz)) >= abs(height(cx, cz + e) - height(cx, cz))
                points = [(x, height(x, z) + lift(x, z), z, z if by_x else x, 16 - (x if by_x else z)) for x, z in tri]
                points.append(points[-1])
                obj.face(material, *(points[:3] if up else points[2::-1]))


def wall(obj, material, a, b, low, high, cuts=1, uv=None):
    """A side from a to b (x, z), counterclockwise seen from above."""
    for i in range(cuts):
        p, q = ([a[k] + (b[k] - a[k]) * t / cuts for k in (0, 1)] for t in (i, i + 1))
        ends = [(p, low(*p), high(*p)), (q, low(*q), high(*q))]
        if all(h - l < .01 for _, l, h in ends):
            continue
        along = lambda c: c[0] + c[1] - min(a[0], b[0]) - min(a[1], b[1])
        put = lambda c, y, top: (c[0], y, c[1], along(c), (uv[0] if top else uv[1]) if uv else 16 - y)
        quad = [put(ends[0][0], ends[0][1], False), put(ends[1][0], ends[1][1], False), put(ends[1][0], ends[1][2], True), put(ends[0][0], ends[0][2], True)]
        if abs(ends[0][2] - ends[0][1]) < .01:
            quad = quad[:3]
        elif abs(ends[1][2] - ends[1][1]) < .01:
            quad = [quad[0], quad[2], quad[3]]
        obj.face(material, *quad)


# The four sides: west, south, east, north
AROUND = (((0, 0), (0, 16)), ((0, 16), (16, 16)), ((16, 16), (16, 0)), ((16, 0), (0, 0)))

# --- The round tiles: how wide they are at each height, the middle of the two rows of a block, and how much the lower end of one sticks out
ROUND = ((-3, 0), (-1.9, 2.1), (1.9, 2.1), (3, 0))
ROWS = (4, 12)
LIP = .8
DIAGONAL = 1 / math.sqrt(2)


def rows(corner, c):
    """Where the row of middle c runs: along which axis, from where to where. In a corner it stops at the fold."""
    return {"": [("x", 0, 16)], "_outer": [("x", 0, c), ("z", 0, c)], "_inner": [("x", c, 16), ("z", c, 16)]}[corner]


def round_tiles(obj, path, side, widths=None, joints=False):
    """A row of round tiles, from its low end to its high one. side: across, horizontal. joints: a new tile at each point of the path."""
    n, columns = len(path) - 1, (0, 2, 5, 7)
    run = [0]
    for p, q in zip(path, path[1:]):
        run.append(run[-1] + math.dist(p, q))

    def ring(i, lip):
        (x, y, z), k = path[i], widths[i] if widths else 1
        return [(x + a * k * side[0], y + (b + (lip if b else 0)) * k, z + a * k * side[1]) for a, b in ROUND]

    for i in range(n):
        low, high = (ring(i, LIP), ring(i + 1, 0)) if joints else (ring(i, LIP * (1 - i / n)), ring(i + 1, LIP * (1 - (i + 1) / n)))
        v0, v1 = 16 - 16 * run[i] / run[-1], 16 - 16 * run[i + 1] / run[-1]
        for j in range(3):
            across = (ROUND[j][0] + ROUND[j + 1][0]) / 2
            obj.towards("round", (across * side[0], 1.2, across * side[1]), (*low[j], columns[j], v0), (*low[j + 1], columns[j + 1], v0), (*high[j + 1], columns[j + 1], v1), (*high[j], columns[j], v1))
        if joints or i == 0:
            down = [path[0][k] - path[1][k] for k in range(3)]
            obj.towards("round", (down[0], 0, down[2]), *[(*p, columns[j], 15 if j in (0, 3) else 13) for j, p in enumerate(low)])


def cover(obj, corner, height, cuts=1):
    """The rows of round tiles of a roof."""
    for c in ROWS:
        for axis, a, b in rows(corner, c):
            n = max(1, round((b - a) / 16 * cuts))
            points = [a + (b - a) * i / n for i in range(n + 1)]
            if axis == "x":
                round_tiles(obj, [(p, height(p, c), c) for p in points], (0, 1))
            else:
                round_tiles(obj, [(c, height(c, p), p) for p in points], (1, 0))


def slope(name, corner, base, rise):
    obj, fold = Obj(name), HIGH[corner]
    height = lambda x, z: base + rise * fold(x, z)
    surface(obj, "hollow", height, 1)
    cover(obj, corner, height)
    if corner == "_outer":
        round_tiles(obj, [(p, height(p, p), p) for p in (0, 8, 16)], (DIAGONAL, -DIAGONAL), (1.25, 1.25, 1.25), True)
    for a, b in AROUND:
        wall(obj, "flank", a, b, lambda x, z: 0, height)
    obj.face("under", (0, 0, 0, 0, 0), (16, 0, 0, 16, 0), (16, 0, 16, 16, 16), (0, 0, 16, 0, 16))
    obj.save()


# The horn at the corner of a roof: points (distance to the corner, height over it, width), from its tip
HORNS = {"": ((6, 6.5, .45), (4, 3.2, .8), (1.5, .8, 1.1)), "great_": ((17, 21, .35), (15.5, 15, .7), (12.5, 9.5, 1), (8.5, 5, 1.2), (4, 1.8, 1.3))}
RAFTER = 2.5


def disc(obj, axis, c, y):
    """The flower at the end of a row of round tiles."""
    radius, out, back = 3.4, .9, .6
    ring = [(radius * math.cos(math.pi / 8 + k * math.pi / 4), radius * math.sin(math.pi / 8 + k * math.pi / 4)) for k in range(8)]
    put = (lambda u, v, d: (-d, y + v, c + u)) if axis == "x" else (lambda u, v, d: (c + u, y + v, -d))
    for quad in ((0, 1, 2, 3), (0, 3, 4, 7), (4, 5, 6, 7)):
        obj.towards("edge", (-1, 0, 0) if axis == "x" else (0, 0, -1), *[(*put(*ring[k], out), 3.5 + ring[k][0], 6.5 - ring[k][1]) for k in quad])
    for p, q in zip(ring, ring[1:] + ring[:1]):
        u, v = p[0] + q[0], p[1] + q[1]
        obj.towards("edge", (0, v, u) if axis == "x" else (u, v, 0), (*put(*p, out), 1, 1), (*put(*q, out), 2, 1), (*put(*q, -back), 2, 2), (*put(*p, -back), 1, 2))


def rafter(obj, start, end, half_width, cuts, bottom):
    length = math.dist(start, end)
    ahead = [(end[k] - start[k]) / length for k in (0, 1)]
    side = (-ahead[1], ahead[0])
    put = lambda p, e, h: (p[0] + side[0] * e * half_width, bottom(*p) + h, p[1] + side[1] * e * half_width)
    for i in range(cuts):
        p, q = ([start[k] + (end[k] - start[k]) * t / cuts for k in (0, 1)] for t in (i, i + 1))
        obj.towards("wood", (0, -1, 0), (*put(p, -1, 0), 0, 4), (*put(p, 1, 0), 0, 7), (*put(q, 1, 0), 8, 7), (*put(q, -1, 0), 8, 4))
        for e in (-1, 1):
            obj.towards("wood", (side[0] * e, 0, side[1] * e), (*put(p, e, 0), 0, 10), (*put(q, e, 0), 8, 10), (*put(q, e, RAFTER), 8, 7), (*put(p, e, RAFTER), 0, 7))
    obj.towards("end", (-ahead[0], 0, -ahead[1]), (*put(start, -1, 0), 6, 10), (*put(start, 1, 0), 9, 10), (*put(start, 1, RAFTER), 9, 7), (*put(start, -1, RAFTER), 6, 7))


def horn(obj, top, points):
    path = [(-d, top(0, 0) + y, -d) for d, y, _ in points] + [(p, top(p, p), p) for p in (1, 5, 10, 16)]
    widths = [w for *_, w in points] + [1.25] * 4
    round_tiles(obj, path, (DIAGONAL, -DIAGONAL), widths)
    edge = lambda i, e: (path[i][0] + e * 3 * widths[i] * DIAGONAL, path[i][1], path[i][2] - e * 3 * widths[i] * DIAGONAL)
    for i in range(len(points)):
        obj.towards("round", (-.2, -1, -.2), (*edge(i, -1), 0, 4), (*edge(i, 1), 7, 4), (*edge(i + 1, 1), 7, 8), (*edge(i + 1, -1), 0, 8))


def eave(name, corner, base, points):
    """Half a block high, over rafters. An outer corner turns up and ends in a horn."""
    obj, fold, outer = Obj(name), HIGH[corner], corner == "_outer"
    lift = (lambda x, z: 7 * (max(0, 16 - x) * max(0, 16 - z) / 256) ** 1.5) if outer else lambda x, z: 0
    level = lambda y: lambda x, z: base + y + lift(x, z)
    top, middle, under = level(8), level(5), level(RAFTER)
    n = 4 if outer else 1
    # The fold only tells which way the tiles run: the top is flat
    step = 16 // n
    for material, up, height in (("hollow", 1, top), ("under", -1, under)):
        for i in range(n):
            for j in range(n):
                x0, z0, x1, z1 = i * step, j * step, (i + 1) * step, (j + 1) * step
                for tri in (((x0, z0), (x0, z1), (x1, z1)), ((x0, z0), (x1, z1), (x1, z0))):
                    cx, cz = sum(p[0] for p in tri) / 3, sum(p[1] for p in tri) / 3
                    by_x = fold(cx + .01, cz) != fold(cx, cz)
                    obj.towards(material, (0, up, 0), *[(x, height(x, z), z, z if by_x else x, 16 - (x if by_x else z)) for x, z in tri])
    cover(obj, corner, top, 4 if outer else 1)
    if outer:
        horn(obj, top, points)
    fronts = {"": (0,), "_outer": (0, 3), "_inner": ()}[corner]
    for i, (a, b) in enumerate(AROUND):
        if i in fronts:
            wall(obj, "lip", a, b, middle, top, n, (0, 3))
            wall(obj, "wood", a, b, under, middle, n, (1, 3.5))
        else:
            wall(obj, "flank", a, b, under, top, n, (0, 5.5))
    for c in ROWS:
        for axis in ("x", "z")[:len(fronts)]:
            disc(obj, axis, c, top(*((0, c) if axis == "x" else (c, 0))) + .1)
        for axis, a, b in rows(corner, c):
            a = a or .6
            ends = ((a, c), (b, c)) if axis == "x" else ((c, a), (c, b))
            rafter(obj, *ends, 1.4, 2 if outer else 1, level(0))
    if outer:
        rafter(obj, (.6, .6), (16, 16), 1.7, 4, level(0))
    obj.save()


def awning_shape(name, base, valance):
    obj = Obj(name)
    y = lambda x: base + x / 2
    for up, d in ((True, .25), (False, -.25)):
        points = [(0, y(0) + d, 0, 0, 16), (0, y(0) + d, 16, 16, 16), (16, y(16) + d, 16, 16, 0), (16, y(16) + d, 0, 0, 0)]
        obj.face("cloth", *(points if up else points[::-1]))
    if valance:
        points = [(0, base - 12, 0, 0, 12), (0, base - 12, 16, 16, 12), (0, base, 16, 16, 0), (0, base, 0, 0, 0)]
        obj.face("valance", *points)
        obj.face("valance", *[(x + .05, *rest) for x, *rest in points[::-1]])
    obj.save()


def shapes():
    names = ("hollow", "flank", "round", "lip", "under", "edge", "wood", "end", "side", "cloth", "valance")
    write(ASSETS / "models/block/murim/murim.mtl", "\n".join(f"newmtl {n}\nKa 0 0 0\nKd 1 1 1\nmap_Kd #{n}\n" for n in names))
    for corner in HIGH:
        slope("steep" + corner, corner, 0, 1)
        slope("gentle_low" + corner, corner, 0, .5)
        slope("gentle_high" + corner, corner, 8, .5)
        eave("eave_bottom" + corner, corner, 0, HORNS[""])
        eave("eave_top" + corner, corner, 8, HORNS[""])
        eave("great_eave_bottom" + corner, corner, 0, HORNS["great_"])
        eave("great_eave_top" + corner, corner, 8, HORNS["great_"])
    for half, base in (("low", 0), ("high", 8)):
        awning_shape(f"awning_{half}", base, False)
        awning_shape(f"awning_{half}_valance", base, True)


# --- Roofs

# Like the stairs of the game: the turn of each corner, from that of the straight piece
CORNERS = {"straight": ("", 0), "outer_right": ("_outer", 0), "outer_left": ("_outer", 270), "inner_right": ("_inner", 0), "inner_left": ("_inner", 270)}


def cornered(name, by_half):
    """by_half: the model of the lower and of the upper half, and if the upper one is the lower one upside down."""
    table = {}
    for facing, turn in TURN.items():
        for half, shape in by_half.items():
            for corner, (suffix, more) in CORNERS.items():
                table[f"facing={facing},half={half},shape={corner}"] = at(shape + suffix, turn + more)
    variants(name, table)


# Quarter turns of a picture that runs up, seen on each side of a box that runs to the east, or to the south
RUN = {"x": {"up": 90, "down": 90, "north": 270, "south": 90}, "z": {"up": 180, "down": 0, "east": 270, "west": 90}}


def box_rows(corner, height, top, hanging=False):
    """The rows of round tiles of a block without slopes, as boxes: they go when a block hides them. height: under each point. top: where a block above starts."""
    out = []
    for c in ROWS:
        for axis, a, b in rows(corner, c):
            for start, end in ((a, min(b, 8)), (max(a, 8), b)):
                if start >= end:
                    continue
                middle = (start + end) / 2
                y = height(middle, c) if axis == "x" else height(c, middle)
                for half, low, high, column in ((3, 0, 1.2, 0), (2, 1.2, 2.2, 1)):
                    y0, y1 = (y - high, y - low) if hanging else (y + low, y + high)
                    p, q = [start, y0, c - half], [end, y1, c + half]
                    sides = {"x": ("north", "south"), "z": ("west", "east")}[axis]
                    ends = {"x": ("west", "east"), "z": ("north", "south")}[axis]
                    if axis == "z":
                        p, q = p[::-1], q[::-1]
                    skin = "down" if hanging else "up"
                    uv = {skin: [column, 16 - end, 7 - column, 16 - start]} | {s: [0, 16 - end, 1, 16 - start] for s in sides} | {s: [column, 13, 7 - column, 14] for s in ends}
                    piece = box(p, q, "#round", (skin, *sides, *ends), uv, {k: v for k, v in RUN[axis].items() if k == skin or k in sides}, cull=False)
                    if y == top:
                        for face in piece["faces"].values():
                            face["cullface"] = skin
                    out.append(piece)
    return out


def roofs(colour, stuff_of, dye, flank=None):
    """flank: whose tiles are seen on the sides, where nothing lies on them."""
    hollow = f"{colour}_hollow"
    stuff = {"hollow": hollow, "flank": f"{flank or colour}_hollow", "round": f"{colour}_round", "lip": f"{colour}_lip", "under": "murim_planks", "edge": f"{colour}_edge", "wood": "murim_beam", "end": "murim_end", "particle": hollow}
    blocky = {"all": hollow, "round": f"{colour}_round", "particle": hollow}
    along = {"up": 90, "down": 90}  # the tiles run to the east
    name = f"{colour}_roof_tiles"
    model(name, blocky, [box([0, 0, 0], [16, 16, 16], "#all", turn=along)] + box_rows("", lambda x, z: 16, 16))
    variants(name, {f"facing={f}": at(name, t) for f, t in TURN.items()})

    slab = f"{colour}_roof_slab"
    for half, y in (("", 0), ("_top", 8)):
        model(slab + half, blocky, [box([0, y, 0], [16, y + 8, 16], "#all", turn=along)] + box_rows("", lambda x, z: y + 8, 16))
    variants(slab, {f"facing={f},type={kind}": at({"bottom": slab, "top": slab + "_top", "double": name}[kind], t) for f, t in TURN.items() for kind in ("bottom", "top", "double")})

    stairs = f"{colour}_roof_stairs"
    base = box([0, 0, 0], [16, 8, 16], "#all", turn=along)
    steps = {"": [box([8, 8, 0], [16, 16, 16], "#all", turn=along)], "_outer": [box([8, 8, 8], [16, 16, 16], "#all", turn=along)],
             "_inner": [box([8, 8, 0], [16, 16, 16], "#all", turn=along), box([0, 8, 8], [8, 16, 16], "#all", ("up", "north", "south", "west"))]}
    for corner, more in steps.items():
        fold = HIGH[corner]
        model(stairs + corner, blocky, [base] + more + box_rows(corner, lambda x, z: 16 if fold(x, z) > 8 else 8, 16), parent="minecraft:block/stairs")
        # Upside down, the tiles lie on what was its foot
        model(f"{stairs}_top{corner}", blocky, [base] + more + box_rows("", lambda x, z: 0, 0, True), parent="minecraft:block/stairs")
    table = {}
    for f, t in TURN.items():
        for corner, (suffix, more) in CORNERS.items():
            table[f"facing={f},half=bottom,shape={corner}"] = at(stairs + suffix, t + more)
            # Upside down, right and left change places
            flipped = {"straight": 0, "outer_right": 90, "outer_left": 0, "inner_right": 90, "inner_left": 0}[corner]
            table[f"facing={f},half=top,shape={corner}"] = at(f"{stairs}_top{suffix}", t + flipped, 180)
    variants(stairs, table)

    for corner in HIGH:
        for part in ("steep", "gentle_low", "gentle_high", "eave_bottom", "eave_top", "great_eave_bottom", "great_eave_top"):
            obj_model(f"{colour}_{part}{corner}", part + corner, stuff)
    cornered(f"{colour}_roof_slope", {"bottom": f"{colour}_steep", "top": f"{colour}_steep"})
    cornered(f"{colour}_gentle_roof_slope", {"bottom": f"{colour}_gentle_low", "top": f"{colour}_gentle_high"})
    cornered(f"{colour}_great_roof_eave", {"bottom": f"{colour}_great_eave_bottom", "top": f"{colour}_great_eave_top"})
    cornered(f"{colour}_roof_eave", {"bottom": f"{colour}_eave_bottom", "top": f"{colour}_eave_top"})

    ridge, end = f"{colour}_roof_ridge", f"{colour}_roof_ridge_end"
    looks = {"side": f"{colour}_ridge", "top": f"{colour}_ridge_top", "edge": f"{colour}_edge", "particle": f"{colour}_ridge"}

    def piece(x0, x1, y):
        """A length of ridge, raised by y: its foot, its white body and its cap."""
        out = []
        for low, high, z, row in ((0 if y else 0, 3, 3, 13), (3, 12 + y, 4, 4), (12 + y, 16 + y, 3, 0)):
            rows = [x0, row, x1, min(16, row + min(9, high - low))]
            caps = [4, 4, 12, 12] if row == 4 else [0, 2, 10, 5]
            out.append(box([x0, low, z], [x1, high, 16 - z], {"all": "#side", "up": "#top", "down": "#top"}, cull=False,
                           uv={"north": rows, "south": rows, "up": [x0, 3, x1, 13], "down": [x0, 3, x1, 13], "east": caps, "west": caps}))
        return out

    model(ridge, looks, piece(0, 16, 0))
    variants(ridge, {"axis=x": at(ridge), "axis=z": at(ridge, 90)})
    model(end, looks, piece(0, 5, 0) + piece(5, 9, 2) + piece(9, 13, 5) + piece(13, 16, 10)
          + [box([16, 17, 4], [17, 25, 12], {"all": "#top", "east": "#edge"}, uv={"east": [0, 2, 8, 10], "up": [0, 3, 1, 11], "down": [0, 3, 1, 11], "north": [0, 3, 1, 11], "south": [0, 3, 1, 11]}, cull=False)])
    variants(end, {f"facing={f}": at(end, t) for f, t in TURN.items()})

    craft(name, 8, ["BBB", "BDB", "BBB"], B=stuff_of, D=f"minecraft:{dye}")
    craft(slab, 6, ["TTT"], T=name)
    craft(stairs, 4, ["T  ", "TT ", "TTT"], T=name)
    craft(ridge, 6, ["TTT", "PPP"], T=name, P="white_plaster")
    craft(end, 3, ["R ", "RR"], R=ridge)
    craft(f"{colour}_great_roof_eave", 3, ["E ", "EE"], E=f"{colour}_roof_eave")
    for result, count in ((slab, 2), (stairs, 1), (f"{colour}_roof_slope", 1), (f"{colour}_gentle_roof_slope", 1), (f"{colour}_roof_eave", 2)):
        cut(result, count, name)
    names = [name, slab, stairs, f"{colour}_roof_slope", f"{colour}_gentle_roof_slope", f"{colour}_roof_eave", f"{colour}_great_roof_eave", ridge, end]
    for n in names:
        loot(n, "slab" if n == slab else "one")
    item(name), item(slab), item(stairs), item(ridge), item(end)
    item(f"{colour}_roof_slope", f"{colour}_steep"), item(f"{colour}_gentle_roof_slope", f"{colour}_gentle_low"), item(f"{colour}_roof_eave", f"{colour}_eave_bottom")
    item(f"{colour}_great_roof_eave", f"{colour}_great_eave_bottom_outer",
         display={"gui": {"rotation": [30, 225, 0], "translation": [-2.5, -2.5, 0], "scale": [.38, .38, .38]}})  # its horn stays in the slot
    tag("block/mineable/pickaxe", names)
    for kind in ("block", "item"):
        tag(f"{kind}/slabs", [slab]), tag(f"{kind}/stairs", [stairs])


# --- Wood, walls and street

def cube(name, texture):
    model(name, {"all": texture}, parent="minecraft:block/cube_all")
    variants(name, {"": at(name)})
    item(name), loot(name)


def log(name, lying=True):
    variants(name, {"axis=y": at(name), "axis=z": at(name, 0, 90), "axis=x": at(name, 90, 90)})
    item(name), loot(name)


def pillar(name, wood):
    """Upright, it is joined to what stands beside it. The joints are drawn to the north."""
    parts = [{"when": {"axis": "y"}, "apply": at(name)}, {"when": {"axis": "z"}, "apply": at(name, 0, 90)}, {"when": {"axis": "x"}, "apply": at(name, 90, 90)}]
    for joint, half in (("rail", 1.5), ("wall", 3)):
        low, high = 8 - half, 8 + half
        lying = [low, 0, high, 2]
        model(f"{name}_{joint}", {"side": f"{wood}_pillar", "end": f"{wood}_end", "particle": f"{wood}_pillar"},
              [box([low, 0, 0], [high, 16, 2], {"all": "#side", "up": "#end", "down": "#end"}, ("up", "down", "north", "west", "east"),
                   uv={"north": [low, 0, high, 16], "west": [4, 0, 6, 16], "east": [4, 0, 6, 16], "up": lying, "down": lying})])
        parts += [{"when": {side: joint}, "apply": at(f"{name}_{joint}", 90 * i)} for i, side in enumerate(("north", "east", "south", "west"))]
    states(name, {"multipart": parts})
    item(name), loot(name)


def bracket(name, wood):
    """Seen with the post to the west."""
    model(name, {"arm": f"{wood}_arm", "bearing": f"{wood}_bearing", "wood": f"{wood}_beam", "particle": f"{wood}_beam"}, [plain(*b) for b in (
        ([-1, 0, 5], [5, 4, 11], "#bearing"), ([-1, 4, 6.5], [11, 7, 9.5], "#arm"), ([1, 4, 1], [4, 7, 15], "#arm"), ([8, 7, 6], [12, 9.5, 10], "#bearing"),
        ([.5, 7, .5], [4.5, 9.5, 4], "#bearing"), ([.5, 7, 12], [4.5, 9.5, 15.5], "#bearing"), ([.5, 7, 6], [4.5, 9.5, 10], "#bearing"),
        ([-1, 9.5, 6.5], [16, 12.5, 9.5], "#arm"), ([8, 9.5, 1], [11, 12.5, 15], "#arm"), ([7.5, 12.5, .5], [11.5, 15, 4], "#bearing"),
        ([7.5, 12.5, 12], [11.5, 15, 15.5], "#bearing"), ([12.5, 12.5, 6], [16.5, 15, 10], "#bearing"), ([-1, 15, 0], [17, 16, 16], "#wood"))])
    variants(name, {f"facing={f}": at(name, t) for f, t in TURN.items()})
    item(name), loot(name)


def fence(name, gate, wood):
    """Two rails, and bars that pass over the upper one. The gate is seen from the south."""
    look = {"rail": f"{wood}_beam", "post": f"{wood}_pillar", "particle": f"{wood}_planks"}
    post = [plain([6.25, 0, 6.25], [9.75, 15.5, 9.75], "#post"), plain([5.75, 15.5, 5.75], [10.25, 16.5, 10.25], "#post"), plain([6.75, 16.5, 6.75], [9.25, 17.5, 9.25], "#post")]
    side = [plain([7, y, 0], [9, y + 2, 6.25], "#rail") for y in (3, 11)] + [plain([7.4, 1.5, z - .75], [8.6, high, z + .75], "#post") for z, high in ((1.6, 14.5), (4.6, 13.9))]
    model(name + "_post", look, post)
    model(name + "_side", look, side)
    states(name, {"multipart": [{"apply": at(name + "_post")}] + [{"when": {f: "true"}, "apply": at(name + "_side", 90 * i)} for i, f in enumerate(("north", "east", "south", "west"))]})
    model(name + "_inventory", look, [plain([x, 0, 6.25], [x + 3, 15.5, 9.75], "#post") for x in (0, 13)] + [plain([3, y, 7], [13, y + 2, 9], "#rail") for y in (3, 11)]
          + [plain([x, 1.5, 7.4], [x + 1.5, 14.5, 8.6], "#post") for x in (4.2, 7.25, 10.3)], parent="minecraft:block/fence_inventory")

    posts = [plain([x, 0, 6.75], [x + 2.5, 17, 9.25], "#post") for x in (0, 13.5)] + [plain([x - .4, 17, 6.35], [x + 2.9, 18, 9.65], "#post") for x in (0, 13.5)]
    model(gate, look, posts + [plain([2.5, y, 7], [13.5, y + 2, 9], "#rail") for y in (3, 11)]
          + [plain([x, 1.5, 7.4], [x + 1.5, high, 8.6], "#post") for x, high in ((3.2, 13.6), (5.2, 14.6), (7.25, 15.4), (9.3, 14.6), (11.3, 13.6))])
    leaves = []
    for x in (.4, 14):
        leaves += [plain([x, y, 9], [x + 1.6, y + 2, 14.5], "#rail") for y in (3, 11)] + [plain([x + .2, 1.5, z], [x + 1.4, high, z + 1.5], "#post") for z, high in ((9.4, 13.6), (11.2, 14.6), (13, 15.4))]
    model(gate + "_open", look, posts + leaves)
    variants(gate, {f"facing={f},open={o}": at(gate + ("_open" if o == "true" else ""), t - 90) for f, t in TURN.items() for o in ("false", "true")})
    item(name, name + "_inventory"), item(gate), loot(name), loot(gate)


def woods(wood, dye):
    prefix = "murim" if wood == "murim" else "red_lacquer"
    wooden_stairs(prefix, wood, f"{wood}_pillar" if wood == "murim" else f"{wood}_planks")
    names = {k: f"{prefix}_{k}" for k in ("planks", "pillar", "beam", "bracket", "balustrade", "fence", "fence_gate")}
    cube(names["planks"], f"{wood}_planks")
    side = {s: [2, 0, 14, 16] for s in ("north", "south", "west", "east")} | {s: [2, 2, 14, 14] for s in ("up", "down")}
    inner = {s: [3, 0, 13, 16] for s in ("north", "south", "west", "east")} | {s: [1, 3, 15, 13] for s in ("up", "down")}
    ends = {"all": "#side", "up": "#end", "down": "#end"}
    model(names["pillar"], {"side": f"{wood}_pillar", "end": f"{wood}_end", "particle": f"{wood}_pillar"},
          [box([2, 0, 3], [14, 16, 13], ends, uv={"north": side["north"], "south": side["north"], "west": inner["west"], "east": inner["west"], "up": [2, 3, 14, 13], "down": [2, 3, 14, 13]}),
           box([3, 0, 2], [13, 16, 14], ends, uv={"north": inner["north"], "south": inner["north"], "west": side["west"], "east": side["west"], "up": [3, 2, 13, 14], "down": [3, 2, 13, 14]})])
    pillar(names["pillar"], wood)
    # The side of the beam is drawn lying: upright, it turns
    model(names["beam"], {"end": f"{wood}_end", "side": f"{wood}_pillar"}, parent="minecraft:block/cube_column")
    log(names["beam"])

    rail = names["balustrade"]
    look = {"all": f"{wood}_balustrade", "post": f"{wood}_pillar", "particle": f"{wood}_planks"}
    model(rail + "_post", look, [box([6, 0, 6], [10, 16, 10], "#post", uv={"up": [6, 6, 10, 10], "down": [6, 6, 10, 10]}, cull=False)])
    # Half a panel, to the north, and the handrail over it
    model(rail + "_side", look, [
        {"from": [7.5, 0, 0], "to": [8.5, 14, 8], "faces": {"west": {"uv": [0, 2, 8, 16], "texture": "#all"}, "east": {"uv": [8, 2, 16, 16], "texture": "#all"}}},
        box([6.5, 14, 0], [9.5, 16, 8], "#post", uv={s: [4, 0, 6, 8] for s in ("up", "down")} | {s: [0, 0, 8, 2] for s in ("west", "east", "north", "south")}, cull=False)], ambientocclusion=False, **CUTOUT)
    straight = [{"north": "true", "south": "true", "east": "false", "west": "false"}, {"north": "false", "south": "false", "east": "true", "west": "true"}]
    alone = [{"north": str(n).lower(), "south": str(s).lower(), "east": str(e).lower(), "west": str(w).lower()} for n in (True, False) for s in (True, False) for e in (True, False) for w in (True, False)]
    states(rail, {"multipart": [{"when": {"OR": [a for a in alone if a not in straight]}, "apply": at(rail + "_post")}]
                  + [{"when": {f: "true"}, "apply": at(rail + "_side", 90 * i)} for i, f in enumerate(("north", "east", "south", "west"))]})
    item(rail, flat=f"{TEX}{wood}_balustrade"), loot(rail)

    bracket(names["bracket"], wood)
    fence(names["fence"], names["fence_gate"], wood)

    planks = names["planks"]
    craft(names["bracket"], 3, ["BBB", " B "], B=names["beam"])
    craft(names["fence"], 3, ["PPP", "S S"], P=planks, S="minecraft:stick")
    craft(names["fence_gate"], 1, ["SPS", "SPS"], P=planks, S="minecraft:stick")
    craft(planks, 8, ["PPP", "PDP", "PPP"], P="#minecraft:planks", D=f"minecraft:{dye}")
    craft(names["pillar"], 3, ["P", "P", "P"], P=planks)
    craft(names["beam"], 3, ["PPP"], P=planks)
    craft(rail, 3, ["PSP", "PSP"], P=planks, S="minecraft:stick")
    tag("block/mineable/axe", names.values())
    for kind in ("block", "item"):
        tag(f"{kind}/planks", [planks]), tag(f"{kind}/wooden_fences", [rail, names["fence"]]), tag(f"{kind}/fence_gates", [names["fence_gate"]])


def wooden_stairs(prefix, wood, foot):
    """Thin boards on two sloping strings, open under them. foot: what is under those of a corner."""
    name = prefix + "_stairs"
    look = {"board": "murim_planks", "foot": foot, "string": f"{wood}_end", "particle": f"{wood}_planks"}
    # Where the second step is, on the flat, and whether it stops short of each side for the nose of its board
    steps = {"": [(8, 0, 16, 16)], "_outer": [(8, 8, 16, 16)], "_inner": [(8, 0, 16, 16), (0, 8, 8, 16)]}
    for corner, high in steps.items():
        if not corner:
            # a little lower than the boards, so that the last one does not come out of the floor it reaches
            slope = {"origin": [8, 8, 8], "axis": "z", "angle": 45}
            uv = {side: [0, 2, 16, 8] for side in SIDES}
            parts = [box([-3.3, 2.8, z], [19.3, 8.8, z + 1.5], "#string", uv=uv, cull=False) | {"rotation": slope} for z in (1, 13.5)]
            parts += [box([x, y, 0], [x + 9, y + 2, 16], "#board", uv={"up": [x and 7, 0, x and 16 or 9, 16], "west": [0, 0, 16, 2]}, cull=False) for x, y in ((0, 6), (7, 14))]
            model(name, look, parts, parent="minecraft:block/stairs")
            continue
        parts = [box([.75, 0, 0], [16, 6, 16], "#foot"), box([0, 6, 0], [16, 8, 16], "#board")]
        for x0, z0, x1, z1 in high:
            parts += [box([x0 + .75 * (x0 == 8), 8, z0 + .75 * (z0 == 8)], [x1, 14, z1], "#foot"), box([x0, 14, z0], [x1, 16, z1], "#board")]
        model(name + corner, look, parts, parent="minecraft:block/stairs")
    table = {}
    for f, t in TURN.items():
        for corner, (suffix, more) in CORNERS.items():
            table[f"facing={f},half=bottom,shape={corner}"] = at(name + suffix, t + more)
            flipped = {"straight": 0, "outer_right": 90, "outer_left": 0, "inner_right": 90, "inner_left": 0}[corner]
            table[f"facing={f},half=top,shape={corner}"] = at(name + suffix, t + flipped, 180)
    variants(name, table)
    craft(name, 4, ["P  ", "PP ", "PPP"], P=f"{prefix}_planks"), cut(name, 1, f"{prefix}_planks")
    item(name), loot(name), tag("block/mineable/axe", [name])
    for kind in ("block", "item"):
        tag(f"{kind}/wooden_stairs", [name])


def framed():
    """Plaster, and a timber along each edge that no other block of the wall goes over."""
    beam = {"wood": "murim_beam", "particle": "murim_planks"}
    out = .5  # how much it stands out
    timbers = []
    for side, a, b in (("north", [0, 13, -out], [16, 16, 0]), ("south", [0, 13, 16], [16, 16, 16 + out]), ("west", [-out, 13, 0], [0, 16, 16]), ("east", [16, 13, 0], [16 + out, 16, 16])):
        thin = [0, 2, 16, 3] if side in ("north", "south") else [0, 2, 1, 3]
        piece = box(a, b, "#wood", (side, "down", "up"), {side: [0, 5, 16, 8], "down": thin, "up": thin}, cull=False)
        for face in piece["faces"].values():
            face["cullface"] = side
        timbers.append(piece)
    model("timber_edge", beam, timbers)
    # The timber is drawn at the top: how it turns to the other sides
    turns = {"up": (0, 0), "down": (0, 180), "north": (0, 90), "south": (0, 270), "west": (270, 90), "east": (90, 90)}
    for colour in ("white", "ochre"):
        name, inside = f"framed_{colour}_plaster", f"{colour}_plaster"
        model(name, {"all": inside}, parent="minecraft:block/cube_all")
        states(name, {"multipart": [{"apply": at(name)}] + [{"when": {side: "false"}, "apply": at("timber_edge", *turn)} for side, turn in turns.items()]})
        low, high = -out, 16 + out
        model(name + "_item", beam | {"all": inside}, [box([0, 0, 0], [16, 16, 16], "#all")] + [plain([low, y, low], [high, y + 3, high], "#wood") for y in (0, 13)]
              + [plain([x, 3, z], [x + 3 + out, 13, z + 3 + out], "#wood") for x in (low, 13) for z in (low, 13)])
        item(name, name + "_item"), loot(name)
        craft(name, 6, ["BPB", "PPP", "BPB"], B="murim_planks", P=inside)
    tag("block/mineable/pickaxe", ["framed_white_plaster", "framed_ochre_plaster"])


def garden():
    for name, stuff in (("zen_sand", ("sand", "bone_meal")), ("zen_gravel", ("gravel", "light_gray_dye"))):
        table = {}
        for pattern in ("smooth", "straight", "curve", "waves"):
            model(f"{name}_{pattern}", {"top": f"{name}_{pattern}", "side": f"{name}_smooth", "bottom": f"{name}_smooth"}, parent="minecraft:block/cube_bottom_top")
            # The lines run the way the block faces
            table |= {f"facing={f},pattern={pattern}": at(f"{name}_{pattern}", t + 90) for f, t in TURN.items()}
        variants(name, table)
        item(name, f"{name}_straight"), loot(name)
        craft(name, 8, ["SSS", "SDS", "SSS"], S=f"minecraft:{stuff[0]}", D=f"minecraft:{stuff[1]}")
    tag("block/mineable/shovel", ["zen_sand", "zen_gravel"])

    name, sides = "stone_lantern", ("north", "south", "west", "east")
    parts = [plain(*b) for b in (([2, 0, 2], [14, 1.5, 14], "#moss"), ([3.5, 1.5, 3.5], [12.5, 2.5, 12.5], "#stone"), ([6, 2.5, 6], [10, 6, 10], "#stone"), ([4.5, 6, 4.5], [11.5, 7, 11.5], "#stone"),
             ([3.5, 7, 3.5], [12.5, 8, 12.5], "#stone"), ([1.5, 13, 1.5], [14.5, 14, 14.5], "#moss"), ([3, 14, 3], [13, 15, 13], "#moss"), ([5, 15, 5], [11, 16, 11], "#stone"), ([7, 16, 7], [9, 18, 9], "#stone"))]
    parts += [plain([x, 13.4, z], [x + 2, 15, z + 2], "#stone") for x in (.5, 13.5) for z in (.5, 13.5)]
    parts.append(box([4, 8, 4], [12, 13, 12], "#window", sides, uv={s: [0, 0, 8, 5] for s in sides}, cull=False))
    for suffix in ("", "_lit"):
        model(name + suffix, {"stone": "lantern_stone", "moss": "lantern_stone_moss", "window": "lantern_window" + suffix, "particle": "lantern_stone"}, parts)
    variants(name, {"lit=false": at(name), "lit=true": at(name + "_lit")})
    item(name), loot(name)
    craft(name, 2, ["SSS", " T ", "SSS"], S="minecraft:stone", T="minecraft:torch")
    tag("block/mineable/pickaxe", [name])


def walls():
    painted = "painted_beam"
    model(painted, {"side": painted, "end": "lacquer_end", "wood": "lacquer_beam", "particle": painted},
          [box([0, 0, 0], [16, 16, 16], {"all": "#side", "east": "#end", "west": "#end", "up": "#wood", "down": "#wood"})])
    model(painted + "_upright", {"side": painted, "end": "lacquer_end", "particle": painted},
          [box([0, 0, 0], [16, 16, 16], {"all": "#side", "up": "#end", "down": "#end"}, turn={s: 90 for s in ("north", "south", "east", "west")})])
    variants(painted, {"axis=x": at(painted), "axis=z": at(painted, 90), "axis=y": at(painted + "_upright")})
    item(painted), loot(painted)
    for name, texture in (("white_plaster", "white_plaster"), ("ochre_plaster", "ochre_plaster"), ("rammed_earth", "rammed_earth"), ("murim_paving", "paving")):
        cube(name, texture)
    craft(painted, 3, ["BBB", "GDR"], B="red_lacquer_beam", G="minecraft:green_dye", D="minecraft:gold_nugget", R="minecraft:blue_dye")
    craft("white_plaster", 8, ["CWC", "WBW", "CWC"], C="minecraft:clay_ball", W="minecraft:wheat", B="minecraft:bone_meal")
    craft("ochre_plaster", 8, ["PPP", "PDP", "PPP"], P="white_plaster", D="minecraft:yellow_dye")
    craft("rammed_earth", 4, ["DS", "SD"], D="minecraft:dirt", S="minecraft:sand")
    craft("murim_paving", 4, ["CG", "GC"], C="minecraft:cobblestone", G="minecraft:gravel")
    tag("block/mineable/axe", [painted])
    tag("block/mineable/pickaxe", ["white_plaster", "ochre_plaster", "murim_paving"])
    tag("block/mineable/shovel", ["rammed_earth"])


# --- Openings

def lattices():
    s, p = "minecraft:stick", "minecraft:paper"
    for kind, rows in (("square", ["SPS", "PSP", "SPS"]), ("diamond", ["PSP", "SPS", "PSP"]), ("court", ["SSS", "SPS", "SSS"])):
        name = f"{kind}_lattice"
        for part in ("post", "side", "side_alt", "noside", "noside_alt"):
            model(f"{name}_{part}", {"pane": name, "edge": "murim_pillar"}, parent=f"minecraft:block/template_glass_pane_{part}")
        states(name, {"multipart": [{"apply": at(name + "_post")},
            {"when": {"north": "true"}, "apply": at(name + "_side")}, {"when": {"east": "true"}, "apply": at(name + "_side", 90)},
            {"when": {"south": "true"}, "apply": at(name + "_side_alt")}, {"when": {"west": "true"}, "apply": at(name + "_side_alt", 90)},
            {"when": {"north": "false"}, "apply": at(name + "_noside")}, {"when": {"east": "false"}, "apply": at(name + "_noside_alt")},
            {"when": {"south": "false"}, "apply": at(name + "_noside_alt", 90)}, {"when": {"west": "false"}, "apply": at(name + "_noside", 270)}]})
        item(name, flat=TEX + name), loot(name)
        craft(name, 8, rows, S=s, P=p)
        tag("block/mineable/axe", [name])


def door():
    """Seen from the west, looking east. Open, it is in the wall, to the side of its hinge: north if left."""
    name = "lattice_door"
    for half in ("bottom", "top"):
        for hinge in ("left", "right"):
            # The handle is on the side that closes
            west, east = ([0, 0, 16, 16], [16, 0, 0, 16]) if hinge == "left" else ([16, 0, 0, 16], [0, 0, 16, 16])
            for suffix, z in (("", 0), ("_open", -13 if hinge == "left" else 13)):
                thin = {"north": [0, 0, 2, 16], "south": [0, 0, 2, 16], "up": [0, 0, 2, 16], "down": [0, 0, 2, 16]}
                model(f"{name}_{half}_{hinge}{suffix}", {"all": f"door_{half}", "particle": "murim_planks"}, [box([7.05, 0, z], [8.95, 16, 16 + z], "#all",
                      tuple(s for s in SIDES if s != ("up" if half == "bottom" else "down")), uv=thin | {"west": west, "east": east}, cull=False)], ambientocclusion=False)
    model("nothing", {"particle": "murim_planks"}, parent="minecraft:block/block")
    table = {}
    for f, t in TURN.items():
        for half, part in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for opened in ("false", "true"):
                    key = f"facing={f},half={half},hinge={hinge},open={opened},sliding="
                    table[key + "false"] = at(f"{name}_{part}_{hinge}" + ("_open" if opened == "true" else ""), t)
                    table[key + "true"] = at("nothing")
    variants(name, table)
    item(name, flat="ctdmod:item/murim/lattice_door"), loot(name, "door")
    craft(name, 3, ["LL", "PP", "PP"], L="square_lattice", P="murim_planks")
    tag("block/mineable/axe", [name])
    for kind in ("block", "item"):
        tag(f"{kind}/wooden_doors", [name])


# --- Street

def cloths():
    for colour, wool in CLOTHS.items():
        name, sheet = f"{colour}_awning", f"{colour}_canvas"
        table = {}
        for half, part in (("bottom", "low"), ("top", "high")):
            for hem, suffix in (("false", ""), ("true", "_valance")):
                obj_model(f"{colour}_awning_{part}{suffix}", f"awning_{part}{suffix}", {"cloth": name, "valance": f"{colour}_valance", "particle": name}, **CUTOUT)
                for f, t in TURN.items():
                    table[f"facing={f},half={half},valance={hem}"] = at(f"{colour}_awning_{part}{suffix}", t)
        variants(name, table)
        item(name, flat=f"{TEX}{colour}_valance"), loot(name)
        model(sheet, {"all": sheet, "particle": sheet}, [box([0, 14, 0], [16, 14.5, 16], "#all")])
        variants(sheet, {"": at(sheet)})
        item(sheet, flat=TEX + sheet), loot(sheet)
        craft(name, 4, ["CWC", "S S"], C=f"minecraft:{wool}_wool", W="minecraft:white_wool", S="minecraft:stick")
        craft(sheet, 4, ["CSC"], C=f"minecraft:{wool}_wool", S="minecraft:string")


def lantern_boxes(top, wide, cord, tassel):
    """Its top, the width of its body, the length of its cord and of its tassel."""
    c, r, high = 8, wide / 2, wide * .8
    y = top - cord - 1
    cap = {s: [6, 1, 10, 2] for s in SIDES}
    body = {s: [1, 4, 15, 12] for s in ("north", "south", "east", "west")} | {s: [4, 3, 12, 4] for s in ("up", "down")}
    ring = lambda v: {s: [2, v, 14, v + 1] for s in SIDES}
    parts = [box([c - r / 2, y, c - r / 2], [c + r / 2, y + 1, c + r / 2], "#all", uv=cap, cull=False),
             box([c - r + 1, y - 1, c - r + 1], [c + r - 1, y, c + r - 1], "#all", uv=ring(3), cull=False),
             box([c - r, y - 1 - high, c - r], [c + r, y - 1, c + r], "#all", uv=body, cull=False),
             box([c - r + 1, y - 2 - high, c - r + 1], [c + r - 1, y - 1 - high, c + r - 1], "#all", uv=ring(12), cull=False),
             box([c - r / 2, y - 3 - high, c - r / 2], [c + r / 2, y - 2 - high, c + r / 2], "#all", uv=cap, cull=False)]
    if cord:
        parts.append(box([7.5, top - cord, 7.5], [8.5, top, 8.5], "#cord", ("north", "south", "east", "west"), uv={s: [0, 0, 1, cord] for s in SIDES}, cull=False))
    if tassel:
        parts.append(box([7.25, y - 3 - high - tassel, 7.25], [8.75, y - 3 - high, 8.75], "#all", uv={s: [6, 4, 7, 6] for s in SIDES}, cull=False))
    return parts


# From where to where the string goes, for each of its models
STRING_ENDS = {"": (0, 16), "_start": (-8, 16), "_end": (0, 24), "_both": (-8, 24)}


def lanterns():
    look = {"all": "lantern", "cord": "gray_edge", "particle": "lantern"}
    name, string = "red_paper_lantern", "lantern_string"
    model(name, look, lantern_boxes(12, 10, 0, 0), ambientocclusion=False)
    model(name + "_hanging", look, lantern_boxes(16, 10, 1, 2), ambientocclusion=False)
    variants(name, {f"hanging={h}": at(name + ("_hanging" if h == "true" else "")) for h in ("true", "false")})
    item(name, flat=TEX + "lantern"), loot(name)
    # At its ends it goes on to the middle of the post, and is tied around it
    for end, (x0, x1) in STRING_ENDS.items():
        knots = [box([x - 2.1, 13.75, 5.9], [x + 2.1, 15.25, 10.1], "#cord", uv={s: [0, 0, 4, 1.5] for s in SIDES}, cull=False) for x in (x0, x1) if x not in (0, 16)]
        spans = [box([a, 15, 7.5], [b, 15.75, 8.5], "#cord", uv={s: [0, 0, b - a, 1] for s in SIDES}, cull=False) for a, b in ((x0, 0), (0, 16), (16, x1)) if a < b]
        model(string + end, look, spans + knots, ambientocclusion=False)
    model(string + "_lantern", look, lantern_boxes(15, 6, 2, 2), ambientocclusion=False)
    parts = []
    for axis, turn in (("x", 0), ("z", 90)):
        parts += [{"when": {"axis": axis, "start": str(x0 < 0).lower(), "end": str(x1 > 16).lower()}, "apply": at(string + end, turn)} for end, (x0, x1) in STRING_ENDS.items()]
        parts.append({"when": {"axis": axis, "lantern": "true"}, "apply": at(string + "_lantern", turn)})
    states(string, {"multipart": parts})
    model(string + "_item", look, [box([0, 15, 7.5], [16, 15.75, 8.5], "#cord", uv={s: [0, 0, 16, 1] for s in SIDES}, cull=False)] + lantern_boxes(15, 6, 2, 2))
    item(string, string + "_item"), loot(string)
    craft(name, 2, [" G ", "PTP", " R "], G="minecraft:gold_nugget", P="minecraft:paper", T="minecraft:torch", R="minecraft:red_dye")
    craft(string, 4, ["SSS", " L "], S="minecraft:string", L=name)
    tag("block/mineable/axe", [name])


def signs():
    # The bracket, from a wall to the west, and the ropes of the board
    model("sign_bracket", {"wood": "murim_beam", "particle": "murim_planks"}, [
        box([0, 13, 7], [16, 15, 9], "#wood", uv={s: [0, 6, 16, 8] for s in ("north", "south", "up", "down")} | {s: [2, 2, 4, 4] for s in ("east", "west")}, cull=False),
        box([0, 9, 6.5], [1.5, 16, 9.5], "#wood", uv={s: [0, 4, 2, 11] for s in SIDES}, cull=False)], ambientocclusion=False)
    for sign, stuff in SIGNS.items():
        name = f"{sign}_sign"
        sides = {"all": "#wood", "east": "#face"}
        model(name, {"face": name, "wood": "murim_beam", "particle": "murim_planks"}, [box([0, 0, 0], [2, 16, 16], sides, uv={s: [0, 6, 16, 8] for s in ("up", "down")} | {s: [0, 0, 2, 16] for s in ("north", "south")}, turn={"up": 90, "down": 90}, cull=False)])
        look = {"face": f"{sign}_sign_drawing", "wood": "murim_beam", "cord": "gray_edge", "particle": "murim_planks"}
        ropes = [box([x, 12, 7.75], [x + .5, 13, 8.25], "#cord", ("north", "south", "east", "west"), uv={s: [0, 0, 1, 1] for s in SIDES}, cull=False) for x in (4.5, 13)]
        model(name + "_board", look, [box([3, 0, 7.25], [15, 12, 8.75], {"all": "#wood", "north": "#face", "south": "#face"},
              uv={s: [0, 0, 16, 16] for s in ("north", "south")} | {s: [0, 6, 12, 8] for s in ("up", "down")} | {s: [0, 0, 2, 12] for s in ("east", "west")}, cull=False)] + ropes, ambientocclusion=False)
        parts = []
        for f, t in TURN.items():
            parts += [{"when": {"facing": f, "hanging": "false"}, "apply": at(name, t)}] + [{"when": {"facing": f, "hanging": "true"}, "apply": at(n, t)} for n in ("sign_bracket", name + "_board")]
        states(name, {"multipart": parts})
        item(name, flat=TEX + name), loot(name)
        craft(name, 1, ["PPP", "NXN"], P="murim_planks", N="minecraft:gold_nugget", X=f"minecraft:{stuff}")
    tag("block/mineable/axe", [f"{s}_sign" for s in SIGNS])


def banners():
    """Their cloth is drawn by the game (SectBannerRenderer). A pole of lacquer, and the bar the cloth hangs from."""
    for size, high, wide in (("small", 66, 18), ("great", 122, 34)):
        obj = Obj(f"banner_mast_{size}")
        for x0, y0, z0, x1, y1, z1 in ((6.5, 0, 6.5, 9.5, high, 9.5), (7, high - 6, 8 - wide / 2, 12, high - 4, 8 + wide / 2), (4, 0, 4, 12, 4, 12)):
            for y in range(int(y0), int(y1), 16):
                top = min(y + 16, y1)
                for a, b in (((x0, z0), (x0, z1)), ((x0, z1), (x1, z1)), ((x1, z1), (x1, z0)), ((x1, z0), (x0, z0))):
                    n = max(1, int((abs(b[0] - a[0]) + abs(b[1] - a[1])) // 16))
                    for i in range(n):
                        p, q = ([a[k] + (b[k] - a[k]) * t / n for k in (0, 1)] for t in (i, i + 1))
                        w = min(16, abs(q[0] - p[0]) + abs(q[1] - p[1]))
                        obj.face("side", (p[0], y, p[1], 4, 16), (q[0], y, q[1], 4 + min(w, 12), 16), (q[0], top, q[1], 4 + min(w, 12), 16 - (top - y)), (p[0], top, p[1], 4, 16 - (top - y)))
            obj.face("side", (x0, y1, z0, 4, 0), (x0, y1, z1, 4, 4), (x1, y1, z1, 8, 4), (x1, y1, z0, 8, 0))
            obj.face("side", (x0, y0, z0, 4, 0), (x1, y0, z0, 8, 0), (x1, y0, z1, 8, 4), (x0, y0, z1, 4, 4))
        obj.save()
        obj_model(f"banner_mast_{size}", f"banner_mast_{size}", {"side": "lacquer_pillar", "particle": "lacquer_planks"})
    for sect in SECTS:
        name = f"{sect}_banner"
        variants(name, {"": at("nothing")})
        item(name, flat=f"ctdmod:item/murim/{name}"), loot(name)
    tag("block/mineable/axe", [f"{s}_banner" for s in SECTS])


if __name__ == "__main__":
    shapes()
    for colour, args in ROOFS.items():
        roofs(colour, *args)
    for args in WOODS.items():
        woods(*args)
    for part in (walls, framed, garden, lattices, door, cloths, lanterns, signs, banners):
        part()
