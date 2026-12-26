"""The sect of Wudang: white mist, deep blue and ink, everything falls and nothing is stiff."""
import math

from mont_hua import boots, tassel
from people import body, strands
from tailor import Box, bar, by_side, cloth, edged, over, plain, rgb, sketch, tone

MIST, DEEP, INK, PEARL, JADE = (rgb(c) for c in ("#ECEFEE", "#26416B", "#1B1D22", "#A9B2B8", "#8FBFA8"))
NIGHT, SILVER, WOOD, HAIR, AGED = (rgb(c) for c in ("#22365C", "#D5D9E2", "#7A5236", "#23232B", "#DADCE2"))
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))

BANK = ["..pp..",
        ".pwwp.",
        "pwwwwp",
        "wwwwww",
        "wwwwww"]
TAIJI = ["...ssss...",
         ".sswwwwss.",
         ".swwwwwks.",
         "swwkwwwkks",
         "swwwwwkkks",
         "swwwkkkkks",
         "swwkkkwkks",
         ".swkkkkks.",
         ".sskkkkss.",
         "...ssss..."]
# the rows of the disc that share a width: first row, count, first column, width
ROWS = ((0, 1, 3, 4), (1, 2, 1, 8), (3, 4, 0, 10), (7, 2, 1, 8), (9, 1, 3, 4))


def swept(colour):
    """Hair drawn up from the forehead and the neck: no lock falls on the face."""
    s = strands(colour)
    return [Box("head", (-4.35, 30.4, -4.35), (8.7, 1.95, 8.7), s), Box("head", (-4.35, 24.8, 0.8), (8.7, 5.8, 3.55), s),
            Box("head", (-4.35, 27.4, -2.4), (0.5, 3.2, 3.4), s), Box("head", (3.85, 27.4, -2.4), (0.5, 3.2, 3.4), s)]


def topknot(colour, low=32, band=NIGHT):
    s = strands(colour, 2)
    return [Box("head", (-1.3, low, -0.3), (2.6, 1.2, 2.6), s), Box("head", (-1.5, low + 0.4, -0.5), (3, 0.8, 3), plain(band, 0.3)), Box("head", (-1.8, low + 1.2, -0.8), (3.6, 2.4, 3.6), s),
            Box("head", (-1.1, low + 3.5, -0.1), (2.2, 0.8, 2.2), s)]


def crossed(colour, thick=1.5):
    """A crossed collar, left over right, that goes round the neck."""
    c = plain(colour, 0.25)
    return [bar("body", (3.2, 24, -2.5), (-2.9, 14, -2.6), thick, c), bar("body", (-3.2, 24, -2.35), (0, 19.2, -2.45), thick, c), Box("body", (-3.9, 23.4, 1.7), (7.8, 1.4, 1.2), c),
            Box("body", (-3.95, 23.4, -2.6), (1.1, 1.3, 4.6), c), Box("body", (2.85, 23.4, -2.6), (1.1, 1.3, 4.6), c)]


def skirt(top, low, paint, lean=8, half=4.7, deep=2.4):
    """Four panels that open towards the ground; paint(seed) gives the cloth of each."""
    h = top - low
    return [Box("body", (-half, low, -deep - 0.5), (half * 2, h, 0.5), paint(1), (lean, 0, 0), (0, top, -deep - 0.2)), Box("body", (-half, low, deep), (half * 2, h, 0.5), paint(2), (-lean, 0, 0), (0, top, deep + 0.2)),
            Box("body", (-half - 0.3, low, -deep), (0.5, h, deep * 2), paint(3), (0, 0, -lean), (-half, top, 0)), Box("body", (half - 0.2, low, -deep), (0.5, h, deep * 2), paint(4), (0, 0, lean), (half, top, 0))]


def wide_sleeve(arm, x, top, low, paint, lean=8, half=2.8):
    """A sleeve in three panels, open around the hand; nothing on the inner side, that would cut the chest."""
    m, h = x + 2, top - low
    outer = Box(arm, (m - half - 0.2, low - 0.4, -half), (0.5, h + 0.4, half * 2), paint(3), (0, 0, -lean), (m - half, top, 0)) if x < 0 else Box(
        arm, (m + half - 0.3, low - 0.4, -half), (0.5, h + 0.4, half * 2), paint(4), (0, 0, lean), (m + half, top, 0))
    return [Box(arm, (m - half, low, -half - 0.2), (half * 2, h, 0.5), paint(1), (lean, 0, 0), (m, top, -half)), Box(arm, (m - half, low - 0.8, half - 0.3), (half * 2, h + 0.8, 0.5), paint(2), (-lean - 4, 0, 0), (m, top, half)), outer]


