"""The cult of the Heavenly Demon: soot black, wine red, blackened silver."""
import math

from people import body, scalp, strands, tail
from tailor import Box, bar, by_side, cloth, edged, lobes, mix, over, plain, rgb, sketch, tone

SOOT, WINE, BOLT, STEEL, ASH = (rgb(c) for c in ("#232027", "#6B1220", "#FF2B3A", "#615E6A", "#3E3A43"))
HAIR, PALE, BONE = rgb("#1D1A20"), rgb("#E3C4AE"), rgb("#A9A2A0")
FUR = rgb("#2B2730")
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
LEGS = (("right_leg", -3.9, 0), ("left_leg", -0.1, 0.12))
EMBER = rgb("#A01C2A")
RUNE = ["..l..", ".l.l.", "l.l.l", ".lll.", "..l.."]


def boots(high=5.4):
    out = []
    for leg, x, gap in LEGS:
        x += gap
        out += [Box(leg, (x - 0.2, high, -2.2), (4.25, 12 - high, 4.4), cloth(ASH, 0.5, 5)), Box(leg, (x - 0.3, 0, -2.3), (4.45, high, 4.6), plain(SOOT, 0.25)),
                Box(leg, (x - 0.42, high - 1, -2.45), (4.7, 1.1, 4.9), plain(STEEL, 0.3)), Box(leg, (x + 0.1, 0, -3.4), (3.7, 1.5, 1.3), plain(ASH, 0.25)),
                Box(leg, (x + 0.7, 1.4, -2.8), (2.5, 3.4, 0.7), plain(ASH, 0.25))]
    return out


def tunic(sleeve=8, long=8.4):
    """Black tunic closed to the chin, two panels to the knees edged in wine."""
    black = cloth(SOOT, 0.7)
    panel = lambda seed: edged(cloth(SOOT, 0.9, seed), WINE, 1, ("bottom", "start", "end"))
    out = [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), black), Box("body", (-0.5, 13.8, -2.6), (1.2, 10.4, 0.5), plain(WINE, 0.25)),
           Box("body", (-3, 23.6, -2.6), (6, 1.9, 5.2), edged(black, WINE, 1, ("top",))),
           Box("body", (-4.4, 12.6 - long, -2.7), (8.8, long, 0.5), panel(1), (6, 0, 0), (0, 12.6, -2.4)),
           Box("body", (-4.4, 12.6 - long, 2.2), (8.8, long, 0.5), panel(2), (-6, 0, 0), (0, 12.6, 2.4))]
    for arm, x, s in ARMS:
        out.append(Box(arm, (x - 0.35, 24.3 - sleeve, -2.35), (4.7, sleeve, 4.7), cloth(SOOT, 0.7, 3 + s)))
    return out


def bracers(glove=None):
    out = []
    for arm, x, _ in ARMS:
        out.append(Box(arm, (x - 0.45, 13.4, -2.45), (4.9, 4.6, 4.9), plain(rgb("#3A3036"), 0.3)))
        for i in range(3):
            out.append(Box(arm, (x - 0.65, 13.7 + i * 1.5, -2.65), (5.3, 0.6, 5.3), plain(STEEL if i == 2 else ASH, 0.3)))
        if glove:
            out.append(Box(arm, (x - 0.15, 11.8, -2.15), (4.3, 1.8, 4.3), plain(glove, 0.25)))
    return out


def guard(arm, x, s, tiers):
    """Blades of blackened steel laid like tiles on a shoulder, each ends in a point outwards."""
    out = []
    edge = x if s < 0 else x + 4
    for i in range(tiers):
        shade = edged(plain(tone(STEEL, -0.8 * (i % 2)), 0.3), tone(STEEL, 2.4), 0.9, ("bottom",))
        y, z = 24 - i * 1.9, 2.9 - i * 0.25
        turn, around = (0, 0, -s * (10 + i * 12)), (edge - s * 2, y, 0)
        low = edge - 3.6 if s > 0 else edge - 1.4
        out.append(Box(arm, (low, y - 0.5, -z), (5, 1.1, z * 2), shade, turn, around))
        tip = edge + s * 1.4
        for k, (long, deep) in enumerate(((0.9, 0.66), (0.9, 0.34))):
            a = tip + s * k * 0.9
            out.append(Box(arm, (min(a, a + s * long), y - 0.4 + k * 0.1, -z * deep), (long, 0.9 - k * 0.2, z * deep * 2), plain(tone(STEEL, 0.8 + k), 0.3), turn, around))
    return out


