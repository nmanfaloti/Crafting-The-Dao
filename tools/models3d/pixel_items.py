"""
The things held in hand and the flame hearth, in Minecraft's own pixels like the cauldrons.

    python tools/models3d/pixel_items.py           (plain Python: numpy and Pillow)

Units are pixels, x to the right, z up, y away from the viewer; the origin is the middle of the item
(for the lid of the casket, its hinge; for blocks, the middle of their bottom).
"""
import math
import os

import voxel
from pixel_pots import KNOT, PALETTES, Pot, blotch, colour

PALETTES.update({
    "teal": ("#0b1f20", "#12302f", "#1b4442", "#265a55", "#34736b", "#4a9086"),
    "silk": ("#3a0810", "#5e0f1b", "#861a28", "#ab2a38", "#cb4550"),
    "violet": ("#1c1026", "#2d1a3c", "#412755", "#58366f", "#74498c"),
    "wood": ("#1f0f0c", "#351a14", "#4e271c", "#6a3726", "#875036"),
    "ember": ("#2a1512", "#4a1d12", "#8a3214", "#d0601e", "#ffa23c"),
    "stone": ("#1c1b20", "#2b2a31", "#3d3c45", "#53525c", "#6d6c76", "#8a8993", "#a9a8b1"),
})


def cuboid(p, x, y, z, paint):
    """Fills a box of pixels, bounds included; paint(x, y, z) gives a colour or None."""
    for i in range(x[0], x[1] + 1):
        for j in range(y[0], y[1] + 1):
            for k in range(z[0], z[1] + 1):
                c = paint(i, j, k)
                if c is not None:
                    p.v[(i, j, k)] = c


def plain(name, tone, grain=0.6, size=2.5, seed=0):
    return lambda x, y, z: colour(name, tone + grain * blotch(x, y, z, size, seed))


def on_edges(bounds, c):
    """How many faces of the box this pixel is on: 2 or more is an edge."""
    return sum(v in b for v, b in zip(c, bounds))


# ============================================================================= THE JADE VIAL
def vial():
    p = Pot()
    radii = [2.6, 2.2, 1.6, 2.1, 2.7, 3.2, 3.7, 3.9, 3.9, 3.6, 2.7, 1.6, 1.5, 1.5, 2.3]
    gold = {1: 3.2, 11: 4.6}
    for i, r in enumerate(radii):
        for x in range(-5, 5):
            for y in range(-5, 5):
                if math.hypot(x + 0.5, y + 0.5) <= r:
                    lit = 1.2 + 3.0 * i / 13 + 0.7 * blotch(x, y, i, 2.4)
                    if y < 0 and x == -3 and 6 <= i <= 8:
                        lit = 5.6                                # the light on its shoulder
                    p.v[(x, y, i - 7)] = colour("gold", gold[i]) if i in gold else colour("jade", lit)
    for x, z in ((-1, 0), (0, 0), (-2, 1), (1, 1), (-1, -1), (0, -1)):      # a small lotus on each side
        for side in range(4):
            p.put(side, 3, x, z, colour("gold", 4.8 if z == 0 else 3.6))
    for x, z in ((4, 2), (4, 3), (4, 4), (4, 5), (3, 5), (2, 5), (1, 5)):         # handles
        for s in (x, -x - 1):
            for y in (0,):
                p.v[(s, y, z)] = colour("gold", 2.6 + 0.4 * z)
    cuboid(p, (-1, 0), (-1, 0), (7, 7), lambda *_: colour("jade", 0))
    return p


