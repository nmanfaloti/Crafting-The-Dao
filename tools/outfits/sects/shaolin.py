"""The monks of Shaolin: shaven heads, bare shoulder, big beads, bronze."""
import math

from mont_hua import belt
from people import SKIN, body, strands
from tailor import Box, bar, cloth, edged, flower, grain, lobes, mix, plain, product, rgb, rotation, tone, turned
from wudang import crossed, skirt, wide_sleeve

ASH, OCHRE, SAFFRON, RED, BRONZE = (rgb(c) for c in ("#8A8780", "#C9922E", "#E07B1F", "#9E2B20", "#B98A3A"))
BARK, BEAD, LINEN, INK, GOLD, SNOW, STRAW = (rgb(c) for c in ("#5A3B28", "#7A4526", "#DCD0B8", "#2A2728", "#E6BA50", "#EFECE6", "#D2AE68"))
ARMS = (("right_arm", -8, -1), ("left_arm", 4, 1))
METAL = plain(BRONZE, 0.5)
SHINE = plain(tone(BRONZE, 2), 0.4)


def monk(under, lobe=2.6, **face):
    """A shaven head: a grey shade where the hair would be, and ears."""
    out = body(under, **face)
    bare, stubble = out[0].paint, mix(SKIN, ASH, 0.3)

    def skull(u, v, w, h, side):
        if side == "top" or v < (1 if side == "front" else 5 if side == "back" else 3):
            return tone(stubble, (grain(u, v, 2) - 0.5) * 0.5)
        return bare(u, v, w, h, side)
    out[0].paint = skull
    ear = plain(tone(SKIN, -0.5), 0.2)
    return out + [Box("head", (x, 28.8 - lobe, -0.7), (0.9, lobe, 1.5), ear, own=True) for x in (-4.8, 3.9)]


def trousers(colour, sock):
    """Full trousers tied under the knee, calves laced in lozenges, cloth shoes."""
    out = []
    lace = plain(INK, 0.25)
    for leg, s in (("right_leg", -1), ("left_leg", 1)):
        across = lambda a, b: min(s * a, s * b)
        out += [Box(leg, (across(0.02, 4.9), 5.8, -2.9), (4.88, 6.2, 5.8), cloth(colour, 0.9, 5 + s)), Box(leg, (across(0.03, 4.4), 5, -2.5), (4.37, 1, 5), lace),
                Box(leg, (across(0.05, 4.15), 1, -2.15), (4.1, 4.2, 4.3), plain(sock, 0.3)), Box(leg, (across(0.04, 4.3), 0.3, -3.3), (4.26, 1.4, 5.7), lace), Box(leg, (across(0.03, 4.4), 0, -3.4), (4.37, 0.45, 5.9), plain(LINEN, 0.2))]
        for low, high in ((1.4, 3.3), (3.3, 5.2)):
            for y, Y in ((low, high), (high, low)):
                out += [bar(leg, (s * 0.3, y, z), (s * 4, Y, z), 0.6, lace) for z in (-2.2, 2.2)] + [bar(leg, (s * 4.2, y, -2), (s * 4.2, Y, 2), 0.6, lace)]
    return out


def bandages(arm, x, low=13.2, turns=4):
    return [Box(arm, (x - 0.3, low + i * 1.15, -2.3), (4.6, 1.05, 4.6), plain(tone(LINEN, -0.8 * (i % 2)), 0.25), (0, 0, 4 if i % 2 else -4)) for i in range(turns)]


