"""Famille Namgung : l'épée tombée du ciel a fendu la montagne. Mesures prises sur le croquis accepté (croquis/namgung.png).

Ordre : relief, terrasses, gorge, axe, chemins, falaises, eau, lame, garde, maisons, secret, arbres.
d = distance à l'axe de la lame ; g = -1 versant ouest, +1 versant est.
"""
import math
import numpy as np
from maquette import Maquette, bruit, m
from chemins import reseau, frolements, dilate
import pieces as P_

N = 130                                 # blocs ajoutés au nord pour bâtir aussi le dos de la montagne ; Zo = z sans eux
NX, NY, NZ = 520, 330, 340 + N
CX, CZ, G, SOL = 260, 140 + N, 212, 34      # axe, lame, sol de la garde, sol de la gorge
PZ = CZ - 7                             # centre du palais
# versant, d, z (Zo), niveau, rayon x, rayon z ; z < 84 : le dos de la montagne
TERRASSES = [(-1, 66, 114, 152, 33, 19), (-1, 106, 148, 120, 34, 19), (-1, 160, 160, 92, 34, 19), (-1, 92, 202, 88, 32, 18), (-1, 210, 186, 60, 32, 19), (-1, 142, 238, 52, 32, 18), (-1, 214, 250, 26, 34, 20), (-1, 88, 266, SOL, 36, 19),
             (1, 66, 112, 128, 33, 19), (1, 110, 146, 96, 34, 19), (1, 162, 162, 72, 34, 19), (1, 94, 202, 80, 32, 18), (1, 212, 186, 48, 32, 19), (1, 144, 236, 44, 32, 18), (1, 216, 250, 22, 34, 20), (1, 90, 266, SOL, 36, 19),
             (-1, 98, 48, 122, 33, 18), (-1, 176, 78, 78, 33, 18), (-1, 40, 4, 104, 32, 18), (-1, 126, -6, 86, 33, 18), (-1, 208, 20, 48, 33, 18), (-1, 62, -56, 62, 33, 18), (-1, 160, -62, 36, 33, 18), (-1, 88, -102, 16, 34, 17),
             (1, 98, 46, 104, 33, 18), (1, 178, 76, 64, 33, 18), (1, 46, -2, 90, 32, 18), (1, 130, -10, 70, 33, 18), (1, 210, 14, 38, 33, 18), (1, 74, -60, 50, 33, 18), (1, 166, -66, 26, 33, 18), (1, 92, -104, 12, 34, 17)]
# versant, d, z, niveau, largeur, profondeur, étages, rôle, nom
MAISONS = [(-1, 68, 108, 152, 27, 15, 2, "maitre", "Logis du premier ancien"), (-1, 120, 143, 120, 23, 15, 2, "maitre", "Logis des épéistes"), (-1, 95, 147, 120, 17, 13, 2, "dortoir", "Dortoir du vent"), (-1, 174, 155, 92, 23, 15, 2, "dortoir", "Dortoir des aînés"), (-1, 149, 160, 92, 17, 13, 2, "etude", "Salle des manuels"),
    (-1, 96, 197, 88, 25, 15, 2, "priere", "Salle du silence"), (-1, 224, 181, 60, 23, 15, 2, "dortoir", "Dortoir des disciples"), (-1, 199, 186, 60, 17, 13, 2, "soins", "Maison de soins"), (-1, 154, 233, 52, 23, 15, 2, "alchimie", "Salle des pilules"), (-1, 130, 238, 52, 17, 13, 2, "the", "Maison de thé"),
    (-1, 226, 245, 26, 23, 15, 2, "famille", "Grande maison du sud"), (-1, 201, 250, 26, 17, 13, 2, "garde", "Corps de garde ouest"), (-1, 78, 260, SOL, 27, 15, 2, "refectoire", "Réfectoire"), (-1, 106, 264, SOL, 17, 13, 1, "cuisine", "Cuisines"),
    (1, 68, 106, 128, 27, 15, 2, "maitre", "Logis du second ancien"), (1, 124, 141, 96, 23, 15, 2, "dortoir", "Dortoir de l'aube"), (1, 99, 145, 96, 17, 13, 2, "maitre", "Logis des sœurs d'armes"), (1, 176, 157, 72, 23, 15, 2, "famille", "Maison des cousins"), (1, 151, 162, 72, 17, 13, 2, "famille", "Maison du lettré"),
    (1, 98, 197, 80, 25, 15, 2, "armes", "Salle d'armes"), (1, 226, 181, 48, 23, 15, 2, "famille", "Maison aux pins"), (1, 201, 186, 48, 17, 13, 1, "reserve", "Grenier"), (1, 156, 231, 44, 23, 15, 2, "marche", "Marché"), (1, 132, 236, 44, 17, 13, 2, "famille", "Maison du tisserand"),
    (1, 228, 245, 22, 23, 15, 1, "forge", "Forge des épées"), (1, 203, 250, 22, 17, 13, 2, "garde", "Corps de garde est"),
    # le dos de la montagne : façades au nord, vers la vallée
    (-1, 98, 52, 122, 25, 15, 2, "maitre", "Logis du vent du nord"), (-1, 190, 82, 78, 21, 15, 2, "famille", "Maison du forgeron"), (-1, 166, 78, 78, 17, 13, 2, "dortoir", "Dortoir de l'ouest"), (-1, 40, 8, 104, 25, 15, 2, "etude", "Bibliothèque du nord"),
    (-1, 140, -2, 86, 21, 15, 2, "dortoir", "Dortoir des neiges"), (-1, 114, -6, 86, 17, 13, 2, "famille", "Maison des jumeaux"), (-1, 208, 24, 48, 25, 15, 2, "famille", "Grande maison de l'ouest"), (-1, 76, -52, 62, 21, 15, 2, "priere", "Salle des stèles"), (-1, 50, -56, 62, 17, 13, 2, "maitre", "Logis du gardien"),
    (-1, 160, -58, 36, 25, 15, 2, "famille", "Maison de l'étang"), (-1, 102, -98, 16, 21, 15, 2, "garde", "Garde du nord"), (-1, 76, -102, 16, 17, 13, 1, "reserve", "Écurie du nord"),
    (1, 98, 50, 104, 25, 15, 2, "maitre", "Logis de la lune"), (1, 192, 80, 64, 21, 15, 2, "dortoir", "Dortoir de l'est"), (1, 168, 76, 64, 17, 13, 2, "soins", "Herboristerie"), (1, 46, 2, 90, 25, 15, 2, "armes", "Salle des épées anciennes"),
    (1, 144, -6, 70, 21, 15, 2, "famille", "Maison de la brodeuse"), (1, 118, -10, 70, 17, 13, 2, "the", "Thé des nuages"), (1, 210, 18, 38, 25, 15, 2, "famille", "Grande maison de l'est"), (1, 88, -56, 50, 21, 15, 2, "dortoir", "Dortoir des novices"), (1, 62, -60, 50, 17, 13, 2, "famille", "Maison du peintre"),
    (1, 166, -62, 26, 25, 15, 2, "famille", "Maison des vergers"), (1, 106, -100, 12, 21, 15, 2, "refectoire", "Auberge du nord"), (1, 80, -104, 12, 17, 13, 1, "cuisine", "Cuisine de l'auberge")]
