"""
Pictures and models of the spirit trees: the peach tree of immortality, the tea bush and the jade bamboo. The bamboo keeps the
models of the game, and the peach tree its cherry wood; all the pictures here are drawn below.

    python tools/orchard_art.py           (plain Python: Pillow)
"""
import json
import math
import pathlib
import random

from PIL import Image

from remedy_models import box, write

ASSETS = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod"
TEXTURES = ASSETS / "textures"

PINK = ("#b8487e", "#e071a4", "#f79cc4", "#ffc9de", "#fff0f5")
LEAF = ("#2f6b46", "#478a55", "#66ab62", "#98cf78")
JADE = ("#0f5a47", "#1a7d5f", "#2fa67a", "#5fd3a0", "#a8f3cd", "#e6fff2")
TEA = ("#123a25", "#1d5533", "#2f7440", "#4c9149")
BUD = ("#8dc04e", "#bfe06a", "#ecf7a8")
PEACH = ("#c8405e", "#e8697a", "#f79a86", "#ffc49a", "#ffe3bd")
GOLD = ("#e8952a", "#f3ab2e", "#fcc441", "#ffdf75", "#fff6c4")
WOOD = ("#2a1a22", "#43303a", "#5e4650")


def rgb(color, shine=255):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5)) + (shine,)


def blank():
    return Image.new("RGBA", (16, 16))


def put(image, x, y, color, wraps=True):
    if wraps:
        x, y = x % 16, y % 16
    if 0 <= x < 16 and 0 <= y < 16:
        image.putpixel((x, y), rgb(color))


def save(image, path):
    (TEXTURES / path).parent.mkdir(parents=True, exist_ok=True)
    image.save(TEXTURES / f"{path}.png")


# THE PEACH TREE

BLOSSOM = ((0, -1, 3), (-1, 0, 3), (1, 0, 2), (0, 1, 2), (0, 0, 4), (-1, -1, 2), (1, 1, 1))


def leaves():
    """Clusters of flowers over long narrow leaves, which the cherry tree does not have."""
    chance = random.Random(12)
    image = blank()
    for _ in range(85):                                             # leaves hang, two or three pixels long
        x, y, tone = chance.randrange(16), chance.randrange(16), chance.randrange(3)
        lean = chance.choice((-1, 0, 1))
        for k in range(chance.choice((2, 3, 4))):
            put(image, x + (lean if k > 1 else 0), y + k, LEAF[min(3, tone + (k == 0))])
    for x, y in ((3, 3), (10, 1), (14, 6), (7, 7), (2, 10), (12, 12), (6, 14), (9, 10), (0, 15), (6, 1), (1, 6), (11, 4), (15, 10), (5, 11), (10, 15), (8, 4), (13, 9), (3, 7), (0, 1), (13, 14), (8, 12)):
        for dx, dy, tone in BLOSSOM:
            if chance.random() < 0.9:
                put(image, x + dx, y + dy, PINK[tone])
    for x, y in ((3, 3), (14, 6), (12, 12)):
        put(image, x, y, "#ffd76b")
    return image


def sapling():
    rows = ("................", "......pq........", "....pqrsp.q.....", "...qrsprqrsq....", "...psrgqpsrp....", "..grqpg.grqpg...",
            "...ggqw..wgg....", ".p...www.w..pq..", "pqrg..ww.w.grsp.", ".qpgw..www.wqp..", "..g..w.wwww.g...", "......wwww......",
            ".......ww.......", ".......wv.......", ".......wv.......", "......wwvv......")
    tones = {"p": PINK[1], "q": PINK[2], "r": PINK[3], "s": PINK[4], "g": LEAF[2], "w": WOOD[1], "v": WOOD[0]}
    return letters(rows, tones)


def letters(rows, tones):
    image = blank()
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, c in enumerate(row):
            if c != ".":
                put(image, x, y, tones[c])
    return image


