"""
The chiefs of seven sects. They share the cut of a robe; each has something of his own in his back.
Those of Mount Hua, of the Peng and of Shaolin are with the people of their sect.
"""
import math

import demon_celeste as demon
import dongying
import yang
from people import body, strands, tail
from tailor import Box, Floating, bar, by_side, cloth, edged, floating, grain, lobes, mix, over, plain, product, rgb, rotation, tone, worn

ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
BLACK, GOLD, SNOW, SILVER = rgb("#221F2B"), rgb("#D9A441"), rgb("#F2EFEA"), rgb("#D5D9E2")


def shoes(sole, top):
    out = []
    for leg, x in (("right_leg", -4.3), ("left_leg", -0.05)):
        out += [Box(leg, (x, 0, -2.4), (4.35, 5, 4.8), plain(top, .3)), Box(leg, (x + .2, 0, -3.5), (3.95, 1.6, 1.3), plain(top, .3)), Box(leg, (x - .1, 0, -3.6), (4.55, .6, 6.2), plain(sole, .2))]
    return out


def robe(cut, under, inner, belt, long=12.6, rows=2):
    """cut(side) tells main colour, colour of the bottom, trim and lining of the wearer's side: -1 right, 1 left."""
    out = [Box("body", (-4.3, 12, -2.3), (8.6, 12.2, 4.6), cloth(under, .3)), Box("body", (-4.4, 3.4, -2.6), (8.8, 9.2, .5), edged(cloth(under, .6, 2), cut(1)[2], 1), (5, 0, 0), (0, 12.6, -2.4))]
    out += [bar("body", (3, 24, -2.5), (-2.6, 14.6, -2.7), 1.3, plain(belt, .3)), bar("body", (-3, 24, -2.4), (-.4, 19, -2.6), 1.3, plain(belt, .3))]
    w = 13.6
    for s in (-1, 1):
        main, below, trim, lining = cut(s)
        coat = cloth(main, .6, 4)
        fall = lambda seed: cloth(main, .8, seed, fade=below)
        lined = lambda p: by_side(p, back=cloth(lining, .6, 1))
        hem = lambda p, *on: edged(p, trim, 1, on + ("bottom",))
        l = lambda x, size: x if s > 0 else -x - size
        out += [Box("body", (l(2.6, 2.2), 12.4, -2.95), (2.2, 11.9, .65), edged(coat, trim, 1, ("start" if s > 0 else "end",))), Box("body", (l(0, 4.8), 12.4, 2.3), (4.8, 11.9, .7), coat), Box("body", (l(4.35, .5), 12.4, -2.4), (.5, 11.6, 4.8), coat),
                Box("body", (l(2.4, 2.4), 23.7, -2.95), (2.4, .7, 5.9), coat),
                Box("body", (l(1.1, 4.3), w - long, -3.1), (4.3, long, .55), lined(hem(fall(5), "start" if s > 0 else "end")), (9, 0, 6 * s), (3 * s, w, -2.9)),
                Box("body", (l(4.65, .55), w - long, -2.8), (.55, long, 5.6), hem(fall(7)), (0, 0, 10 * s), (4.9 * s, w, 0)),
                Box("body", (l(-.1, 5.7), w - long - .3, 2.6), (5.7, long + .3, .55), hem(fall(9)), (-14, 0, 4 * s), (3 * s, w, 2.9))]
        arm, x, _ = ARMS[(s + 1) // 2]
        m = x + 2
        out.append(Box(arm, (x - .5, 18.2, -2.55), (5, 6.2, 5.1), coat))
        for low, wide, deep, colour, fade in ((10.2, 6, 2.7, inner, inner), (11.8, 6.5, 3, main, below))[2 - rows:]:
            h = wide / 2
            for at, size, turn, seed in (((m - h, low + 1, -deep - .5), (wide, 8.6, .5), (8, 0, 0), 1), ((m - h, low, deep), (wide, 9.6, .5), (-14, 0, 0), 2), ((m - h, low + .5, -deep), (.5, 9.1, 2 * deep), (0, 0, -7), 3), ((m + h - .5, low + .5, -deep), (.5, 9.1, 2 * deep), (0, 0, 7), 4)):
                out.append(Box(arm, at, size, hem(cloth(colour, .7, seed, fade=fade)), turn, (at[0] + size[0] / 2, at[1] + size[1], at[2] + size[2] / 2)))
    t = cut(1)[2]
    return out + [Box("body", (-5.05, 11.8, -3.2), (10.1, 3.4, 6.4), edged(plain(belt, .3), t, .8, ("top", "bottom")))]


def pads(colour, trim, rows=2, grow=0):
    out = []
    for arm, x, s in ARMS:
        m = x + 2
        for i in range(rows):
            y, reach = 20.6 + 1.9 * i, 3.3 - .15 * i
            c = colour(s) if callable(colour) else colour
            out.append(Box(arm, (m - 3.8 - grow if s < 0 else m - 2.2, y, -reach), (6 + grow, 2, reach * 2), edged(plain(tone(c, .8 * i), .35), trim, .7, ("top", "bottom")), (0, 0, -s * (10 + 5 * i)), (m - s * 1.6, y + 1, 0)))
    return out


def collar(main, trim, lining, tall=3.6, lean=12):
    c, i = edged(cloth(main, .5, 4), trim, .8, ("top",)), cloth(lining, .4)
    return [Box("body", (-4.2, 23.9, 2.4), (8.4, tall, .6), by_side(c, front=i), (-16, 0, 0), (0, 24, 2.6)), Box("body", (-4.8, 23.9, -1.6), (.6, tall - .6, 4.4), by_side(c, left=i), (0, 0, lean), (-4.5, 24, 0)), Box("body", (4.2, 23.9, -1.6), (.6, tall - .6, 4.4), by_side(c, right=i), (0, 0, -lean), (4.5, 24, 0))]


def locks(pick):
    """Hair parted so that the eyes are seen; pick(side) is its colour."""
    out = []
    for s in (-1, 1):
        k = strands(pick(s)); l = lambda x, size: x if s > 0 else -x - size
        out += [Box("head", (l(0, 4.4), 30.2, -4.4), (4.4, 2.2, 8.8), k), Box("head", (l(0, 4.4), 24.6, 1), (4.4, 6, 3.4), k), Box("head", (l(3.8, .6), 26, -1.2), (.6, 4.6, 2.4), k)]
        for x, wide, long, lean in ((.2, 1.3, 1.3, -18), (1.4, 1.5, 2.2, -14), (2.7, 1.5, 3.6, -5)):
            out.append(Box("head", (l(x, wide), 31.4 - long, -4.8), (wide, long, .6), k, (0, 0, lean * s), (s * (x + wide / 2), 31.4, -4.5)))
    return out


def loose(pick, low=8, side=16.4):
    out = []
    for s in (-1, 1):
        l = lambda x, size: x if s > 0 else -x - size
        out += [Box("head", (l(1.9, 2.1), low + 1.6, 3.5), (2.1, 23.4 - low, 1.1), strands(pick(s), 1), (2, 0, 2 * s), (0, 25, 4)), Box("head", (l(0, 1.95), low, 3.6), (1.95, 25 - low, 1.1), strands(pick(s), 2), (2, 0, 0), (0, 25, 4)),
                Box("head", (l(3.9, 1), side, -4.3), (1, 25.8 - side, 1.2), strands(pick(s), 4), (0, 0, s * 3), (s * 4.4, 25.6, -4))]
    return out


def cape(main, trim, lining, below=None, wide=16, high=23.4, z=4.4, lean=-12, marks=None):
    p = edged(cloth(main, .7, 2, fade=below), trim, 1, ("start", "end", "bottom"))
    if marks: p = over(p, ("back", marks))
    return [Box("body", (-wide / 2, 24.2 - high, z), (wide, high, .6), by_side(p, front=cloth(lining, .6)), (lean, 0, 0), (0, 24.2, z)), Box("body", (-wide / 2 + .8, 23, 1.6), (wide - 1.6, 2, z - .8), edged(cloth(main, .4), trim, .7))]


def yang_leader():
    """The general of the setting sun: black lacquer, gold, seven spears open behind him."""
    RED, NIGHT, GREY = rgb("#A81C24"), rgb("#2C2A33"), rgb("#B9B4B0")
    out = body(cloth(BLACK, .4), eyes="#A8641E", brow="#8F8A88") + yang.hair(GREY) + yang.boots(NIGHT, RED, 6)
    r = lambda seed, *on: edged(cloth(RED, .8, seed, fade=tone(RED, -3)), GOLD, 1, ("bottom",) + on)
    w = 12.8
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(BLACK, .5))]
    for s in (-1, 1):
        a = "start" if s > 0 else "end"
        out += [Box("body", (.1 if s > 0 else -5, w - 11, -2.9), (4.9, 11, .5), r(1 + s, a), (7, 0, 4 * s), (3 * s, w, -2.7)), Box("body", (4.7 if s > 0 else -5.2, w - 11, -2.6), (.5, 11, 5.2), r(3), (0, 0, 8 * s), (5 * s, w, 0)),
                Box("body", (0 if s > 0 else -5.2, w - 11.4, 2.5), (5.2, 11.4, .5), r(5), (-13, 0, 3 * s), (3 * s, w, 2.8))]
        out += yang.tiers((4.6 if s > 0 else -5.8, 12, -3.1), 1.2, 6.2, 3, 2.7, NIGHT, GOLD, (0, 0, s * 13), (s * 4.8, 12.4, 0)) + yang.tiers((1.7 if s > 0 else -5.1, 12, -3.8), 3.4, .9, 3, 2.7, NIGHT, GOLD, (10, 0, s * 7), (s * 3.4, 12.4, -3.2))
    out += yang.chest(4, 2.7, 23.6, GOLD, NIGHT) + yang.disc("body", 0, 18.8, -4, 3)
    out += [Box("body", (-5.3, 11.5, -3.8), (10.6, 2.6, 7.6), edged(plain(RED, .3), GOLD, .9, ("top", "bottom"))), Box("body", (-1.9, 11.2, -4.5), (3.8, 3.2, .9), plain(GOLD, .45))]
    out += cape(RED, GOLD, BLACK, tone(RED, -3), 15, 23.2)
    for arm, x, s in ARMS:
        out += yang.shoulder(arm, x, s, 3, NIGHT, GOLD) + [Box(arm, (x - .35, 16, -2.35), (4.7, 6, 4.7), cloth(RED, .6, 3)), Box(arm, (x - .55, 12.8, -2.55), (5.1, 4.9, 5.1), edged(yang.scales(NIGHT), GOLD, 1, ("top", "bottom")))]
        for i, (tall, lean) in enumerate(((4.4, 34), (3.6, 52), (2.8, 70))):
            out.append(Box(arm, (x + 2 + s * 1.4 - .8, 23.6, -1.8 + 1.5 * i), (1.6, tall, .7), edged(plain(GOLD, .4), tone(GOLD, 2), .7, ("top",)), (0, 0, -s * lean), (x + 2 + s * 1.4, 23.6, 0)))
    spears, c = [], (0, 17, 6.4)
    for i, t in enumerate((-78, -52, -26, 0, 26, 52, 78)):
        far = 17.5 + 2.2 * math.cos(math.radians(t)); z = c[2] + .12 * (i % 2)
        add = lambda low, size, p, extra=0, glow=False: spears.append(Box("body", (low[0], c[1] + low[1], z + low[2]), size, p, product(rotation(0, 0, -t), rotation(0, 0, extra)) if extra else (0, 0, -t), c if not extra else None, glow))
        add((-.4, -4, 0), (.8, far + 4, .8), plain(rgb("#4A2A22"), .4)); add((-.7, far - 1.6, -.15), (1.4, 1.2, 1.1), plain(GOLD, .4)); add((-1.2, far - 4.4, -.2), (2.4, 2.8, 1.2), lobes(cloth(RED, 1.4, i), 3, 1))
        add((-1, far - .4, .15), (2, 3.2, .5), plain(SILVER, .3)); add((-.6, far + 2.8, .18), (1.2, 1.4, .44), plain(tone(SILVER, 1), .2)); add((-.25, far + 4.2, .2), (.5, .9, .4), plain(tone(SILVER, 2), .1))
    out += worn("chest", spears)
    bowl = plain(NIGHT, .3)
    out += [Box("head", (-4.8, 29.8, -4.9), (9.6, 2.5, 9.8), bowl), Box("head", (-3.6, 32.2, -3.5), (7.2, 1.7, 7), bowl), Box("head", (-1.5, 33.8, -1.5), (3, 1.4, 3), plain(GOLD, .4)), Box("head", (-5.1, 29.3, -5.3), (10.2, 1.1, 10.4), plain(GOLD, .35)),
            Box("head", (-1.2, 30, -5.8), (2.4, 4.2, .8), edged(plain(GOLD, .4), tone(GOLD, 2), .8, ("top",)), (8, 0, 0)), Box("head", (-.6, 31, -6.1), (1.2, 1.2, .5), plain(RED, .2), (0, 0, 45))]
    for s in (-1, 1):
        for i, (tall, lean) in enumerate(((6.4, 24), (5.2, 44), (4, 64))):
            out.append(Box("head", (s * 4.8 - .8, 30, -2.6 + 1.5 * i), (1.6, tall, .6), edged(plain(GOLD, .4), tone(GOLD, 2), .7, ("top",)), (0, 0, -s * lean), (s * 4.8, 30.2, 0)))
    for i in range(2):
        out.append(Box("head", (-5 - .3 * i, 27.4 - i * 1.8, .6), (10 + .6 * i, 2.2, 4.6 + .5 * i), edged(yang.scales(NIGHT, i), GOLD, .9), (-5, 0, 0), (0, 29, 1)))
    out += [bar("head", a, b, t, cloth(tone(RED, .5 * (i % 2)), 1, i)) for i, (a, b, t) in enumerate((((0, 34.6, 0), (0, 37.6, 1), 1.6), ((0, 37.6, 1), (0, 38.4, 3.6), 2.4), ((0, 38.4, 3.6), (0, 36, 6), 2.4), ((0, 36, 6), (0, 31, 7.2), 1.9)))]
    g = lambda k: strands(GREY, k)
    return out + [Box("head", (-2.4, 24.6, -4.7), (4.8, .8, .8), g(1)), Box("head", (-2, 21.8, -4.8), (4, 2.6, 1), g(2)), Box("head", (-1.2, 19.4, -4.9), (2.4, 2.6, .9), g(3))]


