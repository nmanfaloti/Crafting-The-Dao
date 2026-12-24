"""Bronze cauldron. Ground at z = 0 (one block under the core), about 2.75 blocks tall."""


def bronze():
    clear()
    scene()
    BELLY = [(0.0, 0.585), (0.20, 0.590), (0.44, 0.645), (0.69, 0.79), (0.88, 1.02), (0.955, 1.27), (0.92, 1.47), (0.81, 1.65)]
    SHOULDER = [(0.80, 1.65), (0.70, 1.76), (0.59, 1.865), (0.525, 1.945)]
    mouth = 0.40
    inside = [(mouth, 2.09), (0.45, 1.93), (0.66, 1.74), (0.80, 1.50), (0.84, 1.28), (0.72, 1.14), (0.0, 1.12)]

    warm, brown, deep = "#B07A45", "#76492A", "#38211A"
    iron_d, iron, iron_l = "#1C1718", "#3A3030", "#6A5C58"
    silver = "#CFC6BE"

    def soot(m, tone):
        z = m.xyz()[2]
        return m.mix(m.range(m.math("ADD", z, m.math("MULTIPLY", m.noise(4, 3), 0.35)), 1.42, 0.98, 0, 0.92), tone, "#17110E")

    belly = metal("br_belly", deep, brown, warm, 0.30, grain=2.6, extra=soot,
                  ornaments=[(lambda m: m.math("MULTIPLY", m.band("scrolls", 6, 0.93, 1.44, 0.5), 0.55), "#C08B4E", 0.55, 0.5)])
    shoulder = metal("br_shoulder", iron_d, iron, "#57494A", 0.42, grain=8,
                     ornaments=[(lambda m: m.band("scrolls", 9, 1.605, 1.90), silver, 1.6, 0.20)])
    dark = metal("br_dark", iron_d, iron, iron_l, 0.32, grain=9)
    collar = metal("br_collar", "#2A1512", "#52281F", "#7A4030", 0.38,
                   ornaments=[(lambda m: m.band("clouds", 6, 1.965, 2.085), "#8C5540", 0.6, 0.5)])
    rim = metal("br_rim", "#33241C", "#6B5038", "#A98A62", 0.24, grain=3)
    lid = metal("br_lid", "#4A4346", "#857B7A", "#B5ABA6", 0.34, grain=4,
                ornaments=[(lambda m: m.band("meander", 16, 2.345, 2.435), "#D8D0C8", 1.4, 0.2)])

    def turned_part(name, profile, mat, seg=36, n=None, hi=8):
        n = n or len(profile) * 3
        return Part(lathe(name, profile, 192, n * hi), mat.mat, lathe(name + "_low", profile, seg, n))

    body = [turned_part("belly", BELLY, belly, 40, 11)]
    step = [(0.80, 1.645), (0.825, 1.65), (0.828, 1.668), (0.80, 1.69)]
    # shoulder plate, lying over the belly with a scalloped hem
    plate_hi = lathe("plate", [(0.862, 1.60), (0.832, 1.655), (0.728, 1.765), (0.612, 1.868), (0.535, 1.955)], 288, 60)
    plate_lo = lathe("plate_low", [(0.862, 1.60), (0.832, 1.655), (0.728, 1.765), (0.612, 1.868), (0.535, 1.955)], 54, 5)
    for ob in (plate_hi, plate_lo):
        for v in ob.data.vertices:                       # hem in arches, like a collar of cloud points
            if v.co.z < 1.72:
                a = math.atan2(v.co.y, v.co.x)
                arch = abs(math.sin(a * 4.5))
                f = (1.72 - v.co.z) / 0.12
                v.co.z += f * 0.075 * (1 - arch) - 0.02 * f
                r = 1 + 0.006 * f
                v.co.x *= r
                v.co.y *= r
    body.append(Part(plate_hi, shoulder.mat, plate_lo))
    body.append(turned_part("collar", [(0.535, 1.95), (0.50, 1.965), (0.487, 2.02), (0.487, 2.09), (0.40, 2.092)], collar, 32, 5))
    body.append(Part(ring("bead1", (0, 0, 1.955), 0.522, 0.018, segments=160, sides=16), dark.mat,
                     ring("bead1l", (0, 0, 1.955), 0.522, 0.018, segments=32, sides=5)))
    body.append(turned_part("inside", inside, dark, 24, 7))

    pts = [(0.905, 0, 2.36), (0.865, 0, 2.25), (0.95, 0, 2.12), (1.085, 0, 1.99), (1.10, 0, 1.82), (1.00, 0, 1.68),
           (0.955, 0, 1.55), (0.975, 0, 1.42), (0.93, 0, 1.30)]
    handle = dragon_handle("dragon", pts, [0.072, 0.086, 0.098, 0.108, 0.096, 0.076, 0.066, 0.056, 0.034], (0.50, 0, 2.045), 0.0105, 1.45, 2)
    right = Part(handle, dark.mat, faces=1150)
    body += [right, right.at(turned(180), "dragon2")]
    loop = Part(fuse("loop", [ring("lo", (1.07, 0, 1.26), 0.085, 0.020, (0, 1, 0)),
                              sweep("lk", [(0.90, 0, 1.36), (1.0, 0, 1.385), (1.07, 0, 1.36), (1.075, 0, 1.33)], [0.03, 0.028, 0.026, 0.024], 12, 20),
                              sweep("lt", [(1.13, 0, 1.33), (1.175, 0, 1.36), (1.19, 0, 1.40)], [0.02, 0.016, 0.003], 10, 14)], 0.008, 2), dark.mat, faces=170)
    body += [loop, loop.at(turned(180), "loop2")]
    leg = Part(beast_leg("leg", (0.50, 0, 0.86), (0.66, 0, 0.0), 0.125), dark.mat, faces=480)
    leg.high.data.transform(turned(-90))
    leg.low.data.transform(turned(-90))
    body += [leg, leg.at(turned(120), "leg2"), leg.at(turned(240), "leg3")]
    studs = [Part(ball("stud", (0.925, 0, 1.12), 0.035), rim.mat, faces=20)]
    studs[0].high.data.transform(turned(30))
    studs[0].low.data.transform(turned(30))
    body += studs + [studs[0].at(turned(a), f"stud{a}") for a in (60, 120, 180, 240, 300)]

    top = [turned_part("lidrim", [(0.0, 2.10), (0.46, 2.10), (0.505, 2.105), (0.512, 2.125), (0.505, 2.14), (0.497, 2.155),
                                  (0.497, 2.275), (0.507, 2.29), (0.507, 2.312), (0.485, 2.322)], rim, 36, 12),
           turned_part("lidcone", [(0.487, 2.318), (0.44, 2.345), (0.30, 2.440), (0.215, 2.492), (0.160, 2.512), (0.150, 2.530)], lid, 36, 6),
           turned_part("lidtop", [(0.155, 2.527), (0.10, 2.545), (0.045, 2.552), (0.035, 2.575), (0.055, 2.59)], dark, 16, 5)]
    gem = lathe("gem", [(0.0, 2.565), (0.040, 2.585), (0.074, 2.645), (0.045, 2.70), (0.0, 2.765)], 6)
    gem.data.shade_flat()
    gem_low = copy(gem, "gem_low")
    top.append(Part(gem, dark.mat, gem_low))
    return body, top


MODELS["bronze"] = (bronze, [("cauldron/bronze", 2048, 0.02, (0, 0, 0), 0.5), ("cauldron/bronze_lid", 1024, 0.012, (0, 0, 2.1), 0.5)])
