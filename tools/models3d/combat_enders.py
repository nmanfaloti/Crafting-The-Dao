"""
How a string of blows ends when the button is held: up in the air, far away, or all around. One of each for a weapon, which its
styles make too, from their own stance. Told as in combat_anims.py.
"""
import combat_fist as fist
import combat_spear as spear
import combat_swallow as swallow
from combat_moments import borrow, move, rest

SWORD = "sword"
NAMES = ("ender_rise", "ender_repel", "ender_sweep")


def told(sword_stance):
    return {
        # the whole body coiled on the right heel, the blade behind; the legs unbend at once and it goes up through them
        SWORD + "/ender_rise": (sword_stance, False, [
            move(0.28, "smooth", seen=7, turn=-50, lean=30, side=6, move=(1.2, -1.4, -6.6), hand_r=(5.6, 4.4, -5.6), blade=(0.55, -0.55, -0.62), both=1.0, foot_l=(-3.0, 4.6, 0, 0), foot_r=(3.8, -4.6, 0, -60)),
            move(0.08, "smooth", lean=32, move=(1.2, -1.6, -7.0)),
            move(0.07, "in", seen=3, turn=-6, lean=14, side=0, move=(0, 3.4, -3.0), hand_r=(3.0, 8.6, -2.4), blade=(0.10, 0.98, -0.15), edge=(0, 0.15, 0.98), foot_r=(3.2, 1.0, 0.8, -25)),
            move(0.06, "line", seen=-2, turn=22, lean=-10, side=-4, move=(-0.4, 5.0, 1.6), hand_r=(2.4, 6.8, 5.8), blade=(-0.20, 0.35, 0.91), edge=(0, -0.93, 0.36), foot_r=(3.0, 6.6, 2.4, 0), foot_l=(-2.6, 4.2, 0, 20)),
            move(0.09, "out", turn=30, lean=-14, hand_r=(2.2, 4.8, 7.0), blade=(-0.24, -0.20, 0.95), edge=None),
            move(0.18, "smooth", lean=-13), rest(0.42)]),
        # both hands and all the weight behind the point: it does not go through, it drives them away
        SWORD + "/ender_repel": (sword_stance, False, [
            move(0.28, "smooth", seen=3, turn=-70, lean=8, side=6, move=(0.8, -3.4, -4.6), hand_r=(6.4, 1.4, -3.0), blade=(-0.06, 0.99, 0.08), both=1.0, foot_l=(-2.6, 3.0, 0, 0), foot_r=(3.8, -5.0, 0, -65)),
            move(0.08, "smooth", lean=10, move=(0.8, -3.8, -5.0)),
            move(0.06, "in", seen=4, turn=-14, lean=22, side=0, move=(0, 4.0, -4.0), hand_r=(2.4, 8.0, -1.6), blade=(0, 1, 0.02), foot_l=(-2.8, 10.0, 1.0, 0)),
            move(0.05, "line", seen=6, turn=24, lean=30, side=-4, move=(0, 7.0, -5.6), hand_r=(1.4, 8.8, -0.6), foot_l=(-3.0, 13.0, 0, 0), foot_r=(3.4, -4.4, 0, -45)),
            move(0.09, "out", seen=6, lean=32, move=(0, 7.4, -6.2)),
            move(0.22, "smooth", seen=6, lean=31), rest(0.44)]),
        # wound up the wrong way, then a whole turn on the heels, very low, the arm thrown as far as it goes
        SWORD + "/ender_sweep": (sword_stance, False, [
            move(0.28, "smooth", seen=5, spin=-60, turn=-60, lean=14, side=6, move=(1.0, -0.6, -5.0), hand_r=(5.8, 5.0, -1.6), blade=(0.86, -0.45, -0.10), both=1.0, foot_l=(-3.0, 4.0, 0, 0), foot_r=(3.8, -4.0, 0, -50)),
            move(0.08, "smooth", lean=16, move=(1.0, -0.8, -5.6)),
            move(0.09, "in", seen=6, spin=120, turn=-10, lean=20, side=0, move=(0, 1.6, -5.4), hand_r=(4.4, 8.6, -2.4), blade=(0.20, 0.98, -0.05), edge=(-1, 0, 0), hand_l=(-9.0, 3.0, -3.0), foot_r=(3.4, 0.0, 1.0, -30)),
            move(0.08, "line", seen=6, spin=360, turn=46, lean=24, side=-8, move=(-0.4, 2.4, -6.2), hand_r=(1.0, 8.4, -3.2), blade=(-0.92, 0.38, -0.08), edge=(-0.4, -0.9, 0), hand_l=(-11.0, -1.0, -2.0), foot_r=(3.6, 5.0, 0, 0), foot_l=(-4.0, -3.4, 0, 45)),
            move(0.10, "out", seen=6, turn=62, lean=26, hand_r=(0.4, 7.8, -3.4), blade=(-0.98, -0.10, -0.06), edge=None, hand_l=(-11.4, -2.4, -1.6)),
            move(0.20, "smooth", seen=6, lean=25), rest(0.44)]),
        spear.PLAIN + "/ender_rise": (spear.STANCE, False, [
            move(0.28, "smooth", seen=6, turn=-80, lean=22, side=6, move=(0.8, -2.6, -6.0), hand_r=(3.4, -0.4, -5.6), blade=(0.42, -0.84, -0.30), apart=5.0),
            move(0.08, "smooth", lean=24, move=(0.8, -2.9, -6.6)),
            move(0.07, "in", seen=4, turn=-20, lean=14, side=0, move=(0, 4.0, -4.6), hand_r=(2.4, 4.8, -4.4), blade=(0.08, 0.95, -0.28), edge=(0, 0.28, 0.95), apart=4.5, foot_r=(3.0, 2.0, 1.4, -30)),
            move(0.06, "line", seen=-4, turn=14, lean=-14, move=(0, 6.0, 1.6), hand_r=(1.8, 4.4, 2.6), blade=(-0.12, 0.28, 0.95), edge=(0, -0.95, 0.28), foot_r=(2.8, 7.4, 1.0, 0), foot_l=(-2.4, 4.0, 0, 20)),
            move(0.09, "out", lean=-18, edge=None),
            move(0.18, "smooth", lean=-17), rest(0.42)]),
        # the shaft across the chest: the wood hits them flat, from both arms and the leg behind
        spear.PLAIN + "/ender_repel": (spear.STANCE, False, [
            move(0.28, "smooth", seen=2, turn=-34, lean=-4, side=0, move=(0, -3.0, -3.8), hand_r=(5.2, 3.0, -3.8), blade=(-0.86, 0.10, 0.50), apart=12.0, along=10.0, foot_l=(-2.4, 3.6, 0, 0), foot_r=(3.6, -5.4, 0, -60)),
            move(0.08, "smooth", lean=-5, move=(0, -3.4, -4.2)),
            move(0.06, "in", seen=3, turn=-18, lean=16, move=(0, 4.0, -4.0), hand_r=(5.2, 5.2, -2.6), blade=(-0.94, 0.08, 0.34), foot_l=(-2.6, 9.6, 1.0, 0)),
            move(0.05, "line", seen=4, turn=-8, lean=26, move=(0, 7.4, -5.0), hand_r=(5.2, 6.4, -1.2), blade=(-0.97, 0.06, 0.22), foot_l=(-2.8, 12.6, 0, 0), foot_r=(3.6, -3.6, 0, -40)),
            move(0.09, "out", seen=4, lean=28, move=(0, 7.8, -5.6)),
            move(0.22, "smooth", seen=4, lean=27), rest(0.44)]),
        spear.PLAIN + "/ender_sweep": (spear.STANCE, False, [
            move(0.28, "smooth", seen=6, spin=-70, turn=-40, lean=20, side=0, move=(0.4, 0.4, -5.6), hand_r=(2.4, 3.6, -4.4), blade=(0.40, 0.91, -0.08), apart=4.0, foot_r=(3.6, -3.4, 0, -40), foot_l=(-2.8, 5.0, 0, 0)),
            move(0.08, "smooth", lean=22, move=(0.4, 0.2, -6.0)),
            move(0.10, "in", seen=6, spin=150, turn=-32, lean=20, move=(0, 1.6, -6.0), hand_r=(2.0, 5.0, -4.2), blade=(0.12, 0.99, -0.05), foot_r=(3.0, 1.6, 1.2, -10)),
            move(0.09, "line", seen=6, spin=360, turn=-46, lean=24, side=4, move=(0.4, 2.0, -6.4), blade=(0.62, 0.78, -0.05), foot_r=(3.8, -2.4, 0, -50), foot_l=(-3.6, 6.4, 0, 0)),
            move(0.10, "out", seen=6, turn=-62, hand_r=(1.6, 2.6, -4.8), blade=(0.95, 0.25, -0.04)),
            move(0.20, "smooth", seen=6, turn=-63), rest(0.44)]),
        # from the knees to the sky: the feet leave the ground behind the fist
        fist.PLAIN + "/ender_rise": (fist.STANCE, False, [
            move(0.28, "smooth", seen=6, turn=-46, lean=28, side=6, move=(0.8, 0, -7.0), hand_r=(4.2, 1.0, -6.2), hand_l=(-6.0, 6.0, 2.0), foot_r=(3.6, -3.4, 0, -50), foot_l=(-2.6, 4.4, 0, 0)),
            move(0.08, "smooth", lean=30, move=(0.8, -0.2, -7.6)),
            move(0.07, "in", seen=4, turn=0, lean=10, side=0, move=(0, 4.6, -3.0), hand_r=(6.6, 5.0, -1.0), hand_l=(-6.6, 3.0, -1.0), foot_r=(3.4, 1.0, 0.8, -30)),
            move(0.05, "line", seen=-3, turn=40, lean=-10, side=-4, move=(0, 6.4, 4.0), hand_r=(6.4, 5.4, 7.6), hand_l=(-6.6, 0.0, -4.0), foot_r=(3.0, 6.6, 6.6, 0), foot_l=(-2.4, 6.0, 2.4, 10)),
            move(0.09, "out", turn=46, lean=-13, move=(0, 6.6, 4.4)),
            move(0.16, "smooth", lean=-12, move=(0, 6.4, 0.4), foot_r=(3.0, 6.0, 0, -10), foot_l=(-2.6, 3.0, 0, 20)), rest(0.42)]),
        # both palms low, one above the other, and the back leg behind them
        fist.PLAIN + "/ender_repel": (fist.STANCE, False, [
            move(0.28, "smooth", seen=5, turn=-52, lean=14, side=6, move=(0.8, -2.6, -5.4), hand_r=(3.8, 2.6, -5.2), hand_l=(-1.6, 4.0, -6.2), foot_r=(3.8, -5.2, 0, -60), foot_l=(-2.6, 3.4, 0, 0)),
            move(0.08, "smooth", turn=-56, move=(0.8, -3.0, -6.0)),
            move(0.06, "in", seen=6, turn=-20, lean=18, side=0, move=(0, 4.0, -5.0), hand_r=(3.0, 5.0, -0.6), hand_l=(-3.2, 4.6, -3.0), foot_l=(-2.6, 11.0, 1.0, 0)),
            move(0.05, "line", seen=7, turn=0, lean=24, move=(0, 8.0, -5.6), hand_r=(2.4, 6.2, 3.2), hand_l=(-2.6, 6.2, -0.6), foot_l=(-2.8, 14.0, 0, 0), foot_r=(3.6, -3.8, 0, -35)),
            move(0.09, "out", seen=7, lean=26, move=(0, 8.4, -6.2)),
            move(0.24, "smooth", seen=7, lean=25), rest(0.46)]),
        # a whole turn on the heels, both fists flung out by it
        fist.PLAIN + "/ender_sweep": (fist.STANCE, False, [
            move(0.28, "smooth", seen=5, spin=-70, turn=-40, lean=22, side=0, move=(0, -0.4, -6.0), hand_r=(-2.2, 2.6, -2.6), hand_l=(0.2, 3.4, -1.2), foot_r=(3.6, -3.4, 0, -40), foot_l=(-2.8, 4.0, 0, 0)),
            move(0.08, "smooth", lean=24, move=(0, -0.6, -6.6)),
            move(0.09, "in", seen=5, spin=130, turn=-20, lean=18, move=(0, 1.4, -5.6), hand_r=(7.0, 4.6, 0.4), hand_l=(-7.0, 2.4, 0.4), foot_r=(3.4, 0.6, 1.0, -20)),
            move(0.08, "line", seen=5, spin=360, turn=30, lean=16, move=(0, 2.4, -6.4), hand_r=(11.8, 3.0, 2.2), hand_l=(-9.6, -1.4, 2.0), foot_r=(4.2, 3.4, 0, 0), foot_l=(-4.2, -3.0, 0, 45)),
            move(0.10, "out", turn=40, lean=16, move=(0, 2.4, -6.8)),
            move(0.20, "smooth", lean=15), rest(0.44)]),
    }


