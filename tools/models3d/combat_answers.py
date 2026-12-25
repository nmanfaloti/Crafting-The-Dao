"""
What answers a blow just turned away: the counter of each style, from the guard where the deflection left the body. Told as in
combat_anims.py. Nothing gathers here: it is already past the enemy when they understand.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_moments import move, rest

SWORD = "sword"

ANIMS = {
    # the blade comes back from where it beat the blow away, flat across the chest, with a long step past the enemy
    SWORD + "/counter": (SWORD + "/guard", False, [
        move(0.08, "smooth", turn=44, lean=16, side=-4, move=(-0.8, 0.4, -3.6), hand_r=(-0.4, 6.8, -3.0), blade=(-0.94, 0.10, 0.06), edge=None, exact=False, both=0.6, hand_l=(-5.0, 5.4, -4.0)),
        move(0.05, "in", turn=2, lean=22, side=0, move=(0.2, 4.4, -4.4), hand_r=(3.4, 8.8, -1.6), blade=(-0.05, 1.0, 0.04), edge=(1, 0, 0), both=0.0, hand_l=(-6.6, 5.0, -3.4), foot_r=(3.2, 7.0, 1.0, -5)),
        move(0.05, "line", turn=-46, lean=24, side=10, move=(1.0, 6.4, -5.6), hand_r=(11.4, 5.6, -0.4), blade=(0.93, 0.34, 0.10), edge=(0.34, -0.93, 0), hand_l=(-10.8, 4.0, -4.6), foot_r=(3.4, 11.4, 0, 0), foot_l=(-3.2, -3.4, 0, 35)),
        move(0.08, "out", turn=-60, lean=26, side=14, move=(1.2, 6.8, -6.2), hand_r=(12.8, 2.2, -0.4), blade=(0.90, -0.40, 0.14), edge=None, hand_l=(-12.0, 0.8, -5.4)),
        move(0.22, "smooth", lean=25), rest(0.40)]),
    # a needle: the body slides aside of the blow and the point is already there, all in one line
    swallow.STYLE + "/counter": (swallow.STYLE + "/guard", False, [
        move(0.06, "smooth", turn=-70, lean=2, side=8, move=(2.2, -1.6, -4.0), hand_r=(9.4, 1.6, 3.0), blade=(-0.10, 0.99, 0.02), edge=None, exact=False, hand_l=(-10.8, 5.2, 0.6)),
        move(0.05, "in", seen=2, turn=-24, lean=18, side=0, move=(1.2, 3.6, -3.6), hand_r=(6.8, 7.0, 0.4), blade=(-0.02, 1, 0.04), hand_l=(-10.8, 2.0, 0.6), foot_l=(-1.8, 9.0, 0.8, 0)),
        move(0.04, "line", seen=5, turn=14, lean=27, side=-4, move=(0.6, 6.4, -5.6), hand_r=(5.8, 8.8, 1.6), blade=(0, 1, 0.02), hand_l=(-12.2, -3.2, 2.4), foot_l=(-2.2, 13.0, 0, 0), foot_r=(2.6, -4.2, 0, -55)),
        move(0.08, "out", seen=5, turn=18, lean=29, move=(0.6, 6.8, -6.2), hand_l=(-11.6, -4.0, 3.0)),
        move(0.20, "smooth", seen=5, lean=28), rest(0.36)]),
    # the butt of the shaft drives the weapon aside, and the point falls from above on the same turn of the hips
    spear.PLAIN + "/counter": (spear.PLAIN + "/guard", False, [
        move(0.08, "smooth", seen=3, turn=-58, lean=-2, side=4, move=(0.6, -1.0, -2.6), hand_r=(4.6, 2.2, -1.6), blade=(0.40, 0.10, 0.91), edge=None, apart=7.0, along=14.0),
        move(0.06, "in", seen=3, turn=-14, lean=18, side=0, move=(0, 4.0, -4.0), hand_r=(2.6, 4.8, -2.4), blade=(0.10, 0.92, 0.38), edge=(-0.5, 0.3, -0.8), apart=5.0, along=17.0, foot_l=(-2.6, 9.6, 0.8, 0)),
        move(0.05, "line", seen=3, turn=22, lean=30, side=-6, move=(-0.4, 6.2, -6.0), hand_r=(1.2, 3.6, -5.0), blade=(-0.34, 0.92, -0.20), edge=(-0.6, -0.4, -0.7), foot_l=(-2.8, 12.0, 0, 5), foot_r=(3.4, -3.0, 0, -35)),
        move(0.09, "out", seen=3, turn=30, lean=33, move=(-0.5, 6.6, -6.6), blade=(-0.52, 0.82, -0.22), edge=None),
        move(0.22, "smooth", seen=3, lean=32), rest(0.42)]),
    # the dragon bites back: under the blow, then from the ground through the chin with both legs
    spear.DRAGON + "/counter": (spear.DRAGON + "/guard", False, [
        move(0.08, "smooth", seen=8, turn=-66, lean=28, side=6, move=(0.8, 1.0, -7.2), hand_r=(4.0, 1.4, -5.8), blade=(0.08, 0.92, -0.38), edge=None, apart=6.0, along=16.0, foot_l=(-2.4, 7.0, 0, 0)),
        move(0.06, "in", seen=4, turn=-20, lean=10, side=0, move=(0, 5.6, -2.4), hand_r=(2.6, 4.8, -2.6), blade=(0.02, 0.92, 0.38), edge=(0, -0.38, 0.92), apart=5.0, foot_l=(-2.4, 11.0, 1.0, 0), foot_r=(3.0, 2.0, 1.4, -30)),
        move(0.05, "line", seen=-2, turn=10, lean=-12, move=(0, 7.4, 1.6), hand_r=(2.0, 4.6, 2.4), blade=(-0.10, 0.46, 0.88), edge=(0, -0.88, 0.46), foot_l=(-2.0, 11.4, 1.6, 0), foot_r=(2.4, 10.0, 6.4, 0)),
        move(0.09, "out", lean=-16, edge=None, move=(0, 7.6, 2.0)),
        move(0.18, "smooth", lean=-15), rest(0.40)]),
    # inside the arm that struck: the left hand holds it off and the right elbow opens into a straight fist at the heart
    fist.PLAIN + "/counter": (fist.PLAIN + "/guard", False, [
        move(0.07, "smooth", turn=-40, lean=8, move=(0.6, 0.4, -4.0), hand_r=(5.6, 0.6, -4.4), hand_l=(-6.0, 6.8, 3.0)),
        move(0.05, "in", seen=3, turn=20, lean=20, move=(0, 4.4, -4.6), hand_r=(8.4, 4.6, 0.6), hand_l=(-7.4, 3.0, 1.0), foot_l=(-2.4, 9.0, 0.6, 0)),
        move(0.04, "line", seen=5, turn=54, lean=26, side=-4, move=(-0.2, 6.6, -5.0), hand_r=(10.4, 6.0, 2.2), hand_l=(-7.0, -1.4, -3.4), foot_l=(-2.6, 11.4, 0, 10), foot_r=(3.6, -3.4, 0, -25)),
        move(0.08, "out", seen=5, turn=58, lean=28, move=(-0.2, 7.0, -5.4)),
        move(0.20, "smooth", lean=27), rest(0.40)]),
    # the elbow that splits the heart: no distance at all, the foot stamps and the whole side of the body goes in
    fist.EXTREMES + "/counter": (fist.EXTREMES + "/guard", False, [
        move(0.08, "smooth", seen=5, turn=-24, lean=20, move=(0, 1.4, -6.4), hand_r=(1.6, 5.0, -3.6), hand_l=(-6.4, 6.0, 1.6), foot_r=(3.0, 2.0, 2.4, -20)),
        move(0.05, "in", seen=5, turn=30, lean=18, move=(0, 5.4, -5.4), hand_r=(4.0, 5.6, 1.2), hand_l=(-6.0, 1.6, -3.0), foot_r=(2.8, 9.6, 0.6, 5), foot_l=(-3.2, 0.6, 0, 40)),
        move(0.04, "line", seen=5, turn=74, lean=16, side=6, move=(0, 8.0, -6.0), hand_r=(3.2, 6.2, 2.6), hand_l=(-8.6, -2.4, -4.6), foot_r=(2.8, 12.4, 0, 15), foot_l=(-3.6, -1.6, 0, 60)),
        move(0.08, "out", seen=5, turn=78, lean=16, move=(0, 8.4, -6.6)),
        move(0.24, "smooth", lean=15), rest(0.42)]),
}

PIERCES = {swallow.STYLE + "/counter", fist.PLAIN + "/counter", fist.EXTREMES + "/counter"}
FISTS = {fist.PLAIN + "/counter": "r", fist.EXTREMES + "/counter": "r"}
STOMPS = {fist.EXTREMES + "/counter": [0.17]}

# two great blows met: both push, neither gives way
ANIMS |= {
    SWORD + "/clash": (SWORD + "/guard", True, [
        move(0.10, "out", turn=-6, lean=20, side=0, move=(0, 1.6, -4.4), hand_r=(2.2, 7.6, -0.8), blade=(-0.36, 0.34, 0.87), edge=None, exact=False, both=1.0, foot_l=(-2.6, 6.4, 0, 0), foot_r=(3.6, -5.2, 0, -40)),
        move(0.25, "smooth", turn=-2, lean=24, move=(0, 2.6, -4.8), hand_r=(2.0, 7.8, -0.2)),
        move(0.25, "smooth", turn=-6, lean=20, move=(0, 1.6, -4.4), hand_r=(2.2, 7.6, -0.8))]),
    spear.PLAIN + "/clash": (spear.PLAIN + "/guard", True, [
        move(0.10, "out", turn=-10, lean=18, move=(0, 1.6, -4.4), hand_r=(4.8, 5.4, -3.6), blade=(-0.66, 0.26, 0.70), apart=11.0, along=10.0, foot_l=(-2.6, 6.8, 0, 0), foot_r=(3.6, -5.4, 0, -45)),
        move(0.25, "smooth", lean=22, move=(0, 2.6, -4.8), hand_r=(4.8, 5.8, -3.0)),
        move(0.25, "smooth", lean=18, move=(0, 1.6, -4.4), hand_r=(4.8, 5.4, -3.6))]),
    fist.PLAIN + "/clash": (fist.PLAIN + "/guard", True, [
        move(0.10, "out", turn=-4, lean=20, move=(0, 1.6, -4.6), hand_r=(1.8, 7.4, 1.6), hand_l=(-3.0, 7.0, 2.8), foot_l=(-2.6, 6.8, 0, 0), foot_r=(3.6, -5.2, 0, -40)),
        move(0.25, "smooth", lean=24, move=(0, 2.6, -5.0), hand_r=(1.8, 7.8, 2.0)),
        move(0.25, "smooth", lean=20, move=(0, 1.6, -4.6), hand_r=(1.8, 7.4, 1.6))]),
}