def wudang_leader():
    """The two inks: one half of him is night, the other is day."""
    INKS = {-1: (BLACK, rgb("#3A3846"), SILVER, SNOW), 1: (SNOW, rgb("#C9CCD4"), BLACK, BLACK)}
    out = body(cloth(SNOW, .3), eyes="#4C5568", brow="#55535E") + shoes(SNOW, BLACK) + robe(lambda s: INKS[s], SNOW, rgb("#8E93A0"), BLACK)
    out += pads(lambda s: INKS[s][0], SILVER) + collar(BLACK, SILVER, SNOW, 3)
    def taiji(u, v, w, h, side):
        if side not in ("front", "back"): return None
        x, y, r = (int(u) + .5 - w / 2) * (1 if side == "front" else -1), h / 2 - int(v) - .5, w / 2
        d = math.hypot(x, y)
        if d > r: return None
        if d > r - 1.1: return SILVER
        r -= 1
        for at, here, dot in ((r / 2, SNOW, BLACK), (-r / 2, BLACK, SNOW)):
            q = math.hypot(x, y - at)
            if q < r * .17: return dot
            if q < r / 2: return here
        return SNOW if x > 0 else BLACK
    out += [Box("body", (-11.5, 14.5, 6), (23, 23, .7), taiji)]
    for k, colour in ((0, BLACK), (180, SNOW)):
        at = [(math.sin(math.radians(k + 22 * i)) * (11.4 - .1 * i), 2.6 + .75 * i, math.cos(math.radians(k + 22 * i)) * (9.6 - .1 * i) - .4) for i in range(17)]
        out += worn("chest", [bar("body", a, tuple(q + (q - p) * .15 for p, q in zip(a, b)), .35 + 1.1 * math.sin(math.pi * (i + .6) / 17), plain(tone(colour, .5 * (i % 2)), .2)) for i, (a, b) in enumerate(zip(at, at[1:]))])
    hue = lambda s: rgb("#26242E") if s > 0 else rgb("#E6E3EA")
    out += locks(hue) + loose(hue, 9) + [Box("head", (-1.6, 32, -.2), (1.6, 3, 3.2), strands(hue(-1), 2)), Box("head", (0, 32, -.2), (1.6, 3, 3.2), strands(hue(1), 2)), Box("head", (-2, 32, -.6), (4, .9, 4), plain(SILVER, .4)), bar("head", (-4.6, 33.4, 1.4), (4.6, 34, 1.4), .55, plain(rgb("#8FBFA8"), .4))]
    return out


