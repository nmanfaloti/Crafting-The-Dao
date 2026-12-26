"""The Tang clan of Sichuan: viper green, old bronze, a violet for the poison; nothing is even, everything hides a needle."""
import math

from people import body, strands, tail
from tailor import Box, bar, by_side, cloth, edged, over, plain, rgb, sketch, tone

VIPER, LEAF, SAGE, LACQUER = (rgb(c) for c in ("#2F7350", "#86C98A", "#D3DEC3", "#24272A"))
DEEP = rgb("#1F5A41")
BRONZE, VIOLET, TAN, NEEDLE, JADE = (rgb(c) for c in ("#B88A45", "#7E479C", "#C2A273", "#DCE3E6", "#BFE8CC"))
HAIR, SILVER_HAIR, PALE = rgb("#2B2A26"), rgb("#B4BFB8"), rgb("#EBCBB0")
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
LEGS = (("right_leg", -3.9, 0), ("left_leg", -0.1, 0.12))

# the name of the clan, as on its gate
TANG = ["....g....",
        ".ggggggg.",
        ".g..g..g.",
        ".ggggggg.",
        ".g..g....",
        ".ggggggg.",
        ".g.g..g..",
        "g..g..g..",
        "g..gggg.."]


def swept(colour, seed=0):
    """Hair combed to one side: the forehead is bare on the right, a long lock falls on the left."""
    s = strands(colour, seed)
    out = [Box("head", (-4.4, 30.4, -4.4), (8.8, 2, 8.8), s), Box("head", (-4.4, 24.6, 1), (8.8, 6, 3.4), s),
           Box("head", (-4.4, 26.6, -1.4), (0.6, 4, 2.6), s), Box("head", (3.8, 26, -1.4), (0.6, 4.6, 2.6), s),
           Box("head", (3.8, 23.4, -4.4), (0.8, 7.4, 1.7), s, (0, 0, 4), (4.2, 30.6, -3.6))]
    for i, long in enumerate((1.2, 1.5, 1.9, 2.4, 2.9, 3.8)):
        x = -4.1 + i * 1.35
        out.append(Box("head", (x, 31.4 - long, -4.85), (1.5, long, 0.6), s, (0, 0, 14), (x + 0.7, 31.4, -4.5)))
    return out


def pointed(inner, deep, trim=None):
    """A panel that ends in a point, with an edge that follows it."""
    def paint(u, v, w, h, side):
        if side == "bottom":
            return None
        end = h - deep * abs(2 * u / w - 1) if side in ("front", "back") else h - deep
        if v > end:
            return None
        if trim is not None and v > end - 1.3:
            return trim
        return inner(u, v, w, h, side)
    return paint


def boots(high, trousers, wide=0.0):
    """Soft boots; the trousers puff above them."""
    out = []
    dark = plain(LACQUER, 0.25)
    for leg, x, gap in LEGS:
        x += gap
        low = x - 0.2 - (wide if leg == "right_leg" else 0)
        out += [Box(leg, (low, high - 0.4, -2.2 - wide / 2), (4.2 + wide, 12.4 - high, 4.4 + wide), cloth(trousers, 0.8, 5)), Box(leg, (x - 0.3, 0, -2.3), (4.4, high, 4.6), dark),
                Box(leg, (x + 0.1, 0, -3.3), (3.6, 1.4, 1.2), dark), Box(leg, (x - 0.42, high - 1, -2.45), (4.6, 0.9, 4.9), plain(TAN, 0.3)),
                Box(leg, (x - 0.42, high - 2.6, -2.45), (4.6, 0.6, 4.9), plain(TAN, 0.3))]
    return out


def glove(arm, x, high=5):
    """A long glove of thin leather, folded at the top."""
    skin = plain(TAN, 0.3)
    return [Box(arm, (x - 0.2, 11.75, -2.2), (4.4, high, 4.4), skin), Box(arm, (x - 0.5, 11 + high, -2.5), (5, 1.1, 5), plain(tone(TAN, 1.2), 0.3)),
            Box(arm, (x - 0.32, 13.4, -2.32), (4.64, 0.5, 4.64), plain(tone(TAN, -2.2), 0.2))]


