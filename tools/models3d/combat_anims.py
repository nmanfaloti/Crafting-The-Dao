"""
The movements of the fight, told moment by moment, and their export for the game.

    python tools/models3d/combat_anims.py            writes assets/ctdmod/combat_anim/*.json
    ... combat_anims.py sword/swallow                only the names that start so
    combat_stage.py                                  shows them in Blender

A moment only tells what changes from the one before. The body leads: a moment says how far the chest turns to the left (`turn`) and
leans ahead (`lean`), where the fists are IN FRONT OF THE CHEST, from the middle of the shoulders, and where the blade points for
someone who watches. combat_rig.py finds how the joints of a person get there, and between two moments it is the joints that move:
an arm cannot take a shape that nobody could. `exact` turns the handle in the fist until the
edge is right where it is told; "free" for a weapon with a single edge, always told, that its style holds so in all it does. `seen` is for the one who makes the movement: how much higher they see their hands, when the
body goes down so low that they would be under the screen. `spin` and `flip` turn the whole body as one piece, feet and weapon too: all the
rest is told as if it did not turn. A movement ends them on a whole turn. `sheath` tells how deep the blade is in its scabbard, 0 to 1; a
moment that tells the blade without it is drawn. Frame: x right, y ahead, z up, pixels.
"""
import json
import math
import multiprocessing
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import combat_rig as rig  # noqa: E402
import combat_air as air  # noqa: E402
import combat_answers as answers  # noqa: E402
import combat_enders as enders  # noqa: E402
import combat_rouse as rouse  # noqa: E402
import combat_secrets as secrets  # noqa: E402
import combat_fist as fist  # noqa: E402
import combat_spear as spear  # noqa: E402
import combat_swallow as swallow  # noqa: E402
import combat_bow as bow  # noqa: E402
import combat_daggers as daggers  # noqa: E402
import combat_katana as katana  # noqa: E402
import combat_silent as silent  # noqa: E402
import combat_left as left  # noqa: E402
import combat_scythe as scythe  # noqa: E402
import combat_pair as pair  # noqa: E402
import combat_plum as plum  # noqa: E402
import combat_tiger as tiger  # noqa: E402
import combat_arhat as arhat  # noqa: E402
import combat_taiji as taiji  # noqa: E402
import combat_family as family  # noqa: E402
import combat_hidden_hands as hidden_hands  # noqa: E402
import combat_emperor as emperor  # noqa: E402
import combat_demon as demon  # noqa: E402
import combat_seven_stars as seven_stars  # noqa: E402
from combat_inherit import inherit  # noqa: E402
from combat_moments import move, rest  # noqa: E402

RATE = 60
PROCESSES = 4
FINE = 4                                                            # moments between two frames, to smooth them
SOFT = 0.022                                                        # seconds: how much the corners between two moments are rounded
STEP = 0.22                                                         # height of a step, for its length
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "ctdmod", "combat_anim")

# how a moment is reached from the one before
EASE = {
    "smooth": lambda k: k * k * (3 - 2 * k),
    "in": lambda k: k * k,                                          # gathers speed: into a blow
    "out": lambda k: 1 - (1 - k) ** 3,                              # dies down: after a blow
    "line": lambda k: k,
}
# in a blow the hips go first, then the arm; the wrist lets the blade go last
LEAD, LAG = 1.25, 1.35
# what a pose need not tell. along: how far behind the middle of the weapon the right fist is; apart: how far ahead of it, on the weapon,
# the left one is when it holds it too, or behind it on the handle of a sword
# pull: how far behind the grip of a bow the other hand holds its string, or 0 if it does not; see combat_left.py
USUAL = dict(along=0.0, apart=-2.6, spin=0.0, flip=0.0, sheath=0.0, pull=0.0)
# a blade that has just left its scabbard
BARE = dict(sheath=0.0, apart=USUAL["apart"], exact=False)
# how far from the fist a blade cuts
CUTS_AT = 16.0

# en garde with a sword: left foot ahead, the blade towards the enemy, the left hand on guard before the chest
SWORD_STANCE = dict(
    turn=-24, lean=5, side=0, nod=0, move=(0, 0, -1.0),
    hand_r=(4.0, 6.0, -5.5), blade=(-0.15, 0.85, 0.5), edge=None, hand_l=(-3.6, 5.6, -4.5), both=0.0, seen=0.0, exact=False,
    foot_r=(3.4, -3.4, 0, -45), foot_l=(-2.4, 3.2, 0, 0))

# where a movement may wait, as a number of moments: the blow gathered, before it falls
HOLDS = {"sword/heavy": 2, **swallow.HOLDS, **spear.HOLDS, **fist.HOLDS, **enders.HOLDS, **secrets.HOLDS}
# blows that go straight in: no way to turn the edge to
PIERCES = {*swallow.PIERCES, *spear.PIERCES, *fist.PIERCES, *answers.PIERCES, *enders.PIERCES, *air.PIERCES, *secrets.PIERCES}
# when a foot falls so hard that the ground flies, in seconds
STOMPS = {**spear.STOMPS, **fist.STOMPS, **answers.STOMPS, **enders.STOMPS, **rouse.STOMPS, **secrets.STOMPS}
# when the blow of a movement is, if it is not its first one
CUTS = {**swallow.CUTS, **secrets.CUTS}
# what a movement does around it, and its other blows: see Shock.java and Swing.java
SHOCKS = {**swallow.SHOCKS, **spear.SHOCKS, **fist.SHOCKS, **enders.SHOCKS, **rouse.SHOCKS, **air.SHOCKS, **secrets.SHOCKS}
SWINGS = {**swallow.SWINGS, **spear.SWINGS, **fist.SWINGS, **secrets.SWINGS}
# the movements that are blows, by what is in their name
BLOWS = ("strike", "heavy", "martial", "counter", "ender", "air", "secret", "finale")
# the hands that strike with what they wear
FISTS = {**fist.FISTS, **answers.FISTS, **enders.FISTS, **air.FISTS, **secrets.FISTS}
# for a stance: how the one who takes it sees their weapon, in blocks from the eyes: x right, y up, z back. See Grip.java
GRIPS = {**swallow.GRIPS, **spear.GRIPS}
IMPACTS = {**spear.IMPACTS}
SLASHES = {**swallow.SLASHES}

