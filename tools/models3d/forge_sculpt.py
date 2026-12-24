"""Sculpts the giant spirits of the forge weapons (skull, reaper, dragon, meteor) in Blender, as distance fields.

    blender -b -P tools/models3d/forge_sculpt.py -- <shape|all> [preview folder]

Each shape is smooth unions and cuts on a fine grid, turned into a mesh by OpenVDB and thinned out; its normals and its shadows in the
hollows come from the fine field, so that a light mesh keeps the look of a heavy one. Front is +z, up is +y.
"""
import math, os, struct, sys
import bpy, numpy as np, openvdb

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src/main/resources/assets/ctdmod/models/forge_spirit")
BONE, DARK, TOOTH, EYE, HORN, HAIR, CLOTH, ROCK, HIDE, BELLY, TONGUE = range(11)


def noise(seed, *axes):
    """Smooth noise from a small random lattice, about -1 to 1."""
    lattice = np.random.default_rng(seed).uniform(-1, 1, (32, 32, 32)).astype(np.float32)
    cells = [np.floor(a).astype(np.int32) for a in axes]
    parts = [(lambda f: f * f * (3 - 2 * f))(a - c) for a, c in zip(axes, cells)]
    total = 0
    for corner in range(8):
        weight, index = 1, []
        for axis in range(3):
            up = corner >> axis & 1
            weight = weight * (parts[axis] if up else 1 - parts[axis])
            index.append((cells[axis] + up) & 31)
        total = total + weight * lattice[tuple(index)]
    return total


