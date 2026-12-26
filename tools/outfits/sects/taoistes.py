"""The Celestial Masters of Mount Longhu: ochre and scarlet, square sleeves, talismans and thunder."""
from mont_hua import crossed
from people import body, strands
from tailor import Box, bar, by_side, cloth, edged, over, plain, rgb, sketch, tone

OCHRE, SCARLET, BLACK, NIGHT, GOLD = (rgb(c) for c in ("#D9A02F", "#B3261E", "#26211F", "#24345C", "#E3B23C"))
PAPER, CINNABAR, WOOD, WHITE, ROPE = (rgb(c) for c in ("#F2D675", "#C2301F", "#5B3528", "#ECE7DC", "#B98F55"))
TIGER, HAIR, SILVER_HAIR = (rgb(c) for c in ("#DE8A34", "#2A2321", "#DDDEE4"))
ARMS = (("right_arm", -6, -1), ("left_arm", 6, 1))

WRIT = ["...", "r.r", ".r.", ".r.", "rr.", ".r.", "..."]
# whole and broken lines, for the hems
TRIGRAMS = [["ggg", "...", "g.g", "...", "ggg"], ["g.g", "...", "ggg", "...", "g.g"]]
DISC = ["..wwkk..",
        ".wwwwkk.",
        "wwwkwwkk",
        "wwwwwwkk",
        "wwkkkkkk",
        "wwkkwkkk",
        ".wwkkkk.",
        "..wwkk.."]


def writ(part, low, turn=None, around=None, long=6.5, thick=0.35):
    """A paper talisman with its red signs, on both sides."""
    signs = sketch(WRIT, {"r": CINNABAR})
    return Box(part, low, (3, long, thick), over(plain(PAPER, 0.25), ("front", signs), ("back", signs)), turn, around)


def hair_under(colour, low=25.4):
    """The hair that shows under a hat: temples and nape."""
    s = strands(colour)
    return [Box("head", (-4.35, low, 0.6), (8.7, 7, 3.8), s), Box("head", (-4.35, 27, -2.2), (0.5, 5, 3), s), Box("head", (3.85, 27, -2.2), (0.5, 5, 3), s),
            Box("head", (-4.4, 26, -4.2), (0.6, 5, 1.2), s), Box("head", (3.8, 26, -4.2), (0.6, 5, 1.2), s)]


def beard(colour, long):
    """A moustache and a beard in three locks."""
    s = strands(colour, 1)
    return [Box("head", (-2.4, 25.3, -4.5), (2.1, 0.8, 0.6), s, (0, 0, 14)), Box("head", (0.3, 25.3, -4.5), (2.1, 0.8, 0.6), s, (0, 0, -14)),
            Box("head", (-1.4, 25.2 - long, -4.9), (2.8, long, 0.9), s, (4, 0, 0), (0, 25, -4.4)),
            Box("head", (-2.7, 25.6 - long * 0.7, -4.6), (1.5, long * 0.7, 0.7), s, (3, 0, -3), (-2, 25, -4.4)),
            Box("head", (1.2, 25.6 - long * 0.7, -4.6), (1.5, long * 0.7, 0.7), s, (3, 0, 3), (2, 25, -4.4))]


def shoes(colour, sole, thick, leg_colour, high):
    """Shoes or boots: leg, foot, rounded toe and a sole."""
    out = []
    for leg, x in (("right_leg", -3.9), ("left_leg", -0.1)):
        out += [Box(leg, (x - 0.15, high, -2.15), (4.2, 12 - high, 4.3), cloth(leg_colour, 0.4, 5)),
                Box(leg, (x - 0.3, 0, -2.3), (4.5, high, 4.6), plain(colour, 0.3)),
                Box(leg, (x + 0.1, thick, -3.5), (3.7, 1.5, 1.4), plain(colour, 0.3)),
                Box(leg, (x - 0.35, 0, -3.6), (4.55, thick, 6), plain(sole, 0.2))]
    return out


