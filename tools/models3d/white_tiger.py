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
    "fur": ("#4a5268", "#707b93", "#98a3b7", "#c0c9d6", "#e0e5ec", "#f4f6f9", "#ffffff"),
    "ink": ("#10131f", "#1c2133", "#2c3349", "#444d68"),
    "steel": ("#2b3040", "#4b5468", "#7a869c", "#aab7c9", "#d6e0ea", "#f8fcff"),
    "night_steel": ("#151b2b", "#222c43", "#33425f", "#4c6184", "#7390b2", "#a9c5dc", "#e4f3fb"),
    "gilt": ("#6e430c", "#a96f14", "#dc9f2a", "#f8cf62", "#fff0b4"),
    "gold_eye": ("#ff4a08", "#ffa01e", "#fff0a8"),
    "gum": ("#4a1826", "#8a3648", "#cf7580", "#eba9a6"),
    "ivory": ("#a89c80", "#d8ceb0", "#f4eeda", "#ffffff"),
    "silk": ("#6b1220", "#a31d2b", "#d8393a", "#f27058"),
})


# ============================================================================= ITS COAT
def white(x, y, z, n, soft=0.0):
    """White fur, cold in the shade and under its belly."""
    return "fur", 3.6 + 1.3 * n[2] - 0.3 * abs(n[0]) + 0.02 * max(-14, min(12, z)) + 0.25 * blotch(x, y, z, 6) + soft


def striped(along, high, x, y, z, seed, every=8.0):
    """Whether a stripe goes there: they start on its back, get thinner down its side and end in points; one in two is short."""
    bent = along / every + 0.16 * blotch(x * 0.3, y * 0.4, z * 0.4, 6, seed) + 0.10 * high
    f = bent % 1
    end = -0.75 if math.floor(bent) % 2 else 0.05
    wide = 0.21 * min(1.0, max(0.0, high - end) * 1.3) ** 0.7
    return abs(f - 0.5) < wide


def dark(x, y, z, n):
    return "ink", 1.2 + 1.0 * n[2] + 0.4 * blotch(x, y, z, 3)


def coat(seed, middle=0.0, half=12.0):
    def of(x, y, z, n, d):
        high = (z - middle) / half
        return dark(x, y, z, n) if striped(y, high, x, y, z, seed) and n[2] > -0.75 else white(x, y, z, n)
    return of


def locks(p, spots, soft=0.0):
    """Tufts that break its outline: (root, way, length, width)."""
    for root, way, long, wide in spots:
        for s in (1, -1):
            tuft(p, (s * root[0], root[1], root[2]), (s * way[0], way[1], way[2]), long, wide, lambda t: ("fur", 3.0 + 2.6 * t + soft))


# A tiger is long and deep, its back almost level, its neck as thick as its head, which it carries no higher than its shoulders
CHEST = (Flesh(5).ball((0, -13, 0.5), (9.8, 16, 14)).ball((0, 2, 1), (8.8, 14, 11)).both("ball", (6, -17, 1), (6, 10, 13)).both("ball", (3, -15, 11), (3.4, 8, 4.4))
         .bone((0, -20, 3), (0, -35, 8), 10.6, 7.6).ball((0, -27, -3), (7, 8, 8)))
RUMP = (Flesh(5).ball((0, 2, 1), (8.8, 14, 11)).ball((0, 13, 2.4), (8.2, 13, 9.4)).both("ball", (4.8, 21, 1), (5.6, 10, 11)).ball((0, 28, 4), (4, 6, 5)))


def white_chest():
    p = Plant(MATURE, 1)
    CHEST.paint(p, coat(1))
    locks(p, [((a, -30 + 0.4 * a, -3), (0.1 * a, -0.1, -1), 7 - 0.5 * a, 2.6) for a in (1, 4)] + [((a, -23, -9), (0.1 * a, 0.2, -1), 5 - 0.4 * a, 2.4) for a in (1.5, 4.5)], 1.2)
    return p


