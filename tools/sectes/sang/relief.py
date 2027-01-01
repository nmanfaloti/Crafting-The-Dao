# Le canyon, la rivière, les quartiers posés sur la pente et les chemins qui les relient.
def zc(x): return 282 - 66 * ((x + 40) / 330) ** 2                        # le milieu de la vallée, courbe comme une lame
def ZC(x): return round(float(zc(x)))
_lx = np.arange(-380, 381); _lt = np.interp(_lx, [-350, -312, -290, -225, -190, -120, -40, 60, 150, 215, 270, 305, 330], [60, 34, 21, 20, 50, 82, 102, 112, 102, 84, 60, 30, 4]); _lt[12:-12] = np.convolve(_lt, np.ones(25) / 25, 'valid')
def larg(x): return np.interp(x, _lx, _lt)
def riv(x): return np.interp(x, [-312, -290, -230, -150, -40, 20, 130, 215], [12, 8, 8, 10, 11, 13, 11, 9])
EAU_Y, SOL0 = 12, 13
AX, AZ = 60, ZC(60)                                                       # l'arbre
OX, OZ = 238, ZC(238)                                                     # l'autel
S_ = gz - zc(gx); W = larg(gx) + 16 * (fbm(61, 30) - .5) * np.clip((larg(gx) - 18) / 30, 0, 1); RV = riv(gx) + 3 * (fbm(62, 16) - .5)
d_ = np.abs(S_) + 7 * (fbm(63, 20) - .5) * np.clip((np.abs(S_) - 14) / 20, 0, 1)
monte = np.interp(gx, [-350, -225, -150, -40, 150, 230, 300], [.05, .1, .6, 1, 1, .55, .3])
t = np.clip((d_ - RV - 8) / np.maximum(6, W - RV - 8), 0, 1)
fond = SOL0 + monte * (26 * t ** 1.1 + (6 * (fbm(64, 24) - .5) + 3.2 * (fbm(91, 8) - .5)) * smooth(t * 4))
crete = 72 + 22 * fbm(65, 44) + 12 * np.exp(-((gx - AX) / 120.) ** 2)
c = np.clip((d_ - W) / 24, 0, 1); q = c * 4; c = (np.floor(q) + smooth((q - np.floor(q)) * 2.6)) / 4         # parois en gradins, comme des couches de chair
H = fond + (crete - fond) * np.minimum(c, 1)
bord = np.minimum(np.minimum(gx + X, X - gx), np.minimum(gz, Z1 - gz)); b2 = np.minimum(bord, 210 * (1 - (np.abs((gx + 4) / 346) ** 2.5 + np.abs((gz - 254) / 246) ** 2.5) ** .4)) + 30 * (fbm(66, 40) - .5) + 8 * (fbm(69, 12) - .5)
H = np.minimum(H, SOL0) * smooth((b2 + 8) / 20) * smooth(bord / 14) + np.maximum(0, H - SOL0) * smooth((b2 - 2) / 44) ** .9 * smooth(bord / 14)

H = np.maximum(H, 66 * smooth(1.25 * (1 - np.hypot((gx - 320) / 34, (gz - ZC(308)) / 58))) * smooth((gx - 296) / 14) * smooth(bord / 12))      # le fond du canyon, d'où sort la source
RA = np.hypot(gx - AX, gz - AZ); RO = np.hypot(gx - OX, gz - OZ); RP = np.hypot(gx + 298, gz - ZC(-298))
RAw = RA + 5 * (fbm(67, 12) - .5)
EAU = (np.abs(S_ + 5 * (fbm(68, 40) - .5)) < RV) & (gx > -300) & (gx < 226) | (RP < 14) | (RAw < 37) | (RO < 26) | (np.abs(S_) < 5) & (gx > 230) & (gx < 290) | (np.hypot((gx - 284) / 14, (gz - ZC(284)) / 11.5) + .5 * (fbm(92, 7) - .5) < 1)
EAU &= ~(RAw < 24) & ~(RO < 17)
ILE = (RAw < 24) | (RO < 17)
près = EAU.copy()
for _ in range(3): près = près | shift(près, 1, 0) | shift(près, -1, 0) | shift(près, 0, 1) | shift(près, 0, -1)
_q = 62 * smooth((gx - 297) / 20) * smooth((346 - gx) / 24) * smooth((44 - np.abs(S_)) / 26); _q = (np.floor(_q / 8) + smooth((_q / 8 % 1) * 2.4)) * 8; H = np.maximum(H, SOL0 * smooth((346 - gx) / 16) * (_q > 0) + _q + 4 * (fbm(93, 9) - .5) * (_q > 3))      # la butte d'où sort l'artère tranchée
H = np.where(ILE | près, SOL0, H); H = np.where((RA < 50) | (RO < 34) & (gx < 268), np.clip(H, SOL0, SOL0 + np.maximum(0, (np.minimum(RA - 38, 99) if False else RA - 38)) * .5 + (RA > 50) * 99), H)