def tang_leader():
    """The mother of a thousand needles: six legs of steel open from her back."""
    INK, VENOM, VIOLET, BRONZE, PALE = rgb("#1E2224"), rgb("#7CF06A"), rgb("#5A2C78"), rgb("#B88A45"), rgb("#EBCBB0")
    out = body(cloth(INK, .3), PALE, eyes="#4FA83C", brow="#2B2A36") + shoes(BRONZE, INK) + robe(lambda s: (INK, rgb("#1F5A41"), BRONZE, VIOLET), rgb("#1F5A41"), VIOLET, VIOLET)
    out += collar(INK, BRONZE, VIOLET, 5, 18) + pads(INK, BRONZE, 2)
    joint, steel, lit = plain(BRONZE, .4), plain(rgb("#3A4046"), .4), plain(VENOM, .1)
    out += [Box("body", (-2.6, 14.6, 3), (5.2, 8, 2), edged(plain(INK, .3), BRONZE, .8, ("top", "bottom", "start", "end"))), Box("body", (-1.2, 17.4, 4.8), (2.4, 2.4, .7), lit, (0, 0, 45), glow=True)]
    for s in (-1, 1):
        for y, knee, foot in ((21.4, (11, 35, 7.4), (18, 27, 2)), (18.6, (14, 26, 8.6), (20.4, 14.6, 3.4)), (15.8, (11.6, 17.6, 9), (16, 4.6, 5.4))):
            a, k, f = (s * 2.2, y, 4.6), (s * knee[0], knee[1], knee[2]), (s * foot[0], foot[1], foot[2])
            m = tuple(p + (q - p) * .62 for p, q in zip(k, f))
            out += worn("chest", [bar("body", a, k, 1.3, steel), bar("body", k, m, 1, steel), bar("body", m, f, .6, plain(rgb("#C8D0D4"), .2)), bar("body", tuple(p + (q - p) * .6 for p, q in zip(m, f)), tuple(p + (q - p) * 1.12 for p, q in zip(m, f)), .4, lit, True)])
            out += worn("chest", [Box("body", tuple(c - .95 for c in p), (1.9,) * 3, joint, (45, 0, 45)) for p in (k,)] + [Box("body", tuple(c - .7 for c in m), (1.4,) * 3, joint, (0, 45, 0)), Box("body", tuple(c - .9 for c in a), (1.8,) * 3, joint)])
    h = rgb("#2A2636")
    out += locks(lambda s: h) + loose(lambda s: h, 7, 14) + [Box("head", (-4.3, 24, -4.6), (8.6, 2.7, .5), edged(cloth(VIOLET, .6), BRONZE, .7, ("top",))), Box("head", (-2.2, 32, .2), (4.4, 2.6, 3.6), strands(h, 2)), Box("head", (-2.6, 32, -.2), (5.2, .9, 4.4), joint)]
    for t in (-64, -40, -16, 16, 40, 64):
        out += [Box("head", (-.25, 34, 2.2), (.5, 7, .5), plain(rgb("#DCE3E6"), .2), (0, 0, -t), (0, 33.4, 2.4)), Box("head", (-.55, 40.4, 1.9), (1.1, 1.1, 1.1), lit, (0, 0, -t), (0, 33.4, 2.4), glow=True)]
    return out + [Box("head", (-.5, 28.6, -4.5), (1, 1, .5), lit, (0, 0, 45), glow=True)]


