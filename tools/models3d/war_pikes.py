"""
The spears of an army without its soldiers, for the arts of the Yang: one, one that carries a banner, those that fall from the sky and the
front of a charge. No Blender needed.

    python tools/models3d/war_pikes.py      writes assets/ctdmod/models/mesh/war/*.obj

A spear stands on its butt at the origin, its point up. The u of a point tells its matter to the shader (assets/ctdmod/shaders/core/war_pike):
the middle of one of the five parts of MATTERS. The v tells how far along the spear it is or, on a cloth, how far from its pole.
"""
import math
import os
import random

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "ctdmod", "models", "mesh", "war")
MATTERS = ("wood", "gold", "steel", "hair", "cloth")
HIGH = 3.4                                                          # of a spear, in blocks


def u(matter):
    return (MATTERS.index(matter) + 0.5) / len(MATTERS)


def unit(v):
    size = math.sqrt(sum(x * x for x in v)) or 1
    return tuple(x / size for x in v)


def cross(a, b):
    return a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]


def lathe(matter, rings, sides, flat=1.0):
    """Quads around the axis. @param rings (height, radius) from the lowest up @param flat how thick it is across, for a blade"""
    faces = []
    for (y0, r0), (y1, r1) in zip(rings, rings[1:]):
        slope = (r0 - r1) / max(1e-4, y1 - y0)
        for i in range(sides):
            corners = []
            for k, (y, r) in ((i, (y0, r0)), (i, (y1, r1)), (i + 1, (y1, r1)), (i + 1, (y0, r0))):
                a = 2 * math.pi * k / sides
                corners.append(((r * math.cos(a), y, flat * r * math.sin(a)), (u(matter), y / HIGH), unit((math.cos(a) * flat, slope, math.sin(a)))))
            faces.append(corners)
    return faces


def blade():
    """A leaf with a ridge: four faces, each flat."""
    outline = [(2.62, 0.035), (2.74, 0.115), (2.92, 0.105), (3.18, 0.055), (HIGH, 0.0)]
    faces = []
    for (y0, w0), (y1, w1) in zip(outline, outline[1:]):
        for side in (1, -1):
            for front in (1, -1):
                t0, t1 = 0.034 * (w0 > 0) * (1 - (y0 - 2.62) / 1.0), 0.034 * max(0, 1 - (y1 - 2.62) / 0.78)
                quad = [(0, y0, front * t0), (side * w0, y0, 0), (side * w1, y1, 0), (0, y1, front * t1)]
                normal = unit((side * 0.45, 0.10, front))
                if side * front < 0:
                    quad.reverse()
                faces.append([(p, (u("steel"), p[1] / HIGH), normal) for p in quad])
    return faces


def pike(sides=6):
    return lathe("wood", [(0.12, 0.034), (2.50, 0.030)], sides) + lathe("gold", [(0, 0.012), (0.02, 0.042), (0.14, 0.044), (0.15, 0.030)], sides) \
        + lathe("gold", [(2.47, 0.030), (2.49, 0.050), (2.58, 0.052), (2.64, 0.026)], sides) \
        + lathe("hair", [(2.14, 0.0), (2.17, 0.115), (2.30, 0.105), (2.48, 0.036)], sides + 2) + blade()


def cloth(low, high, wide, parts=10):
    """Hung from its pole, it flies towards x. It ends in two tails."""
    faces, rows = [], 5
    for i in range(parts):
        for k in range(rows):
            x0, x1 = wide * i / parts, wide * (i + 1) / parts
            corners = []
            for x, row in ((x0, k), (x1, k), (x1, k + 1), (x0, k + 1)):
                t = row / rows
                edge = 1 - 0.30 * (x / wide) * (1 - abs(2 * t - 1)) if x > 0.6 * wide else 1
                corners.append(((x * edge, low + (high - low) * t, 0), (u("cloth") + 0.08 * (t - 0.5), x / wide), (0, 0, 1)))
            faces.append(corners)
    return faces


def placed(faces, at=(0, 0, 0), lean=0.0, turn=0.0, size=1.0):
    """Leant towards x around its butt, then turned, then put somewhere."""
    def way(v):
        x, y, z = v
        x, y = x * math.cos(lean) + y * math.sin(lean), -x * math.sin(lean) + y * math.cos(lean)
        return x * math.cos(turn) + z * math.sin(turn), y, -x * math.sin(turn) + z * math.cos(turn)
    return [[(tuple(a * size + b for a, b in zip(way(p), at)), uv, way(n)) for p, uv, n in face] for face in faces]