def vial(at, colour, lean):
    """A little bottle, full, with its cork."""
    x, y, z = at
    turn, around = (0, 0, lean), (x, y, z)
    return [Box("body", (x - 0.75, y - 2.2, z - 1.1), (1.5, 2.2, 1.4), over(plain(colour, 0.2), ("front", {(0, 0): tone(colour, 3.5)})), turn, around),
            Box("body", (x - 0.45, y, z - 0.8), (0.9, 0.6, 0.9), plain(tone(colour, 2.5), 0.2), turn, around), Box("body", (x - 0.55, y + 0.5, z - 0.9), (1.1, 0.7, 1.1), plain(BRONZE, 0.3), turn, around)]


def dagger(hand, point):
    """A dagger in its sheath, in the back."""
    at = lambda k: tuple(a + (b - a) * k for a, b in zip(hand, point))
    return [bar("body", hand, at(0.3), 0.75, plain(TAN, 0.8)), bar("body", at(-0.08), at(0), 1.1, plain(BRONZE, 0.3)), bar("body", at(0.3), at(0.37), 1.9, plain(BRONZE, 0.4)),
            bar("body", at(0.37), at(0.93), 1.25, plain(tone(LACQUER, 1), 0.3)), bar("body", at(0.93), point, 1.35, plain(BRONZE, 0.3))]


def needle(part, a, b, thick=0.34):
    return bar(part, a, b, thick, plain(NEEDLE, 0.2))


