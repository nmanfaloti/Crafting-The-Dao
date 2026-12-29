"""
Pictures and models of the kitchen: the cooking pot, the table of the feast, the bowls of the dishes and the icons of their effects.

    python tools/kitchen_art.py           (needs Pillow)
"""
import json
import pathlib

from PIL import Image

from remedy_models import box, disc, write

ASSETS = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod"
TEXTURES = ASSETS / "textures"

# THE BOWL. r: rim, b B: body, f: foot, 1 2 3: what is in it, from the shadow to the light
BOWL = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "....rrrrrrrr....",
    "..rr11111111rr..",
    ".r112222222211r.",
    ".r122233332221r.",
    ".Rr1222332221rR.",
    ".bRRrrrrrrrrRRb.",
    "..bBBBBBBBBBBb..",
    "..bpBBpBBpBBpb..",
    "...bbBBBBBBbb...",
    "....ffffffff....",
    "................",
]
CELADON = {"r": "#d3ecd9", "R": "#a9d3b6", "B": "#7fb796", "b": "#4c8368", "p": "#5f9c7d", "f": "#33594a"}
BLUE = {"r": "#f4f6f8", "R": "#d5dde6", "B": "#c3cedb", "b": "#7d8ea6", "p": "#3d62a8", "f": "#56657d"}
LACQUER = {"r": "#d5493a", "R": "#a62c24", "B": "#4a2622", "b": "#2a1413", "p": "#d8a03c", "f": "#1b0c0c"}
WOOD = {"r": "#c99a5e", "R": "#a97a43", "B": "#8a5f34", "b": "#573a20", "p": "#6d4927", "f": "#3d2714"}
GOLDEN = {"r": "#ffe9a0", "R": "#f2bf4a", "B": "#c9892a", "b": "#7c4d16", "p": "#fff3c4", "f": "#5a3510"}
CLAY = {"r": "#d79a6a", "R": "#b87449", "B": "#96583a", "b": "#5f3423", "p": "#e8c08a", "f": "#432317"}