# ============================================================================= THE PILL CASKET
def box_paint(bounds):
    """Teal boards in an iron frame."""
    def paint(x, y, z):
        if on_edges(bounds, (x, y, z)) >= 2:
            return colour("steel", 2.2 + 0.9 * blotch(x, y, z, 1.8))
        return colour("teal", 2.4 + 0.5 * ((z * 3 + x // 4) % 3) + 0.4 * blotch(x, y, z, 3))
    return paint


def casket():
    p = Pot()
    x, y, z = (-7, 6), (-5, 4), (-6, -1)
    walls = box_paint((x, y, z))
    cuboid(p, x, y, z, walls)
    for i in range(-6, 6):
        for j in range(-4, 4):
            for k in range(-5, 0):
                del p.v[(i, j, k)]
            # the cushion, hollow in the middle to hold the pill
            deep = math.hypot(i + 0.5, (j + 0.5) * 1.3)
            for k in range(-5, -2 if deep > 3.2 else -3):
                p.v[(i, j, k)] = colour("silk", 1.2 + 0.28 * deep + 0.6 * blotch(i, j, k, 1.6) + (0.8 if k == -3 else 0))
    for i, k in ((-5, -3), (-4, -3), (-4, -4), (-5, -5), (-4, -5), (-3, -5)):      # gold clouds on the front
        for s in (i, -i - 1):
            p.v[(s, -6, k)] = colour("gold", 3.6 + 0.6 * blotch(s, 0, k, 1))
    cuboid(p, (-2, 1), (-6, -6), (-3, -1), lambda i, j, k: colour("gold", 2.4 if i in (-2, 1) else 4.0))
    for i in (-5, -4, 3, 4):                                       # hinges
        p.v[(i, 5, -1)] = colour("gold", 3.4)
    return p


def casket_lid():
    """Its hinge is the origin: the lid goes towards the viewer from there."""
    p = Pot()
    x, y, z = (-7, 6), (-10, -1), (0, 3)
    cuboid(p, x, y, z, box_paint((x, y, z)))
    cuboid(p, (-6, 5), (-9, -2), (0, 2), lambda *c: None if p.v.pop(c, None) else None)
    cuboid(p, (-6, 5), (-9, -2), (3, 3), lambda i, j, k: colour("teal", 1.6 + 0.5 * (j % 3)))
    cuboid(p, (-5, 4), (-8, -3), (4, 4), lambda i, j, k: colour("steel", 3.0) if i in (-5, 4) or j in (-8, -3)
           else colour("teal", 3.4 + 0.5 * blotch(i, j, k, 2)))
    cuboid(p, (-1, 0), (-6, -5), (5, 5), plain("gold", 4.6))        # a knob
    cuboid(p, (-1, 0), (-11, -11), (-1, 1), lambda i, j, k: colour("gold", 5.2 - (1 - k)))   # the clasp
    return p


# ============================================================================= THE RECIPE SCROLL
def scroll():
    """Rolled up, lying from left to right."""
    p = Pot()
    waves = ("..#...#.", ".#.#.#.#", "#...#...", "........")

    def turn(x, r, paint):
        for y in range(-4, 4):
            for z in range(-4, 4):
                if math.hypot(y + 0.5, z + 0.5) <= r:
                    p.v[(x, y, z)] = paint(x, y, z)
    for x in range(-8, 8):
        a = min(x + 8, 7 - x)
        if a == 0:
            turn(x, 1.0, plain("wood", 2.6))
        elif a == 1:
            turn(x, 1.6, plain("wood", 1.8))
        elif a in (2, 3):
            turn(x, 3.0 if a == 2 else 3.6, lambda x, y, z, a=a: colour("gold", (4.6 if a == 2 else 3.0) + 0.4 * z / 3))
        else:
            def paper(x, y, z):
                around = int((math.atan2(z + 0.5, y + 0.5) + math.pi) / (2 * math.pi) * 16)
                if waves[around % 4][x % 8] == "#":
                    return colour("gold", 3.8)
                return colour("violet", 2.4 + 0.3 * z + 0.5 * blotch(x, y, z, 2))
            turn(x, 3.1, paper)
    for y in range(-4, 4):                                         # the cord that ties it, and its jade bead
        for z in range(-4, 4):
            if 2.7 < math.hypot(y + 0.5, z + 0.5) <= 3.7:
                for x in (2,):
                    p.v[(x, y, z)] = colour("silk", 3.4 + 0.3 * z / 3)
    cuboid(p, (2, 3), (-5, -4), (-1, 0), plain("jade", 6))
    # the loose edge of the paper
    cuboid(p, (-4, 1), (-4, -4), (-3, -2), lambda x, y, z: colour("clay", 5) if z == -3 else colour("gold", 3))
    return p


# ============================================================================= THE FLAME HEARTH
def hearth(frame, panel):
    """A hollow block: a bed of cold coal inside (the light is that of the flame), an arched opening on each side and a round one on top."""
    p = Pot()
    for x in range(-8, 8):
        for y in range(-8, 8):
            for z in range(16):
                c = (x + 8, y + 8, z)
                walls = [i for i in range(3) if c[i] <= 1 or c[i] >= 14]
                if not walls:
                    if z <= 3 and math.hypot(x + 0.5, y + 0.5) < 6.6:
                        p.v[(x, y, z)] = colour("stone", 0.2 + 1.8 * blotch(x, y, z, 1.7))
                    continue
                if z >= 14:
                    r = math.hypot(x + 0.5, y + 0.5)
                    if r < 4.9:
                        continue
                    if r < 5.9:
                        p.v[(x, y, z)] = colour(*frame(x, y, z, 0))
                        continue
                elif z > 1:
                    along = y if c[0] <= 1 or c[0] >= 14 else x
                    a = abs(along + 0.5)
                    corner = (c[0] <= 1 or c[0] >= 14) and (c[1] <= 1 or c[1] >= 14)
                    top = 11 if a < 2 else 10 if a < 3 else 9
                    if not corner and a < 4 and 4 <= z < top:
                        continue
                    if not corner and a < 5 and 3 <= z < top + 1:
                        p.v[(x, y, z)] = colour(*frame(x, y, z, 0))
                        continue
                out = [i for i in range(3) if c[i] in (0, 15)]
                near = sorted(min(i, 15 - i) for i in c)
                if near[1] <= 1:
                    p.v[(x, y, z)] = colour(*frame(x, y, z, near[1]))
                elif out:
                    a, b = [c[i] for i in range(3) if i != out[0]]
                    p.v[(x, y, z)] = colour(*panel(x, y, z, a, b))
                else:
                    p.v[(x, y, z)] = colour("stone", 0.6)
    return p


CASINGS = {                                                         # one for each value of HearthCasing
    "plain": lambda: hearth(lambda x, y, z, deep: ("copper", (3.4 if deep == 0 else 2.2) + 0.7 * blotch(x, y, z, 2)),
                            lambda x, y, z, a, b: ("stone", (1.8 if b % 5 == 0 or (a + b // 5 * 4) % 8 == 0 else 3.4) + 0.8 * blotch(x, y, z, 2.2))),
    # the frame, colours and knots of the floor of the dragon cauldron (pixel_pots.base)
    "dragon": lambda: hearth(lambda x, y, z, deep: ("gold", (4.8 if deep == 0 else 2.6) + 0.6 * blotch(x, y, z, 2)),
                             lambda x, y, z, a, b: ("gold", 4.2) if KNOT[b - 1][a - 1] == "#" else ("red", 2.8 + 0.9 * blotch(x, y, z))),
}

if __name__ == "__main__":
    vial().write("item/jade_vial", far=False)
    casket().write("item/pill_casket", far=False)
    casket_lid().write("item/pill_casket_lid", far=False)
    scroll().write("item/recipe_scroll", far=False)
    for name, build in CASINGS.items():
        build().write(None, f"flame_hearth_{name}")
        # drawn hollow, but it is a full block to walk on
        os.remove(voxel.HOME + f"src/main/resources/data/ctdmod/block_shape/flame_hearth_{name}.json")
