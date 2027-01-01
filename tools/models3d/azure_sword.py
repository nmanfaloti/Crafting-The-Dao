"""
The sword of the sky of the Namgung, for all their arts: carved steel, a groove of azure light down its middle, a guard of gold as two wings,
and a stone of azure at both ends of its grip. It is drawn from the size of an arm to that of a tower. No Blender needed.

    python tools/models3d/azure_sword.py      writes assets/ctdmod/models/mesh/azure/sword.obj

Its point is at the origin, its grip up; it is wide along x and thin along z. The u of a point tells its matter to the shader
(assets/ctdmod/shaders/core/azure_sword): one of the four parts of MATTERS, and how far aside of its middle inside that part. The v tells how high.
"""
import math

import war_pikes

MATTERS = ("steel", "gold", "grip", "stone")
HIGH = 5.6                                                          # from its point to its pommel, in blocks
GUARD = 4.10                                                        # where the blade stops
HALF, THICK = 0.30, 0.085


def u(matter, aside=0.0):
    return (MATTERS.index(matter) + 0.5 + 0.45 * aside) / len(MATTERS)


def point(matter, p, normal, aside=0.0):
    return p, (u(matter, aside), p[1] / HIGH), war_pikes.unit(normal)


def blade():
    """Its edges narrow a little to the middle, as on the swords of an emperor; a flat groove on each side, between two slopes."""
    outline = [(0.0, 0.0), (0.34, 0.17), (0.72, 0.235), (1.6, 0.225), (2.6, 0.235), (3.6, 0.27), (GUARD, HALF)]
    faces = []
    for (y0, w0), (y1, w1) in zip(outline, outline[1:]):
        t0, t1 = (THICK * min(1, w / 0.2) for w in (w0, w1))
        for front in (1, -1):
            for a, b, slope in ((-1, -0.30, -1), (-0.30, 0.30, 0), (0.30, 1, 1)):
                corners = []
                for y, w, t, side in ((y0, w0, t0, a), (y0, w0, t0, b), (y1, w1, t1, b), (y1, w1, t1, a)):
                    deep = 0 if abs(side) == 1 else t * (0.55 if slope == 0 else 1.0)
                    corners.append(point("steel", (side * w, y, front * deep), (slope * 0.55, 0.05, front), side))
                faces.append(corners if front > 0 else corners[::-1])
    return faces


def slab(matter, outline, thick, aside=0.0):
    """A plate cut along an outline (x, y), its edge bevelled."""
    faces, n = [], len(outline)
    cx, cy = sum(p[0] for p in outline) / n, sum(p[1] for p in outline) / n
    inner = [(cx + (x - cx) * 0.80, cy + (y - cy) * 0.72) for x, y in outline]
    for i in range(n):
        (x0, y0), (x1, y1) = outline[i], outline[(i + 1) % n]
        (a0, b0), (a1, b1) = inner[i], inner[(i + 1) % n]
        away = (y1 - y0, x0 - x1)
        for front in (1, -1):
            faces.append([point(matter, p, (away[0], away[1], front * 0.35), aside) for p in ((x0, y0, 0), (x1, y1, 0), (a1, b1, front * thick), (a0, b0, front * thick))])
            faces.append([point(matter, p, (0, 0, front), aside) for p in ((a0, b0, front * thick), (a1, b1, front * thick), (cx, cy, front * thick), (cx, cy, front * thick))])
    return faces


def guard():
    """Two wings of three feathers each that look down along the blade, and the collar that holds them."""
    faces = []
    for side in (1, -1):
        for far, low, high, thick in ((1.02, -0.34, 0.20, 0.07), (0.82, -0.12, 0.26, 0.10), (0.58, 0.06, 0.32, 0.13)):
            wing = [(0.10, GUARD + high * 0.2), (far * 0.62, GUARD + low * 0.30), (far, GUARD + low), (far * 0.92, GUARD + low * 0.3 + 0.12), (far * 0.55, GUARD + high), (0.10, GUARD + high + 0.05)]
            wing = [(side * x, y) for x, y in wing]
            faces += slab("gold", wing if side > 0 else wing[::-1], thick)
    return faces + slab("gold", [(-0.36, GUARD - 0.20), (0.0, GUARD - 0.46), (0.36, GUARD - 0.20), (0.26, GUARD + 0.38), (-0.26, GUARD + 0.38)], 0.16)


def stone(at, size, flat):
    """Cut as a diamond."""
    faces, sides = [], 6
    for front in (1, -1):
        for i in range(sides):
            a, b = 2 * math.pi * i / sides, 2 * math.pi * (i + 1) / sides
            pa, pb = ((math.cos(x) * size, math.sin(x) * size * 1.35) for x in (a, b))
            mid = ((pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2, front * size)
            rim = [(at[0] + p[0], at[1] + p[1], front * flat) for p in (pa, pb)]
            top = [(at[0] + p[0] * 0.5, at[1] + p[1] * 0.5, front * (flat + size * 0.5)) for p in (pb, pa)]
            faces.append([point("stone", p, mid) for p in rim + top])
            centre = (at[0], at[1], front * (flat + size * 0.5))
            faces.append([point("stone", p, (0, 0, front)) for p in (top[1], top[0], centre, centre)])
    return faces


def lathe(matter, rings, sides):
    faces = []
    for (y0, r0), (y1, r1) in zip(rings, rings[1:]):
        for i in range(sides):
            corners = []
            for k, y, r in ((i, y0, r0), (i, y1, r1), (i + 1, y1, r1), (i + 1, y0, r0)):
                a = 2 * math.pi * k / sides
                corners.append(point(matter, (r * math.cos(a), y, r * math.sin(a)), (math.cos(a), (r0 - r1) / (y1 - y0), math.sin(a)), 0))
            faces.append(corners)
    return faces


def sword():
    top = GUARD + 0.36
    grip = lathe("grip", [(top, 0.115), (top + 0.42, 0.135), (HIGH - 0.30, 0.105)], 8)
    pommel = lathe("gold", [(HIGH - 0.34, 0.10), (HIGH - 0.28, 0.19), (HIGH - 0.10, 0.20), (HIGH, 0.0)], 8)
    return blade() + guard() + grip + pommel + stone((0, GUARD + 0.02), 0.13, 0.15) + stone((0, HIGH - 0.19), 0.09, 0.17)


if __name__ == "__main__":
    war_pikes.OUT = war_pikes.os.path.join(war_pikes.OUT, "..", "azure")
    war_pikes.write("sword", sword())
