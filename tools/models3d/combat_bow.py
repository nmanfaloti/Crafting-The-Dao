"""
The bow, and the drawn moon, a style of it. Told as in combat_anims.py, but as it is seen: the bow is in the LEFT fist (`hand_l`, `blade` goes up its
upper limb, `edge` is where it shoots) and the right hand draws the string (`both`, `pull`). combat_left.py makes the rig understand it.
What is not told here comes from the weapon in BASES: see combat_inherit.py.
"""
import math

import combat_rig as rig
from combat_left import back, mirrored
from combat_moments import move, rest

PLAIN = "bow"
STYLE = "bow/moon"


def held(turn=-80, lean=4, side=0, fist=(4.5, 10.6, 2.0), pitch=0, yaw=0, cant=14, pull=None, **more):
    """
    A chest and the bow it aims. `fist`: where the bow is held, from the middle of the shoulders, x right, y ahead, z up, whatever way the chest
    turns; `pitch` up and `yaw` to the right: where it shoots; `cant`: how far its top leans to the left; `pull`: of the string, 0 to 1.
    """
    chest = rig.conj(rig.euler(lean, side, turn))
    p, w, c = (math.radians(a) for a in (pitch, yaw, cant))
    aim = (math.sin(w) * math.cos(p), math.cos(w) * math.cos(p), math.sin(p))
    up = (-math.sin(w) * math.sin(p), -math.cos(w) * math.sin(p), math.cos(p))
    blade = rig.sub(rig.mul(up, math.cos(c)), rig.mul(rig.cross(aim, up), math.sin(c)))
    out = dict(turn=turn, lean=lean, side=side, hand_l=rig.turn(chest, fist), blade=blade, edge=aim)
    if pull is not None:
        out |= dict(both=1.0, pull=back(pull))
    return out | more


def loose(hand=(9.4, -3.4, 2.0)):
    """The hand that has just let the string go flies back."""
    return dict(both=0.0, hand_r=hand)


# the same arm at its full length, a moment held
FLUNG = (14.0, -1.6, 3.8)
FEET = dict(foot_r=(3.2, -4.6, 0, -70), foot_l=(-1.6, 4.6, 0, -10))
# en garde: side on, an arrow already on the string, the bow low ahead
STANCE = dict(held(-58, 8, 0, (-0.6, 9.4, -6.0), pitch=-34, cant=30, pull=0.2), nod=0, move=(0, -0.4, -2.2), hand_r=(3.6, 5.0, -5.0), seen=0.0, exact=True, apart=0.0, **FEET)
# low on the back leg, the other one stretched out ahead, the bow lying as a moon on the horizon
LOW = dict(held(-76, 12, 4, (0.6, 9.2, -5.0), pitch=-16, cant=62, pull=0.2), nod=0, move=(0.8, -3.0, -5.0), hand_r=(3.6, 5.0, -5.0), seen=0.0, exact=True, apart=0.0,
           foot_r=(3.6, -5.4, 0, -80), foot_l=(-1.4, 7.4, 0, -5))
