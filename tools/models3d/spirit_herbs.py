"""
The spirit herbs in Minecraft's own pixels: in the ground at each stage, and picked. Also the Sandalwood Box.

    python tools/models3d/spirit_herbs.py [--look <picture>]        (plain Python: numpy and Pillow)

Units are pixels, x to the right, z up, y away from the viewer; a plant stands on the middle of its block. What is put in
`glow` shines by itself: on an ancestral herb, its veins of gold.
"""
import json
import math
import pathlib
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

import voxel

voxel.HOME = str(pathlib.Path(__file__).resolve().parents[2]) + "/"

import pixel_pots  # noqa: E402  (it reads voxel.HOME)
from pixel_pots import PALETTES, blotch, colour, save  # noqa: E402

ASSETS = pixel_pots.ASSETS
PALETTES.update({
    "leaf": ("#0f2a18", "#1b4524", "#2b652c", "#418738", "#62a848", "#93c966"),
    "ginger_leaf": ("#26340e", "#3d5215", "#5b7520", "#7f9b30", "#a6bf4a", "#cfdd7a"),
    "root": ("#4f3118", "#77502b", "#a07544", "#c69c66", "#e3c391", "#f7e6bf"),
    "berry": ("#5c0d12", "#96181c", "#cf2f2a", "#f25c45", "#ffa27f"),
    "torch": ("#7a1026", "#b31f33", "#e0483f", "#ff8a4e", "#ffd07a"),
    "dew_leaf": ("#0b3436", "#125552", "#1c7d6e", "#3dab8d", "#80d9bb", "#c9f9e6"),
    "drop": ("#2f8fd8", "#6cc4fb", "#b9ecff", "#f4feff"),
    "cap": ("#150c22", "#26163a", "#3d2459", "#5b3a80", "#8258ad", "#b08add"),
    "stipe": ("#363043", "#564e67", "#7e7591", "#aaa2bb", "#d3cde0"),
    "spore": ("#6c4cff", "#a48bff", "#e2d8ff"),
    "storm_leaf": ("#10172c", "#1a2746", "#29396b", "#3f5794", "#6a86c4", "#a3bdee"),
    "storm_wood": ("#1d1519", "#332529", "#4d393b", "#6b524f"),
    "thunder": ("#4d1c96", "#6f2fc8", "#9350ef", "#b983ff", "#dcbcff", "#ffffff"),
    "blood_leaf": ("#1a0508", "#360a10", "#5a101a", "#851a25", "#b93034", "#ea6153"),
    "blood": ("#2c0507", "#560b10", "#87131a", "#b92427", "#e04a3a", "#ff8a62"),
    "heart_leaf": ("#0d2614", "#17401d", "#27602a", "#43823a", "#74ab52", "#b3d583"),
    "heart_flower": ("#8a3c06", "#c96a0c", "#f09a1a", "#ffc53d", "#ffe98f"),
    "aconite_leaf": ("#0b1518", "#14272a", "#1f3d3d", "#305852", "#4d7c6d", "#83ab93"),
    "aconite": ("#0d0a24", "#1c1547", "#33246f", "#523a9c", "#7f63c9", "#b9a4ef"),
    "venom": ("#2f6a10", "#5ba81a", "#93dc2f", "#d3ff7a"),
    "moon_leaf": ("#131c33", "#1f2f4e", "#30486b", "#4b6a8c", "#7596b0", "#adc8d4"),
    "moon": ("#5a5f9c", "#8e92cc", "#c0c4ee", "#e4e7ff", "#ffffff"),
    "ember": ("#7a1a08", "#c8400f", "#ff7a1c", "#ffc04a", "#fff0b0"),
    "ice": ("#1e4a78", "#3576ad", "#5fa6d8", "#98d2f2", "#cdeefc", "#ffffff"),
    "ice_leaf": ("#143a55", "#1f5877", "#317f9d", "#55a9bf", "#8fd3dc", "#c9f3f3"),
    "dawn_leaf": ("#24300c", "#3b4d14", "#5a6f1e", "#82952c", "#b3b944", "#e4dc7c"),
    "dawn": ("#a3240c", "#e0501a", "#ff8a2a", "#ffc04a", "#ffe89a", "#fffbe0"),
    "lily_leaf": ("#0c2433", "#143c4c", "#1f5a66", "#368083", "#66aea6", "#aadfcf"),
    "lily": ("#7f8fd6", "#aebcf0", "#d3dcfb", "#eef3ff", "#ffffff"),
    "lingzhi": ("#2c0509", "#560a12", "#86141c", "#b3262b", "#d6493c", "#f08560"),
    "lingzhi_rim": ("#a8743a", "#d3a55c", "#f0d193", "#fff0c9"),
    "gold": ("#8a4a08", "#bd7410", "#e09a1c", "#f7bd32", "#ffd95e", "#fff0a8"),
    "sandal": ("#2e120c", "#4b1f14", "#6d301d", "#8f4428", "#b06037", "#cd8350"),
    "wheat": ("#0a3f2e", "#125d43", "#1c7d59", "#339c70", "#5cbd8c", "#93dcb1", "#d8f8e2"),
})
SPROUT, YOUNG, MATURE, ANCESTRAL = range(4)
STAGES = ("sprout", "young", "mature", "ancestral")


class Plant:
    def __init__(self, stage, seed):
        self.v, self.glow = {}, {}
        self.stage = stage
        self.old = stage == ANCESTRAL
        self.random = random.Random(seed)
        self.leaves = 0

    def put(self, p, c, glow=False):
        q = tuple(int(math.floor(i)) for i in p)
        self.glow.pop(q, None)
        self.v.pop(q, None)
        (self.glow if glow else self.v)[q] = c

    def curve(self, a, b, bend, n):
        """Points from a to b, pulled aside by bend at the middle."""
        for i in range(n + 1):
            t = i / n
            yield t, [a[k] * (1 - t) + b[k] * t + bend[k] * 4 * t * (1 - t) for k in range(3)]

    def stem(self, a, b, name, tone=2.4, bend=(0, 0, 0), thick=0.0):
        for t, p in self.curve(a, b, bend, 40):
            for dx, dy in ((0, 0),) if thick < 0.5 else ((-0.5, -0.5), (0.5, -0.5), (-0.5, 0.5), (0.5, 0.5)):
                q = (p[0] + dx, p[1] + dy, p[2])
                self.put(q, colour(name, tone + 1.2 * t + 0.7 * blotch(*q, 2)))
        return p

    def leaf(self, base, angle, length, width, name, rise=0.4, droop=0.5, tone=3.0, wave=0.0, vein=None):
        """A blade that leaves base towards angle, rises then falls. With age, the middle vein of every other one turns to gold,
        or to another colour; "" for none."""
        ux, uy = math.cos(angle), math.sin(angle)
        n = int(length * 5)
        cells = {}
        self.leaves += 1
        golden = self.old and vein != "" and self.leaves % 2 == 0
        for i in range(n + 1):
            t = i / n
            out = length * t
            up = length * (rise * t * 2 - (rise + droop) * t * t) + wave * math.sin(t * 9)
            half = width / 2 * max(0.0, math.sin(math.pi * min(1, 0.12 + 0.88 * t) ** 0.85)) ** 0.8
            steps = max(1, int(half * 4))
            for s in range(-steps, steps + 1):
                side = half * s / steps
                # the sides fall a little on each side of the vein
                q = (base[0] + ux * out - uy * side, base[1] + uy * out + ux * side, base[2] + up - 0.25 * abs(side))
                k = tuple(int(math.floor(c)) for c in q)
                near = abs(side)
                if k not in cells or near < cells[k][0]:
                    cells[k] = (near, t, half)
        for k, (near, t, half) in cells.items():
            middle = near < 0.42
            if golden and middle and t > 0.3:
                self.put(k, colour(vein or "gold", 1.2 + 2.4 * t), True)
            else:
                lit = tone + 1.3 * t + (0.7 if middle else 0) - (0.9 if half > 0.9 and near > half - 0.6 else 0)
                self.put(k, colour(name, lit + 0.55 * blotch(*k, 2.2)))

    def ball(self, centre, r, name, tone=2.4, glow=False, squash=1.0, grain=0.4):
        n = int(math.ceil(r)) + 1
        cx, cy, cz = centre
        for x in range(int(math.floor(cx)) - n, int(math.floor(cx)) + n + 1):
            for y in range(int(math.floor(cy)) - n, int(math.floor(cy)) + n + 1):
                for z in range(int(math.floor(cz)) - n, int(math.floor(cz)) + n + 1):
                    dx, dy, dz = x + 0.5 - cx, y + 0.5 - cy, (z + 0.5 - cz) / squash
                    if math.sqrt(dx * dx + dy * dy + dz * dz) <= r:
                        lit = tone + 1.5 * (dz - 0.5 * dy - 0.4 * dx) / max(r, 1) + grain * blotch(x, y, z, 1.8)
                        self.put((x, y, z), colour(name, lit), glow)

    def moss(self, r, name, tone=1.6):
        """A little of the ground lifted around the foot of an old plant."""
        for x in range(-6, 6):
            for y in range(-6, 6):
                if math.hypot(x + 0.5, y + 0.5) + 1.6 * blotch(x, y, 3, 2) < r:
                    self.put((x, y, 0), colour(name, tone + 0.9 * blotch(x, y, 0, 1.6)))