STARLIGHT = plain(rgb("#FFF0B0"), .05)


def star(p, r, turn=(0, 0, 0)):
    """Four long points and four short ones, in gold, around a light."""
    m = rotation(*turn)
    out = []
    for i in range(8):
        a = 45 * i
        l = r if i % 2 == 0 else r * .62
        out.append(Box("body", (p[0] - r * .17, p[1], p[2] - .3), (r * .34, l, .6), plain(GOLD if i % 2 else rgb("#FFE08A"), .3), product(m, rotation(0, 0, a)), p))
    return out + [Box("body", tuple(c - r * .3 for c in p[:2]) + (p[2] - .7,), (r * .6, r * .6, 1.4), STARLIGHT, product(m, rotation(0, 0, 45)), p, True)]


def taoistes_leader():
    """The master of the seven stars: the river of heaven rises behind him as a scarf and falls from his arms."""
    NIGHT, DEEP, RED = rgb("#27336B"), rgb("#141735"), rgb("#B3261E")
    out = body(cloth(SNOW, .3), eyes="#3D4F9C", brow="#26222E") + shoes(GOLD, DEEP) + robe(lambda s: (NIGHT, DEEP, GOLD, RED), SNOW, RED, DEEP)
    out += collar(NIGHT, GOLD, RED, 3.4) + pads(NIGHT, GOLD)
    # the bottom of the robe is a night full of stars
    out += [Box("body", (x, y, -3.3), (.8, .8, .5), STARLIGHT, (9, 0, 45), (x, 13.6, -2.9), True) for x, y in ((-3.6, 8), (3, 6.4), (2, 10), (-2.6, 4.6))]
    out += [Box("body", (x, y, 2.95 + (13.6 - y) * .26), (w, w, .5), STARLIGHT, (-14, 0, 0), None, True) for x, y, w in ((-4.4, 9.4, .6), (-2.6, 6.4, .9), (-5, 3.4, .6), (-1.2, 3.6, .6), (1.4, 8.6, .6), (3.4, 5.6, .9), (1.8, 3, .6), (4.8, 9, .6), (-.8, 10.6, .6))]
    h = rgb("#25222C")
    out += locks(lambda s: h) + loose(lambda s: h, 10) + [Box("head", (-2.6, 32, -1.4), (5.2, 1.4, 5.2), plain(GOLD, .4)), Box("head", (-2, 33.2, -.8), (4, 4, 4), edged(plain(DEEP, .3), GOLD, .8, ("top",))), Box("head", (-.7, 34.4, -1.2), (1.4, 1.4, .6), STARLIGHT, (0, 0, 45), glow=True), bar("head", (-5, 34.4, 1.2), (5, 34.4, 1.2), .6, plain(GOLD, .4))]
    out += [Box("head", (-2.4, 24.8, -4.6), (4.8, .7, .7), strands(h, 1)), Box("head", (-.9, 20.6, -4.8), (1.8, 3.6, .9), strands(h, 2)), Box("head", (-.5, 17.8, -4.8), (1, 3, .7), strands(h, 3))]
    scarf, half = [], [(0, 39.5, 8), (4.6, 38.6, 7.8), (8.6, 35.6, 7.2), (11, 31, 6.2), (11.4, 25.6, 4.6), (10.2, 20.6, 2.8), (9.8, 16, 1.4), (11.2, 11, .8), (12.4, 6.4, 1.6), (11.6, 2.4, 2.8)]
    pale, mid = rgb("#8A7BE0"), rgb("#3F4FB4")
    for s in (-1, 1):
        for i, (a, b) in enumerate(zip(half, half[1:])):
            a, b = (s * a[0], *a[1:]), (s * b[0], *b[1:])
            e = tuple(q + (q - p) * .08 for p, q in zip(a, b))
            wide = 3.4 if i < 7 else 3.4 - .6 * (i - 6)
            hue = mix(mid, pale, (i % 3) / 2) if i > 5 else mix(DEEP, mid, i / 6)
            t = bar("body", a, e, 1, lambda u, v, w, h, side, hue=hue, i=i: tone(hue, round((grain(u, v, i) - .5) * 2)))
            # flat as cloth, its breadth to the front
            low, size = t.low, t.size
            t.low, t.size = (t.around[0] - wide / 2, low[1], t.around[2] - .3), (wide, size[1], .6)
            scarf.append(t)
            for k in (.3, .75):
                if (i * 2 + int(k * 4)) % 3 == 2: continue
                p = [x + (y - x) * k for x, y in zip(a, b)]; g = grain(i, k * 10, 3); o = (g - .5) * 1.8
                scarf.append(Box("body", (p[0] + o - .35, p[1] - .35, p[2] - .6), (.7, .7, 1.2), STARLIGHT, (0, 0, 45), glow=True))
    for i, (x, y, r) in enumerate(((-9.9, 33.4, 2.1), (-6.8, 37.2, 2.1), (0, 39.6, 2.7), (6.8, 37.2, 2.1), (9.9, 33.4, 2.1), (11.6, 28, 1.9), (-11.6, 28, 1.9))):
        scarf += star((x, y, 7 if y > 30 else 5.2), r)
    return out + worn("chest", scarf)