def disciple():
    out = monk(cloth(ASH, 0.4)) + trousers(tone(ASH, -1.6), LINEN)
    grey = cloth(ASH, 0.7)
    dark, cord = tone(ASH, -3), plain(BARK, 0.3)
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), grey)] + crossed(dark, 1.3) + skirt(12.8, 7.4, lambda seed: edged(cloth(ASH, 0.9, seed), dark, 1), 9, 4.6)[:2]
    out += [belt(BARK, 11.8, 2.4), Box("body", (-1.1, 11.9, -3.5), (2.2, 2.2, 1), cord, (0, 0, 45)), Box("body", (-1.7, 6.2, -4.3), (1.3, 6.2, 0.45), cord, (7, 0, -5), (-0.8, 12.4, -3.4)),
            Box("body", (0.4, 7.4, -4.3), (1.3, 5, 0.45), cord, (7, 0, 6), (0.8, 12.4, -3.4))]
    for arm, x, s in ARMS:
        # short sleeves that open at the elbow
        out += [Box(arm, (x - 0.35, 20, -2.35), (4.7, 4.3, 4.7), grey)] + wide_sleeve(arm, x, 21.4, 17.6, lambda seed: edged(cloth(ASH, 0.8, seed + s), dark, 1), 10, 2.5) + bandages(arm, x)
    # the straw hat that hangs in the back, held by a cord
    for tier, r in enumerate((5, 3.7, 2.4, 1.2)):
        z, straw = 2.6 + tier * 0.75, plain(tone(STRAW, 0.6 - tier % 2 * 1.4), 0.2)
        out += [Box("body", (-r, 18 - r * 0.6, z), (2 * r, r * 1.2, 0.85), straw), Box("body", (-r * 0.6, 18 - r, z), (r * 1.2, 2 * r, 0.85), straw), Box("body", (-r * 0.82, 18 - r * 0.82, z + 0.02), (r * 1.64, r * 1.64, 0.85), straw)]
    out += [bar("body", (s * 3.4, 24.5, -2.6), (s * 3.4, 24.5, 3), 0.5, cord) for s in (-1, 1)]
    return out


def bare_shoulder(paint, across=6, down=6.6):
    """A robe worn on the left shoulder only: nothing above the slope on the right."""
    def cut(u, v, w, h, side):
        far = {"front": u, "back": w - u, "right": 0, "top": u}.get(side)
        if far is not None and far / across + (0 if side == "top" else v / down) < 1:
            return None
        return paint(u, v, w, h, side)
    return cut


def beads(places, size, colour=BEAD):
    return [Box("body", tuple(c - size / 2 for c in p), (size,) * 3, plain(tone(colour, 1.2 * (i % 2)), 0.35), (0, 0, 12 if i % 2 else -9)) for i, p in enumerate(places)]


def necklace(half):
    """Both sides of a string of beads from the places of one side."""
    return [(s * x, y, z) for x, y, z in half for s in ((1, -1) if x else (1,))]


def round_plate(x, y, z, r, paint, deep=0.7):
    return [Box("body", (x - r, y - r * 0.55, z - deep), (2 * r, r * 1.1, deep), paint), Box("body", (x - r * 0.55, y - r, z - deep), (r * 1.1, 2 * r, deep), paint), Box("body", (x - r * 0.8, y - r * 0.8, z - deep + 0.05), (r * 1.6, r * 1.6, deep), paint)]