ACROSS = dict(held(-34, 4, 0, (-1.4, 8.6, -2.6), pitch=0, cant=-52), both=1.0, pull=0.0, apart=6.0, move=(0, -0.8, -2.2))
UP = dict(foot_r=(2.8, -4.0, 5.0, -30), foot_l=(-2.0, 3.6, 8.0, 0))
FALLS = dict(foot_r=(2.6, -2.0, 7.0, -30), foot_l=(-2.0, 4.0, 9.0, 0))

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(1.0, lean=9.5, move=(0, -0.4, -2.6)), rest(1.0)]),
    # 1 a quick one: a lunge under it, half drawn, a blink of silence, and the arm that let go stays flung out behind
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.11, "smooth", **held(-70, -6, 6, (3.0, 8.8, 1.6), pitch=8, cant=16, pull=0.25), move=(0.6, -2.6, -3.4), foot_l=(-1.8, 5.0, 2.4, -5), foot_r=(3.6, -6.4, 0, -80)),
        move(0.12, "in", **held(-86, 8, 0, (4.6, 10.8, 1.8), cant=16, pull=0.78), move=(0, 0.6, -5.8), foot_l=(-2.2, 10.4, 0, -5), foot_r=(3.8, -7.4, 0, -80)),
        move(0.07, "smooth", lean=6, move=(0, 0.2, -6.2)),
        move(0.05, "out", **held(-102, 16, -4, (3.6, 11.8, 1.2), pitch=-4, cant=36), **loose(FLUNG), move=(0, 1.8, -6.8), foot_l=(-2.2, 10.8, 0, -5), foot_r=(3.8, -8.4, 0, -85)),
        move(0.36, "smooth", **held(-103, 17, -4, (3.2, 11.6, 0.4), pitch=-8, cant=44), **loose((13.8, -2.4, 3.0)), move=(0, 1.8, -7.0)),
        rest(0.42)]),
    # 2 a long step aside down to the ground, the chest lying out of the way, and the arrow leaves while it slides
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.13, "smooth", **held(-66, 14, 16, (3.0, 9.2, -2.0), pitch=-6, cant=34, pull=0.22), move=(3.6, 0, -5.0), foot_r=(9.6, -4.0, 0, -80), foot_l=(-2.6, 5.4, 1.0, 5)),
        move(0.14, "in", **held(-86, 10, 32, (4.4, 10.4, 2.4), pitch=2, cant=48, pull=0.88), move=(5.0, 0.2, -7.0), foot_r=(12.0, -3.6, 0, -88), foot_l=(-6.4, 6.0, 0, 10)),
        move(0.08, "smooth", side=33, move=(5.2, 0.0, -7.4)),
        move(0.05, "out", **held(-100, 12, 36, (3.8, 11.4, 2.0), cant=60), **loose(FLUNG), move=(5.4, 0.8, -7.8)),
        move(0.36, "smooth", **held(-101, 12, 36, (3.4, 11.2, 1.4), pitch=-4, cant=68), **loose((13.8, -2.4, 3.0)), move=(5.6, 0.8, -8.0)),
        rest(0.44)]),
    # 3 the bow flat, three arrows on it: gathered down over the front knee, let go in a wide fan, and the whole body is thrown back open
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.15, "smooth", **held(-60, 32, 0, (1.0, 8.8, -5.6), pitch=-10, cant=80, pull=0.22), move=(0, 2.2, -7.0), foot_l=(-2.6, 9.0, 0, 0), foot_r=(3.6, -4.6, 0, -70)),
        move(0.16, "in", **held(-84, -2, 0, (3.8, 10.8, -0.4), cant=90, pull=1.0), move=(0, -1.0, -5.6), foot_r=(3.8, -6.0, 0, -80)),
        move(0.09, "smooth", lean=-6, move=(0, -1.6, -6.0)),
        move(0.05, "out", **held(-98, -18, -2, (2.8, 11.6, -0.6), pitch=6, cant=98), **loose((13.8, 0.4, 5.0)), move=(0, -4.6, -6.4), foot_r=(4.0, -10.6, 0, -85), foot_l=(-2.4, 5.4, 0, 0)),
        move(0.40, "smooth", **held(-99, -19, -2, (2.8, 11.4, -1.2), pitch=4, cant=102), **loose((13.6, -0.4, 4.4)), move=(0, -5.0, -6.8)),
        rest(0.48)]),
    # the great shot: it waits half drawn, then the draw goes on by itself as long as it is held (see heavy_held)
    PLAIN + "/heavy": (STANCE, False, [
        move(0.20, "smooth", **held(-70, -6, 4, (3.0, 8.6, 4.6), pitch=26, cant=10, pull=0.10), move=(0.4, -2.4, -2.4), foot_l=(-1.8, 6.0, 2.0, -5), foot_r=(3.6, -5.4, 0, -80)),
        move(0.15, "smooth", **held(-84, 0, 2, (4.6, 10.4, 2.6), pitch=2, cant=12, pull=0.55), move=(0.2, -1.6, -4.4), foot_l=(-1.8, 7.8, 0, -5)),
        move(0.05, "in", **held(-86, -2, 2, (4.6, 11.0, 2.2), cant=12, pull=1.0), move=(0.2, -2.2, -5.2)),
        move(0.06, "out", **held(-100, 8, -8, (3.4, 11.8, 1.2), pitch=-6, cant=40), **loose(FLUNG), move=(0, 0.8, -6.8), foot_l=(-1.8, 9.4, 0, -5), foot_r=(3.8, -9.4, 0, -88)),
        move(0.42, "smooth", **held(-102, 14, -8, (2.8, 11.6, 0.4), pitch=-12, cant=52), **loose((13.8, -2.4, 3.0)), move=(0, 0.6, -7.1)),
        rest(0.50)]),
    # three pulls, a silence after each: the body sinks and bends as the bow does
    PLAIN + "/heavy_held": ((PLAIN + "/heavy", 2), False, [
        move(0.10, "out", **held(-85, 0, 2, (4.6, 10.6, 2.5), pitch=1, cant=12, pull=0.66), move=(0.2, -1.8, -4.6), foot_l=(-1.8, 7.8, 0, -5)),
        move(0.22, "smooth", move=(0.2, -1.8, -4.7)),
        move(0.10, "out", **held(-86, -2, 2, (4.6, 10.8, 2.4), pitch=0.5, cant=12, pull=0.82), move=(0.2, -2.2, -5.4)),
        move(0.22, "smooth", move=(0.2, -2.2, -5.5)),
        move(0.10, "out", **held(-87, -5, 3, (4.6, 11.0, 2.2), cant=12, pull=1.0), move=(0.2, -2.8, -6.2)),
        move(0.26, "smooth", move=(0.2, -2.8, -6.3))]),
    # the wood before the body, the other palm behind its upper limb
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **ACROSS), move(0.40, "smooth", move=(0, -0.9, -2.4))]),
    # the upper limb beats the blow away to the left
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", **held(-14, 5, 0, (-3.0, 9.0, -1.6), pitch=0, cant=-20, yaw=-10), move=(-0.2, 0.2, -2.0), hand_r=(5.6, 4.4, -4.6)),
        move(0.05, "line", **held(12, 6, -4, (-6.4, 9.2, -1.2), cant=20, yaw=-40), move=(-0.5, 0.6, -2.2), hand_r=(6.4, 3.6, -5.4)),
        move(0.14, "out", **held(16, 6, -4, (-6.8, 9.0, -1.4), cant=28, yaw=-46)), rest(0.26)]),
    # the lower one sends the next one to the right
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", **held(-48, 5, 2, (0.6, 9.4, -2.0), cant=10, yaw=16), move=(0.2, 0.2, -2.2), hand_r=(4.6, 3.6, -5.6)),
        move(0.05, "line", **held(-72, 6, 6, (4.6, 9.0, -1.4), cant=-34, yaw=48), move=(0.5, 0.6, -2.4), hand_r=(4.6, 1.6, -6.0)),
        move(0.14, "out", **held(-76, 6, 6, (5.2, 8.6, -1.4), cant=-42, yaw=54)), rest(0.26)]),
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", **held(-30, -4, 0, (-1.4, 7.0, -1.4), cant=-60), both=1.0, pull=0.0, move=(0, -2.6, -3.0), foot_r=(3.4, -6.0, 0, -65)),
        move(0.09, "out", lean=-5, move=(0, -2.8, -3.2)),
        move(0.18, "smooth", **{**ACROSS, "foot_r": FEET["foot_r"]}), move(0.10, "smooth", move=(0, -0.9, -2.4))]),
    # against their chest: the wood shoves, the arrow follows at once
    PLAIN + "/counter": (STANCE, False, [
        move(0.09, "in", **held(-66, 16, 0, (2.4, 8.2, -1.0), cant=30, pull=0.45), move=(0, 2.6, -4.0), foot_l=(-1.8, 8.6, 0.6, 0)),
        move(0.06, "line", **held(-88, 16, -2, (4.0, 10.8, 0.6), cant=22, pull=0.80), move=(0, 4.2, -5.0), foot_l=(-2.0, 10.0, 0, 0), foot_r=(3.6, -3.4, 0, -70)),
        move(0.06, "out", **held(-98, 10, -6, (3.4, 11.4, 0.6), cant=44), **loose(FLUNG), move=(0, 2.4, -5.8)),
        move(0.24, "smooth", **held(-98, 9, -6, (3.0, 11.2, 0.0), pitch=-5, cant=52), **loose((13.6, -2.4, 3.0)), move=(0, 2.0, -6.1)),
        rest(0.44)]),
    # after two: the lower limb comes up from the ground and throws them in the air, the bow ends above the head
    PLAIN + "/ender_rise": (STANCE, False, [
        move(0.24, "smooth", **held(-20, 32, -10, (-6.6, 4.6, -8.0), pitch=-60, cant=0, yaw=-20), hand_r=(6.0, 4.4, -5.6), move=(-0.6, 0.4, -6.4), foot_l=(-2.6, 6.4, 0, 0), seen=5.0),
        move(0.08, "smooth", lean=34, move=(-0.6, 0.2, -6.8)),
        move(0.07, "in", **held(-44, 14, 0, (-1.0, 9.6, -3.0), pitch=-10, cant=0, yaw=0), hand_r=(7.0, 3.0, -4.0), move=(0, 3.4, -3.0), foot_r=(3.0, 2.6, 1.0, -30), seen=2.0),
        move(0.09, "line", **held(-62, -14, 4, (1.6, 6.8, 9.0), pitch=78, cant=0), hand_r=(9.0, -1.0, -3.0), move=(0, 4.6, 0.2), foot_r=(2.8, 4.0, 0, -40), seen=-2.0),
        move(0.08, "out", lean=-17, move=(0, 4.8, 0.4)),
        move(0.20, "smooth", lean=-16), rest(0.44)]),
    # after three: the wood sweeps them aside, and the arrow leaves from their very chest
    PLAIN + "/ender_repel": (STANCE, False, [
        move(0.19, "smooth", **held(-100, 14, 8, (9.4, 3.0, -1.0), cant=86, yaw=70), hand_r=(3.6, 5.0, -3.0), move=(1.0, -1.6, -4.2), foot_l=(-1.8, 5.0, 0, -10)),
        move(0.07, "in", **held(-40, 16, 0, (0.6, 9.8, -1.6), cant=86, yaw=0), hand_r=(4.6, 4.6, -4.0), move=(0, 2.4, -4.2), foot_l=(-2.2, 8.0, 0, 5)),
        move(0.07, "line", **held(4, 18, -8, (-9.0, 6.8, -2.0), cant=84, yaw=-66), hand_r=(4.0, 6.4, -4.6), move=(-0.4, 3.0, -4.6)),
        move(0.18, "smooth", **held(-74, 16, 0, (3.6, 9.4, 0.4), cant=40, pull=0.35), move=(0, 1.4, -5.2), foot_l=(-2.0, 8.4, 0, 0)),
        move(0.09, "in", **held(-86, 8, 2, (4.6, 10.8, 1.6), cant=20, pull=0.92), move=(0, 1.8, -5.6)),
        move(0.06, "out", **held(-100, 0, -6, (3.4, 11.8, 1.2), pitch=2, cant=44), **loose((11.4, -1.4, 2.6)), move=(0, -1.6, -5.0), foot_r=(3.8, -6.8, 0, -80)),
        move(0.24, "smooth", **held(-100, 0, -6, (3.0, 11.6, 0.4), pitch=-4, cant=54), **loose((11.2, -2.2, 2.0)), move=(0, -2.0, -5.2)), rest(0.46)]),
    # after four: down on a knee, the bow at arm's length goes all around at the height of the legs
    PLAIN + "/ender_sweep": (STANCE, False, [
        move(0.28, "smooth", **held(-96, 26, 6, (8.4, 2.4, -7.0), cant=88, yaw=80), hand_r=(3.4, 5.4, -4.4), move=(0.6, -0.6, -6.6), foot_l=(-2.6, 5.6, 0, 0), foot_r=(4.4, -4.6, 0, -70), spin=-20, seen=7.0),
        move(0.10, "in", **held(-40, 26, 0, (-4.6, 8.4, -7.0), cant=88, yaw=-10), hand_r=(7.0, 2.0, -3.0), spin=150, foot_r=(4.4, -2.0, 0.6, -40)),
        move(0.11, "line", **held(-20, 26, -4, (-9.2, 5.4, -7.0), cant=88, yaw=-50), hand_r=(9.0, 0.0, -2.6), spin=340),
        move(0.08, "out", **held(-14, 27, -6, (-10.0, 3.4, -6.6), cant=86, yaw=-64), hand_r=(9.6, -1.0, -2.4), spin=360, move=(0.4, -0.4, -7.0), foot_r=(4.4, -5.4, 0, -50)),
        move(0.26, "smooth", lean=26), rest(0.44)]),
    # off the ground, over them: straight down between two breaths
    PLAIN + "/air_1": (STANCE, False, [
        move(0.09, "smooth", **held(-70, 14, 0, (2.6, 9.0, -0.6), pitch=-30, cant=20, pull=0.20), move=(0, 0, 1.4), **UP),
        move(0.06, "in", **held(-84, 26, 4, (4.4, 9.6, -2.0), pitch=-46, cant=20, pull=0.85), move=(0, 0.4, 1.0)),
        move(0.05, "out", **held(-94, 22, -2, (3.8, 10.2, -2.4), pitch=-52, cant=40), **loose(), move=(0, -0.6, 2.0)),
        move(0.20, "smooth", **held(-94, 20, -2, (3.6, 10.0, -2.8), pitch=-54, cant=46), **loose((9.6, -3.2, 2.4))), rest(0.38)]),
    PLAIN + "/air_2": (PLAIN + "/air_1", False, [
        move(0.09, "smooth", **held(-66, 8, -10, (2.4, 9.0, 0.4), pitch=-26, cant=70, pull=0.20), move=(0, 0, 1.6), foot_r=(3.0, -5.0, 8.0, -30), foot_l=(-2.0, 3.0, 5.0, 0)),
        move(0.06, "in", **held(-82, 24, -16, (3.8, 9.8, -2.0), pitch=-46, cant=84, pull=0.85), move=(0, 0.4, 1.0)),
        move(0.05, "out", **held(-92, 20, -18, (3.4, 10.2, -2.4), pitch=-50, cant=96), **loose(), move=(0, -0.6, 2.2)),
        move(0.20, "smooth", **held(-92, 18, -18, (3.2, 10.0, -2.8), pitch=-52, cant=100), **loose((9.6, -3.2, 2.4))), rest(0.38)]),
    # the slam: knees tucked, all of the bow, and the arrow nails them to the ground
    PLAIN + "/air_slam": (STANCE, False, [
        move(0.16, "out", **held(-80, -6, 0, (4.0, 9.4, 3.6), pitch=-10, cant=14, pull=0.55), move=(0, 0, 4.0), foot_r=(2.8, -3.0, 9.0, -30), foot_l=(-2.0, 3.6, 12.0, 0)),
        move(0.09, "in", **held(-86, 34, 0, (4.4, 7.6, -5.0), pitch=-66, cant=14, pull=1.0), move=(0, 0.6, 3.0), foot_r=(2.8, -5.0, 9.0, -30), foot_l=(-2.0, 1.6, 9.0, 0)),
        move(0.06, "out", **held(-96, 28, -4, (3.8, 8.4, -5.4), pitch=-70, cant=34), **loose((11.0, -1.4, 3.0)), move=(0, -0.6, 3.4), **FALLS),
        move(0.36, "smooth", **held(-90, 22, 0, (2.8, 9.0, -5.4), pitch=-60, cant=44), **loose((9.4, -2.4, 0.0)), move=(0, 0, -2.6), **FEET), rest(0.46)]),
    PLAIN + "/chase": (STANCE, False, [
        move(0.06, "smooth", lean=22, move=(0, 0, -5.0)),
        move(0.12, "out", **held(-66, -6, 0, (2.0, 8.6, 2.0), pitch=20, cant=24, pull=0.05), move=(0, 1.0, 2.0), foot_r=(2.6, -3.4, 1.0, -20), foot_l=(-2.0, 4.4, 7.6, 0)),
        move(0.24, "smooth", lean=0), rest(0.36)]),
    # the limb hooks them under the chin and pushes the head back; full draw against the throat, a silence; the arrow goes on far behind them
    PLAIN + "/execution": (STANCE, False, [
        move(0.09, "in", **held(-40, 18, 0, (0.4, 9.8, 0.4), pitch=8, cant=66, pull=0.10), move=(0, 3.0, -3.4), foot_l=(-2.0, 7.4, 0, 0)),
        move(0.14, "in", **held(-86, -4, 4, (4.4, 9.8, 2.4), pitch=6, cant=18, pull=1.0), move=(0.2, 0.6, -5.0), foot_l=(-1.8, 8.4, 0, 0), foot_r=(3.6, -5.6, 0, -80)),
        move(0.07, "smooth", lean=-7, move=(0.2, 0.1, -5.4)),
        move(0.05, "out", **held(-102, 8, -8, (3.2, 11.6, 1.6), pitch=0, cant=44), **loose((11.6, -1.0, 2.6)), move=(0, 1.4, -5.4)),
        move(0.55, "smooth", **held(-102, 8, -8, (2.8, 11.4, 0.6), pitch=-8, cant=56), **loose((11.4, -1.8, 1.8))),
        move(0.40, "smooth", **held(-70, 8, 0, (0.6, 7.6, -7.4), pitch=-40, cant=30), **loose((7.4, 0.6, -7.6)), nod=-14, move=(0, -0.6, -2.0), **FEET),
        rest(0.40)]),
}


