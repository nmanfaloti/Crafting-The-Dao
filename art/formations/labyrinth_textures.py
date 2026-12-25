"""Paints the circle of the Eight Trigrams Labyrinth. Needs Pillow, NumPy and the SimSun font."""
import math

import numpy as np
from PIL import Image, ImageFont

from circle_textures import FONT, INK, OUT, UNIT, Disc, Picture, lines

COPPER, CREAM, DARK = (232, 146, 72), (255, 232, 190), (176, 92, 40)


def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', COPPER, CREAM)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        for radius, width in ((1.12, 9), (.92, 6)):
            d.line([p.at(radius, 45 * i + 22.5) for i in range(10)], fill=255, width=width, joint='curve')
        _, d = p.layer(char)
        d.text((p.middle, p.middle), '迷', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .92)))
        p.save(f'rune_labyrinth_{state}', glow=state == 'lit', whiteness=.3)


def maze():
    """Rings with gaps, joined by walls."""
    p = Disc(4)
    rng = np.random.default_rng(12)
    _, d = p.layer(COPPER)
    radii = (1.5, 1.95, 2.4, 2.85, 3.3, 3.75)
    for k, radius in enumerate(radii):
        r, c = UNIT * radius, p.middle
        gaps = sorted(rng.choice(24, 3 + k // 2, replace=False) * 15)
        for start, end in zip(gaps, gaps[1:] + [gaps[0] + 360]):
            d.arc((c - r, c - r, c + r, c + r), start + 9, end - 0, fill=255, width=11)
        if k + 1 < len(radii):
            for a in rng.choice(24, 7 + k, replace=False) * 15:
                d.line([p.at(radius, -a), p.at(radii[k + 1], -a)], fill=255, width=11)
    p.save('labyrinth_maze', whiteness=.25)


def trigrams():
    """The eight trigrams side by side, from the east, clockwise, each one turned to the centre."""
    size = 256
    p = Picture(size * 8, size)
    _, d = p.layer(CREAM)
    for i, bars in enumerate((2, 1, 0, 4, 5, 3, 7, 6)):
        a = math.radians(45 * i)
        out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
        for k in range(3):
            r = (k - 1) * 52
            for s0, s1 in ((-88, 88),) if bars >> k & 1 else ((-88, -18), (18, 88)):
                d.line([(size * (i + .5) + out[0] * r + side[0] * s, size / 2 + out[1] * r + side[1] * s)
                        for s in (s0, s1)], fill=255, width=24)
    p.save('labyrinth_trigrams', whiteness=.3)


def door():
    """Lights that go up or down: they fade behind them the same way in both directions."""
    rng, w, h = np.random.default_rng(3), 64, 128
    y, x = np.mgrid[0:h, 0:w]
    a = np.zeros((h, w))
    for _ in range(16):
        cx, cy, size = rng.uniform(5, w - 5), rng.uniform(0, h), rng.uniform(2, 3.4)
        dy = (y - cy + h / 2) % h - h / 2
        a = np.maximum(a, np.exp(-((x - cx) / size) ** 2 - (dy / size / 2.6) ** 2))
    edge = np.clip(np.minimum(x, w - 1 - x) / 6, 0, 1)
    a = np.clip(a * edge + .05 * edge, 0, 1)
    rgb = np.array(COPPER) * (1 - a[..., None]) + np.array(CREAM) * a[..., None]
    Image.fromarray(np.dstack([rgb, a * 255]).astype(np.uint8)).save(f'{OUT}/labyrinth_door.png')


if __name__ == '__main__':
    rune()
    maze()
    trigrams()
    door()
    lines('labyrinth_lines', ((COPPER, 5, 1), (CREAM, 3, .9), (DARK, 3, 1), (CREAM, 2, .5)), .3)
