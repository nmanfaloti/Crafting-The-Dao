"""
The daggers: one in each hand, the right one held as a sword, the left one with its blade under the fist. The hands never stop taking each
other's place, very near the enemy, then everything stops dead when both blades are planted. Told as in combat_anims.py, and combat_pair.py
for the left hand. What is not told here comes from the weapon in BASES: see combat_inherit.py. The hundred claws: combat_claws.py.
"""
import combat_claws as claws
from combat_moments import move, rest

PLAIN = "daggers"
STYLE = claws.STYLE

STANCE = dict(turn=-24, lean=20, side=0, nod=0, move=(0, 0.4, -4.4), hand_r=(5.2, 6.0, -4.4), blade=(-0.22, 0.86, 0.46), edge=None,
    hand_l=(-4.8, 6.2, -0.4), blade_l=(-0.78, 0.42, -0.46), edge_l=None, reverse_l=True, both=0.0, seen=0.0, exact=False,
    foot_r=(4.0, -5.0, 0, -45), foot_l=(-3.0, 5.0, 0, 0))
# the two blades crossed before the face
CROSSED = dict(turn=-4, lean=10, move=(0, -0.6, -4.6), hand_r=(3.2, 6.8, -0.6), blade=(-0.72, 0.12, 0.68), hand_l=(-3.0, 6.8, 3.6), blade_l=(0.72, 0.16, -0.68))
# where the blades wait while the body flies
ALOFT = dict(foot_r=(2.6, -2.0, 4.0, -20), foot_l=(-2.2, 4.0, 7.0, 0))

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(0.45, lean=22, move=(0, 0.6, -5.0), hand_l=(-4.8, 6.0, -0.8)), rest(0.45)]),
    # 1 the right one, from outside, across the belly; the step brings them against the enemy
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.09, "smooth", seen=2, turn=-52, lean=22, side=6, move=(1.0, 0.0, -5.4), hand_r=(10.0, 3.4, 0.4), blade=(0.66, 0.66, 0.30), hand_l=(-5.6, 6.2, 1.0), foot_l=(-3.0, 5.6, 0.8, 0)),
        move(0.04, "in", seen=3, turn=-6, lean=30, side=0, move=(0, 3.4, -6.0), hand_r=(6.0, 7.8, -0.4), blade=(-0.10, 0.99, 0.0), edge=(-1, 0, 0), foot_l=(-3.0, 9.6, 0, 0)),
        move(0.04, "line", seen=4, turn=36, lean=34, side=-8, move=(-0.6, 4.8, -6.6), hand_r=(0.6, 8.0, -1.8), blade=(-0.90, 0.42, -0.10), edge=(-0.4, -0.9, 0), hand_l=(-7.4, 2.0, 0.6), blade_l=(-0.86, -0.10, -0.50)),
        move(0.05, "out", seen=4, turn=44, lean=35, side=-10, hand_r=(-0.2, 7.4, -2.4), blade=(-0.97, 0.10, -0.12), edge=None),
        move(0.08, "smooth", seen=4, lean=34), rest(0.32)]),
    # 2 the left one leaves as the right one ends: a hook, the point first, into the side of the neck
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.09, "smooth", seen=2, turn=52, lean=24, side=-6, move=(-0.8, 5.0, -5.6), hand_r=(2.0, 6.4, -3.4), blade=(-0.60, 0.70, 0.30), hand_l=(-10.0, 1.4, 4.0), blade_l=(-0.30, 0.95, 0.0), foot_r=(3.8, -2.6, 0.6, -30)),
        move(0.04, "in", seen=1, turn=8, lean=24, side=0, move=(0, 6.2, -4.6), hand_l=(-6.0, 7.0, 4.0), blade_l=(0.10, 0.99, -0.06), hand_r=(5.0, 5.0, -4.0)),
        move(0.04, "line", seen=1, turn=-36, lean=26, side=6, move=(0.6, 7.4, -4.8), hand_l=(-2.4, 7.8, 3.4), blade_l=(0.34, 0.93, -0.10), hand_r=(7.4, 1.8, -4.0), blade=(0.10, 0.96, 0.10), foot_r=(3.8, -0.2, 0, -40)),
        move(0.05, "out", seen=1, turn=-42, lean=28, side=8, move=(0.6, 7.6, -5.0)),
        move(0.08, "smooth", lean=27), rest(0.34)]),
    # 3 both at once in a cross, the arms thrown open: from the hips up to the shoulders
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.12, "smooth", seen=6, turn=-4, lean=46, side=0, move=(0, 5.6, -8.0), hand_r=(-1.0, 6.4, -3.0), blade=(-0.80, 0.55, -0.20), hand_l=(1.0, 7.0, -0.6), blade_l=(0.76, 0.60, -0.20), foot_r=(4.0, -1.4, 0, -40), foot_l=(-3.6, 9.4, 0, 5)),
        move(0.04, "in", seen=4, turn=0, lean=24, move=(0, 7.4, -5.4), hand_r=(4.0, 8.2, 0.0), blade=(0.15, 0.98, 0.10), edge=(1, 0, 0.5), hand_l=(-4.0, 7.8, 0.6), blade_l=(-0.10, 0.99, -0.05), edge_l=(-1, 0, 0.5)),
        move(0.04, "line", seen=1, turn=0, lean=4, move=(0, 8.0, -4.4), hand_r=(11.4, 5.0, 3.8), blade=(0.80, 0.36, 0.48), edge=(0.4, -0.9, 0.2), hand_l=(-11.4, 5.0, 3.8), blade_l=(-0.86, 0.46, 0.10), edge_l=(-0.4, -0.9, 0.2)),
        move(0.05, "out", seen=1, lean=-2, nod=-4, hand_r=(12.8, 2.0, 4.6), blade=(0.80, -0.10, 0.58), edge=None, hand_l=(-12.8, 2.0, 4.6), blade_l=(-0.95, 0.05, 0.10), edge_l=None),
        move(0.10, "smooth", seen=1, lean=-1), rest(0.34)]),
    # 4 under the arms of the enemy, the right one to the belly
    PLAIN + "/strike_4": (PLAIN + "/strike_3", False, [
        move(0.10, "smooth", seen=6, turn=-54, lean=38, side=8, nod=6, move=(1.2, 5.8, -8.2), hand_r=(6.6, 0.8, -4.4), blade=(-0.10, 0.99, 0.06), hand_l=(-6.0, 6.4, 1.6), blade_l=(-0.78, 0.30, -0.50), foot_l=(-3.2, 11.0, 0, 0)),
        move(0.04, "in", seen=6, turn=-6, lean=40, side=0, move=(0.2, 8.2, -8.0), hand_r=(6.6, 6.0, -0.4), blade=(-0.06, 0.99, 0.12)),
        move(0.04, "line", seen=6, turn=40, lean=40, side=-6, move=(0, 9.6, -7.8), hand_r=(7.4, 7.6, 3.0), blade=(-0.04, 0.96, 0.28), hand_l=(-8.0, 0.8, -1.0), blade_l=(-0.80, -0.40, -0.40), foot_l=(-3.2, 14.0, 0, 5), foot_r=(4.0, -4.6, 0, -40)),
        move(0.05, "out", seen=6, turn=44, lean=41, move=(0, 9.8, -8.0)),
        move(0.08, "smooth", seen=6, lean=40), rest(0.36)]),
    # 5 off the ground, both blades from above, planted to the guard. Nothing moves any more
    PLAIN + "/strike_5": (PLAIN + "/strike_4", False, [
        move(0.17, "smooth", seen=-1, turn=0, lean=-18, side=0, nod=6, move=(0, 6.0, 4.4), hand_r=(4.0, 1.4, 8.6), blade=(-0.10, 0.60, 0.80), hand_l=(-4.0, 2.4, 8.6), blade_l=(0.10, 0.90, -0.42), foot_r=(2.8, -2.0, 6.0, -20), foot_l=(-2.8, 6.0, 9.0, 0)),
        move(0.05, "in", seen=2, lean=20, nod=0, move=(0, 9.6, 1.0), hand_r=(2.8, 7.8, 4.4), blade=(-0.12, 0.98, 0.10), hand_l=(-2.8, 7.6, 4.6), blade_l=(0.12, 0.80, -0.58), foot_l=(-3.0, 12.0, 4.0, 0)),
        move(0.04, "line", seen=6, lean=44, move=(0, 11.6, -6.6), hand_r=(2.6, 7.8, 2.0), blade=(-0.12, 0.90, -0.42), hand_l=(-2.6, 7.6, 2.8), blade_l=(0.12, 0.74, -0.66), foot_l=(-3.4, 15.6, 0, 5), foot_r=(3.6, 0.4, 0, -30)),
        move(0.06, "out", seen=6, lean=48, move=(0, 12.0, -7.8)),
        move(0.34, "smooth", seen=6, lean=47), rest(0.44)]),
    # the arms open behind as wings, a leap along the ground, and the two blades close like scissors
    PLAIN + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=1, turn=0, lean=34, nod=10, move=(0, -2.0, -7.4), hand_r=(11.6, -3.6, 1.0), blade=(0.62, -0.66, 0.42), hand_l=(-11.6, -3.6, 1.0), blade_l=(-0.60, 0.30, 0.74), foot_l=(-3.2, 4.4, 0, 0), foot_r=(4.2, -6.0, 0, -45)),
        move(0.10, "smooth", lean=38, move=(0, -2.6, -8.2)),
        move(0.05, "in", seen=4, lean=30, nod=0, move=(0, 5.0, -4.6), hand_r=(9.4, 6.6, 1.0), blade=(0.40, 0.91, 0.10), edge=(-0.9, 0.4, 0), hand_l=(-9.4, 6.6, 2.0), blade_l=(-0.40, 0.91, 0.0), edge_l=(0.9, 0.4, 0), foot_l=(-3.2, 13.0, 2.0, 0), foot_r=(3.6, -2.0, 2.0, -30)),
        move(0.05, "line", seen=6, lean=42, move=(0, 9.4, -7.4), hand_r=(0.4, 8.0, -0.6), blade=(-0.86, 0.50, -0.10), edge=(-0.5, -0.86, 0), hand_l=(-0.4, 7.6, 1.8), blade_l=(0.86, 0.48, -0.16), edge_l=(0.5, -0.86, 0), foot_l=(-3.4, 16.0, 0, 5), foot_r=(4.0, -3.0, 0, -35)),
        move(0.07, "out", seen=6, lean=46, move=(0, 9.8, -8.4), hand_r=(-0.8, 7.4, -1.0), blade=(-0.96, 0.24, -0.10), edge=None, hand_l=(0.8, 7.0, 1.6), blade_l=(0.94, 0.28, -0.20), edge_l=None),
        move(0.27, "smooth", seen=6, lean=45), rest(0.48)]),
    # under the blow and past the arm: the blade of the left hand opens the ribs on the way
    PLAIN + "/counter": (PLAIN + "/guard", False, [
        move(0.07, "smooth", seen=5, turn=56, lean=34, side=-10, move=(-2.4, 1.0, -8.0), hand_r=(2.0, 5.6, -2.4), blade=(-0.50, 0.80, 0.30), hand_l=(-2.6, 7.6, 2.6), blade_l=(0.60, 0.76, -0.10), foot_l=(-4.4, 7.0, 0, 10)),
        move(0.04, "in", seen=5, turn=20, lean=32, side=0, move=(-2.0, 5.6, -7.6), hand_l=(-6.0, 7.6, 2.0), blade_l=(-0.10, 0.99, 0.0), edge_l=(-1, 0, 0)),
        move(0.05, "line", seen=5, turn=-46, lean=34, side=8, move=(-1.6, 9.0, -7.4), hand_l=(-12.4, 4.0, 2.0), blade_l=(-0.92, 0.38, 0.0), edge_l=(-0.4, -0.9, 0), hand_r=(6.0, 5.0, -3.0), blade=(0.0, 0.98, 0.16), foot_l=(-4.6, 13.0, 0, 0), foot_r=(3.4, -1.0, 0, -45)),
        move(0.08, "out", seen=5, turn=-58, lean=35, side=10, move=(-1.6, 9.4, -7.8), hand_l=(-13.4, 0.6, 2.2), blade_l=(-0.98, 0.0, 0.10), edge_l=None),
        move(0.22, "smooth", seen=5, lean=34), rest(0.40)]),
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **CROSSED), move(0.40, "smooth", move=(0, -0.7, -4.9))]),
    # the cross opens at the side of the blow: one blade sends it away, the other is already ready
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=6, lean=14, hand_r=(2.0, 7.6, 0.4), blade=(-0.40, 0.52, 0.76), hand_l=(-6.0, 6.0, 0.6), blade_l=(-0.50, 0.70, -0.50)),
        move(0.05, "line", turn=26, lean=16, side=-4, hand_r=(0.2, 7.8, 1.6), blade=(-0.78, 0.40, 0.48), hand_l=(-8.4, 3.0, -0.6), blade_l=(-0.70, 0.60, -0.40)),
        move(0.14, "out", turn=32), rest(0.26)]),
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-26, lean=14, hand_l=(-3.0, 7.6, 3.0), blade_l=(0.50, 0.50, -0.70), hand_r=(6.0, 5.0, -2.4), blade=(0.0, 0.90, 0.40)),
        move(0.05, "line", turn=-44, lean=14, side=6, hand_l=(-1.8, 8.0, 3.2), blade_l=(0.72, 0.36, -0.58), hand_r=(8.4, 2.4, -3.0), blade=(0.10, 0.95, 0.30)),
        move(0.14, "out", turn=-50), rest(0.26)]),
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", lean=-2, move=(0, -2.8, -5.0), hand_r=(3.0, 5.4, -0.2), hand_l=(-2.8, 5.4, 4.0), foot_r=(4.0, -6.4, 0, -45)),
        move(0.09, "out", lean=-3, move=(0, -3.0, -5.2)),
        move(0.18, "smooth", **CROSSED, foot_r=(4.0, -5.0, 0, -45)), move(0.10, "smooth", move=(0, -0.7, -4.9))]),
    # the crossed blades hold the weapon of the other: both push
    PLAIN + "/clash": (PLAIN + "/guard", True, [
        move(0.10, "out", turn=0, lean=26, move=(0, 2.0, -6.0), hand_r=(3.0, 7.4, 0.6), hand_l=(-2.8, 7.4, 4.6), foot_l=(-3.0, 8.0, 0, 0), foot_r=(4.0, -6.0, 0, -40)),
        move(0.25, "smooth", lean=31, move=(0, 3.0, -6.4), hand_r=(3.0, 7.8, 1.0), hand_l=(-2.8, 7.8, 5.0)),
        move(0.25, "smooth", lean=26, move=(0, 2.0, -6.0), hand_r=(3.0, 7.4, 0.6), hand_l=(-2.8, 7.4, 4.6))]),
    # a leap against the chest, the blades in both shoulders; a long silence, then they are torn out sideways
    PLAIN + "/execution": (STANCE, False, [
        move(0.16, "smooth", turn=0, lean=30, move=(0, 0.0, -7.6), hand_r=(8.8, -1.6, 0.0), blade=(0.40, 0.60, 0.68), hand_l=(-8.8, -1.6, 0.0), blade_l=(-0.40, 0.80, 0.40)),
        move(0.08, "in", seen=2, lean=6, move=(0, 4.6, 2.0), hand_r=(4.6, 6.0, 7.0), blade=(-0.10, 0.86, 0.50), hand_l=(-4.6, 6.0, 7.0), blade_l=(0.10, 0.96, -0.20), foot_l=(-2.6, 10.0, 6.0, 0), foot_r=(2.8, 4.0, 5.0, -10)),
        move(0.06, "line", seen=4, lean=24, move=(0, 7.4, 1.0), hand_r=(3.4, 8.2, 3.0), blade=(-0.14, 0.86, -0.48), hand_l=(-3.4, 8.0, 3.4), blade_l=(0.14, 0.80, -0.58), foot_l=(-2.4, 13.6, 4.0, 0), foot_r=(2.6, 8.0, 2.0, -5)),
        move(0.42, "smooth", seen=4, lean=28, move=(0, 7.6, -2.0), foot_l=(-2.6, 13.6, 0.0, 0), foot_r=(3.0, 5.0, 0.0, -20)),
        move(0.14, "in", seen=1, lean=-8, nod=-4, move=(0, 3.0, -3.6), hand_r=(12.6, 3.4, 4.6), blade=(0.86, 0.26, 0.44), edge=(0.3, -0.9, 0), hand_l=(-12.6, 3.4, 4.6), blade_l=(-0.92, 0.38, 0.0), edge_l=(-0.4, -0.9, 0), foot_l=(-3.2, 7.0, 0, 0), foot_r=(4.0, -3.0, 0, -45)),
        move(0.34, "out", seen=1, lean=-4, edge=None, edge_l=None), rest(0.50)]),
    # from the ground to the sky, one blade behind the other
    PLAIN + "/ender_rise": (STANCE, False, [
        move(0.28, "smooth", seen=7, turn=-40, lean=48, side=6, move=(1.0, 0.0, -8.6), hand_r=(6.4, 1.6, -5.0), blade=(0.50, -0.20, -0.84), hand_l=(-3.4, 5.6, -5.0), blade_l=(0.50, 0.40, -0.76), foot_l=(-3.2, 5.0, 0, 0)),
        move(0.08, "smooth", lean=51, move=(1.0, -0.2, -9.0)),
        move(0.07, "in", seen=4, turn=0, lean=14, side=0, move=(0, 5.0, -3.0), hand_r=(4.0, 8.4, -1.0), blade=(0.0, 0.98, 0.10), edge=(0, -0.1, 0.99), hand_l=(-3.6, 8.0, 1.4), blade_l=(0.0, 0.99, 0.0), edge_l=(0, 0, 1), foot_r=(3.4, 2.0, 1.0, -30)),
        move(0.06, "line", seen=-3, turn=16, lean=-16, move=(0, 7.0, 5.0), hand_r=(4.0, 5.0, 8.4), blade=(0.10, 0.10, 0.99), edge=(0, -0.99, 0.1), hand_l=(-4.4, 4.4, 8.6), blade_l=(-0.10, 0.70, 0.70), edge_l=(0, -0.7, 0.7), foot_r=(3.0, 7.0, 8.0, 0), foot_l=(-2.4, 5.0, 4.0, 10)),
        move(0.09, "out", seen=-3, lean=-20, move=(0, 7.2, 5.6), hand_r=(4.4, 2.6, 8.8), blade=(0.12, -0.44, 0.89), edge=None, hand_l=(-5.0, 2.6, 8.8), blade_l=(-0.16, 0.34, 0.92), edge_l=None),
        move(0.16, "smooth", lean=-16, move=(0, 7.0, 0.0), foot_r=(3.2, 6.0, 0, -10), foot_l=(-2.8, 2.0, 0, 20)), rest(0.42)]),
    # both blades straight in, all the body behind them, and the foot sends them off the steel
    PLAIN + "/ender_repel": (STANCE, False, [
        move(0.28, "smooth", seen=4, turn=-14, lean=26, move=(0, -3.4, -7.6), hand_r=(7.0, 0.4, -2.0), blade=(-0.10, 0.99, 0.06), hand_l=(-6.6, 1.0, 0.6), blade_l=(0.0, 0.99, -0.10), foot_l=(-3.0, 3.4, 0, 0), foot_r=(4.0, -6.0, 0, -50)),
        move(0.08, "smooth", lean=30, move=(0, -3.8, -8.2)),
        move(0.05, "in", seen=4, turn=0, lean=30, move=(0, 5.0, -4.6), hand_r=(4.0, 7.2, 1.0), hand_l=(-4.0, 7.0, 2.6), blade_l=(0.06, 0.99, -0.06), foot_r=(2.0, 8.0, 6.0, -10)),
        move(0.05, "line", seen=5, lean=12, move=(0, 8.6, -3.0), hand_r=(3.0, 8.4, 0.6), hand_l=(-3.0, 8.2, 1.8), foot_r=(1.6, 19.0, 9.0, 0), foot_l=(-2.4, 7.0, 0, 20)),
        move(0.08, "out", seen=4, lean=-4, move=(0, 7.4, -3.2), hand_r=(4.4, 7.0, -0.6), hand_l=(-4.4, 7.0, 0.8), foot_r=(1.6, 19.4, 9.6, 0)),
        move(0.24, "smooth", seen=4, lean=-2, foot_r=(2.0, 17.0, 7.0, 0)), rest(0.46)]),
    # wound up on themself, then a whole turn along the ground, a blade at the end of each arm
    PLAIN + "/ender_sweep": (STANCE, False, [
        move(0.28, "smooth", seen=5, spin=-70, turn=-36, lean=40, move=(0, -0.4, -7.8), hand_r=(-1.6, 5.0, -2.6), blade=(-0.86, 0.40, -0.10), hand_l=(1.0, 6.4, 0.6), blade_l=(0.86, 0.46, -0.10), foot_r=(4.0, -4.0, 0, -40), foot_l=(-3.2, 4.6, 0, 0)),
        move(0.08, "smooth", lean=43, move=(0, -0.6, -8.2)),
        move(0.09, "in", seen=5, spin=130, turn=-10, lean=30, move=(0, 1.4, -6.6), hand_r=(10.0, 6.0, 1.0), blade=(0.70, 0.70, 0.0), edge=(-0.7, 0.7, 0), hand_l=(-10.0, 5.0, 1.0), blade_l=(-0.80, 0.60, 0.0), edge_l=(-0.6, -0.8, 0), foot_r=(3.8, 0.6, 1.0, -20)),
        move(0.08, "line", seen=5, spin=360, turn=24, lean=30, move=(0, 2.4, -7.6), hand_r=(13.4, 2.6, 2.4), blade=(0.96, 0.24, 0.0), edge=(-0.24, 0.96, 0), hand_l=(-13.0, -1.0, 2.4), blade_l=(-0.98, -0.10, 0.0), edge_l=(0.1, -0.98, 0), foot_r=(4.6, 4.0, 0, 0), foot_l=(-4.6, -3.6, 0, 45)),
        move(0.10, "out", seen=5, turn=36, lean=32, move=(0, 2.4, -8.2), edge=None, edge_l=None),
        move(0.20, "smooth", seen=5, lean=31), rest(0.44)]),
    # up there: a cross from the inside out, a somersault with both blades for a wheel, and the heels to the back before both fall
    PLAIN + "/air_1": (STANCE, False, [
        move(0.08, "smooth", turn=0, lean=18, move=(0, 0, 1.0), hand_r=(-0.8, 6.6, 0.0), blade=(-0.80, 0.55, 0.20), hand_l=(0.8, 7.0, 2.0), blade_l=(0.76, 0.62, -0.10), **ALOFT),
        move(0.05, "in", lean=14, move=(0, 2.6, 0.8), hand_r=(4.6, 8.2, 1.4), blade=(0.15, 0.98, 0.10), edge=(1, 0, 0.4), hand_l=(-4.6, 7.8, 2.0), blade_l=(-0.10, 0.99, 0.0), edge_l=(-1, 0, 0.4)),
        move(0.05, "out", lean=2, move=(0, 3.4, 0.6), hand_r=(12.0, 4.0, 4.4), blade=(0.84, 0.20, 0.50), edge=(0.2, -0.9, 0.2), hand_l=(-12.0, 4.0, 4.4), blade_l=(-0.92, 0.36, 0.0), edge_l=(-0.4, -0.9, 0.2)),
        move(0.16, "smooth", lean=3, edge=None, edge_l=None), rest(0.34)]),
    PLAIN + "/air_2": (PLAIN + "/air_1", False, [
        move(0.08, "smooth", flip=30, turn=0, lean=20, move=(0, 2.0, 2.0), hand_r=(4.0, 5.0, 6.0), blade=(0.0, 0.50, 0.86), hand_l=(-4.0, 5.0, 6.4), blade_l=(0.0, 0.94, 0.30), foot_r=(2.6, 2.0, 6.0, 0), foot_l=(-2.4, 5.0, 7.0, 0)),
        move(0.09, "in", flip=280, lean=44, move=(0, 4.0, 3.0), hand_r=(4.4, 7.6, 2.0), blade=(0.0, 0.99, 0.0), edge=(0, 0, -1), hand_l=(-4.4, 7.4, 2.4), blade_l=(0.0, 0.99, -0.10), edge_l=(0, 0, -1)),
        move(0.05, "out", flip=360, lean=34, move=(0, 4.4, 1.0), hand_r=(4.0, 6.4, -4.0), blade=(0.0, 0.84, -0.54), hand_l=(-4.0, 6.4, -3.0), blade_l=(0.0, 0.60, -0.80), foot_r=(2.6, -2.0, 4.0, -20), foot_l=(-2.2, 6.0, 4.0, 0)),
        move(0.16, "smooth", lean=32, edge=None, edge_l=None), rest(0.36)]),
    PLAIN + "/air_slam": (STANCE, False, [
        move(0.14, "smooth", seen=-3, turn=0, lean=-28, nod=8, move=(0, -1.4, 2.0), hand_r=(4.4, 0.6, 8.8), blade=(-0.06, 0.20, 0.98), hand_l=(-4.4, 1.6, 8.8), blade_l=(0.06, 0.98, -0.10), foot_r=(2.6, -6.0, 4.6, 0), foot_l=(-2.4, -5.4, 5.0, 0)),
        move(0.05, "smooth", lean=-32),
        move(0.06, "in", seen=3, lean=14, nod=0, move=(0, 3.0, 1.0), hand_r=(3.0, 7.6, 4.2), blade=(-0.08, 0.98, 0.10), hand_l=(-3.0, 7.4, 4.4), blade_l=(0.08, 0.84, -0.54), foot_r=(2.8, -2.0, 3.0, -10), foot_l=(-2.6, 4.0, 4.0, 0)),
        move(0.05, "line", seen=7, lean=44, move=(0, 5.4, -4.6), hand_r=(2.8, 7.2, -1.0), blade=(-0.08, 0.76, -0.64), hand_l=(-2.8, 7.0, 0.0), blade_l=(0.08, 0.52, -0.85), foot_l=(-3.2, 8.4, 0.6, 0), foot_r=(3.6, -3.0, 0.6, -20)),
        move(0.10, "out", seen=8, lean=50, move=(0, 5.6, -8.4), foot_l=(-3.2, 8.8, 0, 0), foot_r=(3.6, -3.2, 0, -20)),
        move(0.28, "smooth", seen=8, lean=49), rest(0.46)]),
    # one blade is drawn along the other, from the guard to the point, then both are thrown aside
    PLAIN + "/rouse": (STANCE, False, [
        move(0.14, "in", turn=0, lean=20, move=(0, 0, -6.4), hand_r=(3.4, 6.0, 0.0), blade=(-0.80, 0.50, 0.30), hand_l=(-2.0, 6.6, 1.4), blade_l=(0.70, 0.66, -0.20)),
        move(0.26, "smooth", lean=8, nod=-6, move=(0, 0, -5.0), hand_r=(4.0, 6.6, 2.6), blade=(-0.96, 0.20, 0.16), hand_l=(-0.4, 7.0, 4.0), blade_l=(0.30, 0.90, -0.30)),
        move(0.62, "smooth", lean=4, hand_r=(6.0, 6.0, 3.0), hand_l=(-6.0, 6.4, 5.0), blade_l=(-0.10, 0.96, -0.20)),
        move(0.10, "in", lean=26, nod=0, move=(0, 1.0, -7.4), hand_r=(9.0, 5.0, 0.0), blade=(0.50, 0.80, 0.20), hand_l=(-9.0, 5.0, 0.0), blade_l=(-0.50, 0.84, 0.0)),
        move(0.08, "out", lean=30, hand_r=(12.0, -1.0, 0.0), blade=(0.80, -0.56, 0.10), hand_l=(-12.0, -1.0, 0.0), blade_l=(-0.80, -0.40, 0.30)),
        move(0.16, "smooth", lean=29), rest(0.30)]),
}
BASES = [("gauntlets", PLAIN), *claws.BASES]
GRIPS = {
    PLAIN + "/stance": dict(hand=[0.42, -0.42, -0.84], blade=[-0.26, 0.78, -0.58], edge=[-0.9, -0.2, -0.3], elbow=[0.80, -0.86, -0.20],
        left=dict(hand=[-0.46, -0.36, -0.92], blade=[-0.30, 0.74, -0.60], edge=[-0.2, -0.9, -0.3], elbow=[-0.66, -1.00, -0.24])),
    PLAIN + "/guard": dict(hand=[0.36, -0.44, -0.84], blade=[-0.76, 0.65, 0.0], edge=[-0.65, -0.76, 0], elbow=[0.80, -0.90, -0.16],
        left=dict(hand=[-0.34, -0.14, -0.86], blade=[0.76, -0.64, 0.0], edge=[0.64, 0.76, 0], elbow=[-0.78, -0.70, -0.16]))}
