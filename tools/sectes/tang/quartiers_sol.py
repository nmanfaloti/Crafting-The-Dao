# Cercles 1 et 2 : une vraie pente de 66 à 86, une crête rocheuse autour, des hameaux sur pilotis et des ruelles qui suivent le terrain.
def P_(a, r): t = math.radians(a); return round(r * math.sin(t)), round(-r * math.cos(t))
ILOTS.update({"G": (86, (0, 0, 0), ("polished_andesite", "stone_bricks")), "H": (66, (0, 0, 0), ("polished_andesite", "tuff_bricks"))})
# lieux posés à la main : x, z, porte (0 nord, 1 est, 2 sud, 3 ouest), sol, demi-largeurs du replat (x, z)
POS = {"accueil": (54, -127, 3, 86, 12, 13), "salle d'armes": (134, -20, 0, 86, 13, 12), "infirmerie": (130, 22, 270, 86, 12, 12), "réfectoire": (70, 126, 3, 86, 14, 17), "cuisines": (37, 149, 1, 86, 13, 12), "grenier": (42, 127, 90, 86, 11, 11),
       "bains": (-131, -30, 1, 86, 13, 12), "atelier": (-116, -72, 90, 86, 12, 12), "salle des arts martiaux": (37, -96, 3, 66, 14, 15), "école": (93, 32, 2, 66, 12, 13), "méditation": (50, 87, 270, 66, 12, 12), "salle des formations": (-37, 96, 3, 66, 14, 16)}
ZONES = {"terrain": (125, -64, 13, 17, 86), "aiguilles": (62, -74, 12, 6, 66), "pièges": (84, -52, 10, 7, 66), "pieux": (-14, -98, 9, 7, 66), "dédale": (-86, -46, 13, 11, 66), "ciel": (12, -97, 7, 8, 66), "élèves": (92, 50, 6, 5, 66),
         "cour 1": (-65, 80, 10, 10, 66), "cour 2": (-84, 60, 10, 10, 71), "cour 3": (-97, 37, 9, 9, 69), "table commune": (53, 139, 6, 8, 86), "hameau sud": (-62, 128, 8, 6, 86), "source": (-79, -112, 12, 12, 86)}
TUL = (128, 70, 20)                                                       # la vraie maison ronde, fermée sur sa cour
GRANDS = [("H", "bibliothèque", -108, -11, -92, 5, 1, 3), ("H", "maison des copistes", -94, -27, -84, -19, 2, 2), ("H", "atelier des mécanismes", -80, -75, -68, -65, 1, 2), ("H", "maison des élèves", 74, 58, 82, 66, 1, 2), ("H", "herboristerie", 101, 45, 109, 55, 3, 1), ("H", "kiosque de l'étang", 62, 70, 68, 76, 3, 0),
          ("G", "écuries", -34, -146, -20, -138, 2, 0), ("G", "ferme haute", -112, 92, -102, 100, 1, 1)]
TOURS_G = [("G", "tour de guet est", *(lambda p: (p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5))(P_(54, 160)), 3, 3), ("G", "tour de guet sud", *(lambda p: (p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5))(P_(203, 159)), 0, 3), ("G", "tour de guet ouest", *(lambda p: (p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5))(P_(296, 160)), 1, 3)]
m1, m2, m3 = noise(330, 22), noise(331, 9), noise(332, 4)
cel2 = [c for c in CEL if 82 <= c[2] < 172]
def escalier_est(x, z): return 82 <= x <= 111 and abs(z - CZ) <= 11
for x, z, r, a in cel2:
    k = (x + X, z); f = CRETE_F[k]; t = r + 15 * (m1[k] - .5) + 8 * (m2[k] - .5) + 3 * (m3[k] - .5); g = 1 + .7 * (m1[k] - .5)
    y = 66
    for s_, v in ((103, 71), (103 + 6 * g, 76), (103 + 12 * g, 81), (103 + 18 * g, 86)): y = v if t >= s_ else y
    if y == 86 and f > .5:
        for s_, v in ((144, 91), (150, 96), (157, 101)): y = v if t >= s_ else y
        if r > 158: y = max(y, round(min(H[k], 112)))
    if r > 128 and y < 86: y = 86
    if r < 93: y = 66
    HY[k] = y; PAVE[k] = 0
