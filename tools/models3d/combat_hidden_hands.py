"""
The thousand hidden hands, a style of the daggers: nobody ever sees where the blades wait. Upright, narrow, the fists low against the robe; each
blow is a flick of the arms that opens and shuts like a fan, and half of the blades leave the fingers. Threads bring them back.
Told as in combat_anims.py. What is not told here comes from the plain daggers: see BASES.
"""
from combat_moments import move, rest

STYLE = "daggers/hidden_hands"

STANCE = dict(turn=-32, lean=7, side=0, nod=0, move=(0, -0.8, -2.6), hand_r=(7.0, -1.0, -6.6), blade=(0.30, -0.62, -0.72), edge=None,
    hand_l=(-3.4, 6.4, -4.2), blade_l=(-0.70, 0.30, 0.64), edge_l=None, reverse_l=True, both=0.0, seen=0.0, exact=False,
    foot_r=(3.4, -4.6, 0, -55), foot_l=(-2.0, 4.0, 0, 0))
# both arms folded before the chest, each fist in the sleeve of the other
FOLDED = dict(hand_r=(-3.4, 6.4, -1.4), blade=(-0.94, 0.20, 0.26), hand_l=(3.4, 7.2, 0.6), blade_l=(0.94, 0.20, 0.26))
# all the fingers open, to both sides and a little ahead
FLUNG = dict(hand_r=(11.0, 6.4, 2.6), blade=(0.66, 0.74, 0.12), hand_l=(-11.0, 6.4, 2.6), blade_l=(-0.66, 0.74, 0.12))
# what the threads are pulled with: the fists against the hips
PULLED = dict(hand_r=(6.4, 0.6, -5.8), blade=(0.36, 0.70, -0.60), hand_l=(-6.4, 0.6, -5.8), blade_l=(-0.36, 0.70, -0.60))
FOLDED_BEHIND = dict(hand_r=(8.6, -4.2, -4.6), blade=(0.30, -0.80, -0.50), hand_l=(-8.6, -4.2, -4.6), blade_l=(-0.30, -0.80, -0.50))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(0.7, lean=8, move=(0, -0.9, -3.2), hand_r=(7.0, -1.2, -7.0), hand_l=(-3.4, 6.2, -4.6)), rest(0.7)]),
    # 1 the right one comes out of nowhere, level, at the throat
    STYLE + "/strike_1": (STANCE, False, [
        move(0.07, "smooth", seen=1, turn=-50, lean=8, move=(0.8, 0.2, -3.0), hand_r=(9.6, 2.0, 0.6), blade=(0.80, 0.50, 0.30), foot_l=(-2.4, 5.6, 0.8, 0)),
        move(0.03, "in", seen=1, turn=-6, lean=14, move=(0, 3.4, -3.4), hand_r=(6.2, 8.0, 1.6), blade=(0.0, 0.99, 0.10), edge=(-1, 0, 0), foot_l=(-2.6, 9.0, 0, 0)),
        move(0.05, "line", seen=1, turn=42, lean=17, side=-6, move=(-0.6, 4.8, -3.8), hand_r=(-0.4, 7.8, 1.4), blade=(-0.94, 0.32, 0.06), edge=(-0.3, -0.95, 0), hand_l=(-8.6, -0.6, -3.0), blade_l=(-0.60, -0.40, 0.68)),
        move(0.04, "out", seen=1, turn=50, lean=18, hand_r=(-1.4, 7.0, 1.0), blade=(-0.99, 0.05, 0.02), edge=None),
        move(0.05, "smooth", lean=17), rest(0.30)]),
    # 2 the left one is already there
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.07, "smooth", seen=1, turn=56, lean=16, side=-4, hand_l=(-10.0, 2.0, 2.0), blade_l=(-0.80, 0.55, 0.20), foot_r=(3.6, -1.0, 0.8, -40)),
        move(0.03, "in", seen=1, turn=8, lean=16, side=0, move=(0, 6.4, -3.6), hand_l=(-6.0, 8.0, 2.4), blade_l=(0.0, 0.99, 0.0), edge_l=(1, 0, 0), hand_r=(3.4, 5.0, -2.0)),
        move(0.05, "line", seen=1, turn=-40, lean=18, side=6, move=(0.6, 7.6, -4.0), hand_l=(0.6, 7.8, 2.0), blade_l=(0.92, 0.36, 0.0), edge_l=(0.3, -0.95, 0), hand_r=(9.0, -1.0, -2.6), blade=(0.60, -0.40, -0.68), foot_r=(3.8, 2.4, 0, -45)),
        move(0.04, "out", seen=1, turn=-48, lean=19, hand_l=(1.6, 7.0, 1.6), blade_l=(0.99, 0.06, 0.0), edge_l=None),
        move(0.05, "smooth", lean=18), rest(0.30)]),
    # 3 a flick of the wrist from under the other arm: three blades are gone, and the empty fingers still point at where they went
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.10, "smooth", seen=2, turn=34, lean=12, side=-6, move=(-0.6, 6.0, -3.6), hand_r=(-3.4, 5.6, 0.4), blade=(-0.90, 0.10, 0.40), hand_l=(-4.6, 6.0, 3.4), blade_l=(0.30, 0.30, 0.90)),
        move(0.04, "in", seen=1, turn=4, lean=12, side=0, move=(0, 8.0, -3.4), hand_r=(3.6, 8.2, 2.0), blade=(0.0, 0.95, 0.30), hand_l=(-7.6, 3.0, 0.6)),
        move(0.05, "line", seen=1, turn=-38, lean=16, side=5, move=(0.4, 9.4, -3.8), hand_r=(8.6, 9.4, 2.8), blade=(0.30, 0.95, 0.0), hand_l=(-9.6, -1.6, -1.0), blade_l=(-0.60, -0.50, 0.60), foot_l=(-3.0, 13.0, 0, 0)),
        move(0.05, "out", seen=1, turn=-44, lean=17),
        move(0.07, "smooth", lean=16), rest(0.32)]),
    # 4 the robe turns once, both arms open: a wheel of two blades
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.10, "smooth", seen=3, turn=30, lean=10, side=0, move=(0, 9.6, -5.2), foot_r=(3.4, 5.0, 0.6, -20), foot_l=(-3.0, 12.6, 0, 20), **FOLDED),
        move(0.05, "in", seen=1, turn=10, lean=6, spin=-60, move=(0, 10.0, -4.0), hand_r=(8.6, 6.0, 0.6), blade=(0.80, 0.60, 0.0), edge=(1, 0, 0), hand_l=(-8.6, 6.0, 1.6), blade_l=(-0.80, 0.60, 0.0)),
        move(0.16, "line", seen=1, turn=0, lean=4, spin=-330, move=(0, 11.0, -3.6), hand_r=(12.6, 2.0, 1.0), blade=(0.98, 0.10, 0.0), edge=(0.1, -0.98, 0), hand_l=(-12.6, 2.0, 2.0), blade_l=(-0.98, 0.10, 0.0), foot_l=(-3.0, 15.0, 0, 0), foot_r=(3.6, 5.0, 0, -40)),
        move(0.06, "out", seen=1, turn=-10, lean=8, spin=-360, edge=None),
        move(0.08, "smooth", lean=9), rest(0.34)]),
    # 5 off the ground, both blades from the shoulders, crossed as they fall
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.14, "smooth", seen=-1, turn=0, lean=-12, nod=4, move=(0, 10.6, 5.6), hand_r=(8.6, 1.0, 8.4), blade=(0.40, -0.20, 0.88), hand_l=(-8.6, 1.4, 8.4), blade_l=(-0.40, -0.10, 0.90), foot_r=(2.8, 4.0, 7.0, -20), foot_l=(-2.8, 12.0, 9.0, 0)),
        move(0.05, "in", seen=2, lean=16, nod=0, move=(0, 13.6, 2.0), hand_r=(4.8, 8.0, 4.0), blade=(-0.10, 0.96, 0.26), edge=(-0.6, 0.0, -0.8), hand_l=(-4.8, 8.0, 4.6), blade_l=(0.10, 0.96, 0.10), edge_l=(0.6, 0.0, -0.8), foot_l=(-3.0, 17.0, 3.0, 0)),
        move(0.05, "line", seen=4, lean=34, move=(0, 15.4, -5.0), hand_r=(-1.6, 7.6, -1.6), blade=(-0.80, 0.50, -0.34), edge=(-0.5, -0.4, -0.7), hand_l=(1.6, 7.2, 0.4), blade_l=(0.80, 0.50, -0.34), edge_l=(0.5, -0.4, -0.7), foot_l=(-3.2, 19.0, 0, 0), foot_r=(3.6, 6.0, 0, -35)),
        move(0.05, "out", seen=4, lean=37, move=(0, 15.6, -5.6), edge=None, edge_l=None),
        move(0.10, "smooth", seen=3, lean=34), rest(0.34)]),
    # 6 it is gone already: a long step back, the sleeves open, and five blades fly from where it stood; the fists shut on their threads
    STYLE + "/strike_6": (STYLE + "/strike_5", False, [
        move(0.14, "smooth", seen=2, turn=0, lean=22, move=(0, 12.0, -5.6), foot_l=(-2.8, 14.0, 0.6, 0), foot_r=(3.4, 5.0, 0, -30), **FOLDED),
        move(0.05, "in", seen=1, lean=4, move=(0, 6.0, -0.6), hand_r=(4.0, 8.4, 2.0), blade=(-0.10, 0.99, 0.0), hand_l=(-4.0, 8.4, 2.6), blade_l=(0.10, 0.99, 0.0), foot_l=(-2.4, 9.0, 3.4, 0), foot_r=(3.0, 0.0, 2.8, -30)),
        move(0.05, "line", seen=0, lean=-6, move=(0, 2.0, 0.4), foot_l=(-2.6, 6.0, 2.6, 0), foot_r=(3.4, -4.6, 1.4, -45), **FLUNG),
        move(0.09, "out", seen=0, lean=2, move=(0, 0.0, -4.0), foot_l=(-2.6, 5.4, 0, 0), foot_r=(3.8, -6.6, 0, -50)),
        move(0.13, "smooth", lean=6, move=(0, -0.4, -4.6)),
        move(0.08, "in", seen=1, lean=-4, move=(0, -1.6, -4.4), **PULLED),
        move(0.20, "smooth", lean=0), rest(0.40)]),
    # folded low like a bud; the body turns once on itself, the sleeves open wide and a swarm of small knives with them; then both fists shut the flower
    STYLE + "/heavy": (STANCE, False, [
        move(0.30, "smooth", seen=1, turn=26, lean=30, nod=8, move=(0, -3.4, -6.4), foot_l=(-3.0, 4.6, 0, 0), foot_r=(3.8, -6.4, 0, -45), **FOLDED),
        move(0.10, "smooth", lean=33, turn=32, move=(0, -3.8, -7.0)),
        move(0.06, "in", seen=1, turn=10, lean=10, nod=0, spin=-90, move=(0, -1.0, -1.6), hand_r=(8.0, 6.0, 1.0), blade=(0.70, 0.70, 0.0), hand_l=(-8.0, 6.0, 1.0), blade_l=(-0.70, 0.70, 0.0), foot_l=(-3.0, 4.0, 1.0, 0)),
        move(0.05, "line", seen=1, turn=0, lean=-4, spin=-230, move=(0, 0.0, 0.4), foot_l=(-3.4, 4.0, 0.6, 0), foot_r=(3.8, -4.0, 0, -40), **FLUNG),
        move(0.09, "out", seen=1, lean=-12, nod=-6, spin=-345, move=(0, 0.2, 0.6), hand_r=(12.8, 5.4, 4.2), hand_l=(-12.8, 5.4, 4.2)),
        move(0.22, "smooth", seen=1, lean=-8, spin=-360, move=(0, 0.0, -0.4), hand_r=(12.4, 6.0, 3.2), hand_l=(-12.4, 6.0, 3.2)),
        move(0.06, "in", seen=0, lean=4, nod=0, move=(0, -0.4, -3.0), hand_r=(8.0, 6.6, 1.0), blade=(0.0, 0.90, 0.40), hand_l=(-8.0, 6.6, 1.0), blade_l=(0.0, 0.90, 0.40)),
        move(0.07, "line", seen=1, lean=24, nod=-6, move=(0, -2.4, -6.4), foot_l=(-3.2, 5.0, 0, 5), foot_r=(4.0, -6.4, 0, -50), hand_r=(-3.0, 5.0, -2.0), blade=(-0.86, 0.30, -0.40), hand_l=(3.0, 5.8, 0.0), blade_l=(0.86, 0.30, -0.40)),
        move(0.08, "out", seen=1, lean=27),
        move(0.20, "smooth", lean=24), rest(0.44)]),
    # V: a fist strikes the ground before the feet, all is smoke; what steps back out of it has left its nest there
    STYLE + "/martial": (STANCE, False, [
        move(0.10, "smooth", seen=1, turn=-20, lean=0, move=(0, 0.6, 0.0), hand_r=(6.0, 3.0, 9.0), blade=(-0.10, 0.30, 0.94), hand_l=(-5.0, 6.0, -2.0)),
        move(0.05, "in", seen=4, turn=16, lean=40, nod=-6, move=(0, 1.4, -7.0), hand_r=(2.0, 7.0, -4.0), blade=(0.0, 0.40, -0.90), hand_l=(-9.0, -2.0, 0.0), blade_l=(-0.60, -0.40, 0.68), foot_l=(-3.0, 5.0, 0, 0)),
        move(0.08, "out", seen=2, turn=0, lean=30, move=(0, -1.0, -3.0), foot_l=(-2.4, 2.0, 3.0, 0), foot_r=(3.0, -4.0, 2.4, -30), **FOLDED),
        move(0.14, "smooth", seen=1, lean=16, nod=0, move=(0, -2.0, -5.4), foot_l=(-2.6, 3.6, 0, 0), foot_r=(3.8, -7.0, 0, -50)),
        move(0.10, "out", seen=1, lean=8, move=(0, -2.0, -4.6), hand_r=(8.0, 2.0, -5.0), blade=(0.40, 0.60, -0.68), hand_l=(-8.0, 2.0, -5.0), blade_l=(-0.40, 0.60, -0.68)),
        move(0.16, "smooth", lean=7), rest(0.36)]),
    # twelve blades at once. The sleeves open to the sky, everything hangs an instant on its thread; then both fists shut, and it all comes back
    STYLE + "/secret": (STANCE, False, [
        move(0.24, "smooth", seen=2, turn=20, lean=30, nod=10, move=(0, -1.0, -6.4), foot_l=(-3.0, 4.4, 0, 0), foot_r=(3.8, -5.4, 0, -45), **FOLDED),
        move(0.08, "smooth", lean=33, move=(0, -1.2, -7.0)),
        move(0.05, "in", seen=0, turn=4, lean=8, nod=0, move=(0, 1.4, -1.4), hand_r=(4.6, 8.4, 2.0), blade=(0.0, 0.99, 0.0), hand_l=(-4.6, 8.4, 2.6), blade_l=(0.0, 0.99, 0.0)),
        move(0.06, "line", seen=0, turn=0, lean=-10, nod=-4, move=(0, 2.4, 0.6), foot_l=(-3.2, 6.0, 0, 0), hand_r=(12.6, 3.4, 4.6), blade=(0.80, 0.56, 0.20), hand_l=(-12.6, 3.4, 4.6), blade_l=(-0.80, 0.56, 0.20)),
        move(0.10, "out", seen=0, lean=-14, move=(0, 2.4, 0.2)),
        move(0.42, "smooth", seen=0, lean=-8, nod=6, move=(0, 1.6, -1.6), hand_r=(12.0, 4.6, 3.0), hand_l=(-12.0, 4.6, 3.0)),
        move(0.07, "in", seen=0, lean=2, nod=0, move=(0, 0.4, -4.0), hand_r=(8.0, 6.0, 1.0), blade=(0.0, 0.90, 0.40), hand_l=(-8.0, 6.0, 1.0), blade_l=(0.0, 0.90, 0.40)),
        move(0.08, "line", seen=1, lean=22, nod=-6, move=(0, -1.6, -6.0), foot_r=(3.8, -7.4, 0, -50), hand_r=(-3.0, 5.0, -2.0), blade=(-0.86, 0.30, -0.40), hand_l=(3.0, 5.8, 0.0), blade_l=(0.86, 0.30, -0.40)),
        move(0.08, "out", seen=1, lean=25),
        move(0.30, "smooth", lean=22), rest(0.46)]),
}