# ============================================================================= IN THE GROUND
def around(n, turn=0.0):
    return [turn + 2 * math.pi * i / n for i in range(n)]


def ginseng(stage):
    """Five leaves around each stem like an open hand, red berries in the middle; the shoulders of the root show with age."""
    p = Plant(stage, 1)
    high, hands, size = ((3, 1, 2.6), (6, 2, 4.0), (8, 3, 5.0), (9, 4, 5.6))[stage]
    if stage >= MATURE:
        p.ball((0, 0, 0.4), 2.2 if stage == MATURE else 2.8, "root", 3.2, squash=0.8)
        for a in around(3, 0.5):
            p.stem((0, 0, 1), (3.6 * math.cos(a), 3.6 * math.sin(a), 0.1), "root", 2.4)
    p.stem((0, 0, 0), (0, 0, high), "leaf", 2.0)
    for h, a in enumerate(around(hands, 0.6) if hands > 1 else [0.0]):
        reach = 0 if hands == 1 else 2.6 + 0.5 * stage
        tip = (reach * math.cos(a), reach * math.sin(a), high + (h % 2))
        p.stem((0, 0, high - 1.5), tip, "leaf", 2.2, (0, 0, 0.6))
        for i, b in enumerate(around(5 if stage else 3, a)):
            p.leaf(tip, b, size * (0.9 if i in (2, 3) else 0.72), 2.0 if stage else 1.4, "leaf", 0.35, 0.65, 2.9 + 0.35 * (h % 2))
    if stage >= YOUNG:
        top = high + (2 if stage == YOUNG else 4)
        p.stem((0, 0, high), (0, 0, top), "leaf", 2.6)
        berries = {YOUNG: 3, MATURE: 8, ANCESTRAL: 12}[stage]
        for i in range(berries):
            a, z = i * 2.4, (i / berries) * 2.6
            r = 1.3 * math.sin(math.pi * (0.25 + 0.6 * i / berries))
            q = (r * math.cos(a), r * math.sin(a), top + z)
            p.put(q, colour("berry", 2 + 1.6 * p.random.random()), p.old and i % 3 == 0)
        if stage >= MATURE:
            p.ball((0, 0, top + 1.4), 1.5, "berry", 2.3, squash=1.1)
        if p.old:
            for i in range(5):
                a = i * 2.51
                p.put((1.6 * math.cos(a), 1.6 * math.sin(a), top + 0.6 + i * 0.55), colour("gold", 4.4), True)
    return p


def ginger(stage, leaf="ginger_leaf", bulb="root", flower="torch", seed=2):
    """Canes with long leaves on two sides; its flower comes straight from the ground, like a torch."""
    p = Plant(stage, seed)
    canes = ((1, 3), (2, 8), (3, 11), (4, 13))[stage]
    if stage >= MATURE:                                             # the rhizome breaks the ground
        for x, y, r in ((-2, 1, 1.7), (0.4, -0.6, 2.1), (2.8, 0.8, 1.6), (-3.8, -0.6, 1.2)) if p.old else ((-1.5, 0.6, 1.5), (0.9, -0.5, 1.8)):
            p.ball((x, y, 0.4), r, bulb, 2.9, squash=0.8)
            if p.old:
                p.put((x, y - r + 0.3, 1), colour("gold", 4), True)
    for i in range(canes[0]):
        a = 0.9 + i * 2 * math.pi / max(1, canes[0])
        r = 0 if canes[0] == 1 else 1.5
        x, y = r * math.cos(a), r * math.sin(a)
        high = canes[1] * (1 - 0.13 * i)
        lean = (1.4 * math.cos(a), 1.4 * math.sin(a))
        top = p.stem((x, y, 0), (x + lean[0], y + lean[1], high), leaf, 1.6)
        count = max(2, int(high / 2.1))
        for k in range(count):
            t = 0.3 + 0.7 * k / max(1, count - 1)
            b = a + 1.2 + (k % 2) * math.pi
            at = (x + lean[0] * t, y + lean[1] * t, high * t)
            p.leaf(at, b, (2.6 if stage == SPROUT else 5.2) * (1.05 - 0.35 * t), 1.7, leaf, 0.75, 0.55, 2.4 + 0.8 * t)
        p.leaf(top, a, 2.2 + stage * 0.5, 1.3, leaf, 1.4, 0.2, 3.6)
    if stage >= MATURE:
        for x, y, high in ((-3.2, -2.6, 4), (3.4, -1.8, 6))[0 if p.old else 1:]:
            p.stem((x * 0.5, y * 0.5, 0), (x, y, high), leaf, 1.4)
            for z in range(5):
                r = (1.3, 1.6, 1.5, 1.1, 0.5)[z]
                for u in range(-2, 2):
                    for w in range(-2, 2):
                        if math.hypot(u + 0.5, w + 0.5) <= r:
                            c = colour(flower, 0.8 + 0.75 * z + 0.8 * ((u + w + z) % 2))
                            p.put((x + u, y + w, high + z), c, p.old and z >= 2 and (u + w) % 2 == 0)
    return p


def blood_ginger(stage):
    """The ginger of the Nether: black red leaves, a rhizome like a clenched fist, embers for flowers."""
    p = ginger(stage, "blood_leaf", "blood", "ember", 3)
    if stage >= YOUNG:
        for i in range(3 + 3 * stage):                              # sparks held by the leaves
            a, r = p.random.random() * 7, 2 + p.random.random() * 4
            spots = [k for k in p.v if abs(math.hypot(k[0], k[1]) - r) < 1.2 and k[2] > 3]
            if spots:
                p.put(p.random.choice(spots), colour("ember", 2 + 2 * p.random.random()), True)
    return p