def white_rump():
    p = Plant(MATURE, 2)
    RUMP.paint(p, coat(2))
    return p


# ============================================================================= ITS HEAD
SKULL = (Flesh(3).ball((0, 4, 0), (9.4, 9, 9.6)).ball((0, -4, 3.4), (10, 9.6, 8.2)).both("ball", (7.4, -5, -3), (4.8, 6.6, 6)).both("ball", (5, -11.6, 6.6), (4.4, 3.6, 2.2))
         .bone((0, -10, 4.4), (0, -20, 1), 4.6, 3.6).both("ball", (3.2, -19, -2.2), (4.4, 5.4, 4), melt=1.8).ball((0, -23, 1), (2.6, 2, 1.6), melt=1.4))

# What is painted on its face, seen from the front: half of it, from its middle outwards, from the top of its brow down
FACE = {
    12: "wwww........",
    11: "w...kkkk....",
    10: "www...kkkk..",
    9: "w....kk..kkk",
    8: "wwww........",
    1: "nnn.........",
    0: "nn.........k",
    -1: "d........kkk",
    -2: "d..s........",
    -3: "d....s...kkk",
    -4: "d..s....kk..",
    -5: "dd...s......",
    -6: ".kkk......kk",
}

# Its eyes, see flesh.py: lined with black down to its nose
KOHL = (
    "..bbbbb",
    "bbbbbbb",
    "bkkkiik",
    "kkihhkk",
    "kkkkkk.",
    "kkk....",
    "kk.....",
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
        mark = row[a] if a < len(row) and y - first[x, z] < (1 if row[a] == "w" else 3) and n[1] < 0.3 and y < 1 else "."
        glows = False
        if mark == "w":                                                                   # the sign of a king, that all tigers bear there
            c, glows = ("gold_eye", 1.2), True
        elif mark == "s":
            c = ("ink", 3)
        elif mark == "n":
            c = ("gum", 1 + 0.8 * n[2])
        elif mark == "d":
            c = ("ink", 0.6)
        elif mark == "k":
            c = ("ink", 0.7)
        elif z < -5 and n[2] < -0.45 and a < 5 and y < -8:
            c = ("gum", 0.8)                                                                # the roof of its mouth
        elif y > -4 and striped(y * 0.8 + 0.5 * z, 0.05 * z, x, y, z, 4, 7):
            c = dark(x, y, z, n)
        else:
            c = white(x, y, z, n, 1.0 if y < -13 else 0.5)
        p.put((x, y, z), colour(*c), glows)
    set_eyes(p, KOHL, 2, 7, {"b": ("fur", 5, False), "k": ("ink", 0, False), "i": ("gold_eye", 0.6, True),
        "h": ("gold_eye", 2, True)}, front=True)
    for s in (1, -1):
        m = lambda x: s * x - (s < 0)
        ear = Flesh(1).ball((s * 7.8, 0, 11.6), (3.9, 2.4, 4.4), turn=s * 24)
        ear.paint(p, lambda x, y, z, n, d: None if z < 8 else ("gum", 0.8 + 0.12 * (z - 12)) if n[1] < -0.55 and math.hypot(abs(x) - 8, (z - 11.6) * 0.9) < 2.2
                  else ("fur", 5) if n[1] < 0.1 or math.hypot(abs(x) - 8, z - 13) < 1.5 else ("ink", 1))
        for i in range(12):                                                                 # its fangs
            for dx in (0, 1) if i < 8 else (0,):
                for dy in (0, 1, 2) if i < 5 else (0, 1) if i < 10 else (0,):
                    p.put((m(3 + dx), -23 + dy + i // 6, -4 - i), colour("ivory", 3.2 - 0.4 * dy - 0.4 * dx))
        for i, (z, long) in enumerate(((-1, 9), (-3, 10), (-5, 8))):                        # whiskers
            for d in range(long):
                p.put((m(7 + d), -18 + 0.6 * d, z - (d * d) // 26 + (1 - i) * 0.12 * d), colour("fur", 6))
    for row in range(2):                                                                    # its ruff: points of white fur that go back and down from its cheeks
        for i in range(8):
            a = math.radians(24 - 17 * i)
            r = 8.6 + 0.8 * row
            for s in (1, -1):
                tuft(p, (s * r * math.cos(a), -3 + 5 * row, -1 + r * math.sin(a)), (s * 0.75 * math.cos(a), 0.9, 0.8 * math.sin(a) - 0.25), 9.5 + 2 * row - 0.5 * abs(i - 3), 2.6,
                     lambda t, row=row: ("fur", 2.6 + 0.8 * row + 3.4 * t))
    return p


def white_jaw():
    p = Plant(MATURE, 4)
    chin = Flesh(2).ball((0, -9, -1.8), (4.6, 8.5, 2.6)).ball((0, -13.5, -2), (3.6, 4, 2.8)).ball((0, -2, -1.6), (6.4, 5, 3.4))
    chin.paint(p, lambda x, y, z, n, d: ("gum", 0.9 + 0.8 * (abs(x) < 2)) if n[2] > 0.55 and y > -16 else white(x, y, z, n, 0.3))
    for s in (-1, 1):
        for i in range(5):                                                                  # two great teeth, then small ones
            p.put((s * 2.4 - 0.5, -14.6 + 0.1 * i, i), colour("ivory", 2.4 + 0.2 * i))
        for y in (-11, -9, -7):
            for h in range(2):
                p.put((s * 4 - 0.5, y, 1 + h), colour("ivory", 1.8 + 0.4 * h))
    locks(p, [((1.5, -12, -3), (0, 0.6, -1), 4.5, 2.6), ((4, -6, -3), (0.3, 0.9, -1), 6, 2.8)], 1.4)
    return p


# ============================================================================= ITS LEGS
ARM = Flesh(4).ball((0, 0, 1), (5.4, 8.6, 9.4)).bone((0, 0, -4), (0, 2.4, -14), 5.8, 4.8)


def paw(flesh, y, z):
    flesh.ball((0, y, z + 3.4), (5.6, 6.6, 3.8), melt=3)
    for x, ahead in ((1.7, 6), (4.6, 4.6)):
        flesh.both("ball", (x, y - ahead, z + 2.6), (1.75, 2.8, 2.6), melt=0.7)
    return flesh


def claws(p, y, z):
    for x, ahead in ((1.7, 6), (4.6, 4.6)):
        for s in (-1, 1):
            for i in range(5):                                                              # hooks of steel
                for d in (0, 1) if i < 3 else (0,):
                    p.put((s * x - 0.5, y - ahead - 1.6 - 0.9 * i, z + 4.6 - d - 0.085 * i * i), colour("ink", 1 + 0.2 * i) if i < 1 else colour("steel", 2 + 0.6 * i))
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
    paw(Flesh(4).bone((0, 0, 0), (0, -0.4, -7), 5, 4.4).bone((0, -0.4, -7), (0, -1, -15), 4.3, 4.3), -3, -20).paint(p, leg(6, 22, -20))
    claws(p, -3, -20)
    tuft(p, (0, 4, -2), (0, 1, -0.7), 5, 2.2, lambda t: ("fur", 3 + 2 * t))
    return p


def white_thigh():
    p = Plant(MATURE, 7)
    Flesh(4).ball((0, 1, 0.5), (5.8, 9.8, 10.4)).bone((0, 0, -4), (0, -4, -12), 6, 4.8).paint(p, leg(7, 12, -40))
    return p


def white_shank():
    p = Plant(MATURE, 8)
    paw(Flesh(3).bone((0, 0, 0), (0, 6.5, -9.5), 4.8, 3.3).bone((0, 6.5, -9.5), (0, 3.5, -17), 3.4, 3.7), 0.5, -22).paint(p, leg(8, 16, -22))
    claws(p, 0.5, -22)
    tuft(p, (0, 8, -9), (0, 1, 0.3), 3.5, 2, lambda t: ("fur", 3 + 2 * t))
    return p


def white_tail():
    p = Plant(MATURE, 9)
    Flesh(1).bone((0, 0, 0), (0, 8, 0), 2.5, 2.5).paint(p, lambda x, y, z, n, d: None if y < -1 or y > 9 else dark(x, y, z, n) if 4 < y - 0.3 * n[2] < 6 else white(x, y, z, n))
    return p


def white_tuft():
    """The black end of its tail."""
    p = Plant(MATURE, 10)
    Flesh(2).bone((0, 0, 0), (0, 7, 0), 2.5, 3).bone((0, 7, 0), (0, 13, 0), 3, 0.8).paint(p, lambda x, y, z, n, d: dark(x, y, z, n) if y > 4 + n[2] else white(x, y, z, n))
    return p


# ============================================================================= ITS ARMOUR
def plates(every, first, last, trims):
    """Plates that overlap like tiles, each with a bright edge. trims(x, y, z) is under 0 out of the armour, small on its border."""
    def grown(q, g):
        t = ((q[..., 1] - first) / every) % 1
        return 0.7 + 0.8 * t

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


def white_mail_chest():
    p = Plant(MATURE, 11)
    grown, of = plates(6.5, -27, 1, lambda x, y, z: z - 8 - 0.05 * abs(x))
    CHEST.paint(p, of, lambda q, g: grown(q, g) - 9 * (q[..., 1] < -22), 2.2)
    return p


def white_mail_rump():
    p = Plant(MATURE, 12)
    grown, of = plates(6.5, 1, 27, lambda x, y, z: z - 8 - 0.05 * abs(x))
    RUMP.paint(p, of, grown, 2.2)
    return p


def white_mask():
    """Plates on its nape, from its ears back."""
    p = Plant(MATURE, 13)
    grown, of = plates(5.5, 2.5, 13, lambda x, y, z: z - 5 - 0.1 * abs(x))
    SKULL.paint(p, of, lambda q, g: 0.6 + 0.6 * grown(q, g), 2.2)
    return p


def white_guard():
    """Three plates on its shoulder, one over the other; that of the side of +x."""
    p = Plant(MATURE, 14)
    for k in range(2):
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
    parts = [(white_chest(), at()), (white_rump(), at()), (white_head(), at(0, -38, 9)), (white_jaw(), at(0, -43, 2))]
    for m in (False, True):
        s = -1 if m else 1
        parts += [(white_arm(), at(7 * s, -18, -4, m)), (white_forearm(), at(7 * s, -16, -18, m)), (white_thigh(), at(6 * s, 20, -4, m)), (white_shank(), at(6 * s, 16, -16, m))]
        if armoured:
            parts += [(white_guard(), at(7 * s, -18, -4, m))]
    parts += [(white_tail(), at(0, 29 + 8 * i, 5 - i)) for i in range(4)] + [(white_tuft(), at(0, 61, 1))]
    if armoured:
        parts += [(white_mail_chest(), at()), (white_mail_rump(), at()), (white_mask(), at(0, -38, 9))]
    return merged(*parts)


def look(path):
    sheet = Image.new("RGBA", (1900, 1560), (112, 128, 96, 255))
    sheet.alpha_composite(picture_of(whole(True), 7, 60, (134, 84), (62, 46)), (0, 0))
    sheet.alpha_composite(picture_of(whole(False), 7, 25, (134, 84), (62, 46)), (950, 0))
    bare = merged((white_head(), at()), (white_jaw(), at(0, -5, -7)))
    for i, turn in enumerate((-30, 15, 60)):
        sheet.alpha_composite(picture_of(bare, 12, turn, (52, 46), (26, 24)), (i * 630, 960))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