# ---- les quartiers : (nom, x, écart à la rivière, rayon le long, rayon en travers, bâtiments)
# bâtiment : (nom, demi-largeur, demi-profondeur, étages, thème)
Q = [
 ("serviteurs", -165, -36, 38, 22, [("maison commune", 6, 4, 2, "dortoir"), ("cuisine des serviteurs", 5, 4, 1, "cuisine"), ("logis des porteurs", 4, 4, 2, "dortoir"), ("logis des lavandières", 5, 4, 2, "dortoir"), ("grenier", 4, 3, 2, "reserve"), ("logis des bateliers", 5, 4, 2, "dortoir"), ("lavoir", 4, 3, 1, "reserve")]),
 ("disciples", -75, -54, 42, 30, [("réfectoire", 9, 6, 1, "refectoire"), ("dortoir de l'aube", 7, 5, 3, "dortoir"), ("dortoir du soir", 7, 5, 3, "dortoir"), ("salle d'étude", 6, 5, 2, "etude"), ("logis des aînés", 5, 4, 2, "dortoir"), ("maison de thé", 5, 4, 1, "the"), ("cuisine", 5, 4, 1, "cuisine"), ("dortoir du midi", 6, 5, 2, "dortoir"), ("réserve de grain", 4, 3, 2, "reserve")]),
 ("soins", 18, -76, 30, 24, [("infirmerie", 8, 5, 2, "soins"), ("bains de sang", 8, 6, 1, "bains"), ("banque de sang", 5, 4, 1, "sang"), ("logis des soigneurs", 5, 4, 2, "dortoir"), ("herboristerie", 5, 4, 1, "pilules")]),
 ("élite", 108, -66, 36, 30, [("logis de l'élite", 6, 5, 3, "elite"), ("maison du calice", 5, 5, 2, "elite"), ("maison des veines", 6, 4, 2, "elite"), ("salle des pilules", 6, 5, 1, "pilules"), ("maison de la rose", 5, 4, 2, "elite"), ("maison du croissant", 5, 4, 2, "elite")]),
 ("anciens", 186, -46, 30, 24, [("conseil des anciens", 8, 6, 2, "conseil"), ("premier ancien", 5, 5, 2, "ancien"), ("deuxième ancien", 5, 4, 2, "ancien"), ("troisième ancien", 5, 4, 2, "ancien")]),
 ("forges", -165, 37, 38, 22, [("forge des faux", 7, 5, 1, "forge"), ("fonderie", 5, 4, 1, "forge"), ("logis des forgerons", 5, 4, 2, "dortoir"), ("réserve de fer", 4, 4, 1, "reserve"), ("affûteurs", 5, 4, 1, "armes"), ("charbonnerie", 4, 3, 1, "reserve")]),
 ("combat", -72, 56, 42, 30, [("salle des faux", 10, 7, 1, "armes"), ("logis des lames", 7, 5, 3, "dortoir"), ("tour de guet", 6, 6, 3, "garde"), ("armurerie", 5, 4, 2, "armes"), ("logis des duellistes", 6, 5, 2, "dortoir"), ("infirmerie de combat", 5, 4, 1, "soins")]),
 ("prisons", 14, 72, 32, 28, [("grande prison", 13, 13, 1, "prison"), ("poste des geôliers", 5, 4, 2, "garde"), ("raffinerie des corps", 9, 6, 2, "raffinerie"), ("morgue", 5, 4, 1, "morgue")]),
 ("savoirs", 116, 66, 36, 28, [("bibliothèque interdite", 7, 6, 3, "etude"), ("logis des bourreaux", 6, 5, 2, "elite"), ("laboratoire du sang", 6, 5, 2, "sang"), ("maison des masques", 5, 4, 2, "elite"), ("logis des scribes", 5, 4, 2, "dortoir")]),
 ("gardiens", 192, 42, 26, 20, [("logis des fossoyeurs", 5, 4, 2, "dortoir"), ("chapelle des os", 6, 5, 1, "chapelle"), ("quatrième ancien", 5, 4, 2, "ancien")]),
]
PLACES, BATIS = {}, []
pris = np.zeros(H.shape, bool); pris |= près | ILE | (d_ < RV + 13) | (d_ > W - 4) | (RA < 52) | (RO < 40) | (bord < 40)
libre_pour = lambda i0, i1, k0, k1: not pris[i0:i1, k0:k1].any()
def aplat(i0, i1, k0, k1, y, m=9):
    """Replat à la hauteur y, raccordé en pente douce autour."""
    a, b, e, f = max(0, i0 - m), min(2 * X, i1 + m), max(0, k0 - m), min(Z1, k1 + m); gi, gk = np.ogrid[a:b + 1, e:f + 1]
    q = np.maximum(np.maximum(i0 - gi, gi - i1), np.maximum(k0 - gk, gk - k1)); q = np.maximum(q, 0); l = H[a:b + 1, e:f + 1]; l[:] = np.clip(l, y - q * 1.1, y + q * 1.1)
