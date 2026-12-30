"""
The herb stall: a counter under an awning, once for each season. The herbs on it are those of the game, smaller, so they
always look like what is sold.

    python tools/stall_models.py            (plain Python)
"""
import json
import pathlib

from remedy_models import MODELS, box, write

BLOCKSTATES = MODELS.parent / "blockstates"
LOOT = MODELS.parents[2] / "data/ctdmod"
WOOD, DARK, STRAW = "minecraft:block/spruce_planks", "minecraft:block/stripped_dark_oak_log", "minecraft:block/barrel_top_open"
# The two cloths of the awning, and the herbs from left to right
SEASONS = {
    "spring": ("pink", "lime", ("shadow_mushroom_mature", "ginseng_young", "shadow_mushroom_young")),
    "summer": ("red", "yellow", ("millennial_ginger_mature", "ginseng_young", "millennial_ginger_young")),
    "autumn": ("orange", "brown", ("moon_datura_mature", "ginseng_young", "moon_datura_young")),
    "winter": ("light_blue", "white", ("spirit_dew_grass_mature", "ginseng_young", "spirit_dew_grass_young")),
}
TOP = 12


def counter(cloth, other):
    """Its front is to the north."""
    parts = [box([1, 0, 2], [15, 10, 14], "#wood", ("up",)), box([0, 10, 0], [16, TOP, 16], "#dark")]
    # A cloth over the front of the counter, and three trays of earth
    parts += [box([2 + 3 * i, 3, 1.5], [5 + 3 * i, 10, 2], "#cloth" if i % 2 == 0 else "#other", ("south", "up")) for i in range(4)]
    for x in (0.5, 5.75, 11):
        parts += [box([x, TOP, 3], [x + 4.5, TOP + 1.5, 11], "#wood", ("down", "up")), box([x + 0.5, TOP + 1, 3.5], [x + 4, TOP + 1.25, 10.5], "#earth", ("down", "north", "south", "east", "west"))]
    parts += [box([x, TOP, 14], [x + 1.5, 29, 15.5], "#dark", ("down",)) for x in (0, 14.5)]
    parts += [box([x, TOP, 0.5], [x + 1.5, 23.75, 2], "#dark", ("down",)) for x in (0, 14.5)]
    # The awning leans to the front, in stripes that end in points
    lean = {"origin": [8, 27, 8], "axis": "x", "angle": -22.5}
    for i in range(6):
        x, stuff = -1 + 3 * i, "#cloth" if i % 2 == 0 else "#other"
        parts.append(box([x, 26.5, -2], [x + 3, 27.25, 17.5], stuff, uv=False, turn=lean))
        parts.append(box([x + 0.5, 24.5, -2], [x + 2.5, 26.5, -1.5], stuff, ("up",), turn=lean))
    for part in parts:
        fit(part)
    return parts


def fit(part):
    """Boxes out of the block itself need to say where their picture is."""
    a, b = part["from"], part["to"]
    if min(a) >= 0 and max(b) <= 16:
        return
    for side, face in part["faces"].items():
        wide, high = {"n": (0, 1), "s": (0, 1), "e": (2, 1), "w": (2, 1), "u": (0, 2), "d": (0, 2)}[side[0]]
        face["uv"] = [0, 0, min(16, b[wide] - a[wide]), min(16, b[high] - a[high])]


def herb(name, x, size):
    """The plant already in its place: a model in several parts does not turn well with parts moved by the game."""
    source = json.loads((MODELS / f"block/herb/{name}.json").read_text())
    lines = []
    for line in (MODELS / f"block/herb/{name}.obj").read_text().splitlines():
        if line.startswith("v "):
            at = [float(n) * size for n in line.split()[1:4]]
            line = "v " + " ".join(f"{n + o / 16:.5f}" for n, o in zip(at, (x, TOP + 1.25, 7)))
        elif line.startswith("mtllib"):
            line = f"mtllib ctdmod:models/block/herb/{name}.mtl"
        lines.append(line)
    path = f"block/herb_stall/{name}_{round(x)}.obj"
    (MODELS / path).write_text("\n".join(lines) + "\n")
    source.pop("transform")
    source.pop("parent")
    return {**source, "model": f"ctdmod:models/{path}"}


for season, (cloth, other, herbs) in SEASONS.items():
    write(f"block/herb_stall/counter_{season}.json", {"wood": WOOD, "dark": DARK, "earth": "minecraft:block/rooted_dirt",
          "cloth": f"minecraft:block/{cloth}_wool", "other": f"minecraft:block/{other}_wool"}, counter(cloth, other), parent="minecraft:block/block")
    children = {"counter": {"parent": f"ctdmod:block/herb_stall/counter_{season}"}}
    children |= {f"herb_{i}": herb(name, x, size) for i, (name, x, size) in enumerate(zip(herbs, (2.75, 8, 13.25), (0.45, 0.5, 0.45)))}
    (MODELS / f"block/herb_stall/{season}.json").write_text(json.dumps({"parent": "minecraft:block/block", "loader": "neoforge:composite",
        "textures": {"particle": WOOD}, "children": children}, indent=2) + "\n")

turns = {"north": 0, "east": 90, "south": 180, "west": 270}
(BLOCKSTATES / "herb_stall.json").write_text(json.dumps({"variants": {
    f"facing={side},season={season}": {"model": f"ctdmod:block/herb_stall/{season}", **({"y": turn} if turn else {})}
    for side, turn in turns.items() for season in SEASONS}}, indent=2) + "\n")
(MODELS / "item/herb_stall.json").write_text(json.dumps({"parent": "ctdmod:block/herb_stall/spring", "display": {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -2.5, 0], "scale": [0.42] * 3},
    "ground": {"translation": [0, 2, 0], "scale": [0.2] * 3}, "fixed": {"translation": [0, -3, 0], "scale": [0.4] * 3},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3] * 3},
    "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3] * 3}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.3] * 3}}}, indent=2) + "\n")
