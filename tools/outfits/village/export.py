"""
Puts the clothes and the heads of the villagers in the game, in the format of tools/outfits/sects/export.py.

    python tools/outfits/village/export.py

Clothes are outfits/village/<trade or role>_<cut>_<man|woman>.json, heads are outfits/village/head_<face>_<hair>.json: "person" is what is always there,
"head" is the hair that a hat hides.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, "../sects")]
sys.dont_write_bytecode = True
import importlib.util

import faces
import folk
from tailor import PIVOTS, sheet

# this file has the same name as the one it uses
spec = importlib.util.spec_from_file_location("sect_export", os.path.join(HERE, "../sects/export.py"))
sects = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sects)
PARTS = list(PIVOTS)
BODY = 6


def write(name, pieces, bare=None):
    size, picture, drawn = sheet([box for boxes in pieces.values() for box in boxes])
    left, rows = iter(drawn), [f'  "size": {size}']
    for piece, boxes in pieces.items():
        count = len(sheet(boxes)[2]) if boxes else 0
        lines = [json.dumps([PARTS.index(part), int(glow), *(round(c, 3) for corner in corners for c in corner), *place], separators=(",", ":"))
                 for part, corners, place, glow in (next(left) for _ in range(count))]
        if lines:
            rows.append(f'  "{piece}": [\n    ' + ",\n    ".join(lines) + "\n  ]")
    assert next(left, None) is None
    with open(f"{sects.ASSETS}/outfits/village/{name}.json", "w", newline="\n") as out:
        out.write("{\n" + ",\n".join(rows) + "\n}\n")
    sects.png(f"{sects.ASSETS}/textures/entity/outfit/village/{name}.png", picture)
    if bare:
        sects.png(f"{sects.ASSETS}/textures/entity/outfit/village/{name}_skin.png", sects.skin(bare))


if __name__ == "__main__":
    for folder in ("outfits/village", "textures/entity/outfit/village"):
        os.makedirs(f"{sects.ASSETS}/{folder}", exist_ok=True)
    for trade in [*folk.TRADES, *folk.ROLES, *folk.RAIDERS]:
        # those who come to attack are of no region
        for cut in folk.CUTS[:1] if trade in folk.RAIDERS else folk.CUTS:
            for woman in (False, True):
                body, hat = folk.clothes(trade, cut, woman)
                write(f"{trade}_{cut}_{'woman' if woman else 'man'}", {"head": hat, "chest": body})
    for look, about in faces.FACES.items():
        whole = faces.face(look)
        for hair, make in faces.HAIR.items():
            near, out = make(about[2])
            write(f"head_{look}_{hair}", {"person": whole[BODY:] + near, "head": out}, whole[:BODY])
