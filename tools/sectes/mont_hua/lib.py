"""Petite boîte à outils pour dessiner des bâtiments Minecraft dans une grille, puis les enregistrer en structures."""
import gzip, struct
import numpy as np
from pathlib import Path

DATA_VERSION = 3955  # 1.21.1
DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
OPP = {"north": "south", "south": "north", "west": "east", "east": "west"}
CCW = {"north": "west", "west": "south", "south": "east", "east": "north"}


class World:
    def __init__(self, x0, y0, z0, x1, y1, z1):
        self.o = (x0, y0, z0)
        self.a = np.zeros((x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1), np.uint16)
        self.palette, self.index = [None], {None: 0}

    def id(self, name, props=()):
        k = (name, tuple(sorted(props)))
        if k not in self.index:
            self.index[k] = len(self.palette)
            self.palette.append(k)
        return self.index[k]

    def _in(self, x, y, z):
        p = (x - self.o[0], y - self.o[1], z - self.o[2])
        return p if all(0 <= c < s for c, s in zip(p, self.a.shape)) else None

    def put(self, x, y, z, name, **props):
        p = self._in(x, y, z)
        if p:
            self.a[p] = self.id(name, props.items()) if name else 0

    def get(self, x, y, z):
        p = self._in(x, y, z)
        return self.palette[self.a[p]] if p else None

    def name(self, x, y, z):
        b = self.get(x, y, z)
        return b[0] if b else None

    def fill(self, x0, y0, z0, x1, y1, z1, name, **props):
        lo = [max(0, min(a, b) - o) for a, b, o in zip((x0, y0, z0), (x1, y1, z1), self.o)]
        hi = [max(0, max(a, b) - o + 1) for a, b, o in zip((x0, y0, z0), (x1, y1, z1), self.o)]
        self.a[lo[0]:hi[0], lo[1]:hi[1], lo[2]:hi[2]] = self.id(name, props.items()) if name else 0

    # Raccords des escaliers, barrières, murets et vitres, calculés à la fin comme le ferait le jeu
    def connect(self):
        solid = np.array([bool(p) and is_full(p[0], dict(p[1])) for p in self.palette])
        out = self.a.copy()
        kinds = [None] + [kind(p[0]) for p in self.palette[1:]]
        want = np.isin(self.a, [i for i, k in enumerate(kinds) if k])
        for x, y, z in zip(*(c.tolist() for c in np.nonzero(want))):
            i = self.a[x, y, z]
            name, props = self.palette[i]
            props, k = dict(props), kinds[i]

            def at(dx, dz, dy=0):
                a, b, c = x + dx, y + dy, z + dz
                if 0 <= a < self.a.shape[0] and 0 <= b < self.a.shape[1] and 0 <= c < self.a.shape[2]:
                    return self.a[a, b, c]
                return 0
            if k == "stairs":
                props.update(half=props.get("half", "bottom"), waterlogged="false", shape="straight")
                f = props["facing"]

                def st(d):
                    j = at(*DIRS[d])
                    if kinds[j] == "stairs":
                        q = dict(self.palette[j][1])
                        return q["facing"], q.get("half", "bottom")
                    return None

                def can(d):
                    return st(d) != (f, props["half"])
                perp = lambda a, b: (a in ("north", "south")) != (b in ("north", "south"))
                s = st(f)
                if s and s[1] == props["half"] and perp(s[0], f) and can(OPP[s[0]]):
                    props["shape"] = "outer_left" if s[0] == CCW[f] else "outer_right"
                else:
                    s = st(OPP[f])
                    if s and s[1] == props["half"] and perp(s[0], f) and can(s[0]):
                        props["shape"] = "inner_left" if s[0] == CCW[f] else "inner_right"
            else:
                for d, (dx, dz) in DIRS.items():
                    j = at(dx, dz)
                    c = kinds[j] == k or solid[j] or (k == "wall" and kinds[j] == "pane") or (k == "pane" and kinds[j] == "wall")
                    props[d] = ("low" if c else "none") if k == "wall" else str(bool(c)).lower()
                if k == "wall":
                    line = (props["north"] == props["south"] == "low" and props["east"] == props["west"] == "none") or \
                           (props["east"] == props["west"] == "low" and props["north"] == props["south"] == "none")
                    props["up"] = "false" if line and not at(0, 0, 1) else "true"
                props["waterlogged"] = "false"
            out[x, y, z] = self.id(name, props.items())
        self.a = out

    def save(self, folder, namespace, prefix, step=48, data=None):
        """Découpe en morceaux de 48 blocs et renvoie [(nom, position)]."""
        folder = Path(folder)
        folder.mkdir(parents=True, exist_ok=True)
        parts = []
        for i in range(0, self.a.shape[0], step):
            for j in range(0, self.a.shape[1], step):
                for k in range(0, self.a.shape[2], step):
                    c = self.a[i:i + step, j:j + step, k:k + step]
                    if not c.any():
                        continue
                    n = f"{prefix}_{i // step}_{j // step}_{k // step}"
                    write_nbt(folder / f"{n}.nbt", c, self.palette, {(x - self.o[0] - i, y - self.o[1] - j, z - self.o[2] - k): v for (x, y, z), v in (data or {}).items()})
                    parts.append((f"{namespace}:{n}", (i + self.o[0], j + self.o[1], k + self.o[2])))
        return parts


