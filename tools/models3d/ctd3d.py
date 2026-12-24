"""
3D models of Crafting The Dao, sculpted by script in Blender. Run inside Blender:

    exec(open("D:/Projets/Crafting-The-Dao/tools/models3d/ctd3d.py").read())

A model is a list of parts. Each part has a detailed mesh (what the texture is baked from) and a light
one (what the game draws). `export` bakes colours, reliefs, reflections and shadows of the detailed
meshes into one texture for the light mesh, and writes
    assets/ctdmod/models/mesh/<path>.obj   and   assets/ctdmod/textures/mesh/<path>.png
(and <path>_glow.png when some materials shine). Units are blocks; Blender's Z is up.
"""
import math
import os
import random

import bmesh
import bpy
import numpy as np
from mathutils import Matrix, Vector, noise

ROOT = "D:/Projets/Crafting-The-Dao/src/main/resources/assets/ctdmod"
MOTIFS = "D:/Projets/Crafting-The-Dao/tools/models3d/motifs"
SCENE = "CTD3D"
# name: (function giving groups of parts, one output per group: (path, texture size, extrusion, origin, far share))
MODELS = {}


# ============================================================================= SCENE
def scene():
    """The scene the models are built in, apart from whatever else is in the file."""
    sc = bpy.data.scenes.get(SCENE) or bpy.data.scenes.new(SCENE)
    bpy.context.window.scene = sc
    if not sc.world or sc.world.name != "ctd_studio":
        sc.world = studio()
    sc.render.engine = "CYCLES"
    try:
        sc.cycles.device = "GPU"
    except Exception:
        pass
    sc.cycles.samples = 48
    sc.cycles.use_denoising = True
    return sc


def studio():
    """A soft studio: bright top, warm floor and three tall softboxes, so metal has something to
    reflect whatever the side it is seen from."""
    w = bpy.data.worlds.get("ctd_studio") or bpy.data.worlds.new("ctd_studio")
    w.use_nodes = True
    t = w.node_tree
    t.nodes.clear()
    out = t.nodes.new("ShaderNodeOutputWorld")
    bg = t.nodes.new("ShaderNodeBackground")
    coord = t.nodes.new("ShaderNodeTexCoord")
    sep = t.nodes.new("ShaderNodeSeparateXYZ")
    t.links.new(coord.outputs["Generated"], sep.inputs[0])
    up = t.nodes.new("ShaderNodeMapRange")
    up.inputs[1].default_value, up.inputs[2].default_value = -1, 1
    t.links.new(sep.outputs["Z"], up.inputs[0])
    sky = colour_ramp(t.nodes, [(0.0, (0.05, 0.035, 0.03)), (0.42, (0.16, 0.12, 0.10)), (0.55, (0.55, 0.52, 0.52)),
                                (0.8, (0.75, 0.8, 0.9)), (1.0, (1.6, 1.6, 1.6))])
    t.links.new(up.outputs[0], sky.inputs[0])
    total = sky.outputs[0]
    for angle, power in ((-65, 5.0), (55, 3.4), (175, 3.8)):
        a = math.radians(angle)
        d = Vector((math.cos(a), math.sin(a), 0.55)).normalized()
        dot = t.nodes.new("ShaderNodeVectorMath")
        dot.operation = "DOT_PRODUCT"
        dot.inputs[1].default_value = d
        t.links.new(coord.outputs["Generated"], dot.inputs[0])
        box = colour_ramp(t.nodes, [(0.0, (0, 0, 0)), (0.86, (0, 0, 0)), (0.93, (power, power * 0.95, power * 0.88))])
        t.links.new(dot.outputs["Value"], box.inputs[0])
        add = t.nodes.new("ShaderNodeVectorMath")
        t.links.new(total, add.inputs[0])
        t.links.new(box.outputs[0], add.inputs[1])
        total = add.outputs[0]
    t.links.new(total, bg.inputs[0])
    t.links.new(bg.outputs[0], out.inputs[0])
    return w


