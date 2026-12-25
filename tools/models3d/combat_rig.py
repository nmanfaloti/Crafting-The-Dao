"""
The body that fights: joints of a Minecraft player with elbows, knees and a waist, moved by telling where the hands and the
feet are. Pure Python, no Blender: combat_anims.py describes the movements, combat_stage.py shows them.

Frame of the player, in pixels: x to their right, y ahead, z up, the origin on the ground between the feet.
"""
import math

Vec = tuple

HIP, WAIST, NECK, SHOULDER = 12.0, 12.0, 24.0, 22.0
SHOULDER_X, HIP_X = 5.0, 1.9
UPPER_ARM, FOREARM = 4.0, 5.0            # to the elbow, then to the grip inside the fist
THIGH, SHIN = 6.0, 6.0
BONES = ("hips", "torso", "head", "arm_r", "fore_r", "arm_l", "fore_l", "thigh_r", "shin_r", "thigh_l", "shin_l", "weapon")


# ------------------------------------------------------------------ vectors and quaternions (w, x, y, z)

def add(a, b): return tuple(x + y for x, y in zip(a, b))
def sub(a, b): return tuple(x - y for x, y in zip(a, b))
def mul(a, k): return tuple(x * k for x in a)
def dot(a, b): return sum(x * y for x, y in zip(a, b))
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def length(a): return math.sqrt(dot(a, a))
def unit(a): return mul(a, 1 / (length(a) or 1))
def lerp(a, b, k): return tuple(x + (y - x) * k for x, y in zip(a, b))


def qmul(a, b):
    w, x, y, z = a
    W, X, Y, Z = b
    return (w * W - x * X - y * Y - z * Z, w * X + x * W + y * Z - z * Y, w * Y - x * Z + y * W + z * X, w * Z + x * Y - y * X + z * W)


def conj(q): return (q[0], -q[1], -q[2], -q[3])


def turn(q, v):
    return qmul(qmul(q, (0, *v)), conj(q))[1:]


def about(axis, degrees):
    half = math.radians(degrees) / 2
    return (math.cos(half), *mul(unit(axis), math.sin(half)))


def euler(lean, side, twist):
    """Leans ahead, then to the right, then turns to the left; degrees."""
    return qmul(about((0, 0, 1), twist), qmul(about((0, 1, 0), side), about((1, 0, 0), -lean)))


def frame(x, y, z):
    """The rotation that brings the axes on these three, square to each other."""
    m = [[x[i], y[i], z[i]] for i in range(3)]
    t = m[0][0] + m[1][1] + m[2][2]
    if t > 0:
        s = 2 * math.sqrt(t + 1)
        q = (s / 4, (m[2][1] - m[1][2]) / s, (m[0][2] - m[2][0]) / s, (m[1][0] - m[0][1]) / s)
    else:
        i = max(range(3), key=lambda n: m[n][n])
        j, k = (i + 1) % 3, (i + 2) % 3
        s = 2 * math.sqrt(max(1e-12, 1 + m[i][i] - m[j][j] - m[k][k]))
        v = [0.0] * 3
        v[i], v[j], v[k] = s / 4, (m[j][i] + m[i][j]) / s, (m[k][i] + m[i][k]) / s
        q = ((m[k][j] - m[j][k]) / s, *v)
    return q


def slerp_dir(a, b, k):
    """From a direction to another, along the shortest way."""
    a, b = unit(a), unit(b)
    c = max(-1.0, min(1.0, dot(a, b)))
    if c > 0.9995:
        return unit(lerp(a, b, k))
    if c < -0.999:
        b = unit(add(b, (0.05, 0.03, 0.02)))
        c = dot(a, b)
    w = math.acos(c)
    return unit(add(mul(a, math.sin((1 - k) * w) / math.sin(w)), mul(b, math.sin(k * w) / math.sin(w))))


def slerp(a, b, k):
    c = dot(a, b)
    if c < 0:
        b, c = mul(b, -1), -c
    if c > 0.9995:
        return unit(lerp(a, b, k))
    w = math.acos(c)
    return add(mul(a, math.sin((1 - k) * w) / math.sin(w)), mul(b, math.sin(k * w) / math.sin(w)))