class Clay:
    """A distance field on a grid. Shapes given with {@code both} are mirrored on the other side of x = 0."""

    def __init__(self, low, high, cell):
        self.low, self.cell = np.array(low, np.float32), cell
        self.axes = [np.arange(a, b, cell, dtype=np.float32) for a, b in zip(low, high)]
        self.field = np.full([len(a) for a in self.axes], 9, np.float32)
        self.matter = np.zeros(self.field.shape, np.uint8)

    def window(self, low, high, margin):
        cut = []
        for axis, a, b in zip(self.axes, low, high):
            i, j = np.searchsorted(axis, (a - margin, b + margin))
            cut.append(slice(max(0, i - 1), max(i + 1, j + 1)))
        return tuple(cut)

    def _apply(self, low, high, distance, k, cut, matter, both):
        for side in ((1, -1) if both else (1,)):
            a, b = np.array(low, float), np.array(high, float)
            if side < 0:
                a[0], b[0] = -b[0], -a[0]
            w = self.window(a, b, 0.06 + 1.5 * k)
            if min(self.field[w].shape) < 1:
                continue
            x, y, z = np.meshgrid(*(axis[s] for axis, s in zip(self.axes, w)), indexing="ij", sparse=False)
            d = distance(x * side, y, z).astype(np.float32)
            old = self.field[w]
            if cut:
                h = np.maximum(k - np.abs(old + d), 0) / max(k, 1e-6)
                new = np.maximum(old, -d) + h * h * k / 4
                if matter is not None:
                    self.matter[w] = np.where(-d > old - 0.5 * k, matter, self.matter[w])
            else:
                h = np.maximum(k - np.abs(old - d), 0) / max(k, 1e-6)
                new = np.minimum(old, d) - h * h * k / 4
                if matter is not None:
                    self.matter[w] = np.where(d < old, matter, self.matter[w])
            self.field[w] = new

    def ball(self, c, r, k=0.03, cut=False, matter=None, both=False, turn=(0, 0, 0)):
        r = np.array(r if np.ndim(r) else (r, r, r), float)
        m, reach = rotation(turn), max(r)

        def distance(x, y, z):
            p = local(x, y, z, c, m)
            k0 = np.sqrt(sum((p[i] / r[i]) ** 2 for i in range(3)))
            k1 = np.sqrt(sum((p[i] / r[i] ** 2) ** 2 for i in range(3)))
            return k0 * (k0 - 1) / np.maximum(k1, 1e-6)
        self._apply(np.array(c) - reach, np.array(c) + reach, distance, k, cut, matter, both)

    def box(self, c, half, round_=0.02, k=0.02, cut=False, matter=None, both=False, turn=(0, 0, 0), taper=0):
        m, reach = rotation(turn), float(np.linalg.norm(half)) + round_

        def distance(x, y, z):
            px, py, pz = local(x, y, z, c, m)
            thin = 1 + taper * py / half[1]
            q = [np.abs(px / thin) - half[0] + round_, np.abs(py) - half[1] + round_, np.abs(pz / thin) - half[2] + round_]
            return np.sqrt(sum(np.maximum(a, 0) ** 2 for a in q)) + np.minimum(np.maximum(np.maximum(q[0], q[1]), q[2]), 0) - round_
        self._apply(np.array(c) - reach, np.array(c) + reach, distance, k, cut, matter, both)

    def tube(self, points, radii, k=0.03, cut=False, matter=None, both=False, flat=1.0, smooth=6):
        """Along a smooth curve through points, with a radius at each of them; flat < 1 squeezes it along x."""
        p, r = curve(points, radii, smooth)
        reach = max(r)

        def distance(x, y, z):
            best = None
            for a, b, ra, rb in zip(p, p[1:], r, r[1:]):
                d = b - a
                e = d * (1 / flat ** 2, 1, 1)
                along = np.clip(((x - a[0]) * e[0] + (y - a[1]) * e[1] + (z - a[2]) * e[2]) / max(float(d @ e), 1e-9), 0, 1)
                far = np.sqrt(((x - a[0] - along * d[0]) / flat) ** 2 + (y - a[1] - along * d[1]) ** 2 + (z - a[2] - along * d[2]) ** 2)
                far = (far - ra - along * (rb - ra)) * min(1, flat ** 0.5)
                best = far if best is None else np.minimum(best, far)
            return best
        self._apply(p.min(0) - reach, p.max(0) + reach, distance, k, cut, matter, both)

    def rough(self, size, depth, seed=1, only=None):
        x, y, z = np.meshgrid(*self.axes, indexing="ij")
        near = np.abs(self.field) < 4 * self.cell + depth * 2
        if only is not None:
            near &= np.isin(self.matter, only)
        self.field[near] += depth * noise(seed, x[near] / size + 40, y[near] / size + 40, z[near] / size + 40)

    def sample(self, points, source=None):
        source = self.field if source is None else source
        q = (points - self.low) / self.cell
        i = np.clip(np.floor(q).astype(int), 0, np.array(source.shape) - 2)
        f = np.clip(q - i, 0, 1)
        total = 0
        for corner in range(8):
            up = np.array([corner >> a & 1 for a in range(3)])
            total = total + np.prod(np.where(up, f, 1 - f), axis=1) * source[tuple((i + up).T)]
        return total

    def mesh(self, triangles):
        """The mesh, thinned out: points, normals, triangles, light left in the hollows, edges, matter."""
        grid = openvdb.FloatGrid(9.0)
        grid.copyFromArray(np.clip(self.field, -4 * self.cell, 4 * self.cell), tolerance=0)
        points, faces, quads = grid.convertToPolygons(isovalue=0.0, adaptivity=0.0)
        mesh = bpy.data.meshes.new("clay")
        mesh.from_pydata((np.asarray(points) * self.cell + self.low).tolist(), [], [tuple(q) for q in np.asarray(quads).tolist()] + [tuple(f) for f in np.asarray(faces).tolist()])
        thing = bpy.data.objects.new("clay", mesh)
        bpy.context.scene.collection.objects.link(thing)
        thin = thing.modifiers.new("thin", "DECIMATE")
        thin.ratio = min(1, triangles / (2 * len(quads) + len(faces)))
        thin.use_collapse_triangulate = True
        done = bpy.data.meshes.new_from_object(thing.evaluated_get(bpy.context.evaluated_depsgraph_get()))
        bpy.data.objects.remove(thing)
        p = np.empty(len(done.vertices) * 3, np.float32)
        done.vertices.foreach_get("co", p)
        p = p.reshape(-1, 3)
        done.calc_loop_triangles()
        t = np.empty(len(done.loop_triangles) * 3, np.int32)
        done.loop_triangles.foreach_get("vertices", t)
        t = t.reshape(-1, 3)
        h = 1.2 * self.cell
        n = np.stack([self.sample(p + np.eye(3)[a] * h) - self.sample(p - np.eye(3)[a] * h) for a in range(3)], 1)
        n /= np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
        face = np.cross(p[t[:, 1]] - p[t[:, 0]], p[t[:, 2]] - p[t[:, 0]])
        turned = (face * n[t].sum(1)).sum(1) < 0
        t[turned] = t[turned][:, ::-1]
        light = np.ones(len(p))
        for i, step in enumerate((0.03, 0.07, 0.14, 0.26)):
            light -= 0.42 * 0.72 ** i * np.clip(1 - self.sample(p + n * step) / step, 0, 1)
        edge = np.clip(0.5 + 6 * (self.sample(p + n * 0.02) - 0.02 + self.sample(p - n * 0.02) + 0.02) / 0.02 * 0.5, 0, 1)
        q = np.clip(np.round((p - n * self.cell - self.low) / self.cell).astype(int), 0, np.array(self.matter.shape) - 1)
        return p, n, t, np.clip(light, 0, 1), edge, self.matter[tuple(q.T)]


def rotation(turn):
    a, b, c = (math.radians(v) for v in turn)
    x = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return z @ y @ x


def local(x, y, z, c, m):
    dx, dy, dz = x - c[0], y - c[1], z - c[2]
    return [m[0][i] * dx + m[1][i] * dy + m[2][i] * dz for i in range(3)]


def curve(points, radii, smooth):
    points = np.array(points, float)
    radii = np.array(radii if np.ndim(radii) else [radii] * len(points), float)
    if len(points) < 3:
        return points, radii
    ends = np.vstack([2 * points[0] - points[1], points, 2 * points[-1] - points[-2]])
    out, sizes = [], []
    for i in range(len(points) - 1):
        a, b, c, d = ends[i:i + 4]
        for j in range(smooth):
            t = j / smooth
            out.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
            sizes.append(radii[i] + (radii[i + 1] - radii[i]) * t)
    return np.array(out + [points[-1]]), np.array(sizes + [radii[-1]])


