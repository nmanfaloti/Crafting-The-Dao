"""The robe of the immortals, that belongs to no sect: one robe of white, gold and blue that grows with the rank. No cape, a small crown over long black hair, the face free."""
import math

from beast import chain, gemmed
from first_age import falling
from people import body
from tailor import Box, bar, by_side, edged, grain, mix, plain, rgb, tone, worn
from yang import ARMS, LEGS

WHITE, PEARL, MIST, PALE = (rgb(c) for c in ("#F7F4EC", "#DEE3EC", "#BACFEA", "#86C5F5"))
AZURE, DEEP, GOLD, LIGHT, WOOD = (rgb(c) for c in ("#3B74C4", "#1C3468", "#DDAE48", "#F8DE93", "#7A5A3C"))

HAIR = rgb("#2E2833")

# a lotus, sewn once in the middle of each panel
LOTUS = ("..g..", "g.g.g", ".ggg.")
# nine pixels by nine, in the middle of the back
ROUND = ("..ggggg..", ".g.....g.", "g...g...g", "g..gbg..g", "g.gbbbg.g", "g..gbg..g", "g...g...g", ".g.....g.", "..ggggg..")


# ---- paints ------------------------------------------------------------------------------------------------------

def brocade(ground, thread, trim, side_edges=()):
    """Cloth with a border and a lotus of gold in the middle."""
    def paint(u, v, w, h, side):
        y = int(h - v)
        if side in ("top", "bottom"):
            return ground(u, v, w, h, side)
        if y < 1 or ("start" in side_edges and u < 1) or ("end" in side_edges and u > w - 1):
            return trim
        row, column = len(LOTUS) - 1 - (y - 2), int(u - w / 2 + 2.5)
        if 0 <= row < len(LOTUS) and 0 <= column < 5 and u > w / 2 - 2.5 and LOTUS[row][column] == "g":
            return thread
        return ground(u, v, w, h, side)
    return paint


def medallion(ground, thread, gem):
    """A round of gold on the back, a flower with a sapphire heart in it."""
    def paint(u, v, w, h, side):
        seen = ROUND[min(8, int(v))][min(8, int(u))]
        return thread if seen == "g" else gem if seen == "b" else ground(u, v, w, h, side)
    return paint


# ---- pieces ------------------------------------------------------------------------------------------------------

def soft(colour, seed=0):
    """Strands of nearly the same colour, a little lighter at the root."""
    def paint(u, v, w, h, side):
        return tone(colour, (grain(u, 0, seed) - 0.5) * 1.1 + (0.5 if side == "top" else 0))
    return paint


def strand(part, points, widths, thick=0.7, seed=0, colour=HAIR):
    """A flat lock along a line, one width for each of its stretches. It runs down, in front of the eyes of who looks."""
    out = []
    for i, (a, b) in enumerate(zip(points, points[1:])):
        d = tuple(q - p for p, q in zip(a, b))
        long, w = math.sqrt(sum(c * c for c in d)) + 0.25, widths[i]
        side = math.degrees(math.atan2(d[0], -d[1]))
        lean = -math.degrees(math.atan2(d[2], math.hypot(d[0], d[1])))
        mid = tuple((p + q) / 2 for p, q in zip(a, b))
        out.append(Box(part, (mid[0] - w / 2, mid[1] - long / 2, mid[2] - thick / 2 + 0.02 * i), (w, long, thick), soft(colour, seed + i), (lean, 0, side), mid))
    return out


def cap(nape=23.8, brow=30.9):
    """Close to the head, the face wide open."""
    s = soft(HAIR, 1)
    out = [Box("head", (-4.55, brow, -4.55), (9.1, 32.6 - brow, 9.1), s), Box("head", (-4.55, nape, 0.2), (9.1, brow - nape, 4.35), s), Box("head", (-1.35, 32.4, 0.25), (2.7, 1.6, 2.7), soft(tone(HAIR, 0.6), 2))]
    return out + [Box("head", (x, 26.4, -2.4), (0.55, brow - 26.4, 2.8), s) for x in (-4.55, 4.0)]


def brow():
    """Parted in the middle, in thin locks that go to the temples."""
    out = []
    for s in (-1, 1):
        out += strand("head", [(s * 0.3, 32.2, -4.75), (s * 2.2, 31, -4.85), (s * 3.9, 29.2, -4.8)], (1.3, 1.1), 0.5, 3 + s) + strand("head", [(s * 1.8, 32.3, -4.7), (s * 3.7, 30.9, -4.75), (s * 4.6, 28.8, -4.4)], (1.3, 1), 0.5, 6 + s)
    return out


