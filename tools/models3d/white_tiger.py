"""
The White Tiger of autumn, in Minecraft's own pixels: one mesh for each part, put together and moved by TigerPainter. The tiger
that guards the herbs (spirit_beasts.py) comes from its line.

    python tools/models3d/white_tiger.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. Its body bends in its middle, at the origin of its two halves. Its
armour is made of shells that go over the flesh, for it to lose them.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from spirit_beasts import limb, mass
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour

PALETTES.update({
    "snow": ("#7c7f8c", "#a9acb8", "#d0d2da", "#ecebea", "#fbfaf4", "#ffffff"),
    "ink": ("#0d0f18", "#1b1e2b", "#2f3345", "#4a5068"),
    "steel": ("#2b3040", "#4b5468", "#7a869c", "#aab7c9", "#d6e0ea", "#f8fcff"),
    "gilt": ("#6e430c", "#a96f14", "#e0a427", "#ffd76a", "#fff3c0"),
    "gold_eye": ("#ff9d1c", "#ffd84a", "#fffbd0"),
    "gum": ("#5a1f2a", "#8f3a44", "#c2636a", "#e79a98"),
    "ivory": ("#a89c80", "#d8ceb0", "#f4eeda", "#ffffff"),
    "silk": ("#6b1220", "#a31d2b", "#d8393a", "#f27058"),
})


def fur(x, y, z, up, seed):
    """White, with stripes that part in two on the way down; its belly is a little grey."""
    side = abs(x + 0.5)
    wave = math.sin(0.72 * y + 0.22 * side + 1.7 * blotch(x, y, z, 6, seed))
    if up > -0.5 and wave > 0.66 - 0.10 * (up > 0.4) and blotch(x, y, z, 3, seed + 4) < 0.62:
        return colour("ink", 0.8 + 1.1 * (wave < 0.78) + 0.5 * blotch(x, y, z, 1.5)), False
    tuft = 0.5 * ((y + (z % 2)) % 3 == 0)
    return colour("snow", 3.1 + 1.2 * up + 0.6 * blotch(x, y, z, 1.8) - tuft), False


CHEST = [(-24, 6, 5, 7), (-18, 8.6, 3, 10), (-10, 9.4, 1.6, 10.4), (-2, 8.2, 0.8, 9), (2, 7.6, 0.8, 8.2)]
RUMP = [(-2, 7.6, 0.8, 8.2), (6, 7.4, 1, 7.8), (14, 8.4, 1.8, 8.8), (20, 7.4, 2, 8), (25, 4.6, 2.6, 5)]


def white_chest():
    p = Plant(MATURE, 1)
    mass(p, CHEST, fur, 1)
    for i in range(26):                                                                     # the fur of its chest hangs
        a = p.random.uniform(-1, 1)
        x, y = 6.5 * a, -20 + 9 * p.random.random()
        for d in range(4 + int(3 * (1 - abs(a)))):
            p.put((x, y + d * 0.4, -6 - d), colour("snow", 3.4 - 0.4 * d + p.random.random()))
    return p


def white_rump():
    p = Plant(MATURE, 2)
    mass(p, RUMP, fur, 2)
    return p


def outer(p, y, z, s):
    """The cell of its flesh that is the farthest on this side."""
    row = [x for (x, b, c) in p.v if (b, c) == (y, z)]
    return (max(row) if s > 0 else min(row)) if row else None


def top(p, x, y):
    return max((z for (a, b, z) in p.v if (a, b) == (x, y)), default=8)


def white_head():
    """Broad, with a short muzzle and heavy cheeks."""
    p = Plant(MATURE, 3)
    mass(p, [(-6, 7.6, 1, 8), (2, 7.6, -0.4, 8.4), (8, 7, -1.6, 7.6)], fur, 3)              # its neck
    mass(p, [(-18, 6.6, 3.4, 5), (-14, 8.6, 3.6, 7), (-8, 9.4, 3, 8), (-3, 8, 2, 7.4)], fur, 7, 2.3)
    muzzle = lambda x, y, z, up, s: (colour("snow", 3.4 + 1.3 * up + 0.4 * blotch(x, y, z, 1.5)), False)
    mass(p, [(-23, 4.4, 0.8, 2.8), (-20, 5.4, 1.2, 3.6), (-14, 5.8, 1.8, 4.4)], muzzle, 0, 2.6)
    for y in range(-22, -15):                                                               # the bridge of its nose
        for x in (-2, -1, 0, 1):
            p.put((x, y, top(p, x, y) if y > -20 else 4), colour("snow", 4.6 - 0.8 * (x in (-2, 1))))
    for x in range(-2, 2):
        p.put((x, -24, 3), colour("gum", 2.2))
    for x in (-1, 0):
        p.put((x, -24, 2), colour("gum", 1))
        for z in (0, 1):
            p.put((x, -24, z), colour("ink", 0.6))
    for row, (y, half) in enumerate(((-15, 2), (-13, 3), (-11, 3), (-9, 2))):               # the sign of a king on its brow
        for x in range(-half, half):
            p.put((x, y, top(p, x, y)), colour("ink", 0.5))
    for y in range(-15, -8):
        for x in (-1, 0):
            p.put((x, y, top(p, x, y)), colour("ink", 0.5))
    for s in (-1, 1):
        m = lambda x: s * x - (s < 0)
        for i in range(6):                                                                  # its fangs
            for y in (-22, -21) if i < 4 else (-22,):
                p.put((m(3), y, -1 - i), colour("ivory", 3 - 0.35 * i - (y == -21)))
        dark = [(y, z) for y in range(-19, -12) for z in range(3, 9) if abs((y + 16) * 0.55 - (z - 5.6) * 1.1) < 1.9 and abs(y + 16) < 3.6]
        light = [(-18, 4, 1), (-17, 4, 2), (-17, 5, 2), (-16, 5, 2), (-15, 5, 1), (-16, 6, 1), (-15, 6, 0), (-14, 6, 0)]
        ends = {(y, z): outer(p, y, z, s) for y, z in dark + [q[:2] for q in light]}
        for (y, z) in dark:                                                                 # slanted eyes that glow, in a dark line
            if ends[y, z] is not None:
                for d in (0, 1):
                    p.put((ends[y, z] - s * d, y, z), colour("ink", 0.3))
        for y, z, c in light:
            if ends[y, z] is not None:
                p.put((ends[y, z], y, z), colour("gold_eye", c), True)
                p.put((ends[y, z] + s * 0, y - 1, z), colour("gold_eye", c), True) if (y - 1, z) not in ends else None
        for h in range(6):                                                                  # round ears
            for w in range(-3, 4):
                if abs(w) + max(0, h - 3) * 1.1 <= 3.2:
                    for y in (-7, -6):
                        front = y == -7 and abs(w) < 2 and h < 4
                        p.put((m(6.5 + w * 0.9 + h * 0.3), y + h * 0.3, 8.6 + h), colour("gum", 1.2 + 0.3 * h) if front else colour("ink", 0.8) if abs(w) < 3 and h < 5 else colour("snow", 4))
        for i in range(17):                                                                 # its ruff
            a = math.radians(30 - 9 * i)
            for d in range(7 - abs(i - 8) // 3):
                r = 8 + d
                tone = colour("ink", 0.8) if i % 4 == 1 and 0 < d < 5 else colour("snow", 4.6 - 0.35 * d - (i % 2) * 0.5)
                for w in (0, 1, 2):
                    p.put((m(r * math.cos(a)), -8 + d * 0.9 + w, 2 + r * math.sin(a)), tone)
        for y, z in ((-21, 0), (-20, 1), (-19, 0), (-18, 1)):
            e = outer(p, y, z, s)
            if e is not None:
                p.put((e, y, z), colour("ink", 2))
        for i, z in enumerate((0, 1)):                                                      # whiskers
            for d in range(8):
                p.put((m(5.5 + d), -20 + d * 0.6 + i, z - (d * d) // 22 + i), colour("ivory", 3))
    return p


def white_jaw():
    p = Plant(MATURE, 4)
    chin = lambda x, y, z, up, s: (colour("gum", 1.2) if up > 0.4 else colour("snow", 2.6 + up), False)
    mass(p, [(-11, 3.4, -1.4, 1.5), (-7, 4.4, -1.4, 2), (0, 5.4, -0.8, 2.6)], chin, 0, 3)
    for s in (-1, 1):
        for i in range(3):
            p.put((s * 2 - (s < 0), -11, i), colour("ivory", 3 - 0.5 * (2 - i)))
        for y in (-10, -8, -6):
            p.put((s * 4 - (s < 0), y, 1), colour("ivory", 2))
    return p


def foot(p, y, z):
    for s in (-4, -2, 2, 4):
        for h in range(4):
            for d in range(4):
                if h + d < 6:
                    p.put((s - (s > 0) * 0.5 - 0.5, y - d, z + h), colour("snow", 3.4 + 0.4 * h - (d == 0)))
        for i in range(4):                                                                  # claws of steel
            p.put((s - (s > 0) * 0.5 - 0.5, y - 4 - i, z + 1.4 - i * 0.6), colour("steel", 3 + 0.6 * i))


def white_arm():
    p = Plant(MATURE, 5)
    limb(p, [(9, 4, 0.6, 7.6), (2, 4.8, 0, 6.8), (-6, 4.4, 0.6, 5.2), (-14, 3.6, 1, 4)], fur, 5)
    return p


def white_forearm():
    p = Plant(MATURE, 6)
    limb(p, [(2, 3.6, 0, 4), (-6, 3.4, -0.4, 3.6), (-11, 3.4, -0.4, 3.6), (-12, 4.2, -1.4, 4.8), (-16, 4.6, -1.6, 5.2)], fur, 6)
    foot(p, -6, -16)
    return p


def white_thigh():
    p = Plant(MATURE, 7)
    limb(p, [(8, 4, 0, 8), (1, 4.8, -0.6, 7.6), (-6, 4.4, 0, 6), (-12, 3.4, 2, 4)], fur, 7)
    return p


def white_shank():
    p = Plant(MATURE, 8)
    limb(p, [(2, 3.4, 0, 4), (-3, 3, 1.4, 3.2), (-10, 3, 0.4, 3), (-13, 4, -1.2, 4.4), (-17, 4.4, -1.4, 5)], fur, 8)
    foot(p, -5, -17)
    return p


def white_tail():
    p = Plant(MATURE, 9)
    for y in range(8):
        for x in range(-2, 2):
            for z in range(-2, 2):
                if not (x in (-2, 1) and z in (-2, 1)):
                    p.put((x, y, z), colour("ink", 1 + 0.4 * z) if y in (5, 6) else colour("snow", 3.6 + 0.6 * z))
    return p


def white_tuft():
    p = Plant(MATURE, 10)
    mass(p, [(0, 2, 0, 2), (4, 3.4, 0, 3.4), (9, 2.6, 0, 2.6), (14, 0.8, 0, 0.8)],
         lambda x, y, z, up, s: (colour("ink", 0.6 + 0.7 * up + 0.5 * blotch(x, y, z, 1.5)) if y > 5 else colour("snow", 3.6 + up), False))
    return p


# ============================================================================= ITS ARMOUR
def plates(seed, low=-0.25, every=6):
    """Bands of steel that overlap, edged with gold, over its back and its sides."""
    def hide(x, y, z, up, s):
        row = y % every
        if row == 0:
            return colour("gilt", 2.2 + 1.2 * up), False
        if abs(x + 0.5) < 1 and row in (2, 3, 4):
            return colour("gold_eye", 1), True
        rivet = row == 3 and abs(x + 0.5) > 5 and z % 4 == 0
        return (colour("gilt", 3) if rivet else colour("steel", 1.4 + 1.6 * up + 0.35 * row + 0.4 * blotch(x, y, z, 2, seed))), False
    return hide, low


def shell(p, rows, seed, low=-0.25, out=1.3):
    hide, low = plates(seed, low)
    whole = Plant(MATURE, seed)
    mass(whole, [(y, w + out, c + 0.3, h + out) for y, w, c, h in rows], hide, seed)
    inner = Plant(MATURE, seed)
    mass(inner, [(y, w + out - 1.2, c + 0.3, h + out - 1.2) for y, w, c, h in rows], hide, seed)
    middle = {}
    for y, w, c, h in rows:
        middle[y] = (c, h)
    ys = sorted(middle)
    for cells, glow in ((whole.v, False), (whole.glow, True)):
        for (x, y, z), c in cells.items():
            a = max((k for k in ys if k <= y), default=ys[0])
            if (x, y, z) not in inner.v and (x, y, z) not in inner.glow and (z - middle[a][0]) / middle[a][1] > low:
                p.put((x, y, z), c, glow)


def white_mail_chest():
    p = Plant(MATURE, 11)
    shell(p, CHEST[1:], 11)
    return p


def white_mail_rump():
    p = Plant(MATURE, 12)
    shell(p, RUMP[:4], 12)
    return p


def white_mask():
    """Over its brow, with a crest of three blades one behind the other."""
    p = Plant(MATURE, 13)
    for y in range(-19, 0):
        half = 6.6 if y > -11 else 3 + 0.45 * (y + 19)
        for x in range(-math.ceil(half), math.ceil(half)):
            if abs(x + 0.5) <= half:
                z = 11.6 - 0.055 * (x + 0.5) ** 2 - (0.6 * (-12 - y) if y < -12 else 0) - (0.35 * (y + 5) if y > -5 else 0)
                edge = abs(x + 0.5) > half - 1 or y in (-19, -1)
                gem = x in (-1, 0) and y in (-15, -14, -13)
                p.put((x, y, z), colour("gold_eye", 1) if gem else colour("gilt", 2.8) if edge else colour("steel", 3 + 0.6 * blotch(x, y, 0, 2)), gem)
    for i in range(3):
        tall = 11 - 1.6 * i
        for h in range(int(tall * 2)):
            f = h / (tall * 2)
            length = 6 * (1 - f) ** 0.8
            for d in range(int(length) + 1):
                y = -12 + 5 * i + 7 * f * f + d
                for x in (-1, 0):
                    p.put((x, y, 11 + tall * f), colour("steel", 5) if d == 0 else colour("gilt", 2.4) if h < 2 else colour("steel", 1.8 + 2.2 * f + 0.4 * (x == 0)))
    return p


def white_guard():
    """On its shoulder; that of the side of +x."""
    p = Plant(MATURE, 14)
    for k in range(3):
        for y in range(-8, 9):
            for z in range(-3, 8):
                r = math.hypot(y / 8, (z - 2) / 6)
                if r <= 1:
                    edge = r > 0.80
                    p.put((4 + 2 * math.sqrt(1 - r * r) + k * 1.2, y * 0.9, z - k * 5 + 4), colour("gilt", 2 + 0.25 * z) if edge else colour("steel", 2.2 + 0.25 * z + 0.4 * blotch(0, y, z, 2)))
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
    parts = [(white_chest(), at()), (white_rump(), at()), (white_head(), at(0, -24, 6)), (white_jaw(), at(0, -35, 5)), ]
    for m in (False, True):
        s = -1 if m else 1
        parts += [(white_arm(), at(6 * s, -13, -4, m)), (white_forearm(), at(6 * s, -12, -18, m)), (white_thigh(), at(5 * s, 15, -4, m)), (white_shank(), at(5 * s, 17, -16, m))]
        if armoured:
            parts += [(white_guard(), at(6 * s, -13, -4, m))]
    parts += [(white_tail(), at(0, 24 + 8 * i, 4 + i)) for i in range(4)] + [(white_tuft(), at(0, 56, 8))]
    if armoured:
        parts += [(white_mail_chest(), at()), (white_mail_rump(), at()), (white_mask(), at(0, -24, 6))]
    return merged(*parts)


def look(path):
    sheet = Image.new("RGBA", (1800, 1500), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(whole(True), 8, 20, (112, 90), (50, 45)), (0, 0))
    sheet.alpha_composite(picture_of(whole(False), 8, 20, (112, 90), (50, 45)), (900, 0))
    sheet.alpha_composite(picture_of(merged((white_head(), at()), (white_jaw(), at(0, -11, -1))), 14, 15, (52, 46), (26, 22)), (0, 760))
    sheet.alpha_composite(picture_of(merged((white_head(), at()), (white_jaw(), at(0, -11, -1)), (white_mask(), at())), 14, 15, (52, 52), (26, 22)), (720, 740))
    sheet.alpha_composite(picture_of(white_blade(), 9, 10, (30, 74), (14, 64)), (1500, 800))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
