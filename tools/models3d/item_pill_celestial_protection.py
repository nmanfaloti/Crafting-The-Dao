"""Pill of Celestial Protection: a gold ball in dragon scales, a small dragon coiled around it after its pearl."""

CELESTIAL_R = 0.196
CELESTIAL_FINS = 22                                    # points of the dragon's crest
CELESTIAL_HEAD = 0.56                                  # size of the dragon's head


def celestial_at(turn, lat, r):
    a, b = math.radians(turn), math.radians(lat)
    return Vector((r * math.cos(b) * math.cos(a), r * math.cos(b) * math.sin(a), r * math.sin(b)))


def celestial_spine(t):
    """The dragon's back, from the tail (0) to the neck (1): (longitude, latitude, thickness)."""
    turn = -112 - 470 * (1 - t)
    lat = -44 + 74 * t + 10.5 * math.sin(math.radians(3 * turn + 20)) * min(1, 6 * (1 - t))
    thick = 0.030 * min(1.0, 0.08 + 1.9 * t ** 0.8) * (1 - 0.22 * max(0.0, (t - 0.8) / 0.2))
    return turn, lat, thick


def celestial_body(name, samples, angles, sculpt):
    """The coil. angles: where its section is cut (0 = the crest); the belly sinks in the ball."""
    path = []
    for i in range(samples):
        turn, lat, thick = celestial_spine(i / (samples - 1))
        path.append((celestial_at(turn, lat, CELESTIAL_R + thick * 0.30 + 0.002), thick))
    bm = bmesh.new()
    rows, along = [], 0.0
    for i, (p, thick) in enumerate(path):
        tan = (path[min(i + 1, samples - 1)][0] - path[max(i - 1, 0)][0]).normalized()
        up = p.normalized()
        side = tan.cross(up).normalized()                       # towards the ground
        up = side.cross(tan).normalized()
        if i:
            along += (p - path[i - 1][0]).length
        row = []
        for a in angles:
            fin = i / (samples - 1) * CELESTIAL_FINS % 1
            fin = 1 - abs(fin - 0.5) * 2                         # the light mesh has a row on each point and each notch
            if sculpt:
                r = thick * celestial_skin(along / max(thick, 0.008), a, fin)
            else:
                r = thick * (1.06 + 0.62 * fin if a == 0 else 1.02)
            b = a - 0.35                                         # the crest leans up, to be seen from the side
            row.append(bm.verts.new(p + r * (math.cos(b) * up + math.sin(b) * side)))
        rows.append(row)
    for a, b in zip(rows, rows[1:]):
        for k in range(len(angles) - 1):
            bm.faces.new((a[k], a[k + 1], b[k + 1], b[k]))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    if sum(f.normal.dot(f.calc_center_median()) for f in bm.faces) < 0:
        bmesh.ops.reverse_faces(bm, faces=bm.faces)
    return mesh(name, bm)


def celestial_skin(s, a, fin):
    """Relief of the dragon: flame crest, scales on the flanks, plates on the belly. s: length in thicknesses;
    fin: 1 on the point of a fin of the crest, 0 between two."""
    crest = max(0.0, 1 - abs(a) / 0.42) ** 0.9 * (0.12 + 0.66 * fin)
    if a > 1.12:                                                 # belly
        q = (s / 0.50) % 1
        return 0.97 + 0.07 * math.sin(math.pi * min(1, q * 1.15)) ** 0.5 if q < 0.87 else 0.93
    v = abs(a) / 0.50
    best = 0.0
    for row in (math.floor(v), math.floor(v) + 1):
        u = s / 0.62 + 0.5 * (row % 2)
        x, y = (u % 1) - 0.62, (v - row) * 0.72
        d = math.sqrt((x if x < 0 else x * 1.6) ** 2 + y * y)
        if d < 0.56:
            best = max(best, 0.02 + 0.17 * (1 - (u % 1)) + 0.06 * (1 - d / 0.56))
    return 0.90 + max(crest, best)