def cheek(low, wide=0.7):
    """One thin lock by each cheek, that gets thinner."""
    out = []
    for s in (-1, 1):
        out += strand("head", [(s * 4.35, 30.4, -4.5), (s * 4.75, 27, -4.6), (s * 4.5, 24, -4.9), (s * 4.0, low, -5)], (wide, wide * 0.85, wide * 0.55), 0.6, 9 + s)
    return out


def long_hair(lift=0.0):
    """Gathered at the nape in a ring of gold, one narrow tail down the back. @param lift how far its end stands out, to lie over a train"""
    ring = Box("body", (-1.5, 20.6, 3.7), (3, 1.3, 2), plain(GOLD, 0.06))
    out = cap() + brow() + cheek(22.5) + [ring]
    out += strand("body", [(0, 25, 3.7), (0, 21.6, 4.5)], (5.6,), 1, 60)
    for i, (x, low, w) in enumerate(((-0.8, 10.5, 1.5), (0.8, 11.6, 1.5), (0, 9, 1.7))):
        out += strand("body", [(x * 0.6, 21, 4.6 + 0.2 * (i == 2)), (x * 1.3, 16, 5.1 + 0.2 * (i == 2)), (x, 13, 5.3 + lift * 0.35), (x * 0.3, low, 5.4 + lift)], (w, w * 1.1, w * 0.6), 1, 62 + i)
    for box in out:
        if box is not ring:
            box.hair = HAIR
    return worn("head", out)


def under(sash, trim, collars, belt=3.6, lift=0.0):
    """The white robe worn under: collars crossed on the chest, a high sash, cloth shoes."""
    out = body(plain(WHITE, 0.05)) + long_hair(lift) + [Box("body", (-4.3, 12, -2.4), (8.6, 12.2, 4.8), plain(WHITE, 0.06))]
    for i, colour in enumerate(collars):
        out += [bar("body", (s * (3.6 - 0.75 * i), 24.2, -2.5 - 0.14 * i - 0.05 * (s > 0)), (-s * 1.7, 15, -2.5 - 0.14 * i - 0.05 * (s > 0)), 1.5 - 0.15 * i, plain(colour, 0.06)) for s in (-1, 1)]
    out += worn("legs", [Box("body", (-4.85, 12, -3.3), (9.7, belt, 6.6), edged(plain(sash, 0.08), trim, 0.8, ("top", "bottom")))])
    for leg, x, s in LEGS:
        x = x - 0.25 if s < 0 else x + 0.05
        out += [Box(leg, (x, 1.3, -2.2), (4.2, 10.7, 4.4), plain(WHITE, 0.05)), Box(leg, (x - 0.05, 0, -3.1), (4.3, 1.4, 5.4), plain(PEARL, 0.05)), Box(leg, (x + 0.7, 1, -3.6), (2.8, 1.3, 1.1), plain(sash, 0.06))]
    return out


def skirts(paint, long, flare, off=0, lean=7, back=0, front=True):
    """Panels from the waist. back: how much farther they trail behind."""
    out = []
    for s in (-1, 1):
        panels = [(5 + off * 0.6, -2.6, 0.7, 5.2, 0, 1.2, 0), (2.6, 2.5 + off, 5.4, 0.7, -lean - 2.2 * back, 0.5, back)]
        if front:
            panels.append((2.6, -3.2 - off, 4.6, 0.7, lean, 0.7, 0))
        for x, z, w, d, tip, k, more in panels:
            out.append(Box("body", (s * x - w / 2, 12.8 - long - more, z), (w, long + more, d), paint, (tip, 0, s * flare * k), (s * x, 12.8, z)))
    return out


def lapels(paint, trim, long, out_by=3.5):
    """The open front of the outer robe: two bands, from the neck down to its hem, that leave the middle free."""
    out = []
    for s in (-1, 1):
        edge = "start" if s > 0 else "end"
        out += [Box("body", (s * 3.5 - 1.35, 15.2, -3), (2.7, 9.1, 0.9), edged(paint, trim, 0.8, (edge,)), (0, 0, -s * 4), (s * 3.5, 24, -3)),
                Box("body", (s * out_by - 1.7, 12.8 - long, -4), (3.4, long, 0.7), edged(paint, trim, 0.9, (edge, "bottom")), (8, 0, s * 9), (s * out_by, 12.8, -3.6))]
    return out


