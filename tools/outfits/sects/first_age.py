"""The two armours of war of the first age: the night before the world, and its first light."""
import math

from people import body
from tailor import Box, Floating, bar, cloth, edged, floating, grain, mix, over, plain, rgb, rotation, product, tone, turned, worn
from yang import ARMS, LEGS

VOID, INDIGO, VIOLET, STAR, SILVER = (rgb(c) for c in ("#0D0C1C", "#25215E", "#7A48C8", "#E6ECFF", "#B9B6DC"))
IVORY, GOLD, AMBER, WARM, UMBER = (rgb(c) for c in ("#F6F0E2", "#DDA032", "#A8651E", "#FFF1B8", "#3A2620"))


# ---- paints: smooth, with light where a plate catches it ---------------------------------------------------------

def falling(top, low, seed=0, stars=0.0, start=0.1):
    """From a colour to another in even steps, lit along its upper edge."""
    def paint(u, v, w, h, side):
        if side == "bottom":
            return tone(low, -2)
        if side == "top":
            return tone(top, 1.6)
        k = max(0, min(1, (v / h - start) / (1 - start)))
        if stars and grain(u, v, seed) > 1 - stars:
            return STAR
        return tone(mix(top, low, round(k * 7) / 7), 1.3 if v < 1 else 0)
    return paint


def galaxy(seed=0):
    """A cloak of night: a river of light runs down it."""
    def paint(u, v, w, h, side):
        x, y = int(u), int(v)
        river = math.exp(-((u - w * 0.5 - math.sin(v * 0.28 + seed) * w * 0.28) / (w * 0.2)) ** 2)
        colour = mix(mix(VOID, INDIGO, v / h), VIOLET, round(river * 5) / 5 * (0.35 + 0.65 * v / h))
        if grain(x, y, seed) > 0.985 - 0.03 * river:
            return STAR
        return mix(colour, STAR, 0.35) if river > 0.9 and grain(x, y, seed + 2) > 0.55 else colour
    return paint


# ---- shapes ------------------------------------------------------------------------------------------------------

def legs(under, metal, trim, light):
    out = []
    for leg, x, s in LEGS:
        low = x - 0.4 if s < 0 else x + 0.05
        mid = low + 2.17
        out += [Box(leg, (low, 0, -2.35), (4.35, 12, 4.7), plain(under, 0.2)), Box(leg, (low + 0.2, 1.2, -3.1), (3.95, 5.6, 1.1), edged(metal, trim, 0.7, ("top",))),
                Box(leg, (low - 0.05, 0, -3.8), (4.45, 1.6, 6.3), edged(metal, trim, 0.6, ("bottom",))), Box(leg, (mid - 0.3, 1.8, -3.35), (0.6, 4, 0.5), plain(light, 0.05), glow=True)]
    return out


def cuirass(metal, dark, trim, light):
    """Narrow at the waist, wide at the shoulders, a V of light between the two plates."""
    out = [Box("body", (-4.5, 12, -2.5), (9, 12.2, 5), plain(dark, 0.2)), Box("body", (-5, 17.4, 2), (10, 6.8, 1.4), edged(metal, trim, 0.7, ("bottom", "top")))]
    for s in (-1, 1):
        out += [Box("body", (-5 if s < 0 else 0.25, 18.2, -4), (4.75, 6, 2.2), edged(metal, trim, 0.7, ("bottom",)), (4, -s * 10, s * 5), (0, 21, -3)),
                Box("body", (s * 4.9 - 0.4, 12.6, -2.7), (0.8, 10, 5.4), metal), bar("body", (s * 4.2, 24, -4.4), (s * 0.2, 17.6, -4.7), 0.7, plain(trim, 0.2)), Box("body", (s * 3.2 - 1.2, 23.6, -3.4), (2.4, 1.1, 6.8), plain(trim, 0.2))]
    for i in range(3):
        k = 4.4 - 0.25 * i
        out += [Box("body", (-k, 16.4 - 1.7 * i, -3.3 + 0.1 * i), (2 * k, 1.9, 1), metal), Box("body", (-k, 16.4 - 1.7 * i, 2.1), (2 * k, 1.9, 1), metal)]
    out += [bar("body", (0, 17.8, -4.1), (0, 13.4, -3.8), 0.6, plain(light, 0.05), glow=True), Box("body", (-1.3, 18.4, -5), (2.6, 2.6, 1), plain(trim, 0.2), (0, 0, 45)), Box("body", (-0.85, 18.85, -5.4), (1.7, 1.7, 0.7), plain(light, 0.05), (0, 0, 45), glow=True)]
    out += [Box("body", (-5.2, 11.5, -3.6), (10.4, 1.9, 7.2), plain(trim, 0.25)), Box("body", (-1.6, 10.9, -4.5), (3.2, 3.2, 1), plain(trim, 0.25), (0, 0, 45)), Box("body", (-0.8, 11.7, -4.9), (1.6, 1.6, 0.6), plain(light, 0.05), (0, 0, 45), glow=True)]
    return out


