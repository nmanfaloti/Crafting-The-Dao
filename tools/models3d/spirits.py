"""What the greatest flames are made of: a dragon, a tree and its leaves, crystals of ice, the petals of a lotus.
They have no texture: the game covers them with fire (shader "spirit"), which only needs their texture coordinates:
u goes from one side to the other, v along the shape, both 0 to 1. Run after ctd3d.py and creatures.py, then

    spirits()            # or spirits("dragon", "tree")
"""
import random

SPIRITS = {}


def spirit(faces, flat=False, far=0):
    """Registers a shape of about that many faces, and a lighter one (name_far): the function gives (object, function from a point to its (u, v))."""
    def keep(build):
        SPIRITS[build.__name__] = (build, faces, flat)
        if far:
            SPIRITS[build.__name__ + "_far"] = (build, far, flat)
        return build
    return keep


def spirits(*names):
    scene()
    clear("spirit_")
    for i, name in enumerate(names or SPIRITS):
        build, faces, flat = SPIRITS[name]
        random.seed(7)
        ob, unwrap = build()
        low = lighter(ob, faces) if faces else ob
        if low is not ob:
            bpy.data.objects.remove(ob, do_unlink=True)
        low.name = "spirit_" + name
        low.data.shade_flat() if flat else low.data.shade_smooth()
        if unwrap:
            layer = low.data.uv_layers.active or low.data.uv_layers.new()
            for loop in low.data.loops:
                layer.data[loop.index].uv = unwrap(low.data.vertices[loop.vertex_index].co)
        write_obj(low, f"{ROOT}/models/mesh/spirit/{name}.obj")
        print(name, len(low.data.polygons), "faces", tuple(round(d, 2) for d in low.dimensions))


# ============================================================================= DRAGON
@spirit(4400, far=1500)
def dragon():
    """Stretched along X: its neck at the origin, its head towards +X, its tail at -LENGTH. The game bends it."""
    length, k = 11.0, 6.2
    girth = lambda t: 0.27 + 0.19 * math.sin(math.pi * min(1, t * 1.5)) if t < 0.33 else 0.46 * (1 - ((t - 0.33) / 0.67) ** 1.5) + 0.03
    n = 14
    pieces = [sweep("dg", [(0.25 - (length + 0.25) * i / (n - 1), 0, 0) for i in range(n)], [girth(i / (n - 1)) for i in range(n)], 18, 140, 0.9)]
    pieces += [move(p, Matrix.Translation((0.05, 0, -0.30)) @ Matrix.Rotation(math.radians(22), 4, "Y")) for p in dragon_head(k)]
    for i in range(46):                                                      # the crest on its back
        t = 0.03 + 0.93 * i / 45
        x, r = -length * t, girth(t)
        high = 0.30 + 0.34 * math.sin(math.pi * min(1, t * 1.6 + 0.15)) ** 2
        pieces.append(sweep("fin", [(x + 0.10, 0, r * 0.6), (x - 0.05, 0, r + high * 0.55), (x - 0.34, 0, r + high)], [0.15, 0.10, 0.004], 6, 9, 0.42))
    for t, size in ((0.24, 1.0), (0.60, 0.85)):                              # legs folded back as it flies
        for side in (-1, 1):
            x, r = -length * t, girth(t)
            knee, foot = Vector((x - 0.42 * size, side * (r + 0.40 * size), -r * 0.9)), Vector((x + 0.15 * size, side * (r + 0.62 * size), -r - 0.42 * size))
            pieces.append(ball("ms", (x, side * r * 0.65, -r * 0.15), (0.38 * size, 0.20 * size, 0.32 * size), detail=3))
            pieces.append(sweep("leg", [(x, side * r * 0.7, -r * 0.2), knee, foot], [0.22 * size, 0.14 * size, 0.09 * size], 10, 18))
            for c in range(4):
                a = math.radians(-50 + 100 * c / 3)
                d = Vector((math.cos(a), math.sin(a), 0))
                pieces.append(sweep("claw", [foot, foot + d * 0.20 * size + Vector((0, 0, 0.06)), foot + d * 0.36 * size - Vector((0, 0, 0.10))],
                                    [0.065 * size, 0.05 * size, 0.004], 6, 9))
            pieces.append(sweep("tuft", [knee, knee + Vector((-0.35, side * 0.1, 0.12)), knee + Vector((-0.75, side * 0.05, 0.02))], [0.11, 0.08, 0.004], 6, 10, 0.5))
    for i in range(9):                                                       # the tail ends in flames
        a = 2 * math.pi * i / 9
        d = Vector((0, math.cos(a), math.sin(a)))
        e = Vector((-length + 0.35, 0, 0))
        far = 0.9 + 0.35 * (i % 3)
        pieces.append(sweep("tail", [e, e + Vector((-0.35 * far, 0, 0)) + d * 0.24, e + Vector((-0.9 * far, 0, 0)) + d * 0.30,
                                     e + Vector((-1.45 * far, 0, 0)) + d * 0.12], [0.07, 0.10, 0.06, 0.003], 6, 14, 0.6))
    for side in (-1, 1):                                                     # long whiskers
        pieces.append(sweep("whisker", [(1.25, side * 0.17, 0.30), (1.6, side * 0.6, 0.25), (0.6, side * 0.95, 0.5), (-0.6, side * 1.05, 0.2),
                                        (-1.7, side * 1.25, 0.5)], [0.04, 0.036, 0.03, 0.022, 0.003], 6, 44))
    return fuse("dragon", pieces, 0.030, 1), lambda p: (abs(math.atan2(p.y, -p.z)) / math.pi, min(1, max(0, (1.7 - p.x) / (length + 3.1))))


