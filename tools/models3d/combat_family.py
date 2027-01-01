"""
The spear of the family, the style of the Yang: that of a general before his lines. The butt waits by the ear and the point looks down at
the enemy; then all of it leaves at once, on a lunge so long that the hips almost touch the ground. Long pikes, a single sweep to clear the
field, and the back that he turns to be followed. Told as in combat_anims.py. What is not told here comes from the spear: see combat_inherit.py.
"""
from combat_moments import move, rest

STYLE = "spear/family"

# the butt high by the right ear, the shaft sloping down to the enemy over the left palm, wide on the feet
STANCE = dict(turn=-52, lean=7, side=0, nod=0, move=(0.4, -1.2, -3.0), hand_r=(6.2, -1.2, 2.2), blade=(-0.10, 0.97, -0.22), edge=None,
    hand_l=(-5.0, 6.4, -2.4), both=1.0, along=17.0, apart=9.0, seen=0.0, exact=False, foot_r=(4.0, -5.4, 0, -65), foot_l=(-2.6, 5.4, 0, 0))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.1, lean=9, move=(0.4, -1.0, -3.5), blade=(-0.10, 0.97, -0.19)), rest(1.1)]),
    # 1 the lines open: the butt falls to the hip while the weight goes back, then the lunge, both fists behind the point
    STYLE + "/strike_1": (STANCE, False, [
        move(0.15, "smooth", seen=5, turn=-80, lean=4, side=8, move=(1.2, -4.0, -4.4), hand_r=(6.2, 0.6, -5.6), blade=(-0.06, 1.0, 0.03), apart=12.0, foot_l=(-2.6, 3.0, 1.0, 0), foot_r=(4.2, -6.0, 0, -75)),
        move(0.05, "in", seen=4, turn=-34, lean=18, side=0, move=(0, 3.0, -4.6), hand_r=(3.4, 4.0, -4.4), blade=(-0.03, 1.0, 0.03), apart=7.0, foot_l=(-2.8, 10.0, 1.4, 0)),
        move(0.05, "line", seen=3, turn=6, lean=30, move=(0, 7.6, -6.6), hand_r=(1.0, 8.4, -2.0), blade=(0, 1.0, 0.03), apart=4.5, foot_l=(-3.0, 13.6, 0, 0), foot_r=(3.8, -5.4, 0, -45)),
        move(0.09, "out", turn=12, lean=33, move=(0, 8.4, -7.4)),
        move(0.14, "smooth", lean=32), rest(0.36)]),
    # 2 the back leg goes through and becomes the front one, the point climbs from the ground to the throat
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.13, "smooth", seen=5, turn=-30, lean=26, side=-4, move=(-0.4, 2.5, -7.2), hand_r=(4.6, 1.0, -6.4), blade=(-0.02, 0.96, -0.28), apart=11.0, foot_r=(3.4, -2.5, 1.4, -30)),
        move(0.05, "in", seen=2, turn=14, lean=12, side=0, move=(0, 4.5, -4.0), hand_r=(3.6, 5.0, -2.6), blade=(0, 0.98, 0.18), apart=7.0, foot_r=(3.0, 6.5, 2.2, -5)),
        move(0.05, "line", seen=-2, turn=40, lean=4, side=-6, move=(0, 7.9, -2.0), hand_r=(4.6, 8.2, 2.8), blade=(-0.02, 0.90, 0.43), apart=4.5, foot_r=(3.0, 11.9, 0, 0), foot_l=(-3.0, 0.5, 1.2, 30)),
        move(0.09, "out", turn=46, lean=1, move=(0, 8.7, -1.8), foot_l=(-3.0, 1.5, 0.6, 30)),
        move(0.13, "smooth", lean=2), rest(0.38)]),
    # 3 the great wheel: the shaft flies round over the head, both arms up, then he goes down on his heels and the whole body turns with it
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.09, "smooth", seen=-2, turn=16, lean=-6, side=2, move=(0.2, 3.0, 0.6), hand_r=(2.6, 4.0, 10.0), blade=(-0.94, -0.30, 0.12), apart=5.0, along=11.0, foot_r=(3.6, 1.0, 0, -30)),
        move(0.07, "line", seen=-2, turn=-14, lean=-8, move=(0.2, 3.2, 1.6), blade=(0.36, -0.92, 0.12), foot_l=(-3.0, 4.6, 0, 0)),
        move(0.07, "line", seen=-1, turn=-30, side=4, blade=(0.88, 0.46, 0.10)),
        move(0.09, "smooth", seen=5, spin=-60, turn=-40, lean=20, side=0, move=(0.4, 2.6, -5.8), hand_r=(2.4, 3.6, -4.2), blade=(0.40, 0.91, -0.06), apart=4.0, along=17.0, foot_r=(4.0, -3.0, 0, -40), foot_l=(-3.2, 6.6, 0, 0)),
        move(0.08, "in", seen=6, spin=150, turn=-30, lean=22, move=(0, 3.4, -6.4), hand_r=(2.0, 5.6, -4.0), blade=(0.12, 0.99, -0.05), foot_r=(3.2, 2.6, 1.4, -10)),
        move(0.08, "line", seen=6, spin=360, turn=-20, lean=26, move=(0, 4.4, -7.0), blade=(0.30, 0.95, -0.05), foot_r=(4.6, -2.0, 0, -45), foot_l=(-3.8, 8.6, 0, 0)),
        move(0.10, "out", seen=6, turn=30, lean=28, side=-8, hand_r=(1.6, 5.6, -4.4), blade=(-0.86, 0.50, 0.0)),
        move(0.12, "smooth", lean=27), rest(0.42)]),
    # 4 off the ground, the knee before the chest, the butt over the shoulder: the point falls on them from above
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.15, "smooth", seen=-3, turn=-46, lean=-10, side=4, move=(0.4, 0.0, 5.0), hand_r=(6.2, -1.0, 5.6), blade=(-0.04, 0.94, -0.34), apart=11.0, along=17.0, foot_r=(3.4, -7.0, 5.6, -30), foot_l=(-2.4, 4.0, 11.0, 0)),
        move(0.07, "smooth", lean=-13, move=(0.4, 1.0, 6.4), foot_r=(3.2, -8.6, 7.0, -30), foot_l=(-2.4, 5.4, 12.4, 0)),
        move(0.05, "in", seen=1, turn=-10, lean=16, side=0, move=(0, 4.0, 2.4), hand_r=(5.4, 3.0, 4.4), blade=(-0.02, 0.92, -0.40), apart=8.0, foot_l=(-2.8, 11.0, 4.0, 0)),
        move(0.05, "line", seen=3, turn=30, lean=34, move=(0, 7.0, -5.0), hand_r=(3.4, 9.0, -0.6), blade=(0, 0.90, -0.43), apart=4.5, foot_l=(-3.0, 13.0, 0, 0), foot_r=(3.6, -5.0, 1.0, -30)),
        move(0.08, "out", turn=36, lean=38, move=(0, 7.6, -6.4), foot_r=(3.8, -5.0, 0, -35)),
        move(0.14, "smooth", lean=37), rest(0.46)]),
    # 5 the leap of the general: down on both legs, up as high as a house, once over with the spear, and all of him comes down behind the point
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.13, "smooth", seen=5, turn=-30, lean=30, side=4, move=(0.6, 1.0, -8.4), hand_r=(5.6, 1.4, -3.0), blade=(-0.10, 0.96, -0.24), apart=10.0, foot_l=(-3.0, 5.0, 0, 0), foot_r=(3.8, -3.4, 0, -35)),
        move(0.13, "out", seen=-2, flip=40, turn=-10, lean=6, side=0, move=(0, 5.0, 34.0), hand_r=(4.0, 4.0, 7.4), blade=(-0.10, 0.30, 0.94), apart=8.0, foot_l=(-2.6, 7.0, 37.0, 0), foot_r=(2.8, 0.0, 31.0, -30)),
        move(0.13, "line", seen=-3, flip=230, lean=24, move=(0, 9.0, 50.0), hand_r=(3.6, 6.0, 5.6), blade=(-0.06, 0.70, 0.70), foot_l=(-2.6, 11.0, 55.0, 0), foot_r=(2.8, 7.0, 54.0, 0)),
        move(0.09, "smooth", seen=-2, flip=360, lean=-20, nod=8, move=(0, 12.0, 44.0), hand_r=(4.8, 1.4, 9.0), blade=(-0.04, 0.72, -0.69), apart=9.0, foot_l=(-2.8, 15.0, 44.0, 0), foot_r=(3.0, 4.0, 41.0, -20)),
        move(0.06, "in", seen=3, lean=16, nod=0, move=(0, 13.6, 20.0), hand_r=(3.4, 6.0, 4.0), blade=(0, 0.62, -0.78), apart=7.0, foot_l=(-3.0, 18.0, 20.0, 0), foot_r=(3.4, 6.0, 19.0, -25)),
        move(0.05, "line", seen=6, lean=44, move=(0, 14.4, -7.4), hand_r=(2.6, 8.6, -1.6), blade=(0, 0.66, -0.75), apart=5.0, foot_l=(-3.6, 19.6, 0, 0), foot_r=(4.2, 2.4, 0, -45)),
        move(0.08, "out", lean=49, move=(0, 14.6, -8.8)),
        move(0.24, "smooth", lean=48), rest(0.50)]),
    # heavy: the point sinks behind him as if the spear were too heavy, he runs at them, and lets all of it go past his fist
    STYLE + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=6, turn=-96, lean=20, side=10, move=(1.8, -4.6, -6.8), hand_r=(6.0, -0.8, -3.6), blade=(-0.02, 1.0, -0.10), apart=14.0, foot_l=(-2.6, 3.4, 0, 0), foot_r=(4.4, -7.0, 0, -80)),
        move(0.12, "smooth", lean=22, move=(1.9, -5.0, -7.4)),
        move(0.07, "in", seen=5, turn=-30, lean=30, side=0, move=(0, 6.0, -5.0), hand_r=(4.0, 5.0, -3.4), blade=(0, 1.0, 0.0), apart=8.0, foot_r=(3.0, 8.0, 3.0, -30), foot_l=(-2.6, 1.0, 0, 0)),
        move(0.06, "line", seen=5, turn=40, lean=40, side=-4, move=(0, 11.4, -7.6), hand_r=(5.0, 9.4, 1.4), blade=(0, 1.0, 0.03), apart=4.0, foot_r=(3.6, -2.0, 0, -55), foot_l=(-3.2, 18.4, 0, 0)),
        move(0.10, "out", turn=48, lean=43, move=(0, 12.2, -8.4)),
        move(0.22, "smooth", lean=42), rest(0.50)]),
    # V, the false retreat: a guard that gives way, the back turned and two strides away, the spear dragging its point behind; then the
    # front foot stops dead, the hips come round under it, and the point is already there
    STYLE + "/martial": (STANCE, False, [
        move(0.10, "out", seen=2, turn=-40, lean=-8, side=0, move=(0.4, -3.0, -2.6), hand_r=(5.4, 3.0, -2.0), blade=(-0.20, 0.78, 0.58), apart=9.0, foot_l=(-2.6, 2.0, 1.4, 0)),
        move(0.12, "smooth", seen=3, spin=-110, turn=-20, lean=18, move=(0, -1.0, -3.0), hand_r=(6.6, 2.4, -6.0), blade=(0.12, -0.92, -0.36), both=0.0, hand_l=(-6.0, 5.0, -4.0), foot_r=(3.0, 4.6, 2.6, -10), foot_l=(-2.4, -4.6, 0, 0)),
        move(0.14, "smooth", seen=3, spin=-180, turn=14, lean=26, move=(0, 1.0, -2.4), hand_r=(7.4, 1.0, -7.0), blade=(0.06, -0.94, -0.34), hand_l=(-6.4, -1.0, -5.0), foot_r=(2.8, -6.4, 3.4, 0), foot_l=(-2.4, 6.6, 1.0, 0)),
        move(0.14, "smooth", turn=-14, lean=27, move=(0, 1.0, -2.0), hand_l=(-4.6, 6.6, -3.4), foot_r=(2.8, 6.6, 1.0, 0), foot_l=(-2.4, -6.4, 3.4, 0)),
        move(0.13, "out", seen=5, spin=-200, turn=20, lean=14, side=-6, move=(-0.6, 2.4, -7.0), hand_r=(6.0, -1.0, -5.0), blade=(0.10, -0.99, 0.0), foot_r=(4.0, 6.6, 0, -30), foot_l=(-3.4, -5.0, 0, 30)),
        move(0.07, "in", seen=5, spin=-320, turn=-30, lean=22, side=0, move=(0, 4.0, -6.8), hand_r=(4.0, 4.6, -3.6), blade=(0, 1.0, 0.0), both=1.0, apart=9.0, foot_l=(-3.0, 9.0, 1.0, 0), foot_r=(4.0, -5.0, 0, -50)),
        move(0.05, "line", seen=6, spin=-360, turn=44, lean=42, side=-4, move=(0, 11.0, -8.4), hand_r=(5.4, 9.2, 1.4), blade=(0, 1.0, 0.03), apart=4.0, foot_l=(-3.2, 18.4, 0, 0), foot_r=(4.0, -4.4, 0, -55)),
        move(0.11, "out", turn=52, lean=45, move=(0, 12.0, -9.2)),
        move(0.34, "smooth", lean=44), rest(0.50)]),
}


