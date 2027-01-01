"""
Kit to sew outfits in volume: every piece is a box, turned or not, painted in Minecraft pixels.

Space, in pixels: x to the wearer's left, y up from the ground, z to the back (the front is negative). It is the space
of the game's humanoid model with y turned up. A face is painted by a function paint(u, v, w, h, side) that gets the
place in pixels from the top left corner, as seen from outside, and answers a colour or None for a hole.
"""
import colorsys
import math
from dataclasses import dataclass

SIDES = ("front", "back", "left", "right", "top", "bottom")
# where each part of the body turns
PIVOTS = {"head": (0, 24, 0), "body": (0, 24, 0), "right_arm": (-5, 22, 0), "left_arm": (5, 22, 0),
          "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def tone(colour, by):
    """Lighter or darker by steps; shadows turn to blue and lights to yellow, as pixel art does."""
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in colour))
    cold = 0.68
    if by < 0:
        way = ((cold - h + 0.5) % 1) - 0.5
        h, s, v = (h + way * 0.05 * -by) % 1, min(1, s + 0.035 * -by), v * (1 + 0.095 * by)
    else:
        s, v = s * (1 - 0.06 * by), min(1, v + (1 - v) * 0.16 * by)
    return tuple(round(255 * max(0, min(1, c))) for c in colorsys.hsv_to_rgb(h, s, v))


def mix(a, b, k):
    return tuple(round(x + (y - x) * k) for x, y in zip(a, b))


def grain(u, v, seed=0):
    """A steady noise from 0 to 1."""
    n = math.sin(math.floor(u) * 127.1 + math.floor(v) * 311.7 + seed * 74.7) * 43758.5453
    return n - math.floor(n)


