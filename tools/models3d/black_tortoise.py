"""
The Black Tortoise of winter, in Minecraft's own pixels: one mesh for each part, put together and moved by TortoisePainter. It is an
island: its shell is a dome of large six-sided plates one can climb, up to a peak where a serpent of ice is coiled.

    python tools/models3d/black_tortoise.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_beasts.py; the head looks towards -y. The origin of the shell is under its middle. DOME follows
TortoiseSettings.STEPS, on which people walk: 8 pixels to a block, and half a step under or over them at most.
"""
import math
import sys

import numpy as np
from PIL import Image

from spirit_herbs import MATURE, Plant, picture_of          # first: it says where the files go
from spirit_beasts import mass
from venom_insects import at, merged, write
from pixel_pots import PALETTES, blotch, colour
from flesh import EYE, LARGE_EYE, Flesh, set_eyes, tuft

PALETTES.update({
    "night": ("#04060b", "#0a1018", "#121c27", "#1c2c38", "#2b444e", "#456866", "#74998f"),
    "hide": ("#05090e", "#0b151d", "#14252f", "#203a43", "#33565c", "#54807e", "#92b8ae"),
    "gilt": ("#6b4a1c", "#a87a2c", "#dcae4c", "#fbe08c"),
    "snow": ("#8ea3bd", "#b4c7dc", "#d5e3f0", "#ebf3fa", "#fafdff", "#ffffff"),
    "moss": ("#16302b", "#22493d", "#336552", "#4c856a", "#75a988"),
    "rock": ("#1b2029", "#2b333f", "#414c5a", "#5e6c7b", "#8593a1", "#b2bfcb"),
    "pearl": ("#55769c", "#86a9c8", "#b4cfe2", "#d8e8f1", "#f6fbfb"),
    "abyss": ("#0b1d38", "#153a66", "#23629a"),
    "ice": ("#2d6f9f", "#4c9fcb", "#7fcbe8", "#b4e8f7", "#e0f9ff", "#ffffff"),
    "rime": ("#3fd0e8", "#8ff2ff", "#e2fdff"),
    "bark": ("#1f1712", "#36281e", "#50402f", "#6d5943"),
    "needle": ("#0f2a2a", "#184039", "#24594b", "#3a7862"),
    "gum": ("#4a1826", "#8a3648", "#d0606c", "#eba9a6"),
    "amber": ("#ff3a18", "#ff8a2a", "#fff0b0"),
    "horn": ("#4b5a66", "#8496a0", "#c0ced2", "#f0f6f4"),
})

# How high its shell is, this far from its middle
DOME = ((0, 32.6), (24, 32), (28.8, 30), (32.4, 28), (38.6, 24), (43.4, 20), (47.6, 16), (51.4, 12), (54.6, 8), (57, 5))
TOP = 32
HEXAGON = 27.0
RIM = 24


def dome(r):
    for (r0, h0), (r1, h1) in zip(DOME, DOME[1:]):
        if r <= r1:
            return h0 + (h1 - h0) * (r - r0) / (r1 - r0)
    return DOME[-1][1]


def hexagon(x, y):
    """How far from the edge of the plate this place is on, and the middle of that plate."""
    best = []
    row = round(y / (HEXAGON * 0.866))
    for j in range(row - 1, row + 2):
        i = round(x / HEXAGON - 0.5 * (j % 2))
        for k in range(i - 1, i + 2):
            cx, cy = (k + 0.5 * (j % 2)) * HEXAGON, j * HEXAGON * 0.866
            best.append((math.hypot(x - cx, y - cy), cx, cy))
    best.sort()
    (a, ax, ay), (b, bx, by) = best[:2]
    return (b * b - a * a) / (2 * math.hypot(ax - bx, ay - by)), ax, ay


