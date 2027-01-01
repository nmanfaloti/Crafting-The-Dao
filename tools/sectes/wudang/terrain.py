# Montagne. D'abord une carte de hauteurs, puis un vrai volume : la paroi avance, recule, fait des ressauts et des surplombs.
wx = gx + 30 * (fbm(1, 44) - .5) + 12 * (noise(4, 13) - .5) + 5 * (noise(90, 5) - .5)
wz = gz + 30 * (fbm(5, 44) - .5) + 12 * (noise(8, 13) - .5) + 5 * (noise(91, 5) - .5)
crete = lambda seed, cell: 1 - 2 * np.abs(noise(seed, cell) - .5)          # arêtes vives, creux larges
H = 3 * fbm(9, 30) * smooth((np.abs(gx) - 40) / 34)
slope_ = np.interp(gz, [0, 60, 110, 150, 206, 322, 350, Z1], [0, 3, 8, 24, 34, 50, 70, 78])
arm = smooth((np.abs(wx) - 46 - 10 * noise(12, 30)) / 46)
H = np.maximum(H, smooth((gz - 100) / 40) * slope_ * (.62 + .4 * fbm(14, 24)) * (1 - smooth((np.abs(wx) - 70) / 50)))
H = np.maximum(H, arm * slope_ * (.3 + .75 * fbm(13, 38) + .5 * crete(15, 30) ** 2))
H = np.maximum(H, (44 + 40 * noise(17, 26)) * smooth((wz - 352 - 16 * noise(18, 30)) / 34))
PEAKS = [(-90, 380, 104, 30), (-58, 398, 124, 24), (60, 408, 104, 26), (92, 376, 84, 30), (-108, 340, 70, 20), (100, 322, 70, 24), (28, 430, 88, 22), (-28, 430, 100, 20), (108, 282, 50, 20), (-112, 288, 46, 18), (104, 190, 38, 20), (-104, 180, 44, 22), (112, 238, 40, 14), (-116, 240, 52, 14)]
for i, (px, pz, ph, pr) in enumerate(PEAKS):
    a = np.arctan2(wz - pz, wx - px); d = np.hypot(wx - px, wz - pz) / (pr * (1 + .22 * np.sin(3 * a + i) + .12 * np.sin(7 * a + 2 * i)))
    H = np.maximum(H, ph * (.72 * np.exp(-d ** 2.8) + .28 * np.exp(-(d / 1.7) ** 2)) * (.78 + .34 * crete(20 + i, 17)))
d = np.sqrt((wx / 40) ** 2 + ((wz - 398) / 33) ** 2)                      # le pic du Sommet d'Or, le plus haut
H = np.maximum(H, (LS - 3 - 5 * noise(19, 7)) * np.where(d < 1, 1, np.maximum(0, 1 - .74 * smooth((d - 1) / .75) - .26 * smooth((d - 1.3) / 1.2))))
edge = np.minimum(np.minimum(gx + X, X - gx), np.minimum(gz - Z0 + 40, Z1 - gz))
H *= smooth((edge + 30 * (fbm(31, 24) - .5) + 6 * (noise(35, 6) - .5) - 4) / 36) ** 1.2 * smooth(edge / 8)

m = 1 - smooth((np.abs(wx + 52) - 6) / 6)                                  # gorge de la cascade
H = np.where((gz > 284) & (gz < 350), H * (1 - m) + np.minimum(H, GO + 3 * noise(120, 5)) * m, H)
m = 1 - smooth((np.abs(wx + 82) - 16) / 12); m = np.where((gz > 290) & (gz < 330), m, 0)       # vide sous la pierre du dragon
H = H * (1 - m) + np.minimum(H, GO + 5 + 9 * noise(121, 9)) * m
za = 354 + 9 * (noise(123, 9) - .5) + 6 * (noise(124, 4) - .5)              # falaise du temple : bord cassé, sommet bosselé
m = smooth((gx + 114) / 12) * (1 - smooth((gx + 46) / 8)); H = np.maximum(H, (74 + 30 * fbm(122, 14)) * smooth((gz - za) / 4) * m * smooth((410 - gz) / 26))
H = np.maximum(0, H); kindof = np.zeros(H.shape, int)                    # 0 nature, 1 pavé, 2 replat naturel, 3 montée
def terrace(mask, y, kind): H[mask] = y; kindof[mask] = kind


