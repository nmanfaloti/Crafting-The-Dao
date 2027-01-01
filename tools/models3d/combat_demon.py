"""
The demon of the heavens, the style of the cult, at the sword. Low, open, in no guard at all: the blade is dragged behind, and each blow is thrown
with the whole body. What it goes through burns black. The left hand is a claw: it holds the fire. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/demon"
BASES = (("sword", STYLE),)

# wide on both legs, the chest offered, the blade low behind; the left hand open before them
STANCE = dict(turn=-40, lean=16, side=4, nod=-8, move=(0.2, -0.6, -4.2), hand_r=(10.6, 1.4, -6.4), blade=(0.46, -0.58, -0.67), edge=None,
    hand_l=(-9.6, 6.4, 1.6), both=0.0, seen=0.0, exact=False, foot_r=(4.0, -4.4, 0, -55), foot_l=(-3.6, 4.0, 0, 10))
CLAW = dict(hand_l=(-10.8, 5.0, 3.4))


def cuts(blade, way):
    """The edge goes where the hand goes: what is square to the blade in it."""
    along = sum(b * w for b, w in zip(blade, way))
    edge = [w - along * b for b, w in zip(blade, way)]
    long = sum(e * e for e in edge) ** 0.5
    return dict(blade=blade, edge=tuple(round(e / long, 3) for e in edge))


# the secret, in seconds: the blade is up, the fire is called, and it comes out again
UP, CALLS, BURSTS = 0.40, 0.80, 1.20

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.1, lean=18, move=(0.2, -0.4, -4.8), hand_l=(-9.4, 6.8, 2.2)), rest(1.1)]),
    # 1 the blade that was dragged comes up from the ground, across the whole body
    STYLE + "/strike_1": (STANCE, False, [
        move(0.13, "smooth", seen=3, turn=-62, lean=24, side=8, move=(1.0, -0.4, -6.2), hand_r=(11.4, 0.4, -6.6), blade=(0.62, -0.50, -0.60), hand_l=(-8.8, 7.0, 0.6), foot_l=(-3.6, 5.6, 1.2, 5)),
        move(0.05, "in", seen=4, turn=-16, lean=20, side=2, move=(0.2, 3.0, -5.0), hand_r=(8.2, 7.8, -4.2), **cuts((0.44, 0.76, -0.48), (-0.8, 0.3, 0.7)), hand_l=(-10.0, 3.4, 2.4), foot_l=(-3.6, 10.4, 0.2, 10)),
        move(0.05, "line", seen=0, turn=30, lean=6, side=-6, move=(-0.4, 5.0, -2.8), hand_r=(1.6, 8.0, 4.8), **cuts((-0.62, 0.56, 0.55), (-0.7, -0.2, 0.75)), hand_l=(-11.4, -1.8, -1.0), foot_l=(-3.8, 11.6, 0, 15), foot_r=(4.0, -2.4, 0, -45)),
        move(0.07, "out", seen=-1, turn=46, lean=2, side=-10, hand_r=(-1.6, 6.0, 7.2), blade=(-0.86, 0.02, 0.51), edge=None),
        move(0.12, "smooth", seen=-1, lean=3), rest(0.40)]),
    # 2 from over the left shoulder, back down to the right: as one throws somebody away
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.13, "smooth", seen=1, turn=58, lean=10, side=-8, move=(-0.8, 5.0, -3.4), hand_r=(-2.4, 5.4, 8.6), blade=(-0.80, -0.34, 0.50), foot_r=(4.0, 2.0, 1.4, -30)),
        move(0.05, "in", seen=3, turn=14, lean=20, side=0, move=(0, 8.0, -4.8), hand_r=(3.0, 8.8, 3.0), **cuts((-0.36, 0.84, 0.41), (0.85, 0.2, -0.5)), hand_l=(-11.0, 1.0, 2.0), foot_r=(4.0, 12.0, 0.4, -10)),
        move(0.05, "line", seen=6, turn=-32, lean=28, side=8, move=(0.6, 9.8, -6.4), hand_r=(10.8, 6.2, -2.6), **cuts((0.72, 0.62, -0.31), (0.7, -0.5, -0.6)), hand_l=(-10.4, 4.6, 3.6), foot_r=(4.2, 14.4, 0, -10), foot_l=(-3.8, 5.6, 0, 35)),
        move(0.07, "out", seen=7, turn=-50, lean=31, side=11, hand_r=(12.2, 2.4, -4.6), blade=(0.86, -0.10, -0.50), edge=None),
        move(0.12, "smooth", seen=7, lean=30), rest(0.40)]),
    # 3 a whole turn on themself, the blade stretched out at the height of the waist
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.15, "smooth", spin=-150, seen=5, turn=-54, lean=18, side=6, move=(0.4, 10.4, -4.6), hand_r=(12.0, 2.6, -1.0), blade=(0.95, 0.10, -0.28), hand_l=(-8.6, 6.8, 0.6), foot_l=(-3.4, 12.6, 1.4, 0)),
        move(0.05, "in", spin=-270, seen=4, turn=-14, lean=18, side=0, move=(0.2, 12.4, -4.8), hand_r=(7.6, 8.0, -0.4), **cuts((0.48, 0.87, -0.08), (-1, 0.1, 0))),
        move(0.05, "line", spin=-360, seen=4, turn=40, lean=20, side=-7, move=(-0.6, 13.6, -5.4), hand_r=(1.0, 8.4, -0.6), **cuts((-0.90, 0.43, -0.06), (-0.5, -0.9, 0)), hand_l=(-11.6, -2.0, 3.0), foot_l=(-4.0, 19.4, 0, 10), foot_r=(4.4, 8.6, 0, -50)),
        move(0.08, "out", seen=4, turn=58, lean=21, side=-10, hand_r=(-0.8, 6.6, -1.2), blade=(-0.99, -0.06, -0.12), edge=None),
        move(0.12, "smooth", seen=4, lean=20), rest(0.42)]),
    # 4 off the ground, the blade high behind the head; it comes down with all their weight
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.12, "smooth", seen=5, turn=24, lean=30, side=0, move=(0, 13.4, -8.6), hand_r=(4.0, 5.2, 4.0), blade=(-0.30, 0.10, 0.95), foot_r=(3.8, 11.0, 0, -20)),
        move(0.12, "out", seen=-3, turn=-14, lean=-14, nod=4, move=(0.2, 16.4, 8.6), hand_r=(6.0, 1.6, 10.8), blade=(0.10, -0.62, 0.78), hand_l=(-10.8, 5.6, 5.0), foot_l=(-3.0, 19.0, 12.0, 0), foot_r=(3.4, 11.0, 10.0, -20)),
        move(0.06, "in", seen=1, turn=0, lean=18, nod=-4, move=(0, 20.0, 1.0), hand_r=(4.6, 8.6, 4.4), **cuts((0, 0.72, 0.69), (0, 0.6, -0.8)), foot_l=(-3.4, 24.0, 3.0, 0), foot_r=(3.8, 14.0, 2.6, -30)),
        move(0.05, "line", seen=7, turn=10, lean=42, move=(0, 21.6, -9.0), hand_r=(4.4, 8.4, -4.6), **cuts((0, 0.90, -0.44), (0, -0.4, -0.9)), hand_l=(-11.6, -2.6, 4.6), foot_l=(-3.8, 26.0, 0, 0), foot_r=(4.4, 13.0, 0, -45)),
        move(0.09, "out", seen=8, lean=46, move=(0, 21.8, -9.8), edge=None),
        move(0.18, "smooth", seen=8, lean=45), rest(0.48)]),
    # 5 the blade is torn out of the ground in an arc over them, and driven into it before them: all of it takes fire
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.20, "smooth", seen=1, turn=-46, lean=4, side=6, nod=0, move=(0.6, 21.0, -3.2), hand_r=(10.4, 0.6, 8.8), blade=(0.52, -0.50, 0.69), hand_l=(-9.6, 7.4, 3.0), foot_l=(-3.6, 27.0, 1.8, 0)),
        move(0.08, "smooth", lean=0, hand_r=(10.4, -0.4, 9.6)),
        move(0.05, "in", seen=3, turn=-6, lean=24, side=0, move=(0, 25.0, -4.6), hand_r=(6.4, 8.8, 3.0), **cuts((0.14, 0.84, 0.52), (-0.2, 0.5, -0.85)), hand_l=(-11.0, 1.6, 3.0), foot_l=(-3.8, 33.0, 0.6, 0)),
        move(0.05, "line", seen=9, turn=20, lean=46, side=-4, move=(-0.4, 27.0, -10.0), hand_r=(3.6, 8.2, -6.0), **cuts((-0.08, 0.80, -0.60), (-0.1, -0.6, -0.8)), hand_l=(-11.8, -3.4, 5.4), foot_l=(-4.2, 34.6, 0, 0), foot_r=(4.6, 20.0, 0, -50)),
        move(0.10, "out", seen=10, lean=50, move=(-0.4, 27.2, -10.8), edge=None),
        move(0.26, "smooth", seen=10, lean=49), rest(0.56)]),
    # heavy: they let the blade burn behind them, both arms wide; then one cut from one side of the world to the other
    STYLE + "/heavy": (STANCE, False, [
        move(0.24, "smooth", seen=2, turn=-78, lean=12, side=10, nod=0, move=(1.2, -2.0, -5.6), hand_r=(11.6, -2.6, -1.0), blade=(0.58, -0.81, 0.06), hand_l=(-10.8, 6.4, 4.6), foot_l=(-3.6, 4.4, 1.0, 0), foot_r=(4.4, -6.0, 0, -65)),
        move(0.18, "smooth", lean=9, turn=-84, hand_r=(11.4, -3.6, -0.4)),
        move(0.06, "in", seen=4, turn=-18, lean=22, side=0, nod=-6, move=(0.2, 3.6, -6.0), hand_r=(8.4, 7.8, -0.8), **cuts((0.52, 0.85, -0.06), (-1, 0.2, 0)), foot_l=(-4.0, 11.4, 0.4, 5)),
        move(0.06, "line", seen=5, turn=48, lean=28, side=-9, move=(-0.8, 6.4, -7.0), hand_r=(0.6, 8.4, -1.4), **cuts((-0.90, 0.43, -0.08), (-0.5, -0.9, 0)), hand_l=(-11.8, -3.6, 2.6), foot_l=(-4.4, 13.6, 0, 10), foot_r=(4.8, -4.4, 0, -55)),
        move(0.09, "out", seen=5, turn=68, lean=29, side=-12, hand_r=(-1.4, 6.0, -2.0), blade=(-0.99, -0.10, -0.08), edge=None),
        move(0.24, "smooth", seen=5, lean=28), rest(0.50)]),
    # V: bent to the ground, the blade in it, and through them; a line of fire is all that is left where they went
    STYLE + "/martial": (STANCE, False, [
        move(0.13, "smooth", seen=6, turn=-50, lean=40, side=4, nod=-14, move=(0.6, -1.4, -9.0), hand_r=(11.4, 1.0, -7.6), blade=(0.40, -0.72, -0.57), hand_l=(-8.4, 7.4, -1.6), foot_l=(-3.8, 5.0, 0, 5), foot_r=(4.4, -7.4, 0, -55)),
        move(0.05, "in", seen=6, turn=-16, lean=38, side=0, move=(0.2, 3.6, -8.0), hand_r=(8.6, 7.4, -5.6), **cuts((0.50, 0.78, -0.38), (-0.9, 0.1, 0.4)), foot_r=(4.0, 10.0, 1.4, -10)),
        move(0.09, "line", seen=5, turn=40, lean=26, side=-6, move=(-0.4, 5.0, -6.6), hand_r=(1.2, 8.4, -0.4), **cuts((-0.88, 0.47, 0.06), (-0.5, -0.9, 0.2)), hand_l=(-11.6, -2.0, 2.0), foot_r=(4.2, 11.0, 0, -10), foot_l=(-4.0, -3.4, 0, 40)),
        move(0.09, "out", seen=4, turn=58, lean=22, side=-9, hand_r=(-0.8, 6.4, 0.8), blade=(-0.98, 0.02, 0.20), edge=None),
        move(0.24, "smooth", seen=3, turn=30, lean=18, side=0), rest(0.40)]),
    # V held: the blade to the sky in one hand, the claw to the ground; all the fire is called back to it, and it comes down with all of it
    STYLE + "/secret": (STANCE, False, [
        move(0.22, "smooth", seen=1, turn=-20, lean=4, side=0, nod=0, move=(0, -0.6, -2.4), hand_r=(9.4, 6.0, 1.0), blade=(0.30, 0.72, 0.62), hand_l=(-11.0, 1.6, -4.0), foot_l=(-4.0, 3.4, 0, 15), foot_r=(4.4, -3.0, 0, -45)),
        move(UP - 0.22, "out", seen=-4, turn=-8, lean=-10, nod=12, move=(0, -1.0, -0.6), hand_r=(6.4, 1.6, 12.2), blade=(0.04, -0.06, 0.99), hand_l=(-11.6, 0.4, -5.6)),
        move(CALLS - UP, "smooth", lean=-13, nod=14, hand_r=(6.4, 1.8, 12.4), hand_l=(-11.8, 1.0, -5.0)),
        move(BURSTS - CALLS - 0.12, "smooth", lean=-17, move=(0, -1.4, -0.2), hand_r=(6.2, 0.6, 12.2), blade=(0.04, -0.44, 0.90)),
        move(0.06, "in", seen=1, turn=0, lean=16, nod=0, move=(0, 3.0, -3.4), hand_r=(4.8, 8.6, 4.4), **cuts((0, 0.74, 0.67), (0, 0.6, -0.8)), hand_l=(-11.2, 2.0, 3.0), foot_l=(-4.0, 9.4, 0.6, 5)),
        move(0.06, "line", seen=9, turn=12, lean=46, move=(0, 5.4, -10.2), hand_r=(4.2, 8.2, -5.6), **cuts((0, 0.84, -0.54), (0, -0.5, -0.85)), hand_l=(-11.8, -3.2, 5.0), foot_l=(-4.4, 12.0, 0, 5), foot_r=(4.8, -4.6, 0, -55)),
        move(0.10, "out", seen=10, lean=50, move=(0, 5.6, -11.0), edge=None),
        move(0.36, "smooth", seen=10, lean=49), rest(0.54)]),
}

HOLDS = {STYLE + "/heavy": 2}
CUTS = {STYLE + "/secret": (BURSTS - 0.06, BURSTS)}
SLASHES = {STYLE + "/martial": 1.4}
STOMPS = {STYLE + "/strike_4": [0.35], STYLE + "/strike_5": [0.38], STYLE + "/secret": [BURSTS]}
GRIPS = {STYLE + "/stance": dict(hand=[0.66, -0.56, -0.70], blade=[0.20, -0.30, -0.93], edge=[0, -1, 0.3], elbow=[1.0, -0.9, -0.05])}


def night(at, size, roll, up=1.1, ahead=0.2, wide=175):
    """The cut of the blade, black. @param roll as for a crescent"""
    return {"at": round(at, 2), "kind": "black_arc", "size": size, "ahead": ahead, "up": up, "roll": roll, "arc": wide}


def quake(at, size, ahead):
    return {"at": round(at, 2), "kind": "quake", "size": size, "ahead": ahead, "up": 0}


SHOCKS = {
    STYLE + "/strike_1": [night(0.17, 3.5, 140, 1.3)],
    STYLE + "/strike_2": [night(0.17, 3.7, 325, 1.3)],
    STYLE + "/strike_3": [night(0.17, 4.0, 180, 1.1, 0.0, 330)],
    STYLE + "/strike_4": [night(0.33, 4.4, 270, 1.8), quake(0.35, 1.6, 3.0)],
    STYLE + "/strike_5": [night(0.36, 5.0, 255, 1.8), quake(0.38, 2.4, 3.6), {"at": 0.38, "kind": "wave", "size": 1.6, "ahead": 2.0, "up": 0.8}],
    STYLE + "/heavy": [night(0.50, 6.2, 180, 1.1, 0.0, 230), {"at": 0.52, "kind": "wave", "size": 2.0, "ahead": 1.6, "up": 0.9}],
    STYLE + "/martial": [night(0.22, 4.6, 180, 0.9)],
    STYLE + "/ender_rise": [night(0.42, 3.8, 90, 1.3)],
    STYLE + "/ender_repel": [night(0.42, 3.8, 180, 1.1)],
    STYLE + "/ender_sweep": [night(0.44, 4.0, 0, 0.9, 0.0, 340)],
    STYLE + "/counter": [night(0.12, 3.6, 20)],
    STYLE + "/air_1": [night(0.14, 3.4, 200)],
    STYLE + "/air_2": [night(0.14, 3.4, 20)],
    STYLE + "/air_slam": [night(0.24, 4.0, 270, 1.4), quake(0.30, 1.4, 2.0)],
    STYLE + "/secret": [night(BURSTS - 0.04, 7.0, 270, 2.4, -0.4, 160), quake(BURSTS, 3.6, 2.4), {"at": BURSTS, "kind": "wave", "size": 2.6, "ahead": 1.6, "up": 1.0}],
}
