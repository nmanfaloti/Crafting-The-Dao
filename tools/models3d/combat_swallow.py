"""
The swallow, a style of the sword: one hand, light and high, in and out. The blade waits flat above the head and the left hand aims
at the enemy; every blow ends where the next one gathers. Told as in combat_anims.py.
"""
from combat_moments import move, rest

STYLE = "sword/swallow"

STANCE = dict(turn=-52, lean=2, side=0, nod=0, move=(0.2, -1.8, -1.8), hand_r=(8.0, 2.4, 7.4), blade=(-0.12, 0.97, 0.10), edge=None,
    hand_l=(-11.2, 5.0, -0.6), both=0.0, seen=0.0, exact=False, foot_r=(2.8, -3.6, 0, -60), foot_l=(-1.2, 3.6, 0.6, 0))

ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(0.9, lean=4, move=(0.2, -1.6, -2.2)), rest(0.9)]),
    # 1 straight thrust, long lunge
    STYLE + "/strike_1": (STANCE, False, [
        move(0.13, "smooth", seen=0, turn=-66, lean=-4, move=(0.6, -3.0, -2.6), hand_r=(9.2, 1.8, 2.8), blade=(-0.05, 0.99, 0.08), hand_l=(-11.0, 5.4, 0.4), foot_l=(-1.4, 3.0, 1.6, 0)),
        move(0.05, "in", seen=2, turn=-30, lean=12, move=(0, 1.8, -3.2), hand_r=(6.6, 6.0, -1.0), blade=(0, 1, 0.02), hand_l=(-10.6, 4.0, -1.0), foot_l=(-1.8, 7.4, 0.6, 0)),
        move(0.04, "line", seen=4, turn=8, lean=20, move=(0, 4.4, -4.6), hand_r=(5.6, 8.6, 0.6), blade=(0, 1, 0), hand_l=(-12.0, -3.0, 1.0), foot_l=(-2.0, 10.6, 0, 0), foot_r=(2.6, -4.6, 0, -55)),
        move(0.07, "out", seen=4, turn=14, lean=22, move=(0, 4.8, -5.0), hand_r=(5.6, 8.7, 0.8), hand_l=(-11.4, -4.0, 1.8)),
        move(0.16, "smooth", seen=4, lean=21), rest(0.30)]),
    # 2 drops on the back leg, flat cut at the knees, right to left
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.12, "smooth", seen=7, turn=-50, lean=16, side=8, move=(1.6, -0.4, -6.0), hand_r=(12.2, 3.0, -4.0), blade=(0.95, 0.20, -0.16), hand_l=(-8.6, 6.4, -1.0), foot_l=(-3.2, 8.0, 0, 10), foot_r=(3.6, -4.4, 0, -60)),
        move(0.06, "in", seen=8, turn=0, lean=30, side=0, move=(0.4, 0.4, -7.0), hand_r=(6.4, 7.6, -4.0), blade=(0.15, 0.97, -0.16), edge=(-1, 0.1, 0), hand_l=(-10.0, 3.0, 3.0)),
        move(0.05, "line", seen=8, turn=42, lean=32, side=-6, move=(-0.6, 0.4, -7.2), hand_r=(1.6, 8.0, -3.6), blade=(-0.90, 0.40, -0.12), edge=(-0.4, -0.9, 0), hand_l=(-11.4, -1.0, 6.2)),
        move(0.07, "out", seen=8, turn=54, lean=31, side=-8, hand_r=(0.8, 7.6, -3.4), blade=(-0.99, 0.0, -0.10), edge=None, hand_l=(-11.2, -2.2, 6.6)),
        move(0.12, "smooth", seen=8, turn=55), rest(0.34)]),
    # 3 springs up from there, rising cut, ends tall on one leg, right knee up
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.09, "smooth", seen=7, turn=50, lean=28, side=-6, move=(-0.8, 1.0, -7.0), hand_r=(1.2, 7.2, -5.6), blade=(-0.85, 0.35, -0.38), hand_l=(-6.0, 6.6, -3.0)),
        move(0.06, "in", seen=3, turn=8, lean=10, side=0, move=(-0.6, 3.8, -2.4), hand_r=(5.4, 8.4, -2.0), blade=(-0.1, 0.99, -0.05), edge=(0.2, 0, 0.98), hand_l=(-9.0, 5.0, -4.0), foot_l=(-1.8, 4.6, 0, 10), foot_r=(2.4, 0.0, 2.4, -20)),
        move(0.05, "line", seen=0, turn=-34, lean=-6, side=4, move=(-0.8, 5.0, 0.0), hand_r=(8.6, 5.2, 6.2), blade=(0.25, 0.50, 0.83), edge=(0.2, -0.85, 0.5), hand_l=(-10.8, 4.6, -4.6), foot_r=(2.2, 6.6, 6.0, -10), foot_l=(-1.6, 4.4, 0, 15)),
        move(0.07, "out", turn=-46, lean=-10, side=6, move=(-0.8, 5.0, 0.2), hand_r=(8.4, 2.6, 7.8), blade=(0.20, -0.10, 0.97), edge=None, hand_l=(-11.4, 4.6, -5.0), foot_r=(2.2, 7.2, 7.0, -10)),
        move(0.18, "smooth", lean=-9), rest(0.34)]),
    # 4 leaps back while the blade is drawn across: the target is cut while they leave
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.08, "smooth", turn=-30, lean=14, side=0, move=(0, 4.8, -3.0), hand_r=(8.0, 6.8, 2.6), blade=(-0.25, 0.94, 0.20), hand_l=(-9.4, 6.0, -3.0), foot_r=(2.4, 7.6, 0, -10), foot_l=(-1.8, 2.0, 0, 20)),
        move(0.06, "in", turn=-48, lean=6, move=(0.4, 0.4, -1.0), hand_r=(9.4, 4.6, 0.4), blade=(-0.60, 0.80, 0.05), edge=(0.8, 0.6, 0), hand_l=(-10.6, 5.4, -1.0), foot_r=(2.6, 0.0, 3.0, -30), foot_l=(-1.8, 1.8, 1.6, 10)),
        move(0.06, "line", turn=-70, lean=0, move=(0.8, -3.6, -2.4), hand_r=(10.6, 2.6, 1.8), blade=(0.05, 0.98, 0.15), edge=(0.98, 0, 0), hand_l=(-10.4, 6.4, 0.0), foot_r=(3.0, -6.6, 0, -60), foot_l=(-1.4, 2.0, 0.8, 0)),
        move(0.07, "out", turn=-72, move=(0.8, -4.0, -3.4), hand_r=(10.0, 1.8, 2.4), blade=(0.08, 0.98, 0.18), edge=None),
        move(0.09, "smooth", move=(0.8, -4.1, -3.7)), rest(0.30)]),
    # 5 the dive: both feet leave the ground, thrust, lands low, arms in one line, long hold
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.14, "smooth", seen=0, turn=-78, lean=2, move=(0.8, -4.4, -5.6), hand_r=(10.0, -3.6, 2.0), blade=(-0.05, 0.98, 0.10), hand_l=(-10.8, 5.6, 1.0)),
        move(0.07, "in", seen=2, turn=-40, lean=26, move=(0, 2.6, 0.6), hand_r=(8.0, 6.6, 2.0), blade=(0, 1, -0.05), hand_l=(-10.8, 3.0, 0.0), foot_l=(-1.8, 6.6, 4.4, 0), foot_r=(2.4, -5.4, 4.2, -40)),
        move(0.05, "line", seen=6, turn=4, lean=30, side=-4, move=(0, 5.4, -5.0), hand_r=(6.2, 8.6, 1.6), blade=(0, 0.99, -0.12), hand_l=(-12.2, -3.4, 2.6), foot_l=(-2.4, 11.6, 0, 0), foot_r=(2.8, -3.8, 0.4, -55)),
        move(0.08, "out", seen=7, turn=14, lean=31, move=(0, 5.6, -6.6), hand_r=(6.0, 8.6, 1.8), hand_l=(-11.4, -3.8, 3.4)),
        move(0.34, "smooth", seen=7, lean=30), rest(0.44)]),
    # heavy: jump, falls with the point on the target, lands on a knee
    STYLE + "/heavy": (STANCE, False, [
        move(0.24, "smooth", seen=4, turn=-40, lean=18, move=(0.4, -1.2, -6.2), hand_r=(9.8, -1.6, -4.4), blade=(0.30, -0.82, -0.48), hand_l=(-8.6, 6.6, -2.4), foot_l=(-1.6, 4.0, 0, 0)),
        move(0.14, "out", seen=0, turn=-30, lean=-10, move=(0.2, 1.8, 5.4), hand_r=(7.0, 2.2, 8.0), blade=(0, 0.45, 0.89), hand_l=(-10.6, 5.4, 3.0), foot_l=(-1.8, 5.0, 8.6, 0), foot_r=(2.4, -0.8, 6.8, -30)),
        move(0.10, "smooth", seen=0, lean=-6, move=(0.2, 2.6, 5.8), hand_r=(7.0, 2.6, 8.0), blade=(0, 0.72, 0.69)),
        move(0.08, "in", seen=3, turn=-10, lean=18, move=(0, 4.4, 1.0), hand_r=(6.0, 8.4, 2.0), blade=(0, 0.97, -0.2), edge=(0, -0.2, -0.97), hand_l=(-10.8, 2.0, 3.0), foot_l=(-2.0, 8.0, 2.4, 0), foot_r=(2.6, -2.0, 2.4, -40)),
        move(0.05, "line", seen=8, turn=6, lean=34, move=(0, 5.6, -6.6), hand_r=(5.4, 7.8, -4.2), blade=(0, 0.95, -0.31), edge=(0, -0.31, -0.95), hand_l=(-11.8, -2.6, 4.6), foot_l=(-2.4, 9.6, 0, 0), foot_r=(2.8, -1.8, 0.2, -30)),
        move(0.08, "out", seen=8, lean=37, move=(0, 5.8, -7.4), hand_r=(5.4, 7.6, -4.2), blade=(0, 0.97, -0.24), edge=None), move(0.24, "smooth", seen=8, lean=36), rest(0.46)]),
    # V: goes through the target, seen from behind at the end, the blade far ahead
    STYLE + "/martial": (STANCE, False, [
        move(0.22, "out", seen=3, turn=-82, lean=8, move=(0.8, -3.6, -6.4), hand_r=(9.4, 1.6, 3.6), blade=(-0.05, 0.99, 0.05), hand_l=(-10.6, 5.8, 0.6), foot_r=(3.0, -5.6, 0, -70), foot_l=(-1.4, 4.2, 0, 0)),
        move(0.12, "smooth", seen=3, lean=10, move=(0.8, -3.8, -6.8)),
        move(0.06, "in", seen=6, turn=-30, lean=36, move=(0, 4.0, -4.6), hand_r=(8.0, 6.4, 1.4), blade=(0.10, 0.99, 0.0), edge=(-1, 0, 0), hand_l=(-11.4, 0.0, 2.0), foot_l=(-1.8, 9.4, 1.0, 0), foot_r=(2.4, -5.4, 1.6, -30)),
        move(0.10, "line", seen=8, turn=48, lean=34, move=(-0.4, 5.4, -5.4), hand_r=(2.2, 8.4, 0.0), blade=(-0.85, 0.52, 0.0), edge=(-0.5, -0.85, 0), hand_l=(-11.8, -3.0, 3.0), foot_r=(2.4, 10.4, 0, 0), foot_l=(-2.6, -4.6, 0.4, 40)),
        move(0.08, "out", seen=8, turn=70, lean=30, side=-8, move=(-0.4, 5.6, -6.2), hand_r=(0.6, 8.0, 1.0), blade=(-0.96, -0.25, 0.10), edge=None, hand_l=(-11.4, -4.0, 4.0)),
        move(0.38, "smooth", seen=8, lean=28), rest(0.46)]),
}

# straight ahead: the point goes in, nothing is slit
PIERCES = {STYLE + "/strike_1", STYLE + "/strike_5"}
GRIPS = {STYLE + "/stance": dict(hand=[0.66, 0.20, -1.12], blade=[-0.42, 0.02, -0.91], edge=[-0.2, -1, 0], elbow=[1.05, -0.55, -0.35])}
HOLDS = {STYLE + "/heavy": 1}

# made as in the plain fight, but from this stance and back to it
BORROWED = ("guard", "deflect_1", "deflect_2", "guard_hit", "execution", "dodge_front", "dodge_back", "dodge_right", "dodge_left")


def borrow(anims, base):
    """The movements of the plain fight of a weapon that this style keeps. A dodge leaves the blade above the head."""
    out = {}
    for name in BORROWED:
        first, loops, steps = anims[base + "/" + name]
        if name.startswith("dodge"):
            steps = [(seconds, ease, changes and {k: v for k, v in changes.items() if k not in ("hand_r", "blade")}) for seconds, ease, changes in steps]
        out[STYLE + "/" + name] = (first.replace(base, STYLE) if isinstance(first, str) else STANCE, loops, steps)
    return out
