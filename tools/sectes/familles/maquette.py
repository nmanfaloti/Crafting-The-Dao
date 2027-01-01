"""Maquette à l'échelle (1 case = 1 bloc) : volume, bâtiments, vues en perspective, plan, coupe et planche."""
import base64, math, os, struct, subprocess, zlib
from multiprocessing import Pool
from pathlib import Path
import numpy as np

FIN = float(os.environ.get("FINESSE", 1))      # 0.5 = brouillon rapide
COUL = {n: (i + 1, c) for i, (n, c) in enumerate({
    "herbe": "#7f9c55", "herbe2": "#9dab62", "mousse": "#5f7f43", "terre": "#8d6c48", "roche": "#8b8c84", "roche2": "#73766f", "roche3": "#a09f94", "sable": "#dcc491", "chemin": "#cdbd9f", "dalle": "#b9b4a7", "dalle2": "#9b978c",
    "eau": "#5fa9b0", "ecume": "#e9f7f5", "bain": "#7fd6d2", "traver": "#efe6d2", "bois": "#5a3625", "bois2": "#87573a", "bois3": "#3b241a", "rouge": "#a23226", "rouge2": "#7d241c", "blanc": "#eadfc9", "or": "#e0aa3e", "papier": "#f0ca5a", "treillis": "#c98f4e",
    "ardoise": "#4b545e", "ardoiseb": "#3c444d", "noir": "#26262b", "brique": "#c4622d", "briqueb": "#a54d22", "jade": "#3f7f72", "jadeb": "#326a5f", "ambre": "#dca033", "ambreb": "#bd8425", "pourpre": "#9e2f27", "pourpreb": "#82241e",
    "feu": "#ffd582", "lampion": "#ff7a3a", "esprit": "#7ff5e2", "foudre": "#dfeaff", "oeil": "#ffc23a", "braise": "#ff6a1e", "etoffe": "#9c2420", "etoffe_n": "#1d1c21", "etoffe_j": "#e8b93a", "etoffe_o": "#e07a1f", "etoffe_b": "#ece8df", "parasol": "#6f8f3a", "ecorce": "#6b6258", "bouillon": "#bfe6ea", "ame": "#4a3a30", "mousse2": "#67834a", "dore": "#f2c230", "porte": "#22130e", "bambou": "#6d9c48", "feuille": "#547f42", "feuille2": "#6d9a4c", "erable": "#d4562a", "erable2": "#ec9a38", "erable3": "#b53a26", "prunier": "#efafc3", "prunier2": "#f7ced9", "pin": "#37614a", "pin2": "#4a7757",
    "acier": "#cfd7dd", "acier2": "#9aa6b0", "cuivre": "#c97a48", "bronze": "#86713a", "pierre": "#c9b595", "pierre2": "#b29d7e", "tigre": "#b88a58", "tigre2": "#a27546", "raie": "#3a2e27", "creme": "#dccdae", "langue": "#8a3a30",
    "ocre": "#c06a3c", "ocre2": "#d69460", "ocre3": "#9f4d2d", "danxia": "#b0523a", "danxia2": "#c97350", "danxia3": "#90402e", "danxia4": "#dca07a", "banniere": "#bf2318", "culture": "#b6b458", "azur": "#34598f", "azurb": "#2b4b7b", "azurc": "#2f5fa8", "acier3": "#b4c0c9", "lame": "#c8d2de", "lame2": "#9fb0c2", "lamef": "#5f6f86", "tranchant": "#eef3f7", "tuile": "#2d4f8a", "tuileb": "#284676", "rune": "#3f8fd0", "pave": "#e2ddd0", "faille": "#565e68", "dorure": "#a8781f", "muret": "#e9e2d4", "fenetre": "#c9a878", "faitex": "#2b2d33", "faitez": "#2b2d33", "pnb": "#454b54", "pnt": "#4b515b", "arete": "#2b2d33", "bn": "#3a3f47", "bs": "#3a3f47", "be": "#3a3f47", "bw": "#3a3f47", "peb": "#454b54", "pwb": "#454b54", "psb": "#454b54", "pst": "#4b515b"}.items())}
PAL = np.zeros((len(COUL) + 1, 3)); [PAL.__setitem__(i, [(int(c[k:k + 2], 16) / 255) for k in (1, 3, 5)]) for i, c in COUL.values()]
LUEUR = ("feu", "lampion", "esprit", "foudre", "oeil"); m = lambda n: COUL[n][0]

def bruit(nx, nz, pas, graine):
    g = np.random.default_rng(graine).random((int(nx / pas) + 3, int(nz / pas) + 3)); x, z = np.meshgrid(np.arange(nx) / pas, np.arange(nz) / pas, indexing="ij")
    i, j = x.astype(int), z.astype(int); u, v = x - i, z - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (g[i, j] * (1 - u) + g[i + 1, j] * u) * (1 - v) + (g[i, j + 1] * (1 - u) + g[i + 1, j + 1] * u) * v

