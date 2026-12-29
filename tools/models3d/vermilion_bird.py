"""
The Vermilion Bird of summer, in Minecraft's own pixels: one mesh for each part, put together and moved by BirdPainter.

    python tools/models3d/vermilion_bird.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. A wing is the one on the side of +x; the other is its mirror. Its
feathers are red at the root, then gold, and burn at the tip.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from spirit_beasts import limb, mass
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour

PALETTES.update({
    "vermilion": ("#4a0710", "#7a0f14", "#ab1c18", "#d6341d", "#f05a28", "#ff8a45"),
    "plume": ("#8c1414", "#c8301a", "#f0621e", "#ff9a2a", "#ffcb4e", "#fff0a0", "#fffbe4"),
    "breast": ("#b8480f", "#e2781a", "#f8a72e", "#ffd163", "#ffeeb0"),
    "beak": ("#6e430c", "#a96f14", "#e0a427", "#ffd76a", "#fff3c0"),
    "ember_eye": ("#fff0a0", "#ffffff"),
    "coal": ("#1a0a0c", "#2f1214", "#4b1c1a", "#6b2a20"),
    "heat": ("#c8300c", "#ff6a14", "#ffb02e", "#ffe88a"),
})


def down(x, y, z, up, seed):
    """Small feathers in staggered rows; the breast is gold."""
    row = math.floor(y / 3)
    edge = 0.8 * (y % 3 == 2) - 0.8 * (y % 3 == 0) - 0.6 * ((x + 2 * (row % 2)) % 4 == 0)
    if up < -0.25:
        return colour("breast", 2 - 0.8 * up + edge + 0.4 * blotch(x, y, z, 2, seed)), False
    return colour("vermilion", 2.6 + 1.3 * up + edge + 0.5 * blotch(x, y, z, 2.5, seed)), False


def feather(p, root, way, length, wide, tone=0.0, thick=1, glow=0.62, seed=0):
    """A flat feather from root along way (in the plane of x and y), red then gold, burning at its tip."""
    n = math.hypot(*way)
    ux, uy = way[0] / n, way[1] / n
    for i in range(int(length * 2)):
        t = i / (length * 2 - 1)
        half = wide * (0.7 + 0.3 * math.sin(math.pi * t)) * (1 if t < 0.8 else math.sqrt(max(0, 1 - ((t - 0.8) / 0.2) ** 2)))
        for s in range(-math.ceil(half * 2), math.ceil(half * 2) + 1):
            side = s / 2
            if abs(side) > half:
                continue
            q = (root[0] + ux * length * t - uy * side, root[1] + uy * length * t + ux * side)
            shade = tone + 5 * t ** 1.15 + (0.8 if abs(side) < 0.5 else -0.7 if abs(side) > half - 0.6 else 0) + 0.35 * blotch(q[0], q[1], 0, 2, seed)
            for k in range(thick):
                p.put((*q, root[2] + k - 1.6 * t * t), colour("plume", shade), t > glow)


def lick(p, a, b, bend, wide, seed=0):
    """A tongue of its crest."""
    for t, q in p.curve(a, b, bend, 30):
        half = wide * math.sin(math.pi * min(1, 0.2 + 0.8 * t)) ** 0.8
        for s in range(-math.ceil(half), math.ceil(half) + 1):
            if abs(s) <= half + 0.3:
                p.put((q[0], q[1], q[2] + s), colour("plume", 0.8 + 5 * t + 0.6 * (s == 0) + 0.3 * blotch(*q, 2, seed)), t > 0.3)


def vermilion_body():
    p = Plant(MATURE, 1)
    mass(p, [(-15, 4.5, 3, 4.5), (-10, 7.4, 1, 8), (-3, 8.6, 0, 9), (6, 7.6, 0.6, 7.6), (13, 5.4, 1.6, 5.2), (19, 3.4, 2.4, 3)], down, 1, 2.2)
    for i in range(5):                                                                      # feathers over its shoulders
        for s in (-1, 1):
            feather(p, (s * (2 + i), -9 + 2 * i, 9 - i * 0.6), (s * 0.35, 1), 15, 2, 0.2, 1, 0.85, i)
    return p


def vermilion_neck():
    p = Plant(MATURE, 2)
    mass(p, [(-5, 4, 0, 4), (5, 4.4, 0, 4.4)], down, 2, 2.2)
    return p


def vermilion_head():
    p = Plant(MATURE, 3)
    mass(p, [(-10, 3, 0.4, 3), (-6, 4.6, 1, 4.6), (0, 4.8, 0.6, 4.8), (5, 4, 0, 4)], down, 3, 2.2)
    for i in range(11):                                                                     # a hooked beak
        t = i / 10
        half, tall = 2.6 * (1 - t) + 0.5, 3.4 * (1 - 0.7 * t)
        for x in range(-math.ceil(half), math.ceil(half)):
            for z in range(math.ceil(tall)):
                if abs(x + 0.5) <= half:
                    p.put((x, -10 - i, 0 + z - 3.4 * t * t), colour("beak", 1.2 + z * 0.9 + 0.6 * t))
    for i in range(6):
        for x in (-1, 0):
            p.put((x, -10 - i, -2), colour("beak", 0.6))
    for s in (-1, 1):
        # a burning eye under a dark brow that runs back into a point
        for y, z, tone in ((-9, 2, -1), (-8, 2, -1), (-8, 3, 0), (-7, 3, 1), (-6, 3, 0), (-7, 2, 0), (-9, 3, -2), (-8, 4, -2), (-7, 4, -2), (-6, 4, -2), (-5, 4, -2), (-5, 3, -2),
                           (-4, 5, -2), (-3, 5, -2), (-2, 6, -2)):
            q = s * 5 - (s < 0)
            c = colour("coal", 0.4) if tone == -2 else colour("beak", 3) if tone == -1 else colour("ember_eye", tone)
            p.put((q if y > -7 else q - s, y, z), c, tone >= 0)
        for i in range(3):
            lick(p, (s * 3, -2 + 2 * i, 4), (s * (6 + 2 * i), 15 + 2 * i, 11 - 3 * i), (s * 2, 0, 3), 1.6, i)
    for i in range(5):                                                                      # its crest
        lick(p, (-0.5, -6 + 2.4 * i, 5), (-0.5, 6 + 5 * i, 21 - 2.4 * i), (0, -4, 3), 2, i + 9)
    return p


def vermilion_wing():
    """From the shoulder to the wrist, 40 long."""
    p = Plant(MATURE, 4)
    for x in range(0, 40, 4):
        feather(p, (x + 2, 2, 0), (0.10 + 0.004 * x, 1), 30 + 5 * math.sin(x * 0.08), 2.5, 0.3 * (x // 4 % 2), 1, 0.72, x)
    for x in range(1, 40, 4):
        feather(p, (x + 1, 0, 1), (0.10, 1), 17, 2.4, -0.3, 1, 0.95, x + 50)
    for x in range(0, 41):                                                                  # the arm
        for y in range(-4, 3):
            for z in range(-2, 4):
                if ((y + 1) / 3.4) ** 2 + ((z - 0.5) / (3 - 0.025 * x)) ** 2 <= 1:
                    p.put((x, y, z), colour("vermilion", 2.6 + 0.6 * (z - 0.5) + (0.8 if (x + y) % 3 == 0 else 0)))
    return p


def vermilion_pinion():
    """From the wrist to the tip: long feathers that open like a hand."""
    p = Plant(MATURE, 5)
    for i in range(9):
        t = i / 8
        angle = math.radians(80 - 72 * t)
        feather(p, (3 + 11 * t, 1 - 2 * t, 0.2 * i), (math.cos(angle), math.sin(angle)), 35 + 15 * math.sin(math.pi * (0.25 + 0.6 * t)), 2.7, 0.3 * (i % 2), 1, 0.5, i)
    for i in range(7):
        t = i / 6
        angle = math.radians(82 - 68 * t)
        feather(p, (1 + 11 * t, -1, 2), (math.cos(angle), math.sin(angle)), 18, 2.3, -0.2, 1, 0.9, i + 40)
    for x in range(-1, 15):
        for y in range(-4, 2):
            for z in range(-1, 3):
                if ((y + 1) / 3) ** 2 + ((z - 0.8) / (2.3 - 0.08 * x)) ** 2 <= 1:
                    p.put((x, y, z), colour("vermilion", 2.8 + 0.6 * z))
    return p


def vermilion_fan():
    """The short feathers at the root of its tail."""
    p = Plant(MATURE, 6)
    for i in range(9):
        a = math.radians(90 + (i - 4) * 13)
        feather(p, (0.7 * (i - 4), 0, 0.3 * abs(i - 4)), (math.cos(a), math.sin(a)), 26 - abs(i - 4), 2.4, 0, 1, 0.7, i)
    return p


def vermilion_plume():
    """A link of the long feathers of its tail, 12 long."""
    p = Plant(MATURE, 7)
    for y in range(12):
        for x in range(-3, 3):
            wide = 1.4 + 1.2 * ((y % 6) / 5)
            if abs(x + 0.5) <= wide:
                p.put((x, y, 0), colour("plume", 4.6 if abs(x + 0.5) < 1 else 2.4 + 0.3 * (y % 6)), abs(x + 0.5) < 1)
    return p


def vermilion_eye():
    """The end of such a feather: an eye of fire, as those of a peacock."""
    p = Plant(MATURE, 8)
    for x in range(-8, 8):
        for y in range(0, 24):
            u, v = (x + 0.5) / 7.5, (y - 10) / (10 if y < 10 else 13)
            r = math.hypot(u, v)
            if r <= 1:
                inner = math.hypot((x + 0.5) / 3.6, (y - 9) / 4.2)
                c = colour("coal", 1) if 0.62 < inner <= 1 else colour("heat", 3) if inner <= 0.62 else colour("plume", 5.6 - 3.4 * r + 0.5 * blotch(x, y, 0, 1.6))
                p.put((x, y, 0), c, inner <= 0.62 or r > 0.7 or r > 0.45 and (x + y) % 3 == 0)
    return p


def vermilion_leg():
    """Folded back under it, its talons closed."""
    p = Plant(MATURE, 9)
    limb(p, [(3, 2.6, 0, 4), (-4, 2.2, 2, 3), (-7, 1.5, 3, 1.8)], down, 9)
    for i in range(12):
        for x in (-1, 0):
            for d in (0, 1):
                p.put((x, 3 - i * 0.5 + d, -7 - i), colour("beak", 1.4 + (i % 3 == 0)))
    for x in (-4, -1, 2):
        for i in range(7):
            for d in (0, 1):
                p.put((x + (0.3 * i if x > 0 else -0.3 * i if x < -1 else 0) + d, -3 - i, -19 - (i * i) // 9), colour("coal", 1.6) if i > 4 else colour("beak", 2 + (i % 2)))
    for i in range(4):
        p.put((-0.5, 0 + i, -19 - i // 2), colour("coal", 1.4) if i > 2 else colour("beak", 1.6))
    return p


def vermilion_quill():
    """A feather it throws, point down along -y."""
    p = Plant(MATURE, 10)
    for k in range(2):
        for y in range(-14, 16):
            t = (y + 14) / 29
            wide = 3.4 * math.sin(math.pi * min(1, 0.06 + 0.94 * t)) ** 0.8
            for s in range(-4, 4):
                if abs(s + 0.5) <= wide:
                    p.put((s, y, 0) if k == 0 else (0, y, s), colour("plume", 6 - 4.4 * t + (0.8 if s in (-1, 0) else 0)), True)
    return p


def vermilion_egg():
    """An egg of black stone; what is inside shows through its cracks. Its foot is on the ground."""
    p = Plant(MATURE, 11)
    for x in range(-14, 14):
        for y in range(-14, 14):
            for z in range(0, 34):
                v = (z - 14) / (14 if z < 14 else 20)
                r = math.sqrt(((x + 0.5) / 13) ** 2 + ((y + 0.5) / 13) ** 2 + v * v)
                if 0.86 < r <= 1:
                    crack = abs(blotch(x, y, z, 5, 3)) + 0.35 * abs(blotch(x, y, z, 2, 5))
                    if crack < 0.16:
                        p.put((x, y, z), colour("heat", 3 - 12 * crack), True)
                    else:
                        p.put((x, y, z), colour("coal", 1.6 + 1.2 * v + 0.9 * blotch(x, y, z, 2) - (0.8 if crack < 0.24 else 0)))
    for i in range(10):                                                                     # its nest of embers
        a = 2 * math.pi * i / 10
        lick(p, (11 * math.cos(a), 11 * math.sin(a), 0), (18 * math.cos(a), 18 * math.sin(a), 9 + 3 * (i % 2)), (2 * math.cos(a), 2 * math.sin(a), -3), 2.4, i)
    return p


PARTS = {f.__name__: f for f in (vermilion_body, vermilion_neck, vermilion_head, vermilion_wing, vermilion_pinion, vermilion_fan, vermilion_plume, vermilion_eye,
                                 vermilion_leg, vermilion_quill, vermilion_egg)}


def look(path):
    whole = [(vermilion_body(), at()), (vermilion_neck(), at(0, -17, 6)), (vermilion_head(), at(0, -26, 10)), (vermilion_fan(), at(0, 17, 3))]
    for m in (False, True):
        s = -1 if m else 1
        whole += [(vermilion_wing(), at(6 * s, -4, 5, m)), (vermilion_pinion(), at(46 * s, -4, 5, m)), (vermilion_leg(), at(4 * s, 5, -6, m))]
    for x in (-8, 0, 8):
        whole += [(vermilion_plume(), at(x, 36 + 12 * i, 2)) for i in range(3)] + [(vermilion_eye(), at(x, 72, 2))]
    sheet = Image.new("RGBA", (1800, 1500), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(merged(*whole), 7, 10, (220, 130), (90, 60)), (0, 0))
    sheet.alpha_composite(picture_of(merged((vermilion_neck(), at(0, 9, -4)), (vermilion_head(), at())), 14, 25, (45, 45), (22, 26)), (0, 880))
    sheet.alpha_composite(picture_of(vermilion_egg(), 10, 15, (50, 55), (25, 45)), (640, 920))
    sheet.alpha_composite(picture_of(vermilion_quill(), 10, 45, (40, 40), (20, 20)), (1180, 1000))
    sheet.alpha_composite(picture_of(vermilion_leg(), 10, 45, (30, 40), (15, 12)), (1500, 1000))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
