"""
The cauldrons in the style of Minecraft: bodies in big cubes of two pixels with plain areas of colour, and single
pixels (16 to a block) kept for the details: friezes, emblems, lion faces, dragons and phoenixes.

    python tools/models3d/pixel_pots.py            (plain Python: numpy and Pillow; then collision.py)

Units are pixels, z is up, and the middle of the pot is between pixels -1 and 0.
"""
import json
import math
import os
import time

import numpy as np

import voxel

ASSETS = voxel.HOME + "src/main/resources/assets/ctdmod/"
BIG = 2                                                         # side of the big cubes, in pixels
PALETTES = {                                                    # dark to light
    "bronze": ("#24140d", "#40241a", "#633a20", "#86512a", "#a86a35", "#c98a48", "#e3ad68"),
    "iron": ("#131117", "#201d25", "#2f2b35", "#413c47", "#57515d", "#716a76", "#8f8893"),
    "silver": ("#6d6771", "#8f8992", "#b1abb0", "#cfcacb", "#e9e6e2"),
    "copper": ("#2b0f0b", "#4a1c14", "#6c2c1f", "#8d4230", "#ad5e45"),
    "steel": ("#4a464e", "#67626a", "#858087", "#a39e a2".replace(" ", ""), "#c0bcbc", "#dad7d4"),
    "gold": ("#4a2408", "#7c430d", "#ae6a14", "#d6952a", "#f0bd45", "#fbdc77", "#fff3b4"),
    "red": ("#25040a", "#45080e", "#6b0d14", "#92161a", "#b52422", "#d1402f"),
    "jade": ("#05261d", "#0a3f2e", "#125d43", "#1c7d59", "#339c70", "#5cbd8c", "#93dcb1", "#c8f3d6"),
    "clay": ("#33180f", "#54291a", "#773e27", "#985537", "#b56f4b", "#cf8d67"),
}

MEANDER = ("######..",
           "#....#..",
           "#.##.#..",
           "#..#.#..",
           "####.###")
# half of a pair of volutes, mirrored to make an emblem of 14
VOLUTES = ("..####.",
           ".#....#",
           ".#.##.#",
           ".#..#.#",
           "..##..#",
           "#....#.",
           ".####..")
COIN = (".##.",
        "#..#",
        "#..#",
        ".##.")
KNOT = ("..............",
        ".####....####.",
        ".#..#....#..#.",
        ".#.##.##.##.#.",
        ".#....##....#.",
        "..####..####..",
        "....#.##.#....",
        "....#.##.#....",
        "..####..####..",
        ".#....##....#.",
        ".#.##.##.##.#.",
        ".#..#....#..#.",
        ".####....####.",
        "..............")
# small drawings; the letters are read with a key: letter -> (palette, tone, thickness)
LION = ("mm..mmmm..mm",
        "mGmmGGGGmmGm",
        "mmGGGGGGGGmm",
        "mGddGGGGddGm",
        "mGkwGhhGwkGm",
        "mmGGhhhhGGmm",
        "mGhhhnnhhhGm",
        "mmhhhhhhhhmm",
        ".mwkkkkkkwm.",
        ".mmhhhhhhmm.",
        "..mm.mm.mm..")
SMALL_LION = (".mm..mm.",
              "mmGGGGmm",
              "mGGGGGGm",
              "mkGhhGkm",
              "mGGhhGGm",
              "mGwkkwGm",
              ".mGGGGm.",
              "..mmmm..")