def expert():
    out = monk(cloth(OCHRE, 0.5)) + trousers(tone(OCHRE, -1.5), SNOW)
    out[1].paint = plain(SKIN, 0.12)
    out.append(Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), bare_shoulder(cloth(OCHRE, 0.7))))
    out += skirt(12.8, 5, lambda seed: edged(cloth(OCHRE, 0.9, seed), tone(OCHRE, -3), 1), 9)
    # the saffron band: three thick folds from the left shoulder to the right hip, in front and in the back
    fold = lambda i: plain(tone(SAFFRON, (0.8, -0.6, 0.2)[i]), 0.1)
    for i, (x, y) in enumerate(((1.7, 18.2), (3, 16.2), (4, 14.2))):
        out += [bar("body", (x, 24.4, -2.6 - i * 0.2), (-4.4, y, -2.7 - i * 0.2), 1.9, fold(i)), bar("body", (x, 24.4, 2.6 + i * 0.2), (-4.4, y, 2.7 + i * 0.2), 1.9, fold(i))]
    # they gather on the hip
    hip = lambda u, v, w, h, side: tone(SAFFRON, (0.8, -0.6, 0.2)[min(2, int(v / 2))])
    out += [Box("body", (-5.2, 13.6, -3.7), (1.7, 6, 7.4), hip), Box("body", (-5.6, 6.2, -2), (0.6, 8, 4), edged(cloth(SAFFRON, 1, 2), tone(SAFFRON, -3), 1), (0, 0, -10), (-5, 14, 0))]
    band = cloth(SAFFRON, 0.9, 3)
    out += [Box("body", (0.8, 23.9, -3), (3.6, 1, 6), band), Box("left_arm", (3.7, 23.5, -2.8), (4.9, 1.3, 5.6), band, (0, 0, -7), (4, 24, 0)), Box("left_arm", (8.1, 17.4, -2.8), (0.6, 6.8, 5.6), band, (0, 0, 7), (8.3, 24, 0)),
            Box("left_arm", (3.8, 18, -2.8), (4.7, 6, 0.6), band, (5, 0, 0), (6, 24, -2.5)), Box("left_arm", (3.8, 17, 2.2), (4.7, 7, 0.6), band, (-5, 0, 0), (6, 24, 2.5)),
            # its end is thrown over the shoulder and falls to the knees
            Box("body", (0.3, 5.4, 4), (4.4, 18.8, 0.6), edged(cloth(SAFFRON, 1, 6), tone(SAFFRON, -3), 1), (-7, 0, 3), (2.4, 24.2, 3.4))]
    for arm, x, _ in ARMS:
        out.append(Box(arm, (x - 0.4, 13.4, -2.4), (4.8, 4.6, 4.8), METAL))
        out += [Box(arm, (x - 0.65, 13.3 + i * 1.9, -2.65), (5.3, 0.9, 5.3), SHINE) for i in range(3)]
    out += [Box("body", (-4.95, 11.5, -3), (9.9, 2.9, 6), edged(plain(BARK, 0.3), BRONZE, 1, ("top", "bottom")))] + round_plate(0, 12.9, -3, 2.1, METAL, 0.9) + round_plate(0, 12.9, -3.8, 1.1, SHINE, 0.4)
    out += beads(necklace([(4.5, 24.9, 1.4), (4.5, 24.9, -0.9), (4.2, 23.6, -3.2), (3.8, 21.6, -4), (2.9, 19.8, -4.2), (1.5, 18.5, -4.3), (3.6, 24, 3.7), (1.8, 23.2, 4.3), (0, 22.9, 4.4)]), 1.9)
    out += beads([(0, 17.9, -4.4)], 2.3, BRONZE)
    out += [Box("head", (x - 0.35, y, -4.15), (0.7, 0.7, 0.3), plain(SNOW, 0.1)) for x in (-1.6, 0, 1.6) for y in (30.9, 29.7)]
    return out


