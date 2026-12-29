"""
Flesh for the large beasts: round volumes that melt into each other, then a skin of voxels painted by where it looks. Lengths are in
pixels of the model; the head of a beast looks towards -y and z goes up.
"""
import math

import numpy as np

from pixel_pots import colour


class Flesh:
    """Volumes joined; a point is inside where the distance is under 0."""

    def __init__(self, melt=3.0):
        self.melt = melt
        self.parts = []

    def ball(self, middle, radii, melt=None, turn=0.0, tip=0.0):
        """An ellipsoid; turn is around z and tip around x, in degrees."""
        self.parts.append(("ball", np.array(middle, float), np.array(radii, float), melt, math.radians(turn), math.radians(tip)))
        return self

    def bone(self, a, b, ra, rb, melt=None):
        """From a to b, as wide as this at each end."""
        self.parts.append(("bone", np.array(a, float), np.array(b, float), melt, ra, rb))
        return self

    def both(self, shape, *args, **more):
        """The same on each side of the middle."""
        for s in (1, -1):
            if shape == "ball":
                (x, y, z), radii = args
                self.ball((s * x, y, z), radii, more.get("melt"), s * more.get("turn", 0), more.get("tip", 0))
            else:
                a, b, ra, rb = args
                self.bone((s * a[0], *a[1:]), (s * b[0], *b[1:]), ra, rb, more.get("melt"))
        return self

    def distance(self, q):
        """q: array (..., 3)."""
        total = None
        for kind, a, b, melt, m, n in self.parts:
            k = self.melt if melt is None else melt
            if kind == "ball":
                p = q - a
                if m:
                    c, s = math.cos(m), math.sin(m)
                    p = np.stack([p[..., 0] * c + p[..., 1] * s, -p[..., 0] * s + p[..., 1] * c, p[..., 2]], -1)
                if n:
                    c, s = math.cos(n), math.sin(n)
                    p = np.stack([p[..., 0], p[..., 1] * c + p[..., 2] * s, -p[..., 1] * s + p[..., 2] * c], -1)
                k0 = np.linalg.norm(p / b, axis=-1)
                k1 = np.linalg.norm(p / (b * b), axis=-1)
                d = k0 * (k0 - 1) / np.maximum(k1, 1e-6)
            else:
                ba = b - a
                t = np.clip(((q - a) @ ba) / max(1e-6, ba @ ba), 0, 1)
                d = np.linalg.norm(q - a - t[..., None] * ba, axis=-1) - (m + (n - m) * t)
            if total is None:
                total = d
            elif k <= 0:
                total = np.minimum(total, d)
            else:
                h = np.maximum(k - np.abs(total - d), 0) / k
                total = np.minimum(total, d) - h * h * k / 4
        return total

    def box(self, room):
        lows, highs = [], []
        for kind, a, b, _, m, n in self.parts:
            if kind == "ball":
                r = np.full(3, b.max()) if m or n else b
                lows.append(a - r)
                highs.append(a + r)
            else:
                r = max(m, n)
                lows.append(np.minimum(a, b) - r)
                highs.append(np.maximum(a, b) + r)
        return np.floor(np.min(lows, 0) - room).astype(int), np.ceil(np.max(highs, 0) + room).astype(int)

    def skin(self, grown=0.0, thick=2.0):
        """The cells of its surface, grown outwards by this: (cells, normals, distances). grown may be a function of the points."""
        low, high = self.box(6)
        axes = [np.arange(low[i], high[i] + 1) for i in range(3)]
        cells = np.stack(np.meshgrid(*axes, indexing="ij"), -1)
        q = cells + 0.5
        d = self.distance(q)
        g = np.stack(np.gradient(d), -1)
        g /= np.maximum(np.linalg.norm(g, axis=-1, keepdims=True), 1e-6)
        out = d - (grown(q, g) if callable(grown) else grown)
        kept = (out < 0) & (out > -thick)
        return cells[kept], g[kept], d[kept]

    def paint(self, plant, coat, grown=0.0, thick=None):
        """coat(x, y, z, normal, distance) gives (palette, tone), with a third value for what shines, or None for nothing. x, y and z
        are at the middle of the cell. Without thick it is full, for its inside to have no faces."""
        cells, normals, far = self.skin(grown, thick or 99)
        for (x, y, z), n, d in zip(cells.tolist(), normals, far):
            if thick is None and d < -2.2:
                plant.put((x, y, z), (0.5, 0.5, 0.5))
                continue
            look = coat(x + 0.5, y + 0.5, z + 0.5, n, d)
            if look is not None:
                plant.put((x, y, z), colour(look[0], look[1]), len(look) > 2 and look[2])
        return self


