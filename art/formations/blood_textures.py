"""Paints the circle of the Blood Sacrifice. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, lines, wisps

BLOOD, DARK, PALE = (214, 8, 34), (120, 0, 26), (255, 150, 150)
CLAWS = 8


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', BLOOD, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        p.ring(d, .94, 12)
        for i in range(24):  # Drips of different lengths
            a, length = 15 * i, (.26, .1, .18, .07)[i % 4]
            d.line([p.at(.94, a), p.at(.94 + length, a)], fill=255, width=9)
            x, y = p.at(.94 + length, a)
            d.ellipse((x - 7, y - 7, x + 7, y + 7), fill=255)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '血', fill=255, anchor='mm', stroke_width=4,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_blood_{state}', glow=state == 'lit', whiteness=.15)


def seal():
    """Claws closing on the centre, over a star with thin sides."""
    p = Disc(2.9)
    _, d = p.layer(DARK)
    for i in range(CLAWS):
        d.line([p.at(2.7, 45 * i), p.at(2.7, 45 * (i + 3))], fill=255, width=6)
    r = UNIT * 1.12
    d.ellipse([p.middle - r] * 2 + [p.middle + r] * 2, fill=0)
    _, d = p.layer(BLOOD)
    p.ring(d, 2.7, 9)
    for i in range(CLAWS):
        a, outer, inner = 45 * i + 22.5, [], []
        for k in range(21):
            t = k / 20
            turn = 40 * t * t
            half = 9 * (1 - t) ** .8
            outer.append(p.at(2.62 - 1.3 * t, a + turn + half))
            inner.append(p.at(2.62 - 1.3 * t, a + turn - half))
        d.polygon(outer + inner[::-1], fill=255)
    p.save('blood_seal', whiteness=.1)


def drop():
    p = Disc(.3)
    _, d = p.layer(BLOOD)
    r = UNIT * .11
    d.ellipse([p.middle - r] * 2 + [p.middle + r] * 2, fill=255)
    p.save('blood_drop', whiteness=.2)


if __name__ == '__main__':
    rune()
    seal()
    drop()
    lines('blood_lines', ((BLOOD, 9, 1), (BLOOD, 4, 1), (DARK, 5, .9), (PALE, 2, .5)), .1)
    wisps('blood_wisps', BLOOD)
