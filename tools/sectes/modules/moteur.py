"""Simule une secte en modules : elle choisit seule ses emplacements selon le terrain, le biome et les dépendances.

    python moteur.py TERRAIN SECTE GRAINE   -> sim_TERRAIN.pkl  (états jour par jour)
"""
import heapq, json, math, pickle, random, sys, time
import numpy as np
from collections import Counter
from scipy import ndimage as nd
from pathlib import Path

N = 256; HERE = Path(__file__).parent; REG = json.loads((HERE / "regles.json").read_text()); MOD = REG["modules"]
PIECES, PPAL = pickle.load(open(HERE / "pieces.pkl", "rb"))
gx, gz = np.meshgrid(np.arange(N), np.arange(N), indexing="ij")


# ---------------------------------------------------------------- terrain naturel
def noise(seed, cell):
    r = np.random.default_rng(seed).random((N // cell + 3, N // cell + 3)); a, b = gx / cell, gz / cell; i, j = a.astype(int), b.astype(int); u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v); return (r[i, j] * (1 - u) + r[i + 1, j] * u) * (1 - v) + (r[i, j + 1] * (1 - u) + r[i + 1, j + 1] * u) * v
fbm = lambda s, c: (4 * noise(s, c) + 2 * noise(s + 1, c // 2) + noise(s + 2, max(2, c // 4))) / 7
smooth = lambda t: (lambda q: q * q * (3 - 2 * q))(np.clip(t, 0, 1))


def terrain(kind, seed):
    """Renvoie hauteur, niveau d'eau."""
    if kind == "montagne":
        pente = 10 + 40 * smooth((gz - 40) / 190) + 26 * (fbm(seed, 80) - .5)
        q = np.maximum(0, fbm(seed + 9, 60) - .47 + .3 * smooth((gz - 150) / 90) - .1 * (1 - smooth((np.abs(gx - 128) - 40) / 60))) * smooth((gz - 90) / 90); pics = 150 * q ** 1.15 * (.75 + .5 * noise(seed + 15, 11)) + 14 * np.abs(noise(seed + 16, 9) - .5) * (q > .1) 
        h = pente + pics + 5 * (fbm(seed + 20, 16) - .5); b = 9; q = np.floor(h / b); f = h / b - q
        h = np.where(h < 62, (q + smooth((f - .55) / .45)) * b + 1.5 * (fbm(seed + 30, 14) - .5), h); eau = 0        # replats naturels, puis falaises
    elif kind == "plaine":
        h = 14 + 12 * (fbm(seed, 70) - .4) + 2 * (fbm(seed + 5, 18) - .5); riv = np.abs(gx - 60 - 60 * (fbm(seed + 40, 90) - .5) * 2 - .25 * gz); h = np.where(riv < 26, np.minimum(h, 7 + smooth((riv - 5) / 21) * (h - 7) - 3 * (riv < 6)), h); eau = 9
    else:
        d = np.hypot((gx - 70) / 1.15, gz - 150) + 60 * (fbm(seed, 50) - .5); h = 3 + 9 * smooth((d - 48) / 26) + 16 * smooth((d - 84) / 110) * fbm(seed + 7, 60) * 1.4 + 3 * (fbm(seed + 5, 20) - .5); eau = 9
        for a, b, r in ((62, 150, 17), (92, 176, 11)): h = np.maximum(h, 12.4 - 9 * smooth((np.hypot(gx - a, gz - b) + 6 * (noise(seed + 3, 9) - .5) - r) / 10))
    h = np.round(nd.gaussian_filter(h, .8)).astype(int); return np.clip(h, 2, 120), eau


ROT = [lambda u, v: (u, v), lambda u, v: (-v, u), lambda u, v: (-u, -v), lambda u, v: (v, -u)]
def boite(nom, t, m=0):
    a, b, c, d = PIECES[nom]["ext"]; p = [ROT[t](u, v) for u in (a - m, b + m) for v in (c - m, d + m)]; xs, zs = zip(*p); return min(xs), max(xs), min(zs), max(zs)
def porte(nom, t, arriere=False):
    a, b, c, d = PIECES[nom]["ext"]; return ROT[t](0, d + 2 if arriere else c - 2)


class Secte:
    def __init__(s, kind, type_, seed):
        s.kind, s.type, s.S, s.seed = kind, type_, REG["sectes"][type_], seed; s.rng = random.Random(seed); s.H0, s.eau = terrain(kind, seed); s.H = s.H0.copy()
        s.WAT = s.H < s.eau; s.OCC = np.zeros((N, N), bool); s.ROAD = np.zeros((N, N), np.int16); s.ry = np.zeros((N, N), int); s.par = []; s.journal = []; s.marche = {}; s.jour = 0.; s.vues = {}
        s.dw = nd.distance_transform_edt(~s.WAT) if s.WAT.any() else np.full((N, N), 200.)
        s.stair = {}; s.main = np.zeros((N, N), bool)

    nom = lambda s, n: s.S["arbre"] if n == "arbre" else n
    lvl = lambda s, n: max([p["niv"] for p in s.par if p["mod"] == n], default=0)

    def ok(s, dem): return all(s.lvl(d.split(":")[0]) >= int(d.split(":")[1]) for d in dem if d.split(":")[0] not in s.S["sans"])

    def score(s, n, t, relache=0):
        """Une note par case : terrain plat, proche d'une route, à la bonne distance, en hauteur ou près de l'eau selon le module."""
        R = MOD[n]; a, b, c, d = boite(s.nom(n), t); hw, hd = max(-a, b), max(-c, d); sz = (2 * hw + 1, 2 * hd + 1); m = 3 if not R.get("decor") else 1
        lo, hi = nd.minimum_filter(s.H, sz), nd.maximum_filter(s.H, sz); rg = hi - lo; big = (2 * (hw + m) + 1, 2 * (hd + m) + 1)
        bad = nd.maximum_filter(s.OCC | s.WAT | (s.ROAD > 0), big) | (rg > R["pente"] + relache); e = 14
        bad[:e + hw] = bad[-e - hw:] = True; bad[:, :e + hd] = bad[:, -e - hd:] = True; q = -1.6 * rg.astype(float) ** 1.25
        dx, dz = porte(s.nom(n), t); sh = lambda M: np.roll(M, (-dx, -dz), (0, 1)); hs = sh(s.H); q -= 1.4 * np.abs(hs - (lo + hi) / 2)
        if s.ROAD.any(): dr = sh(nd.distance_transform_edt(s.ROAD == 0)); q -= 1.1 * np.abs(dr - 3) + (dr > 34) * 40
        prox = lambda k: min((np.hypot(gx - p["x"], gz - p["z"]) for p in s.par if p["mod"] == k), key=lambda v: 0, default=None) if not any(p["mod"] == k for p in s.par) else np.min([np.hypot(gx - p["x"], gz - p["z"]) for p in s.par if p["mod"] == k], 0)
        ou = R.get("ou", {}); y0 = next((p["y"] for p in s.par if p["mod"] == "hall"), None)
        for k, v in ou.items():
            if k == "haut": q += (.5 * v * np.clip(s.H - y0, -8, 26)) * (1 if s.S["aime"]["haut"] else .5)
            elif k == "eau": q -= .16 * v * np.minimum(s.dw, 90)
            else:
                D = prox(k)
                if D is not None: q -= .45 * np.abs(D - v)
        q -= .1 * s.S["aime"]["eau"] * np.minimum(s.dw, 70)
        gate = next((p for p in s.par if p["mod"] == "portail"), None); hal = next((p for p in s.par if p["mod"] == "hall"), None)
        if gate and n != "portail":                                       # la ville reste devant le portail, la secte derrière
            ux, uz = gate["x"] - hal["x"], gate["z"] - hal["z"]; L = math.hypot(ux, uz); side = ((gx - gate["x"]) * ux + (gz - gate["z"]) * uz) / L
            if R["zone"] == "ville": bad |= side < 9
            else: bad |= side > -7; q -= .12 * np.hypot(gx - hal["x"], gz - hal["z"])
        same = [p for p in s.par if p["mod"] == n]
        if R.get("decor"):
            for p in same: q -= 60 * np.exp(-np.hypot(gx - p["x"], gz - p["z"]) / 16)
        q[bad] = -1e9; return q + 3 * noise(s.seed + len(s.par) * 7, 6)

    def nivelle(s, x0, x1, z0, z1, y, libre=None):
        """Aplanit la parcelle et adoucit les bords : talus si c'est bas, mur de pierre si c'est haut."""
        m = np.zeros((N, N), bool); m[x0:x1 + 1, z0:z1 + 1] = True; s.H[m] = y; d = nd.distance_transform_cdt(~m, "chessboard"); f = ~s.OCC & (s.ROAD == 0) & ~s.WAT & ~m & (d <= 9)
        j = noise(3, 5); H = s.H.astype(float); H = np.where(f, np.minimum(H, y + np.maximum(0, d - 1) * (1.2 + j)), H); bas = f & (y - H <= 5) & (H < y); H = np.where(bas, np.maximum(H, y - np.maximum(0, d - 1) * (.8 + .5 * j)), H); s.H = np.round(H).astype(int)

    def chemin(s, a, buts, large, libres=(), cmax=1e9):
        """Route la moins raide de la porte jusqu'au réseau (A*, 4 directions). Les virages et les pentes coûtent cher."""
        H, W = s.H, s.WAT; inter = nd.binary_dilation(s.OCC, iterations=large // 2) & (s.ROAD == 0); inter[a] = False
        for (px, pz), (dx, dz) in libres:                                 # couloir devant une porte
            for i in range(5): inter[px + dx * i, pz + dz * i] = s.OCC[px + dx * i, pz + dz * i]
        near = nd.distance_transform_cdt(~buts, "taxicab"); hh = H.tolist(); ww = W.tolist(); ii = inter.tolist(); bb = buts.tolist(); nn = near.tolist()
        best = {(a, -1): 0}; prev = {}; hq = [(nn[a[0]][a[1]], 0, a, -1)]; D4 = ((1, 0), (0, 1), (-1, 0), (0, -1)); j = noise(11, 7).tolist()
        while hq:
            _, c, p, k = heapq.heappop(hq)
            if best.get((p, k), 1e9) < c: continue
            if c > cmax: return None
            if bb[p[0]][p[1]]:
                out = [p]; st = (p, k)
                while st in prev: st = prev[st]; out.append(st[0])
                return out[::-1]
            for i, (dx, dz) in enumerate(D4):
                if k >= 0 and (i - k) % 4 == 2: continue
                x, z = p[0] + dx, p[1] + dz
                if not (5 <= x < N - 5 and 0 <= z < N) or ii[x][z] and not bb[x][z]: continue
                dh = abs(hh[x][z] - hh[p[0]][p[1]]); e = c + 1 + .6 * j[x][z] + (1.5 * dh if dh < 2 else 4 * dh ** 1.5) + (5 if ww[x][z] else 0) + (2.5 if k >= 0 and i != k else 0)
                if e < best.get(((x, z), i), 1e9): best[(x, z), i] = e; prev[(x, z), i] = (p, k); heapq.heappush(hq, (e + nn[x][z], e, (x, z), i))
        return None

    def trace(s, path, large, y0, y1, principal=False):
        """Donne une hauteur à la route (jamais plus d'un bloc d'écart) puis l'enregistre."""
        n = len(path); i = np.arange(n); h = np.array([max(s.H[p], s.eau + 1 if s.WAT[p] else 0) for p in path], float); h = nd.uniform_filter1d(h, 5, mode="nearest"); d = np.abs(i[:, None] - i[None])
        h = ((h[None] + d).min(1) + (h[None] - d).max(1)) / 2; h = np.maximum(h, y0 - i); h = np.minimum(h, y0 + i)
        if y1 is not None: h = np.maximum(h, y1 - (n - 1 - i)); h = np.minimum(h, y1 + (n - 1 - i))
        y = np.floor(h + .5).astype(int)
        if np.abs(np.diff(y)).max(initial=0) > 1 or y[0] != y0 or (y1 is not None and y[-1] != y1): return False
        r = large // 2; new = {}
        for k in sorted(range(-r, r + 1), key=abs):
            for q in sorted(range(-r, r + 1), key=abs):
                for (px, pz), v in zip(path, y):
                    c = (px + k, pz + q)
                    if c not in new and 0 <= c[0] < N and 0 <= c[1] < N and not s.ROAD[c] and not s.OCC[c]: new[c] = int(v)
        lvl = len([1 for _ in s.journal]) + 1
        for c, v in new.items(): s.H[c] = v if not s.WAT[c] else s.H[c]; s.ry[c] = v; s.ROAD[c] = lvl; s.main[c] = principal
        for (a, ya), (b, yb) in zip(zip(path, y), zip(path[1:], y[1:])):   # marches : sur la case du haut, tournées vers le haut
            if ya == yb: continue
            haut, bas = (b, a) if yb > ya else (a, b); dx, dz = haut[0] - bas[0], haut[1] - bas[1]
            for k in range(-r, r + 1):
                c = (haut[0] + k * abs(dz), haut[1] + k * abs(dx)); e = (c[0] - dx, c[1] - dz)
                if new.get(c) == max(ya, yb) and 0 <= e[0] < N and 0 <= e[1] < N and s.ROAD[e] and s.ry[e] == min(ya, yb): s.stair[c] = ({(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[dx, dz], lvl)
        m = np.zeros((N, N), bool); m[tuple(np.array(list(new)).T)] = True; dd, (ix, iz) = nd.distance_transform_cdt(~m, "chessboard", return_indices=True); Y = np.where(m, s.ry, 0)[ix, iz]; f = ~s.OCC & (s.ROAD == 0) & ~s.WAT & (dd <= 7)
        s.H = np.where(f, np.clip(s.H, Y - np.round(1.2 * dd).astype(int) if True else 0, Y + np.maximum(0, np.round(1.6 * (dd - 1))).astype(int)), s.H).astype(int); return True

    def pose(s, n):
        """Cherche la meilleure place, y relie une route, et réserve la parcelle à sa taille finale."""
        nm = s.nom(n); hal = next((p for p in s.par if p["mod"] == "hall"), None)
        for rel in (0, 3) + ((8,) if n in ("hall", "portail") else ()):
            cand = []
            for t in range(4):
                q = s.score(n, t, rel)
                if n == "hall": dc = np.hypot(gx - 128, gz - (150 if s.kind != "lac" else 128)); q -= .5 * np.maximum(0, dc - 20); dx, dz = porte(nm, t); q += .5 * np.clip(s.H - np.roll(s.H, (-dx * 3, -dz * 3), (0, 1)), -9, 9) * 1.5
                if n == "portail":
                    D = np.hypot(gx - hal["x"], gz - hal["z"]); fx, fz = ROT[t](0, -1); hx, hz = ROT[hal["t"]](0, -1); cs = ((gx - hal["x"]) * hx + (gz - hal["z"]) * hz) / np.maximum(D, 1); q -= .8 * np.abs(D - 72) + 40 * (1 - cs) + (0 if (fx, fz) == (hx, hz) else 60); q[D < 50] = -1e9
                for _ in range(5):
                    i = np.unravel_index(q.argmax(), q.shape)
                    if q[i] < -1e8: break
                    cand.append((q[i], t, int(i[0]), int(i[1]))); q[max(0, i[0] - 6):i[0] + 7, max(0, i[1] - 6):i[1] + 7] = -1e9
            for note, t, x, z in sorted(cand, reverse=True)[:9]:
                a, b, c, d = boite(nm, t, 1 if not MOD[n].get("decor") else 0); box = (x + a, x + b, z + c, z + d); y = int(np.median(s.H[box[0]:box[1] + 1, box[2]:box[3] + 1])); y = max(y, s.eau + 1); p = dict(mod=n, piece=nm, x=x, z=z, t=t, y=y, niv=1, box=box)
                back = s.H.copy(), s.OCC.copy(), s.ROAD.copy(), s.ry.copy(), dict(s.stair), s.main.copy()
                s.nivelle(*box, y); s.OCC[box[0]:box[1] + 1, box[2]:box[3] + 1] = True; ok = True; s.journal.append(None)
                if not MOD[n].get("decor"):
                    dx, dz = porte(nm, t); a0 = (x + dx, z + dz); large = 5 if n in ("hall", "portail") else 3
                    if n == "hall": s.par.append(p); s.journal.pop(); return p
                    if n == "portail":
                        av = lambda T_, i=1: ROT[T_](0, -i); hx, hz = porte("hall", hal["t"]); h0 = (hal["x"] + hx, hal["z"] + hz); dx, dz = porte(nm, t, True); g1 = (x + dx, z + dz); but = np.zeros((N, N), bool); but[h0] = True; r1 = s.chemin(g1, but, 5, [(g1, av(t, -1)), (h0, av(hal["t"]))], 420); bord = np.zeros((N, N), bool); bord[8:-8, 0] = True; bord[8:-8, -1] = True; bord[5, 8:-8] = bord[-6, 8:-8] = True; bord &= ~s.WAT & (s.H < 60)
                        ok = bool(r1) and s.trace(r1, 5, y, hal["y"], True); r2 = s.chemin(a0, bord, 5, [(a0, av(t))]) if ok else None; ok = ok and bool(r2) and s.trace(r2, 5, y, None, True)
                    else:
                        r = s.chemin(a0, s.ROAD > 0, large, [(a0, ROT[t](0, -1))], 160) if not s.OCC[a0] else None
                        ok = bool(r) and len(r) < 70 and (len(r) < 2 and s.ry[r[0]] == y or len(r) > 1 and s.trace(r[:], 3, y, int(s.ry[r[-1]])))
                s.journal.pop()
                if ok: p["note"] = float(note); s.par.append(p); return p
                s.H, s.OCC, s.ROAD, s.ry, s.stair, s.main = back
        return None

    def besoin(s):
        """Tout ce qui est possible aujourd'hui, avec une urgence. Le grand hall fixe la limite de tout le reste."""
        h = s.lvl("hall"); out = []
        for n, R in MOD.items():
            if n in s.S["sans"] or s.marche.get(n, -99) > s.jour - 8: continue
            mine = [p for p in s.par if p["mod"] == n]; lim = R["max"][max(0, h - 1)] if h else (1 if n == "hall" else 0); lv = len(PIECES[s.nom(n)]["lv"]) // 4
            if len(mine) < lim and s.ok(R["niveaux"][0]): out.append((R["poids"] * (1 - .55 * len(mine) / lim), "neuf", n, None))
            for p in mine:
                if p["niv"] < min(lv, len(R["niveaux"])) and s.ok(R["niveaux"][p["niv"]]): out.append((R["poids"] * (.8 if n != "hall" else 1.2) - .1 * mine.index(p), "agrandir", n, p)); break
        return sorted(out, key=lambda o: -o[0])

    def vit(s, jours, vues):
        while s.jour < jours:
            for u, quoi, n, p in s.besoin() or [(0, "", None, None)]:
                if not n: s.jour = jours; break
                if quoi == "neuf":
                    p = s.pose(n)
                    if not p: s.marche[n] = s.jour; continue
                else: p["niv"] += 1
                size = len(PIECES[p["piece"]]["lv"][p["niv"] - 1, 0][0]); s.jour += .5 + min(3., size / 1200); s.journal.append((round(s.jour, 1), quoi, n, p["niv"], p["x"], p["y"], p["z"])); p["jour"] = s.jour; break
            else: s.jour += 2
            for v in vues:
                if s.jour >= v and v not in s.vues: s.vues[v] = s.photo()
        for v in vues: s.vues.setdefault(v, s.photo())

    def photo(s): return dict(H=s.H.copy(), ROAD=s.ROAD.copy(), ry=s.ry.copy(), OCC=s.OCC.copy(), par=[dict(p) for p in s.par], stair=dict(s.stair), main=s.main.copy(), n=len(s.journal), jour=s.jour)


if __name__ == "__main__":
    k, ty, seed = sys.argv[1], sys.argv[2], int(sys.argv[3]); t0 = time.time(); s = Secte(k, ty, seed); s.vit(100, [4, 20, 45, 100]); print(k, ty, "modules", len(s.par), "actions", len(s.journal), "%.0f s" % (time.time() - t0), dict(Counter(p["mod"] for p in s.par)))
    print(" ; ".join(f"j{j:.0f} {q} {n}{l if l > 1 else ''}" for j, q, n, l, *_ in s.journal)[:2600]); pickle.dump(dict(kind=k, type=ty, seed=seed, H0=s.H0, eau=s.eau, vues=s.vues, journal=s.journal), open(f"sim_{k}.pkl", "wb"), 4)
