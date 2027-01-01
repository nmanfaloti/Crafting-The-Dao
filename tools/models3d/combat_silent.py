"""
The silent lightning, the style of Dongying, at the katana. Standing, the blade asleep: they draw, and it is already home. Nobody saw the cut; it
opens later. It shares its scabbard with the sheathed lightning (combat_katana.py): what is not told here comes from it.
"""
from combat_katana import DRAWN, SHEATHES as OLD_SHEATHES, STANCE as BLADE_OUT, crouch, held, sheathing, thread, spark
from combat_moments import move, rest

STYLE = "katana/silent"
BASES = (("katana/lightning", STYLE),)

# standing, sideways, the thumb on the guard; nothing says that they are about to move
STANDS = dict(turn=46, lean=6, side=0, nod=2, move=(-0.2, 0, -1.4), foot_r=(2.2, 3.4, 0, 0), foot_l=(-2.4, -2.8, 0, 55))
SHEATHED = {**BLADE_OUT, **held(STANDS)}
FREE = {**DRAWN}


def stands(**changes):
    return {**STANDS, **changes}


def home(body, bring=0.10, slide=0.12):
    """Quick as the blow was: one hardly sees that it was out."""
    return sheathing(body, bring, slide)


def step(way, **changes):
    """The same body, further ahead."""
    return stands(move=(-0.2, way, -1.8), foot_r=(2.2, 3.4 + way, 0, 0), foot_l=(-2.4, -2.8 + way, 0, 55), **changes)


# the secret, in seconds: the bow, then the blade that goes home, and the click
BOWS, CLICKS = 0.55, 1.20

