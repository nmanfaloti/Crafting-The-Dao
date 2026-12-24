"""Sculpted beasts shared by the cauldrons: dragon handles, lion masks, beast legs, phoenixes, flames.
Run after ctd3d.py. Everything is built facing +X, around the origin, and moved in place by the caller."""


def curl(name, x, y, z, r, turns=1.3, thick=0.02, flip=1, start=0.0, lift=0.0):
    """A spiral lock lying in a vertical plane facing Y."""
    pts = []
    for i in range(12):
        t = i / 11
        a = start + flip * turns * 2 * math.pi * t
        rad = r * (1 - 0.85 * t)
        pts.append((x + math.cos(a) * rad, y + lift * t, z + math.sin(a) * rad))
    return sweep(name, pts, [thick, thick * 0.9, thick * 0.55], sides=10, samples=36)


def dragon_head(k=1.0):
    """Parts of a roaring dragon head, neck at the origin, snout towards +X and up. k: size."""
    o = []
    b = lambda c, s, r=(0, 0, 0): o.append(ball("dh", tuple(k * v for v in c), tuple(k * v for v in s), r, 3))
    s = lambda p, r, f=1.0, n=28: o.append(sweep("dh", [tuple(k * v for v in q) for q in p], [k * v for v in r], 10, n, f))
    b((0.02, 0, 0.06), (0.085, 0.066, 0.075))                                # skull
    s([(0.04, 0, 0.085), (0.11, 0, 0.115), (0.17, 0, 0.135), (0.215, 0, 0.165)], [0.055, 0.044, 0.036, 0.022], 1.15)   # upper jaw
    b((0.208, 0, 0.178), (0.028, 0.034, 0.024))                              # nose
    s([(0.02, 0, 0.02), (0.09, 0, 0.022), (0.15, 0, 0.035), (0.185, 0, 0.075)], [0.042, 0.030, 0.022, 0.010], 1.2)     # lower jaw
    s([(0.06, 0, 0.05), (0.12, 0, 0.062), (0.16, 0, 0.085)], [0.016, 0.014, 0.006], 1.5)                               # tongue
    for y in (-1, 1):
        b((0.072, y * 0.045, 0.118), (0.030, 0.016, 0.014), (0, -25, 0))     # brow
        b((0.075, y * 0.050, 0.098), (0.014, 0.010, 0.013))                  # eye
        b((0.19, y * 0.024, 0.186), (0.012, 0.010, 0.010))                   # nostrils
        s([(0.10, y * 0.036, 0.085), (0.12, y * 0.036, 0.06)], [0.009, 0.001], 1, 8)                                   # fangs
        s([(0.185, y * 0.022, 0.135), (0.190, y * 0.022, 0.10)], [0.009, 0.001], 1, 8)
        s([(0.155, y * 0.020, 0.045), (0.158, y * 0.022, 0.08)], [0.007, 0.001], 1, 8)
        s([(0.03, y * 0.04, 0.12), (-0.03, y * 0.055, 0.20), (-0.11, y * 0.06, 0.225), (-0.17, y * 0.05, 0.275)],
          [0.020, 0.017, 0.012, 0.002])                                      # horns
        s([(0.0, y * 0.06, 0.08), (-0.04, y * 0.10, 0.12), (-0.10, y * 0.11, 0.13)], [0.018, 0.015, 0.002], 0.6)       # ears
        s([(0.20, y * 0.03, 0.16), (0.25, y * 0.05, 0.17), (0.27, y * 0.06, 0.22), (0.24, y * 0.06, 0.25)],
          [0.008, 0.007, 0.005, 0.001])                                      # whiskers
        for i in range(6):                                                   # mane, swept back
            t = i / 5
            z0 = 0.12 - 0.17 * t
            s([(-0.02 - 0.01 * i, y * (0.030 + 0.030 * math.sin(math.pi * t)), z0),
               (-0.09, y * 0.055, z0 + 0.02 - 0.02 * i), (-0.14 - 0.01 * (i % 2), y * 0.05, z0 - 0.035),
               (-0.17 - 0.015 * (i % 3), y * 0.035, z0 + 0.0)], [0.026, 0.024, 0.016, 0.002], 0.75)
    for i in range(4):
        z0 = 0.13 - 0.05 * i
        s([(-0.02, 0, z0), (-0.09, 0, z0 + 0.03), (-0.15, 0, z0 + 0.0), (-0.20, 0, z0 + 0.045)], [0.026, 0.024, 0.016, 0.002])
    s([(0.10, 0, 0.01), (0.10, 0, -0.04), (0.14, 0, -0.07)], [0.018, 0.012, 0.001])                                    # beard
    return o


