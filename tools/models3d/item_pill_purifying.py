"""Purifying pill: a pale jade pebble, veined and gently dented, its cracks filled with shining gold."""

PURIFYING_RADIUS = 0.208
# azimuth, elevation (degrees), radius (radians), depth (blocks)
PURIFYING_DENTS = [(-98, 28, 0.36, 0.034), (-48, -18, 0.42, 0.026), (15, 25, 0.40, 0.028), (75, -28, 0.38, 0.026),
                   (115, 30, 0.40, 0.034), (-155, -8, 0.42, 0.026), (-40, 62, 0.34, 0.022), (170, -65, 0.40, 0.020)]
# start azimuth, elevation, heading (degrees), length (radians), half width (blocks)
PURIFYING_CRACKS = [(-150, -26, 28, 2.6, 0.0040), (-48, 74, -100, 1.5, 0.0032), (-62, -58, 48, 2.1, 0.0036),
                    (48, 8, 35, 2.0, 0.0038), (118, 52, -70, 1.9, 0.0036), (-172, 48, -65, 1.3, 0.0030)]


def purifying_step(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def purifying_noise(d, scale, shift):
    return np.array([noise.noise(Vector(p)) for p in d * scale + shift])


def purifying_direction(azimuth, elevation):
    a, e = math.radians(azimuth), math.radians(elevation)
    return np.array([math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), math.sin(e)])


def purifying_shape(d):
    """Radius of the pebble in every direction, shared by both meshes."""
    r = PURIFYING_RADIUS * (1 + 0.075 * purifying_noise(d, 1.3, 12.4) + 0.028 * purifying_noise(d, 2.7, 5.5))
    for az, el, size, depth in PURIFYING_DENTS:
        a = np.arccos(np.clip(d @ purifying_direction(az, el), -1, 1)) / size
        r = r - depth * np.exp(-(a * 1.5) ** 2) + depth * 0.22 * np.exp(-((a - 1.15) / 0.3) ** 2)
    return r


def purifying_cracks():
    """The cracks: for each, its directions and its half widths."""
    rng = random.Random(11)
    stride, out = 0.02, []

    def walk(p, heading, length, width, forks):
        steps = int(length / stride)
        path, widths = [], []
        a, b, bend = rng.uniform(0, 6), rng.uniform(0, 6), rng.choice((-1, 1))
        for i in range(steps):
            t = i / steps
            path.append(p)
            widths.append(max(0.0007, width * (1 - t) ** 0.7 * min(1, 0.2 + t * 5) * (1 + 0.3 * math.sin(i * 0.9 + a))))
            drift = 1.6 * math.sin(i * 0.17 + a) + 3.4 * math.sin(i * 0.55 + b) + 0.5 * bend
            step = heading + np.cross(p, heading) * drift * stride * 3
            q = p + stride * step / np.linalg.norm(step)
            q /= np.linalg.norm(q)
            heading = step - q * (step @ q)
            heading /= np.linalg.norm(heading)
            p = q
            if forks and 6 < i and i % 17 == 9:
                fork = heading * 0.75 + np.cross(p, heading) * rng.choice((-1, 1)) * 0.65
                walk(p, fork / np.linalg.norm(fork), length * rng.uniform(0.15, 0.32), width * 0.6, False)
        out.append((np.array(path), np.array(widths)))

    for az, el, way, length, width in PURIFYING_CRACKS:
        p = purifying_direction(az, el)
        a, w = math.radians(az), math.radians(way)
        side = np.array([-math.sin(a), math.cos(a), 0])
        walk(p, math.cos(w) * side + math.sin(w) * np.cross(p, side), length, width, True)
    return out


