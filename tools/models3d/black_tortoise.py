"""
The Black Tortoise of winter, in Minecraft's own pixels: one mesh for each part, put together and moved by TortoisePainter. It is an
island: its round shell goes up in steps one can climb, to a peak where a serpent of ice is coiled.

    python tools/models3d/black_tortoise.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. The origin of the shell is under its middle. RADII and STEP are those of
TortoiseSettings.STEPS, on which people walk: 8 pixels to a block.
"""
import math
import sys

from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from spirit_beasts import mass
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour
from flesh import Flesh, tuft

PALETTES.update({
    "night": ("#070a12", "#0f1722", "#192735", "#273d4a", "#3b5a63", "#5a8482", "#8ab5a8"),
    "snow": ("#8ea3bd", "#b4c7dc", "#d5e3f0", "#ebf3fa", "#fafdff", "#ffffff"),
    "moss": ("#16302b", "#22493d", "#336552", "#4c856a", "#75a988"),
    "rock": ("#1b2029", "#2b333f", "#414c5a", "#5e6c7b", "#8593a1", "#b2bfcb"),
    "ice": ("#2d6f9f", "#4c9fcb", "#7fcbe8", "#b4e8f7", "#e0f9ff", "#ffffff"),
    "rime": ("#3fd0e8", "#8ff2ff", "#e2fdff"),
    "bark": ("#1f1712", "#36281e", "#50402f", "#6d5943"),
    "needle": ("#0f2a2a", "#184039", "#24594b", "#3a7862"),
    "gum": ("#4a1826", "#8a3648", "#d0606c", "#eba9a6"),
    "amber": ("#ff8a2a", "#ffc04a", "#fff0b0"),
    "horn": ("#4b5a66", "#8496a0", "#c0ced2", "#f0f6f4"),
})

RADII = (56, 47, 38, 29)
STEP = 8
TOP = STEP * len(RADII)
PLATES = (18, 15, 12, 9)


def seam(angle, plates, shift=0.0):
    """How far from the edge of a plate of the shell, 0 to 0.5."""
    f = (angle / (2 * math.pi) * plates + shift) % 1
    return min(f, 1 - f)


def black_shell():
    p = Plant(MATURE, 1)
    for x in range(-60, 60):
        for y in range(-60, 60):
            r, a = math.hypot(x + 0.5, y + 0.5), math.atan2(y + 0.5, x + 0.5)
            rough = 0.7 * math.sin(a * 9) + 0.5 * math.sin(a * 23 + 1)
            if r < 53:                                                                      # its belly
                deep = 3.5 * max(0, 1 - (r / 53) ** 4)
                p.put((x, y, -deep), colour("horn", 0.4 + 0.5 * blotch(x, y, 0, 5) - 1.2 * (seam(a, 6) * r < 1.0 or abs(r - 26) < 0.8)))
            for k, radius in enumerate(RADII):
                foot = STEP * k
                inner = RADII[k + 1] - 2 if k < 3 else 0
                if r <= radius - 1:                                                         # full, for its inside to have no faces
                    for h in range(STEP - (r > inner)):
                        p.v.setdefault((x, y, foot + h), (0.1, 0.1, 0.1))
                for h in range(STEP):                                                       # the plates, that spread at their foot
                    edge = radius + rough + 2 * (h < 2)
                    if edge - 2.2 < r <= edge:
                        gap = seam(a, PLATES[k], 0.5 * (k % 2)) * 2 * math.pi * radius / PLATES[k]
                        if gap < 0.8:
                            p.put((x, y, foot + h), colour("rime", 0.4 + 0.12 * h), True)
                        else:
                            ring = (h + int(gap * 0.7)) % 3 == 0
                            p.put((x, y, foot + h), colour("night", 1.4 + 0.33 * h - 1.0 * ring + 0.5 * blotch(x, y, h, 3) + 0.6 * (gap < 2)))
                if inner < r <= radius + rough - 1.5:
                    gap = seam(a, PLATES[k], 0.5 * (k % 2)) * 2 * math.pi * r / PLATES[k]
                    lies = blotch(x, y, 0, 9, k) + 0.35 * blotch(x, y, 0, 3, k)
                    rim = radius + rough - r
                    if rim < 4:
                        tone = colour("night", 4.4 - 0.5 * rim + 0.6 * blotch(x, y, 0, 2))
                        p.put((x, y, foot + 7), colour("rime", 1) if gap < 0.6 else tone, gap < 0.6)
                    elif lies > -0.12:
                        p.put((x, y, foot + 7), colour("snow", 3.2 + 1.6 * lies + 0.5 * blotch(x, y, 0, 2) - 1.2 * (lies < 0)))
                    else:
                        p.put((x, y, foot + 7), colour("moss", 2 + 1.6 * blotch(x, y, 0, 2) + 0.4 * ((x + y) % 2)))
    return p