def celestial_head(fine):
    """A dragon's head, neck at the origin, snout towards +X; the light one is made of the same limbs, with few sides."""
    o = []

    def limb(points, radii, flat=1.0, sides=4, rows=4):
        points = [tuple(CELESTIAL_HEAD * v for v in q) for q in points]
        radii = [CELESTIAL_HEAD * v for v in radii]
        o.append(sweep("ch", points, radii, 14, 32, flat) if fine else
                 sweep("ch", points, [max(v * 1.08, 0.0004) for v in radii], sides, rows, flat))

    limb([(-0.03, 0, 0.0), (0.03, 0, 0.055), (0.10, 0, 0.088), (0.165, 0, 0.092), (0.222, 0, 0.108)],
         [0.056, 0.074, 0.052, 0.040, 0.030], 1.10, 6, 6)                        # skull and upper jaw
    limb([(0.02, 0, 0.005), (0.10, 0, 0.000), (0.175, 0, 0.022)], [0.044, 0.030, 0.013], 1.25, 4, 3)      # lower jaw
    for y in (-1, 1):
        limb([(0.055, y * 0.040, 0.125), (0.0, y * 0.055, 0.175), (-0.085, y * 0.060, 0.195), (-0.150, y * 0.055, 0.255)],
             [0.020, 0.019, 0.014, 0.001], 1.0, 3, 4)                            # horns
        for z0, x1, z1 in ((0.085, -0.16, 0.085), (0.035, -0.17, -0.005), (-0.015, -0.13, -0.085)):       # mane
            limb([(0.015, y * 0.052, z0), (-0.065, y * 0.082, (z0 + z1) / 2 - 0.012), (x1, y * 0.075, z1)],
                 [0.030, 0.032, 0.001], 0.7, 3, 3)
        if fine:
            for c, s in (((0.215, y * 0.022, 0.135), 0.015), ((0.088, y * 0.050, 0.092), 0.017)):         # nostrils, eyes
                o.append(ball("ch", tuple(CELESTIAL_HEAD * v for v in c), CELESTIAL_HEAD * s, detail=3))
            limb([(0.125, y * 0.034, 0.118), (0.085, y * 0.058, 0.122), (0.035, y * 0.070, 0.112)], [0.008, 0.017, 0.004])
            limb([(0.185, y * 0.026, 0.085), (0.188, y * 0.027, 0.045)], [0.010, 0.001])                  # fangs
            limb([(0.155, y * 0.020, 0.020), (0.157, y * 0.022, 0.055)], [0.008, 0.001])
    limb([(0.10, 0, -0.01), (0.085, 0, -0.06), (0.11, 0, -0.10)], [0.022, 0.018, 0.001], 1.0, 3, 3)       # beard
    return o


def celestial_limb(t, side):
    """A leg lying on the ball, three claws clutching it, and a tongue of flame at its elbow."""
    turn, lat, thick = celestial_spine(t)
    ahead = celestial_spine(t + 0.02)
    slope = math.atan2(ahead[1] - lat, (ahead[0] - turn) * math.cos(math.radians(lat)))

    def on(x, y, lift):                                          # x along the body, y across, in degrees
        c, s = math.cos(slope), math.sin(slope)
        dy = x * s + side * y * c
        dx = x * c - side * y * s
        return celestial_at(turn + dx / math.cos(math.radians(lat + dy)), lat + dy, CELESTIAL_R + lift)

    fine, light = [], []

    def add(points, radii, sides, rows, flat=1.0):
        fine.append(sweep("cl", points, radii, 12, 26, flat))
        light.append(sweep("cl", points, [max(0.0004, r * 1.08) for r in radii], sides, rows, flat))

    add([on(0, 2, 0.012), on(-5, 11, 0.014), on(5, 17, 0.010)], [0.019, 0.013, 0.010], 4, 4)
    for a in (-0.55, 0.15, 0.85):
        add([on(4, 16.5, 0.010), on(4 + 7 * math.cos(a), 16.5 + 7 * math.sin(a), 0.015),
             on(4 + 11.5 * math.cos(a), 16.5 + 11.5 * math.sin(a), 0.002)], [0.0085, 0.0078, 0.0008], 3, 3)
    add([on(-3, 9, 0.012), on(-12, 11, 0.013), on(-20, 7, 0.010)], [0.010, 0.009, 0.0008], 3, 3)
    return fine, light


