"""
The White Tiger of autumn, in Minecraft's own pixels: one mesh for each part, put together and moved by TigerPainter.

    python tools/models3d/white_tiger.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. It is modelled with flesh.py. Its body bends in its middle, at the origin
of its two halves. Its armour follows the flesh a little farther out, for it to lose it.
"""
import math
import sys

import numpy as np
from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour
from flesh import Flesh, tuft, set_eyes

PALETTES.update({
    "snow": ("#7d86a0", "#a3adc4", "#c4cddd", "#dfe5ee", "#f2f4f6", "#ffffff"),
    "ink": ("#10131f", "#1c2133", "#2c3349", "#444d68"),
    "steel": ("#2b3040", "#4b5468", "#7a869c", "#aab7c9", "#d6e0ea", "#f8fcff"),
    "night_steel": ("#151b2b", "#222c43", "#33425f", "#4c6184", "#7390b2", "#a9c5dc", "#e4f3fb"),
    "gilt": ("#6e430c", "#a96f14", "#dc9f2a", "#f8cf62", "#fff0b4"),
    "gold_eye": ("#ff9d1c", "#ffd84a", "#fffbd0"),
    "gum": ("#4a1826", "#8a3648", "#cf7580", "#eba9a6"),
    "ivory": ("#a89c80", "#d8ceb0", "#f4eeda", "#ffffff"),
    "silk": ("#6b1220", "#a31d2b", "#d8393a", "#f27058"),
})


# ============================================================================= ITS COAT
def white(x, y, z, n, soft=0.0):
    """White fur, blue in the shade, in large patches."""
    return "snow", 3.45 + 1.25 * n[2] - 0.35 * abs(n[0]) + 0.35 * blotch(x, y, z, 5) + soft


def striped(along, high, x, y, z, seed, every=8.5):
    """Whether a stripe goes there. They are wide on its side, end in points under it, and part in two here and there."""
    bent = along / every + 0.28 * blotch(x * 0.4, y * 0.5, z * 0.5, 5, seed) + 0.05 * abs(x) * 0.5
    f = bent % 1
    split = 0.13 * max(0.0, blotch(0, math.floor(bent) * 9, z, 6, seed + 2))
    wide = 0.25 * min(1.0, max(0.0, 1.05 - 1.15 * abs(high + 0.02) ** 1.6)) * (0.8 + 0.35 * blotch(0, math.floor(bent) * 5, z, 7, seed + 1))
    return abs(f - 0.5) < wide and not abs(f - 0.5) < split


def dark(x, y, z, n):
    return "ink", 1.0 + 1.2 * n[2] + 0.4 * blotch(x, y, z, 3)


def coat(seed, middle=0.0, half=12.0):
    def of(x, y, z, n, d):
        high = (z - middle) / half
        return dark(x, y, z, n) if striped(y, high if high < 0 else 0.55 * high, x, y, z, seed) and n[2] > -0.75 else white(x, y, z, n)
    return of


def locks(p, spots, soft=0.0):
    """Tufts that break its outline: (root, way, length, width)."""
    for root, way, long, wide in spots:
        for s in (1, -1):
            tuft(p, (s * root[0], root[1], root[2]), (s * way[0], way[1], way[2]), long, wide, lambda t: ("snow", 3.0 + 1.6 * t + soft))


CHEST = (Flesh(5).ball((0, -13, 0), (11.4, 17, 13)).ball((0, 1, 0.4), (9.8, 13, 10.6)).both("ball", (7, -18, 1), (6.4, 9.5, 12)).ball((0, -20, 9), (6, 9, 6))
         .ball((0, -27, 6), (9.6, 9, 10.5)).ball((0, -25, -6), (8.4, 8, 8.5)))
RUMP = (Flesh(5).ball((0, 1, 0.4), (9.8, 13, 10.6)).ball((0, 12, 1.2), (9.6, 14, 10.8)).both("ball", (5.6, 20, 0), (6.6, 10, 11.6)).ball((0, 26, 4), (5, 6, 6)))


