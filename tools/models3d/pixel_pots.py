"""
The cauldrons in Minecraft's own pixels: 16 to a block, few colours, friezes drawn pixel by pixel.

    python tools/models3d/pixel_pots.py            (plain Python: numpy and Pillow)

Pots are turned layer by layer; the sculpted parts (dragons, legs, phoenixes, flames) come from the smooth
models of build/models3d, made by run.py, cut in pixels by voxel.py and painted with the same palettes.
Units are pixels, z is up, and the middle of the pot is between pixels -1 and 0.
"""
import json
import math
import os
import time

import numpy as np

import voxel

ASSETS = voxel.HOME + "src/main/resources/assets/ctdmod/"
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
# half of a pair of volutes, mirrored to make a tile of 14
CLOUD = ("..####.",
         ".#....#",
         ".#.##.#",
         ".#..#.#",
         "..##..#",
         "#....#.",
         ".####..")
# lotus petals, for slopes
PETALS = ("########",
          "...##...",
          "..#..#..",
          ".#.##.#.",
          "#..##..#",
          "#......#")
CORD = ("#..", ".#.", "..#")
LION = ("..g.ggg.g..",
        ".gGgGGGgGg.",
        "gGGGGGGGGGg",
        "gGddGGGddGg",
        "GGwkGhGwkGG",
        "gGGGhhhGGGg",
        ".gGhkhkhGg.",
        "gGGdddddGGg",
        ".gGwd.dwGg.",
        "..gGGGGGg..",
        "...gGGGg...")
SMALL_LION = (".g.g.g.",
              "gGGGGGg",
              "GdGGGdG",
              "dkGhGkd",
              "gGhhhGg",
              "gwkkkwg",
              "gGdddGg")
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


