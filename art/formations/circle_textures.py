"""Paints the runes and the parts of the great circle that links them. Needs Pillow, NumPy and the SimSun font.

The circle has a fixed design for a radius of 3 blocks. The game draws its band and its lines at the real size of
the formation (see FormationCircle), and only stretches the pictures of its middle.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                   '../../src/main/resources/assets/ctdmod/textures/entity/formation')
FONT = 'C:/Windows/Fonts/simsun.ttc'
JADE, GOLD, WHITE, INK = (120, 255, 214), (255, 206, 96), (225, 255, 246), (176, 40, 32)
# Opening of the Thousand Character Classic
BAND_TEXT = '天地玄黃宇宙洪荒日月盈昃辰宿列張寒來暑往秋收冬藏閏餘成歲律呂調陽'
UNIT = 186  # pixels per block while drawing; pictures are saved at half that size


class Picture:
    """Shapes in plain colours, drawn at twice the final size."""

    def __init__(self, width, height, scale=1):
        """A scale above 1 gives the same picture with more pixels."""
        self.size, self.layers, self.scale = (width, height), [], scale

    def layer(self, color):
        image = Image.new('L', self.size)
        self.layers.append((image, color))
        return image, ImageDraw.Draw(image)

    def save(self, name, glow=True, wrap=False, whiteness=.55):
        """The middle of the glowing lines gets whiter with their whiteness, from 0 to 1."""
        w, h = self.size[0] // 2, self.size[1] // 2
        rgb, alpha = np.zeros((h, w, 3)), np.zeros((h, w))
        for image, color in self.layers:
            small = image.resize((w, h), Image.LANCZOS)
            sharp = np.asarray(small) / 255
            level, pixels = sharp, np.ones_like(rgb) * color
            if glow:
                # Repeats the picture on both sides, so that the halo goes on over the seam
                pad = 64 if wrap else 0
                wide = Image.fromarray(np.pad(np.asarray(small), ((0, 0), (pad, pad)), 'wrap')) if wrap else small
                blur = sum(np.asarray(wide.filter(ImageFilter.GaussianBlur(r * self.scale))) / 255 * k
                           for r, k in ((5, .75), (16, .7)))
                level = np.clip(np.maximum(sharp, blur[:, pad:pad + w]), 0, 1)
                core = np.array(color) * (1 - whiteness) + 255 * whiteness
                pixels = np.array(color) * (1 - sharp[..., None]) + core * sharp[..., None]
            above = level > alpha
            rgb[above], alpha = pixels[above], np.maximum(alpha, level)
        Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)).save(f'{OUT}/{name}.png')


class Disc(Picture):
    """A round picture; distances are in blocks from its centre."""

    def __init__(self, radius, scale=1):
        self.unit = UNIT * scale
        self.middle = int(self.unit * radius)
        super().__init__(2 * self.middle, 2 * self.middle, scale)

    def at(self, radius, degrees):
        a = math.radians(degrees)
        return self.middle + self.unit * radius * math.cos(a), self.middle - self.unit * radius * math.sin(a)

    def ring(self, draw, radius, width):
        width = round(width * self.scale)
        r, c = self.unit * radius + width / 2, self.middle
        draw.ellipse((c - r, c - r, c + r, c + r), outline=255, width=width)


def rune(name, char, radius, picture_radius, big):
    for state, ring_color, char_color in (('ink', INK, INK), ('lit', GOLD, WHITE)):
        p = Disc(picture_radius)
        _, d = p.layer(ring_color)
        p.ring(d, radius, 10)
        p.ring(d, radius - .1, 5)
        if big:
            p.ring(d, radius - .27, 5)
            for i in range(8):
                d.line([p.at(radius - .1, 45 * i), p.at(radius - .27, 45 * i)], fill=255, width=7)
        _, d = p.layer(char_color)
        d.text((p.middle, p.middle), char, fill=255, anchor='mm', stroke_width=3 if big else 1,
               font=ImageFont.truetype(FONT, int(UNIT * (.92 if big else .56))))
        p.save(f'{name}_{state}', glow=state == 'lit')


def trigrams():
    p = Disc(2.8)
    _, d = p.layer(JADE)
    p.ring(d, 2.55, 7)
    p.ring(d, 1.98, 5)
    _, d = p.layer(GOLD)
    for i, bars in enumerate((7, 6, 5, 4, 0, 1, 2, 3)):
        a = math.radians(45 * i)
        out, side = (math.cos(a), -math.sin(a)), (math.sin(a), math.cos(a))
        for k in range(3):
            r = UNIT * (2.13 + k * .135)
            for s0, s1 in ((-.24, .24),) if bars >> k & 1 else ((-.24, -.05), (.05, .24)):
                d.line([(p.middle + out[0] * r + side[0] * UNIT * s, p.middle + out[1] * r + side[1] * UNIT * s)
                        for s in (s0, s1)], fill=255, width=12)
        x, y = p.at(2.27, 45 * i + 22.5)
        d.ellipse((x - 13, y - 13, x + 13, y + 13), outline=255, width=4)
    p.save('circle_trigrams')


def star():
    p = Disc(1.95)
    image, d = p.layer(GOLD)
    p.ring(d, 1.72, 5)
    for i in range(12):
        d.line([p.at(1.72, 30 * i), p.at(1.72, 30 * (i + 5))], fill=255, width=4)
    d.ellipse((*(p.middle - UNIT,) * 2, *(p.middle + UNIT,) * 2), fill=0)  # room for the central rune
    p.save('circle_star')


def band():
    """The outer ring, unrolled: one character every 128 pixels, 1.6 blocks high, outside at the top."""
    cell, height = 128, 256
    scale, base = height / 1.6, height * .9 / 1.6
    p = Picture(cell * len(BAND_TEXT), height)
    _, d = p.layer(GOLD)
    for offset, width in ((-.32, 6), (.32, 8), (.42, 4)):
        y = base - offset * scale
        d.rectangle((0, y - width / 2, p.size[0], y + width / 2), fill=255)
    for i in range(2 * len(BAND_TEXT)):
        top = base - (.62 if i % 4 == 0 else .52) * scale
        d.rectangle((i * cell / 2 + 30, top, i * cell / 2 + 33, base - .42 * scale), fill=255)
    _, d = p.layer(JADE)
    for i, char in enumerate(BAND_TEXT):
        d.text(((i + .5) * cell, base), char, fill=255, anchor='mm', stroke_width=1,
               font=ImageFont.truetype(FONT, 56))
    p.save('circle_band', wrap=True)


def lines(name, kinds, whiteness=.55):
    """Glowing lines, one per quarter of the picture. A kind is a colour, a width and a strength."""
    rows = []
    for color, width, power in kinds:
        y = np.abs(np.arange(64) - 31.5)
        sharp = np.clip(width / 2 + .5 - y, 0, 1)
        glow = .6 * np.exp(-(y / 7) ** 2) + .25 * np.exp(-(y / 14) ** 2)
        glow *= np.clip((31.5 - y) / 8, 0, 1)
        white = whiteness * sharp[:, None]
        rgb = np.array(color) * (1 - white) + 255 * white
        rows.append(np.dstack([np.repeat(rgb[:, None], 16, 1), np.repeat(np.maximum(sharp, glow)[:, None], 16, 1)
                               * 255 * power]))
    Image.fromarray(np.vstack(rows).clip(0, 255).astype(np.uint8)).save(f'{OUT}/{name}.png')


def wisps(name, color):
    """Light rising from the outer ring."""
    rng, w, h = np.random.default_rng(5), 1024, 128
    a = np.repeat(np.linspace(0, 1, h)[:, None] ** 5 * .45, w, 1)
    for _ in range(300):
        x, height = rng.integers(w), int(rng.integers(12, h) * rng.random() ** .6) + 4
        ray = np.linspace(0, 1, height) ** 1.6 * rng.uniform(.3, .85)
        columns = slice(x, x + rng.integers(1, 3))
        a[-height:, columns] = np.maximum(a[-height:, columns], ray[:, None])
    Image.fromarray(np.dstack([np.full_like(a, c) for c in color] + [a * 255]).astype(np.uint8)).save(
        f'{OUT}/{name}.png')


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    rune('rune_corner', '靈', .5, .8, False)
    rune('rune_center', '陣', .95, 1.3, True)
    trigrams()
    star()
    band()
    lines('circle_lines', ((WHITE, 4, 1), (JADE, 3, 1), (GOLD, 3, 1), (JADE, 2, .5)))
    wisps('circle_wisps', (150, 255, 222))
