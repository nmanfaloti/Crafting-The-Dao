"""
Films the forge in Blender: two strikes, then Water against Fire until everything explodes. The game plays the same
movements with its own effects (client/forge), this is the drawing of them.

    blender -b --factory-startup -P tools/models3d/forge_animation.py -- <output folder> [first frame] [last frame]
"""
import math
import os
import random
import sys
import types

import bpy
import numpy as np
from mathutils import Matrix, Vector

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.modules.setdefault("PIL", types.ModuleType("PIL"))              # voxel.py wants Pillow, only to write textures
sys.modules["PIL"].Image = getattr(sys.modules["PIL"], "Image", None)
import forge_shapes as shapes  # noqa: E402
from pixel_pots import blotch, colour  # noqa: E402

RATE = 30                                                           # frames a second; the game ticks 20 times
STRIKES = (24, 60, 96)                                              # frames when the hammer hits; the last ones go wrong
FUSE = 104                                                          # Water and Fire start to fight
BLAST = 134
END = 195
FIRE, WATER, SPIRIT, STEAM = (1.0, 0.36, 0.08), (0.16, 0.5, 1.0), (0.4, 0.85, 1.0), (0.75, 0.84, 0.9)
METAL = Vector((0.5, 0, 14 / 16))
at = lambda x, y, z=0.0: Matrix.Translation((x / 16, y / 16, z / 16))


def linear(c):
    return tuple(x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c)


def pixels():
    """The material of the shapes: the colour of each pixel, and its light."""
    m = bpy.data.materials.new("pixels")
    m.use_nodes = True
    n, link = m.node_tree.nodes, m.node_tree.links.new
    shade, c, p = n["Principled BSDF"], n.new("ShaderNodeVertexColor"), n.new("ShaderNodeAttribute")
    shade.inputs["Roughness"].default_value = 0.7
    c.layer_name, p.attribute_name = "tint", "power"
    link(c.outputs["Color"], shade.inputs["Base Color"])
    link(c.outputs["Color"], shade.inputs["Emission Color"])
    link(p.outputs["Fac"], shade.inputs["Emission Strength"])
    return m


