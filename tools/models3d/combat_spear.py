"""
The spear, and the roving dragon, a style of it: those of the shows and of the tales, not of the contests. Wide arcs, leaps, and the ground
that flies. The right hand, near the butt, is the engine: it waits at the hip and pushes. The left one
is a ring: it hardly moves while the shaft slides through it, from `apart` 12 to 4. Never while a pose is held. Told as in combat_anims.py.
"""
from combat_moments import borrow, move, rest

PLAIN = "spear"
DRAGON = "spear/dragon"

STANCE = dict(turn=-53, lean=6, side=0, nod=0, move=(0, -1.0, -2.2), hand_r=(5.2, 2.0, -6.7), blade=(-0.11, 0.98, 0.15), edge=None,
    hand_l=(-5.0, 6.4, -4.4), both=1.0, along=17.0, apart=7.0, seen=0.0, exact=False, foot_r=(3.4, -4.6, 0, -60), foot_l=(-2.4, 4.6, 0, 0))
# low, the point near the ground, the weight behind: about to leap
LOW = dict(STANCE, turn=-72, lean=16, side=6, move=(0.6, -1.6, -5.0), hand_r=(5.3, 3.1, -4.5), blade=(0.02, 0.95, -0.26), apart=6.0,
    foot_r=(3.6, -5.0, 0, -70), foot_l=(-2.2, 5.0, 0, 0))

BAR = dict(turn=-14, lean=3, move=(0, -0.8, -2.0), hand_r=(4.8, 4.6, -5.6), blade=(-0.52, 0.12, 0.82), apart=12.0, along=10.0)