def skull(clay, c=(0, 0, 0), s=1.0, gape=14):
    """A human skull, one block high at size 1, its jaw open by some degrees."""
    c = np.array(c, float)

    def at(*p):
        return tuple(c + s * np.array(p, float))

    def ball(p, r, k=0.03, **more):
        clay.ball(at(*p), tuple(s * v for v in r), k * s, **more)

    def tube(points, radii, k=0.03, **more):
        clay.tube([at(*p) for p in points], [s * r for r in radii], k * s, **more)

    ball((0, .20, -.13), (.335, .335, .43), matter=BONE)                                  # the vault
    ball((0, .17, .13), (.275, .235, .215), .12, matter=BONE)                             # the forehead
    ball((0, .06, -.42), (.20, .17, .16), .10, matter=BONE)
    ball((.40, .02, .10), (.105, .19, .20), .07, cut=True, both=True)                     # the temples
    tube([(.035, .055, .335), (.15, .115, .325), (.27, .075, .235), (.295, -.03, .20)], [.035, .046, .042, .034], .05, both=True, matter=BONE)
    tube([(.03, .035, .365), (.13, .075, .355), (.25, .135, .27)], [.030, .036, .020], .035, both=True, matter=BONE)   # a frown
    tube([(.055, -.12, .335), (.16, -.165, .315), (.255, -.12, .24), (.295, -.03, .20)], [.032, .040, .046, .034], .045, both=True, matter=BONE)
    tube([(.25, -.125, .245), (.335, -.105, .10), (.345, -.075, -.06), (.30, -.05, -.16)], [.046, .030, .026, .035], .035, both=True, matter=BONE)  # cheekbones
    ball((0, -.17, .20), (.165, .15, .155), .08, matter=BONE)                             # the upper jaw
    ball((0, -.265, .235), (.150, .062, .130), .05, matter=BONE)
    tube([(0, .075, .335), (0, -.005, .372), (0, -.062, .405)], [.034, .030, .024], .035, matter=BONE)
    ball((.142, -.025, .335), (.098, .082, .15), .030, cut=True, both=True, matter=DARK, turn=(0, 12, 14))   # orbits, frowning
    ball((.120, -.030, .22), (.060, .052, .12), .03, cut=True, both=True, matter=DARK)
    ball((.031, -.145, .385), (.036, .070, .13), .016, cut=True, both=True, matter=DARK, turn=(0, 0, 14))     # the nose
    ball((0, -.105, .385), (.024, .050, .10), .02, cut=True, matter=DARK)
    ball((.185, -.265, .16), (.045, .085, .12), .05, cut=True, both=True)                 # hollow cheeks
    ball((0, -.36, .05), (.12, .13, .20), .05, cut=True, matter=DARK)                     # the palate
    for i in range(7):                                                                    # upper teeth
        w = math.radians(6.5 + 14.5 * i)
        big = (1.0, .92, 1.10, .92, .95, 1.0, .95)[i]
        long = (.050, .046, .060, .046, .042, .038, .034)[i]
        clay.box(at(.138 * math.sin(w), -.325 - .2 * (long - .04), .205 + .145 * math.cos(w)), (s * .0165 * big, s * long, s * .017), s * .010, s * .006,
                 matter=TOOTH, both=True, turn=(0, math.degrees(w), 0), taper=.22)
        tube([(.142 * math.sin(w), -.27, .208 + .148 * math.cos(w)), (.140 * math.sin(w), -.20, .195 + .142 * math.cos(w))], [.013, .006], .02, both=True)
    hinge = np.array([0, -.10, -.06])
    m = rotation((gape, 0, 0))

    def low(*p):
        return tuple(hinge + m @ (np.array(p, float) - hinge))

    tube([low(.275, -.09, -.05), low(.285, -.24, -.045), low(.262, -.40, .015), low(.18, -.455, .20), low(.075, -.475, .315), low(0, -.478, .33)],
         [.036, .046, .052, .044, .048, .050], .035, both=True, matter=BONE)                # the lower jaw
    tube([low(.27, -.20, .0), low(.25, -.155, .035)], [.040, .016], .04, both=True, matter=BONE)
    ball(low(.05, -.515, .325), (.055, .034, .040), .04, both=True, matter=BONE)
    tube([low(.215, -.385, .115), low(.13, -.405, .25), low(0, -.41, .30)], [.036, .038, .036], .03, both=True, matter=BONE)
    for i in range(7):
        w = math.radians(6.5 + 14.8 * i)
        long = (.040, .040, .052, .042, .038, .034, .030)[i]
        x, y, z = low(.125 * math.sin(w), -.352 + .3 * (.04 - long), .175 + .135 * math.cos(w))
        clay.box(at(x, y, z), (s * .0148, s * long, s * .015), s * .009, s * .006, matter=TOOTH, both=True, turn=(gape, math.degrees(w), 0), taper=-.18)
    cracks = [[(.05, .47, .20), (.075, .40, .30), (.045, .34, .325), (.10, .28, .335), (.09, .20, .345)], [(.10, .28, .335), (.17, .25, .30)],
              [(-.22, .42, -.05), (-.25, .33, .07), (-.21, .27, .14), (-.255, .17, .20)], [(-.29, -.13, .22), (-.27, -.18, .235)]]
    for line in cracks:
        tube(line, [.012] * len(line), .008, cut=True, matter=DARK, smooth=2)


def make_skull():
    clay = Clay((-.52, -.78, -.72), (.52, .68, .60), .0065)
    skull(clay)
    clay.rough(.05, .0035, 3, (BONE,))
    clay.rough(.17, .008, 5, (BONE,))
    return clay, 9000