# ============================================================================= TREE
def _branches():
    """The skeleton of the tree: [(points, radii)], and the places where leaves grow. 10 high."""
    limbs, tips = [], []

    def grow(at, way, length, thick, level):
        points, p, d = [at], Vector(at), Vector(way).normalized()
        steps = 4
        for i in range(steps):
            d = (d + Vector((random.uniform(-1, 1), random.uniform(-1, 1), random.uniform(-0.2, 0.7))) * 0.28).normalized()
            p = p + d * length / steps
            points.append(tuple(p))
        limbs.append((points, [thick, thick * 0.85, thick * 0.7, thick * 0.55, thick * 0.42]))
        if level == 0:
            tips.append(tuple(p))
            return
        n = 3 if level > 1 else 2
        turn_ = random.uniform(0, 6.28)
        for i in range(n):
            a = turn_ + 2 * math.pi * i / n
            out = Vector((math.cos(a), math.sin(a), 0.0))
            grow(points[-1 - (i % 2)], d * 0.55 + out * 0.95 + Vector((0, 0, 0.12)), length * 0.72, thick * 0.55, level - 1)
        tips.append(tuple(p))
    for i in range(6):
        a = 2 * math.pi * i / 6 + 0.3
        grow((0.25 * math.cos(a), 0.25 * math.sin(a), 4.0 + 0.32 * (i % 3)), (math.cos(a), math.sin(a), 0.85), 2.5, 0.34, 2)
    return limbs, tips


@spirit(4500)
def tree():
    """A trunk of plaited stems, 4 blocks to its fork and about 10 to its top; its foot at the origin."""
    limbs, _ = _branches()
    pieces = [sweep("limb", p, r, 8, 16) for p, r in limbs]
    for i in range(7):                                                       # the stems of the trunk, that become the roots
        a = 2 * math.pi * i / 7
        at = lambda far, turn_, z: (far * math.cos(a + turn_), far * math.sin(a + turn_), z)
        pieces.append(sweep("stem", [at(3.6, -0.5, -0.25), at(2.3, -0.35, 0.18), at(1.15, -0.15, 0.55), at(0.62, 0.3, 1.6), at(0.44, 1.0, 2.9), at(0.42, 1.7, 4.3)],
                            [0.10, 0.24, 0.36, 0.36, 0.30, 0.24], 10, 44))
    return fuse("tree", pieces, 0.07, 2), lambda p: (abs(math.atan2(p.y, p.x)) / math.pi, min(1, max(0, p.z / 10)))


