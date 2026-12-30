"""
Pictures of the seasons: the dead leaves, tinted by the game, and the shard of a star.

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
    for i, leaf in enumerate(LEAVES):
        paint(leaf, LEAF_COLORS, f"particle/leaf_{i}.png")
