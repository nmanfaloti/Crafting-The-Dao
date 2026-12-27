"""
The signs of the skills, drawn with one white line: the screen gives them their colour.

    python tools/skill_icons.py           writes assets/ctdmod/textures/gui/skill/*.png
"""
import math
import os

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/ctdmod/textures/gui/skill")
SIDE, FINE, GRID, WIDE = 128, 8, 34, 1.7


def curve(a, b, c, steps=40):
    return [tuple((1 - t) ** 2 * p + 2 * t * (1 - t) * q + t * t * r for p, q, r in zip(a, b, c)) for t in (i / steps for i in range(steps + 1))]


def ring(x, y, r, start=0, end=360, high=1.0):
    steps = max(4, round((end - start) / 9))
    return [(x + r * math.cos(math.radians(start + (end - start) * i / steps)), y + r * high * math.sin(math.radians(start + (end - start) * i / steps))) for i in range(steps + 1)]


def flower(x, y, r):
    return [[(x + r * (0.62 + 0.38 * abs(math.cos(2.5 * a / 60 * 2 * math.pi))) * math.sin(a / 60 * 2 * math.pi), y - r * (0.62 + 0.38 * abs(math.cos(2.5 * a / 60 * 2 * math.pi))) * math.cos(a / 60 * 2 * math.pi)) for a in range(61)], ring(x, y, r * 0.18)]


def sword(x, top, point, wide=2.2):
    """Its point is down."""
    guard = top + 6
    return [[(x, top), (x, guard)], [(x - 2 * wide, guard), (x + 2 * wide, guard)], [(x - wide, guard), (x - wide, point - 4), (x, point), (x + wide, point - 4), (x + wide, guard)]]


def bolt(x, y, k=1.0):
    return [(x + 2.5 * k, y), (x - 3 * k, y + 10 * k), (x + 2.5 * k, y + 10 * k), (x - 2.5 * k, y + 21 * k)]


HAND = [(10, 30), (6, 21), (4, 16.5), (6, 15), (9.5, 19), (9.5, 7), (11, 5.5), (12.6, 7), (13, 15), (14, 4), (15.7, 2.6), (17.3, 4), (17.4, 15), (18.8, 5), (20.4, 3.8), (21.8, 5.2), (21.6, 16), (23.6, 9.5), (25.2, 9), (26.4, 10.4), (25.6, 21), (23, 30)]
BELL = [(6, 26)] + curve((6, 26), (9, 23), (9, 15)) + curve((9, 15), (9, 5), (17, 5)) + curve((17, 5), (25, 5), (25, 15)) + curve((25, 15), (25, 23), (28, 26)) + [(6, 26)]
TIGER = [(6, 8), (5, 2), (11, 5), (23, 5), (29, 2), (28, 8), (30, 16), (25, 25), (17, 30), (9, 25), (4, 16), (6, 8)]