def make_reaper():
    """The reaper from its hood to its hips, where it turns to smoke; its hands are closed on a shaft along x, at z = 1.3."""
    clay = Clay((-2.3, -3.6, -1.6), (2.3, 1.25, 1.9), .021)
    x, y, z = np.meshgrid(*clay.axes, indexing="ij")
    w = np.arctan2(x, z)
    down = np.clip((.35 - y) / 3.6, 0, 1)                                                 # the cloak, a hollow bell with folds
    fold = .11 * down ** .6 * np.sin(w * 11 + 2.2 * noise(4, x * .9 + 9, y * .7 + 9, z * .9 + 9)) + .05 * down * np.sin(w * 23 + 3)
    wide = np.interp(y, [-3.6, -2.4, -1.2, -.75, -.45, -.2, .1, .4], [1.55, 1.05, .86, .92, 1.02, .82, .50, .30]) + fold
    deep = np.interp(y, [-3.6, -2.4, -1.2, -.6, -.2, .1, .4], [1.20, .80, .58, .60, .58, .46, .30]) + .8 * fold
    r = np.sqrt((x / wide) ** 2 + ((z + .15) / deep) ** 2)
    bell = np.abs((r - 1) * np.minimum(wide, deep)) - .045
    ragged = -3.05 + .55 * noise(8, w * 2.6 + 9, w * 0 + 3.3, w * 0 + 2.2) + .25 * noise(9, w * 8 + 9, w * 0 + 1.3, w * 0 + 5.2)
    bell = np.maximum(bell, np.maximum(ragged - y, y - .30))
    bell = np.maximum(bell, -(np.abs(x) - .30 * down - .02 + np.where(z > 0, 0, 9)))      # open at the front
    clay.field = np.minimum(clay.field, bell * .75).astype(np.float32)
    clay.matter[:] = CLOTH
    for i in range(5):                                                                     # the ribs, seen through the opening
        h = -.62 - .19 * i
        clay.tube([(0, h - .05, .30), (.20, h - .03, .27), (.40, h + .06, .08), (.36, h + .12, -.25), (.08, h + .14, -.42)], [.030, .036, .036, .032, .03], .02, both=True, matter=BONE)
    clay.tube([(0, -.42, .30), (0, -1.2, .33)], [.055, .030], .03, matter=BONE)
    for i in range(12):
        clay.ball((0, -.05 - .16 * i, -.32 + .10 * math.sin(i * .4)), (.085, .062, .085), .02, matter=BONE)
    hood = Clay((-2.3, -3.6, -1.6), (2.3, 1.25, 1.9), .021)                                # the hood, a deep pointed shell
    hood.ball((0, .30, -.16), (.70, .78, .74), matter=CLOTH)
    hood.ball((0, .72, -.62), (.32, .30, .48), .30, matter=CLOTH, turn=(24, 0, 0))
    hood.ball((0, -.25, -.10), (.88, .42, .66), .28, matter=CLOTH)
    skin = hood.field + .035 * np.sin(6 * y + 7 * np.abs(x) - 5 * z + noise(6, x * 2 + 9, y * 2 + 9, z * 2 + 9) * 2)
    opening = np.sqrt((x / .50) ** 2 + ((y - .14) / .66) ** 2) - 1 - .25 * np.clip(-y, 0, 1)
    shell = np.maximum(np.maximum(skin, -(skin + .075)), np.minimum(-opening * .5, z - .16 + .25 * np.clip(y - .2, 0, 1)))
    clay.matter = np.where(shell < clay.field, CLOTH, clay.matter)
    h = np.maximum(.08 - np.abs(clay.field - shell), 0) / .08
    clay.field = (np.minimum(clay.field, shell) - h * h * .02).astype(np.float32)
    clay.tube([(.40, -.36, .52), (.52, .10, .50), (.44, .58, .40), (.20, .84, .33), (0, .92, .31)], [.050, .052, .055, .06, .065], .05, both=True, matter=CLOTH)  # its hem
    skull(clay, (0, .16, .10), .98, 20)
    for side, reach in ((1, 1.02), (-1, -.62)):                                             # sleeves, then bones
        hand = np.array([reach, -1.05 + .10 * side, 1.25])
        elbow = np.array([side * 1.30, -1.25, .25])
        clay.tube([(side * .70, -.42, -.05), tuple((elbow + (side * .70, -.42, -.05)) / 2 + (side * .12, .1, 0)), tuple(elbow), tuple(elbow * .5 + hand * .5 + (0, .02, 0))],
                  [.27, .22, .20, .30], .12, matter=CLOTH)
        for i in range(4):                                                                 # the hanging cloth of the sleeve
            a = elbow * (1 - i * .16) + hand * i * .16
            clay.tube([tuple(a + (0, -.12, 0)), tuple(a + (side * .06, -.55 - .16 * i, -.05)), tuple(a + (side * .02, -.95 - .22 * (i % 3), .02))], [.16, .11, .02], .08, matter=CLOTH, flat=.35)
        mouth = elbow * .47 + hand * .53
        clay.ball(tuple(mouth), (.25, .25, .34), .03, cut=True, matter=DARK)
        for shift in (-.045, .045):
            clay.tube([tuple(elbow * .7 + hand * .3 + (0, shift, 0)), tuple(hand + (0, shift * .8, -.16))], [.040, .046], .02, matter=BONE)
        clay.ball(tuple(hand + (0, .02, -.10)), (.12, .075, .10), .04, matter=BONE)
        for f in range(4):                                                                 # fingers around the shaft
            o = hand + (-.105 + .07 * f, 0, 0)
            clay.tube([tuple(o + (0, .05, -.10)), tuple(o + (0, .125, .02)), tuple(o + (0, .06, .125)), tuple(o + (0, -.06, .10)), tuple(o + (0, -.10, .0))], [.030, .034, .028, .026, .014], .012, matter=BONE)
            for q in ((0, .125, .02), (0, .06, .125)):
                clay.ball(tuple(o + q), .040, .015, matter=BONE)
        clay.tube([tuple(hand + (-.12 * side, .0, -.12)), tuple(hand + (-.17 * side, -.09, -.03)), tuple(hand + (-.13 * side, -.10, .07))], [.032, .032, .016], .02, matter=BONE)
    clay.rough(.09, .006, 3, (BONE, CLOTH))
    return clay, 26000


