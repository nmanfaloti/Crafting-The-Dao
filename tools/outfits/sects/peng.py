"""The Peng family: brick red, bronze and tiger skin, broad shoulders and bare forearms."""
from people import body, strands, tail
from tailor import Box, bar, by_side, cloth, edged, lobes, plain, rgb, tone

BRICK, COAL, BRONZE, TIGER, WOOL = (rgb(c) for c in ("#9C2F22", "#211E1F", "#A9702F", "#D9812B", "#7C7873"))
WINE, CREAM, STRIPE, IRON = (rgb(c) for c in ("#6E2320", "#EBD9B8", "#2A1C1A", "#55555C"))
LEATHER, HAIR, TAN, IVORY, AMBER = (rgb(c) for c in ("#5A3B2A", "#2B211F", "#D39C72", "#F2E8D2", "#FFC83D"))
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
LEGS = (("right_leg", -3.9, -1), ("left_leg", -0.1, 1))


def pelt(seed=0, coat=TIGER, stripe=STRIPE):
    """Tiger skin: dark stripes that come from both edges in turn and leave the spine bare."""
    def paint(u, v, w, h, side):
        near = u < w / 2
        row = int(v) + seed + (0 if near else 1)
        reach = 0.32 if row % 6 < 3 else 0.42
        if row % 3 == 1 and min(u, w - u) < w * reach:
            return stripe
        return tone(coat, 0.9 if abs(u - w / 2) < w * 0.12 else -0.3)
    return paint


def collar(seed=0):
    """A band of the same fur, its stripes upright."""
    return lambda u, v, w, h, side: STRIPE if int(u) % 3 == seed and v < h * 0.72 else tone(TIGER, 0.6 if v < 1 else -0.2)


def tiger(part, at, k, turn=(0, 0, 0), coat=TIGER, stripe=STRIPE, light=CREAM, eye=AMBER):
    """The head of a tiger that roars, facing the front before it is turned."""
    def skin(u, v, w, h, side):
        striped = int(u) % 2 == (0 if side == "front" else 1) and v < h * (0.45 if side == "front" else 0.7)
        return stripe if striped and side != "bottom" else tone(coat, 0.8 if side == "top" else 0)
    fur, pale, dark = plain(coat, 0.3), plain(light, 0.25), plain(stripe, 0.2)
    parts = [((-2.5, -2, -1.8), (5, 4.2, 4), skin), ((-2, 0.9, -2.4), (1.7, 0.9, 0.8), fur), ((0.3, 0.9, -2.4), (1.7, 0.9, 0.8), fur),
             ((-0.7, -0.4, -3), (1.4, 1.8, 1.4), fur), ((-1.6, -1.7, -3.3), (3.2, 1.5, 1.7), pale), ((-0.7, -0.5, -3.6), (1.4, 0.8, 0.6), dark),
             ((-1.3, -2.5, -2.6), (2.6, 0.9, 2), plain(WINE, 0.2)), ((-1.4, -3.3, -3), (2.8, 0.9, 3), pale),
             ((-1.5, -2.7, -3.2), (0.6, 1.2, 0.6), plain(IVORY, 0.1)), ((0.9, -2.7, -3.2), (0.6, 1.2, 0.6), plain(IVORY, 0.1)),
             ((-2.9, 1.7, -0.6), (1.5, 1.6, 1), by_side(fur, front=dark)), ((1.4, 1.7, -0.6), (1.5, 1.6, 1), by_side(fur, front=dark)),
             ((-3.2, -2.5, -1.3), (0.9, 3.1, 2), pale), ((2.3, -2.5, -1.3), (0.9, 3.1, 2), pale),
             ((-1.9, 0.1, -2.1), (1.1, 0.8, 0.5), plain(eye, 0.1)), ((0.8, 0.1, -2.1), (1.1, 0.8, 0.5), plain(eye, 0.1))]
    return [Box(part, tuple(a + c * k for a, c in zip(at, low)), tuple(c * k for c in size), paint, turn, at) for low, size, paint in parts]


def crop(colour, heights=(2.4, 1.7, 2.8, 2)):
    """Short thick hair that stands up."""
    s = strands(colour)
    out = [Box("head", (-4.4, 30.4, -4.4), (8.8, 2, 8.8), s), Box("head", (-4.4, 25.2, 0.6), (8.8, 5.4, 3.8), s),
           Box("head", (-4.5, 26.2, -2.4), (0.7, 4.6, 3.4), s), Box("head", (3.8, 26.2, -2.4), (0.7, 4.6, 3.4), s)]
    for row, z in enumerate((-4, -1.2, 1.6)):
        for i, x in enumerate((-4.2, -2.1, 0, 2.1)):
            tall = heights[(i + row) % 4]
            out.append(Box("head", (x, 31.4, z), (2.1, tall, 2.3), strands(colour, i + row), (24, 0, 7 - i * 4.6), (x + 1, 31.6, z + 1)))
    return out


