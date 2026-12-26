"""Paints the circle of the Celestial Eye and the icons of the effects. Needs Pillow, NumPy and SimSun."""
import math
import os

import numpy as np
from PIL import Image, ImageFont

from circle_textures import FONT, INK, OUT, UNIT, Disc, lines, wisps

GOLD, SUN, PALE = (255, 200, 40), (255, 236, 120), (255, 250, 215)
RAYS = 48


# Icons of 18 x 18: a foot in chains, a weight, the wind and a shield
ICON_COLORS = {'.': (0, 0, 0, 0), 'o': (120, 52, 10, 255), 'a': (255, 150, 50, 255), 'l': (255, 214, 150, 255),
               'b': (20, 70, 140, 255), 'c': (90, 180, 255, 255), 'w': (225, 245, 255, 255),
               'd': (60, 66, 78, 255), 'm': (150, 160, 175, 255), 's': (232, 238, 245, 255)}
SLOWED = ('..................',
          '....ooooo.........',
          '....oalao.........',
          '....oalao.........',
          '....oalao.........',
          '..ooooooooo.......',
          '..olllllllo.......',
          '..ooooooooo.oo....',
          '....oalao..oalo...',
          '....oalaoo.o.ao...',
          '....oalaaao.oo....',
          '....oalaaaaoo.oo..',
          '....oaaaaaaao.alo.',
          '....ooooooooo.a.o.',
          '...............o..',
          '..................',
          '..................',
          '..................')
WEIGHED = ('..................',
           '.......oooo.......',
           '......o....o......',
           '......o....o......',
           '.......oooo.......',
           '.....oooooooo.....',
           '....oallllaaao....',
           '....oalaaaaaao....',
           '...oalaaaaaaaao...',
           '...oalaaaaaaaao...',
           '..oalaaaaaaaaaao..',
           '..oaaaaaaaaaaaao..',
           '..oooooooooooooo..',
           '........oo........',
           '......oooooo......',
           '.......oooo.......',
           '........oo........',
           '..................')
HASTENED = ('..................',
            '..................',
            '..........bbbb....',
            '.........bcwwcb...',
            '.........bb..bwb..',
            '.............bwb..',
            '..bbbbbbbbbbbcwb..',
            '..bwwwwwwwwwwcb...',
            '..bbbbbbbbbbbb....',
            '..................',
            '....bbbbbbbb......',
            '....bcccccccb.....',
            '....bbbbbbbccb....',
            '..........bbcb....',
            '.........bcccb....',
            '..........bbb.....',
            '..................',
            '..................')
HARDENED = ('..................',
            '..................',
            '...dddd....dddd...',
            '...dssmddddmmmd...',
            '...dsmmmmmmmmmd...',
            '...dsmmssmmmmmd...',
            '...dsmsmmmmmmmd...',
            '...dsmsmmmmmmmd...',
            '...dsmmmmmmmmmd...',
            '...dsmmmmmmmmmd...',
            '....dsmmmmmmmd....',
            '....dsmmmmmmmd....',
            '.....dsmmmmmd.....',
            '......dsmmmd......',
            '.......dsmd.......',
            '........dd........',
            '..................',
            '..................')



def rune():
    for state, frame, char in (('ink', INK, INK), ('lit', GOLD, PALE)):
        p = Disc(1.3)
        _, d = p.layer(frame)
        p.ring(d, .95, 9)
        for i in range(24):
            d.line([p.at(1.03, 15 * i), p.at(1.22 if i % 2 else 1.12, 15 * i)], fill=255, width=6)
        _, d = p.layer(char)
        p.ring(d, .84, 4)
        d.text((p.middle, p.middle), '眼', fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, int(UNIT * .95)))
        p.save(f'rune_eye_{state}', glow=state == 'lit', whiteness=.3)


def iris():
    p = Disc(2.3)
    _, d = p.layer(GOLD)
    p.ring(d, 2.12, 10)
    p.ring(d, 1.4, 6)
    for i in range(RAYS):
        a = 360 / RAYS * i
        far = 2.02 if i % 2 else 1.78
        d.line([p.at(1.46, a), p.at(far, a + 4)], fill=255, width=5)
    _, d = p.layer(SUN)
    for i in range(6):
        d.ellipse([c + o for o in (-13, 13) for c in p.at(2.12, 60 * i)], fill=255)
    p.save('eye_iris', whiteness=.3)


def lids():
    """An almond around the iris, with lashes of light."""
    p = Disc(5)
    _, d = p.layer(SUN)
    half, height = 4.5, 2.65

    def lid(x, scale=1.0):
        return height * scale * (1 - (x / half) ** 2) ** .8
    xs = np.linspace(-half, half, 160)
    for sign in (1, -1):
        for scale, width in ((1, 13), (1.13, 5)):
            d.line([(p.middle + UNIT * x, p.middle - sign * UNIT * lid(x, scale)) for x in xs], fill=255, width=width)
    _, d = p.layer(GOLD)
    for sign in (1, -1):
        for x in np.linspace(-3.4, 3.4, 11):
            y, long = lid(x, 1.2), .95 - abs(x) * .12
            lean = math.atan2(y, x)
            d.line([(p.middle + UNIT * x, p.middle - sign * UNIT * y),
                    (p.middle + UNIT * (x + long * math.cos(lean)),
                     p.middle - sign * UNIT * (y + long * math.sin(lean)))], fill=255, width=7)
    p.save('eye_lids', whiteness=.3)


def ray():
    """A beam fading away from the eye and to its left side, as if it was turning."""
    along, side = np.meshgrid(np.linspace(0, 1, 256), np.linspace(-1, 1, 64))
    width = .12 + .88 * along
    across = side / width
    light = np.maximum(1 - np.abs(across), 0) ** 1.5 * (.55 - .4 * along)
    pixels = np.dstack([np.full_like(light, c) for c in SUN] + [light * 255])
    Image.fromarray(pixels.clip(0, 255).astype(np.uint8)).save(f'{OUT}/eye_ray.png')


def pixel_art(rows, colors, *path):
    assert all(len(row) == len(rows[0]) for row in rows)
    image = Image.new('RGBA', (len(rows[0]), len(rows)))
    image.putdata([colors[pixel] for row in rows for pixel in row])
    file = os.path.join(OUT, '..', '..', *path)
    os.makedirs(os.path.dirname(file), exist_ok=True)
    image.save(file)


if __name__ == '__main__':
    rune()
    iris()
    lids()
    ray()
    lines('eye_lines', ((GOLD, 5, 1), (SUN, 3, 1), (GOLD, 2, .8), (PALE, 2, .5)), .3)
    wisps('eye_wisps', GOLD)
    for name, rows in (('slowed', SLOWED), ('weighed_down', WEIGHED), ('hastened', HASTENED),
                       ('hardened', HARDENED)):
        pixel_art(rows, ICON_COLORS, 'mob_effect', f'{name}.png')
