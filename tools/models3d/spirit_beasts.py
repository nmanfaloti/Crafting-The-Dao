"""
The beasts that guard the strong herbs, in Minecraft's own pixels: one mesh for each part, put together and moved by
BeastPainter.

    python tools/models3d/spirit_beasts.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as venom_insects.py; the head looks towards -y. Each part turns around its origin: a leg hangs from it, a tail
link goes back from it, a head goes forward from it.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour

PALETTES.update({
    "tiger": ("#8d9099", "#b9bcc4", "#dcdee2", "#f2f2ee", "#ffffff"),
    "stripe": ("#15161d", "#272934", "#3c3f4d"),
    "nose": ("#7d3540", "#b85a62", "#dc8b8b"),
    "tiger_eye": ("#1c78c8", "#5cc4ff", "#c4f2ff"),
    "wolf": ("#33506e", "#53789a", "#7fa7c6", "#aed0e6", "#dbeefa", "#ffffff"),
    "qilin": ("#0d1030", "#1b2256", "#2c3883", "#4453ad", "#6d80d6", "#a0b2f4"),
    "mane": ("#a4660c", "#dc9a1c", "#ffc83c", "#ffe88c", "#fffbdc"),
    "basalt": ("#100c0f", "#1e171b", "#30262a", "#46383b", "#5f4c4c"),
    "lava": ("#a81e04", "#e4480a", "#ff8a1c", "#ffcf4a", "#fff3b8"),
    "jade_scale": ("#0c3a2c", "#156048", "#218c64", "#3cb882", "#7ce0ac", "#c8ffdc"),
    "belly": ("#8a8a4c", "#b9b56c", "#dcd890", "#f2efb8"),
    "horn": ("#6c6350", "#a0947a", "#d0c5a6", "#f0e8d0"),
})


# ============================================================================= THE HIDES: colour, glows
def tiger_hide(x, y, z, up, seed):
    side = abs(x + 0.5)
    if up > -0.45 and math.sin(1.25 * y + 0.35 * side + 1.3 * blotch(x, y, z, 4, seed)) > 0.62:
        return colour("stripe", 1 + blotch(x, y, z, 1.5)), False
    return colour("tiger", 2.4 + 1.1 * up + 0.5 * blotch(x, y, z, 1.5)), False


def wolf_hide(x, y, z, up, seed):
    tone = 2.6 - 1.5 * up if up > 0 else 3.4 - 1.2 * up
    return colour("wolf", tone + 0.8 * blotch(x, y, z, 1.6, seed)), False


def qilin_hide(x, y, z, up, seed):
    if (x + 2 * y + z) % 5 == 0 and up > -0.3 and blotch(x, y, z, 1.2, seed) > 0.25:
        return colour("mane", 2.4), True
    scale = 0.7 if (y + z) % 2 else 0
    return colour("qilin", 1.7 + 1.2 * up + scale + 0.4 * blotch(x, y, z, 1.6)), False


def lion_hide(x, y, z, up, seed):
    crack = abs(blotch(x, y, z, 2.6, seed + 2))
    if crack < 0.07:
        return colour("lava", 2.4 - 1.2 * abs(up)), True
    return colour("basalt", 1.8 + 1.2 * up + 0.7 * blotch(x, y, z, 1.4)), False


def mass(p, rows, hide, seed=0, power=2.6):
    """Flesh along y: rows of (y, half width, middle of z, half height), joined."""
    for (y0, w0, c0, h0), (y1, w1, c1, h1) in zip(rows, rows[1:]):
        for y in range(y0, y1):
            t = (y - y0) / (y1 - y0)
            t = t * t * (3 - 2 * t)
            w, c, h = w0 + (w1 - w0) * t, c0 + (c1 - c0) * t, h0 + (h1 - h0) * t
            for x in range(-math.ceil(w) - 1, math.ceil(w) + 1):
                for z in range(math.floor(c - h) - 1, math.ceil(c + h) + 1):
                    up = (z + 0.5 - c) / h
                    if abs((x + 0.5) / w) ** power + abs(up) ** power <= 1:
                        p.put((x, y, z), *hide(x, y, z, up, seed))


def limb(p, rows, hide, seed=0):
    """Flesh along z, from the top: rows of (z, half width in x, middle of y, half length in y)."""
    for (z0, w0, c0, h0), (z1, w1, c1, h1) in zip(rows, rows[1:]):
        for z in range(z0, z1, -1):
            t = (z0 - z) / (z0 - z1)
            w, c, h = w0 + (w1 - w0) * t, c0 + (c1 - c0) * t, h0 + (h1 - h0) * t
            for x in range(-math.ceil(w), math.ceil(w)):
                for y in range(math.floor(c - h) - 1, math.ceil(c + h) + 1):
                    if abs((x + 0.5) / w) ** 3 + abs((y + 0.5 - c) / h) ** 3 <= 1.05:
                        p.put((x, y, z - 1), *hide(x, y, z, 0.2 + 0.4 * z / 10, seed))


def eyes(p, x, z, name, tone=1.6, rim="stripe"):
    """Two narrow eyes sunk in the face, under a dark brow that comes down towards the nose."""
    for s in (-1, 1):
        def face(side, up, c, glow=False):
            q = s * side - (s < 0)
            ys = [k[1] for k in list(p.v) + list(p.glow) if k[0] == q and k[2] == up and k[1] < -5]
            if ys:
                p.put((q, min(ys), up), c, glow)
        face(x - 1, z, colour(rim, 0))
        face(x, z + 1, colour(rim, 0))
        face(x + 1, z + 1, colour(rim, 1))
        face(x + 2, z + 1, colour(rim, 0))
        face(x, z, colour(name, tone), True)
        face(x + 1, z, colour(rim, 1))
        face(x, z - 1, colour(rim, 1))


def paw(p, y, z, claw, tone=2):
    for x in (-2, 0, 1):
        p.put((x, y, z), colour(claw, tone))


# ============================================================================= WHITE TIGER
def tiger_body():
    p = Plant(MATURE, 1)
    mass(p, [(-18, 4.4, 2, 5), (-13, 6.2, 1.4, 7), (-6, 5.8, 0.6, 6.4), (2, 5.2, 0.8, 5.6), (9, 5.8, 1.2, 6), (14, 4.8, 1.4, 5.2), (18, 3, 2, 3.4)], tiger_hide)
    return p


def tiger_head():
    """Broad, with a short muzzle; its neck goes back into the shoulders."""
    p = Plant(MATURE, 2)
    mass(p, [(-5, 4, 1, 4.2), (0, 4.8, 0, 5), (5, 5, -0.6, 5.6)], tiger_hide, 3)
    mass(p, [(-11, 4, 1.8, 3), (-8, 4.8, 2, 4), (-3, 4.6, 1.8, 4.2)], tiger_hide, 7)
    mass(p, [(-14, 2.6, 0.2, 1.8), (-12, 3, 0.4, 2.3), (-9, 3, 0.4, 2.6)], lambda x, y, z, up, s: (colour("tiger", 2.4 + 1.2 * up), False))
    mass(p, [(-13, 2, -2, 1), (-8, 2.6, -2, 1.6)], lambda x, y, z, up, s: (colour("tiger", 0.8 + up), False))      # its jaw
    for x in (-1, 0):
        p.put((x, -15, 1), colour("nose", 0.4))
        p.put((x, -14, 2), colour("tiger", 1.6))
        p.put((x, -15, 0), colour("stripe", 0))
        for y in (-9, -7, -5):                                                              # the marks of its brow
            p.put((x, y, 5 + (y > -8)), colour("stripe", 0))
    for x in range(-3, 3):
        p.put((x, -14, -1), colour("stripe", 0))                                            # its mouth
    for s in (-1, 1):
        p.put((s * 2 - (s < 0), -15, -1), colour("horn", 3))                                # fangs
        p.put((s * 2 - (s < 0), -15, -2), colour("horn", 2))
        for i in range(2):                                                                  # small round ears, laid back
            for h in range(2 - i):
                for y in (-4, -3):
                    p.put((s * (3 + i) - (s < 0), y, 5 + h), colour("stripe", 1))
        for i in range(5):                                                                  # its ruff, striped
            for d in range(3):
                p.put((s * (5 + (i in (1, 2, 3))) - (s < 0), -6 + d + i // 2, 2 - i), colour("stripe", 0.6) if d == 1 else colour("tiger", 2.6 - 0.3 * i))
        for y, z in ((-13, 0), (-12, 1), (-11, 0)):                                         # whisker spots
            p.put((s * 3 - (s < 0), y, z), colour("stripe", 2))
    eyes(p, 2, 3, "tiger_eye", 1)
    return p


def tiger_leg():
    p = Plant(MATURE, 3)
    limb(p, [(4, 2.4, 0.4, 4), (-3, 2.4, 0, 3), (-9, 2, 0.4, 2.2), (-13, 2, 0, 2.1), (-14, 2.4, -0.8, 3.2), (-15, 2.4, -0.8, 3.2)], tiger_hide, 5)
    paw(p, -5, -15, "stripe")
    return p


def tiger_hind():
    p = Plant(MATURE, 23)
    limb(p, [(4, 2.6, -0.4, 5), (-2, 2.4, -0.8, 4), (-7, 1.9, 0.8, 2.4), (-9, 1.7, 2.2, 1.8), (-13, 1.7, 1.2, 1.7), (-14, 2.3, 0, 3), (-15, 2.3, 0, 3)], tiger_hide, 6)
    paw(p, -4, -15, "stripe")
    return p


def tiger_tail():
    p = Plant(MATURE, 4)
    for y in range(6):
        for x in (-1, 0):
            for z in (-1, 0):
                p.put((x, y, z), colour("stripe", 1) if y in (4, 5) else colour("tiger", 2.6 + 0.8 * z))
    return p


# ============================================================================= FROST WOLF
def shard(p, a, b, thick=1.2):
    """A crystal of ice."""
    for i in range(13):
        t = i / 12
        q = [a[k] + (b[k] - a[k]) * t for k in range(3)]
        r = thick * (1 - t)
        for dx in (-0.5, 0.5):
            for dy in (-0.5, 0.5):
                p.put((q[0] + dx * r, q[1] + dy * r, q[2]), colour("frost", 0.8 + 2.6 * t), True)


def wolf_body():
    p = Plant(MATURE, 5)
    mass(p, [(-15, 3.8, 1.6, 4.6), (-10, 5, 0.4, 6.4), (-4, 4.6, 0.4, 5.6), (3, 3.6, 1.6, 3.8), (9, 4.2, 1.4, 4.4), (14, 2.8, 1.8, 3.2)], wolf_hide, 1, 2.2)
    for x, y, h in ((0, -12, 5), (-3, -10, 4), (2, -9, 5), (-1, -6, 5), (3, -5, 3), (-3, -3, 3), (0, -1, 4), (1, 4, 3), (-1, 8, 2)):
        shard(p, (x, y, 4), (x * 1.4, y + 4, 5 + h))
    return p


def wolf_head():
    p = Plant(MATURE, 6)
    mass(p, [(-5, 3.2, 2.4, 3.6), (0, 4.2, 0.6, 4.8), (5, 4.6, -0.8, 5.6)], wolf_hide, 2, 2.2)
    mass(p, [(-10, 2.6, 2.6, 2.4), (-7, 3.6, 3, 3.2), (-3, 3.4, 2.8, 3.4)], wolf_hide, 3, 2.3)
    mass(p, [(-17, 1.3, 1.2, 1.3), (-13, 1.7, 1.4, 1.7), (-9, 2.2, 1.8, 2.2)], wolf_hide, 4)
    for x in (-1, 0):
        p.put((x, -18, 1), colour("stripe", 0))
        p.put((x, -17, 0), colour("stripe", 1))
    for s in (-1, 1):
        for h in range(4):                                                                  # ears, back and sharp
            for w in range(2 - h // 2):
                p.put((s * (2 + w) - (s < 0), -4 + h // 2, 6 + h), colour("wolf", 0.6 + 0.5 * w))
                p.put((s * (2 + w) - (s < 0), -5 + h // 2, 5 + h), colour("wolf", 1.4))
        p.put((s * 1 - (s < 0), -16, -1), colour("horn", 3))
        for a, b in (((4, -2, 1), (6, 4, -1)), ((4, 0, 3), (6, 6, 4)), ((3, -1, -2), (4, 5, -5))):       # its ruff
            shard(p, [s * a[0], *a[1:]], [s * b[0], *b[1:]], 1.3)
    eyes(p, 1, 3, "frost", 2.4)
    return p


def wolf_leg():
    p = Plant(MATURE, 7)
    limb(p, [(4, 1.8, 0.4, 3.4), (-3, 1.7, 0.2, 2.3), (-9, 1.3, 0.6, 1.5), (-14, 1.2, 0.4, 1.4), (-15, 1.8, -0.6, 2.4), (-16, 1.8, -0.6, 2.4)], wolf_hide, 4)
    for x in (-2, 1):
        p.put((x, -4, -16), colour("frost", 2), True)
    return p


def wolf_hind():
    p = Plant(MATURE, 24)
    limb(p, [(4, 1.9, -0.4, 4), (-3, 1.8, -0.8, 3), (-7, 1.4, 1, 2), (-10, 1.2, 2.4, 1.5), (-14, 1.2, 1.4, 1.3), (-15, 1.7, 0.2, 2.3), (-16, 1.7, 0.2, 2.3)], wolf_hide, 6)
    for x in (-2, 1):
        p.put((x, -3, -16), colour("frost", 2), True)
    return p


def wolf_tail():
    p = Plant(MATURE, 8)
    mass(p, [(0, 1.6, 0, 1.6), (3, 2.2, 0, 2.2), (6, 1.7, 0, 1.7)], wolf_hide, 5, 2)
    return p


# ============================================================================= THUNDER QILIN
def qilin_body():
    p = Plant(MATURE, 9)
    mass(p, [(-15, 3.4, 2.6, 4.4), (-10, 4.6, 1.4, 5.8), (-3, 4.2, 1, 5), (4, 3.8, 1.4, 4.4), (10, 4.4, 1.6, 4.8), (15, 2.8, 2, 3.4)], qilin_hide, 1, 2.3)
    for y in range(-15, 15):                                                                # the crest of its back
        top = max(k[2] for k in p.v if k[0] == 0 and k[1] == y)
        for h in range(1 + (y % 3 == 0)):
            for x in (-1, 0):
                p.put((x, y + h, top + 1 + h), colour("mane", 1 + 1.4 * h), True)
    return p


def qilin_head():
    """A long neck, then the head of a dragon."""
    p = Plant(MATURE, 10)
    for i in range(30):
        t = i / 29
        p.ball((0, 3 - 9 * t, -1 + 14 * t), 4 - 1.6 * t, "qilin", 1.5 + 0.7 * t, grain=0.8)
    mass(p, [(-19, 1.4, 11.4, 1.3), (-14, 1.8, 12.2, 1.9), (-11, 2.6, 13, 2.6), (-7, 2.4, 13.2, 2.6), (-4, 1.8, 13, 2)], qilin_hide, 2, 2.3)
    for i in range(30):                                                                     # mane
        t = i / 29
        for h in range(4):
            for x in (-1, 0):
                p.put((x, 6.4 - 8.4 * t + h * 0.8, 3 + 12 * t + h * 0.3), colour("mane", 0.4 + 0.8 * h + 0.6 * blotch(x, i, h, 1.4)), h == 3)
    for s in (-1, 1):
        for a, b in (((2, -6, 15), (4, 0, 19)), ((3, -3, 17), (5, -5, 20)), ((4, 0, 19), (5, 5, 22))):      # antlers, swept back
            for i in range(10):
                t = i / 9
                p.put((s * (a[0] + (b[0] - a[0]) * t) - (s < 0), a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t),
                      colour("mane", 0.6 + 2.6 * t), True)
        for i in range(8):                                                                  # whiskers
            p.put((s * (2 + i * 0.4) - (s < 0), -17 + i, 11 - i * 0.6), colour("mane", 0.8 + 0.3 * i), True)
        for i in range(3):
            p.put((s * (2 + i * 0.7) - (s < 0), -5 + i, 14), colour("qilin", 3.2))
        p.put((s * 1 - (s < 0), -19, 12), colour("qilin", 0))
    eyes(p, 1, 14, "mane", 2.6)
    return p


def hoof(p, y):
    for x in (-2, -1, 0, 1):
        for k in (-2, -1, 0, 1):
            p.put((x, y + k, -18), colour("mane", 0.6))
    for z in range(-15, -8):                                                                # the feather of its heel
        for x in (-1, 0):
            p.put((x, y + 2 + (z > -13) * (z > -11), z), colour("mane", 0.6 + (z + 15) * 0.4), True)


def qilin_leg():
    p = Plant(MATURE, 11)
    limb(p, [(4, 1.8, 0.2, 3.2), (-4, 1.5, 0, 2), (-9, 1.2, 0, 1.5), (-15, 1.1, 0.2, 1.2), (-17, 1.6, 0, 1.7), (-18, 1.7, 0, 1.8)], qilin_hide, 4)
    hoof(p, 0)
    return p


def qilin_hind():
    p = Plant(MATURE, 25)
    limb(p, [(4, 2, -0.4, 3.8), (-4, 1.7, -0.6, 2.8), (-8, 1.3, 1, 1.8), (-11, 1.1, 2, 1.4), (-15, 1.1, 1, 1.2), (-17, 1.6, 0, 1.7), (-18, 1.7, 0, 1.8)], qilin_hide, 6)
    hoof(p, 0)
    return p


def qilin_tail():
    p = Plant(MATURE, 12)
    mass(p, [(0, 1.4, 0, 1.4), (6, 1.3, 0, 1.3)], qilin_hide, 5, 2)
    for y in range(6):
        for h in range(1 + (y % 2)):
            p.put((-1, y, 1 + h), colour("mane", 2 + h), True)
            p.put((0, y, 1 + h), colour("mane", 2 + h), True)
    return p


# ============================================================================= EMBER LION
def lion_body():
    p = Plant(MATURE, 13)
    mass(p, [(-18, 5, 2, 5.6), (-12, 7, 1.4, 7.8), (-5, 6.2, 0.8, 6.8), (3, 5.2, 1, 5.6), (10, 5.8, 1.2, 6), (15, 4.6, 1.4, 5), (18, 3, 1.8, 3.4)], lion_hide, 1)
    for i, y in enumerate(range(-10, 15, 4)):                                               # plates along its back
        top = max(k[2] for k in p.v if k[0] == 0 and k[1] == y)
        for h in range(3 - (i > 3)):
            for x in range(-2 + h, 2 - h):
                p.put((x, y + h, top + 1 + h), colour("basalt", 3 + 0.6 * h))
                p.put((x, y + 1 + h, top + h), colour("basalt", 2.4))
    return p


def lion_head():
    p = Plant(MATURE, 14)
    mass(p, [(-4, 4, 1, 4.2), (5, 5.4, -0.6, 6)], lion_hide, 6)
    for s in range(30):                                                                     # a mane of flames, blown back
        a = 2 * math.pi * s / 30
        reach = 8 + 1.8 * math.sin(s * 2.4)
        for i in range(18):
            t = i / 17
            r = 3 + (reach - 3) * t
            for d in (0, 1, 2):
                p.put((r * math.cos(a), -2 + 7 * t + d, 0.6 + r * math.sin(a)), colour("lava", 2.6 * (1 - t) + 0.6 * blotch(s, i, 0, 2) - 0.5 * d), True)
    mass(p, [(-10, 3.4, 1.8, 3), (-7, 4.2, 2, 3.8), (-2, 4, 1.8, 3.8)], lion_hide, 3)
    mass(p, [(-15, 2.2, 0, 1.9), (-11, 2.8, 0.4, 2.4), (-8, 2.8, 0.6, 2.6)], lambda x, y, z, up, s: (colour("basalt", 2.4 + 0.9 * up), False))
    for x in range(-2, 2):
        p.put((x, -15, -1), colour("lava", 1.6), True)                                      # fire between its teeth
    for x in (-1, 0):
        p.put((x, -15, 1), colour("basalt", 0))
    for s in (-1, 1):
        for i in range(2):
            p.put((s * 2 - (s < 0), -14, -2 - i), colour("horn", 3 - i))
        for i in range(9):                                                                  # horns, curved back
            t = i / 8
            for d in (0, 1):
                p.put((s * (3 + 2.4 * math.sin(2 * t)) - (s < 0), -6 + 7 * t + d * (1 - t), 5 + 4 * math.sin(2.2 * t)), colour("horn", 0.2 + 2.6 * t))
    eyes(p, 2, 3, "lava", 2.2, "basalt")
    return p


def lion_leg():
    p = Plant(MATURE, 15)
    limb(p, [(4, 2.8, 0.4, 4.6), (-3, 2.7, 0, 3.4), (-9, 2.2, 0.4, 2.5), (-13, 2.2, 0, 2.3), (-14, 2.6, -0.8, 3.4), (-15, 2.6, -0.8, 3.4)], lion_hide, 4)
    paw(p, -5, -15, "lava", 1)
    return p


def lion_hind():
    p = Plant(MATURE, 26)
    limb(p, [(4, 2.6, -0.4, 5), (-2, 2.4, -0.8, 4), (-7, 2, 0.8, 2.5), (-9, 1.8, 2.2, 1.9), (-13, 1.8, 1.2, 1.8), (-14, 2.4, 0, 3), (-15, 2.4, 0, 3)], lion_hide, 6)
    paw(p, -4, -15, "lava", 1)
    return p


def lion_tail():
    p = Plant(MATURE, 16)
    mass(p, [(0, 1.4, 0, 1.4), (6, 1.3, 0, 1.3)], lion_hide, 5, 2)
    return p


def lion_tuft():
    p = Plant(MATURE, 17)
    for i in range(40):
        a, t = i * 2.4, i / 39
        r = 2.4 * math.sin(math.pi * min(1, 0.2 + 0.8 * t))
        p.put((r * math.cos(a), 7 * t, r * math.sin(a)), colour("lava", 3.4 - 2.6 * t), True)
        p.put((0.5 * r * math.cos(a), 7 * t, 0.5 * r * math.sin(a)), colour("lava", 3.8 - 2 * t), True)
    return p


# ============================================================================= JADE SERPENT
def scales(x, y, z, up, seed):
    if up < -0.35:
        return colour("belly", 1.6 + 0.8 * (y % 2)), False
    return colour("jade_scale", 2 + 1.1 * up + (0.8 if (x + y + z) % 3 == 0 else 0) + 0.4 * blotch(x, y, z, 1.5, seed)), False


def snake_ring(half, y0, y1, fins, seed):
    p = Plant(MATURE, seed)
    mass(p, [(y0, half, half, half), (y1, half, half, half)], scales, seed, 2.3)
    if fins:
        top = int(2 * half)
        for y, h in ((-1, 2), (0, 3), (1, 1)):
            for k in range(h):
                for x in (-1, 0):
                    p.put((x, y, top + k), colour("mane", 1 + k), True)
    return p


def snake_neck():
    return snake_ring(3.4, -3, 3, True, 18)


def snake_body():
    return snake_ring(4.4, -3, 3, True, 19)


def snake_thin():
    return snake_ring(3, -3, 3, False, 20)


def snake_tip():
    p = Plant(MATURE, 21)
    mass(p, [(-3, 2.4, 2.4, 2.4), (12, 0.7, 0.9, 0.7)], scales, 21, 2.2)
    return p


def snake_head():
    """Flat and long, wide at the jaws."""
    p = Plant(MATURE, 22)
    mass(p, [(-13, 1.8, 2, 1.4), (-9, 2.6, 2.6, 2), (-5, 4, 3.2, 2.7), (-1, 4, 3.4, 3), (4, 3.4, 3.4, 3.4)], scales, 22, 2.3)
    for s in (-1, 1):
        for i in range(10):                                                                 # horns, swept back
            for d in (0, 1):
                p.put((s * (2 + i * 0.25) - (s < 0), -3 + i + d, 6 + i * 0.35), colour("horn", 0.2 + 0.3 * i))
        for i in range(2):
            p.put((s * 2 - (s < 0), -12, -i), colour("horn", 3 - i))                        # fangs
        for i in range(5):                                                                  # fins of its cheeks
            for k in range(3 - i // 2):
                p.put((s * (4 + i * 0.5) - (s < 0), -1 + i, 2 + k), colour("mane", 0.4 + 0.5 * i), True)
        p.put((s * 1 - (s < 0), -13, 3), colour("jade_scale", 0))
    for i in range(5):                                                                      # its tongue
        for s in (-1, 1):
            p.put(((i > 2) * s * (i - 2) - (s < 0), -14 - i, 1), colour("nose", 0.4))
    eyes(p, 2, 4, "mane", 2.4, "jade_scale")
    return p


PARTS = {f.__name__: f for f in (tiger_body, tiger_head, tiger_leg, tiger_hind, tiger_tail, wolf_body, wolf_head, wolf_leg, wolf_hind, wolf_tail,
                                 qilin_body, qilin_head, qilin_leg, qilin_hind, qilin_tail, lion_body, lion_head, lion_leg, lion_hind, lion_tail, lion_tuft,
                                 snake_head, snake_neck, snake_body, snake_thin, snake_tip)}


# legs, front and hind: how long, how far from the middle in x, where in y; then where the neck and the tail are
FRAMES = {"tiger": (15, 3.5, -12, 12, 3, 17), "wolf": (16, 3, -10, 10, 3, 13), "qilin": (18, 3, -10, 11, 3, 14), "lion": (15, 4, -12, 12, 3, 17)}


def look(path):
    beasts = []
    for name, (tall, wide, front, hind, neck, back) in FRAMES.items():
        part = {k: PARTS[f"{name}_{k}"]() for k in ("body", "head", "leg", "hind", "tail")}
        parts = [(part["body"], at(dz=tall + 4)), (part["head"], at(0, front - 6, tall + 4 + neck))]
        parts += [(part[k], at(x, y, tall)) for k, y in (("leg", front), ("hind", hind)) for x in (-wide, wide)]
        parts += [(part["tail"], at(0, back + 5 * i, tall + 5 - 3 * i)) for i in range(3)]
        if name == "lion":
            parts += [(PARTS["lion_tuft"](), at(0, back + 14, tall - 4))]
        beasts.append(parts)
    snake = [(snake_head(), at(0, -15, 8)), (snake_neck(), at(0, -9, 5))]
    snake += [(PARTS[n](), at(round(4 * math.sin(i)), -4 + 5 * i)) for i, n in enumerate(("snake_neck", "snake_body", "snake_body", "snake_body", "snake_thin", "snake_tip"))]
    beasts.append(snake)
    sheet = Image.new("RGBA", (3 * 700, 2 * 700), (58, 66, 52, 255))
    for i, parts in enumerate(beasts):
        sheet.alpha_composite(picture_of(merged(*parts), 10, 15, (70, 70), (32, 52)), (i % 3 * 700, i // 3 * 700))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