def legs(colour, wraps, boot):
    """Wide trousers tucked in bands, on heavy boots."""
    out = []
    for leg, x, s in LEGS:
        low = x - 1.3 if s < 0 else x + 0.1
        out += [Box(leg, (low, 5.2, -3.2), (5.2, 6.9, 6.4), cloth(colour, 0.9, 4 + s)), Box(leg, (low + 0.4, 4.4, -2.7), (4.4, 1, 5.4), cloth(tone(colour, -1), 0.6)),
                Box(leg, (low + 0.35, 0, -2.8), (4.5, 2.4, 5.4), plain(boot, 0.3)), Box(leg, (low + 0.5, 0, -3.9), (4.2, 1.6, 1.3), plain(tone(boot, 0.9), 0.3))]
        for i, lean in enumerate((4, -4)):
            out.append(Box(leg, (low + 0.45, 2.3 + i * 1.1, -2.5), (4.3, 1.2, 5), plain(tone(wraps, -0.8 * i), 0.25), (0, 0, lean)))
    return out


def shirt(colour, tails=3.6):
    """The shirt under the vest, its collar open on the neck, and its short tails."""
    line = plain(tone(colour, -2.4), 0.2)
    return [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(colour, 0.6)), Box("body", (-1.6, 21.9, -2.5), (3.2, 2.3, 0.4), plain(TAN, 0.15)),
            bar("body", (2, 24.3, -2.6), (-0.5, 20.4, -2.7), 0.9, line), bar("body", (-2, 24.3, -2.55), (0.3, 20.8, -2.65), 0.9, line),
            Box("body", (-4.7, 12.4 - tails, -3.1), (9.4, tails, 0.5), cloth(colour, 0.9, 1), (6, 0, 0), (0, 12.4, -2.8)),
            Box("body", (-4.7, 12.4 - tails, 2.6), (9.4, tails, 0.5), cloth(colour, 0.9, 2), (-6, 0, 0), (0, 12.4, 2.8))]


def claws(z, colour, top=21.4, low=15.4):
    """Five cuts on the back, the mark of the family."""
    return [bar("body", (3.7 - i * 1.6, top - abs(i - 2) * 0.7, z), (2.3 - i * 1.6, low + abs(i - 2) * 0.7, z), 0.62, plain(colour, 0.3)) for i in range(5)]


def rolls(part, x, z, wide, deep, tops, colour):
    """Padded cloth: thick rolls one above the other."""
    return [Box(part, (x, y, z), (wide, 2.45, deep), cloth(tone(colour, 0.5 * (i % 2)), 0.35, i)) for i, y in enumerate(tops)]


