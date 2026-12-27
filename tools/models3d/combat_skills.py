"""
The gestures of the skills, told as those of the weapons in combat_anims.py. They are made with bare hands, whatever is held.

    python tools/models3d/combat_skills.py           writes assets/ctdmod/combat_anim/skill/*.json
"""
import combat_anims as anims
from combat_fist import STANCE
from combat_moments import move, rest

STYLE = "skill"
INNER_FIST = STYLE + "/inner_fist"
LIGHTNING_STEP = STYLE + "/lightning_step"
PALM = STYLE + "/inside_outside_palm"
SWORD = STYLE + "/flying_sword"
KATANA, SCYTHE, SPEAR = STYLE + "/flying_katana", STYLE + "/flying_scythe", STYLE + "/flying_spear"
DAGGERS, GAUNTLETS = STYLE + "/flying_daggers", STYLE + "/flying_gauntlets"
BANNER = STYLE + "/soul_banner"
CRESCENT = STYLE + "/petal_crescent"
# those that the arts of Qi of the sects share
ART_PUSH, ART_SKY, ART_GROUND, ART_THRUST, ART_CHOP, ART_OPEN, ART_DRAW, ART_THROW = [STYLE + "/art_" + name for name in ("push", "sky", "ground", "thrust", "chop", "open", "draw", "throw")]
# two fingers of the right hand ahead, the left fist at the hip
POINT = dict(turn=38, lean=3, side=0, nod=0, move=(0, 0.6, -1.6), hand_r=(6.2, 8.0, -0.2), hand_l=(3.4, -4.6, -7.6), foot_r=(2.2, 5.4, 0, 8), foot_l=(-2.8, -4.0, 0, 42))
PALM_HIGH = dict(seen=0.8, turn=-8, hand_r=(1.6, 7.0, 3.2), hand_l=(-2.6, 6.0, -5.4))
PALM_LOW = dict(seen=0.8, turn=8, hand_r=(2.6, 6.0, -5.4), hand_l=(-1.6, 7.0, 3.2))
PALM_ASIDE = dict(seen=0.8, turn=0, hand_r=(6.6, 5.0, -1.0), hand_l=(-6.6, 5.0, -1.4))

