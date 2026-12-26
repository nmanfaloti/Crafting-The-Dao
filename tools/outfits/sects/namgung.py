"""The house of Namgung: straight lines, sky blue and white, silver on the shoulders, the bearing of emperors."""
from people import body, strands
from tailor import Box, bar, by_side, cloth, edged, over, plain, rgb, sketch, tone

AZURE, SKY, NIGHT, LIME, SILVER = (rgb(c) for c in ("#3E7CC4", "#7FB2E2", "#16264D", "#EEF1F4", "#B4BECB"))
GOLD, JADE, BOOT, HAIR, STEEL = (rgb(c) for c in ("#D3A83C", "#8FCBA6", "#22242E", "#1F2130", "#4B5063"))
ARMS = (("right_arm", -6, -1), ("left_arm", 6, 1))

# the strokes of the sign of the sky
HEAVEN = (((-1.9, 20.2), (1.9, 20.2)), ((-2.6, 18.2), (2.6, 18.2)), ((0, 20.2), (0, 17.8)), ((0, 18.2), (-2.4, 15.1)), ((0, 18.2), (2.4, 15.1)))
CLOUDS = ["...ww.......", ".wwwwww..ww.", "wwwssswwwwww", "ssssssssssss"]


def swept(colour):
    """Hair combed to the back: a clean straight line on the forehead, sideburns cut square."""
    s = strands(colour)
    return [Box("head", (-4.5, 30.7, -4.5), (9, 1.8, 9), s), Box("head", (-4.4, 24.6, 0.8), (8.8, 6.4, 3.6), s),
            Box("head", (-4.4, 27.2, -1.6), (0.6, 4, 2.6), s), Box("head", (3.8, 27.2, -1.6), (0.6, 4, 2.6), s),
            Box("head", (-4.45, 26, -4.35), (0.7, 5, 1.1), s), Box("head", (3.75, 26, -4.35), (0.7, 5, 1.1), s)]


def boots(leg_colour, trim, high=5):
    """Straight black boots with a band on top."""
    out = []
    for leg, x in (("right_leg", -3.9), ("left_leg", -0.1)):
        out += [Box(leg, (x - 0.15, high, -2.15), (4.2, 12 - high, 4.3), cloth(leg_colour, 0.4, 5)), Box(leg, (x - 0.3, 0, -2.3), (4.5, high, 4.6), plain(BOOT, 0.3)),
                Box(leg, (x - 0.4, high - 0.8, -2.4), (4.65, 1, 4.8), plain(trim, 0.3)), Box(leg, (x + 0.1, 0.4, -3.3), (3.7, 1.5, 1.2), plain(BOOT, 0.3)),
                Box(leg, (x - 0.35, 0, -3.4), (4.55, 0.5, 5.8), plain(tone(BOOT, 1.8), 0.2))]
    return out


def skirt(colour, top, bottom, open_by, hem, seed=0, out_by=0):
    """Four straight panels around the legs."""
    long, c, o = top - bottom, (lambda k: edged(cloth(colour, 0.6, seed + k), hem, 1, ("bottom",))), out_by
    return [Box("body", (-4.6, bottom, -2.9 - o), (9.2, long, 0.5), c(1), (open_by, 0, 0), (0, top, -2.6)),
            Box("body", (-4.6, bottom, 2.4 + o), (9.2, long, 0.5), c(2), (-open_by, 0, 0), (0, top, 2.6)),
            Box("body", (-4.8 - o, bottom, -2.6), (0.5, long, 5.2), c(3), (0, 0, -open_by), (-4.6, top, 0)),
            Box("body", (4.3 + o, bottom, -2.6), (0.5, long, 5.2), c(4), (0, 0, open_by), (4.6, top, 0))]