def dodge(first, second):
    """A long low step, the arrow kept on the string."""
    return (STANCE, False, [move(0.10, "out", **first), move(0.16, "smooth", **second), rest(0.24)])


ANIMS |= {
    PLAIN + "/dodge_front": dodge(dict(lean=24, move=(0, 2.0, -3.8), foot_l=(-1.8, 7.0, 0, -5), foot_r=(3.2, -5.4, 0.6, -60)), dict(lean=18, move=(0, 1.4, -3.2), foot_l=(-1.8, 5.4, 0, -5), foot_r=(3.2, -4.6, 0, -65))),
    PLAIN + "/dodge_back": dodge(dict(lean=2, move=(0.2, -3.0, -3.4), foot_r=(3.4, -8.0, 0, -70), foot_l=(-1.8, 3.4, 0.6, -10)), dict(lean=5, move=(0.1, -1.6, -2.8), foot_r=(3.2, -5.4, 0, -70), foot_l=(-1.8, 4.0, 0, -10))),
    PLAIN + "/dodge_right": dodge(dict(side=16, lean=12, move=(2.6, -0.4, -3.8), foot_r=(8.0, -3.6, 0, -75), foot_l=(-2.2, 4.0, 0.6, -10)), dict(side=8, move=(1.3, -0.4, -2.8), foot_r=(5.0, -4.2, 0, -70), foot_l=(-1.8, 4.4, 0, -10))),
    PLAIN + "/dodge_left": dodge(dict(side=-16, lean=12, move=(-2.6, 0.2, -3.8), foot_l=(-7.4, 4.0, 0, 10), foot_r=(3.0, -3.6, 0.6, -60)), dict(side=-8, move=(-1.3, 0, -2.8), foot_l=(-4.2, 4.4, 0, 0), foot_r=(3.2, -4.4, 0, -68))),
}