def white_chest():
    p = Plant(MATURE, 1)
    CHEST.paint(p, coat(1))
    locks(p, [((a, -30 + 0.4 * a, -4 - 0.3 * a), (0.15 * a, -0.35, -1), 9 - 0.6 * a, 3) for a in (1, 4, 7)]
          + [((a, -24, -9), (0.1 * a, -0.2, -1), 8 - 0.6 * a, 3) for a in (1.5, 5)] + [((2, -12, -11), (0, 0.5, -1), 5, 2)])
    return p


def white_rump():
    p = Plant(MATURE, 2)
    RUMP.paint(p, coat(2))
    locks(p, [((2, 6, -9), (0, 0.6, -1), 5, 2), ((3, 13, -8), (0, 0.6, -1), 5, 2)])
    return p


# ============================================================================= ITS HEAD
SKULL = (Flesh(3.2).ball((0, 5, -1), (9.6, 10, 10.5)).ball((0, -7, 3.4), (11.6, 11, 9.8)).both("ball", (7.4, -9, -3), (5.8, 7, 6.8)).both("ball", (5.2, -14.5, 6.6), (4.8, 4, 3))
         .ball((0, -16, 0.8), (4.4, 8.5, 4.6)).both("ball", (3.1, -20.4, -3), (4.3, 5, 3.9), melt=1.6).ball((0, -24.2, 0.2), (2.7, 2, 1.8), melt=1.4))

# What is painted on its face, seen from the front: half of it, from its middle outwards, from the top of its brow down
FACE = {
    12: "kk..........",
    11: "k.....k.....",
    10: "kkkk..kkk...",
    9: "k.......kkk.",
    8: "kkkkk......k",
    7: "k..........k",
    6: "kkk........k",
    5: "...........k",
    4: "............",
    3: "............",
    2: "............",
    1: "..k........k",
    0: "nn..kk...kkk",
    -1: "nn..k..kk...",
    -2: "d..........k",
    -3: "d...s.s..kkk",
    -4: "d.......k...",
    -5: "d..s.s.....k",
    -6: "kkk.......kk",
}

# Its eyes, see flesh.py: lined with black down to its nose
KOHL = (
    "..bbbbbb.",
    "bbbbbbbbb",
    "bkkiipiik",
    "kkihhpiik",
    ".kkiipik.",
    "kk.kkkk..",
    "k........",
)


