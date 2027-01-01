"""Planches des sectes à construire : py -3.12 sectes.py <dossier> [peng namgung yang taoistes] ; FINESSE=0.5 pour un brouillon."""
import math, sys
import numpy as np
from maquette import Maquette, bruit, m, planche
import pieces as P_

def bouge(q, nom, ancre, dessins, son=False):
    """Ce que chaque dessin ajoute bougera : dessins = (mouvement, pivot, axe, retard, force, fonction)."""
    parts = []
    for mv, piv, axe, ret, force, f in dessins: av = q.v.copy(); f(); parts.append((mv, piv, axe, ret, force, np.argwhere((q.v != av) & (q.v > 0))))
    q.mobiles = getattr(q, "mobiles", []) + [dict(nom=nom, ancre=ancre, parts=parts, son=son)]

def tigre(q, cx, cy, cz):
    """Tête de tigre taillée dans la roche, tournée vers le sud (+z), gueule ouverte, regard bas."""
    n = bruit(*q.n[::2], 5, 9); R = q.R
    def peau(X, Y, Z):
        u, v, w = np.abs(X - cx), Y - cy, Z - cz; s = n[X, Z] * 4; raie = (np.sin((v + u * .6 + s) * .55) > .66) & (u > 19 + s) | (v > 20) & (v < 36) & (w > -4) & ((u < 1.6) | (np.abs((v - 21) % 6) < 1.5) & (u < 9 - np.abs(v - 28) * .3)) | (np.abs(v - 25 + (u - 18) * .5) < 1.6) & (u > 11) & (u < 30)
        return np.where(raie, m("raie"), np.where(n[X, Z] + .18 * np.sin(Y * .4) > .68, m("tigre2"), m("tigre")))
    e = lambda c, r, t, **k: [q.ell((cx + g * c[0], cy + c[1], cz + c[2]), r, t, **k) for g in ((-1, 1) if c[0] else (1,))]
    e((0, 7, -8), (35, 28, 28), peau, e=2.4); e((29, -6, -2), (12, 21, 15), peau)
    for i, (x, y) in enumerate(((36, 4), (38, -6), (36, -16), (31, -25))): e((x, y, -2), (8, 3.5, 8), peau)      # collerette en pointes
    e((0, 9, 14), (8, 10, 20), peau, e=2.6); e((25, 31, -8), (7, 11, 5), peau); e((25, 30, -4), (4, 7, 2.5), "raie")
    e((11, -4, 20), (14, 8, 13), "creme"); e((0, 3, 33), (6, 3.5, 4), "langue"); q.b(cx, cy - 8, cz + 32, cx, cy, cz + 33, "raie"); e((0, -28, 12), (18, 6, 21), "creme"); e((17, -25, 6), (10, 10, 16), peau); e((0, -33, 26), (7, 4, 6), "roche3")
    q.ell((cx, cy - 16, cz + 16), (16, 10, 24), None, e=3.4); q.b(cx - 13, cy - 21, cz - 34, cx + 13, cy - 8, cz + 6, None); q.ell((cx, cy - 22, cz + 12), (10, 2, 20), "langue")
    bas = lambda g: (lambda X, Y, Z: (Y < 1.5 + .45 * g * X) & (Y > -3 + .28 * g * X))                              # paupières obliques
    for g in (-1, 1):
        q.ell((cx + g * 16, cy + 11, cz + 17), (10, 6, 9), "raie"); q.ell((cx + g * 16, cy + 11, cz + 19), (8, 5, 8), "oeil", garde=bas(g)); q.b(cx + g * 15, cy + 8, cz + 25, cx + g * 15, cy + 12, cz + 28, "raie")
        for k in range(12): q.ell((cx + g * (7 + k * 1.6), cy + 13.5 + k * .8, cz + 24 - k * .55), (2.6, 2.6, 4.5), "tigre2" if k % 4 else "raie")       # sourcil froncé
        for i in range(11): r = 2.6 * (1 - i / 11) + .5; q.ell((cx + g * 9.5, cy - 24 + i, cz + 27), (r, 1, r), "blanc")
    def crocs():
        for g in (-1, 1):
            for i in range(17): r = 3.3 * (1 - i / 17) + .5; q.ell((cx + g * (12 - i * i * .012), cy - 9 - i, cz + 28 - i * i * .025), (r, 1, r), "blanc")
            for k in range(3):
                for i in range(12): r = 1.5 * (1 - i / 14); q.ell((cx + g * (1.5 + k * 3), cy - 9 - i, cz + 27), (r, 1, r), "blanc")
    for _ in range(60):      # mousse et petits pins : c'est de la vieille pierre
        x, z = int(cx + R.integers(-34, 35)), int(cz + R.integers(-28, 8)); y = q.haut(x, z); q.ell((x, y - 1, z), (3, 1.2, 3), "mousse") if cy < y < cy + 40 else None
    return lambda: bouge(q, "mâchoire", (cx, cy + 9, cz - 8), [("snap", (cx, cy, cz), (0, 1, 0), 0, 10, crocs)], True)

# (nom, rôle, x, z, niveau, l, p, étages, hauteur, face, mur)
PENG = [("Donjon des Cinq Tigres", "chef", 180, 67, 92, 41, 29, 5, 7, "s"), ("Salle des ancêtres", "ancetres", 137, 88, 92, 17, 15, 2, 6, "e"), ("Salle du conseil", "conseil", 224, 92, 92, 19, 17, 2, 6, "o"),
    ("Tour du Premier Tigre", "maitre", 104, 90, 78, 15, 15, 5, 6, "s"), ("Tour du Deuxième Tigre", "maitre", 76, 112, 78, 13, 13, 3, 6, "e"), ("Tour du Troisième Tigre", "maitre", 262, 84, 78, 17, 17, 4, 6, "s"), ("Tour du Quatrième Tigre", "maitre", 290, 108, 78, 13, 15, 3, 6, "o"),
    ("Dortoir des aînés", "dortoir", 134, 120, 64, 21, 13, 3, 6, "s"), ("Dortoir des sabreurs", "dortoir", 100, 138, 64, 15, 19, 3, 6, "e"), ("Tour du Cinquième Tigre", "maitre", 219, 119, 64, 13, 13, 4, 6, "s"), ("Maison de soins", "soins", 252, 130, 64, 17, 15, 2, 6, "o"),
    ("Réfectoire", "refectoire", 134, 157, 50, 23, 13, 2, 6, "s"), ("Cuisines", "cuisine", 97, 164, 50, 15, 17, 2, 6, "e"), ("Dortoir des recrues", "dortoir", 62, 144, 50, 17, 15, 3, 6, "s"), ("Grenier", "reserve", 70, 176, 50, 13, 13, 1, 6, "n"), ("Corps de garde ouest", "garde", 124, 187, 50, 13, 11, 2, 6, "n"),
    ("Halle du marché", "marche", 228, 155, 50, 27, 13, 2, 6, "s"), ("Maison du boulanger", "famille", 236, 184, 50, 15, 13, 2, 6, "n"), ("Grande maison familiale", "famille", 284, 142, 50, 21, 13, 2, 6, "s"), ("Maison du tisserand", "famille", 307, 166, 50, 13, 15, 2, 6, "o"), ("Corps de garde est", "garde", 271, 166, 50, 13, 13, 3, 6, "n"),
    ("Forge des sabres lourds", "forge", 58, 214, 26, 25, 17, 2, 6, "s"), ("Maison du forgeron", "famille", 32, 238, 26, 13, 11, 1, 6, "e"), ("Charbon et minerai", "reserve", 82, 240, 26, 13, 11, 1, 6, "o"), ("Salle d'armes de la lice", "armes", 322, 201, 30, 15, 13, 2, 6, "s")]

