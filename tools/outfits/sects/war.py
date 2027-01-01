"""The armour of war, that belongs to no sect: from the iron of a border soldier to the night and the light of the first age."""
import math

from first_age import emperor, seraph
from leaders import cape
from mont_hua import tunic
from people import body, tail
from tailor import Box, Floating, bar, cloth, edged, floating, grain, mix, over, plain, rgb, tone, worn
from yang import ARMS, LEGS, hair

IRON, HIDE, MOSS, STRAW = (rgb(c) for c in ("#5B6068", "#5A3E2B", "#56603F", "#C9B27C"))
STEEL, NIGHT, ICE, BRASS = (rgb(c) for c in ("#8FA3B8", "#22345C", "#DCE8F2", "#B08D4A"))
GOLD, IVORY, TEAL, BRONZE = (rgb(c) for c in ("#C8923A", "#F4EEDD", "#14605F", "#7A4E22"))
PEARL, JADE, LILAC, MIST = (rgb(c) for c in ("#E2E4F0", "#4FAF90", "#7E76BC", "#C6C3E6"))
HAIR = rgb("#241F22")


# ---- metal -------------------------------------------------------------------------------------------------------

def laced(metal, cord):
    """Upright plates side by side, a cord through the middle."""
    def paint(u, v, w, h, side):
        if int(u) % 2 == 1 and int(v) % 3 == 1:
            return cord
        return tone(metal, (0.9 if int(u) % 2 == 0 else -0.8) - (0.9 if int(v) % 3 == 2 else 0))
    return paint


MOUNTAIN = ("l.dl.d", ".lld..", "d.l.dl", "..dl.l")


def mountains(metal):
    """Small plates in the shape of a mountain, hooked in each other."""
    def paint(u, v, w, h, side):
        return tone(metal, {"l": 1, "d": -1.2, ".": 0}[MOUNTAIN[int(v) % 4][int(u) % 6]])
    return paint


# ---- pieces ------------------------------------------------------------------------------------------------------

def greaves(cloth_colour, metal, trim, high=7, knee=True, toe=0.0):
    """Trousers, a plate on the shin that stands out, a knee guard and iron shoes."""
    out = []
    for leg, x, s in LEGS:
        low = x - 0.4 if s < 0 else x + 0.05
        mid = low + 2.2
        out += [Box(leg, (low + 0.1, high - 1, -2.3), (4.15, 13 - high, 4.6), cloth(cloth_colour, 0.7, 4 + s)), Box(leg, (low, 0, -2.4), (4.35, high, 4.8), plain(tone(HIDE, -1.5), 0.3)),
                Box(leg, (low + 0.25, 1.4, -3.1), (3.85, high - 1.2, 1), edged(metal, trim, 0.8, ("top", "start", "end"))), Box(leg, (mid - 0.5, 1.8, -3.5), (1, high - 1.8, 0.6), plain(trim, 0.3)),
                Box(leg, (low + 0.05, 0, -3.7), (4.25, 1.7, 1.6), edged(metal, trim, 0.6, ("bottom",))), Box(leg, (low - 0.1, 0, -2.5), (4.55, 0.7, 5), plain(tone(HIDE, -2.5), 0.2))]
        if knee:
            out += [Box(leg, (mid - 1.9, high - 0.6, -3.6), (3.8, 2.6, 1.3), edged(metal, trim, 0.8, ("top", "bottom")), (-8, 0, 0)), Box(leg, (mid - 0.8, high - 0.1, -4.1), (1.6, 1.6, 0.7), plain(trim, 0.35), (0, 0, 45))]
        if toe:
            out.append(Box(leg, (mid - 0.9, 0.2, -3.6 - toe), (1.8, 1.3, toe + 0.5), plain(trim, 0.35), (-14, 0, 0), (mid, 0.2, -3.5)))
    return out


def bracers(metal, trim, low=12.9, tall=5, fin=0.0):
    out = []
    for arm, x, s in ARMS:
        edge = x if s < 0 else x + 4
        out += [Box(arm, (x - 0.5, low, -2.5), (5, tall, 5), metal), Box(arm, (x - 0.7, low + tall - 0.9, -2.7), (5.4, 1.1, 5.4), plain(trim, 0.35)), Box(arm, (x - 0.7, low - 0.2, -2.7), (5.4, 1, 5.4), plain(trim, 0.35))]
        if fin:
            out.append(Box(arm, (edge - 0.45, low + 1.2, -1.3), (0.9, tall + fin, 2.6), edged(plain(trim, 0.35), tone(trim, 2), 0.7, ("top",)), (0, 0, -s * 14), (edge, low + 1.2, 0)))
    return out


