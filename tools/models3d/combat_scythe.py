"""
The scythe, and the harvest, a style of it. It is all in its blade, that sticks out of the end of a long shaft: `edge` tells here where its
point goes, always, and the point leads the way of every blow. The arcs go far beyond the body, that turns with them and folds over the
shaft: the weapon drags the person, not the other way round. Told as in combat_anims.py. What is not told here comes from the weapon in
BASES: see combat_inherit.py.
"""
import math

from combat_moments import borrow, move, rest

PLAIN = "scythe"
STYLE = "scythe/harvest"


def reap(angle, rise=0.0):
    """The shaft towards `angle` degrees to the right of ahead, its end that much higher; the point goes to the left."""
    a, flat = math.radians(angle), math.sqrt(1 - rise * rise)
    return dict(blade=(math.sin(a) * flat, math.cos(a) * flat, rise), edge=(-math.cos(a), math.sin(a), 0.0))


def back(angle, rise=0.0):
    """The same, the point to the right."""
    told = reap(angle, rise)
    return {**told, "edge": tuple(-x for x in told["edge"])}


def fall(rise, aside=0.0):
    """The shaft straight ahead, its end that much higher, below 1 in front and above it behind the head; the point falls ahead then down."""
    a = math.pi / 2 * rise
    return dict(blade=(aside, math.cos(a), math.sin(a)), edge=(0.0, math.sin(a), -math.cos(a)))


# low and wide, the chest to the right, the blade along the grass: about to reap
STANCE = dict(turn=-72, lean=12, side=3, nod=0, move=(0.4, -1.2, -3.4), hand_r=(4.8, 1.4, -6.6), **reap(50, -0.22), hand_l=(-4.6, 6.4, -4.4),
    both=1.0, along=11.0, apart=8.0, seen=0.0, exact="free", foot_r=(4.2, -4.4, 0, -65), foot_l=(-3.0, 4.6, 0, -5))