# What lies on each: its bowl, its broth, its own colours, then rows from the top of the picture
DISHES = {
    "jade_congee": (CELADON, ("#a8c98f", "#cfe6b4", "#ecf7d6"), {"g": "#5fae5a", "G": "#93d873", "n": "#c79a4e", "N": "#f0d491", "o": "#c23a2c", "O": "#ee6a4a"}, """
................
................
................
................
.......nn.......
......nNNn......
....GgnNNn.oO...
...gG..nn..o.G..
....oO...Gg.gG..
.....o..gG......"""),
    "ginger_soup": (CLAY, ("#a55a1e", "#d98a35", "#f3b75a"), {"m": "#5e2f1d", "M": "#8f4d2f", "L": "#b9704a", "y": "#c98f2c", "Y": "#ffe08a", "g": "#4f9a3f", "G": "#8fd45c"}, """
................
................
................
.....mm.........
....mLLm..yy....
...mLMMm.yYYy...
...mMMMmmyYYy...
....mmmLLmyy.g..
...G.gmMMm..Gg..
....g..mm.gG...."""),
    "tea_eggs": (BLUE, ("#3f2213", "#5f3820", "#845233"), {"k": "#4a2a18", "e": "#b07a4c", "E": "#e2b98a", "W": "#fbe7c8", "c": "#7a4a2a"}, """
................
................
......kkk.......
.....kWEck......
..kk.kEceek.kk..
.kWEkkcEeekkWEk.
.kEcekkkkkkEcek.
.kceeckWEkkceck.
..kekkEcEekkek..
.....kkeeck....."""),
    "honey_cakes": (WOOD, ("#8e5a22", "#bb7d2e", "#dca045"), {"k": "#8a5418", "d": "#d99a3c", "D": "#f3c763", "W": "#fff0b8", "h": "#ff9d1f", "H": "#ffd257"}, """
................
......kkkk......
.....kDWHhk.....
.....kDDhdk.....
...kkkddddkkk...
..kDWHkkkkDWHk..
..kDDhhkkDDHhk..
..kddhdkkdddhk..
...kkkk..kkkk...
................"""),
    "peach_compote": (BLUE, ("#c9506a", "#f07f86", "#ffb39c"), {"k": "#a8364f", "p": "#f28a72", "P": "#ffc08e", "W": "#fff0cf", "h": "#f2a724", "g": "#5aa04a", "G": "#9ad567"}, """
................
................
.........gg.....
........gGg.....
....kkkk.kkkk...
...kPWPpkPWPpk..
...kPPppkPPppk..
..h.kppk.kppk...
...hkPWPpk.h.G..
.....kkkk.h....."""),
    "mushroom_noodles": (LACQUER, ("#8a5a2c", "#c08a44", "#dfb066"), {"n": "#cf9f4a", "N": "#f7dc8e", "v": "#4d2f6e", "V": "#8457b0", "L": "#c39ae0", "s": "#e9d9c4", "w": "#fffaf0", "y": "#ffb52e"}, """
................
................
....vvvv........
...vLVVVv.......
...vVVVVv.wwww..
....vssv.wwyyww.
..nNnssNnwyyyyw.
..NnNNnNNnwwwnN.
..nNnNnNnNnNnNn.
...NnNNnNnNNnN.."""),
    "bamboo_shoots": (CELADON, ("#5b8a34", "#87b34a", "#b5d670"), {"k": "#5c7a2c", "c": "#d3c777", "C": "#f6efb4", "g": "#4f9a45", "G": "#8ed05e", "r": "#c8321f", "R": "#ff6a45"}, """
................
................
.......kk.......
....kkkCck......
...kCCkCcck.kk..
...kcCckccgkCck.
..rkgcCckkgkCcck
..Rrkgcck.rRkcg.
...G.kkkgG.r.k..
.....rR..gG....."""),
    "hunter_stew": (CLAY, ("#4d1c12", "#7c3220", "#a5482c"), {"k": "#2c120c", "m": "#6e3322", "M": "#a65638", "L": "#d58a5c", "v": "#5a3a80", "V": "#9b72c4", "n": "#c79a4e", "N": "#f3dc9e", "g": "#7bbf4e"}, """
................
................
.......kkk......
..vvv.kLMMk.....
.vVVVvkMMmk.nn..
.vVVvkkmmkknNNn.
..nnkLMkkLMknn..
..NnkMmkkMMmk.g.
...g.kk..kkk.g..
......gN..n....."""),
    # The legendary ones, in gold
    "tiger_roast": (GOLDEN, ("#7a3a14", "#b06020", "#de9440"), {"k": "#3a1a0c", "m": "#9a4a1c", "M": "#d07a30", "L": "#ffc070", "w": "#fffaf0", "W": "#d8d2c4", "x": "#33303a", "g": "#6fbf4a"}, """
................
...........ww...
..........wWw...
.....kkkkkW.....
....kLLMxMMk....
...kLMxMMxMmk...
...kMMxMMxMmk.g.
...kMmxMmxmmkgg.
.g.kkmmmmmmkk.g.
..gg.kkkkkk....."""),
    "serpent_broth": (GOLDEN, ("#1f7a5c", "#38b488", "#8ff0c8"), {"k": "#0d4032", "j": "#1f8c66", "J": "#4fd6a0", "W": "#d8ffe8", "y": "#ffc83c", "v": "#5a3a80", "V": "#9b72c4"}, """
................
.......kkk......
......kJWJk.....
.....kJykJJk....
.....kJJJkJk....
......kkkjJk....
..vv.kkkkJjk.kk.
.vVVkJWJJjkkkJjk
..vvkJjkkkkJWJk.
.....kk...kkkk.."""),
    "frost_hotpot": (GOLDEN, ("#4f9cc0", "#86cdea", "#d2f4ff"), {"k": "#234a66", "m": "#a8485a", "M": "#d87a86", "L": "#f8c4c4", "i": "#7fc8f0", "I": "#c8f0ff", "W": "#ffffff", "v": "#5a3a80", "V": "#9b72c4"}, """
................
........I.......
.......iWi......
....I.iIWIi.I...
.kkk.iWIWIWi....
kLMMk.iIWIi.vv..
kMLMmk.iWi.vVVv.
.kMLmk.kkkk.vv..
..kkkkkLMMmk....
......kkkkk....."""),
    "qilin_noodles": (GOLDEN, ("#3c4aa0", "#6478d8", "#a8b8ff"), {"n": "#d8a53c", "N": "#ffe89a", "k": "#1e2458", "b": "#4a5cc8", "B": "#8fa4ff", "y": "#ffd23c", "W": "#fffbe0", "w": "#ffffff", "e": "#ffb52e"}, """
................
.........yy.....
........yW......
.kkk...yWyy.....
kBBbk....Wy.www.
kBbbk...yy.wweew
.kkknNNnyNnwweew
..NnNNnNNnNnwww.
..nNnNnNnNnNnNn.
...NnNNnNnNNnN.."""),
    "lion_braise": (GOLDEN, ("#8c1e0c", "#d2441a", "#ff8a3a"), {"k": "#240a08", "m": "#6a1c10", "M": "#b03a1c", "L": "#ff7a32", "y": "#ffd04a", "W": "#fff4c0", "r": "#d9301c"}, """
.......r........
......ryr..r....
..r..ryWyr.yr...
..yr.kkkkkryWr..
.ryrkLyMMMkkyr..
..kkLMMmMLMmk...
.kLMkMmmMMymkk..
.kMMmkkmmmkkLMk.
..kmmLMkkkLMMmk.
...kkkk...kkkk.."""),
    # What it is, nobody knows
    "dubious_stew": (WOOD, ("#4a4a20", "#6f6a3a", "#97904e"), {"k": "#2c2c14", "g": "#7ea04a", "G": "#b4d868", "w": "#efe9d0", "e": "#1a1a10", "v": "#6a4a6e", "b": "#8a6a3a"}, """
................
................
....g...........
...gGg....kk....
....g...kkwwk...
......kkwbkek...
..kk.kwwk.kk.g..
.kvvkkkkg...gGg.
.kvvk.gGg.bb.g..
..kk...g.bbb...."""),
}