def make_dragon():
    """The head of a dragon of the east, its neck at the origin. The body is drawn by the game along its way."""
    clay = Clay((-1.25, -1.15, -2.1), (1.25, 1.65, 1.75), .0125)
    ball, tube = clay.ball, clay.tube
    tube([(0, 0, -1.3), (0, .02, -.5), (0, .12, 0)], [.44, .44, .40], matter=BONE)
    ball((0, .20, .12), (.37, .33, .46), .12, matter=BONE)                                  # the skull
    tube([(0, .20, .35), (0, .15, .80), (0, .10, 1.16)], [.27, .205, .165], .12, matter=BONE)   # the muzzle
    ball((0, .145, 1.27), (.215, .135, .165), .08, matter=BONE)
    ball((.125, .205, 1.33), (.085, .080, .095), .05, both=True, matter=BONE)               # nostrils
    ball((.150, .205, 1.415), (.042, .032, .06), .018, cut=True, both=True, matter=DARK)
    for i in range(6):                                                                     # wrinkles across the muzzle
        z = .58 + .105 * i
        tube([(0, .375 - .030 * i, z), (.10, .345 - .030 * i, z - .02), (.185, .24 - .02 * i, z - .05)], [.030, .028, .012], .03, both=True, matter=BONE)
    tube([(.05, .39, .62), (.20, .455, .42), (.36, .47, .16), (.50, .60, -.14)], [.050, .088, .080, .018], .05, both=True, matter=BONE)    # brows like flames
    tube([(.28, .45, .28), (.42, .58, .10), (.52, .74, .0)], [.055, .040, .010], .04, both=True, matter=BONE)
    tube([(.20, .45, .42), (.27, .58, .30), (.30, .69, .20)], [.050, .034, .010], .04, both=True, matter=BONE)
    ball((.285, .325, .42), (.115, .085, .135), .03, cut=True, both=True, matter=DARK, turn=(0, 25, 12))
    ball((.255, .320, .42), (.090, .078, .105), .006, both=True, matter=EYE)
    tube([(.17, .275, .56), (.30, .245, .46), (.38, .29, .28)], [.026, .034, .030], .025, both=True, matter=BONE)
    ball((.31, .10, .20), (.17, .17, .22), .10, both=True, matter=BONE)                     # cheeks
    tube([(.09, .02, 1.40), (.195, .015, 1.25), (.215, -.015, .95), (.27, -.03, .62), (.35, -.11, .30), (.38, -.20, .08)], [.050, .060, .046, .048, .052, .045], .035, both=True, matter=BONE)
    tube([(.18, .06, 1.33), (.27, .13, 1.36), (.29, .24, 1.28)], [.045, .032, .010], .03, both=True, matter=BONE)     # curled lip
    ball((0, -.115, .82), (.165, .075, .62), .05, cut=True, matter=DARK)                    # the palate
    tilt = rotation((27, 0, 0))
    hinge = np.array([0, -.14, .10])

    def low(*p):
        return tuple(hinge + tilt @ (np.array(p, float) - hinge))

    tube([low(0, -.26, -.05), low(0, -.27, .45), low(0, -.22, .95), low(0, -.18, 1.16)], [.26, .185, .135, .115], .09, matter=BONE)        # the lower jaw
    ball(low(.0, -.10, .72), (.135, .085, .56), .04, cut=True, matter=DARK, turn=(27, 0, 0))
    tube([low(0, -.10, 1.22), low(.13, -.10, 1.13), low(.185, -.115, .80), low(.24, -.13, .45), low(.33, -.15, .12)], [.045, .048, .042, .046, .05], .03, both=True, matter=BONE)
    tube([low(0, -.16, .20), low(0, -.135, .60), low(0, -.06, .92), low(0, .02, 1.10), low(0, -.01, 1.24)], [.090, .085, .070, .045, .012], .02, matter=TONGUE)            # the tongue
    for x, z, long, r in ((.125, 1.33, .27, .040), (.205, 1.13, .12, .028), (.21, .98, .13, .028), (.22, .83, .12, .027), (.24, .68, .13, .028), (.27, .53, .11, .026), (.31, .38, .09, .024), (.045, 1.40, .09, .022)):
        tube([(x, .0, z), (x * 1.03, -.55 * long, z + .012), (x * .96, -long - .02, z - .10 * long)], [r, r * .8, .004], .008, both=True, matter=TOOTH)
    for x, z, long, r in ((.115, 1.16, .23, .036), (.17, .98, .11, .025), (.185, .83, .12, .025), (.205, .68, .11, .025), (.225, .53, .10, .024), (.255, .38, .08, .022), (.04, 1.22, .08, .020)):
        tube([low(x, -.10, z), low(x * 1.02, -.10 + .55 * long, z + .012), low(x * .97, -.08 + long, z - .10 * long)], [r, r * .8, .004], .008, both=True, matter=TOOTH)
    tube([(.17, .46, .05), (.27, .74, -.22), (.33, .98, -.62), (.47, 1.24, -.95), (.46, 1.50, -1.18)], [.085, .070, .058, .040, .010], .04, both=True, matter=HORN)       # antlers
    tube([(.29, .82, -.36), (.45, 1.02, -.30), (.52, 1.20, -.18)], [.052, .036, .008], .03, both=True, matter=HORN)
    tube([(.35, 1.03, -.70), (.58, 1.10, -.84), (.76, 1.24, -.90)], [.046, .032, .008], .03, both=True, matter=HORN)
    tube([(.42, 1.16, -.86), (.36, 1.32, -.80), (.34, 1.46, -.70)], [.036, .026, .007], .02, both=True, matter=HORN)
    tube([(.36, .30, .0), (.62, .42, -.20), (.86, .40, -.50)], [.07, .085, .008], .03, both=True, matter=BONE)          # ears
    dice = np.random.default_rng(12)
    for row, (y0, x0, z0, long) in enumerate(((.42, .16, -.10, 1.15), (.30, .30, -.10, 1.25), (.12, .38, -.06, 1.20), (-.06, .40, -.02, 1.05), (-.22, .36, .02, .85))):
        for j in range(4):                                                                 # the mane, streaming back
            a = np.array([x0 + .05 * dice.uniform(-1, 1), y0 + .06 * dice.uniform(-1, 1), z0 - .16 * j])
            l = long * dice.uniform(.75, 1.15)
            out, up = .28 + .10 * dice.uniform(-1, 1), (.30 - .14 * row) + .10 * dice.uniform(-1, 1)
            tube([tuple(a), tuple(a + (out * .7, up * .8, -.32 * l)), tuple(a + (out * 1.0, up * .8, -.68 * l)), tuple(a + (out * .85, up * 1.25, -l))], [.075, .080, .050, .006], .035, both=True, matter=HAIR, flat=.7)
    for i in range(4):                                                                     # the beard
        a = np.array(low(.05 + .07 * (i % 2), -.32, 1.0 - .24 * i))
        tube([tuple(a), tuple(a + (.03, -.17, -.05)), tuple(a + (.05, -.34, -.20)), tuple(a + (.02, -.42, -.38))], [.050, .046, .028, .005], .03, both=True, matter=HAIR)
    for i in range(7):
        tube([(0, .44 - .012 * i, .25 - .22 * i), (0, .62, .10 - .22 * i), (0, .74, -.12 - .22 * i)], [.060, .042, .006], .03, matter=HAIR, flat=.55)
    x, y, z = np.meshgrid(*clay.axes, indexing="ij")                                         # scales on the cheeks and the neck
    near = (np.abs(clay.field) < .05) & (clay.matter == BONE) & (z < .30)
    u, v = np.arctan2(x[near], y[near]) * 6.5, z[near] / .115
    odd = np.floor(v) % 2 * .5
    fu, fv = (u + odd) % 1 - .5, v % 1
    clay.field[near] += .020 * np.clip(np.sqrt((fu * 1.7) ** 2 + (1 - fv) ** 2) - .35, 0, 1) * np.clip((.30 - z[near]) / .2, 0, 1)
    clay.rough(.08, .005, 3, (BONE,))
    clay.rough(.035, .0035, 6, (HORN,))
    clay.matter[clay.matter == BONE] = HIDE
    return clay, 22000


