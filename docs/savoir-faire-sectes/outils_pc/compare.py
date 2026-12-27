"""Lecture seule : compare les structures du datapack à une copie des .mca."""
import gzip, io, re, struct, sys, time, zipfile, zlib
from collections import Counter, defaultdict
from multiprocessing import Pool
from pathlib import Path
FMT = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}; FMT = {k: struct.Struct(v) for k, v in FMT.items()}
H = struct.Struct(">H"); I = struct.Struct(">i")
def nbt(b):
    def r(t, p):
        if t < 7: s = FMT[t]; return s.unpack_from(b, p)[0], p + s.size
        if t == 8: n = H.unpack_from(b, p)[0]; return b[p + 2:p + 2 + n].decode("utf-8", "replace"), p + 2 + n
        if t == 9:
            k = b[p]; n = I.unpack_from(b, p + 1)[0]; p += 5
            if k == 3: return struct.unpack_from(f">{n}i", b, p), p + 4 * n
            o = []
            for _ in range(n): v, p = r(k, p); o.append(v)
            return o, p
        if t == 10:
            o = {}
            while (k := b[p]):
                n = H.unpack_from(b, p + 1)[0]; q = p + 3 + n; o[b[p + 3:q].decode()], p = r(k, q)
            return o, p + 1
        n = I.unpack_from(b, p)[0]; c, w = {7: ("b", 1), 11: ("i", 4), 12: ("Q", 8)}[t]
        return struct.unpack_from(f">{n}{c}", b, p + 4), p + 4 + n * w
    return r(10, 3 + H.unpack_from(b, 1)[0])[0]
def st(e): return e["Name"], tuple(sorted(e.get("Properties", {}).items()))
def chunk(d, cx, cz, cache):
    f = d / f"r.{cx >> 5}.{cz >> 5}.mca"
    if f not in cache: cache[f] = f.read_bytes() if f.exists() else b""
    b = cache[f]; h = 4 * ((cx & 31) + 32 * (cz & 31))
    if len(b) < 8192 or not (o := int.from_bytes(b[h:h + 3], "big") * 4096): return None
    n, c = I.unpack_from(b, o)[0], b[o + 4]; raw = b[o + 5:o + 4 + n]
    if c not in (1, 2, 3): return None
    c = nbt({1: gzip.decompress, 2: zlib.decompress, 3: bytes}[c](raw)); S = {}
    for s in c["sections"]:
        if "block_states" not in s: continue
        q = s["block_states"]; pal = [st(x) for x in q["palette"]]; a = q.get("data")
        if not a: S[s["Y"]] = (pal, None, 0, 0); continue
        w = max(4, (len(pal) - 1).bit_length()); S[s["Y"]] = (pal, a, w, 64 // w)
    return S
def lot(a):
    pack, d, pieces = a; d = Path(d); z = zipfile.ZipFile(pack); want = {}; posed = 0; cache = {}
    for name, x, y, zz in pieces:
        t = nbt(gzip.decompress(z.read(f"data/catalogue/structure/{name}.nbt")))
        pal = [st(e) for e in (t.get("palette") or t["palettes"][0])]; posed += len(t["blocks"])
        for q in t["blocks"]: i, j, k = q["pos"]; want[x + i, y + j, zz + k] = pal[q["state"]]
    ch = {}; miss = set(); nom = []; prop = []; n = air = 0
    for (x, y, zz), w in want.items():
        c = (x >> 4, zz >> 4)
        if c not in ch: ch[c] = chunk(d, *c, cache)
        S = ch[c]
        if S is None: miss.add(c); continue
        n += 1; air += w[0] == "minecraft:air"; s = S.get(y >> 4)
        if s is None: g = ("minecraft:air", ())
        elif s[1] is None: g = s[0][0]
        else: i = (y & 15) << 8 | (zz & 15) << 4 | x & 15; g = s[0][s[1][i // s[3]] >> (i % s[3]) * s[2] & (1 << s[2]) - 1]
        if g != w: (nom if g[0] != w[0] else prop).append(((x, y, zz), w, g))
    return len(pieces), posed, n, air, sorted(miss), nom, prop
if __name__ == "__main__":
    t0 = time.time(); pack, d = sys.argv[1:3]; z = zipfile.ZipFile(pack); g = defaultdict(list); autres = Counter()
    es = sorted((x for x in z.namelist() if re.search(r"/e\d+\.mcfunction$", x)), key=lambda x: int(re.search(r"e(\d+)\.", x)[1]))
    for e in es:
        for l in z.read(e).decode().splitlines():
            if m := re.fullmatch(r"place template catalogue:(\S+) (-?\d+) (-?\d+) (-?\d+)", l): g[int(m[2])].append((m[1], *map(int, m.groups()[1:])))
            elif l: autres[l.split()[0]] += 1
    print(len(es), "fonctions ; autres commandes", dict(autres))
    tot = sum(map(len, g.values())); nb = sum("/structure/" in x and x.endswith(".nbt") for x in z.namelist())
    # shortcut: tous les morceaux d'une même colonne x doivent partager le même x d'origine
    with Pool(4) as p: R = p.map(lot, [(pack, d, v) for v in g.values()], 1)
    print("morceaux", tot, "/ fichiers nbt", nb, "; blocs dans les morceaux", sum(r[1] for r in R))
    n = sum(r[2] for r in R); miss = [c for r in R for c in r[4]]
    print("positions comparées", n, "dont air attendu", sum(r[3] for r in R), "; chunks absents", len(miss), miss[:8])
    for titre, k in (("NOM différent", 5), ("PROPRIÉTÉS seules différentes", 6)):
        L = [x for r in R for x in r[k]]; c = defaultdict(list); C = Counter()
        for q, w, h in L:
            if k == 5: key = f"{w[0]} -> {h[0]}"
            else: a, b = dict(w[1]), dict(h[1]); key = w[0] + " " + ",".join(f"{i}:{a.get(i)}->{b.get(i)}" for i in sorted(a.keys() | b.keys()) if a.get(i) != b.get(i))
            c[key].append(q); C[q[0] >> 4, q[2] >> 4] += 1
        print(f"\n== {titre} : {len(L)}, {len(c)} types, {len(C)} chunks ; plus touchés {C.most_common(4)}")
        for key, v in sorted(c.items(), key=lambda x: -len(x[1]))[:40]: print(len(v), key, v[:3])
    print("durée", round(time.time() - t0), "s")