FIXE = np.full(H.shape, -99.); qr = random.Random(41)
# réservés avant les maisons : terrain d'entraînement, bassins, cimetière, côtes, pieds des ponts-artères
YARD = (-108, ZC(-108) + 34, 17); BASSINS = (62, ZC(62) + 64); TOMBES = (262, ZC(262) - 30)
def rond(x, z, r): pris[np.hypot(gx - x, gz - z) < r] = True
COTES = [(x, sg) for x in range(-46, 20, 13) for sg in (-1, 1)]
for x, sg in COTES: rond(x, ZC(x) + sg * (float(riv(x)) + 15), 5)
rond(YARD[0], YARD[1], YARD[2] + 5); rond(*BASSINS, 27); GARD = (246, OZ - 46); rond(*GARD, 15); rond(AX, AZ - 90, 9); rond(AX, AZ + 86, 9)
for nom, qx, qs, rx, rs, bs in Q:
    pz = ZC(qx) + qs; best = min(((x, z) for x in range(qx - 14, qx + 15, 2) for z in range(pz - 10, pz + 11, 2) if not pris[x + X - 8:x + X + 9, z - 8:z + 9].any()), key=lambda p: math.hypot(p[0] - qx, p[1] - pz), default=None)
    assert best, nom
    px, pz = best; y = round(float(np.median(H[px + X - 6:px + X + 7, pz - 6:pz + 7]))); PLACES[nom] = (px, y, pz); rond(px, pz, 8)
    for bn, B, Dv, n, th in sorted(bs, key=lambda b: -b[1] * b[2]):
        top = None
        for essai_ in range(4000):
            if top and essai_ > 1600: break
            k_ = .6 if essai_ < 1600 else 1.1; x, z = round(px + qr.gauss(0, rx * k_)), round(pz + qr.gauss(0, rs * k_)); v = (px - x, pz - z)
            t_ = min(range(4), key=lambda k: -(lambda p: p[0] * v[0] + p[1] * v[1])(Sub(0, 0, 0, k).xz(0, -1)))
            hx, hz = (B, Dv) if t_ % 2 == 0 else (Dv, B); i, k = x + X, z
            if not (40 < i < 2 * X - 40 and 30 < k < 470) or not libre_pour(i - hx - 3, i + hx + 4, k - hz - 3, k + hz + 4): continue
            fx, fz = Sub(0, 0, 0, t_).xz(0, -Dv - 4)
            if pris[i + fx, k + fz] and math.hypot(x + fx - px, z + fz - pz) > 8: continue
            z_ = H[i - hx - 1:i + hx + 2, k - hz - 1:k + hz + 2]; e = float(z_.max() - z_.min()); sc = math.hypot(*v) * (rs / rx if abs(v[0]) > abs(v[1]) else 1) + 1.5 * e + 1.5 * abs(H[min(2 * X, max(0, i + 2 * fx)), min(Z1, max(0, k + 2 * fz))] - np.median(z_)) + qr.random() * 9
            if e < (13 if essai_ < 1600 else 19) and (top is None or sc < top[0]): top = sc, x, z, t_, hx, hz, round(float(np.median(z_)))
        assert top, (nom, bn, "pas de place")
        _, x, z, t_, hx, hz, by = top; BATIS.append(dict(q=nom, nom=bn, x=x, z=z, y=by, t=t_, B=B, Dv=Dv, n=n, th=th, hx=hx, hz=hz)); pris[x + X - hx - 2:x + X + hx + 3, z - hz - 2:z + hz + 3] = True
        fx, fz = Sub(0, 0, 0, t_).xz(0, -Dv - 3); pris[x + X + fx - 1:x + X + fx + 2, z + fz - 1:z + fz + 2] = True