def make_dragon_body():
    """What follows the head: straight, from its neck at the origin to its tail at z = -14."""
    clay = Clay((-1.5, -1.35, -14.9), (1.5, 1.25, .25), .024)
    ball, tube = clay.ball, clay.tube
    z = [.1, -1.5, -3.2, -5.5, -8, -10, -12, -13.4, -14.0]
    tube([(0, 0, a) for a in z], [.42, .46, .54, .56, .50, .38, .23, .10, .03], matter=HIDE)
    for at, big in ((-3.3, 1.0), (-8.4, .92)):                                             # four legs, folded back as it flies
        def leg(*p):
            return p[0] * big, p[1] * big, at + p[2] * big
        ball(leg(.40, -.10, 0), (.24 * big, .30 * big, .42 * big), .14, both=True, matter=HIDE)
        tube([leg(.42, -.12, .10), leg(.72, -.34, -.18), leg(.86, -.44, -.52)], [.21 * big, .17 * big, .13 * big], .08, both=True, matter=HIDE)
        tube([leg(.86, -.44, -.52), leg(.92, -.66, -.20), leg(.95, -.80, .16)], [.13 * big, .10 * big, .10 * big], .05, both=True, matter=HIDE)
        ball(leg(.96, -.84, .24), (.14 * big, .09 * big, .15 * big), .05, both=True, matter=HIDE)
        for side in (-1, 0, 1):                                                            # fingers, then talons
            tube([leg(.96 + .07 * side, -.84, .30), leg(.96 + .17 * side, -.80, .48), leg(.96 + .20 * side, -.90, .62)], [.060 * big, .050 * big, .042 * big], .02, both=True, matter=HIDE)
            tube([leg(.96 + .20 * side, -.89, .60), leg(.96 + .22 * side, -.94, .74), leg(.96 + .20 * side, -1.06, .82)], [.044 * big, .034 * big, .005], .01, both=True, matter=HORN)
        tube([leg(.94, -.84, .14), leg(.92, -.94, .0), leg(.94, -1.04, -.02)], [.050 * big, .036 * big, .005], .01, both=True, matter=HORN)
        for i in range(3):                                                                 # flames at the elbow
            tube([leg(.84, -.40 + .07 * i, -.46), leg(.96 + .06 * i, -.34 + .16 * i, -.86), leg(.92 + .05 * i, -.24 + .22 * i, -1.30 + .1 * i)], [.080, .065, .008], .03, both=True, matter=HAIR, flat=.6)
    x, y, zz = np.meshgrid(*clay.axes, indexing="ij")
    near = (np.abs(clay.field) < .07) & (clay.matter == HIDE)
    px, py, pz = x[near], y[near], zz[near]
    angle = np.arctan2(px, py)
    under = np.abs(angle) > 2.25
    size = np.interp(-pz, [-v for v in z], [1, 1, 1.1, 1.1, 1, .8, .6, .4, .3])
    v = pz / .19
    odd = np.floor(v) % 2 * .5
    u = angle * 3.18
    fu, fv = (u + odd) % 1 - .5, v % 1
    scales = .042 * np.clip(np.sqrt((fu * 1.6) ** 2 + (1 - fv) ** 2) - .30, 0, 1)
    w = pz / .26 % 1
    plates = .045 * np.clip(1 - np.minimum(w, 1 - w) / .16, 0, 1) - .02
    clay.field[near] += (np.where(under, plates, scales) * size).astype(np.float32)
    clay.matter[tuple(a[under & (np.abs(px) < .5)] for a in np.where(near))] = BELLY
    dice = np.random.default_rng(3)
    for i in range(38):                                                                    # the crest, a row of flames
        a = -.15 - .36 * i
        r = np.interp(-a, [-v for v in z], [.42, .46, .54, .56, .50, .38, .23, .10, .03])
        l = (.50 + .16 * dice.uniform(-1, 1)) * (.45 + .55 * min(1, r / .45))
        tube([(0, r - .10, a + .10), (.03 * dice.uniform(-1, 1), r + .55 * l, a - .20 * l), (.05 * dice.uniform(-1, 1), r + .85 * l, a - .95 * l)], [.115, .080, .008], .04, matter=HAIR, flat=.55)
    for i in range(16):                                                                    # the tuft of the tail
        w = i * 2.4
        o = .34 * math.sqrt((i + .5) / 16)
        tube([(0, 0, -13.3), (.8 * o * math.cos(w), .8 * o * math.sin(w), -13.9), (1.5 * o * math.cos(w), 1.5 * o * math.sin(w), -14.35), (.9 * o * math.cos(w), .9 * o * math.sin(w), -14.85)],
             [.06, .085, .060, .008], .03, matter=HAIR)
    return clay, 26000


