"""Draws the pictures of the souls: in one, a halo, a plain disc, and white for what has only a colour; in the other, a face that passes in a cloth.

    python tools/soul_banner_art.py
"""
import os

from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "../src/main/resources/assets/ctdmod/textures/entity/skill")
SIZE = 256   # of each square
FINE = 4


def oval(x, y, rx, ry, blur=0.0):
    """An oval in a square that goes from -1 to 1, y up."""
    n = SIZE * FINE
    picture = Image.new("L", (n, n), 0)
    at = lambda v: (v + 1) / 2 * n
    ImageDraw.Draw(picture).ellipse((at(x - rx), at(-y - ry), at(x + rx), at(-y + ry)), fill=255)
    picture = picture.resize((SIZE, SIZE), Image.LANCZOS)
    return picture.filter(ImageFilter.GaussianBlur(blur * SIZE / 2)) if blur else picture


def halo():
    picture = Image.new("L", (SIZE, SIZE))
    picture.putdata([round(255 * max(0, 1 - ((x - SIZE / 2 + .5) ** 2 + (y - SIZE / 2 + .5) ** 2) ** .5 / (SIZE / 2 - 2)) ** 1.6) for y in range(SIZE) for x in range(SIZE)])
    return picture


def face():
    """Wide above, a long hanging jaw, slanted hollow eyes, a long mouth: light where the cloth shines, nothing in the hollows."""
    light = ImageChops.lighter(oval(0, .30, .56, .52, .10), oval(0, -.28, .33, .52, .10))
    for side in (1, -1):
        eye = oval(side * .235, .26, .17, .115, .012).rotate(side * 14, center=(SIZE / 2 * (1 + side * .235), SIZE / 2 * (1 - .26)), resample=Image.BICUBIC)
        light = ImageChops.multiply(light, ImageChops.invert(eye))
    return ImageChops.multiply(light, ImageChops.invert(oval(0, -.36, .105, .26, .012)))


def white(alpha):
    return Image.merge("RGBA", [Image.new("L", (SIZE, SIZE), 255)] * 3 + [alpha])


if __name__ == "__main__":
    picture = Image.new("RGBA", (2 * SIZE, 2 * SIZE), (255, 255, 255, 255))
    picture.paste(white(halo()), (0, 0))
    picture.paste(white(oval(0, 0, .94, .94, .015)), (SIZE, 0))
    os.makedirs(OUT, exist_ok=True)
    picture.save(os.path.join(OUT, "soul.png"), optimize=True)
    white(face()).save(os.path.join(OUT, "soul_face.png"), optimize=True)