def dragon_handle(name, points, radii, neck, voxel=0.011, head=1.0, head_tilt=25):
    """A dragon as a handle: its body follows points (from head to tail); neck is where an arm joins the pot."""
    top = Vector(points[0])
    pieces = [sweep("dg", points, radii, 20, 90)]
    m = Matrix.Translation(top) @ Matrix.Rotation(math.radians(-head_tilt), 4, "Y")
    pieces += [move(p, m) for p in dragon_head(head)]
    path = [Vector(p) for p in catmull(points, 60)]
    width = [float(r[0]) for r in catmull([(r,) for r in radii], 60)]
    for i in range(6, 56, 5):                                                # back fins, on the outside
        t = (path[i + 1] - path[i - 1]).normalized()
        out = Vector((t.z, 0, -t.x))
        if out.x < 0:
            out = -out
        p, r = path[i], width[i]
        pieces.append(sweep("fin", [p + out * r * 0.6, p + out * r * 1.25 - t * 0.02, p + out * r * 1.55 - t * 0.06],
                            [r * 0.36, r * 0.24, 0.001], 8, 10, 0.55))
    for i, side in ((20, 1), (20, -1), (40, 1), (40, -1)):                   # shoulders and haunches, with a curl
        p, r = path[i], width[i]
        pieces.append(ball("ms", (p.x, side * r * 0.55, p.z), (r * 1.0, r * 0.75, r * 1.25), detail=3))
        pieces.append(curl("cu", p.x, side * r * 1.18, p.z, r * 0.62, 1.4, r * 0.17, side, 1.0))
    a, b = Vector(neck), path[20]
    for side in (-1, 1):                                                     # forelegs reaching for the neck
        pieces.append(sweep("arm", [b + Vector((0, side * 0.03, 0)), b.lerp(a, 0.35) + Vector((0, side * 0.05, -0.06)),
                                    b.lerp(a, 0.75) + Vector((0, side * 0.045, -0.02)), a + Vector((-0.03, side * 0.04, 0))],
                            [0.055, 0.036, 0.028, 0.036], 12, 30))
        for c in (-1, 0, 1):
            q = a + Vector((0.03, side * 0.045 + c * 0.018, 0.0))
            pieces.append(sweep("claw", [q, q + Vector((-0.045, c * 0.008, 0.03)), q + Vector((-0.075, c * 0.01, -0.01))],
                                [0.013, 0.012, 0.004], 8, 12))
    return fuse(name, pieces, voxel, 3)


