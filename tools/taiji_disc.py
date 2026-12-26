"""
The disc of the inside-outside palm: two halves, one white and one black, that slide into each other, and the ring that flies from it.

    python tools/taiji_disc.py           writes assets/ctdmod/textures/vfx/skill/*.png
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/ctdmod/textures/vfx/skill")
SIDE, FINE = 512, 3
# the radius of the disc, as a share of half the picture: see TaijiDiscs.java
RADIUS = 0.8
WHITE, BLACK = (240, 246, 255), (8, 8, 14)
GAP, RIM = 0.012, 0.016
# what each half leaves behind it: where it begins, how long it is, how far from the middle, how wide
STROKES = ((0.25, 1.5, 1.10, 0.016), (0.7, 1.0, 1.19, 0.010))


def smooth(low, high, x):
    t = np.clip((x - low) / (high - low), 0, 1)
    return t * t * (3 - 2 * t)


def field():
    axis = (np.arange(SIDE * FINE) + 0.5) / (SIDE * FINE / 2) - 1
    x, y = np.meshgrid(axis / RADIUS, -axis / RADIUS)
    return np.hypot(x, y), np.arctan2(y, x)


def save(name, rgb, alpha):
    picture = np.dstack([rgb * alpha[..., None], alpha])
    small = picture.reshape(SIDE, FINE, SIDE, FINE, 4).mean((1, 3))
    # the colour goes on under what is not seen: smoothed, the edges would be dark
    colour = np.where(small[..., 3:] > 0.004, small[..., :3] / np.maximum(small[..., 3:], 0.004), 255)
    Image.fromarray(np.dstack([colour, small[..., 3] * 255]).round().astype("uint8"), "RGBA").save(os.path.join(OUT, name + ".png"))
    with open(os.path.join(OUT, name + ".png.mcmeta"), "w", newline="\n") as f:
        f.write('{ "texture": { "blur": true } }\n')


def disc(clear):
    """@param clear how much the middle lets see through"""
    far, turn = field()
    # the border of the halves is an S: at each distance from the middle, the angle where the white one begins
    start = np.arccos(np.clip(far, 0, 1))
    into = np.mod(turn - start, 2 * np.pi)
    white = into < np.pi
    border = np.minimum(np.minimum(into, 2 * np.pi - into), np.abs(into - np.pi)) * far
    alpha = (far < 1) * (border > GAP / 2) * (1 - clear * (1 - far ** 2)) * 0.95
    light = white
    rim = np.abs(far - 1) < RIM
    alpha = np.where(rim, 1, alpha)
    # a bright rim around the black half, a dark one around the white half
    light = np.where(rim, turn < 0, light)
    for start, length, radius, wide in STROKES:
        for half in (0, 1):
            along = np.mod(turn - start - half * np.pi, 2 * np.pi) / length
            stroke = (along < 1) & (np.abs(far - radius) < wide * (1 - along))
            alpha = np.where(stroke, 0.85, alpha)
            light = np.where(stroke, half == 0, light)
    return np.where(light[..., None], WHITE, BLACK).astype(float), alpha


def ring():
    far, _ = field()
    line = np.exp(-((far - 1) / 0.018) ** 2) + 0.35 * np.exp(-((far - 1) / 0.07) ** 2)
    return np.full((*far.shape, 3), 255.0), np.clip(line, 0, 1) * (1 - smooth(1.15, 1.24, far))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    save("taiji_disc", *disc(0))
    save("taiji_disc_clear", *disc(0.6))
    save("taiji_ring", *ring())
