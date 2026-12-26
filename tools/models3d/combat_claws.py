"""
The hundred claws, a style of the daggers: a beast that waits on three limbs, the blades behind it, leaps on its prey, and tears it apart.
Told as in combat_anims.py. What is not told here comes from the plain daggers: see BASES.
"""
from combat_moments import move, rest

STYLE = "daggers/claws"

STANCE = dict(turn=-14, lean=58, side=0, nod=-22, move=(0, -1.0, -8.0), hand_r=(9.6, -3.4, -4.6), blade=(0.50, -0.62, 0.60), edge=None,
    hand_l=(-6.4, 7.0, -1.6), blade_l=(-0.86, -0.20, 0.46), edge_l=None, reverse_l=True, both=0.0, seen=0.0, exact=False,
    foot_r=(4.4, -7.0, 0, -40), foot_l=(-4.0, 1.6, 0, 10))
# at the end of a blow, the arm that does not strike is thrown behind as a wing, ready to come back
WING_R = dict(hand_r=(9.6, -3.6, -2.0), blade=(0.50, -0.80, 0.34))
WING_L = dict(hand_l=(-9.6, -3.4, -1.4), blade_l=(-0.70, 0.30, 0.64))
# the middle of whoever stands before them, in pixels, and how far around it one turns
PREY, AROUND = 30.0, 21.0


def beside(x, y, foot_r, foot_l, z=-5.0):
    """The body somewhere else than where its feet were, that come along."""
    return dict(move=(x, y, z), foot_r=(foot_r[0] + x, foot_r[1] + y, *foot_r[2:]), foot_l=(foot_l[0] + x, foot_l[1] + y, *foot_l[2:]))


