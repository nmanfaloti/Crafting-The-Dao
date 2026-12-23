"""Hundred Venoms pill: a rough emerald stone wrapped in swirling folds, with an eye on two sides and
whorls between them; acid light shines from the bottom of the grooves."""

HUNDRED_VENOMS_RADIUS = 0.205
# azimuth, elevation, tilt (degrees), half length, half height (radians)
HUNDRED_VENOMS_EYES = [(-88, 16, 38, 0.60, 0.25), (95, 8, -32, 0.55, 0.23)]
# azimuth, elevation, radius (radians), direction
HUNDRED_VENOMS_WHORLS = [(-14, -8, 0.62, 1), (178, 14, 0.62, -1), (50, 62, 0.42, 1)]


def hundred_venoms_step(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def hundred_venoms_noise(d, scale, shift, octaves=1):
    f = (lambda v: noise.noise(v)) if octaves == 1 else (lambda v: noise.fractal(v, 1.0, 2.0, octaves))
    return np.array([f(Vector(p)) for p in d * scale + shift])


def hundred_venoms_frame(azimuth, elevation, tilt=0):
    """Centre and two tangent axes of a mark on the sphere."""
    a, e, t = (math.radians(v) for v in (azimuth, elevation, tilt))
    c = np.array([math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), math.sin(e)])
    side = np.array([-math.sin(a), math.cos(a), 0])
    up = np.cross(c, side)
    return c, math.cos(t) * side + math.sin(t) * up, math.cos(t) * up - math.sin(t) * side


def hundred_venoms_lumps(d):
    """The big shape alone, shared by the light mesh."""
    r = 1 + 0.085 * hundred_venoms_noise(d, 1.35, 4.2) + 0.03 * hundred_venoms_noise(d, 3.0, 9.1)
    return r * HUNDRED_VENOMS_RADIUS


def hundred_venoms_fold(phase):
    """Overlapping folds: height (0..1) and the groove between two of them (0..1)."""
    f = phase - np.floor(phase)
    height = hundred_venoms_step(f, 0.0, 0.42) * (1 - hundred_venoms_step(f, 0.80, 1.0))
    return height, 1 - hundred_venoms_step(np.minimum(f, 1 - f), 0.015, 0.13)


def hundred_venoms_relief(d):
    """Height above the lumps (blocks), light of the grooves (0..1), inside of the eyes (0..1)."""
    step = hundred_venoms_step
    warp = np.stack([hundred_venoms_noise(d, 2.1, s) for s in (1.7, 21.3, 47.9)], 1)
    w = d + 0.20 * warp
    w /= np.linalg.norm(w, axis=1)[:, None]
    axis, s, u = hundred_venoms_frame(-60, 68)
    polar = np.arccos(np.clip(w @ axis, -1, 1))
    height, groove = hundred_venoms_fold(polar * 2.3 + np.arctan2(w @ u, w @ s) / math.pi)
    calm = step(hundred_venoms_noise(d, 1.9, 33.0), -0.42, 0.02)      # folds fade on some faces
    height, groove = height * (0.35 + 0.65 * calm), groove * (0.25 + 0.75 * calm)
    for az, el, size, way in HUNDRED_VENOMS_WHORLS:
        c, s, u = hundred_venoms_frame(az, el)
        r = np.arccos(np.clip(w @ c, -1, 1))
        h, g = hundred_venoms_fold(2.6 * (r / size) ** 0.8 + way * np.arctan2(w @ u, w @ s) / (2 * math.pi))
        k = 1 - step(r, size * 0.72, size)
        height = height * (1 - k) + (h * 0.9 + 0.25) * k
        groove = groove * (1 - k) + g * k * step(r, 0.03, 0.12)
    height = height * 0.015 - groove * 0.011
    pupil = np.zeros(len(d))
    for az, el, tilt, a, b in HUNDRED_VENOMS_EYES:
        c, s, u = hundred_venoms_frame(az, el, tilt)
        q = d + 0.05 * warp
        x, y = q @ s, q @ u + 0.10 * (q @ s)
        e = np.where(q @ c > 0.2, np.abs(y) + b * (x / a) ** 2 - b, 9.0)       # < 0 inside the almond
        k = 1 - step(e, 0.07, 0.20)
        lid = np.exp(-((e - 0.035) / 0.050) ** 2)
        inner = np.exp(-((e + 0.105) / 0.030) ** 2)
        sunk = 1 - step(e, -0.055, 0.0)
        slit = 1 - step(e, -b * 0.90, -b * 0.66)
        cut = np.exp(-((e + 0.045) / 0.020) ** 2)
        shape = 0.016 * lid - 0.010 * sunk + 0.010 * inner - 0.003 * slit
        height = height * (1 - k) + shape * k
        groove = groove * (1 - k) + np.maximum(cut * 0.75, slit) * k
        pupil = np.maximum(pupil, slit * k)
    rough = hundred_venoms_noise(d, 9.0, 3.3, 4)
    return height + 0.0022 * rough, groove, pupil


