"""Pièces réutilisables d'une secte. La méthode et les mesures sont expliquées dans art/construire ; une fonction = une fiche.

Repère : x vers l'est, y vers le haut, z vers le sud. Le « y » d'un sol est la hauteur où l'on pose le pied.
"""
import math
import numpy as np
from maquette import bruit, m

def roc(q, x, y, z, a):
    """Roche par taches : une matière dominante, des veines, jamais un damier."""
    n = a[(x * 2 + y) % a.shape[0], (z * 2 + y * 3) % a.shape[1]]; return m("roche3" if n > .78 else "roche2" if n > .52 else "roche")
def courbe(pts, pas=.5):
    """Points d'une courbe de Catmull-Rom qui passe par pts."""
    P = np.array([pts[0], *pts, pts[-1]], float); out = []
    for a, b, c, d in zip(P, P[1:], P[2:], P[3:]):
        for t in np.linspace(0, 1, max(2, int(np.linalg.norm(c - b) / pas)), endpoint=False): out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return out + [P[-1]]

# ---------------------------------------------------------------- cascade
def cascade(q, cx, zf, haut, bas, sg, fin, grotte=False, paliers=((0, 3, 0, 1), (10, 5, 1, 5), (24, 7, -1, 10))):
    """Chute en trois paliers qui s'élargit en descendant. paliers = (dénivelé, demi-largeur, décalage, avancée).
    zf : bord de la falaise. Le rideau n'est fait que d'eau tombante ; chaque palier est un bassin de sources fermé."""
    R = np.random.default_rng(int(cx)); T = []; r = range(cx - 17, cx + 18); top = haut + 1
    for i, (dy, l, ox, av) in enumerate(paliers):
        c = cx + ox * sg; f = {}; prec = None
        for x in r:
            v = zf + av + round(1.3 * math.sin(x * .55 + i * 2.1) + .8 * math.sin(x * 1.3 + i)); prec = v if prec is None else min(max(v, prec - 1), prec + 1); f[x] = prec
        fend = {c - 1 + i, c + i} if l > 3 else {c + 1}; T.append(dict(y=haut - dy, l=l, c=c, f=f, levre=[x for x in r if abs(x - c) <= l and x not in fend], fend=fend))
    for x in r:                                                              # le massif : il avance à chaque palier, creusé sous la lèvre
        for y in range(bas - 6, top + 1):
            z1 = zf - 1
            for i, t in enumerate(T):
                if y > t["y"]: continue
                dx = abs(x - t["c"]); w = 1 - max(0, (dx - t["l"] - 1) / 7); sous = T[i + 1]["y"] if i + 1 < len(T) else bas; creux = 2.2 * math.sin(math.pi * np.clip((y - sous) / max(1, t["y"] - sous), 0, 1)) if y < t["y"] - 1 else 0
                if w > 0: z1 = max(z1, zf + (t["f"][x] - zf) * min(1, w * 1.5) - creux + (0 if dx <= t["l"] + 1 else 3.4 * fin[x, (y * 2 + 40 * i) % fin.shape[1]] - 1))
            for z in range(zf - 8, int(z1) + 1):
                if q.v[x, y, z] in (0, m("eau"), m("sable")): q.v[x, y, z] = roc(q, x, y, z, fin)
            if y > bas and abs(x - cx) < 15: q.v[x, y, int(z1) + 1:zf + 26][q.v[x, y, int(z1) + 1:zf + 26] != m("dalle")] = 0
    for x in r:
        if abs(x - cx) < 13: q.v[x, top + 1:top + 9, zf - 6:zf + 26] = 0
    avant = {x: zf - 7 + int(2.2 * abs(x - T[0]["c"]) ** .5) for x in r}
    for i, t in enumerate(T):
        y = t["y"]; dedans = [x for x in r if abs(x - t["c"]) <= t["l"] + (1 if i else 2)]
        for x in dedans:
            a, b = avant[x] + (1 if i else 0), t["f"][x]
            for z in range(a, b + 1): q.v[x, y - 2, z] = q.v[x, y - 1, z] = roc(q, x, y, z, fin); q.v[x, y, z] = m("eau"); q.v[x, y + 1:y + 4, z][q.v[x, y + 1:y + 4, z] != m("ecume")] = 0
        for x in (dedans[0] - 1, dedans[-1] + 1): q.v[x, y - 1:y + 1, avant[x]:t["f"][x] + 2] = m("roche2"); q.ell((x, y, t["f"][x]), (1.8, 2.2, 2.2), "roche3" if i % 2 else "roche")
        for x in dedans:
            if x not in t["levre"]: q.b(x, y - 1, t["f"][x], x, y + 1, t["f"][x] + 1, "roche2")      # rocher qui fend l'eau, et bord fermé
        sous = T[i + 1]["y"] if i + 1 < len(T) else bas
        for x in t["levre"]: q.b(x, sous + 1, t["f"][x] + 1, x, y, t["f"][x] + 1, "ecume")
        avant = {x: (t["f"][x] if x in t["levre"] or abs(x - t["c"]) <= t["l"] else t["f"][min(max(x, t["c"] - t["l"]), t["c"] + t["l"])]) for x in r}
    t = T[-1]; zb = zf + paliers[-1][3] + 5; X, Z = q.grille(); k = np.hypot((X - t["c"]) / (t["l"] + 6), (Z - zb) / 8) + (fin - .5) * .35       # bassin plus large que la chute, plus profond dessous
    front = np.zeros(k.shape, int); [front.__setitem__((x, slice(None)), t["f"][x]) for x in r]
    for x, z in np.argwhere((k < 1) & (Z > front) & (np.abs(X - cx) < 17)):
        p = 1 + int(4.4 * math.sqrt(max(0, 1 - k[x, z]))); q.v[x, bas + 1:bas + 14, z][q.v[x, bas + 1:bas + 14, z] != m("ecume")] = 0; q.v[x, bas - p:bas + 1, z] = m("eau"); q.v[x, bas - p - 1, z] = m("roche2")
    for x, z in np.argwhere((k >= 1) & (k < 1.3) & (Z > front) & (np.abs(X - cx) < 17)):
        if q.v[x, bas, z] == 0: q.b(x, bas - 3, z, x, bas + int(fin[x, z] * 2), z, "roche")
    for x in t["levre"]:                                                     # l'eau bouillonne au pied
        z = t["f"][x] + 1; q.v[x, bas - 4, z] = m("ame"); q.v[x, bas - 3:bas + 1, z] = m("bouillon")
    for dx, dz, a in ((-t["l"] - 2, 2, 2.3), (t["l"] + 2, 2, 2.7), (t["l"] + 4, 5, 1.7), (-t["l"] - 4, 6, 1.6), (2, 6, 1.5)): q.ell((t["c"] + dx * sg, bas, t["f"][t["c"]] + dz), (a, a * .9, a * 1.2), ("roche", "roche3", "roche2")[int(a * 10) % 3])
    for x in r:                                                              # mousse sur les replats, buissons accrochés
        for z in range(zf - 6, zf + 15):
            for y in range(bas + 1, top + 2):
                if q.v[x, y, z] in (m("roche"), m("roche2"), m("roche3")) and q.v[x, y + 1, z] == 0 and fin[(x * 3) % fin.shape[0], (z * 3 + y) % fin.shape[1]] > .56: q.v[x, y, z] = m("mousse")
    q.pris[cx - 17:cx + 18, zf - 9:zf + 20] = True
    if grotte:                                                               # le creux derrière le dernier rideau
        for x in r:
            for z in range(zf - 1, t["f"][x] + 1):
                for y in range(bas + 1, bas + 10):
                    if (abs(x - t["c"]) / 8.5) ** 2.6 + ((y - bas - 1) / 8.5) ** 2.6 + max(0, (zf + 3 - z) / 5) ** 2.6 + (fin[x, (z + y * 4) % 300] - .5) * .2 < 1: q.v[x, y, z] = 0
            q.v[x, bas - 1:bas + 1, zf - 1:t["f"][x] + 1] = m("roche2") if abs(x - t["c"]) < 10 else q.v[x, bas - 1:bas + 1, zf - 1:t["f"][x] + 1]
    return dict(c=t["c"], f=t["f"], zf=zf)

