from lib import World, OPP
import math, random
import numpy as np

FULL = lambda t: t if t.endswith(("copper", "mosaic", "prismarine")) else t + "s"  # nom du bloc plein d’une famille
TURN = ["north", "east", "south", "west"]


w = None


class Sub:
    """Repère local tourné : la façade regarde toujours -v."""
    def __init__(self, ox, oy, oz, turn=0):
        self.p, self.t = (ox, oy, oz), turn

    def xz(self, u, v):
        return [(u, v), (-v, u), (-u, -v), (v, -u)][self.t]

    def put(self, u, y, v, name, **p):
        if "facing" in p and p["facing"] in TURN: p["facing"] = TURN[(TURN.index(p["facing"]) + self.t) % 4]
        if self.t % 2 and p.get("axis") in ("x", "z"): p["axis"] = "z" if p["axis"] == "x" else "x"
        x, z = self.xz(u, v)
        w.put(x + self.p[0], y + self.p[1], z + self.p[2], name, **p)

    def get(self, u, y, v):
        x, z = self.xz(u, v)
        return w.name(x + self.p[0], y + self.p[1], z + self.p[2])

    def box(self, u0, y0, v0, u1, y1, v1, name, **p):
        for u in range(min(u0, u1), max(u0, u1) + 1):
            for y in range(y0, y1 + 1):
                for v in range(min(v0, v1), max(v0, v1) + 1): self.put(u, y, v, name, **p)


def lantern(s, u, y, v, chain=1):
    for c in range(chain): s.put(u, y - c, v, "chain", axis="y", waterlogged="false")
    s.put(u, y - chain, v, "ctdmod:palace_lantern", facing="south")


def lion(x, y, z, flip):
    """Lion gardien assis, sur son socle."""
    s = Sub(x, y, z)
    s.box(-1, 1, -1, 1, 1, 2, "chiseled_stone_bricks")
    s.box(-1, 2, 0, 1, 2, 2, "polished_diorite"); s.box(-1, 3, 1, 1, 3, 2, "polished_diorite")
    for u in (-1, 1): s.put(u, 2, -1, "polished_diorite_stairs", facing="south", half="bottom")
    s.box(-1, 4, 0, 1, 5, 1, "diorite"); s.put(0, 4, -1, "polished_diorite_stairs", facing="south", half="top"); s.put(0, 5, -1, "polished_diorite_slab", type="bottom", waterlogged="false")
    for u in (-1, 1): s.put(u, 6, 1, "polished_diorite_slab", type="bottom", waterlogged="false"); s.put(u, 5, -1, "polished_blackstone_button", face="wall", facing="north", powered="false")
    s.put(0, 6, 0, "diorite_slab", type="bottom", waterlogged="false"); s.put(0, 3, 3, "diorite_wall")


def leaf(x, y, z, kindof):
    if w.get(x, y, z) is None: w.put(x, y, z, kindof, persistent="true", distance="7", waterlogged="false")


def cypress(x, y, z, h):
    w.fill(x, y + 1, z, x, y + h - 2, z, "spruce_log", axis="y")
    for c in range(2, h + 1):
        r = 1.9 * math.sin(math.pi * min(1, (c - 1) / (h * .45)) / 2) * min(1, (h + 1 - c) / (h * .55)) ** .7
        for a in range(-2, 3):
            for b in range(-2, 3):
                if a * a + b * b <= r * r + .3: leaf(x + a, y + c, z + b, "spruce_leaves")


