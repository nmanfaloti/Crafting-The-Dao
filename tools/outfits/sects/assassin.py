"""The light armour of the assassin, that belongs to no sect: a great hat and a robe, the face always free."""
import math

from first_age import coat, cuirass, falling, legs, sleeves
from people import body
from tailor import Box, bar, edged, mix, plain, product, rgb, rotation, tone, turned, worn

STRAW = rgb("#B8934E")
REED, SLATE, DUSK, TIN, LAMP = (rgb(c) for c in ("#5C5346", "#3F4E66", "#222A3A", "#AEB9C9", "#FFC766"))
MOSS, PINE, GOLD, JADE, PAPER, INK, SEAL = (rgb(c) for c in ("#23332C", "#3F5F4B", "#D39A3C", "#7BF0B2", "#F0E2B4", "#141218", "#A31E2C"))
SNOW, ASH = (rgb(c) for c in ("#F1EEE8", "#B9B4BE"))
IMPERIAL, SCARLET, WINE, SUN, AMBER, DAWN = (rgb(c) for c in ("#7E1420", "#B3242C", "#2A0C10", "#EDB53C", "#B5741F", "#FFF3BE"))
SHEET, BLACK, SOOT, BRASS, CELADON = (rgb(c) for c in ("#F4F1EA", "#1B1A21", "#2B2A34", "#D9AE4C", "#8FD8B4"))


# ---- pieces ------------------------------------------------------------------------------------------------------

def around(part, angle, far, low, size, paint, lean=0, glow=False):
    """A box at a distance from the axis of the body, that faces outwards. @param angle degrees from the front, to the left of the wearer"""
    return Box(part, (-size[0] / 2, low, -far - size[2] / 2), size, paint, (lean, -angle, 0), (0, low + size[1], 0), glow)


def disc(part, far, low, tall, paint):
    """Eight sides: four bars across each other. A hair of height between them, so that no two tops lie in the same plane."""
    return [Box(part, (-far, low, -far * 0.414), (2 * far, tall + 0.03 * i, 2 * far * 0.414), paint, (0, 45 * i, 0), (0, low, 0)) for i in range(4)]


def hat(wide, steps, colour, rim, top=None, low=31.1, rise=0.72):
    """A flat cone in steps, that rests low on the head and leaves the face free: no wider than 23 pixels, more looks huge in the game."""
    # the head under it must not come through
    out = disc("head", 5.6, low - 0.4, 1.6, plain(colour, 0.25))
    for i in range(steps):
        far = wide * (1 - i / steps) + 0.6
        out += disc("head", far, low + rise * i, rise + 0.1, edged(plain(tone(colour, 0.45 * i - 0.8), 0.25), rim, 0.45, ("bottom",) if i == 0 else ()))
    return out + disc("head", 1.3, low + rise * steps, 1.2, plain(top or rim, 0.15))


def charm(angle, far, top, long, paper, ink, lean=0, glow=False):
    """A strip of paper with a seal: one mark, no more."""
    out = [around("head", angle, far, top - long, (2.2, long, 0.35), edged(plain(paper, 0.06), ink, 0.9, ("top",)), lean, glow)]
    return worn("head", out + [around("head", angle, far + 0.25, top - long * 0.62, (1, 1.6, 0.3), plain(ink, 0.1), lean)])


def cloak(top, low, trim, long, collar, arms=9.5, start=0.2):
    """Over the shoulders, over each arm, and three panels in the back that open towards the ground."""
    out = [Box("body", (-6.2, 22.1, -3.6), (12.4, 2.6, 7.2), edged(plain(collar, 0.12), trim, 0.7, ("bottom",)))]
    for s, arm in ((-1, "right_arm"), (1, "left_arm")):
        out.append(Box(arm, (s * 6.1 - 2.65, 24.5 - arms, -2.65), (5.3, arms, 5.3), edged(falling(top, low, s, 0, start), trim, 0.7, ("bottom",)), (0, 0, s * 3), (s * 4.6, 24, 0)))
    for x, w, z, side, less in ((-4.9, 5.6, 4, -8, 1.6), (4.9, 5.6, 4, 8, 1.6), (0, 7, 4.5, 0, 0)):
        out.append(Box("body", (x - w / 2, 24.4 - long + less, z), (w, long - less, 0.7), edged(falling(top, low, x, 0, start), trim, 0.7, ("bottom",)), (-12, 0, side), (x * 0.8, 24.4, z)))
    return out


