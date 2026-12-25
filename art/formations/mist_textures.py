"""Paints the circle of the Mist of Illusion. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

LILAC, PEARL, GREY = (190, 170, 236), (238, 236, 255), (134, 140, 178)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', LILAC, PEARL)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for i in range(6):  # A ring of clouds
            for radius, width in ((.25, 8), (.14, 5)):
                x, y = p.at(.95, 60 * i)
                r = UNIT * radius
                d.arc((x - r, y - r, x + r, y + r), -60 * i - 130, -60 * i + 130, fill=255, width=width)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '霧', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_mist_{state}', glow=state == 'lit', whiteness=.3)


def swirl():
    """Arms of mist around the centre, that end before it."""
    p = Disc(3)
    for color, shift, width in ((GREY, 14, 7), (LILAC, 0, 12), (PEARL, -9, 4)):
        _, d = p.layer(color)
        for arm in range(6):
            points = [p.at(1.3 + 1.55 * k / 40, 60 * arm + shift + 2.6 * k) for k in range(41)]
            for k, (a, b) in enumerate(zip(points, points[1:])):
                d.line([a, b], fill=255, width=max(2, int(width * math.sin(math.pi * (k + 1) / 42))))
    p.save('mist_swirl', whiteness=.25)


def clouds():
    """Three curled clouds side by side."""
    size = 256
    p = Picture(size * 3, size)
    for color, grow, width in ((LILAC, 1, 9), (PEARL, .62, 5)):
        _, d = p.layer(color)
        for i, puffs in enumerate((((-46, 12, 40), (4, -20, 52), (54, 14, 36)), ((-40, -6, 46), (28, 8, 50)),
                                   ((-58, 16, 30), (-14, -6, 42), (36, -14, 40), (68, 18, 24)))):
            for x, y, r in puffs:
                r *= grow
                cx, cy = size * (i + .5) + x, size / 2 + y
                d.arc((cx - r, cy - r, cx + r, cy + r), 170, 400 if grow < 1 else 372, fill=255, width=width)
            if grow == 1:
                d.line([(size * i + 34, size / 2 + 56), (size * (i + 1) - 34, size / 2 + 56)], fill=255, width=6)
    p.save('mist_cloud', whiteness=.3)


if __name__ == '__main__':
    rune()
    swirl()
    clouds()
    lines('mist_lines', ((LILAC, 4, .9), (PEARL, 3, 1), (GREY, 3, 1), (PEARL, 2, .5)), .3)
    wisps('mist_wisps', PEARL)
