"""Paints the runes that can be added to a formation, and what they add to its great circle (see RuneLayers).
Needs Pillow, NumPy and the SimSun font.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from circle_textures import FONT, INK, OUT, UNIT, WHITE, Disc, Picture

ELEMENTS = {
    'wood': ('木', (95, 211, 106)),
    'fire': ('火', (255, 106, 50)),
    'earth': ('土', (217, 164, 65)),
    'metal': ('金', (246, 233, 190)),
    'water': ('水', (60, 123, 255)),
}
# The rings of these ones float over the centre
RARE = {
    'lightning': ('雷', (180, 107, 255)),
    'wind': ('風', (168, 245, 200)),
    'shadow': ('影', (150, 112, 214)),
    'time': ('時', (242, 193, 78)),
    'soul': ('魂', (159, 232, 255)),
}
RUNES = ELEMENTS | RARE
SMOKE = (34, 28, 48)
# Four characters, the colours of the runes, and the sides of the seal
EMBLEMS = {
    'reborn_volcano': ('火山重生', ('wood', 'fire', 'earth'), 3),
    'celestial_forge': ('天工神爐', ('fire', 'earth', 'metal'), 4),
    'jade_spring': ('玉泉靈源', ('earth', 'metal', 'water'), 6),
    'autumn_rain': ('秋雨潤木', ('metal', 'water', 'wood'), 8),
    'spring_dawn': ('春曉初陽', ('water', 'wood', 'fire'), 12),
    'celestial_storm': ('九天風雷', ('lightning', 'wind'), 5),
    'phantom_step': ('幽影鬼步', ('wind', 'shadow'), 7),
    'night_of_spirits': ('百鬼夜行', ('shadow', 'soul'), 9),
    'wheel_of_rebirth': ('六道輪迴', ('soul', 'time'), 6),
    'frozen_lightning': ('剎那雷光', ('time', 'lightning'), 4),
}
# Pieces of the pattern of a ring, when they are not 24
COUNTS = {'metal': 32, 'earth': 20, 'lightning': 16, 'wind': 14, 'shadow': 18, 'time': 12}
BAND_ALPHA = 85
SMOKE_ALPHA = 215


def motif(p, draw, name, radius, angle, step, size):
    """One piece of the pattern of an element, going outwards from a ring. Angles are in degrees."""
    at = lambda out, along: p.at(radius + out * size, angle + along * step)
    curve = lambda f, n=14: [at(*f(k / n)) for k in range(n + 1)]
    if name == 'wood':  # a leaf and its vein
        side = lambda s: curve(lambda t: (t, s * .34 * math.sin(math.pi * t) + .2 * t))
        draw.polygon(side(1) + side(-1)[::-1], outline=255, width=5)
        draw.line([at(0, 0), at(.8, .16)], fill=255, width=4)
    elif name == 'fire':  # a flame leaning to one side
        left = curve(lambda t: (t, -.34 * math.sin(math.pi * t ** .6) + .3 * t * t))
        right = curve(lambda t: (t, .3 * math.sin(math.pi * t ** .6) + .3 * t * t))
        draw.polygon(left + right[::-1], fill=255)
    elif name == 'earth':  # a mountain with a smaller one
        draw.line([at(0, -.5), at(1, -.12), at(.35, .12), at(.6, .28), at(0, .5)], fill=255, width=7, joint='curve')
        draw.line([at(.62, -.27), at(.5, -.12), at(.64, .02)], fill=255, width=4)
    elif name == 'metal':  # a sword, its guard and its hilt
        draw.polygon([at(1, 0), at(.8, .13), at(.25, .13), at(.25, -.13), at(.8, -.13)], fill=255)
        draw.line([at(.22, -.32), at(.22, .32)], fill=255, width=7)
        draw.line([at(.2, 0), at(0, 0)], fill=255, width=7)
    elif name == 'lightning':  # a broken bolt
        draw.polygon([at(1, .12), at(.42, -.3), at(.5, 0), at(0, -.12), at(.56, .32), at(.48, .04)], fill=255)
    elif name == 'wind':  # an open spiral
        spiral = lambda t: (.5 + (.08 + .4 * t) * math.sin(6.5 * t), (.05 + .4 * t) * math.cos(6.5 * t))
        draw.line(curve(spiral, 26), fill=255, width=6, joint='curve')
    elif name == 'shadow':  # a rag of smoke
        side = lambda s: curve(lambda t: (t, s * .42 * (1 - t) ** .7 * (1 + .25 * math.sin(9 * t))
                                          + .3 * math.sin(5 * t)))
        draw.line(side(1) + side(-1)[::-1], fill=255, width=6, joint='curve')
    elif name == 'time':  # a mark of a dial
        draw.line([at(.45, 0), at(.9, 0)], fill=255, width=9)
        draw.ellipse([(x + s * 7, y + s * 7) for s in (-1, 1) for x, y in [at(.15, .5)]], fill=255)
    elif name == 'soul':  # a small flame and its core
        side = lambda s: curve(lambda t: (t, s * .27 * math.sin(math.pi * t ** .6) + .14 * t * t))
        draw.line(side(1) + side(-1)[::-1], fill=255, width=5, joint='curve')
        draw.polygon([at(.12, -.08), at(.5, .02), at(.12, .08)], fill=255)
    else:  # a wave curling over
        draw.line(curve(lambda t: (.1 + .8 * t ** 1.5, -.5 + .75 * t)), fill=255, width=7)
        curl = lambda t: (.6 + .3 * math.cos(t * 5), .25 + .2 * math.sin(t * 5))
        draw.line(curve(curl), fill=255, width=6)
        draw.line(curve(lambda t: (.1 + .1 * math.sin(t * math.pi), -.5 + t)), fill=255, width=5)


def rune(name, char, color):
    for state, frame, sign in (('ink', INK, INK), ('lit', color, WHITE)):
        p = Disc(.8)
        _, d = p.layer(frame)
        p.ring(d, .4, 9)
        p.ring(d, .44, 3)
        for k in range(8):
            motif(p, d, name, .45, 45 * k, 40, .19)
        _, d = p.layer(sign)
        d.text((p.middle, p.middle), char, fill=255, anchor='mm', stroke_width=2,
               font=ImageFont.truetype(FONT, int(UNIT * .5)))
        p.save(f'rune_{name}_{state}', glow=state == 'lit')
    darken(f'rune_{name}_lit', p, color)


def darken(name, p, color):
    """Puts a dark disc under a sign, so that it can be read over the lines of the circle."""
    path = f'{OUT}/{name}.png'
    sign = Image.open(path)
    disc = Image.new('L', p.size)
    radius = UNIT * .42
    ImageDraw.Draw(disc).ellipse((p.middle - radius, p.middle - radius, p.middle + radius, p.middle + radius), fill=215)
    under = Image.new('RGBA', sign.size, tuple(int(c * .16) for c in color) + (0,))
    under.putalpha(disc.resize(sign.size, Image.LANCZOS))
    under.alpha_composite(sign)
    under.save(path)


def needle(p, color):
    """The hand of the dial, which goes from a mark to the next one."""
    _, d = p.layer(color)
    d.polygon([p.at(2.25, 90), p.at(1.5, 87), p.at(1.32, 90), p.at(1.5, 93)], fill=255)
    p.ring(d, 1.25, 5)


def ring(name, color, count):
    p = Disc(2.8)
    if name == 'time':
        needle(p, color)
    _, d = p.layer(color)
    p.ring(d, 2.3, 6)
    for k in range(count):
        motif(p, d, name, 2.33, 360 / count * k, 360 / count, .33)
    p.save(f'ring_{name}', whiteness=.35)
    # A band of light behind the pattern
    path = f'{OUT}/ring_{name}.png'
    pixels = np.asarray(Image.open(path)).astype(float)
    y, x = np.mgrid[0:pixels.shape[0], 0:pixels.shape[1]] - pixels.shape[0] / 2 + .5
    distance = np.hypot(x, y) * 2 / UNIT
    band = np.clip((distance - 2.28) / .03, 0, 1) * np.clip((2.72 - distance) / .2, 0, 1) * BAND_ALPHA
    if name == 'shadow':  # smoke instead of light, with rags on both sides
        turn = np.arctan2(y, x) * count
        rags = .05 * np.sin(turn) + .03 * np.sin(3 * turn + 1)
        band = np.clip((distance - 2.14 - rags) / .12, 0, 1) * np.clip((2.76 + rags - distance) / .14, 0, 1)
        band *= SMOKE_ALPHA
        color = SMOKE
    pixels[..., :3][pixels[..., 3] < band] = color
    pixels[..., 3] = np.maximum(pixels[..., 3], band)
    Image.fromarray(pixels.astype(np.uint8)).save(path)


def emblem(name, chars, elements, sides):
    p = Disc(1.9)
    colors = [RUNES[element][1] for element in elements]
    if len(colors) == 2:  # the seal has the light of both
        colors.insert(1, tuple(sum(pair) // 2 for pair in zip(*colors)))
    _, d = p.layer(colors[1])
    p.ring(d, 1.02, 8)
    p.ring(d, 1.44, 8)
    for offset, color in ((0, colors[0]), (180 / sides, colors[2])):
        _, d = p.layer(color)
        corners = [p.at(1.78 if sides < 12 else 1.68, 90 + offset + 360 * k / sides) for k in range(sides + 1)]
        inner = [p.at(1.5, 90 + offset + 360 * (k + .5) / sides) for k in range(sides)]
        for k in range(sides):  # the points of a star around the seal
            d.line([inner[k - 1], corners[k], inner[k]], fill=255, width=7, joint='curve')
    image, _ = p.layer(WHITE)
    for k, char in enumerate(chars):
        glyph = Image.new('L', (100, 100))
        ImageDraw.Draw(glyph).text((50, 50), char, fill=255, anchor='mm', stroke_width=2,
                                   font=ImageFont.truetype(FONT, 66))
        x, y = p.at(1.23, 90 - 90 * k)
        glyph = glyph.rotate(-90 * k, Image.BICUBIC)
        image.paste(255, (int(x - 50), int(y - 50)), glyph)
    p.save(f'emblem_{name}')


def links():
    """Tinted by the game: a light flowing to the right, then a broken line."""
    p = Picture(512, 64)
    image, _ = p.layer((255, 255, 255))
    x, y = np.meshgrid(np.arange(512) / 512, np.arange(64) - 31.5)
    drop = ((x * 2) % 1) ** 2.2  # brighter and wider towards its head
    image.paste(Image.fromarray((np.clip(1 + drop * 8 - np.abs(y), 0, 1) * (90 + 165 * drop)).astype(np.uint8)))
    p.save('rune_harmony', wrap=True)
    p = Picture(1024, 128)
    _, d = p.layer((255, 48, 40))
    rng = np.random.default_rng(3)
    points = [(k * 32, 64 + (0 if k in (0, 32) else rng.integers(-34, 35))) for k in range(33)]
    for k in range(32):
        if k % 8 != 5:
            d.line(points[k:k + 2], fill=255, width=13)
    for k in range(3, 32, 6):
        x, y = points[k]
        d.line([(x, y), (x + 26, y + (28 if y < 64 else -28))], fill=190, width=4)
    p.save('rune_conflict', wrap=True)


def bolt():
    """The light across a small lightning, tinted by the game, see BoltRenderer."""
    across = np.abs(np.arange(32) - 15.5) / 16
    light = np.zeros((32, 8, 4), np.uint8) + 255
    light[..., 3] = (255 * np.clip(1 - across, 0, 1) ** 1.6)[:, None]
    Image.fromarray(light).save(f'{OUT}/bolt.png')


def dome():
    """The white glass that the runes tint, see FormationDome."""
    Image.new('RGBA', (4, 4), (255, 255, 255, 255)).save(f'{OUT}/dome_tinted_glass.png')


if __name__ == '__main__':
    for element, (sign, light) in RUNES.items():
        rune(element, sign, light)
        ring(element, light, COUNTS.get(element, 24))
    for title, seal in EMBLEMS.items():
        emblem(title, *seal)
    links()
    bolt()
    dome()
