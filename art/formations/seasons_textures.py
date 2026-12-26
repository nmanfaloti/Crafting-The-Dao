"""Paints the Lotus of the Dao and the Four Seasons. Needs Pillow, NumPy and the SimSun font."""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import circle_textures
from circle_textures import FONT, GOLD, JADE, UNIT, Disc, Picture
from fusion_textures import name
from spring_textures import petal

LILAC, MOON = (176, 160, 255), (206, 226, 255)
WHITE, PINK, ROSE, LEAF = (244, 246, 255), (255, 128, 178), (255, 178, 208), (138, 232, 128)
SUN, HEAT, RUST, WHEAT = (255, 214, 96), (255, 138, 52), (240, 92, 40), (255, 196, 84)
FROST, ICE = (150, 214, 255), (226, 246, 255)
SEASONS = '春夏秋冬'
SEASON_COLORS = (ROSE, SUN, HEAT, FROST)
CELL = 128  # of the flying things, while drawing


# --- Lotus of the Dao: a large smooth picture for its model ---

FINE = 2  # The picture is drawn this much larger, then reduced
GHOST = 1  # Alpha around the parts: with 0, the mipmaps of the game would make their edges dark


def ease(low, high, x):
    """From 0 to 1, without any corner."""
    t = np.clip((x - low) / (high - low), 0, 1)
    return t * t * (3 - 2 * t)


def mixed(a, b, share):
    return np.array(a, float) * (1 - share[..., None]) + np.array(b, float) * share[..., None]


def blade(width, height, base, middle, tip, vein, rim, veins):
    """A petal, its tip at the top. Its colours go from its base to its tip, with veins that fade."""
    width, height = width * FINE, height * FINE
    y, x = np.mgrid[0:height, 0:width]
    up = np.clip((1 - (y + .5) / height - .02) / .955, 0, 1.03)
    side = ((x + .5) / width * 2 - 1) / .93
    # Narrow at its base, the widest a little over its middle, then a tip that ends in a point
    wide = np.where(up < .52, .26 + .74 * np.sin(math.pi / 2 * np.minimum(up / .52, 1)) ** 1.15,
                    np.cos(math.pi / 2 * np.clip((up - .52) / .48, 0, 1)) ** .82)
    across = np.abs(side) / np.maximum(wide, .004)
    slope = np.abs(np.gradient(wide, axis=0)) * width / 2
    inside = (wide - np.abs(side)) * width / 2 / np.sqrt(1 + slope ** 2)  # Pixels to the edge
    color = mixed(base, middle, ease(0, .55, up + .12 * across ** 2))
    color = mixed(color, tip, ease(.42, 1, up + .22 * across ** 3))
    # The light along its middle, and its soft edge
    color = mixed(color, (255, 255, 255), .26 * np.exp(-(side / .16) ** 2) * ease(1, .25, up))
    for count, thick, strength in ((veins, 1.5 * FINE, .42), (veins * 2 + 1, .9 * FINE, .2)):
        place = np.clip(across, 0, 1) ** .9 * count
        step = np.maximum(wide * width / 2 / count, .5)
        near = np.abs(place - np.round(place)) * step
        fade = ease(.98, .35, up) * ease(0, .08, up) * ease(1, .72, across)
        color = mixed(color, vein, strength * np.exp(-(near / thick) ** 2) * fade)
    color = mixed(color, rim, .6 * np.exp(-(np.maximum(inside, 0) / (4.5 * FINE)) ** 1.3))
    return np.dstack([color, 255 * ease(-1.5 * FINE, 1.5 * FINE, inside) * ease(1.004, .985, up)])


