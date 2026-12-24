"""Paints the circle of the Gravity Domain. Needs Pillow, NumPy and the SimSun font."""
from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, lines, wisps

ORANGE, AMBER, PALE = (255, 122, 30), (255, 176, 74), (255, 226, 180)
CORNERS = (45, 135, 225, 315)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', ORANGE, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        d.polygon([p.at(1.12, a) for a in CORNERS], outline=255, width=16)
        d.polygon([p.at(.96, a) for a in CORNERS], outline=255, width=6)
        for a in (0, 90, 180, 270):  # Arrows to the centre
            d.polygon([p.at(.84, a), p.at(1.12, a - 9), p.at(1.12, a + 9)], fill=255)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '鎮', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .86)))
        p.save(f'rune_gravity_{state}', glow=state == 'lit', whiteness=.3)


def weights():
    """Eight wedges driven into the ground around the rune, between two octagons."""
    p = Disc(1.75)
    _, d = p.layer(ORANGE)
    for radius, width in ((1.62, 10), (1.18, 6)):
        d.polygon([p.at(radius, 45 * i + 22.5) for i in range(8)], outline=255, width=width)
    _, d = p.layer(AMBER)
    for i in range(8):
        a = 45 * i
        d.polygon([p.at(1.14, a), p.at(1.44, a - 8), p.at(1.44, a + 8)], fill=255)
        d.line([p.at(1.18, a + 22.5), p.at(1.62, a + 22.5)], fill=255, width=6)
    p.save('gravity_weights', whiteness=.3)


if __name__ == '__main__':
    rune()
    weights()
    lines('gravity_lines', ((ORANGE, 8, 1), (AMBER, 4, 1), (ORANGE, 2, .8), (PALE, 2, .5)), .3)
    wisps('gravity_wisps', ORANGE)
