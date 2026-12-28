"""
Recolours the texture of the Spirit Crystal for each grade above mortal, in the colours of ItemGrade.

    python tools/spirit_crystals.py           (plain Python: numpy and Pillow)
"""
import pathlib

import numpy as np
from PIL import Image

TEXTURES = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/textures"
# From the darkest pixel to the brightest
RAMPS = {
    "earthly": ("#06301a", "#0f6a35", "#2fb45a", "#7df08c", "#e6ffe0"),
    "heavenly": ("#0a1f66", "#1f4fc0", "#4a96f5", "#8fdcff", "#f0fbff"),
    "divine": ("#5a2a04", "#a8630c", "#eda51f", "#ffd95e", "#fffbe0"),
}


def rgb(color):
    return [int(color[i:i + 2], 16) for i in (1, 3, 5)]


def main():
    source = np.asarray(Image.open(TEXTURES / "block/spirit_stones.png").convert("RGBA")).astype(float)
    crystal = source[:16]  # The other half is the rock
    light = crystal[..., :3] @ (0.3, 0.59, 0.11)
    light = (light - light.min()) / np.ptp(light)
    for grade, ramp in RAMPS.items():
        stops = np.linspace(0, 1, len(ramp))
        out = source.copy()
        for channel in range(3):
            out[:16, :, channel] = np.interp(light, stops, [rgb(c)[channel] for c in ramp])
        Image.fromarray(out.round().astype("uint8")).save(TEXTURES / f"item/spirit_crystal_{grade}.png")


if __name__ == "__main__":
    main()