def sash(colour, x=3):
    k = plain(colour, 0.3)
    return [Box("body", (-4.6, 11.9, -2.75), (9.2, 2.6, 5.5), over(k)), Box("body", (x - 1, 12.2, -3.5), (2, 2, 1), k, (0, 0, 45)),
            Box("body", (x - 1.6, 6.4, -3.6), (1.2, 6.2, 0.45), cloth(colour, 1, 1, WINE), (6, 0, -7), (x, 12.6, -3.2)),
            Box("body", (x + 0.4, 7.4, -3.6), (1.2, 5.2, 0.45), cloth(colour, 1, 2, WINE), (6, 0, 8), (x, 12.6, -3.2))]


def disciple():
    out = body(cloth(SOOT, 0.4), PALE) + scalp(HAIR) + tunic() + bracers() + boots() + sash(ASH) + guard("left_arm", 4, 1, 2)
    # a mask over the mouth and the nose
    veil = edged(cloth(SOOT, 0.4, 2), WINE, 1, ("top",))
    out += [Box("head", (-4.25, 23.8, -4.3), (8.5, 3.6, 4.6), veil), Box("head", (-0.8, 25.4, -4.7), (1.6, 1.8, 0.7), plain(ASH, 0.2))]
    cord = plain(BOLT, 0.3)
    out += [Box("head", (-1.4, 31.8, 1.8), (2.8, 1.8, 2.8), strands(HAIR, 2), (-20, 0, 0)), Box("head", (-1.55, 32, 3.7), (3.1, 0.7, 1.2), cord, (-20, 0, 0))]
    out += tail("head", [(0, 32.6, 4), (0, 32.4, 6), (0, 29.4, 7), (0, 25, 7), (0, 21, 6.2)], 2.4, HAIR)
    out += [bar("head", (0.8, 32.2, 4.8), (2, 27.6, 6.8), 0.5, cord), bar("head", (-0.8, 32.2, 4.8), (-1.9, 26.6, 6.9), 0.5, cord)]
    return out