def disciple():
    out = body(cloth(WOOL, 0.4), TAN) + crop(HAIR) + shirt(tone(WOOL, 1.4)) + legs(tone(WOOL, -0.6), tone(CREAM, -1.5), LEATHER)
    tops = (14.3, 16.8, 19.3, 21.8)
    seam = plain(COAL, 0.2)
    out += rolls("body", -4.95, -3.3, 2.7, 1.1, tops, BRICK) + rolls("body", 2.25, -3.3, 2.7, 1.1, tops, BRICK) + rolls("body", -4.95, 2.2, 9.9, 1.1, tops, BRICK)
    out += [Box("body", (-2.4, 14.2, -3.45), (0.6, 10.1, 1.2), seam), Box("body", (1.8, 14.2, -3.45), (0.6, 10.1, 1.2), seam),
            Box("body", (-4.95, 23.9, -3.3), (2.7, 0.8, 6.6), plain(BRICK, 0.4)), Box("body", (2.25, 23.9, -3.3), (2.7, 0.8, 6.6), plain(BRICK, 0.4)),
            Box("body", (-3, 23.6, 2.5), (6, 1.5, 1), seam)]
    out += claws(3.35, TIGER)
    # the wide sash, knotted in the middle
    black = plain(COAL, 0.3)
    out += [Box("body", (-5.1, 11.5, -3.45), (10.2, 1.7, 6.9), black, (0, 0, 2)), Box("body", (-5, 12.9, -3.35), (10, 1.6, 6.7), plain(tone(COAL, 1), 0.3), (0, 0, -2)),
            Box("body", (-1.2, 11.8, -4.5), (2.4, 2.4, 1.4), black, (0, 0, 45)),
            Box("body", (-2, 5.4, -4.3), (1.7, 6.8, 0.5), edged(cloth(COAL, 0.9, 1), TIGER, 1), (5, 0, -7), (0, 12.4, -4)), Box("body", (0.3, 6.6, -4.3), (1.7, 5.6, 0.5), edged(cloth(COAL, 0.9, 2), TIGER, 1), (5, 0, 8), (0, 12.4, -4))]
    for arm, x, s in ARMS:
        sleeve = tone(WOOL, 1.4)
        out += [Box(arm, (x - 0.4, 18.4, -2.4), (4.8, 5.4, 4.8), cloth(sleeve, 0.7, 3 + s)), Box(arm, (x - 0.85 if s < 0 else x + 0.15, 17.2, -2.8), (4.7, 2, 5.6), plain(tone(sleeve, 1), 0.25)),
                Box(arm, (x - 0.6, 22.2, -2.9), (5.2, 2.4, 5.8), cloth(BRICK, 0.35, 1), (0, 0, -s * 8), (x + 2, 24, 0)),
                Box(arm, (x - 0.45, 13.4, -2.45), (4.9, 2.3, 4.9), plain(LEATHER, 0.35)), Box(arm, (x - 0.6, 14.2, -2.6), (5.2, 0.6, 5.2), plain(BRONZE, 0.3))]
    # the headband and its two ends
    red = plain(tone(BRICK, 0.8), 0.3)
    out += [Box("head", (-4.7, 29.2, -4.75), (9.4, 1.6, 9.5), red), Box("head", (-0.9, 29.1, 4.5), (1.8, 1.8, 0.9), red, (0, 0, 45)),
            Box("head", (-1.9, 24, 4.9), (1.3, 5.6, 0.4), cloth(tone(BRICK, 0.8), 0.8, 1), (-9, 0, -12), (0, 29.8, 5)), Box("head", (0.5, 25.2, 4.9), (1.3, 4.6, 0.4), cloth(tone(BRICK, 0.8), 0.8, 2), (-9, 0, 14), (0, 29.8, 5))]
    return out


def rivets(points, colour=BRONZE):
    return [Box("body", (x - 0.45, y - 0.45, z - 0.35), (0.9, 0.9, 0.7), plain(tone(colour, 1), 0.2)) for x, y, z in points]


def greaves(metal):
    out = []
    for leg, x, s in LEGS:
        low = x - 0.6 if s < 0 else x + 0.05
        out += [Box(leg, (low, 0, -2.6), (4.55, 7, 5.2), plain(COAL, 0.25)), Box(leg, (low + 0.35, 1.4, -3.2), (3.8, 5.2, 0.9), edged(plain(metal, 0.4), tone(metal, 2), 1, ("top",))),
                Box(leg, (low + 1.55, 1.8, -3.6), (1.4, 6, 0.6), plain(tone(metal, 1.4), 0.3)), Box(leg, (low + 0.3, 0, -3.7), (3.9, 1.6, 1.3), plain(tone(COAL, 1.2), 0.3)),
                Box(leg, (low - 0.1, 4.6, -2.75), (4.75, 0.9, 5.5), plain(LEATHER, 0.3))]
    return out


def coat(colour, trim, long, seed=0):
    """The long coat without sleeves: open chest, thick pleats on the sides, two free panels behind."""
    side = lambda s: cloth(colour, 0.6, seed + s)
    out = [Box("body", (-5, 12.6, -3.1), (2.8, 11.8, 0.9), edged(side(1), trim, 1, ("end",))), Box("body", (2.2, 12.6, -3.1), (2.8, 11.8, 0.9), edged(side(2), trim, 1, ("start",))),
           Box("body", (-5, 12.6, 2.2), (10, 11.8, 0.9), side(3)), Box("body", (-5, 12.6, -2.4), (0.6, 7.2, 4.8), side(4)), Box("body", (4.4, 12.6, -2.4), (0.6, 7.2, 4.8), side(5)),
           Box("body", (-5, 23.8, -3.1), (2.8, 0.8, 6.2), side(6)), Box("body", (2.2, 23.8, -3.1), (2.8, 0.8, 6.2), side(7))]
    w = 13
    hem = lambda paint, *on: edged(paint, trim, 1, ("bottom",) + on)
    out += [Box("body", (-5.3, w - long, -3.3), (4, long, 0.7), hem(cloth(colour, 0.8, 8), "end"), (9, 0, -6), (-3.4, w, -3)), Box("body", (1.3, w - long, -3.3), (4, long, 0.7), hem(cloth(colour, 0.8, 9), "start"), (9, 0, 6), (3.4, w, -3)),
            Box("body", (-5.2, w - long, 2.7), (5, long, 0.7), hem(cloth(colour, 0.8, 10)), (-13, 0, -3), (-3, w, 3)), Box("body", (0.2, w - long, 2.7), (5, long, 0.7), hem(cloth(colour, 0.8, 11)), (-13, 0, 3), (3, w, 3))]
    for s in (-1, 1):
        for i, z in enumerate((-2.7, -0.95, 0.8)):
            out.append(Box("body", (s * 5.1 - 0.6, w - long, z), (1.2, long, 1.8), hem(cloth(tone(colour, -0.9 * (i % 2)), 0.5, i)), (8 - 8 * i, 0, s * (11 - 3 * (i % 2))), (s * 4.7, w, z + 0.9)))
    return out


