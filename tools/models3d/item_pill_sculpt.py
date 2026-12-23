"""Shared by the pills carved vertex by vertex: an evenly meshed ball (no poles, so no pinched motifs), grooves drawn
on it, and masks handed to the material as mesh attributes. Directions are unit vectors; sizes on the ball are radians."""


def pill_ball(n):
    """Directions and quads of a cube blown into a ball, n x n quads per side."""
    k = np.tan(np.linspace(-1, 1, n + 1) * math.pi / 4)
    a, b = np.meshgrid(k, k, indexing="ij")
    i = np.arange((n + 1) ** 2).reshape(n + 1, n + 1)
    square = np.stack([i[:-1, :-1], i[1:, :-1], i[1:, 1:], i[:-1, 1:]], -1).reshape(-1, 4)
    points, quads = [], []
    for axis in range(3):
        for side in (1, -1):
            p = np.empty(((n + 1) ** 2, 3))
            p[:, axis], p[:, (axis + 1) % 3], p[:, (axis + 2) % 3] = side, a.ravel(), b.ravel()
            points.append(p)
            quads.append((square if side > 0 else square[:, ::-1]) + len(quads) * (n + 1) ** 2)
    points, quads = np.concatenate(points), np.concatenate(quads)
    _, first, weld = np.unique(np.round(points, 6), axis=0, return_index=True, return_inverse=True)
    points = points[first]
    return points / np.linalg.norm(points, axis=1, keepdims=True), weld.ravel()[quads]


def pill_mesh(name, points, quads, **masks):
    bm = bmesh.new()
    vs = [bm.verts.new(p) for p in points]
    for q in quads:
        bm.faces.new([vs[i] for i in q])
    ob = mesh(name, bm)
    for key, values in masks.items():
        ob.data.attributes.new(key, "FLOAT", "POINT").data.foreach_set("value", np.asarray(values, np.float32))
    return ob


def pill_mask(m, name):
    """A mask given to pill_mesh, as a socket of the material."""
    n = m.t.nodes.new("ShaderNodeAttribute")
    n.attribute_name = name
    return n.outputs["Fac"]


def pill_step(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def pill_frame(centre, roll=0.0):
    """Two tangent directions at a point of the ball: rightwards and upwards for someone facing it."""
    c = np.array(centre, float)
    c /= np.linalg.norm(c)
    right = np.cross((0, 0, 1) if abs(c[2]) < 0.98 else (0, 1, 0), c)
    right /= np.linalg.norm(right)
    up = np.cross(c, right)
    a = math.radians(roll)
    return c, math.cos(a) * right + math.sin(a) * up, math.cos(a) * up - math.sin(a) * right


def pill_wrap(frame, xy):
    """Points drawn flat around a frame, laid on the ball (distances to its centre are kept)."""
    c, right, up = frame
    xy = np.asarray(xy, float)
    r = np.linalg.norm(xy, axis=1, keepdims=True)
    flat = (xy[:, :1] * right + xy[:, 1:] * up) / np.maximum(r, 1e-9)
    return np.cos(r) * c + np.sin(r) * flat


def pill_flat(frame, dirs):
    """The reverse of pill_wrap: x and y of the directions."""
    c, right, up = frame
    x, y = dirs @ right, dirs @ up
    r = np.arccos(np.clip(dirs @ c, -1, 1)) / np.maximum(np.hypot(x, y), 1e-9)
    return x * r, y * r


def pill_groove(dirs, points, widths):
    """Distance of each direction to the drawn points, 1 at the edge of the stroke (half width in radians)."""
    points, widths = np.asarray(points, np.float32), np.asarray(widths, np.float32)
    out = np.empty(len(dirs), np.float32)
    for i in range(0, len(dirs), 8192):
        d = 2 - 2 * dirs[i:i + 8192].astype(np.float32) @ points.T
        out[i:i + 8192] = np.sqrt(np.maximum((d / widths ** 2).min(1), 0))
    return out