def clear(prefix=""):
    for ob in [o for o in bpy.data.objects if o.get("ctd3d") and o.name.startswith(prefix)]:
        me = ob.data
        bpy.data.objects.remove(ob, do_unlink=True)
        if me and me.users == 0:
            bpy.data.meshes.remove(me)


# ============================================================================= SHAPES
def mesh(name, bm, smooth=True):
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    bm.free()
    ob = bpy.data.objects.new(name, me)
    ob["ctd3d"] = True
    bpy.data.scenes[SCENE].collection.objects.link(ob)
    if smooth:
        me.shade_smooth()
    return ob


def catmull(points, n):
    """n points evenly spread (by parameter) on a smooth curve through the given points (tuples of any size)."""
    pts = [np.array(p, float) for p in points]
    ext = [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
    out = []
    for i in range(n):
        t = i / (n - 1) * (len(pts) - 1)
        k = min(int(t), len(pts) - 2)
        f = t - k
        a, b, c, d = ext[k:k + 4]
        out.append(0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f ** 3))
    return out


def lathe(name, profile, segments=128, samples=None, ripple=None):
    """A shape turned around Z. profile: [(radius, z)], smoothed when samples is given.
    ripple(angle, k) scales the radius (petals, lobes)."""
    rows = [tuple(p) for p in (catmull(profile, samples) if samples else profile)]
    bm = bmesh.new()
    rings = []
    for k, (r, z) in enumerate(rows):
        if r <= 1e-4:
            rings.append([bm.verts.new((0, 0, z))])
            continue
        ring = []
        for i in range(segments):
            a = 2 * math.pi * i / segments
            q = r * (ripple(a, k / max(1, len(rows) - 1)) if ripple else 1)
            ring.append(bm.verts.new((q * math.cos(a), q * math.sin(a), z)))
        rings.append(ring)
    for a, b in zip(rings, rings[1:]):
        for i in range(segments):
            j = (i + 1) % segments
            if len(a) == 1 and len(b) == 1:
                break
            if len(a) == 1:
                bm.faces.new((a[0], b[j], b[i]))
            elif len(b) == 1:
                bm.faces.new((a[i], a[j], b[0]))
            else:
                bm.faces.new((a[i], a[j], b[j], b[i]))
    return mesh(name, bm)


