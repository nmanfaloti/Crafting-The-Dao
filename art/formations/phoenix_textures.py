"""Paints the circle of the Phoenix Nirvana. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, lines, wisps

FLAME, GOLD, PALE = (255, 92, 24), (255, 190, 50), (255, 240, 196)
FEATHERS = 9


def feather(p, angle, start, end, sweep, width):
    """The outline of a feather curving as it goes away from the centre, and its middle line."""
    middle, left, right = [], [], []
    for k in range(31):
        t = k / 30
        r, a = start + (end - start) * t, angle + sweep * t * t
        half = math.degrees(width * math.sin(math.pi * t ** .7) / r)
        middle.append(p.at(r, a))
        left.append(p.at(r, a + half))
        right.append(p.at(r, a - half))
    return left + right[::-1], middle


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', FLAME, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for i in range(12):  # Little flames, all leaning the same way
            a = 30 * i
            d.line([p.at(.92, a - 13), p.at(1.0, a - 3), p.at(1.2, a + 9), p.at(1.02, a + 11), p.at(.92, a + 15)],
                   fill=255, width=9, joint='curve')
        p.ring(d, .84, 8)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '凰', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_phoenix_{state}', glow=state == 'lit', whiteness=.3)


def tail():
    """The tail of the phoenix, spread all around: each feather ends with an eye."""
    p = Disc(2.7)
    outlines = [feather(p, 360 / FEATHERS * i, 1.2, 2.45, 34, .3) for i in range(FEATHERS)]
    _, d = p.layer(FLAME)
    for outline, middle in outlines:
        d.polygon(outline, outline=255, width=8)
        d.line(middle[:22], fill=255, width=5)
    _, d = p.layer(GOLD)
    for i in range(FEATHERS):
        x, y = p.at(2.08, 360 / FEATHERS * i + 34 * .5)
        for r, fill in ((UNIT * .15, None), (UNIT * .06, 255)):
            d.ellipse((x - r, y - r, x + r, y + r), outline=255, fill=fill, width=7)
    p.save('phoenix_tail', whiteness=.3)


def ember():
    """A little feather, floating up."""
    p = Disc(.4)
    outline, middle = feather(p, 0, .02, .34, 20, .09)
    _, d = p.layer(GOLD)
    d.polygon(outline, fill=255)
    p.save('phoenix_ember', whiteness=.2)


if __name__ == '__main__':
    rune()
    tail()
    ember()
    lines('phoenix_lines', ((FLAME, 7, 1), (GOLD, 4, 1), (FLAME, 2, .8), (PALE, 2, .5)), .4)
    wisps('phoenix_wisps', FLAME)
