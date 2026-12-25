"""
The secret techniques, V held: they change how one fights for a while. Told as in combat_anims.py. The times are those of
data/ctdmod/ctdmod/combat_style.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_moments import move, rest

SWALLOW, DRAGON, EXTREMES = swallow.STYLE + "/secret", spear.DRAGON + "/secret", fist.EXTREMES + "/secret"
FINALE = fist.EXTREMES + "/finale"                                  # what the body of a mountain gives back

ANIMS = {
    # the blade goes all around, low then high, and the swallows rise from its way; the point stays up, one hand open to them
    SWALLOW: (swallow.STANCE, False, [
        move(0.18, "smooth", seen=4, spin=-70, turn=-50, lean=22, side=4, move=(0.4, 2.0, -6.8), hand_r=(10.6, 2.4, -3.0), blade=(0.90, 0.20, -0.36), hand_l=(-9.0, 5.6, -1.0), foot_l=(-3.0, 6.0, 0, 0), foot_r=(3.6, -4.0, 0, -50)),
        move(0.06, "smooth", lean=24),
        move(0.08, "in", seen=4, spin=170, turn=0, lean=14, side=0, move=(0, 3.0, -1.0), hand_r=(7.0, 7.8, 1.0), blade=(0.20, 0.97, 0.10), edge=(-0.9, 0.1, 0.4), hand_l=(-10.8, 1.0, 1.0), foot_r=(2.6, 2.0, 3.0, -20), foot_l=(-2.0, 5.0, 2.0, 0)),
        move(0.09, "line", seen=2, spin=360, turn=36, lean=0, side=-6, move=(0, 3.0, -1.2), hand_r=(4.0, 7.0, 5.0), blade=(-0.60, 0.42, 0.68), edge=(-0.5, -0.8, 0), hand_l=(-11.4, -1.0, 2.0), foot_r=(2.8, 5.6, 0, 0), foot_l=(-2.8, -1.0, 0, 45)),
        move(0.16, "out", seen=1, turn=10, lean=-4, side=0, nod=-8, move=(0, 1.0, -0.6), hand_r=(6.6, 5.4, 9.6), blade=(-0.10, 0.12, 0.99), edge=None, hand_l=(-7.4, 8.4, 5.0)),
        move(0.34, "smooth", lean=-5), rest(0.34)]),
    # down to the ground, up with the shaft before the face, over in the sky, and down again behind the point
    DRAGON: (spear.LOW, False, [
        move(0.24, "smooth", seen=6, turn=-30, lean=40, nod=-14, move=(0, 0, -8.4), hand_r=(3.0, 3.0, -4.4), blade=(-0.10, 0.70, -0.70), apart=6.0, foot_r=(3.6, -4.6, 0, -40), foot_l=(-3.4, 4.6, 0, 0)),
        move(0.06, "smooth", lean=43, move=(0, 0, -9.0)),
        move(0.08, "in", seen=0, turn=0, lean=-4, nod=-20, move=(0, 0, 1.0), hand_r=(3.4, 5.2, 7.0), blade=(-0.06, 0.14, 0.99), apart=7.0, foot_r=(2.0, -3.0, -3.0, -10), foot_l=(-2.0, -1.0, -2.0, 0)),
        move(0.32, "smooth", seen=0, turn=-10, lean=-10, nod=-10, foot_r=(2.0, -4.0, 1.0, -10), foot_l=(-2.0, 1.0, 5.0, 0)),
        move(0.30, "smooth", seen=-2, turn=-40, lean=4, nod=16, move=(0, 0, 0), hand_r=(4.6, 2.6, 4.6), blade=(-0.10, 0.44, -0.89), apart=7.0, foot_r=(2.6, -4.0, 6.0, -20), foot_l=(-2.4, 5.0, 7.0, 0)),
        move(0.08, "in", seen=2, turn=-16, lean=44, nod=-10, move=(0, 0, 0), hand_r=(1.4, 5.6, -3.0), blade=(0.0, 0.34, -0.94), apart=6.0, foot_r=(2.4, -9.0, 4.0, -20), foot_l=(-2.2, -5.0, 3.0, 0)),
        move(0.17, "line", seen=3, lean=48),
        move(0.05, "in", seen=4, turn=-10, lean=38, nod=0, move=(0, 3.0, -8.6), hand_r=(0.6, 4.6, -4.0), blade=(0.03, 0.62, -0.78), apart=5.0, foot_l=(-3.6, 8.0, 0, 0), foot_r=(4.0, -5.0, 0, -40)),
        move(0.10, "out", seen=4, lean=42, move=(0, 3.2, -9.2)),
        move(0.46, "smooth", seen=4, lean=40), rest(0.46)]),
    # the foot sinks in the ground, fist against fist, then both fall to the hips and the body is as still as stone
    EXTREMES: (fist.LOW, False, [
        move(0.18, "smooth", seen=2, turn=0, lean=-4, nod=4, move=(0, -1.0, -2.0), hand_r=(9.4, 2.0, 5.0), hand_l=(-9.4, 2.0, 5.0), foot_r=(3.8, -3.0, 5.0, -30), foot_l=(-3.6, 2.0, 0, 20)),
        move(0.04, "smooth", lean=-5),
        move(0.08, "in", seen=5, lean=12, nod=-2, move=(0, 0, -7.0), hand_r=(1.8, 6.4, 1.6), hand_l=(-1.8, 6.4, 1.6), foot_r=(6.4, -1.0, 0, -35), foot_l=(-6.0, 1.6, 0, 35)),
        move(0.06, "out", lean=14, move=(0, 0, -7.8)),
        move(0.24, "smooth", seen=4, lean=8, move=(0, 0, -7.4), hand_r=(6.4, 1.6, -4.4), hand_l=(-6.4, 1.6, -4.4)),
        move(0.24, "smooth", seen=4, lean=7), rest(0.36)]),
    # everything is still while both hands gather it at the hip; then one palm, and what was before it is no longer there
    FINALE: (fist.LOW, False, [
        move(0.22, "smooth", seen=2, turn=-10, lean=2, move=(0, -1.0, -3.4), hand_r=(4.6, 5.6, 4.0), hand_l=(-4.6, 5.6, 4.0), foot_r=(4.0, -3.4, 0, -40), foot_l=(-3.0, 4.0, 0, 0)),
        move(0.28, "smooth", seen=5, turn=-64, lean=18, side=8, move=(1.0, -3.0, -7.0), hand_r=(4.2, 0.4, -5.0), hand_l=(-1.0, 3.0, -4.0), foot_r=(4.2, -5.0, 0, -65)),
        move(0.10, "smooth", turn=-68, lean=20, move=(1.0, -3.4, -7.6)),
        move(0.05, "in", seen=6, turn=0, lean=20, side=0, move=(0, 5.0, -6.0), hand_r=(8.0, 5.0, 0.4), hand_l=(-7.4, 2.0, -2.0), foot_l=(-2.8, 13.0, 0.6, 0)),
        move(0.05, "line", seen=6, turn=62, lean=20, side=-4, move=(0, 8.6, -6.6), hand_r=(10.8, 5.6, 3.0), hand_l=(-8.6, -2.6, -4.0), foot_l=(-3.2, 15.6, 0, 10), foot_r=(3.8, -4.6, 0, -40)),
        move(0.10, "out", seen=6, turn=66, lean=21, move=(0, 9.0, -7.2)),
        move(0.50, "smooth", seen=6, lean=20), rest(0.50)]),
}

HOLDS = {SWALLOW: 2, DRAGON: 2, EXTREMES: 2, FINALE: 3}
PIERCES = {DRAGON, EXTREMES, FINALE}
FISTS = {EXTREMES: "rl", FINALE: "r"}
CUTS = {SWALLOW: (0.25, 0.42), DRAGON: (1.25, 1.35), EXTREMES: (0.25, 0.35), FINALE: (0.60, 0.70)}
SWINGS = {}
STOMPS = {EXTREMES: [0.30], FINALE: [0.68]}
SHOCKS = {
    SWALLOW: [
        {"at": 0.27, "kind": "crescent", "size": 4.4, "up": 0.6, "roll": 180, "arc": 350},
        {"at": 0.34, "kind": "crescent", "size": 3.8, "up": 1.5, "roll": 165, "arc": 350}],
    DRAGON: [
        {"at": 0.30, "kind": "dragon", "size": 0.8},
        {"at": 0.32, "kind": "wave", "size": 2.0, "up": 0.4, "climb": 80},
        {"at": 1.25, "kind": "quake", "size": 3.0, "ahead": 1.2},
        {"at": 1.30, "kind": "quake", "size": 7.0, "ahead": 1.0},
        {"at": 1.27, "kind": "crescent", "size": 6.0, "up": 0.5, "roll": 180, "arc": 350}],
    EXTREMES: [
        {"at": 0.30, "kind": "quake", "size": 3.6, "ahead": 0.0}],
    FINALE: [
        {"at": 0.68, "kind": "wave", "size": 3.0, "ahead": 1.2, "up": 1.2},
        {"at": 0.70, "kind": "quake", "size": 2.6, "ahead": 2.0},
        {"at": 0.76, "kind": "wave", "size": 3.6, "ahead": 3.4, "up": 1.3},
        {"at": 0.80, "kind": "quake", "size": 3.0, "ahead": 4.8},
        {"at": 0.84, "kind": "wave", "size": 4.2, "ahead": 6.0, "up": 1.5},
        {"at": 0.90, "kind": "quake", "size": 3.4, "ahead": 8.0}],
}
