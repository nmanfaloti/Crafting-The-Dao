"""Healing Pill: an amber bead carved with chained golden clouds, coral in the hollows (motif_healing.py)."""


def healing_material():
    m = Mat("healing_amber")
    p = m.xyz()
    r = m.math("SQRT", m.math("ADD", m.math("ADD", m.math("MULTIPLY", p[0], p[0]), m.math("MULTIPLY", p[1], p[1])), m.math("MULTIPLY", p[2], p[2])))
    k = m.motif("healing", m.around(1), m.math("ADD", m.math("DIVIDE", m.math("ARCSINE", m.math("DIVIDE", p[2], r)), math.pi), 0.5))
    depth = m.noise(9, 5, 1.2)
    grains = m.noise(210, 2)
    amber = m.ramp(depth, [(0.30, "#A82C06"), (0.50, "#DC5C08"), (0.70, "#F78E10")])
    amber = m.mix(m.range(grains, 0.58, 0.72, 0, 0.5), amber, "#FFD060")
    coral = m.math("MULTIPLY", m.range(k, 0.0, 0.06), m.range(k, 0.60, 0.25))   # the foot of the relief
    tone = m.mix(m.range(m.crevice(0.018, 1.0), 0.95, 0.55, 0, 0.9), amber, "#C8281A")
    tone = m.mix(m.math("MULTIPLY", coral, 0.95), tone, "#B81E14")
    top = m.range(k, 0.45, 0.85)
    tone = m.mix(top, tone, m.ramp(m.noise(14, 3), [(0.35, "#EE7C08"), (0.62, "#FFB02C")]))
    m.set("Base Color", tone)
    m.set("Metallic", m.math("MULTIPLY", top, 0.2))
    m.set("Roughness", m.range(top, 0, 1, 0.30, 0.20))
    m.set("Subsurface Weight", 0.35)
    m.set("Subsurface Radius", (0.10, 0.045, 0.015))
    m.set("Subsurface Scale", 0.4)
    m.set("Specular IOR Level", 0.3)
    m.set("Coat Weight", 0.25)
    m.set("Coat Roughness", 0.08)
    light = m.mix(top, m.mix(m.range(depth, 0.45, 0.75), "#000000", "#3A1002"), "#FFA42A")
    m.glow(light, 0.75)
    return m


def healing_relief(ob, height):
    """Lifts the clouds out of the sphere."""
    img = bpy.data.images.load(f"{MOTIFS}/healing.png", check_existing=False)
    img.colorspace_settings.name = "Non-Color"
    w, h = img.size
    px = np.empty(w * h * 4, np.float32)
    img.pixels.foreach_get(px)
    px = px.reshape(h, w, 4)[:, :, 0]
    bpy.data.images.remove(img)
    co = np.empty(len(ob.data.vertices) * 3, np.float32)
    ob.data.vertices.foreach_get("co", co)
    co = co.reshape(-1, 3)
    d = co / np.linalg.norm(co, axis=1)[:, None]
    x = (np.arctan2(d[:, 1], d[:, 0]) / (2 * math.pi) % 1) * w - 0.5
    y = np.clip((np.arcsin(np.clip(d[:, 2], -1, 1)) / math.pi + 0.5) * h - 0.5, 0, h - 1.001)
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - x0, y - y0
    at = lambda i, j: px[np.minimum(j, h - 1), i % w]
    k = (at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx) * (1 - fy) + (at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx) * fy
    ob.data.vertices.foreach_set("co", (co + d * (k * height)[:, None]).ravel())
    ob.data.update()
    ob.data.shade_smooth()
    return ob


def healing():
    clear()
    scene()
    circle = lambda r, n: [(r * math.sin(math.pi * i / n), -r * math.cos(math.pi * i / n)) for i in range(n + 1)]
    high = healing_relief(lathe("healing", circle(0.208, 270), 540), 0.0075)
    low = lathe("healing_low", circle(0.2135, 14), 28)
    return [[Part(high, healing_material().mat, low)]]


MODELS["pill_healing"] = (healing, [("pill/healing", 512, 0.008, (0, 0, 0), None)])