for b in BATIS: aplat(b["x"] + X - b["hx"] - 2, b["x"] + X + b["hx"] + 2, b["z"] - b["hz"] - 2, b["z"] + b["hz"] + 2, b["y"])
for x, y, z in PLACES.values(): aplat(x + X - 6, x + X + 6, z - 6, z + 6, y)
yy = round(float(np.median(H[YARD[0] + X - 9:YARD[0] + X + 9, YARD[1] - 9:YARD[1] + 9]))); YARD = (*YARD, yy); aplat(YARD[0] + X - 16, YARD[0] + X + 16, YARD[1] - 16, YARD[1] + 16, yy, 14)
yb = SOL0 + 4; aplat(BASSINS[0] + X - 16, BASSINS[0] + X + 16, BASSINS[1] - 12, BASSINS[1] + 12, yb, 12)
yg = round(float(np.median(H[GARD[0] + X - 9:GARD[0] + X + 9, GARD[1] - 9:GARD[1] + 9]))); aplat(GARD[0] + X - 12, GARD[0] + X + 12, GARD[1] - 12, GARD[1] + 12, yg, 12)      # cercle plat des gardiens, au cimetière
PIED_N, PIED_S = (AX, AZ - 90), (AX, AZ + 86)                              # où les ponts-artères touchent les rives
YN, YS = (round(float(H[a + X, b])) for a, b in (PIED_N, PIED_S))
for (a, b), y in ((PIED_N, YN), (PIED_S, YS)): aplat(a + X - 5, a + X + 5, b - 5, b + 5, y)
bloc = np.zeros(H.shape, bool)
for b in BATIS: i, k = b["x"] + X, b["z"]; bloc[i - b["hx"] - 1:i + b["hx"] + 2, k - b["hz"] - 1:k + b["hz"] + 2] = True
def fige(i0, i1, k0, k1, y): H[i0:i1 + 1, k0:k1 + 1] = y; FIXE[i0:i1 + 1, k0:k1 + 1] = y
for x, y, z in PLACES.values(): m = np.hypot(gx - x, gz - z) < 6.5; H[m] = y; FIXE[m] = y
fige(PIED_N[0] + X - 4, PIED_N[0] + X + 4, PIED_N[1] - 4, PIED_N[1] + 4, YN); fige(PIED_S[0] + X - 4, PIED_S[0] + X + 4, PIED_S[1] - 4, PIED_S[1] + 4, YS)
m = np.hypot(gx - YARD[0], gz - YARD[1]) < YARD[2]; H[m] = yy; FIXE[m] = yy; m = np.hypot(gx - GARD[0], gz - GARD[1]) < 13; H[m] = yg; FIXE[m] = yg; fige(BASSINS[0] + X - 15, BASSINS[0] + X + 15, BASSINS[1] - 11, BASSINS[1] + 11, yb)
for b in BATIS:
    i, k = b["x"] + X, b["z"]; fige(i - b["hx"] - 2, i + b["hx"] + 2, k - b["hz"] - 2, k + b["hz"] + 2, b["y"]); fx, fz = Sub(0, 0, 0, b["t"]).xz(0, -b["Dv"] - 3); fige(i + fx - 1, i + fx + 1, k + fz - 1, k + fz + 1, b["y"]); b["porte"] = (b["x"] + fx, b["z"] + fz)

