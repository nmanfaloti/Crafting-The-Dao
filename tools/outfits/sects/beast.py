"""The armour of the lord of beasts, that belongs to no sect: each rank wears the skin of a greater one, its head as a hood over a free face."""
import math

from first_age import coat, falling
from people import body
from tailor import Box, bar, by_side, edged, grain, mix, plain, rgb, tone, worn
from yang import ARMS, LEGS

BONE, CLAW, DARK = (rgb(c) for c in ("#EFE6D2", "#D8C9A8", "#17151A"))
GREY, ASHEN, HIDE, TAN, IRON = (rgb(c) for c in ("#6E7480", "#C9CCD2", "#4A3527", "#7A5638", "#9AA3AE"))
BROWN, HONEY, MOSS, BRONZE, AMBER = (rgb(c) for c in ("#5A3A24", "#A9764A", "#2F4036", "#C98F3E", "#FFB347"))
ORANGE, CREAM, STRIPE, CRIMSON, GOLD, RUBY = (rgb(c) for c in ("#DC8A2E", "#F7E9CC", "#1E1715", "#7E1420", "#E8B23C", "#E03A3A"))
SNOW, PEARL, JADE, LEAF, SILK = (rgb(c) for c in ("#F4F1EA", "#CFCBD3", "#8FD8B4", "#3E8C72", "#DDE9E2"))
NIGHT, SCALE, SHEEN, MANE, PALE = (rgb(c) for c in ("#14131B", "#22212D", "#383850", "#D9A03A", "#F6D98A"))


# ---- paints ------------------------------------------------------------------------------------------------------

def fur(colour, light, seed=0, tuft=2.0, marks=None):
    """Locks two pixels wide, lit at their root, their ends uneven. marks(column, row, height) gives another colour, or nothing."""
    def paint(u, v, w, h, side):
        if side == "bottom":
            return None if tuft else tone(colour, -2)
        lock = int(u / 2)
        if side == "top":
            return tone(colour, 0.9 + (grain(u, v, seed) - 0.5))
        if tuft and v > h - tuft * grain(lock, 0, seed + 3) - (0.9 if int(u) % 2 else 0) * (tuft > 1):
            return None
        k = (grain(lock, int(v / 3), seed) - 0.5) * 1.5
        mark = marks and marks(int(u), int(v), h)
        return tone(mark, k * 0.4) if mark else tone(mix(colour, light, 0.55) if v > h * 0.72 else colour, k)
    return paint