def lantern(part, at, frame, light):
    x, y, z = at
    return [bar(part, (x, y + 3.2, z), (x, y + 1.4, z), 0.4, plain(frame, 0.1)), Box(part, (x - 1.5, y + 1, z - 1.5), (3, 0.7, 3), plain(frame, 0.1)), Box(part, (x - 1.1, y - 1.6, z - 1.1), (2.2, 2.6, 2.2), plain(light, 0.05), glow=True), Box(part, (x - 1.5, y - 2.2, z - 1.5), (3, 0.7, 3), plain(frame, 0.1))]


# ---- the five ranks ----------------------------------------------------------------------------------------------

def jacket(under, cloth, band, guard):
    """What the poor ones wear under the cloak: a crossed jacket, a wide belt, wrapped shins and forearms."""
    out = body(plain(under, 0.15)) + [Box("body", (-4.4, 12, -2.5), (8.8, 12.2, 5), plain(cloth, 0.15)), bar("body", (3.6, 23.6, -2.9), (-2.6, 15, -2.9), 1.5, plain(band, 0.12)), Box("body", (-4.8, 11.8, -3.1), (9.6, 2.8, 6.2), plain(band, 0.15))]
    for leg, x in (("right_leg", -4.15), ("left_leg", -0.05)):
        out += [Box(leg, (x, 0, -2.25), (4.2, 12, 4.5), plain(under, 0.15)), Box(leg, (x - 0.1, 1.2, -2.6), (4.4, 5, 5.1), plain(guard, 0.15)), Box(leg, (x - 0.15, 0, -3.2), (4.5, 1.5, 5.6), plain(tone(under, -1), 0.1))]
    for arm, x in (("right_arm", -8), ("left_arm", 4)):
        out += [Box(arm, (x - 0.25, 14, -2.25), (4.5, 10, 4.5), plain(cloth, 0.15)), Box(arm, (x - 0.45, 12.8, -2.5), (4.9, 4.6, 5), plain(guard, 0.15))]
    return out


def earthly():
    """1. The one who walks at dusk: a dark reed hat, a long slate cloak, a lantern at the belt."""
    out = jacket(DUSK, SLATE, TIN, tone(SLATE, 1)) + coat(falling(SLATE, DUSK, 4), TIN, 8.4, 9) + hat(9.8, 5, REED, TIN) + cloak(SLATE, DUSK, TIN, 19, DUSK, 8.4) + lantern("body", (6.2, 8.4, -3.6), TIN, LAMP)
    for angle in (-76, 76, 180):
        out += charm(angle, 9, 31.2, 6, PAPER, SEAL)
    return out


def heavenly():
    """2. The reaper of the roads: pine and gold, charms all around the hat."""
    out = body(plain(MOSS, 0.15)) + legs(MOSS, falling(PINE, MOSS, 2), GOLD, JADE) + cuirass(falling(PINE, MOSS, 2), MOSS, GOLD, JADE) + sleeves(MOSS, falling(PINE, MOSS, 3), GOLD, JADE) + coat(falling(MOSS, PINE, 4), GOLD, 10.6, 12)
    out += hat(10.4, 5, STRAW, GOLD) + cloak(PINE, MOSS, GOLD, 22.4, MOSS)
    for angle, long in ((-62, 7), (62, 7), (-100, 9), (100, 9), (-140, 8), (140, 8), (180, 10)):
        out += charm(angle, 9.5, 31.2, long - 1, PAPER, SEAL)
    return out


