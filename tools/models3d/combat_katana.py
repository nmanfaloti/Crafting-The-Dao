"""
The katana, and the sheathed lightning, a style of it. The sword chains its blows; the katana waits, cuts once in a flash, and stays where it
ended. Told as in combat_anims.py. What is not told here comes from the weapon in BASES: see combat_inherit.py.
"""
import combat_rig as rig
from combat_moments import move, rest

PLAIN = "katana"
STYLE = "katana/lightning"

# ------------------------------------------------------------------ the plain fight: both hands on the long handle, by the right shoulder

# low, the left foot ahead, the blade straight up behind the fists: nothing moves
STANCE = dict(turn=-46, lean=12, side=0, nod=0, move=(0.2, -0.6, -3.4), hand_r=(0.8, 6.0, 0.6), blade=(0.22, -0.34, 0.91), edge=None, hand_l=(-3.6, 5.6, -4.5),
    both=1.0, seen=0.0, exact=False, foot_r=(3.8, -4.8, 0, -60), foot_l=(-2.6, 5.0, 0, 0))
# the blade as a roof above the brow, its point to the left: what falls on it slides away
ROOF = dict(turn=-16, lean=6, move=(0, -0.8, -2.8), hand_r=(2.2, 6.4, 2.8), blade=(-0.88, 0.30, 0.36), edge=(-0.30, 0.20, 0.93), both=1.0)
# where they hold the scabbard at the left hip, once the blade is out
ON_SCABBARD = (-5.2, 2.2, -8.0)
UP = dict(foot_r=(2.6, -2.0, 4.0, -20), foot_l=(-2.2, 4.0, 7.0, 0))

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(1.4, lean=13.5, move=(0.2, -0.6, -3.7)), rest(1.4)]),
    # 1 the blade sinks behind the hip, all is still; then one flat line from the right to the left, a whole step further
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.17, "smooth", seen=5, turn=-72, lean=16, side=6, move=(1.2, -2.0, -5.0), hand_r=(0.6, 6.0, -3.0), blade=(0.60, -0.78, 0.16), foot_l=(-2.8, 5.4, 0, 0), foot_r=(3.8, -5.0, 0, -65)),
        move(0.11, "smooth", lean=18, move=(1.2, -2.2, -5.6)),
        move(0.05, "in", seen=7, turn=-6, lean=26, side=0, move=(0.2, 3.4, -5.0), hand_r=(0.8, 8.4, -2.0), blade=(0.30, 0.95, 0.02), edge=(-0.95, 0.30, 0), foot_r=(3.0, 7.0, 1.4, -15)),
        move(0.05, "line", seen=7, turn=60, lean=27, side=-8, move=(-0.4, 6.4, -6.0), hand_r=(0.6, 7.8, -2.6), blade=(-0.92, 0.39, 0.0), edge=(-0.39, -0.92, 0), foot_r=(3.0, 11.6, 0, 5), foot_l=(-3.2, -3.4, 0, 40)),
        move(0.08, "out", turn=76, lean=28, side=-10, move=(-0.4, 6.8, -6.6), blade=(-0.93, -0.36, 0.06), edge=None),
        move(0.24, "smooth", lean=27), rest(0.44)]),
    # 2 it stays low behind the left hip, then the whole body opens and it goes up to the right
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.15, "smooth", seen=8, turn=74, lean=36, side=-6, move=(-0.8, 5.0, -7.2), hand_r=(0.2, 6.2, -4.8), blade=(-0.76, -0.40, -0.50), foot_r=(3.0, 10.6, 0, 5)),
        move(0.09, "smooth", lean=38, move=(-0.8, 4.8, -7.6)),
        move(0.05, "in", seen=6, turn=20, lean=16, side=0, move=(-0.2, 6.6, -4.4), hand_r=(0.8, 8.4, -1.4), blade=(-0.30, 0.95, -0.08), edge=(0.60, 0.25, 0.76)),
        move(0.05, "line", seen=-1, turn=-36, lean=-6, side=8, move=(0.6, 6.0, -2.4), hand_r=(1.2, 7.0, 4.4), blade=(0.62, 0.36, 0.70), edge=(0.55, -0.70, 0.45), foot_l=(-3.4, -1.8, 0, 30)),
        move(0.08, "out", seen=-2, turn=-54, lean=-12, side=10, move=(0.8, 5.6, -2.2), hand_r=(1.4, 5.6, 6.0), blade=(0.74, -0.32, 0.59), edge=None),
        move(0.26, "smooth", lean=-9), rest(0.44)]),
    # 3 both fists above the head; it comes straight down, and stops a hand above the ground with the whole body on it
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.19, "smooth", seen=-2, turn=-14, lean=-14, side=0, nod=6, move=(0.2, 4.6, -0.8), hand_r=(0.8, 5.0, 7.2), blade=(0.03, -0.52, 0.85), foot_l=(-2.4, 6.0, 2.0, 0), foot_r=(3.4, 0.0, 0, -45)),
        move(0.11, "smooth", lean=-17),
        move(0.05, "in", seen=1, turn=-6, lean=14, nod=0, move=(0, 8.0, -3.0), hand_r=(0.8, 8.4, 1.4), blade=(0, 0.86, 0.51), edge=(0, 0.51, -0.86), foot_l=(-2.8, 12.6, 0.8, 0)),
        move(0.05, "line", seen=8, turn=0, lean=38, nod=-10, move=(0, 10.6, -7.4), hand_r=(0.6, 7.2, -5.2), blade=(0, 0.98, -0.20), edge=(0, -0.20, -0.98), foot_l=(-3.2, 16.0, 0, 0), foot_r=(3.4, 0.0, 0, -30)),
        move(0.08, "out", seen=9, lean=43, move=(0, 11.0, -8.4), blade=(0, 0.98, -0.18), edge=None),
        move(0.34, "smooth", seen=9, lean=42), rest(0.52)]),
    # the blade hides behind the body, that turns its shoulder to the enemy and waits; then a single line, much further than anyone would think
    PLAIN + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=7, turn=-86, lean=24, side=8, move=(1.4, -2.4, -6.6), hand_r=(0.4, 5.8, -4.8), blade=(0.46, -0.86, -0.20), foot_l=(-3.0, 7.0, 0, 0), foot_r=(4.0, -6.0, 0, -80)),
        move(0.16, "smooth", lean=27, move=(1.4, -2.8, -7.4)),
        move(0.05, "in", seen=8, turn=-10, lean=26, side=0, move=(0.2, 5.4, -5.6), hand_r=(0.8, 8.6, -2.0), blade=(0.32, 0.94, -0.06), edge=(-0.94, 0.32, 0.1), foot_r=(3.0, 9.0, 1.6, -15)),
        move(0.05, "line", seen=8, turn=66, lean=25, side=-10, move=(-0.4, 9.0, -7.0), hand_r=(0.6, 7.8, -1.2), blade=(-0.91, 0.38, 0.16), edge=(-0.38, -0.92, 0.1), foot_r=(3.2, 15.0, 0, 5), foot_l=(-3.6, -4.4, 0, 45)),
        move(0.09, "out", seen=8, turn=88, lean=24, side=-12, move=(-0.4, 9.4, -7.6), hand_r=(0.6, 7.4, -0.8), blade=(-0.76, -0.62, 0.20), edge=None),
        move(0.38, "smooth", lean=23), rest(0.54)]),
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **ROOF), move(0.40, "smooth", move=(0, -0.9, -3.0))]),
    # thrown aside to the left, then to the right
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=2, lean=9, move=(-0.2, 0.8, -2.8), hand_r=(1.4, 7.6, 0.6), blade=(-0.62, 0.62, 0.48), edge=None),
        move(0.05, "line", turn=22, lean=11, move=(-0.4, 1.2, -3.2), hand_r=(0.8, 8.0, -0.6), blade=(-0.86, 0.42, 0.28)),
        move(0.14, "out", turn=28), rest(0.28)]),
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-28, lean=5, move=(0.3, 0.4, -2.6), hand_r=(1.4, 7.4, 1.4), blade=(0.10, 0.66, 0.74), edge=None),
        move(0.05, "line", turn=-46, lean=4, move=(0.8, 0.4, -2.8), hand_r=(1.4, 7.0, 2.2), blade=(0.62, 0.40, 0.67)),
        move(0.14, "out", turn=-52), rest(0.28)]),
    # the roof gives way under the blow, the knees with it
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-12, lean=0, move=(0.1, -2.4, -4.4), hand_r=(2.0, 5.2, 2.0), foot_r=(3.8, -5.8, 0, -55)),
        move(0.09, "out", lean=-3, move=(0.1, -2.8, -4.8), hand_r=(2.0, 5.0, 1.8)),
        move(0.18, "smooth", **ROOF, foot_r=(3.8, -4.8, 0, -60)), move(0.10, "smooth", move=(0, -0.9, -3.0))]),
    # from where it slid along their weapon, the blade is already across them
    PLAIN + "/counter": (PLAIN + "/guard", False, [
        move(0.08, "smooth", seen=5, turn=-58, lean=18, side=8, move=(2.0, 0.6, -5.0), hand_r=(0.8, 6.0, -2.4), blade=(0.70, -0.68, 0.10), edge=None),
        move(0.05, "in", seen=7, turn=-4, lean=24, side=4, move=(2.0, 5.0, -5.0), hand_r=(0.8, 8.4, -1.4), blade=(0.28, 0.96, 0.03), edge=(-0.96, 0.28, 0), foot_r=(4.4, 9.0, 0.8, -10)),
        move(0.05, "line", seen=7, turn=62, lean=24, side=-6, move=(1.6, 7.6, -6.0), hand_r=(0.6, 7.8, -1.8), blade=(-0.92, 0.38, 0.05), edge=(-0.38, -0.92, 0), foot_r=(4.4, 13.0, 0, 5), foot_l=(-2.6, -2.4, 0, 40)),
        move(0.08, "out", turn=84, side=-8, blade=(-0.84, -0.53, 0.10), edge=None),
        move(0.24, "smooth", lean=23), rest(0.44)]),
    # someone is broken: a breath, one cut through them, a long silence; then the blood is flicked off the blade
    PLAIN + "/execution": (STANCE, False, [
        move(0.15, "smooth", seen=6, turn=-80, lean=18, side=6, move=(1.2, -2.4, -5.8), hand_r=(0.6, 5.8, -3.6), blade=(0.56, -0.82, 0.10), foot_l=(-2.8, 5.6, 0, 0)),
        move(0.08, "smooth", lean=20, move=(1.2, -2.6, -6.2)),
        move(0.05, "in", seen=7, turn=-4, lean=24, side=0, move=(0.4, 3.4, -5.0), hand_r=(0.8, 8.4, -1.6), blade=(0.28, 0.96, 0.08), edge=(-0.95, 0.27, 0.15), foot_r=(3.6, 7.6, 1.0, -10)),
        move(0.05, "line", seen=7, turn=64, lean=24, side=-8, move=(0, 6.2, -6.2), hand_r=(0.6, 7.8, -0.8), blade=(-0.90, 0.40, 0.20), edge=(-0.40, -0.90, 0.1), foot_r=(3.6, 11.0, 0, 5), foot_l=(-3.2, -3.4, 0, 40)),
        move(0.08, "out", turn=86, side=-10, blade=(-0.80, -0.55, 0.24), edge=None),
        move(0.50, "smooth", lean=22),
        move(0.12, "in", seen=6, turn=0, lean=6, side=0, move=(0, 3.0, -3.0), hand_r=(7.0, 6.0, -5.0), blade=(0.62, 0.60, -0.50), both=0.0, hand_l=ON_SCABBARD, foot_r=(3.4, 7.0, 0, -10)),
        move(0.27, "smooth", lean=5), rest(0.40)]),
    # both feet leave the ground behind the blade
    PLAIN + "/ender_rise": (STANCE, False, [
        move(0.28, "smooth", seen=9, turn=-54, lean=34, side=6, move=(1.0, -1.0, -7.6), hand_r=(0.6, 6.0, -5.4), blade=(0.62, -0.74, -0.26), foot_l=(-3.0, 5.0, 0, 0)),
        move(0.08, "smooth", lean=36, move=(1.0, -1.2, -8.0)),
        move(0.05, "in", seen=5, turn=-4, lean=14, side=0, move=(0, 4.0, -3.0), hand_r=(0.8, 8.6, -2.0), blade=(0.06, 0.98, -0.18), edge=(0, 0.18, 0.98), foot_r=(3.2, 3.0, 1.4, -20)),
        move(0.06, "line", seen=-3, turn=16, lean=-12, move=(-0.2, 6.2, 3.6), hand_r=(0.8, 6.6, 6.0), blade=(-0.10, 0.30, 0.95), edge=(0, -0.95, 0.30), foot_r=(3.0, 7.4, 7.0, 0), foot_l=(-2.4, 4.8, 3.0, 15)),
        move(0.10, "out", turn=20, lean=-18, move=(-0.2, 6.4, 4.0), hand_r=(0.8, 4.8, 7.4), blade=(-0.12, -0.36, 0.92), edge=None),
        move(0.16, "smooth", lean=-15, move=(-0.2, 6.2, 0.0), foot_r=(3.0, 7.0, 0, -10), foot_l=(-2.6, 3.4, 0, 15)), rest(0.44)]),
    # from above the right shoulder to the left foot, both feet flying ahead: it drives them away
    PLAIN + "/ender_repel": (STANCE, False, [
        move(0.28, "smooth", seen=-1, turn=-62, lean=-8, side=8, move=(1.4, -3.4, -4.4), hand_r=(1.0, 5.4, 4.6), blade=(0.34, -0.74, 0.58), foot_l=(-2.6, 3.4, 1.8, 0), foot_r=(3.8, -5.0, 0, -65)),
        move(0.08, "smooth", lean=-10, move=(1.4, -3.8, -4.8)),
        move(0.05, "in", seen=2, turn=-4, lean=20, side=0, move=(0, 5.6, -4.0), hand_r=(0.8, 8.6, 0.8), blade=(0.10, 0.92, 0.38), edge=(-0.55, 0.35, -0.76), foot_l=(-3.0, 11.0, 1.4, 5), foot_r=(3.6, -3.0, 1.0, -45)),
        move(0.05, "line", seen=8, turn=40, lean=36, side=-12, move=(-0.8, 9.6, -7.0), hand_r=(0.6, 7.4, -4.6), blade=(-0.66, 0.66, -0.36), edge=(-0.6, -0.2, -0.77), foot_l=(-3.6, 15.0, 0, 10), foot_r=(3.6, -1.6, 0, -40)),
        move(0.09, "out", seen=9, turn=54, lean=39, side=-14, move=(-0.8, 10.0, -7.8), blade=(-0.88, 0.24, -0.40), edge=None),
        move(0.26, "smooth", seen=9, lean=38), rest(0.46)]),
    # one whole turn on the heels, the blade at the height of the knees
    PLAIN + "/ender_sweep": (STANCE, False, [
        move(0.28, "smooth", seen=8, spin=-50, turn=-70, lean=24, side=6, move=(0.8, -0.8, -7.0), hand_r=(0.6, 6.0, -4.2), blade=(0.72, -0.68, -0.05), foot_l=(-3.0, 4.6, 0, 0), foot_r=(3.8, -4.4, 0, -55)),
        move(0.08, "smooth", lean=26, move=(0.8, -1.0, -7.4)),
        move(0.08, "in", seen=8, spin=140, turn=-6, lean=26, side=0, move=(0, 1.6, -6.8), hand_r=(0.8, 8.4, -3.0), blade=(0.24, 0.97, -0.05), edge=(-0.97, 0.24, 0), foot_r=(3.4, 0.6, 1.0, -30)),
        move(0.07, "line", seen=8, spin=360, turn=62, lean=28, side=-8, move=(-0.4, 2.6, -7.4), hand_r=(0.6, 7.8, -3.4), blade=(-0.91, 0.40, -0.06), edge=(-0.40, -0.91, 0), foot_r=(3.6, 6.0, 0, 0), foot_l=(-4.2, -3.6, 0, 45)),
        move(0.10, "out", seen=8, turn=82, side=-10, blade=(-0.86, -0.50, 0.0), edge=None),
        move(0.24, "smooth", seen=8, lean=27), rest(0.46)]),
    # off the ground, both hands still on the handle: a flat line, a whole turn, and the one that brings them down
    PLAIN + "/air_1": (STANCE, False, [
        move(0.10, "smooth", turn=-66, lean=4, side=6, move=(0.6, 0, 1.0), hand_r=(0.8, 6.0, -1.6), blade=(0.66, -0.72, 0.22), **UP),
        move(0.05, "in", turn=-6, lean=18, side=0, move=(0, 2.4, 0.6), hand_r=(0.8, 8.4, -1.0), blade=(0.24, 0.97, 0.04), edge=(-0.96, 0.26, 0)),
        move(0.05, "line", turn=54, lean=22, side=-8, move=(0, 3.4, 0.2), hand_r=(0.6, 7.8, -1.8), blade=(-0.90, 0.42, 0.06), edge=(-0.42, -0.90, 0)),
        move(0.07, "out", turn=70, blade=(-0.94, -0.32, 0.08), edge=None),
        move(0.18, "smooth", lean=20), rest(0.34)]),
    PLAIN + "/air_2": (PLAIN + "/air_1", False, [
        move(0.10, "smooth", spin=-80, turn=56, lean=16, side=0, move=(0, 2.0, 1.0), hand_r=(0.4, 6.6, -2.8), blade=(-0.94, 0.10, -0.20), **UP),
        move(0.07, "in", spin=-250, turn=6, lean=12, move=(0, 2.4, 1.2), hand_r=(0.8, 8.4, -1.0), blade=(-0.05, 1.0, 0.05), edge=(1, 0, 0)),
        move(0.05, "line", spin=-360, turn=-44, lean=10, side=8, move=(0, 3.0, 0.8), hand_r=(1.2, 7.4, 1.2), blade=(0.88, 0.40, 0.26), edge=(0.40, -0.92, 0)),
        move(0.07, "out", turn=-58, blade=(0.92, -0.26, 0.30), edge=None),
        move(0.18, "smooth", lean=9), rest(0.36)]),
    PLAIN + "/air_slam": (STANCE, False, [
        move(0.14, "smooth", seen=-2, turn=-10, lean=-22, nod=8, move=(0, -1.6, 2.0), hand_r=(0.8, 5.0, 7.2), blade=(0.03, -0.70, 0.71), foot_r=(2.6, -6.0, 4.6, -10), foot_l=(-2.4, -5.0, 5.4, 10)),
        move(0.05, "smooth", lean=-26),
        move(0.06, "in", seen=2, turn=-6, lean=14, nod=0, move=(0, 2.4, 1.0), hand_r=(0.8, 8.4, 2.0), blade=(0, 0.80, 0.60), edge=(0, 0.6, -0.8), foot_r=(2.8, -3.0, 3.0, -20), foot_l=(-2.4, 5.0, 4.0, 0)),
        move(0.05, "line", seen=8, turn=0, lean=38, nod=-8, move=(0, 4.4, -4.6), hand_r=(0.6, 7.2, -5.0), blade=(0, 0.97, -0.24), edge=(0, -0.24, -0.97), foot_l=(-2.8, 9.0, 1.0, 0), foot_r=(3.4, -3.6, 1.0, -40)),
        move(0.10, "out", seen=9, lean=43, move=(0, 4.8, -7.6), blade=(0, 0.98, -0.18), edge=None, foot_l=(-2.8, 9.6, 0, 0), foot_r=(3.6, -4.0, 0, -40)),
        move(0.28, "smooth", seen=9, lean=42), rest(0.46)]),
}

