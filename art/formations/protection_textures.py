"""Paints the circle and the links of the Great Sect Protection. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageDraw, ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

GOLD, TEAL, PALE = (255, 204, 92), (64, 206, 196), (255, 248, 220)


def hexagon(p, x, y, radius):
    """Positions in blocks from the centre, a point of the hexagon to the north."""
    return [(p.middle + UNIT * (x + radius * math.cos(math.radians(60 * i + 30))),
             p.middle + UNIT * (y + radius * math.sin(math.radians(60 * i + 30)))) for i in range(6)]


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', GOLD, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for r, width in ((1.2, 10), (1.04, 5)):
            d.polygon(hexagon(p, 0, 0, r), outline=255, width=width)
        for i in range(6):
            d.line([p.at(1.2, 60 * i + 30), p.at(1.04, 60 * i + 30)], fill=255, width=8)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '護', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_protection_{state}', glow=state == 'lit', whiteness=.4)


def shell():
    """The plates of a tortoise shell, with a small one in each."""
    p = Disc(2.4)
    size = .52
    plates, d = p.layer(TEAL)
    inner, d2 = p.layer(GOLD)
    for row in range(-4, 5):
        for column in range(-4, 5):
            x, y = size * math.sqrt(3) * (column + row % 2 / 2), size * 1.5 * row
            if math.hypot(x, y) < 2.25:
                d.polygon(hexagon(p, x, y, size), outline=255, width=6)
                d2.polygon(hexagon(p, x, y, size * .55), outline=255, width=4)
    for image in (plates, inner):  # Cut by two circles, with room for the central rune
        d, c = ImageDraw.Draw(image), p.middle
        d.ellipse((c - UNIT, c - UNIT, c + UNIT, c + UNIT), fill=0)
        width = int(UNIT * 1.5)
        r = UNIT * 2.15 + width
        d.ellipse((c - r, c - r, c + r, c + r), outline=0, width=width)
    _, d = p.layer(GOLD)
    p.ring(d, 2.17, 8)
    p.ring(d, 1.02, 6)
    p.save('protection_shell', whiteness=.35)


def shield():
    p = Picture(512, 512)
    _, d = p.layer(GOLD)
    outline = [(256, 50), (420, 110), (404, 300), (256, 462), (108, 300), (92, 110)]
    d.line(outline + outline[:2], fill=255, width=16, joint='curve')
    _, d = p.layer(TEAL)
    small = [(256 + (x - 256) * .72, 250 + (y - 250) * .72) for x, y in outline]
    d.line(small + small[:2], fill=255, width=8, joint='curve')
    d.line([(256, 130), (256, 390)], fill=255, width=8)
    d.line([(160, 215), (352, 215)], fill=255, width=8)
    p.save('protection_shield', whiteness=.35)


def link():
    """Beads of light on a thread, going to the right."""
    p = Picture(1024, 128)
    _, d = p.layer(GOLD)
    d.rectangle((0, 60, 1024, 68), fill=170)
    _, d = p.layer(PALE)
    for x in range(128, 1024, 256):
        d.polygon([(x + 60, 64), (x, 42), (x - 90, 64), (x, 86)], fill=255)
    p.save('protection_link', wrap=True, whiteness=.4)


if __name__ == '__main__':
    rune()
    shell()
    shield()
    link()
    lines('protection_lines', ((GOLD, 5, 1), (TEAL, 3, 1), (PALE, 2, .8), (TEAL, 2, .5)), .4)
    wisps('protection_wisps', GOLD)