TERRASSES = [(g, d, z + N, *r) for g, d, z, *r in TERRASSES]; MAISONS = [(g, d, z + N, *r) for g, d, z, *r in MAISONS]
BALCONS = {-1: (88, 120, 152, 184), 1: (80, 96, 128, 160)}; PONTS = {-1: (88, 120, 152), 1: (80, 96, 128)}

def interpole(pts, X, Z):
    """Relief lisse qui passe par chaque point (x, z, hauteur)."""
    P = np.array(pts, float); n = len(P); D = np.hypot(P[:, None, 0] - P[None, :, 0], P[:, None, 1] - P[None, :, 1]); A = np.ones((n + 1, n + 1)); A[:n, :n] = D; A[n, n] = 0; w = np.linalg.solve(A, np.append(P[:, 2], 0)); h = np.full(X.shape, w[n])
    for (x, z, _), k in zip(P, w): h += k * np.hypot(X - x, Z - z)
    return h

def famille():
    q = Maquette(NX, NY, NZ, 11); X, Z = q.grille(); Zo = Z - N; q.lisse = True; R = q.R; fin = bruit(NX, NZ, 5, 7); nb = bruit(NX, NZ, 26, 2) - .5; n8 = bruit(NX, NZ, 9, 3) - .5; q.reseau = True; D = X - CX
    # ---- relief : deux versants qui montent vers la faille, trois quarts de la lame
    pts = [(CX + g * d, z, y) for g, d, z, y, *_ in TERRASSES]
    for g, s in ((-1, 166), (1, 142)): pts += [(CX + g * 50, 84, s), (CX + g * 46, 128, s - 12), (CX + g * 96, 84, s - 26), (CX + g * 150, 92, s - 62), (CX + g * 60, 40, s - 62), (CX + g * 200, 110, 50), (CX + g * 64, 178, 104), (CX + g * 62, 226, 66), (CX + g * 130, 330, 8), (CX + g * 70, 310, 10), (CX + g * 258, 320, 6), (CX + g * 258, 180, 24), (CX + g * 258, 60, 20), (CX + g * 256, -30, 12), (CX + g * 250, -126, 4), (CX + g * 130, -128, 4)]
    pts += [(CX, 60, 118), (CX - 20, 84, 119), (CX + 20, 84, 119), (CX, -20, 78), (CX, -80, 30), (CX, -126, 5)]; nt = len(TERRASSES); pts = pts[:nt] + [(x, z + N, y) for x, z, y in pts[nt:]]
    h = interpole(pts, X, Z) + nb * 16 * np.clip((Zo - 20) / 60, .5, 1) + n8 * 7; ban = 17 + 5 * nb; f = h / ban; k = f - np.floor(f); h = h * .45 + .55 * ban * (np.floor(f) + np.clip(k * 2.6 - .8, 0, 1))      # falaises entre les replats
    # ---- terrasses : vertes et plates, bord franc
    mieux = np.full(h.shape, 9.); niv = np.zeros(h.shape)
    for g, d, z, y, rx, rz in TERRASSES: k = np.hypot((X - CX - g * d) / rx, (Z - z) / rz) + n8 * .22; niv = np.where(k < mieux, y, niv); mieux = np.minimum(mieux, k)
    plat = mieux < 1
    for g, y in ((-1, 152), (1, 128)): k = (g * D > 30) & (g * D < 58) & (Zo > 118) & (Zo < 148); plat |= k; niv[k] = y      # tête de pont au ras de la faille
    for g, d, z, y, rx, rz in TERRASSES: k = (np.hypot((X - CX - g * d) / rx, (Z - z) / rz) + n8 * .22 - 1) * rz; h = np.where(k < 15, np.clip(h, y - np.maximum(0, k) * 3.4, y + np.maximum(0, k) * 3.4), h)
    h = np.where(plat, niv, h)
    # ---- la gorge : serrée contre la lame, large derrière et devant
    larg = np.interp(Zo, (90, 118, 129, 156, 178, 250, 262), (49, 48, 37, 37, 47, 54, 48)) + np.where((Zo > 126) & (Zo < 152), 0, n8 * 9); zn = 95 + 2 * (fin - .5); gorge = (np.abs(D) < larg) & (Zo > zn) & (Zo < 285); h = np.where(gorge, SOL, h)
    devant = (np.abs(D) < 50 + 8 * n8) & (Zo >= 285); pente = 1 + 5 * np.clip((337 - Zo) / 10 + n8 * .7 * np.clip((337 - Zo) / 6, 0, 1), 0, 1)
    # un étang de chaque côté de l'escalier : l'eau des petites chutes y arrive, et passe de l'un à l'autre sous une arche
    ke = np.hypot((np.abs(D) - 27 - 3 * nb) / 18, (Zo - 306) / 15) + n8 * .5 + (fin - .5) * .16; etang = ((ke < 1) & (np.abs(D) > 8) | (np.abs(D) <= 9) & (np.abs(Zo - 309) < 3)) & (Zo > 286); q.etang = etang; pente = np.where(ke < 1.4, np.maximum(pente, 6), pente)
    h = np.where(devant, pente, h); d_ = np.maximum(np.abs(D) - 50 - 8 * n8, 0); h = np.where((Zo >= 285) & ~devant, np.minimum(h, pente + d_ * 1.5), h); h = np.maximum(h, 1)
    hl = larg - 7 - 5 * fin; h = np.where(etang, np.where(np.abs(D) < 9, 3, 5 - 3.4 * np.sqrt(np.clip(1 - ke, 0, 1))), h); lac = gorge & (np.abs(D) < hl) & (Zo > 104) & (Zo < 243 + 6 * n8); h = np.where(lac, 32 - 4.2 * np.sqrt(np.clip(1 - (D / hl) ** 2, 0, 1)) * np.clip((246 - Zo) / 14, .2, 1), h)
    # ---- axe : grand escalier par volées de 7, puis la place au bord du lac
    ax = {}; y, c = 1, 0
    for z in range(337 + N, 283 + N, -1):
        for a in range(-5, 6): ax[CX + a, z] = y
        if y < SOL and c < 7: y += 1; c += 1
        else: c = c + 1 if c < 9 else 0
    assert y == SOL, y
    for x, z in np.argwhere((np.abs(D) < 42) & (Zo > 250) & (Zo < 285)):
        if not (18 < abs(x - CX) < 37 and z > 274 + N): ax[x, z] = SOL
    # ---- sols des maisons
    garde = np.zeros(h.shape, bool); bloque = np.zeros(h.shape, bool); portes = {}; M = [(CX + g * d, *r) for g, d, *r in MAISONS]
    def pad(x, z, a, c, y): k = np.maximum(np.maximum(np.abs(X - x) - a, np.abs(Z - z) - c), 0) + fin * 1.5; h[:] = np.where(k <= 1.5, y, np.where(k < 9, np.clip(h, y - k * 3, y + k * 3), h))
    dos = lambda z: -1 if z < 90 + N else 1                                    # sens de la façade
    for x, z, y, l, p, n, role, nom in M: pad(x, z + 4 * dos(z), l // 2 + 3, p // 2 + 6, y)
    for x, z, y, l, p, n, role, nom in M: a, c = l // 2, p // 2; f = dos(z); h[x - a - 2:x + a + 3, z - c - (2 if f > 0 else 6):z + c + (7 if f > 0 else 3)] = y; garde |= (np.abs(X - x) <= a + 2) & (np.abs(Z - z) <= c + 2); bloque |= (np.abs(X - x) <= a + 3) & (np.abs(Z - z) <= c + 3); portes[nom] = (x, z + f * (c + 5), y)
    lx0, lz0 = CX + 74, 254 + N; k = (X > lx0 - 4) & (X < lx0 + 40) & (Z > lz0 - 4) & (Z < lz0 + 31); h[k] = SOL; garde |= k & (X >= lx0 - 1); bloque |= k & (X >= lx0 - 2); portes["Cour d'armes"] = (lx0 - 4, lz0 + 13, SOL)
    portes |= {"Pont du premier ancien": (CX - 46, CZ - 1, 152), "Pont du second ancien": (CX + 46, CZ - 1, 128), "Galerie du vent": (CX - 86, CZ + 21, 120), "Galerie de l'aube": (CX + 88, CZ + 19, 96), "Galerie du silence": (CX - 72, CZ + 73, 88), "Galerie des armes": (CX + 74, CZ + 73, 80), "Porte du nord": (CX, 8, 5)}
    zf = int(np.median([max(np.nonzero(h[x, 80 + N:110 + N] > 90)[0]) + 80 + N for x in (CX - 27, CX + 27)])); pied = (np.abs(np.abs(D) - 27) < 19) & (Zo > 84) & (Zo < 124)
    h = np.round(h).astype(int); net, T1 = reseau(h, portes, ax, bloque | lac | etang | pied | (np.abs(D) < larg + 7) & (Zo < 250) & (Zo > 84), garde, volee=8, poids=1.7); SX, SZ = CX - 43, zf + 9
    net3, T3 = reseau(h, {"Sentier de l'eau": (SX, SZ, SOL)}, {(x, z): int(net[x, z]) for x, z in np.argwhere(net > 0)}, bloque | lac | pied & (D > -42) & (Zo < 118), garde, r=1); net3[net > 0] = 0; q.net = np.maximum(net, net3); q.traces = T1 | T3; print("frôlements :", frolements(net)); q.portes = portes
    # ---- falaises qui serpentent, sauf près des chemins, des murs et de l'eau
    w1, w2 = ((bruit(NX, NZ, 9, a) - .5) * 15 + (bruit(NX, NZ, 4, a + 1) - .5) * 6 for a in (51, 53)); fige = (dilate((q.net > 0) * 1, 6) > 0) | (dilate(garde * 1, 5) > 0) | (dilate(lac * 1, 3) > 0) | devant | (np.abs(D) < 60) & (Zo > 244) | pied | (np.abs(D) < 58) & (Zo > 116) & (Zo < 152) | (ke < 1.3) & (Zo > 280)
    ser = h[np.clip(X + w1, 0, NX - 1).astype(int), np.clip(Z + w2, 0, NZ - 1).astype(int)]; h = np.where(fige, h, np.maximum(ser, 1))
    q.sol(h, "herbe", ["roche", "roche2", "roche", "roche3", "roche"], pente=1.3); q.h = h
    # fissures sombres et verticales, paroi noire dans la faille : la roche a été tranchée
    roc = np.isin(q.v, [m(t) for t in ("roche", "roche2", "roche3")]); fente = (bruit(NX, NZ, 3, 61) + .3 * bruit(NX, NZ, 20, 62) > .98) & (np.abs(D) > larg); paroi = (dilate(gorge * 1, 5) > 0) & (Zo < 250) & (bruit(NX, NZ, 4, 63) < .78); q.v[roc & (fente | paroi)[:, None, :]] = m("faille"); del roc; q.v[(q.v == m("terre")) & gorge[:, None, :] & (np.arange(NY)[None, :, None] < SOL - 3)] = m("roche2")
    e = lac[:, None, :] & (np.arange(NY)[None, :, None] < SOL) & (q.v == 0); q.v[e] = m("eau"); e = etang[:, None, :] & (np.arange(NY)[None, :, None] < 6) & (q.v == 0); q.v[e] = m("eau"); del e
    for x, z in np.argwhere((lac | etang) & (fin > .4)): q.v[x, max(0, int(h[x, z]) - 1), z] = m("roche2")
    gx, gz = np.gradient(h.astype(float)); pr = np.argwhere((np.hypot(gx, gz) > 5) & (dilate((q.net > 0) * 1, 4) == 0) & (dilate(garde * 1, 3) == 0) & ~pied & ~devant & ((np.abs(D) > 62) | (Zo < 110) | (Zo > 160)) & ~etang); lo, hi = dilate(h, 3, np.minimum), dilate(h, 3)
    for x, z in pr[R.permutation(len(pr))[:2900]]:
        if hi[x, z] - 2 > lo[x, z]: y = int(R.integers(lo[x, z], hi[x, z] - 2)); r = R.uniform(1.6, 3.8); y > 9 and q.ell((x, y, z), (r, r * R.uniform(1, 2.4), r), ("roche", "roche2", "faille", "roche3")[int(R.integers(4))])
    # ---- eau : deux chutes de 85 derrière la lame, deux petites qui bordent l'escalier
    q.chutes = [P_.cascade(q, CX - 27, zf, 118, SOL - 1, 1, fin, grotte=True, paliers=((0, 3, 0, 1), (24, 5, 1, 5), (52, 8, 0, 9))), P_.cascade(q, CX + 27, zf, 118, SOL - 1, -1, fin, paliers=((0, 2, 0, 1), (34, 5, 1, 5), (60, 7, 0, 9)))]
    P_.cascade(q, CX - 27, 284 + N, SOL - 1, 5, 1, fin, paliers=((0, 3, 0, 1), (8, 5, 0, 4), (17, 7, 0, 8))); P_.cascade(q, CX + 27, 284 + N, SOL - 1, 5, -1, fin, paliers=((0, 3, 0, 1), (12, 6, 1, 5)))
    GC, GF = q.chutes[0]["c"], q.chutes[0]["f"]
    for x in range(SX - 1, GC - 3):
        for z in range(SZ - 2, SZ + 1): z_ = min(z, GF.get(x, 999) - 1); q.v[x, SOL - 2:SOL, z_] = m("roche2"); q.v[x, SOL:SOL + 5, z_] = 0
    # ---- grand escalier et pavage
    for (x, z), y in ax.items():
        if z < 284 + N: continue
        q.b(x, max(1, y - 10), z, x, y - 1, z, "pave"); q.b(x, y, z, x, y + 9, z, None)
        if abs(x - CX) == 5: s_ = 1 if x > CX else -1; q.b(x + s_, 1, z, x + s_ * 2, y - 1, z, "dalle2"); q.b(x + s_, y, z, x + s_, y, z, "muret"); z % 10 == 0 and (q.b(x + s_, y + 1, z, x + s_, y + 1, z, "muret"), q.b(x + s_, y + 2, z, x + s_, y + 2, z, "lampion"))
    for x in range(CX - 7, CX + 8):                                           # l'arche sous l'escalier
        for z in range(300 + N, 319 + N):
            if q.v[x, 6:10, z].min() == 0: w = q.v[x, 1:10, z]; w[w == 0] = m("dalle2")
            d = abs(z - 309 - N); d < 4 and abs(x - CX) == 7 and q.b(x, 6, z, x, 9 + (d < 3), z, "muret")
            if d < 3: q.b(x, 2, z, x, 5, z, "eau"); q.b(x, 6, z, x, 8 + (d < 2), z, None); q.v[x, 1, z] = m("roche2")
    for g, d, z, r in ((-1, 31, 309, 3), (-1, 40, 301, 2), (-1, 20, 315, 2), (1, 24, 311, 3), (1, 38, 307, 2.4), (1, 34, 317, 1.8)): q.ell((CX + g * d, 5, z + N), (r, r * .9, r * 1.2), ("roche", "roche3", "mousse")[int(r * 10) % 3])
    for g, d, z, t in ((-1, 34, 312, 11), (-1, 23, 307, 7), (1, 30, 305, 9), (1, 19, 313, 6), (1, 39, 314, 13)): P_.epee(q, CX + g * d, z + N, 5, t, int(t > 8))      # les épées rendues à l'eau
    def pave(n, larg3=False):
        for x, z in np.argwhere(n > 0):
            if z >= 284 + N and abs(x - CX) < 8: continue
            y = int(n[x, z]); q.v[x, y:y + 7, z] = 0; q.v[x, y - 1, z] = m(("mousse2" if fin[x, z] > .5 else "chemin") if larg3 else "pave"); k = y - 2; q.pris[x, z] = True
            while k > 0 and k > y - 30 and q.v[x, k, z] == 0: q.v[x, k, z] = m("dalle2" if k > y - 4 else "roche"); k -= 1
            if not larg3 and any(n[x + a, z + b] == 0 and h[x + a, z + b] < y - 2 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): q.v[x, y, z] = m("muret")
    pave(net); pave(net3, True)
    for nom, tr in T1.items():
        for x, z, y in tr[8::16]:
            for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3)):
                u, v = x + a, z + b
                if not q.net[u, v] and not bloque[u, v] and abs(h[u, v] - y) < 2 and q.haut(u, v) == h[u, v]: q.b(u, h[u, v], v, u, h[u, v], v, "lampion"); q.pris[u, v] = True; break
    for x in range(CX - 41, CX + 42):                                         # parapet de la place, face à la lame
        if abs(x - CX) % 6 == 0: q.b(x, SOL, 251 + N, x, SOL + 1, 251 + N, "muret"); q.b(x, SOL + 2, 251 + N, x, SOL + 2, 251 + N, "lampion") if abs(x - CX) % 12 == 0 else None
        elif abs(x - CX) < 36: q.b(x, SOL, 251 + N, x, SOL, 251 + N, "muret")
    # ---- l'arène, sous la pointe ; creusée avant la lame, qui perce son plafond
    f2 = bruit(NX, NZ, 7, 30); ka = np.hypot(D / 46, (Z - CZ) / 33)
    for y in range(6, 26): q.v[:, y, :][ka + (f2 - .5) * .16 < math.sqrt(max(0, 1 - max(0, (y - 11) / 15) ** 2))] = 0
    q.v[:, 5, :][ka < 1.12] = m("roche2"); q.v[:, 5, :][ka < .84] = m("sable"); an = np.arctan2(Z - CZ, D)
    for i in range(9):                                                       # le choc de la pointe a étoilé le sol
        a = i * math.tau / 9 + R.uniform(-.2, .2); x, z = float(CX), float(CZ)
        for s_ in range(int(22 + 12 * (i % 3))):
            a += R.uniform(-.22, .22); x += math.cos(a); z += math.sin(a) * .8; w = 1 if s_ < 10 else 0; q.b(x, 5, z, x + w, 5, z, "esprit" if s_ < 7 else "faille")
    # ---- la lame
    def demi(y): return 18 * min(1, max(0, (y - 11) / 62)) ** .75
    def epais(y, i): w = max(demi(y), .1); return max(0, 12 * min(1, max(0, (y - 11) / 54)) ** .75 * (1 - .72 * min(1, abs(i) / w) ** 1.7))
    for y in range(12, G - 2):
        w = int(round(demi(y)))
        for i in range(-w, w + 1): e = int(round(epais(y, i))); gou = abs(i) <= 3 and y > 62; e -= gou; q.b(CX + i, y, CZ - e, CX + i, y, CZ + e, "lamef" if gou else "tranchant" if abs(i) >= w - 1 and w > 3 else "lame" if i < 0 else "lame2")
    for y0 in range(80, 192, 18):                                            # sept sceaux d'épée dans la gouttière
        for a in range(-5, 6):
            for b in range(-6, 7):
                r = math.hypot(a, b)
                if abs(r - 4.4) < .8 or a == 0 and abs(b) < 7:
                    c = np.nonzero(q.v[CX + a, y0 + b, CZ - 14:CZ + 15])[0] + CZ - 14; q.v[CX + a, y0 + b, [c[0], c[-1]]] = m("esprit" if r < .5 or a == 0 and abs(b) in (4, 6) else "rune")
    for i in range(13): a = i * math.tau / 13 + .2; r = 2 + 2.2 * f2[i * 9, 40]; q.ell((CX + (13 + 3 * (i % 2)) * math.cos(a), SOL - 1, CZ + (11 + 3 * (i % 2)) * math.sin(a)), (r, r * (1.2 + i % 3 * .5), r), ("faille", "roche2", "roche")[i % 3])      # éclats de roche autour de l'impact
    # ---- la garde : un croissant d'or aux bouts relevés
    F = lambda i: np.interp(abs(i), (0, 25, 36, 80, 97), (30, 30, 20, 18, 11)); B = lambda i: np.interp(abs(i), (0, 27, 38, 80, 97), (27, 27, 21, 18, 11)); q.ell((CX, G - 15, CZ), (23, 7, 15), "ambre"); q.ell((CX, G - 21, CZ), (20, 2, 13.5), "dorure")
    for i in range(-97, 98):
        ep = 5 + 10 * (1 - (abs(i) / 97) ** 2); f_, b_ = int(round(F(i))), int(round(B(i)))
        for z in range(-b_, f_ + 1):
            k = abs(z) / (f_ if z > 0 else b_); e = max(2, int(round(ep * (1 - .62 * k * k)))); q.b(CX + i, G - e, CZ + z, CX + i, G - 1, CZ + z, "dorure" if k == 1 and abs(i) % 12 < 2 else "ambre"); q.v[CX + i, G - 1, CZ + z] = m("dorure" if k > .96 else "pave" if abs(i) < 88 else "ambre")
            if k == 1 and abs(i) < 88: q.b(CX + i, G, CZ + z, CX + i, G + (i % 6 == 0), CZ + z, "muret"); i % 24 == 0 and q.b(CX + i, G + 2, CZ + z, CX + i, G + 2, CZ + z, "lampion")
    for g in (-1, 1):
        q.ell((CX + g * 95, G + 1, CZ), (8, 8, 15), "ambre"); q.ell((CX + g * 99, G + 7, CZ), (5, 4, 9), "ambre"); q.ell((CX + g * 95, G + 2, CZ), (8.4, 3, 15.4), "dorure", garde=lambda a, b, c: np.abs(b) < .6); q.b(CX + g * 84, G, CZ - 3, CX + g * 107, G + 5, CZ + 3, None); q.b(CX + g * 84, G - 1, CZ - 3, CX + g * 104, G - 1, CZ + 3, "pave"); q.b(CX + g * 94, G + 6, CZ, CX + g * 94, G + 6, CZ, "feu")
    # puits : escalier d'honneur dans la lame, un demi-tour tous les huit blocs, sortie par une volée sous le palais
    kp = np.hypot(D, Z - CZ)
    for y in range(79, 203): q.v[:, y, :][(kp >= 8.5) & (kp < 9.7)] = m("azurc" if y % 16 == 15 else "dalle2" if y % 16 in (0, 14) else "dalle"); q.v[:, y, :][kp < 8.5] = m("pave") if y == 79 else 0
    q.puits = dict(x=CX, z=CZ, y0=80, y1=G - 20, r=8, tours=7, a0=-13, sortie=G, deborde=27, ouvert=True)
    q.b(CX + 23, G - 1, CZ - 2, CX + 28, G - 1, CZ + 1, None)
    for z in (CZ - 3, CZ + 2): q.b(CX + 25, G, z, CX + 29, G, z, "muret"); q.b(CX + 29, G + 1, z, CX + 29, G + 1, z, "muret"); q.b(CX + 29, G + 2, z, CX + 29, G + 2, z, "lampion")
    # balcons de la lame, ponts suspendus, galeries dans la roche
    for g in (-1, 1):
        for y in BALCONS[g]:
            q.b(CX + g * 15, y - 1, CZ - 5, CX + g * 26, y - 1, CZ + 5, "dalle2"); q.b(CX + g * 19, y, CZ - 5, CX + g * 26, y + 6, CZ + 5, None); q.b(CX + g * 9, y, CZ - 2, CX + g * 19, y + 4, CZ + 2, None); q.b(CX + g * 9, y - 1, CZ - 2, CX + g * 19, y - 1, CZ + 2, "pave")
            for z in (-5, 5): q.b(CX + g * 19, y, CZ + z, CX + g * 26, y, CZ + z, "treillis"); q.b(CX + g * 26, y, CZ + z, CX + g * 26, y + 1, CZ + z, "bois3"); q.b(CX + g * 26, y + 2, CZ + z, CX + g * 26, y + 2, CZ + z, "lampion"); [q.b(CX + g * (17 + j), y - 4 + j, CZ + z * .6, CX + g * (18 + j), y - 4 + j, CZ + z * .6, "bois3") for j in range(3)]
            q.b(CX + g * 26, y, CZ - 4, CX + g * 26, y, CZ + 4, "treillis")
            if y == PONTS[g][-1]: q.b(CX + g * 38, y, CZ - 2, CX + g * 50, y + 3, CZ + 2, None); q.b(CX + g * 38, y - 1, CZ - 2, CX + g * 50, y - 1, CZ + 2, "pave")
            if y in PONTS[g]: q.b(CX + g * 26, y, CZ - 2, CX + g * 26, y, CZ + 2, None); P_.pont(q, (CX + g * 27, y, CZ), (CX + g * 40, y, CZ), 1)
    def galerie(pts, y):
        C = [(round(a + (c - a) * i / 90), round(b + (d - b) * i / 90)) for (a, b), (c, d) in zip(pts, pts[1:]) for i in range(91)]; S = {(x + a, z + b) for x, z in C for a in range(-2, 3) for b in range(-2, 3)}
        for x, z in {(x + a, z + b) for x, z in S for a in (-1, 0, 1) for b in (-1, 0, 1)}:
            if (x, z) not in S and h[x, z] > y + 2: w = q.v[x, y - 1:y + 6, z]; w[w > 0] = m("dalle2")
        for x, z in S: q.v[x, y:y + 5, z] = 0; q.v[x, y - 1, z] = m("pave"); w = q.v[x, y + 5, z]; q.v[x, y + 5, z] = m("dalle2") if w else 0
        for x, z in C[20::45]: q.v[x, y + 4, z] = m("lampion") if q.v[x, y + 5, z] else 0
    galerie([(CX - 38, CZ), (CX - 84, CZ), (CX - 84, CZ + 21)], 120); galerie([(CX + 38, CZ), (CX + 86, CZ), (CX + 86, CZ + 19)], 96); galerie([(CX - 38, CZ), (CX - 72, CZ), (CX - 72, CZ + 71)], 88); galerie([(CX + 38, CZ), (CX + 74, CZ), (CX + 74, CZ + 71)], 80)
    # ---- maisons blanches des versants
    for x, z, y, l, p, n, role, nom in M: P_.blanche(q, x, z, l, p, y, n, face="sn"[dos(z) < 0]); q.bats[-1].update(role=role, nom=nom)
    P_.lice(q, lx0, lz0, lx0 + 36, lz0 + 26, SOL, fin)
    # ---- le palais, sur la garde
    q.palais(CX, PZ, 45, 27, G, 2, "tuile", "noir", "blanc", hm=10, bord="noir", socle=2, col="azurc", base="pave", tre="fenetre"); q.bats[-1].update(role="chef", nom="Palais de la Garde"); E1 = q.bats[-1]["etages"][1]
    P_.portique(q, CX, PZ + 14, G + 2, haut=13, prof=5, t="tuile", bord="noir", col="azurc", signe=("#####", "..#..", "#####", ".#.#.", "#...#"))
    for g in (-1, 1): P_.epee(q, CX + g * 15, CZ + 25, G, 9, 1)
    # deux ailes en miroir : deux maisons autour d'un jardin clos à porte de lune, parterres devant, allée au milieu
    for d, role, nom in ((-45, "conseil", "Salle du conseil"), (-75, "maitre", "Logis du chef"), (45, "etude", "Salle des stratégies"), (75, "ancetres", "Salle des ancêtres")): P_.blanche(q, CX + d, CZ - 8, 19, 13, G, 2, fond=1); q.bats[-1].update(role=role, nom=nom)
    for g in (-1, 1):
        x = CX + g * 60; q.b(x - 5, G - 1, CZ - 16, x + 5, G - 1, CZ - 4, "herbe"); q.b(x - 1, G - 1, CZ - 9, x + 1, G - 1, CZ - 4, "pave"); q.b(x - 5, G, CZ - 3, x + 5, G + 4, CZ - 3, "blanc"); q.b(x - 5, G, CZ - 3, x + 5, G, CZ - 3, "dalle2"); q.b(x - 5, G + 5, CZ - 3, x + 5, G + 5, CZ - 3, "faitex")
        for i in range(-3, 4):
            for j in range(0, 6):
                r = math.hypot(i, j - 1.6)
                if r < 3.1 and j < 5: q.v[x + i, G + j, CZ - 3] = 0 if r < 2.3 else m("dalle2")
        P_.sapin(q, x - 3, CZ - 12, 9, G); P_.epee(q, x + 2, CZ - 13, G, 5, 0); q.b(x + 4, G, CZ - 7, x + 4, G, CZ - 7, "lampion"); q.ell((x + 4, G, CZ - 11), (1.3, 1.2, 1.3), "roche")
        for d0, d1 in ((38, 52), (57, 63), (68, 82)):
            a, b = sorted((CX + g * d0, CX + g * d1)); q.b(a, G - 1, CZ + 9, b, G - 1, CZ + 14, "dalle2"); q.b(a + 1, G - 1, CZ + 10, b - 1, G - 1, CZ + 13, "herbe"); q.pris[a:b + 1, CZ + 9:CZ + 15] = True
            if d1 - d0 > 8: P_.sapin(q, a + 4, CZ + 12, 8, G); P_.sapin(q, b - 4, CZ + 11, 6, G); q.ell(((a + b) // 2, G, CZ + 12), (1.6, 1.3, 1.2), "roche3"); q.b((a + b) // 2 + 3, G, CZ + 11, (a + b) // 2 + 3, G, CZ + 11, "lampion")
            else: P_.epee(q, (a + b) // 2, CZ + 12, G, 8, 1)
    # grandes bannières du clan : en haut de l'escalier, aux coins de la place, sur la garde, au mur du palais
    o = q.__dict__.setdefault("objets", []); o += [(CX + g * a, y, z, "namgung_banner[great=true,mast=true]", "south") for g in (-1, 1) for a, y, z in ((9, SOL, 282 + N), (39, SOL, 254 + N), (29, G, CZ + 22))] + [(CX + g * 11, E1[2] + 8, PZ + E1[1] + 2, "namgung_banner[great=true,mast=false]", "south") for g in (-1, 1)]
    # ---- le manche : tour des décrets, spirale d'or, pommeau en anneau, gland bleu
    y0, yt = E1[2] + E1[3] + 2, G + 78; kt = np.hypot(D, Z - PZ); ang = np.degrees(np.arctan2(Z - PZ, D))
    for y in range(y0, yt):
        q.v[:, y, :][kt < 8.6] = 0; s_ = (kt >= 8.6) & (kt < 10.3); q.v[:, y, :][s_] = np.where((y + ang / 30) % 12 < 3, m("or"), np.where((y % 12 > 7) & ((ang + 180) % 90 < 8) & ((y + ang / 30) % 12 > 5), m("feu"), m("tuile")))[s_]
    o = q.__dict__.setdefault("objets", []); haut = range(y0 + 3, yt - 6, 9)
    for y in haut:
        q.v[:, y - 1, :][kt < 8.6] = m("bois2"); [o.append((CX + a, y, PZ + b, "scroll_rack", f)) for a, b, f in ((-3, -7, "south"), (3, -7, "south"), (-7, -3, "east"), (-7, 3, "east"), (7, -3, "west"), (7, 3, "west"))]; q.b(CX, y + 5, PZ + 6, CX, y + 5, PZ + 6, None)
    q.v[:, yt - 1, :][kt < 12.5] = m("bois2"); q.v[:, yt - 2, :][(kt > 8.5) & (kt < 11.5)] = m("or"); q.v[:, yt, :][(kt >= 11.5) & (kt < 12.5)] = m("or"); q.helice(CX, PZ, E1[2], yt, 4, pas=8)
    Y, r_ = np.arange(NY)[None, :], 13
    for j in range(-3, 4): k = np.hypot(np.hypot(D[:, :1], Y - yt - r_ - 3) - r_, j) < 2.9; q.v[:, :, PZ + j][k] = m("ambre")
    q.v[:, yt:yt + 5, :][(kt < 6)[:, None, :].repeat(5, 1)] = 0; q.v[:, yt - 1, :][(kt < 6)] = m("bois2")
    def gland():
        for p in P_.courbe([(CX + 8, yt + 5, PZ + 4), (CX + 13, yt - 4, PZ + 13), (CX + 8, yt - 16, PZ + 15), (CX + 15, yt - 28, PZ + 18), (CX + 13, yt - 40, PZ + 20)]): q.ell(p, (1.3, 1, 1.3), "rune")
        q.ell((CX + 13, yt - 42, PZ + 20), (2.3, 2, 2.3), "or"); [q.b(CX + 13 + a, yt - 52 - (a * a + b) % 3, PZ + 20 + b, CX + 13 + a, yt - 44, PZ + 20 + b, "azurc") for a in (-1, 0, 1) for b in (-1, 0, 1)]
    from sectes import bouge
    bouge(q, "gland", (CX + 10, yt - 2, PZ), [("sway", (CX + 8, yt + 5, PZ + 4), (1, 0, 0), 0, .05, gland)])
    # ---- quatre épées volantes, reliées à la garde par des ponts
    def volante(x, y, z, rx, rz, maisons):
        k = np.hypot((X - x) / rx, (Z - z) / rz) + n8 * .12
        for j in range(1, 9): q.v[:, y - j, :][k < 1 - ((j - 1) / 8.5) ** 2] = m("herbe" if j == 1 else "terre" if j == 2 else ("roche", "roche2", "roche3")[j % 3])
        q.v[:, y:y + 3, :][(k < 1)[:, None, :].repeat(3, 1)] = 0
        q.b(x - 12, y - 11, z - 3, x + 12, y - 9, z + 3, "ambre"); [q.ell((x + g * 13, y - 9, z), (3, 3, 4), "ambre") for g in (-1, 1)]
        for j in range(12, 66):
            w = round(5 * min(1, (66 - j) / 16)); [q.b(x + i, y - j, z - (2 if abs(i) < w - 1 else 1), x + i, y - j, z + (2 if abs(i) < w - 1 else 1), "lamef" if abs(i) < 2 and j < 56 else "lame" if i < 0 else "lame2") for i in range(-w, w + 1)]
        c = max(dz + p // 2 for _, dz, _, p, *_ in maisons); q.v[:, y - 1, :][(k < .93) & (Z > z + c) & (Z < z + c + 5)] = m("pave")      # allée devant les portes
        q.v[:, y - 1, :][(k < .97) & (np.abs(Z - z) < 3) & (np.abs(X - x) > 22)] = m("pave"); q.v[:, y - 1, :][(k < .97) & (np.abs(X - x - (0 if rx < 30 else -14 if x > CX else 10)) < 3) & (np.abs(Z - z) > 8)] = m("pave")      # et au bout des ponts
        for dx, dz, l, p, role, nom in maisons: P_.blanche(q, x + dx, z + dz, l, p, y, 2, fond=2); q.bats[-1].update(role=role, nom=nom)
    volante(CX - 178, G - 6, CZ, 31, 23, [(-15, -6, 21, 13, "priere", "Salle de méditation"), (14, -5, 17, 13, "maitre", "Logis du maître errant")]); volante(CX + 178, G - 2, CZ, 31, 23, [(16, -6, 21, 13, "armes", "Salle des duels"), (-8, -5, 17, 13, "dortoir", "Dortoir des duellistes")])
    volante(CX - 164, G + 20, CZ - 92, 23, 17, [(-10, -3, 17, 11, "maitre", "Ermitage du ciel"), (10, -3, 15, 11, "the", "Pavillon des nuages")]); volante(CX + 164, G - 34, CZ + 96, 27, 17, [(-13, -3, 17, 11, "etude", "Salle des vents"), (13, -3, 15, 11, "reserve", "Réserve des lames")])
    P_.pont(q, (CX - 105, G, CZ), (CX - 149, G - 6, CZ), 5); P_.pont(q, (CX + 105, G, CZ), (CX + 149, G - 2, CZ), 6); P_.pont(q, (CX - 168, G - 6, CZ - 20), (CX - 168, G + 20, CZ - 77), 3); P_.pont(q, (CX + 164, G - 2, CZ + 20), (CX + 164, G - 34, CZ + 81), 3)
    for x, y, r in ((CX + 180, G - 2, 6), (CX - 180, G - 6, 5)):              # cercle de duel à l'est, méditation à l'ouest
        for a in range(0, 360, 5): q.v[round(x + r * math.cos(math.radians(a))), y - 1, round(CZ + 11 + r * math.sin(math.radians(a)))] = m("rune")
        if x > CX: q.v[:, y - 1, :][np.hypot(X - x, Z - CZ - 11) < r - .6] = m("dalle")
        else: o += [(x + a, y, CZ + 11 + b, "meditation_cushion", "north") for a in (-3, 0, 3) for b in (-2, 1)] + [(x, y, CZ + 7, "incense_burner", "south")]
    # ---- épées plantées : l'entrée, puis le pied de chaque versant
    for x, z, t in ((CX - 13, 331 + N, 26), (CX + 13, 331 + N, 26), (CX - 182, 262 + N, 26), (CX + 184, 262 + N, 26), (CX - 11, 5, 20), (CX + 11, 5, 20), (CX - 4, 66 + N, 30)): q.pris[x, z] or P_.epee(q, x, z, q.haut(x, z), t, 2)
    # ---- le secret : derrière le rideau ouest, une seule entaille nette dans le mur
    cz = zf - 16; b0 = SOL - 1; P_.salle_voilee(q, GC, cz, b0); P_.tunnel(q, [(GC - 2, SOL, cz - 7), (222, 31, 62 + N), (212, 27, 60 + N)], zmax=zf, cote="lame2", tapis="rune"); P_.tunnel(q, [(214, 28, 60 + N), (198, 21, 58 + N), (176, 12, 66 + N), (162, 7, 84 + N), (163, 6, 100 + N), (173, 6, 108 + N)], cote="lame2", tapis="rune"); P_.gouffre(q, 186, 112 + N, 5, 15, 11, 24, 6, fin, tapis="rune"); P_.tunnel(q, [(199, 6, 115 + N), (208, 6, 120 + N), (222, 6, 128 + N)], cote="lame2", tapis="rune")
    for z in range(cz + 6, zf + 1): q.b(GC - 3, SOL, z, GC + 3, SOL + 5, z, None) if (zf - z) % 4 > 1 or z == zf else None; q.b(GC - 2, SOL, z, GC + 2, SOL + 5, z, None); q.b(GC - 2, b0, z, GC + 2, b0, z, "dalle"); q.b(GC, b0, z, GC, b0, z, "rune")
    q.b(GC - 3, b0, zf - 4, GC + 3, b0, zf + 1, "roche2")                    # aucun pavé ne dépasse du faux mur
    P_.grotte(q, GC, SOL, zf, GF, [(GC - 3, zf - 2, GC + 3, zf + 3), (SX - 1, SZ - 3, GC + 2, SZ + 1)], fin)
    q.objets += [(GC + 3, SOL, zf + 4, "meditation_cushion", "north"), (GC + 4, SOL, zf + 2, "incense_burner", "south")]      # seul indice : quelqu'un méditait face à ce mur
    q.voile = dict(coeur=(GC, b0, cz), rayon=10, boite=(GC - 3, SOL, zf - 4, GC + 3, SOL + 5, zf - 2), griffes=[])
    for i in range(24):                                                      # les épées des anciens, plantées autour de la pointe
        a = i * math.tau / 24 + .1; abs((a - math.pi * 1.13 + math.pi) % math.tau - math.pi) > .25 and P_.epee(q, round(CX + 38 * math.cos(a)), round(CZ + 27 * math.sin(a)), 6, 6 + 3 * (i % 3), i % 3 == 2)
    for a in range(30, 360, 60): x, z = round(CX + 27 * math.cos(math.radians(a))), round(CZ + 19 * math.sin(math.radians(a))); q.b(x, 6, z, x, 7, z, "raie"); q.b(x, 8, z, x, 8, z, "braise")
    q.secrets = [("Grotte secrète de la cascade", GC, SOL, zf + 4), ("Salle du voile secret", GC, SOL, cz + 4), ("Gouffre secret", 186, 6, 112 + N), ("Arène secrète", CX + 4, 6, CZ + 8)]
    # ---- arbres : un grand sapin par terrasse, quelques-uns accrochés aux replats
    for g, d, z, y, rx, rz in TERRASSES:
        for a, b, t in ((rx - 5, 3 if z > 90 + N else -3, 19), (-rx + 6, 7, 14), (4, rz - 4, 11)):
            x, z_ = CX + g * d + a, z + b
            if dilate_ok(q, x, z_, 4) and q.haut(x, z_) == h[x, z_] and abs(h[x, z_] - y) < 2: P_.sapin(q, x, z_, t, y)
    for x, y, z, t in ((CX - 178, G - 6, CZ - 14, 17), (CX + 178, G - 2, CZ - 14, 17), (CX - 164, G + 20, CZ - 104, 12), (CX + 176, G - 34, CZ + 84, 12)): P_.sapin(q, x, z, t, y)
    libre = (dilate((q.net > 0) * 1, 3) == 0) & (dilate(garde * 1, 4) == 0) & ~(dilate(lac * 1, 2) > 0) & (np.hypot(*np.gradient(h.astype(float))) < 1.2) & ~gorge & ~(mieux < 1) & (dilate(etang * 1, 2) == 0); bo = bruit(NX, NZ, 22, 44)
    for _ in range(4200):
        x, z = int(R.integers(8, NX - 8)), int(R.integers(8, NZ - 8))
        if libre[x, z] and bo[x, z] > .56 and h[x, z] > 2 and q.haut(x, z) == h[x, z] and dilate_ok(q, x, z, 2): P_.sapin(q, x, z, int(R.integers(8, 15)), h[x, z])
    return q

def dilate_ok(q, x, z, r): return not q.pris[x - r:x + r + 1, z - r:z + r + 1].any()