# ---------------------------------------------------------------- bannières
TISSU = {"N": "etoffe_n", "R": "etoffe", "O": "etoffe_j", "T": "etoffe_o", "B": "etoffe_b"}
TIGRE = ("NNNNNNNNNNN",
         "NOOOOOOOOON",
         "NRTNRRRNTRN",
         "NRTTTNTTTRN",
         "NTTNNNNNTTN",
         "NTTTTNTTTTN",
         "NNTTNNNTTNN",
         "NTTTTNTTTTN",
         "NNNTTTTTNNN",
         "NTOONTNOOTN",
         "NNTTTTTTTNN",
         "NTTBBNBBTTN",
         "NTBBNNNBBTN",
         "NRBNNNNNBRN",
         "NRBNRRRNBRN",
         "NRTBNNNBTRN",
         "NRRTTTTTRRN",
         "NOOOOOOOOON",
         "NRRRRRRRRRN",
         "NNRRRRRRRNN",
         "..NNRRRNN..",
         "....NNN....")
SABRE = ("NNNNN", "NOOON", "NRRRN", "NRTRN", "NTTTN", "NRTRN", "NRRRN", "NRBRN", "NBBRN", "NBBRN", "NRBBN", "NRBBN", "NRRBN", "NRRRN", "NOOON", "NR.RN", "NR.RN", "N...N")
def banniere(q, x, y, z, dessin=TIGRE, axe=0, retourne=False):
    """Étoffe dessinée ligne par ligne ; (x, y, z) = milieu du bord haut. Une case = un bloc de laine."""
    l = len(dessin[0])
    for j, li in enumerate(dessin):
        for i, c in enumerate(li):
            if c != ".": d = (i - l // 2) * (-1 if retourne else 1); q.v[x + d * (axe == 0), y - j, z + d * (axe == 1)] = m(TISSU[c])
def potence(q, x, y, z, l, h, recul):
    """Deux poteaux sur la terrasse, une poutre en porte-à-faux : la bannière pend devant le mur sans le toucher."""
    for g in (-1, 1): X = x + g * (l // 2 + 2); q.b(X, y, z - recul, X, y + h, z - recul, "bois3"); q.b(X, y + h, z - recul - 1, X, y + h, z + 1, "bois3"); q.b(X, y + h - 1, z - recul + 1, X, y + h - 1, z - recul + 1, "bois3"); q.b(X, y + h + 1, z + 1, X, y + h + 1, z + 1, "or"); q.b(X, y + h - 1, z, X, y + h - 1, z, "lampion")
    q.b(x - l // 2 - 3, y + h, z, x + l // 2 + 3, y + h, z, "bois3")
def fanion(q, x, z, y, h=17, dessin=SABRE, sg=1):
    """Mât à bannière verticale : socle, mât, traverse, étoffe étroite."""
    q.b(x - 1, y, z - 1, x + 1, y, z + 1, "dalle2"); q.b(x, y + 1, z, x, y + h, z, "bois3"); q.b(x, y + h + 1, z, x, y + h + 1, z, "or"); q.b(x, y + h - 1, z, x + sg * 6, y + h - 1, z, "bois3"); banniere(q, x + sg * 3, y + h - 2, z, dessin)

# ---------------------------------------------------------------- arbre parasol
def parasol(q, tronc, r0, pads, fin, t="parasol"):
    """Immense acacia : tronc penché qui s'affine, racines, charpentières raides puis couchées, plateaux de feuilles plats et étagés.
    tronc = points de la courbe ; pads = (x, y, z, rayon)."""
    R = np.random.default_rng(5); C = courbe(tronc); n = len(C)
    def bois(c, r): q.ell(c, (r, max(.9, r * .8), r), "ecorce")
    for i, c in enumerate(C): bois(c, r0 * (1 - .48 * i / n) + max(0, 1 - i / 12) * 2.2)
    x0, y0, z0 = tronc[0]
    for i in range(8):                                                       # racines : une longue, des moyennes, des moignons
        a = i * math.tau / 8 + R.uniform(-.25, .25); l = r0 + (11, 5, 7, 4, 9, 5, 7, 4)[i]
        for s in np.arange(r0 * .5, l, .6): a += R.uniform(-.05, .05); x, z = x0 + s * math.cos(a), z0 + s * math.sin(a); k = (s - r0 * .5) / (l - r0 * .5); bois((x, y0 + 3 + 4.5 * (1 - k) ** 2.2 - 3.4 * k, z), 2.3 * (1 - k) + .9)
    for j, (px, py, pz, pr) in enumerate(pads):
        d = C[int(n * (.66 + .32 * (j % 4) / 3))  if j else -1]; A = np.array((px, py - 1.5, pz)); L = A - d; B = courbe([d, d + L * (.22, .5, .22), d + L * (.55, .86, .55), A, A + L * (.16, .01, .16)])
        for i, c in enumerate(B): bois(c, max(1, r0 * .46 * (1 - .72 * i / len(B))))
        for k in range(5):                                                   # branchettes rayonnantes sous le plateau
            a = k * math.tau / 5 + j; E = A + (pr * .7 * math.cos(a), .8, pr * .6 * math.sin(a)); [bois(c, .9) for c in courbe([A + (0, -1.5, 0), (A + E) / 2 + (0, -1, 0), E])]
        for X in range(int(px - pr - 2), int(px + pr + 3)):
            for Z in range(int(pz - pr - 2), int(pz + pr + 3)):
                if not (0 <= X < q.n[0] and 0 <= Z < q.n[2]): continue
                k = math.hypot((X - px) / pr, (Z - pz) / (pr * .84)) + (fin[X, Z] - .5) * .42
                if k > 1 or (k > .72 and R.random() < .16): continue
                e = 1 + int(2.8 * (1 - k * k)); w = q.v[X, py - (k < .8):py + e + 1, Z]; w[w == 0] = m(t)

# ---------------------------------------------------------------- entrée d'apparat
def tigre_assis(q, x, y, z):
    """Gardien de 5 × 9 × 7 sur socle, tourné vers le sud."""
    p = lambda X, Y, Z: np.where((Y % 3 == 0) & (np.abs(X - x) > 0), m("raie"), m("tigre"))
    q.b(x - 3, y, z - 4, x + 3, y, z + 4, "raie"); q.b(x - 2, y + 1, z - 3, x + 2, y + 1, z + 3, "dalle"); y += 2
    q.ell((x, y + 1.5, z - 1.5), (2.6, 2.6, 2.6), p); q.ell((x, y + 3.5, z), (2.3, 3.2, 1.9), p); q.b(x, y + 1, z + 2, x, y + 4, z + 2, "creme")
    for g in (-1, 1): q.b(x + g * 2, y, z + 2, x + g * 2, y + 3, z + 2, "tigre"); q.b(x + g * 2, y, z + 3, x + g * 2, y, z + 3, "blanc"); q.b(x + g * 2, y + 9, z + 1, x + g * 2, y + 9, z + 1, "raie")
    q.b(x - 2, y + 5, z, x + 2, y + 8, z + 3, "tigre"); q.b(x - 1, y + 5, z + 4, x + 1, y + 5, z + 4, "creme"); q.b(x - 1, y + 6, z + 4, x + 1, y + 6, z + 4, "tigre2"); q.b(x, y + 6, z + 4, x, y + 6, z + 4, "raie"); [q.b(x + a, y + 9, b, x + a, y + 9, b, "raie") for a, b in ((0, z + 2), (-1, z), (1, z))]; q.b(x, y + 8, z + 3, x, y + 8, z + 3, "raie")
    for g in (-1, 1): q.b(x + g, y + 7, z + 3, x + g, y + 7, z + 3, "oeil"); q.b(x + g, y + 4, z + 4, x + g, y + 4, z + 4, "blanc"); q.b(x + g * 2, y + 6, z + 3, x + g * 2, y + 6, z + 3, "raie")
def portique(q, x, z, y, haut=9, demi=8, prof=6, t="brique", faite="noir", bord="or"):
    """Avancée couverte devant la grande porte. z = mur de façade ; y = sol intérieur. Son toit passe au-dessus de la jupe du hall."""
    z1 = z + prof
    for i in range(2): q.b(x - demi - 1 - (i == 0), y - 2 + i, z, x + demi + 1 + (i == 0), y - 2 + i, z1 + 1 + (i == 0), "dalle" if i else "raie")
    q.b(x - demi - 2, y, z, x + demi + 2, y + haut - 1, z1 + 3, None)
    q.b(x - 5, y - 1, z1 + 2, x + 5, y - 1, z1 + 2, "dalle"); q.b(x - 5, y - 2, z1 + 2, x + 5, y - 2, z1 + 3, "dalle")
    for g in (-1, 1):
        q.b(x + g * 6, y - 2, z1 + 1, x + g * 6, y, z1 + 3, "raie"); q.ell((x + g * 6, y + 1, z1 + 2), (1, 1.4, 1.4), "dalle2")      # tambours de pierre au pied des marches
        for X in (4, demi):
            q.b(x + g * X - 1, y, z1 - 1, x + g * X + 1, y, z1 + 1, "raie"); q.b(x + g * X, y + 1, z1, x + g * X, y + haut - 1, z1, "rouge2")
            for k, e in ((3, 1), (2, 2)): q.b(x + g * X - e, y + haut - k, z1, x + g * X + e, y + haut - k, z1, "bois2"); q.b(x + g * X, y + haut - k, z1 - e, x + g * X, y + haut - k, z1 + e, "bois2")
        q.b(x + g * demi, y, z + 2, x + g * demi, y + 1, z1 - 2, "bois3"); q.b(x + g * 2, y + haut - 4, z1, x + g * 2, y + haut - 4, z1, "lampion")
    q.b(x - demi, y + haut - 4, z1, x - 5, y + haut - 4, z1, "bois3"); q.b(x + 5, y + haut - 4, z1, x + demi, y + haut - 4, z1, "bois3")
    q.b(x - demi, y + haut - 1, z, x + demi, y + haut - 1, z1, "bois3"); q.b(x - demi - 1, y + haut - 2, z1, x + demi + 1, y + haut - 2, z1, "bois3"); q.b(x - 3, y + haut - 3, z1, x + 3, y + haut - 3, z1, "bois3")
    for j, l in enumerate(("#####", "..#..", "#####", "..#..", "#####")):      # enseigne : 王, la marque au front du tigre, lisible de la place
        q.b(x - 4, y + haut - 2 - j, z1 + 2, x + 4, y + haut - 2 - j, z1 + 2, "etoffe_n"); [q.b(x - 2 + i, y + haut - 2 - j, z1 + 2, x - 2 + i, y + haut - 2 - j, z1 + 2, "dore") for i, c in enumerate(l) if c == "#"]
    d = q.v[:, :, :z].copy(); ht = q.toit(x, z + 1, demi + 4, prof + 4, y + haut, None, t, faite, bord); q.v[:, :, :z] = d
    return ht

# ---------------------------------------------------------------- terrain d'entraînement
def lice(q, x0, z0, x1, z1, y, fin):
    """Cour d'armes : chaque coin sert à un exercice, l'estrade de duel est au centre. Entrées : milieu ouest et nord-est."""
    o = q.__dict__.setdefault("objets", []); cx, cz = (x0 + x1) // 2, (z0 + z1) // 2; X, Z = q.grille()
    k = (X >= x0) & (X <= x1) & (Z >= z0) & (Z <= z1); q.v[x0 - 1:x1 + 2, y:y + 16, z0 - 1:z1 + 2] = 0; q.v[:, y - 1, :][k] = np.where(fin[k] > .62, m("chemin"), m("sable")); q.pris[x0 - 3:x1 + 4, z0 - 3:z1 + 4] = True
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1):
                q.b(x, y - 3, z, x, y - 1, z, "dalle2")
                if x == x0 - 1 and abs(z - cz) < 4 or z == z0 - 1 and x1 - 7 < x < x1: q.v[x, y - 1, z] = m("dalle"); continue
                q.b(x, y, z, x, y, z, "dalle2")
                if (x - x0 + 1) % 6 == 0 and z in (z0 - 1, z1 + 1) or (z - z0 + 1) % 6 == 0 and x in (x0 - 1, x1 + 1): q.b(x, y, z, x, y + 1, z, "raie"); q.b(x, y + 2, z, x, y + 2, z, "lampion") if (x + z) % 2 else None
    q.b(cx - 7, y, cz - 7, cx + 7, y, cz + 7, "raie"); q.b(cx - 6, y, cz - 6, cx + 6, y, cz + 6, "bois2"); q.b(cx - 7, y - 1, cz - 7, cx + 7, y - 1, cz + 7, "dalle2")      # estrade de duel
    for a in range(0, 360, 4): q.v[cx + round(4 * math.cos(math.radians(a))), y, cz + round(4 * math.sin(math.radians(a)))] = m("rouge")
    for g in (-1, 1):
        for h in (-1, 1): q.b(cx + g * 7, y + 1, cz + h * 7, cx + g * 7, y + 4, cz + h * 7, "rouge2"); q.b(cx + g * 7, y + 5, cz + h * 7, cx + g * 7, y + 5, cz + h * 7, "braise"); q.b(cx + g * 7, y + 1, cz + h * 3, cx + g * 7, y + 1, cz + h * 6, "bois3")
        o += [(cx + g * 3, y, z0 + 1, "war_drum", "south"), (cx + g * 6, y, z0 + 1, "sword_rack", "south"), (cx + g * 8, y, z0 + 1, "sword_rack", "south")]
    for fx, fz, hs in ((x1 - 5, z1 - 5, (1, 2, 3, 2, 3)), (x1 - 5, cz - 3, (1, 1, 2, 1, 2))):        # pieux en fleur de prunier
        q.b(fx, y, fz, fx, y + max(hs) - 1, fz, "bois3")
        for i, h in enumerate(hs): a = i * math.tau / 5; X1, Z1 = round(fx + 3 * math.cos(a)), round(fz + 3 * math.sin(a)); q.b(X1, y, Z1, X1, y + h - 1, Z1, "bois3")
    for i in range(3): o += [(x0 + 3 + 4 * i, y, z1 - 2, "mannequin", "north")]
    for i, h in enumerate((4, 3, 2)):                                        # bottes de bambou à trancher, de la plus haute à la déjà coupée
        X1 = x0 + 2 + 3 * i; q.b(X1 - 1, y, z0, X1 + 1, y, z0 + 1, "bois"); q.b(X1, y + 1, z0, X1, y + h, z0, "bambou"); q.b(X1 + 1, y + 1, z0, X1 + 1, y + max(1, h - 1), z0, "bambou")
    for X1, a, h in ((cx - 4, 0, 0), (cx - 1, 1, 0), (cx + 3, 1, 1)): q.b(X1, y, z1 - 2, X1 + a, y + h, z1 - 2 + a, "roche3"); q.b(X1, y + h + 1, z1 - 2, X1, y + h + 1, z1 - 2, "raie")      # pierres à soulever

# ---------------------------------------------------------------- souterrain
def tunnel(q, pts, r=3.2, h=7, zmax=10 ** 6):
    """Couloir voûté de 5 à 7 de large, côtes de crocs et lanternes tous les 11 blocs."""
    C = courbe(pts, .6)
    for x, y, z in C:
        for a in range(-4, 5):
            for b in range(-4, 5):
                d = math.hypot(a, b); X, Z, Y = round(x + a), round(z + b), round(y)
                if d < r and Z <= zmax: q.v[X, Y:Y + h - int(d > 1.6) - 2 * int(d > 2.5), Z] = 0; q.v[X, Y - 1, Z] = m("dalle" if d > 1.2 else "langue")
    for i in range(10, len(C) - 8, 18):
        x, y, z = C[i]; ux, uz = C[i + 1][0] - C[i - 1][0], C[i + 1][2] - C[i - 1][2]; n = math.hypot(ux, uz) or 1; ux /= n; uz /= n; y = round(y)
        for g in (-1, 1): [q.ell((x - uz * g * (3.7 - j * j * .035), y + j, z + ux * g * (3.7 - j * j * .035)), (.9, .6, .9), "blanc") for j in range(6)]
        x, y, z = (round(c) for c in C[i + 5]); t = next((t for t in range(y, y + 12) if q.v[x, t, z]), None)
        if t and t - y > 4: q.v[x, t - 1, z] = m("lampion")
def salle_voilee(q, c, z, bas, rayon=8):
    """Salle ronde du cœur de formation : (c, z) = le cœur, au ras du sol. Quatre stèles, un anneau gravé."""
    o = q.__dict__.setdefault("objets", []); X, Z = q.grille(); k = np.hypot(X - c, Z - z); y = bas + 1
    for j in range(10): q.v[:, y + j, :][k < rayon * math.sqrt(max(0, 1 - (j / 10.5) ** 2.4))] = 0
    q.v[:, bas, :][k < rayon + 1] = m("dalle2"); q.v[:, bas, :][(k > 4.6) & (k < 5.6)] = m("raie"); q.v[:, bas, :][k < 2.3] = m("raie")
    for a in range(45, 360, 90): x1, z1 = round(c + 6 * math.cos(math.radians(a))), round(z + 6 * math.sin(math.radians(a))); q.b(x1, y, z1, x1, y + 3, z1, "raie"); q.b(x1, y + 4, z1, x1, y + 4, z1, "braise")
    o += [(c + 6, y, z, "formation_table", "west"), (c - 6, y, z, "qi_geode", "east")]
def gouffre(q, cx, cz, bas, rx, rz, ax, az, f):
    """Caverne à lac noir, franchie par un pont de pierre ; ax, az = direction du pont. Une margelle fait tout le tour."""
    X, Z = q.grille(); k0 = np.hypot((X - cx) / rx, (Z - cz) / rz) + (f - .5) * .16; y = bas + 1; n = math.hypot(ax, az); ax /= n; az /= n
    for j in range(13): q.v[:, y + j, :][k0 < math.sqrt(max(0, 1 - (j / 13.5) ** 2.2))] = 0
    q.v[:, bas, :][k0 < 1.08] = m("roche2"); q.v[:, bas - 1, :][k0 < .8] = m("eau"); q.v[:, bas - 2, :][k0 < .8] = m("eau"); q.v[:, bas, :][k0 < .8] = 0; q.v[:, bas - 3, :][k0 < .9] = m("roche2")
    u, v = (X - cx) * ax + (Z - cz) * az, -(X - cx) * az + (Z - cz) * ax; p = (np.abs(v) < 2.6) & (k0 < 1.05); q.v[:, bas, :][p] = m("dalle"); q.v[:, bas, :][p & (np.abs(v) < .8)] = m("langue"); q.v[:, y, :][(np.abs(v) >= 2.6) & (np.abs(v) < 3.6) & (k0 < .8)] = m("dalle2"); q.v[:, bas, :][(np.abs(v) >= 2.6) & (np.abs(v) < 3.6) & (k0 < .8)] = m("dalle2")
    R = np.random.default_rng(3)
    for _ in range(34):
        x, z = int(cx + R.uniform(-rx, rx)), int(cz + R.uniform(-rz, rz))
        if k0[x, z] < .9 and q.v[x, y + 3, z] == 0:
            t = next((t for t in range(y + 3, y + 16) if q.v[x, t, z]), None); l = int(R.integers(2, 6))
            if t and t - l > y + 5: [q.ell((x, t - j, z), (1.5 * (1 - j / l) + .3, .6, 1.5 * (1 - j / l) + .3), "blanc") for j in range(l)]
    for s in (-.55, 0, .55):
        for g in (-3.1, 3.1): x, z = round(cx + ax * rx * s - az * g), round(cz + az * rx * s + ax * g); q.b(x, y, z, x, y + 1, z, "raie"); q.b(x, y + 2, z, x, y + 2, z, "braise")
