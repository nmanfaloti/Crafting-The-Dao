"""Paints the circle of the Concealment. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, lines, wisps

MOSS, FOG, STONE = (124, 190, 160), (214, 236, 226), (98, 130, 132)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', MOSS, FOG)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for i in range(12):  # A ring fading away on one side
            r, c = UNIT * 1.05, p.middle
            d.arc((c - r, c - r, c + r, c + r), 30 * i, 30 * i + 26 - 2 * abs(i - 6) * (i % 2), fill=255, width=9)
        r = UNIT * .88
        d.arc((p.middle - r, p.middle - r, p.middle + r, p.middle + r), 20, 160, fill=255, width=5)
        d.arc((p.middle - r, p.middle - r, p.middle + r, p.middle + r), 200, 340, fill=255, width=5)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '隱', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_veil_{state}', glow=state == 'lit', whiteness=.3)


def mountains():
    """Peaks around the centre, one range behind the other, over a folded veil."""
    p = Disc(4)
    for color, base, height, count, shift, width in ((STONE, 2.7, 1.1, 10, 18, 7), (MOSS, 2.3, 1.0, 10, 0, 10)):
        _, d = p.layer(color)
        points = []
        for i in range(count):
            for part, up in ((0, 0), (.22, .55), (.32, .45), (.5, 1), (.66, .5), (.78, .62)):
                points.append(p.at(base + height * up * (1 if i % 2 else .72), 360 / count * (i + part) + shift))
        d.line(points + points[:2], fill=255, width=width, joint='curve')
    _, d = p.layer(FOG)
    for radius, waves, width in ((1.95, 9, 6), (1.7, 9, 4)):
        d.line([p.at(radius + .13 * math.sin(math.radians(3 * i) * waves), 3 * i) for i in range(122)], fill=255,
               width=width, joint='curve')
    p.save('veil_mountains', whiteness=.25)


if __name__ == '__main__':
    rune()
    mountains()
    lines('veil_lines', ((STONE, 4, 1), (MOSS, 4, 1), (FOG, 3, .9), (FOG, 2, .5)), .3)
    wisps('veil_wisps', FOG)
