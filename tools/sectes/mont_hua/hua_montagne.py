# Montagne de granit clair, terrasses anciennes et végétation sauvage.
wx = gx + 18 * (fbm(1, 26) - .5) + 8 * (noise(4, 7) - .5) + 3 * (noise(90, 3) - .5)
wz = gz + 18 * (fbm(5, 26) - .5) + 8 * (noise(8, 7) - .5) + 3 * (noise(91, 3) - .5)
H = 2.4 * fbm(9, 30) * smooth((np.abs(gx) - 40) / 30)
arm = smooth((np.abs(wx) - 60 - 8 * noise(12, 30)) / 34)
H = np.maximum(H, arm * (3 + 66 * smooth((gz - 14) / 170)) * (.55 + .85 * fbm(13, 34)))
H = np.maximum(H, 40 * smooth((wz - 192) / 16) * (.8 + .4 * fbm(16, 30)))
H = np.maximum(H, (54 + 34 * noise(17, 22)) * smooth((wz - 206 - 14 * noise(18, 26)) / 22))      # crête qui relie les pics
PEAKS = [(0, 214, 66, 27), (8, 240, 142, 31), (-32, 240, 104, 17), (43, 232, 118, 23), (62, 240, 96, 15), (-66, 226, 98, 25), (-86, 208, 70, 14), (84, 204, 82, 21), (-98, 172, 62, 17), (99, 158, 66, 15), (96, 122, 44, 13), (-104, 128, 42, 13)]
for px, pz, ph, pr in PEAKS:
    d = np.hypot(wx - px + 5 * (noise(98, 6) - .5), wz - pz + 5 * (noise(99, 6) - .5)) / pr
    H = np.maximum(H, ph * np.exp(-d ** 2.6) * (.92 + .16 * fbm(20 + abs(px) % 7, 12)))
edge = np.minimum(np.minimum(gx + X, X - gx), np.minimum(gz - Z0, Z1 - gz))
H *= smooth((edge + 34 * (fbm(31, 24) - .5) + 6 * (noise(35, 6) - .5) - 5) / 38) ** 1.25 * smooth(edge / 7)      # bord irrégulier : jamais un mur droit vers le monde
rib = np.abs(noise(33, 6) - .5) + .5 * np.abs(noise(34, 3) - .5)                       # cannelures verticales du granit
H = np.where(H > 26, H - 11 * smooth((.2 - rib) / .2) * smooth((H - 26) / 20), H)
H = np.maximum(0, np.round(H)).astype(int)

kindof = np.zeros(H.shape, int)                                          # 0 nature, 1 maçonnerie, 2 rocher aplani
def terrace(mask, y, kind): H[mask] = y; kindof[mask] = kind


terrace(rect(-62, 62, Z0 + 3, 34) & (np.abs(gx) < 56 + 8 * fbm(41, 10)), 0, 0)
warp = lambda cx, cz, rx, rz: ((wx + 5 * (noise(97, 5) - .5) - cx) / rx) ** 2 + ((wz - cz) / rz) ** 2 < 1
terrace(warp(-78, 121, 21, 34) | rect(-92, -60, 100, 142) | (((wx + 78) / 14) ** 2 + ((wz - 94) / 10) ** 2 < 1) | rect(-85, -71, 88, 102) | rect(-70, -58, 100, 112), WG, 2)
terrace(warp(79, 114, 21, 33) | rect(60, 92, 92, 136) | rect(58, 70, 108, 120), EG, 2)
for k in (-1, 1):                                        # éperons entre la grande cour et la terrasse haute
    m = (np.abs(gx - k * 44) < 9 + 4 * noise(95, 5)) & (gz > 138) & (gz < 166); H[m & (H < 34)] = np.minimum(L3, 18 + (gz[m & (H < 34)] - 138) * .72).astype(int); kindof[m] = 2