# ------------------------------------------------------------------ the body

def square(v, way):
    """What is left of a direction once seen along another one."""
    way = unit(way)
    return sub(v, mul(way, dot(v, way)))


def grip(p, like=None):
    """How the weapon is turned. The two edges of a sword are the same: the one closest to `like` is taken."""
    blade = unit(p["blade"])
    edge = unit(square(p["edge"], blade))
    q = frame(cross(edge, blade), edge, blade)
    other = qmul(q, (0, 0, 0, 1))
    return other if like and abs(dot(other, like)) > abs(dot(q, like)) else q

def limb(start, target, first, second, bend, ahead):
    """
    Two bones from a joint to a target. `bend` is where the elbow or the knee points; `ahead` is 1 if the front of the limb looks
    that way (a knee), -1 if it looks the other way (an elbow).
    """
    way = sub(target, start)
    reach = max(abs(first - second) + 0.4, min(first + second - 0.02, length(way)))
    way = unit(way)
    bend = square(bend, way)
    bend = unit(bend if length(bend) > 1e-3 else square((0.3, 0.2, 1), way))
    along = (first * first - second * second + reach * reach) / (2 * reach)
    joint = add(start, add(mul(way, along), mul(bend, math.sqrt(max(0, first * first - along * along)))))
    end = add(start, mul(way, reach))
    hinge = unit(cross(mul(bend, ahead), mul(way, -1)))

    def bone(a, b):
        z = unit(sub(a, b))
        return frame(hinge, cross(z, hinge), z)
    return bone(start, joint), bone(joint, end), end


def shoulders(p):
    torso = qmul(euler(*p["hips"]), euler(*p["torso"]))
    centre = add((0, 0, HIP), p["move"])
    return tuple(add(centre, turn(torso, (x, 0, SHOULDER - WAIST))) for x in (SHOULDER_X, -SHOULDER_X))


def arms(p):
    """Where the arms start and where they go, for one moment of a movement."""
    from_r, from_l = shoulders(p)
    _, _, hand = limb(from_r, p["hand_r"], UPPER_ARM, FOREARM, p["elbow_r"], -1)
    # the other hand on the handle, that far from the first
    to_l = lerp(p["hand_l"], add(hand, mul(unit(p["blade"]), p["hold"])), p["both"])
    return (from_r, p["hand_r"]), (from_l, to_l)


def solve(p, weapon=None):
    """The rotation of each bone in its parent, and the shift of the hips, for one moment of a movement."""
    hips = euler(*p["hips"])
    torso = qmul(hips, euler(*p["torso"]))
    centre = add((0, 0, HIP), p["move"])
    head = euler(*p["head"])                                        # looks at the enemy, whatever the body does
    weapon = weapon or grip(p)
    (from_r, to_r), (from_l, to_l) = arms(p)
    arm_r, fore_r, _ = limb(from_r, to_r, UPPER_ARM, FOREARM, p["elbow_r"], -1)
    arm_l, fore_l, _ = limb(from_l, to_l, UPPER_ARM, FOREARM, p["elbow_l"], -1)

    out = {"hips": hips, "torso": qmul(conj(hips), torso), "head": qmul(conj(torso), head)}
    out["arm_r"], out["fore_r"] = qmul(conj(torso), arm_r), qmul(conj(arm_r), fore_r)
    out["arm_l"], out["fore_l"] = qmul(conj(torso), arm_l), qmul(conj(arm_l), fore_l)
    out["weapon"] = qmul(conj(fore_r), weapon)
    for side, x in (("r", HIP_X), ("l", -HIP_X)):
        foot, yaw = p["foot_" + side][:3], p["foot_" + side][3]
        knee = (-math.sin(math.radians(yaw)), math.cos(math.radians(yaw)), 0.25)
        thigh, shin, _ = limb(add(centre, turn(hips, (x, 0, 0))), foot, THIGH, SHIN, knee, 1)
        out["thigh_" + side], out["shin_" + side] = qmul(conj(hips), thigh), qmul(conj(thigh), shin)
    return out, p["move"]
