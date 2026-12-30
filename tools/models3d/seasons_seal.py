"""
The Seal of the Four Seasons: a block of dark jade with a divine beast on each side, and four leaves of what they are made of around a
pearl that has the colour of the season it holds. See boxes.py.

    python tools/models3d/seasons_seal.py [--look <picture>]        (plain Python: numpy and Pillow)

Its front, -y, is the side of the Azure Dragon.
"""
import json
import math
import pathlib
import sys

import numpy as np
from PIL import Image

from boxes import ASSETS, Boxes, Node, drawn, rnd, seen, torn, write

STONE = ("#0b1c1c", "#12302d", "#1a453e", "#256052", "#37806a")
GOLD = ("#7a4a10", "#b87a1c", "#eab43c", "#ffe08a")
DARK, TOOTH = "#05080b", "#f2ead2"
WIDE, HIGH = 20, 10
UNIT = 0.5

# Each from the middle outwards: c its colour, l lighter, d dark, e its eyes, g gold, t teeth, r its mouth
FACES = {
    "dragon": (".....g...g", "..cc.gg.g.", ".ccccgggc.", "ccccccccl.", "clldeecc.l", "cllcddcclc", "cclcccccl.", "dcdtccdc.l", ".ttdtdcc..", "..cccc...."),
    "bird": ("l...c.....", "lc.cc....c", "ccccc..ccl", "ccdeec.clc", "gcdddccccl", "ggcccccclc", "ggccc.cccl", "gdcc.cclc.", "g.c.clc.c.", "....c..c.."),
    "tiger": ("....cc.cc.", "dcccclclc.", "dccccccccc", "cdccdddcc.", "ccddeedcdd", "lcccddcccc", "ddlccccddc", "dllltllcc.", ".rrt.tlc..", "..llll...."),
    "tortoise": ("lccccc....", "cdccdccc..", "clcdlcdcc.", "dddddddddd", "cccccc.clc", "ccdeec.ccc", "clcddc.cc.", "dddccc.clc", ".t.tc..ccc", "cccc......"),
}
INKS = {
    "dragon": ("#1f9f8c", "#7fe8c8", "#d8ff9a"),
    "bird": ("#d8401c", "#ff9a3c", "#fff0a0"),
    "tiger": ("#c9d0da", "#ffffff", "#5ac8ff"),
    "tortoise": ("#3d5f94", "#8fc0ee", "#c8f4ff"),
}
LEAVES = {
    "dragon": ("#0c4a48", "#17806f", "#3cc79c", "#c2ffb8"),
    "bird": ("#7a1206", "#d8401c", "#ff8f1f", "#ffe07a"),
    "tiger": ("#5d6b80", "#a9b8cc", "#e4ebf4", "#ffffff"),
    "tortoise": ("#16294a", "#3463a0", "#7fbcec", "#e4f8ff"),
}
SEASONS = {"spring": LEAVES["dragon"], "summer": LEAVES["bird"], "autumn": ("#8a5a10", "#e0a020", "#ffd860", "#fff8d0"), "winter": LEAVES["tortoise"]}
AROUND = ("dragon", "bird", "tiger", "tortoise")


