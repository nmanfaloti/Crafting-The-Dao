"""Paints the circle of the Spiritual Source. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

AZURE, LILAC, PALE = (96, 200, 255), (190, 150, 255), (236, 248, 255)


def spiral(p, start, inside, outside, turn):
    """Points of a stream going from the outside to the inside, in distances in blocks and degrees."""
    steps = 60
    return [p.at(outside + (inside - outside) * i / steps, start + turn * (i / steps) ** 1.5)
            for i in range(steps + 1)]


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', AZURE, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        p.ring(d, 1.0, 10)
        p.ring(d, .86, 5)
        for i in range(8):  # Small waves around the ring
            x, y = p.at(1.13, 45 * i)
            r = UNIT * .1
            d.arc((x - r, y - r, x + r, y + r), 180 - 45 * i, 400 - 45 * i, fill=255, width=7)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '源', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_source_{state}', glow=state == 'lit', whiteness=.4)


def streams():
    """The Qi of the air, drawn to the centre by twelve streams."""
    p = Disc(2.4)
    for color, shift, width in ((AZURE, 0, 11), (LILAC, 15, 6)):
        _, d = p.layer(color)
        for i in range(12):
            d.line(spiral(p, 30 * i + shift, 1.05, 2.25, 100), fill=255, width=width, joint='curve')
    _, d = p.layer(PALE)
    for i in range(12):  # Drops at the start of the streams
        x, y = p.at(2.25, 30 * i)
        d.ellipse((x - 14, y - 14, x + 14, y + 14), fill=255)
    _, d = p.layer(AZURE)
    p.ring(d, 1.05, 7)
    p.save('source_streams', whiteness=.35)


def cloud():
    """A curl of cloud, as in the old paintings."""
    p = Picture(512, 512)
    _, d = p.layer(AZURE)
    for x, y, r in ((190, 270, 110), (330, 290, 85)):
        points = [(x + r * (1 - t / 700) * math.cos(math.radians(t)), y + r * (1 - t / 700) * math.sin(math.radians(t)))
                  for t in range(180, 640, 6)]
        d.line(points, fill=255, width=15, joint='curve')
    _, d = p.layer(LILAC)
    d.line([(70, 400), (440, 400)], fill=255, width=10)
    d.line([(140, 432), (370, 432)], fill=255, width=8)
    p.save('source_cloud', whiteness=.35)


if __name__ == '__main__':
    rune()
    streams()
    cloud()
    lines('source_lines', ((AZURE, 5, 1), (LILAC, 3, 1), (PALE, 2, .8), (LILAC, 2, .5)), .4)
    wisps('source_wisps', AZURE)
