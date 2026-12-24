"""
Ornament height maps (white = raised) used by the Blender materials, drawn with Pillow:

    python motifs.py            -> motifs/*.png

Every map tiles horizontally, so a band can go round a pot without a seam.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "motifs")
SS = 3                                         # supersampling


class Sheet:
    """A drawing in units of its height: x in 0..aspect, y in 0..1 (up). Tiles along x."""

    def __init__(self, name, aspect, height=512):
        self.name, self.aspect, self.h = name, aspect, height * SS
        self.w = round(self.h * aspect)
        self.img = Image.new("L", (self.w, self.h), 0)
        self.d = ImageDraw.Draw(self.img)

    def dot(self, x, y, r, v=255):
        px, py, pr = x * self.h, (1 - y) * self.h, r * self.h
        for ox in (-self.w, 0, self.w):
            self.d.ellipse((px + ox - pr, py - pr, px + ox + pr, py + pr), fill=v)

    def stroke(self, points, w0, w1=None, v=255):
        """A brush stroke through points, its width going from w0 to w1 (a function also works)."""
        width = w0 if callable(w0) else (lambda t: w0 + ((w1 if w1 is not None else w0) - w0) * t)
        length = [0]
        for a, b in zip(points, points[1:]):
            length.append(length[-1] + math.dist(a, b))
        total = length[-1] or 1
        for i, (a, b) in enumerate(zip(points, points[1:])):
            n = max(1, int(math.dist(a, b) * self.h / 2))
            for k in range(n + 1):
                f = k / n
                t = (length[i] + (length[i + 1] - length[i]) * f) / total
                self.dot(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, width(t), v)

    def polygon(self, points, v=255):
        for ox in (-self.w, 0, self.w):
            self.d.polygon([(x * self.h + ox, (1 - y) * self.h) for x, y in points], fill=v)

    def save(self, blur=1.5):
        img = self.img.filter(ImageFilter.GaussianBlur(blur * SS))
        img = img.resize((self.w // SS, self.h // SS), Image.LANCZOS)
        os.makedirs(OUT, exist_ok=True)
        img.save(os.path.join(OUT, self.name + ".png"))


def spiral(cx, cy, r, turns, start, direction=1, inner=0.12, n=70):
    """Points from the outside of a spiral to its eye."""
    out = []
    for i in range(n + 1):
        t = i / n
        a = start + direction * turns * 2 * math.pi * t
        rad = r * (1 - t) ** 0.85 + r * inner * t
        out.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad))
    return out


def bezier(*p, n=40):
    out = []
    for i in range(n + 1):
        t = i / n
        q = list(p)
        while len(q) > 1:
            q = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t) for a, b in zip(q, q[1:])]
        out.append(q[0])
    return out


def mirrored(sheet, cx, draw):
    """Runs draw(f) twice; f maps (x offset, y) to the sheet, on the right then mirrored."""
    for s in (1, -1):
        draw(lambda pts: [(cx + s * x, y) for x, y in pts])


def leaf(w):
    return lambda t: w * math.sin(math.pi * min(1, t * 0.9 + 0.1)) ** 0.8 + 0.003


def scrolls():
    """Shoulder band: mirrored vine scrolls with a cloud head, over a scalloped edge."""
    s = Sheet("scrolls", 1.0)
    c = 0.5

    def half(f):
        # main stem: from the bottom centre, out and up into a large volute
        s.stroke(f(bezier((0.0, 0.20), (0.10, 0.22), (0.16, 0.40), (0.115, 0.50))), 0.020, 0.026)
        s.stroke(f(spiral(0.215, 0.47, 0.115, 1.35, math.radians(165), -1)), 0.027, 0.012)
        s.dot(*f([(0.215, 0.47)])[0], 0.024)
        # second volute, lower and outward, joining the neighbour tile
        s.stroke(f(bezier((0.10, 0.27), (0.20, 0.24), (0.30, 0.26), (0.36, 0.33))), 0.017, 0.022)
        s.stroke(f(spiral(0.405, 0.285, 0.072, 1.2, math.radians(130), -1)), 0.021, 0.010)
        s.dot(*f([(0.405, 0.285)])[0], 0.018)
        # upper volute turning back to the centre
        s.stroke(f(bezier((0.32, 0.50), (0.36, 0.62), (0.30, 0.76), (0.20, 0.79))), 0.022, 0.022)
        s.stroke(f(spiral(0.17, 0.715, 0.076, 1.25, math.radians(75), 1)), 0.022, 0.010)
        s.dot(*f([(0.17, 0.715)])[0], 0.018)
        # top outward tendril
        s.stroke(f(bezier((0.33, 0.62), (0.38, 0.66), (0.42, 0.72), (0.415, 0.80))), 0.017, 0.018)
        s.stroke(f(spiral(0.455, 0.80, 0.045, 1.1, math.radians(180), -1)), 0.016, 0.009)
        # leaves
        s.stroke(f(bezier((0.115, 0.50), (0.08, 0.56), (0.07, 0.60), (0.02, 0.63))), leaf(0.026))
        s.stroke(f(bezier((0.31, 0.40), (0.38, 0.44), (0.40, 0.50), (0.455, 0.52))), leaf(0.026))
        s.stroke(f(bezier((0.16, 0.26), (0.20, 0.32), (0.26, 0.33), (0.29, 0.31))), leaf(0.018))
        # cloud head at the top
        s.stroke(f(spiral(0.045, 0.90, 0.042, 0.9, math.radians(200), -1)), 0.015, 0.009)
    mirrored(s, c, half)
    s.stroke([(c, 0.20), (c, 0.36)], 0.018, 0.006)
    s.dot(c, 0.42, 0.024)
    s.stroke([(c, 0.70), (c, 0.86)], 0.007, 0.020)
    s.dot(c, 0.145, 0.022)
    edge = [(x / 60, 0.055 + 0.055 * abs(math.sin(math.pi * x / 60)) ** 0.8) for x in range(61)]
    s.stroke(edge, 0.011)
    s.stroke([(0, 0.965), (1, 0.965)], 0.011)
    s.save()


def flames_band():
    """Gold flames and clouds over the red belly of the dragon cauldron."""
    s = Sheet("goldclouds", 1.4)
    c = 0.7

    def half(f):
        s.stroke(f(bezier((0.0, 0.30), (0.14, 0.20), (0.26, 0.26), (0.30, 0.42))), 0.034, 0.040)
        s.stroke(f(spiral(0.205, 0.45, 0.115, 1.3, math.radians(-15), 1)), 0.038, 0.016)
        s.dot(*f([(0.205, 0.45)])[0], 0.030)
        s.stroke(f(bezier((0.22, 0.24), (0.36, 0.16), (0.50, 0.20), (0.55, 0.34))), 0.028, 0.036)
        s.stroke(f(spiral(0.475, 0.36, 0.090, 1.25, math.radians(-10), 1)), 0.032, 0.014)
        s.dot(*f([(0.475, 0.36)])[0], 0.024)
        s.stroke(f(bezier((0.30, 0.40), (0.34, 0.56), (0.26, 0.66), (0.33, 0.80))), leaf(0.042))
        s.stroke(f(bezier((0.55, 0.32), (0.60, 0.46), (0.52, 0.56), (0.60, 0.72))), leaf(0.038))
        s.stroke(f(bezier((0.10, 0.52), (0.10, 0.64), (0.18, 0.66), (0.14, 0.82))), leaf(0.036))
        s.stroke(f(bezier((0.40, 0.44), (0.44, 0.54), (0.40, 0.60), (0.46, 0.68))), leaf(0.026))
        s.stroke(f(bezier((0.58, 0.24), (0.63, 0.20), (0.67, 0.20), (0.70, 0.22))), 0.024, 0.018)
    mirrored(s, c, half)
    s.stroke([(c, 0.28), (c, 0.62)], leaf(0.055))
    s.dot(c, 0.72, 0.034)
    s.stroke([(0, 0.055), (1.4, 0.055)], 0.022)
    s.stroke([(0, 0.955), (1.4, 0.955)], 0.022)
    s.save()


def meander():
    """Square key pattern, one key per tile."""
    s = Sheet("meander", 1.0, 256)
    w = 0.048
    path = [(0.0, 0.14), (0.86, 0.14), (0.86, 0.84), (0.20, 0.84), (0.20, 0.34), (0.64, 0.34), (0.64, 0.62), (0.42, 0.62)]
    for a, b in zip(path, path[1:]):
        x0, x1 = sorted((a[0], b[0]))
        y0, y1 = sorted((a[1], b[1]))
        s.polygon([(x0 - w, y0 - w), (x1 + w, y0 - w), (x1 + w, y1 + w), (x0 - w, y1 + w)])
    s.polygon([(0.80, 0.14 - w), (1.0, 0.14 - w), (1.0, 0.14 + w), (0.80, 0.14 + w)])
    s.save(0.8)


def clouds():
    """All-over cloud swirls (pills): spirals of different sizes linked by streams."""
    s = Sheet("clouds", 2.0)
    spots = [(0.22, 0.60, 0.17, 1), (0.66, 0.38, 0.19, -1), (1.10, 0.62, 0.17, 1), (1.55, 0.40, 0.20, -1),
             (0.40, 0.18, 0.10, -1), (0.92, 0.86, 0.09, 1), (1.34, 0.82, 0.10, -1), (1.88, 0.76, 0.11, 1),
             (1.02, 0.17, 0.10, 1), (1.86, 0.17, 0.09, -1), (0.55, 0.80, 0.10, -1)]
    for i, (x, y, r, d) in enumerate(spots):
        start = math.radians(200 if d > 0 else -20)
        s.stroke(spiral(x, y, r, 1.9, start, d, 0.05), 0.016, 0.008)
        a = (x + math.cos(start) * r, y + math.sin(start) * r)
        s.stroke(bezier(a, (a[0] - d * 0.02, a[1] - 0.10), (a[0] + d * 0.12, a[1] - 0.14), (a[0] + d * 0.24, a[1] - 0.10)), 0.016, 0.004)
        s.stroke(spiral(x, y, r * 1.22, 0.42, start + d * 0.9, d, 0.8), lambda t: 0.009 * math.sin(math.pi * t) + 0.002)
    s.save()


def ripples():
    """Overlapping concentric circles, like tree rings."""
    s = Sheet("ripples", 2.0)
    spots = [(0.2, 0.75), (0.75, 0.95), (1.3, 0.78), (1.8, 0.95), (0.45, 0.45), (1.02, 0.55), (1.6, 0.48),
             (0.1, 0.15), (0.72, 0.12), (1.3, 0.18), (1.85, 0.10)]
    for x, y in spots:
        s.dot(x, y, 0.31, 0)
        for k in range(7):
            r = 0.29 - k * 0.043
            s.stroke([(x + math.cos(a / 40 * math.pi) * r, y + math.sin(a / 40 * math.pi) * r) for a in range(81)], 0.0065)
    s.save(1.0)


def scales():
    """Dragon scales: rows of overlapping rounded plates, each with a lit rim."""
    s = Sheet("scales", 2.0)
    n, rows = 10, 9
    step, high = 2.0 / n, 1.0 / rows
    for row in range(-1, rows + 2):
        y = row * high
        for i in range(n):
            x = (i + (row % 2) * 0.5) * step
            for k, v in ((1.0, 40), (0.93, 235), (0.80, 150), (0.5, 185), (0.2, 215)):
                s.stroke([(x, y + 0.02), (x, y + 0.021)], step * 0.56 * k, v=v)
    s.save(1.2)


if __name__ == "__main__":
    for draw in (scrolls, flames_band, meander, clouds, ripples, scales):
        draw()
    names = ["scrolls", "goldclouds", "meander", "clouds", "ripples", "scales"]
    ims = [Image.open(os.path.join(OUT, n + ".png")).resize((420, 300)) for n in names]
    sheet = Image.new("L", (1260, 600))
    for i, im in enumerate(ims):
        sheet.paste(im, (i % 3 * 420, i // 3 * 300))
    sheet.save(os.path.join(os.environ.get("TEMP", "."), "ctd_motifs.png"))
