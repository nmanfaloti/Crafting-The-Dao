"""
Creatures made as the game makes its own: a few large boxes, joined, each with a picture drawn on it. A part is a Boxes; its painter in
the game moves it. Lengths are in pixels of the model, one pixel of a picture is `unit` of them. The head looks towards -y, z goes up.

    p = Boxes(); p.box(p.node((0, 0, 4), rx=20), low, size, paint)

paint(q, n) gives (colour, whether it shines) for a pixel, or None for a hole; q is its place in the box, from (0, 0, 0) to size, and n
the way its face looks. A box with a size of 0 is a flat picture, seen from both sides.
"""
import json
import math
import pathlib
import random

import numpy as np
from PIL import Image

from spirit_herbs import ASSETS                             # first: it says where the files go
from pixel_pots import save


def rnd(*k):
    """The same value from 0 to 1 for the same whole numbers."""
    return random.Random(hash(tuple(int(i) for i in k)) & 0xffffffff).random()


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(c, str) else tuple(int(i) for i in c)


def turned(rx=0.0, ry=0.0, rz=0.0):
    """Turned around x, then y, then z, in degrees."""
    a, b, c = (math.radians(i) for i in (rx, ry, rz))
    x = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return z @ y @ x


class Node:
    """A place and a way to look, in that of its parent."""

    def __init__(self, parent=None, pivot=(0, 0, 0), rx=0.0, ry=0.0, rz=0.0, size=1.0):
        r, t = turned(rx, ry, rz) * size, np.array(pivot, float)
        self.r, self.t = (r, t) if parent is None else (parent.r @ r, parent.r @ t + parent.t)

    def on(self, q):
        return self.r @ np.asarray(q, float) + self.t


class Boxes:
    def __init__(self, unit=1.0):
        self.unit = unit
        self.faces = []                                                 # (four corners, normal, picture, what shines, flat)

    def node(self, pivot=(0, 0, 0), rx=0.0, ry=0.0, rz=0.0, parent=None):
        return Node(parent, pivot, rx, ry, rz)

    def box(self, node, low, size, paint):
        node = node or Node()
        low, size = np.array(low, float), np.array(size, int)
        for ax in range(3):
            u, v = [i for i in range(3) if i != ax]
            if not size[u] or not size[v]:
                continue
            for sign in (-1, 1) if size[ax] else (1,):
                n = np.zeros(3)
                n[ax] = sign
                pic, lit = np.zeros((size[v], size[u], 4), np.uint8), np.zeros((size[v], size[u]), bool)
                for i in range(size[u]):
                    for j in range(size[v]):
                        q = np.zeros(3)
                        q[ax], q[u], q[v] = size[ax] if sign > 0 else 0, i + 0.5, j + 0.5
                        c = paint(q, n)
                        if c is not None:
                            pic[j, i], lit[j, i] = (*rgb(c[0]), 255), bool(c[1])
                if not pic[..., 3].any():
                    continue
                corners = []
                for a, b in ((0, 0), (1, 0), (1, 1), (0, 1)):
                    q = np.zeros(3)
                    q[ax], q[u], q[v] = size[ax] if sign > 0 else 0, a * size[u], b * size[v]
                    corners.append(node.on((low + q) * self.unit))
                way = node.r @ n
                self.faces.append((np.array(corners), way / np.linalg.norm(way), pic, lit, not size[ax]))
        return self