def white_head():
    p = Plant(MATURE, 3)
    cells, normals, far = SKULL.skin(0, 99)
    first = {}
    for x, y, z in cells.tolist():
        first[x, z] = min(first.get((x, z), 99), y)
    for (x, y, z), n, d in zip(cells.tolist(), normals, far):
        if d < -3.5:
            p.put((x, y, z), (0.5, 0.5, 0.5))
            continue
        a = int(abs(x + 0.5))
        row = FACE.get(z, "")
        mark = row[a] if a < len(row) and y - first[x, z] < 3 and n[1] < 0.1 and y < -4 else "."
        glows = False
        if mark in "eg":
            c, glows = ("gold_eye", 1.2 if mark == "e" else 0.2), True
        elif mark == "p":
            c = ("ink", 0)
        elif mark == "n":
            c = ("gum", 2 + 0.8 * n[2])
        elif mark == "d":
            c = ("ink", 0.6)
        elif mark == "k":
            c = ("ink", 0.7)
        elif mark == "s":
            c = ("ink", 3)
        elif mark == "w":
            c = ("snow", 5)
        elif z < -5 and n[2] < -0.45 and a < 5 and y < -8:
            c = ("gum", 0.8)                                                                # the roof of its mouth
        elif y > -4 and striped(y * 0.8 + 0.5 * z, 0.05 * z, x, y, z, 4, 7):
            c = dark(x, y, z, n)
        else:
            c = white(x, y, z, n, 0.35 if y < -16 else 0)
        p.put((x, y, z), colour(*c), glows)
    set_eyes(p, KOHL, 2, 7, {"b": ("snow", 5, False), "s": ("snow", 5, False), "k": ("ink", 0, False), "i": ("gold_eye", 0.6, True),
        "h": ("gold_eye", 2, True), "p": ("ink", 0, False)}, front=True)
    for s in (1, -1):
        m = lambda x: s * x - (s < 0)
        ear = Flesh(1).ball((s * 8.2, -2.5, 12.6), (4.2, 2.4, 4.6), turn=s * 22)
        ear.paint(p, lambda x, y, z, n, d: None if z < 9 else ("gum", 1.6 + 0.12 * (z - 13)) if n[1] < -0.55 and math.hypot(abs(x) - 8.4, (z - 12.4) * 0.9) < 2.2
                  else ("snow", 4.6) if n[1] < 0.1 else ("snow", 4.4) if math.hypot(abs(x) - 8.6, z - 14) < 1.6 else ("ink", 1.2))
        for i in range(7):                                                                  # its fangs
            for x in (3, 4) if i < 5 else (3,):
                for y in (-22, -21) if i < 5 else (-22,):
                    p.put((m(x), y, -6 - i), colour("ivory", 3 - 0.3 * (y == -21) - 0.2 * (x == 4)))
        for i, (z, long) in enumerate(((-1, 9), (-3, 10), (-5, 8))):                        # whiskers
            for d in range(long):
                p.put((m(7 + d), -20 + 0.5 * d, z - (d * d) // 26 + (1 - i) * 0.12 * d), colour("snow", 5))
    ruff = []
    for i in range(9):                                                                      # a mane round its cheeks, in two rows
        a = math.radians(38 - 17 * i)
        for row in (0, 1):
            r = 9.5 + 1.0 * row
            ruff.append(((r * math.cos(a), -5 + 5 * row, -1 + r * 0.95 * math.sin(a)), (math.cos(a), 0.55 + 0.3 * row, math.sin(a) - 0.25), 7.5 - 0.35 * abs(i - 4) - row, 2.3))
    for i, (root, way, long, wide) in enumerate(ruff):
        for s in (1, -1):
            black = i % 4 == 2
            tuft(p, (s * root[0], root[1], root[2]), (s * way[0], way[1], way[2]), long, wide, lambda t: ("ink", 0.8 + t) if black and t > 0.25 else ("snow", 3.1 + 1.7 * t))
    return p


def white_jaw():
    p = Plant(MATURE, 4)
    chin = Flesh(2).ball((0, -9, -1.8), (4.6, 8.5, 2.6)).ball((0, -13.5, -2), (3.6, 4, 2.8)).ball((0, -2, -1.6), (6.4, 5, 3.4))
    chin.paint(p, lambda x, y, z, n, d: ("gum", 0.9 + 0.8 * (abs(x) < 2)) if n[2] > 0.55 and y > -16 else white(x, y, z, n, 0.3))
    for s in (-1, 1):
        for i in range(3):
            p.put((s * 2.5 - 0.5, -15, 1 + i), colour("ivory", 3))
        for y in (-12, -10, -8, -6):
            p.put((s * 4 - 0.5, y, 1), colour("ivory", 2))
    locks(p, [((1.5, -13, -3), (0, 0.4, -1), 4.5, 2.6), ((4, -7, -3), (0.3, 0.6, -1), 4.5, 2.8)])
    return p


# ============================================================================= ITS LEGS
ARM = Flesh(4).ball((0, 0, 1), (6.4, 8.6, 9.6)).bone((0, 0, -4), (0, 3, -17), 6.4, 5.2)


def paw(flesh, y, z):
    flesh.ball((0, y, z + 3.4), (5.6, 6.6, 3.8), melt=3)
    for x, ahead in ((1.7, 6), (4.6, 4.6)):
        flesh.both("ball", (x, y - ahead, z + 2.6), (1.75, 2.8, 2.6), melt=0.7)
    return flesh


def claws(p, y, z):
    for x, ahead in ((1.7, 6), (4.6, 4.6)):
        for s in (-1, 1):
            for i in range(3):
                p.put((s * x - 0.5, y - ahead - 2.6 - i * 0.7, z + 2 - i), colour("steel", 4 - 0.8 * i))
            p.put((s * x * 0.62 - 0.5 + 0.0, y - ahead - 1, z + 5), colour("snow", 2))


def leg(seed, high, low):
    """Stripes go round it, thinner towards the foot."""
    def of(x, y, z, n, d):
        down = (high - z) / (high - low)
        if down < 0.82 and striped(z * 1.15 + 0.25 * abs(y), 0.1 + 0.6 * down if abs(n[0]) > 0.35 else 0.6, x, z, y, seed, 7.5):
            return dark(x, y, z, n)
        return white(x, y, z, n, 0.15 - 0.4 * down * (n[1] > 0.4))
    return of


def white_arm():
    p = Plant(MATURE, 5)
    ARM.paint(p, leg(5, 10, -40))
    return p


def white_forearm():
    p = Plant(MATURE, 6)
    paw(Flesh(4).bone((0, 0, 0), (0, -0.5, -9), 5.3, 4.6).bone((0, -0.5, -9), (0, -1, -19), 4.6, 4.5), -3, -25).paint(p, leg(6, 25, -25))
    claws(p, -3, -25)
    tuft(p, (0, 4, -2), (0, 1, -0.7), 5, 2.2, lambda t: ("snow", 2.8 + 1.5 * t))
    return p


def white_thigh():
    p = Plant(MATURE, 7)
    Flesh(4).ball((0, 1, 0), (6.4, 9.6, 10.6)).bone((0, 0, -5), (0, -4, -15), 6.6, 5).paint(p, leg(7, 12, -40))
    return p


def white_shank():
    p = Plant(MATURE, 8)
    paw(Flesh(3).bone((0, 0, 0), (0, 6.5, -12), 5, 3.6).bone((0, 6.5, -12), (0, 3.5, -21), 3.7, 3.9), 0.5, -27).paint(p, leg(8, 20, -25))
    claws(p, 0.5, -27)
    tuft(p, (0, 8, -11), (0, 1, 0.3), 4, 2, lambda t: ("snow", 2.8 + 1.5 * t))
    return p


def white_tail():
    p = Plant(MATURE, 9)
    Flesh(1).bone((0, 0, 0), (0, 8, 0), 3, 3).paint(p, lambda x, y, z, n, d: None if y < -1 or y > 9 else dark(x, y, z, n) if 3.4 < y - 0.3 * n[2] < 6.4 else white(x, y, z, n))
    return p


def white_tuft():
    p = Plant(MATURE, 10)
    Flesh(2).bone((0, 0, 0), (0, 6, 0), 3, 3.6).bone((0, 6, 0), (0, 13, 0), 3.6, 1).paint(p, lambda x, y, z, n, d: dark(x, y, z, n) if y > 5 + n[2] else white(x, y, z, n))
    return p


# ============================================================================= ITS ARMOUR
def plates(every, first, last, trims):
    """Plates that overlap like tiles, each with a bright edge. trims(x, y, z) is under 0 out of the armour, small on its border."""
    def grown(q, g):
        t = ((q[..., 1] - first) / every) % 1
        return 1.0 + 1.5 * t

    def of(x, y, z, n, d):
        inside = min(trims(x, y, z), y - first, last - y)
        if inside < 0 or d < 0.0:
            return None
        t = ((y - first) / every) % 1
        if inside < 1.5:
            return "gilt", 2.1 + 1.2 * n[2]
        if t > 0.84:
            return "night_steel", 4.6 + 1.2 * n[2]                                          # the light on its edge
        return "night_steel", 1.4 + 1.5 * n[2] + 1.3 * t + 0.25 * blotch(x, y, z, 4)
    return grown, of


def ridge(p, spots):
    """Fins of steel along its spine, bent backwards: (y, z, height)."""
    for y0, z0, tall in spots:
        for h in range(int(tall * 2)):
            f = h / (tall * 2)
            for d in range(int(5.5 * (1 - f)) + 1):
                for x in (-1, 0):
                    p.put((x, y0 + d + 5 * f * f, z0 + tall * f), colour("gilt", 2.6) if h < 2 else colour("night_steel", 5.6 if d == 0 or f > 0.8 else 2.6 + 2 * f))


def white_mail_chest():
    p = Plant(MATURE, 11)
    grown, of = plates(6.5, -27, 1, lambda x, y, z: z + 1.5 - 0.10 * (y + 13) - 0.05 * abs(x))
    CHEST.paint(p, of, grown, 2.2)
    ridge(p, ((-22, 16.5, 5.5), (-14, 14.5, 6), (-6, 12, 5)))
    return p


def white_mail_rump():
    p = Plant(MATURE, 12)
    grown, of = plates(6.5, 1, 27, lambda x, y, z: z - 1.5 + 0.16 * (y - 14) - 0.05 * abs(x))
    RUMP.paint(p, of, grown, 2.2)
    ridge(p, ((3, 11.5, 4.5), (11, 12, 4), (19, 11.5, 3.2)))
    return p


def white_mask():
    """A plate on its brow that comes to a point between its eyes, and two pairs of blades swept back beside its ears."""
    p = Plant(MATURE, 13)

    def of(x, y, z, n, d):
        a = abs(x)
        inside = min(z - 6.4 - 0.62 * a, 9.2 - a, -1.5 - y) if a > 1.6 else min(z - 4.6 - 0.62 * a, -1.5 - y)
        if inside < 0 or d < 0 or n[2] < -0.2:
            return None
        if a < 1.6 and 7 < z < 10.5 and n[1] < 0:
            return "gold_eye", 0.6 + 0.6 * (z > 8.5), True
        if inside < 1.3:
            return "gilt", 2.2 + 1.2 * n[2]
        return "night_steel", 2 + 1.8 * n[2] + 1.6 * (abs(a - 4.5) < 0.6)
    SKULL.paint(p, of, 1.5, 2.2)
    for s in (1, -1):
        for a, b, c, wide in (((4, -9, 12), (6, 4, 22), (9, 17, 22), 3.2), ((10.5, -6, 7), (16, 4, 11), (17, 15, 9), 2.6)):
            for i in range(60):
                t = i / 59
                q = [(1 - t) ** 2 * u + 2 * t * (1 - t) * v + t * t * w for u, v, w in zip(a, b, c)]
                w = wide * (1 - t) ** 0.55 + 0.3
                for dx in range(-1, 2):
                    for dz in range(-3, 4):
                        if abs(dx) * 2 + abs(dz) <= w:
                            p.put((s * q[0] + dx - 0.5, q[1], q[2] + dz), colour("gilt", 2.6) if t < 0.12 else colour("night_steel", 2.2 + 3.6 * t + 1.2 * (dz > 0)))
    return p


def white_guard():
    """Three plates on its shoulder, one over the other; that of the side of +x."""
    p = Plant(MATURE, 14)
    for k in range(3):
        low, high = 4.5 - 6.4 * k, 14 - 6.4 * k

        def of(x, y, z, n, d, low=low, high=high):
            curve = 0.045 * (y - 1) ** 2
            inside = min(z - low - curve, high - z, 8.6 - abs(y - 0.5))
            if x < 1 or inside < 0:
                return None
            if inside < 1.4 and z < high - 1.4:
                return "gilt", 2 + 1.3 * n[2] + 0.5 * n[0]
            return "night_steel", 1.6 + 1.6 * n[2] + 1.1 * n[0] + 0.12 * (low + 6 - z)
        ARM.paint(p, of, lambda q, g, low=low, k=k: 5.0 - 0.7 * k - 0.18 * (q[..., 2] - low), 1.6)
    return p


def white_blade():
    """A sword as tall as a house, planted in the ground at the origin; its silk hangs."""
    p = Plant(MATURE, 15)
    for z in range(-6, 40):
        wide = 3.6 if z > 0 else 3.6 + 0.4 * z
        for x in range(-4, 4):
            if abs(x + 0.5) <= wide:
                thick = 1 if abs(x + 0.5) > 2.2 else 2
                for y in range(-thick, thick):
                    middle = abs(x + 0.5) < 1
                    p.put((x, y, z), colour("gold_eye", 1 + (z % 9 == 4)) if middle and 6 < z < 34 and z % 9 in (2, 3, 4, 5, 6) else colour("steel", 4.6 if abs(x + 0.5) > 2.6 else 2.4 + 0.5 * (x < 0) + 0.3 * blotch(x, y, z, 2)),
                          middle and 6 < z < 34 and z % 9 in (2, 3, 4, 5, 6))
    for x in range(-8, 8):                                                                  # the guard, like two wings
        for y in range(-2, 2):
            for z in range(40, 43):
                p.put((x, y, z + abs(x + 0.5) * 0.35), colour("gilt", 1.4 + 0.6 * (z - 40)))
    for z in range(43, 54):
        for x in range(-1, 1):
            for y in range(-1, 1):
                p.put((x, y, z), colour("silk", 1 + (z % 3 == 0) * 1.4))
    for a in range(24):                                                                     # a ring at its end
        t = 2 * math.pi * a / 24
        for y in (-1, 0):
            p.put((3 * math.cos(t) - 0.5, y, 57 + 3 * math.sin(t)), colour("gilt", 3 + math.sin(t)))
    for s in (0, 1):
        for i in range(20):
            for w in (0, 1):
                p.put((3 + 0.12 * i + w + s, 0.6 * math.sin(i * 0.5 + s), 55 - i), colour("silk", 1.2 + 0.09 * i + s * 0.5))
    return p


PARTS = {f.__name__: f for f in (white_chest, white_rump, white_head, white_jaw, white_arm, white_forearm, white_thigh, white_shank, white_tail, white_tuft,
                                 white_mail_chest, white_mail_rump, white_mask, white_guard, white_blade)}


def whole(armoured):
    """As TigerPainter puts it together when it stands."""
    parts = [(white_chest(), at()), (white_rump(), at()), (white_head(), at(0, -34, 13)), (white_jaw(), at(0, -39, 6))]
    for m in (False, True):
        s = -1 if m else 1
        parts += [(white_arm(), at(7 * s, -18, -4, m)), (white_forearm(), at(7 * s, -15, -21, m)), (white_thigh(), at(6 * s, 20, -4, m)), (white_shank(), at(6 * s, 16, -19, m))]
        if armoured:
            parts += [(white_guard(), at(7 * s, -18, -4, m))]
    parts += [(white_tail(), at(0, 29 + 8 * i, 5 - i)) for i in range(4)] + [(white_tuft(), at(0, 61, 1))]
    if armoured:
        parts += [(white_mail_chest(), at()), (white_mail_rump(), at()), (white_mask(), at(0, -34, 13))]
    return merged(*parts)


def look(path):
    sheet = Image.new("RGBA", (1900, 1500), (112, 128, 96, 255))
    sheet.alpha_composite(picture_of(whole(True), 8, 25, (125, 100), (52, 56)), (0, 0))
    sheet.alpha_composite(picture_of(whole(False), 8, 25, (112, 100), (46, 56)), (1000, 0))
    bare = merged((white_head(), at()), (white_jaw(), at(0, -5, -7)))
    sheet.alpha_composite(picture_of(bare, 11, -30, (56, 60), (28, 34)), (0, 840))
    sheet.alpha_composite(picture_of(merged((bare, at()), (white_mask(), at())), 11, -30, (56, 60), (28, 34)), (620, 840))
    sheet.alpha_composite(picture_of(merged((bare, at()), (white_mask(), at())), 11, 20, (56, 60), (28, 34)), (1240, 840))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
