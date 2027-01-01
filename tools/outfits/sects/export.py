"""
Puts the outfits in the game: for each one the volumes of its pieces, their picture, and the skin of the one who is born in it.

    python tools/outfits/sects/export.py [sect | sect/rank...]

Volumes are outfits/<sect>_<rank>.json: for each piece a list of faces, each one as
[part, shine, x, y, z of the four corners from the top left clockwise, u, v, width, height in the picture, and which one of "floats" it is if it floats].
Shine is 0 for what the light of the world shows, 1 for what glows, 2 for what has ink that moves over it, 3 for hair, painted in grey: the game gives it the colour of the hair of who wears it.
"""
import importlib
import json
import os
import struct
import sys
import zlib
from dataclasses import asdict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import leaders
from hidden import hide
from pieces import BARE, CAPES, CHEST, LEGS, PERSON, PIECES, is_bare, piece
from tailor import PIVOTS, Box, sheet

SECTS = ("mont_hua", "demon_celeste", "tang", "shaolin", "wudang", "peng", "yang", "taoistes", "namgung", "dongying")
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../../src/main/resources/assets/ctdmod")
PARTS = list(PIVOTS)
# where the skins of the game keep each part
SKIN = {"head": (0, 0), "body": (16, 16), "right_arm": (40, 16), "left_arm": (32, 48), "right_leg": (0, 16), "left_leg": (16, 48)}
# what is worn right on the skin stands this far from it, in pixels
OFF = 0.1
# the shine of what has ink over it
INKED = 2
# the shine of hair, and the grey it is painted around in the picture (see OutfitPiece.java)
HAIR, HAIR_GREY = 3, 185
# on hair of any colour, locks differ less than they do on black: a power of how much lighter they are
SOFTER = 0.6


def png(path, picture):
    rows = b"".join(b"\0" + b"".join(bytes((*c, 255)) if c else b"\0\0\0\0" for c in row) for row in picture)
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    head = struct.pack(">IIBBBBB", len(picture[0]), len(picture), 8, 6, 0, 0, 0)
    with open(path, "wb") as out:
        out.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))


def skin(boxes):
    picture = [[None] * 64 for _ in range(64)]
    for box in boxes:
        u, v = SKIN[box.part]
        w, h, d = (int(s) for s in box.size)
        places = {"right": (0, d), "front": (d, d), "left": (d + w, d), "back": (2 * d + w, d), "top": (d, 0), "bottom": (d + w, 0)}
        for side, _, (wide, high) in box.faces():
            x, y = places[side]
            for j in range(int(high)):
                for i in range(int(wide)):
                    picture[v + y + j][u + x + i] = box.paint(i + 0.5, j + 0.5, wide, high, side)
    return picture


def lining(box):
    """What is worn under everything else: for a wearer who has another skin."""
    return Box(box.part, tuple(c - OFF for c in box.low), tuple(s + 2 * OFF for s in box.size), box.paint)


def grey(paint, colour):
    """Only how much lighter or darker than this colour it is painted."""
    def painted(*at):
        c = paint(*at)
        return c and (min(255, round(HAIR_GREY * (sum(c[:3]) / sum(colour[:3])) ** SOFTER)),) * 3
    return painted


def sorted_boxes(boxes, name):
    """Every box by piece, and those of the bare body."""
    pieces, bare = {p: [] for p in PIECES}, []
    for box in boxes:
        if is_bare(box):
            bare.append(box)
            if box.part == "body":
                pieces[CHEST].append(lining(box))
            elif box.part.endswith("leg"):
                pieces[LEGS].append(lining(box))
        else:
            pieces[piece(box, name)].append(box)
    assert len(bare) == len(BARE), f"a body has {len(BARE)} parts, not {len(bare)}"
    return pieces, bare


def export(name, boxes):
    for box in boxes:
        if box.under_ink:
            box.paint, box.glow = box.under_ink, INKED
        if box.hair:
            box.paint, box.glow = grey(box.paint, box.hair), HAIR
    pieces, bare = sorted_boxes(boxes, name)
    gone = sum(hide(pieces[p], CAPES.get(name) if p == CHEST else None) for p in PIECES)
    size, picture, faces = sheet([box for p in PIECES for box in pieces[p]])
    # the sheet gives the faces in the order of the boxes, without the empty ones
    model, left = {"size": size}, iter(faces)
    floats = list(dict.fromkeys(face[4] for face in faces if face[4]))
    for p in PIECES:
        count = len(sheet(pieces[p])[2]) if pieces[p] else 0
        model[p] = [[PARTS.index(part), int(glow), *(round(c, 3) for corner in corners for c in corner), *place, *([floats.index(how)] if how else [])] for part, corners, place, glow, how in (next(left) for _ in range(count))]
    assert next(left, None) is None
    with open(f"{ASSETS}/outfits/{name}.json", "w", newline="\n") as out:
        rows = [f'  "size": {size}'] + ([f'  "floats": {json.dumps([asdict(how) for how in floats])}'] if floats else []) + ([f'  "cape": {CAPES[name]}'] if name in CAPES else []) + [f'  "{p}": [\n' + ",\n".join("    " + json.dumps(f, separators=(",", ":")) for f in model[p]) + "\n  ]" for p in PIECES if model[p]]
        out.write("{\n" + ",\n".join(rows) + "\n}\n")
    png(f"{ASSETS}/textures/entity/outfit/{name}.png", picture)
    png(f"{ASSETS}/textures/entity/outfit/{name}_skin.png", skin(bare))
    print(name, {p: len(model[p]) for p in PIECES}, "hidden:", gone)


if __name__ == "__main__":
    for folder in ("outfits", "textures/entity/outfit"):
        os.makedirs(f"{ASSETS}/{folder}", exist_ok=True)
    for asked in sys.argv[1:] or SECTS:
        sect, _, only = asked.partition("/")
        for rank, make in leaders.outfits(sect, importlib.import_module(sect)).items():
            if only in ("", rank):
                export(f"{sect}_{rank}", make())