# ---- chemins : (distance au bord du chemin, hauteur au demi-bloc)
VD, VH = np.full(H.shape, 99.), np.zeros(H.shape); RES = {}               # RES : cases du réseau -> hauteur
CHEMINS = []
def trace(pts, h, r):
    CHEMINS.append((pts, h, r))
    for (x, z), y in zip(pts, h):
        RES[x, z] = y
        for a in range(-6, 7):
            for b in range(-6, 7):
                i, k = x + a + X, z + b
                if 0 <= i <= 2 * X and 0 <= k <= Z1:
                    e = math.hypot(a, b) - r
                    if e < VD[i, k]: VD[i, k] = e; VH[i, k] = y
def profil(pts, h, p=.42):
    """Pente d'un demi-bloc par pas au plus, sans bouger les deux bouts."""
    n = len(pts); s = np.concatenate([[0], np.cumsum([math.dist(a, b) for a, b in zip(pts, pts[1:])])]); h = np.array(h, float); a, b = h[0], h[-1]
    if n > 8: k = np.ones(7) / 7; h[3:-3] = np.convolve(h, k, "valid")
    pente = max(p, abs(a - b) / max(1, s[-1]) * 1.02); h = np.clip(h, np.maximum(a - pente * s, b - pente * (s[-1] - s)), np.minimum(a + pente * s, b + pente * (s[-1] - s)))
    for i in range(1, n): h[i] = min(max(h[i], h[i - 1] - pente * (s[i] - s[i - 1])), h[i - 1] + pente * (s[i] - s[i - 1]))
    for i in range(n - 2, -1, -1): h[i] = min(max(h[i], h[i + 1] - pente * (s[i + 1] - s[i])), h[i + 1] + pente * (s[i + 1] - s[i]))
    if pente > .8: print("  chemin raide", pts[0], pts[-1], round(pente, 2))
    return np.round(h * 2) / 2
def ligne(via):
    pts = []
    for (a, b), (e, f) in zip(via, via[1:]):
        n = int(math.dist((a, b), (e, f)) * 1.5) + 1
        for i in range(n + 1):
            p = round(a + (e - a) * i / n), round(b + (f - b) * i / n)
            if not pts or p != pts[-1]: pts.append(p)
    return pts