def disciple():
    out = body(cloth(LACQUER, 0.3), eyes="#35543F") + swept(HAIR) + boots(4.4, tone(LACQUER, 1.4), 0.5)
    green = cloth(VIPER, 0.6)
    # the short tunic, closed on the left side by three buttons
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), green), Box("body", (-4.4, 12.4, -2.75), (7.2, 11.4, 0.6), edged(cloth(VIPER, 0.6, 2), LEAF, 1, ("end",)))]
    out += [Box("body", (2.1, y, -3.15), (1.5, 0.9, 0.6), plain(BRONZE, 0.3)) for y in (21.2, 18.4, 15.6)]
    # its hem is cut askew: long on the left, short on the right
    out += [Box("body", (0, 4.4, -2.9), (4.8, 8.4, 0.5), pointed(cloth(VIPER, 0.8, 3), 2.6, LEAF), (7, 0, 5), (2.6, 12.8, -2.6)),
            Box("body", (-4.7, 7.4, -2.75), (4.9, 5.4, 0.5), edged(cloth(VIPER, 0.8, 4), LEAF, 1), (7, 0, -3), (-2.4, 12.8, -2.5)),
            Box("body", (-4.7, 6.8, 2.3), (4.8, 6, 0.5), edged(cloth(VIPER, 0.8, 5), LEAF, 1), (-8, 0, -3), (-2.4, 12.8, 2.5)),
            Box("body", (-0.1, 4.6, 2.4), (4.8, 8.2, 0.5), pointed(cloth(VIPER, 0.8, 6), 2.6, LEAF), (-8, 0, 4), (2.4, 12.8, 2.6)),
            Box("body", (-4.6, 12, -3), (9.2, 1.9, 6), plain(LACQUER, 0.3)), Box("body", (-3.4, 11.8, -3.5), (1.9, 2.3, 0.7), plain(BRONZE, 0.4))]
    # one long sleeve, one rolled above the elbow
    out += [Box("right_arm", (-8.35, 16.3, -2.35), (4.7, 8, 4.7), cloth(VIPER, 0.6, 7)), Box("left_arm", (3.65, 19.4, -2.35), (4.7, 4.9, 4.7), cloth(VIPER, 0.6, 8)),
            Box("left_arm", (3.4, 18.4, -2.6), (5.2, 1.5, 5.2), plain(LEAF, 0.4), (0, 0, 4)), Box("left_arm", (3.85, 15, -2.15), (4.3, 3.6, 4.3), cloth(SAGE, 0.5, 9))]
    for arm, x, _ in ARMS:
        out += glove(arm, x)
    # three needles in the fold of the sleeve
    out += [needle("left_arm", (4.7 + i * 1.2, 17.6, -2.62), (5 + i * 1.2, 21, -2.45), 0.45) for i in range(3)]
    # the scarf pulled down under the chin, its end in the back
    scarf = cloth(LEAF, 0.9, 3, shade_top=False)
    out += [Box("body", (-4.8, 22.7, -4.4), (9.6, 1.5, 2), scarf, (0, 0, -3)), Box("body", (-3.2, 21.6, -4.1), (6, 1.4, 1.5), scarf, (0, 0, 4)), Box("body", (-5, 22.8, -3.4), (1.1, 1.6, 7), scarf),
            Box("body", (3.9, 22.7, -3.4), (1.1, 1.6, 7), scarf), Box("body", (-5, 22.7, 2.4), (10, 1.8, 1.9), scarf),
            Box("body", (-4.4, 14.4, 3.4), (2.5, 9, 0.5), pointed(cloth(LEAF, 1, 4), 1.6), (-9, 0, -5), (-3.2, 23.2, 3.7)), Box("body", (-2.4, 16.6, 3.2), (2.2, 6.6, 0.5), pointed(cloth(tone(LEAF, -1), 1, 5), 1.4), (-6, 0, 6), (-1.2, 23.2, 3.6))]
    # the strap and its four bottles
    strap = plain(tone(TAN, -1.6), 0.4)
    a, b = (-4, 22.2, -3.35), (4.2, 13.2, -3.45)
    out += [bar("body", a, b, 0.95, strap), bar("body", (-4.2, 22.4, 2.75), (4.2, 13.2, 2.75), 0.9, strap), Box("body", (-4.75, 21.6, -3.2), (0.6, 1.4, 6.2), strap), Box("body", (4.2, 12.9, -3.2), (0.6, 1.1, 6.2), strap)]
    for k, colour in ((0.16, VIOLET), (0.38, LEAF), (0.6, VIOLET), (0.82, LEAF)):
        out += vial(tuple(p + (q - p) * k for p, q in zip(a, b)), colour, 12)
    # the two daggers crossed in the back, a pouch on the thigh
    out += dagger((-5.6, 15.4, 3.9), (3.8, 9.4, 4.3)) + dagger((5.6, 15.4, 4.9), (-3.8, 9.4, 5.2))
    out += [Box("right_leg", (-5.5, 6.6, -1.5), (1.4, 3.4, 3), plain(TAN, 0.3)), Box("right_leg", (-5.75, 8.6, -1.7), (1.6, 1.6, 3.4), plain(tone(TAN, -1.4), 0.3)), Box("right_leg", (-6, 8.6, -0.4), (0.5, 0.8, 0.8), plain(BRONZE, 0.3))]
    # the low tail
    out += [Box("head", (-1.3, 25.2, 4), (2.6, 2, 1.6), strands(HAIR, 2)), Box("head", (-1.4, 24.6, 4.2), (2.8, 0.9, 1.9), plain(VIOLET, 0.3))]
    out += tail("head", [(0, 25.2, 5.2), (0.6, 22.6, 6), (1.4, 19.4, 5.8), (1.8, 16.6, 5.2)], 2.2, HAIR)
    return out