# the weapons that tell all of theirs in one place
WEAPONS = (katana, scythe, daggers, bow, plum, tiger, arhat, taiji, family, hidden_hands, emperor, demon, seven_stars, silent)
# the moment from which a movement goes back to rest, when that takes more than the last one; and the weapons that only cut with one edge
RESTS, ONE_EDGE = {}, set()
# where only the head turns
# how much further than usual the hands are for who makes the movement, in blocks, by the beginning of its name
AWAY = {}
TABLES = ("RESTS", "ONE_EDGE", "AWAY", "HOLDS", "PIERCES", "STOMPS", "CUTS", "SHOCKS", "SWINGS", "FISTS", "GRIPS", "IMPACTS", "SLASHES")
for weapon in WEAPONS:
    for table in TABLES:
        globals()[table].update(getattr(weapon, table, ()))

COMBOS = {"sword/combo": ["sword/strike_1", "sword/strike_2", "sword/strike_3", "sword/strike_4"]}

# name: (first pose, or the movement it follows, or a movement and which of its moments; loops; moments). The length of a moment is the time it takes to reach it.
ANIMS = {
    "sword/stance": (SWORD_STANCE, True, [
        move(1.0, lean=6.5, move=(0, 0, -1.3), hand_r=(4.0, 5.9, -5.8), hand_l=(-3.6, 5.5, -4.8)),
        rest(1.0),
    ]),
    # Wide, low and bent: the body coils far away from the blow, all of it goes in a flash, and it stays an instant where it ended.
    # The left hand always has something to do: it pushes the handle in the blows of strength, and when the chest opens it goes the way
    # opposite to the blade, as a counterweight. The blade prolongs the arm where a blow ends: a wrist does not fold back.
    # First, both hands: from above the right shoulder down to the left foot, the chest over the front knee.
    "sword/strike_1": (SWORD_STANCE, False, [
        move(0.17, "smooth", turn=-58, lean=-4, side=8, move=(1.6, -2.4, -2.2), hand_r=(5.2, 4.4, 4.0), blade=(0.35, -0.70, 0.62), both=1.0,
             foot_l=(-2.6, 3.4, 0.9, 0), foot_r=(3.8, -4.4, 0, -60)),
        move(0.07, "in", turn=-4, lean=20, side=-4, move=(-0.4, 1.6, -3.0), hand_r=(2.6, 8.8, 0.0), blade=(0.05, 0.90, 0.42), edge=(-0.4, 0.4, -0.8),
             foot_l=(-3.2, 6.4, 0, 5), foot_r=(3.8, -4.4, 0, -40)),
        move(0.06, "line", turn=32, lean=28, side=-10, move=(-1.2, 3.0, -4.2), hand_r=(1.0, 8.0, -4.2), blade=(-0.58, 0.68, -0.45), edge=(-0.6, -0.1, -0.8)),
        move(0.08, "out", turn=46, lean=31, side=-13, move=(-1.5, 3.3, -4.6), hand_r=(0.4, 7.4, -5.2), blade=(-0.84, 0.30, -0.45), edge=None),
        move(0.24, "smooth", turn=48, lean=31, move=(-1.6, 3.2, -4.7), hand_r=(0.3, 7.2, -5.4)),
        rest(0.36),
    ]),
    # From there up to the sky, both hands still: the legs unbend, and the fists end above the right shoulder.
    "sword/strike_2": ("sword/strike_1", False, [
        move(0.13, "smooth", turn=54, lean=30, side=-13, move=(-1.8, 3.0, -5.2), hand_r=(0.0, 6.8, -5.8), blade=(-0.90, 0.10, -0.42), both=1.0),
        move(0.07, "in", turn=14, lean=12, side=-4, move=(-0.6, 2.4, -2.8), hand_r=(2.0, 8.2, -2.0), blade=(-0.10, 0.99, 0.05), edge=(0.35, 0.05, 0.93),
             foot_r=(3.4, -3.0, 0.6, -35)),
        move(0.06, "line", turn=-20, lean=-3, side=5, move=(0.4, 1.4, -0.9), hand_r=(3.4, 6.8, 4.4), blade=(0.28, 0.45, 0.85), edge=(0.3, -0.85, 0.4),
             foot_r=(3.2, -2.6, 0, -50)),
        move(0.08, "out", turn=-34, lean=-8, side=8, move=(0.7, 1.0, -0.6), hand_r=(3.8, 5.6, 6.0), blade=(0.42, 0.0, 0.91), edge=None),
        move(0.24, "smooth", turn=-36, lean=-7, move=(0.7, 0.9, -0.8), hand_r=(3.8, 5.4, 6.0)),
        rest(0.34),
    ]),
    # A great flat cut: the right leg passes in front and the body goes down on it.
    "sword/strike_3": ("sword/strike_2", False, [
        move(0.15, "smooth", turn=-62, lean=6, side=8, move=(1.4, -0.8, -3.2), hand_r=(5.4, 5.2, 0.2), blade=(0.80, -0.55, 0.22), both=1.0, foot_l=(-2.8, 4.2, 0, 10)),
        move(0.08, "in", turn=-6, lean=18, side=-4, move=(-0.6, 3.0, -3.4), hand_r=(2.8, 9.0, -1.4), blade=(0.25, 0.97, 0.0), edge=(-0.95, 0.3, 0),
             foot_l=(-3.0, 4.0, 0, 30), foot_r=(4.0, 0.4, 1.6, -15)),
        move(0.07, "line", turn=44, lean=25, side=-12, move=(-0.6, 5.0, -4.4), hand_r=(0.8, 8.4, -2.6), blade=(-0.80, 0.60, 0.0), edge=(-0.46, -0.88, 0),
             foot_l=(-3.4, 1.0, 0, 50), foot_r=(3.4, 7.6, 0.6, 5)),
        move(0.09, "out", turn=60, lean=27, side=-15, move=(-0.4, 5.2, -5.0), hand_r=(0.2, 7.8, -3.2), blade=(-0.99, 0.10, 0.0), edge=None,
             foot_l=(-3.6, -1.4, 0, 55), foot_r=(3.0, 9.4, 0, 10)),
        move(0.24, "smooth", turn=62, lean=26, move=(-0.4, 5.1, -5.1), hand_r=(0.1, 7.6, -3.4)),
        rest(0.42),
    ]),
    # Both hands wind it up at the left hip, then the chest opens at once: the right arm throws the blade to the right, the left one flies the other way.
    "sword/strike_4": ("sword/strike_3", False, [
        move(0.18, "smooth", turn=62, lean=32, side=-6, move=(-1.2, 1.6, -5.4), hand_r=(-0.8, 6.0, -5.2), blade=(-0.90, -0.40, -0.10), both=1.0,
             foot_l=(-3.2, -2.6, 0, 45), foot_r=(2.8, 5.0, 0, 5)),
        move(0.11, "smooth", turn=68, lean=34, move=(-1.4, 1.2, -5.8), hand_r=(-1.2, 5.6, -5.2), both=1.0, seen=7.5),
        move(0.08, "in", turn=8, lean=22, side=2, move=(0.2, 4.6, -4.6), hand_r=(3.2, 8.8, -2.4), blade=(-0.10, 0.99, 0.06), edge=(0.95, 0.1, 0.25), both=0.2,
             hand_l=(-5.6, 5.8, -4.0), foot_r=(3.0, 9.0, 1.2, 0)),
        move(0.08, "line", turn=-42, lean=24, side=14, move=(1.0, 6.0, -5.6), hand_r=(10.6, 6.4, -0.8), blade=(0.90, 0.40, 0.14), edge=(0.4, -0.9, 0), hand_l=(-10.8, 4.6, -5.4),
             foot_l=(-3.4, -5.6, 0, 40), foot_r=(3.4, 11.0, 0, 0)),
        move(0.09, "out", turn=-58, lean=27, side=20, move=(1.4, 6.2, -6.2), hand_r=(13.0, 2.8, -0.6), blade=(0.92, -0.34, 0.18), edge=None, hand_l=(-12.0, 1.2, -6.4)),
        move(0.20, "smooth", turn=-60, lean=26, move=(1.4, 6.1, -6.3), hand_l=(-11.8, 0.8, -6.8)),
        rest(0.50),
    ]),
    # both hands, from above the head: made to break a guard
    "sword/heavy": (SWORD_STANCE, False, [
        move(0.34, "smooth", turn=-16, lean=-14, nod=6, move=(0.8, -2.6, -1.4), hand_r=(1.6, 4.2, 6.8), blade=(0.05, -0.55, 0.84), both=1.0, foot_l=(-2.2, 1.8, 2.2, 0)),
        move(0.10, "smooth", lean=-12, move=(0.8, -2.5, -1.1), hand_r=(1.6, 3.6, 7.0), blade=(0.05, -0.68, 0.73)),
        move(0.09, "in", turn=-8, lean=10, nod=0, move=(0, 2.0, -1.8), hand_r=(1.4, 8.4, 1.6), blade=(0, 0.8, 0.6), edge=(0, 0.6, -0.8), foot_l=(-2.2, 6.4, 0, 0)),
        move(0.06, "line", turn=-4, lean=32, nod=-8, move=(0, 4.0, -4.6), hand_r=(1.2, 7.4, -5.0), blade=(0, 0.95, -0.3), edge=(0, -0.3, -0.95), foot_l=(-2.8, 8.4, 0, 0), foot_r=(3.6, -4.6, 0, -40)),
        move(0.08, "out", turn=-2, lean=37, move=(0, 4.4, -5.4), hand_r=(1.2, 6.8, -5.8), blade=(0, 0.92, -0.38), edge=None),
        move(0.17, "smooth", lean=36, move=(0, 4.3, -5.5)),
        rest(0.46),
    ]),
    # the blade before the body as a bar, its flat to the blows, the left palm behind it far from the handle: two supports for the shock
    "sword/guard": (SWORD_STANCE, False, [
        move(0.12, "out", turn=-10, lean=4, move=(0, -0.6, -1.6), hand_r=(4.6, 8.0, -4.2), blade=(-0.72, 0.04, 0.69), edge=(-0.69, 0, -0.72), exact=True, hand_l=(-2.2, 4.2, 3.2)),
        move(0.40, "smooth", move=(0, -0.7, -1.8)),
    ]),
    # beats the blow away to the left, sharp, then holds an instant
    "sword/deflect_1": ("sword/guard", False, [
        move(0.05, "in", turn=2, lean=6, move=(-0.2, 0.6, -1.5), hand_r=(2.4, 8.2, -2.6), blade=(-0.35, 0.55, 0.76), edge=None, exact=False, hand_l=(-5.0, 5.4, -4.0)),
        move(0.05, "line", turn=14, lean=7, move=(-0.4, 0.9, -1.6), hand_r=(1.2, 8.4, -2.0), blade=(-0.68, 0.45, 0.6), hand_l=(-6.0, 4.6, -4.8)),
        move(0.14, "out", turn=18, hand_r=(0.8, 8.2, -2.2), blade=(-0.76, 0.38, 0.55)),
        rest(0.26),
    ]),
    # the same to the right, for the blow that comes after
    "sword/deflect_2": ("sword/guard", False, [
        move(0.05, "in", turn=-28, lean=3, move=(0.3, 0.2, -1.4), hand_r=(4.6, 7.6, -2.8), blade=(0.0, 0.5, 0.88), edge=None, exact=False, hand_l=(-3.6, 6.4, -3.0)),
        move(0.05, "line", turn=-40, lean=2, move=(0.7, 0.2, -1.5), hand_r=(6.4, 6.8, -1.6), blade=(0.42, 0.42, 0.8), hand_l=(-3.6, 6.2, -3.4)),
        move(0.14, "out", turn=-44, hand_r=(6.9, 6.4, -1.5), blade=(0.52, 0.34, 0.78)),
        rest(0.26),
    ]),
    # the blow is stopped on the blade, almost flat across and higher, the left palm pushing back; the shock bends the arms and slides the body
    "sword/guard_hit": ("sword/guard", False, [
        move(0.05, "in", turn=-8, lean=-3, move=(0.1, -2.1, -2.6), hand_r=(5.4, 8.8, -0.4), blade=(-0.93, 0.0, 0.36), edge=(-0.36, 0, -0.93), exact=True, hand_l=(-3.2, 4.2, 4.6), foot_r=(3.4, -4.6, 0, -45)),
        move(0.09, "out", lean=-5, move=(0.1, -2.4, -2.9), hand_r=(5.5, 8.0, -0.3), hand_l=(-3.3, 4.2, 4.7)),
        move(0.18, "smooth", turn=-10, lean=4, move=(0, -0.7, -1.8), hand_r=(4.6, 8.0, -4.2), blade=(-0.72, 0.04, 0.69), edge=(-0.69, 0, -0.72), exact=True, hand_l=(-2.2, 4.2, 3.2), foot_r=(3.4, -3.4, 0, -45)),
        move(0.10, "smooth", move=(0, -0.7, -1.8)),
    ]),
    # no strength left: bent over, the blade hanging, the breath short
    "sword/broken": (SWORD_STANCE, False, [
        move(0.14, "out", turn=-10, lean=-10, nod=8, move=(0.4, -2.0, -1.6), hand_r=(7.4, 3.0, -7.0), blade=(0.45, 0.5, -0.74), hand_l=(-6.6, 3.2, -7.0), foot_r=(3.6, -4.8, 0, -45)),
        move(0.26, "smooth", turn=-16, lean=26, nod=-18, move=(0, -0.6, -4.0), hand_r=(5.4, 4.4, -8.0), blade=(0.12, 0.62, -0.78), hand_l=(-4.4, 5.2, -7.6)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
        move(0.40, "smooth", lean=22, move=(0, -0.6, -3.6)),
        move(0.40, "smooth", lean=26, move=(0, -0.6, -4.0)),
    ]),
    # someone is broken: the blade goes straight through them, stays there, and comes out with a turn of the whole body
    "sword/execution": (SWORD_STANCE, False, [
        move(0.18, "smooth", turn=-62, lean=10, side=4, move=(0.8, -2.6, -3.4), hand_r=(5.6, 1.6, -4.4), blade=(-0.10, 0.99, 0.04), both=1.0, foot_l=(-2.8, 3.6, 0.8, 0), foot_r=(3.6, -4.8, 0, -55)),
        move(0.07, "in", turn=-6, lean=20, side=0, move=(0, 2.6, -3.4), hand_r=(2.0, 7.8, -3.6), blade=(-0.04, 1.0, 0.06), foot_l=(-3.0, 7.2, 0, 0)),
        move(0.05, "line", turn=18, lean=24, move=(-0.2, 4.6, -4.2), hand_r=(1.0, 8.8, -3.0), blade=(0.0, 1.0, 0.08), foot_l=(-3.2, 8.8, 0, 5), foot_r=(3.6, -5.2, 0, -40)),
        move(0.42, "smooth", turn=22, lean=27, move=(-0.2, 5.2, -4.8), hand_r=(0.8, 8.8, -2.6), blade=(0.0, 0.99, 0.14)),
        move(0.14, "smooth", turn=-28, lean=8, side=4, move=(0.6, 0.4, -2.6), hand_r=(6.0, 4.4, -3.6), blade=(0.10, 0.98, 0.10), foot_l=(-3.0, 5.4, 0, 0)),
        move(0.12, "out", turn=-56, lean=14, side=12, move=(1.0, -0.4, -3.4), hand_r=(12.0, 2.6, -3.4), blade=(0.86, 0.10, -0.50), hand_l=(-6.4, 4.0, -6.0)),
        move(0.32, "smooth", turn=-54, lean=12, move=(1.0, -0.4, -3.2)),
        rest(0.40),
    ]),
    # the other side of it: pierced and bent over the blade, thrown back when it leaves, then down on a knee
    "sword/executed": ("sword/broken", False, [
        move(0.23, "smooth", turn=-10, lean=14, nod=-4, move=(0, -0.8, -2.8), hand_r=(6.4, 4.0, -7.4), blade=(0.3, 0.6, -0.74), hand_l=(-5.6, 4.6, -7.0)),
        move(0.07, "in", turn=0, lean=34, nod=-26, move=(0, -3.0, -2.6), hand_r=(6.4, 6.8, -4.4), blade=(0.35, 0.80, -0.48), hand_l=(-5.4, 7.0, -4.0), foot_r=(3.6, -6.4, 0, -35)),
        move(0.42, "smooth", lean=26, nod=-10, move=(0, -2.6, -3.8), hand_r=(6.2, 5.4, -6.4), hand_l=(-4.2, 6.6, -5.0)),
        move(0.14, "out", turn=16, lean=-14, nod=14, move=(-0.4, -4.2, -2.2), hand_r=(9.0, 0.6, -5.6), blade=(0.6, 0.1, -0.79), hand_l=(-9.2, 0.4, -5.0), foot_l=(-2.8, 1.4, 0, 10)),
        move(0.30, "smooth", turn=4, lean=30, nod=-22, move=(0, -3.0, -6.4), hand_r=(6.4, 4.0, -7.6), blade=(0.25, 0.75, -0.61), hand_l=(-4.6, 5.0, -7.4), foot_r=(3.4, -8.4, 0, -20)),
        move(0.14, "smooth", lean=28, move=(0, -3.0, -6.2)),
        rest(0.40),
    ]),
    # a long low step, the blade kept between the enemy and the body: the leg on the side of the move opens, the other one pushes
    "sword/dodge_front": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-30, lean=24, move=(0, 2.0, -3.6), hand_r=(4.6, 5.4, -5.6), blade=(-0.4, 0.55, 0.73), foot_l=(-2.4, 6.4, 0, 0), foot_r=(3.0, -5.2, 0.6, -30)),
        move(0.16, "smooth", lean=20, move=(0, 1.6, -3.0), foot_r=(3.0, -3.4, 0, -40), foot_l=(-2.4, 4.6, 0, 0)),
        rest(0.24),
    ]),
    "sword/dodge_back": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-30, lean=14, move=(0.2, -2.2, -3.4), hand_r=(4.2, 6.8, -4.6), blade=(-0.35, 0.65, 0.67), foot_r=(3.4, -6.8, 0, -45), foot_l=(-2.2, 4.2, 0.6, 0)),
        move(0.16, "smooth", lean=11, move=(0.1, -1.4, -2.6), foot_l=(-2.4, 2.6, 0, 0), foot_r=(3.4, -4.6, 0, -45)),
        rest(0.24),
    ]),
    "sword/dodge_right": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-34, lean=12, side=16, move=(2.4, -0.4, -3.4), hand_r=(4.8, 5.8, -5.0), blade=(-0.45, 0.5, 0.74), foot_r=(7.4, -2.6, 0, -50), foot_l=(-2.8, 2.8, 0.6, -10)),
        move(0.16, "smooth", side=9, move=(1.3, -0.4, -2.6), foot_r=(5.0, -3.0, 0, -45), foot_l=(-2.4, 3.0, 0, 0)),
        rest(0.24),
    ]),
    "sword/dodge_left": (SWORD_STANCE, False, [
        move(0.10, "out", turn=-10, lean=12, side=-16, move=(-2.4, 0.4, -3.4), hand_r=(3.6, 6.4, -5.0), blade=(-0.3, 0.6, 0.74), foot_l=(-7.0, 3.0, 0, 15), foot_r=(3.4, -2.4, 0.6, -30)),
        move(0.16, "smooth", turn=-18, side=-9, move=(-1.3, 0.2, -2.6), foot_l=(-4.6, 3.2, 0, 5), foot_r=(3.4, -3.2, 0, -40)),
        rest(0.24),
    ]),
}
ANIMS |= swallow.ANIMS | swallow.lent(ANIMS) | spear.ANIMS | spear.lent(ANIMS) | fist.ANIMS | fist.lent(ANIMS)
ANIMS |= answers.ANIMS | secrets.ANIMS | enders.told(SWORD_STANCE) | air.told(SWORD_STANCE) | rouse.told(SWORD_STANCE)
ANIMS |= enders.lent(ANIMS) | air.lent(ANIMS) | rouse.lent(ANIMS)
for weapon in WEAPONS:
    ANIMS |= weapon.ANIMS
    for base, style in weapon.BASES:
        inherit(ANIMS, base, style, [globals()[table] for table in TABLES])