# handle of the bronze cauldron: outwards to the right, the neck of the pot on the left
DRAGON = (".h..h.........",
          ".hh..h........",
          "..hh.hh...n...",
          ".mmGGGGGGnnn..",
          "mmGGwkGGGGGG..",
          "mmGGGGGGGtGt..",
          "mmmGGGGrr.....",
          ".mmGGGGGGt....",
          ".mmGGGGGGG....",
          "..mGGGG.......",
          "..mGGGGf......",
          "...GGGGGf.....",
          "aaaaGGGGGf....",
          "aaaaaGGGGG....",
          ".....GGGGGf...",
          "......GGGGGf..",
          "......GGGGG...",
          ".....GGGGGf...",
          "....GGGGGf....",
          "...GGGGG......",
          "...GGGGf......",
          "...GGGoooo....",
          "....GGo..o....",
          "......o..o....",
          "......oooo....")
PHOENIX = ("...c............",
           "....cc.c........",
           "..c..ccc........",
           "f..c.cGGGG......",
           "ff..ccGGkGGb....",
           "ffr...GGGGbbb...",
           "fffr...GGG..b...",
           "rfffr..GGG......",
           ".fffff..GGG.....",
           ".rffffr.GGGG....",
           "..ffffff.GGGG...",
           "c.rffffffGGGG...",
           "cc.fffffGGGGG...",
           ".ccGGGGGGGGG....",
           "..cGGGGGGGG.....",
           "....GGGGG.......")


def mirrored(rows):
    return tuple(r[::-1] + r for r in rows)


def colour(name, tone):
    p = PALETTES[name]
    h = p[max(0, min(len(p) - 1, int(math.floor(tone + 0.5))))]
    return tuple(int(h[i:i + 2], 16) / 255 for i in (1, 3, 5))


def blotch(x, y, z, size=3.0, seed=0):
    """Smooth random value, -1 to 1: the uneven tone of a Minecraft texture."""
    p = np.array([x, y, z], float) / size + seed * 7.7
    i, f = np.floor(p).astype(int), p - np.floor(p)
    f = f * f * (3 - 2 * f)
    total = 0.0
    for c in range(8):
        o = np.array([c & 1, c >> 1 & 1, c >> 2 & 1])
        q = i + o
        h = math.sin(q[0] * 127.1 + q[1] * 311.7 + q[2] * 74.7) * 43758.5453
        total += float(np.prod(np.where(o, f, 1 - f))) * ((h - math.floor(h)) * 2 - 1)
    return total


def side_view(x, y):
    """(place along the nearest side, its number)."""
    if abs(y + 0.5) > abs(x + 0.5):
        return (x, 3) if y < 0 else (-x - 1, 1)
    return (y, 0) if x >= 0 else (-y - 1, 2)


