"""Those one talks to: the innkeeper, the storyteller, the beggar and the dealer in treasures. Nobody else wears this."""
import math

from wardrobe import *  # noqa: F403
from wardrobe import Box, bar, cloth, edged, grain, horsehair_hat, jacket, plain, rgb, robe, sandal, skirt, sleeves, tone, trousers

SERGE, CREAM, MILK, INDIGO, SKY, PLUM, SILK, RAG, MUD, BAMBOO, JADE = (rgb(c) for c in ("#8E3B34", "#F3EAD3", "#E9E2D0", "#2F4470", "#C9D8E2", "#4B2A5E", "#C79A3B", "#8D7C62", "#5E5140", "#9AA653", "#4FA98A"))


def napkin():
    """On one shoulder, blue with two white lines."""
    def paint(u, v, w, h, side):
        return tone(CREAM if int(h - v) in (1, 3) else tone(INDIGO, 1), grain(u, v, 2) - 0.5)
    return [Box("body", (1.2, 17.2, -3.35), (3, 7.6, 0.5), paint), Box("body", (1.2, 24.4, -3.35), (3, 0.6, 6.7), plain(tone(INDIGO, 1), 0.4)), Box("body", (1.2, 18.6, 2.85), (3, 6.2, 0.5), paint)]


def innkeeper(cut, woman):
    lower = skirt(cut, tone(SERGE, -1), SILK) if woman else trousers(cut, rgb("#4A4038"))
    return lower + jacket(cut, SERGE, SILK, None) + sleeves(cut, SERGE, SILK) + apron(CREAM) + napkin() + [Box("body", (-5.6, 9.8, -1.3), (1.2, 4.2, 2.6), edged(plain(WOOD, 0.5), GOLD, 1, ("top",)))]


def fan():
    """Open in the right hand."""
    out = [Box("right_arm", (-6.9, 11, -5.2), (1, 1, 3), plain(INK, 0.3))]
    for i, turn in enumerate(range(-56, 57, 16)):
        a = math.radians(turn)
        tip = (-6.4 + 7 * math.sin(a), 11.6 + 7 * math.cos(a), -5 - i * 0.03)
        middle = (-6.4 + 3 * math.sin(a), 11.6 + 3 * math.cos(a), -5 - i * 0.03)
        out += [bar("right_arm", (-6.4, 11.6, -5), middle, 0.5, plain(INK, 0.3)), bar("right_arm", middle, tip, 2, edged(plain(tone(CREAM, 0.6 if i % 2 else -0.4), 0.3), rgb("#B8322F"), 1, ("top", "bottom")))]
    return out


def storyteller(cut, woman):
    rolls = [bar("body", (4.7, 9.5, z), (5.3, 15.5, z), 1.3, edged(plain(CREAM, 0.4), INK, 1, ("top", "bottom"))) for z in (-1.4, 0.4)]
    return robe(cut, SKY, INDIGO, INDIGO, 1 if woman else 2) + vest(cut, INDIGO, CREAM, low=10) + fan() + rolls