def breast(metal, trim, below, rows=3, bulge=0.0):
    """Two great plates on the chest, one in the back, and bands on the belly."""
    out = []
    for s in (-1, 1):
        out += [Box("body", (-4.8 if s < 0 else 0.1, 18.6, -3.5 - bulge), (4.7, 5.4, 1.6 + bulge), edged(metal, trim, 0.9, ("bottom", "start" if s > 0 else "end")), (3, -s * 9, 0), (0, 21, -3)),
                Box("body", (s * 4.9 - 0.35, 12.4, -2.6), (0.7, 10, 5.2), below), Box("body", (s * 3.3 - 1.1, 23.5, -3.3), (2.2, 1, 6.6), plain(trim, 0.35))]
    out.append(Box("body", (-4.9, 17.6, 2.2), (9.8, 6.4, 1.2), edged(metal, trim, 0.9, ("bottom", "top")), (-3, 0, 0)))
    step = 5.4 / rows
    for i in range(rows):
        y, more = 18.4 - (i + 1) * step, 0.14 * i
        out += [Box("body", (-4.7 - more, y, -3 - more), (9.4 + 2 * more, step + 0.4, 0.9), edged(below, trim if i == rows - 1 else tone(trim, -3), 0.7)), Box("body", (-4.7 - more, y, 2.1 + more), (9.4 + 2 * more, step + 0.4, 0.9), edged(below, trim if i == rows - 1 else tone(trim, -3), 0.7))]
    return out


def belt(colour, trim, buckle):
    return [Box("body", (-5.25, 11.4, -3.6), (10.5, 2.3, 7.2), edged(plain(colour, 0.3), trim, 0.7, ("top", "bottom")))] + buckle


def hanging(paint, trim, count, long, spread=8, lean=10, front=True, sides=True):
    """Plates that hang from the belt, each row wider: count rows, long pixels in all; on the thighs, the hips and behind."""
    out, step = [], long / count
    for i in range(count):
        g, y = 0.16 * i, 12 - (i + 1) * step
        hem = lambda p: edged(p, trim if i == count - 1 else tone(trim, -3), 0.8)
        for s in (-1, 1):
            if front:
                out.append(Box("body", (s * 3.1 - 1.9 - g, y, -3.9 - g), (3.8 + 2 * g, step + 0.5, 0.9), hem(paint), (lean, 0, s * spread * 0.6), (s * 3.1, 12.4, -3.3)))
            if sides:
                out.append(Box("body", (s * 5.1 - 0.5 - (g if s < 0 else 0), y, -2.7 - g), (1 + g, step + 0.5, 5.4 + 2 * g), hem(paint), (0, 0, s * (spread + 3)), (s * 4.9, 12.4, 0)))
            out.append(Box("body", (s * 2.6 - 2.5 - g, y, 3 + g), (5 + 2 * g, step + 0.5, 0.9), hem(paint), (-lean - 2, 0, s * spread * 0.5), (s * 2.6, 12.4, 3.2)))
    return out


def skirt(colour, trim, long, fade=None):
    """The cloth that shows between and under the plates."""
    out = []
    for z, lean, k in ((-3, 6, 1), (2.5, -9, 3)):
        for s in (-1, 1):
            out.append(Box("body", (-4.9 if s < 0 else 0.1, 12.6 - long, z), (4.8, long, 0.5), edged(cloth(colour, 0.8, k + s, fade=fade), trim, 0.9, ("bottom",)), (lean, 0, s * 4), (s * 3, 12.6, z)))
    return out


def shoulders(paint, trim, rows, wide=5.4, drop=2, lift=8, deep=3):
    """Plates that lie on each other down the arm, lifted outwards."""
    out = []
    for arm, x, s in ARMS:
        m = x + 2
        for i in range(rows):
            w, d = wide + 0.35 * i, deep + 0.15 * i
            low = m + 2.1 - w if s < 0 else m - 2.1
            out.append(Box(arm, (low, 22.5 - i * drop, -d), (w, drop + 0.5, 2 * d), edged(paint, trim if i == rows - 1 else tone(trim, -2.4), 0.8), (0, 0, -s * (lift - 3 * i)), (m - s * 1.5, 24, 0)))
    return out


