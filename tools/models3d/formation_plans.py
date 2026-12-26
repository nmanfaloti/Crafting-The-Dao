"""
The plans of the formations: an open scroll, with the symbol and the colour of its formation.

    python tools/models3d/formation_plans.py       (plain Python: numpy and Pillow)

A new formation = a line in PLANS. Without its own look, a plan is drawn blank.
Units are pixels, x to the right, z up, y away from the viewer; the origin is the middle of the item.
"""
import json
import math
from pathlib import Path

import voxel

voxel.HOME = Path(__file__).resolve().parents[2].as_posix() + "/"        # before pixel_pots, which reads it

from pixel_items import PALETTES, cuboid                            # noqa: E402
from pixel_pots import Pot, blotch, colour, save                    # noqa: E402

PALETTES["parchment"] = ("#8a6a3c", "#bd985f", "#e0c08a", "#f3dcae", "#fdf0d2")
BLANK = ("#241730", "#38224a", "#4f3167")
HALF = 5                                                            # of the side of a symbol

# formation: (dark, main and light tones, symbol from top to bottom). # main, + light, o gold
PLANS = {
    "qi_gathering": (("#126c52", "#24a477", "#72f5be"), (
        "..#####...",
        ".#.....#..",
        "#..###..#.",
        "#.#...#.#.",
        "#.#.+.#.#.",
        "#.#..##.#.",
        "#..#...#..",
        ".#..###...",
        "..#.......",
        "...####...",
    )),
    "spirit_source": (("#156c88", "#23aace", "#85ffff"), (
        "....##....",
        "....##....",
        "...#++#...",
        "...#++#...",
        "..#++++#..",
        "..#++++#..",
        "...####...",
        ".#......#.",
        "#.##..##.#",
        "...####...",
    )),
    "serene_heart": (("#a43b68", "#e36797", "#ffc2e2"), (
        "..........",
        "....##....",
        "...#++#...",
        ".#.#++#.#.",
        "#+##++##+#",
        "#++#++#++#",
        ".#++##++#.",
        "..######..",
        "..........",
        ".########.",
    )),
    "celestial_shield": (("#244d9f", "#3b80e7", "#a6e3ff"), (
        "##########",
        "#++++++++#",
        "#+++oo+++#",
        "#++oooo++#",
        "#+++oo+++#",
        "#+++oo+++#",
        ".#++oo++#.",
        ".#++++++#.",
        "..#++++#..",
        "....##....",
    )),
    "concealment": (("#363c4b", "#5b657d", "#b7c5df"), (
        "..........",
        "...####...",
        ".##++++##.",
        "#++#++#++#",
        "#+######+#",
        ".########.",
        "..#.##.#..",
        "..........",
        ".##.##.##.",
        "..........",
    )),
    "illusion_mist": (("#6e5a9f", "#a48ddf", "#f4e3ff"), (
        "....###...",
        "..##+++#..",
        ".#+++++##.",
        "#+++++++##",
        ".#########",
        "..........",
        ".#######..",
        "..........",
        "...######.",
        "..........",
    )),
    "celestial_eye": (("#244d9f", "#3b80e7", "#a6e3ff"), (
        "....#.....",
        ".#..#...#.",
        "..#....#..",
        "...####...",
        ".##++++##.",
        "#++#oo#++#",
        "#++#oo#++#",
        ".##++++##.",
        "...####...",
        "..........",
    )),
    "eternal_spring": (("#376c24", "#5baa37", "#c1fc6f"), (
        "..........",
        ".##....##.",
        "#++#..#++#",
        "#+++##+++#",
        ".#++##++#.",
        "..######..",
        "....##....",
        "....##....",
        "....##....",
        "..######..",
    )),
    "storage": (("#804719", "#c37528", "#ffbe5a"), (
        "..........",
        ".########.",
        "#++++++++#",
        "#++++++++#",
        "####oo####",
        "#+++oo+++#",
        "#++++++++#",
        "#++++++++#",
        "##########",
        "..........",
    )),
    "time_river": (("#84632e", "#be9445", "#fff2a4"), (
        "##########",
        ".#++++++#.",
        ".#oooooo#.",
        "..#oooo#..",
        "...#oo#...",
        "...#o+#...",
        "..#+o++#..",
        ".#++oo++#.",
        ".#oooooo#.",
        "##########",
    )),
    "teleportation": (("#3e1f6f", "#7f41d0", "#d794ff"), (
        "...####...",
        "..#++++#..",
        ".#++oo++#.",
        ".#+o..o+#.",
        ".#+o..o+#.",
        ".#+o..o+#.",
        ".#+o..o+#.",
        ".#++oo++#.",
        "..#++++#..",
        "...####...",
    )),
    "gravity_domain": (("#482d61", "#7f4eab", "#d5a4ff"), (
        "#...##...#",
        ".#..##..#.",
        "....##....",
        "....##....",
        ".########.",
        "..######..",
        "...####...",
        "#...##...#",
        "##......##",
        "##########",
    )),
    "labyrinth": (("#185a5d", "#289294", "#81e9e3"), (
        "##########",
        "#........#",
        "#.######.#",
        "#.#....#.#",
        "#.#.##.#.#",
        "#.#.+#.#.#",
        "#.#..#.#.#",
        "#.####.#.#",
        "#......#..",
        "##########",
    )),
    "five_elements_prison": (("#804719", "#c37528", "#ffbe5a"), (
        "####oo####",
        "#..#..#..#",
        "#..#..#..#",
        "#..#..#..#",
        "#++#++#++#",
        "#++#++#++#",
        "#..#..#..#",
        "#..#..#..#",
        "#..#..#..#",
        "##########",
    )),
    "ten_thousand_swords": (("#404e60", "#70869f", "#dbefff"), (
        ".......+++",
        "......++##",
        ".....++##.",
        "....++##..",
        "...++##...",
        "o.++##....",
        "oo+##.....",
        ".ooo......",
        ".#ooo.....",
        "##..oo....",
    )),
    "immortal_extermination": (("#6f1019", "#c11e28", "#ff6c61"), (
        "....++....",
        "....##....",
        ".o..##..o.",
        ".#..##..#.",
        ".#..##..#.",
        ".#..##..#.",
        ".#.oooo.#.",
        "ooo.##.ooo",
        ".o..##..o.",
        ".o..oo..o.",
    )),
    "nine_thunders": (("#2e3e96", "#4d6aec", "#bad5ff"), (
        "......###.",
        ".....##...",
        "....##....",
        "...##.....",
        "..#######.",
        ".....##...",
        "....##....",
        "...##.....",
        "..##......",
        "..#.......",
    )),
    "blood_sacrifice": (("#6f1019", "#c11e28", "#ff6c61"), (
        "....#.....",
        "....##....",
        "...###....",
        "...####...",
        "..##+###..",
        ".##+#####.",
        ".#++#####.",
        ".#+######.",
        "..######..",
        "...####...",
    )),
    "phoenix_nirvana": (("#a42e0d", "#f86122", "#ffd05a"), (
        "#...oo...#",
        "##..o+..##",
        "###.##.###",
        ".###++###.",
        ".#.#++#.#.",
        "...####...",
        "....##....",
        "...#oo#...",
        "..#.oo.#..",
        ".o..oo..o.",
    )),
    "puppet_army": (("#474b51", "#7a8088", "#d4d9e0"), (
        "..######..",
        ".#++++++#.",
        ".#o++++o#.",
        ".########.",
        ".#.oo.oo#.",
        ".#++++++#.",
        ".##+##+##.",
        "..#++++#..",
        "...####...",
        "..........",
    )),
    "phantom_wall": (("#3b3560", "#8d7fd0", "#e2d9ff"), (
        "##.###.##.",
        "++.+++.o+.",
        "..........",
        "#.###.#..o",
        "+.+++.o...",
        "..........",
        "##.##...o.",
        "++.+o.....",
        "..........",
        "#.##..o..o",
    )),
    "great_protection": (("#925d12", "#d89524", "#fff176"), (
        "....oo....",
        "...oooo...",
        ".########.",
        "#+##++##+#",
        "..#.##.#..",
        ".########.",
        "#++++++++#",
        "..#o##o#..",
        "..#o##o#..",
        ".########.",
    )),
}


