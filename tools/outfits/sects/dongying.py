"""The swordsmen of Dongying, exiles from the island in the East: indigo, white moon, waves of the sea."""
import math

from mont_hua import tassel
from people import body, scalp, strands, tail
from tailor import Box, bar, by_side, cloth, edged, mix, over, plain, rgb, sketch, tone

INDIGO, NIGHT, FOAM, SILVER, MOON = (rgb(c) for c in ("#34508A", "#1D2542", "#EEF1F4", "#CFD6E2", "#F3EBCB"))
STRAW, WOOD, INK, ROPE, HAIR = (rgb(c) for c in ("#CDAA66", "#6E4A33", "#1B1C25", "#D9C9A0", "#20202B"))
CORD, GREY, FROST = rgb("#A8323A"), rgb("#6B7486"), rgb("#DDE3EC")
ARMS, LEGS = (("right_arm", -8, -1), ("left_arm", 4, 1)), (("right_leg", -3.9, -1), ("left_leg", -0.1, 1))

# a moon behind three rows of waves, seen from behind
CRESTS = ["..w...w...w.",
          ".wsw.wsw.wsw",
          "wsiswsiswsis"]


CREST = (0, 1, 2, 2, 1, 0)


def colour_of(paint, u, v, w, h, side):
    return paint(u, v, w, h, side) or INDIGO


def waves(inner, rows=2, line=FOAM, deep=SILVER, sides=("front", "back", "left", "right")):
    """Overlapping crests along the lower edge."""
    def paint(u, v, w, h, side):
        if side in sides:
            up = int(h - v)
            for row in range(rows):
                # each crest curls over the hollow of the one under it; the lowest row is the paler
                crest = CREST[(int(u) + 3 * row) % 6] + 2 * row
                if up == crest:
                    return line
                if up < crest:
                    return mix(deep, colour_of(inner, u, v, w, h, side), min(1, 0.25 + 0.3 * row))
        return inner(u, v, w, h, side)
    return paint


def collar(under, over_colour):
    """Two collars, one on the other, left over right."""
    white, dark = plain(under, 0.2), plain(over_colour, 0.25)
    return [bar("body", (2.2, 24.2, -2.4), (-1.6, 17.2, -2.45), 1, white), bar("body", (-2.2, 24.2, -2.35), (0.2, 19.6, -2.4), 1, white),
            bar("body", (3.3, 24.2, -2.5), (-2.7, 14.4, -2.65), 1.3, dark), bar("body", (-3.3, 24.2, -2.45), (-0.2, 19, -2.5), 1.2, dark),
            Box("body", (-3.7, 23.5, 1.7), (7.4, 1.3, 1.1), dark), Box("body", (-3.9, 23.5, -2.5), (1, 1.2, 4.5), dark), Box("body", (2.9, 23.5, -2.5), (1, 1.2, 4.5), dark)]


def hakama(paint, low=1.6, wide=1.1):
    """Trousers as wide as a skirt: the pleats of each leg open towards the ground."""
    out = []
    for leg, x, s in LEGS:
        left, right = (x - 0.45, x + 3.85) if s < 0 else (x + 0.15, x + 4.45)
        w = right - left
        out += [Box(leg, (left, low + 0.3, -2.5), (w, 11.9 - low, 5), paint(5)),
                Box(leg, (left - (wide if s < 0 else 0), low, -3), (w + wide, 12 - low, 0.5), paint(1), (8, 0, 0), (x + 2, 12, -2.7)),
                Box(leg, (left - (wide if s < 0 else 0), low, 2.5), (w + wide, 12 - low, 0.5), paint(2), (-8, 0, 0), (x + 2, 12, 2.7)),
                Box(leg, ((left - 0.2) if s < 0 else (right - 0.3), low, -2.9), (0.5, 12 - low, 5.8), paint(3), (0, 0, s * 8), ((left if s < 0 else right), 12, 0))]
    return out