# THINGS, on their own
THINGS = {
    "cooking_fan": ({"k": "#4a2a18", "p": "#f2e6c8", "P": "#fffaf0", "s": "#d8c49a", "r": "#c03a2c", "R": "#ee6a4a", "w": "#8a5a34", "W": "#c08a54"}, """
................
.....kkkkkk.....
...kkPPsPPskk...
..kPsPPsPPsPpk..
.kPPsPPrRPsPPpk.
.kPPsPrRRrsPPsk.
kPsPPsRRRRsPsPpk
kPPsPsrRRrsPsPpk
.kPsPPsrrsPsPpk.
.kPPsPsPsPsPppk.
..kppsPsPsPppk..
...kkpspspkkk...
.....kkWkk......
......kWk.......
......kwk.......
.......k........"""),
    "ladle": ({"k": "#4e2416", "c": "#b5623c", "C": "#e0906a", "W": "#ffd2b0", "d": "#7e3c24", "s": "#6d4927", "S": "#a97a43"}, """
.............kk.
............kSsk
............kSk.
...........kSk..
..........kSsk..
.........kSsk...
........kSsk....
.......kSsk.....
......kCck......
..kkkkkcck......
.kCWCcccdk......
kCddddddck......
kcddddddck......
.kcccccck.......
..kccddk........
...kkkk........."""),
}