# those of a weapon held in the left hand: told in a mirror until they are written
LEFT = {name for name in ANIMS if name.startswith(bow.PLAIN + "/")}

def style_of(name):
    return name.rsplit("/", 1)[0]

def left_from(name):
    """The last moment before the body goes back to rest."""
    return RESTS.get(name, -2)

def one_edge(name):
    return name.split("/")[0] in ONE_EDGE

def chained(names):
    """Blows that follow each other as in the game: each one starts before the one before goes back to rest."""
    out = []
    for name in names:
        end = moments(name)[left_from(name)][0] if name != names[-1] else moments(name)[-1][0]
        out += frames(name)[:round(end * RATE) + 1]
    return out

def in_chest(pose, way):
    return rig.unit(rig.turn(rig.conj(rig.trunk(pose)[1]), way))

def right_hand(p):
    return rig.sub(p["hand_r"], (rig.SHOULDER_X, 0, 0))

def left_hand(x, y, z):
    """The left arm is a right one in a mirror."""
    return -x - rig.SHOULDER_X, y, z

def bent(p, before=None, sharp=False):
    """The same moment with the joints of its arms."""
    out = dict(p)
    out["angles_r"] = rig.fit(right_hand(p), in_chest(p, p["blade"]) if p["blade"] else None, in_chest(p, p["edge"]) if p["edge"] and p["exact"] != "free" else None, before and before["angles_r"], sharp=sharp)
    ways = [pair.left_way(p, in_chest(p, p[way])) if pair.is_paired(p) and p.get(way) else None for way in ("blade_l", "edge_l")]
    out["angles_l"] = rig.fit(left_hand(*p["hand_l"]), *ways, before and before["angles_l"])
    out["arm_r"], out["fore_r"], out["weapon"] = rig.joints(out["angles_r"])
    out["arm_l"], out["fore_l"], weapon = rig.joints(out["angles_l"])
    if pair.is_paired(p):
        out["weapon_l"] = pair.left_weapon(p, weapon)
    if p["exact"] and p["edge"]:
        blade, edge, _ = held_blade({**out, "spin": 0.0, "flip": 0.0})          # told for a body that has not turned as one piece
        way = rig.square(p["edge"], blade)
        out["weapon"] = rig.qmul(out["weapon"], rig.about((0, 0, 1), math.degrees(math.atan2(rig.dot(rig.cross(edge, way), blade), rig.dot(edge, way)))))
    return out