# ------------------------------------------------------------------ the sheathed lightning: the blade sleeps, and is only seen where it has been

# the blade in the scabbard, for someone who looks out of the chest: from the hand to the left, down and behind
AXIS = (-0.72, -0.64, -0.26)
BLADE, GUARD = 23.0, 3.8                 # of the blade, and from the fist to the mouth of the scabbard when it is in


def world(p, way):
    return rig.turn(rig.euler(p["lean"], p["side"], p["turn"]), rig.unit(way))


def held(p, hand=(0.5, 5.8, -5.0), axis=AXIS, deep=1.0, left=None):
    """The hands of a body that leans so: the right one on the handle, the left one around the mouth of the scabbard, the edge to the sky."""
    blade = world({"side": 0, **p}, axis)
    low = -5.4 - p.get("move", (0, 0, -5.4))[2] + 0.1 * (p.get("lean", 30) - 30) - 0.9 * (hand[2] + 5)
    return dict(p, seen=round(7 + low, 2), hand_r=hand, blade=blade, edge=rig.unit(rig.square((0, 0, 1), blade)), exact=True, both=1.0, sheath=deep,
                apart=left if left is not None else GUARD + 1.6 + (1 - deep) * BLADE)


DRAWN = dict(both=0.0, hand_l=ON_SCABBARD, sheath=0.0, exact=False, apart=-2.6)     # the left hand pulls the scabbard back
TWO = dict(both=1.0, sheath=0.0, exact=False, apart=-2.6)
CROUCH = dict(turn=40, lean=30, side=0, nod=4, move=(-0.4, 0.4, -5.4), foot_r=(3.0, 6.4, 0, -5), foot_l=(-3.4, -4.6, 0, 50))
SHEATHED = {**STANCE, **held(CROUCH)}