@spirit(0)
def leaves():
    """Clusters of leaves round the tips of the tree. u, v: on each leaf, from its root."""
    _, tips = _branches()
    bm = bmesh.new()
    layer = bm.loops.layers.uv.new()
    for tip in tips:
        for i in range(19):
            d = Vector((random.gauss(0, 1), random.gauss(0, 1), random.gauss(0.15, 0.7))).normalized()
            root = Vector(tip) + d * random.uniform(0.15, 1.0)
            along = (d + Vector((random.uniform(-0.6, 0.6), random.uniform(-0.6, 0.6), random.uniform(-0.9, 0.2)))).normalized()
            side = along.cross(Vector((random.uniform(-1, 1), random.uniform(-1, 1), 1))).normalized()
            size = random.uniform(0.42, 0.80)
            up = side.cross(along)
            grid = [[bm.verts.new(root + along * size * v + side * size * 0.30 * u + up * size * (0.12 * u * u - 0.22 * v * v)) for u in (-1, 0, 1)] for v in (0, 0.5, 1)]
            for j in range(2):
                for k in range(2):
                    f = bm.faces.new((grid[j][k], grid[j][k + 1], grid[j + 1][k + 1], grid[j + 1][k]))
                    for loop, (u, v) in zip(f.loops, ((k, j), (k + 1, j), (k + 1, j + 1), (k, j + 1))):
                        loop[layer].uv = (u / 2, v / 2)
    return mesh("leaves", bm), None


# ============================================================================= ICE
def _crystal(bm, foot, way, length, width, plain=False):
    """A six-sided crystal with an uneven point; plain: without the ring in the middle of its sides."""
    m = Matrix.Translation(foot) @ Vector((0, 0, 1)).rotation_difference(Vector(way).normalized()).to_matrix().to_4x4() @ Matrix.Rotation(random.uniform(0, 1), 4, "Z")
    layer = bm.loops.layers.uv.verify()
    radii = [random.uniform(0.82, 1.18) for _ in range(6)]
    rows = [(-0.12, 0.70), (0.45, 1.0), (0.74, 0.86)]
    rows = [rows[0], rows[2]] if plain else rows
    rings = [[(width * w * radii[i] * math.cos(math.pi * i / 3), width * w * radii[i] * math.sin(math.pi * i / 3),
               length * (z + (random.uniform(-0.05, 0.05) if z > 0.7 else 0))) for i in range(6)] for j, (z, w) in enumerate(rows)]
    tip = (width * random.uniform(-0.2, 0.2), width * random.uniform(-0.2, 0.2), length)
    faces = []
    for a, b in zip(rings, rings[1:]):
        faces += [(a[i], a[(i + 1) % 6], b[(i + 1) % 6], b[i]) for i in range(6)]
    faces += [(rings[-1][i], rings[-1][(i + 1) % 6], tip) for i in range(6)]
    for points in faces:
        f = bm.faces.new([bm.verts.new(m @ Vector(p)) for p in points])
        for loop, p, u in zip(f.loops, points, (0, 1, 1, 0) if len(points) == 4 else (0, 1, 0.5)):
            loop[layer].uv = (u, max(0, p[2] / length))


@spirit(0, flat=True)
def crystals():
    """A burst of ice, 1 high, its foot at the origin."""
    bm = bmesh.new()
    _crystal(bm, (0, 0, 0), (0.05, 0.03, 1), 1.0, 0.13)
    for i in range(7):
        a = 2 * math.pi * i / 7 + random.uniform(-0.25, 0.25)
        lean = random.uniform(0.35, 0.95)
        _crystal(bm, (0.08 * math.cos(a), 0.08 * math.sin(a), 0), (lean * math.cos(a), lean * math.sin(a), 1), random.uniform(0.42, 0.80), random.uniform(0.06, 0.10))
    return mesh("crystals", bm, False), None