def stone(seed):
    """Jade: slanted veins, lighter above."""
    def of(q, n):
        u, v = (q[1], q[2]) if n[0] else (q[0], q[2]) if n[1] else (q[0], q[1])
        vein = abs(math.sin((u * 0.8 + v * 1.7) * 0.42 + seed)) < 0.16
        return STONE[max(0, min(4, int(1.2 + 1.2 * n[2] + 0.06 * v + 0.9 * rnd(seed, u // 2, v // 2, n[0] + 2, n[1] + 2) + vein)))], False
    return of


def gold(seed):
    return lambda q, n: (GOLD[min(3, int(1 + 1.1 * max(0, n[2]) + 1.2 * rnd(seed, q[0] // 2, q[1] // 2, q[2])))], False)


def seal():
    p = Boxes(UNIT)
    half = WIDE / 2
    p.box(None, (-half - 1, -half - 1, 0), (WIDE + 2, WIDE + 2, 2), gold(1))
    p.box(None, (-half, -half, 2), (WIDE, WIDE, HIGH), stone(2))
    for k, name in enumerate(AROUND):                                   # their pictures stand out of the stone
        c, l, e = INKS[name]
        tints = {"c": (c, False), "l": (l, False), "d": (DARK, False), "e": (e, True), "g": (GOLD[2], False), "t": (TOOTH, False), "r": ("#7a1c2c", False), ".": None}
        p.box(p.node(rz=90 * k), (-half, -half - 0.35, 2), (WIDE, 0, HIGH), drawn(FACES[name], WIDE, HIGH, tints, lambda q, n: None))
        for side in (-1, 1):                                            # golden corners
            if side > 0:
                p.box(p.node(rz=90 * k), (half - 1.4, -half - 0.6, 2), (2, 2, HIGH), gold(5 + k))
    p.box(None, (-half - 1, -half - 1, 2 + HIGH), (WIDE + 2, WIDE + 2, 2), gold(3))
    p.box(None, (-7, -7, 4 + HIGH), (14, 14, 2), stone(4))
    for k, name in enumerate(AROUND):                                   # a wide leaf that opens, another that closes over the pearl
        around = p.node(rz=90 * k)
        lower = p.node((0, -4.5 * UNIT, (6 + HIGH) * UNIT), rx=140, parent=around)
        paint = torn(LEAVES[name], 3 + k, True, 0.55, 0.8, 0.8)
        p.box(lower, (-5, 0, 0), (10, 9, 0), lambda q, n, of=torn(LEAVES[name], 3 + k, False, 0.6, 0.95, 0.4): of(q[1] / 12, abs(q[0] - 5)))
        p.box(p.node((0, 8.5 * UNIT, 0), rx=-62, parent=lower), (-4, 0, 0), (8, 9, 0), lambda q, n, of=paint: of(q[1] / 9 + 0.03 * abs(q[0] - 4) ** 1.7, abs(q[0] - 4)))
    return p


def pearl(season):
    tones = SEASONS[season]
    p = Boxes(UNIT)

    def of(q, n):
        a, b = (q[1], q[2]) if n[0] else (q[0], q[2]) if n[1] else (q[0], q[1])
        d = math.hypot(a - 3.2, b - 5.2)
        return tones[3 if d < 1.6 else 2 if d < 3.6 else 1], True
    p.box(None, (-4, -3, -3), (8, 6, 6), lambda q, n: of(q * (0.75, 1, 1) + (0, 1, 1), n))
    p.box(None, (-3, -4, -3), (6, 8, 6), lambda q, n: of(q * (1, 0.75, 1) + (1, 0, 1), n))
    p.box(None, (-3, -3, -4), (6, 6, 8), lambda q, n: of(q * (1, 1, 0.75) + (1, 1, 0), n))
    return p


PARTS = {"seasons_seal": seal, **{f"seasons_pearl_{season}": lambda season=season: pearl(season) for season in SEASONS}}
# How it is held: its beast looks at who sees it
SHOWN = {
    "gui": ([24, -32, 0], [0, -0.75, 0], 0.78), "ground": ([0, 0, 0], [0, 2, 0], 0.5), "fixed": ([0, 180, 0], [0, 0, 0], 0.8),
    "thirdperson_righthand": ([70, 0, 0], [0, 2.5, 1], 0.42), "thirdperson_lefthand": ([70, 0, 0], [0, 2.5, 1], 0.42),
    "firstperson_righthand": ([14, -14, 0], [-1.5, 5, 0], 0.4), "firstperson_lefthand": ([14, 14, 0], [-1.5, 5, 0], 0.4),
}


def whole(k, season):
    """In the middle of its block, the beast of the season in front."""
    p = Boxes(UNIT)
    turn = Node(None, (8, -8, 0.4), rz=-90 * k)
    for part, node in ((seal(), turn), (pearl(season), Node(turn, (0, 0, 11.2), rz=20))):
        for corners, n, pic, lit, flat in part.faces:
            for side in (1, -1) if flat else (1,):                      # an item in the hand is only drawn from the front of its faces
                p.faces.append((np.array([node.on(i) for i in corners]), side * (node.r @ n), pic, lit, flat))
    return p


def export():
    models = pathlib.Path(ASSETS) / "models/item"
    for k, season in enumerate(SEASONS):
        name = f"seasons_seal_{season}"
        print(name, write(whole(k, season), name, "seal"))
        made = pathlib.Path(ASSETS) / f"models/seal/{name}.json"
        model = json.loads(made.read_text())
        made.unlink()
        model["display"] = {how: {"rotation": turn, "translation": move, "scale": [size] * 3} for how, (turn, move, size) in SHOWN.items()}
        model["gui_light"] = "side"
        if k == 0:
            model["overrides"] = [{"predicate": {"ctdmod:beast": i / 4}, "model": f"ctdmod:item/seasons_seal_{other}"} for i, other in enumerate(SEASONS) if i]
        (models / ("seasons_seal.json" if k == 0 else f"{name}.json")).write_text(json.dumps(model, indent=2) + "\n")


def look(path):
    made = {name: of() for name, of in PARTS.items()}
    sheet = Image.new("RGBA", (2000, 1240), (70, 76, 84, 255))
    for i, season in enumerate(SEASONS):
        parts = [(made["seasons_seal"], Node()), (made[f"seasons_pearl_{season}"], Node(None, (0, 0, 11.2), rz=20))]
        sheet.alpha_composite(seen(parts, (500, 620), -90 * i + 32, 24, 26, (0, 0, 8.5), 90), (i * 500, 0))
        sheet.alpha_composite(seen(parts, (500, 420), -90 * i, 4, 24, (0, 0, 8), 90), (i * 500, 620))
        sheet.alpha_composite(seen(parts, (160, 160), -90 * i + 32, 24, 7, (0, 0, 8.5), 90), (i * 500 + 170, 1060))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    export()


if __name__ == "__main__":
    main()