# the shaft across the body, a hand at each side, the blade above the shoulder, its point behind them
BAR = dict(turn=-12, lean=4, side=0, move=(0, -1.0, -2.6), hand_r=(4.8, 5.0, -6.0), blade=(-0.50, 0.14, 0.85), edge=(-0.85, -0.10, -0.50), apart=11.0, along=11.0)

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(1.0, lean=14, move=(0.4, -1.0, -3.8), **reap(52, -0.23)), rest(1.0)]),
    # 1 the great reap: from far behind the right shoulder to far behind the left one, with a step
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.17, "smooth", seen=5, turn=-92, lean=16, side=5, move=(1.2, -2.0, -4.0), hand_r=(2.2, 1.6, -5.6), **reap(118, -0.05), apart=7.0, foot_r=(4.4, -4.4, 0, -80), foot_l=(-2.8, 3.8, 0, -10)),
        move(0.07, "in", turn=-24, lean=22, side=0, move=(0, 2.0, -4.6), hand_r=(2.4, 4.6, -4.8), **reap(18, -0.10), apart=6.0, foot_r=(3.6, 3.0, 1.4, -30)),
        move(0.07, "line", turn=56, lean=26, side=-7, move=(-0.8, 4.4, -5.2), hand_r=(3.0, 3.8, -4.2), **reap(-86, -0.10), foot_r=(3.4, 8.4, 0, 0), foot_l=(-3.6, -3.0, 0, 40)),
        move(0.10, "out", turn=76, lean=28, side=-9, move=(-1.2, 4.6, -5.6), **reap(-122, -0.06)),
        move(0.20, "smooth", turn=78), rest(0.40)]),
    # 2 the point is turned round behind them, and it goes back up through everything: the legs throw the shaft to the sky
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.14, "smooth", seen=6, turn=72, lean=30, side=-6, move=(-0.8, 4.2, -6.4), hand_r=(2.6, 3.6, -5.2), **back(-98, -0.30), apart=6.0),
        move(0.07, "in", seen=3, turn=6, lean=14, side=0, move=(0, 4.6, -3.6), hand_r=(2.4, 5.0, -3.6), blade=(-0.10, 0.99, 0.02), edge=(0.86, 0.08, 0.50), foot_l=(-3.0, 4.0, 1.6, 10)),
        move(0.07, "line", seen=-1, turn=-56, lean=-6, side=5, move=(0.8, 4.8, -1.4), hand_r=(3.0, 3.6, -0.4), blade=(0.62, 0.50, 0.60), edge=(0.70, -0.70, -0.14), foot_l=(-2.8, 9.4, 0, 0), foot_r=(3.8, 3.0, 0, -45)),
        move(0.10, "out", turn=-70, lean=-9, blade=(0.78, 0.18, 0.60), edge=(0.20, -0.96, 0.02)),
        move(0.18, "smooth", lean=-8), rest(0.40)]),
    # 3 from up there down to the other foot, all the weight on the front knee
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.14, "smooth", seen=2, turn=-74, lean=-10, side=8, move=(1.0, 3.0, -1.6), hand_r=(2.6, 3.0, -0.2), blade=(0.70, 0.00, 0.71), edge=(0.0, 0.98, 0.10), apart=6.0),
        move(0.07, "in", seen=4, turn=-14, lean=16, side=0, move=(0, 5.0, -3.4), hand_r=(2.2, 5.0, -2.4), blade=(0.24, 0.92, 0.30), edge=(-0.80, 0.36, -0.48), foot_r=(3.6, 6.0, 1.6, -20)),
        move(0.07, "line", seen=5, turn=48, lean=32, side=-9, move=(-0.8, 6.4, -6.4), hand_r=(2.4, 3.8, -4.4), blade=(-0.80, 0.55, -0.12), edge=(-0.50, -0.80, -0.30), foot_r=(3.4, 11.6, 0, 0), foot_l=(-3.6, 0.0, 0, 40)),
        move(0.10, "out", turn=64, lean=35, move=(-1.0, 6.6, -6.8), **reap(-112, -0.12)),
        move(0.20, "smooth", turn=65), rest(0.42)]),
    # 4 over the head, and the point goes into the ground: they are left folded over the shaft
    PLAIN + "/strike_4": (PLAIN + "/strike_3", False, [
        move(0.17, "smooth", seen=-3, turn=-14, lean=-16, side=0, move=(0, 3.4, -0.6), hand_r=(1.4, 3.4, 2.6), **fall(1.36, 0.10), apart=5.0, foot_l=(-2.8, 6.0, 4.0, 0), foot_r=(3.6, 3.0, 0, -35)),
        move(0.08, "smooth", lean=-19, move=(0, 3.2, 0.0), foot_l=(-2.6, 7.4, 6.0, 0)),
        move(0.07, "in", seen=2, turn=-10, lean=16, move=(0, 6.4, -2.6), hand_r=(1.2, 5.0, -0.8), **fall(0.62), foot_l=(-3.0, 12.4, 1.4, 0)),
        move(0.06, "line", seen=2, turn=-8, lean=40, move=(0, 8.4, -6.6), hand_r=(0.8, 3.8, -4.4), **fall(0.24), apart=6.0, foot_l=(-3.2, 14.6, 0, 0), foot_r=(3.8, 0.6, 0, -40)),
        move(0.10, "out", lean=45, move=(0, 8.8, -7.4), **fall(0.22)),
        move(0.26, "smooth", lean=44), rest(0.48)]),
    # it gathers behind them, the back turned, then one step as long as a body and the widest reap of all
    PLAIN + "/heavy": (STANCE, False, [
        move(0.38, "smooth", seen=11, turn=-104, lean=20, side=6, move=(1.4, -3.4, -6.2), hand_r=(2.0, 1.8, -5.4), **reap(140, -0.02), apart=6.0, foot_r=(4.6, -5.6, 0, -90), foot_l=(-2.6, 3.4, 0, -20)),
        move(0.10, "smooth", turn=-107, lean=22, move=(1.4, -3.8, -6.8)),
        move(0.08, "in", seen=6, turn=-20, lean=26, side=0, move=(0, 4.6, -5.4), hand_r=(2.4, 4.8, -4.2), **reap(14, -0.06), foot_r=(3.6, 6.0, 1.8, -20)),
        move(0.07, "line", seen=9, turn=70, lean=34, side=-10, move=(-1.0, 8.4, -7.0), hand_r=(3.0, 3.8, -4.0), **reap(-100, -0.10), foot_r=(3.6, 13.6, 0, 5), foot_l=(-4.2, -2.0, 0, 55)),
        move(0.10, "out", turn=92, lean=37, side=-12, move=(-1.4, 8.6, -7.6), **reap(-136, -0.06)),
        move(0.22, "smooth", turn=94), rest(0.50)]),
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **BAR), move(0.40, "smooth", move=(0, -1.1, -2.9))]),
    # the head of the weapon beats the blow away to the left, then the wood does to the right
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=6, lean=8, move=(-0.3, 0.2, -2.8), hand_r=(4.2, 5.2, -5.4), blade=(-0.66, 0.34, 0.67), edge=(-0.70, -0.55, -0.42)),
        move(0.05, "line", turn=22, lean=11, move=(-0.6, 0.6, -3.2), hand_r=(4.0, 5.0, -5.2), blade=(-0.84, 0.28, 0.46), edge=(-0.45, -0.75, -0.40)),
        move(0.14, "out", turn=26, blade=(-0.88, 0.18, 0.43)), rest(0.28)]),
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-26, lean=5, move=(0.3, 0.2, -2.6), hand_r=(4.2, 4.8, -5.2), blade=(-0.10, 0.42, 0.90), edge=(-0.90, 0.30, -0.20)),
        move(0.05, "line", turn=-42, lean=4, move=(0.7, 0.4, -2.8), hand_r=(3.6, 4.6, -4.8), blade=(0.34, 0.40, 0.85), edge=(-0.60, 0.75, -0.10)),
        move(0.14, "out", turn=-46, blade=(0.44, 0.36, 0.82)), rest(0.28)]),
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-8, lean=-4, move=(0.1, -2.8, -3.2), hand_r=(4.6, 3.6, -5.4), foot_r=(4.0, -6.0, 0, -50)),
        move(0.09, "out", lean=-6, move=(0.1, -3.0, -3.4)),
        move(0.18, "smooth", **BAR, foot_r=(4.2, -4.4, 0, -65)),
        move(0.10, "smooth", move=(0, -1.1, -2.9))]),
    # the shaft drives the weapon aside, and the point is already coming down on the same turn of the hips
    PLAIN + "/counter": (PLAIN + "/guard", False, [
        move(0.08, "smooth", seen=2, turn=-58, lean=-4, side=5, move=(0.8, -0.8, -2.8), hand_r=(3.0, 3.6, -0.6), blade=(0.46, -0.10, 0.88), edge=(-0.30, 0.90, 0.28), apart=6.0, along=11.0),
        move(0.06, "in", seen=3, turn=-10, lean=20, side=0, move=(0, 4.4, -4.4), hand_r=(2.2, 5.0, -2.6), blade=(0.12, 0.90, 0.42), edge=(-0.66, 0.36, -0.66), foot_l=(-3.0, 10.0, 0.8, 0)),
        move(0.05, "line", seen=4, turn=34, lean=36, side=-7, move=(-0.6, 6.8, -7.0), hand_r=(2.2, 3.8, -4.6), blade=(-0.56, 0.81, 0.16), edge=(-0.52, -0.50, -0.70), foot_l=(-3.2, 12.6, 0, 5), foot_r=(3.8, -3.0, 0, -35)),
        move(0.09, "out", seen=4, turn=44, lean=39, move=(-0.7, 7.0, -7.4), blade=(-0.76, 0.62, 0.12), edge=(-0.40, -0.70, -0.60)),
        move(0.22, "smooth", seen=4, lean=38), rest(0.42)]),
    # no strength left: the scythe planted as a stick, the blade above the bent back
    PLAIN + "/broken": (STANCE, False, [
        move(0.14, "out", turn=-10, lean=-10, nod=8, move=(0.4, -2.0, -1.6), hand_r=(5.6, 4.4, -5.6), blade=(0.22, 0.26, 0.94), edge=(-0.95, 0.10, 0.20), apart=6.0, along=5.0, foot_r=(4.0, -5.0, 0, -45)),
        move(0.26, "smooth", turn=-16, lean=28, nod=-18, move=(0, -0.8, -4.6), hand_r=(4.4, 7.0, -4.0), blade=(-0.06, 0.12, 0.99), edge=(-0.98, 0.10, -0.06), along=4.0),
        *[move(0.40, "smooth", lean=lean, move=(0, -0.8, z)) for lean, z in ((24, -4.2), (28, -4.6)) * 4]]),
    # someone is broken: over the head and into them, a long silence folded on the shaft, and torn out with the whole back
    PLAIN + "/execution": (STANCE, False, [
        move(0.18, "smooth", seen=-3, turn=-22, lean=-16, side=0, move=(0.2, -2.0, -0.8), hand_r=(1.6, 3.2, 2.4), **fall(1.34, 0.10), apart=5.0, foot_l=(-2.8, 4.4, 2.6, 0)),
        move(0.07, "in", seen=1, turn=-12, lean=10, move=(0, 1.8, -2.6), hand_r=(1.4, 5.0, 0.2), **fall(0.66), foot_l=(-3.0, 7.4, 0.8, 0)),
        move(0.05, "line", seen=2, turn=-8, lean=30, move=(0, 3.8, -5.2), hand_r=(1.0, 4.4, -2.6), **fall(0.26), apart=6.0, foot_l=(-3.2, 9.6, 0, 0), foot_r=(3.8, -4.6, 0, -45)),
        move(0.42, "smooth", lean=36, move=(0, 4.4, -6.4), **fall(0.20)),
        move(0.14, "in", seen=1, turn=-44, lean=2, side=6, move=(0.8, -2.6, -3.0), hand_r=(4.0, 2.4, -5.0), blade=(0.20, 0.88, 0.43), edge=(0.10, 0.42, -0.90), apart=8.0, foot_l=(-3.0, 4.2, 0, 0)),
        move(0.12, "out", turn=-70, lean=10, move=(1.0, -2.8, -4.0), hand_r=(3.4, 2.4, -5.6), blade=(0.90, 0.34, -0.10), edge=(-0.30, 0.92, 0.25)),
        move(0.32, "smooth", lean=9), rest(0.40)]),
    # under them and up through the chin, the point first: they leave the ground hanging from it
    PLAIN + "/ender_rise": (STANCE, False, [
        move(0.28, "smooth", seen=12, turn=-84, lean=30, side=8, move=(1.2, -2.4, -7.0), hand_r=(2.6, 1.6, -5.8), blade=(0.84, -0.50, -0.16), edge=(0.40, 0.80, -0.36), apart=6.0),
        move(0.08, "smooth", lean=32, move=(1.2, -2.8, -7.6)),
        move(0.07, "in", seen=4, turn=-18, lean=18, side=0, move=(0, 4.2, -5.0), hand_r=(2.4, 5.0, -4.6), blade=(0.16, 0.97, -0.18), edge=(-0.30, 0.22, 0.93), foot_r=(3.6, 3.0, 1.4, -30)),
        move(0.06, "line", seen=-2, turn=16, lean=-14, move=(0, 6.4, 1.4), hand_r=(1.8, 4.6, 1.6), blade=(-0.14, 0.34, 0.93), edge=(-0.10, -0.94, 0.33), foot_r=(3.0, 8.0, 1.0, 0), foot_l=(-2.8, 4.0, 0, 20)),
        move(0.09, "out", lean=-19, hand_r=(1.8, 3.6, 2.4), blade=(-0.14, -0.20, 0.97), edge=(-0.10, -0.97, -0.20)),
        move(0.18, "smooth", lean=-18), rest(0.44)]),
    # the back of the blade and the wood, all across, with the shoulder behind them
    PLAIN + "/ender_repel": (STANCE, False, [
        move(0.28, "smooth", seen=2, turn=-36, lean=-5, side=0, move=(0, -3.0, -4.0), hand_r=(5.0, 3.0, -4.0), blade=(-0.86, 0.10, 0.50), edge=(0.40, -0.40, 0.82), apart=11.0, along=11.0, foot_l=(-3.0, 3.6, 0, 0), foot_r=(4.0, -5.4, 0, -60)),
        move(0.08, "smooth", lean=-6, move=(0, -3.4, -4.4)),
        move(0.06, "in", seen=3, turn=-18, lean=18, move=(0, 4.4, -4.4), hand_r=(5.0, 5.2, -2.8), blade=(-0.94, 0.10, 0.32), foot_l=(-3.2, 10.0, 1.0, 0)),
        move(0.05, "line", seen=4, turn=-6, lean=28, move=(0, 7.8, -5.6), hand_r=(5.0, 6.4, -1.4), blade=(-0.97, 0.06, 0.22), foot_l=(-3.4, 13.0, 0, 0), foot_r=(4.0, -3.6, 0, -40)),
        move(0.09, "out", seen=4, lean=31, move=(0, 8.2, -6.4)),
        move(0.22, "smooth", seen=4, lean=30), rest(0.46)]),
    # from behind one heel round to behind the other: the feet stay, the hips open all the way
    PLAIN + "/ender_sweep": (STANCE, False, [
        move(0.28, "smooth", seen=12, turn=-112, lean=26, side=6, move=(1.4, -0.6, -6.6), hand_r=(1.8, 2.4, -5.0), **reap(150, -0.10), apart=6.0, foot_r=(5.2, -3.4, 0, -90), foot_l=(-3.6, 4.4, 0, -30)),
        move(0.08, "smooth", seen=12, turn=-115, lean=28, move=(1.4, -0.8, -7.2)),
        move(0.10, "in", seen=6, turn=-10, lean=30, side=0, move=(0, 2.0, -7.0), hand_r=(2.4, 4.8, -4.4), **reap(6, -0.14), foot_r=(5.0, -2.6, 0, -40), foot_l=(-4.6, 5.0, 0, 0)),
        move(0.09, "line", seen=10, turn=88, lean=32, side=-10, move=(-1.2, 1.0, -7.4), hand_r=(3.2, 3.6, -4.2), **reap(-128, -0.12), foot_r=(4.6, 1.4, 0, 10), foot_l=(-5.0, 1.0, 0, 70)),
        move(0.10, "out", seen=12, turn=108, lean=33, **reap(-150, -0.10)),
        move(0.20, "smooth", seen=12, turn=109), rest(0.48)]),
}

