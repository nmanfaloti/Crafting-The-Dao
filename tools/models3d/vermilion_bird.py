"""
The Vermilion Bird of summer, made of large boxes and of flat feathers: see boxes.py. BirdPainter puts it together and beats its wings.

    python tools/models3d/vermilion_bird.py [--look <picture>]        (plain Python: numpy and Pillow)

A wing is the one on the side of +x; the other is its mirror.
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, drawn, fur, locks, plates, rnd, seen, torn, write

COAT = ("#2e0710", "#560c18", "#8a141c", "#bf2a1e", "#e85a28")
BREAST = ("#5a1410", "#94301a", "#cf5a1e", "#f2902c", "#ffc658")
QUILLS = ("#20060f", "#430a1a", "#751020", "#a81c20", "#d8401e", "#ff7a24")
FIRE = ("#8a1a14", "#e04a18", "#ff9a2a", "#ffe89a")
HORN = ("#2a120c", "#6a3a12", "#bf7f1e", "#ffc648")
JADE, HOT, DARK, MAW = "#7dffcf", "#f4fff0", "#16040a", "#6a1020"


# ============================================================================= FLAT FEATHERS
class Feathers:
    """A picture of feathers laid one over the other, seen from above."""

    def __init__(self):
        self.pixels = {}

    def lay(self, root, degrees, long, wide, tones, low, high, burns=0.82, tip=0.6):
        """One of them, towards degrees (90 is +y): a light quill, dark edges, a pointed end that burns."""
        a = math.radians(degrees)
        ux, uy = math.cos(a), math.sin(a)
        reach = int(long + wide + 2)
        for i in range(int(root[0]) - reach, int(root[0]) + reach + 1):
            for j in range(int(root[1]) - reach, int(root[1]) + reach + 1):
                dx, dy = i + 0.5 - root[0], j + 0.5 - root[1]
                t, side = (dx * ux + dy * uy) / long, dy * ux - dx * uy
                if not 0 <= t <= 1:
                    continue
                half = wide * min(1, 0.55 + t) * (1 if t < tip else 1 - ((t - tip) / (1 - tip)) ** 1.6)
                if abs(side) > half:
                    continue
                if t > burns:
                    self.pixels[i, j] = (FIRE[min(3, 1 + int(3 * (t - burns) / (1 - burns)))], True)
                    continue
                k = low + (high - low) * t - (1.3 if half - abs(side) < 1 else 0) + (0.9 if abs(side) < 0.6 else 0) - 0.4 * (int(t * long - abs(side)) % 4 == 0)
                self.pixels[i, j] = (tones[max(0, min(len(tones) - 1, int(round(k))))], False)

    def on(self, p, node=None, high=0.0):
        xs, ys = [q[0] for q in self.pixels], [q[1] for q in self.pixels]
        x, y = min(xs), min(ys)
        p.box(node, (x, y, high), (max(xs) - x + 1, max(ys) - y + 1, 0), lambda q, n: self.pixels.get((x + int(q[0]), y + int(q[1]))))


def limb(p, a, b, thick, seed):
    """The bone of a wing, from a to b, under small feathers."""
    long = math.dist(a, b)
    node = p.node(a, rz=math.degrees(math.atan2(b[1] - a[1], b[0] - a[0])))
    p.box(node, (-1, -thick / 2, -thick / 2), (int(long) + 2, thick, thick), plates(COAT, seed, 3, 3, 0.6))


def vermilion_wing():
    """From its shoulder to its wrist, 40 long: rows of feathers under the bone."""
    p = Boxes()
    low, middle, high = Feathers(), Feathers(), Feathers()
    for i in range(9):
        low.lay((1 + 4.8 * i, 2), 89 - 1.3 * i, 33 + 4 * math.sin(i * 0.5), 3, QUILLS, 0.8, 4.6)
    for i in range(10):
        middle.lay((0.5 + 4.3 * i, 1), 88 - 1.2 * i, 20, 2.9, COAT, 0.6, 3.6, 2)
    for i in range(12):
        high.lay((0.5 + 3.6 * i, 0), 88 - 1.2 * i, 11, 2.4, BREAST, 1, 3.6, 2)
    low.on(p, high=-0.6)
    middle.on(p, high=0.4)
    middle.on(p, high=-1.2)
    high.on(p, high=1.3)
    limb(p, (0, 0, 0), (20, -3, 0.5), 6, 1)
    limb(p, (20, -3, 0.5), (40, 0, 0), 5, 2)
    return p


def vermilion_pinion():
    """From its wrist to the tip: long feathers that open like a hand."""
    p = Boxes()
    low, middle, high = Feathers(), Feathers(), Feathers()
    for i in range(9):
        t = i / 8
        low.lay((2 + 11 * t, 1.5 - 1.5 * t), 80 - 72 * t, 37 + 18 * math.sin(math.pi * (0.22 + 0.62 * t)), 3, QUILLS, 0.6, 4.8, 0.78)
    for i in range(8):
        t = i / 7
        middle.lay((1 + 11 * t, 0.5 - t), 80 - 66 * t, 21, 2.8, COAT, 0.6, 3.6, 2)
    for i in range(7):
        t = i / 6
        high.lay((0.5 + 11 * t, -t), 82 - 64 * t, 11.5, 2.4, BREAST, 1, 3.6, 2)
    low.on(p, high=-0.6)
    middle.on(p, high=0.4)
    middle.on(p, high=-1.2)
    high.on(p, high=1.3)
    limb(p, (0, 0, 0), (14, -0.5, 0), 4, 3)
    for k, z in enumerate((0.5, -1.5)):                                                    # a claw at its wrist
        p.box(p.node((3 + 4 * k, -2, z), rx=30, rz=-14), (-0.5, -5, -0.5), (1, 5, 1), lambda q, n: (HORN[3 if q[1] < 2 else 1], False))
    return p


def vermilion_fan():
    """The feathers at the root of its tail."""
    p = Boxes()
    low, high = Feathers(), Feathers()
    for i in sorted(range(9), key=lambda i: -abs(i - 4)):
        low.lay((0.8 * (i - 4), 0), 90 + (i - 4) * 12, 34 - 2.5 * abs(i - 4), 3.2, QUILLS, 0.8, 4.8)
    for i in sorted(range(7), key=lambda i: -abs(i - 3)):
        high.lay((0.7 * (i - 3), -1), 90 + (i - 3) * 13, 17, 2.8, COAT, 0.8, 4, 2)
    low.on(p, high=-0.5)
    high.on(p, high=0.6)
    high.on(p, high=-1.4)
    return p


def vermilion_plume():
    """A link of the long threads of its tail, 12 long."""
    p = Boxes()
    p.box(None, (-1, 0, -1), (2, 12, 2), lambda q, n: (FIRE[2 if int(q[1]) % 6 < 4 else 3], True))
    p.box(None, (-5, 0, 0), (10, 12, 0), lambda q, n: (QUILLS[min(5, 1 + int(q[1]) % 6)], int(q[1]) % 6 > 4) if abs(q[0] - 5) < 1.4 + 0.65 * (int(q[1]) % 6) else None)
    return p


def vermilion_eye():
    """The end of such a thread: a leaf of flame with an eye of jade."""
    p = Boxes()

    def leaf(q, n):
        t, a = q[1] / 40, abs(q[0] - 9)
        wide = 8.6 * math.sin(math.pi * min(1, t ** 0.62)) ** 0.9 * (0.68 + 0.32 * ((q[1] + 1.1 * a) % 8) / 8) + 0.6
        if a > wide:
            return None
        inner = math.hypot((q[0] - 9) / 4, (q[1] - 13) / 5.4)
        if inner < 1.3:
            return (DARK, False) if inner < 0.35 else (HOT, True) if inner < 0.6 else (JADE, True) if inner < 1 else (FIRE[3], True)
        return (FIRE[min(3, 1 + int(2.4 * t + 0.5))], True) if wide - a < 1.4 or t > 0.84 or a < 1 else (QUILLS[min(5, 2 + int(3 * t) + ((int(q[1]) + int(a)) % 3 == 0))], False)
    p.box(None, (-9, 0, 0), (18, 40, 0), leaf)
    return p


# ============================================================================= ITS BODY
def vermilion_body():
    p = Boxes()

    def of(seed):
        back, under = plates(COAT, seed, 4, 4, 0.3), plates(BREAST, seed, 4, 4)
        return lambda q, n: under(q, n) if n[2] < 0 or n[2] == 0 and q[2] < 5 - (int(q[0] + q[1]) % 4 > 1) else back(q, n)
    p.box(None, (-8, -14, -8), (16, 24, 16), of(1))
    p.box(p.node((0, -13, 0), rx=-16), (-7, -8, -7), (14, 9, 14), of(2))
    p.box(p.node((0, 9, 1), rx=-8), (-6, 0, -6), (12, 13, 11), of(3))
    collar = lambda k: torn(FIRE, 2 + k, True, 0.4)
    locks(p, [((0, -18, 7), 13, 12, 14, 0, 0), ((6, -17, 3), 12, 10, 10, 62, 0), ((-6, -17, 3), 12, 10, 10, -62, 0)], collar)
    return p


def vermilion_neck():
    """A link of its neck, 8 long, from the end near its body."""
    p = Boxes()
    back, under = plates(COAT, 5, 3, 3, 0.4), plates(BREAST, 6, 3, 3)
    p.box(None, (-4.5, -8, -4.5), (9, 10, 9), lambda q, n: under(q, n) if n[2] < 0 else back(q, n))
    lock = torn(FIRE, 3, True, 0.4)
    for a in (0, 48, -48):
        p.box(Node(p.node(ry=a), (0, -7, 4.6), rx=16), (-3.5, 0, 0), (7, 9, 0), lambda q, n: lock(q[1] / 9, q[0]))
    return p


# From the middle outwards: K is the shade its eyes lie in, E and H their fire
FACE = (".......", "....KKK", "..KKKEE", "..KEEHE", "..KHHKK", "..KKK..", ".......", ".......", ".......", ".......")


def vermilion_head():
    """Of an eagle: a heavy hooked beak, eyes that burn under its brow, a crest of flames."""
    p = Boxes()
    back = plates(COAT, 8, 3, 3, 0.2)
    tints = {"K": (DARK, False), "E": (JADE, True), "H": (HOT, True)}
    face = drawn(FACE, 12, 10, tints, back)

    def skull(q, n):
        if n[1] < 0:
            return face(q, n)
        if n[0] and q[1] < 6:
            mark = {1: "KKKKK", 2: "EEEEKK", 3: "EHEKK", 4: "KKKK"}.get(int(10 - q[2]), "")
            if int(q[1]) < len(mark) and mark[int(q[1])] != ".":
                return tints[mark[int(q[1])]]
        return back(q, n)
    p.box(None, (-6, -8, -4), (12, 13, 10), skull)
    for s in (1, -1):                                                                     # brows
        p.box(p.node((s * 4, -9, 4.4), rx=16, rz=s * 14), (-2.5, 0, 0), (5, 9, 2), plates(COAT, 9, 3, 3, 1.4))

    def beak(q, n):
        if n[2] < 0:
            return MAW, False
        if n[0] and q[2] < 1:
            return HORN[3], False
        if n[0] and 5 < q[1] < 7 and 2 < q[2] < 4:
            return DARK, False
        return HORN[max(0, min(3, int(0.9 + 0.45 * q[2] + 0.8 * (rnd(q[0], q[1] // 3, q[2] // 2) - 0.3))))], False
    p.box(None, (-3, -14, -2), (6, 7, 5), beak)
    p.box(p.node((0, -13.4, 2.8), rx=30), (-2, -4, -4), (4, 5, 4), beak)                   # its hook
    p.box(p.node((0, -16, -0.4), rx=20), (-1, -1, -6), (2, 2, 6), lambda q, n: (HORN[3 if q[2] > 2 else 1], False))
    low = p.node((0, -5, -3), rx=14)
    p.box(low, (-2.5, -7, -2), (5, 8, 2), lambda q, n: (MAW, False) if n[2] > 0 else (HORN[1 + (q[1] < 3)], False))
    for s in (1, -1):
        p.box(None, (2.8 * s, -13, -4), (0, 7, 2), lambda q, n: ("#fbf7ea", False) if int(q[1]) % 2 == 0 and (q[2] > 1 or int(q[1]) % 4 == 0) else None)
        p.box(low, (2.3 * s, -6, 0), (0, 5, 1), lambda q, n: ("#e6dfca", False) if int(q[1]) % 2 else None)
    crest = [((0, -3 + 3 * k, 5.6), 25 - 3 * abs(k - 1), 5, 58 - 14 * k, 0, 0) for k in range(4)]
    crest += [((s * 4, -1 + 3 * k, 5), 20 - 3 * k, 5, 46 - 12 * k, s * 24, -s * 16) for k in range(3) for s in (1, -1)]
    crest += [((s * 5.6, 1 + k, 3 - 3 * k), 14 - 2 * k, 5, 20 - 24 * k, s * 70, -s * 14) for k in range(2) for s in (1, -1)]

    def flame(k):
        def of(t, a):
            wide = 2.6 * math.sin(math.pi * min(1, 0.25 + 0.75 * t)) ** 0.8
            return None if abs(a - 2.5) > wide else (FIRE[min(3, int(4 * t + 0.6 * rnd(k, a, t * 9)))], t > 0.35)
        return of
    locks(p, crest, flame)
    return p


def vermilion_leg():
    """Folded back under it, its talons open."""
    p = Boxes()
    thigh = p.node(rx=16)
    p.box(thigh, (-3.5, -4, -10), (7, 8, 13), plates(COAT, 12, 3, 3))
    tail = torn(BREAST, 4, False)
    p.box(p.node((0, 3, -6), rx=-50, parent=thigh), (-3, 0, 0), (6, 6, 0), lambda q, n: tail(q[1] / 6, q[0]))
    shin = p.node((0, 1, -9), rx=-30, parent=thigh)
    p.box(shin, (-1.5, -1.5, -10), (3, 3, 11), lambda q, n: (HORN[2 - (int(q[2]) % 3 == 0)], False))
    foot = p.node((0, 0, -10), rx=14, parent=shin)
    for x, rz, back in ((-1.5, 20, 0), (0, 0, 0), (1.5, -20, 0), (0, 180, 1)):
        toe = p.node((x, 0, 0), rx=16, rz=rz, parent=foot)
        p.box(toe, (-1, -6 + back * 2, -1), (2, 7 - back * 2, 2), lambda q, n: (HORN[2 - (int(q[1]) % 3 == 0)], False))
        p.box(p.node((0, -5.5 + back * 2, 0), rx=48, parent=toe), (-0.5, -5, -0.5), (1, 5, 1), lambda q, n: ("#1c0c0a" if q[1] > 2 else "#5a3a30", False))
    return p


# ============================================================================= WHAT IT THROWS, AND WHAT IT IS BORN FROM
def vermilion_quill():
    """A feather it throws, point down along -y."""
    p = Boxes()
    f = Feathers()
    f.lay((0, 15), -90, 28, 3.4, QUILLS, 1.5, 5, 0.6, 0.35)
    for ry in (0, 90):
        f.on(p, p.node(ry=ry))
    p.box(None, (-0.5, -13, -0.5), (1, 28, 1), lambda q, n: (FIRE[3 if q[1] < 14 else 2], True))
    return p


def vermilion_egg():
    """An egg of black stone; what is inside shows through its cracks. Its foot is on the ground."""
    p = Boxes(2)
    stone = ("#120708", "#22100f", "#38191a", "#54241f")
    for k, (wide, low, high) in enumerate(((10, 0, 3), (14, 1, 6), (17, 3, 11), (14, 9, 14), (10, 13, 17))):

        def shell(q, n, k=k, wide=wide, low=low):
            x, y, z = q[0] - wide / 2, q[1] - wide / 2, q[2] + low
            u, v = (x, y) if n[2] else (y if n[0] else x, z)
            side = 2 * n[0] + 3 * n[1]
            for at_ in (-3, 4):                                                             # two cracks on each side, that go up and break
                off = abs(u - at_ - 1.6 * math.sin(v * 1.3 + side) - 0.8 * math.sin(v * 2.9 + side))
                if off < 0.6 or abs(v % 7 - 3 - 0.8 * math.sin(u * 1.7 + side)) < 0.5 and rnd(side + 9, at_ + 9, v // 7, u // 4 + 9) > 0.6:
                    return FIRE[3 if off < 0.3 else 2], True
            return stone[max(0, min(3, int(0.4 + 0.12 * z + 1.4 * rnd(k, x * 2 + 40, y * 2 + 40, z)) + (n[2] > 0)))], False
        p.box(None, (-wide / 2, -wide / 2, low), (wide, wide, high - low), shell)
    return p


PARTS = {f.__name__: f for f in (vermilion_body, vermilion_neck, vermilion_head, vermilion_wing, vermilion_pinion, vermilion_fan, vermilion_plume, vermilion_eye, vermilion_leg,
                                 vermilion_quill, vermilion_egg)}


def scaled(node, size):
    out = Node()
    out.r, out.t = node.r * size, node.t
    return out


def look(path):
    """As BirdPainter puts it together when it glides."""
    part = {name: f() for name, f in PARTS.items()}
    whole = [(part["vermilion_body"], Node()), (part["vermilion_fan"], Node(None, (0, 17, 3)))]
    neck, turned = Node(None, (0, -16, 6.5)), 0
    for i in range(5):
        bend = -52 if i == 0 else -10 + 9 * i
        turned += bend
        neck = Node(neck, rx=bend)
        whole.append((part["vermilion_neck"], scaled(neck, 1.25 - 0.13 * i)))
        neck = Node(neck, (0, -7, 0))
    whole.append((part["vermilion_head"], scaled(Node(Node(neck, rx=-turned), (0, -2, 0.5)), 1.3)))
    for s in (1, -1):
        wing = Node(None, (6, -4, 5), ry=-14)
        tip = Node(wing, (40, 0, 0), ry=10)
        for name, node in (("vermilion_wing", wing), ("vermilion_pinion", tip)):
            whole.append((part[name], node if s > 0 else flipped(node)))
        whole.append((part["vermilion_leg"], scaled(Node(None, (4 * s, 5, -6), rx=62), 1.5)))
    for side in range(-2, 3):
        at = Node(None, (side * 2.4, 18, 3), rz=-side * 9)
        for i in range(7 - abs(side)):
            whole.append((part["vermilion_plume"], at))
            at = Node(at, (0, 12, 0), rx=4 * math.sin(i + side), rz=3 * math.sin(i * 0.6 + side))
        whole.append((part["vermilion_eye"], at))
    face = [(part["vermilion_head"], Node()), (part["vermilion_neck"], Node(None, (0, 8, -3), rx=-30))]
    sheet = Image.new("RGBA", (2000, 1500), (92, 104, 96, 255))
    sheet.alpha_composite(seen(whole, (2000, 860), 32, 24, 7.4, (0, 14, 6), 330, 0.4), (0, 0))
    sheet.alpha_composite(seen(face, (560, 620), 40, 8, 12, (0, 0, 6), soft=0.4), (0, 870))
    sheet.alpha_composite(seen(face, (460, 620), 8, 4, 12, (0, 0, 6), soft=0.4), (560, 870))
    sheet.alpha_composite(seen([(part["vermilion_leg"], Node())], (300, 500), 50, 10, 13, (0, 0, -10)), (1040, 950))
    sheet.alpha_composite(seen([(part["vermilion_egg"], Node())], (380, 500), 20, 14, 10, (0, 0, 16)), (1320, 950))
    sheet.alpha_composite(seen([(part["vermilion_quill"], Node(None, rx=80))], (240, 500), 20, 14, 12, (0, 0, 0)), (1720, 950))
    sheet.save(path)


def flipped(node):
    """The same on the side of -x."""
    out = Node()
    out.r, out.t = node.r.copy(), node.t.copy()
    out.r[0] *= -1
    out.t[0] *= -1
    return out


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name))


if __name__ == "__main__":
    main()