def jab(seconds, turn, high, slope, aside=0.0, pulled=True):
    """One of the seven: the fist comes back to the hip, and leaves again; each goes a little further ahead than the one before."""
    ahead = 1.0 + 0.9 * turn
    back = move(0.07, "smooth", seen=3, turn=-46, lean=12, side=4, move=(0.6, ahead - 1.6, -4.6), hand_r=(5.6, 1.4, -4.0 + 0.4 * high), blade=(aside * 0.6, 1.0, slope * 0.5), apart=11.0)
    gone = move(seconds, "line", seen=3, turn=6, lean=20, side=-2, move=(0, ahead + 2.4, -5.0), hand_r=(2.6, 8.0, -1.0 + high), blade=(aside, 1.0, slope), apart=5.0)
    return [back, gone] if pulled else [gone]


JABS = [(-0.16, 0.02, 0.0), (0.18, 3.0, 0.16), (-0.02, -2.6, -0.24), (-0.22, 2.0, 0.12), (0.22, -1.6, -0.12), (0.0, 3.6, 0.28)]
ANIMS[STYLE + "/secret"] = (STANCE, False, [
    # the breath: the spear upright before him, everything still
    move(0.22, "smooth", seen=1, turn=-10, lean=-4, nod=4, move=(0, -1.0, -1.4), hand_r=(3.4, 5.6, -3.4), blade=(0.0, 0.10, 0.99), along=12.0, apart=9.0, foot_r=(3.6, -3.4, 0, -40), foot_l=(-2.6, 2.4, 0, 10)),
    move(0.14, "smooth", lean=-6),
    move(0.12, "smooth", seen=4, turn=-60, lean=12, side=4, nod=0, move=(0.8, -2.4, -4.4), hand_r=(5.8, 1.0, -4.6), blade=(-0.04, 1.0, 0.0), along=17.0, apart=12.0, foot_l=(-2.8, 8.4, 0, 0), foot_r=(4.2, -6.4, 0, -60)),
    *[step for i, (aside, high, slope) in enumerate(JABS) for step in jab(0.05, i, high, slope, aside, i > 0)],
    # the seventh, with all that is left of it
    move(0.18, "smooth", seen=6, turn=-90, lean=14, side=12, move=(1.8, 0.6, -7.2), hand_r=(6.4, -0.4, -4.4), blade=(-0.04, 1.0, 0.02), apart=13.0),
    move(0.05, "in", seen=6, turn=-24, lean=26, side=0, move=(0, 8.0, -7.0), hand_r=(4.0, 6.0, -3.0), blade=(0, 1.0, 0.02), apart=7.0, foot_l=(-3.0, 15.0, 1.4, 0)),
    move(0.05, "line", seen=6, turn=46, lean=43, side=-4, move=(0, 13.4, -8.6), hand_r=(5.4, 9.2, 1.6), blade=(0, 1.0, 0.04), apart=4.0, foot_l=(-3.2, 20.6, 0, 0), foot_r=(4.0, -2.0, 0, -55)),
    move(0.12, "out", turn=52, lean=46, move=(0, 14.2, -9.2)),
    move(0.42, "smooth", lean=45), rest(0.54)])
