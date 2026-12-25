"""
The warrior of the Puppet Army, sculpted in small cubes: one mesh for each part that moves.

    python tools/models3d/formation_puppet.py       (plain Python: numpy and Pillow)

Units are cubes, x to the right of someone facing it, z up, y away from them; the origin is between its feet. The mesh
of a part has its origin at its joint. The joints and CELL are also in StonePuppetRenderer.
"""
import json
import math
from pathlib import Path

import numpy as np

import voxel

voxel.HOME = Path(__file__).resolve().parents[2].as_posix() + "/"        # before pixel_pots, which reads it

from pixel_pots import ASSETS, blotch, save                             # noqa: E402

FOLDER = "formation/puppet"
CELL = 1 / 26                                                       # the top of the helmet is 2 blocks high
PALETTES = {
    "clay": ("#3a1d14", "#5c2f1f", "#7f452d", "#a35f3e", "#bf7a52", "#d89a6e", "#edbd92"),
    "stone": ("#23262b", "#363b42", "#4d545c", "#69717a", "#8a929a", "#abb2b7", "#cfd3d4"),
    "gold": ("#4a2c0c", "#7a4d14", "#ab7420", "#d59f33", "#f0c456", "#ffe28a", "#fff4c4"),
    "cloth": ("#2a0b10", "#45111a", "#671a24", "#8c2830", "#ad3c3c", "#c95a50", "#e0806c"),
    "wood": ("#14110f", "#221c18", "#352b24", "#4a3d32", "#625243", "#7d6a57", "#998571"),
    "jade": ("#0c4a3a", "#137a5c", "#23b183", "#4be3ab", "#8bffd2", "#c8ffe9", "#f2fffa"),
}
LIGHT = 1.3                                                         # what shines is brighter than its colour
CORNER_SHADE = 0.055                                                # darker for each cube that stands in front
AROUND = [(i, j, k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)]


def mixed(name, tone):
    """A colour between two of a palette."""
    p = PALETTES[name]
    tone = max(0, min(len(p) - 1, tone))
    i = min(int(tone), len(p) - 2)
    a, b = (np.array([int(p[k][c:c + 2], 16) / 255 for c in (1, 3, 5)]) for k in (i, i + 1))
    return a + (b - a) * (tone - i)


class Part:
    def __init__(self, joint=(0, 0, 0)):
        self.joint = joint
        self.v = {}                                                 # (x, y, z) -> colour
        self.light = set()                                          # those that shine

    def put(self, x, y, z, name, tone, grain=0.45):
        self.v[(x, y, z)] = mixed(name, tone + grain * blotch(x, y, z, 2.5) + 0.12 * blotch(x, y, z, 0.7, 3))
        self.light.discard((x, y, z))

    def box(self, x, y, z, name, tone, cut=0, grain=0.45):
        """Both ends included. cut: how many cubes are taken off the upright edges. tone may depend on the place."""
        for i in range(x[0], x[1] + 1):
            for j in range(y[0], y[1] + 1):
                if min(i - x[0], x[1] - i) + min(j - y[0], y[1] - j) >= cut:
                    for k in range(z[0], z[1] + 1):
                        self.put(i, j, k, name, tone(i, j, k) if callable(tone) else tone, grain)

    def shine(self, x, y, z, tone):
        self.v[(x, y, z)] = mixed("jade", tone)
        self.light.add((x, y, z))

    def crack(self, *cells):
        for c in cells:
            if c in self.v:
                self.shine(*c, 3.6)

    def front(self, x, z):
        return min(c[1] for c in self.v if c[0] == x and c[2] == z)

    def mirror(self):
        self.v = {(-1 - x, y, z): c for (x, y, z), c in self.v.items()}
        self.light = {(-1 - x, y, z) for x, y, z in self.light}

    # ------------------------------------------------------------------------------------------ writing
    def faces(self, cells):
        """The colours of the six faces of each cube, y up, darker in the corners."""
        solid, out = set(cells), {}
        jx, jy, jz = self.joint
        for (x, y, z), c in cells.items():
            sides = []
            for axis, d in voxel.FACES:                             # of the mesh: its y is z, its z is -y
                n = ((d, 0, 0), (0, 0, d), (0, -d, 0))[axis]
                near = 0 if (x, y, z) in self.light else sum(
                    (x + n[0] + i, y + n[1] + j, z + n[2] + k) in solid for i, j, k in AROUND
                    if i * n[0] + j * n[1] + k * n[2] == 0)
                sides.append(c * (1 - CORNER_SHADE * near))
            out[(x - jx, z - jz, -(y - jy) - 1)] = np.array(sides)
        return out

    def write(self, name):
        grey = {c: np.full(3, colour.mean() * 0.8 + 0.07) for c, colour in self.v.items()}
        whole = self.faces(self.v)
        joint = self.joint
        lit = {(x - joint[0], z - joint[2], -(y - joint[1]) - 1) for x, y, z in self.light}
        write(name, {c: sides for c, sides in whole.items() if c not in lit}, whole)
        if lit:                                                     # drawn apart, in full light
            write("light/" + name, {c: np.minimum(whole[c] * LIGHT, 1) for c in lit})
        grey = self.faces(grey)
        write("statue/" + name, grey, grey)


