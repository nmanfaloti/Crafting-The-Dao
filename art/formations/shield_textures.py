"""Paints the great circle and the dome of the Celestial Shield. Needs Pillow, NumPy and the SimSun font.

The game draws the lines of the circle at the real size of the formation (see CelestialShieldCircle). The pictures of
the dome show it from above: its top in the middle, the ground at the edge (see FormationDome).
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

from circle_textures import FONT, GOLD, INK, OUT, UNIT, Disc, Picture, lines, wisps

AZURE, WHITE, GLASS = (96, 176, 255), (228, 242, 255), (52, 128, 242)
# East, south, west and north: dragon, bird, tiger and turtle
GUARDIANS = '龍雀虎武'
# "Heavenly thunder does not enter, golden light protects the body"
DOME_TEXT = '天雷不侵金光護體' * 4
SHARDS = 70


def polygon(middle, radius, sides, offset=0):
    points = [(middle[0] + UNIT * radius * math.cos(math.radians(offset + 360 * k / sides)),
               middle[1] - UNIT * radius * math.sin(math.radians(offset + 360 * k / sides))) for k in range(sides)]
    return points + points[:2]


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', GOLD, WHITE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        d.line(polygon((p.middle, p.middle), .98, 6), fill=255, width=11, joint='curve')
        d.line(polygon((p.middle, p.middle), .85, 6), fill=255, width=5, joint='curve')
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '盾', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .95)))
        p.save(f'rune_shield_{state}', glow=state == 'lit')


def meander():
    """Eight thunder spirals, 0.32 block each, in the middle of a strip 0.72 block wide."""
    cell, height = 64, 144
    p = Picture(8 * cell, height)
    _, d = p.layer(WHITE)
    spiral = [(-.42, 1), (-.42, -1), (.36, -1), (.36, .55), (-.14, .55), (-.14, -.42), (.12, -.42)]
    for i in range(8):
        at = lambda a, b: ((i + .5 + a) * cell, height / 2 + b * 38)
        d.line([at(*point) for point in spiral], fill=255, width=7, joint='curve')
        d.line([at(-.42, 1), at(.58, 1)], fill=255, width=7)
    p.save('shield_meander', wrap=True)


def guardians():
    size = int(UNIT * 1.2)
    p = Picture(4 * size, size)
    _, d = p.layer(GOLD)
    for i in range(4):
        for radius, width in ((.4, 8), (.32, 4)):
            r, x = UNIT * radius, (i + .5) * size
            d.ellipse((x - r, size / 2 - r, x + r, size / 2 + r), outline=255, width=width)
    _, d = p.layer(WHITE)
    for i, char in enumerate(GUARDIANS):
        d.text(((i + .5) * size, size / 2), char, fill=255, anchor='mm', stroke_width=1,
               font=ImageFont.truetype(FONT, 74))
    p.save('shield_guardians')


def shell():
    p = Disc(2.8)
    plates = [p.at(1.76, 60 * k + 30) for k in range(6)]
    _, d = p.layer(AZURE)
    p.ring(d, 2.62, 8)
    p.ring(d, 2.52, 4)
    for plate in plates:
        d.line(polygon(plate, .94, 6), fill=255, width=8, joint='curve')
        d.line(polygon(plate, .72, 6), fill=150, width=4, joint='curve')
    _, d = p.layer(GOLD)
    for plate in plates:
        for end in polygon(plate, .3, 3, 90)[:3]:
            d.line([plate, end], fill=255, width=6)
    p.save('shield_shell')


def ticks():
    p = Disc(1.3)
    _, d = p.layer(GOLD)
    for k in range(24):
        d.line([p.at(1, 15 * k), p.at(1.09 if k % 2 else 1.17, 15 * k)], fill=255, width=6)
    p.save('shield_ticks')


# DOME

SIZE = 2048
MIDDLE, RADIUS = SIZE / 2, SIZE / 2 - 4


def plates():
    """Hexagons all over the dome, except on its seal and on its band."""
    image = Image.new('L', (SIZE, SIZE))
    d, side = ImageDraw.Draw(image), 92
    for i in range(-20, 21):
        for j in range(-20, 21):
            x, y = MIDDLE + i * 1.5 * side, MIDDLE + (j + i % 2 / 2) * side * math.sqrt(3)
            d.line([(x + side * math.cos(k * math.pi / 3), y + side * math.sin(k * math.pi / 3)) for k in range(7)],
                   fill=255, width=5)
    descent = distance(*np.mgrid[0:SIZE, 0:SIZE][::-1], MIDDLE, MIDDLE) / RADIUS
    return np.asarray(image) / 255 * (descent < .8) * np.clip((descent - .2) / .03, 0, 1)


def seal():
    """The shield character at the top, eight ribs, and a band of characters near the ground."""
    image = Image.new('L', (SIZE, SIZE))
    d = ImageDraw.Draw(image)
    for radius, width in ((.185, 8), (.165, 4), (.8, 8), (.82, 4), (.945, 4), (.965, 9)):
        r = radius * RADIUS
        d.ellipse((MIDDLE - r, MIDDLE - r, MIDDLE + r, MIDDLE + r), outline=255, width=width)
    for k in range(8):
        a = (k + .5) * math.pi / 4
        d.line([(MIDDLE + r * RADIUS * math.cos(a), MIDDLE + r * RADIUS * math.sin(a)) for r in (.185, .8)],
               fill=170, width=7)
    d.text((MIDDLE, MIDDLE), '盾', fill=255, anchor='mm', stroke_width=3, font=ImageFont.truetype(FONT, 230))
    for k, char in enumerate(DOME_TEXT):
        a = 2 * math.pi * k / len(DOME_TEXT)
        glyph = Image.new('L', (170, 170))
        ImageDraw.Draw(glyph).text((85, 85), char, fill=255, anchor='mm', stroke_width=2,
                                   font=ImageFont.truetype(FONT, 112))
        glyph = glyph.rotate(-math.degrees(a) - 90, Image.BICUBIC)  # feet towards the ground
        image.paste(255, (int(MIDDLE + .882 * RADIUS * math.cos(a) - 85),
                          int(MIDDLE + .882 * RADIUS * math.sin(a) - 85)), glyph)
    return np.asarray(image) / 255


def distance(x, y, x0, y0):
    return np.hypot(x - x0, y - y0)


def shards():
    """The cracks, and for each pixel when its shard falls, from 0 to 1."""
    rng = np.random.default_rng(4)
    r, a = np.sqrt(rng.random(SHARDS)) * RADIUS, rng.random(SHARDS) * 2 * math.pi
    y, x = np.mgrid[0:SIZE, 0:SIZE]
    x, y = x + 14 * np.sin(y / 41) + 7 * np.sin(y / 13), y + 14 * np.sin(x / 37) + 7 * np.sin(x / 15)
    nearest, second = np.full((SIZE, SIZE), 1e9), np.full((SIZE, SIZE), 1e9)
    shard = np.zeros((SIZE, SIZE), int)
    for k in range(SHARDS):
        d = distance(x, y, MIDDLE + r[k] * math.cos(a[k]), MIDDLE + r[k] * math.sin(a[k]))
        closer = d < nearest
        second = np.where(closer, nearest, np.minimum(second, d))
        shard, nearest = np.where(closer, k, shard), np.where(closer, d, nearest)
    return np.clip(1 - (second - nearest) / 9, 0, 1), (rng.permutation(SHARDS) / SHARDS)[shard]


def shrink(values, size, halo=0.):
    image = Image.fromarray((values * 255).astype(np.uint8)).resize((size, size), Image.LANCZOS)
    result = np.asarray(image) / 255
    if halo:
        blur = sum(np.asarray(image.filter(ImageFilter.GaussianBlur(r * size / 1024))) / 255 for r in (4, 11))
        result = np.clip(np.maximum(result, blur * halo), 0, 1)
    return result


def save_light(name, alpha, color):
    rgb = np.ones((*alpha.shape, 3)) * color
    Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)).save(f'{OUT}/{name}.png')


def dome():
    plate_lines, seal_lines = plates(), seal()
    save_light('dome_plates', shrink(plate_lines, 1024, .5), (150, 212, 255))
    save_light('dome_seal', shrink(seal_lines, 1024, .6), (165, 218, 255))
    blend = np.linspace(0, 1, 32)[:, None, None]
    rgb = np.repeat(np.array(GLASS) * (1 - blend) + np.array(WHITE) * blend, 4, 1)
    save_light('dome_glass', np.ones((32, 4)), rgb)
    # Eight moments: three with growing cracks, then the shards fall
    cracks, falls = shards()
    size = 512
    y, x = np.mgrid[0:size, 0:size]
    descent = distance(x, y, size / 2, size / 2) / (size / 2)
    crack, pattern = shrink(cracks, size, .9), np.maximum(shrink(plate_lines, size) * .3, shrink(seal_lines, size) * .4)
    falls = np.asarray(Image.fromarray(falls).resize((size, size), Image.NEAREST))
    moments = []
    for grown, fallen in ((.4, 0), (.75, 0), (1.1, 0), (1.1, .15), (1.1, .35), (1.1, .55), (1.1, .75), (1.1, .9)):
        light = np.maximum(pattern, crack * (descent < grown))
        alpha = np.clip(.28 + light, 0, 1) * (falls >= fallen)
        rgb = np.array(GLASS) * (1 - light[..., None]) + np.array(WHITE) * light[..., None]
        moments.append(np.dstack([rgb, alpha * 255]))
    sheet = np.vstack([np.hstack(moments[:4]), np.hstack(moments[4:])])
    Image.fromarray(sheet.clip(0, 255).astype(np.uint8)).save(f'{OUT}/dome_breaking.png')


if __name__ == '__main__':
    rune()
    meander()
    guardians()
    shell()
    ticks()
    lines('shield_lines', ((WHITE, 5, 1), (AZURE, 4, 1), (WHITE, 2, .8), (AZURE, 2, .8)))
    wisps('shield_wisps', (140, 200, 255))
    dome()