KNOWN = {}

def moments(name):
    """The whole pose at each moment, with its time and how it is reached."""
    if name in KNOWN:
        return KNOWN[name]
    first, _, steps = ANIMS[name]
    known = "stance of " + style_of(name)
    if known not in KNOWN:
        KNOWN[known] = bent({**USUAL, **ANIMS[style_of(name) + "/stance"][0]}, sharp=one_edge(name))
    stance = KNOWN[known]
    pose = stance if isinstance(first, dict) else moments(first[0])[first[1]][2] if isinstance(first, tuple) else (moments(first)[-1] if first.endswith("guard") else moments(first)[left_from(first)])[2]
    pose = {**pose, "spin": 0.0, "flip": 0.0}                       # whole turns are over
    time, out = 0.0, [(0.0, "line", pose)]
    for seconds, ease, changes in steps:
        pose = {**stance, "spin": pose["spin"], "flip": pose["flip"]} if changes is None else bent({**pose, **({"both": 0.0} if "both" not in changes and "hand_l" in changes else {}), **(BARE if pose["sheath"] and "blade" in changes and "sheath" not in changes else {}), **changes}, pose, one_edge(name))
        time += seconds
        out.append((time, ease, pose))
    KNOWN[name] = out
    return out

def between(a, b, ease, k):
    """From a moment to the next: the joints turn, each in its time."""
    blow = ease in ("in", "line")
    arm, body, wrist = EASE[ease](k), EASE[ease](min(1, k * LEAD) if blow else k), EASE[ease](k ** LAG if blow else k)
    out = {}
    for key in ("turn", "lean", "side", "nod", "both", "seen", "along", "apart", "spin", "flip", "sheath", "pull"):
        out[key] = a[key] + (b[key] - a[key]) * body
    out["move"] = rig.lerp(a["move"], b["move"], body)
    for key in ("foot_r", "foot_l"):                                # a foot that goes somewhere leaves the ground
        far = rig.length(rig.sub(b[key][:2], a[key][:2]))
        x, y, z, yaw = rig.lerp(a[key], b[key], body)
        out[key] = x, y, z + (STEP * far * 4 * body * (1 - body) if far > 1.2 else 0), yaw
    for key in ("arm_r", "fore_r", "arm_l", "fore_l"):
        out[key] = rig.slerp(a[key], b[key], arm)
    out["weapon"] = rig.slerp(a["weapon"], b["weapon"], wrist)
    if "weapon_l" in a:
        out["weapon_l"] = rig.slerp(a["weapon_l"], b["weapon_l"], wrist)
    out["angles_l"] = tuple(x + (y - x) * arm for x, y in zip(a["angles_l"], b["angles_l"]))
    return out