def write(name, near, far=None):
    """Writes a mesh, and a lighter one seen from afar whose cubes are twice as big, made from the cubes of far."""
    big = {}
    for (x, y, z), sides in (far or {}).items():
        big.setdefault((x // 2, y // 2, z // 2), []).append(sides)
    big = {c: np.mean(sides, 0) for c, sides in big.items() if len(sides) >= 3}
    meshes, picture = voxel.build(*([(near, CELL), (big, CELL * 2)] if far else [(near, CELL)]))
    path = f"{FOLDER}/{name}"
    save(f"models/mesh/{path}.obj", meshes[0][0])
    if far:
        save(f"models/mesh/{path}_far.obj", meshes[1][0])
    save(f"textures/mesh/{path}.png.mcmeta", json.dumps({"texture": {"blur": False}}) + "\n")
    picture.save(ASSETS + f"textures/mesh/{path}.png")
    print(path, *[faces for _, faces in meshes], "faces", picture.size[0], "px")


def plates(tone):
    """Small plates sewn in rows, each lit at its top."""
    def at(i, j, k):
        seam = (i + j + k // 3 % 2 * 2) % 4 == 0
        return tone + (-0.9, 0, 0.9)[k % 3] + (-0.9 if seam else 0.25)
    return at


# ============================================================================= THE PARTS
def head():
    p = Part((0, 0, 35))
    p.box((-3, 2), (-3, 2), (33, 35), "clay", 2.2)
    p.box((-5, 4), (-5, 4), (35, 44), "clay", lambda i, j, k: 3.6 + 0.08 * (k - 35), 1)

    def draw(cells, tone):
        for x, z in cells:
            p.put(x, p.front(x, z), z, "clay", tone, 0.1)
    draw([(x, 41) for x in (-4, -3, -2, 1, 2, 3)], 1.0)             # brows
    draw([(-4, 40), (3, 40)], 1.6)
    draw([(-1, 36), (0, 36)], 1.4)                                  # mouth
    for x in (-3, -2, 1, 2):                                        # eyes
        p.shine(x, p.front(x, 40), 40, 5.2 if x in (-2, 1) else 4.0)
    for x in (-1, 0):                                               # nose and beard
        for z in (38, 39, 40):
            p.put(x, -6, z, "clay", 4.6 if z < 40 else 3.8, 0.1)
        for z in (33, 34, 35):
            p.put(x, -6, z, "clay", 1.5, 0.1)
    for x, z in ((-3, 37), (-2, 38), (-1, 37), (0, 37), (1, 38), (2, 37), (-4, 36), (3, 36)):     # moustache
        p.put(x, -6 if abs(x + 0.5) < 3 else -5, z, "clay", 1.2, 0.1)
    helmet(p)
    p.crack((3, -5, 37), (4, -4, 38), (3, -5, 36), (4, -4, 36))
    return p


def helmet(p):
    p.box((-6, 5), (-6, 5), (42, 43), "gold", lambda i, j, k: 3.6 + 0.5 * (k - 42) - 0.12 * i, 2)
    for z, r in ((44, 5.9), (45, 5.7), (46, 5.1), (47, 4.2), (48, 2.9)):
        for i in range(-6, 6):
            for j in range(-6, 6):
                if math.hypot(i + 0.5, j + 0.5) > r:
                    continue
                if i in (-1, 0) and j < 0:                          # the ridge
                    p.put(i, j, z, "gold", 4.0)
                else:
                    p.put(i, j, z, "stone", 3.4 + 0.3 * (z - 44) - 0.1 * i - (0.9 if (i + j) % 5 == 0 else 0))
    for x in range(-6, 6):                                          # over the cheeks and the neck
        for y in range(-6, 6):
            if abs(x + 0.5) > 5 and -4 <= y <= 4 or y == 5 and abs(x + 0.5) < 5:
                p.put(x, y, 35, "gold", 3.6)
                for z in range(36, 42):
                    p.put(x, y, z, "stone", plates(3.3)(x, y, z))
    for x in (-1, 0):
        p.shine(x, -7, 43, 4.6)
        p.put(x, -7, 42, "gold", 4.6)
        p.put(x, -7, 44, "gold", 5)
    p.box((-1, 0), (-1, 0), (49, 51), "gold", 4.2)
    plume = ((0, 52), (1, 53), (2, 53), (3, 53), (4, 52), (5, 51), (6, 50), (6, 49), (7, 48), (7, 47), (7, 46))
    for k, (y, z) in enumerate(plume):
        for x in (-1, 0):
            p.put(x, y, z, "cloth", 4.4 - 0.2 * k)
            p.put(x, y, z - 1, "cloth", 3.6 - 0.2 * k)
            p.put(x, y + 1, z - 1, "cloth", 3 - 0.2 * k)


def torso():
    p = Part((0, 0, 20))
    p.box((-8, 7), (-5, 4), (20, 33), "stone", plates(3.5), 1)
    p.box((-6, 5), (-4, 3), (34, 34), "stone", 3.4, 1)
    for i in range(-9, 9):                                          # belt
        for j in range(-6, 6):
            if (i in (-9, 8)) != (j in (-6, 5)):
                p.put(i, j, 20, "gold", 2.8)
                p.put(i, j, 21, "cloth", 3)
                p.put(i, j, 22, "gold", 3.8)
    p.box((-2, 1), (-7, -7), (19, 23), "gold", lambda i, j, k: 4.6 - 0.4 * abs(k - 21))
    for x in (-1, 0):
        for z in (20, 21, 22):
            p.shine(x, -8 if z == 21 else -7, z, 4.4)
    for x in range(-8, 8):                                          # collar and scarf
        for y in range(-5, 5):
            if (x, y, 33) in p.v and (abs(x + 0.5) < 5.6 or abs(y + 0.5) > 3):
                p.put(x, y, 33, "gold", 3.5 - 0.1 * x)
    p.box((-5, 4), (-6, 5), (33, 35), "cloth",
          lambda i, j, k: 3.4 + 0.5 * (k - 34) - (0.8 if (i + k) % 4 == 0 else 0), 2)
    for z in range(23, 33):                                         # medallion
        for x in range(-6, 6):
            d = math.hypot(x + 0.5, z - 28)
            if 1.9 < d <= 2.9:
                p.shine(x, -6, z, 3)
            elif 3.3 < d <= 4.6:
                p.put(x, -6, z, "gold", 3.4 + 0.15 * (z - 28) - 0.15 * x, 0.2)
            elif d <= 3.3:
                p.put(x, -6, z, "stone", 1.6, 0.2)
            if d < 1.3:
                p.shine(x, -7, z, 5)
    for x in (-7, 6):
        p.box((x, x), (-6, -6), (31, 32), "gold", 4)
    p.crack((5, -5, 24), (6, -5, 25), (6, -5, 26), (7, -4, 27), (-7, -5, 23), (-6, -5, 24), (-7, -5, 25), (-8, -4, 26),
            (2, 4, 30), (3, 4, 29), (3, 4, 28), (4, 4, 27), (4, 4, 26), (3, 4, 25), (5, 4, 28), (6, 4, 29),
            (-4, 4, 24), (-5, 4, 25), (-5, 4, 26), (-6, 4, 27))
    return p


def skirt():
    p = Part((0, 0, 20))
    for k in range(12, 20):
        w, d = (9, 6) if k < 16 else (8, 5)
        for i in range(-w, w):
            for j in range(-d, d):
                slit = j == -d and i in (-4, 3) or i in (-w, w - 1) and j in (-1, 0)
                if (i in (-w, w - 1)) != (j in (-d, d - 1)) and not (slit and k < 18):
                    p.put(i, j, k, *(("gold", 3.5) if k == 12 else ("clay", plates(3.6)(i, j, k))))
    for k in range(5, 20):                                          # the cloth in front
        for x in range(-3, 3):
            hem = x in (-3, 2) or k == 5
            p.put(x, -7, k, *(("gold", 3.6) if hem else ("cloth", 3.2 + 0.3 * math.sin(k * 0.9 + x))))
    for x, z in ((-1, 14), (-2, 13), (-2, 12), (-1, 11), (-1, 8), (-1, 9)):
        p.shine(x, -7, z, 3.4)
        p.shine(-1 - x, -7, z, 3.4)
    return p


def leg(side):
    a, b = (1, 6) if side > 0 else (-7, -2)
    p = Part((4 * side, 0, 18))
    p.box((a, b), (-3, 3), (4, 18), "clay", lambda i, j, k: 2.9 - (0.9 if k % 4 == 0 else 0), 1)
    p.box((a, b), (-4, -3), (8, 12), "stone", lambda i, j, k: 3.4 + 0.35 * (k - 9))      # knee
    for x in range(a + 1, b):
        p.put(x, -5, 10, "gold", 4.2)
        p.put(x, -4, 13, "gold", 3.6)
    p.box((a, b), (-4, 3), (2, 6), "stone", lambda i, j, k: 3 + 0.2 * (k - 3) - (0.7 if (i + j) % 3 == 0 else 0), 1)
    p.box((a, b), (-4, 3), (7, 7), "gold", 3.6, 1)
    p.box((a, b), (-7, 3), (0, 1), "wood", lambda i, j, k: 2.4 + k, 1)
    p.box((a + 1, b - 1), (-7, -4), (2, 2), "stone", 3.6)
    x = b if side > 0 else a
    p.crack((x, 0, 9), (x, 1, 10), (x, 1, 11), (x, 0, 12), (x, 0, 13), (x, 1, 14), (x, -2, 10), (x, -1, 10))
    return p


def arm(side):
    a, b = (9, 13) if side > 0 else (-14, -10)
    p = Part((12 * side, 0, 31))
    p.box((a, b), (-3, 2), (16, 31), "clay", lambda i, j, k: 3.2 - (0.8 if k % 5 == 0 else 0), 1)
    p.box((a, b), (-4, 3), (18, 23), "stone", lambda i, j, k: 3.3 - (0.8 if k == 20 else 0), 1)
    for z in (18, 23):
        p.box((a, b), (-4, 3), (z, z), "gold", 3.7, 1)
    p.box((a, b), (-3, 2), (13, 16), "clay", 3.6, 1)                # hand
    inner = 8 if side > 0 else -9
    for plate, (low, high, w) in enumerate(((33, 35, 6), (30, 32, 7), (27, 29, 7))):     # shoulder
        for out in range(w + 1):
            for j in range(-6, 6):
                if plate and out < w - 1 and abs(j + 0.5) <= 4.5:
                    continue
                for k in range(low, high + 1):
                    cut = max(0, out - w + 2) + max(0, abs(j + 0.5) - 4) + (max(0, k - 34) if plate == 0 else 0)
                    if cut <= 2.2 and not (k == 35 and out > w - 2):
                        i = inner + side * out
                        p.put(i, j, k, *(("gold", 3.7) if k == low else
                                         ("stone", 3.5 + 0.4 * (k - low) - (0.6 if (i + j) % 4 == 0 else 0))))
    for i in (inner + side * 3, inner + side * 3 + 1):
        p.shine(i, -7, 33, 4)
        p.put(i, -7, 32, "gold", 4.5)
        p.put(i, -7, 34, "gold", 4.8)
    x = b if side > 0 else a
    p.crack((x, 0, 24), (x, -1, 25), (x, -1, 26), (x, 0, 17), (x, 1, 16))
    return p


def halberd():
    """Its joint is where it is held."""
    p = Part()
    for z in range(-14, 34):
        band = z < -11 or z == 33 or z % 13 == 5
        p.box((-1, 0), (-1, 0), (z, z), "gold" if band else "wood", 3.8 if band else 3.2 - (0.8 if z % 3 == 0 else 0))
    p.box((-2, 1), (-2, 1), (31, 34), "gold", lambda i, j, k: 3.2 + 0.4 * (k - 31), 1)
    widths = (1.6, 2.6, 3.2, 3.2, 3.1, 2.9, 2.7, 2.5, 2.3, 2.0, 1.7, 1.4, 1.1, 0.8, 0.5)
    for k, wide in enumerate(widths):                               # the point
        for x in range(-4, 4):
            for y in (-1, 0):
                if abs(x + 0.5) < 0.6 and 1 < k < 11:
                    p.shine(x, y, 35 + k, 4)
                elif abs(x + 0.5) <= wide:
                    p.put(x, y, 35 + k, "stone", 5.6 if abs(x + 0.5) > wide - 1 else 4.2)
    for z in range(22, 42):                                         # the crescent
        for x in range(-13, -3):
            out = math.hypot(x + 3, z - 32)
            if out <= 9.6 and math.hypot(x - 0.5, z - 32) > 8:
                p.box((x, x), (-1, 0), (z, z), "stone", 5.8 if out > 8.4 else 4)
    for z in (28, 35):
        p.box((-7, -2), (-1, 0), (z, z + 1), "gold", 3.6)
    for z in range(31, 34):
        p.box((1, 5 - abs(z - 32)), (-1, 0), (z, z), "stone", 4.8)
    p.mirror()                                                      # the blade looks outwards
    for k in range(9):                                              # tassels
        for y in (-3, 2):
            for x in (-1, 0):
                p.put(x, y, 30 - k, "cloth", 4.2 - 0.2 * k - (0.6 if (k + x) % 2 else 0))
    return p


if __name__ == "__main__":
    for name, part in {"head": head(), "torso": torso(), "skirt": skirt(), "right_leg": leg(1), "left_leg": leg(-1),
                       "right_arm": arm(1), "left_arm": arm(-1), "halberd": halberd()}.items():
        part.write(name)
