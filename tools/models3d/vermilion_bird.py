"""
The Vermilion Bird of summer, in Minecraft's own pixels: one mesh for each part, put together and moved by BirdPainter.

    python tools/models3d/vermilion_bird.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. A wing is the one on the side of +x; the other is its mirror. Its
feathers are red, and burn at the tip. Its round parts are modelled with flesh.py.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour
from flesh import Flesh, tuft

PALETTES.update({
    "vermilion": ("#4d0618", "#7d0a1c", "#ad1420", "#d72a20", "#f04d28", "#ff7d3c"),
    "plume": ("#6d0a1a", "#a01420", "#cf2a1f", "#ee5a22", "#ff9430", "#ffc95a", "#fff2b8"),
    "breast": ("#c04a12", "#e67a1c", "#fbaa35", "#ffd268", "#fff0b8"),
    "jade": ("#0c4a56", "#138a8c", "#3fd0b8", "#c4fff0"),
    "beak": ("#6e430c", "#a96f14", "#e0a427", "#ffd76a", "#fff3c0"),
    "ember_eye": ("#fff0a0", "#ffffff"),
    "coal": ("#1a0a0c", "#2f1214", "#4b1c1a", "#6b2a20"),
    "heat": ("#c8300c", "#ff6a14", "#ffb02e", "#ffe88a"),
})


def scale(u, v):
    """Small round feathers in staggered rows, their tips towards +v: -1 at the root of one, 1 on its edge."""
    row = math.floor(v)
    f = (u + 0.5 * (row % 2)) % 1 - 0.5
    t = (v + 1.5 * f * f) % 1
    return 1 if t > 0.70 else -1 if t < 0.22 else 0


def down(seed, gold=0.1, along=1):
    """Its coat: red above, gold below; the line between them is made of feathers."""
    def of(x, y, z, n, d):
        s = scale(math.atan2(x, abs(z) + 2) * 2.4, (y - 0.7 * z if along else -z) / 3.3)
        if n[2] < gold - 0.5 - 0.35 * (y < -9) * n[1]:
            return "breast", 2.2 + 0.9 * s - 0.5 * n[2] * 0.5 + 0.3 * blotch(x, y, z, 4, seed)
        return "vermilion", 2.5 + 1.2 * n[2] + 0.9 * s + 0.3 * blotch(x, y, z, 4, seed)
    return of


def feather(p, root, way, length, wide, low=0.6, high=5.6, sweep=0.0, droop=2.0, lit=0.86, up=0):
    """A feather from root along way, in the plane of x and y: a pale quill, a dark edge that parts it from the next one, a round end.
    Its colour goes from low to high in the palette; the end shines."""
    n = math.hypot(*way)
    ux, uy = way[0] / n, way[1] / n
    for i in range(int(length * 2)):
        t = i / (length * 2 - 1)
        half = wide * min(1, 0.45 + 1.1 * t) * (1 if t < 0.82 else math.sqrt(max(0, 1 - ((t - 0.82) / 0.18) ** 2)))
        for s in range(-math.ceil(half * 2), math.ceil(half * 2) + 1):
            side = s / 2
            if abs(side) > half:
                continue
            aside = side + sweep * t * t
            q = (root[0] + ux * length * t - uy * aside, root[1] + uy * length * t + ux * aside)
            tone = low + (high - low) * t ** 1.7
            barb = 0.45 * ((int(2 * (t * length - abs(side)))) % 5 == 0)
            edge = side < -half + 0.75 and t < 0.93
            shade = tone - 1.5 if edge else tone + 1.0 if abs(side) < 0.4 else tone - barb
            p.put((*q, root[2] - droop * t * t + up), colour("plume", shade), t > lit and not edge)


def lick(p, a, b, bend, wide, seed=0):
    """A tongue of its crest."""
    for t, q in p.curve(a, b, bend, 30):
        half = wide * math.sin(math.pi * min(1, 0.2 + 0.8 * t)) ** 0.8
        for s in range(-math.ceil(half), math.ceil(half) + 1):
            if abs(s) <= half + 0.3:
                p.put((q[0], q[1], q[2] + s), colour("plume", 0.8 + 5 * t + 0.6 * (s == 0) + 0.3 * blotch(*q, 2, seed)), t > 0.3)


def drop(p, at_, size):
    """The end of a feather of its crest: a drop of fire round a green eye."""
    for x in range(-4, 5):
        for y in range(-5, 9):
            for z in range(-4, 5):
                w = size * (1 if y < 0 else max(0, 1 - y / (size * 2.6)))
                if w > 0 and x * x * 2.2 + z * z + (y * y if y < 0 else 0) <= w * w:
                    r = math.hypot(z, y)
                    p.put((at_[0] + x, at_[1] + y, at_[2] + z), colour("jade", 2.6 - r) if r < 1.2 else colour("plume", 4.6 + 0.3 * y), True)


def vermilion_body():
    p = Plant(MATURE, 1)
    (Flesh(5).ball((0, -4, -0.4), (7.8, 11, 8.4)).ball((0, 7, 1), (6.4, 12, 6)).bone((0, -10, 2), (0, -17, 6.5), 6.4, 4.6).both("ball", (4.4, 5, -4.6), (3.2, 5.4, 4.6))
     .bone((0, 12, 2), (0, 20, 3), 4.6, 2.8)).paint(p, down(1))
    for i in range(4):                                                                      # long feathers down its back
        for s in (-1, 1):
            feather(p, (s * (1.5 + 1.5 * i), -5 + 2 * i, 8.2 - i * 0.9), (s * 0.18, 1), 17, 2.2, 1.4, 4.6, 0, 3, 0.95)
    for a in (-3, 0, 3):                                                                    # its breast is ragged
        tuft(p, (a, -11, -5), (0.05 * a, 0.7, -1), 6, 2.2, lambda t: ("breast", 1.8 + 2 * t))
    return p


def vermilion_neck():
    """A link of its neck, 8 long, from the end near its body."""
    p = Plant(MATURE, 2)
    Flesh(2).bone((0, 1, 0), (0, -8, 0), 4.4, 4.0).paint(p, down(2, 0.25))
    for a in (-60, 0, 60):                                                                  # a mane of small flames down its nape
        c, z = 3.6 * math.sin(math.radians(a)), 3.6 * math.cos(math.radians(a))
        tuft(p, (c, -5, z), (0.25 * c, 1, 0.45), 6.5, 1.4, lambda t: ("plume", 2 + 3.4 * t))
    return p


def vermilion_head():
    """Small and proud: a fine beak, a long eye, cheeks of gold and a crest that streams behind."""
    p = Plant(MATURE, 3)
    head = Flesh(2.4).ball((0, 0, 0.8), (4.7, 5.8, 4.7)).ball((0, -5, 0), (2.9, 4, 3.0)).bone((0, 2, 0), (0, 6, -0.6), 4.2, 4)

    def face(x, y, z, n, d):
        if y < -6.2:
            return "beak", 2 + n[2]
        s = scale(math.atan2(x, abs(z) + 2) * 1.9, y / 2.6)
        if z < -0.6 - 0.25 * (y + 4):
            return "breast", 2.6 + 0.7 * s + 0.4 * n[2]
        return "vermilion", 2.7 + 1.1 * n[2] + 0.6 * s
    head.paint(p, face)
    Flesh(1).bone((0, -6, 0.4), (0, -11, 0), 2.1, 1.3).bone((0, -11, 0), (0, -14.6, -2.6), 1.3, 0.5).paint(p, lambda x, y, z, n, d: ("beak", 2.4 + 1.3 * n[2] + 0.1 * (y + 10)))
    Flesh(1).bone((0, -6, -1.6), (0, -11, -1.5), 1.6, 0.9).paint(p, lambda x, y, z, n, d: ("beak", 0.9 + 0.6 * n[2]))
    for s in (-1, 1):
        p.put((s * 1.5 - 0.5, -9, 1), colour("coal", 1))
        for y, z, name, tone in ([(y, z, "coal", 0) for y, z in ((-6, 1), (-5, 3), (-4, 3), (-3, 3), (-2, 3), (-1, 3), (-1, 2), (0, 3), (1, 4), (2, 4), (3, 5))]
                                 + [(y, 4 + (y > 0), "breast", 4) for y in range(-5, 3)] + [(-5, 1, "heat", 1), (-5, 2, "heat", 2), (-4, 1, "heat", 2), (-4, 2, "coal", 0), (-3, 1, "heat", 2), (-3, 2, "heat", 3), (-2, 2, "heat", 3)]):
            row = [x for (x, b, c) in list(p.v) + list(p.glow) if (b, c) == (y, z) and (x >= 0) == (s > 0)]
            if row:
                p.put((max(row) if s > 0 else min(row), y, z), colour(name, tone), name in ("ember_eye", "heat"))
        for i, (y, z, dy, dz, long) in enumerate(((-1, -1, 1, 0.10, 11), (-1, -2.4, 1, -0.35, 10), (-2, -3.4, 0.8, -0.8, 8), (2, 1, 1, 0.45, 11))):       # its cheeks
            tuft(p, (s * 4, y, z), (s * 0.32, dy, dz), long, 1.5, lambda t: ("breast", 1.6 + 2.8 * t))
        lick(p, (s * 2, 0, 4), (s * 7, 21, 9), (s * 1, 0, 3), 1.6, 3)
        lick(p, (s * 1.4, -3, 5), (s * 5, 17, 17), (s * 1, -1, 3), 1.7, 4)
        drop(p, (s * 7 - 0.5, 22, 9), 2.2)
    lick(p, (-0.5, -4, 5), (-0.5, 11, 18), (0, -4, 2), 2, 9)
    lick(p, (-0.5, -1, 5), (-0.5, 24, 21), (0, -5, 5), 1.5, 10)
    drop(p, (-0.5, 25, 21), 2.7)
    return p


def arm(points, radii):
    f = Flesh(2)
    for a, b, ra, rb in zip(points, points[1:], radii, radii[1:]):
        f.bone(a, b, ra, rb)

    def of(x, y, z, n, d):
        return "vermilion", 2.6 + 1.3 * n[2] + 0.9 * scale(x / 3.4, (y + 0.4 * z) / 3) - 0.8 * (n[1] < -0.7 and abs(n[2]) < 0.4)
    return f, of


def vermilion_wing():
    """From the shoulder to the wrist, 40 long: three rows of feathers under a rounded edge."""
    p = Plant(MATURE, 4)
    for i in range(9):
        x = 1 + 4.7 * i
        feather(p, (x, 2, -0.6), (0.05 + 0.022 * i, 1), 31 + 4 * math.sin(i * 0.5), 3.0, 0.8, 5.4, 0, 5, 0.84)
    for i in range(10):
        feather(p, (0.5 + 4.2 * i, 1, 0.8), (0.05 + 0.02 * i, 1), 20, 2.7, 0.4, 4.4, 0, 2.6, 0.97)
    for i in range(12):
        feather(p, (0.5 + 3.5 * i, 0, 2), (0.05 + 0.02 * i, 1), 11.5, 2.3, 1.6, 4.6, 0, 1.6, 2)
    f, of = arm(((0, 0, 0), (20, -3, 0.8), (40, 0, 0)), (4.6, 3.5, 2.7))
    f.paint(p, of)
    return p


def vermilion_pinion():
    """From the wrist to the tip: long feathers that open like a hand."""
    p = Plant(MATURE, 5)
    for i in range(9):
        t = i / 8
        a = math.radians(78 - 70 * t)
        feather(p, (2 + 11 * t, 1.5 - 1.5 * t, -0.6 + 0.12 * i), (math.cos(a), math.sin(a)), 34 + 16 * math.sin(math.pi * (0.22 + 0.62 * t)), 2.9, 0.6, 6, 4 * (1 - t), 4, 0.74)
    for i in range(8):
        t = i / 7
        a = math.radians(80 - 66 * t)
        feather(p, (1 + 11 * t, 0.5 - t, 0.9), (math.cos(a), math.sin(a)), 21, 2.6, 0.3, 4.4, 1.5, 2, 0.97)
    for i in range(7):
        t = i / 6
        a = math.radians(82 - 64 * t)
        feather(p, (0.5 + 11 * t, -t, 1.8), (math.cos(a), math.sin(a)), 11.5, 2.2, 1.6, 4.6, 0, 1.2, 2)
    f, of = arm(((0, 0, 0), (14, -0.5, 0.2)), (2.8, 1.5))
    f.paint(p, of)
    return p


def vermilion_fan():
    """The feathers at the root of its tail."""
    p = Plant(MATURE, 6)
    for i in range(9):
        a = math.radians(90 + (i - 4) * 12)
        feather(p, (0.7 * (i - 4), 0, 0.35 * abs(i - 4) - 1), (math.cos(a), math.sin(a)), 30 - 1.5 * abs(i - 4), 3, 0.8, 5.4, 0, 1, 0.84)
    for i in range(7):
        a = math.radians(90 + (i - 3) * 13)
        feather(p, (0.7 * (i - 3), -1, 0.3 * abs(i - 3) + 0.4), (math.cos(a), math.sin(a)), 17, 2.6, 1, 4.6, 0, 0, 2)
    return p


def vermilion_plume():
    """A link of the long feathers of its tail, 12 long: barbs like flames on each side of a quill of light."""
    p = Plant(MATURE, 7)
    for y in range(12):
        f = (y % 6) / 5
        wide = 1.8 + 2.6 * f
        for x in range(-5, 5):
            a = abs(x + 0.5)
            if a <= wide:
                p.put((x, y, -0.25 * a + 0.5), colour("plume", 6 if a < 1 else 4.4 if a > wide - 1 else 1.9 + 0.7 * f), a < 1 or a > wide - 1 and f > 0.7)
    return p


def vermilion_eye():
    """The end of such a feather: an eye, as those of a peacock."""
    p = Plant(MATURE, 8)
    for x in range(-10, 10):
        for y in range(0, 32):
            v = (y - 12) / (12 if y < 12 else 19)
            u = (x + 0.5) / 9.2
            r = math.hypot(u, v) + 0.05 * math.sin(math.atan2(v, u) * 14)
            if r <= 1:
                inner = math.hypot((x + 0.5) / 5.4, (y - 11.5) / 6)
                ray = int(math.atan2(v, u) * 9) % 3 == 0
                c = (colour("breast", 4) if inner < 0.3 else colour("jade", 0.6) if inner < 0.55 else colour("jade", 2) if inner < 0.8 else colour("plume", 6) if inner < 1
                     else colour("plume", 1.4 + 0.8 * ray + 3.6 * max(0, r - 0.55) / 0.45))
                p.put((x, y, 0), c, inner < 0.3 or 0.55 <= inner < 1 or r > 0.9)
    return p


def vermilion_leg():
    """Folded back under it, its talons closed."""
    p = Plant(MATURE, 9)
    Flesh(2).bone((0, 0, 1), (0, 2.6, -7), 3.6, 1.7).paint(p, down(9, 0.1, 0))
    tuft(p, (0, 3, -5), (0, 0.6, -1), 5, 1.5, lambda t: ("breast", 1.6 + 2 * t))
    Flesh(1).bone((0, 2.6, -7), (0, -2, -18), 1.2, 1.1).paint(p, lambda x, y, z, n, d: ("beak", 2 + n[2] - (int(z) % 3 == 0)))
    for x in (-3, 0, 3):
        Flesh(1).bone((0, -2, -18), (x, -6, -19.4), 1.2, 1).bone((x, -6, -19.4), (x * 1.15, -9, -21), 0.9, 0.4).paint(p, lambda x, y, z, n, d: ("coal", 1.4) if y < -7 else ("beak", 2.2 + n[2]))
    Flesh(1).bone((0, -2, -18), (0, 2, -19.6), 1.1, 0.5).paint(p, lambda x, y, z, n, d: ("beak", 2 + n[2]))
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
    """As BirdPainter puts it together when it glides."""
    whole = [(vermilion_body(), at()), (vermilion_neck(), at(0, -16, 7)), (vermilion_neck(), at(0, -21, 12)), (vermilion_neck(), at(0, -24, 18)), (vermilion_head(), at(0, -30, 24)), (vermilion_fan(), at(0, 17, 3))]
    for m in (False, True):
        s = -1 if m else 1
        whole += [(vermilion_wing(), at(6 * s, -5, 5, m)), (vermilion_pinion(), at(46 * s, -5, 5, m)), (vermilion_leg(), at(4 * s, 5, -7, m))]
    for x in (-22, -11, 0, 11, 22):
        whole += [(vermilion_plume(), at(x, 40 + 12 * i, 2)) for i in range(3)] + [(vermilion_eye(), at(x, 76, 2))]
    sheet = Image.new("RGBA", (1900, 1600), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(merged(*whole), 8, 5, (230, 140), (90, 66)), (0, 0))
    face = merged((vermilion_neck(), at(0, 12, -5)), (vermilion_head(), at()))
    sheet.alpha_composite(picture_of(face, 13, 25, (54, 46), (18, 28)), (0, 1000))
    sheet.alpha_composite(picture_of(face, 13, -30, (40, 46), (20, 28)), (700, 1000))
    sheet.alpha_composite(picture_of(vermilion_eye(), 10, 10, (34, 30), (12, 14)), (1220, 1100))
    sheet.alpha_composite(picture_of(vermilion_leg(), 12, 45, (30, 40), (15, 12)), (1540, 1050))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
