"""Paints the circle of the River of Time. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import Image, ImageDraw, ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

TEAL, FOAM, PALE = (20, 214, 206), (150, 255, 236), (232, 255, 250)
HOURS = '子丑寅卯辰巳午未申酉戌亥'  # The twelve double hours, the first one being midnight


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', TEAL, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for depth, width in ((.1, 10), (.05, 5)):  # Two waves around the character
            shift = 0 if width == 10 else 22.5
            d.line([p.at(1.04 + depth * math.sin(math.radians(8 * a + shift * 8)), a) for a in range(0, 363, 3)],
                   fill=255, width=width, joint='curve')
        p.ring(d, .84, 6)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '時', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_river_{state}', glow=state == 'lit', whiteness=.3)


def dial():
    p = Disc(2.9)
    _, d = p.layer(TEAL)
    p.ring(d, 2.72, 9)
    p.ring(d, 2.1, 5)
    for i in range(96):  # Eighths of a double hour, and its middle
        a = 360 / 96 * i
        d.line([p.at(2.72, a), p.at(2.56 if i % 8 == 4 else 2.64, a)], fill=255, width=7 if i % 8 == 4 else 4)
    image, _ = p.layer(FOAM)
    font = ImageFont.truetype(FONT, 72)
    for i, hour in enumerate(HOURS):
        char = Image.new('L', (110, 110))
        ImageDraw.Draw(char).text((55, 55), hour, fill=255, anchor='mm', stroke_width=1, font=font)
        char = char.rotate(-30 * i, Image.BICUBIC)
        x, y = p.at(2.37, 90 - 30 * i)
        image.paste(255, (int(x) - 55, int(y) - 55), char)
    p.save('river_dial', whiteness=.3)


def hands():
    """The short hand, then the long one, pointing to the right."""
    width, height = 1024, 128
    p = Picture(width, height * 2)
    _, d = p.layer(TEAL)
    d.polygon([(30, 64), (640, 30), (990, 64), (640, 98)], outline=255, width=9)
    _, d = p.layer(FOAM)
    d.polygon([(30, 192), (840, 176), (1000, 192), (840, 208)], fill=255)
    d.ellipse((560, 172, 600, 212), outline=255, width=7)
    p.save('river_hands', whiteness=.3)


if __name__ == '__main__':
    rune()
    dial()
    hands()
    lines('river_lines', ((TEAL, 5, 1), (FOAM, 3, .9), (TEAL, 2, .8), (PALE, 2, .5)), .3)
    wisps('river_wisps', TEAL)