ANIMS = {
    PLAIN + "/stance": (STANCE, True, [move(1.0, lean=7.5, move=(0, -0.8, -2.5), blade=(-0.11, 0.98, 0.17)), rest(1.0)]),
    # 1 the great sweep: coiled with the point far behind, all of it goes round with a step
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.17, "smooth", seen=6, turn=-82, lean=8, side=6, move=(1.0, -2.0, -3.4), hand_r=(1.4, 0.2, -5.6), blade=(0.86, -0.42, 0.05), apart=5.0, foot_r=(3.8, -4.4, 0, -70), foot_l=(-2.6, 3.4, 0, 0)),
        move(0.07, "in", turn=-25, lean=18, side=0, move=(0, 2.4, -4.2), hand_r=(1.8, 5.2, -4.2), blade=(-0.20, 0.98, 0.0), edge=(-1, 0, 0), apart=4.0, foot_r=(3.2, 3.6, 1.4, -30)),
        move(0.07, "line", turn=52, lean=24, side=-8, move=(-0.6, 4.6, -4.8), hand_r=(2.7, 4.2, -3.3), blade=(-0.95, 0.10, 0.08), edge=(-0.1, -0.95, 0), foot_r=(3.0, 8.0, 0, 0), foot_l=(-3.0, -2.6, 0, 35)),
        move(0.10, "out", turn=61, lean=25, edge=None),
        move(0.20, "smooth", turn=62, lean=24), rest(0.38)]),
    # 2 back the other way, from the ground to the sky: the legs throw the shaft up
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.13, "smooth", seen=7, turn=64, lean=24, side=-6, move=(-0.6, 4.4, -5.6), hand_r=(1.8, 3.6, -5.2), blade=(-0.82, 0.05, -0.42)),
        move(0.07, "in", seen=3, turn=8, lean=8, side=0, move=(0, 5.0, -2.6), hand_r=(2.0, 5.2, -3.2), blade=(-0.10, 0.98, 0.05), edge=(0.9, 0, 0.4), foot_l=(-2.8, 4.0, 1.6, 10)),
        move(0.07, "line", seen=-2, turn=-52, lean=-10, side=4, move=(0.6, 5.4, -0.4), hand_r=(3.4, 2.6, 0.4), blade=(0.62, 0.22, 0.75), edge=(0.6, -0.6, -0.4), foot_l=(-2.6, 9.0, 0, 0), foot_r=(3.2, 3.0, 0, -40)),
        move(0.09, "out", turn=-58, lean=-12, edge=None),
        move(0.16, "smooth", lean=-11), rest(0.40)]),
    # 3 carried on by its weight: the body turns once around itself, the spear as wide as it can be
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.13, "smooth", seen=5, spin=-70, turn=-36, lean=12, side=0, move=(0, 5.0, -3.6), hand_r=(2.6, 4.0, -3.8), blade=(0.35, 0.94, 0.0), foot_r=(3.0, 4.0, 0, -20), foot_l=(-2.4, 5.0, 1.6, 0)),
        move(0.10, "in", spin=-230, turn=-30, lean=16, move=(0, 5.0, -4.4), hand_r=(2.0, 5.0, -4.0), blade=(0.10, 0.99, 0.0), foot_r=(3.0, 4.6, 1.2, -10), foot_l=(-2.4, 5.0, 0, 0)),
        move(0.08, "line", spin=-360, turn=-46, lean=20, side=4, move=(0.4, 5.0, -5.0), blade=(0.62, 0.78, 0.02), foot_r=(3.6, 0.0, 0, -50), foot_l=(-3.0, 9.0, 0, 0)),
        move(0.10, "out", turn=-62, lean=20, hand_r=(1.6, 2.6, -4.6), blade=(0.95, 0.25, 0.02)),
        move(0.20, "smooth", turn=-63), rest(0.40)]),
    # 4 a leap, the shaft behind the back, and it falls as a tree: the ground flies
    PLAIN + "/strike_4": (PLAIN + "/strike_3", False, [
        move(0.16, "out", seen=-3, turn=-12, lean=-14, side=0, move=(0, 2.0, 6.5), hand_r=(1.0, 3.4, 2.4), blade=(0.05, -0.55, 0.83), apart=4.0, foot_l=(-2.2, 4.4, 9.0, 0), foot_r=(3.0, -1.0, 6.5, -30)),
        move(0.08, "smooth", lean=-18, move=(0, 2.6, 7.2), foot_l=(-2.2, 5.4, 10.0, 0)),
        move(0.07, "in", seen=3, turn=-10, lean=14, move=(0, 5.0, 1.5), hand_r=(0.6, 5.0, -1.4), blade=(0.02, 0.80, 0.60), edge=(0, 0.6, -0.8), apart=5.0, foot_l=(-2.6, 9.0, 3.0, 0), foot_r=(3.4, -1.0, 2.4, -30)),
        move(0.06, "line", seen=2, turn=-8, lean=34, move=(0, 6.4, -6.2), hand_r=(-0.4, 2.8, -5.6), blade=(0.06, 0.97, -0.22), edge=(0, -0.22, -0.97), apart=6.0, foot_l=(-2.8, 11.0, 0, 0), foot_r=(3.4, -2.0, 0, -35)),
        move(0.09, "out", lean=37, move=(0, 6.6, -6.8), edge=None),
        move(0.24, "smooth", lean=36), rest(0.46)]),
    # all the weight behind, then a leap with a single hand at the very end of the shaft: from a foot to the point, one line
    PLAIN + "/heavy": (STANCE, False, [
        move(0.40, "smooth", seen=5, turn=-84, lean=6, side=8, move=(0.8, -3.6, -6.0), hand_r=(6.0, 1.6, -6.8), blade=(-0.10, 0.99, 0.06), apart=12.0, foot_l=(-2.4, 4.0, 0, 0), foot_r=(3.6, -5.4, 0, -70)),
        move(0.10, "smooth", lean=8, move=(0.8, -3.9, -6.4)),
        move(0.07, "in", seen=4, turn=-16, lean=20, side=0, move=(0, 4.0, -3.4), hand_r=(6.2, 6.4, -1.2), blade=(0, 1.0, 0.02), hand_l=(-7.4, 3.6, -2.0), foot_l=(-2.6, 10.0, 2.4, 0), foot_r=(3.4, -5.6, 0.6, -50)),
        move(0.06, "line", turn=52, lean=28, side=-4, move=(0, 8.0, -5.4), hand_r=(8.6, 6.8, 1.6), blade=(0, 1.0, 0.0), hand_l=(-10.6, -2.6, 3.4), foot_l=(-2.8, 13.4, 0, 0), foot_r=(3.4, -4.4, 0, -50)),
        move(0.09, "out", turn=56, lean=30, move=(0, 8.4, -6.0)),
        move(0.18, "smooth", lean=29), rest(0.46)]),
    # the wood as a bar before the body, a hand at each side
    PLAIN + "/guard": (STANCE, False, [move(0.12, "out", **BAR), move(0.40, "smooth", move=(0, -0.9, -2.2))]),
    # the point draws a small circle: it chases the blow to the left, the weight goes back
    PLAIN + "/deflect_1": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-28, lean=1, move=(-0.2, -1.0, -2.2), hand_r=(5.2, 4.0, -5.8), blade=(-0.20, 0.72, 0.66), apart=11.0, along=12.0),
        move(0.05, "line", turn=-42, lean=-2, move=(-0.3, -1.2, -2.4), hand_r=(5.5, 3.5, -6.0), blade=(-0.42, 0.86, 0.30), apart=10.0, along=14.0),
        move(0.14, "out", turn=-44, blade=(-0.48, 0.84, 0.26)), rest(0.26)]),
    # and falls back on the next one, to the right, ready to go in
    PLAIN + "/deflect_2": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-26, lean=7, move=(0.2, 0.2, -2.4), hand_r=(3.8, 3.6, -4.8), blade=(-0.10, 0.80, 0.58), apart=7.0, along=12.0),
        move(0.05, "line", turn=-37, lean=10, move=(0.3, 0.8, -2.8), hand_r=(2.9, 2.6, -4.1), blade=(0.19, 0.96, -0.12), apart=4.0, along=14.0),
        move(0.14, "out", turn=-39, blade=(0.24, 0.95, -0.12)), rest(0.26)]),
    PLAIN + "/guard_hit": (PLAIN + "/guard", False, [
        move(0.05, "in", turn=-12, lean=-3, move=(0.1, -2.4, -2.8), hand_r=(4.6, 3.2, -5.2), foot_r=(3.4, -5.6, 0, -50)),
        move(0.09, "out", lean=-4, move=(0.1, -2.6, -3.0)),
        move(0.18, "smooth", **BAR, foot_r=(3.4, -4.6, 0, -60)),
        move(0.10, "smooth", move=(0, -0.9, -2.2))]),
    # no strength left: both hands on the shaft, planted as a stick
    PLAIN + "/broken": (STANCE, False, [
        move(0.14, "out", turn=-10, lean=-10, nod=8, move=(0.4, -2.0, -1.6), hand_r=(5.6, 4.4, -5.6), blade=(0.25, 0.30, 0.92), apart=5.0, along=11.0, foot_r=(3.6, -4.8, 0, -45)),
        move(0.26, "smooth", turn=-16, lean=26, nod=-18, move=(0, -0.6, -4.0), hand_r=(4.4, 7.0, -4.4), blade=(-0.04, 0.10, 0.99), along=12.0),
        *[move(0.40, "smooth", lean=lean, move=(0, -0.6, z)) for lean, z in ((22, -3.6), (26, -4.0)) * 4]]),
    # someone is broken: straight through them, a long silence, and out with a dry pull
    PLAIN + "/execution": (STANCE, False, [
        move(0.18, "smooth", turn=-79, lean=2, side=6, move=(0.8, -3.0, -4.0), hand_r=(6.0, 1.6, -7.0), blade=(-0.12, 0.99, 0.08), apart=9.0, foot_l=(-2.4, 3.8, 0.6, 0), foot_r=(3.6, -5.2, 0, -70)),
        move(0.07, "in", turn=-40, lean=14, side=0, move=(0, 1.6, -4.2), hand_r=(3.0, 3.4, -4.8), blade=(-0.07, 1.0, 0.06), apart=6.0, foot_l=(-2.6, 7.4, 0.6, 0)),
        move(0.05, "line", turn=-14, lean=24, move=(0, 4.6, -4.4), hand_r=(-0.3, 5.3, -3.3), blade=(-0.02, 1.0, 0.05), apart=4.0, foot_l=(-2.8, 9.4, 0, 0), foot_r=(3.6, -6.0, 0, -40)),
        move(0.42, "smooth", lean=26, move=(0, 5.6, -4.8), apart=6.0),
        move(0.14, "in", turn=-60, lean=6, side=4, move=(0.4, -1.4, -3.0), hand_r=(5.6, 1.6, -6.8), blade=(-0.12, 0.99, 0.10), apart=10.0, foot_l=(-2.6, 5.4, 0, 0)),
        move(0.12, "out", turn=-56, lean=4, move=(0.4, -1.2, -2.6), hand_r=(4.8, 2.4, -6.4), blade=(0.40, 0.90, -0.10), apart=6.0),
        move(0.32, "smooth", lean=3), rest(0.40)]),
}
ANIMS |= {
    DRAGON + "/stance": (LOW, True, [move(0.4, side=3, move=(0.2, -0.8, -5.2)), rest(0.4), move(0.4, side=8, move=(0.9, -2.2, -5.3)), rest(0.4)]),
    # 1 the dragon lifts its head: a dash with the point dragged behind, then from the ground to the sky, on one leg
    DRAGON + "/strike_1": (LOW, False, [
        move(0.14, "smooth", seen=6, turn=-80, lean=22, side=6, move=(0.8, -2.6, -6.0), hand_r=(3.4, -0.4, -5.6), blade=(0.42, -0.84, -0.30), apart=5.0),
        move(0.07, "in", seen=4, turn=-20, lean=14, side=0, move=(0, 5.0, -4.6), hand_r=(2.4, 4.8, -4.4), blade=(0.08, 0.95, -0.28), edge=(0, 0.28, 0.95), apart=4.5, foot_r=(3.0, 3.0, 1.4, -30), foot_l=(-2.0, 6.0, 0, 10)),
        move(0.06, "line", seen=-4, turn=14, lean=-14, move=(0, 7.0, 0.6), hand_r=(1.8, 4.4, 2.6), blade=(-0.12, 0.28, 0.95), edge=(0, -0.95, 0.28), foot_r=(2.4, 11.0, 7.0, 0), foot_l=(-1.8, 5.6, 0, 10)),
        move(0.08, "out", lean=-18, edge=None, foot_r=(2.4, 11.0, 8.0, 0)),
        move(0.14, "smooth", lean=-17), rest(0.36)]),
    # 2 the wheel: a somersault above the enemy, and the shaft comes down with all of it
    DRAGON + "/strike_2": (DRAGON + "/strike_1", False, [
        move(0.16, "smooth", seen=-3, flip=110, turn=0, lean=12, move=(0, 5.0, 12.0), hand_r=(1.0, 4.0, 2.2), blade=(0.02, 0.10, 0.99), apart=4.0, foot_r=(2.4, 8.0, 17.0, 0), foot_l=(-2.4, 8.0, 17.0, 0)),
        move(0.10, "smooth", flip=230, move=(0, 5.4, 13.0), blade=(0.02, -0.30, 0.95), foot_r=(2.4, 8.0, 18.0, 0), foot_l=(-2.4, 8.0, 18.0, 0)),
        move(0.08, "in", seen=3, flip=325, turn=-6, lean=20, move=(0, 6.0, 5.0), hand_r=(0.6, 5.0, -1.2), blade=(0.02, 0.75, 0.66), edge=(0, 0.66, -0.75), apart=5.0, foot_r=(3.4, 1.0, 5.0, -20), foot_l=(-2.6, 9.0, 6.0, 0)),
        move(0.06, "line", seen=2, flip=360, turn=-8, lean=34, move=(0, 6.4, -6.2), hand_r=(-0.4, 2.8, -5.6), blade=(0.06, 0.97, -0.22), edge=(0, -0.22, -0.97), apart=6.0, foot_l=(-2.8, 11.0, 0, 0), foot_r=(3.4, -2.0, 0, -35)),
        move(0.09, "out", lean=37, move=(0, 6.6, -6.8), edge=None),
        move(0.20, "smooth", lean=36), rest(0.44)]),
    # 3 the tail: from the ground where it is, a sweep along it, a leg stretched aside
    DRAGON + "/strike_3": (DRAGON + "/strike_2", False, [
        move(0.13, "smooth", seen=10, turn=-66, lean=24, side=6, move=(1.0, 3.0, -6.8), hand_r=(1.6, 0.6, -5.6), blade=(0.94, 0.10, -0.08), apart=5.0, foot_r=(3.6, -1.0, 0, -50), foot_l=(-5.0, 11.0, 0, 20)),
        move(0.07, "in", turn=-20, lean=28, side=0, move=(0.2, 3.4, -7.0), hand_r=(2.0, 4.8, -4.2), blade=(-0.20, 0.97, -0.10), edge=(-1, 0, 0), apart=4.0),
        move(0.07, "line", turn=50, lean=28, side=-8, move=(-0.6, 3.4, -7.0), hand_r=(2.4, 4.0, -3.8), blade=(-0.98, -0.05, -0.08), edge=(0, -0.98, 0), foot_l=(-6.0, 9.0, 0, 45)),
        move(0.08, "out", turn=58, lean=29, edge=None),
        move(0.12, "smooth", turn=59), rest(0.36)]),
    # 4 through the clouds: it springs from there, a single hand at the end of the shaft, a leg flying behind
    DRAGON + "/strike_4": (DRAGON + "/strike_3", False, [
        move(0.13, "smooth", seen=5, turn=-74, lean=10, side=6, move=(0.6, 2.0, -4.6), hand_r=(6.0, 1.6, -6.4), blade=(-0.06, 0.99, 0.03), apart=10.0, foot_l=(-2.4, 8.0, 0, 0), foot_r=(3.6, -3.4, 0, -60)),
        move(0.06, "in", seen=4, turn=-10, lean=22, side=0, move=(0, 6.0, -2.4), hand_r=(6.2, 6.4, -1.0), blade=(0, 1.0, 0.0), hand_l=(-7.4, 3.6, -2.0), foot_l=(-2.4, 11.0, 1.8, 0), foot_r=(3.2, -3.0, 2.6, -40)),
        move(0.05, "line", turn=52, lean=36, side=-4, move=(0, 9.0, -3.4), hand_r=(8.6, 6.8, 2.4), blade=(0, 1.0, 0.0), hand_l=(-10.6, -2.6, 3.4), foot_l=(-2.4, 12.6, 0, 0), foot_r=(3.0, -1.6, 7.0, -40)),
        move(0.08, "out", turn=56, lean=39, move=(0, 9.4, -3.8)),
        move(0.16, "smooth", lean=38), rest(0.40)]),
    # 5 the storm: off the ground, a whole turn with the spear stretched out
    DRAGON + "/strike_5": (DRAGON + "/strike_4", False, [
        move(0.14, "smooth", seen=-3, spin=50, turn=30, lean=12, side=0, move=(0, 6.0, 5.0), hand_r=(2.4, 4.6, -3.0), blade=(-0.35, 0.93, 0.05), both=1.0, apart=4.0, foot_r=(2.6, 3.0, 8.0, 0), foot_l=(-2.2, 7.0, 10.0, 0)),
        move(0.11, "in", spin=220, turn=34, move=(0, 6.0, 9.0), blade=(-0.25, 0.96, 0.05), foot_r=(2.6, 2.0, 12.0, 0), foot_l=(-2.2, 8.0, 14.0, 0)),
        move(0.08, "line", spin=360, turn=44, lean=18, move=(0, 6.0, 5.0), blade=(-0.62, 0.78, 0.0), foot_r=(3.0, -1.0, 6.0, -10), foot_l=(-2.6, 9.0, 8.0, 10)),
        move(0.10, "in", seen=4, turn=58, lean=24, side=-6, move=(-0.4, 5.0, -5.6), hand_r=(2.6, 4.0, -3.6), blade=(-0.95, 0.10, -0.05), foot_r=(3.4, -2.4, 0, -20), foot_l=(-3.2, 9.0, 0, 35)),
        move(0.12, "smooth", lean=26), rest(0.36)]),
    # 6 the dive: very high, hung there an instant, then the point goes into the ground with the whole body behind it
    DRAGON + "/strike_6": (DRAGON + "/strike_5", False, [
        move(0.18, "out", seen=-6, turn=-50, lean=-8, side=0, move=(0.2, 1.0, 14.0), hand_r=(5.0, 2.4, 1.6), blade=(-0.58, 0.66, -0.48), apart=8.0, foot_r=(2.8, -3.0, 13.0, -40), foot_l=(-2.2, 4.0, 17.0, 0)),
        move(0.12, "smooth", turn=-58, lean=-12, move=(0.2, 1.4, 14.8), hand_r=(5.4, 1.8, 1.8), foot_l=(-2.2, 4.4, 18.0, 0)),
        move(0.07, "in", seen=-2, turn=-30, lean=20, move=(0, 4.0, 4.0), hand_r=(3.0, 3.4, -1.0), blade=(0.0, 0.84, -0.54), apart=6.0, foot_l=(-2.6, 8.0, 6.0, 0), foot_r=(3.2, -3.0, 5.0, -40)),
        move(0.06, "line", seen=2, turn=-10, lean=30, move=(0, 5.4, -6.0), hand_r=(0.2, 4.2, -2.6), blade=(0.03, 0.90, -0.43), apart=4.0, foot_l=(-2.8, 10.4, 0, 0), foot_r=(3.4, -4.0, 0, -40)),
        move(0.10, "out", lean=34, move=(0, 5.8, -6.8)),
        move(0.28, "smooth", lean=33), rest(0.44)]),
    # the spear that comes back: it runs away, the back turned, then the whole body whips around behind a single hand
    DRAGON + "/heavy": (LOW, False, [
        move(0.26, "smooth", seen=6, spin=-70, turn=-80, lean=16, side=4, move=(0, -2.0, -5.0), hand_r=(6.2, 2.0, -6.0), blade=(0.06, 0.98, -0.12), apart=8.0, foot_l=(-1.8, 2.4, 0, -20), foot_r=(3.4, -6.0, 0, -80)),
        move(0.14, "smooth", spin=-80, lean=18, move=(0, -2.4, -5.6)),
        move(0.08, "in", seen=4, spin=-10, turn=-16, lean=22, side=0, move=(0, 4.0, -3.4), hand_r=(6.2, 6.4, -1.0), blade=(0, 1.0, 0.0), hand_l=(-7.4, 3.6, -2.0), foot_l=(-2.6, 9.6, 2.0, 0), foot_r=(3.4, -4.6, 1.0, -50)),
        move(0.07, "line", spin=0, turn=54, lean=34, side=-4, move=(0, 8.6, -5.6), hand_r=(8.6, 6.8, 2.0), blade=(0, 1.0, 0.0), hand_l=(-10.6, -2.6, 3.4), foot_l=(-2.8, 13.6, 0, 0), foot_r=(3.6, -3.6, 0, -40)),
        move(0.10, "out", turn=58, lean=37, move=(0, 9.0, -6.2)),
        move(0.20, "smooth", lean=36), rest(0.46)]),
    # V, the dragon goes through the clouds: flat behind its point, the head thrown up to the sky, a whole turn up there with the spear
    # stretched out, then higher still in a somersault, and down with the whole shaft: the ground cracks far ahead
    DRAGON + "/martial": (LOW, False, [
        move(0.20, "out", seen=7, turn=-86, lean=16, side=6, move=(0.8, -3.6, -6.4), hand_r=(6.2, 1.6, -6.0), blade=(-0.02, 1.0, 0.0), apart=11.0, foot_r=(3.4, -6.4, 0, -75), foot_l=(-2.0, 3.8, 0, 0)),
        move(0.08, "smooth", lean=18, move=(0.8, -3.8, -6.7)),
        move(0.07, "in", seen=5, turn=-10, lean=40, side=0, move=(0, 5.0, -3.4), hand_r=(6.4, 6.4, 0.4), blade=(0, 1.0, 0.0), hand_l=(-7.4, 3.0, -2.0), foot_l=(-2.2, 2.0, 2.4, 0), foot_r=(2.8, -5.0, 3.4, -20)),
        move(0.18, "line", turn=48, lean=56, move=(0, 6.4, -2.6), hand_r=(8.2, 6.8, 4.0), blade=(0, 1.0, 0.0), hand_l=(-10.4, -2.6, 3.0), foot_l=(-2.2, -3.6, 5.0, 0), foot_r=(2.6, -5.0, 4.0, 0)),
        move(0.14, "smooth", seen=6, turn=-30, lean=26, move=(0, 4.0, -6.2), hand_r=(2.4, 3.4, -4.4), blade=(0.14, 0.90, -0.42), both=1.0, apart=5.0, foot_r=(3.0, 3.0, 0, -30), foot_l=(-2.6, 7.0, 0, 0)),
        move(0.06, "in", seen=2, turn=-6, lean=6, move=(0, 5.4, -1.0), hand_r=(2.2, 4.8, -2.0), blade=(0.04, 0.98, 0.18), edge=(0, -0.18, 0.98), apart=4.5, foot_r=(3.0, 5.0, 3.0, -10)),
        move(0.06, "line", seen=-4, turn=14, lean=-14, move=(0, 6.0, 7.0), hand_r=(1.8, 4.4, 2.6), blade=(-0.12, 0.28, 0.95), edge=(0, -0.95, 0.28), foot_r=(2.4, 9.0, 12.0, 0), foot_l=(-1.8, 2.0, 5.0, 20)),
        move(0.12, "smooth", seen=-3, spin=50, turn=30, lean=12, side=0, move=(0, 6.0, 12.0), hand_r=(2.4, 4.6, -3.0), blade=(-0.35, 0.93, 0.05), edge=None, apart=4.0, foot_r=(2.6, 3.0, 15.0, 0), foot_l=(-2.2, 7.0, 17.0, 0)),
        move(0.09, "in", spin=220, turn=34, move=(0, 6.0, 13.0), blade=(-0.25, 0.96, 0.05), foot_r=(2.6, 2.0, 16.0, 0), foot_l=(-2.2, 8.0, 18.0, 0)),
        move(0.08, "line", spin=360, turn=44, lean=18, move=(0, 6.0, 12.0), blade=(-0.62, 0.78, 0.0), foot_r=(3.0, -1.0, 14.0, -10), foot_l=(-2.6, 9.0, 16.0, 10)),
        move(0.15, "smooth", seen=-3, flip=130, turn=0, lean=12, move=(0, 5.0, 17.0), hand_r=(1.0, 4.0, 2.2), blade=(0.02, 0.0, 1.0), foot_r=(2.4, 8.0, 22.0, 0), foot_l=(-2.4, 8.0, 22.0, 0)),
        move(0.10, "smooth", flip=245, move=(0, 5.4, 17.0), blade=(0.02, -0.30, 0.95)),
        move(0.07, "in", seen=3, flip=325, turn=-6, lean=20, move=(0, 6.0, 6.0), hand_r=(0.6, 5.0, -1.2), blade=(0.02, 0.75, 0.66), apart=5.0, foot_r=(3.4, 1.0, 6.0, -20), foot_l=(-2.6, 9.0, 7.0, 0)),
        move(0.06, "line", seen=2, flip=360, turn=-8, lean=34, move=(0, 6.4, -6.2), hand_r=(-0.4, 2.8, -5.6), blade=(0.06, 0.97, -0.22), edge=(0, -0.22, -0.97), apart=6.0, foot_l=(-2.8, 11.0, 0, 0), foot_r=(3.4, -2.0, 0, -35)),
        move(0.10, "out", lean=37, move=(0, 6.6, -6.8), edge=None),
        move(0.34, "smooth", lean=36), rest(0.46)]),
}

