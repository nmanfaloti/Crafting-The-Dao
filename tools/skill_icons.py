"""
The signs of the skills, drawn with one white line: the screen gives them their colour.

    python tools/skill_icons.py           writes assets/ctdmod/textures/gui/skill/*.png
"""
import math
import os

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/ctdmod/textures/gui/skill")
SIDE, FINE, GRID, WIDE = 128, 8, 34, 1.7


def curve(a, b, c, steps=40):
    return [tuple((1 - t) ** 2 * p + 2 * t * (1 - t) * q + t * t * r for p, q, r in zip(a, b, c)) for t in (i / steps for i in range(steps + 1))]


# each sign: its lines, in a square of 34
SIGNS = {
    "inner_fist": [
        [(7, 20), (7, 12)] + curve((7, 12), (7, 9), (10, 9)) + curve((18, 9), (21, 9), (21, 12)) + curve((21, 18), (21, 23), (16, 23)) + curve((10, 23), (7, 23), (7, 20)),
        [(11, 9), (11, 14)], [(14.5, 9), (14.5, 14)], [(18, 9), (18, 14)],
        curve((25, 9), (29, 16), (25, 23)), curve((28.5, 6), (34, 16), (28.5, 26))],
    "guided_flying_sword": [
        [(12, 20), (28, 4), (24.5, 12.5), (15.5, 21.5)], [(28, 4), (19.5, 7.5), (12, 15)], [(9.5, 14.5), (17.5, 22.5)], [(13, 19), (8, 24)],
        curve((3, 14), (4, 6), (13, 4)), curve((29, 17), (28, 26), (19, 28))],
    "inside_outside_palm": [
        [(17 + 13 * math.cos(a / 20 * math.pi), 16 + 13 * math.sin(a / 20 * math.pi)) for a in range(41)],
        [(17 + 6.5 * math.sin(a / 20 * math.pi), 9.5 - 6.5 * math.cos(a / 20 * math.pi)) for a in range(21)]
        + [(17 - 6.5 * math.sin(a / 20 * math.pi), 22.5 - 6.5 * math.cos(a / 20 * math.pi)) for a in range(21)],
        [(17, 9), (17, 10)], [(17, 22), (17, 23)]],
    "soul_banner": [
        [(17, 1), (17, 5)], [(6, 5), (28, 5)], [(8.5, 5), (8.5, 25), (12, 21.5), (15, 28), (18.5, 22), (22, 27), (25.5, 22), (25.5, 5)],
        curve((12.5, 11.5), (12.5, 8), (17, 8)) + curve((17, 8), (21.5, 8), (21.5, 11.5)) + curve((21.5, 11.5), (21, 16), (17, 19)) + curve((17, 19), (13, 16), (12.5, 11.5)),
        [(15.2, 11.5), (15.2, 12)], [(18.8, 11.5), (18.8, 12)]],
    "petal_crescent": [
        curve((4, 29), (1, 2), (28, 3)) + curve((28, 3), (9, 9), (4, 29)),
        *[curve((x, y), (x + 5 * s, y + 1.5 * s), (x + 6 * s, y + 6 * s)) + curve((x + 6 * s, y + 6 * s), (x + 1.5 * s, y + 5 * s), (x, y)) for x, y, s in ((14, 14, 1.1), (24, 12, 0.8), (15, 25, 0.7))]],
    "lightning_step": [
        [(20, 3), (11, 13), (21, 16), (10, 29)],
        [(27, 7), (24, 11)], [(29, 17), (26, 20.5)], [(7, 5), (4, 9)], [(6, 18), (3, 22)]],
}


def draw(lines):
    scale = SIDE * FINE / GRID
    mask = Image.new("L", (SIDE * FINE, SIDE * FINE))
    pen = ImageDraw.Draw(mask)
    half = WIDE * scale / 2
    for line in lines:
        points = [(x * scale, (y + 1) * scale) for x, y in line]
        pen.line(points, fill=255, width=round(2 * half), joint="curve")
        for x, y in points:
            pen.ellipse((x - half, y - half, x + half, y + half), fill=255)
    image = Image.new("RGBA", (SIDE, SIDE), (255, 255, 255, 0))
    image.putalpha(mask.resize((SIDE, SIDE), Image.LANCZOS))
    return image


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, lines in SIGNS.items():
        draw(lines).save(os.path.join(OUT, name + ".png"))
        print(name)