def lion_mask(name, k=1.0, ring_too=True, voxel=0.009):
    """A guardian lion face looking towards +X, about 0.36 k tall, to be set against a wall."""
    o = []
    b = lambda c, s, r=(0, 0, 0): o.append(ball("lm", tuple(k * v for v in c), tuple(k * v for v in s), r, 3))
    s = lambda p, r, f=1.0: o.append(sweep("lm", [tuple(k * v for v in q) for q in p], [k * v for v in r], 10, 24, f))
    b((0.0, 0, 0.02), (0.085, 0.115, 0.125))
    b((0.075, 0, -0.025), (0.060, 0.062, 0.042))                              # muzzle
    b((0.118, 0, 0.004), (0.022, 0.034, 0.020))                               # nose
    s([(0.05, 0, 0.09), (0.09, 0, 0.055), (0.115, 0, 0.015)], [0.020, 0.018, 0.018], 1.2)
    for y in (-1, 1):
        b((0.098, y * 0.030, -0.030), (0.036, 0.034, 0.028))                  # cheeks of the muzzle
        b((0.075, y * 0.050, 0.058), (0.022, 0.022, 0.020))                   # eyes
        s([(0.095, y * 0.012, 0.062), (0.100, y * 0.050, 0.092), (0.065, y * 0.095, 0.105)], [0.016, 0.022, 0.006])     # brows
        s([(0.02, y * 0.085, 0.09), (0.03, y * 0.12, 0.135), (0.01, y * 0.115, 0.175)], [0.024, 0.026, 0.004], 0.7)    # ears
        s([(0.085, y * 0.045, -0.055), (0.095, y * 0.047, -0.095)], [0.012, 0.002])                                     # fangs
        for i in range(5):                                                    # curled mane
            a = math.radians(70 - 38 * i)
            c = (0.012, y * math.cos(a) * 0.125, 0.02 + math.sin(a) * 0.135)
            pts = []
            for j in range(9):
                t = j / 8
                q = a * y if y > 0 else math.pi - a
                w = q + y * 2.4 * math.pi * t
                r = 0.042 * (1 - 0.8 * t)
                pts.append((c[0] + 0.018 * t, c[1] + math.cos(w) * r, c[2] + math.sin(w) * r))
            s(pts, [0.017, 0.016, 0.012])
    s([(0.055, 0, -0.07), (0.075, 0, -0.105), (0.05, 0, -0.14)], [0.030, 0.026, 0.004], 1.5)                           # chin
    if ring_too:
        o.append(ring("lr", (0.112 * k, 0, -0.115 * k), 0.066 * k, 0.012 * k, (1, 0, 0.12)))
    return fuse(name, o, voxel, 2)


def beast_leg(name, hip, foot, thick=0.13, mask=False, voxel=0.013):
    """A clawed leg going from hip to foot (points in the XZ plane, foot on the ground)."""
    h, f = Vector(hip), Vector(foot)
    knee = h.lerp(f, 0.32) + Vector((thick * 0.75, 0, 0))
    ankle = h.lerp(f, 0.74) + Vector((-thick * 0.35, 0, 0))
    heel = f + Vector((0, 0, thick * 0.55))
    o = [sweep("lg", [h, knee, ankle, heel], [thick * 1.15, thick * 1.05, thick * 0.55, thick * 0.62], 20, 60)]
    o.append(ball("th", tuple(knee + Vector((0.0, 0, thick * 0.25))), (thick * 1.0, thick * 1.12, thick * 1.35), detail=4))
    for c in (-1.5, -0.5, 0.5, 1.5):
        a = c * 0.36
        d = Vector((math.cos(a), math.sin(a), 0))
        p = f + d * thick * 0.25 + Vector((0, 0, thick * 0.40))
        q = f + d * thick * 1.05 + Vector((0, 0, thick * 0.30))
        o.append(sweep("toe", [p, p.lerp(q, 0.55) + Vector((0, 0, thick * 0.12)), q], [thick * 0.36, thick * 0.31, thick * 0.24], 12, 20))
        o.append(sweep("claw", [q + Vector((0, 0, thick * 0.06)), q + d * thick * 0.28, q + d * thick * 0.42 - Vector((0, 0, thick * 0.24))],
                       [thick * 0.15, thick * 0.12, 0.002], 10, 14))
    for side in (-1, 1):
        o.append(curl("cu", knee.x + thick * 0.15, side * thick * 1.10, knee.z + thick * 0.15, thick * 0.62, 1.5, thick * 0.15, side, 2.2))
        o.append(sweep("tuft", [ankle + Vector((-thick * 0.2, side * thick * 0.2, thick * 0.5)),
                                ankle + Vector((-thick * 0.75, side * thick * 0.3, thick * 0.3)),
                                ankle + Vector((-thick * 0.95, side * thick * 0.25, thick * 0.85))], [thick * 0.26, thick * 0.2, 0.002], 10, 18))
    if mask:
        m = lion_mask("lm", thick * 6.2, False, voxel * 0.8)
        o.append(move(m, Matrix.Translation(knee + Vector((thick * 0.75, 0, thick * 0.45)))))
    leg = fuse(name, o, voxel, 3)
    for v in leg.data.vertices:
        v.co.z = max(v.co.z, 0.0)
    return leg