# ============================================================================= WHAT IS DRAWN ON THEM
def fur(tones, seed, tall, tone=0.0, marks=None, lock=3):
    """Locks of a few pixels along the hair, lighter above. marks(q, n) gives what is drawn over it, or None."""
    def of(q, n):
        c = marks(q, n) if marks else None
        if c is not None:
            return c
        col, row = int(q[1] if n[0] else q[0]), q[1] if n[2] else q[2]
        k = rnd(seed, col, n[0] + 2, n[1] + 2, n[2] + 2, (row + lock * rnd(seed, col)) // lock)
        t = 1 + 2 * q[2] / tall + 1.5 * (k - 0.5) + tone
        return tones[max(0, min(len(tones) - 1, int(round(t))))], False
    return of


def drawn(half, wide, tall, tints, over):
    """A picture alike on both sides: its rows from the top, each from the middle outwards; a letter that has no tint shows what is under."""
    def of(q, n):
        a, r = int(abs(q[0] - wide / 2)), int(tall - q[2] if n[2] == 0 else q[1])
        mark = half[r][a] if 0 <= r < len(half) and a < len(half[r]) else "."
        return tints[mark] if mark in tints else over(q, n)
    return of


def torn(tones, seed, shines, from_=0.45, least=0.55, wave=1.05):
    """A flat lock with a torn end: t from its root to its end, a across."""
    def of(t, a):
        end = least + (1 - least) * abs(math.sin(a * wave + seed)) - 0.12 * rnd(seed * 7, a)
        if t > end:
            return None
        k = t / end
        return tones[min(len(tones) - 1, int(k * (len(tones) - 0.6) + 0.6 * rnd(seed * 7, a, 1)))], shines and k > from_
    return of


def plates(tones, seed, wide=4, long=4, tone=0.0, marks=None):
    """Scales or round feathers laid in rows, their edges towards +y (towards the ground for a face that looks along y): each is dark at
    its root and light at its edge."""
    def of(q, n):
        c = marks(q, n) if marks else None
        if c is not None:
            return c
        u, v = (q[0], 40 - q[2]) if n[1] else (q[2], q[1]) if n[0] else (q[0], q[1])
        row = int(v // long)
        a, b = int(u + wide // 2 * (row % 2)) % wide, int(v) % long
        side = a in (0, wide - 1)
        t = 2 + (1.2 if b == long - 1 and not side else -1.4 if b == 0 or side and b == long - 1 else 0.3 if not side else -0.2)
        t += 0.9 * n[2] + 0.8 * (rnd(seed, (u + wide // 2 * (row % 2)) // wide, row, n[0] + 2, n[1] + 2, n[2] + 2) - 0.5) + tone
        return tones[max(0, min(len(tones) - 1, int(round(t))))], False
    return of


def locks(p, spots, paint, node=None):
    """Flat locks: (root, long, wide, rx, ry, rz) for each; they leave towards +y, then are turned."""
    for k, (root, long, wide, rx, ry, rz) in enumerate(spots):
        of = paint(k)
        p.box(p.node(root, rx, ry, rz, parent=node), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, of=of, long=long: of(q[1] / long, q[0]))


# ============================================================================= WHERE THEY GO
def write(p, name, folder="beast"):
    """The mesh and its picture, for the game."""
    quads = []
    for corners, n, pic, lit, _ in p.faces:
        for shines in (False, True):
            part = pic.copy()
            part[lit != shines, 3] = 0
            if part[..., 3].any():
                quads.append((corners, n, part, shines))
    side = 16
    while True:                                                         # in rows, the tallest first
        x = y = row = 0
        places = {}
        for i in sorted(range(len(quads)), key=lambda i: -quads[i][2].shape[0]):
            h, w = quads[i][2].shape[:2]
            if x + w + 2 > side:
                x, y, row = 0, y + row, 0
            if w + 2 > side or y + h + 2 > side:
                break
            places[i] = (x + 1, y + 1)
            x, row = x + w + 2, max(row, h + 2)
        else:
            break
        side *= 2
    sheet = np.zeros((side, side, 4), np.uint8)
    out, last = [f"# Crafting The Dao - tools/models3d/boxes.py", f"mtllib {name}.mtl", f"o {name}"], None
    points, spots, ways, faces = [], [], [], {False: [], True: []}
    for i, (corners, n, pic, shines) in enumerate(quads):
        x, y = places[i]
        h, w = pic.shape[:2]
        sheet[y - 1:y + h + 1, x - 1:x + w + 1] = np.pad(pic, ((1, 1), (1, 1), (0, 0)), "edge")
        flip = np.cross(corners[1] - corners[0], corners[2] - corners[0]) @ n < 0
        order = (0, 3, 2, 1) if flip else (0, 1, 2, 3)
        uv = ((x, y), (x + w, y), (x + w, y + h), (x, y + h))
        at = []
        for k in order:
            points.append(corners[k])
            spots.append((uv[k][0] / side, 1 - uv[k][1] / side))
            at.append(f"{len(points)}/{len(spots)}/{len(quads) and i + 1}")
        ways.append(n)
        faces[shines].append("f " + " ".join(at))
    game = lambda q: (q[0], q[2], -q[1])
    out += ["v %.5f %.5f %.5f" % tuple(i / 16 for i in game(q)) for q in points] + ["vt %.6f %.6f" % q for q in spots] + ["vn %.4f %.4f %.4f" % game(q) for q in ways]
    for shines, mat in ((False, "shell"), (True, "glow")):
        if faces[shines]:
            out += [f"usemtl {mat}"] + faces[shines]
    path = f"{folder}/{name}"
    save(f"models/{path}.obj", "\n".join(out) + "\n")
    save(f"models/{path}.mtl", "newmtl shell\nKa 0 0 0\nKd 1 1 1\nmap_Kd #texture\n\nnewmtl glow\nKa 1 1 1\nKd 1 1 1\nmap_Kd #texture\n")
    save(f"models/{path}.json", json.dumps({"loader": "neoforge:obj", "model": f"ctdmod:models/{path}.obj", "flip_v": True, "automatic_culling": False, "emissive_ambient": True,
                                          "textures": {"texture": f"ctdmod:block/{path}", "particle": f"ctdmod:block/{path}"}}, indent=2) + "\n")
    file = pathlib.Path(ASSETS + f"textures/block/{path}.png")
    file.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(sheet, "RGBA").save(file)
    return len(quads)


# ============================================================================= A LOOK AT THEM
def seen(placed, size, yaw, pitch, zoom, look_at, far=170, soft=0.0):
    """A picture of parts put together, [(part, node)]. yaw 0 is its face, 90 its side."""
    ss = 2
    w, h = size[0] * ss, size[1] * ss
    col, deep = np.zeros((h, w, 4), np.uint8), np.full((h, w), 1e9)
    r, c = turned(rx=pitch) @ turned(rz=yaw), np.array(look_at, float)
    sun = np.array((0.35, -0.45, 0.82))
    for p, node in placed:
        for corners, n, pic, lit, flat in p.faces:
            q = (np.array([node.on(i) for i in corners]) - c) @ r.T
            q[:, 1] += far
            n = node.r @ n / max(1e-9, np.linalg.norm(node.r @ n))
            if not flat and (r @ n) @ q.mean(0) >= 0 or q[:, 1].min() < 5:
                continue
            s = np.stack([w / 2 + zoom * ss * far * q[:, 0] / q[:, 1], h / 2 - zoom * ss * far * q[:, 2] / q[:, 1]], 1)
            x0, y0 = np.maximum(0, np.floor(s.min(0)).astype(int))
            x1, y1 = np.minimum((w, h), np.ceil(s.max(0)).astype(int) + 1)
            if x0 >= x1 or y0 >= y1:
                continue
            a, u, v = q[0], q[1] - q[0], q[3] - q[0]                      # where the line through each pixel meets it
            x, y = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
            ray = np.stack([(x - w / 2) / (zoom * ss * far), np.ones_like(x), -(y - h / 2) / (zoom * ss * far)], -1)
            out = np.cross(u, v)
            under = ray @ out
            t = (a @ out) / np.where(np.abs(under) < 1e-9, 1e-9, under)
            hit = ray * t[..., None] - a
            i, j = np.floor(hit @ u / (u @ u) * pic.shape[1]).astype(int), np.floor(hit @ v / (v @ v) * pic.shape[0]).astype(int)
            ok = (i >= 0) & (j >= 0) & (i < pic.shape[1]) & (j < pic.shape[0]) & (t > 0) & (t < deep[y0:y1, x0:x1] - 1e-3)
            i, j = np.clip(i, 0, pic.shape[1] - 1), np.clip(j, 0, pic.shape[0] - 1)
            ok &= pic[j, i, 3] > 0
            shade = 0.95 if flat else min(1, 0.55 + 0.5 * max(0, n @ sun) + 0.1 * max(0, n[2]))
            shade += (1 - shade) * soft
            here = pic[j, i].astype(float)
            here[..., :3] *= np.where(lit[j, i], 1, shade)[..., None]
            deep[y0:y1, x0:x1][ok] = t[ok]
            col[y0:y1, x0:x1][ok] = here[ok].astype(np.uint8)
    return Image.fromarray(col, "RGBA").resize(size, Image.LANCZOS)
