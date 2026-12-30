"""
The eighteen hands of the arhat, the style of Shaolin with the gauntlets. The back is straight and the feet hold the ground: palms, elbows
and the shoulder follow each other, each side ready while the other one strikes. Told as in combat_anims.py. What is not told here comes from
the plain gauntlets: see combat_inherit.py.
"""
import combat_fist as fist
from combat_moments import move, rest

PLAIN = fist.PLAIN
STYLE = "gauntlets/arhat"

# upright on bent knees, the left palm offered ahead, the right one before the heart
STANCE = dict(turn=-20, lean=4, side=0, nod=0, move=(0, 0, -2.8), hand_r=(0.6, 5.0, 0.2), hand_l=(-6.6, 6.4, 2.2), blade=None, edge=None,
    both=0.0, seen=0.0, exact=False, foot_r=(3.8, -3.8, 0, -45), foot_l=(-2.8, 4.2, 0, 0))

# the eighteen hands: when the first one leaves, how long each takes, and how high the seventeen first strike, before the shoulders
BEGINS, BEAT = 0.30, 0.10
HEIGHTS = (2.4, -1.4, 4.4, 0.4, 3.0, -2.2, 1.6, 4.8, -0.6, 3.4, 0.8, -1.8, 4.2, 1.4, -2.4, 3.6, 2.0)
LAST = BEGINS + BEAT * len(HEIGHTS)


def volley():
    """Right, left, right...: the hips throw one hand and call the other back."""
    out = []
    for i, high in enumerate(HEIGHTS):
        right = i % 2 == 0
        way = 1 if right else -1
        ahead, back = (8.6, 6.4, high), (4.6, 1.8, -1.6)
        hand, other = (ahead, (-back[0], *back[1:])) if right else (back, (-ahead[0], *ahead[1:]))
        out.append(move(BEAT, "in" if i == 0 else "smooth", seen=3, turn=30 * way, lean=13, side=-2 * way, nod=0, move=(-0.4 * way, 3.0 + 0.1 * i, -4.6),
                        hand_r=hand, hand_l=other, foot_l=(-3.0, 6.4, 0, 0), foot_r=(3.8, -3.6, 0, -35)))
    return out