def coat(paint, trim, long, flare=10):
    """Long panels, slit, that open towards the ground."""
    out = []
    for s in (-1, 1):
        for x, z, w, d, lean, out_ in ((2.9, -3.3, 4, 0.7, 7, 0.7), (5.1, -2.6, 0.7, 5.2, 0, 1.3), (2.7, 2.7, 5, 0.7, -9, 0.5)):
            out.append(Box("body", (s * x - w / 2, 12 - long, z), (w, long, d), edged(paint, trim, 0.8, ("bottom",) + (("start" if s > 0 else "end",) if lean > 0 else ())), (lean, 0, s * flare * out_), (s * x, 12, z)))
    return out


def sleeves(under, metal, trim, light):
    out = []
    for arm, x, s in ARMS:
        m, edge = x + 2, x if s < 0 else x + 4
        out += [Box(arm, (x - 0.3, 15, -2.3), (4.6, 9, 4.6), plain(under, 0.2)), Box(arm, (x - 0.55, 12.4, -2.6), (5.1, 6.2, 5.2), edged(metal, trim, 0.7, ("top", "bottom")))]
        out += [Box(arm, (edge - 0.5, 13.4, -1.5), (1, 8, 3), edged(metal, trim, 0.7, ("top", "start", "end")), (0, 0, -s * 13), (edge, 13.4, 0)), Box(arm, (m - 0.3, 13.4, -2.95), (0.6, 4, 0.5), plain(light, 0.05), glow=True)]
    return out


def curve(centre, r, count, start, end, thick, deep, paint, glow=False):
    """An arc of straight pieces: thick(k) along it, k from 0 to 1; degrees from the top, towards the left of the wearer."""
    out, step = [], (end - start) / count
    for i in range(count):
        k, a = (i + 0.5) / count, start + step * (i + 0.5)
        t, long = thick(k), 2 * math.pi * r * abs(step) / 360 + 0.35
        out.append(Box("body", (centre[0] - long / 2, centre[1] + r - t, centre[2] - deep / 2), (long, t, deep), paint, (0, 0, -a), centre, glow))
    return out


def blade(part, centre, angle, near, long, wide, paint, rim, light, deep=0.7):
    """A blade that points away from a centre, as wide all along, that ends in a point: a rim of metal around a heart of light."""
    m = rotation(0, 0, -angle)
    end = tuple(c + o for c, o in zip(centre, turned(m, (0, near + long, 0))))
    out = [Box(part, (centre[0] - wide / 2, centre[1] + near, centre[2] - deep / 2), (wide, long, deep), paint, m, centre)]
    # a square on its corner: half of it is hidden in the blade
    for size, thick, colour, glow in ((wide / math.sqrt(2), deep, rim, False), (wide * 0.4, deep + 0.3, light, True)):
        out.append(Box(part, (end[0] - size / 2, end[1] - size / 2, end[2] - thick / 2), (size, size, thick), colour, product(m, rotation(0, 0, 45)), end, glow))
    return out


