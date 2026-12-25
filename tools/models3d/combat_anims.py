"""
The movements of the fight, told moment by moment, and their export for the game.

    python tools/models3d/combat_anims.py            writes assets/ctdmod/combat_anim/*.json
    combat_stage.py                                  shows them in Blender

A moment only tells what changes from the one before. The body leads: a moment says how far the chest turns to the left (`turn`) and
leans ahead (`lean`), where the fists are IN FRONT OF THE CHEST, from the middle of the shoulders, and where the blade points for
someone who watches. combat_rig.py finds how the joints of a person get there, and between two moments it is the joints that move:
an arm cannot take a shape that nobody could. Frame: x right, y ahead, z up, pixels.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import combat_rig as rig  # noqa: E402

RATE = 60
FINE = 4                                                            # moments between two frames, to smooth them
SOFT = 0.022                                                        # seconds: how much the corners between two moments are rounded
STEP = 0.22                                                         # height of a step, for its length
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "ctdmod", "combat_anim")

# how a moment is reached from the one before
EASE = {
    "smooth": lambda k: k * k * (3 - 2 * k),
    "in": lambda k: k * k,                                          # gathers speed: into a blow
    "out": lambda k: 1 - (1 - k) ** 3,                              # dies down: after a blow
    "line": lambda k: k,
}
# in a blow the hips go first, then the arm; the wrist lets the blade go last
LEAD, LAG = 1.25, 1.35
# two hands on a handle: how far the left fist is from the right one
HOLD = 2.6

# en garde with a sword: left foot ahead, the blade towards the enemy, the left hand on guard before the chest
SWORD_STANCE = dict(
    turn=-24, lean=5, side=0, nod=0, move=(0, 0, -1.0),
    hand_r=(4.0, 6.0, -5.5), blade=(-0.15, 0.85, 0.5), edge=None, hand_l=(-3.6, 5.6, -4.5), both=0.0,
    foot_r=(3.4, -3.4, 0, -45), foot_l=(-2.4, 3.2, 0, 0))


def move(seconds, ease="smooth", **changes):
    return seconds, ease, changes


def rest(seconds):
    """Back to where the first movement of the weapon starts from."""
    return seconds, "smooth", None


# where a movement may wait, as a number of moments: the blow gathered, before it falls
HOLDS = {"sword/heavy": 2}

COMBOS = {"sword/combo": ["sword/strike_1", "sword/strike_2", "sword/strike_3", "sword/strike_4"]}

# name: (first pose, or the movement it follows; loops; moments). The length of a moment is the time it takes to reach it.
ANIMS = {
    "sword/stance": (SWORD_STANCE, True, [
        move(1.0, lean=6.5, move=(0, 0, -1.3), hand_r=(4.0, 5.9, -5.8), hand_l=(-3.6, 5.5, -4.8)),
        rest(1.0),
    ]),
    # The feet carry the blows. First: the weight goes from the back foot to the front one, as for a batter, and the hips turn with it.
    # From the right shoulder down to the left hip.
    "sword/strike_1": (SWORD_STANCE, False, [
        move(0.17, "smooth", turn=-50, lean=1, move=(1.1, -1.6, -1.3), hand_r=(8.0, 2.8, 3.4), blade=(0.25, -0.35, 0.9), hand_l=(-3.0, 6.6, -2.5),
             foot_l=(-2.4, 3.0, 0.9, 0), foot_r=(3.4, -3.4, 0, -55)),
        move(0.08, "in", turn=-6, lean=8, move=(-0.2, 1.0, -1.7), hand_r=(4.0, 8.0, -0.5), blade=(0.05, 0.85, 0.5), edge=(-0.5, 0.45, -0.75), hand_l=(-5.5, 5.0, -5.0),
             foot_l=(-2.6, 5.0, 0, 5), foot_r=(3.4, -3.4, 0, -35)),
        move(0.07, "line", turn=28, lean=13, move=(-0.9, 2.1, -2.2), hand_r=(0.4, 7.6, -5.6), blade=(-0.62, 0.62, -0.48), edge=(-0.65, -0.1, -0.75), hand_l=(-6.8, 2.6, -6.5),
             foot_r=(3.2, -3.2, 0, -12)),
        move(0.18, "out", turn=37, lean=15, move=(-1.1, 2.4, -2.5), hand_r=(-0.6, 7.2, -6.4), blade=(-0.85, 0.25, -0.46), edge=None, hand_l=(-7.0, 1.8, -7.0)),
        move(0.10, "smooth", turn=35, lean=14, move=(-1.0, 2.2, -2.6), hand_r=(-0.4, 7.2, -6.2)),
        rest(0.38),
    ]),
    # The body uncoils: back up on the other side, and the weight goes back over the right foot.
    "sword/strike_2": ("sword/strike_1", False, [
        move(0.13, "smooth", turn=44, lean=16, move=(-1.2, 2.4, -3.0), hand_r=(-1.2, 6.8, -6.4), blade=(-0.9, 0.05, -0.42), foot_r=(3.2, -3.2, 0, -8)),
        move(0.08, "in", turn=10, lean=9, move=(-0.2, 1.2, -2.0), hand_r=(2.8, 8.2, -3.4), blade=(-0.15, 0.98, -0.1), edge=(0.75, 0.1, 0.65), hand_l=(-6.0, 4.0, -5.5),
             foot_r=(3.6, -4.0, 0, -35)),
        move(0.07, "line", turn=-24, lean=3, move=(0.9, -0.6, -1.3), hand_r=(6.4, 7.0, 1.4), blade=(0.55, 0.55, 0.62), edge=(0.6, -0.1, 0.75), hand_l=(-4.5, 5.6, -4.0),
             foot_r=(3.8, -4.4, 0, -55)),
        move(0.18, "out", turn=-36, lean=0, move=(1.2, -1.3, -1.2), hand_r=(7.4, 5.6, 3.0), blade=(0.62, 0.1, 0.78), edge=None, hand_l=(-4.0, 6.0, -3.5), foot_l=(-2.4, 4.4, 0, -8)),
        move(0.09, "smooth", turn=-35, lean=1, move=(1.1, -1.2, -1.4), hand_r=(7.4, 5.6, 2.6)),
        rest(0.38),
    ]),
    # The whole body turns with the blade, flat, and takes the right leg along: it passes in front.
    "sword/strike_3": ("sword/strike_2", False, [
        move(0.15, "smooth", turn=-56, lean=5, move=(1.0, -1.2, -2.2), hand_r=(8.6, 3.2, -1.0), blade=(0.85, -0.45, 0.2), hand_l=(-2.6, 6.6, -3.0), foot_l=(-2.4, 4.2, 0, 10)),
        move(0.09, "in", turn=-4, lean=9, move=(-0.8, 2.0, -1.8), hand_r=(4.4, 8.4, -1.6), blade=(0.25, 0.97, 0.02), edge=(-0.97, 0.2, 0), hand_l=(-5.8, 4.4, -4.8),
             foot_l=(-2.4, 4.0, 0, 25), foot_r=(3.4, -1.6, 1.4, -20)),
        move(0.08, "line", turn=38, lean=9, move=(-0.9, 3.2, -1.9), hand_r=(0.8, 8.4, -2.2), blade=(-0.85, 0.52, -0.02), edge=(-0.52, -0.85, 0), hand_l=(-7.0, 2.2, -6.0),
             foot_l=(-2.4, 3.0, 0, 40), foot_r=(2.6, 4.6, 1.0, 5)),
        move(0.20, "out", turn=50, lean=9, move=(-0.4, 3.0, -2.4), hand_r=(-0.4, 7.9, -2.4), blade=(-0.99, 0.05, 0.02), edge=None, hand_l=(-7.2, 1.4, -6.4),
             foot_l=(-2.6, 0.6, 0, 45), foot_r=(2.2, 6.4, 0, 8)),
        move(0.08, "smooth", turn=48, lean=9, move=(-0.4, 2.9, -2.6), hand_r=(-0.2, 7.9, -2.6)),
        rest(0.44),
    ]),
    # Gathers over the back leg, the blade by the hip, then all of it goes into a long lunge of the right leg.
    "sword/strike_4": ("sword/strike_3", False, [
        move(0.14, "smooth", turn=8, lean=6, move=(-0.6, 0.6, -2.0), hand_r=(3.0, 6.4, -4.0), blade=(-0.4, 0.75, 0.5), hand_l=(-5.0, 5.2, -4.0),
             foot_l=(-2.8, -2.4, 0, 40), foot_r=(2.2, 4.6, 0, 0)),
        move(0.14, "smooth", turn=-34, lean=4, move=(-0.9, -1.4, -2.6), hand_r=(6.6, 3.4, -5.4), blade=(-0.05, 0.99, 0.08), hand_l=(-2.6, 7.4, -1.8),
             foot_l=(-2.8, -3.6, 0, 35), foot_r=(2.2, 3.4, 0.8, 0)),
        move(0.08, "in", turn=2, lean=10, move=(-0.2, 2.6, -2.4), hand_r=(4.6, 8.0, -2.0), blade=(0, 1, 0.03), hand_l=(-5.6, 5.0, -4.0), foot_r=(2.0, 8.4, 0.6, 0)),
        move(0.10, "out", turn=32, lean=13, move=(0, 4.0, -3.6), hand_r=(3.4, 10.0, -0.6), hand_l=(-7.4, 0.6, -5.0), foot_r=(2.0, 9.6, 0, 0)),
        move(0.24, "line", move=(0, 4.1, -3.8)),
        rest(0.50),
    ]),
    # both hands, from above the head: made to break a guard
    "sword/heavy": (SWORD_STANCE, False, [
        move(0.34, "smooth", turn=-14, lean=-9, nod=4, move=(0.8, -2.2, -0.9), hand_r=(1.6, 5.2, 7.6), blade=(0.05, -0.55, 0.84), both=1.0, foot_l=(-2.2, 1.8, 2.2, 0)),
        move(0.10, "smooth", lean=-12, move=(0.8, -2.5, -1.1), hand_r=(1.6, 4.8, 7.9), blade=(0.05, -0.68, 0.73)),
        move(0.09, "in", turn=-8, lean=10, nod=0, move=(0, 2.0, -1.8), hand_r=(1.4, 8.4, 1.6), blade=(0, 0.8, 0.6), edge=(0, 0.6, -0.8), foot_l=(-2.2, 6.4, 0, 0)),
        move(0.06, "line", turn=-4, lean=22, nod=-4, move=(0, 3.0, -3.0), hand_r=(1.2, 7.6, -5.6), blade=(0, 0.95, -0.3), edge=(0, -0.3, -0.95)),
        move(0.22, "out", turn=-2, lean=24, move=(0, 3.2, -3.4), hand_r=(1.2, 7.0, -6.6), blade=(0, 0.92, -0.38), edge=None),
        rest(0.46),
    ]),
    # the blade across the chest, the left hand behind it
    "sword/guard": (SWORD_STANCE, False, [
        move(0.12, "out", turn=-18, lean=3, move=(0, -0.6, -1.4), hand_r=(3.4, 6.6, -5.0), blade=(-0.55, 0.25, 0.8), hand_l=(-2.6, 7.2, -0.5)),
        move(0.40, "smooth", move=(0, -0.7, -1.6)),
    ]),
    # beats the blow away to the left, sharp, then holds an instant
    "sword/deflect_1": ("sword/guard", False, [
        move(0.05, "in", turn=2, lean=6, move=(-0.2, 0.6, -1.5), hand_r=(2.4, 8.2, -2.6), blade=(-0.35, 0.55, 0.76), hand_l=(-5.0, 5.4, -4.0)),
        move(0.05, "line", turn=14, lean=7, move=(-0.4, 0.9, -1.6), hand_r=(1.2, 8.4, -2.0), blade=(-0.68, 0.45, 0.6), hand_l=(-6.0, 4.6, -4.8)),
        move(0.14, "out", turn=18, hand_r=(0.8, 8.2, -2.2), blade=(-0.76, 0.38, 0.55)),
        rest(0.26),
    ]),
    # the same to the right, for the blow that comes after
    "sword/deflect_2": ("sword/guard", False, [
        move(0.05, "in", turn=-28, lean=3, move=(0.3, 0.2, -1.4), hand_r=(4.6, 7.6, -2.8), blade=(0.0, 0.5, 0.88), hand_l=(-3.6, 6.4, -3.0)),
        move(0.05, "line", turn=-40, lean=2, move=(0.7, 0.2, -1.5), hand_r=(6.4, 6.8, -1.6), blade=(0.42, 0.42, 0.8), hand_l=(-3.6, 6.2, -3.4)),
        move(0.14, "out", turn=-44, hand_r=(6.9, 6.4, -1.5), blade=(0.52, 0.34, 0.78)),
        rest(0.26),
    ]),
    # the blow is stopped, but it pushes the blade and the body back
    "sword/guard_hit": ("sword/guard", False, [
        move(0.05, "in", turn=-24, lean=-4, move=(0.3, -1.9, -1.9), hand_r=(3.6, 4.6, -4.4), blade=(-0.5, 0.05, 0.86), hand_l=(-2.6, 5.4, -0.6), foot_r=(3.4, -4.4, 0, -45)),
        move(0.09, "out", lean=-5, move=(0.3, -2.1, -2.0)),
        move(0.18, "smooth", turn=-18, lean=3, move=(0, -0.7, -1.6), hand_r=(3.4, 6.6, -5.0), blade=(-0.55, 0.25, 0.8), hand_l=(-2.6, 7.2, -0.5), foot_r=(3.4, -3.4, 0, -45)),
        move(0.10, "smooth", move=(0, -0.7, -1.6)),
    ]),
    # no strength left: bent over, the blade hanging, the breath short
    "sword/broken": (SWORD_STANCE, False, [
        move(0.14, "out", turn=-10, lean=-10, nod=8, move=(0.4, -2.0, -1.6), hand_r=(7.4, 3.0, -7.0), blade=(0.45, 0.5, -0.74), hand_l=(-6.6, 3.2, -7.0), foot_r=(3.6, -4.8, 0, -45)),
        move(0.26, "smooth", turn=-16, lean=26, nod=-18, move=(0, -0.6, -4.0), hand_r=(5.4, 4.4, -8.0), blade=(0.12, 0.62, -0.78), hand_l=(-4.4, 5.2, -7.6)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
    ]),
    # a long low step, the blade kept between the enemy and the body: the leg on the side of the move opens, the other one pushes
    "sword/dodge_front": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-30, lean=24, move=(0, 2.0, -3.6), hand_r=(4.6, 5.4, -5.6), blade=(-0.4, 0.55, 0.73), foot_l=(-2.4, 6.4, 0, 0), foot_r=(3.0, -5.2, 0.6, -30)),
        move(0.16, "smooth", lean=20, move=(0, 1.6, -3.0), foot_r=(3.0, -3.4, 0, -40), foot_l=(-2.4, 4.6, 0, 0)),
        rest(0.24),
    ]),
    "sword/dodge_back": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-30, lean=14, move=(0.2, -2.2, -3.4), hand_r=(4.2, 6.8, -4.6), blade=(-0.35, 0.65, 0.67), foot_r=(3.4, -6.8, 0, -45), foot_l=(-2.2, 4.2, 0.6, 0)),
        move(0.16, "smooth", lean=11, move=(0.1, -1.4, -2.6), foot_l=(-2.4, 2.6, 0, 0), foot_r=(3.4, -4.6, 0, -45)),
        rest(0.24),
    ]),
    "sword/dodge_right": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-34, lean=12, side=16, move=(2.4, -0.4, -3.4), hand_r=(4.8, 5.8, -5.0), blade=(-0.45, 0.5, 0.74), foot_r=(7.4, -2.6, 0, -50), foot_l=(-2.8, 2.8, 0.6, -10)),
        move(0.16, "smooth", side=9, move=(1.3, -0.4, -2.6), foot_r=(5.0, -3.0, 0, -45), foot_l=(-2.4, 3.0, 0, 0)),
        rest(0.24),
    ]),
    "sword/dodge_left": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-10, lean=12, side=-16, move=(-2.4, 0.4, -3.4), hand_r=(3.6, 6.4, -5.0), blade=(-0.3, 0.6, 0.74), foot_l=(-7.0, 3.0, 0, 15), foot_r=(3.4, -2.4, 0.6, -30)),
        move(0.16, "smooth", turn=-18, side=-9, move=(-1.3, 0.2, -2.6), foot_l=(-4.6, 3.2, 0, 5), foot_r=(3.4, -3.2, 0, -40)),
        rest(0.24),
    ]),
}


def chained(names):
    """Blows that follow each other as in the game: each one starts before the one before goes back to rest."""
    out = []
    for name in names:
        end = moments(name)[-2][0] if name != names[-1] else moments(name)[-1][0]
        out += frames(name)[:round(end * RATE) + 1]
    return out


def in_chest(pose, way):
    return rig.unit(rig.turn(rig.conj(rig.trunk(pose)[1]), way))


def right_hand(p):
    return rig.sub(p["hand_r"], (rig.SHOULDER_X, 0, 0))


def left_hand(x, y, z):
    """The left arm is a right one in a mirror."""
    return -x - rig.SHOULDER_X, y, z


def bent(p, before=None):
    """The same moment with the joints of its arms."""
    out = dict(p)
    out["angles_r"] = rig.fit(right_hand(p), in_chest(p, p["blade"]), in_chest(p, p["edge"]) if p["edge"] else None, before and before["angles_r"])
    out["angles_l"] = rig.fit(left_hand(*p["hand_l"]), start=before and before["angles_l"])
    out["arm_r"], out["fore_r"], out["weapon"] = rig.joints(out["angles_r"])
    out["arm_l"], out["fore_l"], _ = rig.joints(out["angles_l"])
    return out


KNOWN = {}


def moments(name):
    """The whole pose at each moment, with its time and how it is reached."""
    if name in KNOWN:
        return KNOWN[name]
    first, _, steps = ANIMS[name]
    stance = KNOWN.setdefault("stance of " + name.split("/")[0], None) or bent(ANIMS[name.split("/")[0] + "/stance"][0])
    KNOWN["stance of " + name.split("/")[0]] = stance
    pose = stance if isinstance(first, dict) else (moments(first)[-1] if first.endswith("guard") else moments(first)[-2])[2]
    time, out = 0.0, [(0.0, "line", pose)]
    for seconds, ease, changes in steps:
        pose = stance if changes is None else bent({**pose, **({"both": 0.0} if "both" not in changes and "hand_l" in changes else {}), **changes}, pose)
        time += seconds
        out.append((time, ease, pose))
    KNOWN[name] = out
    return out


def between(a, b, ease, k):
    """From a moment to the next: the joints turn, each in its time."""
    blow = ease in ("in", "line")
    arm, body, wrist = EASE[ease](k), EASE[ease](min(1, k * LEAD) if blow else k), EASE[ease](k ** LAG if blow else k)
    out = {}
    for key in ("turn", "lean", "side", "nod", "both"):
        out[key] = a[key] + (b[key] - a[key]) * body
    out["move"] = rig.lerp(a["move"], b["move"], body)
    for key in ("foot_r", "foot_l"):                                # a foot that goes somewhere leaves the ground
        far = rig.length(rig.sub(b[key][:2], a[key][:2]))
        x, y, z, yaw = rig.lerp(a[key], b[key], body)
        out[key] = x, y, z + (STEP * far * 4 * body * (1 - body) if far > 1.2 else 0), yaw
    for key in ("arm_r", "fore_r", "arm_l", "fore_l"):
        out[key] = rig.slerp(a[key], b[key], arm)
    out["weapon"] = rig.slerp(a["weapon"], b["weapon"], wrist)
    out["angles_l"] = tuple(x + (y - x) * arm for x, y in zip(a["angles_l"], b["angles_l"]))
    return out


def pose_at(keys, time):
    for (t0, _, a), (t1, ease, b) in zip(keys, keys[1:]):
        if time <= t1 + 1e-6:
            return between(a, b, ease, min(1, (time - t0) / (t1 - t0)))
    return between(keys[-1][2], keys[-1][2], "line", 1)


def on_handle(p, before):
    """The left hand joins the right one on the handle, as far as `both` tells."""
    hand = rig.add(rig.reach(p["arm_r"], p["fore_r"]), (rig.SHOULDER_X, 0, 0))
    blade = rig.turn(rig.qmul(rig.qmul(p["arm_r"], p["fore_r"]), p["weapon"]), (0, 0, 1))
    angles = rig.fit(left_hand(*rig.sub(hand, rig.mul(blade, HOLD))), start=before, fine=before is not None)
    arm, fore, _ = rig.joints(angles)
    return {**p, "arm_l": rig.slerp(p["arm_l"], arm, p["both"]), "fore_l": rig.slerp(p["fore_l"], fore, p["both"])}, angles


def blended(poses, weights):
    """The mean of some poses."""
    out, total = {}, sum(weights)
    for key, first in poses[0].items():
        if key in ("arm_r", "fore_r", "arm_l", "fore_l", "weapon"):
            out[key] = rig.unit(tuple(sum(w * p[key][i] * (1 if rig.dot(p[key], first) >= 0 else -1) for p, w in zip(poses, weights)) for i in range(4)))
        elif isinstance(first, tuple):
            out[key] = tuple(sum(w * p[key][i] for p, w in zip(poses, weights)) / total for i in range(len(first)))
        else:
            out[key] = sum(w * p[key] for p, w in zip(poses, weights)) / total
    return out


def softened(keys):
    """The poses of all the frames, without the jolts that a body has no strength for: speeds never change at once."""
    count = round(keys[-1][0] * RATE) * FINE
    fine = [pose_at(keys, i / RATE / FINE) for i in range(count + 1)]
    wide = round(3 * SOFT * RATE * FINE)
    out = []
    for i in range(0, count + 1, FINE):
        near = min(wide, i, count - i)                              # the ends stay where they are: another movement starts there
        around = range(i - near, i + near + 1)
        out.append(blended([fine[n] for n in around], [math.exp(-0.5 * ((n - i) / RATE / FINE / SOFT) ** 2) for n in around]))
    return out


def frames(name):
    """Each frame: the rotation of each bone in its parent, and the shift of the hips."""
    out, held = [], None
    for pose in softened(moments(name)):
        if pose["both"] > 0:
            pose, held = on_handle(pose, held)
        out.append(rig.solve(pose))
    return out


def to_game(q):
    """In a model of the game x goes to the left, y down and z back."""
    return [round(q[1] * -1, 4), round(q[3] * -1, 4), round(q[2] * -1, 4), round(q[0], 4)]


def cut(name):
    """When the blade cuts, for its trail: from the start of the blow to the end of what follows it."""
    steps = moments(name)
    blow = next((i for i, (_, ease, _) in enumerate(steps) if ease == "in"), None)
    if blow is None or not any(k in name for k in ("strike", "heavy")):
        return 0, 0
    return steps[blow - 1][0], steps[blow + 1][0]


def export():
    for name in ANIMS:
        path = os.path.join(OUT, name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        poses = frames(name)
        bones, last = {}, {}
        for bone in rig.BONES:
            row = []
            for rotations, _ in poses:
                q = rotations[bone]
                if bone in last and rig.dot(q, last[bone]) < 0:     # the same rotation, on the same side as before
                    q = rig.mul(q, -1)
                last[bone] = q
                row.append(to_game(q))
            bones[bone] = row
        data = {"rate": RATE, "loop": ANIMS[name][1], "cut_from": round(cut(name)[0], 3), "cut_to": round(cut(name)[1], 3), "rest": round(moments(name)[-2][0], 3),
                "hold": round(moments(name)[HOLDS[name]][0] if name in HOLDS else cut(name)[0], 3),
                "hips": [[round(-m[0], 3), round(-m[2], 3), round(-m[1], 3)] for _, m in poses], "bones": bones}
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, separators=(",", ":"))
        print(name, len(poses), "frames")


if __name__ == "__main__":
    export()