def patched(colour, seed=0):
    """Mended many times, with whatever there was."""
    inner, patches = cloth(colour, 1.2, seed), (rgb("#7C6A8A"), rgb("#A68A4F"), rgb("#5F7480"))

    def paint(u, v, w, h, side):
        c = inner(u, v, w, h, side)
        if c is None or side in ("top", "bottom"):
            return c
        if h - v < 1.6 and grain(u, 0, seed + 3) > 0.5:
            return None
        a, b = (u + seed * 2) % 6, (v + seed * 3) % 7
        if a < 2.6 and b < 2.6 and grain(int((u + seed * 2) // 6), int((v + seed * 3) // 7), seed) > 0.35:
            patch = patches[(int(u // 6) + int(v // 7) + seed) % 3]
            return tone(patch, -1.6 if min(a, b) < 0.6 and int(u + v) % 2 else 0)
        return c
    return paint


def beggar(cut, woman):
    out = [Box("body", (-4.45, 12, -2.5), (8.9, 12.3, 5), patched(RAG, 1)), Box("body", (-1.6, 19.6, -2.75), (3.2, 4.8, 0.3), plain(rgb("#C99873"), 0.4)), bar("body", (-4.8, 13.4, -2.8), (4.8, 13.8, -2.8), 0.9, straw(tone(STRAW, -2)))]
    for i, (arm, x) in enumerate((("right_arm", -8), ("left_arm", 4))):
        out.append(Box(arm, (x - 0.45, 15.4 if i else 13.8, -2.45), (4.9, 9 if i else 10.6, 4.9), patched(RAG, 2 + i)))
    for i, (leg, x) in enumerate((("right_leg", -3.9), ("left_leg", -0.1))):
        out += [Box(leg, (x - 0.25, 5.5 - 2 * i, -2.45), (4.4, 7 + 2 * i, 4.9), patched(MUD, 4 + i)), Box(leg, (-4.6 if x < -1 else 0, 7.6 + i, -2.7), (4.6, 5, 5.4), patched(RAG, 6 + i)), *sandal(leg, x)]
    out += [bar("right_arm", (-6, 0.6, -4.6), (-6, 31, -4.6), 1.1, edged(plain(BAMBOO, 0.8), tone(BAMBOO, -3), 1, ("top",)))]
    out += [Box("right_arm", (-6.7, y, -5.3), (1.4, 0.5, 1.4), plain(tone(BAMBOO, -2.5), 0.3)) for y in (6, 13.4, 20.8, 27)]
    bowl = plain(rgb("#7A5A44"), 0.8, 3)
    out += [Box("left_arm", (4.2, 11.4, -6.4), (4, 0.8, 4), bowl), Box("left_arm", (3.6, 12, -7), (5.2, 1.8, 5.2), edged(bowl, rgb("#4E382B"), 1, ("top",))), Box("left_arm", (5.2, 13.7, -5.6), (1.2, 0.4, 1.2), plain(GOLD, 0.3))]
    if cut.warm:
        # a sack over the shoulders
        out += [Box("body", (-5.3, 18.4, -3.3), (10.6, 6.3, 6.6), patched(tone(MUD, 1.5), 9)), Box("body", (-5.1, 23, -3.5), (10.2, 1.9, 7), fur(rgb("#B8A88C"), 3))]
    return out + gourd()


def torn_hat():
    """Straw that saw many rains."""
    def paint(seed):
        inner = straw(rgb("#9A8860"))
        return lambda u, v, w, h, side: None if min(u, v, w - u, h - v) < 2 and side in ("top", "bottom") and grain(u, v, seed) > 0.62 else inner(u, v, w, h, side)
    return [Box("head", (-half, 30.2 + i * 1.1, -half), (2 * half, 1.1, 2 * half), paint(i), (4, 0, 5)) for i, half in enumerate((7.4, 5.6, 3.9))]


def brocade(colour, thread, seed=0):
    """Round flowers of gold thread."""
    inner = cloth(colour, 0.7, seed)

    def paint(u, v, w, h, side):
        c = inner(u, v, w, h, side)
        a, b = (u + 3 * (int(v) // 5 % 2)) % 6 - 2.5, v % 5 - 2
        return thread if c is not None and side not in ("top", "bottom") and 0.8 < math.hypot(a, b) < 1.75 else c
    return paint


def dealer(cut, woman):
    out = robe(cut, PLUM, SILK, SILK, 0.8 if woman else 1.6)
    out += [Box("body", (-4.95, 11.4, -3.05), (3.5, 13.3, 6.1), edged(brocade(tone(PLUM, 1.6), SILK, 2), SILK, 1, ("bottom", "end"))), Box("body", (1.45, 11.4, -3.05), (3.5, 13.3, 6.1), edged(brocade(tone(PLUM, 1.6), SILK, 2), SILK, 1, ("bottom", "start")))]
    out += [Box("body", (-1.1, 9, -3.5), (2.2, 2.2, 0.6), plain(JADE, 0.6)), Box("body", (-0.4, 5.6, -3.45), (0.8, 3.4, 0.4), plain(rgb("#B8322F"), 0.4))]
    out += [Box(arm, (x + dx, 11.9, -2.35), (0.8, 0.7, 4.6), plain(c, 0.2)) for arm, x in (("right_arm", -8), ("left_arm", 4)) for dx, c in ((0.6, GOLD), (2.4, JADE))]
    # the chest on the back
    lacquer = edged(plain(rgb("#7E1F24"), 0.6), GOLD, 1, ("top", "bottom", "start", "end"))
    out += [Box("body", (-5, 11.6, 3.1), (10, 11, 5.4), lacquer), Box("body", (-5.3, 22.4, 2.8), (10.6, 1.4, 6), plain(tone(rgb("#7E1F24"), 1), 0.5)), Box("body", (-1, 17, 8.3), (2, 2, 0.6), plain(GOLD, 0.4))]
    out += [Box("body", (-5, y, 8.4), (10, 0.5, 0.3), plain(GOLD, 0.4)) for y in (15.2, 19)]
    # what did not fit in it
    return out + [bar("body", (-3.4, 23.6, 5), (-4.4, 29, 5), 1.4, edged(plain(CREAM, 0.4), rgb("#B8322F"), 1, ("top",))), Box("body", (1, 23.8, 4.2), (2.6, 2.4, 2.6), plain(JADE, 0.9)), Box("body", (1.7, 26.2, 4.9), (1.2, 1.4, 1.2), plain(tone(JADE, 1), 0.5))]


def merchant_cap():
    """Black satin with a jade in front, and a gold button."""
    dark = plain(rgb("#2B2030"), 0.35)
    return [Box("head", (-4.8, 29.4, -4.8), (9.6, 2, 9.6), edged(dark, SILK, 1, ("bottom",))), Box("head", (-4.3, 31.3, -4.3), (8.6, 2.2, 8.6), dark), Box("head", (-3, 33.4, -3), (6, 1.2, 6), dark), Box("head", (-0.8, 34.5, -0.8), (1.6, 1.4, 1.6), plain(GOLD, 0.3)),
            Box("head", (-1, 29.6, -5.2), (2, 1.8, 0.6), plain(JADE, 0.5))]


# as in folk.TRADES
ROLES = {
    "innkeeper": (innkeeper, lambda cut: [], lambda: kerchief(SERGE)),
    "storyteller": (storyteller, lambda cut: [], horsehair_hat),
    "beggar": (beggar, lambda cut: [], torn_hat),
    "dealer": (dealer, lambda cut: [], merchant_cap),
}