warp = lambda cx, cz, rx, rz: ((wx - cx) / rx) ** 2 + ((wz - cz) / rz) ** 2 < 1
cut = lambda x0, x1, z0, z1, c: rect(x0, x1, z0, z1) & (np.minimum(gx - x0, x1 - gx) + np.minimum(gz - z0, z1 - gz) >= c)
flat = rect(-46, 46, 0, 108) & (np.abs(gx) < 40 + 10 * fbm(41, 10)); H[flat] = 0
terrace(warp(-90, 240, 25, 34) | rect(-106, -72, 214, 266), WG, 2)
terrace(warp(90, 240, 25, 32) | rect(72, 106, 208, 262), EG, 2)
terrace(rect(62, 74, 229, 251), EG, 2); terrace(rect(-71, -58, 235, 245), L2, 1); terrace(rect(58, 74, 235, 245), EG, 1)
terrace(rect(-44, 44, 192, 206), L1, 1); terrace(rect(-60, 60, 304, 322), L2, 1)
terrace(cut(-46, 46, 150, 205, 5), L1, 1)
terrace(cut(-60, 60, 206, 321, 5), L2, 1)
terrace(cut(-40, 40, 322, 352, 4), L3, 1)
MACON = kindof == 1                                                       # ici, vrais murs de soutènement ; ailleurs le rocher reste visible
terrace(rect(-104, -62, 333, 352) & (gz > 331 + 5 * noise(125, 6)) & (gx > -103 + 5 * noise(126, 6)) | rect(-70, -62, 334, 346), L3, 1)
xs = np.clip(gx, -20, 20)                                                 # rampes et paliers vers le Sommet d'Or
ra, rb_ = L3 + (20 - xs) * .75, 76 + (xs + 20) * .75
m = rect(-20, 20, 353, 362); H[m] = np.minimum(H, np.maximum(L3, ra - 2))[m]; H[m] = np.maximum(H, ra - 5)[m]; kindof[m] = 2
m = rect(-20, 24, 367, 375); H[m] = np.minimum(np.maximum(H, rb_ - 4), rb_ - 1)[m]; kindof[m] = 2
for z in range(362, 367):                                                 # entre les deux volées
    k = np.clip(1.5 * fbm(130, 9)[:, z] - .45 + (z - 362) * .16, 0, 1); b = (gx[:, z] >= -18) & (gx[:, z] <= 13)
    H[b, z] = (ra[:, z] - 1 + (rb_[:, z] - ra[:, z]) * k)[b]; kindof[b, z] = 2
terrace(rect(14, 28, 350, 363), L3, 1)
terrace(rect(-29, -19, 355, 375), 76, 1)
SOMMET = ((gx / 32) ** 2 + ((gz - 398) / 25) ** 2 < 1)
terrace(SOMMET | rect(21, 31, 366, 390), LS, 1)

# éboulis au pied des parois, par endroits
add = H.copy(); lib_ = kindof == 0
for dx in range(-7, 8):
    for dz in range(-7, 8):
        d = math.hypot(dx, dz)
        if 0 < d <= 7.2: up = shift(H, dx, dz); add = np.where(lib_ & (up - H >= 9), np.maximum(add, np.minimum(up, H + 26) - (3 * d + 26 * (1.15 - noise(110, 11)) + 5 * noise(111, 3))), add)
H = np.where(rect(-108, -40, 284, 334), H, add); H = np.minimum(H, TOP - 14)

# montée aux murs rouges : une courbe, sa distance et sa hauteur (demi-blocs)
t_ = np.linspace(0, 1, 900); cz_ = 106 + 45 * t_; cx_ = 15 * np.sin(t_ * math.pi * 4) * np.minimum(1, np.minimum(t_, 1 - t_) * 8)
al = np.concatenate([[0], np.cumsum(np.hypot(np.diff(cx_), np.diff(cz_)))]); al /= al[-1]
VD, VH = np.full(H.shape, 99.), np.zeros(H.shape)
for x in range(-30, 31):
    for z in range(100, 156):
        q = np.hypot(cx_ - x, cz_ - z); i = int(q.argmin()); VD[x + X, z] = q[i]; VH[x + X, z] = L1 * np.clip((al[i] - .03) / .94, 0, 1)
VD[(gz > 149) & (VD < 99)] = 99
m = VD < 6; H[m] = np.floor(VH[m]); kindof[m] = 3
m = (VD >= 6) & (VD < 12) & (kindof == 0) & (gz > 104); H[m] = np.minimum(H[m], VH[m] + 1 + (VD[m] - 6))

