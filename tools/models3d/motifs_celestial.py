"""
Dragon scales wrapped on a whole sphere without pinching at the poles (fewer scales on the shorter rows):

    python motifs_celestial.py            -> motifs/celestial_scales.png

Longitude along x, latitude along y. Red = height, green = the gap under each scale (what shines),
blue = tone of each scale.
"""
import math
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "motifs")
W, H = 2048, 1024
PITCH = 13.0                                   # degrees between two rows
WIDTH = 19.0                                   # width of a scale at the equator
LONG = 1.55                                    # length of a scale, in rows


def step(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def scales():
    lon = (np.arange(W) + 0.5) / W * 360
    lat = 90 - (np.arange(H) + 0.5) / H * 180
    lon, lat = np.meshgrid(lon, lat)
    height, gap, tone = np.zeros((H, W)), np.zeros((H, W)), np.full((H, W), 0.5)
    rng = np.random.default_rng(7)
    rows = [90 - PITCH * (j + 0.15) for j in range(int(180 / PITCH) + 2)]
    for j, top in reversed(list(enumerate(rows))):              # the upper rows lie over the lower ones
        n = max(5, round(360 / WIDTH * math.cos(math.radians(max(-88, min(88, top - PITCH * 0.7))))))
        turn = (lon / 360 * n + 0.5 * (j % 2)) % n
        x = np.abs(turn % 1 - 0.5) * 2
        y = (top - lat) / PITCH / LONG                          # 0 at the root, 1 at the tip
        inside = (y > -0.6) & (y < 1.25)
        reach = 1 - np.clip(y, 0, 2) ** 2.1                     # half width left at this length: an ogive
        f = reach - x
        body = 0.30 + 0.42 * np.clip(y, 0, 1)                   # each scale rises towards its tip
        body += 0.16 * step(x, 0.16, 0.0) * step(y, 0.0, 0.25) * step(y, 1.0, 0.75)     # keel
        body += 0.20 * step(f, 0.0, 0.07) * step(f, 0.26, 0.13)                         # raised rim
        body *= 0.35 + 0.65 * step(f, 0.0, 0.10)
        shade = rng.random(n)[turn.astype(int) % n]
        near = inside & (f > -0.16)
        cut = step(f, -0.16, -0.05)
        height = np.where(near, height * (1 - cut), height)
        gap = np.where(near, gap * (1 - step(f, -0.02, 0.05)), gap)
        gap = np.where(near & (y > 0.1), np.maximum(gap, step(f, -0.15, -0.05) * step(f, 0.03, -0.03)), gap)
        on = inside & (f > 0)
        height = np.where(on, body, height)
        tone = np.where(on, shade, tone)
    cap = step(lat, 84.5, 86.5)                                 # a boss closes the top
    height = np.maximum(height * (1 - cap), cap * 0.95)
    gap *= 1 - step(lat, 82, 84)
    rgb = np.stack([height, gap, tone], -1)
    Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)).save(os.path.join(OUT, "celestial_scales.png"))


if __name__ == "__main__":
    scales()
