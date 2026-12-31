"""
The eye of the sky, see boxes.py: an opening in the sky with a thread of light around it, three plain rings that go
in, a slit on their light. EyePainter opens it and makes it
look. It is made of gold, and once more of violet for the tribulation.

    python tools/models3d/celestial_eye.py        (plain Python: numpy and Pillow)
"""
import math

from boxes import Boxes, rnd, write

GOLD = ("#6e3f08", "#a8680f", "#d9952a", "#ffc855", "#fff0b8")


def g(k, lit=False): return GOLD[max(0, min(4, int(k)))], lit


def pick(t, tone, lit=False): return t[max(0, min(len(t) - 1, int(round(tone))))], lit


def side(q, n, size):
    """Across, up, and how wide and tall that face is."""
    sx, sy, sz = size
    return (q[1], q[2], sy, sz) if n[0] else (q[0], q[2], sx, sz) if n[1] else (q[0], q[1], sx, sy)


def plate(size, seed, tones=GOLD, rim=2, marks=None):
    def of(q, n):
        a, z, w, h = side(q, n, size)
        e = min(a, z, w - a, h - z)
        if e < 1: return g(4 if z > h - 1 else 3)
        if e < rim: return g(1)
        c = marks(a, z, w, h, n) if marks else None
        if c is not None: return c
        return pick(tones, 1.2 + 1.8 * z / h + .8 * (rnd(seed, a // 2, z // 2) - .5))
    return of


# half its width, how high it opens, how low: the same in EyePainter
W, UP, LOW = 104, 46, 34
# the width of a slice of its edge
SLICE = 8
LOOKS = {"eye": dict(edge=("#e8b040", "#fff0b8"), deep=("#1c1d48", "#10122e", "#070818"),
                     fire=("#7a2f08", "#d9801c", "#ffc855", "#fffbe0"), slit="#0a0508"),
         "eye_violet": dict(edge=("#7d50d8", "#c9a4ff"), deep=("#1a0f38", "#110926", "#090515"),
                            fire=("#2c1064", "#6a2cd0", "#b07cff", "#f6ecff"), slit="#07030f")}
RINGS = ((37, 26), (29, 18), (21, 0))


def edge(c):
    """A slice of the thread of light around the opening, from the inside outwards."""
    p = Boxes()
    p.box(None, (0, 0, 0), (SLICE, 0, 4), lambda q, n: (c["edge"][int(q[2] < 2)], True))
    return p


def curve(x, h):
    return h * max(0, 1 - (x / W) ** 2) ** .8


def step(c, k):
    """A plain terrace of the night around the iris, darker as it goes in; it goes past the opening, which cuts it in the game."""
    p = Boxes()
    hole = .84 - .17 * k
    wider = hole + .09                                                # around the iris, but not up to what is under it

    def of(q, n):
        x, z = q[0] - W - 24, q[2] - LOW - 24
        h = UP if z > 0 else LOW
        inside = abs(z) < curve(x / hole, h * hole) or math.hypot(x, z - 5) < 40 - 3 * k and abs(z) < curve(x / wider, h * wider)
        return None if k < 2 and inside else (c["deep"][k], False)
    p.box(None, (-W - 24, 0, -LOW - 24), (2 * W + 48, 0, UP + LOW + 48), of)
    return p


def ring(c, k):
    p = Boxes()
    size, hole = RINGS[k]

    def of(q, n):
        r = math.hypot(q[0] - size, q[2] - size)
        if r > size or r < hole: return None
        if k == 2: return c["fire"][3 if r < 14 else 2], True
        return c["fire"][k + (r < hole + 2)], True
    p.box(None, (-size, 0, -size), (2 * size, 0, 2 * size), of)
    return p


def slit(c):
    p = Boxes()
    p.box(None, (-7, 0, -18), (14, 0, 36), lambda q, n: (c["slit"], False) if abs(q[0] - 7) < 6.5 * max(0, 1 - ((q[2] - 18) / 18) ** 2) ** .8 else None)
    return p


PARTS = {"edge": edge, **{f"step{k}": lambda c, k=k: step(c, k) for k in range(3)},
         **{f"ring{k}": lambda c, k=k: ring(c, k) for k in range(3)}, "slit": slit}


if __name__ == "__main__":
    for folder, look in LOOKS.items():
        for name, f in PARTS.items():
            print(name, write(f(look), name, folder))