UP = dict(foot_r=(2.6, -2.0, 4.0, -20), foot_l=(-2.2, 4.0, 7.0, 0))
ANIMS |= {
    PLAIN + "/air_1": (STANCE, False, [
        move(0.10, "smooth", turn=-84, lean=4, side=5, move=(0.8, 0, 1.0), hand_r=(2.2, 2.2, -3.6), **reap(112, 0.24), apart=6.0, **UP),
        move(0.06, "in", turn=-20, lean=16, side=0, move=(0, 2.4, 0.6), hand_r=(2.2, 5.0, -3.2), **reap(10, 0.05)),
        move(0.05, "line", turn=54, lean=24, side=-8, move=(0, 3.4, 0), hand_r=(2.8, 4.0, -3.6), **reap(-92, -0.18)),
        move(0.07, "out", turn=70, lean=25, **reap(-120, -0.18)),
        move(0.18, "smooth", lean=23), rest(0.34)]),
    PLAIN + "/air_2": (PLAIN + "/air_1", False, [
        move(0.11, "smooth", turn=62, lean=22, side=-5, move=(0, 2.4, 0.6), hand_r=(2.6, 4.0, -4.4), **back(-88, -0.36), **UP),
        move(0.07, "in", turn=0, lean=10, side=0, move=(0, 2.8, 1.2), hand_r=(2.4, 5.0, -2.8), blade=(-0.04, 0.99, 0.08), edge=(0.70, 0.0, 0.70)),
        move(0.06, "line", turn=-54, lean=-6, side=6, move=(0.6, 3.0, 1.8), hand_r=(3.0, 3.6, 0.8), blade=(0.70, 0.12, 0.70), edge=(0.40, -0.88, -0.26)),
        move(0.07, "out", turn=-66, lean=-9, blade=(0.70, -0.24, 0.67), edge=(0.0, -0.95, -0.32)),
        move(0.18, "smooth", lean=-8), rest(0.36)]),
    PLAIN + "/air_slam": (STANCE, False, [
        move(0.14, "smooth", seen=-3, turn=-12, lean=-20, side=0, move=(0, -1.0, 2.0), hand_r=(1.4, 3.2, 2.6), **fall(1.40, 0.08), apart=5.0, foot_r=(2.8, -5.0, 5.0, -20), foot_l=(-2.6, -3.0, 6.0, 0)),
        move(0.05, "smooth", lean=-23),
        move(0.06, "in", seen=2, turn=-10, lean=16, move=(0, 3.0, 1.0), hand_r=(1.2, 5.0, -0.8), **fall(0.62), foot_l=(-2.8, 7.0, 3.0, 0), foot_r=(3.6, -1.0, 2.4, -30)),
        move(0.05, "line", seen=2, turn=-8, lean=38, move=(0, 4.8, -4.0), hand_r=(0.8, 3.8, -4.4), **fall(0.24), apart=6.0, foot_l=(-3.0, 9.0, 0.6, 0), foot_r=(3.6, -3.0, 0.6, -35)),
        move(0.10, "out", seen=3, lean=44, move=(0, 5.2, -7.0), **fall(0.22), foot_l=(-3.0, 9.4, 0, 0), foot_r=(3.6, -3.2, 0, -35)),
        move(0.28, "smooth", seen=3, lean=43), rest(0.46)]),
    # the scythe stands before them, the upper hand climbs to the blade, then it falls back to their side
    PLAIN + "/rouse": (STANCE, False, [
        move(0.14, "in", turn=-10, lean=12, move=(0, 0, -5.4), hand_r=(5.0, 5.4, -3.0), blade=(-0.20, 0.30, 0.93), edge=(-0.95, 0.10, -0.20), apart=6.0, along=5.0, foot_l=(-4.6, 4.0, 0, 20), foot_r=(5.0, -3.6, 0, -40)),
        move(0.26, "smooth", turn=0, lean=0, nod=-4, move=(0, 0, -3.4), hand_r=(4.6, 6.4, -4.2), blade=(-0.24, 0.12, 0.96), edge=(-0.96, 0.05, -0.24), apart=4.0),
        move(0.62, "smooth", turn=-4, lean=-3, hand_r=(4.6, 6.4, -4.0), apart=13.0),
        move(0.10, "in", turn=-40, lean=16, nod=0, move=(0, 1.0, -5.4), hand_r=(3.0, 4.4, -4.6), **reap(20, 0.05), apart=7.0, along=11.0),
        move(0.08, "out", turn=-80, lean=22, move=(0.6, 0.6, -6.2), hand_r=(2.6, 2.6, -5.2), blade=(0.96, 0.0, -0.18), edge=(0.0, 1.0, 0.0)),
        move(0.16, "smooth", lean=21), rest(0.30)]),
}