ANIMS = {
    STYLE + "/stance": (STANCE, True, [move(1.1, lean=5, move=(0, 0, -3.2), hand_r=(0.6, 5.0, 0.0), hand_l=(-6.6, 6.3, 1.9)), rest(1.1)]),
    # 1 the heel of the right palm, straight from the heart
    STYLE + "/strike_1": (STANCE, False, [
        move(0.11, "smooth", turn=-38, lean=5, move=(0.4, -0.6, -3.4), hand_r=(3.8, 1.6, -2.4), hand_l=(-6.8, 6.2, 1.6), foot_l=(-2.8, 4.6, 0.8, 0)),
        move(0.06, "in", seen=2, turn=28, lean=14, side=-3, move=(-0.2, 2.6, -3.6), hand_r=(8.6, 6.4, 2.4), hand_l=(-5.8, 1.4, -2.6), foot_l=(-2.8, 6.8, 0, 0)),
        move(0.04, "line", turn=36, lean=15, hand_r=(9.4, 6.2, 2.8)),
        move(0.10, "smooth", lean=15), rest(0.35)]),
    # 2 the left palm rises under the chin
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.09, "smooth", seen=2, turn=44, lean=18, side=-6, move=(-0.4, 2.6, -5.0), hand_r=(7.0, 3.0, 0.0), hand_l=(-4.2, 1.8, -4.4)),
        move(0.05, "in", seen=1, turn=-22, lean=5, side=3, move=(0.2, 4.2, -2.2), hand_r=(3.4, 1.8, -2.8), hand_l=(-6.8, 6.4, 4.4), foot_l=(-2.6, 7.4, 0, 0), foot_r=(3.8, -2.4, 0, -45)),
        move(0.05, "line", seen=0, turn=-30, lean=1, move=(0.2, 4.4, -1.6), hand_l=(-7.2, 5.8, 5.8)),
        move(0.10, "smooth", lean=1), rest(0.36)]),
    # 3 the right elbow comes round, the fist folded on the heart, and meets the other palm
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.09, "smooth", seen=2, turn=-44, lean=8, side=2, move=(0.4, 4.0, -3.4), hand_r=(5.4, 2.0, 0.6), hand_l=(-6.0, 5.4, 2.4), foot_r=(3.6, 1.0, 1.4, -30)),
        move(0.05, "in", seen=3, turn=26, lean=14, side=-2, move=(0, 6.0, -4.2), hand_r=(2.6, 4.2, 2.0), hand_l=(-4.6, 4.8, 1.8), foot_r=(3.4, 7.6, 0, -5)),
        move(0.04, "line", turn=62, lean=16, side=-5, move=(0, 7.4, -4.6), hand_r=(0.4, 3.4, 2.2), hand_l=(-3.2, 4.0, 1.8), foot_l=(-3.2, 2.4, 0, 30)),
        move(0.10, "smooth", lean=16), rest(0.40)]),
    # 4 the left one falls from above
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.11, "smooth", seen=1, turn=40, lean=0, side=0, move=(0, 6.4, -1.8), hand_r=(3.0, 3.4, -0.8), hand_l=(-4.6, 2.6, 6.6), foot_l=(-3.0, 5.0, 2.2, 10)),
        move(0.05, "in", seen=4, turn=-20, lean=18, side=3, move=(0, 8.4, -5.0), hand_r=(4.2, 1.8, -2.6), hand_l=(-2.4, 4.2, 3.2), foot_l=(-2.8, 12.4, 0, 0)),
        move(0.04, "line", seen=5, turn=-54, lean=26, side=4, move=(0, 9.4, -6.4), hand_l=(-0.6, 3.4, 0.6), foot_r=(3.8, 4.0, 0, -50)),
        move(0.11, "smooth", lean=26), rest(0.42)]),
    # 5 the right shoulder, all the body behind it
    STYLE + "/strike_5": (STYLE + "/strike_4", False, [
        move(0.08, "smooth", seen=5, turn=4, lean=20, side=0, move=(0, 8.0, -6.4), hand_r=(3.0, -1.6, -3.4), hand_l=(-6.0, 2.4, -3.6), foot_r=(3.4, 8.0, 1.4, -15)),
        move(0.04, "in", seen=6, turn=56, lean=20, side=4, move=(0, 10.4, -6.2), hand_r=(1.6, -2.8, -5.4), hand_l=(-6.4, 2.6, -5.6), foot_r=(3.0, 16.0, 0, 0)),
        move(0.04, "line", turn=74, lean=23, side=7, move=(0, 12.0, -6.2), hand_r=(1.0, -3.2, -6.6), foot_l=(-3.4, 4.4, 0, 45)),
        move(0.11, "smooth", lean=23), rest(0.45)]),
    # 6 both hands go back to the hips, and both palms leave together
    STYLE + "/strike_6": (STYLE + "/strike_5", False, [
        move(0.20, "smooth", seen=3, turn=0, lean=2, side=0, move=(0, 8.0, -4.6), hand_r=(4.2, 1.6, -3.6), hand_l=(-4.2, 1.6, -3.6), foot_l=(-3.2, 13.0, 1.8, 0), foot_r=(3.8, 5.4, 0, -30)),
        move(0.05, "in", seen=5, lean=18, move=(0, 12.0, -5.6), hand_r=(3.4, 5.4, 0.4), hand_l=(-3.4, 5.4, 0.4), foot_l=(-3.2, 18.6, 0, 0)),
        move(0.04, "line", seen=6, lean=22, move=(0, 13.6, -6.0), hand_r=(3.2, 7.4, 2.4), hand_l=(-3.2, 7.4, 2.4)),
        move(0.07, "out", lean=24, move=(0, 13.9, -6.3)),
        move(0.24, "smooth", lean=24), rest(0.52)]),
    # heavy: the arm opens a great circle, one foot off the ground; the foot lands and the palm falls with it
    STYLE + "/heavy": (STANCE, False, [
        move(0.26, "smooth", seen=-1, turn=-46, lean=-6, side=3, move=(0.4, 0.2, -1.2), hand_r=(6.0, 2.4, 6.4), hand_l=(-6.6, 6.0, 1.6), foot_l=(-2.6, 3.0, 4.6, 0), foot_r=(3.8, -2.0, 0, -50)),
        move(0.14, "smooth", lean=-8, move=(0.4, -0.2, -0.8)),
        move(0.07, "in", seen=4, turn=4, lean=16, side=0, move=(0, 5.0, -5.0), hand_r=(6.4, 6.6, 3.4), hand_l=(-5.8, 2.0, -2.0), foot_l=(-3.0, 11.0, 0, 0)),
        move(0.05, "line", seen=6, turn=40, lean=26, side=-3, move=(0, 7.4, -6.4), hand_r=(9.0, 6.0, 1.2), hand_l=(-6.0, 0.4, -3.4), foot_r=(3.8, -1.4, 0, -40)),
        move(0.08, "out", lean=28, move=(0, 7.7, -6.9)),
        move(0.24, "smooth", lean=28), rest(0.48)]),
    # V: the foot sinks, one palm stands before the heart, and nothing moves any more: whoever strikes it is answered
    STYLE + "/martial": (STANCE, False, [
        move(0.15, "smooth", seen=1, turn=-10, lean=-2, move=(0, -0.4, -1.6), hand_r=(7.6, 3.6, 3.0), hand_l=(-6.6, 4.4, -2.0), foot_r=(4.2, -2.6, 2.4, -40)),
        move(0.05, "in", seen=2, turn=0, lean=6, move=(0, 0, -5.4), hand_r=(0.6, 6.4, 3.4), hand_l=(-4.6, 1.8, -3.6), foot_r=(5.0, -3.2, 0, -40), foot_l=(-3.6, 4.0, 0, 10)),
        move(0.05, "out", lean=7, move=(0, 0, -6.0)),
        move(0.80, "smooth", lean=6, move=(0, 0, -5.7)), rest(0.30)]),
    # what it gives back: the blow it took goes through the hips and comes out of the other hand
    STYLE + "/martial_answer": (STYLE + "/martial", False, [
        move(0.12, "smooth", seen=4, turn=-52, lean=10, side=4, move=(0.6, -1.0, -6.4), hand_r=(4.2, 0.8, -4.0), hand_l=(-6.0, 5.2, 2.6), foot_l=(-3.0, 5.0, 1.0, 0)),
        move(0.05, "in", seen=5, turn=4, lean=18, side=0, move=(0, 5.0, -5.6), hand_r=(7.8, 5.8, 1.0), hand_l=(-6.6, 1.8, -2.0), foot_l=(-3.0, 12.4, 0, 0)),
        move(0.05, "line", seen=6, turn=58, lean=20, side=-4, move=(0, 8.4, -6.2), hand_r=(10.4, 5.4, 2.8), hand_l=(-7.4, -1.6, -3.6), foot_r=(3.8, -3.6, 0, -40)),
        move(0.09, "out", lean=21, move=(0, 8.8, -6.8)),
        move(0.36, "smooth", lean=20), rest(0.46)]),
    # V held: the arms draw a wheel, eighteen hands open behind the back, and they leave one after the other; the last one with both palms
    STYLE + "/secret": (STANCE, False, [
        move(0.16, "smooth", seen=0, turn=0, lean=-6, nod=4, move=(0, -0.6, -1.6), hand_r=(8.6, 3.0, 6.2), hand_l=(-8.6, 3.0, 6.2)),
        move(0.14, "smooth", seen=2, lean=4, nod=0, move=(0, 0, -4.4), hand_r=(1.2, 5.6, 0.6), hand_l=(-1.2, 5.6, 0.6), foot_r=(4.2, -3.6, 0, -40), foot_l=(-3.2, 4.8, 0, 0)),
        *volley(),
        move(0.18, "smooth", seen=4, turn=0, lean=0, side=0, move=(0, 1.8, -5.2), hand_r=(4.4, 1.4, -3.4), hand_l=(-4.4, 1.4, -3.4), foot_l=(-3.0, 6.0, 2.4, 0)),
        move(0.05, "in", seen=6, lean=18, move=(0, 7.0, -6.0), hand_r=(3.4, 5.4, 0.8), hand_l=(-3.4, 5.4, 0.8), foot_l=(-3.2, 13.4, 0, 0)),
        move(0.04, "line", seen=7, lean=24, move=(0, 9.4, -6.6), hand_r=(3.0, 7.6, 2.6), hand_l=(-3.0, 7.6, 2.6)),
        move(0.09, "out", lean=26, move=(0, 9.8, -7.0)),
        move(0.36, "smooth", lean=26), rest(0.50)]),
}
# the same, whose last hand goes much farther: only what it does around it is not the same
ANIMS[STYLE + "/secret_unity"] = ANIMS[STYLE + "/secret"]
# the same as what gives a blow back, when none came
ANIMS[STYLE + "/martial_lesser"] = ANIMS[STYLE + "/martial_answer"]
SECRETS = (STYLE + "/secret", STYLE + "/secret_unity")