def divine(main=IMPERIAL, low=SCARLET, under=WINE):
    """3. The sentence of heaven: a golden hat, charms made of light."""
    light = plain(DAWN, 0.02)
    out = body(plain(under, 0.1)) + legs(under, falling(SUN, AMBER, 2), DAWN, DAWN) + cuirass(falling(SUN, AMBER, 2), under, DAWN, DAWN) + sleeves(under, falling(SUN, AMBER, 3), DAWN, DAWN) + coat(falling(main, low, 4, 0, 0.3), SUN, 11.2, 12)
    out += hat(10.7, 6, SUN, DAWN) + cloak(main, low, SUN, 23, main, 10, 0.3)
    for angle, long in ((-95, 8), (95, 8), (-130, 9), (130, 9), (-165, 10), (165, 10)):
        out += charm(angle, 9.8, 31.2, long - 1, DAWN, AMBER, 0, True)
    return out


def petal(part, centre, angle, far, tilt, long, wide, root, tip, trim, roll=0):
    """A petal of lotus: wide, then a point. @param angle where it is around the centre, from the front  @param tilt 0 stands up, 90 lies flat, more hangs down"""
    m = product(product(rotation(0, -angle, 0), rotation(-tilt, 0, 0)), rotation(0, 0, roll))
    a = math.radians(angle)
    base = (centre[0] + math.sin(a) * far, centre[1], centre[2] - math.cos(a) * far)
    end = tuple(c + o for c, o in zip(base, turned(m, (0, long * 0.72, 0))))
    size = wide / math.sqrt(2)
    return [Box(part, (base[0] - wide / 2, base[1], base[2] - 0.4), (wide, long * 0.72, 0.8), edged(falling(root, tip, 1, 0, 0.2), trim, 0.45, ("start", "end")), m, base),
            Box(part, (end[0] - size / 2, end[1] - size / 2, end[2] - 0.38), (size, size, 0.76), edged(plain(tip, 0.1), trim, 0.45, ("top", "end")), product(m, rotation(0, 0, 45)), end)]


def immortal():
    """4. The white envoy, who comes for the dead: snow and blood, petals of lotus on the shoulders, at the waist and on the hat."""
    red, gold = SEAL, rgb("#E3BE6A")
    out = body(plain(ASH, 0.1)) + legs(ASH, falling(SNOW, ASH, 2), gold, red) + cuirass(falling(SNOW, ASH, 2), ASH, gold, red) + sleeves(ASH, falling(SNOW, ASH, 3), gold, red) + coat(falling(SNOW, red, 4, 0, 0.55), gold, 11.2, 12)
    out += hat(10.8, 6, SNOW, gold, red)
    out += cloak(SNOW, red, gold, 23.4, SNOW, 11.4, 0.5)
    # the lotus: two rows that fall over each shoulder, one around the waist, an open flower on the hat
    for s, arm in ((-1, "right_arm"), (1, "left_arm")):
        for turn in (-58, 0, 58):
            out += petal(arm, (s * 6, 25, 0), s * 90 + turn, 2.3, 158, 6.2, 4.4, SNOW, red, gold)
    # the same flower, open on the back of the cloak
    for i, (roll, long) in enumerate(((-76, 7.4), (76, 7.4), (-40, 9), (40, 9), (0, 10.4))):
        out += petal("body", (0, 10.5, 0), 180, 7.9 + 0.35 * i, -12, long, 4.8, SNOW, red, gold, roll)
    for angle in (-90, -48, 48, 90, 132, 180, -132):
        out += petal("body", (0, 12.6, 0), angle, 3.9, 152, 7.4, 4, SNOW, red, gold)
    for i in range(6):
        out += petal("head", (0, 35.6, 0), 60 * i, 1.2, 42, 4.4, 2.9, SNOW, red, gold)
    for angle, long in ((-112, 11), (112, 11), (-136, 12), (136, 12)):
        out.append(around("head", angle, 9.6, 31.4 - long, (3.6, long, 0.3), edged(falling(SNOW, tone(ASH, 2), 1), gold, 0.6, ("bottom",)), -4))
    for s in (-1, 1):
        out.append(around("head", s * 66, 9.9, 17.4, (1.5, 14, 0.4), falling(red, tone(red, -4)), -4))
    return out


