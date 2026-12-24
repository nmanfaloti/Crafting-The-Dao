"""Pill casket: an open chest of dark lacquered wood framed in worked metal, a pill shining on its red cushion."""


def casket():
    clear()
    scene()
    W, D, H = 0.62, 0.44, 0.26
    panel = Mat("ca_panel")
    grain = panel.noise(5, 6, 1.2, (1, 1, 7))
    panel.set("Base Color", panel.mix(panel.range(panel.crevice(0.05), 0.8, 0.2, 0, 0.85),
                                      panel.ramp(grain, [(0.3, "#101B18"), (0.55, "#223B34"), (0.75, "#35564A")]), "#050807"))
    panel.set("Roughness", 0.28)
    panel.set("Coat Weight", 0.7)
    panel.bump(grain, 0.004)
    frame = metal("ca_frame", "#2E2A26", "#6F675C", "#B9AE9C", 0.30, dirt="#0E0C0A", grain=10)
    gold = metal("ca_gold", "#6E4210", "#CE9736", "#FFDC8A", 0.22, dirt="#33200A", grain=9)
    silk = Mat("ca_silk")
    fold = silk.noise(9, 3, 1.0)
    silk.set("Base Color", silk.mix(silk.range(silk.crevice(0.08), 0.85, 0.2, 0, 0.85),
                                    silk.ramp(fold, [(0.3, "#3C080C"), (0.6, "#7E1418"), (0.8, "#A82C28")]), "#1A0406"))
    silk.set("Roughness", 0.45)
    silk.set("Sheen Weight", 0.15)
    pearl = Mat("ca_pearl")
    p = pearl.xyz()
    v = pearl.math("ADD", pearl.math("MULTIPLY", p[2], 6.0), 0.2)
    rip = pearl.motif("ripples", pearl.around(2), v)
    pearl.set("Base Color", pearl.mix(rip, "#E9C64A", "#7A5210"))
    pearl.set("Roughness", 0.2)
    pearl.bump(pearl.math("SUBTRACT", 1, rip), 0.006)
    pearl.glow(pearl.mix(rip, "#B8901E", "#FFF0A0"), 0.9)

    parts = []

    def slab(name, size, centre, mat, bevel=0.008, matrix=None):
        hi, lo = box(name, size, bevel, centre), box(name + "l", size, 0, centre)
        if matrix:
            move(hi, matrix)
            move(lo, matrix)
        lo.data.shade_flat()
        parts.append(Part(hi, mat.mat, lo))

    z0 = -0.24
    t = 0.035
    slab("bottom", (W, D, t), (0, 0, z0 + t / 2), panel)
    for s in (-1, 1):
        slab(f"wx{s}", (t, D, H), (s * (W - t) / 2, 0, z0 + H / 2), panel)
        slab(f"wy{s}", (W, t, H), (0, s * (D - t) / 2, z0 + H / 2), panel)
        for y in (-1, 1):
            slab(f"post{s}{y}", (0.052, 0.052, H + 0.012), (s * (W / 2 - 0.022), y * (D / 2 - 0.022), z0 + H / 2), frame, 0.010)
        for zz in (0.018, H - 0.012):
            slab(f"rx{s}{zz}", (W, 0.040, 0.036), (0, s * (D / 2 - 0.014), z0 + zz), frame, 0.009)
            slab(f"ry{s}{zz}", (0.040, D, 0.036), (s * (W / 2 - 0.014), 0, z0 + zz), frame, 0.009)
        for y in (-1, 1):
            foot = Part(ball(f"foot{s}{y}", (s * (W / 2 - 0.03), y * (D / 2 - 0.03), z0 - 0.012), (0.036, 0.036, 0.028)), gold.mat, faces=40)
            parts.append(foot)
    # lid: opened behind, leaning a little past upright
    hinge = Matrix.Translation((0, D / 2 - 0.01, z0 + H + 0.012)) @ Matrix.Rotation(math.radians(-104), 4, "X")
    L = 0.10

    def lid(name, size, centre, mat, bevel=0.008):              # drawn closed, hinged at y = 0, front towards -y
        slab(name, size, centre, mat, bevel, hinge)
    lid("lt", (W, D, 0.03), (0, -D / 2, L - 0.015), panel)
    for s in (-1, 1):
        lid(f"lx{s}", (t, D, L), (s * (W - t) / 2, -D / 2, L / 2), panel)
        lid(f"ly{s}", (W, t, L), (0, -D / 2 + s * (D - t) / 2, L / 2), panel)
        for zz in (0.014, L - 0.004):
            lid(f"lrx{s}{zz}", (W, 0.038, 0.030), (0, -D / 2 + s * (D / 2 - 0.013), zz), frame, 0.008)
            lid(f"lry{s}{zz}", (0.038, D, 0.030), (s * (W / 2 - 0.013), -D / 2, zz), frame, 0.008)
        h = Part(sweep(f"hinge{s}", [(s * 0.17 - 0.05, D / 2 + 0.004, z0 + H + 0.012), (s * 0.17 + 0.05, D / 2 + 0.004, z0 + H + 0.012)],
                       [0.016, 0.016], 16, 6), gold.mat, faces=28)
        parts.append(h)
    # clasp plate, latch, gold clouds on the front
    y = -D / 2 - 0.006
    slab("plate", (0.13, 0.014, 0.12), (0, y, z0 + H - 0.075), gold, 0.006)
    clasp = fuse("clasp", [sweep("cl", [(0, y - 0.012, z0 + H - 0.03), (0, y - 0.030, z0 + H - 0.07), (0, y - 0.016, z0 + H - 0.125)], [0.017, 0.016, 0.010], 14, 24),
                           ball("cb", (0, y - 0.018, z0 + H - 0.030), (0.026, 0.014, 0.020))], 0.0045, 2)
    parts.append(Part(clasp, frame.mat, faces=90))
    vine = []
    for s in (-1, 1):
        for x, z, r, f, a in ((0.135, 0.115, 0.042, 1, 3.6), (0.215, 0.145, 0.032, -1, 2.4), (0.200, 0.080, 0.028, 1, 1.0)):
            vine.append(curl("v", s * x, y + 0.002, z0 + z, r, 1.3, 0.0085, f * s, a if s > 0 else math.pi - a))
        vine.append(sweep("vs", [(s * 0.075, y + 0.002, z0 + 0.10), (s * 0.12, y, z0 + 0.075), (s * 0.18, y, z0 + 0.105), (s * 0.255, y + 0.002, z0 + 0.10)],
                          [0.006, 0.009, 0.009, 0.003], 10, 30))
    parts.append(Part(fuse("vine", vine, 0.0042, 1), gold.mat, faces=360))
    # cushion with folds gathered round the pill
    def pillow(n, m):
        bm = bmesh.new()
        grid = []
        for i in range(n + 1):
            row = []
            for j in range(m + 1):
                x, yy = (i / n - 0.5) * (W - 0.07), (j / m - 0.5) * (D - 0.07)
                r = math.hypot(x, yy * 1.2)
                a = math.atan2(yy, x)
                edge = min(1, (0.5 - abs(i / n - 0.5)) * 7) * min(1, (0.5 - abs(j / m - 0.5)) * 7)
                z = 0.055 * math.sqrt(edge) - 0.075 * math.exp(-(r / 0.10) ** 2)
                z += 0.011 * math.sin(a * 13 + 2 * math.sin(a * 3)) * min(1, r / 0.08) * edge
                row.append(bm.verts.new((x, yy, z0 + 0.145 + z)))
            grid.append(row)
        for i in range(n):
            for j in range(m):
                bm.faces.new((grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1]))
        return bm
    parts.append(Part(mesh("pillow", pillow(150, 110)), silk.mat, mesh("pillowl", pillow(16, 12))))
    parts.append(Part(ball("pearl", (0, 0, 0), (0.088, 0.088, 0.100), detail=6), pearl.mat, lathe("pearll", [(0, -0.1), (0.044, -0.0866), (0.0762, -0.05), (0.088, 0), (0.0762, 0.05), (0.044, 0.0866), (0, 0.1)], 16)))
    for ob in (parts[-1].high, parts[-1].low):
        ob.data.transform(Matrix.Translation((0, 0, z0 + 0.235)))
    return [parts]


MODELS["casket"] = (casket, [("item/pill_casket", 1024, 0.006, (0, 0, 0), None)])
