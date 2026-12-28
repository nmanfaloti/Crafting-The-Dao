"""
The insects raised for their venom, in Minecraft's own pixels: one mesh for each part, put together and moved by
InsectPainter.

    python tools/models3d/venom_insects.py [--look <picture>]        (plain Python: numpy and Pillow)

Same units as spirit_herbs.py; the head looks towards the viewer (-y). A leg starts at the origin and goes to the right.
"""
import json
import math
import pathlib
import sys

from PIL import Image

import spirit_herbs as herbs
import voxel
from pixel_pots import PALETTES, blotch, colour, save
from spirit_herbs import ASSETS, MATURE, Plant, cubes, joined, picture_of

PALETTES.update({
    "azure": ("#06142e", "#0c2c60", "#134f9e", "#2380dc", "#5cb8ff", "#c4eeff"),
    "azure_leg": ("#6e1d06", "#b8470d", "#f27a1f", "#ffb95c"),
    "scorpion": ("#0a070e", "#19111f", "#2e2038", "#4a3456", "#73527d", "#a680ad"),
    "silk": ("#7aa3bf", "#a9cde2", "#d3ebf7", "#f1fbff", "#ffffff"),
    "frost": ("#2f8fd8", "#6cc4fb", "#b9ecff", "#f4feff"),
})


def plate(p, half, front, back, z0, tall, name, tone=2.2, trim=None):
    """A shell, round across and shorter at its ends."""
    for y in range(front, back):
        for x in range(-math.ceil(half), math.ceil(half)):
            edge = abs(x + 0.5) / half
            if edge > 1 or (y in (front, back - 1) and edge > 0.8):
                continue
            top = z0 + max(1, round(tall * math.sqrt(1 - 0.85 * edge ** 2)))
            for z in range(z0, top):
                lit = tone + 1.6 * (z - z0) / max(1, tall) - 1.1 * edge + 0.5 * blotch(x, y, z, 1.6)
                c = colour(trim, 2.4) if trim and y == back - 1 and z == top - 1 else colour(name, lit)
                p.put((x, y, z), c)


def azure_head():
    p = Plant(MATURE, 1)
    plate(p, 3, -4, 1, 1, 3, "azure", 2.4)
    for s in (-1, 1):
        x = -3 if s < 0 else 2
        p.put((x + (0 if s < 0 else 0), -4, 3), colour("ember", 3.4), True)                 # eyes
        for i, (dx, dy) in enumerate(((0, -5), (0, -6), (-s, -7))):                         # fangs
            p.put((x + dx, dy, 1), colour("azure_leg", 1 + i), i == 2)
        for i in range(6):                                                                  # antennae
            p.put(((1 + i * 0.75) * s - (s < 0), -5 - i * 0.9, 3 + min(i, 3) * 0.6), colour("azure_leg", 1 + 0.5 * i))
    return p


def azure_body():
    p = Plant(MATURE, 2)
    plate(p, 3, -2, 2, 1, 3, "azure", 2.2)
    for y in (-1, 0):
        p.put((-1, y, 3), colour("azure", 4.8), True)
        p.put((0, y, 3), colour("azure", 4.8), True)
    return p


def azure_tail():
    p = Plant(MATURE, 3)
    plate(p, 2.4, -2, 2, 1, 2, "azure", 2.0)
    for s in (-1, 1):
        for i in range(5):
            p.put(((1 + i * 0.6) * s - (s < 0), 2 + i, 1 + (i > 2)), colour("azure_leg", 0.8 + 0.6 * i))
    return p


def azure_leg():
    p = Plant(MATURE, 4)
    for x, z, t in ((0, 0, 1), (1, 1, 1.6), (2, 1, 2), (3, 0, 2.4), (3, -1, 2.8), (4, -2, 3)):
        p.put((x, 0, z), colour("azure_leg", t))
    return p


def scorpion_body():
    p = Plant(MATURE, 5)
    plate(p, 4, -5, 0, 1, 3, "scorpion", 2.4)
    for i, half in enumerate((3.6, 3.4, 3.0, 2.4)):
        plate(p, half, i * 2, i * 2 + 2, 1, 3, "scorpion", 1.7 + 0.5 * (i % 2))
    for x in (-2, 1):
        p.put((x, -5, 3), colour("venom", 2.8), True)
    for x in (-1, 0):
        p.put((x, -6, 1), colour("scorpion", 3.4))
    for y in (-3, 1, 3, 5):                                                                 # marks along its back
        p.put((-1, y, 3), colour("venom", 1.6), True)
        p.put((0, y, 3), colour("venom", 1.6), True)
    return p


def scorpion_leg():
    p = Plant(MATURE, 6)
    for x, z, t in ((0, 0, 1.4), (1, 1, 2), (2, 2, 2.6), (3, 2, 3), (4, 1, 2.6), (5, 0, 2), (5, -1, 1.6), (6, -2, 1.2)):
        p.put((x, 0, z), colour("scorpion", t))
    return p


def scorpion_claw():
    """The right one: its arm, then two fingers."""
    p = Plant(MATURE, 7)
    for i in range(5):
        p.put((i * 0.7, -i * 0.8, 0), colour("scorpion", 2 + 0.3 * i))
        p.put((i * 0.7, -i * 0.8, 1), colour("scorpion", 2.8 + 0.3 * i))
    p.ball((3.5, -6, 1), 2.1, "scorpion", 2.6, squash=0.8)
    for i in range(4):
        p.put((4.4 - 0.2 * i, -8 - i, 1), colour("scorpion", 3 + 0.3 * i))
        p.put((1.8 + 0.2 * i, -7.4 - i, 1), colour("scorpion", 2.6 + 0.3 * i))
    return p