def celestial_protection():
    clear()
    scene()
    img = bpy.data.images.load(f"{MOTIFS}/celestial_scales.png", check_existing=True)
    w, h = img.size
    px = np.empty(w * h * 4, np.float32)
    img.pixels.foreach_get(px)
    relief = px.reshape(h, w, 4)[:, :, 0]

    # ---- the ball
    def profile(n):
        return [(CELESTIAL_R * math.sin(math.pi * k / n), -CELESTIAL_R * math.cos(math.pi * k / n)) for k in range(n + 1)]
    shell = lathe("celestial_ball", profile(230), 460)
    for v in shell.data.vertices:
        d = v.co.normalized()
        x = int((math.atan2(d.y, d.x) / (2 * math.pi) % 1) * w) % w
        y = min(h - 1, int((math.asin(max(-1, min(1, d.z))) / math.pi + 0.5) * h))
        v.co = d * (CELESTIAL_R - 0.004 + 0.0085 * float(relief[y, x]))

    m = Mat("celestial_scales")
    z = m.math("DIVIDE", m.xyz()[2], m.math("POWER", m.math("ADD", m.math("ADD", m.math("POWER", m.xyz()[0], 2), m.math("POWER", m.xyz()[1], 2)),
                                                                m.math("POWER", m.xyz()[2], 2)), 0.5))
    chart = m.xyz(m.motif("celestial_scales", m.around(1), m.math("ADD", m.math("DIVIDE", m.math("ARCSINE", z), math.pi), 0.5)))
    raised, gap, own = chart
    spots = m.noise(60, 5)
    tone = m.ramp(raised, [(0.10, "#3A1403"), (0.36, "#8E4609"), (0.62, "#D58A18"), (0.92, "#FFCF58")])
    tone = m.mix(m.range(own, 0.45, 1.0, 0, 0.45), tone, "#C2700F")
    tone = m.mix(m.range(own, 0.35, 0.0, 0, 0.30), tone, "#FFD070")
    tone = m.mix(m.range(m.crevice(0.03, 1.4), 0.8, 0.2, 0, 0.8), tone, "#3A1503")
    m.bump(m.math("ADD", raised, m.math("MULTIPLY", spots, 0.05)), 0.004, 0.6)
    m.set("Base Color", tone)
    m.set("Metallic", 0.86)
    m.set("Roughness", m.range(spots, 0.3, 0.7, 0.22, 0.36))
    m.glow(m.mix(m.math("MULTIPLY", gap, m.range(m.noise(9, 3), 0.36, 0.62, 0.35, 1.0)), (0, 0, 0), (1.0, 0.80, 0.42)), 2.2)
    parts = [Part(shell, m.mat, lathe("celestial_ball_low", profile(10), 21))]

    # ---- the dragon
    turn, lat, thick = celestial_spine(1)
    neck = celestial_at(turn, lat, CELESTIAL_R + thick * 0.30 + 0.006)
    out = neck.normalized()
    ahead = (neck - celestial_at(*celestial_spine(0.985)[:2], neck.length)).normalized()
    ahead = (ahead - out * 0.20).normalized()                    # bows over the ball
    level = ahead.cross(out).normalized()
    if level.z > 0:
        level = -level                                           # points down the ball
    top = (out * 0.62 - level * 0.80).normalized()
    top = (top - ahead * top.dot(ahead)).normalized()
    left = top.cross(ahead)
    place = Matrix((ahead, left, top)).transposed().to_4x4()
    place.translation = neck - top * 0.05 * CELESTIAL_HEAD
    head = [move(ob, place) for ob in celestial_head(True)]
    head = fuse("celestial_head", head, 0.0022, 1)
    light = merge("celestial_head_low", [move(ob, place) for ob in celestial_head(False)])
    eyes = [place @ (Vector((0.088, y * 0.056, 0.092)) * CELESTIAL_HEAD) for y in (-1, 1)]

    g = Mat("celestial_dragon")
    spots = g.noise(45, 5)
    open_ = g.crevice(0.018, 1.8)
    tone = g.ramp(open_, [(0.12, "#2E0F03"), (0.45, "#8A4A0A"), (0.72, "#D4932A"), (1.0, "#F3C765")])
    tone = g.mix(g.range(g.crevice(0.05, 1.3), 0.7, 0.15, 0, 0.7), tone, "#4A1D05")
    g.bump(spots, 0.0012, 0.5)
    g.set("Base Color", tone)
    g.set("Metallic", 0.80)
    g.set("Roughness", g.range(spots, 0.3, 0.7, 0.20, 0.34))
    shine = 0.0
    for eye in eyes:
        d = g.t.nodes.new("ShaderNodeVectorMath")
        d.operation = "DISTANCE"
        g.t.links.new(g.pos, d.inputs[0])
        d.inputs[1].default_value = eye
        shine = g.math("ADD", shine, g.range(d.outputs["Value"], 0.0085, 0.006))
    g.glow(g.mix(shine, (0, 0, 0), (0.55, 0.85, 1.0)), 1.6)

    crest = sorted([-1.85 + 3.7 * k / 71 for k in range(72)])
    parts.append(Part(celestial_body("celestial_coil", 1000, crest, True), g.mat,
                      celestial_body("celestial_coil_low", 2 * CELESTIAL_FINS + 1, (-1.75, -0.85, 0.0, 0.85, 1.75), False)))
    parts.append(Part(head, g.mat, light))
    limbs = [celestial_limb(t, side) for t, side in ((0.90, 1), (0.60, -1), (0.42, 1))]
    parts.append(Part(fuse("celestial_limbs", [ob for limb in limbs for ob in limb[0]], 0.0022, 1), g.mat,
                      merge("celestial_limbs_low", [ob for limb in limbs for ob in limb[1]])))

    # ---- the pearl of thunder it chases
    p = Mat("celestial_pearl")
    v = p.noise(38, 4, 1.5)
    p.set("Base Color", p.ramp(v, [(0.35, "#3E7FD8"), (0.6, "#CFEBFF")]))
    p.set("Roughness", 0.12)
    p.glow(p.ramp(v, [(0.35, (0.10, 0.30, 0.75)), (0.62, (0.75, 0.92, 1.0))]), 1.1)
    centre = place @ (Vector((0.33, 0, 0.06)) * CELESTIAL_HEAD)
    centre = centre.normalized() * (CELESTIAL_R + 0.020)
    parts.append(Part(ball("celestial_pearl", centre, 0.024, detail=5), p.mat, move(lathe("celestial_pearl_low", [(0.0248 * math.sin(math.pi * k / 5), -0.0248 * math.cos(math.pi * k / 5)) for k in range(6)], 9),
                           Matrix.Translation(centre))))
    return [parts]


MODELS["pill_celestial_protection"] = (celestial_protection, [("pill/celestial_protection", 512, 0.008, (0, 0, 0), None)])
