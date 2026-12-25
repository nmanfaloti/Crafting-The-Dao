"""
Shows the movements of the fight in Blender, one after the other on the timeline, each under a marker with its name.
Run it from the Scripting tab, or let `show()` be called; it only touches the collection "Combat".
"""
import importlib
import os
import sys

import bpy
from mathutils import Quaternion

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import combat_rig as rig  # noqa: E402
import combat_anims as anims  # noqa: E402

GAP = 12                                                            # frames between two movements
PX = 1 / 16
SKIN, SHIRT, TROUSERS, SHOES, HAIR, STEEL, HILT = ((0.68, 0.45, 0.33), (0.10, 0.36, 0.40), (0.12, 0.10, 0.30), (0.10, 0.10, 0.11), (0.09, 0.05, 0.03),
                                                   (0.80, 0.86, 0.92), (0.45, 0.22, 0.06))
# bone: parent, joint in the parent, boxes (from, to, colour) around the joint
BODY = {
    "hips": (None, (0, 0, 0), []),
    "torso": ("hips", (0, 0, 0), [((-4, -2, 0), (4, 2, 12), SHIRT)]),
    "head": ("torso", (0, 0, 12), [((-4, -4, 0), (4, 4, 8), SKIN), ((-4.2, -4.2, 5.5), (4.2, 4.2, 8.3), HAIR), ((-4.2, -4.2, 1), (4.2, 0, 5.5), HAIR),
                                   ((-2.6, 3.9, 3), (-1.2, 4.1, 4), SHOES), ((1.2, 3.9, 3), (2.6, 4.1, 4), SHOES)]),
}
for side, x in (("r", 1), ("l", -1)):
    BODY["arm_" + side] = ("torso", (rig.SHOULDER_X * x, 0, rig.SHOULDER - rig.WAIST), [((-1 if x > 0 else -3, -2, -4), (3 if x > 0 else 1, 2, 2), SHIRT)])
    BODY["fore_" + side] = ("arm_" + side, (x, 0, -rig.UPPER_ARM), [((-1.97, -1.97, -6), (1.97, 1.97, 2), SKIN)])
    BODY["thigh_" + side] = ("hips", (rig.HIP_X * x, 0, 0), [((-2, -2, -6), (2, 2, 0), TROUSERS)])
    BODY["shin_" + side] = ("thigh_" + side, (0, 0, -rig.THIGH), [((-1.97, -1.97, -4), (1.97, 1.97, 2), TROUSERS), ((-2, -2, -6), (2, 2.2, -4), SHOES)])
BODY["weapon"] = ("fore_r", (0, 0, -rig.FOREARM), [((-0.5, -0.5, -4), (0.5, 0.5, 1.6), HILT), ((-0.7, -2, 1.6), (0.7, 2, 2.4), HILT), ((-0.25, -0.9, 2.4), (0.25, 0.9, 17), STEEL),
                                                   ((-0.25, -0.5, 17), (0.25, 0.5, 18.2), STEEL)])


def material(colour):
    name = "combat %.2f %.2f %.2f" % colour
    found = bpy.data.materials.get(name)
    if found is None:
        found = bpy.data.materials.new(name)
        found.use_nodes = True
        shader = next(n for n in found.node_tree.nodes if n.type == "BSDF_PRINCIPLED")
        shader.inputs["Base Color"].default_value = (*colour, 1)
        shader.inputs["Roughness"].default_value = 0.35 if colour == STEEL else 0.8
        found.diffuse_color = (*colour, 1)
    return found


def boxes(name, parts):
    verts, faces, slots, colours = [], [], [], []
    for low, high, colour in parts:
        if colour not in colours:
            colours.append(colour)
        n = len(verts)
        verts += [tuple((low, high)[(i >> a) & 1][a] * PX for a in range(3)) for i in range(8)]
        faces += [tuple(n + i for i in f) for f in ((0, 2, 3, 1), (4, 5, 7, 6), (0, 1, 5, 4), (2, 6, 7, 3), (0, 4, 6, 2), (1, 3, 7, 5))]
        slots += [colours.index(colour)] * 6
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(verts, [], faces)
    for colour in colours:
        mesh.materials.append(material(colour))
    mesh.polygons.foreach_set("material_index", slots)
    return mesh


def clear():
    group = bpy.data.collections.get("Combat")
    if group is None:
        group = bpy.data.collections.new("Combat")
        bpy.context.scene.collection.children.link(group)
    for thing in list(group.objects):
        bpy.data.objects.remove(thing, do_unlink=True)
    for marker in [m for m in bpy.context.scene.timeline_markers if m.name in anims.ANIMS or "/" in m.name]:
        bpy.context.scene.timeline_markers.remove(marker)
    return group


def curves(thing):
    action = thing.animation_data and thing.animation_data.action
    if not action:
        return []
    return [c for layer in action.layers for strip in layer.strips for bag in strip.channelbags for c in bag.fcurves]


def show(only=None):
    importlib.reload(rig)
    importlib.reload(anims)
    group, parts = clear(), {}
    for bone, (parent, joint, shape) in BODY.items():
        thing = bpy.data.objects.new("combat_" + bone, boxes(bone, shape) if shape else None)
        group.objects.link(thing)
        thing.rotation_mode = "QUATERNION"
        thing.location = [v * PX for v in joint]
        if parent:
            thing.parent = parts[parent]
        parts[bone] = thing
    scene, at, spans = bpy.context.scene, 1, {}
    scene.render.fps = anims.RATE
    shown = {**{name: anims.chained(names) for name, names in anims.COMBOS.items()}, **{name: anims.frames(name) for name in anims.ANIMS}}
    for name in only or shown:
        scene.timeline_markers.new(name, frame=at)
        poses = shown[name]
        for i, (rotations, shift) in enumerate(poses):
            for bone, q in rotations.items():
                parts[bone].rotation_quaternion = Quaternion(q)
                parts[bone].keyframe_insert("rotation_quaternion", frame=at + i)
            parts["hips"].location = [v * PX for v in rig.add((0, 0, rig.HIP), shift)]
            parts["hips"].keyframe_insert("location", frame=at + i)
        spans[name] = (at, at + len(poses) - 1)
        at += len(poses) + GAP
    for thing in parts.values():                                    # nothing in between: the next movement does not start from this one
        for curve in curves(thing):
            for key in curve.keyframe_points:
                key.interpolation = "CONSTANT"
    scene.frame_start, scene.frame_end = 1, at - GAP
    return spans


if __name__ == "__main__":
    print(show())
