# Colline de bambous creusée d'un puits, pitons ronds autour, sentier en lacets au nord.
wx = TX + 24 * (fbm(1, 44) - .5) + 10 * (noise(4, 13) - .5) + 5 * (noise(90, 5) - .5)
wz = TZ + 24 * (fbm(5, 44) - .5) + 10 * (noise(8, 13) - .5) + 5 * (noise(91, 5) - .5)
rw = np.hypot(wx, wz); aw = np.arctan2(wx, -wz)
bord = 192 + 7 * np.sin(3 * aw + 1) + 5 * np.sin(5 * aw + 2)
H = (L[0] + 3.5 * (fbm(9, 26) - .4)) * (1 - smooth((rw - bord) / 56)) ** 1.1
H = np.maximum(H, (8 + 20 * fbm(12, 34)) * (1 - smooth((rw - 215) / 36)))
PITONS = [(168, -150, 128, 19), (207, -62, 104, 16), (203, 72, 150, 19), (152, 152, 122, 18), (62, 208, 140, 18), (-58, 212, 112, 17), (-150, 156, 148, 20), (-208, 62, 108, 16), (-206, -52, 138, 18), (-152, -158, 118, 19), (-80, -205, 74, 15)]
for i, (px, pz, ph, pr) in enumerate(PITONS):                             # pitons ronds du pays des bambous
    a = np.arctan2(wz - pz, wx - px); d = np.hypot(wx - px, wz - pz) / (pr * (1 + .16 * np.sin(3 * a + i) + .08 * np.sin(5 * a + 2 * i)))
    H = np.maximum(H, ph * np.where(d < .55, 1 - .12 * d ** 2, np.maximum(0, 1.02 - .85 * smooth((d - .55) / .75) - .2 * smooth((d - 1.1) / .8))) * (.92 + .16 * noise(40 + i, 9)))
edge = np.minimum(np.minimum(gx + X, X - gx), np.minimum(gz - Z0, Z1 - gz))
H *= smooth((edge + 14 * (fbm(31, 24) - .5) - 3) / 26) * smooth(edge / 6)
H = np.maximum(0, H); kindof = np.zeros(H.shape, int)                    # 0 nature, 1 cercle, 2 replat naturel, 3 sentier

# un seul sentier, qui tourne autour de la colline en montant doucement, puis la place devant le ravin
VIA = [(240, 104), (214, 88), (182, 72), (144, 58), (104, 46), (66, 38), (34, 33), (12, 35), (0, 44)]
vp = np.array([VIA[0], *VIA, VIA[-1]], float); cx_, cz_ = [], []
for a, b, c, d in zip(vp, vp[1:], vp[2:], vp[3:]):
    for t in np.linspace(0, 1, 160, endpoint=False): q = .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3); cx_.append(q[0]); cz_.append(q[1])
cx_, cz_ = np.array(cx_), np.array(cz_)
al = np.concatenate([[0], np.cumsum(np.hypot(np.diff(cx_), np.diff(cz_)))]); al /= al[-1]
VD, VH = np.full(H.shape, 99.), np.zeros(H.shape)
for x in range(-20, 250):
    for z in range(8, 130):
        q = np.hypot(cx_ - x, cz_ - z); i = int(q.argmin()); VD[x + X, z] = q[i]; VH[x + X, z] = L[0] * np.clip((al[i] - .03) / .85, 0, 1)
m = VD < 16; k_ = smooth((VD - 4) / 12); H[m] = (H * k_ + np.minimum(np.maximum(H, VH - 2), VH + 2 + .9 * VD) * (1 - k_))[m]
m = VD < 4.4; H[m] = np.floor(VH[m]); kindof[m] = 3
m = (RR < 178) & (kindof != 3); H[m] = L[0]; kindof[m] = 2
ANG = (TH + 180) % 360 - 180
CRETE_F = smooth((np.abs(ANG) - 33) / 9)                                  # 0 devant l'entrée, 1 ailleurs : une crête rocheuse ferme le puits
_cr = L[0] + (13 + 13 * noise(333, 24) + 5 * (noise(334, 8) - .5)) * CRETE_F
m = (RR >= 150) & (CRETE_F > .02); H[m] = np.maximum(H, _cr - 27 * smooth((RR - 172 - 8 * (noise(335, 14) - .5)) / 34) * CRETE_F)[m]
kindof[(RR >= 169) & (CRETE_F > .02) & (kindof == 2)] = 0
m = (RR < 216) & (np.abs(ANG) < 13 + 2 * noise(50, 5)); H[m] = L[0]; kindof[m] = 1       # la place et le parvis
RAVIN = (np.abs(RR - 187 - 2.5 * (noise(51, 9) - .5)) < 6.5 * np.sqrt(np.clip(1 - (ANG / 34) ** 2, 0, 1)) + 1.6 * (noise(52, 4) - .5)) & (np.abs(ANG) < 34)
H[RAVIN] = L[0] - 17; kindof[RAVIN] = 1
_hc = H.copy()
for i, r in enumerate(MUR): H[RR < r] = L[i]; kindof[RR < r] = 1
H = np.minimum(H, 154)

fixe = (kindof == 1) | (kindof == 3) | (kindof == 2) & np.all([shift(kindof == 2, a, b) for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))], 0)
_t = (WUDANG / "terrain.py").read_text(encoding="utf8")
exec(compile(_t[_t.index("loin, m = "):_t.index("def boules")], "volume", "exec"))
exec(compile(_t[_t.index("for _ in range(2):  "):], "volume2", "exec"))

H[(RR >= 156) & (RR < 169)] = _hc[(RR >= 156) & (RR < 169)]               # pour raccorder la crête du dedans