def disciple():
    out = body(cloth(MIST, 0.4)) + swept(HAIR) + topknot(HAIR) + boots(INK, MIST, 1.8) + crossed(NIGHT)
    white = cloth(MIST, 0.6)
    blue, light = plain(NIGHT, 0.25), plain(tone(DEEP, 1.8), 0.25)
    out.append(Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), white))
    # two long panels slit on the sides, with a thick border
    panel = lambda seed: edged(edged(cloth(MIST, 0.9, seed), NIGHT, 1, ("start", "end")), NIGHT, 2)
    out += skirt(12.8, 3.4, panel, 7, 4.5)[:2]
    out += [Box("body", (-4.6, 11.8, -2.75), (9.2, 2.2, 5.5), blue), Box("body", (-1, 11.8, -3.4), (2, 2.2, 0.8), light),
            Box("body", (-1.5, 5.6, -4.1), (1.2, 6.6, 0.4), light, (5, 0, -4), (-0.9, 12, -3.3)), Box("body", (0.3, 6.8, -4.1), (1.2, 5.4, 0.4), light, (5, 0, 5), (0.9, 12, -3.3))]
    out += tassel("body", (2.6, 12, -3.5), tone(DEEP, 1.8), NIGHT)
    # a band on the forehead, stockings tied under the knee
    out += [Box("head", (-4.5, 29.9, -4.5), (9, 1, 9), blue)] + [Box(leg, (x, 6, -2.4), (4.4, 0.8, 4.8), blue) for leg, x in (("right_leg", -4.25), ("left_leg", -0.1))]
    for arm, x, s in ARMS:
        edge = x - 0.9 if s < 0 else x + 4.9
        # full sleeves tied at the wrist
        out += [Box(arm, (x - 0.35, 19, -2.35), (4.7, 5.3, 4.7), white), Box(arm, (x - 0.9, 15, -2.9), (5.8, 5.2, 5.8), cloth(MIST, 0.9, 4 + s)), Box(arm, (x - 0.45, 13.4, -2.45), (4.9, 1.8, 4.9), blue),
                Box(arm, (edge - 0.3, 13.8, -0.8), (0.6, 1.1, 1.6), blue, (45, 0, 0)), Box(arm, (edge - 0.2, 11.4, -0.9), (0.4, 2.8, 0.7), blue, (14, 0, 0), (edge, 14.2, 0)), Box(arm, (edge - 0.2, 11.8, 0.2), (0.4, 2.4, 0.7), blue, (-14, 0, 0), (edge, 14.2, 0))]
    # the wooden pin, the bow and its two long ends in the back
    out += [bar("head", (-3.6, 34.2, 1), (3.6, 34.8, 1), 0.6, plain(WOOD, 0.4)), Box("head", (-2.6, 32.2, 2.6), (2.4, 1.5, 0.9), blue, (0, 0, -14)), Box("head", (0.2, 32.2, 2.6), (2.4, 1.5, 0.9), blue, (0, 0, 14)),
            Box("head", (-1.8, 17.4, 4.7), (1.5, 14.6, 0.4), edged(cloth(NIGHT, 0.8, 1), MIST, 1), (-6, 0, -4), (-0.8, 32, 4.7)), Box("head", (0.3, 19.4, 4.7), (1.5, 12.6, 0.4), edged(cloth(NIGHT, 0.8, 2), MIST, 1), (-6, 0, 5), (0.8, 32, 4.7)),
            Box("head", (-1.2, 31.9, 3), (2.4, 0.9, 2.1), blue)]
    return out


