"""The bandits who come for the chests of the villages, and their chief: furs, rags and what they stole."""
import math

from wardrobe import *  # noqa: F403
from wardrobe import ARMS, LEGS, Box, bar, belt, boot, cloth, edged, fur, grain, over, plain, rgb, sandal, sketch, straw, tone

SOOT, RUST, MOSS, HIDE, WOLF, BONE, BLOOD, TIGER = (rgb(c) for c in ("#3A353B", "#7A3E2A", "#565B3C", "#6B4A34", "#77706C", "#E2D8BF", "#9E2A2C", "#D08A3C"))


def ragged(colour, seed=0, depth=2.2):
    """Its lower edge is in tatters."""
    inner = cloth(colour, 1.1, seed)
    return lambda u, v, w, h, side: None if side not in ("top", "bottom") and h - v < depth * grain(u, 0, seed + 5) else inner(u, v, w, h, side)


def striped(seed=0):
    """The skin of a tiger."""
    def paint(u, v, w, h, side):
        wave = v + 1.3 * math.sin(u * 0.9 + seed)
        stripe = wave % 3.4 < 1.15 and grain(int(u / 2), int(wave / 3.4), seed) > 0.22
        return tone(INK if stripe else TIGER, (grain(u, v, seed) - 0.5) * 1.2)
    return paint


def bindings(legs=True):
    """Strips of cloth around the forearms and the calves."""
    def paint(u, v, w, h, side):
        return tone(rgb("#B7A688"), (-1.6 if int(v + u * 0.3) % 3 == 0 else 0) + (grain(u, v, 7) - 0.5))
    out = [Box(arm, (x - 0.3, 12.8, -2.3), (4.6, 4.6, 4.6), paint) for arm, x in ARMS]
    return out + ([Box(leg, (x - 0.1, 1.6, -2.25), (4.2, 4.6, 4.5), paint) for leg, x in LEGS] if legs else [])


def breeches(cut, colour):
    out = [Box(leg, (x - (0.3 if x < -1 else 0), 4.8, -2.5), (4.3, 7.6, 5), cut.cloth(colour, 1, 7)) for leg, x in LEGS]
    for leg, x in LEGS:
        out += sandal(leg, x) if cut.light else boot(leg, x)
    return out


def tunic(cut, colour, chest=False):
    """@param chest left bare: it has no sleeves either"""
    out = [Box("body", (-4.4, 11.4, -2.45), (8.8, 12.9, 4.9), ragged(cut.dye(colour), 1))]
    if chest:
        skin = {"s": rgb("#C99873"), "d": rgb("#B07F5C"), "c": rgb("#8E4B40")}
        out[0].paint = over(out[0].paint, ("front", sketch(["..sssss..", "..sssss..", "..sdsds..", "...scs...", "...csd...", "....s...."], skin)))
    else:
        out += [Box(arm, (x - 0.35, 16.8, -2.35), (4.7, 7.5, 4.7), ragged(cut.dye(colour), 3)) for arm, x in ARMS]
    if cut.warm:
        # more furs
        out += [Box(leg, (x - 0.45, 3.6, -2.9), (4.7, 3, 5.6), fur(tone(WOLF, 2.5), 4)) for leg, x in LEGS]
        out.append(Box("body", (-5.2, 21.6, -3.4), (10.4, 3.2, 6.8), fur(tone(WOLF, 2.5), 2)))
    return out


def pelt(paint, left=False):
    """On one shoulder and down the back, tied under the other arm."""
    x = 1.2 if left else -5.6
    arm, at = ("left_arm", 3.6) if left else ("right_arm", -8.9)
    return [Box("body", (x, 19.2, -3.3), (4.4, 5.7, 6.6), paint), Box("body", (-4.7, 11.6, 2.6), (9.4, 12.6, 0.9), paint), Box(arm, (at, 20.2, -3), (5.3, 4.8, 6), paint),
            bar("body", (x + 2.2, 20.4, -3), (4 if not left else -4, 14.4, -3), 1.1, plain(tone(HIDE, -1), 0.5))]