def pleats(colour, seed=0, hem=None):
    inner = cloth(colour, 0.5, seed, hem)

    def paint(u, v, w, h, side):
        if side in ("front", "back") and int(u) % 2 == 1 and v < h - (1 if hem else 0):
            return tone(inner(u, v, w, h, side), -1.3)
        return inner(u, v, w, h, side)
    return paint


def sandals(sock, strap, sole=STRAW):
    out = []
    for leg, x, s in LEGS:
        inner = 0.12 if s > 0 else 0
        out += [Box(leg, (x - 0.2 + inner, 0.8, -2.2), (4.25, 3.2, 4.4), plain(sock, 0.2)), Box(leg, (x + 0.05 + inner, 0.8, -3.2), (3.8, 1.4, 1.2), plain(sock, 0.2)),
                Box(leg, (x - 0.35 + inner, 0, -3.5), (4.5, 0.8, 6), plain(sole, 0.7)), bar(leg, (x + 0.2, 1.5, -1.4), (x + 2, 2.4, -3.2), 0.5, plain(strap, 0.2)), bar(leg, (x + 3.8, 1.5, -1.4), (x + 2, 2.4, -3.2), 0.5, plain(strap, 0.2))]
    return out


def hat(rim=9, top=37.2, low=30.4):
    """A cone of straw in eight panels."""
    long = math.hypot(rim, top - low)
    half = math.tan(math.radians(22.5)) * rim

    def straw(u, v, w, h, side):
        if side not in ("front", "back"):
            return tone(STRAW, -1.6) if side == "bottom" else None
        if abs(u - w / 2) > half * v / h + min(1, v / 2):
            return None
        if side == "back":
            return tone(STRAW, -3.2)
        ring = {0: -1.1, 1: 0.5, 2: 0}[int(v) % 3]
        return tone(STRAW, -2.2 if v > h - 1 else ring + (0.5 if int(u) % 2 else 0))
    out = []
    for i in range(8):
        turn = (math.degrees(math.atan2(rim, top - low)), 45 * i, 0)
        out.append(Box("head", (-half, top - long, -0.2), (2 * half, long, 0.4), straw, turn, (0, top, 0.4)))
    out += [Box("head", (-1.1, top - 1.1, -0.7), (2.2, 1.3, 2.2), plain(tone(STRAW, -2.5), 0.4)), Box("head", (-4.9, 29.6, -4.9), (9.8, 1.1, 9.8), plain(INK, 0.2))]
    for s in (-1, 1):
        out.append(bar("head", (s * 4.75, 30, -2.6), (s * 4.5, 24.2, -3.4), 0.5, plain(CORD, 0.2)))
    return out


def jacket(colour, seed=0):
    return [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(colour, 0.6, seed))]


def square_sleeve(arm, x, s, paint, top=24.4, low=14.4, drop=4, wide=0.6):
    """The sleeve of a kimono: straight, and a pocket that hangs behind the hand."""
    return [Box(arm, (x - wide, low, -2 - wide), (4 + 2 * wide, top - low, 4 + 2 * wide), paint(1)), Box(arm, (x - wide + 0.05, low - drop, 0.4), (3.9 + 2 * wide, drop + 0.4, 2.1 + wide), paint(2))]