def namgung_leader():
    """The emperor of azure. Five swords fly behind him: folded with their points down, they turn and open as a throne when he fights."""
    AZURE, NIGHT, INK, LIT = rgb("#2F6CC0"), rgb("#16264D"), rgb("#1F2130"), plain(rgb("#9FE0FF"), .1)
    out = body(cloth(SNOW, .3), eyes="#2F6CC0", brow="#1F2130") + shoes(GOLD, NIGHT) + robe(lambda s: (AZURE, NIGHT, GOLD, SNOW), SNOW, SNOW, NIGHT)
    out += [Box("body", (-1.7, 11.7, -3.8), (3.4, 3.5, .8), plain(GOLD, .4)), Box("body", (-1, 12.5, -4.1), (2, 2, .5), plain(rgb("#8FCBA6"), .4))]
    out += collar(AZURE, GOLD, SNOW, 3.6) + pads(AZURE, GOLD, 3, .6) + locks(lambda s: INK) + loose(lambda s: INK, 10) + cape(NIGHT, GOLD, AZURE, AZURE, 14.5, 23.2, 4.2, -10)
    # a crown of gold as a rising flame, on hair drawn up
    out += [Box("head", (-1.8, 32, -.8), (3.6, 2.8, 3.6), strands(INK, 2)), Box("head", (-2.5, 31.9, -1.6), (5, 1.1, 5), plain(GOLD, .4)), bar("head", (-5, 33.8, .8), (5, 33.8, .8), .55, plain(GOLD, .4)), Box("head", (-.6, 33.6, -2.4), (1.2, 1.2, .6), LIT, (0, 0, 45), glow=True)]
    for x, tall, lean in ((0, 6, 0), (-1.6, 4.3, 12), (1.6, 4.3, -12), (-2.7, 3, 26), (2.7, 3, -26)):
        out.append(Box("head", (x - .7, 32.6, -1.9), (1.4, tall, .6), edged(plain(GOLD, .4), tone(GOLD, 2.4), .8, ("top",)), (0, 0, lean), (x, 32.6, -1.6)))
    steel = edged(plain(rgb("#D3DBE8"), .3), SNOW, .7, ("start", "end"))
    for i in range(-2, 3):
        k = abs(i)
        x, top, low, z, w = i * 5.4, 43 - 4.2 * k, 17 + 1.2 * k, 7.6 - .5 * k, 2.6 - .25 * k
        middle = (low + top) / 2
        sword = [Box("body", (x - w / 2, low + 5, z), (w, top - low - 7, .8), steel), Box("body", (x - w * .32, top - 2, z + .05), (w * .64, 1.3, .7), steel), Box("body", (x - w * .14, top - .8, z + .1), (w * .28, 1, .6), steel), Box("body", (x - .3, low + 6, z - .15), (.6, top - low - 11, 1.1), LIT, glow=True),
                 Box("body", (x - 1.9, low + 4, z - .35), (3.8, 1.3, 1.5), edged(plain(GOLD, .4), tone(GOLD, 2), .6, ("top",))), Box("body", (x - .5, low + .8, z), (1, 3.4, .9), plain(NIGHT, .5)), Box("body", (x - .8, low - .4, z - .2), (1.6, 1.4, 1.2), plain(GOLD, .4))]
        way = -1 if i < 0 else 1
        out += worn("chest", floating(Floating((x, middle, z + .4), rest=(i * 2.3 - x, 15.5 - .4 * k - middle, 9.8 - z), turn=way * (180 - 7 * k), period=3.4 + .5 * k, phase=.21 * (i + 2), bob=.8, sway=2.2, late=k / 2), sword))
    return out


