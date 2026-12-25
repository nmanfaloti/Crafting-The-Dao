"""Paints the circle of the Eternal Spring. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

PINK, ROSE, PALE, LEAF = (255, 128, 178), (255, 178, 208), (255, 236, 244), (138, 232, 128)
PETALS = 5


def petal(center, size, turn, notch=.12, wide=.5):
    """Outline of a plum petal pointing to an angle, from its base."""
    # One side goes up to the tip, the other one comes back
    half = [(size * (1 - math.cos(k / 24 * math.pi)) / 2 - (size * notch if k == 24 else 0),
             size * wide * math.sin(k / 24 * math.pi) ** .7) for k in range(25)]
    outline = half + [(x, -y) for x, y in reversed(half)]
    a = math.radians(turn)
    return [(center[0] + x * math.cos(a) - y * math.sin(a), center[1] - x * math.sin(a) - y * math.cos(a))
            for x, y in outline]


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', PINK, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for i in range(PETALS):
            base = p.at(.62, 90 + 72 * i)
            d.line(petal(base, UNIT * .58, 90 + 72 * i, wide=.78), fill=255, width=12, joint='curve')
        d.ellipse([p.middle - UNIT * .8] * 2 + [p.middle + UNIT * .8] * 2, fill=0)
        p.ring(d, .8, 10)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '春', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .9)))
        p.save(f'rune_spring_{state}', glow=state == 'lit', whiteness=.3)


def flower():
    """The great flower around the rune, with its stamens and a leaf between two petals."""
    p = Disc(2.6)
    _, d = p.layer(LEAF)
    for i in range(PETALS):
        a = 90 + 72 * i + 36
        d.polygon(petal(p.at(1.5, a), UNIT * .85, a, notch=0, wide=.2), outline=255, width=6)
        d.line([p.at(1.5, a), p.at(2.2, a)], fill=255, width=4)
    _, d = p.layer(PINK)
    for i in range(PETALS):
        a = 90 + 72 * i
        d.line(petal(p.at(.95, a), UNIT * 1.5, a, wide=.5), fill=255, width=11, joint='curve')
    _, d = p.layer(ROSE)
    for i in range(PETALS):
        for lean, far in ((-11, 1.75), (0, 1.95), (11, 1.75)):
            a = 90 + 72 * i + lean
            d.line([p.at(1.2, 90 + 72 * i + lean * .7), p.at(far, a)], fill=255, width=5)
            x, y = p.at(far, a)
            d.ellipse((x - 10, y - 10, x + 10, y + 10), fill=255)
    p.save('spring_flower', whiteness=.3)


def blossoms():
    """The two flowers of the garland, side by side."""
    cell = 256
    p = Picture(cell * 2, cell)
    _, d = p.layer(PINK)
    for k in range(2):
        middle = (cell * (k + .5), cell / 2)
        for i in range(PETALS):
            d.line(petal(middle, 88, 72 * i + 36 * k, wide=.42), fill=255, width=8, joint='curve')
    _, d = p.layer(PALE)
    for k in range(2):
        x, y = cell * (k + .5), cell / 2
        d.ellipse((x - 13, y - 13, x + 13, y + 13), fill=255)
    p.save('spring_blossom', whiteness=.3)


def petals():
    """A flying petal, turning from one picture to the next one."""
    cell, count = 128, 8
    p = Picture(cell * count, cell)
    _, d = p.layer(ROSE)
    for i in range(count):
        turn = 360 / count * i
        a = math.radians(turn)
        base = cell * (i + .5) - 32 * math.cos(a), cell / 2 + 32 * math.sin(a)
        d.polygon(petal(base, 64, turn, wide=.36), fill=255)
    p.save('spring_petals', whiteness=.2)


if __name__ == '__main__':
    rune()
    flower()
    blossoms()
    petals()
    lines('spring_lines', ((LEAF, 4, 1), (PINK, 3, .8), (ROSE, 2, .8), (PALE, 2, .5)), .3)
    wisps('spring_wisps', PINK)