def dew_grass(stage):
    """Long blades that bow under drops of dew."""
    p = Plant(stage, 4)
    blades, size = ((5, 4.0), (9, 7.0), (14, 9.0), (18, 10.5))[stage]
    for i in range(blades):
        a = i * 2.399
        r = 0.3 + 1.7 * (i / blades)
        length = size * (0.75 + 0.35 * p.random.random())
        base = (r * math.cos(a), r * math.sin(a), 0)
        steep = 1.5 - 0.7 * i / blades
        ux, uy = math.cos(a), math.sin(a)
        reach = min(length * 0.62, 6.6)
        end = None
        for t, q in p.curve(base, (base[0] + ux * reach, base[1] + uy * reach, length * steep * 0.55), (0, 0, length * 0.34), 40):
            q = [max(-7.9, min(7.9, q[0])), max(-7.9, min(7.9, q[1])), q[2]]
            gold = p.old and i % 3 == 0 and t > 0.45
            p.put(q, colour("gold", 2 + 3 * t) if gold else colour("dew_leaf", 0.9 + 3.6 * t + 0.4 * blotch(*q, 2)), gold)
            if t < 0.55 and stage >= YOUNG:
                p.put((q[0] - uy, q[1] + ux, q[2]), colour("dew_leaf", 0.6 + 3.2 * t))
            end = q
        if i % (4 if stage < MATURE else 2) == 0:                   # a drop at the tip
            p.put((end[0], end[1], end[2] - 1), colour("drop", 1), True)
            p.put(end, colour("drop", 2.4), True)
            if stage >= MATURE:
                p.put((end[0], end[1], end[2] - 2), colour("drop", 0), True)
    if stage >= MATURE:                                             # and a pearl in its heart
        r = 1.5 if stage == MATURE else 2.0
        p.ball((0, 0, size * 0.5), r, "drop", 1.7, True)
        p.stem((0, 0, 0), (0, 0, size * 0.5 - r), "dew_leaf", 1.4)
    return p


def mushroom(stage):
    p = Plant(stage, 5)
    caps = {SPROUT: ((0, 0, 2, 1.6),), YOUNG: ((0, 0, 5, 3.2), (3, -2, 2, 1.6)),
            MATURE: ((0.5, 0.5, 8, 4.8), (-3.4, -2.4, 4, 2.7), (3.6, -3, 3, 1.9)),
            ANCESTRAL: ((0.5, 0.8, 10, 6.2), (-4, -2.8, 6, 3.3), (4, -3.2, 4, 2.6), (-3.4, 3.6, 3, 2.0))}[stage]
    if stage >= MATURE:
        p.moss(4.2 + stage * 0.3, "cap", 1.4)
    for i, (x, y, high, r) in enumerate(caps):
        wide = 0.8 if r < 3 else 1.3 if r < 5 else 1.7
        for z in range(int(high)):
            w = wide * (1.25 if z == 0 else 1)
            for u in range(-3, 3):
                for s in range(-3, 3):
                    if math.hypot(u + 0.5, s + 0.5) <= w:
                        p.put((x + u, y + s, z), colour("stipe", 1.0 + 2.6 * z / high + 0.6 * blotch(u, s, z, 1.5) - 0.8 * (u > 0)))
        tall = max(2, round(r * 0.75))
        for k in range(-1, tall):                                   # a bell, with its light under it
            ring = r * math.sqrt(max(0.0, 1 - (max(k, 0) / tall) ** 2)) + (0.3 if k == -1 else 0)
            for u in range(-8, 8):
                for s in range(-8, 8):
                    d = math.hypot(u + 0.5, s + 0.5)
                    if d > ring or (k == -1 and d < ring - 1.2) or (k < tall - 2 and d < ring - 1.6 and k >= 0 and k < tall - 1):
                        continue
                    q = (x + u, y + s, high + k)
                    if not all(-8 <= c < 8 for c in q[:2]):
                        continue
                    spot = blotch(u + 9 * i, s, k, 1.25, 4) > (0.42 if stage < ANCESTRAL else 0.34) and k >= 0
                    if spot and r > 2:
                        p.put(q, colour("gold", 4) if p.old and (u + s) % 2 else colour("spore", 1.2 + blotch(u, s, k, 1)), True)
                    else:
                        p.put(q, colour("cap", 1.0 + 3.4 * max(k, 0) / tall + 0.5 * blotch(u, s, k, 2) - (0.5 if k == -1 else 0)))
        if r > 2.4:                                                 # gills
            for u in range(-6, 6):
                for s in range(-6, 6):
                    d = math.hypot(u + 0.5, s + 0.5)
                    if wide < d < r - 0.9 and (u + s) % 2 == 0:
                        p.put((x + u, y + s, high - 1), colour("spore", 0.4 + 1.2 * (1 - d / r)), True)
    return p


def bolt(p, centre, r):
    """A small lightning on the side of a fruit."""
    x, y, z = centre
    for dx, dz in ((1, 2), (0, 1), (-1, 0), (0, 0), (1, 0), (0, -1), (-1, -2)):
        if abs(dz) <= r:
            q = None
            for depth in range(4):
                c = (math.floor(x + dx), math.floor(y - r + depth - 0.5), math.floor(z + dz))
                if c in p.v or c in p.glow:
                    q = c
                    break
            if q:
                p.put(q, colour("gold", 5), True)


def thunder_fruit(stage):
    """A small twisted tree, struck once; its fruits keep the lightning."""
    p = Plant(stage, 6)
    high = (4, 7, 10, 11)[stage]
    if stage == SPROUT:
        p.stem((0, 0, 0), (0, 0, high), "storm_wood", 1.4)
        for a in around(3, 0.3):
            p.leaf((0, 0, high), a, 2.8, 1.7, "storm_leaf", 0.6, 0.5, 2.6)
        return p
    trunk = [(0, 0, 0), (1.2, 0.3, high * 0.33), (-0.9, -0.3, high * 0.66), (0.3, 0.2, high)]
    for a, b in zip(trunk, trunk[1:]):
        p.stem(a, b, "storm_wood", 1.0, thick=0.0 if stage == YOUNG else 0.6)
    if stage >= MATURE:
        for a in around(4, 0.4):
            p.stem((0, 0, 1), (3.2 * math.cos(a), 3.2 * math.sin(a), 0), "storm_wood", 0.8)
    tips = []
    for i, a in enumerate(around(2 + stage, 0.7)):
        z = high * (0.55 + 0.42 * (i % 2))
        reach = 2.6 + 0.8 * stage
        tip = (reach * math.cos(a), reach * math.sin(a), z + 1.8)
        p.stem((0, 0, z - 1), tip, "storm_wood", 1.2, (0, 0, -0.5))
        tips.append(tip)
        for b in around(4, a + 0.4):
            p.leaf(tip, b, 2.7 + 0.35 * stage, 2.0, "storm_leaf", 0.55, 0.7, 2.7, vein="thunder")
    for b in around(5, 0.2):
        p.leaf((0.3, 0.2, high), b, 3.2 + 0.3 * stage, 2.2, "storm_leaf", 0.7, 0.5, 3.2, vein="thunder")
    if stage >= MATURE:
        for i, (x, y, z) in enumerate(tips[:3 if stage == MATURE else 5]):
            r = 1.5 if stage == MATURE else 1.9
            at = (x * 0.95, y * 0.95, z - r - 0.9)
            p.ball(at, r, "thunder", 2.0, p.old or i % 2 == 0)
            if p.old:
                bolt(p, at, r)
    return p


def ice_flower(stage):
    """A lotus of clear ice; its heart is warm."""
    p = Plant(stage, 7)
    if stage == SPROUT:
        for a in around(4, 0.4):
            p.leaf((0, 0, 0), a, 3.2, 1.5, "ice_leaf", 1.0, 0.3, 2.6)
        return p
    high = (0, 5, 7, 8)[stage]
    for a in around(5 + stage, 0.2):
        p.leaf((0, 0, 0.4), a, 4.6 + 0.7 * stage, 2.4, "ice_leaf", 0.45, 0.55, 2.2)
    p.stem((0, 0, 0), (0, 0, high), "ice_leaf", 2.0)
    rings = {YOUNG: ((5, 2.6, 1.9),), MATURE: ((7, 5.2, 0.45), (6, 3.6, 1.0)), ANCESTRAL: ((8, 6.6, 0.35), (7, 5.0, 0.8), (6, 3.4, 1.2))}[stage]
    for k, (petals, length, steep) in enumerate(rings):
        for a in around(petals, k * 0.45):
            p.leaf((0, 0, high + k * 0.5), a, length, 2.3, "ice", steep, 0.25, 1.9 + 0.7 * k, vein="")
    if stage >= MATURE:
        p.ball((0, 0, high + (2.6 if stage == MATURE else 3.2)), 1.4 if stage == MATURE else 2.0, "gold" if p.old else "ice", 2.8, True)
        if p.old:
            for q in [q for q in p.v if q[2] >= high - 1 and math.hypot(q[0] + 0.5, q[1] + 0.5) > 5.6]:
                p.put(q, colour("gold", 3), True)
        for i, a in enumerate(around(6, 0.3)):                      # shards that stand around it
            r = 4.6 + (i % 2)
            for z in range(1 + (i % 3)):
                p.put((r * math.cos(a), r * math.sin(a), z), colour("ice", 2.5 + z), stage == ANCESTRAL and i % 2 == 0)
    return p


