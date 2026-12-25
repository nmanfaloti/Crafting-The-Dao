"""
Off the ground: the leap after someone thrown in the air, two cuts up there and the blow that brings both down; and the body of
the one who is thrown. Told as in combat_anims.py, the height being that of the player themself.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_enders import of_styles
from combat_moments import borrow, move, rest

SWORD = "sword"
NAMES = ("chase", "air_1", "air_2", "air_slam")
UP = dict(foot_r=(2.6, -2.0, 4.0, -20), foot_l=(-2.2, 4.0, 7.0, 0))


def told(sword_stance):
    return {
        SWORD + "/chase": (sword_stance, False, [
            move(0.06, "smooth", turn=-20, lean=22, move=(0, 0, -5.0)),
            move(0.12, "out", turn=-34, lean=-4, move=(0, 1.0, 2.0), hand_r=(6.0, 3.8, -3.0), blade=(0.30, 0.10, -0.95), hand_l=(-5.0, 5.0, 5.0), foot_r=(2.6, -3.4, 1.0, -20), foot_l=(-2.2, 4.4, 7.6, 0)),
            move(0.24, "smooth", lean=2), rest(0.36)]),
        SWORD + "/air_1": (sword_stance, False, [
            move(0.10, "smooth", turn=-60, lean=-4, side=6, move=(0.6, 0, 1.0), hand_r=(6.4, 4.4, 3.6), blade=(0.70, -0.55, 0.45), hand_l=(-6.0, 5.0, 2.0), **UP),
            move(0.05, "in", turn=-6, lean=14, side=0, move=(0, 2.4, 0.4), hand_r=(4.0, 8.6, 0.6), blade=(0.05, 1.0, 0.06), edge=(-0.9, 0.1, -0.4), hand_l=(-9.0, 3.0, 1.0)),
            move(0.05, "line", turn=44, lean=20, side=-8, move=(0, 3.4, 0), hand_r=(1.2, 8.2, -2.4), blade=(-0.86, 0.48, -0.20), edge=(-0.5, -0.8, -0.3), hand_l=(-11.0, -1.0, 2.4)),
            move(0.07, "out", turn=56, lean=20, hand_r=(0.6, 7.6, -3.0), blade=(-0.97, 0.0, -0.24), edge=None),
            move(0.18, "smooth", lean=18), rest(0.34)]),
        SWORD + "/air_2": (SWORD + "/air_1", False, [
            move(0.10, "smooth", spin=-80, turn=40, lean=14, side=0, move=(0, 2.0, 1.0), hand_r=(0.6, 7.0, -2.0), blade=(-0.90, 0.30, 0.0), hand_l=(-6.0, 5.0, 0.0), **UP),
            move(0.07, "in", spin=-250, turn=0, lean=10, move=(0, 2.4, 1.0), hand_r=(5.4, 8.6, 0.4), blade=(0.05, 1.0, 0.05), edge=(1, 0, 0), hand_l=(-8.0, 4.0, 0.0)),
            move(0.05, "line", spin=-360, turn=-44, lean=12, side=8, move=(0, 3.0, 0.4), hand_r=(11.4, 5.6, 1.6), blade=(0.92, 0.36, 0.14), edge=(0.36, -0.92, 0), hand_l=(-10.8, 3.4, -1.0)),
            move(0.07, "out", turn=-58, hand_r=(12.8, 2.0, 1.8), blade=(0.92, -0.36, 0.14), edge=None),
            move(0.18, "smooth", lean=11), rest(0.36)]),
        # the heels to the back, the blade behind the neck, and all of it folds on the target
        SWORD + "/air_slam": (sword_stance, False, [
            move(0.14, "smooth", seen=-2, turn=-14, lean=-22, nod=8, move=(0, -1.6, 2.0), hand_r=(1.6, 3.8, 7.0), blade=(0.05, -0.70, 0.71), both=1.0, foot_r=(2.6, -6.0, 4.6, -10), foot_l=(-2.4, -5.0, 5.4, 10)),
            move(0.05, "smooth", lean=-26),
            move(0.06, "in", seen=2, turn=-8, lean=14, nod=0, move=(0, 2.4, 1.0), hand_r=(1.4, 8.4, 2.0), blade=(0, 0.80, 0.60), edge=(0, 0.6, -0.8), foot_r=(2.8, -3.0, 3.0, -20), foot_l=(-2.4, 5.0, 4.0, 0)),
            move(0.05, "line", seen=6, turn=-4, lean=40, nod=-8, move=(0, 4.4, -4.0), hand_r=(1.2, 7.4, -5.0), blade=(0, 0.92, -0.39), edge=(0, -0.39, -0.92), foot_l=(-2.8, 8.0, 1.0, 0), foot_r=(3.4, -3.6, 1.0, -40)),
            move(0.10, "out", seen=7, lean=44, move=(0, 4.8, -7.0), edge=None, foot_l=(-2.8, 8.4, 0, 0), foot_r=(3.6, -4.0, 0, -40)),
            move(0.28, "smooth", seen=7, lean=43), rest(0.46)]),
        # thrown: the chest open to the sky, the limbs behind
        SWORD + "/tossed": (sword_stance, True, [
            move(0.12, "out", turn=8, lean=-36, nod=20, move=(0, -3.0, 2.0), hand_r=(9.4, 1.2, 1.6), blade=(0.60, 0.20, 0.77), hand_l=(-10.0, 1.4, 3.0), foot_l=(-2.6, 5.0, 6.0, 0), foot_r=(3.2, 6.0, 4.0, 0)),
            move(0.50, "smooth", turn=-6, lean=-40, side=8, hand_r=(9.0, 0.4, 2.6), hand_l=(-10.4, 0.6, 2.0)),
            move(0.50, "smooth", turn=8, lean=-36, side=-4, hand_r=(9.4, 1.2, 1.6), hand_l=(-10.0, 1.4, 3.0))]),
        spear.PLAIN + "/air_1": (spear.STANCE, False, [
            move(0.10, "smooth", turn=-78, lean=2, side=4, move=(0.6, 0, 1.0), hand_r=(2.0, 1.0, -4.6), blade=(0.80, -0.40, 0.45), apart=5.0, **UP),
            move(0.06, "in", turn=-24, lean=14, side=0, move=(0, 2.4, 0.6), hand_r=(1.8, 5.2, -3.4), blade=(-0.16, 0.98, 0.05), edge=(-1, 0, 0), apart=4.0),
            move(0.05, "line", turn=48, lean=20, side=-6, move=(0, 3.4, 0), hand_r=(2.6, 4.2, -3.0), blade=(-0.94, 0.20, -0.20), edge=(-0.2, -0.95, 0)),
            move(0.07, "out", turn=58, lean=20, edge=None),
            move(0.18, "smooth", lean=18), rest(0.34)]),
        spear.PLAIN + "/air_2": (spear.PLAIN + "/air_1", False, [
            move(0.10, "smooth", spin=60, turn=30, lean=12, side=0, move=(0, 2.4, 1.0), hand_r=(2.4, 4.6, -3.0), blade=(-0.35, 0.93, 0.05), **UP),
            move(0.08, "in", spin=230, turn=34, move=(0, 2.4, 1.4), blade=(-0.25, 0.96, 0.05)),
            move(0.06, "line", spin=360, turn=44, lean=16, move=(0, 3.0, 0.8), blade=(-0.62, 0.78, 0.0)),
            move(0.07, "out", turn=56, hand_r=(2.6, 4.0, -3.4), blade=(-0.95, 0.15, 0.0)),
            move(0.18, "smooth", lean=15), rest(0.36)]),
        spear.PLAIN + "/air_slam": (spear.STANCE, False, [
            move(0.14, "smooth", seen=-3, turn=-12, lean=-18, side=0, move=(0, -1.0, 2.0), hand_r=(1.0, 3.4, 2.4), blade=(0.05, -0.55, 0.83), apart=4.0, foot_r=(2.6, -5.0, 5.0, -20), foot_l=(-2.4, -3.0, 6.0, 0)),
            move(0.05, "smooth", lean=-21),
            move(0.06, "in", seen=3, turn=-10, lean=14, move=(0, 3.0, 1.0), hand_r=(0.6, 5.0, -1.4), blade=(0.02, 0.80, 0.60), edge=(0, 0.6, -0.8), apart=5.0, foot_l=(-2.6, 7.0, 3.0, 0), foot_r=(3.4, -1.0, 2.4, -30)),
            move(0.05, "line", seen=2, turn=-8, lean=34, move=(0, 4.8, -4.0), hand_r=(-0.4, 2.8, -5.6), blade=(0.06, 0.97, -0.22), edge=(0, -0.22, -0.97), apart=6.0, foot_l=(-2.8, 9.0, 0.6, 0), foot_r=(3.4, -3.0, 0.6, -35)),
            move(0.10, "out", seen=3, lean=38, move=(0, 5.2, -7.0), edge=None, foot_l=(-2.8, 9.4, 0, 0), foot_r=(3.4, -3.2, 0, -35)),
            move(0.28, "smooth", seen=3, lean=37), rest(0.46)]),
        fist.PLAIN + "/air_1": (fist.STANCE, False, [
            move(0.08, "smooth", turn=-46, lean=6, move=(0.4, 0, 1.0), hand_r=(5.6, 0.4, -2.0), hand_l=(-7.6, 5.4, 2.4), **UP),
            move(0.05, "in", turn=30, lean=18, move=(0, 3.0, 0.6), hand_r=(9.4, 6.0, 1.6), hand_l=(-6.8, 0.0, -2.4)),
            move(0.05, "out", turn=44, lean=20, move=(0, 3.4, 0.4), hand_r=(9.8, 6.4, 2.0)),
            move(0.16, "smooth", lean=19), rest(0.34)]),
        fist.PLAIN + "/air_2": (fist.PLAIN + "/air_1", False, [
            move(0.08, "smooth", spin=80, turn=36, lean=14, move=(0, 2.6, 1.0), hand_r=(4.6, 3.0, 0.0), hand_l=(-2.6, 1.6, -3.0), **UP),
            move(0.09, "in", spin=360, turn=-34, lean=10, move=(0, 3.6, 0.8), hand_l=(-9.6, 5.4, 4.6), hand_r=(6.4, 0.6, -2.6)),
            move(0.05, "out", turn=-44, lean=9, hand_l=(-10.0, 5.0, 4.8)),
            move(0.16, "smooth", lean=9), rest(0.36)]),
        fist.PLAIN + "/air_slam": (fist.STANCE, False, [
            move(0.14, "smooth", seen=-3, turn=0, lean=-24, nod=8, move=(0, -1.4, 2.0), hand_r=(3.0, 1.4, 8.4), hand_l=(-3.0, 1.4, 8.4), foot_r=(2.6, -6.0, 4.6, 0), foot_l=(-2.4, -5.4, 5.0, 0)),
            move(0.05, "smooth", lean=-28),
            move(0.06, "in", seen=3, lean=14, nod=0, move=(0, 3.0, 1.0), hand_r=(3.0, 7.4, 4.0), hand_l=(-3.0, 7.4, 4.0), foot_r=(2.8, -2.0, 3.0, -10), foot_l=(-2.6, 4.0, 4.0, 0)),
            move(0.05, "line", seen=7, lean=42, move=(0, 4.8, -4.0), hand_r=(2.6, 6.0, -4.0), hand_l=(-2.6, 6.0, -4.0), foot_l=(-3.0, 7.0, 0.6, 0), foot_r=(3.4, -3.0, 0.6, -20)),
            move(0.10, "out", seen=8, lean=46, move=(0, 5.0, -7.4), foot_l=(-3.0, 7.4, 0, 0), foot_r=(3.4, -3.2, 0, -20)),
            move(0.28, "smooth", seen=8, lean=45), rest(0.46)]),
    }


def lent(anims):
    held = {}
    for style, stance in ((spear.PLAIN, spear.STANCE), (fist.PLAIN, fist.STANCE)):
        for name in ("chase", "tossed"):                             # the body of the sword, whatever the hands hold
            _, loops, steps = anims[f"{SWORD}/{name}"]
            without = ("blade", "edge", "both", *(("hand_r", "hand_l") if style == spear.PLAIN and name == "chase" else ()))
            held[f"{style}/{name}"] = (stance, loops, [(t, ease, changes and {k: v for k, v in changes.items() if k not in without}) for t, ease, changes in steps])
    anims = {**anims, **held}
    return (held | borrow(anims, SWORD, swallow.STYLE, swallow.STANCE, NAMES) | borrow(anims, spear.PLAIN, spear.DRAGON, spear.LOW, NAMES)
            | borrow(anims, fist.PLAIN, fist.EXTREMES, fist.LOW, NAMES))


BLOWS = ("air_1", "air_2", "air_slam")
PIERCES = set(of_styles({f"{fist.PLAIN}/{name}": 1 for name in BLOWS}))
FISTS = of_styles({fist.PLAIN + "/air_1": "r", fist.PLAIN + "/air_2": "l", fist.PLAIN + "/air_slam": "rl"})
SHOCKS = of_styles({f"{weapon}/air_slam": [{"at": 0.28, "kind": "crescent", "size": 2.8, "up": 0.8, "roll": 270, "ahead": 0.4}] for weapon in (SWORD, spear.PLAIN)})
