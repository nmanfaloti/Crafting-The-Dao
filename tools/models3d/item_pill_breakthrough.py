"""Pill of Breakthrough: silver streams holding a ball of glass (the glass and its fire are effects), an ember inside."""

BREAKTHROUGH_R = 0.213


def breakthrough_stream(name, points, radii, samples, sides, flat=0.62, lift=0.0):
    """A ribbon lying on the ball: its section is wide along the ball and thin across."""
    path = [Vector(p) for p in catmull(points, samples)]
    width = [max(0.0012, float(r[0])) for r in catmull([(r,) for r in radii], samples)]
    path = [p.normalized() * (BREAKTHROUGH_R + lift * r) for p, r in zip(path, width)]
    bm = bmesh.new()
    rows = []
    for i, p in enumerate(path):
        tan = (path[min(i + 1, samples - 1)] - path[max(i - 1, 0)]).normalized()
        out = p.normalized()
        side = tan.cross(out).normalized()
        rows.append([bm.verts.new(p + width[i] * (math.cos(a) * side + flat * math.sin(a) * out))
                     for a in (2 * math.pi * (k / sides + 0.25) for k in range(sides))])
    for a, b in zip(rows, rows[1:]):
        for k in range(sides):
            bm.faces.new((a[k], a[(k + 1) % sides], b[(k + 1) % sides], b[k]))
    bm.faces.new(rows[0])
    bm.faces.new(rows[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    return mesh(name, bm)


def breakthrough_on(turn, lat):
    a, b = math.radians(turn), math.radians(lat)
    return Vector((math.cos(b) * math.cos(a), math.cos(b) * math.sin(a), math.sin(b)))


def breakthrough_curl(turn, lat, size, start, turns, n=9):
    """A scroll on the ball, from its outside to its eye. Angles in degrees; start is the direction of its first point."""
    c = breakthrough_on(turn, lat)
    east = Vector((0, 0, 1)).cross(c).normalized()
    north = c.cross(east)
    out = []
    for i in range(n):
        t = i / (n - 1)
        a = math.radians(start + 360 * turns * t)
        r = math.tan(math.radians(size)) * (1 - 0.80 * t)
        out.append((c + (east * math.cos(a) + north * math.sin(a)) * r).normalized())
    return out


def breakthrough():
    clear()
    scene()
    m = Mat("breakthrough_silver")
    tone = m.ramp(m.noise(11, 3, 0.8), [(0.32, "#8A9BB4"), (0.52, "#C9D5E4"), (0.72, "#F6FAFF")])
    tone = m.mix(m.range(m.crevice(0.03, 1.5), 0.8, 0.2, 0, 0.9), tone, "#1A2440")
    m.set("Base Color", tone)
    m.set("Metallic", 0.95)
    m.set("Roughness", 0.17)
    vein = Mat("breakthrough_vein")                              # the qi running along each stream
    vein.set("Base Color", "#BFE0FF")
    vein.glow(vein.ramp(vein.noise(17, 2), [(0.35, (0.10, 0.28, 0.75)), (0.62, (0.62, 0.86, 1.0))]), 1.0)

    parts = []
    great = [breakthrough_on(-22, -66), breakthrough_on(4, -47), breakthrough_on(25, -21), breakthrough_on(42, 6)] \
        + breakthrough_curl(71, 27, 13, 180, -1.3, 10)
    small = [breakthrough_on(17, -32), breakthrough_on(38, -35)] + breakthrough_curl(56, -24, 7.5, -90, 1.05, 7)
    arms = [("great", great, [0.0105, 0.0125, 0.0130, 0.0125, 0.0115, 0.0105, 0.010, 0.0095, 0.009, 0.0085, 0.008, 0.0075, 0.0075, 0.009], 27, 170),
            ("small", small, [0.005, 0.0090, 0.0090, 0.0085, 0.008, 0.0075, 0.007, 0.0065, 0.008], 13, 90)]
    nothing = mesh("breakthrough_none", bmesh.new())             # the vein is only baked
    for name, points, radii, light, fine in arms:
        arm = Part(breakthrough_stream(f"breakthrough_{name}", points, radii, fine, 20), m.mat,
                   breakthrough_stream(f"breakthrough_{name}_low", points, [r * 1.2 for r in radii], light, 3))
        line = Part(breakthrough_stream(f"breakthrough_vein_{name}", points, [r * 0.30 for r in radii], fine, 8, 1.0, 1.75),
                    vein.mat, copy(nothing, f"breakthrough_none_{name}"))
        for part, what in ((arm, name), (line, "vein_" + name)):
            parts += [part] + [part.at(turned(72 * i), f"breakthrough_{what}{i}") for i in (1, 2, 3, 4)]
    z = -BREAKTHROUGH_R * math.sin(math.radians(66))
    r = BREAKTHROUGH_R * math.cos(math.radians(66))
    parts.append(Part(ring("breakthrough_foot", (0, 0, z), r, 0.0115, segments=120, sides=20), m.mat,
                      ring("breakthrough_foot_low", (0, 0, z), r, 0.013, segments=15, sides=3)))

    # ---- the ember
    core = ball("breakthrough_ember", (0, 0, 0), 0.066, detail=6)
    for v in core.data.vertices:
        d = v.co.normalized()
        v.co = d * (0.064 + 0.018 * noise.fractal(d * 1.7 + Vector((3, 1, 7)), 0.8, 2.0, 4))
    e = Mat("breakthrough_ember")
    crack = e.math("ADD", e.cracks(26, 0.10), e.math("MULTIPLY", e.range(e.noise(30, 4, 1.0), 0.45, 0.70), 0.75), True)
    e.set("Base Color", e.mix(crack, "#4A1204", "#FF9A30"))
    e.set("Roughness", 0.6)
    e.glow(e.ramp(crack, [(0.0, (0.30, 0.03, 0.005)), (0.45, (1.0, 0.22, 0.03)), (1.0, (1.0, 0.72, 0.28))]), 1.4)
    parts.append(Part(core, e.mat, faces=56))
    return [parts]


MODELS["pill_breakthrough"] = (breakthrough, [("pill/breakthrough", 512, 0.008, (0, 0, 0), None)])
