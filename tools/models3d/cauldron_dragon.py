"""Dragon cauldron: a wide red-lacquered bowl under gold clouds, on lion legs, with phoenixes on the lid.
Ground at z = 0. Built at its real size: about 4.6 blocks wide and 3.6 tall."""


def dragon():
    clear()
    scene()
    gold_d, gold_m, gold_l = "#6E4210", "#D0912E", "#FFD67A"
    red_d, red_m, red_l = "#360406", "#8A0E0E", "#C41E16"
    gold = metal("dr_gold", gold_d, gold_m, gold_l, 0.24, dirt="#3A1C06", grain=2.2)
    key = metal("dr_key", gold_d, gold_m, gold_l, 0.26, dirt="#3A1C06", grain=2.2,
                ornaments=[(lambda m: m.band("meander", 34, 2.30, 2.52), "#FFE09A", 1.6, 0.18)])
    cloudy = metal("dr_cloudy", gold_d, gold_m, gold_l, 0.26, dirt="#3A1C06", grain=2.2,
                   ornaments=[(lambda m: m.band("scrolls", 14, 2.62, 3.02), "#FFE09A", 1.6, 0.18)])
    lacquer = metal("dr_red", red_d, red_m, red_l, 0.22, dirt="#140203", grain=1.6,
                    ornaments=[(lambda m: m.band("scrolls", 12, 1.31, 2.00), gold_m, 2.2, 0.20)])
    lacquer.set("Metallic", 0.55)
    under = metal("dr_under", "#2A0606", "#6B1010", "#8E1C16", 0.30, dirt="#0C0202", grain=2.0)
    under.set("Metallic", 0.45)

    def turned_part(name, profile, mat, seg=64, n=None, hi=8):
        n = n or len(profile) * 3
        return Part(lathe(name, profile, 256, n * hi), mat.mat, lathe(name + "_low", profile, seg, n))

    body = [
        turned_part("under", [(0.0, 0.78), (0.35, 0.79), (0.85, 0.86), (1.30, 1.02), (1.60, 1.26)], under, 48, 6),
        turned_part("belt", [(1.58, 1.23), (1.68, 1.235), (1.71, 1.28), (1.69, 1.33), (1.63, 1.345)], gold, 48, 5),
        turned_part("belly", [(1.63, 1.32), (1.735, 1.50), (1.765, 1.68), (1.72, 1.86), (1.60, 2.02)], lacquer, 48, 6),
        turned_part("shoulder", [(1.62, 1.985), (1.70, 2.00), (1.715, 2.045), (1.67, 2.085), (1.56, 2.11), (1.50, 2.17), (1.50, 2.24)], gold, 48, 8),
        turned_part("neck", [(1.50, 2.235), (1.60, 2.25), (1.63, 2.29), (1.615, 2.31), (1.615, 2.51), (1.635, 2.53), (1.60, 2.57), (1.46, 2.575)], key, 48, 9),
        turned_part("inside", [(1.46, 2.575), (1.42, 2.45), (1.40, 2.20), (1.55, 1.85), (1.55, 1.55), (1.30, 1.28), (0.0, 1.20)], gold, 28, 7),
    ]
    hem = lathe("hem", [(1.80, 1.86), (1.79, 1.93), (1.70, 2.03), (1.60, 2.08)], 320, 40)
    hem_low = lathe("hem_low", [(1.80, 1.86), (1.79, 1.93), (1.70, 2.03), (1.60, 2.08)], 72, 4)
    for ob in (hem, hem_low):                                 # gold collar with pointed cloud lobes
        for v in ob.data.vertices:
            if v.co.z < 2.0:
                a = math.atan2(v.co.y, v.co.x)
                f = (2.0 - v.co.z) / 0.14
                v.co.z += f * (0.10 * abs(math.sin(a * 6)) ** 0.7 - 0.05)
    body.append(Part(hem, gold.mat, hem_low))

    leg = Part(beast_leg("leg", (1.16, 0, 1.12), (1.36, 0, 0.0), 0.185, mask=True, voxel=0.018), gold.mat, faces=620)
    for ob in (leg.high, leg.low):
        ob.data.transform(turned(45))
    body += [leg] + [leg.at(turned(a), f"leg{a}") for a in (90, 180, 270)]
    face = Part(lion_mask("lion", 1.75, True, 0.015), gold.mat, faces=520)
    for ob in (face.high, face.low):
        ob.data.transform(Matrix.Translation((1.72, 0, 1.95)))
    body += [face] + [face.at(turned(a), f"lion{a}") for a in (90, 180, 270)]

    top = [
        turned_part("lidrim", [(0.0, 2.58), (1.50, 2.58), (1.57, 2.585), (1.59, 2.61), (1.56, 2.635), (1.50, 2.645)], gold, 48, 7),
        turned_part("lid", [(1.51, 2.62), (1.42, 2.72), (1.22, 2.84), (0.92, 2.95), (0.60, 3.02)], cloudy, 48, 6),
        turned_part("cap", [(0.62, 3.00), (0.64, 3.03), (0.60, 3.07), (0.46, 3.10), (0.36, 3.16), (0.38, 3.20), (0.30, 3.23), (0.0, 3.235)], gold, 28, 9),
    ]
    crest = Part(flame_crest("crest", 0.62, 0.30, 9, 0.014), gold.mat, faces=600)
    for ob in (crest.high, crest.low):
        ob.data.transform(Matrix.Translation((0, 0, 3.17)))
    top.append(crest)
    bird = Part(phoenix("bird", 1.75, 0.016), gold.mat, faces=480)
    for ob in (bird.high, bird.low):
        ob.data.transform(turned(45) @ Matrix.Translation((1.16, 0, 2.80)))
    top += [bird] + [bird.at(turned(a), f"bird{a}") for a in (90, 180, 270)]
    return body, top


MODELS["dragon"] = (dragon, [("cauldron/dragon", 2048, 0.03, (0, 0, 0), 0.5), ("cauldron/dragon_lid", 1024, 0.018, (0, 0, 2.58), 0.5)])