# each sign: its lines, in a square of 34
SIGNS = {
    "inner_fist": [
        [(7, 20), (7, 12)] + curve((7, 12), (7, 9), (10, 9)) + curve((18, 9), (21, 9), (21, 12)) + curve((21, 18), (21, 23), (16, 23)) + curve((10, 23), (7, 23), (7, 20)),
        [(11, 9), (11, 14)], [(14.5, 9), (14.5, 14)], [(18, 9), (18, 14)],
        curve((25, 9), (29, 16), (25, 23)), curve((28.5, 6), (34, 16), (28.5, 26))],
    "guided_flying_sword": [
        [(12, 20), (28, 4), (24.5, 12.5), (15.5, 21.5)], [(28, 4), (19.5, 7.5), (12, 15)], [(9.5, 14.5), (17.5, 22.5)], [(13, 19), (8, 24)],
        curve((3, 14), (4, 6), (13, 4)), curve((29, 17), (28, 26), (19, 28))],
    "inside_outside_palm": [
        [(17 + 13 * math.cos(a / 20 * math.pi), 16 + 13 * math.sin(a / 20 * math.pi)) for a in range(41)],
        [(17 + 6.5 * math.sin(a / 20 * math.pi), 9.5 - 6.5 * math.cos(a / 20 * math.pi)) for a in range(21)]
        + [(17 - 6.5 * math.sin(a / 20 * math.pi), 22.5 - 6.5 * math.cos(a / 20 * math.pi)) for a in range(21)],
        [(17, 9), (17, 10)], [(17, 22), (17, 23)]],
    "soul_banner": [
        [(17, 1), (17, 5)], [(6, 5), (28, 5)], [(8.5, 5), (8.5, 25), (12, 21.5), (15, 28), (18.5, 22), (22, 27), (25.5, 22), (25.5, 5)],
        curve((12.5, 11.5), (12.5, 8), (17, 8)) + curve((17, 8), (21.5, 8), (21.5, 11.5)) + curve((21.5, 11.5), (21, 16), (17, 19)) + curve((17, 19), (13, 16), (12.5, 11.5)),
        [(15.2, 11.5), (15.2, 12)], [(18.8, 11.5), (18.8, 12)]],
    "petal_crescent": [
        curve((4, 29), (1, 2), (28, 3)) + curve((28, 3), (9, 9), (4, 29)),
        *[curve((x, y), (x + 5 * s, y + 1.5 * s), (x + 6 * s, y + 6 * s)) + curve((x + 6 * s, y + 6 * s), (x + 1.5 * s, y + 5 * s), (x, y)) for x, y, s in ((14, 14, 1.1), (24, 12, 0.8), (15, 25, 0.7))]],
    "lightning_step": [
        [(20, 3), (11, 13), (21, 16), (10, 29)],
        [(27, 7), (24, 11)], [(29, 17), (26, 20.5)], [(7, 5), (4, 9)], [(6, 18), (3, 22)]],
    "plum_gale": [ring(17, 6, 12, 20, 340, 0.3), ring(17, 13, 9, 200, 520, 0.3), ring(17, 19.5, 6, 20, 340, 0.32), ring(17, 25, 3.6, 200, 520, 0.35), [(17, 27), (16, 31)], [(29, 17), (31, 20), (28.5, 21), (29, 17)], [(4, 20), (6.5, 22), (4, 24), (4, 20)]],
    "twenty_four_blossoms": [*flower(17, 13, 9.5), *flower(6.5, 27, 5), *flower(27.5, 27, 5)],
    "hundred_pace_palm": [[(x * 0.8 + 9, y * 0.86 + 3) for x, y in HAND], [(1, 10), (9, 10)], [(1, 17), (7, 17)], [(1, 24), (9, 24)]],
    "golden_bell": [BELL, [(10, 19), (24, 19)], [(17, 2.4), (17, 5)], [(17, 26), (17, 29.5)], curve((3, 5), (0.5, 11), (3, 17)), curve((31, 5), (33.5, 11), (31, 17))],
    "buddha_palm": [[(x * 0.84 + 3, (33 - y) * 0.8 + 1) for x, y in HAND], ring(16.6, 9.5, 3), [(2, 31), (32, 31)]],
    "twin_crescents": [curve((4, 24), (4, 4), (24, 3)) + curve((24, 3), (10, 9), (4, 24)), curve((30, 9), (30, 29), (10, 30)) + curve((10, 30), (24, 24), (30, 9))],
    "endless_circle": [ring(17, 16.5, 7), ring(17, 16.5, 13, -60, 90), ring(17, 16.5, 13, 120, 270), [(23.5, 1.8), (23.5, 5.4), (19.8, 6)], [(10.5, 31), (10.5, 27.6), (14.2, 27)]],
    "two_into_one": [ring(17, 7.5, 6), ring(17, 4.5, 3, 90, 270) + ring(17, 10.5, 3, 270, 90 + 0), [(17, 15.5), (17, 32)], [(12.5, 19), (12.5, 27)], [(21.5, 19), (21.5, 27)]],
    "thunder_talisman": [[(8, 2), (26, 2), (26, 31), (8, 31), (8, 2)], bolt(17, 6)],
    "five_thunders": [bolt(17, 6, 1.05), bolt(6, 2, 0.5), bolt(28, 2, 0.5), bolt(6, 20, 0.5), bolt(28, 20, 0.5)],
    "dipper_altar": [[(30, 5), (28, 13), (20, 14), (19, 6), (30, 5)], [(20, 14), (13, 13), (9, 20), (3, 27)], *[ring(x, y, 1.2) for x, y in ((30, 5), (28, 13), (20, 14), (19, 6), (13, 13), (9, 20), (3, 27))]],
    "azure_columns": [[(4, 30), (4, 22), (9, 22), (9, 30)], [(14, 30), (14, 13), (19, 13), (19, 30)], [(24, 30), (24, 3), (30, 3), (30, 30)], [(1, 30), (33, 30)]],
    "azure_decree": [*sword(17, 1, 28), ring(17, 28, 12, 0, 180, 0.3), ring(17, 28, 12, 180, 230, 0.3), ring(17, 28, 12, 310, 360, 0.3)],
    "sky_divided": [*sword(17, 1, 32, 1.8), [(3, 9), (11, 9)], [(23, 9), (31, 9)], [(1, 16), (11.5, 16)], [(22.5, 16), (33, 16)], [(4, 23), (12, 23)], [(22, 23), (30, 23)]],
    "tiger_claw": [curve((8, 2), (2, 16), (8, 31)) + curve((8, 31), (6, 16), (8, 2)), curve((18, 2), (12, 16), (18, 31)) + curve((18, 31), (16, 16), (18, 2)), curve((28, 2), (22, 16), (28, 31)) + curve((28, 31), (26, 16), (28, 2))],
    "tiger_leap": [TIGER, [(9, 13), (14, 15)], [(25, 13), (20, 15)], [(12, 21), (14, 25), (15.5, 21), (18.5, 21), (20, 25), (22, 21)], [(17, 7), (17, 11)], [(13, 7.5), (14, 10)], [(21, 7.5), (20, 10)]],
    "five_tigers": [ring(17, 17, 3), *[[(17 + 14.5 * math.cos(a) - 3.4 * math.sin(a), 17 + 14.5 * math.sin(a) + 3.4 * math.cos(a)), (17 + 6 * math.cos(a), 17 + 6 * math.sin(a)), (17 + 14.5 * math.cos(a) + 3.4 * math.sin(a), 17 + 14.5 * math.sin(a) - 3.4 * math.cos(a))] for a in (math.radians(-90 + 72 * i) for i in range(5))]],
    "breakthrough": [[(2, 31), (20, 13)], [(20, 13), (18.5, 9), (31, 2), (24, 14.5), (20, 13)], ring(12, 21, 5, -10, 100), ring(12, 21, 9.5, 0, 90)],
    "pear_blossoms": [[(17, 31), (17, 15)], [(14, 31), (6, 18)], [(20, 31), (28, 18)], *flower(17, 8, 6.5), *flower(5, 13, 4.2), *flower(29, 13, 4.2)],
    "seven_banners": [[(17, 1), (17, 32)], [(17, 3), (29, 3), (25.5, 8), (29, 13), (17, 13)], [(6, 10), (6, 32)], [(6, 12), (13, 12), (11, 15.5), (13, 19), (6, 19)], [(27, 17), (27, 32)], [(27, 18), (33, 18), (31.5, 21), (33, 24), (27, 24)]],
    "needle_fan": [*[[(17 + 5 * math.cos(a), 33 + 5 * math.sin(a)), (17 + 29 * math.cos(a), 33 + 29 * math.sin(a))] for a in (math.radians(-90 + 21 * i) for i in range(-2, 3))], ring(17, 33, 12, -150, -30)],
    "nest_wakes": [*[[(17, 17), (17 + 15 * math.cos(math.radians(60 * i)), 17 + 15 * math.sin(math.radians(60 * i)))] for i in range(6)], *[[(17 + r * math.cos(math.radians(60 * i)), 17 + r * math.sin(math.radians(60 * i))) for i in range(7)] for r in (5.5, 11)]],
    "flower_rain": [*flower(9, 7, 5.5), *flower(25, 9, 5.5), *[[(x, y), (x, y + 6)] for x, y in ((5, 16), (12, 19), (18, 15), (24, 20), (30, 17), (8, 26), (21, 26))]],
    "soot_arc": [curve((4, 29), (1, 2), (28, 3)) + curve((28, 3), (9, 9), (4, 29)), curve((13, 31), (13, 20), (18, 14)) + curve((18, 14), (18, 20), (23, 19)) + curve((23, 19), (26, 27), (20, 31))],
    "scourge_jaws": [[(2, 3), (6, 14), (9.5, 6), (13, 16), (17, 7), (21, 16), (24.5, 6), (28, 14), (32, 3)], [(2, 31), (6, 20), (9.5, 28), (13, 19), (17, 27), (21, 19), (24.5, 28), (28, 20), (32, 31)]],
    "black_sunrise": [ring(17, 18, 8), ring(17, 18, 5.4, 180, 360), *[[(17 + 11 * math.cos(math.radians(a)), 18 + 11 * math.sin(math.radians(a))), (17 + 15.5 * math.cos(math.radians(a)), 18 + 15.5 * math.sin(math.radians(a)))] for a in range(-180, 1, 30)], [(2, 29), (32, 29)]],
    "tolling_knell": [[(x * 0.62 + 2, y * 0.62 + 1) for x, y in BELL], [(12.5, 17.5), (12.5, 20)], curve((8, 31), (32, 32), (31, 8)) + curve((31, 8), (25, 24), (8, 31))],
    "gate_of_the_dead": [[(5, 32), (5, 14)] + ring(17, 14, 12, 180, 360) + [(29, 32)], [(10, 32), (10, 15)] + ring(17, 15, 7, 180, 360) + [(24, 32)], [(2, 32), (32, 32)], curve((17, 14), (13, 19), (17, 23)) + curve((17, 23), (21, 27), (17, 32))],
    "silent_lightning": [[(2, 27), (32, 7)], [(8, 29), (24, 18.5)], [(12, 14.5), (26, 5)]],
    "hundred_cuts": [[(3, 9), (31, 22)], [(4, 24), (30, 8)], [(11, 31), (22, 3)], [(6, 2), (5, 6)], [(28, 2), (27, 6)], [(17, 27), (16, 31)], [(30, 27), (29, 31)], [(3, 15), (2, 19)]],
    "parted_sea": [curve((1, 31), (6, 6), (20, 6)) + curve((20, 6), (29, 6), (29, 15)) + curve((29, 15), (25, 11), (20, 14)) + curve((20, 14), (14, 18), (21, 31)), [(1, 31), (33, 31)], curve((8, 28), (10, 15), (18, 11)), ring(28, 25, 3.4), curve((14, 28), (13, 19), (17, 15))],
    "crimson_dawn": [ring(7, 24, 4), [(11, 21), (32, 5)], [(12, 25), (33, 16)], [(8, 19), (22, 1)], [(3, 32), (32, 32)]],
    "ten_thousand_trees": [[(17, 32), (16, 24), (18, 17)], [(16, 24), (10, 18)], [(17.4, 21), (24, 16)], *flower(17, 9, 6), *flower(6.5, 14, 4.4), *flower(27.5, 12.5, 4.4), [(5, 32), (29, 32)]],
    "plum_immortal": [ring(13, 6, 3.4), [(13, 9.5), (13, 13)], [(6, 32), (9, 15), (17, 15), (20, 32), (6, 32)], [(17, 15), (23, 10)], [(20, 13), (32, 1)], [(25, 5.4), (28, 8.4)], *flower(28, 24, 4.4)],
}


def draw(lines):
    scale = SIDE * FINE / GRID
    mask = Image.new("L", (SIDE * FINE, SIDE * FINE))
    pen = ImageDraw.Draw(mask)
    half = WIDE * scale / 2
    for line in lines:
        points = [(x * scale, (y + 1) * scale) for x, y in line]
        pen.line(points, fill=255, width=round(2 * half), joint="curve")
        for x, y in points:
            pen.ellipse((x - half, y - half, x + half, y + half), fill=255)
    image = Image.new("RGBA", (SIDE, SIDE), (255, 255, 255, 0))
    image.putalpha(mask.resize((SIDE, SIDE), Image.LANCZOS))
    return image


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, lines in SIGNS.items():
        draw(lines).save(os.path.join(OUT, name + ".png"))
        print(name)
