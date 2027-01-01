"""
The furniture of the murim villages: models, textures, states, loot, recipes, tags. The names are in the lang files, and the blocks
themselves in CTDFurniture.

    python tools/village/murim/furniture.py            (Python with numpy and Pillow, after blocks.py)

One texel per sixteenth of a block, one small sheet per piece. The front is to the south. Pieces that go by two: plain wood, and
lacquer with gold.
"""
import math

import numpy as np
import blocks as B
import textures as T
from textures import WOOD, LACQUER, GOLD, LIME, RED, GREEN, CLOTHS, STONE, PAPER, BLACK, OCHRE, P, V, h as hexa, rnd, clamp

BLUE, STRAW, LEATHER = CLOTHS["blue"], P("7a5f2c 97793c b3944f cbad66 dfc684 efdca6"), P("3a2116 55321f 71452a 8f5c39 ab764c c49465")
CHINA, BRONZE, IRON = P("8fa0b4 b3c1cf d3dce4 e8eef2 f6f9fa ffffff"), P("3f2a14 63441d 8c642a b5873a d6ab56 f0d085"), P("14161a 20242a 2e343c 3f4751 56606c 727d8a")
BRICK, JADE, SILK = P("4a2a20 653a2b 814c38 9a5f47 b1755a c78e72"), P("123f42 1f6656 34916e 62bb8d a5e2bb d8f6e2"), P("8a1b2c a82637 c63a46 dc5558 ec7a72 f7a698")
# How big a piece is in a slot: at most, and across for a big one
BIGGEST, ICON = .62, 10.5
SIDES = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1)}


# --- Painters: (u, v, width, height, side) -> colour

def solid(p, base=3):
    """Lit from above and from the left."""
    def f(u, v, w, h, side):
        i = base + (side == "up") - (side == "down")
        if h > 2:
            i += (v == 0) - (v == h - 1)
        if w > 2:
            i += (u == 0) - (u == w - 1)
        return clamp(p, i)
    return f


