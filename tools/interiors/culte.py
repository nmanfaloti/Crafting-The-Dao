"""Interiors of the fortress of the demonic cult, as a data pack of its own (see shaolin.py, whose tools it uses).

    py tools/interiors/culte.py "run/saves/Builds des sectes" <x> <y> <z>

The three numbers are the block where the fortress was laid. /function interieurs_culte:refaire furnishes everything again.

What sets it apart from the temple: bone, black iron and violet silk instead of lacquer and gold; soul blue in the
corners against red fire on the axis; every room has one thing that rules it, seen from the door, and one to use.
"""
import gzip, math, struct, sys
from pathlib import Path

from shaolin import CTD, Room, write

BRICK, DARK, RED = "polished_blackstone_bricks", "polished_blackstone", "red_nether_bricks"

OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
STEP = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
GRADE = ("mortal", "earthly")


class Hall(Room):
    """A room drawn around (cx, cz); one walks at the height `floor`, on a middle made of `ground`."""
    def __init__(self, name, cx, floor, cz, ground="polished_blackstone", mirror=False):
        super().__init__(name, (-cx if mirror else cx, floor - 1, cz, ground), mirror)
        self.c = cx, floor, cz

    def at(self, u, v, w=0):
        return self.c[0] + u, self.c[1] + w, self.c[2] + v

    def set(self, u, v, block, facing="south", w=0, **state):
        self.put(*self.at(u, v, w), CTD + block, facing=facing, **state)

    def raw(self, u, v, block, w=0, **state):
        self.put(*self.at(u, v, w), block, **state)

    def work(self, box, block, **state):
        """Masonry, by the plan of the fortress: (x0, y0, z0, x1, y1, z1), or one block. "air" digs."""
        x0, y0, z0, x1, y1, z1 = box if len(box) == 6 else (*box, *box)
        block = "minecraft:" + block + ("[" + ",".join(f"{k}={v}" for k, v in state.items()) + "]" if state else "")
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.works[x, y, z] = block

    def rack(self, u, v, facing, low, high=None, w=0):
        self.set(u, v, "bone_weapon_rack", facing, w)
        items = [f'{{Slot:{i}b,id:"ctdmod:{weapon}",count:1}}' for i, weapon in enumerate((low, high)) if weapon]
        x, y, z = self.at(u, v, w)
        self.blocks[-x if self.mirror else x, y, z] += "{Items:[" + ",".join(items) + "]}"

    def cage(self, u, v, ceiling, chain=1):
        """`ceiling`: the height, over the floor, of the last air block."""
        for i in range(chain):
            self.raw(u, v, "chain", ceiling - i, axis="y")
        self.set(u, v, "hanging_cage", w=ceiling - chain)

    def lantern(self, u, v, ceiling, chain=1):
        for i in range(chain):
            self.raw(u, v, "chain", ceiling - i, axis="y")
        self.set(u, v, "skull_lantern", w=ceiling - chain)

    def relight(self, *places):
        """The red lanterns of the shell become skulls."""
        for x, y, z in places:
            self.swap(x, y, z, CTD + "palace_lantern", CTD + "skull_lantern", facing="south")

    def shelf(self, u, v, facing, tall=2, w=0):
        for i in range(tall):
            self.set(u, v, "poison_shelf", facing, w + i)

    def books(self, u, v, facing, tall=2, w=0):
        for i in range(tall):
            full = {f"slot_{k}_occupied": str((u * 7 + v * 3 + i * 5 + k) % 5 != 0).lower() for k in range(6)}
            self.raw(u, v, "chiseled_bookshelf", w + i, facing=facing, **full)

    def bed(self, u, v, facing, colour="black"):
        du, dv = STEP[facing]
        self.raw(u, v, f"{colour}_bed", facing=facing, part="foot")
        self.raw(u + du, v + dv, f"{colour}_bed", facing=facing, part="head")

    def rug(self, cells, colour, w=0):
        for u, v in cells:
            if self.at(u, v, w) not in self.blocks and self.at(u, v, w) not in self.works:
                self.raw(u, v, f"{colour}_carpet", w)


def disc(r, u=0, v=0, hole=-1.):
    n = int(r) + 1
    return [(u + a, v + b) for a in range(-n, n + 1) for b in range(-n, n + 1) if hole < math.hypot(a, b) <= r]


def rect(u0, v0, u1, v1):
    return [(u, v) for u in range(u0, u1 + 1) for v in range(v0, v1 + 1)]