def neck(colour, low=21.4):
    """A short collar that crosses high."""
    c = plain(colour, 0.25)
    return [bar("body", (2.9, 24.2, -3.1), (-0.6, low, -3.2), 1.1, c), bar("body", (-2.9, 24.2, -3), (0, low + 0.4, -3.1), 1.05, c),
            Box("body", (-3.5, 23.5, 1.8), (7, 1.1, 1.3), c), Box("body", (-3.7, 23.6, -3.1), (0.9, 0.9, 5.4), c), Box("body", (2.8, 23.6, -3.1), (0.9, 0.9, 5.4), c)]


def disciple():
    out = body(cloth(LIME, 0.3)) + swept(HAIR) + boots(LIME, NIGHT)
    white = lambda k, *on: edged(cloth(LIME, 0.5, k), NIGHT, 1, on)
    # the sky blue robe, and over it the white tunic without sleeves, slit on the sides
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), cloth(SKY, 0.4))] + skirt(SKY, 12.8, 6.2, 5, NIGHT)
    out += [Box("body", (-4.6, 12.4, -2.85), (9.2, 11.9, 0.7), white(1)), Box("body", (-4.6, 12.4, 2.15), (9.2, 11.9, 0.7), white(2)),
            Box("body", (-4.7, 23.8, -2.85), (2.2, 0.8, 5.7), white(3)), Box("body", (2.5, 23.8, -2.85), (2.2, 0.8, 5.7), white(3)),
            Box("body", (-3.9, 4.8, -3.5), (7.8, 8.2, 0.5), white(4, "bottom", "start", "end"), (7, 0, 0), (0, 13, -3.2)),
            Box("body", (-4, 4.8, 3), (8, 8.2, 0.5), over(white(5, "bottom", "start", "end"), ("back", sketch([".ss...", "sssss.", "aassss", "aaaaaa"], {"s": SKY, "a": AZURE}, (1, 3)))), (-7, 0, 0), (0, 13, 3.2))]
    out += neck(NIGHT)
    out.append(Box("body", (-3.5, 14.3, -3.25), (7, 7, 0.6), plain(NIGHT, 0.25)))
    out += [bar("body", (*a, -3.3), (*b, -3.3), 0.7, plain(LIME, 0.1)) for a, b in HEAVEN]
    # a blade of night blue down the back
    out += [Box("body", (-1, 14.4, 2.7), (2, 7.6, 0.5), plain(NIGHT, 0.3)), Box("body", (-0.75, 13.7, 2.65), (1.5, 1.5, 0.5), plain(NIGHT, 0.3), (0, 0, 45)), Box("body", (-2.5, 21, 2.7), (5, 1, 0.7), plain(NIGHT, 0.3))]
    # flat belt and its long end in front
    out += [Box("body", (-4.8, 12, -3.35), (9.6, 1.9, 6.7), plain(NIGHT, 0.3)), Box("body", (-1.6, 11.8, -3.9), (3.2, 2.3, 0.7), plain(tone(NIGHT, 1.2), 0.3)),
            Box("body", (-1.4, 3.6, -4.3), (2.8, 8.6, 0.45), edged(cloth(NIGHT, 0.6, 3), SILVER, 1, ("bottom",)), (8, 0, 0), (0, 12.2, -4))]
    for arm, m, s in ARMS:
        out += [Box(arm, (m - 2.35, 15.6, -2.35), (4.7, 8.7, 4.7), cloth(SKY, 0.6, 3 + s)), Box(arm, (m - 2.7, 22.6, -2.7), (5.4, 2, 5.4), edged(cloth(LIME, 0.4, 2), NIGHT, 1, ("bottom",))),
                Box(arm, (m - 2.55, 13.6, -2.55), (5.1, 3.8, 5.1), plain(LIME, 0.3))]
        out += [Box(arm, (m - 2.7, y, -2.7), (5.4, 0.7, 5.4), plain(NIGHT, 0.3)) for y in (13.4, 15.2, 17)]
    # the knot of hair and its ribbon
    out += [Box("head", (-1.7, 32, 0.6), (3.4, 2.6, 3.4), strands(HAIR, 2)), Box("head", (-1.9, 32.2, 0.4), (3.8, 0.9, 3.8), plain(AZURE, 0.4)),
            Box("head", (-1.7, 31.8, 4.1), (3.4, 1.6, 0.8), plain(AZURE, 0.3))]
    out += [Box("head", (x, 23.4 - k, 4.7), (1.2, 9 + k, 0.4), cloth(AZURE, 0.7, 2, LIME), (-5, 0, lean), (x + 0.6, 32.4, 4.6)) for x, k, lean in ((-1.5, 0, -5), (0.3, 1.6, 5))]
    return out