# the harvest: a knee near the ground, the blade in the grass far to the right
LOW = dict(STANCE, turn=-84, lean=20, side=5, move=(0.8, -1.8, -6.0), hand_r=(4.4, 1.6, -5.6), **reap(64, -0.14), foot_r=(5.0, -5.4, 0, -80), foot_l=(-3.6, 5.6, 0, -5))

ANIMS |= {
    STYLE + "/stance": (LOW, True, [move(1.0, lean=22, move=(0.8, -1.6, -6.4), **reap(67, -0.13)), rest(1.0)]),
    # 1 the grass: a knee on the ground, the blade a hand above it, from one side of the world to the other
    STYLE + "/strike_1": (LOW, False, [
        move(0.18, "smooth", seen=7, turn=-100, lean=26, side=6, move=(1.2, -2.0, -7.4), hand_r=(2.0, 2.0, -5.0), **reap(126, -0.08), apart=6.0),
        move(0.07, "in", seen=5, turn=-20, lean=32, side=0, move=(0, 3.0, -8.2), hand_r=(2.4, 4.8, -4.2), **reap(14, -0.10), foot_l=(-3.8, 8.4, 0, 0)),
        move(0.07, "line", seen=8, turn=66, lean=36, side=-9, move=(-1.0, 5.0, -9.0), hand_r=(3.0, 3.8, -3.8), **reap(-98, -0.10), foot_l=(-4.0, 9.6, 0, 10), foot_r=(4.6, -5.0, 0, -30)),
        move(0.10, "out", seen=10, turn=86, lean=38, side=-11, move=(-1.4, 5.2, -9.4), **reap(-130, -0.07)),
        move(0.20, "smooth", turn=88), rest(0.40)]),
    # 2 the point turns over in the grass, hooks, and the legs lift it all to the sky
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.15, "smooth", seen=8, turn=80, lean=34, side=-8, move=(-1.0, 4.8, -8.8), hand_r=(2.6, 3.6, -4.6), **back(-108, -0.22), apart=6.0),
        move(0.07, "in", seen=4, turn=10, lean=18, side=0, move=(0, 5.0, -5.2), hand_r=(2.4, 5.0, -3.6), blade=(-0.14, 0.99, -0.04), edge=(0.70, 0.12, 0.70), foot_r=(3.8, 4.0, 1.4, -20)),
        move(0.07, "line", seen=-1, turn=-50, lean=-12, side=6, move=(0.8, 5.6, 1.2), hand_r=(3.0, 3.8, 0.4), blade=(0.50, 0.52, 0.69), edge=(0.60, -0.76, 0.14), foot_r=(3.6, 7.6, 0, -20), foot_l=(-3.0, 8.0, 0.8, 0)),
        move(0.10, "out", turn=-66, lean=-16, move=(0.9, 5.4, 1.6), blade=(0.66, 0.20, 0.72), edge=(0.24, -0.96, 0.05)),
        move(0.18, "smooth", lean=-15), rest(0.40)]),
    # 3 the shaft goes out past them, the crescent closes behind their back, and all the weight falls back with it
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.20, "smooth", seen=4, turn=8, lean=30, side=0, move=(0, 7.4, -4.4), hand_r=(4.2, 5.0, -3.6), blade=(0.18, 0.98, 0.02), edge=(-0.98, 0.18, -0.10), apart=7.0, foot_l=(-3.2, 12.6, 0, 0), foot_r=(3.8, 0.0, 0, -35)),
        move(0.06, "smooth", lean=32, blade=(0.10, 0.99, 0.0)),
        move(0.07, "in", seen=6, turn=-46, lean=8, side=4, move=(0.6, 0.6, -5.4), hand_r=(4.4, 2.8, -4.6), blade=(0.12, 0.99, -0.04), foot_l=(-3.2, 9.0, 0.6, 0), foot_r=(4.2, -4.6, 0.6, -55)),
        move(0.07, "line", seen=7, turn=-88, lean=-4, side=8, move=(1.4, -5.6, -7.4), hand_r=(5.2, -1.4, -5.6), blade=(0.22, 0.97, -0.10), edge=(-0.97, 0.22, 0.0), foot_l=(-3.2, 6.0, 0, 0), foot_r=(4.8, -10.6, 0, -75)),
        move(0.09, "out", turn=-96, lean=-6, move=(1.6, -6.4, -8.0)),
        move(0.20, "smooth", lean=-5), rest(0.40)]),
    # 4 they are near now: over the head and into the ground, the longest step, folded in two over the shaft
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.20, "smooth", seen=-3, turn=-14, lean=-20, side=0, move=(0, -1.0, 2.0), hand_r=(1.4, 3.2, 2.8), **fall(1.42, 0.10), apart=5.0, foot_l=(-2.8, 5.0, 6.0, 0), foot_r=(3.6, -4.0, 0, -35)),
        move(0.08, "smooth", lean=-23, move=(0, -1.0, 2.8), foot_l=(-2.6, 6.4, 8.0, 0)),
        move(0.07, "in", seen=2, turn=-10, lean=18, move=(0, 5.4, -1.6), hand_r=(1.2, 5.0, -0.8), **fall(0.62), foot_l=(-3.0, 13.0, 1.8, 0)),
        move(0.06, "line", seen=2, turn=-8, lean=44, move=(0, 9.0, -7.6), hand_r=(0.8, 3.8, -4.0), **fall(0.26), apart=6.0, foot_l=(-3.4, 16.4, 0, 0), foot_r=(4.0, -1.0, 0, -45)),
        move(0.10, "out", lean=50, move=(0, 9.4, -8.6), **fall(0.23)),
        move(0.30, "smooth", lean=49), rest(0.50)]),
    # the only turn on oneself: once around, near the ground, everything that stands is in it
    STYLE + "/heavy": (LOW, False, [
        move(0.34, "smooth", seen=9, turn=-108, lean=26, side=6, move=(1.4, -2.0, -8.4), hand_r=(2.0, 2.0, -5.0), **reap(136, -0.05), apart=6.0, foot_r=(4.8, -5.6, 0, -95), foot_l=(-3.0, 4.0, 0, -30)),
        move(0.09, "smooth", turn=-111, lean=28, move=(1.4, -2.2, -9.0)),
        move(0.11, "in", seen=6, spin=100, turn=-60, lean=30, side=0, move=(0, 2.0, -8.4), hand_r=(2.4, 4.0, -4.4), **reap(84, -0.08), foot_r=(3.6, 2.0, 0.8, -40), foot_l=(-3.0, 2.0, 0, 0)),
        move(0.10, "line", seen=6, spin=250, turn=-20, lean=32, move=(0, 3.0, -8.6), hand_r=(2.4, 4.6, -4.4), **reap(30, -0.08), foot_r=(3.8, 4.0, 0, -10), foot_l=(-3.4, 0.0, 0.8, 20)),
        move(0.10, "line", seen=8, spin=360, turn=60, lean=36, side=-9, move=(-1.0, 4.4, -9.0), hand_r=(3.0, 3.8, -3.8), **reap(-84, -0.08), foot_r=(4.4, 7.6, 0, 5), foot_l=(-4.4, -3.6, 0, 55)),
        move(0.10, "out", seen=10, turn=82, lean=38, side=-11, **reap(-120, -0.06)),
        move(0.22, "smooth", turn=92), rest(0.50)]),
    # V: the scythe leaves the hand as a wheel, the arm stays stretched for it, its weight comes back with it, and up it goes
    STYLE + "/martial": (LOW, False, [
        move(0.24, "smooth", seen=5, turn=-104, lean=14, side=8, move=(1.4, -4.0, -6.6), hand_r=(3.4, 0.6, -3.0), blade=(0.40, -0.72, 0.56), edge=(-0.60, 0.34, 0.72), apart=6.0, foot_r=(4.8, -6.0, 0, -85), foot_l=(-3.0, 5.0, 0, 0)),
        move(0.06, "in", seen=1, turn=-20, lean=22, side=0, move=(0, 3.0, -5.0), hand_r=(5.6, 6.4, 2.4), blade=(0.0, 0.30, 0.95), edge=(0.0, 0.95, -0.30), foot_l=(-3.2, 10.4, 0.8, 0)),
        move(0.06, "line", seen=2, turn=46, lean=34, side=-4, move=(0, 7.0, -6.8), hand_r=(8.4, 7.6, 0.4), **fall(0.10), both=0.0, hand_l=(-10.0, -3.4, 1.0), foot_l=(-3.4, 13.0, 0, 0), foot_r=(4.0, -3.4, 0, -40)),
        move(0.12, "out", turn=54, lean=36, move=(0, 7.4, -7.4)),
        move(0.42, "smooth", seen=1, turn=40, lean=24, move=(0, 5.0, -5.6), hand_r=(8.0, 8.0, 1.6), **fall(0.35), hand_l=(-9.4, -2.0, -2.0)),
        move(0.12, "out", seen=2, turn=-46, lean=4, side=6, move=(0.8, 0.0, -4.6), hand_r=(8.6, 2.6, -0.6), blade=(0.55, 0.30, 0.78), edge=(0.10, -0.95, 0.30), hand_l=(-6.0, 6.0, -2.0), foot_l=(-3.2, 9.0, 0, 0), foot_r=(4.4, -4.4, 0, -60)),
        move(0.18, "smooth", seen=-3, turn=-16, lean=-18, side=0, move=(0, 1.0, 9.0), hand_r=(1.4, 3.2, 2.8), **fall(1.42, 0.08), both=1.0, apart=5.0, foot_l=(-2.6, 5.0, 14.0, 0), foot_r=(3.4, -5.0, 9.0, -20)),
        move(0.08, "smooth", lean=-22, move=(0, 1.6, 10.4), foot_l=(-2.6, 6.0, 15.6, 0), foot_r=(3.4, -5.0, 11.0, -20)),
        move(0.08, "in", seen=2, turn=-10, lean=18, move=(0, 5.0, 3.0), hand_r=(1.2, 5.0, -0.8), **fall(0.62), foot_l=(-3.0, 11.0, 5.0, 0), foot_r=(3.8, -2.0, 4.0, -35)),
        move(0.07, "line", seen=2, turn=-8, lean=46, move=(0, 7.4, -7.8), hand_r=(0.8, 3.8, -4.0), **fall(0.26), apart=6.0, foot_l=(-3.4, 14.4, 0, 0), foot_r=(4.0, -2.4, 0, -45)),
        move(0.10, "out", lean=51, move=(0, 7.8, -8.8), **fall(0.23)),
        move(0.32, "smooth", lean=50), rest(0.50)]),
    # V held: the blade goes up to call the moon, then sinks behind the back while the field bends to them; one reap, and silence
    STYLE + "/secret": (LOW, False, [
        move(0.22, "smooth", seen=-1, turn=-20, lean=-4, side=0, nod=-8, move=(0.2, 0.0, -1.0), hand_r=(4.4, 5.6, 0.6), blade=(-0.06, 0.02, 1.0), edge=(-0.98, 0.18, -0.06), apart=7.0, foot_r=(4.4, -3.4, 0, -55), foot_l=(-3.6, 4.0, 0, 0)),
        move(0.14, "out", lean=-9, nod=-12, move=(0.2, -0.4, 0.0), hand_r=(4.2, 5.4, 2.6)),
        move(0.34, "smooth", lean=-10),
        move(0.40, "smooth", seen=8, turn=-108, lean=28, side=7, nod=0, move=(1.6, -4.0, -9.4), hand_r=(2.0, 1.8, -4.6), **reap(140, 0.10), apart=6.0, foot_r=(5.4, -7.0, 0, -95), foot_l=(-3.6, 5.4, 0, -20)),
        move(0.65, "smooth", turn=-113, lean=31, move=(1.8, -4.6, -10.0), **reap(146, 0.12)),
        move(0.08, "in", seen=6, turn=-20, lean=32, side=0, move=(0, 3.6, -8.4), hand_r=(2.4, 4.8, -3.8), **reap(12, -0.04), foot_r=(4.0, 5.0, 1.6, -20)),
        move(0.07, "line", seen=8, turn=76, lean=36, side=-11, move=(-1.2, 8.2, -9.2), hand_r=(3.0, 3.8, -3.6), **reap(-106, -0.08), foot_r=(4.0, 13.4, 0, 5), foot_l=(-4.8, -4.0, 0, 60)),
        move(0.12, "out", seen=11, turn=98, lean=39, side=-13, move=(-1.6, 8.4, -9.8), **reap(-142, -0.03)),
        move(0.55, "smooth", turn=100), rest(0.55)]),
}