BLOQ = np.zeros(H.shape, bool)
def replat(cx, cz, hx, hz, y, marge=2, bloq=False):
    for x in range(cx - hx - 4, cx + hx + 5):
        for z in range(cz - hz - 4, cz + hz + 5):
            k = (x + X, z + CZ); d = max(abs(x - cx) - hx, abs(z - cz) - hz)
            if not 82 <= math.hypot(x, z) < 169: continue
            if d <= 0 or d <= marge + 1 and m3[k] > .3 + .12 * d: HY[k] = y
            if bloq and d <= 0: BLOQ[k] = True
RIZ = np.zeros(H.shape, bool)                                             # rizières : des marches de 2 blocs qui grimpent vers la crête
for x, z, r, a in cel2:
    k = (x + X, z); e = min((a - 226) * r, (263 - a) * r) * math.pi / 180
    if e > 6 * m2[k] and 126 + 5 * m2[k] < r < 163: RIZ[k] = True; HY[k] = 86 + 2 * max(0, int((r - 131 + 16 * (m1[k] - .5) + 7 * (m2[k] - .5)) / 4.6))
for n_, (x, z, t, y, hx, hz) in POS.items(): replat(x, z, hx, hz, y); RIZ[x - hx + X:x + hx + X + 1, z - hz + CZ:z + hz + CZ + 1] = False
for n_, (x, z, hx, hz, y) in ZONES.items(): replat(x, z, hx, hz, y, 3)
for x, z, r, a in cel2:
    d = math.hypot(x - TUL[0], z - CZ - TUL[1])
    if d < TUL[2] + 4 + 3 * m3[x + X, z] and r < 169: HY[x + X, z] = 86
