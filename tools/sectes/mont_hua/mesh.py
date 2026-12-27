"""Transforme la grille en triangles texturés (modèles du jeu) avec occlusion et lumière, pour l'aperçu."""
import json, sys, math, functools
import numpy as np
from pathlib import Path
from PIL import Image
from lib import is_full
A = Path(__file__).parent / "jar/assets/minecraft"
strip = lambda s: s.split(":")[-1]
D6 = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
TINT = {"cherry_leaves": (1, 1, 1), "azalea_leaves": (1, 1, 1), "grass_block": (.50, .70, .32), "short_grass": (.50, .70, .32), "fern": (.50, .70, .32), "tall_grass": (.5, .7, .32), "oak_leaves": (.42, .62, .25), "spruce_leaves": (.38, .55, .36),
        "dark_oak_leaves": (.36, .55, .22), "jungle_leaves": (.4, .6, .2), "vine": (.42, .62, .25), "birch_leaves": (.50, .65, .33), "water": (.25, .46, .89), "lily_pad": (.13, .50, .19), "mangrove_leaves": (.42, .62, .25), "acacia_leaves": (.5, .6, .25)}
LIGHT = {"lava": 15, "magma_block": 5, "crying_obsidian": 10, "soul_lantern": 10, "soul_campfire": 10, "verdant_froglight": 15, "pearlescent_froglight": 15, "amethyst_cluster": 5, "glow_lichen": 7, "ctdmod:palace_lantern": 15, "cave_vines": 9, "cave_vines_plant": 9, "light": 15, "lantern": 15, "shroomlight": 15, "ochre_froglight": 15, "campfire": 15, "glowstone": 15, "candle": 12, "white_candle": 12, "red_candle": 12, "orange_candle": 12, "yellow_candle": 12, "ctdmod:skull_lantern": 15, "ctdmod:blood_brazier": 15, "ctdmod:soul_brazier": 15, "torch": 14, "wall_torch": 14, "sea_lantern": 15}


@functools.lru_cache(None)
def model(n):
    m = json.loads((A / "models" / (strip(n) + ".json")).read_text())
    if "parent" in m and strip(m["parent"]).startswith("block/"):
        p = model(strip(m["parent"]))
        return dict(elements=m.get("elements", p["elements"]), textures={**p["textures"], **m.get("textures", {})})
    return dict(elements=m.get("elements", []), textures=m.get("textures", {}))


def match(cond, props):
    if "OR" in cond: return any(match(c, props) for c in cond["OR"])
    if "AND" in cond: return all(match(c, props) for c in cond["AND"])
    return all(props.get(k) in str(v).split("|") for k, v in cond.items())


ISSUES = set()


def variants(name, props):
    bs = json.loads((A / "blockstates" / f"{name}.json").read_text())
    pick = lambda v: v[0] if isinstance(v, list) else v
    if "variants" in bs:
        ok = [v for k, v in bs["variants"].items() if all(props.get(c.split("=")[0]) == c.split("=")[1] for c in k.split(",") if c)]
        if not ok:
            ISSUES.add(f"{name} {props}")
            ok = list(bs["variants"].values())[:1]
        return [pick(ok[0])]
    return [pick(p["apply"]) for p in bs["multipart"] if "when" not in p or match(p["when"], props)]


def rot(p, axis, deg, o):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    x, y, z = (p[i] - o[i] for i in range(3))
    if axis == "x": y, z = y * c - z * s, y * s + z * c
    elif axis == "y": x, z = x * c + z * s, -x * s + z * c
    else: x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


TEX = {}


