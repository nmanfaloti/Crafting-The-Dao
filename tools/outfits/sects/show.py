"""
Pictures of the outfits of a sect, all ranks side by side, front and back:

    blender -b -P tools/outfits/sects/show.py -- <sect> <folder> [rank]
"""
import importlib
import math
import os
import sys

import bpy
from mathutils import Matrix, Vector

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import leaders
from tailor import PIVOTS, sheet

args = sys.argv[sys.argv.index("--") + 1:]
sect, folder, only = args[0], args[1], args[2:]
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
POSE = {"right_arm": (6, 0, -7), "left_arm": (-6, 0, 7), "right_leg": (-3, 0, -2), "left_leg": (4, 0, 2)}


def blender(p):
    return Vector((p[0], p[2], p[1])) / 16


def posed(part, p):
    if part not in POSE:
        return blender(p)
    x, y, z = (math.radians(a) for a in POSE[part])
    pivot = blender(PIVOTS[part])
    return Matrix.Rotation(-z, 3, "Y") @ Matrix.Rotation(-x, 3, "X") @ (blender(p) - pivot) + pivot


def person(name, boxes):
    size, picture, faces = sheet(boxes)
    image = bpy.data.images.new(name, size, size, alpha=True)
    flat = []
    for row in reversed(picture):
        for c in row:
            flat += [0, 0, 0, 0] if c is None else [c[0] / 255, c[1] / 255, c[2] / 255, 1]
    image.pixels = flat
    image.pack()
    points, polygons, uvs = [], [], []
    for part, corners, (x, y, w, h), *_ in faces:
        polygons.append(range(len(points), len(points) + 4))
        points += [posed(part, c) for c in corners]
        uvs += [((x + a * w) / size, 1 - (y + b * h) / size) for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(points, [], [list(p) for p in polygons])
    layer = mesh.uv_layers.new()
    for i, uv in enumerate(uvs):
        layer.data[i].uv = uv
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    t.nodes.clear()
    img, dif, clear, blend, out = (t.nodes.new(k) for k in ("ShaderNodeTexImage", "ShaderNodeBsdfDiffuse", "ShaderNodeBsdfTransparent", "ShaderNodeMixShader", "ShaderNodeOutputMaterial"))
    img.image, img.interpolation = image, "Closest"
    t.links.new(img.outputs[0], dif.inputs[0])
    t.links.new(img.outputs[1], blend.inputs[0])
    t.links.new(clear.outputs[0], blend.inputs[1])
    t.links.new(dif.outputs[0], blend.inputs[2])
    t.links.new(blend.outputs[0], out.inputs[0])
    mesh.materials.append(m)
    lit = m.copy()
    n = lit.node_tree.nodes
    shine = n.new("ShaderNodeEmission")
    shine.inputs[1].default_value = 2.2
    lit.node_tree.links.new(next(k for k in n if k.type == "TEX_IMAGE").outputs[0], shine.inputs[0])
    lit.node_tree.links.new(shine.outputs[0], next(k for k in n if k.type == "MIX_SHADER").inputs[2])
    mesh.materials.append(lit)
    for polygon, face in zip(mesh.polygons, faces):
        polygon.material_index = int(face[3])
    ob = bpy.data.objects.new(name, mesh)
    scene.collection.objects.link(ob)
    print("OUTFIT", name, len(boxes), "boxes", len(faces), "faces", size)
    return ob


def sun(turn, power, angle):
    data = bpy.data.lights.new("sun", "SUN")
    data.energy, data.angle = power, math.radians(angle)
    ob = bpy.data.objects.new("sun", data)
    ob.rotation_euler = [math.radians(a) for a in turn]
    scene.collection.objects.link(ob)


outfits = leaders.outfits(sect, importlib.import_module(sect))
ranks = [r for r in outfits if not only or r in only]
people = [person(f"{sect}_{r}", outfits[r]()) for r in ranks]
sun((48, 0, 28), 2.6, 12)
sun((60, 0, -60), 0.7, 40)
world = bpy.data.worlds.new("w")
scene.world = world
world.use_nodes = True
back = next(n for n in world.node_tree.nodes if n.type == "BACKGROUND")
back.inputs[0].default_value, back.inputs[1].default_value = (0.62, 0.68, 0.78, 1), 0.75
scene.render.engine = "CYCLES"
scene.cycles.samples = 14
scene.cycles.use_denoising = True
scene.view_settings.view_transform = "Standard"
ground = bpy.data.meshes.new("ground")
ground.from_pydata([(-40, -40, 0), (40, -40, 0), (40, 40, 0), (-40, 40, 0)], [], [(0, 1, 2, 3)])
floor = bpy.data.objects.new("ground", ground)
m = bpy.data.materials.new("ground")
m.use_nodes = True
next(n for n in m.node_tree.nodes if n.type == "BSDF_PRINCIPLED").inputs[0].default_value = (0.30, 0.33, 0.38, 1)
ground.materials.append(m)
scene.collection.objects.link(floor)
cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
scene.collection.objects.link(cam)
scene.camera = cam
cam.data.type = "ORTHO"
points = [v.co for ob in people for v in ob.data.vertices]
top, step = max(p.z for p in points), max(1.75, 2 * max(math.hypot(p.x, p.y) for p in points) + 0.1)
middle = max(1.06, top / 2)
cam.data.ortho_scale = max(2.6, step * len(ranks) + 0.35)
if len(ranks) == 1:                                        # some are taller and wider than others
    points = [v.co for v in people[0].data.vertices]
    top, wide = max(p.z for p in points), 2 * max(math.hypot(p.x, p.y) for p in points)
    cam.data.ortho_scale, middle = max(2.6, top + 0.35, wide + 0.1), max(1.06, top / 2)
scene.render.resolution_x, scene.render.resolution_y = (round(286 * step) * len(ranks), round(286 * max(2.6, top + 0.5))) if len(ranks) > 1 else (900, 1000)
for view, turn in (("front", 24), ("back", 180 - 24)):
    for i, ob in enumerate(people):
        ob.location.x = (i - (len(people) - 1) / 2) * step
        ob.rotation_euler.z = math.radians(turn)
    way = Vector((0, -1, 0.22)).normalized()
    cam.location = Vector((0, 0, middle)) + way * 20
    cam.rotation_euler = way.to_track_quat("Z", "Y").to_euler()
    scene.render.filepath = f"{folder}/{sect}_{'_'.join(only) + '_' if only else ''}{view}.png"
    bpy.ops.render.render(write_still=True)