def skirt(colour, top, bottom, open_by, hem=None, seed=0):
    """A robe closed all around that opens towards the ground."""
    long = top - bottom
    c = lambda k: cloth(colour, 0.7, seed + k, hem)
    return [Box("body", (-4.7, bottom, -2.95), (9.4, long, 0.5), c(1), (open_by, 0, 0), (0, top, -2.7)),
            Box("body", (-4.7, bottom, 2.45), (9.4, long, 0.5), c(2), (-open_by, 0, 0), (0, top, 2.7)),
            Box("body", (-4.85, bottom, -2.7), (0.5, long, 5.4), c(3), (0, 0, -open_by), (-4.6, top, 0)),
            Box("body", (4.35, bottom, -2.7), (0.5, long, 5.4), c(4), (0, 0, open_by), (4.6, top, 0))]


def disciple():
    out = body(cloth(WHITE, 0.4)) + hair_under(HAIR) + shoes(BLACK, tone(WHITE, -1), 0.5, WHITE, 1.8)
    ochre = cloth(OCHRE, 0.5)
    out += [Box("body", (-4.35, 12, -2.35), (8.7, 12.3, 4.7), ochre)] + skirt(OCHRE, 12.8, 3.4, 7, BLACK)
    # gaiters tied under the knee
    for leg, x in (("right_leg", -3.9), ("left_leg", -0.1)):
        out.append(Box(leg, (x - 0.3, 3, -2.3), (4.5, 0.7, 4.6), plain(BLACK, 0.2)))
    # the wide black collar, thicker than elsewhere, and a yoke on the back
    ink = plain(BLACK, 0.25)
    out += crossed() + [bar("body", (3.2, 23.8, -2.7), (-2.4, 14.6, -2.9), 1.9, ink), bar("body", (-3.2, 23.8, -2.5), (-0.2, 19.4, -2.6), 1.8, ink),
                        Box("body", (-4.5, 21.4, 2), (9, 3, 0.8), ink)]
    # rope belt: two strands, a knot and its ends
    rope = by_side(lambda u, v, w, h, side: tone(ROPE, 1 if int(u + v) % 3 == 0 else -0.6))
    out += [Box("body", (-4.75, 13, -3), (9.5, 0.9, 6), rope), Box("body", (-4.75, 12, -3.05), (9.5, 0.9, 6.1), rope),
            Box("body", (0.6, 11.9, -4), (2, 2, 1.2), rope, (0, 0, 45)),
            bar("body", (1.3, 12.4, -3.7), (0.7, 6.4, -4.5), 0.7, rope), bar("body", (1.9, 12.4, -3.7), (2.7, 7.4, -4.4), 0.7, rope),
            Box("body", (0.2, 5, -5), (1.1, 1.6, 1.1), plain(tone(ROPE, 1), 0.6)), Box("body", (2.2, 6, -4.9), (1.1, 1.6, 1.1), plain(tone(ROPE, 1), 0.6))]
    # the satchel on the right hip: strap, bag, flap, three papers sticking out
    leather = plain(WOOD, 0.4)
    out += [bar("body", (3.9, 24.2, -2.9), (-4.6, 13.6, -3.2), 0.8, leather), bar("body", (3.9, 24.2, 2.9), (-4.6, 13.6, 3), 0.8, leather),
            Box("body", (3.4, 23.9, -3.1), (1, 0.8, 6.3), leather),
            Box("body", (-5, 6.6, -5.1), (4, 4.4, 1.7), leather, (8, 0, 0), (-3, 11, -4.2)), Box("body", (-5.2, 8.6, -5.6), (4.4, 2.8, 0.7), plain(tone(WOOD, 1.2), 0.3), (8, 0, 0), (-3, 11, -4.2)),
            Box("body", (-3.5, 8.1, -6.1), (1.2, 1.2, 0.5), plain(GOLD, 0.3))]
    for i, (x, lean, up) in enumerate(((-3.6, -13, 9.2), (-2.4, 12, 9), (-3, 0, 9.8))):
        out.append(writ("body", (x - 1.5, up, -4.9 + 0.36 * i), (0, 0, -lean), (x, up, -4.5), 5.4))
    # one trigram on a square of black cloth in the back
    out.append(Box("body", (-2.5, 14.8, 2.3), (5, 5, 1.3), over(ink, ("back", sketch(TRIGRAMS[1], {"g": GOLD}, (1, 0))))))
    # straight sleeves turned up on a broad black cuff
    for arm, m, s in ARMS:
        out += [Box(arm, (m - 2.4, 16.4, -2.4), (4.8, 8, 4.8), cloth(OCHRE, 0.6, 3 + s)), Box(arm, (m - 3, 14.2, -3), (6, 3.2, 6), ink),
                Box(arm, (m - 3.1, 16.9, -3.1), (6.2, 0.6, 6.2), plain(OCHRE, 0.3))]
    # the soft cap: band, a crown that leans back, the fold and two short ribbons
    cap = plain(BLACK, 0.5, 2)
    out += [Box("head", (-4.6, 29.6, -4.6), (9.2, 1.6, 9.2), plain(tone(BLACK, 0.8), 0.2)), Box("head", (-4.4, 31, -4.4), (8.8, 2.2, 8.8), cap),
            Box("head", (-3.9, 32.6, -3), (7.8, 2.4, 7.4), cap, (-12, 0, 0)), Box("head", (-3.4, 30.2, 4.4), (6.8, 4.4, 1.6), cap, (-10, 0, 0)),
            Box("head", (-0.8, 29.7, -5), (1.6, 1.4, 0.6), plain(GOLD, 0.3)), Box("head", (-3.5, 34, 4.2), (7, 0.7, 2), plain(OCHRE, 0.3), (-10, 0, 0)),
            Box("head", (-2.4, 24.2, 4.7), (1.5, 6, 0.4), ink, (-7, 0, -4), (-1.6, 30, 4.8)), Box("head", (0.9, 24.2, 4.7), (1.5, 6, 0.4), ink, (-7, 0, 4), (1.6, 30, 4.8))]
    return out