def pad(size):
    """A round leaf seen from above, with its notch and veins that part in two."""
    size *= FINE
    y, x = np.mgrid[0:size, 0:size] - (size - 1) / 2
    r, a = np.hypot(x, y) / size * 2 / .96, np.arctan2(y, x)
    edge = 1 + .012 * np.sin(9 * a) + .008 * np.sin(17 * a + 1)
    color = mixed((38, 142, 104), (62, 188, 128), ease(0, .95, r))
    color = mixed(color, (24, 112, 88), .35 * (.5 + .5 * np.cos(12 * a)) * ease(.1, .8, r))
    for count, first, strength in ((12, 0, .75), (24, .5, .5), (48, .74, .35)):
        turn = a / math.tau * count
        near = np.abs(turn - np.round(turn)) / count * math.tau * r * size / 2
        fade = ease(first, first + .16, r) * ease(1, .86, r)
        color = mixed(color, (150, 236, 182), strength * fade * np.exp(-(near / (1.5 * FINE * (1.25 - .6 * r))) ** 2))
    color = mixed(color, (164, 246, 198), .8 * np.exp(-(np.maximum(edge - r, 0) * size / 2 / (6 * FINE)) ** 1.4))
    color = mixed(color, (170, 246, 200), ease(.09, .03, r))
    notch = (np.abs(a) * r - .2 * np.clip(r - .1, 0, 1)) * size / 2  # Pixels to its sides
    color = mixed(color, (164, 246, 198), .7 * np.exp(-(np.maximum(notch, 0) / (5 * FINE)) ** 1.4) * ease(.1, .2, r))
    inside = np.minimum((edge - r) * size / 2, np.where(r > .1, notch, size))
    return np.dstack([color, 255 * ease(-1.5 * FINE, 1.5 * FINE, inside)])


def heart(size):
    """The golden heart seen from above, with its seeds."""
    size *= FINE
    y, x = np.mgrid[0:size, 0:size] - (size - 1) / 2
    r = np.hypot(x, y) / size * 2 / .95
    color = mixed((255, 226, 130), (246, 178, 66), ease(0, .85, r))
    color = mixed(color, (255, 244, 190), ease(.8, .96, r))
    for ring, count in ((0, 1), (.36, 6), (.68, 12)):
        for i in range(count):
            turn = math.tau * (i + .25) / count
            dx, dy = x / size * 2 - ring * math.cos(turn), y / size * 2 - ring * math.sin(turn)
            near = np.hypot(dx, dy)
            color = mixed(color, (196, 128, 40), .6 * ease(.115, .07, near))
            color = mixed(color, (134, 184, 92), ease(.082, .066, near))
            color = mixed(color, (222, 246, 170), .8 * ease(.045, 0, np.hypot(dx + .022, dy + .026)))
    return np.dstack([color, 255 * ease(1, .975, r)])


def threads(size, count):
    """Golden threads that stand around the heart, each with a light tip."""
    size *= FINE
    y, x = np.mgrid[0:size, 0:size] / size
    up, alpha = 1 - y, np.zeros((size, size))
    color = mixed((240, 150, 50), (255, 222, 130), ease(0, .8, up))
    for i in range(count):
        top = (.84, .7, .9, .76)[i % 4]
        middle = (i + .5) / count + .035 * math.sin(2.4 * i + 1) * up ** 2
        thread = ease(.016, .008, np.abs(x - middle)) * ease(top, top - .02, up)
        tip = ease(1, .7, np.hypot((x - middle) / .034, (up - top) / .075))
        color = mixed(color, (255, 246, 200), tip)
        alpha = np.maximum(alpha, np.maximum(thread, tip))
    return np.dstack([color, 255 * alpha])


def stem(width, height):
    """Its two sides are the same, as it goes all around."""
    y, x = np.mgrid[0:height * FINE, 0:width * FINE] / FINE
    turn = x / width * math.tau
    color = mixed((64, 168, 118), (124, 222, 162), .5 + .3 * np.cos(4 * turn) + .2 * np.cos(9 * turn))
    color = mixed(color, (40, 128, 96), .45 * ease(.35, 1, y / height))
    return np.dstack([color, np.full(x.shape, 255.)])


