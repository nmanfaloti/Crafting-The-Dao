"""
The sword of the seven stars, the style of the Taoists: light on the feet, aside at each blow as one walks a constellation, the blade high and
two fingers of the other hand before the face. Each combo ends by calling the lightning. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/seven_stars"
BASES = (("sword", STYLE),)

# the blade over the head, level, looking at the enemy; two fingers point where it does, the front foot barely on the ground
STANCE = dict(turn=-34, lean=3, side=2, nod=0, move=(0.6, -1.0, -1.8), hand_r=(5.6, 3.0, 7.4), blade=(-0.16, 0.97, -0.18), edge=None,
    hand_l=(-3.0, 9.0, 1.4), both=0.0, seen=0.0, exact=False, foot_r=(2.8, -3.2, 0, -55), foot_l=(-1.2, 3.8, 0.4, 0))

# the seven steps of the secret, in seconds
STEP = 0.30
SKY = 1.86
FALLS = 2.20


def seal(**more):
    """Two fingers before the face."""
    return dict(hand_l=(-1.6, 7.6, 3.2), **more)


def step(i):
    """One of the first six of the secret: aside, the blade drawn from the side that is left, the other hand opposite."""
    right = i % 2 == 0
    if right:
        return [
            move(0.12, "smooth", seen=2, turn=26, lean=14, side=-4, move=(-0.4, 1.0, -3.6), hand_r=(0.6, 7.2, -2.6), blade=(-0.88, 0.34, -0.32), hand_l=(-6.0, 7.0, 1.0), foot_r=(3.8, 4.6, 1.4, 0), foot_l=(-2.6, -3.0, 0, 30)),
            move(0.06, "line", seen=2, turn=-30, lean=12, side=8, move=(0.8, 2.6, -3.8), hand_r=(9.8, 6.8, 1.8), blade=(0.80, 0.52, 0.30), hand_l=(-10.6, 3.6, -1.0), foot_r=(3.8, 6.0, 0, 0)),
            move(0.12, "out", turn=-44, side=11, hand_r=(11.4, 4.4, 3.4), blade=(0.90, 0.10, 0.42))]
    return [
        move(0.12, "smooth", seen=2, turn=-36, lean=8, side=4, move=(0.4, 1.0, -3.0), hand_r=(8.6, 3.0, 6.6), blade=(0.62, -0.34, 0.70), hand_l=(-5.0, 8.4, 1.4), foot_l=(-3.6, 4.6, 1.4, 0), foot_r=(2.8, -3.0, 0, -35)),
        move(0.06, "line", seen=2, turn=30, lean=18, side=-7, move=(-0.6, 2.8, -4.2), hand_r=(1.4, 8.2, -2.8), blade=(-0.76, 0.58, -0.28), hand_l=(-10.4, 0.4, 2.0), foot_l=(-3.6, 6.4, 0, 0)),
        move(0.12, "out", turn=44, side=-10, hand_r=(0.0, 7.2, -4.0), blade=(-0.94, 0.12, -0.30))]


ANIMS = {
    STYLE + "/stance": (STANCE, True, [
        move(1.1, "smooth", turn=-31, lean=4, move=(0.5, -0.8, -2.2), hand_r=(5.6, 3.2, 7.0), hand_l=(-3.0, 9.0, 0.9)), rest(1.1)]),
    # 1 a step to the right, and the blade that was over the head falls on the left
    STYLE + "/strike_1": (STANCE, False, [
        move(0.10, "smooth", turn=-50, lean=1, side=6, move=(1.0, 0.0, -2.0), hand_r=(8.0, 2.0, 7.2), blade=(0.52, -0.42, 0.74), hand_l=(-4.0, 8.8, 1.8), foot_r=(4.4, -2.0, 0.8, -40), foot_l=(-2.0, 4.0, 0.8, 0)),
        move(0.05, "in", turn=-6, lean=16, side=0, move=(0.2, 2.6, -3.0), hand_r=(5.6, 8.6, 1.4), blade=(0.12, 0.95, 0.30), edge=(-0.75, 0.1, -0.65), hand_l=(-9.0, 4.4, 0.8), foot_l=(-2.6, 7.0, 0, 5), foot_r=(4.4, -2.0, 0, -40)),
        move(0.06, "line", seen=3, turn=42, lean=23, side=-9, move=(-0.8, 4.0, -4.6), hand_r=(0.8, 8.0, -3.8), blade=(-0.84, 0.46, -0.28), edge=(-0.45, -0.5, -0.7), hand_l=(-11.0, -1.4, 2.6), foot_l=(-3.0, 8.0, 0, 10)),
        move(0.08, "out", seen=4, turn=56, lean=26, side=-12, hand_r=(-0.4, 7.0, -4.6), blade=(-0.96, -0.02, -0.28), edge=None),
        move(0.10, "smooth", seen=4, lean=25), rest(0.36)]),
    # 2 to the left, back up to the right
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.09, "smooth", seen=4, turn=60, lean=20, side=-8, move=(-1.4, 1.0, -4.8), hand_r=(-0.8, 6.6, -5.0), blade=(-0.93, 0.05, -0.36), hand_l=(-4.6, 6.8, 0.6), foot_l=(-4.4, 4.0, 0.8, 15), foot_r=(2.8, -2.6, 0.4, -40)),
        move(0.05, "in", seen=3, turn=14, lean=14, side=0, move=(-0.2, 2.6, -4.0), hand_r=(3.4, 8.8, -2.2), blade=(-0.20, 0.97, -0.08), edge=(0.95, 0.2, 0.25), hand_l=(-8.0, 4.8, -1.0), foot_l=(-4.0, 6.6, 0, 10), foot_r=(2.8, -2.6, 0, -40)),
        move(0.06, "line", turn=-36, lean=9, side=9, move=(0.8, 3.4, -3.4), hand_r=(10.0, 6.6, 1.8), blade=(0.86, 0.42, 0.30), edge=(0.4, -0.9, 0.1), hand_l=(-11.2, 3.8, -1.6)),
        move(0.08, "out", turn=-54, lean=7, side=12, hand_r=(11.8, 3.6, 3.6), blade=(0.92, -0.06, 0.40), edge=None),
        move(0.10, "smooth", lean=6), rest(0.36)]),
    # 3 the two fingers run along the blade and send it straight ahead
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.12, "smooth", seen=1, turn=-52, lean=4, side=4, move=(0.8, -1.4, -3.4), hand_r=(7.0, 0.6, 0.4), blade=(-0.20, 0.97, 0.10), hand_l=(-1.0, 8.4, 1.4), foot_r=(3.4, -3.8, 0, -55), foot_l=(-1.8, 4.0, 0.8, 0)),
        move(0.05, "in", seen=2, turn=-14, lean=16, move=(0.2, 3.2, -4.0), hand_r=(4.4, 7.2, 0.4), blade=(-0.06, 0.99, 0.0), hand_l=(-5.0, 7.6, 1.0), foot_l=(-2.0, 8.6, 0.2, 0)),
        move(0.05, "line", seen=3, turn=22, lean=22, side=-2, move=(-0.2, 6.4, -4.8), hand_r=(2.0, 10.4, 0.6), blade=(0, 1, 0), hand_l=(-10.4, -2.0, 1.6), foot_l=(-2.2, 10.6, 0, 0), foot_r=(3.4, -3.4, 0, -45)),
        move(0.08, "out", seen=3, turn=28, lean=24, move=(-0.3, 6.8, -5.0)),
        move(0.12, "smooth", seen=3, lean=23), rest(0.40)]),
    # 4 a turn on the front foot, the other leg off the ground, and the edge goes all around
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.11, "smooth", seen=3, spin=-40, turn=-32, lean=12, side=5, move=(0.2, 3.4, -4.0), hand_r=(10.4, 4.4, 0.6), blade=(0.92, 0.34, 0.10), **seal(), foot_l=(-2.0, 5.0, 0, 0), foot_r=(3.6, 0.6, 1.4, -20)),
        move(0.08, "in", seen=3, spin=140, turn=-6, lean=12, side=0, move=(0, 3.4, -2.6), hand_r=(8.6, 7.6, 0.6), blade=(0.44, 0.89, 0.0), edge=(-0.89, 0.44, 0), hand_l=(-10.6, 3.6, 2.0), foot_r=(4.6, 4.4, 4.0, 0), foot_l=(-1.0, 3.4, 0, 0)),
        move(0.08, "line", seen=3, spin=360, turn=34, lean=16, side=-4, move=(-0.4, 3.6, -3.6), hand_r=(2.0, 8.6, -0.8), blade=(-0.84, 0.54, 0.0), edge=(-0.54, -0.84, 0), hand_l=(-11.6, -1.6, 3.6), foot_r=(3.6, 7.4, 0, 0), foot_l=(-3.0, -2.0, 0, 40)),
        move(0.09, "out", seen=3, turn=52, hand_r=(0.4, 7.6, -1.6), blade=(-0.99, 0.10, 0.0), edge=None),
        move(0.12, "smooth", seen=3, lean=15), rest(0.40)]),
    # 5 the point is lifted to the sky, something answers, and the arm brings it down
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.18, "smooth", seen=-3, turn=-24, lean=-10, side=2, nod=8, move=(0.4, 0.4, 0.4), hand_r=(3.6, 3.2, 11.4), blade=(0.04, -0.10, 0.99), **seal(), foot_l=(-1.6, 3.8, 3.4, 0), foot_r=(2.4, -1.4, 0, -40)),
        move(0.08, "smooth", seen=-3, hand_r=(3.6, 3.0, 11.8)),
        move(0.06, "in", seen=1, turn=-4, lean=14, nod=0, move=(0, 3.4, -2.6), hand_r=(3.6, 8.8, 3.6), blade=(0.02, 0.84, 0.54), edge=(0, 0.54, -0.84), hand_l=(-7.6, 6.0, 1.0), foot_l=(-2.4, 8.4, 0.6, 0)),
        move(0.05, "line", seen=5, turn=10, lean=30, move=(0, 5.4, -6.0), hand_r=(3.0, 8.4, -3.2), blade=(0, 0.97, -0.24), edge=(0, -0.24, -0.97), hand_l=(-10.6, -0.6, 3.0), foot_l=(-2.6, 10.2, 0, 0), foot_r=(3.4, -3.4, 0, -45)),
        move(0.09, "out", seen=6, turn=12, lean=34, move=(0, 5.8, -6.8), hand_r=(2.8, 7.8, -4.0), blade=(0, 0.95, -0.31), edge=None),
        move(0.22, "smooth", seen=6, lean=33), rest(0.46)]),
    # heavy: still, the blade upright and the two fingers against it, while the seven stars light up; then it shows them the enemy
    STYLE + "/heavy": (STANCE, False, [
        move(0.16, "smooth", seen=-1, turn=-6, lean=-3, side=0, nod=6, move=(0, -0.4, -1.4), hand_r=(1.6, 7.4, 2.4), blade=(0, -0.06, 1.0), hand_l=(-0.6, 7.6, 5.4), foot_l=(-2.2, 1.6, 0, 10), foot_r=(2.2, -1.6, 0, -30)),
        move(0.26, "smooth", seen=-3, lean=-9, nod=10, move=(0, -0.6, -0.4), hand_r=(2.2, 4.4, 11.0), blade=(0.02, -0.08, 1.0), hand_l=(-1.8, 7.8, 4.4)),
        move(0.08, "in", seen=1, turn=-2, lean=12, nod=0, move=(0, 3.2, -3.0), hand_r=(3.4, 8.8, 4.0), blade=(0, 0.80, 0.60), edge=(0, 0.6, -0.8), hand_l=(-7.4, 6.6, 1.4), foot_l=(-2.6, 7.8, 0.4, 0)),
        move(0.06, "line", seen=4, turn=12, lean=24, move=(0, 5.0, -5.2), hand_r=(2.6, 9.8, -0.8), blade=(0, 1.0, -0.06), edge=(0, -0.06, -1.0), hand_l=(-10.8, 0.4, 3.0), foot_l=(-2.8, 9.8, 0, 0), foot_r=(3.4, -3.4, 0, -45)),
        move(0.10, "out", seen=4, turn=14, lean=26, move=(0, 5.4, -5.6), edge=None),
        move(0.46, "smooth", seen=4, lean=25), rest(0.50)]),
    # V: the sword goes behind, the other hand throws the paper
    STYLE + "/martial": (STANCE, False, [
        move(0.11, "smooth", turn=52, lean=2, side=-3, move=(-0.6, -0.6, -2.0), hand_r=(8.0, 3.0, -3.6), blade=(0.62, -0.50, -0.60), hand_l=(-2.0, 3.6, 4.6), foot_l=(-2.0, 3.8, 0.6, 10)),
        move(0.05, "in", turn=0, lean=12, side=0, move=(0, 2.4, -2.8), hand_l=(-3.4, 9.4, 2.6), foot_l=(-2.4, 7.0, 0, 0)),
        move(0.05, "line", turn=-34, lean=16, side=3, move=(0.4, 3.8, -3.4), hand_r=(9.6, -2.4, -3.0), blade=(0.52, -0.80, -0.30), hand_l=(-1.2, 11.6, 1.6)),
        move(0.12, "out", turn=-38, lean=17), move(0.12, "smooth", lean=15), rest(0.36)]),
    # V held: seven steps, one star each; on the last the blade calls all of the sky
    STYLE + "/secret": (STANCE, False, [
        *[one for i in range(6) for one in step(i)],
        move(SKY - 6 * STEP, "smooth", seen=-3, turn=-20, lean=-10, side=2, nod=8, move=(0.4, 0.4, 1.0), hand_r=(3.4, 3.0, 11.6), blade=(0.04, -0.08, 0.99), **seal(), foot_l=(-1.6, 3.6, 4.4, 0), foot_r=(2.2, -0.8, 0, -35)),
        move(0.22, "smooth", seen=-3, lean=-12, hand_r=(3.4, 2.8, 12.0)),
        move(0.07, "in", seen=1, turn=-4, lean=16, nod=0, move=(0, 3.6, -3.0), hand_r=(3.4, 8.8, 3.4), blade=(0.02, 0.82, 0.57), edge=(0, 0.57, -0.82), hand_l=(-7.6, 6.0, 1.0), foot_l=(-2.6, 8.6, 0.6, 0)),
        move(0.05, "line", seen=6, turn=10, lean=36, move=(0, 5.6, -7.6), hand_r=(3.0, 8.0, -4.6), blade=(0, 0.86, -0.50), edge=(0, -0.5, -0.86), hand_l=(-11.0, 0.6, 3.6), foot_l=(-3.0, 10.4, 0, 0), foot_r=(3.6, -3.6, 0, -45)),
        move(0.10, "out", seen=7, lean=40, move=(0, 5.8, -8.4), edge=None),
        move(0.36, "smooth", seen=7, lean=38), rest(0.50)]),
}

PIERCES = {STYLE + "/strike_3", STYLE + "/martial"}
HOLDS = {STYLE + "/heavy": 2}
GRIPS = {STYLE + "/stance": dict(hand=[0.50, -0.30, -0.92], blade=[-0.30, 0.34, -0.89], edge=[-0.2, -0.85, -0.35], elbow=[1.05, -0.75, -0.30])}
CUTS = {STYLE + "/martial": (0.14, 0.20), STYLE + "/secret": (0.14, 0.20)}
SWINGS = {STYLE + "/secret": [{"from": round(STEP * i + 0.11, 2), "to": round(STEP * i + 0.20, 2)} for i in range(1, 6)] + [{"from": round(SKY + 0.24, 2), "to": FALLS}]}
STOMPS = {STYLE + "/strike_5": [0.38], STYLE + "/secret": [FALLS]}


def arc(at, size, roll, up=1.15, ahead=0.4, wide=200):
    """The cut leaves stars. @param roll as for a crescent"""
    return {"at": round(at, 2), "kind": "star_arc", "size": size, "ahead": ahead, "up": up, "roll": roll, "arc": wide}


SHOCKS = {
    STYLE + "/strike_1": [arc(0.13, 3.0, 208, 1.3)],
    STYLE + "/strike_2": [arc(0.12, 3.0, 18)],
    STYLE + "/strike_3": [arc(0.17, 4.6, 90, 1.3, 0.2, 22), {"at": 0.18, "kind": "wave", "size": 0.9, "ahead": 1.8, "up": 1.3}],
    STYLE + "/strike_4": [arc(0.17, 3.5, 180, 1.1, 0.0, 350)],
    STYLE + "/strike_5": [arc(0.33, 3.4, 270, 1.4, 0.6, 180)],
    STYLE + "/heavy": [arc(0.50, 3.8, 270, 1.5, 0.6, 180)],
    STYLE + "/ender_rise": [arc(0.36, 3.5, 90, 1.4, 0.6)],
    STYLE + "/ender_repel": [arc(0.36, 3.4, 180, 1.2, 0.6)],
    STYLE + "/ender_sweep": [arc(0.35, 3.7, 0, 0.8, 0.0, 350)],
    STYLE + "/counter": [arc(0.06, 3.1, 20)],
    STYLE + "/air_1": [arc(0.10, 2.9, 200, 1.2)],
    STYLE + "/air_2": [arc(0.10, 2.9, 20, 1.2)],
    STYLE + "/air_slam": [arc(0.20, 3.3, 270, 1.4, 0.6)],
    STYLE + "/secret": [arc(STEP * i + 0.12, 2.9, 14 if i % 2 == 0 else 208, 1.2) for i in range(6)] + [arc(FALLS - 0.06, 4.2, 270, 1.6, 0.6, 180)],
}
