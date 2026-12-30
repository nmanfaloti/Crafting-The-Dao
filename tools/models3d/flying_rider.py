"""
How one stands on a flying artifact.

    python tools/models3d/flying_rider.py

Writes combat_anim/flight/*.json. The feet stand on z = 0, their middle at (0, 0), x to the right, y ahead, z up. Lengths are in pixels.
"""
import json
import math

import numpy as np

from boxes import turned
from pixel_pots import save

# how far the body is turned aside, in radians
ASIDE = -.40 * math.pi
WAIST, KNEE, HIP, SOLE = 12, 6, 1.9, 6


def turn(x=0.0, y=0.0, z=0.0):
    return turned(*(math.degrees(i) for i in (x, y, z)))


def rider(lean):
    """Feet along the blade, knees a little bent, hands behind the back, the head to where it goes. lean: towards it."""
    return {
        "hips": turn(z=ASIDE), "torso": turn(-lean * .3, -lean * 1.25), "head": turn(0, lean * .8, 1.05),
        "arm_r": turn(-.55, -.10), "fore_r": turn(0, 1.05), "arm_l": turn(-.55, .10), "fore_l": turn(0, -1.05),
        "thigh_r": turn(.12, -.42 - lean * .3), "shin_r": turn(-.34, .30), "thigh_l": turn(.12, .40 - lean * .3), "shin_l": turn(-.34, -.20),
        "weapon": turn(),
    }


def lowest(bones):
    """How high the lowest corner of the soles is."""
    out = []
    for side, x in (("r", HIP), ("l", -HIP)):
        thigh = bones["hips"] @ bones["thigh_" + side]
        knee = np.array((0, 0, WAIST)) + bones["hips"] @ (x, 0, 0) + thigh @ (0, 0, -KNEE)
        out += [(knee + thigh @ bones["shin_" + side] @ (a, b, -SOLE))[2] for a in (-2, 2) for b in (-2, 2)]
    return min(out)


def quaternion(m):
    """x, y, z, w in the frame of the models of the game: x to the left, y down, z back."""
    w = math.sqrt(max(0, 1 + np.trace(m))) / 2
    x, y, z = (m[2, 1] - m[1, 2]) / (4 * w), (m[0, 2] - m[2, 0]) / (4 * w), (m[1, 0] - m[0, 1]) / (4 * w)
    return [round(float(i), 4) for i in (-x, -z, -y, w)]


def poses():
    for name, lean in (("ride", .05), ("ride_fast", .24)):
        bones = rider(lean)
        save(f"combat_anim/flight/{name}.json", json.dumps({
            "rate": 1, "loop": False, "cut_from": 0, "cut_to": 0, "rest": 0, "hold": 0,
            "hips": [[0, round(float(lowest(bones)), 3), 0]], "bones": {bone: [quaternion(m)] for bone, m in bones.items()}}, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    poses()