def reduced(part):
    """Without any dark or light line around it: the colours count as much as they show, and go on around the part."""
    alpha = part[..., 3:] / 255 + 1e-4
    solid = part[..., :3] * alpha
    small = lambda a: a.reshape(a.shape[0] // FINE, FINE, a.shape[1] // FINE, FINE, -1).mean((1, 3))
    alpha_small = small(alpha)
    return np.dstack([small(solid) / alpha_small, np.maximum(alpha_small * 255, GHOST)])


def lotus_atlas():
    """All that the model of the lotus uses."""
    sheet = np.zeros((1024, 1024, 4))
    sheet[..., 3] = GHOST
    parts = {
        (0, 0): blade(256, 512, (255, 246, 232), (232, 196, 255), (184, 112, 248), (146, 96, 226), (255, 240, 255), 5),
        (256, 0): blade(256, 512, (255, 232, 176), (255, 202, 232), (236, 146, 244), (212, 122, 206), (255, 244, 252), 5),
        (512, 0): blade(256, 512, (62, 164, 116), (84, 194, 134), (142, 234, 170), (38, 124, 94), (196, 255, 214), 4),
        (768, 0): stem(64, 512),
        (832, 0): threads(192, 4),
        (0, 512): pad(512),
        (512, 512): heart(256),
    }
    for (x, y), part in parts.items():
        small = reduced(part)
        sheet[y:y + small.shape[0], x:x + small.shape[1]] = small
    Image.fromarray(sheet.clip(0, 255).round().astype(np.uint8)).save(f'{circle_textures.OUT}/dao_lotus.png')


def dao_name():
    """Its two characters stay on both sides of the stem."""
    p = Disc(.95)
    _, d = p.layer(GOLD)
    size = int(UNIT * .68)
    for i, char in enumerate('天禪'):
        d.text((p.middle + (i - .5) * size * 1.34, p.middle), char, fill=255, anchor='mm', stroke_width=3,
               font=ImageFont.truetype(FONT, size))
    p.save('fusion_dao_lotus', whiteness=.6)


def dao_water():
    """The still water under the lotus: rings, and drops of Qi that come to the middle."""
    p = Disc(3.6)
    _, d = p.layer(LILAC)
    p.ring(d, 3.4, 5)
    _, d = p.layer(JADE)
    for i in range(48):
        a, long = 7.5 * i, (.3, .1, .18, .1)[i % 4]
        d.line([p.at(3.4, a), p.at(3.4 - long, a)], fill=230, width=5)
    _, d = p.layer(MOON)
    rng = np.random.default_rng(4)
    for r in (2.3, 2.65, 2.95):
        for i in range(5):
            a, box = rng.uniform(0, 360), (p.middle - UNIT * r, p.middle - UNIT * r, p.middle + UNIT * r, p.middle + UNIT * r)
            d.arc(box, a, a + rng.uniform(18, 48), fill=150, width=5)
    p.save('dao_water', whiteness=.3)


def glow_ball(file, color, power):
    """A soft light, turned to the player."""
    y, x = np.mgrid[0:64, 0:64] - 31.5
    r = np.clip(np.hypot(x, y) / 31.5, 0, 1)
    level = (1 - r) ** power
    rgb = np.array(color) * (1 - level[..., None] * .6) + 255 * .6 * level[..., None]
    Image.fromarray(np.dstack([rgb, level * 255]).astype(np.uint8)).save(f'{circle_textures.OUT}/{file}.png')


def pearl(file):
    """A ball of light with a soft edge, and its halo."""
    y, x = np.mgrid[0:256, 0:256] - 127.5
    r = np.hypot(x, y) / 127.5
    ball, halo = ease(.32, .2, r), .55 * np.clip(1 - r, 0, 1) ** 2.6
    level = np.maximum(ball, halo + (1 - halo) * ball)
    Image.fromarray(np.dstack([np.full((256, 256, 3), 255.), level * 255]).round().astype(np.uint8)).save(
        f'{circle_textures.OUT}/{file}.png')


# --- Four Seasons ---

def season_wheel():
    """Around the seal: four bows, open where the ribbon and the edges of the zones go through."""
    p = Disc(2.75)
    _, d = p.layer(WHITE)
    for r, width in ((2.6, 8), (2.46, 4), (1.88, 5)):
        for quarter in range(4):
            box = (p.middle - UNIT * r, p.middle - UNIT * r, p.middle + UNIT * r, p.middle + UNIT * r)
            d.arc(box, 90 * quarter + 16, 90 * quarter + 74, fill=255, width=width)
    for quarter in range(4):
        for a in (16, 74):
            d.line([p.at(1.88, 90 * quarter + a), p.at(2.6, 90 * quarter + a)], fill=255, width=6)
    p.save('season_wheel', whiteness=.4)


def season_names():
    """The four characters side by side, each one in its colour."""
    p = Picture(256 * 4, 256)
    for i, (char, color) in enumerate(zip(SEASONS, SEASON_COLORS)):
        _, d = p.layer(color)
        d.text((256 * i + 128, 128), char, fill=255, anchor='mm', stroke_width=3, font=ImageFont.truetype(FONT, 150))
    p.save('season_names', whiteness=.6)


def leaf(middle, size, turn):
    """Outline of a maple leaf, and its stalk."""
    points = []
    for i, (far, step) in enumerate(((1, 0), (.5, 20), (.92, 48), (.42, 72), (.72, 104), (.3, 140), (.16, 172))):
        points.append((far, step))
    shape = points + [(far, -step) for far, step in reversed(points[1:])]
    at = lambda far, a: (middle[0] + size * far * math.cos(math.radians(a + turn)),
                         middle[1] - size * far * math.sin(math.radians(a + turn)))
    return [at(*point) for point in shape], (at(.1, 180), at(.8, 180))


def season_flakes():
    """What flies in each season, turning from one picture to the next: petals, sparks of sun, leaves and snow."""
    p = Picture(CELL * 8, CELL * 4)
    layers = [p.layer(color)[1] for color in (ROSE, SUN, HEAT, ICE)]
    for i in range(8):
        turn, x = 45 * i, CELL * (i + .5)
        a = math.radians(turn)
        layers[0].polygon(petal((x - 32 * math.cos(a), CELL / 2 + 32 * math.sin(a)), 64, turn, wide=.36), fill=255)
        long = 24 + 14 * abs(math.sin(math.pi * i / 8))
        y = CELL * 1.5
        layers[1].polygon([(x, y - long), (x + 6, y - 6), (x + long, y), (x + 6, y + 6), (x, y + long), (x - 6, y + 6),
                           (x - long, y), (x - 6, y - 6)], fill=255)
        shape, stalk = leaf((x, CELL * 2.5), 42, turn)
        layers[2].polygon(shape, fill=255)
        layers[2].line(stalk, fill=255, width=5)
        y = CELL * 3.5
        for arm in range(6):
            b = math.radians(60 * arm + turn / 3)
            at = lambda r, side=0: (x + r * math.cos(b + side), y + r * math.sin(b + side))
            layers[3].line([(x, y), at(40)], fill=255, width=6)
            layers[3].line([at(36, -.38), at(20), at(36, .38)], fill=255, width=4)
    p.save('season_flakes', whiteness=.25)


def spring_ground():
    """Grass and flowers coming out, in rings that follow each other like the wave that makes them grow."""
    rng = np.random.default_rng(11)
    p = Disc(4)
    _, leaves = p.layer(LEAF)
    _, flowers = p.layer(PINK)
    _, hearts = p.layer(WHITE)
    for r, count in ((2.1, 9), (2.7, 12), (3.3, 15)):
        for i in range(count):
            a = 360 / count * i + rng.uniform(-6, 6)
            foot = p.at(r, a)
            for lean, long in ((-40, .36), (0, .5), (40, .36)):
                leaves.polygon(petal(foot, UNIT * long, a + lean, notch=0, wide=.17), fill=170, outline=255)
            if i % 2:
                x, y = p.at(r + .46, a)
                for k in range(5):
                    flowers.polygon(petal((x, y), UNIT * .16, 72 * k + a, wide=.45), fill=255)
                hearts.ellipse((x - 5, y - 5, x + 5, y + 5), fill=255)
    p.save('season_spring', whiteness=.25)


def summer_ground():
    """A sun whose rays wave like hot air."""
    p = Disc(4)
    _, d = p.layer(HEAT)
    for i in range(24):
        a, far = 15 * i, (3.75, 3.1)[i % 2]
        d.line([p.at(2 + (far - 2) * t, a + 3 * math.sin(t * 9)) for t in np.linspace(0, 1, 30)], fill=255,
               width=(9, 6)[i % 2], joint='curve')
    _, d = p.layer(SUN)
    for i in range(12):
        a = 30 * i
        d.polygon([p.at(2, a - 6), p.at(2.8, a), p.at(2, a + 6)], fill=210)
        x, y = p.at(3.45, a + 15)
        d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=255)
    p.save('season_summer', whiteness=.25)