BASES = [("daggers", STYLE)]
GRIPS = {STYLE + "/stance": dict(hand=[0.44, -0.46, -0.84], blade=[0.36, 0.72, -0.56], edge=[-0.6, 0.2, -0.7], elbow=[0.74, -0.98, -0.20],
    left=dict(hand=[-0.46, -0.40, -0.90], blade=[-0.62, 0.66, -0.42], edge=[-0.2, -0.9, -0.3], elbow=[-0.70, -1.00, -0.20]))}
HOLDS = {STYLE + "/heavy": 2, STYLE + "/martial": 1, STYLE + "/secret": 2}
CUTS = {STYLE + "/martial": (0.10, 0.15)}
SWINGS = {STYLE + "/strike_4": [{"from": 0.10, "to": 0.33, "fists": "rl"}], STYLE + "/heavy": [{"from": 0.88, "to": 1.02, "fists": "rl"}]}
SHOCKS = {STYLE + "/heavy": [dict(at=0.46, kind="blade_lotus", size=6.5, delay=0.55)]}
FISTS = {f"{STYLE}/{name}": hands for name, hands in dict(strike_1="r", strike_2="l", strike_3="r", strike_4="rl", strike_5="rl", strike_6="rl", heavy="rl", martial="r", secret="rl").items()}
# what only throws has no edge to turn
PIERCES = {f"{STYLE}/{name}" for name in ("strike_3", "strike_6", "heavy", "martial", "secret")}
