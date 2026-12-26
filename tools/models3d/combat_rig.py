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


# ------------------------------------------------------------------ the arms: joints that go no further than those of a person

ELBOW_OUT = 1.0                          # the arm hangs that far outside of its joint
# degrees. swing: across the chest to behind; lift: from hanging down to above the head; elbow: from tucked in to raised aside;
# flex: of the elbow; cock: from the blade that prolongs the arm to the blade square to it, thumb first; roll: palm up to palm down
LIMITS = ((-48, 100), (-35, 155), (-15, 95), (4, 125), (6, 95), (-75, 75))
# where an arm likes to be, and how much it minds being elsewhere
EASY = ((15, 0.10), (55, 0.02), (30, 0.25), (45, 0.06), (55, 0.08), (0, 0.18))


def joints(a):
    """The upper arm in the chest, the forearm in the upper arm and the weapon in the hand, for the angles of a right arm."""
    swing, lift, elbow, flex, cock, roll = a
    upper = qmul(about((0, 0, 1), -swing), qmul(about((1, 0, 0), lift), about((0, 0, 1), elbow)))
    c = math.radians(cock)
    blade, edge = (0, math.sin(c), -math.cos(c)), (0, -math.cos(c), -math.sin(c))
    return upper, about((1, 0, 0), flex), qmul(about((0, 0, 1), roll), frame(cross(edge, blade), edge, blade))


def reach(upper, fore):
    """Where the hand is from the shoulder."""
    return add(turn(upper, (ELBOW_OUT, 0, -UPPER_ARM)), turn(qmul(upper, fore), (0, 0, -FOREARM)))


def between_ways(a, b):
    """The shortest turn from a direction to another."""
    a, b = unit(a), unit(b)
    return unit((1 + dot(a, b), *cross(a, b)))


def brought(upper, fore, shift):
    """An arm whose hand is moved by so much: the elbow opens or closes as needed, then the whole arm turns."""
    hand = add(reach(upper, fore), shift)
    far = length(hand)
    low, high = LIMITS[3]                                           # the more it is bent, the nearer the hand
    if length(shift) > 1e-6:
        for _ in range(24):
            middle = (low + high) / 2
            low, high = (middle, high) if length(reach(upper, about((1, 0, 0), middle))) > far else (low, middle)
        rest = length(reach(upper, fore))
        wanted = about((1, 0, 0), (low + high) / 2)
        fore = wanted if abs(length(reach(upper, wanted)) - far) < abs(rest - far) else fore
    return qmul(between_ways(reach(upper, fore), hand), upper), fore


def mirrored(q):
    return (q[0], q[1], -q[2], -q[3])


def fit(hand, blade=None, edge=None, start=None, fine=False, sharp=False):
    """
    The angles of an arm that best bring its hand there, its weapon pointing that way, and stay easy for a person. Everything is in
    the frame of the chest, from the shoulder. `start`: the angles just before, that it would rather not leave. `sharp`: the
    weapon has one edge only.
    """
    def cost(a):
        upper, fore, weapon = joints(a)
        gap = sub(reach(upper, fore), hand)
        total = 14 * dot(gap, gap)
        if blade:
            held = qmul(qmul(upper, fore), weapon)
            total += 220 * (1 - dot(turn(held, (0, 0, 1)), blade))
            if edge:
                facing = dot(turn(held, (0, 1, 0)), edge)
                total += 25 * (1 - (facing if sharp else abs(facing)))
        for x, (easy, minds) in zip(a, EASY):
            total += minds * ((x - easy) / 10) ** 2
        if start:
            total += sum(0.05 * ((x - y) / 10) ** 2 for x, y in zip(a, start))
        return total

    seeds = [start] if start and fine else [(sw, li, el, 50, 50, ro) for sw in (-20, 20, 60) for li in (30, 80, 120) for el in (0, 60) for ro in (-50, 0, 50)]
    if not fine:
        seeds = sorted(seeds + ([start] if start else []), key=cost)[:8]
    best = None
    for seed in seeds:
        a, now, step = list(seed), cost(seed), 6.0 if fine else 20.0
        while step > 0.2:
            better = False
            for i, (low, high) in enumerate(LIMITS):
                for way in (step, -step):
                    b = a[:]
                    b[i] = max(low, min(high, b[i] + way))
                    c = cost(b)
                    if c < now - 1e-9:
                        a, now, better = b, c, True
            if not better:
                step /= 2
        if best is None or now < best[0]:
            best = (now, tuple(a))
    return best[1]


# ------------------------------------------------------------------ the body

WAIST_TWIST = 22.0                       # the chest and the hips turn together, but for this
NECK_TWIST = 60.0


def square(v, way):
    """What is left of a direction once seen along another one."""
    way = unit(way)
    return sub(v, mul(way, dot(v, way)))


def limb(start, target, first, second, bend):
    """Two bones from a hip to a foot; the knee points towards `bend`."""
    way = sub(target, start)
    far = max(abs(first - second) + 0.4, min(first + second - 0.02, length(way)))
    way = unit(way)
    bend = unit(square(bend, way))
    along = (first * first - second * second + far * far) / (2 * far)
    joint = add(start, add(mul(way, along), mul(bend, math.sqrt(max(0, first * first - along * along)))))
    end = add(start, mul(way, far))
    hinge = unit(cross(bend, mul(way, -1)))

    def bone(a, b):
        z = unit(sub(a, b))
        return frame(hinge, cross(z, hinge), z)
    return bone(start, joint), bone(joint, end)


def trunk(p):
    """The hips and the chest of a body that turns by `turn` degrees to the left and leans over its hips by `lean`."""
    hips = p["turn"] * 0.62
    hips = max(p["turn"] - WAIST_TWIST, min(p["turn"] + WAIST_TWIST, hips))
    return euler(p["lean"] * 0.3, 0, hips), euler(p["lean"], p["side"], p["turn"])


def whole(p):
    """The turn of the whole body in one piece, around its hips: a spin to the left, and a somersault ahead."""
    return qmul(about((0, 0, 1), p["spin"]), about((1, 0, 0), -p["flip"]))


def solve(p):
    """The rotation of each bone in its parent, and the shift of the hips. The arms are already told by their joints."""
    hips, torso = trunk(p)
    centre = add((0, 0, HIP), p["move"])
    look = max(-NECK_TWIST, min(NECK_TWIST, -p["turn"]))            # at the enemy, as far as the neck goes
    out = {"hips": hips, "torso": qmul(conj(hips), torso), "head": qmul(conj(torso), euler(p["lean"] * 0.3 + p["nod"], 0, p["turn"] + look))}
    out["arm_r"], out["fore_r"], out["weapon"] = p["arm_r"], p["fore_r"], p["weapon"]
    out["arm_l"], out["fore_l"] = mirrored(p["arm_l"]), mirrored(p["fore_l"])
    if "weapon_l" in p:
        out["weapon_l"] = mirrored(p["weapon_l"])
    for side, x in (("r", HIP_X), ("l", -HIP_X)):
        foot, yaw = p["foot_" + side][:3], p["foot_" + side][3]
        # a knee goes where the foot points and where the hips look, half and half
        yaw = (yaw + p["turn"] * 0.62) / 2
        knee = (-math.sin(math.radians(yaw)), math.cos(math.radians(yaw)), 0.1)
        thigh, shin = limb(add(centre, turn(hips, (x, 0, 0))), foot, THIGH, SHIN, knee)
        out["thigh_" + side], out["shin_" + side] = qmul(conj(hips), thigh), qmul(conj(thigh), shin)
    out["hips"] = qmul(whole(p), out["hips"])
    return out, p["move"]