def hem_of_signs(paint, columns, down):
    """Trigrams in gold above a hem, from the given columns."""
    signs = {}
    for i, column in enumerate(columns):
        signs.update(sketch(TRIGRAMS[i], {"g": GOLD}, (column, down)))
    return over(paint, ("front", signs), ("back", signs))


def big_sleeve(arm, m, s, colour, hem, lining, front, back, open_by, wide=6.2, seed=0):
    """A square cut sleeve: short in front so that the hand shows, long behind."""
    top = 21.5
    painted = lambda k: edged(cloth(colour, 0.7, seed + k), hem, 1, ("bottom",))
    inside = cloth(lining, 0.4, seed)
    x = m - wide / 2
    pieces = (((x, front, -3.2), (wide, top - front, 0.5), painted(1), (5, 0, 0)),
              ((x, back, 2.7), (wide, top - back, 0.5), by_side(painted(2), front=inside), (-open_by * 0.7, 0, 0)),
              ((m - 3.1 if s < 0 else m + 2.6, back, -3), (0.5, top - back, 6), by_side(painted(3), **{"left" if s < 0 else "right": inside}), (0, 0, s * open_by)),
              ((m + 2.6 if s < 0 else m - 3.1, back + 2, -2.6), (0.5, top - back - 2, 5.6), painted(4), (0, 0, 0)))
    out = [Box(arm, (m - 2.6, 17, -2.6), (5.2, 7.5, 5.2), cloth(colour, 0.5, seed))]
    for low, size, paint, turn in pieces:
        out.append(Box(arm, low, size, paint, turn, (low[0] + size[0] / 2, top, low[2] + size[2] / 2)))
    return out