def dongying_leader():
    """The lord of the tide: the wave rises behind him, the moon is on his helmet."""
    D = dongying
    WHITE, CORD, DEEP = rgb("#E9EDF3"), rgb("#A8323A"), rgb("#24407A")
    out = body(cloth(D.NIGHT, .4), eyes="#7FA6D8", brow="#C8D0DC") + D.jacket(D.NIGHT) + D.collar(D.SILVER, D.INDIGO) + D.hakama(lambda seed: D.waves(D.pleats(D.NIGHT, seed), 2, D.SILVER, D.INDIGO), 1.4, 1.4) + D.sandals(D.FOAM, D.INK, D.INK)
    lace = lambda i: edged(plain(tone(WHITE, -.5 * (i % 2)), .3), CORD if i % 2 else D.SILVER, .7)
    for i in range(5):
        y = 21.4 - 2 * i
        out += [Box("body", (-4.7 - .1 * i, y, -3.2 - .06 * i), (9.4 + .2 * i, 2.3, .9), lace(i)), Box("body", (-4.7 - .1 * i, y, 2.3 + .06 * i), (9.4 + .2 * i, 2.3, .9), lace(i))]
    for k, x in enumerate((-5.4, -1.8, 1.8)):
        for i in range(3):
            out += [Box("body", (x, 9.6 - 2 * i, -3.6), (3.5, 2.3, .8), lace(i), (12, 0, (k - 1) * 5), (x + 1.7, 12, -3.2)), Box("body", (x, 9.6 - 2 * i, 2.8), (3.5, 2.3, .8), lace(i), (-12, 0, (k - 1) * 5), (x + 1.7, 12, 3.2))]
    out += [Box("body", (-5, 11.4, -3.6), (10, 2, 7.2), plain(CORD, .3)), Box("body", (-1.2, 11.2, -4.3), (2.4, 2.4, 1), plain(D.ROPE, .5), (0, 0, 45))]
    for arm, x, s in ARMS:
        edge = x if s < 0 else x + 4
        out += D.square_sleeve(arm, x, s, lambda seed: edged(cloth(D.NIGHT, .6, seed), D.SILVER, 1), drop=5, wide=.7)
        for i in range(5):
            out.append(Box(arm, (min(edge, edge + s * 1.2) + s * i * .34, 22.8 - i * 1.7, -3.6), (1.2, 2, 7.2), lace(i), (0, 0, s * 12), (edge, 24, 0)))
        out.append(Box(arm, (x - .9, 24, -3.3), (5.8, .9, 6.6), lace(1), (0, 0, s * 8), (x + 2, 24, 0)))
    # the great wave, drawn in pixels, its foam open like claws over his head
    def wave(u, v, w, h, side):
        if side not in ("front", "back"):
            return None
        x, y, r = (int(u) + .5 - w / 2) * (1 if side == "front" else -1), h / 2 - int(v) - .5, w / 2
        far = math.hypot(x, y)
        if far > r:
            return None
        near, angle = math.hypot(x + r * .26, y + r * .10), math.atan2(y + r * .10, x + r * .26)
        foaming = angle > -.2 or angle < -2.9
        claw = r * .15 * abs(math.sin(7 * angle)) if foaming else 0
        behind = x < -r * .1 and y < -r * .1 and near < r * 1.2 and y > -r * .72 - .8 * math.sin(x)
        if near < r * .66 - claw or behind:
            return None
        if foaming and near < r * .66 + 1.4 or far > r - 1.3 and y > -r * .2:
            return D.FOAM
        return (DEEP, rgb("#3F67AE"), rgb("#7FA6D8"))[int((far + 1.2 * math.sin(3 * angle)) / 1.5) % 3]
    out += [Box("body", (-14, 10, 6.8), (28, 28, .8), wave)]
    out += [Box("body", (x - r / 2, y - r / 2, 6.4), (r,) * 3, plain(D.FOAM, .1), (45, 0, 45)) for x, y, r in ((-15, 30, 1.1), (-13, 33.6, .8), (-16, 26, .8), (-9, 38.8, .9))]
    bowl = plain(D.NIGHT, .3)
    out += [Box("head", (-4.7, 30, -4.8), (9.4, 2.4, 9.6), bowl), Box("head", (-3.6, 32.3, -3.6), (7.2, 1.6, 7.2), bowl), Box("head", (-1, 33.8, -1), (2, 1, 2), plain(D.SILVER, .4)), Box("head", (-5.2, 29.4, -6.2), (10.4, .9, 4), edged(bowl, D.SILVER, .6), (10, 0, 0))]
    for i in range(3):
        g, y = .5 * i, 28.2 - 1.6 * i
        out += [Box("head", (-5 - g, y, 3.6 + g), (10 + 2 * g, 2, .8), lace(i)), Box("head", (-5.2 - g, y, -2), (.8, 2, 6 + g), lace(i)), Box("head", (4.4 + g, y, -2), (.8, 2, 6 + g), lace(i))]
    out += [Box("head", (s * 5.6 - .5, 28, -3.6), (1, 3.4, 2.4), edged(plain(WHITE, .3), CORD, .7), (0, -s * 35, -s * 8)) for s in (-1, 1)]
    out += [bar("head", (s * a[0], a[1], -5.6), (s * b[0], b[1], -5.6), t, plain(D.MOON, .25)) for s in (-1, 1) for a, b, t in (((0, 31.6), (3, 32.8), 1.7), ((3, 32.6), (5.2, 35.4), 1.5), ((5.2, 35.2), (5.8, 38.6), 1.2), ((5.8, 38.4), (5, 41), .8))]
    return out + D.half_mask() + tail("head", [(0, 28, 4.4), (0, 24, 5.6), (0, 18, 6), (.3, 12, 5.6)], 3, D.FROST)


