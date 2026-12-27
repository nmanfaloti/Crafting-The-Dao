"""
The sabre, and the tiger that comes down from the mountain, the style of the Peng. A wide and heavy blade with a single edge: it is thrown
from the hips, goes round the head to gather itself, and comes down on the ground. Told as in combat_anims.py. What is not told here comes
from the weapon in BASES: see combat_inherit.py.
"""
from combat_moments import move, rest

PLAIN = "sabre"
STYLE = "sabre/tiger"

# low on wide feet, the sabre lying back on the right shoulder, the left hand a claw ahead
STANCE = dict(turn=-36, lean=11, side=0, nod=0, move=(0.3, -0.6, -3.4), hand_r=(7.4, 3.6, 0.4), blade=(0.30, -0.62, 0.72), edge=None,
    hand_l=(-3.6, 8.4, -2.0), both=0.0, seen=0.0, exact=False, foot_r=(4.6, -4.6, 0, -55), foot_l=(-3.0, 4.6, 0, 0))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.2, lean=13, move=(0.3, -0.5, -3.8), hand_l=(-3.6, 8.2, -2.5)), rest(1.2)]),
    # 1 from the shoulder down across to the left knee: all the body falls behind it, the left palm pushes the wrist
    STYLE + "/strike_1": (STANCE, False, [
        move(0.15, "smooth", turn=-66, lean=-4, side=8, move=(1.4, -2.4, -2.4), hand_r=(6.6, 3.2, 4.6), blade=(0.30, -0.80, 0.52), hand_l=(-4.6, 8.0, 0.6), foot_l=(-2.8, 4.0, 1.4, 0)),
        move(0.06, "in", seen=2, turn=-6, lean=20, side=-3, move=(-0.2, 2.4, -3.6), hand_r=(4.0, 8.6, 1.4), blade=(0.12, 0.88, 0.46), edge=(-0.45, 0.40, -0.80), hand_l=(-3.0, 7.4, -1.0), foot_l=(-3.6, 7.6, 0, 5)),
        move(0.05, "line", seen=5, turn=38, lean=32, side=-10, move=(-1.0, 4.0, -5.2), hand_r=(1.4, 7.8, -4.4), blade=(-0.62, 0.62, -0.48), edge=(-0.6, -0.1, -0.8), hand_l=(-6.8, 4.0, -3.0)),
        move(0.08, "out", seen=6, turn=52, lean=36, side=-12, move=(-1.2, 4.2, -5.8), hand_r=(0.4, 6.8, -5.4), blade=(-0.88, 0.16, -0.45), edge=None),
        move(0.14, "smooth", seen=6, lean=35), rest(0.40)]),
    # 2 the blade goes round behind the head without a stop, and mows from the left to the right, the body turning with it
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.14, "smooth", seen=4, turn=60, lean=20, side=-6, move=(-0.8, 3.0, -5.0), hand_r=(-1.6, 6.2, 1.4), blade=(-0.70, -0.70, 0.10), hand_l=(-7.4, 4.6, -2.0), foot_r=(4.0, -1.0, 1.0, -25)),
        move(0.07, "in", seen=4, turn=8, lean=20, side=2, move=(0.2, 4.6, -5.0), hand_r=(3.8, 8.8, -1.6), blade=(-0.20, 0.98, 0.0), edge=(0.98, 0.2, 0), hand_l=(-8.4, 4.0, -3.0), foot_r=(4.2, 6.4, 0.8, -10)),
        move(0.06, "line", seen=4, turn=-46, lean=22, side=12, move=(1.0, 6.0, -5.8), hand_r=(11.0, 6.0, -1.6), blade=(0.92, 0.38, 0.0), edge=(0.38, -0.92, 0), hand_l=(-10.8, 3.6, -4.0), foot_r=(4.4, 9.6, 0, -5), foot_l=(-3.6, -3.4, 0, 35)),
        move(0.08, "out", seen=4, turn=-64, lean=24, side=16, move=(1.2, 6.2, -6.2), hand_r=(12.8, 2.4, -1.4), blade=(0.90, -0.40, 0.05), edge=None, hand_l=(-11.6, 1.0, -4.6)),
        move(0.14, "smooth", seen=4, lean=23), rest(0.42)]),
    # 3 both hands over the head, the feet leave the ground, and the sabre goes into it: it splits ahead
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.20, "smooth", seen=1, turn=-22, lean=-14, side=0, nod=6, move=(0.6, 3.6, -0.6), hand_r=(1.8, 3.8, 7.0), blade=(0.05, -0.72, 0.69), both=1.0, foot_l=(-2.8, 2.4, 1.0, 0), foot_r=(3.6, 2.0, 3.0, -30)),
        move(0.09, "smooth", seen=0, lean=-18, move=(0.4, 4.4, 3.4), hand_r=(1.6, 3.0, 7.2), blade=(0.04, -0.86, 0.50), foot_l=(-2.6, 3.0, 5.6, 0), foot_r=(3.4, 0.0, 6.4, -30)),
        move(0.06, "in", seen=4, turn=-8, lean=16, nod=0, move=(0, 5.6, -1.4), hand_r=(1.4, 8.6, 1.4), blade=(0, 0.86, 0.50), edge=(0, 0.5, -0.86), foot_l=(-3.2, 9.0, 0.8, 0), foot_r=(4.0, -1.6, 0.6, -35)),
        move(0.05, "line", seen=9, turn=-2, lean=44, nod=-10, move=(0, 7.0, -7.4), hand_r=(1.2, 6.8, -5.4), blade=(0, 0.88, -0.48), edge=(0, -0.48, -0.88), foot_l=(-3.8, 10.4, 0, 0), foot_r=(4.4, -2.6, 0, -40)),
        move(0.08, "out", seen=10, lean=47, move=(0, 7.2, -8.0), hand_r=(1.2, 6.4, -5.8), edge=None),
        move(0.24, "smooth", seen=10, lean=46), rest(0.48)]),
    # heavy: the point drags on the ground behind, then the whole back throws it up
    STYLE + "/heavy": (STANCE, False, [
        move(0.26, "smooth", seen=6, turn=-78, lean=26, side=10, move=(1.8, -2.4, -7.6), hand_r=(8.6, 0.6, -6.4), blade=(0.40, -0.76, -0.50), hand_l=(-3.6, 8.6, -1.6), foot_l=(-3.2, 5.6, 0, 0), foot_r=(5.0, -5.4, 0, -65)),
        move(0.16, "smooth", seen=6, turn=-82, lean=28, move=(1.8, -2.8, -8.2)),
        move(0.07, "in", seen=4, turn=-20, lean=18, side=2, move=(0.6, 3.0, -4.6), hand_r=(5.6, 7.6, -3.0), blade=(0.16, 0.92, -0.34), edge=(-0.1, 0.36, 0.93), both=0.4, foot_l=(-3.4, 8.4, 0.6, 0)),
        move(0.05, "line", seen=-2, turn=28, lean=-10, side=-6, move=(-0.4, 5.6, 0.4), hand_r=(2.6, 6.6, 6.2), blade=(-0.34, 0.30, 0.89), edge=(-0.3, -0.92, 0.2), both=1.0, foot_l=(-3.4, 8.8, 0, 5), foot_r=(4.0, 1.0, 2.4, -20)),
        move(0.08, "out", seen=-2, turn=42, lean=-18, move=(-0.6, 5.8, 1.0), hand_r=(2.0, 4.6, 8.0), blade=(-0.44, -0.34, 0.83), edge=None),
        move(0.26, "smooth", seen=-1, lean=-13, move=(-0.4, 5.6, -1.2), foot_r=(4.0, 1.0, 0, -25)), rest(0.46)]),
    # V: gathered to the ground, up with the sabre behind the back, over, and down with all of it
    STYLE + "/martial": (STANCE, False, [
        move(0.20, "smooth", seen=6, turn=-30, lean=38, nod=-14, move=(0, 0, -8.6), hand_r=(8.2, 1.0, -4.6), blade=(0.46, -0.74, -0.30), hand_l=(-4.4, 7.6, -5.0), foot_r=(4.4, -5.0, 0, -45), foot_l=(-3.6, 5.0, 0, 0)),
        move(0.07, "in", seen=0, turn=-10, lean=-4, nod=-12, move=(0, 0, 0.6), hand_r=(5.4, 4.6, 5.6), blade=(0.12, -0.60, 0.79), hand_l=(-7.0, 5.0, 4.0), foot_r=(2.4, -4.0, -3.0, -15), foot_l=(-2.2, -1.0, -2.0, 0)),
        move(0.26, "smooth", seen=-1, turn=-14, lean=-18, nod=6, move=(0, 0, 0), hand_r=(2.0, 2.8, 7.2), blade=(0.05, -0.90, 0.43), both=1.0, foot_r=(2.8, -6.0, 4.0, -25), foot_l=(-2.6, 1.0, 6.4, 0)),
        move(0.12, "smooth", lean=-22, hand_r=(1.8, 2.2, 7.0), blade=(0.05, -0.97, 0.20)),
        move(0.10, "in", seen=3, turn=-6, lean=22, nod=-6, hand_r=(1.4, 8.0, 2.4), blade=(0, 0.70, 0.71), edge=(0, 0.71, -0.70), foot_r=(3.0, -6.0, 2.0, -25), foot_l=(-2.8, 5.0, 3.0, 0)),
        move(0.05, "line", seen=9, turn=0, lean=48, nod=-10, move=(0, 2.4, -8.6), hand_r=(1.2, 6.6, -5.6), blade=(0, 0.86, -0.51), edge=(0, -0.51, -0.86), foot_l=(-4.0, 7.0, 0, 0), foot_r=(4.6, -5.4, 0, -40)),
        move(0.09, "out", seen=10, lean=52, move=(0, 2.6, -9.4), edge=None),
        move(0.30, "smooth", seen=10, lean=50), rest(0.50)]),
    # V held: three gashes. Down to the left, back down to the right, then up and into the ground
    STYLE + "/secret": (STANCE, False, [
        move(0.24, "smooth", seen=1, turn=-74, lean=-8, side=10, move=(1.8, -2.8, -3.0), hand_r=(6.4, 1.6, 5.4), blade=(0.40, -0.84, 0.36), hand_l=(-4.4, 8.6, 1.6), foot_l=(-2.8, 4.2, 2.6, 0)),
        move(0.12, "smooth", lean=-10),
        move(0.05, "in", seen=3, turn=-4, lean=20, side=-3, move=(0, 3.0, -3.6), hand_r=(4.0, 8.8, 1.2), blade=(0.12, 0.90, 0.42), edge=(-0.45, 0.40, -0.80), hand_l=(-6.0, 6.0, -1.0), foot_l=(-3.8, 9.0, 0, 5)),
        move(0.05, "line", seen=5, turn=44, lean=32, side=-10, move=(-1.0, 5.0, -5.4), hand_r=(1.2, 7.6, -4.4), blade=(-0.66, 0.58, -0.48), edge=(-0.6, -0.1, -0.8), hand_l=(-9.6, 2.0, -2.0)),
        move(0.08, "out", seen=5, turn=58, lean=35, side=-12, hand_r=(0.4, 6.4, -5.0), blade=(-0.92, 0.04, -0.38), edge=None),
        move(0.17, "smooth", seen=1, turn=52, lean=4, side=-6, move=(-0.8, 3.6, -2.4), hand_r=(0.6, 5.4, 5.6), blade=(-0.62, -0.66, 0.42), hand_l=(-8.4, 4.0, -1.0), foot_r=(4.2, 2.0, 2.0, -20)),
        move(0.05, "in", seen=3, turn=4, lean=20, side=2, move=(0.2, 5.6, -3.8), hand_r=(4.6, 8.8, 0.8), blade=(-0.10, 0.92, 0.38), edge=(0.5, 0.38, -0.78), foot_r=(4.4, 9.0, 0, -5)),
        move(0.05, "line", seen=5, turn=-46, lean=30, side=12, move=(1.0, 7.0, -5.8), hand_r=(10.4, 6.0, -3.6), blade=(0.74, 0.50, -0.45), edge=(0.5, -0.2, -0.84), hand_l=(-10.8, 3.0, -4.0), foot_l=(-3.6, -2.4, 0, 30)),
        move(0.08, "out", seen=5, turn=-60, lean=33, side=14, hand_r=(11.6, 2.8, -4.0), blade=(0.92, -0.10, -0.38), edge=None),
        move(0.20, "smooth", seen=0, turn=-18, lean=-18, side=0, nod=6, move=(0.4, 6.0, 4.6), hand_r=(1.8, 2.8, 7.2), blade=(0.05, -0.86, 0.50), both=1.0, foot_l=(-2.6, 4.0, 7.0, 0), foot_r=(3.4, 2.0, 8.0, -30)),
        move(0.09, "smooth", lean=-24, move=(0.4, 6.4, 5.4), hand_r=(1.8, 2.2, 7.0), blade=(0.05, -0.96, 0.27)),
        move(0.06, "in", seen=4, turn=-6, lean=18, nod=0, move=(0, 7.4, -1.0), hand_r=(1.4, 8.4, 1.6), blade=(0, 0.84, 0.54), edge=(0, 0.54, -0.84), foot_l=(-3.4, 11.0, 0.8, 0), foot_r=(4.2, 0.0, 0.6, -35)),
        move(0.05, "line", seen=10, turn=0, lean=50, nod=-10, move=(0, 8.6, -8.4), hand_r=(1.2, 6.6, -5.6), blade=(0, 0.86, -0.51), edge=(0, -0.51, -0.86), foot_l=(-4.2, 12.0, 0, 0), foot_r=(4.8, -1.6, 0, -40)),
        move(0.10, "out", seen=11, lean=54, move=(0, 8.8, -9.2), edge=None),
        move(0.34, "smooth", seen=11, lean=52), rest(0.54)]),
}
# the same with two gashes more in the ground: only what it does around it is not the same
ANIMS[STYLE + "/secret_unity"] = ANIMS[STYLE + "/secret"]