def pose_at(keys, time):
    for (t0, _, a), (t1, ease, b) in zip(keys, keys[1:]):
        if time <= t1 + 1e-6:
            return between(a, b, ease, min(1, (time - t0) / (t1 - t0)))
    return between(keys[-1][2], keys[-1][2], "line", 1)

def on_handle(p, before):
    """The left hand joins the right one on the handle, as far as `both` tells."""
    hand = rig.add(rig.reach(p["arm_r"], p["fore_r"]), (rig.SHOULDER_X, 0, 0))
    blade = rig.turn(rig.qmul(rig.qmul(p["arm_r"], p["fore_r"]), p["weapon"]), (0, 0, 1))
    held = rig.add(hand, rig.mul(blade, p["apart"]))
    if p["pull"]:
        held = rig.sub(held, rig.mul(rig.turn(rig.qmul(rig.qmul(p["arm_r"], p["fore_r"]), p["weapon"]), (0, 1, 0)), p["pull"]))
    angles = rig.fit(left_hand(*held), start=before, fine=before is not None)
    arm, fore, _ = rig.joints(angles)
    if p["apart"] > 0:
        p = shaft_in(p, hand, blade, rig.reach(arm, fore))
    return {**p, "arm_l": rig.slerp(p["arm_l"], arm, p["both"]), "fore_l": rig.slerp(p["fore_l"], fore, p["both"])}, angles

