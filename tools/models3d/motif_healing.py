"""
Relief of the Healing Pill (white = raised): chained cloud scrolls laid out on the sphere itself, then
unrolled (longitude, latitude), so nothing is pinched at the poles.

    python motif_healing.py     -> motifs/healing.png
"""
import math
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "motifs", "healing.png")
W, H = 2048, 1024
STEP = 0.012                                   # radians between two points of a stroke
rng = np.random.default_rng(11)


def walk(curvature):
    """A path on the unit sphere following a curvature per step."""
    p, t = np.array([1.0, 0, 0]), np.array([0, 1.0, 0])
    out = []
    for k in curvature:
        out.append((p.copy(), np.cross(p, t)))
        t = t + k * STEP * np.cross(p, t)
        t = t - p * p.dot(t)
        t /= np.linalg.norm(t)
        p, t = p * math.cos(STEP) + t * math.sin(STEP), t * math.cos(STEP) - p * math.sin(STEP)
    return np.array([a for a, _ in out]), np.array([b for _, b in out])


def volute(inner, outer, turns):
    """Curvatures from the eye of a spiral to its outside."""
    b = (outer - inner) / (2 * math.pi * turns)
    n = int((outer ** 2 - inner ** 2) / (2 * b) / STEP)
    return [1 / math.sqrt(inner ** 2 + 2 * b * i * STEP) for i in range(n)]


def cloud(r0, r1, length, wide, turns=1.6, echoes=2):
    """A cloud scroll: two volutes joined by a stream (r1 = 0: the stream just fades), with thin lines
    running along it. Strokes as (points, half widths)."""
    a = volute(r0 * 0.24, r0, turns)
    n = int(length / STEP)
    end = -1 / r1 if r1 else -0.8
    mid = [a[-1] + (end - a[-1]) * (0.5 - 0.5 * math.cos(math.pi * i / n)) for i in range(n)]
    b = [-k for k in reversed(volute(r1 * 0.24, r1, turns * 0.85))] if r1 else []
    p, side = walk(a + mid + b)
    s = np.linspace(0, 1, len(p))
    body = np.interp(s, [0, 0.06, len(a) / len(p), (len(a) + n * 0.45) / len(p), (len(a) + n) / len(p), 1],
                     [0.62, 0.55, 1.15, 1.95, 1.05 if r1 else 0.1, 0.62 if r1 else 0.05])
    strokes = [(p, wide * body)]
    for eye in ([0, -1] if r1 else [0]):
        strokes.append((p[eye][None], np.array([wide * 1.25])))
    for k in range(1, echoes + 1):             # lines of the wind along the stream
        i0, i1 = len(a) - int(n * (0.55 - 0.1 * k)), len(a) + int(n * (0.72 - 0.16 * k))
        off = -wide * (1.35 + 1.5 * k)
        i = np.arange(max(0, i0), min(len(p), i1))
        q = p[i] + side[i] * off * (1 + 0.5 * np.linspace(0, 1, len(i)))[:, None]
        strokes.append((q / np.linalg.norm(q, axis=1)[:, None], wide * 0.6 * np.sin(np.linspace(0.25, math.pi, len(i))) ** 0.6))
    return strokes


def turns_of_space(n):
    q = rng.normal(size=(n, 4))
    w, x, y, z = (q / np.linalg.norm(q, axis=1)[:, None]).T
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]).transpose(2, 0, 1)


def place(shapes, gap, tries=3000):
    """Lays the shapes on the sphere from first to last, each nested as close as it can to the others."""
    taken, size, out = np.zeros((0, 3)), np.zeros(0), []
    for shape in shapes:
        if rng.random() < 0.5:
            shape = [(p * (1, 1, -1), w) for p, w in shape]
        pts, wid = np.concatenate([p[::4] for p, _ in shape]), np.concatenate([w[::4] for _, w in shape])
        best, score = None, -1
        for m in turns_of_space(1 if not len(taken) else tries):
            if len(taken):
                d = np.sqrt(np.maximum(0, 2 - 2 * (pts @ m.T) @ taken.T)) - wid[:, None] - size[None]
                near = d.min(1)
                if near.min() < gap:
                    continue
                v = np.exp(-(near - gap) / 0.06).mean()
            else:
                v = 0
            if v > score:
                best, score = m, v
        if best is None:
            continue
        out.append([(p @ best.T, w) for p, w in shape])
        taken, size = np.concatenate([taken, pts @ best.T]), np.concatenate([size, wid])
    return out


def draw(shapes):
    lon = (np.arange(W) + 0.5) / W * 2 * math.pi
    lat = ((np.arange(H) + 0.5) / H - 0.5) * math.pi
    img = np.zeros((H, W), np.float32)
    for p, w in (s for shape in shapes for s in shape):
        n = len(p) * 3 if len(p) > 1 else 1      # closer dots for the thin lines
        at = np.linspace(0, len(p) - 1, n)
        p = np.stack([np.interp(at, np.arange(len(p)), p[:, i]) for i in range(3)], 1)
        p /= np.linalg.norm(p, axis=1)[:, None]
        for c, r in zip(p, np.interp(at, np.arange(len(w)), w)):
            la, lo = math.asin(max(-1, min(1, c[2]))), math.atan2(c[1], c[0])
            rows = np.nonzero(abs(lat - la) < r)[0]
            near = min(math.pi / 2, abs(la) + r)
            span = math.pi if near > 1.5 or math.sin(r) >= math.cos(la) else math.asin(math.sin(r) / math.cos(la)) + 0.01
            cols = np.arange(math.floor((lo - span) / (2 * math.pi) * W), math.ceil((lo + span) / (2 * math.pi) * W) + 1) % W
            y, x = lat[rows][:, None], lon[cols][None]
            dot = np.cos(y) * (np.cos(x) * c[0] + np.sin(x) * c[1]) + np.sin(y) * c[2]
            d = np.arccos(np.clip(dot, -1, 1)) / r
            dome = np.clip((1 - d) / 0.55, 0, 1)
            dome = dome * dome * (3 - 2 * dome)
            at = np.ix_(rows, cols)
            img[at] = np.maximum(img[at], dome)
    return img


if __name__ == "__main__":
    big = [cloud(0.40, 0.26, 0.62, 0.050) for _ in range(4)] + [cloud(0.32, 0.22, 0.55, 0.046) for _ in range(5)]
    mid = [cloud(0.25, 0, 0.50, 0.044, 1.35, 1) for _ in range(9)]
    small = [cloud(0.16, 0, 0.32, 0.034, 1.1, 0) for _ in range(14)] + [cloud(0.10, 0, 0.22, 0.027, 0.9, 0) for _ in range(30)]
    shapes = place(big + mid + small, 0.022)
    print(len(shapes), "clouds")
    Image.fromarray((draw(shapes)[::-1] * 255).round().astype(np.uint8)).save(OUT)