def autumn_ground():
    """Leaves carried around by the wind."""
    rng = np.random.default_rng(7)
    p = Disc(4)
    _, d = p.layer(WHEAT)
    for i in range(9):
        r, a = rng.uniform(2.1, 3.7), 40 * i
        d.line([p.at(r + .25 * t * t, a + 62 * t) for t in np.linspace(0, 1, 30)], fill=150, width=5, joint='curve')
    layers = [p.layer(color)[1] for color in (HEAT, RUST, WHEAT)]
    for i in range(46):
        middle = p.at(math.sqrt(rng.uniform(2.1 ** 2, 3.75 ** 2)), 360 * .618 * i)
        shape, stalk = leaf(middle, UNIT * rng.uniform(.17, .27), rng.uniform(0, 360))
        layers[i % 3].polygon(shape, fill=int(rng.uniform(150, 255)))
        layers[i % 3].line(stalk, fill=255, width=4)
    p.save('season_autumn', whiteness=.15)


def winter_ground():
    """Frost that grows as crystals from the middle."""
    p = Disc(4)
    _, d = p.layer(FROST)
    _, fine = p.layer(ICE)
    for i in range(12):
        a, far = 30 * i, (3.75, 3.2)[i % 2]
        d.line([p.at(1.9, a), p.at(far, a)], fill=255, width=9)
        for r in np.arange(2.15, far - .1, .32):
            long = .55 * math.sin(math.pi * (r - 1.75) / (far - 1.5)) + .08
            for side in (-1, 1):
                x, y = p.at(r, a)
                b = math.radians(a + side * 52)
                fine.line([(x, y), (x + UNIT * long * math.cos(b), y - UNIT * long * math.sin(b))], fill=230, width=5)
    p.save('season_winter', whiteness=.35)


def season_wave():
    """The wave of the spring: a line of light, and shoots behind it."""
    p = Disc(4)
    _, d = p.layer(LEAF)
    p.ring(d, 3.75, 12)
    p.ring(d, 3.55, 4)
    for i in range(72):
        d.polygon([p.at(3.5, 5 * i - .8), p.at(3.5 - (.34, .2)[i % 2], 5 * i), p.at(3.5, 5 * i + .8)], fill=200)
    p.save('season_wave', whiteness=.4)


if __name__ == '__main__':
    lotus_atlas()
    dao_name()
    dao_water()
    glow_ball('dao_glow', (196, 150, 255), 2)
    pearl('dao_pearl')
    name('fusion_four_seasons', '四季', WHITE)
    season_wheel()
    season_names()
    season_flakes()
    spring_ground()
    summer_ground()
    autumn_ground()
    winter_ground()
    season_wave()