def make_meteor():
    clay = Clay((-1.35, -1.35, -1.35), (1.35, 1.35, 1.35), .014)
    dice = np.random.default_rng(5)
    clay.ball((0, 0, 0), (.92, .84, .98), matter=ROCK)
    for i in range(14):                                                                    # lumps, then broken faces
        d = dice.normal(size=3)
        d /= np.linalg.norm(d)
        clay.ball(tuple(d * dice.uniform(.45, .72)), dice.uniform(.28, .46), .10, matter=ROCK)
    x, y, z = np.meshgrid(*clay.axes, indexing="ij")
    for i in range(22):
        d = dice.normal(size=3)
        d /= np.linalg.norm(d)
        clay.field = np.maximum(clay.field, x * d[0] + y * d[1] + z * d[2] - dice.uniform(.80, .98)).astype(np.float32)
    for i in range(26):                                                                    # craters with a rim
        d = dice.normal(size=3)
        d /= np.linalg.norm(d)
        r = dice.uniform(.09, .27)
        p = d * dice.uniform(.90, 1.0)
        far = np.sqrt((x - p[0]) ** 2 + (y - p[1]) ** 2 + (z - p[2]) ** 2) / r
        clay.field += (.16 * r * np.exp(-((far - 1.08) / .18) ** 2) * -1).astype(np.float32)
        clay.ball(tuple(p * 1.06), r, .02, cut=True)
    near = np.abs(clay.field) < .25
    p, q, s = x[near], y[near], z[near]
    ridge = np.abs(noise(21, p * 2.1 + 9, q * 2.1 + 9, s * 2.1 + 9) + .35 * noise(22, p * 5 + 9, q * 5 + 9, s * 5 + 9))
    crack = np.clip(1 - ridge / .11, 0, 1)
    clay.field[near] += .10 * crack ** .7 + .035 * noise(23, p * 7 + 9, q * 7 + 9, s * 7 + 9) + .012 * noise(24, p * 19 + 9, q * 19 + 9, s * 19 + 9)
    where = np.where(near)
    clay.matter[tuple(w[crack > .06] for w in where)] = EYE
    return clay, 14000


