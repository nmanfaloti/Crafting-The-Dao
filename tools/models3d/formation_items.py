"""
The items of the formations, in pixels like those of pixel_items.py: the void stone and the treatise.

    python tools/models3d/formation_items.py       (plain Python: numpy and Pillow)

Units are pixels, x to the right, z up, y away from the viewer; the origin is the middle of the item.
"""
import math
from pathlib import Path

import voxel

voxel.HOME = Path(__file__).resolve().parents[2].as_posix() + "/"        # before pixel_pots, which reads it

from pixel_items import cuboid, on_edges, plain                         # noqa: E402
from pixel_pots import PALETTES, Pot, blotch, colour                    # noqa: E402

PALETTES.update({
    "void": ("#08050f", "#120a20", "#1f1136", "#321b57", "#4d2a85", "#7440b8", "#a56be6", "#e6ccff"),
    "paper": ("#8d7350", "#b39a70", "#d2bd92", "#e9dab4", "#f7eed3"),
})


class ShiningPot(Pot):
    """A Pot some pixels of which also shine: they make the texture <path>_glow.png."""

    def __init__(self):
        super().__init__()
        self.light = {}                                             # (x, y, z) -> colour

    def shine(self, cell, name, tone):
        self.v[cell] = self.light[cell] = colour(name, tone)

    def write(self, path):
        super().write(path, far=False)
        # The same shape puts each pixel at the same place. The game never draws this second mesh, but having it is
        # what tells the game to keep the pixels of its texture sharp
        glow = Pot()
        glow.v = {cell: self.light.get(cell, (0, 0, 0)) for cell in self.v}
        glow.write(path + "_glow", far=False)


# ============================================================================= THE VOID STONE
def crystal(p, half, wide, tone):
    """A stone cut to a point at both ends, its facets lit from the upper left."""
    for k in range(-half, half):
        r = wide * min(1, 1.35 * (1 - abs(k + 0.5) / half)) + 0.35
        for x in range(-6, 6):
            for y in range(-6, 6):
                if abs(x + 0.5) + abs(y + 0.5) <= r + 0.5:
                    facet = (0.9 if x < 0 else -0.5) + (0.7 if k >= 0 else -0.5)
                    p.v[(x, y, k)] = colour("void", tone + facet + 0.5 * blotch(x, y, k, 2))


def void_stone():
    """A black crystal, open on the void like the rift of a teleportation, bound by two gold bands."""
    p = ShiningPot()
    crystal(p, 9, 5.0, 2.2)
    front = {}
    for x, y, z in p.v:
        front[(x, z)] = min(y, front.get((x, z), 9))
    for z in range(-4, 4):                                          # the rift, wide in the middle
        wide = 2 if abs(z + 0.5) < 2 else 1
        for x in range(-wide, wide):
            for side in (front[(x, z)], -front[(x, z)] - 1):
                inner = x in (-1, 0) and abs(z + 0.5) < 3
                p.shine((x, side, z), "void", 7 if inner and wide == 2 else 6 if inner else 5)
    for x, z in ((-3, 1), (-3, 3), (-2, -3), (2, -2), (2, 2), (-1, 7), (0, -8)):      # cracks that start from it
        if (x, z) in front:
            p.shine((x, front[(x, z)], z), "void", 5)
    for z in (-6, 5):                                               # both bands, a pixel wider than the stone
        for x in range(-6, 6):
            for y in range(-6, 6):
                if 2 < abs(x + 0.5) + abs(y + 0.5) <= 4:
                    p.v[(x, y, z)] = colour("gold", 3.8 - 0.35 * x + 0.5 * blotch(x, y, z, 2))
        for side in (-4, 3):                                    # a stone set in front and behind
            for x in (-1, 0):
                p.shine((x, side, z), "void", 6)
    return p


# ============================================================================= THE TREATISE OF FORMATIONS
def treatise():
    """A thick book sewn on its left side, with the circle of a formation on its cover."""
    p = ShiningPot()
    x, y, z = (-6, 5), (-3, 2), (-8, 7)
    cuboid(p, (-6, 4), (-2, 1), (-7, 6), lambda i, j, k: colour("paper", 3.0 + 0.9 * (j % 2) + 0.4 * blotch(i, j, k, 2)))
    for j in (y[0], y[1]):                                          # both covers, and the back between them
        cuboid(p, x, (j, j), z, lambda i, j, k: colour("silk", (1.0 if on_edges((x, z), (i, k)) else 2.3)
                                                       + 0.05 * k + 0.5 * blotch(i, j, k, 2.4)))
    cuboid(p, (x[0], x[0]), y, z, plain("silk", 1.2))
    for k in (-6, -2, 1, 5):                                        # the thread
        for i in (-6, -5):
            for j in (y[0], y[1]):
                p.v[(i, j, k)] = colour("gold", 4.4)
        cuboid(p, (-6, -6), y, (k, k), plain("gold", 3.6))
    for k in range(z[0] + 1, z[1]):
        if (-4, y[0], k) in p.v and k not in (-6, -2, 1, 5):
            p.v[(-4, y[0], k)] = colour("silk", 0.8)
    for i, k in ((5, 7), (4, 7), (3, 7), (5, 6), (5, 5), (4, 6)):   # gold corners
        for corner in (k, -k - 1):
            for j in (y[0] - 1, y[0], y[1], y[1] + 1):
                p.v[(i, j, corner)] = colour("gold", 5.2 - 0.5 * (5 - i) - (0.8 if corner < 0 else 0))
    middle = 1                                                      # the circle: a ring, a square in it, a jade
    for i in range(-3, 5):
        for k in range(-4, 4):
            d = math.hypot(i + 0.5 - middle, k + 0.5)
            if 3.3 < d <= 4.4:
                p.shine((i, y[0] - 1, k), "gold", 5.0 if k >= 0 else 4.0)
            elif 1.6 < abs(i + 0.5 - middle) + abs(k + 0.5) <= 2.6:
                p.shine((i, y[0], k), "gold", 4.4)
            elif d < 1:
                p.shine((i, y[0] - 1, k), "jade", 6.4 if k >= 0 else 5.0)
    cuboid(p, (1, 2), (0, 0), (-10, -8), lambda i, j, k: None if (i, k) == (2, -10) else colour("jade", 4.4 + 0.6 * (i == 1)))     # a ribbon
    return p


if __name__ == "__main__":
    void_stone().write("item/void_stone")
    treatise().write("item/formation_treatise")