def tree(p, x, y, z, tall, wide, lean):
    """A pine bent by the wind, its clouds of needles under the snow."""
    path = lambda t: (x + lean * math.sin(t * 2.6) * 5, y + 2 * math.sin(t * 4), z + tall * t)
    for i in range(tall * 3):
        t = i / (tall * 3)
        q = path(t)
        thick = 1.6 * (1 - t) + 0.6
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                if math.hypot(dx, dy) <= thick:
                    p.put((q[0] + dx, q[1] + dy, q[2]), colour("bark", 1.4 + 0.7 * dx * 0.5 + (int(q[2]) % 3 == 0)))
    for t, side, size in ((0.45, 1, 0.8), (0.62, -1, 0.95), (0.80, 0.8, 0.8), (1.0, 0, 0.75)):
        cx, cy, cz = path(t)
        cx += side * wide * 0.8
        for n in range(8):
            q = path(t - 0.06)
            p.put((q[0] + (cx - q[0]) * n / 8, q[1] + (cy - q[1]) * n / 8, q[2] + 1), colour("bark", 2))
        w = wide * size
        for dx in range(-int(w) - 1, int(w) + 2):
            for dy in range(-int(w) - 1, int(w) + 2):
                r = math.hypot(dx, dy) / w + 0.18 * blotch(cx + dx, cy + dy, cz, 2)
                if r < 1:
                    high = 3.6 * math.sqrt(1 - r * r if r > 0 else 1)
                    for h in range(-1, int(high) + 1):
                        top = h >= int(high) - (r < 0.7)
                        p.put((cx + dx, cy + dy, cz + h), colour("snow", 3.4 + 0.9 * blotch(dx, dy, h, 2)) if top and h > 0 else colour("needle", 0.8 + 0.7 * h + (dx * 7 + dy * 3 + h) % 3 * 0.4))


def shard(p, x, y, z, tall, wide, lx, ly):
    for h in range(int(tall)):
        f = h / tall
        w = wide * min(1.0, (1 - f) * 1.7)
        for dx in range(-math.ceil(w), math.ceil(w) + 1):
            for dy in range(-math.ceil(w), math.ceil(w) + 1):
                if abs(dx) + abs(dy) * 0.8 <= w + 0.3:
                    lit = dx - dy > 0
                    p.put((x + dx + lx * h, y + dy + ly * h, z + h), colour("ice", 1 + 2.6 * f + 1.1 * lit + 0.4 * (dx == 0)), f > 0.75)


