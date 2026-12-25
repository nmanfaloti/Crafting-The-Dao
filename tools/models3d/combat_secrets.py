"""
The secret techniques, V held: longer and greater than those of combat_swallow.py, combat_spear.py and combat_fist.py. Told as in
combat_anims.py.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_moments import move, rest

SWALLOW, DRAGON, EXTREMES = swallow.STYLE + "/secret", spear.DRAGON + "/secret", fist.EXTREMES + "/secret"

# a thousand feathers: where the point goes, one thrust after the other, and when they start
FEATHERS = ((0.10, 2.6), (-0.12, -2.0), (0.02, 1.0), (0.14, -3.0), (-0.10, 3.4), (0.0, 0.2))
FIRST, EACH = 0.24, 0.09


def feathers():
    """The arm goes and comes, the body creeps on behind it."""
    out = []
    for i, (aside, high) in enumerate(FEATHERS):
        out += [
            move(0.04, "in", seen=3, turn=6, lean=17 + i, side=0, move=(0, 2.0 + 0.7 * i, -4.6), hand_r=(5.8, 8.6, high * 0.6), blade=(aside, 0.99, high * 0.035), hand_l=(-11.6, -1.6, 1.0),
                 foot_l=(-1.8, 8.0 + 0.4 * i, 0, 0), foot_r=(2.6, -3.6, 0, -55)),
            move(0.05, "smooth", turn=-20, lean=13 + i, hand_r=(7.8, 4.6, high * 0.4 + 0.6), blade=(aside * 0.5, 0.99, 0.04))]
    return out


ANIMS = {
    # six thrusts that are but one, then the wrist turns, the whole body goes round behind it and cuts them all at once
    SWALLOW: (swallow.STANCE, False, [
        move(0.18, "smooth", seen=1, turn=-78, lean=0, side=4, move=(1.0, -3.0, -4.6), hand_r=(9.6, 0.4, 3.2), blade=(-0.04, 0.99, 0.05), hand_l=(-10.8, 5.6, 0.8), foot_l=(-1.4, 3.4, 0, 0), foot_r=(3.0, -4.4, 0, -70)),
        move(0.06, "smooth", lean=2, move=(1.0, -3.2, -5.0)),
        *feathers(),
        move(0.14, "smooth", seen=4, spin=-70, turn=-50, lean=18, side=4, move=(0.4, 3.0, -6.0), hand_r=(10.6, 3.4, -2.0), blade=(0.90, 0.20, -0.36), hand_l=(-9.0, 5.6, -1.0), foot_r=(3.2, -2.0, 0, -50)),
        move(0.06, "in", seen=4, spin=170, turn=0, lean=16, side=0, move=(0, 5.0, -1.0), hand_r=(7.0, 7.8, 1.0), blade=(0.20, 0.97, 0.10), edge=(-0.9, 0.1, 0.4), hand_l=(-10.8, 1.0, 1.0), foot_r=(2.6, 2.0, 3.0, -20), foot_l=(-2.0, 7.0, 2.0, 0)),
        move(0.08, "line", seen=2, spin=360, turn=44, lean=2, side=-8, move=(0, 6.0, -1.6), hand_r=(3.4, 7.0, 5.0), blade=(-0.70, 0.42, 0.58), edge=(-0.5, -0.8, 0), hand_l=(-11.4, -3.0, 0.0), foot_r=(2.8, 8.6, 0, 0), foot_l=(-2.8, 0.0, 0, 45)),
        move(0.10, "out", seen=2, turn=62, lean=-2, move=(0, 6.0, -2.2), hand_r=(2.4, 5.2, 6.4), blade=(-0.80, -0.20, 0.57), edge=None, hand_l=(-11.0, -4.0, -1.0)),
        move(0.36, "smooth", seen=2, lean=-1), rest(0.46)]),
    # the tail: three turns, each one higher and wider than the one before, and the point comes down in the middle of them all
    DRAGON: (spear.LOW, False, [
        move(0.20, "smooth", seen=8, spin=-60, turn=-40, lean=26, side=0, move=(0.4, 0, -7.2), hand_r=(2.4, 3.4, -4.6), blade=(0.40, 0.90, -0.16), apart=4.0, foot_r=(3.6, -3.6, 0, -40), foot_l=(-3.4, 5.0, 0, 0)),
        move(0.06, "smooth", lean=28),
        move(0.10, "in", seen=8, spin=150, turn=-32, lean=26, move=(0, 0.6, -7.2), hand_r=(2.0, 5.0, -4.2), blade=(0.12, 0.98, -0.14)),
        move(0.09, "line", seen=7, spin=360, turn=-36, lean=24, move=(0, 0.6, -6.4), blade=(0.30, 0.94, -0.10)),
        move(0.10, "line", seen=4, spin=560, turn=-34, lean=16, move=(0, 0.8, -3.0), hand_r=(2.0, 5.0, -3.4), blade=(0.14, 0.99, 0.02), foot_r=(3.2, 0.0, 0.6, -20)),
        move(0.09, "line", seen=2, spin=720, turn=-36, lean=12, move=(0, 0.8, 1.0), blade=(0.30, 0.95, 0.04), foot_r=(2.8, -1.0, 4.0, -10), foot_l=(-2.4, 4.0, 4.0, 0)),
        move(0.12, "line", seen=-2, spin=910, turn=-32, lean=10, move=(0, 1.0, 9.0), hand_r=(2.2, 4.8, -2.4), blade=(0.12, 0.98, 0.14), foot_r=(2.8, -2.0, 12.0, -10), foot_l=(-2.4, 6.0, 14.0, 0)),
        move(0.10, "line", seen=-3, spin=1080, turn=-36, lean=6, move=(0, 1.0, 14.0), blade=(0.30, 0.94, 0.14), foot_r=(2.8, -2.0, 17.0, -10), foot_l=(-2.4, 6.0, 19.0, 0)),
        move(0.16, "smooth", seen=-6, turn=-50, lean=-12, move=(0, 0.6, 16.0), hand_r=(5.0, 2.4, 2.0), blade=(-0.30, 0.62, -0.72), apart=7.0, foot_r=(2.8, -4.0, 14.0, -40), foot_l=(-2.2, 4.4, 19.0, 0)),
        move(0.07, "in", seen=-2, turn=-30, lean=20, move=(0, 3.0, 5.0), hand_r=(3.0, 3.4, -1.0), blade=(0.0, 0.70, -0.71), apart=6.0, foot_l=(-2.6, 6.0, 7.0, 0), foot_r=(3.2, -3.0, 6.0, -40)),
        move(0.06, "line", seen=3, turn=-10, lean=32, move=(0, 4.0, -6.8), hand_r=(0.2, 4.2, -2.6), blade=(0.03, 0.80, -0.60), apart=4.0, foot_l=(-3.4, 9.0, 0, 0), foot_r=(3.8, -4.0, 0, -40)),
        move(0.10, "out", seen=4, lean=36, move=(0, 4.2, -7.6)),
        move(0.34, "smooth", seen=4, lean=35), rest(0.46)]),
    # everything is still while both hands gather it at the hip; then one palm, and what was before it is no longer there
    EXTREMES: (fist.LOW, False, [
        move(0.22, "smooth", seen=2, turn=-10, lean=2, move=(0, -1.0, -3.4), hand_r=(4.6, 5.6, 4.0), hand_l=(-4.6, 5.6, 4.0), foot_r=(4.0, -3.4, 0, -40), foot_l=(-3.0, 4.0, 0, 0)),
        move(0.28, "smooth", seen=5, turn=-64, lean=18, side=8, move=(1.0, -3.0, -7.0), hand_r=(4.2, 0.4, -5.0), hand_l=(-1.0, 3.0, -4.0), foot_r=(4.2, -5.0, 0, -65)),
        move(0.10, "smooth", turn=-68, lean=20, move=(1.0, -3.4, -7.6)),
        move(0.05, "in", seen=6, turn=0, lean=20, side=0, move=(0, 5.0, -6.0), hand_r=(8.0, 5.0, 0.4), hand_l=(-7.4, 2.0, -2.0), foot_l=(-2.8, 13.0, 0.6, 0)),
        move(0.05, "line", seen=6, turn=62, lean=20, side=-4, move=(0, 8.6, -6.6), hand_r=(10.8, 5.6, 3.0), hand_l=(-8.6, -2.6, -4.0), foot_l=(-3.2, 15.6, 0, 10), foot_r=(3.8, -4.6, 0, -40)),
        move(0.10, "out", seen=6, turn=66, lean=21, move=(0, 9.0, -7.2)),
        move(0.50, "smooth", seen=6, lean=20), rest(0.50)]),
}

HOLDS = {SWALLOW: 2, DRAGON: 2, EXTREMES: 3}
PIERCES = {EXTREMES}
FISTS = {EXTREMES: "r"}
LAST = FIRST + EACH * len(FEATHERS) + 0.14                          # when the feathers are over and the cut falls
CUTS = {SWALLOW: (LAST, LAST + 0.14), DRAGON: (1.02, 1.15), EXTREMES: (0.60, 0.70)}
SWINGS = {SWALLOW: [{"from": round(FIRST + EACH * i, 3), "to": round(FIRST + EACH * i + 0.05, 3)} for i in range(len(FEATHERS))],
          DRAGON: [{"from": 0.28, "to": 0.45}, {"from": 0.46, "to": 0.64}, {"from": 0.65, "to": 0.86}]}
STOMPS = {EXTREMES: [0.68]}
SHOCKS = {
    SWALLOW: [
        *[{"at": round(FIRST + EACH * i + 0.03, 3), "kind": "wave", "size": 0.8, "ahead": 1.6, "up": round(1.2 + high * 0.08, 2)} for i, (_, high) in enumerate(FEATHERS)],
        {"at": round(LAST + 0.05, 3), "kind": "crescent", "size": 3.4, "up": 1.2, "ahead": 0.4, "roll": 145},
        {"at": round(LAST + 0.11, 3), "kind": "crescent", "size": 3.4, "up": 1.2, "ahead": 0.4, "roll": 35}],
    DRAGON: [
        {"at": 0.36, "kind": "crescent", "size": 3.2, "up": 0.5, "roll": 180, "arc": 350},
        {"at": 0.55, "kind": "crescent", "size": 3.6, "up": 1.2, "roll": 180, "arc": 350},
        {"at": 0.76, "kind": "crescent", "size": 4.0, "up": 2.0, "roll": 180, "arc": 350},
        {"at": 1.15, "kind": "quake", "size": 4.6, "ahead": 0.8}],
    EXTREMES: [
        {"at": 0.68, "kind": "wave", "size": 2.4, "ahead": 1.2, "up": 1.2},
        {"at": 0.70, "kind": "quake", "size": 2.2, "ahead": 2.0},
        {"at": 0.78, "kind": "wave", "size": 3.0, "ahead": 3.4, "up": 1.3},
        {"at": 0.80, "kind": "quake", "size": 2.2, "ahead": 4.6},
        {"at": 0.90, "kind": "quake", "size": 2.2, "ahead": 7.2}],
}