BASES = [(PLAIN, STYLE)]
FISTS = {STYLE + "/" + name: hands for name, hands in {
    "strike_1": "r", "strike_2": "l", "strike_3": "r", "strike_4": "l", "strike_5": "r", "strike_6": "rl", "heavy": "r", "martial_answer": "r", "martial_lesser": "r", "secret": "r", "secret_unity": "r"}.items()}
PIERCES = {*FISTS, STYLE + "/martial"}
HOLDS = {STYLE + "/heavy": 1}
STOMPS = {STYLE + "/strike_3": [0.14], STYLE + "/strike_4": [0.16], STYLE + "/strike_5": [0.12], STYLE + "/strike_6": [0.25], STYLE + "/heavy": [0.47], STYLE + "/martial": [0.20],
          STYLE + "/martial_answer": [0.17], STYLE + "/martial_lesser": [0.17], **{name: [round(LAST + 0.23, 2)] for name in SECRETS}}
CUTS = {name: (BEGINS, BEGINS + BEAT) for name in SECRETS}
SWINGS = {name: [*({"from": round(BEGINS + BEAT * i, 2), "to": round(BEGINS + BEAT * (i + 1), 2), "fists": "rl"[i % 2]} for i in range(1, len(HEIGHTS))),
                 {"from": round(LAST + 0.18, 2), "to": round(LAST + 0.27, 2), "fists": "rl"}] for name in SECRETS}


