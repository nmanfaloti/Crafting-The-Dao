"""The people under the outfits: body, face and hair."""
from tailor import Box, bar, plain, rgb, sketch, over, tone

SKIN = rgb("#E9BE9A")


def body(under, skin=SKIN, eyes="#3A2A2E", brow="#231E26", beard=None):
    """A bare head and hands on a body painted with what is worn under."""
    c = {"w": rgb("#F4F1EC"), "e": rgb(eyes), "b": rgb(brow), "n": tone(skin, -1), "m": tone(skin, -2.4), "k": tone(skin, -0.7)}
    face = sketch(["........",
                   "........",
                   "........",
                   ".bb..bb.",
                   ".we..ew.",
                   "...nn...",
                   "...mm...",
                   "k......k"], c)
    flesh = plain(skin, 0.12)
    out = [Box("head", (-4, 24, -4), (8, 8, 8), over(flesh, ("front", face))),
           Box("body", (-4, 12, -2), (8, 12, 4), under)]
    for arm, x in (("right_arm", -8), ("left_arm", 4)):
        out += [Box(arm, (x, 12, -2), (4, 12, 4), flesh)]
    for leg, x in (("right_leg", -3.9), ("left_leg", -0.1)):
        out += [Box(leg, (x, 0, -2), (4, 12, 4), under)]
    return out


def strands(colour, seed=0):
    """Hair: long locks, a few of them lit."""
    def paint(u, v, w, h, side):
        lock = (int(u) * 7 + seed * 3) % 5
        k = {0: 1.6, 1: 0.2, 2: -0.6, 3: 0.8, 4: 0}[lock]
        if side == "top":
            k += 0.6
        elif v > h * 0.7:
            k -= 0.6
        return tone(colour, k)
    return paint


def scalp(colour):
    """The hair that is close to the head, with locks on the forehead and in front of the ears."""
    s = strands(colour)
    out = [Box("head", (-4.4, 30.2, -4.4), (8.8, 2.2, 8.8), s),
           Box("head", (-4.4, 24.6, 1), (8.8, 6, 3.4), s),
           Box("head", (-4.4, 26, -1.2), (0.6, 4.6, 2.4), s), Box("head", (3.8, 26, -1.2), (0.6, 4.6, 2.4), s),
           Box("head", (-4.5, 24.4, -4.3), (0.7, 6, 1.4), s, (0, 0, -3)), Box("head", (3.8, 24.4, -4.3), (0.7, 6, 1.4), s, (0, 0, 3))]
    # the forehead: locks that part from the middle, longer towards the temples
    for x, wide, long, lean in ((-3.9, 1.5, 3.2, 6), (-2.5, 1.5, 2.3, 9), (-1.1, 1.1, 1.4, 12), (0.3, 1.3, 1.6, -10), (1.5, 1.4, 2.4, -8), (2.6, 1.4, 3.3, -5)):
        out.append(Box("head", (x, 31.2 - long, -4.8), (wide, long, 0.6), s, (0, 0, lean), (x + wide / 2, 31.2, -4.5)))
    return out


def tail(part, points, thick, colour, seed=0):
    """Locks that follow a line and get thinner."""
    out = []
    for i, (a, b) in enumerate(zip(points, points[1:])):
        k = 1 - 0.55 * i / max(1, len(points) - 2)
        out.append(bar(part, a, b, thick * k, strands(colour, seed + i)))
    return out
