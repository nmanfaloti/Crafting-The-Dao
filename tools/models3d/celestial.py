"""
The celestial figure of Mahayana, all in white jade and without a face, see boxes.py. CelestialPainter puts it together and moves it.

    python tools/models3d/celestial.py [--look <picture>]        (plain Python: numpy and Pillow)
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, rnd, seen, torn, write

JADE = ("#7269ab", "#978fc6", "#bdb7de", "#dedbf0", "#f6f4fd")
SKIN = ("#b7a9d6", "#d3c6e6", "#eadff0", "#faf3f6", "#fffdfa")
VIOLET = ("#4d4486", "#665ca6", "#8579c4", "#a89ddc", "#cbc2f0")
HAIR = ("#3f386e", "#564d8c", "#7269aa", "#9389c6")
GOLD = ("#a8742c", "#d29d46", "#f0c46c", "#ffe09a", "#fff6d8")
HOT = "#fffbe6"


def g(k, lit=True): return GOLD[max(0, min(4, int(k)))], lit

def pick(t, tone, lit=False): return t[max(0, min(len(t) - 1, int(round(tone))))], lit


def silk(tones, seed, wide, tall, hem=0, folds=6, marks=None):
    def of(q, n):
        c = marks(q, n) if marks else None
        if c is not None: return c
        a, z = q[1] if n[0] else q[0], q[2]
        if n[2] == 0 and hem:
            if z < 1: return g(3)
            if 2 <= z < 3: return g(2)
            if 3 <= z < hem:                                       # small lotus petals above the hem
                x = abs(a % 6 - 3)
                if x < (hem - z) * .75: return pick(VIOLET, 2 + (x < 1)) if x < (hem - z) * .75 - 1 else g(2)
        f = math.sin(a * 2 * math.pi / folds + seed + .5 * math.sin(z * .09 + seed))
        return pick(tones, 2.5 + 1.35 * f + .7 * z / max(1, tall) + .4 * (rnd(seed, a, z // 6) - .5))
    return of


def gem(size, c=("#8f7be8", "#e4dcff")):
    m = size / 2
    def of(q, n):
        r = math.hypot(q[0] - m, q[2] - m)
        if r > m + .1: return None
        return g(3 - (q[2] < m)) if r > m - 1.1 else ((c[1] if q[0] < m and q[2] > m else c[0]), True)
    return of


def chest():
    p = Boxes()
    def front(q, n):
        if n[1] < 0:
            a, z = abs(q[0] - 11), q[2]
            r = math.hypot(a, z - 21)
            if r < 8: return pick(SKIN, 2.6)
            if r < 9.2: return g(3)
            if r < 10.4 and int(math.atan2(a, 21 - z) * 9) % 2 == 0: return g(2)
            if 10.4 <= r < 12.6 and int(math.atan2(q[0] - 11, 21 - z) * 5 + 50) % 3 == 1: return g(3) if r < 11.4 else ("#8f7be8", True)
            d = (q[0] - 3) * .78 - (z - 1)                         # the robe crosses from a shoulder
            if abs(d) < .8: return g(2)
        return None
    p.box(None, (-11, -6, 0), (22, 12, 21), silk(JADE, 1, 22, 21, 0, 5, front))
    p.box(None, (-14, -5, 15), (28, 10, 6), silk(JADE, 2, 28, 6, 0, 5))
    p.box(None, (-3.5, -4, 20), (7, 7, 5), lambda q, n: g(3) if 1 <= q[2] < 2 else pick(SKIN, 1.6))
    for s in (1, -1):                                              # shoulders: petals of a lotus, one over the other
        for k, (l, w, a) in enumerate(((13, 15, 34), (11, 12, 12), (8, 9, -12))):
            n = p.node((s * 10, 0, 17 + 2.4 * k), ry=s * a)
            def petal(q, m, l=l, w=w, s=s):
                x = q[0] if s > 0 else l - q[0]
                e = w / 2 * math.sqrt(max(0, 1 - (x / l) ** 2.6)) - abs(q[1] - w / 2)
                if m[2] == 0: return g(2) if (m[0] * s > 0) and abs(q[1] - w / 2) < 1 else None
                return None if e < 0 else g(3) if e < 1.1 else pick(JADE, 2 + 2 * x / l) if abs(q[1] - w / 2) > .6 else pick(VIOLET, 3)
            p.box(n, (0 if s > 0 else -l, -w / 2, 0), (l, w, 1), petal)
    return p


def waist():
    p = Boxes()
    p.box(None, (-8, -5, 0), (16, 10, 12), silk(VIOLET, 4, 16, 12, 0, 4))
    p.box(None, (-9.5, -6, -1), (19, 12, 5), lambda q, n: g(3) if q[2] < 1 or q[2] > 4 else pick(VIOLET, 1 + int(q[0] + q[1]) % 3))
    p.box(None, (-4, -7.5, -3), (8, 1, 8), gem(8))
    return p


def robe():
    p = Boxes()
    L = 56
    for x, w, y, rx, ry, s in ((-9, 18, 4, 8, 0, 1), (-13, 13, 3, 6, 9, 2), (0, 13, 3, 6, -9, 3), (-9, 18, -3, -4, 0, 8), (-12, 12, -4, -6, 7, 5), (0, 12, -4, -6, -7, 6)):
        n = p.node((x + w / 2, y, 0), rx=rx, ry=ry)
        p.box(n, (-w / 2, -2, -L), (w, 4, L), silk(JADE, s, w, L, 9, 6))
    for s in (1, -1):
        n = p.node((s * 7, 0, 0), ry=-s * 13)
        p.box(n, (-2, -6, -L + 1), (4, 12, L), silk(JADE, 9 + s, 12, L, 9, 6))
        n = p.node((s * 5, -3, 2), ry=-s * 15, rx=-9)               # an overskirt, open in front, of violet
        def over(q, m, s=s):
            x = q[0] if s > 0 else 11 - q[0]
            end = 3 + 20 * (1 - x / 11) ** 1.4
            if q[2] < end: return None
            return g(3) if q[2] < end + 1.3 or x < 1 else pick(VIOLET, 2 + 1.3 * math.sin(q[0] * 1.2) + q[2] / 36)
        p.box(n, (-3 if s > 0 else -8, -4.5, -36), (11, 1, 36), over)
        n = p.node((s * 9, -1, 1), ry=-s * 21)
        p.box(n, (0, -7, -30), (1, 14, 30), lambda q, m: None if q[2] < 5 * abs(math.sin(q[1] * .45)) else g(3) if q[2] < 5 * abs(math.sin(q[1] * .45)) + 1.3 else pick(VIOLET, 1.8 + 1.3 * math.sin(q[1] * 1.1)))
    def sash(q, n):                                                # a long sash with three lotuses
        x, z = q[0] - 4.5, q[2]
        if abs(x) > 3.5 or z < 1: return g(3)
        k = (z - 3) % 15; a = abs(x)
        if z < 47 and k < 7:
            if a < .8 and k < 6: return HOT, True
            if a < 3.2 and abs(k - 1 - a * 1.1) < 1.1: return g(3)
        return pick(JADE, 3.4 + .5 * math.sin(z * .3))
    p.box(p.node((0, -7.5, 1), rx=-7), (-4.5, -1, -52), (9, 1, 52), sash)
    return p


def limb(l, w, seed, cuff):
    p = Boxes()
    if cuff:
        p.box(None, (-2.5, -2.5, -l), (5, 5, l + 1), lambda q, n: pick(SKIN, 1.6 + 1.6 * q[2] / l))
        for z in (3, l // 2 + 2): p.box(None, (-3.5, -3.5, -z - 2), (7, 7, 2), lambda q, n: g(2 + (int(q[0] + q[1]) % 2)))
    else: p.box(None, (-w / 2, -w / 2, -l), (w, w, l + 2), silk(JADE, seed, w, l, 0, 5))
    return p


def hand(s):
    p = Boxes()
    p.box(None, (-3.5, -1.2, -6), (7, 2, 6), lambda q, n: ("#ffe09a", True) if n[1] and math.hypot(q[0] - 3.5, q[2] - 3) < 1.2 else pick(SKIN, 2.8))
    for i, (x, l, a) in enumerate(((-3.2, 6, -9), (-1.1, 8, -3), (1.1, 7, 3), (3.2, 5, 9))):
        p.box(p.node((x, 0, -5.5), ry=a), (-.8, -1, -l), (1.6 and 2, 2, l), lambda q, n, l=l, i=i: g(3) if q[2] < 1.6 else pick(SKIN, 2 + 1.4 * (i % 2)))
    p.box(p.node((s * -3, 0, -2), ry=s * 42), (-1, -1, -6), (2, 2, 6), lambda q, n: pick(SKIN, 2.4))
    return p


def drape(k):
    """A sleeve of light, hanging from a forearm."""
    p = Boxes()
    l = (17, 30, 24, 19)[k]
    for j, y in enumerate((-3, 3)):
        def of(q, n):
            end = l - 9 * (1 - q[0] / 16) ** 1.5 - 3 * abs(math.sin(q[0] * .4 + j))
            z = l - q[2]
            if z > end: return None
            if z > end - 1.3: return g(3)
            t = z / end
            fold = math.sin(q[0] * .75 + j * 2 + .05 * z)
            return pick(VIOLET, 5.2 - 3.4 * t + .8 * fold) if t > .45 + .08 * fold else pick(JADE, 3.6 + .9 * fold - t)
        p.box(None, (0, y, -l), (16, 0, l), of)
    return p


def lotus(r=5):
    p = Boxes()
    for ring, (n, l, tilt) in enumerate(((7, 10, 58), (6, 9, 30), (4, 7, 10))):
        for i in range(n):
            at = Node(Node(None, (0, 0, 0), rz=360 * (i + .5 * ring) / n), (0, -1.2, 0), rx=tilt)
            def petal(q, m, l=l):
                e = 3 * math.sin(math.pi * min(1, (q[2] / l) ** .8 * .86 + .12)) - abs(q[0] - 3)
                return None if e < 0 else g(4) if q[2] > l - 1.5 else pick(("#a89ddc", "#d9d2f5", "#ffffff"), 2.4 * q[2] / l, True)
            p.box(at, (-3, 0, 0), (6, 0, l), petal)
    return p


def orb(moon):
    p = Boxes()
    def of(q, n):
        x, z = q[0] - 8, q[2] - 8; r = math.hypot(x, z)
        if r > 8: return None
        if r > 6.8: return g(3)
        if moon: return ("#ffffff", True) if r < 5.6 and math.hypot(x + 2.4, z - 1.6) > 4.6 else ("#665ca6", False)
        if r < 3: return HOT, True
        return g(3) if int((math.atan2(z, x) + math.pi) * 8 / math.pi) % 2 and r < 6 else ("#e9e4fb", True)
    p.box(None, (-8, -.5, 0), (16, 1, 16), of)
    return p


def head():
    p = Boxes()
    def face(q, n):
        x, z = abs(q[0] - 6), q[2]
        if n[1] < 0:
            if math.hypot(x, z - 10.2) < 1.1: return HOT, True       # the mark between its brows
            if x > 5 and z < 2 or x > 4 and z < 1: return None       # no face: an oval of light in the shade of the veil
            r = (x / 4.4) ** 2 + ((z - 6.8) / 5.8) ** 2
            return pick(SKIN, 4.4 - 1.6 * r, True) if r < 1 else pick(VIOLET, 2.6 - 1.2 * (r - 1))
        if n[2] < 0: return pick(SKIN, .6)
        return pick(HAIR, 1.4 + math.sin(q[1] * 1.7)) if q[1] > 3 or n[2] > 0 else pick(SKIN, 1.8)
    p.box(None, (-6, -6, 0), (12, 12, 13), face)
    p.box(None, (-6.6, -5, 8), (13, 12, 6), lambda q, n: pick(HAIR, 1.4 + 1.2 * math.sin((q[0] if n[1] else q[1]) * 1.6)) if n[1] >= 0 or q[2] > 4 else None)
    p.box(None, (-7.2, -6.8, 12), (14, 14, 2), lambda q, n: ("#8f7be8", True) if n[1] < 0 and int(q[0]) in (3, 10) else g(2 + q[2]))
    for i, (x, a, l, w, y) in enumerate(((0, 0, 17, 8, -6.6), (5, 20, 13, 7, -5.8), (-5, -20, 13, 7, -5.8), (8, 44, 10, 6, -3), (-8, -44, 10, 6, -3))):
        n = p.node((x, y, 13), ry=a, rx=7)                          # the crown: petals of a lotus
        def petal(q, m, l=l, w=w, i=i):
            e = w / 2 * math.sin(math.pi * min(1, (q[2] / l) ** .75 * .84 + .14)) - abs(q[0] - w / 2)
            if m[1] == 0: return None
            if e < 0: return None
            if e < 1: return g(3)
            if i == 0 and math.hypot(q[0] - w / 2, q[2] - 6) < 1.7: return ("#8f7be8", True)
            return pick(JADE, 2.4 + 2 * q[2] / l, True)
        p.box(n, (-w / 2, 0, 0), (w, 1, l), petal)
    p.box(None, (-3.5, -2, 13), (7, 7, 9), lambda q, n: g(3) if 1 <= q[2] < 3 else pick(HAIR, 1.4 + math.sin(q[0] + q[1])))
    p.box(None, (-2, -.5, 22), (4, 4, 4), lambda q, n: pick(HAIR, 2.4))
    for s in (1, -1):
        p.box(None, (s * 7 - .5, -3, -5), (1, 0, 8), lambda q, n: g(3) if int(q[2]) % 3 else None)
        p.box(None, (s * 7 - 1.5, -3.2, -8), (3, 1, 3), gem(3))
    return p


def veil(s):
    """It hangs from the crown on each side of the head."""
    def of(q, m):
        end = 4 * abs(math.sin(q[0] * .5 + s))
        x = q[0] if s > 0 else 9 - q[0]
        return None if q[2] < end else g(3) if q[2] < end + 1.2 or x > 8 else pick(JADE, 2.7 + 1.2 * math.sin(q[0] * 1.2))
    p = Boxes()
    p.box(None, (-4.5, 0, -46), (9, 0, 46), of)
    return p


def hair():
    p = Boxes()
    for i in range(4):
        of = torn(HAIR, 60 + i, False, .9, .6)
        p.box(None, (-6.5 + i * 3, .2 * i, -48), (4, 0, 48), lambda q, m, of=of: of(1 - q[2] / 48, q[0]))
    return p


def halo():
    p = Boxes()
    R = 46
    def of(q, n):
        x, z = q[0] - R, q[2] - R; r = math.hypot(x, z); a = math.atan2(z, x) + math.pi / 2
        c = abs((a / math.tau * 16 + .5) % 1 - .5) * 2                # sixteen petals, a ray between two
        if 23 < r < 24.5: return g(4)
        if 26 < r < 27.2: return g(2)
        tip = 28 + 13 * (1 - c ** 1.8)
        if 28 < r < tip: return g(3) if r > tip - 1.5 or c < .12 else pick(("#8579c4", "#a89ddc", "#cbc2f0", "#ece8fb"), (r - 28) / 3.4, True)
        if 28 < r < 45 and (1 - c) * r * .196 < .8: return g(4 if r < 38 else 3)
        return None
    p.box(None, (-R, 0, -R), (2 * R, 0, 2 * R), of)
    return p

SCARF = 11

def scarf(k):
    p = Boxes()
    def of(q, n):
        a = abs(q[0] - 3.5)
        if k == SCARF - 1 and q[2] < 5 - 1.4 * a: return None
        if a > 2.5 or k == SCARF - 1 and q[2] < 6.6 - 1.4 * a: return g(3)
        t = k + 1 - q[2] / 10
        return pick(VIOLET, 1.6 + .28 * t + .7 * math.sin(q[0] * 1.2 + .35 * t))
    p.box(None, (-3.5, 0, -10), (7, 0, 10), of)
    return p


PARTS = {"chest": chest, "waist": waist, "robe": robe, "head": head, "halo": halo, "hair": hair, "lotus": lotus, "upper": lambda: limb(17, 8, 11, False),
         "fore": lambda: limb(17, 6, 12, True), "sun": lambda: orb(False), "moon": lambda: orb(True),
         **{f"{f.__name__}_{side}": lambda f=f, s=s: f(s) for f in (hand, veil) for side, s in (("right", 1), ("left", -1))},
         **{f"drape{k}": lambda k=k: drape(k) for k in range(4)}, **{f"scarf{k}": lambda k=k: scarf(k) for k in range(SCARF)}}


def main():
    if "--look" in sys.argv:
        sheet = Image.new("RGBA", (1800, 1200), (100, 106, 140, 255))
        for i, f in enumerate(PARTS.values()):
            p = f()
            pts = [c for face in p.faces for c in face[0]]
            low, high = [min(c[k] for c in pts) for k in range(3)], [max(c[k] for c in pts) for k in range(3)]
            middle = [(a + b) / 2 for a, b in zip(low, high)]
            zoom = 230 / max(high[0] - low[0], high[2] - low[2])
            sheet.alpha_composite(seen([(p, Node())], (256, 290), 15, 5, zoom, middle, soft=0.7), (i % 7 * 257, i // 7 * 295))
        sheet.save(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, f in PARTS.items():
        print(name, write(f(), name, "celestial"))


if __name__ == "__main__":
    main()