def sweep(name, points, radii, sides=16, samples=48, flat=1.0, closed=False):
    """A tube through points, its radius following radii. flat < 1 squashes it sideways."""
    path = [Vector(p) for p in catmull(points, samples)]
    width = [float(r[0]) for r in catmull([(r,) for r in radii], samples)]
    bm = bmesh.new()
    rings = []
    normal = None
    for i, p in enumerate(path):
        tan = (path[min(i + 1, samples - 1)] - path[max(i - 1, 0)]).normalized()
        if normal is None:
            ref = Vector((0, 1, 0)) if abs(tan.y) < 0.9 else Vector((1, 0, 0))
            normal = tan.cross(ref).normalized()
        else:
            normal = (normal - tan * normal.dot(tan)).normalized()
        side = tan.cross(normal)
        r = max(width[i], 0.0008)
        rings.append([bm.verts.new(p + r * (math.cos(2 * math.pi * k / sides) * normal
                                            + flat * math.sin(2 * math.pi * k / sides) * side)) for k in range(sides)])
    for a, b in zip(rings, rings[1:]):
        for k in range(sides):
            j = (k + 1) % sides
            bm.faces.new((a[k], a[j], b[j], b[k]))
    bm.faces.new(list(reversed(rings[0])))
    bm.faces.new(rings[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    return mesh(name, bm)


def ball(name, centre, size, rotation=(0, 0, 0), detail=4):
    """An ellipsoid; size is a radius or three."""
    size = (size,) * 3 if isinstance(size, (int, float)) else size
    bm = bmesh.new()
    bmesh.ops.create_icosphere(bm, subdivisions=detail, radius=1)
    m = Matrix.Translation(centre)
    for axis, angle in zip("XYZ", rotation):
        m = m @ Matrix.Rotation(math.radians(angle), 4, axis)
    bm.transform(m @ Matrix.Diagonal((*size, 1)))
    return mesh(name, bm)


def ring(name, centre, major, minor, normal=(0, 0, 1), segments=48, sides=12):
    bm = bmesh.new()
    vs = []
    for i in range(segments):
        a = 2 * math.pi * i / segments
        vs.append([bm.verts.new(((major + minor * math.cos(b)) * math.cos(a), (major + minor * math.cos(b)) * math.sin(a),
                                 minor * math.sin(b))) for b in (2 * math.pi * k / sides for k in range(sides))])
    for i in range(segments):
        for k in range(sides):
            bm.faces.new((vs[i][k], vs[(i + 1) % segments][k], vs[(i + 1) % segments][(k + 1) % sides], vs[i][(k + 1) % sides]))
    bm.transform(Matrix.Translation(centre) @ Vector((0, 0, 1)).rotation_difference(Vector(normal)).to_matrix().to_4x4())
    return mesh(name, bm)


def box(name, size, bevel=0.0, centre=(0, 0, 0), segments=3):
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1)
    bm.transform(Matrix.Translation(centre) @ Matrix.Diagonal((*size, 1)))
    if bevel:
        bmesh.ops.bevel(bm, geom=bm.edges[:], offset=bevel, segments=segments, affect="EDGES", profile=0.5)
    ob = mesh(name, bm)
    return ob


def move(ob, matrix):
    ob.data.transform(matrix)
    if matrix.determinant() < 0:
        ob.data.flip_normals()
    return ob


def copy(ob, name, matrix=None):
    new = ob.copy()
    new.data = ob.data.copy()
    new.name = name
    bpy.data.scenes[SCENE].collection.objects.link(new)
    return move(new, matrix) if matrix else new


def turned(angle):
    return Matrix.Rotation(math.radians(angle), 4, "Z")


def modified(ob, setup):
    """Applies a modifier: setup(ob) adds it."""
    setup(ob)
    dg = bpy.context.evaluated_depsgraph_get()
    dg.update()
    me = bpy.data.meshes.new_from_object(ob.evaluated_get(dg))
    old, ob.data = ob.data, me
    ob.modifiers.clear()
    bpy.data.meshes.remove(old)
    ob.data.shade_smooth()
    return ob


def merge(name, objects):
    """All objects in one mesh; their materials are kept."""
    bm = bmesh.new()
    mats = []
    for ob in objects:
        me = ob.data
        start = len(bm.faces)
        bm.from_mesh(me)
        bm.faces.ensure_lookup_table()
        slot = {}
        for i, m in enumerate(me.materials):
            if m not in mats:
                mats.append(m)
            slot[i] = mats.index(m)
        for f in bm.faces[start:]:
            f.material_index = slot.get(f.material_index, 0)
        bpy.data.objects.remove(ob, do_unlink=True)
        if me.users == 0:
            bpy.data.meshes.remove(me)
    ob = mesh(name, bm)
    for m in mats:
        ob.data.materials.append(m)
    return ob


def fuse(name, objects, voxel=0.012, smooth=4):
    """Melts the objects into one sculpted skin."""
    ob = merge(name, objects)
    ob.data.materials.clear()

    def remesh(o):
        m = o.modifiers.new("r", "REMESH")
        m.mode = "VOXEL"
        m.voxel_size = voxel
    modified(ob, remesh)
    if smooth:
        def relax(o):
            m = o.modifiers.new("s", "SMOOTH")
            m.factor, m.iterations = 0.5, smooth
        modified(ob, relax)
    return ob


def lighter(ob, faces):
    """A copy with about that many triangles."""
    low = copy(ob, ob.name + "_low")
    tris = sum(len(p.vertices) - 2 for p in low.data.polygons)
    if tris > faces:
        def cut(o):
            m = o.modifiers.new("d", "DECIMATE")
            m.ratio = faces / tris
        modified(low, cut)
    return low


class Part:
    """A detailed mesh with its material, and the light mesh the game draws."""

    def __init__(self, high, mat, low=None, faces=None):
        high.data.materials.clear()
        high.data.materials.append(mat)
        self.high, self.low = high, low or lighter(high, faces or 10 ** 9)

    def at(self, matrix, name):
        """A copy of the part elsewhere."""
        p = Part.__new__(Part)
        p.high, p.low = copy(self.high, name, matrix), copy(self.low, name + "_low", matrix)
        return p


# ============================================================================= MATERIALS
def lin(h):
    """'#rrggbb' to linear RGB."""
    if not isinstance(h, str):
        return tuple(h[:3])
    v = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return tuple(c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in v)


def colour_ramp(nodes, stops):
    n = nodes.new("ShaderNodeValToRGB")
    e = n.color_ramp.elements
    while len(e) > 1:
        e.remove(e[-1])
    e[0].position, e[0].color = stops[0][0], (*lin(stops[0][1]), 1)
    for p, c in stops[1:]:
        e.new(p).color = (*lin(c), 1)
    return n


class Mat:
    """Small helper to write node materials as expressions."""

    def __init__(self, name):
        self.mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
        self.mat.use_nodes = True
        self.t = self.mat.node_tree
        self.t.nodes.clear()
        self.out = self.t.nodes.new("ShaderNodeOutputMaterial")
        self.bsdf = self.t.nodes.new("ShaderNodeBsdfPrincipled")
        self.t.links.new(self.bsdf.outputs[0], self.out.inputs[0])
        self.pos = self.t.nodes.new("ShaderNodeNewGeometry").outputs["Position"]

    def link(self, value, socket):
        if hasattr(value, "is_output"):
            self.t.links.new(value, socket)
        elif isinstance(value, (tuple, list, str)):
            c = lin(value)
            socket.default_value = (*c, 1) if len(socket.default_value) == 4 else c
        else:
            socket.default_value = value

    def set(self, name, value):
        self.link(value, self.bsdf.inputs[name])

    def math(self, op, a, b=0.0, clamp=False):
        n = self.t.nodes.new("ShaderNodeMath")
        n.operation, n.use_clamp = op, clamp
        self.link(a, n.inputs[0])
        self.link(b, n.inputs[1])
        return n.outputs[0]

    def xyz(self, v=None):
        n = self.t.nodes.new("ShaderNodeSeparateXYZ")
        self.t.links.new(v or self.pos, n.inputs[0])
        return n.outputs

    def range(self, v, a, b, c=0.0, d=1.0):
        n = self.t.nodes.new("ShaderNodeMapRange")
        n.interpolation_type = "SMOOTHSTEP"
        for i, x in enumerate((v, a, b, c, d)):
            self.link(x, n.inputs[i])
        return n.outputs[0]

    def noise(self, scale, detail=4.0, distortion=0.0, stretch=None):
        n = self.t.nodes.new("ShaderNodeTexNoise")
        v = self.pos
        if stretch:
            m = self.t.nodes.new("ShaderNodeVectorMath")
            m.operation = "MULTIPLY"
            m.inputs[1].default_value = stretch
            self.t.links.new(v, m.inputs[0])
            v = m.outputs[0]
        self.t.links.new(v, n.inputs["Vector"])
        n.inputs["Scale"].default_value, n.inputs["Detail"].default_value = scale, detail
        n.inputs["Distortion"].default_value = distortion
        return n.outputs[0]

    def cracks(self, scale, width, randomness=1.0):
        """1 on the edges of Voronoi cells."""
        n = self.t.nodes.new("ShaderNodeTexVoronoi")
        n.feature = "DISTANCE_TO_EDGE"
        warp = self.t.nodes.new("ShaderNodeVectorMath")
        nn = self.t.nodes.new("ShaderNodeTexNoise")
        nn.inputs["Scale"].default_value = scale * 1.5
        self.t.links.new(self.pos, nn.inputs["Vector"])
        mul = self.t.nodes.new("ShaderNodeVectorMath")
        mul.operation = "SCALE"
        mul.inputs[3].default_value = 0.35 / scale
        self.t.links.new(nn.outputs[1], mul.inputs[0])
        self.t.links.new(self.pos, warp.inputs[0])
        self.t.links.new(mul.outputs[0], warp.inputs[1])
        self.t.links.new(warp.outputs[0], n.inputs["Vector"])
        n.inputs["Scale"].default_value = scale
        return self.range(n.outputs[0], width, 0.0)

    def mix(self, f, a, b, mode="MIX"):
        n = self.t.nodes.new("ShaderNodeMix")
        n.data_type, n.blend_type = "RGBA", mode
        ins = [s for s in n.inputs if s.type == "RGBA"]
        self.link(f, n.inputs[0])
        self.link(a, ins[0])
        self.link(b, ins[1])
        return next(s for s in n.outputs if s.type == "RGBA")

    def ramp(self, f, stops):
        n = colour_ramp(self.t.nodes, stops)
        self.link(f, n.inputs[0])
        return n.outputs[0]

    def crevice(self, distance, power=1.5):
        """1 in open places, 0 in hollows."""
        n = self.t.nodes.new("ShaderNodeAmbientOcclusion")
        n.samples = 12
        n.inputs["Distance"].default_value = distance
        return self.math("POWER", n.outputs["AO"], power)

    def motif(self, name, u, v):
        img = bpy.data.images.get("motif_" + name)
        if img is None:
            img = bpy.data.images.load(f"{MOTIFS}/{name}.png")
            img.name = "motif_" + name
            img.colorspace_settings.name = "Non-Color"
        n = self.t.nodes.new("ShaderNodeTexImage")
        n.image = img
        n.interpolation = "Cubic"
        c = self.t.nodes.new("ShaderNodeCombineXYZ")
        self.link(u, c.inputs[0])
        self.link(v, c.inputs[1])
        self.t.links.new(c.outputs[0], n.inputs[0])
        return n.outputs[0]

    def around(self, repeat, shift=0.0):
        """The angle around Z, in turns times repeat."""
        p = self.xyz()
        a = self.math("ARCTAN2", p[1], p[0])
        return self.math("ADD", self.math("MULTIPLY", a, repeat / (2 * math.pi)), shift)

    def band(self, name, repeat, z0, z1, shift=0.0):
        """A motif turned around Z between two heights; 0 outside."""
        z = self.xyz()[2]
        v = self.math("DIVIDE", self.math("SUBTRACT", z, z0), z1 - z0)
        inside = self.math("MULTIPLY", self.math("GREATER_THAN", v, 0.004), self.math("LESS_THAN", v, 0.996))
        return self.math("MULTIPLY", self.motif(name, self.around(repeat, shift), v), inside)

    def bump(self, height, distance, strength=1.0):
        n = self.t.nodes.new("ShaderNodeBump")
        n.inputs["Strength"].default_value = strength
        n.inputs["Distance"].default_value = distance
        self.link(height, n.inputs["Height"])
        if self.bsdf.inputs["Normal"].is_linked:
            self.t.links.new(self.bsdf.inputs["Normal"].links[0].from_socket, n.inputs["Normal"])
        self.t.links.new(n.outputs[0], self.bsdf.inputs["Normal"])

    def glow(self, colour, strength):
        self.set("Emission Color", colour)
        self.set("Emission Strength", strength)
        self.mat["glow"] = True


def metal(name, dark, mid, light, rough=0.35, dirt="#120C08", grain=6.0, ornaments=(), wear=0.5, extra=None):
    """Aged metal: uneven tone, dirt in the hollows, light edges, and ornaments.
    ornaments: [(mask(m), colour, height, roughness)]."""
    m = Mat(name)
    tone = m.ramp(m.noise(grain, 6, 0.6), [(0.30, dark), (0.52, mid), (0.75, light)])
    spots = m.noise(grain * 7, 5)
    tone = m.mix(m.range(spots, 0.55, 0.75, 0, 0.35), tone, dark)
    roughness = m.range(spots, 0.3, 0.7, rough - 0.07, rough + 0.16)
    height = m.math("MULTIPLY", spots, 0.12)
    if extra:
        tone = extra(m, tone)
    for mask, colour, raised, r in ornaments:
        k = mask(m)
        rim = m.math("MULTIPLY", m.range(k, 0.02, 0.4), m.range(k, 0.9, 0.5))
        tone = m.mix(k, tone, m.mix(m.range(spots, 0.45, 0.7, 0, 0.5), colour, mid))
        tone = m.mix(m.math("MULTIPLY", rim, 0.75), tone, dirt)
        roughness = m.math("ADD", m.math("MULTIPLY", roughness, m.math("SUBTRACT", 1, k)), m.math("MULTIPLY", k, r))
        height = m.math("ADD", height, m.math("MULTIPLY", k, raised))
    m.bump(height, 0.02)
    open_ = m.crevice(0.10, 1.6)
    tone = m.mix(m.range(open_, 0.75, 0.15, 0, 0.9), tone, dirt)
    m.set("Base Color", tone)
    m.set("Metallic", 0.92)
    m.set("Roughness", roughness)
    return m


# ============================================================================= EXPORT
def bake(high, low, size, kind, extrusion):
    sc = scene()
    img = bpy.data.images.new("bake", size, size, alpha=False, float_buffer=True)
    img.colorspace_settings.name = "Non-Color"
    m = Mat("bake_target")
    n = m.t.nodes.new("ShaderNodeTexImage")
    n.image = img
    m.t.nodes.active = n
    low.data.materials.clear()
    low.data.materials.append(m.mat)
    for ob in sc.objects:
        ob.hide_render = ob not in (high, low)
        ob.select_set(False)
    high.select_set(True)
    low.select_set(True)
    bpy.context.view_layer.objects.active = low
    b = sc.render.bake
    b.use_selected_to_active, b.use_cage = True, False
    b.cage_extrusion, b.max_ray_distance = extrusion, extrusion * 2.5
    b.margin = max(4, size // 128)
    b.use_pass_direct = b.use_pass_indirect = b.use_pass_diffuse = b.use_pass_glossy = b.use_pass_transmission = True
    b.use_pass_emit = kind == "EMIT"
    bpy.ops.object.bake(type=kind)
    px = np.empty(size * size * 4, np.float32)
    img.pixels.foreach_get(px)
    bpy.data.images.remove(img)
    return px.reshape(size, size, 4)[:, :, :3]


def save_png(path, rgb):
    size = rgb.shape[0]
    img = bpy.data.images.new("out", size, size, alpha=False)
    img.colorspace_settings.name = "Non-Color"
    px = np.ones((size, size, 4), np.float32)
    px[:, :, :3] = np.clip(rgb, 0, 1)
    img.pixels.foreach_set(px.ravel())
    img.filepath_raw = path
    img.file_format = "PNG"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save()
    bpy.data.images.remove(img)


def film(x, exposure):
    """Soft highlights, then sRGB."""
    x = np.maximum(x * exposure, 0)
    x = x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14)
    return np.where(x <= 0.0031308, x * 12.92, 1.055 * np.maximum(x, 1e-6) ** (1 / 2.4) - 0.055)


def write_obj(ob, path):
    """Blender (x, y, z) becomes Minecraft (x, z, -y)."""
    me = ob.data
    uv = me.uv_layers.active.data
    lines = ["# Crafting The Dao - tools/models3d"]
    lines += [f"v {v.co.x:.5f} {v.co.z:.5f} {-v.co.y:.5f}" for v in me.vertices]
    lines += [f"vt {uv[i].uv.x:.5f} {uv[i].uv.y:.5f}" for i in range(len(me.loops))]
    lines += [f"vn {l.normal.x:.3f} {l.normal.z:.3f} {-l.normal.y:.3f}" for l in me.loops]
    lines += ["f " + " ".join(f"{me.loops[i].vertex_index + 1}/{i + 1}/{i + 1}" for i in p.loop_indices) for p in me.polygons]
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines) + "\n")