def expert():
    out = body(cloth(LIME, 0.3)) + swept(HAIR) + boots(LIME, SILVER)
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), cloth(LIME, 0.4))] + skirt(LIME, 13, 5, 5, SKY)
    coat = lambda k, *on: edged(cloth(AZURE, 0.6, k), SILVER, 1, on)
    # the open coat, square cut
    out += [Box("body", (-4.8, 12.4, -2.95), (2.4, 11.9, 0.7), coat(1, "end")), Box("body", (2.4, 12.4, -2.95), (2.4, 11.9, 0.7), coat(2, "start")),
            Box("body", (-4.8, 12.4, 2.25), (9.6, 11.9, 0.7), coat(3)), Box("body", (-4.85, 12.4, -2.4), (0.5, 9, 4.8), coat(4)), Box("body", (4.35, 12.4, -2.4), (0.5, 9, 4.8), coat(4)),
            Box("body", (-4.8, 23.8, -2.95), (2.4, 0.8, 5.9), coat(5)), Box("body", (2.4, 23.8, -2.95), (2.4, 0.8, 5.9), coat(5))]
    out += neck(NIGHT, 20.4)
    sky = {"w": LIME, "s": SKY}
    top = 13.4
    clouded = lambda k, wide, shift: over(coat(k, "bottom", "start", "end"), *[(f, sketch([r[shift:shift + wide - 2] for r in CLOUDS], sky, (1, 6))) for f in ("front", "back")])
    for x, wide, lean, shift in ((-5.2, 4, -4, 3), (1.2, 4, 4, 0)):
        out.append(Box("body", (x, top - 10.6, -3.3), (wide, 10.6, 0.55), clouded(6 + shift, wide, shift), (8, 0, lean), (x + wide / 2, top, -3)))
    # two tails behind, stiff and apart
    for x, lean, shift in ((-5.7, -5, 0), (0.3, 5, 4)):
        out.append(Box("body", (x, top - 11, 2.8), (5.4, 11, 0.6), over(coat(8 + shift, "bottom", "start", "end"), ("back", sketch([r[shift:shift + 4] for r in CLOUDS], sky, (1, 6)))), (-13, 0, lean), (x + 2.7, top, 3)))
    out += [Box("body", (-5.15, top - 9.8, -2.6), (0.5, 9.8, 5.2), coat(9, "bottom"), (0, 0, -7), (-4.9, top, 0)), Box("body", (4.65, top - 9.8, -2.6), (0.5, 9.8, 5.2), coat(9, "bottom"), (0, 0, 7), (4.9, top, 0))]
    # high belt, square buckle, pendant of jade
    out += [Box("body", (-5.05, 11.8, -3.6), (10.1, 3.2, 7.2), edged(plain(NIGHT, 0.3), SILVER, 0.8, ("top", "bottom"))), Box("body", (-1.8, 11.7, -4.3), (3.6, 3.5, 0.8), plain(SILVER, 0.4)),
            Box("body", (-0.9, 12.6, -4.5), (1.8, 1.7, 0.4), plain(NIGHT, 0.2)),
            bar("body", (3.4, 12, -4), (3.4, 9.4, -4.5), 0.4, plain(NIGHT, 0.2)), Box("body", (2.3, 7.2, -5.2), (2.2, 2.2, 0.7), plain(JADE, 0.5)), Box("body", (3, 7.9, -5.35), (0.8, 0.8, 0.3), plain(NIGHT, 0.1)),
            Box("body", (2.8, 3.8, -5.3), (1.2, 3.4, 0.9), cloth(LIME, 1.2, 2))]
    # a square of night sky with its cloud, under the hair
    out.append(Box("body", (-3, 14.6, 2.7), (6, 4.2, 0.6), over(edged(plain(NIGHT, 0.3), SILVER, 0.6, ("bottom",)), ("back", sketch(["......", "..ww..", ".wwwww"], {"w": LIME})))))
    for arm, m, s in ARMS:
        # straight sleeves that open in a box, a broad white cuff
        out += [Box(arm, (m - 2.55, 16, -2.55), (5.1, 8.3, 5.1), coat(3 + s)), Box(arm, (m - 3.1, 13.6, -3.1), (6.2, 5.6, 6.2), coat(2 + s, "top")), Box(arm, (m - 3.4, 13.3, -3.4), (6.8, 2.6, 6.8), edged(plain(LIME, 0.25), SILVER, 0.8, ("top",)))]
        # the stiff shoulder: a plate and its raised rim
        low = m - 2.7 if s > 0 else m - 4.3
        out += [Box(arm, (low, 23.8, -3.3), (7, 0.9, 6.6), plain(SILVER, 0.4), (0, 0, s * 13), (m, 24, 0)), Box(arm, (low + 0.6, 24.6, -2.7), (5.8, 0.6, 5.4), plain(AZURE, 0.3), (0, 0, s * 13), (m, 24, 0)),
                Box(arm, (m + (3.4 if s > 0 else -4.4), 23.4, -3.5), (1, 2.2, 7), plain(tone(SILVER, 1), 0.3), (0, 0, s * 13), (m, 24, 0))]
    # silver crown around the knot, straight hair to the middle of the back
    out += [Box("head", (-1.7, 32, -0.6), (3.4, 3.2, 3.4), strands(HAIR, 2)), Box("head", (-2.2, 32.2, -1.1), (4.4, 1.2, 4.4), plain(SILVER, 0.4)), Box("head", (-0.9, 32.2, -1.5), (1.8, 2.8, 0.6), plain(tone(SILVER, 1), 0.3)),
            Box("head", (-0.45, 33, -1.8), (0.9, 0.9, 0.4), plain(AZURE, 0.2)), bar("head", (-4, 33.6, 1.1), (4, 33.6, 1.1), 0.5, plain(SILVER, 0.3)),
            Box("head", (-3.4, 19, 3.7), (6.8, 6.8, 1.3), strands(HAIR, 1), (4, 0, 0), (0, 25, 4)), Box("head", (-3.5, 19.6, 3.7), (7, 0.8, 1.6), plain(SILVER, 0.3), (4, 0, 0), (0, 25, 4))]
    return out


