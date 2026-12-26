"""
A weapon in each hand. The left arm is a right one in a mirror; what it holds is told by `blade_l` and `edge_l`, as `blade` and `edge`
for the right one, and `reverse_l` when the blade comes out of the fist on the side of the little finger. See combat_anims.py.
"""
import math

import combat_rig as rig

HANDS = "rl"
FLIP = rig.about((1, 0, 0), 180)
# under this share of its way, what a blade does aside of itself is no cut: its point goes in
SLIT = 0.5


def mirror(way):
    return -way[0], way[1], way[2]


def is_paired(p):
    return p.get("blade_l") is not None


def left_way(p, way):
    """A direction told for the left hand, for the right arm in the mirror that stands for it."""
    way = mirror(way)
    return rig.mul(way, -1) if p.get("reverse_l") else way


def left_weapon(p, weapon):
    return rig.qmul(weapon, FLIP) if p.get("reverse_l") else weapon


def held(p, hand, cuts_at):
    """The blade and its edge for someone who watches the body as if it did not turn as one piece, and a point of the blade that cuts."""
    chest = rig.trunk(p)[1]
    arm, fore, weapon, side = (p["arm_r"], p["fore_r"], p["weapon"], 1) if hand == "r" else (*(rig.mirrored(p[k]) for k in ("arm_l", "fore_l", "weapon_l")), -1)
    fist = rig.reach(p["arm_r"], p["fore_r"]) if hand == "r" else mirror(rig.reach(p["arm_l"], p["fore_l"]))
    turned = rig.qmul(chest, rig.qmul(rig.qmul(arm, fore), weapon))
    blade = rig.turn(turned, (0, 0, 1))
    at = rig.add(p["move"], rig.turn(chest, rig.add((side * rig.SHOULDER_X, 0, rig.SHOULDER - rig.WAIST), fist)))
    return blade, rig.turn(turned, (0, 1, 0)), rig.add(at, rig.mul(blade, cuts_at))


def edge_turns(poses, windows, hand, kept, rate, soft, cuts_at):
    """
    How far the handle turns in a fist at each frame, in degrees, for its blade to cut and not to slap in all its blows, one after the other.
    Both edges are the same: half a turn is none.
    """
    told, last = [], 0.0
    for start, end in windows:
        ways, aside, whole = [], 0.0, 0.0
        for i in range(max(1, start), min(end, len(poses) - 2) + 1):
            blade, edge, _ = held(poses[i], hand, cuts_at)
            gone = rig.sub(held(poses[i + 1], hand, cuts_at)[2], held(poses[i - 1], hand, cuts_at)[2])
            way = rig.square(gone, blade)
            aside, whole = aside + rig.length(way), whole + rig.length(gone)
            angle = 2 * math.atan2(rig.dot(rig.cross(edge, way), blade), rig.dot(edge, way))
            ways.append((rig.length(way) ** 2 * math.cos(angle), rig.length(way) ** 2 * math.sin(angle)))
        if not ways or aside < SLIT * whole:
            continue
        turns = []
        for i in range(len(ways)):
            weights = [math.exp(-0.5 * ((n - i) / rate / soft) ** 2) for n in range(len(ways))]
            angle = math.degrees(math.atan2(sum(w * y for w, (_, y) in zip(weights, ways)), sum(w * x for w, (x, _) in zip(weights, ways)))) / 2
            last = angle + 180 * round((last - angle) / 180)
            turns.append(last)
        told.append((max(1, start), turns))
    if not told:
        return [0.0] * len(poses)
    out = []
    for i in range(len(poses)):
        before = [(s, t) for s, t in told if s <= i]
        after = [(s, t) for s, t in told if s > i]
        if not before:
            out.append(told[0][1][0])
        elif i < before[-1][0] + len(before[-1][1]):
            out.append(before[-1][1][i - before[-1][0]])
        else:
            begin, value = before[-1][0] + len(before[-1][1]), before[-1][1][-1]
            to, far = (after[0][1][0], (i - begin) / (after[0][0] - begin)) if after else (180 * round(value / 180), max(0, i - kept) / max(1, len(poses) - 1 - kept))
            far = min(1, far)
            out.append(value + (to - value) * far * far * (3 - 2 * far))
    return out


def turned(p, right, left):
    """The same moment, the handles turned so far in the fists."""
    return {**p, "weapon": rig.qmul(p["weapon"], rig.about((0, 0, 1), right)), "weapon_l": rig.qmul(p["weapon_l"], rig.about((0, 0, 1), -left))}
