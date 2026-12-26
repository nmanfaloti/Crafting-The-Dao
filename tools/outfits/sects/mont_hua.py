"""The sect of Mount Hua: white cloth, ink and winter plum."""
from people import body, scalp, strands, tail
from tailor import (Box, bar, by_side, cloth, edged, flower, lobes, mix, over, plain, rgb, sketch, tone)

SNOW, INK, PLUM, MIST, GRANITE = (rgb(c) for c in ("#F2EFEA", "#2A2833", "#D9577E", "#7A5AA6", "#8C8A8F"))
VEST = rgb("#8E84A3")
SILVER, GOLD, JADE, LEATHER, HAIR = (rgb(c) for c in ("#D5D9E2", "#F2C94C", "#DDEBDD", "#4A3A3E", "#241F2A"))
PETAL = mix(PLUM, SNOW, 0.25)
BARK = rgb("#4B3438")

C = {"k": BARK, "l": tone(BARK, 1.6), "p": PLUM, "q": PETAL, "g": GOLD, "w": mix(PLUM, SNOW, 0.7)}
BLOSSOM = [".p.", "pgp", ".p."]
BRANCH = ["....q..",
          "...qgq.",
          "..k.q..",
          "..kk...",
          "...k.p.",
          "..kkpgp",
          ".qk..p.",
          "qgk....",
          ".qkk...",
          "...k...",
          "...kk.."]


def crossed(part_y=23.6):
    """The crossed collar, left over right, in ink, standing out a little."""
    ink = plain(INK, 0.25)
    out = [bar("body", (3.1, part_y + 0.5, -2.45), (-2.6, 15.4, -2.6), 1.15, ink),
           bar("body", (-3.1, part_y + 0.5, -2.35), (-0.1, 19.7, -2.45), 1.1, ink)]
    out += [Box("body", (-3.6, part_y - 0.1, 1.6), (7.2, 1.2, 1), ink),
            Box("body", (-3.7, part_y - 0.1, -2.4), (0.9, 1.1, 4.4), ink), Box("body", (2.8, part_y - 0.1, -2.4), (0.9, 1.1, 4.4), ink)]
    return out


def belt(colour, low=12.2, high=2):
    return Box("body", (-4.55, low, -2.65), (9.1, high, 5.3), plain(colour, 0.3))


def knot(colour, x=3):
    k = plain(colour, 0.3)
    return [Box("body", (x - 0.9, 12.2, -3.5), (1.8, 1.8, 1), k, (0, 0, 45)),
            Box("body", (x - 1.5, 7.2, -3.35), (1.1, 5.4, 0.45), k, (-4, 0, -7), (x, 12.6, -3)),
            Box("body", (x + 0.3, 8, -3.4), (1.1, 4.6, 0.45), k, (-6, 0, 8), (x, 12.6, -3))]


def tunic(sleeve_long, colour=SNOW, hem=INK, long=6.6):
    """The white tunic: chest, two panels slit on the sides, sleeves."""
    snow = cloth(colour, 0.55)
    out = [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), snow)]
    out += [Box("body", (-4.4, 12.6 - long, -2.7), (8.8, long, 0.5), cloth(colour, 0.8, 1, hem), (6, 0, 0), (0, 12.6, -2.4)),
            Box("body", (-4.4, 12.6 - long, 2.2), (8.8, long, 0.5), cloth(colour, 0.8, 2, hem), (-6, 0, 0), (0, 12.6, 2.4))]
    for arm, x, s in (("right_arm", -8, -1), ("left_arm", 4, 1)):
        out.append(Box(arm, (x - 0.35, 24.3 - sleeve_long, -2.35), (4.7, sleeve_long, 4.7), cloth(colour, 0.6, 3 + s)))
    return out