OPEN = ((4.2, -5.0, 0, -40), (-3.4, 5.0, 0, 0))                     # the feet of someone who strikes
CROSS = dict(hand_r=(-0.8, 6.6, 0.0), blade=(-0.80, 0.55, 0.20), hand_l=(0.8, 7.0, 2.0), blade_l=(0.76, 0.62, -0.10))
PLANTED = dict(hand_r=(2.8, 7.6, 2.0), blade=(-0.12, 0.92, -0.36), hand_l=(-2.8, 7.4, 2.8), blade_l=(0.12, 0.80, -0.58))
TORN = dict(hand_r=(12.8, 1.8, 3.6), blade=(0.88, -0.14, 0.44), hand_l=(-12.8, 1.8, 3.6), blade_l=(-0.96, 0.20, 0.06))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(0.55, lean=61, move=(0, -1.4, -8.6), hand_r=(9.6, -3.8, -4.4)), rest(0.55)]),
    # 1 the leap: the whole body is a line behind the point of the left hand
    STYLE + "/strike_1": (STANCE, False, [
        move(0.08, "smooth", seen=4, turn=30, lean=56, move=(0, -1.6, -8.8), hand_l=(-10.0, 0.6, 1.6), blade_l=(-0.30, 0.90, 0.20)),
        move(0.04, "in", seen=3, turn=0, lean=44, move=(0, 6.0, -6.4), hand_l=(-6.4, 7.0, 3.4), blade_l=(0.06, 0.99, 0.06), foot_l=(-3.4, 10.0, 1.6, 0), nod=-12, **WING_R),
        move(0.04, "line", seen=3, turn=-46, lean=42, side=4, move=(0, 10.0, -7.0), hand_l=(-3.4, 7.8, 4.4), blade_l=(0.30, 0.95, 0.04), foot_l=(-3.4, 15.6, 0, 0), foot_r=(4.0, -5.0, 0, -50)),
        move(0.04, "out", seen=3, turn=-52, lean=43, move=(0, 10.4, -7.4)),
        move(0.06, "smooth", seen=3, lean=42), rest(0.32)]),
    # 2 the right one is already on its way when the left one comes out
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.07, "smooth", seen=4, turn=-56, lean=40, side=8, move=(1.4, 9.6, -7.2), hand_r=(11.4, 1.8, 1.4), blade=(0.80, 0.40, 0.44), hand_l=(-5.0, 6.4, 1.4), blade_l=(-0.10, 0.90, -0.40)),
        move(0.04, "in", seen=4, turn=-4, lean=42, side=0, move=(0, 11.0, -7.6), hand_r=(6.4, 7.8, 0.6), blade=(-0.06, 0.99, 0.06), edge=(-1, 0, 0), foot_r=(4.0, -2.0, 0.6, -30)),
        move(0.04, "line", seen=4, turn=44, lean=44, side=-10, move=(-1.0, 12.0, -7.8), hand_r=(0.4, 8.0, 0.0), blade=(-0.93, 0.36, 0.0), edge=(-0.36, -0.93, 0), foot_r=(4.0, 0.6, 0, -20), **WING_L),
        move(0.04, "out", seen=4, turn=54, lean=45, side=-12, hand_r=(-0.6, 7.2, -0.4), blade=(-0.99, 0.0, 0.0), edge=None),
        move(0.07, "smooth", seen=4, lean=44), rest(0.32)]),
    # 3 up on the toes, both arms high and wide; they fall and cross each other: the body with them, down to the ground
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.11, "smooth", seen=-2, turn=0, lean=-6, side=0, nod=8, move=(0, 9.6, 1.0), hand_r=(10.4, 3.0, 7.4), blade=(0.50, 0.10, 0.86), hand_l=(-10.4, 3.4, 7.4), blade_l=(-0.60, 0.70, 0.30), foot_r=(4.0, 4.0, 0.8, -20), foot_l=(-3.4, 13.0, 1.6, 0)),
        move(0.04, "in", seen=3, lean=30, nod=0, move=(0, 12.0, -4.0), hand_r=(6.4, 8.0, 2.6), blade=(0.14, 0.94, 0.30), edge=(-0.7, 0.2, -0.7), hand_l=(-6.4, 7.8, 3.4), blade_l=(-0.14, 0.98, 0.0), edge_l=(0.7, 0.2, -0.7)),
        move(0.04, "line", seen=7, lean=58, nod=-18, move=(0, 13.6, -8.8), hand_r=(-0.8, 7.4, -1.2), blade=(-0.76, 0.56, -0.34), edge=(-0.5, -0.4, -0.7), hand_l=(0.8, 7.0, 1.0), blade_l=(0.76, 0.50, -0.40), edge_l=(0.5, -0.4, -0.7), foot_l=(-3.8, 18.0, 0, 5), foot_r=(4.4, 2.0, 0, -35)),
        move(0.05, "out", seen=7, lean=62, move=(0, 13.8, -9.4), hand_r=(-1.6, 6.6, -2.0), blade=(-0.90, 0.10, -0.40), edge=None, hand_l=(1.4, 6.2, 0.4), blade_l=(0.90, 0.14, -0.40), edge_l=None),
        move(0.08, "smooth", seen=7, lean=61), rest(0.34)]),
    # 4 both blades side by side, as the claws of one paw: from the left foot to the sky on the right, all the body unrolled behind them
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.11, "smooth", seen=6, turn=52, lean=52, side=-14, move=(-2.4, 13.0, -9.0), hand_r=(0.6, 6.4, -4.6), blade=(-0.74, 0.30, -0.60), hand_l=(-6.4, 5.4, -4.4), blade_l=(-0.80, 0.40, -0.44)),
        move(0.04, "in", seen=4, turn=6, lean=26, side=0, move=(0, 14.0, -5.6), hand_r=(5.6, 8.0, 0.2), blade=(0.04, 0.99, 0.10), edge=(0.7, 0, 0.7), hand_l=(-3.0, 8.0, 1.6), blade_l=(0.04, 0.99, 0.10), edge_l=(0.7, 0, 0.7), foot_r=(3.8, 5.0, 1.0, -30)),
        move(0.04, "line", seen=0, turn=-44, lean=-6, side=8, move=(1.6, 14.4, -2.2), hand_r=(10.4, 4.6, 6.4), blade=(0.62, 0.30, 0.72), edge=(0.4, -0.86, 0.3), hand_l=(-1.6, 6.6, 5.6), blade_l=(0.60, 0.60, 0.50), edge_l=(0.4, -0.8, 0.4), foot_r=(3.6, 7.0, 0, -45), foot_l=(-3.0, 18.0, 1.0, 0)),
        move(0.05, "out", seen=0, turn=-58, lean=-12, side=12, move=(1.8, 14.0, -1.8), hand_r=(11.4, 1.0, 7.4), blade=(0.62, -0.40, 0.68), edge=None, hand_l=(-0.6, 6.0, 6.0), blade_l=(0.84, 0.34, 0.42), edge_l=None),
        move(0.09, "smooth", seen=0, lean=-11), rest(0.36)]),
    # 5 it curls up in the air, both blades go in up to the guard, and nothing moves; then the arms open, and all the cuts with them
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.20, "smooth", seen=1, turn=0, lean=20, side=0, nod=6, move=(0, 9.0, 3.6), hand_r=(0.6, 5.6, 4.4), blade=(-0.62, 0.34, 0.70), hand_l=(-0.6, 5.8, 6.4), blade_l=(0.70, 0.64, -0.30), foot_r=(3.2, 6.0, 7.0, -20), foot_l=(-3.0, 11.0, 9.0, 0)),
        move(0.05, "in", seen=4, lean=30, nod=0, move=(0, 14.0, -0.6), hand_r=(4.4, 7.4, 4.0), blade=(-0.08, 0.98, 0.14), hand_l=(-4.4, 7.2, 4.6), blade_l=(0.08, 0.96, -0.26), foot_l=(-3.2, 17.0, 3.0, 0), foot_r=(3.8, 5.0, 3.0, -25)),
        move(0.04, "line", seen=6, lean=46, nod=-10, move=(0, 16.0, -6.4), foot_l=(-3.6, 21.0, 0, 5), foot_r=(4.2, 4.0, 0, -35), **PLANTED),
        move(0.05, "out", seen=6, lean=50, move=(0, 16.4, -7.4)),
        move(0.28, "smooth", seen=6, lean=54, move=(0, 16.6, -8.0)),
        move(0.05, "in", seen=4, lean=24, nod=0, move=(0, 14.0, -6.4), hand_r=(7.4, 7.0, 3.0), blade=(0.30, 0.94, 0.10), edge=(1, 0, 0), hand_l=(-7.4, 6.8, 3.6), blade_l=(-0.30, 0.94, 0.0), edge_l=(-1, 0, 0)),
        move(0.05, "line", seen=1, lean=-8, nod=-6, move=(0, 11.0, -5.2), edge=(0.2, -0.9, 0.2), edge_l=(-0.4, -0.9, 0), foot_l=(-3.8, 17.0, 0, 5), **TORN),
        move(0.06, "out", seen=1, lean=-14, move=(0, 10.4, -5.4), edge=None, edge_l=None),
        move(0.16, "smooth", seen=1, lean=-13), rest(0.42)]),
    # jaws: low on its legs, one blade raised over the head and the other near the ground, both points at the prey; it leaps, they close on it from
    # above and from below, nothing moves for a breath, then both are torn out to the sides, still ahead
    STYLE + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=2, turn=-8, lean=26, nod=-6, move=(0, -3.0, -8.6), hand_r=(5.4, 5.6, 8.0), blade=(-0.20, 0.88, 0.43), hand_l=(-5.0, 6.6, -4.6), blade_l=(0.18, 0.95, -0.26), foot_r=(4.8, -9.0, 0, -45), foot_l=(-4.2, 3.0, 0, 5)),
        move(0.10, "smooth", lean=30, move=(0, -3.8, -9.4)),
        move(0.05, "in", seen=4, turn=-4, lean=24, nod=0, move=(0, 7.0, -3.0), hand_r=(3.6, 8.4, 6.0), blade=(-0.12, 0.97, 0.20), edge=(0, 0.2, -1), hand_l=(-3.6, 8.2, -3.2), blade_l=(0.12, 0.98, -0.16), edge_l=(0, 0.16, 1), foot_l=(-3.4, 13.0, 2.4, 0), foot_r=(3.8, -2.0, 2.0, -30)),
        move(0.05, "line", seen=6, turn=0, lean=38, nod=-8, move=(0, 14.0, -6.6), hand_r=(1.4, 8.6, 0.6), blade=(-0.10, 0.92, -0.38), edge=(0, -0.38, -0.92), hand_l=(-1.4, 8.4, -0.8), blade_l=(0.10, 0.92, 0.38), edge_l=(0, -0.38, 0.92), foot_l=(-3.8, 20.0, 0, 5), foot_r=(4.2, 2.0, 0, -35)),
        move(0.06, "out", seen=6, lean=42, move=(0, 14.6, -7.6), edge=None, edge_l=None),
        move(0.14, "smooth", seen=6, lean=46, move=(0, 14.8, -8.2), hand_r=(1.2, 7.8, 0.4), hand_l=(-1.2, 7.6, -0.8)),
        move(0.05, "in", seen=4, lean=28, nod=0, move=(0, 14.0, -6.8), hand_r=(6.6, 7.8, 1.8), blade=(0.30, 0.95, 0.05), edge=(1, 0, 0), hand_l=(-6.6, 7.6, 1.0), blade_l=(-0.30, 0.95, 0.0), edge_l=(-1, 0, 0)),
        move(0.05, "line", seen=3, lean=14, nod=-4, move=(0, 12.6, -6.0), hand_r=(11.0, 5.6, 3.0), blade=(0.72, 0.68, 0.14), edge=(0.7, -0.7, 0), hand_l=(-11.0, 5.4, 2.4), blade_l=(-0.72, 0.68, 0.10), edge_l=(-0.7, -0.7, 0), foot_l=(-4.0, 18.0, 0, 5)),
        move(0.07, "out", seen=3, lean=10, move=(0, 12.2, -6.0), hand_r=(11.6, 4.8, 3.2), blade=(0.80, 0.58, 0.14), hand_l=(-11.6, 4.6, 2.6), blade_l=(-0.80, 0.58, 0.10), edge=None, edge_l=None),
        move(0.18, "smooth", seen=3, lean=11), rest(0.50)]),
}

