# Les six îlots de l'anneau intérieur : maisons de 1 à 3 niveaux en L ou en U, pavillons, serre, tournées vers leur cour.
MURS = {"A": WALL, "B": "mud_bricks", "C": WALL, "D": "deepslate_bricks", "E": "stripped_spruce_wood", "F": "polished_blackstone_bricks", "G": WALL, "H": "mud_bricks"}
def batir(b, titre=()):
    il, nom, x0, z0, x1, z1, t, n = b; y = niv(b); cx, cz = (x0 + x1) // 2, (z0 + z1) // 2 + CZ; hx, hz = (x1 - x0) // 2, (z1 - z0) // 2; B, Dv = (hx, hz) if t % 2 == 0 else (hz, hx)
    s = Sub(cx, y, cz, t); mur = MURS[il]; verre = nom == "serre"; ouvert = n == 0; n = max(1, n)
    s.box(-B, 1, -Dv, B, 5 * n + 6, Dv, None)
    for u in range(-B - 1, B + 2):
        for v in range(-Dv - 1, Dv + 2):
            p, q = s.xz(u, v); OCC1.add((cx + p, cz + q)); dedans = abs(u) <= B and abs(v) <= Dv
            if dedans: s.put(u, 1, v, "polished_andesite" if ouvert and il != "E" else "deepslate_tiles" if il == "D" else "spruce_planks" if il in "AE" else "dark_oak_planks")
            if dedans and s.get(u, 0, v) is None and (abs(u) == B or abs(v) == Dv) and (u + B) % 4 in (0,) + (() if B % 2 == 0 else (2,)) and (v + Dv) % 4 in (0,) + (() if Dv % 2 == 0 else (2,)):
                c = 0
                while c > -24 and s.get(u, c, v) in (None, "short_grass", "fern"): s.put(u, c, v, RED, axis="y"); c -= 1
            if not dedans and False: pass
            elif dedans: pass
            elif s.get(u, 1, v) is None and s.get(u, 0, v) and s.get(u, 0, v) != "water": s.put(u, 1, v, "stone_brick_slab", **SL)
    for k in range(n):
        b_, d_, f = B - min(k, 1), Dv - min(k, 1), 1 + 5 * k
        for u in range(-b_, b_ + 1):
            for v in range(-d_, d_ + 1):
                if max(abs(u) - b_, abs(v) - d_) < 0: s.put(u, f + 5, v, "dark_oak_planks") if not (verre or ouvert) else None; continue
                long_, w_, coin = (u, b_, abs(v) == d_) if abs(v) == d_ else (v, d_, False), 0, abs(u) == b_ and abs(v) == d_
                e, m_ = long_[0], long_[1]; pot = coin or (e + m_) % 4 == 0 and m_ - abs(e) >= 2
                for c in range(1, 6):
                    p = f + c
                    if c == 5: s.put(u, p, v, "dark_oak_planks"); continue
                    if pot: s.put(u, p, v, RED, axis="y"); continue
                    if ouvert: s.put(u, p, v, "dark_oak_fence", waterlogged="false") if c == 1 and not (v == -d_ and abs(u) <= 1 or v == d_ and abs(u) <= 1 and nom != "kiosque sur l'eau") or c == 4 else None; continue
                    if k == 0 and v == -d_ and abs(u) <= 1 and c <= 3: continue
                    fen = c in (2, 3) and m_ - abs(e) >= 1 and ((e + m_) % 4 == 2 or k or v == -d_)
                    s.put(u, p, v, "glass" if verre and c > 1 else "dark_oak_fence" if fen else "stone_bricks" if c == 1 and not k else mur, **({"waterlogged": "false"} if fen and not (verre and c > 1) else {"axis": "y"} if mur.endswith("_wood") and not (c == 1 and not k) and not verre else {}))
        if ouvert or verre: [s.put(u, f + 5, v, "dark_oak_planks") for u in range(-b_, b_ + 1) for v in range(-d_, d_ + 1) if (u + b_) % 4 == 0]
        top = f + 5
        if k < n - 1: D.roof(s, -b_ - 2, -d_ - 2, b_ + 2, d_ + 2, top, 3, hole=(-B + 1, -Dv + 1, B - 1, Dv - 1), lift=2, reach=4); s.box(-B + 1, top + 1, -Dv + 1, B - 1, top + 5, Dv - 1, None)
        else:
            D.roof(s, -b_ - 2, -d_ - 2, b_ + 2, d_ + 2, top, min(b_, d_) + (5 if n < 3 else 7), 3 if max(b_, d_) > min(b_, d_) + 1 else None, lift=3, reach=4)
            raccord(s, [(u, v) for u in range(-b_, b_ + 1) for v in range(-d_, d_ + 1) if max(abs(u) - b_, abs(v) - d_) == 0], top + 1)
        lu = 0 if ouvert or b_ < 5 else b_ // 2
        for u in {lu, -lu}: s.put(u, f + 4, -1 if d_ > 2 else 0, MOD + "palace_lantern", facing="south"); s.put(u, f + 5, -1 if d_ > 2 else 0, "dark_oak_planks")
        if k == 0: s.box(-B + 1, 2, -Dv + 1, B - 1, 5 if ouvert or verre else 4, Dv - 1, None) if False else None
    for k in range(n - 1): D.spirale(s, B - 3 if k == 0 else 4 - B, Dv - 3, 2 + 5 * k, 6 + 5 * k)
    for u in (-1, 0, 1): s.put(u, 1, -Dv - 1, "stone_brick_stairs", facing="south", half="bottom", ) if s.get(u, 0, -Dv - 1) not in (None, "water") else None
    if titre: p, q = s.xz(3, -Dv - 2); panneau(cx + p, HYI[cx + p + X, cz + q] + 1, cz + q, t, *titre)
    if min(B, Dv) >= 2:
        p, q = s.xz(0, -Dv + 1); lieu(nom, cx + p, y + 2, cz + q)
        for k in range(1, n): p, q = s.xz(0, 3 - Dv if k == 1 else 1 - Dv + 1); lieu(f"{nom}, étage {k}", cx + p, y + 2 + 5 * k, cz + q)
    return s, B, Dv