def expert():
    out = body(cloth(SOOT, 0.4), PALE) + scalp(HAIR) + tunic() + bracers(SOOT) + boots()
    lining = cloth(WINE, 0.8, 3)
    coat = cloth(SOOT, 0.6, 4)
    out += [Box("body", (-4.8, 12.4, -2.95), (1.9, 11.9, 0.65), edged(coat, WINE, 1, ("end",))), Box("body", (2.9, 12.4, -2.95), (1.9, 11.9, 0.65), edged(coat, WINE, 1, ("start",))),
            Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), over(coat, ("back", sketch(RUNE, {"l": STEEL}, (2, 3))))),
            Box("body", (-4.85, 12.4, -2.4), (0.5, 11.6, 4.8), coat), Box("body", (4.35, 12.4, -2.4), (0.5, 11.6, 4.8), coat)]
    # a short breastplate, laced on the side
    plate = edged(plain(STEEL, 0.4), tone(STEEL, 2.2), 1, ("bottom",))
    out += [Box("body", (-3, 17.4, -3.1), (2.8, 5.2, 0.8), plate, (0, 10, 0)), Box("body", (0.2, 17.4, -3.1), (2.8, 5.2, 0.8), plate, (0, -10, 0)),
            Box("body", (-2.6, 15.2, -2.95), (5.2, 2.2, 0.6), plate), Box("body", (-0.6, 19.6, -3.6), (1.2, 1.2, 0.5), plain(WINE, 0.3), (0, 0, 45))]
    # the three panels, lined in red
    w = 13.2
    red = lambda paint: by_side(paint, front=lining)
    out += [Box("body", (-5.2, w - 12, -2.9), (3.1, 12, 0.55), edged(cloth(SOOT, 0.9, 5), WINE, 1, ("end",)), (12, 0, -9), (-3.6, w, -2.7)),
            Box("body", (2.1, w - 12, -2.9), (3.1, 12, 0.55), edged(cloth(SOOT, 0.9, 6), WINE, 1, ("start",)), (12, 0, 9), (3.6, w, -2.7)),
            Box("body", (-5.2, w - 12.2, -2.5), (0.55, 12.2, 5), by_side(cloth(SOOT, 0.9, 7), left=lining), (0, 0, -11), (-4.9, w, 0)),
            Box("body", (4.65, w - 12.2, -2.5), (0.55, 12.2, 5), by_side(cloth(SOOT, 0.9, 8), right=lining), (0, 0, 11), (4.9, w, 0)),
            Box("body", (-5.2, w - 12.6, 2.5), (5, 12.6, 0.55), red(edged(cloth(SOOT, 0.9, 9), WINE, 1, ("bottom",))), (-15, 0, -5), (-3, w, 2.8)),
            Box("body", (0.2, w - 12.6, 2.5), (5, 12.6, 0.55), red(edged(cloth(SOOT, 0.9, 10), WINE, 1, ("bottom",))), (-15, 0, 5), (3, w, 2.8))]
    out += [Box("body", (-5.05, 12, -3.2), (10.1, 2.2, 6.4), plain(ASH, 0.3)), Box("body", (-1.2, 11.9, -3.7), (2.4, 2.4, 0.7), plain(STEEL, 0.5), (0, 0, 45))]
    # the collar behind the neck
    out += [Box("body", (-4.4, 23.8, 2.5), (8.8, 4.4, 0.6), red(edged(coat, STEEL, 1, ("top",))), (-14, 0, 0), (0, 24, 2.8)),
            Box("body", (-4.9, 23.8, -0.8), (0.6, 3.6, 3.8), by_side(coat, left=lining), (0, 0, 12), (-4.6, 24, 0)), Box("body", (4.3, 23.8, -0.8), (0.6, 3.6, 3.8), by_side(coat, right=lining), (0, 0, -12), (4.6, 24, 0))]
    for arm, x, s in ARMS:
        out += guard(arm, x, s, 3)
    # the chain from the shoulder to the belt, with the plate of the clan
    points = [(4.4, 21.4, -3.5), (2.6, 18.6, -4), (0.4, 16.2, -4.1), (-1.8, 14.4, -4), (-3.4, 13.2, -3.8)]
    for i, (a, b) in enumerate(zip(points, points[1:])):
        out += [bar("body", a, b, 0.55, plain(tone(STEEL, 2.2), 0.6)), Box("body", tuple(c - 0.45 for c in b), (0.9, 0.9, 0.9), plain(tone(STEEL, 1), 0.3), (0, 0, 45))]
    out += [Box("body", (-4.1, 9.4, -4.3), (1.9, 3, 0.5), edged(plain(STEEL, 0.3), tone(STEEL, 2.5), 1, ("top", "bottom")))]
    # red paint under the eyes, a straight pin in the bun
    out += [Box("head", (x, 25.2, -4.12), (0.6, 1.8, 0.2), plain(EMBER, 0.1)) for x in (-2.8, 2.2)]
    out += [Box("head", (-1.8, 31.8, 0.6), (3.6, 2.6, 3.6), strands(HAIR, 2)), Box("head", (-2, 31.9, 0.4), (4, 0.8, 4), plain(STEEL, 0.4)), bar("head", (-4.8, 33.2, 2.4), (4.8, 33.2, 2.4), 0.5, plain(tone(STEEL, 1.6), 0.4)),
            Box("head", (-1.5, 21, 3.7), (3, 5, 1.2), strands(HAIR, 1), (4, 0, 0), (0, 25, 4))]
    return out