# ---- le volume
fixe = (kindof == 1) | (kindof == 3) | flat | rect(-22, 30, 350, 376)
coeur2 = (kindof == 2) & np.all([shift(kindof == 2, a, b) for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))], 0); fixe |= coeur2
loin, m = np.zeros(H.shape), fixe.copy()
for i in range(8): loin[~m] += 1; m = m | shift(m, 1, 0) | shift(m, -1, 0) | shift(m, 0, 1) | shift(m, 0, -1)
flou = sum(shift(H, a, b) for a in range(-3, 4) for b in range(-3, 4)) / 49
raide = smooth((np.max([np.abs(H - shift(H, a, b)) for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))], 0) / 3 - .9) / 1.1)
raide = np.max([shift(raide, a, b) for a in range(-4, 5, 2) for b in range(-4, 5, 2)], 0); force = raide * smooth(loin / 5)
class Bruit3:
    """Bruit lisse en 3D, une tranche horizontale à la fois."""
    def __init__(self, seed, cell, haut): self.s, self.c, self.h, self.k = seed, cell, haut, {}
    def etage(self, i):
        if i not in self.k: self.k[i] = noise(self.s + i, self.c)
        return self.k[i]
    def __call__(self, y): i, f = divmod((y + 40) / self.h, 1); f = f * f * (3 - 2 * f); return self.etage(int(i)) * (1 - f) + self.etage(int(i) + 1) * f
n1, n2, n3, n4, n5, n6 = Bruit3(1000, 13, 11), Bruit3(1100, 13, 11), Bruit3(1200, 5, 4), Bruit3(1300, 5, 4), Bruit3(1400, 10, 8), Bruit3(1500, 4, 3)
ix, iz = np.indices(H.shape); inc = 14 * noise(131, 60) + 6 * noise(132, 22); pas = 10.
Hi = np.round(H).astype(int); rng = np.random.default_rng(8)
ids = lambda *n: np.array([w.id(b) for b in n], np.uint16)
ROCK = ids("deepslate", "tuff", "andesite", "stone", "andesite", "stone", "diorite", "calcite")
sol3 = np.zeros(w.a.shape, bool)
for y in range(Y0, TOP - 8):
    f = ((y + inc) / pas) % 1; ye = y + force * pas * .75 * (smooth((f - .55) / .4) - f)                    # strates : à-pic, puis replat
    sx, sz = force * (13 * (n1(y) - .5) + 5 * (n3(y) - .5)), force * (13 * (n2(y) - .5) + 5 * (n4(y) - .5))
    h = H[np.clip(np.round(ix + sx), 0, 2 * X).astype(int), np.clip(np.round(iz + sz), 0, Z1).astype(int)]
    s = np.where(fixe | (force < .03), Hi >= y, np.round(h) >= ye); s |= y <= 0; sol3[:, y - Y0] = s
def boules(liste, y0=-99, y1=TOP - 9):
    """Masse rocheuse : des boules qui se fondent, bosselées par le bruit."""
    for y in range(min(int(b[1] - b[3]) for b in liste) - 3, max(int(b[1] + b[3]) for b in liste) + 4):
        if y < y0 or y > y1: continue
        ox, oz = 6 * (n4(y) - .5) + 3 * (n6(y) - .5), 6 * (n3(y) - .5) + 3 * (n6(y + 50) - .5)
        v = sum(np.maximum(0, 1 - ((gx + ox - a) ** 2 + 1.5 * (y - b) ** 2 + (gz + oz - c) ** 2) / (r * 1.45) ** 2) ** 2 for a, b, c, r in liste)
        sol3[:, y - Y0] |= (v + .55 * (n5(y) - .5) + .35 * (n6(y) - .5) > .3) & ~(fixe & (Hi < y) & (gz < 343))
