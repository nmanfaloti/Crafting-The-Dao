"""Paints the circle of the Nine Thunders. Needs Pillow, NumPy and the SimSun font."""
import math

from PIL import ImageFont

from circle_textures import FONT, INK, UNIT, Disc, Picture, lines, wisps

YELLOW, VIOLET, PALE = (255, 226, 60), (128, 116, 255), (255, 250, 210)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', YELLOW, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        teeth = [p.at(1.18 if i % 2 else 1.0, 11.25 * i) for i in range(34)]
        d.line(teeth, fill=255, width=10, joint='curve')
        p.ring(d, .86, 7)
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '雷', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_thunder_{state}', glow=state == 'lit', whiteness=.3)


def drum():
    """One of the drums of the god of thunder: three commas turning in a studded ring."""
    p = Disc(.65)
    _, d = p.layer(YELLOW)
    p.ring(d, .5, 9)
    for i in range(3):
        a = 120 * i
        for k in range(26):  # The head of the comma, then its tail along the ring
            x, y = p.at(.2 + .16 * k / 25, a + 4.2 * k)
            r = UNIT * (.12 - .1 * k / 25)
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    _, d = p.layer(VIOLET)
    for i in range(12):
        x, y = p.at(.58, 30 * i)
        d.ellipse((x - 5, y - 5, x + 5, y + 5), fill=255)
    p.save('thunder_drum', whiteness=.3)


def bolt():
    """Lightning going to the right, with branches."""
    p = Picture(1024, 256)
    _, d = p.layer(VIOLET)
    for branch in (((300, 92), (400, 40), (460, 58)), ((610, 172), (700, 222), (770, 200))):
        d.line(branch, fill=255, width=7, joint='curve')
    _, d = p.layer(YELLOW)
    d.line([(20, 128), (180, 100), (160, 150), (380, 84), (350, 160), (600, 100), (570, 172), (820, 104), (800, 148),
            (1004, 128)], fill=255, width=12, joint='curve')
    p.save('thunder_bolt', whiteness=.5)


def mark():
    """Where lightning will fall: a mark, then the ring that closes on it."""
    size = 512
    p = Picture(size * 2, size)
    middle = size / 2

    def at(radius, degrees, left=0):
        a = math.radians(degrees)
        return left + middle + radius * math.cos(a), middle - radius * math.sin(a)
    _, d = p.layer(YELLOW)
    d.ellipse((middle - 226, middle - 226, middle + 226, middle + 226), outline=255, width=8)
    for a in (45, 135, 225, 315):
        d.polygon([at(60, a), at(200, a - 7), at(200, a + 7)], fill=255)
    d.ellipse((size + middle - 226, middle - 226, size + middle + 226, middle + 226), outline=255, width=14)
    _, d = p.layer(VIOLET)
    d.line([at(212 if i % 2 else 180, 11.25 * i) for i in range(34)], fill=255, width=6, joint='curve')
    p.save('thunder_mark', whiteness=.4)


if __name__ == '__main__':
    rune()
    drum()
    bolt()
    mark()
    lines('thunder_lines', ((YELLOW, 6, 1), (VIOLET, 4, 1), (YELLOW, 2, .8), (PALE, 2, .5)), .4)
    wisps('thunder_wisps', VIOLET)
