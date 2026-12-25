"""
Halfway through the fight a master stops, and draws their flame along their weapon. Told as in combat_anims.py.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_moments import borrow, move, rest

SWORD = "sword"
NAMES = ("rouse",)


def told(sword_stance):
    return {
        # the foot strikes the ground, the blade lies before the eyes and the free hand goes all along it
        SWORD + "/rouse": (sword_stance, False, [
            move(0.14, "in", turn=-10, lean=12, move=(0, 0, -5.4), hand_r=(6.4, 5.0, 0.0), blade=(0.30, 0.90, 0.20), hand_l=(-6.0, 5.0, 0.0), foot_l=(-4.6, 4.0, 0, 20), foot_r=(4.8, -3.6, 0, -40)),
            move(0.26, "smooth", turn=4, lean=2, nod=-6, move=(0, 0, -3.6), hand_r=(6.4, 6.6, 3.6), blade=(-0.96, 0.22, 0.16), edge=(0, 0, 1), hand_l=(1.6, 7.6, 3.8)),
            move(0.62, "smooth", turn=-2, lean=0, hand_r=(6.6, 6.6, 3.8), hand_l=(-10.4, 7.0, 5.4)),
            move(0.10, "in", turn=20, lean=16, nod=0, move=(0, 1.6, -5.0), hand_r=(8.6, 7.4, 0.6), blade=(0.35, 0.90, -0.10), edge=(0.9, -0.3, 0), hand_l=(-10.0, 2.0, 0.0)),
            move(0.08, "out", turn=-24, lean=18, hand_r=(11.4, 3.4, -1.0), blade=(0.86, 0.10, -0.50), edge=None),
            move(0.16, "smooth", lean=17), rest(0.30)]),
        # the shaft stands before them, the upper hand climbs to the point
        spear.PLAIN + "/rouse": (spear.STANCE, False, [
            move(0.14, "in", turn=-10, lean=10, move=(0, 0, -5.2), hand_r=(5.0, 5.4, -3.0), blade=(-0.20, 0.30, 0.93), apart=5.0, foot_l=(-4.4, 4.0, 0, 20), foot_r=(4.8, -3.6, 0, -40)),
            move(0.26, "smooth", turn=0, lean=0, nod=-4, move=(0, 0, -3.4), hand_r=(4.6, 6.4, -4.2), blade=(-0.30, 0.12, 0.95), apart=4.0),
            move(0.62, "smooth", turn=-4, lean=-3, hand_r=(4.6, 6.4, -4.0), apart=13.0),
            move(0.10, "in", turn=-30, lean=14, nod=0, move=(0, 1.0, -5.4), hand_r=(2.2, 4.4, -4.0), blade=(0.30, 0.94, 0.10), apart=6.0),
            move(0.08, "out", turn=-52, lean=16, move=(0, 1.0, -6.0), hand_r=(1.8, 2.6, -4.6), blade=(0.50, 0.85, -0.14)),
            move(0.16, "smooth", lean=15), rest(0.30)]),
        # fist against fist, then torn apart
        fist.PLAIN + "/rouse": (fist.STANCE, False, [
            move(0.14, "in", turn=0, lean=12, move=(0, 0, -5.6), hand_r=(8.6, 2.6, -1.0), hand_l=(-8.6, 2.6, -1.0), foot_l=(-4.8, 2.4, 0, 25), foot_r=(4.8, -2.4, 0, -35)),
            move(0.26, "smooth", lean=6, nod=-6, move=(0, 0, -4.4), hand_r=(1.8, 6.6, 3.4), hand_l=(-1.8, 6.6, 3.4)),
            move(0.62, "smooth", lean=16, nod=-2, move=(0, 0, -6.0), hand_r=(1.6, 6.2, 1.0), hand_l=(-1.6, 6.2, 1.0)),
            move(0.10, "in", lean=-8, nod=6, move=(0, 0.6, -3.4), hand_r=(8.4, 5.0, 2.4), hand_l=(-8.4, 5.0, 2.4)),
            move(0.08, "out", lean=-14, nod=10, hand_r=(10.8, 1.4, 1.0), hand_l=(-10.8, 1.4, 1.0)),
            move(0.16, "smooth", lean=-12), rest(0.30)]),
    }


def lent(anims):
    return (borrow(anims, SWORD, swallow.STYLE, swallow.STANCE, NAMES) | borrow(anims, spear.PLAIN, spear.DRAGON, spear.LOW, NAMES)
            | borrow(anims, fist.PLAIN, fist.EXTREMES, fist.LOW, NAMES))


ALL = [f"{style}/rouse" for style in (SWORD, swallow.STYLE, spear.PLAIN, spear.DRAGON, fist.PLAIN, fist.EXTREMES)]
STOMPS = {name: [0.14] for name in ALL}
SHOCKS = {name: [{"at": 0.14, "kind": "quake", "size": 3.4, "ahead": 0.0}] for name in ALL}