ANIMS |= {
    STYLE + "/stance": (LOW, True, [move(0.9, side=2, move=(0.6, -2.4, -5.3)), rest(0.9)]),
    # 1 a slide on a knee along the ground, the body thrown back, the arrow leaves upwards from under their guard
    STYLE + "/strike_1": (LOW, False, [
        move(0.12, "smooth", **held(-62, 24, 0, (1.0, 9.4, -4.4), pitch=-12, cant=66, pull=0.15), move=(0, 1.4, -5.0), foot_l=(-1.8, 8.0, 0.6, 0), foot_r=(3.2, -4.0, 0, -60)),
        move(0.13, "in", **held(-86, -22, 0, (4.4, 10.4, 1.4), pitch=16, cant=24, pull=0.95), move=(0, 1.6, -7.8), foot_l=(-2.0, 11.6, 0, 0), foot_r=(3.4, -4.4, 0, -60), seen=5.0),
        move(0.05, "out", **held(-98, -26, -4, (3.6, 11.0, 1.8), pitch=20, cant=46), **loose((11.0, -1.4, 3.0)), move=(0, 1.0, -8.0)),
        move(0.21, "smooth", **held(-98, -25, -4, (3.2, 10.8, 1.4), pitch=16, cant=54), **loose((10.6, -2.2, 2.6)), move=(0, 0.8, -8.1)), rest(0.40)]),
    # 2 up from there with the bow itself: a wheel of wood from the ground, and an arrow before it has stopped
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.13, "smooth", **held(-100, 20, 10, (7.6, 2.6, -5.0), cant=70, yaw=70, pitch=-20), hand_r=(4.0, 5.0, -4.4), move=(0.6, 1.0, -6.0), foot_l=(-2.2, 8.0, 0, 0), foot_r=(3.6, -3.4, 0, -70), seen=4.0),
        move(0.07, "in", **held(-46, 10, 0, (0.2, 10.0, 0.0), cant=60, yaw=0), hand_r=(6.0, 3.6, -3.6), move=(0, 3.4, -3.0), foot_r=(3.0, 2.6, 1.4, -40)),
        move(0.07, "line", **held(-6, 0, -8, (-7.4, 7.0, 4.6), cant=40, yaw=-60), hand_r=(8.0, 1.0, -3.0), move=(-0.4, 4.6, -1.6), foot_r=(3.0, 6.6, 0, -20)),
        move(0.13, "smooth", spin=-200, **held(-70, 4, 0, (3.0, 9.6, 1.4), cant=20, pull=0.30), move=(0, 4.0, 2.0), foot_r=(2.8, 1.0, 5.0, -40), foot_l=(-1.8, 5.0, 4.0, 0)),
        move(0.10, "in", spin=-360, **held(-86, 6, 2, (4.6, 10.6, 1.8), cant=18, pull=0.85), move=(0, 3.6, -3.8), foot_r=(3.6, -2.4, 0, -75), foot_l=(-2.0, 9.6, 0, 0)),
        move(0.05, "out", **held(-98, 4, -4, (3.6, 11.4, 1.2), cant=44), **loose(), move=(0, 2.4, -4.8)),
        move(0.20, "smooth", **held(-98, 4, -4, (3.2, 11.2, 0.6), pitch=-5, cant=52), **loose((9.6, -3.2, 1.8))), rest(0.42)]),
    # 3 a leap aside, lying in the air along the bow, two arrows before the ground
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.12, "smooth", **held(-70, 16, -16, (2.0, 9.2, -2.0), pitch=-4, cant=60, pull=0.20), move=(-1.6, 0, -5.4), foot_l=(-3.4, 4.6, 0, 10), foot_r=(3.0, -4.0, 0, -60)),
        move(0.13, "in", **held(-86, 8, 44, (3.4, 10.4, 0.6), pitch=-4, cant=84, pull=0.85), move=(2.0, 0, 7.0), foot_l=(-6.0, 2.0, 12.0, 10), foot_r=(-3.0, -5.0, 9.0, -40)),
        move(0.05, "out", **held(-92, 6, 50, (3.0, 11.0, 0.2), cant=92), **loose((7.4, -2.4, 0.0)), move=(2.6, 0, 8.0)),
        move(0.07, "smooth", **held(-86, 8, 48, (3.4, 9.8, 0.4), pitch=-6, cant=86, pull=0.25), move=(3.0, 0, 7.4)),
        move(0.08, "in", **held(-88, 10, 42, (3.6, 10.6, 0.4), pitch=-8, cant=80, pull=0.80), move=(3.4, 0, 4.6), foot_l=(-5.0, 4.0, 7.0, 10), foot_r=(0.0, -5.0, 5.0, -50)),
        move(0.05, "out", **held(-96, 12, 34, (3.4, 11.0, 0.4), pitch=-4, cant=70), **loose((9.4, -3.2, 1.0)), move=(3.4, 0, 0.0), foot_l=(-3.4, 6.0, 2.0, 5), foot_r=(6.0, -4.4, 0.8, -70)),
        move(0.18, "smooth", **held(-96, 16, 24, (3.2, 10.8, 0.0), pitch=-6, cant=66), **loose((9.0, -3.6, 0.6)), move=(3.0, 0, -5.8), foot_l=(-4.4, 7.0, 0, 5), foot_r=(8.0, -4.0, 0, -80)), rest(0.44)]),
    # 4 the moon lies down: the bow flat above the ground, five arrows, and the feet slide back under the recoil
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.15, "smooth", **held(-60, 30, 0, (0.6, 8.6, -6.0), pitch=-8, cant=88, pull=0.10), move=(0, 2.6, -6.4), foot_l=(-2.6, 8.8, 0, 0), foot_r=(3.6, -3.4, 0, -70), seen=3.0),
        move(0.15, "in", **held(-84, 0, 0, (4.0, 10.8, -0.4), cant=90, pull=1.0), move=(0, -0.4, -5.2)),
        move(0.05, "out", **held(-98, -22, -2, (2.8, 11.4, -0.6), pitch=6, cant=98), **loose((13.8, 0.6, 5.4)), move=(0, -4.8, -7.6), foot_r=(4.2, -11.0, 0, -85), foot_l=(-2.4, 6.4, 0, 0)),
        move(0.34, "smooth", **held(-98, -23, -2, (2.8, 11.2, -1.2), pitch=4, cant=102), **loose((13.6, -0.2, 4.8)), move=(0, -5.2, -8.0)), rest(0.46)]),
    # 5 a somersault backwards: an arrow as the feet leave the ground, another one as they find it again
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.11, "smooth", **held(-74, 22, 0, (2.8, 9.6, -2.0), pitch=-10, cant=30, pull=0.25), move=(0, -0.6, -6.4), foot_l=(-1.8, 5.0, 0, 0), foot_r=(3.0, -3.6, 0, -70)),
        move(0.09, "in", flip=-34, **held(-84, 6, 0, (4.4, 10.2, -0.6), pitch=-34, cant=18, pull=0.80), move=(0, 0, 5.0), foot_l=(-1.8, 6.4, 9.0, 0), foot_r=(2.8, 1.0, 6.0, -40)),
        move(0.05, "out", flip=-80, **held(-90, 6, 0, (3.8, 10.8, -0.6), pitch=-30, cant=30), **loose(), move=(0, -0.6, 11.0)),
        move(0.17, "line", flip=-270, **held(-78, 20, 0, (3.0, 9.0, -1.0), pitch=-10, cant=20, pull=0.20), move=(0, -1.6, 15.0), foot_l=(-1.8, 4.0, 20.0, 0), foot_r=(2.8, 0.0, 19.0, -40)),
        move(0.13, "in", flip=-360, **held(-86, 16, 0, (4.6, 10.6, 1.2), pitch=-2, cant=16, pull=0.95), move=(0, -2.0, -5.6), foot_l=(-2.0, 6.6, 0, 0), foot_r=(3.4, -6.6, 0, -75)),
        move(0.05, "out", **held(-98, 20, -4, (3.6, 11.4, 0.8), pitch=-4, cant=44), **loose(), move=(0, -2.8, -6.6)),
        move(0.24, "smooth", **held(-98, 20, -4, (3.2, 11.2, 0.0), pitch=-8, cant=56), **loose((9.8, -3.0, 1.6))), rest(0.48)]),
    # the setting moon: on one leg, the bow aimed at the sky; it comes down to the enemy as the string goes back, and the foot falls with it
    STYLE + "/heavy": (LOW, False, [
        move(0.20, "smooth", **held(-70, -8, 4, (2.4, 8.0, 5.0), pitch=66, cant=8, pull=0.15), move=(0.6, -2.0, -1.0), foot_l=(-1.6, 3.6, 5.0, 0), foot_r=(2.4, -2.0, 0, -70), seen=-1.0),
        move(0.15, "smooth", **held(-84, -10, 4, (4.4, 8.8, 5.4), pitch=48, cant=10, pull=0.60), move=(0.8, -2.0, -0.6), foot_l=(-1.6, 4.4, 6.4, 0)),
        move(0.05, "in", **held(-88, 0, 2, (4.6, 11.0, 2.0), cant=12, pull=1.0), move=(0.2, -0.6, -4.8), foot_l=(-2.0, 9.4, 0, 0), foot_r=(3.4, -4.0, 0, -75), seen=0.0),
        move(0.06, "out", **held(-102, 12, -8, (3.4, 11.8, 1.2), pitch=-6, cant=44), **loose(FLUNG), move=(0, 0.6, -6.4), foot_r=(3.8, -7.4, 0, -85)),
        move(0.34, "smooth", **held(-103, 13, -8, (2.8, 11.6, 0.4), pitch=-12, cant=60), **loose((13.8, -2.4, 3.0)), move=(0, 0.2, -7.2)), rest(0.50)]),
    STYLE + "/heavy_held": ((STYLE + "/heavy", 2), False, [
        move(0.10, "out", **held(-85, -10, 4, (4.4, 9.2, 5.0), pitch=40, cant=11, pull=0.68), move=(0.8, -2.0, -0.8), foot_l=(-1.6, 4.6, 7.0, 0)),
        move(0.22, "smooth", move=(0.8, -2.0, -0.9)),
        move(0.10, "out", **held(-86, -8, 4, (4.6, 10.2, 3.8), pitch=20, cant=12, pull=0.84), move=(0.8, -2.0, -1.4), foot_l=(-1.6, 5.0, 6.4, 0)),
        move(0.22, "smooth", move=(0.8, -2.0, -1.5)),
        move(0.10, "in", **held(-88, -5, 3, (4.6, 11.0, 2.2), cant=12, pull=1.0), move=(0.2, -2.0, -6.0), foot_l=(-2.0, 8.8, 0, 0), foot_r=(3.4, -5.0, 0, -75)),
        move(0.26, "smooth", move=(0.2, -2.0, -6.2))]),
    # V, the rain and the ray: a leap backwards over itself, six times two arrows from up there, down on a knee, and the one that goes through all
    STYLE + "/martial": (LOW, False, [
        move(0.20, "smooth", **held(-66, 30, 0, (0.8, 8.6, -5.6), pitch=-14, cant=60, pull=0.05), move=(0, -0.6, -6.8), foot_l=(-1.8, 5.0, 0, 0), foot_r=(3.0, -3.6, 0, -60), seen=3.0),
        move(0.10, "out", flip=-60, **held(-60, -14, 0, (1.0, 8.6, 1.0), pitch=20, cant=40, pull=0.05), move=(0, 0, 0), foot_l=(-1.8, 2.4, 1.6, 0), foot_r=(2.6, -1.0, 0.8, -40), seen=0.0),
        move(0.24, "line", flip=-330, **held(-72, 22, 0, (2.8, 9.0, -1.0), pitch=-20, cant=24, pull=0.10), foot_l=(-1.8, 3.0, 5.0, 0), foot_r=(2.6, 0.0, 4.0, -40)),
        move(0.11, "in", flip=-360, **held(-84, 24, 0, (4.4, 9.8, -1.8), pitch=-42, cant=16, pull=0.80), foot_l=(-1.8, 2.8, 4.0, 0), foot_r=(2.8, -4.0, 3.4, -50)),
        *[step for n in range(5) for step in (
            move(0.03, "out", **held(-92, 20, -3 + 2 * n, (3.8, 10.4, -2.0), pitch=-44, cant=30 + 6 * n), **loose((7.0, 0.6, 1.2)), move=(0, -0.4 * n, 0.4)),
            move(0.07, "in", **held(-84, 24, 2 * n, (4.4, 9.8, -1.8), pitch=-42, cant=16 + 6 * n, pull=0.75)))],
        move(0.04, "out", **held(-94, 18, 4, (3.6, 10.6, -2.0), pitch=-46, cant=50), **loose()),
        move(0.21, "in", **held(-70, 16, 0, (1.6, 9.2, -3.0), pitch=-30, cant=50, pull=0.05), foot_l=(-2.0, 6.0, 1.0, 0), foot_r=(3.0, -4.0, 1.0, -50)),
        move(0.10, "out", **held(-78, 34, 0, (2.8, 9.0, -4.0), pitch=-10, cant=40, pull=0.10), move=(0, 0, -7.6), foot_l=(-2.2, 8.0, 0, 0), foot_r=(3.4, -4.6, 0, -50), seen=4.0),
        move(0.30, "smooth", **held(-86, 4, 2, (4.6, 10.8, 1.4), cant=12, pull=0.96), move=(0, -1.0, -7.4), foot_l=(-2.2, 9.0, 0, 0), foot_r=(3.4, -5.6, 0, -50), seen=2.0),
        move(0.15, "smooth", **held(-87, -2, 2, (4.6, 11.0, 1.6), cant=12, pull=1.0), move=(0, -1.6, -7.6)),
        move(0.05, "out", **held(-104, 14, -8, (3.4, 11.8, 1.2), pitch=-2, cant=40), **loose(FLUNG), move=(0, 0.6, -7.8), foot_r=(3.8, -8.0, 0, -60)),
        move(0.50, "smooth", **held(-104, 15, -8, (3.0, 11.6, 0.6), pitch=-6, cant=52), **loose((13.8, -2.2, 3.2))), rest(0.50)]),
    # V held, the rain of the ninth heaven: gathered from the ground, the whole body opens under the bow aimed at the zenith, a silence, the arrow
    # goes; and the bow comes down, the eyes with it, long before what was sent up there
    STYLE + "/secret": (LOW, False, [
        move(0.28, "smooth", **held(-50, 40, 0, (-1.0, 7.4, -7.0), pitch=-50, cant=30, pull=0.05), nod=-10, move=(0, 0.4, -7.6), foot_l=(-2.2, 5.0, 0, 0), foot_r=(3.2, -3.6, 0, -60), seen=6.0),
        move(0.42, "smooth", **held(-82, -16, 0, (2.6, 4.6, 8.6), pitch=74, cant=6, pull=0.55), nod=34, move=(0, -1.0, -1.8), foot_l=(-2.0, 6.4, 0, 0), foot_r=(3.2, -4.6, 0, -70), seen=0.0),
        move(0.24, "smooth", **held(-88, -26, 0, (2.6, 3.4, 9.2), pitch=84, cant=2, pull=0.98), nod=48, move=(0, -1.6, -3.8), foot_l=(-2.0, 7.4, 0, 0)),
        move(0.16, "smooth", lean=-28, move=(0, -1.8, -4.2)),
        move(0.05, "out", **held(-96, -30, 0, (1.8, 4.0, 9.6), pitch=88, cant=10), **loose((10.6, 0.0, -3.0)), nod=50, move=(0, -1.2, -2.8)),
        move(0.50, "smooth", **held(-96, -29, 0, (1.8, 4.0, 9.4), pitch=88, cant=16), **loose((10.8, -0.6, -4.0))),
        move(0.35, "smooth", **held(-70, 6, 0, (0.6, 9.6, -5.6), pitch=-30, cant=50), **loose((7.0, 1.0, -7.0)), nod=0, move=(0, -1.0, -2.4), **FEET), rest(0.40)]),
}
ANIMS = mirrored(ANIMS)
# from which style another one takes what it does not tell, in this order
BASES = [("sword", PLAIN), (PLAIN, STYLE)]
# when an arrow leaves the string, in seconds
RAIN = [0.65, 0.75, 0.85, 0.95, 1.05, 1.15]
SHOTS = {
    PLAIN + "/strike_1": [0.30], PLAIN + "/strike_2": [0.35], PLAIN + "/strike_3": [0.40], PLAIN + "/heavy": [0.40], PLAIN + "/counter": [0.15], PLAIN + "/ender_repel": [0.60],
    PLAIN + "/air_1": [0.15], PLAIN + "/air_2": [0.15], PLAIN + "/air_slam": [0.25], PLAIN + "/execution": [0.30],
    STYLE + "/strike_1": [0.25], STYLE + "/strike_2": [0.50], STYLE + "/strike_3": [0.25, 0.45], STYLE + "/strike_4": [0.30], STYLE + "/strike_5": [0.20, 0.55], STYLE + "/heavy": [0.40],
    STYLE + "/martial": [*RAIN, 1.95], STYLE + "/secret": [1.10],
}
SHOTS |= {STYLE + name[len(PLAIN):]: times for name, times in SHOTS.items() if name.startswith(PLAIN + "/") and not name.startswith(STYLE) and STYLE + name[len(PLAIN):] not in SHOTS}
# what goes with the movements, by their full names: see combat_anims.py
STOMPS, FISTS, GRIPS, IMPACTS, SLASHES = {STYLE + "/martial": [1.40]}, {}, {}, {}, {}
HOLDS = {PLAIN + "/heavy": 2, STYLE + "/heavy": 2}
# a blow is when the arrow leaves; where the wood strikes too, when it does
CUTS = {name: (times[0], times[0] + 0.05) for name, times in SHOTS.items()}
WOOD = {PLAIN + "/ender_rise": (0.32, 0.48), PLAIN + "/ender_repel": (0.19, 0.33), PLAIN + "/ender_sweep": (0.28, 0.49), STYLE + "/strike_2": (0.13, 0.27),
        PLAIN + "/deflect_1": (0.0, 0.10), PLAIN + "/deflect_2": (0.0, 0.10)}