def cloth(colour, folds=1.0, seed=0, hem=None, hem_size=1, fade=None, shade_top=True):
    """Falling cloth: soft vertical folds, darker under what holds it, an edge at the bottom, a second colour below."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return tone(colour if fade is None or side == "top" else fade, 0 if side == "top" else -2)
        base = colour
        if fade is not None:
            k = max(0, min(1, (v / h - 0.35) / 0.6))
            base = mix(colour, fade, round(k * 5) / 5)
        if hem is not None and v > h - hem_size:
            return tone(hem, (grain(u, 0, seed) - 0.5) * 1.2)
        fold = math.sin(u * 1.9 + seed * 2.1) * 0.9 + math.sin(u * 0.8 + seed) * 0.5
        k = fold * folds * (0.6 if v < h * 0.3 else 1)
        if shade_top and v < 1:
            k -= 1.1
        return tone(base, round(k * 2) / 2)
    return paint


def plain(colour, rough=0.6, seed=0):
    def paint(u, v, w, h, side):
        k = {"top": 0.8, "bottom": -1.5}.get(side, 0)
        return tone(colour, k + (grain(u, v, seed) - 0.5) * rough * 2)
    return paint


def edged(inner, colour, size=1, sides=("bottom",)):
    """A border on some edges of a painted piece."""
    def paint(u, v, w, h, side):
        near = {"bottom": h - v, "top": v, "start": u, "end": w - u}
        if side in ("front", "back", "left", "right") and any(near[s] < size for s in sides):
            return tone(colour, (grain(u, v, 3) - 0.5) * 0.8)
        return inner(u, v, w, h, side)
    return paint


def over(inner, *marks):
    """Marks drawn on a piece: (side, {(column, row): colour}), in whole pixels."""
    def paint(u, v, w, h, side):
        for of, spots in marks:
            if side == of and (int(u), int(v)) in spots:
                return spots[int(u), int(v)]
        return inner(u, v, w, h, side)
    return paint


def sketch(rows, colours, at=(0, 0)):
    """Pixels from a drawing in letters; a dot is nothing."""
    return {(at[0] + x, at[1] + y): colours[c] for y, row in enumerate(rows) for x, c in enumerate(row) if c != "."}


def by_side(default, **sides):
    def paint(u, v, w, h, side):
        return sides.get(side, default)(u, v, w, h, side)
    return paint


def lobes(inner, count, depth, sides=("front", "back", "left", "right")):
    """A lower edge cut in petals."""
    def paint(u, v, w, h, side):
        if side == "bottom":
            return None
        if side in sides:
            k = (u / w * count) % 1
            if v > h - depth * (2 * abs(k - 0.5)) ** 2:
                return None
        return inner(u, v, w, h, side)
    return paint


# ---- turns -------------------------------------------------------------------------------------------------------

def rotation(x=0, y=0, z=0):
    """Turns in degrees: around x, then y, then z."""
    x, y, z = (math.radians(a) for a in (x, y, z))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return ((cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx),
            (sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx),
            (-sy, cy * sx, cy * cx))


def turned(m, v):
    return tuple(sum(m[i][k] * v[k] for k in range(3)) for i in range(3))


def product(a, b):
    return tuple(tuple(sum(a[r][k] * b[k][c] for k in range(3)) for c in range(3)) for r in range(3))


class Box:
    """
    A painted box: its low corner, its size, and a turn around a point. own: it is flesh, that nobody else can wear.
    piece: which one it belongs to, when its place does not tell it. floats: how it moves by itself.
    under_ink: how it is painted in the game, where a shader lays ink that moves over it.
    hair: the colour it is painted around, where the game puts that of the hair of who wears it.
    """
    piece = floats = under_ink = hair = None

    def __init__(self, part, low, size, paint, turn=None, around=None, glow=False, own=False):
        self.glow, self.own = glow, own
        self.part, self.low, self.size, self.paint = part, low, size, paint
        self.turn = turn if turn is None or isinstance(turn[0], tuple) else rotation(*turn)
        self.around = around or tuple(a + b / 2 for a, b in zip(low, size))

    def placed(self, p):
        if self.turn is None:
            return p
        q = turned(self.turn, tuple(a - b for a, b in zip(p, self.around)))
        return tuple(a + b for a, b in zip(q, self.around))

    def faces(self):
        """For each side: four corners from the top left, clockwise seen from outside, and its size."""
        (x, y, z), (w, h, d) = self.low, self.size
        X, Y, Z = x + w, y + h, z + d
        for side, corners, size in (
                ("front", ((x, Y, z), (X, Y, z), (X, y, z), (x, y, z)), (w, h)),
                ("back", ((X, Y, Z), (x, Y, Z), (x, y, Z), (X, y, Z)), (w, h)),
                ("left", ((X, Y, z), (X, Y, Z), (X, y, Z), (X, y, z)), (d, h)),
                ("right", ((x, Y, Z), (x, Y, z), (x, y, z), (x, y, Z)), (d, h)),
                ("top", ((x, Y, Z), (X, Y, Z), (X, Y, z), (x, Y, z)), (w, d)),
                ("bottom", ((x, y, z), (X, y, z), (X, y, Z), (x, y, Z)), (w, d))):
            yield side, [self.placed(c) for c in corners], size


@dataclass(frozen=True)
class Floating:
    """
    How something hovers around its wearer. It is sewn where it goes when they fight; the rest of the time it is moved by rest, in pixels, and turned by turn.
    period: seconds of a swing, phase: where it starts in it, from 0 to 1. bob: how high it goes, in pixels, sway: how far it leans, in degrees.
    late: from 0 to 1, how long after the first ones it goes to its place. Turns are in degrees around its middle, from the front, to the left of whoever looks.
    """
    middle: tuple
    rest: tuple = (0, 0, 0)
    turn: float = 0
    period: float = 4
    phase: float = 0
    bob: float = 0
    sway: float = 0
    late: float = 0


def floating(how, boxes):
    for box in boxes:
        box.floats = how
    return boxes


def worn(piece, boxes):
    """Boxes that belong to a piece, wherever they are."""
    for box in boxes:
        box.piece = piece
    return boxes


def bar(part, a, b, thick, paint, glow=False):
    """A stick from a point to another."""
    way = tuple(q - p for p, q in zip(a, b))
    long = math.sqrt(sum(c * c for c in way))
    y = tuple(c / long for c in way)
    side = (0, 0, 1) if abs(y[2]) < 0.8 else (1, 0, 0)
    x = (y[1] * side[2] - y[2] * side[1], y[2] * side[0] - y[0] * side[2], y[0] * side[1] - y[1] * side[0])
    n = math.sqrt(sum(c * c for c in x))
    x = tuple(c / n for c in x)
    z = (x[1] * y[2] - x[2] * y[1], x[2] * y[0] - x[0] * y[2], x[0] * y[1] - x[1] * y[0])
    m = tuple((x[i], y[i], z[i]) for i in range(3))
    mid = tuple((p + q) / 2 for p, q in zip(a, b))
    return Box(part, (mid[0] - thick / 2, mid[1] - long / 2, mid[2] - thick / 2), (thick, long, thick), paint, m, mid, glow)


def flower(part, centre, size, petal, heart, turn=(0, 0, 0), count=5):
    """Petals around a heart, facing the front before it is turned."""
    out = []
    m = rotation(*turn)
    for i in range(count):
        a = 2 * math.pi * i / count
        at = tuple(c + o for c, o in zip(centre, turned(m, (math.sin(a) * size * 0.36, math.cos(a) * size * 0.36, 0))))
        s = size * 0.42
        way = product(m, rotation(0, 0, -math.degrees(a)))
        out.append(Box(part, (at[0] - s / 2, at[1] - s / 2, at[2] - size * 0.09), (s, s, size * 0.18), plain(petal, 0.3, i), way, at))
    h = size * 0.24
    at = tuple(c + o for c, o in zip(centre, turned(m, (0, 0, -size * 0.1))))
    out.append(Box(part, tuple(c - h / 2 for c in at), (h, h, h), plain(heart, 0.2), m, at))
    return out


def sheet(boxes, density=1):
    """Paints all the faces in one picture. Answers its size, its pixels, and the faces: part, corners, place in it, whether it glows, how it floats."""
    todo = []
    for box in boxes:
        for side, corners, (w, h) in box.faces():
            cols, rows = max(1, round(w * density)), max(1, round(h * density))
            pixels = [[box.paint((i + 0.5) * w / cols, (j + 0.5) * h / rows, w, h, side) for i in range(cols)] for j in range(rows)]
            if any(p is not None for row in pixels for p in row):
                todo.append((box.part, corners, pixels, box.glow, box.floats))
    order = sorted(range(len(todo)), key=lambda i: (-len(todo[i][2]), -len(todo[i][2][0])))
    size = 64
    while True:
        x = y = high = 0
        at = {}
        for i in order:
            h, w = len(todo[i][2]), len(todo[i][2][0])
            if x + w > size:
                x, y, high = 0, y + high, 0
            if y + h > size or w > size:
                break
            at[i] = (x, y)
            x, high = x + w, max(high, h)
        else:
            break
        size *= 2
    picture = [[None] * size for _ in range(size)]
    faces = []
    for i, (part, corners, pixels, glow, floats) in enumerate(todo):
        x, y = at[i]
        for j, row in enumerate(pixels):
            picture[y + j][x:x + len(row)] = row
        faces.append((part, corners, (x, y, len(pixels[0]), len(pixels)), glow, floats))
    return size, picture, faces
