"""The blocks a cauldron is built from, before the structure is formed, and the clay cauldron. Each fits in one
block standing on z = 0, and is exported as a block model (name "block/<block id>")."""


def turned_piece(name, profile, mat, seg=28, n=None, ripple=None):
    n = n or len(profile) * 2
    return Part(lathe(name, profile, 192, n * 8, ripple), mat.mat, lathe(name + "_low", profile, seg, n, ripple))


def piece_materials(kind):
    """(body, trim) of each cauldron."""
    if kind == "bronze":
        return (metal("pc_br", "#38211A", "#76492A", "#B07A45", 0.30, grain=3,
                      ornaments=[(lambda m: m.band("scrolls", 4, 0.16, 0.72, 0.5), "#C08B4E", 0.9, 0.3)]),
                metal("pc_brt", "#1C1718", "#3A3030", "#6A5C58", 0.32, grain=9))
    if kind == "jade":
        return (jade_material("pc_jd", "#07382A", "#1C7A50", "#5FC08C", [(lambda m: m.band("scrolls", 4, 0.16, 0.72, 0.5), 1.6, True)]),
                metal("pc_jdt", "#7A4A12", "#D39A3A", "#FFDC8A", 0.22, dirt="#33200A", grain=5))
    red = metal("pc_dr", "#360406", "#8A0E0E", "#C41E16", 0.24, dirt="#140203", grain=3,
                ornaments=[(lambda m: m.band("scrolls", 4, 0.16, 0.72, 0.5), "#D0912E", 1.6, 0.2)])
    red.set("Metallic", 0.55)
    return red, metal("pc_drt", "#6E4210", "#D0912E", "#FFD67A", 0.24, dirt="#3A1C06", grain=5)


def core_block(kind):
    def build():
        clear()
        scene()
        body, trim = piece_materials(kind)
        return [[turned_piece("bowl", [(0.0, 0.03), (0.20, 0.035), (0.36, 0.12), (0.455, 0.30), (0.46, 0.50), (0.42, 0.70), (0.39, 0.80)], body, 30, 11),
                 turned_piece("lip", [(0.385, 0.79), (0.435, 0.80), (0.445, 0.835), (0.43, 0.87), (0.36, 0.872)], trim, 30, 7),
                 turned_piece("in", [(0.36, 0.872), (0.345, 0.78), (0.385, 0.55), (0.37, 0.32), (0.26, 0.20), (0.0, 0.18)], trim, 24, 8),
                 Part(ring("foot", (0, 0, 0.02), 0.22, 0.03, segments=96), trim.mat, ring("footl", (0, 0, 0.02), 0.22, 0.03, segments=20, sides=4))]]
    return build


def drum_block(kind):
    def build():
        clear()
        scene()
        body, trim = piece_materials(kind)
        parts = [turned_piece("drum", [(0.44, 0.10), (0.465, 0.25), (0.47, 0.50), (0.465, 0.75), (0.44, 0.90)], body, 30, 7)]
        for i, z in enumerate((0.0, 0.89)):
            parts.append(turned_piece(f"rim{i}", [(0.0, z), (0.455, z), (0.485, z + 0.02), (0.485, z + 0.09), (0.455, z + 0.11), (0.0, z + 0.11)], trim, 30, 9))
        return [parts]
    return build


def leg_block(kind):
    def build():
        clear()
        scene()
        _, trim = piece_materials(kind)
        leg = beast_leg("leg", (-0.02, 0, 0.84), (0.08, 0, 0.0), 0.155, mask=kind != "bronze", voxel=0.012)
        move(leg, turned(-90))
        return [[Part(leg, trim.mat, faces=900),
                 turned_piece("seat", [(0.0, 0.88), (0.24, 0.885), (0.27, 0.91), (0.27, 0.965), (0.24, 0.99), (0.0, 0.995)], trim, 24, 8)]]
    return build


def lid_block(source):
    """The real lid of the cauldron; made small enough to be carried once baked."""
    return lambda: [source()[1]]