def black_shell():
    p = Plant(MATURE, 1)
    for x in range(-62, 62):
        for y in range(-62, 62):
            r, a = math.hypot(x + 0.5, y + 0.5), math.atan2(y + 0.5, x + 0.5)
            f = (a / (2 * math.pi) * RIM) % 1
            side = min(f, 1 - f) * 2 * math.pi * r / RIM                                     # how far from the side of a plate of its rim
            edge = 58.6 - 1.6 * (side < 1.4) - 0.8 * (side < 3)
            if r > edge:
                continue
            if r < 53:                                                                      # its belly
                deep = 3.5 * max(0, 1 - (r / 53) ** 4)
                plate = min(abs((abs(x + 0.5)) - 0.5), abs(y % 21 - 10))
                p.put((x, y, -deep), colour("horn", 1.3 + 0.5 * blotch(x, y, 0, 5) - 1.0 * (plate < 0.8)))
            far, cx, cy = hexagon(x + 0.5, y + 0.5)
            outer = r > 50.5
            if outer:                                                                       # the plates of its rim, that turn up a little
                k = min(side, r - 50.5, edge - r + 1.5)
                high = 9.4 - 0.55 * (r - 50.5) + 1.1 * min(1, k / 2)
                seams = side < 0.7 or r < 51.3
            else:
                k = min(far, 51.5 - r)
                high = dome(r) + 0.34 * k - 0.8
                seams = k < 0.75
            high = int(round(high - (1 if seams else 0)))
            shines = seams and not (outer and r < 51.3)
            low = 0 if r < 55 else int(r - 55)
            for h in range(low, high):                                                      # full, for its inside to have no faces
                p.v.setdefault((x, y, h), (0.1, 0.1, 0.1))
            for h in range(max(low, high - 7), high + 1):
                top = h == high
                if seams and not (shines and top):
                    p.put((x, y, h), colour("night", 0.6))
                elif seams:
                    p.put((x, y, h), colour("rime", 0.1 + 0.5 * (blotch(x, y, 0, 6) > 0)), True)
                elif outer:
                    ring = int(k * 0.9) % 3 == 2
                    p.put((x, y, h), colour("hide", 1.5 + 0.22 * h - 0.9 * ring + 0.4 * blotch(x, y, h, 3)) if h > 1 else colour("gilt", 1.2 + 0.6 * blotch(x, y, h, 3)))
                else:
                    if k < 1.9 or r > 48.4:
                        tone = colour("hide", 4.2 + 0.4 * blotch(x, y, 0, 2))
                    else:                                                                   # it grew a ring each age
                        ring = int(k / 1.5) % 2 == 0
                        tone = colour("night", 1.9 + 0.13 * k - 0.8 * ring + 0.35 * blotch(x, y, h, 3) + 0.5 * top)
                        if k > 9.6:
                            tone = colour("hide", 2.6 + 0.12 * k)
                    p.put((x, y, h), tone)
            if r > 55:                                                                      # the outside of its rim
                for h in range(low, high):
                    p.put((x, y, h), colour("rime", 0.2) if side < 0.7 else colour("gilt", 1.1 + 0.5 * (h - low)) if h <= low + 1 else colour("hide", 0.9 + 0.3 * h), side < 0.7)
            snow = 0.45 * blotch(cx * 3.1, cy * 2.3, 1, 7) + 0.8 * blotch(x, y, 0, 7) + 0.026 * (30 - r)        # snow lies on some of them, not on their edges
            if not seams and not outer and snow > 0.42 and k > 2.2:
                p.put((x, y, high + 1), colour("snow", 3.6 + 0.8 * blotch(x, y, 0, 3) + 0.2 * min(k - 2, 3) * 0.6))
            elif not seams and not outer and snow < -0.62 and k > 2:
                p.put((x, y, high), colour("moss", 2.4 + 1.4 * blotch(x, y, 0, 2) + 0.4 * ((x + y) % 2)))
    for i in range(RIM):                                                                    # spines all around, but where its neck and its tail are
        a = 2 * math.pi * (i + 0.5) / RIM
        out = np.array((math.cos(a), math.sin(a), 0.0))
        if abs(out[0]) > 0.35:
            long = 13 + 4 * abs(out[0]) - 3 * (i % 2)
            Flesh(1).bone(out * 55 + (0, 0, 4), out * (55 + long) + (0, 3, 8), 3.4, 0.6).paint(p, lambda x, y, z, n, d: ("horn", 0.5 + 0.17 * (math.hypot(x, y) - 55) + 0.8 * n[2]))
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
    tree(p, *on(28, 34), 26, 32, 11, 1)
    tree(p, *on(200, 43), 19, 20, 7, -1)
    lx, ly = (int(v) for v in on(318, 42))
    low = int(dome(42)) - 1
    for h in range(18):
        wide = 3 if h < 2 or h == 9 else 1.4 if h < 9 else 2.4 if h < 13 else 4.4 - (h - 13) * 0.95
        for dx in range(-5, 6):
            for dy in range(-5, 6):
                if max(abs(dx), abs(dy)) <= wide:
                    flame = 9 < h < 13 and max(abs(dx), abs(dy)) >= 2 and (abs(dx) < 2 or abs(dy) < 2)
                    top = h > 13 and max(abs(dx), abs(dy)) > wide - 1.1
                    p.put((lx + dx, ly + dy, low + h), colour("amber", 0.6 + 0.6 * (h == 11)) if flame else colour("snow", 4) if top else colour("rock", 2.4 + 0.5 * dx * 0.4 + 0.1 * h), flame)
    for degrees, r, tall, wide, turn in ((262, 53, 13, 2.6, 1), (268, 54, 8, 2, -1), (155, 53, 16, 3, -1), (161, 54, 9, 2, 1), (62, 53, 12, 2.6, 1),
                                         (345, 53, 14, 2.6, 1), (351, 54, 8, 2, -1), (118, 44, 12, 2.8, 1), (124, 46, 7, 2, -1)):
        x, y = on(degrees, r)
        shard(p, x, y, int(dome(r)) - 2, tall, wide, 0.16 * turn, 0.10)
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
    """Scales as large as stones, each lit along its top, pale under it."""
    if n[2] < -0.5:
        return "horn", 1.5 + 0.5 * blotch(x, y, z, 4) - 0.7 * (int(y) % 4 == 0)
    a, b = (y if abs(n[1]) < 0.75 else x) / 5.0, (z if n[2] < 0.75 else x) / 4.4
    row = math.floor(b)
    u, v = (a + 0.5 * (row % 2)) % 1, b % 1
    edge = min(u, 1 - u) < 0.11 or v < 0.16
    return "hide", 1.9 + 1.0 * n[2] + 0.6 * blotch(math.floor(a) * 7, row * 7, 0, 3) - 1.4 * edge + 0.8 * (v > 0.72)


