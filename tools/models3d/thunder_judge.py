"""
The judge of the tribulation, whose hammer brings the lightning down, see boxes.py. JudgePainter puts him together and moves him.

    python tools/models3d/thunder_judge.py        (plain Python: numpy and Pillow)
"""
import math

from boxes import Boxes, rnd, write
from celestial_eye import g, pick, plate, side

STORM = ("#07050f", "#100b20", "#1b1336", "#2a1e54", "#41307c")
SKIN = ("#140d28", "#241947", "#382866", "#523c8c", "#7358b4")
BOLT, CORE = "#a873ff", "#f1e4ff"
FIRE, SUN = "#ffb52e", "#fff3b8"


def vein(a, z, seed, w, every=1.0, lean=0):
    """A crack of lightning running up a face w wide."""
    k = z / 7
    x = lambda i: w * (.5 + .36 * (rnd(seed, i) * 2 - 1)) + lean * i
    c = x(math.floor(k)) + (x(math.floor(k) + 1) - x(math.floor(k))) * (k % 1)
    d = abs(a - c)
    if rnd(seed + 1, math.floor(k / 3)) > every: return None
    return (CORE, True) if d < .7 else (BOLT, True) if d < 1.6 else None


def stuff(tones, size, rim=0):
    def of(q, n):
        a, z, w, h = side(q, n, size)
        e = min(a, z, w - a, h - z)
        if e < rim: return g(3 if e < 1 else 1)
        return pick(tones, 1.4 + 1.3 * z / h + .7 * (math.sin(a * .3) > .3))     # broad folds, no more
    return of


def block(size, of, at=None):
    p = Boxes(); w, d, h = size
    p.box(None, at or (-w / 2, -d / 2, 0), size, of)
    return p


def head():
    size = (36, 32, 42)
    def of(q, n):
        a, z, w, h = side(q, n, size)
        x = abs(a - w / 2)
        if n[1] < 0:
            brow = 27 + .55 * x                                     # brows that meet over the nose and rise like flames
            if 1.5 < x < 16 and 0 <= z - brow < 4.6 - .1 * x: return (FIRE, True) if z - brow < 1.2 else pick(STORM, 0)
            eye = 22.5 + .28 * x
            if 3.5 < x < 14.5 and abs(z - eye) < 3.6 * (1 - abs(x - 9) / 8): return (SUN, True) if abs(z - eye) < 1.7 else (FIRE, True)
            if 2.5 < x < 16 and abs(z - eye) < 5: return pick(SKIN, 0)
            if x < 2.6 and 14 < z < 31: return pick(SKIN, 4 if x < 1.4 else 3)          # nose
            if x < 5 and 12.5 < z < 16: return pick(SKIN, 2.6 if x > 2 else 4)
            if x < 9 and abs(z - 9.5 + .12 * x) < 1: return pick(STORM, 0)               # a mouth turned down
            if x < 2.2 and 32 < z < 41: return (SUN, True) if x < 1 else (FIRE, True)     # the mark of heaven
            return pick(SKIN, 1.2 + z / 24 + .8 * (x > 9 and 15 < z < 20) - .07 * max(0, x - 11) * 2)
        return pick(SKIN, 1 + z / 30)
    return block(size, of)


def beard(k):
    size = ((30, 4, 34), (22, 4, 52), (12, 4, 66))[k]
    w, d, h = size
    def of(q, n):
        a, z = q[0], q[2]
        e = w / 2 * min(1, (z / h) * 1.35) ** .7 - abs(a - w / 2)
        if e < 0: return None
        s = math.sin((a - w / 2) * .7)
        if k == 2 and abs(a - w / 2) < 1: return (CORE, True)             # one thread of lightning
        return pick(SKIN, 1 + k * .8 + .7 * s)
    return block(size, of, (-w / 2, -2, -h))


def cap():
    p = Boxes()
    a = (44, 38, 13); b = (34, 20, 15)
    def jewel(x, z, w, h, n):
        r = math.hypot(x - w / 2, z - h / 2)
        if n[1] < 0 and r < 3.6: return (SUN, True) if r < 1.8 else (FIRE, True)
    p.box(None, (-22, -19, 0), a, plate(a, 3, STORM, 2, jewel))
    p.box(None, (-17, 0, 13), b, plate(b, 4, STORM, 1))
    return p


def wing():
    l = 62
    def of(q, n):
        x, z = q[0], q[2]
        e = min(z - 0, 11 - z, l - x) if x < l - 6 else 5.5 - math.hypot(x - l + 6, z - 5.5)
        if e < 0: return None
        if e < 1.2: return g(4 if z > 5 else 2)
        return pick(STORM, 1 + z / 5)
    return block((l, 2, 11), of, (0, -1, -5.5))