def sheathing(body, bring=0.20, slide=0.26):
    """The point finds the mouth of the scabbard, then the whole blade goes home."""
    return [move(bring, "smooth", **held(body, hand=(9.0, 7.6, -3.0), axis=(-0.90, -0.36, -0.24), deep=0.30, left=14.0)),
            move(slide, "out", **held(body))]


def crouch(**changes):
    return {**CROUCH, **changes}


def draws(first, gather, still, blow, body, back=0.34, **deep):
    """A draw: the body coils on the scabbard, all is still, the blow, then the blade goes back in by itself."""
    return (first, False, [move(gather, "smooth", **held(crouch(**deep))), move(still, "smooth"), *blow, *sheathing(body), rest(back)])


LOW = dict(turn=52, lean=36, move=(-0.6, -0.4, -7.0), foot_l=(-3.6, -5.4, 0, 55))
AFTER = crouch(move=(-0.2, 5.0, -4.4), lean=20, turn=24, foot_r=(3.0, 11.0, 0, -5), foot_l=(-3.4, -1.0, 0, 45))

ANIMS |= {
    STYLE + "/stance": (SHEATHED, True, [move(1.5, lean=31.5, move=(-0.4, 0.4, -5.8)), rest(1.5)]),
    # 1 the draw: one flat line to the right, the body gliding under it
    STYLE + "/strike_1": draws(SHEATHED, 0.13, 0.07, [
        move(0.05, "in", seen=8, turn=6, lean=28, nod=0, move=(0, 4.0, -5.8), hand_r=(5.0, 8.4, -1.6), blade=(-0.34, 0.94, 0.0), edge=(0.94, 0.34, 0), foot_r=(3.0, 11.0, 1.0, -5), **DRAWN),
        move(0.05, "line", seen=8, turn=-50, lean=24, side=8, move=(0.4, 7.0, -6.6), hand_r=(11.6, 5.6, 0.6), blade=(0.92, 0.38, 0.06), edge=(0.38, -0.92, 0), foot_r=(3.4, 14.6, 0, -5), foot_l=(-3.4, -2.6, 0, 40)),
        move(0.08, "out", turn=-64, side=12, move=(0.6, 7.2, -7.0), hand_r=(13.0, 2.6, 0.8), blade=(0.93, -0.35, 0.10), edge=None),
        move(0.22, "smooth", lean=23)], AFTER, **LOW),
    # 2 the left hand joins it above the head, and it falls
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.15, "smooth", seen=-2, turn=-20, lean=-12, side=2, nod=6, move=(0.2, 6.6, -1.6), hand_r=(0.8, 5.0, 7.2), blade=(0.10, -0.60, 0.79), foot_l=(-2.6, 7.0, 2.0, 0), **TWO),
        move(0.06, "smooth", lean=-15),
        move(0.05, "in", seen=1, turn=-4, lean=16, side=0, nod=0, move=(0, 10.0, -3.6), hand_r=(0.8, 8.4, 1.2), blade=(-0.04, 0.88, 0.47), edge=(-0.1, 0.47, -0.88), foot_l=(-3.0, 15.0, 0.8, 0)),
        move(0.05, "line", seen=9, turn=16, lean=36, side=-4, nod=-8, move=(-0.4, 12.4, -7.0), hand_r=(0.6, 7.2, -5.0), blade=(-0.30, 0.93, -0.20), edge=(-0.2, -0.2, -0.96), foot_l=(-3.4, 18.0, 0, 5), foot_r=(3.4, 3.0, 0, -30)),
        move(0.08, "out", seen=10, turn=20, lean=40, move=(-0.4, 12.8, -7.8), blade=(-0.38, 0.91, -0.17), edge=None),
        move(0.20, "smooth", seen=10, lean=39), *sheathing(crouch(move=(-0.2, 11.0, -5.0), foot_r=(3.0, 9.0, 0, -5), foot_l=(-3.4, 6.0, 0, 40))), rest(0.34)]),
    # 3 one hand again: from the ground on the left to the sky on the right, the whole side of the body behind it
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.13, "smooth", seen=10, turn=62, lean=40, side=-8, move=(-1.0, 11.0, -8.0), hand_r=(-0.6, 6.2, -5.4), blade=(-0.86, -0.44, -0.24), **TWO),
        move(0.06, "smooth", lean=42),
        move(0.05, "in", seen=7, turn=12, lean=18, side=0, move=(0, 13.6, -5.0), hand_r=(5.0, 8.2, -2.4), blade=(-0.34, 0.93, -0.12), edge=(0.66, 0.30, 0.69), foot_r=(3.2, 14.0, 1.6, -5), **DRAWN),
        move(0.05, "line", seen=0, turn=-40, lean=2, side=14, move=(0.8, 15.4, -4.0), hand_r=(10.8, 4.6, 5.4), blade=(0.66, 0.30, 0.69), edge=(0.5, -0.86, 0.1), foot_r=(3.6, 20.0, 0, -5), foot_l=(-3.4, 5.4, 0, 35)),
        move(0.08, "out", seen=0, turn=-58, lean=-4, side=18, move=(1.0, 15.6, -4.2), hand_r=(12.0, 1.0, 6.6), blade=(0.76, -0.30, 0.58), edge=None),
        move(0.22, "smooth", lean=-3), *sheathing(crouch(move=(-0.2, 12.0, -4.4), lean=20, foot_r=(3.0, 17.0, 0, -5), foot_l=(-3.4, 6.0, 0, 40))), rest(0.34)]),
    # 4 the blade goes home, all is still; then the longest draw, the body lying on its front leg
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        *sheathing(crouch(**{**LOW, "move": (-0.6, 11.0, -6.4), "foot_r": (3.0, 17.0, 0, -5), "foot_l": (-3.4, 6.0, 0, 50)}), 0.15, 0.13),
        move(0.12, "smooth"),
        move(0.05, "in", seen=9, turn=4, lean=36, nod=-4, move=(0, 17.0, -7.0), hand_r=(5.0, 8.4, -2.0), blade=(-0.30, 0.95, -0.04), edge=(0.95, 0.30, 0), foot_r=(3.0, 23.0, 1.4, -5), **DRAWN),
        move(0.05, "line", seen=9, turn=-56, lean=33, side=12, move=(0.4, 21.0, -8.6), hand_r=(12.0, 5.2, 1.0), blade=(0.92, 0.37, 0.12), edge=(0.37, -0.92, 0), foot_r=(3.6, 28.6, 0, -5), foot_l=(-3.6, 9.0, 0, 45)),
        move(0.09, "out", seen=9, turn=-74, side=18, move=(0.6, 21.4, -9.0), hand_r=(13.4, 1.6, 1.6), blade=(0.86, -0.48, 0.18), edge=None),
        move(0.36, "smooth", lean=32), *sheathing(crouch(move=(-0.2, 17.0, -5.6), foot_r=(3.0, 24.0, 0, -5), foot_l=(-3.4, 12.0, 0, 45)), 0.22, 0.30), rest(0.40)]),
    # nothing moves but the thumb that frees the guard; then from the hip to the sky, a stride further than anyone thought
    STYLE + "/heavy": (SHEATHED, False, [
        move(0.28, "smooth", **held(crouch(**{**LOW, "turn": 60, "lean": 42, "move": (-0.8, -1.4, -8.0), "foot_r": (3.0, 6.8, 0, -5), "foot_l": (-3.8, -7.0, 0, 60)}))),
        move(0.18, "smooth"),
        move(0.05, "in", seen=8, turn=8, lean=26, nod=0, move=(0, 7.0, -6.4), hand_r=(5.0, 8.4, -2.0), blade=(-0.32, 0.94, -0.08), edge=(0.80, 0.30, 0.52), foot_r=(3.0, 14.0, 1.6, -5), **DRAWN),
        move(0.05, "line", seen=2, turn=-48, lean=10, side=14, move=(0.6, 11.6, -6.6), hand_r=(11.4, 4.8, 4.6), blade=(0.74, 0.36, 0.57), edge=(0.5, -0.86, 0.1), foot_r=(3.6, 20.0, 0, -5), foot_l=(-3.6, -1.0, 0, 45)),
        move(0.09, "out", seen=1, turn=-70, lean=4, side=20, move=(0.8, 12.0, -7.0), hand_r=(12.2, 0.8, 6.4), blade=(0.80, -0.40, 0.45), edge=None),
        move(0.40, "smooth", lean=5), *sheathing(crouch(move=(-0.2, 8.0, -5.4), foot_r=(3.0, 15.0, 0, -5), foot_l=(-3.4, 2.0, 0, 45)), 0.24, 0.34), rest(0.42)]),
    # the blade half out, a bar of steel between both fists
    STYLE + "/guard": (SHEATHED, False, [
        move(0.10, "out", **held(dict(turn=6, lean=8, nod=0, move=(0, -0.8, -3.6)), hand=(2.6, 7.4, 1.8), axis=(-0.76, -0.02, -0.65), deep=0.62)),
        move(0.40, "smooth", move=(0, -0.9, -3.8))]),
    # a snap of the handle to the left, then to the right: the blade answers and is home again
    STYLE + "/deflect_1": (STYLE + "/guard", False, [
        move(0.05, "in", **held(dict(turn=22, lean=12, move=(-0.3, 0.6, -3.8)), hand=(1.0, 8.2, 1.0), axis=(-0.80, 0.10, -0.58), deep=0.45)),
        move(0.09, "out", **held(dict(turn=30, lean=14, move=(-0.4, 1.0, -4.0)), hand=(0.2, 7.8, -0.4), axis=(-0.80, -0.20, -0.56), deep=0.70)),
        move(0.12, "smooth"), rest(0.26)]),
    STYLE + "/deflect_2": (STYLE + "/guard", False, [
        move(0.05, "in", **held(dict(turn=-14, lean=8, move=(0.3, 0.6, -3.6)), hand=(4.4, 7.2, 2.6), axis=(-0.72, 0.10, -0.68), deep=0.45)),
        move(0.09, "out", **held(dict(turn=-24, lean=8, move=(0.6, 0.8, -3.8)), hand=(5.0, 6.6, 2.8), axis=(-0.76, 0.10, -0.64), deep=0.70)),
        move(0.12, "smooth"), rest(0.26)]),
    STYLE + "/guard_hit": (STYLE + "/guard", False, [
        move(0.05, "in", **held(dict(turn=4, lean=0, nod=0, move=(0, -2.6, -4.6)), hand=(2.6, 6.2, 1.2), axis=(-0.76, -0.02, -0.65), deep=0.62), foot_l=(-3.4, -6.0, 0, 50)),
        move(0.09, "out", move=(0, -3.0, -5.0)),
        move(0.18, "smooth", **held(dict(turn=6, lean=8, nod=0, move=(0, -0.8, -3.6)), hand=(2.6, 7.4, 1.8), axis=(-0.76, -0.02, -0.65), deep=0.62), foot_l=(-3.4, -4.6, 0, 50)),
        move(0.10, "smooth", move=(0, -0.9, -3.8))]),
    # the half-drawn blade leaves the rest of its scabbard in the wound
    STYLE + "/counter": (STYLE + "/guard", False, [
        move(0.08, "smooth", **held(crouch(turn=50, lean=30, move=(-1.6, 1.0, -6.0)), deep=0.9)),
        move(0.05, "in", seen=8, turn=4, lean=26, nod=0, move=(-1.6, 6.0, -5.8), hand_r=(5.0, 8.4, -1.6), blade=(-0.30, 0.95, 0.0), edge=(0.95, 0.30, 0), foot_r=(2.4, 12.0, 1.0, -5), **DRAWN),
        move(0.05, "line", seen=8, turn=-52, lean=24, side=10, move=(-1.4, 9.4, -6.8), hand_r=(11.8, 5.4, 0.4), blade=(0.93, 0.36, 0.0), edge=(0.36, -0.93, 0), foot_r=(2.6, 16.6, 0, -5), foot_l=(-4.0, -1.4, 0, 45)),
        move(0.08, "out", turn=-70, side=14, hand_r=(13.2, 2.0, 0.4), blade=(0.88, -0.46, 0.04), edge=None),
        move(0.24, "smooth", lean=23), *sheathing(crouch(move=(-0.4, 6.0, -5.0), foot_r=(3.0, 12.0, 0, -5), foot_l=(-3.4, 0.0, 0, 45))), rest(0.34)]),
    # through the one who is broken; then the blade goes back in, slowly, and they fall
    STYLE + "/execution": (SHEATHED, False, [
        move(0.15, "smooth", **held(crouch(**LOW))), move(0.08, "smooth"),
        move(0.05, "in", seen=8, turn=6, lean=28, nod=0, move=(0.6, 3.6, -6.0), hand_r=(5.0, 8.4, -1.6), blade=(-0.34, 0.94, 0.04), edge=(0.92, 0.34, 0.2), foot_r=(4.0, 9.0, 1.0, -5), **DRAWN),
        move(0.05, "line", seen=7, turn=-50, lean=18, side=10, move=(0.8, 6.4, -6.4), hand_r=(11.6, 5.2, 2.4), blade=(0.88, 0.38, 0.28), edge=(0.38, -0.92, 0), foot_r=(4.2, 12.6, 0, -5), foot_l=(-3.4, -2.6, 0, 40)),
        move(0.08, "out", turn=-68, side=14, hand_r=(12.8, 1.8, 3.0), blade=(0.86, -0.42, 0.28), edge=None),
        move(0.36, "smooth", lean=17),
        *sheathing(crouch(turn=30, lean=10, move=(0.2, 3.4, -3.0), foot_r=(3.4, 7.4, 0, -5), foot_l=(-3.2, -2.6, 0, 40)), 0.20, 0.38), rest(0.35)]),
    # drawn straight up, from the heels to the sky, both feet off the ground
    STYLE + "/ender_rise": (SHEATHED, False, [
        move(0.26, "smooth", **held(crouch(turn=48, lean=44, move=(-0.4, 0.4, -9.0)))), move(0.10, "smooth"),
        move(0.05, "in", seen=7, turn=12, lean=14, nod=0, move=(0, 4.4, -3.4), hand_r=(4.6, 8.4, -2.6), blade=(-0.14, 0.97, -0.20), edge=(0.2, 0.2, 0.96), foot_r=(3.0, 9.0, 1.6, -5), **DRAWN),
        move(0.06, "line", seen=-2, turn=-16, lean=-12, side=4, move=(0.2, 6.6, 3.6), hand_r=(6.0, 5.4, 7.4), blade=(0.10, 0.26, 0.96), edge=(0.1, -0.95, 0.30), foot_r=(3.0, 10.6, 5.0, 0), foot_l=(-2.8, 3.0, 3.6, 25)),
        move(0.10, "out", turn=-24, lean=-18, move=(0.2, 6.8, 4.0), hand_r=(6.6, 3.0, 8.6), blade=(0.16, -0.40, 0.90), edge=None),
        move(0.18, "smooth", lean=-15, move=(0.2, 6.6, -0.6), foot_r=(3.0, 10.0, 0, -10), foot_l=(-3.0, 1.6, 0, 30)), *sheathing(crouch(move=(-0.4, 4.0, -4.4), foot_r=(3.0, 10.0, 0, -5), foot_l=(-3.4, -1.0, 0, 45))), rest(0.36)]),
    # a whole turn, blade in; it only comes out at the end of it, with all the weight that turns
    STYLE + "/ender_repel": (SHEATHED, False, [
        move(0.26, "smooth", spin=60, **held(crouch(turn=54, lean=34, move=(-0.6, -1.0, -7.0)))), move(0.10, "smooth"),
        move(0.09, "in", seen=8, spin=-250, turn=10, lean=24, nod=0, move=(0, 5.0, -4.6), hand_r=(5.0, 8.4, -1.2), blade=(-0.36, 0.93, 0.04), edge=(0.93, 0.36, 0), foot_r=(3.2, 9.0, 2.0, -5), foot_l=(-3.2, 1.0, 1.0, 20), **DRAWN),
        move(0.06, "line", seen=8, spin=-360, turn=-52, lean=22, side=10, move=(0.6, 9.0, -6.6), hand_r=(11.8, 5.2, 1.4), blade=(0.91, 0.38, 0.16), edge=(0.38, -0.92, 0), foot_r=(3.6, 16.4, 0, -5), foot_l=(-3.6, -1.6, 0, 45)),
        move(0.09, "out", turn=-70, side=15, hand_r=(13.0, 1.8, 2.0), blade=(0.88, -0.42, 0.20), edge=None),
        move(0.26, "smooth", lean=21), *sheathing(crouch(move=(-0.2, 6.0, -5.0), foot_r=(3.0, 12.0, 0, -5), foot_l=(-3.4, 0.0, 0, 45))), rest(0.36)]),
    # the body drops on its left knee and the draw passes at the height of the ankles
    STYLE + "/ender_sweep": (SHEATHED, False, [
        move(0.26, "smooth", **held(crouch(turn=58, lean=40, move=(-0.4, 0.0, -9.4), foot_r=(3.4, 7.0, 0, -5), foot_l=(-3.6, -6.4, 0, 40)))), move(0.10, "smooth"),
        move(0.05, "in", seen=11, turn=6, lean=42, nod=-6, move=(0, 3.6, -9.8), hand_r=(5.0, 7.8, -3.4), blade=(-0.34, 0.93, -0.14), edge=(0.93, 0.34, 0), foot_r=(3.8, 11.0, 0, -5), foot_l=(-3.6, -5.0, 0, 30), **DRAWN),
        move(0.06, "line", seen=11, turn=-58, lean=38, side=6, move=(0.4, 5.0, -10.0), hand_r=(11.4, 5.4, -2.4), blade=(0.93, 0.34, -0.12), edge=(0.34, -0.94, 0), foot_r=(4.0, 12.4, 0, -10)),
        move(0.10, "out", seen=11, turn=-76, hand_r=(12.6, 2.2, -2.0), blade=(0.90, -0.42, -0.08), edge=None),
        move(0.26, "smooth", seen=11, lean=37), *sheathing(crouch(move=(-0.4, 3.0, -7.0), foot_r=(3.0, 10.0, 0, -5), foot_l=(-3.4, -3.0, 0, 45))), rest(0.36)]),
    STYLE + "/chase": (SHEATHED, False, [
        move(0.06, "smooth", **held(crouch(move=(0, 0, -7.0), lean=36))),
        move(0.12, "out", **held(crouch(turn=34, lean=16, move=(0, 1.0, 2.0), foot_r=(2.6, 4.4, 7.4, 0), foot_l=(-2.6, -4.4, 1.0, 30)))),
        move(0.24, "smooth"), rest(0.36)]),
    STYLE + "/air_1": (SHEATHED, False, [
        move(0.10, "smooth", **held(crouch(turn=56, lean=26, move=(-0.4, 0, 1.0), foot_r=(2.6, 4.0, 7.0, 0), foot_l=(-2.6, -3.0, 4.0, 30)))),
        move(0.05, "in", turn=6, lean=20, nod=0, move=(0, 2.4, 0.6), hand_r=(5.0, 8.4, -1.0), blade=(-0.34, 0.94, 0.04), edge=(0.94, 0.34, 0), **DRAWN),
        move(0.05, "line", turn=-50, lean=18, side=8, move=(0, 3.4, 0.2), hand_r=(11.6, 5.4, 1.2), blade=(0.92, 0.36, 0.14), edge=(0.36, -0.93, 0)),
        move(0.07, "out", turn=-66, hand_r=(12.8, 2.0, 1.4), blade=(0.91, -0.38, 0.14), edge=None),
        move(0.18, "smooth", lean=17), rest(0.40)]),
    STYLE + "/air_2": (STYLE + "/air_1", False, [
        move(0.10, "smooth", spin=80, turn=-62, lean=12, side=4, move=(0, 2.0, 1.0), hand_r=(0.8, 6.2, -0.6), blade=(0.76, -0.60, 0.22), **TWO, **UP),
        move(0.07, "in", spin=250, turn=-6, lean=14, side=0, move=(0, 2.4, 1.2), hand_r=(0.8, 8.4, -0.6), blade=(0.22, 0.97, 0.05), edge=(-0.97, 0.22, 0)),
        move(0.05, "line", spin=360, turn=52, lean=18, side=-8, move=(0, 3.0, 0.8), hand_r=(0.6, 7.8, -1.6), blade=(-0.90, 0.42, 0.05), edge=(-0.42, -0.90, 0)),
        move(0.07, "out", turn=68, blade=(-0.94, -0.32, 0.08), edge=None),
        move(0.18, "smooth", lean=17), rest(0.40)]),
    STYLE + "/air_slam": (STYLE + "/air_2", *ANIMS[PLAIN + "/air_slam"][1:]),
    # one breath, crouched on the scabbard. Then they are on the other side, on one knee, and the blade goes home without hurry
    STYLE + "/martial": (SHEATHED, False, [
        move(0.26, "smooth", **held(crouch(**{**LOW, "turn": 58, "lean": 46, "move": (-0.8, -1.6, -8.8), "foot_r": (3.0, 7.0, 0, -5), "foot_l": (-3.8, -8.0, 0, 60)}))),
        move(0.34, "smooth"),
        move(0.05, "in", seen=9, turn=8, lean=40, nod=-6, move=(0, 5.0, -7.0), hand_r=(5.0, 8.4, -1.8), blade=(-0.34, 0.94, 0.0), edge=(0.94, 0.34, 0), foot_r=(3.0, 13.0, 2.0, -5), **DRAWN),
        move(0.10, "line", seen=9, turn=-54, lean=26, side=8, nod=-4, move=(0.4, 5.0, -8.4), hand_r=(12.0, 5.2, 1.2), blade=(0.93, 0.36, 0.06), edge=(0.36, -0.93, 0), foot_r=(3.4, 12.0, 0, -5), foot_l=(-3.4, -4.0, 0, 30)),
        move(0.12, "out", seen=9, turn=-70, lean=20, side=10, nod=-14, move=(0.4, 3.0, -9.4), hand_r=(13.4, 1.8, 1.4), blade=(0.90, -0.42, 0.10), edge=None, foot_r=(3.4, 9.6, 0, -5), foot_l=(-3.2, -5.0, 0, 20)),
        move(0.08, "smooth"),
        *sheathing(crouch(turn=34, lean=14, nod=-18, move=(0, 2.0, -8.8), foot_r=(3.4, 8.6, 0, -5), foot_l=(-3.2, -5.4, 0, 25)), 0.14, 0.16),
        move(0.45, "smooth", lean=16), rest(0.40)]),
    # the blade is home, the moon rises; then the body stands up through the blow, and the moon is in two
    STYLE + "/finale": (SHEATHED, False, [
        move(0.20, "out", **held(crouch(turn=30, lean=12, nod=-10, move=(0, 0, -9.0), foot_r=(3.4, 6.6, 0, -5), foot_l=(-3.2, -6.6, 0, 25)))),
        move(0.15, "smooth", **held(crouch(turn=46, lean=24, nod=0, move=(0, 0.6, -8.6), foot_r=(3.4, 6.6, 0, -5), foot_l=(-3.2, -6.6, 0, 40)))),
        move(0.05, "in", seen=7, turn=8, lean=24, move=(0, 5.6, -5.6), hand_r=(5.0, 8.4, -1.6), blade=(-0.34, 0.93, -0.10), edge=(0.80, 0.30, 0.52), foot_r=(3.2, 12.0, 1.4, -5), **DRAWN),
        move(0.05, "line", seen=1, turn=-48, lean=4, side=14, move=(0.6, 9.0, -5.0), hand_r=(11.0, 4.6, 5.6), blade=(0.68, 0.34, 0.65), edge=(0.5, -0.86, 0.1), foot_r=(3.6, 16.4, 0, -5), foot_l=(-3.6, -2.4, 0, 45)),
        move(0.09, "out", seen=0, turn=-70, lean=-4, side=20, move=(0.8, 9.4, -5.2), hand_r=(11.6, 0.6, 7.2), blade=(0.76, -0.40, 0.52), edge=None),
        move(0.60, "smooth", lean=-3),
        *sheathing(crouch(turn=30, lean=12, move=(0, 6.0, -3.4), foot_r=(3.2, 11.0, 0, -5), foot_l=(-3.4, 0.0, 0, 40)), 0.24, 0.40), rest(0.40)]),
    # it sinks as the moon comes up, and is wound tight once it is whole
    STYLE + "/finale_held": ((STYLE + "/finale", 2), False, [
        move(1.45, "smooth", turn=58, lean=32, nod=-8, move=(0, -0.6, -9.8), foot_l=(-3.6, -8.0, 0, 55)),
        move(0.08, "out", turn=64, lean=36, move=(0, -1.0, -10.2)), move(2.80, "smooth", lean=37)]),
}
for way, x, y, side in (("front", 0, 3, 0), ("back", 0, -3, 0), ("right", 2.6, 0, 14), ("left", -2.6, 0, -14)):
    ANIMS[f"{STYLE}/dodge_{way}"] = (SHEATHED, False, [
        move(0.10, "out", **held(crouch(side=side, move=(x, y * 0.8, -7.0), foot_r=(3.0 + max(0, x) * 1.6, 6.4 + y, 0, -5), foot_l=(-3.4 + min(0, x) * 1.6, -4.6 + y, 0, 50)))),
        move(0.16, "smooth", **held(crouch(side=side / 2, move=(x / 2, y * 0.4, -6.2)))), rest(0.24)])