def helmet(metal, trim, tall=2, brim=0.0):
    out = [Box("head", (-4.8, 29.5, -4.9), (9.6, 2.7, 9.8), metal), Box("head", (-3.8, 32.1, -3.9), (7.6, tall, 7.8), metal), Box("head", (-5.05 - brim, 29, -5.15 - brim), (10.1 + 2 * brim, 1, 10.3 + 2 * brim), plain(trim, 0.35))]
    return out


def nape(paint, trim, rows=3):
    out = []
    for i in range(rows):
        g, y = 0.3 * i, 27.5 - i * 1.7
        hem = edged(paint, trim if i == rows - 1 else tone(trim, -3), 0.8)
        out += [Box("head", (-5 - g, y, 3.5 + g), (10 + 2 * g, 2.1, 1), hem)] + [Box("head", (s * (5 + g) - 0.45, y, -0.6), (0.9, 2.1, 4.8 + g), hem) for s in (-1, 1)]
    return worn("head", out)


def cheeks(metal, trim, long=5):
    return [Box("head", (s * 4.75 - 0.45, 29.2 - long, -4.2), (0.9, long, 3.4), edged(metal, trim, 0.8, ("bottom", "end" if s < 0 else "start")), (0, 0, s * 4)) for s in (-1, 1)]


def lion(part, at, k, turn, coat, mane, tooth, gem):
    """The head of a guardian lion, cast in metal: curls around a square muzzle."""
    fur, lock, dark = plain(coat, 0.3), plain(mane, 0.4), plain(tone(coat, -5), 0.2)
    parts = [((-2.3, -1.8, -1.6), (4.6, 4, 3.6), fur), ((-1.7, -1.2, -3.2), (3.4, 1.7, 1.8), fur), ((-0.9, 0.2, -3.5), (1.8, 0.9, 0.8), dark), ((-1.5, -2.3, -2.7), (3, 1.2, 1.4), dark), ((-1.7, -3.1, -3), (3.4, 0.9, 2), fur),
             ((-1.4, -2, -3.3), (0.6, 1, 0.5), plain(tooth, 0.1)), ((0.8, -2, -3.3), (0.6, 1, 0.5), plain(tooth, 0.1)), ((-2.1, 0.9, -2.2), (1.7, 0.8, 0.9), lock), ((0.4, 0.9, -2.2), (1.7, 0.8, 0.9), lock),
             ((-0.5, 1.9, -2.1), (1, 1, 0.8), plain(gem, 0.1))]
    parts += [((math.sin(a) * 2.9 - 0.9, math.cos(a) * 2.7 - 0.9, -0.9 + 0.5 * (i % 2)), (1.8, 1.8, 1.9), lock) for i, a in enumerate(math.radians(t) for t in range(0, 360, 40))]
    return [Box(part, tuple(a + c * k for a, c in zip(at, low)), tuple(c * k for c in size), paint, turn, at) for low, size, paint in parts]


def gem(part, at, size, colour, rim):
    x, y, z = at
    return [Box(part, (x - size * 0.75, y - size * 0.75, z), (size * 1.5, size * 1.5, 0.7), plain(rim, 0.35), (0, 0, 45)), Box(part, (x - size / 2, y - size / 2, z - 0.35), (size, size, 0.7), plain(colour, 0.15), (0, 0, 45), glow=True)]


# ---- the five ranks ----------------------------------------------------------------------------------------------