def patches(seed=0):
    """The mantle: strips of red pieces sewn together, long and short in turn, with a dull gold thread between them."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return tone(RED, -1)
        strip, down = (int(u) + seed) // 4, int(v) + (int(u) + seed) // 4 % 2 * 3
        if v > h - 1:
            return GOLD
        if (int(u) + seed) % 4 == 3 or down % 7 == 6:
            return tone(BRONZE, -1.5)
        return tone(RED, (strip + down // 7) % 2 * 1.2 - 0.4)
    return paint


def master():
    out = monk(cloth(SAFFRON, 0.4), 3.8, brow="#EFECE6")
    robe = lambda seed: edged(cloth(SAFFRON, 0.9, seed), tone(SAFFRON, -3), 1)
    out += [Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), cloth(SAFFRON, 0.7))] + skirt(13, 0.7, robe, 6) + crossed(tone(SAFFRON, -3), 1.2)
    out += [Box(leg, (x, 0, -3.3), (3.9, 1.3, 5.5), plain(BARK, 0.3)) for leg, x in (("right_leg", -3.95), ("left_leg", 0.05))]
    # the mantle: over the left shoulder, under the right arm, wide panels below
    gold = plain(GOLD, 0.3)
    out.append(Box("body", (-4.75, 12, -2.8), (9.5, 12.6, 5.6), bare_shoulder(patches(), 8, 11)))
    out += [bar("body", (3.2, 24.6, z), (-4.7, 13.4, z), 0.9, gold) for z in (-3, 3)]
    w = 13.4
    out += [Box("body", (-3.4, w - 9.4, -3.6), (8.6, 9.4, 0.55), patches(1), (10, 0, 3), (1, w, -3)), Box("body", (4.8, w - 10, -2.9), (0.55, 10, 5.8), patches(2), (0, 0, 11), (5, w, 0)),
            Box("body", (-5.3, w - 10.4, 3), (5.3, 10.4, 0.55), patches(3), (-13, 0, -4), (-3, w, 3)), Box("body", (0, w - 10.4, 3), (5.3, 10.4, 0.55), patches(4), (-13, 0, 4), (3, w, 3)), Box("body", (-5.35, w - 9.6, -1.4), (0.55, 9.6, 4.4), patches(5), (0, 0, -11), (-5, w, 0))]
    # the high thick collar
    thick = edged(cloth(RED, 0.4), GOLD, 1, ("top",))
    out += [Box("body", (-4.6, 23.6, 3), (9.2, 4, 1.2), thick, (-12, 0, 0), (0, 23.6, 3)), Box("body", (4.4, 23.8, -1.6), (1, 3, 5), thick, (0, 0, -8), (4.8, 24, 0)), Box("body", (-5.4, 23.8, -1.6), (1, 3, 5), thick, (0, 0, 8), (-4.8, 24, 0))]
    for arm, x, s in ARMS:
        out += [Box(arm, (x - 0.4, 18, -2.4), (4.8, 6.3, 4.8), cloth(SAFFRON, 0.7, 2))] + wide_sleeve(arm, x, 21.6, 15.4, robe, 13, 2.6)
        # gauntlets of polished bronze with a lotus on the back of the wrist
        out += [Box(arm, (x - 0.35, 12.9, -2.35), (4.7, 3.6, 4.7), METAL), Box(arm, (x - 0.6, 12.7, -2.6), (5.2, 0.9, 5.2), SHINE)] + flower(arm, (x + 2, 14.6, -2.7), 2.8, mix(GOLD, SNOW, 0.6), RED, count=6)
    out += [Box("left_arm", (3.6, 23.8, -3.3), (5.4, 1.2, 6.6), patches(1), (0, 0, -6), (4, 24, 0))] + wide_sleeve("left_arm", 4, 24.4, 17.4, patches, 8, 3.3)
    # the bronze ring that holds the mantle
    ring = [(6.3 + math.sin(a) * 1.8, 21.6 + math.cos(a) * 1.8, -4.4) for a in (math.pi * k / 4 for k in range(8))]
    out += [bar("left_arm", a, b, 0.8, SHINE) for a, b in zip(ring, ring[1:] + ring[:1])] + [Box("left_arm", (5.5, 16.4, -5), (1.6, 7.4, 0.4), edged(cloth(RED, 0.9), GOLD, 1), (4, 0, 0))]
    # the long string of beads
    out += beads(necklace([(4, 23.8, -3.2), (3.8, 22.3, -3.6), (3.6, 20.8, -4.3), (3.3, 19.3, -4.4), (2.9, 17.8, -4.3), (2.4, 16.4, -4.2), (1.7, 15.1, -4.2), (0.8, 14.1, -4.2)]), 1.3)
    out += beads([(0, 13, -4.4)], 2, GOLD) + [Box("body", (-0.6, 8.6, -5.1), (1.2, 3.6, 0.9), lobes(cloth(RED, 1.2), 1, 1))]
    # long white eyebrows, a short beard
    white, beard = plain(SNOW, 0.4), strands(SNOW, 1)
    out += [Box("head", (s * 2.9 - 1.1, 28, -4.5), (2.2, 1, 0.7), white) for s in (-1, 1)] + [Box("head", (s * 3.8 - 0.45, 24.4, -4.6), (0.9, 4.4, 0.7), white, (0, 0, s * 5), (s * 3.8, 28.6, -4.3)) for s in (-1, 1)]
    out += [Box("head", (-2.6, 23, -4.7), (5.2, 2.1, 1), beard), Box("head", (-1.4, 21.7, -4.6), (2.8, 1.6, 0.8), beard)]
    return out


GILT, CRIMSON, PALE = (rgb(c) for c in ("#DDA238", "#8E1F2B", "#F4EFE2"))
LIT = plain(rgb("#FFD873"), 0.15)


def gilded(seed=0):
    """Flesh turned to gold, as that of a statue: worn where it stands out, dark in its lines."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return tone(GILT, 1.4 if side == "top" else -2)
        lit = 1.2 if abs(u - w * 0.4) < 1 else 0
        return tone(GILT, lit - (1.6 if int(v) in (4, 8) else 0) + (grain(u, v, seed) - 0.5) * 0.7)
    return paint