def black_neck():
    p = Plant(MATURE, 4)
    Flesh(3).bone((0, 2, 0), (0, -11, 0), 10.4, 9.4).ball((0, -5, 1), (10.8, 5, 10)).paint(p, hide)
    return p


SKULL = (Flesh(4).ball((0, 2, 1), (10.8, 10, 9)).ball((0, -7, 3), (11, 8.5, 7.6)).both("ball", (8, 0, -3), (4.6, 7.5, 5.4))
         .ball((0, -16, 0.4), (6.8, 8, 5.4)).ball((0, -23, 0.4), (5, 4.4, 4.4)).both("ball", (2.6, -24.4, 3.6), (1.9, 2.4, 1.6), melt=1))


def black_head():
    """Of a tortoise and a dragon: a broad blunt muzzle, eyes of ice under a heavy brow, antlers swept back."""
    p = Plant(MATURE, 5)

    def of(x, y, z, n, d):
        a = abs(x)
        lip = -2.6 - 0.10 * max(0, -14 - y)                                                  # the line of its mouth goes down to the tip of its beak
        if y < -4 and abs(z - lip) < 0.8 and n[2] < 0.5:
            return "night", 0
        if y < -10 and lip < z < lip + 2.4 and n[2] < 0.6:                                  # the edge of its beak, of horn
            return "horn", 2.2 + 0.5 * blotch(x, y, z, 3)
        if z < lip:
            return "horn", 1.4 + 0.5 * n[2] + 0.3 * blotch(x, y, z, 4)
        if y < -26 and 1.8 < a < 3.4 and 2.6 < z < 4.4:
            return "night", 0
        if a < 2.3 and n[2] > 0.25:                                                         # plates down its nose
            return "hide", 4.6 - 1.6 * (int(y + 40) % 5 == 0) + 0.4 * (a < 1)
        if y < -11:
            return "hide", 2.7 + 1.2 * n[2] + 0.5 * blotch(x, y, z, 4) - 0.5 * ((int(y) + 2 * int(z)) % 7 == 0)
        return hide(x, y, z, n, d)
    SKULL.paint(p, of)
    set_eyes(p, LARGE_EYE, -17, 8, {"b": ("hide", 3.6, False), "k": ("night", 0.3, False), "i": ("rime", 0.6, True), "h": ("rime", 2, True)})
    Flesh(1).bone((0, -25.4, -1), (0, -26.6, -4.6), 2.4, 0.8).paint(p, lambda x, y, z, n, d: ("horn", 2.6 + n[2] + 0.12 * -z))
    for s in (-1, 1):
        for i, y in enumerate((-22, -18, -15, -12)):
            for h in range(7 if i == 0 else 4 - (i % 2)):
                for w in (0, 1) if h < 4 - i else (0,):
                    p.put((s * (4.6 + 0.5 * i) - 0.5, y + w, -4 - h), colour("horn", 1.8 + 0.3 * h))
    ice = lambda x, y, z, n, d: ("ice", 1.2 + 1.0 * n[2] + 0.10 * z + 0.4 * blotch(x, y, z, 3), z > 21)
    antlers = Flesh(1)
    antlers.both("bone", (5.5, 1, 7), (9, 9, 14), 2.8, 2.2).both("bone", (9, 9, 14), (11, 20, 22), 2.2, 0.7).both("bone", (8, 7, 12.6), (14.5, 9, 18), 1.7, 0.6).both("bone", (10, 14, 18), (15.5, 21, 22), 1.5, 0.6)
    antlers.paint(p, ice)
    for s in (-1, 1):
        for i, (y, z, out, up, long) in enumerate(((4, 7, 0.35, 0.5, 20), (3, 4, 0.55, 0.28, 23), (2, 0.5, 0.7, 0.05, 22), (2, -3, 0.65, -0.2, 18), (1, -6, 0.5, -0.5, 13))):
            tuft(p, (s * 8.6, y, z), (s * out, 1, up), long, 2.6, lambda t: ("snow", 1.2 + 4 * t))       # its mane, as white as what falls
            tuft(p, (s * 8, y + 2, z - 1.5), (s * out * 0.6, 1, up - 0.1), long * 0.8, 2.2, lambda t: ("ice", 1 + 3 * t))
    for i in range(4):                                                                      # a crest down its brow
        tuft(p, (-0.5, -8 + 5 * i, 9), (0, 1, 0.8), 5 + (i == 1), 1.6, lambda t: ("gilt", 0.8 + 2.4 * t))
    return p


