"""Draws the furniture of the demonic cult: bone, black iron, dark blood, violet silk; soul blue against red fire.

    py tools/decor/demonic_cult_blocks.py

Same rules and same tools as alchemy_room_blocks.py. What can be lit has two models, `name` and `name_out`.
"""
import math

import alchemy_room_blocks as base
from alchemy_room_blocks import ASSETS, CLEAR, DATA, GLOW, RAMP, SIDES, animated, flat, grain, noise, plain, rgb, shade, states, write

RAMP.update({name: [rgb(c) for c in codes.split()] for name, codes in {
    "bone": "4a3b38 7c6a5c a99a80 d3c8a8 f1ead2",
    "iron": "0d0c12 17161f 25232f 383546 55506a",
    "blood": "22060f 430a17 6f0f1e 9c1a28 cc3a3a",
    "night": "150a22 26103b 3c1a58 5a2c7e 8248aa",
    "venom": "10261a 1c4426 2f6e2e 5aa03a 9fd45a",
    "steel": "1b1c26 30323f 4d5162 757a8d aeb4c4",
    "hide": "3d2620 5d3b2c 83583f a87c5b cba582",
}.items()})
GLOW.update({name: [rgb(c) for c in codes.split()] for name, codes in {
    "blood": "7a0c1c b81a26 ee3b36 ff9a7a", "soul": "1558a8 2a93dc 6fd6f5 e2ffff", "venom": "2c7a24 5cb82e a5ec4e f0ffc0"}.items()})

LIT = {"blood_brazier", "soul_brazier", "skull_lantern", "blood_candles"}
BLOCKS = ["blood_brazier", "soul_brazier", "skull_lantern", "blood_candles", "demon_banner", "demon_pelt", "blood_cushion", "bone_weapon_rack",
          "war_drum", "blood_altar", "demon_mask", "ancestor_tablet", "forbidden_tome", "poison_cauldron", "poison_shelf", "war_table",
          "hanging_cage", "smith_rack", "demon_statue", "soul_jar", "demon_throne", "great_bellows", "chained_skeleton"]
FRONT = ("north", "south")


class Model(base.Model):
    def save(self):
        """Two faces in the same plane would flicker: the later box comes out by a hair."""
        for i, late in enumerate(self.boxes):
            for early in self.boxes[:i]:
                if late["turn"] or early["turn"]:
                    continue
                for axis, far in SIDES.values():
                    side, others = "b" if far else "a", [k for k in range(3) if k != axis]
                    if late[side][axis] == early[side][axis] and all(min(late["b"][k], early["b"][k]) > max(late["a"][k], early["a"][k]) for k in others):
                        plane = list(late[side])
                        plane[axis] = round(plane[axis] + (.02 if far else -.02), 2)
                        late[side] = tuple(plane)
        super().save()


def picture(rows, key):
    """A painter from a drawing: one letter per texel, a dot for nothing."""
    return lambda u, v, w, h, side: CLEAR if rows[v][u if side != "north" else w - 1 - u] == "." else key[rows[v][u if side != "north" else w - 1 - u]]


def bone(u, v, w, h, side):
    k = 3 if side == "up" else 2 + (u == 0 or v == 0) - (v == h - 1 and h > 2) - (u == w - 1 and w > 2)
    return shade("bone", k - (noise(u, v, w, h) > .86))


def skull(m, x, y, z, eyes=None):
    """Five wide, five high, five deep, looking south; `eyes`: the glow in its sockets."""
    def face(u, v, w, h, side):
        if side == "south" and (v in (1, 2) and u in (0, 1, 3, 4) or v == 3 and u == 2):
            return shade("iron", 0)
        return bone(u, v, w, h, side)
    m.box(x, y + 1, z, 5, 4, 5, face)
    m.box(x + .5, y, z + 1, 4, 1, 4, lambda u, v, w, h, s: shade("iron", 0) if s == "south" and u % 2 else shade("bone", 3))
    if eyes:
        for a in (.4, 3.4):
            m.box(x + a, y + 2.2, z + 5.05, 1.2, 1.2, 0, None, glow=(f"glow_{eyes}", 16, 16), only=("south",))


def horns(m, x, y, z, wide, ramp="bone"):
    """A pair that leaves the sides of a head `wide` wide, then rises."""
    tip = lambda u, v, w, h, s: shade(ramp, 4 if v == 0 else 3 - (v > h / 2))
    for side in (0, 1):
        a = x + wide if side else x - 2
        m.box(a, y, z, 2, 1.5, 1.5, plain(ramp, 1))
        m.box(a + (1 if side else -.5), y + .5, z, 1.5, 3, 1.5, tip)
        m.box(a + (.8 if side else .2), y + 3.2, z + .2, 1, 2, 1, flat(shade(ramp, 4)))


