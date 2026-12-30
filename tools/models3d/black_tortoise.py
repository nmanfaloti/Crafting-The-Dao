"""
The Black Tortoise of winter, made of large boxes: see boxes.py. TortoisePainter puts it together, with the serpent of ice coiled on its
peak.

    python tools/models3d/black_tortoise.py [--look <picture>]        (plain Python: numpy and Pillow)

The origin of the shell is under its middle; 8 pixels are a block. Its terraces are TortoiseSettings.STEPS, on which people walk: the
first is one block high, each of the others half a block.
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, drawn, fur, locks, plates, rnd, seen, torn, write

NIGHT = ("#070b12", "#0e1620", "#172430", "#223644", "#35525c")
HIDE = ("#08131a", "#10212a", "#1a323b", "#28484f", "#44706f")
UNDER = ("#3c4a52", "#5b6c74", "#80929a", "#a8b8bc", "#d0dcdc")
ROCK = ("#1b2029", "#2b333f", "#414c5a", "#5e6c7b", "#8593a1")
SNOW = ("#b4c7dc", "#d5e3f0", "#ebf3fa", "#fafdff", "#ffffff")
RIME = ("#1f8fb4", "#3fd0e8", "#9ff4ff", "#e8feff")
ICE = ("#2d6f9f", "#4c9fcb", "#7fcbe8", "#b4e8f7", "#e8fbff")
PEARL = ("#41648c", "#6f97bc", "#a3c4dc", "#cfe3ef", "#f4fafc")
GILT = ("#6b4a1c", "#a87a2c", "#dcae4c", "#fbe08c")
BARK = ("#1f1712", "#36281e", "#50402f", "#6d5943")
NEEDLE = ("#0b2224", "#123432", "#1c4a42", "#2c6656", "#458a70")
DARK, MAW, GUM = "#020508", "#1a0a18", "#7a2440"
TEETH = ("#9fb0bc", "#d6e2e8", "#ffffff")
STEPS = (7, 6.65, 6.2, 5.7, 5.15, 4.5, 3.6)
UNIT = 2


def joint(p, parent, pivot=(0, 0, 0), **turns):
    """One that hangs from another, its pivot counted in the pixels of p."""
    return p.node(pivot, parent=parent, **turns)


class Large(Boxes):
    """Boxes whose pivots too are counted in pixels of the picture."""

    def node(self, pivot=(0, 0, 0), rx=0.0, ry=0.0, rz=0.0, parent=None):
        return super().node([v * self.unit for v in pivot], rx, ry, rz, parent)


def tooth(q, n):
    return TEETH[min(2, int(q[2]))], False


def comb(q, n):
    return (TEETH[1 + (q[2] > 1)], False) if int(q[1] + q[0]) % 3 != 2 and (q[2] < 1 or int(q[1] + q[0]) % 3 == 0) else None


def icicles(k):
    return torn(ICE, 2 + k * 1.3, False, 2, 0.35, 1.4)


# ============================================================================= THE ISLAND
def ridge(x, y):
    """How far this place is from the nearest of the eight ridges of its shell."""
    a = (math.degrees(math.atan2(y, x)) - 22.5) % 45
    return math.hypot(x, y) * math.sin(math.radians(min(a, 45 - a)))


def patch(x, y, seed, size=4.0):
    """Smooth random value from 0 to 1."""
    x, y = x / size + 50, y / size + 50
    i, j, f, g = int(x), int(y), x % 1, y % 1
    f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g)
    return (rnd(i, j, seed) * (1 - f) + rnd(i + 1, j, seed) * f) * (1 - g) + (rnd(i, j + 1, seed) * (1 - f) + rnd(i + 1, j + 1, seed) * f) * g


def ground(x, y, last):
    """The top of its shell: eight great plates between ridges of cold light, each grown ring after ring; snow lies here and there."""
    side = ridge(x, y)
    if side < 0.62:
        return RIME[1 + (rnd(x // 2 + 99, y // 2 + 99) > 0.6)], True
    snow = patch(x, y, 3)
    if snow > 0.60 and side > 1.5:
        return SNOW[min(4, int(1 + 2 * rnd(x + 99, y + 99, 2) + (snow > 0.7)))], False
    return NIGHT[max(0, min(4, int(round(1.6 + 1.4 * (side < 1.7) + 1.6 * (rnd(x + 99, y + 99) - 0.5) + 0.6 * last))))], False


def black_shell():
    p = Large(UNIT)
    low = 0
    for k, radius in enumerate(STEPS):
        top = 4 + 2 * k
        far = round(radius * 4) - 1                                                        # to the middle of a side of the eight
        wide = round(far * 0.4142)
        for turn, (half, deep) in ((0, (far, wide)), (0, (wide, far)), (45, (far, wide)), (45, (wide, far))):
            c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))

            def of(q, n, half=half, deep=deep, tall=top - low, k=k, c=c, s=s):
                x, y = q[0] - half, q[1] - deep
                x, y = x * c - y * s, x * s + y * c
                if n[2] > 0:
                    return ground(x, y, k == len(STEPS) - 1)
                if n[2] < 0:
                    return UNDER[1 + (int(q[0]) % 9 > 0) + (int(q[1]) % 9 > 0)], False
                u = int(q[1] if n[0] else q[0])
                if ridge(x, y) < 0.7:
                    return RIME[1], True
                if k == 0 and q[2] < 1:
                    return GILT[1 + (u % 4 > 1)], False
                return HIDE[max(0, min(4, (3 if q[2] > tall - 1 else 1) - (u % 6 == 0) + (rnd(u + 99, k, q[2]) > 0.7)))], False
            p.box(p.node((0, 0, -0.02 * (turn > 0) - 0.01 * (half < deep)), rz=turn), (-half, -deep, low), (2 * half, 2 * deep, top - low), of)
        low = top
    p.box(None, (-20, -20, -2), (40, 40, 2), lambda q, n: (UNDER[1 + (int(q[0]) % 8 > 0) + (int(q[1]) % 8 > 0)], False))
    for i in range(16):                                                                   # spines all around, but where its neck and its tail are
        a = 360 / 16 * (i + 0.5)
        if abs(math.cos(math.radians(a))) < 0.35:
            continue
        spine = p.node(rz=a - 90)
        long = 7 + 2 * (i % 2)
        horn = joint(p, spine, (0, 26, 2), rx=12)
        p.box(horn, (-2, 0, -2), (4, long - 2, 4), plates(HIDE, i, 4, 3, 0.6))
        p.box(joint(p, horn, (0, long - 2, 0), rx=12), (-1, -0.5, -1), (2, 5, 2), lambda q, n: (UNDER[min(4, 1 + int(q[1]))], False))
    for i in range(8):                                                                     # ice that hangs from its rim
        hang = p.node(rz=45 * i)
        of = icicles(i)
        p.box(joint(p, hang, (0, 27.1, 0.4), rx=-90), (-4, 0, 0), (8, 6, 0), lambda q, n, of=of: of(q[1] / 6, q[0]))
    return p


def pine(p, x, y, z, size, turn):
    """A pine under the snow: a trunk, then wide flat boxes, smaller and smaller."""
    trunk = p.node((x, y, z), rx=5, rz=turn)
    p.box(trunk, (-1, -1, 0), (2, 2, 3 * size + 2), fur(BARK, size, 9))
    node = trunk
    for k in range(size):
        wide = 2 * (size - k) + 3
        node = joint(p, node, (0, 0, 4 if k == 0 else 3), rz=28)
        of = fur(NEEDLE, 40 + k, 3)
        p.box(node, (-wide / 2, -wide / 2, 0), (wide, wide, 2),
              lambda q, n, of=of, k=k: (SNOW[2 + (rnd(q[0], q[1], k) > 0.5)], False) if n[2] > 0 and rnd(q[0], q[1], k, 1) > 0.25 or n[2] == 0 and q[2] > 1 and rnd(q[0], q[1], k, 2) > 0.45 else of(q, n))
        hang = torn(NEEDLE, k, False, 2, 0.4, 1.7)
        for side in range(4):
            p.box(joint(p, joint(p, node, rz=90 * side), (0, wide / 2, 0.2), rx=-72), (-wide / 2, 0, 0), (wide, 2, 0), lambda q, n, hang=hang: hang(q[1] / 2.4, q[0]))


def shard(p, x, y, z, tall, wide, lean, turn):
    def of(q, n):
        return ICE[max(0, min(4, int(0.8 + 3.4 * q[2] / tall + 1.2 * (rnd(q[0], q[1], q[2] // 2) - 0.5) + (n[0] > 0))))], q[2] > tall * 0.7
    node = p.node((x, y, z), rx=lean, rz=turn)
    p.box(node, (-wide / 2, -wide / 2, 0), (wide, wide, tall), of)
    p.box(joint(p, node, (0, 0, tall - 0.5), rz=45), (-wide / 4, -wide / 4, 0), (max(1, wide // 2), max(1, wide // 2), 2), lambda q, n: (ICE[4], True))


def black_garden():
    """What grows on its back: pines, a lantern that someone lit long ago, spikes of ice."""
    p = Large(UNIT)
    on = lambda degrees, r: (r * math.cos(math.radians(degrees)), r * math.sin(math.radians(degrees)))
    pine(p, *on(28, 17), 14, 5, 10)
    pine(p, *on(200, 21.5), 9, 4, 40)
    pine(p, *on(222, 18), 12, 3, 70)
    lamp = p.node((*on(318, 21), 9))
    stone = fur(ROCK, 60, 5, 0.6)
    p.box(lamp, (-1.5, -1.5, 0), (3, 3, 1), stone)
    p.box(lamp, (-0.5, -0.5, 1), (1, 1, 4), stone)
    p.box(lamp, (-1.5, -1.5, 5), (3, 3, 3), lambda q, n: ("#ffd070", True) if n[2] == 0 and 1 <= q[0 if n[1] else 1] < 2 and q[2] < 2 else ("#ff8a2a", True) if n[2] == 0 and q[2] < 2 and q[2] > 1 else stone(q, n))
    p.box(lamp, (-2.5, -2.5, 8), (5, 5, 1), lambda q, n: (SNOW[2], False) if n[2] > 0 else stone(q, n))
    p.box(lamp, (-1.5, -1.5, 9), (3, 3, 1), lambda q, n: (SNOW[3], False))
    for degrees, r, tall, wide, lean in ((262, 25, 7, 2, 12), (268, 25.6, 4, 2, -16), (155, 25, 8, 3, 10), (161, 25.6, 4, 2, -20), (62, 25, 6, 2, 14), (345, 25, 7, 3, -10), (351, 25.6, 4, 2, 18), (118, 22, 6, 2, 12)):
        shard(p, *on(degrees, r), 4 if r > 23 else 8, tall, wide, lean, degrees)
    return p


def black_peak():
    p = Large(UNIT)
    node = p.node((0, 0, 15.5))
    for k, (wide, tall) in enumerate(((11, 5), (9, 5), (6, 4), (4, 4))):
        of = fur(ROCK, 70 + k, tall, 0.2 * k)
        p.box(node, (-wide / 2, -wide / 2, 0), (wide, wide, tall), lambda q, n, of=of, k=k, tall=tall: (SNOW[1 + int(3 * rnd(q[0], q[1], k))], False) if n[2] > 0 or q[2] > tall - 1 - 2 * rnd(q[0], q[1], k) else of(q, n))
        node = joint(p, node, (0, 0, tall - 1), rx=5 * (-1) ** k, rz=33)
    return p


# ============================================================================= ITS HEAD AND LEGS
def black_neck():
    p = Large(1.5)
    hide = plates(HIDE, 3, 4, 4, 0.4)
    p.box(None, (-6, -12, -5), (12, 18, 11), lambda q, n: (UNDER[1 + (int(q[1]) % 4 > 0) + (int(q[1]) % 4 == 3)], False) if n[2] < 0 or n[0] and q[2] < 2 else hide(q, n))
    fin = torn(ICE, 2, False, 2, 0.4, 1.3)
    p.box(p.node((0, 0, 6), rx=-24), (0, -9, 0), (0, 14, 4), lambda q, n: fin(q[2] / 4, q[1]))
    return p


# From the middle outwards: K is the shade its eyes lie in, E and H their cold fire
FACE = ("........", "...KKKKK", "..KKKKEE", "..KEEHHE", "...KKEEK", "....KKK.", "........", "........", "........", "........")


def black_head():
    """Of a tortoise and a dragon: a broad beak of stone, eyes of ice under a heavy brow, horns swept back."""
    p = Large(1.5)
    hide = plates(HIDE, 7, 4, 4, 0.2)
    tints = {"K": (DARK, False), "E": (RIME[1], True), "H": (RIME[3], True)}
    face = drawn(FACE, 16, 10, tints, hide)

    def skull(q, n):
        if n[1] < 0:
            return face(q, n)
        if n[0] and q[1] < 5:
            mark = {1: "KKKK", 2: "EEKKK", 3: "HEEK", 4: "KKKK", 5: "KK"}.get(int(10 - q[2]), "")
            if int(q[1]) < len(mark):
                return tints[mark[int(q[1])]]
        return hide(q, n)
    p.box(None, (-8, -8, -4), (16, 14, 10), skull)

    def muzzle(q, n):
        if n[2] < 0:
            return GUM, False
        if q[2] < 1:
            return MAW, False
        if n[1] < 0 and 3 < q[2] < 5 and abs(abs(q[0] - 5) - 2.5) < 1:
            return DARK, False
        if q[2] < 2:
            return UNDER[2], False
        return hide(q, n)
    p.box(None, (-5, -17, -4), (10, 10, 6), muzzle)
    p.box(None, (-1.5, -18, -5), (3, 3, 6), lambda q, n: (UNDER[max(0, min(4, 1 + int(q[2] / 2)))], False))          # the hook of its beak
    for s in (1, -1):
        brow = p.node((s * 5.6, -9, 4.6), rx=12, rz=s * 14)
        p.box(brow, (-3, 0, 0), (6, 10, 2), plates(HIDE, 9, 3, 3, 1.4))
        horn = p.node((s * 6, 3, 5), rx=34, rz=-s * 22)
        for k, (w, long) in enumerate(((3, 8), (2, 7), (1, 5))):
            p.box(horn, (-w / 2, 0, -w / 2), (w, long, w), lambda q, n, k=k: (UNDER[min(4, 1 + k + (int(q[1]) % 3 == 2))], False))
            if k < 2:
                p.box(joint(p, horn, (0, long - 2, 0), rx=48, rz=-s * 30), (-0.5, 0, -0.5), (1, 5, 1), lambda q, n: (UNDER[3], False))
            horn = joint(p, horn, (0, long - 0.7, 0), rx=14, rz=s * 12)
        p.box(None, (2.6 if s > 0 else -4.6, -16.4, -6), (2, 2, 2), tooth)
        p.box(None, (3.2 if s > 0 else -4.2, -16, -9), (1, 1, 3), tooth)
        p.box(None, (4.7 * s, -14, -6), (0, 8, 2), lambda q, n: comb((q[0], q[1], 2 - q[2]), n))
        for k in range(3):                                                               # spikes of ice at its cheeks
            of = icicles(k)
            p.box(p.node((s * 8, 0, 2 - 3 * k), rz=-s * 30, ry=s * (60 + 20 * k)), (-2.5, 0, 0), (5, 9 - k, 0), lambda q, n, of=of, k=k: of(q[1] / (9 - k), q[0]))
    return p


def black_jaw():
    p = Large(1.5)
    skin = plates(UNDER, 12, 4, 3, -0.6)
    p.box(None, (-4, -11, -4), (8, 13, 4), lambda q, n: (GUM if 2 < q[0] < 6 and q[1] < 10 else MAW, False) if n[2] > 0 else skin(q, n))
    for s in (1, -1):
        p.box(None, (2.4 if s > 0 else -3.4, -10.8, 0), (1, 1, 4), tooth)
        p.box(None, (3.7 * s, -9, 0), (0, 8, 2), comb)
    for y, long, wide in ((-10, 8, 6), (-6, 10, 8), (-2, 8, 8)):                          # a beard of ice
        of = icicles(y)
        p.box(p.node((0, y, -4), rx=-62), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, of=of, long=long: of(q[1] / long, q[0]))
    return p


def black_leg():
    """A pillar, its shoulder under the shell; that of the side of +x, in front."""
    p = Large(1.5)
    hide = plates(HIDE, 20, 4, 4)
    p.box(None, (-8, -6, -3), (13, 13, 5), hide)
    p.box(None, (-5, -6, -10), (11, 11, 9), hide)
    p.box(None, (-5.5, -6.5, -6), (12, 12, 2), lambda q, n: (RIME[2], True) if n[1] < 0 and 5 <= q[0] < 7 else (GILT[1 + (int(q[0] + q[1]) % 3 > 0) + (q[2] > 1)], False))
    p.box(None, (-6, -8, -12), (13, 14, 3), plates(HIDE, 21, 4, 3, 0.6))
    for x in (-5, -1, 3):
        claw = p.node((x + 1.5, -7.5, -10.4), rx=14)
        p.box(claw, (-1, -3, -1), (2, 4, 2), lambda q, n: (UNDER[2], False))
        p.box(joint(p, claw, (0, -2.6, 0), rx=20), (-0.5, -3, -0.5), (1, 3, 1), lambda q, n: (UNDER[4], False))
    return p


def black_tail():
    p = Large(1.5)
    for k, (w, y, long) in enumerate(((9, -4, 11), (6, 6, 9), (4, 14, 8))):
        p.box(None, (-w / 2, y, -w / 2 + 1), (w, long, w - 1), plates(HIDE, 30 + k, 3, 3, 0.3))
        shard_ = icicles(k)
        p.box(p.node((0, y, w / 2), rx=-22), (0, 1, 0), (0, long, 4), lambda q, n, of=shard_: of(q[2] / 4, q[1]))
    return p


# ============================================================================= THE SERPENT OF ICE
def coil(thin):
    p = Large()
    back = plates(PEARL, 40, 3, 3, 0.3)
    parts = ((-1.5, 13, 3), (9, 9, 5), (17, 9, 7)) if thin else ((-0.5, 13, 9),)
    for y, long, w in parts:
        p.box(None, (-w / 2, y, -w / 2), (w, long, w),
              lambda q, n, w=w: (PEARL[4 if int(q[1]) % 3 else 2], False) if n[2] < 0 else (RIME[1 + (int(q[1]) % 4 < 2)], True) if n[2] > 0 and abs(q[0] - w / 2) < 1 else back(q, n))
    return p


def ice_coil():
    return coil(False)


def ice_tip():
    return coil(True)


SNAKE = ("......", "...KKK", "..KKEE", "..KEHE", "...KKK", "......", "......")


def ice_head():
    """Of a viper: a flat wedge, wide at its jaws, a ridge over each eye, two horns and a hood of ice."""
    p = Large()
    back = plates(PEARL, 41, 3, 3, 0.4)
    tints = {"K": ("#0b1d38", False), "E": ("#ff4a1a", True), "H": ("#ffe08a", True)}
    face = drawn(SNAKE, 12, 7, tints, back)

    def skull(q, n):
        if n[1] < 0:
            return face(q, n)
        if n[0] and q[1] < 4:
            mark = {1: "KKKK", 2: "EEKK", 3: "HEK", 4: "KK"}.get(int(7 - q[2]), "")
            if int(q[1]) < len(mark):
                return tints[mark[int(q[1])]]
        return back(q, n)
    p.box(None, (-6, -11, -2), (12, 14, 7), skull)
    p.box(None, (-4, 1, -3), (8, 12, 7), back)
    p.box(None, (-4, -20, -2), (8, 10, 4), lambda q, n: (GUM, False) if n[2] < 0 else (MAW, False) if q[2] < 1 else ("#0b1d38", False) if n[1] < 0 and q[2] > 2 and abs(abs(q[0] - 4) - 2) < 0.6 else back(q, n))
    for s in (1, -1):
        p.box(p.node((s * 4, -12, 4), rx=10, rz=s * 14), (-2, 0, 0), (4, 9, 1), lambda q, n: (ICE[1 + int(q[1] / 3)], False))
        horn = p.node((s * 4.4, -2, 4.4), rx=26, rz=-s * 16)
        p.box(horn, (-1, 0, -1), (2, 8, 2), lambda q, n: (ICE[min(4, 1 + int(q[1] / 2))], False))
        p.box(joint(p, horn, (0, 7.5, 0), rx=16), (-0.5, 0, -0.5), (1, 6, 1), lambda q, n: (ICE[4], True))
        p.box(None, (2 if s > 0 else -3, -19.5, -7), (1, 1, 5), tooth)
        p.box(None, (3.8 * s, -17, -4), (0, 7, 2), lambda q, n: comb((q[0], q[1], 2 - q[2]), n))
        for k in range(3):
            of = icicles(k + 3)
            p.box(p.node((s * 5, 1, 2 - 2 * k), rz=-s * (44 - 8 * k), ry=s * 70), (-3, 0, 0), (6, 12, 0), lambda q, n, of=of: of(q[1] / 12, q[0]))
    return p


def ice_jaw():
    p = Large()
    p.box(None, (-3.5, -16, -2), (7, 19, 2), lambda q, n: (GUM if 2 < q[0] < 5 else MAW, False) if n[2] > 0 else (PEARL[4 if int(q[1]) % 3 else 2], False))
    for s in (1, -1):
        p.box(None, (1.8 if s > 0 else -2.8, -15.6, 0), (1, 1, 3), tooth)
        p.box(None, (3.2 * s, -13, 0), (0, 9, 1), comb)
    p.box(p.node((0, -14, 0.6), rx=-8), (-1.5, -10, 0), (3, 12, 0), lambda q, n: ("#ff5a4a", False) if abs(q[0] - 1.5) < 0.6 and q[1] > 4 or abs(abs(q[0] - 1.5) - 1) < 0.6 and q[1] <= 4 else None)
    return p


def ice_spire():
    """What comes out of the ground when it strikes it."""
    p = Large(1.5)
    for x, y, tall, wide, rx, ry in ((0, 0, 20, 5, 0, 0), (3.5, 1, 14, 4, 4, 16), (-3.5, 0, 12, 4, -4, -18), (1, -3, 9, 3, 18, 4), (-1, 3, 8, 3, -20, -4)):
        node = p.node((x, y, -3), rx=rx, ry=ry)
        for k, (w, low, high) in enumerate(((wide, 0, 0.55), (wide - 1, 0.5, 0.82), (max(1, wide - 3), 0.8, 1))):
            low, long = int(tall * low), max(1, int(tall * (high - low)))
            p.box(joint(p, node, rz=22 * k), (-w / 2, -w / 2, low), (w, w, long), lambda q, n, k=k: (ICE[max(0, min(4, int(k + 0.6 + 2 * rnd(q[0], q[1], q[2] // 3) + (n[0] > 0))))], k == 2))
    return p


PARTS = {f.__name__: f for f in (black_shell, black_garden, black_peak, black_neck, black_head, black_jaw, black_leg, black_tail, ice_coil, ice_tip, ice_head, ice_jaw, ice_spire)}


def scaled(node, size):
    out = Node()
    out.r, out.t = node.r * size, node.t
    return out


def flipped(node):
    """The same on the side of -x."""
    out = Node()
    out.r, out.t = node.r.copy(), node.t.copy()
    out.r[0] *= -1
    out.t[0] *= -1
    return out


def look(path):
    part = {name: f() for name, f in PARTS.items()}
    whole = [(part[name], Node()) for name in ("black_shell", "black_garden", "black_peak")]
    for front in (-1, 1):
        leg = Node(None, (40, front * 40, 2), rz=-front * -12)
        whole += [(part["black_leg"], leg), (part["black_leg"], flipped(leg))]
    whole.append((part["black_tail"], Node(None, (0, 53, 2))))
    neck = Node(None, (0, -49, 4), rx=-27)
    whole.append((part["black_neck"], neck))
    neck = Node(neck, (0, -10, 0.5), rx=-2)
    whole.append((part["black_neck"], neck))
    face = scaled(Node(neck, (0, -13, 1.5), rx=30), 1.25)
    whole += [(part["black_head"], face), (part["black_jaw"], Node(face, (0, -9, -6), rx=18))]
    line = []
    for i in range(28):
        t, a = i / 27, i / 27 * 2.1 * 2 * math.pi
        w = 13.5 + (9 - 13.5) * t
        line.append((w * math.cos(a), -w * math.sin(a), 37 + 21 * (0.4 * t * t + 0.6 * t)))
    end = line[-1]
    line += [(end[0] * (1 - t), end[1] * (1 - t) - 12 * t, end[2] + 22 * t) for t in (0.2, 0.4, 0.6, 0.8, 1)]

    def towards(at, way, size):
        flat_ = math.hypot(way[0], way[1])
        return scaled(Node(None, at, rx=-math.degrees(math.atan2(way[2], flat_)), rz=math.degrees(math.atan2(way[0], -way[1]))), size)
    for i in range(1, len(line)):
        whole.append((part["ice_tip" if i == 1 else "ice_coil"], towards(line[i], [b - a for a, b in zip(line[i - 1], line[i])], min(1, 0.45 + 0.09 * i))))
    snake = towards((0, -16, 82), (0, -1, -0.1), 1.3)
    whole += [(part["ice_head"], snake), (part["ice_jaw"], Node(snake, (0, -3, -2), rx=22))]
    alone = [(part["black_head"], Node()), (part["black_jaw"], Node(None, (0, -9, -6), rx=22))]
    viper = [(part["ice_head"], Node()), (part["ice_jaw"], Node(None, (0, -3, -2), rx=28))]
    sheet = Image.new("RGBA", (2000, 1700), (92, 104, 96, 255))
    sheet.alpha_composite(seen(whole, (2000, 1040), 34, 14, 7.6, (0, -14, 34), 420, 0.25), (0, 0))
    sheet.alpha_composite(seen(alone, (640, 640), 34, 8, 10, (0, -4, 2)), (0, 1050))
    sheet.alpha_composite(seen(alone, (480, 640), 4, 4, 10, (0, -4, 2)), (640, 1050))
    sheet.alpha_composite(seen(viper, (520, 640), 34, 10, 12, (0, -6, 0)), (1120, 1050))
    sheet.alpha_composite(seen([(part["ice_spire"], Node())], (360, 640), 20, 10, 12, (0, 0, 12)), (1640, 1050))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name))


if __name__ == "__main__":
    main()