def launcher():
    """The box on the left forearm: bronze, a wheel, three tubes that aim past the hand."""
    metal, light = plain(BRONZE, 0.5), plain(tone(BRONZE, 2), 0.4)
    dark = plain(LACQUER, 0.2)
    out = [Box("left_arm", (3.5, 13.2, -2.5), (5, 5.4, 5), plain(LACQUER, 0.3)), Box("left_arm", (3.3, 13.6, -2.7), (5.4, 0.8, 5.4), light), Box("left_arm", (3.3, 17.2, -2.7), (5.4, 0.8, 5.4), light),
           Box("left_arm", (8, 13.8, -2.5), (2.5, 5.4, 5), edged(metal, tone(BRONZE, 2), 1, ("top", "bottom"))), Box("left_arm", (8.3, 19.1, -1.4), (1.7, 1.3, 2.8), dark),
           Box("left_arm", (10.3, 15.3, -1.2), (0.7, 2.4, 2.4), light, (45, 0, 0)), Box("left_arm", (10.8, 16, -0.5), (0.5, 1, 1), plain(VIOLET, 0.3), (45, 0, 0))]
    for z in (-1.7, 0, 1.7):
        out += [bar("left_arm", (9.2, 14, z), (9.2, 10.6, z), 1.3, metal), Box("left_arm", (8.4, 10.4, z - 0.8), (1.6, 0.7, 1.6), light), needle("left_arm", (9.2, 10.6, z), (9.2, 9.2, z), 0.45)]
    return out