def boots(colour, cloth_colour=GRANITE, high=4.4):
    out = []
    for leg, x in (("right_leg", -3.9), ("left_leg", -0.1)):
        inner = 0.12 if leg == "left_leg" else 0
        out += [Box(leg, (x - 0.2 + inner, high, -2.2), (4.25, 12 - high, 4.4), cloth(cloth_colour, 0.7, 5)),
                Box(leg, (x - 0.3 + inner, 0, -2.3), (4.45, high, 4.6), plain(colour, 0.3)),
                Box(leg, (x - 0.42 + inner, high - 0.9, -2.45), (4.7, 1.1, 4.9), plain(tone(colour, 1.4), 0.3)),
                Box(leg, (x + 0.1 + inner, 0, -3.3), (3.7, 1.5, 1.2), plain(colour, 0.3)),
                Box(leg, (x - 0.35 + inner, 0, -3.4), (4.5, 0.5, 5.8), plain(tone(SNOW, -1), 0.2))]
    return out


def disciple():
    out = body(cloth(GRANITE, 0.4)) + scalp(HAIR) + tunic(7.6) + crossed() + [belt(INK)] + knot(INK) + boots(INK)
    grey = tone(GRANITE, 1)
    for arm, x in (("right_arm", -8), ("left_arm", 4)):
        # three turns of cloth round the wrist, each a little askew
        for i, lean in enumerate((5, -4, 5)):
            out.append(Box(arm, (x - 0.4, 15.6 - i * 1.15, -2.4), (4.8, 1.05, 4.8), plain(tone(grey, -0.7 * (i % 2)), 0.25), (0, 0, lean)))
        out.append(Box(arm, (x - 0.55, 16.5, -2.55), (5.1, 1, 5.1), plain(INK, 0.25)))
    out += flower("right_arm", (-6, 19.2, -2.6), 2.9, PLUM, GOLD)
    # a high tail held by a pink ribbon
    out += [Box("head", (-1.5, 31.6, 2.2), (3, 1.9, 3), strands(HAIR, 2), (-25, 0, 0)), Box("head", (-1.6, 32.3, 3.9), (3.2, 3, 0.9), plain(PLUM, 0.3), (-25, 0, 0))]
    out += tail("head", [(0, 32.6, 4.3), (0, 33.2, 6), (0, 31, 7.6), (0, 27, 8), (0, 23, 7.2), (0.2, 20.4, 6.8)], 2.7, HAIR)
    pink = plain(PLUM, 0.4)
    out += [bar("head", (0.9, 32.2, 4.9), (2.2, 28.4, 7.2), 0.7, pink), bar("head", (2.2, 28.4, 7.2), (2.1, 25, 7), 0.7, pink),
            bar("head", (-0.9, 32.2, 4.9), (-2.1, 27.4, 7.4), 0.7, pink)]
    return out


def tassel(part, at, colour, cord=INK):
    x, y, z = at
    return [bar(part, (x, y, z), (x, y - 1.6, z - 0.1), 0.35, plain(cord, 0.2)), Box(part, (x - 0.5, y - 2.5, z - 0.6), (1, 1, 1), plain(JADE, 0.3), (0, 45, 0)),
            Box(part, (x - 0.65, y - 5.8, z - 0.7), (1.3, 3.4, 1.3), cloth(colour, 1.4, 2))]