# A piece of a beast: its fat, its flesh, then its coat over the edge and what it left there
MEAT = """
................
........kkkkk...
......kkHhxhhk..
....kkHhxhhhxhk.
...kHhhwwwwwhhk.
..khxwwMMLMMwxk.
..khwMLMMMMMwhk.
.khwMMMMmMLMwk..
.kxwMLMmmMMMwk..
.khwMMMMMMLwk...
.khwMLMMMMwk....
..kwwMMLwwkkk...
...kkwwwkkOWOk..
.....kkk.kWOWWk.
..........kOWOk.
...........kkk.."""
FLESH = {"k": "#3a1414", "w": "#f0d8c0", "m": "#8e2c30", "M": "#c04a48", "L": "#e88478", "o": "#cdbfa8", "O": "#efe6d2", "W": "#ffffff"}
MEATS = {
    "white_tiger": {"h": "#dcdcd6", "H": "#ffffff", "x": "#272934"},
    "jade_serpent": {"h": "#218c64", "H": "#54d8a0", "x": "#ffc83c", "m": "#a86a70", "M": "#e0a0a0", "L": "#f8ccc8", "k": "#103c30"},
    "frost_wolf": {"h": "#7fa7c6", "H": "#d8f2ff", "x": "#4a7090", "m": "#7a3a58", "M": "#b0607c", "L": "#e0a0b4", "k": "#2a2c48"},
    "thunder_qilin": {"h": "#2c3883", "H": "#6478d8", "x": "#ffc83c", "m": "#6a2c6a", "M": "#a04c98", "L": "#d890d0", "k": "#1a1a48"},
    "ember_lion": {"h": "#2e2226", "H": "#7a3a24", "x": "#ff8a1c", "m": "#9a2410", "M": "#e0501c", "L": "#ffa24a", "k": "#1c0c0a"},
}

# What a burnt dish turns to, from the shadow to the light, and the smoke over it
CHAR = ("#120c0a", "#1f1613", "#30231e", "#46362f", "#5e4c44")
SMOKE_TONES = {"s": "#6b6663", "S": "#9a9491"}
SMOKE = """
.....s..........
....sS....s.....
.....Ss...Ss....
......S..sS.....
.....s....s....."""

EFFECTS = {
    # a drop of Qi that falls in water
    "qi_spring": ({"k": "#0f4a3d", "a": "#2a9a78", "A": "#6fe0b8", "W": "#e8fff4"}, """
.......kk.......
......kAak......
......kAak......
.....kAAaak.....
....kAWAaaak....
....kWWAAaak....
....kAWAAaak....
....kAAAaaak....
.....kaaaak.....
......kkkk......
..kkk......kkk..
.kAAAkkkkkkAAAk.
k..kkAAAAAAkk..k
.kkk..kkkk..kkk.
....kkAAAAkk....
......kkkk......"""),
    # a flame in the belly
    "inner_warmth": ({"k": "#7a2410", "r": "#d9481c", "o": "#ff8a2e", "y": "#ffcf4f", "W": "#fff6cf"}, """
.......k........
......krk.......
......krrk......
.....krork..k...
.k...kroork.rk..
krk.krooorkkrk..
krrkkrooyorrork.
kroorroyyoorork.
.kroooyyyyooork.
.kroyoyWWyooork.
.kroyyyWWWyyork.
..kroyWWWWyork..
..kroyyWWyyork..
...krooyyoork...
....kkrrrrkk....
......kkkk......"""),
    # three claws that tear
    "might": ({"k": "#4a0f0c", "r": "#c8321f", "R": "#ff6a45", "W": "#ffe4c8"}, """
............kk..
.......kk..kWk..
..kk..kWk.kWRk..
.kWk..kWRkkWRk..
.kWRk.kWRk.kWRk.
.kWRk.kWRRkkWRk.
..kWRkkWRRk.kWRk
..kWRk.kWRk.kWRk
..kWRRkkWRRkkRrk
...kWRk.kWRk.kRk
...kRRk.kRRk.krk
....kRk..kRk..k.
....krk..krk....
.....kk...kk....
................
................"""),
    # a golden drop that washes a dark stain
    "cleansing": ({"k": "#7c5210", "h": "#dc9a24", "H": "#ffd257", "W": "#fffbe0", "v": "#5d4a86", "s": "#fff3a8"}, """
..s.............
.sWs....k.......
..s....kHk......
.......kHhk.....
......kHHhk..s..
.....kHWHhhk....
....kHWWHHhhk...
....kHWHHHhhk...
....kHHHHhhhk...
.s..khHHhhhhk...
sWs..khhhhhk....
.s....kkkkk..v..
...v......v.vvv.
..vvv..s.vvv.v..
...v..sWs.v.....
.......s........"""),
}