def expert():
    out = body(cloth(LACQUER, 0.3), eyes="#35543F") + swept(HAIR) + boots(6, tone(LACQUER, 1.4))
    vest = cloth(DEEP, 0.7, 4)
    lining = cloth(LEAF, 0.6, 3)
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), cloth(SAGE, 0.5)), bar("body", (3, 23.8, -2.5), (-3, 14, -2.6), 0.9, plain(LEAF, 0.3)),
            Box("body", (-4.3, 6.6, -2.65), (8.6, 6, 0.5), edged(cloth(SAGE, 0.7, 1), LEAF, 1), (6, 0, 0), (0, 12.6, -2.4)),
            Box("right_arm", (-8.35, 16.3, -2.35), (4.7, 8, 4.7), cloth(SAGE, 0.6, 2)), Box("left_arm", (3.65, 15.8, -2.35), (4.7, 8.5, 4.7), cloth(SAGE, 0.6, 4))]
    # the long vest without sleeves
    out += [Box("body", (-4.8, 12.4, -2.95), (2.2, 11.9, 0.65), edged(vest, BRONZE, 1, ("end",))), Box("body", (2.6, 12.4, -2.95), (2.2, 11.9, 0.65), edged(vest, BRONZE, 1, ("start",))),
            Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), over(vest, ("back", sketch(TANG, {"g": BRONZE}, (0, 1))))),
            Box("body", (-4.85, 12.4, -2.4), (0.5, 9, 4.8), vest), Box("body", (4.35, 12.4, -2.4), (0.5, 9, 4.8), vest)]
    for arm, x, s in ARMS:
        m = x + 2
        out.append(Box(arm, (x - 0.6, 23.3, -2.8), (5.2, 1.3, 5.6), edged(vest, BRONZE, 0.5), (0, 0, s * 7), (m, 24, 0)))
    w = 13.2
    leaf = lambda paint: by_side(paint, front=pointed(lining, 2.8))
    out += [Box("body", (1.3, w - 11.6, -3), (3.9, 11.6, 0.55), pointed(cloth(DEEP, 0.9, 6), 2.6, BRONZE), (10, 0, 7), (3.4, w, -2.8)),
            Box("body", (4.65, w - 11, -2.5), (0.55, 11, 5), by_side(edged(cloth(DEEP, 0.9, 8), BRONZE), right=lining), (0, 0, 13), (4.9, w, 0)),
            Box("body", (-5, w - 7.6, -3), (2.8, 7.6, 0.55), pointed(cloth(DEEP, 0.9, 5), 2, BRONZE), (10, 0, -6), (-3.6, w, -2.8)),
            Box("body", (-5.2, w - 9, 2.5), (5.1, 9, 0.55), leaf(pointed(cloth(DEEP, 0.9, 9), 2.8, BRONZE)), (-14, 0, -5), (-3, w, 2.8)),
            Box("body", (0.1, w - 12, 2.5), (5.1, 12, 0.55), leaf(pointed(cloth(DEEP, 0.9, 10), 2.8, BRONZE)), (-14, 0, 5), (3, w, 2.8))]
    out += [Box("body", (-5.05, 12, -3.2), (10.1, 2, 6.4), plain(LACQUER, 0.3)), Box("body", (-1.7, 11.5, -3.8), (3.4, 3, 0.8), edged(plain(BRONZE, 0.3), tone(BRONZE, 2.2), 1, ("top", "bottom"))),
            Box("body", (-0.5, 12.5, -4.1), (1, 1, 0.5), plain(VIOLET, 0.2), (0, 0, 45)),
            # pouches on the belt, in the back
            Box("body", (-4, 11.2, 3), (3, 3, 1.5), plain(TAN, 0.3)), Box("body", (-4.2, 12.8, 2.9), (3.4, 1.6, 1.9), plain(tone(TAN, -1.4), 0.3)), Box("body", (-2.8, 12.6, 4.6), (0.8, 0.8, 0.5), plain(BRONZE, 0.3))]
    # the stiff collar that hides the mouth, open towards the left
    high = edged(vest, BRONZE, 1, ("top",))
    out += [Box("body", (-4.9, 23.6, -5.3), (6.4, 3, 0.6), high, (4, 8, 0)), Box("body", (1.2, 23.6, -4.9), (3.8, 2.6, 0.6), high, (4, -8, 0)),
            Box("body", (-5.3, 23.6, -4.8), (0.6, 3.4, 8), by_side(high, left=lining)), Box("body", (4.7, 23.6, -4.8), (0.6, 3.2, 8), by_side(high, right=lining)),
            Box("body", (-5.2, 23.6, 3.8), (10.4, 4.2, 0.6), by_side(high, front=lining), (-10, 0, 0), (0, 23.8, 4))]
    out += launcher() + glove("right_arm", -8)
    # six throwing blades on the right thigh
    out += [Box("right_leg", (-4.45, y, -2.6), (4.5, 0.7, 5.2), plain(TAN, 0.3)) for y in (9.2, 7)]
    for i in range(6):
        z = -2.15 + i * 0.86
        out += [bar("right_leg", (-4.75, 9.6, z), (-4.75, 6.2, z), 0.55, plain(NEEDLE, 0.4)), Box("right_leg", (-5.15, 9.5, z - 0.32), (0.8, 1, 0.64), plain(BRONZE if i % 2 else VIOLET, 0.3))]
    # the half mask, with its bronze wing on the left temple
    holes = {(i, 1): None for i in (1, 2, 5, 6)}
    metal = plain(BRONZE, 0.35)
    out += [Box("head", (-4.2, 26.2, -4.6), (8.4, 3, 0.4), over(edged(metal, tone(BRONZE, 2), 1, ("top",)), ("front", holes), ("back", holes))), Box("head", (-0.6, 26.4, -5.1), (1.2, 2.6, 0.7), plain(tone(BRONZE, 1.5), 0.3)),
            Box("head", (-4.75, 27.2, -4.4), (0.5, 1, 7), plain(LACQUER, 0.3))]
    out += [bar("head", (4.6, 26.8 + i * 0.9, -4.5), (5.3, 27.6 + i * 1.3, -1.6 - i * 0.5), 0.75, plain(tone(BRONZE, i), 0.3)) for i in range(3)]
    # a knot on top, held by three needles that spread like a fan, and a long thin tail
    out += [Box("head", (-1.6, 32, 0.4), (3.2, 2.4, 3.2), strands(HAIR, 2)), Box("head", (-1.8, 32, 0.2), (3.6, 0.8, 3.6), plain(BRONZE, 0.4))]
    for lean in (-2.8, 0, 2.8):
        out += [needle("head", (-lean * 0.5, 32.6, 2.9), (lean, 37 - abs(lean) * 0.3, 3.4), 0.45), Box("head", (lean - 0.45, 36.8 - abs(lean) * 0.3, 2.95), (0.9, 0.9, 0.9), plain(VIOLET, 0.3), (0, 0, 45))]
    out += tail("head", [(0, 33.4, 3.4), (0.4, 32.6, 5.4), (1.4, 29.4, 6), (2.6, 26, 5.8), (3.6, 23, 5.4)], 2, HAIR)
    out.append(Box("head", (1.7, 26, 4.9), (2, 0.9, 1.9), plain(BRONZE, 0.3), (0, 0, 20)))
    return out


