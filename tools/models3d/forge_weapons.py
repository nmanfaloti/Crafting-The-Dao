"""
Nine weapons of the forge in four grades, and a film of their powers, to choose from pictures. Nothing goes into the
mod yet. Smooth shapes on purpose: the weapons stand out from the blocks. forge_weapons_montage.py makes the film.

    blender -b --factory-startup -P tools/models3d/forge_weapons.py -- <output folder> <weapon> sheet
    blender -b --factory-startup -P tools/models3d/forge_weapons.py -- <output folder> <weapon> film [frame ...]

Weapons are drawn tip up in the xz plane, the edge towards +x, the hand at the origin, in blocks. Effects are functions
of time over whole numpy swarms: thousands of pieces are one mesh, as they would be in the game.
"""
import math
import os
import sys

import bpy
import numpy as np
from mathutils import Euler, Matrix, Vector

RATE = 24
SHEET, FILM = (1200, 900), (1280, 720)
# Clips of the film: first frame, grade, seconds, when the arm strikes, when the power lands
CLIPS = ((0, 2, 2.4, 0.7, 1.15), (58, 3, 4.6, 0.9, 2.7), (168, 4, 6.0, 2.0, 2.3))
FROZEN = (168 + 56, 168 + 118)                                      # reality is broken: the montage works on one frame
END = 168 + 144
ELEMENTS = {
    "jian": (1.0, 0.30, 0.04), "spear": (0.08, 0.45, 1.0), "sabre": (0.50, 0.20, 1.0), "axe": (1.0, 0.55, 0.08),
    "bow": (0.15, 0.95, 0.45), "gloves": (1.0, 0.78, 0.30), "dagger": (0.95, 0.03, 0.14), "fan": (1.0, 0.32, 0.62),
    "scythe": (0.45, 0.88, 1.0),
}
fresh = []                                                          # objects made since the last effect