cut = lambda x0, x1, z0, z1, c: rect(x0, x1, z0, z1) & (np.minimum(gx - x0, x1 - gx) + np.minimum(gz - z0, z1 - gz) >= c)
terrace(cut(-57, 57, 30, 75, 5), L1, 1)
terrace(cut(-59, 59, 86, 147, 5), L2, 1); terrace(rect(-40, 40, 74, 90) & (H < L1) , L1, 1)
terrace(rect(-52, 52, 160, 189) | blob(-49, 194, 12, 13, seed=52), L3, 1)
kindof[(gz > 186) & (H == L3)] = 2
m = (gx > -52) & (gx < -8) & (np.abs(gz - 202) < 26)                      # éperon qui porte l'escalier du sommet
lv = L3 + (gx + 50) * 30 / 40
H = np.where(m, np.maximum(H, np.minimum(LS, lv - 1 - 2.4 * np.maximum(0, np.abs(gz - 202) - 4 - 4 * noise(96, 5)))), H).astype(int); kindof[m & (np.abs(gz - 202) < 9) & (H > L3)] = 2
terrace((((gx - 1) / 19) ** 2 + ((gz - 211) / 15) ** 2 < 1 + .5 * (fbm(53, 10) - .5)) | rect(-14, -6, 198, 206), LS, 2)
terrace(rect(4, 26, 188, 191) & (H > L3), L3, 2)

src = np.where(kindof == 2, H, 0); free_ = kindof == 0; add = H.astype(float)     # pied des falaises en ressauts cassés
for dx in range(-7, 8):
    for dz in range(-7, 8):
        d = math.hypot(dx, dz)
        if not 0 < d <= 7.2: continue
        up = shift(src, dx, dz); add = np.where(free_ & (up - H >= 7), np.maximum(add, up - (2.8 * d + 9 * noise(110, 6) + 5 * noise(111, 3) - 3)), add)
H = np.round(add).astype(int); H[rect(-9, 9, Z0, 29)] = 0
med = np.sort(np.stack([shift(H, a, b) for a in (-1, 0, 1) for b in (-1, 0, 1)]), 0)[4]
near1 = np.any([shift(kindof, a, b) != 0 for a in (-1, 0, 1) for b in (-1, 0, 1)], 0)
H = np.where(~near1 & (edge > 1) & (np.abs(med - H) > 1), med, H); H = np.minimum(H, TOP - 12)

ids = lambda *n: np.array([w.id(b) for b in n], np.uint16)
ROCK = ids("andesite", "stone", "diorite", "calcite", "diorite", "stone", "tuff"); base1, base2 = fbm(60, 9), fbm(63, 20)
for y in range(TOP + 1):                                                 # veines verticales claires, comme sur le vrai mont Hua
    m = H >= y
    if not m.any(): break
    q = base1 + .28 * (np.roll(base2, (y // 5, y // 3), (0, 1)) - .5) + .05 * math.sin(y * .35)
    w.a[:, y, :] = np.where(m, ROCK[np.digitize(q, (.33, .42, .48, .55, .61, .69))], 0)
slope = np.maximum(np.abs(np.gradient(H.astype(float), axis=1)), np.abs(np.gradient(H.astype(float), axis=0)))
ix, iz = np.indices(H.shape); soft = (slope < 1.7) & (H < 118)
drop_ = np.max([H - np.roll(H, q, a) for q in (1, -1) for a in (0, 1)], 0)
for d in (1, 2):
    m = soft & (H - d >= 0) & (drop_ <= d); w.a[ix[m], (H - d)[m], iz[m]] = w.id("dirt")
wild = noise(66, 9) + .5 * noise(67, 3)
w.a[ix[soft], H[soft], iz[soft]] = np.where(((wild > 1.1) | (drop_ >= 1) & (noise(68, 2) > .4))[soft], w.id("moss_block"), np.where((wild < .42)[soft], w.id("coarse_dirt"), w.id("grass_block", [("snowy", "false")])))
