"""
The Herbalist's Manual is the Cultivation Book bound in green: same shape, its blues turned to jade.

    python tools/herbalist_manual.py        (after tools/models3d/formation_items.py)
"""
import colorsys
import pathlib
import shutil

from PIL import Image

ASSETS = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod"
OLD, NEW = "cultivation_book", "herbalist_manual"


def jade(pixel):
    r, g, b, a = pixel
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    if s > 0.15 and 0.48 < h < 0.78:
        r, g, b = (round(255 * c) for c in colorsys.hsv_to_rgb(h - 0.21, min(1, s * 0.95), v))
    return r, g, b, a


for part in ("", "_glow"):
    picture = Image.open(ASSETS / f"textures/mesh/item/{OLD}{part}.png").convert("RGBA")
    picture.putdata([jade(p) for p in picture.getdata()])
    picture.save(ASSETS / f"textures/mesh/item/{NEW}{part}.png")
    shutil.copy(ASSETS / f"textures/mesh/item/{OLD}{part}.png.mcmeta", ASSETS / f"textures/mesh/item/{NEW}{part}.png.mcmeta")
    shape = (ASSETS / f"models/mesh/item/{OLD}{part}.obj").read_text(encoding="utf-8")
    (ASSETS / f"models/mesh/item/{NEW}{part}.obj").write_text(shape.replace(OLD, NEW), encoding="utf-8")