def earthly():
    """A soldier of the borders: laced iron on hide, a wide iron hat, a rolled blanket in the back."""
    lace, iron = laced(IRON, STRAW), plain(IRON, 0.5)
    out = body(cloth(MOSS, 0.4)) + hair(HAIR) + tunic(9, MOSS, HIDE, 6) + greaves(tone(MOSS, -1.5), plain(HIDE, 0.4), tone(HIDE, 1.6), 6, False)
    for i in range(4):
        y, g = 20.9 - 2.5 * i, 0.12 * (i % 2)
        out += [Box("body", (-4.7 - g, y, z), (9.4 + 2 * g, 2.9, 0.9), edged(lace, HIDE, 0.8)) for z in (-3.1 - g, 2.2 + g)]
    out += [Box("body", (s * 4.85 - 0.3, 13, -2.5), (0.6, 7, 5), plain(HIDE, 0.3)) for s in (-1, 1)] + [Box("body", (s * 3.3 - 0.9, 22.4, -3.4), (1.8, 2, 6.8), plain(HIDE, 0.35)) for s in (-1, 1)]
    out += belt(HIDE, tone(HIDE, 2), [Box("body", (-1.3, 11.3, -4.1), (2.6, 2.5, 0.7), plain(BRASS, 0.4)), Box("body", (3, 9, -4.3), (2.2, 2.9, 1.2), plain(tone(HIDE, 1), 0.4))])
    out += hanging(lace, HIDE, 2, 5.4, 6, 8)
    out += shoulders(lace, HIDE, 2, 5, 2.4, 4, 2.7) + bracers(plain(HIDE, 0.4), tone(HIDE, 1.8), 13.2, 4.4)
    out += worn("chest", [Box("body", (-5.6, 20.4, 3.6), (11.2, 2.8, 2.8), cloth(STRAW, 0.8, 2)), Box("body", (-3.4, 20.2, 3.4), (0.9, 3.2, 3.2), plain(HIDE, 0.3)), Box("body", (2.5, 20.2, 3.4), (0.9, 3.2, 3.2), plain(HIDE, 0.3))])
    out += [Box("head", (-6.8, 29.3, -6.8), (13.6, 0.9, 13.6), iron), Box("head", (-4.9, 30, -4.9), (9.8, 2.3, 9.8), iron), Box("head", (-3.6, 32.2, -3.6), (7.2, 1.5, 7.2), iron), Box("head", (-1.9, 33.6, -1.9), (3.8, 1.2, 3.8), plain(tone(IRON, 1.5), 0.4)),
            bar("head", (0, 34.6, 0), (0, 36.6, 0), 0.8, plain(BRASS, 0.3)), Box("head", (-4.9, 24, -1.4), (0.5, 5.6, 1), plain(HIDE, 0.2)), Box("head", (4.4, 24, -1.4), (0.5, 5.6, 1), plain(HIDE, 0.2))]
    return out + nape(lace, HIDE, 2)


def heavenly():
    """An officer of the guard: mountain scales of blue steel, wings on the helmet, half a cape."""
    scale, steel = mountains(STEEL), plain(STEEL, 0.35)
    out = body(cloth(NIGHT, 0.4)) + hair(HAIR) + tunic(9, NIGHT, ICE, 5) + greaves(NIGHT, steel, ICE, 6.6)
    out += breast(steel, ICE, scale, 3) + skirt(NIGHT, ICE, 10.4) + hanging(scale, ICE, 3, 7.2, 8, 9)
    out += belt(NIGHT, BRASS, [Box("body", (-1.9, 11, -4.3), (3.8, 3.1, 0.9), plain(BRASS, 0.4))] + gem("body", (0, 12.5, -4.7), 1.3, rgb("#5AD8FF"), ICE))
    out += shoulders(scale, ICE, 3, 5.6, 2, 12, 3.1) + bracers(steel, ICE, 12.9, 5)
    for arm, x, s in ARMS:
        out += [Box(arm, (x - 0.9 if s < 0 else x - 0.1, 24.2, -2.6), (5, 1.1, 5.2), edged(steel, ICE, 0.7), (0, 0, -s * 16), (x + 2, 24, 0)), Box(arm, (x - 0.35, 17, -2.35), (4.7, 5, 4.7), cloth(NIGHT, 0.6, 3))]
    out += cape(NIGHT, ICE, STEEL, tone(NIGHT, 2), 11.5, 17, 4.1, -10)
    out += helmet(steel, ICE) + nape(scale, ICE, 3) + cheeks(steel, ICE) + [Box("head", (-0.9, 29.6, -5.6), (1.8, 4.6, 0.8), plain(BRASS, 0.4), (10, 0, 0), (0, 29.6, -5.2)), Box("head", (-0.7, 33.8, -3.2), (1.4, 1.5, 6.8), plain(ICE, 0.3))]
    out += gem("head", (0, 31, -6.1), 1, rgb("#5AD8FF"), ICE)
    # three feathers of steel on each side
    for s in (-1, 1):
        for i, (tall, lean) in enumerate(((6.6, 16), (5.4, 34), (4, 54))):
            out.append(Box("head", (s * 5 - 0.4, 30, -2.2 + 1.5 * i), (0.8, tall, 1.9), edged(steel, ICE, 0.8, ("top", "start")), (-24 - 8 * i, 0, -s * lean), (s * 5, 30, -1 + i)))
    return out + worn("head", tail("head", [(0, 34.6, 3), (0, 35, 6), (0, 32, 7.8), (0, 27, 8.2), (0, 22, 7.4)], 2.2, ICE))


