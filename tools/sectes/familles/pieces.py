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
        for y in range(max(0, bas - 6), top + 1):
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
        p = min(bas - 1, 1 + int(4.4 * math.sqrt(max(0, 1 - k[x, z])))); ht = bas + min(14, t["y"] - 1 - bas); q.v[x, bas + 1:ht, z][q.v[x, bas + 1:ht, z] != m("ecume")] = 0; q.v[x, bas - p:bas + 1, z] = m("eau"); q.v[x, bas - p - 1, z] = m("roche2")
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

def grotte(q, cx, y0, zf, front, passages, f):
    """Habille le creux derrière une chute en vraie grotte : même roche partout, bosses, niches, stalactites, flaque. passages = (x0, z0, x1, z1) à garder libres."""
    R = np.random.default_rng(17); ROC = [m(t) for t in ("roche", "roche2", "roche3", "faille", "mousse", "dalle2")]; X0, X1, Z0, Z1 = cx - 14, cx + 15, zf - 7, zf + 16
    libre = lambda x, y, z: y < y0 + 5 and any(a <= x <= c and b <= z <= d for a, b, c, d in passages); dedans = lambda x, y, z: abs(x - cx) < 13 and zf - 1 <= z < front.get(x, -1) and y0 <= y < y0 + 11
    for g, h in ((-1, 1), (1, 2)): q.ell((cx + g * 6.5, y0 + h, zf - 1), (1.6, 1.8, 2.4), None); q.b(cx + g * 6.5 - 2, y0 - 1, zf - 3, cx + g * 6.5 + 2, y0 - 1, zf, "roche2")      # fausses niches, de la même taille que le vrai creux
    air = [(x, y, z) for x in range(X0, X1) for y in range(y0, y0 + 11) for z in range(zf - 1, Z1) if dedans(x, y, z) and q.v[x, y, z] == 0]; mur = [p for p in air if any(q.v[p[0] + a, p[1] + b, p[2] + c] in ROC for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, -1)))]
    for i in R.permutation(len(mur))[:46]:                                   # bosses collées aux parois et à la voûte
        x, y, z = mur[i]; r = R.uniform(1, 2.1)
        for a in range(-2, 3):
            for b in range(-2, 3):
                for c in range(-2, 3):
                    p = (x + a, y + b, z + c)
                    if a * a + b * b * 1.4 + c * c <= r * r and dedans(*p) and not libre(*p) and q.v[p] == 0 and p[2] < front[p[0]] - 1: q.v[p] = m("roche")
    for x in range(X0, X1):                                                  # une seule roche, en taches, sur toutes les faces
        for y in range(y0 - 1, y0 + 13):
            for z in range(Z0, Z1):
                if q.v[x, y, z] in ROC and z <= front.get(x, zf) and abs(x - cx) < 14:
                    n = .6 * f[(x * 2 + y * 3) % f.shape[0], (z * 2 + y * 5) % f.shape[1]] + .4 * f[(x + z * 2) % f.shape[0], (y * 3 + x) % f.shape[1]]; q.v[x, y, z] = m("faille" if n > .66 else "roche2" if n > .46 else "roche" if n > .33 else "mousse" if y == y0 - 1 or q.v[x, y + 1, z] == 0 else "roche3")
    for a, b in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (1, 2)):             # une flaque, au fond à droite
        p = (cx + 7 + a, y0 - 1, zf + 4 + b)
        if q.v[p[0], y0, p[2]] == 0 and all(q.v[p[0] + i, y0 - 1, p[2] + j] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))) and q.v[p[0], y0 - 2, p[2]]: q.v[p] = m("eau")
    q.grotte = [(x, y, z) for x, y, z in air if q.v[x, y, z] == 0 and not libre(x, y, z) and z < front[x] - 1]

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
def portique(q, x, z, y, haut=9, demi=8, prof=6, t="brique", faite="noir", bord="or", col="rouge2", signe=("#####", "..#..", "#####", "..#..", "#####")):
    """Avancée couverte devant la grande porte. z = mur de façade ; y = sol intérieur. Son toit passe au-dessus de la jupe du hall."""
    z1 = z + prof
    for i in range(2): q.b(x - demi - 1 - (i == 0), y - 2 + i, z, x + demi + 1 + (i == 0), y - 2 + i, z1 + 1 + (i == 0), "dalle" if i else "raie")
    q.b(x - demi - 2, y, z, x + demi + 2, y + haut - 1, z1 + 3, None)
    q.b(x - 5, y - 1, z1 + 2, x + 5, y - 1, z1 + 2, "dalle"); q.b(x - 5, y - 2, z1 + 2, x + 5, y - 2, z1 + 3, "dalle")
    for g in (-1, 1):
        q.b(x + g * 6, y - 2, z1 + 1, x + g * 6, y, z1 + 3, "raie"); q.ell((x + g * 6, y + 1, z1 + 2), (1, 1.4, 1.4), "dalle2")      # tambours de pierre au pied des marches
        for X in (4, demi):
            q.b(x + g * X - 1, y, z1 - 1, x + g * X + 1, y, z1 + 1, "raie"); q.b(x + g * X, y + 1, z1, x + g * X, y + haut - 1, z1, col)
            for k, e in ((3, 1), (2, 2)): q.b(x + g * X - e, y + haut - k, z1, x + g * X + e, y + haut - k, z1, "bois2"); q.b(x + g * X, y + haut - k, z1 - e, x + g * X, y + haut - k, z1 + e, "bois2")
        q.b(x + g * demi, y, z + 2, x + g * demi, y + 1, z1 - 2, "bois3"); q.b(x + g * 2, y + haut - 4, z1, x + g * 2, y + haut - 4, z1, "lampion")
    q.b(x - demi, y + haut - 4, z1, x - 5, y + haut - 4, z1, "bois3"); q.b(x + 5, y + haut - 4, z1, x + demi, y + haut - 4, z1, "bois3")
    q.b(x - demi, y + haut - 1, z, x + demi, y + haut - 1, z1, "bois3"); q.b(x - demi - 1, y + haut - 2, z1, x + demi + 1, y + haut - 2, z1, "bois3"); q.b(x - 3, y + haut - 3, z1, x + 3, y + haut - 3, z1, "bois3")
    for j, l in enumerate(signe):      # enseigne : un seul caractère, 王 par défaut, lisible de la place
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
def tunnel(q, pts, r=3.2, h=7, zmax=10 ** 6, cote="blanc", tapis="langue"):
    """Couloir voûté de 5 à 7 de large, côtes de crocs et lanternes tous les 11 blocs."""
    C = courbe(pts, .6)
    for x, y, z in C:
        for a in range(-4, 5):
            for b in range(-4, 5):
                d = math.hypot(a, b); X, Z, Y = round(x + a), round(z + b), round(y)
                if d < r and Z <= zmax: q.v[X, Y:Y + h - int(d > 1.6) - 2 * int(d > 2.5), Z] = 0; q.v[X, Y - 1, Z] = m("dalle" if d > 1.2 else tapis)
    for i in range(10, len(C) - 8, 18):
        x, y, z = C[i]; ux, uz = C[i + 1][0] - C[i - 1][0], C[i + 1][2] - C[i - 1][2]; n = math.hypot(ux, uz) or 1; ux /= n; uz /= n; y = round(y)
        for g in (-1, 1): [q.ell((x - uz * g * (3.7 - j * j * .035), y + j, z + ux * g * (3.7 - j * j * .035)), (.9, .6, .9), cote) for j in range(6)]
        x, y, z = (round(c) for c in C[i + 5]); t = next((t for t in range(y, y + 12) if q.v[x, t, z]), None)
        if t and t - y > 4: q.v[x, t - 1, z] = m("lampion")