# ================================================================================== MATERIALS AND SHAPES
def mix(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def surface(rgb, metallic=0.0, rough=0.5, shine=0.0, light=None):
    mat = bpy.data.materials.new("surface")
    mat.use_nodes = True
    s = mat.node_tree.nodes["Principled BSDF"].inputs
    s["Base Color"].default_value = (*rgb, 1)
    s["Metallic"].default_value, s["Roughness"].default_value = metallic, rough
    s["Emission Color"].default_value, s["Emission Strength"].default_value = (*(light or rgb), 1), shine
    return mat


def ghost(rgb, rim=0.6, strength=1.3):
    """Light one can see through, brighter on its rim. The alpha of the object's colour fades it."""
    mat = bpy.data.materials.new("ghost")
    mat.use_nodes = True
    mat.surface_render_method = "BLENDED"
    n, link = mat.node_tree.nodes, mat.node_tree.links
    n.clear()
    out, blend, clear, light = (n.new(k) for k in ("ShaderNodeOutputMaterial", "ShaderNodeMixShader", "ShaderNodeBsdfTransparent", "ShaderNodeEmission"))
    face, info, scale, fade = (n.new(k) for k in ("ShaderNodeLayerWeight", "ShaderNodeObjectInfo", "ShaderNodeMapRange", "ShaderNodeMath"))
    light.inputs[0].default_value, light.inputs[1].default_value = (*rgb, 1), strength
    scale.inputs["To Min"].default_value = 1 - rim
    fade.operation = "MULTIPLY"
    link.new(face.outputs["Facing"], scale.inputs["Value"])
    link.new(scale.outputs["Result"], fade.inputs[0])
    link.new(info.outputs["Alpha"], fade.inputs[1])
    for a, b in ((fade.outputs[0], blend.inputs[0]), (clear.outputs[0], blend.inputs[1]), (light.outputs[0], blend.inputs[2]), (blend.outputs[0], out.inputs[0])):
        link.new(a, b)
    return mat


def molten(rgb, dark=(0.05, 0.04, 0.045), size=2.2, wide=0.07):
    """Rock with light in its cracks."""
    mat = surface(dark, 0, 0.9, 1.6, rgb)
    n, link = mat.node_tree.nodes, mat.node_tree.links
    noise, ramp = n.new("ShaderNodeTexNoise"), n.new("ShaderNodeValToRGB")
    noise.inputs["Scale"].default_value, noise.inputs["Detail"].default_value = size, 4
    e = ramp.color_ramp.elements
    e[0].position, e[0].color, e[1].position, e[1].color = 0.5 - wide, (0, 0, 0, 1), 0.5 + wide, (0, 0, 0, 1)
    e.new(0.5).color = (*rgb, 1)
    link.new(noise.outputs[0], ramp.inputs[0])
    link.new(ramp.outputs[0], n["Principled BSDF"].inputs["Emission Color"])
    return mat


def place(ob, mat, smooth=False):
    ob.data.materials.append(mat)
    if smooth:
        ob.data.shade_smooth()
    bpy.context.scene.collection.objects.link(ob)
    fresh.append(ob)
    return ob


def shape(verts, faces, mat, smooth=False):
    me = bpy.data.meshes.new("shape")
    me.from_pydata([tuple(map(float, v)) for v in verts], [], faces)
    me.validate()
    return place(bpy.data.objects.new("shape", me), mat, smooth)


def tube(points, radius, mat):
    """A round rod along points (x, y, z); radius is one number or one per point."""
    c = bpy.data.curves.new("tube", "CURVE")
    c.dimensions, c.bevel_depth, c.bevel_resolution, c.use_fill_caps = "3D", 1, 3, True
    s = c.splines.new("POLY")
    s.points.add(len(points) - 1)
    for k, p in enumerate(points):
        s.points[k].co = (*p, 1)
        s.points[k].radius = radius if isinstance(radius, (int, float)) else radius[k]
    s.use_smooth = True
    return place(bpy.data.objects.new("tube", c), mat)


def orb(at, r, mat, detail=3):
    v, f = ICO[detail]
    return shape(v * r + np.array(at), f, mat, detail > 2)


def ring(at, r, thick, mat, axis="y"):
    pts = [(math.cos(a), math.sin(a)) for a in np.linspace(0, math.tau, 49)]
    return tube([(at[0] + r * c, at[1], at[2] + r * s) if axis == "y" else (at[0] + r * c, at[1] + r * s, at[2]) for c, s in pts], thick, mat)


def ico(detail):
    p = (1 + 5 ** 0.5) / 2
    v = [(-1, p, 0), (1, p, 0), (-1, -p, 0), (1, -p, 0), (0, -1, p), (0, 1, p), (0, -1, -p), (0, 1, -p), (p, 0, -1), (p, 0, 1), (-p, 0, -1), (-p, 0, 1)]
    f = [(0, 11, 5), (0, 5, 1), (0, 1, 7), (0, 7, 10), (0, 10, 11), (1, 5, 9), (5, 11, 4), (11, 10, 2), (10, 7, 6), (7, 1, 8),
         (3, 9, 4), (3, 4, 2), (3, 2, 6), (3, 6, 8), (3, 8, 9), (4, 9, 5), (2, 4, 11), (6, 2, 10), (8, 6, 7), (9, 8, 1)]
    for _ in range(detail):
        seen, g = {}, []

        def half(a, b):
            k = (min(a, b), max(a, b))
            if k not in seen:
                seen[k] = len(v)
                v.append(tuple((p + q) / 2 for p, q in zip(v[a], v[b])))
            return seen[k]
        for a, b, c in f:
            x, y, z = half(a, b), half(b, c), half(c, a)
            g += [(a, x, z), (b, y, x), (c, z, y), (x, y, z)]
        f = g
    v = np.array(v)
    return v / np.linalg.norm(v, axis=1)[:, None], f


ICO = [ico(n) for n in range(5)]

leaf = lambda u: np.sin(np.pi * np.clip(0.18 + 0.82 * u, 0, 1)) ** 0.8
straight = lambda u: np.where(u < 0.82, 1 - 0.15 * u, 0.877 * np.sqrt(np.clip((1 - u) / 0.18, 0, 1)))
heavy = lambda u: np.where(u < 0.72, 0.75 + 0.6 * u, 1.18 * np.clip((1 - u) / 0.28, 0, 1) ** 0.7)
claw = lambda u: (1 - u) ** 0.7
wavy = lambda of, n=20, much=0.2: lambda u: of(u) * (1 + much * np.sin(u * n))


def spine(at, angle, length, curve, n=40):
    """Points of a bent line of the xz plane and its angle there; angle 0 is up, 90 towards +x."""
    u = np.linspace(0, 1, n)
    a = math.radians(angle) + curve * u
    step = length / (n - 1)
    x = at[0] + np.concatenate(([0], np.cumsum(np.sin(a[1:])))) * step
    z = at[1] + np.concatenate(([0], np.cumsum(np.cos(a[1:])))) * step
    return u, x, z, a


def shard(at, angle, length, width, mat, curve=0.0, form=claw, thick=0.22, back=1.0, y=0.0):
    """A blade with a ridge: feathers, spikes, crystals and the weapons themselves. back: width of the side without edge."""
    u, x, z, a = spine(at, angle, length, curve)
    w = np.maximum(form(u) * width, 1e-4)
    nx, nz, t = np.cos(a), -np.sin(a), np.maximum(w * thick, 1e-4)
    v = np.stack([np.stack(p, 1) for p in (
        (x - nx * w * back, 0 * x + y, z - nz * w * back), (x, y - t, z), (x + nx * w, 0 * x + y, z + nz * w), (x, y + t, z))], 1).reshape(-1, 3)
    n = len(u)
    f = [(4 * i + k, 4 * i + (k + 1) % 4, 4 * i + 4 + (k + 1) % 4, 4 * i + 4 + k) for i in range(n - 1) for k in range(4)]
    return shape(v, f + [(3, 2, 1, 0)], mat)


# ================================================================================== THE WEAPONS
class Look:
    """Matter of each grade: raw iron, engraved steel, spirit metal and gold, then light."""

    def __init__(self, rgb, grade):
        self.g = grade
        if grade == 0:                                              # apparition
            self.blade = self.trim = self.grip = ghost(mix(rgb, (1, 1, 1), 0.15), 0.75, 1.1)
            self.glow = ghost(mix(rgb, (1, 1, 1), 0.3), 0.2, 1.15)
            self.red, self.g = self.glow, 4
            return
        self.blade = (surface((0.16, 0.16, 0.18), 0.85, 0.48), surface((0.62, 0.65, 0.70), 1, 0.24),
                      surface(mix((0.75, 0.78, 0.85), rgb, 0.3), 0.9, 0.3), surface(mix(rgb, (0.02, 0.02, 0.05), 0.35), 0.75, 0.12, 0.35, rgb))[grade - 1]
        self.trim = (surface((0.09, 0.09, 0.10), 0.8, 0.5), surface((0.55, 0.30, 0.13), 1, 0.32), surface((0.95, 0.66, 0.24), 1, 0.2),
                     surface((1.0, 0.74, 0.30), 1, 0.14, 0.12))[grade - 1]
        self.glow = (self.trim, surface(mix(rgb, (0, 0, 0), 0.4), 0, 0.3, 0.5, rgb), surface(rgb, 0, 0.3, 1.1, mix(rgb, (1, 1, 1), 0.12)),
                     surface(rgb, 0, 0.3, 1.5, mix(rgb, (1, 1, 1), 0.22)))[grade - 1]
        self.grip = surface((0.10, 0.045, 0.03) if grade < 3 else (0.03, 0.03, 0.045), 0, 0.65)
        self.red = surface((0.45, 0.02, 0.03), 0, 0.7)


def blade(m, at, angle, length, width, **how):
    """The steel, the rune in its heart and, at the last grade, an edge of light."""
    thick = how.pop("thick", 0.22)
    shard(at, angle, length, width, m.blade, thick=thick, **how)
    if m.g > 1:
        form = how.pop("form", claw)
        how["back"] = 1
        shard(at, angle, length * 0.86, width * (0.1 + 0.04 * m.g), m.glow, thick=thick / (0.1 + 0.04 * m.g) * 1.12, form=form, **how)
        if m.g == 4:
            shard(at, angle, length * 1.03, width * 1.16, m.glow, thick=0.03, form=form, **how)


def handle(m, low, high, r=0.026):
    tube([(0, 0, low), (0, 0, high)], r, m.grip)
    for z in np.arange(low + 0.03, high, 0.075):
        tube([(0, 0, z), (0, 0, z + 0.012)], r * 1.16, m.trim)


def halo(m, z, r, x=0.0):
    """Rings of the last grade, with points like a compass."""
    ring((x, 0.03, z), r, 0.006, m.glow)
    ring((x, 0.03, z), r * 1.12, 0.003, m.trim)
    for k in range(12):
        a = k * 30
        shard((x + r * 1.16 * math.sin(math.radians(a)), z + r * 1.16 * math.cos(math.radians(a))), a, r * (0.32 if k % 3 == 0 else 0.14), r * 0.045, m.glow, y=0.03)


def jian(m):
    g = m.g
    blade(m, (0, 0.2), 0, 1.0 + 0.07 * g, 0.045 + 0.009 * g, form=wavy(straight, 26, 0.16) if g > 2 else straight)
    handle(m, -0.26, 0.15)
    orb((0, 0, -0.31), 0.035 + 0.004 * g, m.glow)
    if g == 1:
        tube([(-0.13, 0, 0.17), (0.13, 0, 0.17)], 0.022, m.trim)
    for s in (-1, 1):
        for n in range(2 * g - 1 if g > 1 else 0):                  # wings
            shard((s * 0.02, 0.17), s * (108 - 13 * n), 0.17 + 0.065 * g - 0.022 * n, 0.024, m.glow if n % 2 and g > 2 else m.trim, curve=-s * 0.9)
        for n in range(4 if g == 4 else 0):                         # feathers of fire that follow the blade
            shard((s * 0.12, 0.46 + 0.2 * n), s * 28, 0.24 - 0.02 * n, 0.026, m.glow, curve=-s * 0.7)
    orb((0, -0.03, 0.17), 0.035, m.glow)
    if g == 4:
        halo(m, 0.17, 0.3)


def spear(m):
    g = m.g
    handle(m, -1.15, 0.95, 0.021)
    blade(m, (0, 0.98), 0, 0.36 + 0.06 * g, 0.05 + 0.012 * g, form=leaf)
    shard((0, -1.15), 180, 0.14, 0.03, m.trim)
    orb((0, 0, 0.96), 0.042, m.trim)
    if g > 1:
        for k in range(14):                                         # horsehair
            a = k * 2.4
            tube([(0.03 * math.cos(a), 0.03 * math.sin(a), 0.93), (0.075 * math.cos(a), 0.075 * math.sin(a), 0.84), (0.06 * math.cos(a), 0.06 * math.sin(a), 0.68)], (0.013, 0.012, 0.002), m.red)
    for s in (-1, 1):
        for n in range(g - 1):                                      # waves that curl
            shard((s * 0.03, 1.0 + 0.05 * n), s * (95 - 25 * n), 0.34 + 0.04 * g - 0.05 * n, 0.03, m.glow if g > 2 and n % 2 == 0 else m.trim, curve=-s * (2.3 - 0.5 * n))
    if g > 2:
        u = np.linspace(0, 1, 150)                                  # the dragon round the shaft
        a = u * math.tau * (3 + g)
        r = 0.04 + 0.008 * g
        tube(np.stack((r * np.cos(a), r * np.sin(a), -0.95 + 1.55 * u), 1), 0.007 + 0.012 * np.sin(np.pi * u ** 0.7), m.glow)
        for s in (-1, 1):
            shard((s * 0.05, 0.62), s * 30, 0.16, 0.014, m.trim, curve=s * 0.6)
    if g == 4:
        halo(m, 1.18, 0.27)


def sabre(m):
    g = m.g
    length, width = 0.95 + 0.07 * g, 0.075 + 0.012 * g
    blade(m, (0, 0.17), 4, length, width, curve=-0.55, form=heavy, back=0.45)
    _, x, z, a = spine((0, 0.17), 4, length, -0.55)
    for n in range(2 * g - 1 if g > 1 else 0):                      # lightning on its back
        k = 6 + n * 4
        shard((x[k] - 0.03, z[k]), math.degrees(a[k]) - 62, 0.10 + 0.035 * g - 0.008 * n, 0.018, m.glow if g > 2 else m.trim, curve=0.9 * (-1) ** n)
    handle(m, -0.28, 0.13)
    tube([(-0.1, 0, 0.19), (-0.04, 0, 0.15), (0.06, 0, 0.15), (0.14, 0, 0.11)], (0.012, 0.03, 0.03, 0.014), m.trim)
    ring((0, 0, -0.35), 0.06, 0.014, m.glow if g == 4 else m.trim)
    if g > 1:
        tube([(0.0, 0, -0.41), (0.03, 0.02, -0.55), (-0.02, 0, -0.72)], (0.02, 0.025, 0.002), m.red)
    if g == 4:
        halo(m, 0.15, 0.26)


def axe(m):
    g = m.g
    handle(m, -0.75, 0.98, 0.027)
    radius = 0.36 + 0.035 * g
    for s in (1, -1) if g == 4 else (1,):
        a = np.linspace(-1.02, 1.02, 30)
        inner = np.stack((0.03 + 0 * a, 0.72 + 0.09 * np.sin(a)), 1)
        outer = np.stack((radius * (0.42 + 0.66 * np.cos(a)), 0.72 + radius * np.sin(a) * 1.02), 1)
        rows, cuts = [], (0, 0.35, 0.8, 1)
        for t in cuts:
            reach = inner + (outer - inner) * t
            pinch = 1 - 0.42 * math.sin(math.pi * t)
            rows.append(np.stack((s * reach[:, 0], 0.72 + (reach[:, 1] - 0.72) * pinch), 1))
        thick, n = (0.045, 0.036, 0.022, 0.0), len(a)
        for j, mat in ((0, m.blade), (1, m.blade), (2, m.glow if g > 2 else m.trim if g == 2 else m.blade)):
            v = [(p[0], y * thick[k], p[1]) for y in (-1, 1) for k in (j, j + 1) for p in rows[k]]
            f = [(o + i, o + i + 1, o + n + i + 1, o + n + i) for o in (0, 2 * n) for i in range(n - 1)]
            shape(v, f + [(k, k + n, k + 3 * n, k + 2 * n) for k in (0, n - 1)], mat, True)
        for k in range(2 * g - 1 if g > 1 else 0):                  # veins of light
            b = -0.75 + 1.5 * k / (2 * g - 2)
            for y in (-0.036, 0.036):
                tube([(s * 0.05, y * 1.2, 0.72 + 0.05 * b), (s * radius * 0.42, y, 0.72 + radius * 0.3 * b + 0.02 * (-1) ** k), (s * radius * (0.35 + 0.5 * math.cos(b)), y * 0.75, 0.72 + radius * 0.72 * math.sin(b))], (0.007, 0.006, 0.003), m.glow)
    ring((0, 0, 0.72), 0.05, 0.02, m.trim, "z")
    orb((0, 0, 0.72), 0.058, m.glow)
    shard((0, 0.95), 0, 0.12 + 0.05 * g, 0.03, m.glow if g > 2 else m.trim)
    if g in (2, 3):
        for n in range(g):
            shard((-0.03, 0.66 + 0.06 * n), -80 + 22 * n, 0.12 + 0.03 * g, 0.03, m.trim, curve=-0.4)
    if g > 2:
        for s in (-1, 1):                                           # crystals
            shard((s * 0.05, 0.84), s * 24, 0.2, 0.034, m.glow, form=leaf, thick=0.7)
    if g == 4:
        halo(m, 0.72, 0.56)


def bow(m):
    g = m.g
    tall = 0.72 + 0.05 * g
    for s in (-1, 1):
        u = np.linspace(0, 1, 40)
        x = 0.10 * np.sin(np.pi * u) - 0.24 * u ** 2 + 0.2 * np.clip(u - 0.78, 0, 1) * 1.6
        tube(np.stack((x, 0 * u, s * (0.05 + tall * u)), 1), 0.03 * (1 - u) + 0.009, m.blade if g > 1 else m.grip)
        for n in range((0, 1, 3, 5)[g - 1]):                        # feathers along the limbs
            k = 8 + 6 * n
            shard((x[k], s * (0.05 + tall * u[k])), 90 - s * (62 + 4 * n), 0.16 + 0.045 * g - 0.02 * n, 0.026, m.glow if n % 2 == 0 and g > 2 else m.trim, curve=-s * 0.8)
        shard((x[-1], s * (0.05 + tall)), 90 - s * 70, 0.08 + 0.03 * g, 0.018, m.trim, curve=s * 1.0)
        tube([(x[-3], 0, s * (0.05 + tall * u[-3])), (-0.2 if g > 1 else x[-3], 0, 0)], 0.004 if g > 1 else 0.003, m.glow)
        ring((0.03, 0, s * 0.09), 0.034, 0.01, m.trim, "z")
    tube([(0, 0, -0.08), (0, 0, 0.08)], 0.034, m.grip)
    if g > 1:
        tube([(-0.2, 0, 0), (0.5, 0, 0)], 0.008, m.trim)
        shard((0.45, 0), 90, 0.12 + 0.04 * g, 0.022 + 0.006 * g, m.glow, form=leaf)
        for s in (-1, 1):
            shard((-0.08, 0), -90 + s * 28, 0.12, 0.018, m.glow)
        orb((0.02, -0.03, 0), 0.03, m.glow)
    if g == 4:
        halo(m, 0, 0.34, 0.1)


def glove(m):
    """A gauntlet, the fist towards +z."""
    g = m.g
    u = np.linspace(0, 1, 12)
    tube(np.stack((0 * u, 0 * u, -0.42 + 0.34 * u), 1), 0.105 - 0.035 * u, m.blade)
    for z, r in ((-0.42, 0.112), (-0.27, 0.098), (-0.11, 0.08)):
        ring((0, 0, z), r, 0.012, m.trim, "z")
    v, f = ICO[3]
    shape(np.sign(v) * np.abs(v) ** 0.55 * (0.105, 0.085, 0.1) + (0, 0, 0.03), f, m.blade, True)
    for k in range(4):
        x = -0.075 + 0.05 * k
        tube([(x, -0.085, -0.01), (x, -0.095, 0.07), (x, -0.05, 0.135), (x, 0.03, 0.13)], 0.026, m.blade)
        if g == 1:
            orb((x, -0.06, 0.135), 0.024, m.trim)
        else:
            shard((x, 0.12), (k - 1.5) * 9, 0.05 + 0.05 * g, 0.019, m.glow if g > 2 else m.trim, thick=0.8, y=-0.05)
    orb((0, -0.09, -0.03), 0.034 + 0.004 * g, m.glow)
    for s in (-1, 1):
        for n in range(g - 1):                                      # plates thrown back like wings
            shard((s * 0.08, -0.12 - 0.09 * n), s * (150 - 8 * n), 0.2 + 0.05 * g, 0.034, m.trim if n % 2 == 0 else m.glow, curve=-s * 0.9)
    if g > 1:
        for s in (-1, 1):
            tube([(0, -0.1, -0.05), (s * 0.05, -0.108, -0.18), (0, -0.115, -0.3), (s * 0.06, -0.11, -0.4)], 0.006, m.glow)
    if g == 4:
        halo(m, -0.04, 0.27)


def dagger(m):
    g = m.g
    blade(m, (0, 0.1), 3, 0.5 + 0.05 * g, 0.042 + 0.007 * g, curve=-0.28, form=wavy(leaf, 24, 0.17) if g > 2 else leaf)
    handle(m, -0.2, 0.07, 0.023)
    shard((0, -0.2), 180, 0.08 + 0.02 * g, 0.022, m.trim)
    for s in (-1, 1):
        for n in range(max(1, g - 1)):                              # fangs
            shard((s * 0.015, 0.08), s * (95 - 30 * n), 0.11 + 0.035 * g - 0.02 * n, 0.02, m.glow if n % 2 and g > 2 else m.trim, curve=-s * 1.3 if n % 2 == 0 else s * 0.5)
        for n in range((0, 0, 1, 3)[g - 1]):                        # shadows of the blade
            shard((s * (0.17 + 0.09 * n), 0.14 - 0.06 * n), s * (12 + 9 * n), 0.36 - 0.05 * n, 0.02, m.glow, form=leaf, curve=-s * 0.3)
    orb((0, -0.025, 0.08), 0.026, m.glow)
    if g == 4:
        halo(m, 0.08, 0.2)


def fan(m):
    g = m.g
    wide, ribs, reach = 36 + 9 * g, 11, 0.62 + 0.05 * g
    cloth = m.blade if g == 4 and m.grip is m.blade else (surface((0.20, 0.18, 0.17), 0, 0.9), surface((0.42, 0.10, 0.17), 0, 0.7),
        surface((0.85, 0.25, 0.42), 0.2, 0.4, 0.25), surface((1.0, 0.42, 0.66), 0.3, 0.3, 0.55))[g - 1]
    n, turns = 4 * (ribs - 1) + 1, []
    for k in range(n):
        a = math.radians(-wide + 2 * wide * k / (n - 1))
        fold = 0.014 * (1 if k % 4 < 2 else -1)
        turns.append([(r * math.sin(a), fold * r / reach, r * math.cos(a)) for r in (0.24, reach * (1 + 0.05 * abs(math.sin(math.pi * k / 4)) * (g > 1)))])
    shape([p for t in turns for p in t], [(2 * k, 2 * k + 1, 2 * k + 3, 2 * k + 2) for k in range(n - 1)], cloth)
    for k in range(ribs):
        a = -wide + 2 * wide * k / (ribs - 1)
        out = reach * (1.05 if g == 1 else 1.1 + 0.05 * g)
        shard((0, 0), a, out, 0.016, m.trim if k % 2 == 0 or g < 3 else m.glow, form=lambda u: 0.6 + 0.9 * np.sin(np.pi * u) * (u > 0.8) + 0 * u, y=-0.018)
        if g > 2:                                                   # petals at the end of the ribs
            r = math.radians(a)
            for s in (-1, 1):
                shard((reach * math.sin(r), reach * math.cos(r)), a + s * 24, 0.13 + 0.04 * (g - 3), 0.034, m.glow, form=leaf, curve=-s * 0.9, y=-0.02)
    for r in (0.34, 0.5) if g > 1 else ():                          # painted branches
        tube([(r * math.sin(a), -0.03, r * math.cos(a) + 0.02 * math.sin(a * 9)) for a in np.linspace(-math.radians(wide * 0.93), math.radians(wide * 0.93), 60)], 0.005, m.glow)
    orb((0, 0, 0.0), 0.034, m.trim)
    if g > 1:
        tube([(0, 0, -0.03), (0.02, 0, -0.16), (-0.02, 0, -0.34)], (0.008, 0.02, 0.002), m.red)
    if g == 4:
        halo(m, 0, 0.2)


def scythe(m):
    g = m.g
    u = np.linspace(0, 1, 30)
    tube(np.stack((0.07 * np.sin(u * math.tau), 0 * u, -1.0 + 2.0 * u), 1), 0.024, m.grip)
    for t in (0.04, 0.3, 0.52, 0.8, 0.97):
        ring((0.07 * math.sin(t * math.tau), 0, -1.0 + 2.0 * t), 0.024, 0.01, m.trim, "z")
    length, width = 0.75 + 0.09 * g, 0.075 + 0.012 * g
    blade(m, (-0.03, 0.98), 76, length, width, curve=1.0, form=lambda v: (1 - v) ** 0.55 * (0.8 + 0.4 * np.sin(np.pi * v)), back=0.4)
    _, x, z, a = spine((-0.03, 0.98), 76, length, 1.0)
    for n in range(2 * g - 2):                                      # ice on its back
        k = 3 + n * 4
        shard((x[k], z[k]), math.degrees(a[k]) - 68 + 6 * n, 0.09 + 0.04 * g - 0.012 * n, 0.024, m.glow if g > 2 else m.trim, form=leaf, thick=0.7)
    orb((0, 0, 0.99), 0.045 + 0.004 * g, m.glow)
    shard((0, -1.0), 180, 0.1 + 0.02 * g, 0.026, m.trim)
    if g > 1:
        shard((0, 0.98), -80, 0.14 + 0.07 * g, 0.04, m.blade if g < 4 else m.glow, curve=-0.9)
    if g == 4:
        halo(m, 0.99, 0.26)


WEAPONS = {"jian": jian, "spear": spear, "sabre": sabre, "axe": axe, "bow": bow, "gloves": glove, "dagger": dagger, "fan": fan, "scythe": scythe}


def forge(name, grade, parent=None, look=None):
    """A weapon under one object."""
    kept = fresh[:]
    fresh.clear()
    WEAPONS[name](look or Look(ELEMENTS[name], grade))
    root = parent or bpy.data.objects.new(name, None)
    if parent is None:
        bpy.context.scene.collection.objects.link(root)
    parts = fresh[:]
    for ob in parts:
        ob.parent = root
    fresh[:] = kept
    return root, parts


# ================================================================================== PICTURES OF THE WEAPONS
def sun(where, power, rgb, size):
    data = bpy.data.lights.new("area", "AREA")
    data.energy, data.color, data.size = power, rgb, size
    ob = bpy.data.objects.new("area", data)
    ob.location, ob.rotation_euler = where, (-Vector(where)).to_track_quat("-Z", "Y").to_euler()
    bpy.context.scene.collection.objects.link(ob)


def sky(low, middle, high):
    world = bpy.data.worlds.new("sky")
    world.use_nodes = True
    n, link = world.node_tree.nodes, world.node_tree.links
    where, split, ramp = n.new("ShaderNodeTexCoord"), n.new("ShaderNodeSeparateXYZ"), n.new("ShaderNodeValToRGB")
    link.new(where.outputs["Generated"], split.inputs[0])
    link.new(split.outputs[2], ramp.inputs[0])
    link.new(ramp.outputs[0], n["Background"].inputs[0])
    e = ramp.color_ramp.elements
    e[0].position, e[0].color, e[1].position, e[1].color = 0, (*low, 1), 0.7, (*high, 1)
    e.new(0.22).color = (*middle, 1)
    bpy.context.scene.world = world
    return ramp, n["Background"].inputs[1]


def eye(where, target, lens):
    data = bpy.data.cameras.new("eye")
    data.lens, data.clip_end = lens, 500
    ob = bpy.data.objects.new("eye", data)
    aim(ob, where, target)
    bpy.context.scene.collection.objects.link(ob)
    bpy.context.scene.camera = ob
    return ob


def aim(ob, where, target):
    ob.location = where
    ob.rotation_euler = (Vector(target) - Vector(where)).to_track_quat("-Z", "Y").to_euler()


def setup(size, samples):
    scene = bpy.context.scene
    scene.render.engine = "BLENDER_EEVEE"
    scene.eevee.taa_render_samples = samples
    scene.view_settings.view_transform = "Standard"
    scene.render.resolution_x, scene.render.resolution_y = size
    return scene


def sheet(name, folder):
    """The four grades side by side, then the last one alone on nothing for the broken sky."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene, rgb = setup(SHEET, 48), ELEMENTS[name]
    roots = [forge(name, g)[0] for g in range(1, 5)]
    bpy.context.view_layer.update()
    corners = [ob.matrix_world @ Vector(c) for r in roots for ob in r.children for c in ob.bound_box]
    low, high = min(c.z for c in corners), max(c.z for c in corners)
    wide = max(abs(c.x) for c in corners) * 2
    pitch = max(wide * 0.86, (high - low) * 0.3)
    for k, r in enumerate(roots):
        r.location, r.rotation_euler = ((k - 1.5) * pitch, 0, 0), (0, 0, math.radians(-16))
        bpy.context.view_layer.update()
    middle = (low + high) / 2
    sky((0.015, 0.018, 0.03), mix((0.10, 0.12, 0.17), rgb, 0.08), (0.5, 0.55, 0.65))
    s = max(1, high - low)
    sun((-2 * s, -3 * s, middle + 2 * s), 170 * s * s, (1, 0.95, 0.9), 1.5 * s)
    sun((3 * s, 1.5 * s, middle + s), 240 * s * s, mix(rgb, (1, 1, 1), 0.3), 2 * s)
    span = max(pitch * 4.75, (high - low) * 1.22 * SHEET[0] / SHEET[1])
    eye((0, -8 * s, middle), (0, 0, middle), 36 * 8 * s / span)
    scene.render.film_transparent = True
    scene.render.filepath = os.path.join(folder, f"{name}.png")
    bpy.ops.render.render(write_still=True)
    for r in roots[:3]:
        for ob in r.children:
            ob.hide_render = True
    roots[3].location = (0, 0, 0)
    scene.camera.data.lens = 36 * 8 * s / ((high - low) * 1.25 * SHEET[0] / SHEET[1])
    scene.render.filepath = os.path.join(folder, f"{name}_divine.png")
    bpy.ops.render.render(write_still=True)


# ================================================================================== EFFECTS
EFFECTS = []
rng = np.random.default_rng(7)
ease = lambda t: 1 - (1 - np.clip(t, 0, 1)) ** 3
ramp01 = lambda t, a, b: np.clip((t - a) / (b - a), 0, 1)


def fx(start, end, update):
    """From start to end, update(seconds since start) moves the objects made since the last effect."""
    EFFECTS.append((fx.clip, start, end, update, fresh[:]))
    fresh.clear()


OCTA = (np.array([(1, 0, 0), (0, 1, 0), (-1, 0, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)], float),
        [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4), (1, 0, 5), (2, 1, 5), (3, 2, 5), (0, 3, 5)])
PETAL = (np.array([(0, 0, -1), (0.55, 0.12, -0.1), (0, 0.22, 0), (-0.55, 0.12, -0.1), (0.35, 0.1, 0.7), (-0.35, 0.1, 0.7), (0, 0, 0.55)], float),
         [(0, 1, 2), (0, 2, 3), (1, 4, 6, 2), (3, 2, 6, 5)])
ROCK = (ICO[1][0] * (0.78 + 0.44 * np.random.default_rng(3).random((len(ICO[1][0]), 1))), ICO[1][1])
CLOUD = (ICO[2][0] * (1 + 0.2 * sum(np.sin(ICO[2][0] @ np.random.default_rng(q).normal(size=3) * 4 + q) for q in range(4)))[:, None], ICO[2][1])
SPIKE = (np.array([(math.cos(a), math.sin(a), 0) for a in np.arange(6) * math.tau / 6] + [(0.8 * math.cos(a), 0.8 * math.sin(a), 0.65) for a in np.arange(6) * math.tau / 6] + [(0, 0, 1)], float),
         [(k, (k + 1) % 6, 6 + (k + 1) % 6, 6 + k) for k in range(6)] + [(6 + k, 6 + (k + 1) % 6, 12) for k in range(6)])


class Swarm:
    """Many small copies of a shape as one mesh."""

    def __init__(self, base, n, mat, smooth=False):
        self.base, faces = base
        self.n, k = n, len(self.base)
        me = bpy.data.meshes.new("swarm")
        me.from_pydata([(0, 0, 0)] * (n * k), [], [tuple(i * k + v for v in f) for i in range(n) for f in faces])
        self.ob = place(bpy.data.objects.new("swarm", me), mat, smooth)
        axis = rng.normal(size=(n, 3))
        self.axis = axis / np.linalg.norm(axis, axis=1)[:, None]
        self.spin = rng.uniform(2, 7, n)

    def set(self, pos, size, way=None, t=0.0):
        """Position, size (one, or one per axis) and, for pieces that point somewhere, the direction of their z."""
        size = np.broadcast_to(np.asarray(size, float).reshape(self.n, -1) if np.ndim(size) else np.full((self.n, 1), size), (self.n, 3))
        if way is None:
            a, k = self.spin * t + self.spin, self.axis
            c, s, o = np.cos(a), np.sin(a), np.zeros(self.n)
            cross = np.array([[o, -k[:, 2], k[:, 1]], [k[:, 2], o, -k[:, 0]], [-k[:, 1], k[:, 0], o]]).transpose(2, 0, 1)
            turn = c[:, None, None] * np.eye(3) + s[:, None, None] * cross + (1 - c)[:, None, None] * k[:, :, None] * k[:, None, :]
        else:
            z = np.broadcast_to(way, (self.n, 3)) + 1e-6
            z = z / np.linalg.norm(z, axis=1)[:, None]
            x = np.cross(np.where(np.abs(z[:, 2:3]) > 0.95, (1.0, 0, 0), (0, 0, 1.0)), z)
            x /= np.linalg.norm(x, axis=1)[:, None]
            turn = np.stack((x, np.cross(z, x), z), 2)
        v = np.einsum("nij,nkj->nki", turn, self.base[None] * size[:, None, :]) + np.asarray(pos)[:, None, :]
        self.ob.data.vertices.foreach_set("co", v.astype(np.float32).ravel())
        self.ob.data.update()


class Rope:
    """A tube whose path changes: dragons and whirlwinds."""

    def __init__(self, n, mat, sides=10):
        self.n, self.sides = n, sides
        me = bpy.data.meshes.new("rope")
        me.from_pydata([(0, 0, 0)] * (n * sides), [], [(i * sides + k, i * sides + (k + 1) % sides, (i + 1) * sides + (k + 1) % sides, (i + 1) * sides + k) for i in range(n - 1) for k in range(sides)])
        self.ob = place(bpy.data.objects.new("rope", me), mat, True)

    def set(self, path, radius):
        way = np.gradient(path, axis=0) + 1e-6
        way /= np.linalg.norm(way, axis=1)[:, None]
        x = np.cross(way, (0.03, 0.05, 1.0))
        x /= np.linalg.norm(x, axis=1)[:, None]
        y, a = np.cross(way, x), np.arange(self.sides) * math.tau / self.sides
        r = np.broadcast_to(radius, self.n)[:, None, None]
        v = path[:, None] + r * (np.cos(a)[None, :, None] * x[:, None] + np.sin(a)[None, :, None] * y[:, None])
        self.ob.data.vertices.foreach_set("co", v.astype(np.float32).ravel())
        self.ob.data.update()


def around(n, spread=1.0):
    """Directions all round, and up."""
    a = rng.random(n) * math.tau
    return np.stack((np.cos(a) * spread, np.sin(a) * spread, np.zeros(n)), 1)


def lamp(at, rgb, size=1.0):
    data = bpy.data.lights.new("flash", "POINT")
    data.color, data.shadow_soft_size = rgb, size
    ob = bpy.data.objects.new("flash", data)
    ob.location = at
    bpy.context.scene.collection.objects.link(ob)
    fresh.append(ob)
    return data


def burst(at, start, size, k, rocks=True, smoke=True):
    """An explosion: dome of light, rings, rocks, sparks, smoke and light in the cracks of the ground."""
    at, life = np.array(at, float), 0.9 + 0.12 * size
    dome, core = orb((0, 0, 0), 1, k.veil, 4), orb((0, 0, 0), 1, k.white, 3)
    rings = [ring((0, 0, 0), 1, 0.02, k.veil, "z") for _ in range(2)]
    light = lamp(at + (0, 0, size * 0.6), k.rgb, size * 0.3)
    n = int(60 + 45 * size)
    sparks, out, up = Swarm(OCTA, n, k.glow), around(n), rng.random(n)
    fast = rng.uniform(0.2, 1, n)
    m = int(20 + 14 * size) if rocks else 0
    if m:
        stones, away, high, big = Swarm(ROCK, m, k.stone), around(m) * rng.uniform(0.25, 1, m)[:, None], rng.uniform(0.3, 1, m), rng.uniform(0.3, 1, m) ** 2
    if smoke:
        q = int(30 + 11 * size)
        puffs, drift, rise, fat = Swarm(CLOUD, q, k.smoke, True), around(q) * rng.uniform(0.2, 1, q)[:, None], rng.uniform(0.1, 1, q), rng.uniform(0.5, 1, q)
    c = 14
    cracks, rays, long = Swarm(OCTA, c, k.glow), around(c), rng.uniform(0.5, 1.2, c)

    def update(t):
        u = t / life
        dome.location = core.location = at
        dome.scale = (size * (0.1 + 0.95 * ease(u * 1.6)),) * 3
        dome.color = (1, 1, 1, max(0, 1 - u * 1.25) * 0.8)
        core.scale = (max(0, size * 0.55 * ease(t * 7) * (1 - u * 2.2)),) * 3
        for i, r in enumerate(rings):
            r.location = at + (0, 0, 0.12 + 0.25 * i * size * u)
            r.scale = (size * (0.2 + (1.9 - 0.5 * i) * ease(u)),) * 2 + (size,)
            r.color = (1, 1, 1, max(0, 1 - u))
        light.energy = 900 * size ** 2 * max(0, 1 - u) ** 2
        go = size * 1.7 * fast * ease(t * 0.9 / life)
        sparks.set(at + out * go[:, None] + np.stack((0 * up, 0 * up, np.maximum(0.05, size * 2.2 * up * ease(u) - 2.5 * t * t)), 1), size * 0.035 * np.maximum(0, 1 - u * (0.7 + 0.5 * fast)), t=t)
        if m:
            z = np.maximum(0.05, high * 3.4 * math.sqrt(size) * 1.5 * t - 4.9 * t * t)
            pos = at + away * size * 1.35 * float(ease(t * 0.8))
            pos[:, 2] = z
            stones.set(pos, size * 0.11 * big * (1 - ramp01(u, 0.9, 1.4)), t=t * float(1 - ramp01(t, 0.6, 1.2) * 0.8))
        if smoke:
            pos = at + drift * size * 1.15 * float(ease(u))
            pos[:, 2] += rise * size * 1.3 * float(ease(u * 0.8)) + 0.1
            puffs.set(pos, size * 0.23 * fat * min(1, 0.25 + t * 4) * max(0, 1 - max(0, u - 0.35) / 0.95) ** 0.7, t=0.15 * t)
        cracks.set(at + rays * (size * 0.6 * long * float(ease(t * 5)))[:, None] + (0, 0, 0.04), np.stack((0 * long + size * 0.03, 0 * long + 0.03, size * 0.6 * long * float(ease(t * 5))), 1) * max(0, 1 - u * 0.62), way=rays)
    fx(start, start + life * 1.6, update)


def trail(path, start, end, n, size, k, life=0.6, wide=0.5):
    """What a moving thing sheds: path(times) gives its places."""
    parts = [(Swarm(CLOUD, n // 2, k.flame, True), 1.5), (Swarm(OCTA, n, k.glow), 0.8)]
    data = [(s, f, np.sort(rng.random(s.n)) * (end - start), rng.normal(size=(s.n, 3)) * wide, rng.uniform(0.4, 1, s.n)) for s, f in parts]

    def update(t):
        for s, f, born, off, big in data:
            age = (t - born) / (life * big)
            alive = (age > 0) & (age < 1)
            s.set(path(born) + off * (0.35 + np.clip(age, 0, 1))[:, None], np.where(alive, size * f * big * (1 - np.clip(age, 0, 1)), 0), t=t)
    fx(start, end + life, update)


def bolt(ground, top, start, thick, k, times=3, forks=3):
    """Lightning, redrawn as it flickers."""
    n = 14 + forks * 4
    core, halo_ = Swarm(OCTA, n, k.white), Swarm(OCTA, n, k.veil)
    light = lamp(np.array(ground) + (0, -1, 2), k.rgb, 1)
    ways = []
    for _ in range(times):
        u = np.linspace(0, 1, 15)[:, None]
        p = np.array(top) + (np.array(ground) - np.array(top)) * u + rng.normal(size=(15, 3)) * np.sin(np.pi * u) * (0.045 * np.linalg.norm(np.array(top) - np.array(ground))) * (1, 1, 0.2)
        a, b, w = list(p[:-1]), list(p[1:]), [1.0] * 14
        for _ in range(forks):
            q, d = p[rng.integers(2, 11)], rng.normal(size=3) * (1, 0.6, 0) + (0, 0, -0.8)
            for j in range(4):
                e = q + (d + rng.normal(size=3) * 0.5) * np.linalg.norm(p[0] - p[-1]) * 0.05
                a.append(q), b.append(e), w.append(0.55 - 0.1 * j)
                q = e
        ways.append((np.array(a), np.array(b), np.array(w)))
    span = 0.09

    def update(t):
        a, b, w = ways[min(times - 1, int(t / span))]
        on = 1 if t % span < span * 0.7 or t < span else 0.25
        long = np.linalg.norm(b - a, axis=1) * 0.62
        core.set((a + b) / 2, np.stack((w * thick * on, w * thick * on, long), 1), way=b - a)
        halo_.set((a + b) / 2, np.stack((w * thick * 3.2 * on, w * thick * 3.2 * on, long * 1.1), 1), way=b - a)
        light.energy = 300 * thick * 60 * on
    fx(start, start + times * span, update)


def spikes(places, start, delay, sizes, mat, stay=9.0, lean=0.35):
    """Rock or ice that comes out of the ground: delay of each, size (width, height) of each."""
    n = len(places)
    s, way = Swarm(SPIKE, n, mat), rng.normal(size=(n, 3)) * lean + (0.15, 0, 1)
    places, delay, sizes = np.array(places, float), np.asarray(delay), np.array(sizes, float)

    def update(t):
        u = ease((t - delay) * 5) * (1 - ramp01(t, stay, stay + 0.4))
        s.set(places - (0, 0, 0.05), np.stack((sizes[:, 0] * np.minimum(1, u * 1.4), sizes[:, 0] * np.minimum(1, u * 1.4), sizes[:, 1] * u), 1), way=way)
    fx(start, start + stay + 0.4, update)


def crescent(path, start, end, size, k, tilt=0.0, keep=0.0):
    """A cutting wave: a moon of light that flies along path(t)."""
    a = np.linspace(-1.25, 1.25, 40)
    made = []
    for thin, mat in ((0.42, k.veil), (0.16, k.white)):
        out = np.stack((np.cos(a), 0 * a, np.sin(a)), 1)
        inn = np.stack((np.cos(a) - thin * np.cos(a * 1.2566) , 0 * a, np.sin(a)), 1)
        made.append(shape(np.concatenate((out, inn)), [(i, i + 1, i + 41, i + 40) for i in range(39)], mat))

    def update(t):
        u = t / (end - start)
        for ob in made:
            ob.location = path(t)
            ob.rotation_euler = (tilt, 0, 0)
            ob.scale = (size * min(1, 0.3 + 4 * u),) * 3
            ob.color = (1, 1, 1, min(1, (1 - u) * 3))
    fx(start, end + keep, update)


def cut(a, b, start, k, wide=0.09, life=0.45):
    """A slash left in the air, thin and very long."""
    s, v = Swarm(OCTA, 1, k.white), Swarm(OCTA, 1, k.veil)
    a, b = np.array(a, float), np.array(b, float)

    def update(t):
        u, long = t / life, np.linalg.norm(b - a) / 2
        grow, thin = float(ease(t * 12)), max(0, 1 - u) ** 1.5
        for q, f in ((s, 1), (v, 4)):
            q.set((a + (b - a) * grow / 2)[None], [[wide * f * thin, wide * f * thin, long * grow]], way=b - a)
    fx(start, start + life, update)


def fall(ob, start, hit, high, low, turn=(0.6, 1.1, 0.3)):
    """Something that comes from the sky, faster and faster. Returns its path."""
    high, low = np.array(high, float), np.array(low, float)
    path = lambda t: high + (low - high) * (np.clip(np.asarray(t, float) / (hit - start), 0, 1) ** 1.7)[..., None]

    def update(t):
        ob.location = path(t)
        ob.rotation_euler = [a * t for a in turn]
    fx(start, hit, update)
    return path


def boulder(size, mat, stretch=(1, 1, 1), rough=0.28, detail=3):
    v, f = ICO[detail]
    bump = sum(np.sin(v @ rng.normal(size=3) * q + rng.random() * 6) / q ** 0.8 for q in (2, 3, 4, 6, 8, 11))
    return shape(v * (1 + rough * bump * 0.5)[:, None] * size * np.array(stretch), f, mat)


# ================================================================================== THE POWERS
NEAR, FAR = np.array((6.0, 0, 0)), np.array((13.0, 0, 0))


def move_to(a, b, seconds):
    a, b = np.array(a, float), np.array(b, float)
    return lambda t: a + (b - a) * np.clip(np.asarray(t, float) / seconds, 0, 1)[..., None]


def lesser(name, k, go, hit):
    """Earthly grade: the element leaves the weapon and strikes one foe."""
    hand, chest, fly = np.array((1.3, 0, 1.4)), NEAR + (0, 0, 1.3), hit - go
    line = move_to(hand, chest, fly)
    if name in ("jian", "sabre", "scythe"):
        crescent(line, go, hit, 1.5, k, 0.35)
        trail(line, go, hit, 200, 0.1, k, wide=0.35)
    if name == "sabre":
        for i in range(3):
            bolt(NEAR + (0.6 * i - 0.5, 0.3 * i, 0), NEAR + (0.5, 1, 9), hit + 0.12 * i, 0.05, k)
    if name in ("scythe", "axe"):
        x = np.linspace(2, 7, 26)
        spikes(np.stack((x, rng.normal(size=26) * 0.35, 0 * x), 1), go, (x - 2) / 5 * fly, np.stack((0.12 + 0.05 * x * rng.random(26), 0.4 + 0.28 * x * rng.uniform(0.5, 1, 26)), 1), k.ice if name == "scythe" else k.rock)
    if name == "spear":
        rope, spiral = Rope(60, k.water), Rope(90, k.glow, 6)

        def jet(t):
            u, far = np.linspace(0, 1, 60), min(1, t / fly)
            back = float(ramp01(t, fly + 0.1, fly + 0.5))
            p = hand + (chest - hand) * (back + (far - back) * u)[:, None]
            rope.set(p, 0.24 * np.sin(np.pi * np.clip(u, 0.02, 0.98)) ** 0.5 * (1 - back))
            w = np.linspace(0, 1, 90)
            p = hand + (chest - hand) * (back + (far - back) * w)[:, None]
            a = w * 22 - t * 26
            spiral.set(p + np.stack((0 * a, np.cos(a), np.sin(a)), 1) * 0.42, 0.035 * (1 - back))
        fx(go, hit + 0.5, jet)
        trail(line, go, hit, 160, 0.09, k)
    if name == "bow":
        for i in (-1, 0, 1):
            end = chest + (0, 0.5 * i, 0.5 * i)
            arrow(move_to(hand, end, fly * 0.7), go, go + fly * 0.7, 0.9, k)
            trail(move_to(hand, end, fly * 0.7), go, go + fly * 0.7, 120, 0.07, k, 0.4, 0.12)
    if name == "gloves":
        root, parts = forge("gloves", 4, look=Look(k.rgb, 0))
        fresh.extend(parts)

        def punch(t):
            root.location, root.rotation_euler = line(t), (0, math.pi / 2, 0)
            root.scale = (1.5 + 3 * min(1, t / fly),) * 3
        fx(go, hit, punch)
        trail(line, go, hit, 180, 0.1, k, wide=0.6)
    if name == "dagger":
        for i in range(5):
            a, r = 0.5 + i * 1.26, 2.2
            way = np.array((math.cos(a), 0.3 * (-1) ** i, math.sin(a))) * r
            cut(chest - way, chest + way, go + 0.1 + 0.09 * i, k, 0.05)
    if name == "fan":
        n = 420
        s, born, off = Swarm(PETAL, n, k.glow), rng.random(n) * 0.5, rng.normal(size=(n, 3))

        def gust(t):
            u = np.clip((t - born) / 0.75, 0, 1)
            a = born * 30 + u * 9
            r = 0.2 + 1.3 * u
            p = hand + (chest - hand) * (u * 1.5)[:, None] + np.stack((0 * a, np.cos(a) * r, np.sin(a) * r * 0.9), 1) + off * 0.2
            s.set(p, 0.1 * np.sin(np.pi * u), t=t)
        fx(go, go + 1.3, gust)
    burst(NEAR + (0, 0, 0.6 if name != "axe" else 0), hit, 1.7, k)


def arrow(path, start, end, size, k):
    s, glow = Swarm(OCTA, 1, k.white), Swarm(OCTA, 1, k.veil)

    def update(t):
        way = path(end - start) - path(0)
        s.set(path(t)[None], [[size * 0.05, size * 0.05, size]], way=way)
        glow.set(path(t)[None], [[size * 0.18, size * 0.18, size * 1.5]], way=way)
    fx(start, end, update)


def greater(name, k, go, hit):
    """Celestial grade: something comes down from the sky."""
    up = np.array((34.0, 38, 46))
    if name in ("jian", "axe", "scythe"):                           # meteor, mountain, comet of ice
        if name == "jian":
            ob, size = boulder(5.2, k.rock), 10.5
        elif name == "axe":
            ob, size = boulder(5.0, k.rock, (1.15, 1.15, 0.9), 0.4), 10
            v = np.empty(len(ob.data.vertices) * 3)
            ob.data.vertices.foreach_get("co", v)
            v = v.reshape(-1, 3)
            v[:, :2] *= np.clip(0.25 + (v[:, 2:3] + 5) / 7, 0.12, 1.15)    # a peak upside down
            v[:, 2] = np.where(v[:, 2] < 0, v[:, 2] * 1.7, v[:, 2] * 0.7)
            ob.data.vertices.foreach_set("co", v.ravel())
            up = np.array((13.0, 4, 30))
        else:
            ob, size = boulder(4.0, k.ice, (0.8, 0.8, 1.5), 0.35, 2), 9
        path = fall(ob, go, hit, up, FAR + (0, 0, 1.5), (0.6, 1.1, 0.3) if name != "axe" else (0, 0, 0.25))
        trail(path, go, hit, 1900, 1.5 if name != "axe" else 0.35, k, 0.85 if name != "axe" else 0.5, 2.6 if name != "axe" else 3.2)
        burst(FAR, hit, size, k)
        if name != "jian":
            n = 90
            r, a = rng.uniform(1, 8, n), rng.random(n) * math.tau
            tall = (6.5 - 0.6 * r) * rng.uniform(0.5, 1, n)
            spikes(FAR + np.stack((r * np.cos(a), r * np.sin(a), 0 * a), 1), hit + 0.05, r * 0.05, np.stack((tall * 0.15, tall), 1), k.ice if name == "scythe" else k.rock, lean=0.3)
    if name == "spear":                                             # a dragon as long as a river
        body, fins, eyes = Rope(160, k.scales, 14), Swarm(PETAL, 110, k.glow), Swarm(OCTA, 2, k.white)
        horns = Swarm(OCTA, 8, k.glow)
        last = hit - go

        def at(u):
            u = np.asarray(u, float)
            a, near = 4.4 - u * 7.2, np.clip(u, 0, 1)
            r = 11 * (1 - near ** 2.2) + 0.2
            return FAR + np.stack((np.cos(a) * r, 3 + np.sin(a) * r * 0.9, 22 * (1 - near ** 2.6) + 0.5 + 1.1 * np.sin(u * 16) - np.clip(u - 1, 0, 1) * 40), 1)

        def swim(t):
            head = 0.12 + 0.88 * t / last
            u = np.linspace(head, head - 0.62, 160)
            p, w = at(u), np.linspace(0, 1, 160)
            r = 1.7 * np.where(w < 0.07, 0.3 + 11 * w, 1.1 - w) ** 0.8
            r = np.where(p[:, 2] < 0.1, 0, r)
            body.set(p, np.maximum(r, 0.01))
            i = np.linspace(8, 150, 110).astype(int)
            fins.set(p[i] + (0, 0, 1) * r[i][:, None] * 1.15, np.stack((0.4 * r[i], 0.4 * r[i], 0.9 * r[i]), 1), way=(p[i] - p[i - 4]) * -1 + (0, 0, 1.1))
            way = p[0] - p[3]
            way = way / (np.linalg.norm(way) + 1e-6)
            side = np.cross(way, (0, 0, 1.0))
            on = float(p[0][2] > 0.2)
            eyes.set(np.stack((p[4] + side * 1.1 + (0, 0, 0.9), p[4] - side * 1.1 + (0, 0, 0.9))), 0.4 * on)
            q = np.array([p[8] + side * s * 0.9 + (0, 0, 1.4) - way * d * 1.6 for s in (-1, 1) for d in (0, 0.7, 1.4, 2.1)])
            horns.set(q + np.array([side * s * d * 0.65 + np.array((0, 0, 0.55 * d)) for s in (-1, 1) for d in range(4)]), np.tile([[0.3, 0.3, 1.2]], (8, 1)) * on, way=np.array([-way + side * s * 0.45 + np.array((0, 0, 0.45)) for s in (-1, 1) for _ in range(4)]))
        fx(go, hit + 0.75, swim)
        trail(lambda t: at(0.12 + 0.88 * np.asarray(t) / last), go, hit, 900, 0.22, k, 0.9, 1.0)
        burst(FAR, hit, 8.5, k, rocks=False)
        n = 60
        wall, a, high = Swarm(ICO[2], n, k.water, True), np.arange(n) * math.tau / n, rng.uniform(0.6, 1, n)

        def wave(t):
            r = 9 * float(ease(t * 0.9))
            h = 4.2 * math.sin(min(math.pi, t * 2.1)) * high
            wall.set(FAR + np.stack((np.cos(a) * r, np.sin(a) * r, h * 0.35), 1), np.stack((0 * a + 0.75, 0 * a + 0.75, np.maximum(0.01, h)), 1), way=(0, 0, 1.0))
        fx(hit, hit + 1.5, wave)
    if name == "sabre":                                             # the storm gathers and falls in one pillar
        n = 130
        r, a, b = rng.uniform(1, 17, n) ** 1.0, rng.random(n) * math.tau, rng.uniform(1.2, 2.6, n)
        cloud = Swarm(CLOUD, n, k.smoke, True)

        def gather(t):
            u = float(ease(t * 0.9))
            w = a + 1.6 * t * 6 / (r + 4)
            cloud.set(FAR + np.stack((np.cos(w) * r * (2.2 - 1.2 * u), 4 + np.sin(w) * r * (2.2 - 1.2 * u), 15.5 + 0.14 * r), 1), np.stack((b, b, b * 0.55), 1) * u, way=(0, 0, 1.0))
        fx(go - 0.5, hit + 1.9, gather)
        for i in range(12):
            d = around(1)[0] * rng.uniform(4, 12)
            bolt(FAR + d, FAR + d * 0.5 + (0, 4, 15), go + 0.15 + 0.13 * i, 0.07 + 0.008 * i, k)
        beam, core = shape([(math.cos(q), math.sin(q), z) for z in (0, 1) for q in np.arange(24) * math.tau / 24], [(i, (i + 1) % 24, 24 + (i + 1) % 24, 24 + i) for i in range(24)], k.veil, True), shape([(math.cos(q), math.sin(q), z) for z in (0, 1) for q in np.arange(24) * math.tau / 24], [(i, (i + 1) % 24, 24 + (i + 1) % 24, 24 + i) for i in range(24)], k.white, True)

        def pillar(t):
            thin = max(0, 1 - t / 0.75) ** 0.6 * (1 + 0.12 * math.sin(t * 70))
            for ob, w in ((beam, 2.6), (core, 1.3)):
                ob.location, ob.scale = FAR + (0, 0, 16.5 * (1 - min(1, t * 14 + 0.3))), (w * thin, w * thin, 16.5 * min(1, t * 14 + 0.3))
                ob.color = (1, 1, 1, 1)
        fx(hit - 0.04, hit + 0.75, pillar)
        for i in range(8):
            d = around(1)[0] * 5.5
            bolt(FAR + d, FAR + d * 0.3 + (0, 2, 16), hit + 0.06 * i, 0.12, k)
        burst(FAR, hit, 8, k)
    if name == "bow":                                               # one arrow goes up, a thousand come down
        first = move_to((0.8, 0, 2), (16, 14, 34), 0.6)
        arrow(first, go, go + 0.6, 2.2, k)
        trail(first, go, go + 0.6, 300, 0.16, k, 0.6, 0.2)
        disc = [ring((0, 0, 0), q, 0.05, k.veil, "z") for q in (1, 0.8, 0.45)]

        def seal(t):
            for i, ob in enumerate(disc):
                ob.location, ob.color = (14, 5, 17), (1, 1, 1, 1)
                ob.scale, ob.rotation_euler = (10 * float(ease(t * 1.5)),) * 3, (0.12 * math.sin(3 * t + i), 0.12, t)
        fx(go + 0.6, hit + 1.2, seal)
        n = 900
        s, v = Swarm(OCTA, n, k.glow), Swarm(OCTA, n, k.veil)
        spot, born = FAR + around(n) * (9 * np.sqrt(rng.random(n)))[:, None], np.sort(rng.random(n)) ** 0.8 * 1.7
        lean = np.array((-1.5, -4.5, -17.0))

        def rain(t):
            u = np.clip((t - born) / 0.42, 0, 1)
            on = np.where((t > born) & (t - born < 0.6), 1.0, 0)
            p = spot - lean * (1 - u)[:, None]
            s.set(p, np.stack((0.05 * on, 0.05 * on, 0.95 * on), 1), way=lean)
            v.set(p - lean / 17 * 0.9, np.stack((0.14 * on, 0.14 * on, 1.9 * on), 1), way=lean)
        fx(hit - 0.75, hit + 1.6, rain)
        for i in range(9):
            burst(FAR + around(1)[0] * rng.uniform(1, 7.5), hit - 0.3 + 0.17 * i, 2.8, k, smoke=i % 2 == 0)
        burst(FAR, hit + 0.25, 7, k)
    if name == "gloves":                                            # the fist of a giant
        root, parts = forge("gloves", 4, look=Look(k.rgb, 0))
        fresh.extend(parts)

        def drop(t):
            u = t / (hit - go)
            here = np.array((13.0, 2, 24)) + (FAR + (0, 0, 1.2) - (13.0, 2, 24)) * (max(0, u - 0.45) / 0.55) ** 2.2
            root.location, root.rotation_euler = here, (math.pi, 0, 0.35)
            root.scale = (30 * float(ease(u * 2.4)),) * 3
            for ob in parts:
                ob.color = (1, 1, 1, float(1 - ramp01(t, hit - go + 0.35, hit - go + 0.8)))
            if u > 1:
                root.location = FAR + (0, 0, 1.2)
        fx(go, hit + 0.8, drop)
        for q in range(3):
            loop = ring((0, 0, 0), 1, 0.012, k.veil, "z")

            def crown(t, loop=loop, q=q):
                loop.location, loop.scale = (13, 2, 13 + 4 * q), (9 * float(ease(t * 1.4 - 0.15 * q)) + 0.01,) * 3
                loop.color = (1, 1, 1, 1)
            fx(go + 0.2, hit, crown)
        burst(FAR, hit, 9, k)
        burst(FAR, hit + 0.3, 6, k, smoke=False)
    if name == "dagger":                                            # blood moon, then the cuts all at once
        moon, edge = orb((0, 0, 0), 1, k.black, 4), orb((0, 0, 0), 1, k.veil, 4)

        def eclipse(t):
            u = float(ease(t * 1.1)) * (1 - float(ramp01(t, hit - go + 0.9, hit - go + 1.3)))
            for ob, w, y in ((moon, 9, 22), (edge, 10.6, 26)):
                ob.location, ob.scale = (17, y, 15), (w * u + 0.001,) * 3
                ob.color = (1, 1, 1, 1)
        fx(go - 0.5, hit + 1.3, eclipse)
        n = 700
        s, a, r, h, born = Swarm(OCTA, n, k.glow), rng.random(n) * math.tau, rng.uniform(3, 14, n), rng.uniform(0.3, 9, n), rng.random(n) * 0.8

        def close(t):
            u = np.clip((t - born) / 1.0, 0, 1) ** 2
            q = r * (1 - u)
            s.set(FAR + np.stack((np.cos(a + u * 2) * q, np.sin(a + u * 2) * q, h * (1 - 0.6 * u) + 0.4), 1), np.where((u > 0) & (u < 1), 0.09, 0), t=t)
        fx(go, hit, close)
        for i in range(26):
            a = rng.random() * math.pi
            way, mid = np.array((math.cos(a), rng.normal() * 0.1, math.sin(a) * 0.9)) * rng.uniform(5, 13), FAR + (rng.normal() * 3, 1 + rng.random() * 3, 2 + 4 * rng.random())
            cut(mid - way, mid + way, hit - 0.62 + 0.03 * i, k, 0.10, 0.75)
        burst(FAR, hit + 0.25, 8, k)
    if name == "fan":                                               # a whirlwind of petals up to the clouds
        n = 3200
        s, h, a, w = Swarm(PETAL, n, k.glow), rng.random(n), rng.random(n) * math.tau, rng.normal(size=n)
        ropes = [Rope(120, k.veil, 6) for _ in range(5)]
        dust, da = Swarm(CLOUD, 40, k.smoke, True), rng.random(40) * math.tau
        light = lamp(FAR + (0, 0, 6), k.rgb, 3)

        def spin(t):
            u, off = float(ease(t * 0.75)), float(ramp01(t, 2.6, 3.3))
            z = (h + 0.22 * t) % 1
            r = (0.9 + 6.5 * z ** 1.6) * (1 + 0.16 * w) * (1 + 2.2 * off)
            turn = a + t * (9 - 4.5 * z)
            lean = np.stack((np.sin(z * 3 + t * 1.5) * 1.6, np.cos(z * 2.4 + t) * 1.2, 0 * z), 1) * z[:, None]
            s.set(FAR + lean + np.stack((np.cos(turn) * r, np.sin(turn) * r, z * 21 * u), 1), 0.3 * u * (1 - off) * np.sin(np.pi * np.clip(z, 0.05, 0.98)) ** 0.4, t=t)
            v = np.linspace(0, 1, 120)
            for i, q in enumerate(ropes):
                b = i * math.tau / 5 + v * 9 + t * 8
                r = 0.8 + 6.2 * v ** 1.6
                q.set(FAR + np.stack((np.sin(v * 3 + t * 1.5) * 1.6 * v + np.cos(b) * r, np.cos(v * 2.4 + t) * 1.2 * v + np.sin(b) * r, v * 21 * u), 1), (0.1 + 0.3 * v) * u * (1 - off))
                q.ob.color = (1, 1, 1, 0.7)
            q = 2.4 + 1.5 * np.sin(da * 5)
            dust.set(FAR + np.stack((np.cos(da + 5 * t) * q, np.sin(da + 5 * t) * q, 0 * q + 0.5), 1), 0.9 * u * (1 - off), t=t)
            light.energy = 9000 * u * (1 - off)
        fx(go, go + 3.4, spin)
        burst(FAR, hit, 7, k, smoke=False)


def divine(name, k, go, hit):
    """Divine grade: the true shape of the weapon appears in the sky; when it strikes, the montage breaks the picture."""
    root, parts = forge(name, 4, look=Look(k.rgb, 0))
    fresh.extend(parts)
    tips = {"spear": 1.2, "bow": 0, "gloves": 0.15, "dagger": 0.6}
    size = {"gloves": 32, "dagger": 26, "fan": 19, "bow": 15, "spear": 12, "scythe": 12}.get(name, 14)

    def strike(t):
        begin = go - 0.7 - fx.lead
        t = t + begin
        seen, u = float(ease((t - begin) * 1.4)), float(ramp01(t, go, hit)) ** 1.8
        after = float(ramp01(t, hit + 2.6, hit + 3.2))
        for ob in parts:
            ob.color = (1, 1, 1, seen * (1 - after))
        root.scale = (size * (0.55 + 0.45 * seen),) * 3
        if name == "bow":
            root.location, root.rotation_euler = (-1 + 1.2 * u, 7, 6.5), (0, 0.12, 0)
        elif name in tips:                                          # comes down point first
            root.location = Vector((14, 6, 9 + tips[name] * size + 7 * (1 - u) ** 1 - 3 * (1 - u) - 7.5 * u))
            root.rotation_euler = (math.pi, 0, 0.3)
        else:                                                       # is brought down
            root.location = (5, 13, 2.5)
            root.rotation_euler = (0, -0.25 + 1.35 * u, 0)
    fx.lead = 0.3
    fx(go - 1.0, hit + 3.2, strike)
    n = 1300                                                        # everything is drawn to it
    s, a, r, h, born = Swarm(PETAL if name == "fan" else OCTA, n, k.glow), rng.random(n) * math.tau, rng.uniform(5, 26, n), rng.uniform(0, 18, n), rng.random(n) * 1.1

    def draw(t):
        u = np.clip((t - born) / 1.0, 0, 1)
        q = r * (1 - u ** 2)
        s.set(np.array((9.0, 8, 0)) + np.stack((np.cos(a + 2.5 * u) * q, np.sin(a + 2.5 * u) * q, h + (9 - h) * u ** 2), 1), 0.12 * np.sin(np.pi * u), t=t)
    fx(go - 1.5, hit, draw)
    m = 90                                                          # the ground comes off
    stones, spot, late, big = Swarm(ROCK, m, k.stone), FAR * (0.7, 1, 1) + around(m) * rng.uniform(2, 13, m)[:, None], rng.random(m), rng.uniform(0.1, 0.55, m)

    def lift(t):
        z = np.maximum(0, t - late) ** 1.6 * 2.6 * (1.2 - big)
        stones.set(spot + np.stack((0 * z, 0 * z, z - 0.3), 1), big * (1 - ramp01(t, 4.0, 4.4)), t=0.25 * t)
    fx(go - 1.6, hit + 2.75, lift)
    burst(FAR, hit - 0.05, 9, k)
    burst(FAR, hit + 2.7, 11, k)


# ================================================================================== THE FILM
class Kit:
    """Materials of the effects of an element."""

    def __init__(self, name, rgb):
        pale = {"spear": 0.25, "sabre": 0.3, "scythe": 0.35, "gloves": 0.15}.get(name, 0.12)
        self.rgb = rgb
        self.glow = surface(rgb, 0, 0.4, 1.5, mix(rgb, (1, 1, 1), pale))
        self.white = surface((1, 1, 1), 0, 0.4, 1.6, mix(rgb, (1, 1, 1), 0.72))
        self.veil = ghost(mix(rgb, (1, 1, 1), 0.08), 0.8, 1.2)
        self.flame = surface(rgb, 0, 1, 0.75, rgb)
        self.stone = surface((0.09, 0.085, 0.095), 0, 0.9)
        self.black = surface((0, 0, 0), 0, 1)
        self.smoke = surface({"spear": (0.6, 0.75, 0.85), "scythe": (0.75, 0.85, 0.9), "sabre": (0.07, 0.06, 0.11), "fan": (0.8, 0.5, 0.6)}.get(name, mix((0.10, 0.09, 0.09), rgb, 0.1)), 0, 1, 0.05, rgb)
        self.rock = molten(mix(rgb, (1, 1, 1), 0.1), size=4.5, wide=0.03 if name == "axe" else 0.05)
        self.ice = surface((0.35, 0.72, 0.95), 0.25, 0.08, 0.22, rgb)
        self.water = surface((0.04, 0.28, 0.75), 0.3, 0.08, 0.3, rgb)
        self.scales = surface((0.03, 0.25, 0.7), 0.6, 0.2, 0.35, rgb)


def hero():
    """The size of a player, in a robe. Returns the body, and the shoulder to turn."""
    skin, hair, robe, belt = surface((0.72, 0.45, 0.32), 0, 0.6), surface((0.02, 0.018, 0.025), 0, 0.5), surface((0.075, 0.08, 0.13), 0, 0.8), surface((0.5, 0.03, 0.04), 0, 0.6)
    white = surface((0.75, 0.74, 0.72), 0, 0.8)
    body = bpy.data.objects.new("hero", None)
    arms = [bpy.data.objects.new("arm", None) for _ in range(2)]
    for ob in (body, *arms):
        bpy.context.scene.collection.objects.link(ob)

    def part(low, high, mat, parent, waist=1.0):
        (a, b, c), (d, e, f) = low, high
        v = [(x if z == f else (a + d) / 2 + (x - (a + d) / 2) * waist, y if z == f else (b + e) / 2 + (y - (b + e) / 2) * waist, z) for z in (c, f) for x, y in ((a, b), (d, b), (d, e), (a, e))]
        ob = shape(v, [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], mat)
        edge = ob.modifiers.new("bevel", "BEVEL")
        edge.width, edge.segments = 0.025, 2
        ob.parent = parent
    for s in (-1, 1):
        part((-0.11, s * 0.13 - 0.1, 0), (0.11, s * 0.13 + 0.1, 0.75), robe, body)
    part((-0.15, -0.27, 0.35), (0.15, 0.27, 0.85), robe, body, 1.45)
    part((-0.13, -0.25, 0.8), (0.13, 0.25, 1.48), robe, body)
    part((0.10, -0.06, 0.85), (0.15, 0.06, 1.46), white, body)
    part((-0.15, -0.27, 0.84), (0.16, 0.27, 0.94), belt, body)
    part((-0.23, -0.23, 1.5), (0.23, 0.23, 1.95), skin, body)
    part((-0.26, -0.25, 1.62), (0.10, 0.25, 2.0), hair, body)
    part((-0.32, -0.12, 0.95), (-0.18, 0.12, 1.75), hair, body, 0.5)
    part((-0.12, -0.09, 1.98), (0.06, 0.09, 2.14), hair, body)
    for s, arm in zip((-1, 1), arms):
        arm.parent, arm.location = body, (0, s * 0.36, 1.4)
        part((-0.10, -0.1, -0.5), (0.10, 0.1, 0.1), robe, arm, 1.35)
        part((-0.07, -0.07, -0.68), (0.07, 0.07, -0.45), skin, arm)
    return body, arms


def golem(at, size, mat, light):
    boulder(0.75 * size, mat, (0.8, 1, 1.05), 0.3, 1).location = Vector(at) + Vector((0, 0, 1.15 * size))
    boulder(0.38 * size, mat, (1, 1, 0.9), 0.3, 1).location = Vector(at) + Vector((-0.12, 0, 2.15 * size))
    for s in (-1, 1):
        boulder(0.34 * size, mat, (0.8, 0.8, 1.7), 0.3, 1).location = Vector(at) + Vector((-0.1, s * 0.85, 1.0)) * size
        boulder(0.3 * size, mat, (0.9, 0.9, 1.5), 0.3, 1).location = Vector(at) + Vector((0, s * 0.35, 0.3)) * size
        orb(np.array(at) + np.array((-0.45, s * 0.14 - 0.12, 2.2)) * size, 0.06 * size, light, 2)


def country():
    """Broken plain between mountains."""
    n = 130
    g = np.linspace(-1, 1, n)
    x, y = np.meshgrid(np.sign(g) * np.abs(g) ** 1.6 * 170 + 10, np.sign(g) * np.abs(g) ** 1.6 * 170)
    r = np.hypot(x - 8, y)
    noise = sum(np.sin(x * a + y * b + c) / q for a, b, c, q in ((0.11, 0.07, 1, 1), (-0.06, 0.13, 2, 1), (0.21, -0.17, 4, 2), (0.4, 0.33, 0, 4), (0.9, -0.7, 3, 9)))
    z = np.clip((r - 34) / 60, 0, 1) ** 1.3 * (17 + 9 * noise) + np.random.default_rng(1).normal(size=x.shape) * (0.03 + 0.7 * np.clip((r - 30) / 50, 0, 1))
    z = np.where(r < 24, z * 0.4, z)
    ground = surface((0.13, 0.125, 0.15), 0, 0.95)
    shape(np.stack((x, y, z), 2).reshape(-1, 3), [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(n - 1) for i in range(n - 1)], ground)
    k = 160
    pebbles = Swarm(ROCK, k, surface((0.17, 0.165, 0.19), 0, 0.95))
    spot = np.array((7.0, 0, 0)) + around(k) * rng.uniform(2, 26, k)[:, None]
    pebbles.set(spot, rng.uniform(0.04, 0.3, k) * (np.abs(spot[:, 1]) > 1.2))
    fresh.clear()


SWING = ((-40, 10), (-172, 82), (-15, 15))                          # arm and wrist: at rest, raised, after the blow
POSES = {"spear": ((-30, 30), (35, -30), (-84, 82)), "bow": ((-60, 0), (-90, 0), (-90, 0)), "gloves": ((-40, 90), (35, 90), (-88, 90)),
         "dagger": ((-45, 30), (-140, 60), (-60, 70)), "fan": ((-40, 20), (-150, 60), (-70, 50))}


def film(name, folder, frames):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene, rgb = setup(FILM, 12), ELEMENTS[name]
    k = Kit(name, rgb)
    colours, power = sky((0.30, 0.20, 0.22), (0.10, 0.12, 0.24), (0.02, 0.03, 0.09))
    calm = [tuple(e.color) for e in colours.color_ramp.elements]
    country()
    body, arms = hero()
    fresh.clear()
    day = bpy.data.lights.new("day", "SUN")
    day.color, day.angle = (1, 0.88, 0.75), 0.05
    ob = bpy.data.objects.new("day", day)
    ob.rotation_euler = (math.radians(50), 0, math.radians(-35))
    scene.collection.objects.link(ob)
    aura = lamp((0.6, -1.6, 1.8), rgb, 0.4)
    fresh.clear()
    weapons, stone, evil = {}, surface((0.10, 0.095, 0.11), 0, 0.9), surface((1, 0.1, 0.05), 0, 0.5, 2)
    for clip, (_, grade, _, go, hit) in enumerate(CLIPS):
        fx.clip = clip
        parts = []
        for arm in arms if name == "gloves" else arms[:1]:
            root, some = forge(name, grade)
            root.parent, root.location, root.scale = arm, (0, 0, -0.6), ((1.15,) if name != "gloves" else (0.95,)) * 3
            weapons.setdefault(clip, []).append(root)
            parts += some
        fresh.extend(parts)
        fx(0, 99, lambda t: None)
        golems = [(NEAR, 1.0)] if clip == 0 else [(FAR + d, s) for d, s in (((0, 0, 0), 1.7), ((-2.6, 2.6, 0), 1.1), ((-2.4, -2.4, 0), 1.1), ((3, 3.5, 0), 1.2), ((3, -3.4, 0), 1.2))]
        for at, size in golems:
            golem(at, size, stone, evil)
        fx(0, hit + (0.12 if clip < 2 else 2.7), lambda t: None)
        (lesser, greater, divine)[clip](name, k, go, hit)
    view = eye((0, -9, 2), (4, 0, 1.5), 28)
    rest, high, low = POSES.get(name, SWING)
    for f in frames:
        clip = max(i for i, c in enumerate(CLIPS) if f >= c[0])
        first, grade, length, go, hit = CLIPS[clip]
        t = (f - first) / RATE
        a, b = float(ease(t / (go * 0.75))), float(ramp01(t, go - 0.16, go + 0.04)) ** 1.6
        arm, wrist = (r + (h - r) * a + (w - h) * b for r, h, w in zip(rest, high, low))
        if name == "bow" and clip:
            arm -= 38 * a
        step = 0.35 * b
        body.location, body.rotation_euler = (step, 0, 0.35 * a * (1 - b) if clip == 2 else 0), (0, math.radians(-6 * a + 14 * b), 0)
        arms[0].rotation_euler = (0, math.radians(arm), 0)
        arms[1].rotation_euler = (0, math.radians(25 * b - 20 if name != "bow" else -88), 0.25 if name == "bow" else 0)
        for root in weapons[clip]:
            root.rotation_euler = (0, math.radians(90 + wrist), 0)
        aura.energy = (15, 60, 160)[clip] * a * (1 - 0.6 * b)
        for c, start, end, update, objects in EFFECTS:
            on = c == clip and start <= t < end
            for ob in objects:
                ob.hide_render = not on
            if on:
                update(t - start)
        dark = 0 if clip == 0 else float(ramp01(t, 0.2, go)) * (0.62 if clip == 1 else 0.85) * (1 - 0.7 * float(ramp01(t, length - 0.9, length)))
        for e, c in zip(colours.color_ramp.elements, calm):
            e.color = (*mix(c[:3], tuple(0.16 * v for v in rgb), dark * 0.8), 1)
        power.default_value, day.energy = 1 - 0.45 * dark, 2.6 * (1 - 0.8 * dark)
        shake = 0
        for when, much in ((hit, (0.05, 0.4, 0.5)[clip]), (hit + 2.7 if clip == 2 else 99, 0.5)):
            if t >= when:
                shake += much * math.exp(-(t - when) * 3.5)
        move = Vector((math.sin(f * 2.9), 0, math.sin(f * 3.7 + 1))) * shake
        if clip == 0:
            aim(view, Vector((1.6, -8.2, 1.9)) + move, Vector((3.4, 0, 1.6)) + move * 0.6)
            view.data.lens = 28
        else:
            back = float(ease(t / hit))
            aim(view, Vector((-4.5 - 2.5 * back, -8.5 - 2 * back, 1.3)) + move, Vector((7, 1, 3 + 2.8 * back)) + move * 0.6)
            view.data.lens = 21
        scene.render.filepath = os.path.join(folder, name, f"{f:04}.png")
        bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    out, which, what, *wanted = sys.argv[sys.argv.index("--") + 1:]
    if what == "sheet":
        sheet(which, os.path.abspath(out))
    else:
        film(which, os.path.abspath(out), [int(f) for f in wanted] or [f for f in range(END) if not FROZEN[0] <= f < FROZEN[1]])
