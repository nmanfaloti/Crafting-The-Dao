"""
The forge (anvil, hearth, water trough, hammer), drawn in Minecraft pixels in dark bronze and embers. Plain Python, needs
numpy and Pillow; run it to write the models and textures of the mod:

    python tools/models3d/forge_shapes.py

forge_animation.py films the same shapes in Blender. Units are pixels (16 to a block), x to the right, y away from the
viewer, z up. A shape is {(x, y, z): (colour, light)}; light over 0 shines in the dark.
"""
import json
import math
import os

import numpy as np

import voxel
from pixel_pots import CLOUD, MEANDER, PALETTES, blotch, colour, mirrored

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/assets/ctdmod/")
PALETTES.update({
    "ember": ("#2a1512", "#4a1d12", "#8a3214", "#d0601e", "#ffa23c", "#ffd873"),
    "water": ("#0c2f4a", "#14506f", "#1f7391", "#3b9cb3", "#74c8d2", "#d3f3f2"),
    "wood": ("#1f0f0c", "#351a14", "#4e271c", "#6a3726", "#875036"),
})
CLOUDS = mirrored(CLOUD)
FRAMES = 6                                                          # of the embers, which flow upwards


def tone(name, t, grain=0.7, size=2.4):
    return lambda x, y, z: (colour(name, t + grain * blotch(x, y, z, size)), 0)


def glow(name, t, power=4.0, grain=0.8):
    return lambda x, y, z: (colour(name, t + grain * blotch(x, y, z, 2)), power)


def box(v, x, y, z, paint):
    for i in range(x[0], x[1] + 1):
        for j in range(y[0], y[1] + 1):
            for k in range(z[0], z[1] + 1):
                c = paint(i, j, k)
                if c is not None:
                    v[(i, j, k)] = c


def rows(pattern, wide, on, off):
    """A pattern centred on a side 'wide' pixels long, first row at the top."""
    high, long = len(pattern), len(pattern[0])

    def panel(a, b, i, j, k):
        col = a + (long - wide) // 2
        row = high - 1 - b
        hit = 0 <= row < high and pattern[row][col % long] == "#"
        return (on if hit else off)(i, j, k)
    return panel


LINE, DEEP = tone("bronze", 5.2), tone("bronze", 1.5)
DARK, STEEL, GOLD, WOOD = tone("iron", 2.2), tone("iron", 4.6), tone("gold", 3.2), tone("wood", 2.4)
EMBERS = glow("ember", 3.6, 5)


def anvil():
    a = {}
    for x in (-8, 5):
        for y in (-6, 3):
            box(a, (x, x + 2), (y, y + 2), (0, 2), tone("bronze", 3))
            box(a, (x, x + 2), (y, y + 2), (0, 0), GOLD)
    b = ((-7, 6), (-5, 4), (3, 9))
    box(a, *b, lambda i, j, k: rows(CLOUDS, 14, LINE, DEEP)(i + 7, k - 3, i, j, k) if j in b[1]
        else rows(CLOUDS, 10, LINE, DEEP)(j + 5, k - 3, i, j, k))
    box(a, (-8, 7), (-6, 5), (10, 10), lambda i, j, k: EMBERS(i, j, k) if (i + j) % 4 in (0, 1) and (i in (-8, 7) or j in (-6, 5))
        else DARK(i, j, k))
    box(a, (-10, 9), (-6, 5), (11, 12), lambda i, j, k: STEEL(i, j, k) if k == 12 and -9 < i < 8 and -6 < j < 5
        else tone("bronze", 4.4)(i, j, k))
    for s in (0, 1):                                                # ends that curl up, as on an altar table
        for n, (x, lo, hi) in enumerate(((10, 11, 13), (11, 12, 14), (12, 13, 15))):
            i = -x - 1 if s else x
            box(a, (i, i), (-6 + n, 5 - n), (lo, hi), tone("gold" if n == 2 else "bronze", 3.6 if n == 2 else 4.4))
    return a