def kind(name):
    if name.endswith("_stairs"): return "stairs"
    if name.endswith("_wall"): return "wall"
    if name.endswith(("_fence", "_balustrade")): return "fence"
    if name.endswith(("_pane", "_lattice")) or name == "iron_bars": return "pane"


NOT_FULL = ("_slab", "_stairs", "_wall", "_fence", "_pane", "_leaves", "_trapdoor", "_door", "_carpet", "_candle", "candle", "lantern",
            "chain", "_button", "bars", "campfire", "short_grass", "fern", "azalea", "flower", "tulip", "daisy", "bell", "lightning_rod",
            "lily_pad", "water", "lava", "fungus", "sprouts", "amethyst_cluster", "amethyst_bud", "vine", "lichen", "_pot", "potted_", "torch", "bamboo", "_rod", "_gate", "_banner", "dripstone", "scaffolding", "poppy", "_roots", "moss_carpet", "peony", "pink_petals", "light", "cave_vines", "cave_vines_plant", "bubble_column", "ladder", "azure_bluet", "allium", "lily_of_the_valley", "anvil", "grindstone")


def is_full(name, props):
    if name.startswith("ctdmod:"): return "formation" in name or name.endswith(("_plaster", "_planks", "_roof_tiles", "_beam"))
    if name.endswith("_slab"):
        return props.get("type") == "double"
    return not any(name.endswith(s) or name.startswith(s) for s in NOT_FULL)


def _t(s):
    b = s.encode(); return struct.pack(">H", len(b)) + b


def tag(v):
    """Valeur Python -> (type, octets) NBT. bool = octet, int = entier, tuple ("long", n) = long, float = simple, ndarray = tableau d'entiers."""
    if isinstance(v, bool): return b"\x01", struct.pack(">b", v)
    if isinstance(v, int): return b"\x03", struct.pack(">i", v)
    if isinstance(v, float): return b"\x05", struct.pack(">f", v)
    if isinstance(v, np.ndarray): return b"\x0b", struct.pack(">i", len(v)) + v.astype(">i4").tobytes()
    if isinstance(v, str): return b"\x08", _t(v)
    if isinstance(v, tuple): return b"\x04", struct.pack(">q", v[1])
    if isinstance(v, dict): return b"\x0a", b"".join(tag(q)[0] + _t(k) + tag(q)[1] for k, q in v.items()) + b"\0"
    return b"\x09", (tag(v[0])[0] if v else b"\0") + struct.pack(">i", len(v)) + b"".join(tag(q)[1] for q in v)


def write_nbt(path, c, palette, data=None):
    used = [int(i) for i in np.unique(c) if i]
    loc = {g: n for n, g in enumerate(used)}
    pal = b""
    for g in used:
        name, props = palette[g]
        e = b"\x08" + _t("Name") + _t(name if ":" in name else "minecraft:" + name)
        if props:
            e += b"\x0a" + _t("Properties") + b"".join(b"\x08" + _t(k) + _t(str(v)) for k, v in props) + b"\0"
        pal += e + b"\0"
    xs, ys, zs = np.nonzero(c)
    order = np.lexsort((zs, xs, ys))
    head_p, head_s = b"\x09" + _t("pos") + b"\x03" + struct.pack(">i", 3), b"\x03" + _t("state")
    out = bytearray()
    for n in order.tolist():
        x, y, z = int(xs[n]), int(ys[n]), int(zs[n])
        out += head_p + struct.pack(">iii", x, y, z) + head_s + struct.pack(">i", loc[int(c[x, y, z])]) + (b"\x0a" + _t("nbt") + tag(data[x, y, z])[1] if data and (x, y, z) in data else b"") + b"\0"
    ints = lambda v: b"\x03" + struct.pack(">i", len(v)) + struct.pack(f">{len(v)}i", *v)
    root = b"\x0a" + _t("") + b"\x03" + _t("DataVersion") + struct.pack(">i", DATA_VERSION) + b"\x09" + _t("size") + ints(c.shape) \
        + b"\x09" + _t("palette") + b"\x0a" + struct.pack(">i", len(used)) + pal \
        + b"\x09" + _t("blocks") + b"\x0a" + struct.pack(">i", len(order)) + bytes(out) \
        + b"\x09" + _t("entities") + b"\x00" + struct.pack(">i", 0) + b"\0"
    path.write_bytes(gzip.compress(root, 6, mtime=0))