@spirit(0, flat=True)
def crystals_far():
    """The same from afar: fewer crystals, with plain sides."""
    bm = bmesh.new()
    _crystal(bm, (0, 0, 0), (0.05, 0.03, 1), 1.0, 0.13, True)
    for i in range(4):
        a = 2 * math.pi * i / 4 + 0.4
        lean = 0.45 + 0.2 * (i % 3)
        _crystal(bm, (0.08 * math.cos(a), 0.08 * math.sin(a), 0), (lean * math.cos(a), lean * math.sin(a), 1), 0.75 - 0.08 * i, 0.09, True)
    return mesh("crystals_far", bm, False), None


@spirit(0, flat=True)
def shard():
    """One crystal, 1 high."""
    bm = bmesh.new()
    _crystal(bm, (0, 0, 0), (0, 0, 1), 1.0, 0.16)
    return mesh("shard", bm, False), None


# ============================================================================= LOTUS
@spirit(0)
def petal():
    return _petal("petal", 8, 14)


@spirit(0)
def petal_far():
    """For small ones, and from afar."""
    return _petal("petal_far", 2, 6)


def _petal(name, across, along):
    """A petal lying along +X, 1 long, hinged at the origin: hollow like a spoon, its tip turned up in a point."""
    bm = bmesh.new()
    layer = bm.loops.layers.uv.new()

    def at(i, j):
        u, v = 2 * i / across - 1, j / along
        wide = 0.27 * (math.sin(math.pi * min(0.985, 0.06 + 0.94 * v) ** 0.78)) ** 0.72 * (1 - 0.25 * v ** 6)
        lift = 0.10 * math.sin(math.pi * v * 0.9) * -1 + 0.34 * v ** 3.2
        return Vector((v * (1 - 0.06 * v), wide * u, lift + 0.42 * wide * u * u + 0.018 * math.cos(u * 9) * math.sin(math.pi * v)))
    verts = [[bm.verts.new(at(i, j)) for i in range(across + 1)] for j in range(along + 1)]
    for j in range(along):
        for i in range(across):
            f = bm.faces.new((verts[j][i], verts[j][i + 1], verts[j + 1][i + 1], verts[j + 1][i]))
            for loop, (a, b) in zip(f.loops, ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))):
                loop[layer].uv = (a / across, b / along)
    return mesh(name, bm), None


@spirit(1400)
def heart():
    """The pod of the lotus and its stamens, 1 wide."""
    pieces = [lathe("pod", [(0, -0.10), (0.16, -0.06), (0.30, 0.12), (0.36, 0.30), (0.33, 0.36), (0, 0.35)], 40, 40)]
    for i in range(1 + 6 + 11):
        a, far = (0, 0) if i == 0 else (2 * math.pi * i / 6, 0.13) if i < 7 else (2 * math.pi * i / 11, 0.25)
        pieces.append(ball("seed", (far * math.cos(a), far * math.sin(a), 0.36), (0.035, 0.035, 0.03), detail=2))
    pod = fuse("pod", pieces, 0.02, 1)
    pod = modified(pod, lambda o: setattr(o.modifiers.new("d", "DECIMATE"), "ratio", 0.10)) or pod
    stamens = []
    for i in range(30):
        a = 2 * math.pi * i / 30
        d, z = Vector((math.cos(a), math.sin(a), 0)), Vector((0, 0, 1))
        stamens.append(sweep("stamen", [d * 0.28, d * 0.42 + z * 0.22, d * (0.50 + 0.05 * (i % 2)) + z * 0.44], [0.010, 0.009, 0.022], 4, 6))
    return merge("heart", [pod] + stamens), lambda p: (min(1, math.hypot(p.x, p.y) * 2), min(1, max(0, p.z / 0.45)))