def black_jaw():
    p = Plant(MATURE, 6)
    Flesh(2.5).ball((0, -3, -1.4), (8.4, 7, 3.4)).ball((0, -11, -1), (6.4, 6.4, 2.6)).paint(p, lambda x, y, z, n, d: ("gum", 0.4) if n[2] > 0.7 and abs(x) < 4 else ("horn", 1.8 + 0.4 * blotch(x, y, z, 4)) if z > 0.4 else ("hide", 2.2 + 0.6 * n[2] + 0.6 * blotch(x, y, z, 4) + 1.6 * (z < -3)))
    for s in (-1, 1):
        for i, y in enumerate((-15, -12, -9, -6)):
            for h in range(4 - (i % 2)):
                p.put((s * (4.4 + 0.45 * i) - 0.5, y, 1 + h), colour("horn", 1.8 + 0.4 * h))
        Flesh(1).bone((s * 6, -12, 0), (s * 9, -16, 4), 1.9, 1.5).bone((s * 9, -16, 4), (s * 9.4, -18, 12), 1.5, 0.4).paint(p, lambda x, y, z, n, d: ("horn", 0.8 + 0.2 * z + 0.6 * n[2]))        # tusks
    for x, y, long, wide in ((0, -14, 9, 2.2), (2.6, -12, 7, 1.8), (0, -9, 10, 2.2)):        # its beard
        for s in (-1, 1) if x else (1,):
            tuft(p, (s * x - 0.5, y, -3), (s * 0.05, 0.6, -1), long, wide, lambda t: ("ice", 1.6 + 3 * t))
    return p


