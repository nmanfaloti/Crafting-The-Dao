"""Outfits of the wandering cultivators: one per path and level, made from the cut of the expert's and the master's.

python tools/outfits/cultivators.py <folder of the cuts> <folder to write in>
"""
import colorsys
import sys
from PIL import Image

LEVELS = ("disciple", "expert", "master")
SKIN_SHADE = 0.12

PATHS = {
    "orthodox": dict(robe=(226, 221, 206), trim=(214, 168, 66), plain=(134, 160, 190), belt=(58, 92, 146), hair=(34, 28, 30), skin=None, eyes=None),
    "unorthodox": dict(robe=(96, 114, 92), trim=(176, 134, 78), plain=(66, 76, 62), belt=(74, 52, 36), hair=(82, 58, 38), skin=None, eyes=None),
    "demonic": dict(robe=(44, 36, 42), trim=(190, 28, 38), plain=(104, 28, 34), belt=(128, 16, 26), hair=(58, 14, 20), skin=(226, 200, 192), eyes=(214, 22, 30)),
    "hermit": dict(robe=(146, 114, 78), trim=(216, 200, 160), plain=(112, 86, 58), belt=(196, 172, 118), hair=(196, 192, 186), skin=None, eyes=None),
}
EYES = ((10, 12), (13, 12))
FACE = (8, 8, 16, 16)


def kind(pixel, level):
    """What a pixel of a cut is a part of."""
    r, g, b, a = pixel
    if a == 0:
        return None
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    h *= 360
    if level == "expert":
        if 165 <= h <= 215 and s > 0.35:
            return "robe"
        if (h > 335 or h < 8) and s > 0.55:
            return "belt"
    elif (h > 335 or h < 8) and s > 0.6:
        return "robe"
    elif 200 <= h <= 320 and v < 0.25:
        return "belt"
    return "trim" if 36 <= h <= 54 and s > 0.26 and v > 0.55 else "rest"


def light(pixel):
    return max(pixel[:3]) / 255


def shaded(colour, by):
    return tuple(max(0, min(255, round(c * by))) for c in colour) + (255,)


def outfit(cuts, path, level):
    """The cut of the expert for all, the hair and beard and the ornaments of the master for a master."""
    look = PATHS[path]
    base = cuts["master" if level == "master" else "expert"]
    of = "master" if level == "master" else "expert"
    out = base.copy()
    kinds = {(x, y): kind(base.getpixel((x, y)), of) for x in range(64) for y in range(64)}
    mean = {}
    for part in ("robe", "trim", "belt"):
        lights = [light(base.getpixel(at)) for at, one in kinds.items() if one == part]
        mean[part] = sum(lights) / len(lights)
    trim = look["plain"] if level == "disciple" else look["trim"]
    for (x, y), part in kinds.items():
        pixel = base.getpixel((x, y))
        if part in ("robe", "trim", "belt"):
            # the shades of a dark cut are too strong for a light cloth
            by = 1 + (light(pixel) / mean[part] - 1) * 0.6
            out.putpixel((x, y), shaded({"robe": look["robe"], "trim": trim, "belt": look["belt"]}[part], by))
        elif part == "rest" and y < 16 and x < 64:
            hair = cuts["expert"].getpixel((x, y))
            head = max(hair[:3]) < 60 and hair[3] > 0 and (x, y) not in EYES
            if head and (level != "master" or path != "hermit"):
                if level != "master" or path == "demonic":
                    out.putpixel((x, y), shaded(look["hair"], 1 + (light(hair) * 255 - 32) / 60))
            elif look["skin"] and pixel[0] > pixel[2] + 40 and not head:
                out.putpixel((x, y), shaded(look["skin"], light(pixel) / 0.9))
    if look["skin"]:
        for x in range(64):
            for y in range(16, 64):
                r, g, b, a = base.getpixel((x, y))
                if a and kinds[x, y] == "rest" and r > 190 and r - b > 55:
                    out.putpixel((x, y), shaded(look["skin"], r / 255 / 0.9))
    if look["eyes"]:
        for eye in EYES:
            out.putpixel(eye, look["eyes"] + (255,))
    return out


def straw_hat():
    """A sheet of plaited straw, for the hat of the hermit."""
    hat = Image.new("RGBA", (64, 64))
    for x in range(64):
        for y in range(64):
            ring = (x + y) % 4 < 2
            hat.putpixel((x, y), shaded((208, 176, 108) if ring else (182, 146, 82), 1 - 0.05 * (y % 3)))
    return hat


def main(source, target):
    cuts = {level: Image.open(f"{source}/cultivator_{level}.png").convert("RGBA") for level in ("expert", "master")}
    for path in PATHS:
        for level in LEVELS:
            outfit(cuts, path, level).save(f"{target}/{path}_{level}.png")
    straw_hat().save(f"{target}/straw_hat.png")


if __name__ == "__main__":
    main(*sys.argv[1:3])