BASES = [("sword", PLAIN), (PLAIN, STYLE)]
ONE_EDGE = {PLAIN}
SHEATHES = ("strike_1", "strike_2", "strike_3", "strike_4", "heavy", "counter", "ender_rise", "ender_repel", "ender_sweep")
# a blow of the lightning may be followed before the blade is home
RESTS = {f"{STYLE}/{name}": -4 for name in (*SHEATHES, "execution", "finale")}


def thread(at, size, roll, up=1.1, arc=200, ahead=0.0):
    """A hair of light far wider than the blade. `roll`: which way it is drawn, 0 to the right, 90 to the sky; without an arc, a straight line ahead."""
    return {"at": at, "kind": "thread", "size": size, "up": up, "roll": roll, "arc": arc, "ahead": ahead}


def spark(at, size=0.5):
    return {"at": at, "kind": "spark", "size": size}


SHOCKS = {
    PLAIN + "/strike_3": [thread(0.36, 2.9, 270, arc=150)],
    PLAIN + "/heavy": [thread(0.50, 3.6, 180, up=0.95, arc=210)],
    PLAIN + "/counter": [thread(0.12, 3.0, 180)],
    PLAIN + "/execution": [thread(0.27, 3.4, 176)],
    PLAIN + "/ender_rise": [thread(0.41, 3.2, 90, arc=170)],
    PLAIN + "/ender_repel": [thread(0.41, 3.4, 215, arc=190)],
    PLAIN + "/ender_sweep": [thread(0.46, 3.4, 180, up=0.4, arc=350)],
    PLAIN + "/air_slam": [thread(0.24, 3.2, 270, arc=170)],
    STYLE + "/strike_4": [spark(0.28, 0.35), thread(0.44, 3.6, 4, up=0.85, arc=210)],
    STYLE + "/heavy": [spark(0.42), thread(0.50, 4.2, 28, arc=220)],
    STYLE + "/counter": [thread(0.12, 3.2, 0)],
    STYLE + "/execution": [thread(0.27, 3.6, 12), spark(1.33, 0.3)],
    STYLE + "/ender_rise": [thread(0.41, 3.4, 90, arc=180)],
    STYLE + "/ender_repel": [thread(0.46, 3.6, 5, arc=260)],
    STYLE + "/ender_sweep": [thread(0.42, 3.6, 0, up=0.3, arc=230)],
    STYLE + "/air_slam": [thread(0.24, 3.2, 270, arc=170)],
    # the only thing seen of it is the line it leaves behind; then the click, and the wounds
    STYLE + "/martial": [spark(0.52), thread(0.74, 9.8, 0, up=1.0, arc=0, ahead=-9.4), spark(1.23, 0.4)],
    STYLE + "/finale_held": [{"at": 0.05, "kind": "still_moon", "size": 5.0}, spark(0.06, 0.4), spark(1.50, 1.1)],
    STYLE + "/finale": [{"at": 0.36, "kind": "moon_cut", "size": 5.0}, thread(0.40, 7.6, 30, arc=230), spark(1.76, 0.3)],
}
AWAY = {PLAIN + "/": 0.28}
HOLDS = {STYLE + "/finale": 2}
SLASHES = {STYLE + "/martial": 1.5, STYLE + "/finale": 2.2}

