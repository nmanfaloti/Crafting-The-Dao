"""
The Azure Dragon of spring, made of large boxes: see boxes.py. DragonPainter puts its parts along the places of its body.

    python tools/models3d/azure_dragon.py [--look <picture>]        (plain Python: numpy and Pillow)
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, drawn, fur, locks, plates, rnd, seen, torn, write

SCALES = ("#051d26", "#08303a", "#0d454d", "#156062", "#2a8a80")
BELLY = ("#6f6547", "#988a62", "#bfb084", "#dccfa4", "#efe6c4")
MANE = ("#0c4a4c", "#168070", "#46d0a4", "#c8ffe2")
BARK = ("#1d1512", "#32251d", "#4a382b", "#6a523d")
LEAF = ("#1f5a2c", "#39883a", "#6fc052", "#b8ea7a")
BLOOM = ("#c2577f", "#ee8fb4", "#ffc4da", "#fff0f6")
DARK, MAW, GUM = "#03100f", "#2a0a14", "#8a2438"
EYE, HOT = "#ffb020", "#fff3b0"
TEETH = ("#b9b09a", "#e6dfca", "#fbf7ea")


def tooth(q, n):
    return TEETH[min(2, int(q[2]))], False


def comb(q, n):
    return (TEETH[1 + (q[2] > 1)], False) if int(q[1] + q[0]) % 3 != 2 and (q[2] < 1 or int(q[1] + q[0]) % 3 == 0) else None


def flower(p, node, size=4):
    """Two crossed pictures of a flower."""
    def of(q, n):
        r, a = math.hypot(q[0] - size / 2, q[1] - size / 2), math.atan2(q[1] - size / 2, q[0] - size / 2)
        return None if r > size / 2 * (0.78 + 0.3 * abs(math.cos(2.5 * a))) else ("#ffd24a", True) if r < 0.8 else (BLOOM[min(3, 1 + int(r))], False)
    for rx in (-25, 65):
        p.box(Node(node, (0, 0, 0), rx=rx, rz=20), (-size / 2, -size / 2, 0), (size, size, 0), of)


# ============================================================================= ITS BODY
def link(flowers):
    p = Boxes(1.5)
    side = plates(SCALES, 1, 4, 4)

    def of(q, n):
        if n[2] < 0 or n[0] and q[2] < 2:                                                 # broad plates under it
            return BELLY[3 if int(q[1]) % 4 == 3 else 0 if int(q[1]) % 4 == 0 else 2 - (q[2] >= 1 and n[2] == 0)], False
        return side(q, n)
    p.box(None, (-4.5, -4, -4.5), (9, 8, 9), of)
    p.box(None, (-3, -4, 4.5), (6, 8, 1), plates(SCALES, 2, 3, 4, 0.7))
    fin = torn(MANE, 2, True, 0.35, 0.5, 1.5)                                              # a fin of light on its back, that leans back
    p.box(p.node((0, 0, 5), rx=-28), (0, -4, 0), (0, 9, 5), lambda q, n: fin(q[2] / 5, q[1]))
    if flowers:
        for x, y, z, ry in ((3, -1, 5.6, 15), (-3.4, 2, 5.4, -20), (4.8, 2, 2, 80)):
            flower(p, p.node((x, y, z), ry=ry))
    return p


def azure_ring():
    return link(False)


def azure_bloom():
    return link(True)


def azure_tail():
    """The last of it: thinner and thinner, then a fan of light."""
    p = Boxes(1.5)
    for y, long, w in ((-4, 9, 8), (4, 9, 6), (12, 9, 4)):
        side = plates(SCALES, y, 4 if w > 4 else 2, 3)
        p.box(None, (-w / 2, y, -w / 2), (w, long, w), lambda q, n, side=side: (BELLY[3 if int(q[1]) % 3 == 2 else 1], False) if n[2] < 0 else side(q, n))
    locks(p, [((0, 18, 0), 17, 9, 0, a, 0) for a in (0, 45, 90, 135)] + [((0, 9, 0), 10, 11, 0, a, 0) for a in (20, 110)], lambda k: torn(MANE, 1 + k * 1.3, True, 0.3, 0.45))
    return p


def azure_leg():
    """Folded back as it flies, five claws open. Its foot looks ahead."""
    p = Boxes(1.25)
    hide = plates(SCALES, 5, 3, 3)
    thigh = p.node(rx=22)
    p.box(thigh, (-2.5, -3.5, -9), (5, 7, 12), hide)
    shin = p.node((0, 0, -8), rx=-62, parent=thigh)
    p.box(shin, (-2, -2, -9), (4, 4, 10), hide)
    foot = p.node((0, 0, -8.5), rx=18, parent=shin)
    p.box(foot, (-2.5, -4, -2), (5, 6, 3), lambda q, n: (BELLY[1 + int(q[1]) % 3], False) if n[2] < 0 else hide(q, n))
    for x, rz in ((-2, 14), (-0.5, 0), (1, -14)):
        toe = p.node((x + 0.5, -3.5, -0.5), rx=22, rz=rz, parent=foot)
        p.box(toe, (-0.5, -4, -0.5), (1, 4, 1), lambda q, n: (BELLY[1], False))
        p.box(p.node((0, -4, 0), rx=38, parent=toe), (-0.5, -3, -0.5), (1, 3, 1), lambda q, n: (TEETH[2 if q[1] < 2 else 1], False))
    locks(p, [((0, 1, 0), 9, 6, 24, 0, 0), ((0, 1, -2), 8, 4, -4, 90, 0)], lambda k: torn(MANE, 4 + k, True, 0.45), shin)
    return p


# ============================================================================= ITS HEAD
# From the middle outwards: K is the shade its eyes lie in, E and H their fire
FACE = (".......", ".......", "...KKKK", "..KKKEE", ".KKEHHE", ".KKKEEK", "..KKKK.", ".......", ".......", ".......", ".......")


def antler(p, parent, s, long, wide, depth, seed):
    """A branch of an old tree, that grows others."""
    p.box(parent, (-wide / 2, -wide / 2, 0), (wide, wide, long), fur(BARK, seed, long, 0.4))
    end = Node(parent, (0, 0, long - 0.5))
    if depth == 0:
        flower(p, Node(end, rx=70 * rnd(seed)), 4)
        leaf = torn(LEAF, seed, False)
        p.box(Node(end, (0, 0, -2), rx=30, rz=90 * rnd(seed, 1)), (-1.5, 0, 0), (3, 4, 0), lambda q, n: leaf(q[1] / 4, q[0]))
        return
    antler(p, Node(end, rx=-14 - 14 * rnd(seed, 2), ry=s * (12 + 16 * rnd(seed, 3))), s, max(3, long - 3), max(1, wide - 1), depth - 1, seed * 3 + 1)
    antler(p, Node(end, (0, 0, -1), rx=34 + 20 * rnd(seed, 4), ry=s * (8 - 34 * rnd(seed, 5))), s, max(3, long - 5), max(1, wide - 1), depth - 1, seed * 3 + 2)


def azure_head():
    p = Boxes(1.25)
    hide = plates(SCALES, 7, 3, 3, 0.2)
    tints = {"K": (DARK, False), "E": (EYE, True), "H": (HOT, True)}
    face = drawn(FACE, 14, 11, tints, hide)

    def skull(q, n):
        if n[1] < 0:
            return face(q, n)
        if n[0] and q[1] < 4:                                                             # its eyes go round to its sides
            row = int(11 - q[2])
            mark = {2: "KKK", 3: "EEKK", 4: "HHEK", 5: "EKK", 6: "K"}.get(row, "")
            if int(q[1]) < len(mark):
                return tints[mark[int(q[1])]]
        return hide(q, n)
    p.box(None, (-7, -9, -4), (14, 13, 11), skull)
    for s in (1, -1):                                                                     # brows that end in horns
        brow = p.node((s * 5, -9.5, 6), rx=10, rz=s * 10)
        p.box(brow, (-2.5, 0, 0), (5, 9, 2), plates(SCALES, 8, 3, 3, 1))
        p.box(p.node((s * 1, 8, 1), rx=14, rz=-s * 14, parent=brow), (-1, 0, -1), (2, 7, 2), lambda q, n: (BELLY[min(4, 1 + int(q[1] / 2))], False))

    def snout(q, n):
        if n[2] < 0:
            return GUM, False
        if q[2] < 1:
            return MAW, False
        if n[1] < 0 and q[2] > 3 and abs(abs(q[0] - 4) - 2.5) < 1:
            return DARK, False
        if n[0] and q[2] < 2:
            return BELLY[2], False
        return hide(q, n)
    p.box(None, (-4, -21, -3), (8, 13, 5), snout)
    p.box(None, (-1, -20, 2), (2, 12, 1), plates(SCALES, 9, 2, 3, 1.2))
    for s in (1, -1):
        p.box(None, (1 if s > 0 else -4, -21.6, 1), (3, 4, 2), lambda q, n: (DARK, False) if n[1] < 0 and q[2] < 1 and 0.9 < q[0] < 2.1 else hide(q, n))
        p.box(None, (2.2 if s > 0 else -4.2, -20.6, -5), (2, 2, 2), tooth)                        # its fangs
        p.box(None, (2.8 if s > 0 else -3.8, -20.2, -8), (1, 1, 3), tooth)
        p.box(None, (3.8 * s, -18, -5), (0, 10, 2), lambda q, n: comb((q[0], q[1], 2 - q[2]), n))
        antler(p, p.node((s * 4, 0, 6), rx=-38, ry=s * 24), s, 11, 3, 2, 11 + s)
        ear = torn(MANE, 3, False)
        p.box(p.node((s * 7, -1, 3), rx=20, rz=-s * 42), (0, 0, -2), (0, 8, 5), lambda q, n: ear(q[1] / 8, q[2]))
    p.box(None, (-3, -20.8, -4), (6, 0, 1), lambda q, n: (TEETH[1], False) if int(q[0]) % 2 else None)
    spots = []
    for ring, (y, r, long, tilt) in enumerate(((-1, 6, 13, 44), (3, 6.5, 15, 30))):           # its mane, all around the back of its head
        for k in range(8):
            a = 45 * k + 22.5 * ring - 90
            spots.append(((r * math.cos(math.radians(a)) * 1.1, y, 1.5 + 0.85 * r * math.sin(math.radians(a))), long, 8, tilt, a, 0))
    for k, (root, long, wide, tilt, a, _) in enumerate(spots):
        of = torn(MANE, 1 + k * 1.7, True, 0.5)
        around = p.node(root, ry=90 - a)                                                    # its up is away from the middle of the neck
        p.box(Node(around, rx=tilt), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, of=of, long=long: of(q[1] / long, q[0]))
    return p


def azure_jaw():
    """Turns at its back, under the skull."""
    p = Boxes(1.25)
    hide = plates(BELLY, 12, 4, 3)
    p.box(None, (-3.5, -16, -3), (7, 17, 3), lambda q, n: (GUM if 2 < q[0] < 5 and q[1] < 13 else MAW, False) if n[2] > 0 else (BELLY[1], False) if n[2] < 0 and int(q[1]) % 3 == 0 else hide(q, n))
    for s in (1, -1):
        p.box(None, (2 if s > 0 else -3, -15.8, 0), (1, 1, 4), tooth)
        p.box(None, (3.3 * s, -14, 0), (0, 11, 2), comb)
    beard = torn(MANE, 5, True, 0.5)
    for y, long, wide in ((-13, 9, 4), (-9, 11, 6), (-4, 10, 7)):
        p.box(p.node((0, y, -3), rx=-48), (-wide / 2, 0, 0), (wide, long, 0), lambda q, n, long=long: beard(q[1] / long, q[0]))
    return p


def azure_whisker():
    return Boxes(1.25).box(None, (-0.5, 0, -0.5), (1, 5, 1), lambda q, n: (MANE[2 if q[1] < 4 else 1], True))


# ============================================================================= WHAT IT CALLS
def azure_root():
    """Roots that burst out of the ground, twisted into a spike, with young leaves."""
    p = Boxes(1.5)
    link_ = p.node((0, 0, -4))
    for k, (w, long) in enumerate(((9, 9), (7, 8), (5, 8), (3, 7), (2, 5))):
        p.box(link_, (-w / 2, -w / 2, 0), (w, w, long), fur(BARK, 20 + k, long, 0.2, lambda q, n: (LEAF[1], False) if rnd(q[0], q[1], q[2], 5) > 0.93 else None))
        leaf = torn(LEAF, k, False)
        if k:
            p.box(Node(link_, (0, 0, 2), rx=35, rz=130 * k), (-2, w / 2, 0), (4, 5, 0), lambda q, n, leaf=leaf: leaf(q[1] / 5, q[0]))
        link_ = Node(link_, (0, 0, long - 1), rx=9 * (-1) ** k, ry=7, rz=38)
    for k in range(4):                                                                    # those that hold it
        side = p.node((0, 0, -2), rx=-52, rz=90 * k + 30)
        p.box(side, (-1.5, -1.5, 0), (3, 3, 9), fur(BARK, 30 + k, 9))
    return p


def azure_bud():
    """A lotus of life, half open round its light. Its foot is on the ground."""
    p = Boxes()

    def petal(q, n):
        t, a = q[2] / 11, abs(q[0] - 4)
        wide = 4 * math.sin(math.pi * min(1, 0.22 + 0.78 * t)) ** 0.7
        return None if a > wide else (BLOOM[max(0, min(3, int(3.6 - 3 * t + 0.8 * (a < 1))))], t > 0.8)
    for ring, (count, lean, r, up) in enumerate(((8, 58, 4, 0), (6, 34, 3, 1), (5, 14, 2, 2))):
        for k in range(count):
            p.box(Node(p.node((0, 0, up), rz=360 / count * k + 20 * ring), (0, -r, 0), rx=lean), (-4, 0, 0), (8, 0, 11), petal)
    p.box(None, (-2, -2, 1), (4, 4, 6), lambda q, n: ("#fff6c0" if q[2] > 4 else "#ffd24a", True))
    for k in range(4):
        pad = torn(LEAF, k, False)
        p.box(p.node((0, 0, 0.3 + 0.1 * k), rz=90 * k + 10), (-4, 2, 0), (8, 10, 0), lambda q, n, pad=pad: pad(q[1] / 10, q[0]))
    return p


PARTS = {f.__name__: f for f in (azure_head, azure_jaw, azure_ring, azure_bloom, azure_tail, azure_leg, azure_whisker, azure_root, azure_bud)}


def look(path):
    part = {name: f() for name, f in PARTS.items()}
    face = [(part["azure_head"], Node()), (part["azure_jaw"], Node(None, (0, -3, -3), 24))]
    for s in (1, -1):
        at = Node(None, (3.6 * s, -23, 1.5), rx=-14, rz=-s * 105)
        for i in range(8):
            face.append((part["azure_whisker"], at))
            at = Node(at, (0, 5.6, 0), rx=4, rz=s * 13)
    body, link_ = [], Node(None, (0, 10, 0))
    for i in range(16):
        body.append((part["azure_tail" if i == 15 else "azure_bloom" if i % 4 == 2 else "azure_ring"], link_))
        if i in (3, 11):
            body += [(part["azure_leg"], Node(link_, (s * 6.5, 0, -3), rx=38, ry=-s * 24)) for s in (1, -1)]
        link_ = Node(link_, (0, 11, 0), rx=9 * math.sin(i * 0.7), rz=12 * math.sin(i * 0.55))
    whole = [(p, Node(None, n.t, size=1)) for p, n in []] + body
    for p, n in face:
        m = Node()
        m.r, m.t = n.r * 1.3, n.t * 1.3
        whole.append((p, m))
    sheet = Image.new("RGBA", (2000, 1400), (92, 104, 96, 255))
    sheet.alpha_composite(seen(whole, (2000, 640), 68, 12, 7.2, (0, 72, 4), 300), (0, 0))
    sheet.alpha_composite(seen(face, (760, 740), 28, 10, 11, (0, 0, 4)), (0, 660))
    sheet.alpha_composite(seen(face, (560, 740), 4, 4, 11, (0, -6, 4)), (740, 660))
    sheet.alpha_composite(seen([(part["azure_root"], Node())], (300, 500), 20, 12, 10, (0, 0, 20)), (1300, 800))
    sheet.alpha_composite(seen([(part["azure_bud"], Node())], (360, 400), 20, 30, 12, (0, 0, 6)), (1620, 850))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, part in PARTS.items():
        print(name, write(part(), name))


if __name__ == "__main__":
    main()
