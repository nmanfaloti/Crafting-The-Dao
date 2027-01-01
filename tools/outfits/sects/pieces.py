"""Whose each box of an outfit is: one of the four pieces that are worn, or the one who wears them."""
import math

from tailor import PIVOTS

PERSON, HEAD, CHEST, LEGS, FEET = PIECES = ("person", "head", "chest", "legs", "feet")
# the boxes of the bare body, that the game draws by itself from a skin
BARE = {"head": ((-4, 24, -4), (8, 8, 8)), "body": ((-4, 12, -2), (8, 12, 4)), "right_arm": ((-8, 12, -2), (4, 12, 4)), "left_arm": ((4, 12, -2), (4, 12, 4)),
        "right_leg": ((-3.9, 0, -2), (4, 12, 4)), "left_leg": ((-0.1, 0, -2), (4, 12, 4))}
# what is tied under this height belongs to the lower piece
WAIST = 15.6
# shoes and what is wound around the calves stay under this
CALF = 7.2
# a knot on top of the head starts above this: pins and crowns need it
KNOT = 31.2
KNOT_SIZE = 5.7
# a ring on loose hair or the end of a ribbon on it: no higher than this
RING = 2.1
# what is painted on the face stands out less than this
DRAWN = 0.25
# those who wear nothing on their head: what is on it is their own
BARE_HEADED = ("shaolin_disciple", "shaolin_expert", "shaolin_master", "peng_expert", "peng_master")
# what is sewn on a cape goes with it, however low it hangs: from how far behind, and from how high
ON_CAPES = {"taoistes_master": (4.7, 0), "namgung_master": (5, 0), "peng_master": (6, 0), "demon_celeste_reaper": (2.9, 11),
            "peng_leader": (4.6, 0), "shaolin_leader": (4.2, 0), "mont_hua_leader": (4.4, 0), "wudang_leader": (5.5, 0), "dongying_leader": (6, 0), "demon_celeste_leader": (7, 0),
            "assassin_primordial": (3.9, 0), "assassin_immortal": (7.2, 0), **{f"beast_{rank}": (3.5, 0) for rank in ("earthly", "heavenly", "divine", "immortal", "primordial")}}
# a cape that hangs from the neck and moves as those of the game, instead of going with the legs: how far behind it starts, in pixels
CAPES = {"assassin_primordial": 4, "war_heavenly": 4, "war_divine": 4.5, "war_immortal": 3.9, "war_night": 4.4, "war_dawn": 4.4,
         **{f"assassin_{rank}": 3.9 for rank in ("earthly", "heavenly", "divine", "immortal")}, **{f"beast_{rank}": 3.6 for rank in ("earthly", "heavenly", "divine", "immortal", "primordial")}}


def is_hair(paint, seen=None):
    """Whether locks of hair are somewhere in how it is painted."""
    seen = set() if seen is None else seen
    if id(paint) in seen:
        return False
    seen.add(id(paint))
    if isinstance(paint, (tuple, list)):
        return any(is_hair(p, seen) for p in paint)
    if isinstance(paint, dict):
        return any(is_hair(p, seen) for p in paint.values())
    if not callable(paint):
        return False
    return paint.__qualname__.startswith("strands.") or any(is_hair(c.cell_contents, seen) for c in paint.__closure__ or ())


def is_bare(box):
    return box.turn is None and (tuple(box.low), tuple(box.size)) == BARE[box.part]


def extent(box, axis):
    at = [c[axis] for _, corners, _ in box.faces() for c in corners]
    return min(at), max(at)


def piece(box, outfit):
    """@param outfit: its name, sect and rank, for what is special to one of them"""
    if box.own:
        return PERSON
    if box.piece:
        return box.piece
    low, high = extent(box, 1)
    front, back = extent(box, 2)
    if is_hair(box.paint):
        knot = box.part == "head" and low > KNOT and box.turn is None and max(box.size) <= KNOT_SIZE
        return HEAD if knot and outfit not in BARE_HEADED else PERSON
    if box.part == "head":
        on_hair = high < 27.5 and front > 2.6 and box.size[1] <= RING
        return PERSON if on_hair or back - front < DRAWN or outfit in BARE_HEADED else HEAD
    if box.part.endswith("arm"):
        return CHEST
    if box.part == "body":
        behind, above = ON_CAPES.get(outfit, (math.inf, 0))
        return LEGS if high <= WAIST and not (front > behind and high > above) else CHEST
    return FEET if high <= CALF else LEGS


assert set(BARE) == set(PIVOTS)