def quads(name, props):
    out = []
    if name in ("water", "bubble_column"):
        t = TEX.setdefault("block/water_still", len(TEX))
        if props.get("level", "0") != "0":
            return [([(p[0][0], 16, p[0][1]), (p[0][0], 0, p[0][1]), (p[1][0], 0, p[1][1]), (p[1][0], 16, p[1][1])], [(0, 0), (0, 16), (16, 16), (16, 0)], t, None, (.62, .78, 1.0))
                    for p in (((0, 1), (16, 1)), ((16, 15), (0, 15)), ((1, 0), (1, 16)), ((15, 16), (15, 0)))]
        return [([(0, 14, 0), (0, 14, 16), (16, 14, 16), (16, 14, 0)], [(0, 0), (0, 16), (16, 16), (16, 0)], t, None, TINT["water"])]
    if name == "lava":
        t = TEX.setdefault("block/lava_still", len(TEX)); h = 16 if props.get("level", "0") != "0" else 14; o = []
        for f, p in {"up": [(0, h, 0), (0, h, 16), (16, h, 16), (16, h, 0)], "north": [(16, h, 0), (16, 0, 0), (0, 0, 0), (0, h, 0)], "south": [(0, h, 16), (0, 0, 16), (16, 0, 16), (16, h, 16)], "west": [(0, h, 0), (0, 0, 0), (0, 0, 16), (0, h, 16)], "east": [(16, h, 16), (16, 0, 16), (16, 0, 0), (16, h, 0)]}.items():
            o.append((p, [(0, 0), (0, 16), (16, 16), (16, 0)], t, D6[f], (1, 1, 1)))
        return o
    if name.startswith("ctdmod:") and "palace" not in name and not name.startswith(("ctdmod:formation_core","ctdmod:formation_flag")): return proxy(name[7:], props)
    for v in variants(name, props):
        m = model(v["model"])
        for e in m["elements"]:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
            geo = {"down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)], "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
                   "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
                   "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)], "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)]}
            duv = {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
                   "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}
            for f, face in e["faces"].items():
                u0, v0, u1, v1 = face.get("uv", duv[f])
                uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
                r = face.get("rotation", 0) // 90
                uv = uv[r:] + uv[:r]
                p = geo[f]
                if "rotation" in e:
                    q = e["rotation"]
                    p = [rot(a, q["axis"], q["angle"], q["origin"]) for a in p]
                cf = face.get("cullface")
                cd = D6[strip(cf) if cf != "bottom" else "down"] if cf else None
                for ax, dg in (("x", -v.get("x", 0)), ("y", -v.get("y", 0))):
                    if dg:
                        p = [rot(a, ax, dg, (8, 8, 8)) for a in p]
                        if cd: cd = tuple(round(c) for c in rot(cd, ax, dg, (0, 0, 0)))
                t = face["texture"]
                while t.startswith("#"):
                    t = m["textures"][t[1:]]
                out.append((p, uv, TEX.setdefault(strip(t), len(TEX)), cd, TINT.get(name, (.5, .7, .32)) if "tintindex" in face else (1, 1, 1)))
    return out


def proxy(n, p):
    """Formes simples pour les blocs du mod, seulement pour l'aperçu."""
    o = []; Y = {"north": 0, "west": 90, "south": 180, "east": 270}
    def bx(a, b, tex, tint=(1, 1, 1), turn=(), uv=16):
        t = TEX.setdefault("block/" + tex, len(TEX)); (x0, y0, z0), (x1, y1, z1) = a, b
        for q in ([(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)], [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
                  [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)], [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)]):
            for ax, dg in turn: q = [rot(v, ax, dg, (8, 8, 8)) for v in q]
            o.append((q, [(0, 0), (0, uv), (uv, uv), (uv, 0)], t, None, tint))
    if n == "cult_banner":
        g = p["size"] == "great"; W, H_ = (40, 176) if g else (24, 96); f = [("y", Y[p["facing"]])]; top = 14 if p["mount"] == "wall" else (15 if g else 9) * 16 - 18; z = 12 if p["mount"] == "wall" else -4
        red = (.62, .08, .10)
        for i in range(W // 8 * 2):
            for j in range(H_ // 8):
                x, y = 8 - W + i * 8, top - 4 - j * 8; m = abs(x + 4 - 8) / W; cy = (j + .5) / (H_ / 8)
                if cy > .8 and m > 1.9 * (1 - cy) + .55: continue
                e = m > .8 or cy < .05; face = .28 < cy < .62 and ((m - .32) ** 2 / .03 + (cy - .42) ** 2 / .002 < 1 or .5 < cy < .56 and m < .4 and i % 2 or (m - .55) ** 2 + ((cy - .32) * 3) ** 2 < .03)
                bx((x, y - 8, z), (x + 8, y, z + 1), "white_wool" if face else "black_wool" if e else "red_wool", (.95, .85, .7) if face else (.8, .8, .8) if e else red, f, 8)
        bx((8 - W - 6, top - 4, z - 1), (8 + W + 6, top + 2, z + 3), "bone_block_side", turn=f); bx((3, top - 6, z - 6), (13, top + 6, z + 2), "bone_block_side", turn=f)
        for k in (-1, 1): bx((8 + k * 9 - 3, top + 2, z - 3), (8 + k * 9 + 3, top + 14, z + 2), "bone_block_side", turn=f)
        if p["mount"] == "mast": bx((5, 0, 5), (11, top + 10, 11), "stripped_crimson_stem", turn=f)
    elif n.endswith("_chain"):
        c = 40 if n[0] == "c" else 20; s = c / 20; t = 3.2 * s; hw = 7 * s; L = 11.5 * s if p["shape"] in "xyz" else 14.5 * s; sh = p["shape"]
        T_ = ([("y", 90)] if p["odd"] == "true" else []) + ({"y": [], "x": [("z", 90)], "z": [("x", 90)], "up_east": [("z", -45)], "up_west": [("z", 45)], "up_south": [("x", 45)], "up_north": [("x", -45)]}[sh])
        for a, b in (((-hw, -L, -t / 2), (-hw + t, L, t / 2)), ((hw - t, -L, -t / 2), (hw, L, t / 2)), ((-hw, L - t, -t / 2), (hw, L, t / 2)), ((-hw, -L, -t / 2), (hw, -L + t, t / 2))): bx([v + 8 for v in a], [v + 8 for v in b], "netherite_block", (.75, .75, .8), T_)
    elif n == "chain_anchor":
        r = 24 if p["size"] == "colossal" else 11; f = [("y", Y[p["facing"]])] if p["facing"] in Y else [("x", 90 if p["facing"] == "up" else -90)]
        bx((8 - r, 8 - r, 11), (8 + r, 8 + r, 16), "netherite_block", (.7, .7, .7), f); bx((8 - r / 2, 8 - r / 2, 5), (8 + r / 2, 8 + r / 2, 11), "polished_blackstone", turn=f)
    elif n.endswith("brazier"):
        bx((5, 0, 5), (11, 8, 11), "netherite_block", (.6, .6, .6)); bx((1, 8, 1), (15, 14, 15), "netherite_block", (.7, .7, .7)); q = "soul_campfire_fire" if n[0] == "s" else "campfire_fire"; bx((2, 14, 7.9), (14, 30, 8.1), q); bx((7.9, 14, 2), (8.1, 30, 14), q)
    elif n == "skull_lantern": bx((4, 3, 4), (12, 11, 12), "bone_block_side"); bx((5, 5, 3.6), (7, 8, 12.4), "shroomlight"); bx((9, 5, 3.6), (11, 8, 12.4), "shroomlight"); bx((7.5, 11, 7.5), (8.5, 16, 8.5), "netherite_block")
    elif n == "hanging_cage":
        for x in (1, 7.5, 14):
            for z in (1, 7.5, 14): bx((x, -8, z), (x + 1.2, 12, z + 1.2), "netherite_block") if (x, z) != (7.5, 7.5) else None
        for y in (-8, 11): bx((1, y, 1), (15.2, y + 1.5, 15.2), "netherite_block")
    elif n in ("meditation_cushion", "prayer_cushion"): bx((2, 0, 2), (14, 3, 14), "red_wool")
    elif n in ("floor_lamp",): bx((7, 0, 7), (9, 14, 9), "dark_oak_planks"); bx((4, 12, 4), (12, 22, 12), "shroomlight")
    elif n in ("scroll_rack", "herb_rack", "pill_shelf", "sword_rack", "smith_rack", "folding_screen", "ink_scroll"): bx((0, 0, 9), (16, 16, 16), "dark_oak_planks", turn=[("y", Y.get(p.get("facing"), 0))])
    elif n in ("tea_table", "guqin_table", "formation_table", "spirit_anvil", "quenching_trough", "forge_hearth", "bronze_cauldron", "incense_burner", "penjing", "lotus_vase", "war_drum", "ancestor_tablet"): bx((2, 0, 2), (14, 11, 14), "copper_block" if n in ("bronze_cauldron", "incense_burner") else "dark_oak_planks")
    else: bx((2, 2, 11), (14, 14, 16), "nether_wart_block", turn=[("y", Y.get(p.get("facing"), 0))])
    return o


def spread(src, opaque, n=15):
    l = src.astype(np.int8)
    for _ in range(n):
        m = l.copy()
        for ax in range(3):
            for s in (1, -1):
                r = np.roll(l, s, ax)
                idx = [slice(None)] * 3; idx[ax] = 0 if s == 1 else -1; r[tuple(idx)] = 0
                np.maximum(m, r - 1, out=m)
        m[opaque] = src[opaque]
        if (m == l).all(): break
        l = m
    return l


def build(w, out):
    a, pal = w.a, w.palette
    full = np.array([bool(p) and is_full(p[0], dict(p[1])) for p in pal])
    op = full[a]
    see = np.array([bool(p) and p[0].endswith("_leaves") for p in pal])
    dim = op | see[a]
    sky = np.where(np.cumsum(dim[:, ::-1], 1)[:, ::-1] == 0, 15, 0)
    sky = spread(sky, op)
    lv = np.array([LIGHT.get(p[0], 0) if p and dict(p[1]).get("lit", "true") != "false" else 0 for p in pal])
    blk = spread(lv[a], op)
    pad = lambda q, v: np.pad(q, 1, constant_values=v)
    O, S, B = pad(op, False), pad(sky, 15), pad(blk, 0)
    LV = pad(np.array([bool(p) and p[0] == "lava" for p in pal])[a], False)
    P, U, C, L, I = [], [], [], [], []
    base = 0
    still = np.array([bool(p) and p[0] == "water" and dict(p[1]).get("level") == "0" for p in pal]); wat = still[a]; dry = None
    for i in sorted(np.unique(a), key=lambda i: bool(still[i])):
        if not i: continue
        name, props = pal[i]
        sel = a == i
        if still[i]: sel[:, :-1] &= ~wat[:, 1:]; dry = sum(map(len, I)) if dry is None else dry
        xyz = np.stack(np.nonzero(sel), 1)
        if not len(xyz): continue
        for p, uv, t, cd, tint in quads(name, dict(props)):
            pos = xyz
            if cd:
                n = pos + 1 + np.array(cd)
                pos = pos[~(O[n[:, 0], n[:, 1], n[:, 2]] | (LV[n[:, 0], n[:, 1], n[:, 2]] if name == "lava" else False))]
                if see[i]:
                    pass
            if not len(pos): continue
            p = np.array(p, float) / 16
            nrm = np.cross(p[1] - p[0], p[2] - p[0]); nrm /= np.linalg.norm(nrm) or 1
            k = len(pos)
            P.append((pos[:, None] + p[None]).reshape(-1, 3))
            tx, ty = t % 32, t // 32
            e = .02
            u = np.array([((tx * 16 + min(max(x, e), 16 - e)) / 512, (ty * 16 + min(max(y, e), 16 - e)) / 512) for x, y in uv])
            U.append(np.tile(u, (k, 1)))
            # occlusion et lumière prises juste devant la face, autour de chaque sommet
            ao, sk, bl = [], [], []
            big = int(np.argmax(abs(nrm)))
            ax = [q for q in range(3) if q != big]
            for vtx in p:
                occ = 0; s = 0; b = 0; cnt = 0
                for da in (-.5, .5):
                    for db in (-.5, .5):
                        off = vtx + nrm * .3
                        off = off.copy(); off[ax[0]] += da * .9; off[ax[1]] += db * .9
                        c = np.floor(pos + off + 1e-6).astype(int) + 1
                        c = np.clip(c, 0, np.array(O.shape) - 1)
                        o = O[c[:, 0], c[:, 1], c[:, 2]]
                        occ = occ + o; s = s + np.where(o, 0, S[c[:, 0], c[:, 1], c[:, 2]]); b = b + np.where(o, 0, B[c[:, 0], c[:, 1], c[:, 2]]); cnt = cnt + ~o
                cnt = np.maximum(cnt, 1)
                ao.append(1 - .2 * np.minimum(occ, 3)); sk.append(s / cnt / 15); bl.append(b / cnt / 15)
            ao = np.stack(ao, 1).reshape(-1); sk = np.stack(sk, 1).reshape(-1); bl = np.stack(bl, 1).reshape(-1)
            C.append(np.tile(tint, (4 * k, 1)))
            L.append(np.stack([ao, sk, np.maximum(bl, lv[i] / 15 * 1.0)], 1))
            q = base + np.arange(k)[:, None] * 4
            I.append(np.concatenate([q + [[0, 1, 2]], q + [[0, 2, 3]]], 1).reshape(-1))
            base += 4 * k
    P = np.concatenate(P) + w.o; U = np.concatenate(U); C = np.concatenate(C); L = np.concatenate(L); I = np.concatenate(I)
    atlas = Image.new("RGBA", (512, 512))
    for t, n in TEX.items():
        im = Image.open(A / "textures" / f"{t}.png").convert("RGBA"); im = im.resize((16, 16), Image.NEAREST) if im.width == im.height != 16 else im.crop((0, 0, 16, 16))
        atlas.paste(im, (n % 32 * 16, n // 32 * 16))
    out = Path(out); out.mkdir(exist_ok=True)
    atlas.save(out / "atlas.png")
    with open(out / "mesh.bin", "wb") as f:
        f.write(np.array([len(P), len(I), len(I) if dry is None else dry, 0], "<u4").tobytes())
        f.write(P.astype("<f4").tobytes()); f.write(U.astype("<f4").tobytes())
        f.write(np.concatenate([C, L], 1).astype("<f4").tobytes()); f.write(I.astype("<u4").tobytes())
    print("sommets", len(P), "textures", len(TEX), "états inconnus", sorted(ISSUES)[:20])