def black_garden():
    """What grows on its back: pines, a lantern that someone lit long ago, spikes of ice."""
    p = Plant(MATURE, 2)
    on = lambda degrees, r: (r * math.cos(math.radians(degrees)), r * math.sin(math.radians(degrees)))
    tree(p, *on(28, 33), 24, 30, 10, 1)
    tree(p, *on(205, 43), 16, 20, 7, -1)
    tree(p, *on(118, 42), 16, 14, 5, 1)
    lx, ly = (int(v) for v in on(318, 43))
    for h in range(18):
        wide = 3 if h < 2 or h == 9 else 1.4 if h < 9 else 2.4 if h < 13 else 4.4 - (h - 13) * 0.95
        for dx in range(-5, 6):
            for dy in range(-5, 6):
                if max(abs(dx), abs(dy)) <= wide:
                    flame = 9 < h < 13 and max(abs(dx), abs(dy)) >= 2 and (abs(dx) < 2 or abs(dy) < 2)
                    top = h > 13 and max(abs(dx), abs(dy)) > wide - 1.1
                    p.put((lx + dx, ly + dy, 16 + h), colour("amber", 0.6 + 0.6 * (h == 11)) if flame else colour("snow", 4) if top else colour("rock", 2.4 + 0.5 * dx * 0.4 + 0.1 * h), flame)
    for degrees, r, z, tall, wide, turn in ((265, 51, 8, 12, 2.6, 1), (272, 51, 8, 7, 2, -1), (155, 52, 8, 14, 3, -1), (163, 51, 8, 8, 2, 1), (60, 52, 8, 11, 2.6, 1),
                                            (340, 52, 8, 13, 2.6, 1), (348, 51, 8, 7, 2, -1), (240, 34, 24, 10, 2.4, 1), (80, 33, 24, 8, 2, -1), (180, 33, 24, 9, 2.2, 1)):
        x, y = on(degrees, r)
        shard(p, x, y, z, tall, wide, 0.16 * turn, 0.10)
    return p


def black_peak():
    p = Plant(MATURE, 3)
    for h in range(32):
        r = 9.4 * (1 - h / 32) ** 0.6 + 1.2
        for x in range(-14, 14):
            for y in range(-14, 14):
                far = math.hypot(x + 0.5, y + 0.5) + 1.6 * blotch(x, y, h, 4) + 0.8 * math.sin(3 * math.atan2(y, x) + h * 0.2)
                if r - 2.4 < far <= r or (h > 27 and far <= r):
                    ledge = (h + int(1.6 * blotch(x, y, 0, 5))) % 7 > 4
                    p.put((x, y, TOP + h), colour("snow", 3 + 0.05 * h + blotch(x, y, h, 2)) if h > 24 or ledge and far > r - 1.4 else colour("rock", 1.6 + 1.6 * blotch(x, y, h, 3) + 0.05 * h))
    return p


# ============================================================================= ITS HEAD AND LEGS
def hide(x, y, z, n, d):
    """Scales as large as stones, pale under it, with snow on what looks up."""
    if n[2] < -0.55:
        return "horn", 0.9 + 0.5 * blotch(x, y, z, 4) - 0.6 * (int(y) % 4 == 0)
    if n[2] > 0.72 and blotch(x, y, 0, 5) > 0.1:
        return "snow", 3 + blotch(x, y, 0, 3)
    a, b = (y if abs(n[1]) < 0.75 else x) / 4.6, (z if n[2] < 0.75 else x) / 4.2
    row = math.floor(b)
    u, v = (a + 0.5 * (row % 2)) % 1, b % 1
    edge = min(u, 1 - u) < 0.12 or v < 0.17
    return "night", 2.5 + 1.2 * n[2] + 0.7 * blotch(math.floor(a) * 7, row * 7, 0, 3) - 1.5 * edge + 0.7 * (v > 0.75)


def black_neck():
    p = Plant(MATURE, 4)
    Flesh(3).bone((0, 1, 0), (0, -11, 0), 9, 8.4).ball((0, -5, 1), (9.6, 5, 9)).paint(p, hide)
    return p


SKULL = (Flesh(3.5).ball((0, 0, 0.6), (9.6, 9, 9)).ball((0, -9, 2), (10.4, 9.5, 8.4)).both("ball", (6.4, -13, 7), (4.6, 7, 2.8), turn=-12).both("ball", (7.4, -4, -2), (4.4, 6, 5.4))
         .ball((0, -19, 0.6), (7, 7.5, 5.6)).ball((0, -26, 0.4), (4.4, 5, 4)))

