"""Paints the World in a Grain of Sand: its portal, its seal and the sky of the secret room.

Needs Pillow, NumPy and the SimSun font.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import circle_textures
from circle_textures import FONT, Disc
from fusion_textures import name

SAND, WHITE, RED, VIOLET = (255, 222, 150), (255, 246, 226), (255, 70, 50), (164, 82, 255)
SCALE = 2.5  # the frame is looked at from very close: it has more pixels than the circles on the ground
OPENING = 2  # radius of the hole of the portal, in blocks
# "Mount Sumeru holds a mustard seed; a mustard seed holds Mount Sumeru", read from left to right
SAYING = '須彌納芥子芥子納須彌'
FIRST_CHAR, CHAR_STEP = 22, 21.5  # from the grain at the top, in degrees


def turned(char, size, degrees):
    """A character whose top points away from the centre."""
    tile = Image.new('L', (size * 2, size * 2))
    ImageDraw.Draw(tile).text((size, size), char, fill=255, anchor='mm', stroke_width=round(SCALE),
                              font=ImageFont.truetype(FONT, size))
    return tile.rotate(degrees - 90, Image.BICUBIC)


def gate():
    """The round frame of the portal. Its lowest part goes under the floor, so nothing is written there."""
    p = Disc(2.9, SCALE)
    outside = [0, 0, 2 * p.middle, 2 * p.middle]
    for color, hidden in ((RED, (-90, 90)), (VIOLET, (90, 270))):  # Each half has the colour of a formation
        _, d = p.layer(color)
        p.ring(d, OPENING + .52, 9)
        p.ring(d, OPENING + .6, 4)
        for i in range(120):
            a, far = 3 * i, .7 if i % 5 else .76
            d.line([p.at(OPENING + .6, a), p.at(OPENING + far, a)], fill=255, width=round(5 * SCALE))
        d.pieslice(outside, *hidden, fill=0)
    _, d = p.layer(SAND)
    p.ring(d, OPENING + .02, 14)
    p.ring(d, OPENING + .11, 5)
    for i in range(1, 6):  # Small lozenges between the characters
        for side in (-1, 1):
            a = 90 + side * (FIRST_CHAR + CHAR_STEP * (i - .5))
            d.polygon([p.at(OPENING + .25, a), p.at(OPENING + .315, a - 1.4), p.at(OPENING + .38, a),
                       p.at(OPENING + .315, a + 1.4)], fill=255)
    p.save('grain_gate', whiteness=.4)


def saying():
    """What is written on the frame, and the grain at its top. Apart, as it is not mirrored behind the portal."""
    p = Disc(2.9, SCALE)
    image, _ = p.layer(WHITE)
    size = int(p.unit * .38)
    for i, char in enumerate(SAYING):
        place = i - len(SAYING) / 2 + .5
        a = 90 - math.copysign(FIRST_CHAR + CHAR_STEP * (abs(place) - .5), place)
        x, y = p.at(OPENING + .315, a)
        image.paste(255, (int(x - size), int(y - size)), turned(char, size, a))
    _, d = p.layer(WHITE)  # The grain of sand itself, shining at the top
    x, y = p.at(OPENING + .315, 90)
    r, thin = 25 * SCALE, 9 * SCALE
    d.ellipse((x - r, y - r, x + r, y + r), outline=0, width=round(8 * SCALE), fill=255)
    for turn, far in ((0, .4), (90, .52), (180, .4), (270, .4)):
        a = math.radians(turn)
        dx, dy = math.cos(a), -math.sin(a)
        d.polygon([(x + dx * p.unit * far, y + dy * p.unit * far), (x - dy * thin, y + dx * thin),
                   (x + dy * thin, y - dx * thin)], fill=255)
    p.save('grain_saying', whiteness=.4)


def add_dot(alpha, x, y, radius, power, wide=1):
    """A soft round grain. It goes on from the right side of the picture to the left one."""
    h, w = alpha.shape
    reach_x, reach_y = math.ceil(3 * radius * wide), math.ceil(3 * radius)
    columns = np.arange(int(x) - reach_x, int(x) + reach_x + 1)
    rows = np.arange(max(int(y) - reach_y, 0), min(int(y) + reach_y + 1, h))
    far = ((columns - x) / wide) ** 2 + (rows[:, None] - y) ** 2
    place = np.ix_(rows, columns % w)
    alpha[place] = np.maximum(alpha[place], power * np.exp(-far / (2 * radius ** 2)))


def save(name, colors, alpha):
    picture = np.dstack([np.broadcast_to(colors, (*alpha.shape, 3)), alpha * 255])
    Image.fromarray(picture.clip(0, 255).astype(np.uint8)).save(f'{circle_textures.OUT}/{name}.png')


def sand():
    """Fine grains that turn around the portal. The game turns them slowly behind the frame."""
    size = 1160
    rng = np.random.default_rng(17)
    grains = np.zeros((4, size, size))  # One for each colour
    for _ in range(2600):
        arm = rng.integers(5)
        t = rng.random() ** 1.7
        r = OPENING + .1 + t * .8 + rng.normal(0, .05)
        a = math.tau * arm / 5 + 1.5 * t + rng.exponential(.38)
        x, y = (size * (.5 + f * r / 5.8) for f in (math.cos(a), math.sin(a)))
        if 10 < x < size - 10 and 10 < y < size - 10:
            add_dot(grains[rng.choice(4, p=(.55, .2, .15, .1))], x, y, rng.uniform(.8, 2),
                    (1 - t) ** .8 * rng.uniform(.45, 1))
    colors = np.array((SAND, WHITE, (255, 170, 96), (206, 150, 255)))
    save('grain_sand', colors[grains.argmax(0)], grains.max(0))


def veil():
    """The limit of the room, only seen from close: light that comes up from the edge of the floor, with grains."""
    w, h = 1152, 640
    rng = np.random.default_rng(9)
    alpha = np.repeat(.34 * np.linspace(0, 1, h)[:, None] ** 3.2, w, 1)
    for _ in range(420):
        up = rng.random() ** 2.2
        add_dot(alpha, rng.uniform(0, w), (1 - up) * (h - 1), rng.uniform(1, 2.8), rng.uniform(.35, .9) * (1 - up))
    alpha[:8] = 0  # Nothing may be cut at the top
    save('grain_veil', SAND, alpha)


def smooth_noise(rng, w, h, cells):
    """Soft spots that go on from the right side to the left one."""
    small = rng.random((cells // 2, cells))
    small = np.hstack([small[:, -2:], small, small[:, :2]])
    wide = Image.fromarray((small * 255).astype(np.uint8)).resize((w * (cells + 4) // cells, h), Image.BICUBIC)
    start = w * 2 // cells
    return np.asarray(wide, float)[:, start:start + w] / 255


def sky():
    """The whole sky of the room, all around and from under the feet to the top: stars and a river of light."""
    w, h = 3072, 1536
    rng = np.random.default_rng(31)
    y, x = np.mgrid[0:h, 0:w]
    lon, up = math.tau * x / w, 1 - 2 * y / h
    clouds = sum(smooth_noise(rng, w, h, cells) * k for cells, k in ((8, .4), (16, .26), (32, .18), (64, .16)))
    river = up - .42 * np.sin(lon + .6) - .1
    light = np.exp(-(river / .3) ** 2) * np.clip(clouds * 3 - 1.1, 0, 1)
    heart = np.exp(-(river / .13) ** 2) * np.clip(clouds * 4 - 1.9, 0, 1)
    rgb = np.array((9, 8, 26)) + (1 - np.abs(up))[..., None] * np.array((13, 9, 34))
    rgb = rgb + light[..., None] * np.array((44, 36, 92)) + heart[..., None] * np.array((70, 62, 40))
    tints = np.array(((255, 255, 255), (196, 212, 255), (255, 226, 176)))
    stars = np.zeros((3, h, w))  # One for each tint
    crowd = rng.integers(0, (h, w), (9000, 2))
    crowd = crowd[rng.random(len(crowd)) < light[crowd[:, 0], crowd[:, 1]] * .8]
    for places, size, power in ((rng.integers(0, (h, w), (1500, 2)), (.6, 1), 1), (crowd, (.5, .8), .65),
                                (rng.integers(60, (h - 60, w), (70, 2)), (1.3, 1.9), 1)):
        for row, column in places:
            # A pixel is wide and low at the horizon, narrow and high near the top and the bottom
            across = max(math.sqrt(1 - (1 - 2 * (row + .5) / h) ** 2), .15)
            wide = 2 / math.pi / across ** 2
            add_dot(stars[rng.integers(3)], column, row, rng.uniform(*size) * across * 1.5,
                    rng.uniform(.3, 1) * power if power < 1 or size[0] < 1 else 1, wide)
    for tint, shine in zip(tints, stars):
        rgb = np.maximum(rgb, tint * shine[..., None])
    Image.fromarray(rgb.round().clip(0, 255).astype(np.uint8)).save(f'{circle_textures.OUT}/grain_sky.png')

if __name__ == '__main__':
    name('fusion_grain_of_sand', '芥子', SAND)
    gate()
    saying()
    sand()
    veil()
    sky()