def dipped(depth, seed):
    """Paper cloth dipped in ink: it climbs more in some columns."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return SHEET if side == "top" else BLACK
        column = int(u)
        edge = depth + ((column * 7 + seed * 5) % 4) * 0.9 - (1 if (column * 3 + seed) % 5 == 0 else 0)
        y = h - v
        return BLACK if y < edge else mix(SHEET, BLACK, 0.45) if y < edge + 1 else tone(SHEET, -0.5 if (column + seed) % 4 == 0 else 0)
    return paint


def letters(u, v, w, h, side):
    """A column of writing."""
    return BLACK if v < 1 or (1 <= u < 2 and int(v) % 4 and (int(v) * 5) % 3) else tone(SHEET, -0.5)


def laced(u, v, w, h, side):
    """A plate of black lacquer, laced with white, its border of gold."""
    if side == "top":
        return SOOT
    return BRASS if h - v < 1 else SHEET if int(u) % 3 == 1 and h - v < 2 else BLACK


def striped(u, v, w, h, side):
    """Black cloth with a line of white over its border of gold."""
    y = h - v
    return SOOT if side == "top" else BRASS if side == "bottom" or y < 1 else SHEET if 2 <= y < 3 else BLACK


def crest(x, seed, rough):
    """A line of mountains, from 0 to 1."""
    return 0.5 + sum(k * math.sin(x * f * rough + seed * n) for k, f, n in ((0.26, 0.21, 1.7), (0.15, 0.53, 2.9), (0.09, 1.13, 4.3)))


def landscape(box, inked=True):
    """One painting over all the panels of the cape, by the place of each pixel: a golden sun, two ranges lost in the mist at their foot, fresh ink at the bottom unless a shader lays it."""
    places = {side: corners for side, corners, _ in box.faces()}

    def paint(u, v, w, h, side):
        a, b, _, d = places[side]
        x, y = (a[i] + (b[i] - a[i]) * u / w + (d[i] - a[i]) * v / h for i in (0, 1))
        if inked and y < 0.5 + 8 * crest(x, 5, 1.1):
            return BLACK
        for colour, foot, tall, seed, rough in ((rgb("#77757F"), 5.5, 8, 2, 0.9), (rgb("#BDBBC2"), 10.5, 7, 1, 0.8)):
            top = foot + tall * crest(x, seed, rough)
            if y < top:
                return mix(colour, SHEET, round(min(1, (top - y) / 7) * 4) / 4 * 0.7)
        return rgb("#E0AE42") if x * x + (y - 17) ** 2 < 7.5 else SHEET
    return paint


def jewel(part, x, y, z, size, trim, light):
    """A square on its corner, with a smaller one in it."""
    return [Box(part, (x - size / 2, y - size / 2, z), (size, size, 0.9), plain(trim, 0.1), (0, 0, 45)), Box(part, (x - size * 0.3, y - size * 0.3, z - 0.35), (size * 0.6, size * 0.6, 0.7), plain(light, 0.05), (0, 0, 45), glow=True)]


def tassel(part, x, y, z, long):
    return [Box(part, (x - 0.5, y - 1, z - 0.5), (1, 1, 1), plain(CELADON, 0.05)), Box(part, (x - 0.6, y - 1.7, z - 0.6), (1.2, 0.7, 1.2), plain(BRASS, 0.1)), Box(part, (x - 0.5, y - 1.7 - long, z - 0.5), (1, long, 1), falling(BRASS, tone(BRASS, -3)))]


def chain(part, points, thick):
    return [bar(part, a, b, thick, plain(BRASS, 0.1)) for a, b in zip(points, points[1:])]


def ink_robe():
    """Crossed on the chest, a black sash, white panels under black ones, wide sleeves dipped in ink."""
    black, brass = plain(BLACK, 0.12), plain(BRASS, 0.1)
    out = []
    for leg, x in (("right_leg", -4.05), ("left_leg", 0.05)):
        out += [Box(leg, (x - 0.1, 7, -2.2), (4.2, 5, 4.4), black), Box(leg, (x - 0.1, 0, -2.2), (4.2, 7, 4.4), black), Box(leg, (x - 0.2, 0, -3.4), (4.4, 1.6, 5.9), edged(plain(SOOT, 0.1), SHEET, 1, ("bottom",)))]
    out += [Box("body", (-4.5, 12, -2.55), (9, 12.2, 5.1), plain(SHEET, 0.06)), bar("body", (-3.6, 24.2, -2.7), (0, 19, -2.7), 2, black), bar("body", (3.6, 24.2, -2.8), (-3, 15, -2.8), 2, black),
            Box("body", (-5, 12.1, -3.2), (10, 3.4, 6.4), edged(black, BRASS, 1, ("top", "bottom"))), Box("body", (-5.1, 13.5, -3.35), (10.2, 0.6, 6.7), plain(SHEET, 0.06))] + jewel("body", 0, 13.8, -4.3, 3, BLACK, BRASS)
    for long, flare, off, paint in ((11.9, 7, 0, edged(falling(SHEET, rgb("#B9B7BC"), 1, 0, 0.5), BLACK, 1)), (8.6, 15, 0.8, striped)):
        for s in (-1, 1):
            for x, z, w, d, lean, k in ((2.9, -3.1 - off, 4, 0.7, 7, 0.7), (5.1 + off * 0.6, -2.6, 0.7, 5.2, 0, 1.2), (2.8, 2.6 + off, 5, 0.7, -8, 0.5)):
                out.append(Box("body", (s * x - w / 2, 12.6 - long, z), (w, long, d), paint, (lean, 0, s * flare * k), (s * x, 12.6, z)))
    out += [Box("body", (-2, 2.4, -4.4), (4, 10, 0.6), striped, (6, 0, 0), (0, 12.4, -4))] + jewel("body", 0, 4.9, -5.6, 1.7, BLACK, BRASS)
    for i, (arm, s) in enumerate((("right_arm", -1), ("left_arm", 1))):
        x, tilt, root = s * 6, (0, 0, s * 4), (s * 6, 17, 0)
        out += [Box(arm, (x - 2.25, 14, -2.25), (4.5, 10.1, 4.5), plain(SHEET, 0.06)), Box(arm, (x - 2.5, 16.6, -2.55), (5, 3.6, 5.1), plain(SHEET, 0.06)), Box(arm, (x - 2.8, 13, -3), (5.6, 4.4, 6), dipped(1.8, i), tilt, root),
                Box(arm, (x - 2.4, 9.4, 0.6), (4.8, 4.2, 2.9), dipped(2.6, i + 2), tilt, root), Box(arm, (x - 2.95, 17, -3.15), (5.9, 0.7, 6.3), brass, tilt, root), Box(arm, (x - 2.5, 12.3, -2.5), (5, 1.2, 5), brass)]
        # two light plates on the shoulder, no wider than the arm
        for wide, low, tall, lean, paint in ((5.4, 19.4, 3, 5, laced), (5.2, 21.9, 2.5, 3, edged(plain(BLACK, 0.1), SHEET, 1))):
            out.append(Box(arm, (s * 6.1 - wide / 2, low, -wide / 2), (wide, tall, wide), paint, (0, 0, s * lean), (s * 4.6, 24, 0)))
    return out


def ink_hat():
    """Black, eight ribs of gold, two tassels, strips of writing, a veil in the back."""
    low, far, steps, rise, brass = 31.1, 11.6, 6, 0.72, plain(BRASS, 0.1)
    out = disc("head", 5.4, low - 0.6, 2.6, plain(BLACK, 0.1)) + disc("head", far + 0.25, low - 0.35, 0.45, brass)
    for i in range(steps):
        out += disc("head", (far - 0.7) * (1 - i / steps) + 0.7, low + rise * i, rise + 0.1, plain(tone(SOOT, 0.5 * i - 0.6), 0.18))
    out += disc("head", 1.6, low + rise * steps, 0.6, brass) + [Box("head", (-0.7, low + rise * steps + 0.4, -0.7), (1.4, 1.2, 1.4), brass, (0, 45, 0))]

    def slope(angle, r):
        a = math.radians(angle)
        return math.sin(a) * r, low + rise + 0.35 + (far - r) * rise * steps / far, -math.cos(a) * r
    for i in range(8):
        out += [bar("head", slope(45 * i + 22.5, 1.5), slope(45 * i + 22.5, far + 0.1), 0.5, brass), around("head", 45 * i + 22.5, far - 0.3, low - 0.3, (1.1, 1.5, 1), brass)]
    for s in (-1, 1):
        x, _, z = slope(s * 67.5, far + 0.2)
        out += [bar("head", (x, low, z), (x, low - 3, z), 0.35, brass)] + tassel("head", x, low - 3, z, 4) + [around("head", s * 100, 9.8, low - 15, (2.4, 15, 0.35), letters, -3)]
    for angle in (-128, -154, 180, 154, 128):
        out.append(around("head", angle, 8.4, low - 7.4, (4.1, 7.4, 0.35), edged(plain(BLACK, 0.12), SHEET, 1, ("bottom",)), -4))
    return out


def primordial():
    """5. The master of ink: black and paper, a landscape painted on a great cape, gold and jade for the rest. In the game the ink and the mist of the cape move, by a shader."""
    out = body(plain(BLACK, 0.12)) + ink_robe() + ink_hat()
    for x, wide, long, turn, z in ((-6.4, 4.8, 22.4, -11, 4), (6.4, 4.8, 22.4, 11, 4), (-3.6, 5.2, 23.6, -5, 4.3), (3.6, 5.2, 23.6, 5, 4.3), (0, 6, 24.2, 0, 4.8)):
        panel = Box("body", (x - wide / 2, 24.3 - long, z), (wide, long, 0.7), None, (-14, 0, turn), (x * 0.65, 24.3, z))
        panel.paint, panel.under_ink = landscape(panel), landscape(panel, False)
        out.append(panel)
    # what holds it: a collar, two clasps and their chain, a knot in the back
    out += [Box("body", (-6.2, 22.3, -3.6), (12.4, 2.4, 7.4), edged(plain(BLACK, 0.12), BRASS, 1)), Box("body", (-4.9, 23.4, 1.6), (9.8, 2.6, 3.2), edged(plain(SHEET, 0.06), BRASS, 1, ("top",)), (-10, 0, 0))]
    out += chain("body", [(-4.7, 22, -4.5), (-2.4, 20.4, -4.5), (0, 19.8, -4.5), (2.4, 20.4, -4.5), (4.7, 22, -4.5)], 0.45)
    for s in (-1, 1):
        out += jewel("body", s * 4.7, 22.3, -4.6, 1.9, BRASS, CELADON) + chain("body", [(s * 6.4, 23, 4.9), (s * 3.4, 21.4, 6.4), (0, 22, 6.8)], 0.5)
    out += [Box("body", (-1.5, 20.6, 6.4), (3, 3, 0.9), plain(BRASS, 0.1), (0, 0, 45)), Box("body", (-0.9, 21.2, 7), (1.8, 1.8, 0.7), plain(CELADON, 0.05), (0, 0, 45))]
    # the pendant at the sash
    return out + chain("body", [(-3.4, 13.6, -3.9), (-3.9, 10.6, -4.9)], 0.45) + [Box("body", (-4.9, 8.6, -5.4), (2, 2, 0.8), plain(CELADON, 0.05), (0, 0, 45)), Box("body", (-4.3, 9.2, -5.6), (0.8, 0.8, 1.1), plain(BLACK, 0.1), (0, 0, 45))]


OUTFITS = {"earthly": earthly, "heavenly": heavenly, "divine": divine, "immortal": immortal, "primordial": primordial}