def sleeves(upper, cuff, lining, trim=None):
    """Straight along the arm, with a cuff hardly wider than it."""
    out = []
    for arm, x, s in ARMS:
        m = x + 2
        out += [Box(arm, (m - 2.25, 12.6, -2.25), (4.5, 11.5, 4.5), upper), Box(arm, (m - 2.45, 12.5, -2.45), (4.9, 5, 4.9), cuff), Box(arm, (m - 2.3, 12, -2.3), (4.6, 0.6, 4.6), plain(lining, 0.05))]
        if trim:
            out.append(Box(arm, (m - 2.55, 17.1, -2.55), (5.1, 0.8, 5.1), plain(trim, 0.06)))
    return out


def small_crown(metal, gem, wide, high, pin, ribbon, long):
    """A little crown that holds the knot of hair, a thin pin through it, two narrow ribbons down the nape."""
    gold = plain(metal, 0.06)
    out = [Box("head", (-wide / 2, 32.1, 0.1), (wide, high, 3), edged(gold, tone(metal, 1.6), 0.5, ("top",))), bar("head", (-pin, 33.1, 1.7), (pin, 33.5, 1.7), 0.42, gold)]
    out += [Box("head", (s * pin - 0.4, 33.3 + 0.2 * s - 0.4, 1.3), (0.8, 0.8, 0.8), plain(gem, 0.03), (0, 0, 45)) for s in (-1, 1)]
    for s in (-1, 1):
        out += [Box("head", (s * 1 - 0.5, 32.7, 2.9), (1, 0.4, 2.7), plain(ribbon, 0.05)), Box("head", (s * 1 - 0.5, 32.9 - long, 5.4), (1, long, 0.3), falling(ribbon, mix(ribbon, AZURE, 0.6), 1, 0, 0.5), (-5, 0, s * 4), (s * 1, 32.9, 5.5))]
    return out


def pendant(s, metal, gem, tip, long=4, x=3.2, low=9.8):
    """A sapphire on a cord at the sash, and its tassel."""
    x *= s
    return worn("legs", [bar("body", (x, 12.6, -4.3), (x, low + 0.8, -5), 0.35, plain(metal, 0.06))] + gemmed("body", x, low, -5.5, 1.6, metal, gem) + [Box("body", (x - 0.45, low - 0.9 - long, -5.4), (0.9, long, 0.7), falling(tip, tone(tip, 2)))])


def bow(paint, trim, long, size=1.0):
    """The sash, tied behind: two loops and two long ends."""
    out = [Box("body", (-0.9, 12.8, 3.4), (1.8, 2.2, 1.3), plain(trim, 0.06))]
    for s in (-1, 1):
        out += [Box("body", (s * 2.3 * size - 1.9 * size, 12.9, 3.3), (3.8 * size, 2.4 * size, 0.8), edged(paint, trim, 0.5, ("top", "bottom")), (0, -s * 14, s * 16)),
                Box("body", (s * 1.2 - 0.9, 13 - long, 4.3), (1.8, long, 0.5), edged(paint, trim, 0.8, ("bottom",)), (-14, 0, s * 6), (s * 1.2, 13, 4.3))]
    return out


def collar(paint, trim):
    """Petals of brocade that lie around the neck, over the shoulders, no wider than them."""
    out = []
    for arm, x, s in ARMS:
        m = x + 2
        out += [Box(arm, (m - 2.6, 20.8, -2.6), (5.2, 3.5, 5.2), edged(paint, trim, 0.8), (0, 0, s * 3), (m, 24, 0)), Box(arm, (m + s * 2.4 - 0.45, 19.5, -1.3), (0.9, 2.6, 2.6), edged(paint, trim, 0.6, ("bottom", "start", "end")), (45, 0, s * 3))]
    for s in (-1, 1):
        out.append(Box("body", (s * 3 - 1.5, 20.6, -3.35), (3, 3.6, 0.7), edged(paint, trim, 0.7, ("bottom", "start", "end")), (0, 0, s * 10)))
    return out