class Maquette:
    def __init__(s, nx, ny, nz, graine=1):
        s.v = np.zeros((nx, ny, nz), np.uint8); s.n = (nx, ny, nz); s.R = np.random.default_rng(graine); s.pris = np.zeros((nx, nz), bool); s.bats = []
    def grille(s): return np.meshgrid(np.arange(s.n[0]), np.arange(s.n[2]), indexing="ij")
    def sol(s, h, dessus, strates, pente=2.2):
        """Relief h[x, z] ; la roche est en strates ; l'herbe ne pousse que sur le plat."""
        y = np.arange(s.n[1])[None, :, None]; H = np.round(h).astype(int)[:, None, :]; o = (bruit(s.n[0], s.n[2], 37, 5) * 7)[:, None, :]; gx, gz = np.gradient(h); plat = (np.hypot(gx, gz) < pente)[:, None, :]
        c = np.array([m(t) for t in strates], np.uint8)[((y + o) / 3.5).astype(int) % len(strates)]; c = np.where((y == H - 1) & plat, m(dessus), np.where((y > H - 4) & plat, m("terre"), c)); s.v = np.where(y < H, c, 0).astype(np.uint8)
    def b(s, x0, y0, z0, x1, y1, z1, t):
        f = lambda a, b, n: slice(max(0, int(round(min(a, b)))), max(0, min(n, int(round(max(a, b))) + 1)))
        s.v[f(x0, x1, s.n[0]), f(y0, y1, s.n[1]), f(z0, z1, s.n[2])] = m(t) if t else 0
    def ell(s, c, r, t, e=2, garde=None):
        """Ellipsoïde (e > 2 : plus carré). garde(dx, dy, dz) restreint ; t peut être une fonction(x, y, z) rendant des indices."""
        lo = [max(0, int(c[i] - r[i] - 1)) for i in range(3)]; hi = [min(s.n[i], int(c[i] + r[i] + 2)) for i in range(3)]
        if any(a >= b for a, b in zip(lo, hi)): return
        X, Y, Z = np.meshgrid(*[np.arange(a, b) for a, b in zip(lo, hi)], indexing="ij"); d = [(A - c[i]) / r[i] for i, A in enumerate((X, Y, Z))]; k = sum(np.abs(a) ** e for a in d) <= 1
        if garde is not None: k &= garde(X - c[0], Y - c[1], Z - c[2])
        w = s.v[tuple(slice(a, b) for a, b in zip(lo, hi))]; w[k] = t(X, Y, Z)[k] if callable(t) else (m(t) if t else 0)
    def haut(s, x, z):
        x, z = int(np.clip(x, 0, s.n[0] - 1)), int(np.clip(z, 0, s.n[2] - 1)); c = np.nonzero(s.v[x, :, z])[0]; return int(c[-1]) + 1 if len(c) else 0
    def toit(s, x, z, A, C, y, prof, t, faite, bord=None):
        """Toit courbe aux coins relevés ; prof = profondeur de la jupe (None : toit complet). Rend la hauteur du faîte."""
        x0, x1, z0, z1 = x - A, x + A + 1, z - C, z + C + 1
        if x0 < 0 or z0 < 0 or x1 > s.n[0] or z1 > s.n[2]: return y
        dx, dz = np.meshgrid(np.arange(-A, A + 1), np.arange(-C, C + 1), indexing="ij"); ex, ez = A - np.abs(dx), C - np.abs(dz); k = np.minimum(ex, ez); H = lambda u: np.floor(.34 * u + .052 * u * u).astype(int)
        q = ex + ez; l = np.where(q <= 1, 3, np.where(q <= 3, 2, np.where(q <= 7, 1, 0))) * (k <= 2); bas, ht = H(k) + l, np.maximum(H(k), H(k + 1) - 1) + l; mx = y
        lisse = getattr(s, "lisse", False); faite = "arete" if lisse else faite
        for i in range(dx.shape[0]):
            for j in range(dx.shape[1]):
                if prof is not None and k[i, j] > prof: continue
                u = dx[i, j] if ex[i, j] > ez[i, j] else dz[i, j]; c = faite if abs(ex[i, j] - ez[i, j]) < 1 else (bord or t) if k[i, j] == 0 else t + "b" if u % 3 == 0 else t
                if lisse and k[i, j] == 0: c = "arete" if l[i, j] else ("be" if dx[i, j] < 0 else "bw") if ex[i, j] == 0 else "bs" if dz[i, j] < 0 else "bn"      # tuile en pente sur le bord droit, tuile pleine dans le coin relevé
                s.v[x0 + i, y + bas[i, j]:y + ht[i, j] + 1, z0 + j] = m(c)
                if k[i, j] > 0: s.v[x0 + i, y + bas[i, j] - 1, z0 + j] = m("bois")
        if prof is None:
            g, yy = abs(A - C) + 1, y + int(H(min(A, C))) + 1; o = A >= C; s.b(x - g * o, yy, z - g * (not o), x + g * o, yy, z + g * (not o), faite); mx = yy
            for sg in (-1, 1): s.b(x + sg * g * o, yy, z + sg * g * (not o), x + sg * g * o, yy + 2, z + sg * g * (not o), faite)
            if A == C: s.b(x, yy, z, x, yy + 4, z, "or")
        return mx
    def palais(s, x, z, l, p, y=None, n=1, t="ardoise", faite="noir", mur="rouge", hm=6, face="s", socle=2, bord=None, retrait=2, feux=.55, base="dalle", col="rouge2", tre="treillis"):
        """Bâtiment à galerie : socle, colonnes, treillis, consoles, balcons, n étages. (x, z) = centre ; l, p impairs, hors avant-toit."""
        x, z = int(x), int(z); a, c = l // 2, p // 2; A = a + 4; C = c + 4
        if x - A < 1 or z - C < 1 or x + A > s.n[0] - 2 or z + C > s.n[2] - 2: return 0
        if y is None: y = int(np.median([s.haut(x + i, z + j) for i in (-a, 0, a) for j in (-c, 0, c)]))
        s.pris[x - a - 3:x + a + 4, z - c - 3:z + c + 4] = True; s.v[x - a - 3:x + a + 4, y:y + 4, z - c - 3:z + c + 4] = 0
        for d in range(y - 1, max(0, y - 26), -1):
            w = s.v[x - a - 1:x + a + 2, d, z - c - 1:z + c + 2]
            if (w > 0).all(): break
            w[w == 0] = m("dalle2")
        for i in range(socle): s.b(x - a - 2 + i // 2, y + i, z - c - 2 + i // 2, x + a + 2 - i // 2, y + i, z + c + 2 - i // 2, base)
        u = {"s": (0, 1), "n": (0, -1), "e": (1, 0), "o": (-1, 0)}[face]
        for i in range(socle + 1): d = (c if u[1] else a) + 2 + i; s.b(x + u[0] * d - (3 if u[1] else 0), y, z + u[1] * d - (3 if u[0] else 0), x + u[0] * d + (3 if u[1] else 0), y + socle - 1 - i, z + u[1] * d + (3 if u[0] else 0), base) if socle - 1 - i >= 0 else None
        y += socle; B = dict(x=x, z=z, l=l, p=p, face=face, mur=mur, etages=[], n=n); s.bats.append(B)
        for e in range(n):
            a2, c2 = a - 1, c - 1; B["etages"].append((a2, c2, y, hm)); s.b(x - a, y - 1, z - c, x + a, y - 1, z + c, "bois2"); s.b(x - a2, y, z - c2, x + a2, y + hm - 1, z + c2, mur)
            for sg in (-1, 1):
                for i in range(-a2, a2 + 1): r = (i + a2) % 4; s.b(x + i, y, z + sg * c2, x + i, y + hm - 1, z + sg * c2, "bois") if r == 0 or i == a2 else s.b(x + i, y + 1, z + sg * c2, x + i, y + hm - 2, z + sg * c2, "feu" if s.R.random() < feux else tre)
                for j in range(-c2, c2 + 1): r = (j + c2) % 4; s.b(x + sg * a2, y, z + j, x + sg * a2, y + hm - 1, z + j, "bois") if r == 0 or j == c2 else s.b(x + sg * a2, y + 1, z + j, x + sg * a2, y + hm - 2, z + j, "feu" if s.R.random() < feux else tre)
                for i in range(-a, a + 1, 4): s.b(x + i, y, z + sg * c, x + i, y + hm - 1, z + sg * c, col) if e or u[1] != sg or abs(i) > 2 else None      # jamais de colonne devant la porte
                for j in range(-c, c + 1, 4): s.b(x + sg * a, y, z + j, x + sg * a, y + hm - 1, z + j, col) if e or u[0] != sg or abs(j) > 2 else None
                s.b(x + sg * a, y, z + c, x + sg * a, y + hm - 1, z + c, col); s.b(x + sg * a, y, z - c, x + sg * a, y + hm - 1, z - c, col)
                if e: s.b(x - a, y, z + sg * c, x + a, y, z + sg * c, "bois3"); s.b(x + sg * a, y, z - c, x + sg * a, y, z + c, "bois3")
            if e == 0: d = c2 if u[1] else a2; s.b(x + u[0] * d - (2 if u[1] else 0), y, z + u[1] * d - (2 if u[0] else 0), x + u[0] * d + (2 if u[1] else 0), y + hm - 2, z + u[1] * d + (2 if u[0] else 0), "porte")
            y += hm; s.b(x - a, y - 1, z - c, x + a, y - 1, z + c, "bois3")
            for i in range(-a - 1, a + 2, 2): s.b(x + i, y, z - c - 1, x + i, y, z + c + 1, "treillis")
            for j in range(-c - 1, c + 2, 2): s.b(x - a - 1, y, z + j, x + a + 1, y, z + j, "treillis")
            y += 1; fin = e == n - 1; o = 4; ht = s.toit(x, z, a + o, c + o, y, None if fin else o + retrait + 1, t, faite, bord)
            for sx in (-1, 1):
                for sz in (-1, 1): s.b(x + sx * (a + 3), y - 2, z + sz * (c + 3), x + sx * (a + 3), y - 2, z + sz * (c + 3), "lampion"); s.b(x + sx * (a + 3), y - 1, z + sz * (c + 3), x + sx * (a + 3), y, z + sz * (c + 3), col)
            if not fin:
                k = o + retrait; yy = y + int(.34 * k + .052 * k * k); a -= retrait; c -= retrait; s.b(x - a, y - 1, z - c, x + a, yy, z + c, "bois"); y = yy + 1
        return ht
    def hui(s, x, z, l, p, y=None, n=2, face="s", hm=5, feux=.4, fond=26):
        """Maison blanche du Huizhou : hauts murs, tuiles noires, pignons en escalier (« tête de cheval »)."""
        x, z = int(x), int(z); a, c = l // 2, p // 2; ns = face in "sn"
        if y is None: y = int(np.median([s.haut(x + i, z + j) for i in (-a, 0, a) for j in (-c, 0, c)]))
        s.pris[x - a - 2:x + a + 3, z - c - 2:z + c + 3] = True; s.v[x - a - 2:x + a + 3, y:y + hm * n + 16, z - c - 2:z + c + 3] = 0
        for d in range(y, max(0, y - fond), -1):
            w = s.v[x - a - 1:x + a + 2, d, z - c - 1:z + c + 2]
            if d < y and (w > 0).all(): break
            w[(w == 0) | (d == y)] = m("dalle2")
        y += 1; B = dict(x=x, z=z, l=l, p=p, face=face, mur="blanc", etages=[], n=n, hui=True); s.bats.append(B); H = hm * n + 1; s.b(x - a, y, z - c, x + a, y + H, z + c, "blanc"); u = {"s": (0, 1), "n": (0, -1), "e": (1, 0), "o": (-1, 0)}[face]
        for e in range(n):
            f = y + e * hm; B["etages"].append((a, c, f, hm)); s.b(x - a + 1, f + hm - 1, z - c + 1, x + a - 1, f + hm - 1, z + c - 1, "bois3")
            for i in range(-(a if ns else c) + 3, (a if ns else c) - 2, 4):
                for sg in (-1, 1): X, Z = (x + i, z + sg * c) if ns else (x + sg * a, z + i); s.b(X, f + 1 + (e > 0), Z, X + ns, f + 2 + (e > 0), Z + (not ns), "feu" if s.R.random() < feux else "treillis")
        d = c if u[1] else a; s.b(x + u[0] * d - 2 * abs(u[1]), y, z + u[1] * d - 2 * abs(u[0]), x + u[0] * d + 2 * abs(u[1]), y + 4, z + u[1] * d + 2 * abs(u[0]), "dalle2"); s.b(x + u[0] * d - abs(u[1]), y, z + u[1] * d - abs(u[0]), x + u[0] * d + abs(u[1]), y + 3, z + u[1] * d + abs(u[0]), "porte")
        X, Z = x + u[0] * (d + 1), z + u[1] * (d + 1); s.b(X - 3 * abs(u[1]), y + 5, Z - 3 * abs(u[0]), X + 3 * abs(u[1]), y + 5, Z + 3 * abs(u[0]), "ardoise"); [s.b(X + g * 3 * abs(u[1]), y + 4, Z + g * 3 * abs(u[0]), X + g * 3 * abs(u[1]), y + 4, Z + g * 3 * abs(u[0]), "lampion") for g in (-1, 1)]
        t, L, P = y + H, a if ns else c, c if ns else a                                                  # toit à deux pans entre deux pignons
        for j in range(-P - 1, P + 2):
            h = (P + 1 - abs(j)) // 2 + (1 if abs(j) < 2 else 0)
            for i in range(-L + 1, L): X, Z = (x + i, z + j) if ns else (x + j, z + i); s.b(X, t, Z, X, t + h - 1, Z, "blanc") if h > 0 and abs(j) <= P else None; s.v[X, t + h, Z] = m("noir" if j == 0 else "ardoiseb" if i % 3 == 0 else "ardoise")
        for sg in (-1, 1):
            for j in range(-P - 1, P + 2): h = P // 2 + 4 - abs(j) // 3 * 2; X, Z = (x + sg * L, z + j) if ns else (x + j, z + sg * L); s.b(X, t, Z, X, t + max(1, h), Z, "blanc"); s.v[X, t + max(1, h) + 1, Z] = m("noir")
        return t + P // 2 + 5
    def helice(s, x, z, y0, y1, R=5, t="dalle", mur=None, pas=10):
        """Escalier en colimaçon large de 4, autour d'un noyau ; les demi-marches sont posées à la construction (voir s.helices)."""
        if mur: [s.ell((x, y, z), (R + 2, .6, R + 2), mur) for y in range(y0 - 1, y1)]
        for y in range(y0, y1 + 1): s.ell((x, y, z), (R + .3, .6, R + .3), None)
        s.__dict__.setdefault("helices", []).append((x, z, y0, y1, R, t, pas)); s.b(x, y0, z, x, y1, z, "bois"); k = np.hypot(*[g - c for g, c in zip(s.grille(), (x, z))]); s.pris |= k < R + 1
    def tronc(s, x, y, z, h, e=1): s.b(x - e // 2, y, z - e // 2, x + e // 2, y + h, z + e // 2, "bois")
    def arbre(s, x, z, h=12, t=("feuille", "feuille2"), r=5, y=None, genre="rond"):
        x, z = int(x), int(z)
        if not (r < x < s.n[0] - r and r < z < s.n[2] - r) or s.pris[x, z]: return
        y = s.haut(x, z) if y is None else y; s.tronc(x, y, z, h - 2, 1 if h < 11 else 2); R = s.R; f = lambda X, Y, Z: np.where(R.random(X.shape) < .8, m(t[0]), m(t[1])); g = lambda *_: R.random(_[0].shape) < .88
        if genre == "sapin": import pieces; pieces.sapin(s, x, z, h, y); return
        if genre == "pin":
            for i in range(3): d = R.uniform(-1, 1, 2) * r * .5; s.ell((x + d[0], y + h * (.55 + .22 * i), z + d[1]), (r * (1 - .2 * i), 1.6, r * (1 - .2 * i)), f, garde=g)
        else:
            for i in range(4): d = R.uniform(-1, 1, 2) * r * .5; s.ell((x + d[0], y + h + R.uniform(-2, 1), z + d[1]), (r * .68, r * .5, r * .68), f, garde=g)
    def bambou(s, x, z):
        x, z = int(x), int(z)
        if s.pris[x, z] or not (2 < x < s.n[0] - 3 and 2 < z < s.n[2] - 3): return
        y = s.haut(x, z); h = int(s.R.integers(12, 23)); s.b(x, y, z, x, y + h, z, "bambou"); d = s.R.integers(-1, 2, 2)
        for k in range(h // 2, h + 1, 2): a, c = s.R.integers(-2, 3, 2); s.b(x, y + k, z, x + a, y + k, z + c, "feuille2" if s.R.random() < .5 else "bambou")
    def ligne(s, pts, larg, t, ep=0, vide=0, bord=None):
        """Ruban entre points (x, y, z) ; y=None : posé sur le sol."""
        for A, B in zip(pts, pts[1:]):
            n = int(max(abs(B[0] - A[0]), abs(B[2] - A[2]), abs((B[1] or 0) - (A[1] or 0))) * 1.6) + 1; fait = {}; k = larg / 2
            for i in range(n + 1):
                q = i / n; x, z = A[0] + (B[0] - A[0]) * q, A[2] + (B[2] - A[2]) * q; h = None if A[1] is None else round(A[1] + (B[1] - A[1]) * q)
                for dx in range(int(-k), int(k) + 1):
                    for dz in range(int(-k), int(k) + 1):
                        if dx * dx + dz * dz <= k * k + .3: fait.setdefault((int(round(x + dx)), int(round(z + dz))), (h, dx * dx + dz * dz > (k - 1) ** 2))
            for (x, z), (h, _) in fait.items():
                if not (0 <= x < s.n[0] and 0 <= z < s.n[2]): continue
                if h is None:
                    if not s.pris[x, z]: s.v[x, s.haut(x, z) - 1, z] = m(t if s.R.random() < .8 else "dalle2"); s.pris[x, z] = True
                else:
                    s.v[x, max(0, h - ep):h + 1, z] = m(t); s.pris[x, z] = True
                    if vide: s.v[x, h + 1:h + 1 + vide, z] = 0
                    if bord and sum((x + a, z + c) not in fait for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))) and i: s.v[x, h + 1, z] = m(bord)
    def galerie(s, pts, larg=5, t="ardoise", faite="noir", pas=5):
        """Passerelle couverte à lanternes ; une volée à la fois pour que les volées se superposent."""
        for A, B in zip(pts, pts[1:]):
            s.ligne([A, B], larg, "bois2"); d = math.hypot(B[0] - A[0], B[2] - A[2]) or 1; ux, uz = -(B[2] - A[2]) / d, (B[0] - A[0]) / d; n = max(1, int(math.dist(A, B) // pas))
            for i in range(n + 1):
                x, y, z = (A[k] + (B[k] - A[k]) * i / n for k in range(3))
                for g in (-1, 1): w = g * larg / 2; s.b(x + w * ux, y + 1, z + w * uz, x + w * ux, y + 5, z + w * uz, "rouge2")
                if i % 2: w = larg / 2 + 1; s.b(x + w * ux, y + 4, z + w * uz, x + w * ux, y + 4, z + w * uz, "lampion")
            for h, lg, c in ((6, larg + 3, t), (7, larg, t + "b"), (8, 1, faite)): s.ligne([(A[0], A[1] + h, A[2]), (B[0], B[1] + h, B[2])], lg, c)
    def escalier(s, x0, y0, z0, x1, y1, z1, larg, t="dalle"):
        s.ligne([(x0, y0, z0), (x1, y1, z1)], larg, t, ep=int(abs(y1 - y0)) + 3, vide=8, bord="dalle2")
    def drapeau(s, x, y, z, l, h, t="banniere", d="papier", axe=0):
        """Grande bannière pendue, pointe en bas, avec un emblème."""
        for i in range(l):
            b = h - abs(i - (l - 1) / 2) * 1.2; X, Z = (x + i, z) if axe == 0 else (x, z + i); s.b(X, y - b, Z, X, y, Z, t)
            if i in (0, l - 1): s.b(X, y - b, Z, X, y, Z, d)
        k = l // 2 - 2
        if k > 0:
            for i in range(-k, k + 1):
                for j in range(-k, k + 1):
                    if k * k * .45 < i * i + j * j <= k * k or i == 0: X, Z = (x + l // 2 + i, z) if axe == 0 else (x, z + l // 2 + i); s.b(X, y - h * .35 + j, Z, X, y - h * .35 + j, Z, d)
    def mat(s, x, z, h=22, t="banniere", y=None):
        y = s.haut(x, z) if y is None else y; s.b(x, y, z, x, y + h, z, "bois3"); s.b(x, y + h, z, x, y + h + 1, z, "or")
        for i in range(1, 6): s.b(x + i, y + h - 13 + (i % 2), z + (i // 3), x + i, y + h - 1, z + (i // 3), t)
        s.b(x + 2, y + h - 8, z, x + 4, y + h - 5, z + 1, "papier")
    def tas(s, x, z, r, t="roche"):
        y = s.haut(x, z); s.ell((x, y, z), (r, r * .8, r * .9), t)

def _dda(a):
    """Premier bloc touché par chaque rayon : (touché, x, y, z, axe, distance)."""
    v, O, D, tmax = a; v = np.load(v, mmap_mode="r"); n = np.array(v.shape); N = len(O); R = np.zeros((N, 6), np.float32); R[:, 5] = 1e9
    if not N: return R
    D = np.where(np.abs(D) < 1e-7, 1e-7, D); I = 1 / D; t0, t1 = -O * I, (n - O) * I; te = np.maximum(np.minimum(t0, t1).max(1), 0); ts = np.maximum(t0, t1).min(1); idx = np.nonzero(te < ts)[0]; ax = np.minimum(t0, t1).argmax(1); t = te + 1e-4
    C = np.clip(np.floor(O + D * t[:, None]).astype(int), 0, n - 1); st = np.sign(D).astype(int); T = ((C + (st > 0)) - O) * I; dT = np.abs(I); f = v.reshape(-1); k = np.array([n[1] * n[2], n[2], 1])
    while len(idx):
        hit = f[C[idx] @ k] > 0
        if hit.any(): j = idx[hit]; R[j, 0] = 1; R[j, 1:4] = C[j]; R[j, 4] = ax[j]; R[j, 5] = t[j]; idx = idx[~hit]
        if not len(idx): break
        g = T[idx].argmin(1); t[idx] = T[idx, g]; C[idx, g] += st[idx, g]; T[idx, g] += dT[idx, g]; ax[idx] = g; q = C[idx, g]; idx = idx[(q >= 0) & (q < n[g]) & (t[idx] < tmax)]
    return R

def _flou(o, r):
    for ax in range(3): z = np.zeros_like(np.take(o, [0], ax)); c = np.cumsum(np.concatenate([z] * (r + 1) + [o] + [z] * r, ax), ax); o = (np.take(c, range(2 * r + 1, c.shape[ax]), ax) - np.take(c, range(0, c.shape[ax] - 2 * r - 1), ax)) / (2 * r + 1)
    return o

class Studio:
    """Rend plusieurs vues de la même maquette ; l'occlusion et la lueur des lanternes ne sont calculées qu'une fois."""
    def __init__(s, v, dossier, nom, ciel, soleil=(-.5, .62, .6)):
        s.v = v; s.f = str(Path(dossier) / f"{nom}.npy"); np.save(s.f, v); s.occ = _flou((v > 0).astype(np.float32), 3); s.lu = _flou(np.isin(v, [m(n) for n in LUEUR]).astype(np.float32), 5); s.ciel = [np.array([int(c[k:k + 2], 16) / 255 for k in (1, 3, 5)]) for c in ciel]; s.so = np.array(soleil) / np.linalg.norm(soleil); s.pool = Pool(4)
    def vue(s, l, h, cam=None, az=0, el=89.9, echelle=2, vise=(0, 0, 0), coupe=None):
        """cam = (œil, cible, angle) pour une perspective, sinon vue droite ; coupe = (axe, position)."""
        l0, h0 = l, h; l, h = int(l * FIN), int(h * FIN); X, Y = np.meshgrid((np.arange(l) + .5 - l / 2) / l, (h / 2 - np.arange(h) - .5) / l); X, Y = X.reshape(-1, 1), Y.reshape(-1, 1); f = s.f; w = s.v; fond = np.array([.965, .945, .9])
        if coupe: w = s.v.copy(); sl = [slice(None)] * 3; sl[coupe[0]] = slice(coupe[1], None); w[tuple(sl)] = 0; f = s.f.replace(".npy", "_c.npy"); np.save(f, w)
        if cam:
            V, c, ang = np.array(cam[0], float), np.array(cam[1], float), cam[2]; d = (c - V) / np.linalg.norm(c - V); dr = np.cross(d, (0, 1, 0)); dr /= np.linalg.norm(dr); up = np.cross(dr, d); k = 2 * math.tan(math.radians(ang) / 2); D = d + X * k * dr + Y * k * up; D /= np.linalg.norm(D, axis=1)[:, None]; O = np.broadcast_to(V, D.shape)
            def proj(x, y, z): r = np.array([x, y, z]) - V; e = r @ d; return float(l0 / 2 + r @ dr / e / k * l0), float(h0 / 2 - r @ up / e / k * l0)
        else:
            a, e = math.radians(az), math.radians(el); d = -np.array([math.sin(a) * math.cos(e), math.sin(e), math.cos(a) * math.cos(e)]); dr = np.array([math.cos(a), 0, -math.sin(a)]); up = np.cross(-d, dr); V = np.array(vise, float); O = V - d * 900 + X * l0 / echelle * dr + Y * l0 / echelle * up; D = np.broadcast_to(d, O.shape)
            def proj(x, y, z): r = np.array([x, y, z]) - V; return float(l0 / 2 + r @ dr * echelle), float(h0 / 2 - r @ up * echelle)
        R = np.concatenate(s.pool.map(_dda, [(f, O[i], D[i], 3000) for i in np.array_split(np.arange(len(O)), 16)])); ij = np.nonzero(R[:, 0] > 0)[0]; dist = R[ij, 5]; axe = R[ij, 4].astype(int); nr = np.zeros((len(ij), 3)); nr[np.arange(len(ij)), axe] = -np.sign(D[ij, axe])
        P = O[ij] + D[ij] * dist[:, None]; Q = P + nr * .02; S = np.concatenate(s.pool.map(_dda, [(f, Q[i], np.broadcast_to(s.so, (len(i), 3)), 220) for i in np.array_split(np.arange(len(ij)), 16)]))[:, 0] if not (coupe and coupe[0] != 1) else np.zeros(len(ij))
        c = R[ij, 1:4].astype(int); g = np.clip(np.floor(P + nr * 2.5).astype(int), 0, np.array(w.shape) - 1); ao = np.clip(1.2 - s.occ[g[:, 0], g[:, 1], g[:, 2]] * 1.25, .38, 1); lu = np.clip(s.lu[g[:, 0], g[:, 1], g[:, 2]] * 26, 0, .9)
        mat = w[c[:, 0], c[:, 1], c[:, 2]]; gr = ((c[:, 0] * 73856093 ^ c[:, 1] * 19349663 ^ c[:, 2] * 83492791) % 97) / 97; jour = np.clip(nr @ s.so, 0, 1) * (1 - S); base = PAL[mat] * (.93 + .14 * gr)[:, None]
        cl = base * ao[:, None] * ((.46 + .12 * nr[:, 1])[:, None] * np.array([.92, .98, 1.1]) + jour[:, None] * .82 * np.array([1.1, 1, .86])) if not (coupe and coupe[0] != 1) else base * (.86 * (.55 + .45 * ao))[:, None]
        cl += base * lu[:, None] * np.array([1.1, .72, .36]); em = np.isin(mat, [m(n) for n in LUEUR]); cl[em] = PAL[mat[em]] * 1.08
        if coupe: tr = (c[:, coupe[0]] == coupe[1] - 1) & (axe == coupe[0]); ha = ((ij % l + ij // l) % 9 < 2); cl[tr] = np.where(ha[tr][:, None], [.42, .33, .27], [.30, .23, .19])
        im = np.ones((len(O), 3)) * fond
        if cam:
            u = np.clip(D[:, 1] * 2.1 + .08, 0, 1)[:, None]; im = s.ciel[1] * (1 - u) + s.ciel[0] * u; az_ = np.arctan2(D[:, 0], -D[:, 2])
            for i, (amp, fr) in enumerate(((.17, 5), (.12, 9), (.075, 15))): cr = amp * (.55 + .28 * np.sin(az_ * fr + i * 2) + .2 * np.sin(az_ * fr * 2.3 + i) + .07 * np.sin(az_ * fr * 6.1)); im = np.where((D[:, 1] < cr)[:, None], s.ciel[1] * (.94 - .09 * i) + s.ciel[2] * (.03 + .09 * i), im)
            br = (1 - np.exp(-np.maximum(0, dist - 120) / 900))[:, None]; cl = cl * (1 - br) + s.ciel[1] * br
        im[ij] = cl; im = im.reshape(h, l, 3); z = np.full(len(O), 1500.); z[ij] = dist; z = z.reshape(h, l); t = np.zeros((h, l)); gm = np.zeros((h, l, 3)); q = np.zeros((len(O), 3)); q[ij[em]] = PAL[mat[em]]; gm = q.reshape(h, l, 3)
        for ax in (0, 1): e = np.abs(np.diff(z, axis=ax)); e = np.pad(e, [(0, 1), (0, 0)] if ax == 0 else [(0, 0), (0, 1)]); t = np.maximum(t, np.clip((e - 3 - z * (.012 if cam else 0)) / 8, 0, 1))
        im *= 1 - .42 * t[..., None]; r = max(2, l // 260)                       # halo des lumières
        for _ in range(2):
            for ax in (0, 1): c_ = np.cumsum(np.pad(gm, [(r + 1, r) if a == ax else (0, 0) for a in range(3)]), ax); gm = (np.take(c_, range(2 * r + 1, c_.shape[ax]), ax) - np.take(c_, range(0, c_.shape[ax] - 2 * r - 1), ax)) / (2 * r + 1)
        return np.clip(im + gm * (.55 if not coupe else 0), 0, 1), proj

def png(im):
    a = (im * 255).astype(np.uint8); h, l, _ = a.shape; raw = np.concatenate([np.zeros((h, 1), np.uint8), a.reshape(h, -1)], 1).tobytes(); k = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return "data:image/png;base64," + base64.b64encode(b"\x89PNG\r\n\x1a\n" + k(b"IHDR", struct.pack(">IIBBBBB", l, h, 8, 2, 0, 0, 0)) + k(b"IDAT", zlib.compress(raw, 6)) + k(b"IEND", b"")).decode()

def planche(q, nom, titre, sous, ciel, cam, details, plan, coupe, lieux, textes, out, tplan="Plan (nord en haut)", soleil=(-.5, .62, .6)):
    """details = [(titre, cam)] × 3 ; lieux = [(x, y, z, hauteur du repère, texte)] ; coupe = (réglages, étiquettes, titre)."""
    w = Path(out).resolve(); w.mkdir(exist_ok=True); st = Studio(q.v, w, nom, ciel, soleil); L, HV, HD, HB, LD = 2000, 1150, 470, 560, 653; o = []; T = lambda x, y, t, k=21: f'<text x="{x}" y="{y}" font-size="{k}" font-weight="700" fill="#8c2f22">{t}</text>'
    pt = lambda x, y, i, r=16: f'<circle cx="{x:.0f}" cy="{y:.0f}" r="{r}" fill="#fff" stroke="#1b1b1b" stroke-width="2.5"/><text x="{x:.0f}" y="{y+r*.36:.0f}" font-size="{r*1.1:.0f}" font-weight="700" text-anchor="middle">{i}</text>'
    y = 110; iv, pv = st.vue(L, HV, cam); o.append(f'<image href="{png(iv)}" y="{y}" width="{L}" height="{HV}"/>')
    for i, (a, b, c, dy, t) in enumerate(lieux, 1):
        u, v = pv(a, b, c); v2 = max(24, v - dy)
        if 10 < u < L - 10 and 0 < v < HV: o.append(f'<path d="M{u:.0f} {y+v:.0f}V{y+v2:.0f}" stroke="#1b1b1b" stroke-width="2"/><circle cx="{u:.0f}" cy="{y+v:.0f}" r="4"/>' + pt(u, y + v2, i))
    y += HV + 44
    for i, (t, c) in enumerate(details): im, _ = st.vue(LD, HD, c); o.append(T(20 + i * (LD + 20), y - 12, t) + f'<image href="{png(im)}" x="{i*(LD+20)}" y="{y}" width="{LD}" height="{HD}"/>')
    y += HD + 44; ip, pp = st.vue(640, HB, **plan); ic, pc = st.vue(840, HB, **coupe[0]); o.append(T(36, y - 12, tplan) + T(680, y - 12, coupe[2]) + T(1530, y - 12, "Lieux") + f'<image href="{png(ip)}" y="{y}" width="640" height="{HB}"/><image href="{png(ic)}" x="660" y="{y}" width="840" height="{HB}"/>')
    for i, (a, b, c, dy, t) in enumerate(lieux, 1):
        o.append(f'<text x="1530" y="{y+26+(i-1)*33}" font-size="19"><tspan font-weight="700">{i}.</tspan> {t}</text>')
        if "coupe" not in plan or b < plan["coupe"][1] + 14: u, v = pp(a, b, c); o.append(pt(u, y + v, i, 11))
    for a, b, c, t in coupe[1]: u, v = pc(a, b, c); o.append(f'<text x="{660+u:.0f}" y="{y+v:.0f}" font-size="17" font-weight="600" text-anchor="middle" stroke="#f6f1e6" stroke-width="5" paint-order="stroke">{t}</text>')
    y += HB + 44; o += [T(36 + i * 655, y, a) + "".join(f'<text x="{36+i*655}" y="{y+32+k*28}" font-size="19">{u}</text>' for k, u in enumerate(b)) for i, (a, b) in enumerate(textes)]; H = y + 140; st.pool.close()
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{L}" height="{H}" font-family="Segoe UI, Arial, sans-serif" fill="#1b1b1b"><rect width="{L}" height="{H}" fill="#f6f1e6"/><text x="36" y="54" font-size="38" font-weight="700">{titre}</text><text x="36" y="90" font-size="22" fill="#5a5245">{sous}</text>{"".join(o)}</svg>'
    f = w / f"{nom}.html"; f.write_text(f'<meta charset="utf8"><body style="margin:0">{svg}', encoding="utf8"); [Path(st.f.replace(".npy", k)).unlink(missing_ok=True) for k in (".npy", "_c.npy")]
    nav = next(p for p in (r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe", r"C:\Program Files\Google\Chrome\Application\chrome.exe") if Path(p).exists())
    subprocess.run([nav, "--headless=new", "--disable-gpu", f"--user-data-dir={w/('prof_'+nom)}", "--hide-scrollbars", f"--window-size={L},{H}", f"--screenshot={w/(nom+'.png')}", f.as_uri()], capture_output=True, check=True)