def black_leg():
    """A pillar, its shoulder under the shell; that of the side of +x, in front."""
    p = Plant(MATURE, 7)
    f = Flesh(4).ball((-3, 2, 2), (11, 11, 8)).bone((0, 0, 0), (1, -1, -10), 8.4, 7.6).ball((1, -2, -12.6), (9.4, 10, 4))
    for x in (-5.5, 1, 7.5):
        f.ball((x, -10, -13), (3, 4, 3), melt=1.2)
    f.paint(p, lambda x, y, z, n, d: hide(x, y, z, n, d))
    for x in (-5.5, 1, 7.5):
        Flesh(1).bone((x, -13, -13), (x, -17.4, -15), 1.9, 0.6).paint(p, lambda x, y, z, n, d: ("ice", 2.4 + n[2] - 0.3 * (y + 14)))
    Flesh(1).ball((0.7, -0.8, -7), (9.6, 9.6, 2.1)).paint(p, lambda x, y, z, n, d: ("rime", 1.2, True) if y < -7 and abs(x - 0.7) + abs(z + 7) < 2.2 else ("gilt", 1.4 + 1.2 * n[2] + 0.5 * (int(math.degrees(math.atan2(y, x))) % 24 < 12)))
    for i in range(3):
        tuft(p, (2 - 2 * i, 8, -3 - 3 * i), (0, 1, 0.2), 5, 1.8, lambda t: ("horn", 0.8 + 2.4 * t))
    return p


def black_tail():
    p = Plant(MATURE, 8)
    Flesh(2).bone((0, 0, 0), (0, 12, -2), 6, 3.6).bone((0, 12, -2), (0, 22, -4), 3.6, 0.9).paint(p, hide)
    for i in range(5):                                                                      # it ends in a plume
        tuft(p, (0, 17, -3), ((i - 2) * 0.3, 1, 0.55 - 0.12 * abs(i - 2)), 20 - 2 * abs(i - 2), 2.4, lambda t: ("snow", 1.2 + 4 * t))
    for i in range(4):
        tuft(p, (-0.5, 1 + 5 * i, 5 - 2 * i), (0, 0.9, 1), 5 - 0.6 * i, 1.5, lambda t: ("horn", 0.8 + 2.4 * t))
    return p


# ============================================================================= THE SERPENT
def scales(x, y, z, up, seed):
    """Pearl, with lozenges as blue as the night along its back and a pale belly."""
    a = abs(x + 0.5)
    from_mark = abs(y % 12 - 5.5) * 0.62 + a
    if up > 0 and from_mark < 1.2:
        return colour("rime", 0.8), True
    if up > -0.05 and from_mark < 4:
        return colour("abyss", 0.7 + 0.9 * max(0, up) + 0.5 * ((y + z) % 2)), False
    if up < -0.5:
        return colour("pearl", 4 - 1.3 * (y % 3 == 0)), False
    return colour("pearl", 2.4 + 1.3 * up - 0.9 * ((y + int(a) + z) % 4 == 0)), False


def ice_coil():
    p = Plant(MATURE, 9)
    mass(p, [(0, 4.7, 0, 4.5), (12, 4.7, 0, 4.5)], scales, 9, 2.1)
    return p


def ice_tip():
    p = Plant(MATURE, 10)
    mass(p, [(0, 4.5, 0, 4.3), (12, 3, 0, 2.8), (26, 0.8, 0, 0.8)], scales, 10, 2.1)
    return p