class Pot:
    def __init__(self):
        self.v = {}                                             # (x, y, z) -> colour

    def disc(self, z, r, paint, inner=0.0):
        """One layer: cells between two radii. paint(x, y, z, u, edge): u = place along the rim, 0 to 1."""
        n = int(math.ceil(r)) + 1
        for x in range(-n, n):
            for y in range(-n, n):
                d = math.hypot(x + 0.5, y + 0.5)
                if inner <= d <= r:
                    c = paint(x, y, z, math.atan2(y + 0.5, x + 0.5) / (2 * math.pi) % 1, d > r - 1.45)
                    if c is not None:
                        self.v[(x, y, z)] = c

    def turned(self, z0, radii, name, tone=None, frieze=None, inner=None, grain=0.9, size=3.0):
        """Layers from z0 up, one radius each, solid unless inner(z) gives a hollow.
        tone(k): brightness of layer k (0 to 1 up the piece); frieze: (rows, column at the middle of a side, first layer, palette, tone)."""
        tone = tone or (lambda k: 2.6 + 1.2 * k)
        for i, r in enumerate(radii):
            z = z0 + i
            lit = tone(i / max(1, len(radii) - 1))

            def paint(x, y, z_, u, edge, i=i, lit=lit):
                if frieze:
                    rows, shift, first, other, bright = frieze
                    row = len(rows) - 1 - (i - first)
                    # drawn flat on each of the four sides, so that its pixels stay whole on the curve
                    across = (x if y < 0 else -x - 1) if abs(y + 0.5) > abs(x + 0.5) else (y if x >= 0 else -y - 1)
                    if 0 <= row < len(rows) and rows[row][(across + shift) % len(rows[0])] == "#":
                        return colour(other, bright + 0.5 * blotch(x, y, z_, 2.0, 5))
                return colour(name, lit + grain * blotch(x, y, z_, size))
            self.disc(z, r, paint, max(0.0, min(inner(z), r - 1.6)) if inner else 0.0)

    def relief(self, rows, side, face, z0, key, thick=1):
        """A small drawing stuck on a side (0 to 3), face = distance of its back from the middle. key: letter -> (palette, tone, height)."""
        w = len(rows[0])
        for j, row in enumerate(rows):
            for i, letter in enumerate(row):
                if letter in key:
                    name, tone, high = key[letter]
                    for d in range(-2, high):
                        self.put(side, face + d, i - w // 2, z0 + len(rows) - 1 - j, colour(name, tone + 0.4 * blotch(i, j, side, 1.5)))

    def put(self, side, out, along, z, c):
        a = along
        x, y = ((out, a), (-a - 1, out), (-out - 1, -a - 1), (a, -out - 1))[side]
        self.v[(int(x), int(y), int(z))] = c

    def sculpted(self, path, name, keep, z0=0, fill=0.55, tones=(0.6, 5.0), quarter=4):
        """Adds the pixels of a smooth model that keep(x, y, z) accepts, made symmetrical and painted by their light.
        quarter: 4 or 3 turns, 2 for a half turn, 1 for none."""
        cells = voxel.voxels(path, 1 / 16, fill)
        got = {}
        for (x, up, back), faces in cells.items():
            q = (x, -back - 1, up)
            if keep(*q):
                got[q] = float(np.mean(faces @ np.array([0.3, 0.55, 0.15])))
        full = {}
        for (x, y, z), lum in got.items():
            turns = {(x, y)}
            if quarter >= 2:
                turns |= {(-x - 1, -y - 1), (x, -y - 1), (-x - 1, y)}
            if quarter == 4:
                turns |= {(-b - 1, a) for a, b in turns}
            for a, b in turns:
                full.setdefault((a, b, z), []).append(lum)
        need = 2 if quarter > 1 else 1                          # drop what only one side has: noise
        full = {k: float(np.mean(v)) for k, v in full.items() if len(v) >= need}
        lo, hi = np.percentile(list(full.values()), (6, 94))
        for (x, y, z), lum in full.items():
            t = tones[0] + (tones[1] - tones[0]) * min(1, max(0, (lum - lo) / (hi - lo)))
            self.v[(x, y, z + z0)] = colour(name, t + 0.35 * blotch(x, y, z, 1.6))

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

    def write(self, path, block=None, far=True):
        """Writes the mesh models/mesh/<path> (and a lighter one seen from afar), or a block model when block is the block's name."""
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
            if far:
                save(f"models/mesh/{path}_far.obj", meshes[1][0])
        if block:
            inside = [(x + 8, z, -y - 1 + 8) for x, y, z in self.v]
            shape = boxes(q for q in inside if all(0 <= i < 16 for i in q))
            save(f"../../data/ctdmod/block_shape/{block}.json", rows(shape) + "\n")
        print(block or path, *[f for _, f in meshes], "faces", picture.size[0], "px")


def boxes(cells):
    """Joins pixels in as few boxes as possible: [x0, y0, z0, x1, y1, z1], y up."""
    left, out = set(cells), []
    while left:
        lo = min(left, key=lambda c: (c[1], c[2], c[0]))
        hi = list(lo)
        for axis in (0, 2, 1):
            while True:
                span = [range(lo[i], hi[i] + 1) if i != axis else [hi[axis] + 1] for i in range(3)]
                if not all((x, y, z) in left for x in span[0] for y in span[1] for z in span[2]):
                    break
                hi[axis] += 1
        left -= {(x, y, z) for x in range(lo[0], hi[0] + 1) for y in range(lo[1], hi[1] + 1) for z in range(lo[2], hi[2] + 1)}
        out.append([int(v) for v in (*lo, *(h + 1 for h in hi))])
    return sorted(out)


def placed(pot, lift=0):
    """Pixels of a pot from the corner of the core block (y up): the pot stands one block under the core."""
    return {(x + 8, z + lift - 16, -y - 1 + 8) for x, y, z in pot.v}


def leaning(lid, place, tilt):
    """Pixels of the lid set aside: place in blocks and tilt in degrees, as the renderer turns it."""
    have = {(x, z, -y - 1) for x, y, z in lid.v}
    a = math.radians(tilt)
    c, s = math.cos(a), math.sin(a)
    ox, oy, oz = (v * 16 for v in place)
    reach = int(max(max(abs(v) for v in q) for q in have)) * 2 + 4
    out = set()
    for x in range(int(ox) - reach, int(ox) + reach):
        for y in range(int(oy) - reach, int(oy) + reach):
            for z in range(int(oz) - reach, int(oz) + reach):
                py, pz = y + 0.5 - oy, z + 0.5 - oz
                q = (math.floor(x + 0.5 - ox), math.floor(py * c + pz * s), math.floor(pz * c - py * s))
                if q in have:
                    out.add((x + 8, y - 16, z + 8))
    return {q for q in out if q[1] >= -16}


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


def rows(shape):
    return "[\n" + ",\n".join("  " + json.dumps(b) for b in shape) + "\n]"


def curve(points, z0, z1):
    zs, rs = zip(*points)
    return [float(np.interp(z, zs, rs)) for z in range(z0, z1 + 1)]


# ============================================================================= THE POTS
GOLD_KEY = {"g": ("gold", 2.0, 1), "G": ("gold", 3.6, 2), "h": ("gold", 5.0, 3), "d": ("gold", 0.6, 1), "k": ("iron", 0, 2), "w": ("gold", 6, 2)}


def bronze():
    p = Pot()
    hollow = lambda z: 0.0 if z < 18 else min(12.6, float(np.interp(z, (18, 20, 24, 28, 31, 34), (12.6, 13, 12.2, 9.4, 6.6, 6.6))))
    belly = curve([(9, 4.5), (10, 8), (11, 10), (12, 11.5), (14, 13.4), (17, 15), (20, 15.4), (23, 15), (26, 13.6)], 9, 26)
    p.turned(9, belly, "bronze", lambda k: 0.2 + 5.0 * min(1, k * 1.25) - 1.0 * max(0, k - 0.8) * 5, (mirrored(CLOUD), 7, 6, "bronze", 5.6), hollow)
    plate = [14.0, 13.0, 11.9, 10.7, 9.6, 8.8]
    p.turned(26, plate, "iron", lambda k: 1.8 + 0.8 * k, (PETALS, 4, 0, "silver", 3.0), hollow, 0.5)
    for z, reach in ((25, 1), (24, 2), (23, 3)):                 # scalloped hem of the plate
        r = belly[z - 9] + 0.9

        def hem(x, y, z_, u, edge, reach=reach):
            at = abs((u * 9) % 1 - 0.5) * 2                      # 0 in the middle of a lobe
            if at < (1.0, 0.82, 0.5)[reach - 1]:
                return colour("silver", 2.6) if at > (0.86, 0.6, -1)[reach - 1] or reach == 3 else colour("iron", 2)
            return None
        p.disc(z, r, hem, r - 1.9)
    p.turned(32, [8.2, 7.8, 7.8], "copper", lambda k: 1.6 + k, (CORD, 0, 0, "copper", 3.8), hollow, 0.4)
    p.sculpted("cauldron/bronze", "iron", lambda x, y, z: z < 13 and math.hypot(x + .5, y + .5) > (belly[max(0, z - 9)] - 1 if z >= 9 else 0), tones=(0.8, 4.6), quarter=1)
    p.sculpted("cauldron/bronze", "iron", lambda x, y, z: z >= 18 and abs(x + .5) > (belly + plate + [8.2, 7.8, 7.8] + [0] * 30)[z - 9] + 0.2 and abs(y + .5) < 4, tones=(1.0, 5.4), quarter=2)
    lid = Pot()
    lid.turned(0, [8.6], "bronze", lambda k: 4.6)
    lid.turned(1, [8.0] * 5, "bronze", lambda k: 2.2 + k, (MEANDER, 3, 0, "bronze", 5.4), grain=0.5)
    lid.turned(6, [8.6], "bronze", lambda k: 5.0)
    lid.turned(7, [7.4, 6.2, 4.6, 2.9], "steel", lambda k: 2.8 + 1.4 * k, (("#.", ".#", "#."), 0, 0, "steel", 5), grain=0.7)
    lid.turned(11, [1.3, 1.0, 1.9, 2.3, 1.9, 1.0], "iron", lambda k: 2 + 2.6 * k, grain=0.4)
    return p, lid, 35


def jade():
    p = Pot()
    hollow = lambda z: 0.0 if z < 18 else min(13.4, float(np.interp(z, (18, 20, 26, 31), (12.6, 13.4, 12.4, 12.4))))
    belly = curve([(10, 7), (11, 10), (12, 12), (14, 14), (17, 15.3), (20, 15.4), (23, 14.7), (25, 13.9)], 10, 25)
    p.turned(10, belly, "jade", lambda k: 1.3 + 3.2 * k, (mirrored(CLOUD), 7, 6, "jade", 5.8), hollow, 1.2, 4.5)
    p.turned(14, [14.8], "gold", lambda k: 3.6, inner=lambda z: 13.0)
    p.turned(25, [14.8], "gold", lambda k: 3.0, inner=hollow)
    p.turned(26, [14.4] * 5, "gold", lambda k: 1.4 + 0.6 * k, (MEANDER, 3, 0, "gold", 4.6), hollow, 0.5)
    p.turned(31, [15.0], "gold", lambda k: 4.6, inner=lambda z: 12.4)
    p.sculpted("cauldron/jade", "gold", lambda x, y, z: z < 15 and math.hypot(x + .5, y + .5) > (belly[z - 10] - 1 if z >= 10 else 0), tones=(1.0, 5.4))
    for side in range(4):
        p.relief(SMALL_LION, side, 15, 19, GOLD_KEY)
        for a, z in ((-2, 18), (-2, 17), (1, 18), (1, 17), (-1, 16), (0, 16)):
            p.put(side, 16, a, z, colour("gold", 4.4))
    lid = Pot()
    lid.turned(0, [15.0], "gold", lambda k: 4.4)
    lid.turned(1, [14.0, 13.2, 12.0, 10.5, 8.7, 6.7], "jade", lambda k: 3.2 + 1.6 * k, (PETALS, 4, 0, "gold", 4.6), grain=1.2, size=4.5)
    lid.turned(7, [5.0], "gold", lambda k: 3.0)
    petals = lambda deep: (lambda x, y, z, u, edge: colour("gold", 5.0 - 2.6 * abs((u * 8 + deep) % 1 - 0.5) * 2) if abs((u * 8 + deep) % 1 - 0.5) < (0.5, 0.40, 0.22)[int(deep * 2)] or not edge else None)
    lid.disc(8, 4.4, petals(0.0))
    lid.disc(9, 4.4, petals(0.5))
    lid.disc(10, 3.4, petals(0.0))
    lid.turned(11, [2.3, 2.3, 1.5], "jade", lambda k: 5 + 2 * k, grain=0.3)
    return p, lid, 32


def dragon():
    p = Pot()
    hollow = lambda z: 0.0 if z < 19 else float(np.interp(z, (19, 22, 30, 36, 43), (21.5, 24.8, 24.6, 22.6, 22.6)))
    under = curve([(12, 6), (13, 13), (14, 17), (16, 21.5), (19, 25)], 12, 19)
    p.turned(12, under, "red", lambda k: 0.2 + 2.0 * k, None, hollow)
    p.turned(20, [27.0, 27.4], "gold", lambda k: 3.4 + k, None, hollow, 0.6)
    red = curve([(22, 26.6), (26, 28), (30, 27.6), (32, 26.8)], 22, 32)
    p.turned(22, red, "red", lambda k: 2.0 + 1.8 * k, (mirrored(CLOUD), 0, 2, "gold", 4.4), hollow, 0.8, 4.0)
    for z in range(29, 34):                                      # gold collar with pointed cloud lobes
        r = (red + [27])[z - 22] + 0.95

        def hem(x, y, z_, u, edge, z=z):
            at = abs((u * 12) % 1 - 0.5) * 2
            deep = (33 - z) / 4
            if at < 1 - 0.75 * deep:
                return colour("gold", 5.4 if at > 1 - 0.75 * deep - 0.22 else 3.2 + 0.6 * blotch(x, y, z_))
            return None
        p.disc(z, r, hem, r - 1.9)
    p.turned(33, [27.6, 27.0, 25.6, 24.8], "gold", lambda k: 4.4 - 1.8 * k, None, hollow, 0.7)
    p.turned(37, [25.4] * 5, "gold", lambda k: 1.3 + 0.5 * k, (MEANDER, 3, 0, "gold", 4.8), hollow, 0.5)
    p.turned(42, [26.2], "gold", lambda k: 5.0, None, hollow, 0.4)
    p.sculpted("cauldron/dragon", "gold", lambda x, y, z: z < 20 and math.hypot(x + .5, y + .5) > (under[z - 12] - 1.5 if z >= 12 else 0), tones=(1.0, 5.4))
    for side in range(4):
        p.relief(LION, side, 28, 25, GOLD_KEY)
        for a, z in ((-3, 24), (-3, 23), (-3, 22), (2, 24), (2, 23), (2, 22), (-2, 21), (-1, 20), (0, 20), (1, 21)):
            p.put(side, 30, a, z, colour("gold", 4.8))
    lid = Pot()
    dome = [25.4, 24.8, 23.8, 22.4, 20.6, 18.4, 15.8, 13.0]
    lid.turned(0, dome[:1], "gold", lambda k: 4.6, grain=0.5)
    lid.turned(1, dome[1:], "gold", lambda k: 2.4 + 1.6 * k, (PETALS, 4, 0, "red", 3.0), grain=0.7)
    lid.turned(8, [10.6, 10.0], "gold", lambda k: 5 - 1.6 * k, grain=0.4)
    lid.turned(10, [7.0], "gold", lambda k: 2.4)
    top = dome + [10.6, 10.0, 7.0]
    lid.sculpted("cauldron/dragon_lid", "gold", lambda x, y, z: z > 3 and (z >= len(top) or math.hypot(x + .5, y + .5) > top[z] + 0.3), tones=(1.4, 6.0), fill=0.5)
    return p, lid, 43


# ============================================================================= THE BLOCKS
TRIMS = {"bronze": ("bronze", "iron", "bronze", 5.6), "jade": ("jade", "gold", "gold", 4.6), "dragon": ("red", "gold", "gold", 4.6)}


def core(kind):
    main, trim, inlay, bright = TRIMS[kind]
    p = Pot()
    hollow = lambda z: 0.0 if z < 3 else (4.6 if z < 4 else 5.9 if z < 12 else 5.6)
    p.turned(0, [4.0], trim, lambda k: 2.4)
    p.turned(1, [5.6, 6.6, 7.3, 7.6, 7.6, 7.6, 7.4, 7.0, 6.6, 6.4, 6.3], main, lambda k: 1.4 + 2.6 * k, (mirrored(CLOUD), 7, 1, inlay, bright), hollow, 0.8)
    p.turned(12, [7.2, 7.2], trim, lambda k: 2.6 + 2 * k, None, hollow, 0.5)
    return p


def drum(kind):
    main, trim, inlay, bright = TRIMS[kind]
    p = Pot()
    p.turned(0, [7.9, 7.9], trim, lambda k: 2.4 + 1.8 * k, grain=0.5)
    p.turned(2, [7.4] * 12, main, lambda k: 1.8 + 1.8 * k, (mirrored(CLOUD), 7, 2, inlay, bright), grain=0.9)
    p.turned(14, [7.9, 7.9], trim, lambda k: 2.6 + 2 * k, grain=0.5)
    return p


def leg(kind):
    p = Pot()
    name = TRIMS[kind][1]
    p.sculpted(f"block/{kind}_cauldron_leg", name, lambda x, y, z: z < 14, tones=(1.0, 5.2), quarter=1)
    p.turned(14, [4.6, 4.6], name, lambda k: 3 + 1.6 * k, grain=0.4)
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
                    p.v[(x, y, z)] = colour("gold", (4.8 if near[1] == 0 else 2.6) + 0.6 * blotch(x, y, z, 2))
                else:
                    a, b = [c[i] for i in range(3) if i != out[0]]
                    on = KNOT[b - 1][a - 1] == "#"
                    p.v[(x, y, z)] = colour("gold", 4.2) if on else colour("red", 2.8 + 0.9 * blotch(x, y, z))
    return p


def clay():
    p = Pot()
    hollow = lambda z: 0.0 if z < 4 else float(np.interp(z, (4, 5, 8, 11, 14), (4.6, 5.6, 5.9, 5.3, 5.3)))
    p.turned(2, [4.4, 6.0, 6.8, 7.3, 7.4, 7.3, 6.9, 6.4, 6.0], "clay", lambda k: 0.6 + 3.4 * k, (CORD, 0, 4, "clay", 0.8), hollow, 0.9)
    p.turned(11, [6.0], "clay", lambda k: 2.0, None, hollow, 0.5)
    p.turned(12, [6.9, 6.9], "clay", lambda k: 3.6 + k, None, hollow, 0.6)
    for a in (0, 1, 2):
        t = math.radians(90 + 120 * a)
        for z in range(4):
            cx, cy = math.cos(t) * (5.2 - z * 0.4), math.sin(t) * (5.2 - z * 0.4)
            for x in range(-8, 8):
                for y in range(-8, 8):
                    if abs(x + .5 - cx) < 1.05 and abs(y + .5 - cy) < 1.05:
                        p.v[(x, y, z)] = colour("clay", 1.0 + 0.5 * z)
    for side in (0, 2):
        for a in (-1, 0):
            for z, d in ((10, 7), (9, 7), (8, 7), (7, 7)):
                p.put(side, d, a, z, colour("clay", 4.2 if z == 10 else 2.8))
    return p


def small_lid(source):
    """The lid as a block: every other pixel of the real one when it is wider than a block."""
    lid = source()[1]
    wide = max(max(abs(x), abs(y)) for x, y, _ in lid.v)
    k = max(1, math.ceil(wide / 9))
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
        lean = tier["formed_model"]["lid"]
        shapes = {"body": boxes(placed(body)), "lid_closed": boxes(placed(lid, height)),
                  "lid_open": boxes(leaning(lid, lean["open"], lean["tilt"]) - placed(body))}
        tier.pop("collision", None)
        text = json.dumps(tier, indent=2)[:-2] + ',\n  "collision": {\n'
        text += ",\n".join(f'    "{k}": ' + rows(v).replace("\n", "\n    ") for k, v in shapes.items()) + "\n  }\n}\n"
        open(file, "w", encoding="utf-8", newline="\n").write(text)
        print("  collision:", {k: len(v) for k, v in shapes.items()})
        core(name).write(None, f"{name}_cauldron")
        small_lid(build).write(None, f"{name}_cauldron_lid")
        if name != "dragon":
            leg(name).write(None, f"{name}_cauldron_leg")
        if name != "bronze":
            drum(name).write(None, f"{name}_cauldron_wall")
    base().write(None, "dragon_cauldron_base")
    clay().write(None, "alchemy_cauldron")