def flame_crest(name, height, spread, tongues=9, voxel=0.01):
    """A crown of curling flames around a pearl."""
    o = [ball("pearl", (0, 0, height * 0.42), height * 0.2, detail=4)]
    for i in range(tongues):
        a = 2 * math.pi * i / tongues
        d = Vector((math.cos(a), math.sin(a), 0))
        side = Vector((-d.y, d.x, 0))
        tall = height * (1.0 if i % 2 == 0 else 0.68)
        o.append(sweep("fl", [d * spread * 0.45, d * spread + Vector((0, 0, tall * 0.28)),
                              d * spread * 0.62 + side * spread * 0.25 + Vector((0, 0, tall * 0.65)),
                              d * spread * 0.80 - side * spread * 0.15 + Vector((0, 0, tall))],
                       [spread * 0.28, spread * 0.30, spread * 0.17, 0.001], 12, 30, 0.6))
    return fuse(name, o, voxel, 2)


def phoenix(name, k=1.0, voxel=0.01):
    """A crescent phoenix: breast at the origin, looking towards +X, its tail curling up behind."""
    o = []
    s = lambda p, r, f=1.0, n=40: o.append(sweep("ph", [tuple(k * v for v in q) for q in p], [k * v for v in r], 14, n, f))
    s([(-0.02, 0, 0.0), (0.12, 0, 0.0), (0.24, 0, 0.07), (0.27, 0, 0.19), (0.215, 0, 0.29)], [0.035, 0.075, 0.075, 0.045, 0.036])
    o.append(ball("ph", (0.225 * k, 0, 0.315 * k), (0.048 * k, 0.038 * k, 0.042 * k), detail=3))
    s([(0.25, 0, 0.32), (0.30, 0, 0.325), (0.325, 0, 0.295)], [0.020, 0.014, 0.001], 1, 12)       # beak
    for i in range(3):
        s([(0.20, 0, 0.34), (0.16 - 0.03 * i, 0, 0.40 - 0.02 * i), (0.10 - 0.03 * i, 0, 0.42 - 0.05 * i)], [0.013, 0.012, 0.002], 0.6, 16)
    for y in (-1, 1):
        for i in range(4):                                                                         # wing feathers
            t = i / 3
            s([(0.17, y * 0.055, 0.06 + 0.02 * i), (0.08 - 0.02 * i, y * (0.10 + 0.01 * i), 0.10 + 0.04 * i),
               (-0.02 - 0.02 * i, y * 0.09, 0.13 + 0.07 * i), (-0.05, y * 0.07, 0.19 + 0.08 * i)], [0.032, 0.036, 0.024, 0.002], 0.55, 30)
        s([(0.0, y * 0.02, 0.0), (-0.10, y * 0.05, 0.04), (-0.13, y * 0.05, 0.15), (-0.07, y * 0.04, 0.21)], [0.034, 0.030, 0.022, 0.002], 0.6)
        o.append(ball("ph", (0.248 * k, y * 0.034 * k, 0.322 * k), 0.009 * k, detail=2))
    return fuse(name, o, voxel, 2)
