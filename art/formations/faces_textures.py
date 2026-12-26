"""Paints the powers of the fusions Thousand Faces and Blood Army. Needs Pillow, NumPy and the SimSun font."""
import math

import numpy as np
from PIL import Image

import circle_textures
from blood_textures import BLOOD, DARK, PALE
from circle_textures import UNIT, Disc, Picture
from fusion_textures import name
from labyrinth_textures import CREAM
from mist_textures import LILAC, PEARL

VIOLET = (108, 92, 178)
# Boxes of the skin of a player: corner in the picture, width, height, depth, and height of its feet in the body
SKIN_BOXES = ((0, 0, 8, 8, 8, 24), (16, 16, 8, 12, 4, 12), (40, 16, 4, 12, 4, 12), (32, 48, 4, 12, 4, 12),
              (0, 16, 4, 12, 4, 0), (16, 48, 4, 12, 4, 0))


def save(name, rgb, alpha, scale=1):
    """Saves a picture made of large pixels, from arrays between 0 and 1 (alpha) and 0 and 255 (colours)."""
    pixels = np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)
    h, w = alpha.shape
    Image.fromarray(pixels).resize((w * scale, h * scale), Image.NEAREST).save(f'{circle_textures.OUT}/{name}.png')


def noise(rng, size, cells):
    """Soft spots that go on from one side of a square picture to the other."""
    result = np.zeros((size, size))
    for count, power in cells:
        grid = np.pad(rng.random((count, count)), 2, 'wrap')
        wide = Image.fromarray((grid * 255).astype(np.uint8)).resize(((count + 4) * size // count,) * 2, Image.BICUBIC)
        start = 2 * size // count
        result += np.asarray(wide, float)[start:start + size, start:start + size] / 255 * power
    return (result - result.min()) / np.ptp(result)


def silhouette():
    """The skin that hides who a player is: no face, pale at the top and fading into mist at the feet."""
    rng = np.random.default_rng(7)
    rgb, alpha = np.zeros((64, 64, 3)), np.zeros((64, 64))
    for u, v, w, h, d, feet in SKIN_BOXES:
        for y in range(d + h):
            for x in range(2 * (w + d)):
                if y < d and not d <= x < d + 2 * w:
                    continue
                high = (feet + (h if y < d else h - (y - d) - .5)) / 32
                high = np.clip(high + rng.uniform(-.05, .05), 0, 1)
                light = high ** 1.3
                rgb[v + y, u + x] = np.array(VIOLET) * (1 - light) + np.array(PEARL) * light
                alpha[v + y, u + x] = .3 + .62 * min(1, high * 1.7)
    # Where a face should be: only a shade, like under a hood
    for y in range(1, 8):
        for x in range(1, 7):
            edge = min(x - .5, 6.5 - x, y, 8 - y) / 3
            rgb[8 + y, 8 + x] = rgb[8 + y, 8 + x] * (1 - .5 * edge) + np.array(VIOLET) * .5 * edge
    save('faces_silhouette', rgb, alpha)


def aura():
    """Mist rising from a silhouette, made of large pixels. White to take a colour."""
    w, h = 48, 64
    rng = np.random.default_rng(9)
    y, x = np.mgrid[0:h, 0:w]
    thick = np.zeros((h, w))
    for _ in range(95):
        up = rng.random() ** 1.5
        middle = w / 2 + math.sin(up * 9) * 3 + rng.normal(0, 5 * (1 - up * .5))
        r = rng.uniform(3, 7) * (1 - .55 * up)
        puff = np.clip(1 - ((x - middle) ** 2 + ((y - (h - 8 - up * 46)) * .7) ** 2) / r ** 2, 0, 1)
        thick = np.maximum(thick, puff * (1 - .75 * up))
    steps = np.round(np.clip(thick * 1.25, 0, 1) * 5) / 5
    save('faces_aura', np.full((h, w, 3), 255.), steps * .7, 4)


def bewilder():
    """Turns over the head of a monster that no longer knows who its enemies are."""
    p = Disc(.5)
    for color, shift, width in ((LILAC, 0, 13), (CREAM, 180, 9)):
        _, d = p.layer(color)
        points = [p.at(.05 + .33 * t, shift + 420 * t) for t in np.linspace(0, 1, 60)]
        for i, (a, b) in enumerate(zip(points, points[1:])):
            d.line([a, b], fill=255, width=max(3, int(width * (1 - i / 75))))
        x, y = p.at(.4, shift + 78)
        d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=255)
    p.save('faces_bewilder', whiteness=.4)


def steps():
    """Two steps left by a false double, going to the right. White to take a colour."""
    p = Picture(256, 128)
    _, d = p.layer((255, 255, 255))
    for x, y in ((64, 38), (192, 90)):
        d.rounded_rectangle((x - 6, y - 15, x + 32, y + 15), 13, fill=255)
        d.rounded_rectangle((x - 34, y - 11, x - 14, y + 11), 9, fill=255)
    p.save('faces_steps', whiteness=.2)


def blood_skin():
    """Veins over a dark red, laid over the own skin of any creature: it has no top and goes on over its sides."""
    size = 128
    rng = np.random.default_rng(31)
    spots = np.round(noise(rng, size, ((8, 1), (16, .6), (32, .35))) * 5) / 5
    paths = np.minimum(*(np.abs(noise(rng, size, ((8, 1), (16, .6), (32, .2))) - .5) for _ in range(2)))
    vein, halo = paths < .012, np.clip(1 - paths / .06, 0, 1)
    red = np.array(DARK) * (1 - spots[..., None]) + np.array(BLOOD) * spots[..., None]
    rgb = red * (1 - halo[..., None]) + np.array((255, 30, 44)) * halo[..., None]
    rgb[vein] = np.array(PALE)
    save('army_skin', rgb, np.where(vein, 1, .5 + .4 * halo))


def pool():
    """The seal that opens under a dead enemy: claws closing on it, inside a ring that drips outwards."""
    p = Disc(1.9)
    _, d = p.layer(DARK)
    for radius in (.4, .62, .84):
        p.ring(d, radius, 7)
    _, d = p.layer(BLOOD)
    p.ring(d, 1.3, 14)
    p.ring(d, 1.12, 5)
    for i in range(20):
        a, long = 18 * i, (.36, .12, .24, .16)[i % 4]
        d.line([p.at(1.3, a), p.at(1.3 + long, a)], fill=255, width=9)
        x, y = p.at(1.3 + long, a)
        d.ellipse((x - 10, y - 10, x + 10, y + 10), fill=255)
    for i in range(6):
        sides = [[], []]
        for t in np.linspace(0, 1, 21):
            for side, s in zip(sides, (-1, 1)):
                side.append(p.at(1.1 - .85 * t, 60 * i + 46 * t * t + s * 11 * (1 - t) ** .8))
        d.polygon(sides[0] + sides[1][::-1], fill=255)
    p.save('army_pool', whiteness=.12)


def threads():
    """Threads and drops that lift the dead. The picture goes on over its sides, and upwards."""
    w, h = 512, 512
    rng = np.random.default_rng(14)
    p = Picture(w, h)
    _, d = p.layer(BLOOD)
    for i in range(9):
        x, wave, turn = (i + .5) * w / 9, rng.uniform(8, 20), rng.uniform(0, 6)
        points = [(x + wave * math.sin(math.tau * y / h + turn), y) for y in range(-20, h + 21, 8)]
        d.line(points, fill=255 if i % 3 == 0 else 150, width=(9, 4, 5)[i % 3], joint='curve')
        for _ in range(3):
            y, r = rng.uniform(20, h - 20), rng.uniform(5, 10)
            cx = x + wave * math.sin(math.tau * y / h + turn)
            d.polygon([(cx - r, y), (cx, y - r * 2), (cx + r, y), (cx, y + r)], fill=255)
    p.save('army_threads', wrap=True, whiteness=.2)


def blade():
    """The sabre of a blood warrior, its point up."""
    w, h = 256, 768
    p = Picture(w, h)
    back = [(118 + 74 * t ** 2.2, 560 - 510 * t) for t in np.linspace(0, 1, 30)]
    edge = [(150 + 42 * t ** 2.2 + 44 * math.sin(math.pi * t ** .8), 560 - 510 * t) for t in np.linspace(0, 1, 30)]
    _, d = p.layer(DARK)
    d.polygon(back + edge[::-1], fill=235)
    _, d = p.layer(BLOOD)
    d.line(back + edge[::-1] + back[:1], fill=255, width=11, joint='curve')
    d.line([(134, 566), (134, 712)], fill=255, width=17)
    d.line([(84, 560), (184, 580)], fill=255, width=17)
    d.ellipse((120, 704, 148, 732), fill=255)
    _, d = p.layer(PALE)
    d.line(edge[2:], fill=255, width=6, joint='curve')
    p.save('army_blade', whiteness=.25)


if __name__ == '__main__':
    name('fusion_thousand_faces', '迷霧', CREAM)
    name('fusion_blood_army', '血牢', PALE)
    silhouette()
    aura()
    bewilder()
    steps()
    blood_skin()
    pool()
    threads()
    blade()
