"""
The movements of the fight, told moment by moment, and their export for the game.

    python tools/models3d/combat_anims.py            writes assets/ctdmod/combat_anim/*.json
    combat_stage.py                                  shows them in Blender

A moment only tells what changes from the one before. See combat_rig.py for the frame: x right, y ahead, z up, pixels.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import combat_rig as rig  # noqa: E402

RATE = 30
STEADY = 6                                                          # times the way of the elbows is smoothed
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "ctdmod", "combat_anim")

# how a moment is reached from the one before
EASE = {
    "smooth": lambda k: k * k * (3 - 2 * k),
    "in": lambda k: k * k,                                          # gathers speed: into a blow
    "out": lambda k: 1 - (1 - k) ** 3,                              # dies down: after a blow
    "line": lambda k: k,
}

# en garde with a sword: left foot ahead, blade low on the right, two fingers of the left hand on guard
SWORD_STANCE = dict(
    hips=(0, 0, -28), torso=(6, 0, -10), head=(2, 0, 0), move=(0, 0, -1.4),
    hand_r=(7.5, 3.5, 15.5), elbow_r=(0.7, -0.8, -0.3), blade=(-0.35, 0.9, 0.35), edge=(0.2, 0.3, -1),
    hand_l=(-3.2, 6.5, 18.5), elbow_l=(-0.8, -0.1, -0.9), both=0.0, hold=-2.2,
    foot_r=(3.6, -3.8, 0, -55), foot_l=(-2.4, 3.8, 0, 0))


def move(seconds, ease="smooth", **changes):
    return seconds, ease, changes


COMBOS = {"sword/combo": ["sword/strike_1", "sword/strike_2", "sword/strike_3", "sword/strike_4"]}

# name: (first pose, loops, moments). The length of a moment is the time it takes to reach it.
ANIMS = {
    "sword/stance": (SWORD_STANCE, True, [
        move(1.0, torso=(8, 0, -11), move=(0, 0, -1.75), hand_r=(7.5, 3.4, 15.0), hand_l=(-3.2, 6.4, 18.0)),
        move(1.0, **{k: SWORD_STANCE[k] for k in ("torso", "move", "hand_r", "hand_l")}),
    ]),
    # from the right shoulder down to the left hip
    "sword/strike_1": (SWORD_STANCE, False, [
        move(0.14, "smooth", hips=(0, 0, -42), torso=(-4, 6, -34), move=(0.4, -0.8, -1.2), hand_r=(8.5, -2.5, 25.5), elbow_r=(1, -0.6, -0.2),
             blade=(0.35, -0.75, 0.6), edge=(-0.3, 0.6, 0.8), hand_l=(-4.5, 5.5, 20.5)),
        move(0.09, "in", hips=(0, 0, -6), torso=(12, 0, 8), move=(0, 1.8, -1.8), hand_r=(3.5, 8.2, 20.5), elbow_r=(0.9, -0.2, -0.5),
             blade=(0.15, 0.95, 0.35), edge=(-0.6, 0.1, -0.8), hand_l=(-7, 1.5, 18), foot_r=(3.4, -3.0, 0, -45)),
        move(0.07, "line", hips=(0, 0, 14), torso=(20, -4, 26), move=(-0.3, 2.6, -2.3), hand_r=(-4.0, 7.2, 14.5), elbow_r=(0.5, 0.2, -0.9),
             blade=(-0.75, 0.5, -0.45), edge=(-0.7, -0.4, -0.6), hand_l=(-8.5, -2.5, 17)),
        move(0.18, "out", hips=(0, 0, 18), torso=(21, -5, 32), hand_r=(-5.2, 5.4, 13.2), blade=(-0.9, -0.1, -0.45), hand_l=(-8.8, -3.4, 16.4)),
        move(0.34, "smooth", **SWORD_STANCE),
    ]),
    # back up on the other side, on the way out of the first one
    "sword/strike_2": ({**SWORD_STANCE, "hips": (0, 0, 18), "torso": (21, -5, 32), "move": (-0.3, 2.6, -2.3), "hand_r": (-5.2, 5.4, 13.2),
                        "elbow_r": (0.5, 0.2, -0.9), "blade": (-0.9, -0.1, -0.45), "edge": (-0.7, -0.4, -0.6), "hand_l": (-8.8, -3.4, 16.4)}, False, [
        move(0.12, "smooth", hips=(0, 0, 24), torso=(22, -6, 38), move=(-0.6, 2.0, -3.2), hand_r=(-6.0, 4.6, 12.4), blade=(-0.86, -0.12, -0.50), edge=(-0.45, -0.3, -0.85)),
        move(0.09, "in", hips=(0, 0, 0), torso=(10, 0, 4), move=(0, 2.4, -2.0), hand_r=(2.6, 9.0, 16.6), elbow_r=(0.9, -0.3, -0.6), blade=(-0.12, 0.98, -0.10),
             edge=(-0.75, -0.15, -0.65), hand_l=(-7, -1, 18), foot_r=(3.4, 0.6, 0, -40)),
        move(0.07, "line", hips=(0, 0, -28), torso=(-4, 5, -26), move=(0.4, 2.0, -1.0), hand_r=(10.2, 4.2, 25.5), elbow_r=(0.7, -0.8, -0.4), blade=(0.62, 0.30, 0.72),
             edge=(0.21, -0.93, 0.2), hand_l=(-6, 3.5, 18)),
        move(0.18, "out", hips=(0, 0, -36), torso=(-7, 6, -32), hand_r=(11.0, 1.2, 27.0), blade=(0.62, -0.25, 0.74), edge=(0.2, -0.95, -0.5), hand_l=(-5.4, 4.8, 18.6)),
        move(0.34, "smooth", **SWORD_STANCE),
    ]),
    # the whole body turns, and the blade with it, flat
    "sword/strike_3": ({**SWORD_STANCE, "hips": (0, 0, -36), "torso": (-7, 6, -32), "move": (0.4, 2.0, -1.0), "hand_r": (11.0, 1.2, 27.0),
                        "elbow_r": (0.7, -0.8, -0.4), "blade": (0.62, -0.25, 0.74), "edge": (0.2, -0.95, -0.5), "hand_l": (-5.4, 4.8, 18.6)}, False, [
        move(0.13, "smooth", hips=(0, 0, -48), torso=(6, 2, -40), move=(0.4, 0.6, -2.4), hand_r=(8.6, -5.0, 19.5), elbow_r=(1, -0.2, -0.3), blade=(0.6, -0.8, 0.02),
             edge=(-0.8, -0.6, 0), hand_l=(-3.4, 6.2, 19.0), foot_r=(3.8, -3.6, 0, -60)),
        move(0.09, "in", hips=(0, 0, -5), torso=(10, 0, 4), move=(0, 2.4, -2.6), hand_r=(4.6, 8.4, 19.0), blade=(0.25, 0.97, 0.0), edge=(-1, 0.2, 0), hand_l=(-8, 1.5, 18.5)),
        move(0.08, "line", hips=(0, 0, 26), torso=(10, -2, 40), move=(-0.5, 2.8, -2.6), hand_r=(-7.0, 6.0, 18.6), elbow_r=(0.3, 0.7, -0.7), blade=(-0.97, 0.15, 0.05),
             edge=(-0.2, -1, 0), hand_l=(-8.4, -5, 19.5)),
        move(0.20, "out", hips=(0, 0, 32), torso=(9, -2, 48), hand_r=(-8.4, 3.6, 18.8), blade=(-0.75, -0.65, 0.1), hand_l=(-7.4, -6.4, 20)),
        move(0.36, "smooth", **SWORD_STANCE),
    ]),
    # gathers behind the hip, then a long lunge
    "sword/strike_4": ({**SWORD_STANCE, "hips": (0, 0, 32), "torso": (9, -2, 48), "move": (-0.5, 2.8, -2.6), "hand_r": (-8.4, 3.6, 18.8),
                        "elbow_r": (0.3, 0.7, -0.7), "blade": (-0.75, -0.65, 0.1), "edge": (-0.2, -1, 0), "hand_l": (-7.4, -6.4, 20)}, False, [
        move(0.12, "smooth", hips=(0, 0, -6), torso=(6, 0, 6), move=(0, 0.8, -2.0), hand_r=(0.6, 8.0, 20.0), elbow_r=(0.8, -0.1, -0.7), blade=(-0.55, 0.45, 0.70), edge=(-0.6, -0.8, 0.05),
             hand_l=(-6.5, 3.0, 19.0)),
        move(0.14, "smooth", hips=(0, 0, -58), torso=(2, 0, -30), move=(0.5, -1.4, -2.2), hand_r=(6.2, -5.4, 17.5), elbow_r=(0.7, -0.9, 0.3), blade=(-0.18, 0.98, 0.06),
             edge=(0, 0, -1), hand_l=(-2.0, 7.6, 19.5), foot_l=(-1.6, 3.0, 1.2, 0)),
        move(0.08, "in", hips=(0, 0, -4), torso=(14, 0, 14), move=(0, 4.8, -3.4), hand_r=(3.6, 13.0, 19.6), elbow_r=(0.7, -0.3, -0.7), blade=(-0.06, 1, 0.02),
             hand_l=(-8.4, -0.5, 20.5), foot_l=(-1.8, 10.4, 0, 0), foot_r=(3.6, -4.4, 0, -60)),
        move(0.14, "out", hips=(0, 0, 12), torso=(17, 0, 30), move=(0, 6.0, -4.6), hand_r=(2.4, 19.5, 18.8), hand_l=(-9.5, -3.5, 22.5)),
        move(0.12, "line"),
        move(0.40, "smooth", **SWORD_STANCE),
    ]),
    # both hands, from far above the head: made to break a guard
    "sword/heavy": (SWORD_STANCE, False, [
        move(0.34, "smooth", hips=(0, 0, -30), torso=(-16, 2, -14), head=(-4, 0, 0), move=(0.2, -2.0, -1.0), hand_r=(2.2, -1.2, 30.2), elbow_r=(1, 0.5, 0.1), blade=(0.12, -0.82, 0.55),
             edge=(0, 0.6, 0.8), elbow_l=(-1, 0.5, 0.1), both=1.0, foot_l=(-2.2, 2.4, 1.6, 0)),
        move(0.10, "smooth", torso=(-19, 2, -16), move=(0.2, -2.4, -1.2), blade=(0.12, -0.92, 0.36)),
        move(0.09, "in", hips=(0, 0, -14), torso=(14, 0, -6), head=(4, 0, 0), move=(0, 2.6, -2.2), hand_r=(1.6, 8.4, 24.0), elbow_r=(0.9, -0.1, -0.6), blade=(0, 0.85, 0.52),
             edge=(0, 0.5, -0.85), elbow_l=(-0.9, -0.1, -0.6), foot_l=(-2.2, 7.0, 0, 0)),
        move(0.06, "line", hips=(0, 0, -8), torso=(34, 0, 0), head=(10, 0, 0), move=(0, 4.0, -4.0), hand_r=(0.8, 10.0, 12.0), blade=(0, 0.93, -0.36), edge=(0, -0.36, -0.93)),
        move(0.22, "out", torso=(38, 0, 2), move=(0, 4.2, -4.5), hand_r=(0.6, 9.4, 10.2), blade=(-0.02, 0.9, -0.42)),
        move(0.46, "smooth", **SWORD_STANCE),
    ]),
    # the blade across the chest, the left palm behind it
    "sword/guard": (SWORD_STANCE, False, [
        move(0.12, "out", hips=(0, 0, -20), torso=(4, 0, -4), move=(0, -0.6, -2.0), hand_r=(5.4, 6.4, 17.0), elbow_r=(0.8, -0.3, -0.8), blade=(-0.72, 0.16, 0.68), edge=(0.3, 1, 0.1),
             hand_l=(-3.0, 7.6, 23.2), elbow_l=(-0.8, 0.0, -0.8)),
        move(0.40, "smooth", move=(0, -0.7, -2.2)),
    ]),
    # beats the blow away to the left, sharp, then holds an instant
    "sword/deflect_1": ({**SWORD_STANCE, "hand_r": (5.4, 6.4, 17.0), "blade": (-0.72, 0.16, 0.68), "edge": (0.3, 1, 0.1), "hand_l": (-3.0, 7.6, 23.2)}, False, [
        move(0.05, "line", hips=(0, 0, -34), torso=(2, 0, -26), move=(0.2, -0.4, -1.8), hand_r=(8.4, 4.6, 18.4), elbow_r=(0.9, -0.5, -0.4), blade=(-0.10, 0.35, 0.93), edge=(0.15, 0.93, -0.33)),
        move(0.07, "in", hips=(0, 0, 6), torso=(6, -4, 18), move=(-0.2, 0.9, -2.0), hand_r=(-1.0, 8.8, 20.0), elbow_r=(0.8, 0.1, -0.8), blade=(-0.62, 0.45, 0.64), edge=(0.45, 0.88, -0.15),
             hand_l=(-7.4, 1.0, 18.0)),
        move(0.14, "out", torso=(6, -5, 24), hand_r=(-2.6, 8.4, 20.2), blade=(-0.78, 0.30, 0.55), edge=(0.35, 0.93, 0)),
        move(0.26, "smooth", **SWORD_STANCE),
    ]),
}


def chained(names):
    """
    Blows that follow each other as in the game: each one starts before the one before goes back to rest. From one to the
    next a sword may be turned by half a turn on itself: its two edges are the same, whoever mixes them must know it.
    """
    out = []
    for name in names:
        rest = moments(name)[-2][0] if name != names[-1] else moments(name)[-1][0]
        out += frames(name)[:round(rest * RATE) + 1]
    return out


def moments(name):
    """The whole pose at each moment, with its time and how it is reached."""
    first, _, steps = ANIMS[name]
    pose, time, out = dict(first), 0.0, []
    out.append((0.0, "line", pose))
    for seconds, ease, changes in steps:
        pose = {**pose, **({"both": 0.0} if "both" not in changes and "hand_l" in changes else {}), **changes}
        time += seconds
        out.append((time, ease, pose))
    return out


def mixed(a, b, k):
    out = {}
    for key, x in a.items():
        y = b[key]
        if key in ("blade", "edge", "elbow_r", "elbow_l"):
            out[key] = rig.slerp_dir(x, y, k)
        elif isinstance(x, tuple):
            out[key] = rig.lerp(x, y, k)
        elif isinstance(x, bool):
            out[key] = y
        else:
            out[key] = x + (y - x) * k
    return out


def around_shoulders(a, b, pose, k):
    """The hands go around the shoulders, never through them."""
    before, after, now = rig.shoulders(a), rig.shoulders(b), rig.shoulders(pose)
    out = dict(pose)
    for i, key in enumerate(("hand_r", "hand_l")):
        u, v = rig.sub(a[key], before[i]), rig.sub(b[key], after[i])
        far = rig.length(u) + (rig.length(v) - rig.length(u)) * k
        out[key] = rig.add(now[i], rig.mul(rig.slerp_dir(u, v, k), far))
    return out


def pose_at(keys, grips, time):
    """The pose at a time, and how the weapon is turned: from one moment to the next, so that it never spins on itself."""
    for i, ((t0, _, a), (t1, ease, b)) in enumerate(zip(keys, keys[1:])):
        if time <= t1 + 1e-6:
            k = EASE[ease](min(1, (time - t0) / (t1 - t0)))
            return around_shoulders(a, b, mixed(a, b, k), k), rig.slerp(grips[i], grips[i + 1], k)
    return keys[-1][2], grips[-1]


def steady(poses):
    """An elbow points where it is told to, but takes a few frames to go from one side of the arm to the other."""
    ways = [rig.arms(p) for p in poses]
    for arm, key in enumerate(("elbow_r", "elbow_l")):
        way = [rig.sub(w[arm][1], w[arm][0]) for w in ways]
        bends = [rig.unit(rig.square(p[key], w)) for p, w in zip(poses, way)]
        for _ in range(STEADY):
            around = [rig.add(rig.add(bends[max(0, i - 1)], bends[min(len(bends) - 1, i + 1)]), rig.mul(b, 2)) for i, b in enumerate(bends)]
            bends = [bends[0]] + [rig.unit(rig.square(rig.add(b, (0.01, 0.02, -0.03)), w)) for b, w in zip(around[1:-1], way[1:-1])] + [bends[-1]]
        poses = [{**p, key: b} for p, b in zip(poses, bends)]
    return poses


def frames(name):
    """Each frame: the rotation of each bone in its parent, and the shift of the hips."""
    keys, grips = moments(name), []
    for _, _, pose in keys:
        grips.append(rig.grip(pose, grips[-1] if grips else None))
    poses = [pose_at(keys, grips, i / RATE) for i in range(round(keys[-1][0] * RATE) + 1)]
    return [rig.solve(pose, weapon) for pose, (_, weapon) in zip(steady([p for p, _ in poses]), poses)]


def to_game(q):
    """In a model of the game x goes to the left, y down and z back."""
    return [round(q[1] * -1, 4), round(q[3] * -1, 4), round(q[2] * -1, 4), round(q[0], 4)]


def cut(name):
    """When the blade cuts, for its trail: from the start of the blow to the end of what follows it."""
    steps = moments(name)
    blow = next((i for i, (_, ease, _) in enumerate(steps) if ease == "in"), None)
    if blow is None or not any(k in name for k in ("strike", "heavy")):
        return 0, 0
    return steps[blow - 1][0], steps[blow + 1][0]


def export():
    for name in ANIMS:
        path = os.path.join(OUT, name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        poses = frames(name)
        bones, last = {}, {}
        for bone in rig.BONES:
            row = []
            for rotations, _ in poses:
                q = rotations[bone]
                if bone in last and rig.dot(q, last[bone]) < 0:     # the same rotation, on the same side as before
                    q = rig.mul(q, -1)
                last[bone] = q
                row.append(to_game(q))
            bones[bone] = row
        data = {"rate": RATE, "loop": ANIMS[name][1], "cut_from": round(cut(name)[0], 3), "cut_to": round(cut(name)[1], 3), "rest": round(moments(name)[-2][0], 3),
                "hips": [[round(-m[0], 3), round(-m[2], 3), round(-m[1], 3)] for _, m in poses], "bones": bones}
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, separators=(",", ":"))
        print(name, len(poses), "frames")


if __name__ == "__main__":
    export()