SHAPES = {"skull": make_skull, "reaper": make_reaper, "dragon": make_dragon, "dragon_body": make_dragon_body, "meteor": make_meteor}
# lighter ones, for what is small or numerous
LIGHTER = {"skull": 2600, "dragon": 5200, "meteor": 2400}


def write(name, p, n, t, light, edge, matter):
    """Little endian: size of the box, points, triangles; then points as shorts, normals and paint as bytes, corners as shorts."""
    assert len(p) < 65536, len(p)
    size = float(np.abs(p).max())
    os.makedirs(OUT, exist_ok=True)
    rows = np.empty(len(p), [("p", "<i2", 3), ("n", "i1", 3), ("c", "u1", 3)])
    rows["p"], rows["n"] = np.round(p / size * 32767), np.round(n * 127)
    rows["c"] = np.stack([light * 255, edge * 255, matter], 1)
    with open(os.path.join(OUT, name + ".bin"), "wb") as f:
        f.write(struct.pack("<fii", size, len(p), len(t)))
        f.write(rows.tobytes())
        f.write(t.astype("<u2").tobytes())


COLOURS = {BONE: (.62, .56, .46), DARK: (.03, .02, .03), TOOTH: (.85, .80, .68), EYE: (1, .35, .05), HORN: (.45, .33, .20), HAIR: (.45, .10, .08), CLOTH: (.075, .06, .10), ROCK: (.17, .13, .11), HIDE: (.05, .22, .16), BELLY: (.55, .45, .28), TONGUE: (.45, .05, .06)}


def preview(name, folder, p, n, t, light, edge, matter):
    """A picture from the front and one from the side."""
    scene = bpy.context.scene
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(p[:, [0, 2, 1]].tolist(), [], t[:, ::-1].tolist())
    mesh.shade_smooth()
    mesh.normals_split_custom_set_from_vertices(n[:, [0, 2, 1]].tolist())
    paint = mesh.color_attributes.new("paint", "FLOAT_COLOR", "POINT")
    base = np.array([COLOURS[m] for m in range(11)])[matter] * (light[:, None] ** 1.3) * (.75 + .5 * edge[:, None])
    paint.data.foreach_set("color", np.hstack([base, np.ones((len(p), 1))]).astype(np.float32).ravel())
    skin = bpy.data.materials.new(name)
    skin.use_nodes = True
    shader = skin.node_tree.nodes["Principled BSDF"]
    colour = skin.node_tree.nodes.new("ShaderNodeVertexColor")
    colour.layer_name = "paint"
    skin.node_tree.links.new(colour.outputs[0], shader.inputs["Base Color"])
    shader.inputs["Roughness"].default_value = .55
    mesh.materials.append(skin)
    thing = bpy.data.objects.new(name, mesh)
    scene.collection.objects.link(thing)
    low, high = p.min(0), p.max(0)
    middle, span = (low + high) / 2, float((high - low).max())
    scene.render.engine = "BLENDER_EEVEE"
    scene.render.resolution_x = scene.render.resolution_y = 720
    scene.world = scene.world or bpy.data.worlds.new("w")
    scene.world.use_nodes = True
    scene.world.node_tree.nodes["Background"].inputs[0].default_value = (.10, .11, .14, 1)
    lights = []
    for place, power, tint in (((-1, 1.2, 1.4), 60, (1, .93, .85)), ((1.4, .5, -.9), 90, (.55, .65, 1)), ((1.2, -.4, 1.2), 12, (1, 1, 1))):
        lamp = bpy.data.objects.new("lamp", bpy.data.lights.new("lamp", "AREA"))
        lamp.data.energy, lamp.data.size, lamp.data.color = power * span ** 2, span, tint
        o = middle + np.array(place) * span
        lamp.location = (o[0], o[2], o[1])
        lamp.rotation_euler = (__import__("mathutils").Vector((middle[0], middle[2], middle[1])) - lamp.location).to_track_quat("-Z", "Y").to_euler()
        scene.collection.objects.link(lamp)
        lights.append(lamp)
    camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
    scene.collection.objects.link(camera)
    scene.camera = camera
    camera.data.lens = 60
    for view, way in (("front", (.0, .05, 1)), ("side", (.85, .25, .65))):
        way = np.array(way) / np.linalg.norm(way)
        o = middle + way * span * 2.05
        camera.location = (o[0], o[2], o[1])
        camera.rotation_euler = (__import__("mathutils").Vector((middle[0], middle[2], middle[1])) - camera.location).to_track_quat("-Z", "Y").to_euler()
        scene.render.filepath = os.path.join(folder, f"{name}_{view}.png")
        bpy.ops.render.render(write_still=True)
    for thing in (thing, camera, *lights):
        bpy.data.objects.remove(thing)


def main(which, folder=None):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    for name in SHAPES if which == "all" else which.split(","):
        clay, triangles = SHAPES[name]()
        parts = clay.mesh(triangles)
        write(name, *parts)
        if name in LIGHTER:
            write(name + "_small", *clay.mesh(LIGHTER[name]))
        print("SCULPT", name, clay.field.shape, "points", len(parts[0]), "triangles", len(parts[2]))
        if folder:
            preview(name, folder, *parts)


main(*sys.argv[sys.argv.index("--") + 1:])
