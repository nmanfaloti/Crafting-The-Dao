"""
The treatise of formations, their manuscript and the book of cultivation, in pixels like the items of pixel_items.py.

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
    "night": ("#070b22", "#0e1638", "#182452", "#25366f", "#38509a"),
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


# ============================================================================= THE BOOKS
def sewn_book(cover):
    """A thick book sewn on its left side, with nothing on its cover yet. Also gives how far away that cover is."""
    p = ShiningPot()
    x, y, z = (-6, 5), (-3, 2), (-8, 7)
    cuboid(p, (-6, 4), (-2, 1), (-7, 6), lambda i, j, k: colour("paper", 3.0 + 0.9 * (j % 2) + 0.4 * blotch(i, j, k, 2)))
    for j in (y[0], y[1]):                                          # both covers, and the back between them
        cuboid(p, x, (j, j), z, lambda i, j, k: colour(cover, (1.0 if on_edges((x, z), (i, k)) else 2.3)
                                                       + 0.05 * k + 0.5 * blotch(i, j, k, 2.4)))
    cuboid(p, (x[0], x[0]), y, z, plain(cover, 1.2))
    for k in (-6, -2, 1, 5):                                        # the thread
        for i in (-6, -5):
            for j in (y[0], y[1]):
                p.v[(i, j, k)] = colour("gold", 4.4)
        cuboid(p, (-6, -6), y, (k, k), plain("gold", 3.6))
    for k in range(z[0] + 1, z[1]):
        if (-4, y[0], k) in p.v and k not in (-6, -2, 1, 5):
            p.v[(-4, y[0], k)] = colour(cover, 0.8)
    for i, k in ((5, 7), (4, 7), (3, 7), (5, 6), (5, 5), (4, 6)):   # gold corners
        for corner in (k, -k - 1):
            for j in (y[0] - 1, y[0], y[1], y[1] + 1):
                p.v[(i, j, corner)] = colour("gold", 5.2 - 0.5 * (5 - i) - (0.8 if corner < 0 else 0))
    return p, y[0]


def ribbon(p, name):
    cuboid(p, (1, 2), (0, 0), (-10, -8), lambda i, j, k: None if (i, k) == (2, -10) else colour(name, 4.4 + 0.6 * (i == 1)))


def treatise():
    """The circle of a formation on its cover."""
    p, front = sewn_book("silk")
    middle = 1                                                      # the circle: a ring, a square in it, a jade
    for i in range(-3, 5):
        for k in range(-4, 4):
            d = math.hypot(i + 0.5 - middle, k + 0.5)
            if 3.3 < d <= 4.4:
                p.shine((i, front - 1, k), "gold", 5.0 if k >= 0 else 4.0)
            elif 1.6 < abs(i + 0.5 - middle) + abs(k + 0.5) <= 2.6:
                p.shine((i, front, k), "gold", 4.4)
            elif d < 1:
                p.shine((i, front - 1, k), "jade", 6.4 if k >= 0 else 5.0)
    ribbon(p, "jade")
    return p


# From its top left corner: gold, and the night of the cover
TAIJI = ("...gggg...",
         ".gggggnng.",
         ".ggggggng.",
         "gggnnggnng",
         "gggggggnng",
         "gggnnnnnng",
         "ggnnggnnng",
         ".gnnnnnng.",
         ".ggnnnnng.",
         "...gggg...")


def cultivation_book():
    """A taiji on its cover."""
    p, front = sewn_book("night")
    for row, line in enumerate(TAIJI):
        for column, pixel in enumerate(line):
            cell = (column - 4, front - 1, 4 - row)
            if pixel == "g":
                p.shine(cell, "gold", 5.2 if row < 5 else 4.4)
            elif pixel == "n":
                p.v[cell] = colour("night", 0.6)
    ribbon(p, "red")
    return p


# ============================================================================= THE MANUSCRIPT
def manuscript():
    """An open scroll, with the circle of a formation drawn on it."""
    p = ShiningPot()
    for k in range(-5, 5):                                          # the paper, a little curved
        for i in range(-5, 5):
            worn = i in (-5, 4) and blotch(i, 0, k, 1.5) > 0.62
            if not worn:
                p.v[(i, 0, k)] = colour("paper", (1.8 if i in (-5, 4) else 3.2) + 0.7 * blotch(i, 0, k, 2.4))
    for k in range(-4, 4):                                          # the circle, a square in it, and its core
        for i in range(-4, 4):
            d = math.hypot(i + 0.5, k + 0.5)
            if 3.2 < d <= 4.2:
                p.v[(i, 0, k)] = colour("silk", 2.4)
            elif 1.7 < abs(i + 0.5) + abs(k + 0.5) <= 2.4:
                p.shine((i, 0, k), "gold", 4.6)
            elif d < 1:
                p.shine((i, 0, k), "jade", 6.2 if k >= 0 else 5.0)
    for middle in (6, -7):                                          # the rollers, from left to right
        for i in range(-8, 8):
            end = min(i + 8, 7 - i)
            r = 1.0 if end == 0 else 1.6
            for j in range(-2, 2):
                for k in range(-2, 2):
                    if math.hypot(j + 0.5, k + 0.5) <= r:
                        p.v[(i, j, middle + k)] = (colour("gold", 4.2 + 0.5 * k) if end < 2
                                                   else colour("silk", 2.6 + 0.5 * k + 0.5 * blotch(i, j, k, 2)))
    return p


if __name__ == "__main__":
    treatise().write("item/formation_treatise")
    manuscript().write("item/formation_manuscript")
    cultivation_book().write("item/cultivation_book")
