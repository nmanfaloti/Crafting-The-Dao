"""Paints what the formations show while they are merged. Needs Pillow, NumPy and the SimSun font."""
import math

import numpy as np
from PIL import Image, ImageFont

import circle_textures
from circle_textures import FONT, UNIT, Disc, Picture

WHITE, GOLD, VIOLET, BLUE = (240, 244, 255), (255, 214, 130), (176, 132, 255), (120, 190, 255)
NIGHT, EMBER = (112, 72, 214), (255, 150, 220)


def strand():
    """One of the two strands of the ribbon, white to take a colour. It goes on from one end to the other."""
    w, h = 1024, 256
    p = Picture(w, h)
    _, d = p.layer(WHITE)
    for shift, width, high in ((0, 15, 74), (.16, 5, 88), (-.16, 5, 60)):
        d.line([(x, h / 2 - high * math.sin(math.tau * x / w + shift)) for x in range(-40, w + 41, 8)],
               fill=255, width=width, joint='curve')
    for i in range(8):  # Small knots along it
        x = (i + .5) * w / 8
        y = h / 2 - 74 * math.sin(math.tau * x / w)
        d.polygon([(x - 15, y), (x, y - 15), (x + 15, y), (x, y + 15)], fill=255)
    p.save('fusion_strand', wrap=True, whiteness=.4)


def seal():
    """The frame of all the seals, white to take a colour: two rings held together by eight clasps."""
    p = Disc(1.75)
    _, d = p.layer(WHITE)
    for radius, width in ((1.32, 10), (1.22, 4), (.98, 7)):
        p.ring(d, radius, width)
    for i in range(8):
        a = 45 * i
        d.polygon([p.at(1.45, a), p.at(1.27, a - 6), p.at(1.13, a), p.at(1.27, a + 6)], fill=255)
        for side in (-1, 1):
            d.line([p.at(1.22, a + side * 11), p.at(1.08, a + side * 16), p.at(.98, a + side * 11)], fill=255, width=5)
    p.save('fusion_seal', whiteness=.4)


def name(file, chars, color):
    """What is written in the middle of a seal."""
    p = Disc(.95)
    _, d = p.layer(color)
    size = int(UNIT * .74)
    for i, char in enumerate(chars):
        d.text((p.middle, p.middle + (i - .5) * size * .98), char, fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, size))
    p.save(file, whiteness=.6)


def crooked(rng, start, end, spread, steps):
    """The points of a lightning between two places."""
    points = [np.array(start, float), np.array(end, float)]
    for _ in range(steps):
        longer = [points[0]]
        for a, b in zip(points, points[1:]):
            side = np.array((-(b - a)[1], (b - a)[0]))
            longer += [(a + b) / 2 + side * rng.uniform(-spread, spread), b]
        points = longer
    return [tuple(point) for point in points]


def judgement_sword():
    """The giant sword, its point down."""
    w, h, c = 512, 2048, 256
    rng = np.random.default_rng(12)
    p = Picture(w, h)
    _, d = p.layer(NIGHT)  # Body of the blade
    d.polygon([(c - 62, 560), (c + 62, 560), (c + 52, 1700), (c, 1980), (c - 52, 1700)], fill=105)
    _, d = p.layer(BLUE)
    d.line([(c - 66, 560), (c - 54, 1700), (c, 1990), (c + 54, 1700), (c + 66, 560)], fill=255, width=13, joint='curve')
    d.line([(c - 30, 600), (c - 24, 1660), (c, 1800), (c + 24, 1660), (c + 30, 600)], fill=150, width=5, joint='curve')
    _, d = p.layer(GOLD)
    # Guard: two wings of cloud, and an eye of thunder
    for s in (-1, 1):
        d.line([(c, 500), (c + s * 90, 470), (c + s * 170, 500), (c + s * 215, 570), (c + s * 190, 620),
                (c + s * 150, 596), (c + s * 160, 560)], fill=255, width=20, joint='curve')
        d.line([(c, 560), (c + s * 80, 545), (c + s * 128, 580)], fill=255, width=13, joint='curve')
    d.ellipse((c - 46, 480, c + 46, 572), outline=255, width=12)
    d.rectangle((c - 20, 190, c + 20, 480), outline=255, width=9)
    for y in range(220, 470, 42):
        d.line((c - 20, y + 20, c + 20, y), fill=255, width=9)
    d.ellipse((c - 48, 96, c + 48, 192), outline=255, width=14)
    d.polygon([(c, 116), (c + 20, 144), (c, 172), (c - 20, 144)], fill=255)
    _, d = p.layer(WHITE)
    d.ellipse((c - 18, 508, c + 18, 544), fill=255)
    d.line(crooked(rng, (c, 580), (c, 1900), .09, 5), fill=255, width=9, joint='curve')
    for y in range(660, 1700, 130):  # Lightnings that come out of it
        s = 1 if y // 130 % 2 else -1
        d.line(crooked(rng, (c, y), (c + s * rng.uniform(100, 190), y + rng.uniform(70, 170)), .25, 3), fill=190, width=5)
    p.save('judgement_sword', whiteness=.6)