def purifying_stone(cracks):
    """The detailed pebble, hollowed along its cracks; pf_gold is their closeness (1 inside, 0 far)."""
    ob = ball("pf_stone", (0, 0, 0), 1.0, detail=6)
    me = ob.data
    d = np.empty(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get("co", d)
    d = d.reshape(-1, 3).astype(float)
    r = purifying_shape(d)
    close = np.zeros(len(d))
    for path, widths in cracks:
        for p, w in zip(path, widths):
            near = d @ p > 0.99
            far = np.linalg.norm(d[near] - p, axis=1) * PURIFYING_RADIUS
            close[near] = np.maximum(close[near], np.exp(-(far / (w * 1.3 + 0.0035)) ** 2) * min(1, w / 0.002))
    r = r - 0.0040 * close
    me.vertices.foreach_set("co", (d * r[:, None]).astype(np.float32).ravel())
    me.attributes.new("pf_gold", "FLOAT", "POINT").data.foreach_set("value", close.astype(np.float32))
    even = PURIFYING_RADIUS * (1 + 0.075 * purifying_noise(d, 1.3, 12.4) + 0.028 * purifying_noise(d, 2.7, 5.5))
    hollow = np.clip((even - r) / 0.026, 0, 1)
    me.attributes.new("pf_hollow", "FLOAT", "POINT").data.foreach_set("value", hollow.astype(np.float32))
    me.update()
    return ob


def purifying_gold(cracks):
    """Molten gold running in the cracks."""
    threads = []
    for path, widths in cracks:
        points = path * (purifying_shape(path) - 0.0024)[:, None]
        threads.append(sweep("pf_thread", [tuple(p) for p in points], list(widths), 8, len(points) * 3))
    return merge("pf_threads", threads)


def purifying_low():
    rows = 15
    ob = lathe("pf_low", [(math.sin(math.pi * k / rows), -math.cos(math.pi * k / rows)) for k in range(rows + 1)], 28)
    for v in ob.data.vertices:
        d = np.array([v.co.normalized()])
        v.co = Vector(d[0] * (purifying_shape(d)[0] + 0.001))
    return ob


def purifying_material():
    m = Mat("pf_stone")

    def stored(name):
        n = m.t.nodes.new("ShaderNodeAttribute")
        n.attribute_name = name
        return n.outputs["Fac"]
    inlay, hollow = stored("pf_gold"), stored("pf_hollow")
    tone = m.ramp(m.noise(5, 6, 1.6), [(0.32, "#3F8A69"), (0.43, "#74AE90"), (0.55, "#9CC5AC"), (0.70, "#C3D8C4")])
    veins = m.math("MULTIPLY", m.range(m.math("ABSOLUTE", m.math("SUBTRACT", m.noise(4.5, 3, 1.2, (1, 1, 1.8)), 0.5)), 0.022, 0.0),
                   m.range(m.noise(4, 2), 0.42, 0.6))
    tone = m.mix(m.math("MULTIPLY", veins, 0.75), tone, "#2A7A58")
    tone = m.mix(m.range(hollow, 0.05, 1.0, 0, 0.8), tone, "#3C8C70")      # deeper green in the dents
    tone = m.mix(m.range(m.crevice(0.10, 1.4), 0.92, 0.45, 0, 0.8), tone, "#2B6A54")
    tone = m.mix(m.math("MULTIPLY", inlay, 0.6), tone, "#E8C36A")
    m.set("Base Color", tone)
    m.set("Roughness", 0.16)
    m.bump(m.noise(16, 4, 0.8), 0.004, 0.35)
    m.set("Subsurface Weight", 0.35)
    m.set("Subsurface Radius", (0.08, 0.12, 0.09))
    m.set("Subsurface Scale", 0.3)
    m.set("Coat Weight", 0.6)
    m.set("Coat Roughness", 0.06)
    m.glow(m.mix(m.math("POWER", inlay, 2.0), "#000000", "#B87A24"), 0.6)      # gold light on the lips of the cracks
    return m


def purifying():
    clear()
    scene()
    cracks = purifying_cracks()
    gold = metal("pf_gold", "#B87A1E", "#F0B840", "#FFE9A0", 0.22, dirt="#7A4A10", grain=9)
    gold.glow("#FFC048", 0.9)
    return [[Part(purifying_stone(cracks), purifying_material().mat, purifying_low()),
             Part(purifying_gold(cracks), gold.mat, mesh("pf_none", bmesh.new()))]]     # drawn by the texture only


MODELS["pill_purifying"] = (purifying, [("pill/purifying", 512, 0.008, (0, 0, 0), None)])