def scorpion_tail():
    """One link, that stands on the origin."""
    p = Plant(MATURE, 8)
    for z in range(3):
        r = (1, 2, 1)[z]
        for x in range(-r, r):
            for y in range(-r, r):
                if r == 1 or abs(x + 0.5) + abs(y + 0.5) < 3:
                    p.put((x, y, z), colour("scorpion", 1.6 + 0.9 * z + 0.5 * blotch(x, y, z, 1.5)))
    p.put((-1, 1, 1), colour("venom", 1.2), True)
    p.put((0, 1, 1), colour("venom", 1.2), True)
    return p


def scorpion_sting():
    p = Plant(MATURE, 9)
    p.ball((0, 0, 1.6), 1.9, "venom", 1.2, True)
    for y, z in ((-1, 3), (-2, 4), (-3, 4), (-4, 3)):
        p.put((-1, y, z), colour("scorpion", 3.2 - y * 0.2))
        p.put((0, y, z), colour("scorpion", 2.6 - y * 0.2))
    return p


def silk_segment(half, tall, front, back, spots):
    p = Plant(MATURE, 10)
    plate(p, half, front, back, 0, tall, "silk", 1.6)
    if spots:
        for x in (-2, 1):
            p.put((x, front + 1, tall - 1), colour("frost", 1.6), True)
    for x in (-math.ceil(half), math.ceil(half) - 1):                                       # crystals on its sides
        p.put((x, front + 1, 1), colour("frost", 2.4), True)
    return p


def silk_head():
    p = Plant(MATURE, 11)
    p.ball((0, -1.5, 2.2), 2.7, "silk", 2.2)
    for x in (-2, 1):
        for z in (2, 3):
            p.put((x, -4, z), (0.06, 0.12, 0.25))
    for s in (-1, 1):                                                                       # horns of ice
        for i in range(3):
            p.put((s * (1 + i * 0.6) - (s < 0), -0.5 + 0.5 * i, 4 + i), colour("frost", 1.2 + 0.9 * i), True)
    return p


def silk_body():
    return silk_segment(3.2, 4, -2, 2, True)


def silk_tail():
    p = silk_segment(2.4, 3, -2, 2, False)
    for i in range(3):
        p.put((-1, 1 + i * 0.6, 3 + i), colour("frost", 1 + i), True)
    return p


PARTS = {f.__name__: f for f in (azure_head, azure_body, azure_tail, azure_leg, scorpion_body, scorpion_leg, scorpion_claw, scorpion_tail,
                                 scorpion_sting, silk_head, silk_body, silk_tail)}


def write(p, name, folder="insect"):
    path = f"{folder}/{name}"
    shapes = [(n, c) for n, c in (("shell", p.v), ("glow", p.glow)) if c]
    meshes, picture = voxel.build(*[(cubes(c), 1 / 16) for _, c in shapes])
    lines = joined([(n, m[0]) for (n, _), m in zip(shapes, meshes)])
    save(f"models/{path}.obj", "\n".join([lines[0], f"mtllib {name}.mtl", f"o {name}"] + lines[1:]) + "\n")
    save(f"models/{path}.mtl", "newmtl shell\nKa 0 0 0\nKd 1 1 1\nmap_Kd #texture\n\nnewmtl glow\nKa 1 1 1\nKd 1 1 1\nmap_Kd #texture\n")
    save(f"models/{path}.json", json.dumps({"loader": "neoforge:obj", "model": f"ctdmod:models/{path}.obj", "flip_v": True,
                                          "automatic_culling": False, "emissive_ambient": True,
                                          "textures": {"texture": f"ctdmod:block/{path}", "particle": f"ctdmod:block/{path}"}}, indent=2) + "\n")
    file = pathlib.Path(ASSETS + f"textures/block/{path}.png")
    file.parent.mkdir(parents=True, exist_ok=True)
    picture.save(file)
    return sum(m[1] for m in meshes)


# ============================================================================= A LOOK AT THEM
def merged(*placed):
    """Parts put together: (part, move)."""
    out = Plant(MATURE, 0)
    for p, move in placed:
        for cells, glow in ((p.v, False), (p.glow, True)):
            for q, c in cells.items():
                out.put(move(*q), c, glow)
    return out


def at(dx=0, dy=0, dz=0, mirror=False):
    return lambda x, y, z: ((-x - 1 if mirror else x) + dx, y + dy, z + dz)


def look(path):
    azure = [(azure_head(), at(0, -8))]
    for i in range(4):
        azure += [(azure_body(), at(0, -5 + 4 * i)), (azure_leg(), at(3, -5 + 4 * i, 2)), (azure_leg(), at(-3, -5 + 4 * i, 2, True))]
    azure += [(azure_tail(), at(0, 11))]
    scorpion = [(scorpion_body(), at(dz=1)), (scorpion_claw(), at(3, -4, 2)), (scorpion_claw(), at(-3, -4, 2, True))]
    for y in (-3, -1, 1, 3):
        scorpion += [(scorpion_leg(), at(3, y, 2)), (scorpion_leg(), at(-3, y, 2, True))]
    for i, (y, z) in enumerate(((8, 3), (10, 5), (10, 8), (9, 11))):
        scorpion += [(scorpion_tail(), at(0, y, z))]
    scorpion += [(scorpion_sting(), at(0, 6, 13))]
    silk = [(silk_head(), at(0, -7))] + [(silk_body(), at(0, -5 + 4 * i, i % 2)) for i in range(3)] + [(silk_tail(), at(0, 7))]
    sheet = Image.new("RGBA", (3 * 416, 416), (58, 66, 52, 255))
    for i, parts in enumerate((azure, scorpion, silk)):
        sheet.alpha_composite(picture_of(merged(*parts), 16, 10).resize((416, 416)), (i * 416, 0))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name))


if __name__ == "__main__":
    main()
