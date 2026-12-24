"""
Builds the models in a Blender without window:

    blender -b -P tools/models3d/run.py -- <model>... [--look <folder>] [--draft]

--look: also writes a picture of each model (detailed, and the light mesh of the game) in the folder;
--draft: only the picture of the detailed model, nothing is exported.
"""
import sys
import time

exec(open("D:/Projets/Crafting-The-Dao/tools/models3d/load.py").read(), globals())
args = sys.argv[sys.argv.index("--") + 1:]
folder = args[args.index("--look") + 1] if "--look" in args else None
draft = "--draft" in args
names = [a for i, a in enumerate(args) if not a.startswith("--") and (i == 0 or args[i - 1] != "--look")]


def use_gpu():
    prefs = bpy.context.preferences.addons["cycles"].preferences
    for kind in ("OPTIX", "CUDA", "HIP", "ONEAPI"):
        try:
            prefs.compute_device_type = kind
            prefs.get_devices()
            if any(d.type == kind for d in prefs.devices):
                for d in prefs.devices:
                    d.use = True
                return kind
        except TypeError:
            continue
    return "CPU"


def picture(path, objects, direction=(0.35, -1, 0.35), size=700):
    sc = scene()
    for ob in sc.objects:
        ob.hide_render = ob not in objects
    pts = [Vector(c) for ob in objects for c in ob.bound_box]
    lo, hi = (Vector([f(p[i] for p in pts) for i in range(3)]) for f in (min, max))
    d = Vector(direction).normalized()
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    sc.collection.objects.link(cam)
    cam.data.type = "ORTHO"
    cam.data.ortho_scale = (hi - lo).length * 0.92
    cam.location = (lo + hi) / 2 + d * 20
    cam.rotation_euler = d.to_track_quat("Z", "Y").to_euler()
    sc.camera = cam
    sc.render.resolution_x = sc.render.resolution_y = size
    sc.render.filepath = path
    bpy.ops.render.render(write_still=True)
    bpy.data.objects.remove(cam)


def baked(path, shift=(0, 0, 0)):
    """The exported mesh with its texture, unlit, as the game gets it."""
    bpy.ops.wm.obj_import(filepath=f"{ROOT}/models/mesh/{path}.obj")
    ob = bpy.context.object
    ob.location = shift
    bpy.ops.object.transform_apply(location=True, rotation=True)
    m = bpy.data.materials.new("baked")
    m.use_nodes = True
    t = m.node_tree
    t.nodes.clear()
    img = t.nodes.new("ShaderNodeTexImage")
    img.image = bpy.data.images.load(f"{ROOT}/textures/mesh/{path}.png", check_existing=False)
    e, o = t.nodes.new("ShaderNodeEmission"), t.nodes.new("ShaderNodeOutputMaterial")
    t.links.new(img.outputs[0], e.inputs[0])
    t.links.new(e.outputs[0], o.inputs[0])
    ob.data.materials.clear()
    ob.data.materials.append(m)
    return ob


# how bright models are baked, when not the usual
EXPOSURE = {"pill/purifying": 1.7}

print("DEVICE", use_gpu())
for name in names:
    t = time.time()
    build, output = MODELS[name]
    parts = build()
    sc = scene()
    sc.view_settings.view_transform = "Standard"
    if folder:
        sc.cycles.samples = 48
        picture(f"{folder}/{name}.png", [p.high for g in parts for p in g])
    if not draft:
        done = []
        for group, (path, size, extrusion, origin, far, *scale) in zip(parts, output):
            faces = export(path, group, size, extrusion, EXPOSURE.get(path, 1.0 if path.startswith("pill/") else 0.62), far, origin, *scale)
            print("EXPORTED", path, faces, "faces", round(time.time() - t), "s")
            done.append((path, origin))
        if folder:
            objects = [baked(path, origin) for path, origin in done]
            picture(f"{folder}/{name}_game.png", objects)
        for path, _ in done:
            if path.startswith("block/"):
                write_block(path, path[6:])
    print("DONE", name, round(time.time() - t), "s")