def expert():
    out = body(cloth(GRANITE, 0.4)) + scalp(HAIR) + tunic(8.4) + crossed() + boots(INK, high=5.4)
    vest = cloth(VEST, 0.6, 4)
    line = lambda paint, *on: edged(paint, SILVER, 1, on)
    # the open vest: two strips in front, the back, and four free panels
    out += [Box("body", (-4.75, 12.4, -2.9), (2.3, 11.9, 0.6), line(vest, "end")), Box("body", (2.45, 12.4, -2.9), (2.3, 11.9, 0.6), line(vest, "start")),
            Box("body", (-4.75, 12.4, 2.3), (9.5, 11.9, 0.6), vest),
            Box("body", (-4.8, 12.4, -2.4), (0.5, 7, 4.8), vest), Box("body", (4.3, 12.4, -2.4), (0.5, 7, 4.8), vest),
            Box("body", (-4.8, 23.7, -2.9), (2.4, 0.7, 5.8), vest), Box("body", (2.4, 23.7, -2.9), (2.4, 0.7, 5.8), vest)]
    waist = 13
    embroidered = over(line(cloth(VEST, 0.8, 6), "bottom", "end"), ("front", sketch([r[::-1] for r in BRANCH][:10], C, (-1, 0))))
    out += [Box("body", (-5.1, waist - 10.4, -3.05), (5, 10.4, 0.55), embroidered, (9, 0, -5), (-3, waist, -2.8)),
            Box("body", (1.4, waist - 10.4, -3.05), (3.7, 10.4, 0.55), line(cloth(VEST, 0.8, 7), "bottom", "start"), (9, 0, 5), (3, waist, -2.8)),
            Box("body", (-5.1, waist - 11, 2.5), (4.9, 11, 0.55), line(cloth(VEST, 0.9, 8), "bottom"), (-10, 0, -4), (-3, waist, 2.8)),
            Box("body", (0.2, waist - 11, 2.5), (4.9, 11, 0.55), line(cloth(VEST, 0.9, 9), "bottom"), (-10, 0, 4), (3, waist, 2.8))]
    out += [Box("body", (-5, 12, -3.15), (10, 2, 6.3), plain(INK, 0.3)), Box("body", (-1.1, 12, -3.6), (2.2, 2, 0.6), plain(SILVER, 0.5))]
    out += tassel("body", (3.4, 12.4, -3.7), PLUM)
    for arm, x, s in (("right_arm", -8, -1), ("left_arm", 4, 1)):
        # shoulders that rise to a soft point
        edge = x if s < 0 else x + 4
        out += [Box(arm, (x - 0.55, 23.2, -2.75), (5.1, 1.5, 5.5), edged(vest, SILVER, 0.5, ("bottom",)), (0, 0, s * 9), (x + 2, 24, 0)),
                Box(arm, (edge - 1.3, 24.3, -2.1), (2.6, 1, 4.2), vest, (0, 0, s * 24), (edge, 24.4, 0)),
                Box(arm, (x - 0.5, 13.3, -2.5), (5, 4.4, 5), plain(LEATHER, 0.35)),
                Box(arm, (x - 0.65, 17.1, -2.65), (5.3, 0.8, 5.3), plain(SILVER, 0.4)), Box(arm, (x - 0.65, 13.1, -2.65), (5.3, 0.8, 5.3), plain(SILVER, 0.4))]
        out += flower(arm, (edge + s * 0.7, 15.5, 0), 2.8, SILVER, GOLD, (0, -90 * s, 0))
    # half bun, twig through it, the rest of the hair down
    out += [Box("head", (-1.8, 31.8, 0.4), (3.6, 2.6, 3.6), strands(HAIR, 2)), Box("head", (-2, 31.9, 0.2), (4, 0.7, 4), plain(PLUM, 0.4)),
            bar("head", (-4.4, 32.6, 2), (4.2, 33.8, 2), 0.55, plain(BARK, 0.6)), bar("head", (3, 33.6, 2), (4, 35, 1.6), 0.45, plain(BARK, 0.6)),
            Box("head", (-3.6, 18.4, 3.6), (7.2, 7.4, 1.4), strands(HAIR, 1), (5, 0, 0), (0, 25, 4))]
    out += flower("head", (4.6, 34.1, 1.7), 2, PLUM, GOLD, (0, -30, 0)) + flower("head", (4.2, 35.4, 1.5), 1.4, PETAL, GOLD, (0, -30, 0))
    return out


