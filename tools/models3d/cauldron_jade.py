"""Jade cauldron: an open bowl of green jade carved with clouds, held in gold, on lion legs.
Ground at z = 0; about 2.4 blocks wide and 2.4 tall."""


def jade_material(name, deep, mid, pale, ornaments=(), gold="#E3B04B"):
    """Polished jade: cloudy depths, pale veins, carved relief, gold inlay."""
    m = Mat(name)
    tone = m.ramp(m.noise(2.2, 7, 1.6), [(0.30, deep), (0.50, mid), (0.72, pale)])
    veins = m.math("MULTIPLY", m.cracks(1.7, 0.03), m.range(m.noise(3, 3), 0.45, 0.65))
    tone = m.mix(m.math("MULTIPLY", veins, 0.55), tone, "#EAF7E4")
    height, metallic = m.math("MULTIPLY", m.noise(18, 3), 0.05), 0.0
    for mask, raised, inlay in ornaments:
        k = mask(m)
        rim = m.math("MULTIPLY", m.range(k, 0.02, 0.4), m.range(k, 0.9, 0.5))
        tone = m.mix(m.math("MULTIPLY", rim, 0.7), m.mix(k, tone, gold) if inlay else m.mix(m.math("MULTIPLY", k, 0.4), tone, pale), deep)
        height = m.math("ADD", height, m.math("MULTIPLY", k, raised))
        if inlay:
            metallic = m.math("MAXIMUM", metallic, k)
    m.bump(height, 0.02)
    tone = m.mix(m.range(m.crevice(0.12, 1.4), 0.8, 0.2, 0, 0.8), tone, "#04160E")
    m.set("Base Color", tone)
    m.set("Metallic", metallic)
    m.set("Roughness", 0.26)
    m.set("Subsurface Weight", 0.25)
    m.set("Subsurface Radius", (0.05, 0.12, 0.06))
    m.set("Subsurface Scale", 0.4)
    m.set("Coat Weight", 0.12)
    m.set("Coat Roughness", 0.2)
    return m


def jade():
    clear()
    scene()
    deep, mid, pale = "#07382A", "#1C7A50", "#5FC08C"
    plain = jade_material("jd_plain", deep, mid, pale)
    belly = jade_material("jd_belly", deep, mid, pale, [(lambda m: m.band("scrolls", 8, 0.98, 1.50), 2.0, False)])
    lid = jade_material("jd_lid", deep, mid, pale, [(lambda m: m.band("scrolls", 8, 1.90, 2.10), 1.8, True)])
    gold = metal("jd_gold", "#7A4A12", "#D39A3A", "#FFDC8A", 0.22, dirt="#33200A", grain=3)
    key = metal("jd_key", "#7A4A12", "#D39A3A", "#FFDC8A", 0.24, dirt="#33200A", grain=3,
                ornaments=[(lambda m: m.band("meander", 24, 1.655, 1.775), "#FFE8AE", 1.5, 0.16)])

    def turned_part(name, profile, mat, seg=48, n=None, hi=8, ripple=None):
        n = n or len(profile) * 3
        return Part(lathe(name, profile, 256, n * hi, ripple), mat.mat, lathe(name + "_low", profile, seg, n, ripple))

    lobes = lambda a, t: 1 + 0.012 * math.cos(a * 8) * math.sin(math.pi * min(1, t * 1.2))
    body = [
        turned_part("belly", [(0.0, 0.62), (0.30, 0.625), (0.62, 0.70), (0.86, 0.88), (0.965, 1.12), (0.95, 1.36), (0.87, 1.54), (0.83, 1.62)],
                    belly, 48, 11, ripple=lobes),
        turned_part("rim", [(0.82, 1.60), (0.90, 1.61), (0.925, 1.635), (0.90, 1.655), (0.90, 1.775), (0.93, 1.795), (0.925, 1.825), (0.80, 1.83)], key, 40, 9),
        turned_part("inside", [(0.80, 1.83), (0.77, 1.70), (0.78, 1.55), (0.85, 1.32), (0.80, 1.18), (0.0, 1.13)], plain, 24, 6),
        Part(ring("belt", (0, 0, 0.93), 0.905, 0.022, segments=200, sides=16), gold.mat, ring("beltl", (0, 0, 0.93), 0.905, 0.022, segments=36, sides=5)),
    ]
    leg = Part(beast_leg("leg", (0.60, 0, 0.86), (0.74, 0, 0.0), 0.115, mask=True, voxel=0.0125), gold.mat, faces=560)
    for ob in (leg.high, leg.low):
        ob.data.transform(turned(45))
    body += [leg] + [leg.at(turned(a), f"leg{a}") for a in (90, 180, 270)]
    face = Part(lion_mask("lion", 1.0, True, 0.0095), gold.mat, faces=480)
    for ob in (face.high, face.low):
        ob.data.transform(Matrix.Translation((0.90, 0, 1.40)))
    body += [face] + [face.at(turned(a), f"lion{a}") for a in (90, 180, 270)]
    top = [
        turned_part("lidrim", [(0.0, 1.835), (0.86, 1.835), (0.90, 1.84), (0.91, 1.86), (0.885, 1.88), (0.85, 1.885)], gold, 40, 7),
        turned_part("lid", [(0.86, 1.87), (0.80, 1.955), (0.66, 2.045), (0.45, 2.11), (0.24, 2.145)], lid, 40, 7),
    ]
    petals = []
    for row, (n, r, tall, z) in enumerate(((8, 0.20, 0.17, 2.13), (8, 0.13, 0.23, 2.14))):   # lotus knob
        for i in range(n):
            a = 2 * math.pi * (i + row * 0.5) / n
            d, s = Vector((math.cos(a), math.sin(a), 0)), 1.0
            petals.append(sweep("pt", [d * r * 0.35 + Vector((0, 0, z)), d * r * 1.05 + Vector((0, 0, z + tall * 0.30)),
                                       d * r * 0.98 + Vector((0, 0, z + tall * 0.72)), d * r * 0.70 + Vector((0, 0, z + tall))],
                                [0.030, 0.052, 0.038, 0.002], 14, 24, 1.0))
    petals.append(ball("core", (0, 0, 2.20), (0.13, 0.13, 0.10)))
    top.append(Part(fuse("lotus", petals, 0.0085, 2), gold.mat, faces=620))
    top.append(Part(ball("pearl", (0, 0, 2.34), 0.075, detail=5), plain.mat, ball("pearll", (0, 0, 2.34), 0.075, detail=2)))
    return body, top


MODELS["jade"] = (jade, [("cauldron/jade", 2048, 0.02, (0, 0, 0), 0.5), ("cauldron/jade_lid", 1024, 0.012, (0, 0, 1.835), 0.5)])