# the same: only how far the seven go is not
ANIMS[STYLE + "/secret_unity"] = ANIMS[STYLE + "/secret"]

# only the general: the shaft flies round over his head, then his whole body goes round with it, turn after turn, until he has no breath left
TURNS, TURN = 10, 0.42
ANIMS[STYLE + "/whirl"] = (STANCE, False, [
    move(0.18, "smooth", seen=-2, turn=16, lean=-6, side=2, move=(0.2, 1.0, 0.6), hand_r=(2.6, 4.0, 10.0), blade=(-0.94, -0.30, 0.12), apart=5.0, along=11.0),
    *[step for _ in range(3) for step in (
        move(0.08, "line", turn=-14, lean=-8, blade=(0.36, -0.92, 0.12)),
        move(0.08, "line", turn=-20, blade=(0.88, 0.46, 0.10)),
        move(0.08, "line", turn=12, blade=(-0.94, -0.30, 0.12)))],
    move(0.16, "smooth", seen=5, turn=-30, lean=20, side=0, move=(0.2, 0.6, -5.4), hand_r=(2.2, 5.4, -3.6), blade=(0.12, 0.99, -0.03), along=17.0, foot_r=(4.0, -3.0, 0, -40), foot_l=(-3.6, 4.6, 0, 10)),
    *[step for i in range(TURNS) for step in (
        move(TURN / 2, "line", spin=360 * i + 180, lean=24, foot_r=(3.6, -1.6, 1.4, -20), foot_l=(-3.6, 4.6, 0, 10)),
        move(TURN / 2, "line", spin=360 * i + 360, lean=20, foot_r=(4.0, -3.0, 0, -40), foot_l=(-3.4, 3.4, 1.2, 0)))],
    move(0.14, "out", turn=20, lean=34, blade=(-0.70, 0.70, -0.10), foot_l=(-3.6, 6.4, 0, 10)),
    move(0.50, "smooth", lean=30), rest(0.50)])
