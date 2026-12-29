"""
The White Tiger of autumn, made of large boxes: see boxes.py. TigerPainter puts it together and moves it.

    python tools/models3d/white_tiger.py [--look <picture>]        (plain Python: numpy and Pillow)

It has two coats: white_*, that of a tiger, and ghost_*, dark with stripes of light, that it wears while nothing can wound it.
"""
import math
import sys

import numpy as np
from PIL import Image

from boxes import Boxes, Node, drawn, fur, rnd, seen, torn, write

COATS = {
    "ghost": dict(fur=("#0b0f1a", "#121828", "#1a2338", "#24304b", "#33425f"), belly=("#0a0d16", "#10151f", "#171e2e", "#1f283b", "#2a354c"), paw=("#0b0f1a", "#121828", "#1a2338", "#24304b", "#33425f"),
                  stripe=("#7fb4e0", "#c4e4f8", "#f4fcff"), dark="#04060b", mane=("#24304b", "#3f6596", "#8fc0e6", "#dff3ff"), shines=True),
    "white": dict(fur=("#b4bcc8", "#ccd2da", "#dee2e7", "#edeff2", "#ffffff"), belly=("#c2c8d2", "#d6dae0", "#e6e8ec", "#f3f4f6", "#ffffff"), paw=("#b9bfca", "#d0d5dc", "#e3e6ea", "#f1f2f4", "#ffffff"),
                  stripe=("#232838", "#171b28", "#10131d"), dark="#0c0e16", mane=("#a9b2c0", "#cfd5dd", "#eceff2", "#ffffff"), shines=False),
}
EYE, HOT, MAW, GUM, NOSE = "#ff3b0a", "#ffd04a", "#3a0a12", "#8a2030", "#5a1a24"
TEETH = ("#b9b09a", "#e6dfca", "#fbf7ea")


# ============================================================================= ITS COAT
def bands(coat, spots, seed):
    """Stripes across its body: (where along it, how wide, from how low, up to), torn on their sides, in a point below."""
    def of(q, n):
        for i, (y, w, low, high) in enumerate(spots):
            if low <= q[2] <= high + 0.01:
                t = min(1, (q[2] - low + 1) / max(1, 0.6 * (high - low)))
                off = round(1.4 * math.sin(q[2] * 0.55 + i * 1.7 + seed)) * 0.5 + (0.18 * (high - q[2]) if i % 2 else 0)
                d = w * t / 2 - abs(q[1] - y - off)
                if d > -0.05:
                    return coat["stripe"][2 if d > 0.45 or w < 1.5 or not coat["shines"] else 1], coat["shines"]
        return None
    return of


