"""Paints the robe of the alchemist villager (and of its zombie), drawn over the villager's own skin.

    python tools/village/alchemist_robe.py
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).parents[2] / "src/main/resources/assets/ctdmod/textures/entity"
JADE = [(24, 58, 52), (30, 72, 63), (37, 86, 74), (46, 101, 86)]
GOLD = [(150, 108, 40), (201, 155, 62), (236, 200, 104)]
INK = (16, 30, 34)


def cube(u, v, w, h, d):
    """Rectangles (x, y, width, height) of each face of a box, as Minecraft lays them out."""
    return dict(top=(u + d, v, w, d), right=(u, v + d, d, h), front=(u + d, v + d, w, h),
                left=(u + d + w, v + d, d, h), back=(u + d + w + d, v + d, w, h))


def cloth(img, face, shade):
    x0, y0, w, h = face
    for y in range(h):
        for x in range(w):
            fold = (x * 5 + y // 4 * 3) % 7
            tone = shade + (1 if fold == 0 else -1 if fold == 3 else 0)
            img.putpixel((x0 + x, y0 + y), (*JADE[max(0, min(3, tone))], 255))


def row(img, face, y, colour):
    for x in range(face[2]):
        img.putpixel((face[0] + x, face[1] + y), (*colour, 255))


def robe(img, u, v, w, h, d, sash):
    faces = cube(u, v, w, h, d)
    for name, face in faces.items():
        cloth(img, face, {"top": 3, "front": 2, "back": 1}.get(name, 1))
        if name == "top":
            continue
        for y, colour in ((sash - 1, GOLD[0]), (sash, INK), (sash + 1, GOLD[0])):
            row(img, face, y, colour)
        if h > 12:
            row(img, face, h - 2, GOLD[1])
            row(img, face, h - 1, GOLD[0])
    x0, y0, w, h = faces["front"]
    # Crossed collar, a gold cauldron charm on the sash, and the opening down to the hem
    for i in range(sash - 1):
        for x, colour in ((i // 2 + 1, GOLD[1]), (w - 2 - i // 2, GOLD[2])):
            img.putpixel((x0 + x, y0 + i), (*colour, 255))
    for dx in (0, 1):
        img.putpixel((x0 + w // 2 - 1 + dx, y0 + sash), (*GOLD[2], 255))
    for y in range(sash + 2, h - 2):
        img.putpixel((x0 + w // 2, y0 + y), (*JADE[0], 255))


def sleeves(img, u, v, w, h, d):
    for name, face in cube(u, v, w, h, d).items():
        cloth(img, face, 3 if name == "top" else 2)
        if name != "top":
            row(img, face, h - 1, GOLD[1])


def hat(img):
    """A small scholar's cap, around the top of the head."""
    for name, face in cube(32, 0, 8, 10, 8).items():
        x0, y0, w, h = face
        for y in range(h if name == "top" else 3):
            for x in range(w):
                img.putpixel((x0 + x, y0 + y), (*(INK if (x + y) % 5 else JADE[0]), 255))
        if name != "top":
            row(img, face, 3, GOLD[1])
        if name == "front":
            for x in (3, 4):
                img.putpixel((x0 + x, y0 + 2), (*GOLD[2], 255))


def paint(kind, arms):
    img = Image.new("RGBA", (64, 64))
    robe(img, 16, 20, 8, 12, 6, 8)
    robe(img, 0, 38, 8, 20 if kind == "villager" else 18, 6, 8)
    for arm in arms:
        sleeves(img, *arm)
    hat(img)
    path = OUT / kind / "profession/alchemist.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


paint("villager", [(44, 22, 4, 8, 4)])
paint("zombie_villager", [(44, 22, 4, 12, 4)])