BASES = [("sword", PLAIN), (PLAIN, STYLE)]
ONE_EDGE = {PLAIN}
HOLDS = {STYLE + "/heavy": 1, STYLE + "/martial": 0}
CUTS = {STYLE + "/martial": (0.75, 0.80), STYLE + "/secret": (0.36, 0.46), STYLE + "/secret_unity": (0.36, 0.46)}
SWINGS = {STYLE + "/" + name: [{"from": 0.71, "to": 0.81}, {"from": 1.18, "to": 1.29}] for name in ("secret", "secret_unity")}
GRIPS = {STYLE + "/stance": dict(hand=[0.60, -0.40, -0.92], blade=[0.30, 0.82, -0.40], edge=[-0.3, -0.3, -0.9], elbow=[1.05, -0.75, -0.25])}


def rift(at, length, ahead=1.4, angle=0):
    return {"at": at, "kind": "rift", "size": length, "ahead": ahead, "roll": angle}


def gash(at, size, roll, ahead=2.6, up=1.5):
    return {"at": at, "kind": "gash", "size": size, "ahead": ahead, "up": up, "roll": roll}


def quake(at, size, ahead):
    return {"at": at, "kind": "quake", "size": size, "ahead": ahead}


def gashes(*angles):
    return [gash(0.43, 3.4, 218), gash(0.78, 3.4, -38), quake(1.27, 2.4, 2.0), gash(1.24, 4.2, 270, 3.0, 2.0), *(rift(1.27, 13, 2.0, angle) for angle in angles)]


SHOCKS = {
    STYLE + "/strike_3": [quake(0.40, 1.3, 1.9), rift(0.40, 6, 1.9)],
    STYLE + "/heavy": [gash(0.53, 1.9, 100, 2.2, 1.5)],
    STYLE + "/martial": [quake(0.80, 2.6, 1.2), rift(0.80, 11, 1.6)],
    STYLE + "/secret": gashes(-20, 0, 20),
    STYLE + "/secret_unity": gashes(-44, -22, 0, 22, 44),
}
