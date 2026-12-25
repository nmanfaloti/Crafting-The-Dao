"""Paints the circle of the Phantom Wall. Needs Pillow, NumPy and the SimSun font."""
import math

import numpy as np
from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

BRICK, SAND, MIST = (230, 126, 96), (255, 214, 186), (206, 192, 255)
ROWS, BRICKS = 5, 20
INNER, ROW_HEIGHT = 1.5, .46


def rune():
    for state, frame, faded, char in (('ink', INK, INK, INK), ('lit', BRICK, MIST, SAND)):
        p = Disc(1.3)
        r, c = UNIT * 1.05, p.middle
        for color, start, step in ((frame, 90, 1), (faded, 270, -1)):
            _, d = p.layer(color)
            for i in range(6):  # Whole bricks on one side, crumbs on the other
                length = 26 if step > 0 else 22 - 3.4 * min(i, 5 - i) * 2
                d.arc((c - r, c - r, c + r, c + r), start + 30 * i, start + 30 * i + length, fill=255, width=22)
        _, d = p.layer(char)
        d.text((c, c), '幻', fill=255, anchor='mm', stroke_width=3, font=ImageFont.truetype(FONT, int(UNIT * .98)))
        p.save(f'rune_phantom_{state}', glow=state == 'lit', whiteness=.3)


def wall():
    """A round wall. On one side its bricks shrink, come loose and turn to mist."""
    rng = np.random.default_rng(8)
    p = Disc(4)
    _, solid = p.layer(BRICK)
    _, loose = p.layer(MIST)
    for row in range(ROWS):
        for i in range(BRICKS):
            middle = 360 / BRICKS * (i + row % 2 / 2)
            lost = max(0, math.cos(math.radians(middle))) ** .8 * (.75 + .25 * row / ROWS)  # From 0 to 1
            if rng.random() < (lost - .45) * 1.1:
                continue
            size = 1 - .55 * lost
            radius = INNER + ROW_HEIGHT * (row + .5) + rng.uniform(-.5, 1) * .3 * lost
            half, high = 360 / BRICKS / 2 * .88 * size, ROW_HEIGHT / 2 * .8 * size
            middle += rng.uniform(-1, 1) * 7 * lost
            corners = [p.at(radius + up * high, middle + side * half * t) for up, side in ((1, 1), (-1, -1))
                       for t in (-1, -.5, 0, .5, 1)]
            (loose if lost > .5 else solid).line(corners + corners[:2], fill=int(255 * (1 - .45 * lost)), width=9,
                                                joint='curve')
    for _ in range(46):  # Dust
        angle, radius = rng.normal(0, 34), rng.uniform(1.3, 3.9)
        x, y = p.at(radius, angle)
        s = rng.uniform(3, 9)
        loose.ellipse((x - s, y - s, x + s, y + s), fill=200)
    p.save('phantom_wall', whiteness=.2)


def brick():
    """One brick of the edge."""
    p = Picture(256, 128)
    _, d = p.layer(BRICK)
    d.rounded_rectangle((26, 26, 230, 102), 10, outline=255, width=12)
    _, d = p.layer(SAND)
    d.line((50, 78, 110, 78), fill=120, width=6)
    d.line((140, 50, 206, 50), fill=120, width=6)
    p.save('phantom_brick', whiteness=.25)


if __name__ == '__main__':
    rune()
    wall()
    brick()
    lines('phantom_lines', ((SAND, 4, 1), (BRICK, 4, 1), (MIST, 3, .8), (MIST, 2, .5)), .3)
    wisps('phantom_wisps', MIST)
