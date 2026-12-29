"""
The Azure Dragon of spring, in Minecraft's own pixels: one mesh for each part, put together along its path by DragonPainter.

    python tools/models3d/azure_dragon.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. Its antlers are branches in flower, its mane is made of leaves.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from spirit_beasts import eyes, limb, mass
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour

PALETTES.update({
    "azure": ("#083048", "#0d4c68", "#13708c", "#1c93aa", "#34b8c4", "#6fdad6", "#baf4e6"),
    "plate": ("#8f7a45", "#bfa562", "#e2cd8c", "#f6ebbd", "#fffbe6"),
    "crest": ("#0d8a6a", "#1fbf83", "#5fe8a0", "#b2ffc4", "#f0ffe4"),
    "bark": ("#3a2413", "#5a3a1e", "#80582c", "#a97f45", "#d1ab6c"),
    "blossom": ("#d9608c", "#f58fb0", "#ffbfd0", "#ffe6ec"),
    "gold_eye": ("#c87a08", "#ffc22c", "#fff2a0"),
})


def hide(x, y, z, up, seed):
    """Scales in staggered rows, each darker at its root and light at its edge; broad plates under the belly."""
    if up < -0.5:
        return colour("plate", 2.2 + 0.9 * (y % 4 > 0) - 1.8 * (y % 4 == 0) + 0.3 * blotch(x, y, z, 2)), False
    round_ = math.atan2(up, (x + 0.5) / 8) * 4.4
    row = math.floor(y / 3)
    across = (round_ + (row % 2) * 0.5) % 1
    edge = 0.9 * (y % 3 == 2) - 0.9 * (y % 3 == 0) - 0.7 * (across < 0.22)
    return colour("azure", 2.6 + 1.3 * up + edge + 0.5 * blotch(x, y, z, 2.5, seed)), False


def smooth(x, y, z, up, seed):
    return colour("azure", 2.8 + 1.5 * up + 0.5 * blotch(x, y, z, 2, seed)), False


def crest(p, y0, y1, top, tall):
    """A fin of light along the back, in teeth that lean back."""
    for y in range(y0, y1):
        h = tall * (0.45 + 0.55 * ((y - y0) % 5) / 4)
        for k in range(int(h + 0.5)):
            for x in (-1, 0):
                p.put((x, y + k // 3, top + k), colour("crest", 0.3 + 3.4 * k / max(1, tall)), True)


def flower(p, x, y, z, r=1):
    for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
        p.put((x + dx * r, y + dy * r, z + dz * r), colour("blossom", 1.4 + dz + 0.6 * dy))
    p.put((x, y, z), colour("gold_eye", 1), True)


def branch(p, points, thick):
    """A limb of wood through these places, thinner and thinner."""
    n = len(points) - 1
    for i in range(n):
        a, b = points[i], points[i + 1]
        for k in range(15):
            t = k / 14
            r = max(0.55, thick * (1 - (i + t) / n * 0.75))
            c = [a[j] + (b[j] - a[j]) * t for j in range(3)]
            m = math.ceil(r)
            for dx in range(-m, m + 1):
                for dy in range(-m, m + 1):
                    for dz in range(-m, m + 1):
                        if dx * dx + dy * dy + dz * dz <= r * r:
                            q = (c[0] + dx, c[1] + dy, c[2] + dz)
                            p.put(q, colour("bark", 1.7 + 0.8 * dz + 1.0 * (i + t) / n + 0.6 * blotch(*q, 1.5)))


def lock(p, a, b, bend, wide, seed):
    """A lock of the mane: a long leaf that streams back, light at its end."""
    for t, q in p.curve(a, b, bend, 34):
        half = wide * math.sin(math.pi * min(1, 0.18 + 0.82 * t)) ** 0.8
        for s in range(-math.ceil(half), math.ceil(half) + 1):
            if abs(s) <= half + 0.3:
                p.put((q[0], q[1], q[2] + s), colour("crest", 0.1 + 3.3 * t + 0.5 * (s == 0) + 0.3 * blotch(*q, 2, seed)), t > 0.35)


def azure_head():
    p = Plant(MATURE, 1)
    mass(p, [(-6, 6.4, 2, 6), (2, 7.2, 1.2, 7), (9, 6.8, 0, 6.8)], hide, 2)                             # skull and neck
    mass(p, [(-27, 3.4, 1.6, 2.4), (-24, 4.4, 2, 3.2), (-18, 4, 2.2, 3), (-12, 4.8, 3, 3.8), (-5, 6.4, 3.4, 5)], smooth, 3)
    for s in (-1, 1):
        def put(x, y, z, c, glow=False):
            p.put((s * x - (s < 0), y, z), c, glow)
        for y in range(-26, -23):                                                                       # round nostrils, raised
            for x in (1, 2, 3):
                put(x, y, 5, colour("azure", 4.4 - 0.5 * (y + 26)))
        put(2, -27, 4, colour("azure", 0))
        put(2, -27, 3, colour("azure", 0))
        for i in range(9):                                                                              # the ridge over its eyes, up to the horns
            for k in range(2):
                put(4 + i // 4, -13 + i, 7 + i // 3 + k, colour("azure", 4.6 - k + 0.2 * i))
        for i, y in enumerate(range(-26, -8, 3)):                                                       # teeth
            for k in range(3 if i in (0, 1) else 2):
                put(3 if y < -14 else 4, y, -1 - k, colour("plate", 4 - 0.8 * k))
        # antlers: branches in flower
        branch(p, [(s * 3.5, -3, 8), (s * 6, 3, 13), (s * 7.5, 10, 16), (s * 9, 17, 21)], 1.9)
        branch(p, [(s * 6, 3, 13), (s * 9.5, 3, 17), (s * 11, 6, 21)], 1.2)
        branch(p, [(s * 7.5, 10, 16), (s * 5.5, 13, 21), (s * 6, 16, 25)], 1.2)
        branch(p, [(s * 8, 13, 18), (s * 12, 17, 19)], 1.0)
        for x, y, z in ((9, 17, 22), (11, 6, 22), (6, 16, 26), (12, 17, 20), (7, 8, 16), (9, 3, 17)):
            flower(p, s * x - (s < 0), y, z)
        # ears like leaves, then the mane around its cheeks
        for i in range(8):
            for k in range(-1 - (2 < i < 6), 2 + (2 < i < 6)):
                put(7 + i // 2, 0 + i, 4 + i // 3 + k, colour("azure", 4.8 - 0.4 * i + 0.8 * (k == 0)))
        for i, (z, out, back) in enumerate(((7, 4, 20), (4, 7, 22), (0, 9, 21), (-4, 8, 18), (-7, 5, 15))):
            lock(p, (s * 6.4, 1 + i % 2, z), (s * (6 + out), 4 + back, z * 1.5 + 2), (s * 2.5, 0, 2.5), 2.6, i)
            lock(p, (s * 6.4, -3 + i % 2, z - 1.5), (s * (7 + out * 0.8), back - 6, z * 1.5 - 1), (s * 2, 0, 1), 1.8, i + 9)
    for i in range(3):
        lock(p, (-1 + i, 1, 7), ((i - 1) * 4, 24 + 2 * (i == 1), 13 + 2 * (i == 1)), (0, 0, 4), 2.4, i + 20)
    eyes(p, 3, 6, "gold_eye", 1.2, "azure")
    for s in (-1, 1):                                                                                   # larger eyes: a giant is seen from afar
        for x, z in ((4, 6), (3, 6), (4, 5), (5, 6)):
            q = s * x - (s < 0)
            ys = [k[1] for k in list(p.v) + list(p.glow) if k[0] == q and k[2] == z and k[1] < -5]
            if ys:
                p.put((q, min(ys) - 1, z), colour("gold_eye", 1 + (x == 4)), True)
    for x in (-1, 0):                                                                                   # the pearl of its brow
        for z in (8, 9):
            p.put((x, -9, z), colour("crest", 3.4), True)
    return p


def azure_jaw():
    """Turns at its back, under the skull."""
    p = Plant(MATURE, 4)
    mass(p, [(-21, 2.4, -1, 1.4), (-17, 3.2, -1, 1.7), (-8, 3.6, -1.2, 2), (1, 5, -1, 2.6)], lambda x, y, z, up, s: (
        (colour("nose", 1.4 + blotch(x, y, z, 2)) if up > 0.4 and abs(x + 0.5) < 2.4 and y < -3 else colour("plate", 2.4 + up) if up < -0.3 else colour("azure", 2.8 + up)), False))
    for s in (-1, 1):
        for i, y in enumerate(range(-20, -5, 3)):
            for k in range(3 if i == 0 else 2):
                p.put((s * (2 + (y > -17)) - (s < 0), y, 1 + k), colour("plate", 3 + 0.5 * k))
        lock(p, (s * 1.5, -17, -3), (s * 3, -7, -12), (0, -2, -1), 1.6, 5)                              # its beard
    lock(p, (0, -19, -3), (0, -10, -15), (0, -3, -1), 2, 6)
    return p


def ring(half, seed, tall, flowers=False):
    p = Plant(MATURE, seed)
    mass(p, [(-6, half, 0, half), (6, half, 0, half)], hide, seed, 2.3)
    crest(p, -5, 5, int(half), tall)
    if flowers:
        for x, y in ((-4, -3), (3, 1), (-2, 3)):
            top = max(k[2] for k in p.v if k[0] == x and k[1] == y)
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    side = [k[2] for k in p.v if k[0] == x + dx and k[1] == y + dy]
                    if side:
                        p.put((x + dx, y + dy, max(side)), colour("crest", 0.4 + 0.5 * blotch(x + dx, y + dy, 0, 1)))
            flower(p, x, y, top + 1)
    return p


def azure_ring():
    return ring(8, 11, 6)


def azure_bloom():
    return ring(8, 12, 6, True)


def azure_tail():
    """The last of it: thin, then a tuft of long leaves."""
    p = Plant(MATURE, 13)
    mass(p, [(-6, 8, 0, 8), (8, 5, 0, 5), (22, 2, 0, 2)], hide, 13, 2.3)
    crest(p, -5, 16, 5, 5)
    for i in range(9):
        a = 2 * math.pi * i / 9
        x, z = math.cos(a), math.sin(a)
        lock(p, (x, 16, z), (x * 9, 40 + 5 * (i % 2), z * 9), (x * 5, 0, z * 5), 2, i)
    lock(p, (0, 16, 0), (0, 52, 0), (0, 0, 1), 2.6, 30)
    return p


def azure_leg():
    """Folded back as it flies, five claws open."""
    p = Plant(MATURE, 14)
    limb(p, [(4, 3.4, 0, 5), (-4, 3, 2, 4), (-9, 2.4, 5, 3)], hide, 14)
    limb(p, [(-7, 2.4, 5, 3), (-13, 2, 1, 2.4), (-18, 1.8, -2, 2), (-20, 3, -3, 3), (-22, 3, -4, 3)], hide, 15)
    for x in (-4, -2, 0, 2):
        for i in range(6):
            q = (x + (x > -1), -7 - i, -21 - (i * i) // 8)
            p.put(q, colour("azure", 3.6) if i < 2 else colour("plate", 4.4 - 0.5 * i))
            p.put((q[0], q[1], q[2] - 1), colour("azure", 2) if i < 2 else colour("plate", 3 - 0.4 * i))
    for i in range(5):
        p.put((0, i, -22 - i // 3), colour("plate", 3.4 - 0.4 * i))
    for i in range(3):                                                                                  # leaves at its elbow
        lock(p, (i - 1, 7, -8), ((i - 1) * 3, 17 + 2 * (i == 1), -5 - 2 * i), (0, 0, 1), 1.6, i)
    return p


def azure_whisker():
    p = Plant(MATURE, 15)
    for y in range(6):
        for x in (-1, 0):
            p.put((x, y, 0), colour("crest", 2.4 + 0.3 * (y % 3)), True)
    return p


def azure_root():
    """Roots that burst out of the ground, twisted together into a spike, with young leaves."""
    p = Plant(MATURE, 16)
    for i in range(4):
        a = 2 * math.pi * i / 4 + 0.4
        turn = [(math.cos(a + k * 1.1) * (7 - 1.5 * k), math.sin(a + k * 1.1) * (7 - 1.5 * k), -4 + 10 * k + 2 * i) for k in range(5)]
        branch(p, turn, 2.5 - 0.3 * i)
        x, y, z = turn[2]
        p.leaf((x, y, z), a + 2, 7, 3.4, "crest", 0.7, 0.3, 1.2, vein="")
    return p


def azure_bud():
    """A lotus of life, half open round its light. Its foot is on the ground."""
    p = Plant(MATURE, 17)
    for i in range(6):
        p.leaf((0, 0, 0), 2 * math.pi * i / 6, 13, 6, "crest", 0.35, 0.3, 0.6, vein="")
    p.ball((0, 0, 9), 4.2, "gold_eye", 1.2, True)
    for ring_, (n, tall, open_) in enumerate(((8, 11, 9), (6, 14, 5.5))):
        for i in range(n):
            a = 2 * math.pi * (i + 0.5 * ring_) / n
            for k in range(tall * 2):
                t = k / (tall * 2 - 1)
                r = 2 + open_ * math.sin(math.pi * 0.62 * t)
                half = 2.6 * math.sin(math.pi * min(1, 0.2 + 0.8 * t))
                for s in range(-3, 4):
                    if abs(s) <= half + 0.2:
                        p.put((r * math.cos(a) - s * math.sin(a), r * math.sin(a) + s * math.cos(a), 2 + tall * t), colour("blossom", 0.2 + 2.8 * t + 0.4 * (s == 0)), t > 0.75)
    return p


PARTS = {f.__name__: f for f in (azure_head, azure_jaw, azure_ring, azure_bloom, azure_tail, azure_leg, azure_whisker, azure_root, azure_bud)}


def look(path):
    head = merged((azure_head(), at()), (azure_jaw(), at(0, -3, -3)))
    body = merged((azure_head(), at(0, -40, 6)), (azure_jaw(), at(0, -43, 1)), *[((azure_bloom if i % 3 == 1 else azure_ring)(), at(round(6 * math.sin(i)), -24 + 11 * i, 6)) for i in range(4)],
                  (azure_leg(), at(8, -12, 2)), (azure_tail(), at(0, 24, 6)))
    sheet = Image.new("RGBA", (1800, 1500), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(head, 12, 15, (75, 62), (32, 42)), (0, 0))
    sheet.alpha_composite(picture_of(body, 7, 30, (128, 107), (60, 75)), (900, 0))
    sheet.alpha_composite(picture_of(azure_leg(), 12, 60, (50, 50), (25, 20)), (0, 800))
    sheet.alpha_composite(picture_of(azure_bloom(), 12, 15, (40, 40), (20, 25)), (600, 900))
    sheet.alpha_composite(picture_of(azure_root(), 12, 15, (32, 50), (16, 44)), (1000, 850))
    sheet.alpha_composite(picture_of(azure_bud(), 12, 15, (36, 36), (18, 28)), (1360, 1000))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