# ---------------------------------------------------------------- the palace
def throne_room():
    """57 by 27, nine high. The axis: guardians, elders on their cushions, fire, the throne. War to the west, blood to the east."""
    r = Hall("trone_2", 0, 62, 266, "red_nether_bricks")
    r.relight(*[(x, 69, z) for x in range(-24, 25, 8) for z in (258, 266, 274) if (x, z) != (0, 274)])
    r.work((-5, 65, 274, 5, 70, 278), "air")                           # the first throne, of gold and obsidian
    for x in range(-2, 3):
        r.work((x, 64, 274), "red_nether_brick_stairs", facing="south")
    r.set(0, 10, "demon_throne", "north", 3)
    for x, z, top in ((-1, 276, 66), (1, 276, 66), (-1, 277, 68), (0, 277, 68), (1, 277, 68)):
        r.work((x, 65, z, x, top, z), "barrier")                       # it is wider than its block; one slips behind it
    for x in (-3, 3):
        for y in range(65, 71):
            r.put(x, y, 277, CTD + "giant_chain", shape="y", odd=str(y % 2 == 1).lower())
    r.raw(0, 7, "light", 6, level="13")
    r.work((-3, 62, 279, 3, 70, 279), BRICK)                           # a wall instead of the window, and a way through it
    r.work((-2, 63, 279, 2, 69, 279), "nether_bricks")
    r.work((-1, 65, 279, 1, 68, 279), RED)
    for x, y in ((-2, 69), (2, 69), (-2, 63), (2, 63), (0, 69)):
        r.work((x, y, 279), "gilded_blackstone")
    r.work((0, 65, 279, 0, 67, 279), "air")
    for s, inward in ((-1, "east"), (1, "west")):
        r.set(4 * s, 10, "blood_brazier", "north", 3)
        r.set(6 * s, 5, "demon_statue", "north")
        r.set(5 * s, -10, "demon_statue", "north")
        for v in (-7, -5, 0):
            r.set(7 * s, v, "blood_cushion", inward)
        for v in (-6, 1):
            r.set(7 * s, v, "blood_candles", inward)
        for v in (-7, -1, 5):
            if v < 5:
                r.set(8 * s, v, "demon_banner", inward, 5)             # on the columns, towards the axis
            r.set(19 * s, v, "demon_banner", inward, 5)
        r.set(9 * s, 2, "demon_banner", "north", 5)                    # on the turrets, towards the door
        r.set(9 * s, 2, "soul_brazier", "north")
        r.set(13 * s, -11, "war_drum", "south")
        for u in (11, 15):
            r.set(u * s, -11, "soul_brazier", "south")
        for u in (10, 16, 22):                                         # trophies under the windows of the back
            r.set(u * s, 12, "demon_mask", "north", 3)
            r.raw(u * s, 12, "chiseled_polished_blackstone")
            r.set(u * s, 12, "soul_jar", "north", 1)
        for u in (13, 19):
            r.cage(u * s, 9, 8, 2)
            r.set(u * s, 12, "blood_candles", "north")
        r.set(25 * s, 10, "soul_brazier", "north")
        r.set(25 * s, -10, "soul_brazier", "south")
    # west: the council of war
    for u, v in rect(-16, -5, -14, -4):
        r.set(u, v, "war_table", "south")
    for u in (-16, -14):
        r.set(u, -7, "blood_cushion", "south")
        r.set(u, -2, "blood_cushion", "north")
    r.set(-18, -5, "blood_cushion", "east")
    r.set(-12, -4, "blood_cushion", "west")
    r.rug([c for c in rect(-18, -7, -12, -2) if c[0] in (-18, -12) or c[1] in (-7, -2)], "black")
    r.rug(rect(-17, -6, -13, -3), "purple")
    for i, (v, low, high) in enumerate(((-8, "mortal_sabre", "earthly_sabre"), (-6, "mortal_axe", "earthly_axe"), (-4, "mortal_scythe", "earthly_scythe"),
                                        (-2, "mortal_dagger", "earthly_dagger"), (0, "mortal_sword", "earthly_sword"), (2, "mortal_spear", "earthly_spear"),
                                        (4, "mortal_gauntlets", "earthly_gauntlets"), (6, "mortal_fan", "earthly_fan"))):
        r.rack(-27, v, "east", low, high)
    for u, v in rect(-15, 3, -14, 3):                                  # maps and orders, behind the table
        r.books(u, v, "north")
    r.set(-13, 3, "forbidden_tome", "north")
    r.set(-16, 3, "soul_jar", "north")
    # east: the rite of blood
    r.set(15, -3, "blood_altar", "west")
    for u, v, facing in ((15, -7, "south"), (15, 1, "north"), (11, -3, "east"), (18, -3, "west")):
        r.set(u, v, "blood_cushion", facing)
    for u, v in ((13, -5), (17, -5), (13, -1), (17, -1)):
        r.set(u, v, "blood_candles", "west")
    r.rug([c for c in disc(4.3, 15, -3, 3.2) if c != (20, -1)], "black")
    r.rug(disc(3.2, 15, -3), "red")
    for v in (-8, -4, 0, 4):                                           # the dead of the cult, along the wall
        r.raw(27, v, "chiseled_polished_blackstone")
        r.set(27, v, "ancestor_tablet", "west", 1)
    for v in (-6, -2, 2, 6):
        r.set(27, v, "blood_candles", "west")
    r.set(13, 4, "forbidden_tome", "north")
    for u in (15, 17):
        r.set(u, 4, "soul_jar", "north")
    return r


RING = (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1), (1, 0)       # corners are even