# from which style another one takes what it does not tell, in this order
BASES = [("spear", PLAIN), (PLAIN, STYLE)]
# what goes with the movements, by their full names: see combat_anims.py
HOLDS = {PLAIN + "/heavy": 2, STYLE + "/heavy": 2, STYLE + "/martial": 1, STYLE + "/secret": 5, **{f"{PLAIN}/{name}": 2 for name in ("ender_rise", "ender_repel", "ender_sweep")}}
STOMPS = {PLAIN + "/rouse": [0.14]}
CUTS = {STYLE + "/heavy": (0.43, 0.74), STYLE + "/martial": (1.36, 1.51)}
SWINGS = {STYLE + "/martial": [{"from": 0.24, "to": 0.34}]}
FISTS, IMPACTS, SLASHES = {}, {}, {}
SHOCKS = {
    PLAIN + "/strike_4": [{"at": 0.38, "kind": "quake", "size": 1.3, "ahead": 2.6}],
    PLAIN + "/heavy": [{"at": 0.60, "kind": "crescent", "size": 3.6, "up": 0.7, "roll": 180, "arc": 200, "ahead": 0.2}],
    PLAIN + "/ender_rise": [{"at": 0.44, "kind": "crescent", "size": 2.8, "up": 1.4, "roll": 90, "ahead": 0.3}],
    PLAIN + "/ender_repel": [{"at": 0.46, "kind": "wave", "size": 1.5, "ahead": 1.0, "up": 1.1}],
    PLAIN + "/ender_sweep": [{"at": 0.44, "kind": "crescent", "size": 3.2, "up": 0.5, "roll": 180, "arc": 350}],
    PLAIN + "/air_slam": [{"at": 0.30, "kind": "crescent", "size": 2.8, "up": 0.8, "roll": 270, "ahead": 0.4}],
    PLAIN + "/rouse": [{"at": 0.14, "kind": "quake", "size": 3.4, "ahead": 0.0}],
    STYLE + "/strike_4": [{"at": 0.42, "kind": "quake", "size": 1.8, "ahead": 2.8}],
    STYLE + "/heavy": [{"at": 0.60, "kind": "crescent", "size": 3.8, "up": 0.45, "roll": 180, "arc": 350}],
    STYLE + "/martial": [{"at": 1.51, "kind": "quake", "size": 2.6, "ahead": 2.8}],
    STYLE + "/secret": [{"at": 0.36, "kind": "moon", "size": 9.0, "ahead": 3.5}, {"at": 1.76, "kind": "harvest", "size": 9.0, "ahead": 3.5}],
}
# the shaft along the right side, the blade above, its point towards the enemy; on guard the wood goes across the view, the blade out of it
READY = dict(hand=[0.48, -0.62, -0.74], blade=[0.36, 0.54, -0.76], edge=[-0.9, 0.3, -0.2], elbow=[0.80, -0.75, 0.05], along=0.7, apart=0.45)
ACROSS = dict(hand=[0.42, -0.72, -0.98], blade=[-0.84, 0.54, 0.0], edge=[-0.54, -0.84, 0.0], elbow=[0.86, -0.80, -0.05], along=0.62, apart=0.66)
GRIPS = {PLAIN + "/stance": READY, PLAIN + "/guard": ACROSS, STYLE + "/guard": ACROSS,
         STYLE + "/stance": dict(READY, hand=[0.50, -0.64, -0.76], blade=[0.40, 0.42, -0.81])}
PIERCES = {PLAIN + "/ender_repel"}
