"""Draws the decorative blocks of the sects: models, textures, block states, loot tables.

    py tools/decor/alchemy_room_blocks.py

Rules kept here, so that the blocks stay pretty and cheap:
- everything still is a plain baked model: it goes in the chunk mesh, no block entity, no renderer;
- one texel per model unit, one small atlas per block, identical faces share their texels, hidden faces are not written;
- what glows is a full-bright face with a small animated texture; textures are 16, 32 or 64 wide so the atlas keeps its mipmaps.
The front of every model is the south (+z).
"""
import json, math, struct, zlib
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod"
DATA = Path(__file__).resolve().parents[2] / "src/main/resources/data/ctdmod"


def rgb(code, a=255):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


# dark to light; the hue slides towards violet in the shadows and yellow in the lights
RAMP = {name: [rgb(c) for c in codes.split()] for name, codes in {
    "lacquer": "3a0d18 5e141c 8a1f20 b03427 d4553a",
    "wood": "1f1214 332019 4b3021 66452b 8a633c",
    "pale": "5c4028 7d5a34 a17a45 c49d5e e0c284",
    "bronze": "3b2418 63401c 936424 c08f37 ecc768",
    "gold": "7a4512 ad711c d99f2f f5cb55 fff0a4",
    "jade": "123f42 1f6656 34916e 62bb8d a5e2bb",
    "paper": "8f6b3c bd9550 dfc073 f2dc9b fff4cc",
    "straw": "6b4c24 927034 b8954a d6b868 efda94",
    "cloth": "7d3512 a8521a d07a2a eda34a ffd07c",
    "silver": "47506a 6f7d93 9aa8b8 c4d0d8 f1f7f6",
    "leaf": "1c3a2c 2d5a2e 48803a 74a84c abcf6c",
    "slate": "14161f 1e222e 2b3140 3c4557 556176",
    "cream": "85705f b39d82 d8c6a6 efe3c8 fffaea",
    "rose": "7a2f55 ab4c74 d5779a f0a6bc ffd6dc",
}.items()}
GLOW = {"qi": ["1fa3b0", "36d0cb", "7ff5e4", "e4fffa"], "fire": ["c4331c", "f0662a", "ffa84f", "fff0c0"], "wood": ["2c8a3c", "55bd4a", "a2ee78", "f0ffd2"]}
GLOW = {k: [rgb(c) for c in v] for k, v in GLOW.items()}
CLEAR = (0, 0, 0, 0)
FULL = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
SIDES = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1)}


def noise(*n):
    h = zlib.crc32(struct.pack(f"{len(n)}i", *map(int, n)))
    return h / 0xffffffff


def png(path, w, h, pixel):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = b"".join(b"\0" + b"".join(bytes(pixel(x, y)) for x in range(w)) for y in range(h))
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2) + "\n", "utf8")


# ---------------------------------------------------------------- painters: (u, v, w, h, side) -> colour
def shade(ramp, k):
    return RAMP[ramp][max(0, min(4, k))]


def plain(ramp, base=2):
    """Lit from the top left: a light edge, a dark edge, nothing else."""
    def paint(u, v, w, h, side):
        if side == "up":
            return shade(ramp, base + 1 + (u == 0 or v == 0) * (w > 2) - (w > 2 and h > 2 and (u == w - 1 or v == h - 1)))
        k = base + (v == 0 and h > 1) - (v == h - 1 and h > 2)
        return shade(ramp, k + (u == 0 and w > 3) - (u == w - 1 and w > 3))
    return paint