# only the general: a leap, the spear held high while he is in the sky, and the plunge behind its point
ANIMS[STYLE + "/plunge"] = (STANCE, False, [
    move(0.36, "smooth", seen=5, turn=-20, lean=34, move=(0.4, 0.6, -8.6), hand_r=(5.0, 2.0, -2.0), blade=(-0.10, 0.90, 0.10), apart=9.0, foot_l=(-3.0, 4.0, 0, 0), foot_r=(3.8, -3.0, 0, -35)),
    move(0.12, "out", seen=-2, turn=0, lean=-8, move=(0, 0.0, 2.0), hand_r=(3.4, 2.6, 9.4), blade=(0, 0.10, 0.99), foot_l=(-2.0, 1.0, 1.0, 0), foot_r=(2.2, -2.0, 0.0, -10)),
    move(2.00, "smooth", lean=-10),
    move(0.18, "in", seen=2, lean=26, hand_r=(3.0, 6.6, 3.0), blade=(0, 0.20, -0.98), apart=8.0, foot_l=(-2.6, 1.0, 5.0, 0), foot_r=(2.8, -5.0, 6.0, 0)),
    move(0.17, "line", seen=2, lean=30),
    move(0.10, "out", seen=6, lean=46, move=(0, 2.0, -8.0), hand_r=(2.6, 7.6, -1.0), blade=(0, 0.40, -0.91), foot_l=(-3.6, 5.6, 0, 0), foot_r=(4.2, -5.0, 0, -45)),
    move(0.70, "smooth", lean=44), rest(0.50)])