def master():
    out = body(cloth(SNOW, 0.3)) + scalp(HAIR) + tunic(6, long=9) + crossed() + boots(SNOW, SNOW, 4)
    coat = cloth(MIST, 0.6, 4)
    falling = lambda seed: cloth(MIST, 0.8, seed, fade=SNOW)
    lined = lambda paint: by_side(paint, back=cloth(PLUM, 0.6, 1))
    out += [Box("body", (-4.8, 12.4, -2.95), (2.2, 11.9, 0.65), edged(coat, PLUM, 1, ("end",))), Box("body", (2.6, 12.4, -2.95), (2.2, 11.9, 0.65), edged(coat, PLUM, 1, ("start",))),
            Box("body", (-4.8, 12.4, 2.3), (9.6, 11.9, 0.7), coat),
            Box("body", (-4.85, 12.4, -2.4), (0.5, 11.6, 4.8), coat), Box("body", (4.35, 12.4, -2.4), (0.5, 11.6, 4.8), coat),
            Box("body", (-4.8, 23.7, -2.95), (2.4, 0.7, 5.9), coat), Box("body", (2.4, 23.7, -2.95), (2.4, 0.7, 5.9), coat)]
    w = 13.4
    # the skirt of the coat: open in front, closed on the sides, a short train
    out += [Box("body", (-5.2, w - 12.4, -3.1), (4, 12.4, 0.55), lined(edged(falling(5), PLUM, 1, ("end",))), (8, 0, -6), (-3, w, -2.9)),
            Box("body", (1.2, w - 12.4, -3.1), (4, 12.4, 0.55), lined(edged(falling(6), PLUM, 1, ("start",))), (8, 0, 6), (3, w, -2.9)),
            Box("body", (-5.2, w - 12.5, -2.6), (0.55, 12.5, 5.2), falling(7), (0, 0, -9), (-4.9, w, 0)),
            Box("body", (4.65, w - 12.5, -2.6), (0.55, 12.5, 5.2), falling(8), (0, 0, 9), (4.9, w, 0)),
            Box("body", (-5.4, w - 13, 2.6), (5.3, 13, 0.55), falling(9), (-14, 0, -4), (-3, w, 2.9)),
            Box("body", (0.1, w - 13, 2.6), (5.3, 13, 0.55), falling(10), (-14, 0, 4), (3, w, 2.9)),
            Box("body", (-3.6, w - 13.3, 3), (7.2, 13.3, 0.55), falling(11), (-19, 0, 0), (0, w, 3.2))]
    # the high belt with its plate of jade
    out += [Box("body", (-5.05, 11.8, -3.2), (10.1, 3.4, 6.4), edged(plain(INK, 0.3), SILVER, 1, ("top",))),
            Box("body", (-1.6, 12, -3.75), (3.2, 3, 0.7), plain(SILVER, 0.4)), Box("body", (-1.1, 12.5, -4), (2.2, 2, 0.5), plain(JADE, 0.5))]
    out += tassel("body", (-3.4, 12.4, -3.8), PETAL)
    # the high collar, open, lined in pink
    high = by_side(coat, front=cloth(PLUM, 0.4, 2), right=coat)
    out += [Box("body", (-4.2, 23.9, 2.4), (8.4, 4.2, 0.6), by_side(coat, front=cloth(PLUM, 0.4)), (-16, 0, 0), (0, 24, 2.6)),
            Box("body", (-4.8, 23.9, -1.6), (0.6, 3.6, 4.4), by_side(coat, left=cloth(PLUM, 0.4)), (0, 0, 14), (-4.5, 24, 0)),
            Box("body", (4.2, 23.9, -1.6), (0.6, 3.6, 4.4), by_side(coat, right=cloth(PLUM, 0.4)), (0, 0, -14), (4.5, 24, 0))]
    for arm, x, s in (("right_arm", -8, -1), ("left_arm", 4, 1)):
        # sleeves that open towards the hand, the edge cut like petals
        rim = lambda seed: lobes(edged(cloth(MIST, 0.7, seed, fade=mix(MIST, SNOW, 0.75)), PLUM, 1, ("bottom",)), 2, 1.6)
        m = x + 2
        out += [Box(arm, (x - 0.5, 18.6, -2.55), (5, 5.8, 5.1), coat), Box(arm, (x - 0.75, 23, -2.8), (5.5, 1.6, 5.6), edged(coat, SILVER, 0.5, ("bottom",)), (0, 0, s * 8), (m, 24, 0))]
        for low, size, turn, seed in (((m - 3, 11.4, -3.2), (6, 8.4, 0.5), (8, 0, 0), 1), ((m - 3, 10.2, 2.7), (6, 9.6, 0.5), (-14, 0, 0), 2),
                                      ((m - 3.1, 10.8, -3), (0.5, 9, 6), (0, 0, -7), 3), ((m + 2.6, 10.8, -3), (0.5, 9, 6), (0, 0, 7), 4)):
            out.append(Box(arm, low, size, rim(seed), turn, (low[0] + size[0] / 2, low[1] + size[1], low[2] + size[2] / 2)))
    # the plum branch: over the left shoulder and down the back, in relief
    wood = plain(BARK, 0.7)
    line = [(3.6, 21.4, -3.3), (4, 24.6, -2.2), (4, 24.9, 1.6), (4, 22, 3.3), (3, 18.6, 3.4), (3.4, 15.6, 3.6), (1.6, 12.6, 4.1), (-0.6, 10.8, 4.8), (-1.6, 7.6, 5.9), (-3, 5.6, 6.6)]
    out += [bar("body", a, b, 0.95 - 0.06 * i, wood) for i, (a, b) in enumerate(zip(line, line[1:]))]
    out += [bar("body", a, b, 0.5, wood) for a, b in (((3, 18.6, 3.4), (1.9, 20.6, 3.4)), ((1.6, 12.6, 4.1), (3.6, 10.4, 5)), ((-0.6, 10.8, 4.8), (-3, 12.6, 4.2)), ((-3, 12.6, 4.2), (-3.4, 15.4, 3.5)),
                                                      ((-1.6, 7.6, 5.9), (0.8, 5.4, 6.7)))]
    for at, size, colour in (((3.6, 21.2, 3.7), 2.6, PLUM), ((3.7, 16, 4), 2.8, PETAL), ((3.7, 10, 5.5), 2.6, PLUM), ((-3.4, 15.8, 3.8), 2.8, PLUM), ((-2.6, 12, 4.6), 2.2, PETAL),
                             ((-0.7, 10.2, 5.4), 3, PLUM), ((1.2, 5.2, 7.1), 2.4, PETAL), ((-3.2, 5.4, 7), 2.8, PLUM)):
        out += flower("body", at, size, colour, GOLD, (14 if at[1] < 12 else 0, 180, 0))
    out += flower("body", (3.5, 20.8, -3.7), 2.8, PLUM, GOLD) + flower("body", (4.3, 23.4, -3.3), 1.9, PETAL, GOLD)
    # the crown of five petals with its pin, long hair down the back
    out += [Box("head", (-1.7, 32, -0.2), (3.4, 3, 3.4), strands(HAIR, 2)), Box("head", (-2.1, 32, -0.6), (4.2, 0.9, 4.2), plain(SILVER, 0.5)),
            bar("head", (-4.6, 33.4, 1.5), (4.6, 33.4, 1.5), 0.5, plain(SILVER, 0.4)), Box("head", (4.2, 32.9, 1), (1, 1, 1), plain(PLUM, 0.3), (0, 0, 45))]
    for x, z, turn, tall in ((0, -0.7, (0, 0, 0), 3.2), (-1.7, -0.2, (0, 40, 9), 2.6), (1.7, -0.2, (0, -40, -9), 2.6), (-2.1, 1.7, (0, 90, 9), 2.2), (2.1, 1.7, (0, -90, -9), 2.2)):
        out.append(Box("head", (x - 0.7, 32.6, z - 0.2), (1.4, tall, 0.4), plain(tone(SILVER, 0.6), 0.6), turn))
    out += [Box("head", (-0.45, 33.6, -1.1), (0.9, 0.9, 0.5), plain(PLUM, 0.3), (0, 0, 45)),
            Box("head", (-3.6, 20.4, 3.5), (7.2, 5.4, 1.3), strands(HAIR, 1), (5, 0, 0), (0, 25, 4)),
            Box("head", (-1.7, 19.6, 3.6), (3.4, 1.1, 1.7), plain(SILVER, 0.4)), Box("head", (-1.3, 14.6, 3.8), (2.6, 5.2, 1.1), strands(HAIR, 4), (3, 0, 0), (0, 20, 4)),
            Box("head", (-4.7, 19, -4), (0.8, 6.4, 1.2), strands(HAIR, 3)), Box("head", (3.9, 19, -4), (0.8, 6.4, 1.2), strands(HAIR, 3))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
