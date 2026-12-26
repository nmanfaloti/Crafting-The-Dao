#!/usr/bin/env python3
"""Draws the padlock shown on what is not open yet, white: the code gives its colour.

Usage: python tools/ui/lock.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

SIDE = 96
# Drawn larger, then reduced: smooth edges
CANVAS = 512
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui/cultivation/lock.png"
SMOOTH = '{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n'
# How far the dark edge goes around
EDGE = 45


def main():
    shape = Image.new("L", (CANVAS, CANVAS))
    pen = ImageDraw.Draw(shape)
    pen.rounded_rectangle((104, 226, 408, 462), 44, fill=255)
    pen.arc((152, 60, 360, 268), 180, 360, fill=255, width=56)
    pen.rectangle((152, 164, 207, 240), fill=255)
    pen.rectangle((305, 164, 360, 240), fill=255)
    around = shape.filter(ImageFilter.MaxFilter(EDGE))
    picture = Image.new("RGBA", (CANVAS, CANVAS), (10, 10, 24, 0))
    picture.putalpha(around)
    picture.paste((255, 255, 255, 255), (0, 0), shape)
    ImageDraw.Draw(picture).ellipse((226, 296, 286, 356), fill=(10, 10, 24, 255))
    ImageDraw.Draw(picture).rectangle((242, 330, 270, 398), fill=(10, 10, 24, 255))
    picture.resize((SIDE, SIDE), Image.LANCZOS).save(OUTPUT)
    OUTPUT.with_suffix(".png.mcmeta").write_text(SMOOTH, encoding="utf-8")


if __name__ == "__main__":
    main()