BASES = [("spear", STYLE)]
SECRETS = (STYLE + "/secret", STYLE + "/secret_unity")
PIERCES = {STYLE + "/" + name for name in ("strike_1", "strike_2", "strike_4", "strike_5", "heavy", "martial", "secret", "secret_unity")}
HOLDS = {STYLE + "/heavy": 2, **{name: 2 for name in SECRETS}}
CUTS = {STYLE + "/martial": (0.63, 0.75), **{name: (0.48, 0.53) for name in SECRETS}}
# when each of the seven leaves, in seconds
SEVEN = [round(0.48 + 0.12 * i, 2) for i in range(6)] + [1.36]
SWINGS = {name: [{"from": at, "to": round(at + 0.05, 2)} for at in SEVEN[1:6]] + [{"from": 1.31, "to": 1.41}] for name in SECRETS}
STOMPS = {STYLE + "/strike_5": [0.59], STYLE + "/martial": [0.75], **{name: [1.41] for name in SECRETS}}
# before one's own eyes, the butt goes on well behind the fist: held by its very end, it would not seem to be held
GRIPS = {STYLE + "/stance": dict(hand=[0.48, -0.42, -0.80], blade=[-0.62, 0.10, -0.78], edge=[1, 0, 0], elbow=[0.72, -1.20, -0.45], along=0.60, apart=0.48)}