def demon_leader():
    """The black sun: a crown of night behind a white head."""
    M = demon
    COAL, FIRE = rgb("#17151B"), rgb("#FF2B3A")
    out = body(cloth(COAL, .3), rgb("#E3C4AE"), eyes="#FF2B3A", brow="#D8D4DC") + shoes(M.STEEL, COAL) + robe(lambda s: (COAL, M.WINE, M.STEEL, M.EMBER), COAL, M.WINE, COAL)
    lit = plain(FIRE, .1)
    out += [Box("body", (-1.4, 12, -3.9), (2.8, 2.8, .9), plain(M.STEEL, .5), (0, 0, 45)), Box("body", (-.6, 12.8, -4.2), (1.2, 1.2, .5), lit, (0, 0, 45), glow=True)]
    out += cape(COAL, M.STEEL, M.EMBER, M.WINE, 17, 24, 4.6, -13) + collar(COAL, M.STEEL, M.EMBER, 6, 20)
    for arm, x, s in ARMS:
        for i, (tall, lean, z) in enumerate(((7, 28, -1.6), (6, 48, .2), (4.8, 68, 1.8))):
            b = (x + 2 + s * 1, 23)
            out += [Box(arm, (b[0] - 1, b[1], z - .7), (2, tall * .6, 1.4), plain(tone(COAL, 1), .4), (0, 0, -s * lean), (*b, z)), Box(arm, (b[0] - .55, b[1] + tall * .55, z - .45), (1.1, tall * .5, .9), plain(M.STEEL, .4), (0, 0, -s * lean), (*b, z))]
        out += [Box(arm, (x - .8, 20.4, -2.9), (5.6, 3.6, 5.8), edged(plain(COAL, .4), M.STEEL, .8, ("top", "bottom")), (0, 0, -s * 6))]
    c = (0, 28, 7.6)
    disc = lambda u, v, w, h, side: None if side not in ("front", "back") or math.hypot(int(u) + .5 - w / 2, int(v) + .5 - h / 2) > w / 2 else tone(COAL, -.6 if math.hypot(int(u) + .5 - w / 2, int(v) + .5 - h / 2) < w / 2 - 2 else .8)
    out += [Box("body", (-9, 19, c[2] - .4), (18, 18, .8), disc)]
    n = 24
    for i in range(n):
        t = 360 / n * i
        long = (5.4, 2, 3.4, 2)[i % 4]
        out += [Box("body", (-1.25, c[1] + 8.4, c[2] - .25), (2.5, 1, .5), lit, (0, 0, t), c, True), Box("body", (-.7, c[1] + 9.2, c[2] - .2), (1.4, long * .6, .4), lit, (0, 0, t), c, True), Box("body", (-.35, c[1] + 9.2 + long * .6, c[2] - .15), (.7, long * .4, .3), plain(rgb("#8E1020"), .1), (0, 0, t), c, True)]
    W = lambda s: rgb("#E4DFE6")
    out += locks(W) + loose(W, 8, 14)
    out += [Box("head", (-4.8, 30.2, -5), (9.6, 1.2, 9.8), plain(M.STEEL, .5)), Box("head", (-.6, 30.8, -5.4), (1.2, 1.2, .5), lit, (0, 0, 45), glow=True)]
    for x, tall, lean in ((-3.6, 3, 14), (-1.9, 4.4, 7), (0, 6, 0), (1.9, 4.4, -7), (3.6, 3, -14)):
        out += [Box("head", (x - .7, 31.2, -5), (1.4, tall * .6, .6), plain(COAL, .4), (0, 0, lean), (x, 31.2, -4.7)), Box("head", (x - .35, 31.2 + tall * .55, -4.95), (.7, tall * .5, .5), plain(tone(M.STEEL, 1), .3), (0, 0, lean), (x, 31.2, -4.7))]
    return out


LEADERS = {"yang": yang_leader, "wudang": wudang_leader, "tang": tang_leader, "taoistes": taoistes_leader, "namgung": namgung_leader, "dongying": dongying_leader, "demon_celeste": demon_leader}


def outfits(sect, module):
    """Those of all the ranks of a sect, its chief included."""
    return {**module.OUTFITS, **({"leader": LEADERS[sect]} if sect in LEADERS else {})}