def shaft_in(p, hand, blade, left):
    """A long shaft slides in the left hand but never leaves it: where this one cannot go, the right one brings the shaft. It keeps its way."""
    gap = rig.square(rig.sub((-left[0] - rig.SHOULDER_X, left[1], left[2]), hand), blade)
    arm, fore = rig.brought(p["arm_r"], p["fore_r"], rig.mul(gap, p["both"]))
    held = rig.qmul(rig.qmul(p["arm_r"], p["fore_r"]), p["weapon"])
    return {**p, "arm_r": arm, "fore_r": fore, "weapon": rig.qmul(rig.conj(rig.qmul(arm, fore)), held)}

def blended(poses, weights):
    """The mean of some poses."""
    out, total = {}, sum(weights)
    for key, first in poses[0].items():
        if key in ("arm_r", "fore_r", "arm_l", "fore_l", "weapon", "weapon_l"):
            out[key] = rig.unit(tuple(sum(w * p[key][i] * (1 if rig.dot(p[key], first) >= 0 else -1) for p, w in zip(poses, weights)) for i in range(4)))
        elif isinstance(first, tuple):
            out[key] = tuple(sum(w * p[key][i] for p, w in zip(poses, weights)) / total for i in range(len(first)))
        else:
            out[key] = sum(w * p[key] for p, w in zip(poses, weights)) / total
    return out

