"""
Cuts sculpted models in cubes of one Minecraft pixel, and turns cubes into light meshes (plain Python, needs
numpy and Pillow). Used by pixel_pots.py.

The smooth models are read from build/models3d/<path>.obj and .png (copies of what run.py exports). In the
result, every face of a cube is one texel, and faces that lie side by side are joined in one quad.
"""
import os

import numpy as np
from PIL import Image

HOME = "D:/Projets/Crafting-The-Dao/"
SMOOTH = HOME + "build/models3d/"
FACES = [(0, 1), (0, -1), (1, 1), (1, -1), (2, 1), (2, -1)]     # axis, direction


def load(path):
    v, vt, tris = [], [], []
    for line in open(SMOOTH + path + ".obj", encoding="utf-8"):
        p = line.split()
        if line.startswith("v "):
            v.append([float(x) for x in p[1:4]])
        elif line.startswith("vt "):
            vt.append([float(x) for x in p[1:3]])
        elif line.startswith("f "):
            c = [[int(i) - 1 for i in q.split("/")[:2]] for q in p[1:]]
            tris += [(c[0], c[k], c[k + 1]) for k in range(1, len(c) - 1)]
    t = np.array(tris)
    image = np.asarray(Image.open(SMOOTH + path + ".png").convert("RGB"), np.float32) / 255
    return np.array(v)[t[:, :, 0]], np.array(vt)[t[:, :, 1]], image


def samples(path, cell):
    """Points spread on the surface: position, colour, normal, area."""
    pos, uv, image = load(path)
    e1, e2 = pos[:, 1] - pos[:, 0], pos[:, 2] - pos[:, 0]
    n = np.cross(e1, e2)
    area = np.linalg.norm(n, axis=1) / 2
    keep = area > 1e-9
    pos, uv, n, area = pos[keep], uv[keep], n[keep], area[keep]
    count = np.maximum(1, np.ceil(area / (cell / 5) ** 2)).astype(int)
    who = np.repeat(np.arange(len(pos)), count)
    rng = np.random.default_rng(1)
    a, b = rng.random(len(who)), rng.random(len(who))
    flip = a + b > 1
    a[flip], b[flip] = 1 - a[flip], 1 - b[flip]
    w = np.stack([1 - a - b, a, b], 1)[:, :, None]
    p = (pos[who] * w).sum(1)
    t = (uv[who] * w).sum(1)
    h, wd = image.shape[:2]
    x = np.clip((t[:, 0] * wd).astype(int), 0, wd - 1)
    y = np.clip(((1 - t[:, 1]) * h).astype(int), 0, h - 1)
    return p, image[y, x], (n / (2 * area[:, None]))[who], (area / count)[who]


def voxels(path, cell, fill=0.42):
    """{(x, y, z): six face colours}."""
    p, c, n, a = samples(path, cell)
    key = np.floor(p / cell + 1e-5).astype(int)
    cells, where = np.unique(key, axis=0, return_inverse=True)
    where = where.ravel()
    total = np.bincount(where, a)
    solid = total > fill * cell * cell
    colours = []
    for axis, d in FACES:
        w = a * (np.maximum(n[:, axis] * d, 0) ** 1.5 + 0.02)
        s = np.bincount(where, w)
        colours.append(np.stack([np.bincount(where, w * c[:, i] ** 2.2) / s for i in range(3)], 1) ** (1 / 2.2))
    colours = np.stack(colours, 1)
    return {tuple(k): colours[i] for i, k in enumerate(cells) if solid[i]}


def rectangles(vox):
    """Visible faces joined in rectangles: (axis, direction, plane, u0, v0, colours[v][u])."""
    out = []
    for f, (axis, d) in enumerate(FACES):
        ua, va = [i for i in range(3) if i != axis]
        planes = {}
        for k in vox:
            side = list(k)
            side[axis] += d
            if tuple(side) not in vox:
                planes.setdefault(k[axis], set()).add((k[ua], k[va]))
        for plane, left in planes.items():
            while left:
                u0, v0 = min(left, key=lambda q: (q[1], q[0]))
                u1 = u0
                while (u1 + 1, v0) in left:
                    u1 += 1
                v1 = v0
                while all((u, v1 + 1) in left for u in range(u0, u1 + 1)):
                    v1 += 1
                grid = np.zeros((v1 - v0 + 1, u1 - u0 + 1, 3))
                for u in range(u0, u1 + 1):
                    for v in range(v0, v1 + 1):
                        left.discard((u, v))
                        q = [0, 0, 0]
                        q[axis], q[ua], q[va] = plane, u, v
                        grid[v - v0, u - u0] = vox[tuple(q)][f]
                out.append((axis, d, plane, u0, v0, grid))
    return out


def pack(rects):
    """Places the rectangles in a square texture."""
    order = sorted(range(len(rects)), key=lambda i: (-rects[i][5].shape[0], -rects[i][5].shape[1]))
    size = 64
    while True:
        x = y = row = 0
        at = {}
        for i in order:
            h, w = rects[i][5].shape[:2]
            if x + w > size:
                x, y, row = 0, y + row, 0
            if y + h > size or w > size:
                break
            at[i] = (x, y)
            x, row = x + w, max(row, h)
        else:
            return size, at
        size *= 2


def build(*shapes):
    """shapes: ({(x, y, z): six face colours}, size of a cube), y up. Returns ([(obj text, faces)], shared picture)."""
    groups = [rectangles(vox) for vox, _ in shapes]
    rects = [r for g in groups for r in g]
    size, at = pack(rects)
    img = np.zeros((size, size, 3))
    for i, r in enumerate(rects):
        x, y = at[i]
        h, w = r[5].shape[:2]
        img[y:y + h, x:x + w] = r[5]
    picture = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
    out, first = [], 0
    for group, (_, cell) in zip(groups, shapes):
        out.append((obj(group, [at[first + i] for i in range(len(group))], size, cell), len(group)))
        first += len(group)
    return out, picture


def obj(rects, at, size, cell):
    lines, vs, vts = [], [], []
    e = 0.02 / size                                        # stay inside the texels
    for i, (axis, d, plane, u0, v0, grid) in enumerate(rects):
        x, y = at[i]
        h, w = grid.shape[:2]
        ua, va = [k for k in range(3) if k != axis]
        level = (plane + (1 if d > 0 else 0)) * cell
        corners = [(0, 0), (1, 0), (1, 1), (0, 1)]
        if (d > 0) == (axis == 1):                         # counter-clockwise from outside
            corners.reverse()
        face = []
        for cu, cv in corners:
            q = [0.0, 0.0, 0.0]
            q[axis], q[ua], q[va] = level, (u0 + cu * w) * cell, (v0 + cv * h) * cell
            vs.append("v %.5f %.5f %.5f" % tuple(q))
            vts.append("vt %.6f %.6f" % ((x + cu * w) / size + (e if cu == 0 else -e), 1 - ((y + cv * h) / size + (e if cv == 0 else -e))))
            face.append(f"{len(vs)}/{len(vs)}/{FACES.index((axis, d)) + 1}")
        lines.append("f " + " ".join(face))
    vns = ["vn " + " ".join(str(d if k == axis else 0) for k in range(3)) for axis, d in FACES]
    return "\n".join(["# Crafting The Dao - tools/models3d"] + vs + vts + vns + lines) + "\n"