def plaque(at):
    """The thunder plaque: dark wood, a golden mark in relief, hung on a red cord."""
    x, y, z = at
    return [bar("body", (x, y + 1.6, z + 0.3), (x, y, z), 0.45, plain(CINNABAR, 0.2)), Box("body", (x - 1.5, y - 5.4, z - 0.6), (3, 5.4, 0.9), edged(plain(WOOD, 0.4), GOLD, 1, ("top", "bottom"))),
            bar("body", (x - 0.7, y - 1.2, z - 0.8), (x + 0.6, y - 2.2, z - 0.8), 0.55, plain(GOLD, 0.2)), bar("body", (x + 0.8, y - 2.7, z - 0.8), (x - 0.8, y - 2.7, z - 0.8), 0.55, plain(GOLD, 0.2)),
            bar("body", (x - 0.6, y - 3.2, z - 0.8), (x + 0.7, y - 4.2, z - 0.8), 0.55, plain(GOLD, 0.2)),
            Box("body", (x - 0.5, y - 8, z - 0.5), (1, 2.6, 0.8), cloth(CINNABAR, 1.2, 1))]


def expert():
    out = body(cloth(BLACK, 0.3)) + hair_under(HAIR) + beard(HAIR, 2.6) + shoes(BLACK, tone(WHITE, -1), 0.7, BLACK, 3)
    out += [Box("body", (-4.35, 12, -2.35), (8.7, 12.3, 4.7), cloth(BLACK, 0.4))] + skirt(BLACK, 13, 2.2, 7, tone(BLACK, 2))
    # the scarlet tabard: a panel in front, one behind, joined by stiff shoulders
    red = lambda k: edged(cloth(SCARLET, 0.6, k), GOLD, 1, ("start", "end", "bottom"))
    out += [Box("body", (-3.9, 12.8, -3.1), (7.8, 11.6, 0.7), edged(cloth(SCARLET, 0.5, 1), GOLD, 1, ("start", "end"))),
            Box("body", (-4.6, 12.8, 2.4), (9.2, 11.6, 0.7), edged(cloth(SCARLET, 0.5, 2), GOLD, 1, ("start", "end"))),
            Box("body", (-4.5, 24.1, -3.1), (2.4, 0.7, 6.2), plain(SCARLET, 0.3)), Box("body", (2.1, 24.1, -3.1), (2.4, 0.7, 6.2), plain(SCARLET, 0.3)),
            Box("body", (-4.5, 2.6, -3.6), (9, 10.6, 0.5), hem_of_signs(red(3), (3,), 4), (8, 0, 0), (0, 13, -3.3)),
            Box("body", (-6.5, 1.8, 3), (13, 11.4, 0.5), hem_of_signs(red(4), (2, 8), 4), (-9, 0, 0), (0, 13, 3.2))]
    # on the back, over the strap: a round of black cloth with eight golden bars and a trigram
    out += [Box("body", (-2.4, 16, 3.5), (4.8, 4.8, 0.8), plain(BLACK, 0.3), (0, 0, turn)) for turn in (0, 45)]
    for i in range(8):
        out.append(Box("body", (-1.05, 20.8, 3.5), (2.1, 0.8, 1), plain(GOLD, 0.4), (0, 0, 45 * i), (0, 18.4, 3.9)))
    out += [Box("body", (x, y, 4.1), (wide, 0.8, 0.5), plain(GOLD, 0.3)) for x, y, wide in ((-1.7, 19.4, 3.4), (-1.7, 18, 1.4), (0.3, 18, 1.4), (-1.7, 16.6, 3.4))]
    ink = plain(BLACK, 0.25)
    out += [Box("body", (-3.3, 23.6, 1.8), (6.6, 1.3, 1), ink), bar("body", (2.4, 24.3, -3.2), (0, 20.6, -3.3), 1, ink), bar("body", (-2.4, 24.3, -3.2), (0, 20.6, -3.3), 1, ink)]
    out += [Box("body", (-4.95, 12.1, -3.5), (9.9, 1.9, 7), plain(BLACK, 0.3)), Box("body", (-1.2, 11.9, -3.95), (2.4, 2.3, 0.6), plain(GOLD, 0.4))]
    # the bandolier: a strap and its papers, each tucked under the next
    strap = plain(WOOD, 0.3)
    out += [bar("body", (4, 24.6, -3.4), (-4.7, 14, -3.7), 0.9, strap), bar("body", (4, 24.6, 3.3), (-4.7, 14, 3.4), 0.9, strap), Box("body", (3.5, 24.6, -3.6), (1, 0.6, 7.2), strap)]
    for i in range(4):
        k = i / 3
        x, y = 2.7 - 5.8 * k, 22.4 - 6.8 * k
        out.append(writ("body", (x - 1.5, y - 3.9, -4.4 - 0.14 * i), (0, 0, -14 - 3 * i), (x, y, -4.2), 4.8))
    out += plaque((3.6, 11.2, -4.7))
    for arm, m, s in ARMS:
        out += big_sleeve(arm, m, s, BLACK, GOLD, SCARLET, 13.6, 8, 9, seed=6)
        out += [Box(arm, (m - 2.9, 22.9, -3.1), (5.8, 1.8, 6.2), edged(plain(SCARLET, 0.4), GOLD, 1, ("bottom",)), (0, 0, s * 5), (m, 24, 0))]
    # the cap with nine ridges: a high front, then steps down to the nape
    cap = plain(BLACK, 0.4, 2)
    out += [Box("head", (-4.6, 29.4, -4.6), (9.2, 1.4, 9.2), plain(tone(SCARLET, -0.5), 0.3))]
    for i, deep in enumerate((8.8, 7, 4.8, 2.6)):
        out.append(Box("head", (-4.4, 30.7 + 1.35 * i, -4.4), (8.8, 1.36 if i else 1.4, deep), cap))
    for i in range(9):
        out.append(Box("head", (-4.35 + i * 1.025, 30.7, -4.8), (0.5, 5.7, 0.6), plain(GOLD, 0.4)))
    out.append(Box("head", (-4.6, 36, -4.7), (9.2, 0.6, 3.1), plain(tone(BLACK, 1.6), 0.3)))
    out += [Box("head", (-3, 23.4, 4.6), (2, 7, 0.4), ink, (-6, 0, -4), (-2, 30, 4.8)), Box("head", (1, 23.4, 4.6), (2, 7, 0.4), ink, (-6, 0, 4), (2, 30, 4.8))]
    return out


