"""Paints the square circle of the Storage. Needs Pillow, NumPy and the SimSun font.

The game draws the grid and the border at the real size of the formation (see StorageCircle).
"""
from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

RED, DEEP_RED, LIGHT_RED, WHITE = (255, 38, 30), (205, 16, 34), (255, 84, 66), (255, 205, 190)
WHITENESS = .22  # low, else the lines turn pink
# The Luo Shu, row by row, without the 5 of its middle: each line makes 15
NUMBERS = '六一八七三二九四'
# North, east, south and west. Earth, the fifth element, is the centre
ELEMENTS = '水木火金'


def save(picture, name, glow=True):
    picture.save(name, glow=glow, whiteness=WHITENESS)


def square(draw, middle, half, width):
    c, h = middle, UNIT * half
    draw.rectangle((c - h, c - h, c + h, c + h), outline=255, width=width)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', RED, WHITE)):
        p = Disc(1.3)
        c = p.middle
        _, d = p.layer(frame)
        square(d, c, .75, 11)
        square(d, c, .62, 5)
        for x in (-1, 1):
            for y in (-1, 1):
                d.line([(c + x * UNIT * .72, c + y * UNIT * .5), (c + x * UNIT * .5, c + y * UNIT * .72)],
                       fill=255, width=5)
        _, d = p.layer(char)
        d.text((c, c), '庫', fill=255, anchor='mm', stroke_width=3, font=ImageFont.truetype(FONT, int(UNIT * .86)))
        save(p, f'rune_storage_{state}', state == 'lit')


def numbers():
    size = 256
    p = Picture(len(NUMBERS) * size, size)
    _, d = p.layer(RED)
    for i, char in enumerate(NUMBERS):
        d.text(((i + .5) * size, size / 2), char, fill=255, anchor='mm', stroke_width=2,
               font=ImageFont.truetype(FONT, 150))
    save(p, 'storage_numbers')


def elements():
    size = int(UNIT * 1.2)
    p = Picture(len(ELEMENTS) * size, size)
    _, d = p.layer(RED)
    for i in range(len(ELEMENTS)):
        x, y = (i + .5) * size, size / 2
        for half, width in ((.42, 8), (.34, 4)):
            h = UNIT * half
            d.line([(x - h, y), (x, y + h), (x + h, y), (x, y - h), (x - h, y), (x, y + h)], fill=255, width=width,
                   joint='curve')
    _, d = p.layer(WHITE)
    for i, char in enumerate(ELEMENTS):
        d.text(((i + .5) * size, size / 2), char, fill=255, anchor='mm', stroke_width=1,
               font=ImageFont.truetype(FONT, int(UNIT * .36)))
    save(p, 'storage_elements')


def coin():
    p = Disc(.4)
    _, d = p.layer(DEEP_RED)
    p.ring(d, .2, 6)
    square(d, p.middle, .075, 5)
    save(p, 'storage_coin')


def beads():
    p = Disc(1.3)
    _, d = p.layer(DEEP_RED)
    p.ring(d, 1.2, 4)
    p.ring(d, 1.1, 3)
    for i in range(24):
        (x, y), r = p.at(1.15, 15 * i), UNIT * (.035 if i % 3 else .065)
        d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    save(p, 'storage_beads')


if __name__ == '__main__':
    rune()
    numbers()
    elements()
    coin()
    beads()
    lines('storage_lines', ((RED, 5, 1), (LIGHT_RED, 3, .8), (RED, 2, .8), (LIGHT_RED, 2, .6)), WHITENESS)
    wisps('storage_wisps', (255, 70, 55))