def write_block(path, name):
    """Turns the exported mesh into a block model for NeoForge's OBJ loader (texture in the block atlas)."""
    import json
    import shutil
    sculpt = f"block/sculpted/{name}"
    for kind in ("models", "textures"):
        os.makedirs(f"{ROOT}/{kind}/block/sculpted", exist_ok=True)
    shutil.move(f"{ROOT}/textures/mesh/{path}.png", f"{ROOT}/textures/{sculpt}.png")
    with open(f"{ROOT}/models/mesh/{path}.obj", encoding="utf-8") as fh:
        obj = fh.read()
    os.remove(f"{ROOT}/models/mesh/{path}.obj")
    with open(f"{ROOT}/models/{sculpt}.obj", "w", encoding="utf-8", newline="\n") as fh:
        fh.write(obj.replace("\nv ", f"\nmtllib {name}.mtl\no {name}\nv ", 1).replace("\nf ", "\nusemtl main\nf ", 1))
    with open(f"{ROOT}/models/{sculpt}.mtl", "w", encoding="utf-8", newline="\n") as fh:
        fh.write(f"newmtl main\nKd 1 1 1\nmap_Kd ctdmod:{sculpt}\n")
    model = {"parent": "minecraft:block/block", "loader": "neoforge:obj", "model": f"ctdmod:models/{sculpt}.obj", "flip_v": True,
             "automatic_culling": False, "transform": {"translation": [0.5, 0, 0.5], "origin": "corner"},
             "textures": {"particle": f"ctdmod:{sculpt}"}}
    with open(f"{ROOT}/models/block/{name}.json", "w", encoding="utf-8", newline="\n") as fh:
        json.dump(model, fh, indent=2)


