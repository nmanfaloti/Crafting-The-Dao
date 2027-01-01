# Lumière, contrôles, aperçu et paquet de pose.
import json, shutil, struct, time, zlib
from collections import Counter, deque
w.connect()
A = w.a; nm = [p[0] if p else "" for p in w.palette]; pr = [dict(p[1]) if p else {} for p in w.palette]
def mask(f): return np.array([f(n, p) for n, p in zip(nm, pr)])
PASSE = ("carpet", "short_grass", "fern", "button", "azure_bluet", "light", "lily_pad", "vine", "cave_vines", "cave_vines_plant", "peony", "orchid", "chrysanthemum", "lotus")
libre = mask(lambda n, p: not n or n == "light" or n.endswith(PASSE) and n != "grass_block")
haut_ = mask(lambda n, p: n.endswith(("_wall", "_fence"))); eau = mask(lambda n, p: n == "water")
opaque = mask(lambda n, p: bool(n) and is_full(n, p) and not n.endswith("leaves") and n != "sea_lantern")
SRC = {MOD + "palace_lantern": 15, MOD + "floor_lamp": 15, "sea_lantern": 15, "ochre_froglight": 15, "magma_block": 3}
emis = np.array([int(p.get("level", 0)) if n == "light" else SRC.get(n, 0) for n, p in zip(nm, pr)], np.uint8)


def lumiere():
    L = emis[A]; op = opaque[A] & (L == 0)
    for _ in range(14):
        n = L.copy()
        for ax in range(3):
            s = np.moveaxis(L, ax, 0); d = np.moveaxis(n, ax, 0)
            np.maximum(d[1:], np.where(s[:-1] > 0, s[:-1] - 1, 0), d[1:]); np.maximum(d[:-1], np.where(s[1:] > 0, s[1:] - 1, 0), d[:-1])
        n[op] = 0; L = n
    return L


