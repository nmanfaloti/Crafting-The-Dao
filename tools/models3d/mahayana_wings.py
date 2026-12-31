"""
The wings of light of Mahayana: their bones and their feathers, see boxes.py. WingsPainter spreads and beats them.

    python tools/models3d/mahayana_wings.py [--look <picture>]        (plain Python: numpy and Pillow)

A feather hangs from its root; the wing goes towards x.
"""
import math
import sys

from PIL import Image

from boxes import Boxes, Node, plates, rnd, seen, write

TONES = ("#6f66a0", "#978fc4", "#bcb6de", "#dcd9f0", "#f3f2fb", "#ffffff")
GOLD = ("#c08a3c", "#e6b765", "#ffe2a0")


def feather(seed, wide, long, first=0, last=None, gold=0.0):
    """From `first` to `last` of its length. Its narrow side cuts the air; it is dark at its root, under the others, and white at its end."""
    last = last or long

    def of(q, n):
        down = last - q[2]
        t = down / long
        shaft = wide * (0.4 + 0.12 * math.sin(math.pi * t))
        a = q[0] - shaft
        side = wide * (0.36 if a > 0 else 0.5)
        full = min(1, 0.35 + 3.2 * t) * math.sqrt(max(0, 1 - max(0, (t - 0.72) / 0.28) ** 1.7))
        edge = side * full - abs(a)
        if edge < 0 or t < 0.07 and abs(a) > 0.8:
            return None
        barb = (down + 0.9 * abs(a)) / 3
        if a < 0 and 0.35 < t < 0.95 and int(barb) % 5 == seed % 5 and edge < 1.6:              # where its barbs part
            return None
        if abs(a) < 0.55:
            return (GOLD[min(2, int(3 * t))] if gold else TONES[1 + min(2, int(3 * t))]), True
        if gold and t > 1 - gold and edge < 1.1:
            return GOLD[2 if t > 1 - gold / 2 else 1], True
        tone = 0.6 + 4.6 * min(1, 1.25 * t) + (0.5 if edge < 1 else 0) - 0.8 * (int(barb) % 2) + 0.5 * (rnd(seed, barb, a > 0) - 0.5) - (0.5 if a < 0 else 0)
        return TONES[max(0, min(5, int(round(tone))))], t > 0.3
    p = Boxes()
    p.box(None, (-round(wide * 0.45), 0, -(last - first)), (wide, 0, last - first), of)
    return p


def limb(k):
    long, thick = ((24, 6), (28, 5), (18, 4))[k]
    p = Boxes()
    scales = plates(TONES[1:], 30 + k, 4, 4, 0.6)
    p.box(None, (-1, -thick / 2, -thick / 2), (long + 2, thick, thick), lambda q, n: (GOLD[1 + int(rnd(k, q[0]) * 2)], True) if n[2] > 0 and 1 <= q[1] < thick - 1 else scales(q, n))
    return p


PARTS = {"primary_root": lambda: feather(1, 11, 52, 0, 28, 0.14), "primary_tip": lambda: feather(1, 11, 52, 28, 52, 0.14), "secondary": lambda: feather(3, 11, 36),
         "covert": lambda: feather(5, 9, 19), "down": lambda: feather(7, 8, 11), **{f"limb{k}": lambda k=k: limb(k) for k in range(3)}}


def main():
    if "--look" in sys.argv:
        sheet = Image.new("RGBA", (1600, 620), (110, 110, 140, 255))
        for i, f in enumerate(PARTS.values()):
            sheet.alpha_composite(seen([(f(), Node())], (200, 600), 0, 0, 9, (0, 0, -18), soft=1.0), (i * 200, 0))
        sheet.save(sys.argv[sys.argv.index("--look") + 1])
        return
    for name, f in PARTS.items():
        print(name, write(f(), name, "mahayana"))


if __name__ == "__main__":
    main()
