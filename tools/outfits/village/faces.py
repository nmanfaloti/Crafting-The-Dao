"""The six faces of the villages, and the six ways to do one's hair."""
import wardrobe  # noqa: F401
from people import body, scalp, strands, tail
from tailor import Box, bar, over, plain, rgb, sketch, tone

BLACK, BROWN, GREY = rgb("#26222A"), rgb("#4A3226"), rgb("#B9B6B4")
RED, GOLD = rgb("#B53A3A"), rgb("#D2A04A")

#             skin       eyes       hair    what is drawn on the face
FACES = {
    "young_man": ("#E9BE9A", "#3A2A2E", BLACK, []),
    "man": ("#D3A077", "#33251F", BROWN, [".hhhhhh.", ".h.mm.h.", "..hhhh.."]),
    "old_man": ("#E2B792", "#4A3B34", GREY, [".hhhhhh.", "hh.mm.hh", "hhhhhhhh"]),
    "young_woman": ("#F1CDAF", "#3B2430", BLACK, ["r......r", "...rr...", "........"]),
    "woman": ("#DDAE88", "#35231D", BROWN, ["........", "...rr...", "........"]),
    "old_woman": ("#E6C0A0", "#4A3B34", GREY, ["k......k", "..kmmk..", "........"]),
}
WOMEN = ("young_woman", "woman", "old_woman")


def face(name, under=None):
    skin, eyes, hair, marks = FACES[name]
    skin = rgb(skin)
    out = body(under or plain(rgb("#EDE7DA"), 0.3), skin, eyes, "#%02x%02x%02x" % tone(hair, -1 if hair != GREY else 0))
    # the calves are bare in the hot lands
    for leg in out[-2:]:
        leg.paint = plain(skin, 0.12)
    colours = {"h": hair, "m": tone(skin, -2.6), "r": tone(rgb("#D9776C"), 1), "k": tone(skin, -1.3)}
    out[0].paint = over(out[0].paint, ("front", sketch(marks, colours, (0, 5))))
    if name == "old_man":
        out += [Box("head", (-1.6, 20.6, -4.7), (3.2, 4.2, 1.1), strands(hair)), Box("head", (-1, 19, -4.6), (2, 2, 0.9), strands(hair, 2))]
    return out


# what is on the scalp, and what stands out of it: a hat hides the second
def topknot(c):
    return scalp(c), [Box("head", (-1.5, 32.2, -1), (3, 2.8, 3), strands(c)), Box("head", (-1.7, 32.6, -1.2), (3.4, 0.9, 3.4), plain(RED, 0.4))]


def loose(c):
    return scalp(c) + [Box("head", (-3.9, 20.6, 2.6), (7.8, 5, 1.8), strands(c, 1))], [Box("head", (-1.1, 30.6, 4), (2.2, 2.2, 2), strands(c, 2))]


def tied(c):
    return scalp(c) + tail("head", [(0, 28.6, 4.4), (0, 25.6, 5.8), (0.2, 21.4, 5.4), (0, 18.4, 4.8)], 2, c), []


def chignon(c):
    """Low on the neck, with a long pin."""
    return scalp(c) + [Box("head", (-2, 24, 4), (4, 3.4, 2.4), strands(c, 1)), bar("head", (-3.6, 25.8, 5.4), (3.6, 25.8, 5.4), 0.6, plain(GOLD, 0.3)), Box("head", (3.2, 25.2, 4.9), (1.1, 1.1, 1.1), plain(rgb("#8FD0B0"), 0.3))], []


def braid(c):
    out = scalp(c) + tail("head", [(0, 27, 4.2), (0.3, 23.8, 5), (-0.2, 20.4, 4.8), (0.2, 17, 4.6), (0, 14.4, 4.4)], 2.3, c, 1)
    return out + [Box("head", (-1.1, 14.6, 3.7), (2.2, 1.2, 1.6), plain(RED, 0.4)), Box("head", (-1.3, 11.8, 4), (1, 3, 0.4), plain(RED, 0.4), (0, 0, -8)), Box("head", (0.3, 11.8, 4), (1, 3, 0.4), plain(RED, 0.4), (0, 0, 8))], []


def buns(c):
    knots = [Box("head", (x, 31.4, -0.6), (3.2, 3, 3.2), strands(c, 3)) for x in (-5, 1.8)]
    return scalp(c), knots + [Box("head", (x, 31.2, -0.8), (3.6, 0.8, 3.6), plain(rgb("#E58FA0"), 0.3)) for x in (-5.2, 1.6)]


HAIR = {"topknot": topknot, "loose": loose, "tied": tied, "chignon": chignon, "braid": braid, "buns": buns}
OF_WOMEN = ("chignon", "braid", "buns")