def roller(p, middle):
    """Lies from left to right, with a gold cap at both ends."""
    for x in range(-8, 8):
        from_end = min(x + 8, 7 - x)
        radius = (1.1, 2.2, 1.6)[from_end] if from_end < 3 else 1.5
        for y in range(-3, 3):
            for z in range(-3, 3):
                if math.hypot(y + 0.5, z + 0.5) <= radius:
                    name, tone = (("gold", 3.2), ("gold", 4.6), ("wood", 2.6))[from_end] if from_end < 3 else ("parchment", 2.6)
                    p.v[(x, y, middle + z)] = colour(name, tone + 0.45 * z)


def plan(tones, symbol=()):
    p = Pot()
    PALETTES["ink"] = tones
    roller(p, 6)
    roller(p, -7)

    def sheet(x, y, z):
        if x in (-6, 5):                                            # a silk border on both sides
            return colour("ink", 1 if z % 3 else 0)
        shade = 0.9 * (z in (-6, 5)) + 0.5 * (x in (-5, 4))
        return colour("parchment", 3.5 - shade + 0.55 * blotch(x, 1, z, 2.2))
    cuboid(p, (-6, 5), (0, 0), (-6, 5), sheet)
    for down, row in enumerate(symbol):
        for right, letter in enumerate(row):
            if letter != ".":
                p.v[(right - HALF, 0, HALF - 1 - down)] = colour(*{"#": ("ink", 1), "+": ("ink", 2), "o": ("gold", 4)}[letter])
    return p


def write(path, pot):
    pot.write("item/" + path, far=False)
    save(f"item_looks/{path}.json", json.dumps({"mesh": "ctdmod:item/" + path}, indent=2) + "\n")


if __name__ == "__main__":
    write("formation_plan", plan(BLANK))
    for formation, (tones, symbol) in PLANS.items():
        assert len(symbol) == 2 * HALF and all(len(row) == 2 * HALF for row in symbol), formation
        write("formation_plan/" + formation, plan(tones, symbol))