for b in GRANDS: replat((b[2] + b[4]) // 2, (b[3] + b[5]) // 2, (b[4] - b[2]) // 2 + 2, (b[5] - b[3]) // 2 + 2, ILOTS[b[0]][0])
for b in GRANDS: RIZ[b[2] - 1 + X:b[4] + 2 + X, b[3] - 1 + CZ:b[5] + 2 + CZ] = False
for b in TOURS_G: y = int(HY[(b[2] + b[4]) // 2 + X, (b[3] + b[5]) // 2 + CZ]); NIV[b[1]] = y; replat((b[2] + b[4]) // 2, (b[3] + b[5]) // 2, 6, 6, y, 0)
for d, y in ((81, 66), (107, 86)):                                        # coins de la brume et du labyrinthe
    for sx in (-1, 1):
        for sz in (-1, 1): replat(sx * d, sz * d, 3, 3, y, 1)
for x, z, r, a in cel2:
    k = (x + X, z); q = z - CZ; i = 0 if r >= 120 else 1
    if escalier_est(x, z): HY[k] = 66
    if abs(x) <= 10 and q < 0 and r >= 121: HY[k] = 86
    if CRETE_F[k] <= .5 and r > 138: HY[k] = 86
    if (r < 142.2) and abs(arc_(a, canal_a(i, r), r)) < 5 + 3 * m3[k]: HY[k] = SEG[i][2]
    elif 142.2 <= r < 150 and abs(arc_(a, 325, r)) < 5 + 4 * m3[k]: HY[k] = 98
PROF_S = [(98, 66), (108, 66), (113, 71), (117, 71), (122, 76), (126, 76), (136, 86), (152, 86)]
for q in range(98, 151):                                                  # sud : la descente du cercle 1 au cercle 2, trois volées
    hq = float(round(2 * np.interp(q, *zip(*PROF_S))) / 2)
    for d in range(-8, 9):
        k = (d + X, CZ + q)
        if abs(d) <= 5: HY[k] = hq; PAVE[k] = 1; BLOQ[k] = False
        else: HY[k] = min(max(HY[k], math.floor(hq) - 1), math.floor(hq) + 2 * (abs(d) - 5))
for x in range(-8, 9):                                                    # cour d'honneur et arrivée de l'est
    for q in range(-154, -120):
        if math.hypot(x, q) >= 121.3: HY[x + X, q + CZ] = 86; PAVE[x + X, q + CZ] = 1
for x in range(105, 112):
    for q in range(-3, 4): HY[x + X, q + CZ] = 66; PAVE[x + X, q + CZ] = 1
# ---- le serpent de cuivre : il sort de la falaise et y rentre, d'une rizière au jardin des formations
SERP = []
for i in range(700):
    q = i / 699; a = 262 - 50 * q; r = 116 + 7 * math.sin(q * 15); SERP.append((r * math.sin(math.radians(a)), 82 - 6 * q + 7.5 * math.sin(q * 19 + .6), -r * math.cos(math.radians(a)), 1.2 + 1.7 * min(1, q * 5)))
_e = SERP[-1]
for i in range(60): q = (i + 1) / 60; SERP.append((_e[0] + (-62 - _e[0]) * q, _e[1] + (77 - _e[1]) * q + 5 * math.sin(math.pi * q), _e[2] + (91 - _e[2]) * q, 2.9))
for sx, sy, sz, sr in SERP:
    for x in range(int(sx) - 4, int(sx) + 5):
        for z in range(int(sz) - 4, int(sz) + 5):
            k = (x + X, z + CZ)
            if math.hypot(x - sx, z - sz) < sr + 1 and HY[k] - sr - 1 < sy < HY[k] + sr + 4 and not PAVE[k]: BLOQ[k] = True
# ---- emprises, puis maisons sur pilotis : la porte en haut de la pente, le reste au-dessus du vide
RECTS = []
def rect(x0, z0, x1, z1): RECTS.append((x0, z0, x1, z1)); BLOQ[x0 - 1 + X:x1 + 2 + X, z0 - 1 + CZ:z1 + 2 + CZ] = True
for n_, (x, z, t, y, hx, hz) in POS.items(): rect(x - hx + 3, z - hz + 3, x + hx - 3, z + hz - 3)
for n_, (x, z, hx, hz, y) in ZONES.items():
    RECTS.append((x - hx, z - hz, x + hx, z + hz))
    if n_ in ("pieux", "dédale", "pièges", "aiguilles"): BLOQ[x - hx + X:x + hx + X + 1, z - hz + CZ:z + hz + CZ + 1] = True
for x, z, r, a in cel2:
    if math.hypot(x - TUL[0], z - CZ - TUL[1]) < TUL[2] + 1.5: BLOQ[x + X, z] = True
RECTS.append((TUL[0] - 21, TUL[1] - 21, TUL[0] + 21, TUL[1] + 21))
for b in GRANDS + TOURS_G: rect(*b[2:6])
for x, z, r, a in cel2:
    if (abs(HY[x + X, z] - SEG[0 if r >= 120 else 1][2]) < .1) and r < 142 and abs(arc_(a, canal_a(0 if r >= 120 else 1, r), r)) < 2.2 and r >= 120: BLOQ[x + X, z] = True
HAMEAUX = [("G", 34, 48, 146, 160, 3), ("G", 70, 84, 146, 158, 3), ("G", 94, 104, 142, 156, 2), ("G", 137, 172, 140, 160, 6), ("G", 188, 224, 136, 160, 8), ("G", 266, 294, 140, 160, 6), ("G", 304, 322, 142, 159, 4),
           ("H", 4, 34, 104, 122, 5), ("H", 38, 76, 104, 124, 6), ("H", 100, 132, 104, 124, 6), ("H", 134, 172, 100, 124, 7), ("H", 188, 204, 104, 124, 3), ("H", 262, 290, 104, 124, 5), ("H", 300, 318, 104, 122, 3), ("H", 332, 356, 102, 122, 5)]
hq_ = random.Random(31); MAISONS = []; PORTES = []
def porte_de(b): cx, cz = (b[2] + b[4]) // 2, (b[3] + b[5]) // 2; return [(cx, b[3] - 2), (b[4] + 2, cz), (cx, b[5] + 2), (b[2] - 2, cz)][b[6]]
def seuil(b, y):
    """Un pas de porte à plat, à la hauteur de la maison."""
    px, pz = porte_de(b); dx, dz = [(0, 1), (-1, 0), (0, -1), (1, 0)][b[6]]
    for d in (0, 1):
        for e in (-1, 0, 1): HY[px + dx * d + e * abs(dz) + X, pz + dz * d + e * abs(dx) + CZ] = y
for il, a0, a1, r0, r1, nb_ in HAMEAUX:
    pris = 0; centre = None; essais = []
    for _ in range(2600):
        a, r = hq_.uniform(a0, a1), hq_.uniform(r0, r1); cx, cz = P_(a, r); hx, hz = hq_.choice([(3, 4), (4, 3), (4, 4), (5, 4), (4, 5), (3, 3)]); t = int(((a + 45) % 360) // 90)
        if hq_.random() < .22: t = (t + hq_.choice((1, 3))) % 4
        b = (il, "", cx - hx, cz - hz, cx + hx, cz + hz, t, 0); px, pz = porte_de(b)
        if not 84 < math.hypot(px, pz) < 158.5: continue
        y = HY[px + X, pz + CZ]; em = HY[cx - hx - 1 + X:cx + hx + 2 + X, cz - hz - 1 + CZ:cz + hz + 2 + CZ]
        if y != int(y) or em.max() > y + 1 or y - em.min() > 11 or BLOQ[px + X, pz + CZ] or BLOQ[cx - hx + X:cx + hx + 1 + X, cz - hz + CZ:cz + hz + 1 + CZ].any() or PAVE[cx - hx - 2 + X:cx + hx + 3 + X, cz - hz - 2 + CZ:cz + hz + 3 + CZ].any() or RIZ[cx - hx + X:cx + hx + 1 + X, cz - hz + CZ:cz + hz + 1 + CZ].any(): continue
        if (il == "G") != (y >= 86) or any(cx - hx - 4 <= p[2] and cx + hx + 4 >= p[0] and cz - hz - 4 <= p[3] and cz + hz + 4 >= p[1] for p in RECTS): continue
        essais.append((min(8, y - em.min()) * 1.2 + hq_.random() * 3, b, y))
    essais.sort(key=lambda e: -e[0])
    while essais and pris < nb_:
        sc = lambda e: e[0] - (0 if centre is None else .55 * math.hypot(e[1][2] - centre[0], e[1][3] - centre[1]))
        e = max(essais, key=sc); essais.remove(e); b, y = e[1], e[2]
        if any(b[2] - 4 <= p[2] and b[4] + 4 >= p[0] and b[3] - 4 <= p[3] and b[5] + 4 >= p[1] for p in RECTS): continue
        nom = f"maison {len(MAISONS) + 1}"; b = (il, nom, *b[2:7], 2 if min(b[4] - b[2], b[5] - b[3]) >= 8 and hq_.random() < .6 else 1); NIV[nom] = int(y); MAISONS.append(b); rect(*b[2:6]); seuil(b, y); centre = centre or (b[2], b[3]); pris += 1
print("maisons sur pilotis", len(MAISONS))
# ---- ruelles : chaque porte rejoint le réseau par le chemin le plus facile à marcher
import heapq
PERDU = []
def proche(ok, pts): return [min(((c[0], c[1] - CZ) for c in cel2 if 88 < c[2] < 158 and ok(c[0], c[1], c[2]) and not BLOQ[c[0] + X, c[1]]), key=lambda c: math.hypot(c[0] - p[0], c[1] - p[1])) for p in pts]
def reseau(ok, but, larg):
    """Un seul calcul depuis le réseau déjà pavé ; chaque but remonte jusqu'à lui."""
    d = {}; av = {}; q = []
    for x, z, r, a in cel2:
        if PAVE[x + X, z] and ok(x, z, r): d[x, z] = 0; q.append((0, x, z))
    heapq.heapify(q); libre_p = {(x, z + CZ) for x, z in but}
    while q:
        c, x, z = heapq.heappop(q)
        if c > d[x, z]: continue
        for p in (-1, 0, 1):
            for s_ in (-1, 0, 1):
                n = (x + p, z + s_)
                if not (p or s_) or not 84 <= math.hypot(n[0], n[1] - CZ) < 163 or not ok(n[0], n[1], 0): continue
                k = (n[0] + X, n[1])
                if BLOQ[k] and n not in libre_p: continue
                e = c + math.hypot(p, s_) * (1 + .5 * m3[k] + (6 if RIZ[k] else 0)) + 2.6 * abs(HY[k] - HY[x + X, z])
                if e < d.get(n, 1e9): d[n] = e; av[n] = (x, z); heapq.heappush(q, (e, *n))
    for b in sorted(but, key=lambda b: d.get((b[0], b[1] + CZ), 1e9)):
        n = (b[0], b[1] + CZ)
        if n not in d: PERDU.append(b); continue
        ch = [n]
        while n in av and not (PAVE[n[0] + X, n[1]] and len(ch) > 3): n = av[n]; ch.append(n)
        h = [HY[x + X, z] for x, z in ch]; N = len(ch); s_ = next((s_ for s_ in (.5, 1, 1.5) if abs(h[0] - h[-1]) <= s_ * max(1, N - 3)), 2)
        for i in range(N - 2, -1, -1): h[i] = min(max(h[i], h[i + 1] - s_), h[i + 1] + s_) if i else h[0]
        for i in range(1, N): h[i] = min(max(h[i], h[i - 1] - s_), h[i - 1] + s_) if i < N - 1 else h[i]
        h = [round(2 * v) / 2 for v in h]
        for i, (x, z) in enumerate(ch):
            for p in range(-3, 4):
                for s2 in range(-3, 4):
                    k = (x + p + X, z + s2); e = math.hypot(p, s2)
                    if e > larg + 1 or BLOQ[k] and (x + p, z + s2) not in ch or not 83 <= math.hypot(x + p, z + s2 - CZ) < 165 or escalier_est(x + p, z + s2): continue
                    if e <= larg - .4 * m3[k] and not (PAVE[k] and abs(HY[k] - h[i]) > .6 and e > 0): HY[k] = h[i]; PAVE[k] = 1; RIZ[k] = False
                    elif not PAVE[k]: HY[k] = min(max(HY[k], math.floor(h[i]) - 2), math.floor(h[i]) + 3)
    return d
haut_p = lambda x, z, r: HY[x + X, z] >= 85.5 and math.hypot(x, z - CZ) > 117
bas_p = lambda x, z, r: HY[x + X, z] <= 83 and math.hypot(x, z - CZ) < 132
def portes_lieu(n):
    x, z, t, y, hx, hz = POS[n]; f = t if t < 4 else {270: 3, 90: 1}[t]; return (x + (0, hx, 0, -hx)[f], z + (-hz, 0, hz, 0)[f])
_s = PAVE.copy()
for x, z, r, a in cel2:                                                   # d'abord deux grandes rues par cercle, l'est et l'ouest
    if r > 117 and z > CZ: PAVE[x + X, z] = 0
_sud = [(x, z) for x, z, r, a in cel2 if _s[x + X, z] and r > 117 and z > CZ]
reseau(haut_p, proche(haut_p, [(108, -72), (118, -42), (108, 44), (90, 104), (7, 146), (-7, 146), (-122, 22), (-112, -48)]), 2.2)
PAVE[_s > 0] = 1
reseau(bas_p, proche(bas_p, [(112, 0), (72, -60), (68, 62), (-54, 78), (-84, 14), (-66, -58), (-4, -88)]), 2.2)
reseau(haut_p, [portes_lieu(n) for n in POS if POS[n][3] == 86] + [(110, -64), (TUL[0] - TUL[2] - 2, TUL[1])] + [porte_de(b) for b in GRANDS + TOURS_G + MAISONS if NIV.get(b[1], ILOTS[b[0]][0]) >= 86], 1.5)
reseau(bas_p, [portes_lieu(n) for n in POS if POS[n][3] == 66] + [(62, -66), (72, -50), (-14, -89), (-71, -46), (-55, 80), (-74, 60), (-86, 37)] + [porte_de(b) for b in GRANDS + MAISONS if NIV.get(b[1], ILOTS[b[0]][0]) < 86], 1.5)
MAISONS = [b for b in MAISONS if porte_de(b) not in PERDU]; print("sans chemin", PERDU, "| maisons gardées", len(MAISONS))
for n_, c_ in (("ciel", 7), ("élèves", 5), ("table commune", 7), ("hameau sud", 6)):
    cx, cz, hx, hz, y = ZONES[n_]
    for x in range(cx - hx, cx + hx + 1):
        for z in range(cz - hz, cz + hz + 1):
            k = (x + X, z + CZ)
            if ((x - cx) / hx) ** 2 + ((z - cz) / hz) ** 2 < 1.15 + .4 * (m3[k] - .5) and not BLOQ[k]: HY[k] = y; PAVE[k] = 2
COURS.clear(); COURS.update({n_: (ZONES[n_][:3], ("polished_andesite", "stone_bricks") if n_ != "hameau sud" else ("cobblestone", "tuff_bricks")) for n_ in ("ciel", "élèves", "table commune", "hameau sud")})
for i, h_ in enumerate((90, 89.5, 89, 88.5, 88, 87.5, 87, 86.5)):                 # bas de la montée vers les maisons de l'atelier
    for q in (-85, -84, -83): HY[-120 + i + X, q + CZ] = h_; PAVE[-120 + i + X, q + CZ] = 1
# ---- dessin
HYI = np.floor(HY).astype(int)
for x, z, r, a in cel2:
    if escalier_est(x, z) or CRETE_F[x + X, z] <= .5 and r > 153: continue
    k = (x + X, z); h = HY[k]; y = HYI[k]; b0 = 66 if r < 120 else 86; bas = min([y] + [HYI[x + p + X, z + q] for p, q in N4 if 82 <= math.hypot(x + p, z + q - CZ) < 172])
    w.fill(x, y + 1, z, x, max(y + 6, 118 if r > 150 else 92), z, None)
    for c in range(min(bas, b0) - 1, y): w.put(x, c, z, roche_i(x, c, z))
    n = ground(x, z, y)
    if PAVE[k] == 0 and (y - bas >= 3 and rn(z, x) < .6 or r > 158 and m2[k] > .55): n = roche_i(x, y, z)
    w.put(x, y, z, n, **({"snowy": "false"} if n in ("grass_block", "podzol") else {}))
    if h > y: w.put(x, y + 1, z, "stone_brick_slab" if rn(x, z) < .6 else "andesite_slab", **SL)
for x, z, r, a in cel2:                                                   # corniches de roche et de mousse, puis bord du puits en rochers et murets
    y = HYI[x + X, z]
    if escalier_est(x, z): continue
    for p, q in N4:
        k = (x + p + X, z + q)
        if 83 < math.hypot(x + p, z + q - CZ) < 170 and HYI[k] - y >= 4 and not PAVE[x + X, z]:
            for c in range(y + 1, HYI[k]):
                e = roche_n[(x * 3 + z) % 480, (c * 5 + x) % 480] + (.1 if c < y + 3 else 0)
                if e > .6 and w.get(x, c, z) is None: w.put(x, c, z, "moss_block" if rn(x, c + z) < .35 else roche_i(x, c, z))
    if r < 84.4:
        e = m2[x + X, z]; mur_ = r < 83.3 and e < .5
        if mur_: w.put(x, y, z, "polished_blackstone_bricks"); w.put(x, y + 1, z, "polished_blackstone_brick_wall")
        elif e > .5: w.fill(x, y + 1, z, x, y + 1 + int(max(0, e - .55) * 14 * (1 if r < 83.4 else .5)), z, "stone" if rn(x, z) < .5 else "mossy_cobblestone")