def tuft(plant, root, way, long, wide, tone, bend=(0, 0, 0)):
    """A lock of hair or a feather's end: tone(t) gives (palette, tone), and whether it shines. bend moves its end aside."""
    root, way = np.array(root, float), np.array(way, float)
    way /= np.linalg.norm(way)
    for i in range(int(long * 2) + 1):
        t = i / (long * 2)
        c = root + way * long * t + np.array(bend, float) * t * t
        w = wide * (1 - t) ** 0.8
        r = math.ceil(w)
        for dx in range(-r, r + 1):
            for dy in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    if dx * dx + dy * dy + dz * dz <= w * w + 0.2:
                        plant.put((c[0] + dx, c[1] + dy, c[2] + dz), colour(*tone(t)[:2]), len(tone(t)) > 2 and tone(t)[2])


# An eye from its side, its front on the left (or its inner corner, on a face seen from the front). It is small, of one bright colour, and
# lies deep in the shade of a heavy brow: b is this brow, k the shade, i the eye, h the hottest of it, p its pupil, and s the lid under it
LARGE_EYE = (
    "...bbbbbbb",
    "bbbbbbbbbb",
    "bbbbkkkiik",
    "bkkkiihhik",
    "kkihhikkk.",
    ".kkkkk....",
)
EYE = (
    "..bbbbbb",
    "bbbbbbbb",
    "bkkkkiik",
    "kkiihik.",
    ".khikk..",
    "..kkk...",
)
SMALL_EYE = (
    "...bbbb",
    "bbbbbbk",
    "bkkkiik",
    "kkihhk.",
    ".kkkk..",
)


def set_eyes(plant, art, corner, top, tints, front=False):
    """Two eyes set in a head: each column of them is flat, and lies where the skin was at its middle, so that the steps of the skin do not
    break them. corner is where their first column is, along y, or along x for a face seen from the front; tints: (palette, tone, whether
    it shines) for each letter."""
    skin = {}
    for x, y, z in list(plant.v) + list(plant.glow):
        a = max(x, -x - 1)
        along, out = (a, -y) if front else (y, a)
        skin[along, z] = max(skin.get((along, z), -999), out)
    middle = top - len(art) // 2
    for s in (1, -1):
        for c in range(len(art[0])):
            depth = skin.get((corner + c, middle), -999)
            for r in range(len(art)):
                mark = art[r][c]
                if mark == ".":
                    continue
                last = depth + (mark in "bs")
                name, tone, glows = tints[mark]
                for out in range(depth - 4, depth + 6):
                    a, y = (corner + c, -out) if front else (out, corner + c)
                    q = (a if s > 0 else -a - 1, y, top - r)
                    if out == last or mark == "b" and depth - 1 <= out < last or mark in "ihp" and depth - 3 <= out < last:
                        plant.put(q, colour(name, tone + (0.5 if r == 0 and mark == "b" else 0)), glows)
                    elif out > last:
                        plant.v.pop(q, None)
                        plant.glow.pop(q, None)
                    elif plant.v.get(q, (0.5, 0.5, 0.5)) == (0.5, 0.5, 0.5) and q not in plant.glow:
                        plant.put(q, colour(*tints["b" if mark == "b" else "k"][:2]))