def expert():
    out = body(cloth(COAL, 0.4), TAN) + shirt(WOOL, 2) + greaves(BRONZE) + coat(WINE, BRONZE, 10.6)
    out += rivets([(s * 3.9, y, -3.2) for s in (-1, 1) for y in (15.6, 18, 20.4)] + [(x, y, 3.4) for y in (14.6, 21) for x in (-3.8, -1.3, 1.3, 3.8)])
    out += claws(3.3, BRONZE, 20, 15.6)
    # the belt and its tiger
    out += [Box("body", (-5.3, 11.6, -3.6), (10.6, 2.6, 7.2), edged(plain(COAL, 0.3), BRONZE, 0.9, ("top", "bottom")))] + tiger("body", (0, 12.9, -3.7), 0.78, coat=tone(BRONZE, 0.7), stripe=LEATHER, light=tone(BRONZE, 2.4))
    # the collar of striped fur
    out += [Box("body", (-5.2, 22.9, 1.9), (10.4, 3, 2.4), lobes(collar(), 5, 1.4), (-8, 0, 0)), Box("body", (-5.4, 22.8, -3.4), (2.6, 2.7, 6.2), lobes(collar(1), 3, 1.4), (0, 0, 9)), Box("body", (2.8, 22.8, -3.4), (2.6, 2.7, 6.2), lobes(collar(1), 3, 1.4), (0, 0, -9)),
            Box("body", (-4.8, 17.6, -4.1), (2, 6.4, 1.1), lobes(pelt(0), 1, 1.4), (0, 0, 8)), Box("body", (2.8, 17.6, -4.1), (2, 6.4, 1.1), lobes(pelt(0), 1, 1.4), (0, 0, -8))]
    # the big plates of the left shoulder
    for i, (y, reach) in enumerate(((23, 3.6), (20.7, 3.3), (18.5, 3))):
        out += [Box("left_arm", (4.2, y, -reach), (5.4, 2.2, reach * 2), edged(plain(tone(BRONZE, -0.5 * i), 0.45), tone(BRONZE, 2.2), 1), (0, 0, -10 - i * 5), (4.6, y + 2, 0)),
                Box("left_arm", (8.7, y + 0.2, -0.8), (1.7, 1.3, 1.6), plain(tone(BRONZE, 1.6), 0.3), (0, 0, -10 - i * 5), (4.6, y + 2, 0))]
    out += [Box("left_arm", (4.3, 24.8, -2.9), (4.3, 1.1, 5.8), plain(tone(BRONZE, 0.8), 0.4), (0, 0, -10), (4.6, 25, 0)),
            Box("left_arm", (3.6, 17, -2.4), (4.8, 7, 4.8), cloth(WOOL, 0.6, 3)), Box("left_arm", (3.5, 13.2, -2.5), (5, 4.2, 5), edged(plain(LEATHER, 0.35), BRONZE, 0.9, ("top", "bottom")))]
    # the right arm is bare, bound in leather up to the elbow
    for i in range(5):
        out.append(Box("right_arm", (-8.4, 13 + i * 1.15, -2.4), (4.8, 1.05, 4.8), plain(tone(LEATHER, 1.2 * (i % 2)), 0.25), (0, 0, 5 if i % 2 else -5)))
    out += [Box("right_arm", (-8.35, 21.4, -2.35), (4.7, 0.9, 4.7), plain(LEATHER, 0.3)), Box("right_arm", (-8.35, 23.7, -2.4), (4.7, 0.7, 4.8), plain(WINE, 0.3))]
    # hair pulled up in a ring, which bursts in a short mane
    s = strands(HAIR)
    out += [Box("head", (-4.4, 29.8, -4.4), (8.8, 2.6, 8.8), s), Box("head", (-4.4, 25.2, 0.6), (8.8, 5.4, 3.8), s), Box("head", (-4.5, 25.4, -2.2), (0.7, 5, 3), s), Box("head", (3.8, 25.4, -2.2), (0.7, 5, 3), s),
            Box("head", (-1.9, 32, 0.4), (3.8, 1.7, 3.8), plain(BRONZE, 0.4))]
    for i, (x, turn, tall) in enumerate(((0, (-14, 0, 0), 4.6), (-1.4, (-6, 0, 24), 4), (1.4, (-6, 0, -24), 4), (0, (34, 0, 0), 5.2), (-1.5, (40, 0, 22), 4.6), (1.5, (40, 0, -22), 4.6), (0, (72, 0, 0), 6))):
        out.append(Box("head", (x - 0.9, 33.2, 1.4), (1.8, tall, 1.8), strands(HAIR, i), turn, (x * 0.4, 33.2, 2.3)))
    # a short beard
    out += [Box("head", (-3.9, 23.7, -4.5), (7.8, 1.3, 1.2), s), Box("head", (-4.3, 23.9, -4.2), (0.8, 2.8, 2.6), s), Box("head", (3.5, 23.9, -4.2), (0.8, 2.8, 2.6), s)]
    return out


