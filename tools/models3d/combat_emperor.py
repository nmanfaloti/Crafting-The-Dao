"""
The sword of the emperor, the style of the Namgung: nothing is hidden and nothing is in haste. He stands straight, the other hand behind his
back, and each blow is a single line, with all of the body in it; the sword of the sky does the same over him. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/emperor"
BASES = (("sword", STYLE),)

# straight as a pillar, the blade low on the right side, the left hand behind the back
STANCE = dict(turn=-18, lean=-3, side=0, nod=2, move=(0, -0.4, -0.4), hand_r=(8.4, 3.2, -7.0), blade=(0.10, 0.80, -0.59), edge=None,
    hand_l=(-3.4, -5.0, -7.4), both=0.0, seen=0.0, exact=False, foot_r=(3.0, -1.8, 0, -40), foot_l=(-2.2, 2.4, 0, 5))
BACK = dict(hand_l=(-3.4, -4.6, -7.2))

# the secret, in seconds: when he leaves the ground, hangs in the sky and strikes the ground
LEAVES, HANGS, LANDS = 0.42, 0.72, 1.40

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.3, lean=-2, move=(0, -0.3, -0.8), hand_r=(8.4, 3.2, -7.3)), rest(1.3)]),
    # 1 the sword goes up over the head in both hands, and comes down
    STYLE + "/strike_1": (STANCE, False, [
        move(0.15, "smooth", seen=-1, turn=-8, lean=-8, nod=4, move=(0.2, -1.4, -0.6), hand_r=(2.2, 3.4, 11.2), blade=(0.02, -0.52, 0.85), both=1.0, foot_l=(-2.4, 4.0, 1.8, 0), foot_r=(3.0, -3.2, 0, -45)),
        move(0.05, "in", seen=1, turn=0, lean=10, nod=0, move=(0, 2.6, -2.2), hand_r=(2.0, 8.8, 4.4), blade=(0, 0.72, 0.69), edge=(0, 0.69, -0.72), foot_l=(-2.6, 8.4, 0.6, 0)),
        move(0.06, "line", seen=4, turn=6, lean=26, move=(0, 5.0, -5.4), hand_r=(1.6, 9.0, -2.8), blade=(0, 0.98, -0.20), edge=(0, -0.20, -0.98), foot_l=(-2.8, 10.4, 0, 0), foot_r=(3.4, -3.4, 0, -45)),
        move(0.09, "out", seen=5, turn=7, lean=29, move=(0, 5.4, -6.0), hand_r=(1.6, 8.4, -3.8), edge=None),
        move(0.13, "smooth", seen=5, lean=28), rest(0.42)]),
    # 2 the same line, back up: the back leg goes through and all the weight stands up behind the edge
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.13, "smooth", seen=6, turn=-34, lean=30, side=5, move=(0.4, 4.6, -7.4), hand_r=(6.4, 4.6, -6.2), blade=(0.30, -0.62, -0.72), both=1.0, foot_l=(-2.8, 10.4, 0, 10), foot_r=(3.4, 0.0, 0.8, -30)),
        move(0.06, "in", seen=2, turn=-8, lean=12, side=0, move=(0, 6.6, -4.0), hand_r=(3.4, 9.0, -3.4), blade=(0.06, 0.94, -0.33), edge=(0, 0.33, 0.94), foot_r=(3.0, 9.4, 1.4, -5)),
        move(0.06, "line", seen=-3, turn=20, lean=-6, move=(0, 9.2, -0.4), hand_r=(2.4, 7.2, 7.8), blade=(0, 0.44, 0.90), edge=(0, 0.90, -0.44), foot_r=(2.8, 13.0, 0, 0), foot_l=(-3.0, 4.0, 1.0, 30)),
        move(0.09, "out", seen=-4, turn=26, lean=-10, move=(0, 9.6, 0.2), hand_r=(2.4, 5.0, 10.8), blade=(0, -0.10, 0.99), edge=None),
        move(0.12, "smooth", seen=-4, lean=-9), rest(0.44)]),
    # 3 level, from one side to the other, as one clears a table
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.14, "smooth", seen=1, turn=-66, lean=4, side=6, move=(1.0, 6.0, -2.4), hand_r=(8.4, 4.6, 1.6), blade=(0.78, -0.62, 0.06), both=1.0, foot_r=(3.8, 5.0, 0, -45), foot_l=(-3.0, 8.0, 1.2, 0)),
        move(0.05, "in", seen=2, turn=-14, lean=14, side=2, move=(0.2, 8.6, -4.0), hand_r=(5.6, 9.0, -0.6), blade=(0.42, 0.91, 0.0), edge=(-0.91, 0.42, 0), foot_l=(-3.2, 14.0, 0.2, 5)),
        move(0.06, "line", seen=3, turn=44, lean=20, side=-7, move=(-0.8, 9.8, -4.8), hand_r=(0.0, 8.4, -1.6), blade=(-0.86, 0.51, -0.02), edge=(-0.51, -0.86, 0), foot_l=(-3.4, 15.4, 0, 10)),
        move(0.09, "out", seen=4, turn=60, lean=22, side=-10, hand_r=(-1.4, 7.0, -2.4), blade=(-0.99, 0.06, -0.10), edge=None),
        move(0.13, "smooth", seen=4, lean=21), rest(0.44)]),
    # 4 one knee up, the sword held to the sky; the foot falls, and with it the sword that was waiting up there
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.22, "smooth", seen=-3, turn=-10, lean=-13, side=0, nod=8, move=(0.2, 7.6, 1.6), hand_r=(2.4, 3.0, 12.0), blade=(0.02, -0.16, 0.99), both=1.0, foot_l=(-2.4, 13.4, 9.0, 0), foot_r=(2.6, 5.6, 0.6, -25)),
        move(0.08, "smooth", lean=-15, move=(0.2, 7.6, 2.0), foot_l=(-2.4, 13.8, 10.0, 0)),
        move(0.05, "in", seen=1, turn=0, lean=14, nod=0, move=(0, 10.8, -2.6), hand_r=(2.0, 8.8, 4.2), blade=(0, 0.74, 0.67), edge=(0, 0.67, -0.74), foot_l=(-2.8, 17.0, 3.0, 0)),
        move(0.05, "line", seen=6, turn=8, lean=38, move=(0, 12.6, -8.2), hand_r=(1.6, 8.4, -4.2), blade=(0, 0.92, -0.39), edge=(0, -0.39, -0.92), foot_l=(-3.0, 18.4, 0, 0), foot_r=(3.6, 4.0, 0, -45)),
        move(0.10, "out", seen=7, lean=42, move=(0, 12.8, -9.0), edge=None),
        move(0.24, "smooth", seen=7, lean=41), rest(0.52)]),
    # heavy: the other hand leaves his back and joins it, the sword rises by itself as the one of the sky does, and both come down
    STYLE + "/heavy": (STANCE, False, [
        move(0.20, "smooth", seen=0, turn=-14, lean=-4, nod=2, move=(0, -1.0, -1.0), hand_r=(3.4, 7.8, 2.0), blade=(0.02, 0.10, 0.99), both=1.0, foot_l=(-2.4, 3.0, 0, 5), foot_r=(3.0, -2.6, 0, -45)),
        move(0.22, "smooth", seen=-3, turn=-6, lean=-14, nod=10, move=(0, -1.8, -0.4), hand_r=(2.2, 2.6, 12.0), blade=(0.02, -0.46, 0.89), foot_l=(-2.4, 4.0, 2.4, 0)),
        move(0.07, "in", seen=1, turn=0, lean=14, nod=0, move=(0, 4.0, -3.0), hand_r=(2.0, 8.8, 4.4), blade=(0, 0.74, 0.67), edge=(0, 0.67, -0.74), foot_l=(-2.8, 11.0, 0.8, 0)),
        move(0.05, "line", seen=7, turn=8, lean=42, move=(0, 7.6, -8.8), hand_r=(1.6, 8.2, -4.8), blade=(0, 0.90, -0.44), edge=(0, -0.44, -0.90), foot_l=(-3.2, 14.0, 0, 0), foot_r=(3.8, -4.4, 0, -50)),
        move(0.10, "out", seen=8, lean=46, move=(0, 7.8, -9.6), edge=None),
        move(0.26, "smooth", seen=8, lean=45), rest(0.54)]),
    # V: he does not strike. The point is set on the ground, both hands on the pommel, and he looks at them
    STYLE + "/martial": (STANCE, False, [
        move(0.14, "smooth", turn=-6, lean=-6, nod=4, move=(0, -0.6, 0.0), hand_r=(2.0, 7.4, 3.4), blade=(0, 0.04, -1.0), both=1.0, foot_l=(-3.0, 1.6, 0, 15), foot_r=(3.2, -1.0, 0, -30)),
        move(0.07, "in", seen=2, turn=0, lean=5, nod=0, move=(0, 0.4, -1.4), hand_r=(1.4, 7.2, -4.6), blade=(0, 0.02, -1.0), foot_l=(-3.6, 1.6, 0, 20), foot_r=(3.8, -1.0, 0, -35)),
        move(0.10, "out", lean=2, nod=-4), move(0.62, "smooth", lean=-2, nod=-5), rest(0.40)]),
    # V held: he leaves the ground, higher than a house, and stays there for a breath; then one cut, from the sky to the ground
    STYLE + "/secret": (STANCE, False, [
        move(0.22, "smooth", seen=5, turn=-24, lean=26, nod=0, move=(0.4, 0.0, -8.0), hand_r=(8.0, 0.6, -6.4), blade=(0.24, -0.66, -0.71), foot_l=(-2.8, 3.6, 0, 0), foot_r=(3.4, -3.0, 0, -40)),
        move(LEAVES - 0.22, "smooth", lean=28, move=(0.4, 0.0, -8.8)),
        move(HANGS - LEAVES, "out", seen=-3, turn=-6, lean=-12, nod=6, move=(0, 1.0, 66.0), hand_r=(2.2, 3.0, 11.8), blade=(0.02, -0.40, 0.91), both=1.0, foot_l=(-2.2, 3.4, 71.0, 0), foot_r=(2.6, -2.6, 63.0, -20)),
        move(LANDS - HANGS - 0.20, "smooth", lean=-16, move=(0, 1.2, 70.0), foot_l=(-2.2, 3.8, 76.0, 0), foot_r=(2.6, -3.4, 67.0, -20)),
        move(0.10, "in", seen=0, turn=0, lean=12, nod=0, move=(0, 4.0, 40.0), hand_r=(2.0, 8.2, 6.0), blade=(0, 0.60, 0.80), edge=(0, 0.80, -0.60), foot_l=(-2.6, 8.6, 41.0, 0), foot_r=(3.2, -2.0, 38.0, -25)),
        move(0.10, "line", seen=8, turn=8, lean=46, move=(0, 7.4, -9.6), hand_r=(1.6, 8.0, -5.0), blade=(0, 0.90, -0.44), edge=(0, -0.44, -0.90), foot_l=(-3.4, 13.6, 0, 0), foot_r=(4.0, -4.6, 0, -50)),
        move(0.10, "out", seen=9, lean=50, move=(0, 7.6, -10.4), edge=None),
        move(0.44, "smooth", seen=9, lean=49), rest(0.56)]),
}
# the same: only how many swords fall with it is not
ANIMS[STYLE + "/secret_unity"] = ANIMS[STYLE + "/secret"]

SECRETS = (STYLE + "/secret", STYLE + "/secret_unity")
PIERCES = {STYLE + "/martial"}
HOLDS = {STYLE + "/heavy": 2}
GRIPS = {STYLE + "/stance": dict(hand=[0.62, -0.52, -0.80], blade=[-0.16, 0.10, -0.98], edge=[-0.1, -1, -0.1], elbow=[1.0, -0.9, -0.10])}
CUTS = {STYLE + "/martial": (0.16, 0.21), **{name: (LANDS - 0.10, LANDS) for name in SECRETS}}
STOMPS = {STYLE + "/strike_4": [0.40], STYLE + "/heavy": [0.54], STYLE + "/martial": [0.21], **{name: [LANDS] for name in SECRETS}}
# the point of a sword of the sky is on the ground this long after it leaves the sky, in seconds
FALL = 0.20


def sky(at, size, roll, up=1.2, ahead=0.2, wide=170):
    """The sword of the sky goes through the same cut. @param roll as for a crescent @param at when the hand is in the middle of it"""
    return {"at": round(at - 0.13, 2), "kind": "sky_blade", "size": size, "ahead": ahead, "up": up, "roll": roll, "arc": wide}


def planted(at, size, ahead, turn=0):
    """One is on the ground at this very moment. @param turn to the right, in degrees"""
    return {"at": round(at - FALL, 2), "kind": "planted_sword", "size": size, "ahead": ahead, "roll": turn}


def secret(more):
    return [sky(LANDS - 0.02, 11.0, 270, 4.0, -1.0, 150), planted(LANDS, 1.7, 5.0), planted(LANDS + 0.10, 1.9, 10.0), planted(LANDS + 0.20, 2.2, 15.0), *more,
            {"at": LANDS, "kind": "wave", "size": 2.4, "ahead": 2.0, "up": 1.0}]


SHOCKS = {
    STYLE + "/strike_1": [sky(0.22, 4.6, 270, 1.6)],
    STYLE + "/strike_2": [sky(0.21, 4.6, 90, 1.2)],
    STYLE + "/strike_3": [sky(0.21, 4.9, 180, 1.2, 0.0, 200)],
    STYLE + "/strike_4": [sky(0.38, 5.6, 270, 2.2, 0.4), planted(0.40, 1.05, 4.6), {"at": 0.40, "kind": "wave", "size": 1.2, "ahead": 2.0, "up": 0.8}],
    STYLE + "/heavy": [sky(0.52, 7.4, 270, 2.6, 0.2), planted(0.54, 1.1, 4.4), planted(0.62, 1.35, 8.6), {"at": 0.54, "kind": "wave", "size": 1.8, "ahead": 2.0, "up": 0.8}],
    STYLE + "/martial": [{"at": 0.19, "kind": "pressure", "size": 7.0}, *[planted(0.21 + 0.02 * i, 0.72, 5.0, 36 + 72 * i) for i in range(5)]],
    STYLE + "/ender_rise": [sky(0.42, 4.8, 90, 1.4)],
    STYLE + "/ender_repel": [sky(0.42, 4.8, 180, 1.2)],
    STYLE + "/ender_sweep": [sky(0.44, 4.9, 0, 1.0, 0.0, 350)],
    STYLE + "/counter": [sky(0.13, 4.2, 20)],
    STYLE + "/air_1": [sky(0.15, 4.0, 200, 1.2)],
    STYLE + "/air_2": [sky(0.15, 4.0, 20, 1.2)],
    STYLE + "/air_slam": [sky(0.25, 4.8, 270, 1.4), planted(0.30, 0.9, 2.6)],
    SECRETS[0]: secret([]),
    SECRETS[1]: secret([planted(LANDS + 0.06 * i, 1.5, ahead, side * 32) for i, ahead in enumerate((6.0, 11.0), 1) for side in (-1, 1)]),
}