def feather(part, root, tip, wide, seed=0):
    """A plate of the peacock: a green blade and its eye."""
    m = [a + (b - a) * 0.72 for a, b in zip(root, tip)]
    out = [bar(part, root, tip, 0.55, plain(BRONZE, 0.4))]
    way = tuple(b - a for a, b in zip(root, tip))
    lean = -math.degrees(math.atan2(way[0], way[1]))
    long = math.sqrt(sum(c * c for c in way))
    back = math.degrees(math.atan2(way[2], math.hypot(way[0], way[1])))
    mid = tuple((a + b) / 2 for a, b in zip(root, tip))
    turn = (back, 0, lean)
    blade = lambda size, deep, paint, at: Box(part, tuple(c - s / 2 for c, s in zip(at, (size[0], size[1], deep))), (size[0], size[1], deep), paint, turn, tuple(at))
    out += [blade((wide, long), 0.5, edged(plain(tone(VIPER, seed % 2), 0.4), LEAF, 0.6, ("top", "start", "end")), mid),
            blade((wide * 0.72, wide * 0.72), 0.9, plain(BRONZE, 0.3), m), blade((wide * 0.4, wide * 0.4), 1.3, plain(VIOLET, 0.2), m)]
    return out


def snake():
    """A bronze snake wound twice round the bun, its head raised over the forehead."""
    scales = lambda i: plain(tone(BRONZE, 1.6 if i % 2 else 0), 0.3)
    line = []
    for i in range(17):
        a = math.radians(-40 + i * 40)
        line.append((math.cos(a) * 2.5, 32.5 + i * 0.27, 1.2 + math.sin(a) * 2.5))
    line += [(-0.6, 37.6, -2), (0, 38, -3)]
    out = [bar("head", a, b, 0.6 + 0.55 * min(1, i / 9), scales(i)) for i, (a, b) in enumerate(zip(line, line[1:]))]
    out += [Box("head", (-1.1, 37.3, -4.9), (2.2, 1.4, 2.6), plain(tone(BRONZE, 1.4), 0.3), (-8, 0, 0)), Box("head", (-0.8, 37.3, -5.7), (1.6, 0.9, 1), plain(tone(BRONZE, 2.2), 0.2)),
            Box("head", (-1.3, 38.2, -4.4), (0.6, 0.6, 0.7), plain(VIOLET, 0.1)), Box("head", (0.7, 38.2, -4.4), (0.6, 0.6, 0.7), plain(VIOLET, 0.1)),
            bar("head", (0, 37.5, -5.6), (0, 36.9, -6.8), 0.35, plain(VIOLET, 0.2))]
    return out


def gourd(x, y, z):
    """The poison gourd on its cord, and the ring of jade above it."""
    skin = plain(tone(BRONZE, -0.4), 0.4)
    ring = {(1, 1): None}
    return [bar("body", (x, y + 6.4, z), (x, y + 3.6, z), 0.35, plain(VIOLET, 0.2)), Box("body", (x - 1.5, y + 4.4, z - 0.3), (3, 3, 0.7), over(plain(JADE, 0.4), ("front", ring), ("back", ring))),
            Box("body", (x - 0.4, y + 3.2, z - 0.4), (0.8, 0.9, 0.8), plain(LACQUER, 0.2)), Box("body", (x - 0.95, y + 1.8, z - 0.95), (1.9, 1.7, 1.9), skin),
            Box("body", (x - 1.1, y + 1.5, z - 1.1), (2.2, 0.6, 2.2), plain(VIOLET, 0.3)), Box("body", (x - 1.5, y - 1.1, z - 1.5), (3, 2.7, 3), skin)]