def master():
    out = body(cloth(COAL, 0.4), TAN, eyes="#8A4A12") + shirt(BRICK, 5) + greaves(IRON) + coat(COAL, BRICK, 11.4, 3)
    # two rows of bronze plates on the belly
    for row, (y, z) in enumerate(((14.6, -3.8), (17, -3.5))):
        for i in range(4):
            out.append(Box("body", (-4 + i * 2, y, z), (1.9, 2.7, 0.8), edged(plain(tone(BRONZE, 0.5 * ((i + row) % 2)), 0.3), tone(BRONZE, 2.2), 1), (-5, 0, 0)))
    # the great belt with its iron ring
    out += [Box("body", (-5.6, 10.9, -3.9), (11.2, 3.6, 7.8), edged(plain(LEATHER, 0.35), BRONZE, 1, ("top", "bottom")))]
    ring = [(0, 2), (1.42, 1.42), (2, 0), (1.42, -1.42), (0, -2), (-1.42, -1.42), (-2, 0), (-1.42, 1.42)]
    out += [bar("body", (a[0], 12.6 + a[1], -4.5), (b[0], 12.6 + b[1], -4.5), 0.95, plain(tone(BRONZE, 1.6), 0.3)) for a, b in zip(ring, ring[1:] + ring[:1])]
    out += [Box("body", (-1.7, 3.2, -4.6), (3.4, 7.8, 0.5), lobes(edged(pelt(1), BRONZE, 1, ("top",)), 1, 1.4), (5, 0, 0), (0, 11, -4.4))]
    out += rivets([(s * 4.2, 12.7, -4) for s in (-1, 1)] + [(x, 12.7, 4) for x in (-4, -1.4, 1.4, 4)])
    # the torn cape under the skin
    out += [Box("body", (-6.4, 7.4, 3.9), (6.5, 16, 0.5), lobes(cloth(WINE, 1, 3), 2, 3.4), (-9, 0, -4), (0, 23.4, 4)), Box("body", (-0.1, 6.2, 3.9), (6.5, 17.2, 0.5), lobes(cloth(WINE, 1, 5), 3, 4), (-9, 0, 4), (0, 23.4, 4))]
    # the skin of the tiger: back, shoulders, paws and tail
    out += [Box("body", (-4.9, 11.6, 4.5), (9.8, 12.6, 0.9), lobes(pelt(0), 3, 1.8), (-11, 0, 0), (0, 24, 4.8)), Box("body", (-6.2, 23.2, 1.4), (12.4, 2.4, 3.6), collar(1), (-6, 0, 0)),
            Box("body", (-8.7, 23.5, -3.4), (4.6, 1.6, 7), pelt(1), (0, 0, 11)), Box("body", (-9, 19.6, -2.6), (1, 4.6, 5.4), lobes(pelt(0), 2, 1.6), (0, 0, -7))]
    out += [Box("body", (-4.9, 17.4, -4.3), (2.4, 7, 1), pelt(1), (0, 0, 7)), Box("body", (2.3, 18.4, -4.3), (2.4, 6, 1), pelt(0), (0, 0, -7))]
    for x, y in ((-3.9, 15.8), (3.7, 16.8)):
        out += [Box("body", (x - 1.5, y, -4.8), (3, 2.2, 1.6), plain(TIGER, 0.3))] + [Box("body", (x - 1.35 + i, y - 0.6, -5), (0.7, 1.2, 0.7), plain(IVORY, 0.1)) for i in range(3)]
    line = [(0, 13.4, 6.9), (0.1, 11, 7.6), (0.4, 8.6, 8.2), (1, 6.4, 8.8), (2, 4.6, 9.4)]
    out += [bar("body", a, b, 1.5, plain(STRIPE if i % 2 else TIGER, 0.3)) for i, (a, b) in enumerate(zip(line, line[1:]))]
    out += tiger("left_arm", (7.7, 24.6, -1.2), 1.25, (6, -16, -6))
    # massive forearms ringed with iron
    for arm, x, s in ARMS:
        out += [Box(arm, (x - 0.4, 17.6, -2.4), (4.8, 6.7, 4.8), cloth(BRICK, 0.7, 3 + s)), Box(arm, (x - 0.9, 13, -2.9), (5.8, 5.4, 5.8), plain(COAL, 0.3))]
        out += [Box(arm, (x - 1.1, y, -3.1), (6.2, 0.9, 6.2), plain(tone(IRON, 1 + 0.8 * (i % 2)), 0.3)) for i, y in enumerate((13, 15.2, 17.4))]
        edge = x - 1.4 if s < 0 else x + 4.4
        out += [Box(arm, (edge, y, -0.7), (1, 1.2, 1.4), plain(BRONZE, 0.3)) for y in (14, 16.2)]
    # the mane
    s = strands(HAIR)
    out += [Box("head", (-4.6, 29.9, -4.6), (9.2, 2.8, 9.2), s), Box("head", (-4.8, 23, 0.4), (9.6, 7.4, 4.4), s), Box("head", (-5.2, 17.8, 3.4), (10.4, 9, 2.2), lobes(strands(HAIR, 1), 4, 2.6), (9, 0, 0), (0, 26, 4.4))]
    for sx in (-1, 1):
        out += [Box("head", (sx * 4.7 - 0.6, 22.6, -3), (1.2, 8, 4), s, (0, 0, sx * 7), (sx * 4.7, 30.6, -1)), Box("head", (sx * 5.2 - 0.6, 21.4, 0.4), (1.2, 8.4, 3.4), strands(HAIR, 2), (0, 0, sx * 14), (sx * 4.7, 30, 1))]
    for i, (x, tall) in enumerate(((-4.4, 2.6), (-2.6, 3.4), (0.8, 3.4), (2.6, 2.6))):
        out.append(Box("head", (x, 31.2, -4.6), (1.8, tall, 4.4), strands(HAIR, i), (30, 0, 8 - i * 5), (x + 0.9, 31.6, -4)))
    out += [Box("head", (-1.6, 32.4, 0.6), (3.2, 1.6, 3.2), plain(tone(BRONZE, 1), 0.4))] + tail("head", [(0, 33.4, 2.2), (0, 35.8, 3), (0, 36, 5), (0, 33, 6.6), (0, 28.4, 7)], 2.8, HAIR)
    # the beard, its braid held by a ring
    out += [Box("head", (-4.4, 22.6, -4.9), (8.8, 2.8, 1.7), lobes(s, 4, 1.4)), Box("head", (-4.6, 23.6, -4.4), (0.9, 4.4, 3), s), Box("head", (3.7, 23.6, -4.4), (0.9, 4.4, 3), s), Box("head", (-2.4, 25.4, -4.9), (2.3, 0.8, 0.9), s, (0, 0, 9)), Box("head", (0.1, 25.4, -4.9), (2.3, 0.8, 0.9), s, (0, 0, -9)),
            Box("head", (-1.5, 19.8, -5.1), (3, 3.4, 1.6), strands(HAIR, 3)), Box("head", (-1.2, 19.2, -5.3), (2.4, 1, 2), plain(tone(BRONZE, 1.4), 0.3)), Box("head", (-0.9, 17.4, -5), (1.8, 2, 1.4), lobes(strands(HAIR, 3), 2, 1))]
    return out