LEFT, BEHIND, RIGHT, FRONT = (-AROUND, PREY), (0, PREY + AROUND), (AROUND, PREY), (0, PREY - AROUND)


def pounce(at, spin, wound, struck, z=-6.0):
    """From one side of the prey to another faster than the eye, already wound up, and a cut."""
    return [move(0.055, "smooth", spin=spin, **wound, **beside(*at, *OPEN, z)), move(0.035, "in", **struck)]


R_OUT = dict(turn=-50, lean=30, side=8, hand_r=(10.6, 3.0, 1.4), blade=(0.80, 0.50, 0.30), edge=None)
R_CUT = dict(turn=40, lean=38, side=-8, hand_r=(0.6, 8.0, 0.4), blade=(-0.92, 0.38, 0.0), edge=(-0.7, -0.7, 0))
L_OUT = dict(turn=50, lean=30, side=-8, hand_l=(-10.6, 3.0, 2.4), blade_l=(-0.80, 0.50, 0.30), edge_l=None)
L_CUT = dict(turn=-40, lean=38, side=8, hand_l=(-1.4, 7.4, 2.4), blade_l=(0.80, 0.60, 0.0), edge_l=(0.7, -0.7, 0))

ANIMS |= {
    # V: five cuts from the four sides before the first one is felt, a foot on the chest, over them head down, and both blades fall
    STYLE + "/martial": (STANCE, False, [
        move(0.10, "smooth", seen=3, move=(0, -2.0, -8.6), foot_l=(-3.4, 5.0, 0, 0), **{**R_OUT, "lean": 50}),
        move(0.035, "in", **R_CUT, **beside(*FRONT, *OPEN, -6.4), **WING_L),
        *pounce(LEFT, -90, L_OUT, {**L_CUT, **WING_R}, -3.0),
        *pounce(BEHIND, -180, R_OUT, {**R_CUT, **WING_L}, -8.0),
        *pounce(RIGHT, -270, L_OUT, {**L_CUT, **WING_R}, -4.0),
        *pounce(FRONT, -360, dict(turn=0, lean=20, side=0, hand_r=(10.4, 3.0, 6.0), blade=(0.60, 0.20, 0.77), edge=None, hand_l=(-10.4, 3.4, 6.0), blade_l=(-0.70, 0.60, 0.30), edge_l=None),
                dict(lean=46, hand_r=(-0.6, 7.6, 0.0), blade=(-0.80, 0.55, -0.20), edge=(-0.5, -0.6, -0.6), hand_l=(0.6, 7.2, 2.0), blade_l=(0.80, 0.52, -0.24), edge_l=(0.5, -0.6, -0.6)), -5.0),
        move(0.09, "smooth", seen=0, lean=8, move=(0, 17.0, 6.0), edge=None, edge_l=None, foot_r=(2.0, 25.0, 13.0, 0), foot_l=(-2.6, 12.0, 2.0, 0)),
        move(0.12, "out", seen=-2, flip=170, lean=26, move=(0, 25.0, 30.0), foot_r=(2.6, 23.0, 32.0, 0), foot_l=(-2.6, 26.0, 33.0, 0), **CROSS),
        move(0.09, "smooth", seen=-3, flip=360, lean=-22, nod=10, move=(0, 20.0, 27.0), hand_r=(4.4, 1.0, 8.8), blade=(-0.06, 0.40, 0.91), hand_l=(-4.4, 2.0, 8.8), blade_l=(0.06, 0.98, -0.10), foot_r=(2.8, 13.0, 24.0, -10), foot_l=(-2.8, 19.0, 28.0, 0)),
        move(0.06, "in", seen=2, lean=20, nod=0, move=(0, 17.4, 14.0), foot_r=(3.4, 9.0, 12.0, -20), foot_l=(-3.0, 21.0, 14.0, 0)),
        move(0.05, "line", seen=6, lean=48, nod=-10, move=(0, 15.0, -6.6), foot_l=(-3.6, 20.0, 0, 5), foot_r=(4.2, 3.0, 0, -35), **PLANTED),
        move(0.06, "out", seen=6, lean=53, move=(0, 15.0, -8.0)),
        move(0.34, "smooth", seen=6, lean=52), rest(0.46)]),
    # the blades cross before the face, everything stops; they are torn apart, and what stood there is no longer alone
    STYLE + "/secret": (STANCE, False, [
        move(0.17, "smooth", seen=3, turn=0, lean=36, nod=-6, move=(0, 0.0, -7.4), hand_r=(3.0, 6.8, 2.6), blade=(-0.70, 0.14, 0.70), hand_l=(-3.0, 6.6, 6.2), blade_l=(0.72, 0.20, -0.66), foot_l=(-3.6, 4.0, 0, 0)),
        move(0.07, "smooth", lean=40, move=(0, -0.4, -8.0)),
        move(0.04, "in", seen=3, lean=20, nod=0, move=(0, 2.6, -6.0), hand_r=(6.6, 7.6, 2.4), blade=(0.10, 0.98, 0.10), edge=(1, 0, 0), hand_l=(-6.6, 7.4, 3.4), blade_l=(-0.10, 0.99, 0.0), edge_l=(-1, 0, 0)),
        move(0.05, "line", seen=1, lean=-6, nod=-6, move=(0, 3.6, -5.4), edge=(0.2, -0.9, 0.2), edge_l=(-0.4, -0.9, 0), foot_l=(-4.0, 9.0, 0, 5), **TORN),
        move(0.06, "out", seen=1, lean=-12, edge=None, edge_l=None),
        move(0.28, "smooth", seen=2, lean=-10, move=(0, 3.2, -5.8)), rest(0.36)]),
    # one gesture sends them all; it waits with its head down, and closes its two blades: then all the cuts open
    STYLE + "/finale": (STANCE, False, [
        move(0.12, "smooth", seen=2, turn=0, lean=30, nod=0, move=(0, 0.6, -6.6), foot_l=(-3.6, 5.0, 0, 0), **CROSS),
        move(0.10, "out", seen=2, lean=16, nod=8, move=(0, 1.6, -6.0), **TORN),
        move(0.32, "smooth", seen=2, lean=22, nod=16, move=(0, 1.6, -7.0)),
        move(0.05, "in", seen=1, lean=24, nod=6, hand_r=(7.0, 7.0, 0.6), blade=(0.0, 0.96, 0.28), hand_l=(-7.0, 7.0, 2.6), blade_l=(0.0, 0.98, -0.20)),
        move(0.05, "line", seen=2, lean=32, nod=0, move=(0, 1.8, -7.8), hand_r=(2.8, 6.8, 0.4), blade=(-0.70, 0.14, 0.70), hand_l=(-2.8, 6.6, 4.4), blade_l=(0.72, 0.20, -0.66)),
        move(0.06, "out", seen=2, lean=34),
        move(0.40, "smooth", seen=2, lean=33), rest(0.44)]),
}