def flame(root, long, wide, lean):
    """A flame behind the head: it leaves backwards, curls up, and ends in a point of light. @param lean to the side, in degrees"""
    colours, out, at, back = (INDIGO, mix(INDIGO, VIOLET, 0.55), VIOLET, tone(VIOLET, 2), tone(VIOLET, 5)), [], root, 46
    for k, (part, size) in enumerate(((0.28, 1), (0.24, 0.84), (0.2, 0.62), (0.16, 0.4), (0.12, 0.2))):
        m = product(rotation(0, 0, -lean), rotation(back, 0, 0))
        w, step = wide * size, long * part
        out.append(Box("head", (at[0] - w * 0.4, at[1] - 0.25, at[2] - w / 2), (w * 0.8, step + 0.5, w), plain(colours[k], 0.25), m, at, k == 4))
        at, back = tuple(c + o for c, o in zip(at, turned(m, (0, step, 0)))), back - 17
    return out


def emperor():
    """1. The emperor of night: black and violet, a great moon behind him, horns like its crescent, dark flames behind the head."""
    trim, star, moon = SILVER, plain(STAR, 0.02), plain(rgb("#F4F2FF"), 0.06)
    plate = falling(tone(VOID, 1), INDIGO, 1)
    out = body(plain(VOID, 0.2)) + legs(VOID, plate, trim, STAR) + cuirass(falling(VOID, INDIGO, 2), VOID, trim, STAR) + sleeves(VOID, falling(VOID, rgb("#3A2C86"), 3), trim, STAR)
    out += coat(falling(VOID, VIOLET, 4, 0.012, 0.25), trim, 11.4)
    # the cloak, in three
    for x, w, long, turn, z in ((-5.6, 7, 21.5, -9, 4.5), (5.6, 7, 21.5, 9, 4.5), (0, 9.4, 23, 0, 4.9)):
        out.append(Box("body", (x - w / 2, 24 - long, z), (w, long, 0.6), edged(galaxy(x), trim, 0.8, ("bottom", "start", "end")), (-13, 0, turn), (x * 0.7, 24, z)))
    out.append(Box("body", (-7, 22.8, 1.8), (14, 2, 3.4), edged(plain(VOID, 0.2), trim, 0.7, ("top", "bottom"))))
    # shoulders: three wings of night, that rise
    for arm, x, s in ARMS:
        m = x + 2
        for i, (long, deep, lift) in enumerate(((7.4, 7.4, -6), (8.4, 5.8, 16), (8.8, 4.2, 38))):
            at = (m - s * 1.6, 21.8 + 1.1 * i, 0)
            low = at[0] if s > 0 else at[0] - long
            ends = ("end",) if s > 0 else ("start",)
            out += [Box(arm, (low, at[1], -deep / 2), (long, 1.9, deep), edged(falling(INDIGO, VOID, i), trim, 0.6, ("bottom",) + ends), (0, 0, s * lift), at), Box(arm, (at[0] + s * (long + 1.3) - 1.5, at[1] + 0.3, -deep / 4), (3, 1.2, deep / 2), plain(trim, 0.2), (0, 0, s * lift), at)]
    # the moon
    c = (0, 25.5, 8.2)
    out += worn("chest", floating(Floating(c, (0, -2, -1.5), 0, 6, 0, 0.5, 2), curve(c, 15.5, 40, 38, 322, lambda k: 0.5 + 4.6 * math.sin(math.pi * k) ** 1.5, 0.9, moon, True) + curve(c, 16.3, 40, 30, 330, lambda k: 0.55, 1.2, plain(trim, 0.2))))
    for i, t in enumerate((-30, -15, 0, 15, 30)):
        r, a = 1.1 + 0.8 * (i == 2) + 0.3 * (i in (1, 3)), math.radians(t)
        x, y = math.sin(a) * 19, 25.5 + math.cos(a) * 19
        out += worn("chest", floating(Floating((x, y, 8), (0, -3, -1), 0, 4, i / 5, 0.9, 5, i / 5), [Box("body", (x - r * 0.5, y - r * 0.5, 7.7), (r, r, 0.7), star, (0, 0, 45), glow=True), bar("body", (x, y - 1.9 * r, 8), (x, y + 1.9 * r, 8), r * 0.32, star, True), bar("body", (x - 1.1 * r, y, 8), (x + 1.1 * r, y, 8), r * 0.3, star, True)]))
    # the helmet: a mask of night with two slits of light, horns in a crescent
    out += [Box("head", (-4.5, 23.7, -4.7), (9, 8.6, 9.2), falling(VOID, INDIGO, 9)), Box("head", (-3.4, 32.2, -3.6), (6.8, 1.3, 7.2), plain(INDIGO, 0.2)), Box("head", (-4.8, 29.6, -5), (9.6, 1, 9.8), plain(trim, 0.2)),
            Box("head", (-0.5, 24, -5.2), (1, 6, 0.7), plain(INDIGO, 0.2)), Box("head", (-1.1, 30.2, -5.7), (2.2, 2.2, 0.9), plain(trim, 0.2), (0, 0, 45)), Box("head", (-0.7, 30.6, -6), (1.4, 1.4, 0.7), star, (0, 0, 45), glow=True)]
    for s in (-1, 1):
        out += [Box("head", (s * 2.3 - 1.4, 26.9, -5), (2.8, 0.9, 0.5), star, (0, 0, s * 14), glow=True), Box("head", (s * 4.7 - 0.5, 23, -5.2), (1, 6.6, 5), edged(plain(VOID, 0.2), trim, 0.7, ("bottom", "end" if s < 0 else "start")), (0, 0, s * 4))]
        for a, b, t in (((3.6, 31), (6.6, 32.4), 1.9), ((6.3, 32.1), (8.2, 35), 1.6), ((8, 34.6), (8.1, 38.4), 1.2), ((8.15, 38), (6.9, 41.2), 0.8)):
            out.append(bar("head", (s * a[0], a[1], -3), (s * b[0], b[1], -3.2), t, plain(tone(trim, 1), 0.2)))
    # a smooth back, and dark flames that rise from it: no stripes
    out.append(Box("head", (-4.7, 24.2, 4), (9.4, 5.5, 0.9), edged(falling(INDIGO, VOID, 20), trim, 0.6, ("bottom",)), (-5, 0, 0), (0, 29.8, 4.4)))
    for x, y, z, long, wide, lean in ((0, 30, 4.4, 11, 3.5, 0), (-2.3, 29.4, 4.5, 9, 3, -9), (2.3, 29.4, 4.5, 9, 3, 9), (-3.8, 28.2, 4.1, 6.6, 2.5, -18), (3.8, 28.2, 4.1, 6.6, 2.5, 18), (-1.3, 28, 5.3, 6.4, 2.4, -4), (1.4, 27.5, 5.4, 5.4, 2.2, 5)):
        out += flame((x, y, z), long, wide, lean)
    return out


