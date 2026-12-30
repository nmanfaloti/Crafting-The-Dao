"""
The beasts that guard the strong herbs, made of large boxes: see boxes.py. BeastPainter puts them together and moves them.

    python tools/models3d/herb_guardians.py [--look <picture>]        (plain Python: numpy and Pillow)

The head looks towards -y. Each part turns around its origin: a leg hangs from it, a tail goes back from it, a head goes forward.
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, fur, plates, rnd, seen, torn, write
from white_tiger import COATS, bands, folded, rings

DARK, MAW, GUM = "#07080d", "#2a0a12", "#8a2838"
TEETH = ("#b9b09a", "#e6dfca", "#fbf7ea")
SNOWY = COATS["white"]
FROST = ("#141f33", "#22344f", "#35506f", "#55789a", "#86acc8")
PALE = ("#5f7f9c", "#86a7c0", "#aecbde", "#d3e6f0", "#f2fafd")
ICE = ("#3f8fc4", "#6cc0ea", "#aee6fb", "#f0fcff")
STORM = ("#0b0e2a", "#141a45", "#212b6b", "#344394", "#5568bf")
GOLD = ("#a4600c", "#e09a1c", "#ffcc44", "#fff2b0")
BASALT = ("#0d0a0d", "#1a1418", "#2a2126", "#40343a", "#5c4c50")
FIRE = ("#8c1804", "#e0440a", "#ff8f1f", "#ffe07a")
JADE = ("#08301f", "#0f4f38", "#1b7a55", "#33a878", "#74dba6")
CREAM = ("#7d7f45", "#a9a862", "#cfcd88", "#ece8b4", "#f8f6d6")
HORN = ("#4a4032", "#7d705a", "#b3a588", "#e4dabd")


# ============================================================================= WHAT THEY SHARE
def tooth(q, n):
    return TEETH[min(2, int(q[2]))], False


def comb(q, n):
    return (TEETH[1], False) if int(q[1] + q[0]) % 2 == 0 else None


def under(base, belly, high, wave=2):
    """One hide above, another below."""
    return lambda q, n: belly(q, n) if n[2] < 0 or n[2] == 0 and q[2] < high + (int(q[0] + q[1]) % 4 < wave) else base(q, n)


def cracks(tones, seed, step=8, much=0.45):
    """Thin broken lines of light, up its sides and across its back."""
    def of(q, n):
        u, v = (q[1], q[2]) if n[0] else (q[0], q[2]) if n[1] else (q[1], q[0])
        lane = int((u + 40) // step)
        off = (u + 40) % step - step / 2 - 1.6 * (abs((v * 0.9 + lane * 2.3) % 4 - 2) - 1)
        if abs(off) < 0.55 and rnd(seed, lane, v // 5, n[0] + 2, n[2] + 2) < much:
            return tones[2 if rnd(seed, lane, v) < 0.6 else 3], True
        return None
    return of


def face(rows, wide, tall, sides, tints, base):
    """A skull: rows from the top, each from the middle outwards; sides[row] from the front backwards."""
    def of(q, n):
        r = int(tall - q[2])
        if n[1] < 0:
            a = int(abs(q[0] - wide / 2))
            mark = rows[r][a] if r < len(rows) and a < len(rows[r]) else "."
        elif n[0]:
            mark = sides.get(r, "")
            mark = mark[int(q[1])] if int(q[1]) < len(mark) else "."
        else:
            mark = "."
        return tints[mark] if mark in tints else base(q, n)
    return of


def burning(eye, hot, **more):
    return {"K": (DARK, False), "E": (eye, True), "H": (hot, True), **more}


def muzzle(wide, hide, nose, tip):
    """Its upper jaw, seen from below too; tip is how high its nose is."""
    def of(q, n):
        a = abs(q[0] - wide / 2)
        if n[2] < 0:
            return GUM, False
        if n[1] < 0 and q[2] > tip and a < min(2, wide / 2 - 1) or n[2] > 0 and q[1] < 1 and a < min(2, wide / 2 - 1):
            return nose, False
        if q[2] < 1:
            return MAW, False
        return hide(q, n)
    return of


def teeth(p, node, x, y, long, drop, up=False, row=4):
    """Fangs, and a row of small teeth behind; they fall from their node, or rise."""
    for s in (1, -1):
        p.box(node, (x - 1 if s > 0 else -x, y, 0 if up else -drop), (1, 1, drop), tooth)
        p.box(node, ((x - 0.4) * s, y + 1.6, 0 if up else -1), (0, row, 1), comb)


def jaw_of(wide, long, tall, skin, fang):
    p = Boxes()
    p.box(None, (-wide / 2, -long, -tall), (wide, long + 1, tall), lambda q, n: (GUM if 1 < q[0] < wide - 1 and q[1] < long - 1 else MAW, False) if n[2] > 0 else skin(q, n))
    teeth(p, None, wide / 2 - 0.4, -long + 0.3, long, fang, True, int(long) - 4)
    return p


def claws(p, node, y, z, wide, tone=TEETH):
    for x in (-wide / 2 + 0.3, -0.5, wide / 2 - 1.3):
        p.box(node, (x, y - 1.6, z), (1, 2, 1), lambda q, n: (tone[2 if q[1] < 1 else 1], False))


def collar(p, spots, tones, shines, node=None):
    """Locks around its neck: (how many, where along it, from how far, how long, how wide, how open)."""
    seed = 0
    for count, y, r, long, wide, tilt in spots:
        for k in range(count):
            seed += 1
            a = 360 / count * (k + 0.5 * (y % 2))
            of = torn(tones, seed * 1.7, shines, 0.3, 0.6)
            p.box(p.node((0, y, r), rx=tilt + 8 * rnd(seed), parent=p.node(ry=a, parent=node)), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, of=of: of(q[1] / long, q[0]))


# ============================================================================= THEIR LEGS
ANKLE = 2.5


class Legs:
    """leg, shin and paw in front; hind, shank, heel and paw behind. tall is how high they turn, knee the length of the upper bones: the
    others follow, a little longer than needed for the knees to stay bent. BeastPainter counts the same."""

    def __init__(self, tall, fore, back, knee, hide, low, foot):
        self.fore, self.back, self.knee, self.hide, self.low, self.foot = fore, back, knee, hide, low, foot
        self.shin_long, self.shank_long, self.heel_long = lengths(tall, knee)

    def bone(self, size, long, more, paint):
        w, d = size
        return Boxes().box(None, (-w / 2, -d / 2, -long - 1), (w, d, long + 1 + more), paint(long + 1 + more))

    def leg(self):
        return self.bone(self.fore[0], self.knee, 4, lambda t: self.hide(1, t))

    def shin(self):
        return self.bone(self.fore[1], self.shin_long, 1, lambda t: self.low(2, t))

    def hind(self):
        return self.bone(self.back[0], self.knee, 4, lambda t: self.hide(3, t))

    def shank(self):
        return self.bone(self.back[1], self.shank_long, 2, lambda t: self.low(4, t))

    def heel(self):
        return self.bone((self.back[1][0], 3), self.heel_long, 1, lambda t: self.low(5, t))

    def paw(self):
        p = Boxes()
        self.foot(p, p.node((0, 0, -ANKLE)))
        return p


def lengths(tall, knee):
    """Of its shin, its shank, and the bone over its hind paw."""
    return math.floor(tall - knee - ANKLE + 1.5), tall - knee - 1, 3 if tall < 16 else 4


def paw(wide, long, hide, claw=TEETH, dark=DARK):
    def of(p, node):
        p.box(node, (-wide / 2, -long + 3, 0), (wide, long, 3), lambda q, n: (dark, False) if (n[1] < 0 or n[2] > 0 and q[1] < 2) and wide > 4 and int(q[0]) in (1, wide - 2) and q[2] < 2.5 else hide(q, n))
        claws(p, node, -long + 3, 0, wide, claw)
    return of


# ============================================================================= THE WHITE TIGER
TIGER_FACE = ("LLL..", "...LL", "L.KKK", ".KKEE", "LKEHK", ".KKK.", "....L", "...L.")


def tiger():
    c, name = SNOWY, {}
    coat = lambda seed, tall, tone=0.0, marks=None: fur(c["fur"], seed, tall, tone, marks)

    def chest():
        p = Boxes()
        p.box(None, (-6, -16, -6), (12, 17, 12), coat(1, 12, marks=bands(c, ((2.5, 2, 4, 12), (6.5, 1.4, 6, 12), (10, 2.2, 2, 12), (14, 1.4, 5, 12)), 1)))
        p.box(None, (-4.5, -14, 6), (9, 10, 2), coat(2, 2, 0.8, bands(c, ((2.5, 2, 0, 2), (6.5, 1.4, 0, 2)), 3)))
        p.box(p.node((0, -14, 2), rx=-8), (-4.5, -7, -5), (9, 8, 9), coat(5, 9, marks=bands(c, ((3, 1.6, 3, 9),), 4)))
        return p

    def rump():
        p = Boxes()
        p.box(None, (-5, -3, -4), (10, 13, 9), coat(3, 9, marks=bands(c, ((5, 1.4, 4, 9), (8.5, 2, 2, 9), (11.6, 1.2, 4, 9)), 5)))
        p.box(None, (-5.5, 9, -5), (11, 9, 11), coat(4, 11, marks=bands(c, ((2.4, 2, 4, 11), (6.2, 1.6, 6, 11)), 2)))
        return p

    def head():
        p = Boxes()
        tints = burning("#2f9dff", "#d8f4ff", L=(c["stripe"][1], False))
        base = fur(c["fur"], 7, 8, 0.4)
        p.box(None, (-5, -9, -3), (10, 9, 8), face(TIGER_FACE, 10, 8, {2: "KK", 3: "EKK", 4: "KK..LL", 6: "...LLL"}, tints, base))
        for x in (-5, 1):
            p.box(None, (x, -10, 3), (4, 2, 2), fur(c["fur"], 8, 2, 0.8))
        p.box(None, (-3, -14, -4), (6, 6, 4), muzzle(6, fur(c["belly"], 9, 4, 0.8), "#7a2c38", 3))
        teeth(p, p.node((0, 0, -4)), 2.6, -13.7, 0, 3)
        for s in (1, -1):
            ear = fur(c["fur"], 11, 4)
            p.box(p.node((s * 3.6, -3, 4.5), rx=-12, ry=s * 16), (-2, 0, 0), (4, 2, 4), lambda q, n: None if (q[0] < 1 or q[0] > 3) and q[2] > 3 else (DARK, False) if n[1] < 0 and 1 < q[0] < 3 and q[2] < 3 else ear(q, n))
            of = torn(c["mane"], 9 + s, False)
            p.box(p.node((s * 5, -4, -1), rz=-s * 34), (0, 0, -4), (0, 5, 7), lambda q, n: of(q[1] / 5, q[2]))
        return p
    legs = Legs(15, ((5, 6), (4, 5)), ((5, 8), (4, 4)), 8, lambda s, t: fur(c["fur"], 20 + s, t, marks=rings(c, (10, 6, 2))), lambda s, t: fur(c["fur"], 20 + s, t, marks=rings(c, (5, 1.5))), paw(5, 8, fur(c["paw"], 24, 3, 0.6)))
    tail = lambda: Boxes().box(None, (-1.5, 0, -1.5), (3, 6, 3), fur(c["fur"], 40, 3, marks=lambda q, n: (c["stripe"][2], False) if 3.5 < q[1] < 5 else None))
    return dict(chest=chest, rump=rump, head=head, jaw=lambda: jaw_of(5, 8, 2, fur(c["belly"], 10, 2, 0.4), 2), tail=tail, **parts_of(legs))


def parts_of(legs):
    return dict(leg=legs.leg, shin=legs.shin, hind=legs.hind, shank=legs.shank, heel=legs.heel, paw=legs.paw)


# ============================================================================= THE WOLF OF FROST
WOLF_FACE = ("....", "KKKK", "KKEE", "KEHK", "KKK.", "....", "....")


def spike(p, node, wide, tall, tones=ICE):
    p.box(node, (-wide / 2, -wide / 2, 0), (wide, wide, tall), lambda q, n: (tones[min(3, int(4 * q[2] / tall + 0.6 * rnd(q[0], q[1], q[2])))], q[2] > tall * 0.4))
    if wide > 1:
        p.box(p.node((0, 0, tall - 0.4), rz=45, parent=node), (-0.5, -0.5, 0), (1, 1, 3), lambda q, n: (tones[3], True))


def wolf():
    coat, pale = (lambda seed, tall, tone=0.0: fur(FROST, seed, tall, tone)), (lambda seed, tall, tone=0.0: fur(PALE, seed, tall, tone))

    def spikes(p, spots):
        for y, wide, tall, rx, x in spots:
            spike(p, p.node((x, y, 4.4), rx=rx, ry=6 * x), wide, tall + 2)
        return p

    def chest():
        p = Boxes()
        p.box(None, (-4.5, -14, -6), (9, 14, 12), under(coat(1, 12), pale(2, 12), 2))
        p.box(p.node((0, -12, 2), rx=-20), (-3.5, -7, -4), (7, 9, 8), under(coat(7, 8), pale(8, 8), 2))
        collar(p, ((8, -14, 4, 9, 6, 26), (8, -11, 5, 9, 6, 22)), ("#22344f", "#55789a", "#aecbde", "#f2fafd"), False)
        return spikes(p, ((-9, 2, 6, -38, 1.5), (-6, 2, 8, -44, -1.5), (-2, 2, 6, -46, 1), (-10, 1, 5, -30, -2)))

    def rump():
        p = Boxes()
        p.box(None, (-3.5, -4, -3), (7, 12, 8), under(coat(3, 8), pale(4, 8), 1))
        p.box(None, (-4, 7, -4), (8, 7, 9), under(coat(5, 9), pale(6, 9), 1))
        return spikes(p, ((2, 2, 5, -50, -1), (6, 1, 5, -52, 0.8)))

    def head():
        p = Boxes()
        p.box(None, (-4, -8, -3), (8, 8, 7), face(WOLF_FACE, 8, 7, {1: "KKK", 2: "EKK", 3: "KK"}, burning("#58d4ff", "#f4feff"), coat(9, 7, 0.3)))
        for x in (-4, 1):
            p.box(p.node((x + 1.5, -9, 2), rx=8), (-1.5, 0, 0), (3, 6, 2), coat(10, 2, 1))
        p.box(None, (-2, -16, -3), (4, 9, 3), muzzle(4, under(coat(11, 3, 0.6), pale(12, 3), 1), "#0a0e18", 1.4))
        teeth(p, p.node((0, 0, -3)), 2, -15.7, 0, 3, row=6)
        for s in (1, -1):
            ear = coat(13, 6)
            p.box(p.node((s * 2.8, -2.4, 3.6), rx=-16, ry=s * 10), (-1.5, 0, 0), (3, 1, 6), lambda q, n: None if q[2] > 3 and abs(q[0] - 1.5) > 0.6 and q[2] > 4.5 else (PALE[1], False) if n[1] < 0 and abs(q[0] - 1.5) < 0.6 and q[2] < 4 else ear(q, n))
            of = torn(("#35506f", "#86acc8", "#d3e6f0", "#f2fafd"), 5 + s, False)
            p.box(p.node((s * 4, -4, 0), rz=-s * 28), (0, 0, -4), (0, 7, 7), lambda q, n: of(q[1] / 7, q[2]))
        return p
    legs = Legs(16, ((4, 5), (3, 3)), ((4, 7), (3, 3)), 8, lambda s, t: coat(20 + s, t), lambda s, t: under(coat(20 + s, t, 0.4), pale(24, t), 3), paw(4, 6, fur(PALE, 25, 3, 0.4), (ICE[1], ICE[2], ICE[3])))

    def tail():
        p = Boxes()
        p.box(None, (-1.5, 0, -1.5), (3, 6, 3), coat(30, 3))
        for k in range(4):
            of = torn(("#22344f", "#55789a", "#aecbde", "#f2fafd"), 3 + k, False)
            p.box(p.node(rx=7, ry=45 * k), (-3.5, 0, 0), (7, 9, 0), lambda q, n, of=of: of(q[1] / 9, q[0]))
        return p
    return dict(chest=chest, rump=rump, head=head, jaw=lambda: jaw_of(3, 9, 1, pale(14, 1, 0.4), 2), tail=tail, **parts_of(legs))


# ============================================================================= THE QILIN OF THUNDER
QILIN_FACE = ("GG.", ".KK", "KEE", "KHK", ".K.", "...")


def qilin():
    veins = lambda seed, much=0.4: cracks(GOLD, seed, 7, much)
    scale = lambda seed, tone=0.0, much=0.4: plates(STORM, seed, 3, 3, tone, veins(seed, much))
    flame = ("#a4600c", "#ffb62e", "#ffe27a", "#fffbe0")

    def crest(p, node, spots, wide=5):
        for k, (y, z, long, rx) in enumerate(spots):
            of = torn(flame, 2 + 1.3 * k, True, 0.2)
            p.box(p.node((0, y, z), rx=rx, parent=node), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, of=of, long=long: of(q[1] / long, q[0]))
            p.box(p.node((0, y, z), rx=rx, parent=node), (0, 0, -2), (0, long, 4), lambda q, n, of=of, long=long: of(q[1] / long, q[2]))

    belly = plates(GOLD, 4, 3, 3, -1.6)

    def chest():
        p = Boxes()
        p.box(None, (-4.5, -14, -5), (9, 13, 11), under(scale(1), belly, 1))
        crest(p, None, [(-10, 5.4, 7, 34), (-5, 5.4, 7, 34)], 3)
        return p

    def rump():
        p = Boxes()
        p.box(None, (-3.5, -4, -3), (7, 12, 8), under(scale(2), belly, 1))
        p.box(None, (-4, 7, -4), (8, 8, 9), scale(3))
        crest(p, None, [(0, 4.8, 7, 34), (5, 4.8, 7, 34), (10, 4.8, 7, 34)], 3)
        return p

    def head():
        """A long neck first, then the head of a dragon."""
        p = Boxes()
        neck = p.node((0, 3, -3), rx=30)
        p.box(neck, (-3, -4, -3), (6, 7, 19), lambda q, n, of=scale(5, 0, 0.6), low=plates(GOLD, 6, 3, 3, -1.4): low(q, n) if n[1] < 0 and 1 < q[0] < 5 else of(q, n))
        for k in range(6):
            of = torn(flame, 4 + 1.9 * k, True, 0.25)
            for ry in (0, 24, -24):
                p.box(p.node((0.6 * (ry > 0) - 0.6 * (ry < 0), 2.6, 2.4 * k), rx=36, rz=-ry, parent=neck), (-2.5, 0, 0), (5, 8, 0), lambda q, n, of=of: of(q[1] / 8, q[0]))
        top = p.node((0, -5, 11.5))
        skin = plates(STORM, 8, 3, 3, 0.6)
        p.box(top, (-3, -6, -2), (6, 8, 6), face(QILIN_FACE, 6, 6, {1: "KKK", 2: "EKK", 3: "KK"}, burning("#ffd23c", "#fffce0", G=(GOLD[2], True)), skin))
        p.box(top, (-2, -12, -2), (4, 7, 3), muzzle(4, skin, "#05071a", 1.5))
        teeth(p, p.node((0, 0, -2), parent=top), 2, -11.7, 0, 2, row=4)
        jaw = p.node((0, -4, -2), rx=16, parent=top)
        p.box(jaw, (-1.5, -7, -1), (3, 8, 1), lambda q, n: (GUM, False) if n[2] > 0 else (STORM[3], False))
        beard = torn(flame, 7, True, 0.2)
        p.box(p.node((0, -5, -1), rx=-58, parent=jaw), (-1.5, 0, 0), (3, 6, 0), lambda q, n: beard(q[1] / 6, q[0]))
        gilt = lambda q, n: (GOLD[max(0, min(3, int(1 + q[2] / 3 + (n[0] > 0) - (n[1] > 0))))], q[2] > 5)
        for s in (1, -1):
            horn = p.node((s * 1.8, 0, 3.6), rx=-34, ry=s * 20, parent=top)                       # antlers
            p.box(horn, (-1, -1, 0), (2, 2, 6), gilt)
            up = p.node((0, 0, 5.4), rx=20, ry=s * 6, parent=horn)
            p.box(up, (-0.5, -0.5, 0), (1, 1, 7), lambda q, n: (GOLD[2 + (q[2] > 4)], True))
            p.box(p.node((0, 0, 4), rx=44, ry=s * 10, parent=horn), (-0.5, -0.5, 0), (1, 1, 6), lambda q, n: (GOLD[2 + (q[2] > 3)], True))
            p.box(p.node((0, 0, 3), rx=-30, parent=up), (-0.5, -0.5, 0), (1, 1, 4), lambda q, n: (GOLD[3], True))
            ear = plates(STORM, 9, 3, 3)
            p.box(p.node((s * 3, 0, 1.6), rz=-s * 40, rx=16, parent=top), (-0.5, 0, -1), (1, 4, 2), ear)
        return p

    def hoof(p, node):
        p.box(node, (-2, -2.5, 0), (4, 5, 2), lambda q, n: (GOLD[1 + (q[2] > 1)], q[2] > 1))
        for k, ry in enumerate((0, 70, -70)):
            of = torn(flame, 5 + k, True, 0.2)
            p.box(p.node((0, 1, 2), rx=48, rz=ry, parent=node), (-1.5, 0, 0), (3, 5, 0), lambda q, n, of=of: of(q[1] / 5, q[0]))
    legs = Legs(18, ((4, 5), (3, 3)), ((4, 7), (3, 3)), 9, lambda s, t: scale(20 + s), lambda s, t: plates(STORM, 24 + s, 3, 3, 0.2), hoof)

    def tail():
        p = Boxes()
        p.box(None, (-1, 0, -1), (2, 6, 2), plates(STORM, 30, 2, 3, 0.6))
        for k in range(3):
            of = torn(flame, 3 + k, True, 0.15)
            p.box(p.node(rx=8, ry=60 * k), (-2.5, 0, 0), (5, 9, 0), lambda q, n, of=of: of(q[1] / 9, q[0]))
        return p
    return dict(chest=chest, rump=rump, head=head, tail=tail, **parts_of(legs))


# ============================================================================= THE LION OF EMBERS
LION_FACE = ("......", "...KKK", ".KKKKK", ".KKEEE", "..KEHK", "...KKK", "......", "......", "......")


def lion():
    lava = lambda seed, much=0.5: cracks(FIRE, seed, 7, much)
    rock = lambda seed, tall, tone=0.0, much=0.5: fur(BASALT, seed, tall, tone, lava(seed, much), 4)

    def stones(p, spots):
        """On its back."""
        for y, x in spots:
            p.box(p.node((x, y, 5), rx=-28, rz=20 * x), (-2, -2, 0), (4, 4, 4), lambda q, n, of=fur(BASALT, 40 + y, 4, 1): (FIRE[2], True) if n[2] == 0 and q[2] < 1.2 else of(q, n))
        return p

    def chest():
        p = Boxes()
        p.box(None, (-7, -16, -6), (14, 16, 13), rock(1, 13))
        return stones(p, ((-10, 0), (-4, 2)))

    def rump():
        p = Boxes()
        p.box(None, (-5, -4, -4), (10, 14, 10), rock(2, 10))
        p.box(None, (-6, 9, -5), (12, 9, 12), rock(3, 12))
        return stones(p, ((2, -1), (7, 1), (12, 0)))

    def head():
        p = Boxes()
        collar(p, ((10, 3, 6, 13, 7, 44), (10, 0, 6, 11, 7, 56), (10, -3, 6, 8, 6, 66)), FIRE, True)
        p.box(None, (-6, -9, -4), (12, 11, 9), face(LION_FACE, 12, 9, {2: "KKKK", 3: "EKK", 4: "KKK"}, burning("#ff9a1a", "#fff6c0"), rock(7, 9, 0.6, 0)))
        for s in (1, -1):
            brow = p.node((s * 3.4, -10.4, 3), rx=12, rz=s * 12, ry=-s * 10)
            p.box(brow, (-3, 0, 0), (6, 5, 2), fur(BASALT, 8, 2, 1.6))
            horn = p.node((s * 4, -4, 4.6), rx=-20, ry=s * 34)
            for w, long in ((3, 5), (2, 5), (1, 4)):
                p.box(horn, (-w / 2, -w / 2, 0), (w, w, long), lambda q, n, w=w: (HORN[min(3, 3 - w + int(q[2]) % 2 + 1)], False))
                horn = p.node((0, 0, long - 0.6), rx=-14, ry=-s * 24, parent=horn)
        p.box(None, (-4, -14, -5), (8, 6, 5), muzzle(8, fur(BASALT, 9, 5, 1.2), "#ff6a10", 3.6))
        teeth(p, p.node((0, 0, -5)), 3.6, -13.7, 0, 3)
        return p

    def tuft():
        p = Boxes()
        for k in range(4):
            of = torn(FIRE, 3 + k, True, 0.15)
            p.box(p.node(rx=14, ry=45 * k), (-4, 0, 0), (8, 12, 0), lambda q, n, of=of: of(q[1] / 12, q[0]))
        return p
    foot = paw(6, 8, fur(BASALT, 26, 3, 1), (FIRE[1], FIRE[2], FIRE[3]), FIRE[2])
    legs = Legs(15, ((6, 7), (5, 5)), ((6, 8), (5, 4)), 8, lambda s, t: rock(20 + s, t), lambda s, t: rock(24 + s, t, 0, 0.8), foot)
    return dict(chest=chest, rump=rump, head=head, jaw=lambda: jaw_of(7, 8, 3, fur(BASALT, 10, 3, 1), 3), tail=lambda: Boxes().box(None, (-1.5, 0, -1.5), (3, 6, 3), rock(30, 3)), tuft=tuft, **parts_of(legs))


# ============================================================================= THE SERPENT OF JADE
SNAKE_FACE = (".....", "..KKK", ".KKEE", ".KEHK", "..KK.", ".....")


def snake():
    def ring(parts, fin):
        def of():
            p = Boxes()
            back, low = plates(JADE, 1 + fin, 3, 3, 0.2), lambda q, n: (CREAM[3 if int(q[1]) % 3 else 1], False)
            for y, long, wide, tall in parts:
                p.box(None, (-wide / 2, y, 0), (wide, long, tall), under(back, low, 1, 0))
                if fin:
                    blade = torn(GOLD, y + 3, False, 2, 0.5)
                    p.box(p.node((0, y, tall), rx=24), (0, 0, -1), (0, long, 4), lambda q, n: blade(q[2] / 4, q[1]))
            return p
        return of

    def head():
        p = Boxes()
        back = plates(JADE, 9, 3, 3, 0.5)
        p.box(None, (-5, -9, 0), (10, 10, 6), face(SNAKE_FACE, 10, 6, {1: "KKK", 2: "EEK", 3: "KK"}, burning("#ffb81c", "#fff8c8"), back))
        p.box(None, (-3.5, -16, 0), (7, 8, 4), muzzle(7, back, JADE[0], 9))
        for s in (1, -1):
            p.box(p.node((s * 3, -10, 5), rx=10, rz=s * 16), (-1.5, 0, 0), (3, 8, 1), lambda q, n: (GOLD[1 + (q[1] > 4)], False))
            horn = p.node((s * 3.4, -1, 5), rx=30, rz=-s * 18)
            p.box(horn, (-1, 0, -1), (2, 6, 2), lambda q, n: (HORN[1 + int(q[1]) % 2], False))
            p.box(p.node((0, 5.6, 0), rx=18, parent=horn), (-0.5, 0, -0.5), (1, 5, 1), lambda q, n: (HORN[3], False))
            p.box(None, (2 if s > 0 else -3, -15.6, -4), (1, 1, 4), tooth)
            p.box(None, (3 * s, -14, -1), (0, 6, 1), comb)
            for k in range(3):                                                            # its hood
                of = torn((JADE[1], JADE[3], GOLD[1], GOLD[3]), k + 2, False)
                p.box(p.node((s * 4.6, 0, 4 - 2 * k), rz=-s * (58 - 12 * k), ry=s * 64), (-2.5, 0, 0), (5, 9, 0), lambda q, n, of=of: of(q[1] / 9, q[0]))
        return p

    def jaw():
        return jaw_of(6, 13, 1, lambda q, n: (CREAM[3 if int(q[1]) % 3 else 1], False), 2)

    def tongue():
        """It goes out of its jaws, and back in."""
        p = Boxes()
        p.box(None, (-1.5, -10, 0), (3, 10, 0), lambda q, n: ("#e0364a", False) if abs(q[0] - 1.5) < 0.6 and q[1] > 4 or abs(abs(q[0] - 1.5) - 1) < 0.6 and q[1] <= 4 else None)
        return p

    def tip():
        p = Boxes()
        back = plates(JADE, 5, 3, 3)
        for y, long, w in ((0, 5, 5), (4, 5, 3), (8, 4, 2)):
            p.box(None, (-w / 2, y, 0), (w, long, w), back)
        for k in range(3):
            of = torn((JADE[2], GOLD[1], GOLD[2], GOLD[3]), k + 1, False)
            p.box(p.node((0, 10, 1), rx=8, ry=60 * k), (-2.5, 0, 0), (5, 8, 0), lambda q, n, of=of: of(q[1] / 8, q[0]))
        return p
    return dict(head=head, jaw=jaw, tongue=tongue, neck=ring(((-1, 7, 7, 6),), 0), body=ring(((-1, 7, 8, 7),), 1), thin=ring(((-1, 7, 6, 5),), 1), tip=tip)


PARTS = {f"{beast.__name__}_{name}": of for beast in (tiger, wolf, qilin, lion, snake) for name, of in beast().items()}


# ============================================================================= A LOOK AT THEM
# As in BeastPainter: length of the legs, how far from its middle, where the forelegs and the hind ones are, its knees, its neck, its tail
FRAMES = {"tiger": (15, 4, -11, 12, 8, (-19, 5), (17, 5), (-3, -4)), "wolf": (16, 3, -10, 10, 8, (-17, 6), (13, 4), (-2, -3)),
          "qilin": (18, 3, -10, 11, 9, (-13, 5), (14, 4), None), "lion": (15, 5, -11, 13, 8, (-18, 5), (17, 5), (-3, -5))}


def whole(name, made, gait=1.0, roars=14):
    tall, wide, front, hind, knee, neck, back, jaw = FRAMES[name]
    out = [(made[f"{name}_{half}"], Node(None, (0, 0, tall + 4))) for half in ("chest", "rump")]
    head = Node(None, (0, neck[0], tall + 4 + neck[1]), rx=4)
    out.append((made[f"{name}_head"], head))
    if jaw:
        out.append((made[f"{name}_jaw"], Node(head, (0, *jaw), rx=roars)))
    shin, shank, heel = lengths(tall, knee)
    for s in (-1, 1):
        for y, bones, low, ahead, way in ((front, ("leg", "shin"), shin, -1 - 4 * s * gait, -1), (hind, ("hind", "shank"), shank, 2.5 + 4 * s * gait, 1)):
            down = tall - ANKLE - (heel if way > 0 else 0)
            a, b = folded(knee, low, ahead, down, way)
            upper = Node(None, (s * wide, y, tall), a)
            lower = Node(upper, (0, 0, -knee), b)
            out += [(made[f"{name}_{bones[0]}"], upper), (made[f"{name}_{bones[1]}"], lower)]
            foot = Node(lower, (0, 0, -low), -a - b)
            if way > 0:
                out.append((made[f"{name}_heel"], foot))
                foot = Node(foot, (0, 0, -heel))
            out.append((made[f"{name}_paw"], foot))
    link = Node(None, (0, back[0], tall + 4 + back[1]), rx=-52)
    for i in range({"tiger": 6, "wolf": 3, "qilin": 4, "lion": 4}[name]):
        out.append((made[f"{name}_tail"], link))
        link = Node(link, (0, 5.4, 0), rx=18)
    if name == "lion":
        out.append((made["lion_tuft"], link))
    return out


def coiled(made):
    out, node = [], Node(None, (0, -14, 0), rx=-62)
    for i in range(4):
        out.append((made["snake_body" if i == 0 else "snake_neck"], node))
        node = Node(node, (0, -4.6, 0), rx=14 + 4 * (i > 1))
    out.append((made["snake_neck"], node))
    node = Node(node, (0, -1.8, 0), rx=-4)
    out += [(made["snake_head"], node), (made["snake_jaw"], Node(node, (0, -1, 0), rx=24)), (made["snake_tongue"], Node(node, (0, -12, 0.5), rx=18))]
    x, y, heading = 0.0, -14.0, 0.0
    for i in range(11):
        heading += 26 * math.sin(1 - i * 0.75)
        x, y = x + 5 * math.sin(math.radians(heading)), y + 5 * math.cos(math.radians(heading))
        out.append((made["snake_tip" if i == 10 else "snake_thin" if i > 6 else "snake_body"], Node(None, (x, y, 0), rz=-heading)))
    return out


def look(path):
    made = {name: of() for name, of in PARTS.items()}
    sheet = Image.new("RGBA", (2100, 1500), (92, 104, 96, 255))
    for i, name in enumerate(("tiger", "wolf", "qilin", "lion", "snake")):
        parts = coiled(made) if name == "snake" else whole(name, made)
        x, y = i % 3 * 700, i // 3 * 750
        at, close, zoom = {"snake": ((0, -7, 8), (0, -24, 14), 6.8), "qilin": ((0, 0, 25), (0, -20, 36), 7.4)}.get(name, ((0, 1, 20), (0, -20, 23), 8.6))
        sheet.alpha_composite(seen(parts, (700, 430), 62, 10, zoom, at, 200), (x, y))
        sheet.alpha_composite(seen(parts, (700, 320), 24, 6, 11, close, 200), (x, y + 430))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, of in PARTS.items():
        print(name, write(of(), name))


if __name__ == "__main__":
    main()
