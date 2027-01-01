"""Le réseau d'abord, les bâtiments ensuite : chaque porte cherche son chemin vers le hall, et le terrain s'adapte au chemin.

h[x, z] = hauteur où l'on pose le pied. Un seul sol par colonne : aucun chemin ne peut en recouvrir un autre ni flotter.
"""
import heapq, math
import numpy as np
V4 = ((1, 0), (-1, 0), (0, 1), (0, -1))

def dilate(a, r, f=np.maximum):
    for _ in range(r): b = a.copy(); b[1:] = f(b[1:], a[:-1]); b[:-1] = f(b[:-1], a[1:]); b[:, 1:] = f(b[:, 1:], a[:, :-1]); b[:, :-1] = f(b[:, :-1], a[:, 1:]); a = b
    return a
def loin(net):
    """Distance à pied (à plat) jusqu'au réseau."""
    d = np.where(net > 0, 0., 1e9)
    for ax in (0, 1):
        i = np.arange(d.shape[ax]).reshape(-1, 1) if ax == 0 else np.arange(d.shape[1]); f = lambda a: np.flip(np.minimum.accumulate(np.flip(a, ax), ax), ax)
        d = np.minimum(np.minimum.accumulate(d - i, ax) + i, f(d + i) - i)
    return d
def trajet(h, net, bloque, dep, creuse=18, comble=12, ecart=4, volee=0, maxi=1e9, poids=1):
    """De la porte `dep` (x, z, y) au réseau. Monte d'un bloc par pas au plus ; tailler ou remblayer coûte.
    poids > 1 : cherche droit vers le but, bien plus vite, un peu moins bien. volee = nombre de marches avant un palier de 3 (0 : sans limite)."""
    D = loin(net); nx, nz = h.shape; hi = dilate(net, ecart); lo = dilate(np.where(net > 0, net, 9999), ecart, np.minimum); f = [(D[dep[0], dep[1]], 0, dep)]; cout, de = {dep: 0}, {}; n = 0
    while f:
        _, c, p = heapq.heappop(f)
        if c > cout[p]: continue
        x, z, y = p
        if net[x, z] == y: break
        n += 1
        if n > 150000: return None
        anc, q = [], p
        for i in range(60):
            if i > 15: anc.append(q)      # 16 pas en diagonale = 8 cases d’écart
            q = de.get(q)
            if q is None: break
        h_, q = [p], p                                                       # les quatre derniers pas : on ne tourne que sur du plat, on ne monte que tout droit
        while len(h_) < max(5, volee + 2) and (q := de.get(q)): h_.append(q)
        pas = [(u[0] - v[0], u[1] - v[1], u[2] - v[2]) for u, v in zip(h_, h_[1:])]
        suite = next((i for i, (*_, w) in enumerate(pas) if not w), len(pas)); monte = not volee or (suite < volee if suite else all(not w for *_, w in pas[:3]))
        for a, b in V4:
            X, Z = x + a, z + b; droit = all((u, v) == (a, b) for u, v, _ in pas[:3]); tourne = bool(pas) and pas[0][:2] != (a, b)
            if tourne and any(w for *_, w in pas[:3]): continue
            if not (4 <= X < nx - 4 and 4 <= Z < nz - 4) or bloque[X, Z] and p != dep and not net[X, Z]: continue
            if any(abs(X - k[0]) <= 2 * ecart - 1 and abs(Z - k[1]) <= 2 * ecart - 1 for k in anc): continue      # pas de lacet collé au précédent
            for d in (0, 1, -1):
                if d and not (droit and monte): continue
                Y = y + d; e = Y - h[X, Z]
                if Y < 1 or e > comble or -e > creuse or net[X, Z] and net[X, Z] != Y or hi[X, Z] and (hi[X, Z] - Y > 3 or Y - lo[X, Z] > 3): continue
                q = (X, Z, Y); m = c + 1 + abs(e) * .22 + (.9 if d else 0)
                if m < cout.get(q, maxi): cout[q] = m; de[q] = p; heapq.heappush(f, (m + poids * D[X, Z], m, q))
    else: return None
    r = [p]
    while r[-1] != dep: r.append(de[r[-1]])
    return r[::-1]