Fr = libre[A]; sol_ = np.zeros(A.shape, bool); sol_[:, 1:-1] = Fr[:, 1:-1] & Fr[:, 2:] & ~(Fr | haut_[A] | eau[A])[:, :-2]
zone = (kindof == 1) | (kindof == 3); zone |= rect(-60, 60, 150, 322) | (np.hypot(gx, gz - LAC) < R + 3) | rect(-108, -72, 212, 268) | rect(70, 108, 208, 258) | (np.hypot((gx - GX) / (RX + 5), (gz - GZ) / (RZ + 5)) < 1)
for tour_ in range(4):                                                    # aucune case marchable de la secte dans le noir
    L = lumiere(); noir_ = sol_ & (L < 3) & zone[:, None, :]; pts = np.argwhere(noir_); print("cases sombres", len(pts))
    if not len(pts): break
    pris = set(); lid = w.id("light", [("level", "14"), ("waterlogged", "false")])
    for x, y, z in pts[np.random.default_rng(5).permutation(len(pts))].tolist():
        c = (x // 7, y // 5, z // 7)
        if c not in pris and A[x, y + 1, z] == 0: pris.add(c); A[x, y + 1, z] = lid
    nm = [p[0] if p else "" for p in w.palette]; pr = [dict(p[1]) if p else {} for p in w.palette]
    emis = np.array([int(p.get("level", 0)) if n == "light" else SRC.get(n, 0) for n, p in zip(nm, pr)], np.uint8); opaque = np.append(opaque, False)[:len(nm)] if len(opaque) < len(nm) else opaque
    libre = np.append(libre, True) if len(libre) < len(nm) else libre; haut_ = np.append(haut_, False) if len(haut_) < len(nm) else haut_; eau = np.append(eau, False) if len(eau) < len(nm) else eau

# ---- on marche depuis l'arche : chaque lieu doit être atteint
S = sol_; at = lambda x, y, z: (x + X, y - Y0, z - Z0); vu = np.zeros(A.shape, bool); d0 = at(0, 1, 3); assert S[d0], "départ bouché"
vu[d0] = True; q = deque([d0])
while q:
    x, y, z = q.popleft()
    for a, b in N4:
        for d in (0, 1, -1, -2, -3):
            p = (x + a, y + d, z + b)
            if 0 <= p[0] < A.shape[0] and 2 <= p[1] < A.shape[1] - 3 and 0 <= p[2] < A.shape[2] and S[p] and not vu[p]:
                if d == 1 and not Fr[x, y + 2, z] or d < 0 and not Fr[p[0], y + 1, p[2]]: continue
                vu[p] = True; q.append(p)
def pres(x, y, z): i, j, k = at(x, y, z); return bool(vu[i - 2:i + 3, j - 1:j + 2, k - 2:k + 3].any())
rate = [l for l in LIEUX if not pres(*l[1:])]; print("lieux", len(LIEUX), "inaccessibles", rate)
# ---- eau ouverte, blocs sans appui, morceaux flottants
fuite = 0
for x, y, z in np.argwhere(mask(lambda n, p: n == "water" and p.get("level") == "0")[A]).tolist():
    for a, b, c in ((0, -1, 0), (1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)):
        if y + b >= 0 and Fr[x + a, y + b, z + c]: fuite += 1; ou = (x - X, y + Y0, z)
print("eau ouverte", fuite, ou if fuite else "")
plein = A > 0; lie = np.zeros(A.shape, bool)
lie = np.cumprod(plein, axis=1).astype(bool); q = deque(np.argwhere(plein & ~lie & (np.roll(lie, 1, 1) | np.roll(lie, 1, 0) | np.roll(lie, -1, 0) | np.roll(lie, 1, 2) | np.roll(lie, -1, 2))).tolist())
for p in q: lie[tuple(p)] = True
while q:
    x, y, z = q.popleft()
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            for c in (-1, 0, 1):
                p = (x + a, y + b, z + c)
                if 0 <= p[0] < A.shape[0] and 0 <= p[1] < A.shape[1] and 0 <= p[2] < A.shape[2] and plein[p] and not lie[p]: lie[p] = True; q.append(p)
fl = plein & ~lie & ~mask(lambda n, p: n == "light")[A]; print("blocs flottants", int(fl.sum()), Counter(nm[i] for i in A[fl].tolist()).most_common(5), [(int(a) - X, int(b) + Y0, int(c)) for a, b, c in np.argwhere(fl)[:4]])
A[fl] = 0  # quelques miettes : on les retire
appui = 0
for n in ("palace_lantern", "floor_lamp"):
    d = 1 if n == "palace_lantern" else -1
    for x, y, z in np.argwhere(mask(lambda a, p: a == MOD + n)[A]).tolist(): appui += bool(Fr[x, y + d, z])
bouche = 0                                                                # rien en travers du haut et du bas des escaliers
for cx, cz, t, h, y0, y1, v in VOLEES:
    s = Sub(0, 0, 0, t)
    for u in range(-h, h + 1):
        for vv, yy in ((-1, y0 + 1), (-2, y0 + 1), (v, y1 + 1), (v + 1, y1 + 1)): a, b = s.xz(u, vv); n = w.name(cx + a, yy, cz + b); bouche += bool(n) and n.endswith(("_wall", "quartz_block"))
print("escaliers bouchés", bouche)
print("lampes sans appui", appui, "| blocs", int(plein.sum()), "| hauteur", int(np.nonzero(plein.any((0, 2)))[0].max()) + Y0)


# ---- aperçu en image, pour contrôler sans ouvrir le jeu
TEINTES = [("black_concrete", 20, 21, 25), ("white_concrete", 215, 220, 222), ("waxed_oxidized", 80, 160, 130), ("waxed_weathered", 105, 150, 115), ("dark_prismarine", 48, 88, 76), ("prismarine", 100, 160, 150), ("waxed_exposed", 160, 125, 100), ("waxed_c", 196, 108, 78), ("gold", 248, 210, 62), ("ochre", 250, 235, 175),
           ("red_terracotta", 145, 62, 48), ("mosaic", 205, 178, 80), ("lily", 40, 110, 40), ("quartz", 236, 230, 223), ("brick_red", 150, 97, 83), ("mangrove", 118, 50, 46), ("warped", 44, 105, 100), ("acacia", 168, 90, 50), ("cherry_l", 232, 175, 205), ("cherry", 60, 35, 45), ("spruce_leaves", 62, 98, 60), ("spruce", 112, 84, 50), ("dark_oak", 66, 43, 21), ("polished_blackstone", 48, 42, 50), ("grass", 105, 150, 75), ("fern", 100, 145, 70), ("moss", 90, 110, 50),
           ("dirt", 125, 92, 66), ("gravel", 130, 126, 125), ("deepslate", 80, 80, 84), ("tuff", 108, 110, 102), ("calcite", 223, 224, 220), ("diorite", 190, 190, 192), ("andesite", 136, 136, 137), ("water", 50, 90, 190), ("peony", 230, 60, 80), ("orchid", 110, 170, 240), ("chrys", 250, 205, 60), ("ink_lotus", 40, 40, 60), ("podzol", 110, 80, 45), ("azalea", 100, 130, 50), ("vine", 60, 110, 40), ("lantern", 255, 215, 130), ("lamp", 255, 215, 130), ("light", 0, 0, 0), ("smooth_stone", 160, 160, 160), ("stone", 126, 126, 126), ("bricks", 150, 97, 83), ("ctdmod", 190, 120, 60)]
def teinte(n):
    for k, *c in TEINTES:
        if k in n: return c
    return [170, 150, 130]
COL = np.array([teinte(n) if n else [0, 0, 0] for n in nm], float)
def png(path, im):
    h, l = im.shape[:2]; raw = b"".join(b"\0" + im[y].tobytes() for y in range(h)); ch = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    Path(path).write_bytes(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", l, h, 8, 2, 0, 0, 0)) + ch(b"IDAT", zlib.compress(raw, 6)) + ch(b"IEND", b""))
def vue(path, x0, x1, z0, z1, ang, haut=.62, k=4, y0=Y0, y1=TOP):
    """Vue de biais ; ang en degrés, 0 = depuis le nord."""
    sub = A[x0 + X:x1 + X + 1, y0 - Y0:y1 - Y0 + 1, z0:z1 + 1]; vis = (sub > 0) & (np.array([n != "light" for n in nm])[sub]); p = np.pad(vis, 1)
    exp = vis & ~(p[2:, 1:-1, 1:-1] & p[:-2, 1:-1, 1:-1] & p[1:-1, 2:, 1:-1] & p[1:-1, 1:-1, 2:] & p[1:-1, 1:-1, :-2]); I = np.argwhere(exp); c = COL[sub[exp]]
    t = math.radians(ang); X_, Y_, Z_ = I[:, 0] - (x1 - x0) / 2, I[:, 1], I[:, 2] - (z1 - z0) / 2
    u = -X_ * math.cos(t) - Z_ * math.sin(t); d = -Z_ * math.cos(t) + X_ * math.sin(t); e = math.sqrt(1 - haut * haut)
    sx, sy = u * k, (-Y_ * e + -(-d) * haut) * k; o = np.argsort(d * e + Y_ * haut, kind="stable")
    sh = np.where(~p[1:-1, 2:, 1:-1][exp], 1.08, np.where(~p[1:-1, 1:-1, :-2][exp], .82, .64)); sh = sh * (.93 + .14 * ((I[:, 0] * 7 + I[:, 1] * 3 + I[:, 2] * 5) % 4) / 3); c = np.clip(c * sh[:, None], 0, 255)
    sx = np.round(sx - sx.min()).astype(int); sy = np.round(sy - sy.min()).astype(int); im = np.zeros((sy.max() + k + 3, sx.max() + k + 3, 3), np.uint8); im[:] = (178, 200, 222)
    zb = np.full(im.shape[:2], -1e9); dep = (d * e + Y_ * haut)[o]
    for a in range(k + 1):
        for b in range(k + 1): 
            yy, xx = sy[o] + a, sx[o] + b; best = np.full(im.shape[:2], -1e9); np.maximum.at(best, (yy, xx), dep); m = (dep >= best[yy, xx]) & (dep > zb[yy, xx]); im[yy[m], xx[m]] = c[o][m]; zb[yy[m], xx[m]] = dep[m]
    png(path, im)


def exporte(out, NS="wudang_v2"):
    out = Path(out); shutil.rmtree(out / "data" / NS, ignore_errors=True); d = out / "data" / NS; fn = d / "function"; fn.mkdir(parents=True)
    (out / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Secte Wudang v2"}}), encoding="utf8")
    parts = w.save(d / "structure", NS, "p"); FERME.save(d / "structure", NS, "x"); (d / "structure" / "x_0_0_0.nbt").rename(d / "structure" / "secret_ferme.nbt"); parts.sort(key=lambda p: (p[1][1], p[1][2], p[1][0])); parts += CENTRE.save(d / "structure", NS, "coeur", data=DONNEES); t = lambda v: f"~{v}" if v else "~"
    ec = lambda n, s: (fn / f"{n}.mcfunction").write_text(s, encoding="utf8"); M = f"@e[type=marker,tag={NS},limit=1]"; dz = 2; cx = list(range(-X, X, 16)) + [X]; czs = list(range(Z0, Z1, 16)) + [Z1]
    fl_ = "".join(f"execute at {M} run forceload add ~{-X} {t(a + dz)} ~{X} {t(min(a + 192, Z1) + dz)}\n" for a in range(Z0, Z1, 193))
    ec("poser", f"# L'entrée arrive 2 blocs devant toi, vers le sud. Il faut {2 * X + 1} blocs de large et {Z1 + 1} de long.\nkill @e[type=marker,tag={NS}]\nforceload add ~ ~\nsummon marker ~ ~ ~ {{Tags:[\"{NS}\"]}}\nscoreboard objectives add {NS} dummy\nschedule function {NS}:charger 5t\ntellraw @a \"Wudang arrive, environ une minute.\"\n")
    ec("charger", fl_ + f"schedule function {NS}:attendre 40t\n")
    ec("attendre", f"# Rien n'est posé tant que tout le terrain n'est pas chargé : un morceau se perdrait sans message.\nscoreboard players set manque {NS} 1\nexecute at {M} run scoreboard players set manque {NS} 0\n" + "".join(f"execute at {M} unless loaded {t(x)} ~ {t(z + dz)} run scoreboard players set manque {NS} 1\n" for x in cx for z in czs)
       + f"execute if score manque {NS} matches 1 run function {NS}:charger\nexecute if score manque {NS} matches 0 run function {NS}:suite\n")
    ec("suite", "".join(f"schedule function {NS}:etape/{i} {1 + 4 * i}t\n" for i in range(len(parts))) + f"schedule function {NS}:fin {4 * len(parts) + 20}t\n"); (fn / "etape").mkdir()
    for i, (n, (x, y, z)) in enumerate(parts): ec(f"etape/{i}", f"execute at {M} align xyz run place template {n} {t(x)} {t(y - 1)} {t(z + dz)}\n")
    ec("fin", f"execute at {M} run function {NS}:nettoyer\n")
    ec("nettoyer", f"kill @e[type=marker,tag={NS}]\nforceload remove ~ ~\n" + "".join(f"forceload remove ~{-X} {t(a + dz)} ~{X} {t(min(a + 192, Z1) + dz)}\n" for a in range(Z0, Z1, 193)) + "tellraw @a \"Wudang est en place.\"\n")
    print("morceaux", len(parts), out)