# Its face from the side: from its snout backwards (y from -20), from its brow down (z from 6)
EYE = (
    ".kkkkkkkkk..",
    "kkeeeekkkkk.",
    ".kleppeek.k.",
    "..kleelk....",
    "...kkkk.....",
)


def black_head():
    """Of a tortoise and a dragon: a hooked beak, a heavy brow, antlers and a beard of ice."""
    p = Plant(MATURE, 5)
    cells, normals, far = SKULL.skin(0, 99)
    ends = {}
    for x, y, z in cells.tolist():
        ends[y, z] = max(ends.get((y, z), 0), x)
    for (x, y, z), n, d in zip(cells.tolist(), normals, far):
        if d < -3.5:
            p.put((x, y, z), (0.5, 0.5, 0.5))
            continue
        a = x if x >= 0 else -x - 1
        row, column = 6 - z, y + 20
        mark = EYE[row][column] if 0 <= row < len(EYE) and 0 <= column < len(EYE[0]) and ends[y, z] - a < 2 else "."
        if mark in "elp":
            p.put((x, y, z), colour("night", 0) if mark == "p" else colour("rime", 0.6 if mark == "l" else 1.8), mark != "p")
        elif mark == "k":
            p.put((x, y, z), colour("night", 0.2))
        elif y < -17 + 0.5 * abs(z):                                                        # its beak
            seam = z == -3 and y > -28
            nose = a == 2 and z == 2 and y < -27
            p.put((x, y, z), colour("night", 0) if nose or seam else colour("horn", 1.5 + 1.1 * n[2] + 0.5 * blotch(x, y, z, 4) + 0.5 * (a < 1 and n[2] > 0.3)))
        else:
            p.put((x, y, z), colour(*hide(x + 0.5, y + 0.5, z + 0.5, n, d)))
    Flesh(1).bone((0, -29, 0), (0, -30.5, -6), 2.8, 0.9).paint(p, lambda x, y, z, n, d: ("horn", 2 + n[2] + 0.12 * -z))
    ice = lambda x, y, z, n, d: ("ice", 1.4 + 1.2 * n[2] + 0.09 * z + 0.4 * blotch(x, y, z, 3), z > 24)
    antlers = Flesh(1)
    antlers.both("bone", (5, -4, 7), (9, 4, 16), 3, 2.3).both("bone", (9, 4, 16), (10, 13, 26), 2.3, 0.7).both("bone", (8, 2, 13.5), (15, 1, 20), 1.8, 0.6).both("bone", (9.4, 7, 19.5), (15, 12, 26), 1.6, 0.6)
    antlers.paint(p, ice)
    for s in (-1, 1):
        for y, z, long in ((-12, -5, 7), (-7, -6, 9), (-2, -6, 10), (3, -5, 9)):            # rime hangs under its cheeks
            tuft(p, (s * 7, y, z), (s * 0.12, 0.15, -1), long, 1.7, lambda t: ("ice", 1.8 + 2.8 * t))
        for i in range(4):                                                                  # spikes of its cheeks
            tuft(p, (s * 9.4, -3 + 3 * i, 1 - i), (s * 0.8, 1, 0.15), 6, 1.6, lambda t: ("horn", 0.8 + 2.4 * t))
    for i in range(4):                                                                      # a crest down its brow
        tuft(p, (-0.5, -13 + 5 * i, 9), (0, 0.8, 1), 5 + (i == 1), 1.5, lambda t: ("night", 3 + 3 * t))
    return p


def black_jaw():
    p = Plant(MATURE, 6)
    Flesh(2.5).ball((0, -3, -1.4), (7.6, 7, 3.4)).ball((0, -11, -1), (4.8, 7, 2.4)).paint(p, lambda x, y, z, n, d: ("ice", 0.4) if n[2] > 0.6 else ("horn", 1.4 + 0.9 * n[2] + 0.4 * blotch(x, y, z, 4)))
    for x, y, long, wide in ((0, -14, 13, 2.2), (3, -12, 11, 1.9), (0, -9, 16, 2.4), (4.6, -7, 11, 2), (2, -5, 13, 2)):                                      # its beard
        for s in (-1, 1) if x else (1,):
            tuft(p, (s * x - 0.5, y, -2.5), (s * 0.06, 0.28, -1), long, wide, lambda t: ("ice", 2 + 2.8 * t))
    return p


