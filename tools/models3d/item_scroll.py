"""Alchemy recipe scroll: purple silk brocade embroidered with golden feathers, on two rollers with gold caps."""


def scroll():
    clear()
    scene()
    silk = Mat("sc_silk")                       # the axis of the scroll is X
    x, y, z = silk.xyz()
    a = silk.math("ARCTAN2", z, y)
    weave = silk.motif("clouds", silk.math("MULTIPLY", x, 3.2), silk.math("MULTIPLY", a, 0.32))
    base = silk.mix(silk.math("MULTIPLY", weave, 0.45), silk.ramp(silk.noise(7, 4), [(0.3, "#1E0A22"), (0.7, "#43193F")]), "#7A3E6A")
    # feathers of gold thread, dense in the middle and thinning out to one side
    flow = silk.math("ADD", silk.math("MULTIPLY", silk.noise(5, 2, 0.6), 0.9), silk.math("MULTIPLY", x, 0.4))
    lines = silk.math("ABSOLUTE", silk.math("SINE", silk.math("MULTIPLY", silk.math("ADD", silk.math("MULTIPLY", a, 0.35), flow), 52)))
    where = silk.math("MULTIPLY", silk.range(x, -0.30, -0.12), silk.range(x, 0.19, 0.05))
    thread = silk.math("MULTIPLY", silk.range(lines, 0.55, 0.25), silk.range(silk.math("ADD", where, silk.math("MULTIPLY", silk.noise(16, 3), 0.8)), 0.75, 1.05))
    gold_c = silk.ramp(silk.noise(9, 2), [(0.3, "#C2560E"), (0.6, "#F29A22"), (0.8, "#FFD15A")])
    silk.set("Base Color", silk.mix(thread, base, gold_c))
    silk.set("Metallic", silk.math("MULTIPLY", thread, 0.7))
    silk.set("Roughness", 0.38)
    silk.set("Sheen Weight", 0.5)
    silk.bump(silk.math("ADD", silk.math("MULTIPLY", thread, 1.0), silk.math("MULTIPLY", weave, 0.4)), 0.005)
    silk.glow(silk.mix(thread, "#000000", "#FFA030"), 0.55)
    gold = metal("sc_gold", "#6E3E0C", "#D6982C", "#FFDE86", 0.18, dirt="#301A06", grain=10)
    wood = metal("sc_wood", "#1C0C0A", "#4A201A", "#7A3A2C", 0.35, dirt="#0A0404", grain=12)
    wood.set("Metallic", 0.1)
    paper = Mat("sc_paper")
    paper.set("Base Color", paper.ramp(paper.noise(20, 4), [(0.3, "#C9B083"), (0.7, "#EBD9B2")]))
    paper.set("Roughness", 0.8)

    flat = Matrix.Rotation(math.radians(90), 4, "Y")            # a lathe turned to lie along X
    parts = []

    def roller(name, offset, r, k, seg):
        m = Matrix.Translation(offset) @ flat
        half = 0.27
        body = [(0.0, -half), (r * 0.985, -half), (r, -half + 0.006), (r, half - 0.006), (r * 0.985, half), (0.0, half)]
        for profile, mat, tag, n in ((body, silk, "b", None),):
            hi, lo = lathe(name + tag, profile, 160), lathe(name + tag + "l", profile, seg)
            move(hi, m)
            move(lo, m)
            parts.append(Part(hi, mat.mat, lo))
        cap = [(r * 1.0, 0.262), (r * 1.13, 0.264), (r * 1.13, 0.284), (r * 1.02, 0.289), (r * 1.02, 0.297), (r * 1.10, 0.300), (r * 1.10, 0.314),
               (r * 0.72, 0.322), (r * 0.62, 0.330), (r * 0.62, 0.372), (r * 0.74, 0.376), (r * 0.74, 0.388), (r * 0.62, 0.392), (0.0, 0.394)]
        knob = [(r * 0.56, 0.390), (r * 0.60, 0.40), (r * 0.60, 0.425), (r * 0.48, 0.436), (0.0, 0.438)]
        for profile, mat, tag, sides in ((cap, gold, "c", seg), (knob, wood, "k", 12)):
            for s in (1, -1):
                hi, lo = lathe(f"{name}{tag}{s}", profile, 128), lathe(f"{name}{tag}{s}l", profile, sides)
                for ob in (hi, lo):
                    move(ob, m @ Matrix.Diagonal((1, 1, s, 1)))
                parts.append(Part(hi, mat.mat, lo))

    roller("big", (0, 0.0, 0.0), 0.082, 1, 20)
    roller("small", (0, 0.118, -0.028), 0.044, 1, 14)
    # the sheet running from one roller to the other, and a loose end of paper under it
    for name, pts, mat in (("sheet", [(0.030, 0.0765), (0.075, 0.050), (0.120, 0.0165)], silk), ("under", [(0.0, -0.083), (0.06, -0.084), (0.112, -0.0725)], paper)):
        for n, tag in ((24, ""), (4, "l")):
            bm = bmesh.new()
            rows = [[bm.verts.new((sx * 0.262, p[0], p[1] + d)) for sx in (-1, 1) for d in (0.002, -0.002)] for p in catmull(pts, n)]
            for a_, b_ in zip(rows, rows[1:]):
                bm.faces.new((a_[0], a_[2], b_[2], b_[0]))
                bm.faces.new((a_[3], a_[1], b_[1], b_[3]))
            ob = mesh(name + tag, bm)
            if tag:
                parts.append(Part(hi_sheet, mat.mat, ob))
            else:
                hi_sheet = ob
    # tie: a cord round the big roller with a jade bead
    jade = jade_material("sc_jade", "#0C4A33", "#2E9A68", "#9BE3BA")
    parts.append(Part(ball("bead", (0.185, -0.088, 0.0), (0.024, 0.020, 0.024), detail=5), jade.mat, faces=60))
    cord = ring("cord", (0.185, 0, 0), 0.0835, 0.0065, (1, 0, 0), 96, 10)
    parts.append(Part(cord, gold.mat, ring("cordl", (0.185, 0, 0), 0.0835, 0.0065, (1, 0, 0), 18, 4)))
    return [parts]


MODELS["scroll"] = (scroll, [("item/recipe_scroll", 1024, 0.006, (0, 0, 0), None)])