def spiral(r, cx, cz, start, y, climb, way=1):
    """A stair of three by three around a post, from the corner `start` of RING: it climbs on the sides, turns on the corners."""
    r.work((cx - 1, y, cz - 1, cx + 1, y + climb + 2, cz + 1), "air")
    r.work((cx, y, cz, cx, y + climb - 1, cz), BRICK)
    for h in range(y + 1, y + climb, 4):
        r.work((cx, h, cz), "shroomlight")
    i, h = start, y
    while h < y + climb:
        (u, v), (nu, nv) = RING[(i + way) % 8], RING[(i + 2 * way) % 8]
        r.work((cx + u, h, cz + v), "polished_blackstone_brick_stairs", facing={(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[nu - u, nv - v])
        r.work((cx + nu, h, cz + nv), DARK)
        i, h = i + 2 * way, h + 1
    return i % 8


def stairs():
    """No more ladder in the middle of the throne room: the stairs hide in a turret, whose door looks at the back wall."""
    r = Hall("escaliers", 0, 62, 266, RED)
    r.work((-3, 62, 270, -3, 70, 271), "air"), r.work((-3, 71, 270, -3, 81, 271), DARK)
    r.work((-3, 82, 270, -3, 91, 271), "air"), r.work((-3, 92, 270, -3, 99, 271), DARK)
    r.work((-3, 100, 270, -3, 107, 271), "air"), r.work((-3, 108, 270, -3, 114, 271), DARK), r.work((-3, 115, 270), "air")
    for s, low, high in ((-1, 62, 70), (1, 62, 70), (1, 82, 91)):      # the west one is a mere pier, for the eye
        x = 9 * s
        r.work((x - 2, low, 269, x + 2, high, 273), BRICK)
        r.work((x - 2, low, 269, x + 2, low, 273), "chiseled_polished_blackstone"), r.work((x - 2, high, 269, x + 2, high, 273), RED)
        for a in (x - 2, x + 2):
            for z in (269, 273):
                r.work((a, low, z, a, high, z), "stripped_crimson_hyphae", axis="y")
    middle = spiral(r, 9, 271, 0, 62, 20)
    spiral(r, 9, 271, middle, 82, 18)
    r.work((8, 99, 270, 9, 99, 270), DARK)
    for y in (62, 82):
        r.work((10, y, 273, 10, y + 2, 273), "air")
        r.work((10, y + 2, 273), "nether_brick_stairs", facing="west", half="top")
    for x, z in ((7, 271), (7, 272), (9, 269), (10, 269)):
        r.work((x, 100, z), "polished_blackstone_wall")
    for x in (-4, 4):                                                  # two piers around the altar; a ladder in the east one
        r.work((x - 1, 100, 269, x + 1, 107, 271), BRICK)
        r.work((x - 1, 100, 269, x + 1, 100, 271), "chiseled_polished_blackstone"), r.work((x - 1, 107, 269, x + 1, 107, 271), RED)
    r.work((4, 100, 270, 4, 115, 270), "air"), r.work((5, 100, 270, 5, 101, 270), "air")
    for y in range(100, 115):
        r.put(4, y, 270, "ladder", facing="east")
    return r


def forbidden_library():
    """Second floor, 35 by 17: the forbidden arts to the west, the rooms of the patriarch to the east, a reading circle between."""
    r = Hall("bibliotheque_2", 0, 82, 266)
    r.set(0, -1, "forbidden_tome", "north")
    for u, v, facing in ((0, -4, "south"), (-3, -1, "east"), (3, -1, "west"), (0, 2, "north")):
        r.set(u, v, "blood_cushion", facing)
    for u, v in ((-2, -3), (2, -3), (2, 1), (-2, 1)):
        r.set(u, v, "blood_candles", "north")
    r.rug(disc(3.3, 0, -1), "purple")
    r.rug(disc(4.3, 0, -1, 3.3), "black")
    for s in (-1, 1):
        r.set(6 * s, -7, "soul_brazier", "south")
        r.set(6 * s, 7, "soul_brazier", "north")
        r.lantern(4 * s, -1, 7, 2)
    for v in range(-6, 8):                                             # the wall of books, cut by masks
        if v % 4:
            r.books(-17, v, "east", 3)
        else:
            r.raw(-17, v, "chiseled_polished_blackstone")
            r.set(-17, v, "soul_jar", "east", 1)
            r.set(-17, v, "blood_candles", "east", 2)
    for v, back in ((-5, -6), (1, 2), (6, 7)):                         # rows to walk between, books on both sides
        for u in range(-13, -8):
            r.books(u, v, "south" if v < 0 else "north")
            r.books(u, back, "north" if v < 0 else "south")
            for w in (v, back):
                if (u, w) != (-11, v):
                    r.raw(u, w, "polished_blackstone_slab", 2, type="bottom")
        r.set(-11, v, "blood_candles", "south", 2)
        for u in (-14, -8):
            for w in (v, back):
                r.raw(u, w, "polished_blackstone_wall")
                r.raw(u, w, "bone_block", 1, axis="y")
    r.set(-11, -2, "forbidden_tome", "south")
    r.set(-13, -2, "blood_cushion", "east")
    r.lantern(-11, -2, 7, 2)
    r.lantern(-11, 4, 7, 2)
    # east: the bed under its banner, his arms, his table
    r.bed(15, -1, "east", "red")
    r.bed(15, 0, "east", "red")
    r.set(17, -2, "demon_banner", "west", 3)
    r.set(17, 1, "demon_banner", "west", 3)
    for v in (-3, 2):
        r.set(17, v, "demon_statue", "west")
    r.set(12, -1, "demon_pelt", "west")
    r.rug(rect(10, -3, 16, 2), "black")
    r.rack(17, 4, "west", "mortal_sabre", "earthly_sabre")
    r.rack(17, 6, "west", "mortal_scythe", "earthly_scythe")
    r.rack(17, -5, "west", "mortal_dagger", "earthly_dagger")
    r.set(17, -7, "soul_jar", "west")
    r.work((10, 82, 274, 12, 85, 274), "air")                          # the way out of the stairs
    for u in (13, 14, 15):
        r.set(u, 8, "ancestor_tablet" if u == 14 else "blood_candles", "north")
    r.set(14, 8, "demon_mask", "north", 3)
    r.set(11, -7, "war_table", "south")
    r.set(12, -7, "war_table", "south")
    r.set(11, -5, "blood_cushion", "north")
    r.lantern(11, -4, 7, 2)
    r.lantern(14, 4, 7, 2)
    return r


def seclusion():
    """Third floor, 21 by 13: where the patriarch shuts himself away. A circle in the middle, the altar behind it."""
    r = Hall("reclusion_2", 0, 100, 266)
    r.set(0, 0, "blood_cushion", "north")
    for i in range(8):
        a = i * math.pi / 4
        u, v = round(3.4 * math.sin(a)), round(3.4 * math.cos(a))
        if (u, v) != (0, -3):                                          # left open, towards the light
            r.set(u, v, "blood_candles", "north")
    r.rug(disc(2.3), "red")
    r.work((-5, 100, 272, 5, 101, 272), "air")
    r.rug([c for c in disc(4.3, hole=2.3) if not (abs(c[0]) > 2 and c[1] > 2)], "black")
    r.set(0, 6, "blood_altar", "north")
    for s, inward in ((-1, "east"), (1, "west")):
        r.set(2 * s, 6, "ancestor_tablet", "north") if s > 0 else r.set(2 * s, 6, "soul_jar", "north")
        r.set(4 * s, 2, "demon_statue", "north")                       # before the two piers; the east one is hollow
        if s < 0:
            r.set(9 * s, 6, "soul_brazier", "north")
        r.set(9 * s, -6, "soul_brazier", "south")
        r.set(5 * s, -6, "blood_candles", "south")
        for v in (-4, 4):
            r.set(10 * s, v, "demon_banner", inward, 3)
    r.rack(-10, -1, "east", "mortal_sword", "earthly_sword")
    r.rack(-10, 1, "east", "mortal_fan", "earthly_fan")
    r.set(8, 0, "forbidden_tome", "west")
    for v in (-1, 0, 1):
        r.books(10, v, "west", 3)
    r.lantern(-7, 0, 6)
    r.lantern(7, 0, 6)
    return r


def watch_of_souls():
    """The top, 9 by 9: the orb of the cult looks over the whole fortress."""
    r = Hall("orbe", 0, 115, 266)
    r.set(0, 0, "blood_altar", "north")
    for u, v, facing in ((0, -2, "south"), (-2, 0, "east"), (2, 0, "west")):
        r.set(u, v, "blood_cushion", facing)
    r.rug(disc(2.3), "red")
    for u, v in ((-3, -3), (3, -3), (3, 3)):
        r.set(u, v, "soul_brazier", "north")
    for s, inward in ((-1, "east"), (1, "west")):
        r.set(4 * s, 0, "soul_jar", inward)
        r.set(4 * s, -1, "blood_candles", inward)
        r.set(4 * s, 1, "ancestor_tablet", inward)
    r.set(0, 4, "forbidden_tome", "north")
    return r


# ---------------------------------------------------------------- the two flank towers: 9 wide, then 7, then 5; the ladder at (+2, +2)
def prison():
    r = Hall("prison_bas", -50, 61, 262)
    r.relight((-50, 67, 262))
    r.set(0, 4, "war_table", "north")
    r.set(-1, 4, "soul_jar", "north")
    r.set(0, 2, "blood_cushion", "south")
    r.rug(rect(-1, -4, 1, 1), "black")
    for v in (-2, 0):
        r.cage(-2, v, 7, 3)
    r.cage(3, -2, 7, 3)
    r.set(-4, 3, "blood_brazier", "east")
    r.set(-4, -3, "blood_candles", "east")
    r.rack(4, 0, "west", "mortal_axe", "mortal_dagger")
    r.set(4, -3, "soul_brazier", "west")
    up = Hall("prison_cellules", -50, 76, 262)
    for v in (-3, -2, 2, 3):                                           # two cells behind bars, their doors ajar
        up.raw(-1, v, "iron_bars", north="true", south="true")
        up.raw(-1, v, "iron_bars", 1, north="true", south="true")
    for w in (0, 1):
        up.raw(-3, 0, "polished_blackstone_wall", w)
        up.raw(-2, 0, "iron_bars", w, east="true", west="true")
        up.raw(-1, 0, "polished_blackstone_wall", w)
    for v in (-2, 2):
        up.cage(-3, v, 5, 2)
        up.set(-2, v + (1 if v > 0 else -1), "soul_jar", "east")
    up.set(1, -3, "blood_brazier", "south")
    up.set(3, 0, "blood_candles", "west")
    up.rack(3, -1, "west", "mortal_sabre", "mortal_scythe")
    return [r, up, lookout("prison_guet", -50)]


def poisons():
    r = Hall("poisons_bas", 50, 61, 262)
    r.relight((50, 67, 262))
    r.set(0, 1, "poison_cauldron", "north")
    for u in (-1, 0, 1):
        r.shelf(u, 4, "north", 3)
    for v in (-2, -1, 1, 2):
        r.shelf(-4, v, "east", 2)
    r.set(-4, 0, "demon_mask", "east", 3)
    r.set(-4, 0, "soul_jar", "east")
    r.set(4, -1, "forbidden_tome", "west")
    r.set(4, 0, "blood_candles", "west")
    r.set(-3, 3, "soul_brazier", "north")
    r.set(-3, -3, "soul_brazier", "south")
    r.set(3, -3, "blood_brazier", "south")
    r.rug([c for c in disc(2.3, 0, 1) if c != (2, 2)], "purple")
    up = Hall("poisons_reserve", 50, 76, 262)
    for v in range(-2, 3):
        up.shelf(-3, v, "east", 3)
    for v in (-2, -1, 0):
        up.shelf(3, v, "west", 2)
    up.set(0, 3, "poison_cauldron", "north")
    up.set(-1, 3, "blood_candles", "north")
    up.set(0, -1, "blood_cushion", "south")
    up.set(1, -3, "soul_jar", "south")
    up.set(-1, -3, "soul_brazier", "south")
    up.rug(disc(1.5, 0, -1), "purple")
    return [r, up, lookout("poisons_guet", 50)]


def lookout(name, cx):
    r = Hall(name, cx, 88, 262)
    r.set(0, 0, "war_drum", "north")
    r.set(-2, 2, "blood_brazier", "north")
    r.set(-2, -2, "blood_candles", "south")
    r.rack(-2, 0, "east", "mortal_bow", "mortal_spear")
    r.set(2, -2, "soul_jar", "south")
    return r


# ---------------------------------------------------------------- guards, arms and forge
def guardhouse(name, mirror):
    """13 by 7, the door in the north. Beds against the back, the arms by the door, one table. Drawn for the east one."""
    r = Hall(name, 27, 26, 175, mirror=mirror)
    lamp = (25, 29, 175) if not mirror else (29, 29, 175)              # the shell is not a mirror of itself here
    r.relight(lamp)
    for u in (-5, -3, 3, 5):
        r.bed(u, 2, "south", "black" if u % 5 else "red")
    for u in (-4, 4):
        r.set(u, 3, "blood_candles", "north")
    r.set(0, 3, "demon_statue", "north")
    r.set(-2, 3, "soul_jar", "north")
    r.set(2, 3, "soul_jar", "north")
    r.set(0, -1, "war_table", "south")
    r.set(-1, -1, "blood_cushion", "east")
    r.set(1, -1, "blood_cushion", "west")
    r.set(0, 0, "blood_cushion", "north")
    r.rug(rect(-2, -2, 2, 1), "black")
    r.set(-6, -3, "blood_brazier", "south")
    r.set(6, -3, "blood_brazier", "south")
    r.set(-4, -3, "war_drum", "south") if not mirror else r.set(4, -3, "war_drum", "south")
    side = 4 if not mirror else -4
    r.rack(side, -3, "south", "mortal_bow", "mortal_bow")
    for u, facing in ((-6, "east"), (6, "west")):
        r.rack(u, -1, facing, "mortal_spear", "earthly_spear")
        r.rack(u, 0, facing, "mortal_sabre", "earthly_sabre")
        r.set(u, 1, "demon_mask", facing, 2)
    return r


def armoury():
    """17 by 5: one long wall of weapons, the guardian in its middle."""
    r = Hall("armurerie", -86, 28, 178)
    r.relight((-88, 31, 178))
    pairs = ("sabre", "axe", "scythe", "spear", "sword", "dagger", "gauntlets", "fan")
    for u, kind in zip((-7, -5, -4, -2, 2, 4, 5, 7), pairs):
        r.rack(u, 2, "north", f"mortal_{kind}", f"earthly_{kind}")
    for u in (-6, -3, 3, 6):
        r.set(u, 2, "demon_mask", "north", 2)
        r.set(u, 2, "blood_candles", "north")
    r.set(0, 2, "demon_statue", "north")
    for u in (-1, 1):
        r.set(u, 2, "blood_brazier", "north")
    r.set(-5, 0, "war_table", "north")
    r.set(-4, 0, "war_table", "north")
    r.set(5, 0, "war_drum", "north")
    for u, facing in ((-7, "east"), (7, "west")):
        r.rack(u, 0, facing, "mortal_bow", "earthly_bow")
        r.set(u, -2, "soul_brazier", "south")
    for u in (-5, 5):
        r.rack(u, -2, "south", "mortal_spear", "mortal_spear")
    r.rug([c for c in rect(-2, -2, 2, 1)], "red")
    return r


def furnace(r):
    """The back of the forge: a demon as high as the hall holds the fire in its mouth; one sees it from the door."""
    face = {"B": BRICK, "r": RED, "G": "gilded_blackstone", "E": "shroomlight", "M": "magma_block", "T": "bone_block", "n": "nether_bricks", ".": "air"}
    r.work((89, 56, 213, 97, 59, 215), "air")                          # no ceiling before it: twice as high as the hall
    r.work((89, 55, 213, 97, 55, 215), "air")
    r.work((88, 56, 212, 98, 58, 212), RED), r.work((88, 56, 213, 88, 58, 216), RED), r.work((98, 56, 213, 98, 58, 216), RED)
    r.work((89, 48, 220, 97, 56, 224), "blackstone")                   # behind the wall, the body of the furnace
    r.work((89, 49, 217, 97, 56, 219), "blackstone")
    for y, row in zip(range(58, 48, -1), ("BrBBnBBrB", "rrrBnBrrr", "nEErnrEEn", "BnEBGBEnB", "BrBGBGBrB", "BTnTnTnTB", "B.......B", "B.......B", "B.......B", "BT.....TB")):
        for x, k in zip(range(89, 98), row):
            r.work((x, y, 216), face[k])
    for s in (-1, 1):                                                  # what stands out of the face: frown, horns, cheeks
        for i, (dx, y) in enumerate(((1, 56), (2, 57), (3, 57))):
            r.work((93 + s * dx, y, 215), "polished_blackstone_brick_stairs", facing="south", half="top")
        for dx, y in ((4, 57), (4, 58), (4, 59)):
            r.work((93 + s * dx, y, 215), "bone_block", axis="y")
        r.work((93 + s * 3, 58, 215), "bone_block", axis="x")
        r.work((93 + s * 4, 49, 215, 93 + s * 4, 53, 215), BRICK)
        r.work((93 + s * 4, 54, 215), "polished_blackstone_brick_stairs", facing="south", half="bottom")
    r.work((93, 54, 215), "nether_brick_stairs", facing="south", half="top")
    r.work((90, 49, 217, 96, 54, 222), "air")                          # the mouth, and its throat full of fire
    r.work((90, 48, 216, 96, 48, 222), "lava")
    r.work((90, 47, 216, 96, 47, 222), "blackstone")
    r.work((89, 48, 216, 89, 48, 224), "blackstone"), r.work((97, 48, 216, 97, 48, 224), "blackstone")
    r.work((90, 49, 223, 96, 54, 223), "magma_block")
    for i, (x, z) in enumerate((x, z) for x in (90, 96) for z in range(218, 223)):
        r.work((x, 48, z, x, 48 + i % 2, z), "netherrack"), r.work((x, 49 + i % 2, z), "fire")
    for x in (92, 93, 94):
        r.work((x, 48, 222, x, 49 + (x == 93), 222), "netherrack"), r.work((x, 50 + (x == 93), 222), "fire")
    r.work((91, 48, 213, 95, 48, 215), DARK)                           # it drools down to the anvil
    r.work((92, 48, 214, 94, 48, 215), "lava"), r.work((92, 47, 214, 94, 47, 215), "blackstone")
    r.work((91, 55, 220, 95, 70, 224), "blackstone")                   # the great chimney between the two old ones
    r.work((91, 63, 220, 95, 63, 224), RED), r.work((91, 69, 220, 95, 69, 224), RED)
    r.work((92, 55, 221, 94, 70, 223), "air")
    r.work((92, 67, 221, 94, 67, 223), "netherrack")
    for x in (92, 93, 94):
        for z in (221, 222, 223):
            r.work((x, 68, z), "campfire", facing="north", lit="true", signal_fire="true", waterlogged="false")
    for i in range(-3, 4):
        for x, z, way in ((93 + i, 219, "south"), (93 + i, 225, "north"), (90, 222 + i, "east"), (96, 222 + i, "west")):
            r.work((x, 70, z), "polished_blackstone_brick_stairs", facing=way, half="top")


def infernal_forge():
    """17 by 9. The furnace is the master: anvil, hearth and trough of the mod stand before its mouth and can be used."""
    r = Hall("forge_2", 93, 49, 214)
    furnace(r)
    r.work((89, 49, 212, 97, 50, 214), "air")                          # the first forge
    r.work((91, 53, 214, 91, 54, 214), "air")
    r.set(0, -2, "spirit_anvil", "north")
    r.set(-4, -1, "forge_hearth", "east")
    r.set(4, -1, "quenching_trough", "west")
    for s, inward in ((-1, "east"), (1, "west")):
        r.set(5 * s, 2, "great_bellows", inward)
        r.raw(3 * s, 0, "lava_cauldron", 3), r.raw(3 * s, 0, "chain", 4, axis="y"), r.raw(3 * s, 0, "chain", 5, axis="y")
        for w in range(6, 11):
            r.raw(3 * s, 0, "chain", w, axis="y")
    for u in (-7, -6, 6, 7):
        r.set(u, 4, "smith_rack", "north", 2)
        r.set(u, 4, "smith_rack", "north", 1)
        r.raw(u, 4, "polished_blackstone_slab", type="top")
    for u in (-5, 5):
        r.set(u, 4, "demon_statue", "north")
    for s, inward in ((-1, "east"), (1, "west")):
        r.rack(8 * s, -2, inward, "mortal_axe", "earthly_axe")
        r.rack(8 * s, 0, inward, "mortal_sabre", "earthly_sabre")
        r.set(8 * s, 2, "demon_mask", inward, 2)
        r.set(6 * s, -4, "blood_brazier", "south")
        r.set(8 * s, -4, "soul_jar", "south")
    r.raw(-7, 1, "raw_iron_block")
    r.raw(-8, 1, "raw_iron_block")
    r.raw(-8, 2, "coal_block")
    r.raw(-8, 1, "raw_gold_block", 1)
    r.raw(7, 1, "coal_block")
    r.raw(8, 1, "coal_block")
    r.set(-7, -1, "blood_cushion", "east")
    r.work((98, 49, 212), "air")
    r.set(7, -1, "war_table", "west")
    r.lantern(4, -2, 5)
    r.lantern(-4, -2, 5)
    return r


# ---------------------------------------------------------------- the tower of shadows: 9 wide, 7, 5, 5; the ladder at (+2, -2)
def shadows():
    halls = []
    r = Hall("ombres_chapelle", -92, 68, 268)                          # the names of those they have killed
    for u in (-1, 0, 1):
        r.raw(u, 4, "chiseled_polished_blackstone")
        r.set(u, 4, "ancestor_tablet", "north", 1)
    r.set(0, 4, "demon_mask", "north", 3)
    for u in (-3, 3):
        r.set(u, 4, "soul_brazier", "north")
    for u, v in ((-1, 2), (1, 2), (0, 1)):
        r.set(u, v, "blood_cushion", "south")
    for v in (0, 1):
        r.set(-4, v, "soul_jar", "east")
    r.set(4, 1, "forbidden_tome", "west")
    r.set(4, 0, "blood_candles", "west")
    r.set(-3, -4, "soul_brazier", "south")
    r.rack(4, -4, "south", "mortal_dagger", "earthly_dagger")
    halls.append(r)
    r = Hall("ombres_dortoir", -92, 81, 268)
    r.bed(-2, 2, "south")
    r.bed(0, 2, "south")
    r.set(-1, 3, "blood_candles", "north")
    r.set(1, 3, "soul_jar", "north")
    r.rack(-3, 0, "east", "mortal_dagger", "earthly_dagger")
    r.set(3, 1, "war_table", "west")
    r.set(2, 1, "blood_cushion", "east")
    r.set(-2, -3, "soul_brazier", "south")
    r.shelf(0, -3, "south", 2)
    r.rug(rect(-1, -1, 1, 1), "black")
    halls.append(r)
    r = Hall("ombres_poisons", -92, 93, 268)
    r.set(0, 2, "poison_cauldron", "north")
    for v in (0, 1):
        r.shelf(-2, v, "east", 3)
    r.set(2, 0, "forbidden_tome", "west")
    r.set(1, 2, "blood_candles", "north")
    r.set(-1, -2, "soul_brazier", "south")
    r.set(-2, -1, "soul_jar", "east")
    halls.append(r)
    r = Hall("ombres_guet", -92, 104, 268)
    r.set(0, 0, "blood_cushion", "north")
    r.set(0, 2, "demon_statue", "north")
    r.set(-2, 2, "soul_brazier", "north")
    r.set(1, 2, "blood_candles", "north")
    r.rack(-2, 0, "east", "mortal_bow", "earthly_bow")
    r.set(-2, -1, "soul_jar", "east")
    r.rug(disc(1.5), "purple")
    halls.append(r)
    return halls


# ---------------------------------------------------------------- the pit of the successors
def arena():
    """Only the gallery, against the wall: the fighting floor stays bare. Eight stations around, twice the same thing face to face."""
    r = Hall("arene", 0, 35, 265)
    r.proof = (27, 34, 265, "shroomlight")
    r.relight((0, 37, 265), *[(s * x, y, z) for s in (-1, 1) for x, y, z in ((22, 39, 250), (26, 39, 260), (26, 39, 270), (22, 39, 280), (9, 39, 237), (16, 39, 240),
                                                                             (12, 40, 265), (8, 40, 257), (8, 40, 273), (15, 39, 287))], (0, 40, 253), (0, 40, 277))
    inside = lambda u, v: math.hypot(u, v) <= 28.4
    rim = [(u, v) for u, v in disc(28.4, hole=26) if not all(inside(u + a, v + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]

    def spot(degrees):
        """The cell against the wall nearest to that direction (0: south, 90: east) and the way it looks."""
        a = math.radians(degrees)
        u, v = min(rim, key=lambda c: math.hypot(c[0] - 28 * math.sin(a), c[1] - 28 * math.cos(a)))
        return u, v, ("west" if u > 0 else "east") if abs(u) > abs(v) else ("north" if v > 0 else "south")
    for s in (-1, 1):
        for degrees, block in ((90, "demon_statue"), (84, "blood_brazier"), (96, "blood_brazier"), (72, "war_drum"), (108, "war_drum"), (66, "soul_jar"), (114, "soul_jar"),
                               (54, "blood_altar"), (50, "blood_candles"), (58, "blood_candles"), (126, "demon_statue"), (121, "soul_brazier"), (131, "soul_brazier"), (138, "soul_jar")):
            u, v, facing = spot(s * degrees)
            r.set(u, v, block, facing)
        for degrees, weapon in ((78, "sabre"), (81, "axe"), (99, "spear"), (102, "scythe"), (44, "sword"), (135, "dagger")):
            u, v, facing = spot(s * degrees)
            r.rack(u, v, facing, f"mortal_{weapon}", f"earthly_{weapon}")
        for degrees in (69, 111, 90):
            u, v, facing = spot(s * degrees)
            r.set(u, v, "demon_mask" if degrees == 90 else "demon_banner", facing, 4 if degrees != 90 else 3)
    return r


# ---------------------------------------------------------------- the open terraces: a few strong things, the rest stays rock
def terraces():
    blades = Hall("lames", -78, 27, 160, "soul_soil")
    blades.set(0, 7, "war_drum", "north")
    for s in (-1, 1):
        blades.set(6 * s, 7, "blood_brazier", "north")
        blades.set(9 * s, -7, "blood_brazier", "south")
        blades.set(8 * s, 5, "demon_statue", "north")
    blades.rack(-3, 7, "north", "mortal_sabre", "mortal_axe")
    blades.rack(3, 7, "north", "mortal_spear", "mortal_scythe")
    blades.set(-1, 9, "blood_cushion", "north")
    blades.set(1, 9, "blood_cushion", "north")
    poison = Hall("poisons", 80, 21, 157, "cracked_deepslate_tiles")
    for u in (-1, 0, 1):
        poison.shelf(u, -3, "south", 2)
    poison.set(0, 2, "blood_cushion", "north")
    for s in (-1, 1):
        poison.set(4 * s, 3, "poison_cauldron", "north")
        poison.set(2 * s, 2, "soul_jar", "north")
        poison.set(5 * s, -4, "soul_brazier", "south")
    poison.set(-6, 0, "forbidden_tome", "east")
    blood = Hall("sang", -82, 43, 199, "nether_wart_block")
    blood.set(0, 0, "blood_altar", "north")
    for i in range(8):
        a = i * math.pi / 4
        blood.set(round(3.4 * math.sin(a)), round(3.4 * math.cos(a)), "blood_candles", "north")
    for u, v, facing in ((0, -5, "south"), (5, 0, "west"), (0, 5, "north"), (-5, 0, "east")):
        blood.set(u, v, "blood_cushion", facing)
    for u, v in ((-6, -6), (5, -7), (-6, 6), (6, 6)):
        blood.set(u, v, "blood_brazier", "north")
    for u in (-4, 3):
        blood.set(u, 8, "demon_statue", "north")
    souls = Hall("ames", 90, 63, 272, "deepslate_tiles")
    for u, v in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
        souls.set(u, v, "soul_brazier", "north")
    souls.set(0, 5, "blood_cushion", "north")
    souls.set(-10, 0, "demon_statue", "east")
    souls.set(10, 0, "demon_statue", "west")
    for u, v, block in ((-8, -11, "blood_candles"), (-4, -11, "soul_jar"), (4, -11, "blood_candles"), (-9, 9, "blood_candles"), (-1, 9, "soul_jar"), (3, 9, "blood_candles")):
        souls.set(u, v, block, "north")
    return [blades, poison, blood, souls]


# ---------------------------------------------------------------- the dungeon under the mountain, behind the throne
ROCK = "deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "deepslate_tiles", "cobbled_deepslate", "polished_deepslate", "blackstone"
HIGH, LOW, FIRE = 55, 47, 43                                           # the two galleries, the lake
CLOSED = "interieurs_culte:cachots_fermes"
CORE = 0, 19, 312                                                      # its concealment ends just behind the throne


def grain(x, y, z):
    return (x * 73856093 ^ y * 19349663 ^ z * 83492791) % 1009 / 1009


def vault(x):
    """The highest air of the great hall."""
    return 58 + round(4 * math.sqrt(1 - (x / 13.5) ** 2))


def way_down(r, dug):
    """From the wall behind the throne: a stair in a buttress of the palace, a corridor under the terrace, the post of the guards."""
    r.work((-2, 58, 280, 2, 69, 283), BRICK)
    for x in (-2, 2):
        r.work((x, 58, 283, x, 69, 283), "polished_blackstone")
        for z in range(280, 284):
            r.work((x, 70, z), "red_nether_brick_stairs", facing="east" if x < 0 else "west")
    r.work((-1, 70, 280, 1, 70, 283), RED)
    r.work((-2, 54, 279, 2, 57, 283), BRICK)
    r.work((-1, 54, 280, 1, 54, 282), DARK)
    spiral(r, 0, 281, 0, HIGH, 10)
    # the last corner is (-1, -1): from there to the door
    r.work((0, 64, 280), DARK), r.work((0, 65, 280, 0, 67, 280), "air")
    r.work((1, 55, 283, 1, 57, 283), "air")
    dug((-1, 55, 284, 1, 57, 297))
    for z in range(286, 298, 4):
        for x in (-1, 1):
            r.work((x, 55, z, x, 57, z), "polished_blackstone_wall")
        r.work((0, 57, z), "polished_blackstone_brick_slab", type="top", waterlogged="false")
    for z in (284, 288, 292, 296):
        r.put(0, 57, z, "soul_lantern", hanging="true", waterlogged="false")
    dug((-4, 55, 298, 4, 59, 303))
    for s, inward in ((-1, "east"), (1, "west")):                      # down to the low gallery, on both sides
        for i in range(8):
            x = s * (5 + i)
            dug((x, 54 - i, 300, x, 58 - i, 301))
            for z in (300, 301):
                r.work((x, 54 - i, z), "polished_blackstone_brick_stairs", facing=inward)
        dug((13 * s, LOW, 300, 13 * s, LOW + 3, 303))


def dungeon():
    """Two galleries of cells around a lake of lava. In the axis of the door, past the bridges, the one they never let out."""
    r = Hall("cachots", 0, HIGH, 318, RED)
    r.proof = (0, 61, 266, RED)
    hollow = set()

    def dug(box):
        x0, y0, z0, x1, y1, z1 = box
        r.work(box, "air")
        hollow.update((x, y, z) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1))

    cells = [(s, z, y) for y in (HIGH, LOW) for s in (-1, 1) for z in range(305, 330, 4)]
    for x in range(-13, 14):                                           # the great hall, under a vault
        top = vault(x)
        dug((x, LOW, 304, x, top, 332))
        if abs(x) < 10:
            dug((x, FIRE, 308, x, LOW, 332))
    for s, z, y in cells:
        dug((min(15 * s, 18 * s), y, z, max(15 * s, 18 * s), y + 2, z + 2))
        dug((14 * s, y, z, 14 * s, y + 2, z + 2))
    for x in range(-6, 7):                                             # the cell of the sealed one
        dug((x, HIGH, 334, x, 60 + round(3 * math.sqrt(1 - (x / 6.5) ** 2)), 343))
    for x in range(-4, 5):
        dug((x, HIGH, 333, x, 61 - (abs(x) > 2) - (abs(x) > 3), 333))
    way_down(r, dug)
    # what holds the rock back: old bricks, darker and hotter towards the fire
    for x, y, z in list(hollow):
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                for c in (-1, 0, 1):
                    p = x + a, y + b, z + c
                    if p in hollow or p in r.works or p[2] < 298 and (p[1] < 54 or p[1] > 57):
                        continue
                    k = grain(*p)
                    block = "magma_block" if p[1] < 46 and k > .6 else "blackstone" if p[1] < 46 else "deepslate" if p[1] > 61 else ROCK[int(k * len(ROCK))]
                    r.work(p, block)
    r.work((-9, FIRE - 2, 308, 9, FIRE - 2, 332), "blackstone"), r.work((-9, FIRE - 1, 308, 9, FIRE, 332), "lava")
    # floors: the high gallery goes all around, the low one leaves the south to the falls of lava
    r.work((-13, HIGH - 1, 304, 13, HIGH - 1, 332), DARK)
    r.work((-9, HIGH - 1, 308, 9, HIGH - 1, 328), "air")
    for x in range(-13, 14):
        for z in range(304, 333):
            if abs(x) == 10 and z >= 307 or z == 307 and abs(x) < 10:
                r.work((x, HIGH - 1, z), RED), r.work((x, LOW - 1, z), RED)
                if (x + z) % 4 == 0 or abs(x) == 10 and z == 307:
                    r.work((x, HIGH - 2, z), "polished_blackstone_brick_wall")
            if z == 329 and abs(x) < 10:
                r.work((x, HIGH - 1, z), RED)
    for x in (-7, 0, 7):                                               # falls
        r.work((x - 1, 48, 333, x + 1, 51, 333), "chiseled_polished_blackstone")
        r.work((x, 49, 333), "lava"), r.work((x, 49, 334), "blackstone")
    # pillars from the lake to the vault, and ribs between them
    for x in (-10, 10):
        for z in (307, 318, 329):
            r.work((x, FIRE, z, x, vault(x), z), BRICK)
            for y in (LOW, HIGH):
                r.work((x, y, z), "chiseled_polished_blackstone"), r.work((x, y + 3, z), "shroomlight")
    for z in (307, 318, 329):
        for x in range(-13, 14):
            top = vault(x)
            r.work((x, top, z), BRICK)
            if abs(x) in (12, 13):
                r.work((x, 50, z), "polished_blackstone_brick_slab", type="top", waterlogged="false")
    # the bridges and the place in the middle, hung from the vault
    for x, z in [(x, z) for x in range(-5, 6) for z in range(313, 324) if math.hypot(x, z - 318) < 5.4]:
        edge = math.hypot(x, z - 318) > 4.3
        r.work((x, HIGH - 1, z), RED if edge else BRICK)
        r.work((x, HIGH - 2, z), "polished_blackstone_brick_slab", type="top", waterlogged="false")
    r.work((-1, HIGH - 1, 308, 1, HIGH - 1, 328), DARK)
    rail = lambda x, z: r.work((x, HIGH, z), "nether_brick_fence")
    for z in [*range(308, 313), *range(324, 329)]:
        for x in (-2, 2):
            r.work((x, HIGH - 1, z), BRICK), rail(x, z)
            if z in (308, 312, 324, 328):
                r.put(x, HIGH + 1, z, "soul_lantern", hanging="false", waterlogged="false")
    for x, z in [(x, z) for x in range(-5, 6) for z in range(313, 324) if 4.3 < math.hypot(x, z - 318) < 5.4 and abs(x) > 1]:
        rail(x, z)
    for x in range(-9, 10):
        if abs(x) > 2:
            rail(x, 307), rail(x, 329)
        r.work((x, LOW, 307), "nether_brick_fence")
    for z in range(308, 329):
        if z != 318:
            rail(-10, z), rail(10, z)
    for z in range(308, 333):
        if z not in (318, 329):
            r.work((-10, LOW, z), "nether_brick_fence"), r.work((10, LOW, z), "nether_brick_fence")
    for x in (-3, 3):
        for z in (315, 321):
            for y in range(HIGH, vault(3) + 1):
                r.put(x, y, z, CTD + "giant_chain", shape="y", odd=str(y % 2 == 1).lower())
    # the cells: bars, a door that a lever opens, someone or what is left of them
    for n, (s, z, y) in enumerate(cells):
        inward, back = ("east", 18) if s < 0 else ("west", 18)
        put = lambda u, v, block, w=0, **state: r.put(s * u, y + w, z + v, block, **state)
        r.work((14 * s, y, z + 1, 14 * s, y + 2, z + 2), "iron_bars"), r.work((14 * s, y + 2, z), "iron_bars")
        r.work((14 * s, y, z, 14 * s, y + 1, z), "air")
        opened = str(n % 7 == 3).lower()
        for w, half in enumerate(("lower", "upper")):
            put(14, 0, "iron_door", w, facing=OPPOSITE[inward], half=half, hinge="left", open=opened, powered=opened)
        r.work((14 * s, y, z - 1, 14 * s, y + 2, z - 1), BRICK)
        put(13, -1, "lever", 1, face="wall", facing=inward, powered=opened)
        kind = n % 6
        if kind in (0, 3):
            put(18, 1, CTD + "chained_skeleton", facing=inward)
        elif kind == 1:
            put(18, 0, "hay_block", axis="y"), put(17, 0, "hay_block", axis="y"), put(18, 2, "cauldron")
        elif kind == 2:
            put(18, 1, CTD + "chained_skeleton", facing=inward), put(17, 2, "skeleton_skull", rotation=str(n % 16)), put(18, 0, "cobweb", 2)
        elif kind == 4:
            put(18, 2, CTD + "soul_jar", facing=inward), put(18, 0, "bone_block", axis="x"), put(17, 0, "cobweb", 0)
        else:
            put(18, 0, "decorated_pot", facing=inward), put(18, 2, "hay_block", axis="y"), put(17, 1, CTD + "blood_candles", facing=inward, lit="true")
        if kind != 1:
            put(18, 2, "cobweb", 2)
        if kind in (0, 2, 4):
            put(16, 1, "soul_lantern", 2, hanging="true", waterlogged="false")
    return furnish_dungeon(r)


def furnish_dungeon(r):
    for s, inward in ((-1, "east"), (1, "west")):
        for z in (310, 314, 322, 326):                                 # lanterns over the galleries
            r.set(12 * s, z - 318, "skull_lantern", w=LOW + 6 - HIGH), r.set(12 * s, z - 318, "skull_lantern", w=5)
            top = vault(12) - HIGH
            for w in range(6, top + 1):
                r.raw(12 * s, z - 318, "chain", w, axis="y")
        for u, v, drop in ((6, -7, 3), (7, 0, 9), (6, 7, 5)):          # cages over the fire
            top = vault(u) - HIGH
            r.cage(u * s, v, top, drop)
        r.set(3 * s, -11, "soul_brazier", "south"), r.set(3 * s, 11, "soul_brazier", "north")
        r.set(5 * s, 14, "demon_statue", "north")
        # the post of the guards
        r.rack(4 * s, -20, inward, "mortal_axe", "mortal_sabre")
        r.set(4 * s, -15, "blood_brazier", inward)
        r.set(3 * s, -20, "blood_cushion", "south")
    x, y, z = CORE                                                     # an old formation closes the wall to who does not slip behind the throne
    for a in (-24, 24):
        for c in (-24, 24):
            r.put(x + a, y, z + c, CTD + "formation_flag", lit="true")
    r.put(x, y, z, CTD + "formation_core", lit="true")
    r.blocks[CORE] += ('{Ancient:1b,OwnerName:"",OwnerXp:13500,Radius:24,Height:64,Zone:"round",CornerLost:-1L,Breached:0,EffectData:{Disguise:{Template:"%s",X:0,Y:46,Z:-33}},'
                       'Inventory:{Size:2,Items:[{Slot:0,id:"ctdmod:formation_plan",count:1,components:{"ctdmod:formation":"ctdmod:concealment"}}]}}' % CLOSED)
    r.lantern(0, -17, 4)
    r.set(-4, -19, "war_table", "east"), r.set(4, -19, "soul_jar", "west")
    # the place in the middle: where they are questioned
    r.set(0, 0, "blood_altar", "north")
    for u, v in ((-2, -1), (2, -1), (-2, 1), (2, 1)):
        r.set(u, v, "blood_candles", "north", lit="true")
    # the sealed one: a demon on a black stone, held from every side
    colour = {"o": "bone_block", "k": "black_concrete", "E": "shroomlight", "c": "crying_obsidian", "h": "polished_blackstone"}
    for y, row in zip(range(62, 54, -1), ("h.......h", "hh.....hh", ".hooooohh"[:8] + ".", "..ooooo..", "..kEoEk..", "..ookoo..", "..kokok..", ".ccccccc.")):
        for x, k in zip(range(-4, 5), row):
            if k != ".":
                r.work((x, y, 341, x, y, 343), colour[k])
    for x in (-1, 1):
        r.raw(x, 21, "light", 3, level="9")
    for x in range(-4, 5):
        for y in range(HIGH, 62 - (abs(x) > 2) - (abs(x) > 3)):
            r.work((x, y, 333), "iron_bars") if x % 2 else r.work((x, y, 333), "chain", axis="y")      # never side by side: one sees between them
    for x in (-5, 5):
        r.work((x, HIGH, 333, x, 60, 333), "obsidian")
    for s in (-1, 1):
        r.set(5 * s, 17, "soul_brazier", "north"), r.set(5 * s, 24, "soul_brazier", "north")
    for x in range(-6, 7):                                             # over its brow, and over its mouth
        for y in (HIGH + 1, HIGH + 5):
            r.put(x, y, 340, CTD + "giant_chain", shape="x", odd=str(x % 2 == 1).lower())
    return r


ROOMS = [stairs(), throne_room(), dungeon(), forbidden_library(), seclusion(), watch_of_souls(), *prison(), *poisons(), guardhouse("garde_est", False), guardhouse("garde_ouest", True),
         armoury(), infernal_forge(), *shadows(), arena(), *terraces()]


def seal(world):
    """The three blocks that close the wall behind the throne, as a structure: what the concealment shows."""
    text = lambda t: struct.pack(">H", len(t)) + t.encode()
    ints = lambda name, *n: b"\x09" + text(name) + b"\x03" + struct.pack(f">i{len(n)}i", len(n), *n)
    number = lambda name, n: b"\x03" + text(name) + struct.pack(">i", n)
    many = lambda name, all_: b"\x09" + text(name) + b"\x0a" + struct.pack(">i", len(all_)) + b"".join(a + b"\0" for a in all_)
    data = (b"\x0a\0\0" + number("DataVersion", 3955) + ints("size", 1, 3, 1) + many("palette", [b"\x08" + text("Name") + text("minecraft:" + RED)])
            + many("blocks", [ints("pos", 0, y, 0) + number("state", 0) for y in range(3)]) + many("entities", []) + b"\0")
    path = Path(world) / "datapacks/interieurs_culte/data" / (CLOSED.replace(":", "/structure/") + ".nbt")
    path.parent.mkdir(parents=True)
    path.write_bytes(gzip.compress(data, mtime=0))


def install(world, x, y, z):
    """The plan of the fortress starts one block lower and twenty further than the point where it was laid."""
    write(world, x, y - 1, z + 20, ROOMS, "interieurs_culte", "interieurs_culte", "Intérieurs du culte démoniaque", (0, 1, -20))
    seal(world)


if __name__ == "__main__":
    install(sys.argv[1], *map(int, sys.argv[2:5]))