def disciple():
    out = body(cloth(GREY, 0.4), eyes="#31405E") + scalp(HAIR) + jacket(INDIGO) + collar(FOAM, NIGHT) + hat()
    out += hakama(lambda seed: pleats(GREY, seed), 3.4, 0.7) + sandals(FOAM, CORD)
    # a jacket mended with a paler cloth, tied with a rope of straw
    patch = {(x, y): tone(INDIGO, 1.7) for x in range(5, 8) for y in range(7, 10)}
    out += [Box("body", (-4.45, 8.6, -2.75), (8.9, 4.2, 0.5), edged(cloth(INDIGO, 0.8, 1), NIGHT, 1), (7, 0, 0), (0, 12.8, -2.5)), Box("body", (-4.45, 8.2, 2.25), (8.9, 4.6, 0.5), edged(cloth(INDIGO, 0.8, 2), NIGHT, 1), (-7, 0, 0), (0, 12.8, 2.5)),
            Box("body", (-4.35, 12, 2.1), (8.7, 12.2, 0.4), over(cloth(INDIGO, 0.6, 3), ("back", patch))),
            Box("body", (-4.7, 12, -2.85), (9.4, 1.9, 5.7), plain(NIGHT, 0.3)), Box("body", (-4.8, 12.5, -2.95), (9.6, 0.8, 5.9), plain(ROPE, 0.9)),
            Box("body", (1.2, 12, -3.5), (1.6, 1.6, 0.8), plain(ROPE, 0.8), (0, 0, 45)), bar("body", (1.8, 12.4, -3.4), (1.1, 8.4, -3.9), 0.6, plain(ROPE, 0.9)), bar("body", (2.2, 12.4, -3.4), (3, 9.2, -3.9), 0.6, plain(ROPE, 0.9))]
    for arm, x, s in ARMS:
        out += [Box(arm, (x - 0.5, 18, -2.5), (5, 6.4, 5), cloth(INDIGO, 0.6, 3 + s)), Box(arm, (x - 0.6, 17.2, -2.6), (5.2, 1.1, 5.2), plain(NIGHT, 0.3))]
        for i in range(3):
            out.append(Box(arm, (x - 0.3, 13 + i * 1.25, -2.3), (4.6, 1.1, 4.6), plain(tone(FOAM, -1 - i % 2), 0.3), (0, 0, 4 - 8 * (i % 2))))
    # the hair tied low in the neck
    out += tail("head", [(0, 26, 4), (0, 23.4, 5.2), (0, 19.6, 5), (0.2, 16.6, 4.8)], 2.2, HAIR) + [Box("head", (-1.3, 25, 3.8), (2.6, 1, 2), plain(CORD, 0.3))]
    return out


def crescent(part, centre, size, paint, turn=None):
    """A moon that is only a crescent, its points up."""
    out = []
    for i in range(-3, 4):
        a = math.radians(i * 24)
        t = size * (0.30 - 0.055 * abs(i))
        at = (centre[0] + math.sin(a) * size, centre[1] - math.cos(a) * size + size, centre[2])
        out.append(Box(part, (at[0] - size * 0.24, at[1] - t / 2, at[2] - 0.25), (size * 0.48, t, 0.5), paint, (0, 0, i * 24)))
    return out


