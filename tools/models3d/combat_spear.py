"""
The spear, and the roving dragon, a style of it. The right hand, near the butt, is the engine: it waits at the hip and pushes. The left one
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
    # 1 the straight thrust: the back hand leaves the hip and joins the other one, the back leg unbends
    PLAIN + "/strike_1": (STANCE, False, [
        move(0.17, "smooth", seen=4, turn=-67, lean=2, side=4, move=(0.4, -2.4, -3.0), hand_r=(5.4, 1.3, -7.0), blade=(-0.13, 0.99, 0.10), apart=12.0, foot_l=(-2.4, 4.2, 0.8, 0)),
        move(0.06, "in", turn=-42, lean=11, side=0, move=(0, 0.6, -3.2), hand_r=(3.0, 3.2, -5.4), blade=(-0.09, 1.0, 0.06), apart=8.0, foot_l=(-2.4, 7.0, 0, 0)),
        move(0.05, "line", turn=-18, lean=18, move=(0, 3.2, -3.6), hand_r=(0.2, 5.0, -3.6), blade=(-0.05, 1.0, 0.02), apart=4.0, foot_r=(3.6, -5.4, 0, -40)),
        move(0.08, "out", lean=20, move=(0, 3.6, -3.8)),
        move(0.24, "smooth", lean=19), rest(0.34)]),
    # 2 another one, lower: the right leg goes through and the body goes down on it
    PLAIN + "/strike_2": (PLAIN + "/strike_1", False, [
        move(0.14, "smooth", seen=6, turn=-50, lean=12, move=(0, 0.4, -3.6), hand_r=(3.9, 1.5, -6.9), blade=(-0.12, 0.99, -0.06), apart=9.0, foot_r=(3.0, -1.0, 1.2, -30)),
        move(0.06, "in", turn=-20, lean=19, move=(0, 2.6, -4.4), hand_r=(1.8, 3.0, -4.6), blade=(-0.04, 0.99, -0.12), apart=6.0, foot_r=(3.0, 4.6, 0.8, -10), foot_l=(-2.8, 2.0, 0, 15)),
        move(0.05, "line", turn=9, lean=24, side=-2, move=(0, 4.6, -5.0), hand_r=(-0.2, 4.2, -2.2), blade=(0.04, 0.98, -0.18), apart=4.0, foot_r=(3.0, 7.6, 0, 0), foot_l=(-3.0, -3.4, 0, 35)),
        move(0.08, "out", lean=27, move=(0, 5.0, -5.4)),
        move(0.22, "smooth", lean=26), rest(0.34)]),
    # 3 the great sweep: the hands stay where they are on the shaft, one pulls and the other one pushes
    PLAIN + "/strike_3": (PLAIN + "/strike_2", False, [
        move(0.17, "smooth", seen=7, turn=-56, lean=4, side=6, move=(1.0, -0.8, -3.0), hand_r=(1.2, 0.1, -6.4), blade=(0.70, 0.50, 0.10), apart=5.0, foot_r=(3.6, -3.8, 0, -50), foot_l=(-2.8, 3.6, 0, 5)),
        move(0.08, "in", turn=-29, lean=16, side=0, move=(0, 2.4, -4.0), hand_r=(1.8, 5.2, -4.4), blade=(-0.28, 0.96, 0.0), edge=(-1, 0, 0), apart=4.0, foot_l=(-3.2, 5.0, 0, 20)),
        move(0.08, "line", turn=37, lean=22, side=-8, move=(-0.8, 3.2, -5.0), hand_r=(2.7, 4.2, -3.5), blade=(-0.84, 0.38, -0.05), edge=(-0.4, -0.9, 0), foot_l=(-3.4, 5.0, 0, 45)),
        move(0.09, "out", turn=44, lean=23, move=(-1.0, 3.3, -5.2), edge=None),
        move(0.24, "smooth", turn=45, lean=22), rest(0.40)]),
    # 4 the shaft falls from above the head, as a tree
    PLAIN + "/strike_4": (PLAIN + "/strike_3", False, [
        move(0.20, "smooth", seen=-3, turn=-8, lean=-10, side=0, move=(0, -0.6, -1.0), hand_r=(1.0, 3.7, 1.9), blade=(0.06, -0.10, 0.99), apart=4.0, foot_l=(-2.4, 2.0, 1.8, 0), foot_r=(3.6, -4.4, 0, -45)),
        move(0.07, "in", seen=4, turn=-10, lean=8, move=(0, 2.0, -2.6), hand_r=(0.6, 5.0, -1.6), blade=(0.02, 0.80, 0.60), edge=(0, 0.6, -0.8), apart=5.0, foot_l=(-2.6, 7.0, 0, 0)),
        move(0.07, "line", turn=-11, lean=28, move=(0, 4.0, -5.2), hand_r=(-0.5, 1.9, -6.2), blade=(0.10, 0.98, -0.12), edge=(0, -0.2, -0.98), apart=6.0, foot_l=(-2.8, 8.4, 0, 0)),
        move(0.09, "out", lean=30, move=(0, 4.3, -5.6), edge=None),
        move(0.22, "smooth", lean=29, move=(0, 4.2, -5.4)), rest(0.46)]),
    # all the weight behind, then the thrust that opens a guard
    PLAIN + "/heavy": (STANCE, False, [
        move(0.40, "smooth", seen=5, turn=-79, lean=0, side=8, move=(0.8, -3.4, -4.2), hand_r=(6.0, 1.6, -7.0), blade=(-0.12, 0.99, 0.08), foot_l=(-2.4, 3.8, 0.6, 0), foot_r=(3.6, -5.4, 0, -70)),
        move(0.10, "smooth", lean=1, move=(0.8, -3.6, -4.4), blade=(-0.15, 0.99, 0.12)),
        move(0.07, "in", turn=-40, lean=14, side=0, move=(0, 1.6, -4.6), hand_r=(3.2, 3.2, -4.6), blade=(-0.09, 1.0, 0.05), apart=6.0, foot_l=(-2.6, 7.6, 0.8, 0)),
        move(0.06, "line", turn=-2, lean=26, move=(0, 5.6, -5.8), hand_r=(0.9, 4.4, -2.0), blade=(-0.06, 1.0, 0.03), apart=4.0, foot_l=(-2.8, 10.0, 0, 0), foot_r=(3.6, -6.5, 0, -40)),
        move(0.09, "out", lean=29, move=(0, 6.0, -6.2)),
        move(0.18, "smooth", lean=28), rest(0.46)]),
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
    # 1 a long low leap, the right leg crossing
    DRAGON + "/strike_1": (LOW, False, [
        move(0.14, "smooth", seen=5, turn=-82, lean=14, side=6, move=(0.8, -3.2, -5.4), hand_r=(6.0, 1.6, -6.4), blade=(-0.04, 0.99, -0.04), apart=11.0, foot_l=(-2.2, 4.4, 0.8, 0)),
        move(0.07, "in", turn=-38, lean=24, side=0, move=(0, 2.6, -5.4), hand_r=(3.0, 3.4, -4.4), blade=(-0.03, 1.0, 0.0), apart=7.0, foot_l=(-2.6, 5.4, 0, 15), foot_r=(3.0, 3.0, 1.6, -30)),
        move(0.06, "line", turn=5, lean=30, move=(0, 6.4, -5.6), hand_r=(0.3, 4.5, -2.1), blade=(-0.02, 1.0, 0.02), apart=4.0, foot_r=(3.0, 10.4, 0, 0), foot_l=(-2.8, -4.4, 0, 35)),
        move(0.08, "out", lean=32, move=(0, 6.8, -6.0)),
        move(0.14, "smooth", lean=31), rest(0.34)]),
    # 2 and 3 two darts, one at the throat and one at the belly; the hips stay where they are
    DRAGON + "/strike_2": (DRAGON + "/strike_1", False, [
        move(0.07, "smooth", seen=4, turn=-40, lean=20, move=(0, 3.4, -4.6), hand_r=(4.2, 2.0, -6.0), blade=(-0.08, 0.99, 0.08), apart=8.0, foot_r=(3.2, 7.4, 0, -10), foot_l=(-2.8, -3.6, 0, 30)),
        move(0.05, "in", turn=-32, lean=18, move=(0, 4.0, -4.2), hand_r=(2.6, 3.2, -5.0), blade=(-0.06, 0.99, 0.12), apart=6.0),
        move(0.04, "line", turn=-23, lean=16, move=(0, 4.8, -3.8), hand_r=(1.1, 4.4, -4.3), blade=(-0.05, 0.98, 0.16), apart=4.0),
        move(0.05, "out", lean=17), move(0.06, "smooth", lean=17), rest(0.26)]),
    DRAGON + "/strike_3": (DRAGON + "/strike_2", False, [
        move(0.07, "smooth", seen=6, turn=-42, lean=22, move=(0, 3.6, -5.2), hand_r=(4.2, 2.0, -6.0), blade=(-0.06, 0.99, 0.0), apart=8.0),
        move(0.05, "in", turn=-28, lean=24, move=(0, 4.4, -5.4), hand_r=(2.4, 3.2, -4.6), blade=(-0.02, 0.99, -0.08), apart=6.0),
        move(0.04, "line", turn=-10, lean=26, move=(0, 5.4, -5.6), hand_r=(0.8, 4.4, -3.4), blade=(0.02, 0.98, -0.15), apart=4.0),
        move(0.05, "out", lean=27), move(0.06, "smooth", lean=27), rest(0.26)]),
    # 4 the tail: a sweep along the ground, the right knee almost on it
    DRAGON + "/strike_4": (DRAGON + "/strike_3", False, [
        move(0.16, "smooth", seen=10, turn=-60, lean=24, side=6, move=(1.0, 0.4, -5.8), hand_r=(1.6, 0.6, -6.0), blade=(0.80, 0.55, -0.04), apart=5.0, foot_r=(3.8, -4.0, 0, -50), foot_l=(-3.4, 4.8, 0, 10)),
        move(0.08, "in", turn=-26, lean=28, side=0, move=(0.2, 1.0, -6.4), hand_r=(2.0, 4.6, -4.4), blade=(-0.20, 0.97, -0.08), edge=(-1, 0, 0), apart=4.0),
        move(0.08, "line", turn=34, lean=30, side=-6, move=(-0.4, 1.0, -6.6), hand_r=(2.4, 4.0, -3.9), blade=(-0.95, 0.30, -0.08), edge=(-0.4, -0.9, 0), foot_l=(-4.2, 4.6, 0, 35)),
        move(0.09, "out", turn=42, lean=31, move=(-0.6, 1.0, -6.8), edge=None),
        move(0.20, "smooth", turn=43, lean=30), rest(0.36)]),
    # 5 the flight: the legs throw all of it up, the feet leave the ground
    DRAGON + "/strike_5": (DRAGON + "/strike_4", False, [
        move(0.12, "smooth", seen=6, turn=26, lean=28, side=-4, move=(-0.2, 1.4, -6.8), hand_r=(1.4, 4.2, -4.4), blade=(-0.55, 0.82, -0.12), apart=5.0, foot_r=(3.4, -2.4, 0, -30), foot_l=(-3.0, 3.6, 0, 15)),
        move(0.07, "in", turn=8, lean=8, side=0, move=(0, 2.0, -2.0), hand_r=(1.6, 5.0, -2.6), blade=(-0.25, 0.94, 0.24), edge=(0, -0.2, 1), apart=4.5),
        move(0.07, "line", seen=-4, turn=-7, lean=-12, move=(0, 2.0, 1.6), hand_r=(1.6, 4.9, -0.3), blade=(-0.17, 0.45, 0.89), edge=(0, -0.9, 0.4), apart=4.0, foot_r=(2.8, -1.8, 3.0, -20), foot_l=(-2.2, 1.8, 3.4, 0)),
        move(0.10, "out", lean=-14, move=(0, 2.0, 2.6), edge=None, foot_r=(2.8, -2.2, 4.2, -20), foot_l=(-2.2, 2.2, 4.8, 0)),
        move(0.10, "smooth", lean=-12, move=(0, 2.2, 2.4)), rest(0.30)]),
    # 6 the dive: hung in the air an instant, then the point goes down with the whole body behind it
    DRAGON + "/strike_6": (DRAGON + "/strike_5", False, [
        move(0.16, "smooth", seen=-5, turn=-54, lean=-4, move=(0.2, 1.0, 3.2), hand_r=(5.2, 2.2, 0.6), blade=(-0.10, 0.99, -0.02), apart=8.0, foot_r=(2.8, -4.0, 4.6, -40), foot_l=(-2.2, 3.4, 5.2, 0)),
        move(0.10, "smooth", turn=-60, lean=-6, move=(0.2, 1.0, 3.4), hand_r=(5.6, 1.6, 0.8), blade=(-0.08, 0.99, -0.08)),
        move(0.07, "in", seen=3, turn=-30, lean=18, move=(0, 3.6, -1.6), hand_r=(3.0, 3.2, -1.6), blade=(-0.02, 0.98, -0.18), apart=6.0, foot_l=(-2.6, 8.0, 1.4, 0), foot_r=(3.2, -3.8, 1.0, -40)),
        move(0.06, "line", seen=7, turn=-10, lean=32, move=(0, 5.4, -6.0), hand_r=(0.0, 4.2, -3.0), blade=(0.05, 0.98, -0.18), apart=4.0, foot_l=(-2.8, 10.4, 0, 0), foot_r=(3.4, -5.0, 0, -40)),
        move(0.10, "out", lean=35, move=(0, 5.8, -6.6)),
        move(0.26, "smooth", lean=34), rest(0.44)]),
    # the spear that comes back: two steps away, as if to flee, then the whole body turns on its point
    DRAGON + "/heavy": (LOW, False, [
        move(0.26, "smooth", seen=6, turn=-89, lean=12, side=4, move=(0, -3.0, -4.6), hand_r=(6.4, 2.4, -6.0), blade=(0.06, 0.98, -0.12), apart=7.0, foot_l=(-1.8, 1.4, 0, -20), foot_r=(3.4, -7.0, 0, -80)),
        move(0.14, "smooth", lean=13, move=(0, -3.4, -5.0)),
        move(0.08, "in", turn=-44, lean=22, side=0, move=(0, 2.0, -5.4), hand_r=(3.2, 3.2, -4.6), blade=(-0.02, 1.0, 0.0), apart=6.0, foot_l=(-2.6, 7.6, 0.8, 0)),
        move(0.07, "line", turn=2, lean=32, move=(0, 7.0, -6.2), hand_r=(0.5, 4.6, -1.8), blade=(-0.02, 1.0, 0.03), apart=4.0, foot_l=(-2.8, 11.4, 0, 0), foot_r=(3.6, -4.6, 0, -40)),
        move(0.10, "out", lean=34, move=(0, 7.4, -6.6)),
        move(0.20, "smooth", lean=33), rest(0.46)]),
    # V, the dragon goes through the clouds: flat behind its point, up, and down again
    DRAGON + "/martial": (LOW, False, [
        move(0.20, "out", seen=7, turn=-86, lean=16, side=6, move=(0.8, -3.6, -6.4), hand_r=(6.2, 1.6, -6.0), blade=(-0.02, 1.0, 0.0), apart=11.0, foot_r=(3.4, -6.4, 0, -75), foot_l=(-2.0, 3.8, 0, 0)),
        move(0.08, "smooth", lean=18, move=(0.8, -3.8, -6.7)),
        move(0.07, "in", turn=-34, lean=40, side=0, move=(0, 4.4, -4.4), hand_r=(3.0, 4.6, -2.6), blade=(0, 1.0, 0.0), apart=6.0, foot_l=(-2.2, 4.4, 1.4, 0), foot_r=(2.8, -6.4, 2.4, -20)),
        move(0.18, "line", turn=2, lean=50, move=(0, 5.6, -4.2), hand_r=(0.4, 5.6, -0.4), blade=(0, 1.0, 0.04), apart=4.0, foot_l=(-2.2, -3.6, 2.6, 0), foot_r=(2.6, -5.6, 1.4, 0)),
        move(0.15, "out", turn=4, lean=34, move=(0, 5.2, -5.8), hand_r=(0.4, 4.8, -1.8), foot_r=(3.0, 9.0, 0, 0), foot_l=(-2.8, -3.6, 0, 30)),
        move(0.16, "smooth", seen=-5, turn=-40, lean=-10, move=(0, 2.0, 4.6), hand_r=(4.2, 3.2, 1.4), blade=(-0.12, 0.86, 0.40), apart=8.0, foot_r=(2.8, -3.0, 6.0, -30), foot_l=(-2.2, 3.4, 7.0, 0)),
        move(0.10, "smooth", turn=-58, lean=-4, move=(0.2, 1.4, 5.0), hand_r=(5.6, 1.8, 0.8), blade=(-0.08, 0.99, -0.10)),
        move(0.07, "in", seen=3, turn=-30, lean=18, move=(0, 3.6, -1.0), hand_r=(3.0, 3.2, -1.6), blade=(-0.02, 0.98, -0.18), apart=6.0, foot_l=(-2.6, 8.0, 1.6, 0), foot_r=(3.2, -3.8, 1.2, -40)),
        move(0.06, "line", seen=7, turn=-10, lean=32, move=(0, 5.4, -6.0), hand_r=(0.0, 4.2, -3.0), blade=(0.05, 0.98, -0.18), apart=4.0, foot_l=(-2.8, 10.4, 0, 0), foot_r=(3.4, -5.0, 0, -40)),
        move(0.10, "out", lean=35, move=(0, 5.8, -6.6)),
        move(0.26, "smooth", lean=34), rest(0.44)]),
}

PIERCES = {PLAIN + "/strike_1", PLAIN + "/strike_2", PLAIN + "/heavy", DRAGON + "/heavy", DRAGON + "/martial", *(f"{DRAGON}/strike_{i}" for i in (1, 2, 3, 6))}
HOLDS = {PLAIN + "/heavy": 2, DRAGON + "/heavy": 2}
# seconds when a foot falls so hard that the ground flies
STOMPS = {DRAGON + "/strike_6": [0.39], DRAGON + "/martial": [1.07]}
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