def heartbreak(stage):
    """A vine that climbs on itself, with trumpets of a warm yellow: nothing says that it kills."""
    p = Plant(stage, 8)
    high, turns, wide = ((4, 0.6, 0.8), (8, 1.2, 1.7), (12, 1.8, 2.3), (14, 2.3, 2.7))[stage]
    strands = 1 if stage == SPROUT else 2
    for s in range(strands):
        path = []
        for i in range(90):
            t = i / 89
            a = s * math.pi + turns * 2 * math.pi * t
            r = wide * (1 - 0.45 * t) if stage else 0.4
            q = (r * math.cos(a), r * math.sin(a), high * t)
            path.append((q, a))
            p.put(q, colour("heart_leaf", 0.8 + 1.4 * t + 0.4 * blotch(*q, 2)))
        for k in range(1, 2 + 2 * stage):
            q, a = path[min(89, int(89 * k / (1 + 2 * stage)))]
            for side in (-0.5, 0.6):                                # leaves by pairs, shaped like hearts
                p.leaf(q, a + side * 1.5, 2.6 + 0.5 * stage, 2.5 if stage else 1.6, "heart_leaf", 0.35, 0.7, 2.6 + 0.3 * (k % 2))
        if stage >= YOUNG:
            for k in range(stage + (1 if p.old else 0)):
                q, a = path[int(89 * (0.35 + 0.62 * k / max(1, stage)))] if k <= stage else path[-1]
                out = (math.cos(a), math.sin(a))
                for d in range(4):                                  # a trumpet, that opens outwards
                    c = (q[0] + out[0] * (1.4 + d), q[1] + out[1] * (1.4 + d), q[2] + 0.9 + 0.25 * d)
                    if d < 3:
                        p.ball(c, 0.7 + 0.2 * d, "heart_flower", 0.6 + d, p.old and d == 0)
                    else:
                        for u in range(-2, 3):
                            for w in range(-2, 3):
                                if abs(u) + abs(w) <= 2:
                                    heart = u == 0 and w == 0
                                    p.put((c[0] - out[1] * u, c[1] + out[0] * u, c[2] + w), colour("berry", 1.5) if heart else colour("heart_flower", 2.8 + 0.5 * abs(w)), p.old and not heart)
    return p


def hood(p, at, a, glow):
    """A flower of aconite: a monk's hood over a drop of venom."""
    out = (math.cos(a), math.sin(a))
    x, y, z = at
    p.ball((x + out[0] * 0.9, y + out[1] * 0.9, z + 0.5), 1.25, "aconite", 2.6, squash=1.15)
    p.put((x + out[0] * 2.1, y + out[1] * 2.1, z + 0.2), colour("aconite", 4.4))
    p.put((x + out[0] * 1.6, y + out[1] * 1.6, z - 0.9), colour("venom", 2.6 if glow else 1.4), True)


def aconite(stage):
    """Hooded flowers, almost black, along a straight stem over leaves cut like claws."""
    p = Plant(stage, 9)
    high = (3, 8, 12, 14)[stage]
    for a in around(3 + 2 * stage, 0.3):
        for side in (-0.35, 0, 0.35):
            p.leaf((0, 0, 1 + 0.4 * stage), a + side, (2.6, 4.0, 5.2, 5.8)[stage] * (1 if side == 0 else 0.8), 1.1, "aconite_leaf", 0.5, 0.6, 2.4 + side)
    p.stem((0, 0, 0), (0, 0, high), "aconite_leaf", 1.2)
    if stage >= YOUNG:
        count = {YOUNG: 3, MATURE: 7, ANCESTRAL: 10}[stage]
        for i in range(count):
            t = i / count
            hood(p, (0, 0, high * (0.45 + 0.55 * t)), i * 2.4, p.old)
        p.ball((0, 0, high + 0.4), 0.9, "aconite", 3.4)
    if stage >= MATURE:                                             # a second, lower stem
        for sx, sy, h in ((-3.4, 1.6, 7), (3.2, 2.0, 9))[0 if p.old else 1:]:
            p.stem((sx * 0.3, sy * 0.3, 0), (sx, sy, h), "aconite_leaf", 1.2)
            for i in range(3):
                hood(p, (sx, sy, h - 3 + i * 1.7), i * 2.1 + sx, p.old)
    return p


def trumpet(p, at, length, wide, old):
    """A white trumpet that hangs with its mouth down, a pale light inside."""
    x, y, z = at
    for d in range(length):
        t = d / max(1, length - 1)
        r = 0.7 + (wide - 0.7) * t ** 1.8
        for u in range(-5, 6):
            for w in range(-5, 6):
                far = math.hypot(u + 0.5, w + 0.5)
                if far <= r and (far > r - 1.1 or d < 2):
                    p.put((x + u, y + w, z - d), colour("gold", 3.6) if old and d == length - 1 else colour("moon", 0.8 + 3 * t + 0.4 * blotch(u, w, d, 2)), t > 0.55)
    p.put((x, y, z - length + 1), colour("moon", 4), True)


def datura(stage):
    """A low bush that only wakes under the moon; its flowers hang like lanterns."""
    p = Plant(stage, 10)
    high = (3, 7, 11, 13)[stage]
    if stage == SPROUT:
        p.stem((0, 0, 0), (0, 0, high), "moon_leaf", 1.6)
        for a in around(3, 0.5):
            p.leaf((0, 0, high), a, 3.0, 1.9, "moon_leaf", 0.6, 0.5, 2.6)
        return p
    p.stem((0, 0, 0), (0.4, 0, high), "moon_leaf", 0.8, (0.8, 0.4, 0), 0.0 if stage == YOUNG else 0.6)
    arms = 2 + stage
    for i, a in enumerate(around(arms, 0.4)):
        z = high * (0.62 + 0.3 * (i % 2))
        reach = 3.0 + 0.7 * stage
        tip = (reach * math.cos(a), reach * math.sin(a), z + 1.6)
        p.stem((0.2, 0, z - 1.5), tip, "moon_leaf", 1.2, (0, 0, 0.9))
        for b in (a - 0.8, a + 0.8, a + math.pi):
            p.leaf(tip, b, 3.0 + 0.3 * stage, 2.4, "moon_leaf", 0.5, 0.7, 2.5 + 0.3 * (i % 2))
        if i % 2 == 0 or stage >= MATURE:
            size = {YOUNG: (4, 1.7), MATURE: (5, 2.1), ANCESTRAL: (6, 2.5)}[stage]
            trumpet(p, (tip[0] * 0.92, tip[1] * 0.92, tip[2] - 1), min(size[0], int(tip[2]) - 1), size[1], p.old)
    for b in around(5, 0.1):
        p.leaf((0.4, 0, high), b, 3.4 + 0.3 * stage, 2.5, "moon_leaf", 0.6, 0.55, 3.0)
    return p