def half_gilded(flesh, under):
    """The chest of the head of Shaolin: gold on the right, his robe on the left."""
    def paint(u, v, w, h, side):
        far = {"front": u, "back": w - u, "right": 0, "top": u}.get(side, w)
        if far > 5.4 - v * 0.25:
            return under(u, v, w, h, side)
        if side == "front" and (int(v) == 5 or int(u) == 3 and 2 < v < 10):
            return tone(GILT, -2.2)                       # the lines of his chest
        return flesh(u, v, w, h, side)
    return paint


def wheel_mantle(seed=0):
    """The great mantle: strips of crimson squares set out of line, a golden seed in each."""
    def paint(u, v, w, h, side):
        if side in ("top", "bottom"):
            return tone(CRIMSON, -1)
        strip = (int(u) + seed) // 4
        x, y = (int(u) + seed) % 4, (int(v) + seed + 3 * (strip % 2)) % 6
        if v > h - 1:
            return tone(GOLD, 1)
        if x == 3:
            return tone(CRIMSON, -2.4)
        if y == 5:
            return tone(GOLD, -0.6)
        return tone(GOLD, 0.4) if x == 1 and y == 2 else tone(CRIMSON, 0.9 * (strip % 2))
    return paint


def fan_of_hands(centre, turns, reach):
    """Golden arms that open behind him, their palms to the front. turns: in degrees from above, reach: how far each palm is."""
    out = []
    cx, cy, z = centre
    for i, (angle, far) in enumerate(zip(turns, reach)):
        deep = z + 0.7 * (i % 2)
        add = lambda low, size, paint, glow=False: out.append(Box("body", (cx + low[0], cy + low[1], deep + low[2]), size, paint, (0, 0, -angle), centre, glow))
        gold, thumb = gilded(i), 1 if angle < 0 else -1
        add((-0.95, 3, 0), (1.9, far - 4.4, 1.5), gold)
        add((-1.35, far - 2.6, -0.3), (2.7, 1.1, 2.1), plain(CRIMSON, 0.3))
        add((-1.2, far - 1.6, -0.2), (2.4, 0.5, 1.9), SHINE)
        add((-1.5, far - 1.1, 0), (3, 2.8, 1.2), gold)
        for k, long in enumerate((2, 2.7, 2.9, 2.3)):
            add((-1.5 + k * 0.77, far + 1.6, 0.1), (0.67, long if thumb > 0 else (2.3, 2.9, 2.7, 2)[k], 0.95), plain(tone(GILT, 0.8 * (k % 2)), 0.3))
        add((1.35 if thumb > 0 else -2.15, far - 0.7, 0.1), (0.8, 2.2, 0.95), plain(tone(GILT, -0.4), 0.3))
        add((-0.5, far - 0.2, -0.2), (1, 1, 0.3), LIT, True)
    return out


def halo(x, y, z, r, thick, paint, parts=16, glow=False):
    at = [(x + math.sin(2 * math.pi * k / parts) * r, y + math.cos(2 * math.pi * k / parts) * r, z) for k in range(parts)]
    return [bar("body", a, b, thick, paint, glow) for a, b in zip(at, at[1:] + at[:1])]


