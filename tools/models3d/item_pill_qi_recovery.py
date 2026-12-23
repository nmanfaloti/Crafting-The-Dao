"""Qi Recovery Pill: an openwork ball of sapphire jade, scrolls carved in the round about a core of clear Qi.
The scrolls are drawn on the unit sphere (angles in radians), then given thickness."""
QI_STEP = 0.02
QI_RADIUS = 0.206                              # sphere the scrolls lie on
QI_CORE = 0.148


def qi_walk(curvature):
    """A path on the unit sphere following a curvature per step: points, and their sideways direction."""
    p, t = np.array([1.0, 0, 0]), np.array([0, 1.0, 0])
    pts, sides = [], []
    for k in curvature:
        side = np.cross(p, t)
        pts.append(p)
        sides.append(side)
        t = t + k * QI_STEP * side
        t = t - p * p.dot(t)
        t /= np.linalg.norm(t)
        p, t = p * math.cos(QI_STEP) + t * math.sin(QI_STEP), t * math.cos(QI_STEP) - p * math.sin(QI_STEP)
    return np.array(pts), np.array(sides)


def qi_volute(outer, turns, inner=0.30):
    inner *= outer
    b = (outer - inner) / (2 * math.pi * turns)
    n = int((outer ** 2 - inner ** 2) / (2 * b) / QI_STEP)
    return [1 / math.sqrt(inner ** 2 + 2 * b * i * QI_STEP) for i in range(n)]


def qi_scroll(r0, r1, length, wide, turns=1.2):
    """A volute whose arm swells, then curls back into a second volute (r1 = 0: ends as a leaf).
    Returns points, sides, half widths and turning per step."""
    a, n = qi_volute(r0, turns), int(length / QI_STEP)
    end = -1 / r1 if r1 else -1.6
    mid = [a[-1] + (end - a[-1]) * (0.5 - 0.5 * math.cos(math.pi * i / n)) for i in range(n)]
    b = [-k for k in reversed(qi_volute(r1, turns * 0.9))] if r1 else []
    k = a + mid + b
    p, s = qi_walk(k)
    t = np.linspace(0, 1, len(p))
    at = [0, len(a) * 0.55 / len(k), len(a) / len(k), (len(a) + n * 0.5) / len(k), (len(a) + n) / len(k), 1]
    if not r1:                                 # the leaf swells early and thins out slowly
        at[3], at[4] = (len(a) + n * 0.18) / len(k), 1
    w = wide * np.interp(t, at, [0.42, 0.55, 1.05, 1.55, 1.05, 0.42] if r1 else [0.42, 0.55, 1.2, 1.45, 0.10, 0.10])
    return p, s, w, np.abs(k) * QI_STEP, bool(r1)


def qi_place(shapes, rng, touch=(-0.040, -0.006), tries=700, reach=0.13):
    """Lays the scrolls on the sphere from first to last: each touches the others without crossing them, where
    it covers the most of what is still bare. A scroll without room is left out."""
    n = 500
    z = 1 - 2 * (np.arange(n) + 0.5) / n
    a = np.arange(n) * math.pi * (3 - math.sqrt(5))
    bare = np.stack([np.sqrt(1 - z * z) * np.cos(a), np.sqrt(1 - z * z) * np.sin(a), z], 1).astype(np.float32)
    taken, size, out = np.zeros((0, 3), np.float32), np.zeros(0, np.float32), []
    for p, s, w, k, eye in shapes:
        if rng.random() < 0.5:
            p, s = p * (1, 1, -1), s * (1, 1, -1)
        q = rng.normal(size=(tries, 4))
        qw, x, y, z = (q / np.linalg.norm(q, axis=1)[:, None]).T
        turns = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * qw), 2 * (x * z + y * qw)],
                          [2 * (x * y + z * qw), 1 - 2 * (x * x + z * z), 2 * (y * z - x * qw)],
                          [2 * (x * z - y * qw), 2 * (y * z + x * qw), 1 - 2 * (x * x + y * y)]]).transpose(2, 0, 1)
        thin, wide = p[::4].astype(np.float32), w[::4].astype(np.float32)
        best, score = None, 0
        for m in turns.astype(np.float32):
            here = thin @ m.T
            if len(taken):
                near = (np.sqrt(np.maximum(0, 2 - 2 * here @ taken.T)) - wide[:, None] - size[None]).min()
                if not touch[0] < near < touch[1]:
                    continue
            v = ((here @ bare.T).max(0) > math.cos(reach)).sum() if len(bare) else 1
            if v > score:
                best, score = m, v
        if best is None:
            continue
        out.append((p @ best.T, s @ best.T, w, k, eye))
        here = thin @ best.T
        taken, size = np.concatenate([taken, here]), np.concatenate([size, wide])
        if len(bare):
            bare = bare[(here @ bare.T).max(0) <= math.cos(reach)]
    print("QI bare", len(bare), "of", n)
    return out