PIERCES = {PLAIN + "/heavy", DRAGON + "/heavy", DRAGON + "/martial", DRAGON + "/strike_4", DRAGON + "/strike_6"}
HOLDS = {PLAIN + "/heavy": 2, DRAGON + "/heavy": 2}
# seconds when a foot falls so hard that the ground flies
STOMPS = {PLAIN + "/strike_4": [0.37], DRAGON + "/strike_2": [0.40], DRAGON + "/strike_6": [0.43]}
# how far ahead the shaft hits the ground, in blocks: it flies there, not under the feet
IMPACTS = {PLAIN + "/strike_4": 2.9, DRAGON + "/strike_2": 2.9, DRAGON + "/strike_6": 2.6}
SWINGS = {DRAGON + "/martial": [{"from": 0.67, "to": 0.79}, {"from": 0.91, "to": 1.08}, {"from": 1.33, "to": 1.46}]}
SHOCKS = {DRAGON + "/martial": [
    {"at": 0.32, "kind": "wave", "size": 1.4, "ahead": 1.2, "up": 1.1},
    {"at": 0.49, "kind": "wave", "size": 1.9, "ahead": 2.2, "up": 1.1},
    {"at": 0.74, "kind": "crescent", "size": 3.4, "up": 1.2, "ahead": 0.2, "roll": 90},
    {"at": 0.98, "kind": "crescent", "size": 3.6, "up": 1.9, "roll": 180, "arc": 350},
    {"at": 1.45, "kind": "quake", "size": 3.2, "ahead": 2.6},
    {"at": 1.54, "kind": "quake", "size": 2.2, "ahead": 5.2},
    {"at": 1.63, "kind": "quake", "size": 1.5, "ahead": 7.2}]}