def expert():
    out = body(cloth(NIGHT, 0.4), eyes="#3E6A9E") + scalp(HAIR) + jacket(FOAM) + collar(NIGHT, SILVER)
    out += hakama(lambda seed: pleats(NIGHT, seed, SILVER)) + sandals(FOAM, INK, INK)
    coat = lambda seed: cloth(INDIGO, 0.6, seed)
    w = 13.2
    out += [Box("body", (-4.8, 12.4, -2.95), (2.1, 11.9, 0.65), edged(coat(4), FOAM, 1, ("end",))), Box("body", (2.7, 12.4, -2.95), (2.1, 11.9, 0.65), edged(coat(5), FOAM, 1, ("start",))),
            Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), coat(6)), Box("body", (-4.85, 12.4, -2.4), (0.5, 9, 4.8), coat(7)), Box("body", (4.35, 12.4, -2.4), (0.5, 9, 4.8), coat(8))]
    # the sea climbs along the skirt of the coat
    sea = lambda seed: waves(cloth(INDIGO, 0.8, seed), 2)
    out += [Box("body", (-5.1, w - 8, -3.4), (3.4, 8, 0.5), sea(1), (9, 0, -6), (-3.4, w, -3)), Box("body", (1.7, w - 8, -3.4), (3.4, 8, 0.5), sea(2), (9, 0, 6), (3.4, w, -3)),
            Box("body", (-5.1, w - 9, 2.7), (5.1, 9, 0.5), sea(3), (-12, 0, -4), (-3, w, 3)), Box("body", (0, w - 9, 2.7), (5.1, 9, 0.5), sea(4), (-12, 0, 4), (3, w, 3))]
    out += [Box("body", (-4.6, 11.9, -2.9), (9.2, 2.6, 5.6), plain(CORD, 0.25)), Box("body", (-4.7, 12.8, -3), (9.4, 0.7, 5.8), plain(SILVER, 0.3))]
    out += tassel("body", (-2.6, 12.4, -3.4), CORD, SILVER)
    # the clasp that holds the coat, and the moon in the back
    out += [bar("body", (-2.8, 18.6, -3.2), (2.8, 18.6, -3.2), 0.5, plain(FOAM, 0.2)), Box("body", (-0.7, 17.9, -3.7), (1.4, 1.4, 0.8), plain(SILVER, 0.4), (0, 0, 45))]
    moon = sketch(["..www..", ".wws...", "wws....", "wws....", "wws....", ".wws..w", "..wwww."], {"w": FOAM, "s": SILVER})
    out.append(Box("body", (-3.5, 14, 2.9), (7, 7, 0.4), lambda u, v, ww, h, side: moon.get((int(u), int(v))) if side == "back" else None))
    for arm, x, s in ARMS:
        # one armoured arm, one sleeve: the arm of the sword must be free
        if s > 0:
            out += square_sleeve(arm, x, s, lambda seed: waves(cloth(INDIGO, 0.7, seed), 1) if seed == 2 else coat(seed))
        else:
            out += [Box(arm, (x - 0.45, 18.4, -2.45), (4.9, 6, 4.9), coat(3)), Box(arm, (x - 0.3, 13, -2.3), (4.6, 5.6, 4.6), plain(NIGHT, 0.25)),
                    Box(arm, (x - 0.75, 13.4, -1.7), (0.6, 5, 3.4), edged(plain(SILVER, 0.4), tone(SILVER, -3), 1, ("top", "bottom"))), Box(arm, (x - 0.5, 14.2, -2.5), (5, 0.7, 5), plain(CORD, 0.3)), Box(arm, (x - 0.5, 16.8, -2.5), (5, 0.7, 5), plain(CORD, 0.3))]
            for i in range(3):
                out.append(Box(arm, (x - 1.2 - i * 0.25, 22.8 - i * 1.7, -3 - i * 0.1), (3.6, 1.9, 6 + i * 0.2), edged(plain(tone(NIGHT, 1), 0.3), SILVER, 0.6), (0, 0, -16), (x + 2, 24, 0)))
    # a band with a plate, a high tail with a white cord
    out += [Box("head", (-4.55, 29.6, -4.55), (9.1, 1.3, 9.1), plain(NIGHT, 0.25)), Box("head", (-1.9, 29.4, -5), (3.8, 1.7, 0.6), plain(SILVER, 0.5)), Box("head", (-0.6, 29.8, -5.25), (1.2, 0.9, 0.4), plain(INDIGO, 0.2)),
            Box("head", (-1.5, 31.6, 1.8), (3, 1.8, 3), strands(HAIR, 2), (-25, 0, 0)), Box("head", (-1.7, 32.2, 3.5), (3.4, 1, 1.8), plain(FOAM, 0.2), (-25, 0, 0)),
            bar("head", (-0.6, 29.8, 4.6), (-2.4, 23.4, 6), 0.8, plain(NIGHT, 0.3)), bar("head", (0.6, 29.8, 4.6), (1.8, 21.8, 6.2), 0.8, plain(NIGHT, 0.3))]
    out += tail("head", [(0, 32.8, 4), (0, 33.4, 5.8), (0, 31.4, 7.6), (0.2, 27.4, 8), (0.3, 23, 7), (0.2, 19.8, 6.6)], 2.7, HAIR)
    return out