def softened(keys, snaps=()):
    """The poses of all the frames, without the jolts that a body has no strength for: speeds never change at once. @param snaps but then, in seconds"""
    count = round(keys[-1][0] * RATE) * FINE
    fine = [pose_at(keys, i / RATE / FINE) for i in range(count + 1)]
    wide = round(3 * SOFT * RATE * FINE)
    out = []
    for i in range(0, count + 1, FINE):
        # the ends stay where they are: another movement starts there; and a string lets go at once
        near = min(wide, i, count - i, *(abs(i - round(snap * RATE) * FINE) for snap in snaps))
        around = range(i - near, i + near + 1)
        out.append(blended([fine[n] for n in around], [math.exp(-0.5 * ((n - i) / RATE / FINE / SOFT) ** 2) for n in around]))
    return out

def held_blade(p):
    """The blade and its edge for someone who watches, and a point of the blade that cuts."""
    chest = rig.trunk(p)[1]
    arm = rig.qmul(chest, rig.qmul(p["arm_r"], p["fore_r"]))
    weapon = rig.qmul(arm, p["weapon"])
    blade = rig.turn(weapon, (0, 0, 1))
    shoulder = rig.add(p["move"], rig.turn(chest, (rig.SHOULDER_X, 0, rig.SHOULDER - rig.WAIST)))
    hand = rig.add(shoulder, rig.turn(chest, rig.reach(p["arm_r"], p["fore_r"])))
    whole, centre = rig.whole(p), p["move"]
    point = rig.add(centre, rig.turn(whole, rig.sub(rig.add(hand, rig.mul(blade, CUTS_AT + p["along"])), centre)))
    return rig.turn(whole, blade), rig.turn(whole, rig.turn(weapon, (0, 1, 0))), point

KNOWN_TURNS = {}

def edge_turns(name, poses):
    """
    How far the handle turns in the fist at each frame, in degrees, for the blade to cut and not to slap: its edge goes first. It turns
    while the blow is gathered, follows the cut, stays so until the next blow, and comes back with the arm.
    """
    if name in KNOWN_TURNS:
        return KNOWN_TURNS[name]
    if ANIMS[style_of(name) + "/stance"][0]["exact"] == "free":
        return [0.0] * len(poses)
    start, end = (round(t * RATE) for t in cut(name))
    if end <= start:
        return [0.0] * len(poses)
    before = ANIMS[name][0]
    begun = edge_turns(before, softened(moments(before)))[round(moments(before)[left_from(before)][0] * RATE)] if isinstance(before, str) else 0.0
    if name in PIERCES:
        KNOWN_TURNS[name] = [begun * (1 - EASE["smooth"](min(1, i / start))) for i in range(len(poses))]
        return KNOWN_TURNS[name]
    # twice the angle, if the two edges are the same; the fast instants tell more than the slow ones
    edges = 1 if one_edge(name) else 2
    ways = []
    for i in range(start, end + 1):
        blade, edge, point = held_blade(poses[i])
        way = rig.square(rig.sub(held_blade(poses[i + 1])[2], held_blade(poses[i - 1])[2]), blade)
        angle = edges * math.atan2(rig.dot(rig.cross(edge, way), blade), rig.dot(edge, way))
        ways.append((rig.length(way) ** 2 * math.cos(angle), rig.length(way) ** 2 * math.sin(angle)))
    turns, last = [], begun
    for i in range(len(ways)):
        weights = [math.exp(-0.5 * ((n - i) / RATE / SOFT) ** 2) for n in range(len(ways))]
        angle = math.degrees(math.atan2(sum(w * y for w, (_, y) in zip(weights, ways)), sum(w * x for w, (x, _) in zip(weights, ways)))) / edges
        last = angle + 360 / edges * round((last - angle) * edges / 360)
        turns.append(last)
    kept = round(moments(name)[left_from(name)][0] * RATE)
    smooth = EASE["smooth"]
    out = []
    for i in range(len(poses)):
        if i < start:
            out.append(begun + (turns[0] - begun) * smooth(i / start))
        elif i <= end:
            out.append(turns[i - start])
        else:
            out.append(turns[-1] * (1 - smooth(max(0, i - kept) / (len(poses) - 1 - kept))))
    KNOWN_TURNS[name] = out
    return out