def base_block():
    clear()
    scene()
    red = metal("bs_red", "#360406", "#8A0E0E", "#C41E16", 0.3, dirt="#140203", grain=4)
    red.set("Metallic", 0.45)
    gold = metal("bs_gold", "#6E4210", "#D0912E", "#FFD67A", 0.24, dirt="#3A1C06", grain=5)
    parts = [Part(box("tile", (0.94, 0.94, 0.94), 0.02, (0, 0, 0.5)), red.mat, box("tilel", (0.94, 0.94, 0.94), 0, (0, 0, 0.5)))]
    low = []
    for axis in range(3):
        for s in (-1, 1):
            for t in (-1, 1):
                size, at = [0.09] * 3, [0.0, 0.0, 0.5]
                size[axis] = 1.0
                others = [a for a in range(3) if a != axis]
                at[others[0]] += s * 0.455
                at[others[1]] += t * 0.455
                parts.append(Part(box(f"b{axis}{s}{t}", size, 0.018, at), gold.mat, box(f"b{axis}{s}{t}l", size, 0, at)))
    for i, turn_ in enumerate([turned(a) for a in (0, 90, 180, 270)] + [Matrix.Translation((0, 0, 0.5)) @ Matrix.Rotation(math.radians(-90), 4, "Y") @ Matrix.Translation((0, 0, -0.5))]):
        o = [curl("c", 0.13, 0, 0.5 + 0.10, 0.10, 1.4, 0.020, 1, 3.3), curl("c", -0.13, 0, 0.5 + 0.10, 0.10, 1.4, 0.020, -1, -0.2),
             curl("c", 0.13, 0, 0.5 - 0.10, 0.10, 1.4, 0.020, -1, -3.3), curl("c", -0.13, 0, 0.5 - 0.10, 0.10, 1.4, 0.020, 1, 0.2),
             ball("c", (0, 0, 0.5), (0.06, 0.03, 0.06))]
        knot = fuse(f"knot{i}", o, 0.009, 1)
        move(knot, turn_ @ Matrix.Translation((0.475, 0, 0)) @ turned(90))
        parts.append(Part(knot, gold.mat, faces=150))
    return [parts]


def clay():
    clear()
    scene()
    m = Mat("clay")
    tone = m.ramp(m.noise(4, 6, 0.8), [(0.3, "#5A2E1C"), (0.5, "#8C4C2E"), (0.72, "#B8714A")])
    z = m.xyz()[2]
    lines = m.math("SINE", m.math("MULTIPLY", m.math("ADD", z, m.math("MULTIPLY", m.noise(3, 2), 0.02)), 190))
    speck = m.noise(60, 2)
    cord = m.band("clouds", 4, 0.40, 0.62)
    tone = m.mix(m.range(speck, 0.62, 0.72, 0, 0.6), tone, "#3A1C10")
    tone = m.mix(m.math("MULTIPLY", cord, 0.8), tone, "#4A2212")
    tone = m.mix(m.range(m.math("ADD", z, m.math("MULTIPLY", m.noise(5, 3), 0.25)), 0.32, 0.10, 0, 0.85), tone, "#1A100C")
    tone = m.mix(m.range(m.crevice(0.10, 1.4), 0.8, 0.2, 0, 0.85), tone, "#140A06")
    m.set("Base Color", tone)
    m.set("Roughness", 0.62)
    m.set("Coat Weight", 0.25)
    m.set("Coat Roughness", 0.35)
    m.bump(m.math("ADD", m.math("MULTIPLY", lines, 0.10), m.math("ADD", m.math("MULTIPLY", speck, 0.3), m.math("MULTIPLY", cord, -0.9))), 0.008)
    parts = [turned_piece("pot", [(0.0, 0.10), (0.18, 0.105), (0.34, 0.18), (0.44, 0.33), (0.455, 0.48), (0.42, 0.64), (0.37, 0.74), (0.355, 0.78)], m, 28, 11),
             turned_piece("lip", [(0.35, 0.77), (0.40, 0.785), (0.42, 0.82), (0.405, 0.855), (0.36, 0.865), (0.335, 0.85)], m, 28, 8),
             turned_piece("in", [(0.335, 0.85), (0.325, 0.76), (0.385, 0.56), (0.385, 0.40), (0.30, 0.25), (0.0, 0.215)], m, 22, 8)]
    foot = Part(sweep("foot", [(0.24, 0, 0.17), (0.31, 0, 0.09), (0.335, 0, 0.0)], [0.075, 0.06, 0.045], 20, 24), m.mat, faces=70)
    parts += [foot] + [foot.at(turned(a), f"foot{a}") for a in (120, 240)]
    ear = Part(sweep("ear", [(0.42, 0, 0.62), (0.485, 0, 0.60), (0.49, 0, 0.52), (0.445, 0, 0.46)], [0.032, 0.026, 0.026, 0.034], 16, 30), m.mat, faces=80)
    ear.high.data.transform(turned(60))
    ear.low.data.transform(turned(60))
    parts += [ear, ear.at(turned(180), "ear2")]
    return [parts]


def _block(name, build, size=256, extrusion=0.012, height=0, scale=1):
    MODELS[name] = (build, [("block/" + name, size, extrusion, (0, 0, height), None, scale)])


_block("alchemy_cauldron", clay, size=512)
_block("bronze_cauldron", core_block("bronze"))
_block("bronze_cauldron_leg", leg_block("bronze"))
_block("jade_cauldron", core_block("jade"))
_block("jade_cauldron_leg", leg_block("jade"))
_block("jade_cauldron_wall", drum_block("jade"))
_block("dragon_cauldron", core_block("dragon"))
_block("dragon_cauldron_wall", drum_block("dragon"))
_block("dragon_cauldron_base", base_block)
_block("bronze_cauldron_lid", lid_block(bronze), height=2.10, scale=0.90)
_block("jade_cauldron_lid", lid_block(jade), height=1.835, scale=0.52)
_block("dragon_cauldron_lid", lid_block(dragon), height=2.58, scale=0.30)