def stole(top, tip, trim, end):
    """A strip of silk over each shoulder: it falls in front of the arm, and shorter behind."""
    out, paint = [], edged(falling(top, tip, 2), trim, 0.9, ("start", "end", "bottom"))
    for s in (-1, 1):
        out += [Box("body", (s * 4.3 - 1.5, 23.8, -3.9), (3, 0.6, 7.6), plain(top, 0.05)), Box("body", (s * 4.3 - 1.5, 24.2 - end, -4.2), (3, end, 0.5), paint, (5, 0, s * 4), (s * 4.3, 24.2, -4)),
                Box("body", (s * 4.9 - 1.5, 24.2 - end * 0.8, 3.5), (3, end * 0.8, 0.5), paint, (-16, 0, s * 9), (s * 4.9, 24.2, 3.6))]
    return out


def train(paint, long, lean, wide, width, z=3.4):
    """Three panels that trail on the ground behind, the middle one the longest."""
    return [Box("body", (x - width / 2, 12.8 - long + less, z + up), (width, long - less, 0.7), paint, (-lean, 0, turn), (x * 0.5, 12.8, z + up)) for x, less, turn, up in ((-wide, 0.9, -13, 0), (wide, 0.9, 13, 0), (0, 0, 0, 0.5))]


def petals(root, tip, trim, tall, wide, angles=(-64, -34, 34, 64)):
    """A collar that stands behind the neck like an open lotus, parted for the hair."""
    out = []
    for i, a in enumerate(angles):
        long = tall * (1 - 0.18 * abs(a) / max(angles))
        x, lean = math.sin(math.radians(a)), (20, 0, -a * 0.8)
        base = (x * 4.6, 22.6, 4.3 - 0.9 * abs(x) + 0.05 * i)
        for w, low, high in ((wide, 0, 0.72), (wide * 0.62, 0.72, 0.9), (wide * 0.28, 0.9, 1)):
            out.append(Box("body", (base[0] - w / 2, base[1] + long * low, base[2] - 0.35), (w, long * (high - low), 0.7), edged(falling(mix(root, tip, high), mix(root, tip, low)), trim, 0.6, ("start", "end") if high < 1 else ("top", "start", "end")), lean, base))
    return out


# ---- the five ranks ----------------------------------------------------------------------------------------------

def earthly():
    """1. The one who enters the way: a white robe, a sash of blue cloth, a pin of wood and a ribbon."""
    hem = edged(falling(WHITE, MIST, 1, 0, 0.45), AZURE, 1)
    out = under(AZURE, MIST, (AZURE, WHITE)) + worn("legs", skirts(hem, 11, 6)) + worn("legs", [Box("body", (-1.5, 3.4, -4.3), (3, 9.2, 0.5), edged(falling(WHITE, MIST, 2), AZURE, 0.7, ("bottom", "start", "end")), (6, 0, 0), (0, 12.6, -4))])
    out += sleeves(plain(WHITE, 0.06), hem, MIST) + bow(plain(AZURE, 0.08), MIST, 7, 0.8) + pendant(1, WOOD, PALE, AZURE, 3)
    return out + small_crown(WOOD, PALE, 2.9, 1.1, 2.9, AZURE, 7)


def heavenly():
    """2. The disciple of the peak: an outer robe of pale blue, open in front, its borders of gold, a first small crown."""
    silk = falling(mix(WHITE, MIST, 0.45), PALE, 3, 0, 0.35)
    out = under(AZURE, GOLD, (AZURE, GOLD, WHITE)) + worn("legs", skirts(edged(falling(WHITE, MIST, 1), GOLD, 1), 11.6, 5))
    out += skirts(edged(silk, GOLD, 1), 10.2, 9, 0.8, front=False) + lapels(silk, GOLD, 10.2) + [Box("body", (-4.7, 15.2, 1.9), (9.4, 9, 1.1), plain(mix(WHITE, MIST, 0.45), 0.06))]
    out += sleeves(plain(mix(WHITE, MIST, 0.45), 0.06), edged(silk, GOLD, 1), WHITE, GOLD) + bow(plain(AZURE, 0.08), GOLD, 9) + pendant(1, GOLD, PALE, AZURE, 4) + worn("legs", gemmed("body", 0, 13.8, -3.9, 2.2, GOLD, PALE))
    return out + small_crown(GOLD, PALE, 3.1, 1.7, 3.2, WHITE, 9)


