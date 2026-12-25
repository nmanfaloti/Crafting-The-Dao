"""
The gauntlets, and the eight extremes, a style of them. The strength comes from the ground: the foot lands, then the hips turn, then the fist
goes. The other hand always works: it guards the chin, or goes back to the hip. Told as in combat_anims.py, without any blade.
"""
from combat_moments import borrow, move, rest

PLAIN = "gauntlets"
EXTREMES = "gauntlets/extremes"

STANCE = dict(turn=-22, lean=8, side=0, nod=0, move=(0, 0, -2.0), hand_r=(0.7, 5.2, -2.2), hand_l=(-5.2, 6.1, 1.0), blade=None, edge=None,
    both=0.0, seen=0.0, exact=False, foot_r=(3.6, -3.8, 0, -45), foot_l=(-2.4, 3.6, 0, 0))
# aside and very low, the left hand far ahead, the right fist at the hip
LOW = dict(STANCE, turn=-40, lean=12, move=(0, 0, -4.4), hand_r=(1.1, 3.8, -4.7), hand_l=(-7.8, 5.7, 0.8), foot_r=(3.6, -4.4, 0, -55), foot_l=(-2.6, 5.0, 0, 0))

SHIELD = dict(turn=-12, lean=8, move=(0, -0.6, -2.6), hand_r=(0.8, 6.6, 3.7), hand_l=(-4.3, 6.5, 3.6))

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(0.5, lean=9, move=(0, 0, -2.4)), rest(0.5)]),
    # 1 straight left, at the face
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.08, "smooth", turn=-30, lean=6, move=(0, -0.6, -2.4), hand_r=(-0.5, 6.0, -1.9), hand_l=(-5.9, 3.3, -1.2), foot_l=(-2.4, 3.8, 0.8, 0)),
        move(0.05, "in", turn=-48, lean=16, move=(0, 2.4, -2.8), hand_r=(-1.4, 2.4, 0.9), hand_l=(-10.8, 4.8, 3.6), foot_l=(-2.4, 6.6, 0, 0)),
        move(0.05, "out", turn=-50, lean=17, move=(0, 2.6, -2.9)),
        move(0.12, "smooth", lean=17), rest(0.35)]),
    # 2 right, at the belly: the hips go through
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.09, "smooth", turn=-50, lean=14, side=4, move=(0.8, 0.8, -3.4), hand_r=(4.4, 1.6, -4.7), hand_l=(-9.7, 2.4, 1.7), foot_l=(-2.4, 6.2, 0, 0)),
        move(0.06, "in", turn=38, lean=22, side=-4, move=(-0.4, 3.2, -4.0), hand_r=(9.5, 6.3, 2.7), hand_l=(-6.7, -1.0, -3.4), foot_r=(3.6, -4.4, 0, -25), foot_l=(-2.4, 6.8, 0, 0)),
        move(0.06, "out", turn=41, lean=23, move=(-0.4, 3.4, -4.2)),
        move(0.15, "smooth", lean=23), rest(0.39)]),
    # 3 left again, from below to under the chin: the legs unbend
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.10, "smooth", turn=46, lean=24, side=-8, move=(-0.8, 2.4, -5.0), hand_r=(9.2, -0.5, 2.7), hand_l=(-3.3, 1.3, -4.5), foot_r=(3.6, -3.2, 0, -25)),
        move(0.06, "in", turn=-26, lean=4, side=4, move=(0.4, 3.2, -1.6), hand_r=(2.9, 0.9, -3.1), hand_l=(-6.1, 6.3, 4.7), foot_r=(3.6, -2.6, 0, -45)),
        move(0.06, "out", turn=-30, lean=1, side=5, move=(0.4, 3.2, -1.3)),
        move(0.14, "smooth", lean=1), rest(0.44)]),
    # 4 a leap, and the right fist falls on them with the whole body behind the arm
    PLAIN + "/strike_4": (PLAIN + "/strike_3", False, [
        move(0.14, "smooth", seen=2, turn=-50, lean=2, side=4, move=(0.4, 3.0, 2.0), hand_r=(6.6, -0.4, 2.0), hand_l=(-9.4, 5.0, 2.0), foot_r=(3.2, 1.0, 5.6, -30), foot_l=(-2.6, 5.0, 3.4, 0)),
        move(0.06, "in", seen=4, turn=0, lean=18, side=0, move=(0.2, 6.0, 0.6), hand_r=(8.0, 5.0, 3.6), hand_l=(-8.0, 3.0, -1.0), foot_r=(3.2, 0.0, 4.6, -30), foot_l=(-2.6, 10.0, 2.0, 0)),
        move(0.05, "line", seen=5, turn=56, lean=30, side=-4, move=(0, 8.4, -4.6), hand_r=(10.6, 5.4, 2.6), hand_l=(-7.4, -1.0, -3.4), foot_r=(3.4, 0.0, 1.0, -40), foot_l=(-2.6, 12.4, 0, 10)),
        move(0.06, "out", turn=60, lean=32, move=(0, 8.6, -5.4), foot_r=(3.4, 0.0, 0, -40)),
        move(0.27, "smooth", lean=31), rest(0.52)]),
    # both fists from the right hip, side by side
    PLAIN + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=4, turn=-40, lean=10, side=4, move=(0.6, -2.2, -4.0), hand_r=(1.8, 5.1, -4.9), hand_l=(-3.3, 3.5, -5.5), foot_r=(3.8, -5.0, 0, -55), foot_l=(-2.6, 3.6, 0, 0)),
        move(0.10, "smooth", turn=-44, lean=12, move=(0.6, -2.6, -4.6), foot_l=(-2.6, 4.0, 2.5, 0)),
        move(0.06, "in", seen=6, turn=-16, lean=20, side=0, move=(0.2, 2.4, -4.8), hand_r=(2.4, 4.8, -1.4), hand_l=(-3.2, 4.0, -1.6), foot_l=(-2.6, 10.4, 0, 0)),
        move(0.04, "line", seen=7, turn=0, lean=26, move=(0, 5.0, -5.0), hand_r=(3.0, 5.6, 2.4), hand_l=(-3.0, 5.6, 2.4), foot_r=(3.6, -3.6, 0, -35)),
        move(0.07, "out", lean=28, move=(0, 5.4, -5.4)),
        move(0.28, "smooth", lean=28), rest(0.50)]),
    # both forearms upright before the face
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **SHIELD), move(0.40, "smooth", move=(0, -0.7, -2.8))]),
    # the whole arm chases the blow with the chest; the other fist is ready at the hip
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=2, lean=9, hand_r=(0.8, 6.8, 3.7), hand_l=(-3.6, 4.8, 0.6)),
        move(0.05, "line", turn=16, lean=10, hand_r=(0.9, 7.0, 3.6), hand_l=(-2.7, 2.9, -2.8)),
        move(0.14, "out", turn=20), rest(0.26)]),
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-26, lean=8, hand_l=(-4.0, 7.2, 3.7), hand_r=(1.6, 5.2, 0.4)),
        move(0.05, "line", turn=-38, lean=8, hand_l=(-3.5, 8.0, 3.7), hand_r=(2.3, 3.7, -2.8)),
        move(0.14, "out", turn=-42), rest(0.26)]),
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", lean=-3, move=(0, -2.6, -3.0), hand_r=(1.2, 5.0, 3.6), hand_l=(-4.7, 4.9, 3.5), foot_r=(3.6, -5.2, 0, -45)),
        move(0.09, "out", lean=-4, move=(0, -2.8, -3.2)),
        move(0.18, "smooth", **SHIELD, foot_r=(3.6, -3.8, 0, -45)), move(0.10, "smooth", move=(0, -0.7, -2.8))]),
    # the left hand takes the shoulder, the fist goes in, a long silence, and the other palm sends them away
    PLAIN + "/execution": (STANCE, False, [
        move(0.16, "smooth", turn=-40, lean=10, move=(0, -0.6, -3.0), hand_l=(-6.4, 6.8, 3.4), hand_r=(4.8, 0.9, -5.8), foot_r=(3.4, -1.0, 2.5, -30)),
        move(0.08, "in", turn=0, lean=18, move=(0, 3.0, -4.6), hand_r=(6.0, 5.0, -3.0), foot_r=(2.4, 6.0, 0, 0)),
        move(0.06, "line", turn=40, lean=22, side=-4, move=(0, 4.6, -5.0), hand_r=(9.4, 6.2, 1.4), hand_l=(-6.8, 4.0, 1.4), foot_r=(2.0, 8.0, 0, 10), foot_l=(-3.2, 1.4, 0, 45)),
        move(0.42, "smooth", lean=24, move=(0, 5.2, -5.4)),
        move(0.14, "in", turn=-44, lean=22, side=0, move=(0, 7.0, -4.4), hand_r=(4.4, 1.6, -4.7), hand_l=(-10.6, 5.0, 3.4)),
        move(0.34, "out", lean=24), rest(0.50)]),
}
ANIMS |= {
    EXTREMES + "/stance": (LOW, True, [move(0.7, lean=13, move=(0, 0.3, -4.8)), rest(0.7)]),
    # 1 the arm goes up to the sky and falls, the right foot with it
    EXTREMES + "/strike_1": (LOW, False, [
        move(0.16, "smooth", seen=0, turn=-34, lean=-4, move=(0, 0, -2.4), hand_r=(4.6, 3.0, 7.6), hand_l=(-7.0, 5.0, 0.4), foot_r=(3.2, 1.0, 3.0, -20)),
        move(0.05, "in", seen=4, turn=-8, lean=16, move=(0, 2.8, -4.4), hand_r=(4.0, 7.4, 4.6), hand_l=(-6.6, 2.0, -2.0), foot_r=(2.8, 7.4, 0.8, 0), foot_l=(-3.2, 0.6, 0, 20)),
        move(0.04, "line", seen=7, turn=10, lean=30, move=(0, 4.6, -5.6), hand_r=(2.4, 5.8, -0.2), hand_l=(-6.2, -0.6, -4.0), foot_r=(2.8, 9.0, 0, 0), foot_l=(-3.4, -1.6, 0, 35)),
        move(0.07, "out", lean=32, move=(0, 4.9, -6.2)),
        move(0.20, "smooth", lean=31), rest(0.45)]),
    # 2 a leap along the ground, and the left palm goes up under the chin, the arm straight
    EXTREMES + "/strike_2": (EXTREMES + "/strike_1", False, [
        move(0.14, "smooth", seen=6, turn=18, lean=26, move=(0, 3.4, -6.4), hand_r=(2.0, 5.4, -2.0), hand_l=(-4.6, 2.6, -5.6), foot_l=(-2.6, 3.4, 2.6, 10), foot_r=(3.0, 4.6, 0, -10)),
        move(0.04, "in", seen=4, turn=-14, lean=12, move=(0, 5.6, -4.0), hand_r=(6.4, 3.4, -2.0), hand_l=(-6.6, 6.4, -0.6), foot_l=(-2.4, 9.6, 1.0, 0), foot_r=(3.4, 1.6, 0, -40)),
        move(0.04, "line", seen=0, turn=-44, lean=-6, move=(0, 7.4, -1.6), hand_l=(-8.6, 5.6, 6.2), hand_r=(9.6, 1.0, -3.0), foot_r=(3.4, 2.0, 0, -65), foot_l=(-2.4, 11.6, 0, -10)),
        move(0.06, "out", turn=-48, lean=-9),
        move(0.10, "smooth", lean=-8), rest(0.42)]),
    # 3 against them already: the shoulder, without any run-up
    EXTREMES + "/strike_3": (EXTREMES + "/strike_2", False, [
        move(0.05, "smooth", seen=6, turn=-58, lean=12, move=(0, 6.0, -5.6), hand_r=(8.4, 2.0, -4.6), hand_l=(-2.6, -2.8, -2.4)),
        move(0.03, "in", turn=-68, lean=17, side=-4, move=(0, 7.6, -5.8), hand_r=(6.4, 2.4, -6.6), hand_l=(-1.6, -3.0, -5.6), foot_l=(-2.4, 13.0, 0.4, -10), foot_r=(3.4, 0.6, 0.4, -70)),
        move(0.03, "line", turn=-78, lean=22, side=-8, move=(0, 9.0, -6.0), hand_r=(5.0, 2.4, -7.6), hand_l=(-1.0, -3.4, -7.2), foot_l=(-2.4, 14.5, 0, -10), foot_r=(3.4, 2.0, 0, -75)),
        move(0.06, "out", lean=23, move=(0, 9.3, -6.2)),
        move(0.12, "smooth", lean=22), rest(0.45)]),
    # 4 both arms open at once: a line from a fist to the other, the back straight, sitting very low
    EXTREMES + "/strike_4": (EXTREMES + "/strike_3", False, [
        move(0.20, "smooth", seen=5, turn=-24, lean=28, side=-6, move=(0, 4.0, -6.4), hand_r=(-2.9, -0.2, -3.6), hand_l=(0.5, 1.8, -1.8), foot_l=(-2.2, 8.0, 2.0, 0), foot_r=(3.6, -1.0, 0, -50)),
        move(0.04, "in", turn=-46, lean=16, side=-2, move=(0, 4.0, -6.2), hand_r=(4.4, 4.4, -0.4), hand_l=(-4.6, 2.4, 0.6), foot_l=(-2.0, 10.0, 0.6, 0), foot_r=(3.8, -2.2, 0, -60)),
        move(0.04, "line", turn=-70, lean=6, side=0, hand_l=(-9.1, -0.1, 2.1), hand_r=(11.9, 5.0, 2.6), move=(0, 4.0, -6.0), foot_l=(-2.0, 10.5, 0, 0), foot_r=(4.0, -3.0, 0, -75)),
        move(0.07, "out", turn=-73, lean=5, move=(0, 4.1, -6.5)),
        move(0.32, "smooth", lean=5), rest(0.50)]),
    # one leg up, the fist above the head; the foot splits the earth and the fist follows
    EXTREMES + "/heavy": (LOW, False, [
        move(0.28, "smooth", seen=-2, turn=-30, lean=-4, move=(0, 1.0, -1.0), hand_r=(2.5, 4.8, 5.7), hand_l=(-6.1, 4.9, -5.3), foot_r=(3.0, 3.5, 5.0, -10), foot_l=(-1.6, 1.0, 0, 10)),
        move(0.10, "smooth", lean=-6, move=(0, 0.9, -0.7)),
        move(0.08, "in", seen=4, turn=8, lean=18, move=(0, 3.8, -4.4), hand_r=(4.6, 7.0, 2.2), hand_l=(-6.6, 2.0, -5.0), foot_r=(2.6, 11.0, 0.4, 0), foot_l=(-3.0, -0.8, 0, 30)),
        move(0.04, "line", seen=8, turn=40, lean=34, move=(0, 5.6, -6.2), hand_r=(6.7, 4.6, -1.8), hand_l=(-7.0, -0.4, -4.4), foot_r=(2.6, 11.5, 0, 0), foot_l=(-3.4, -1.8, 0, 45)),
        move(0.08, "out", lean=36, move=(0, 5.9, -6.7)),
        move(0.24, "smooth", lean=35), rest(0.50)]),
    # V, the quake: a great leap and the whole body falls on the ground, fist and foot; the palm goes from the ground to the sky, the
    # shoulder rams, then a whole turn off the ground and the two arms burst open. Each blow holds its end for an instant
    EXTREMES + "/martial": (LOW, False, [
        move(0.12, "smooth", seen=2, turn=-34, lean=30, move=(0, 0, -6.6), hand_r=(4.6, -0.6, -5.4), hand_l=(-5.6, 4.6, -4.0)),
        move(0.18, "out", seen=-3, turn=-34, lean=-12, move=(0, 2.0, 11.0), hand_r=(3.6, 1.0, 8.8), hand_l=(-6.0, 7.6, 1.4), foot_r=(3.0, 6.0, 16.0, -10), foot_l=(-2.0, -3.0, 11.0, 30)),
        move(0.12, "in", seen=2, turn=-10, lean=14, move=(0, 4.4, 5.6), hand_r=(4.0, 5.2, 7.4), hand_l=(-7.0, 3.0, -1.0), foot_r=(2.8, 10.0, 9.0, 0), foot_l=(-2.8, -3.0, 6.0, 35)),
        move(0.06, "line", seen=9, turn=22, lean=46, move=(0, 5.6, -7.6), hand_r=(2.6, 6.2, -5.6), hand_l=(-8.0, -2.6, -3.4), foot_r=(2.8, 10.6, 0, 0), foot_l=(-3.8, -4.6, 0, 40)),
        move(0.12, "out", lean=49, move=(0, 5.8, -8.2)),
        move(0.08, "smooth", seen=7, turn=34, lean=36, move=(0, 5.4, -7.6), hand_r=(5.4, 3.0, -4.6), hand_l=(-3.6, 1.6, -6.4), foot_l=(-2.8, 3.0, 2.0, 15)),
        move(0.05, "in", seen=3, turn=-10, lean=12, move=(0, 7.0, -3.0), hand_r=(8.0, 1.6, -2.6), hand_l=(-6.0, 6.8, 0.4), foot_l=(-2.4, 11.0, 1.0, 0), foot_r=(3.4, 4.0, 0, -30)),
        move(0.05, "line", seen=-2, turn=-50, lean=-14, move=(0, 8.6, 0.6), hand_l=(-6.4, 4.8, 8.4), hand_r=(9.8, -0.6, -3.6), foot_l=(-2.4, 12.6, 0, -10), foot_r=(3.4, 3.0, 0, -65)),
        move(0.12, "out", lean=-17, move=(0, 8.8, 1.0)),
        move(0.09, "smooth", seen=6, turn=-40, lean=20, side=2, move=(0, 5.0, -6.6), hand_r=(6.8, 2.4, -5.4), hand_l=(-2.0, -1.0, -4.0), foot_l=(-2.4, 11.0, 3.0, 0), foot_r=(3.4, 1.0, 0, -60)),
        move(0.05, "line", turn=-84, lean=30, side=-10, move=(0, 12.0, -6.0), hand_r=(5.0, 2.0, -7.8), hand_l=(-1.0, -3.4, -7.4), foot_l=(-2.4, 17.5, 0, -10), foot_r=(3.4, 1.0, 0, -80)),
        move(0.12, "out", lean=32, move=(0, 12.6, -6.2)),
        move(0.12, "smooth", seen=-4, spin=150, turn=-30, lean=20, side=0, move=(0, 5.0, 4.0), hand_r=(-2.9, 0.6, -2.0), hand_l=(0.5, 2.6, -0.4), foot_l=(-2.0, 6.0, 9.0, 0), foot_r=(2.6, 3.0, 7.0, -20)),
        move(0.09, "in", seen=-3, spin=310, turn=-36, lean=20, move=(0, 5.0, 1.0), foot_l=(-2.2, 8.0, 5.0, 0), foot_r=(3.2, 0.0, 4.0, -40)),
        move(0.05, "line", seen=5, spin=360, turn=-66, lean=8, move=(0, 4.0, -7.4), hand_l=(-9.6, 1.0, 2.6), hand_r=(12.2, 5.0, 2.6), foot_l=(-2.4, 11.6, 0, 0), foot_r=(4.4, -4.0, 0, -75)),
        move(0.10, "out", turn=-70, lean=6, move=(0, 4.1, -7.8)),
        move(0.32, "smooth", lean=6), rest(0.50)]),
}