def hundred_venoms_stone():
    """The detailed stone; its grooves and pupils are kept as vertex attributes for the material."""
    ob = ball("hv_stone", (0, 0, 0), 1.0, detail=6)
    me = ob.data
    d = np.empty(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get("co", d)
    d = d.reshape(-1, 3).astype(float)
    height, groove, pupil = hundred_venoms_relief(d)
    me.vertices.foreach_set("co", (d * (hundred_venoms_lumps(d) + height)[:, None]).astype(np.float32).ravel())
    for name, values in (("hv_groove", groove), ("hv_pupil", pupil), ("hv_height", height * 50 + 0.5)):
        me.attributes.new(name, "FLOAT", "POINT").data.foreach_set("value", values.astype(np.float32))
    me.update()
    return ob


def hundred_venoms_low():
    rows = 15
    ob = lathe("hv_low", [(math.sin(math.pi * k / rows), -math.cos(math.pi * k / rows)) for k in range(rows + 1)], 28)
    for v in ob.data.vertices:
        d = np.array([v.co.normalized()])
        v.co = Vector(d[0] * (hundred_venoms_lumps(d)[0] + 0.007))
    return ob


def hundred_venoms_material():
    m = Mat("hv_stone")

    def stored(name):
        n = m.t.nodes.new("ShaderNodeAttribute")
        n.attribute_name = name
        return n.outputs["Fac"]
    groove, pupil, height = stored("hv_groove"), stored("hv_pupil"), stored("hv_height")
    tone = m.ramp(m.noise(9, 7, 1.4), [(0.30, "#042A16"), (0.47, "#0B512B"), (0.60, "#1A7A40"), (0.76, "#55B474")])
    tone = m.mix(m.range(height, 0.60, 1.35, 0, 0.55), tone, "#52B273")          # worn, paler crests
    tone = m.mix(m.range(m.noise(34, 4), 0.55, 0.72, 0, 0.5), tone, "#04260F")  # dark grains
    tone = m.mix(m.range(m.crevice(0.05, 1.5), 0.85, 0.25, 0, 0.9), tone, "#032310")
    tone = m.mix(m.math("MULTIPLY", m.math("MAXIMUM", groove, pupil), 0.85), tone, "#3FBF1E")   # venom, even unlit
    m.bump(m.math("ADD", m.noise(46, 5), m.math("MULTIPLY", m.noise(14, 5, 0.8), 1.5)), 0.006, 0.6)
    m.set("Base Color", tone)
    m.set("Roughness", m.range(m.noise(22, 3), 0.35, 0.7, 0.20, 0.42))
    m.set("Subsurface Weight", 0.30)
    m.set("Subsurface Radius", (0.02, 0.14, 0.03))
    m.set("Subsurface Scale", 0.3)
    m.set("Specular Tint", "#7DFFA0")
    m.set("Coat Weight", 0.22)
    m.set("Coat Roughness", 0.12)
    alive = m.range(m.noise(7, 3), 0.30, 0.50, 0.35, 1.0)                        # the light runs along the grooves
    light = m.math("MAXIMUM", m.math("MULTIPLY", m.math("POWER", groove, 1.6), alive), pupil)
    m.glow(m.mix(light, "#000000", m.mix(m.math("POWER", light, 2.5), "#22E01A", "#C4FF4A")), 1.5)
    return m


def hundred_venoms():
    clear()
    scene()
    return [[Part(hundred_venoms_stone(), hundred_venoms_material().mat, hundred_venoms_low())]]


MODELS["pill_hundred_venoms"] = (hundred_venoms, [("pill/hundred_venoms", 512, 0.018, (0, 0, 0), None)])
