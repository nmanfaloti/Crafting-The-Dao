"""Draws the flowers of the sects: peony, orchid, chrysanthemum, the ink lotus that floats on water, and the poisons of the Tang.

    py tools/decor/sect_flowers.py

Same rules and same tools as alchemy_room_blocks.py: plain baked models, one small atlas each.
"""
import alchemy_room_blocks as base
from alchemy_room_blocks import ASSETS, DATA, RAMP, Model, flat, noise, rgb, shade, states, write

RAMP.update({name: [rgb(c) for c in codes.split()] for name, codes in {
    "peony": "5a0f2a 8f1c3a c4364f e8697a ffb3b4", "azure": "27408a 3f69bd 6a9fe0 a3cdf5 e2f3ff",
    "sun": "8a4a10 c07a18 e8a928 f8d058 fff0a0", "ink": "0f0f18 1d1d2b 33334a 57577a 8f8fb4",
    "viper": "12331c 1f6b32 46b045 93e35a dcff9e", "widow": "1d0f2e 3b1c5c 6b35a0 a56bd6 e3c2ff", "ghost": "4a5f66 7d9da0 a9cbc8 d3ece6 ffffff",
    "stalk": "24452a 35632f 4c8038 6fa348 9cc463"}.items()})
FLOWERS = ["scarlet_peony", "azure_orchid", "golden_chrysanthemum", "ink_lotus", "viper_lily", "widow_bell", "ghost_poppy"]


def petal(ramp, low=1, high=4):
    """Dark at the heart, light at the tip."""
    return lambda u, v, w, h, side: shade(ramp, (3 if side == "up" else low + round((high - low) * (1 - v / max(1, h - 1)))) - (noise(u, v, w, h, 3) > .82))


