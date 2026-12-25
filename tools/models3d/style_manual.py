"""
The secret manual of a style of fight, in pixels like the items of pixel_items.py.

    python tools/models3d/style_manual.py       (plain Python: numpy and Pillow)

Units and axes: see formation_items.py.
"""
import formation_items                                              # noqa: F401  (tells voxel where the project is)
from formation_items import ShiningPot
from pixel_items import cuboid, on_edges, plain
from pixel_pots import PALETTES, blotch, colour

PALETTES.update({
    "indigo": ("#0d1a26", "#142a3b", "#1d3d52", "#28536a", "#377086"),
})

# a sword, its point down, on the paper label of the cover
SWORD = ("..o..",
         "..o..",
         ".ooo.",
         "..#..",
         "..#..",
         "..#..",
         "..#..",
         "..#..")


def manual():
    """A thin book of an old school: soft blue covers sewn with a pale thread, a paper label, and pages worn by many hands."""
    p = ShiningPot()
    x, y, z = (-5, 5), (-2, 1), (-8, 7)
    cuboid(p, (-5, 4), (-1, 0), (-8, 6), lambda i, j, k: colour("paper", 2.6 + 0.8 * (j % 2) + 0.7 * blotch(i, j, k, 2)))
    for j in y:
        cuboid(p, x, (j, j), z, lambda i, j, k: None if (i, k) in ((5, 7), (5, -8), (4, -8)) else colour(
            "indigo", (1.2 if on_edges((x, z), (i, k)) else 2.4) + 0.05 * k + 0.5 * blotch(i, j, k, 2.4)))
    cuboid(p, (x[0], x[0]), y, z, plain("indigo", 1.0))
    for k in (-6, -3, 0, 3, 6):                                     # the thread, and the holes it goes through
        cuboid(p, (-5, -4), (y[0], y[0]), (k, k), plain("paper", 3.8))
        cuboid(p, (-5, -4), (y[1], y[1]), (k, k), plain("paper", 3.4))
        cuboid(p, (-5, -5), y, (k, k), plain("paper", 3.0))
    cuboid(p, (-3, -3), (y[0], y[0]), (z[0] + 1, z[1] - 1), plain("indigo", 0.6))
    cuboid(p, (-1, 4), (y[0] - 1, y[0] - 1), (-5, 5), lambda i, j, k: colour("paper", (2.4 if on_edges(((-1, 4), (-5, 5)), (i, k)) else 3.6) + 0.4 * blotch(i, j, k, 2)))
    for row, line in enumerate(SWORD):
        for column, mark in enumerate(line):
            cell = (column - 1, y[0] - 1, 4 - row)
            if mark == "#":
                p.shine(cell, "jade", 4.6 - 0.2 * row)
            elif mark == "o":
                p.v[cell] = colour("iron", 1.2)
    return p


if __name__ == "__main__":
    manual().write("item/style_manual")