def grain(p, seed=0, base=3, upright=False):
    def f(u, v, w, h, side):
        long, wide, size = (v, u, w) if upright and side not in ("up", "down") or side in ("up", "down") and h > w else (u, v, h)
        k = rnd(wide, (long + int(rnd(wide, 0, seed) * 7)) // 6, seed + 1)
        i = base + (side == "up") - (side == "down") + (k > .78) - (k < .22)
        if size > 2:
            i += (wide == 0) - (wide == size - 1)
        return clamp(p, i)
    return f


def flat(c):
    return lambda u, v, w, h, side: c


def framed(inside, trim, only=("south", "north", "up", "east", "west")):
    """A line of trim, one in from the edge."""
    def f(u, v, w, h, side):
        if side in only and w > 5 and h > 3 and (u in (1, w - 2) and 0 < v < h - 1 or v in (1, h - 2) and 0 < u < w - 1):
            return trim(u, v, w, h, side)
        return inside(u, v, w, h, side)
    return f


def picture(rows, colours, under=None):
    """Drawn over another painter: '.' lets it through, ' ' is a hole."""
    rows = [r for r in rows.strip("\n").split("\n")]
    def f(u, v, w, h, side):
        c = rows[min(v, len(rows) - 1)][min(u, len(rows[0]) - 1)]
        return V if c == " " else colours[c] if c != "." else under(u, v, w, h, side)
    return f


def on(front, rest, *sides):
    sides = sides or ("south",)
    return lambda u, v, w, h, side: (front if side in sides else rest)(u, v, w, h, side)


def cloth(p, seed=0, folds=3):
    def f(u, v, w, h, side):
        return clamp(p, 3 + (side == "up") + (u % folds == 0) - (u % folds == folds - 1) - (rnd(u, v, seed) < .06))
    return f


def disc(p, rings, hole=V):
    """A round picture: the shade of each ring, from the middle."""
    def f(u, v, w, h, side):
        d = math.hypot(u - (w - 1) / 2, v - (h - 1) / 2) / (w / 2)
        if d > 1.04:
            return hole
        return clamp(p, rings[min(len(rings) - 1, int(d * len(rings)))] + (u + v < w * .7) - (u + v > w * 1.35))
    return f


class Style:
    def __init__(self, name, wood, trim, inlay):
        self.name, self.wood, self.trim, self.inlay = name, wood, trim, inlay

    def board(self, seed=0, base=3):
        return grain(self.wood, seed, base)

    def post(self, seed=0, base=3):
        return grain(self.wood, seed, base, True)


PLAIN = Style("murim", WOOD, solid(WOOD, 1), solid(WOOD, 5))
RICH = Style("red_lacquer", LACQUER, solid(GOLD, 3), solid(GOLD, 4))


class Piece:
    def __init__(self, name, particle="murim_planks"):
        self.name, self.particle, self.boxes = name, particle, []
        self.moving = None
        self.leaves = []

    def moves(self):
        """The boxes from here on, or all of them, are what a blow sets in motion."""
        self.moving = len(self.boxes)
        return self

    def leaf(self, name):
        """The boxes from here to the next one are a door, a lid or a drawer. How it opens: see CTDFurniture."""
        self.leaves.append((name, len(self.boxes)))
        return self

    def box(self, x, y, z, w, h, d, paint, turn=None, pivot=None, skip=()):
        """turn: (axis, degrees), around the pivot or the middle."""
        self.boxes.append(dict(a=(x, y, z), b=(x + w, y + h, z + d), paint=paint, turn=turn, pivot=pivot, skip=skip))
        return self

    def legs(self, x0, z0, x1, z1, y, size, paint):
        for x in (x0, x1 - size):
            for z in (z0, z1 - size):
                self.box(x, 0, z, size, y, size, paint)
        return self

    @staticmethod
    def hidden(box, side, boxes):
        axis, far = SIDES[side]
        if box["turn"]:
            return False
        at, others = box["b" if far else "a"][axis], [i for i in range(3) if i != axis]
        return any(o is not box and not o["turn"] and "holes" not in o and (o["a"][axis] <= at < o["b"][axis] if far else o["a"][axis] < at <= o["b"][axis])
                   and all(o["a"][i] <= box["a"][i] and box["b"][i] <= o["b"][i] for i in others) for o in boxes)

    def save(self):
        images, faces = {}, []

        for box in self.boxes:
            size = [q - p for p, q in zip(box["a"], box["b"])]
            shapes = {}
            for side, (axis, _) in SIDES.items():
                w, h = max(1, math.ceil(size[2 if axis == 0 else 0] - .01)), max(1, math.ceil(size[2 if axis == 1 else 1] - .01))
                shapes[side] = tuple(tuple(tuple(int(c) for c in box["paint"](u, v, w, h, side)) for u in range(w)) for v in range(h))
            if any(c[3] == 0 for image in shapes.values() for row in image for c in row):
                box["holes"] = True
            box["shapes"] = shapes

        def drawn(box, boxes):
            element = {"from": [round(c, 3) for c in box["a"]], "to": [round(c, 3) for c in box["b"]], "faces": {}}
            if box["turn"]:
                axis, angle = box["turn"]
                element["rotation"] = {"angle": angle, "axis": axis, "origin": list(box["pivot"] or [(p + q) / 2 for p, q in zip(box["a"], box["b"])])}
            for side, image in box["shapes"].items():
                if side in box["skip"] or self.hidden(box, side, boxes) or all(c[3] == 0 for row in image for c in row):
                    continue
                images[image] = None
                face = element["faces"][side] = {"texture": "#all"}
                faces.append((face, image))
            return element if element["faces"] else None

        for box in self.boxes:
            box["element"] = drawn(box, self.boxes)
        elements, moving = ([box["element"] for box in part if box["element"]] for part in (self.boxes, self.boxes[self.moving or 0:]))
        # Open, each part shows what the others hid
        ends = [start for _, start in self.leaves] + [len(self.boxes)]
        parts = {name: self.boxes[a:b] for name, a, b in zip(["still"] + [name for name, _ in self.leaves], [0] + ends, ends)} if self.leaves else {}
        parts = {name: [element for element in (drawn(box, boxes) for box in boxes) if element] for name, boxes in parts.items()}
        size = self.pack(images)
        sheet = np.zeros((size, size, 4), np.uint8)
        for image, (x, y) in images.items():
            sheet[y:y + len(image), x:x + len(image[0])] = np.array(image, np.uint8)
        for face, image in faces:
            x, y = images[image]
            face["uv"] = [16 * c / size for c in (x, y, x + len(image[0]), y + len(image))]
        T.save(f"block/murim/furniture/{self.name}", sheet)
        self.write(self.name, elements)
        if self.moving is not None:
            self.write(self.name + "_moving", moving)
            if self.moving:
                self.write(self.name + "_still", [e for e in elements if e not in moving])
        for name, part in parts.items():
            self.write(f"{self.name}_{name}", part)

    def write(self, name, elements):
        low, high = [min(e["from"][i] for e in elements) for i in range(3)], [max(e["to"][i] for e in elements) for i in range(3)]
        assert min(low) >= -16 and max(high) <= 32, name
        scale = round(min(BIGGEST, ICON / max(q - p for p, q in zip(low, high))), 3)
        gui = {"rotation": [30, 45, 0], "translation": [0, round((8 - (low[1] + high[1]) / 2) * scale * .87, 2), 0], "scale": [scale] * 3}
        B.model(f"furniture/{name}", {"all": f"furniture/{self.name}", "particle": self.particle}, elements,
                ambientocclusion=max(high) <= 16 and min(low) >= 0, display={"gui": gui}, **B.CUTOUT)

    @staticmethod
    def pack(images):
        order = sorted(images, key=lambda i: (-len(i), -len(i[0])))
        for size in (16, 32, 64, 128):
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
                return size
        raise ValueError("too many texels")


PIECES = []


def piece(two=False):
    def add(f):
        for style in ((PLAIN, RICH) if two else (None,)):
            m = Piece((style.name + "_" if style else "") + f.__name__, "murim_planks" if style is not RICH else "lacquer_planks")
            f(m, style) if two else f(m)
            PIECES.append(m)
        return f
    return add


# --- The house

def quilt(p, flower):
    def f(u, v, w, h, side):
        if side == "up":
            if v < 3:
                return LIME[5 - (v == 2)]
            if v == 3 or u in (0, w - 1):
                return flower
            a, b = (u - 1) % 7, (v - 4) % 7
            if (a, b) in ((3, 2), (3, 4), (2, 3), (4, 3)):
                return flower
            if (a, b) == (3, 3):
                return LIME[5]
            return clamp(p, 3 + ((u + v) % 7 == 0) - (rnd(u, v, 5) < .08))
        return clamp(p, 2 + (v == 0))
    return f


PILLOW = lambda p: lambda u, v, w, h, side: p[4] if u in (0, w - 1) else LIME[4 + (v < 2)]


def bedding(m, x, y, z, w, d, p, flower):
    m.box(x, y, z, w, 2, d, solid(LIME, 4)).box(x - .25, y + .5, z + 9, w + .5, 2.25, d - 9.5, quilt(p, flower)).box(x + 2, y + 2, z + 1.5, w - 4, 2, 5, PILLOW(p))


@piece()
def floor_mattress(m):
    m.box(0, 0, -16, 16, 1, 32, lambda u, v, w, h, s: GREEN[3] if s == "up" and u in (0, w - 1) else clamp(STRAW, 3 + (v % 2 == 0) - (rnd(u // 3, v, 7) < .15)))
    bedding(m, 1, 1, -15.5, 14, 30, BLUE, LIME[4])


@piece(True)
def canopy_bed(m, s):
    rich = s is RICH
    silk = SILK if rich else BLUE
    m.box(-1, 0, -15.5, 18, 6, 31, framed(s.board(1), s.trim)).box(-1.5, 6, -16, 19, 1, 32, s.trim)
    bedding(m, 0, 7, -15.5, 16, 30, silk, GOLD[4] if rich else LIME[4])
    for x in (-1, 15):
        for z in (-15.5, 13.5):
            m.box(x, 7, z, 2, 23, 2, s.post(3))
    m.box(-1.5, 28, -16, 19, 3, 32, on(lambda u, v, w, h, side: s.trim(u, v, w, h, side) if v == 1 and u % 4 != 3 else s.wood[2 + (v == 0)], s.board(4), "north", "south", "east", "west")).box(-2, 31, -16, 20, 1, 32, s.trim)
    # the back, in lattice, and the drawn curtains
    m.box(1, 15, -15.5, 14, 13, 1, lambda u, v, w, h, side: s.wood[3] if u % 4 in (0,) or v % 4 == 0 or side not in ("north", "south") else PAPER[4])
    for x in (-.6, 15.6):
        for z, d in ((-14, 5), (9, 5)):
            m.box(x, 8, z, 1, 20, d, lambda u, v, w, h, side: clamp(silk, 3 + (u % 2 == 0) - (v > 17)) if v not in (13, 14) else GOLD[4])
    for i, x in enumerate((1, 6, 11)):
        m.box(x, 25, 15, 4, 3 + (i != 1), .5, cloth(silk, 3, 2))


@piece(True)
def low_table(m, s):
    m.box(0, 6, 0, 16, 2, 16, framed(s.board(2, 4), s.trim, ("up",))).box(1, 4, 1, 14, 2, 14, on(lambda u, v, w, h, d: s.wood[2] if (u // 2) % 2 or v == 0 else s.trim(u, v, w, h, d), s.board(3, 2), "north", "south", "east", "west"))
    m.legs(1, 1, 15, 15, 4, 2, s.post(4)).legs(.5, .5, 15.5, 15.5, 1, 3, s.trim)


@piece(True)
def stool(m, s):
    m.box(3, 8, 3, 10, 2, 10, framed(s.board(5, 4), s.trim, ("up",))).legs(4, 4, 12, 12, 8, 2, s.post(6))
    for a in ((4, 3, 5, 1, 1, 6), (11, 3, 5, 1, 1, 6), (5, 3, 4, 6, 1, 1), (5, 3, 11, 6, 1, 1), (5, 7, 4.5, 6, 1, .5), (5, 7, 11, 6, 1, .5)):
        m.box(*a, s.trim)


@piece(True)
def bench(m, s):
    m.box(0, 8, 4, 16, 2, 8, framed(s.board(7, 4), s.trim, ("up",)))
    for x in (2, 12):
        for z in (4.5, 9.5):
            m.box(x, 0, z, 2, 8, 2, s.post(8))
        m.box(x + .5, 3, 6, 1, 1, 4, s.trim)
    m.box(4, 6.5, 7, 8, 1.5, 2, s.board(9, 2))


@piece(True)
def armchair(m, s):
    m.box(1, 8, 2, 14, 2, 13, framed(s.board(10, 4), s.trim, ("up",)))
    for x in (1.5, 12.5):
        m.box(x, 0, 12, 2, 15, 2, s.post(11)).box(x, 0, 2.5, 2, 24, 2, s.post(12)).box(x - .25, 14.5, 3, 2.5, 1.5, 12, s.board(13, 4)).box(x + .5, 3, 4, 1, 1, 8, s.trim)
    m.box(3.5, 2, 12.5, 9, 1, 1, s.trim).box(-.5, 23.5, 2.25, 17, 2, 2.5, s.board(14, 4)).box(4, 25.5, 2.5, 8, 1, 2, s.trim)
    m.box(5.5, 10, 3, 5, 13.5, 1, on(picture("""
.....
.ttt.
t...t
t.i.t
t...t
.ttt.
..t..
.....
.....
..t..
.t.t.
..t..
.....
.....
""", {"t": s.trim(1, 1, 3, 3, "south"), "i": RED[4] if s is PLAIN else JADE[3]}, s.post(15, 4)), s.post(15, 4), "south", "north"))
    m.box(3.5, 10, 5, 9, 1, 9, cloth(BLUE if s is PLAIN else SILK, 4, 3))


def inside(s, *sides):
    """What is seen once it is open: dark, between its boards."""
    return on(lambda u, v, w, h, side: s.wood[1] if u in (0, w - 1) or v in (0, h - 1) else BLACK[(u + v) % 5 == 0], s.board(17), *sides)


def shifted(paint, across, down=0):
    """A part of a wider picture."""
    return lambda u, v, w, h, side: paint(u + across, v + down, w, h, side)


def doors(s, w, h):
    """Two doors, their round plate and their rings."""
    def f(u, v, _, __, side):
        half = w // 2
        a = min(u, w - 1 - u)
        d = math.hypot(u - (w - 1) / 2, v - h * .5)
        if d < 2.7:
            return GOLD[2 + (v < h * .5) + (d < 1)]
        if u in (half - 1, half):
            return s.wood[1 + (u == half)]
        if a in (1, half - 2) and 1 <= v <= h - 2 or v in (1, h - 2) or v == h * 2 // 3:
            return s.trim(1, 1, 3, 3, side)
        return s.post(16)(u, v, w, h, side)
    return f


@piece(True)
def wardrobe(m, s):
    def shelves(u, v, w, h, side):
        return s.wood[2 + (v % 9 == 8)] if v % 9 in (7, 8) or u in (0, w - 1) else CHINA[3 + u % 2] if v % 9 > 3 and u % 5 in (1, 2, 3) and v < 18 else BLACK[0]
    m.box(0, 3, 2, 16, 26, 12, on(shelves, s.post(17))).box(-.5, 29, 1.5, 17, 1, 14, s.trim).box(0, 30, 2, 16, 1.5, 13, s.board(18, 4))
    m.box(0, 0, 3, 16, 3, 11, on(lambda u, v, w, h, d: V if 3 <= u < w - 3 and v > 0 and not (v == 1 and u in (3, w - 4)) else s.wood[2], s.board(18, 2), "south", "north", "east", "west"))
    m.leaf("left").box(0, 3, 14, 8, 26, 1, on(doors(s, 16, 26), s.post(17)))
    m.leaf("right").box(8, 3, 14, 8, 26, 1, on(shifted(doors(s, 16, 26), 8), s.post(17)))


@piece(True)
def trunk(m, s):
    straps = [(x, solid(BRONZE, 3)) for x in (2.5, 11.5)]
    m.box(0, 1, 2, 16, 8, 12, on(inside(s, "up"), framed(s.board(19), s.trim), "up")).box(1, 0, 3, 14, 1, 10, s.board(21, 1))
    for x, bronze in straps:
        m.box(x, 1, 1.5, 2, 8, 13, on(inside(s, "up"), bronze, "up"), skip=("up",))
    m.leaf("lid").box(-.25, 9, 1.75, 16.5, 4, 12.5, on(inside(s, "down"), framed(s.board(20, 4), s.trim, ("up",)), "down"))
    for x, bronze in straps:
        m.box(x, 9, 1.5, 2, 4.25, 13, bronze, skip=("down",))
    m.box(6, 7, 14.25, 4, 4, .75, on(picture("bbbb\nb..b\nbkkb\nbbbb", {"b": BRONZE[4], "k": BLACK[1]}, flat(BRONZE[5])), flat(BRONZE[3])))


@piece(True)
def dresser(m, s):
    def drawers(u, v, w, h, side):
        a, b = u % 8, v % 4
        if b == 3 or a == 7 and u < 15 or v == 0:
            return s.wood[1]
        if b == 1 and a in (3, 4):
            return GOLD[3 + (a == 3)]
        return s.trim(1, 1, 3, 3, side) if s is RICH and b == 0 else s.wood[4 - (a == 6)]
    m.box(0, 2, 2, 16, 8, 13, on(shifted(drawers, 0, 4), s.board(22))).box(0, 10, 2, 16, 4, 12, on(inside(s), s.board(22))).box(-.5, 14, 1.5, 17, 2, 14, framed(s.board(23, 4), s.trim, ("up",))).legs(0, 2, 16, 15, 2, 2.5, s.trim)
    m.leaf("drawer").box(0, 10, 14, 16, 4, 1, on(drawers, s.board(22))).box(1, 10.5, 5, 14, 3, 9, inside(s, "up"))


@piece(True)
def mirror(m, s):
    m.box(3, 0, 5, 10, 3, 7, on(lambda u, v, w, h, d: GOLD[4] if v == 1 and u in (4, 5) else s.board(24)(u, v, w, h, d), s.board(24))).box(2.5, 3, 4.5, 11, 1, 8, s.trim)
    for x in (2.5, 12):
        m.box(x, 4, 7.5, 1.5, 8, 1.5, s.post(25)).box(x - .25, 12, 7.25, 2, 1, 2, s.trim)
    m.box(3, 4.5, 7.5, 10, 10, 1, on(disc(CHINA, [2, 2, 2, 1, 1], V), disc(BRONZE, [5, 3, 4, 3, 2]), "south"), ("x", -22.5))
    m.box(2.5, 4, 7.25, 11, 11, .75, on(disc(BRONZE, [5, 3, 4, 3, 4]), disc(BRONZE, [5, 3, 4, 3, 4]), "south"), ("x", -22.5), (8, 9.5, 8), ("up", "down", "east", "west"))


@piece(True)
def wash_stand(m, s):
    m.legs(2, 3, 14, 15, 10, 1.5, s.post(26)).box(2, 3, 3, 12, 1, 12, s.board(27)).box(1.5, 9, 2.5, 13, 1, 13, s.trim)
    for x in (2, 12.5):
        m.box(x, 10, 3, 1.5, 13, 1.5, s.post(28))
    m.box(.5, 22, 2.75, 15, 1.5, 2, s.trim).box(3.5, 14, 3.5, 9, 1, .75, s.trim)
    water = P("1d4f7a 2a6a98 3d86b4 5aa3cb 86c3df c2e6f2")
    m.box(2.5, 10, 4, 11, 3, 10.5, on(lambda u, v, w, h, d: BRONZE[4] if u in (0, w - 1) or v in (0, h - 1) else clamp(water, 3 + (rnd(u // 3, v, 3) > .7)), solid(BRONZE, 3), "up"))
    m.box(4, 15, 3, 7, 7.5, 1.75, lambda u, v, w, h, d: LIME[4 - (u % 3 == 2)] if v not in (h - 3,) else (BLUE if s is PLAIN else SILK)[3])


@piece(True)
def clothes_rack(m, s):
    for x in (.5, 14):
        m.box(x, 0, 7, 1.5, 24, 2, s.post(29)).box(x - .25, 0, 3, 2, 1.5, 10, s.board(30))
    m.box(-1, 24, 7, 18, 1.5, 2, s.trim).box(2, 4, 7.5, 12, 1, 1, s.trim)
    p = BLUE if s is PLAIN else SILK
    belt = LIME[4] if s is PLAIN else GOLD[4]
    def robe(u, v, w, h, side):
        if side in ("north", "south"):
            if v == 9:
                return belt
            if side == "south" and v < 9 and abs(u - 5) in (abs(4 - v // 2), abs(4 - v // 2) + 1) and v < 8:
                return LIME[5]
            if v > h - 3:
                return belt if v == h - 2 else p[1]
        return clamp(p, 3 + (u % 4 == 0) - (u % 4 == 3))
    m.box(3, 7, 6, 10, 18.5, 4, robe)
    for x in (.75, 12.5):
        m.box(x, 13, 6.25, 2.75, 12, 3.5, lambda u, v, w, h, d: belt if v > h - 3 else clamp(p, 3 + (u == 0) - (u == w - 1)))


@piece()
def loom(m):
    s = PLAIN
    for x in (0, 14.5):
        m.box(x, 0, 0, 1.5, 22, 1.5, s.post(31)).box(x, 0, 13, 1.5, 13, 1.5, s.post(32)).box(x, 8, 1.5, 1.5, 1.5, 11.5, s.board(33)).box(x, 20.5, 1.5, 1.5, 1.5, 7, s.board(34))
    m.box(-.5, 21.5, 0, 17, 1.5, 1.5, s.board(35, 4)).box(1.5, 9.5, 0, 13, 3, 3, solid(LIME, 4)).box(1.5, 9.5, 12, 13, 3, 3, lambda u, v, w, h, d: SILK[3 + (u % 6 == 0)] if u % 6 < 3 else GOLD[4])
    weave = lambda u, v, w, h, side: (SILK[3 + (u % 6 == 0)] if u % 6 < 3 else GOLD[4]) if v > 5 else LIME[4] if u % 2 else V
    m.box(2, 11.5, 2.5, 12, .5, 10, on(weave, weave, "up", "down"), skip=("north", "south", "east", "west"))
    m.box(1.5, 9, 6.5, 13, 9, 1, lambda u, v, w, h, side: s.wood[3] if v in (0, 1, h - 1) or u in (0, w - 1) else LIME[3] if u % 2 else V)
    m.box(3, 18, 6.75, .5, 3, .5, solid(STRAW)).box(12.5, 18, 6.75, .5, 3, .5, solid(STRAW)).box(4, 1, 3, 2.5, 1, 9, s.board(36)).box(9.5, 1, 3, 2.5, 1, 9, s.board(37))


# --- Kitchen and inn

def bricks(u, v, w, h, side):
    if side == "up":
        return clamp(LIME, 2 + (rnd(u // 2, v // 2, 9) > .6))
    if v % 3 == 2 or (u + (v // 3 % 2) * 3) % 6 == 5:
        return BRICK[1]
    return clamp(BRICK, 3 + (v % 3 == 0) - (rnd((u + (v // 3 % 2) * 3) // 6, v // 3, 8) < .35))


def stove(name, lit):
    m = Piece(name, "minecraft:block/bricks")
    fire = picture("""
................
................
................
................
.....kkkkkk.....
....kkkkkkkk....
...kkkkokkkkk...
...kkkoookkkk...
...kkooyookkk...
...kooyyyookk...
...kryywyyrrk...
................
................
""", {"k": BLACK[0], "o": hexa("e8702a"), "y": hexa("ffb84a"), "w": hexa("fff2b8"), "r": hexa("c23a1c")} if lit else ASHES, bricks)
    m.box(0, 0, 0, 16, 13, 16, on(fire, bricks)).box(-.25, 11, -.25, 16.5, 2, 16.5, on(solid(STONE, 3), solid(STONE, 3)))
    m.box(2, 13, 3, 12, 1, 11, on(lambda u, v, w, h, d: IRON[4] if u in (0, w - 1) or v in (0, h - 1) else hexa("8a3a1a") if rnd(u, v, 4) < .6 else hexa("d9a04a") if rnd(u, v, 6) < .5 else hexa("5f9a3c"), solid(IRON, 3), "up"))
    m.box(.5, 13.5, 6, 1.5, 1, 4, solid(IRON, 4)).box(14, 13.5, 6, 1.5, 1, 4, solid(IRON, 4)).box(10, 14, 6, 1, 1, 9, grain(WOOD, 3), ("x", -22.5))
    m.box(1, 13, 0, 4, 9, 2.5, bricks).box(.5, 22, -.5, 5, 1, 3.5, solid(STONE, 3))
    PIECES.append(m)


ASHES = {"k": BLACK[0], "o": BLACK[0], "y": BLACK[0], "w": WOOD[2], "r": WOOD[1]}
stove("brick_stove", False), stove("brick_stove_lit", True)


def bowl(m, x, y, z, size, inside, high=2, p=CHINA):
    side = lambda u, v, w, h, d: BLUE[3] if p is CHINA and v == 0 and u % 2 == 0 else clamp(p, 3 + (u == 0) - (u == w - 1))
    m.box(x, y + .5, z, size, high, size, on(lambda u, v, w, h, d: p[4] if u in (0, w - 1) or v in (0, h - 1) else inside(u, v, w, h, d), side, "up"))
    m.box(x + 1, y, z + 1, size - 2, .5, size - 2, solid(p, 2))


RICE = lambda u, v, w, h, d: LIME[4 + (rnd(u, v, 2) > .4)]
SOUP = lambda u, v, w, h, d: [hexa("c98a3a"), hexa("dba14a"), hexa("5f9a3c"), hexa("f0dca0")][int(rnd(u, v, 11) * 4)]


@piece()
def bowls(m):
    bowl(m, 1, 0, 2, 6, RICE), bowl(m, 8, 0, 7, 7, SOUP)
    for i in range(3):
        bowl(m, 9, i * 1.5, .5, 5, lambda *a: CHINA[2])
    for z in (11, 12.5):
        m.box(1, 0, z, 6, .5, .5, solid(WOOD, 4))
    m.box(3, 2.5, 4, 2, .5, 2, solid(LIME, 5))


@piece()
def steamer_baskets(m):
    def bamboo(u, v, w, h, side):
        if side == "up":
            return clamp(STRAW, 3 + ((u + v) % 3 == 0) - ((u - v) % 3 == 0))
        return STRAW[1] if v == h - 1 else clamp(STRAW, 4 - (u % 3 == 2))
    for i in range(3):
        m.box(1, i * 3, 1, 9, 3, 9, bamboo)
    m.box(1.5, 9, 1.5, 8, 1, 8, bamboo).box(4.5, 10, 4.5, 2, 1, 2, solid(WOOD, 3))
    m.box(8, 0, 8, 8, 3, 8, on(lambda u, v, w, h, d: STRAW[4] if u in (0, w - 1) or v in (0, h - 1) else STRAW[1], bamboo, "up"))
    for x, z in ((9, 9), (12.5, 9), (9, 12.5), (12.5, 12.5)):
        m.box(x, 2.5, z, 2.5, 1.75, 2.5, solid(LIME, 4)).box(x + .75, 4.25, z + .75, 1, .5, 1, solid(LIME, 3))


@piece()
def teapot(m):
    m.box(1, 0, 2, 14, 1, 11, framed(grain(WOOD, 40, 3), solid(WOOD, 1), ("up",)))
    m.box(3, 1, 4, 6, 4, 6, on(solid(JADE, 3), solid(JADE, 2), "up")).box(4, 5, 5, 4, .75, 4, solid(JADE, 3)).box(5.5, 5.75, 6.5, 1, 1, 1, solid(GOLD, 4))
    m.box(9, 2.5, 6.5, 2.5, 1, 1, solid(JADE, 3), ("z", 22.5)).box(1.75, 2, 6.5, 1.25, 2.5, 1, on(flat(JADE[2]), flat(JADE[2])))
    for x, z in ((11.5, 3), (12, 8.5), (9, 10.5)):
        m.box(x, 1, z, 2, 1.5, 2, on(lambda u, v, w, h, d: hexa("9ab24a"), solid(JADE, 4), "up"))


@piece()
def wine_cups(m):
    red = lambda u, v, w, h, d: RED[3] if v == 1 else clamp(CHINA, 3 + (u == 0) - (u == w - 1))
    m.box(3, 0, 4, 5, 4, 5, red).box(4, 4, 5, 3, 2, 3, solid(CHINA, 3)).box(5, 6, 6, 1, 1.5, 1, solid(CHINA, 4)).box(4.5, 7.5, 5.5, 2, 1, 2, solid(RED, 3))
    for x, z in ((10, 3), (11, 8), (6, 11)):
        m.box(x, 0, z, 2, 1.5, 2, on(lambda *a: hexa("e8d9a0"), solid(CHINA, 3), "up"))


@piece()
def hanging_food(m):
    m.box(0, 14, 7.25, 16, 1.5, 1.5, grain(WOOD, 41))
    duck = P("5a2410 7a3416 9c481f bb6229 d5823c ecab66")
    m.box(1.5, 13, 7.75, .5, 1, .5, flat(STRAW[2])).box(1, 9, 7.25, 1.5, 4, 1.5, solid(duck, 3)).box(0, 4, 6.25, 3.75, 5, 3.5, solid(duck, 3)).box(.75, 2, 7, .75, 2, .75, solid(duck, 4)).box(2.25, 2, 7, .75, 2, .75, solid(duck, 4))
    for i in range(4):                                                   # garlic
        m.box(5.5 + (i % 2) * .75, 3 + i * 2.5, 7 + (i % 2) * .5, 2, 2, 2, lambda u, v, w, h, d: LIME[5] if u == 0 else hexa("cbb0b8"))
    m.box(6.75, 3, 8, .5, 11, .5, flat(STRAW[3]))
    for i in range(5):                                                   # chillies
        m.box(9 + (i % 2), 3.5 + i * 2, 7 + (i % 3) * .5, 1.25, 2.75, 1, lambda u, v, w, h, d: GREEN[3] if v == 0 else RED[3 + (u == 0)])
    m.box(9.75, 5, 7.75, .5, 9, .5, flat(STRAW[2]))
    for i, x in enumerate((12, 13.5)):                                   # sausages
        for y in (4 + i, 9 + i * .5):
            m.box(x, y, 7.5, 1.25, 4, 1.25, solid(P("4a1210 6b1d17 8c2c20 a9402d c15a40 d98062"), 3))
        m.box(x + .4, 4, 7.9, .4, 10, .4, flat(STRAW[3]))


@piece()
def rice_sacks(m):
    def sack(mark):
        def f(u, v, w, h, side):
            if mark and side == "south" and 1 <= u <= 5 and 1 <= v <= 5 and ("r.r.r", ".rrr.", "rrrrr", ".rrr.", "r.r.r")[v - 1][u - 1] == "r":  # the character of rice
                return RED[3]
            return clamp(OCHRE, 4 + (v == 0) - (v == h - 1) - ((u + v) % 2 == 0) * (rnd(u, v, 12) < .5))
        return f
    m.box(0, 0, 1, 9, 7, 7, sack(1)).box(2.5, 7, 2.5, 4, 2, 4, sack(0)).box(3, 7.5, 3, 3, .75, 3, solid(RED, 3))
    m.box(7.5, 0, 6.5, 8, 8, 8, sack(1)).box(8, 8, 7, 7, .5, 7, on(RICE, sack(0), "up"))
    m.box(7.25, 7, 6.25, 8.5, 1.5, 8.5, lambda u, v, w, h, d: V if d == "up" and 0 < u < w - 1 and 0 < v < h - 1 else OCHRE[5 - (v == 1)])
    m.box(10, 8.5, 9, 3, 1.5, 3, solid(WOOD, 4)).box(12.5, 9.5, 10, 4, 1, 1, solid(WOOD, 3), ("z", 22.5))


@piece(True)
def counter(m, s):
    def front(u, v, w, h, side):
        if u in (0, 1, 7, 8, 14, 15) or v in (0, h - 1):
            return s.wood[3 - (u in (1, 8, 15))]
        if u in (2, 6, 9, 13) or v in (1, h - 2):
            return s.trim(1, 1, 3, 3, side)
        return s.wood[4 - (rnd(u, v // 4, 6) < .3)]
    m.box(0, 0, 2, 16, 13, 12, on(front, s.board(42), "south", "north")).box(0, 13, 1, 16, 3, 14, on(framed(s.board(43, 4), s.trim, ("up",)), lambda u, v, w, h, d: s.trim(1, 1, 3, 3, d) if v == 1 else s.board(43)(u, v, w, h, d), "up"))
    m.leaf("drawer").box(2, 8, 5, 12, 4, 9.25, on(inside(s, "up"), on(lambda u, v, w, h, d: GOLD[4] if v in (1, 2) and u in (5, 6) else s.wood[1] if u in (0, w - 1) or v in (0, h - 1) else s.wood[4], s.board(42)), "up"))


@piece()
def abacus(m):
    def beads(u, v, w, h, side):
        if u in (0, w - 1) or v in (0, h - 1, 3):
            return WOOD[2 + (v == 0)]
        if u % 2 == 0:
            return WOOD[0] if v != 3 else WOOD[2]
        return BLACK[0] if (u * 7 + v * 3) % 5 == 0 else (RED[3] if v < 3 else BRONZE[4])
    m.box(1, 0, 4, 14, 1.5, 9, on(beads, solid(WOOD, 3), "up"))
    m.box(3, 0, 1, 7, 1, 2.5, lambda u, v, w, h, d: BLUE[2] if d != "up" else BLUE[3] if u else LIME[5]).box(11.5, 0, 1.5, 3, .5, 2, solid(GOLD, 4))


@piece(True)
def key_rack(m, s):
    def holes(u, v, w, h, side):
        a, b = u % 4, v % 5
        if a == 0 or u == w - 1 or b == 0 or v == h - 1:
            return s.wood[4 - (b == 0) * 1]
        n = u // 4 + v // 5 * 4
        if a == 2 and b in (1, 2, 3) and n % 5 != 2:
            return GOLD[3 + (b == 1)]
        if a == 3 and b == 3 and n % 5 != 2:
            return RED[4]
        return s.wood[0]
    m.box(-.5, 1, 0, 17, 14, 1.5, on(holes, s.board(44))).box(-1, 15, 0, 18, 1, 2.5, s.trim).box(-1, 0, 0, 18, 1, 2.5, s.trim)


@piece()
def wine_jar(m):
    clay = P("2c1a14 42281d 5b3827 764b33 926344 ae7f5a")
    label = picture("""
..............
......r.......
.....rrr......
....rgggr.....
...rrrgrrr....
....rgggr.....
.....rrr......
......r.......
..............
""", {"r": RED[3], "g": GOLD[4]}, solid(clay, 3))
    m.box(1, 3, 1, 14, 8, 14, on(label, solid(clay, 3))).box(2.5, 0, 2.5, 11, 3, 11, solid(clay, 2)).box(2.5, 11, 2.5, 11, 2, 11, solid(clay, 4)).box(5, 13, 5, 6, .5, 6, on(lambda u, v, w, h, d: BLACK[0] if 0 < u < w - 1 and 0 < v < h - 1 else clay[2], solid(clay, 2), "up"))
    m.leaf("lid").box(4, 14, 4, 8, 2, 8, cloth(RED, 6, 2)).box(3.75, 13.5, 3.75, 8.5, .75, 8.5, solid(GOLD, 3))


# --- Trades and leisure

@piece(True)
def scholar_desk(m, s):
    m.box(-.5, 12, 1, 17, 2, 14, framed(s.board(45, 4), s.trim, ("up",)))
    for x in (0, 13.5):
        m.box(x, 0, 2, 2.5, 12, 12, on(lambda u, v, w, h, d: V if 3 <= u < w - 3 and 4 <= v < 10 else s.wood[3 - (u == w - 1)], s.post(46), "east", "west"))
    m.box(-1, 14, 1, 1.5, 1.5, 14, s.trim).box(15.5, 14, 1, 1.5, 1.5, 14, s.trim).box(2.5, 10, 2.5, 11, 2, 1, s.trim)
    lines = lambda u, v, w, h, d: BLACK[2] if u % 2 and 0 < v < h - 1 and rnd(u, v, 14) < .75 else PAPER[5]
    m.box(5, 14, 5, 7, .25, 8, on(lines, flat(PAPER[4]), "up")).box(5, 14, 4.5, 7, .75, .75, solid(WOOD, 5)).box(12.5, 14, 8, 2.5, 1, 4, on(lambda u, v, w, h, d: BLACK[0] if v < 2 else IRON[2], solid(IRON, 3), "up"))
    m.box(1.5, 14, 3, 3, 4, 3, solid(CHINA if s is PLAIN else JADE, 3))
    for x, z, y in ((2, 3.5, 4), (3, 4.5, 5), (3.25, 3.25, 3.5)):
        m.box(x, 18, z, .6, y, .6, lambda u, v, w, h, d: BLACK[1] if v < 2 else STRAW[4])


@piece()
def books(m):
    def book(p):
        return lambda u, v, w, h, side: (PAPER[4 - (v % 2)] if side in ("south", "east") else p[1] if side != "up" else LIME[5] if u == 1 and v % 2 or 3 <= u <= 4 and 1 <= v <= 5 else p[3 - (v == h - 1)])
    for i, (p, x, z) in enumerate(((BLUE, 2, 3), (GREEN, 2.5, 2.5), (BLUE, 1.5, 3.5), (RED, 2.5, 3))):
        m.box(x, i * 1.75, z, 8, 1.75, 10, book(p))
    m.box(11, 0, 4, 4, 1.5, 7, book(OCHRE), ("y", 22.5)).box(10.5, 1.5, 5, 5, .25, 6, on(lambda u, v, w, h, d: BLACK[2] if u % 2 and 0 < v < 5 else PAPER[5], flat(PAPER[3]), "up"), ("y", 22.5), (13, 1, 7.5))


@piece()
def go_board(m):
    black, white = {(3, 3), (4, 5), (5, 5), (7, 3), (8, 8), (3, 8), (6, 7)}, {(4, 4), (5, 3), (6, 5), (8, 6), (7, 8), (4, 9), (9, 4)}
    def top(u, v, w, h, side):
        return BLACK[0] if (u, v) in black else LIME[5] if (u, v) in white else OCHRE[1] if (u % 2 == 1 or v % 2 == 1) and 0 < u < w - 1 and 0 < v < h - 1 else OCHRE[4]
    m.box(2, 3, 2, 12, 3, 12, on(top, grain(OCHRE, 47), "up")).legs(3, 3, 13, 13, 3, 2.5, solid(WOOD, 2))
    for x, z, stones in ((-1, 10, BLACK[1]), (14, 1, LIME[5])):
        m.box(x, 0, z, 3.5, 2.5, 3.5, on(lambda u, v, w, h, d, c=stones: WOOD[4] if u in (0, w - 1) or v in (0, h - 1) else c, solid(WOOD, 3), "up"))


@piece()
def pipa(m):
    m.box(4, 0, 5, 8, 1.5, 7, solid(BLACK, 3)).box(5, 1.5, 9.5, 1, 4, 1, solid(BLACK, 4)).box(10, 1.5, 9.5, 1, 4, 1, solid(BLACK, 4)).box(4.5, 1.5, 6, 7, 1.5, 1.5, solid(BLACK, 4))
    tilt = ("x", 22.5)
    pivot = (8, 3, 8)
    face = picture("""
   ooooo   
  owssswo  
 owwssswwo 
 owwssswwo 
owwwssswwwo
owwwssswwwo
owwwssswwwo
owwwssswwwo
owwbbbbbwwo
 owwwwwwwo 
 owwwwwwwo 
  ooooooo  
""", {"o": WOOD[1], "w": OCHRE[4], "s": OCHRE[5], "b": WOOD[1]})
    m.box(2.5, 3, 8, 11, 12, .1, on(face, flat(V)), tilt, pivot).box(3.5, 4, 6, 9, 9, 2, solid(WOOD, 2), tilt, pivot).box(4.5, 3.25, 6, 7, 11.25, 2, solid(WOOD, 2), tilt, pivot)
    m.box(7, 14.5, 6.5, 2, 9, 1.5, on(lambda u, v, w, h, d: GOLD[4] if v % 2 == 0 else BLACK[1], solid(WOOD, 2)), tilt, pivot).box(6.75, 23.5, 5.5, 2.5, 3, 2, solid(WOOD, 3), tilt, pivot)
    for y in (21.5, 23):
        m.box(5, y, 6.75, 6, .75, .75, lambda u, v, w, h, d: BLACK[1] if u in (0, 1, w - 1, w - 2) else WOOD[2], tilt, pivot)


@piece()
def dance_drum(m):
    skin = lambda u, v, w, h, d: GOLD[3] if u in (0, w - 1) or v in (0, h - 1) else RED[3] if math.hypot(u - 6.5, v - 6.5) < 2.2 else GOLD[4] if 3 < math.hypot(u - 6.5, v - 6.5) < 3.8 else PAPER[5]
    side = lambda u, v, w, h, d: GOLD[4] if v in (1, h - 2) and u % 2 == 0 else (JADE[3] if (u + v) % 6 == 0 else clamp(RED, 3 + (u == 0) - (u == w - 1)))
    m.box(1, 6, 1, 14, 5, 14, on(skin, side, "up")).box(0, 7, 3, 16, 3, 10, side).box(3, 7, 0, 10, 3, 16, side)
    m.legs(2, 2, 14, 14, 6, 2, solid(BLACK, 3)).box(4, 2, 2.5, 8, 1, 1, solid(GOLD, 3)).box(4, 2, 12.5, 8, 1, 1, solid(GOLD, 3))
    m.box(4, 11, 6, 9, .75, .75, solid(WOOD, 4), ("y", 22.5)).box(4, 11, 9, 9, .75, .75, solid(WOOD, 4), ("y", -22.5))


def umbrella(name, p, line, flower):
    m = Piece(name)
    m.box(7.5, 1, 7.5, 1, 28, 1, solid(STRAW, 3)).box(5, 0, 5, 6, 1.5, 6, solid(STONE, 3)).box(7, 27, 7, 2, 3, 2, solid(BLACK, 3))
    for size, y in ((26, 21), (22, 22.25), (17, 23.5), (12, 24.75), (6, 26)):
        def ring(u, v, w, h, side, size=size):
            if side in ("up", "down"):
                a, b = abs(u - (w - 1) / 2), abs(v - (h - 1) / 2)
                if a + b > w * .72:
                    return V
                if abs(a - b) < 1 or min(a, b) < .6:
                    return line if side == "up" else STRAW[3]
                if side == "up" and size == 22 and (u * 3 + v * 5) % 11 == 0:
                    return flower
                return clamp(p, 4 if side == "up" else 2)
            return p[2]
        m.box(8 - size / 2, y, 8 - size / 2, size, 1.25, size, ring, skip=("north", "south", "east", "west"))
        # the eight sides
        r, c = size / 2, size * .22
        for x, z, w, d in ((8 - c, 8 - r, 2 * c, .1), (8 - c, 8 + r, 2 * c, .1), (8 - r, 8 - c, .1, 2 * c), (8 + r, 8 - c, .1, 2 * c)):
            m.box(x, y, z, w, 1.25, d, flat(p[2]))
    PIECES.append(m)


umbrella("paper_parasol", OCHRE, WOOD[3], RED[3])
umbrella("red_parasol", RED, GOLD[4], GOLD[5])


@piece()
def jewel_stand(m):
    velvet = P("1c1030 2c1a48 3e2762 53387e 6d4f9a 8b6eb6")
    m.box(1, 0, 3, 14, 2, 11, framed(solid(velvet, 3), solid(GOLD, 3), ("up",))).box(3, 2, 5, 4, 7, 3, solid(velvet, 2)).box(3.75, 9, 5.5, 2.5, 2, 2, solid(velvet, 3))
    m.box(2.9, 3.5, 7.9, 4.2, 5, .3, on(picture("g..g\ng..g\ng..g\n.gg.\n.jj.", {"g": GOLD[4], "j": JADE[4]}, flat(V)), flat(V), "south"))
    for x, c in ((9, JADE[3]), (11, RED[4]), (13, CHINA[4])):
        m.box(x, 2, 10.5, 1.25, .75, 1.25, flat(GOLD[4])).box(x + .25, 2.75, 10.75, .75, .5, .75, flat(c))
    m.box(9, 2, 5, 5.5, .5, .5, flat(GOLD[4])).box(8.25, 2, 4.5, 1.25, 1, 1.25, flat(SILK[4])).box(9, 2, 7.5, 5.5, .5, .5, flat(GOLD[3])).box(8.25, 2, 7, 1.25, 1, 1.25, flat(JADE[4]))


@piece()
def fabric_rolls(m):
    s = PLAIN
    for x in (0, 14.5):
        m.box(x, 0, 2, 1.5, 15, 12, s.post(48))
    m.box(1.5, 0, 2, 13, 1, 12, s.board(49)).box(1.5, 7, 2, 13, 1, 12, s.board(50))
    def roll(p, dots):
        def f(u, v, w, h, side):
            if side == "south":
                d = max(abs(u - (w - 1) / 2), abs(v - (h - 1) / 2))
                return p[4] if int(d) % 2 else p[2]
            return dots if (u * 2 + v) % 5 == 0 else p[3 + (v == 0)]
        return f
    for (x, y), p, c in (((1.75, 1), SILK, GOLD[4]), ((6, 1), BLUE, LIME[4]), ((10.25, 1), JADE, LIME[5]), ((1.75, 8), GOLD, RED[3]), ((6, 8), P("2a1036 3c184c 512464 68327e 82479a a267b6"), GOLD[4]), ((10.25, 8), GREEN, GOLD[4]), ((3.9, 12), LIME, SILK[4]), ((8.2, 12), RED, GOLD[4])):
        m.box(x, y, 1.5, 4, 4, 13, roll(p, c))


@piece(True)
def display_case(m, s):
    for x in (0, 14.5):
        m.box(x, 0, 3, 1.5, 24, 9, s.post(51))
    m.box(1.5, 0, 3, 13, 6, 9, on(lambda u, v, w, h, d: GOLD[4] if v == 3 and u in (3, 9) else s.wood[1] if u == 6 or v in (0, h - 1) else s.trim(1, 1, 3, 3, d) if s is RICH and v == 1 else s.wood[3], s.board(52)))
    m.box(1.5, 6, 3, 13, 18, .75, s.board(53, 1)).box(-.5, 24, 2.5, 17, 1.5, 10, s.trim)
    m.box(1.5, 13, 3.5, 7, 1, 8.5, s.board(54)).box(8.5, 6, 3.5, 1, 18, 8.5, s.post(55)).box(9.5, 16, 3.5, 5, 1, 8.5, s.board(56))
    m.box(3, 6, 6, 4, 4, 4, lambda u, v, w, h, d: BLUE[3] if (u + v) % 3 == 0 else CHINA[4]).box(4, 10, 7, 2, 1.5, 2, solid(CHINA, 3))
    m.box(2.5, 14, 6.5, 5, 2, 3, solid(GOLD, 4)).box(3.5, 16, 7, 3, 1, 2, solid(GOLD, 5))
    m.box(10.5, 6, 6.5, 3, 6, 3, solid(JADE, 3)).box(11, 12, 7, 2, 2, 2, solid(JADE, 4)).box(10.5, 17, 6, 3, 1, 3, solid(BLACK, 3)).box(11, 18, 6.5, 2, 3, 2, solid(RED, 4))


@piece()
def merchant_scale(m):
    m.box(4, 0, 5, 8, 1.5, 6, solid(WOOD, 2)).box(7.25, 1.5, 7.25, 1.5, 13, 1.5, grain(WOOD, 57, 3, True)).box(7, 14.5, 7, 2, 1, 2, solid(GOLD, 4)).box(0, 13, 7.6, 16, .8, .8, lambda u, v, w, h, d: GOLD[4] if u % 4 == 0 else WOOD[2])
    for x, y in ((-1, 5), (12, 4)):
        for a, b in ((.25, .25), (4.25, .25), (.25, 4.25), (4.25, 4.25)):
            m.box(x + 2.5 + (a - 2.25) * .55, y, 8 + (b - 2.25) * .55, .3, 13 - y, .3, flat(STRAW[2]))
        m.box(x, y, 5.5, 5, .75, 5, solid(BRONZE, 4))
    m.box(.5, 5.75, 7, 2, 2, 2, solid(BRONZE, 2)).box(13, 4.75, 6.5, 3, 1.5, 3, lambda u, v, w, h, d: [hexa("7a9a3c"), hexa("a3b85a"), hexa("5c7a30")][int(rnd(u, v, 9) * 3)])


# --- Dojo

@piece()
def wooden_dummy(m):
    s = PLAIN
    m.moves()
    m.box(5, 1.5, 5, 6, 27, 6, lambda u, v, w, h, d: STRAW[3 + (u % 2)] if v in (3, 4, 5, 20, 21) and d not in ("up", "down") else s.post(58)(u, v, w, h, d))
    m.box(1, 0, 6, 14, 2, 4, s.board(59, 2)).box(6, 0, 1, 4, 2, 14, s.board(60, 2))
    end = on(solid(WOOD, 5), s.board(61, 4))
    for x, a in ((6, 22.5), (8.5, -22.5)):
        m.box(x, 21.5, 9, 1.5, 1.5, 9, end, ("y", a), (8, 22, 9))
    m.box(7.25, 14.5, 10, 1.5, 1.5, 8, end).box(7, 9, 10, 2, 2, 5, end).box(7, 3.5, 13, 2, 6, 2, s.post(62, 4), ("x", -22.5), (8, 9.5, 14))


@piece()
def balance_post(m):
    m.box(4, 0, 4, 8, 15, 8, lambda u, v, w, h, d: STRAW[3 + (u % 2) - (v == 6)] if v in (4, 5, 6) and d not in ("up", "down") else grain(WOOD, 63, 3, True)(u, v, w, h, d))
    m.box(3.5, 15, 3.5, 9, 1, 9, on(lambda u, v, w, h, d: clamp(WOOD, 5 - int(math.hypot(u - 4, v - 4)) % 2), solid(WOOD, 3), "up"))


@piece()
def punching_bag(m):
    def bag(u, v, w, h, side):
        if side in ("up", "down"):
            return LEATHER[2]
        if v in (1, 2, h - 2, h - 3):
            return RED[3 - (v % 2)]
        if v in (9, 10) and side == "south" and 2 < u < 7:
            return LEATHER[1]
        return clamp(LEATHER, 4 + (u == 1) - (u > w - 3) - (rnd(u // 2, v // 2, 15) < .2))
    m.moves().box(3.5, -8, 3.5, 9, 19, 9, bag).box(7.5, 13, 7.5, 1, 3, 1, solid(STRAW, 3)).box(7, 11, 7, 2, 2, 2, solid(IRON, 3))
    for a in ((4, 11, 7.6, 4, .8, .8), (8, 11, 7.6, 4, .8, .8)):
        m.box(*a, solid(STRAW, 3))


@piece()
def tatami(m):
    def straw(u, v, w, h, side):
        if u in (0, 15):
            return GREEN[2 + (v % 4 == 0)]
        return clamp(STRAW, 4 - (v % 2) - (rnd(u // 4, v, 16) < .2))
    m.box(0, 0, 0, 16, 1, 16, straw)


def cushion(name, p, line):
    m = Piece(name)
    top = lambda u, v, w, h, d: line if (u in (1, w - 2) and 0 < v < h - 1 or v in (1, h - 2) and 0 < u < w - 1) or abs(abs(u - 5.5) + abs(v - 5.5) - 3) < .6 else clamp(p, 4 - ((u + v) % 4 == 0))
    m.box(2, 0, 2, 12, 3, 12, on(top, solid(p, 3), "up"))
    for x in (1.25, 13.75):
        for z in (1.25, 13.75):
            m.box(x, .5, z, 1, 1.5, 1, flat(line))
    PIECES.append(m)


cushion("red_cushion", SILK, GOLD[4]), cushion("blue_cushion", BLUE, LIME[4])


@piece(True)
def gong(m, s):
    for x in (-1, 15):
        m.box(x, 0, 7, 2, 24, 2, s.post(64)).box(x - .5, 0, 3, 3, 2, 10, s.board(65)).box(x - .25, 21, 6.75, 2.5, 1, 2.5, s.trim)
    m.box(-3, 24, 6.75, 22, 2, 2.5, s.board(66, 4)).box(-4, 25, 7, 2, 2, 2, s.trim).box(18, 25, 7, 2, 2, 2, s.trim).box(1, 2.5, 7.5, 14, 1, 1, s.trim)
    m.box(16.75, 9, 9, .75, 9, .75, solid(WOOD, 4)).box(16.25, 6.5, 8.5, 1.75, 2.5, 1.75, solid(SILK, 3)).moves()
    plate = disc(BRONZE, [5, 4, 3, 4, 3, 3, 4])
    m.box(1, 5, 7.5, 14, 14, 1, on(plate, plate, "south", "north"), skip=("up", "down", "east", "west")).box(3, 7, 7.55, 10, 10, .9, solid(BRONZE, 3), skip=("north", "south"))
    m.box(6.5, 10.5, 7, 3, 3, 2, solid(BRONZE, 5))
    for x in (4, 11.5):
        m.box(x, 18, 7.75, .5, 6, .5, flat(RED[3]))


def lowered(name):
    """On a low table, half a block down."""
    m = next(m for m in PIECES if m.name == name)
    low = Piece(name + "_low")
    for b in m.boxes:
        (x, y, z), (x1, y1, z1) = b["a"], b["b"]
        low.box(x, y - 8, z, x1 - x, y1 - y, z1 - z, b["paint"], b["turn"], b["pivot"] and (b["pivot"][0], b["pivot"][1] - 8, b["pivot"][2]), b["skip"])
    PIECES.append(low)


# What can be put on a low table, and then comes down to it
SMALL = ("bowls", "steamer_baskets", "teapot", "wine_cups", "abacus", "books", "jewel_stand", "merchant_scale", "murim_mirror", "red_lacquer_mirror")
for small in SMALL:
    lowered(small)


# --- What the game reads about them. Same names as in CTDFurniture

STYLES = {"murim": {"W": "murim_planks", "T": "minecraft:stick", "C": "minecraft:blue_wool", "P": "murim_pillar"},
          "red_lacquer": {"W": "red_lacquer_planks", "T": "minecraft:gold_nugget", "C": "minecraft:red_wool", "P": "red_lacquer_pillar"}}
CHEST, NUGGET = "minecraft:chest", "minecraft:gold_nugget"
# In both styles: the rows, and what is not of the style
BOTH = {
    "canopy_bed": (["WWW", "TCT", "CCC"], {}),
    "low_table": (["WWW", "P P"], {}),
    "stool": (["WW", "TT"], {}),
    "bench": (["WWW", "TTT"], {}),
    "armchair": (["W  ", "WCW", "T T"], {}),
    "wardrobe": (["WWW", "WKW", "WWW"], {"K": CHEST}),
    "trunk": (["TWT", "WKW", "TWT"], {"K": CHEST}),
    "dresser": (["WWW", "WKW", "T T"], {"K": CHEST}),
    "mirror": (["TGT", " W "], {"G": "minecraft:glass_pane"}),
    "wash_stand": (["T T", "WBW", "T T"], {"B": "minecraft:bucket"}),
    "clothes_rack": (["TTT", "TCT", "W W"], {}),
    "counter": (["WWW", "WKW"], {"K": CHEST}),
    "key_rack": (["WWW", "NNN", "WWW"], {"N": NUGGET}),
    "scholar_desk": (["IAF", "WWW", "T T"], {"I": "minecraft:ink_sac", "A": "minecraft:paper", "F": "minecraft:feather"}),
    "display_case": (["WWW", "GVG", "WWW"], {"G": "minecraft:glass_pane", "V": "minecraft:flower_pot"}),
    "gong": (["TTT", "WUW", "W W"], {"U": "minecraft:copper_ingot"}),
}
ONE = {
    "floor_mattress": (["CCC", "MMM"], {"C": "minecraft:blue_wool", "M": "tatami"}),
    "loom": (["SSS", "WLW"], {"S": "minecraft:string", "W": "murim_planks", "L": "minecraft:loom"}),
    "brick_stove": (["BBB", "BFB", "BBB"], {"B": "minecraft:brick", "F": "minecraft:smoker"}),
    "bowls": (["BBB"], {"B": "minecraft:bowl"}),
    "steamer_baskets": (["BBB", "B B", "BBB"], {"B": "minecraft:bamboo"}),
    "teapot": (["BDB", " B "], {"B": "minecraft:brick", "D": "minecraft:green_dye"}),
    "wine_cups": (["BDB", " B "], {"B": "minecraft:brick", "D": "minecraft:red_dye"}),
    "hanging_food": (["SSS", "CRB"], {"S": "minecraft:string", "C": "minecraft:chicken", "R": "minecraft:carrot", "B": "minecraft:beetroot"}),
    "rice_sacks": (["SHS", "HHH"], {"S": "minecraft:string", "H": "minecraft:wheat"}),
    "abacus": (["SSS", "BBB", "SSS"], {"S": "minecraft:stick", "B": "minecraft:clay_ball"}),
    "wine_jar": (["BRB", "BKB", "BBB"], {"B": "minecraft:brick", "R": "minecraft:red_wool", "K": CHEST}),
    "books": (["BB", "BB"], {"B": "minecraft:book"}),
    "go_board": (["CQ", "WW"], {"C": "minecraft:coal", "Q": "minecraft:bone_meal", "W": "murim_planks"}),
    "pipa": (["S W", "SW ", "WW "], {"S": "minecraft:string", "W": "murim_planks"}),
    "dance_drum": (["LLL", "WRW", "W W"], {"L": "minecraft:leather", "R": "minecraft:red_wool", "W": "murim_planks"}),
    "paper_parasol": (["AAA", " S ", " S "], {"A": "minecraft:paper", "S": "minecraft:stick"}),
    "red_parasol": (["D", "U"], {"D": "minecraft:red_dye", "U": "paper_parasol"}),
    "jewel_stand": (["NEN", "CCC"], {"N": NUGGET, "E": "minecraft:amethyst_shard", "C": "minecraft:purple_wool"}),
    "fabric_rolls": (["RUY", "WWW"], {"R": "minecraft:red_wool", "U": "minecraft:blue_wool", "Y": "minecraft:yellow_wool", "W": "murim_planks"}),
    "merchant_scale": (["SSS", "USU", " W "], {"S": "minecraft:stick", "U": "minecraft:copper_ingot", "W": "murim_planks"}),
    "wooden_dummy": (["SPS", "SPS", " P "], {"S": "minecraft:stick", "P": "murim_pillar"}),
    "balance_post": (["S", "P"], {"S": "minecraft:string", "P": "murim_pillar"}),
    "punching_bag": (["S", "L", "C"], {"S": "minecraft:string", "L": "minecraft:leather", "C": "minecraft:red_wool"}),
    "tatami": (["HHH", "HHH"], {"H": "minecraft:wheat"}),
    "red_cushion": (["CC", "HH"], {"C": "minecraft:red_wool", "H": "minecraft:wheat"}),
    "blue_cushion": (["CC", "HH"], {"C": "minecraft:blue_wool", "H": "minecraft:wheat"}),
}
MADE = {"bowls": 2, "tatami": 4, "stool": 2, "balance_post": 1}
BEDS = ("floor_mattress", "canopy_bed")
TALL = ("armchair", "wardrobe", "clothes_rack", "display_case", "gong", "pipa", "paper_parasol", "red_parasol", "wooden_dummy")
STORING = ("wardrobe", "trunk", "dresser", "counter", "wine_jar")
BY_HAND = ("floor_mattress", "bowls", "teapot", "wine_cups", "hanging_food", "rice_sacks", "punching_bag", "tatami", "red_cushion", "blue_cushion")


def facing(model_name, turn=0, **more):
    """The model, whose front is to the south, towards each side."""
    extra = "".join(f",{k}={v}" for k, v in more.items())
    return {f"facing={side}{extra}": B.at("furniture/" + model_name, t - 90 + turn) for side, t in B.TURN.items()}


def told(name, kind, particle, rows, keys):
    """States, item, loot and recipe."""
    empty = "furniture/empty_" + particle
    if kind in BEDS:
        # It faces its head, to the north of the model, which is drawn whole from its foot
        table = facing(name, 180, part="foot") | {"part=head": B.at(empty)}
    elif kind in TALL:
        table = facing(name, half="lower") | {"half=upper": B.at(empty)}
    elif name in SMALL:
        table = facing(name, low="false") | facing(name + "_low", low="true")
    elif kind == "brick_stove":
        table = facing(name, lit="false") | facing(name + "_lit", lit="true")
    else:
        table = facing(name)
    B.variants(name, table)
    B.item(name, "furniture/" + name)
    B.loot(name, "bed" if kind in BEDS else "door" if kind in TALL else "one", named=kind in STORING)
    B.craft(name, MADE.get(kind, 1), rows, **{k: v for k, v in keys.items() if any(k in row for row in rows)})
    if kind not in BY_HAND:
        B.tag("block/mineable/pickaxe" if kind in ("brick_stove", "wine_jar") else "block/mineable/axe", [name])
    if kind in BEDS:
        B.tag("block/beds", [name])


if __name__ == "__main__":
    for m in PIECES:
        m.save()
    for particle in ("murim_planks", "lacquer_planks"):
        B.model("furniture/empty_" + particle, {"particle": particle})
    particles = {m.name: m.particle for m in PIECES}
    for style, keys in STYLES.items():
        for kind, (rows, more) in BOTH.items():
            told(f"{style}_{kind}", kind, particles[f"{style}_{kind}"], rows, keys | more)
    for kind, (rows, keys) in ONE.items():
        told(kind, kind, particles[kind], rows, keys)