def half_mask():
    """The lower face under red lacquer: a nose, a grin of teeth and two fangs."""
    lacquer, silver = plain(CORD, 0.35), plain(SILVER, 0.4)
    teeth = lambda u, v, w, h, side: FOAM if int(u) % 2 == 0 else INK
    return [Box("head", (-3.4, 24, -5), (6.8, 2.6, 1.1), lacquer), Box("head", (-1.2, 25.6, -5.5), (2.4, 1.5, 1), lacquer), Box("head", (-2.3, 23.3, -5.1), (4.6, 1.3, 1.5), lacquer),
            Box("head", (-4.5, 24.4, -4.5), (1.2, 2.8, 3.6), lacquer), Box("head", (3.3, 24.4, -4.5), (1.2, 2.8, 3.6), lacquer),
            bar("head", (-3.3, 26.5, -5.1), (-1.1, 27, -5.3), 0.45, silver), bar("head", (3.3, 26.5, -5.1), (1.1, 27, -5.3), 0.45, silver),
            Box("head", (-2.5, 24.5, -5.3), (5, 1, 0.5), teeth), Box("head", (-3.1, 24.1, -5.5), (0.8, 1.7, 0.7), plain(FOAM, 0.1)), Box("head", (2.3, 24.1, -5.5), (0.8, 1.7, 0.7), plain(FOAM, 0.1)), bar("head", (-3.9, 24.4, -4.7), (-2.2, 23.4, -5.3), 0.45, silver), bar("head", (3.9, 24.4, -4.7), (2.2, 23.4, -5.3), 0.45, silver)]