def black_leg():
    """A pillar, its shoulder under the shell; that of the side of +x, in front."""
    p = Plant(MATURE, 7)
    f = Flesh(4).ball((-3, 2, 2), (11, 11, 8)).bone((0, 0, 0), (1, -1, -10), 8.4, 7.6).ball((1, -2, -12.6), (9.4, 10, 4))
    for x in (-5.5, 1, 7.5):
        f.ball((x, -10, -13), (3, 4, 3), melt=1.2)
    f.paint(p, lambda x, y, z, n, d: hide(x, y, z, n, d))
    for x in (-5.5, 1, 7.5):
        Flesh(1).bone((x, -13, -13), (x, -17.4, -15), 1.9, 0.6).paint(p, lambda x, y, z, n, d: ("horn", 1.8 + n[2] - 0.2 * (y + 14)))
    for i in range(3):
        tuft(p, (2 - 2 * i, 8, -3 - 3 * i), (0, 1, 0.2), 5, 1.8, lambda t: ("horn", 0.8 + 2.4 * t))
    return p


def black_tail():
    p = Plant(MATURE, 8)
    Flesh(2).bone((0, 0, 0), (0, 12, -2), 6, 3.6).bone((0, 12, -2), (0, 22, -4), 3.6, 0.9).paint(p, hide)
    for i in range(4):
        tuft(p, (-0.5, 1 + 5 * i, 5 - 2 * i), (0, 0.9, 1), 5 - 0.6 * i, 1.5, lambda t: ("horn", 0.8 + 2.4 * t))
    return p


# ============================================================================= THE SERPENT
def scales(x, y, z, up, seed):
    """Ice, white below, with a blue pattern along its back that shines in places."""
    back = up > 0.35
    mark = (abs((y % 6) - 2.5) + abs(x + 0.5)) < 3
    if back and mark:
        return colour("rime", 0.4 + 0.5 * (abs(x + 0.5) < 1)), True
    if up < -0.35:
        return colour("snow", 3.6 - 1.2 * (y % 2 == 0)), False
    return colour("ice", 2.7 + 1.1 * up + 0.5 * blotch(x, y, z, 1.6) - 0.8 * ((y + z) % 3 == 0)), False


def ice_coil():
    p = Plant(MATURE, 9)
    mass(p, [(0, 4.6, 0, 4.4), (6, 4.6, 0, 4.4)], scales, 9, 2.4)
    return p


def ice_tip():
    p = Plant(MATURE, 10)
    mass(p, [(0, 4.4, 0, 4.2), (8, 3, 0, 2.8), (16, 1, 0, 1)], scales, 10, 2.4)
    return p