def medallion(centre):
    """The round of light and dark in relief on the back, in a golden ring."""
    x, y, z = centre
    ink = {"w": WHITE, "k": BLACK}
    out = []
    for j, row in enumerate(DISC):
        wide = len(row.strip("."))
        first = (8 - wide) // 2
        out.append(Box("body", (x - wide / 2 - 0.9, y + 3 - j, z - 0.35), (wide + 1.8, 1, 0.6), plain(GOLD, 0.3)))
        marks = {(i, 0): ink[c] for i, c in enumerate(row[first:first + wide])}
        out.append(Box("body", (x - wide / 2, y + 3 - j, z), (wide, 1, 0.7), over(plain(GOLD, 0.2), ("back", marks))))
    for up in (4, -5):
        out.append(Box("body", (x - 2, y + up, z - 0.35), (4, 1, 0.6), plain(GOLD, 0.3)))
    return out


def master():
    out = body(cloth(BLACK, 0.3), brow="#D9D9DE") + hair_under(SILVER_HAIR) + beard(SILVER_HAIR, 6.4) + shoes(BLACK, WHITE, 1.1, BLACK, 5)
    out += [Box("body", (-4.35, 12, -2.35), (8.7, 12.3, 4.7), cloth(SCARLET, 0.5))]
    out += skirt(NIGHT, 13, 2.4, 6, GOLD) + skirt(SCARLET, 13.4, 4.2, 11, GOLD, 4)
    # the great square of the back, from the shoulders to the heels, and the shoulders themselves
    great = over(edged(cloth(SCARLET, 0.6, 2), GOLD, 1, ("start", "end", "bottom")),
                 ("back", {(c, r): GOLD for c in range(2, 12) for r in (19, 21) if (c + (r == 21) * 2) % 4 < 2} | {(c, 18): GOLD for c in range(2, 12)}))
    out += [Box("body", (-7, 1.6, 3.1), (14, 22.9, 0.6), great, (-6, 0, 0), (0, 24, 3.2)),
            Box("body", (-4.7, 24, -3), (2.5, 0.8, 6.6), plain(SCARLET, 0.3)), Box("body", (2.2, 24, -3), (2.5, 0.8, 6.6), plain(SCARLET, 0.3))]
    out += medallion((0, 13.8, 5.1))
    # seven stars above it, held by a line on a piece of night sky
    out.append(Box("body", (-5.6, 18.9, 3.5), (11.2, 5.4, 0.6), edged(plain(NIGHT, 0.4), GOLD, 1, ("bottom",)), (-6, 0, 0), (0, 24, 3.6)))
    stars = [(4.6, 22), (2.9, 22.9), (1.2, 22.4), (-0.6, 21.9), (-1.2, 20.4), (-3.9, 20.4), (-4.4, 22.3)]
    line = plain(PAPER, 0.2)
    back_at = lambda y: 4.3 + (24 - y) * 0.105
    out += [bar("body", (*a, back_at(a[1])), (*b, back_at(b[1])), 0.3, line) for a, b in zip(stars, stars[1:])]
    out += [bar("body", (*stars[3], back_at(21.9)), (*stars[6], back_at(22.3)), 0.3, line)]
    out += [Box("body", (x - 0.55, y - 0.55, back_at(y) - 0.4), (1.1, 1.1, 0.9), plain(WHITE, 0.2), (0, 0, 45)) for x, y in stars]
    # belt, then the night blue stole: the dragon on the right side, the tiger on the left
    out += [Box("body", (-4.95, 11.8, -3.3), (9.9, 2.4, 6.6), edged(plain(BLACK, 0.3), GOLD, 0.7, ("top", "bottom")))]
    stole = lambda k: edged(cloth(NIGHT, 0.4, k), GOLD, 1, ("bottom",))
    for x, k in ((-4.3, 1), (0.9, 2)):
        out += [Box("body", (x, 11.4, -3.75), (3.4, 13.3, 0.5), cloth(NIGHT, 0.4, k)), Box("body", (x, 2.4, -3.75), (3.4, 9.2, 0.5), stole(k), (11, 0, 0), (x, 11.5, -3.5)),
                Box("body", (x + (0.4 if x < 0 else 0), 24.2, -3.6), (3, 0.7, 6.6), cloth(NIGHT, 0.3, k))]
    front_at = lambda y: -4.05 - max(0, 11.5 - y) * 0.195
    scales = plain(GOLD, 0.7)
    coil = [(-3.4, 21.6), (-1.9, 19.6), (-3.4, 17.4), (-1.9, 15.2), (-3.3, 12.8), (-1.9, 10.4), (-3.3, 8), (-2.4, 5.4)]
    out += [bar("body", (*a, front_at(a[1])), (*b, front_at(b[1])), 1.05 - 0.07 * i, scales) for i, (a, b) in enumerate(zip(coil, coil[1:]))]
    out += [Box("body", (-4.1, 20.8, -4.9), (2, 1.9, 1.2), scales), Box("body", (-4.3, 22.6, -4.6), (0.5, 1.3, 0.5), plain(tone(GOLD, 1.5), 0.2), (0, 0, 20)),
            Box("body", (-2.4, 22.6, -4.6), (0.5, 1.3, 0.5), plain(tone(GOLD, 1.5), 0.2), (0, 0, -20)), Box("body", (-3.4, 21.6, -5.1), (0.6, 0.6, 0.4), plain(CINNABAR, 0))]
    fur = lambda u, v, w, h, side: BLACK if int(v) % 2 and int(u) != 1 else TIGER
    face = sketch(["o.o", "kok", "www"], {"k": BLACK, "w": WHITE, "o": tone(TIGER, -1)})
    out += [Box("body", (1.1, 9.4, -4.35), (3, 7, 0.7), fur), Box("body", (1, 16.2, -5), (3.2, 3, 1.4), over(plain(TIGER, 0.3), ("front", face))),
            Box("body", (0.8, 18.9, -4.7), (1.1, 1, 0.8), plain(TIGER, 0.2)), Box("body", (3.3, 18.9, -4.7), (1.1, 1, 0.8), plain(TIGER, 0.2)),
            Box("body", (1.1, 5.4, -4.45), (3, 5, 0.6), fur, (11, 0, 0), (2.6, 11.5, -4.2)), bar("body", (1.6, 5.6, -5.5), (3.6, 4.2, -5.8), 0.8, plain(BLACK, 0.3))]
    for arm, m, s in ARMS:
        out += big_sleeve(arm, m, s, SCARLET, GOLD, NIGHT, 14, 3.4, 15, 7, 8)
        # a second fold behind, so that the back of the sleeve reaches the outer edge
        out += [Box(arm, (m - 3.5 + s * 1.2, 3.2, 3.1), (7, 18, 0.5), edged(cloth(SCARLET, 0.7, 3 + s), GOLD, 1, ("bottom",)), (-12, 0, s * 9), (m, 21.5, 3.3)),
                Box(arm, (m - 3.1, 22.8, -3.3), (6.2, 2, 6.6), edged(plain(SCARLET, 0.4), GOLD, 1, ("bottom",)), (0, 0, s * 6), (m, 24, 0))]
    # tall talismans planted behind the shoulders, like the flags of a general
    for s in (-1, 1):
        for x, lean, up in ((5, 12, 23.6), (6.6, 32, 22.8)):
            out += [bar("body", (s * (x - 0.8), 20.6, 3.3), (s * x, up + 0.6, 3.3), 0.6, plain(WOOD, 0.3)),
                    writ("body", (s * x - 1.5, up, 2.9 + 0.4 * (lean > 20)), (0, 0, -s * lean), (s * x, up, 3.1), 7.4)]
    # topknot, lotus crown with two rows of petals, and the pin from front to back
    lotus = lambda k: plain(tone(GOLD, k), 0.4)
    out += [Box("head", (-4.6, 30.4, -4.6), (9.2, 2.1, 9.2), strands(SILVER_HAIR)), Box("head", (-1.6, 32, -1.6), (3.2, 3.2, 3.2), strands(SILVER_HAIR, 2)),
            Box("head", (-2.4, 32.2, -2.4), (4.8, 1, 4.8), lotus(-0.6)), bar("head", (0, 34.6, -5.6), (0, 34.6, 5.2), 0.6, lotus(0.8)), Box("head", (-0.6, 34, -6.2), (1.2, 1.2, 1.2), plain(CINNABAR, 0.2), (0, 0, 45))]
    for x, z, turn in ((0, -2.7, (18, 0, 0)), (0, 2.7, (-18, 0, 0)), (-2.7, 0, (0, 0, 18)), (2.7, 0, (0, 0, -18))):
        wide, deep = (2.6, 0.5) if x == 0 else (0.5, 2.6)
        out.append(Box("head", (x - wide / 2, 32.8, z - deep / 2), (wide, 2.8, deep), lotus(0.7), turn, (x, 32.8, z)))
    for x in (-2.2, 2.2):
        for z in (-2.2, 2.2):
            out.append(Box("head", (x - 0.8, 32.6, z - 0.8), (1.6, 2.1, 1.6), lotus(-0.2), (0, 45, 0)))
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
