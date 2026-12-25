"""What is drawn on the Heavenly Demon Sword (primordial sword): engraved runes, name, and face of the guard.

R: ink of the blade, B: carved lines of the guard, G: hollows of its eyes and mouth.
The picture covers the sword seen from the front: x from -0.2 to 0.2 block, y from 2.05 (top) down to -0.75. Same numbers in forge_weapon.fsh.

    python tools/models3d/demon_sword_ink.py
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

SCALE = 640
FINE = 3
LEFT, TOP, WIDTH, HEIGHT = -0.2, 2.05, 0.4, 2.8
OUT = Path(__file__).parents[2] / "src/main/resources/assets/ctdmod/textures/vfx/forge/demon_sword_ink.png"
FONT = "C:/Windows/Fonts/simsun.ttc"

# strokes of invented seal letters, in a box of -1 to 1 (y up)
LETTERS = [
    [[(-.1, 1), (.3, .6), (-.4, .3), (.4, 0), (-.3, -.4), (.1, -1)]],
    [[(-.6, .7), (.2, .8), (.5, .3), (-.2, .1), (-.5, -.3), (.1, -.7), (.7, -.5)], [(0, .2), (.1, -1)]],
    [[(-.5, .9), (-.5, .2), (.5, .2), (.5, .9)], [(0, 1), (0, -1)], [(-.6, -.5), (.6, -.3)]],
    [[(.5, .9), (-.4, .6), (-.5, 0), (.3, .1), (.5, -.4), (-.1, -.9), (-.6, -.6)]],
    [[(-.5, .8), (.5, .8), (.5, .1), (-.5, .1), (-.5, .8)], [(-.6, -.3), (0, -.1), (.6, -.4)], [(0, .1), (-.1, -1)]],
    [[(0, 1), (-.6, .3), (0, .4), (.6, .1)], [(-.5, -.1), (.4, -.4), (-.4, -.9), (.6, -.9)]],
    [[(.4, 1), (-.2, .6), (.4, .3), (-.3, 0), (.3, -.3), (-.4, -.6), (0, -1)], [(-.6, .3), (-.3, .3)]],
]


def spline(points, steps=14):
    out = []
    for i in range(len(points) - 1):
        a, b = points[max(0, i - 1)], points[i]
        c, d = points[i + 1], points[min(len(points) - 1, i + 2)]
        for s in range(steps):
            t = s / steps
            out.append(tuple(.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t
                                   + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3) for k in (0, 1)))
    return out + [points[-1]]


class Sheet:
    def __init__(self):
        self.k = SCALE * FINE
        self.image = Image.new("L", (round(WIDTH * self.k), round(HEIGHT * self.k)), 0)
        self.pen = ImageDraw.Draw(self.image)

    def at(self, x, y):
        return (x - LEFT) * self.k, (TOP - y) * self.k

    def stroke(self, points, thick, taper=0.0):
        """A brush stroke: thinner at its ends by `taper`."""
        for i in range(len(points) - 1):
            (x0, y0), (x1, y1) = points[i], points[i + 1]
            n = max(1, int(math.hypot(x1 - x0, y1 - y0) * self.k / 2))
            for j in range(n + 1):
                t = (i + j / n) / (len(points) - 1)
                r = thick / 2 * (1 - taper * abs(2 * t - 1) ** 2) * self.k
                x, y = self.at(x0 + (x1 - x0) * j / n, y0 + (y1 - y0) * j / n)
                self.pen.ellipse((x - r, y - r, x + r, y + r), 255)

    def both(self, points, thick, taper=0.0):
        self.stroke(points, thick, taper)
        self.stroke([(-x, y) for x, y in points], thick, taper)

    def done(self):
        return self.image.resize((round(WIDTH * SCALE), round(HEIGHT * SCALE)), Image.LANCZOS)


def ink():
    sheet = Sheet()
    random.seed(24)
    y, last = 1.70, -1
    while y > .57:
        pick = random.choice([i for i in range(len(LETTERS)) if i != last])
        last = pick
        tall, wide = random.uniform(.034, .046), random.uniform(.022, .028)
        y -= tall
        for line in LETTERS[pick]:
            sheet.stroke([(px * wide, y + py * tall) for px, py in spline(line)], .0085, .55)
        y -= tall + random.uniform(.012, .024)
    font = ImageFont.truetype(FONT, round(.068 * sheet.k))
    for i, letter in enumerate("天魔劍"):
        sheet.pen.text(sheet.at(0, .388 - .066 * i), letter, 255, font, anchor="mm", stroke_width=round(.0014 * sheet.k))
    return sheet.done()


def face():
    sheet = Sheet()
    sheet.both(spline([(0, .194), (.024, .162), (.050, .132), (.082, .106), (.120, .084), (.156, .070)]), .0045)   # edge of the roof
    sheet.both(spline([(0, .180), (.009, .160), (0, .152)]), .0045)                                       # flame on the forehead
    sheet.both(spline([(.080, .016), (.080, .052), (.074, .086), (.052, .112), (.024, .118), (.010, .106)]), .0050)  # arch around the face
    sheet.both(spline([(.006, .070), (.016, .080), (.036, .092), (.056, .098), (.068, .088), (.062, .078), (.054, .084)]), .0095, .5)  # brows, low in the middle, curled outside
    sheet.both(spline([(.010, .060), (.026, .070), (.046, .076), (.062, .070), (.050, .058), (.028, .052), (.010, .060)]), .0042)      # lids
    sheet.both(spline([(.004, .056), (.007, .044), (.016, .038), (.012, .031), (.003, .034)]), .0045)     # nose
    sheet.both(spline([(.004, .026), (.026, .027), (.048, .034), (.060, .044)]), .0045, .4)               # lip, drawn back
    sheet.both(spline([(.022, .046), (.040, .044), (.058, .054)]), .0035, .6)                             # fold of the cheek
    sheet.both(spline([(.094, .080), (.100, .060), (.092, .040), (.100, .022)]), .0045)                   # columns and their hooks
    sheet.both(spline([(.112, .072), (.122, .050), (.112, .034), (.128, .022), (.146, .034), (.140, .050), (.130, .044)]), .0045)
    return sheet.done()


def hollows():
    sheet = Sheet()
    for side in (-1, 1):
        sheet.pen.polygon([sheet.at(side * x, y) for x, y in spline([(.012, .060), (.028, .068), (.046, .073), (.058, .068), (.048, .060), (.028, .055), (.012, .060)])], 255)
        sheet.pen.polygon([sheet.at(side * x, y) for x, y in ((0, .025), (.026, .025), (.050, .032), (.034, .016), (0, .013))], 255)
        for x in (.010, .030):                                                                             # fangs
            sheet.pen.polygon([sheet.at(side * px, y) for px, y in ((x - .005, .027), (x + .005, .028), (x, .015))], 0)
        x, y = sheet.at(side * .038, .064)                                                                 # pupils, lit by the pale steel
        sheet.pen.ellipse((x - 9, y - 9, x + 9, y + 9), 0)
    return sheet.done()


if __name__ == "__main__":
    OUT.parent.mkdir(parents=True, exist_ok=True)
    Image.merge("RGB", (ink(), hollows(), face())).save(OUT)
    OUT.with_suffix(".png.mcmeta").write_text('{ "texture": { "blur": true, "clamp": true } }\n')