def ice_head():
    """A viper of ice: a flat heavy head, burning eyes under a brow, a hood behind it."""
    p = Plant(MATURE, 11)
    f = Flesh(2.5).ball((0, 0, 0), (4.8, 5, 4.6)).ball((0, -7, 1), (6.6, 6, 4)).both("ball", (4.4, -4.5, 0), (3.4, 4.4, 3.2)).ball((0, -13.5, 0.6), (4.4, 5, 2.8))

    def of(x, y, z, n, d):
        a = abs(x)
        if n[2] < -0.35:
            return ("gum", 1.2) if y < -6 else ("snow", 3)
        if n[2] > 0.5 and abs(a - 2.6 - 0.9 * math.sin(y * 0.7)) < 0.8:
            return "rime", 0.6, True
        return "ice", 2.3 + 1.3 * n[2] + 0.6 * blotch(x, y, z, 2) - 0.5 * ((int(y) + int(z)) % 3 == 0)
    f.paint(p, of)
    for s in (-1, 1):
        for y, z, name, tone in ((-13, 1, "night", 0), (-12, 1, "amber", 0), (-11, 1, "amber", 1), (-10, 1, "night", 0), (-9, 1, "amber", 1), (-12, 2, "night", 0), (-11, 2, "amber", 1),
                                 (-10, 2, "night", 0), (-9, 2, "amber", 2), (-8, 2, "amber", 1), (-12, 3, "night", 1), (-11, 3, "night", 1), (-10, 3, "night", 1), (-9, 3, "night", 1), (-8, 3, "night", 1), (-7, 3, "night", 1), (-6, 4, "night", 2)):
            row = [x for (x, b, c) in list(p.v) + list(p.glow) if (b, c) == (y, z) and (x >= 0) == (s > 0)]
            if row:
                p.put((max(row) if s > 0 else min(row), y, z), colour(name, tone), name == "amber")
        Flesh(1).bone((s * 2.6, -15, -1), (s * 2.6, -13.6, -7), 1.1, 0.4).paint(p, lambda x, y, z, n, d: ("snow", 5))
        p.put((s * 1.5 - 0.5, -18, 1), colour("night", 1))
        for i, (z, long) in enumerate(((4, 8), (2, 10), (-0.5, 10), (-3, 8))):              # its hood
            tuft(p, (s * 4, 0, z), (s * 0.9, 0.75, 0.16 * (1.5 - i)), long, 1.9, lambda t: ("ice", 1.6 + 3.2 * t))
        tuft(p, (s * 3.4, -5, 4), (s * 0.35, 1, 0.7), 10, 1.6, lambda t: ("ice", 2.4 + 2.6 * t))
    return p


def ice_jaw():
    p = Plant(MATURE, 12)
    Flesh(2).ball((0, -1, -0.6), (4.8, 4.6, 2.2)).ball((0, -7, -0.4), (3.6, 5.6, 1.4)).paint(p, lambda x, y, z, n, d: ("gum", 1) if n[2] > 0.5 else ("snow", 3 + n[2]))
    for i in range(8):                                                                      # its tongue
        for s in ((0,) if i < 5 else (-1, 1)):
            p.put((s * (i - 4) * 0.7 - 0.5, -10 - i, 1), colour("gum", 2))
    return p


def ice_spire():
    """What comes out of the ground when it strikes it."""
    p = Plant(MATURE, 13)
    shard(p, 0, 0, -4, 38, 5, 0.03, 0.05)
    shard(p, 6, 2, -4, 24, 3.6, 0.22, 0.05)
    shard(p, -6, -1, -4, 27, 3.8, -0.2, -0.04)
    return p


PARTS = {f.__name__: f for f in (black_shell, black_garden, black_peak, black_neck, black_head, black_jaw, black_leg, black_tail,
                                 ice_coil, ice_tip, ice_head, ice_jaw, ice_spire)}


def look(path):
    legs = [(black_leg(), at(40 * s, 40 * f, 2, s < 0)) for s in (-1, 1) for f in (-1, 1)]
    island = [(black_shell(), at()), (black_garden(), at()), (black_peak(), at()), (black_tail(), at(0, 54, 2)),
              (black_neck(), at(0, -50, 4)), (black_neck(), at(0, -60, 6)), (black_head(), at(0, -73, 9)), (black_jaw(), at(0, -82, 3))] + legs
    serpent = [(ice_coil(), at(0, 6 * i)) for i in range(4)] + [(ice_tip(), at(0, 24)), (ice_head(), at()), (ice_jaw(), at(0, -5, -3))]
    sheet = Image.new("RGBA", (1900, 1500), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(merged(*island), 8, 15, (176, 150), (84, 108)), (0, 100))
    sheet.alpha_composite(picture_of(merged((black_head(), at()), (black_jaw(), at(0, -9, -6))), 10, 15, (54, 56), (26, 32)), (1380, 0))
    sheet.alpha_composite(picture_of(merged(*serpent), 10, 15, (54, 46), (18, 26)), (1380, 560))
    sheet.alpha_composite(picture_of(ice_spire(), 9, 10, (44, 50), (22, 42)), (1450, 1000))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