def salle_voilee(q, c, z, bas, rayon=8):
    """Salle ronde du cœur de formation : (c, z) = le cœur, au ras du sol. Quatre stèles, un anneau gravé."""
    o = q.__dict__.setdefault("objets", []); X, Z = q.grille(); k = np.hypot(X - c, Z - z); y = bas + 1
    for j in range(10): q.v[:, y + j, :][k < rayon * math.sqrt(max(0, 1 - (j / 10.5) ** 2.4))] = 0
    q.v[:, bas, :][k < rayon + 1] = m("dalle2"); q.v[:, bas, :][(k > 4.6) & (k < 5.6)] = m("raie"); q.v[:, bas, :][k < 2.3] = m("raie")
    for a in range(45, 360, 90): x1, z1 = round(c + 6 * math.cos(math.radians(a))), round(z + 6 * math.sin(math.radians(a))); q.b(x1, y, z1, x1, y + 3, z1, "raie"); q.b(x1, y + 4, z1, x1, y + 4, z1, "braise")
    o += [(c + 6, y, z, "formation_table", "west"), (c - 6, y, z, "qi_geode", "east")]
def gouffre(q, cx, cz, bas, rx, rz, ax, az, f, tapis="langue"):
    """Caverne à lac noir, franchie par un pont de pierre ; ax, az = direction du pont. Une margelle fait tout le tour."""
    X, Z = q.grille(); k0 = np.hypot((X - cx) / rx, (Z - cz) / rz) + (f - .5) * .16; y = bas + 1; n = math.hypot(ax, az); ax /= n; az /= n
    for j in range(13): q.v[:, y + j, :][k0 < math.sqrt(max(0, 1 - (j / 13.5) ** 2.2))] = 0
    q.v[:, bas, :][k0 < 1.08] = m("roche2"); q.v[:, bas - 1, :][k0 < .8] = m("eau"); q.v[:, bas - 2, :][k0 < .8] = m("eau"); q.v[:, bas, :][k0 < .8] = 0; q.v[:, bas - 3, :][k0 < .9] = m("roche2")
    u, v = (X - cx) * ax + (Z - cz) * az, -(X - cx) * az + (Z - cz) * ax; p = (np.abs(v) < 2.6) & (k0 < 1.05); q.v[:, bas, :][p] = m("dalle"); q.v[:, bas, :][p & (np.abs(v) < .8)] = m(tapis); q.v[:, y, :][(np.abs(v) >= 2.6) & (np.abs(v) < 3.6) & (k0 < .8)] = m("dalle2"); q.v[:, bas, :][(np.abs(v) >= 2.6) & (np.abs(v) < 3.6) & (k0 < .8)] = m("dalle2")
    R = np.random.default_rng(3)
    for _ in range(34):
        x, z = int(cx + R.uniform(-rx, rx)), int(cz + R.uniform(-rz, rz))
        if k0[x, z] < .9 and q.v[x, y + 3, z] == 0:
            t = next((t for t in range(y + 3, y + 16) if q.v[x, t, z]), None); l = int(R.integers(2, 6))
            if t and t - l > y + 5: [q.ell((x, t - j, z), (1.5 * (1 - j / l) + .3, .6, 1.5 * (1 - j / l) + .3), "blanc") for j in range(l)]
    for s in (-.55, 0, .55):
        for g in (-3.1, 3.1): x, z = round(cx + ax * rx * s - az * g), round(cz + az * rx * s + ax * g); q.b(x, y, z, x, y + 1, z, "raie"); q.b(x, y + 2, z, x, y + 2, z, "braise")