def lotus_crown():
    """Golden petals open round his head in two rows, a red stone on the first one."""
    out = [Box("head", (-4.45, 29.8, -4.45), (8.9, 1.1, 8.9), SHINE)]
    for row, (angles, tall, lean, paint) in enumerate((((-112, -67, -22, 22, 67, 112), 3.6, 30, plain(tone(CRIMSON, 0.8), 0.3)), ((0, -45, 45, -90, 90, 135, -135), 3.4, 14, METAL))):
        for angle in angles:
            high = tall + (1.2 if angle == 0 else 0)
            z = -5.2 if angle % 90 else -4.9
            # each one leans out, then goes to its place round the head
            turn, around = product(rotation(0, angle, 0), rotation(-lean, 0, 0)), (0, 30, 0)
            foot = turned(rotation(0, angle, 0), (0, 0, z))
            at = lambda low: (foot[0] + low[0], 30 + low[1], foot[2] + low[2])
            for low, size in (((-1.3, 0, -0.35), (2.6, high * 0.3, 0.7)), ((-1.7, high * 0.3, -0.35), (3.4, high * 0.4, 0.7)), ((-1.1, high * 0.7, -0.35), (2.2, high * 0.2, 0.7)), ((-0.5, high * 0.9, -0.35), (1, high * 0.15, 0.7))):
                out.append(Box("head", at(low), size, paint, turn, (foot[0], 30, foot[2])))
            if row and angle == 0:
                out.append(Box("head", at((-0.7, 1.4, -0.75)), (1.4, 1.4, 0.6), plain(tone(CRIMSON, 2.2), 0.2), turn, (foot[0], 30, foot[2])))
    return out


