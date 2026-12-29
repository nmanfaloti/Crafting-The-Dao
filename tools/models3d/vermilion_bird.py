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
from flesh import Flesh, tuft, SMALL_EYE, set_eyes

PALETTES.update({
    "vermilion": ("#4d0618", "#7d0a1c", "#ad1420", "#d72a20", "#f04d28", "#ff7d3c"),
    "plume": ("#6d0a1a", "#a01420", "#cf2a1f", "#ee5a22", "#ff9430", "#ffc95a", "#fff2b8"),
    "flight": ("#ff7a24", "#e8401c", "#b81c22", "#7c0f26", "#470a24", "#26081c"),
    "ember": ("#ff6a14", "#ffa42e", "#ffdf7a", "#fffbe0"),
    "breast": ("#c04a12", "#e67a1c", "#fbaa35", "#ffd268", "#fff0b8"),
    "jade": ("#0c4a56", "#138a8c", "#3fd0b8", "#c4fff0"),
    "beak": ("#6e430c", "#a96f14", "#e0a427", "#ffd76a", "#fff3c0"),
    "jade_eye": ("#ff8a1c", "#ffe27a", "#ffffff"),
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
            return "flight", 2.6 - 1.5 * s + 0.3 * blotch(x, y, z, 4, seed)
        return "vermilion", 1.7 + 1.2 * n[2] + 1.0 * s + 0.3 * blotch(x, y, z, 4, seed)
    return of


def feather(p, root, way, length, wide, low=0.6, high=5.6, sweep=0.0, droop=2.0, lit=0.86, up=0, name="plume", point=0.0):
    """A feather from root along way, in the plane of x and y: a pale quill, a dark edge that parts it from the next one, a round end,
    or a pointed one from {@code point} on. Its colour goes from low to high in its palette; the end shines like an ember."""
    n = math.hypot(*way)
    ux, uy = way[0] / n, way[1] / n
    for i in range(int(length * 2)):
        t = i / (length * 2 - 1)
        end = max(0, 1 - ((t - point) / (1 - point)) ** 1.4) if point and t > point else 1 if point or t < 0.82 else math.sqrt(max(0, 1 - ((t - 0.82) / 0.18) ** 2))
        half = wide * min(1, 0.45 + 1.1 * t) * end
        for s in range(-math.ceil(half * 2), math.ceil(half * 2) + 1):
            side = s / 2
            if abs(side) > half + 0.2:
                continue
            aside = side + sweep * t * t
            q = (root[0] + ux * length * t - uy * aside, root[1] + uy * length * t + ux * aside)
            tone = low + (high - low) * t ** (0.8 if name == "flight" else 1.7)
            barb = 0.45 * ((int(2 * (t * length - abs(side)))) % 5 == 0)
            edge = side < -half + 0.75 and t < 0.93
            hot = t > lit and not edge
            if name == "flight":
                c = colour("ember", 3.4 * (t - lit) / (1 - lit)) if hot else colour(name, tone + (0.8 if edge else -0.9 if abs(side) < 0.4 else barb))
            else:
                c = colour(name, tone - 1.5 if edge else tone + 1.0 if abs(side) < 0.4 else tone - barb)
            p.put((*q, root[2] - droop * t * t + up), c, hot)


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
            feather(p, (s * (1.5 + 1.5 * i), -5 + 2 * i, 8.2 - i * 0.9), (s * 0.18, 1), 17, 2.2, 1, 4.4, 0, 3, 2, 0, "vermilion", 0.6)
    for a in (-3, 0, 3):                                                                    # its breast is ragged
        tuft(p, (a, -11, -5), (0.05 * a, 0.7, -1), 6, 2.2, lambda t: ("flight", 3.4 - 3 * t))
    return p


def lancets(p, y0, y1, r, seed, long=6.0):
    """Pointed feathers of gold laid round a neck, row over row; redder on its nape."""
    for j, y in enumerate(range(y0, y1, 2)):
        for i in range(10):
            a = math.radians(36 * i + 18 * (j % 2))
            c, z = math.sin(a), math.cos(a)
            nape = max(0.0, z)
            tuft(p, (r * c, y, r * z), (0.30 * c, 1, 0.30 * z), long, 1.35,
                 lambda t: ("flight", 4.6 - 4.4 * t) if nape < 0.45 else ("flight", 5 - 3 * t))


def vermilion_neck():
    """A link of its neck, 8 long, from the end near its body."""
    p = Plant(MATURE, 2)
    Flesh(2).bone((0, 1, 0), (0, -8, 0), 3.7, 3.4).paint(p, lambda x, y, z, n, d: ("flight", 4))
    lancets(p, -8, 1, 3.3, 2)
    return p


def vermilion_head():
    """Of an eagle and a peacock: a heavy hooked beak, an eye of jade under its brow, thin plumes that stand behind it."""
    p = Plant(MATURE, 3)
    head = Flesh(2.4).ball((0, 0.5, 0.8), (4.5, 5.6, 4.6)).ball((0, -4.6, 0.6), (3.3, 3.6, 3.3)).bone((0, 2, 0), (0, 7, -0.8), 3.9, 3.6)

    def face(x, y, z, n, d):
        s = scale(math.atan2(x, abs(z) + 2) * 1.9, y / 2.6)
        if z < -1.2 - 0.25 * (y + 4):
            return "flight", 3 - 1.2 * s
        return "vermilion", 1.2 + 1.1 * n[2] + 0.7 * s
    head.paint(p, face)
    beak = lambda x, y, z, n, d: ("coal", 0.6 + 1.6 * n[2] + 0.4 * (y < -12)) if y < -9 else ("beak", 0.4 + 1.2 * n[2])
    Flesh(1).bone((0, -6, 1.6), (0, -12, 2), 3, 2.3).bone((0, -12, 2), (0, -15.6, 0), 2.2, 1.5).bone((0, -15.6, 0), (0, -16, -4.4), 1.4, 0.4).paint(p, beak)
    Flesh(1).bone((0, -5, -2.4), (0, -11.6, -6), 2, 0.8).paint(p, lambda x, y, z, n, d: ("coal", 0.8 + n[2]))              # it is open, and there is fire in its throat
    for y in range(-12, -5):
        for z in range(-5, 1):
            if z > -2.2 + 0.58 * (y + 5) and z < 0:
                for x in (-1, 0):
                    p.put((x, y, z), colour("ember", 0.9 + 0.22 * (y + 6)), True)
    for s in (-1, 1):                                                                       # its beak is cut like a saw
        for i, y in enumerate((-14, -12, -10, -8)):
            for h in range(2):
                p.put((s * 2.3 - 0.5, y, -0.4 - h), colour("beak", 3.4))
    set_eyes(p, SMALL_EYE, -6, 4, {"b": ("coal", 1.4, False), "k": ("coal", 0, False), "i": ("jade_eye", 0.3, True), "h": ("jade_eye", 1.2, True)})
    for s in (-1, 1):
        p.put((s * 1.9 - 0.5, -9, 2), colour("coal", 0))
        for y, z, dz, long in ((-2, -2, -0.15, 8), (-3, -3.4, -0.5, 7), (0, -0.6, 0.05, 9), (1, 1.4, 0.2, 9)):      # small feathers lie along its cheeks
            tuft(p, (s * 3.7, y, z), (s * 0.16, 1, dz), long, 1.4, lambda t: ("flight", 4.6 - 4.6 * t))
    for x, y, z, long in ((0, -3, 0.95, 27), (0, 2, 0.5, 30), (2.4, -1, 0.75, 26), (-2.4, -1, 0.75, 26), (3.6, 1, 0.3, 26), (-3.6, 1, 0.3, 26), (4, 2, -0.05, 20), (-4, 2, -0.05, 20)):
        tuft(p, (x - 0.5, y, 4.6 - 0.5 * abs(x)), (0.16 * x, 1, z), long, 1.5, lambda t: ("flight", 3.4 - 2.4 * t) if t < 0.55 else ("ember", 5 * (t - 0.55), True), (0, 0, 6))      # blades swept back like horns
    lancets(p, 3, 7, 3.4, 3)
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
        feather(p, (x, 2, -0.6), (0.05 + 0.022 * i, 1), 33 + 4 * math.sin(i * 0.5), 2.9, 1.2, 5, 0, 5, 0.86, 0, "flight", 0.62)
    for i in range(10):
        feather(p, (0.5 + 4.2 * i, 1, 0.8), (0.05 + 0.02 * i, 1), 20, 2.7, 0.8, 3.4, 0, 2.6, 2, 0, "vermilion", 0.7)
    for i in range(12):
        feather(p, (0.5 + 3.5 * i, 0, 2), (0.05 + 0.02 * i, 1), 11.5, 2.3, 1.9, 4.9, 0, 1.6, 2, 0, "plume", 0.6)
    f, of = arm(((0, 0, 0), (20, -3, 0.8), (40, 0, 0)), (4.6, 3.5, 2.7))
    f.paint(p, of)
    return p


def vermilion_pinion():
    """From the wrist to the tip: long feathers that open like a hand."""
    p = Plant(MATURE, 5)
    for i in range(9):
        t = i / 8
        a = math.radians(78 - 70 * t)
        feather(p, (2 + 11 * t, 1.5 - 1.5 * t, -0.6 + 0.12 * i), (math.cos(a), math.sin(a)), 37 + 18 * math.sin(math.pi * (0.22 + 0.62 * t)), 2.7, 1, 5.4, 4 * (1 - t), 4, 0.80, 0, "flight", 0.55)
    for i in range(8):
        t = i / 7
        a = math.radians(80 - 66 * t)
        feather(p, (1 + 11 * t, 0.5 - t, 0.9), (math.cos(a), math.sin(a)), 21, 2.6, 0.8, 3.4, 1.5, 2, 2, 0, "vermilion", 0.7)
    for i in range(7):
        t = i / 6
        a = math.radians(82 - 64 * t)
        feather(p, (0.5 + 11 * t, -t, 1.8), (math.cos(a), math.sin(a)), 11.5, 2.2, 1.9, 4.9, 0, 1.2, 2, 0, "plume", 0.6)
    f, of = arm(((0, 0, 0), (14, -0.5, 0.2)), (2.8, 1.5))
    f.paint(p, of)
    return p


def vermilion_fan():
    """The feathers at the root of its tail."""
    p = Plant(MATURE, 6)
    for i in range(9):
        a = math.radians(90 + (i - 4) * 12)
        feather(p, (0.7 * (i - 4), 0, 0.35 * abs(i - 4) - 1), (math.cos(a), math.sin(a)), 34 - 2.5 * abs(i - 4), 2.8, 1, 5.2, 0, 1, 0.84, 0, "flight", 0.55)
    for i in range(7):
        a = math.radians(90 + (i - 3) * 13)
        feather(p, (0.7 * (i - 3), -1, 0.3 * abs(i - 3) + 0.4), (math.cos(a), math.sin(a)), 17, 2.6, 1, 4, 0, 0, 2, 0, "vermilion", 0.7)
    return p


def vermilion_plume():
    """A link of the long threads of its tail, 12 long, with a few barbs like flames."""
    p = Plant(MATURE, 7)
    for y in range(12):
        for x in (-1, 0):
            for z in (0, 1):
                p.put((x, y, z), colour("ember", 1.5 + 0.8 * z), True)
        f = (y % 6) / 5
        for s in (-1, 1):
            x = 1 + 2.6 * f
            if y % 6 > 1:
                p.put((s * x - 0.5, y, 0), colour("flight", 0.4 + 1.4 * f), f > 0.7)
    return p


def vermilion_eye():
    """The end of such a thread: a leaf of flame, cut on its sides, with an eye of jade."""
    p = Plant(MATURE, 8)
    for x in range(-12, 12):
        for y in range(0, 44):
            t = y / 43
            a = abs(x + 0.5)
            wide = 8.6 * math.sin(math.pi * min(1, t ** 0.62)) ** 0.9 * (0.72 + 0.28 * ((y + 1.1 * a) % 9) / 8) + 0.6
            if a > wide:
                continue
            inner = math.hypot((x + 0.5) / 3.6, (y - 13) / 5.4)
            rim = wide - a
            c, glows = ((colour("ember", 3), True) if inner < 0.35 else (colour("jade", 1.0), True) if inner < 0.7 else (colour("jade", 2), True) if inner < 1
                        else (colour("ember", 1.6), True) if inner < 1.25 or a < 1 else (colour("ember", 0.4 + 2.4 * t), True) if rim < 1.3 or t > 0.86 else (colour("flight", 1.6 + 2.6 * t + 0.5 * ((y + int(a)) % 3 == 0)), False))
            p.put((x, y, 0), c, glows)
    return p


def vermilion_leg():
    """Folded back under it, its talons closed."""
    p = Plant(MATURE, 9)
    Flesh(2).bone((0, 0, 1), (0, 2.6, -7), 3.6, 1.7).paint(p, down(9, 0.1, 0))
    tuft(p, (0, 3, -5), (0, 0.6, -1), 5, 1.5, lambda t: ("breast", 1.6 + 2 * t))
    Flesh(1).bone((0, 2.6, -7), (0, -2, -18), 1.4, 1.2).paint(p, lambda x, y, z, n, d: ("coal", 2 + n[2] - (int(z) % 3 == 0)))
    for x in (-3, 0, 3):
        Flesh(1).bone((0, -2, -18), (x * 1.3, -7, -18.4), 1.8, 1.5).bone((x * 1.3, -7, -18.4), (x * 1.5, -12, -20), 1.4, 0.9).bone((x * 1.5, -12, -20), (x * 1.5, -13.4, -25), 0.9, 0.3).paint(p, lambda x, y, z, n, d: ("beak", 1 + 0.4 * (-18 - z)) if y < -10 else ("coal", 2 + n[2]))
    Flesh(1).bone((0, -2, -18), (0, 4, -19), 1.6, 1).bone((0, 4, -19), (0, 5, -23), 0.9, 0.3).paint(p, lambda x, y, z, n, d: ("coal", 2 + n[2]))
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
    whole = [(vermilion_body(), at()), (vermilion_head(), at(0, -34, 36)), (vermilion_fan(), at(0, 17, 3))]
    whole += [(vermilion_neck(), at(0, y, z)) for y, z in ((-14, 6), (-19, 12), (-22, 19), (-25, 26), (-28, 32))]
    for m in (False, True):
        s = -1 if m else 1
        whole += [(vermilion_wing(), at(6 * s, -5, 5, m)), (vermilion_pinion(), at(46 * s, -5, 5, m)), (vermilion_leg(), at(4 * s, 5, -7, m))]
    for x in (-22, -11, 0, 11, 22):
        whole += [(vermilion_plume(), at(x, 40 + 12 * i, 2)) for i in range(3)] + [(vermilion_eye(), at(x, 76, 2))]
    sheet = Image.new("RGBA", (1900, 1600), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(merged(*whole), 8, 5, (230, 150), (90, 76)), (0, 0))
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