def divine():
    """The marshal of heaven: gold on ivory, guardian lions on the shoulders, a great fan of gold over the brow."""
    gold, deep = plain(GOLD, 0.4), mountains(GOLD)
    light = tone(GOLD, 2.5)
    out = body(cloth(IVORY, 0.4)) + hair(HAIR) + tunic(9, IVORY, GOLD, 5) + greaves(IVORY, gold, light, 7, True, 1)
    out += breast(edged(gold, light, 0.8, ("top",)), IVORY, deep, 3, 0.5) + skirt(TEAL, GOLD, 11.6, tone(TEAL, -2)) + hanging(deep, IVORY, 4, 8.6, 11, 11)
    out += [Box("body", (-1.7, 1.8, -4.9), (3.4, 10.6, 0.6), edged(cloth(TEAL, 0.5, 2), GOLD, 0.9, ("bottom", "start", "end")), (6, 0, 0), (0, 12.4, -4.2))]
    out += lion("body", (0, 12.7, -4.6), 0.72, (0, 0, 0), GOLD, BRONZE, IVORY, rgb("#3FE0C0")) + belt(TEAL, GOLD, [])
    out += gem("body", (0, 21, -5.2), 1.7, rgb("#3FE0C0"), IVORY)
    out += shoulders(deep, IVORY, 4, 6.2, 1.9, 16, 3.4) + bracers(gold, IVORY, 12.8, 5.2, 2.4)
    for arm, x, s in ARMS:
        out += lion(arm, (x + 2 + s * 2, 25, -0.4), 1.12, (8, -s * 40, -s * 10), GOLD, BRONZE, IVORY, rgb("#3FE0C0")) + [Box(arm, (x - 0.35, 17, -2.35), (4.7, 5, 4.7), cloth(IVORY, 0.6, 3))]
    out += cape(TEAL, GOLD, IVORY, tone(TEAL, -2.5), 16, 23, 4.6, -13)
    out += [Box("body", (-4.6, 23.8, 2.2), (9.2, 3.4, 0.8), edged(gold, light, 0.8, ("top",)), (-18, 0, 0), (0, 24, 2.6))]
    out += helmet(gold, IVORY, 2.2) + nape(deep, IVORY, 3) + cheeks(gold, IVORY, 5.4)
    for i, t in enumerate((-60, -40, -20, 0, 20, 40, 60)):
        tall = 8.4 - abs(t) * 0.05
        out += [Box("head", (-0.9, 30.4, -5.5 - 0.06 * (i % 2)), (1.8, tall, 0.7), edged(gold, light, 0.8, ("top",)), (6, 0, -t), (0, 30.4, -5.2)), Box("head", (-0.4, 30.4 + tall - 2.6, -5.75), (0.8, 1.5, 0.5), plain(TEAL, 0.2), (6, 0, -t), (0, 30.4, -5.2))]
    out += gem("head", (0, 31.2, -6.5), 1.5, rgb("#3FE0C0"), IVORY)
    plume = [(0, 34, 1), (0, 37.4, 2.6), (0, 38.4, 5.4), (0, 36.4, 8), (0, 32, 9.2), (0, 27, 9)]
    return out + [bar("head", a, b, t, cloth(tone(TEAL, 0.8 * (i % 2)), 1, i)) for i, (a, b, t) in enumerate(zip(plume, plume[1:], (1.6, 2.4, 2.8, 2.6, 2)))]


def antler(s, colour):
    """A branch that forks twice, swept back."""
    points = [(2.4, 32.6, -3), (4.4, 35.4, -1.6), (5.4, 38.6, 0.4), (5, 41.6, 3)]
    forks = [((4.4, 35.4, -1.6), (7.2, 37, -2.8)), ((5.4, 38.6, 0.4), (8, 40.6, 0.6))]
    at = lambda p: (s * p[0], p[1], p[2])
    return [bar("head", at(a), at(b), 1.3 - 0.25 * i, plain(tone(colour, 0.5 * i), 0.3)) for i, (a, b) in enumerate(zip(points, points[1:]))] + [bar("head", at(a), at(b), 0.75, plain(tone(colour, 1), 0.3)) for a, b in forks]


