"""
The void stone: a smooth crystal with two smaller ones at its foot. The game fills it with the void (see VoidCrystal.java).

    python tools/models3d/void_crystal.py          (plain Python: numpy and Pillow)

Units are blocks, y up, z towards the viewer; the origin is the middle of the item.
A crystal is what is left between planes: its facets, then the same planes worn along the edges, which catch the light.
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod"
FACET, EDGE = 0.25, 0.75                                            # place in the texture: left half, right half
COLOURS = {FACET: (24, 13, 42), EDGE: (126, 84, 190)}               # seen when a shader pack hides the void
SEED = 11


def unit(v):
    return v / np.linalg.norm(v)


def facets(random, sides, radius, top, bottom):
    """Planes (normal, distance) of a long stone cut to a point at both ends."""
    planes = []
    turns = [(i + random.uniform(-0.22, 0.22)) * 2 * math.pi / sides for i in range(sides)]
    for a in turns:
        planes.append((unit(np.array([math.cos(a), random.uniform(-0.09, 0.03), math.sin(a)])), radius * random.uniform(0.86, 1.08)))
    for a in turns:
        for tip, slope in ((top, 0.52), (bottom, -0.40)):
            normal = unit(np.array([math.cos(a + 0.12), slope * random.uniform(0.86, 1.14), math.sin(a + 0.12)]))
            planes.append((normal, normal[1] * tip * random.uniform(0.94, 1.0)))
    return planes


def cut(planes, index):
    """The polygon of a plane that is inside all the others."""
    normal, distance = planes[index]
    u = unit(np.cross(normal, (0, 1, 0) if abs(normal[1]) < 0.9 else (1, 0, 0)))
    v = np.cross(normal, u)
    polygon = [normal * distance + 4 * (a * u + b * v) for a, b in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
    for other, (n, d) in enumerate(planes):
        if other == index:
            continue
        kept = []
        for p, q in zip(polygon, polygon[1:] + polygon[:1]):
            a, b = n @ p - d, n @ q - d
            if a <= 0:
                kept.append(p)
            if (a < 0 < b) or (b < 0 < a):
                kept.append(p + (q - p) * a / (a - b))
        polygon = kept
        if len(polygon) < 3:
            return []
    return polygon


def crystal(random, sides, radius, top, bottom, wear, place, lean):
    """Its faces: (polygon, normal, place in the texture)."""
    planes = facets(random, sides, radius, top, bottom)
    polygons = [cut(planes, i) for i in range(len(planes))]
    worn = []
    for i in range(len(planes)):
        for j in range(i):
            shared = [p for p in polygons[i] if any(np.linalg.norm(p - q) < 1e-6 for q in polygons[j])]
            if len(shared) >= 2:
                normal = unit(planes[i][0] + planes[j][0])
                worn.append((normal, normal @ shared[0] - wear))
    a, b = (math.radians(x) for x in lean)                          # towards the right, then towards the viewer
    turn = np.array([[math.cos(a), math.sin(a), 0], [-math.sin(a), math.cos(a), 0], [0, 0, 1]]) @ np.array(
        [[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]])
    every = planes + worn
    out = []
    for i, (normal, _) in enumerate(every):
        polygon = cut(every, i)
        if polygon:
            out.append(([turn @ p + place for p in polygon], turn @ normal, FACET if i < len(planes) else EDGE))
    return out


def write(path, faces):
    lines = ["# Crafting The Dao - tools/models3d", f"vt {FACET} 0.5", f"vt {EDGE} 0.5"]
    corners = 0
    for n, (polygon, normal, part) in enumerate(faces, 1):
        lines += ["v %.5f %.5f %.5f" % tuple(p) for p in polygon] + ["vn %.4f %.4f %.4f" % tuple(normal)]
        names = [f"{corners + i + 1}/{1 if part == FACET else 2}/{n}" for i in range(len(polygon))]
        lines += [f"f {names[0]} {' '.join(names[i:i + 3])}" for i in range(1, len(names) - 1, 2)]
        corners += len(polygon)
    (ASSETS / f"models/mesh/{path}.obj").write_text("\n".join(lines) + "\n", newline="\n")
    picture = Image.new("RGB", (16, 8), COLOURS[FACET])
    picture.paste(COLOURS[EDGE], (8, 0, 16, 8))
    picture.save(ASSETS / f"textures/mesh/{path}.png")
    print(path, sum(line.startswith("f ") for line in lines), "faces")


if __name__ == "__main__":
    dice = np.random.default_rng(SEED)
    write("item/void_stone", crystal(dice, 6, 0.185, 0.47, -0.47, 0.0028, np.array([-0.02, 0.0, 0.0]), (7, 3))
          + crystal(dice, 5, 0.085, 0.23, -0.22, 0.0022, np.array([0.21, -0.23, 0.07]), (24, 10))
          + crystal(dice, 5, 0.062, 0.16, -0.17, 0.0020, np.array([-0.20, -0.29, 0.05]), (-27, 6)))