OCC_AXE = PAVE > 0
MAIS = {}
for b in sorted(BATIS, key=lambda b: b[7]):
    MAIS[b[1]] = batir(b, {"maison des poisons": ("Poisons", "Ne touche à rien"), "alchimie": ("Alchimie",), "forge": ("Forge", "des armes cachées"), "maison de thé": ("Maison de thé",), "tour des archives": ("Archives",), "garde des sceaux": ("Garde", "des sceaux"), "serre": ("Serre",), "maison haute": ("Doyen",)}.get(b[1], ()))
def meu(nom, items, k=0):
    s, B, Dv = MAIS[nom]; f = 2 + 5 * k; i, j = B - 1 - min(k, 1), Dv - 1 - min(k, 1)            # +-9 = contre le mur
    for u, v, n, fa in items:
        u, v = max(-i, min(i, u)), max(-j, min(j, v))
        if s.get(u, f, v) is None and s.get(u, f - 1, v): meub(s, f, [(u, v, n, fa)]) if n != "lit" else (D.lit(s, u, f, v, fa, "purple") if s.get(u, f, v - 1 if fa == "north" else v + 1) is None and all((s.p[2] + s.xz(u, v)[1]) // 48 == (s.p[2] + s.xz(u, v + e)[1]) // 48 and (s.p[0] + X + s.xz(u, v)[0]) // 48 == (s.p[0] + X + s.xz(u, v + e)[0]) // 48 for e in (-1, 1)) else None)
E_, W_, S_, N_ = "west", "east", "south", "north"
ANCIEN = [(0, 9, "ink_scroll", N_), (-1, 9, "scroll_rack", N_), (-9, 0, "tea_table", W_), (-9, -1, "meditation_cushion", S_), (9, -9, "penjing", S_)]
for n_ in ("maison en L", "aile de la maison en L", "petite maison", "maison haute"): meu(n_, ANCIEN)
for n_, k in (("maison en L", 1), ("maison haute", 1), ("maison haute", 2), ("logis des forgerons", 1)): meu(n_, [(-9, 0, "lit", S_), (-9, -9, "chest", S_), (0, 9, "folding_screen", N_), (-1, -9, "scroll_rack", S_), (1, -9, "tea_table", S_), (-2, 0, "lit", S_)], k)
meu("aile de la maison en L", [(9, 9, "lit", N_), (-9, 9, "sword_rack", N_)]); meu("petite maison", [(9, 9, "lit", N_), (-9, 9, "sword_rack", N_)])
for n_ in ("kiosque des anciens", "pavillon des anciens", "pavillon de repos", "kiosque sur l'eau"): meu(n_, [(0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_), (1, 0, "meditation_cushion", E_), (-9, 9, "penjing", N_), (9, 9, "guqin_table", N_)])
meu("maison des poisons", [(-4, 0, "poison_cauldron", N_), (0, 1, "poison_cauldron", N_), (4, 0, "poison_cauldron", N_), (-9, 9, "poison_shelf", N_), (-4, 9, "poison_shelf", N_), (-2, 9, "herb_rack", N_), (2, 9, "herb_rack", N_), (4, 9, "poison_shelf", N_), (9, 9, "soul_jar", N_), (9, 0, "soul_jar", E_)])
meu("aile des poisons", [(-9, 9, "poison_shelf", N_), (-2, 9, "poison_shelf", N_), (-9, -9, "soul_jar", S_), (0, 9, "herb_rack", N_)]); meu("aile des poisons", [(-9, 0, "scroll_rack", W_), (-2, 9, "tea_table", N_), (-9, 9, "scroll_rack", N_)], 1)
meu("laboratoire", [(0, 0, "poison_cauldron", N_), (-9, 9, "apothecary_cabinet", N_), (0, 9, "poison_shelf", N_), (9, 9, "pill_shelf", N_), (9, 0, "herb_rack", E_)])
meu("séchoir", [(u, 9, "herb_rack", N_) for u in (-3, -1, 1, 3)] + [(9, 0, "barrel", N_), (-9, 0, "barrel", N_)])
meu("alchimie", [(-4, 0, "poison_cauldron", N_), (0, 1, "poison_cauldron", N_), (0, 9, "ink_scroll", N_), (-7, 9, "pill_shelf", N_), (-5, 9, "apothecary_cabinet", N_), (-3, 9, "pill_shelf", N_), (3, 9, "pill_shelf", N_), (-9, 0, "herb_rack", W_), (9, -9, "herb_rack", E_), (-2, -2, "meditation_cushion", S_)])
meu("alchimie", [(-9, 9, "scroll_rack", N_), (-5, 9, "scroll_rack", N_), (-3, 9, "pill_shelf", N_), (0, 9, "pill_shelf", N_), (-4, 0, "tea_table", N_), (-4, -1, "meditation_cushion", S_), (3, -9, "apothecary_cabinet", S_)], 1)
meu("réserve d'herbes", [(u, 9, n, N_) for u, n in ((-4, "herb_rack"), (-3, "barrel"), (-2, "barrel"), (0, "herb_rack"), (2, "barrel"), (3, "barrel"), (4, "herb_rack"))])
meu("galerie", [(u, 0, "meditation_cushion", N_) for u in (-6, -3, 3, 6)])
meu("forge", [(-1, 0, "spirit_anvil", N_), (-9, 9, ":iron_block", None) if False else (-9, 9, "smith_rack", N_), (-4, 9, "smith_rack", N_), (-2, 9, "sword_rack", N_), (0, 9, "sword_rack", N_), (-9, 0, "quenching_trough", W_), (9, -9, "sword_rack", E_), (3, 0, "spirit_stones", N_)])
meu("forge", [(-9, 9, "sword_rack", N_), (-4, 9, "sword_rack", N_), (-1, 9, "sword_rack", N_), (-3, 0, "tea_table", N_), (3, -9, "smith_rack", S_)], 1)
s, B, Dv = MAIS["fonderie"]; s.box(-2, 2, Dv - 2, 2, 3, Dv - 1, "deepslate_bricks"); s.box(-1, 3, Dv - 2, 1, 3, Dv - 1, "magma_block"); s.box(-2, 4, Dv - 1, 2, 5, Dv - 1, "deepslate_bricks"); s.box(-1, 7, Dv, 1, 15, Dv + 2, "deepslate_bricks"); s.box(0, 7, Dv + 1, 0, 15, Dv + 1, None); s.box(-1, 1, Dv + 1, 1, 6, Dv + 2, "deepslate_bricks"); s.put(0, 14, Dv + 1, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"); s.put(0, 13, Dv + 1, "deepslate_bricks")
meu("fonderie", [(-9, 0, "quenching_trough", W_), (9, 0, "smith_rack", E_), (-9, -9, "barrel", N_), (9, -9, "barrel", N_)])
meu("appentis", [(-3, 9, "barrel", N_), (-2, 9, "barrel", N_), (0, 9, "smith_rack", N_), (2, 9, "log", N_), (3, 9, "log", N_)])
meu("logis des forgerons", [(-9, 9, "lit", N_), (-2, 9, "lit", N_), (-9, -9, "chest", S_), (0, 0, "tea_table", N_), (-1, 0, "meditation_cushion", W_)])
meu("atelier des armes cachées", [(0, 0, "smith_rack", N_), (-9, 9, "sword_rack", N_), (-1, 9, "sword_rack", N_), (1, 9, "sword_rack", N_), (9, 9, "barrel", N_), (-9, 0, "scroll_rack", W_), (9, 0, "spirit_stones", E_)])
meu("maison de thé", [(u, v, "tea_table", N_) for u in (-3, 3) for v in (0,)] + [(u, 1, "meditation_cushion", N_) for u in (-3, 3)] + [(u, -1, "meditation_cushion", S_) for u in (-3, 3)] + [(0, 9, "guqin_table", N_), (-9, 9, "penjing", N_), (9, 9, "lotus_vase", N_), (2, 9, "ink_scroll", N_)])
meu("galerie du jardin, retour", [(-4, 0, "penjing", N_), (4, 0, "penjing", N_)]); meu("galerie du jardin", [(-4, 0, "ink_scroll", N_), (4, 0, "penjing", N_)])
meu("garde des sceaux", [(-9, 9, "sword_rack", N_), (-4, 9, "sword_rack", N_), (-2, 9, "war_drum", N_), (0, 9, "sword_rack", N_), (-3, 0, "war_table", N_), (9, -9, "smith_rack", E_), (-9, -9, "barrel", N_)])
meu("garde des sceaux", [(-9, 0, "lit", S_), (-3, 0, "lit", S_), (-1, 0, "lit", S_), (-9, -9, "chest", S_), (3, -9, "chest", S_), (0, 9, "sword_rack", N_)], 1)
for k in range(3): meu("tour des archives", [(-9, 9, "scroll_rack", N_), (-2, 9, "scroll_rack", N_), (0, 9, "scroll_rack", N_), (9, -9, "scroll_rack", E_), (0, 0, "tea_table", N_), (0, 1, "meditation_cushion", N_)] + ([(-9, 0, "scroll_rack", W_), (-9, -9, "scroll_rack", W_)] if k == 0 else []), k)
meu("pavillon de garde", [(0, 0, "war_drum", N_), (-9, 9, "sword_rack", N_), (9, 9, "sword_rack", N_)])
s, B, Dv = MAIS["serre"]                                                  # trois plates-bandes de fleurs vénéneuses
for u in range(-B + 1, B):
    for v in range(-Dv + 1, Dv):
        if u in (-B + 1, -B + 2, B - 2, B - 1) or v >= Dv - 2: p, q = s.xz(u, v); s.put(u, 1, v, "moss_block"); fleur(s.p[0] + p, s.p[1] + 2, s.p[2] + q, POISONS[(u + v) % 3]) if rn(u * 3, v * 7) < .75 else None

# ---- jardins : bassins, massifs de fleurs, rochers, bambous, arbres
def libre_j(x, z, m=0): return 44 < math.hypot(x, z - CZ) < 79 and not any(PAVE[x + p + X, z + q] or (x + p, z + q) in OCC1 or (x + p, z + q) in RESERVE for p in range(-m, m + 1) for q in range(-m, m + 1))
def bassin_j(cx, cz, rx, rz, f=None):
    cz += CZ; y = HYI[cx + X, cz]; c = {(x, z) for x in range(cx - rx - 2, cx + rx + 3) for z in range(cz - rz - 2, cz + rz + 3) if ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 < 1 + .5 * (n3_[x + X, z] - .5) and all(HYI[x + p + X, z + q] == y for p, q in N4) and (x, z) not in OCC1 and not PAVE[x + X, z] and w.name(x, y, z) != "water"}
    for x, z in c: w.fill(x, y, z, x, y + 1, z, None); w.fill(x, y - 1, z, x, y - 1, z, "water", level="0"); w.put(x, y - 2, z, "tuff"); w.put(x, y, z, "water", level="0"); OCC1.add((x, z))
    for x, z in c:
        for p, q in N4:
            k = (x + p, z + q)
            if k not in c and w.name(k[0], y, k[1]) != "water": w.put(k[0], y - 1, k[1], "stone"); w.put(k[0], y, k[1], "mossy_cobblestone" if rn(*k) < .4 else "moss_block" if rn(*k) < .7 else "andesite") if w.name(k[0], y, k[1]) in (None, *SOLS) else None; OCC1.add(k)
        if rn(x * 5, z * 3) < .12 and vide(x, y + 1, z): fleur(x, y + 1, z, MOD + "ink_lotus") if rn(z, x) < .5 else w.put(x, y + 1, z, "lily_pad")
    return len(c)
print("bassins", [bassin_j(*b) for b in ((-52, -45, 8, 8), (44, -24, 3, 4), (47, 28, 3, 3), (-28, 50, 4, 3), (-47, 7, 0, 0) if False else (20, 66, 3, 3), (-68, -40, 4, 3), (74, -14, 2, 3), (26, -66, 4, 3))])
def massif(cx, cz, R, f):
    cz += CZ
    for x in range(cx - R, cx + R + 1):
        for z in range(cz - R, cz + R + 1):
            if math.hypot(x - cx, z - cz) < R * (.7 + .6 * n3_[x + X, z]) and libre_j(x, z): y = HYI[x + X, z]; w.put(x, y, z, "moss_block"); (fleur(x, y + 1, z, f) if rn(x * 7, z) < .55 else w.put(x, y + 1, z, "fern")) if vide(x, y + 1, z) else None; OCC1.add((x, z))
for i, m in enumerate(((46, 12, 4), (74, 22, 3), (48, 54, 3), (62, 42, 4), (30, 50, 4), (62, -8, 3), (-46, 28, 3), (-44, -14, 4), (70, -18, 3), (-70, -32, 3), (-20, -60, 3), (24, -52, 3), (-34, 66, 3))): massif(*m, POISONS[i % 3])
def rocher(cx, cz, R, h):
    cz += CZ; y = HYI[cx + X, cz]
    for x in range(cx - R - 1, cx + R + 2):
        for z in range(cz - R - 1, cz + R + 2):
            if not libre_j(x, z): continue
            for c in range(-2, h + 1):
                if math.hypot(x - cx, z - cz) < R * (1 - .55 * max(0, c) / h) + 1.6 * (rn(x + c, z) - .5): w.put(x, y + c, z, "moss_block" if rn(x, z + c) < .2 else roche_i(x, c, z)); OCC1.add((x, z))
for r_ in ((42, -30, 2, 4), (70, 8, 3, 4), (48, 46, 0, 1) if False else (30, 68, 2, 5), (-22, 48, 2, 3), (-40, 62, 3, 5), (-66, 44, 3, 4), (-46, -24, 2, 5), (-64, -48, 3, 6), (-16, -52, 2, 4), (30, -50, 2, 3), (72, -30, 2, 5), (64, 48, 2, 4)): rocher(*r_)
aq = random.Random(12)
for i, (x, z) in enumerate(((68, -44), (46, 16), (72, 38), (56, 56), (24, 70), (-32, 72), (-54, 58), (-74, 38), (-44, 12), (-46, -8), (-70, -44), (-28, -70), (-18, -74), (24, -72), (72, -10), (32, 44), (-38, 36), (30, -44))):
    z += CZ
    if libre_j(x, z, 1): touffe_i.append((x, z)) if "touffe_i" in globals() else globals().__setitem__("touffe_i", [(x, z)]); OCC1.add((x, z))
# ---- lanternes au bord des ruelles, garde-corps des balcons, fils tendus, portique de l'ouest
for c, hh, l in CHEM:
    k = 12; sg = 1
    while k < len(c) - 6:
        dx, dz = c[k + 4] - c[k - 4]; n = math.hypot(dx, dz) or 1; x, z = round(c[k][0] - sg * dz / n * (l + 1)), round(c[k][1] + sg * dx / n * (l + 1)) + CZ
        if 40 < math.hypot(x, z - CZ) < 80 and not PAVE[x + X, z] and (x, z) not in OCC1 and (x, z) not in RESERVE and abs(HYI[x + X, z] - hh[k]) < 2.5 and vide(x, HYI[x + X, z] + 1, z, 2) and w.name(x, HYI[x + X, z], z) != "water": w.put(x, HYI[x + X, z] + 1, z, "dark_oak_fence", waterlogged="false"); w.put(x, HYI[x + X, z] + 2, z, MOD + "crystal_lamp_wood", facing="south"); OCC1.add((x, z))
        k += 34; sg = -sg
for bx, bz in [*BELV, (48, 0)]:
    for x in range(round(bx) - 7, round(bx) + 8):
        for z in range(round(bz) + CZ - 7, round(bz) + CZ + 8):
            y = HYI[x + X, z]
            if PAVE[x + X, z] and math.hypot(x, z - CZ) < 53 and any(HYI[x + p + X, z + q] <= y - 3 for p, q in N4) and vide(x, y + 1, z): w.put(x, y + 1, z, "polished_blackstone_brick_wall")
    lieu("balcon", round(bx), HYI[round(bx) + X, round(bz) + CZ] + 1, round(bz) + CZ)
for x in (-63, 63):
    y = HYI[x + X, CZ]
    for d in range(-5, 6):
        z = CZ + d
        if abs(d) == 5: w.fill(x, y + 1, z, x, y + 2, z, "dark_oak_fence", waterlogged="false"); w.put(x, y + 3, z, MOD + "crystal_lamp_wood", facing="south")
        elif vide(x, y + 1, z): w.put(x, y + 1, z, "tripwire", attached="false", disarmed="false", powered="false", north="true", south="true", east="false", west="false")
s = Sub(-76, 46, CZ, 3)
for u in (-6, 6):
    for dv in (-1, 1): s.box(u, 1, dv, u, 8, dv, RED, axis="y")
    s.box(u, 1, 0, u, 6, 0, WALL)
s.box(-6, 8, -1, 6, 8, 1, "dark_oak_planks"); D.roof(s, -9, -4, 9, 4, 9, 7, 4, lift=3, reach=5); raccord(s, [(u, d) for u in range(-6, 7) for d in (-1, 0, 1)], 9)
for u in (-3, 3): s.put(u, 7, 0, MOD + "palace_lantern", facing="south")
lieu("portique de l'ouest", -78, 47, CZ); lieu("milieu de la descente", -55, 39, CZ); lieu("parvis de la tour", -36, 27, CZ)
for turn, sx in ((0, 1), (1, 1), (2, 1)):                                 # petit toit au-dessus des façades des salles creusées
    s = Sub(0, L[3], CZ, turn)
    for u in range(-12, 13):
        for v, yy, n in ((-44, 10, 0), (-43, 9, 1), (-42, 9, 0), (-41, 8, 1)): s.put(u, yy, v, "deepslate_tiles" if v > -44 or s.get(u, yy, v) is None else "deepslate_tiles") if n == 0 else s.put(u, yy, v, "deepslate_tiles"); s.put(u, yy + 1, v, "deepslate_tile_slab", **SL) if n and s.get(u, yy + 1, v) is None else None