def palm(at, size, far, ahead=1.4, up=1.35, roll=0):
    """A hand of light leaves the one that strikes. @param far how far it goes, in blocks @param roll which way its fingers lean, in degrees"""
    return {"at": round(at, 2), "kind": "palm", "size": size, "far": far, "ahead": ahead, "up": up, "roll": roll}


def quake(at, size, ahead):
    return {"at": round(at, 2), "kind": "quake", "size": size, "ahead": ahead}


def ripple(at, size, ahead, broken):
    """The ground is struck: a wave runs in it. @param size how far @param broken how far it cracks"""
    return [{"at": round(at, 2), "kind": "ripple", "size": size, "ahead": ahead}, quake(at, broken, ahead)]


def gust(at, size, ahead=0.9, up=1.2, climb=0):
    """The air that a blow pushes."""
    return {"at": round(at, 2), "kind": "wave", "size": size, "ahead": ahead, "up": up, **({"climb": climb} if climb else {})}


def pair(at, size, far, up=1.35):
    """Two that leave side by side."""
    return [palm(at, size, far, up=up, roll=roll) for roll in (-9, 9)]


HALO = {"at": 0.14, "kind": "hands", "size": 1.7, "far": 3.4, "up": 1.5, "delay": round(BEGINS - 0.14, 2), "beat": BEAT}
STEPS = [quake(BEGINS + BEAT * i, 0.8 + 0.07 * i, 1.4 + 0.08 * i) for i in (2, 7, 12)]
# the blows of the fists stay close: the ground cracks and the air is pushed. The waves are for what is gathered, the hands for the Qi
SHOCKS = {
    STYLE + "/strike_1": [gust(0.16, 0.8)],
    STYLE + "/strike_2": [gust(0.16, 0.8)],
    STYLE + "/strike_3": [quake(0.16, 0.9, 0.8), gust(0.16, 1.5)],
    STYLE + "/strike_4": [quake(0.18, 1.5, 1.4), gust(0.18, 1.2, ahead=1.4, up=0.5)],
    STYLE + "/strike_5": [quake(0.12, 1.0, 0.6), gust(0.12, 2.2, ahead=0.7)],
    STYLE + "/strike_6": [quake(0.27, 2.0, 1.0), gust(0.27, 2.8, ahead=1.2, up=1.35)],
    STYLE + "/heavy": ripple(0.50, 5.0, 1.6, 2.4),
    STYLE + "/ender_rise": [quake(0.40, 1.5, 1.4), gust(0.40, 2.0, ahead=1.4, up=0.6, climb=78)],
    STYLE + "/ender_repel": [quake(0.42, 1.6, 1.0), gust(0.42, 2.5, ahead=1.2, up=1.35)],
    STYLE + "/air_slam": ripple(0.28, 4.0, 0.8, 2.0),
    STYLE + "/martial": ripple(0.20, 2.4, 0.2, 2.4),
    STYLE + "/martial_answer": [quake(0.20, 2.4, 1.2), palm(0.20, 2.7, 11.0, up=2.4)],
    STYLE + "/martial_lesser": [quake(0.20, 1.6, 1.0), gust(0.20, 3.4, ahead=1.4, up=1.5)],
    STYLE + "/secret": [HALO, *STEPS, quake(LAST + 0.25, 2.6, 1.6), *pair(LAST + 0.25, 2.4, 8.0, up=2.2)],
    STYLE + "/secret_unity": [HALO, *pair(LAST + 0.25, 3.0, 11, up=2.6), quake(2.30, 2.4, 2.0), quake(2.40, 2.8, 4.8), quake(2.50, 3.2, 8.0)],
}
