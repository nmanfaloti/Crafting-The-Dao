"""What the buildings of the murim are drawn with: walls, roofs, furniture. x grows to the right, z towards the street."""
import random

DIRS = {"N": (0, -1), "S": (0, 1), "W": (-1, 0), "E": (1, 0)}
NAMES = {"N": "north", "S": "south", "W": "west", "E": "east"}
BACK = {"N": "S", "S": "N", "W": "E", "E": "W"}
GENTLE = 4  # rows of gentle tiles above the eave, before the steep ones
MOD = {"white_plaster", "ochre_plaster", "framed_white_plaster", "framed_ochre_plaster", "rammed_earth", "painted_beam",
       "square_lattice", "diamond_lattice", "court_lattice", "lattice_door", "stone_lantern", "red_paper_lantern", "lantern_string",
       "zen_sand", "zen_gravel", "tatami", "loom", "brick_stove", "bowls", "steamer_baskets", "teapot", "wine_cups", "hanging_food",
       "rice_sacks", "abacus", "wine_jar", "books", "go_board", "pipa", "dance_drum", "jewel_stand", "fabric_rolls", "merchant_scale",
       "wooden_dummy", "balance_post", "punching_bag", "floor_mattress", "red_cushion", "blue_cushion", "paper_parasol", "red_parasol",
       "herb_stall", "alchemy_cauldron", "drying_rack", "mortar", "sword_rack", "folding_screen", "ink_scroll", "tea_table", "guqin_table",
       "penjing", "floor_lamp", "incense_burner", "herb_rack", "apothecary_cabinet", "scroll_rack", "pill_shelf", "war_drum",
       "smith_rack", "great_bellows", "fruit_offering", "lotus_vase", "prayer_cushion", "ancestor_tablet", "arhat_statue", "cooking_pot", "hot_spring_stone", "meditation_cushion"}
TALL = ("_armchair", "_wardrobe", "_clothes_rack", "_display_case", "_gong", "_parasol", "wooden_dummy", "pipa")
STORES = {"_trunk": "house", "_wardrobe": "house", "_dresser": "house", "_counter": "kitchen", "wine_jar": "cellar"}
BEDS = ("_canopy_bed", "floor_mattress")
WALLS = ("_plaster", "rammed_earth", "bricks", "andesite", "cobblestone", "_mud", "sandstone", "bamboo_planks", "bamboo_mosaic")
# Furniture never takes their place
SOLID = (*WALLS, *BEDS, "_pillar", "_lattice", "lattice_door")


def full(name):
    if ":" in name:
        return name
    return ("ctdmod:" if name in MOD or name.startswith(("murim_", "red_lacquer_", "gray_", "brown_", "snowy_")) and name not in
            ("brown_wool", "gray_wool") or name.endswith(("_sign", "_awning", "_canvas", "_banner")) else "minecraft:") + name


