"""
The Sovereign who stands behind the player when they reach Dao Refinement, made of large boxes: see boxes.py. SovereignPainter puts him
together and moves him.

    python tools/models3d/sovereign.py [--look <picture>]        (plain Python: numpy and Pillow)
"""
import math
import sys

import numpy as np
from PIL import Image

from boxes import Boxes, Node, rnd, seen, torn, write

INK = ("#07060a", "#0e0c14", "#17141f", "#221d2c", "#30293c")
SILK = ("#0b0810", "#15101c", "#21182a", "#2f2239", "#42304d")
PLATE = ("#15120f", "#241e18", "#3a2f22", "#574529", "#7a6035")
GOLD = ("#7a4508", "#b87418", "#e09a2c", "#ffc452", "#ffe9a6")
RED = ("#2a0a10", "#47101a", "#6b1a22")
VOID, EMBER, EYE, HOT = "#020103", "#3a1606", "#ffb52e", "#fff3c4"
HAIR, TRAIN = 40, 58


def g(k, lit=True):
    """Gold, that shines."""
    return GOLD[max(0, min(4, int(k)))], lit


def pick(t, tone):
    return t[max(0, min(len(t) - 1, int(round(tone))))], False


def cloth(tones, seed, wide, tall, hem=3, folds=5, marks=None, split=False):
    """Heavy silk: folds that fall, a gold hem below."""
    def of(q, n):
        c = marks(q, n) if marks else None
        if c is not None:
            return c
        a = q[1] if n[0] else q[0]
        z = q[2]
        if n[2] == 0 and hem:
            if z < 1:
                return g(2)
            if hem > 2 and 2 <= z < 3 :
                return g(1)
            if hem > 5 and 3 <= z < hem and (int(a) + int(z)) % 4 == 0:
                return g(1)
        f = math.sin(a * 2 * math.pi / folds + seed + 0.02 * z)
        return pick(tones, 1.6 + 1.3 * f + 0.9 * z / max(1, tall) + 0.7 * (rnd(seed, a, z // 5) - 0.5))
    return of


def armour(seed, size, rim=1, boss=None):
    """A plate: gold on its rims, a worked face."""
    sx, sy, sz = size
    def of(q, n):
        u, v, U, V = (q[1], q[2], sy, sz) if n[0] else (q[0], q[2], sx, sz) if n[1] else (q[0], q[1], sx, sy)
        e = min(u, v, U - u, V - v)
        if e < rim:
            return g(2 + (v > V - 1))
        if e < rim + 1:
            return pick(PLATE, 0)
        if boss and n[1] < 0:
            c = boss(q)
            if c is not None:
                return c
        return pick(PLATE, 1.2 + 2 * v / V + 1.0 * (rnd(seed, u // 2, v // 2) - 0.5))
    return of


def chest():
    p = Boxes()
    def front(q, n):
        if n[1] < 0:
            a = abs(q[0] - 15); z = q[2]
            # crossed collar, bright on its edge
            d = a - (22 - z) * 0.0 - (z - 4) * 0.62
            if abs(d) < 0.9 and z > 4:
                return g(3)
            if d < -0.9 and z > 6:
                return pick(RED, 1 + (z > 14)) if d > -4 else pick(SILK, 1)
        return None
    p.box(None, (-15, -8, 0), (30, 16, 22), cloth(INK, 1, 30, 22, 0, 6, front))
    # breastplate: a sun disc of the Dao
    def sun(q):
        x, z = q[0] - 6, q[2] - 6
        r = math.hypot(x, z)
        if r < 1.6:
            return HOT, True
        if r < 2.7:
            return VOID, False
        if r < 4.0:
            return g(3)
        return None
    p.box(None, (-6, -10, 6), (12, 3, 12), armour(3, (12, 3, 12), 1, sun))
    p.box(None, (-17, -6, 17), (34, 13, 6), cloth(INK, 2, 34, 6, 0))

    def clasp(q, n):
        r = math.hypot(q[0] - 3.5, q[2] - 3.5)
        if n[1] < 0:
            return None if r > 3.6 else g(3) if r > 2.4 else (("#ff5a1e", True) if r < 1.5 else (VOID, False))
        return g(1) if 1 < q[2] < 6 else None
    for x in (14, -21):
        p.box(None, (x, -10.5, 19), (7, 2, 7), clasp)
    return p


def waist():
    p = Boxes()
    p.box(None, (-11, -6.5, 0), (22, 13, 12), cloth(SILK, 4, 22, 12, 0, 4))
    def belt(q, n):
        z = q[2]
        if z < 1 or z > 5:
            return g(3)
        if n[1] < 0 and int(q[0]) % 5 == 2 and 2 <= z < 4:
            return g(4)
        return pick(PLATE, 1 + rnd(5, q[0] // 5) * 2)
    p.box(None, (-13, -8, -1), (26, 16, 6), belt)
    def buckle(q, n):
        x, z = q[0] - 5, q[2] - 5; r = math.hypot(x, z)
        if n[1] < 0:
            if r > 5:
                return None
            if r > 3.8:
                return g(4)
            s = x > 1.7 * math.sin(z * math.pi / 3.8) / 1.6
            return (HOT, True) if s else (VOID, False)
        return g(1) if r < 5.2 else None
    p.box(None, (-5, -10, -3), (10, 2, 10), buckle)
    return p


def robe():
    """The skirt: panels that open towards the ground, one over the other."""
    p = Boxes()
    L = 52
    for i, (x, w, y, rx, ry, s) in enumerate((( -11, 22, 6, 10, 0, 1), (-16, 16, 4, 7, 13, 2), (0, 16, 4, 7, -13, 3), (-11, 22, -4, -5, 0, 8),
                                              (-15, 15, -5, -8, 10, 5), (0, 15, -5, -8, -10, 6))):
        n = p.node((x + w / 2, y, 0), rx=rx, ry=ry)
        p.box(n, (-w / 2, -2, -L), (w, 4, L), cloth(SILK if i > 2 else INK, s, w, L, 7, 6))
    for s in (1, -1):
        n = p.node((s * 9, 0, 0), ry=-s * 19)
        p.box(n, (-2 if s > 0 else -2, -7, -L + 1), (4, 14, L), cloth(INK, 9 + s, 14, L, 7, 5))
    return p


def apron():
    p = Boxes()

    def dragon(q, n):
        if n[1] >= 0:
            return None
        x, z = q[0] - 6, q[2]
        if q[0] < 1 or q[0] > 11:
            return g(3)
        if z < 2:
            return g(3)
        if 5 < z < 40:
            c = 2.7 * math.sin(z * 0.36)
            w = 1.5 * min(1, (42 - z) / 9 + 0.35)
            d = abs(x - c)
            if d < w:
                return g(3 if d < w * 0.5 else 2)
            if d < w + 1 and int(z) % 4 == 0:
                return g(1)
        if 40 <= z < 45 and abs(x - 1) < 2.6 - abs(z - 42) * 0.5:
            return (HOT, True) if abs(x) < 0.6 and int(z) == 42 else g(4)
        return pick(RED, 0.4 + z / 40)
    n = p.node(rx=-10)
    p.box(n, (-6, -1, -46), (12, 1, 46), dragon)
    return p


def tasset():
    """The plates of a hip, on the side of x."""
    p = Boxes()
    for k in range(3):
        n = p.node((k * 1.6, -2, -k * 7), ry=-(16 + 4 * k), rx=-4)
        p.box(n, (-3, -8, -9), (4, 14, 9), armour(20 + k, (4, 14, 9)))
    return p


def lock(tones, seed, long, wide, first, last, shines, from_=0.82, least=0.7):
    """A piece of a long lock, from `first` to `last` of its length; it hangs."""
    of = torn(tones, seed, shines, from_, least)
    p = Boxes()
    p.box(None, (-wide / 2, 0, -(last - first)), (wide, 0, last - first), lambda q, n: of((last - q[2]) / long, q[0]))
    return p


def silk(link):
    return lock(("#07060a", "#17141f", "#30293c", "#b87418", "#ffc452"), 4, TRAIN, 9, (0, 20, 39)[link], (20, 39, 58)[link], True)


def hair(link):
    return lock(("#07060a", "#17141f", "#30293c", "#4a3a52"), 61, HAIR, 6, 20 * link, 20 * link + 20, False, 1, 0.6)


def plate(k):
    """A plate of his shoulder, that rises at its end like the roof of a temple; it goes towards x."""
    w, d = ((20, 18), (16, 16), (12, 13))[k]
    p = Boxes()
    p.box(None, (0, -d / 2, 0), (w, d, 4), armour(30 + k, (w, d, 4)))
    p.box(p.node((w, 0, 2), ry=-42), (0, -d / 2 + 2, -1), (7, d - 4, 2), armour(40 + k, (7, d - 4, 2)))
    return p


def upper():
    p = Boxes()
    p.box(None, (-6, -6, -22), (12, 12, 24), cloth(SILK, 11, 12, 24, 0, 4))
    p.box(None, (-7, -7, -17), (14, 14, 3), armour(50, (14, 14, 3)))
    return p


def sleeve():
    """The forearm and its great sleeve, which hangs."""
    p = Boxes()
    p.box(None, (-7, -7, -20), (14, 14, 21), cloth(SILK, 12, 14, 21, 7, 5))
    p.box(None, (-5, -5, -23), (10, 10, 4), armour(51, (10, 10, 4)))
    return p


def drape(k, low):
    """Half of a cloth that hangs from his forearm: x goes from his wrist to his elbow."""
    def of(q, n):
        end = 34 - 7 * abs(math.sin(q[0] * 0.5 + k * 2)) - 14 * (1 - q[0] / 20)
        z = 18 - q[2] + 18 * low
        if z > end:
            return None
        if z > end - 1.2:
            return g(3)
        if 2.4 < end - z < 3.6:
            return g(1)
        return pick(RED if k else INK, 1.5 + 1.4 * math.sin(q[0] * 1.1 + k))
    p = Boxes()
    p.box(None, (0, 0, -18), (20, 0, 18), of)
    return p


def palm():
    p = Boxes()
    p.box(None, (-5, -2, -8), (10, 4, 8), armour(60, (10, 4, 8)))
    return p


def finger():
    p = Boxes()
    p.box(None, (-1, -1.2, -6), (2, 2, 6), lambda q, n: pick(PLATE, 0.4 + q[2] / 4))
    return p


def claw():
    p = Boxes()
    p.box(None, (-1, -1.2, -8), (2, 2, 8), lambda q, n: None if q[2] < 2 and q[0] > 1 else g(1.4 + 2.4 * (1 - q[2] / 8)))
    return p


def head():
    p = Boxes()
    def skull(q, n):
        x = abs(q[0] - 7); z = q[2]
        if n[1] < 0:
            slit = 7.2 + x * 0.55                                   # one cut, that rises outwards
            if x > 6:
                return g(2)
            if 1.0 < x < 5.6 and slit - 1.1 < z < slit + 0.9:
                return EMBER, False
            if slit - 2.4 < z < slit + 1.9:
                return VOID, False
            if z >= slit + 1.9:
                return g(3) if x < 1 or z < slit + 2.9 else pick(PLATE, 1 + (z - 9) * 0.3)
            ridge = 5.4 - z * 0.1                                   # a mask below, that narrows to its chin
            if x > 1.6 + z * 0.8:
                return VOID, False
            if x > 0.6 + z * 0.8:
                return g(2)
            return g(3) if x < 0.8 else pick(PLATE, 1 + z * 0.3) if int(z + x * 0.7) % 3 else (VOID, False)
        return pick(INK if n[2] < 0 else PLATE, 0.8 + 1.4 * z / 14)
    p.box(None, (-7, -7, 0), (14, 14, 15), skull)
    # long horns of a dragon, that sweep back and up
    for s in (1, -1):
        at = p.node((s * 6.5, -2, 12), ry=s * 58, rx=-12)
        for k, (l, w, turn) in enumerate(((9, 5, 0), (9, 4, -26), (9, 3, -24), (8, 2, -18))):
            if k: at = p.node((0, 0, last - 0.6), ry=s * turn, parent=at)
            p.box(at, (-w / 2, -w / 2, 0), (w, w, l), lambda q, n, k=k, l=l: g(3) if q[2] < 1 else pick(PLATE, 1.2 + k + q[2] / l) if k < 3 else g(2 + 2 * q[2] / l))
            last = l
        for k, (l, tilt) in enumerate(((13, 40), (10, 64))):       # cheeks of the helm, like feathers
            n = p.node((s * 7, 1 + 3 * k, 3 + 2 * k), ry=s * tilt, rx=-8)
            p.box(n, (-2, 0, 0), (4, 2, l), lambda q, m, l=l: None if q[2] > l - 5 and abs(q[0] - 2) > (l - q[2]) * 0.45 else g(1) if abs(q[0] - 2) > 1 else pick(PLATE, 1))
    p.box(None, (-8, -8, 13), (16, 16, 2), armour(70, (16, 16, 2)))
    def crest(q, n):                                              # a narrow blade of gold, an open flame
        x = abs(q[0] - 5); z = q[2]
        out = 5 * math.sin(min(1, z / 24) ** 0.7 * math.pi) ** 0.8 * (1 - z / 40) + 0.3
        if x > out or z > 23:
            return None
        if math.hypot(x, z - 5) < 1.6:
            return "#ff5a1e", True
        if x < out - 1.5 and 8 < z < 18:
            return None
        return g(1.6 + 2.6 * z / 23)
    p.box(p.node((0, -7.6, 14), rx=6), (-5, 0, 0), (10, 2, 24), crest)
    # the board of an emperor, its beads on both sides of the face
    for s in (1, -1):
        for k in range(3):
            p.box(None, (s * (7.6 + k * 1.3) - 0.5, -8.4 + k * 1.5, -9 + 3 * k), (1, 0, 22 - 3 * k), lambda q, n: g(3 if int(q[2]) % 3 else 1) if int(q[2]) % 3 != 2 else None)
    return p


def eyes():
    """Their fire, that lights up last."""
    def of(q, n):
        x, z = abs(q[0] - 7), q[2]
        slit = 7.2 + x * 0.55
        return (HOT if 1.6 < x < 4.2 and z < slit + 0.3 else EYE, True) if 1 < x < 5.6 and slit - 1.1 < z < slit + 0.9 else None
    p = Boxes()
    p.box(None, (-7, -7.2, 0), (14, 0, 15), of)
    return p


PARTS = {"chest": chest, "waist": waist, "robe": robe, "apron": apron, "tasset": tasset, "upper": upper, "sleeve": sleeve, "palm": palm, "finger": finger, "claw": claw, "head": head, "eyes": eyes,
         **{f"plate{k}": lambda k=k: plate(k) for k in range(3)}, **{f"silk{k}": lambda k=k: silk(k) for k in range(3)}, **{f"hair{k}": lambda k=k: hair(k) for k in range(2)},
         **{f"{name}_{end}": lambda k=k, low=low: drape(k, low) for k, name in enumerate(("drape", "lining")) for low, end in enumerate(("top", "low"))}}


def main():
    if "--look" in sys.argv:                                              # each piece, on its own
        sheet = Image.new("RGBA", (1500, 1000), (70, 66, 80, 255))
        for i, f in enumerate(PARTS.values()):
            p = f()
            middle = np.mean([c.mean(0) for c, *_ in p.faces], 0)
            sheet.alpha_composite(seen([(p, Node())], (210, 240), 25, 8, 3.6, middle), (i % 7 * 212, i // 7 * 245))
        sheet.save(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, f in PARTS.items():
        print(name, write(f(), name, "sovereign"))


if __name__ == "__main__":
    main()
