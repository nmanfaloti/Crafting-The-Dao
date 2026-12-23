"""Shadow pill: a ball of polished black obsidian carved with deep volutes; an eye-shaped slit lets a violet light out."""

SHADOW_RADIUS = 0.218
SHADOW_EYE = pill_frame((0.20, -1, 0.16), -14)
SHADOW_EYE_SIZE = (0.62, 0.27)                 # half length, half opening (radians)
SHADOW_WIDTH = 0.062                           # half width of the grooves


def shadow_eye(dirs, grow=0.0):
    """0 on the axis of the slit, 1 on its edge, more outside."""
    x, y = pill_flat(SHADOW_EYE, dirs)
    long, high = SHADOW_EYE_SIZE[0] + grow, SHADOW_EYE_SIZE[1] + grow
    y = y - 0.16 * (x / long) ** 2 * np.sign(x) * (x > 0)          # the outer corner rises
    lid = high * np.clip(1 - (x / long) ** 2, 0, 1) ** 0.85
    return np.where(np.abs(x) < long, np.abs(y) / np.maximum(lid, 1e-3), 9), x, y


def shadow_spiral(size, start, hand, turns, n=420):
    """A spiral drawn flat, from its rim to its eye, and its half widths."""
    t = np.linspace(0, 1, n)
    angle, r = start + hand * turns * 2 * math.pi * t, size * (0.93 * (1 - t) ** 0.9 + 0.10 * t)
    width = SHADOW_WIDTH * min(1, 0.45 + size * 1.3) * (0.25 + 0.75 * np.sin(math.pi * np.clip(t * 0.9 + 0.07, 0, 1)) ** 0.6)
    return np.stack([np.cos(angle) * r, np.sin(angle) * r], 1), width


def shadow_volutes():
    """Two volutes flowing out of the corners of the eye, then spirals of every size packed around: points and half widths."""
    rnd = random.Random(8)
    placed, points, widths = [], [], []
    for x, y, size, start, hand, corner in ((0.98, 0.50, 0.34, -100, 1, (0.66, 0.17)), (-0.98, -0.34, 0.34, 80, 1, (-0.66, -0.01))):
        xy, w = shadow_spiral(size, math.radians(start), hand, 1.55)
        xy = xy + (x, y)
        tail = np.array(catmull([corner, (corner[0] * 0.55 + xy[0][0] * 0.45, corner[1] * 0.5 + xy[0][1] * 0.5 - 0.02 * hand * np.sign(x)), tuple(xy[0])], 60))
        points.append(pill_wrap(SHADOW_EYE, np.concatenate([tail, xy])))
        widths.append(np.concatenate([np.linspace(0.012, w[0], 60), w]))
        placed.append((pill_wrap(SHADOW_EYE, [(x, y)])[0], size))
    for size in (0.50, 0.42, 0.34, 0.27, 0.21, 0.16, 0.12):
        for _ in range(1500):
            z, a = rnd.uniform(-1, 1), rnd.uniform(0, 2 * math.pi)
            c = np.array([math.cos(a) * math.sqrt(1 - z * z), math.sin(a) * math.sqrt(1 - z * z), z])
            x, y = (float(v[0]) for v in pill_flat(SHADOW_EYE, c[None]))
            if (x / (0.72 + size)) ** 2 + ((y - 0.03) / (0.45 + size)) ** 2 < 1:
                continue
            if any(math.acos(max(-1, min(1, float(c @ o)))) < (size + s) * 0.93 for o, s in placed):
                continue
            placed.append((c, size))
            xy, w = shadow_spiral(size, rnd.uniform(0, 2 * math.pi), rnd.choice((-1, 1)), 0.55 + size * 2.9)
            points.append(pill_wrap(pill_frame(c), xy))
            widths.append(w)
    return np.concatenate(points), np.concatenate(widths)


def shadow_material():
    m = Mat("shadow_obsidian")
    groove, slit, near, hole = (pill_mask(m, "shadow_" + k) for k in ("groove", "slit", "near", "hole"))
    tone = m.ramp(m.noise(6, 5, 1.8), [(0.36, "#0B0618"), (0.52, "#1A0D36"), (0.66, "#3D1F7A"), (0.80, "#7A48D8")])
    tone = m.mix(groove, tone, "#1A0640")
    tone = m.mix(hole, tone, m.ramp(slit, [(0.0, "#050109"), (0.35, "#2A0A66"), (0.70, "#7A35E0"), (1.0, "#C79BFF")]))
    m.set("Base Color", tone)
    m.set("Metallic", m.range(hole, 0.0, 0.6, 0.85, 0.0))
    m.set("Roughness", m.range(hole, 0.0, 0.6, 0.12, 0.7))
    m.set("Coat Weight", m.range(hole, 0.0, 0.6, 0.25, 0.0))
    m.set("Coat Roughness", 0.03)
    wisps = m.range(m.noise(26, 4, 1.5), 0.35, 0.65, 0.55, 1.0)
    fire = m.ramp(m.math("MULTIPLY", slit, wisps), [(0.0, "#000000"), (0.25, "#4A0FB0"), (0.55, "#A347FF"), (0.90, "#F3DCFF")])
    leak = m.mix(m.math("MULTIPLY", m.math("POWER", groove, 3.5), near), "#000000", "#7A22F0")
    m.glow(m.mix(1.0, fire, leak, "ADD"), 1.1)
    return m


def shadow():
    clear()
    scene()
    dirs, quads = pill_ball(158)
    q = pill_groove(dirs, *shadow_volutes())
    eye, x, y = shadow_eye(dirs)
    outer = shadow_eye(dirs, 0.12)[0]                              # a fold along the lids, fading at the corners
    crease = np.abs(outer - 1) * 5.5 + 1.2 * pill_step(np.abs(x), 0.40, 0.62)
    q = np.where(eye < 1.05, 9, np.minimum(q, crease))
    groove = 1 - pill_step(q, 0.15, 1.0)
    lip = np.exp(-((q - 1.35) / 0.35) ** 2)
    hole = 1 - pill_step(eye, 0.55, 1.0)
    lids = np.exp(-((eye - 1.22) / 0.20) ** 2)
    height = -0.017 * groove + 0.0025 * lip - 0.024 * hole + 0.007 * lids
    iris = np.hypot(x - 0.02, y - 0.02)
    pupil = np.hypot((x - 0.02) / 0.042, (y - 0.02) / 0.21)        # a thin vertical pupil, as a dragon's
    slit = np.clip(1 - eye, 0, 1) ** 0.5 * (0.42 + 0.75 * np.exp(-(iris / 0.20) ** 4)) * pill_step(pupil, 0.75, 1.25)
    near = 0.32 + 0.68 * np.exp(-(np.hypot(x, y * 1.4) / 0.95) ** 2)
    high = pill_mesh("shadow", dirs * (SHADOW_RADIUS + height)[:, None], quads, shadow_groove=groove, shadow_slit=slit, shadow_near=near, shadow_hole=hole)
    dirs, quads = pill_ball(9)
    low = pill_mesh("shadow_low", dirs * SHADOW_RADIUS, quads)
    return [[Part(high, shadow_material().mat, low)]]


MODELS["pill_shadow"] = (shadow, [("pill/shadow", 512, 0.020, (0, 0, 0), None)])