def grain(ramp, seed=0, base=2, upright=False):
    """Long strokes along the plank, a light edge above and a dark one below."""
    def paint(u, v, w, h, side):
        along, across, size = (v, u, w) if upright else (u, v, h)
        if side in ("up", "down") and h > w:
            along, across, size = v, u, w
        stroke = noise(seed, across, (along + int(noise(seed, across) * 7)) // 7)
        k = base + (side == "up") + (stroke > .72) - (stroke < .22)
        if size > 2:
            k += (across == 0) - (across == size - 1)
        return shade(ramp, k)
    return paint


def flat(colour):
    return lambda u, v, w, h, side: colour


# ---------------------------------------------------------------- models
class Model:
    def __init__(self, name, particle, occlusion=True, scale=1, tilt=0, origin="center"):
        """`occlusion`: off for what is turned and higher than its block, or the game darkens it towards the top.
        `scale`: the file is written that much smaller and grown back by the loader, for what goes past 3 blocks.
        `tilt`: degrees around the x axis, for the whole model."""
        self.name, self.particle, self.boxes, self.extra, self.occlusion = name, particle, [], {}, occlusion
        self.scale, self.tilt, self.origin = scale, tilt, origin

    def box(self, x, y, z, w, h, d, paint, turn=None, glow=None, only=None, skip=()):
        """`paint` is a painter or one per side. `turn`: (axis, angle), around the middle. `glow`: texture that shines instead of a painter."""
        self.boxes.append(dict(a=(x, y, z), b=(x + w, y + h, z + d), paint=paint, turn=turn, glow=glow, only=only, skip=skip))
        return self

    def hidden(self, box, side):
        """Wholly against, or inside, another upright box."""
        if box["turn"] or box["only"]:
            return False
        axis, far = SIDES[side]
        at = box["b" if far else "a"][axis]
        others = [i for i in range(3) if i != axis]
        for o in self.boxes:
            if o is box or o["turn"] or o["only"] or o["glow"]:
                continue
            inside = o["a"][axis] <= at < o["b"][axis] if far else o["a"][axis] < at <= o["b"][axis]
            if inside and all(o["a"][i] <= box["a"][i] and box["b"][i] <= o["b"][i] for i in others):
                return True
        return False

    def save(self):
        faces, images = [], {}
        elements = []
        for box in self.boxes:
            size = [q - p for p, q in zip(box["a"], box["b"])]
            small = lambda p: [round((c - 8) / self.scale + 8, 4) for c in p] if self.scale != 1 else list(p)
            element = {"from": small(box["a"]), "to": small(box["b"]), "faces": {}}
            if box["turn"]:
                element["rotation"] = {"angle": box["turn"][1], "axis": box["turn"][0], "origin": small([(p + q) / 2 for p, q in zip(box["a"], box["b"])])}
            for side, (axis, far) in SIDES.items():
                if box["only"] and side not in box["only"] or side in box["skip"] or self.hidden(box, side):
                    continue
                w = size[0] if axis != 0 else size[2]
                h = size[1] if axis != 1 else size[2]
                face = {}
                if box["glow"]:
                    texture, tw, th = box["glow"]
                    self.extra[texture] = f"ctdmod:block/decor/{texture}"
                    face = {"uv": [0, 0, 16 * w / tw, 16 * h / th], "texture": "#" + texture}
                else:
                    paint = box["paint"]
                    if isinstance(paint, dict):
                        paint = paint.get(side, paint["all"])
                    w, h = max(1, round(w)), max(1, round(h))
                    image = tuple(tuple(paint(u, v, w, h, side) for u in range(w)) for v in range(h))
                    images[image] = None
                    faces.append((face, image))
                    face["texture"] = "#all"
                edge = box["b" if far else "a"][axis]
                if self.scale == 1 and not self.tilt and not box["turn"] and edge == (16 if far else 0) and all(0 <= box["a"][i] and box["b"][i] <= 16 for i in range(3)):
                    face["cullface"] = side
                element["faces"][side] = face
            if box["glow"]:
                element["shade"] = False
                element["neoforge_data"] = FULL
            if element["faces"]:
                elements.append(element)
        width, height = self.pack(images)
        for face, image in faces:
            x, y = images[image]
            uv = [x, y, x + len(image[0]), y + len(image)]
            face["uv"] = [16 * uv[0] / width, 16 * uv[1] / height, 16 * uv[2] / width, 16 * uv[3] / height]
        pixels = {}
        for image, (x, y) in images.items():
            for v, row in enumerate(image):
                for u, colour in enumerate(row):
                    pixels[x + u, y + v] = colour
        png(ASSETS / f"textures/block/decor/{self.name}.png", width, height, lambda x, y: pixels.get((x, y), CLEAR))
        write(ASSETS / f"models/block/decor/{self.name}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout", **({} if self.occlusion else {"ambientocclusion": False}),
            "textures": {"particle": self.particle, "all": f"ctdmod:block/decor/{self.name}", **self.extra},
            "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, 0, 0], "scale": [.6, .6, .6]}},
            **({"transform": {"origin": self.origin, "scale": self.scale, "rotation": {"x": self.tilt}}} if self.scale != 1 or self.tilt else {}),
            "elements": elements})
        print(f"{self.name:32} {sum(len(e['faces']) for e in elements):4} faces, {width}x{height}")

    @staticmethod
    def pack(images):
        """Shelves, tallest first, in the smallest square that holds them."""
        order = sorted(images, key=lambda i: (-len(i), -len(i[0])))
        for size in (16, 32, 64, 128, 256):
            x = y = shelf = 0
            for image in order:
                h, w = len(image), len(image[0])
                if x + w > size:
                    x, y, shelf = 0, y + shelf, 0
                if x + w > size or y + h > size:
                    break
                images[image] = (x, y)
                x, shelf = x + w, max(shelf, h)
            else:
                return size, size
        raise ValueError("too many texels")


def crystal(m, x, y, z, kind, w=3, h=5):
    """A cut crystal: a turned prism and its two points. (x, z) is its axis."""
    texture = (f"crystal_{kind}", 16, 16)
    m.box(x - w / 2, y, z - w / 2, w, h, w, None, turn=("y", 45), glow=texture)
    m.box(x - w / 2 + .5, y - 1, z - w / 2 + .5, w - 1, h + 2, w - 1, None, turn=("y", 45), glow=texture)


def gourd(m, x, y, z, ramp, cord="lacquer"):
    m.box(x, y, z, 3, 2, 3, plain(ramp))
    m.box(x + 1, y + 2, z + 1, 1, 1, 1, flat(shade(cord, 3)))


def jar(m, x, y, z, ramp):
    m.box(x, y, z, 3, 3, 3, lambda u, v, w, h, s: shade("gold", 3) if v == 1 and s != "up" else plain(ramp)(u, v, w, h, s))


# ---------------------------------------------------------------- the blocks
def pill_shelf():
    m = Model("pill_shelf", "minecraft:block/red_nether_bricks")
    m.box(0, 0, 0, 1, 16, 7, grain("lacquer", 1, upright=True)).box(15, 0, 0, 1, 16, 7, grain("lacquer", 2, upright=True))
    m.box(1, 0, 0, 14, 16, 1, grain("wood", 3, 1))
    for i, y in enumerate((0, 5, 10, 15)):
        m.box(1, y, 1, 14, 1, 6, grain("lacquer", 4 + i))
    for x in (1, 14):                                                  # brass brackets under the top
        m.box(x, 14, 6, 1, 1, 1, plain("gold"))
    gourd(m, 2, 1, 3, "jade"), jar(m, 6, 1, 3, "lacquer"), gourd(m, 11, 1, 2, "cream")
    m.box(2, 6, 2, 6, 1, 4, plain("wood", 3))                          # the tray of glowing pills
    for x, z, kind in ((3, 3, "fire"), (5, 4, "qi"), (6, 2, "wood")):
        m.box(x, 7, z, 1, 1, 1, None, glow=(f"crystal_{kind}", 16, 16))
    jar(m, 10, 6, 3, "jade")
    gourd(m, 2, 11, 3, "silver"), gourd(m, 6, 11, 2, "cloth")
    m.box(10, 11, 2, 1, 3, 3, plain("paper")).box(11, 11, 2, 1, 3, 3, plain("jade")).box(12, 11, 2, 1, 3, 3, plain("lacquer", 3))
    m.save()


