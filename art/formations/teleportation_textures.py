"""Paints the circle of the Teleportation and the Void Stone. Needs Pillow, NumPy and the SimSun font.

The ring leaves room for the runes, in the corners of a zone of 5 x 5 blocks.
"""
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from circle_textures import FONT, INK, OUT, UNIT, Disc, lines

VIOLET, SILVER, PALE = (164, 62, 255), (206, 208, 255), (236, 226, 255)
DARK_WHIRL, BRIGHT_WHIRL = (18, 2, 38), (150, 60, 255)
# The 28 lunar mansions, from the east and around the sky
MANSIONS = '角亢氐房心尾箕斗牛女虛危室壁奎婁胃昴畢觜參井鬼柳星張翼軫'
CORNERS = 2.83  # distance of the runes from the centre, in blocks
CORNER_ANGLES = (45, 135, 225, 315)
ROOM = 10.5  # half of the space left for a rune, in degrees
FIRST_MANSION, MANSION_STEP = 18.5, 53 / 6  # seven mansions between two runes
# Distance from the pole and angle of the stars of the Big Dipper, from its handle
STARS = ((1.52, 200), (1.62, 172), (1.5, 146), (1.72, 122), (1.36, 100), (1.62, 66), (2.12, 78))
BIG_STARS = (0, 4, 6)

STONE_COLORS = {'.': (0, 0, 0, 0), 'O': (12, 3, 24, 255), 'k': (30, 9, 54, 255), 'd': (62, 21, 108, 255),
                'v': (112, 42, 184, 255), 'l': (170, 92, 240, 255), 'w': (236, 208, 255, 255)}
STONE = ('................',
         '........OO......',
         '.......OlvO.....',
         '...O..OlwvdO....',
         '..OlO.OlvvdO.O..',
         '..OvdOOlvddOOlO.',
         '..OvdOlwvdkOlvO.',
         '..OvdOlvvdkOvdO.',
         '...OdOlvddkOvkO.',
         '...OdOvvdkkOdkO.',
         '..OOkOvddkkOkO..',
         '.OvdkOvdkkkOkOO.',
         '.OdkkkOdkkOkkdO.',
         '..OkkkOkkkOkkO..',
         '...OOOOOOOOOO...',
         '................')


def rune():
    """A ring with four breaks, like a seal that opens."""
    for state, frame, char in (('ink', INK, INK), ('lit', VIOLET, PALE)):
        p = Disc(1)
        _, d = p.layer(frame)
        p.ring(d, .72, 10)
        p.ring(d, .63, 4)
        for angle in CORNER_ANGLES:
            d.line([p.at(.60, angle), p.at(.80, angle)], fill=0, width=26)
            for side in (-7, 7):
                d.line([p.at(.58, angle + side), p.at(.84, angle + side)], fill=255, width=7)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '遁', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .74)))
        p.save(f'rune_teleportation_{state}', glow=state == 'lit', whiteness=.3)


def turned(char, size, degrees):
    """A character whose top points away from the centre of the circle."""
    tile = Image.new('L', (size * 2, size * 2))
    ImageDraw.Draw(tile).text((size, size), char, fill=255, anchor='mm', stroke_width=1,
                              font=ImageFont.truetype(FONT, size))
    return tile.rotate(degrees - 90, Image.BICUBIC)


def mansions():
    p = Disc(CORNERS + .62)
    _, d = p.layer(VIOLET)
    for offset, width in ((-.36, 5), (.34, 9), (.44, 4)):
        p.ring(d, CORNERS + offset, width)
    outside = UNIT * (CORNERS + .7)
    for angle in CORNER_ANGLES:
        d.pieslice([p.middle - outside] * 2 + [p.middle + outside] * 2, angle - ROOM, angle + ROOM, fill=0)
    angles = [corner + FIRST_MANSION + MANSION_STEP * i for corner in CORNER_ANGLES for i in range(7)]
    for angle in angles:
        for side in (-MANSION_STEP / 2, MANSION_STEP / 2):
            for start, end in ((-.36, -.22), (.2, .34)):
                d.line([p.at(CORNERS + start, angle + side), p.at(CORNERS + end, angle + side)], fill=255, width=5)
    image, _ = p.layer(SILVER)
    size = 66
    for char, angle in zip(MANSIONS, angles):
        x, y = p.at(CORNERS, 90 - angle)
        tile = turned(char, size, 90 - angle)
        image.paste(255, (int(x - size), int(y - size)), tile)
    p.save('teleportation_mansions', whiteness=.3)


def stars():
    p = Disc(CORNERS - .3)
    _, d = p.layer(VIOLET)
    p.ring(d, 2.3, 4)
    p.ring(d, 1.12, 5)
    for i in range(72):
        d.line([p.at(2.3, 5 * i), p.at(2.3 - (.07 if i % 6 else .14), 5 * i)], fill=255, width=4)
    _, d = p.layer(SILVER)
    points = [p.at(*star) for star in STARS]
    d.line(points + [points[3]], fill=255, width=5)  # The bowl is closed
    for i, (x, y) in enumerate(points):
        far = UNIT * (.17 if i in BIG_STARS else .13)
        near, gap = far * .2, far * .75
        d.ellipse((x - gap, y - gap, x + gap, y + gap), fill=0)
        d.polygon([(x, y - far), (x + near, y - near), (x + far, y), (x + near, y + near),
                   (x, y + far), (x - near, y + near), (x - far, y), (x - near, y - near)], fill=255)
    p.save('teleportation_stars', whiteness=.5)


def whirl():
    size = 512
    y, x = (np.mgrid[0:size, 0:size] + .5) / size * 2 - 1
    distance, angle = np.hypot(x, y), np.arctan2(y, x)
    light = np.zeros((size, size))
    random = np.random.default_rng(8)
    for arms, strength in ((3, .5), (5, .3), (8, .2)):
        wave = np.sin(arms * angle + 5.2 * arms / 3 * np.log(distance + .06) + random.uniform(0, 6))
        light += strength * (.5 + .5 * wave) ** 2.2
    light = np.clip(light, 0, 1)[..., None]
    color = np.array(DARK_WHIRL) * (1 - light) + np.array(BRIGHT_WHIRL) * light
    edges = np.clip((1 - distance) / .3, 0, 1) ** 1.3 * np.clip((distance - .1) / .2, 0, 1)
    alpha = edges[..., None] * (.72 + .28 * light) * 255
    picture = np.concatenate([color, alpha], axis=2).clip(0, 255).astype(np.uint8)
    Image.fromarray(picture).save(os.path.join(OUT, 'teleportation_whirl.png'))


def stone():
    image = Image.new('RGBA', (16, 16))
    image.putdata([STONE_COLORS[pixel] for row in STONE for pixel in row])
    image.save(os.path.join(OUT, '..', '..', 'item', 'void_stone.png'))


if __name__ == '__main__':
    rune()
    mansions()
    stars()
    whirl()
    lines('teleportation_lines', ((VIOLET, 5, 1), (SILVER, 3, 1), (VIOLET, 3, .9), (PALE, 2, .5)), .3)
    stone()