# ---------------------------------------------------------------- pièces des Namgung
def epee(q, x, z, y, h, w=2):
    """Épée plantée pointe en bas : éclats de roche, lame, garde d'or, manche bleu, pommeau. h = hauteur de la lame visible."""
    w = int(w); g = 1 + 2 * w; q.ell((x, y - 1, z), (w + 2.2, 1.6 + w * .6, w + 2.2), "faille") if w else None
    for i in range(-w, w + 1): q.b(x + i, y - 1, z - (w > 0) * (i == 0), x + i, y + h - 1, z + (w > 0) * (i == 0), "lamef" if i == 0 and w else "lame" if i <= 0 else "lame2")
    q.b(x - g, y + h, z - (w > 1), x + g, y + h + (w > 1), z + (w > 1), "ambre"); q.b(x - w // 2, y + h + 1 + (w > 1), z - w // 2, x + w // 2, y + h + 3 + 3 * w, z + w // 2, "azurc"); q.ell((x, y + h + 4 + 3.5 * w, z), (.6 + w * .9, .6 + w * .9, .6 + w * .5), "ambre"); q.pris[x - g:x + g + 1, z - 2:z + 3] = True
def sapin(q, x, z, h, y):
    """Sapin en cône : jupes qui rétrécissent, une marche sur deux plus large."""
    r = max(2, round(h * .3)); q.b(x, y, z, x, y + h - 2, z, "bois3"); R = q.R
    for j in range(2, h + 1):
        k = (r + .4) * (1 - (j - 2) / (h - 1)) * (1 if j % 3 else .72) + .35
        for a in range(-r - 1, r + 2):
            for b in range(-r - 1, r + 2):
                X, Z = x + a, z + b
                if a * a + b * b <= k * k and 0 <= X < q.n[0] and 0 <= Z < q.n[2] and y + j < q.n[1] and q.v[X, y + j, Z] == 0 and R.random() < .95: q.v[X, y + j, Z] = m("pin" if (a + b + j) % 5 else "pin2")
    q.pris[x - 2:x + 3, z - 2:z + 3] = True
def pont(q, A, B, fleche, demi=2):
    """Pont suspendu le long de x ou de z : tablier qui pend, mains courantes, deux mâts et une corde à chaque bout."""
    (x0, y0, z0), (x1, y1, z1) = A, B; ox = abs(x1 - x0) > abs(z1 - z0); n = abs(x1 - x0) if ox else abs(z1 - z0); prec = y0
    for i in range(n + 1):
        t = i / n; y = round(y0 + (y1 - y0) * t - 4 * fleche * t * (1 - t)); y = min(max(y, prec - 1), prec + 1); prec = y; x, z = (x0 + (i if x1 > x0 else -i), z0) if ox else (x0, z0 + (i if z1 > z0 else -i)); E = lambda k, a, b, c: q.b(x + k * (not ox), a, z + k * ox, x + k * (not ox), b, z + k * ox, c)
        for k in range(-demi, demi + 1): E(k, y, y + 5, None); E(k, y - 1, y - 1, "bois2")
        for g in (-demi - 1, demi + 1):
            E(g, y, y + 4, None); E(g, y - 1, y - 1, "bois3"); E(g, y, y, "treillis")
            if i in (0, n): E(g, y, y + 4, "bois3"); E(g, y + 5, y + 5, "lampion")
            elif i < 5 or n - i < 5: E(g, y + 1, y + max(1, 5 - min(i, n - i)), "treillis")
            elif i % 9 == 0: E(g, y + 1, y + 1, "lampion")
    assert prec == y1, ("pont trop raide", A, B, prec)
def blanche(q, x, z, l, p, y, n=2, hm=5, feux=.4, fond=26, face="s"):
    """Maison blanche du Huizhou : un vrai toit qui dépasse, un pignon « tête de cheval » à chaque bout, une galerie de bois autour de la porte."""
    if face == "n":                                                          # on bâtit dans le miroir, puis on retourne les tuiles
        v, pr, nz = q.v, q.pris, q.n[2]; q.v, q.pris = v[:, :, ::-1], pr[:, ::-1]; blanche(q, x, nz - 1 - z, l, p, y, n, hm, feux, fond); q.v, q.pris = v, pr; q.bats[-1].update(z=z, face="n")
        w = v[x - l // 2 - 2:x + l // 2 + 3, y:y + hm * n + 20, z - p // 2 - 5:z + p // 2 + 6]; a = w.copy()
        for h in "bt": w[a == m("pn" + h)] = m("ps" + h); w[a == m("ps" + h)] = m("pn" + h)
        return
    a, c = l // 2, p // 2; q.pris[x - a - 2:x + a + 3, z - c - 2:z + c + 4] = True; q.v[x - a - 2:x + a + 3, y:y + hm * n + 16, z - c - 3:z + c + 4] = 0
    for d in range(y - 1, max(0, y - 1 - fond), -1): w = q.v[x - a - 1:x + a + 2, d, z - c - 1:z + c + 2]; w[(w == 0) | (d == y - 1)] = m("dalle2")
    B = dict(x=x, z=z, l=l, p=p, face="s", mur="blanc", etages=[], n=n, hui=True); q.bats.append(B); t = y + hm * n + 1; k = max(3, min(a - 5, 6)); R = q.R
    q.b(x - a, y, z - c, x + a, t, z + c, "blanc"); [q.b(x - a, y, z + j, x + a, y, z + j, "dalle2") for j in (-c, c)]; [q.b(x + i, y, z - c, x + i, y, z + c, "dalle2") for i in (-a, a)]
    [q.b(x - a + 1, t - 1, z + j, x + a - 1, t - 1, z + j, "bois2") for j in (-c, c)]      # sablière de bois sous le toit
    for e in range(n):
        f = y + e * hm; B["etages"].append((a, c, f, hm)); q.b(x - a + 1, f + hm - 1, z - c + 1, x + a - 1, f + hm - 1, z + c - 1, "bois3")
        g0 = (k + 1 + a) / 2; cotes = [g * v for g in (-1, 1) for v in ((min(round(g0), a - 3),) if a - k < 9 else (round(g0 - 2), round(g0 + 2)))]
        for j, ici in ((c, cotes),):                       # façade : fenêtres en paires, à la même place aux deux étages, sous une visière de tuiles
            for i in ici:
                q.b(x + i, f + 2, z + j, x + i + 1, f + 3, z + j, "feu" if R.random() < feux else "fenetre"); q.b(x + i - 1, f + 2, z + j, x + i - 1, f + 3, z + j, "bois2"); q.b(x + i + 2, f + 2, z + j, x + i + 2, f + 3, z + j, "bois2")
                if f + 4 < t - 1: o = 1 if j > 0 else -1; q.b(x + i - 1, f + 4, z + j + o, x + i + 2, f + 4, z + j + o, "pnb" if j > 0 else "psb")
    for i in range(-a, a + 1):                                               # toit à deux pans, deux blocs d'avancée devant et derrière
        for j in range(-c - 2, c + 3):
            r = c + 2 - abs(j); abs(j) <= c and q.b(x + i, t, z + j, x + i, t + r // 2 - 1, z + j, "blanc"); q.v[x + i, t + r // 2, z + j] = m("arete" if j == 0 else ("pn" if j > 0 else "ps") + "bt"[r % 2])
        q.v[x + i, t + (c + 2) // 2 + 1, z] = m("faitex")
    for g in (-1, 1):                                                        # pignons : trois marches qui suivent la pente, et débordent un peu des façades
        w1, w2 = max(1, round(c * .3)), round(c * .72)
        for j in range(-c - 2, c + 3):
            d = abs(j); h = t + (c + 2 - (0 if d <= w1 else w1 + 1 if d <= w2 else w2 + 1)) // 2 + 2; q.b(x + g * a, t if d <= c else t - 2 + d - c, z + j, x + g * a, h, z + j, "blanc"); q.b(x + g * a, h + 1, z + j, x + g * a, t + c + 8, z + j, None); q.v[x + g * a, h + 1, z + j] = m("faitez")
        for d in (w1, w2): h = t + (c + 2 - (0 if d == w1 else w1 + 1)) // 2 + 3; [q.v.__setitem__((x + g * a, h, z + j), m("faitez")) for j in (-d - 1, d + 1)]
    # côtés et arrière : ossature sortie d'un bloc, auvent de tuiles entre les étages, une fenêtre par travée
    def pan(P, w, tuile, pignon):
        nb = max(3, round((2 * w + 1) / 5) // 2 * 2 + 1); pot = [round(-w + 2 * w * i / nb) for i in range(nb + 1)]; pot = [-p for p in pot[::-1][:len(pot) // 2]] + pot[len(pot) // 2:]
        for i in range(-w, w + 1): P(i, y, y, 1, "dalle2"); [P(i, y + hm * (e + 1) - 1, y + hm * (e + 1) - 1, 1, "bois2") for e in range(n)]; n > 1 and i not in pot and P(i, y + hm, y + hm, 1, tuile)
        for i in pot: P(i, y + 1, t - 1, 1, "bois3")
        for u, v in zip(pot, pot[1:]):
            ec = v - u - 1; l = max(1, ec - 2); i0 = u + 1 + (ec - l) // 2; i1 = i0 + l - 1
            for e in range(n):
                f = y + e * hm; b = f + 1 + (e > 0); T = "feu" if R.random() < feux else "fenetre"; [P(i, b + (e == 0), f + 3, 0, T) for i in range(i0, i1 + 1)]; [P(i, b + (e == 0), f + 3, 0, "bois2") for i in (i0 - 1, i1 + 1)]
            if u + v: [P(i, y + 1, y + 1, 1, "feuille") for i in range(u + 1, v) if (i * 7 + z) % 4]      # haie au pied des travées de côté
        if pignon:                                                           # le haut du pignon : deux poteaux, un linteau, une claire-voie
            k2 = pot[len(pot) // 2]; [P(i, t, t + 4, 1, "bois3") for i in (-k2, k2)]; [(P(i, t, t, 1, "bois2"), P(i, t + 4, t + 4, 1, "bois2")) for i in range(-k2 + 1, k2)]; [P(i, t + 1, t + 3, 0, "fenetre") for i in range(-k2 + 1, k2)]
    for g in (-1, 1): pan(lambda i, a0, a1, o, T: q.b(x + g * (a + o), a0, z + i, x + g * (a + o), a1, z + i, T), c, "pwb" if g > 0 else "peb", True)
    pan(lambda i, a0, a1, o, T: q.b(x + i, a0, z - c - o, x + i, a1, z - c - o, T), a, "psb", False)
    # porte encadrée de bois, et galerie
    q.b(x - 2, y, z + c, x + 2, y + 4, z + c, "bois3"); q.b(x - 1, y, z + c, x + 1, y + 3, z + c, "porte"); q.b(x - k, y - 1, z + c + 1, x + k, y - 1, z + c + 3, "pave")
    for g in (-1, 1): q.b(x + g * k, y, z + c + 2, x + g * k, t - 1, z + c + 2, "bois3"); q.b(x + g * 3, y, z + c + 2, x + g * 3, y + hm - 2, z + c + 2, "bois3") if k > 4 else None
    if n > 1:
        f = y + hm; q.b(x - k, f - 1, z + c + 1, x + k, f - 1, z + c + 2, "bois2"); q.b(x - k + 1, f, z + c + 2, x + k - 1, f, z + c + 2, "treillis"); [q.b(x + g * k, f, z + c + 1, x + g * k, f, z + c + 1, "treillis") for g in (-1, 1)]
        for i in range(-k, k + 1): q.b(x + i, f, z + c, x + i, t - 2, z + c, "bois3") if (i + k) % 3 == 0 else (q.b(x + i, f, z + c, x + i, f, z + c, "bois2"), q.b(x + i, f + 1, z + c, x + i, f + 3, z + c, "feu" if abs(i) % 4 == 1 else "fenetre"))
        [q.b(x + g * (k - 1), f - 2, z + c + 2, x + g * (k - 1), f - 2, z + c + 2, "lampion") for g in (-1, 1)]
    else: q.b(x - k, t - 1, z + c + 2, x + k, t - 1, z + c + 2, "bois3"); [q.b(x + g * (k - 1), t - 2, z + c + 2, x + g * (k - 1), t - 2, z + c + 2, "lampion") for g in (-1, 1)]
