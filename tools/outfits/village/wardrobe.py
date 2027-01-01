"""What the people of the villages wear, piece by piece: a jacket and trousers or a skirt, a robe, what goes over them, hats and tools."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../sects"))
from tailor import Box, bar, cloth, edged, grain, over, plain, rgb, sketch, tone  # noqa: E402

ARMS = (("right_arm", -8), ("left_arm", 4))
LEGS = (("right_leg", -3.9), ("left_leg", -0.1))
WHITE, INK, STRAW, LEATHER, WOOD, IRON, GOLD, FUR = (rgb(c) for c in ("#F1ECDF", "#25232A", "#D3AE67", "#80563A", "#7A5436", "#9AA2AA", "#D2A04A", "#F0E4CE"))
# a chest is nine pixels wide: one side is folded over the other
COLLAR = ["..wsssw..", "..twswt..", "...twt...", "....tw...", ".....tw..", "......tw."]


def fur(colour=FUR, seed=0):
    def paint(u, v, w, h, side):
        return tone(colour, round((grain(u, v, seed) - 0.55) * 5) / 2)
    return paint


def straw(colour=STRAW):
    def paint(u, v, w, h, side):
        return tone(colour, (0.7 if (int(u) + int(v)) % 2 else -0.6) + (grain(u, v, 4) - 0.5))
    return paint


def quilted(inner):
    """Stitches in lozenges: it is padded."""
    def paint(u, v, w, h, side):
        c = inner(u, v, w, h, side)
        return c if c is None or side in ("top", "bottom") or v < 1 or int(v) % 4 and (int(u) + 2 * (int(v) // 4 % 2)) % 4 else tone(c, -0.55)
    return paint


class Cut:
    """How warm a cloth is."""

    def __init__(self, name):
        self.name, self.warm, self.light = name, name == "warm", name == "light"

    def dye(self, colour):
        return tone(colour, 0.9) if self.light else tone(colour, -0.4) if self.warm else colour

    def cloth(self, colour, folds=0.8, seed=0, **more):
        painted = cloth(self.dye(colour), folds, seed, **more)
        return quilted(painted) if self.warm else painted


# ---- on the body ---------------------------------------------------------------------------------------------------

def sleeves(cut, colour, trim, wide=0.0):
    out = []
    for arm, x in ARMS:
        if cut.light:
            out.append(Box(arm, (x - 0.5, 17.6, -2.5), (5, 6.8, 5), edged(cut.cloth(colour, 0.7, 3), trim)))
            continue
        out.append(Box(arm, (x - 0.35, 14.5, -2.35), (4.7, 9.8, 4.7), cut.cloth(colour, 0.7, 3)))
        out.append(Box(arm, (x - 0.55, 13 - wide, -2.55 - wide / 2), (5.1, 4.4 + wide, 5.1 + wide), edged(cut.cloth(colour, 0.7, 5), trim)))
        if cut.warm:
            out.append(Box(arm, (x - 0.75, 12.8, -2.8), (5.5, 1.9, 5.6), fur(seed=6)))
    return out


def jacket(cut, colour, trim, ribbon=None, low=15.2, skin=rgb("#E9BE9A")):
    """Folded over the chest and tied by a long ribbon."""
    front = sketch(COLLAR, {"w": WHITE, "t": trim, "s": skin})
    out = [Box("body", (-4.4, low, -2.45), (8.8, 24.3 - low, 4.9), over(edged(cut.cloth(colour, 0.6, 1), tone(colour, -1.4)), ("front", front)))]
    if ribbon:
        painted = plain(ribbon, 0.4)
        out += [Box("body", (1.7, 18, -3.1), (1.7, 1.3, 0.7), painted), Box("body", (2, 12.4, -3), (1, 6, 0.4), painted, (0, 0, -3)), Box("body", (1.2, 14.2, -2.95), (0.9, 4.2, 0.4), painted, (0, 0, 8))]
    if cut.warm:
        out.append(Box("body", (-5.2, 22.1, -3.4), (10.4, 2.7, 6.8), fur()))
    return out


def trousers(cut, colour):
    out = []
    for leg, x in LEGS:
        side = -0.3 if leg == "right_leg" else 0
        if cut.light:
            out += [Box(leg, (x + side, 5.4, -2.4), (4.3, 7, 4.8), edged(cut.cloth(colour, 0.7, 7), tone(colour, -1))), *sandal(leg, x)]
            continue
        out.append(Box(leg, (x + side, 3, -2.5), (4.3, 9.3, 5), cut.cloth(colour, 0.9, 7)))
        out.append(Box(leg, (x - 0.1, 1.8, -2.2), (4.2, 1.6, 4.4), plain(WHITE, 0.4)))
        out += boot(leg, x) if cut.warm else shoe(leg, x)
    return out


def skirt(cut, colour, hem):
    """Tied high, it opens like a bell; each leg takes its half."""
    out = [Box("body", (-4.55, 11.6, -2.7), (9.1, 5, 5.4), cut.cloth(colour, 1.1, 2))]
    out.append(Box("body", (-4.6, 15.7, -2.75), (9.2, 1.1, 5.5), plain(WHITE, 0.3)))
    rows = ((8.4, 3.8, 0.5), (5.2, 3.4, 1.2), (3 if cut.light else 1, 2.4 if cut.light else 4.4, 1.9))
    for leg, x in LEGS:
        for i, (y, high, flare) in enumerate(rows):
            painted = cut.cloth(colour, 1.1, 2 + i, hem=hem if i == 2 else None, shade_top=False)
            out.append(Box(leg, (-4.3 - flare if x < -1 else 0, y, -2.5 - flare), (4.3 + flare, high, 5 + 2 * flare), painted))
        out += sandal(leg, x) if cut.light else boot(leg, x) if cut.warm else shoe(leg, x)
    return out


def robe(cut, colour, trim, sash, end=2.0):
    """Long, with wide sleeves and a sash."""
    end += 2.5 if cut.light else 0
    out = jacket(cut, colour, trim, low=12) + sleeves(cut, colour, trim, 1.2)
    out += [Box("body", (-4.65, 13, -2.75), (9.3, 2.6, 5.5), edged(plain(sash, 0.5), tone(sash, 2), 0.6, ("top", "bottom"))), Box("right_leg", (-1.4, 4.6, -3.2), (1.3, 7.8, 0.4), plain(sash, 0.5))]
    for leg, x in LEGS:
        low = -4.5 if x < -1 else 0
        out.append(Box(leg, (low, end, -2.75), (4.5, 12.6 - end, 5.5), edged(cut.cloth(colour, 1, 4, shade_top=False), trim)))
        out += sandal(leg, x) if cut.light else boot(leg, x) if cut.warm else shoe(leg, x)
    return out


def shoe(leg, x):
    return [Box(leg, (x - 0.2, 0.5, -2.9), (4.2, 1.7, 5.1), plain(INK, 0.3)), Box(leg, (x - 0.25, 0, -3), (4.3, 0.6, 5.3), plain(WHITE, 0.3))]


def boot(leg, x):
    return [Box(leg, (x - 0.2, 0, -2.8), (4.3, 4, 5.1), plain(tone(LEATHER, -1), 0.5)), Box(leg, (x - 0.35, 3.5, -2.7), (4.5, 1.5, 5.4), fur(seed=2))]


def sandal(leg, x):
    return [Box(leg, (x - 0.15, 0, -2.6), (4.2, 0.7, 4.9), straw()), Box(leg, (x - 0.1, 0.7, -2.2), (4.1, 0.8, 1.2), straw())]


# ---- over it -------------------------------------------------------------------------------------------------------

def vest(cut, colour, trim, fluffy=False, low=13.4):
    """Without sleeves, open on the chest."""
    inner = fur(colour) if fluffy else cut.cloth(colour, 0.5, 8)

    def paint(u, v, w, h, side):
        if side == "front" and abs(u - w / 2) < 1.3:
            return None
        if side in ("top", "bottom"):
            return inner(u, v, w, h, side) if side == "bottom" or abs(u - w / 2) > 2.5 else None
        near = side == "front" and abs(u - w / 2) < 2.3 or h - v < 1
        return tone(trim, (grain(u, v) - 0.5)) if near else inner(u, v, w, h, side)
    return [Box("body", (-4.8, low, -2.95), (9.6, 24.5 - low, 5.9), paint)]


def apron(colour, bib=True, end=4.5):
    """From the chest or the waist down to the knees, tied in the back."""
    painted = edged(cloth(colour, 0.5, 6), tone(colour, -2), 1, ("bottom", "start", "end"))
    out = [Box("body", (-4.7, 13.6, -2.8), (9.4, 1.2, 5.6), plain(tone(colour, -2), 0.5))]
    out.append(Box("body", (-3.5, 11.8, -3.15), (7, 9.4 if bib else 3, 0.5), painted))
    if bib:
        out += [Box("body", (x, 20.8, -2.9), (0.9, 3.6, 5.8), plain(tone(colour, -2), 0.5)) for x in (-3.4, 2.5)]
    for leg, x in LEGS:
        out.append(Box(leg, (-3.7 if x < -1 else 0, end, -3.1), (3.7, 12.4 - end, 0.5), edged(cloth(colour, 0.5, 6, shade_top=False), tone(colour, -2))))
    out += [Box("body", (-1.4, 12.6, 2.7), (2.8, 2.4, 0.8), plain(tone(colour, -1.4), 0.6))]
    return out


def belt(colour, buckle=None):
    out = [Box("body", (-4.65, 13, -2.75), (9.3, 1.7, 5.5), plain(colour, 0.5))]
    return out + ([Box("body", (-1, 12.9, -3.05), (2, 1.9, 0.5), plain(buckle, 0.4))] if buckle else [])


def gloves(colour):
    return [Box(arm, (x - 0.45, 11.6, -2.45), (4.9, 4, 4.9), edged(plain(colour, 0.5), tone(colour, 1.5), 1, ("top",))) for arm, x in ARMS]


def basket(filling=None):
    """On the back, held by two straps."""
    out = [Box("body", (-3.7, 13.4, 2.6), (7.4, 8, 4.8), edged(straw(), tone(STRAW, -3), 1, ("top", "bottom")))]
    out += [Box("body", (x, 14.6, -3), (0.9, 9.8, 5.9), plain(tone(STRAW, -3), 0.5)) for x in (-3.6, 2.7)]
    for i, colour in enumerate(filling or ()):
        x, z = -3.1 + (i % 3) * 2.1, 3.1 + (i // 3) * 2
        out.append(Box("body", (x, 20.4, z), (2, 2.4 + (i * 7 % 3) * 0.6, 1.9), plain(colour, 1.2, i), (6 - i * 3, i * 20, i * 5 - 10)))
    return out


def satchel(colour):
    """On one hip, its strap across the chest."""
    return [bar("body", (-4, 24, -2.9), (4.4, 14.6, -2.9), 0.9, plain(tone(colour, -2), 0.4)), bar("body", (-4, 24, 2.9), (4.4, 14.6, 2.9), 0.9, plain(tone(colour, -2), 0.4)),
            Box("body", (4.3, 10.8, -2.2), (2, 4.4, 4.6), edged(plain(colour, 0.6), tone(colour, 2), 1, ("top",)))]


def tube(colour, *ends):
    """Long rolls across the back."""
    out = [bar("body", (-4.6, 13.8, 3.7), (4.4, 24.6, 3.7), 2.2, plain(colour, 0.5)), bar("body", (-4, 24.2, -2.9), (4.4, 14, -2.9), 0.8, plain(tone(colour, -2), 0.4))]
    out += [Box("body", (4.2 + i * 1.1, 24.4 + i, 3 + i * 0.4), (1.1, 2.2, 1.1), plain(c, 0.3), (0, 0, -40)) for i, c in enumerate(ends)]
    return out


def quiver(feather):
    out = [bar("body", (-3.4, 13.2, 3.7), (2.4, 23.6, 3.7), 2.6, edged(plain(LEATHER, 0.6), GOLD, 1, ("top",))), bar("body", (4, 24.2, -2.9), (-4.4, 14, -2.9), 0.8, plain(tone(LEATHER, -2), 0.4))]
    for i in range(4):
        x, z = 1.9 + (i % 2) * 1.2, 3.1 + (i // 2) * 1.1
        out += [bar("body", (x, 22.6, z), (x + 1.3, 26, z), 0.4, plain(WOOD, 0.4)), bar("body", (x + 1, 25, z), (x + 1.7, 27, z), 0.9, plain(feather, 0.8, i))]
    return out


def hammer(x=-5.3):
    return [Box("body", (x, 9.6, -0.6), (0.9, 5.4, 0.9), plain(WOOD, 0.5)), Box("body", (x - 0.5, 14.2, -1.8), (1.9, 1.9, 3.4), plain(IRON, 0.7))]


def cleaver():
    return [Box("body", (-5.5, 13.6, -0.5), (0.9, 3, 1), plain(WOOD, 0.5)), Box("body", (-5.35, 9.6, -1.7), (0.5, 4.2, 3), edged(plain(IRON, 0.5), rgb("#E4EAEE"), 1, ("start",)))]


def gourd(colour=rgb("#C98F43")):
    red = plain(rgb("#B8322F"), 0.3)
    return [Box("body", (4.4, 9.2, -1.4), (2.6, 2.7, 2.6), plain(colour, 0.6)), Box("body", (4.8, 11.7, -1), (1.8, 1.8, 1.8), plain(tone(colour, 0.8), 0.6)), Box("body", (4.7, 11.4, -1.1), (2, 0.6, 2), red), Box("body", (5.3, 13.4, -0.5), (0.8, 1, 0.8), plain(WOOD, 0.4))]


def beads(colour=rgb("#6E3B26")):
    spots = ((-3.2, 22.6), (-3.1, 20.9), (-2.5, 19.3), (-1.4, 18), (0, 17.4), (1.4, 18), (2.5, 19.3), (3.1, 20.9), (3.2, 22.6))
    return [Box("body", (x - 0.7, y - 0.7, -3.5), (1.4, 1.4, 1.2), plain(GOLD if i == 4 else colour, 0.5, i)) for i, (x, y) in enumerate(spots)]


def fish():
    return [Box("body", (-6.4, 9.4, -2), (2, 4.2, 4), straw(tone(STRAW, -1.5))), Box("body", (-6, 12.4, -1.4), (1, 3, 1.4), plain(rgb("#8FB3C4"), 1), (0, 0, 10)), Box("body", (-6, 12.4, 0.4), (1, 2.4, 1.3), plain(rgb("#D98B6B"), 1), (0, 0, -8))]


def book(colour):
    """Held under an arm."""
    return [Box("left_arm", (2.9, 12.6, -2.6), (1.4, 5.4, 4.4), edged(plain(colour, 0.4), WHITE, 1, ("start",)))]


# ---- on the head ---------------------------------------------------------------------------------------------------

def horsehair_hat():
    """Black, round, wide and thin, tied by a string of beads."""
    dark = plain(INK, 0.35)
    out = [Box("head", (-3.9, 31.8, -3.9), (7.8, 3, 7.8), dark), Box("head", (-3.5, 34.6, -3.5), (7, 2.8, 7), dark), Box("head", (-4.05, 32, -4.05), (8.1, 0.9, 8.1), plain(tone(INK, 2.5), 0.3))]
    out += [Box("head", (-7.6, 31.3, -5.6), (15.2, 0.6, 11.2), dark), Box("head", (-5.6, 31.31, -7.6), (11.2, 0.58, 15.2), dark), Box("head", (-6.8, 31.32, -6.8), (13.6, 0.56, 13.6), dark)]
    for x in (-4.75, 4.35):
        out += [Box("head", (x, 24.6 + i * 1.7, -1.6), (0.5, 1, 0.5), plain(GOLD if i % 2 else INK, 0.2)) for i in range(4)]
    return out


def straw_hat():
    out = [Box("head", (-half, 30.4 + i * 1.15, -half), (2 * half, 1.2, 2 * half), straw(tone(STRAW, (-0.8, 0, 0.4, 0.2, -0.6)[i]))) for i, half in enumerate((8, 6.4, 4.8, 3.2, 1.5))]
    return out + [Box("head", (x, 24, -1.2), (0.4, 6.6, 0.8), plain(LEATHER, 0.3)) for x in (-4.85, 4.45)]


def scholar_hat():
    """Black gauze in three steps, higher in the back."""
    dark = plain(INK, 0.4)
    return [Box("head", (-4.75, 29.6, -4.75), (9.5, 3.6, 9.5), dark), Box("head", (-4.1, 33, -3.2), (8.2, 2.4, 7.6), dark), Box("head", (-3.2, 35, -0.6), (6.4, 2.2, 4.4), dark),
            Box("head", (-4.85, 29.5, -4.85), (9.7, 0.8, 9.7), plain(tone(INK, 2.5), 0.3)), Box("head", (-7.8, 30, 3.2), (3.4, 1.1, 0.5), dark, (0, 0, 8)), Box("head", (4.4, 30, 3.2), (3.4, 1.1, 0.5), dark, (0, 0, -8))]


def kerchief(colour):
    painted = cloth(colour, 0.6, 9)
    return [Box("head", (-4.75, 29.2, -4.95), (9.5, 3.7, 9.7), painted), Box("head", (-1.3, 28.6, 4.5), (2.6, 2, 1.2), plain(tone(colour, -1), 0.4)),
            Box("head", (-2.2, 25.6, 4.7), (1.5, 3.4, 0.5), painted, (0, 0, -8)), Box("head", (0.7, 25.2, 4.7), (1.5, 3.8, 0.5), painted, (0, 0, 8))]


def headband(colour):
    painted = plain(colour, 0.5)
    return [Box("head", (-4.75, 28.9, -5.05), (9.5, 1.4, 9.8), painted), Box("head", (-1, 25.4, 4.8), (0.9, 3.9, 0.4), painted, (0, 0, -9)), Box("head", (0.4, 26, 4.8), (0.9, 3.3, 0.4), painted, (0, 0, 10))]


def fur_cap(colour):
    return [Box("head", (-4.7, 31, -4.7), (9.4, 2.6, 9.4), quilted(cloth(colour, 0.4))), Box("head", (-5.1, 29.2, -5.3), (10.2, 2.3, 10.4), fur(seed=3)),
            Box("head", (-5.1, 24.8, -1.7), (0.9, 4.8, 3.6), fur(seed=4)), Box("head", (4.2, 24.8, -1.7), (0.9, 4.8, 3.6), fur(seed=5)), Box("head", (-0.9, 33.4, -0.9), (1.8, 1.2, 1.8), fur(seed=6))]