def arrondit(pts, bloque, k=6):
    """Coupe les angles droits sans changer les hauteurs ni entrer dans un bâtiment."""
    P = np.array(pts, float); n = len(P); out = []
    for i in range(n):
        w = min(k, i, n - 1 - i)
        while w and len({p[2] for p in pts[i - w:i + w + 1]}) > 1: w -= 1      # un virage ne déborde pas sur les marches
        x, z = np.round(P[i - w:i + w + 1, :2].mean(0)).astype(int); out.append((int(x), int(z), pts[i][2]) if not bloque[x, z] else pts[i])
    return out
def taille(h, pts, r, net, garde):
    """Aplanit le terrain sous le chemin, adoucit les talus ; `garde` : sols de bâtiments, intouchables."""
    c = {}
    for x, z, y in pts:
        for a in range(-7, 8):
            for b in range(-7, 8):
                d = math.hypot(a, b)
                if 0 <= x + a < h.shape[0] and 0 <= z + b < h.shape[1] and d < c.get((x + a, z + b), (99,))[0]: c[x + a, z + b] = d, y
    for (x, z), (d, y) in c.items():
        if d <= r + .3:
            if not net[x, z] and not garde[x, z]: net[x, z] = h[x, z] = y
        elif not net[x, z] and not garde[x, z]: h[x, z] = min(h[x, z], y + (d - r) * 2.4)
def reseau(h, bats, axe, bloque, garde, r=2, dit=print, volee=0, poids=1):
    """bats : {nom: (x, z, y)} le pied de chaque porte ; axe : réseau de départ {(x, z): y}, l'allée qui mène au hall."""
    net = np.zeros(h.shape, int)
    for (x, z), y in axe.items(): net[x, z] = h[x, z] = y
    traces, rate = {}, []
    reste, essais = dict(bats), {}
    while reste:                                                             # la porte la plus proche du réseau tel qu'il est ; un échec est réessayé quand le réseau a grandi
        D = loin(net); nom = min(reste, key=lambda n: (essais.get(n, 0), D[reste[n][0], reste[n][1]])); p = reste.pop(nom); t = trajet(h, net, bloque, p, volee=volee, poids=poids)
        if t is None:
            essais[nom] = essais.get(nom, 0) + 1; (reste.__setitem__(nom, p) if essais[nom] < 2 else rate.append(nom)); continue
        t = arrondit(t, bloque); traces[nom] = t; taille(h, t, r, net, garde)
    dit("réseau :", len(traces), "portes reliées au hall, sans issue :", rate); return net, traces
def frolements(net, pas=32, pres=7):
    """Deux chemins à moins de `pres` cases et de 3 à 9 blocs de dénivelé, mais à plus de `pas` pas l'un de l'autre : il y manque un croisement."""
    R = []
    for x, z in np.argwhere(net > 0)[::5].tolist():
        u0, v0 = max(0, x - pres), max(0, z - pres); w = net[u0:x + pres + 1, v0:z + pres + 1]; k = (w > 0) & (abs(w - net[x, z]) > 2) & (abs(w - net[x, z]) < 10)
        if not k.any(): continue
        vu, f = {(x, z)}, [(x, z)]
        for _ in range(pas):
            n = [q for u, v in f for a, b in V4 if (q := (u + a, v + b)) not in vu and 0 <= q[0] < net.shape[0] and 0 <= q[1] < net.shape[1] and net[q] and abs(net[q] - net[u, v]) < 2]; f = list(dict.fromkeys(n)); vu.update(f)
        for u, v in np.argwhere(k).tolist():
            q = (u0 + u, v0 + v)
            if q not in vu and not any(abs(x - a) + abs(z - b) < 16 for a, b, *_ in R): R.append((x, z, int(net[x, z]), *q, int(net[q])))
    return R
