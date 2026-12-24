"""Paints the circle and the swords of the Ten Thousand Swords. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

SILVER, GOLD, STEEL = (206, 226, 255), (255, 214, 130), (120, 160, 225)
SWORDS = 12


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', GOLD, SILVER)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        p.ring(d, .92, 9)
        for i in range(8):
            a = 45 * i + 22.5
            d.polygon([p.at(1.2, a), p.at(.97, a - 5), p.at(.97, a + 5)], fill=255)
        _, d = p.layer(char)
        p.ring(d, .8, 4)
        d.text((p.middle, p.middle), '劍', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .95)))
        p.save(f'rune_swords_{state}', glow=state == 'lit', whiteness=.4)


def sword(draw, place, length, width):
    """The outline of a sword along an axis: place(along, side) gives the pixel, the point is at 1."""
    blade, guard = .26, .2
    draw.polygon([place(length, 0), place(length * .9, width), place(length * blade, width),
                  place(length * blade, -width), place(length * .9, -width)], fill=255)
    draw.polygon([place(length * blade, width * 2.6), place(length * guard, width * 2.6),
                  place(length * guard, -width * 2.6), place(length * blade, -width * 2.6)], fill=255)
    draw.polygon([place(length * guard, width * .6), place(0, width * .6), place(0, -width * .6),
                  place(length * guard, -width * .6)], fill=255)


def wheel():
    """Swords lying one after the other along a circle."""
    p = Disc(2.2)
    _, d = p.layer(STEEL)
    p.ring(d, 2.05, 6)
    p.ring(d, 1.32, 5)
    _, d = p.layer(SILVER)
    for i in range(SWORDS):
        a = math.radians(360 / SWORDS * i)
        start = p.at(1.42, 360 / SWORDS * i)
        # Leaning, so that the wheel seems to cut when it turns
        axis = (math.cos(a + .75), -math.sin(a + .75))

        def place(along, side, start=start, axis=axis):
            return (start[0] + (axis[0] * along - axis[1] * side) * UNIT,
                    start[1] + (axis[1] * along + axis[0] * side) * UNIT)
        sword(d, place, .72, .035)
    p.save('sword_wheel', whiteness=.4)


def blade():
    """A long blade, its point on the right."""
    p = Picture(1024, 256)
    _, d = p.layer(STEEL)
    d.line([(150, 128), (900, 128)], fill=255, width=5)
    _, d = p.layer(SILVER)
    d.line([(150, 100), (850, 100), (990, 128), (850, 156), (150, 156)], fill=255, width=9, joint='curve')
    _, d = p.layer(GOLD)
    d.line([(150, 50), (150, 206)], fill=255, width=16)
    d.line([(40, 128), (142, 128)], fill=255, width=14)
    d.ellipse((22, 110, 58, 146), outline=255, width=8)
    p.save('sword_blade', whiteness=.4)


def flying():
    """The swords in the air, white to take the colour of the runes. The point is at the top."""
    p = Picture(256, 1024)
    _, d = p.layer((225, 235, 255))
    sword(d, lambda along, side: (128 + side * 1000, 960 - along * 1000), .9, .02)
    p.save('sword_qi', whiteness=.8)


if __name__ == '__main__':
    rune()
    wheel()
    blade()
    flying()
    lines('sword_lines', ((SILVER, 4, 1), (GOLD, 3, 1), (STEEL, 2, .8), (SILVER, 2, .5)), .4)
    wisps('sword_wisps', SILVER)