# which hand strikes. A shoulder leaves no trail: only the marks tell them
FISTS = {PLAIN + "/strike_1": "l", PLAIN + "/strike_2": "r", PLAIN + "/strike_3": "l", PLAIN + "/strike_4": "r", PLAIN + "/heavy": "rl", PLAIN + "/execution": "r",
         EXTREMES + "/strike_1": "r", EXTREMES + "/strike_2": "l", EXTREMES + "/strike_3": "l", EXTREMES + "/strike_4": "rl", EXTREMES + "/heavy": "r", EXTREMES + "/martial": "r"}
PIERCES = set(FISTS)
HOLDS = {PLAIN + "/heavy": 1, EXTREMES + "/heavy": 1}
STOMPS = {PLAIN + "/strike_4": [0.20], PLAIN + "/heavy": [0.46], EXTREMES + "/strike_1": [0.25], EXTREMES + "/strike_2": [0.22], EXTREMES + "/strike_4": [0.28],
          EXTREMES + "/heavy": [0.46], EXTREMES + "/martial": [0.78, 1.04]}
# what a movement does to the ground and to the air around: see Shock.java
SHOCKS = {EXTREMES + "/martial": [
    {"at": 0.47, "kind": "quake", "size": 3.0, "ahead": 1.2},
    {"at": 0.77, "kind": "wave", "size": 1.3, "ahead": 0.9, "up": 1.5, "climb": 50},
    {"at": 1.03, "kind": "wave", "size": 1.7, "ahead": 0.8, "up": 1.1},
    {"at": 1.41, "kind": "quake", "size": 4.0, "ahead": 0.6},
    {"at": 1.41, "kind": "wave", "size": 2.4, "ahead": 0.8, "up": 1.2}]}
# the blows of the fists after the first one of a movement
SWINGS = {EXTREMES + "/martial": [{"from": 0.68, "to": 0.78, "fists": "l"}, {"from": 1.36, "to": 1.41, "fists": "rl"}]}

NO_BLADE = ("blade", "edge", "exact", "both")
BORROWED = ("guard", "deflect_1", "deflect_2", "guard_hit", "execution", "dodge_front", "dodge_back", "dodge_right", "dodge_left")


def lent(anims):
    """What the fists take from the sword, without its blade, and the eight extremes from the plain fight."""
    out = borrow(anims, "sword", PLAIN, STANCE, ("dodge_front", "dodge_back", "dodge_right", "dodge_left"))
    for name in ("broken", "executed"):
        first, loops, steps = anims["sword/" + name]
        out[f"{PLAIN}/{name}"] = (first.replace("sword/", PLAIN + "/") if isinstance(first, str) else STANCE, loops,
                                  [(t, ease, changes and {k: v for k, v in changes.items() if k not in NO_BLADE}) for t, ease, changes in steps])
    return out | borrow({**ANIMS, **out}, PLAIN, EXTREMES, LOW, BORROWED)