class Site:
    def __init__(self, seed=0):
        # loot: what the furniture is filled with, when it is not that of a house
        self.b, self.roofs, self.r, self.loot = {}, [], random.Random(seed), None
        self.clashes = []

    def put(self, x, y, z, name, **props):
        if name is None:
            self.b.pop((x, y, z), None)
        else:
            self.b[x, y, z] = (full(name), {k: str(v).lower() for k, v in props.items()})

    def fill(self, x0, y0, z0, x1, y1, z1, name, **props):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(y0, y1 + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.put(x, y, z, name, **props)

    # ground

    def base(self, x0, z0, x1, z1, y=0, floor="murim_planks", rim=1):
        for x in range(x0 - rim, x1 + rim + 1):
            for z in range(z0 - rim, z1 + rim + 1):
                if x0 <= x <= x1 and z0 <= z <= z1:
                    self.put(x, y, z, floor)
                elif (x, y, z) not in self.b:
                    self.put(x, y, z, self.r.choice(["stone_bricks"] * 3 + ["andesite", "polished_andesite"]))

    def steps(self, x0, x1, z, side="S", y=0):
        for x in range(x0, x1 + 1):
            p = (x, y, z) if side in "NS" else (z, y, x)
            self.put(*p, "stone_brick_stairs", facing=NAMES[BACK[side]])

    # walls

    def walls(self, x0, z0, x1, z1, y0, y1, wood="murim", wall="white_plaster", every=3, beam=None, sill=None):
        """Posts from y0 to y1 - 1, with walls between them, under a beam at y1."""
        beam = beam or wood + "_beam"
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                ex, ez = x in (x0, x1), z in (z0, z1)
                if not (ex or ez):
                    continue
                self.put(x, y1, z, beam, axis="x" if ez else "z")
                post = ex and ez or ez and (x - x0) % every == 0 and x1 - x > 1 or ex and (z - z0) % every == 0 and z1 - z > 1
                for y in range(y0, y1):
                    if post:
                        self.put(x, y, z, wood + "_pillar", axis="y")
                    else:
                        self.put(x, y, z, sill if sill and y == y0 else wall)

    def door(self, x, z, side="S", double=True, y=1):
        """side: of the house it is on. A double one goes from x to x + 1 (z to z + 1 on the sides)."""
        for i in range(2 if double else 1):
            p = (x + i, z) if side in "NS" else (x, z + i)
            left = (i == 0) == (side in "SW") if double else True
            for h in range(2):
                self.put(p[0], y + h, p[1], "lattice_door", facing=NAMES[BACK[side]], half=("lower", "upper")[h], hinge="left" if left else "right")
        return self

    def window(self, a0, a1, at, side="S", kind="square", y0=2, y1=3):
        for a in range(a0, a1 + 1):
            for y in range(y0, y1 + 1):
                self.put(*((a, y, at) if side in "NS" else (at, y, a)), kind + "_lattice")

    def flight(self, x, z, dx, low, high, wood="murim"):
        """Stairs along x from one floor to the next, open under them."""
        up = "east" if dx > 0 else "west"
        for k in range(1, high - low + 1):
            a = x + dx * (k - 1)
            self.put(a, low + k, z, wood + "_stairs", facing=up)
            if 1 < k < high - low:
                self.put(a, high, z, None)

    def sills(self):
        """A window cuts the post it is put on: the wall goes on under it."""
        name = lambda p: self.b.get(p, ("",))[0]
        for x, y, z in [p for p in self.b if name(p).endswith("_pillar") and name((p[0], p[1] + 1, p[2])).endswith("_lattice")]:
            while name((x, y, z)).endswith("_pillar"):
                beside = [(x + a, y, z + c) for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                walls = sorted((p for p in beside if name(p).endswith(WALLS)), key=lambda p: not name((p[0], p[1] + 1, p[2])).endswith("_lattice"))
                if not walls:
                    break
                self.b[x, y, z] = self.b[walls[0]]
                y -= 1

    def lintels(self):
        """No post stands on a door: the wall goes on over it."""
        name = lambda p: self.b.get(p, ("",))[0]
        for x, y, z in [p for p in self.b if name(p).endswith("lattice_door")]:
            y += 1
            while name((x, y, z)).endswith("_pillar"):
                walls = [p for p in ((x + a, y, z + c) for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))) if name(p).endswith(WALLS)]
                if not walls:
                    break
                self.b[x, y, z] = self.b[walls[0]]
                y += 1

    # roofs

    def roof(self, x0, z0, x1, z1, y, axis="x", over=(2, 2), side=1, hip=0, wood="murim", wall="white_plaster", great=False, tiles="gray", ends=True):
        """Over the walls of this rectangle, whose top is under y. over: past them, at the low and at the high coordinate of the slopes.
        hip: rows that also turn around the ends, 0 for a plain gable."""
        self.roofs.append((x0, z0, x1, z1, y, axis, over, side, hip, wood, wall, great, tiles, ends))

    @staticmethod
    def height(n):
        """Of the tiles of row n, where they end, in halves of blocks above the walls."""
        return 0 if n == 0 else n if n <= GENTLE else GENTLE + 2 * (n - GENTLE)

    def tile(self):
        """Puts all the roofs at once: where two meet, the higher one is kept, which makes the valleys."""
        cells = {}
        for r in self.roofs:
            x0, z0, x1, z1, y, axis, over, side, hip, wood, wall, great, tiles, ends = r
            ax = axis == "x"
            ex, ez = ((side, side), over) if ax else (over, (side, side))
            X0, X1, Z0, Z1 = x0 - ex[0], x1 + ex[1], z0 - ez[0], z1 + ez[1]
            across = (Z1 - Z0) if ax else (X1 - X0)
            assert across % 2 == 0, ("no middle row", r)
            c = across // 2
            for x in range(X0, X1 + 1):
                for z in range(Z0, Z1 + 1):
                    lo, hi = (z - Z0, Z1 - z) if ax else (x - X0, X1 - x)
                    el, eh = (x - X0, X1 - x) if ax else (z - Z0, Z1 - z)
                    n, face = (lo, "S" if ax else "E") if lo <= hi else (hi, "N" if ax else "W")
                    e = min(el, eh)
                    if e < hip and e < n:
                        n, face = e, ("E" if ax else "S") if el <= eh else ("W" if ax else "N")
                    ridge = n == c
                    inside = x0 <= x <= x1 and z0 <= z <= z1
                    rim = inside and (x in (x0, x1) or z in (z0, z1))
                    gable = hip and n > hip and e in (hip, hip + 1)
                    top = 2 * y + (self.height(n) if not ridge else self.height(n - 1) + 1)
                    old = cells.get((x, z))
                    if old and old[0] >= top:
                        if inside and not old[1]["inside"]:
                            old[1].update(inside=True, y=min(y, old[1]["y"]))
                        continue
                    end = ridge and e == (hip if hip else 0) and ends
                    cells[x, z] = (top, dict(n=n, face=face, ridge=ridge, end=end, ax=ax, first=el < eh, inside=inside or bool(old and old[1]["inside"]),
                                             rim=rim or gable, y=min(y, old[1]["y"]) if old and old[1]["inside"] else y, base=y, c=c, wood=wood, wall=wall, great=great, tiles=tiles))
        for (x, z), (_, k) in cells.items():
            n, y, t = k["n"], k["base"], k["tiles"]
            if k["ridge"]:
                h = self.height(n - 1)
                at = y + h // 2
                if k["end"]:
                    self.put(x, at, z, t + "_roof_ridge_end", facing=NAMES[("W" if k["first"] else "E") if k["ax"] else ("N" if k["first"] else "S")])
                else:
                    self.put(x, at, z, t + "_roof_ridge", axis="x" if k["ax"] else "z")
                if at > y or k["inside"]:
                    self.put(x, at - 1, z, t + "_roof_tiles", facing="north" if k["ax"] else "west")
                at -= 1
            elif n == 0:
                at = y - 1
                self.put(x, at, z, t + ("_great" if k["great"] else "") + "_roof_eave", facing=NAMES[k["face"]], half="top")
            elif n <= GENTLE:
                at = y + (n - 1) // 2
                self.put(x, at, z, t + "_gentle_roof_slope", facing=NAMES[k["face"]], half="bottom" if n % 2 else "top")
            else:
                at = y + GENTLE // 2 + n - GENTLE - 1
                self.put(x, at, z, t + "_roof_slope", facing=NAMES[k["face"]], half="bottom")
            if k["inside"]:
                for h in range(k["y"], at):
                    self.put(x, h, z, k["wall"] if k["rim"] else k["wood"] + "_planks")
            elif k["rim"]:
                for h in range(at - 1, y, -1):
                    self.put(x, h, z, k["wall"])
        self.roofs = []

    def mark(self, x, y, z, what):
        """Who lives there: a villager, a rank of the sect, or an animal by its id. See BuildingPiece#handleDataMarker."""
        self.b[x, y, z] = ("minecraft:structure_block", {"mode": "data"}, {"id": "minecraft:structure_block", "mode": "DATA", "metadata": what})

    # what is put in and around

    def lamp(self, x, y, z):
        self.put(x, y, z, "red_paper_lantern", hanging=True)

    def arm(self, x, y, z, side="S", wood="murim", lamp=True):
        """The end of a beam that goes out under the eave, and its lantern."""
        self.put(x, y, z, wood + "_beam", axis="z" if side in "NS" else "x")
        if lamp:
            self.lamp(x, y - 1, z)

    def item(self, spec):
        """'name x y z side': furniture, whole. side: the one it looks to."""
        name, x, y, z, *side = spec.split()
        x, y, z, side = int(x), int(y), int(z), side[0] if side else "S"
        f = NAMES[side]
        self.clash(name, (x, y, z))
        if name.endswith(BEDS):
            # side: where the feet are
            dx, dz = DIRS[BACK[side]]
            self.put(x, y, z, name, facing=NAMES[BACK[side]], part="foot")
            self.clash(name, (x + dx, y, z + dz))
            self.put(x + dx, y, z + dz, name, facing=NAMES[BACK[side]], part="head")
        elif name.endswith(TALL):
            self.put(x, y, z, name, facing=f, half="lower")
            self.put(x, y + 1, z, name, facing=f, half="upper")
        elif name in ("lantern", "red_paper_lantern", "stone_lantern"):
            self.put(x, y, z, name, **({"lit": True} if name == "stone_lantern" else {"hanging": False}))
        else:
            self.put(x, y, z, name, facing=f)
        for kind, table in STORES.items():
            if name.endswith(kind):
                block, props, *_ = self.b[x, y, z]
                self.b[x, y, z] = (block, props, {"id": "ctdmod:storage", "LootTable": "ctdmod:chests/village/" + (self.loot if self.loot and table != "cellar" else table)})

    def clash(self, name, p):
        """Notes the furniture that is put in a wall, or on a bed."""
        if self.b.get(p, ("",))[0].endswith(SOLID) and not name.endswith("_rack"):
            self.clashes.append(f"{name} in {self.b[p][0]} {p}")

    def cart(self, x, z, load):
        """Four by four, on its wheels, with its shafts towards the street."""
        self.fill(x, 1, z, x + 3, 1, z + 3, "spruce_slab", type="top")
        for a in (x, x + 3):
            for c in (z, z + 3):
                self.put(a, 1, c, "murim_beam", axis="x")
        self.items(load)

    def items(self, specs):
        for s in specs.replace("\n", ";").split(";"):
            if s.strip():
                self.item(s.strip())

    def low_wall(self, points, gate=None, wall="white_plaster", height=1, tiles="gray"):
        """Around a court, from point to point."""
        for (xa, za), (xb, zb) in zip(points, points[1:]):
            ax = "x" if za == zb else "z"
            for x in range(min(xa, xb), max(xa, xb) + 1):
                for z in range(min(za, zb), max(za, zb) + 1):
                    if self.b.get((x, 0, z), ("",))[0].endswith(("planks", "pillar")):
                        continue
                    self.put(x, 0, z, "stone_bricks")
                    for y in range(1, height + 1):
                        self.put(x, y, z, wall)
                    self.put(x, height + 1, z, tiles + "_roof_ridge", axis=ax)

    def gate(self, x0, x1, z, wood="murim", y=3, side="S", great=False, sign=None):
        """An opening in the wall of a court under its own small roof, between two posts at x0 and x1."""
        for x in (x0, x1):
            self.put(x, 0, z, "stone_bricks")
            self.fill(x, 1, z, x, y, z, wood + "_pillar", axis="y")
        self.fill(x0 + 1, 0, z, x1 - 1, y, z, None)
        self.fill(x0, y + 1, z, x1, y + 1, z, wood + "_beam", axis="x")
        self.roof(x0, z, x1, z, y + 2, "x", (2, 2), 1, great=great, wood=wood)

    def tree(self, x, y, z, kind="cherry", h=5, r=3):
        wood = {"cherry": "cherry_wood", "oak": "oak_wood", "pine": "spruce_wood"}[kind]
        leaf = {"cherry": "cherry_leaves", "oak": "oak_leaves", "pine": "spruce_leaves"}[kind]
        tops = [(x, y + h, z, r)]
        for i in range(h):
            self.put(x, y + i, z, wood)
        for k in range(2 if r > 2 else 0):
            dx, dz = self.r.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
            for i in range(1, 3):
                self.put(x + dx * i, y + h - 3 + k + i // 2, z + dz * i, wood)
            tops.append((x + dx * 3, y + h - 1 + k, z + dz * 3, r - 1))
        for cx, cy, cz, q in tops:
            for a in range(-q, q + 1):
                for b in range(-q, q + 1):
                    for c in range(-1, max(2, q)):
                        if (a * a + b * b) / (q * q) + (c * c) / (q * q * .6) <= 1.02 - .3 * self.r.random() * (abs(a) + abs(b) > q) and (cx + a, cy + c, cz + b) not in self.b:
                            self.put(cx + a, cy + c, cz + b, leaf, persistent=True)

    def done(self):
        self.tile()
        self.sills()
        self.lintels()
        return self.b



FLIP = {"east": "west", "west": "east", "left": "right", "right": "left"}


def mirrored(draw, swap=None):
    """The same building, its left on its right. swap: blocks to change, by name."""
    def drawn(s):
        draw(s)
        s.tile()
        s.b = {(-x, y, z): (name, {FLIP.get(k, k) if k in ("east", "west") else k: FLIP.get(v, v) if k in ("facing", "hinge") else v for k, v in props.items()}, *more)
               for (x, y, z), (name, props, *more) in s.b.items()}
        if swap:
            change(s, swap)
    return drawn


def change(s, swap):
    names = {full(a): full(b) for a, b in swap.items()}
    s.b = {p: (names.get(name, name), *more) for p, (name, *more) in s.b.items()}