def light_material(name, rgb, power, alpha=1.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    shade = m.node_tree.nodes["Principled BSDF"]
    shade.inputs["Base Color"].default_value = (*rgb, 1)
    shade.inputs["Emission Color"].default_value = (*rgb, 1)
    shade.inputs["Emission Strength"].default_value = power
    shade.inputs["Alpha"].default_value = alpha
    m.surface_render_method = "BLENDED" if alpha < 1 else "DITHERED"
    return m


def solid(name, v, mat, place=Matrix()):
    verts, tints, powers = [], [], []
    for (x, y, z), (c, e) in v.items():
        for axis in range(3):
            for d in (-1, 1):
                n = [x, y, z]
                n[axis] += d
                if tuple(n) in v:
                    continue
                a, b = [i for i in range(3) if i != axis]
                quad = []
                for s, t in ((0, 0), (1, 0), (1, 1), (0, 1)):
                    q = [x, y, z]
                    q[axis] += d > 0
                    q[a] += s
                    q[b] += t
                    quad.append(q)
                if (d > 0) == (axis == 1):
                    quad.reverse()
                verts += quad
                tints += [(*linear(c), 1)] * 4
                powers += [e * 0.3] * 4
    me = bpy.data.meshes.new(name)
    me.from_pydata([[i / 16 for i in q] for q in verts], [], [list(range(i, i + 4)) for i in range(0, len(verts), 4)])
    me.color_attributes.new("tint", "FLOAT_COLOR", "POINT").data.foreach_set("color", np.array(tints, "f").ravel())
    me.attributes.new("power", "FLOAT", "POINT").data.foreach_set("value", np.array(powers, "f"))
    me.materials.append(mat)
    ob = bpy.data.objects.new(name, me)
    ob.matrix_world = place
    bpy.context.collection.objects.link(ob)
    return ob


def cube(mat, size):
    """Cubes of the same size and material share their mesh, which is much faster to build."""
    name = f"cube {mat.name} {size}"
    me = bpy.data.meshes.get(name)
    if me is None:
        me = bpy.data.meshes.new(name)
        me.from_pydata([((i & 1) * size - size / 2, (i >> 1 & 1) * size - size / 2, (i >> 2) * size - size / 2) for i in range(8)], [],
                       [(0, 2, 3, 1), (4, 5, 7, 6), (0, 1, 5, 4), (2, 6, 7, 3), (0, 4, 6, 2), (1, 3, 7, 5)])
        me.materials.append(mat)
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    ob.scale = (0, 0, 0)
    return ob


def key(ob, path, value, frame):
    setattr(ob, path, value)
    ob.keyframe_insert(path, frame=frame)


def lamp(name, where, rgb, size):
    data = bpy.data.lights.new(name, "POINT")
    data.color, data.shadow_soft_size, data.energy = rgb, size, 0
    ob = bpy.data.objects.new(name, data)
    ob.location = where
    bpy.context.collection.objects.link(ob)
    return data


def throw(rng, mat, start, life, out, up, size, gravity=9.0):
    """A small cube thrown from the metal, that falls and dies out."""
    ob = cube(mat, size)
    angle, far = rng.random() * math.tau, out * (0.35 + 0.65 * rng.random())
    speed = Vector((math.cos(angle) * far, math.sin(angle) * far, up * (0.4 + 0.6 * rng.random())))
    life = int(life * (0.7 + 0.3 * rng.random()))
    key(ob, "scale", (0, 0, 0), start - 1)
    for f in range(0, life + 1, 2):
        t = f / RATE
        spot = METAL + speed * t - Vector((0, 0, gravity * t * t / 2))
        spot.z = max(spot.z, size / 2)
        key(ob, "location", spot, start + f)
        key(ob, "rotation_euler", (5 * t, 7 * t, 3 * t), start + f)
        key(ob, "scale", (1 - f / life,) * 3, start + f)


def ring(mat, start, life, far, z):
    bpy.ops.mesh.primitive_torus_add(major_radius=1, minor_radius=0.035, major_segments=16, minor_segments=4, location=(METAL.x, METAL.y, z))
    ob = bpy.context.object
    ob.data.materials.append(mat)
    key(ob, "scale", (0, 0, 0), start - 1)
    for f in range(0, life + 1, 3):
        t = f / life
        key(ob, "scale", (far * (1 - (1 - t) ** 2) + 0.05,) * 2 + (1 - t,), start + f)
    key(ob, "scale", (0, 0, 0), start + life + 1)


def puff(rng, mat, start, life, spread, rise, size):
    ob = cube(mat, size)
    angle, far = rng.random() * math.tau, spread * rng.random()
    way = Vector((math.cos(angle) * far, math.sin(angle) * far, rise * (0.6 + 0.4 * rng.random())))
    key(ob, "scale", (0, 0, 0), start - 1)
    for t in (0, 0.25, 0.6, 1):
        key(ob, "location", METAL + way * (0.35 + 0.65 * t), start + int(life * t))
        key(ob, "rotation_euler", (t * 2, t, t * 3), start + int(life * t))
        key(ob, "scale", (math.sin(math.pi * min(1, 0.15 + 0.85 * t)),) * 3, start + int(life * t))


def hammer_moves(ob):
    """Held at the end of its handle by the Qi of the smith; the same angles as SpiritAnvilRenderer."""
    aside = 0.44                                                    # to the right and a little to the front
    hand = Matrix.Translation((METAL.x + math.cos(aside), -math.sin(aside), 19 / 16)) @ Matrix.Rotation(-aside, 4, "Z")
    base = Matrix.Translation((0, 0, -19 / 16))
    for f in range(0, BLAST + 1):
        rest = 42 + 3 * math.sin(f * 0.08)
        lift = rest
        for hit in STRIKES:
            if hit - 5 <= f < hit - 3:
                lift = 42 + 24 * (f - hit + 5) / 2
            elif hit - 3 <= f <= hit:
                lift = 66 * (1 - ((f - hit + 3) / 3) ** 2)
            elif hit < f <= hit + 11:
                t = (f - hit) / 11
                lift = rest * t * t * (3 - 2 * t)
        ob.matrix_world = hand @ Matrix.Rotation(math.radians(90 + lift), 4, "Y") @ base
        ob.keyframe_insert("location", frame=f)
        ob.keyframe_insert("rotation_euler", frame=f)
    for f in range(BLAST, END + 1, 2):                              # thrown away
        t = (f - BLAST) / RATE
        key(ob, "location", (METAL.x + 1.6 * t, 0.9 * t - 0.4, max(0.2, 1.2 + 6.2 * t - 4.6 * t * t)), f)
        key(ob, "rotation_euler", (9 * t, 5 * t, 7 * t), f)


def film(folder, first, last):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene, rng, mat = bpy.context.scene, random.Random(4), pixels()
    solid("anvil", shapes.anvil(), mat, at(8, 0))
    solid("floor", {(x, y, -1): (colour("iron", (1.6 if x % 16 == 0 or y % 16 == 0 else 3.4) + 0.6 * blotch(x, y, 0, 2.2)), 0)
                    for x in range(-88, 80) for y in range(-48, 64)}, mat)
    for f in range(shapes.FRAMES):                                  # the flame of the hearth, a drawing every four frames
        ob = solid(f"hearth{f}", shapes.hearth(f), mat, at(-27, 6))
        for k in range(0, END + 1, 4):
            ob.hide_render = (k // 4) % shapes.FRAMES != f
            ob.keyframe_insert("hide_render", frame=k)

    blade = solid("blade", shapes.blade(hot=True), mat, at(8, 0, 13))
    mad = light_material("mad", WATER, 1.3)
    blue = solid("blue", shapes.blade(hot=True), mad, at(8, 0, 13))
    for ob, seen in ((blade, lambda f: f < BLAST and not (f >= FUSE and (f // 3) % 2)), (blue, lambda f: FUSE <= f < BLAST and (f // 3) % 2)):
        for f in range(0, END + 1):
            ob.hide_render = not seen(f)
            ob.keyframe_insert("hide_render", frame=f)
    for f in range(FUSE, BLAST):                                    # it trembles
        for ob in (blade, blue):
            key(ob, "location", (0.5 + 0.02 * math.sin(f * 7), 0.02 * math.sin(f * 5), 13 / 16), f)
    hammer_moves(solid("hammer", shapes.hammer(), mat))

    fire, water = light_material("fire", FIRE, 1.6), light_material("water", WATER, 1.6)
    spirit, steam = light_material("spirit", SPIRIT, 1.2), light_material("steam", STEAM, 0.15, 0.55)
    flash = lamp("flash", METAL + Vector((0, -0.3, 0.5)), FIRE, 0.3)
    key(flash, "energy", 6, 0)
    for n, hit in enumerate(STRIKES):
        spark = (fire, spirit, water)[n]
        for i in range((26, 44, 14)[n]):
            throw(rng, spark if i % 3 else fire, hit, 20, 2.4, 3.8, 0.05 if n != 1 else 0.06)
        ring(spark, hit, 14, (0.9, 1.6, 0.7)[n], METAL.z)
        key(flash, "energy", 6, hit - 1)
        key(flash, "color", (FIRE, SPIRIT, WATER)[n], hit)
        key(flash, "energy", (90, 170, 60)[n], hit)
        key(flash, "energy", 6, hit + 10)
    for i in range(34):
        puff(rng, steam, FUSE + rng.randrange(0, 26), 26, 0.5, 1.5, 0.16)
    key(flash, "color", WATER, FUSE)
    key(flash, "energy", 6, FUSE)
    key(flash, "energy", 160, BLAST - 1)
    key(flash, "color", WATER, BLAST - 1)
    key(flash, "color", FIRE, BLAST)
    key(flash, "energy", 1500, BLAST)
    key(flash, "energy", 0, BLAST + 22)
    for i in range(70):
        throw(rng, water if i % 3 == 0 else fire, BLAST, 48, 4.2, 7.5, 0.1)
    for i in range(46):                                             # the ball of fire, then the smoke
        puff(rng, fire if i % 4 else water, BLAST, 15, 1.5, 0.9, 0.42)
    for i in range(44):
        puff(rng, steam, BLAST + 4 + rng.randrange(0, 8), 52, 1.7, 2.2, 0.4)
    ring(fire, BLAST, 26, 5, 0.06)
    ring(water, BLAST + 4, 28, 4, 0.1)

    for where, power, tint, size in (((3.5, -4.5, 6), 300, (1, 0.95, 0.88), 2.5), ((-5, 3, 4), 170, (0.55, 0.68, 1), 3)):
        data = bpy.data.lights.new("area", "AREA")
        data.energy, data.color, data.size = power, tint, size
        ob = bpy.data.objects.new("area", data)
        ob.location = where
        ob.rotation_euler = (Vector((0, 0, 0.5)) - Vector(where)).to_track_quat("-Z", "Y").to_euler()
        bpy.context.collection.objects.link(ob)
    hearth = lamp("hearth", (-27 / 16, -0.5, 0.6), FIRE, 0.2)
    for f in range(0, END + 1, 5):
        key(hearth, "energy", 22 + 7 * rng.random(), f)
    world = bpy.data.worlds.new("world")
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs[0].default_value = (0.02, 0.025, 0.04, 1)
    world.node_tree.nodes["Background"].inputs[1].default_value = 1.6
    scene.world = world

    data = bpy.data.cameras.new("eye")
    data.lens = 48
    eye = bpy.data.objects.new("eye", data)
    scene.collection.objects.link(eye)
    scene.camera = eye
    place = Vector((2.6, -4.9, 2.7))
    eye.rotation_euler = (Vector((-0.1, 0.1, 0.95)) - place).to_track_quat("-Z", "Y").to_euler()
    for f in range(0, END + 1):                                     # it shakes when the hammer hits, and more when all explodes
        shake = sum(s * max(0, 1 - (f - hit) / long) ** 2 for hit, s, long in ((24, 0.02, 8), (60, 0.035, 9), (96, 0.02, 8), (BLAST, 0.16, 32)) if f >= hit)
        key(eye, "location", place + shake * Vector((math.sin(f * 2.9), 0, math.sin(f * 3.7 + 1))), f)

    scene.render.engine = "BLENDER_EEVEE"
    scene.eevee.taa_render_samples = 16
    scene.view_settings.view_transform = "Standard"
    scene.render.resolution_x, scene.render.resolution_y, scene.render.fps = 1280, 720, RATE
    scene.frame_start, scene.frame_end = first, last
    scene.render.filepath = os.path.join(folder, "")
    bpy.ops.render.render(animation=True)


if __name__ == "__main__":
    args = sys.argv[sys.argv.index("--") + 1:]
    film(os.path.abspath(args[0]), int(args[1]) if len(args) > 1 else 0, int(args[2]) if len(args) > 2 else END)