def judgement_mark():
    """Where it is going to fall: eight blades point to the middle."""
    p = Disc(4.1)
    _, d = p.layer(VIOLET)
    p.ring(d, 3.8, 10)
    p.ring(d, 3.62, 4)
    p.ring(d, 1.3, 7)
    for i in range(24):
        d.line([p.at(3.62, 15 * i), p.at(3.44, 15 * i)], fill=255, width=6)
    _, d = p.layer(GOLD)
    for i in range(8):
        a = 45 * i
        d.line([p.at(3.2, a - 2.2), p.at(1.9, a - 3.6), p.at(1.42, a), p.at(1.9, a + 3.6), p.at(3.2, a + 2.2)],
               fill=255, width=8, joint='curve')
        d.line([p.at(3.02, a - 7), p.at(3.02, a + 7)], fill=255, width=10)
        d.line([p.at(3.2, a), p.at(3.42, a)], fill=255, width=9)
    _, d = p.layer(WHITE)
    for turn in range(0, 360, 90):
        d.line([p.at(1.05, turn), p.at(.3, turn + 45), p.at(1.05, turn + 90)], fill=255, width=6)
    p.save('judgement_mark', whiteness=.35)


def judgement_shock():
    """Lightning running on the ground from the planted sword."""
    rng = np.random.default_rng(5)
    p = Disc(4)
    _, d = p.layer(BLUE)
    for i in range(13):
        a = 360 / 13 * i + rng.uniform(-9, 9)
        far = rng.uniform(2.5, 3.8)
        path = crooked(rng, p.at(.25, a), p.at(far, a), .2, 4)
        for j, (one, two) in enumerate(zip(path, path[1:])):
            d.line([one, two], fill=255, width=max(3, int(13 * (1 - j / len(path)))))
        for k in (5, 9):
            b = a + rng.choice((-1, 1)) * rng.uniform(14, 26)
            d.line(crooked(rng, path[k], p.at(far * (.5 + k / 22), b), .2, 3), fill=170, width=4)
    p.save('judgement_shock', whiteness=.6)


def judgement_cloud():
    """A puff of storm cloud, made of large pixels, lit from below. White to take a colour."""
    w, h = 96, 48
    rng = np.random.default_rng(6)
    y, x = np.mgrid[0:h, 0:w]
    thick, light = np.zeros((h, w)), np.zeros((h, w))
    for _ in range(46):
        r = rng.uniform(5, 11)
        cx = np.clip(rng.normal(w / 2, 17), r + 2, w - r - 2)
        cy = rng.uniform(17, 30) + abs(cx - w / 2) * .1
        puff = np.clip(1 - ((x - cx) ** 2 + ((y - cy) * 1.3) ** 2) / r ** 2, 0, 1)
        thick, light = np.maximum(thick, puff), np.maximum(light, puff * np.clip((y - cy) / r + .55, 0, 1))
    shade = 70 + 185 * np.round(light * 6) / 6
    alpha = np.round(np.clip(thick * 1.7, 0, 1) * 5) / 5 * 235
    Image.fromarray(np.dstack([shade, shade, shade, alpha]).astype(np.uint8)).resize((w * 4, h * 4), Image.NEAREST).save(
        f'{circle_textures.OUT}/judgement_cloud.png')


def star_pull():
    """The ground under the Black Star: arms that wind towards the middle."""
    p = Disc(5)
    for color, turn, width in ((NIGHT, 0, 20), (VIOLET, 20, 9), (EMBER, 32, 4)):
        _, d = p.layer(color)
        for arm in range(6):
            points = [p.at(.7 + 4.2 * t, arm * 60 + turn + 200 * (1 - t) ** 1.6) for t in np.linspace(0, 1, 60)]
            for j, (one, two) in enumerate(zip(points, points[1:])):
                d.line([one, two], fill=int(255 * math.sin(math.pi * (j + 1) / 61) ** .6), width=width)
    p.save('star_pull', whiteness=.25)


def star_disc():
    """The disc of light around the Black Star. Its middle is empty."""
    p = Disc(2.8)
    rng = np.random.default_rng(3)
    for color, inner, outer, count in ((NIGHT, 1.5, 2.5, 60), (VIOLET, 1.25, 2.2, 60), (EMBER, 1.12, 1.7, 45), (GOLD, 1.06, 1.3, 24)):
        _, d = p.layer(color)
        for _ in range(count):
            r = UNIT * rng.uniform(inner, outer)
            a, long = rng.uniform(0, 360), rng.uniform(30, 120)
            d.arc((p.middle - r, p.middle - r, p.middle + r, p.middle + r), a, a + long, fill=int(rng.uniform(90, 255)),
                  width=int(rng.uniform(3, 11)))
    p.save('star_disc', whiteness=.3)


if __name__ == '__main__':
    strand()
    seal()
    name('fusion_judgement', '雷劍', GOLD)
    name('fusion_black_star', '天壓', EMBER)
    judgement_sword()
    judgement_mark()
    judgement_shock()
    judgement_cloud()
    star_pull()
    star_disc()