GESTURES = {
    # what the body goes back to
    STYLE + "/stance": (STANCE, True, [move(0.5, lean=9, move=(0, 0, -2.4)), rest(0.5)]),
    # low, the right palm at the hip; the foot lands, the hips turn, and the palm goes in last, at the belly
    INNER_FIST: (STANCE, False, [
        move(0.12, "smooth", seen=3, turn=-48, lean=14, side=4, move=(0.8, -1.0, -4.4), hand_r=(4.4, 1.6, -4.7), hand_l=(-9.9, 1.2, -1.6), foot_r=(3.8, -4.6, 0, -50)),
        move(0.10, "smooth", turn=-54, lean=15, move=(0.8, -1.2, -5.0), foot_l=(-2.4, 4.6, 2.6, 0)),
        move(0.04, "in", seen=3, turn=-10, lean=19, side=0, move=(0, 2.2, -4.8), hand_r=(5.4, 3.6, -2.6), hand_l=(-8.0, 2.0, -0.6), foot_l=(-2.4, 9.4, 0, 0)),
        move(0.04, "line", seen=2, turn=40, lean=23, side=-4, move=(-0.4, 4.8, -4.8), hand_r=(9.9, 5.0, 1.2), hand_l=(-6.7, -1.0, -3.4), foot_r=(3.6, -3.6, 0, -30)),
        move(0.06, "out", turn=44, lean=25, move=(-0.4, 5.2, -5.2)),
        move(0.29, "smooth", lean=25), rest(0.40)]),
    # gathered, a leg behind; three leaps, to the right, to the left and ahead, another pose at each support; then a knee low and a hand on the ground
    LIGHTNING_STEP: (STANCE, False, [
        move(0.10, "smooth", seen=2, turn=-26, lean=30, side=0, nod=-14, move=(0, -1.0, -5.2), hand_r=(1.8, -3.4, -6.6), hand_l=(-1.6, 3.4, -5.6), foot_r=(3.2, -7.0, 0, -30), foot_l=(-2.6, 3.0, 0, 0)),
        move(0.05, "line", turn=-34, lean=40, side=14, move=(1.6, 3.0, -3.4), hand_r=(3.4, -6.4, -4.6), hand_l=(-3.4, -5.0, -5.4), foot_r=(4.4, 4.0, 3.0, -20), foot_l=(-3.2, -8.0, 3.4, -10)),
        move(0.04, "out", turn=-38, lean=28, side=16, move=(2.2, 1.0, -5.4), hand_r=(6.4, -4.6, -3.6), hand_l=(-3.0, 5.8, -3.4), foot_r=(5.4, 4.6, 0, -20), foot_l=(-4.6, -6.6, 0, -20)),
        move(0.06, "smooth", turn=-30, lean=30, move=(1.8, 1.0, -6.0)),
        move(0.05, "line", turn=30, lean=42, side=-14, move=(-1.6, 3.0, -3.4), hand_r=(3.4, -5.0, -5.4), hand_l=(-3.4, -6.4, -4.6), foot_r=(3.2, -8.0, 3.4, 10), foot_l=(-4.4, 4.0, 3.0, 20)),
        move(0.04, "out", turn=38, lean=28, side=-16, move=(-2.2, 1.0, -5.4), hand_r=(3.0, 5.8, -3.4), hand_l=(-6.4, -4.6, -3.6), foot_r=(4.6, -6.6, 0, 20), foot_l=(-5.4, 4.6, 0, 20)),
        move(0.06, "smooth", turn=30, lean=30, move=(-1.8, 1.0, -6.0)),
        move(0.10, "line", turn=0, lean=46, side=0, nod=-24, move=(0, 4.0, -3.0), hand_r=(3.4, -6.6, -4.4), hand_l=(-3.4, -6.6, -4.4), foot_r=(3.2, -8.0, 2.6, 0), foot_l=(-2.6, 6.0, 3.4, 0)),
        move(0.05, "out", seen=7.5, turn=24, lean=53, nod=-36, move=(0, 0.4, -7.8), hand_r=(1.6, 6.6, -7.0), hand_l=(-6.6, -5.2, -2.0), foot_r=(3.6, -7.4, 0, -20), foot_l=(-3.2, 5.6, 0, 0)),
        move(0.27, "smooth", seen=7.5, lean=51), rest(0.38)]),
    # the palms meet, then part, one high and one low, a disc between them; let go, it is drawn to the chest, a foot lands and both palms push
    PALM: (STANCE, False, [
        move(0.05, "in", seen=3, turn=-14, lean=6, move=(0, -0.8, -2.8), hand_r=(1.6, 4.6, -1.6), hand_l=(-1.6, 4.6, -2.6), foot_l=(-3.6, 4.2, 1.2, 0)),
        move(0.07, "out", lean=10, side=0, move=(0, 0.4, -4.0), foot_r=(4.4, -4.0, 0, -35), foot_l=(-3.8, 5.0, 0, 10), **PALM_HIGH),
        move(0.05, "in", turn=-4, lean=4, move=(0, -1.6, -4.2), hand_r=(2.6, 3.2, -1.6), hand_l=(-2.6, 3.2, -2.4), foot_l=(-3.4, 6.6, 1.8, 5)),
        move(0.05, "line", seen=4, turn=0, lean=22, move=(0, 4.0, -4.8), hand_r=(2.8, 9.4, 0.6), hand_l=(-2.8, 9.4, 0.6), foot_l=(-3.2, 9.0, 0, 5)),
        move(0.06, "out", lean=24, move=(0, 4.6, -5.2)),
        move(0.27, "smooth", lean=23), rest(0.35)]),
    # as long as it is held, the high palm goes down as the low one goes up, around the disc, and back
    PALM + "_held": ((PALM, 2), True, [
        move(0.375, "smooth", move=(0, 0.6, -4.3), **PALM_ASIDE),
        move(0.375, "smooth", move=(0, 0.4, -4.0), **PALM_LOW),
        move(0.375, "smooth", move=(0, 0.6, -4.3), **PALM_ASIDE),
        move(0.375, "smooth", move=(0, 0.4, -4.0), **PALM_HIGH)]),
    # the sword is swung up and let go over the head, then the fingers show it its way
    SWORD: (STANCE, False, [
        move(0.09, "in", seen=3, turn=-26, lean=12, move=(0, -0.6, -3.8), hand_r=(5.0, -1.0, -7.0), hand_l=(-2.6, 6.0, -3.2), foot_r=(3.2, -4.0, 0, -35), foot_l=(-2.8, 4.0, 0, 0)),
        move(0.11, "line", seen=2, turn=6, lean=-5, nod=-16, move=(0, 0.4, -0.4), hand_r=(3.0, 3.4, 9.6), hand_l=(-3.4, 1.0, -6.6), foot_r=(2.8, -2.6, 0, -25)),
        move(0.10, "out", seen=3, **POINT), rest(0.40)]),
    # the left hand on the scabbard, the chest turned over it; the hips open, and the blade leaves flat, straight ahead
    KATANA: (STANCE, False, [
        move(0.09, "in", seen=3, turn=46, lean=17, side=-3, move=(-0.4, -0.4, -4.4), hand_r=(-2.4, 5.6, -6.6), blade=(-0.28, -0.94, -0.20), sheath=1.0, hand_l=(-5.2, 2.2, -8.0), foot_r=(3.0, 4.6, 0, -5), foot_l=(-3.0, -4.4, 0, 40)),
        move(0.11, "line", seen=3, turn=-8, lean=12, side=2, move=(0, 1.6, -3.4), hand_r=(6.6, 7.6, -2.2), blade=(0.05, 1.0, 0.03), hand_l=(-6.0, 0.6, -7.6), foot_r=(2.8, 6.0, 0, 0)),
        move(0.10, "out", seen=3, blade=None, **POINT), rest(0.40)]),
    # coiled to the right, the shaft far behind; the whole body goes round to the left and both hands open
    SCYTHE: (STANCE, False, [
        move(0.09, "in", seen=3, turn=-84, lean=15, side=5, move=(1.0, -1.6, -4.0), hand_r=(4.0, 0.8, -6.0), blade=(0.68, -0.73, -0.05), hand_l=(-2.8, 6.4, -5.0), foot_r=(4.2, -4.4, 0, -75), foot_l=(-3.0, 4.4, 0, -5)),
        move(0.11, "line", seen=3, turn=44, lean=18, side=-6, move=(-0.6, 2.0, -4.0), hand_r=(5.6, 7.6, -1.6), blade=(-0.35, 0.93, 0.0), hand_l=(-4.6, 7.0, -3.2), foot_r=(3.6, 4.6, 0, -10), foot_l=(-3.4, -3.4, 0, 35)),
        move(0.10, "out", seen=3, blade=None, **POINT), rest(0.40)]),
    # the shaft over the shoulder, the other arm shows whom; a step, and the arm goes over
    SPEAR: (STANCE, False, [
        move(0.09, "in", seen=2, turn=-66, lean=-8, side=4, move=(0.4, -2.2, -2.4), hand_r=(8.4, -1.8, 4.2), blade=(-0.02, 1.0, 0.05), hand_l=(-9.6, 3.6, 1.6), foot_r=(3.4, -5.2, 0, -65), foot_l=(-2.6, 4.6, 2.0, 0)),
        move(0.11, "line", seen=2, turn=34, lean=22, side=-4, move=(-0.4, 3.4, -3.4), hand_r=(5.4, 8.4, 4.0), hand_l=(-4.2, -2.6, -6.4), foot_r=(3.0, -4.6, 0, -25), foot_l=(-3.0, 7.2, 0, 5)),
        move(0.10, "out", seen=3, blade=None, **POINT), rest(0.40)]),
    # both fists meet before the chest, the blades away from each other; then the arms open
    DAGGERS: (STANCE, False, [
        move(0.09, "in", seen=3, turn=0, lean=14, side=0, move=(0, -0.8, -4.0), hand_r=(1.5, 7.0, -2.2), blade=(0.75, 0.25, 0.62), hand_l=(-1.5, 7.0, -2.2), foot_r=(3.4, -4.4, 0, -30), foot_l=(-3.0, 4.0, 0, 5)),
        move(0.11, "line", seen=3, turn=0, lean=8, side=0, move=(0, 1.6, -2.8), hand_r=(9.4, 3.6, -0.6), hand_l=(-9.4, 3.6, -0.6), foot_r=(3.2, -4.4, 0, -25), foot_l=(-3.0, 6.0, 0, 5)),
        move(0.10, "out", seen=3, blade=None, **POINT), rest(0.40)]),
    # one punch, then the other; both gloves leave with the second one
    GAUNTLETS: (STANCE, False, [
        move(0.09, "in", seen=3, turn=42, lean=16, side=-2, move=(-0.4, 0.6, -3.6), hand_r=(9.9, 5.0, 1.4), hand_l=(-6.2, -1.0, -3.6), foot_r=(3.0, -3.6, 0, -25), foot_l=(-3.0, 4.6, 0, 0)),
        move(0.11, "line", seen=3, turn=-44, lean=20, side=2, move=(0.4, 2.8, -3.8), hand_l=(-10.6, 4.9, 2.2), hand_r=(6.0, -1.0, -3.6), foot_r=(3.2, -4.0, 0, -40), foot_l=(-3.0, 6.8, 0, 5)),
        move(0.10, "out", seen=3, **POINT), rest(0.40)]),
    # as long as it flies and nothing else is done
    SWORD + "_guide": ((SWORD, 3), True, [
        move(0.8, "smooth", move=(0, 0.6, -1.9), hand_r=(6.2, 7.9, -0.7)),
        move(0.8, "smooth", move=(0, 0.6, -1.6), hand_r=(6.2, 8.0, -0.2))]),
    # the hand opens aside, and the sword comes into it
    SWORD + "_call": ((SWORD, 3), False, [
        move(0.08, "in", turn=10, lean=2, move=(0, -0.6, -2.2), hand_r=(2.6, 3.4, 1.6)),
        move(0.10, "out", turn=-22, lean=0, move=(0, -1.0, -2.0), hand_r=(7.4, 5.4, 3.4), hand_l=(-1.6, -2.4, -7.8)),
        move(0.07, "smooth", turn=-30, lean=6, move=(0, -1.4, -3.2), hand_r=(6.4, 3.6, -5.6)), rest(0.34)]),
    # the right hand is drawn low across to the left hip, the chest closed over it; the hips open, and its back sweeps the air to the right
    CRESCENT: (STANCE, False, [
        move(0.18, "smooth", seen=3, turn=50, lean=18, side=-4, move=(-0.6, -0.8, -4.6), hand_r=(-3.6, 4.8, -6.4), hand_l=(-6.4, -1.4, -5.8), foot_r=(3.2, 4.4, 0, 0), foot_l=(-3.4, -4.6, 0, 45)),
        move(0.14, "smooth", turn=57, lean=20, move=(-0.8, -1.2, -5.2)),
        move(0.08, "line", seen=2, turn=-30, lean=14, side=5, move=(0.6, 2.6, -4.2), hand_r=(9.6, 5.2, -1.8), hand_l=(-7.4, -2.6, -4.6), foot_r=(3.6, 7.2, 0, -15)),
        move(0.07, "out", turn=-42, lean=12, move=(0.8, 2.8, -4.4), hand_r=(10.4, 2.4, 0.6)),
        move(0.14, "smooth", turn=-44), rest(0.24)]),
    # the pole is raised in both hands, a knee up; foot and pole land together; the left hand stays on it, the right one names who the souls go to
    BANNER: (STANCE, False, [
        move(0.12, "in", seen=2, turn=-16, lean=12, move=(0, -0.6, -3.6), hand_r=(0.5, 5.6, -3.4), hand_l=(-3.6, 5.0, -7.4), foot_r=(3.4, -4.4, 0, -30), foot_l=(-3.0, 3.6, 0, 0)),
        move(0.20, "out", seen=2, turn=-6, lean=-7, nod=-10, move=(0, -0.4, -0.4), hand_r=(-1.8, 5.2, 4.6), hand_l=(-6.2, 5.8, 0.8), foot_r=(3.2, -3.4, 0, -28), foot_l=(-3.4, 3.0, 4.6, 0)),
        move(0.08, "line", seen=2, turn=-14, lean=21, nod=4, move=(-0.6, 2.4, -4.4), hand_r=(-2.8, 6.4, -0.6), hand_l=(-9.0, 6.4, -4.2), foot_l=(-4.0, 7.0, 0, 10)),
        move(0.08, "out", lean=23, move=(-0.6, 2.6, -4.8)),
        move(0.14, "out", seen=3, turn=22, lean=6, nod=0, move=(-0.6, 1.6, -2.2), hand_r=(6.4, 8.6, 0.4), hand_l=(-12.6, 5.2, -1.4), foot_r=(3.4, -4.6, 0, -34)),
        move(0.28, "smooth", lean=5), rest(0.35)]),
    # both palms are gathered at the right hip, a foot lands, and they push together
    ART_PUSH: (STANCE, False, [
        move(0.20, "smooth", seen=3, turn=-34, lean=12, move=(0.4, -1.0, -4.6), hand_r=(5.4, 0.6, -5.4), hand_l=(0.6, 1.8, -5.8), foot_r=(3.6, -4.6, 0, -40), foot_l=(-2.8, 3.6, 1.0, 0)),
        move(0.12, "smooth", turn=-38, lean=14, move=(0.4, -1.4, -5.0)),
        move(0.08, "line", seen=3, turn=6, lean=20, move=(0, 4.0, -4.6), hand_r=(2.8, 9.2, 0.4), hand_l=(-2.8, 9.0, 0.2), foot_l=(-3.2, 8.4, 0, 0)),
        move(0.06, "out", lean=22, move=(0, 4.4, -4.9)),
        move(0.19, "smooth", lean=21), rest(0.30)]),
    # gathered low, then a hand goes up to the sky, that answers it
    ART_SKY: (STANCE, False, [
        move(0.20, "smooth", seen=2, turn=-18, lean=16, nod=8, move=(0, -0.4, -4.6), hand_r=(3.2, 3.0, -6.8), hand_l=(-3.0, 3.8, -6.0), foot_r=(3.4, -3.6, 0, -30), foot_l=(-2.8, 3.8, 0, 0)),
        move(0.25, "out", seen=2, turn=8, lean=-4, nod=-22, move=(0, 0.2, -1.0), hand_r=(3.0, 3.4, 9.0), hand_l=(-4.0, 5.6, -3.2)),
        move(0.15, "smooth", turn=12, lean=-6, nod=-26, move=(0, 0.2, -0.6), hand_r=(2.6, 2.6, 10.2), hand_l=(-4.6, 5.2, -4.0)),
        move(0.10, "line", turn=4, lean=4, nod=-6, move=(0, 0.8, -1.8), hand_r=(3.0, 7.4, 4.6)),
        move(0.25, "smooth", lean=5), rest(0.30)]),
    # both hands high, a knee up; then all the weight goes down into the ground
    ART_GROUND: (STANCE, False, [
        move(0.25, "out", seen=2, turn=0, lean=-8, nod=-10, move=(0, -0.4, 0.4), hand_r=(2.4, 2.8, 8.6), hand_l=(-2.4, 2.8, 8.6), foot_r=(3.0, -2.8, 0, -20), foot_l=(-2.8, 2.6, 4.4, 0)),
        move(0.13, "smooth", lean=-10, move=(0, -0.6, 0.8)),
        move(0.07, "line", seen=4, turn=0, lean=44, nod=-20, move=(0, 1.8, -7.4), hand_r=(2.8, 7.2, -6.2), hand_l=(-2.8, 7.2, -6.2), foot_r=(3.6, -5.8, 0, -20), foot_l=(-3.6, 5.4, 0, 0)),
        move(0.05, "out", lean=47, move=(0, 1.8, -7.8)),
        move(0.30, "smooth", lean=45), rest(0.36)]),
    # the right hand is drawn back to the ear, the left one shows the way; the whole body goes in behind two fingers
    ART_THRUST: (STANCE, False, [
        move(0.18, "smooth", seen=3, turn=-52, lean=8, move=(0.4, -1.4, -4.2), hand_r=(5.0, -2.6, 0.6), hand_l=(-6.8, 5.4, -0.8), foot_r=(3.8, -5.0, 0, -50), foot_l=(-2.6, 4.0, 1.0, 0)),
        move(0.10, "smooth", turn=-58, lean=8, move=(0.4, -1.8, -4.6)),
        move(0.07, "line", seen=2, turn=42, lean=18, move=(-0.2, 4.6, -4.8), hand_r=(9.6, 6.4, 0.8), hand_l=(-6.0, -4.0, -3.6), foot_l=(-2.8, 9.0, 0, 0)),
        move(0.05, "out", turn=46, lean=19, move=(-0.2, 5.0, -5.0)),
        move(0.20, "smooth", lean=18), rest(0.32)]),
    # an edge of the hand as high as it goes, then down the middle
    ART_CHOP: (STANCE, False, [
        move(0.25, "out", seen=2, turn=-14, lean=-10, nod=-8, move=(0, -0.8, -0.6), hand_r=(1.6, 0.4, 9.6), hand_l=(-3.6, 6.2, -2.0), foot_r=(3.2, -3.8, 0, -30), foot_l=(-2.8, 3.0, 2.0, 0)),
        move(0.15, "smooth", lean=-13, move=(0, -1.2, -0.4), hand_r=(1.4, -0.8, 9.6)),
        move(0.10, "line", seen=3, turn=12, lean=26, nod=-6, move=(0, 3.4, -5.4), hand_r=(1.8, 8.6, -4.4), hand_l=(-5.2, 0.4, -5.6), foot_l=(-3.2, 7.6, 0, 0)),
        move(0.05, "out", lean=29, move=(0, 3.6, -5.8)),
        move(0.25, "smooth", lean=28), rest(0.34)]),
    # the arms are crossed over the chest, then thrown wide open
    ART_OPEN: (STANCE, False, [
        move(0.25, "smooth", seen=2, turn=0, lean=18, nod=10, move=(0, -0.4, -4.8), hand_r=(-2.6, 5.2, -2.0), hand_l=(2.6, 5.0, -3.2), foot_r=(3.8, -2.2, 0, -20), foot_l=(-3.8, 3.0, 0, 20)),
        move(0.15, "smooth", lean=21, move=(0, -0.6, -5.4)),
        move(0.10, "line", seen=2, turn=0, lean=-6, nod=-14, move=(0, 0.6, -2.2), hand_r=(10.2, 3.0, 1.8), hand_l=(-10.2, 3.0, 1.8)),
        move(0.05, "out", lean=-8, hand_r=(10.6, 1.8, 2.2), hand_l=(-10.6, 1.8, 2.2)),
        move(0.30, "smooth", lean=-7), rest(0.34)]),
    # low and still, a hand at the left hip; then it is already on the other side
    ART_DRAW: (STANCE, False, [
        move(0.25, "smooth", seen=3, turn=36, lean=24, nod=-12, move=(-0.4, -0.6, -6.2), hand_r=(-4.4, 3.6, -7.2), hand_l=(-6.8, 0.6, -7.0), foot_r=(3.4, 5.0, 0, 0), foot_l=(-3.6, -5.4, 0, 45)),
        move(0.25, "smooth", lean=25, move=(-0.4, -0.7, -6.4)),
        move(0.05, "line", seen=2, turn=-38, lean=18, move=(0.6, 3.4, -5.4), hand_r=(10.4, 3.6, -0.6), hand_l=(-6.6, -2.8, -6.0), foot_r=(3.6, 8.0, 0, -10)),
        move(0.05, "out", turn=-44, move=(0.6, 3.6, -5.6), hand_r=(10.4, 1.6, 0.4)),
        move(0.25, "smooth", lean=17), rest(0.34)]),
    # both sleeves are drawn in, then flick ahead
    ART_THROW: (STANCE, False, [
        move(0.18, "smooth", seen=3, turn=22, lean=14, move=(0, -0.6, -4.4), hand_r=(-3.0, 4.4, -4.4), hand_l=(1.4, 3.6, -5.8), foot_r=(3.4, 3.2, 0, 0), foot_l=(-3.2, -4.0, 0, 35)),
        move(0.12, "smooth", turn=26, lean=16, move=(0, -0.9, -4.8)),
        move(0.05, "line", seen=2, turn=-10, lean=12, move=(0, 2.0, -3.6), hand_r=(7.6, 7.8, 0.8), hand_l=(-6.6, 7.4, -0.6), foot_r=(3.4, 6.0, 0, -10)),
        move(0.05, "out", turn=-14, hand_r=(8.8, 6.4, 1.6), hand_l=(-8.0, 6.2, 0)),
        move(0.20, "smooth", lean=11), rest(0.30)]),
}
FISTS = {INNER_FIST: "r"}
# when a foot falls, in seconds
STOMPS = {INNER_FIST: [0.26], LIGHTNING_STEP: [0.15, 0.30, 0.50], PALM: [0.22], CRESCENT: [0.38], BANNER: [0.40], ART_PUSH: [0.38], ART_GROUND: [0.44], ART_THRUST: [0.33], ART_CHOP: [0.48]}
# when the hand strikes, in seconds; no hand does in the step, in the palm, with the sword nor with the banner
CUTS = {INNER_FIST: (0.22, 0.30), LIGHTNING_STEP: (0, 0), PALM: (0, 0), PALM + "_held": (0, 0), SWORD: (0, 0), SWORD + "_guide": (0, 0), SWORD + "_call": (0, 0), KATANA: (0, 0), SCYTHE: (0, 0), SPEAR: (0, 0), DAGGERS: (0, 0), GAUNTLETS: (0, 0), BANNER: (0, 0), CRESCENT: (0, 0), **{art: (0, 0) for art in (ART_PUSH, ART_SKY, ART_GROUND, ART_THRUST, ART_CHOP, ART_OPEN, ART_DRAW, ART_THROW)}}
# the moment from which a gesture waits for its key
HOLDS = {PALM: 2}


def add():
    anims.ANIMS.update(GESTURES)
    anims.FISTS.update(FISTS)
    anims.STOMPS.update(STOMPS)
    anims.CUTS.update(CUTS)
    anims.PIERCES.update(FISTS)
    anims.HOLDS.update(HOLDS)


if __name__ == "__main__":
    add()
    for name in GESTURES:
        print(anims.export(name))
