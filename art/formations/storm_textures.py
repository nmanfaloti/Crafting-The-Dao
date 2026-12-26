"""Paints the powers of three fusions: the Storm of Swords, the Guardian Phoenix and the Celestial Colossus.

Needs Pillow, NumPy and the SimSun font.
"""
import math

import numpy as np

from circle_textures import UNIT, Disc, Picture
from fusion_textures import GOLD, WHITE, crooked, name

FLAME, FIRE, PALE = (255, 92, 24), (255, 150, 36), (255, 240, 196)
ROSE, AZURE, JADE, SUN = (255, 176, 168), (96, 176, 255), (75, 227, 171), (255, 224, 110)


# ---------------------------------------------------------------------------------------------- Storm of Swords
def blade(d, x, y, angle, length, shift=0):
    """A sword: its middle, where it points to (0 to the right, 90 up) and its length, in pixels."""
    a = math.radians(angle)

    def at(along, side):
        return (x + shift + length * (along * math.cos(a) + side * math.sin(a)),
                y - length * (along * math.sin(a) - side * math.cos(a)))
    width = max(3, int(length / 60))
    outline = [at(-.22, -.04), at(.38, -.04), at(.5, 0), at(.38, .04), at(-.22, .04)]
    d.polygon(outline, fill=120)
    d.line(outline, fill=255, width=width, joint='curve')
    d.line([at(-.2, 0), at(.4, 0)], fill=230, width=max(2, width // 2))
    d.line([at(-.18, -.115), at(-.23, 0), at(-.18, .115)], fill=255, width=width * 2, joint='curve')
    d.line([at(-.23, 0), at(-.44, 0)], fill=255, width=width * 2)
    cx, cy = at(-.47, 0)
    r = length * .03
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=255, width=width)


def sword_wall():
    """Eight blocks of the wall, four high, white to take a colour. It goes on from one end to the other."""
    w, h = 2048, 1024
    rng = np.random.default_rng(4)
    p = Picture(w, h)
    _, d = p.layer(WHITE)
    for _ in range(46):  # Wind behind the swords
        x, y, long = rng.uniform(0, w), rng.uniform(60, h - 40), rng.uniform(160, 520)
        rise, level, width = rng.uniform(-.09, .02) * long, int(rng.uniform(60, 150)), int(rng.uniform(3, 7))
        for shift in (-w, 0, w):
            d.line([(x + shift + long * t, y + rise * math.sin(math.pi * t)) for t in np.linspace(0, 1, 16)],
                   fill=level, width=width)
    swords = []
    for i in range(8):  # Small ones flying above
        swords += [((i + .5) * w / 8 + rng.uniform(-30, 30), 170 + 95 * (i % 2) + rng.uniform(-20, 20),
                    rng.uniform(6, 18), 340)]
    for i in range(12):  # Large ones standing below
        swords += [((i + .5) * w / 12 + rng.uniform(-12, 12), 670 + 50 * (i % 2), 62 + rng.uniform(-6, 6), 620)]
    for x, y, angle, length in swords:
        for shift in (-w, 0, w):
            blade(d, x, y, angle, length, shift)
    p.save('sword_wall', wrap=True, whiteness=.4)


# --------------------------------------------------------------------------------------------- Guardian Phoenix
def plume(d, start, end, width, bend, fill=100, outline=255, line=6):
    """A feather between two places: its outline and its middle line. bend: how far it curves, for its length."""
    (x0, y0), (x1, y1) = start, end
    dx, dy = x1 - x0, y1 - y0
    long = math.hypot(dx, dy)
    left, right, middle = [], [], []
    for k in range(25):
        t = k / 24
        off = bend * long * math.sin(math.pi * t * .5) ** 2 * (1 - .35 * t)
        half = width * math.sin(math.pi * min(1, t * .93 + .07) ** .75)
        x, y = x0 + dx * t - dy / long * off, y0 + dy * t + dx / long * off
        middle.append((x, y))
        left.append((x - dy / long * half, y + dx / long * half))
        right.append((x + dy / long * half, y - dx / long * half))
    shape = left + right[::-1]
    d.polygon(shape, fill=fill)
    d.line(shape + shape[:1], fill=outline, width=line, joint='curve')
    d.line(middle[1:20], fill=int(outline * .75), width=max(2, line // 2))
    return shape


def edge(t):
    """The front edge of the wing, from the body to its tip."""
    points = ((40, 470), (330, 210), (660, 150), (960, 200), (1130, 280))
    x = t * (len(points) - 1)
    i = min(int(x), len(points) - 2)
    a, b = points[i], points[i + 1]
    s = x - i
    return a[0] + (b[0] - a[0]) * s, a[1] + (b[1] - a[1]) * s


def phoenix_wing():
    """A wing spread, the body on its left and the front at the top. The other one is the same, turned over."""
    p = Picture(1536, 1024)
    flame_image, flame = p.layer(FLAME)
    count = 17
    for i in range(count):  # The long feathers, from the body to the tip
        t = i / (count - 1)
        x, y = edge(.06 + .92 * t)
        a = math.radians(98 - 84 * t ** 1.5)
        long = 400 + 210 * math.sin(math.pi * min(1, t * .85 + .12)) - 370 * max(0, t - .72)
        plume(flame, (x, y + 30), (x + long * math.cos(a), y + 30 + long * math.sin(a)), 40, -.13, 95, line=7)
    fire_image, fire = p.layer(FIRE)
    pale_image, pale = p.layer(PALE)
    for draw, first, long, wide in ((fire, .04, 275, 31), (pale, .03, 135, 24)):  # The short ones over them
        others = [other for other in (flame, fire) if other is not draw]
        for i in range(count):
            t = i / (count - 1)
            x, y = edge(first + .9 * t)
            a = math.radians(96 - 78 * t ** 1.5)
            size = long * (1 - .3 * t)
            shape = plume(draw, (x, y + 8), (x + size * math.cos(a), y + 8 + size * math.sin(a)), wide, -.1, 130)
            for other in others:
                other.polygon(shape, fill=0)
    pale.line([edge(t) for t in np.linspace(0, 1, 40)], fill=255, width=20, joint='curve')
    p.save('phoenix_wing', whiteness=.35)


def phoenix_body():
    """The body from the beak, at the top, to where the tail begins. The same from above and from the side."""
    w, h, c = 512, 1536, 256
    p = Picture(w, h)
    _, d = p.layer(FLAME)
    for angle, long in ((-26, 380), (26, 380), (-13, 440), (13, 440), (0, 470)):  # Short feathers of the tail
        a = math.radians(90 + angle)
        plume(d, (c, 1010), (c + long * math.cos(a), 1010 + long * math.sin(a)), 40, 0, 110)
    half = ((232, 0), (262, 32), (312, 50), (362, 38), (420, 25), (490, 28), (580, 76), (690, 106), (810, 96),
            (940, 62), (1090, 26), (1130, 0))
    outline = [(c - x, y) for y, x in half] + [(c + x, y) for y, x in half[::-1]]
    d.polygon(outline, fill=0)
    _, gold = p.layer(FIRE)
    gold.polygon(outline, fill=150)
    gold.line(outline, fill=255, width=9, joint='curve')
    _, pale = p.layer(PALE)
    for row, y in enumerate(range(540, 1010, 56)):  # Its breast, covered with small feathers
        wide = np.interp(y, [a for a, _ in half], [b for _, b in half]) - 16
        many = 3 if row % 2 else 2
        step = 2 * wide / many
        for i in range(many):
            x = c - wide + step * (i + .5)
            pale.arc((x - step / 2, y - 24, x + step / 2, y + 24), 0, 180, fill=230, width=6)
    pale.polygon([(c - 26, 268), (c, 160), (c + 26, 268)], fill=255)  # Beak
    for s in (-1, 1):
        pale.ellipse((c + s * 24 - 9, 302, c + s * 24 + 9, 322), fill=255)
        for lean, long in ((16, 190), (34, 160), (54, 120)):  # Crest
            a = math.radians(90 - s * lean)
            tip = c + s * 14 + long * math.cos(a) * 1.3, 330 + long * math.sin(a)
            pale.line([(c + s * 14, 330), ((c + tip[0]) / 2 + s * 24, 350 + long * .3), tip], fill=255, width=7,
                      joint='curve')
            pale.ellipse((tip[0] - 11, tip[1] - 11, tip[0] + 11, tip[1] + 11), fill=255)
    p.save('phoenix_body', whiteness=.35)


def phoenix_streamer():
    """One of the long feathers of its tail, with an eye at its end. The body is at the top."""
    w, h, c = 320, 2048, 160
    p = Picture(w, h)
    _, flame = p.layer(FLAME)
    for i in range(26):  # Barbs like little flames
        y = 90 + i * 57
        long = 38 + 62 * (i / 25) ** 1.3
        for s in (-1, 1):
            plume(flame, (c, y), (c + s * long, y + 130 + long * .5), 13, s * .16, 120, line=5)
    plume(flame, (c, 1480), (c, 1990), 124, 0, 110, line=9)
    _, gold = p.layer(FIRE)
    gold.line([(c, 20), (c, 1560)], fill=255, width=13)
    for r, fill in ((78, 0), (50, 150)):
        gold.ellipse((c - r, 1690 - r * 1.25, c + r, 1690 + r * 1.25), outline=255, fill=fill, width=11)
    _, pale = p.layer(PALE)
    pale.ellipse((c - 23, 1690 - 32, c + 23, 1690 + 32), fill=255)
    p.save('phoenix_streamer', whiteness=.35)


def shield_hit():
    """What lights up in the shield around a shot that it stops."""
    p = Disc(2)
    size = .36
    for color, reach, width, power in ((AZURE, 1.75, 7, 1), (WHITE, .95, 9, 1)):
        _, d = p.layer(color)
        for row in range(-4, 5):
            for column in range(-5, 6):
                x, y = (column + row % 2 / 2) * size * math.sqrt(3), row * size * 1.5
                far = math.hypot(x, y)
                if far < reach:
                    level = int(255 * power * (1 - .8 * far / reach))
                    d.polygon([(p.middle + UNIT * (x + size * .92 * math.sin(math.radians(60 * i))),
                                p.middle + UNIT * (y + size * .92 * math.cos(math.radians(60 * i)))) for i in range(6)],
                              fill=int(level * .28), outline=level, width=width)
    _, d = p.layer(GOLD)
    for i in range(12):
        d.line([p.at(.2, 30 * i), p.at(.62 if i % 2 else .42, 30 * i)], fill=255, width=8)
    p.save('shield_hit', whiteness=.45)


# ------------------------------------------------------------------------------------------- Celestial Colossus
def colossus_eye():
    """The Eye on its forehead: lids, rays and an iris with an upright pupil."""
    p = Picture(1024, 640)
    cx, cy = 512, 330

    def lid(wide, high, side):
        return [(cx - wide * math.cos(math.pi * t), cy - side * high * math.sin(math.pi * t))
                for t in np.linspace(0, 1, 40)]

    _, d = p.layer(FIRE)
    for i in range(11):
        a = math.radians(180 / 10 * i)
        long = 1.5 if i % 2 else 1.28
        d.line([(cx - 330 * math.cos(a) * 1.13, cy - 178 * math.sin(a) * 1.2),
                (cx - 330 * math.cos(a) * (1.13 + (long - 1) * .5), cy - 178 * math.sin(a) * long)], fill=255, width=12)
    _, d = p.layer(GOLD)
    d.polygon(lid(330, 178, 1) + lid(330, 178, -1)[::-1], fill=70)
    d.line(lid(330, 178, 1), fill=255, width=26, joint='curve')
    d.line(lid(330, 178, -1), fill=255, width=20, joint='curve')
    _, d = p.layer(SUN)
    d.ellipse((cx - 138, cy - 138, cx + 138, cy + 138), fill=170, outline=255, width=16)
    _, d = p.layer(WHITE)
    d.polygon([(cx, cy - 122), (cx + 34, cy), (cx, cy + 122), (cx - 34, cy)], fill=255)
    p.save('colossus_eye', whiteness=.5)


def colossus_ray():
    """Two blocks of the ray, white to take a colour. It goes on from one end to the other."""
    w, h = 1024, 256
    p = Picture(w, h)
    _, d = p.layer(WHITE)
    d.rectangle((-9, h / 2 - 17, w + 9, h / 2 + 17), fill=255)
    for shift in (0, math.pi):  # Two threads winding around it
        d.line([(x, h / 2 + 62 * math.sin(math.tau * 2 * x / w + shift)) for x in range(-40, w + 41, 8)], fill=210,
               width=7, joint='curve')
    p.save('colossus_ray', wrap=True, whiteness=.4)


def colossus_shock():
    """The ground struck by its fist: a broken ring of stone, and cracks lit from below."""
    rng = np.random.default_rng(9)
    p = Disc(4)
    _, d = p.layer(FIRE)
    for i in range(12):
        a = 30 * i + rng.uniform(-8, 8)
        path = crooked(rng, p.at(.3, a), p.at(rng.uniform(2.4, 3.3), a), .16, 3)
        for j, pair in enumerate(zip(path, path[1:])):
            d.line(pair, fill=255, width=max(4, int(22 * (1 - j / len(path)))))
        d.line(crooked(rng, path[4], p.at(rng.uniform(2.2, 2.9), a + rng.choice((-15, 15))), .16, 2), fill=190, width=6)
    _, d = p.layer(JADE)
    for i in range(16):  # Teeth of the great cogwheel, pushed outwards
        a, out = 22.5 * i, rng.uniform(0, .14)
        d.line([p.at(3.35 + out, a - 9), p.at(3.4 + out, a - 5), p.at(3.68 + out, a - 4), p.at(3.68 + out, a + 4),
                p.at(3.4 + out, a + 5), p.at(3.35 + out, a + 9)], fill=255, width=9, joint='curve')
    p.save('colossus_shock', whiteness=.45)


if __name__ == '__main__':
    name('fusion_sword_storm', '劍海', ROSE)
    name('fusion_phoenix', '鳳翼', FIRE)
    name('fusion_colossus', '天衛', JADE)
    sword_wall()
    phoenix_wing()
    phoenix_body()
    phoenix_streamer()
    shield_hit()
    colossus_eye()
    colossus_ray()
    colossus_shock()