def torso():
    size = (104, 50, 84)
    robe = stuff(STORM, size)
    def of(q, n):
        x, z = abs(q[0] - 52), q[2]
        if n[1] < 0:
            if x < 21 and 14 < z < 54:                               # the badge of the court of thunder
                e = min(21 - x, z - 14, 54 - z)
                if e < 2: return g(3 if e < 1 else 1)
                u, v = q[0] - 52, z - 34
                zig = u - (6 if v > 3 else -4 if v < -5 else (v + 1) * -1.6)  + v * .55
                if abs(zig) < 3 and abs(v) < 16: return (SUN, True) if abs(zig) < 1.4 else (FIRE, True)
                return pick(STORM, 2.4 + math.sin(math.hypot(u, v) * .9))
            s = x - (84 - z) * .42                                  # the collars cross
            if -3 < s < 4: return g(4 if abs(s) < 1 else 2)
            if s <= -3: return pick(STORM, 3 + math.sin(z * .5))
        return robe(q, n)
    return block(size, of)


def roof(k):
    size = ((58, 52, 13), (48, 46, 11), (36, 38, 10))[k]
    return block(size, plate(size, 30 + k, STORM, 2))


def drum(awake=False):
    """A drum of thunder; or, once it is struck, only the three commas that chase each other on it."""
    R = 21
    p = Boxes()

    def face(q, n):
        if n[1] == 0: return None
        x, z = q[0] - R, q[2] - R
        r, a = math.hypot(x, z), math.atan2(z, x)
        if r > R: return None
        t = ((a - r * .21) * 3 / math.tau) % 1
        comma = .08 < t < .48 and 2 < r < R - 5
        stud = R - 5 < r < R - 2 and (a * 12 / math.tau) % 1 < .3
        if awake: return ((SUN if stud else CORE if .2 < t < .36 else BOLT), True) if comma or stud else None
        if r > R - 1.3: return g(4)
        if r > R - 5: return g(3 if stud else 1)
        return pick(STORM, 4) if comma else pick(STORM, 1 + r / 8)
    p.box(None, (-R, 0, -R), (2 * R, 0 if awake else 10, 2 * R), face)
    return p


def rail():
    R = 118
    def of(q, n):
        if n[1] == 0: return None
        x, z = q[0] - R, q[2]
        r = math.hypot(x, z)
        return None if not R - 6 < r < R else g(4) if r > R - 1.4 or r < R - 4.6 else (BOLT, True) if (math.atan2(z, x) * 30) % 1 < .5 else pick(STORM, 1)
    return block((2 * R, 2, R), of, (-R, 0, 0))

UPPER, FORE = (30, 30, 46), (34, 34, 44)


def fist():
    size = (24, 24, 22)
    def of(q, n):
        a, z, w, h = side(q, n, size)
        return pick(SKIN, 0) if n[2] == 0 and z % 5.5 < 1 and n[1] < 0 else pick(SKIN, 2 + z / 14)
    return block(size, of)


def hammer():
    p = Boxes()
    shaft = (9, 9, 84); h = (66, 38, 40)
    p.box(None, (-4.5, -4.5, -26), shaft, lambda q, n: g(3) if q[2] % 14 < 2 else pick(STORM, 2 + math.sin(q[2] * .8 + q[0])))
    def of(q, n):
        a, z, w, t = side(q, n, h)
        e = min(a, z, w - a, t - z)
        if e < 3: return g(4 if e < 1 else 2)
        if n[1]:
            if a < 13 or w - a < 13: return g(1) if e < 5 or abs((a if a < 13 else w - a) - 12) < 1 else pick(("#6e3f08", "#a8680f", "#d9952a"), 1 + z / 40)
            v = vein(z, a, 41, t, 1)
            return v or pick(STORM, 1.2 + z / 24)
        if n[0]:
            r = math.hypot(a - w / 2, z - t / 2)
            return (CORE, True) if r < 4 else (BOLT, True) if r < 8 or abs(r - 12) < 1 else pick(STORM, 1)
        return pick(STORM, 2.5)
    p.box(None, (-33, -19, 58), h, of)
    return p


PARTS = {"head": head, "cap": cap, "wing": wing, "torso": torso, "drum": drum, "drum_awake": lambda: drum(True), "rail": rail, "hammer": hammer, "fist": fist,
         "upper": lambda: block(UPPER, stuff(STORM, UPPER)), "fore": lambda: block(FORE, stuff(STORM, FORE, 4)),
         **{f"beard{k}": lambda k=k: beard(k) for k in range(3)}, **{f"roof{k}": lambda k=k: roof(k) for k in range(3)}}


if __name__ == "__main__":
    for name, f in PARTS.items():
        print(name, write(f(), name, "judge"))