WOOD |= {STYLE + "/" + name: WOOD[PLAIN + "/" + name] for name in ("ender_rise", "ender_repel", "ender_sweep")}
CUTS |= {name: when for name, when in WOOD.items() if "deflect" not in name} | {STYLE + "/martial": (1.40, 1.45)}
SWINGS = {name: [{"from": when[0], "to": when[1]}] for name, when in WOOD.items() if "deflect" not in name}
# a step or a leap that belongs to the movement: the legs do not walk
LEGS = {PLAIN + "/strike_2", PLAIN + "/strike_3", PLAIN + "/counter", STYLE + "/counter", *(STYLE + "/strike_%d" % n for n in range(1, 6)), STYLE + "/martial"}
# a string has no edge: nothing turns in the fist, and it goes in by its point
PIERCES = set(ANIMS)


def gleams(*times):
    """What shines on the point of the arrow each time the string goes further."""
    return [{"at": at, "kind": "glint", "size": size} for at, size in times]


GREAT = {"at": 0.40, "kind": "ring", "size": 1.5, "ahead": 1.3, "up": 1.25}
STAGES = gleams((0.05, 0.7), (0.40, 1.0), (0.72, 1.5))
SHOCKS = {
    PLAIN + "/heavy": [GREAT], PLAIN + "/heavy_held": STAGES, STYLE + "/heavy": [GREAT], STYLE + "/heavy_held": STAGES,
    PLAIN + "/execution": [*gleams((0.22, 1.0)), {"at": 0.30, "kind": "ring", "size": 1.6, "ahead": 1.6, "up": 1.3}, {"at": 0.30, "kind": "shot", "size": 14, "up": 1.35}],
    STYLE + "/martial": [*gleams((1.82, 1.5)), {"at": 1.95, "kind": "ring", "size": 2.0, "ahead": 1.4, "up": 1.0}],
    STYLE + "/secret": [*gleams((0.95, 1.8)), {"at": 1.10, "kind": "wave", "size": 2.2, "up": 2.6, "climb": 85}],
}
SHOCKS[STYLE + "/execution"] = SHOCKS[PLAIN + "/execution"]