def spikes(arm, x):
    """A plate of iron on one shoulder."""
    return [Box(arm, (x - 0.7, 21, -2.8), (5.4, 3.8, 5.6), edged(plain(tone(IRON, -2.5), 0.9), tone(IRON, -5), 1))] + [Box(arm, (x + 1.2, 24.6, z), (1.2, 1.5, 1.2), plain(IRON, 0.5)) for z in (-2, 0.8)]


def brigand(cut, woman):
    """The strong one."""
    return breeches(cut, SOOT) + bindings(cut.light) + tunic(cut, RUST, True) + pelt(fur(WOLF, 1)) + belt(tone(HIDE, -1), IRON) + [Box("body", (-5.4, 10, -1.2), (1.3, 3.6, 2.8), plain(HIDE, 0.6))]


def prowler(cut, woman):
    """The one nobody hears."""
    out = breeches(cut, tone(SOOT, -0.6)) + tunic(cut, SOOT) + bindings(cut.light) + belt(BLOOD)
    out += [bar("body", (-4, 24, -2.9), (4.4, 14.6, -2.9), 1, plain(HIDE, 0.4)), bar("body", (-4, 24, 2.9), (4.4, 14.6, 2.9), 1, plain(HIDE, 0.4))]
    return out + [Box("body", (-2.6 + i * 1.7, 20.6 - i * 1.9, -3.5), (0.6, 2.6, 0.5), plain(IRON, 0.5)) for i in range(4)]


def looter(cut, woman):
    """The one who carries: a sack on the back, out of which comes what is not theirs."""
    sack = edged(cloth(rgb("#9B8560"), 1.4, 6), rgb("#6D5B40"), 1, ("top",))
    out = breeches(cut, HIDE) + tunic(cut, MOSS) + spikes("left_arm", 4) + belt(tone(HIDE, -1), GOLD)
    out += [Box("body", (-4.4, 12.4, 2.7), (8.8, 9.6, 5.6), sack), Box("body", (-3, 21.8, 3.5), (6, 2, 4), sack), bar("body", (-4, 24, -2.9), (3.8, 14, -2.9), 0.9, plain(rgb("#6D5B40"), 0.4))]
    return out + [Box("body", (-1.8, 23, 4.4), (1.6, 3.4, 1.6), plain(GOLD, 0.6), (8, 0, 12)), bar("body", (1, 22, 5.4), (2.6, 28, 5.6), 1.2, edged(plain(rgb("#F3EAD3"), 0.4), BLOOD, 1, ("top",)))]


def chief(cut, woman):
    """Wears the tiger, a necklace of fangs and the belt of someone richer."""
    out = breeches(cut, rgb("#4A2024")) + tunic(cut, tone(BLOOD, -1.6), True) + bindings(cut.light) + pelt(striped(1), True) + spikes("right_arm", -8)
    out += [Box("body", (-5, 24, -3.7), (10, 2.2, 7.4), fur(rgb("#E9DFC8"), 4))]
    out += [Box("body", (-3.9 + i * 1.5, 20.6 - 1.9 * math.sin(math.pi * i / 5), -3.4), (0.7, 1.9, 0.6), plain(BONE, 0.4)) for i in range(6)]
    out += [Box("body", (-4.75, 12.6, -2.95), (9.5, 2.5, 5.9), edged(plain(tone(HIDE, -1.5), 0.5), GOLD, 1, ("top", "bottom"))), Box("body", (-1.7, 12.2, -3.6), (3.4, 3.3, 0.8), over(plain(GOLD, 0.5), ("front", sketch(["....", "i..i", "....", ".ii."], {"i": INK}))))]
    for leg, x in LEGS:
        low = -4.6 if x < -1 else 0
        out.append(Box(leg, (low, 5.2, 2.2), (4.6, 7.2, 0.8), striped(4)))
        out.append(Box(leg, (low + (0 if x < -1 else 2.6), 5.6, -2.95), (2, 6.8, 5.6), striped(5)))
    return out


