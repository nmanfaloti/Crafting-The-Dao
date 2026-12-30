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

# The same drop, of fire, with a feather in it
VERMILION = [
    "................",
    ".......o........",
    "......o4o..o....",
    "..o..o44o.o4o...",
    ".o4o.o34oo34o...",
    ".o34oo333o33o...",
    "..o3333233332o..",
    "..o233wwww332o..",
    ".o233w44www32o..",
    ".o23w4w4ww332o..",
    ".o23w44w4w332o..",
    ".o223wwww3321o..",
    "..o2233332211o..",
    "...o11222211o...",
    "....oooooooo....",
    "................",
]
VERMILION_COLORS = {"o": "#4a0710", "1": "#8c1414", "2": "#c8301a", "3": "#f0621e", "4": "#ffcb4e", "w": "#fff0a0"}

# Two wings that rise from a flame
FIRE = [
    "..................",
    ".gg............gg.",
    ".g4g..........g4g.",
    ".g34g........g43g.",
    ".g234g..oo..g432g.",
    "..g234.o44o.432g..",
    "..g2234o44o4322g..",
    "...g223oww3o22g...",
    "...g12o4ww4o21g...",
    "....g1o4ww4o1g....",
    ".....go4ww4og.....",
    "......o3443o......",
    "......o2332o......",
    ".......o22o.......",
    "......g.oo.g......",
    ".....g..22..g.....",
    "........gg........",
    "..................",
]
FIRE_COLORS = {**VERMILION_COLORS, "g": "#7a0f14"}

# A drop of white steel, scratched by three claws
STEEL = [
    "................",
    ".......oo.......",
    "......o44o......",
    "......o44o......",
    ".....o4443o.....",
    "....o444333o....",
    "...o4wg433g3o...",
    "..o44gw33gw32o..",
    "..o4gw33gw3g2o..",
    ".o44g33gw3gw22o.",
    ".o4gw3gw3gw222o.",
    ".o3g33g33g2221o.",
    "..o333332222 1o.",
    "...o3322221 1o..",
    "....ooo111ooo...",
    ".......ooo......",
]
STEEL = [row.replace(" ", "1") for row in STEEL]
STEEL_COLORS = {"o": "#1b1e2b", "1": "#4b5468", "2": "#7a869c", "3": "#aab7c9", "4": "#ecf2fa", "w": "#fff3c0", "g": "#ffb52e"}

# The face of a tiger
MASK = [
    "..................",
    "..oo..........oo..",
    ".o44o........o44o.",
    ".o4r4oooooooo4r4o.",
    ".o44443k33k34444o.",
    "..o4444k33k4444o..",
    "..o444kkkkkk444o..",
    ".o44444k33k44444o.",
    ".okk4444444444kko.",
    ".o44kk444444kk44o.",
    ".o44gwk4444kwg44o.",
    ".okk4kk4444kk4kko.",
    ".o44444rrrr44444o.",
    "..okk444rr444kko..",
    "...o44k4kk4k44o...",
    "....o44wkkw44o....",
    ".....oow44woo.....",
    ".......oooo.......",
]
MASK_COLORS = {"o": "#1b1e2b", "k": "#2f3345", "3": "#d0d2da", "4": "#f4f4f0", "r": "#c2636a", "g": "#ff9d1c", "w": "#ffd84a"}

# A drop of black water, with a plate of shell shining in it
WATER = [
    "................",
    ".......oo.......",
    "......o33o......",
    "......o32o......",
    ".....o3322o.....",
    "....o332221o....",
    "...o33cccc21o...",
    "..o33c2222c21o..",
    "..o3c22ww22c1o..",
    ".o33c2wccw2c21o.",
    ".o33c2wccw2c21o.",
    ".o322c2ww2c211o.",
    "..o222c22c211o..",
    "...o222cc211o...",
    "....ooo111ooo...",
    ".......ooo......",
]
WATER_COLORS = {"o": "#070a14", "1": "#0f1a2e", "2": "#1a2f4c", "3": "#35597e", "c": "#4fd4ee", "w": "#e6feff"}

# A shell seen from above, and the serpent around it
SHELL = [
    "......oooooo......",
    "....oo2cccc2oo....",
    "...o2c222222c2o...",
    "..o2c2oooooo2c2o..",
    ".o2c2o333333o2c2o.",
    ".oc2o33o33o33o2co.",
    "o2c2o3o3333o3o2c2o",
    "oc2o3o33oo33o3o2co",
    "oc2o33o3333o33o2co",
    "oc2o33o3333o33o2co",
    "oc2o3o33oo33o3o2co",
    "o2c2o3o3333o3o2c2o",
    ".oc2o33o33o33o2co.",
    ".o2c2o333333o2cwo.",
    "..o2c2oooooo2cwwao",
    "...o2c222222cwwwo.",
    "....oo2cccc2ooo...",
    "......oooooo......",
]
SHELL_COLORS = {"o": "#070a14", "2": "#2d6f9f", "c": "#8fe6f8", "w": "#e6feff", "3": "#3b5a63", "a": "#ff9a2a"}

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
    paint(VERMILION, VERMILION_COLORS, "item/vermilion_essence.png")
    paint(WATER, WATER_COLORS, "item/black_essence.png")
    paint(SHELL, SHELL_COLORS, "mob_effect/black_blessing.png")
    paint(STEEL, STEEL_COLORS, "item/white_essence.png")
    paint(MASK, MASK_COLORS, "mob_effect/white_blessing.png")
    paint(FIRE, FIRE_COLORS, "mob_effect/vermilion_blessing.png")
    for i, leaf in enumerate(LEAVES):
        paint(leaf, LEAF_COLORS, f"particle/leaf_{i}.png")
