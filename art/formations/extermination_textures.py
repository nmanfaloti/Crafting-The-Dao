"""Paints the circle and the giant sword of the Extermination of Immortals. Needs Pillow, NumPy and the SimSun font."""
from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines

BLOOD, GOLD, PALE = (232, 52, 52), (255, 196, 96), (255, 232, 220)
BLADES = 16


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', BLOOD, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for r, width in ((1.24, 10), (1.08, 5)):  # A diamond, its points to the four gates
            d.polygon([p.at(r, 90 * i) for i in range(4)], outline=255, width=width)
        for i in range(4):
            d.polygon([p.at(1.02, 90 * i + 45), p.at(.8, 90 * i + 36), p.at(.8, 90 * i + 54)], fill=255)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '誅', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .82)))
        p.save(f'rune_extermination_{state}', glow=state == 'lit', whiteness=.4)


def wheel():
    """Curved blades around a ring, long and short in turn."""
    p = Disc(2.4)
    _, d = p.layer(BLOOD)
    p.ring(d, 1.2, 8)
    for i in range(BLADES):
        a, r = 360 / BLADES * i, 2.3 if i % 2 == 0 else 1.85
        d.line([p.at(1.25, a), p.at((1.25 + r) / 2, a + 13), p.at(r, a + 34), p.at((1.25 + r) / 2, a + 22),
                p.at(1.25, a + 16)], fill=255, width=7, joint='curve')
    _, d = p.layer(GOLD)
    p.ring(d, 1.05, 5)
    for i in range(BLADES * 2):
        d.line([p.at(1.08, 180 / BLADES * i), p.at(1.17, 180 / BLADES * i)], fill=255, width=6)
    p.save('extermination_wheel', whiteness=.35)


def lying():
    """A sword on the ground, its point on the right."""
    p = Picture(1024, 256)
    _, d = p.layer(GOLD)
    d.line([(200, 128), (930, 128)], fill=255, width=5)
    d.line([(180, 44), (215, 128), (180, 212)], fill=255, width=16, joint='curve')
    d.line([(50, 128), (190, 128)], fill=255, width=16)
    d.polygon([(20, 128), (46, 102), (72, 128), (46, 154)], outline=255, width=8)
    _, d = p.layer(BLOOD)
    d.line([(215, 92), (820, 92), (1000, 128), (820, 164), (215, 164)], fill=255, width=10, joint='curve')
    p.save('extermination_blade', whiteness=.35)


def giant():
    """The sword standing over a gate, white to take its colour. The point is at the top of the picture."""
    p = Picture(256, 1024)
    _, d = p.layer((210, 214, 224))
    d.polygon([(128, 20), (164, 130), (158, 720), (98, 720), (92, 130)], fill=130)
    d.line([(98, 720), (92, 130), (128, 20), (164, 130), (158, 720)], fill=255, width=9, joint='curve')
    d.line([(128, 90), (128, 700)], fill=255, width=7)
    d.polygon([(28, 700), (128, 740), (228, 700), (214, 762), (128, 790), (42, 762)], fill=255)
    d.rectangle((114, 780, 142, 940), fill=255)
    for y in (816, 856, 896):
        d.line([(110, y + 12), (146, y - 12)], fill=90, width=8)
    d.ellipse((98, 930, 158, 990), outline=255, width=14)
    for i, y in enumerate((230, 350, 470, 590)):  # Engraved marks along the blade
        d.polygon([(128, y - 26), (144, y), (128, y + 26), (112, y)], outline=255, width=6)
    p.save('giant_sword', whiteness=.7)


if __name__ == '__main__':
    rune()
    wheel()
    lying()
    giant()
    lines('extermination_lines', ((BLOOD, 5, 1), (GOLD, 3, 1), (PALE, 2, .8), (BLOOD, 2, .5)), .4)