def dawn_ginseng(stage):
    """Leaves of old gold around a flower like the rising sun, on a root that glows from within."""
    p = Plant(stage, 11)
    high, hands, size = ((3, 1, 2.6), (6, 3, 3.8), (8, 4, 4.6), (9, 5, 5.2))[stage]
    if stage >= MATURE:
        p.ball((0, 0, 0.4), 2.2 if stage == MATURE else 2.8, "root", 3.4, squash=0.8)
        for a in around(4, 0.2):
            p.stem((0, 0, 1), (3.8 * math.cos(a), 3.8 * math.sin(a), 0.1), "dawn" if p.old else "root", 1.6)
    p.stem((0, 0, 0), (0, 0, high), "dawn_leaf", 1.6)
    for h, a in enumerate(around(hands, 0.3) if hands > 1 else [0.0]):
        reach = 0 if hands == 1 else 2.8 + 0.4 * stage
        tip = (reach * math.cos(a), reach * math.sin(a), high - 2.5 + (h % 2))
        p.stem((0, 0, high - 4 if stage else high - 1), tip, "dawn_leaf", 1.8, (0, 0, 0.6))
        for i, b in enumerate(around(5 if stage else 3, a)):
            p.leaf(tip, b, size * (0.9 if i in (0, 1, 4) else 0.6), 1.7, "dawn_leaf", 0.3, 0.7, 2.4 + 0.4 * (h % 2), vein="dawn")
    if stage >= YOUNG:                                              # the sun: rays all around a disc
        top = high + (2 if stage == YOUNG else 3)
        p.stem((0, 0, high), (0, 0, top), "dawn_leaf", 2.4)
        rays, length = {YOUNG: (6, 2.4), MATURE: (10, 4.4), ANCESTRAL: (12, 5.6)}[stage]
        for i, a in enumerate(around(rays, 0.1)):
            p.leaf((0, 0, top), a, length * (1 if i % 2 == 0 else 0.75), 1.5, "dawn", 0.55, 0.1, 1.2 + 0.7 * (i % 2), vein="")
        p.ball((0, 0, top + 0.8), {YOUNG: 1.1, MATURE: 1.7, ANCESTRAL: 2.1}[stage], "dawn", 3.6, True, squash=0.8)
    return p


def bloom(p, at, r, petals=6, turn=0.0):
    """An open lily, a pearl of dew in its heart."""
    for ring, (steep, length) in enumerate(((0.5, r), (1.1, r * 0.72))):
        for i, a in enumerate(around(petals, turn + ring * math.pi / petals)):
            p.leaf(at, a, length, 2.2, "lily", steep, 0.25, 1.2 + 0.9 * ring, vein="gold" if i % 2 else "")
    p.ball((at[0], at[1], at[2] + r * 0.45), 0.9 if r < 5 else 1.35, "drop", 1.9, True)


def moon_lily(stage):
    """Round leaves close to the ground, and pale flowers above that hold the dew of the night."""
    p = Plant(stage, 12)
    pads = {SPROUT: 2, YOUNG: 4, MATURE: 6, ANCESTRAL: 7}[stage]
    for i, a in enumerate(around(pads, 0.4)):
        reach = (2.0, 3.0, 4.0, 4.6)[stage] * (1 if i % 2 else 0.72)
        r = (1.6, 2.1, 2.6, 3.0)[stage] * (0.85 if i % 2 else 1)
        x, y, z = reach * math.cos(a), reach * math.sin(a), 1 + (i * 2) % 3
        p.stem((0, 0, 0), (x, y, z), "lily_leaf", 1.2)
        for u in range(-4, 5):
            for w in range(-4, 5):
                far = math.hypot(u, w)
                notch = abs(math.atan2(w, u) - math.atan2(math.sin(a), math.cos(a))) < 0.35 and far > 0.8
                if far <= r and not notch:
                    edge = far > r - 0.9
                    c = colour("drop", 1.6) if p.old and edge and (u + w) % 3 == 0 else colour("lily_leaf", 2.4 + (1.1 if edge else 0) + 0.6 * blotch(u, w, i, 1.7))
                    p.put((x + u, y + w, z + (1 if edge and stage >= MATURE else 0)), c, p.old and edge and (u + w) % 3 == 0)
    if stage == SPROUT:
        p.stem((0, 0, 0), (0, 0, 3.6), "lily_leaf", 2.4)
        return p
    flowers = {YOUNG: ((0, 0, 8, 3.4),), MATURE: ((0.5, 0, 11, 5.2), (-4, -2.4, 7, 3.2)),
               ANCESTRAL: ((0.5, 0.4, 13, 6.0), (-4.4, -2.6, 9, 3.8), (4.2, -3.2, 7, 3.4))}[stage]
    for i, (x, y, z, r) in enumerate(flowers):
        p.stem((x * 0.2, y * 0.2, 0), (x, y, z), "lily_leaf", 1.8, (0.7 * (1 if i % 2 else -1), 0, 0), 0.6 if i == 0 and stage >= MATURE else 0.0)
        bloom(p, (x, y, z), r, 6, i * 0.5)
    return p


def shelf(p, at, r, face, old):
    """A cap of lingzhi: half a disc, lacquered in rings, with a pale rim."""
    x, y, z = at
    ux, uy = math.cos(face), math.sin(face)
    n = int(r) + 2
    for u in range(-n, n + 1):
        for w in range(-n, n + 1):
            out, side = u * ux + w * uy, -u * uy + w * ux
            far = math.hypot(out, side * 0.86)
            if far > r or out < -0.35 * r:
                continue
            t = far / r
            up = round(0.9 * (1 - t) + 0.8 * max(0, t - 0.55))
            if t > 1 - 1.15 / r:
                p.put((x + u, y + w, z + up), colour("gold" if old else "lingzhi_rim", 3 + 0.5 * blotch(u, w, 0, 1.5)), old)
            else:
                rings = 0.9 * math.cos(far * 2.3)
                p.put((x + u, y + w, z + up), colour("lingzhi", 2.8 + rings + 0.4 * blotch(u, w, 1, 2)))
                p.put((x + u, y + w, z + up - 1), colour("lingzhi_rim", 0.7 + 0.5 * blotch(u, w, 2, 1.5)))


def lingzhi(stage):
    """Lacquered caps one above the other, like the steps of a temple."""
    p = Plant(stage, 13)
    caps = {SPROUT: ((0, 0, 2, 1.7, -1.4),), YOUNG: ((0, 0, 5, 3.6, -1.2), (1, 0, 2, 2.2, 0.6)),
            MATURE: ((0, 0.5, 9, 5.2, -1.4), (-1, 0, 5, 3.8, -2.7), (1, 0, 3, 3.4, 0.1)),
            ANCESTRAL: ((0, 0.8, 12, 6.2, -1.4), (-1, 0.4, 8, 4.8, -2.7), (1, 0.4, 5, 4.4, 0.0), (0, 1, 3, 3.6, 1.7))}[stage]
    if stage >= MATURE:
        p.moss(3.6 + stage * 0.3, "lingzhi", 0.8)
    for x, y, z, r, face in caps:
        p.stem((0, 1 if stage else 0, 0), (x, y, z), "lingzhi", 1.0, (0.5 * math.cos(face), 0.4, 0), 0.8 if stage >= YOUNG else 0.0)
    for x, y, z, r, face in reversed(caps):
        shelf(p, (x, y, z), r, face, p.old)
    return p


PLANTS = {
    "ginseng": ginseng, "millennial_ginger": ginger, "spirit_dew_grass": dew_grass, "shadow_mushroom": mushroom,
    "thunder_essence_fruit": thunder_fruit, "primordial_blood_ginger": blood_ginger, "ice_soul_flower": ice_flower,
    "heartbreak_grass": heartbreak, "black_aconite": aconite, "moon_datura": datura,
    "dawn_ginseng": dawn_ginseng, "moon_dew_lily": moon_lily, "blood_lingzhi": lingzhi,
}


# ============================================================================= PICKED
def centred(p, drop=0):
    """Around the middle of the item."""
    p.v = {(x, y, z - drop): c for (x, y, z), c in p.v.items()}
    p.glow = {(x, y, z - drop): c for (x, y, z), c in p.glow.items()}
    return p