def divine():
    """3. The elder: brocade of gold on every hem, petals over the shoulders, a round of gold on the back."""
    silk, thread = falling(WHITE, PALE, 3, 0, 0.3), GOLD
    rich = brocade(silk, thread, GOLD)
    out = under(DEEP, GOLD, (DEEP, GOLD, WHITE), 4) + worn("legs", skirts(edged(falling(mix(AZURE, PALE, 0.4), AZURE, 1), GOLD, 1), 12, 6))
    out += skirts(rich, 10.8, 11, 0.9, front=False, back=0.8) + lapels(silk, GOLD, 10.8) + [Box("body", (-4.5, 15.2, 1.9), (9, 9.1, 1.2), by_side(plain(WHITE, 0.05), back=medallion(plain(WHITE, 0.05), GOLD, AZURE)))]
    out += sleeves(plain(WHITE, 0.05), rich, PALE, GOLD) + collar(plain(AZURE, 0.08), GOLD) + bow(plain(DEEP, 0.08), GOLD, 11) + pendant(1, GOLD, PALE, AZURE, 4.4) + pendant(-1, GOLD, PALE, AZURE, 4.4)
    out += worn("legs", gemmed("body", 0, 14, -4.1, 3, GOLD, PALE)) + chain([(-3.6, 22.4, -3.9), (-1.8, 20.9, -3.9), (0, 20.4, -3.9), (1.8, 20.9, -3.9), (3.6, 22.4, -3.9)], GOLD, 0.4) + gemmed("body", 0, 19.6, -4.1, 1.5, GOLD, PALE)
    out += small_crown(GOLD, PALE, 3.3, 2, 3.6, WHITE, 10)
    return out + [Box("head", (-0.6, 32.9, -0.4), (1.2, 1.2, 0.6), plain(AZURE, 0.03), (0, 0, 45))]


def diadem(gem, drop):
    """A thin chain on the brow, with a drop of sapphire."""
    line = [(-4.55, 30.6, -2), (-4.55, 30.2, -4.6), (-2, 29.9, -4.75), (0, 29.5, -4.8), (2, 29.9, -4.75), (4.55, 30.2, -4.6), (4.55, 30.6, -2)]
    return [bar("head", a, b, 0.4, plain(GOLD, 0.05)) for a, b in zip(line, line[1:])] + [Box("head", (-0.55, 29.9 - drop, -5.2), (1.1, 1.1, 0.7), plain(gem, 0.03), (0, 0, 45))]


def immortal():
    """4. The patriarch: three robes one over the other, a stole of blue silk, a drop on the brow."""
    silk = falling(WHITE, PALE, 3, 0, 0.25)
    rich, deep = brocade(silk, GOLD, GOLD), brocade(falling(AZURE, DEEP, 4), LIGHT, GOLD)
    out = under(DEEP, GOLD, (DEEP, GOLD, WHITE), 4, 1) + worn("legs", skirts(edged(falling(WHITE, MIST, 1), GOLD, 1), 12.3, 4)) + worn("legs", skirts(deep, 11.2, 9, 0.7, front=False) + train(deep, 13.2, 17, 3.6, 5))
    out += skirts(rich, 9, 15, 1.5, 8, front=False, back=1) + lapels(silk, GOLD, 11) + [Box("body", (-4.5, 15.2, 1.9), (9, 9.1, 1.2), by_side(plain(WHITE, 0.05), back=medallion(plain(WHITE, 0.05), GOLD, AZURE)))]
    out += worn("legs", [Box("body", (-1.4, 2, -4.9), (2.8, 10.4, 0.5), edged(falling(DEEP, AZURE, 2), GOLD, 0.7, ("bottom", "start", "end")), (6, 0, 0), (0, 12.4, -4.4))])
    out += sleeves(plain(WHITE, 0.05), rich, PALE, GOLD) + collar(plain(WHITE, 0.05), GOLD) + bow(plain(DEEP, 0.08), GOLD, 12) + stole(PALE, AZURE, GOLD, 17)
    out += worn("legs", gemmed("body", 0, 14, -4.2, 3.4, GOLD, PALE)) + gemmed("body", 0, 19.4, -3.9, 1.9, GOLD, AZURE) + pendant(1, GOLD, PALE, AZURE, 4.4, 2.6) + pendant(-1, GOLD, PALE, AZURE, 4.4, 2.6)
    out += small_crown(GOLD, PALE, 3.4, 2.2, 3.9, PALE, 10) + diadem(PALE, 0.9)
    # two little wings on the crown
    return out + [Box("head", (s * 1.9 - 0.3, 32.6, 0.3), (0.6, 2.6, 2.2), plain(LIGHT, 0.05), (-14, 0, -s * 14)) for s in (-1, 1)] + [Box("head", (-0.6, 32.9, -0.4), (1.2, 1.2, 0.6), plain(AZURE, 0.03), (0, 0, 45))]


