"""
The flat pictures of spirit agriculture: seeds, Jade Shears, Toxic Sludge, jade wheat and its bread, the golden mote.

    python tools/herb_icons.py           (plain Python: numpy and Pillow)

One letter is one pixel, from the darkest colour of the palette (a) to the lightest; a dot is empty.
"""
import math
import pathlib
import random

from PIL import Image

TEXTURES = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/textures"

SEEDS = ("................",
         "................",
         "......ab........",
         ".....acdb.......",
         ".....bcca...ab..",
         "..ab..aa...acdb.",
         ".acdb......bcca.",
         ".bcca..ab...aa..",
         "..aa..acdb......",
         "......bcca......",
         "..ab...aa..ab...",
         ".acdb.....acdb..",
         ".bcca.....bcca..",
         "..aa..ab...aa...",
         ".....bcca.......",
         "......aa........")
BUDS = ("................",
        "................",
        "....ee..........",
        "...eed..........",
        "...abca....ee...",
        "..abcdca..eed...",
        "..bccdcb..abca..",
        "..abccba.abcdca.",
        "...aaaa..bccdcb.",
        ".........abccba.",
        "....ee....aaaa..",
        "...eed..........",
        "...abca.........",
        "..abcdca........",
        "..abccba........",
        "...aaaa.........")
SPORES = ("................",
          "................",
          "......c.........",
          "...c.....abba...",
          "........abccba..",
          "..aaa...bcddcb..",
          ".abcba..abccba..",
          ".bcdcb...abba...",
          ".abcba.......c..",
          "..aaa..c........",
          ".........aaa....",
          "...c....abcba...",
          ".....aa.bcdcb...",
          "....abca.bcba...",
          "....bcdb..aa....",
          ".....aa.........")
HONEY = ("................",
         "......kKKk......",
         "......kKKk......",
         ".....gGGGGg.....",
         "......gGGg......",
         "......gGGg......",
         "....ggGddGgg....",
         "...gGccddccdg...",
         "...gcceddcccg...",
         "..gbcedccjccbg..",
         "..gbcddcjJjcbg..",
         "..gbbcdccjccbg..",
         "..gabbccccccbg..",
         "...gabbbccbbg...",
         "....gaabbbag....",
         ".....gggggg.....")
STONE = ("................",
         "................",
         ".........ee.....",
         "........ee......",
         ".....aaeeaa.....",
         "....abbeecba....",
         "...abceeeecba...",
         "...bcddeeddcb...",
         "...bcdeeddccb...",
         "...bceeddcccb...",
         "...abeddcccba...",
         "...abdccccba....",
         "....abcccba.....",
         ".....abbba......",
         "......aaa.......",
         "................")
SHEARS = ("................",
          "..........eff...",
          "........cdeef...",
          ".......bcdee....",
          "......bcddc.....",
          "......bcdc..de..",
          "......bcc.bcde..",
          ".......GGbccd...",
          "....RRRgGGbb....",
          "..RRR..Rgb......",
          ".RR....RR.......",
          ".......RR.......",
          "......RR........",
          "......RR........",
          ".....RR.........",
          "................")
SLUDGE = ("................",
          "................",
          "................",
          ".......f........",
          "......dd........",
          ".....cdec...f...",
          "....bcdddb......",
          "...bccdecccb....",
          "..abcccccdcbb...",
          "..abdcccbcccba..",
          ".abcddcccccbcba.",
          ".abccccbbcddcba.",
          ".aabccccccdcbaa.",
          "..aabbbccbbbaa..",
          "....aaaaaaaa....",
          "................")
EAR = ("................",
       "...........ff...",
       "..........eff...",
       ".........dfe.f..",
       "........cedeff..",
       ".......cdfcfe...",
       ".......bedee....",
       "......cdfcd.....",
       ".....bcedec.....",
       ".....bdcdc......",
       "......acb.......",
       ".....ab.........",
       "....ab..........",
       "...ab...........",
       "..ab............",
       "................")
BREAD = ("................",
         "................",
         "................",
         "..........aaa...",
         "........aadeba..",
         "......aadeffda..",
         ".....adefjjfea..",
         "....adefjfeeda..",
         "...adefjfedca...",
         "..adefjfedcb....",
         "..aefjfedcba....",
         "..adfeedcba.....",
         "..abddccba......",
         "...abbbba.......",
         "....aaaa........",
         "................")

VIAL = ("................",
        "......RRRR......",
        "......RrrR......",
        ".......ee.......",
        "......dccd......",
        "......d..e......",
        ".....d....e.....",
        "....d......e....",
        "...d........e...",
        "...c........e...",
        "...c........d...",
        "...c........d...",
        "...b........c...",
        "....b......c....",
        ".....bbbbbb.....",
        "................")
LIQUID = ("................",
          "................",
          "................",
          "................",
          "................",
          "................",
          "................",
          "................",
          "....ccdddcbc....",
          "....bdeddccb....",
          "....bdddcccb....",
          "....bcdcccbb....",
          "....abccbbba....",
          ".....aabbaa.....",
          "................",
          "................")