FROST, NIGHT, GOLD, STEEL, SILVER, ICE = (rgb(c) for c in ("#ECEAE6", "#24232B", "#D6A445", "#2E2D35", "#B9B6B6", "#8FE6FF"))


def white_pelt(seed=0):
    return pelt(seed, FROST, NIGHT)


def scarred(u, v, w, h, side):
    """A bare chest: its muscles, and the four cuts a tiger left there."""
    if side == "front":
        if int(u + v * 0.55) % 3 == 0 and 3 < u + v * 0.55 < 10 and 2 < v < 9:
            return tone(rgb("#B4553F"), 0.6)
        if int(v) == 4 and u != w / 2 or int(u) == 4 and v > 5 or int(v) in (7, 9) and 2 < u < 6:
            return tone(TAN, -1.8)
    return tone(TAN, 0.4 if side == "top" else -0.2)


def crown(u, v, w, h, side):
    """The top of its head: stripes that come from the sides and point at the middle, as on a real one."""
    if side == "bottom":
        return tone(NIGHT, 0)
    if side == "front":
        far = abs(u - w / 2)
        return NIGHT if v < h * 0.3 and (far < 0.6 or int(v) == 1 and far < 2.6) else tone(FROST, 0.2)
    far, row = abs(u - w / 2) / (w / 2), int(v)
    if side in ("left", "right"):
        return NIGHT if int(u + v * 0.5) % 3 == 1 and v > 1 else tone(FROST, 0)
    return NIGHT if row % 3 == 1 and far > 0.28 or row % 3 == 2 and far > 0.75 else tone(FROST, 0.5)


