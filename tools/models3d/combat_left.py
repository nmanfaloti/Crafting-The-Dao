"""
A weapon held in the left hand, and the string of a bow. The rig only knows of a right hand that holds and of a left one that helps: a movement
for the left hand is told as it is seen, then made in a mirror, and turned back when it is written.
"""
import combat_rig as rig

SIDES = (("arm_r", "arm_l"), ("fore_r", "fore_l"), ("thigh_r", "thigh_l"), ("shin_r", "shin_l"))
# how many pixels behind the grip the string is, for each tenth of its whole pull: those of PlainBow.java, in the hand of a player
STRING = (3.10, 6.08, 7.67, 9.12, 10.50, 11.82, 13.09, 14.31, 15.48, 16.61, 17.68)
# a hand this near to the string holds it
HOLDS = 0.97


def back(pull):
    """Pixels behind the grip for a part of the whole pull, 0 to 1."""
    at = max(0.0, min(1.0, pull)) * 10
    i = min(9, int(at))
    return STRING[i] + (STRING[i + 1] - STRING[i]) * (at - i)


def part(pixels):
    """The other way round."""
    i = next((i for i in range(10) if pixels <= STRING[i + 1]), 9)
    return max(0.0, min(1.0, (i + (pixels - STRING[i]) / (STRING[i + 1] - STRING[i])) / 10))


def mirror(changes):
    """The same moment in a mirror. `hand_l`: the fist of the bow; `hand_r`: the one of the string, that lets it go when it is told of."""
    out = {}
    for key, value in changes.items():
        if key in ("turn", "side", "spin"):
            out[key] = -value
        elif key in ("move", "blade", "edge") and value:
            out[key] = (-value[0], *value[1:])
        elif key in ("hand_r", "hand_l"):
            out["hand_l" if key == "hand_r" else "hand_r"] = (-value[0], *value[1:])
        elif key in ("foot_r", "foot_l"):
            out["foot_l" if key == "foot_r" else "foot_r"] = (-value[0], value[1], value[2], -value[3])
        else:
            out[key] = value
    return out


def mirrored(anims):
    return {name: (mirror(first) if isinstance(first, dict) else first, loops, [(seconds, ease, changes and mirror(changes)) for seconds, ease, changes in steps])
            for name, (first, loops, steps) in anims.items()}


def turned_back(solved):
    """From the mirror to the body as it is: see rig.solve."""
    bones, move = solved
    out = {bone: rig.mirrored(q) for bone, q in bones.items()}
    for right, left in SIDES:
        out[right], out[left] = out[left], out[right]
    return out, (-move[0], *move[1:])


def string(pose):
    """How far the string is pulled by the hand that holds it, 0 to 1, or -1."""
    if pose["both"] < HOLDS or not pose["pull"]:
        return -1.0
    held = rig.qmul(rig.qmul(pose["arm_r"], pose["fore_r"]), pose["weapon"])
    hand = rig.add(rig.reach(pose["arm_r"], pose["fore_r"]), (rig.SHOULDER_X, 0, 0))
    other = rig.reach(pose["arm_l"], pose["fore_l"])
    gap = rig.sub((-other[0] - rig.SHOULDER_X, other[1], other[2]), hand)
    return part(-rig.dot(gap, rig.turn(held, (0, 1, 0))))


def let_go(pulls, shots, rate):
    """No arrow on the string from the instant it leaves, until a hand comes back to it."""
    out = list(pulls)
    for shot in shots:
        gone = i = round(shot * rate) + 1
        while i < len(out) and pulls[i] >= 0 and (i <= gone + 1 or pulls[i] <= pulls[i - 1]):
            out[i] = -1.0
            i += 1
    return out