def pair_turns(name, poses, hand):
    """The same as edge_turns for one hand of a pair, in all the blows of the movement that are its own."""
    windows = [cut(name)] if hand in FISTS.get(name, "") else []
    windows += [(swing["from"], swing["to"]) for swing in SWINGS.get(name, []) if hand in swing["fists"]]
    return pair.edge_turns(poses, [tuple(round(t * RATE) for t in window) for window in sorted(windows)], hand, round(moments(name)[-2][0] * RATE), RATE, SOFT, CUTS_AT)

def frames(name, pulls=None):
    """Each frame: the rotation of each bone in its parent, and the shift of the hips. @param pulls if given, gets how far the string of a bow is"""
    out, held = [], None
    poses = softened(moments(name), bow.SHOTS.get(name, ()))
    if "weapon_l" in poses[0]:
        return [rig.solve(pair.turned(pose, *turns)) for pose, *turns in zip(poses, *(pair_turns(name, poses, hand) for hand in pair.HANDS))]
    for pose, turned in zip(poses, edge_turns(name, poses)):
        pose = {**pose, "weapon": rig.qmul(pose["weapon"], rig.about((0, 0, 1), turned))}
        if pose["both"] > 0:
            pose, held = on_handle(pose, held)
        if pulls is not None:
            pulls.append(left.string(pose))
        out.append(left.turned_back(rig.solve(pose)) if name in LEFT else rig.solve(pose))
    return out

def to_game(q):
    """In a model of the game x goes to the left, y down and z back."""
    return [round(q[1] * -1, 4), round(q[3] * -1, 4), round(q[2] * -1, 4), round(q[0], 4)]

def cut(name):
    """When the blade cuts, for its trail: from the start of the blow to the end of what follows it."""
    if name in CUTS:
        return CUTS[name]
    steps = moments(name)
    blow = next((i for i, (_, ease, _) in enumerate(steps) if ease == "in"), None)
    if blow is None or not any(k in name for k in BLOWS):
        return 0, 0
    return steps[blow - 1][0], steps[blow + 1][0]

def export(name):
    path = os.path.join(OUT, name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    pulls = []
    poses = frames(name, pulls)
    bones, last = {}, {}
    for bone in [bone for bone in (*rig.BONES, "weapon_l") if bone in poses[0][0]]:
        row = []
        for rotations, _ in poses:
            q = rotations[bone]
            if bone in last and rig.dot(q, last[bone]) < 0:     # the same rotation, on the same side as before
                q = rig.mul(q, -1)
            last[bone] = q
            row.append(to_game(q))
        bones[bone] = row
    data = {"rate": RATE, "loop": ANIMS[name][1], "cut_from": round(cut(name)[0], 3), "cut_to": round(cut(name)[1], 3), "rest": round(moments(name)[left_from(name)][0], 3),
            "hold": round(moments(name)[HOLDS[name]][0] if name in HOLDS else cut(name)[0], 3),
            **({"grip": GRIPS[name]} if name in GRIPS else {}),
            **({"grip_left": GRIPS[name]["left"]} if "left" in GRIPS.get(name, {}) else {}),
            **({"pierces": True} if name in PIERCES else {}),
            **{"away": far for start, far in AWAY.items() if name.startswith(start)},
            **({"circles": True} if name in daggers.CIRCLES else {}),
            **({"fists": FISTS[name]} if name in FISTS else {}),
            **({"stomps": STOMPS[name]} if name in STOMPS else {}),
            **({"impact": IMPACTS[name]} if name in IMPACTS else {}),
            **({"shocks": SHOCKS[name]} if name in SHOCKS else {}),
            **({"slashes": SLASHES[name]} if name in SLASHES else {}),
            **({"swings": SWINGS[name]} if name in SWINGS else {}),
            **({"legs": True} if name in bow.LEGS else {}),
            **({"along": [round(p["along"], 2) for p in softened(moments(name), bow.SHOTS.get(name, ()))]} if any(p["along"] for _, _, p in moments(name)) else {}),
            **({"sheath": [round(p["sheath"], 3) for p in softened(moments(name), bow.SHOTS.get(name, ()))]} if any(p["sheath"] for _, _, p in moments(name)) else {}),
            **({"left": True, "pull": [round(p, 3) for p in left.let_go(pulls, bow.SHOTS.get(name, ()), RATE)], "shots": bow.SHOTS.get(name, [])} if name in LEFT else {}),
            **({key: [round(-p[key] if name in LEFT and key == "spin" else p[key], 1) for p in softened(moments(name), bow.SHOTS.get(name, ()))] for key in ("spin", "flip") if any(p[key] for _, _, p in moments(name))}),
            "seen": [round(p["seen"], 2) for p in softened(moments(name), bow.SHOTS.get(name, ()))] if any(p["seen"] for _, _, p in moments(name)) else [],
            "hips": [[round(-m[0], 3), round(-m[2], 3), round(-m[1], 3)] for _, m in poses], "bones": bones}
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, separators=(",", ":"))
    return f"{name} {len(poses)} frames"

if __name__ == "__main__":
    asked = [name for name in ANIMS if not sys.argv[1:] or any(name.startswith(part) for part in sys.argv[1:])]
    with multiprocessing.Pool(PROCESSES) as pool:
        for told in pool.imap(export, asked):
            print(told)