def fur(low, size, turn=None, around=None, seed=0):
    """Thick fur: two layers of uneven locks, the upper one shorter and lighter."""
    x, y, z = low
    w, h, d = size
    locks = lambda k, by: lobes(lambda u, v, W, H, side: tone(FUR, by + (1.1 if (int(u) + k) % 3 == 0 else -0.5 if (int(u) + k) % 3 == 1 else 0.3) - (0.8 if v > H * 0.7 else 0)), max(2, round(max(w, d) / 2)), 1.7)
    around = around or tuple(a + b / 2 for a, b in zip(low, size))
    return [Box("body", low, size, locks(seed, 0), turn, around), Box("body", (x - 0.35, y + h * 0.42, z - 0.35), (w + 0.7, h * 0.6, d + 0.7), locks(seed + 1, 1), turn, around)]


def master():
    out = body(cloth(SOOT, 0.4), PALE, eyes="#D3202E") + scalp(HAIR) + boots(4)
    red = lambda seed, k=0.8: cloth(WINE, k, seed)
    silver = {"s": STEEL, "l": tone(STEEL, 1.8)}
    # the wine robe, crossed low over a black shirt
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(SOOT, 0.3)), bar("body", (3, 24, -2.4), (-3, 14.8, -2.6), 2.4, red(1)), bar("body", (-3.3, 24, -2.35), (-1.2, 17, -2.5), 2.4, red(2)),
            bar("body", (2, 24, -2.95), (-3.7, 15.4, -3.2), 0.5, plain(STEEL, 0.4)), Box("body", (-4.35, 12, -2.6), (8.7, 3.2, 1), red(3)),
            Box("body", (-4.6, 1.2, -2.8), (5, 11.6, 0.5), over(edged(red(4), STEEL, 1, ("bottom",)), ("front", sketch(["l....", ".l...", "sl.l.", "ssls.", "sssss"], silver, (0, 6)))), (6, 0, -3), (0, 12.8, -2.5)), Box("body", (-0.4, 1.2, -2.9), (5, 11.6, 0.5), over(edged(red(5), STEEL, 1, ("bottom", "start")), ("front", sketch(["....l", "...l.", ".l.ls", ".slss", "sssss"], silver, (0, 6)))), (7, 0, 4), (0, 12.8, -2.5)),
            Box("body", (-4.6, 1.2, 2.2), (9.2, 11.6, 0.5), red(6), (-5, 0, 0), (0, 12.8, 2.4)),
            Box("left_arm", (3.75, 14.6, -2.3), (4.5, 9.6, 4.6), red(7))]
    out += [Box("body", (-4.75, 11.8, -2.95), (9.5, 3, 5.9), edged(plain(SOOT, 0.3), STEEL, 1, ("top", "bottom")))]
    # the round buckle split in two
    for s in (-1, 1):
        out += [Box("body", (s * 0.95 - 0.7, 11.7, -3.7), (1.4, 3.2, 0.8), plain(tone(STEEL, 1.2), 0.5)), Box("body", (s * 1.7 - 0.45, 12.3, -3.65), (0.9, 2, 0.7), plain(tone(STEEL, 1.2), 0.5))]
    out.append(Box("body", (-0.2, 11.9, -3.5), (0.4, 2.8, 0.5), plain(BOLT, 0.1), glow=True))
    # the coat laid on the shoulders: back, sides, train, empty sleeves
    lining = cloth(WINE, 0.7, 3)
    top = 24.6
    flame = ["...l......l...", "..ls..l...sl..", ".lss.lsl.lsss.", "lsssslssslssss"]
    out += [Box("body", (-8.4, top - 21.4, 4.1), (8.5, 21.4, 0.6), by_side(over(cloth(SOOT, 0.9, 9), ("back", sketch([r[:8] for r in flame], silver, (0, 17)))), front=lining), (-9, 0, -3), (0, top, 4.2)),
            Box("body", (-0.1, top - 21.4, 4.1), (8.5, 21.4, 0.6), by_side(over(cloth(SOOT, 0.9, 12), ("back", sketch([r[6:] for r in flame], silver, (0, 17)))), front=lining), (-9, 0, 3), (0, top, 4.2)),
            Box("body", (-5, top - 24.2, 4.6), (10, 24.2, 0.6), by_side(over(cloth(SOOT, 0.8, 10), ("back", sketch([r[2:12] for r in flame], silver, (0, 20)))), front=lining), (-15, 0, 0), (0, top, 4.6))]
    for s in (-1, 1):
        inner = {"left" if s < 0 else "right": lining}
        out.append(Box("body", (s * 6.1 - 2.6, 23.9, -3.2), (5.2, 1.2, 7.4), cloth(SOOT, 0.4, 2), (0, 0, -5 * s)))
        if s > 0:
            out += [Box("body", (8.3, top - 20.6, -2.6), (0.6, 20.6, 7), by_side(edged(cloth(SOOT, 0.9, 12), STEEL, 1, ("bottom",)), **inner), (0, 0, 6), (8.3, top, 0)),
                    # the empty sleeve that hangs in front
                    Box("body", (5.8, top - 15.6, -4.1), (3, 15.2, 1.4), edged(edged(cloth(SOOT, 0.8, 15), STEEL, 2, ("bottom",)), WINE, 1, ("bottom",)), (5, 0, 7), (7.2, top, -3.6))]
        else:
            # thrown back on the side of the arm that is shown
            out.append(Box("body", (-9.6, top - 20.8, 2.6), (0.6, 20.8, 4.4), by_side(edged(cloth(SOOT, 0.9, 10), STEEL, 1, ("bottom",)), **inner), (-8, 24, -5), (-8.6, top, 4)))
    # thick fur, wider than the shoulders
    out += fur((-7, 22.9, 2.2), (14, 4.4, 2.6), (-8, 0, 0)) + fur((-8, 22.8, -3), (3.6, 3.8, 6.2), (0, 0, 10), None, 1) + fur((4.4, 22.8, -3), (3.6, 3.8, 6.2), (0, 0, -10), None, 2)
    out += fur((-6.6, 18.4, -4.2), (2.6, 7, 1.4), (0, 0, 9), None, 1) + fur((4, 18.4, -4.2), (2.6, 7, 1.4), (0, 0, -9), None, 2)
    # the bare right arm, bound in black, cracked with light
    for i in range(8):
        out.append(Box("right_arm", (-8.25, 12.6 + i * 1.32, -2.25), (4.5, 1.05, 4.5), plain(SOOT if i % 2 else ASH, 0.25), (0, 0, 5 if i % 2 else -4)))
    glow = plain(BOLT, 0.15)
    crack = [((-7.6, 22, -2.55), (-6.4, 20, -2.6)), ((-6.4, 20, -2.6), (-7.2, 17.8, -2.6)), ((-7.2, 17.8, -2.6), (-5.6, 15.6, -2.6)), ((-5.6, 15.6, -2.6), (-6.4, 12.4, -2.5)), ((-6.4, 20, -2.6), (-5, 18.8, -2.55)),
             ((-8.55, 21, -1), (-8.6, 18.4, 0.6)), ((-8.6, 18.4, 0.6), (-8.6, 15.8, -0.8)), ((-8.6, 15.8, -0.8), (-8.5, 13, 0.4))]
    out += [bar("right_arm", a, b, 0.42, glow, True) for a, b in crack]
    # hair let loose, a lock over the right eye, the crown of three uneven points
    out += [Box("head", (-4.2, 17.6, 3.6), (8.4, 8, 1.3), lobes(strands(HAIR, 1), 4, 2), (8, 0, 0), (0, 25, 4)), Box("head", (-3.4, 25.4, -5), (1.5, 6, 0.6), strands(HAIR, 4), (0, 0, 7), (-2.6, 31, -4.7)),
            Box("head", (-4.8, 18.6, -4.2), (0.8, 7, 1.3), strands(HAIR, 3)), Box("head", (4, 18.6, -4.2), (0.8, 7, 1.3), strands(HAIR, 3))]
    crown = plain(tone(STEEL, 0.8), 0.5)
    out += [Box("head", (-4.7, 30.4, -4.9), (9.4, 1.1, 9.6), crown)]
    for x, tall, lean in ((-2.6, 2.6, 10), (0, 4.6, 0), (2.6, 3.4, -10)):
        out += [Box("head", (x - 0.8, 31, -5.05), (1.6, tall * 0.6, 0.6), crown, (0, 0, lean)), Box("head", (x - 0.4 - lean * 0.02, 31 + tall * 0.5, -5), (0.8, tall * 0.5, 0.5), plain(tone(STEEL, 2), 0.4), (0, 0, lean))]
    out.append(Box("head", (-0.5, 31, -5.4), (1, 1, 0.5), glow, (0, 0, 45), glow=True))
    return out