HOLDS = {PLAIN + "/heavy": 2, PLAIN + "/ender_rise": 2, PLAIN + "/ender_repel": 2, PLAIN + "/ender_sweep": 2}
STOMPS, CUTS, SHOCKS, IMPACTS, SLASHES = {}, {}, {}, {}, {}
SWINGS = {PLAIN + "/execution": [{"from": 0.72, "to": 0.90, "fists": "rl"}]}
# the hands that strike
FISTS = {f"{PLAIN}/{name}": hands for name, hands in dict(strike_1="r", strike_2="l", strike_3="rl", strike_4="r", strike_5="rl", heavy="rl", counter="l", execution="rl",
    ender_rise="rl", ender_repel="rl", ender_sweep="rl", air_1="rl", air_2="rl", air_slam="rl").items()}
PIERCES = {f"{PLAIN}/{name}" for name in ("strike_2", "strike_4", "strike_5", "execution", "ender_repel", "air_slam")}
for table, told in ((ANIMS, claws.ANIMS), (GRIPS, claws.GRIPS), (HOLDS, claws.HOLDS), (CUTS, claws.CUTS), (SHOCKS, claws.SHOCKS), (SWINGS, claws.SWINGS), (FISTS, claws.FISTS), (PIERCES, claws.PIERCES)):
    table.update(told)
# the whole body turns around the enemy, who stays ahead of the eyes
CIRCLES = claws.CIRCLES
