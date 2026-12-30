"""What the greatest flames are made of: a dragon, a tree and its leaves, crystals of ice, the petals of a lotus,
the tiger of the Peng and its paw, the hand of Shaolin, and the plum tree of Mount Hua.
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

# ============================================================================= TIGER
@spirit(5200, far=1700)
def tiger():
    """Standing on the origin, looking towards +X, 1.2 high at the shoulders; the game moves its legs, its spine and its tail
    (TigerBody.java, that knows the same joints). u: 0 its belly, 1 its back; from 2 on, teeth and claws. v: along its stripes."""
    o, sharp = [], []
    b = lambda c, s, r=(0, 0, 0), d=3: o.append(ball("tg", c, s, r, d))
    s = lambda p, r, f=1.0, n=26, sides=12: o.append(sweep("tg", p, r, sides, n, f))

    def point(p, r):                                                         # what it bites and tears with
        o.append(sweep("tp", p, r, 7, 9))
        sharp.append((Vector(p[-1]), (Vector(p[-1]) - Vector(p[0])).length * 0.8))

    # the trunk: a deep chest, a tucked belly, strong haunches, shoulder blades higher than the back
    s([(-0.98, 0, 0.90), (-0.72, 0, 0.90), (-0.30, 0, 0.90), (0.12, 0, 0.92), (0.48, 0, 0.95), (0.74, 0, 1.03)], [0.17, 0.265, 0.235, 0.265, 0.30, 0.21], 0.84, 60, 22)
    b((0.42, 0, 0.78), (0.32, 0.22, 0.22))
    for y in (-1, 1):
        b((0.44, y * 0.17, 1.02), (0.24, 0.10, 0.25), (0, 18, 0))            # shoulder blade
        b((0.46, y * 0.20, 0.78), (0.17, 0.11, 0.22), (0, -8, 0))
        b((-0.74, y * 0.16, 0.86), (0.28, 0.14, 0.28), (0, 14, 0))           # haunch
        b((-0.66, y * 0.19, 0.64), (0.18, 0.11, 0.21), (0, -18, 0))
        # fore leg, then hind leg
        s([(0.47, y * 0.20, 0.80), (0.42, y * 0.215, 0.52), (0.47, y * 0.21, 0.26), (0.49, y * 0.21, 0.09)], [0.145, 0.105, 0.080, 0.088], 0.92)
        s([(-0.70, y * 0.19, 0.74), (-0.60, y * 0.21, 0.50), (-0.82, y * 0.205, 0.30), (-0.78, y * 0.205, 0.09)], [0.165, 0.115, 0.066, 0.080], 0.9, 34)
        for x, size in ((0.52, 1.0), (-0.74, 0.94)):                         # paws: four toes, their claws out
            b((x, y * 0.21, 0.068), (0.125 * size, 0.108 * size, 0.070))
            for c in range(4):
                a = math.radians(-33 + 22 * c)
                d = Vector((math.cos(a), math.sin(a), 0))
                q = Vector((x + 0.03, y * 0.21, 0.052)) + d * 0.105 * size
                b(tuple(q), (0.056 * size, 0.034 * size, 0.046), (0, 0, math.degrees(a)), 2)
                q = q + d * 0.036 * size + Vector((0, 0, 0.018))
                point([q, q + d * 0.050 + Vector((0, 0, 0.004)), q + d * 0.085 - Vector((0, 0, 0.045))], [0.019, 0.014, 0.002])
        for x, z, k in ((0.32, 0.50, 1.0), (-0.92, 0.32, 0.9)):              # fire at its elbows and hocks
            s([(x + 0.04, y * 0.215, z), (x - 0.12 * k, y * 0.23, z + 0.05), (x - 0.27 * k, y * 0.235, z + 0.16)], [0.050, 0.038, 0.003], 0.5, 14, 8)

    # the neck and the head, low, its mouth wide open
    trunk, claws = len(o), len(sharp)
    s([(0.62, 0, 1.02), (0.86, 0, 1.10), (1.04, 0, 1.13)], [0.24, 0.20, 0.17], 0.95, 24, 18)
    b((1.12, 0, 1.17), (0.175, 0.185, 0.145))                                # skull
    b((1.19, 0, 1.225), (0.13, 0.115, 0.075), (0, 14, 0))
    s([(1.18, 0, 1.17), (1.31, 0, 1.155), (1.42, 0, 1.135)], [0.112, 0.098, 0.084], 1.28)               # upper jaw
    s([(1.20, 0, 1.25), (1.32, 0, 1.225), (1.43, 0, 1.180)], [0.050, 0.045, 0.036], 1.2)                 # bridge of the nose
    b((1.462, 0, 1.172), (0.030, 0.044, 0.026))                              # nose
    s([(1.08, 0, 1.03), (1.20, 0, 0.955), (1.31, 0, 0.895), (1.375, 0, 0.885)], [0.092, 0.070, 0.056, 0.040], 1.25)     # lower jaw
    s([(1.10, 0, 1.05), (1.22, 0, 1.000), (1.32, 0, 0.945), (1.375, 0, 0.955)], [0.042, 0.042, 0.036, 0.014], 1.6)      # tongue
    for y in (-1, 1):
        b((1.375, y * 0.050, 1.112), (0.078, 0.062, 0.056))                  # whisker pads
        b((1.13, y * 0.135, 1.10), (0.100, 0.075, 0.105))                    # cheek
        s([(1.20, y * 0.050, 1.292), (1.265, y * 0.085, 1.285), (1.225, y * 0.140, 1.262)], [0.026, 0.038, 0.012], 0.8, 14)     # brow, frowning
        b((1.268, y * 0.092, 1.240), (0.026, 0.026, 0.021), (0, 0, 0), 2)    # eye
        s([(1.05, y * 0.125, 1.25), (1.035, y * 0.160, 1.315), (1.02, y * 0.172, 1.352)], [0.050, 0.055, 0.022], 0.45, 14)       # ear
        point([(1.415, y * 0.048, 1.095), (1.425, y * 0.050, 1.02), (1.405, y * 0.048, 0.955)], [0.021, 0.016, 0.002])           # fangs
        point([(1.345, y * 0.040, 0.925), (1.362, y * 0.043, 0.985), (1.350, y * 0.043, 1.030)], [0.017, 0.012, 0.002])
        for i in range(3):
            point([(1.34 - 0.055 * i, y * 0.066, 1.09), (1.34 - 0.055 * i, y * 0.068, 1.045)], [0.013, 0.002])
        for i in range(6):                                                   # the ruff: tongues of fire swept back from its cheeks
            t = i / 5
            z = 1.31 - 0.36 * t
            wide = 0.120 + 0.050 * math.sin(math.pi * t)
            out = 0.10 + 0.05 * (i % 2)
            s([(1.10, y * wide, z), (0.99, y * (wide + 0.6 * out), z - 0.01), (0.86, y * (wide + out), z + 0.01), (0.72 - 0.05 * (i % 3), y * (wide + 1.05 * out), z + 0.09)],
              [0.040, 0.040, 0.026, 0.002], 0.55, 18, 8)
    s([(1.27, 0, 0.88), (1.22, 0, 0.80), (1.12, 0, 0.74)], [0.040, 0.030, 0.003], 0.6, 12, 8)            # beard

    # a head larger than life
    grown = Matrix.Translation((1.0, 0, 1.12)) @ Matrix.Scale(1.24, 4) @ Matrix.Translation((-1.0, 0, -1.12))
    for ob in o[trunk + 1:]:
        move(ob, grown)
    sharp[claws:] = [(grown @ at, near * 1.24) for at, near in sharp[claws:]]

    for i in range(15):                                                      # fire along its back
        t = i / 14
        x = 0.92 - 1.80 * t
        z = 1.20 - 0.12 * min(1, t * 2.2) + 0.03 * math.sin(math.pi * t)
        high = 0.10 + 0.13 * math.sin(math.pi * min(1, 0.25 + t)) + 0.05 * (i % 2)
        s([(x + 0.05, 0, z - 0.07), (x - 0.05, 0, z + high * 0.5), (x - 0.19, 0, z + high)], [0.070, 0.048, 0.003], 0.42, 10, 8)
    s([(-0.94, 0, 0.98), (-1.16, 0, 0.93), (-1.42, 0, 0.80), (-1.72, 0, 0.78), (-1.98, 0, 0.92)], [0.085, 0.066, 0.058, 0.056, 0.052], 1, 44)       # tail
    for i in range(6):
        a = 2 * math.pi * i / 6
        d = Vector((0, math.cos(a), math.sin(a)))
        e = Vector((-1.92, 0, 0.88))
        s([e, e + Vector((-0.14, 0, 0.08)) + d * 0.075, e + Vector((-0.30, 0, 0.20)) + d * 0.065, e + Vector((-0.38 - 0.07 * (i % 3), 0, 0.32)) + d * 0.03],
          [0.036, 0.040, 0.024, 0.003], 0.6, 14, 8)

    def skin(p):
        if any((p - at).length < near for at, near in sharp):
            return 2.5, 0.5
        leg = max(0, min(1, (0.66 - p.z) / 0.16)) if p.x > -1.1 else 0
        middle = 0.92 + 0.16 * max(0, min(1, (p.x - 0.4) / 0.7))
        high = math.atan2(p.z - middle, abs(p.y) + 1e-4) / math.pi + 0.5
        inner = max(0, min(1, (abs(p.y) - 0.12) / 0.18))
        along = (p.x + 2.45) / 4.0
        return high * (1 - leg) + (0.25 + 0.55 * inner) * leg, along * (1 - leg) + (0.30 + 0.45 * p.z + (0.25 if p.x > 0 else 0)) * leg
    return fuse("tiger", o, 0.0135, 1), skin

# ============================================================================= PAW
@spirit(2600, far=900)
def paw():
    """The fore paw of a tiger much greater than TIGER, its sole on the origin and its claws towards +X, 1 wide; its arm goes up and
    ends in fire. u and v as for the tiger: its hide is the same."""
    o, sharp = [], []
    b = lambda c, s, r=(0, 0, 0), d=3: o.append(ball("pw", c, s, r, d))
    s = lambda p, r, f=1.0, n=26, sides=14: o.append(sweep("pw", p, r, sides, n, f))
    b((0.00, 0, 0.23), (0.40, 0.44, 0.23), (0, 6, 0))
    b((-0.14, 0, 0.32), (0.28, 0.33, 0.24))
    b((0.00, 0, 0.05), (0.20, 0.22, 0.07))                                   # the great pad
    for c in range(4):
        a = math.radians(-42 + 28 * c)
        d = Vector((math.cos(a), math.sin(a), 0))
        root = Vector((0.06, 0, 0.22)) + d * 0.28
        far = 0.26 if c in (1, 2) else 0.21
        b(tuple(root), (0.21, 0.135, 0.175), (0, 0, math.degrees(a)))        # knuckle, then the end of the toe
        tip = root + d * far + Vector((0, 0, -0.03))
        b(tuple(tip), (0.175, 0.135, 0.155), (0, 0, math.degrees(a)))
        b(tuple(tip + Vector((0, 0, -0.13))), (0.10, 0.075, 0.055))
        q = tip + d * 0.10 + Vector((0, 0, 0.055))
        o.append(sweep("pc", [q, q + d * 0.13 + Vector((0, 0, 0.035)), q + d * 0.25 - Vector((0, 0, 0.04)), q + d * 0.31 - Vector((0, 0, 0.20))], [0.056, 0.050, 0.034, 0.003], 9, 14, 0.72))
        sharp += [(q + d * 0.13, 0.13), (q + d * 0.26 - Vector((0, 0, 0.08)), 0.16)]
    q = Vector((-0.20, 0.30, 0.42))                                          # the claw of the wrist
    b(tuple(q), (0.10, 0.08, 0.10))
    o.append(sweep("pc", [q + Vector((0.03, 0.05, 0)), q + Vector((0.12, 0.10, 0)), q + Vector((0.18, 0.11, -0.12))], [0.036, 0.028, 0.002], 8, 9))
    sharp.append((q + Vector((0.14, 0.11, -0.04)), 0.11))
    s([(-0.12, 0, 0.30), (-0.28, 0, 0.60), (-0.46, 0, 0.92), (-0.62, 0, 1.24)], [0.32, 0.235, 0.215, 0.20], 0.94, 50, 22)
    for row in range(4):                                                     # the arm comes apart in tongues of fire
        for i in range(9):
            a = 2 * math.pi * (i + 0.5 * (row % 2)) / 9
            d = Vector((0.75 * math.cos(a), math.sin(a), 0.5 * math.cos(a)))
            t = row / 3
            r = Vector((-0.30 - 0.28 * t, 0, 0.62 + 0.56 * t)) + d * 0.15
            high = 0.42 + 0.30 * t + 0.22 * ((i * 5 + row * 3) % 4) / 3
            up = Vector((-0.46, 0, 0.89)) * high
            s([r, r + d * 0.09 + up * 0.35, r + d * 0.05 + up * 0.75, r + d * 0.10 + up], [0.095, 0.080, 0.042, 0.003], 0.6, 14, 8)

    def skin(p):
        if any((p - at).length < near for at, near in sharp):
            return 2.5, 0.5
        up = max(0, min(1, (p.z - 0.35) / 0.4))
        round_ = 0.62 + 0.30 * max(0, min(1, (0.30 - p.x) / 0.7))
        return max(0.05, min(1, p.z / 0.34)) * 0.62 * (1 - up) + round_ * up, 0.28 + 0.20 * p.z + 0.10 * p.x * (1 - up)
    return fuse("paw", o, 0.018, 1), skin




# ============================================================================= HAND
# each finger: where it starts, across and up, the way it goes in degrees towards the thumb, its length and its thickness
CLOSED = ((0.31, 0.02, 4, 0.72, 0.100), (0.105, 0.02, 1, 0.83, 0.106), (-0.105, 0.02, -2, 0.77, 0.102), (-0.30, 0.02, -7, 0.58, 0.088))
# the same knuckles, the fingers apart. The game strikes the same places: see PrintShape.FINGERS
OPEN = ((0.335, 0.00, 23, 0.74, 0.106), (0.115, 0.04, 7, 0.86, 0.112), (-0.115, 0.03, -8, 0.80, 0.108), (-0.325, -0.05, -25, 0.63, 0.095))


def open_hand(name, fingers, thumb, broad=1.0):
    """The open right hand of a statue, flat: its palm looks towards +X, its fingers go up, 2 high around the origin, with the beads of
    a monk at the wrist. u goes across it and v along it, as if the palm were a page: the game engraves a wheel there."""
    o = []
    b = lambda c, s, r=(0, 0, 0), d=3: o.append(ball("ph", c, s, r, d))
    s = lambda p, r, f=1.0, n=26, sides=14: o.append(sweep("ph", p, r, sides, n, f))
    b((0.00, 0.00, -0.30), (0.13, 0.40, 0.38))
    b((0.00, -0.12, -0.16), (0.125, 0.28 * broad, 0.26))
    b((0.00, 0.14, -0.14), (0.125, 0.28 * broad, 0.26))
    if broad > 1:                                                            # skin between the fingers that part
        for y, z in ((0.22, -0.02), (0.0, 0.02), (-0.22, -0.04)):
            b((0.00, y, z), (0.085, 0.12, 0.13))
        b((0.02, 0.36, -0.36), (0.075, 0.16, 0.18), (-40, 0, 0))
    b((0.03, 0.22, -0.48), (0.13, 0.20, 0.27), (-28, 0, 0))                  # the mound of the thumb, and the one of the edge
    b((0.03, 0.32, -0.42), (0.115, 0.17, 0.20), (-40, 0, 0))
    b((0.02, -0.24, -0.42), (0.12, 0.17, 0.32))
    b((0.01, -0.14, -0.62), (0.13, 0.17, 0.24))
    b((0.01, 0.13, -0.64), (0.13, 0.17, 0.22))
    for y, z, degrees, high, r in fingers:
        way = Vector((0, math.sin(math.radians(degrees)), math.cos(math.radians(degrees))))
        at = lambda k, ahead=0.0: Vector((0.01 + ahead, y, z)) + way * (high * k)
        turn = (-degrees, 0, 0)
        s([tuple(at(-0.25)), tuple(at(0.0)), tuple(at(0.45)), tuple(at(0.78)), tuple(at(1.0))], [r * 1.05, r * 1.10, r, r * 0.93, r * 0.80], 1.0, 30)
        b(tuple(at(1.0)), (r * 0.80, r * 0.80, r * 0.95), turn)
        b(tuple(at(-0.04, 0.015)), (0.095, r * 1.15, 0.15), turn)            # the pads
        for k in (0.24, 0.62):
            b(tuple(at(k, 0.012)), (r * 0.94, r * 0.98, high * 0.18), turn)
        for k in (0.43, 0.78):                                               # the joints, behind
            b(tuple(at(k, -0.015)), (r * 0.92, r * 1.03, 0.10), turn)
    s(thumb, [0.05, 0.135, 0.112, 0.102, 0.080], 1.0, 30)
    tip = Vector(thumb[-1])
    b(tuple(tip), (0.078, 0.080, 0.090))
    b((0.00, 0, -0.62), (0.14, 0.29, 0.20))
    for y in (-0.10, 0, 0.10):                                               # the wrist, wider than thick
        s([(0.00, y * 1.2, -0.45), (0.00, y, -0.72), (0.00, y * 1.15, -1.00)], [0.10, 0.145, 0.150], 1.0, 22)
    for i in range(14):
        a = 2 * math.pi * i / 14
        b((0.175 * math.cos(a), 0.275 * math.sin(a), -0.83 + 0.03 * math.cos(a)), (0.062, 0.062, 0.062), d=2)
    return fuse(name, o, 0.014, 9), lambda p: (max(0, min(1, 0.5 + p.y / 2)), max(0, min(1, 0.5 + p.z / 2)))


@spirit(3600, far=900)
def hand():
    return open_hand("hand", CLOSED, [(-0.02, 0.14, -0.56), (0.03, 0.42, -0.36), (0.03, 0.59, -0.16), (0.03, 0.67, 0.02), (0.03, 0.69, 0.10)])


@spirit(3600, far=900)
def hand_open():
    """The same with its fingers apart: one stands between them when it comes down."""
    return open_hand("hand_open", OPEN, [(-0.02, 0.12, -0.54), (0.03, 0.38, -0.42), (0.04, 0.56, -0.27), (0.04, 0.72, -0.13), (0.04, 0.83, -0.05)], 1.12)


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


# ============================================================================= PLUM TREE
def _plum():
    """The skeleton of an old plum tree, about 8 high: [(points, radii)], and the places where it blooms."""
    limbs, blooms = [], []
    trunk = [(0, 0, -0.3), (0.10, 0.05, 0.7), (0.62, 0.10, 1.7), (0.50, -0.25, 2.7), (-0.15, -0.35, 3.5), (-0.35, 0.05, 4.4), (0.05, 0.30, 5.2)]
    limbs.append((trunk, [0.62, 0.50, 0.44, 0.40, 0.34, 0.27, 0.18]))

    def branch(at, way, length, thick, level):
        # it goes out crooked, then rises
        points, p, d = [at], Vector(at), Vector(way).normalized()
        for i in range(5):
            d = (d + Vector((random.uniform(-1, 1), random.uniform(-1, 1), random.uniform(-0.45, 0.75))) * 0.42).normalized()
            p = p + d * length / 5
            points.append(tuple(p))
            if level < 2 or i > 2:
                blooms.append(tuple(p))
        limbs.append((points, [thick, thick * 0.86, thick * 0.70, thick * 0.55, thick * 0.38, thick * 0.16]))
        if level:
            for i in (2, 3, 5):
                a = random.uniform(0, 2 * math.pi)
                branch(points[i], d * 0.8 + Vector((math.cos(a), math.sin(a), random.uniform(-0.1, 0.6))) * 0.9, length * 0.55, thick * 0.50, level - 1)
    for i, (at, a, long) in enumerate(((2, 0.2, 2.3), (3, 3.6, 2.8), (4, 1.9, 2.7), (4, 5.0, 2.4), (5, 3.0, 2.4), (5, 0.7, 2.6), (6, 4.2, 1.9), (6, 1.6, 1.8))):
        branch(trunk[at], (math.cos(a), math.sin(a), 0.30 + 0.12 * (i % 3)), long, 0.21, 2 if i % 2 else 1)
    return limbs, blooms


@spirit(1700, far=650)
def plum():
    """Its wood: a twisted trunk and crooked branches, its foot at the origin."""
    limbs, _ = _plum()
    pieces = [sweep("limb", p, r, 7, 14 if r[0] < 0.4 else 40) for p, r in limbs]
    for i in range(6):                                                       # roots that hold the ground, and climb round the trunk
        a = 2 * math.pi * i / 6
        at = lambda far, turn_, z, lean=0: (lean + far * math.cos(a + turn_), far * math.sin(a + turn_), z)
        pieces.append(sweep("root", [at(1.7, -0.4, -0.2), at(1.05, -0.2, 0.06), at(0.52, 0.1, 0.42, 0.05), at(0.26, 0.5, 1.1, 0.30), at(0.10, 0.8, 1.7, 0.60)], [0.05, 0.14, 0.24, 0.26, 0.20], 7, 24))
    return fuse("plum", pieces, 0.055, 1), lambda p: (abs(math.atan2(p.y, p.x)) / math.pi, min(1, max(0, p.z / 8)))


def _blooms(name, share, size):
    """Flowers of five petals round the branches. u, v: on each petal, from its root."""
    _, places = _plum()
    bm = bmesh.new()
    layer = bm.loops.layers.uv.new()
    for place in places:
        for i in range(3):
            d = Vector((random.gauss(0, 1), random.gauss(0, 1), random.gauss(0.2, 1))).normalized()
            wide, turn_ = size * random.uniform(0.75, 1.15), random.uniform(0, 6.28)
            if random.random() > share:
                continue
            middle = Vector(place) + d * random.uniform(0.08, 0.42)
            x = d.cross(Vector((0.3, 0.2, 1))).normalized()
            y = d.cross(x)
            for k in range(5):
                a = turn_ + 2 * math.pi * k / 5
                out, side = x * math.cos(a) + y * math.sin(a), y * math.cos(a) - x * math.sin(a)
                rows = [[bm.verts.new(middle + out * wide * far + side * wide * half * u + d * wide * up) for u in (-1, 1)] for far, half, up in ((0.04, 0.10, 0), (0.62, 0.40, 0.10), (1.0, 0.24, 0.26))]
                for j in range(2):
                    f = bm.faces.new((rows[j][0], rows[j][1], rows[j + 1][1], rows[j + 1][0]))
                    for loop, uv in zip(f.loops, ((0, j / 2), (1, j / 2), (1, j / 2 + 0.5), (0, j / 2 + 0.5))):
                        loop[layer].uv = uv
    return mesh(name, bm), None


@spirit(0)
def blossoms():
    return _blooms("blossoms", 0.30, 0.50)


@spirit(0)
def blossoms_far():
    """Fewer, but larger."""
    return _blooms("blossoms_far", 0.17, 0.66)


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