def rings(coat, heights):
    """Stripes of its legs, from behind forwards, one in two shorter."""
    def of(q, n):
        for i, z in enumerate(heights):
            if abs(q[2] - z - (q[1] // 3 if n[0] else 1)) < 1.05 and (n[0] and q[1] > 1.5 + 2.5 * (i % 2) or n[1] > 0):
                return coat["stripe"][2], coat["shines"]
        return None
    return of


def tooth(q, n):
    return TEETH[min(2, int(q[2]))], False


def comb(q, n):
    """A row of small teeth."""
    return (TEETH[1], False) if int(q[1] + q[0]) % 2 == 0 else None


def chest(c):
    p = Boxes()
    p.box(None, (-8, -20, -9), (16, 21, 17), fur(c["fur"], 1, 17, marks=bands(c, ((3, 2, 6, 17), (7.5, 2.4, 3, 17), (12, 1.4, 9, 17), (15.5, 2.4, 2, 17), (19.5, 1.5, 7, 17)), 1)))
    p.box(None, (-6, -17, 8), (12, 13, 3), fur(c["fur"], 2, 3, 0.5, bands(c, ((3.5, 2, 0, 3), (8, 2, 0, 3), (11.5, 1.2, 0, 3)), 3)))
    p.box(None, (-6, -21, -11), (12, 14, 3), fur(c["belly"], 3, 5))
    return p


def rump(c):
    p = Boxes()
    p.box(None, (-6.5, 0, -6), (13, 14, 13), fur(c["fur"], 4, 13, marks=bands(c, ((2.5, 2.2, 2, 13), (7, 1.4, 6, 13), (11, 2.2, 1, 13)), 5)))
    p.box(None, (-7, 12, -7), (14, 13, 15), fur(c["fur"], 5, 15, marks=bands(c, ((2.5, 1.4, 8, 15), (6.5, 2.2, 5, 15), (11, 1.6, 7, 15)), 2)))
    return p


def neck(c):
    """With its mane: long on its back, short on its sides."""
    p = Boxes()
    p.box(None, (-6, -13, -6), (12, 14, 12), fur(c["fur"], 6, 12, marks=bands(c, ((4, 1.6, 4, 12), (8.5, 2, 2, 12)), 4)))
    seed = 0
    for y, long, tilt in ((-10, 10, 38), (-5, 12, 34), (0, 12, 30)):
        for side in (0, 1, -1):
            seed += 1
            much = long if side == 0 else long - 5
            of = torn(c["mane"], seed * 1.7, c["shines"])
            if side == 0:
                p.box(p.node((0, y, 6), rx=tilt), (-6, 0, 0), (12, much, 0), lambda q, n, of=of, much=much: of(q[1] / much, q[0]))
            else:
                p.box(p.node((side * 6, y, 0), rz=-side * tilt), (0, 0, -4), (0, much, 9), lambda q, n, of=of, much=much: of(q[1] / much, q[2]))
    return p


# ============================================================================= ITS HEAD
# From the middle outwards: L is a stripe, K the shade its eyes lie in, E and H their fire
FACE = ("LLL....", "....LL.", "LLKKKKK", "..KKKEE", "L.KEHHK", ".KKEEK.", "..KKK..", "......L", ".....L.", ".......")
CROWN = ("LL...K.", ".......", "L.LLL..", "L......", "LLLLL..", ".......", "L.LLLL.", "L......", ".......")


def head(c):
    p = Boxes()
    dark, stripe = (c["dark"], False), (c["stripe"][2], c["shines"])
    tints = {"L": stripe, "K": dark, "E": (EYE, True), "H": (HOT, True)}
    base = fur(c["fur"], 7, 11, 0.3)
    face, crown = drawn(FACE, 14, 11, tints, base), drawn(CROWN, 14, 11, tints, base)

    def skull(q, n):
        if n[1] < 0:
            return face(q, n)
        if n[2] > 0:
            return crown(q, n)
        if n[0] and q[1] > 2 and any(abs(q[2] - z + 0.35 * (q[1] - 2)) < 0.7 for z in (8, 5, 2)):
            return stripe
        return base(q, n)
    p.box(None, (-7, -11, -5), (14, 11, 11), skull)
    for x in (-6.5, 1.5):                                                                 # its heavy brow
        p.box(None, (x, -12, 4), (5, 2, 2), fur(c["fur"], 8, 2, 0.6))

    hair = fur(c["belly"], 9, 6, 0.8)

    def muzzle(q, n):
        a = abs(q[0] - 4)
        if n[2] < 0:
            return GUM, False
        if n[1] < 0 and (q[2] > 3 and a < 2 or q[2] > 2 and a < 1):
            return NOSE, False
        if q[2] < 1:
            return MAW, False
        if n[1] < 0 and a < 1 or n[0] and 1 < q[2] < 3.2 and int(q[1]) + int(q[2]) & 1 and q[1] < 5:
            return dark
        return hair(q, n)
    p.box(None, (-4, -17, -5), (8, 7, 5), muzzle)
    for s in (1, -1):
        p.box(None, (2 if s > 0 else -4, -16.6, -7), (2, 2, 2), tooth)                       # its fangs
        p.box(None, (2.6 if s > 0 else -3.6, -16.3, -10), (1, 1, 3), tooth)
        p.box(None, (3.6 * s, -14, -6), (0, 4, 1), comb)
        hair_ = fur(c["fur"], 11, 5, 0.2)
        p.box(p.node((s * 5, -3, 5.5), rx=-14, ry=s * 16), (-2.5, 0, 0), (5, 2, 5),                # round ears, laid back
              lambda q, n: None if (q[0] < 1 or q[0] > 4) and q[2] > 4 else dark if n[1] < 0 and 1 < q[0] < 4 and q[2] < 4 else stripe if n[1] > 0 and 1 < q[2] < 3 else hair_(q, n))
        for k, (y, long, wide) in enumerate(((-4, 6, 42), (-1, 7, 26))):                       # the hair of its cheeks
            of = torn(c["mane"], 9 + k * 2.1, c["shines"])
            p.box(p.node((s * 7, y, -1), rz=-s * wide), (0, 0, -6), (0, long, 10), lambda q, n, of=of, long=long: of(q[1] / long, q[2]))
    p.box(None, (-1.5, -16.7, -6), (3, 0, 1), lambda q, n: (TEETH[2], False))
    return p


def jaw(c):
    """It turns at its back."""
    p = Boxes()
    hair = fur(c["belly"], 10, 3, 0.4)
    p.box(None, (-3.5, -9, -3), (7, 10, 3), lambda q, n: (GUM if 2 < q[0] < 5 and q[1] < 9 else MAW, False) if n[2] > 0 else hair(q, n))
    for s in (1, -1):
        p.box(None, (2 if s > 0 else -3, -8.7, 0), (1, 1, 3), tooth)
        p.box(None, (3 * s, -7, 0), (0, 5, 1), comb)
    p.box(None, (-1.5, -8.8, 0), (3, 0, 1), lambda q, n: (TEETH[1], False))
    return p


# ============================================================================= ITS LEGS
def arm(c):
    return Boxes().box(None, (-3.5, -4.5, -15), (7, 9, 20), fur(c["fur"], 21, 20, marks=rings(c, (14, 9, 4))))


def forearm(c):
    return Boxes().box(None, (-3, -3.5, -12), (6, 7, 13), fur(c["fur"], 23, 13, marks=rings(c, (8, 3.5))))


def thigh(c):
    return Boxes().box(None, (-3.5, -6, -14), (7, 12, 19), fur(c["fur"], 31, 19, marks=rings(c, (14, 9, 4))))


def shank(c):
    return Boxes().box(None, (-3, -4, -12), (6, 8, 14), fur(c["fur"], 33, 14, marks=rings(c, (8, 3.5))))


def hock(c):
    return Boxes().box(None, (-2.5, -2.5, -8), (5, 5, 10), fur(c["fur"], 34, 10))


def paw(c):
    p = Boxes()
    hair = fur(c["paw"], 24, 4, 0.6)
    p.box(None, (-3.5, -7, -4), (7, 10, 4), lambda q, n: (c["dark"], False) if (n[1] < 0 or n[2] > 0 and q[1] < 2) and int(q[0]) in (2, 4) else hair(q, n))
    for x in (-2.8, -0.5, 1.8):
        p.box(None, (x, -9, -3.6), (1, 3, 1), lambda q, n: (TEETH[2 if q[1] < 1.5 else 1], False))
    return p


def tail(c):
    return Boxes().box(None, (-2, 0, -2), (4, 10, 4), fur(c["fur"], 40, 4, marks=lambda q, n: (c["stripe"][2], c["shines"]) if 5 < q[1] < 7 + (q[2] > 2) else None))


def tuft(c):
    p = Boxes()
    for k in range(4):
        of = torn(c["mane"], 3 + k, c["shines"])
        p.box(p.node(rx=8, ry=45 * k), (-3.5, 0, 0), (7, 11, 0), lambda q, n, of=of: of(q[1] / 11, q[0]))
    return p


def blade():
    """A sword as tall as a house, planted in the ground at the origin."""
    p = Boxes()
    steel, gilt, silk = ("#4b5468", "#7a869c", "#aab7c9", "#d6e0ea", "#f8fcff"), ("#6e430c", "#a96f14", "#dc9f2a", "#f8cf62"), ("#6b1220", "#a31d2b", "#d8393a")

    def iron(q, n):
        a = abs(q[0] - 4)
        if a < 1 and 10 < q[2] < 38 and int(q[2]) % 9 in (2, 3, 4, 5, 6):
            return "#ffb02e" if int(q[2]) % 9 != 4 else "#fff0a8", True
        return steel[4 if a > 3 else 1 + (q[0] < 4) + (rnd(q[0], q[2] // 3) > 0.7)], False
    p.box(None, (-4, -1, -2), (8, 2, 42), iron)
    p.box(p.node(ry=45, pivot=(0, 0, -2)), (-3, -0.99, -3), (6, 2, 6), lambda q, n: (steel[3 if q[0] < 3 else 2], False))
    p.box(None, (-9, -2, 40), (18, 4, 3), lambda q, n: (gilt[min(3, 1 + int(q[2]) - (abs(q[0] - 9) > 7))], False))
    p.box(None, (-1, -1, 43), (2, 2, 11), lambda q, n: (silk[2 if (q[2] + q[0]) // 2 % 2 else 0], False))
    p.box(None, (-2, -2, 54), (4, 4, 4), lambda q, n: (gilt[min(3, 1 + int(q[2]) // 2 + (abs(q[0] - 2) < 1))], False))
    for k, x in enumerate((2, 4)):
        p.box(p.node((x, 0, 57), ry=8 + 7 * k), (0, 0, -20), (3, 0, 20), lambda q, n, k=k: (silk[min(2, int(q[2] / 8) + (q[0] > 2))], False) if q[2] > 2 * abs(q[0] - 1.5) + k * 3 else None)
    return p


JOINTS = {f.__name__: f for f in (chest, rump, neck, head, jaw, arm, forearm, thigh, shank, hock, paw, tail, tuft)}


# ============================================================================= A LOOK AT IT
def folded(a, b, ahead, down, knee):
    """How two bones turn for their end to be there; knee is 1 when it bends forwards. TigerPainter does the same."""
    far = min(a + b - 0.01, math.hypot(ahead, down))
    one = math.acos((a * a + far * far - b * b) / (2 * a * far))
    two = math.acos((a * a + b * b - far * far) / (2 * a * b))
    return math.degrees(math.atan2(ahead, down) - knee * one), knee * math.degrees(math.pi - two)


def whole(coat, roars=0.0):
    c = COATS[coat]
    part = {name: f(c) for name, f in JOINTS.items()}
    out, high = [], 29

    def put(name, node):
        out.append((part[name], node))
        return node
    body = put("chest", Node(None, (0, 0, high), 4))
    back = put("rump", Node(None, (0, 0, high), -5))
    nape = put("neck", Node(body, (0, -18, 2), 12))
    face = put("head", Node(nape, (0, -12, 1), -10 - 14 * roars))
    put("jaw", Node(face, (0, -6, -5.2), 17 + 28 * roars))
    for s, foot in ((1, -24), (-1, -7)):
        a, b = folded(14, 12, foot + 12, high - 5, -1)
        upper = put("arm", Node(None, (s * 6.6, -12, high - 1), a))
        lower = put("forearm", Node(upper, (0, 0, -14), b))
        put("paw", Node(lower, (0, 0, -12), -a - b))
    for s, foot in ((1, 9), (-1, 27)):
        a, b = folded(14, 12, foot + 3.5 - 17, high - 11, 1)
        upper = put("thigh", Node(None, (s * 5.8, 17, high), a))
        lower = put("shank", Node(upper, (0, 0, -14), b))
        ankle = put("hock", Node(lower, (0, 0, -12), -a - b - 27))
        put("paw", Node(ankle, (0, 0, -7.4), 27))
    link = Node(back, (0, 24, 5), -48)
    for i, turn in enumerate((0, 14, 26, 30, 26)):
        link = put("tail", Node(link, (0, 9 if i else 0, 0), turn))
    put("tuft", Node(link, (0, 7, 0)))
    return out


def look(path):
    sheet = Image.new("RGBA", (2000, 1270), (92, 104, 96, 255))
    for i, coat in enumerate(("ghost", "white")):
        calm, angry = whole(coat), whole(coat, 1)
        sheet.alpha_composite(seen(calm, (1000, 620), 64, 9, 8.2, (0, -2, 24)), (i * 1000, 0))
        sheet.alpha_composite(seen(calm, (560, 620), 28, 12, 8.6, (0, -8, 24)), (i * 1000, 640))
        sheet.alpha_composite(seen(angry, (440, 620), 14, 2, 12, (0, -32, 26)), (i * 1000 + 560, 640))
    sheet.alpha_composite(seen([(blade(), Node())], (200, 620), 20, 6, 8, (0, 0, 28)), (900, 0))
    sheet.save(path)


def main():
    if "--look" in sys.argv:
        look(sys.argv[sys.argv.index("--look") + 1])
        return
    for coat, c in COATS.items():
        for name, f in JOINTS.items():
            print(f"{coat}_{name}", write(f(c), f"{coat}_{name}"))
    print("white_blade", write(blade(), "white_blade"))


if __name__ == "__main__":
    main()