def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def paint(image, rows, tones, at=(0, 0)):
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != "." and 0 <= x + at[0] < image.width and 0 <= y + at[1] < image.height:
                image.putpixel((x + at[0], y + at[1]), rgb(tones[letter]))


def charred(color):
    red, green, blue, _ = rgb(color)
    return CHAR[min(len(CHAR) - 1, int((0.3 * red + 0.59 * green + 0.11 * blue) / 256 * len(CHAR)))]


def dish(name, bowl, broth, tones, rows, smoke=False):
    image = Image.new("RGBA", (16, 16))
    if smoke:
        paint(image, SMOKE.strip("\n").split("\n"), SMOKE_TONES)
    paint(image, BOWL, {**bowl, **dict(zip("123", broth))})
    paint(image, rows.strip("\n").split("\n"), tones)
    paint(image, ["." * 16] * 10 + BOWL[10:], bowl)                     # the front of the bowl hides what is behind
    image.save(TEXTURES / f"item/{name}.png")


def flat_model(name, **more):
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"ctdmod:item/{name}"}, **more}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=2) + "\n")


def icons():
    for name, (bowl, broth, tones, rows) in DISHES.items():
        dish(name, bowl, broth, tones, rows)
        dish(f"{name}_burnt", bowl, CHAR[:3], {letter: charred(color) for letter, color in tones.items()}, rows, smoke=True)
        flat_model(name, overrides=[{"predicate": {"ctdmod:burnt": 1}, "model": f"ctdmod:item/{name}_burnt"}])
        flat_model(f"{name}_burnt")
    things = {**THINGS, **{f"{beast}_meat": ({**FLESH, **coat}, MEAT) for beast, coat in MEATS.items()}}
    for name, (tones, rows) in things.items():
        image = Image.new("RGBA", (16, 16))
        paint(image, rows.strip("\n").split("\n"), tones)
        image.save(TEXTURES / f"item/{name}.png")
        flat_model(name)
    for name, (tones, rows) in EFFECTS.items():
        image = Image.new("RGBA", (18, 18))
        paint(image, rows.strip("\n").split("\n"), tones, (1, 1))
        image.save(TEXTURES / f"mob_effect/{name}.png")


# THE MODELS

IRON, COPPER, DARK = "minecraft:block/anvil", "minecraft:block/copper_block", "minecraft:block/dark_oak_planks"
PORCELAIN, GREY = "minecraft:block/white_glazed_terracotta", "minecraft:block/white_concrete_powder"
INNER = 5.4
FIRE_TOP = -9


def pot():
    short = [box([x, 0, z], [x + 2, 3, z + 2], "#iron") for x in (3, 11) for z in (3, 11)]
    # Down to the logs of the campfire below; anywhere else, they are in the ground
    legs = [box([x, FIRE_TOP, z], [x + 1.5, 6, z + 1.5], "#iron", uv=True) for x in (1.5, 13) for z in (1.5, 13)]
    legs += [box([2.25, 3.4, 2.25], [13.75, 4.4, 3], "#iron"), box([2.25, 3.4, 13], [13.75, 4.4, 13.75], "#iron")]
    parts = disc(2, 3, 4.6, 0, "#iron") + disc(3, 5, 6.2, 0, "#iron") + disc(5, 10, 7, INNER, "#iron") + disc(10, 12, 6.3, INNER, "#iron")
    parts += disc(12, 13, 7.2, INNER, "#copper")
    for x in (0, 14):                                                   # two handles, over the rim
        parts += [box([x, 9, 6], [x + 2, 10, 10], "#copper"), box([0 if x == 0 else 15, 10, 6], [1 if x == 0 else 16, 12, 7], "#copper"),
                  box([0 if x == 0 else 15, 10, 9], [1 if x == 0 else 16, 12, 10], "#copper")]
    write("block/cooking_pot.json", {"iron": IRON, "copper": COPPER}, legs + parts, parent="minecraft:block/block")
    write("item/cooking_pot.json", {"iron": IRON, "copper": COPPER}, short + parts, parent="minecraft:block/block")
    write("cuisine/broth.json", {"water": "minecraft:block/water_still"}, disc(-0.4, 0, INNER, 0, "#water", tint=True, skip=("down",)))