ANIMS = {
    STYLE + "/stance": (SHEATHED, True, [move(1.6, lean=7.5, move=(-0.2, 0, -1.8)), rest(1.6)]),
    # 1 from the scabbard to the sky, one hand, the front knee barely bent
    STYLE + "/strike_1": (SHEATHED, False, [
        move(0.12, "smooth", **held(stands(turn=58, lean=14, move=(-0.4, 0.4, -3.4)))),
        move(0.05, "in", seen=5, turn=16, lean=12, move=(0, 2.6, -3.0), hand_r=(5.0, 8.4, -2.0), blade=(-0.30, 0.92, -0.24), edge=(0.6, 0.35, 0.72), foot_r=(2.6, 8.4, 0.8, -5), **FREE),
        move(0.05, "line", seen=1, turn=-26, lean=2, side=10, move=(0.4, 4.6, -2.4), hand_r=(10.2, 5.4, 5.8), blade=(0.62, 0.36, 0.70), edge=(0.5, -0.86, 0.1), foot_r=(3.0, 10.4, 0, -5), foot_l=(-2.8, -1.4, 0, 45)),
        move(0.05, "out", seen=0, turn=-40, lean=-2, side=13, hand_r=(11.6, 2.2, 7.2), blade=(0.74, -0.16, 0.65), edge=None),
        *home(step(6.0)), rest(0.30)]),
    # 2 they turn their back, and the cut comes from the other side, flat
    STYLE + "/strike_2": (STYLE + "/strike_1", False, [
        move(0.12, "smooth", spin=110, **held(step(7.0, turn=60, lean=12))),
        move(0.05, "in", seen=5, spin=290, turn=8, lean=12, move=(0, 9.0, -2.8), hand_r=(5.0, 8.4, -1.2), blade=(-0.34, 0.94, 0.02), edge=(0.94, 0.34, 0), foot_r=(2.8, 13.0, 0.8, -5), foot_l=(-2.8, 5.0, 0.8, 30), **FREE),
        move(0.05, "line", seen=5, spin=360, turn=-46, lean=12, side=8, move=(0.4, 11.4, -3.2), hand_r=(11.8, 5.4, 1.0), blade=(0.93, 0.36, 0.08), edge=(0.36, -0.93, 0), foot_r=(3.2, 17.0, 0, -5), foot_l=(-3.0, 6.0, 0, 45)),
        move(0.05, "out", turn=-58, side=10, hand_r=(12.8, 2.6, 1.2), blade=(0.93, -0.35, 0.10), edge=None),
        *home(step(12.0)), rest(0.30)]),
    # 3 down on the back knee, the cut at the height of the knees
    STYLE + "/strike_3": (STYLE + "/strike_2", False, [
        move(0.12, "smooth", **held(step(12.6, turn=60, lean=30))),
        move(0.05, "in", seen=10, turn=12, lean=34, move=(0, 14.0, -8.6), hand_r=(5.0, 7.8, -3.0), blade=(-0.34, 0.93, -0.14), edge=(0.93, 0.34, 0), foot_r=(3.2, 20.0, 0.4, -5), foot_l=(-3.2, 8.4, 0, 20), **FREE),
        move(0.05, "line", seen=10, turn=-50, lean=30, side=6, move=(0.4, 15.6, -9.2), hand_r=(11.4, 5.4, -2.0), blade=(0.93, 0.34, -0.12), edge=(0.34, -0.94, 0), foot_r=(3.6, 21.6, 0, -8)),
        move(0.05, "out", turn=-64, hand_r=(12.4, 2.4, -1.6), blade=(0.90, -0.42, -0.08), edge=None),
        *home(crouch(move=(-0.2, 15.6, -7.4), foot_r=(3.0, 21.6, 0, -5), foot_l=(-3.2, 8.6, 0, 40))), rest(0.30)]),
    # 4 they rise from there, and are already behind the enemy; the last cut crosses the whole body
    STYLE + "/strike_4": (STYLE + "/strike_3", False, [
        move(0.16, "smooth", **held(crouch(turn=62, lean=40, move=(-0.6, 15.0, -8.6), foot_r=(3.0, 21.6, 0, -5), foot_l=(-3.4, 8.6, 0, 50)))),
        move(0.12, "smooth"),
        move(0.05, "in", seen=7, turn=8, lean=26, nod=0, move=(0, 23.0, -5.4), hand_r=(5.0, 8.4, -2.4), blade=(-0.32, 0.92, -0.22), edge=(0.70, 0.32, 0.64), foot_r=(3.0, 30.0, 1.4, -5), **FREE),
        move(0.05, "line", seen=2, turn=-50, lean=10, side=14, move=(0.6, 28.0, -5.0), hand_r=(11.2, 4.8, 4.8), blade=(0.74, 0.36, 0.57), edge=(0.5, -0.86, 0.1), foot_r=(3.6, 35.0, 0, -5), foot_l=(-3.6, 16.0, 0, 45)),
        move(0.07, "out", seen=1, turn=-68, lean=5, side=18, hand_r=(12.2, 1.0, 6.4), blade=(0.80, -0.36, 0.48), edge=None),
        move(0.16, "smooth", lean=6), *home(step(26.0), 0.14, 0.18), rest(0.32)]),
    # heavy: they bow their head, breathe out; three cuts in one, that nobody can count
    STYLE + "/heavy": (SHEATHED, False, [
        move(0.24, "smooth", **held(stands(turn=62, lean=24, nod=-14, move=(-0.6, -0.8, -4.6), foot_l=(-3.0, -5.0, 0, 60)))),
        move(0.18, "smooth"),
        move(0.05, "in", seen=6, turn=6, lean=20, nod=0, move=(0, 5.6, -4.6), hand_r=(5.0, 8.4, -1.4), blade=(-0.34, 0.94, 0.04), edge=(0.94, 0.34, 0), foot_r=(3.0, 13.0, 1.0, -5), **FREE),
        move(0.06, "line", seen=5, turn=-54, lean=16, side=12, move=(0.6, 9.6, -5.2), hand_r=(12.0, 5.0, 2.6), blade=(0.90, 0.36, 0.24), edge=(0.38, -0.92, 0), foot_r=(3.6, 18.0, 0, -5), foot_l=(-3.6, -1.0, 0, 45)),
        move(0.08, "out", seen=4, turn=-72, side=17, hand_r=(13.0, 1.4, 3.4), blade=(0.86, -0.42, 0.28), edge=None),
        move(0.24, "smooth", lean=15), *home(step(7.0), 0.16, 0.20), rest(0.40)]),
    # V: a bend of the knee and there is nobody there; they stand behind, and the blade is home
    STYLE + "/martial": (SHEATHED, False, [
        move(0.12, "smooth", **held(crouch(turn=58, lean=40, move=(-0.6, -1.0, -8.0), foot_l=(-3.6, -7.0, 0, 55)))),
        move(0.05, "in", seen=8, turn=8, lean=36, nod=-4, move=(0, 4.6, -6.6), hand_r=(5.0, 8.4, -1.8), blade=(-0.34, 0.94, 0.0), edge=(0.94, 0.34, 0), foot_r=(3.0, 12.0, 1.6, -5), **FREE),
        move(0.09, "line", seen=7, turn=-52, lean=22, side=8, move=(0.4, 5.0, -5.4), hand_r=(12.0, 5.2, 1.2), blade=(0.93, 0.36, 0.06), edge=(0.36, -0.93, 0), foot_r=(3.2, 11.0, 0, -5), foot_l=(-3.2, -3.0, 0, 40)),
        move(0.08, "out", turn=-64, side=10, hand_r=(13.0, 2.0, 1.4), blade=(0.91, -0.40, 0.10), edge=None),
        *home(step(3.0), 0.12, 0.14), rest(0.34)]),
    # V held: they turn their back to all, straighten up, and the blade slides home without hurry. The click, and everything opens
    STYLE + "/secret": (SHEATHED, False, [
        move(0.14, "smooth", spin=60, seen=2, turn=6, lean=2, move=(0, 0.6, -0.6), hand_r=(9.6, 7.0, 0.6), blade=(0.50, 0.82, 0.28), edge=None, foot_r=(2.4, 4.0, 0.6, 0), **FREE),
        move(0.18, "out", spin=180, seen=0, turn=-20, lean=-2, side=3, hand_r=(12.0, 2.6, 0.4), blade=(0.90, 0.36, -0.24), foot_r=(2.6, 2.6, 0, -10), foot_l=(-2.4, -2.6, 0, 30)),
        move(BOWS - 0.32, "smooth", **held(stands(turn=20, lean=0, nod=-10, move=(0, 0, -0.6)), hand=(9.0, 7.6, -3.0), axis=(-0.90, -0.36, -0.24), deep=0.30, left=14.0)),
        move(CLICKS - BOWS - 0.08, "smooth", **held(stands(turn=28, lean=4, nod=-22, move=(0, 0, -1.2)), deep=0.88)),
        move(0.08, "in", **held(stands(turn=32, lean=5, nod=-24, move=(0, 0, -1.4)))),
        move(0.40, "smooth", nod=-26), move(0.22, "smooth", spin=360, **held(STANDS)), rest(0.10)]),
}