def hat():
    """The black hat with a hard brim; the topknot goes through it."""
    black, rim = plain(INK, 0.3), plain(tone(INK, 1.6), 0.3)
    return [Box("head", (-6.4, 30.7, -4.4), (12.8, 0.8, 8.8), rim), Box("head", (-4.4, 30.7, -6.4), (8.8, 0.8, 12.8), rim), Box("head", (-5.5, 30.65, -5.5), (11, 0.8, 11), rim),
            Box("head", (-4.8, 31.3, -4.8), (9.6, 2, 9.6), black), Box("head", (-5, 31.4, -5), (10, 0.7, 10), plain(PEARL, 0.3)), Box("head", (-3.6, 33.2, -3.4), (7.2, 0.8, 7.2), black),
            Box("head", (-0.8, 31.7, -5.4), (1.6, 1.6, 0.6), plain(JADE, 0.4))]


def expert():
    out = body(cloth(DEEP, 0.4)) + swept(HAIR) + topknot(HAIR, 33) + hat() + boots(INK, MIST, 1.8) + crossed(tone(DEEP, -3), 1.2)
    blue, grey = cloth(DEEP, 0.7), cloth(PEARL, 0.6, 4)
    on_blue, on_grey = {"w": MIST, "p": PEARL}, {"w": MIST, "p": DEEP}
    clouded = lambda seed: over(cloth(DEEP, 0.9, seed), *((side, sketch(BANK, on_blue, (0, 6))) for side in ("front", "back", "left", "right")))
    out.append(Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), blue))
    out += skirt(13, 1.7, lambda seed: edged(cloth(DEEP, 0.9, seed), MIST, 1), 5, 4.6)
    # the long vest without sleeves, open in front
    out += [Box("body", (-4.8, 12.4, -3), (2, 11.9, 0.7), edged(grey, MIST, 1, ("end",))), Box("body", (2.8, 12.4, -3), (2, 11.9, 0.7), edged(grey, MIST, 1, ("start",))), Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), grey),
            Box("body", (-4.85, 12.4, -2.4), (0.5, 9, 4.8), grey), Box("body", (4.35, 12.4, -2.4), (0.5, 9, 4.8), grey)]
    w = 13.2
    # banks of mist climb on the grey of the lower panels
    drift = lambda seed, at, *sides: over(edged(cloth(PEARL, 0.9, seed), MIST, 1, sides), *((side, sketch(BANK, on_grey, at)) for side in ("front", "back")))
    out += [Box("body", (-5.2, w - 10, -3.6), (3.6, 10, 0.5), drift(5, (-1, 5), "end"), (9, 0, -6), (-3.4, w, -3.2)), Box("body", (1.6, w - 10, -3.6), (3.6, 10, 0.5), drift(6, (-1, 5), "start"), (9, 0, 6), (3.4, w, -3.2)),
            Box("body", (-5.2, w - 10.6, 3), (5, 10.6, 0.5), drift(7, (0, 6)), (-10, 0, -4), (-3, w, 3.2)), Box("body", (0.2, w - 10.6, 3), (5, 10.6, 0.5), drift(8, (-1, 6)), (-10, 0, 4), (3, w, 3.2))]
    # a cord of white silk, twice round the waist, with a disc of jade
    silk = plain(MIST, 0.5)
    out += [Box("body", (-5, 12.8, -3.3), (10, 0.9, 6.6), silk), Box("body", (-5.1, 11.6, -3.4), (10.2, 0.9, 6.8), silk), Box("body", (-0.8, 11.7, -4), (1.6, 1.9, 0.8), silk, (0, 0, 45)), bar("body", (0, 12, -3.9), (0, 9.8, -4.3), 0.4, silk)]
    out += [Box("body", (-1.5, 7.2, -4.7), (3, 2, 0.6), plain(JADE, 0.5)), Box("body", (-1, 6.7, -4.7), (2, 3, 0.6), plain(JADE, 0.5)), Box("body", (-0.5, 7.7, -4.85), (1, 1, 0.3), plain(INK, 0.1)), Box("body", (-0.6, 3.6, -4.8), (1.2, 3.2, 0.7), cloth(MIST, 1.2, 2))]
    for arm, x, _ in ARMS:
        lined = lambda seed: by_side(clouded(seed), **{side: cloth(MIST, 0.6) for side in {1: ("back",), 2: ("front",), 3: ("left",), 4: ("right",)}[seed]})
        out += [Box(arm, (x - 0.45, 18.6, -2.45), (4.9, 5.7, 4.9), blue), Box(arm, (x - 0.55, 23.4, -2.7), (5.1, 1.2, 5.4), edged(grey, MIST, 0.6))] + wide_sleeve(arm, x, 22, 12.8, lined, 11, 2.7)
    # the sword in the back: black scabbard, hilt over the right shoulder, strap across the chest
    a, b = (-3.4, 23.6, 4.6), (4.8, 9.2, 5)
    at = lambda k: tuple(p + (q - p) * k for p, q in zip(a, b))
    metal = plain(SILVER, 0.4)
    out += [bar("body", a, b, 1.3, plain(INK, 0.3)), bar("body", at(0.04), at(0.12), 1.6, metal), bar("body", at(0.45), at(0.5), 1.6, metal), bar("body", at(0.93), at(1.02), 1.6, metal),
            bar("body", at(-0.05), at(0), 2.4, metal), bar("body", at(-0.3), at(-0.05), 0.9, plain(NIGHT, 0.4)), bar("body", at(-0.36), at(-0.3), 1.5, plain(JADE, 0.4)),
            bar("body", (-3.4, 24.2, -3), (4.6, 13.6, -3.2), 0.8, plain(INK, 0.3))]
    return out