def seraph():
    """2. The first light: ivory and gold on dark cloth, six wings of blades behind him, a halo, a mask without a face."""
    light = plain(WARM, 0.02)
    ivory = lambda seed: falling(IVORY, rgb("#D9C9A6"), seed, 0, 0.3)
    out = body(plain(UMBER, 0.2)) + legs(UMBER, ivory(1), GOLD, WARM) + cuirass(ivory(2), UMBER, GOLD, WARM) + sleeves(UMBER, ivory(3), GOLD, WARM) + coat(falling(IVORY, GOLD, 4, 0, 0.5), AMBER, 11.4)
    # between the panels, a long band of gold
    out += [Box("body", (-1.5, 1.4, -4.3), (3, 10, 0.6), edged(falling(GOLD, AMBER, 5), WARM, 0.6, ("start", "end", "bottom")), (7, 0, 0), (0, 11.4, -4))]
    for x, w, long, turn in ((-4.2, 6.4, 20.5, -7), (4.2, 6.4, 20.5, 7)):
        out.append(Box("body", (x - w / 2, 24 - long, 4.5), (w, long, 0.6), edged(falling(IVORY, GOLD, 6, 0, 0.45), AMBER, 0.8, ("bottom", "start", "end")), (-12, 0, turn), (x * 0.7, 24, 4.5)))
    out.append(Box("body", (-6.8, 22.8, 1.8), (13.6, 2, 3.4), edged(ivory(7), GOLD, 0.7, ("top", "bottom"))))
    for arm, x, s in ARMS:
        m = x + 2
        for i, (long, deep, lift) in enumerate(((6.6, 7.2, -16), (7.2, 6.4, -2), (6.8, 5.2, 14))):
            at = (m - s * 1.8, 21.4 + 1.3 * i, 0)
            out.append(Box(arm, (at[0] if s > 0 else at[0] - long, at[1], -deep / 2), (long, 2.3, deep), edged(ivory(i), GOLD, 0.7, ("bottom", "end" if s > 0 else "start")), (0, 0, s * lift), at))
        out += [Box(arm, (m + s * 2 - 1.1, 23.2, -4), (2.2, 2.2, 0.9), plain(GOLD, 0.2), (0, 0, 45)), Box(arm, (m + s * 2 - 0.65, 23.65, -4.4), (1.3, 1.3, 0.7), light, (0, 0, 45), glow=True)]
    # six wings: fans of blades, the highest the longest
    c = (0, 21, 7)
    for s in (-1, 1):
        for w, (mid, long, open_, z) in enumerate(((36, 25, 7, 0), (84, 20, 7, 1.1), (128, 14.5, 7, 2.2))):
            at, fan = (s * 1.5, c[1], c[2] + z), []
            for i in range(4):
                k = (1, 0.86, 0.7, 0.54)[i]
                fan += blade("body", (at[0], at[1], at[2] + 0.18 * i), s * (mid + open_ * (i - 1.5)), 6, long * k, 2.7 - 0.25 * i, edged(falling(WARM, IVORY, i, 0, 0.1), GOLD, 0.55, ("start", "end")), plain(GOLD, 0.2), light)
            a = math.radians(s * mid)
            middle = (at[0] + math.sin(a) * 14, at[1] + math.cos(a) * 14, at[2])
            out += worn("chest", floating(Floating(middle, (-math.sin(a) * 5, -3, -1), s * (12 - 6 * w), 5, w / 6, 0.5, 3, w / 3), fan))
    # the halo
    h = (0, 32.5, 5.6)
    halo = curve(h, 7, 32, 0, 360, lambda k: 0.8, 0.7, light, True) + curve(h, 8.1, 32, 0, 360, lambda k: 0.6, 1, plain(GOLD, 0.2))
    for i in range(8):
        halo.append(Box("head", (h[0] - 0.55, h[1] + 7.9, h[2] - 0.4), (1.1, 2.8 if i % 2 == 0 else 1.7, 0.8), plain(GOLD, 0.2), (0, 0, 45 * i), h))
    for box in halo:
        box.part = "head"
    out += worn("head", halo)
    # the mask
    out += [Box("head", (-4.5, 23.7, -4.7), (9, 8.6, 9.2), ivory(9)), Box("head", (-3.4, 32.2, -3.6), (6.8, 1.3, 7.2), ivory(10)), Box("head", (-4.8, 29.4, -5), (9.6, 1.1, 9.8), plain(GOLD, 0.2)),
            Box("head", (-3.5, 23.3, -5.2), (7, 6.2, 0.8), edged(plain(UMBER, 0.15), GOLD, 0.7, ("start", "end", "bottom"))), Box("head", (-0.35, 24.2, -5.5), (0.7, 5, 0.5), light, glow=True)]
    for s in (-1, 1):
        out += [Box("head", (s * 1.8 - 1, 26.8, -5.5), (2, 0.7, 0.5), light, (0, 0, s * 12), glow=True), Box("head", (s * 4.8 - 0.5, 23, -5), (1, 6.6, 6), edged(ivory(11), GOLD, 0.7, ("bottom", "end" if s < 0 else "start")), (0, 0, s * 4))]
        # small wings at the temples
        for i, (long, lean) in enumerate(((6.4, 22), (5, 42), (3.6, 62))):
            out.append(Box("head", (s * 5.1 - 0.45, 28.6, -3.4 + 1.5 * i), (0.9, long, 1.8), edged(ivory(12 + i), GOLD, 0.6, ("top", "start", "end")), (16 + 10 * i, 0, -s * lean * 0.6), (s * 5.1, 28.6, -3 + 1.5 * i)))
    for x, tall, lean in ((-2.6, 3, 14), (0, 5.6, 0), (2.6, 3, -14)):
        out.append(Box("head", (x - 0.7, 29.8, -5.6), (1.4, tall, 0.8), edged(plain(GOLD, 0.2), WARM, 0.7, ("top",)), (4, 0, lean), (x, 29.8, -5.2)))
    out += [Box("head", (-0.7, 30.6, -6.2), (1.4, 1.4, 0.7), light, (0, 0, 45), glow=True)]
    return out


OUTFITS = {"emperor": emperor, "seraph": seraph}
