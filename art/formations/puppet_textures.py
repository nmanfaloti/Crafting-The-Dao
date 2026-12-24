"""Paints the circle of the Puppet Army. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

COPPER, JADE, PALE = (255, 146, 84), (75, 227, 171), (236, 255, 247)
KNOTS, TEETH = 16, 32


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', COPPER, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        p.ring(d, 1.0, 10)
        p.ring(d, .86, 5)
        for a in range(0, 360, 30):  # The teeth of a small cogwheel
            d.polygon([p.at(1.02, a - 7), p.at(1.16, a - 5), p.at(1.16, a + 5), p.at(1.02, a + 7)], fill=255)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '傀', fill=255, anchor='mm', stroke_width=2,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_puppet_{state}', glow=state == 'lit', whiteness=.4)


def threads():
    """Threads crossing each other, as between the fingers of a puppeteer."""
    p = Disc(2.4)
    _, d = p.layer(JADE)
    for i in range(KNOTS):
        for step in (5, 6):
            d.line([p.at(2.25, 360 / KNOTS * i), p.at(2.25, 360 / KNOTS * (i + step))], fill=255, width=4)
    d.ellipse((*(p.middle - UNIT * 1.05,) * 2, *(p.middle + UNIT * 1.05,) * 2), fill=0)  # Room for the central rune
    p.ring(d, 1.08, 6)
    _, d = p.layer(COPPER)
    p.ring(d, 2.25, 9)
    for i in range(KNOTS):
        x, y = p.at(2.25, 360 / KNOTS * i)
        r = 13 if i % 2 else 22
        d.ellipse((x - r, y - r, x + r, y + r), fill=255)
        if i % 2 == 0:
            d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=0)
    p.save('puppet_threads', whiteness=.35)


def gear():
    p = Disc(2.4)
    _, d = p.layer(COPPER)
    points = []
    for i in range(TEETH):
        a = 360 / TEETH * i
        points += [p.at(2.02, a - 4.2), p.at(2.24, a - 2.6), p.at(2.24, a + 2.6), p.at(2.02, a + 4.2)]
    d.line(points + points[:2], fill=255, width=8, joint='curve')
    p.ring(d, 1.86, 5)
    p.save('puppet_gear', whiteness=.35)


def seal():
    """A warrior seen from the front, in a ring."""
    p = Picture(512, 512)
    m = 256
    _, d = p.layer(COPPER)
    for r, width in ((238, 12), (214, 5)):
        d.ellipse((m - r, m - r, m + r, m + r), outline=255, width=width)
    for i in range(24):
        x, y = math.cos(math.radians(15 * i)), math.sin(math.radians(15 * i))
        d.line([(m + 216 * x, m + 216 * y), (m + 232 * x, m + 232 * y)], fill=255, width=6)
    _, d = p.layer(JADE)

    def draw(*points):
        d.line(points, fill=255, width=9, joint='curve')

    draw((210, 150), (214, 118), (238, 96), (256, 90), (274, 96), (298, 118), (302, 150), (210, 150))  # Helmet
    draw((256, 90), (256, 64))
    draw((256, 66), (284, 54), (300, 72))
    draw((240, 196), (272, 196))
    for s in (-1, 1):  # Each side, from the face to the foot
        for part in (((46, 150), (48, 190), (30, 206)), ((34, 172), (12, 176)),
                     ((34, 212), (92, 214), (104, 262), (62, 268), (56, 222)), ((62, 238), (98, 238)),
                     ((98, 266), (96, 322), (70, 322), (66, 270)), ((54, 300), (66, 372), (18, 372)),
                     ((56, 376), (54, 430), (14, 430), (12, 376))):
            draw(*((m + s * x, y) for x, y in part))
    draw((200, 300), (312, 300))
    draw((200, 314), (312, 314))
    d.ellipse((230, 232, 282, 284), outline=255, width=9)
    d.ellipse((247, 249, 265, 267), fill=255)
    draw((240, 318), (240, 392), (272, 392), (272, 318))
    draw((172, 130), (172, 430))  # Halberd
    draw((172, 128), (158, 104), (172, 66), (186, 104), (172, 128))
    draw((166, 122), (136, 112), (126, 140), (134, 168), (166, 158))
    p.save('puppet_seal', whiteness=.35)


if __name__ == '__main__':
    rune()
    threads()
    gear()
    seal()
    lines('puppet_lines', ((COPPER, 5, 1), (JADE, 3, 1), (PALE, 2, .8), (JADE, 2, .5)), .4)
    wisps('puppet_wisps', JADE)