# the shaft from the right corner to beside the aim, never on it: along the eyes it would be a mere dot. On guard, across the view.
READY = dict(hand=[0.44, -0.52, -0.62], blade=[-0.30, 0.17, -0.94], edge=[1, 0, 0], elbow=[0.80, -0.75, 0.05], along=1.0, apart=0.50)
ACROSS = dict(hand=[0.42, -0.62, -0.86], blade=[-0.84, 0.54, 0.0], edge=[0, 0, -1], elbow=[0.86, -0.80, -0.05], along=0.62, apart=0.66)
GRIPS = {PLAIN + "/stance": READY, PLAIN + "/guard": ACROSS, DRAGON + "/guard": ACROSS,
         DRAGON + "/stance": dict(READY, hand=[0.50, -0.54, -0.64], blade=[-0.44, 0.12, -0.89])}

BORROWED = ("guard", "deflect_1", "deflect_2", "guard_hit", "execution")
DODGES = ("dodge_front", "dodge_back", "dodge_right", "dodge_left")


def lent(anims):
    """What the two take from the sword, and the dragon from the plain fight."""
    out = borrow(anims, "sword", PLAIN, STANCE, DODGES)
    first, loops, steps = anims["sword/executed"]
    bent = [(t, ease, changes and {**changes, "blade": (0.5, 0.45, 0.74)}) for t, ease, changes in steps]
    out[PLAIN + "/executed"] = (PLAIN + "/broken", loops, [(bent[0][0], bent[0][1], {**bent[0][2], "along": 7.0}), *bent[1:]])
    out |= borrow(ANIMS, PLAIN, DRAGON, LOW, BORROWED)
    return out | borrow(anims, "sword", DRAGON, LOW, DODGES)
