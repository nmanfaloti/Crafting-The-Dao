"""
Block models of the remedies: the drying rack, and the round mortar with its pestle and powder, in Minecraft's own textures.

    python tools/remedy_models.py           (plain Python)
"""
import json
import math
import pathlib

MODELS = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/models"
SIDES = ("north", "south", "east", "west", "up", "down")
SPRUCE, STONE, PALE = "minecraft:block/spruce_planks", "minecraft:block/polished_andesite", "minecraft:block/polished_diorite"


def box(a, b, texture, skip=(), uv=False, tint=False, turn=None):
    """@param uv for a box that is not in the block itself: the game would look for its texture out of the picture."""
    size = [b[i] - a[i] for i in range(3)]
    faces = {}
    for side in SIDES:
        if side in skip:
            continue
        face = {"texture": texture}
        if uv:
            wide, high = {"n": (0, 1), "s": (0, 1), "e": (2, 1), "w": (2, 1), "u": (0, 2), "d": (0, 2)}[side[0]]
            face["uv"] = [3, 3, 3 + size[wide], 3 + size[high]]
        if tint:
            face["tintindex"] = 0
        faces[side] = face
    element = {"from": a, "to": b, "faces": faces}
    if turn:
        element["rotation"] = turn
    return element


def disc(y0, y1, outer, inner, texture, **more):
    """A round slice, hollow if it has an inner radius, one box for each row of pixels."""
    out = []
    for z in range(16):
        def half(radius):
            d = abs(z + 0.5 - 8)
            return round(math.sqrt(radius * radius - d * d)) if d < radius else 0
        o, i = half(outer), half(inner)
        if o and i:
            out += [box([8 - o, y0, z], [8 - i, y1, z + 1], texture, **more), box([8 + i, y0, z], [8 + o, y1, z + 1], texture, **more)]
        elif o:
            out.append(box([8 - o, y0, z], [8 + o, y1, z + 1], texture, **more))
    return out


def pestle(at=(0, 0, 0), turn=None):
    x, y, z = at
    parts = [((1.5, 0, 2), PESTLE), ((1, 2, 8), PESTLE), ((1.5, 8, 9.5), PESTLE)]
    return [box([x - r, y + low, z - r], [x + r, y + high, z + r], t, uv=True, turn=turn) for (r, low, high), t in parts]


PESTLE = "#pale"


def write(path, textures, elements, **more):
    textures = {**textures, "particle": next(iter(textures.values()))}
    (MODELS / path).parent.mkdir(parents=True, exist_ok=True)
    (MODELS / path).write_text(json.dumps({**more, "textures": textures, "elements": elements}, indent=2) + "\n")


def rack():
    parts = [box([0, 0, 7], [2, 16, 9], "#log"), box([14, 0, 7], [16, 16, 9], "#log")]
    for x in (0, 14):
        parts += [box([x, 0, 4], [x + 2, 2, 7], "#log", ("south",)), box([x, 0, 9], [x + 2, 2, 12], "#log", ("north",))]
    parts += [box([2, 13, 7.25], [14, 14.5, 8.75], "#wood", ("east", "west")), box([2, 2.5, 7.5], [14, 3.5, 8.5], "#wood", ("east", "west"))]
    parts += [box([x - 0.5, 12.5, 7], [x + 0.5, 14.75, 9], "#twine") for x in (3.5, 6.5, 9.5, 12.5)]
    write("block/drying_rack.json", {"wood": SPRUCE, "log": "minecraft:block/stripped_spruce_log", "twine": "minecraft:block/stripped_oak_log"}, parts, parent="minecraft:block/block")


def mortar():
    stones = {"stone": STONE, "pale": PALE}
    bowl = disc(0, 1, 3.5, 0, "#stone") + disc(1, 2, 2.6, 0, "#stone") + disc(2, 3, 4.2, 0, "#stone") + disc(3, 7, 5.1, 4.1, "#stone") + disc(7, 8, 5.9, 4.1, "#pale")
    write("block/mortar.json", stones, bowl, parent="minecraft:block/block")
    # In the hand and in the inventory, the pestle comes with it
    leaning = {"origin": [8, 3, 8], "axis": "z", "angle": 22.5}
    write("item/mortar.json", stones, bowl + pestle((8, 3, 8), leaning), parent="minecraft:block/block")
    write("remedy/pestle.json", {"pale": PALE}, pestle())
    write("remedy/powder.json", {"powder": "minecraft:block/white_concrete_powder"},
          disc(3, 4, 4.1, 0, "#powder", tint=True) + disc(4, 4.75, 2.6, 0, "#powder", tint=True))


if __name__ == "__main__":
    rack()
    mortar()
