# Volumes en champs de distance : crâne de démon, os, capsules. Sert à la porte et à l'ancêtre.
def _cap(P, a, b, ra, rb):
    """Distance à une capsule qui s'affine de a (rayon ra) à b (rayon rb)."""
    a, b = np.array(a, float), np.array(b, float); ab = b - a; t = np.clip(sum((P[i] - a[i]) * ab[i] for i in range(3)) / max(1e-6, ab @ ab), 0, 1)
    return np.sqrt(sum((P[i] - a[i] - ab[i] * t) ** 2 for i in range(3))) - (ra + (rb - ra) * t)
def _ell(P, c, r):
    k = np.sqrt(sum(((P[i] - c[i]) / r[i]) ** 2 for i in range(3))); return (k - 1) * min(r)
def _smin(a, b, k=4.): h = np.clip(.5 + .5 * (b - a) / k, 0, 1); return b + (a - b) * h - k * h * (1 - h)
def _smax(a, b, k=2.): return -_smin(-a, -b, k)
def _bez(pts, n=10):
    out = []
    for i in range(n + 1):
        Q_ = np.array(pts, float); t = i / n
        while len(Q_) > 1: Q_ = Q_[:-1] * (1 - t) + Q_[1:] * t
        out.append(tuple(Q_[0]))
    return out
def _arc(P, pts, r0, r1, n=10):
    b = _bez(pts, n); d = None
    for i in range(n):
        e = _cap(P, b[i], b[i + 1], r0 + (r1 - r0) * i / n, r0 + (r1 - r0) * (i + 1) / n); d = e if d is None else np.minimum(d, e)
    return d
def crane(cx, cy, cz, k, sens, cornes=True, gueule=True):
    """Crâne de démon. Repère local : d = profondeur (0 = visage), a = côté, h = hauteur ; sens = où il regarde."""
    m = 1 if k > .7 else 2; hd, ha, hh = 46, 58, 132
    lin = lambda lo, hi: np.arange(math.floor(lo * k), math.ceil(hi * k) + 1) / k
    d, a, h = np.meshgrid(lin(-26, hd), lin(-ha, ha), lin(0, hh), indexing="ij"); A = np.abs(a); P = (d, A, h)
    boite = _ell(P, (17, 0, 63), (23, 25, 23)); face = _ell(P, (8, 0, 45), (15, 17, 17)); s = _smin(boite, face, 6)
    s = _smin(s, _cap(P, (2, 14, 46), (18, 25, 52), 5.5, 5), 4)                  # pommettes
    s = _smin(s, _cap(P, (-9, 3, 60), (-3, 23, 70), 4.2, 4.6), 2.5)              # arcades en colère, qui plongent vers le nez
    s = _smin(s, _cap(P, (-6, 0, 58), (-5, 0, 50), 2.6, 2), 2)
    s = _smin(s, _cap(P, (4, 10, 36), (-6, 6, 34), 6, 5), 4)                    # mâchoire du haut
    oeil = _ell((d, A - 11, (h - 54) - .42 * (A - 11)), (-7, 0, 0), (15, 7.8, 5.6)); nez = _ell((d, A - 2.6 - (47 - h) * .12, h), (-9, 0, 44), (12, 2.6, 6))
    s = _smax(_smax(s, -oeil, 1.5), -nez, 1)
    s = _smax(s, -(np.maximum(_cap(P, (-30, 0, 20), (60, 0, 20), 14, 14) if gueule else np.full(d.shape, 9.), h - 36)), 1)
    mand = np.minimum(_cap(P, (18, 24, 46), (12, 21, 22), 5.5, 5.5), np.minimum(_cap(P, (12, 21, 22), (-8, 16, 9), 5.5, 4.4), _cap(P, (-8, 16, 9), (-15, 0, 5), 4.4, 4)))
    s = np.minimum(s, mand)
    dents = np.full(d.shape, 99.)
    for i, (x_, l, r) in enumerate(((1.8, 6, 1.7), (5.4, 6, 1.7), (9.6, 15, 2.6), (13, 7, 1.8))): dents = np.minimum(dents, _cap(P, (-8 + x_ * .4, x_, 37), (-9.5 + x_ * .4, x_, 37 - l), r, .4))
    for x_, d_, l, r in ((13, -10, 17, 2.8), (17, -3, 8, 2), (18.5, 3, 8, 2), (8.5, -13, 5, 1.6)): dents = np.minimum(dents, _cap(P, (d_, x_, 11), (d_ - 2, x_ + (1.5 if l > 9 else 0), 11 + l), r, .4))
    corne = _arc(P, [(12, 17, 78), (2, 44, 80), (-6, 56, 112), (-14, 30, 126)], 7, .8, 14) if cornes else np.full(d.shape, 99.)
    if cornes: corne = np.minimum(corne, _arc(P, [(4, 7, 82), (-6, 13, 92), (-14, 12, 104)], 3.4, .5, 6))
    n_ = np.sin(d * .5 + np.sin(h * .23) * 2.2 + a * .13) + np.sin(a * .41 - h * .3 + np.sin(d * .3) * 1.5); q = (np.sin(d * 12.9 + a * 78.2 + h * 37.7) * 43758.5) % 1
    larmes = (np.abs(A - 10 - (54 - h) * .06) < 1.6 + .8 * np.sin(h * .7)) & (h < 52) & (h > 33)
    for i, j, l in np.argwhere(np.minimum(np.minimum(s, dents), corne) < .35 / k * .6).tolist():
        D_, A_, h_ = d[i, j, l], a[i, j, l], h[i, j, l]; u, v = round(D_ * k), round(A_ * k); y = cy + round(h_ * k)
        x, z = (cx + u, cz + v) if sens == "west" else (cx - v, cz + u) if sens == "north" else (cx + v, cz - u)
        c, e, g = s[i, j, l], dents[i, j, l], corne[i, j, l]
        if g <= min(c, e): t_ = (h_ - 78) / 50; n = "nether_bricks" if t_ + .25 * q[i, j, l] > .75 else "red_nether_bricks" if (h_ + D_ * .4) % 6 < 1.1 else "polished_blackstone" if t_ > .45 else "brown_terracotta" if q[i, j, l] < .4 else "mud"
        elif e <= c: n = "red_terracotta" if h_ > 34 and e > -.4 and q[i, j, l] < .3 else "smooth_quartz" if q[i, j, l] < .7 else "bone_block"
        elif min(oeil[i, j, l], nez[i, j, l]) < 1.4 and c > -3: n = "black_concrete" if min(oeil[i, j, l], nez[i, j, l]) < 1 else "nether_bricks"
        elif larmes[i, j, l] and D_ < 6: n = "red_concrete" if q[i, j, l] < .6 else "nether_wart_block"
        elif abs(n_[i, j, l]) < .07: n = "light_gray_terracotta"
        else: n = "white_terracotta" if h_ < 30 and q[i, j, l] < .5 else "bone_block" if q[i, j, l] < .55 else "calcite" if q[i, j, l] < .85 else "smooth_quartz"
        met(x, y, z, n)
    for sg in (-1, 1):                                                        # les yeux brûlent au fond des orbites
        u, v, y = round(5 * k), round(sg * 11 * k), cy + round(54 * k); x, z = (cx + u, cz + v) if sens == "west" else (cx - v, cz + u) if sens == "north" else (cx + v, cz - u); boule(x, y, z, 3.4 * k, lambda *p: "shroomlight" if rn(p[0] + p[1], p[2]) < .6 else "redstone_block")
