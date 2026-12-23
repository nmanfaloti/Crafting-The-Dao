"""
Writes the collision boxes of the formed cauldrons from their meshes (plain Python, needs numpy):

    python tools/models3d/collision.py

The surface is cut in cells, and neighbouring cells are joined in as few boxes as possible.
"""
import json

import numpy as np

RES = "D:/Projets/Crafting-The-Dao/src/main/resources/"
CELLS = {"bronze": 1 / 8, "jade": 1 / 8, "dragon": 1 / 4}      # blocks


def surface(path):
    vs, tris = [], []
    for line in open(path, encoding="utf-8"):
        p = line.split()
        if line.startswith("v "):
            vs.append([float(x) for x in p[1:4]])
        elif line.startswith("f "):
            i = [int(c.split("/")[0]) - 1 for c in p[1:]]
            tris += [(i[0], i[k], i[k + 1]) for k in range(1, len(i) - 1)]
    return np.array(vs), tris


def cells(name, size):
    vs, tris = surface(f"{RES}assets/ctdmod/models/mesh/cauldron/{name}.obj")
    out = set()
    for t in tris:
        a, b, c = vs[list(t)]
        n = int(max(np.linalg.norm(b - a), np.linalg.norm(c - a), np.linalg.norm(c - b)) / size * 2.5) + 1
        u, v = np.meshgrid(np.arange(n + 1) / n, np.arange(n + 1) / n)
        keep = u + v <= 1 + 1e-9
        pts = a + u[keep][:, None] * (b - a) + v[keep][:, None] * (c - a)
        out |= {tuple(q) for q in np.floor(pts / size + 1e-6).astype(int)}
    return out


def boxes(left):
    left, out = set(left), []
    while left:
        lo = min(left, key=lambda c: (c[1], c[2], c[0]))
        hi = list(lo)
        for axis in (0, 2, 1):
            while True:
                span = [range(lo[i], hi[i] + 1) if i != axis else [hi[axis] + 1] for i in range(3)]
                side = [(x, y, z) for x in span[0] for y in span[1] for z in span[2]]
                if not all(c in left for c in side):
                    break
                hi[axis] += 1
        left -= {(x, y, z) for x in range(lo[0], hi[0] + 1) for y in range(lo[1], hi[1] + 1) for z in range(lo[2], hi[2] + 1)}
        out.append((lo, [h + 1 for h in hi]))
    return out


for name, size in CELLS.items():
    file = f"{RES}data/ctdmod/ctdmod/cauldron_tier/{name}.json"
    tier = json.load(open(file, encoding="utf-8"))
    shift = (0.5, -1.0, 0.5)                                   # meshes stand one block under the core
    tier["collision"] = [[round(c[i] * size + shift[i], 4) for c in b for i in range(3)] for b in boxes(cells(name, size))]
    text = json.dumps({k: v for k, v in tier.items() if k != "collision"}, indent=2)[:-2]
    rows = ",\n".join("    " + json.dumps(b) for b in tier["collision"])
    with open(file, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(text + ',\n  "collision": [\n' + rows + "\n  ]\n}\n")
    print(name, len(tier["collision"]), "boxes")