def cherche(dep, r=1.7, but=None):
    """Le chemin le plus doux jusqu'au réseau (ou jusqu'à but)."""
    file, vus, de = [(0, dep)], {dep: 0}, {}
    while file:
        c, (x, z) = heapq.heappop(file)
        if c > vus[x, z]: continue
        if (x, z) != dep and ((x, z) in RES if but is None else (x, z) == but): break
        h0 = H[x + X, z]
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                p = x + a, z + b
                if p == (x, z) or not (0 < p[0] + X < 2 * X and 0 < p[1] < Z1) or bloc[p[0] + X, p[1]] and p != dep or EAU[p[0] + X, p[1]] or p[0] > 215 and False: continue
                l = math.hypot(a, b); dh = abs(H[p[0] + X, p[1]] - h0); n = c + l * (.3 if but and p in RES else 1) * (1 + .25 * bloc[max(0, p[0] + X - 2):p[0] + X + 3, max(0, p[1] - 2):p[1] + 3].any()) + 5 * dh + 30 * max(0, dh - 1.2 * l)
                if n < vus.get(p, 1e9): vus[p] = n; de[p] = (x, z); heapq.heappush(file, (n, p))
    else: raise AssertionError(("sans issue", dep, but))
    pts = [(x, z)]
    while pts[-1] != dep: pts.append(de[pts[-1]])
    pts.reverse(); h = [H[x + X, z] for x, z in pts]; h[-1] = RES[pts[-1]] if but is None else h[-1]
    fx_ = lambda p: FIXE[p[0] + X, p[1]]
    while len(pts) > 2 and fx_(pts[0]) == fx_(pts[1]) > -9: pts.pop(0); h.pop(0)          # la pente commence au bord du replat, pas dedans
    while but and len(pts) > 2 and fx_(pts[-1]) == fx_(pts[-2]) > -9: pts.pop(); h.pop()
    if but is None: trace(pts, profil(pts, h), r); return
    run = []                                                              # la rue suit les chemins déjà là : on ne trace que les morceaux neufs
    for i, p in enumerate(pts):
        neuf = p not in RES or i in (0, len(pts) - 1)
        if neuf: run.append(i)
        if run and (not neuf or i == len(pts) - 1):
            a_, b_ = max(0, run[0] - 1), min(len(pts) - 1, run[-1] + 1); m_ = pts[a_:b_ + 1]; k_ = [RES.get(q, h[a_ + j]) for j, q in enumerate(m_)]; run = []
            if len(m_) > 2: trace(m_, profil(m_, k_), r)
def quai(sg, x0, x1):
    via = []
    for x in range(x0, x1 + 1, 6):
        s = float(riv(x)) + 6.5 + 1.5 * math.sin(x / 17); dx = x - AX
        if abs(dx) < 46: s = max(s, math.sqrt(46 ** 2 - dx ** 2) - 0)
        via.append((x, round(float(zc(x)) + sg * s)))
    return via
entree = [(-347, ZC(-347)), (-334, ZC(-334) - 5), (-322, ZC(-322) - 14), (-312, ZC(-312) - 21), (-298, ZC(-298) - 20), (-288, ZC(-288) - 15)]
p = ligne(entree + quai(-1, -282, 210) + [(219, OZ - 30), (232, OZ - 33), (OX, OZ - 31)]); trace(p, profil(p, [0 if i == 0 else SOL0 for i in range(len(p))]), 2.6)
p = ligne(quai(1, -214, 210) + [(219, OZ + 30), (232, OZ + 33), (OX, OZ + 31)]); trace(p, [float(SOL0)] * len(p), 2.6)
for x, y, z in PLACES.values():
    cherche((x, z), 2.2)
    for a in range(-5, 6):
        for b in range(-5, 6):
            if math.hypot(a, b) < 5.5: RES[x + a, z + b] = y
_pl = list(PLACES.values())
for i, j in ((0, 1), (1, 2), (2, 3), (3, 4), (5, 6), (6, 7), (7, 8), (8, 9)): cherche((_pl[i][0], _pl[i][2]), 2, (_pl[j][0], _pl[j][2]))      # une rue haute relie les quartiers d'une rive
for a in (PIED_N, PIED_S, (YARD[0], YARD[1]), BASSINS, GARD): cherche(a, 2.2)
for b in sorted(BATIS, key=lambda b: -b["B"]): cherche(b["porte"])
inner, sho = (VD < 0) & ~EAU, (VD >= 0) & (VD < 4) & ~EAU & (FIXE < -9)
H = np.where(inner & (FIXE < -9), np.floor(VH), H); H = np.where(sho, np.clip(H, VH - VD * 1.1, VH + VD * 1.2), H)
ROUTE = inner & (FIXE < -9)
H = np.maximum(0, np.round(H)).astype(int); H[EAU] = EAU_Y - 3