# ---------------------------------------------------------------- fire and light
def brazier(kind):
    for lit in (True, False):
        m = Model(f"{kind}_brazier" + ("" if lit else "_out"), "minecraft:block/polished_blackstone", occlusion=False)
        for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)):              # tusks for legs, turned outwards
            m.box(x + (.8 if x < 8 else -.8), .3, z, 2, 9, 2, lambda u, v, w, h, s: shade("bone", 4 - v * 3 // h - (u == w - 1)), turn=("z", -22.5 if x < 8 else 22.5))
        m.box(6, 0, 6, 4, 10, 4, plain("iron", 2)).box(5, 0, 5, 6, 1, 6, plain("iron", 1)).box(5, 6, 5, 6, 1, 6, plain("gold", 1))
        m.box(3, 9, 3, 10, 2, 10, plain("iron", 1))
        rim = lambda u, v, w, h, s: shade("gold", 2 + (u % 3 == 0)) if v == 0 and s != "up" else shade("iron", 2 + (u % 4 == 1 and v == 2)) if s != "up" else shade("iron", 1)
        m.box(2, 11, 2, 12, 4, 12, rim)
        for x in (1, 13):
            for z in (1, 13):
                m.box(x, 12, z, 2, 6, 2, lambda u, v, w, h, s: shade("bone", 4 - v // 2))
        skull(m, 5.5, 9.5, 10.5, kind if lit else None)
        if lit:
            m.box(3, 15.1, 3, 10, 0, 10, None, glow=(f"coals_{kind}", 16, 16), only=("up",))
            for angle in (45, -45):
                m.box(0, 15, 8, 16, 16, 0, None, turn=("y", angle), glow=(f"flame_{kind}", 16, 16), only=FRONT)
        else:
            m.box(3, 15.1, 3, 10, 0, 10, lambda u, v, w, h, s: shade("iron", 1 + int(noise(u // 2, v // 2) * 3)), only=("up",))
        m.save()


def skull_lantern():
    for lit in (True, False):
        m = Model("skull_lantern" + ("" if lit else "_out"), "minecraft:block/bone_block_side")
        m.box(7.5, 13, 7.5, 1, 3, 1, plain("iron", 3)).box(5, 12, 5, 6, 1, 6, plain("iron", 2))
        def face(u, v, w, h, side):
            if side == "south" and (v in (2, 3) and u in (1, 2, 5, 6) or v in (4, 5) and u in (3, 4)):
                return CLEAR if v < 4 else shade("iron", 0)
            if side in ("east", "west") and v in (2, 3) and u in (3, 4):
                return CLEAR
            return bone(u, v, w, h, side)
        m.box(4, 5, 4, 8, 7, 8, face)
        m.box(5, 2, 5, 6, 2, 6, lambda u, v, w, h, s: shade("iron", 0) if s != "up" and v == 0 and u % 2 else bone(u, v, w, h, s))
        if lit:
            m.box(4.3, 4, 4.3, 7.4, 7.5, 7.4, None, glow=("glow_blood", 16, 16), skip=("up",))
        else:
            m.box(4.3, 4, 4.3, 7.4, 7.5, 7.4, flat(shade("iron", 0)), skip=("up",))
        horns(m, 4, 9, 7, 8)
        m.box(7.5, -1, 7.5, 1, 3, 1, plain("blood", 2)).box(7, -4, 7, 2, 3, 2, lambda u, v, w, h, s: shade("blood", 3 - (u + v) % 2))
        m.save()


def blood_candles():
    for lit in (True, False):
        m = Model("blood_candles" + ("" if lit else "_out"), "minecraft:block/red_candle")
        m.box(1, 0, 2, 14, .6, 12, lambda u, v, w, h, s: CLEAR if s == "up" and noise(u, v, 5) > .8 and min(u, v, w - 1 - u, h - 1 - v) == 0 else shade("blood", 2 + (noise(u // 2, v // 2) > .6)))
        skull(m, 5.5, .5, 8)
        wax = lambda u, v, w, h, s: shade("blood", 4 if s == "up" or v == 0 else 3 if noise(u, v // 3, w) > .5 else 2)
        for i, (x, z, w, h) in enumerate(((2, 4, 3, 9), (6.5, 3, 3, 12), (11, 4, 3, 7), (1.5, 9, 2, 5), (12, 9.5, 2, 4), (7, 9.5, 2, 3))):
            y = 5.5 if i == 5 else .5
            m.box(x, y, z, w, h, w, wax).box(x + w / 2 - .25, y + h, z + w / 2 - .25, .5, 1, .5, flat(shade("iron", 0)))
            if lit:
                for angle in (45, -45):
                    m.box(x + w / 2 - 1.5, y + h + .5, z + w / 2, 3, 4, 0, None, turn=("y", angle), glow=("candle_blood", 3, 4), only=FRONT)
        m.save()


# ---------------------------------------------------------------- walls and seats
def demon_banner():
    """Three blocks high like the temple banner; the block stands in the middle."""
    m = Model("demon_banner", "minecraft:block/black_wool")
    m.box(-1, 30, 0, 18, 1.5, 2, lambda u, v, w, h, s: shade("bone", 3 - (u % 5 == 0) - v))
    for x in (-2, 16):
        m.box(x, 29.5, 0, 2, 2.5, 2, plain("bone", 3))
    skull(m, 5.5, 26.8, 1.2)
    face = ("#..........#", "##........##", "##........##", ".##......##.", ".###.##.###.", "..########..", "..########..", ".##########.", ".#..####..#.",
            ".##..##..##.", ".####..####.", "..########..", "..#.#..#.#..", "...#.##.#...", "...######...", "....####....")
    def silk(u, v, w, h, side):
        a = min(u, w - 1 - u)
        if v > h - 9 and v - (h - 9) > 2 + 6 * abs(math.sin(u * 1.1 + .4)):   # torn at the bottom
            return CLEAR
        if a == 0:
            return shade("blood", 2 + v % 2)
        if 9 <= v < 25 and 1 <= u - 0 <= 12 and face[v - 9][min(11, max(0, u - 1))] == "#":
            return shade("blood", 4 - (v - 9) // 6)
        if v in (5, 6, 28, 29) and 2 < u < w - 3:
            return shade("gold", 2 - v % 2)
        if v >= 31 and u in (4, 6, 7, 9) and v % 3:                     # a spell that runs down
            return shade("blood", 3)
        return shade("night", 1 + (u < w // 2) - (noise(u, v // 6) > .75))
    m.box(1, -15, 1, 14, 45, 0, silk, only=FRONT)
    chain = lambda u, v, w, h, s: shade("iron", 4 if v % 3 == 0 else 3) if v % 3 != 1 else CLEAR
    m.box(-.5, 12, 1.4, 1, 18, 0, chain, only=FRONT).box(15.5, 12, 1.4, 1, 18, 0, chain, only=FRONT)
    m.save()


def demon_mask():
    m = Model("demon_mask", "minecraft:block/red_nether_bricks")
    red = lambda u, v, w, h, s: shade("blood", 3 + (v == 0) - (v > h * .6) - (noise(u, v, 3) > .85))
    m.box(3, 2, 0, 10, 12, 3, red).box(4, 1, 1, 8, 12, 3, red).box(5, 0, 1, 6, 1, 2.8, plain("iron", 2))
    m.box(3.5, 9.5, 3.5, 4, 1.5, 1.5, plain("blood", 4), turn=("z", -22.5)).box(8.5, 9.5, 3.5, 4, 1.5, 1.5, plain("blood", 4), turn=("z", 22.5))
    for x in (4.5, 9.5):
        m.box(x, 7.5, 4.05, 2, 1.5, 0, None, glow=("glow_blood", 16, 16), only=("south",))
    m.box(7, 5, 3.5, 2, 3.5, 1.5, plain("blood", 3))
    m.box(5, 2, 4.02, 6, 2.5, 0, lambda u, v, w, h, s: shade("bone", 4) if (u in (0, 5)) or v == 0 and u % 2 else shade("iron", 0), only=("south",))
    for x in (4.5, 10.5):
        m.box(x, 3, 4, 1, 3, 1, plain("bone", 3))
    for x, angle in ((1.5, 22.5), (12.5, -22.5)):
        m.box(x, 11, 1.3, 2, 5, 2, lambda u, v, w, h, s: shade("gold", 4 - v * 3 // h), turn=("z", angle))
    m.box(7, 11.5, 3.6, 2, 2, .8, plain("gold", 2))
    m.save()


def blood_cushion():
    m = Model("blood_cushion", "minecraft:block/black_wool")
    cloth = lambda u, v, w, h, s: shade("night" if v else "blood", 2 + (u % 3 == 0))
    m.box(1, 0, 4, 14, 3, 8, cloth, skip=("up",)).box(4, 0, 1, 8, 3, 14, cloth, skip=("up",)).box(2, 0, 2, 12, 3, 12, cloth, skip=("up",))
    def top(u, v, w, h, side):
        a, b, d = min(u, w - 1 - u), min(v, h - 1 - v), math.hypot(u - 6.5, v - 6.5)
        if a == 0 and b < 3 or b == 0 and a < 3 or a + b < 2:
            return CLEAR
        if d > 5.8:
            return shade("blood", 3 - (u + v) % 2)
        return shade("night", 2 + (u + v < 11) - (noise(u, v, 8) > .8))
    m.box(1, 3, 1, 14, 0, 14, top, only=("up",))
    m.box(4, 3, 4, 8, 1, 8, lambda u, v, w, h, s: shade("blood", 2 + (v == 0)) if s != "up" else shade("gold", 2) if min(u, v, 7 - u, 7 - v) == 0 else shade("blood", 1 + (u + v < 7)))
    m.box(4, 4.05, 4, 8, 0, 8, None, glow=("claw_rune", 8, 8), only=("up",))
    m.save()


def demon_pelt():
    """The hide thrown over a seat, its head hanging in front."""
    m = Model("demon_pelt", "minecraft:block/black_wool")
    fur = lambda u, v, w, h, s: shade("iron", 1 + int(noise(u, v // 2, w) * 3)) if s != "up" else shade("night" if noise(u, v, 21) > .8 else "iron", 1 + int(noise(u, v // 3, 22) * 2.9))
    m.box(0, 0, 0, 16, 3, 16, fur).box(2, 3, 1, 12, 1, 12, lambda u, v, w, h, s: shade("blood", 2 + (min(u, w - 1 - u) == 0 or v == 0) - (s == "up" and noise(u, v, 23) > .7)))
    m.box(4, -2.5, 15.5, 8, 5, 3, fur)
    m.box(5, -4.5, 17, 6, 3, 3, lambda u, v, w, h, s: shade("bone", 4) if v == h - 1 and u % 2 == 0 and s != "up" else fur(u, v, w, h, s))
    for x in (5, 9.5):
        m.box(x, .6, 18.55, 1.5, 1, 0, None, glow=("glow_blood", 16, 16), only=("south",))
    horns(m, 4, 1, 16, 8)
    for x in (-1.5, 15.5):
        m.box(x, -5, 3, 2, 7, 4, fur).box(x, -6, 3, 2, 1, 4, lambda u, v, w, h, s: shade("bone", 3) if u % 2 == 0 else CLEAR)
    m.save()


# ---------------------------------------------------------------- arms and war
def bone_weapon_rack():
    """The cradles are where those of the sword rack are: the same renderer lays the weapons."""
    m = Model("bone_weapon_rack", "minecraft:block/bone_block_side")
    m.box(1, 1, 7.2, 14, 2, 1.6, plain("iron", 2))
    m.box(4, 8, 7.2, 8, 1, 1, plain("iron", 1))
    for x in (2, 12):
        m.box(x, 0, 4, 2, 1, 9, plain("iron", 2)).box(x, 1, 7, 2, 13, 2, lambda u, v, w, h, s: shade("bone", 3 - (v % 4 == 3) * 2 + (u == 0)))
        for y in (4, 10):
            m.box(x, y, 9, 2, 1, 4, bone).box(x, y + 1, 12, 2, 2, 1, flat(shade("bone", 4)))
            m.box(x, y + 1, 10, 2, .3, 2, flat(shade("blood", 2)), only=("up",))
        m.box(x + (-1.5 if x < 8 else 1.5), 13, 7.2, 1.6, 3.5, 1.6, plain("bone", 3), turn=("z", 22.5 if x < 8 else -22.5))
    skull(m, 5.5, -.5, 8.5, "blood")
    m.save()


def war_drum():
    """Its skin looks south; a click strikes it."""
    m = Model("war_drum", "minecraft:block/crimson_planks", occlusion=False)
    for x in (1, 13):
        m.box(x, 0, 2, 2, 7, 12, grain("iron", 5, 2)).box(x, 0, 1, 2, 2, 14, plain("iron", 1))
    m.box(1, 2, 7, 14, 1, 2, plain("iron", 3))
    wood = lambda u, v, w, h, s: shade("gold", 2) if (v if s in ("up", "down") else u) in (1, 10) else shade("blood", 2 + (noise(u, v // 4, 6) > .6) + (s == "up"))
    m.box(4, 4, 2, 8, 18, 12, wood).box(-1, 9, 2, 18, 8, 12, wood).box(1.5, 6.5, 2, 13, 13, 12, wood)
    def skin(u, v, w, h, side):
        x, y = u - 8.5, v - 8.5
        d = max(abs(x), abs(y), (abs(x) + abs(y)) * .73)
        if d > 9:
            return CLEAR
        if d > 7.6:
            return shade("gold", 3) if (u + v) % 3 == 0 else shade("iron", 1)
        eye, horn, jaw = abs(abs(x) - 2.5) < 1.1 and abs(y) < 1.1, abs(abs(x) - 4) < 1 and -6 < y < -2, abs(x) < 4 and 2 < y < 4 and u % 2
        return shade("blood", 2) if eye or horn or jaw else shade("hide", 3 + (d < 4) - (noise(u, v, 4) > .8))
    for z, side in ((14.1, "south"), (1.9, "north")):
        m.box(-1, 4, z, 18, 18, 0, skin, only=(side,))
    for x in (-1.5, 15.5):
        m.box(x, 12, 7, 2, 2, 2, plain("gold", 2)).box(x, 7, 7.5, 2, 5, 1, lambda u, v, w, h, s: shade("blood", 4 - v // 2))
    m.box(0, 22, 7, 16, 1, 1, bone).box(-1, 21.5, 6.5, 2, 2, 2, bone).box(15, 21.5, 6.5, 2, 2, 2, bone)
    m.save()


def war_table():
    """Tables side by side make one long map."""
    m = Model("war_table", "minecraft:block/dark_oak_planks")
    for x in (1, 13):
        for z in (1, 13):
            m.box(x, 0, z, 2, 9, 2, lambda u, v, w, h, s: shade("bone", 1 + (u == 0) + (v < 2)))
    m.box(0, 9, 0, 16, 2, 16, {"all": lambda u, v, w, h, s: shade("iron", 2 - v), "up": lambda u, v, w, h, s: shade("hide", 3 - (noise(u // 3, v // 3, 9) > .6) - 2 * (abs(v - 8 - 2 * math.sin(u * math.pi / 8)) < .8))})
    peak = lambda u, v, w, h, s: shade("iron", 3 + (s == "up"))
    for x, z, w in ((2, 2, 4), (11, 11, 3)):
        m.box(x, 11, z, w, 1, w, peak).box(x + 1, 12, z + 1, w - 2, 1.5, w - 2, peak)
    for x, z, ramp in ((9, 3, "blood"), (12, 5, "blood"), (3, 11, "night"), (6, 12.5, "night"), (8, 6, "blood")):
        m.box(x, 11, z, 1, 3, 1, flat(shade("bone", 3))).box(x + 1, 12.4, z + .5, 2, 1.6, 0, flat(shade(ramp, 3)), only=FRONT)
    m.box(8.5, 11, 10, .6, 5, .6, plain("iron", 4), turn=("z", 22.5)).box(6.9, 15, 9.6, 2, .7, 1.4, plain("gold", 2), turn=("z", 22.5))
    m.save()


def smith_rack():
    m = Model("smith_rack", "minecraft:block/dark_oak_planks")
    m.box(0, 1, 0, 16, 14, 1, grain("wood", 31, 1)).box(0, 13, 1, 16, 1, 1, plain("iron", 3)).box(0, 1, 0, 1, 14, 1.5, plain("iron", 2)).box(15, 1, 0, 1, 14, 1.5, plain("iron", 2))
    hammer = ("#####", "#####", "..|..", "..|..", "..|..", "..|..", "..|..", "..|..", "..|..")
    tongs = ("#..#", "#..#", ".##.", ".##.", "#..#", "#..#", "#..#", "#..#", "#..#", "#..#")
    blade = ("..#", ".##", ".##", ".##", ".##", ".##", ".##", "|||", ".|.", ".|.")
    key = {"#": shade("silver", 2), "|": shade("hide", 4)}
    for x, y, art in ((1, 3, hammer), (7, 2.5, tongs), (12, 2.5, blade)):
        m.box(x, y, 2, len(art[0]), len(art), .8, picture(art, key), only=FRONT)
    m.box(1, 10, 1.5, 5, 2, 2, plain("silver", 1))
    m.save()


# ---------------------------------------------------------------- rites
def blood_altar():
    m = Model("blood_altar", "minecraft:block/polished_blackstone")
    m.box(1, 0, 1, 14, 2, 14, plain("iron", 2)).box(3, 2, 3, 10, 7, 10, lambda u, v, w, h, s: shade("blood", 3) if u in (3, 6) and v < 3 + u else shade("iron", 1 + (noise(u, v, 12) > .7)))
    m.box(0, 9, 0, 16, 3, 16, {"all": lambda u, v, w, h, s: shade("gold", 2 + (u % 4 == 0)) if v == 0 else shade("iron", 2), "up": lambda u, v, w, h, s: shade("iron", 3 - (max(abs(u - 7.5), abs(v - 7.5)) > 7))})
    m.box(2, 12.05, 2, 12, 0, 12, None, glow=("blood_pool", 16, 16), only=("up",))
    for x in (1, 13):
        for z in (1, 13):
            m.box(x, 12, z, 2, 5, 2, lambda u, v, w, h, s: shade("bone", 4 - v // 2)).box(x + .5, 17, z + .5, 1, 2, 1, flat(shade("bone", 4)))
    m.box(6, 17, 6, 4, 4, 4, None, turn=("y", 45), glow=("glow_blood", 16, 16)).box(6.5, 16, 6.5, 3, 6, 3, None, glow=("glow_blood", 16, 16))
    skull(m, 5.5, 3.5, 11, "blood")
    m.save()


def ancestor_tablet():
    m = Model("ancestor_tablet", "minecraft:block/polished_blackstone")
    m.box(3, 0, 4, 10, 2, 8, plain("iron", 2)).box(4, 2, 5, 8, 1, 6, plain("gold", 1))
    def slab(u, v, w, h, side):
        if side != "south":
            return shade("iron", 1 + (v == 0))
        return shade("gold", 2) if min(u, w - 1 - u, v) == 0 else shade("blood", 1)
    m.box(5, 3, 7, 6, 11, 2, slab)
    m.box(6, 4, 9.05, 4, 9, 0, None, glow=("tablet_rune", 16, 16), only=("south",))
    m.box(4, 13, 6.5, 8, 1, 3, plain("gold", 2)).box(6, 14, 7, 4, 1, 2, plain("iron", 3))
    horns(m, 5.5, 14, 7.2, 5)
    m.save()


def forbidden_tome():
    m = Model("forbidden_tome", "minecraft:block/bone_block_side")
    m.box(4, 0, 4, 8, 1, 8, plain("iron", 2)).box(6.5, 1, 6.5, 3, 9, 3, lambda u, v, w, h, s: shade("bone", 3 - 2 * (v % 3 == 2) + (u == 0)))
    for x in (3.5, 10.5):                                              # hands that hold the book
        m.box(x, 7, 5, 2, 3, 6, lambda u, v, w, h, s: shade("bone", 3) if u % 2 == 0 or v == 0 else CLEAR)
    m.box(1, 10, 3, 14, 1, 10, plain("blood", 2), turn=("x", 22.5))
    leaf = lambda u, v, w, h, s: shade("hide", 4) if s != "up" else shade("hide", 2) if u == 6 or v % 2 and u % 7 and noise(u, v, 14) > .35 else shade("hide", 4)
    m.box(1.7, 11, 3.6, 12.6, 1, 8.8, leaf, turn=("x", 22.5))
    m.box(4, 13, 4.5, 8, 0, 8, None, turn=("x", 22.5), glow=("claw_rune", 8, 8), only=("up",))
    chain = lambda u, v, w, h, s: shade("iron", 4) if v % 3 != 1 else CLEAR
    for x in (1.2, 14.6):
        m.box(x, 0, 8, 0, 10, 1, chain, only=("east", "west"))
    m.save()


def soul_jar():
    m = Model("soul_jar", "minecraft:block/polished_blackstone")
    clay = lambda u, v, w, h, s: shade("iron", 2 + (v == 0) + (u < 3) - (u > w - 3) - (noise(u, v, 15) > .85))
    m.box(4, 0, 4, 8, 1, 8, clay).box(3, 1, 3, 10, 10, 10, clay).box(2, 3, 4, 12, 6, 8, clay).box(4, 3, 2, 8, 6, 12, clay)
    m.box(4, 11, 4, 8, 1, 8, plain("gold", 1)).box(3.5, 12, 3.5, 9, 2, 9, plain("blood", 2)).box(6, 14, 6, 4, 1.5, 4, plain("bone", 3))
    m.box(4, 2.5, 14.05, 8, 7, 0, None, glow=("soul_face", 8, 7), only=("south",))
    paper = lambda u, v, w, h, s: shade("blood", 3) if u == 1 and v % 3 else shade("cloth", 4)
    m.box(4.5, 8, 14.2, 3, 5, 0, paper, only=FRONT, turn=("z", 22.5))
    cord = lambda u, v, w, h, s: shade("blood", 3 + (u % 2))
    m.box(2.8, 10, 2.8, 10.4, 1, 10.4, cord, skip=("up", "down"))
    m.save()


def demon_statue():
    """Two blocks high, one knee on the ground, the hands on its sword."""
    m = Model("demon_statue", "minecraft:block/polished_blackstone", occlusion=False)
    stone = lambda u, v, w, h, s: shade("iron", 2 + (s == "up") + (u == 0 or v == 0) - (v > h * .7) - (noise(u, v, w, h) > .85))
    gilt = plain("gold", 1)
    m.box(1, 0, 1, 14, 2, 14, plain("iron", 1)).box(2, 2, 2, 12, 1, 12, gilt)
    m.box(3, 3, 6, 4, 4, 8, stone).box(9, 3, 9, 4, 7, 4, stone).box(9, 7, 5, 4, 3, 7, stone).box(3, 3, 3, 4, 3, 5, stone)
    m.box(4, 7, 4, 8, 3, 6, gilt).box(4, 10, 4, 8, 8, 6, stone).box(5, 12, 9.6, 6, 5, .8, plain("blood", 2))
    for x in (1, 12):
        m.box(x, 14.5, 4, 3, 4, 6, plain("blood", 2)).box(x, 18.5, 5, 1.5, 2, 1.5, plain("bone", 3)).box(x + .5, 9, 5, 2.5, 6, 3.5, stone).box(x + (.5 if x < 8 else 0), 9, 8, 2.5, 2.5, 4.5, stone)
    m.box(5, 9.2, 11.5, 6, 2.5, 2.5, stone)
    m.box(7.2, 3, 12, 1.6, 9, 1, lambda u, v, w, h, s: shade("iron", 4 - u)).box(5.5, 11.5, 12, 5, 1, 1.4, gilt).box(7.4, 12, 12, 1.2, 3.5, 1.2, plain("blood", 2))
    m.box(5.5, 18, 5, 5, 5.5, 5, stone).box(5.2, 17.5, 9, 5.6, 2, 1.5, lambda u, v, w, h, s: shade("bone", 4) if v == 0 and u % 2 == 0 else shade("iron", 1))
    for x in (5.9, 8.6):
        m.box(x, 20.3, 10.05, 1.5, 1, 0, None, glow=("glow_blood", 16, 16), only=("south",))
    horns(m, 5.5, 21.5, 7, 5)
    m.box(4, 9, 2.8, 8, 9, 1, lambda u, v, w, h, s: shade("night", 2 + (u % 3 == 0)))
    m.save()


# ---------------------------------------------------------------- poisons and prisons
def poison_cauldron():
    m = Model("poison_cauldron", "minecraft:block/polished_blackstone")
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)):
        m.box(x, 0, z, 2, 4, 2, plain("bone", 2))
    iron = lambda u, v, w, h, s: shade("iron", 3 + (v == 0) - (v > h * .6) - (u == w - 1)) if s != "up" else shade("iron", 1)
    m.box(2, 4, 2, 12, 7, 12, iron).box(1, 5, 3, 14, 5, 10, iron).box(3, 5, 1, 10, 5, 14, iron)
    rim = lambda u, v, w, h, s: shade("iron", 4 - (u % 4 == 0))
    m.box(1, 11, 1, 14, 2, 2, rim).box(1, 11, 13, 14, 2, 2, rim).box(1, 11, 3, 2, 2, 10, rim).box(13, 11, 3, 2, 2, 10, rim)
    m.box(3, 11.6, 3, 10, 0, 10, None, glow=("venom_pool", 16, 16), only=("up",))
    for x, z, h in ((3, 13.1, 5), (6, 15.1, 4), (11, 13.1, 6)):        # what has run over
        m.box(x, 11 - h + (z > 14) * 0, z + (1.95 if z < 14 else 0), 1.5, h, 0, None, glow=("glow_venom", 16, 16), only=("south",))
    m.box(4, .2, 4, 8, 1.5, 8, lambda u, v, w, h, s: shade("wood", 1 + (u + v) % 3)).box(5, 1.8, 5, 6, 0, 6, None, glow=("coals_blood", 16, 16), only=("up",))
    m.box(10, 11, 5, 1, 9, 1, bone, turn=("z", -22.5))
    skull(m, 5.5, 5.5, 11, "venom")
    m.save()


def poison_shelf():
    m = Model("poison_shelf", "minecraft:block/dark_oak_planks")
    wood = lambda seed: grain("iron", seed, 2, True)
    m.box(0, 0, 0, 1, 16, 7, wood(1)).box(15, 0, 0, 1, 16, 7, wood(2)).box(1, 0, 0, 14, 16, 1, grain("wood", 3, 0))
    for y in (0, 8):
        m.box(1, y, 1, 14, 1, 6, grain("iron", 4 + y, 2))
    def flask(x, y, z, kind, h=3):
        m.box(x, y, z, 3, h, 3, None, glow=(f"glow_{kind}", 16, 16), skip=("down",))
        m.box(x + 1, y + h, z + 1, 1, 1.5, 1, plain("bone", 2)).box(x - .1, y + h - .6, z - .1, 3.2, .7, 3.2, plain("iron", 3))
    flask(1.5, 9, 2.5, "venom"); flask(11, 9, 2.5, "blood", 4); flask(6, 1, 3, "venom", 4)
    skull(m, 5.5, 8.8, 1.5)
    m.box(1.5, 1, 2, 3.5, 4, 4, lambda u, v, w, h, s: shade("night", 3 - (v == 1))).box(2, 5, 2.5, 2.5, 1, 3, plain("hide", 3))
    m.box(10, 1, 2, 4, 2, 4, plain("hide", 2)).box(10.5, 3, 2.5, 3, 2, 3, lambda u, v, w, h, s: shade("venom", 2 + (u + v) % 2))
    m.save()


def hanging_cage():
    m = Model("hanging_cage", "minecraft:block/chain")
    m.box(7, 13, 7, 2, 3, 2, plain("iron", 3)).box(2, 12, 2, 12, 1, 12, plain("iron", 2)).box(4, 13, 4, 8, .7, 8, plain("iron", 3)).box(2, -7, 2, 12, 1, 12, plain("iron", 2))
    bars = lambda u, v, w, h, s: shade("iron", 4 - (v % 6 == 5)) if u % 3 == 0 or v in (6, 13) else CLEAR
    for z in (2.5, 13.5):
        m.box(3, -6, z, 10, 18, 0, bars, only=FRONT).box(z, -6, 3, 0, 18, 10, bars, only=("east", "west"))
    for x in (2, 13):
        for z in (2, 13):
            m.box(x, -6, z, 1, 18, 1, plain("iron", 3))
    skull(m, 5.5, 1.5, 6)
    m.box(6.5, -5, 5, 3, 7, 2, lambda u, v, w, h, s: shade("bone", 3) if v % 2 == 0 or u == 1 else CLEAR)
    m.box(4, -6, 7, 8, 1, 1.5, bone).box(5, -6, 9, 1.5, 1, 4, bone)
    for x in (3, 12):
        m.box(x, -9.5, 7.5, 1, 2.5, 1, plain("iron", 3))
    m.save()


# ---------------------------------------------------------------- the throne, the bellows and the dead of the prisons
def great_skull(m, x, y, z, k, eyes="blood"):
    """`skull`, k times as big, with a jaw full of teeth and lit sockets; (x, y, z) is its lower back corner."""
    def face(u, v, w, h, side):
        a, b = u // k, v // k
        if side == "south" and (b in (1, 2) and a in (0, 1, 4, 5) or b == 3 and a in (2, 3)):
            return shade("iron", 0)
        return bone(u, v, w, h, side)
    m.box(x, y + 2 * k, z, 6 * k, 5 * k, 5 * k, face)
    m.box(x + .5 * k, y + k, z + k, 5 * k, k, 4 * k, lambda u, v, w, h, s: shade("iron", 0) if s == "south" and u % k == 0 else shade("bone", 4 - (v > h / 2)))
    m.box(x + k, y, z + k, 4 * k, k, 3.6 * k, bone)
    for a in (.4, 4.4):
        m.box(x + a * k, y + 4.3 * k, z + 5 * k + .05, 1.3 * k, 1.2 * k, 0, None, glow=(f"glow_{eyes}", 16, 16), only=("south",))


def demon_throne():
    """Three blocks wide, almost six high: a seat of black iron under a horned skull, before a fan of five blades. One sits on it."""
    m = Model("demon_throne", "minecraft:block/netherite_block", occlusion=False, scale=4)
    plate = lambda u, v, w, h, s: shade("steel", 1 + (u == 0 or v == 0) - (u == w - 1 or v == h - 1)) if min(u, v, w - 1 - u, h - 1 - v) < 1 else shade("iron", 2 + (s == "up") - (noise(u // 2, v // 2, w, 91) > .75))
    trim = lambda u, v, w, h, s: shade("gold", 3 - (v == h - 1) - (noise(u, v, 92) > .8) + (v == 0))
    velvet = lambda u, v, w, h, s: shade("gold", 2) if u % 8 == 4 and v % 8 == 4 else shade("blood", 1 + ((u + v) % 8 > 1 and (u - v) % 8 > 1) + (s == "up"))
    m.box(-20, 0, -14, 56, 4, 38, plate).box(-20.5, 2, -14.5, 57, 1.5, 39, trim).box(-14, 4, -14, 44, 3, 32, plate)
    m.box(-4, 7, -6, 24, 5, 22, plate).box(-4.5, 11, 14.5, 25, 1.5, 2, trim).box(-3, 12, -5, 22, 2, 20, velvet)
    for x in (-1, 5.5, 12):                                            # those who sat there before
        skull(m, x, 6.6, 13.4, "blood")
    for i in (-1, 1):
        a = 8 + i * 17
        m.box(a - 5, 7, -6, 10, 15, 20, plate).box(a - 5.5, 21, -6, 11, 2, 21, trim).box(a - 4, 23, -5, 8, 2, 17, velvet)
        great_skull(m, a - 6, 14, 9, 2)
        for q in (-1, 1):
            m.box(a + q * 7 - 1.5, 25, 12, 3, 3, 3, plain("bone", 2)).box(a + q * 8.6 - 1, 27, 12.5, 2, 6, 2, lambda u, v, w, h, s: shade("bone", 4 - v // 2), turn=("z", -22.5 * q))
        for n in range(6):                                              # a spine on each side of the back
            y = 8 + 8 * n
            m.box(a - 3, y, -13, 6, 6, 8, bone).box(a - 2, y + 6, -12, 4, 2, 6, plain("iron", 1))
            m.box(a + i * 4.6 - 2.5, y + 2, -10, 5, 2.4, 3, lambda u, v, w, h, s: shade("bone", 3 - (v > 0)), turn=("z", 22.5 * i))
    m.box(-6, 7, -12, 28, 42, 7, plate).box(-3, 14, -5, 22, 32, 1.5, velvet)
    m.box(-4.5, 14, -5, 1.5, 33, 2.2, trim).box(19, 14, -5, 1.5, 33, 2.2, trim).box(-4.5, 46, -5, 25, 1.8, 2.2, trim)
    blade = lambda u, v, w, h, s: shade("steel", 4 - (v > h * .3) - (u == w // 2)) if u in (0, w - 1) else shade("blood", 2) if noise(u, v // 5, h, 93) > .8 else shade("steel", 1 + (u < w // 2))
    for turn in (-45, -22.5, 0, 22.5, 45):                              # `turn` is counter-clockwise seen from the south
        r = math.radians(turn)
        def ray(lo, wide, deep, tall, paint):
            mid = lo + tall / 2
            x, y = 8 - mid * math.sin(r), 38 + mid * math.cos(r)
            m.box(x - wide / 2, y - tall / 2, -11 - deep / 2, wide, tall, deep, paint, turn=("z", turn) if turn else None)
        ray(10, 7, 2, 36, blade), ray(46, 4, 1.6, 6, blade), ray(14, 12, 3.4, 3, trim)
    great_skull(m, -4, 44, -8, 4)                                       # the face over the head of the master
    for i in (-1, 1):
        m.box(8 + i * 7.5 - 6, 66, 9, 12, 4, 5, lambda u, v, w, h, s: shade("bone", 3 - (v > 1)), turn=("z", 22.5 * i))     # frown
        m.box(8 + i * 7 - 1.5, 46, 10.5, 3, 9, 2.5, lambda u, v, w, h, s: shade("bone", 4 - v // 4), turn=("z", -22.5 * i))  # tusks
        horn = lambda u, v, w, h, s: shade("iron", 3 - (u // 2) % 2 + (v == 0))
        m.box(8 + i * 15 - 4, 62, -4, 8, 6, 6, horn).box(8 + i * 21.5 - 4.5, 64.5, -3.5, 9, 5, 5, horn, turn=("z", 22.5 * i))
        m.box(8 + i * 26 - 2, 68, -3, 4, 10, 4, lambda u, v, w, h, s: shade("iron", 4 - v // 4)).box(8 + i * 25 - 1.2, 77, -2.4, 2.4, 9, 2.4, lambda u, v, w, h, s: shade("bone", 4 - v // 4), turn=("z", 22.5 * i))
    m.box(4.5, 71, 11.5, 7, 7, 1.5, trim).box(6, 72.4, 13.05, 4, 4, 0, None, glow=("glow_blood", 16, 16), only=("south",))
    m.save()


def great_bellows():
    """Two blocks long: ribbed hide between two boards, an iron nose that blows to the south."""
    m = Model("great_bellows", "minecraft:block/dark_oak_planks", occlusion=False, scale=2)
    board = lambda u, v, w, h, s: shade("gold", 2) if u in (1, w - 2) and v % 6 == 2 and s in ("up", "down") else shade("blood", 1 + (v % 5 != 0) - (noise(u, v // 4, 94) > .8))
    fold = lambda u, v, w, h, s: shade("hide", 1 + (v % 3 == 1) - (v % 3 == 2) + (noise(u // 2, v, 95) > .8))
    m.box(0, 0, -10, 16, 3, 24, plain("iron", 2)).box(-1, 5, -13, 18, 2, 28, board)
    for i in range(6):                                                  # fatter at the back
        m.box(1 + i * .5, 7, -12 + i * 4, 14 - i, 11 - i * 1.6, 3.4, fold).box(.4 + i * .5, 7, -8.8 + i * 4, 15.2 - i, 10 - i * 1.6, .8, plain("iron", 3))
    m.box(-1, 14, -13, 18, 2, 27, board, turn=("x", 22.5)).box(3, 5, 13, 10, 6, 5, plain("steel", 1)).box(5, 6, 18, 6, 4, 8, plain("iron", 3)).box(4.5, 5.5, 25, 7, 5, 1.5, plain("steel", 2))
    m.box(7, 20, -19, 2, 2, 8, plain("bone", 3)).box(2, 19.5, -20, 12, 3, 2.4, bone)
    for x in (0, 13):
        m.box(x, 3, -10, 3, 2, 3, plain("iron", 1)).box(x, 3, 10, 3, 2, 3, plain("iron", 1))
    m.save()


def chained_skeleton():
    """Someone they forgot, against a wall, the wrists still in their irons."""
    m = Model("chained_skeleton", "minecraft:block/bone_block_side", occlusion=False)
    link = lambda u, v, w, h, s: CLEAR if v % 4 in (1, 2) and u == 1 or v % 4 == 3 and u != 1 else shade("steel", 2 - (u == 2))
    skull(m, 5, 12, 2)
    m.box(7, 3, 2, 2, 10, 2, lambda u, v, w, h, s: shade("bone", 3 - v % 2)).box(5, 1, 1.5, 6, 2.4, 3.5, bone)
    for y in (6, 8, 10):                                                # ribs
        m.box(4.6, y, 1.6, 6.8, 1, 4, lambda u, v, w, h, s: shade("bone", 3 - (u in (0, w - 1))) if s != "south" or u not in (2, 4) else shade("iron", 0))
    m.box(3.6, 11, 2, 8.8, 1.2, 2, bone)
    for i in (-1, 1):
        a = 8 + i * 5
        m.box(a - .8 + i * .8, 11, 2, 1.6, 6, 1.6, bone, turn=("z", -22.5 * i)).box(a - .7 + i * 2, 16, 2, 1.4, 5, 1.4, bone)
        m.box(a - 1.3 + i * 2, 19.5, 1.5, 2.6, 1.6, 2.6, plain("steel", 2)).box(a - 1.5 + i * 2, 21, 1, 3, 9, 0, link, only=FRONT)
        m.box(a - 1.5 + i * 2, 29, 0, 3, 2, 2, plain("iron", 3))
        m.box(8 + i * 2.4 - .9, .4, 4, 1.8, 1.8, 6.5, bone, turn=("y", 22.5 * i)).box(8 + i * 4 - .8, 0, 10, 1.6, 1.6, 4.5, bone).box(8 + i * 4 - 1, 0, 14.2, 2, 2.6, 1.4, bone)
    m.box(4, .1, 3, 9, 0, 9, lambda u, v, w, h, s: shade("blood", 1) if noise(u // 2, v // 2, 96) > .45 else CLEAR, only=("up",))
    m.save()


# ---------------------------------------------------------------- the great banner and the giant chains
def banner_frame(name, scale, half, tall):
    """The hard parts of a banner; the cloth is drawn by CultBannerRenderer. `half`: half the width of the bar, `tall`: height of the mast, 0 on a wall.
    The bar of a wall banner is in the middle of its block; that of a mast is half a block under its top."""
    m = Model(name, "minecraft:block/bone_block_side", occlusion=False, scale=scale)
    y, z = (tall - 8, 11) if tall else (8, 4)
    great = half > 40
    thick = 5 if great else 4
    m.box(8 - half, y - thick / 2, z - thick / 2, 2 * half, thick, thick, lambda u, v, w, h, s: shade("bone", 3 - (u % 9 == 4) - (v == h - 1) - (noise(u // 2, v, 41) > .8) + (v == 0)))
    for i in (-1, 1):                                                  # iron rings that hold the cloth, chains and a fang at the ends
        for k in (.34, .72):
            m.box(8 + i * k * half - 1.5, y - thick / 2 - 1, z - thick / 2 - 1, 3, thick + 2, thick + 2, plain("iron", 3))
        end = 8 + i * half
        m.box(end - 2.5, y - 3.5, z - 3.5, 5, 7, 7, plain("iron", 2)).box(end - 1.5 + i * 3, y - 2, z - 2, 3, 4, 4, bone)
        m.box(end - 1.5 + i * 4, y - 1, z - 1.5, 3, 7, 3, lambda u, v, w, h, s: shade("bone", 4 - v // 3), turn=("z", -22.5 * i))
        links = lambda u, v, w, h, s: CLEAR if v % 5 in (1, 2, 3) and u == 1 or v % 5 == 4 and u != 1 else shade("iron", 4 - (u == 2))
        drop = 34 if great else 22
        m.box(end - 1.5, y - 3 - drop, z, 3, drop, 0, links, only=FRONT)
        m.box(end - 1.5, y - 8 - drop, z - 1.5, 3, 6, 3, lambda u, v, w, h, s: shade("bone", 4 - v // 2) if v < 4 or u == 1 else CLEAR)
    k = 2 if great else 1                                              # the horned skull in the middle
    big = lambda paint: lambda u, v, w, h, s: paint(u // k, v // k, w // k, h // k, s)
    def face(u, v, w, h, side):
        if side == "south" and (v in (2, 3) and u in (1, 2, 5, 6) or v in (4, 5) and u in (3, 4) and v - 4 <= 1):
            return shade("iron", 0)
        return bone(u, v, w, h, side)
    m.box(8 - 4 * k, y - 3 * k, z - 1, 8 * k, 7 * k, 6 * k + 1, big(face))
    m.box(8 - 3 * k, y - 5 * k, z + k, 6 * k, 2 * k, 4 * k, big(lambda u, v, w, h, s: shade("iron", 0) if s != "up" and u % 2 else shade("bone", 3)))
    for x in (-3, 1):
        m.box(8 + x * k, y + .2 * k, z + 6 * k + .05, 2 * k, 1.6 * k, 0, None, glow=("glow_blood", 16, 16), only=("south",))
    for i in (-1, 1):
        a = 8 + i * 5.5 * k
        horn = lambda u, v, w, h, s: shade("iron", 3 - (v // k) % 2 + (v < k))
        m.box(a - 2 * k, y + k, z + k, 4 * k, 2.4 * k, 2.4 * k, horn)
        m.box(a + i * 2.4 * k - 1.2 * k, y + 1.6 * k, z + k, 2.4 * k, 5 * k, 2.2 * k, horn, turn=("z", -22.5 * i))
        m.box(a + i * 3 * k - .8 * k, y + 6 * k, z + 1.3 * k, 1.6 * k, 4.5 * k, 1.6 * k, lambda u, v, w, h, s: shade("bone", 4 - v // (2 * k)), turn=("z", 22.5 * i))
    if tall:
        pole = lambda u, v, w, h, s: shade("gold", 2 - (u == w - 1)) if v % 40 in (0, 1) else shade("blood", 2 + (u == 0) - (u == w - 1) - (noise(u, v // 6, 42) > .75))
        m.box(5.5, 0, 3.5, 5, tall, 5, pole)
        m.box(2, 0, 0, 12, 5, 12, plain("iron", 2)).box(0, 0, -2, 16, 2, 16, plain("iron", 1)).box(4, 5, 2, 8, 3, 8, plain("iron", 3))
        for i in (-1, 1):
            m.box(8 + i * 9 - 1.5, 0, 4.5, 3, 9, 3, lambda u, v, w, h, s: shade("bone", 4 - v // 3), turn=("z", 22.5 * i))
        m.box(6.5, tall, 4.5, 3, 7, 3, lambda u, v, w, h, s: shade("iron", 4 - v // 3)).box(7.5, tall + 7, 5.5, 1, 5, 1, flat(shade("silver", 2)))
        m.box(6, tall - 11, 8, 4, 6, 3, plain("iron", 3))
    m.save()


def emblem(x, y):
    """The horned demon and its three claw marks, on a square from -1 to 1, y down: None, "red", "pale", "dark" or "eye"."""
    a = abs(x)
    if math.hypot(a - .52, y + .5) < .44 and math.hypot(a - .4, y + .68) > .43 and a > .16:   # horns, crescents that close upwards
        return "pale" if math.hypot(a - .52, y + .5) > .37 else "red"
    wide = .56 - .1 * (y + .3) if y < .2 else .51 * (1 - ((y - .2) / .78) ** 1.5) if y < .98 else 0
    if -.3 - .14 * (a < .1) < y < .98 and a < wide:
        brow = -.1 + .42 * (.42 - a)
        if .13 < a < .43 and brow < y < brow + .17 - .22 * abs(a - .28):
            return "eye"
        if .08 < a < .47 and brow - .09 < y < brow:
            return "dark"
        if a < .07 and .16 < y < .32 or .07 <= a < .13 and .26 < y < .35:
            return "dark"
        if a < .36 - (y - .42) * .5 and .42 < y < .74:                   # the mouth, its teeth and its two fangs
            if .2 < a < .29 and y < .7 - abs(a - .245) * 3:
                return "pale"
            tooth = (a * 9) % 1
            return "pale" if y < .47 + .07 * (1 - abs(2 * tooth - 1)) or y > .72 - .08 * (1 - abs(2 * tooth - 1)) else "dark"
        if a > wide - .06 or .33 < a and y > .3 and (a * 7 + y * 5) % 1 < .3:
            return "pale" if a > wide - .06 and y < .3 else "dark" if a <= wide - .06 else "red"
        return "red"
    return None


def banner_cloth(size, w, h):
    """The whole cloth, torn at the bottom, pierced, its folds painted in."""
    centre, radius = h * .36, w * .4
    tail = lambda u: h * (.035 + .16 * abs(math.sin(u * 3.2 * math.pi / w + .5)) ** .8) + h * .05 * noise(u // 2, 51) + h * .02 * noise(u, 52)
    holes = [(w * (.12 + .76 * noise(i, 53)), h * (.62 + .24 * noise(i, 54)), w * (.02 + .035 * noise(i, 55)), h * (.012 + .03 * noise(i, 56))) for i in range(6)]
    def pixel(u, v):
        side, end = min(u, w - 1 - u), h - 1 - v - tail(u)
        nick = w * .13 * max(0, noise(u > w / 2, v // 11, 57) - .6) * (1 - abs(v % 11 - 5) / 5.5) * (v > h * .25)
        if end < 0 and not (end > -h * .05 and noise(u, 58) > .86) or side < nick:
            return CLEAR
        tear = min(math.hypot((u - a) / p, (v - b) / q) for a, b, p, q in holes)
        if tear < 1:
            return CLEAR
        fold = round(1.1 * math.sin(u * 5.5 * math.pi / w + v * .02) - .15) - (v < 3)
        worn = noise(u, v // 3, 59) > .86
        if tear < 1.5 or end < 2 or side < nick + 1 and nick:
            return shade("iron", noise(u, v, 60) > .5)
        if side in (2, 3) or v in (h // 28, h // 28 + 1):
            return shade("gold", 1 + (fold > 0) - worn + (side == 2))
        if side < 2:
            return shade("blood", 1 + (fold > 0))
        kind = emblem((u + .5 - w / 2) / radius, (v - centre) / radius)
        if kind:
            return {"red": shade("blood", 3 + (fold > 0) - worn), "pale": shade("bone", 3 + (fold > 0) - worn), "dark": shade("night", 0), "eye": rgb("ffc24a")}[kind]
        y = (v - centre) / radius
        for c in (-.42, 0, .42):                                        # the claw marks
            slash = (u + .5 - w / 2) / radius - c + (y - 1.7) * .22
            if 1.2 + abs(c) * .3 < y < 2.35 - abs(c) * .5 and abs(slash) < .085 * math.sin(math.pi * min(1, max(0, (y - 1.1) / 1.3))) + .02:
                return shade("blood", 4 - worn)
        ring = math.hypot((u + .5 - w / 2) / radius, y - .1)
        if 1.13 < ring < 1.19 and side > 4:
            return shade("night", 4 - worn)
        return shade("night", 1 + (fold > 0) - (fold < 0) + (noise(u // 2, v // 9, 61) > .8))
    base.png(ASSETS / f"textures/entity/cult_banner_{size}.png", w, h, pixel)


def chain_link(name, pitch, wide, thick, density, odd, tilt=0, thorns=False):
    """One link, standing along y, thick iron with a ridge. `odd`: turned a quarter around the chain. `density`: how much the loader grows it."""
    m = Model(name, "minecraft:block/netherite_block", occlusion=False, scale=density, tilt=tilt)
    tall, c, bevel = pitch + 2 * thick, thick * .8, thick * .16
    def iron(u, v, w, h, side):
        """Clean from far away: a lit edge, a dark one; hammer marks, and blood that has run down from the edges."""
        lit, dark = u == 0 or v == 0, u == w - 1 or v == h - 1
        if not lit and not dark:
            run = noise(u, w, h, 71)
            if min(w, h) > 2 and run > .8 and v < h * (run - .7) * 1.6:
                return shade("blood", 1 + (v < 2))
            if noise((u + v // 2) // 2, v // 2, 72) > .82:
                return shade("steel", 1)
        return shade("steel", 2 + lit * (1 + (noise(u // 3, v // 3, 73) > .7)) - dark + (side == "up" and not dark and not lit))
    def bar(x0, y0, x1, y1, deep):
        a, b = (8 + x0, 8 + y0, 8 - deep / 2), (x1 - x0, y1 - y0, deep)
        m.box(*(a if not odd else (a[2], a[1], a[0])), *(b if not odd else (b[2], b[1], b[0])), iron)
    x, y = wide / 2, tall / 2
    for s in (-1, 1):
        span = lambda p, q: (min(s * p, s * q), max(s * p, s * q))
        (a, b), (e, f) = span(x - thick, x), span(y - thick, y)
        bar(a, -(y - thick - c / 2), b, y - thick - c / 2, thick)
        bar(a - bevel, -(y - 2 * thick), b + bevel, y - 2 * thick, thick * .6)
        bar(-(x - thick - c / 2), e, x - thick - c / 2, f, thick)
        for q in (-1, 1):                                              # the corners, cut in two steps
            a1, b1 = sorted((s * (x - thick * 1.55), s * (x - thick * .3)))
            e1, f1 = sorted((q * (y - thick * 1.55), q * (y - thick * .3)))
            bar(a1, e1, b1, f1, thick * .96)
        if thorns:
            for at in (-.22, .22):
                p, r = sorted((s * (x - .5), s * (x + thick * .75)))
                bar(p, at * tall - thick * .28, r, at * tall + thick * .28, thick * .5)
                p, r = sorted((s * (x + thick * .7), s * (x + thick * 1.25)))
                bar(p, at * tall - thick * .12, r, at * tall + thick * .12, thick * .22)
    m.save()


def chain_anchor(name, k, reach):
    """A demon of iron that holds the chain in its jaws. `k`: 1 or 2 times as big; `reach`: where the middle of its ring ends."""
    m = Model(name, "minecraft:block/netherite_block", occlusion=False, scale=1 if k == 1 else 2)
    big = lambda paint: lambda u, v, w, h, s: paint(u // k, v // k, max(1, w // k), max(1, h // k), s)
    at = lambda x, y, w, h: (8 + x * k, 8 + y * k)
    def box(x, y, z, w, h, d, paint, **more):
        m.box(8 + x * k, 8 + y * k, z * k, w * k, h * k, d * k, big(paint), **more)
    iron = lambda u, v, w, h, s: shade("steel", 1 + (u == 0 or v == 0) + (s == "up") - (u == w - 1 or v == h - 1))
    box(-9, -9, 0, 18, 18, 1.5, lambda u, v, w, h, s: shade("silver", 1) if s == "south" and u in (2, w - 3) and v in (2, h - 3) else shade("iron", 1 + (min(u, v, w - 1 - u, h - 1 - v) == 0)))
    box(-7, -8, 1.5, 14, 16, 2, iron)
    box(-6, 2, 3.5, 12, 5, 3, iron)                                     # brow and cheeks around the open jaws
    for s in (-1, 1):
        box(-6 if s < 0 else 3.5, -5, 3.5, 2.5, 7, 3, iron)
        box(-5 if s < 0 else 1, 3, 6.55, 4, 1.5, 0, plain("iron", 0), only=("south",))
        m.box(8 + (-4.5 if s < 0 else 2) * k, 8 + 3.2 * k, 6.6 * k, 2.5 * k, k, 0, None, glow=("glow_blood", 16, 16), only=("south",))
        box(-3.4 if s < 0 else 2, -2.5, 5, 1.4, 4.5, 1.8, lambda u, v, w, h, s: shade("bone", 4 - v // 2))
        box(-9 if s < 0 else 6, 5, 2, 3, 3, 3, lambda u, v, w, h, s: shade("bone", 2))
        box(-10 if s < 0 else 8, 7, 2.3, 2, 6, 2.4, lambda u, v, w, h, s: shade("bone", 4 - v // 2))
    box(-6, -8, 3.5, 12, 3, 4, iron)
    box(-3, -5, 6, 6, 1.5, 1.2, lambda u, v, w, h, s: shade("bone", 4) if u % 2 == 0 else CLEAR)
    t, y = 5 * k * .9, 9 * k                                            # half a link, upright, out of the throat
    ring = lambda u, v, w, h, s: shade("steel", 2 + (u == 0 or v == 0) - (u == w - 1 or v == h - 1))
    for s in (-1, 1):
        m.box(8 - t / 2, 8 + (s * (y - t / 2) - t / 2) * .72, 3 * k, t, t, reach - 3 * k - t * .5, ring)
    m.box(8 - t / 2, 8 - y * .72 + t * .3, reach - t, t, y * 1.44 - t * .6, t, ring)
    m.save()


def great_things():
    for size, half, mast in (("medium", 32, 130), ("great", 50, 226)):
        banner_frame(f"cult_banner_wall_{size}", 2.5 if size == "medium" else 3.5, half, 0)
        banner_frame(f"cult_banner_mast_{size}", 10 if size == "medium" else 16, half, mast)
    banner_cloth("medium", 48, 96)
    banner_cloth("great", 80, 176)
    for odd in (False, True):
        tail = "_odd" if odd else ""
        chain_link("giant_chain" + tail, 16, 20, 5, 1, odd)
        chain_link("giant_chain_up" + tail, 16 * math.sqrt(2), 20, 5, 1.2, odd, tilt=-45)
        chain_link("colossal_chain" + tail, 32, 38, 9, 2, odd, thorns=True)
        chain_link("colossal_chain_up" + tail, 32 * math.sqrt(2), 38, 9, 2.5, odd, tilt=-45, thorns=True)
    chain_anchor("chain_anchor_giant", 1, 21)
    chain_anchor("chain_anchor_colossal", 2, 34)


def great_states():
    model = lambda name, x=0, y=0: {"model": f"ctdmod:block/decor/{name}", **({"x": x} if x else {}), **({"y": y} if y else {})}
    turns = {"south": 0, "west": 90, "north": 180, "east": 270}
    write(ASSETS / "blockstates/cult_banner.json", {"variants": {f"facing={f},mount={m},size={s}": model(f"cult_banner_{m}_{s}", y=y)
                                                                 for f, y in turns.items() for m in ("wall", "mast") for s in ("medium", "great")}})
    for name in ("giant_chain", "colossal_chain"):
        write(ASSETS / f"blockstates/{name}.json", {"variants": {f"odd={odd},shape={shape}": model(name + end + ("_odd" if odd == "true" else ""), x, y)
              for odd in ("false", "true") for shape, end, x, y in (("y", "", 0, 0), ("z", "", 90, 0), ("x", "", 90, 90),
                  ("up_north", "_up", 0, 0), ("up_east", "_up", 0, 90), ("up_south", "_up", 0, 180), ("up_west", "_up", 0, 270))}})
    write(ASSETS / "blockstates/chain_anchor.json", {"variants": {f"facing={f},size={s}": model(f"chain_anchor_{s}", x, y)
          for s in ("giant", "colossal") for f, x, y in (("south", 0, 0), ("west", 0, 90), ("north", 0, 180), ("east", 0, 270), ("up", 90, 0), ("down", 270, 0))}})
    for name, look, size in (("cult_banner", "cult_banner_wall_medium", .25), ("giant_chain", "giant_chain", .45), ("colossal_chain", "colossal_chain", .24), ("chain_anchor", "chain_anchor_giant", .55), ("demon_throne", "demon_throne", .17), ("great_bellows", "great_bellows", .4)):
        write(ASSETS / f"models/item/{name}.json", {"parent": f"ctdmod:block/decor/{look}", "display": {"gui": {"rotation": [20, 30, 0], "translation": [0, 0, 0], "scale": [size] * 3}}})


# ---------------------------------------------------------------- what glows
def glows():
    for kind in ("blood", "soul", "venom"):
        ramp = GLOW[kind]
        animated(f"glow_{kind}", 16, 6, 6, lambda u, v, t, r=ramp: r[1 + (noise(u // 2, v // 2, 31) + .35 * math.sin(2 * math.pi * (t + v / 9)) > .45) + (noise(u, v, 32) + .3 * math.sin(2 * math.pi * t) > .95)])
    for kind in ("blood", "soul"):
        ramp = GLOW["fire"] if kind == "blood" else GLOW["soul"]
        def coal(u, v, t, r=ramp):
            heat = noise(u // 2, v // 2, 33) + .3 * math.sin(2 * math.pi * (t + noise(u // 2, v // 2)))
            return shade("iron", 0) if heat < .3 else r[0 if heat < .55 else 1 if heat < .8 else 2]
        animated(f"coals_{kind}", 16, 6, 8, coal)
        def flame(u, v, t, r=ramp):
            y = 15 - v                                                 # three tongues that lick upwards, out of step
            sway = 1.4 * math.sin(2 * math.pi * (t + y / 13)) * y / 12
            best = 0
            for middle, tall, wide, late in ((7.5, 15, 4.6, 0), (4, 10, 2.8, .4), (11.5, 11, 2.8, .7)):
                top = tall * (.84 + .16 * math.sin(2 * math.pi * (t + late)))
                if y < top:
                    best = max(best, 1 - abs(u - middle - sway) / (wide * (1 - (y / top) ** 1.6) + .3))
            return CLEAR if best <= .04 else r[0 if best < .28 else 1 if best < .5 else 2 if best < .78 or y > 7 else 3]
        animated(f"flame_{kind}", 16, 8, 3, flame)
    drop = (".2.", "232", "131", ".1.")
    png_flame = lambda u, v, t: CLEAR if drop[v][u] == "." else GLOW["fire"][int(drop[v][u])]
    base.png(ASSETS / "textures/block/decor/candle_blood.png", 16, 16, lambda x, y: png_flame(min(2, x * 3 // 16), y // 4, 0))
    def liquid(kind):
        def paint(u, v, t):
            x, y = u - 5.5, v - 5.5
            d, a = math.hypot(x, y), math.atan2(y, x)
            wave = math.sin(a * 2 + d * 1.1 - 2 * math.pi * t)          # a slow whirl
            bubble = noise(u // 2, v // 2, int(t * 6) // 2, 35) > .93
            return GLOW[kind][3 if bubble else 1 + (wave > .35) - (wave < -.6)]
        return paint
    animated("blood_pool", 16, 8, 6, liquid("blood"))
    animated("venom_pool", 16, 8, 5, liquid("venom"))
    def claw(u, v, t):                                                   # three strokes, the mark of the cult, that breathe
        marks = any(abs(u - (c + (v - 3.5) * .35)) < .6 and 1 <= v <= 6 for c in (1.2, 3.6, 6))
        return GLOW["blood"][1 + round(1 + math.sin(2 * math.pi * (t + v / 10)))] if marks else CLEAR
    animated("claw_rune", 8, 8, 6, claw)
    glyphs = (".##.", "####", ".#.#", "....", "####", "#.##", "####", "....", ".##.")
    animated("tablet_rune", 16, 6, 8, lambda u, v, t: GLOW["soul"][1 + (math.sin(2 * math.pi * (t - v / 9)) > .2)] if u < 4 and v < 9 and glyphs[v][u] == "#" else CLEAR)
    mouth = ("........", ".##..##.", ".##..##.", "........", "...##...", "..####..", "...##...")
    animated("soul_face", 8, 6, 8, lambda u, v, t: GLOW["soul"][1 + round(1 + math.sin(2 * math.pi * (t + u / 16)))] if v < 7 and mouth[v][u] == "#" else CLEAR)


def main():
    for draw in (lambda: brazier("blood"), lambda: brazier("soul"), skull_lantern, blood_candles, demon_banner, demon_mask, blood_cushion, demon_pelt,
                 bone_weapon_rack, war_drum, war_table, smith_rack, blood_altar, ancestor_tablet, forbidden_tome, soul_jar, demon_statue,
                 poison_cauldron, poison_shelf, hanging_cage, demon_throne, great_bellows, chained_skeleton, great_things, great_states, glows):
        draw()
    for name in BLOCKS:
        look = states(name)
        if name in LIT:
            look = {"variants": {f"{key},lit={on}": {**v, "model": v["model"] + ("" if on == "true" else "_out")}
                                 for key, v in look["variants"].items() for on in ("true", "false")}}
        write(ASSETS / f"blockstates/{name}.json", look)
        write(ASSETS / f"models/item/{name}.json", {"parent": f"ctdmod:block/decor/{name}"})
    for name in BLOCKS + ["cult_banner", "giant_chain", "colossal_chain", "chain_anchor"]:
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"ctdmod:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": f"ctdmod:blocks/{name}"})


if __name__ == "__main__":
    main()
