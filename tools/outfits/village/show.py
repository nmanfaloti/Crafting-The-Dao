"""
Pictures of the people of the villages, without the game:

    python tools/outfits/village/show.py <file.png> [trades|cuts|faces|back]
"""
import math
import sys

import faces
import folk
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from tailor import PIVOTS, rotation, sheet, turned

SCALE, SMOOTH = 7, 2
LIGHT = np.array((-0.35, 0.8, -0.55)) / np.linalg.norm((-0.35, 0.8, -0.55))
POSE = {"right_arm": (6, 0, -6), "left_arm": (-6, 0, 6), "right_leg": (-3, 0, 0), "left_leg": (3, 0, 0)}


class Scene:
    def __init__(self, wide, high, ground=(118, 124, 132)):
        self.size = (wide * SMOOTH, high * SMOOTH)
        self.colour = np.full((high * SMOOTH, wide * SMOOTH, 3), ground, float)
        self.depth = np.full((high * SMOOTH, wide * SMOOTH), 1e9)

    def person(self, boxes, x, y, turn=24, size=1.0, head=1.0):
        """@param x, y where the feet are in the picture"""
        _, picture, quads = sheet(boxes)
        pixels = np.array([[(*c, 255) if c else (0, 0, 0, 0) for c in row] for row in picture], float)
        view, scale = np.array(rotation(-12, 0, 0)) @ np.array(rotation(0, turn, 0)), SCALE * SMOOTH * size
        for part, corners, (u, v, w, h), _ in quads:
            at = []
            for c in corners:
                p = np.array(c, float)
                if part in POSE:
                    pivot = np.array(PIVOTS[part])
                    p = np.array(turned(rotation(*POSE[part]), p - pivot)) + pivot
                elif part == "head" and head != 1:
                    p = (p - PIVOTS[part]) * head + PIVOTS[part]
                at.append(view @ p)
            a, b, d = at[0], at[1], at[3]
            normal = np.cross(b - a, d - a)
            if not np.linalg.norm(normal):
                continue
            normal = np.linalg.inv(view) @ (normal / np.linalg.norm(normal))
            shade = 0.7 + 0.42 * max(0, float(normal @ LIGHT))
            m = np.array([[(b - a)[0], (d - a)[0]], [-(b - a)[1], -(d - a)[1]]]) * scale
            if abs(np.linalg.det(m)) < 1e-6:
                continue
            ox, oy = x * SMOOTH + a[0] * scale, y * SMOOTH - a[1] * scale
            xs = [x * SMOOTH + p[0] * scale for p in at]
            ys = [y * SMOOTH - p[1] * scale for p in at]
            x0, x1, y0, y1 = max(0, int(min(xs))), min(self.size[0], int(max(xs)) + 2), max(0, int(min(ys))), min(self.size[1], int(max(ys)) + 2)
            if x0 >= x1 or y0 >= y1:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5 - ox, np.arange(y0, y1) + 0.5 - oy)
            inv = np.linalg.inv(m)
            s, t = inv[0, 0] * gx + inv[0, 1] * gy, inv[1, 0] * gx + inv[1, 1] * gy
            z = a[2] + s * (b - a)[2] + t * (d - a)[2]
            texel = pixels[v + np.clip((t * h).astype(int), 0, h - 1), u + np.clip((s * w).astype(int), 0, w - 1)]
            seen = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z < self.depth[y0:y1, x0:x1]) & (texel[..., 3] > 0)
            self.depth[y0:y1, x0:x1][seen] = z[seen]
            self.colour[y0:y1, x0:x1][seen] = np.clip(texel[..., :3][seen] * shade, 0, 255)

    def picture(self):
        return Image.fromarray(self.colour.astype("uint8")).resize((self.size[0] // SMOOTH, self.size[1] // SMOOTH), Image.LANCZOS)


def someone(trade, cut="plain", look="man", hair="topknot"):
    boxes, hat = folk.clothes(trade, cut, look in faces.WOMEN)
    near, out = faces.HAIR[hair](faces.FACES[look][2])
    return faces.face(look) + near + (hat or out) + boxes


LOOKS = [("man", "topknot"), ("young_woman", "braid"), ("young_man", "loose"), ("woman", "chignon"), ("old_man", "topknot"), ("old_woman", "chignon"), ("young_man", "tied"), ("young_woman", "buns")]
NAMES = dict(none="Habitant", nitwit="Simplet", farmer="Fermier", fisherman="Pêcheur", shepherd="Berger", fletcher="Fléchier", butcher="Boucher", leatherworker="Tanneur", mason="Maçon", armorer="Armurier",
             toolsmith="Outilleur", weaponsmith="Forgeron d'armes", librarian="Lettré", cartographer="Cartographe", cleric="Prêtre", alchemist="Alchimiste", herbalist="Herboriste", child="Enfant",
             plain="Normal", warm="Froid", light="Chaud", young_man="Jeune homme", man="Homme", old_man="Vieil homme", young_woman="Jeune femme", woman="Femme", old_woman="Vieille femme")


def board(rows, wide=190, high=300, turn=24):
    """@param rows of (name, trade, cut, look, hair)"""
    columns = max(map(len, rows))
    scene, labels = Scene(columns * wide, len(rows) * high), []
    for j, row in enumerate(rows):
        for i, (name, trade, cut, look, hair) in enumerate(row):
            x, y = i * wide + wide // 2, j * high + high - 34
            child = trade == "child"
            scene.person(someone(trade, cut, look, hair), x, y, turn, 0.62 if child else 1, 1.35 if child else 1)
            labels.append((x, y + 14, NAMES.get(name, name)))
    out = scene.picture()
    pen, font = ImageDraw.Draw(out), ImageFont.truetype("arial.ttf", 16)
    for x, y, name in labels:
        pen.text((x, y), name, fill="white", font=font, anchor="ma")
    return out


def trades(turn=24):
    all_ = [(t, t, "plain", *(LOOKS[7] if t == "child" else LOOKS[(i * 3 + i // 8) % 8])) for i, t in enumerate(folk.TRADES)]
    return board([all_[i:i + 9] for i in range(0, 18, 9)], turn=turn)


def cuts():
    return board([[(c, t, c, *LOOKS[(i * 2 + k) % 4]) for k, t in enumerate(("none", "farmer", "mason")) for c in folk.CUTS] for i in (0, 1)])


def people():
    men, women = [h for h in faces.HAIR if h not in faces.OF_WOMEN], list(faces.OF_WOMEN)
    return board([[(f, "none" if i % 2 else "cleric", "plain", f, (women if f in faces.WOMEN else men)[(i + k) % 3]) for i, f in enumerate(faces.FACES)] for k in range(1)])


if __name__ == "__main__":
    kind = sys.argv[2] if len(sys.argv) > 2 else "trades"
    {"trades": trades, "back": lambda: trades(180 - 24), "cuts": cuts, "faces": people}[kind]().save(sys.argv[1])
