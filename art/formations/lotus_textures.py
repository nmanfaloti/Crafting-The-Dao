"""Paints the circle of the Serene Heart. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, lines, wisps

LILAC, MOON, PALE = (176, 160, 255), (206, 226, 255), (242, 240, 255)
PETALS = 8


def petal(p, start, end, angle, spread):
    """Outline of a pointed lotus petal, between two distances from the centre."""
    side = []
    for k in range(25):
        t = k / 24
        side.append((start + (end - start) * t, spread * math.sin(math.pi * t ** .75) * (1 - .35 * t)))
    return [p.at(r, angle + a) for r, a in side] + [p.at(r, angle - a) for r, a in reversed(side)]


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', LILAC, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for i in range(PETALS):
            d.line(petal(p, .74, 1.2, 45 * i, 24), fill=255, width=9, joint='curve')
        d.ellipse([p.middle - UNIT * .8] * 2 + [p.middle + UNIT * .8] * 2, fill=0)
        p.ring(d, .8, 9)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '心', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .95)))
        p.save(f'rune_lotus_{state}', glow=state == 'lit', whiteness=.3)


def lotus():
    """Two rows of petals; those behind only show between the others."""
    p = Disc(3)
    front = [petal(p, 1.2, 2.25, 45 * i, 21) for i in range(PETALS)]
    _, d = p.layer(LILAC)
    for i in range(PETALS):
        d.line(petal(p, 1.3, 2.8, 45 * i + 22.5, 17), fill=255, width=9, joint='curve')
    for shape in front:
        d.polygon(shape, fill=0)
    _, d = p.layer(MOON)
    for i, shape in enumerate(front):
        d.line(shape, fill=255, width=9, joint='curve')
        for lean in (-6, 0, 6):
            d.line([p.at(1.42, 45 * i + lean * .8), p.at(1.95 - abs(lean) * .03, 45 * i + lean)], fill=255, width=4)
    p.save('lotus_petals', whiteness=.3)


def ripple():
    p = Disc(3)
    _, d = p.layer(MOON)
    p.ring(d, 2.75, 5)
    p.save('lotus_ripple', whiteness=.2)


def pearl():
    p = Disc(.35)
    _, d = p.layer(PALE)
    r = UNIT * .09
    d.ellipse([p.middle - r] * 2 + [p.middle + r] * 2, fill=255)
    p.save('lotus_pearl', whiteness=.4)


if __name__ == '__main__':
    rune()
    lotus()
    ripple()
    pearl()
    lines('lotus_lines', ((LILAC, 5, 1), (MOON, 3, .9), (LILAC, 2, .8), (PALE, 2, .5)), .3)
    wisps('lotus_wisps', LILAC)