def lent(anims):
    """The same, for the learned styles."""
    return (borrow(anims, SWORD, swallow.STYLE, swallow.STANCE, NAMES) | borrow(anims, spear.PLAIN, spear.DRAGON, spear.LOW, NAMES)
            | borrow(anims, fist.PLAIN, fist.EXTREMES, fist.LOW, NAMES))


WEAPONS = {SWORD: (SWORD, swallow.STYLE), spear.PLAIN: (spear.PLAIN, spear.DRAGON), fist.PLAIN: (fist.PLAIN, fist.EXTREMES)}


def of_styles(by_name):
    """What is told of the movement of a weapon goes for its styles too."""
    return {f"{style}/{name.split('/')[-1]}": value for name, value in by_name.items() for style in WEAPONS[name.split('/')[0]]}


HOLDS = of_styles({f"{weapon}/{name}": 2 for weapon in WEAPONS for name in NAMES})
PIERCES = set(of_styles({SWORD + "/ender_repel": 1, spear.PLAIN + "/ender_repel": 1, **{f"{fist.PLAIN}/{name}": 1 for name in NAMES}}))
FISTS = of_styles({fist.PLAIN + "/ender_rise": "r", fist.PLAIN + "/ender_repel": "rl", fist.PLAIN + "/ender_sweep": "rl"})
STOMPS = of_styles({fist.PLAIN + "/ender_repel": [0.47], SWORD + "/ender_repel": [0.47]})
WAVE = [{"at": 0.46, "kind": "wave", "size": 1.5, "ahead": 1.0, "up": 1.1}]
ROUND = [{"at": 0.44, "kind": "crescent", "size": 3.0, "up": 0.8, "roll": 180, "arc": 350}]
RISE = [{"at": 0.44, "kind": "crescent", "size": 2.8, "up": 1.4, "roll": 90, "ahead": 0.3}]
SHOCKS = of_styles({f"{weapon}/{name}": shocks for weapon in WEAPONS for name, shocks in zip(NAMES, (RISE, WAVE, ROUND))})