def hearth(frame=0):
    """Its flame is the one of the smith, drawn by the game."""
    h = {}
    band = lambda u, z: MEANDER[4 - z][int(u * 48) % 8] == "#"
    coals = lambda x, y, z: EMBERS(x, y, z - 3 * frame)
    for z in range(3, 19):
        r = (5.6, 6.6, 7.4, 7.9, 8, 8, 8, 8, 7.8, 7.4, 6.6, 5.6, 5.2, 5.8, 7.0, 7.0)[z - 3]
        for x in range(-9, 9):
            for y in range(-9, 9):
                d = math.hypot(x + 0.5, y + 0.5)
                mouth = y < 0 and abs(x + 0.5) < (4 if z < 9 else 2.6) and 5 <= z <= 10
                if d > r or (z > 5 and d < r - 2):
                    continue
                if mouth:
                    if d < r - 2:
                        h[(x, y, z)] = coals(x, y, z)
                    continue
                rim = y < 0 and abs(x + 0.5) < (5 if z < 10 else 3.6) and 4 <= z <= 11
                u = math.atan2(y + 0.5, x + 0.5) / (2 * math.pi) % 1
                h[(x, y, z)] = (GOLD if rim or z == 17 else LINE if 7 <= z <= 11 and band(u, z - 7) else
                                tone("bronze", 4) if z in (15, 16, 18) else DEEP)(x, y, z)
    box(h, (-4, 3), (-4, 3), (5, 6), coals)
    for x in (-6, 3):
        for y in (-6, 3):
            box(h, (x, x + 2), (y, y + 2), (0, 3), tone("bronze", 3.2))
    for s in (0, 1):                                                # upright handles, as on a ritual tripod
        i = -8 if s else 6
        box(h, (i, i + 1), (-3, 2), (18, 23), lambda x, y, z: None if -2 < y < 1 and z < 22 else LINE(x, y, z))
    return h


def trough(frame=0):
    """A basin of grey stone hooped with bronze, full of water that moves."""
    t = {}
    band = lambda u, z: MEANDER[4 - z][u % 8] == "#"
    stone = tone("iron", 3.4, 1.1, 1.8)
    for z in range(0, 13):
        r = 7 if z < 2 else 8 if z > 9 or 3 < z < 9 else 7.6
        for x in range(-8, 8):
            for y in range(-8, 8):
                far = max(abs(x + 0.5), abs(y + 0.5))
                corner = abs(x + 0.5) + abs(y + 0.5) > r + 5.5
                if far > r or corner or (z > 1 and far < 6 and abs(x + 0.5) + abs(y + 0.5) < 10.5):
                    continue
                along = x if abs(y + 0.5) > abs(x + 0.5) else y
                face = far > r - 1
                t[(x, y, z)] = (GOLD if z == 12 and face else tone("bronze", 4.2) if z == 11 or z in (3, 9) and face else
                                LINE if 4 <= z <= 8 and face and band(along + 8, z - 4) else DEEP if 4 <= z <= 8 and face else stone)(x, y, z)
    for x in range(-6, 6):
        for y in range(-6, 6):
            if abs(x + 0.5) + abs(y + 0.5) < 10.5:
                turn = 2 * math.pi * frame / FRAMES
                wave = math.sin(0.9 * x + 0.5 * y + turn) + math.sin(0.7 * y - 0.6 * x - turn + 1)
                t[(x, y, 10)] = (colour("water", 2.4 + 0.9 * wave + (1.6 if wave > 1.55 else 0)), 3)
    for s in (0, 1):                                                # rings to carry it
        i = -9 if s else 8
        box(t, (i, i), (-2, 1), (5, 8), lambda x, y, z: None if -2 < y < 1 and 5 < z < 8 else GOLD(x, y, z))
    return t