def master():
    out = body(cloth(DEEP, 0.3), PALE, eyes="#2F8F58", brow="#7E8A84") + boots(4, DEEP)
    robe = cloth(DEEP, 0.7)
    lining = cloth(LEAF, 0.6, 3)
    # the robe, closed far on the left by a bronze edge, over a pale shirt
    out += [Box("body", (-4.4, 12, -2.4), (8.8, 12.3, 4.8), robe), bar("body", (3.4, 23.8, -2.6), (-0.2, 20.4, -2.55), 1.3, plain(SAGE, 0.3)), bar("body", (-3.6, 24, -2.65), (4, 14.6, -3.05), 1.1, plain(BRONZE, 0.4))]
    w = 13.4
    skirt = lambda seed: cloth(DEEP, 0.9, seed, fade=VIPER)
    out += [Box("body", (-5, w - 12, -3), (5.4, 12, 0.55), edged(skirt(4), BRONZE, 1), (7, 0, -4), (-2.6, w, -2.8)),
            Box("body", (-0.6, w - 12.2, -3.4), (5.4, 12.2, 0.55), edged(skirt(5), BRONZE, 1, ("bottom", "start")), (9, 0, 5), (2.6, w, -3)),
            Box("body", (-5.2, w - 12.2, -2.6), (0.55, 12.2, 5.4), edged(skirt(6), BRONZE, 1), (0, 0, -9), (-4.9, w, 0)), Box("body", (4.65, w - 12.2, -2.6), (0.55, 12.2, 5.4), edged(skirt(7), BRONZE, 1), (0, 0, 9), (4.9, w, 0))]
    # the train: four pointed tails, each with the eye of a feather
    eye = {"b": BRONZE, "v": VIOLET}
    for i, (x, long, open_, lean) in enumerate(((-6, 12.2, -15, -14), (-3.9, 13.6, -21, -5), (-0.1, 13.6, -21, 5), (2, 12.2, -15, 14))):
        mark = sketch([".bb.", "bvvb", "bvvb", ".bb."], eye, (0, round(long) - 7))
        out.append(Box("body", (x, w - long, 2.5 + (0.5 if i in (1, 2) else 0)), (4, long, 0.55), by_side(pointed(over(skirt(8 + i), ("back", mark)), 2, LEAF), front=pointed(lining, 2)), (open_, 0, lean), (x + 2, w, 2.9)))
    # the sash of violet silk, knotted on the right hip
    silk = lambda seed: cloth(VIOLET, 1, seed)
    out += [Box("body", (-5, 11.9, -3.2), (10, 3.2, 6.4), edged(silk(1), tone(VIOLET, 2.4), 1, ("top",))), Box("body", (-4.6, 12, -4.2), (2.4, 2.4, 1.4), silk(2), (0, 0, 45)),
            Box("body", (-5.4, 3, -4.4), (1.9, 9.4, 0.5), pointed(silk(3), 1.6, tone(VIOLET, 2.6)), (9, 0, -7), (-3.8, 12.6, -3.9)), Box("body", (-3.4, 5, -4.5), (1.8, 7.4, 0.5), pointed(silk(4), 1.6, tone(VIOLET, 2.6)), (9, 0, 5), (-2.8, 12.6, -4))]
    out += gourd(2.8, 6.4, -5.2)
    # the double collar
    inner = by_side(plain(LEAF, 0.3), front=cloth(SAGE, 0.4))
    outer = edged(robe, BRONZE, 1, ("top",))
    out += [Box("body", (-4.2, 23.8, 2.6), (8.4, 3.6, 0.6), inner, (-12, 0, 0), (0, 24, 2.8)), Box("body", (-5.2, 23.4, 3.8), (10.4, 5.4, 0.6), by_side(outer, front=lining), (-20, 0, 0), (0, 23.6, 4)),
            Box("body", (-5.2, 23.4, -2.6), (0.6, 4.2, 6.2), by_side(outer, left=lining), (0, 0, 14), (-4.9, 23.6, 0)), Box("body", (4.6, 23.4, -2.6), (0.6, 3.4, 6.2), by_side(outer, right=lining), (0, 0, -14), (4.9, 23.6, 0))]
    # wide sleeves, their lining set with needles
    for arm, x, s in ARMS:
        m = x + 2
        rim = lambda seed: edged(cloth(DEEP, 0.8, seed, fade=VIPER), LEAF, 1)
        out.append(Box(arm, (x - 0.5, 18.4, -2.55), (5, 6, 5.1), robe))
        for low, size, turn, paint in (((m - 3.1, 13.2, -3.2), (6.2, 7, 0.5), (12, 0, 0), rim(1)), ((m - 3.1, 9.4, 2.7), (6.2, 10.8, 0.5), (-18, 0, 0), by_side(rim(2), front=lining)),
                                       ((m - 3.2, 10.6, -3), (0.5, 9.4, 6.2), (0, 0, -8), by_side(rim(3), left=lining)), ((m + 2.7, 10.6, -3), (0.5, 9.4, 6.2), (0, 0, 8), by_side(rim(4), right=lining))):
            out.append(Box(arm, low, size, paint, turn, (low[0] + size[0] / 2, low[1] + size[1], low[2] + size[2] / 2)))
        out += [needle(arm, (m - 2.4 + i * 1.2, 12.6, 4.5), (m - 2.5 + i * 1.25, 8.2, 5.8), 0.4) for i in range(5)]
    # the claws of the left hand
    for i in range(3):
        x = 4.7 + i * 1.3
        out += [Box("left_arm", (x - 0.5, 11.6, -2.3), (1, 1.1, 1.2), plain(BRONZE, 0.3)), bar("left_arm", (x, 11.8, -1.9), (x, 10, -2.3), 0.75, plain(BRONZE, 0.3)), bar("left_arm", (x, 10, -2.3), (x, 8.4, -3.4), 0.45, plain(tone(BRONZE, 2.4), 0.3))]
    # the fan of the peacock on the left shoulder only
    for i, (dx, dy, dz) in enumerate(((1.6, 9.6, 1.2), (5, 8.4, 1), (7.8, 5.8, 0.8), (9.2, 2.4, 0.6), (8, -1, 0.4))):
        out += feather("left_arm", (6.4, 23.8, 0.6 - i * 0.35), (6.4 + dx, 23.8 + dy, 0.6 - i * 0.35 + dz), 3.2, i)
    out += [Box("left_arm", (4.6, 23, -2.8), (4.4, 1.9, 5.4), edged(plain(BRONZE, 0.4), tone(BRONZE, 2), 1), (0, 0, -8)), Box("left_arm", (6, 23.6, -3.4), (1.6, 1.6, 0.9), plain(VIOLET, 0.3), (0, 0, 45))]
    # silver hair: combed aside, a high bun, the length in the back
    out += swept(SILVER_HAIR) + [Box("head", (-1.9, 32, -0.7), (3.8, 5.6, 3.8), strands(SILVER_HAIR, 2))] + snake()
    out += [Box("head", (-3.6, 18.4, 3.8), (7.2, 7, 1.2), strands(SILVER_HAIR, 1), (12, 0, 0), (0, 25, 4)), Box("head", (-1.8, 17.6, 5), (3.6, 1, 1.6), plain(BRONZE, 0.4)), Box("head", (-1.4, 13.4, 5.2), (2.8, 4.6, 1), strands(SILVER_HAIR, 3), (5, 0, 0), (0, 18, 5.6))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
