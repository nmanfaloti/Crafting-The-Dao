#!/usr/bin/env python3
"""Draws the pill of the toxicity, white to be tinted by the code, and the sign of danger that goes over it, on the same frame.

Usage: python tools/ui/toxicity.py
"""
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

SIDE = 96
# Drawn larger, then reduced: smooth edges
CANVAS = 512
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui/cultivation"
SMOOTH = '{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n'

DARK = (10, 10, 24)
WHITE = (255, 255, 255)
RED = (255, 84, 64)
# How far the dark edge goes around
EDGE = 27
PILL = (24, 24, 384, 384)
SHINE = (76, 76, 332, 332)
TRIANGLE = [(350, 186), (505, 486), (195, 486)]


def mask():
    return Image.new("L", (CANVAS, CANVAS))


def save(name, shape, holes, color):
    """The shape in its colour, dark in its holes and around."""
    picture = Image.new("RGBA", (CANVAS, CANVAS), DARK + (0,))
    picture.putalpha(shape.filter(ImageFilter.MaxFilter(EDGE)))
    picture.paste(color, (0, 0), ImageChops.subtract(shape, holes))
    path = OUTPUT / f"{name}.png"
    picture.resize((SIDE, SIDE), Image.LANCZOS).save(path)
    path.with_name(path.name + ".mcmeta").write_text(SMOOTH, encoding="utf-8", newline="\n")


def pill():
    shape, shine = mask(), mask()
    ImageDraw.Draw(shape).ellipse(PILL, fill=255)
    ImageDraw.Draw(shine).arc(SHINE, 178, 262, fill=255, width=36)
    save("toxic_pill", shape, shine, WHITE)


def danger():
    shape, mark = mask(), mask()
    ImageDraw.Draw(shape).polygon(TRIANGLE, fill=255)
    # Rounds its corners
    shape = shape.filter(ImageFilter.GaussianBlur(9)).point(lambda value: 255 if value > 120 else 0)
    pen = ImageDraw.Draw(mark)
    pen.polygon([(317, 274), (383, 274), (368, 393), (332, 393)], fill=255)
    pen.ellipse((322, 399, 378, 455), fill=255)
    save("danger", shape, mark, RED)


pill()
danger()