def feathers(seed=0, tip=2):
    """Crane feathers side by side: three pixels wide, white, the end dipped in ink."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return MIST if side == "top" else None
        place = (int(u) + seed) % 3
        end = h - (0 if place == 1 else 1)
        if v > end:
            return None
        return tone(INK, 0.6 if place == 1 else 0) if v > end - tip else tone(MIST, {0: -0.9, 1: 0, 2: -0.3}[place])
    return paint


def lotus():
    """A crown of jade petals around the topknot, held by a silver pin."""
    out = [Box("head", (-2.4, 32, -1.4), (4.8, 0.9, 4.8), plain(SILVER, 0.4))]
    for ring, (count, tall, far, lean) in enumerate(((8, 2.6, 2.9, 32), (6, 4, 2.4, 12))):
        for i in range(count):
            a = 360 * (i + ring * 0.5) / count
            at = (math.sin(math.radians(a)) * far, 32.7, 1 - math.cos(math.radians(a)) * far)
            petal = edged(plain(tone(JADE, ring * 1.2), 0.4), tone(JADE, 3), 1, ("top",))
            # rotation() tips the petal outwards first, then sends it round the crown
            out.append(Box("head", (at[0] - 1.1, 32.7, at[2] - 0.2), (2.2, tall, 0.45), petal, (-lean, -a, 0), at))
    silver = plain(SILVER, 0.4)
    return out + [bar("head", (-5, 34, 1), (5, 34, 1), 0.55, silver), Box("head", (4.6, 33.4, 0.4), (1.2, 1.2, 1.2), silver, (0, 0, 45)), Box("head", (-5.4, 33.6, 0.6), (0.8, 0.8, 0.8), silver)]


def master():
    out = body(cloth(INK, 0.4), eyes="#3C5C66", brow="#DADCE2") + swept(AGED) + topknot(AGED, 32, SILVER) + lotus() + boots(INK, MIST, 1.8) + crossed(MIST, 1.3)
    black, white = cloth(INK, 0.7), cloth(MIST, 0.6, 4)
    out.append(Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), black))
    out += skirt(13, 1.7, lambda seed: edged(cloth(INK, 1, seed), MIST, 1), 5, 4.6)
    # the crane coat: open in front, its panels end in feathers laid in tiers
    out += [Box("body", (-4.9, 12.4, -3), (2, 11.9, 0.7), edged(white, INK, 1, ("end",))), Box("body", (2.9, 12.4, -3), (2, 11.9, 0.7), edged(white, INK, 1, ("start",))), Box("body", (-4.9, 11, 2.3), (9.8, 13.3, 0.7), white),
            Box("body", (-4.95, 11, -2.4), (0.5, 12, 4.8), white), Box("body", (4.45, 11, -2.4), (0.5, 12, 4.8), white)]
    top = 13.4
    for tier, long in enumerate((12, 7.8, 3.8)):
        z, low = 2.7 + tier * 0.55, top - long
        f = feathers(tier, 1 if tier else 2)
        out += [Box("body", (-5.6, low, z), (5.6, long, 0.45), f, (-13, 0, -5), (-3, top, z)), Box("body", (0, low, z), (5.6, long, 0.45), f, (-13, 0, 5), (3, top, z))]
        for s in (-1, 1):
            out.append(Box("body", (s * (5 + tier * 0.5) - 0.2, low, -2.7), (0.45, long, 5.7), f, (0, 0, s * 12), (s * 5, top, 0)))
            if tier < 2:
                out.append(Box("body", (s * 4 - 1.5, low, -3.3 - tier * 0.4), (3, long, 0.45), f, (8, 0, s * 8), (s * 4, top, -3)))
    for arm, x, s in ARMS:
        edge = x if s < 0 else x + 4
        falling = lambda seed: by_side(edged(cloth(INK, 0.9, seed), MIST, 1), **{{1: "back", 2: "front", 3: "left", 4: "right"}[seed]: cloth(MIST, 0.6, seed)})
        out += [Box(arm, (x - 0.45, 18, -2.45), (4.9, 6.2, 4.9), black)] + wide_sleeve(arm, x, 20.6, 12.4, falling, 12, 2.7)
        # shoulders like folded wings
        out += [Box(arm, (x - 0.9, 23.7, -3.3), (5.8, 1.2, 6.6), edged(white, INK, 0.6), (0, 0, s * 10), (x + 2, 24, 0)), Box(arm, (edge - 1.4 + s * 0.6, 24.8, -2.6), (2.8, 0.9, 5.2), white, (0, 0, s * 20), (edge, 24.6, 0))]
        for tier, long in enumerate((7.4, 4.6)):
            far = edge + s * (0.6 + tier * 0.6)
            out += [Box(arm, (far - 0.2, 24.6 - long, -3.3), (0.45, long, 6.6), feathers(tier, 1 + (tier == 0)), (0, 0, s * 16), (far, 24.6, 0))]
            out += [Box(arm, (x - 0.9, 24.4 - long, z - 0.2), (5.8, long, 0.45), feathers(tier + 1, 1 + (tier == 0)), (turn, 0, 0), (x + 2, 24.4, z)) for z, turn in ((-3.1 - tier * 0.4, 9), (3.1 + tier * 0.4, -9))]
    # the belt and the horsetail whisk that hangs from it
    silver = plain(SILVER, 0.4)
    out += [Box("body", (-4.9, 11.8, -3.15), (9.8, 2.4, 6), edged(plain(INK, 0.3), SILVER, 1, ("top",))), Box("body", (-1.2, 11.7, -3.8), (2.4, 2.6, 0.7), silver), Box("body", (-0.7, 12.2, -4.05), (1.4, 1.6, 0.5), plain(JADE, 0.5))]
    out += [bar("body", (2, 16, -3.9), (2.9, 10.6, -4.5), 0.7, plain(WOOD, 0.4)), Box("body", (2.2, 9.8, -5.2), (1.5, 1.1, 1.5), silver), Box("body", (1.9, 3.4, -5.4), (2.1, 6.6, 1.8), strands(AGED, 1), (0, 0, 3), (3, 10, -4.5)), Box("body", (1.6, 15.8, -4.3), (0.9, 0.9, 0.9), silver)]
    # the two principles, in relief in the back
    colours = {"s": JADE, "w": MIST, "k": INK}
    disc = sketch(TAIJI, colours)
    part = lambda row, column: lambda u, v, w, h, side: disc[int(u) + column, int(v) + row] if side == "back" else tone(JADE, -1)
    out += [Box("body", (-column - wide + 5, 23.4 - row - count, 3), (wide, count, 2), part(row, column)) for row, count, column, wide in ROWS]
    # the beard down to the belt, the moustache, the end of the hair in the neck
    old = strands(AGED, 1)
    out += [Box("head", (-2.6, 20.4, -4.9), (5.2, 4.8, 1.1), old), Box("head", (-1.8, 17, -4.8), (3.6, 3.6, 0.9), strands(AGED, 2)), Box("head", (-0.9, 15, -4.7), (1.8, 2.2, 0.7), strands(AGED, 3)),
            Box("head", (-3, 25, -4.6), (2.6, 0.8, 0.7), old, (0, 0, 14)), Box("head", (0.4, 25, -4.6), (2.6, 0.8, 0.7), old, (0, 0, -14))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