def leaf(u, v, w, h, side): return shade("stalk", (3 if side == "up" else 2) - (noise(u, v, w, 5) > .7) + (u == w // 2 and side == "up"))


def leaves(m, y, size, turn=0):
    for x, z, w, d, axis, angle in ((8, 6.5, size, 3, "z", 22.5), (8 - size, 6.5, size, 3, "z", -22.5), (6.5, 8, 3, size, "x", -22.5), (6.5, 8 - size, 3, size, "x", 22.5)):
        m.box(x, y, z, w, .5, d, leaf, turn=(axis, angle))


def crown(m, x, y, z, r, h, ramp, angle, low=1, high=4, width=4):
    """Four petals that open around (x, z)."""
    p = petal(ramp, low, high); w = width / 2
    m.box(x - w, y, z + r - .5, width, h, 1, p, turn=("x", angle)).box(x - w, y, z - r - .5, width, h, 1, p, turn=("x", -angle))
    m.box(x + r - .5, y, z - w, 1, h, width, p, turn=("z", -angle)).box(x - r - .5, y, z - w, 1, h, width, p, turn=("z", angle))


def scarlet_peony():
    m = Model("scarlet_peony", "minecraft:block/red_wool", occlusion=False)
    m.box(7.5, 0, 7.5, 1, 7, 1, flat(shade("stalk", 1))); leaves(m, 2, 6); leaves(m, 4.5, 4)
    crown(m, 8, 6.5, 8, 3.4, 4, "peony", 45, 0, 3, 5); crown(m, 8, 7.2, 8, 2.4, 4, "peony", 22.5, 1, 4, 4)
    m.box(5.5, 7, 5.5, 5, 4, 5, petal("peony", 1, 3), turn=("y", 45)).box(6.5, 8, 6.5, 3, 4.4, 3, petal("peony", 2, 4)).box(7.25, 12, 7.25, 1.5, 1, 1.5, flat(shade("sun", 3)))
    m.box(3, 0, 11, 1, 4, 1, flat(shade("stalk", 1))).box(2.2, 4, 10.2, 2.6, 2.4, 2.6, petal("peony", 1, 3), turn=("y", 45))
    m.save()


def azure_orchid():
    m = Model("azure_orchid", "minecraft:block/light_blue_wool", occlusion=False)
    for x, z, w, d, axis, angle in ((8, 7, 7, 2, "z", 45), (1, 7, 7, 2, "z", -45), (7, 8, 2, 7, "x", -45), (7, 1, 2, 7, "x", 45)): m.box(x, 2, z, w, .5, d, leaf, turn=(axis, angle))
    for x, z, h, s in ((7.5, 7.5, 13, 1), (5, 9.5, 9, -1), (10, 5.5, 10, 1)):
        m.box(x, 0, z, .8, h, .8, flat(shade("stalk", 2)))
        for i, y in enumerate((h - 5.5, h - 2.8, h - .3)):
            a, b = x + .4 + s * (1.4 if i % 2 else -1.4) * (i < 2), z + .4 + (1.1 if i == 1 else -.8) * (i < 2); k = 1.6 - .25 * i
            m.box(a - k, y, b - .5, 2 * k, 1, 1, petal("azure", 2, 4), turn=("y", 22.5)).box(a - .5, y - .3, b - k, 1, 1, 2 * k, petal("azure", 1, 3), turn=("y", 22.5))
            m.box(a - .5, y + .6, b - .5, 1, 1.1, 1, flat(shade("azure", 4))).box(a - .35, y + .1, b + k - .4, .7, .7, .7, flat(shade("sun", 3)))
    m.save()


def golden_chrysanthemum():
    m = Model("golden_chrysanthemum", "minecraft:block/yellow_wool", occlusion=False)
    leaves(m, 1.5, 5)
    for x, z, h, k in ((8, 8, 8, 1.), (4, 5, 5, .72), (11.5, 11, 4.5, .72)):
        m.box(x - .5, 0, z - .5, 1, h, 1, flat(shade("stalk", 1)))
        for i, (r, y) in enumerate(((4.4, 0), (3.6, 1), (2.6, 2))):       # rows of thin petals, turned from one row to the next
            for a in (0, 45) if i % 2 == 0 else (22.5, -22.5):
                for w, d in ((2 * r * k, 1.1 * k), (1.1 * k, 2 * r * k)): m.box(x - w / 2, h + y * k, z - d / 2, w, .9 * k, d, petal("sun", 1 + i // 2, 3 + i // 2), turn=("y", a))
        m.box(x - 1.2 * k, h + 2.8 * k, z - 1.2 * k, 2.4 * k, 1.2 * k, 2.4 * k, petal("sun", 2, 4), turn=("y", 45))
    m.save()


def ink_lotus():
    m = Model("ink_lotus", "minecraft:block/black_wool", occlusion=False)
    pad = lambda u, v, w, h, s: shade("stalk", 1 + (noise(u, v, 9) > .6) + (abs(u - w / 2) < 1 or abs(v - h / 2) < 1))
    m.box(1, -1.4, 3, 14, .4, 10, pad).box(3, -1.38, 1, 10, .4, 14, pad)
    crown(m, 8, -.8, 8, 4.2, 5, "ink", 45, 0, 3, 5); crown(m, 8, -.6, 8, 3, 5.4, "ink", 22.5, 1, 4, 4)
    for a in (45,): m.box(5.4, -.8, 5.4, 5.2, 4.4, 5.2, petal("ink", 0, 3), turn=("y", a))
    crown(m, 8, 1, 8, 1.8, 5, "cream", 22.5, 2, 4, 3); m.box(6.8, 2, 6.8, 2.4, 3, 2.4, None, turn=("y", 45), glow=("lantern_silk", 16, 16))
    m.save()


def viper_lily():
    """A green throat with two fangs, on a bent stalk."""
    m = Model("viper_lily", "minecraft:block/lime_wool", occlusion=False); leaves(m, 1, 6)
    for x, z, h, a in ((7.5, 7.5, 9, 22.5), (3.5, 10, 5, -22.5), (11, 4, 6, 45)):
        m.box(x, 0, z, 1, h, 1, flat(shade("stalk", 1)))
        m.box(x - 1, h, z - 1, 3, 4, 3, petal("viper", 0, 3), turn=("y", a)).box(x - 1.8, h + 3.6, z - 1.8, 4.6, .8, 4.6, petal("viper", 2, 4), turn=("y", a))
        for d in (-.6, 1): m.box(x + d, h + 2.2, z - 2, .6, 1.6, .6, flat(shade("ghost", 4)), turn=("y", a))
        m.box(x + .2, h + 4.2, z + .2, .6, 2.4, .6, flat(shade("widow", 3)))
    m.save()


def widow_bell():
    """Dark violet bells that hang from an arched stalk."""
    m = Model("widow_bell", "minecraft:block/purple_wool", occlusion=False); leaves(m, .6, 5)
    for x, z, h, s in ((8, 8, 13, 1), (4.5, 5, 9, -1)):
        m.box(x - .4, 0, z - .4, .8, h, .8, flat(shade("stalk", 0))).box(min(x, x + 5 * s), h - .4, z - .4, 5, .8, .8, flat(shade("stalk", 0)))
        for i, k in enumerate((1.4, 1.2, 1)):
            a, y = x + s * (1.4 + 1.8 * i), h - 3.6 + .4 * i
            m.box(a - k, y, z - k, 2 * k, 3, 2 * k, petal("widow", 3, 1), turn=("y", 45 if i == 1 else 0)).box(a - k - .4, y - .5, z - k - .4, 2 * k + .8, .6, 2 * k + .8, petal("widow", 2, 4))
            m.box(a - .3, y - 1.4, z - .3, .6, 1.2, .6, flat(shade("viper", 4)))
    m.save()


def ghost_poppy():
    """Pale petals around a black heart."""
    m = Model("ghost_poppy", "minecraft:block/white_wool", occlusion=False); leaves(m, 1, 5)
    for x, z, h, r in ((8, 8, 10, 2.6), (4, 11, 6, 1.8), (12, 5, 7, 1.8)):
        m.box(x - .4, 0, z - .4, .8, h, .8, flat(shade("stalk", 2)))
        crown(m, x, h - .4, z, r, 3.4, "ghost", 45, 1, 4, 2 * r - .6); crown(m, x, h, z, r * .6, 3, "ghost", 22.5, 2, 4, 2 * r - 1.4)
        m.box(x - .9, h, z - .9, 1.8, 1.6, 1.8, flat(shade("ink", 0))).box(x - .4, h + 1.6, z - .4, .8, .5, .8, flat(shade("widow", 3)))
    m.save()


if __name__ == "__main__":
    for draw in (scarlet_peony, azure_orchid, golden_chrysanthemum, ink_lotus, viper_lily, widow_bell, ghost_poppy): draw()
    for name in FLOWERS:
        write(ASSETS / f"blockstates/{name}.json", states(name))
        write(ASSETS / f"models/item/{name}.json", {"parent": f"ctdmod:block/decor/{name}"})
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"ctdmod:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": f"ctdmod:blocks/{name}"})