def pike(at, far, size=1.0, ahead=1.6, up=1.25, **more):
    """A spear of light goes on where the one of steel stops. `delay`: it waits in the air first; `roll`: how far aside of the body, in blocks."""
    return {"at": at, "kind": "pike", "size": size, "ahead": ahead, "up": up, "far": far, **more}


# where the six wait around him, aside and up, before the seventh takes them along
WAITING = [(-0.9, 1.0), (1.0, 1.9), (-0.5, 0.5), (-1.3, 2.0), (1.4, 1.0), (0.0, 2.6)]


def seven(far):
    return [pike(SEVEN[i], far, 0.8, 1.2, up, roll=aside, delay=round(1.41 - SEVEN[i], 2)) for i, (aside, up) in enumerate(WAITING)] + [
        pike(1.41, far, 1.8, 1.6, 1.2)]


def lash(at, size, up, arc):
    return {"at": at, "kind": "lash", "size": size, "up": up, "ahead": 0.3, "roll": 180, "arc": arc}


def quake(at, size, ahead):
    """The ground breaks under the point."""
    return {"at": at, "kind": "quake", "size": size, "ahead": ahead}


def one(kind, at, size, **more):
    return {"at": at, "kind": kind, "size": size, **more}


SHOCKS = {
    STYLE + "/strike_1": [pike(0.16, 1.6, 0.8)],
    STYLE + "/strike_2": [pike(0.16, 1.6, 0.8, up=1.6)],
    STYLE + "/strike_3": [one("lash", 0.09, 2.6, up=2.5, roll=180, arc=350), one("lash", 0.20, 3.0, up=2.6, roll=180, arc=350), one("lash", 0.40, 5.0, up=0.8, roll=180, arc=350), one("flame_wheel", 0.42, 6.0)],
    STYLE + "/strike_4": [pike(0.21, 1.8, 0.75, up=1.2, roll=-0.45), pike(0.24, 1.8, 0.75, up=1.2, roll=0.45)],
    STYLE + "/strike_5": [quake(0.13, 1.6, 0.0), one("lash", 0.24, 2.8, up=3.6, roll=90, arc=350), pike(0.57, 1.0, 1.7, 1.8, 1.0), one("spear_crown", 0.59, 4.4, ahead=2.0), quake(0.59, 2.4, 2.0)],
    STYLE + "/heavy": [one("dragon_thrust", 0.54, 0.72, ahead=1.4, up=1.3, far=9.0), pike(0.54, 6.0, 1.9), quake(0.56, 2.2, 2.6)],
    STYLE + "/martial": [pike(0.73, 8.0, 2.1), quake(0.74, 1.8, 1.2)],
    STYLE + "/secret": seven(9.0),
    STYLE + "/secret_unity": seven(16.0),
}