def pine(x, y, z, h):
    """Pin de montagne penché, en plateaux."""
    px, pz = x, z; dx, dz = random.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
    for c in range(1, h + 1):
        w.put(px, y + c, pz, "spruce_log", axis="y")
        if c in (h // 2, h * 3 // 4): px += dx; pz += dz; w.put(px, y + c, pz, "spruce_log", axis="y")
        if c >= h // 2 and (c - h // 2) % 3 == 0:
            r = 3.4 - 1.8 * (c - h // 2) / (h / 2); ox, oz = random.choice([(2, 0), (-2, 0), (0, 2), (0, -2)])
            for a in range(-4, 5):
                for b in range(-4, 5):
                    if a * a + b * b <= r * r: leaf(px + a + ox, y + c, pz + b + oz, "spruce_leaves")
                    if a * a + b * b <= (r - 1.5) ** 2: leaf(px + a + ox, y + c + 1, pz + b + oz, "spruce_leaves")
    for a in range(-2, 3):
        for b in range(-2, 3):
            if a * a + b * b <= 5: leaf(px + a, y + h + 1, pz + b, "spruce_leaves")


def great_tree(x, y, z, H, R, rb, leaves, wood, seed, lean=(1, 0), low=4, roots=True):
    """Grand arbre : pied évasé, racines, tronc courbe qui se divise, grosses branches, feuillage en plusieurs masses avec des trous."""
    q = random.Random(seed); C = lambda v: int(math.floor(v + .5))
    def bark(X_, Y_, Z_):                                                   # écorce en bandes verticales torsadées
        if not wood.startswith("cherry"): return wood
        v = math.sin(math.atan2(Z_ - z, X_ - x) * 4 + Y_ * .28 + seed) + .5 * math.sin(X_ * 1.9 + Z_ * 2.3 + Y_ * .7)
        return "cherry_wood" if v < -1.05 else "dark_oak_wood" if v < -.1 else "mangrove_wood"
    def ball(px, py, pz, r):
        n = int(r + 1)
        for a in range(-n, n + 1):
            for c in range(-n, n + 1):
                for b in range(-n, n + 1):
                    X_, Y_, Z_ = C(px) + a, C(py) + c, C(pz) + b
                    if (X_ - px) ** 2 + (Y_ - py) ** 2 + (Z_ - pz) ** 2 <= max(r, .55) ** 2 and Y_ > y and (w.name(X_, Y_, Z_) or "x_leaves").endswith(("_leaves", "grass", "fern", "azalea", "carpet")): w.put(X_, Y_, Z_, bark(X_, Y_, Z_), axis="y")
        if r < .7 and w.get(C(px), C(py), C(pz)) is None: w.put(C(px), C(py), C(pz), bark(C(px), C(py), C(pz)), axis="y")
    def limb(p0, d, up0, up1, L, r0, r1):
        """Branche : part presque à plat puis se redresse ; renvoie ses points."""
        p = list(p0); pts = []; n = int(L * 2.5); wob = q.uniform(-.35, .35)
        for i in range(n + 1):
            t = i / n; e = d + wob * math.sin(t * 3.1); u = up0 + (up1 - up0) * t; k = L / n / math.hypot(1, u)
            p = [p[0] + math.cos(e) * k, p[1] + u * k, p[2] + math.sin(e) * k]; ball(*p, r0 + (r1 - r0) * t); pts.append((tuple(p), e))
        return pts
    fork = H * (.42 if rb > 2 else .5); path = []
    for i in range(int(fork * 3) + 1):                                      # tronc
        c = i / 3; t = c / fork; s_ = math.sin(t * math.pi * .9) * rb * .9 + t * rb * .4
        path.append((x + lean[0] * s_, y + 1 + c, z + lean[1] * s_)); r = rb * (1 - .5 * t) + rb * .6 * math.exp(-c / (rb * .6)); n = int(r + 2)
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                X_, Y_, Z_ = C(path[-1][0]) + a, y + 1 + int(c), C(path[-1][2]) + b; e = math.atan2(b, a); rr = r * (1 + .16 * math.sin(e * 3 + seed) + .1 * math.sin(e * 5 + c * .5))
                if (a + C(path[-1][0]) - path[-1][0]) ** 2 + (b + C(path[-1][2]) - path[-1][2]) ** 2 <= max(rr, .6) ** 2: w.put(X_, Y_, Z_, bark(X_, Y_, Z_), axis="y")
    if roots:                                                               # racines qui plongent dans le sol
        k = 7 if rb > 2 else 4 if rb > 1.2 else 3; e0 = q.random() * 6.28
        for i in range(k):
            e = e0 + i * 6.28 / k + q.uniform(-.3, .3); L = rb * q.uniform(1.1, 2.1) + .8; bend = q.uniform(-.6, .6)
            for j_ in range(int(L * 3) + 1):
                t = j_ / (L * 3); D = rb * .9 + L * t; f = e + bend * t; h = rb * .9 * (1 - t) ** 1.6; X_, Z_ = C(x + math.cos(f) * D), C(z + math.sin(f) * D)
                for yy in range(y, y + 1 + int(h + .45)):
                    if yy > y and (w.name(X_, yy, Z_) or "x_leaves").endswith(("_leaves", "grass", "fern", "azalea", "carpet")) and w.name(X_, y, Z_) in ("grass_block", "moss_block", "dirt", "cherry_wood", "dark_oak_wood", "mangrove_wood", wood) or yy == y and w.name(X_, yy, Z_) in ("grass_block", "moss_block", "dirt"): w.put(X_, yy, Z_, bark(X_, yy, Z_), axis="y")
    tips = []; k = 6 if R > 9 else 5 if R > 5.8 else 4; e0 = q.random() * 6.28
    for i in range(k):                                                      # branches maîtresses, à des hauteurs différentes
        f = .55 + .45 * ((i * 2) % k) / (k - 1); p0 = path[int(f * (len(path) - 1))]; e = e0 + i * 6.28 / k + q.uniform(-.28, .28); L = R * q.uniform(.62, .8)
        pts = limb(p0, e, .35, q.uniform(.55, .95), L, rb * .52, max(.5, rb * .2)); tips.append((pts[-1][0], 1))
        for s_, a0 in ((.5, .75), (.72, -.7)) if R > 5.8 else ((.6, q.choice((.7, -.7))),):
            m, e1 = pts[int(s_ * (len(pts) - 1))]; pts2 = limb(m, e1 + a0, .3, .7, R * q.uniform(.28, .4), max(.5, rb * .28), .5); tips.append((pts2[-1][0], .82))
    top = limb(path[-1], q.random() * 6.28, 1.6, 2.6, H * .3, rb * .5, .5); tips.append((top[-1][0], 1.1)); tips.append((top[len(top) // 2][0], .7))
    for (px, py, pz), k in tips:                                            # masses de feuilles, séparées
        r = R * q.uniform(.27, .34) * k + .5; v = r * .55; n = int(r + 2); cy = py + v * .35
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                e = math.atan2(b, a); rr = r * (1 + .13 * math.sin(3 * e + px) + .1 * math.sin(5 * e + pz)); D = math.hypot(a, b) / rr
                if D > 1: continue
                hi = v * math.sqrt(1 - D * D); lo = hi * .45; drop = q.randint(1, 2 if R < 8 else 3) if .72 < D and leaves.startswith("cherry") and q.random() < .3 else 0
                for c in range(C(cy - lo) - drop, C(cy + hi) + 1):
                    if c > y + low and not (D > .8 and q.random() < .16): leaf(C(px) + a, c, C(pz) + b, leaves)
    return tips


def round_tree(x, y, z, h, r, leaves, log):
    """Arbre rond courant. Les tirages ci-dessous gardent la place des autres plantes du temple."""
    n = [r] + [r * .72] * 5
    for _ in range(5): random.randint(-1, 1)
    random.random()
    for br in n:
        for _ in range((2 * int(br + 1) + 1) ** 3): random.random()
    e = (x * 7 + z * 13) % 628 / 100; rb = 1.7 if r > 5.9 else 1.45 if r > 5 else 1.05
    great_tree(x, y, z, h + r * .9 + 1, r * 1.22, rb, leaves, log.replace("_log", "_wood"), x * 31 + z, (math.cos(e), math.sin(e)), 4 if r > 5 else 3)


def stupa(x, y, z, k):
    w.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, "stone_bricks")
    b = random.choice(["mud_bricks", "stone_bricks", "tuff_bricks"])
    y += 2
    for c in range(k):
        w.fill(x, y, z, x, y + 1, z, b)
        for a, bb, f in ((-1, 0, "east"), (1, 0, "west"), (0, -1, "south"), (0, 1, "north")):
            if c == 0: w.put(x + a, y, z + bb, b); w.put(x + a, y + 1, z + bb, b + "" if False else b)
            w.put(x + a, y + 2, z + bb, b.rstrip("s") + "_stairs", facing=f, half="bottom")
        for a in (-1, 1):
            for bb in (-1, 1): w.put(x + a, y + 2, z + bb, b.rstrip("s") + "_slab", type="bottom", waterlogged="false")
        w.put(x, y + 2, z, b); y += 3 if c == 0 else 2
        if c: w.put(x, y, z, b)
    w.put(x, y, z, b.rstrip("s") + "_wall"); w.put(x, y + 1, z, "lightning_rod", facing="up", powered="false", waterlogged="false")


