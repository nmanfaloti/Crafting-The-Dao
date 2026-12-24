"""Paints the circle of the Five Elements Prison. Needs Pillow, NumPy and the SimSun font."""
from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines

IRON, GOLD, PALE = (150, 176, 206), (240, 190, 88), (234, 242, 255)
# In the order in which each one feeds the next
ELEMENTS = (('木', (110, 232, 120)), ('火', (255, 110, 64)), ('土', (226, 178, 90)), ('金', (238, 240, 250)),
            ('水', (84, 164, 255)))


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', IRON, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        c, r = p.middle, UNIT * .98
        for size, width in ((1, 10), (.84, 5)):
            d.rectangle((c - r * size, c - r * size, c + r * size, c + r * size), outline=255, width=width)
        for k in (-.56, -.28, 0, .28, .56):  # Bars between the two squares
            for a, b in ((-1, -.84), (.84, 1)):
                d.line([(c + r * k, c + r * a), (c + r * k, c + r * b)], fill=255, width=7)
                d.line([(c + r * a, c + r * k), (c + r * b, c + r * k)], fill=255, width=7)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '牢', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_prison_{state}', glow=state == 'lit', whiteness=.3)


def elements():
    size = 256
    p = Picture(size * len(ELEMENTS), size)
    for i, (char, color) in enumerate(ELEMENTS):
        middle = size * (i + .5), size / 2
        _, d = p.layer(color)
        for r, width in ((104, 9), (88, 4)):
            d.ellipse((middle[0] - r, middle[1] - r, middle[0] + r, middle[1] + r), outline=255, width=width)
        d.text(middle, char, fill=255, anchor='mm', stroke_width=2, font=ImageFont.truetype(FONT, 116))
    p.save('prison_elements', whiteness=.35)


def chain():
    """Four links, two seen from the front and two from the side."""
    p = Picture(1024, 256)
    _, d = p.layer(IRON)
    for i in range(2):
        d.rounded_rectangle((512 * i + 20, 70, 512 * i + 300, 186), 58, outline=255, width=26)
        d.rounded_rectangle((512 * i + 252, 114, 512 * i + 532, 142), 14, fill=255)
    d.rounded_rectangle((-260, 114, 20, 142), 14, fill=255)
    p.save('prison_chain', wrap=True, whiteness=.35)


def bars():
    """A part of the walls: bars between rails."""
    size = 1024
    p = Picture(size, size)
    _, d = p.layer(IRON)
    for i in range(4):
        x = size * (i + .5) / 4
        d.rectangle((x - 9, 0, x + 9, size), fill=255)
    _, d = p.layer(GOLD)
    for y in (60, 512, 964):
        d.rectangle((0, y - 6, size, y + 6), fill=255)
        for i in range(4):
            x = size * (i + .5) / 4
            d.polygon([(x - 34, y), (x, y - 34), (x + 34, y), (x, y + 34)], fill=255)
    p.save('prison_bars', wrap=True, whiteness=.25)


if __name__ == '__main__':
    rune()
    elements()
    chain()
    bars()
    lines('prison_lines', ((IRON, 5, 1), (GOLD, 4, 1), (PALE, 2, .8), (PALE, 2, .5)), .35)