SHEATHES = ("strike_1", "strike_2", "strike_3", "strike_4", "heavy", "martial")
# those that already come one upon the other
FLOWS = ("strike_1", "strike_2", "strike_3")
# a blow may be followed before the blade is home
RESTS = {**{f"{STYLE}/{name}": -4 for name in (*OLD_SHEATHES, *SHEATHES, "execution") if name not in FLOWS}, **{f"{STYLE}/{name}": -3 for name in FLOWS}}
CUTS = {STYLE + "/secret": (CLICKS - 0.05, CLICKS)}
SLASHES = {STYLE + "/martial": 1.5}
GRIPS = {STYLE + "/stance": dict(hand=[0.16, -0.50, -0.82], blade=[-0.70, -0.30, 0.64], edge=[0, 1, 0], elbow=[0.72, -0.84, -0.02], apart=0.26)}


def water(at, size, roll, up=1.1, ahead=0.0, wide=190):
    """What the blow would have been, for a breath: a wide blue cut behind the hair of light."""
    return {"at": at, "kind": "crescent", "size": size, "ahead": ahead, "up": up, "roll": roll, "arc": wide}


SHOCKS = {
    STYLE + "/strike_1": [thread(0.19, 3.8, 70), water(0.18, 3.0, 70)],
    STYLE + "/strike_2": [thread(0.19, 4.0, 0), water(0.18, 3.2, 0)],
    STYLE + "/strike_3": [thread(0.19, 4.2, 0, up=0.6), water(0.18, 3.4, 0, 0.6)],
    STYLE + "/strike_4": [spark(0.27, 0.35), thread(0.35, 5.6, 50), water(0.34, 4.6, 50)],
    STYLE + "/heavy": [spark(0.40, 0.45), thread(0.48, 5.0, 0), thread(0.49, 5.0, 40), thread(0.50, 6.0, 140), water(0.47, 5.2, 0), water(0.49, 5.0, 40), water(0.51, 5.0, 140), {"at": 0.58, "kind": "hung_cuts", "size": 2.9, "ahead": 0.0, "up": 1.5, "far": 8.0, "delay": 0.6}],
    STYLE + "/martial": [thread(0.22, 7.6, 0, up=1.0, arc=0, ahead=-7.0), water(0.20, 4.2, 0), spark(0.56, 0.35)],
    STYLE + "/secret": [spark(BOWS, 0.3), spark(CLICKS, 1.0), {"at": CLICKS, "kind": "wave", "size": 1.8, "ahead": 1.0, "up": 1.0}],
}