def shifted(elements, x, y, z):
    return [{**e, "from": [e["from"][0] + x, e["from"][1] + y, e["from"][2] + z], "to": [e["to"][0] + x, e["to"][1] + y, e["to"][2] + z]} for e in elements]


def bowl():
    walls = [box([6.6, 0, 6.6], [9.4, 0.5, 9.4], "#bowl", uv=True)]
    walls += [box(a, b, "#bowl", uv=True) for a, b in (([6.2, 0.5, 6.2], [9.8, 1.7, 6.8]), ([6.2, 0.5, 9.2], [9.8, 1.7, 9.8]),
                                                       ([6.2, 0.5, 6.8], [6.8, 1.7, 9.2]), ([9.2, 0.5, 6.8], [9.8, 1.7, 9.2]))]
    return walls, [box([6.8, 0.5, 6.8], [9.2, 1.35, 9.2], "#content", ("down",), uv=True, tint=True)]


def tureen():
    walls = disc(0, 0.8, 2.2, 0, "#bowl") + disc(0.8, 1.6, 3.2, 0, "#bowl") + disc(1.6, 3.6, 3.7, 2.8, "#bowl") + disc(3.6, 4, 4.1, 2.8, "#rim")
    return walls, disc(1.6, 3.3, 2.8, 0, "#content", tint=True, skip=("down",))


def feast():
    dishes = {"bowl": "minecraft:block/quartz_block_side", "rim": "minecraft:block/gold_block", "content": GREY}
    table = [box([0, 4.5, 0], [16, 5.75, 16], "#wood")] + [box([x, 0, z], [x + 2, 4.5, z + 2], "#wood") for x in (1, 13) for z in (1, 13)]
    table += [box([0, 5.75, 4], [16, 6, 12], "#cloth", ("down",)), box([-0.1, 3.5, 4], [0, 6, 12], "#cloth", ("east",)), box([16, 3.5, 4], [16.1, 6, 12], "#cloth", ("west",)),
              box([1, 3.2, 3], [15, 4.5, 3.6], "#wood"), box([1, 3.2, 12.4], [15, 4.5, 13], "#wood")]
    table += [box([0, 5.75, 0], [16, 6, 4], "#wood", ("down",)), box([0, 5.75, 12], [16, 6, 16], "#wood", ("down",))]
    woods = {"wood": DARK, "cloth": "minecraft:block/red_wool"}
    write("block/feast.json", woods, table, parent="minecraft:block/block")
    (one, broth), (big, soup) = bowl(), tureen()
    write("cuisine/bowl.json", dishes, one)
    write("cuisine/bowl_content.json", {"content": GREY}, broth)
    write("cuisine/tureen.json", dishes, big)
    write("cuisine/tureen_content.json", {"content": GREY}, soup)
    # In the hand, all together
    full = table + shifted(big + soup, 0, 6, 0)
    for i in range(8):
        cos, sin, along = (1, 0, -1, 0)[i % 4], (0, 1, 0, -1)[i % 4], 2.4 if i < 4 else -2.4
        full += shifted(one + broth, cos * 5.9 - sin * along, 6, sin * 5.9 + cos * along)
    write("item/feast_full.json", {**woods, **dishes}, full, parent="minecraft:block/block")


if __name__ == "__main__":
    icons()
    pot()
    feast()