# ---- on remplit : la roche est faite de couches, chair sombre et filets d'os
COUCHES = ["red_terracotta"] * 4 + ["terracotta"] * 3 + ["granite"] * 2 + ["red_terracotta"] * 3 + ["white_terracotta"] + ["brown_terracotta"] * 2 + ["terracotta"] * 4 + ["nether_wart_block"] + ["red_terracotta"] * 3 + ["packed_mud"] * 2 + ["bone_block"] + ["terracotta"] * 3
def pid(n): return w.id(n, [("axis", "y")] if n in ("bone_block", "crimson_hyphae") else [("snowy", "false")] if n in ("grass_block", "podzol") else [])
cid = np.array([pid(n) for n in COUCHES], np.uint16); onde = (9 * fbm(70, 60) + 2.5 * noise(71, 7)).astype(int)
for y in range(Y0, int(H.max()) + 1):
    m = (H >= y) & (H > 0); w.a[:, y - Y0, :][m] = cid[(y + onde[m]) % len(cid)]
def roche(x, y, z): return COUCHES[(y + int(onde[x + X, z])) % len(COUCHES)] if 0 <= z <= Z1 and abs(x) <= X else "terracotta"
gH = np.maximum(np.maximum(abs(H - shift(H, 1, 0)), abs(H - shift(H, -1, 0))), np.maximum(abs(H - shift(H, 0, 1)), abs(H - shift(H, 0, -1))))
doux = (gH <= 2) & ~EAU & (H > 0); m1, m2 = fbm(72, 18), noise(74, 3)
sang = np.interp(gx, [-230, -60, 40], [.0, .35, 1.])                       # discret à l'entrée, intense près du coeur
surf = np.where(m1 + .5 * sang * m2 > .72, pid("crimson_nylium"), np.where(m1 < .36, pid("podzol"), np.where(m2 > .8, pid("coarse_dirt"), np.where(m2 < .1, pid("moss_block"), pid("grass_block")))))
surf = np.where((près | (VD < 1.5)) & (m2 < .6), pid("terracotta"), surf)
ii, kk = np.nonzero(doux); w.a[ii, H[ii, kk] - Y0, kk] = surf[ii, kk]
for y in (EAU_Y - 2, EAU_Y - 1, EAU_Y): w.a[:, y - Y0, :][EAU] = w.id("water", [("level", "0")])
SOLS = ("grass_block", "moss_block", "podzol", "coarse_dirt", "crimson_nylium", "terracotta")
PAVES = [["packed_mud", "mud_bricks", "coarse_dirt", "granite"], ["polished_granite", "mud_bricks", "granite", "bricks"], ["polished_granite", "mud_bricks", "polished_granite", "granite"]]
DEMI = ["mud_brick_slab", "polished_granite_slab", "polished_granite_slab"]
def pave(x, z):
    q = rn(x, z) + .0; k = 0 if x < -130 else 1 if x < 0 else 2; k = min(2, max(0, k + (1 if rn(z, x) > .72 else -1 if rn(z, x) < .28 else 0))) if abs(x + 130) < 16 or abs(x) < 16 else k
    return PAVES[k][0 if q < .42 else 1 if q < .72 else 2 if q < .93 else 3], DEMI[k]
def pose_sol(x, y, z, n): w.put(x, y, z, n, **({"axis": "y"} if n == "bone_block" else {}))
for i, k in np.argwhere(ROUTE).tolist():
    x, z = i - X, k; y = H[i, k]; n, dm = pave(x, z)
    if VD[i, k] > -.7 and rn(x * 3, z * 5) < .35: continue
    pose_sol(x, y, z, n)