def immortal():
    """A general who left the world: thin pearl plates and lit jade, the antlers of a dragon, blades of jade that hover behind."""
    pearl, jade = plain(PEARL, 0.25), plain(JADE, 0.3)
    scale = mountains(mix(PEARL, MIST, 0.5))
    out = body(cloth(LILAC, 0.4)) + hair(PEARL) + tunic(9, LILAC, PEARL, 4) + greaves(LILAC, pearl, JADE, 7.4, True, 1.4)
    out += breast(pearl, JADE, scale, 3, 0.3) + skirt(LILAC, JADE, 12, MIST)
    # long pointed tails of plates instead of a square skirt
    for s in (-1, 1):
        for i, (x, z, long, turn) in enumerate(((2.8, -3.9, 9.6, (11, 0, 9)), (5.2, -1.4, 11, (3, 70, 13)), (3.6, 3.3, 12, (-16, 0, 8)))):
            for k in range(3):
                w = 4 - 1.1 * k
                out.append(Box("body", (s * x - w / 2, 12.2 - long * (k + 1) / 3, z - 0.15 * k), (w, long / 3 + 0.6, 0.7), edged(pearl, JADE, 0.7, ("bottom", "start", "end")), (turn[0], turn[1] * s, turn[2] * s), (s * x, 12.4, z)))
    out += belt(LILAC, JADE, gem("body", (0, 12.6, -4.3), 2, JADE, PEARL)) + gem("body", (0, 20.6, -5), 1.6, JADE, PEARL)
    out += [bar("body", (s * 0.9, 20.2, -4.7), (s * 3.9, 23.4, -4.4), 0.6, plain(JADE, 0.1), glow=True) for s in (-1, 1)]
    out += bracers(pearl, JADE, 12.8, 5.2, 3.4)
    for arm, x, s in ARMS:
        m = x + 2
        out.append(Box(arm, (x - 0.35, 17, -2.35), (4.7, 5.6, 4.7), cloth(LILAC, 0.6, 3)))
        # wings of thin plates, each longer than the one under it
        for i, (long, lean) in enumerate(((5.6, 96), (7, 76), (8.2, 56))):
            b = (m - s * 0.8, 21.4 + i * 1.1)
            out += [Box(arm, (b[0] - 0.5, b[1], -3.2 + 0.25 * i), (1, long, 6.4 - 0.5 * i), edged(pearl, JADE, 0.8, ("top",)), (0, 0, -s * lean), (*b, 0))]
        out += gem(arm, (m, 23.3, -3.7), 1.1, JADE, PEARL)
    for s in (-1, 1):
        out.append(Box("body", (s * 3 - 1.5, 1.5, 4), (3, 22, 0.4), edged(cloth(MIST, 0.9, 2 + s, fade=LILAC), JADE, 0.8), (-17, 0, s * 9), (s * 3, 23.4, 4)))
    # the blades
    for i, t in enumerate((-75, -45, -15, 15, 45, 75)):
        a, far = math.radians(t), 13.5
        x, y = math.sin(a) * far, 19 + math.cos(a) * far
        blade = [Box("body", (x - 1, y - 3.4, 8), (2, 5.6, 0.7), edged(pearl, JADE, 0.6, ("start", "end")), (0, 0, -t), (x, y, 8)), Box("body", (x - 0.6, y + 2.2, 8.05), (1.2, 2, 0.6), jade, (0, 0, -t), (x, y, 8)), Box("body", (x - 0.35, y - 2.4, 7.8), (0.7, 3.6, 1.1), plain(JADE, 0.1), (0, 0, -t), (x, y, 8), True)]
        out += worn("chest", floating(Floating((x, y, 8), (-x * 0.35, -(y - 19) * 0.3, -1), 0, 4, i / 6, 0.7, 3, i / 6), blade))
    out += helmet(pearl, JADE, 1.4) + cheeks(pearl, JADE, 4.6) + nape(scale, JADE, 2) + antler(-1, JADE) + antler(1, JADE)
    for x, tall, lean in ((-2.6, 3, 16), (0, 5, 0), (2.6, 3, -16)):
        out.append(Box("head", (x - 0.8, 29.8, -5.7), (1.6, tall, 0.7), edged(pearl, JADE, 0.7, ("top",)), (8, 0, lean), (x, 29.8, -5.4)))
    return out + gem("head", (0, 31, -6.3), 1.1, JADE, PEARL) + tail("head", [(0, 30, 4.6), (0, 26, 6), (0, 19, 6.6), (0.3, 12, 6)], 3, PEARL)


OUTFITS = {"earthly": earthly, "heavenly": heavenly, "divine": divine, "immortal": immortal, "night": emperor, "dawn": seraph}