def rain(count, half, deep, seed):
    """Points down: they stand on them, all over a square, some higher than others. Its middle is the origin, the lowest points at 0."""
    dice, faces, side = random.Random(seed), [], math.ceil(math.sqrt(count))
    for i in range(count):
        x, z = ((i % side + dice.uniform(0.15, 0.85)) / side * 2 - 1) * half, ((i // side + dice.uniform(0.15, 0.85)) / side * 2 - 1) * half
        fallen = [[((p[0], HIGH - p[1], -p[2]), uv, (n[0], -n[1], -n[2])) for p, uv, n in face] for face in pike(4)]
        faces += placed(fallen, (x, dice.uniform(0, deep), z), dice.uniform(-0.10, 0.10), dice.uniform(0, 6.28))
    return faces


def charge(wide, seed):
    """The front of a charge that goes towards x: three rows, each held higher than the one before, and two banners behind."""
    dice, faces = random.Random(seed), []
    for row, (lean, high, count) in enumerate(((1.44, 1.05, 7), (1.16, 1.35, 6), (0.80, 1.45, 6))):
        for i in range(count):
            z = ((i + 0.5 + dice.uniform(-0.18, 0.18)) / count - 0.5) * wide
            faces += placed(pike(5), (-2.2 - 0.9 * row, high + dice.uniform(-0.12, 0.12), z), lean + dice.uniform(-0.05, 0.05), dice.uniform(-0.05, 0.05), 1.15)
    for z in (-0.27 * wide, 0.27 * wide):
        faces += placed(pike(6), (-4.6, 0.8, z), 0.14, 0, 1.45) + placed(cloth(2.4, 4.2, 2.6), (-4.2, 0.9, z), 0.14, math.pi)
    return faces


def banner():
    return pike(8) + placed(cloth(1.15, 2.40, 1.55), (0.03, 0, 0))


def field(near, far, seed, share=0.25):
    """What a battle left on a quarter of the plain, from x towards z: spears that stand as they fell, some broken, a banner here and there."""
    dice, faces = random.Random(seed), []
    for _ in range(46):
        turn, away = dice.uniform(0, 2 * math.pi * share), math.sqrt(dice.uniform(near ** 2, far ** 2))
        at, lean, side, size = (away * math.cos(turn), -0.35, away * math.sin(turn)), abs(dice.gauss(0, 0.34)) + 0.04, dice.uniform(0, 2 * math.pi), dice.uniform(0.85, 1.25)
        kind = dice.random()
        if kind < 0.16:
            faces += placed(pike(6) + placed(cloth(1.15, 2.40, 1.55), (0.03, 0, 0)), at, lean * 0.5, side, 1.35 * size)
        elif kind < 0.36:                                           # thrown: it stands on its point
            faces += placed([[((p[0], HIGH - p[1], -p[2]), uv, (n[0], -n[1], -n[2])) for p, uv, n in face] for face in pike(5)], at, lean + 0.25, side, size)
        elif kind < 0.50:                                           # its head is gone
            faces += placed(lathe("wood", [(0.12, 0.034), (dice.uniform(1.0, 1.9), 0.032)], 5), at, lean, side, size)
        else:
            faces += placed(pike(5), at, lean, side, size)
    return faces


def write(name, faces):
    os.makedirs(OUT, exist_ok=True)
    known, rows = {"v": {}, "vt": {}, "vn": {}}, []

    def index(kind, value):
        value = tuple(round(x, 4) + 0.0 for x in value)
        return known[kind].setdefault(value, len(known[kind]) + 1)
    for face in faces:
        rows.append("f " + " ".join("/".join(str(index(kind, value)) for kind, value in zip(("v", "vt", "vn"), corner)) for corner in face))
    with open(os.path.join(OUT, name + ".obj"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Crafting The Dao - tools/models3d\n")
        for kind, values in known.items():
            f.writelines(f"{kind} {' '.join(f'{x:g}' for x in value)}\n" for value in values)
        f.write("\n".join(rows) + "\n")
    print(name, len(faces), "faces")


if __name__ == "__main__":
    write("pike", pike(8))
    write("banner", banner())
    write("rain", rain(16, 2, 0.9, 7))
    write("charge", charge(6, 3))
    write("field", field(27, 45, 11))
