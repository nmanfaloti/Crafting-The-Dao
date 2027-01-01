# Les veines qui gagnent les murs, les arbres rouges, l'herbe, les lampes.
MURS_ = ("calcite", "white_terracotta", "bone_block", "packed_mud", "mud_bricks", "polished_granite", "red_nether_bricks", "crimson_planks", "granite", "smooth_quartz", "mangrove_planks")
from collections import deque as _dq
ids = np.array([bool(p) and p[0] in MURS_ for p in w.palette]); nv = 0; ox_, oy_, oz_ = w.o
vein_id = [w.id("nether_wart_block"), w.id("red_concrete"), w.id("crimson_hyphae", [("axis", "y")])]
for b in BATIS:                                                            # rien à l'entrée, tout près du coeur
    force = np.interp(math.hypot(b["x"] - AX, b["z"] - AZ), [60, 130, 230], [.24, .12, .0])
    if force <= .01: continue
    i0, i1, k0, k1 = b["x"] + X - b["hx"], b["x"] + X + b["hx"], b["z"] - b["hz"], b["z"] + b["hz"]
    for i in range(i0, i1 + 1):
        for k in range(k0, k1 + 1):
            if i0 + 1 < i < i1 - 1 and k0 + 1 < k < k1 - 1: continue
            for y in range(b["y"] + 1, b["y"] + b["haut"] * b["n"] + 3):
                if ids[w.a[i, y - Y0, k]] and abs(math.sin((i + k) * .35 + math.sin(y * .45) * 1.6)) < force: w.a[i, y - Y0, k] = vein_id[(i + y + k) % 3 % 2 if force < .15 else (i + y * 2 + k) % 3]; nv += 1
for b in [b for b in BATIS if b["th"] != "prison"]:                         # deux racines montent le long des maisons proches de l'arbre
    if math.hypot(b["x"] - AX, b["z"] - AZ) > 105: continue
    s, B, Dv, haut = MAIS[b["nom"]]
    for sg in (-1, 1):
        a, c = s.xz(sg * (B + 1), Dv + 1); a2, c2 = s.xz(sg * (B + 3), Dv + 4)
        tube([(b["x"] + a2, sol_y(b["x"] + a2, b["z"] + c2) - 1, b["z"] + c2), (b["x"] + a, b["y"] + 4, b["z"] + c), (b["x"] + a, b["y"] + haut * b["n"], b["z"] + c), (b["x"] + a * .5, b["y"] + haut * b["n"] + 5, b["z"] + c * .6)], 1.1, .5, chair, True)
print("veines", nv)
nr = random.Random(21); occ = np.zeros(H.shape, bool); occ |= bloc | (VD < 3) | EAU | (gH > 2) | (H < 2) | (RA < 48) | (RO < 34) | (FIXE > 0)
for a, b in OCC:
    if abs(a) <= X and 0 <= b <= Z1: occ[a + X, b] = True
large_ = bloc.copy()
for _ in range(4): large_ = large_ | shift(large_, 1, 0) | shift(large_, -1, 0) | shift(large_, 0, 1) | shift(large_, 0, -1)
large_ |= shift(large_, 2, 2) | shift(large_, -2, -2) | shift(large_, 2, -2) | shift(large_, -2, 2)
occ |= large_ | (np.abs(gx + 262) < 58) & (d_ < 44) | (np.hypot(gx - 150, gz - 424) < 46) | (np.hypot(gx - 300, gz - ZC(300)) < 40)      # rien devant la gueule, l'ancêtre ni l'artère
def plante(n, gap, masque, make):
    c = np.argwhere(masque & ~occ).tolist(); nr.shuffle(c); pts = []
    for i, k in c:
        if len(pts) >= n: break
        if not (8 < i < 2 * X - 8 and 8 < k < Z1 - 8) or any((i - a) ** 2 + (k - b) ** 2 < gap * gap for a, b in pts) or not vide(i - X, H[i, k] + 1, k, 12): continue
        make(i - X, int(H[i, k]), k, nr); pts.append((i, k)); occ[i - 2:i + 3, k - 2:k + 3] = True
    return len(pts)
grand = lambda x, y, z, q: rouge(x, y, z, q.randint(8, 13), q.uniform(5, 7), q); petit = lambda x, y, z, q: rouge(x, y, z, q.randint(4, 7), q.uniform(3, 4.4), q, "crimson_stem" if x > 0 else "dark_oak_log", "nether_wart_block" if False else "mangrove_leaves")
def os_dresse(x, y, z, q): h = q.randint(5, 11); e = q.uniform(0, 6.28); tube([(x, y - 2, z), (x, y + h, z), (x + 4 * math.cos(e), y + h + 2, z + 4 * math.sin(e))], 1.3, .5, "bone_block", True)
val = d_ < W; bois = fbm(81, 34)
nb = [plante(210, 9, ~val & (bois > .47), grand), plante(260, 6, ~val & (bois > .4), petit), plante(46, 12, val, grand), plante(80, 7, val, petit), plante(26, 16, ~val, os_dresse)]
print("arbres", nb); touf = fbm(82, 10)
for i, k in np.argwhere(~(bloc | EAU | (VD < 0) | (gH > 2) | (H < 2))).tolist():
    x, y = i - X, int(H[i, k]); q = rn(x * 3, k * 7); n = w.name(x, y, k)
    if n not in SOLS or not vide(x, y + 1, k) or touf[i, k] < .46: continue
    if n == "crimson_nylium": w.put(x, y + 1, k, "crimson_roots" if q < .6 else "crimson_fungus") if q < .68 else None
    elif n in ("grass_block", "moss_block", "podzol"): w.put(x, y + 1, k, "short_grass" if q < .5 else "fern") if q < .62 else w.put(x, y + 1, k, MOD + "scarlet_peony", facing="north") if q > .93 else None
for i, (pts, h, r) in enumerate(CHEMINS):                                  # une lampe tous les 16 pas, d'un côté puis de l'autre
    for j in range(8, len(pts) - 6, 16):
        (x, z), (x2, z2) = pts[j], pts[min(len(pts) - 1, j + 3)]; n = math.dist((x, z), (x2, z2)) or 1; sg = 1 if (j // 16) % 2 else -1
        lx, lz = round(x - sg * (z2 - z) / n * (r + 1.4)), round(z + sg * (x2 - x) / n * (r + 1.4)); y = sol_y(lx, lz)
        if EAU[lx + X, lz] or bloc[lx + X, lz] or not w.get(lx, y, lz): continue
        if w.name(lx, y + 1, lz) in ("short_grass", "fern", "crimson_roots", "crimson_fungus"): w.put(lx, y + 1, lz, None)
        if not vide(lx, y + 1, lz, 4): continue
        if x < -40: w.put(lx, y + 1, lz, MOD + "floor_lamp", facing="south")
        else: w.fill(lx, y + 1, lz, lx, y + 2, lz, "bone_block", axis="y"); w.put(lx, y + 3, lz, MOD + "skull_lantern", facing="south", lit="true")