# ---- on the head ---------------------------------------------------------------------------------------------------

def eyepatch():
    dark = plain(INK, 0.3)
    return [Box("head", (0.7, 27, -4.75), (2.5, 2.2, 0.6), dark), bar("head", (-4.6, 30.4, -4.6), (4.6, 27.4, -4.6), 0.6, dark)]


def mask(colour=SOOT):
    """Over the nose and the mouth, under a hood."""
    painted = cloth(colour, 0.7, 4)
    return [Box("head", (-4.6, 23.6, -4.8), (9.2, 3.2, 9.4), painted), Box("head", (-4.8, 29.6, -5), (9.6, 3.4, 9.9), painted), Box("head", (-4.9, 24, -1.5), (0.9, 6.4, 6.2), painted), Box("head", (4, 24, -1.5), (0.9, 6.4, 6.2), painted),
            Box("head", (-4.6, 23.6, 3.9), (9.2, 7, 1.2), painted), Box("head", (-1.6, 28.6, 4.8), (3.2, 2, 1.2), plain(BLOOD, 0.4)), Box("head", (-1.7, 24.4, 5), (1.3, 4.6, 0.5), plain(BLOOD, 0.5), (0, 0, -9)), Box("head", (0.5, 23.8, 5), (1.3, 5.2, 0.5), plain(BLOOD, 0.5), (0, 0, 9))]


def rag():
    painted = cloth(BLOOD, 0.6, 9)
    return [Box("head", (-4.75, 28.8, -5), (9.5, 2, 9.8), painted), Box("head", (-4.4, 30.6, -4.4), (8.8, 2.2, 8.8), painted), Box("head", (4.4, 27.2, 1), (1.4, 2.2, 1.8), painted), Box("head", (4.6, 23.6, 1.2), (0.5, 4, 1.4), painted, (0, 0, 8))]


def tiger_head():
    """The upper half of the beast, worn as a hood."""
    skin, white, dark = striped(2), plain(rgb("#EFE4CC"), 0.5), plain(INK, 0.3)
    out = [Box("head", (-5, 30.2, -5.2), (10, 4, 10.4), skin), Box("head", (-5, 24.4, 1), (1, 6, 4.2), skin), Box("head", (4, 24.4, 1), (1, 6, 4.2), skin), Box("head", (-5, 23.4, 4.2), (10, 7.2, 1.2), skin)]
    out += [Box("head", (-2.6, 30.4, -7.6), (5.2, 2.4, 2.6), over(white, ("front", sketch([".nnn."], {"n": INK})))), *(Box("head", (x, 28.4, -7.2), (0.9, 2.2, 0.9), plain(BONE, 0.3)) for x in (-2.4, 1.5))]
    out += [Box("head", (x, 32.6, -5.5), (1.8, 1, 0.5), plain(rgb("#F2D24A"), 0.2)) for x in (-3.4, 1.6)]
    return out + [Box("head", (x, 33.6, -1.4), (2.6, 2.6, 1.4), edged(skin, INK, 1, ("top",))) for x in (-5, 2.4)]


def straw_brim():
    """Pulled low, half eaten."""
    def paint(u, v, w, h, side):
        near = min(u, v, w - u, h - v)
        return None if w > 12 and side in ("top", "bottom") and near < 2 and grain(u, v, 8) > 0.7 else straw(rgb("#8C7746"))(u, v, w, h, side)
    return [Box("head", (-half, 30 + i * 1.2, -half), (2 * half, 1.2, 2 * half), paint, (8, 0, -3)) for i, half in enumerate((7.8, 5.4, 3.6))]


# as in folk.TRADES
RAIDERS = {
    "brigand": (brigand, lambda cut: eyepatch(), rag),
    "prowler": (prowler, lambda cut: [], mask),
    "looter": (looter, lambda cut: [], straw_brim),
    "chief": (chief, lambda cut: [], tiger_head),
}
