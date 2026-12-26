"""The Yang family of generals: red cloth, steel scales, white scarf and banners in the back."""
from mont_hua import tunic
from peng import tiger
from people import body, strands, tail
from tailor import Box, bar, cloth, edged, mix, over, plain, rgb, sketch, tone

RED, STEEL, PEAR, LEATHER, GOLD = (rgb(c) for c in ("#B3202A", "#9AA3AB", "#F3EFE6", "#5E3B26", "#C2963F"))
HAIR, SILVER, WAVE, FEATHER = (rgb(c) for c in ("#2A2226", "#D9DEE4", "#5F7C99", "#7A4A2A"))
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
LEGS = (("right_leg", -3.9, -1), ("left_leg", -0.1, 1))


def scales(colour, seed=0):
    """Small plates laced in rows, every other row moved by half a plate."""
    def paint(u, v, w, h, side):
        row = int(v)
        k = 0.8 if row % 2 == 0 else -0.7
        return tone(colour, k - (0.9 if (int(u) + row // 2 + seed) % 2 else 0))
    return paint


def boots(colour, trousers, high):
    out = []
    for leg, x, s in LEGS:
        low = x - 0.4 if s < 0 else x + 0.05
        out += [Box(leg, (low + 0.1, high, -2.3), (4.15, 12 - high, 4.6), cloth(trousers, 0.7, 4 + s)), Box(leg, (low, 0, -2.4), (4.35, high, 4.8), plain(colour, 0.3)),
                Box(leg, (low - 0.1, high - 1, -2.55), (4.55, 1.2, 5.1), plain(tone(colour, 1.6), 0.3)), Box(leg, (low + 0.2, 0, -3.5), (3.9, 1.6, 1.3), plain(colour, 0.3)),
                Box(leg, (low + 1.2, 1.6, -2.9), (1.8, high - 1.2, 0.6), plain(tone(colour, 1), 0.3))]
    return out


def hair(colour):
    """What shows under a helmet: the nape, the temples and a short lock on the brow."""
    s = strands(colour)
    return [Box("head", (-4.4, 24.8, 0.8), (8.8, 5.6, 3.6), s), Box("head", (-4.5, 25.2, -2.8), (0.7, 5, 3.6), s), Box("head", (3.8, 25.2, -2.8), (0.7, 5, 3.6), s),
            Box("head", (-4.5, 24.2, -4.3), (0.6, 5.4, 1.3), s), Box("head", (3.9, 24.2, -4.3), (0.6, 5.4, 1.3), s)]


def pompon(at, size, colour=RED, part="head"):
    """A ball of wool: cubes turned each its own way."""
    return [Box(part, tuple(c - size / 2 for c in at), (size,) * 3, plain(tone(colour, k), 0.5), turn) for k, turn in ((0.3, (45, 0, 45)), (0, (0, 45, 0)))]


def scarf(ends):
    """White cloth round the neck, and its ends: place, length, turn."""
    out = [Box("body", (-5, 22.6, -3.7), (10, 1.5, 7.4), cloth(PEAR, 0.5, 1), (0, 0, 2)), Box("body", (-4.7, 23.6, -3.4), (9.4, 1.2, 6.8), cloth(tone(PEAR, -0.6), 0.5, 2), (0, 0, -2))]
    for i, ((x, y, z), long, turn) in enumerate(ends):
        out.append(Box("body", (x - 1, y - long, z - 0.25), (2, long, 0.5), edged(cloth(PEAR, 1, 3 + i), RED, 1), turn, (x, y, z)))
    return out


def disc(part, x, y, z, r, way=-1):
    """A round polished mirror with its golden rim, stepped like a circle of pixels."""
    rim, shine = plain(GOLD, 0.4), plain(SILVER, 0.2)
    # each layer a little prouder than the one below, so that no two faces share a plane
    layers = ((r, r * 0.45, rim), (r * 0.45, r, rim), (r * 0.76, r * 0.76, rim), (r * 0.66, r * 0.34, shine), (r * 0.34, r * 0.66, shine))
    out = []
    for i, (w, h, paint) in enumerate(layers):
        thick = 0.6 + 0.08 * i + (0.2 if i > 2 else 0)
        out.append(Box(part, (x - w, y - h, z - thick if way < 0 else z), (2 * w, 2 * h, thick), paint))
    return out


def flag(s, base, lean, long, high, wide, back=9):
    """A pole in the back with a triangular banner that points outwards."""
    def paint(u, v, w, h, side):
        if side not in ("front", "back"):
            return None
        far = u if (s > 0) == (side == "front") else w - u
        half = (1 - far / w) * h / 2 + 0.4
        off = half - abs(v - h / 2)
        return None if off < 0 else GOLD if off < 0.8 else tone(RED, 0.7 if int(far) % 4 < 2 else -0.3)
    x, y, z = base
    turn = (back, 0, -s * lean)
    return [Box("body", (x - 0.35, y, z - 0.35), (0.7, long, 0.7), plain(LEATHER, 0.4), turn, base),
            Box("body", (x if s > 0 else x - wide, y + long - high - 0.8, z - 0.15), (wide, high, 0.3), paint, turn, base),
            Box("body", (x - 0.55, y + long - 0.5, z - 0.55), (1.1, 2.4, 1.1), edged(plain(GOLD, 0.4), RED, 1), turn, base)]


def tiers(low, wide, deep, rows, high, metal, hem, turn, around):
    """Plates that hang one under the other, each a little wider than the one above; the last one has a coloured hem."""
    x, y, z = low
    grow = 0.12
    return [Box("body", (x - grow * i, y - (i + 1) * high, z - grow * i), (wide + 2 * grow * i, high + 0.5, deep + 2 * grow * i), edged(scales(metal, i), hem if i == rows - 1 else tone(metal, -2.6), 1), turn, around) for i in range(rows)]


def chest(rows, high, top, hem, metal):
    """The cuirass, front and back, in rows that overlap."""
    out = []
    for i in range(rows):
        y, out_by = top - (i + 1) * high, 0.12 * (i % 2)
        for z in (-3.2 - out_by, 2.3 + out_by):
            out.append(Box("body", (-4.8 - out_by, y, z), (9.6 + 2 * out_by, high + 0.4, 0.9), edged(scales(metal, i), hem if i == 0 else tone(metal, -2.6), 1), (5 if z < 0 else -5, 0, 0)))
    for x in (-4.85, 4.25):
        out.append(Box("body", (x, 12.4, -2.6), (0.6, 7, 5.2), scales(metal)))
    return out


def disciple():
    out = body(cloth(PEAR, 0.4)) + hair(HAIR) + tunic(10.6, RED, PEAR, 0.1) + boots(LEATHER, PEAR, 5.6)
    # the short breastplate in three plates, laced on the sides
    for i in range(3):
        y, more = 19.9 - i * 2.75, 0.15 * i
        hide = edged(plain(tone(LEATHER, 0.7 - 0.4 * i), 0.3), tone(LEATHER, 2.4), 1)
        out += [Box("body", (-4.9 - more, y, -3.3 - more), (9.8 + 2 * more, 3, 1.1), hide, (4, 0, 0)), Box("body", (-4.9 - more, y, 2.2 + more), (9.8 + 2 * more, 3, 1.1), hide, (-4, 0, 0))]
        out += [Box("body", (x, y + 1.2, -3.9 - more), (0.9, 0.9, 0.6), plain(GOLD, 0.3)) for x in (-3.9, 3)]
        out += [Box("body", (s * 4.9 - 0.3, y + 1, -2.4), (0.6, 0.8, 4.8), plain(PEAR, 0.2)) for s in (-1, 1)]
    out += [Box("body", (x, 22.4, -3.2), (1.6, 2, 6.4), plain(LEATHER, 0.3)) for x in (-4.5, 2.9)]
    # the skirt split in two in front and behind
    for z, lean, k in ((-3.1, 8, 1), (2.6, -9, 3)):
        for s in (-1, 1):
            out.append(Box("body", (-5 if s < 0 else 0.15, 4.4, z), (4.85, 8.6, 0.5), edged(cloth(RED, 0.8, k + s), PEAR, 1, ("bottom", "end" if (s < 0) == (z < 0) else "start")), (lean, 0, s * 4), (s * 3, 13, z)))
    out += [Box("body", (-5, 11.7, -3.4), (10, 2, 6.8), plain(tone(LEATHER, -1), 0.3)), Box("body", (-1.2, 11.6, -3.9), (2.4, 2.2, 0.7), plain(GOLD, 0.4))]
    out += scarf([((-1.6, 23.2, -3.9), 5, (3, 0, -8)), ((0.6, 23.2, -4), 4, (3, 0, 9)), ((1.4, 23, 3.8), 6, (-10, 0, 8))]) + [Box("body", (-1.6, 21.9, -4.4), (2.2, 2, 1), plain(PEAR, 0.2), (0, 0, 45))]
    for arm, x, s in ARMS:
        for i, lean in enumerate((4, -4, 4)):
            out.append(Box(arm, (x - 0.45, 14 + i * 1.3, -2.45), (4.9, 1.2, 4.9), plain(tone(PEAR, -0.8 * (i % 2)), 0.2), (0, 0, lean)))
        out += [Box(arm, (x - 0.55, 18, -2.55), (5.1, 0.7, 5.1), plain(LEATHER, 0.3)), Box(arm, (x - 0.6 if s < 0 else x + 0.1, 21.8, -2.7), (4.5, 2.8, 5.4), edged(plain(LEATHER, 0.35), tone(LEATHER, 2.4), 1), (0, 0, -s * 7))]
    # the round helmet
    iron = plain(STEEL, 0.35)
    out += [Box("head", (-5.4, 29.3, -5.5), (10.8, 1, 11), plain(tone(STEEL, 1.4), 0.3)), Box("head", (-4.8, 30.1, -4.8), (9.6, 2, 9.6), iron), Box("head", (-3.8, 31.9, -3.8), (7.6, 1.5, 7.6), iron), Box("head", (-2.2, 33.2, -2.2), (4.4, 0.9, 4.4), plain(GOLD, 0.4)),
            Box("head", (-0.6, 29.9, -5.2), (1.2, 3.6, 0.8), plain(GOLD, 0.4), (14, 0, 0), (0, 30, -5)), Box("head", (-4.75, 23.9, -1.6), (0.5, 5.6, 1), plain(LEATHER, 0.2)), Box("head", (4.25, 23.9, -1.6), (0.5, 5.6, 1), plain(LEATHER, 0.2))]
    out += pompon((0, 35.2, 0), 2.3) + tail("head", [(0, 26, 4.6), (0, 23.6, 5.4), (0, 20.6, 5.6), (0.2, 17.6, 5.4)], 2, HAIR) + [Box("head", (-1.2, 24, 4.2), (2.4, 0.9, 2.2), plain(RED, 0.3))]
    return out


def shoulder(arm, x, s, rows, metal, hem):
    """Square plates laid on the shoulder, laced in red."""
    out = []
    for i in range(rows):
        wide, deep = 4.9 + 0.35 * i, 3 + 0.12 * i
        low = x + 4.1 - wide if s < 0 else x - 0.1
        out.append(Box(arm, (low, 22.6 - i * 2.1, -deep), (wide, 2.4, deep * 2), edged(plain(tone(metal, 0.5 * ((i + 1) % 2)), 0.35), hem if i == rows - 1 else tone(metal, -2.6), 0.9), (0, 0, -s * 5), (x + 2, 24, 0)))
    return out


def expert():
    out = body(cloth(RED, 0.4)) + hair(HAIR) + tunic(8, RED, GOLD, 9.6) + boots(LEATHER, RED, 6) + chest(4, 2.7, 23.6, RED, STEEL) + disc("body", 0, 18.6, -4, 2.9)
    out += [Box("body", (-5.2, 11.6, -3.6), (10.4, 2.3, 7.2), edged(plain(LEATHER, 0.3), GOLD, 0.8, ("top", "bottom"))), Box("body", (-1.8, 11.3, -4.2), (3.6, 2.9, 0.8), plain(GOLD, 0.45)), Box("body", (-0.9, 12, -4.5), (1.8, 1.5, 0.5), plain(RED, 0.3))]
    # the two great side panels of plates
    for s in (-1, 1):
        out += tiers((4.4 if s > 0 else -5.6, 12, -3.1), 1.2, 6.2, 4, 2.4, STEEL, RED, (0, 0, s * 9), (s * 4.8, 12.4, 0))
        out += tiers((2 if s > 0 else -5.2, 12, -3.7), 3.2, 0.9, 4, 2.4, STEEL, RED, (9, 0, s * 6), (s * 3.4, 12.4, -3.2))
        out += tiers((1.4 if s > 0 else -5.2, 12, 2.9), 3.8, 0.9, 3, 2.4, STEEL, RED, (-10, 0, s * 5), (s * 3.4, 12.4, 3.2))
    for arm, x, s in ARMS:
        out += shoulder(arm, x, s, 3, STEEL, RED)
        out += [Box(arm, (x - 0.55, 13, -2.55), (5.1, 4.9, 5.1), edged(scales(STEEL), GOLD, 1, ("top", "bottom")))]
        out += flag(s, (s * 1.4, 15.4, 4.4), 30, 18, 8, 8)
    out += [Box("body", (-2.4, 14.8, 3.4), (4.8, 1.8, 1.6), plain(LEATHER, 0.3))]
    out += scarf([((-1, 23, 3.8), 12, (-20, 0, -5)), ((1, 23, 3.8), 9.5, (-24, 0, 5))])
    # the open helmet: bowl, brim, cheeks and three plates on the nape
    iron = plain(STEEL, 0.35)
    out += [Box("head", (-4.8, 29.6, -4.9), (9.6, 2.6, 9.8), iron), Box("head", (-3.7, 32, -3.7), (7.4, 1.5, 7.4), iron), Box("head", (-1.7, 33.3, -1.7), (3.4, 1, 3.4), plain(GOLD, 0.4)),
            Box("head", (-5, 29.2, -5.2), (10, 1, 6), plain(GOLD, 0.35)), Box("head", (-1.1, 29.6, -5.7), (2.2, 2.6, 0.8), plain(GOLD, 0.4), (0, 0, 45))]
    for s in (-1, 1):
        out.append(Box("head", (s * 4.8 - 0.4, 24.4, -2.8), (0.8, 5.2, 3.4), edged(iron, RED, 0.9), (0, 0, s * 3)))
    for i in range(3):
        out.append(Box("head", (-5 - 0.3 * i, 27.6 - i * 1.7, 0.4), (10 + 0.6 * i, 2.1, 4.7 + 0.5 * i), edged(plain(tone(STEEL, 0.4 * (i % 2)), 0.3), RED if i == 2 else tone(STEEL, -2.6), 0.9), (-5, 0, 0), (0, 29, 1)))
    plume = [(0, 34, 0), (0, 36.8, 0.4), (0, 38.2, 2.2), (0, 37.4, 4.8), (0, 34.4, 6.8), (0, 30.8, 7.6)]
    out += [bar("head", a, b, t, cloth(tone(RED, 0.5 * (i % 2)), 1, i)) for i, (a, b, t) in enumerate(zip(plume, plume[1:], (1.4, 2.2, 2.6, 2.2, 1.6)))]
    return out


def waves(colour):
    """The hem of the apron: arcs of waves with golden crests."""
    c = {"b": WAVE, "d": tone(WAVE, -1.8), "l": tone(WAVE, 2.6), "g": GOLD}
    return over(edged(cloth(colour, 0.5, 2), GOLD, 1, ("start", "end")), ("front", sketch(["..ggg..", ".glllg.", "glbbblg", "lbdgdbl", "bdglgdb", "dglblgd"], c, (0, 4))))


def master():
    out = body(cloth(RED, 0.4)) + hair(HAIR) + boots(PEAR, RED, 4)
    robe = lambda seed, *on: edged(cloth(RED, 0.8, seed), GOLD, 1, ("bottom",) + on)
    w = 12.8
    # the red robe under the armour
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(RED, 0.5)),
            Box("body", (-5, w - 11, -2.9), (4.9, 11, 0.5), robe(1, "end"), (7, 0, -4), (-3, w, -2.7)), Box("body", (0.1, w - 11, -2.9), (4.9, 11, 0.5), robe(2, "start"), (7, 0, 4), (3, w, -2.7)),
            Box("body", (-5.2, w - 11, -2.6), (0.5, 11, 5.2), robe(3), (0, 0, -8), (-5, w, 0)), Box("body", (4.7, w - 11, -2.6), (0.5, 11, 5.2), robe(4), (0, 0, 8), (5, w, 0)),
            Box("body", (-5.2, w - 11.6, 2.5), (5.2, 11.6, 0.5), robe(5, "start"), (-13, 0, -3), (-3, w, 2.8)), Box("body", (0, w - 11.6, 2.5), (5.2, 11.6, 0.5), robe(6, "end"), (-13, 0, 3), (3, w, 2.8))]
    out += chest(4, 2.7, 23.6, GOLD, SILVER) + disc("body", -3.3, 21.2, -4, 1.5) + disc("body", 3.3, 21.2, -4, 1.5) + disc("body", 0, 18.6, 4, 2.6, 1)
    # two red cords from the mirrors to the buckle
    out += [bar("body", (s * 3.3, 21.2, -4), (s * 0.4, 13.6, -4.1), 0.9, plain(RED, 0.3)) for s in (-1, 1)]
    # side and back panels of silver plates, the great apron with its waves
    for s in (-1, 1):
        out += tiers((4.6 if s > 0 else -5.8, 12, -3.1), 1.2, 6.2, 3, 2.7, SILVER, GOLD, (0, 0, s * 13), (s * 4.8, 12.4, 0))
        out += tiers((1.2 if s > 0 else -5.2, 12, 3.1), 4, 0.9, 3, 2.2, SILVER, GOLD, (-17, 0, s * 5), (s * 3.4, 12.4, 3.2))
    out += [Box("body", (-3.5, 1.6, -4.1), (7, 11, 0.6), waves(PEAR), (6, 0, 0), (0, 12.6, -3.6))]
    out += [Box("body", (-5.3, 11.5, -3.8), (10.6, 2.6, 7.6), edged(plain(RED, 0.3), GOLD, 0.9, ("top", "bottom"))), Box("body", (-2, 11.2, -4.5), (4, 3.2, 0.9), plain(GOLD, 0.45)), Box("body", (-0.8, 12, -4.8), (1.6, 1.6, 0.6), plain(SILVER, 0.2), (0, 0, 45))]
    for s in (-1, 1):
        out += [Box("body", (s * 4 - 0.7, 5.6, -4.8), (1.4, 6.4, 0.5), edged(cloth(RED, 1, 3), GOLD, 1), (8, 0, s * 9), (s * 3.6, 12, -4.4))]
    for arm, x, s in ARMS:
        m = x + 2
        out += shoulder(arm, x, s, 2, SILVER, GOLD) + tiger(arm, (x + 2 + s * 1.2, 24.4, -0.6), 0.95, (10, -s * 38, -s * 8), SILVER, tone(STEEL, -4), PEAR, GOLD)
        out += [Box(arm, (x - 0.35, 17, -2.35), (4.7, 6, 4.7), cloth(RED, 0.6, 3)), Box(arm, (x - 0.55, 13, -2.55), (5.1, 4.9, 5.1), edged(scales(SILVER), GOLD, 1, ("top", "bottom")))]
        # the ends of the red sleeves behind the bracers
        out.append(Box(arm, (m - 2.4, 9.8, 2.4), (4.8, 7, 0.5), robe(7), (-16, 0, 0), (m, 16.8, 2.6)))
        out += flag(s, (s * 1.1, 16, 5), 20, 21, 8, 8, 12) + flag(s, (s * 1.8, 15.4, 4.6), 56, 17, 8, 8, 10)
    out += [Box("body", (-3, 14.8, 3.6), (6, 2.4, 1.8), plain(LEATHER, 0.3))] + scarf([])
    # the crown helmet: silver bowl, golden points, pompons and the two long feathers
    bowl = plain(SILVER, 0.3)
    out += [Box("head", (-4.8, 29.6, -4.9), (9.6, 2.6, 9.8), bowl), Box("head", (-3.5, 32, -3.3), (7, 2, 6.8), bowl), Box("head", (-5.1, 29.2, -5.3), (10.2, 1.1, 10.4), plain(GOLD, 0.35))]
    for x, tall, lean in ((-4, 2.4, 10), (-2.2, 3.4, 6), (0, 5, 0), (2.2, 3.4, -6), (4, 2.4, -10)):
        out.append(Box("head", (x - 0.9, 30, -5.5), (1.8, tall, 0.7), edged(plain(GOLD, 0.35), tone(GOLD, 2), 0.9, ("top",)), (8, 0, lean), (x, 30, -5.2)))
    out += [p for x, y in ((-3.2, 33.4), (3.2, 33.4), (0, 36)) for p in pompon((x, y, -4.6), 1.5)] + [p for x in (-5.4, 5.4) for p in pompon((x, 29, -1.6), 1.6)]
    out += [Box("head", (-1.3, 33.8, -1), (2.6, 1.8, 2.6), plain(GOLD, 0.4))]
    for s in (-1, 1):
        out += [Box("head", (s * 5.4 - 0.5, 22.4, -2), (1, 6, 0.6), edged(cloth(RED, 1, 2), GOLD, 1), (0, 0, s * 3))]
        path = [(1, 34.6, 0.6), (3.2, 36.8, 1.6), (6, 38, 3.6), (8.8, 37.6, 6.1), (10.9, 35.6, 8.6), (11.9, 32.4, 10.8)]
        for i, (a, b) in enumerate(zip(path, path[1:])):
            out.append(bar("head", (s * a[0], a[1], a[2]), (s * b[0], b[1], b[2]), 1.25 - 0.1 * i, plain(FEATHER if i % 2 else mix(PEAR, GOLD, 0.35), 0.4)))
    for i in range(2):
        out.append(Box("head", (-5 - 0.3 * i, 27.4 - i * 1.8, 0.6), (10 + 0.6 * i, 2.2, 4.6 + 0.5 * i), edged(scales(SILVER, i), GOLD if i else tone(SILVER, -2.6), 0.9), (-5, 0, 0), (0, 29, 1)))
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
