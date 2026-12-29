"""
Pictures of the seasons: the dead leaves, tinted by the game, the shard of a star, and what the Azure Dragon
gives.

    python tools/season_art.py           (needs Pillow)
"""
import pathlib

from PIL import Image

TEXTURES = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/textures"

SHARD = [
    "................",
    "..........o.....",
    ".........o3o....",
    "........o33o....",
    "...o....o32o....",
    "..o3o..o332o....",
    "..o32oo332o.....",
    "...o323332o.....",
    "...o2333w32oo...",
    "....o33ww3332o..",
    "...o2333w322o...",
    "..o23323321o....",
    ".o221oo221o.....",
    "..oo..o21o......",
    ".......oo.......",
    "................",
]
SHARD_COLORS = {"o": "#2a2f6b", "1": "#5a64c8", "2": "#7fa4f2", "3": "#bfdcff", "w": "#ffffff"}

# A drop of green light with a sprout coiled in it, like a small dragon
ESSENCE = [
    "................",
    ".......oo.......",
    "......o4oo......",
    ".....o44oo......",
    ".....o34o.......",
    "....o2333oo.....",
    "...o233333oo....",
    "..o23wwww332o...",
    "..o3w1111w32o...",
    ".o23w1ww1w331o..",
    ".o23w1w11w331o..",
    ".o223w1ww3321o..",
    "..o223111332o...",
    "..oo2222221oo...",
    "....oooooo......",
    "................",
]
ESSENCE_COLORS = {"o": "#073a4c", "1": "#0f6f78", "2": "#1ba58c", "3": "#4fdc9c", "4": "#c2ffb8", "w": "#f4ffe0"}

# Two small horns over a leaf
BLESSING = [
    "..................",
    "...g..........g...",
    "..gg..g....g..gg..",
    "...gg.g....g.gg...",
    "....ggg....ggg....",
    ".....ggg..ggg.....",
    "......oooooo......",
    ".....o344443o.....",
    "....o34444443o....",
    "....o3wo44ow3o....",
    "....o34444443o....",
    ".....o344443o.....",
    ".....o234432o.....",
    "......o3443o......",
    "......o2332o......",
    ".......oooo.......",
    "..................",
    "..................",
]
BLESSING_COLORS = {**ESSENCE_COLORS, "g": "#ffc94a", "3": "#1c93aa", "4": "#6fdad6", "2": "#13708c"}

# Seen flat, from the side, and folded
LEAVES = [
    ["........", "...22...", "..2332..", ".233132.", ".231332.", "..2132..", "...1....", "..1....."],
    ["........", "......2.", "....232.", "..2331..", ".23132..", ".2122...", ".1......", "........"],
    ["........", "........", "..222...", ".233322.", "..111332", "....221.", "........", "........"],
]
# Bright greys: the colour of the season is multiplied by them
LEAF_COLORS = {"1": "#a0a0a0", "2": "#d0d0d0", "3": "#ffffff"}


def paint(rows, colors, path):
    image = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), tuple(bytes.fromhex(colors[key][1:])) + (255,))
    image.save(TEXTURES / path)


if __name__ == "__main__":
    paint(SHARD, SHARD_COLORS, "item/star_shard.png")
    paint(ESSENCE, ESSENCE_COLORS, "item/azure_essence.png")
    paint(BLESSING, BLESSING_COLORS, "mob_effect/azure_blessing.png")
    for i, leaf in enumerate(LEAVES):
        paint(leaf, LEAF_COLORS, f"particle/leaf_{i}.png")