def primordial():
    """5. The sovereign of the immortals: a high collar, robes that trail on the ground, gold and sapphire everywhere."""
    silk = falling(WHITE, AZURE, 3, 0, 0.35)
    rich, deep = brocade(silk, GOLD, GOLD), brocade(falling(DEEP, tone(DEEP, -2), 4), GOLD, GOLD)
    white, gold = plain(WHITE, 0.05), plain(GOLD, 0.06)
    out = under(DEEP, GOLD, (DEEP, GOLD, WHITE), 4.4, 3.4) + worn("legs", skirts(edged(falling(WHITE, PALE, 1), GOLD, 1), 12.5, 5)) + worn("legs", skirts(deep, 12, 11, 0.8, 10, front=False) + train(deep, 15.4, 34, 4.6, 6) + train(rich, 12.4, 30, 4, 5.4, 4.4))
    out += skirts(rich, 9.8, 18, 1.7, 11, front=False, back=2) + lapels(silk, GOLD, 11.6, 3.7) + [Box("body", (-4.5, 15.2, 1.9), (9, 9.1, 1.3), by_side(white, back=medallion(white, GOLD, PALE)))]
    out += worn("legs", [Box("body", (-1.9, 1.4, -5), (3.8, 11, 0.5), brocade(falling(DEEP, AZURE, 2), LIGHT, GOLD, ("start", "end")), (6, 0, 0), (0, 12.4, -4.5))])
    out += sleeves(white, rich, PALE, GOLD) + collar(plain(DEEP, 0.08), GOLD) + bow(plain(AZURE, 0.08), GOLD, 13, 1.15) + stole(AZURE, DEEP, GOLD, 20)
    out += petals(AZURE, WHITE, GOLD, 10.5, 5)
    # gold over the shoulders, in leaves, and sapphires at the temples
    for arm, x, s in ARMS:
        m = x + 2
        out += [Box(arm, (m - 1.2 + s * 0.4, 23.9, -2.3 + 1.7 * i), (2.4, 0.7, 1.3), gold, (0, 0, -s * 8)) for i in range(3)] + gemmed(arm, m, 21.8, -3.5, 1.7, GOLD, PALE)
        out += [Box("head", (s * 1.9 - 0.3, 32.6, 0.2), (0.6, 3.4, 2.5), plain(LIGHT, 0.05), (-16, 0, -s * 16)), Box("head", (s * 2.7 - 0.25, 32.4, 0.6), (0.5, 2.4, 2), gold, (-20, 0, -s * 30))]
        out += [bar("head", (s * 4, 33.4, 1.7), (s * 4, 31.4, 1.7), 0.25, gold), Box("head", (s * 4.0 - 0.4, 30.6, 1.3), (0.8, 0.8, 0.8), plain(PALE, 0.03), (0, 0, 45))]
    out += worn("legs", gemmed("body", 0, 14.1, -4.4, 4, GOLD, PALE)) + gemmed("body", 0, 19.2, -4.2, 2.4, GOLD, PALE) + pendant(1, GOLD, PALE, AZURE, 5, 3) + pendant(-1, GOLD, PALE, AZURE, 5, 3)
    out += chain([(-3.8, 22.8, -4), (-2, 20.6, -4.1), (0, 19.8, -4.2), (2, 20.6, -4.1), (3.8, 22.8, -4)], GOLD, 0.45)
    return out + small_crown(GOLD, PALE, 3.5, 2.6, 4, PALE, 9) + diadem(PALE, 1) + [Box("head", (-0.8, 33, -0.5), (1.6, 1.6, 0.7), plain(PALE, 0.03), (0, 0, 45)), Box("head", (-0.4, 34.6, 0.1), (0.8, 2.2, 0.7), plain(LIGHT, 0.05))]


OUTFITS = {"earthly": earthly, "heavenly": heavenly, "divine": divine, "immortal": immortal, "primordial": primordial}