for i, k in np.argwhere(ROUTE & (VH % 1 > 0)).tolist(): w.put(i - X, H[i, k] + 1, k, pave(i - X, k)[1], **SL)
MARCHE, MURET = ["mud_brick_stairs", "polished_granite_stairs", "polished_granite_stairs"], ["mud_bricks", "polished_granite", "polished_granite"]
zon = lambda x: 0 if x < -130 else 1 if x < 0 else 2
for i, k in np.argwhere(ROUTE).tolist():                                  # une vraie marche là où le chemin monte d'un bloc entier ; un muret là où il entaille ou surplombe la pente
    x, z = i - X, k; y = H[i, k]
    for (a, b), f in zip(N4, ("west", "east", "north", "south")):
        if not (0 <= i + a <= 2 * X and 0 <= k + b <= Z1): continue
        if ROUTE[i + a, k + b]:
            if VH[i + a, k + b] - VH[i, k] >= 1 and VH[i, k] % 1 == 0: w.put(x, y + 1, z, MARCHE[zon(x)], facing=f, half="bottom")
        elif not EAU[i + a, k + b] and FIXE[i + a, k + b] < -9:
            d = H[i + a, k + b] - y
            if d > 1: w.fill(x + a, y, z + b, x + a, y + min(d, 4), z + b, MURET[zon(x)])
            elif d < -1: w.fill(x, max(H[i + a, k + b], y - 4), z, x, y - 1, z, MURET[zon(x)]); w.put(x, y + 1, z, "granite_wall" if zon(x) else "mud_brick_wall", waterlogged="false") if VD[i, k] > -.9 else None
for x, y, z in PLACES.values():
    for a in range(-7, 8):
        for b in range(-7, 8):
            if math.hypot(a, b) < 6.4: pose_sol(x + a, y, z + b, pave(x + a, z + b)[0] if math.hypot(a, b) < 5.3 else "mud_bricks")
OCC = set(); LIEUX = []
def lieu(n, x, y, z): LIEUX.append((n, x, y, z))
def vide(x, y, z, n=1): return all(w.get(x, y + c, z) is None for c in range(n))
def pont(x0, z0, x1, z1, y0, y1, l, haut, sol="red_nether_bricks", bord_="smooth_quartz"):
    """Pont courbe, assez haut pour qu'une barque passe dessous."""
    n = math.dist((x0, z0), (x1, z1)); ux, uz = (x1 - x0) / n, (z1 - z0) / n; R = int(l) + 2; faits = {}
    for x in range(min(x0, x1) - R, max(x0, x1) + R + 1):
        for z in range(min(z0, z1) - R, max(z0, z1) + R + 1):
            a, b = (x - x0) * ux + (z - z0) * uz, abs((z - z0) * ux - (x - x0) * uz)
            if 0 <= a <= n and b < l + .5:
                e = min(1, a / n); h = y0 + (y1 - y0) * e + min(haut, .5 * min(a, n - a)); h2 = int(round(h * 2)); y = h2 // 2
                w.fill(x, y + 1, z, x, y + 6, z, None); w.put(x, y, z, bord_ if b > l - .5 else sol); w.put(x, y - 1, z, "mangrove_planks")
                if b > l - .5: w.put(x, y + 1, z, "nether_brick_fence", waterlogged="false") if 1 < a < n - 1 else None
                elif h2 % 2: w.put(x, y + 1, z, "red_nether_brick_slab", **SL)
                OCC.add((x, z))
    for a, b in ((x0, z0), (x1, z1)): lieu("bout de pont", a, y0 + 1, b)
for x in (-206, -122, -24, 142, 205):                                     # ponts entre les deux quais
    a = next(z for z in range(ZC(x), 0, -1) if (x, z) in RES or VD[x + X, z] < -1.5); b = next(z for z in range(ZC(x), Z1) if VD[x + X, z] < -1.5); pont(x, a, x, b, SOL0, SOL0, 2, 4)
for a in (-135, 135, -45, 45): e, f = math.cos(math.radians(a)), math.sin(math.radians(a)); pont(round(AX + 21 * e), round(AZ + 21 * f), round(AX + 45 * e), round(AZ + 45 * f), SOL0, SOL0, 2, 3)
for sg in (-1, 1): pont(OX, OZ + sg * 14, OX, OZ + sg * 31, SOL0, SOL0, 2, 2)
print("bâtiments", len(BATIS), "chemins", len(CHEMINS), "eau", int(EAU.sum()), "crête", int(H.max()))