def hammer():
    """Head down, standing on the floor."""
    v = {}
    box(v, (-5, 4), (-3, 2), (0, 5), lambda x, y, z: (LINE if x in (-4, 3) else DARK if x in (-5, 4) else DEEP)(x, y, z))
    box(v, (-1, 0), (-4, 3), (2, 3), EMBERS)
    box(v, (-1, 0), (-1, 0), (6, 19), lambda x, y, z: (LINE if z in (6, 7, 18, 19) or z in (9, 12, 15) else WOOD)(x, y, z))
    return v


# ================================================================================== FILES OF THE MOD
def save(path, text):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(text)


def split(v):
    """What does not shine and what does, y up as in the game."""
    game = {(x, z, -y - 1): (np.tile(np.array(c), (6, 1)), e) for (x, y, z), (c, e) in v.items()}
    return [{q: c for q, (c, e) in game.items() if (e > 0) == lit} for lit in (False, True)]


def joined(name, plain, lit):
    """One OBJ with two materials; the second one shines."""
    count = plain.count("\nv ")
    out = [f"mtllib {name}.mtl", f"o {name}"]
    for kind in ("v ", "vt ", "vn "):
        texts = (plain,) if kind == "vn " else (plain, lit)
        out += [line for text in texts for line in text.splitlines() if line.startswith(kind)]
    out += ["usemtl main"] + [line for line in plain.splitlines() if line.startswith("f ")] + ["usemtl glow"]
    for line in lit.splitlines():
        if line.startswith("f "):
            corners = [c.split("/") for c in line.split()[1:]]
            out.append("f " + " ".join(f"{int(a) + count}/{int(b) + count}/{n}" for a, b, n in corners))
    return "# Crafting The Dao - tools/models3d/forge_shapes.py\n" + "\n".join(out) + "\n"


def write(name, folder, shapes, cell=1 / 16):
    """An OBJ and its texture for a block or an item. Several shapes that differ by their colours make an animated texture."""
    built = [voxel.build(*((part, cell) for part in split(v) if part)) for v in shapes]
    objs, picture = built[0]
    size = picture.size[0]
    sheet = picture if len(built) == 1 else picture.resize((size, size * len(built)))
    for i, (_, frame) in enumerate(built[1:] and built):
        sheet.paste(frame, (0, size * i))
    path = f"{folder}/sculpted/{name}"
    save(f"models/{path}.obj", joined(name, objs[0][0], objs[1][0]))
    save(f"models/{path}.mtl", "".join(f"newmtl {m}\nKa {k} {k} {k}\nKd 1 1 1\nmap_Kd ctdmod:{path}\n" for m, k in (("main", 0), ("glow", 1))))
    os.makedirs(os.path.join(ASSETS, f"textures/{folder}/sculpted"), exist_ok=True)
    sheet.save(os.path.join(ASSETS, f"textures/{path}.png"))
    if len(built) > 1:
        save(f"textures/{path}.png.mcmeta", json.dumps({"animation": {"frametime": 4, "interpolate": True}}) + "\n")
    print(name, sum(n for _, n in objs), "faces", sheet.size)


def mesh(name, v):
    """A mesh drawn by the code (client/mesh)."""
    whole = {q: c for part in split(v) for q, c in part.items()}
    objs, picture = voxel.build((whole, 1 / 16))
    save(f"models/mesh/forge/{name}.obj", objs[0][0])
    os.makedirs(os.path.join(ASSETS, "textures/mesh/forge"), exist_ok=True)
    picture.save(os.path.join(ASSETS, f"textures/mesh/forge/{name}.png"))
    save(f"textures/mesh/forge/{name}.png.mcmeta", json.dumps({"texture": {"blur": False}}) + "\n")
    print("mesh", name, objs[0][1], "faces", picture.size)


if __name__ == "__main__":
    write("spirit_anvil", "block", [anvil()])
    write("forge_hearth", "block", [hearth(f) for f in range(FRAMES)])
    write("quenching_trough", "block", [trough(f) for f in range(FRAMES)])
    write("spirit_hammer", "item", [{(x, y, 19 - z): c for (x, y, z), c in hammer().items()}], 1 / 20)    # held head up
    mesh("hammer", hammer())