q = random.Random(5)
boules([(-101 + 5.2 * i, 83 + q.uniform(-4, 4) + 5 * math.sin(i * .9), 353 + q.uniform(-2, 3) - 3.4 * math.sin((i + 1) / 9 * math.pi), q.uniform(4.6, 7.4)) for i in range(8)], L3 + 30)      # l'abri au-dessus du temple
boules([(-103 + 5.5 * i, 33 + q.uniform(-7, 6), 334 + q.uniform(-1, 2), q.uniform(6, 9)) for i in range(8)] + [(-62, 34, 343, 6), (-61, 26, 349, 6)], 0, L3 - 1)     # le socle du temple
boules([(-103, 56, 357, 6), (-101, 68, 356, 6), (-64, 58, 358, 6), (-63, 70, 357, 6), (-90, 60, 357, 5), (-74, 66, 357, 5)], L3 + 1)
boules([(-17, 95, 378, 6), (-9, 99, 378, 6), (0, 102, 379, 5), (-24, 90, 380, 7), (-30, 84, 386, 8), (31, 92, 384, 7), (33, 82, 392, 8), (30, 96, 402, 7), (-32, 94, 402, 7)], 86, LS - 1)
# la face sous le Sommet d'Or : contreforts sous les deux volées et autour de la tour
boules([(x, L3 + max(3, (20 - x) * .75 * f), 353.5, q.uniform(3, 5)) for x, f in ((-17, .2), (-14, .65), (-9, .3), (-5, .7), (0, .3), (5, .5), (10, .2))], L3, 74)
boules([(q.uniform(22, 32), y, q.uniform(364, 368), q.uniform(4, 6.5)) for y in range(L3 + 4, LS - 3, 5)] + [(q.uniform(12, 21), y, q.uniform(364, 367), q.uniform(3.5, 6)) for y in range(L3 + 6, LS - 6, 5)] + [(34, y, q.uniform(368, 390), q.uniform(4, 7)) for y in range(L3 + 4, LS - 5, 6)] + [(-30, y, q.uniform(354, 372), q.uniform(4, 6)) for y in range(L3 + 4, 73, 5)] + [(q.uniform(-26, -19), y, 353.5, q.uniform(3, 5)) for y in range(L3 + 4, 72, 6)], L3 - 6, LS - 1)
boules([(-14 + 6 * i, 79 + 4.5 * i + q.uniform(-1, 8), 374, q.uniform(3, 4.6)) for i in range(5)], 77, LS - 1)
# rochers en surplomb sur les autres grandes parois
boules([(58, 74, 372, 8), (64, 80, 378, 9), (72, 62, 362, 7), (-34, 92, 392, 7), (-38, 84, 386, 6), (36, 88, 384, 6), (100, 50, 306, 7), (84, 44, 318, 6)])
for _ in range(2):                                                        # un bloc suit la majorité de ses voisins : plus de miettes ni de trous d'épingle
    n = sol3.astype(np.int8)
    for a in range(3): n = n + np.roll(n, 1, a) + np.roll(n, -1, a)
    libre_ = np.broadcast_to(~fixe[:, None, :], sol3.shape).copy(); libre_ |= (np.arange(sol3.shape[1]) + Y0)[None, :, None] > Hi[:, None, :]; libre_[:, :4] = False
    sol3 = np.where(libre_ & (n < 12), False, np.where(libre_ & (n > 15), True, sol3))
col = np.cumprod(sol3, axis=1).astype(bool); reste = sol3 & ~col; q_ = [tuple(p) for p in np.argwhere(reste & (np.roll(col, 1, 0) | np.roll(col, -1, 0) | np.roll(col, 1, 2) | np.roll(col, -1, 2) | np.roll(col, 1, 1)))]
for p in q_: col[p] = True
while q_:                                                                 # tout ce qui n'est pas accroché à la montagne disparaît
    a, b, c = q_.pop()
    for p in ((a + 1, b, c), (a - 1, b, c), (a, b + 1, c), (a, b - 1, c), (a, b, c + 1), (a, b, c - 1)):
        if 0 <= p[0] < sol3.shape[0] and 0 <= p[1] < sol3.shape[1] and 0 <= p[2] < sol3.shape[2] and sol3[p] and not col[p]: col[p] = True; q_.append(p)
sol3 = col
for y in range(Y0, TOP - 8):
    t = .1 + .6 * y / 118 + .95 * (n5(y) - .5) + .35 * (n1(y) - .5) + .13 * (rng.random(H.shape) - .5)
    w.a[:, y - Y0] = np.where(sol3[:, y - Y0], ROCK[np.digitize(t, (-.1, .06, .2, .36, .5, .78, .92))], 0)
Hs = sol3.shape[1] - 1 - sol3[:, ::-1].argmax(1) + Y0; Hs = np.where(sol3.any(1), Hs, 0)
H = np.where(fixe, Hi, Hs).astype(int)
pente = np.maximum(np.abs(np.gradient(H.astype(float), axis=1)), np.abs(np.gradient(H.astype(float), axis=0)))
soft = (pente < 1.7) & (H < 122); drop_ = np.max([H - np.roll(H, q, a) for q in (1, -1) for a in (0, 1)], 0)
for d in (1, 2):
    m = soft & (drop_ <= d + 1); w.a[ix[m], np.maximum(0, H - d - Y0)[m], iz[m]] = w.id("dirt")
wild = fbm(66, 16) + .25 * (rng.random(H.shape) - .5)
w.a[ix[soft], H[soft] - Y0, iz[soft]] = np.where((wild > .6)[soft], w.id("moss_block"), np.where((wild < .3)[soft], w.id("podzol", [("snowy", "false")]), w.id("grass_block", [("snowy", "false")])))
CORNICHES = np.argwhere(sol3[:, 3:-1] & ~sol3[:, 4:] & (force > .3)[:, None, :]) + [0, 3, 0]              # dessus des ressauts
for a, b, c in CORNICHES.tolist():
    if soft[a, c] and b + Y0 == H[a, c]: continue
    r = n5.etage(3)[a, c] + .35 * (rng.random() - .5)
    if r > .56 and b + Y0 < 118: w.a[a, b, c] = w.id("moss_block") if r > .64 else w.id("grass_block", [("snowy", "false")])
print("relief", "corniches", len(CORNICHES))