def stripes(u, v, h):
    """Of a tiger: they come from both sides and get thinner."""
    return STRIPE if (v + (u * 3) % 4 // 2) % 5 < 1.5 and (u + v // 5 * 2) % 6 < 4 else None


def spots(u, v, h):
    return PEARL if (u * 5 + v * 3) % 17 == 0 and v > 3 else None


def scales(colour, edge, size=4):
    """Round scales in rows, four pixels wide, each one lit along its lower edge, shifted by half from the row above."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return tone(colour, 0.8 if side == "top" else -2)
        row, y = int(v / size), int(v) % size
        x = int(u + row % 2 * size / 2) % size
        border = x in (0, size - 1)
        if y == size - 1:
            return tone(colour, -2.2) if border else edge
        return edge if border and y == size - 2 else tone(colour, 0.7 - 0.5 * y)
    return paint


# ---- what all of them share --------------------------------------------------------------------------------------

def tunic(under, main, hide, trim, buckle, straps=False):
    """Crossed on the chest, a wide belt with a buckle, boots and bracers of hide."""
    out = body(plain(under, 0.12))
    out += [Box("body", (-4.45, 12, -2.5), (8.9, 12.2, 5), plain(main, 0.1))]
    for s in (-1, 1):
        top, low = (s * 3.5, 24.2, -2.65 - 0.1 * (s > 0)), (-s * 2.8 if straps else s * 0.5, 15, -2.65 - 0.1 * (s > 0))
        out += [bar("body", top, low, 1.9, plain(hide, 0.12))] + ([] if straps else [bar("body", (top[0] + s * 1.2, *top[1:]), (low[0] + s * 1.2, *low[1:]), 0.7, plain(trim, 0.1))])
    out += [Box("body", (-4.95, 12.2, -3.1), (9.9, 3.2, 6.2), edged(plain(hide, 0.12), trim, 0.8, ("top", "bottom"))), Box("body", (-1.5, 12.3, -3.8), (3, 3, 0.9), plain(trim, 0.1)), Box("body", (-0.8, 13, -4.1), (1.6, 1.6, 0.6), plain(buckle, 0.05))]
    for leg, x, s in LEGS:
        low = x - 0.25 if s < 0 else x + 0.05
        out += [Box(leg, (low, 7, -2.2), (4.2, 5, 4.4), plain(under, 0.12)), Box(leg, (low, 0, -2.3), (4.2, 7, 4.6), edged(plain(hide, 0.15), trim, 0.8, ("top",))), Box(leg, (low - 0.05, 0, -3.3), (4.3, 1.7, 5.7), plain(tone(hide, -1), 0.1))]
    for arm, x, s in ARMS:
        out += [Box(arm, (x - 0.25, 16, -2.25), (4.5, 8.1, 4.5), plain(main, 0.1)), Box(arm, (x - 0.4, 12.6, -2.4), (4.8, 4.6, 4.8), edged(plain(hide, 0.15), trim, 0.8, ("top", "bottom")))]
    return out


def ruff(part, x, y, across, deep, angles, size, paint, lean=10, thick=0.9):
    """Locks of fur around something, that hang and stand out. @param angles from the front, to the left of the wearer"""
    out = []
    for i, angle in enumerate(angles):
        a, wide, long = math.radians(angle), size[0], size[1] * (0.82 + 0.36 * grain(i, y, 5))
        at = (x + math.sin(a) * across, y, -math.cos(a) * deep)
        out.append(Box(part, (at[0] - wide / 2, y - long, at[2] - thick / 2), (wide, long, thick), paint[i % len(paint)], (lean, -angle, 0), at))
    return out


def tufts(colour, light):
    """Three locks of the same fur, each with a pale end."""
    return [falling(tone(colour, k), mix(colour, light, 0.75), i, 0, 0.45) for i, k in enumerate((0.3, -0.5, 0.9))]


def shoulders(paint, long=3, cap=None):
    """Two rows of fur over each shoulder, hardly wider than the arm."""
    out = []
    for arm, x, s in ARMS:
        m = x + 2
        out += ruff(arm, m, 23.6, 2.3, 2.3, range(0, 360, 45), (2.1, long), paint, 9) + ruff(arm, m, 24.9, 2.1, 2.1, range(22, 382, 45), (1.9, long * 0.72), paint, 13)
        out += [Box(arm, (m - 2.3, 23.6, -2.3), (4.6, 1.4, 4.6), cap or paint[0])]
    return out


def cuffs(paint, arm=16.4, leg=6.4):
    """Locks around the forearms and the calves."""
    out = []
    for part, x, _ in ARMS:
        out += ruff(part, x + 2, arm, 2.5, 2.5, range(0, 360, 45), (2.1, 1.9), paint, 10, 0.7)
    for part, x, s in LEGS:
        out += ruff(part, (x - 0.25 if s < 0 else x + 0.05) + 2.1, leg, 2.3, 2.45, range(0, 360, 45), (2, 2), paint, 8, 0.7)
    return out


def skirt(under, over, trim, long, short, flare=8):
    """Two layers of panels: long ones, and shorter ones over them, with a border."""
    out = []
    for down, open_, off, paint in ((long, flare, 0, under), (short, flare + 5, 0.75, over)):
        for s in (-1, 1):
            for x, z, w, d, lean, k in ((2.9, -3.2 - off, 4, 0.7, 7, 0.7), (5 + off * 0.5, -2.6, 0.7, 5.2, 0, 1.2), (2.8, 2.6 + off, 5, 0.7, -8, 0.5)):
                out.append(Box("body", (s * x - w / 2, 12.6 - down, z), (w, down, d), edged(paint, trim, 1), (lean, 0, s * open_ * k), (s * x, 12.6, z)))
    return out


def apron(paint, trim, gem, long=9, wide=3.4):
    """The long piece in front of the legs, a jewel at its end."""
    return [Box("body", (-wide / 2, 12.4 - long, -4.5), (wide, long, 0.6), edged(paint, trim, 0.8, ("bottom", "start", "end")), (6, 0, 0), (0, 12.4, -4.2))] + gemmed("body", 0, 14.4 - long, -4.9 - long * 0.1, 1.6, trim, gem)


def gemmed(part, x, y, z, size, trim, gem):
    """A jewel on its corner, in its setting."""
    return [Box(part, (x - size / 2, y - size / 2, z), (size, size, 0.8), plain(trim, 0.08), (0, 0, 45)), Box(part, (x - size * 0.3, y - size * 0.3, z - 0.35), (size * 0.6, size * 0.6, 0.6), plain(gem, 0.03), (0, 0, 45))]


def plate(paint, trim, low=17.6):
    """Two halves of a breastplate, and narrower bands under them."""
    out = [Box("body", (-4.9 if s < 0 else 0.15, low, -3.7), (4.75, 23.6 - low, 1.6), edged(paint, trim, 0.8, ("bottom", "start" if s > 0 else "end")), (4, -s * 8, s * 4), (0, 21, -3)) for s in (-1, 1)]
    return out + [Box("body", (-4.6, low - 1.5, -3.15), (9.2, 1.7, 0.9), edged(paint, trim, 0.5)), Box("body", (-4.8, low - 1, 1.9), (9.6, 24.2 - low, 1.1), edged(paint, trim, 0.8, ("top", "bottom")))]


def face(part, x, y, z, size, paint, eye, trim):
    """The mask of a beast in metal, for a buckle or a clasp: brow, muzzle, eyes, two fangs."""
    k = size / 4
    out = [Box(part, (x - 2 * k, y - 1.2 * k, z), (4 * k, 2.8 * k, 0.9), paint), Box(part, (x - 1.1 * k, y - 1.9 * k, z - 0.7), (2.2 * k, 2 * k, 1.1), plain(tone(trim, 1), 0.1))]
    for s in (-1, 1):
        out += [Box(part, (x + s * 1.3 * k - 0.45 * k, y + 0.2 * k, z - 0.25), (0.9 * k, 0.6 * k, 0.5), plain(eye, 0.03), (0, 0, s * 14)), Box(part, (x + s * 1.5 * k - 0.6 * k, y + 1.3 * k, z), (1.2 * k, 1.3 * k, 0.8), paint, (0, 0, -s * 16)),
                Box(part, (x + s * 0.75 * k - 0.25 * k, y - 2.9 * k, z - 0.6), (0.5 * k, 1.2 * k, 0.5), plain(BONE, 0.05))]
    return out


def guards(paint):
    """A plate on the back of each forearm."""
    return [Box(arm, (x + 0.2, 13.2, -3), (3.6, 3.2, 0.9), paint) for arm, x, _ in ARMS]


def chain(points, colour, thick=0.45):
    return [bar("body", a, b, thick, plain(colour, 0.08)) for a, b in zip(points, points[1:])]


def pelt(paint, locks, long, flare=6, lean=-10, paw=None, claw=CLAW):
    """The skin down the back: three panels, a row of locks over their top and one at their end, the paws at the corners."""
    out = []
    for x, wide, down, turn, z in ((-4.6, 5, long - 2, -flare, 3.6), (4.6, 5, long - 2, flare, 3.6), (0, 6, long, 0, 4.1)):
        turned, root = (lean, 0, turn), (x * 0.7, 24, z)
        out.append(Box("body", (x - wide / 2, 24 - down, z), (wide, down, 0.8), paint, turned, root))
        for row, (y, size) in enumerate(((23.4, 3.6), (20.6, 3.2), (26 - down, 3))):
            out += [Box("body", (x - wide / 2 + wide / 3 * i + 0.1, y - size * (0.85 + 0.3 * grain(i, row, x)), z + 0.7), (wide / 3, size, 0.7), locks[(i + row) % len(locks)], turned, root) for i in range(3)]
        if paw and x:
            s = 1 if x > 0 else -1
            out += [Box("body", (x + s * 1.1 - 1.3, 22.4 - down, z - 0.2), (2.6, 3.4, 1.5), paw, turned, root)] + [Box("body", (x + s * 1.1 - 1.15 + 0.85 * i, 21.3 - down, z + 0.2), (0.6, 1.4, 0.8), plain(claw, 0.05), turned, root) for i in range(3)]
    return out


def hood(coat_paint, top, muzzle, nose, eye, snout=4.6, wide=5, high=2.4, fangs=1.4, cheek=None, nape=None, locks=None, back=None):
    """The head of a beast laid on that of the wearer: its upper jaw over the forehead, its cheeks along theirs, the face free."""
    plain_top = plain(top, 0.25)
    out = [Box("head", (-4.7, 31, -4.5), (9.4, 2.6, 9.2), plain_top), Box("head", (-4, 33.4, -3.6), (8, 1, 7), plain(tone(top, 0.6), 0.25)), Box("head", (-4.7, 22.6, 3.2), (9.4, 9, 1.6), nape or coat_paint)]
    out += [Box("head", (s * 4.45 - 0.45, 23.6, -1.6), (0.9, 7.8, 5.2), cheek or coat_paint) for s in (-1, 1)]
    # the jaw: a bridge, a paler muzzle, the nose
    z = -4.5 - snout
    out += [Box("head", (-wide / 2, 31.3, z), (wide, high, snout + 0.4), by_side(plain_top, front=plain(muzzle, 0.15), bottom=plain(tone(muzzle, -2), 0.1))), Box("head", (-wide / 2 - 0.2, 31, z - 0.2), (wide + 0.4, 1.1, snout * 0.62), plain(muzzle, 0.15)),
            Box("head", (-1, 31.3 + high - 1, z - 0.5), (2, 1.2, 0.9), plain(nose, 0.05))]
    for s in (-1, 1):
        out += [Box("head", (s * (wide / 2 + 0.75) - 0.8, 32.4, -5), (1.6, 1.2, 0.7), plain(eye, 0.03), (0, 0, s * 12)), Box("head", (s * (wide / 2 + 0.7) - 1.2, 33.4, -5.2), (2.4, 0.7, 1.2), plain(tone(top, -1), 0.1), (0, 0, s * 14))]
        out += [Box("head", (s * (wide / 2 - 0.5) - 0.4, 31.1 - long, at), (0.8, long, 0.8), plain(BONE, 0.05)) for long, at in ((fangs, z + 0.1), (fangs * 0.5, z + 1.6), (fangs * 0.5, z + 2.9))]
        # the ridge of the muzzle and a row of small teeth
        out += [Box("head", (s * (wide / 2 - 0.75) - 0.35, 31.3 + high, z + 0.8), (0.7, 0.4, snout - 0.8), plain(tone(top, 0.9), 0.1))]
    if locks:
        out += [Box("head", (s * 4.9 - 0.4, 28.6 - 2.5 * i - 2.2, -1.9 + 0.7 * k + 1.7 * k), (0.8, 3, 1.9), locks[(i + k) % 3], (0, 0, s * 9), (s * 4.9, 28.6 - 2.5 * i, 0)) for s in (-1, 1) for i in range(2) for k in range(3)]
        out += ruff("head", 0, 27, 4.4, 4.8, (138, 159, 180, 201, 222), (2.5, 4.4), back or locks, 9) + ruff("head", 0, 30.6, 4.4, 4.8, (128, 149, 170, 191, 212, 232), (2.4, 3.6), back or locks, 9)
    return out


def ears(paint, inside, wide, tall, x=3.1, lean=14, thick=1.1, low=33.2):
    out = []
    for s in (-1, 1):
        at = (s * x, low, 0)
        out += [Box("head", (s * x - wide / 2, low, -0.6), (wide, tall * 0.55, thick), by_side(paint, front=plain(inside, 0.1)), (0, 0, -s * lean), at),
                Box("head", (s * x - wide * 0.34, low + tall * 0.5, -0.55), (wide * 0.68, tall * 0.3, thick - 0.1), by_side(paint, front=plain(inside, 0.1)), (0, 0, -s * lean), at),
                Box("head", (s * x - wide * 0.17, low + tall * 0.78, -0.5), (wide * 0.34, tall * 0.22, thick - 0.2), paint, (0, 0, -s * lean), at)]
    return out


def string(y, sizes, paint, z=-3.7):
    """Claws on a cord, around the neck."""
    n = len(sizes)
    return [Box("body", (-0.45 + 1.5 * (i - (n - 1) / 2), y + 0.28 * (i - (n - 1) / 2) ** 2 - long, z), (0.9, long, 0.7), paint, (0, 0, 4 * (i - (n - 1) / 2))) for i, long in enumerate(sizes)]


def brush(points, thick, paint, tip):
    """A tail: it follows a line, thick in its middle."""
    n = len(points) - 1
    return [bar("body", a, b, thick * (0.7 + 0.6 * math.sin(math.pi * (i + 0.7) / n)), tip if i == n - 1 else paint) for i, (a, b) in enumerate(zip(points, points[1:]))]


# ---- the five ----------------------------------------------------------------------------------------------------

def earthly():
    """1. The wolf: grey fur, worn leather in bands, a knife, a short skin with its tail."""
    f, smooth, locks, iron, leather = fur(GREY, ASHEN, 1), fur(GREY, ASHEN, 2, 0), tufts(GREY, ASHEN), plain(IRON, 0.12), plain(TAN, 0.15)
    out = tunic(DARK, TAN, HIDE, IRON, ASHEN, True) + skirt(plain(tone(HIDE, -1), 0.15), leather, IRON, 8, 5)
    out += cuffs(locks) + shoulders(locks, 2.8, smooth) + pelt(f, locks, 15, 6, -10, smooth, BONE) + hood(f, GREY, ASHEN, DARK, AMBER, nape=smooth, locks=locks) + ears(smooth, tone(ASHEN, -2), 3, 4.6)
    # bands of leather on the ribs, a fang where the straps cross, the buckle
    out += [Box("body", (-4.7, 15.6 + 1.7 * i, -2.85), (9.4, 1.5, 0.7), edged(plain(HIDE, 0.15), IRON, 0.4)) for i in range(2)] + [Box("body", (-1.1, 19.2, -3.8), (2.2, 2.2, 0.8), iron, (0, 0, 45)), Box("body", (-0.45, 17.4, -4.1), (0.9, 2.9, 0.7), plain(BONE, 0.05))]
    out += worn("legs", face("body", 0, 13.9, -4.2, 3.6, iron, AMBER, ASHEN)) + guards(edged(plain(HIDE, 0.1), IRON, 0.6, ("top", "bottom")))
    # at the belt: a pouch and a knife
    out += [Box("body", (3.2, 10, -4.6), (2.8, 3, 1.5), edged(leather, HIDE, 1, ("top",))), Box("body", (4.2, 11.6, -4.9), (0.8, 0.8, 0.5), iron), Box("body", (-5.2, 7.2, -4.6), (1.5, 5, 0.9), plain(HIDE, 0.1), (0, 0, -12)), Box("body", (-5.9, 11.9, -4.7), (1.1, 2.6, 1.1), plain(BONE, 0.1), (0, 0, -12))]
    return out + brush([(0, 12, 6.6), (0.9, 9.6, 8), (1.4, 6.8, 8.6), (1.2, 4.2, 8.2), (0.6, 2.4, 7.2)], 2.2, smooth, plain(ASHEN, 0.2))


def heavenly():
    """2. The bear: heavy fur, paws crossed on the chest, a mask of bronze, a string of claws."""
    f, smooth, locks, bronze, claw = fur(BROWN, HONEY, 3, 2.4), fur(BROWN, HONEY, 4, 0), tufts(BROWN, HONEY), plain(BRONZE, 0.12), plain(CLAW, 0.05)
    out = tunic(tone(MOSS, -2), MOSS, HIDE, BRONZE, AMBER) + skirt(falling(MOSS, tone(MOSS, -2), 2), edged(plain(HIDE, 0.12), tone(BRONZE, -2), 2), BRONZE, 10.4, 6) + apron(falling(tone(HIDE, 1), HIDE), BRONZE, AMBER, 8)
    out += cuffs(locks, 17, 7) + shoulders(locks, 3.9, smooth) + pelt(f, locks, 20, 7, -10, smooth) + hood(f, BROWN, HONEY, DARK, AMBER, 3.6, 5.8, 2.8, 1.2, nape=smooth, locks=locks)
    out += worn("legs", face("body", 0, 13.9, -4.3, 4.6, bronze, AMBER, BRONZE)) + guards(edged(plain(HIDE, 0.1), BRONZE, 0.7, ("top", "bottom")))
    for s in (-1, 1):
        out += [Box("head", (s * 3.7 - 1.4, 33.3, -1.2), (2.8, 2.5, 1.5), by_side(smooth, front=edged(plain(HONEY, 0.1), BROWN, 0.7, ("top", "start", "end")))), Box("head", (s * 3.7 + s * 1.2 - 0.5, 33.2, -1.5), (1, 1, 0.6), bronze, (0, 0, 45))]
        # a paw over each shoulder, held by a ring
        out += [Box("body", (s * 3.1 - 1.5, 17, -4.2), (3, 6.6, 1.5), smooth, (0, 0, -s * 6)), Box("body", (s * 3.1 - 1.7, 20.6, -4.4), (3.4, 1, 1.9), bronze, (0, 0, -s * 6))] + [Box("body", (s * 3.4 - 1.25 + 0.95 * i, 15.7, -4.5), (0.65, 1.8, 0.9), claw, (0, 0, -s * 6)) for i in range(3)]
        out += [Box("body", (s * 5.3 - 0.5, 8.6, -2.2), (1, 3.6, 1), bronze), Box("body", (s * 5.3 - 0.35, 6.8, -2), (0.7, 2, 0.7), claw)]
    return out + chain([(-4.4, 23.4, -4.6), (-2, 21.5, -4.8), (0, 20.9, -4.9), (2, 21.5, -4.8), (4.4, 23.4, -4.6)], BRONZE) + string(21, (1.5, 1.9, 2.4, 1.9, 1.5), claw, -5.1)


def divine():
    """3. The tiger: the king of beasts in crimson silk and plates of gold, its skin down to the ground."""
    f, smooth, gold = fur(ORANGE, CREAM, 5, 2, stripes), fur(ORANGE, ORANGE, 6, 0, stripes), plain(GOLD, 0.1)
    locks, white = [falling(ORANGE, CREAM, 1, 0, 0.5), falling(tone(ORANGE, -0.6), ORANGE, 2), falling(STRIPE, tone(STRIPE, 1), 3)], tufts(CREAM, SNOW)
    silk = falling(CRIMSON, tone(CRIMSON, -2), 3)
    out = tunic(tone(CRIMSON, -3), CRIMSON, STRIPE, GOLD, RUBY) + skirt(silk, smooth, GOLD, 11.6, 6.4, 9) + apron(silk, GOLD, RUBY, 10)
    out += plate(falling(GOLD, tone(GOLD, -3), 2), CREAM, 18.4) + cuffs(white, 16.8) + shoulders(locks, 3.1, smooth) + pelt(f, locks, 22, 7, -10, smooth, GOLD) + hood(f, ORANGE, CREAM, rgb("#B5544A"), GOLD, 4, 5.4, 2.6, 1.7, white[0], smooth, white, locks)
    out += ears(smooth, CREAM, 2.6, 2.4, 3.5, 10) + worn("legs", face("body", 0, 14, -4.4, 4.6, gold, RUBY, GOLD)) + guards(edged(plain(STRIPE, 0.1), GOLD, 0.8, ("top", "bottom")))
    # the mark of a king on its brow, its stripes
    out += [Box("head", (-1.6, 34.3, z), (3.2, 0.25, 0.7), plain(STRIPE, 0.05)) for z in (-3.2, -1.7, -0.2)] + [Box("head", (-0.35, 34.35, -3.2), (0.7, 0.25, 3.6), plain(STRIPE, 0.05))]
    out += [Box("head", (s * 3.6 - 1.1, 33.55, z), (2.2, 0.2, 0.8), plain(STRIPE, 0.05)) for s in (-1, 1) for z in (-3.6, 2)]
    for s, arm in ((-1, "right_arm"), (1, "left_arm")):
        # a clasp of gold on each shoulder, and the chain between them
        out += gemmed("body", s * 4.1, 22.6, -4.9, 2.2, GOLD, RUBY) + [Box(arm, (s * 6 - 2.55, 19.3, -2.55), (5.1, 1, 5.1), gold)]
        out += [Box("head", (s * 5.3 - 0.3, 25.4, -2.4), (0.6, 2.6, 0.6), gold), Box("head", (s * 5.3 - 0.5, 24.4, -2.6), (1, 1, 1), plain(RUBY, 0.05), (0, 0, 45))]
    out += chain([(-4.1, 21.6, -5), (-2, 19.9, -5), (0, 19.3, -5), (2, 19.9, -5), (4.1, 21.6, -5)], GOLD) + gemmed("body", 0, 18.7, -5.2, 1.8, GOLD, RUBY)
    return out + brush([(4.9, 12.6, 2.6), (6.2, 11.8, -1.6), (5.6, 9.6, -4.6), (5.4, 6.8, -5.6), (6, 4.2, -5.8), (7, 2.8, -5.2)], 1.5, smooth, plain(STRIPE, 0.1))


def immortal():
    """4. The white stag: a crown of golden antlers hung with jade, snow and silk, leaves of gold."""
    f, gold, jade = fur(SNOW, SNOW, 8, 1.6, spots), plain(GOLD, 0.1), plain(JADE, 0.03)
    smooth, locks, silk = plain(SNOW, 0.08), tufts(SNOW, PEARL), falling(SILK, JADE, 4, 0, 0.35)
    out = tunic(tone(LEAF, -3), SILK, LEAF, GOLD, JADE) + skirt(silk, edged(plain(LEAF, 0.08), SNOW, 2), GOLD, 11.8, 6, 10) + apron(falling(SNOW, JADE, 2, 0, 0.3), GOLD, JADE, 10.6)
    out += cuffs(locks) + shoulders(locks, 2.8, smooth) + pelt(f, locks, 22.8, 7, -10) + hood(f, SNOW, PEARL, tone(LEAF, -3), JADE, 4.8, 4, 2.3, 0.01, nape=smooth, locks=locks)
    for s, arm in ((-1, "right_arm"), (1, "left_arm")):
        out += [Box("head", (s * 5 - 1.9, 32.2, 0), (3.8, 1.6, 0.9), by_side(smooth, front=edged(plain(rgb("#E7C9C2"), 0.05), SNOW, 0.5, ("top", "bottom"))), (0, -s * 14, -s * 16), (s * 3.6, 33, 0))]
        beam = [(s * 2, 33.8, 0.4), (s * 3.6, 36.4, 1.4), (s * 5.4, 38.6, 1.6), (s * 5.9, 41.2, 0.8), (s * 4.9, 43.4, -0.2)]
        out += [bar("head", a, b, t, gold) for a, b, t in zip(beam, beam[1:], (1.4, 1.2, 1, 0.8))]
        out += [bar("head", a, b, 0.8, gold) for a, b in ((beam[1], (s * 2.7, 39, -0.9)), (beam[2], (s * 7.6, 40.4, 0.4)), (beam[3], (s * 7.6, 43.2, 0)), (beam[0], (s * 2.4, 36, -2.2)), ((s * 7.6, 40.4, 0.4), (s * 7.9, 42, -0.6)))]
        # drops of jade under the antlers
        for x, y, z, long in ((3.7, 36, 1.4, 1.6), (6.9, 39.7, 0.6, 2.4)):
            out += [Box("head", (s * x - 0.15, y - long, z - 0.15), (0.3, long, 0.3), gold), Box("head", (s * x - 0.5, y - long - 1, z - 0.5), (1, 1, 1), jade, (0, 45, 45))]
        # leaves of gold on the chest and under the fur of the arms, silk that falls from the shoulders
        out += [Box("body", (s * (1.5 + 1.25 * i) - 0.75, 18.8 + 1.1 * i, -3.9 + 0.1 * i), (1.5, 3.4, 0.6), edged(plain(LEAF, 0.05), GOLD, 0.5, ("start", "end", "bottom")), (0, 0, -s * (24 + 8 * i))) for i in range(3)]
        out += [Box(arm, (s * 6 - 2.5, 18.9, -2.5), (5, 0.9, 5), gold), Box(arm, (s * 8.35 - 0.3, 12.8, -1.4), (0.6, 6.4, 2.8), edged(silk, GOLD, 0.7), (0, 0, s * 9), (s * 8.35, 19, 0))]
    out += gemmed("head", 0, 33.4, -5.6, 1.9, GOLD, JADE) + gemmed("body", 0, 19, -4.5, 2.4, GOLD, JADE) + worn("legs", gemmed("body", 0, 13.9, -4.4, 3.4, GOLD, JADE))
    out += chain([(-4.4, 23.2, -4), (-2.2, 21.4, -4.5), (0, 20.8, -4.6), (2.2, 21.4, -4.5), (4.4, 23.2, -4)], GOLD) + [Box("body", (-0.15, 16.2, -4.5), (0.3, 1.6, 0.3), gold), Box("body", (-0.45, 15.6, -4.7), (0.9, 0.9, 0.9), jade, (0, 0, 45))]
    # what holds the skin: a jewel in the back, its chains, two ribbons of silk down to the ground
    out += gemmed("body", 0, 20.6, 7, 3, GOLD, JADE) + [Box("body", (-0.9, 19.7, 7.7), (1.8, 1.8, 0.6), jade, (0, 0, 45))] + chain([(-6, 23.4, 5.4), (-3, 21.4, 6.6), (0, 20.6, 7.2), (3, 21.4, 6.6), (6, 23.4, 5.4)], GOLD, 0.6)
    return out + [Box("body", (s * 1.7 - 1.5, 2.6, 6.2), (3, 17, 0.5), edged(falling(LEAF, JADE, 3), GOLD, 1, ("bottom", "start" if s > 0 else "end")), (-11, 0, s * 4), (s * 0.6, 19.6, 6.9)) for s in (-1, 1)]


def dragon_shoulder(arm, x, s):
    """The head of a dragon that bites the arm: brow, muzzle, eyes of light, fangs, two horns."""
    skin, gold, bone, m = plain(SHEEN, 0.12), plain(MANE, 0.1), plain(BONE, 0.05), x + 2
    turn, at = (0, -s * 38, 0), (m, 22, 0)
    out = [Box(arm, (m - 2.5, 21.6, -2.5), (5, 3.2, 5), scales(SCALE, SHEEN)), Box(arm, (m - 1.9, 20.4, -4), (3.8, 2.6, 2.6), skin, turn, at), Box(arm, (m - 2, 22.9, -3.1), (4, 0.9, 2), gold, turn, at), Box(arm, (m - 1.2, 22.8, -4.2), (2.4, 0.7, 1), gold, turn, at)]
    for k in (-1, 1):
        out += [Box(arm, (m + k * 1.25 - 0.55, 22.1, -4.15), (1.1, 0.8, 0.5), plain(PALE, 0.02), turn, at, True), Box(arm, (m + k * 1.4 - 0.35, 19, -3.9), (0.7, 1.6, 0.7), bone, turn, at), Box(arm, (m + k * 0.5 - 0.25, 19.7, -3.9), (0.5, 0.9, 0.5), bone, turn, at),
                Box(arm, (m + k * 1.6 - 0.4, 23.6, -2.2), (0.8, 0.8, 4), gold, turn, at)]
    return out


def primordial():
    """5. The dragon: black scales, a belly of gold, a crown of horns, a mane of fire down to a tail that touches the ground."""
    skin, gold, dark = scales(SCALE, SHEEN), plain(MANE, 0.1), plain(NIGHT, 0.12)
    locks, belly, silk = tufts(MANE, PALE), falling(PALE, tone(MANE, -2), 1), falling(NIGHT, rgb("#5A1A1E"), 5, 0, 0.35)
    out = tunic(NIGHT, SCALE, NIGHT, MANE, PALE) + skirt(silk, skin, MANE, 12, 7, 10) + apron(silk, MANE, PALE, 11, 3.8)
    # the belly: bands of gold that get narrower, between two plates of scales
    out += [Box("body", (-2.5 + 0.12 * i, 21.8 - 1.45 * i, -3.9 + 0.1 * i), (5 - 0.24 * i, 1.7, 0.9), belly, (-7, 0, 0)) for i in range(5)]
    out += [Box("body", (s * 3.7 - 1.45, 15.8, -3.4), (2.9, 7.8, 1.1), edged(skin, MANE, 0.6, ("end" if s < 0 else "start", "top")), (0, -s * 8, s * 3)) for s in (-1, 1)] + [Box("body", (-4.8, 16, 1.9), (9.6, 8.2, 1.1), skin)]
    out += worn("legs", face("body", 0, 14, -4.5, 5.2, gold, rgb("#FF5A3C"), MANE)) + guards(edged(plain(SHEEN, 0.1), MANE, 0.8, ("top", "bottom")))
    back = edged(skin, MANE, 1, ("bottom",))
    for x, wide, down, turn, z in ((-4.8, 5, 21.4, -8, 3.6), (4.8, 5, 21.4, 8, 3.6), (0, 6, 23, 0, 4.1)):
        out.append(Box("body", (x - wide / 2, 24 - down, z), (wide, down, 0.8), back, (-11, 0, turn), (x * 0.7, 24, z)))
    out += hood(skin, SCALE, SHEEN, MANE, rgb("#FF5A3C"), 5.6, 4.8, 2.6, 1.5) + [Box("head", (-2, 34.1, -8.6), (4, 0.5, 3.8), gold), Box("head", (-0.9, 34.2, -10), (1.8, 0.9, 1.4), gold)]
    for arm, x, s in ARMS:
        out += dragon_shoulder(arm, x, s) + [Box(arm, (x - 0.5, 16.6, -2.5), (5, 1, 5), gold)]
        # two pairs of horns
        beam = [(s * 2.4, 33.6, -0.8), (s * 3.8, 36.2, 1.6), (s * 5.4, 38.4, 4), (s * 5.8, 41.2, 5.4), (s * 5, 43.4, 5.2)]
        out += [bar("head", a, b, t, gold) for a, b, t in zip(beam, beam[1:], (1.8, 1.5, 1.1, 0.7))] + [bar("head", a, b, 0.8, gold) for a, b in ((beam[1], (s * 5.8, 37.6, 0)), (beam[2], (s * 7.6, 40, 3.4)))]
        out += [bar("head", (s * 4.4, 32.6, 0), (s * 6.4, 33.6, 3), 1.1, plain(BONE, 0.08)), bar("head", (s * 6.4, 33.6, 3), (s * 7.2, 35.4, 5), 0.7, plain(BONE, 0.08))]
        # whiskers, and locks of the mane at the cheeks
        out += [bar("head", a, b, 0.5, gold) for a, b in (((s * 2.5, 32.4, -9.2), (s * 5.6, 33, -9)), ((s * 5.6, 33, -9), (s * 7.8, 31.6, -7.4)), ((s * 7.8, 31.6, -7.4), (s * 8.4, 28.8, -6)))]
        out += [Box("head", (s * 5 - 0.35, 28.6 - 2.3 * i, 0.4), (0.7, 2, 4.8 - 0.8 * i), locks[i], (0, s * 26, 0), (s * 5, 30, 0.4)) for i in range(3)]
    # the mane, from the brow to the waist
    out += [Box("head", (-1.5, 33.8, -2.6 + 1.9 * i), (3, 2.6 + 0.4 * i, 1.5), locks[i % 3], (-26, 0, 0)) for i in range(4)] + ruff("head", 0, 32, 4.2, 4.9, (150, 170, 190, 210), (2.6, 4.6), locks, 14) + ruff("head", 0, 28.4, 4.2, 5, (140, 160, 180, 200, 220), (2.6, 5), locks, 12)
    for i in range(6):
        y = 23 - 1.9 * i
        out += [Box("body", (x - 1, y - 3.4, 5.1 + (24 - y) * 0.2), (2, 3.6, 0.9), locks[(i + int(x)) % 3], (-17, 0, x * 5)) for x in ((-1.7, 0, 1.7) if i < 3 else (-0.9, 0.9) if i < 5 else (0,))]
    # the tail: rings of scales with a crest, a tuft of fire at its end
    line = [(0, 13.4, 7.2), (0.6, 10.4, 9), (1.6, 7.2, 10.2), (2.8, 4.4, 10.6), (4.4, 2.4, 10.4), (6.4, 1.8, 9.6)]
    for i, (a, b) in enumerate(zip(line, line[1:])):
        out += [bar("body", a, b, 3.4 - 0.4 * i, plain(SHEEN if i % 2 else SCALE, 0.12)), bar("body", (a[0], a[1] + 0.3, a[2] + 1.8 - 0.2 * i), (b[0], b[1] + 0.3, b[2] + 1.6 - 0.2 * i), 0.9, gold)]
    return out + [bar("body", line[-1], e, 0.9, locks[i]) for i, e in enumerate(((8.6, 3.6, 9.4), (9.2, 2, 8.8), (8.4, 1, 8.2)))]


OUTFITS = {"earthly": earthly, "heavenly": heavenly, "divine": divine, "immortal": immortal, "primordial": primordial}