def veins(p, name, share, tone=3.4, seed=0):
    """Threads of gold on the skin of an old root."""
    if p.old:
        for q in list(p.v):
            if abs(blotch(*q, 3.2, 11 + seed)) < share:
                p.put(q, colour(name, tone + 1.4 * blotch(*q, 2)), True)


def ginseng_root(stage):
    """A little man: that is what the good ones look like."""
    p = Plant(stage, 21)
    k = (0, 0.82, 1.0, 1.12)[stage]
    p.ball((0, 0, 1.4 * k), 2.7 * k, "root", 3.2, squash=1.35)
    p.ball((0, 0, -1.6 * k), 2.3 * k, "root", 3.0, squash=1.2)
    for s in (-1, 1):
        p.stem((s * 1.2, 0, -3 * k), (s * 3.0 * k, 0, -8 * k), "root", 2.6, (s * 0.5, 0, 0), 0.6)
        p.stem((s * 3.0 * k, 0, -7.6 * k), (s * 4.4 * k, -0.5, -8.6 * k), "root", 1.8)
        p.stem((s * 1.8, 0, 2.4 * k), (s * 5.4 * k, -0.3, -1.2 * k), "root", 2.6, (s * 0.9, 0, 0.8), 0.6 if stage > YOUNG else 0)
        if stage >= MATURE:
            p.stem((s * 5.0 * k, 0, -0.6 * k), (s * 6.4 * k, 0.4, -3.4 * k), "root", 1.8)
    for q in [q for q in p.v if q[2] % 3 == 0 and blotch(*q, 1.4, 3) > 0.1]:       # wrinkles
        p.put(q, colour("root", 1.4))
    veins(p, "gold", 0.1)
    p.stem((0, 0, 4.4 * k), (0, 0, 6.2 * k), "leaf", 2.2)
    for i, a in enumerate(around(3 + stage, 0.5)):
        p.leaf((0, 0, 6 * k), a, 3.4 + 0.5 * stage, 2.0, "leaf", 0.75, 0.5, 3.0)
    for i in range((0, 1, 3, 5)[stage]):
        a = i * 2.4
        p.put((math.cos(a), math.sin(a) - 0.5, 7.2 * k + (i % 2)), colour("berry", 2.4 + 0.6 * (i % 2)), p.old)
    return p


def ginger_root(stage, name="root", tip="ginger_leaf", vein="gold", seed=22):
    p = Plant(stage, seed)
    k = (0, 0.85, 1.0, 1.14)[stage]
    knobs = [(-4.6, 0.2, -2.6, 2.0), (-2.0, 0, -2.0, 2.4), (0.8, 0.1, -1.6, 2.6), (3.8, 0, -1.2, 2.2),     # it lies along the ground
             (-3.0, -0.2, 1.2, 1.7), (1.6, -0.3, 1.8, 1.8), (5.6, 0, 0.8, 1.6)]                              # and sends fingers up
    if stage >= MATURE:
        knobs += [(-3.6, -0.3, 3.4, 1.5), (2.4, -0.2, 4.4, 1.5), (0.2, 0.3, -4.4, 1.5)]
    if p.old:
        knobs += [(-6.4, 0, -0.4, 1.5), (6.4, 0, 3.0, 1.3), (3.2, -0.2, 6.2, 1.2)]
    for x, y, z, r in knobs:
        p.ball((x * k, y * k, z * k), r * k, name, 3.1)
    for x, y, z, r in knobs[4:]:                                    # cut ends and buds
        up = 1 if z > 0 else -1
        p.put((x * k, y * k - 0.5, (z + up * r * 0.9) * k), colour(tip, 4.2))
        p.put((x * k - 0.9, y * k - 0.5, (z + up * r * 0.8) * k), colour(tip, 3.4))
    for q in [q for q in p.v if (q[0] + 2 * q[2]) % 5 == 0]:        # rings of the skin
        p.put(q, colour(name, 1.9 + 0.5 * blotch(*q, 2)))
    veins(p, vein, 0.1, seed=1)
    return p


def blood_root(stage):
    p = ginger_root(stage, "blood", "ember", "ember", 23)
    for q in [q for q in p.v if blotch(*q, 1.7, 5) > (0.62 if stage < MATURE else 0.52)]:
        p.put(q, colour("ember", 2.2 + blotch(*q, 1)), True)
    return p


def dew_sprig(stage):
    p = Plant(stage, 24)
    blades = (0, 5, 7, 9)[stage]
    for i in range(blades):
        t = i / (blades - 1) - 0.5
        tip = (t * 13, (i % 3 - 1) * 1.2, 7.2 - 9 * t * t)
        end = None
        for u, q in p.curve((t * 1.6, 0, -7.5), tip, (-t * 2.4, 0, 1.5), 50):
            gold = p.old and i % 2 == 1 and u > 0.4
            for dx in (0, 1) if u < 0.75 else (0,):
                p.put((q[0] + dx, q[1], q[2]), colour("gold", 2 + 3 * u) if gold else colour("dew_leaf", 0.8 + 3.8 * u + 0.5 * dx), gold)
            end = q
        if i % 2 == 0 or stage >= MATURE:
            p.ball((end[0] + 0.5, end[1], end[2] - 0.6), 0.95 if stage < ANCESTRAL else 1.25, "drop", 1.6, True)
    for x in range(-2, 3):                                          # tied with a red thread
        for y in (-1, 0, 1):
            p.put((x, y, -4), colour("berry", 1.6 + 0.4 * x))
    return p


def picked_mushroom(stage):
    p = Plant(stage, 25)
    r = (0, 4.2, 5.4, 6.4)[stage]
    for z in range(-7, 1):
        w = 1.5 + 0.7 * (z < -5) - 0.15 * (z > -2)
        for u in range(-3, 3):
            for s in range(-3, 3):
                if math.hypot(u + 0.5, s + 0.5) <= w:
                    p.put((u, s, z), colour("stipe", 2.0 + 0.2 * z + 1.5 + 0.7 * blotch(u, s, z, 1.6) - 0.9 * (u > 0)))
    tall = round(r)
    for k in range(-1, tall):
        ring = r * math.sqrt(max(0.0, 1 - (max(k, 0) / tall) ** 2)) + (0.3 if k == -1 else 0)
        for u in range(-8, 8):
            for s in range(-8, 8):
                d = math.hypot(u + 0.5, s + 0.5)
                if d <= ring and not (k == -1 and d < ring - 1.3):
                    if blotch(u, s, k, 1.4, 4) > 0.36 and k >= 0:
                        p.put((u, s, k + 1), colour("gold", 4) if p.old and (u + k) % 2 else colour("spore", 1.3 + blotch(u, s, k, 1)), True)
                    else:
                        p.put((u, s, k + 1), colour("cap", 0.9 + 3.7 * max(k, 0) / tall + 0.5 * blotch(u, s, k, 2)))
    for u in range(-7, 7):
        for s in range(-7, 7):
            if 2 < math.hypot(u + 0.5, s + 0.5) < r - 1 and (u + s) % 2 == 0:
                p.put((u, s, 0), colour("spore", 0.8), True)
    return centred(p, 0 if stage < ANCESTRAL else 1)


def picked_fruit(stage):
    p = Plant(stage, 26)
    r = (0, 4.0, 5.0, 5.8)[stage]
    p.ball((0, 0, -1), r, "thunder", 1.2, squash=0.95, grain=0.7)
    for q in list(p.v):                                             # lightning runs under its skin
        a = math.atan2(q[1] + 0.5, q[0] + 0.5)
        path = 1.7 * math.sin(3 * a) + 0.9 * math.sin(7 * a + 1) - 1
        if abs(q[2] + 0.5 - path) < 0.75:
            p.put(q, colour("gold", 3.4 if stage < ANCESTRAL else 5), True)
        elif p.old and abs(q[2] + 0.5 - path - 3) < 0.6 and math.sin(5 * a) > 0:
            p.put(q, colour("gold", 4), True)
    p.stem((0, 0, r - 1.8), (0.8, 0, r + 1.8), "storm_wood", 1.8)
    for a in (0.2, 2.6, 4.4)[:1 + stage]:
        p.leaf((0.4, 0, r - 0.2), a, 4.2, 2.3, "storm_leaf", 0.5, 0.5, 3.0, vein="thunder")
    return p


