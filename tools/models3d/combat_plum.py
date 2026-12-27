"""
The twenty-four swords of the plum blossom, the style of Mount Hua: the sword upright before the chest, two fingers of the left hand along
it. Quick crossed cuts, a thrust, a whole turn, and a rising cut that opens a flower. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/plum"
BASES = (("sword", STYLE),)

STANCE = dict(turn=-34, lean=3, side=0, nod=0, move=(0.2, -0.8, -1.4), hand_r=(4.4, 6.6, -4.2), blade=(-0.12, 0.52, 0.85), edge=None,
    hand_l=(-3.4, 8.6, -0.4), both=0.0, seen=0.0, exact=False, foot_r=(3.0, -3.8, 0, -55), foot_l=(-1.8, 3.6, 0, 0))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.0, lean=4.5, move=(0.2, -0.7, -1.8), hand_r=(4.4, 6.5, -4.5), hand_l=(-3.4, 8.5, -0.7)), rest(1.0)]),
    # 1 falls from the right shoulder to the left hip
    STYLE + "/strike_1": (STANCE, False, [
        move(0.11, "smooth", turn=-56, lean=-2, side=4, move=(0.6, -1.6, -1.6), hand_r=(9.4, 2.4, 4.6), blade=(0.45, -0.25, 0.86), hand_l=(-6.6, 8.0, -0.6)),
        move(0.05, "in", seen=1, turn=-8, lean=10, side=0, move=(0.2, 2.0, -2.6), hand_r=(6.6, 7.6, 0.8), blade=(0.18, 0.95, 0.25), edge=(-0.7, 0, -0.7), hand_l=(-10.0, 3.0, -1.0), foot_l=(-2.0, 6.0, 0.6, 0)),
        move(0.05, "line", seen=3, turn=34, lean=17, side=-5, move=(-0.4, 3.0, -3.4), hand_r=(1.0, 7.8, -4.4), blade=(-0.72, 0.52, -0.46), edge=(-0.4, -0.2, -0.88), hand_l=(-11.0, -1.4, 1.0), foot_l=(-2.4, 7.6, 0, 0)),
        move(0.06, "out", seen=3, turn=44, lean=18, side=-6, hand_r=(-0.4, 7.0, -5.4), blade=(-0.90, 0.10, -0.42), edge=None),
        move(0.10, "smooth", seen=3, lean=17), rest(0.34)]),
    # 2 the same way back up, crossing the first
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.09, "smooth", seen=3, turn=48, lean=16, side=-6, hand_r=(-1.4, 6.0, -6.4), blade=(-0.80, -0.20, -0.56), hand_l=(-8.4, 5.4, -3.0)),
        move(0.05, "in", seen=2, turn=8, lean=10, side=0, move=(0, 3.4, -2.6), hand_r=(4.0, 8.4, -2.4), blade=(-0.20, 0.96, -0.18), edge=(0.7, 0, 0.7), hand_l=(-10.0, 3.0, -2.0)),
        move(0.05, "line", seen=0, turn=-34, lean=0, side=5, move=(0.4, 3.6, -1.6), hand_r=(9.4, 5.2, 4.2), blade=(0.62, 0.50, 0.60), edge=(0.5, -0.3, 0.8), hand_l=(-10.6, 4.6, -3.0), foot_r=(3.0, -1.0, 0.6, -45)),
        move(0.06, "out", turn=-46, lean=-3, side=6, hand_r=(10.4, 3.0, 5.4), blade=(0.76, 0.05, 0.65), edge=None),
        move(0.10, "smooth", lean=-2), rest(0.34)]),
    # 3 from there straight in: the point trembles at the end, as a branch does
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.10, "smooth", turn=-64, lean=2, side=0, move=(0.6, -1.0, -2.8), hand_r=(8.8, 0.6, 0.6), blade=(-0.04, 0.99, 0.10), hand_l=(-6.4, 9.0, 0.0), foot_l=(-1.6, 4.4, 1.2, 0), foot_r=(3.0, -3.8, 0, -55)),
        move(0.05, "in", seen=2, turn=-24, lean=12, move=(0, 2.6, -3.0), hand_r=(6.4, 6.4, 0.0), blade=(0, 1, 0.02), hand_l=(-10.0, 4.0, 0.0), foot_l=(-1.8, 8.0, 0.4, 0)),
        move(0.04, "line", seen=3, turn=12, lean=18, move=(0, 4.8, -4.0), hand_r=(5.4, 8.7, 0.6), blade=(0, 1, 0), hand_l=(-11.8, -3.0, 1.6), foot_l=(-2.0, 10.4, 0, 0)),
        move(0.05, "out", seen=3, turn=15, hand_r=(5.4, 8.7, 1.0), blade=(0.07, 0.99, 0.05)),
        move(0.05, "smooth", hand_r=(5.4, 8.7, 0.4), blade=(-0.06, 0.99, -0.03)),
        move(0.08, "smooth", lean=17, blade=(0, 1, 0)), rest(0.34)]),
    # 4 a whole turn on the toes, the blade stretched out flat
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.11, "smooth", seen=3, spin=-50, turn=-30, lean=12, side=4, move=(0.2, 3.6, -3.6), hand_r=(10.8, 3.0, -1.0), blade=(0.92, 0.36, 0.05), hand_l=(-8.4, 6.0, 0.0), foot_l=(-1.8, 6.4, 0, 0), foot_r=(2.6, 0.0, 1.0, -20)),
        move(0.07, "in", seen=3, spin=150, turn=-6, lean=12, side=0, move=(0, 4.0, -0.6), hand_r=(8.4, 7.2, 0.4), blade=(0.40, 0.92, 0.0), edge=(-0.92, 0.40, 0), hand_l=(-11.0, 2.0, 2.0), foot_r=(2.2, 4.0, 3.4, -10), foot_l=(-1.2, 4.0, 1.4, 0)),
        move(0.07, "line", seen=3, spin=360, turn=38, lean=14, side=-4, move=(-0.2, 4.4, -2.4), hand_r=(2.2, 8.4, 0.0), blade=(-0.88, 0.47, 0.0), edge=(-0.47, -0.88, 0), hand_l=(-11.4, -2.4, 3.4), foot_r=(3.0, 6.8, 0, 0), foot_l=(-2.8, -1.0, 0, 40)),
        move(0.07, "out", seen=3, turn=50, hand_r=(0.8, 7.8, -0.4), blade=(-0.99, 0.10, 0.0), edge=None),
        move(0.12, "smooth", seen=3, lean=13), rest(0.38)]),
    # 5 low, then all the body rises behind the blade: the flower opens over it, and it stays up a moment
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.14, "smooth", seen=6, turn=34, lean=30, side=-4, move=(-0.4, 2.6, -7.0), hand_r=(1.2, 6.0, -6.4), blade=(-0.60, 0.20, -0.77), hand_l=(-6.0, 7.0, -3.0), foot_l=(-2.8, 5.4, 0, 10), foot_r=(3.4, -3.4, 0, -40)),
        move(0.06, "in", seen=3, turn=2, lean=8, side=0, move=(0, 4.6, -2.0), hand_r=(4.8, 8.8, -1.6), blade=(-0.05, 0.98, -0.18), edge=(0, 0.18, 0.98), hand_l=(-9.6, 3.6, -4.0), foot_r=(2.4, 1.0, 1.0, -20)),
        move(0.05, "line", seen=0, turn=-20, lean=-8, move=(0, 5.2, 2.6), hand_r=(6.8, 5.8, 7.4), blade=(0.05, 0.34, 0.94), edge=(0, -0.94, 0.34), hand_l=(-9.8, 5.0, -5.0), foot_l=(-1.8, 5.4, 2.0, 15), foot_r=(2.2, 2.6, 4.0, -10)),
        move(0.08, "out", turn=-26, lean=-12, move=(0, 5.2, 3.0), hand_r=(7.0, 3.4, 9.0), blade=(0.06, -0.10, 0.99), edge=None),
        move(0.24, "smooth", lean=-8, move=(0, 5.0, -0.6), foot_l=(-1.8, 5.4, 0, 0), foot_r=(2.6, 0.6, 0, -20)), rest(0.44)]),
    # heavy: the fingers slide along the blade, then one step of five blocks behind the point
    STYLE + "/heavy": (STANCE, False, [
        move(0.24, "smooth", seen=1, turn=-74, lean=4, move=(0.8, -3.4, -5.0), hand_r=(9.6, -1.6, 0.6), blade=(-0.06, 0.99, 0.06), hand_l=(-4.6, 9.8, 0.8), foot_l=(-1.4, 4.4, 0, 0), foot_r=(3.2, -5.4, 0, -70)),
        move(0.18, "smooth", seen=1, turn=-78, lean=6, move=(0.8, -4.0, -5.8), hand_r=(9.8, -2.6, 0.6)),
        move(0.07, "in", seen=3, turn=-30, lean=26, move=(0, 3.4, -3.0), hand_r=(7.0, 6.6, 0.6), blade=(0, 1, 0), hand_l=(-10.4, 2.0, 0.6), foot_l=(-1.8, 9.6, 1.6, 0), foot_r=(2.6, -7.4, 1.6, -45)),
        move(0.05, "line", seen=5, turn=16, lean=30, move=(0, 6.0, -5.6), hand_r=(5.8, 8.8, 1.2), blade=(0, 0.99, -0.06), hand_l=(-12.2, -4.0, 2.6), foot_l=(-2.2, 12.0, 0, 0), foot_r=(2.8, -5.0, 0.2, -55)),
        move(0.08, "out", seen=5, turn=20, lean=31, move=(0, 6.2, -6.2), hand_r=(5.8, 8.8, 1.4)),
        move(0.30, "smooth", seen=5, lean=29), rest(0.46)]),
    # V: a step aside while the flat of the sword turns what comes, then three stings at the same place, each deeper
    STYLE + "/martial": (STANCE, False, [
        move(0.10, "out", turn=26, lean=2, side=-12, move=(-1.6, -0.4, -3.0), hand_r=(-1.0, 7.8, -0.6), blade=(-0.16, 0.10, 0.98), hand_l=(-6.4, 5.4, -2.0), foot_l=(-5.0, 2.0, 0, 20), foot_r=(2.0, -2.0, 1.2, -30)),
        move(0.14, "smooth", turn=-52, lean=6, side=0, move=(0, -0.8, -3.0), hand_r=(8.6, 1.4, 0.6), blade=(-0.10, 0.99, 0.08), hand_l=(-6.0, 8.8, 0.2), foot_l=(-2.0, 4.6, 0, 0), foot_r=(3.0, -4.0, 0, -55)),
        move(0.05, "in", seen=2, turn=2, lean=14, move=(0, 3.0, -3.4), hand_r=(5.6, 8.6, 1.0), blade=(-0.02, 1, 0.06), hand_l=(-11.0, 0.0, 1.0), foot_l=(-2.0, 7.4, 0, 0)),
        move(0.08, "smooth", seen=2, turn=-34, lean=12, move=(0, 1.8, -3.4), hand_r=(7.8, 3.4, 0.4), hand_l=(-8.6, 6.0, 0.0)),
        move(0.05, "in", seen=2, turn=8, lean=17, move=(0, 4.2, -3.8), hand_r=(5.4, 8.7, 0.6), blade=(0.02, 1, -0.02), hand_l=(-11.4, -1.4, 1.2), foot_l=(-2.0, 9.0, 0, 0)),
        move(0.10, "smooth", seen=2, turn=-46, lean=14, move=(0, 2.4, -4.4), hand_r=(8.6, 1.8, 0.4), blade=(0, 1, 0.02), hand_l=(-7.6, 7.4, 0.4)),
        move(0.06, "in", seen=4, turn=18, lean=25, move=(0, 6.2, -5.4), hand_r=(5.4, 8.8, 0.8), blade=(0, 1, 0), hand_l=(-12.0, -3.8, 2.4), foot_l=(-2.2, 11.8, 0, 0), foot_r=(2.8, -4.6, 0, -55)),
        move(0.08, "out", seen=4, turn=21, lean=26),
        move(0.26, "smooth", seen=4, lean=24), rest(0.44)]),
    # V held: the sword upright, two fingers on it; the body goes, and is there again with the blade behind the back
    STYLE + "/secret": (STANCE, False, [
        move(0.20, "smooth", seen=1, turn=-8, lean=-2, nod=6, move=(0, 0, -0.6), hand_r=(2.0, 7.6, -1.6), blade=(0, 0.02, 1), hand_l=(-0.6, 8.4, 2.4), foot_l=(-1.8, 1.4, 0, 0), foot_r=(1.8, -1.4, 0, -20)),
        move(0.10, "smooth", lean=-3),
        move(0.06, "in", seen=2, spin=180, turn=20, lean=10, nod=0, move=(0, 1.0, -1.6), hand_r=(8.0, 7.0, 0.0), blade=(0.6, 0.8, 0), hand_l=(-9.0, 4.0, 1.0)),
        move(0.08, "line", seen=2, spin=360, turn=44, lean=14, move=(0, 2.4, -4.0), hand_r=(1.4, 8.0, -2.0), blade=(-0.94, 0.30, -0.10), hand_l=(-11.0, -2.0, 3.0), foot_l=(-2.6, 6.0, 0, 0), foot_r=(3.0, -4.0, 0, -45)),
        move(1.10, "smooth", seen=1, turn=30, lean=6, move=(0, 1.0, -2.4), hand_r=(7.0, 3.0, -7.0), blade=(0.30, -0.80, -0.50), hand_l=(-4.0, 8.4, 0.6)),
        move(0.20, "smooth", lean=5), rest(0.40)]),
}

PIERCES = {STYLE + "/strike_3", STYLE + "/heavy", STYLE + "/martial"}
GRIPS = {STYLE + "/stance": dict(hand=[0.52, -0.42, -0.98], blade=[-0.16, 0.72, -0.66], edge=[-0.2, -0.6, -0.7], elbow=[1.05, -0.75, -0.30])}
HOLDS = {STYLE + "/heavy": 1, STYLE + "/martial": 0}
CUTS = {STYLE + "/martial": (0.53, 0.60), STYLE + "/secret": (0.30, 0.46)}
SWINGS = {STYLE + "/martial": [{"from": 0.24, "to": 0.30}, {"from": 0.37, "to": 0.43}]}


def flower(at, size, ahead=2.0, up=1.2):
    return {"at": at, "kind": "blossom", "size": size, "ahead": ahead, "up": up}


def petals(at, size, roll, up=1.1, ahead=0.4):
    return {"at": at, "kind": "petals", "size": size, "ahead": ahead, "up": up, "roll": roll}


SHOCKS = {
    STYLE + "/strike_1": [petals(0.13, 2.3, 215)],
    STYLE + "/strike_2": [petals(0.11, 2.3, 35)],
    STYLE + "/strike_3": [flower(0.19, 0.55, 3.0, 1.35)],
    STYLE + "/strike_4": [petals(0.14, 2.6, 180, 1.1, 0.0), petals(0.19, 2.6, 0, 1.1, 0.0)],
    STYLE + "/strike_5": [petals(0.17, 2.6, 90), flower(0.24, 1.7, 1.8, 2.0)],
    STYLE + "/heavy": [{"at": 0.50, "kind": "wave", "size": 1.1, "ahead": 1.0, "up": 1.2}, flower(0.55, 1.5, 3.2, 1.3)],
    STYLE + "/martial": [flower(0.28, 0.5, 2.8, 1.35), flower(0.41, 0.7, 2.9, 1.35), flower(0.57, 1.3, 3.2, 1.35)],
    STYLE + "/secret": [petals(0.34, 2.4, 180, 1.0, 0.0), petals(0.38, 2.4, 0, 1.4, 0.0)],
}
