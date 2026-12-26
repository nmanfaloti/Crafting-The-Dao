#!/usr/bin/env python3
"""Draws the shield shown next to the armour of the player.

Usage: python tools/ui/shield.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

SIDE = 96
# Drawn larger, then reduced: smooth edges
CANVAS = 512
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui/cultivation/shield.png"
SMOOTH = '{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n'

DARK = (10, 10, 24)
ABOVE, UNDER = (255, 246, 220), (206, 186, 146)
# How far the dark edge goes around, and the width of the line inside
EDGE = 19
LINE = 24
# Left half: the top, then the side down to the point
TOP = [(256, 34), (190, 76), (84, 84)]
SIDE_DOWN = [(84, 84), (84, 250), (142, 376), (256, 482)]
INNER = 0.70


def curve(points, steps=14):
    """Goes smoothly through the points (Catmull-Rom)."""
    result = []
    for i in range(len(points) - 1):
        a, b, c, d = points[max(i - 1, 0)], points[i], points[i + 1], points[min(i + 2, len(points) - 1)]
        for k in range(steps):
            t = k / steps
            result.append(tuple(.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t
                                      + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t ** 3) for j in (0, 1)))
    return result + [points[-1]]


def main():
    left = curve(TOP) + curve(SIDE_DOWN)
    outline = left + [(CANVAS - x, y) for x, y in reversed(left)]
    shape = Image.new("L", (CANVAS, CANVAS))
    ImageDraw.Draw(shape).polygon(outline, fill=255)

    picture = Image.new("RGBA", (CANVAS, CANVAS), DARK + (0,))
    picture.putalpha(shape.filter(ImageFilter.MaxFilter(EDGE)))
    lit = Image.new("RGB", (CANVAS, CANVAS))
    pen = ImageDraw.Draw(lit)
    for y in range(CANVAS):
        t = max(0, min(1, (y - 50) / 410))
        pen.line((0, y, CANVAS, y), fill=tuple(round(a + (b - a) * t) for a, b in zip(ABOVE, UNDER)))
    inner = [(256 + (x - 256) * INNER, 250 + (y - 250) * INNER) for x, y in outline]
    pen.line(inner + inner[:2], fill=DARK, width=LINE, joint="curve")
    picture.paste(lit, (0, 0), shape)

    # As large as its picture, so that the code gives its real size
    left, top, right, bottom = picture.getbbox()
    side = max(right - left, bottom - top)
    x, y = (left + right - side) // 2, (top + bottom - side) // 2
    picture.crop((x, y, x + side, y + side)).resize((SIDE, SIDE), Image.LANCZOS).save(OUTPUT)
    OUTPUT.with_name(OUTPUT.name + ".mcmeta").write_text(SMOOTH, encoding="utf-8", newline="\n")


main()