def reaper():
    """An elder of the house of the scythe: deep hood, an iron crescent in the back, pale strips."""
    out = body(cloth(SOOT, 0.4), rgb("#C9B8B0"), eyes="#D3202E", brow="#8B868C") + tunic(8, 11.4) + boots(4)
    dark = cloth(ASH, 0.6, 3)
    w = 13.4
    pale = lambda seed: lobes(cloth(BONE, 0.9, seed), 2, 1.6)
    out += [Box("body", (-4.8, 12.4, -2.95), (2.6, 11.9, 0.65), edged(dark, BONE, 1, ("end",))), Box("body", (2.2, 12.4, -2.95), (2.6, 11.9, 0.65), edged(dark, BONE, 1, ("start",))), Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), dark),
            Box("body", (-5.2, w - 12.6, -3.1), (3.8, 12.6, 0.55), lobes(edged(cloth(ASH, 0.9, 5), BONE, 1, ("end",)), 2, 2), (9, 0, -7), (-3, w, -2.9)), Box("body", (1.4, w - 12.6, -3.1), (3.8, 12.6, 0.55), lobes(edged(cloth(ASH, 0.9, 6), BONE, 1, ("start",)), 2, 2), (9, 0, 7), (3, w, -2.9)),
            Box("body", (-5.2, w - 12.6, -2.6), (0.55, 12.6, 5.2), lobes(cloth(ASH, 0.9, 7), 2, 2), (0, 0, -9), (-4.9, w, 0)), Box("body", (4.65, w - 12.6, -2.6), (0.55, 12.6, 5.2), lobes(cloth(ASH, 0.9, 8), 2, 2), (0, 0, 9), (4.9, w, 0)),
            Box("body", (-5.2, w - 13, 2.5), (10.4, 13, 0.55), lobes(cloth(ASH, 0.9, 9), 4, 2.4), (-12, 0, 0), (0, w, 2.8)),
            Box("body", (-4.95, 12, -3.2), (9.9, 2, 6.4), plain(SOOT, 0.3)), Box("body", (-1, 11.4, -3.75), (2, 3, 0.7), plain(BONE, 0.5))]
    # the little bell
    brass = rgb("#8D7A4E")
    out += [bar("body", (3.2, 12, -3.6), (3.2, 10.2, -3.8), 0.35, plain(SOOT, 0.2)), Box("body", (2.7, 9.6, -4.4), (1, 0.7, 1), plain(brass, 0.4)), Box("body", (2.3, 8.2, -4.8), (1.8, 1.5, 1.8), plain(brass, 0.4)),
            Box("body", (2, 7.6, -5.1), (2.4, 0.7, 2.4), plain(tone(brass, 1.4), 0.3)), Box("body", (2.9, 7, -4.2), (0.6, 0.7, 0.6), plain(SOOT, 0.2))]
    for arm, x, s in ARMS:
        m = x + 2
        sleeve = lobes(cloth(ASH, 0.8, 4 + s), 2, 1.4)
        out.append(Box(arm, (x - 0.5, 18.4, -2.55), (5, 6, 5.1), dark))
        for low, size, turn in (((m - 3, 11.6, -3.1), (6, 8, 0.5), (7, 0, 0)), ((m - 3, 11, 2.6), (6, 8.6, 0.5), (-10, 0, 0)), ((m - 3.1, 11.4, -3), (0.5, 8.2, 6), (0, 0, -6)), ((m + 2.6, 11.4, -3), (0.5, 8.2, 6), (0, 0, 6))):
            out.append(Box(arm, low, size, sleeve, turn, (low[0] + size[0] / 2, low[1] + size[1], low[2] + size[2] / 2)))
        for dx, long, seed in ((-2.2, 7.4, 1), (-0.5, 9, 2), (1.2, 6.6, 3)):
            out.append(Box(arm, (m + dx, 17.6 - long, -3.8), (1.2, long, 0.35), pale(seed), (4, 0, dx * 2), (m + dx + 0.6, 17.6, -3.7)))
    # the hood: a roof over the face, and what falls on the shoulders
    hood = cloth(SOOT, 0.6, 2)
    out += [Box("head", (-4.8, 31.8, -5.4), (9.6, 1.4, 10.2), edged(hood, BONE, 0.6, ("bottom",))), Box("head", (-4.9, 24, -5), (1, 8.4, 9.6), hood), Box("head", (3.9, 24, -5), (1, 8.4, 9.6), hood), Box("head", (-4.8, 23.6, 3.8), (9.6, 8.8, 1), hood),
            Box("head", (-3.2, 32.9, -5.2), (6.4, 0.9, 9.6), hood), Box("head", (-3, 27.6, 4.4), (6, 4.6, 1.4), hood), Box("head", (-1.6, 25.4, 5), (3.2, 4, 1.6), hood, (12, 0, 0)),
            Box("head", (-3.9, 31, -5.9), (3.9, 1.3, 1.3), edged(hood, BONE, 0.6, ("bottom",)), (0, 0, 8)), Box("head", (0, 31, -5.9), (3.9, 1.3, 1.3), edged(hood, BONE, 0.6, ("bottom",)), (0, 0, -8)),
            Box("body", (-5.6, 22.4, -3.4), (11.2, 2, 7), edged(hood, BONE, 1, ("bottom",)))]
    # white beard, eyes that shine under the hood
    beard = strands(rgb("#C9C6CC"), 1)
    out += [Box("head", (-2.4, 20.2, -4.7), (4.8, 5, 1), lobes(beard, 3, 1.6)), Box("head", (-2.8, 25, -4.5), (5.6, 0.8, 0.7), beard)]
    out += [Box("head", (x, 27.1, -4.1), (0.9, 0.8, 0.2), plain(BOLT, 0.1), glow=True) for x in (-2, 1.1)]
    # the crescent, standing in the back
    iron = plain(STEEL, 0.6)
    n, r = 17, 9.6
    for i in range(n):
        a, b = (math.radians(-215 + 250 * k / n) for k in (i, i + 1))
        at = lambda t, far: (math.cos(t) * far, 21 + math.sin(t) * far, 5.2)
        k = 1 - abs((i + 0.5) / n * 2 - 1)
        out += [bar("body", at(a, r - 0.9 * k), at(b, r - 0.9 * k), 0.4 + 1.9 * k, iron), bar("body", at(a, r + 0.55 * k), at(b, r + 0.55 * k), 0.35 + 0.5 * k, plain(tone(STEEL, 3), 0.3))]
    out += [Box("body", (-1.2, 11.6, 3), (2.4, 4, 2), plain(BONE, 0.4))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master, "reaper": reaper}