BASES = [("daggers", STYLE)]
GRIPS = {STYLE + "/stance": dict(hand=[0.40, -0.46, -0.84], blade=[0.52, 0.62, -0.50], edge=[-0.6, 0.2, -0.7], elbow=[0.74, -0.98, -0.20],
    left=dict(hand=[-0.40, -0.44, -0.84], blade=[-0.76, 0.36, -0.50], edge=[-0.2, -0.9, -0.3], elbow=[-0.70, -1.00, -0.20]))}
HOLDS = {STYLE + "/heavy": 2, STYLE + "/martial": 1, STYLE + "/secret": 2, STYLE + "/finale": 1}
CUTS = {STYLE + "/martial": (0.09, 0.14), STYLE + "/finale": (0.54, 0.64)}
SWINGS = {
    STYLE + "/strike_5": [{"from": 0.62, "to": 0.73, "fists": "rl"}],
    STYLE + "/heavy": [{"from": 0.70, "to": 0.82, "fists": "rl"}],
    STYLE + "/martial": [{"from": 0.185, "to": 0.225, "fists": "l"}, {"from": 0.275, "to": 0.315, "fists": "r"}, {"from": 0.365, "to": 0.405, "fists": "l"}, {"from": 0.455, "to": 0.495, "fists": "rl"},
        {"from": 0.82, "to": 0.905, "fists": "rl"}]}
SHOCKS = {}
FISTS = {f"{STYLE}/{name}": hands for name, hands in dict(strike_1="l", strike_2="r", strike_3="rl", strike_4="rl", strike_5="rl", heavy="rl", martial="r", secret="rl", finale="rl").items()}
PIERCES = {f"{STYLE}/{name}" for name in ("strike_1", "strike_5", "finale")}
# the whole body turns around the enemy, who stays ahead of the eyes
CIRCLES = {STYLE + "/martial"}