def skin(tones, seed):
    """A peel that blushes on one side; the last columns are the leaves and the stem."""
    chance = random.Random(seed)
    image = blank()
    for x in range(16):
        for y in range(16):
            blush = 3.4 - 3.0 * math.exp(-((x - 5) ** 2 + (y - 5) ** 2) / 34) + chance.uniform(-0.45, 0.45)
            put(image, x, y, tones[max(0, min(4, round(blush)))])
    for y in range(8):
        for x in range(12, 16):
            put(image, x, y, LEAF[1 + (x + y) % 3])
    for y in range(8, 16):
        for x in range(14, 16):
            put(image, x, y, WOOD[1 + y % 2])
    return image


def part(a, b, texture, corner=None, glows=False, turn=None, wide=None):
    """A box that takes its picture from a corner of the texture."""
    size = [b[i] - a[i] for i in range(3)]
    element = box(a, b, texture, turn=turn)
    for side, face in element["faces"].items():
        w, h = {"n": (0, 1), "s": (0, 1), "e": (2, 1), "w": (2, 1), "u": (0, 2), "d": (0, 2)}[side[0]]
        u, v = corner or (0, 0)
        face["uv"] = [u, v, min(16, u + size[w]), min(16, v + size[h])]
        if glows:
            face["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return element


def peach(glows):
    """Round, in slices, with a cleft in front, a pointed foot, a stem and two leaves."""
    out = []
    slices = ((5, 6, 1.5), (6, 8, 3), (8, 12, 3.6), (12, 13, 2.6))
    for low, high, half in slices:
        out.append(part([8 - half, low, 8 - half], [8 + half, high, 8 + half], "#peel", (8 - half - 3, max(0, 13 - high)), glows))
        if half > 1:                                                # rounder: thinner boxes that stand out on each side
            thin = half - 1
            out.append(part([8 - half - 0.6, low, 8 - thin], [8 + half + 0.6, high, 8 + thin], "#peel", (2, max(0, 13 - high)), glows))
            out.append(part([8 - thin, low, 8 - half - 0.6], [8 + thin, high, 8 + half + 0.6], "#peel", (3, max(0, 13 - high)), glows))
    out.append(part([7.5, 13, 7.5], [8.5, 16, 8.5], "#peel", (14, 10)))
    for angle, x in ((22.5, 8.5), (-22.5, 3.5)):
        out.append(part([x, 13.4, 7], [x + 4, 13.9, 9], "#peel", (12, 0), turn={"origin": [8, 13.5, 8], "axis": "z", "angle": -angle}))
    return out


def fruit():
    flower = [part([7.5, 14, 7.5], [8.5, 16, 8.5], "#peel", (14, 10))]
    for x, z, y in ((5, 7, 13), (9, 7, 13), (7, 5, 13), (7, 9, 13)):
        flower.append(part([x, y, z], [x + 2, y + 1, z + 2], "#petal", (1, 1)))
    flower += [part([7, 12.6, 7], [9, 14, 9], "#petal", (6, 6))]
    petals = blank()
    for x in range(16):
        for y in range(16):
            put(petals, x, y, "#ffd76b" if 6 <= x < 8 and 6 <= y < 8 else PINK[2 + (x * 3 + y) % 3])
    save(petals, "block/orchard/peach_petal")
    save(skin(PEACH, 3), "block/orchard/peach")
    save(skin(GOLD, 5), "block/orchard/peach_immortal")
    save(skin(("#4f8a3c", "#6aa548", "#86bd58", "#a5d06c", "#c7e08c"), 4), "block/orchard/peach_green")
    write("block/orchard/peach_0.json", {"petal": "ctdmod:block/orchard/peach_petal", "peel": "ctdmod:block/orchard/peach_green"}, flower)
    green = peach(False)
    for element in green:                                           # smaller, still hanging from the leaves
        for corner in ("from", "to"):
            element[corner] = [8 + (element[corner][0] - 8) * 0.6, 16 + (element[corner][1] - 16) * 0.6, 8 + (element[corner][2] - 8) * 0.6]
        if "rotation" in element:
            element["rotation"]["origin"] = [8, 16 - 2.5 * 0.6, 8]
    write("block/orchard/peach_1.json", {"peel": "ctdmod:block/orchard/peach_green"}, green)
    write("block/orchard/peach_2.json", {"peel": "ctdmod:block/orchard/peach"}, peach(False))
    write("block/orchard/peach_3.json", {"peel": "ctdmod:block/orchard/peach_immortal"}, peach(True))


# THE TEA BUSH

def foliage(seed, buds, ragged):
    """Small round leaves packed together; the edges of the picture are open so that the hedge is not a cube."""
    chance = random.Random(seed)
    image = blank()
    for _ in range(95):
        x, y = chance.randrange(16), chance.randrange(16)
        tone = chance.choice((0, 1, 1, 2, 2, 3))
        for dx, dy, up in ((0, 0, 1), (1, 0, 0), (0, 1, 0), (1, 1, -1)):
            put(image, x + dx, y + dy, TEA[max(0, min(3, tone + up))])
    if ragged:
        for x in range(16):
            for y in range(16):
                edge = min(x, 15 - x, y)
                if edge == 0 and chance.random() < 0.55 or edge == 1 and chance.random() < 0.2 or chance.random() < 0.03:
                    image.putpixel((x, y), (0, 0, 0, 0))
    if buds:                                                        # two leaves and a bud
        for x, y in ((3, 2), (8, 1), (13, 3), (5, 6), (11, 7), (2, 10), (8, 11), (14, 12)):
            for dx, dy, tone in ((0, 0, 2), (0, 1, 1), (-1, 1, 0), (1, 1, 0), (0, 2, 0)):
                put(image, x + dx, y + dy, BUD[tone])
    return image


def stems():
    image = blank()
    for x0, x1 in ((7, 3), (8, 12), (7, 8), (8, 6), (7, 10)):
        for y in range(16):
            put(image, round(x0 + (x1 - x0) * (15 - y) / 15), y, WOOD[1 + (y % 3 == 0)])
    return image


def bush(name, low, wide, high, leaf, tips):
    """A hedge in round steps, on its stems, with sprigs that stand out at the top."""
    a, b = 8 - wide / 2, 8 + wide / 2
    out = [part([a + 1, 0, 8], [b - 1, low + 1, 8.01], "#stem", (a + 1, 15 - low), turn={"origin": [8, 8, 8], "axis": "y", "angle": 45}),
           part([8, 0, a + 1], [8.01, low + 1, b - 1], "#stem", (a + 1, 15 - low), turn={"origin": [8, 8, 8], "axis": "y", "angle": 45})]
    out.append(part([a + 1, low, a + 1], [b - 1, high - 1, b - 1], "#inner", (1, 1)))
    out.append(part([a, low + 1, a + 2], [b, high - 2, b - 2], "#leaf", (0, 2)))
    out.append(part([a + 2, low + 1, a], [b - 2, high - 2, b], "#leaf", (1, 3)))
    out.append(part([a + 2, high - 1, a + 2], [b - 2, high, b - 2], "#leaf", (2, 2)))
    for angle in (45, -45):
        plane = box([a, high - 1, 8], [b, high + 3, 8.01], "#sprig", ("east", "west", "up", "down"),
                    turn={"origin": [8, 8, 8], "axis": "y", "angle": angle})
        for face in plane["faces"].values():
            face["uv"] = [a, 12, b, 16]
        out.append(plane)
    write(name, {"leaf": leaf, "inner": "ctdmod:block/orchard/tea_leaves", "stem": "ctdmod:block/orchard/tea_stem", "sprig": tips},
          out, render_type="minecraft:cutout", ambientocclusion=True)


def sprigs(buds):
    chance = random.Random(6)
    image = blank()
    for x in (1, 4, 7, 10, 13):
        high = chance.choice((2, 3))
        for y in range(16 - high, 16):
            put(image, x, y, TEA[2])
        tone = BUD if buds else TEA[1:]
        put(image, x, 15 - high, tone[2])
        put(image, x - 1, 16 - high, tone[1])
        put(image, x + 1, 16 - high, tone[1])
    return image


def tea():
    save(foliage(3, False, False), "block/orchard/tea_leaves")
    save(foliage(3, False, True), "block/orchard/tea_side")
    save(foliage(3, True, True), "block/orchard/tea_side_buds")
    save(stems(), "block/orchard/tea_stem")
    save(sprigs(False), "block/orchard/tea_sprig")
    save(sprigs(True), "block/orchard/tea_sprig_buds")
    side, buds = "ctdmod:block/orchard/tea_side", "ctdmod:block/orchard/tea_side_buds"
    bush("block/orchard/tea_0.json", 1, 6, 5, side, "ctdmod:block/orchard/tea_sprig")
    bush("block/orchard/tea_1.json", 2, 10, 9, side, "ctdmod:block/orchard/tea_sprig")
    bush("block/orchard/tea_2.json", 3, 14, 13, side, "ctdmod:block/orchard/tea_sprig")
    bush("block/orchard/tea_3.json", 3, 14, 13, buds, "ctdmod:block/orchard/tea_sprig_buds")


# THE JADE BAMBOO

def stalk():
    """Laid out as that of the game: every three columns a stalk with its own knots, then the two ends."""
    image = blank()
    knots = {0: (5,), 1: (11,), 2: (3,), 3: (13,), 4: (8,)}
    for x in range(16):
        for y in range(16):
            tone = 1 + (x % 3 == 0) + (x % 3 != 2)
            put(image, x, y, JADE[tone])
    for column, rows in knots.items():
        for y in rows:
            for x in range(column * 3, min(16, column * 3 + 3)):
                put(image, x, y, JADE[4])
                put(image, x, y + 1, JADE[0])
    for y0 in (0, 4):                                               # the cut ends
        for x in range(13, 16):
            for y in range(y0, y0 + 3):
                put(image, x, y, JADE[5] if (x, y) == (14, y0 + 1) else JADE[3])
    return image


def fronds(count, seed):
    chance = random.Random(seed)
    image = blank()
    for _ in range(count):
        x, y, way = chance.randrange(2, 14), chance.randrange(1, 11), chance.choice((-1, 1))
        tone = chance.randrange(1, 4)
        for k in range(chance.choice((4, 5, 6))):                   # long drooping blades
            put(image, x + way * k, y + k * k // 6, JADE[min(5, tone + (k == 0) + (k > 3))], False)
            if 0 < k < 4:
                put(image, x + way * k, y + k * k // 6 + 1, JADE[max(0, tone - 1)], False)
    return image


def bamboo():
    save(stalk(), "block/orchard/jade_bamboo")
    save(fronds(11, 4), "block/orchard/jade_bamboo_small")
    save(fronds(26, 9), "block/orchard/jade_bamboo_large")
    parts = []
    for age in range(2):
        apply = []
        for n in range(1, 5):
            name = f"orchard/jade_bamboo{n}_{age}"
            model(f"block/{name}", {"parent": f"minecraft:block/bamboo{n}_age{age}",
                                    "textures": {"all": "ctdmod:block/orchard/jade_bamboo", "particle": "ctdmod:block/orchard/jade_bamboo"}})
            apply.append({"model": f"ctdmod:block/{name}"})
        parts.append({"when": {"age": str(age)}, "apply": apply})
    for size in ("small", "large"):
        name, picture = f"orchard/jade_bamboo_{size}", f"ctdmod:block/orchard/jade_bamboo_{size}"
        model(f"block/{name}", {"parent": f"minecraft:block/bamboo_{size}_leaves", "render_type": "minecraft:cutout", "textures": {"texture": picture, "particle": picture}})
        parts.append({"when": {"leaves": size}, "apply": {"model": f"ctdmod:block/{name}"}})
    state("jade_bamboo", {"multipart": parts})


def model(path, content):
    target = ASSETS / f"models/{path}.json"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(content, indent=2) + "\n")


def state(name, content):
    (ASSETS / f"blockstates/{name}.json").write_text(json.dumps(content, indent=2) + "\n")


# IN THE HAND

FRUIT = ("................", ".......w..gg....", ".......wggGg....", "...gg..wGGg.....", "...gGGcwbg......", "....gcbbaabb....",
         "...ccbbaaaabb...", "..dccbbaaaabbb..", "..dccbbaaabbbb..", "..edccbaabbbbc..", "..edccbbabbbcc..", "...edccbbbbcc...",
         "...eedccbbccd...", ".....eddccdd....", ".......eed......", "................")
PIT = ("................", "................", "................", ".......bb.......", ".....bbccb......", "....bccdcbb.....",
       "...bcdacdcab....", "...bcaccdcab....", "...bccdaccdab...", "...bacccadcab...", "....bcdaccaab...", "....bbcccdab....",
       ".....abbcab.....", "......aaaa......", "................", "................")
SPRIG = ("................", "........C.......", ".......CDC......", ".......BDC......", "....b..BCB......", "...bcb.aB...bb..",
         "...bccb.a..bccb.", "....bccba.bccb..", ".....bbcabbcb...", "..bb...babbb....", ".bccbb..ab......", ".bcccbbba.......",
         "..bbbccba.......", ".....bbaa.......", "........a.......", "................")
SEEDS = ("................", "................", "................", ".....aaa........", "....acbba.......", "....abbba.aaa...",
         "....abbbaacbba..", ".....aaa.abbba..", "..........bbba..", "...aaa...aaaa...", "..acbba.........", "..abbba..aaa....",
         "..abbba.acbba...", "...aaa..abbba...", ".........aaa....", "................")
CANE = ("................", "...........cd...", "..........bcd.l.", "..........bc.lm.", ".........abclm..", ".........bcd....",
        "........bcd.....", ".......ddd......", ".......bcd......", "...l..bcd.......", "...ml.bc........", "....mbcd........",
        "....ddd.........", "....bc..........", "...bcd..........", "................")


def icons():
    def fruit_tones(tones):
        return {**dict(zip("abcde", tones)), "g": LEAF[2], "G": LEAF[3], "w": WOOD[2]}
    pictures = {
        "spirit_peach": (FRUIT, fruit_tones(PEACH)), "immortal_peach": (FRUIT, fruit_tones(GOLD)),
        "peach_pit": (PIT, dict(zip("abcd", ("#5a2a1c", "#7e4128", "#a9623a", "#d08e58")))),
        "spirit_tea_leaves": (SPRIG, {**dict(zip("abc", TEA[1:])), **dict(zip("BCD", BUD))}),
        "spirit_tea_seeds": (SEEDS, dict(zip("abc", ("#3f2616", "#6d4526", "#b07f4a")))),
        "jade_bamboo": (CANE, {**dict(zip("abcd", JADE[1:])), "l": JADE[3], "m": JADE[2]}),
    }
    for name, (rows, tones) in pictures.items():
        save(letters(rows, tones), f"item/{name}")
        model(f"item/{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": f"ctdmod:item/{name}"}})

    effect = Image.new("RGBA", (18, 18))                            # that of longevity
    effect.paste(letters(FRUIT, fruit_tones(GOLD)), (1, 1))
    effect.save(TEXTURES / "mob_effect/longevity.png")


if __name__ == "__main__":
    save(leaves(), "block/orchard/peach_leaves")
    save(sapling(), "block/orchard/peach_sapling")
    model("block/immortal_peach_leaves", {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped", "textures": {"all": "ctdmod:block/orchard/peach_leaves"}})
    model("block/orchard/peach_sapling", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "ctdmod:block/orchard/peach_sapling"}})
    model("item/immortal_peach_leaves", {"parent": "ctdmod:block/immortal_peach_leaves"})
    state("immortal_peach_leaves", {"variants": {"": {"model": "ctdmod:block/immortal_peach_leaves"}}})
    state("immortal_peach_sapling", {"variants": {"": {"model": "ctdmod:block/orchard/peach_sapling"}}})
    fruit()
    state("immortal_peach_fruit", {"variants": {f"age={n}": [{"model": f"ctdmod:block/orchard/peach_{n}", "y": turn} for turn in (0, 90, 180, 270)] for n in range(4)}})
    tea()
    state("spirit_tea_bush", {"variants": {f"age={n}": [{"model": f"ctdmod:block/orchard/tea_{n}", "y": turn} for turn in (0, 90, 180, 270)] for n in range(4)}})
    bamboo()
    icons()
