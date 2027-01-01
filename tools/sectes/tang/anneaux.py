# Les quatre cercles : sols, parois habitées à galerie, escaliers, et la grande maison ronde du haut.
LIEUX = []
def lieu(n, x, y, z): LIEUX.append((n, x, y, z))
def pol(r, a): a = math.radians(a); return round(r * math.sin(a)), round(CZ - r * math.cos(a))
def face(a, dedans=True):
    """Direction cardinale la plus proche, vers le centre (ou vers l'extérieur)."""
    f = ["south", "west", "north", "east"][int(((a + 45) % 360) // 90)]; return f if dedans else OPP[f]
def mobil(r, a, y, n, dedans=True, **k):
    x, z = pol(r, a)
    if w.get(x, y, z) is None and w.get(x, y - 1, z) is not None: w.put(x, y, z, n if n.startswith("ctdmod") or ":" in n else n, **({"facing": face(a, dedans)} | k)); return True
def ecart(a, b): return abs((a - b + 180) % 360 - 180)
CEL = list(zip(gx.ravel().tolist(), gz.ravel().tolist(), RR.ravel().tolist(), TH.ravel().tolist()))
CEL = [c for c in CEL if c[2] < 176]
pn = noise(300, 5)
def pise(x, y, z):
    q = rn(x * 3 + y, z * 5 - y * 2) + .5 * (pn[x + X, z] - .5) + (.25 if y % 4 == 0 else 0)
    return "packed_mud" if q < .62 else "mud_bricks" if q < .9 else "terracotta"
def pierre(x, y, z): q = rn(x + y * 5, z - y * 3); return "stone_bricks" if q < .45 else "mossy_stone_bricks" if q < .6 else "tuff_bricks" if q < .85 else "cobbled_deepslate"

# ---- sols : dalles usées sur une allée qui ondule, terre et mousse ailleurs
ga, gb = noise(301, 8), noise(302, 4)
def allee_r(i, a): return [148.5, 111, 73, 33][i] + [1.2, 1, .8, .5][i] * math.sin(math.radians(a) * 3 + i)
for x, z, r, a in CEL:
    i = 3 if r < 44 else 2 if r < 82 else 1 if r < 120 else 0; y = L[i]
    d = abs(r - allee_r(i, a)) + 1.3 * (gb[x + X, z] - .5); q = rn(x, z)
    if i == 3: n = "polished_blackstone_bricks" if q < .3 else "deepslate_tiles" if q < .7 else "polished_deepslate"
    elif d < 2.6: n = "stone_bricks" if q < .35 else "andesite" if q < .6 else "tuff_bricks" if q < .85 else "mossy_stone_bricks"
    elif d < 3.8 and q < .6: n = "gravel" if q < .3 else "cobblestone"
    else: n = "moss_block" if ga[x + X, z] > .66 else "coarse_dirt" if ga[x + X, z] < .2 and q < .6 else "podzol" if i == 2 and q < .5 else "grass_block"
    w.put(x, y, z, n, **({"snowy": "false"} if n in ("grass_block", "podzol") else {}))

ESC = [(90, 2)]                                                  # angle de l'escalier, cercle où il arrive
CHUTE = 325                                                               # l'eau descend de cercle en cercle, du même côté
def arc_(a, b, r): return ((a - b + 180) % 360 - 180) * math.pi / 180 * r
def pres_escalier(a, i, r, l=7): return any(j == i and abs(arc_(a, b, r)) < l for b, j in ESC) or l > 5 and r <= MUR[i] + 12 and abs(arc_(a, CHUTE, r)) < max(l, 5.5)
def fenetre(x, y, z): w.put(x, y, z, "dark_oak_fence", waterlogged="false")

def etage_rond(R, y, h, nb, porte, haut=False, dehors=None, saut=lambda a: False, mur=pise):
    """Un étage de mur courbe : poteaux, portes, fenêtres à croisillons. y = plancher."""
    pot = {pol(R + .5, (j + .0) * 360 / nb) for j in range(nb)}
    for x, z, r, a in CEL:
        if not R <= r < R + 1 or saut(a): continue
        f = a / 360 * nb; j = int(f); arc = abs(f - j - .5) * 2 * math.pi * R / nb
        for c in range(1, h + 1):
            if (x, z) in pot: w.put(x, y + c, z, RED, axis="y"); continue
            if porte(j) and arc < 1.05 and c <= 3: w.put(x, y + c, z, None); continue
            if not porte(j) and arc < 1.3 and c in (2, 3) and h > 3: fenetre(x, y + c, z); continue
            w.put(x, y + c, z, "dark_oak_planks" if c == h else "stone_bricks" if c == 1 and not haut else mur(x, y + c, z))

def rampe(R, y, nb, saut=lambda a: False, dans=True):
    """Bord de galerie : poteaux tous les deux travées et garde-corps."""
    for x, z, r, a in CEL:
        if R <= r < R + 1 and not saut(a): w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false")

roche_n = noise(303, 7)
# ---- parois habitées : deux étages creusés sous le cercle du dessus, galerie de bois devant
TRAVEES = {1: 141, 2: 96, 3: 51}
SALLES = []                                                               # (cercle, étage, angle du milieu, demi-largeur en degrés)
def cloison(i, a):
    n = TRAVEES[i]; f = a / 360 * n / 3; return abs(f - round(f)) * 3 * 360 / n * math.pi / 180 * (MUR[i] + 4) < .62
for i in (2,):                                                          # la troisième paroi est remplacée par les terrasses
    R, y, nb = MUR[i], L[i], TRAVEES[i]; saut = lambda a: pres_escalier(a, i, R, 7)
    prof = 7
    for x, z, r, a in CEL:
        if R - 3 <= r < R + 1: w.fill(x, y + 1, z, x, y + 9, z, None)
        if R + 1 <= r < R + prof and not saut(a):
            for c in range(1, 10): w.put(x, y + c, z, None if c in (1, 2, 3, 4, 6, 7, 8) else "dark_oak_planks" if c == 5 else "dark_oak_planks")
            w.put(x, y, z, "spruce_planks")
            if cloison(i, a):
                for c in (1, 2, 3, 4, 6, 7, 8): w.put(x, y + c, z, pise(x, y + c, z))
        elif R + prof <= r < R + prof + 1.2 and not saut(a): w.fill(x, y + 1, z, x, y + 9, z, "stone_bricks")
        if R - 2 <= r < R + 1 and not saut(a): w.put(x, y + 5, z, "dark_oak_planks")
        if R <= r < R + 1 and saut(a):
            for c in range(1, L[i - 1] - y): w.put(x, y + c, z, pierre(x, y + c, z))
    etage_rond(R, y, 4, nb, lambda j: j % 3 == 1, saut=saut)
    etage_rond(R, y + 5, 4, nb, lambda j: j % 3 == 1, True, saut=saut, mur=lambda x, y, z: "white_terracotta" if rn(x + y, z) > .25 else "calcite")
    rampe(R - 2, y + 5, nb, saut)
    for j in range(0, nb, 1):
        a = j * 360 / nb
        if saut(a): continue
        x, z = pol(R - 1.6, a)
        w.fill(x, y + 1, z, x, y + 8, z, RED, axis="y")
        if j % 3 == 0:
            x2, z2 = pol(R - 1, a + 180 / nb)
            if w.get(x2, y + 4, z2) is None: w.put(x2, y + 4, z2, MOD + "palace_lantern", facing=face(a))
    for x, z, r, a in CEL:                                                # auvent de tuiles sous le bord du cercle du dessus
        if R - 4 <= r < R + 1 and not saut(a):
            h2 = round((r - (R - 4)) * 1.0) + 2 * (y + 7) + (1 if int(a * nb / 360) % 6 == 0 and r > R - 3 else 0); yy = h2 // 2
            fam = "polished_blackstone_brick" if r < R - 3 else "deepslate_tile" if rn(x, z) > .15 else "cobbled_deepslate"
            if h2 % 2: w.put(x, yy + 1, z, fam + "_slab", **SL) ; w.put(x, yy, z, {"polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_tile": "deepslate_tiles", "cobbled_deepslate": "cobbled_deepslate"}[fam]) if r > R - 3 else None
            else: w.put(x, yy, z, {"polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_tile": "deepslate_tiles", "cobbled_deepslate": "cobbled_deepslate"}[fam])
        if R <= r < R + 1.35 and not saut(a) or R <= r < R + 1.35 and abs(arc_(a, CHUTE, R)) < 7:                              # parapet au bord du cercle du dessus
            w.put(x, L[i - 1], z, "polished_blackstone_bricks"); w.put(x, L[i - 1] + 1, z, "polished_blackstone_brick_wall")
    for x, z, r, a in CEL:                                                # au-dessus de l'auvent, la roche de la mine : bosses, creux, mousse et lianes
        if R - 4.5 <= r < R and not saut(a):
            s_ = int(a * math.pi / 180 * R) % 480; haut = L[i - 1] - 1
            for yy in range(y + 9, haut + 1):
                e = 4.6 * (roche_n[s_, (yy * 3 + i * 70) % 480] - .34) + 1.6 * (gb[s_, (yy * 5) % 480] - .5) + (.9 if yy < y + 11 else 0) - (1.4 if yy > haut - 2 else 0)
                if R - r < e and w.get(x, yy, z) is None: w.put(x, yy, z, "stone" if rn(x + yy, z) > .55 else "andesite" if rn(z, x - yy) > .4 else "tuff" if rn(x, yy) > .3 else "mossy_cobblestone")
    for x, z, r, a in CEL:
        if R - 5 <= r < R and not saut(a):
            for yy in range(y + 9, L[i - 1]):
                if w.name(x, yy, z) in ("stone", "andesite", "tuff") and w.get(x, yy + 1, z) is None:
                    q = rn(x * 3, z + yy); w.put(x, yy, z, "moss_block") if q > .35 else None; w.put(x, yy + 1, z, "fern" if q > .8 else "azalea" if q > .72 else "short_grass") if q > .55 else None
    n3 = nb // 3
    for k in range(n3): SALLES.append((i, (k + .5) * 360 / n3, 180 / n3))

def raccord(s, cases, y):
    """Monte les murs jusqu'aux tuiles, sinon le toit ne tient à rien."""
    for u, v in cases:
        h = next((c for c in range(y, y + 14) if s.get(u, c, v)), None)
        if h: s.box(u, y, v, u, h - 1, v, "dark_oak_planks") if h > y else None
# ---- escaliers taillés dans la roche, un palier au milieu, une porte en haut
def marche_h(k): return min(k, 10) if k < 13 else k - 2
for ang, i in ESC:
    R, y, H_ = MUR[i], L[i], L[i - 1]; s = Sub(0, 0, CZ, {180: 2, 90: 1, 270: 3}[ang])  # -v = vers l'extérieur
    for k in range(0, 23):
        v, h = -(R + k), marche_h(k)
        for u in range(-6, 7):
            if abs(u) < 6: s.box(u, y + h + 1, v, u, H_ + 9, v, None)
            if abs(u) == 6:
                for c in range(y + 1, H_ + 1): s.put(u, c, v, pierre(u, c, v))
                s.put(u, H_ + 1, v, "polished_blackstone_brick_wall")
            elif abs(u) >= 4: s.box(u, y, v, u, y + h, v, "polished_blackstone_bricks"); s.put(u, y + h + 1, v, "polished_blackstone_bricks" if abs(u) == 5 else "polished_blackstone_brick_slab", **({} if abs(u) == 5 else SL))
            else:
                s.box(u, y, v, u, y + h, v, "stone_bricks")
                if k < 22 and marche_h(k + 1) > h: s.put(u, y + h + 1, v, "polished_andesite_stairs" if abs(u) < 3 else "stone_brick_stairs", facing="north", half="bottom")
                elif 9 < k < 13: s.put(u, y + h, v, "polished_andesite" if (u + k) % 2 else "chiseled_stone_bricks")
        if k % 5 == 1:
            for u in (-5, 5): s.put(u, y + h + 2, v, MOD + "crystal_lamp_wood", facing="south")
    for k in range(-4, 0):
        for u in range(-6, 7): s.box(u, y + 1, -(R + k), u, y + 9, -(R + k), None) if s.get(u, y + 5, -(R + k)) == "dark_oak_planks" or abs(u) < 6 else None
    v = -(R + 22)                                                         # la porte, en haut
    for u in (-6, 6):
        for dv in (-1, 1): s.box(u, H_ + 1, v + dv, u, H_ + 8, v + dv, RED, axis="y")
        s.box(u, H_ + 1, v, u, H_ + 6, v, WALL)
    s.box(-6, H_ + 8, v - 1, 6, H_ + 8, v + 1, "dark_oak_planks"); s.box(-6, H_ + 7, v, -4, H_ + 7, v, "dark_oak_planks"); s.box(4, H_ + 7, v, 6, H_ + 7, v, "dark_oak_planks")
    D.roof(s, -10, v - 5, 10, v + 5, H_ + 9, 9, 4, lift=4, reach=5)
    raccord(s, [(u, v + d) for u in range(-6, 7) for d in (-1, 0, 1)], H_ + 9)
    for u in (-3, 3): s.put(u, H_ + 7, v, MOD + "palace_lantern", facing="south")
    a, b = s.xz(0, -(R + 24)); lieu(f"porte du cercle {i + 1}", a, H_ + 1, CZ + b); a, b = s.xz(0, -(R - 3)); lieu(f"bas de l'escalier {i}", a, y + 1, CZ + b)

# ---- la grande maison ronde : trois étages, murs de terre, toit qui ondule
R0, R1, NB, RM = 156, 166, 176, 161
PASS = {0: 5.5}                                                           # une seule entrée, au nord
passage = lambda a, r=161, p=0: any(ecart(a, b) * math.pi / 180 * r < l + p for b, l in PASS.items())
def crete(a): t = math.radians(a); return L[0] + 16 + 2.6 * math.sin(2 * t + 1) + 1.8 * math.sin(5 * t + .4) + 3.2 * math.exp(-(ecart(a, 0) / 9) ** 2)
def toit_y2(r, a): return round(2 * (crete(a) + 5.4 - .66 * abs(r - RM) + .045 * max(0, abs(r - RM) - 4) ** 2))
y = L[0]; ARC = 32; CEL_ = CEL; CEL = [c for c in CEL if ecart(c[3], 0) < ARC]     # il ne reste que la façade, autour du châtelet
for x, z, r, a in CEL:
    if 153 <= r < 170:
        w.fill(x, y + 1, z, x, y + 26, z, None)
    if R0 + 1 <= r < R1:
        w.put(x, y, z, "spruce_planks"); w.put(x, y + 5, z, "dark_oak_planks"); w.put(x, y + 10, z, "dark_oak_planks")
        f = a / 360 * NB / 4
        if abs(f - round(f)) * 4 * 360 / NB * math.pi / 180 * RM < .62:
            for c in range(1, 15):
                if c % 5: w.put(x, y + c, z, pise(x, y + c, z))
    if R1 <= r < R1 + 1.6:                                                # mur du dehors : pierre en bas, meurtrières, fenêtres seulement en haut
        top_ = toit_y2(r, a) // 2; f = a / 360 * NB; arc = abs(f - int(f) - .5) * 2 * math.pi * R1 / NB
        for yy in range(y - 6, top_):
            c = yy - y; w.put(x, yy, z, pierre(x, yy, z) if c < 3 + 1.5 * pn[x + X, z] else pise(x, yy, z))
        if arc < .6 and int(f) % 2 == 0: w.put(x, y + 12, z, None if r >= R1 + 1 else "dark_oak_fence", **({} if r >= R1 + 1 else {"waterlogged": "false"}))
        if arc < .6 and int(f) % 4 == 1: w.put(x, y + 7, z, None if r >= R1 + 1 else "iron_bars", **({} if r >= R1 + 1 else {"waterlogged": "false"}))
    if R0 - 2 <= r < R0:
        for c in (5, 10): w.put(x, y + c, z, "dark_oak_planks")
etage_rond(R0, y, 4, NB, lambda j: j % 4 in (1,)); etage_rond(R0, y + 5, 4, NB, lambda j: j % 4 == 2, True)
etage_rond(R0, y + 10, 5, NB, lambda j: j % 4 == 1, True, mur=lambda x, y, z: "white_terracotta" if rn(x + y, z) > .25 else "calcite")
for yy in (y + 5, y + 10): rampe(R0 - 2, yy, NB)
for x, z, r, a in CEL:                                                    # combles fermés jusqu'au toit, puis le toit
    if R0 <= r < R0 + 1:
        for yy in range(y + 15, toit_y2(r, a) // 2): w.put(x, yy, z, "dark_oak_planks")
    if 152.6 <= r < 170:
        h2 = toit_y2(r, a); yy = h2 // 2; bord_ = r < 153.6 or r >= 169; fait = abs(r - RM) < .7
        fam = "polished_blackstone_brick" if bord_ else "deepslate_tile" if rn(x, z) > .12 else "cobbled_deepslate"
        plein_n = {"polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_tile": "deepslate_tiles", "cobbled_deepslate": "cobbled_deepslate"}[fam]
        w.put(x, yy - 1, z, plein_n)
        if h2 % 2: w.put(x, yy, z, plein_n); w.put(x, yy + 1, z, fam + "_slab", **SL)
        else: w.put(x, yy, z, plein_n)
        if fait: w.put(x, yy + 1, z, "polished_blackstone_bricks"); w.put(x, yy + 2, z, "polished_blackstone_brick_slab", **SL)
for j in range(0, NB, 2):                                                 # poteaux des galeries, lanternes
    a = j * 360 / NB; x, z = pol(R0 - 1.6, a)
    if ecart(a, 0) >= ARC: continue
    w.fill(x, y + 1, z, x, toit_y2(154.4, a) // 2 - 2, z, RED, axis="y")
    if j % 4 == 0:
        x2, z2 = pol(R0 - 1, a + 180 / NB)
        for c in (4, 9): w.put(x2, y + c, z2, MOD + "palace_lantern", facing=face(a)) if w.get(x2, y + c, z2) is None else None
MONTEES = [22, 336]                          # escaliers tournants de la maison
def piece(a): return (round(a / 360 * NB / 4 - .5) + .5) * 1440 / NB
for a in map(piece, MONTEES):
    x, z = pol(162, a); s = Sub(x, 0, z)
    for f0, f1 in ((y, y + 5), (y + 5, y + 10)): D.spirale(s, 0, 0, f0 + 1, f1)
    for yy in (y + 1, y + 6, y + 11): lieu(f"maison ronde {round(a)} {yy}", pol(159, a)[0], yy, pol(159, a)[1])
for x, z, r, a in CEL:                                                    # bouts de la façade
    if R0 <= r < R1 + 1.6 and ecart(a, 0) > ARC - .7: [w.put(x, yy, z, pierre(x, yy, z) if yy < y + 4 else pise(x, yy, z)) for yy in range(y + 1, toit_y2(r, a) // 2)]
CEL = CEL_