def hood():
    """The upper half of the white tiger, worn as a helmet: its fangs hang over his brow."""
    k, at = 1.8, (0, 34.2, -0.2)
    head = tiger("head", at, k, coat=FROST, stripe=NIGHT, light=tone(FROST, 1), eye=ICE)
    out = head[:6] + head[10:]                              # without its lower jaw
    out[0].paint = crown
    for eye in out[-2:]:
        eye.glow = True
    fang = plain(IVORY, 0.1)
    out += [Box("head", (s * 3.5 - 0.55, 28.6, -5.6), (1.1, 2.6, 1.1), fang) for s in (-1, 1)] + [Box("head", (s * 3.5 - 0.3, 27.7, -5.4), (0.6, 1, 0.7), fang) for s in (-1, 1)]
    out += [Box("head", (x, 30.4, -5.9), (0.7, 0.9, 0.7), fang) for x in (-1.9, -0.9, 0.2, 1.2)]
    # the skin of its neck falls behind him
    out += [Box("head", (-5.4, 22.6, 3.9), (10.8, 11.4, 1.4), lobes(white_pelt(2), 4, 1.6), (-6, 0, 0), (0, 31, 4.4))]
    out += [Box("head", (s * 5.3 - 0.6, 23, -1.6), (1.2, 8, 6), lobes(white_pelt(1), 2, 2), (0, 0, s * 9), (s * 5, 31, 0)) for s in (-1, 1)]
    # a golden stone on its brow
    out += [Box("head", (-0.8, 36.9, -5), (1.6, 1.6, 1.8), plain(GOLD, 0.3), (0, 0, 45))]
    return out