def master():
    out = body(cloth(NIGHT, 0.4), eyes="#7FA6D8", brow="#C8D0DC") + scalp(FROST) + jacket(NIGHT) + collar(SILVER, INDIGO)
    out += hakama(lambda seed: waves(pleats(NIGHT, seed), 2, SILVER, INDIGO), 1.4, 1.4) + sandals(FOAM, INK, INK) + half_mask()
    lined = lambda paint: by_side(paint, front=cloth(INDIGO, 0.5, 2))
    w = 24
    # the great white coat worn on the shoulders, that goes down into the blue of the sea
    falling = lambda seed, rows=3: waves(cloth(FOAM, 0.7, seed, fade=INDIGO), rows)
    out += [Box("body", (-6, w - 21.6, 3.1), (6.05, 21.6, 0.5), lined(falling(1)), (-13, 0, -4), (-3, w, 3.1)), Box("body", (-0.05, w - 21.6, 3.1), (6.05, 21.6, 0.5), lined(falling(2)), (-13, 0, 4), (3, w, 3.1)),
            Box("body", (-6.3, w - 1.2, -1.2), (12.6, 1.3, 4.8), plain(FOAM, 0.3)),
            Box("body", (-5, w - 0.4, 2.2), (10, 2.6, 0.7), by_side(edged(cloth(FOAM, 0.4), SILVER, 1, ("top",)), front=cloth(INDIGO, 0.4)), (-14, 0, 0), (0, w, 2.4))]
    for s in (-1, 1):
        # its two fronts hang from the shoulders, open on the chest
        out += [Box("body", (s * 4.4 - 1.1, w - 19, -3.35), (2.2, 19, 0.5), by_side(edged(falling(3 + s, 2), SILVER, 1, ("end",) if s < 0 else ("start",)), back=cloth(INDIGO, 0.5)), (5, 0, s * 5), (s * 4, w, -3)),
                bar("body", (s * 4.4, 23.4, -3.3), (s * 0.5, 21.2, -3.5), 0.6, plain(CORD, 0.3))]
    out += [Box("body", (-0.8, 20.4, -4), (1.6, 1.6, 0.8), plain(SILVER, 0.4), (0, 0, 45)), bar("body", (-0.3, 20.6, -3.7), (-0.8, 16.6, -3.8), 0.5, plain(CORD, 0.3)), bar("body", (0.3, 20.6, -3.7), (0.9, 17.4, -3.8), 0.5, plain(CORD, 0.3))]
    # the full moon in the back, in relief, cut by the waves; it follows the slope of the coat
    for i, (row, half) in enumerate(((0, 1.6), (1, 2.7), (2, 3.3), (3, 3.6), (4, 3.6), (5, 3.3), (6, 2.7), (7, 1.6))):
        y = 20.6 - row
        out.append(Box("body", (-half, y - 1, 3.55), (2 * half, 1, 0.9), plain(tone(MOON, -0.35 * (row > 4)), 0.25), (-13, 0, 0), (0, w, 3.1)))
    out += [Box("body", (-5.4, 11.4 - i * 1.1, 3.5), (10.8, 3, 1.1 + i * 0.3), over(lambda u, v, ww, h, side: None if side in ("back", "top") and v < 3 else FOAM, ("back", sketch(CRESTS, {"w": FOAM, "s": SILVER, "i": INDIGO}, (-(i % 2) * 2, 0)))),
                (-13, 0, 0), (0, w, 3.1)) for i in range(2)]
    # the rope of the shrines around the waist, thick and twisted, with its papers
    twist = lambda u, v, ww, h, side: tone(ROPE, 1 if (int(u) + int(v)) % 3 else -1.4)
    out += [Box("body", (-4.7, 11.7, -3), (9.4, 2.9, 6), plain(CORD, 0.25)), Box("body", (-5.1, 12.2, -3.5), (10.2, 1.7, 7), twist), Box("body", (-1.3, 11.8, -4.4), (2.6, 2.4, 1.2), twist, (0, 0, 45))]
    paper = plain(FOAM, 0.15)
    for x in (-3.4, 3.4):
        out += [Box("body", (x - 0.7, 10.6, -4), (1.4, 1.7, 0.3), paper), Box("body", (x - 0.2, 9.2, -4.2), (1.4, 1.7, 0.3), paper), Box("body", (x - 0.8, 7.8, -4.4), (1.4, 1.7, 0.3), paper)]
    out += tassel("body", (0, 11.6, -4.4), CORD, ROPE)
    for arm, x, s in ARMS:
        edge = x if s < 0 else x + 4
        # sleeves of night, plates laced in red on the shoulders
        out += square_sleeve(arm, x, s, lambda seed: waves(cloth(NIGHT, 0.7, seed), 1, SILVER, INDIGO) if seed == 2 else edged(cloth(NIGHT, 0.6, seed), SILVER, 1), drop=5, wide=0.7)
        for i in range(4):
            out.append(Box(arm, (min(edge, edge + s * 1.2) + s * i * 0.32, 22.8 - i * 1.65, -3.3), (1.2, 1.9, 6.6), edged(plain(tone(INK, 1.4), 0.3), CORD if i % 2 else SILVER, 0.6), (0, 0, s * 12), (edge, 24, 0)))
        out.append(Box(arm, (x - 0.9, 24, -3.1), (5.8, 0.9, 6.2), edged(plain(tone(INK, 1.4), 0.3), SILVER, 0.6), (0, 0, s * 8), (x + 2, 24, 0)))
    # hair white as frost: a high tail under a crescent of silver
    out += [Box("head", (-1.7, 31.8, 0.6), (3.4, 2.6, 3.4), strands(FROST, 2)), Box("head", (-2, 32, 0.3), (4, 0.9, 4), plain(CORD, 0.3))]
    out += crescent("head", (0, 32.2, -0.4), 3.4, plain(tone(SILVER, 0.6), 0.4))
    out += tail("head", [(0, 33.4, 3.6), (0, 33.6, 5.6), (0, 31.4, 7.4), (0, 27.4, 8), (0, 24, 7.6), (0.2, 21.8, 7)], 3, FROST)
    out += [Box("head", (s * 4.3 - 0.4, 19, -4), (0.8, 6.4, 1.2), strands(FROST, 3)) for s in (-1, 1)]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