def peng():
    """La cité du tigre : un axe (pont, gueule, gorge, grand escalier, donjon) et des cours sur quatre terrasses ; les chemins sont tracés avant les murs."""
    from chemins import reseau, dilate
    N = (360, 210, 350); q = Maquette(*N, 3); X, Z = q.grille(); nb = bruit(360, 350, 22, 1) * 14 + bruit(360, 350, 8, 2) * 5; fin = bruit(360, 350, 5, 7); TX, TZ = 180, 206; R = q.R; q.reseau = True
    h = 13 + bruit(360, 350, 46, 4) * 7; h = h * np.clip((346 - Z) / 46, 0, 1) ** .8 + 1
    for cx, cz, r, t in ((30, 40, 30, 120), (74, 14, 24, 90), (330, 30, 34, 140), (286, 12, 22, 84), (350, 110, 22, 70), (12, 130, 24, 78)): k = np.hypot(X - cx, Z - cz) / r; h = np.maximum(h, np.where(k < 1, 12 + t * (1 - np.clip(k, 0, 1) ** 3.4), 0))
    for cx, cz, a, b, y in ((180, 128, 142, 80, 50), (176, 104, 122, 56, 64), (182, 92, 112, 38, 78), (178, 74, 70, 32, 92)): k = np.hypot((X - cx) / a, (Z - cz) / b) * 100 + nb - 9; h = np.maximum(h, np.clip(y - (k - 92) * 2.6, 0, y))
    for cx, cz, a, b, y in ((308, 224, 40, 32, 30), (56, 224, 42, 32, 26)): k = np.hypot((X - cx) / a, (Z - cz) / b) * 40 + nb * .4; h = np.maximum(h, np.clip(y - (k - 38) * 1.6, 0, y))
    # le torrent : deux cascades, deux ruisseaux, une douve ; même eau partout, fond et largeur variables
    cours = [(95, 196), (106, 214), (110, 232), (128, 247), (156, 252), (182, 249), (208, 253), (232, 246), (250, 232), (256, 214), (266, 196)]; dr = np.full(h.shape, 999.)
    for (ax, az), (bx, bz) in zip(cours, cours[1:]): t = np.clip(((X - ax) * (bx - ax) + (Z - az) * (bz - az)) / ((bx - ax) ** 2 + (bz - az) ** 2), 0, 1); dr = np.minimum(dr, np.hypot(X - ax - t * (bx - ax), Z - az - t * (bz - az)))
    hw = 5.5 + 6 * bruit(360, 350, 17, 12) + 2 * fin; hw = np.where((np.hypot(X - 95, Z - 196) < 15) | (np.hypot(X - 266, Z - 196) < 15), np.maximum(hw, 10), hw); lit = dr < hw; fond = 7 - 1.5 - 4 * np.sqrt(np.clip(1 - (dr / hw) ** 2, 0, 1)) * (.6 + .6 * fin)
    cote = (Z > 184 + 12 * bruit(360, 350, 12, 17)) & ~((h > 40) & (Z < 200)); h = np.where(lit & cote, fond, np.where(cote, np.minimum(h, 8.6 + (dr - hw) * (.7 + 2.2 * bruit(360, 350, 9, 13))), h)); h = np.maximum(h, 1)
    # l'axe : chaque volée a 7 marches, puis un palier
    ax = {}
    def volee(z0, y0, z1, y1, l, pal=3):
        n = abs(z0 - z1) + 1; prof, y, c = [], y0, 0; reste = abs(y1 - y0)
        for i in range(n):
            prof.append(y)
            if reste and (c < 7 or c >= 7 + pal): c = 1 if c >= 7 + pal else c + 1; y += 1 if y1 > y0 else -1; reste -= 1
            elif reste: c += 1
        assert reste == 0, (z0, z1, reste)
        for i, yy in enumerate(prof):
            for a in range(-l, l + 1): ax[TX + a, z0 - i] = yy
    for y0, y1, z0, z1 in ((50, 64, 152, 133), (64, 78, 131, 112), (78, 92, 110, 91)): volee(z0, y0, z1, y1, 5)
    for z in (132, 111):
        for a in range(-5, 6): ax[TX + a, z] = 64 if z == 132 else 78
    for a in range(-24, 25):
        for z in range(153, 170):
            if (a / 25) ** 4 + ((z - 161) / 9.5) ** 4 < 1: ax[TX + a, z] = 50      # la place, au sortir de la gorge
    for a in range(-26, 27):
        for z in range(86, 91): ax[TX + a, z] = 92                              # le parvis du donjon
    # sols des bâtiments, aplanis avant tout le reste
    garde = np.zeros(h.shape, bool); bloque = np.zeros(h.shape, bool); U = {"s": (0, 1), "n": (0, -1), "e": (1, 0), "o": (-1, 0)}; portes = {}
    def pad(x, z, a, c, y): d = np.maximum(np.maximum(np.abs(X - x) - a, np.abs(Z - z) - c), 0) + fin * 1.5; h[:] = np.where(d <= 1.5, y, np.where(d < 12, np.clip(h, y - np.maximum(0, d - 4) * 2.6 - (d > 3) * 1, y + np.maximum(0, d - 1.5) * 2.6), h))
    for nom, role, x, z, y, l, p, n, hm, f in PENG:
        a, c = l // 2, p // 2; pad(x, z, a + 3, c + 3, y); u = U[f]; d = (c if u[1] else a) + 5; portes[nom] = (x + u[0] * d, z + u[1] * d, y); pad(x + u[0] * (d + 1), z + u[1] * (d + 1), 5 if u[1] else 3, 5 if u[0] else 3, y)
    for nom, role, x, z, y, l, p, n, hm, f in PENG: a, c = l // 2, p // 2; h[x - a - 3:x + a + 4, z - c - 3:z + c + 4] = y; garde |= (np.abs(X - x) <= a + 3) & (np.abs(Z - z) <= c + 3); bloque |= (np.abs(X - x) <= a + 5) & (np.abs(Z - z) <= c + 5)
    portes["Lice aux cinq sabres"] = (286, 226, 30); pad(306, 226, 20, 15, 30)
    # bord des deux falaises d'où tombe l'eau ; le sentier secret part du pied de la cascade ouest
    FZ = {cx: int(np.median([max(np.nonzero(h[x, 150:225] > 36)[0]) + 150 for x in range(cx - 3, cx + 4)])) for cx in (95, 266)}; SX, SZ = 79, FZ[95] + 9
    k = np.hypot(X - SX, Z - SZ); h = np.where(k < 4, 8, np.where(k < 12, np.clip(h, 8, 8 + (k - 3) * 2.2), h)); lit &= k >= 4
    # la gorge tient dans la montagne ; rampe du sud et gueule : les chemins d'en bas s'y raccordent
    bas = {}
    for i, z in enumerate(range(345, 262, -1)):
        for a in range(-5, 6): bas[TX + a, z] = int(round(1 + 14 * np.clip((345 - z) / 52, 0, 1)))
    H = lambda: np.round(h).astype(int)
    h = H(); tete = (np.abs(X - TX) < 40) & (Z > 175) & (Z < 264); axe_bloque = (np.abs(X - TX) < 9) & (Z > 92) & (Z < 152)
    # talus de l'axe
    for (x, z), y in ax.items(): h[x, z] = y
    for d in range(1, 9):
        for g in (-1, 1): z = np.arange(91, 153); y = np.array([ax[TX, c] for c in z]); x = TX + g * (5 + d); h[x, z] = np.where(garde[x, z], h[x, z], np.clip(h[x, z], y - 2, y + 1 + d * 2.4))
    haut_ = {n: p for n, p in portes.items() if p[2] >= 50 and "Donjon" not in n}; net, T1 = reseau(h, haut_, ax, bloque | tete | lit, garde)
    basn = {n: p for n, p in portes.items() if p[2] < 50}; net2, T2 = reseau(h, basn, bas, bloque | tete | lit & (np.abs(Z - 200) > 999), garde); net3, T3 = reseau(h, {"Sentier de la cascade": (SX, SZ, 8)}, {(x, z): int(net2[x, z]) for x, z in np.argwhere(net2 > 0)}, bloque | tete | lit, garde, r=1); net3[net2 > 0] = 0; q.traces = {**T1, **T2}; q.portes = portes; q.net = np.maximum.reduce([net, net2, net3]); T1.update(T3)
    # falaises : la ligne de crête serpente (contreforts et couloirs), sauf près des chemins, des murs et de l'eau
    w1, w2 = (bruit(360, 350, 9, 51) - .5) * 15 + (bruit(360, 350, 4, 52) - .5) * 6, (bruit(360, 350, 9, 53) - .5) * 15 + (bruit(360, 350, 4, 54) - .5) * 6; fige = (dilate((q.net > 0) * 1, 7) > 0) | (dilate(garde * 1, 6) > 0) | (dilate(lit * 1, 2) > 0) | tete | (np.abs(X - TX) < 32) & (Z > 80) | (np.hypot(X - 306, Z - 226) < 30) | (np.hypot(X - 170, Z - 60) < 14)
    ser = h[np.clip(X + w1, 0, 359).astype(int), np.clip(Z + w2, 0, 349).astype(int)]; h = np.where(fige, h, np.where(h > 8, np.maximum(ser, 9), h))
    q.sol(h, "herbe", ["roche", "roche2", "roche", "roche3", "roche2"]); eau = (lit & cote)[:, None, :] & (np.arange(210)[None, :, None] <= 7) & (q.v == 0); q.v[eau] = m("eau")
    for x, z in np.argwhere(lit & cote & (fin > .35)): q.v[x, max(0, int(h[x, z]) - 1), z] = m("sable" if fin[x, z] < .6 else "roche2")
    # falaises : des bosses de roche, jamais un mur lisse
    gx, gz = np.gradient(h.astype(float)); raide = (np.hypot(gx, gz) > 5) & (dilate((q.net > 0) * 1, 5) == 0) & (dilate(garde * 1, 3) == 0) & ~tete & (np.abs(X - TX) > 9); pts = np.argwhere(raide); bas_h = dilate(h, 3, np.minimum); haut_h = dilate(h, 3)
    for x, z in pts[R.permutation(len(pts))[:1500]]:
        y = int(R.integers(bas_h[x, z], haut_h[x, z] - 2)) if haut_h[x, z] - 2 > bas_h[x, z] else 0
        if y > 9: r = R.uniform(1.6, 3.6); q.ell((x, y, z), (r, r * R.uniform(.9, 1.9), r), ("roche", "roche2", "roche3")[int(R.integers(3))])
    # mur de la place : soubassement, pilastres, corniche, et le tigre du clan de chaque côté de l'escalier
    for g in (-1, 1):
        for a in range(6, 25):
            x = TX + g * a; pil = a in (6, 12, 18, 24)
            for z in range(134, 153):
                if not net[x, z]: w = q.v[x, 48:63, z]; w[w == 0] = m("roche2"); q.v[x, 63, z] = m("herbe") if q.v[x, 63, z] == 0 else q.v[x, 63, z]
            for y in range(50, 64): q.v[x, y, 152] = m("raie" if y == 63 else "dalle2" if y < 52 or pil else "dalle"); q.v[x, y, 153] = m("raie" if y in (50, 62) else "dalle") if y < 63 and (pil or y in (50, 62)) else 0
            q.v[x, 64, 152] = m("dalle2")
    # cascades : trois paliers qui s'élargissent ; celle de l'ouest cache une grotte
    q.chutes = [P_.cascade(q, 95, FZ[95], 49, 7, 1, fin, grotte=True), P_.cascade(q, 266, FZ[266], 49, 7, -1, fin, paliers=((0, 2, 0, 1), (15, 5, 2, 5), (28, 7, 0, 9)))]
    GC, GF, zf = (q.chutes[0][k] for k in ("c", "f", "zf"))      # milieu de la grotte, ligne du rideau, falaise
    for x in range(SX - 1, GC - 3):                                           # des pierres plates glissent derrière le rideau
        for z in range(SZ - 2, SZ + 1): z_ = min(z, GF.get(x, 999) - 1); q.v[x, 6:8, z_] = m("roche2"); q.v[x, 8:13, z_] = 0
    # pavage, parapets et lampes du réseau
    def pave(net, lampes=True):
        for x, z in np.argwhere(net > 0):
            y = int(net[x, z]); q.v[x, y:y + 7, z] = 0; q.v[x, y - 1, z] = m("dalle"); k = y - 2
            while k > 0 and k > y - 30 and q.v[x, k, z] in (0, m("eau")) and q.v[x, k, z] != m("eau"): q.v[x, k, z] = m("dalle2"); k -= 1
            q.pris[x, z] = True
            if any(net[x + a, z + b] == 0 and h[x + a, z + b] < y - 2 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): q.v[x, y, z] = m("dalle2")
    for x, z in np.argwhere(net3 > 0): y = int(net3[x, z]); q.v[x, y:y + 5, z] = 0; q.v[x, y - 1, z] = m("mousse2" if fin[x, z] > .5 else "chemin"); q.pris[x, z] = True      # sentier de terre et de mousse, sans lampe : il ne se montre pas
    tigre_ = tigre(q, TX, 50, TZ); pave(np.where(tete, 0, net)); pave(np.where(tete, 0, net2))
    for nom, t in q.traces.items():
        for x, z, y in t[8::16]:
            for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3)):
                X1, Z1 = x + a, z + b
                if not q.net[X1, Z1] and not garde[X1, Z1] and not bloque[X1, Z1] and abs(h[X1, Z1] - y) < 2: y1 = int(h[X1, Z1]); q.b(X1, y1, Z1, X1, y1, Z1, "lampion"); q.pris[X1, Z1] = True; break
    for g in (-1, 1):       # pattes : elles trempent dans la douve et portent les tours de garde
        x = TX + g * 47; q.ell((x, 14, 232), (15, 17, 30), lambda A, B, C: np.where(np.sin(C * .55 + B * .2) > .72, m("raie"), m("tigre"))); [q.ell((x + d, 8, 260), (2.4, 6, 5), "blanc") for d in (-10, -3.5, 3.5, 10)]; q.palais(x, 226, 13, 13, 30, 3, "brique", hm=5, mur="bois2", face="e" if g < 0 else "o"); q.bats[-1].update(role="garde", nom="Patte " + ("gauche" if g < 0 else "droite"))
    # le pont : des marches droites, une arche sur la douve
    def marches(z0, y0, z1, y1, l, ep=40, vide=9):
        n = z0 - z1
        for z in range(z1, z0 + 1): y = y0 + int((z0 - z) / n * (y1 - y0) + .001); q.b(TX - l, max(1, y - ep), z, TX + l, y - 1, z, "dalle"); q.b(TX - l - 1, max(1, y - ep), z, TX - l - 1, y, z, "dalle2"); q.b(TX + l + 1, max(1, y - ep), z, TX + l + 1, y, z, "dalle2"); q.b(TX - l, y, z, TX + l, y + vide, z, None); q.pris[TX - l - 2:TX + l + 3, z] = True
    marches(345, 1, 292, 15, 5); marches(291, 15, 263, 15, 7); marches(262, 15, 229, 29, 7)
    for z in range(240, 262): o = int(6 * math.sqrt(max(0, 1 - ((z - 250.5) / 10.5) ** 2))); q.b(TX - 9, 2, z, TX + 9, 7, z, "eau"); q.b(TX - 9, 8, z, TX + 9, 7 + o, z, None) if o > 0 else None
    for z in (338, 318, 298, 282, 266):
        for g in (-1, 1): x = TX + g * 9; y = max(1, q.haut(x, z)); q.b(x, y - 1, z, x, y + 2, z, "raie"); q.b(x - 1, y + 3, z, x + 1, y + 3, z, "raie"); q.b(x, y + 3, z - 1, x, y + 3, z + 1, "raie"); q.b(x, y + 4, z, x, y + 4, z, "braise")
    for g in (-1, 1): P_.fanion(q, TX + g * 11, 322, q.haut(TX + g * 11, 322), 18, sg=g)
    # la gorge : voûte irrégulière, côtes de pierre, langue rouge, puis l'escalier qui sort sur la place
    prof = {}; y, c = 29, 0
    for z in range(229, 169, -1):
        prof[z] = y
        if z <= 204 and y < 50 and c < 7: y += 1; c += 1
        elif z <= 204 and y < 50: c = 0 if c >= 10 else c + 1
    assert y == 50, y
    for z, y in prof.items():
        w = 8.5 + 2.2 * math.sin(z / 5.) + (2 if z > 224 else 0); ht = 12 + 2 * math.sin(z / 7.); cote_ = z % 8 in (0, 1)
        for x in range(int(-w) - 3, int(w) + 4):
            for dy in range(-1, int(ht) + 4):
                k = (abs(x) / w) ** 2.4 + (max(0, dy) / ht) ** 2.4 + (fin[TX + x, (z * 3 + dy * 5) % 350] - .5) * .22; X1, Y1 = TX + x, y + dy
                if dy < 0: q.v[X1, max(1, Y1 - 2):Y1 + 1, z] = m("langue" if abs(x) <= 3 else "dalle") if k < 1.3 else q.v[X1, Y1, z]
                elif k < (.72 if cote_ else 1): q.v[X1, Y1, z] = 0
                elif k < 1.9 and Y1 < 62 and z < 226: q.v[X1, Y1, z] = m("creme" if cote_ else "ocre3" if z > 200 else "roche2")
        q.pris[TX - 9:TX + 10, z] = True
        if z % 8 == 4:
            for g in (-1, 1): x = TX + g * int(w * .8); q.b(x, y - 1, z, x, y, z, "raie"); q.b(x, y + 1, z, x, y + 1, z, "braise")
    for z in (168, 169, 170, 171): q.b(TX - 9, 50, z, TX + 9, 61, z, None)
    for g in (-1, 1):                                                        # la sortie : deux défenses dressées
        for i in range(15): r = 2.6 * (1 - i / 17); q.ell((TX + g * (10.5 - i * i * .025), 50 + i, 168), (r, 1, r), "blanc")
    tigre_()
    for g in (-1, 1): q.ligne([(TX + g * 37, 29, 226), (TX + g * 7, 28, 226)], 5, "dalle", 1, 6, bord="dalle2"); q.b(TX + g * 9, 29, 224, TX + g * 7, 29, 228, None)      # la garde passe par la joue du tigre
    # bâtiments : chacun sur le sol préparé pour lui
    for nom, role, x, z, y, l, p, n, hm, f in PENG: q.palais(x, z, l, p, y, n, "brique", hm=hm, face=f, bord="or" if l > 40 else None, mur="bois2" if y == 26 else "rouge" if n > 2 else "blanc"); q.bats[-1].update(role=role, nom=nom)
    def brasero(x, z): y = q.haut(x, z); q.b(x, y, z, x, y + 1, z, "raie"); q.b(x, y + 2, z, x, y + 2, z, "braise"); q.pris[x, z] = True
    for x, z in ((160, 156), (200, 156), (160, 166), (200, 166), (64, 230), (50, 230)): brasero(x, z)
    # cheminée de la forge : elle part du sol, contre le mur du fond, et fume
    for y in range(26, 54): r = 3 if y < 34 else 2; q.b(48 - r, y, 202 - r, 48 + r, y, 202 + r, "roche2" if y % 5 else "dalle2"); 
    q.b(47, 50, 201, 49, 53, 203, None); q.b(47, 49, 201, 49, 49, 203, "braise")
    P_.lice(q, 288, 213, 324, 239, 30, fin)
    for z in (219, 233): P_.fanion(q, 284, z, 30, 15, sg=-1)
    # passage secret : derrière le rideau d'eau de l'ouest, une gorge de crocs descend vers l'arène ; le chef a son colimaçon derrière le trône
    CX, CZ = 180, 106; RV = 10; cz = zf - 14      # le voile porte à RV × 1,41 + 0,5 : il s'arrête au ras du mur
    f2 = bruit(360, 350, 7, 30)
    for y in range(9, 47):
        k = np.hypot((X - CX) / 46, (Z - CZ) / 34) + (f2 - .5) * .16; lim = 1 - max(0, (y - 24) / 24) ** 2 * .75; q.v[:, y, :][k < lim] = 0
        if y < 15: q.v[:, y, :][(k >= lim) & (k < lim + .1)] = m("ocre3")
    k = np.hypot((X - CX) / 46, (Z - CZ) / 34); q.v[:, 8, :][k < 1.12] = m("roche2"); q.v[:, 8, :][k < .8] = m("sable"); q.v[:, 9:11, :][((k > .84) & (k < 1.1) & (q.v[:, 10, :] == 0))[:, None, :].repeat(2, 1)] = m("dalle2")
    for i in range(5):                                                       # cinq griffures dans le sable
        for t in np.linspace(-1, 1, 90): x, z = CX + t * 24 + (i - 2) * 7, CZ + t * 13 - (i - 2) * 3 + 4 * t * t; w = 1.3 * (1 - t * t); q.v[int(x - w):int(x + w) + 1, 8, int(z)] = m("pourpre")
    for i in range(26):                                                      # on se bat entre les mâchoires du tigre
        a = i * math.tau / 26 + .12; gr = 9 + 5 * (i % 3 == 0)
        if min(abs((a - b + math.pi) % math.tau - math.pi) for b in (math.pi, math.pi * 1.5)) < .2: continue
        for j in range(gr): r = 2.1 * (1 - j / (gr + 1)) + .3; e = .86 - j * j * .0011; q.ell((CX + 46 * e * math.cos(a), 10 + j, CZ + 34 * e * math.sin(a)), (r, 1, r), "blanc")
        for j in range(gr): r = 2.1 * (1 - j / (gr + 1)) + .3; e = .7 - j * .004; yt = 37; q.ell((CX + 46 * e * math.cos(a), yt - j, CZ + 34 * e * math.sin(a)), (r, 1, r), "blanc")
    for x, z in ((CX, CZ), (CX - 20, CZ - 8), (CX + 20, CZ - 8), (CX - 14, CZ + 13), (CX + 14, CZ + 13)):       # lustres
        yt = next(y for y in range(24, 50) if q.v[x, y, z]); q.b(x, 22, z, x, yt, z, "treillis"); q.b(x - 2, 21, z - 2, x + 2, 21, z + 2, "raie"); [q.b(x + a, 20, z + b, x + a, 20, z + b, "lampion") for a in (-2, 2) for b in (-2, 2)]
    # l'entrée est une illusion : mur griffé, salle du cœur de formation, gouffre, porte aux crocs, arène
    P_.salle_voilee(q, GC, cz, 7); P_.tunnel(q, [(GC - 2, 8, cz - 7), (GC + 2, 8, cz - 16), (105, 8, 141)], zmax=zf); P_.gouffre(q, 117, 133, 7, 15, 11, 24, -12, fin); P_.tunnel(q, [(130, 8, 127), (135, 9, 119), (143, 9, 111)])
    for z in range(cz + 6, zf + 1): q.b(GC - 3, 8, z, GC + 3, 13, z, None) if (zf - z) % 4 > 1 or z == zf else None; q.b(GC - 2, 8, z, GC + 2, 13, z, None); q.b(GC - 2, 7, z, GC + 2, 7, z, "dalle"); q.b(GC, 7, z, GC, 7, z, "langue")
    for i in range(5):                                                       # l'indice : cinq griffures, sur le vrai mur et sur le faux
        for j in range(7): x = GC - 6 + i * 3 + j // 2; q.v[x, 15 - j, zf] = m("raie") if q.v[x, 15 - j, zf] else 0
    q.voile = dict(coeur=(GC, 7, cz), rayon=RV, boite=(GC - 3, 8, zf - 2, GC + 3, 13, zf), griffes=[(GC - 6 + i * 3 + j // 2, 15 - j, zf) for i in range(5) for j in range(7)])
    # le chef descend par un puits monumental, sous le donjon
    PX, PZ = 170, 60; assert all(h[x, z] >= 90 for x in range(PX - 10, PX + 11) for z in range(PZ - 10, PZ + 11) if math.hypot(x - PX, z - PZ) < 10), "le puits perce la falaise"
    for y in range(8, 88):
        k = np.hypot(X - PX, Z - PZ); r = 9.5 if y < 81 else 9.5 * math.sqrt(1 - ((y - 81) / 7.5) ** 2); bande = m("raie" if y % 15 == 9 else "dalle2" if y % 15 in (8, 10) else "roche2"); q.v[:, y, :][(k >= r) & (k < r + 1.3)] = bande; q.v[:, y, :][k < r] = m("dalle") if y == 8 else 0
    q.v[:, 8, :][np.hypot(X - PX, Z - PZ) < 3.3] = m("raie")
    q.b(PX - 4, 9, PZ + 8, PX + 4, 16, PZ + 17, "raie"); q.b(PX - 3, 9, PZ + 6, PX + 3, 15, PZ + 19, None); q.b(PX - 3, 8, PZ + 6, PX + 3, 8, PZ + 19, "dalle"); q.b(PX - 1, 8, PZ + 2, PX + 1, 8, PZ + 19, "langue")
    for g in (-1, 1): [q.ell((PX + g * (4 - j * j * .03), 9 + j, PZ + 18), (1.3 - j * .09, .6, 1.3 - j * .09), "blanc") for j in range(9)]
    q.puits = dict(x=PX, z=PZ, y0=9, y1=80, r=9, tours=4.75, a0=90, sortie=94); next(B for B in q.bats if B["role"] == "chef")["reserve"] = [(190, 58, 6)]
    q.secrets = [("Grotte secrète de la cascade", GC, 8, zf + 5), ("Salle du voile secret", GC, 8, cz + 4), ("Gouffre secret", 117, 8, 133), ("Arène secrète", CX, 9, CZ + 4)]
    # l'entrée du donjon : deux gardiens, un portique, une porte de sept blocs
    P_.portique(q, 180, 82, 94, haut=11, prof=3)
    # l'esplanade : un passage libre de 5 (z 89 à 93) relie l'escalier aux deux salles ; les gardiens sont devant, sur une avancée
    for x in range(154, 207):
        for z in range(86, 103):
            a = abs(x - TX); bord = 26 if z < 94 else 20
            if not 5 < a <= bord or h[x, z] < 70: continue
            w = q.v[x, 74:92, z]; w[w == 0] = m("dalle" if z == 102 and a % 7 != 6 else "dalle2"); q.v[x, 91, z] = m("dalle"); q.v[x, 92:104, z][q.v[x, 92:104, z] != m("lampion")] = 0 if z > 88 else q.v[x, 92:104, z][q.v[x, 92:104, z] != m("lampion")]; q.pris[x, z] = True
            if z == 102:                                                     # un mur bâti, net : la falaise ne passe pas au travers
                q.v[x, 79:92, 102] = m("dalle2" if a % 7 == 6 else "dalle"); q.v[x, 79:96, 103:107] = 0; q.v[x, 90, 103] = m("raie")
                if a % 7 == 6: q.v[x, 74:90, 103] = m("dalle")
            if z > 94 and (z == 102 or a in (6, 20)) or z == 94 and a >= 20: q.v[x, 92, z] = m("dalle2")
    for g in (-1, 1): P_.tigre_assis(q, TX + g * 14, 92, 97); q.b(TX + g * 7 - 1, 92, 96, TX + g * 7 + 1, 93, 98, "raie"); q.b(TX + g * 7, 94, 97, TX + g * 7, 94, 97, "braise")
    # le tigre du clan, pendu à des potences au-dessus de la place : l'étoffe bouge
    for g in (-1, 1): P_.potence(q, TX + g * 15, 64, 155, 11, 9, 5)
    bouge(q, "étoffes", (TX - 15, 60, 151), [("sway", (TX + g * 15, 73, 155), (1, 0, 0), 20 * g + 20, .035, lambda g=g: P_.banniere(q, TX + g * 15, 72, 155, retourne=g > 0)) for g in (-1, 1)])
    # forêt : bambous en bosquets, pins sur les terrasses ; jamais sur un chemin
    libre = dilate((q.net > 0) * 1, 2) == 0; libre &= ~dilate(lit * 1, 1).astype(bool) & ~(dilate(garde * 1, 3) > 0) & (np.hypot(X - 306, Z - 226) > 30); bosq = bruit(360, 350, 15, 44)
    for _ in range(5200):
        x, z = int(R.integers(4, 356)), int(R.integers(4, 340))
        if 6 < h[x, z] < 46 and libre[x, z] and bosq[x, z] > .38 and abs(x - TX) > 14 and not (abs(x - TX) < 70 and 168 < z < 268) and q.haut(x, z) <= h[x, z] + 1: q.bambou(x, z)
    for _ in range(900):
        x, z = int(R.integers(40, 320)), int(R.integers(30, 200))
        if 48 < h[x, z] < 86 and math.hypot(x - 146, z - 56) > 22 and libre[x, z] and abs(x - TX) > 12 and q.haut(x, z) <= h[x, z] + 1 and R.random() < .3: q.arbre(x, z, int(R.integers(7, 13)), ("pin", "pin2"), 4, genre="pin")
    P_.parasol(q, [(145, 88, 56), (142, 104, 55), (145, 121, 52), (151, 137, 54), (160, 151, 58)], 7.6, [(184, 184, 62, 27), (146, 172, 42, 19), (214, 175, 80, 21), (160, 177, 90, 21), (126, 166, 66, 18), (220, 169, 52, 18), (188, 172, 102, 16), (162, 181, 62, 20), (202, 187, 68, 18), (172, 189, 76, 16)], fin)
    planche(q, "peng", "Famille Peng — la Gueule du Tigre", "Non orthodoxe · sabre lourd", ("#8fb7cf", "#e9e3cb", "#5f7f6a"), ((262, 84, 486), (184, 84, 150), 46), [], dict(echelle=1.75, vise=(180, 30, 155)), (dict(az=90, echelle=2.6, vise=(180, 100, 155), coupe=(0, 181), el=0), [], "Coupe"), [], [("", []), ("", []), ("", [])], OUT)

def general(q, cx, cz, y, sg):
    """Général de pierre, 84 blocs, adossé à la falaise ; sg = côté de la main qui tient la lance (+1 : est)."""
    t = lambda A, B, C: np.where((A + 2 * B + C) % 7 < 2, m("pierre2"), m("pierre")); ec = lambda A, B, C: np.where((B % 4 == 0) | ((A + (B // 4) % 2 * 2) % 5 == 0), m("pierre2"), m("pierre")); e = lambda c, r, f=t, **k: q.ell((cx + c[0], y + c[1], cz + c[2]), r, f, **k)
    def membre(A, B, r0, r1, f=t):
        A, B = np.array(A, float), np.array(B, float); n = int(np.linalg.norm(B - A)) + 1
        for i in range(n + 1): k = i / n; r = r0 + (r1 - r0) * k; e(A + (B - A) * k, (r, r, r), f)
    for g in (-1, 1): membre((g * 8, 2, 2), (g * 7, 30, 0), 6, 7); e((g * 8, 2, 7), (6, 4, 9), e=3)
    for j in range(24): e((0, 20 + j, 0), (17 - j * .24, 1.2, 11 - j * .08), ec, e=4)                                          # jupe d'armure
    for g in (-1, 1): [q.b(cx + g * 10 - 4 + (j > 18), y + 18 + j, cz + 10, cx + g * 10 + 4 - (j > 18), y + 18 + j, cz + 11, "pierre2" if j % 4 else "bronze") for j in range(24)]
    q.b(cx - 3, y + 12, cz + 11, cx + 3, y + 43, cz + 12, "banniere"); q.b(cx - 3, y + 12, cz + 12, cx + 3, y + 13, cz + 12, "or"); e((0, 45, 0), (13, 2.6, 11), "bronze", e=4); e((0, 45, 10), (4, 4, 3), "raie")
    for j in range(20): e((0, 48 + j, 0), (12 + j * .3, 1.2, 10), ec, e=4)                                                     # buste qui s'élargit
    for g in (-1, 1): [e((g * (19 + k * 1.2), 69 - k * 4, 0), (8 - k * .6, 2.4, 9 - k), "pierre2" if k % 2 else ec, e=2.6) for k in range(3)]; e((g * 19, 71, 3), (5, 4, 6), "bronze")
    for k in range(9): q.b(cx - 9 + k, y + 64 - k, cz + 10, cx + 9 - k, y + 64 - k, cz + 11, "bronze" if k % 3 else "pierre2")      # plastron en pointe
    membre((sg * 21, 62, 2), (sg * 27, 47, 9), 5.5, 5); membre((sg * 27, 47, 9), (sg * 25, 37.5, 22), 5, 4); e((sg * 25, 37.5, 24), (5, 5, 5), "pierre2")
    membre((-sg * 21, 62, 2), (-sg * 25, 46, 6), 5.5, 5); membre((-sg * 25, 46, 6), (-sg * 13, 43, 15), 5, 4); e((-sg * 12, 43, 15), (4, 4, 4), "pierre2")
    membre((0, 67, 0), (0, 72, 1), 6, 5); e((0, 77, 2), (6.5, 8, 7), e=2.6); e((0, 70, 8), (4, 7, 2.4), "pierre2"); e((0, 77, 9), (1.4, 3, 2), "pierre2")
    for g in (-1, 1): q.b(cx + g * 3 - 1, y + 79, cz + 8, cx + g * 3 + 1, y + 79, cz + 9, "raie"); q.b(cx + g * 3 - 1, y + 81, cz + 8, cx + g * 3 + 1, y + 81, cz + 10, "pierre2"); membre((g * 8, 84, 0), (g * 10, 70, -2), 2.5, 4, "pierre2")
    q.b(cx - 2, y + 74, cz + 9, cx + 2, y + 74, cz + 9, "raie"); e((0, 85, 0), (9, 6, 9), "pierre2", garde=lambda a, b, c: b > -3); [e((0, 83, 0), (10, 1.3, 11), "bronze")]; e((0, 84, 10), (2.5, 4, 1.6), "or"); membre((0, 89, 0), (0, 97, 0), 2.2, .8, "bronze"); membre((0, 95, -1), (0, 88, -12), 2, 3.4, "banniere")

def lance(q, A, B, r=1.7):
    d = np.array(B, float) - A; L = np.linalg.norm(d); d /= L
    for i in range(int(L)):
        p = np.array(A) + d * i; fin = L - i
        if fin < 22: k = (fin / 7 if fin < 14 else (22 - fin) / 8 * 2 + .3) * 2.6; q.ell(p, (max(.6, min(5, k)), max(.6, min(5, k)), 1.2), "acier")
        elif fin < 27: q.ell(p, (4.5, 4.5, 4.5), "banniere"); q.ell(p - [0, 5, 0], (3, 5, 3), "banniere")
        else: q.ell(p, (r, r, r), "or" if i % 20 < 3 else "rouge2")

def yang():
    N = (400, 232, 260); q = Maquette(*N, 5); X, Z = q.grille(); nb = bruit(400, 260, 20, 3) * 12 + bruit(400, 260, 7, 6) * 4; RV, PL, TA = 26, 112, 112; c = 200 + 14 * np.sin(Z / 46 + 2.2); d = np.abs(X - c)
    w = 100 + nb - np.clip((Z - 60) / 200, 0, 1) * -14; h = np.where(d < w - 62, RV - 3, 0.); dd = d - (w - 62)
    h = np.where(dd >= 0, np.clip(RV + dd * .9, 0, 36), h); h = np.maximum(h, np.where(d > w - 30, np.clip(36 + (d - w + 30) * 4, 0, 58), 0)); h = np.maximum(h, np.where(d > w - 4, np.clip(58 + (d - w + 4) * 5, 0, PL), 0)); h += np.where(h > PL - 2, np.round(bruit(400, 260, 50, 8) * 3) * 4 * (np.abs(Z - 112) > 45), 0)
    q.sol(h, "sable", ["ocre", "ocre2", "ocre", "ocre3", "ocre2", "ocre", "ocre3"]); q.v[:, RV - 4:RV - 1, :][(h < RV - 2)[:, None, :].repeat(3, 1)] = m("eau"); q.v[:, RV - 1, :][(h >= RV - 1) & (h < 30)] = m("herbe2")
    # le pont-cité : trois arches, deux piles habitées
    z0, z1, y1 = 84, 140, PL; x0, x1 = 70, 332; xs = np.arange(x0, x1 + 1); arc = np.zeros(len(xs))
    for a, r, yh in ((130, 27, 78), (200, 31, 92), (270, 27, 78)): k = np.abs(xs - a) / r; arc = np.maximum(arc, np.where(k < 1, RV + (yh - RV) * (1 - np.clip(k, 0, 1) ** 2.4) ** .55, 0))
    for i, x in enumerate(xs):
        y0 = int(max(arc[i], RV - 6)) if arc[i] else RV - 8; lib = q.v[x, :, z0:z1 + 1]
        for y in range(y0, y1): g = y - arc[i] < 3 and arc[i] > 0; t = "pierre2" if g else "dalle2" if y > y1 - 4 else ("pierre" if (y // 3 + x // 6) % 5 else "pierre2"); r = lib[y] == 0; r |= bool(arc[i]); lib[y][r] = m(t)
    for cx in (165, 235):       # piles : éperon, étages de fenêtres, balcons, bannière
        for y in range(RV - 6, y1 - 6): r = 9 if y < 60 else 7; q.b(cx - r, y, z1, cx + r, y, z1 + (9 if y < 48 else 5), "pierre" if y % 4 else "pierre2")
        for y in range(50, 100, 11): [q.b(cx + d_ - 1, y, z1 + 5, cx + d_ + 1, y + 4, z1 + 5, "feu") for d_ in (-5, 5)]; q.b(cx - 8, y - 2, z1 + 6, cx + 8, y - 2, z1 + 8, "bois2"); q.b(cx - 8, y - 1, z1 + 8, cx + 8, y - 1, z1 + 8, "bois3")
    for cx, l, a in ((200, 15, 46), (165, 11, 66), (235, 11, 66), (118, 9, 40), (282, 9, 40)): q.drapeau(cx - l // 2, y1 + 1, z1 + (10 if a == 66 else 2), l, a if cx != 200 else 26)
    q.b(x0, y1, z0 - 3, x1, y1, z1 + 3, "dalle"); [q.b(x, y1 - 3, z1 + 1, x, y1 - 1, z1 + 2, "rouge2") for x in range(x0, x1, 4)]; [q.b(x0, y1 + 1, z, x1, y1 + 1, z, "rouge2") for z in (z0 - 3, z1 + 3)]; q.pris[x0:x1, z0 - 4:z1 + 5] = True
    Y = y1 + 1; P = lambda x, z, l, p, n=1, t="pourpre", y=Y, **k: q.palais(x, z, l, p, y, n, t, **k)
    P(200, 112, 47, 33, 5, hm=7, bord="or", socle=4, retrait=3)
    for g in (-1, 1): P(200 + g * 44, 128, 19, 13, 2); P(200 + g * 44, 96, 19, 13, 2); P(200 + g * 72, 128, 23, 13, 1); P(200 + g * 70, 97, 21, 15, 3)
    P(112, 112, 21, 41, 3, face="e", hm=6); P(288, 112, 21, 41, 3, face="o", hm=6)
    for x in (161, 239): q.mat(x, 112, 26, y=Y)
    for x in (172, 228): q.b(x, Y, 134, x, Y + 3, 134, "roche2"); q.b(x - 1, Y + 4, 133, x + 1, Y + 5, 135, "feu")
    # les deux généraux et leurs lances croisées
    for g in (-1, 1): cx = 200 + g * 92; q.b(cx - 30, 37, 146, cx + 30, 130, 190, None); z = 158; q.b(cx - 24, 25, z - 14, cx + 24, 36, z + 20, "pierre2"); q.b(cx - 21, 36, z - 12, cx + 21, 37, z + 17, "pierre"); q.pris[cx - 30:cx + 31, 140:200] = True; general(q, cx, z, 38, -g)
    bouge(q, "lances", (200, 100, 112), [("sway", A, (0, 0, 1), r, .035, lambda A=A, B=B: lance(q, A, B)) for A, B, r in (((98, 66, 183), (276, 112, 176), 0), ((302, 66, 187), (124, 112, 180), 60))])
    # plateaux : champ de manœuvre à l'ouest, familles à l'est
    k = (X > 14) & (X < 78) & (Z > 132) & (Z < 208) & (h > PL - 6)
    for x, z in zip(*np.nonzero((np.abs(Z - 112) < 110) & (h > PL - 2))): pass
    for x, z, l, p, n in ((40, 112, 27, 17, 3), (40, 78, 21, 13, 2), (22, 54, 15, 13, 1), (58, 44, 21, 13, 2), (360, 112, 27, 17, 3), (366, 80, 19, 13, 2), (340, 56, 21, 13, 2), (374, 50, 13, 13, 1), (364, 150, 23, 15, 2), (340, 176, 15, 13, 1), (372, 186, 17, 13, 3)): P(x, z, l, p, n, "pourpre" if n > 1 else "ardoise", None, mur="blanc" if x > 200 else "rouge", face="e" if x < 50 and n == 3 else "s")
    for x in range(20, 62, 7):
        for z in range(146, 190, 8): y = q.haut(x, z); q.b(x, y, z, x, y + 3, z, "bois"); q.b(x - 1, y + 3, z, x + 1, y + 3, z, "papier")
    for z in (140, 160, 180, 200): q.mat(66, z, 24); q.mat(12, z, 24)
    # berges : casernes à l'ouest, sources chaudes en gradins à l'est
    for x, z, l, p, n in ((112, 214, 19, 13, 2), (136, 228, 15, 11, 1), (94, 236, 15, 13, 3), (104, 56, 19, 13, 2), (292, 52, 19, 13, 2)): P(x, z, l, p, n, "ardoise", None)
    for i, (x, z, r) in enumerate(((300, 212, 12), (286, 222, 10), (274, 210, 10), (262, 224, 11), (250, 212, 9), (300, 234, 11), (278, 238, 10))):
        k = np.hypot(X - x, Z - z) + bruit(400, 260, 5, 7) * 2; y = int(40 - i * 1.7) if i < 5 else 36 - (i - 5) * 3; q.v[:, 20:y + 1, :][(k < r + 2)[:, None, :].repeat(y - 19, 1)] = m("traver"); q.v[:, y + 1:y + 14, :][(k < r + 2)[:, None, :].repeat(13, 1)] = 0; q.v[:, y, :][k < r] = m("bain"); q.pris |= k < r + 3
    P(318, 222, 15, 13, 2, "jade", None, face="o")
    for g, x in ((-1, 92), (1, 308)): q.ligne([(x + g * 2, 38, 226), (x + g * 22, 60, 200), (x + g * 30, 86, 226), (x + g * 44, PL, 200)], 7, "dalle", 5, 8, "dalle2")
    for x, z in ((184, 234), (222, 226)): q.b(x - 4, RV - 1, z - 12, x + 4, RV, z + 12, "bois3"); q.b(x, RV, z, x, RV + 16, z, "bois"); q.b(x - 6, RV + 5, z + 1, x + 6, RV + 15, z + 1, "banniere"); q.b(x - 3, RV + 1, z - 9, x + 3, RV + 4, z - 5, "bois2")
    # arène secrète sous la rivière, escaliers dans les piles
    k = np.hypot((X - 200) / 60, (Z - 112) / 34)
    for y in range(3, 18): q.v[:, y, :][k < 1 - max(0, y - 11) * .05] = 0
    [q.b(200 + 50 * math.cos(a), 3, 112 + 26 * math.sin(a), 202 + 50 * math.cos(a), 15, 114 + 26 * math.sin(a), "rouge2") for a in np.arange(0, 6.2, .5)]; q.b(196, 2, 108, 204, 2, 116, "feu"); [q.b(cx - 2, 8, 108, cx + 2, PL - 4, 114, None) for cx in (165, 235)]
    R = q.R
    for _ in range(1500):
        x, z = int(R.integers(6, 394)), int(R.integers(6, 254))
        if h[x, z] > 30 and q.haut(x, z) <= h[x, z] + 1 and R.random() < (.42 if h[x, z] < 64 else .2): q.arbre(x, z, int(R.integers(9, 17)), (str(R.choice(["erable", "erable2", "erable3"])), "erable2"), int(R.integers(4, 7)))
    lieux = [(200, 226, 112, 10, "Tour de Tianbo : chef et ancêtres"), (108, 134, 158, 40, "Généraux de pierre, gardiens du canyon"), (200, 84, 180, 30, "Lances croisées : le canyon se ferme"), (165, 78, 146, 20, "Piles habitées : armurerie, réserves"), (130, 132, 128, 110, "Logis des officiers, sur le pont"), (288, 150, 112, 60, "Porte est, côté familles"), (112, 150, 112, 70, "Porte ouest, côté armée"), (40, 116, 168, 90, "Champ de manœuvre"), (364, 134, 150, 90, "Quartier des familles"), (112, 62, 214, 40, "Casernes de la berge"), (280, 40, 220, 50, "Sources chaudes et soins"), (200, 27, 230, 50, "Rivière : jonques de la famille")]
    planche(q, "yang", "Famille Yang — le Pont des Généraux", "Orthodoxe · lance · vallée de braise · une cité posée sur trois arches, au-dessus du canyon", ("#e79a63", "#fbe3bd", "#a8583a"), ((214, 74, 452), (200, 104, 112), 47),
        [("Au pied du général", ((188, 62, 236), (112, 84, 150), 62)), ("La cour haute, devant la tour", ((126, 140, 158), (196, 142, 110), 62)), ("Sources chaudes sous le pont", ((238, 52, 258), (292, 50, 190), 60))],
        dict(echelle=1.58, vise=(200, 60, 130)), (dict(az=0, echelle=2.05, vise=(200, 112, 130), coupe=(2, 113), el=0), [(200, 9, 0, "arène secrète"), (200, 226, 0, "tour de Tianbo"), (200, 60, 0, "rivière"), (40, 158, 0, "armée"), (360, 158, 0, "familles")], "Coupe du pont-cité"), lieux,
        [("Ce que veut le chef", ["Qui tient le pont tient toute la vallée.", "L'armée d'un côté, les familles de l'autre, lui au milieu.", "Fausse retraite : les lances se croisent derrière l'ennemi."]), ("Ce qu'on prend aux pros", ["Une silhouette qu'on reconnaît de très loin.", "Deux statues qui servent de porte, pas de décor.", "Un cadre naturel : rivière, falaises, érables."]), ("Vie", ["Tout le monde traverse la cour haute chaque jour.", "Armes et vivres montent par les piles du pont.", "Bains chauds en bas, pour les blessés."])], OUT, soleil=(-.55, .6, .62))

def tao():
    N = (350, 226, 210); q = Maquette(*N, 7); X, Z = q.grille(); R = q.R; x1 = np.arange(350); PL, FX, RV = 150, 206, 12; zf = 104 + 9 * np.sin(x1 / 43) + 5 * np.sin(x1 / 15 + 1) + bruit(350, 4, 11, 2)[:, 0] * 6
    rive = zf + 18 + 30 * np.exp(-((x1 - 292) / 42) ** 2) + 24 * np.exp(-((x1 - 66) / 36) ** 2) + bruit(350, 4, 9, 4)[:, 0] * 4; ht = PL + np.round(bruit(350, 210, 34, 4) * 9)
    q.v[:, :RV - 1, :] = m("terre"); q.v[:, RV - 2:RV, :][(Z < rive[:, None])[:, None, :].repeat(2, 1)] = m("herbe2"); q.v[:, RV - 2, :][Z >= rive[:, None]] = m("eau")
    ba = ["danxia", "danxia", "danxia2", "danxia", "danxia3", "danxia", "danxia2", "danxia4", "danxia", "danxia3"]; ret = np.array([3, 0, -1.5, 0, 2, .5, -1.5, -2.2, 0, 2.4]); gr = bruit(350, 226, 6, 12) * 3.4
    for y in range(PL + 10):
        i = ((y + 4 * np.sin(x1 / 60)) / 4.6).astype(int) % 10; lim = zf + ret[i] + gr[:, y] - np.maximum(0, y - 132) * .6 + np.maximum(0, 26 - y) * .6; k = (Z < lim[:, None]) & (y < ht); q.v[:, y, :][k] = np.array([m(t) for t in ba], np.uint8)[i][:, None].repeat(210, 1)[k]
    plat = q.v[:, PL - 14:, :]; top = plat.shape[1] - 1 - np.argmax(plat[:, ::-1, :] > 0, 1); ok = (plat > 0).any(1); a, b = np.nonzero(ok); q.v[a, PL - 14 + top[a, b], b] = m("herbe2")
    # la fente habitée, trois sols, plafond en voûte
    sf = np.where(x1 < 110, 66, np.where(x1 < 268, 58, 68)); rr = np.clip(1 - ((x1 - 178) / 142) ** 2, 0, 1) ** .5; pla = 62 + 47 * rr + 4 * np.sin(x1 / 11) + 2 * np.sin(x1 / 4); fo = zf - 10 - 46 * np.clip(rr * 1.3, 0, 1)
    for x in range(38, 319):
        for y in range(sf[x], int(pla[x])): u = (y - sf[x]) / max(1, pla[x] - sf[x]); q.v[x, y, int(fo[x] + 13 * max(0, u - .5) * 2):int(zf[x]) + 9] = 0
        q.v[x, sf[x] - 1, int(fo[x]):int(zf[x]) + 4] = m("dalle"); q.v[x, sf[x] - 3:sf[x] - 1, int(zf[x]) + 2:int(zf[x]) + 4] = m("bois3"); q.v[x, sf[x], int(zf[x]) + 3] = m("bois"); 
        if x % 5 == 0: q.v[x, sf[x]:sf[x] + 2, int(zf[x]) + 3] = m("rouge2"); [q.b(x, sf[x] - 3 - j, zf[x] + 2 - j, x, sf[x] - 3 - j, zf[x] + 2 - j, "bois3") for j in range(7)]
    for y in range(RV, 172):
        a = FX - 13 + int(3 * math.sin(y / 12)); b = FX + 13 + int(3 * math.sin(y / 11 + 1)); xx = np.arange(a, b); [q.v.__setitem__((x, y, slice(62 + int(abs(x - FX)), int(zf[x]) + 16)), 0) for x in xx]
    P = lambda x, dz, l, p, n=1, t="jade", **k: q.palais(x, fo[x] + dz, l, p, int(sf[x]), n, t, **k)
    P(142, 19, 41, 21, 3, "ambre", hm=7, bord="or", socle=4); P(72, 15, 19, 13, 1); P(94, 20, 17, 15, 3); P(56, 24, 11, 11, 1, "ardoise"); P(104, 44, 13, 11, 1, "ardoise"); P(176, 17, 17, 15, 2); P(182, 46, 11, 11, 1, "ardoise", face="o"); P(238, 18, 25, 15, 3); P(262, 40, 13, 11, 1, "ardoise"); P(232, 46, 13, 9, 1); P(288, 19, 19, 13, 2); P(308, 18, 11, 11, 1, "ardoise")
    # cour du grand hall : brûle-encens, pin, lanternes, autel de la Grande Ourse
    zc = int(fo[142]) + 46; q.ell((142, 60, zc), (4, 3, 4), "bronze"); q.b(141, 62, zc - 1, 143, 62, zc + 1, "feu"); [q.b(x, 58, zc, x, 62, zc, "roche") or q.b(x, 63, zc, x, 63, zc, "feu") for x in (124, 132, 152, 160)]
    for i, (x, z) in enumerate(((112, 84), (118, 78), (168, 88))): q.pris[x, z] = False; q.arbre(x, z, 9, ("prunier", "prunier2"), 4, 58)
    for x in range(44, 314, 7):
        if abs(x - FX) > 15: l = int(R.integers(3, 13)); z = int(zf[x]) + 1; y = int(pla[x]); [q.b(x + R.integers(-1, 2), y - int(R.integers(2, l + 2)), z - k_, x, y, z - k_, "mousse") for k_ in range(3)]; q.b(x + 3, y - 9, z - 8, x + 3, y, z - 8, "bois3") if x % 2 else None; q.b(x + 3, y - 11, z - 8, x + 3, y - 10, z - 8, "lampion") if x % 2 else None
    # pavillons accrochés sous la fente, reliés par l'escalier de bois
    for x, y, l, n in ((136, 38, 13, 1), (246, 40, 15, 1), (170, 30, 11, 1)):
        z = int(zf[x]) + 4; q.b(x - l // 2 - 2, y - 2, z - 12, x + l // 2 + 2, y - 1, z + 7, "bois2"); q.b(x - l // 2 - 1, y, z - 12, x + l // 2 + 1, y + 11, z + 6, None); q.palais(x, z + 1, l, 9, y, n, "jade", socle=1, hm=5)
        for g in (-1, 0, 1): [q.b(x + g * l // 2, y - 3 - j, z + 6 - j, x + g * l // 2, y - 3 - j, z + 7 - j, "bois3") for j in range(12)]
    # passerelles sur la faille
    q.galerie([(FX - 17, 58, 96), (FX + 17, 58, 96)], 7, "jade"); q.galerie([(FX - 24, 76, 70), (FX + 20, 76, 70)], 5, "jade")
    def pieux(pts):
        D = [[p] for p in pts[:-1]]
        for i, (A, B) in enumerate(zip(pts, pts[1:])):
            n = max(1, int(abs(B[0] - A[0]) // 5)); v = [(A[0] + (B[0] - A[0]) * k / n, A[1] + (B[1] - A[1]) * k / n) for k in range(n + 1)]; v = [(x, y, float(zf[max(0, int(x) - 4):int(x) + 5].max()) + 7) for x, y in v]; q.galerie(v, 5, "ardoise", pas=4)
            for x, y, z in v: q.b(x, y - 1, z - 12, x, y - 1, z + 3, "bois3"); [q.b(x, y - 1 - j, z + 3 - j, x, y - 1 - j, z + 3 - j, "bois3") for j in range(1, 10)]
    pieux([(70, 13), (112, 26), (146, 37)]); pieux([(146, 37), (112, 48), (74, 65)]); pieux([(302, 68), (326, 82), (300, 104), (262, 122)]); q.ligne([(262, 122, zf[262] + 5), (256, 138, zf[256] - 4), (250, PL + 2, zf[250] - 24)], 7, "dalle", 4, 8, "dalle2")
    q.reperes = [(x, y + 1, int(zf[max(0, x - 4):x + 5].max()) + 7) for x, y in ((112, 48), (76, 64), (324, 81), (300, 104), (280, 113), (263, 122))] + [(256, 139, int(zf[256]) - 4), (250, PL + 3, int(zf[250]) - 24)]
    # cloche, chaîne, puits scellé
    z = 88; q.b(FX - 17, 158, z - 1, FX + 17, 159, z + 1, "bois3"); q.b(FX - 15, 160, z - 1, FX + 15, 160, z + 1, "rouge2"); k = np.hypot(X - FX, Z - z)
    def cloche():
      q.b(FX, 104, z, FX, 157, z, "cuivre")
      for y in range(82, 105): r = 7.6 if y < 84 else 6.6 if y < 96 else 6.6 - (y - 95) * .6; q.v[:, y, :][k <= r] = m("or" if y in (83, 88, 89, 97) else "bronze"); q.v[:, y, :][(k <= r - 1.6) & (y < 95)] = 0
      for a in np.arange(0, 6.2, .785): q.b(FX + 6.6 * math.cos(a), 91, z + 6.6 * math.sin(a), FX + 6.6 * math.cos(a), 94, z + 6.6 * math.sin(a), "or")
    bouge(q, "cloche", (FX, 159, z), [("sway", (FX, 158, z), (0, 0, 1), 0, .05, cloche)], True)
    q.v[:, RV - 1, :][k < 20] = m("dalle"); q.v[:, RV, :][k < 14] = m("dalle2"); q.v[:, RV:RV + 3, :][((k > 8) & (k < 10.6))[:, None, :].repeat(3, 1)] = m("roche"); q.v[:, 3:RV + 1, :][(k <= 8)[:, None, :].repeat(RV - 2, 1)] = 0; q.v[:, RV - 2, :][k <= 8] = m("esprit"); q.pris |= k < 36
    for i in range(8): a = i * math.pi / 4 + .39; x, zz = FX + 13 * math.cos(a), z + 13 * math.sin(a); q.b(x - 1, RV, zz - 1, x + 1, RV + 9, zz + 1, "roche2"); q.b(x - 1, RV + 3, zz + 2, x + 1, RV + 8, zz + 2, "papier"); q.b(x, RV + 10, zz, x, RV + 11, zz, "esprit")
    for _ in range(26): a, r, y = R.uniform(0, 6.3), R.uniform(0, 7), int(R.uniform(RV + 3, 78)); q.b(FX + r * math.cos(a), y, z + r * math.sin(a), FX + r * math.cos(a), y, z + r * math.sin(a), "esprit")
    for x, y, h in ((FX - 24, 146, 34), (FX + 18, 142, 34)): zz = int(max(zf[x:x + 8])) + 4; q.drapeau(x, y, zz, 7, h, "papier", "banniere")
    for x, y in ((FX - 15, 98), (FX + 11, 96)): q.drapeau(x, y, 104, 5, 24, "papier", "banniere")
    # plateau d'orage : sept autels, dessin de la Grande Ourse
    O = [(44, 28), (56, 66), (108, 70), (118, 34), (160, 44), (FX, 44), (272, 30)]; yp = PL + 8
    for i, (x, zz) in enumerate(O): r = 15 if i == 5 else 8; q.b(x - r, PL - 3, zz - r, x + r, yp - 1, zz + r, "dalle2"); q.b(x - r + 2, yp, zz - r + 2, x + r - 2, yp, zz + r - 2, "dalle"); q.pris[max(0, x - r - 3):x + r + 4, max(0, zz - r - 3):zz + r + 4] = True
    for A, B in list(zip(O, O[1:])) + [(O[3], O[0])]: q.ligne([(A[0], yp - 1, A[1]), (B[0], yp - 1, B[1])], 5, "dalle", 5, 6, "dalle2")
    for i, (x, zz) in enumerate(O):
        if i == 5: T = q.palais(x, zz, 19, 17, yp + 1, 2, "ambre", bord="or", hm=6); q.b(x, T, zz, x, T + 14, zz, "cuivre"); q.b(x - 1, T + 14, zz - 1, x + 1, T + 16, zz + 1, "foudre")
        else: q.b(x - 1, yp + 1, zz - 1, x + 1, yp + 6, zz + 1, "roche"); q.b(x, yp + 7, zz, x, yp + 26, zz, "cuivre"); q.b(x - 2, yp + 18, zz, x + 2, yp + 18, zz, "cuivre"); q.b(x - 1, yp + 22, zz, x + 1, yp + 22, zz, "cuivre"); q.b(x, yp + 27, zz, x, yp + 29, zz, "foudre"); [q.b(x + g * 5, yp + 1, zz + 5, x + g * 5, yp + 2, zz + 5, "feu") for g in (-1, 1)]
    q.ligne([(FX, yp + 1, 58), (FX, 160, z)], 1, "cuivre")
    # tombes suspendues, grottes des ermites, arbres de falaise
    for x, y in ((74, 112), (84, 124), (94, 114), (104, 128), (114, 118), (126, 130), (138, 121), (150, 133), (162, 124), (172, 134)): zz = float(zf[x]); q.b(x - 4, y - 1, zz - 7, x + 4, y + 5, zz + 7, None); q.b(x - 3, y, zz - 4, x + 3, y + 2, zz + 3, "bois"); q.b(x - 3, y + 2, zz - 4, x + 3, y + 2, zz + 3, "bois2"); [q.b(x + k_, y - 1, zz - 5, x + k_, y - 1, zz + 4, "bois3") for k_ in (-3, 3)]
    for x, y in ((240, 122), (228, 132), (252, 30), (274, 44), (290, 34), (96, 82 - 62 + 34), (270, 128), (184, 46), (318, 118), (54, 40)): zz = float(zf[x]); q.b(x - 2, y, zz - 8, x + 2, y + 5, zz + 8, None); q.b(x - 2, y, zz - 6, x + 2, y + 4, zz - 6, "feu"); q.b(x - 3, y - 1, zz - 4, x + 3, y - 1, zz + 5, "bois2"); q.b(x - 3, y + 6, zz, x + 3, y + 6, zz + 6, "ardoise")
    for _ in range(90):
        x, y = int(R.integers(8, 340)), int(R.integers(24, 140))
        if abs(x - FX) < 20 or 54 < y < pla[x] + 6 and 38 < x < 318: continue
        c = np.nonzero(q.v[x, y, :])[0]
        if len(c): zz = int(c[-1]); q.ell((x, y, zz + 1), (3, 1.4, 2.6), "mousse") if R.random() < .6 else (q.b(x, y, zz, x, y + 2, zz + 3, "bois"), q.ell((x, y + 4, zz + 4), (4, 2, 3.4), "pin", garde=lambda *d: R.random(d[0].shape) < .85))
    # cascade en deux chutes, bassin, ruisseau
    for x in range(277, 285): zz = int(max(zf[274:288])) + 5; q.b(x, RV - 2, zz, x, 146, zz, "eau"); [q.b(x, y_, zz + 1, x, y_ + int(R.integers(4, 15)), zz + 1, "ecume") for y_ in range(RV + int(R.integers(0, 8)), 140, 13)]; q.b(x, 145, zz - 44, x, 147, zz, "eau")
    k = np.hypot((X - 281) / 1.3, Z - zz - 4); q.v[:, RV - 1, :][k < 11] = m("ecume"); q.v[:, RV - 1, :][k > 5] = np.where(k[k > 5] < 11, m("eau"), q.v[:, RV - 1, :][k > 5]); q.pris |= k < 12; q.ligne([(276, RV - 1, zz + 10), (262, RV - 1, zz + 24), (250, RV - 1, zz + 44)], 7, "eau")
    # quai : bourg des familles, rizières, pontons, jonques
    G = lambda x, dz, l, p, n=1, t="ardoise", **k_: q.palais(x, zf[x] + dz, l, p, RV, n, t, mur="blanc", hm=5, **k_)
    for a in ((308, 20, 17, 11, 2), (330, 22, 11, 11, 1), (306, 40, 13, 9, 1), (326, 42, 13, 9, 2), (44, 20, 15, 11, 1), (26, 24, 11, 11, 2), (88, 24, 15, 9, 2), (52, 42, 11, 9, 1)): G(*a)
    q.ligne([(320, None, 138), (290, None, 142), (244, None, 128), (FX, None, 118), (150, None, 126), (104, None, 138), (40, None, 138)], 5, "chemin")
    for x, zz, L in ((70, 146, 26), (FX, 124, 26), (300, 160, 24)): q.b(x - 3, RV, zz, x + 3, RV, zz + L, "bois2"); [q.b(x + g * 3, RV - 2, zz + j, x + g * 3, RV + 2, zz + j, "bois3") for g in (-1, 1) for j in range(0, L + 1, 6)]; [q.b(x + g * 3, RV + 3, zz + L, x + g * 3, RV + 3, zz + L, "lampion") for g in (-1, 1)]
    for x, zz in ((84, 166), (222, 142), (160, 176), (262, 182)):
        for j in range(-9, 10): w = 3 if abs(j) < 6 else 2 if abs(j) < 8 else 0; q.b(x - w, RV - 1 + (abs(j) > 7), zz + j, x + w, RV + (abs(j) > 7), zz + j, "bois3"); 
        q.b(x, RV, zz, x, RV + 15, zz, "bois"); [q.b(x - 5 + k_ // 5, RV + 3 + k_, zz + 1, x + 5 - k_ // 4, RV + 3 + k_, zz + 1, "creme" if k_ % 3 else "treillis") for k_ in range(12)]; q.b(x - 2, RV + 1, zz - 7, x + 2, RV + 4, zz - 4, "bois2"); q.b(x, RV + 3, zz + 8, x, RV + 3, zz + 8, "lampion")
    # arène d'orage derrière le puits
    k = np.hypot((X - FX) / 44, (Z - 34) / 26)
    for y in range(6, 50): q.v[:, y, :][k < 1 - max(0, 10 - y) * .07 - max(0, (y - 32) / 18) ** 2 * .8] = 0
    q.b(FX - 4, RV, 56, FX + 4, RV + 9, 72, None); q.b(FX - 5, 5, 29, FX + 5, 5, 39, "esprit"); [q.b(FX + 34 * math.cos(a), 6, 34 + 19 * math.sin(a), FX + 1 + 34 * math.cos(a), 34, 35 + 19 * math.sin(a), "cuivre") for a in np.arange(.3, 6.2, .6)]
    for _ in range(2600):
        x, zz = int(R.integers(6, 344)), int(R.integers(6, 200)); hh = q.haut(x, zz)
        if hh > PL - 8 and zz < zf[x] - 14: q.arbre(x, zz, int(R.integers(7, 13)), ("prunier", "prunier2") if R.random() < .7 else ("pin", "pin2"), int(R.integers(3, 6)), genre="rond" if R.random() < .75 else "pin") if R.random() < .2 and hh < PL + 11 else None
        elif hh == RV and zz < rive[x] - 3 and R.random() < .35: q.arbre(x, zz, int(R.integers(6, 10)), ("prunier", "prunier2") if R.random() < .6 else ("feuille", "feuille2"), 4)
    for x, y, zz in ((150, 172, 120), (160, 176, 124), (144, 180, 118)): q.b(x - 3, y, zz, x + 3, y, zz, "ecume"); q.b(x - 1, y, zz - 1, x + 1, y, zz + 2, "ecume"); q.b(x - 4, y + 1, zz, x - 3, y + 1, zz, "raie"); q.b(x + 3, y + 1, zz, x + 4, y + 1, zz, "raie")
    lieux = [(70, 14, 168, 50, "Quai : on arrive en jonque"), (112, 32, zf[112] + 7, 40, "Montée sur pieux, seule entrée"), (142, 104, fo[142] + 19, 30, "Grand hall des Maîtres"), (142, 66, zc, 30, "Cour de l'encens"), (94, 98, fo[94] + 20, 30, "Talismans et bibliothèque"), (238, 94, fo[238] + 18, 30, "Dortoirs et réfectoire"), (298, 90, fo[290] + 19, 40, "Soins et alchimie"), (FX, 104, z, 40, "Cloche du sceau"), (FX, 15, z + 10, 60, "Puits des 108 esprits"), (FX, 196, 44, 20, "Autel du Tonnerre"), (108, 184, 70, 20, "Sept mâts de la Grande Ourse"), (126, 133, zf[126], 30, "Tombes suspendues"), (240, 126, zf[240], 30, "Grottes des ermites"), (136, 52, zf[136] + 6, 40, "Pavillons accrochés : novices"), (312, 30, 140, 50, "Bourg du quai : familles")]
    planche(q, "taoistes", "Maîtres célestes — le Monastère de la Faille", "Orthodoxe · épée, talismans, foudre · monts des Pruniers · une vie dans l'épaisseur de la falaise", ("#6f8fb5", "#f0dccb", "#9a6f7c"), ((216, 92, 392), (182, 92, 90), 56),
        [("La cour de l'encens, dans la fente", ((166, 70, 128), (132, 76, 66), 74)), ("La cloche et le puits des esprits", ((226, 50, 168), (204, 52, 88), 72)), ("Le quai et la montée", ((36, 32, 196), (112, 38, 108), 62)), ][:3],
        dict(echelle=1.78, vise=(175, 60, 105), coupe=(1, 78)), (dict(az=90, echelle=2.5, vise=(175, 110, 105), coupe=(0, FX + 1), el=0), [(0, 54, 34, "arène d'orage"), (0, 94, 122, "cloche"), (0, 30, 128, "puits"), (0, 212, 84, "autel du Tonnerre")], "Coupe : mât, chaîne, cloche, puits"), lieux,
        [("Ce que veut le chef", ["Garder 108 esprits enfermés, jour et nuit.", "La foudre recharge le sceau : mât, chaîne, cloche, puits.", "Si la cloche se tait, toute la secte le sait."]), ("Ce que fait l'architecte", ["Un monastère glissé dans une fente de la falaise.", "À l'abri de la pluie, du vent et des assauts.", "Trois mondes : rivière, falaise, plateau d'orage."]), ("Vie", ["Familles au quai, disciples dans la fente, rites en haut.", "Novices dans les pavillons accrochés, ermites dans les grottes.", "Une seule montée à couper en cas d'attaque."])], OUT, "Plan au niveau de la fente (nord en haut)", (-.45, .5, .74))

def namgung():
    """L'épée tombée du ciel a fendu la montagne : deux versants blancs, le palais sur la garde, l'escalier dans la lame."""
    N = (400, 284, 280); q = Maquette(*N, 11); X, Z = q.grille(); nb = bruit(400, 280, 24, 2) * 16 + bruit(400, 280, 8, 3) * 6; CX, CZ, G = 200, 122, 190; R = q.R
    a = np.abs(X - CX) + bruit(400, 280, 13, 6) * 7 - 3; g = X < CX; d = np.hypot(a / 1.0, np.abs(Z - 110) * 1.15); h = np.where(g, 150, 130) - np.maximum(0, d - 34) * .98 + nb - 11
    h = np.maximum(h, 9 + nb * .25); h = np.where(h > 20, np.round((h + nb * .3) / 11) * 11 * .62 + h * .38, h)                                       # bancs de granit
    Q = [(118, 222, 25, 24, "s"), (64, 176, 24, 38, "s"), (126, 166, 23, 62, "s"), (78, 112, 23, 82, "s"), (140, 104, 22, 112, "s"), (284, 222, 25, 22, "s"), (338, 172, 24, 36, "s"), (274, 160, 23, 56, "s"), (322, 110, 23, 72, "s"), (262, 100, 22, 98, "s")]
    for x, z, r, y, _ in Q: k = np.hypot(X - x, (Z - z) * 1.1) + nb * .25 - 3; u = np.clip((r + 9 - k) / 9, 0, 1); h = h * (1 - u) + y * u
    faille = np.abs(X - CX + 4 * np.sin(Z / 17)) < 19 + 3 * np.sin(Z / 9); h = np.where(faille, 30 + np.maximum(0, 60 - Z) * 1.1 - np.maximum(0, Z - 190) * .33, h); h = np.maximum(h, 4)
    q.sol(h, "herbe", ["roche3", "roche", "roche3", "roche2", "roche", "roche3"]); k = (np.abs(X - CX + 4 * np.sin(Z / 17)) < 4) & (Z > 60) & (Z < 186); q.v[:, 29, :][k] = m("eau"); q.v[:, 28, :][k] = m("eau")
    [q.b(x, 30, 61, x, 80, 62, "ecume" if x % 3 else "eau") for x in range(CX - 1, CX + 4)]; q.b(CX - 1, 81, 52, CX + 3, 82, 62, "eau")
    # la lame : elle descend dans la faille, son escalier est à l'intérieur
    for y in range(31, G - 4):
        l = 19 if y > 72 else 2 + 17 * (y - 31) / 41; e = 8 if y > 60 else 3 + 5 * (y - 31) / 29
        for i in range(-int(l), int(l) + 1): p = int(e * (1 - .62 * (abs(i) / (l + .1)) ** 1.6)); q.b(CX + i, y, CZ - p, CX + i, y, CZ + p, "acier2" if abs(i) < 4 else "acier" if i < 0 else "acier3")
        if y % 16 == 4 and y > 76: [q.ell((CX, y, CZ + s_ * 8), (4.6, 4.6, 1.2), "azurc") for s_ in (-1, 1)]; [q.ell((CX, y, CZ + s_ * 9), (2.6, 2.6, 1.2), "esprit") for s_ in (-1, 1)]
    q.helice(CX, CZ, 110, G + 62, 5); q.b(CX - 7, 109, CZ - 4, CX + 7, 109, CZ + 4, "dalle")
    for g_ in (-1, 1): q.b(CX + g_ * 5, 110, CZ - 2, CX + g_ * 21, 114, CZ + 2, None); q.b(CX + g_ * 5, 109, CZ - 2, CX + g_ * 21, 109, CZ + 2, "dalle")
    q.galerie([(146, 112, 118), (CX - 19, 109, CZ)], 7, "azur", "or"); q.galerie([(CX + 19, 109, CZ), (256, 98, 112)], 7, "azur", "or")
    q.reperes = [(CX + 13, 110, CZ), (CX - 13, 110, CZ)]
    # la garde : une terrasse en croissant, le palais et ses ailes
    for i in range(-92, 93):
        p = int(23 - abs(i) * .1); y = int(G - 1 - (3 if abs(i) < 40 else 0) + 0); b = int(3 + 6 * (1 - abs(i) / 92) + 0); q.b(CX + i, G - 1 - b, CZ - p, CX + i, G - 1, CZ + p, "ambre" if b < 5 or abs(i) % 9 else "bronze"); q.b(CX + i, G - 1, CZ - p + 1, CX + i, G - 1, CZ + p - 1, "dalle"); [q.b(CX + i, G, CZ + s_ * p, CX + i, G + (i % 4 == 0), CZ + s_ * p, "blanc") for s_ in (-1, 1)]
    for s_ in (-1, 1): q.ell((CX + s_ * 94, G - 1, CZ), (7, 7, 15), "ambre"); q.ell((CX + s_ * 92, G + 5, CZ), (8, 6, 12), None)
    q.helice_trou = (CX, CZ); q.palais(CX, CZ, 45, 27, G, 2, "azur", "or", "blanc", hm=7, bord="or", socle=2, retrait=5)
    for s_ in (-1, 1): q.hui(CX + s_ * 44, CZ - 6, 17, 15, G - 1, 2); q.hui(CX + s_ * 68, CZ - 4, 17, 13, G - 1, 2); q.b(CX + s_ * 56, G, CZ + 12, CX + s_ * 56, G + 3, CZ + 12, "roche2"); q.b(CX + s_ * 56, G + 4, CZ + 12, CX + s_ * 56, G + 4, CZ + 12, "feu")
    # le manche : tour des décrets, pommeau en anneau
    for y in range(G + 26, G + 60):
        for i in range(-8, 9):
            for j in range(-8, 9):
                r = math.hypot(i, j)
                if 5.6 < r < 8.3: q.v[CX + i, y, CZ + j] = m("or" if (y + int(math.degrees(math.atan2(j, i)) / 22.5)) % 8 < 2 else "azurc"); 
                if 5.6 < r < 8.3 and y % 9 == 0 and (abs(i) < 2 or abs(j) < 2): q.v[CX + i, y:y + 3, CZ + j] = m("feu")
    q.ell((CX, G + 60, CZ), (10, 2, 10), "ambre"); q.ell((CX, G + 60, CZ), (5.3, 3, 5.3), None)
    for s_ in range(0, 4): w = s_ * math.pi / 2; q.b(CX + 9 * math.cos(w), G + 61, CZ + 9 * math.sin(w), CX + 9 * math.cos(w), G + 66, CZ + 9 * math.sin(w), "or")
    q.toit(CX, CZ, 12, 12, G + 66, None, "azur", "or", "or")
    def volante(a, y):      # les épées des anciens tournent autour de la tour
        x, z = round(CX + 21 * math.cos(a)), round(CZ + 21 * math.sin(a))
        for j in range(22): q.b(x - (j < 18), y - j, z, x + (j < 18), y - j, z, "acier" if j else "ambre")
        q.b(x - 3, y, z, x + 3, y, z, "or"); q.b(x, y + 1, z, x, y + 5, z, "azurc"); q.b(x, y + 6, z, x, y + 6, z, "or")
    bouge(q, "épées", (CX, G - 3, CZ), [("sway", (CX, G, CZ), (0, 1, 0), 15 * i, .5, lambda i=i: volante(i * math.pi / 4 + .39, G + 50 + 5 * (i % 2))) for i in range(8)])
    # villages blancs : des maisons serrées autour d'une place, jamais alignées
    F = [(-15, -8, 17, 13, 2, "e"), (-1, -16, 19, 13, 2, "s"), (15, -7, 13, 15, 2, "o"), (-14, 9, 13, 11, 1, "e"), (15, 11, 15, 11, 2, "o")]
    for i, (x, z, r, y, _) in enumerate(Q):
        t = .25 * (i % 3 - 1); mi = -1 if i % 2 else 1
        for dx, dz, l, p, n, f in F[:5 if r > 22 else 4]:
            if f in "eo" and mi < 0: f = "o" if f == "e" else "e"
            q.hui(x + mi * dx + dz * t, z + dz - dx * t * mi, l, p, y, n, f)
        y0 = q.haut(x, z); q.b(x - 2, y0, z - 1, x + 2, y0, z + 3, "roche2"); q.b(x - 1, y0, z, x + 1, y0, z + 2, "eau") if i % 2 else (q.b(x - 2, y0, z - 1, x + 2, y0, z + 3, None), q.pris.__setitem__((x, z), False), q.arbre(x, z, 10, ("pin", "pin2"), 5, y0, "pin")); q.pris[x - 4:x + 5, z - 4:z + 6] = True
    # épées volantes qui portent des terrasses
    for x, y, z, r in ((62, 196, 128, 20), (338, 200, 118, 20), (34, 210, 84, 15), (370, 182, 82, 15)):
        q.ell((x, y - 3, z), (r, 4, r * .8), "roche"); q.ell((x, y - 1, z), (r - 1, 1.2, r * .8 - 1), "herbe"); q.v[x - r:x + r + 1, y:y + 4, z - r:z + r + 1] = 0
        for j in range(4, 52): w = max(1, int(5 * (1 - max(0, j - 34) / 18))); q.b(x - w, y - j, z - 1, x + w, y - j, z + 1, "acier"); q.b(x, y - j, z - 2, x, y - j, z + 2, "acier2")
        q.b(x - 11, y - 6, z - 3, x + 11, y - 5, z + 3, "ambre"); q.hui(x - r * .35, z - 4, 13, 11, y - 1, 1 if r < 18 else 2, fond=3); q.pris[x - 2:x + 3, z - 2:z + 3] |= False; q.arbre(x + r * .55, z - 3, 8, ("pin", "pin2"), 4, y, "pin")
    q.galerie([(CX - 86, G - 1, CZ), (80, 195, 128)], 5, "azur", "or"); q.galerie([(CX + 86, G - 1, CZ), (320, 199, 120)], 5, "azur", "or"); q.galerie([(52, 195, 116), (42, 209, 94)], 5, "azur", "or"); q.galerie([(346, 199, 106), (362, 181, 92)], 5, "azur", "or")
    # porte du sud : deux épées plantées, pont sur le ruisseau de la faille
    for s_ in (-1, 1):
        x = CX + s_ * 15; z = 236; y = q.haut(x, z) - 1; q.ell((x, y, z), (6, 4, 6), "roche"); [q.b(x - 2, y + j, z - 1, x + 2, y + j, z + 1, "acier" if j % 9 else "acier2") for j in range(30)]; q.b(x - 6, y + 30, z - 2, x + 6, y + 32, z + 2, "ambre"); q.b(x - 1, y + 33, z - 1, x + 1, y + 42, z + 1, "azurc"); q.ell((x, y + 44, z), (3, 3, 2), "or")
    q.ligne([(CX, None, 279), (CX, None, 192)], 11, "dalle", bord="dalle2")
    # arène sous la pointe
    k = np.hypot((X - CX) / 42, (Z - CZ) / 36)
    for y in range(4, 25): q.v[:, y, :][k < 1 - max(0, (y - 14) / 11) ** 2 * .5] = 0
    for j in range(20): w = 1 + (19 - 0) * j / 60; q.b(CX - w, 11 + j, CZ - 1, CX + w, 11 + j, CZ + 1, "acier")
    q.arenes = [(CX, CZ, 4, 42, 36, "epee")]; q.ligne([(CX - 11, 29, 196), (CX - 11, 29, 186), (CX - 11, 4, 146)], 7, "dalle", 1, 8)
    for _ in range(5200):
        x, z = int(R.integers(6, 394)), int(R.integers(6, 274))
        if not faille[x, z] and q.haut(x, z) <= h[x, z] + 1 and R.random() < (.2 if h[x, z] < 60 else .34): q.arbre(x, z, int(R.integers(8, 15)), ("pin", "pin2"), int(R.integers(3, 6)), genre="pin")
    lieux = [(CX, 150, CZ + 8, 30, "L'épée : l'escalier est dans la lame"), (CX, G + 20, CZ, 60, "La garde : palais du chef"), (CX, G + 50, CZ, 30, "Le manche : tour des décrets")]
    planche(q, "namgung", "Famille Namgung — l'épée qui fend la montagne", "Orthodoxe · épée · pics célestes · deux versants, une lame", ("#7fb0dc", "#e9f2f8", "#8fa9bf"), ((250, 120, 620), (200, 128, 130), 46), [("Le palais sur la garde", ((120, 232, 232), (200, 204, 122), 62)), ("Un village blanc", ((92, 66, 262), (128, 36, 206), 62)), ("La faille", ((200, 44, 262), (200, 84, 130), 72))], dict(echelle=1.55, vise=(200, 60, 140)), (dict(az=0, echelle=2.05, vise=(200, 128, 130), coupe=(2, CZ + 1), el=0), [], "Coupe"), lieux, [("", []), ("", []), ("", [])], OUT)


if __name__ == "__main__":
    OUT = sys.argv[1]
    for n in sys.argv[2:] or ("peng", "namgung", "yang", "taoistes"): dict(peng=peng, namgung=namgung, yang=yang, taoistes=tao)[n]()
