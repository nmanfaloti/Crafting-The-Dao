"""
The blocks of the living garden: the pictures of the spirit soil, by the Qi it holds, and
what is laid over the bee and the hive of the game to make the spirit ones.

    python tools/garden_models.py           (plain Python: Pillow)
"""
import pathlib
import random

from PIL import Image

from remedy_models import box, write

TEXTURES = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/textures/block"
EARTH = ("#22160f", "#2f2017", "#3d2a1d", "#4c3524", "#5c412c")
JADE = ("#1c6b50", "#2fa67a", "#6fe0b1", "#d6fff0")
GOLD = ("#8a4a08", "#c98a1c", "#f3bd3c", "#ffe48a")

# Where Qi runs in the earth: 1 comes first, 3 only when it is full
VEINS = ("...1......3.....",
         "...11.....33....",
         "2...1......3..2.",
         "22..11......3322",
         ".2...1...2......",
         ".....11..22.....",
         "3......1..2.....",
         "33.....11..2..11",
         ".3......1111111.",
         "..33...11..2....",
         "...3..11...22...",
         "2.....1.....2..3",
         "22...11......333",
         ".2...1......3...",
         "....11...2......",
         "...11...22......")


def rgb(color, shine=255):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5)) + (shine,)


def earth(seed):
    chance = random.Random(seed)
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            image.putpixel((x, y), rgb(EARTH[min(4, max(0, round(chance.gauss(2, 0.95))))]))
    return image


def soil(qi):
    top, side = earth(4), earth(9)
    chance = random.Random(2)
    for y, row in enumerate(VEINS):
        for x, c in enumerate(row):
            if c != "." and int(c) <= qi:
                tone = min(3, qi - int(c) + chance.randrange(2))
                top.putpixel((x, y), rgb(JADE[tone]))
                if y < 3 + 2 * qi and (x + y) % 2 == 0:             # it only shows near the top on the sides
                    side.putpixel((x, y), rgb(JADE[max(0, tone - 1)]))
    top.save(TEXTURES / f"spirit_soil_{qi}.png")
    side.save(TEXTURES / f"spirit_soil_side_{qi}.png")


BEE = ("..........##############............",
       "..........##############............",
       "....................................",
       "...##.....##############............",
       "..#.................................",
       "..........##############............",
       "......##............................",
       "........#...........................",
       "....................................",
       "....................................",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "##.#.#...............#.#............",
       "....................................",
       ".........www........................",
       "........w...w.......................",
       "........w.ww.w......................",
       ".........w....w.....................",
       "..........ww..w.....................",
       "............ww......................",
       "..................www...............",
       ".................w...w..............",
       "................w.ww.w..............",
       "...............w....w...............",
       "...............w..ww................",
       "................ww..................",
       "....................................",
       "....................................")


def bee():
    """Laid over the bee of the game, whose picture has the same layout: # its dark stripes, w its wings."""
    chance = random.Random(3)
    image = Image.new("RGBA", (64, 64))
    for y, row in enumerate(BEE):
        for x, c in enumerate(row):
            if c == "#":
                image.putpixel((x, y), rgb(JADE[chance.choice((0, 1, 1, 2))]))
            elif c == "w":
                image.putpixel((x, y), rgb(JADE[2 + (x + y) % 2], 150))
    folder = TEXTURES.parent / "entity"
    folder.mkdir(exist_ok=True)
    image.save(folder / "spirit_bee_jade.png")


# Laid over the hive of the game: j jade that shines, g gold
MARKS = ("ggg..........ggg",
         "gj............jg",
         "g..............g",
         "................",
         ".......jj.......",
         "......j..j......",
         ".....j.jj.j.....",
         "....j.j..j.j....",
         "....j.j..j.j....",
         ".....j.jj.j.....",
         "......j..j......",
         ".......jj.......",
         "................",
         "g..............g",
         "gj............jg",
         "ggg..........ggg")


def marks(name, rune):
    chance = random.Random(8)
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(MARKS):
        for x, c in enumerate(row):
            if c == "g":
                image.putpixel((x, y), rgb(GOLD[chance.choice((1, 2, 2, 3))]))
            elif c == "j" and (rune or y in (1, 14)):
                image.putpixel((x, y), rgb(JADE[chance.choice((1, 2, 2, 3))]))
    image.save(TEXTURES / f"{name}.png")


def hive(name, face):
    """That of the game, with gilt corners and a jade rune on its sides and its top."""
    wood = box([0, 0, 0], [16, 16, 16], "#side")
    wood["faces"]["north"]["texture"] = face
    wood["faces"]["up"]["texture"] = wood["faces"]["down"]["texture"] = "#end"
    for side, face in wood["faces"].items():
        face["cullface"] = side
    over = box([-0.02, -0.02, -0.02], [16.02, 16.02, 16.02], "#rune", ("down",))
    over["faces"]["north"]["texture"] = "#corners"                  # the bees' door stays as it is
    for face in over["faces"].values():
        face["uv"] = [0, 0, 16, 16]
    write(f"block/{name}.json", {"side": "minecraft:block/beehive_side", "front": "minecraft:block/beehive_front",
                                 "honey": "minecraft:block/beehive_front_honey", "end": "minecraft:block/beehive_end",
                                 "rune": "ctdmod:block/spirit_hive_rune", "corners": "ctdmod:block/spirit_hive_corners"},
          [wood, over], parent="minecraft:block/block", render_type="minecraft:cutout")


if __name__ == "__main__":
    for qi in range(4):
        soil(qi)
    bee()
    marks("spirit_hive_rune", True)
    marks("spirit_hive_corners", False)
    hive("spirit_hive", "#front")
    hive("spirit_hive_honey", "#honey")