def picked_flower(stage):
    p = Plant(stage, 27)
    k = (0, 0.8, 1.0, 1.1)[stage]
    p.stem((0.5, 0, -8), (0, 0, -1), "ice_leaf", 1.8, (0.8, 0, 0))
    for a in (0.3, 2.9):
        p.leaf((0.6, 0, -5), a, 4.6 * k, 2.2, "ice_leaf", 0.7, 0.4, 2.6)
    for i, (petals, length, steep) in enumerate(((8, 7.4, 0.4), (7, 5.6, 0.85), (6, 3.8, 1.3))[0 if stage > YOUNG else 1:]):
        for a in around(petals, i * 0.4):
            p.leaf((0, 0, -1 + i * 0.5), a, length * k, 2.6, "ice", steep, 0.25, 1.7 + 0.8 * i, vein="")
    p.ball((0, 0, 2.2 if stage > YOUNG else 3.4), 1.7 * k, "gold" if stage >= MATURE else "ice", 2.8, True)
    if p.old:                                                       # its petals end in gold
        for q in [q for q in p.v if q[2] > -3 and math.hypot(q[0] + 0.5, q[1] + 0.5) > 6.4]:
            p.put(q, colour("gold", 3), True)
    return centred(p, 1)


def heartbreak_sprig(stage):
    p = Plant(stage, 28)
    k = (0, 0.85, 1.0, 1.12)[stage]
    p.stem((-1, 0, -8), (0.5, 0, 6 * k), "heart_leaf", 1.2, (2.2, 0, 0))
    for i in range(2 + stage):
        z = -5.5 + 9 * k * i / (1 + stage)
        side = 1 if i % 2 else -1
        p.leaf((0.8, 0, z), 0 if side > 0 else math.pi, 5.2 * k, 3.2, "heart_leaf", 0.55, 0.5, 2.7)
    for i, (x, z) in enumerate(((0.5, 6), (-4.2, 3.4), (4.8, 2.0), (-3.2, 7.4))[:1 + stage]):
        p.stem((0.8, 0, z - 3), (x, 0, z), "heart_leaf", 2.0)
        for u in range(-3, 4):
            for w in range(-3, 4):
                if abs(u) + abs(w) <= 3 and not (abs(u) == 3 or abs(w) == 3) or (u, w) in ((0, 3), (3, 0), (-3, 0), (0, -3)):
                    heart = abs(u) + abs(w) <= 1
                    p.put((x + u, -1.5 + 0.3 * (abs(u) + abs(w)), z + w), colour("berry", 1 + (u + w) % 2) if heart else colour("heart_flower", 1.6 + 0.8 * (abs(u) + abs(w))), p.old and not heart)
    return p


def aconite_spike(stage):
    p = Plant(stage, 29)
    k = (0, 0.85, 1.0, 1.1)[stage]
    p.stem((0, 0, -8), (0, 0, 7 * k), "aconite_leaf", 1.6)
    for a in (0.2, 2.9):
        for side in (-0.4, 0, 0.4):
            p.leaf((0, 0, -5), a + side, 5.0 * k, 1.3, "aconite_leaf", 0.7, 0.4, 2.8)
    count = (0, 5, 8, 11)[stage]
    for i in range(count):
        hood(p, (0, 0, -2 + 8.6 * k * i / count), i * 2.4, p.old)
    p.ball((0, 0, 7.4 * k), 1.0, "aconite", 3.6)
    return p


def datura_flower(stage):
    p = Plant(stage, 30)
    k = (0, 0.85, 1.0, 1.12)[stage]
    p.stem((2, 0, 8), (0, 0, 4 * k), "moon_leaf", 1.6, (0.8, 0, 0.6))
    for a in (0.3, 2.7, 4.3):
        p.leaf((0.6, 0, 5 * k), a, 5.2 * k, 2.8, "moon_leaf", 0.4, 0.6, 2.8)
    trumpet(p, (0, 0, 4 * k), round(10 * k), 4.6 * k, p.old)
    for a in around(5, 0.3):                                        # five points around the mouth
        q = (5.0 * k * math.cos(a), 5.0 * k * math.sin(a), 4 * k - round(10 * k) + 1.5)
        p.ball(q, 0.9, "gold" if p.old else "moon", 3.2, True)
    return centred(p, -1)


def dawn_root(stage):
    """The root of the dawn: a body with its limbs, a small sun on its head."""
    p = Plant(stage, 41)
    k = (0, 0.8, 1.0, 1.1)[stage]
    p.ball((0, 0, 0), 3.0 * k, "root", 2.8, squash=1.35)
    for x, z, bend in ((-3.6, -7.6, 0.8), (3.2, -7.2, -0.8), (-6, -1.2, 1.4), (6, -2, 1.2))[:2 + stage]:
        p.stem((0.3 * x, 0, -1.5 if z < -3 else 1.4), (x * k, 0, z * k), "root", 2.6, (0, 0, bend * 0.4), 0.8)
    veins(p, "dawn", 0.07)
    for i, a in enumerate(around(8 + 2 * stage, 0.2)):
        p.leaf((0, 0, 4.4 * k), a, (3.2 + (i % 2)) * k, 1.4, "dawn", 0.8, 0.1, 1.3 + 0.6 * (i % 2), vein="")
    p.ball((0, 0, 5.6 * k), 1.6 * k, "dawn", 3.8, True)
    return p


def picked_lily(stage):
    p = Plant(stage, 42)
    k = (0, 0.8, 0.95, 1.05)[stage]
    p.stem((1, 0, -8), (0, 0, 0), "lily_leaf", 1.8, (0.9, 0, 0), 0.6)
    for a in (0.2, 2.8):
        p.leaf((0.8, 0, -6), a, 5.4 * k, 2.8, "lily_leaf", 0.6, 0.4, 2.8, vein="drop")
    bloom(p, (0, 0, -0.5), 7.0 * k)
    return p


def picked_lingzhi(stage):
    p = Plant(stage, 43)
    k = (0, 0.8, 1.0, 1.12)[stage]
    p.stem((1.5, 1, -8), (0, 1, 1), "lingzhi", 1.4, (1.4, 0, 0), 0.8)
    if stage >= MATURE:
        p.stem((1.2, 1, -4), (4, 0, -2), "lingzhi", 1.4)
        shelf(p, (4, 0, -2), 3.4, -0.9, p.old)
    shelf(p, (0, 1.5, 2), 6.8 * k, -1.6, p.old)
    return p


PICKED = {
    "ginseng": ginseng_root, "millennial_ginger": ginger_root, "spirit_dew_grass": dew_sprig, "shadow_mushroom": picked_mushroom,
    "thunder_essence_fruit": picked_fruit, "primordial_blood_ginger": blood_root, "ice_soul_flower": picked_flower,
    "heartbreak_grass": heartbreak_sprig, "black_aconite": aconite_spike, "moon_datura": datura_flower,
    "dawn_ginseng": dawn_root, "moon_dew_lily": picked_lily, "blood_lingzhi": picked_lingzhi,
}


# ============================================================================= THE SANDALWOOD BOX
CLOUD = ("..##...",
         ".#..#..",
         ".#.##.#",
         "#.....#",
         "#######")