def leader():
    """The White Tiger: he wears the one he killed, down to the ground."""
    out = body(cloth(COAL, 0.4), TAN, eyes="#2F8FB5", brow="#D8D5D2")
    out[1].paint = scarred
    out += greaves(STEEL) + coat(COAL, GOLD, 12, 3)
    # the great belt, and a tiger of gold that bites it
    out += [Box("body", (-5.7, 10.8, -4), (11.4, 3.8, 8), edged(plain(BRICK, 0.35), GOLD, 1, ("top", "bottom")))] + tiger("body", (0, 12.9, -4.3), 0.95, coat=GOLD, stripe=LEATHER, light=tone(GOLD, 2), eye=ICE)
    out += [Box("body", (-1.9, 1.6, -4.9), (3.8, 9, 0.6), lobes(edged(white_pelt(1), GOLD, 1, ("top",)), 1, 1.6), (6, 0, 0), (0, 10.6, -4.6))]
    out += rivets([(s * 4.3, 12.7, -4.1) for s in (-1, 1)] + [(x, 12.7, 4.1) for x in (-4, -1.4, 1.4, 4)], GOLD)
    # the red cape, torn, then the white skin over it
    out += [Box("body", (-7.4, 1.8, 4.6), (7.5, 21.8, 0.5), lobes(cloth(BRICK, 1, 3), 2, 4), (-11, 0, -5), (0, 23.6, 4.6)), Box("body", (-0.1, 1.2, 4.6), (7.5, 22.4, 0.5), lobes(cloth(BRICK, 1, 5), 3, 4.6), (-11, 0, 5), (0, 23.6, 4.6)),
            Box("body", (-5.8, 6.6, 5.4), (11.6, 17.6, 1), lobes(white_pelt(0), 3, 2.6), (-12, 0, 0), (0, 24, 5.4))]
    out += [Box("body", (-6.6, 23, 1.2), (13.2, 2.8, 4.2), white_pelt(1), (-6, 0, 0))]
    line = [(0, 8.6, 9), (0.3, 6.2, 10), (1, 4.3, 11), (2.2, 3.1, 12), (3.8, 2.8, 12.8), (5.3, 3.5, 13.3)]
    # each part of the tail goes a little into the next one, or the bends would be open
    longer = lambda a, b: tuple(q + (q - p) * 0.22 for p, q in zip(a, b))
    out += [bar("body", longer(b, a), longer(a, b), 1.7 - 0.02 * i, plain(NIGHT if i % 2 else FROST, 0.3)) for i, (a, b) in enumerate(zip(line, line[1:]))]
    # its fore paws are tied on his chest
    for s, y in ((-1, 16.6), (1, 17.4)):
        x = s * 4.5
        out += [Box("body", (x - 1.3, y + 1.4, -4.5), (2.6, 23.6 - y, 1.1), white_pelt(s + 1), (0, 0, -s * 6), (x, 24, -4)), Box("body", (x - 1.7, y - 0.6, -5.2), (3.4, 2.5, 1.9), plain(FROST, 0.3))]
        out += [Box("body", (x - 1.5 + i * 1.1, y - 1.5, -5.4), (0.8, 1.5, 0.8), plain(NIGHT, 0.15)) for i in range(3)]
    for arm, x, s in ARMS:
        m = x + 2
        # black plates edged with gold, the highest one raised like a wing
        for i, (y, reach, lean) in enumerate(((23.2, 3.9, 16), (20.8, 3.5, 13), (18.7, 3.2, 10))):
            low = m - 3.6 if s < 0 else m - 2.4
            out.append(Box(arm, (low, y, -reach), (6, 2.4, reach * 2), edged(plain(tone(STEEL, 0.7 * i), 0.4), GOLD, 0.9), (0, 0, -s * lean), (m - s * 1.6, y + 2, 0)))
            out.append(Box(arm, (m + s * 3.6 - 0.8, y + 0.4 + 0.5 * (2 - i), -0.9), (1.6, 1.4, 1.8), plain(GOLD, 0.3), (0, 0, -s * lean), (m - s * 1.6, y + 2, 0)))
        out += [bar(arm, (m + s * 1.6, 25.4, z), (m + s * 4.6, 28.4 - abs(z) * 0.5, z * 1.3), 1.1, plain(IVORY, 0.2)) for z in (-2, 0, 2)]
        # bare arms, then bracers with the claws of the beast
        out += [Box(arm, (x - 0.9, 12.9, -2.9), (5.8, 5, 5.8), edged(plain(COAL, 0.3), GOLD, 0.8, ("top", "bottom")))] + [Box(arm, (x - 1.1, 15, -3.1), (6.2, 0.8, 6.2), plain(GOLD, 0.3))]
        out += [bar(arm, (m + s * 2.8, 17.4, z), (m + s * 4.9, 13.2, z), 0.8, plain(IVORY, 0.15)) for z in (-1.7, 0, 1.7)]
    # silver hair under the hood, and a beard in two braids
    s0 = strands(SILVER)
    out += hood() + [Box("head", (-4.5, 23.6, 1), (9, 6.6, 3.4), s0)]
    for s in (-1, 1):
        out += [Box("head", (s * 4.5 - 0.5, 21.4, -4.3), (1, 7.6, 2.6), s0, (0, 0, s * 4), (s * 4.5, 29, -3)), Box("head", (s * 1.4 - 1.3, 25.1, -4.9), (2.6, 0.9, 1), s0, (0, 0, -s * 13))]
        out += [Box("head", (s * 1.3 - 0.75, 20.4, -5.3), (1.5, 2.6, 1.4), strands(SILVER, 2 + s), (0, 0, s * 5)), Box("head", (s * 1.4 - 0.9, 19.8, -5.5), (1.8, 0.9, 1.8), plain(GOLD, 0.3), own=True), Box("head", (s * 1.4 - 0.55, 18.4, -5.2), (1.1, 1.6, 1.2), strands(SILVER, 3))]
    out += [Box("head", (-4.3, 22.6, -4.9), (8.6, 2.6, 1.6), lobes(s0, 4, 1.2))]
    # an old cut across his left eye
    out += [Box("head", (1.7, 25.6, -4.12), (0.6, 4, 0.2), plain(rgb("#B4553F"), 0.2), (0, 0, -12))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master, "leader": leader}