RED = {"R": "#a3222a"}
PALETTES = {
    "root": ("#4a2d15", "#8a5e34", "#c19560", "#eed9ab"),
    "dew": ("#0b4a4a", "#1c8a7c", "#59c8ac", "#d2fff0"),
    "spore": ("#25143c", "#4d2f78", "#8a5fd6", "#e2d2ff"),
    "ginger": ("#5b3719", "#9a6c3a", "#cfa466", "#f3dba9", "#8fb03a"),
    "blood": ("#2c0507", "#6a0d14", "#a82028", "#e2553f", "#ff9a2c"),
    "storm": ("#1c0f36", "#43208a", "#7440cf", "#ab7bff", "#ffd95e"),
    "ice": ("#1e4a78", "#4d93c8", "#a5daf5", "#ffffff"),
    "jade": ("#0a3f2e", "#125d43", "#1c7d59", "#339c70", "#6fcb9b", "#c8f3d6"),
    "sludge": ("#1a1f0c", "#2f3a12", "#4d5d1a", "#74892a", "#a5b83e", "#dce98a"),
    "glass": ("#3b4a55", "#5d7280", "#86a0ad", "#b3ccd6", "#e9f7fb"),
    "light": ("#8a8a8a", "#b0b0b0", "#cfcfcf", "#e8e8e8", "#ffffff"),
    "heart": ("#5a2503", "#a4520a", "#e08a1c", "#ffd566"),
    "aconite": ("#0d0a24", "#33246f", "#6a4db5", "#b9a4ef"),
    "moon": ("#2a3358", "#5a639c", "#a9aee6", "#ffffff"),
    "dawn": ("#6e2408", "#c2561a", "#f59a2e", "#ffe89a"),
    "lily": ("#1f4a5c", "#6f86c8", "#bcc9f5", "#ffffff"),
    "lingzhi": ("#3a070c", "#86141c", "#cf3f36", "#ffd59a"),
    "honey": ("#7a3c06", "#c97814", "#f5b32c", "#ffe07a", "#fff7cf"),
    "bread": ("#3b2a12", "#6f5422", "#9c7c35", "#b9a551", "#cfc873", "#e6e6a2"),
}


def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def draw(rows, palette, extra=()):
    colors = {**{chr(ord("a") + i): c for i, c in enumerate(PALETTES[palette])}, **dict(extra)}
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        assert len(row) == 16, (palette, y, row)
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), rgb(colors[letter]))
    return image


def field():
    """A row of the crop, as the four crossed planes show it: stalks of jade under heavy ears."""
    chance = random.Random(3)
    image = Image.new("RGBA", (16, 16))
    jade = PALETTES["jade"]
    for x0, top, lean in ((1, 3, 0), (4, 1, 1), (7, 2, -1), (10, 0, 0), (13, 2, 1)):
        for y in range(top, 16):
            x = x0 + (lean if y < 7 else 0)
            image.putpixel((x, y), rgb(jade[1 + (y < 12) + (y % 3 == 0)]))
            if y < top + 7:                                         # the ear: grains on each side, and beards
                for side in (-1, 1):
                    if (y + (side > 0)) % 2 == 0 and 0 <= x + side < 16:
                        image.putpixel((x + side, y), rgb(jade[4 if side < 0 else 3]))
                if (y - top) % 2 == 0:
                    image.putpixel((x, y), rgb(jade[5]))
            elif y in (9, 12) and chance.random() < 0.8:            # leaves
                side = chance.choice((-1, 1))
                for k in (1, 2):
                    if 0 <= x + side * k < 16:
                        image.putpixel((x + side * k, y - k), rgb(jade[2]))
    return image


def mote():
    image = Image.new("RGBA", (8, 8))
    for x in range(8):
        for y in range(8):
            far = math.hypot(x - 3.5, y - 3.5) / 4
            light = max(0.0, 1 - far) ** 1.4
            image.putpixel((x, y), (255, int(190 + 60 * light), int(70 + 150 * light), int(255 * min(1, 1.5 * light))))
    return image


def main():
    pictures = {
        "ginseng_seeds": (SEEDS, "root"), "spirit_dew_grass_seeds": (SEEDS, "dew"), "ice_soul_flower_seeds": (SEEDS, "ice"),
        "heartbreak_grass_seeds": (SEEDS, "heart"), "black_aconite_seeds": (SEEDS, "aconite"), "moon_datura_seeds": (SEEDS, "moon"),
        "dawn_ginseng_seeds": (SEEDS, "dawn"), "moon_dew_lily_seeds": (SEEDS, "lily"), "blood_lingzhi_seeds": (SPORES, "lingzhi"),
        "spirit_honey": (HONEY, "honey", {"g": "#c9e6da", "G": "#f2fffa", "k": "#6b3f1d", "K": "#a06a35", "j": "#1f9c6f", "J": "#98f2cb"}),
        "venom_vial": (VIAL, "glass", {"R": "#6b3f1d", "r": "#9a6233"}), "venom_liquid": (LIQUID, "light"),
        "millennial_ginger_seeds": (BUDS, "ginger"), "primordial_blood_ginger_seeds": (BUDS, "blood"),
        "shadow_mushroom_seeds": (SPORES, "spore"), "thunder_essence_fruit_seeds": (STONE, "storm"),
        "jade_shears": (SHEARS, "jade", {**RED, "G": "#ffd95e", "g": "#b9761c"}), "toxic_sludge": (SLUDGE, "sludge"),
        "jade_wheat": (EAR, "jade"), "jade_bread": (BREAD, "bread", {"j": "#5cbd8c"}),
    }
    for name, art in pictures.items():
        draw(*art).save(TEXTURES / f"item/{name}.png")
    (TEXTURES / "block/herb").mkdir(exist_ok=True)
    field().save(TEXTURES / "block/herb/jade_wheat.png")
    mote().save(TEXTURES / "particle/herb_mote.png")


if __name__ == "__main__":
    main()