def wing(arm, m, s):
    """A shoulder of silver plates laid flat like a wing, tipped in gold."""
    out = []
    for i, (long, high, deep) in enumerate(((5.8, 22.5, 6), (7.6, 23.7, 6.8), (9.4, 24.9, 6))):
        low = m - 2.6 if s > 0 else m + 2.6 - long
        tip = low + long - 0.5 if s > 0 else low - 0.5
        turn, pin = (0, 0, s * (7 + 3 * i)), (m, 24, 0)
        out += [Box(arm, (low, high, -deep / 2), (long, 0.8, deep), plain(SILVER, 0.4, i), turn, pin), Box(arm, (tip, high - 0.2, -deep / 2 - 0.2), (1, 1.2, deep + 0.4), plain(GOLD, 0.3), turn, pin)]
        if i == 2:
            out += [Box(arm, (low, high - 0.1, z), (long, 1, 0.5), plain(GOLD, 0.3), turn, pin) for z in (-deep / 2 - 0.35, deep / 2 - 0.15)]
    return out


def master():
    beard = strands(STEEL, 1)
    out = body(cloth(LIME, 0.3), brow="#3B3F50") + swept(HAIR) + boots(NIGHT, GOLD, 4)
    out += [Box("head", (-4.5, 26, -4.45), (0.8, 5, 1.3), beard), Box("head", (3.7, 26, -4.45), (0.8, 5, 1.3), beard), Box("head", (-2.6, 25.3, -4.5), (5.2, 0.7, 0.6), beard),
            Box("head", (-1.5, 21.8, -4.8), (3, 3.2, 0.8), beard, (4, 0, 0), (0, 25, -4.4))]
    # three robes, each shorter than the one below: white, azure, night blue
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), cloth(LIME, 0.4))]
    out += skirt(LIME, 13, 1.2, 4, SKY) + skirt(AZURE, 13.2, 3.2, 7, SILVER, 3, 0.3)
    dark = lambda k, *on: edged(cloth(NIGHT, 0.7, k), GOLD, 1, on)
    out += [Box("body", (-4.9, 12.4, -3), (3.2, 11.9, 0.7), dark(1, "end")), Box("body", (1.7, 12.4, -3), (3.2, 11.9, 0.7), dark(2, "start")),
            Box("body", (-4.9, 12.4, 2.3), (9.8, 11.9, 0.7), dark(3)), Box("body", (-4.9, 12.4, -2.4), (0.5, 11.6, 4.8), dark(4)), Box("body", (4.4, 12.4, -2.4), (0.5, 11.6, 4.8), dark(4)),
            Box("body", (-4.9, 23.8, -3), (2.6, 0.8, 6), dark(5)), Box("body", (2.3, 23.8, -3), (2.6, 0.8, 6), dark(5)),
            Box("body", (-5.4, 5.6, -3.8), (4, 8, 0.55), dark(6, "bottom", "end"), (10, 0, -5), (-3.4, 13.6, -3.5)), Box("body", (1.4, 5.6, -3.8), (4, 8, 0.55), dark(7, "bottom", "start"), (10, 0, 5), (3.4, 13.6, -3.5)),
            Box("body", (-5.7, 5.6, -2.8), (0.55, 8, 5.6), dark(8, "bottom"), (0, 0, -11), (-5.4, 13.6, 0)), Box("body", (5.15, 5.6, -2.8), (0.55, 8, 5.6), dark(8, "bottom"), (0, 0, 11), (5.4, 13.6, 0))]
    out += [bar("body", (1.9, 24, -2.7), (-0.7, 18, -2.8), 1, plain(AZURE, 0.3)), bar("body", (-1.9, 24, -2.6), (0, 19.6, -2.7), 1, plain(AZURE, 0.3))]
    # the belt and its plates of jade
    out += [Box("body", (-5.2, 11.8, -3.9), (10.4, 3.4, 7.4), edged(plain(NIGHT, 0.3), GOLD, 0.8, ("top", "bottom")))]
    for x in (-3.4, 0, 3.4):
        out += [Box("body", (x - 1.35, 12.1, -4.4), (2.7, 2.8, 0.7), plain(GOLD, 0.4)), Box("body", (x - 0.85, 12.6, -4.7), (1.7, 1.8, 0.5), plain(JADE, 0.5))]
    # a panel in front with a line of gold plates
    out += [Box("body", (-1.3, 2.6, -4.3), (2.6, 9.6, 0.5), edged(cloth(AZURE, 0.5, 4), GOLD, 1, ("bottom",)), (9, 0, 0), (0, 12, -4))]
    out += [Box("body", (-0.6, y, -4.6 - (12 - y) * 0.158), (1.2, 1.2, 0.5), plain(GOLD, 0.3), (9, 0, 45)) for y in (9.2, 6.8, 4.4)]
    # the cape: one straight piece under the plates, the great sword on it, point to the ground
    out += [Box("body", (-7.5, 1.4, 3.4), (15, 23, 0.7), edged(cloth(NIGHT, 0.6, 2), SILVER, 1, ("start", "end", "bottom")), (-5, 0, 0), (0, 24.4, 3.6))]
    on_cape = lambda low, size, paint, turn=0: Box("body", low, size, paint, (-5, 0, turn), (0, 24.4, 3.6) if not turn else None)
    gold = plain(GOLD, 0.35)
    out += [on_cape((-1.2, 5, 3.9), (2.4, 11.6, 0.6), gold), on_cape((-0.35, 5, 4.3), (0.7, 11.6, 0.5), plain(tone(GOLD, 2), 0.2)), Box("body", (-0.85, 4.2, 5.55), (1.7, 1.7, 0.6), gold, (-5, 0, 45)),
            on_cape((-1.8, 16.2, 3.9), (3.6, 1.8, 1), gold), on_cape((-3.7, 15.3, 4.2), (2.4, 1.1, 0.8), gold, 24), on_cape((1.3, 15.3, 4.2), (2.4, 1.1, 0.8), gold, -24),
            Box("body", (-0.5, 16.5, 5), (1, 1, 0.6), plain(JADE, 0.3), (-5, 0, 45)),
            on_cape((-0.6, 17.8, 3.9), (1.2, 3.6, 0.9), plain(AZURE, 0.4)), on_cape((-1, 21.2, 3.9), (2, 1.6, 1), gold)]
    # the stiff collar that frames the nape, open in front
    collar = lambda inner: by_side(plain(NIGHT, 0.3), **{inner: plain(AZURE, 0.3)}, top=plain(GOLD, 0.2))
    out += [Box("body", (-5.4, 24.2, 4.6), (10.8, 5, 0.7), collar("front"), (6, 0, 0), (0, 24.2, 4.8)), Box("body", (-6, 24.2, -0.6), (0.7, 4.2, 5.8), collar("left"), (0, 0, 6), (-5.6, 24.2, 0)),
            Box("body", (5.3, 24.2, -0.6), (0.7, 4.2, 5.8), collar("right"), (0, 0, -6), (5.6, 24.2, 0))]
    for arm, m, s in ARMS:
        # three sleeves in one another
        out += [Box(arm, (m - 2.4, 13.4, -2.4), (4.8, 3, 4.8), plain(LIME, 0.3)), Box(arm, (m - 2.75, 14.2, -2.75), (5.5, 4, 5.5), edged(plain(AZURE, 0.4), SILVER, 0.8, ("bottom",))),
                Box(arm, (m - 3.1, 15.8, -3.1), (6.2, 7.2, 6.2), dark(3 + s, "bottom"))]
        out += wing(arm, m, s)
    # tall narrow crown, pin across, a cord on each side
    out += [Box("head", (-1.6, 32, -1.4), (3.2, 3, 3.2), strands(HAIR, 2)), Box("head", (-2.3, 32.3, -2.1), (4.6, 1.1, 4.6), gold), Box("head", (-1.8, 33.2, -1.7), (3.6, 3.6, 3.6), edged(plain(NIGHT, 0.3), GOLD, 1, ("top", "start", "end"))),
            Box("head", (-1.3, 36.6, -1.2), (2.6, 1.4, 2.6), gold), Box("head", (-0.5, 33.2, -2.3), (1, 5.6, 0.8), plain(tone(GOLD, 1.4), 0.3)), Box("head", (-0.6, 34.4, -2.6), (1.2, 1.2, 0.5), plain(JADE, 0.3)),
            bar("head", (-5, 34.6, 0.2), (5, 34.6, 0.2), 0.6, gold)]
    for x in (-5.2, 5.2):
        out += [Box("head", (x - 0.55, 34.1, -0.3), (1.1, 1.1, 1.1), plain(JADE, 0.3)), Box("head", (x - 0.2, 28.4, 0), (0.4, 5.8, 0.4), plain(GOLD, 0.2)), Box("head", (x - 0.45, 27, -0.2), (0.9, 1.6, 0.9), plain(AZURE, 0.3))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master}
