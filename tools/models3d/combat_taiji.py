"""
The sword of the supreme ultimate, the style of Wudang: slow and round, each blow comes out of the one before without a stop. The weight is
low, the hips lead, the blade is only the end of a circle that the whole body draws. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/taiji"
BASES = (("sword", STYLE),)

# sat on the right leg, the blade level before the body, the other hand open far behind it as a counterweight
STANCE = dict(turn=-46, lean=1, side=3, nod=0, move=(0.6, -1.8, -2.4), hand_r=(4.6, 7.0, -2.0), blade=(-0.30, 0.93, 0.20), edge=None,
    hand_l=(-8.6, 0.6, 3.4), both=0.0, seen=0.0, exact=False, foot_r=(3.4, -4.2, 0, -65), foot_l=(-1.8, 4.6, 0, 0))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [
        move(1.3, "smooth", turn=-42, lean=2.5, move=(0.4, -1.5, -2.9), hand_r=(4.6, 7.2, -2.7), hand_l=(-8.7, 0.8, 2.7)), rest(1.3)]),
    # 1 out of the left hip, wide and rising to the right: both arms open
    STYLE + "/strike_1": (STANCE, False, [
        move(0.18, "smooth", seen=5, turn=56, lean=20, side=-6, move=(-1.2, 0.6, -4.6), hand_r=(-0.6, 6.6, -5.2), blade=(-0.93, 0.05, -0.36), hand_l=(-4.6, 6.6, 0.6), foot_l=(-3.0, 4.6, 0, 20)),
        move(0.07, "in", seen=4, turn=14, lean=15, side=0, move=(0, 2.4, -4.0), hand_r=(3.4, 8.8, -2.4), blade=(-0.20, 0.97, -0.08), edge=(0.95, 0.2, 0.25), hand_l=(-8.0, 4.6, -1.0), foot_l=(-3.0, 6.6, 0, 10)),
        move(0.08, "line", seen=2, turn=-36, lean=11, side=9, move=(0.8, 3.6, -3.8), hand_r=(10.2, 6.6, 1.2), blade=(0.88, 0.42, 0.24), edge=(0.4, -0.9, 0.1), hand_l=(-11.4, 3.6, -2.0), foot_l=(-3.0, 7.4, 0, 0)),
        move(0.10, "out", turn=-56, lean=9, side=13, move=(1.2, 3.8, -4.0), hand_r=(12.2, 3.4, 2.8), blade=(0.93, -0.12, 0.36), edge=None, hand_l=(-12.0, 1.4, -2.6)),
        move(0.12, "smooth", lean=8, move=(1.3, 3.6, -4.2)), rest(0.40)]),
    # 2 it goes on over the head and falls back on the left, the chest after it
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.16, "smooth", turn=-52, lean=-6, side=5, move=(0.8, 1.2, -1.6), hand_r=(8.0, 2.4, 7.2), blade=(0.62, -0.50, 0.60), hand_l=(-6.4, 8.0, 1.0), foot_r=(3.4, -2.6, 0.4, -50)),
        move(0.07, "in", turn=-6, lean=12, side=0, move=(0, 3.0, -3.0), hand_r=(5.6, 8.6, 1.4), blade=(0.12, 0.95, 0.30), edge=(-0.75, 0.1, -0.65), hand_l=(-9.4, 4.0, 0.4), foot_l=(-2.6, 7.0, 0, 5)),
        move(0.08, "line", seen=4, turn=42, lean=24, side=-9, move=(-0.8, 4.2, -5.0), hand_r=(0.8, 8.0, -4.0), blade=(-0.84, 0.46, -0.28), edge=(-0.45, -0.5, -0.7), hand_l=(-11.4, -1.6, 2.6), foot_l=(-3.0, 8.0, 0, 10)),
        move(0.10, "out", seen=5, turn=58, lean=27, side=-12, move=(-1.2, 4.2, -5.6), hand_r=(-0.4, 7.0, -4.8), blade=(-0.96, -0.02, -0.28), edge=None),
        move(0.12, "smooth", seen=5, lean=26), rest(0.42)]),
    # 3 sat almost on the ground, a whole turn: the leg and the blade draw the same circle
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.16, "smooth", seen=6, spin=-40, turn=-34, lean=20, side=5, move=(0.2, 3.0, -7.0), hand_r=(10.6, 4.0, -2.4), blade=(0.94, 0.28, -0.14), hand_l=(-8.8, 5.6, 1.0), foot_l=(-2.2, 5.0, 0, 0), foot_r=(4.4, 1.0, 0.6, -20)),
        move(0.09, "in", seen=6, spin=150, turn=-6, lean=20, side=0, move=(0, 3.0, -7.8), hand_r=(8.6, 7.4, -1.6), blade=(0.44, 0.89, -0.08), edge=(-0.89, 0.44, 0), hand_l=(-11.4, 2.6, 2.4), foot_r=(6.4, 6.2, 0.6, -10), foot_l=(-1.2, 3.2, 0, 0)),
        move(0.09, "line", seen=6, spin=360, turn=36, lean=20, side=-4, move=(-0.4, 3.0, -7.4), hand_r=(2.0, 8.6, -2.0), blade=(-0.86, 0.50, -0.08), edge=(-0.5, -0.86, 0), hand_l=(-11.8, -1.8, 4.0), foot_r=(3.6, 7.6, 0, 0), foot_l=(-3.2, -2.0, 0, 40)),
        move(0.10, "out", seen=6, turn=52, hand_r=(0.4, 7.6, -2.8), blade=(-0.99, 0.06, -0.08), edge=None),
        move(0.14, "smooth", seen=5, lean=18, move=(-0.4, 2.8, -6.4)), rest(0.44)]),
    # 4 the point goes out as a hook, then all of the body sits back and takes with it whoever is there
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.14, "smooth", seen=3, turn=30, lean=18, side=-2, move=(-0.2, 4.6, -4.6), hand_r=(3.0, 8.8, -1.0), blade=(-0.46, 0.88, 0.05), hand_l=(-9.6, 4.6, 0.0), foot_r=(3.4, 2.6, 0.6, -20), foot_l=(-2.6, 4.8, 0.4, 10)),
        move(0.08, "in", seen=3, turn=6, lean=22, side=0, move=(0, 5.8, -5.4), hand_r=(5.6, 8.9, -0.4), blade=(0.10, 0.99, 0.02), edge=(0.99, -0.1, 0), hand_l=(-10.4, 3.4, 0.0), foot_l=(-2.6, 9.4, 0, 0), foot_r=(3.4, -1.4, 0, -40)),
        move(0.09, "line", seen=2, turn=-40, lean=6, side=7, move=(1.0, 0.4, -5.6), hand_r=(9.8, 4.4, -1.0), blade=(0.44, 0.87, 0.22), edge=(0.86, -0.46, 0.1), hand_l=(-6.6, 8.6, 1.6)),
        move(0.12, "out", seen=2, turn=-66, lean=-2, side=10, move=(1.6, -2.6, -6.2), hand_r=(10.6, -0.6, -0.4), blade=(0.22, 0.95, 0.20), edge=None, hand_l=(-4.6, 9.4, 1.4), foot_l=(-2.4, 7.4, 0, 0)),
        move(0.12, "smooth", seen=2, lean=-1), rest(0.42)]),
    # 5 what was gathered goes: the blade falls from over the head and the other palm with it, the foot goes into the ground
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.18, "smooth", turn=-44, lean=-12, side=2, nod=6, move=(0.8, -1.4, -0.4), hand_r=(6.4, 2.4, 8.6), blade=(0.30, -0.62, 0.72), hand_l=(-6.0, 7.0, 6.4), foot_l=(-2.0, 4.0, 3.0, 0), foot_r=(3.2, -3.4, 0, -55)),
        move(0.07, "in", seen=1, turn=-8, lean=14, side=0, nod=0, move=(0, 3.4, -2.6), hand_r=(4.0, 8.8, 2.0), blade=(0.04, 0.92, 0.38), edge=(0, 0.38, -0.92), hand_l=(-5.0, 8.6, 1.6), foot_l=(-2.4, 8.4, 0.6, 0)),
        move(0.06, "line", seen=6, turn=8, lean=33, move=(0, 5.6, -6.2), hand_r=(3.4, 8.0, -3.6), blade=(0, 0.96, -0.26), edge=(0, -0.26, -0.96), hand_l=(-4.4, 8.4, -2.4), foot_l=(-2.6, 10.4, 0, 0), foot_r=(3.4, -3.4, 0, -45)),
        move(0.09, "out", seen=7, turn=10, lean=37, move=(0, 6.0, -7.0), hand_r=(3.2, 7.4, -4.4), blade=(0, 0.94, -0.34), edge=None, hand_l=(-4.4, 8.0, -3.4)),
        move(0.24, "smooth", seen=7, lean=36), rest(0.48)]),
    # heavy: the blade draws a whole circle before the body, slowly, then the body turns twice as fast with all that circle took
    STYLE + "/heavy": (STANCE, False, [
        move(0.20, "smooth", seen=1, turn=40, lean=8, side=-4, move=(-0.6, 0.4, -3.6), hand_r=(0.2, 7.6, -3.6), blade=(-0.80, 0.50, -0.34), hand_l=(-6.0, 7.0, 3.6), foot_l=(-3.0, 4.4, 0, 15)),
        move(0.20, "smooth", seen=1, turn=-50, lean=2, side=8, move=(0.8, -0.8, -4.4), hand_r=(10.6, 1.6, 0.4), blade=(0.86, -0.36, 0.36), hand_l=(-6.0, 8.8, 0.6)),
        move(0.10, "in", seen=5, spin=130, turn=-10, lean=14, side=0, move=(0, 2.0, -5.0), hand_r=(8.8, 7.2, 0.0), blade=(0.50, 0.86, 0.0), edge=(-0.86, 0.5, 0), hand_l=(-11.0, 2.0, 1.6), foot_r=(4.6, 4.4, 2.0, -10), foot_l=(-1.6, 3.6, 0.8, 0)),
        move(0.12, "line", seen=5, spin=360, turn=34, lean=18, side=-4, move=(0, 3.4, -5.6), hand_r=(2.0, 8.6, -0.6), blade=(-0.84, 0.54, 0.0), edge=(-0.54, -0.84, 0), hand_l=(-11.8, -2.4, 3.6), foot_r=(3.4, 7.6, 0, 0), foot_l=(-3.2, -2.4, 0, 40)),
        move(0.12, "out", seen=5, turn=54, lean=20, hand_r=(0.4, 7.6, -1.4), blade=(-0.99, 0.10, 0.0), edge=None),
        move(0.26, "smooth", seen=5, lean=18, move=(0, 3.2, -5.2)), rest(0.46)]),
    # V: the flat of the blade offered, soft, the wrist turning on itself: it waits for another blade to stick to
    STYLE + "/martial": (STANCE, False, [
        move(0.14, "out", turn=-20, lean=2, side=0, move=(0.2, -1.6, -4.0), hand_r=(4.2, 8.4, -0.4), blade=(-0.62, 0.42, 0.66), hand_l=(-5.4, 7.0, 1.6), foot_l=(-2.4, 5.0, 0, 0)),
        move(0.34, "smooth", turn=-8, hand_r=(3.0, 8.6, 0.6), blade=(-0.70, 0.60, 0.38), hand_l=(-5.0, 7.4, 0.6)),
        move(0.34, "smooth", turn=-20, hand_r=(4.4, 8.4, -0.6), blade=(-0.52, 0.46, 0.72), hand_l=(-5.4, 7.0, 1.8)),
        move(0.24, "smooth", turn=-10, hand_r=(3.4, 8.6, 0.4), blade=(-0.66, 0.58, 0.46)), rest(0.34)]),
    # it came: the blade never leaves the other one, takes it round the whole body, then opens and lets it go
    STYLE + "/martial_answer": (STYLE + "/martial", False, [
        move(0.10, "smooth", seen=2, spin=-30, turn=24, lean=6, side=-3, move=(-0.4, 0, -4.2), hand_r=(1.6, 8.6, 0.0), blade=(-0.72, 0.68, 0.10), hand_l=(-7.6, 5.6, 0.0), foot_r=(3.4, -2.0, 0, -40)),
        move(0.62, "smooth", seen=3, spin=330, turn=10, lean=12, side=0, move=(0, 1.0, -5.0), hand_r=(5.0, 8.8, 0.4), blade=(-0.10, 0.99, 0.08), hand_l=(-10.8, 2.0, 1.4), foot_r=(4.0, 3.0, 0, -10), foot_l=(-2.4, 2.6, 0, 10)),
        move(0.07, "in", seen=3, spin=350, turn=-14, lean=16, move=(0, 3.0, -4.6), hand_r=(7.8, 8.0, 0.4), blade=(0.40, 0.91, 0.08), edge=(0.9, -0.4, 0), hand_l=(-10.4, 3.4, 0.0), foot_l=(-2.6, 7.6, 0, 0)),
        move(0.07, "line", seen=3, spin=360, turn=-44, lean=14, side=9, move=(0.8, 4.4, -4.8), hand_r=(11.4, 5.4, 0.6), blade=(0.94, 0.30, 0.10), edge=(0.3, -0.94, 0), hand_l=(-11.8, 2.6, -1.6)),
        move(0.10, "out", seen=3, turn=-60, side=14, hand_r=(12.8, 2.6, 0.8), blade=(0.94, -0.30, 0.10), edge=None),
        move(0.18, "smooth", seen=3, lean=12), rest(0.44)]),
    # V held: the point draws the circle on the ground all around, then the body stands in its middle and lets everything come
    STYLE + "/secret": (STANCE, False, [
        move(0.10, "smooth", seen=6, spin=-30, turn=-30, lean=22, side=4, move=(0.2, 1.0, -6.4), hand_r=(9.6, 5.6, -5.0), blade=(0.62, 0.40, -0.66), hand_l=(-8.6, 4.6, 2.4)),
        move(0.24, "smooth", seen=6, spin=330, turn=20, lean=22, side=-2, move=(0, 1.0, -6.8), hand_r=(5.4, 8.0, -5.0), blade=(-0.10, 0.74, -0.66), hand_l=(-11.0, 0.8, 4.0), foot_r=(4.0, 2.8, 0, -10), foot_l=(-2.6, 1.6, 0, 10)),
        move(0.14, "out", seen=1, spin=360, turn=0, lean=-2, side=0, move=(0, 0, -3.4), hand_r=(2.4, 8.4, 0.2), blade=(-0.04, 0.10, 0.99), hand_l=(-2.6, 8.4, 0.6), foot_l=(-3.4, 1.0, 0, 15), foot_r=(3.4, 0.6, 0, -15)),
        move(0.80, "smooth", lean=0, move=(0, 0, -4.2), hand_r=(2.4, 8.4, -0.6), hand_l=(-2.6, 8.4, -0.2)),
        move(0.62, "smooth", lean=-1, move=(0, 0, -3.6), hand_r=(2.4, 8.2, 0.4), hand_l=(-2.6, 8.2, 0.8)),
        move(0.22, "smooth", seen=1, turn=-26, lean=-8, move=(0.2, -0.8, -4.8), hand_r=(4.8, 3.4, 5.4), blade=(0.10, -0.46, 0.88), hand_l=(-6.0, 4.6, 5.0)),
        move(0.07, "in", seen=4, turn=-4, lean=16, move=(0, 2.0, -5.4), hand_r=(7.8, 7.4, -1.0), blade=(0.50, 0.84, -0.20), edge=(-0.8, 0.5, 0), hand_l=(-8.8, 6.6, -1.6), foot_l=(-3.2, 5.6, 0, 5)),
        move(0.07, "line", seen=5, turn=6, lean=26, move=(0, 3.0, -7.0), hand_r=(12.2, 4.0, -2.4), blade=(0.96, 0.24, -0.16), edge=(0.2, -0.96, 0), hand_l=(-12.0, 3.6, -3.6)),
        move(0.10, "out", seen=5, lean=28, hand_r=(12.8, 2.6, -2.8), blade=(0.98, 0.04, -0.18), edge=None),
        move(0.24, "smooth", seen=5, lean=26), rest(0.46)]),
}
# when the circle gives back, in seconds: the boon of the secret ends at that very moment
GIVES = 2.24

PIERCES = {STYLE + "/martial", STYLE + "/secret"}
GRIPS = {STYLE + "/stance": dict(hand=[0.50, -0.44, -0.98], blade=[-0.34, 0.40, -0.85], edge=[-0.2, -0.85, -0.35], elbow=[1.05, -0.75, -0.30])}
HOLDS = {STYLE + "/heavy": 2, STYLE + "/martial": 0}
CUTS = {STYLE + "/martial": (0.10, 0.15), STYLE + "/martial_answer": (0.72, 0.86), STYLE + "/secret": (0.15, 0.20)}
STOMPS = {STYLE + "/strike_5": [0.28], STYLE + "/secret": [GIVES]}


def ink(at, size, roll, up=1.1, ahead=0.4, arc=200):
    """A stroke of the brush around the body, as wide as a crescent is. @param roll as for a crescent"""
    return {"at": round(at, 2), "kind": "ink", "size": size, "ahead": ahead, "up": up, "roll": roll, "arc": arc}


def water(at, size, ahead=0.0):
    """The ground answers as a lake does."""
    return {"at": round(at, 2), "kind": "water", "size": size, "ahead": ahead}


def principles(at, size, delay, up=1.2, ahead=1.3):
    """The two inks turn around each other before the body. @param delay how long it stays, in seconds"""
    return {"at": round(at, 2), "kind": "two_inks", "size": size, "ahead": ahead, "up": up, "delay": delay}


SHOCKS = {
    STYLE + "/strike_1": [ink(0.19, 3.1, 14, arc=210), water(0.28, 1.8, 0.6)],
    STYLE + "/strike_2": [ink(0.17, 3.1, 212, 1.3, arc=210), water(0.27, 1.8, 0.6)],
    STYLE + "/strike_3": [ink(0.17, 3.4, 180, 0.55, 0.0, 350), water(0.22, 3.4)],
    STYLE + "/strike_4": [ink(0.16, 3.0, 6, 1.1, 0.8, 170), water(0.24, 2.2, 1.8)],
    STYLE + "/strike_5": [ink(0.19, 3.6, 270, 1.4, 0.6, 200), water(0.30, 3.8, 1.8), {"at": 0.30, "kind": "quake", "size": 1.8, "ahead": 1.8}],
    STYLE + "/heavy": [principles(0.04, 1.5, 0.46), ink(0.41, 4.4, 180, 0.8, 0.0, 350), ink(0.48, 3.4, 180, 1.7, 0.0, 350), water(0.52, 5.0), {"at": 0.54, "kind": "wave", "size": 1.6, "ahead": 0.4, "up": 1.0}],
    STYLE + "/ender_rise": [ink(0.36, 3.6, 90, 1.4, 0.6), water(0.36, 2.6, 1.2)],
    STYLE + "/ender_repel": [ink(0.36, 3.4, 180, 1.2, 0.6), water(0.38, 3.0, 1.0)],
    STYLE + "/ender_sweep": [ink(0.35, 3.8, 0, 0.8, 0.0, 350), water(0.42, 3.8)],
    STYLE + "/counter": [ink(0.06, 3.2, 20)],
    STYLE + "/air_1": [ink(0.10, 3.0, 200, 1.2)],
    STYLE + "/air_2": [ink(0.10, 3.0, 20, 1.2)],
    STYLE + "/air_slam": [ink(0.20, 3.4, 270, 1.4, 0.6), water(0.28, 3.6, 0.8), {"at": 0.28, "kind": "quake", "size": 1.8, "ahead": 0.8}],
    STYLE + "/martial_answer": [ink(0.10, 2.6, 180, 1.2, 0.0, 350), ink(0.38, 2.8, 180, 0.9, 0.0, 350), ink(0.72, 3.8, 10, 1.1, 0.4, 220), water(0.78, 3.6, 1.6)],
    STYLE + "/secret": [ink(0.12, 3.2, 180, 0.2, 0.0, 350)],
}