def qi_tube(name, shape, sides=14):
    """The detailed scroll: a rounded bar, a pearl at each eye."""
    p, s, w, _, eye = shape
    bm = bmesh.new()
    rings = []
    for c, d, r in zip(p, s, w):
        rings.append([bm.verts.new(tuple((c * (1 + 0.62 * r * math.sin(a)) + d * r * math.cos(a)) * QI_RADIUS))
                      for a in (2 * math.pi * i / sides for i in range(sides))])
    for a, b in zip(rings, rings[1:]):
        for i in range(sides):
            bm.faces.new((a[i], a[(i + 1) % sides], b[(i + 1) % sides], b[i]))
    bm.faces.new(rings[0][::-1])
    bm.faces.new(rings[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    out = [mesh(name, bm)]
    for i in ([0, -1] if eye else [0]):
        out.append(ball("qi_eye", tuple(p[i] * QI_RADIUS), float(w[i]) * 1.75 * QI_RADIUS, detail=3))
    return out


def qi_ribbon(name, shape, angle):
    """The light scroll: a two-sided roof along the same path, cut where it has turned enough."""
    p, s, w, k, eye = shape
    cuts, turned_ = [0], 0.0
    for i in range(1, len(p) - 1):
        turned_ += k[i] + QI_STEP * 0.35
        if turned_ > angle:
            cuts.append(i)
            turned_ = 0.0
    cuts.append(len(p) - 1)
    bm = bmesh.new()
    rows = []
    for j, i in enumerate(cuts):
        head = j == 0 or (eye and j == len(cuts) - 1)
        spots = [(p[i], w[i] * (1.75 if head else 0.95))]
        if head:                                           # a rounded end over the pearl
            out = p[i] - p[1 if j == 0 else -2]
            spots.append((p[i] + out / np.linalg.norm(out) * w[i] * 1.7, w[i] * 0.7))
        if j == 0:
            spots.reverse()
        for c, r in spots:
            rows.append([bm.verts.new(tuple(v * QI_RADIUS)) for v in
                         (c * (1 - 0.05 * r) + s[i] * r, c * (1 + 0.66 * r), c * (1 - 0.05 * r) - s[i] * r)])
    for a, b in zip(rows, rows[1:]):
        for i in range(2):
            f = bm.faces.new((a[i], a[i + 1], b[i + 1], b[i]))
            f.normal_update()
            if f.normal.dot(f.calc_center_median()) < 0:
                f.normal_flip()
    return mesh(name, bm)


def qi_radius(m):
    n = m.t.nodes.new("ShaderNodeVectorMath")
    n.operation = "LENGTH"
    m.t.links.new(m.pos, n.inputs[0])
    return n.outputs["Value"]


def qi_jade():
    m = Mat("qi_jade")
    high = m.range(qi_radius(m), QI_RADIUS - 0.010, QI_RADIUS + 0.011)      # 0 inside, 1 on the crest
    cloudy = m.noise(11, 6, 1.4)
    tone = m.ramp(cloudy, [(0.30, "#020C52"), (0.50, "#0524A0"), (0.72, "#0E52D8")])
    tone = m.mix(m.math("MULTIPLY", m.range(high, 0.60, 1.0), 0.22), tone, "#3FA0FF")
    tone = m.mix(m.range(m.crevice(0.035, 1.3), 0.75, 0.2, 0, 0.75), tone, "#04104A")
    m.bump(m.noise(60, 3), 0.004, 0.25)
    m.set("Base Color", tone)
    m.set("Roughness", 0.13)
    m.set("Subsurface Weight", 0.15)
    m.set("Subsurface Radius", (0.03, 0.07, 0.14))
    m.set("Subsurface Scale", 0.3)
    m.set("Specular IOR Level", 0.4)
    m.set("Coat Weight", 0.45)
    m.set("Coat Roughness", 0.05)
    m.glow(m.mix(high, "#1668E8", "#020A24"), 0.5)                          # the core lights the jade from within
    return m


def qi_light():
    """Clear Qi: pale currents turning in blue."""
    m = Mat("qi_light")
    flow = m.noise(9, 5, 2.6)
    m.set("Base Color", m.ramp(flow, [(0.32, "#1C7FE0"), (0.50, "#63C8FF"), (0.68, "#EAFBFF")]))
    m.set("Roughness", 0.35)
    m.glow(m.ramp(flow, [(0.32, "#0E63D8"), (0.52, "#4FC4FF"), (0.68, "#DDFBFF")]), 0.5)
    return m


def qi_recovery():
    clear()
    scene()
    rng = np.random.default_rng(1)
    shapes = [qi_scroll(0.42, 0.28, 0.60, 0.080) for _ in range(5)] + [qi_scroll(0.30, 0.22, 0.50, 0.068) for _ in range(5)] \
        + [qi_scroll(0.24, 0, 0.60, 0.068, 1.05) for _ in range(10)] + [qi_scroll(0.15, 0, 0.42, 0.052, 0.85) for _ in range(14)]
    shapes = qi_place(shapes, rng)
    jade_, light = qi_jade(), qi_light()
    high = fuse("qi_net", [o for i, s in enumerate(shapes) for o in qi_tube(f"qi{i}", s)], 0.0026, 2)
    low = merge("qi_net_low", [qi_ribbon(f"qil{i}", s, math.radians(38 if s[4] else 44)) for i, s in enumerate(shapes)])
    circle = lambda r, n: [(r * math.sin(math.pi * i / n), -r * math.cos(math.pi * i / n)) for i in range(n + 1)]
    core = Part(lathe("qi_core", circle(QI_CORE, 64), 128), light.mat, lathe("qi_core_low", circle(QI_CORE * 1.015, 8), 16))
    print("QI", len(shapes), "scrolls", len(low.data.polygons), "+", len(core.low.data.polygons), "faces; detailed", len(high.data.polygons))
    return [[Part(high, jade_.mat, low), core]]


MODELS["pill_qi_recovery"] = (qi_recovery, [("pill/qi_recovery", 512, 0.013, (0, 0, 0), None)])