def leader():
    """The golden arhat: half of him is already a statue, and the hands he strikes with open behind him."""
    white = lambda seed: edged(cloth(PALE, 0.8, seed), GOLD, 1)
    out = monk(cloth(PALE, 0.4), 4.2, eyes="#E09A1E", brow="#F4F1EA")
    out[1].paint, out[2].paint = half_gilded(gilded(1), cloth(PALE, 0.4)), gilded(2)
    out.append(Box("body", (-4.3, 12, -2.3), (8.6, 12.3, 4.6), bare_shoulder(cloth(PALE, 0.7), 6.5, 9.5)))
    out += skirt(13, 0.5, white, 8, 4.8) + [Box(leg, (x, 0, -3.3), (3.9, 1.3, 5.5), SHINE) for leg, x in (("right_leg", -3.95), ("left_leg", 0.05))]
    # the mantle, from the left shoulder to the right hip, and its panels
    out.append(Box("body", (-4.8, 12, -2.85), (9.6, 12.7, 5.7), bare_shoulder(wheel_mantle(), 9, 12)))
    out += [bar("body", (4, 24.7, z), (-4.8, 13, z), 1.2, SHINE) for z in (-3.1, 3.1)]
    w = 13.4
    out += [Box("body", (1.7, w - 10.6, -3.8), (3.6, 10.6, 0.6), wheel_mantle(1), (11, 0, 6), (3, w, -3)), Box("body", (-5.3, w - 10.6, -3.8), (3.6, 10.6, 0.6), wheel_mantle(2), (11, 0, -6), (-3, w, -3)),
            Box("body", (4.9, w - 11, -2.9), (0.6, 11, 5.8), wheel_mantle(2), (0, 0, 13), (5, w, 0)), Box("body", (-5.5, w - 11, -2.9), (0.6, 11, 5.8), wheel_mantle(3), (0, 0, -13), (-5, w, 0)),
            Box("body", (-5.4, w - 12, 3), (5.4, 12, 0.6), wheel_mantle(3), (-14, 0, -4), (-3, w, 3)), Box("body", (0, w - 12, 3), (5.4, 12, 0.6), wheel_mantle(0), (-14, 0, 4), (3, w, 3))]
    # the belt, and the wheel of the law on it
    out += [Box("body", (-5.3, 11.6, -3.5), (10.6, 2.6, 7), edged(plain(CRIMSON, 0.3), GOLD, 0.8, ("top", "bottom")))] + round_plate(0, 12.9, -3.6, 2.7, METAL, 0.8)
    out += halo(0, 12.9, -4.6, 2.2, 0.7, SHINE, 8) + [bar("body", (-math.sin(a) * 2, 12.9 - math.cos(a) * 2, -4.5), (math.sin(a) * 2, 12.9 + math.cos(a) * 2, -4.5), 0.45, SHINE) for a in (0, math.pi / 2)]
    out += [Box("body", (-0.6, 12.3, -5), (1.2, 1.2, 0.6), LIT, glow=True), Box("body", (-1.5, 2.6, -4.7), (3, 8.4, 0.5), lobes(edged(cloth(PALE, 0.8, 5), GOLD, 1, ("start", "end")), 1, 1.5), (6, 0, 0), (0, 11, -4.5))]
    # the left arm keeps its great sleeve, the right one is bare gold with rings
    out += [Box("left_arm", (3.6, 17.6, -2.4), (4.8, 6.7, 4.8), cloth(PALE, 0.7, 2))] + wide_sleeve("left_arm", 4, 21.8, 14, white, 14, 2.7) + wide_sleeve("left_arm", 4, 24.5, 17, wheel_mantle, 11, 3.3)
    out += [Box("left_arm", (3.5, 23.9, -3.4), (5.7, 1.2, 6.8), wheel_mantle(1), (0, 0, -7), (4, 24, 0)), Box("left_arm", (3.65, 12.9, -2.35), (4.7, 3.4, 4.7), METAL), Box("left_arm", (3.4, 12.7, -2.6), (5.2, 0.9, 5.2), SHINE)]
    out += [Box("right_arm", (-8.5, y, -2.5), (5, high, 5), paint) for y, high, paint in ((12.7, 0.9, SHINE), (14, 0.7, SHINE), (15.1, 0.7, SHINE), (20.4, 1.7, plain(CRIMSON, 0.3)), (20.2, 0.5, METAL), (21.9, 0.5, METAL))]
    out += flower("right_arm", (-8.7, 21.2, 0), 2.6, mix(GOLD, SNOW, 0.5), RED, (0, 90, 0), 6)
    # beads as large as a fist
    out += beads(necklace([(4.6, 24.6, 0.8), (4.6, 24.1, -1.9), (4.2, 22.4, -3.9), (3.7, 20.2, -4.4), (2.8, 18.1, -4.6), (1.5, 16.5, -4.8)]), 2.2, tone(BARK, 0.6)) + beads([(0, 15.6, -5)], 2.5, GOLD)
    # behind him: a wheel of light, then the arms
    out += halo(0, 25.4, 5.2, 8.4, 0.9, SHINE, 20) + halo(0, 25.4, 5.1, 7.2, 0.45, LIT, 20, True)
    out += fan_of_hands((0, 20, 5.6), (-26, 26, -54, 54, -84, 84, -114, 114), (15.4, 15.4, 14.6, 14.6, 13.6, 13.6, 12.4, 12.4))
    out += [Box("body", (-2.2, 17.8, 2.9), (4.4, 4.4, 3), METAL, (0, 0, 45))] + halo(0, 20, 7.6, 2.6, 0.8, SHINE, 12) + [Box("body", (-0.9, 19.1, 7), (1.8, 1.8, 1), LIT, (0, 0, 45), glow=True)]
    # the crown, the mark on his brow, his eyebrows and his beard
    white_hair = strands(SNOW, 1)
    out += lotus_crown() + [Box("head", (-0.45, 28.6, -4.2), (0.9, 0.9, 0.35), LIT, glow=True, own=True)]
    for s in (-1, 1):
        out += [Box("head", (s * 2.8 - 1.2, 28, -4.6), (2.4, 0.9, 0.8), white_hair, (0, 0, s * 9)), Box("head", (s * 4.1 - 0.45, 23, -4.6), (0.9, 5.6, 0.7), white_hair, (0, 0, s * 7), (s * 3.9, 28.6, -4.3)),
                Box("head", (s * 1.5 - 1.1, 24.7, -4.8), (2.2, 0.8, 0.9), white_hair, (0, 0, -s * 12))]
    out += [Box("head", (-3.2, 22.6, -4.8), (6.4, 2.2, 1.2), white_hair), Box("head", (-2.3, 20, -5), (4.6, 3, 1.2), strands(SNOW, 2)), Box("head", (-1.5, 17.6, -5.2), (3, 2.8, 1.1), strands(SNOW, 3)), Box("head", (-0.7, 16.2, -5.3), (1.4, 1.8, 0.9), strands(SNOW, 4))]
    return out


OUTFITS = {"disciple": disciple, "expert": expert, "master": master, "leader": leader}