def box():
    p = Plant(MATURE, 31)
    x0, x1, y0, y1, z0, z1 = -7, 6, -5, 4, -5, 4
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                sides = (x in (x0, x1)) + (y in (y0, y1)) + (z in (z0, z1))
                if not sides:
                    continue
                grain = 0.9 * blotch(x, y * 2, z * 3.2, 5) + 0.35 * ((z * 2 + (x + y) // 5) % 3 == 0)
                c = colour("sandal", 2.9 + grain)
                if sides >= 2:
                    c = colour("sandal", 1.5 + 0.7 * blotch(x, y, z, 2.4))
                if z == 1 and (x in (x0, x1) or y in (y0, y1)):
                    c = colour("sandal", 0.2)                       # where the lid starts
                p.put((x, y, z), c)
    for sx in (x0, x1):                                             # brass corners
        for sy in (y0, y1):
            for z in (z0, z0 + 1, z1, z1 - 1):
                p.put((sx, sy, z), colour("gold", 2.4 + 0.5 * (z in (z0, z1))))
            for z in (z0, z1):
                p.put((sx + (1 if sx < 0 else -1), sy, z), colour("gold", 2.2))
                p.put((sx, sy + (1 if sy < 0 else -1), z), colour("gold", 2.2))
    for z in range(0, 3):                                           # jade clasp
        for x in (-1, 0):
            p.put((x, y0 - 1, z), colour("jade", 3 + z))
    for x in (-2, 1):
        p.put((x, y0 - 1, 1), colour("gold", 3))
    for j, row in enumerate(CLOUD):                                 # a cloud carved on the lid
        for i, c in enumerate(row):
            if c == "#":
                p.put((i - 4, 2 - j, z1), colour("gold", 3.2 + 0.4 * blotch(i, j, 0, 1)))
    for side in (-6, 2):                                            # and a leaf on each front panel
        for i, j in ((0, -3), (1, -2), (1, -3), (2, -2), (2, -1), (3, -1), (0, -2)):
            p.put((side + i, y0, j), colour("sandal", 4.6 + 0.4 * (i % 2)))
    return p


# ============================================================================= FILES
def cubes(cells):
    return {(x, z, -y - 1): np.tile(np.array(c), (6, 1)) for (x, y, z), c in cells.items()}


def joined(texts):
    """One mesh of several, each with its material."""
    out, corners = ["# Crafting The Dao - tools/models3d/spirit_herbs.py"], 0
    parts = []
    for name, text in texts:
        lines = text.splitlines()
        out += [line for line in lines if line.startswith(("v ", "vt "))]
        count = sum(line.startswith("v ") for line in lines)
        faces = ["f " + " ".join("/".join((str(int(a) + corners), str(int(b) + corners), n)) for a, b, n in
                                 (c.split("/") for c in line.split()[1:])) for line in lines if line.startswith("f ")]
        parts.append((name, faces))
        corners += count
    out += ["vn " + " ".join(str(d if k == axis else 0) for k in range(3)) for axis, d in voxel.FACES]
    for name, faces in parts:
        out += ["usemtl " + name] + faces
    return out


def filled(picture):
    """What no face uses takes the colours of the plant: the bits that fly when it breaks are cut anywhere in the picture."""
    pixels = np.array(picture)
    used = pixels.any(axis=2)
    pixels[~used] = pixels[used][np.random.default_rng(5).integers(0, used.sum(), (~used).sum())]
    return Image.fromarray(pixels)


def write_block(p, name):
    shapes = [(n, c) for n, c in (("plant", p.v), ("glow", p.glow)) if c]
    # a face between a part that shines and one that does not is never seen: each hides those of the other
    meshes, picture = voxel.build(*[(cubes(c), 1 / 16) for _, c in shapes])
    lines = joined([(n, m[0]) for (n, _), m in zip(shapes, meshes)])
    path = f"block/herb/{name}"
    file = path.split("/")[-1]
    save(f"models/{path}.obj", "\n".join([lines[0], f"mtllib {file}.mtl", f"o {file}"] + lines[1:]) + "\n")
    save(f"models/{path}.mtl", "newmtl plant\nKa 0 0 0\nKd 1 1 1\nmap_Kd #texture\n\nnewmtl glow\nKa 1 1 1\nKd 1 1 1\nmap_Kd #texture\n")
    save(f"models/{path}.json", json.dumps({
        "parent": "minecraft:block/block", "loader": "neoforge:obj", "model": f"ctdmod:models/{path}.obj", "flip_v": True,
        "automatic_culling": False, "emissive_ambient": True, "transform": {"translation": [0.5, 0, 0.5], "origin": "corner"},
        "textures": {"texture": f"ctdmod:{path}", "particle": f"ctdmod:{path}"}}, indent=2) + "\n")
    pathlib.Path(ASSETS + f"textures/{path}.png").parent.mkdir(parents=True, exist_ok=True)
    filled(picture).save(ASSETS + f"textures/{path}.png")
    return sum(m[1] for m in meshes)


def write_item(p, path):
    """A mesh and what shines on it, for item_looks/."""
    every = {**p.v, **p.glow}
    dark = {q: c if q in p.glow else (0, 0, 0) for q, c in every.items()}
    (mesh, faces), = voxel.build((cubes(every), 1 / 16))[0]
    picture = voxel.build((cubes(every), 1 / 16))[1]
    shine = voxel.build((cubes(dark), 1 / 16))[1]
    save(f"models/mesh/{path}.obj", mesh)
    folder = pathlib.Path(ASSETS + f"textures/mesh/{path}.png").parent
    folder.mkdir(parents=True, exist_ok=True)
    for suffix, image in (("", picture),) + ((("_glow", shine),) if p.glow else ()):
        image.save(ASSETS + f"textures/mesh/{path}{suffix}.png")
        save(f"textures/mesh/{path}{suffix}.png.mcmeta", json.dumps({"texture": {"blur": False}}) + "\n")
    return faces


# ============================================================================= A LOOK AT THEM
def picture_of(p, size=11, turn=0.0, room=(26, 26), foot=(13, 19)):
    """Seen from the front, a little from above and from the side, as in the inventory. In pixels of the model: how large the
    picture is, and where the origin is in it."""
    img = Image.new("RGBA", (size * room[0], size * room[1]), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    cells = {**p.v, **p.glow}
    a = math.radians(30 + turn)
    c, s, tilt = math.cos(a), math.sin(a), math.radians(25)

    def at(x, y, z):
        u, w = x * c + y * s, -x * s + y * c
        return size * (foot[0] + u), size * (foot[1] - z * math.cos(tilt) - w * math.sin(tilt))

    def depth(q):
        x, y, z = q
        return (-x * s + y * c) * math.cos(tilt) - z * math.sin(tilt)
    for q in sorted(cells, key=depth, reverse=True):
        x, y, z = q
        for normal, corners, shade in (((0, 0, 1), ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)), 1.0),
                                       ((0, -1, 0), ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)), 0.8),
                                       ((1, 0, 0), ((1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)), 0.6)):
            if tuple(np.add(q, normal)) in cells:
                continue
            k = 1.0 if q in p.glow else shade
            draw.polygon([at(x + i, y + j, z + h) for i, j, h in corners], tuple(int(255 * min(1, v * k)) for v in cells[q]) + (255,))
    return img


def look(path):
    size, rows = 7, []
    for name in (sys.argv[4:] or PLANTS):
        rows.append([picture_of(PLANTS[name](s), size) for s in range(4)] + [centred_look(PICKED[name](s), size) for s in (1, 2, 3)])
    w = size * 26
    sheet = Image.new("RGBA", (w * 7, w * len(rows)), (58, 66, 52, 255))
    for j, row in enumerate(rows):
        for i, img in enumerate(row):
            sheet.alpha_composite(img, (i * w, j * w))
    sheet.save(path)


def centred_look(p, size):
    return picture_of(centred(p, -8), size)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, plant in PLANTS.items():
        faces = [write_block(plant(stage), f"{name}_{STAGES[stage]}") for stage in range(4)]
        faces += [write_item(PICKED[name](stage), f"item/herb/{name}_{STAGES[stage]}") for stage in (1, 2, 3)]
        print(name, faces)
    print("sandalwood_box", write_item(box(), "item/sandalwood_box"))


if __name__ == "__main__":
    main()