class Pot:
    def __init__(self):
        self.v = {}                                             # (x, y, z) -> colour

    def turned(self, z0, radii, name, tones, hollow=None, frieze=None, patches=0.55, keep=None):
        """Stacked rounds of big cubes, one radius each (BIG pixels tall). tones: one per round.
        hollow: radius of the hole (a number, or a function of z). frieze: (rows, first layer above z0, palette, tone, shift).
        patches: how far the noise must go to change the tone of an area (above 1: never).
        keep(along, side, z): False leaves a cube out."""
        n = int(math.ceil(max(radii) / BIG)) + 1
        for i, r in enumerate(radii):
            z = z0 + i * BIG
            hole = hollow(z) if callable(hollow) else (hollow or 0)
            hole = max(0.0, min(hole, r - 2.4)) if hole else 0.0
            for a in range(-n, n):
                for b in range(-n, n):
                    far = math.hypot(a + 0.5, b + 0.5) * BIG
                    if not hole <= far <= r:
                        continue
                    if keep and not keep(*side_view(a * BIG + 0.5, b * BIG + 0.5), z):
                        continue
                    noise = blotch(a, b, z / BIG, 3.4, len(name))
                    tone = tones[i] + (1 if noise > patches else -1 if noise < -patches else 0)
                    for x in range(a * BIG, a * BIG + BIG):
                        for y in range(b * BIG, b * BIG + BIG):
                            for k in range(BIG):
                                c = colour(name, tone)
                                if frieze:
                                    rows, first, other, bright, shift = frieze
                                    row = len(rows) - 1 - (z + k - z0 - first)
                                    if 0 <= row < len(rows):
                                        along = side_view(x, y)[0]
                                        on = rows[row][(along + shift) % len(rows[0])] == "#"
                                        c = colour(other, bright) if on else colour(name, tones[i])
                                self.v[(x, y, z + k)] = c

    def emblem(self, rows, z0, name, tone, at=0, sides=range(4)):
        """Draws a figure in single pixels on the skin of the pot, without relief; at: its middle along the side."""
        w = len(rows[0])
        for side in sides:
            for j, row in enumerate(rows):
                for i, letter in enumerate(row):
                    if letter == "#":
                        along, z = at + i - w // 2, z0 + len(rows) - 1 - j
                        for out in range(40, 0, -1):
                            if self.place(side, out, along, z) in self.v:
                                self.v[self.place(side, out, along, z)] = colour(name, tone)
                                break

    @staticmethod
    def place(side, out, a, z):
        x, y = ((out, a), (-a - 1, out), (-out - 1, -a - 1), (a, -out - 1))[side]
        return int(x), int(y), int(z)

    def relief(self, rows, side, face, z0, key):
        """A small drawing stuck on a side (0 to 3); face: distance of its back from the middle."""
        w = len(rows[0])
        for j, row in enumerate(rows):
            for i, letter in enumerate(row):
                if letter in key:
                    name, tone, high = key[letter]
                    for d in range(-2, high):
                        self.v[self.place(side, face + d, i - w // 2, z0 + len(rows) - 1 - j)] = colour(name, tone)

    def sprite(self, rows, side, start, top, key, middle_only=()):
        """A drawing standing on edge, pointing outwards: first column at distance start, first row at height top.
        It is lit from above. middle_only: letters drawn on the two outer skins only (eyes) over the letter G."""
        def at(j, i):
            return rows[j][i] if 0 <= j < len(rows) and 0 <= i < len(rows[j]) else "."
        for j, row in enumerate(rows):
            for i, letter in enumerate(row):
                if letter == ".":
                    continue
                name, tone, thick = key[letter]
                if letter == "G":                               # plain areas, light above, dark below
                    tone += 1 if at(j - 1, i) == "." else -1 if at(j + 1, i) == "." else 0
                half = thick / 2
                for a in range(-8, 8):
                    if abs(a + 0.5) > half:
                        continue
                    c = colour(name, tone)
                    if letter in middle_only and abs(a + 0.5) < half - 1:
                        c = colour(*key["G"][:2])
                    if letter == "h" and abs(a + 0.5) < half - 1:   # two horns, not a comb
                        continue
                    self.v[self.place(side, start + i, a, top - j)] = c

    def box(self, x0, y0, z0, x1, y1, z1, name, tone):
        """A block of one colour, lighter on top, repeated in the four corners."""
        for x in range(x0, x1):
            for y in range(y0, y1):
                for z in range(z0, z1):
                    c = colour(name, tone + (1 if z >= z1 - BIG and z1 - z0 > BIG else 0))
                    for q in ((x, y, z), (-x - 1, y, z), (x, -y - 1, z), (-x - 1, -y - 1, z)):
                        self.v[q] = c

    def legs(self, name, k, height, tone, near):
        """Four clawed legs in the corners. k: size (1 for a cauldron three blocks wide); near: where the feet begin."""
        s = lambda v: int(round(v * k / BIG)) * BIG
        foot, shin, thigh = s(6), s(4), s(6)
        a = near
        self.box(a, a, 0, a + foot, a + foot, s(3) or BIG, name, tone + 1)
        self.box(a + BIG // 2, a + BIG // 2, 0, a + BIG // 2 + shin, a + BIG // 2 + shin, height - s(5), name, tone - 1)
        self.box(a - BIG, a - BIG, height - s(6), a - BIG + thigh, a - BIG + thigh, height, name, tone)
        for i in range(3):                                      # claws, in single pixels
            c = a + int((i + 0.5) * foot / 3)
            for w in range(max(1, int(k))):
                for q in ((c + w, a + foot), (a + foot, c + w)):
                    self.box(q[0], q[1], 0, q[0] + 1, q[1] + 1, max(1, int(1.5 * k)), name, 6)

    def loose(self, least=6):
        """Removes specks that touch nothing."""
        left = set(self.v)
        while left:
            stack, group = [left.pop()], []
            while stack:
                c = stack.pop()
                group.append(c)
                for axis, d in voxel.FACES:
                    q = list(c)
                    q[axis] += d
                    q = tuple(q)
                    if q in left:
                        left.discard(q)
                        stack.append(q)
            if len(group) < least:
                for c in group:
                    del self.v[c]

    def seal(self):
        """Fills the hollows nobody can see, so that they cost no faces."""
        cells = np.array(list(self.v))
        lo, hi = cells.min(0) - 1, cells.max(0) + 2
        solid = np.zeros(hi - lo, bool)
        solid[tuple((cells - lo).T)] = True
        out = np.zeros_like(solid)
        out[0], out[-1], out[:, 0], out[:, -1], out[:, :, 0], out[:, :, -1] = (True,) * 6
        out &= ~solid
        while True:
            grown = out.copy()
            for axis in range(3):
                for d in (1, -1):
                    grown |= np.roll(out, d, axis)
            grown &= ~solid
            if (grown == out).all():
                break
            out = grown
        for c in np.argwhere(~solid & ~out):
            self.v[tuple(int(i) for i in c + lo)] = (0, 0, 0)

    def write(self, path, block=None):
        """Writes the mesh models/mesh/<path>, or a block model when block is the block's name."""
        self.loose()
        self.seal()
        vox = {(x, z, -y - 1): np.tile(np.array(c), (6, 1)) for (x, y, z), c in self.v.items()}
        coarse = {}                                             # seen from afar: pixels twice as big
        for (x, y, z), c in vox.items():
            coarse.setdefault((x // 2, y // 2, z // 2), []).append(c)
        coarse = {q: np.mean([c for c in cs if c.any()] or cs, 0) for q, cs in coarse.items() if len(cs) >= 4}
        shapes = [(vox, 1 / 16)] if block else [(vox, 1 / 16), (coarse, 1 / 8)]
        meshes, picture = voxel.build(*shapes)
        obj, faces = meshes[0]
        if block:
            sculpt = f"block/sculpted/{block}"
            head = f"mtllib {block}.mtl\no {block}\n"
            obj = obj.replace("\nv ", "\n" + head + "v ", 1).replace("\nf ", "\nusemtl main\nf ", 1)
            save(f"models/{sculpt}.obj", obj)
            save(f"models/{sculpt}.mtl", f"newmtl main\nKd 1 1 1\nmap_Kd ctdmod:{sculpt}\n")
            picture.save(ASSETS + f"textures/{sculpt}.png")
            save(f"models/block/{block}.json", json.dumps({
                "parent": "minecraft:block/block", "loader": "neoforge:obj", "model": f"ctdmod:models/{sculpt}.obj", "flip_v": True,
                "automatic_culling": False, "transform": {"translation": [0.5, 0, 0.5], "origin": "corner"},
                "textures": {"particle": f"ctdmod:{sculpt}"}}, indent=2) + "\n")
        else:
            save(f"models/mesh/{path}.obj", obj)
            os.makedirs(os.path.dirname(ASSETS + f"textures/mesh/{path}"), exist_ok=True)
            picture.save(ASSETS + f"textures/mesh/{path}.png")
            save(f"textures/mesh/{path}.png.mcmeta", json.dumps({"texture": {"blur": False}}) + "\n")
            save(f"models/mesh/{path}_far.obj", meshes[1][0])
        print(block or path, *[f for _, f in meshes], "faces", picture.size[0], "px")


def save(path, text):
    os.makedirs(os.path.dirname(ASSETS + path), exist_ok=True)
    for attempt in range(5):
        try:
            with open(ASSETS + path, "w", encoding="utf-8", newline="\n") as fh:
                fh.write(text)
            return
        except OSError:                                         # looked at by another program just now
            time.sleep(0.5)
    raise OSError("Could not write " + path)


GOLD = {"m": ("gold", 2, 1), "G": ("gold", 4, 2), "h": ("gold", 5, 3), "d": ("gold", 1, 1), "k": ("iron", 0, 2), "w": ("gold", 6, 3), "n": ("iron", 0, 3)}
IRON_DRAGON = {"h": ("silver", 3, 4), "m": ("iron", 1, 6), "G": ("iron", 4, 4), "n": ("iron", 5, 4), "w": ("gold", 5, 4), "k": ("iron", 0, 4),
               "t": ("silver", 4, 4), "r": ("red", 4, 2), "a": ("iron", 3, 2), "f": ("iron", 6, 2), "o": ("iron", 5, 2)}
GOLD_BIRD = {"c": ("gold", 6, 2), "G": ("gold", 4, 4), "k": ("red", 1, 4), "b": ("gold", 2, 2), "f": ("gold", 3, 6), "r": ("red", 4, 6)}


# ============================================================================= THE POTS
def bronze():
    p = Pot()
    p.turned(10, [7, 11, 15, 15.6, 15.6, 15.6, 15.6, 15], "bronze", [0, 1, 2, 3, 4, 4, 5, 4], lambda z: 0 if z < 18 else 12)
    p.emblem(mirrored(VOLUTES), 15, "bronze", 6, sides=(1, 3))
    lobes = lambda along, side, z: z >= 24 or abs((along + 40) % 10 - 5) < 3
    p.turned(22, [16.6, 16], "iron", [2, 2], 13, patches=2, keep=lobes)
    p.turned(26, [14, 12, 10], "iron", [3, 3, 2], lambda z: 7, patches=2)
    p.emblem(("#" * 30,), 24, "silver", 3)
    p.emblem(("#" * 20,), 31, "silver", 2)
    p.turned(32, [8.6, 8.6], "copper", [2, 3], 6.4, patches=2)
    p.legs("iron", 1, 14, 3, 7)
    for side in (0, 2):
        p.sprite(DRAGON, side, 8, 46, IRON_DRAGON, "wk")
    lid = Pot()
    lid.turned(0, [9.4], "bronze", [5], patches=2)
    lid.turned(2, [8.6] * 3, "bronze", [2, 2, 2], frieze=(MEANDER, 0, "bronze", 6, 3), patches=2)
    lid.turned(8, [9.4], "bronze", [5], patches=2)
    lid.turned(10, [7.4, 5], "steel", [3, 5], patches=2)
    lid.turned(14, [1.5, 3, 1.5], "iron", [2, 4, 5], patches=2)
    return p, lid, 36


def jade():
    p = Pot()
    hollow = lambda z: 0 if z < 18 else 12.4
    p.turned(10, [9, 13, 15, 15.6, 15.6, 15.6, 15, 15], "jade", [1, 2, 3, 3, 4, 4, 5, 4], hollow, patches=0.42)
    p.turned(12, [15], "gold", [3], 11, patches=2)
    p.turned(24, [15.8], "gold", [2], hollow, patches=2)
    p.turned(26, [15] * 3, "gold", [1, 1, 1], hollow, (MEANDER, 0, "gold", 5, 3), patches=2)
    p.turned(32, [16], "gold", [5], 12.4, patches=2)
    p.legs("gold", 1, 14, 3, 7)
    for side in range(4):
        p.relief(SMALL_LION, side, 15, 15, GOLD)
    lid = Pot()
    lid.turned(0, [15.8], "gold", [5], patches=2)
    lid.turned(2, [14, 12, 9.4], "jade", [3, 4, 5], patches=0.42)
    for z, r in ((2, 14), (4, 12), (6, 9.4)):                    # golden ribs
        lid.turned(z, [r + 0.6], "gold", [3 + z // 4], r - 3, patches=2, keep=lambda along, side, z_: abs(along) < 2)
    lid.turned(8, [6.6], "gold", [2], patches=2)
    lid.turned(10, [5, 3.2], "gold", [4, 5], patches=2)
    lid.turned(14, [2.9, 2.9], "jade", [5, 7], patches=2)
    return p, lid, 34


def dragon():
    p = Pot()
    hollow = lambda z: 0 if z < 20 else (21 if z < 22 else 24) if z < 34 else 22
    p.turned(12, [12, 19, 24], "red", [0, 1, 1], hollow)
    p.turned(18, [27, 28], "gold", [2, 5], hollow, patches=2)
    p.turned(22, [27, 28, 28, 28, 27], "red", [2, 3, 3, 4, 4], hollow, patches=0.5)
    p.turned(24, [28.8], "gold", [5], 25, patches=2, keep=lambda along, side, z: abs((along + 70) % 14 - 14 * ((along + 70) % 14 > 7)) < 1.5)
    lobes = lambda along, side, z: z >= 32 or abs((along + 70) % 14 - 7) < (3 if z < 30 else 5)
    p.turned(28, [29, 29.4, 29.4], "gold", [4, 4, 5], 24, patches=2, keep=lobes)
    p.turned(34, [27, 26], "gold", [3, 2], hollow, patches=2)
    p.turned(38, [26] * 3, "gold", [1, 1, 1], hollow, (MEANDER, 0, "gold", 5, 3), patches=2)
    p.turned(44, [27.4], "gold", [5], 22, patches=2)
    p.legs("gold", 1.7, 20, 3, 13)
    for side in range(4):
        p.relief(LION, side, 28, 23, GOLD)
        for a, z in ((-3, 22), (-3, 21), (-3, 20), (2, 22), (2, 21), (2, 20), (-2, 19), (-1, 19), (0, 19), (1, 19)):
            for d in (30, 31):
                p.v[p.place(side, d, a, z)] = colour("gold", 6)
    lid = Pot()
    lid.turned(0, [26.6], "gold", [5], patches=2)
    lid.turned(2, [24, 21], "red", [3, 4], patches=0.5)
    lid.turned(6, [18, 14], "gold", [3, 4], patches=2)
    lid.turned(10, [10], "red", [3], patches=2)
    lid.turned(12, [7, 8, 7, 4.6], "gold", [2, 4, 5, 6], patches=2)
    for side in range(4):
        lid.sprite(PHOENIX, side, 9, 22, GOLD_BIRD, "k")
    for a, b, top in ((0, 0, 25), (-4, -4, 22), (2, -4, 23), (-4, 2, 23), (2, 2, 22), (-2, -2, 24)):   # flames
        for x in range(a, a + 2):
            for y in range(b, b + 2):
                for z in range(18, top):
                    lid.v[(x, y, z)] = colour("gold", 6 if z > top - 3 else 5)
    return p, lid, 46


# ============================================================================= THE BLOCKS
TRIMS = {"bronze": ("bronze", "iron", "bronze", 6), "jade": ("jade", "gold", "gold", 5), "dragon": ("red", "gold", "gold", 5)}


def core(kind):
    main, trim, inlay, bright = TRIMS[kind]
    p = Pot()
    p.turned(0, [5], trim, [2], patches=2)
    p.turned(2, [7.2, 8.2, 8.2, 8.2, 7.2], main, [1, 2, 3, 3, 4], lambda z: 0 if z < 4 else 6, patches=0.5)
    p.turned(12, [8.2], trim, [4], 5.8, patches=2)
    p.emblem(COIN, 5, inlay, bright)
    return p


def drum(kind):
    main, trim, inlay, bright = TRIMS[kind]
    p = Pot()
    p.turned(0, [8.6], trim, [4], patches=2)
    p.turned(2, [7.4] * 6, main, [2, 2, 3, 3, 4, 4], patches=0.5)
    p.turned(14, [8.6], trim, [5], patches=2)
    p.emblem(COIN, 6, inlay, bright)
    return p


def leg(kind):
    name = TRIMS[kind][1]
    p = Pot()

    def part(x0, x1, y0, y1, z0, z1, tone):
        for x in range(x0, x1):
            for y in range(y0, y1):
                for z in range(z0, z1):
                    p.v[(x, y, z)] = colour(name, tone + (1 if z >= z1 - BIG else 0))
    part(-4, 4, -4, 4, 8, 14, 3)
    part(-2, 2, -4, 0, 2, 8, 2)
    part(-4, 4, -6, 0, 0, 4, 3)
    for x in (-3, 0, 3):
        part(x - (x > 0), x + 1 - (x > 0), -7, -6, 0, 2, 5)
    p.turned(14, [6], name, [4], patches=2)
    return p


def base():
    p = Pot()
    for x in range(-8, 8):
        for y in range(-8, 8):
            for z in range(16):
                c = (x + 8, y + 8, z)
                out = [i for i in range(3) if c[i] in (0, 15)]
                if not out:
                    continue
                near = sorted(min(i, 15 - i) for i in c)
                if near[1] <= 1:                                 # frame
                    p.v[(x, y, z)] = colour("gold", 5 if near[1] == 0 else 3)
                else:
                    a, b = [c[i] for i in range(3) if i != out[0]]
                    on = KNOT[b - 1][a - 1] == "#"
                    p.v[(x, y, z)] = colour("gold", 5) if on else colour("red", 3)
    return p


def clay():
    p = Pot()
    p.turned(2, [5, 7.2, 8.2, 8.2, 7.2], "clay", [1, 2, 3, 4, 3], lambda z: 0 if z < 4 else 6, patches=0.5)
    p.turned(12, [8.2], "clay", [5], 5.4, patches=2)
    p.emblem(("#" * 16,), 7, "clay", 1)
    p.box(3, 3, 0, 5, 5, 2, "clay", 1)
    return p


def small_lid(source):
    """The lid as a block: every other pixel of the real one when it is wider than a block."""
    lid = source()[1]
    wide = max(max(abs(x), abs(y)) for x, y, _ in lid.v)
    k = max(1, math.ceil(wide / 10))
    p = Pot()
    groups = {}
    for (x, y, z), c in lid.v.items():
        groups.setdefault((x // k, y // k, z // k), []).append(c)
    for q, cs in groups.items():
        if len(cs) * 2 >= k ** 3:
            p.v[q] = max(set(cs), key=cs.count)
    return p


if __name__ == "__main__":
    for name, build in (("bronze", bronze), ("jade", jade), ("dragon", dragon)):
        body, lid, height = build()
        body.write(f"cauldron/{name}")
        lid.write(f"cauldron/{name}_lid")
        file = voxel.HOME + f"src/main/resources/data/ctdmod/ctdmod/cauldron_tier/{name}.json"
        tier = json.load(open(file, encoding="utf-8"))
        tier["formed_model"]["lid"]["closed"] = [0.0, height / 16, 0.0]
        json.dump(tier, open(file, "w", encoding="utf-8", newline="\n"), indent=2)
        core(name).write(None, f"{name}_cauldron")
        small_lid(build).write(None, f"{name}_cauldron_lid")
        if name != "dragon":
            leg(name).write(None, f"{name}_cauldron_leg")
        if name != "bronze":
            drum(name).write(None, f"{name}_cauldron_wall")
    base().write(None, "dragon_cauldron_base")
    clay().write(None, "alchemy_cauldron")
