"""Jade vial: a tall amphora of deep green glazed jade, gold at the foot and neck. Spirit fire comes out of it in game."""


def vial():
    clear()
    scene()
    glaze = jade_material("vi_glaze", "#031208", "#08301A", "#1E6A38",
                          [(lambda m: m.math("MULTIPLY", m.band("scrolls", 3, -0.13, 0.13), 0.8), 1.0, True)], gold="#C9A24A")
    glaze.set("Roughness", 0.16)
    glaze.set("Coat Weight", 0.3)
    glaze.set("Coat Roughness", 0.1)
    gold = metal("vi_gold", "#6E4210", "#CE9736", "#FFDC8A", 0.2, dirt="#33200A", grain=9)
    body = [(0.0, -0.375), (0.075, -0.375), (0.082, -0.35), (0.072, -0.32), (0.100, -0.22), (0.145, -0.08), (0.172, 0.05),
            (0.165, 0.14), (0.122, 0.205), (0.072, 0.245), (0.056, 0.285), (0.060, 0.33), (0.080, 0.352), (0.074, 0.362),
            (0.052, 0.355), (0.045, 0.31), (0.045, 0.25), (0.0, 0.24)]
    parts = [Part(lathe("vi", body, 128, 160), glaze.mat, lathe("vi_low", body, 22, 24))]
    for i, (z, r, t) in enumerate(((-0.318, 0.076, 0.009), (0.246, 0.074, 0.010), (0.268, 0.064, 0.006))):
        parts.append(Part(ring(f"vr{i}", (0, 0, z), r, t, segments=96, sides=14), gold.mat, ring(f"vr{i}l", (0, 0, z), r, t, segments=20, sides=4)))
    # two small ruyi handles on the shoulder
    ear = Part(fuse("ear", [sweep("e", [(0.062, 0, 0.30), (0.115, 0, 0.325), (0.150, 0, 0.27), (0.142, 0, 0.19)], [0.011, 0.012, 0.012, 0.010], 12, 40),
                            curl("c", 0.158, 0, 0.285, 0.026, 1.2, 0.008, 1, 3.4)], 0.004, 2), gold.mat, faces=110)
    parts += [ear, ear.at(turned(180), "ear2")]
    return [parts]


MODELS["vial"] = (vial, [("item/jade_vial", 512, 0.008, (0, 0, 0), None)])