def ice_head():
    """Of a viper: a flat wedge, wide at its jaws and thin at its neck, a ridge over each eye and two horns swept back."""
    p = Plant(MATURE, 11)
    f = (Flesh(3).ball((0, -21, 0), (3.4, 3.6, 2.7)).ball((0, -14, 0.8), (5.2, 8.5, 3.6)).ball((0, -5, 1.4), (6.8, 8.5, 4.2)).both("ball", (5.4, -3.5, -0.4), (4.4, 6.5, 3.7))
         .bone((0, 0, 0.4), (0, 9, 0), 5, 4.7))

    def of(x, y, z, n, d):
        a = abs(x)
        if y < 0 and z < -1.6:                                                              # what its lower jaw closes on
            return None
        if y < 0 and z < -0.6 and n[2] < 0.3:
            return ("gum", 1) if a < 2.6 else ("pearl", 4.6)
        if -9 < y and abs(z - 0.6 - 0.05 * (y + 9)) < 1.3 and n[2] < 0.75:                  # a dark line from its eye to its neck
            return "abyss", 0.6 + 0.4 * blotch(x, y, z, 2)
        if n[2] > 0.35:
            arrow = a * 1.1 - (y + 9) * 0.55                                                # an arrow on its head
            if abs(arrow) < 1.1 and y > -9 or a < 0.9 and y < -9:
                return "abyss", 1.4
            if a < 1.2 and -7 < y < -4:
                return "rime", 1, True
        if n[2] < -0.45:
            return "pearl", 4 - 1.3 * (int(y + 40) % 3 == 0)
        return "pearl", 2.5 + 1.1 * n[2] + 0.35 * blotch(x, y, z, 3) - 0.8 * ((int(y + 40) + int(a) + int(z + 9)) % 4 == 0)
    f.paint(p, of)
    for q in [q for q in p.v if q[1] < 0 and q[2] < -1]:
        del p.v[q]
    Flesh(1).both("ball", (4.3, -12, 3.6), (1.7, 5, 1.1), turn=10).paint(p, lambda x, y, z, n, d: ("pearl", 3.6 + n[2]))
    set_eyes(p, EYE, -16, 4, {"b": ("pearl", 3.8, False), "k": ("abyss", 0, False), "i": ("amber", 0.8, True), "h": ("amber", 2, True)})
    Flesh(1).both("bone", (3.6, -4, 4), (5.4, 4, 7.4), 1.7, 1.3).both("bone", (5.4, 4, 7.4), (6.2, 15, 8.6), 1.3, 0.4).paint(p, lambda x, y, z, n, d: ("gilt", 0.8 + 0.12 * (y + 4) + 0.6 * n[2]))
    for s in (-1, 1):
        Flesh(1).bone((s * 3, -19.5, -1), (s * 3, -17.6, -8), 1.1, 0.35).paint(p, lambda x, y, z, n, d: ("snow", 5))
        p.put((s * 2 - 0.5, -24, 1), colour("night", 0.5))
    return p


def ice_jaw():
    p = Plant(MATURE, 12)
    Flesh(2.5).ball((0, -2, -0.8), (7.4, 6, 2.2)).ball((0, -11, -0.6), (4.6, 7.6, 1.6)).ball((0, -16.5, -0.4), (2.8, 3, 1.3)).paint(
        p, lambda x, y, z, n, d: ("gum", 1) if n[2] > 0.5 and abs(x) < 4 - 0.1 * abs(y + 6) else ("pearl", 4 + 0.6 * n[2] - 1.0 * (int(y + 40) % 3 == 0)))
    for i in range(11):                                                                     # its tongue
        for s in ((0,) if i < 7 else (-1, 1)):
            p.put((s * (i - 6) * 0.7 - 0.5, -16 - i, 1), colour("gum", 2.2))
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
    serpent = [(ice_coil(), at(0, 8 + 12 * i)) for i in range(2)] + [(ice_tip(), at(0, 32)), (ice_head(), at()), (ice_jaw(), at(0, -3, -2))]
    face = merged((black_head(), at()), (black_jaw(), at(0, -9, -6)))
    sheet = Image.new("RGBA", (2300, 1480), (70, 84, 96, 255))
    sheet.alpha_composite(picture_of(merged(*island), 8, 15, (176, 150), (84, 108)), (0, 0), (0, 100))
    for i, turn in enumerate((-30, 15, 60)):
        sheet.alpha_composite(picture_of(face, 9, turn, (60, 50), (28 + 4 * (i == 2), 32)), (1330 + 320 * i, 0) if i < 2 else (1400, 440))
    for i, turn in enumerate((-30, 20, 60)):
        sheet.alpha_composite(picture_of(merged(*serpent), 9, turn, (50, 46), (22, 26)), ((0, 1050), (440, 1050), (1750, 860))[i])
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name, "beast"))


if __name__ == "__main__":
    main()