# ------------------------------------------------------------------ before the eyes: see Grip.java

# both fists before the right shoulder, the blade up and across a corner of the view; then a roof above it
HELD = dict(hand=[0.34, -0.46, -0.76], blade=[-0.20, 0.92, -0.34], edge=[-0.15, 0, -1], elbow=[0.74, -0.78, -0.02], apart=-0.17)
ROOFED = dict(hand=[0.40, -0.38, -1.05], blade=[-0.92, 0.36, -0.12], edge=[0.36, 0.92, 0], elbow=[0.84, -0.76, -0.02], apart=-0.17)
# the handle alone, low before the belly, with the mouth of the scabbard and the hand that holds it
READY = dict(hand=[0.10, -0.47, -0.80], blade=[-0.74, -0.24, 0.62], edge=[0, 1, 0], elbow=[0.70, -0.80, -0.02], apart=0.26)
HALF_DRAWN = dict(hand=[0.42, -0.36, -1.08], blade=[-0.92, -0.34, 0.08], edge=[-0.34, 0.92, 0], elbow=[0.84, -0.74, -0.02], apart=0.66)
GRIPS = {PLAIN + "/stance": HELD, PLAIN + "/guard": ROOFED, STYLE + "/stance": READY, STYLE + "/guard": HALF_DRAWN}
