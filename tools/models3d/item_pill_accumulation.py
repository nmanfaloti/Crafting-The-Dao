"""Accumulation pill: an egg of turquoise mother-of-pearl, wound Qi in layers: overlapping shells of concentric
circles whose furrows hold a pale gold light."""

ACCUMULATION_STEP = 0.175                      # radians between two circles
# centre of each shell (longitude from the front, latitude, in degrees) and number of circles; the first ones lie on top
ACCUMULATION_SHELLS = [(12, -16, 4), (-42, 32, 5), (56, 36, 5), (-66, -32, 5), (90, -24, 5), (28, -74, 5), (150, 28, 5),
                       (-122, 8, 5), (152, -34, 5), (-10, 84, 5), (-140, 62, 6), (-150, -60, 6), (100, 60, 6)]


def accumulation_shape(dirs):
    """An egg, the narrow end up."""
    z = dirs[:, 2:]
    return dirs * 0.2 * (1 + 0.13 * z * z + 0.035 * z * (z * z - 1.6))


def accumulation_layers(dirs):
    """Height, furrow mask, heart of the shells and edge shadow of every direction."""
    height, line = np.zeros(len(dirs)), np.zeros(len(dirs))
    heart, open_ = np.zeros(len(dirs)), np.ones(len(dirs))
    free = np.ones(len(dirs), bool)
    for lon, lat, circles in ACCUMULATION_SHELLS:
        a, b = math.radians(lon - 90), math.radians(lat)
        centre = np.array([math.cos(a) * math.cos(b), math.sin(a) * math.cos(b), math.sin(b)])
        far = np.arccos(np.clip(dirs @ centre, -1, 1))
        last = ACCUMULATION_STEP * (circles - 0.5)                 # the outer furrow, where the shell ends
        rim = last + ACCUMULATION_STEP * 0.16
        turn = far / ACCUMULATION_STEP + 0.5                       # a furrow at each half step, a pearl in the middle
        gap = np.abs(turn - np.round(turn)) * 2
        gap = np.where(far < ACCUMULATION_STEP * 0.3, 1, gap)
        fold = np.sqrt(np.clip(1 - (1 - np.clip((gap - 0.12) / 0.88, 0, 1)) ** 2, 0, 1)) * (far < last)
        inside = free & (far <= rim)
        low = open_[inside]                                        # sinks under the shells already laid
        line[inside] = (1 - pill_step(gap[inside], 0.12, 0.32)) * low
        height[inside] = (0.0075 * fold + 0.006 * np.clip(1 - far / last, 0, 1))[inside] * low
        heart[inside] = np.clip(1 - far / last, 0, 1)[inside]
        free &= ~inside
        open_ = np.where(free, open_ * pill_step(far - rim, 0, 0.07), open_)
    shade = 1 - open_
    return height, line, heart, shade


def accumulation_material():
    m = Mat("accumulation_nacre")
    line, heart, shade = (pill_mask(m, "accumulation_" + k) for k in ("line", "heart", "shade"))
    tone = m.ramp(m.noise(6, 4, 1.4), [(0.30, "#033F62"), (0.45, "#07788F"), (0.58, "#1FB6B2"), (0.76, "#74EBDC")])
    sheen = m.ramp(m.noise(9, 3, 3.0), [(0.38, "#1F8FE0"), (0.48, "#3FE0C0"), (0.57, "#B58CF0"), (0.68, "#FFC4DC")])
    tone = m.mix(0.38, tone, sheen)
    tone = m.mix(m.range(heart, 0.0, 0.9, 0.45, 0.0), tone, "#04405C")
    tone = m.mix(m.math("MULTIPLY", shade, 0.85), tone, "#02222F")
    tone = m.mix(line, tone, "#F7D680")
    m.set("Base Color", tone)
    m.set("Metallic", 0.6)
    m.set("Roughness", 0.15)
    m.set("Coat Weight", 0.3)
    m.set("Coat Roughness", 0.04)
    inner = m.mix(m.range(heart, 0.35, 1.0), "#000000", "#0C5A5E")
    m.glow(m.mix(line, inner, "#FFCB5E"), 0.75)
    return m


def accumulation():
    clear()
    scene()
    dirs, quads = pill_ball(158)
    height, line, heart, shade = accumulation_layers(dirs)
    points = accumulation_shape(dirs) + dirs * height[:, None]
    high = pill_mesh("accumulation", points, quads, accumulation_line=line, accumulation_heart=heart, accumulation_shade=shade)
    dirs, quads = pill_ball(9)
    low = pill_mesh("accumulation_low", accumulation_shape(dirs) * 1.035, quads)
    return [[Part(high, accumulation_material().mat, low)]]


MODELS["pill_accumulation"] = (accumulation, [("pill/accumulation", 512, 0.014, (0, 0, 0), None)])