def export(path, parts, size=1024, extrusion=0.02, exposure=1.0, far=None, origin=(0, 0, 0), scale=1.0):
    """Bakes and writes the model; returns its face count. far: share of the faces kept in <path>_far.obj,
    drawn from a distance. origin: the point that becomes the origin of the mesh,
    enlarged by scale."""
    high = merge("bake_high", [copy(p.high, "h") for p in parts])
    low = merge("bake_low", [copy(p.low, "l") for p in parts])
    bm = bmesh.new()
    bm.from_mesh(low.data)
    big = [f for f in bm.faces if len(f.verts) > 4]
    bmesh.ops.triangulate(bm, faces=big)
    bm.to_mesh(low.data)
    bm.free()
    low.data.shade_smooth()
    scene()
    bpy.ops.object.select_all(action="DESELECT")
    low.select_set(True)
    bpy.context.view_layer.objects.active = low
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.uv.smart_project(angle_limit=math.radians(66), island_margin=0.004, area_weight=0.3)
    bpy.ops.object.mode_set(mode="OBJECT")
    save_png(f"{ROOT}/textures/mesh/{path}.png", film(bake(high, low, size, "COMBINED", extrusion), exposure))
    if any(m and m.get("glow") for m in high.data.materials):
        glow = bake(high, low, size, "EMIT", extrusion)
        save_png(f"{ROOT}/textures/mesh/{path}_glow.png", film(glow, 1.0))
    low.data.transform(Matrix.Scale(scale, 4) @ Matrix.Translation(-Vector(origin)))
    write_obj(low, f"{ROOT}/models/mesh/{path}.obj")
    faces = len(low.data.polygons)
    if far:
        def cut(o):
            m = o.modifiers.new("d", "DECIMATE")
            m.ratio = far
        modified(low, cut)
        write_obj(low, f"{ROOT}/models/mesh/{path}_far.obj")
    for ob in (high, low):
        bpy.data.objects.remove(ob, do_unlink=True)
    for ob in scene().objects:
        ob.hide_render = False
    return faces


def show(parts, low=False):
    """Shows only the detailed (or light) meshes of these parts."""
    keep = {(p.low if low else p.high).name for p in parts}
    for ob in bpy.data.scenes[SCENE].objects:
        ob.hide_render = ob.name not in keep
        ob.hide_viewport = ob.name not in keep