def drawers(rows, seed):
    """Front of the apothecary cabinet; `rows` holds the first line and the height of each row of drawers."""
    def paint(u, v, w, h, side):
        row = next(((n, v - top, size) for n, (top, size) in enumerate(rows) if top <= v < top + size), None)
        a = u % 5 - 1
        if row is None or a < 0:
            return shade("wood", 0)
        n, b, size = row
        k = 3 if b == 0 else 1 if b == size - 1 else 2
        return shade("lacquer", k + (a == 0 and b < size - 1) - (a == 3) + (noise(seed, u // 5, n) > .7 and 0 < b < size - 1))
    return paint


def handles(m, rows, height, skip=None):
    for n, (top, size) in enumerate(rows):
        for c in range(3):
            if (n, c) != skip:
                m.box(2 + 5 * c, height - top - size // 2 - 1, 13, 2, 1, 1, plain("gold", 3))


def apothecary_cabinet():
    rows = [(1, 4), (6, 4), (11, 4)]
    m = Model("apothecary_cabinet_body", "minecraft:block/dark_oak_planks")
    m.box(0, 0, 0, 16, 16, 13, {"all": grain("wood", 11), "south": drawers(rows, 1)})
    handles(m, rows, 16)
    m.save()
    for name, dressed in (("apothecary_cabinet_bare", False), ("apothecary_cabinet", True)):
        rows = [(0, 3), (4, 4), (9, 4)]
        m = Model(name, "minecraft:block/dark_oak_planks")
        m.box(0, 0, 0, 16, 14, 13, {"all": grain("wood", 11), "south": drawers(rows, 2)})
        m.box(0, 14, 0, 16, 2, 14, grain("lacquer", 12))
        handles(m, rows, 14, (1, 2))
        m.box(11, 6, 13, 4, 4, 2, {"all": plain("lacquer"), "up": lambda u, v, w, h, s: shade("leaf", 2 + (u + v) % 2) if 0 < u < 3 else shade("wood", 1)})
        m.box(12, 7, 15, 2, 1, 1, plain("gold", 3))                    # a drawer left open on its herbs
        if dressed:
            m.box(2, 16, 4, 6, 2, 5, {"all": plain("bronze"), "up": lambda u, v, w, h, s: shade("bronze", 3) if u in (0, w - 1) or v in (0, h - 1) else shade("leaf", 1 + (u * 2 + v) % 3)})
            m.box(4, 18, 5, 2, 1, 2, plain("leaf", 3))
            m.box(11, 16, 5, 3, 3, 3, plain("jade", 3)).box(12, 19, 6, 1, 1, 1, plain("jade")).box(11, 20, 5, 3, 1, 3, plain("gold"))
        m.save()


def scroll_rack():
    ends = ["jade", "cloth", "lacquer", "leaf"]
    for name, dressed in (("scroll_rack_body", False), ("scroll_rack", True)):
        m = Model(name, "minecraft:block/dark_oak_planks")
        m.box(0, 0, 0, 16, 16, 8, {"all": grain("wood", 21), "south": flat(shade("wood", 0))}, skip=())
        m.box(0, 0, 8, 1, 16, 2, grain("lacquer", 22, upright=True)).box(15, 0, 8, 1, 16, 2, grain("lacquer", 23, upright=True))
        for i, y in enumerate((0, 5, 10, 15)):
            m.box(1, y, 8, 14, 1, 2, grain("lacquer", 24 + i))
        for row, places in enumerate(((1, 5, 8, 12), (2, 6, 11), (1, 4, 9, 12))):
            for i, x in enumerate(places):
                colour = ends[(i + row * 3) % 4]
                y = 1 + 5 * row
                m.box(x, y, 8, 3, 3, 1 + (i + row) % 2, lambda u, v, w, h, s: shade("wood", 2) if s == "south" and u == v == 1 else plain("paper", 3)(u, v, w, h, s), skip=("north",))
                m.box(x + 1, y, 9.1 + (i + row) % 2, 1, 2, 0, lambda u, v, w, h, s, c=colour: shade(c, 3 - v), only=("south", "north"))
        if dressed:
            m.box(3, 16, 3, 10, 3, 3, lambda u, v, w, h, s: shade("lacquer", 3 - (v == h - 1)) if 4 <= u <= 5 and s not in ("east", "west") else plain("paper", 3)(u, v, w, h, s))
            m.box(2, 17, 4, 1, 1, 1, plain("gold")).box(13, 17, 4, 1, 1, 1, plain("gold"))
        m.save()


def cushion(name, rune):
    m = Model(name, "minecraft:block/hay_block_top")
    def straw(u, v, w, h, side):
        if side in ("up", "down"):
            ring = max(abs(u - (w - 1) / 2), abs(v - (h - 1) / 2))
            return shade("straw", 2 + int(ring) % 2 + (u + v < (w + h) / 2 - 3))
        return shade("straw", (3, 1, 2)[v % 3] + (u % 4 == 0) - (u % 4 == 2 and v % 3 == 1))
    m.box(1, 0, 4, 14, 3, 8, straw).box(4, 0, 1, 8, 3, 14, straw).box(2, 0, 2, 12, 3, 12, straw)
    m.boxes[0]["skip"] = m.boxes[1]["skip"] = ("up", "down")           # the top is one single picture, below
    m.boxes[2]["skip"] = ("up",)
    def top(u, v, w, h, side):
        a, b = min(u, w - 1 - u), min(v, h - 1 - v)
        return CLEAR if min(a, b) < 3 and max(a, b) < 3 and a + b < 4 and (a, b) not in ((1, 1), (1, 2), (2, 1), (2, 2)) or a == 0 and b < 3 or b == 0 and a < 3 else straw(u, v, w, h, side)
    m.box(1, 3, 1, 14, 0, 14, top, only=("up",))
    def cloth(u, v, w, h, side):
        if side != "up":
            return shade("cloth", 1 + (v == 0))
        a, b = abs(u - 3.5), abs(v - 3.5)
        if max(a, b) > 3:
            return shade("gold", 3 if u + v < 8 else 2)
        return shade("lacquer", 3) if a + b in (3, 4) and min(a, b) < 2 or a + b < 2 else shade("cloth", 3 if u + v < 7 else 2)
    m.box(4, 3, 4, 8, 1, 8, cloth)
    if rune:
        m.box(-8, .1, -8, 32, 0, 32, None, glow=("cushion_rune", 32, 32), only=("up",))
    m.save()


def crystal_lamps():
    for kind in GLOW:
        m = Model(f"crystal_lamp_{kind}", "minecraft:block/cut_copper")
        m.box(4, 0, 4, 8, 1, 8, plain("bronze")).box(5, 1, 5, 6, 1, 6, plain("bronze", 3))
        for x in (5, 10):
            for z in (5, 10):
                m.box(x, 2, z, 1, 8, 1, lambda u, v, w, h, s: shade("bronze", 3 if v in (0, 7) else 2 if s in ("south", "west") else 1))
        m.box(4, 10, 4, 8, 1, 8, plain("bronze"))
        for x in (4, 11):                                              # turned-up corners of a temple roof
            for z in (4, 11):
                m.box(x, 11, z, 1, 1, 1, plain("gold"))
        m.box(5, 11, 5, 6, 1, 6, plain("bronze")).box(7, 12, 7, 2, 2, 2, plain("gold"))
        crystal(m, 8, 3.5, 8, kind)
        m.save()


def formation_table():
    m = Model("formation_table", "minecraft:block/dark_oak_planks")
    for x in (1, 13):
        for z in (1, 13):
            m.box(x, 0, z, 2, 8, 2, grain("wood", 41, upright=True))
    m.box(2, 3, 2, 12, 1, 12, grain("wood", 42))
    def top(u, v, w, h, side):
        edge = min(u, v, w - 1 - u, h - 1 - v)
        if edge == 0:
            return shade("gold", 3 if u + v < 16 else 2)
        return shade("slate", 1 if edge == 1 else 2 + (noise(7, u // 3, v // 2) > .7))
    m.box(0, 8, 0, 16, 2, 16, {"all": grain("lacquer", 43), "up": top})
    m.box(0, 10.1, 0, 16, 0, 16, None, glow=("table_rune", 16, 16), only=("up",))
    m.box(3, 4, 8, 7, 2, 2, plain("paper", 3)).box(4, 4, 4, 5, 1, 3, plain("jade"))
    for ramp, x, z in (("lacquer", 2, 2), ("leaf", 11, 2), ("gold", 2, 13), ("silver", 11, 13)):
        m.box(x, 10, z, 1, 6, 1, plain("wood", 3))
        m.box(x + 1, 12, z + .5, 3, 4, 0, lambda u, v, w, h, s, r=ramp: CLEAR if v == 3 and u == 1 else shade(r, 3 - (v > 1) + (v == 0)), only=("north", "south"))
    crystal(m, 8, 12, 8, "qi", 2, 2)
    m.save()


def incense_burner():
    m = Model("incense_burner", "minecraft:block/cut_copper")
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)):
        m.box(x, 0, z, 2, 4, 2, plain("bronze"))
    def belly(u, v, w, h, side):
        if side in ("up", "down"):
            return shade("bronze", 1)
        if v == 2:
            return shade("jade", 3 if u % 3 else 4)
        return shade("bronze", 3 - (v > 2) - (v == 4) + (u == 1 and v < 2))
    m.box(2, 4, 3, 12, 5, 10, belly).box(3, 4, 2, 10, 5, 12, belly)
    m.box(1, 9, 2, 14, 1, 12, plain("gold"))
    for x in (0, 15):
        m.box(x, 8, 6, 1, 4, 1, plain("bronze", 3)).box(x, 8, 9, 1, 4, 1, plain("bronze", 3)).box(x, 12, 6, 1, 1, 4, plain("gold"))
    def lid(u, v, w, h, side):
        return shade("wood", 0) if side not in ("up", "down") and v == 0 and u % 3 == 1 else plain("bronze")(u, v, w, h, side)
    m.box(3, 10, 4, 10, 2, 8, lid)
    m.box(3.5, 10.5, 3.9, 9, 1, 8.2, None, glow=("embers", 16, 16), only=("north", "south"))
    m.box(5, 12, 6, 6, 1, 4, plain("bronze", 3)).box(7, 13, 7, 2, 2, 2, plain("gold"))
    m.save()


def herb_rack():
    m = Model("herb_rack", "minecraft:block/stripped_birch_log")
    def bamboo(u, v, w, h, side):
        return shade("pale", 0 if v % 7 == 6 else 3 if v % 7 == 0 else 2 + (u == 0) - (u == w - 1 and w > 1))
    for x in (0, 14):
        m.box(x, 0, 3, 2, 24, 2, bamboo)
    pole = lambda u, v, w, h, s: shade("pale", (3 if v == 0 or s == "up" else 1) - (u in (5, 12)))
    m.box(-1, 21, 3, 18, 1, 2, pole).box(-1, 12, 3, 18, 1, 2, pole)
    for x in (0, 14):                                                  # the red cords of the joints
        for y in (21, 12):
            m.box(x - .1, y - .1, 2.9, 2.2, 1.2, 2.2, flat(shade("lacquer", 2)))
    leafy = ("..#..", ".###.", "#####", "##.##", "#####", ".###.", ".#.#.")
    def bundle(x, top, ramp, flower):
        def paint(u, v, w, h, side):
            if v < 1:
                return shade("lacquer", 3) if u == 2 else CLEAR
            if leafy[v - 1][u] != "#":
                return CLEAR
            if v >= 6:
                return shade(flower, 3 - (v == 7))
            return shade(ramp, 3 - (u + v) % 2 - (v > 3) + (v == 2))
        for angle in (45, -45):
            m.box(x - 2.5, top - 8, 4, 5, 8, 0, paint, turn=("y", angle), only=("north", "south"))
    for x, ramp, flower in ((4, "leaf", "rose"), (8, "straw", "cloth"), (12, "leaf", "jade")):
        bundle(x, 21, ramp, flower)
    for x, ramp, flower in ((4, "straw", "lacquer"), (8, "leaf", "cloth"), (12, "leaf", "rose")):
        bundle(x, 12, ramp, flower)
    def basket(u, v, w, h, side):
        return shade("straw", 1 + (u + v) % 2 * 2 if side != "up" or 0 < u < w - 1 and 0 < v < h - 1 else 3)
    m.box(2, 0, 8, 12, 1, 7, basket)
    m.box(4, 1, 9, 8, 1, 4, lambda u, v, w, h, s: shade("leaf", 1 + (u // 2 + v) % 3))
    m.save()


# ---------------------------------------------------------------- the halls, the towers and the cave
def arhat_statue():
    m = Model("arhat_statue", "minecraft:block/gold_block")
    def petals(u, v, w, h, side):
        if side in ("up", "down"):
            return shade("gold", 1)
        a = min(u % 4, 3 - u % 4)
        return shade("gold", 1 if v == 0 and a == 0 else 3 if v == 0 or a else 2)
    m.box(1, 0, 3, 14, 3, 10, petals).box(3, 0, 1, 10, 3, 14, petals).box(2, 0, 2, 12, 3, 12, petals)
    robe = lambda u, v, w, h, s: shade("gold", 3 - (v > h * .6) - ((u + v) % 5 == 0) + (s == "up"))
    m.box(2, 3, 5, 12, 3, 8, robe).box(4, 3, 4, 8, 3, 10, robe)            # crossed legs
    def chest(u, v, w, h, side):
        if side == "south" and (u - v in (-1, 0) or u - v == 1 and v < 2):   # the sash, from the shoulder to the hip
            return shade("lacquer", 3 - (u - v == -1))
        return robe(u, v, w, h, side)
    m.box(5, 6, 5, 6, 8, 5, chest)
    m.box(3, 7, 5, 2, 6, 4, robe).box(11, 7, 5, 2, 6, 4, robe)
    m.box(3, 6, 8, 3, 2, 4, robe).box(10, 6, 8, 3, 2, 4, robe)             # forearms, hands joined on the lap
    m.box(6, 6, 11, 4, 1, 2, plain("gold", 3))
    def face(u, v, w, h, side):
        if side == "south":
            if v == 2 and u in (1, 3):
                return shade("gold", 0)
            if v == 4 and u == 2:
                return shade("gold", 1)
            if v == 0 and u == 2:
                return shade("lacquer", 3)
        return shade("gold", 4 if v < 2 and side != "down" else 3)
    m.box(5.5, 14, 5.5, 5, 5, 5, face)
    m.box(5, 14.5, 7, 1, 3, 1, flat(shade("gold", 2))).box(10, 14.5, 7, 1, 3, 1, flat(shade("gold", 2)))
    m.box(6.5, 19, 6.5, 3, 1, 3, plain("gold", 2))
    def halo(u, v, w, h, side):
        d = math.hypot(u - (w - 1) / 2, v - (h - 1) / 2)
        if d > 7:
            return CLEAR
        return shade("gold", 3 if d > 6 else 1) if d > 5 or int(math.atan2(v - 6.5, u - 6.5) * 8 / math.pi) % 2 else shade("lacquer", 2)
    m.box(1, 9.5, 4, 14, 14, 0, halo, only=("north", "south"))
    m.save()


def temple_banner():
    """Three blocks high; the block stands in the middle, the silk hangs along its back."""
    m = Model("temple_banner", "minecraft:block/red_wool")
    m.box(0, 30, 0, 16, 1, 2, plain("gold")).box(-1, 29.5, 0, 1, 2, 2, plain("gold", 3)).box(16, 29.5, 0, 1, 2, 2, plain("gold", 3))
    def silk(u, v, w, h, side):
        a, y = min(u, w - 1 - u), v % 14
        if v >= h - 4:                                                     # fringe
            return shade("gold", 3 - (v - h + 4) // 2) if u % 2 else CLEAR
        if v == h - 5 or v < 2:
            return shade("gold", 3 - v % 2)
        if a == 0:
            return shade("gold", 2)
        if a == 1:
            return shade("jade", 1)
        d = abs(u - (w - 1) / 2) + abs(y - 6.5)                            # a lotus in a lozenge, three times
        if 4.5 <= d < 5.6 or d < 1.6:
            return shade("gold", 3)
        if d < 4.5:
            return shade("jade", 2 + (d < 3))
        return shade("lacquer", 2 + (u < w // 2) - (noise(u, v // 5) > .8))
    m.box(2, -14, 1, 12, 44, 0, silk, only=("north", "south"))
    ribbon = lambda u, v, w, h, s: shade("cloth", 2 + (v // 3 + u) % 2) if v < h - 2 else shade("gold", 3)
    m.box(0, 4, 1.5, 2, 26, 0, ribbon, only=("north", "south")).box(14, 4, 1.5, 2, 26, 0, ribbon, only=("north", "south"))
    m.save()


def palace_lantern():
    m = Model("palace_lantern", "minecraft:block/red_wool")
    m.box(7.5, 14, 7.5, 1, 2, 1, plain("gold"))
    m.box(2, 12, 2, 12, 1, 12, plain("lacquer")).box(4, 13, 4, 8, 1, 8, plain("gold"))
    m.box(4, 3, 4, 8, 9, 8, None, glow=("lantern_silk", 16, 16), skip=("up", "down"))
    for x in (3, 12):
        for z in (3, 12):
            m.box(x, 2, z, 1, 10, 1, plain("lacquer"))
            m.box(x * 12 // 9 - 3 + (x == 12), 13, z * 12 // 9 - 3 + (z == 12), 2, 1, 2, plain("gold", 3))
            m.box(x, -4, z, 1, 6, 1, lambda u, v, w, h, s: shade("gold", 3) if v == 0 else shade("lacquer", 3 - v % 2))
    m.box(3, 2, 3, 10, 1, 10, plain("lacquer")).box(5, 1, 5, 6, 1, 6, plain("gold"))
    m.box(7, -2, 7, 2, 3, 2, plain("jade")).box(7, -9, 7, 2, 7, 2, lambda u, v, w, h, s: shade("lacquer", 3 - (u + v) % 2))
    m.save()


def lotus_vase():
    m = Model("lotus_vase", "minecraft:block/warped_planks")
    band = lambda u, v, w, h, s: shade("gold", 3) if v == h // 2 and s not in ("up", "down") else plain("jade")(u, v, w, h, s)
    m.box(5, 0, 5, 6, 1, 6, plain("gold")).box(4, 1, 4, 8, 6, 8, band).box(5, 7, 5, 6, 2, 6, plain("jade")).box(4, 9, 4, 8, 1, 8, plain("jade", 3))
    flower = ("....#......", "...###...#.", "..#####.###", "..#####.###", "...###..|#.", ".#..|...|..", "###.|..|...", "###.|.|....", ".|..|.|....", "..|.||.....", "...|||.....")
    def bloom(u, v, w, h, side):
        c = flower[v][u]
        return CLEAR if c == "." else shade("leaf", 2 + v % 2) if c == "|" else shade("rose", 4 - (v % 5) // 2 - (u % 4 == 0))
    for angle in (45, -45):
        m.box(2.5, 9, 8, 11, 11, 0, bloom, turn=("y", angle), only=("north", "south"))
    m.save()


def fruit_offering():
    m = Model("fruit_offering", "minecraft:block/orange_wool")
    m.box(5, 0, 5, 6, 2, 6, plain("bronze")).box(2, 2, 2, 12, 1, 12, plain("gold"))
    for x, y, z, ramp in ((3, 3, 3, "cloth"), (9, 3, 3, "rose"), (3, 3, 9, "rose"), (9, 3, 9, "cloth"), (6, 7, 6, "cloth")):
        m.box(x, y, z, 4, 4, 4, plain(ramp)).box(x + 1.5, y + 4, z + 1.5, 1, 1, 1, flat(shade("leaf", 3)))
    m.save()


def qi_geode():
    m = Model("qi_geode", "minecraft:block/tuff")
    rock = lambda u, v, w, h, s: shade("slate", 2 + (noise(u // 2, v, 9) > .6) + (s == "up"))
    m.box(2, 0, 3, 11, 2, 10, rock).box(4, 0, 1, 7, 1, 14, rock).box(4, 2, 5, 6, 1, 6, rock)
    crystal(m, 7.5, 3, 7.5, "qi", 4, 14)
    for x, z, w, h, axis, angle in ((11, 8, 3, 9, "z", -22.5), (4, 8, 3, 8, "z", 22.5), (8, 11, 3, 7, "x", 22.5), (7, 4, 2, 6, "x", -22.5)):
        m.box(x - w / 2, 1, z - w / 2, w, h, w, None, turn=(axis, angle), glow=("crystal_qi", 16, 16))
    m.save()


# ---------------------------------------------------------------- the lived-in floors
def sword_rack():
    """Two tiers of cradles; the renderer lays the weapons at z 10.5, on y 6 and 12."""
    m = Model("sword_rack", "minecraft:block/dark_oak_planks")
    black = lambda u, v, w, h, s: shade("slate", 1 + (v == 0 or s == "up") + (u == 0 and w > 1))
    m.box(1, 1, 7, 14, 2, 2, black)                                    # the rail that ties the feet, with a lotus in gold
    m.box(6, 1, 9.05, 4, 2, 0, lambda u, v, w, h, s: shade("gold", 3) if (u in (0, 3)) == (v == 0) or v else CLEAR, only=("south",))
    m.box(3, 8, 7, 10, 1, 1, black)
    for x in (2, 12):
        m.box(x, 0, 4, 2, 1, 9, plain("gold", 2)).box(x, 1, 5, 2, 1, 7, black)
        m.box(x, 2, 7, 2, 12, 2, black).box(x, 14, 7, 2, 1, 2, plain("gold"))
        for y in (4, 10):                                              # a cradle: an arm, its red felt, its gold lip
            m.box(x, y, 9, 2, 1, 4, black).box(x, y + 1, 9, 2, 1, 1, plain("lacquer")).box(x, y + 1, 12, 2, 2, 1, plain("gold"))
            m.box(x, y + 1, 10, 2, .3, 2, flat(shade("lacquer", 2)), only=("up",))
    m.save()


def folding_screen():
    """Two leaves per block; screens side by side make one long screen, and its mountains go on."""
    m = Model("folding_screen", "minecraft:block/dark_oak_planks", occlusion=False)
    def ridge(x, seed, low, high):
        return low + (high - low) * (.5 + .3 * math.sin(2 * math.pi * x / 16 + seed) + .2 * math.sin(4 * math.pi * x / 16 + seed * 2))
    def leaf(left):
        def paint(u, v, w, h, side):
            if side not in ("south", "north"):
                return shade("lacquer", 1)
            if u in (0, w - 1) or v in (0, h - 1):
                return shade("lacquer", 2 + (v == 0))
            if v in (1, h - 7) or v == h - 2:
                return shade("gold", 2)
            if v > h - 7:                                              # the lower panel, carved
                return shade("lacquer", 1 if (u + v) % 3 == 0 else 2)
            x, y = u + (0 if left else 8), h - v
            if math.hypot(x - 11.5, y - 23) < 2.2:
                return shade("lacquer", 3)
            if y < ridge(x, 4, 8, 13):
                return shade("jade", 1 if y > ridge(x, 4, 8, 13) - 1.5 else 2)
            if y < ridge(x, 1, 12, 20):
                return shade("jade", 2 if y > ridge(x, 1, 12, 20) - 1.5 else 3)
            return shade("paper", 3 if y > 14 + 2 * math.sin(x * math.pi / 8) else 4)   # gold sky above the mist
        return paint
    for x, angle in ((-.3, 22.5), (7.7, -22.5)):
        m.box(x, .5, 7.5, 8.6, 29, 1, leaf(x < 0), turn=("y", angle))
    for x, z in ((0, 9.7), (8, 6.3), (16, 9.7)):                       # hinges, on their feet
        m.box(x - .5, 0, z - .5, 1, 30, 1, lambda u, v, w, h, s: shade("gold", 3) if v in (0, 5, 24, h - 1) else shade("lacquer", 1))
    m.save()


def ink_scroll():
    """Hangs two blocks high: the block is the upper one."""
    m = Model("ink_scroll", "minecraft:block/white_wool")
    def silk(u, v, w, h, side):
        if u in (0, w - 1) or v < 4 or v > h - 5:
            return shade("jade", 1 + ((u + v) % 4 == 0))
        if u in (1, w - 2) or v in (4, h - 5):
            return shade("gold", 3)
        x, y = u - 2, h - 6 - v                                        # y: up from the bottom of the paper
        ink = lambda k: shade("slate", k)
        peak = 13 - 2.2 * abs(x - 5) if x < 7 else 9 - 1.5 * abs(x - 7)
        if math.hypot(x - 2.5, y - 12.5) < 1.7:
            return shade("lacquer", 3)
        if 6 < y < peak:
            return ink(3 if y > peak - 2 or (x + y) % 3 == 0 else 4)
        if y < 5 and y < 2.5 + 1.5 * math.sin(x * .8):
            return ink(1 + (x + y) % 2)
        if x == 2 and y < 7 or y in (6, 7) and 1 <= x <= 4 or y == 8 and 2 <= x <= 3:   # a pine on the near shore
            return ink(0)
        if (x, y) in ((8, 1), (8, 2)):
            return shade("lacquer", 3)                                 # the seal
        return shade("cream", 4 - (y in (4, 5)))
    m.box(2, -12, .5, 12, 26, 0, silk, only=("south", "north"))
    for y in (-13, 14):
        m.box(1, y, 0, 14, 1, 1, lambda u, v, w, h, s: shade("gold", 3) if u in (0, w - 1) else shade("wood", 2))
    m.box(7.5, 15, .2, 1, 1, .5, flat(shade("lacquer", 2)))
    m.save()


def tea_table():
    m = Model("tea_table", "minecraft:block/dark_oak_planks")
    for x in (1, 13):
        for z in (2, 12):
            m.box(x, 0, z, 2, 5, 2, plain("lacquer", 1))
    m.box(1, 3, 2, 14, 2, 12, grain("lacquer", 61, 1))
    m.box(0, 5, 1, 16, 1, 14, lambda u, v, w, h, s: shade("gold", 2) if s != "up" else grain("wood", 62)(u, v, w, h, s))
    m.box(3, 6, 4, 10, .5, 8, plain("pale"))                          # the bamboo tray
    clay = plain("lacquer", 1)
    m.box(6, 6.5, 6, 4, 3, 4, clay).box(7, 9.5, 7, 2, .7, 2, plain("lacquer", 2)).box(7.5, 10.2, 7.5, 1, .8, 1, plain("gold"))
    m.box(10, 8, 7.5, 2, 1, 1, clay).box(11.2, 8.6, 7.5, .8, 1, 1, clay)
    m.box(4.5, 7, 7.5, .6, 2.2, 1, clay).box(4.5, 9, 7.5, 1.5, .6, 1, clay)
    for x, z in ((1, 11.5), (13, 11.5), (1, 2.5), (13, 2.5)):
        m.box(x, 6, z, 2, 1.4, 2, lambda u, v, w, h, s: shade("leaf", 3) if s == "up" else shade("jade", 4))
    m.save()


def guqin_table():
    """The instrument is longer than its table, as in the paintings."""
    m = Model("guqin_table", "minecraft:block/dark_oak_planks")
    for x in (0, 14):
        m.box(x, 0, 5, 2, 8, 1, grain("wood", 71, 1, True)).box(x, 0, 10, 2, 8, 1, grain("wood", 72, 1, True))
        m.box(x, 0, 6, 2, 1, 4, plain("wood", 1)).box(x, 5, 6, 2, 1, 4, plain("wood", 1))
    m.box(2, 6, 5, 12, 2, 1, lambda u, v, w, h, s: CLEAR if v and 1 < u < w - 2 else shade("wood", 2))
    m.box(2, 6, 10, 12, 2, 1, lambda u, v, w, h, s: CLEAR if v and 1 < u < w - 2 else shade("wood", 2))
    m.box(-1, 8, 4, 18, 1, 8, grain("wood", 73, 2))
    def strings(u, v, w, h, side):
        if side != "up":
            return shade("lacquer", 0 if v else 1)
        if u in (2, w - 2):
            return shade("cream", 4)                                   # the bridge and the nut
        if v == 0 and u % 3 == 1:
            return shade("silver", 4)                                  # the marks of mother-of-pearl
        return shade("silver", 3) if v in (1, 3) and 2 < u < w - 2 else shade("lacquer", 1 - (v == h - 1))
    m.box(-3, 9.5, 5.5, 22, 1.5, 5, strings).box(-4, 9.5, 6.5, 1, 1.5, 3, plain("lacquer", 1))
    for x in (0, 15):
        m.box(x, 9, 6, 1, .5, 4, flat(shade("jade", 3)))
    for z in (6, 8):
        m.box(16, 8.4, z, 1, 1.1, 1, flat(shade("jade", 3)))
    m.box(16.5, 5, 7, 0, 4, 2, lambda u, v, w, h, s: shade("lacquer", 3 - (u + v) % 2), only=("east", "west"))
    m.save()


def penjing():
    m = Model("penjing", "minecraft:block/oak_log")
    glaze = lambda u, v, w, h, s: shade("jade", 3 if v == 0 else 1 if v == h - 1 else 2 - (u in (0, w - 1)))
    for x in (3, 11):
        m.box(x, 0, 5, 2, 1, 6, plain("wood", 1))
    m.box(2, 1, 4, 12, 3, 8, {"all": glaze, "up": lambda u, v, w, h, s: shade("jade", 3) if u in (0, w - 1) or v in (0, h - 1) else shade("leaf", 2 + (noise(u, v, 81) > .5))})
    m.box(11, 4, 8, 2, 2, 2, plain("slate", 3)).box(10, 4, 9, 1, 1, 2, plain("slate", 3))
    bark = grain("wood", 82, 2, True)                                  # a trunk that the wind has bent
    m.box(5, 4, 7, 2, 3, 2, bark).box(6, 6, 7, 2, 2, 2, bark).box(7, 8, 7, 2, 3, 2, bark).box(3, 7, 7.5, 3, 1, 1, bark).box(9, 9, 7.5, 3, 1, 1, bark)
    needles = lambda u, v, w, h, s: shade("leaf", (3 if s == "up" else 2 - (v == h - 1)) + (noise(u, v, w, 83) > .7) - (noise(u, v, w, 84) > .7))
    m.box(1, 8, 5, 5, 2, 6, needles).box(9, 10, 5, 6, 2, 6, needles).box(4, 11, 4, 7, 2, 8, needles).box(5, 13, 6, 4, 1, 4, needles)
    m.save()


def floor_lamp():
    m = Model("floor_lamp", "minecraft:block/dark_oak_planks")
    m.box(4, 0, 4, 8, 1, 8, plain("lacquer", 1))
    for x in (4, 11):
        for z in (4, 11):
            m.box(x, 1, z, 1, 22, 1, lambda u, v, w, h, s: shade("gold", 2) if v in (0, h - 1) else shade("lacquer", 1 + (s in ("south", "west"))))
    m.box(5, 6, 5, 6, 16, 6, None, glow=("lantern_silk", 16, 16), skip=("up", "down"))
    for y in (5, 22):
        m.box(5, y, 5, 6, 1, 6, plain("lacquer"))
    for y in (11, 16):                                                 # the lattice over the paper
        m.box(4.6, y, 4.6, 6.8, 1, 6.8, flat(shade("lacquer", 1)), skip=("up", "down"))
    m.box(3, 23, 3, 10, 1, 10, plain("gold", 1)).box(6, 24, 6, 4, 1, 4, plain("lacquer"))
    m.save()


# ---------------------------------------------------------------- what glows
def animated(name, size, frames, time, pixel):
    png(ASSETS / f"textures/block/decor/{name}.png", size, size * frames, lambda x, y: pixel(x, y % size, y // size / frames))
    write(ASSETS / f"textures/block/decor/{name}.png.mcmeta", {"animation": {"frametime": time, "interpolate": True}})


def glows():
    for kind, ramp in GLOW.items():
        def facet(u, v, t, ramp=ramp):
            wave = math.sin(2 * math.pi * (t - (v + u * .5) / 8))      # a light climbing along the facets
            return ramp[max(0, min(3, (2 if (u + v) % 4 < 2 else 1) + (wave > .75) - (wave < -.75)))]
        animated(f"crystal_{kind}", 16, 8, 5, facet)
    def silk(u, v, t):                                                   # lit paper, darker towards the ends, a coin painted on it
        d = abs(math.hypot(u % 8 - 3.5, v % 16 - 4) - 2.4)
        warm = math.sin(math.pi * (v % 16 + .5) / 9) + .12 * math.sin(2 * math.pi * t)
        return RAMP["lacquer"][3] if d < .5 else GLOW["fire"][max(1, min(3, round(3 * warm)))]
    animated("lantern_silk", 16, 4, 12, silk)
    def ember(u, v, t):
        heat = .5 + .5 * math.sin(2 * math.pi * (t + noise(u)))
        return GLOW["fire"][1 + round(heat * 2 * (.5 + noise(u, 3) / 2))] if u % 3 == 1 else CLEAR
    animated("embers", 16, 4, 8, ember)
    def cushion(u, v, t):
        x, y = u - 15.5, v - 15.5
        d, a = math.hypot(x, y), math.atan2(y, x) / (2 * math.pi) + .5
        if abs(d - 14.5) < .5:                                         # a brighter arc runs round the outer ring
            return GLOW["qi"][3 if (a - t) % .5 < .1 else 2]
        if abs(d - 12) < .5:                                           # the eight trigrams breathe between the rings
            place = a * 8 % 1
            return GLOW["qi"][2 if math.sin(2 * math.pi * (t * 2 + int(a * 8) / 8)) > 0 else 1] if .2 < place < .8 and not (int(a * 8) % 2 and .4 < place < .6) else CLEAR
        return CLEAR
    animated("cushion_rune", 32, 16, 5, cushion)
    def table(u, v, t):
        x, y = u - 7.5, v - 7.5
        d = math.hypot(x, y)
        line = abs(d - 5.5) < .5 or abs(d - 2.5) < .5 or abs(x) == abs(y) and 3 < d < 5
        if not line or min(u, v) < 1 or max(u, v) > 14:
            return CLEAR
        return GLOW["qi"][3 if abs(d - t * 9) < 1 else 2 if d > 3 else 1]   # a wave leaves the middle
    animated("table_rune", 16, 8, 6, table)
    def smoke(u, v):
        d = math.hypot(u - 7.5, v - 7.5) + 1.5 * noise(u // 2, v // 2)
        return (255, 255, 255, 0 if d > 7.5 else 90 if d > 5.5 else 160 if d > 3 else 210)
    png(ASSETS / "textures/particle/incense.png", 16, 16, smoke)
    write(ASSETS / "particles/incense.json", {"textures": ["ctdmod:incense"]})


# ---------------------------------------------------------------- the files around them
STACKED = {"apothecary_cabinet", "scroll_rack"}
BLOCKS = ["pill_shelf", "apothecary_cabinet", "meditation_cushion", "scroll_rack", "crystal_lamp_qi", "crystal_lamp_fire", "crystal_lamp_wood",
          "formation_table", "incense_burner", "herb_rack", "arhat_statue", "temple_banner", "palace_lantern", "lotus_vase", "fruit_offering",
          "qi_geode", "prayer_cushion", "sword_rack", "folding_screen", "ink_scroll", "tea_table", "guqin_table", "penjing", "floor_lamp"]


def states(name):
    variants = {}
    for facing, turn in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        looks = {"": name}
        if name in STACKED:
            looks = {",top=covered": name + "_body", ",top=dressed": name,
                     ",top=bare": name + ("_bare" if name == "apothecary_cabinet" else "_body")}
        for key, model in looks.items():
            variants[f"facing={facing}{key}"] = {"model": f"ctdmod:block/decor/{model}", **({"y": turn} if turn else {})}
    return {"variants": variants}


def main():
    for draw in (pill_shelf, apothecary_cabinet, scroll_rack, crystal_lamps, formation_table, incense_burner, herb_rack,
                 arhat_statue, temple_banner, palace_lantern, lotus_vase, fruit_offering, qi_geode,
                 sword_rack, folding_screen, ink_scroll, tea_table, guqin_table, penjing, floor_lamp, glows):
        draw()
    cushion("meditation_cushion", True)
    cushion("prayer_cushion", False)
    for name in BLOCKS:
        write(ASSETS / f"blockstates/{name}.json", states(name))
        write(ASSETS / f"models/item/{name}.json", {"parent": f"ctdmod:block/decor/{name}"})
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"ctdmod:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": f"ctdmod:blocks/{name}"})


if __name__ == "__main__":
    main()
