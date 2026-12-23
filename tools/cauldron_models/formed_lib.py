# Shared helpers to build a formed cauldron in Blender and export it as a Minecraft block model.
# Coordinates are "world units" relative to the core block (0..16 = the core), y up.
import bpy, bmesh, json, math, random

RES = "D:/Projets/Crafting-The-Dao/src/main/resources/assets/ctdmod"
W = 32  # texture size (px); UV units 0..16 -> 2 px per unit
# Material regions in UV units (u0, v0, u1, v1)
REGIONS = {"main": (0, 0, 8, 8), "dark": (8, 0, 12, 4), "light": (12, 0, 16, 4),
           "accent": (8, 4, 12, 8), "accent2": (12, 4, 16, 8), "inner": (0, 8, 8, 16), "glow": (8, 8, 12, 12)}

def paint(name, pal):
    """pal: dict material -> (dark rgb, mid rgb, light rgb) 0..1"""
    random.seed(11)
    px = [[(0, 0, 0, 1)] * W for _ in range(W)]
    def lerp(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))
    def col(m, t):
        d, mi, li = pal[m]
        return (lerp(d, mi, t * 2) if t < 0.5 else lerp(mi, li, (t - 0.5) * 2)) + (1.0,)
    for m, (u0, v0, u1, v1) in REGIONS.items():
        for y in range(v0 * 2, v1 * 2):
            for x in range(u0 * 2, u1 * 2):
                lx, ly = x - u0 * 2, y - v0 * 2
                if m == "main":   # engraved scrolls
                    s = math.sin(lx * 0.8) * math.cos(ly * 0.8) + 0.6 * math.sin((lx + ly) * 0.5)
                    t = 0.55 + 0.15 * math.cos(lx * 0.4) + random.uniform(-0.04, 0.04)
                    t = 0.2 if s > 1.05 else 0.9 if s > 0.85 else t
                elif m == "inner":
                    t = 0.3 + 0.1 * random.random()
                elif m == "glow":
                    t = 0.7 + 0.3 * math.sin(lx + ly)
                else:
                    t = 0.5 + 0.1 * ((lx + ly) % 2) - 0.25 * (ly == (v1 - v0) * 2 - 1) + 0.25 * (ly == 0)
                px[y][x] = col(m, max(0, min(1, t)))
    img = bpy.data.images.get(name) or bpy.data.images.new(name, W, W, alpha=True)
    img.pixels = [c for y in range(W - 1, -1, -1) for x in range(W) for c in px[y][x]]
    img.filepath_raw = f"{RES}/textures/block/formed/{name}.png"
    img.file_format = 'PNG'
    import os; os.makedirs(f"{RES}/textures/block/formed", exist_ok=True)
    img.save()
    return img

def face_uv(m, w, h):
    u0, v0, u1, v1 = REGIONS[m]
    return [u0, v0, u0 + min(max(w, 0.5), u1 - u0), v0 + min(max(h, 0.5), v1 - v0)]

def build(name, cubes, img):
    """cubes: list of (name, from, to, material). Creates a preview collection."""
    col = bpy.data.collections.get(name)
    if col:
        for o in list(col.objects): bpy.data.objects.remove(o, do_unlink=True)
    else:
        col = bpy.data.collections.new(name); bpy.context.scene.collection.children.link(col)
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.use_nodes = True
    nt = mat.node_tree
    bsdf = next(n for n in nt.nodes if n.type == "BSDF_PRINCIPLED")
    tex = next((n for n in nt.nodes if n.type == "TEX_IMAGE"), None) or nt.nodes.new("ShaderNodeTexImage")
    tex.image = img; tex.interpolation = 'Closest'
    nt.links.new(tex.outputs[0], bsdf.inputs["Base Color"])
    S = 1 / 16
    for cname, f, t, m in cubes:
        me = bpy.data.meshes.new(cname); bm = bmesh.new()
        x0, y0, z0 = f; x1, y1, z1 = t
        v = {k: bm.verts.new((k[0] * S, k[2] * S, k[1] * S)) for k in
             [(x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]}
        uvl = bm.loops.layers.uv.new()
        F = {"north": ([(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)], x1-x0, y1-y0),
             "south": ([(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)], x1-x0, y1-y0),
             "west":  ([(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)], z1-z0, y1-y0),
             "east":  ([(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)], z1-z0, y1-y0),
             "up":    ([(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)], x1-x0, z1-z0),
             "down":  ([(x0,y0,z1),(x1,y0,z1),(x1,y0,z0),(x0,y0,z0)], x1-x0, z1-z0)}
        for corners, w, h in F.values():
            try: face = bm.faces.new([v[c] for c in corners])
            except ValueError: continue
            u0, v0, u1, v1 = face_uv(m, w, h)
            for loop, (uu, vv) in zip(face.loops, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]):
                loop[uvl].uv = (uu / 16, 1 - vv / 16)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        bm.to_mesh(me); bm.free()
        ob = bpy.data.objects.new(cname, me); col.objects.link(ob); me.materials.append(mat)
        ob["mc_from"] = list(f); ob["mc_to"] = list(t); ob["mc_mat"] = m

def export(name, scale=1.0):
    """Writes models/block/formed/<name>.json; world units are shrunk by `scale` around the core centre."""
    def mc(p): return [round(8 + (c - 8) / scale, 3) for c in p]
    elements = []
    for ob in bpy.data.collections[name].objects:
        f, t, m = list(ob["mc_from"]), list(ob["mc_to"]), ob["mc_mat"]
        w, h, d = t[0] - f[0], t[1] - f[1], t[2] - f[2]
        faces = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
        a, b = mc(f), mc(t)
        for i in range(3):
            assert -16.2 <= a[i] <= 32.2 and -16.2 <= b[i] <= 32.2, (ob.name, a, b)
        a = [max(-16, min(32, v)) for v in a]; b = [max(-16, min(32, v)) for v in b]
        elements.append({"name": ob.name, "from": a, "to": b,
                         "faces": {k: {"uv": face_uv(m, *wh), "texture": "#0"} for k, wh in faces.items()}})
    model = {"credit": "Crafting The Dao - modelled in Blender", "ambientocclusion": False, "texture_size": [W, W],
             "textures": {"0": f"ctdmod:block/formed/{name}", "particle": f"ctdmod:block/formed/{name}"},
             "elements": elements}
    import os; os.makedirs(f"{RES}/models/block/formed", exist_ok=True)
    with open(f"{RES}/models/block/formed/{name}.json", "w") as fh: json.dump(model, fh, indent=2)
    return len(elements)

def show_only(name):
    for c in bpy.context.scene.collection.children:
        c.hide_viewport = c.name != name; c.hide_render = c.name != name

# ---------------------------------------------------------------- v2: pots, lids, collision
def octagon(name, y0, y1, outer, inner, chamfer, mat, cx=8, cz=8):
    """A horizontal octagonal layer centred on (cx, cz); hollow (4 bars) when `inner` is given."""
    a0x, a1x, a0z, a1z = cx - outer, cx + outer, cz - outer, cz + outer
    c = chamfer
    if inner is None:
        return [(name + "_x", [a0x, y0, a0z + c], [a1x, y1, a1z - c], mat),
                (name + "_z", [a0x + c, y0, a0z], [a1x - c, y1, a1z], mat)] if c > 0 else \
               [(name, [a0x, y0, a0z], [a1x, y1, a1z], mat)]
    b0x, b1x, b0z, b1z = cx - inner, cx + inner, cz - inner, cz + inner
    return [(name + "_n", [a0x + c, y0, a0z], [a1x - c, y1, b0z], mat),
            (name + "_s", [a0x + c, y0, b1z], [a1x - c, y1, a1z], mat),
            (name + "_w", [a0x, y0, a0z + c], [b0x, y1, a1z - c], mat),
            (name + "_e", [b1x, y0, a0z + c], [a1x, y1, a1z - c], mat)]

def mirror_x(cubes):
    return [(n + "_mx", [16 - t[0], f[1], f[2]], [16 - f[0], t[1], t[2]], m) for n, f, t, m in cubes]

def mirror_z(cubes):
    return [(n + "_mz", [f[0], f[1], 16 - t[2]], [t[0], t[1], 16 - f[2]], m) for n, f, t, m in cubes]

def four(cubes):
    return cubes + mirror_x(cubes) + mirror_z(cubes) + mirror_z(mirror_x(cubes))

def export_as(collection, scale, texture, out):
    """Like export(), but for any collection, texture and output name."""
    def mc(p): return [round(8 + (c - 8) / scale, 3) for c in p]
    elements = []
    for ob in bpy.data.collections[collection].objects:
        f, t, m = list(ob["mc_from"]), list(ob["mc_to"]), ob["mc_mat"]
        w, h, d = t[0] - f[0], t[1] - f[1], t[2] - f[2]
        faces = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
        a, b = mc(f), mc(t)
        for i in range(3):
            assert -16.2 <= a[i] <= 32.2 and -16.2 <= b[i] <= 32.2, (ob.name, a, b)
        a = [max(-16, min(32, v)) for v in a]; b = [max(-16, min(32, v)) for v in b]
        elements.append({"name": ob.name, "from": a, "to": b,
                         "faces": {k: {"uv": face_uv(m, *wh), "texture": "#0"} for k, wh in faces.items()}})
    model = {"credit": "Crafting The Dao - modelled in Blender", "ambientocclusion": False, "texture_size": [W, W],
             "textures": {"0": f"ctdmod:block/formed/{texture}", "particle": f"ctdmod:block/formed/{texture}"},
             "elements": elements}
    import os; os.makedirs(f"{RES}/models/block/formed", exist_ok=True)
    with open(f"{RES}/models/block/formed/{out}.json", "w") as fh: json.dump(model, fh, indent=2)
    return len(elements)

def collision_boxes(collection):
    """Body cubes as boxes in blocks, relative to the core's corner."""
    return [[round(v / 16, 4) for v in list(ob["mc_from"]) + list(ob["mc_to"])]
            for ob in bpy.data.collections[collection].objects]

def write_tier(tier_file, name, lid_open_blocks, scale, boxes):
    path = f"D:/Projets/Crafting-The-Dao/src/main/resources/data/ctdmod/ctdmod/cauldron_tier/{tier_file}.json"
    with open(path) as fh: tier = json.load(fh)
    tier["formed_model"] = {"body": f"ctdmod:block/formed/{name}", "lid": f"ctdmod:block/formed/{name}_lid",
                            "lid_open": lid_open_blocks, "scale": scale}
    tier["collision"] = boxes
    with open(path, "w", newline="\n") as fh: json.dump(tier, fh, indent=2); fh.write("\n")

def make_cauldron(name, tier_file, body, lid, pal, lid_open_blocks, scale=1.0):
    img = paint(name, pal)
    build(name, body, img)
    build(name + "_lid", lid, img)
    for c in bpy.context.scene.collection.children:
        keep = c.name in (name, name + "_lid")
        c.hide_viewport = not keep; c.hide_render = not keep
    n_body = export_as(name, scale, name, name)
    n_lid = export_as(name + "_lid", scale, name, name + "_lid")
    boxes = collision_boxes(name)
    write_tier(tier_file, name, lid_open_blocks, scale, boxes)
    return n_body, n_lid, len(boxes)

# ---------------------------------------------------------------- v3: no holes, no overlapping faces
def octagon(name, y0, y1, outer, inner, chamfer, mat, cx=8, cz=8):
    """An octagonal layer cut into boxes that never overlap. Hollow when `inner` is given; the
    chamfer is limited so that the wall stays at least 1 unit thick (no hole at the corners)."""
    c = chamfer if inner is None else max(0, min(chamfer, outer - inner - 1))
    xs = sorted({cx - outer, cx - outer + c, cx + outer - c, cx + outer} |
                ({cx - inner, cx + inner} if inner is not None else set()))
    def inside(x, z):
        dx, dz = abs(x - cx), abs(z - cz)
        if dx > outer or dz > outer or (dx > outer - c and dz > outer - c):
            return False
        if inner is None or dx > inner or dz > inner:
            return True
        # the opening has cut corners too, so that the narrower layer above always covers it
        return dx > inner - hole_c and dz > inner - hole_c
    hole_c = 0 if inner is None else max(c, 2)
    if inner is not None:
        xs = sorted(set(xs) | {cx - inner + hole_c, cx + inner - hole_c})
    cells = [(x0, x1, z0, z1) for x0, x1 in zip(xs, xs[1:]) for z0, z1 in zip(xs, xs[1:])
             if inside((x0 + x1) / 2, (z0 + z1) / 2)]
    # merge cells of the same column into strips
    cols = {}
    for x0, x1, z0, z1 in sorted(cells):
        strips = cols.setdefault((x0, x1), [])
        if strips and strips[-1][1] == z0:
            strips[-1][1] = z1
        else:
            strips.append([z0, z1])
    out = []
    for i, ((x0, x1), strips) in enumerate(sorted(cols.items())):
        for j, (z0, z1) in enumerate(strips):
            out.append((f"{name}_{i}_{j}", [x0, y0, z0], [x1, y1, z1], mat))
    return out

def separate(cubes, step=0.02):
    """Cubes that overlap another one are grown by a hair so that no two faces lie in the same
    place (which flickers in game)."""
    done, grow = [], []
    for n, f, t, m in cubes:
        # touching counts too: a grown neighbour would otherwise overlap it face to face
        near = [g for (_, f2, t2, _), g in zip(done, grow)
                if all(min(t[i], t2[i]) - max(f[i], f2[i]) > -1e-6 for i in range(3))
                and sum(min(t[i], t2[i]) - max(f[i], f2[i]) > 1e-6 for i in range(3)) >= 2]
        overlapping = [g for (_, f2, t2, _), g in zip(done, grow)
                       if all(min(t[i], t2[i]) - max(f[i], f2[i]) > 1e-6 for i in range(3))]
        e = (max(near) + step) if overlapping or any(g > 0 for g in near) else 0.0
        grow.append(e)
        done.append((n, [v - e for v in f], [v + e for v in t], m))
    return done

_make_cauldron_v2 = make_cauldron
def make_cauldron(name, tier_file, body, lid, pal, lid_open_blocks, scale=1.0):
    return _make_cauldron_v2(name, tier_file, separate(body), separate(lid), pal, lid_open_blocks, scale)

# ---------------------------------------------------------------- v4: world-anchored UVs, round hollow pots
W = 256                      # texture px; 16 UV units -> 1 UV unit = 16 px; 1 model unit = 2 px = 1/8 UV
UPM = 1 / 8                  # UV units per model unit
REGIONS = {"main": (0, 0, 8, 8), "accent": (8, 0, 16, 4), "accent2": (8, 4, 16, 8), "dark": (0, 8, 8, 12),
           "light": (0, 12, 8, 16), "inner": (8, 8, 12, 12), "glow": (12, 8, 16, 12)}
PERIOD = {"main": 8, "accent": 8, "accent2": 4}   # motif period in model units; others 8
def period(m): return PERIOD.get(m, 8)

def face_uv_world(m, face, f, t):
    """UV of a face taken from where it is in the model, so motifs run on across cubes."""
    x0, y0, z0 = f; x1, y1, z1 = t
    a, b, w, h = {"north": (-x1, -y1, x1 - x0, y1 - y0), "south": (x0, -y1, x1 - x0, y1 - y0),
                  "west": (z0, -y1, z1 - z0, y1 - y0), "east": (-z1, -y1, z1 - z0, y1 - y0),
                  "up": (x0, z0, x1 - x0, z1 - z0), "down": (x0, -z1, x1 - x0, z1 - z0)}[face]
    ru0, rv0, ru1, rv1 = REGIONS[m]
    P = period(m)
    u0 = ru0 + (a % P) * UPM; v0 = rv0 + (b % P) * UPM
    u1 = min(ru1, u0 + max(w, 0.25) * UPM); v1 = min(rv1, v0 + max(h, 0.25) * UPM)
    return [round(u0, 4), round(v0, 4), round(u1, 4), round(v1, 4)]

def paint(name, pal):
    """The real texture is painted by detailed_textures.py; Blender only loads it for the preview."""
    path = f"{RES}/textures/block/formed/{name}.png"
    img = bpy.data.images.get(name)
    if img is None:
        import os
        img = bpy.data.images.load(path) if os.path.exists(path) else bpy.data.images.new(name, W, W)
        img.name = name
    img.filepath = path
    try: img.reload()
    except Exception: pass
    return img

def build(name, cubes, img):
    col = bpy.data.collections.get(name)
    if col:
        for o in list(col.objects): bpy.data.objects.remove(o, do_unlink=True)
    else:
        col = bpy.data.collections.new(name); bpy.context.scene.collection.children.link(col)
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.use_nodes = True
    nt = mat.node_tree
    bsdf = next(n for n in nt.nodes if n.type == "BSDF_PRINCIPLED")
    tex = next((n for n in nt.nodes if n.type == "TEX_IMAGE"), None) or nt.nodes.new("ShaderNodeTexImage")
    tex.image = img; tex.interpolation = 'Closest'
    nt.links.new(tex.outputs[0], bsdf.inputs["Base Color"])
    S = 1 / 16
    for cname, f, t, m in cubes:
        me = bpy.data.meshes.new(cname); bm = bmesh.new()
        x0, y0, z0 = f; x1, y1, z1 = t
        v = {k: bm.verts.new((k[0] * S, k[2] * S, k[1] * S)) for k in
             [(x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]}
        uvl = bm.loops.layers.uv.new()
        F = {"north": [(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)], "south": [(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)],
             "west": [(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)], "east": [(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)],
             "up": [(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)], "down": [(x0,y0,z1),(x1,y0,z1),(x1,y0,z0),(x0,y0,z0)]}
        for fname, corners in F.items():
            try: face = bm.faces.new([v[c] for c in corners])
            except ValueError: continue
            u0, v0, u1, v1 = face_uv_world(m, fname, f, t)
            for loop, (uu, vv) in zip(face.loops, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]):
                loop[uvl].uv = (uu / 16, 1 - vv / 16)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        bm.to_mesh(me); bm.free()
        ob = bpy.data.objects.new(cname, me); col.objects.link(ob); me.materials.append(mat)
        ob["mc_from"] = list(f); ob["mc_to"] = list(t); ob["mc_mat"] = m

def export_as(collection, scale, texture, out):
    def mc(p): return [round(8 + (c - 8) / scale, 3) for c in p]
    elements = []
    for ob in bpy.data.collections[collection].objects:
        f, t, m = list(ob["mc_from"]), list(ob["mc_to"]), ob["mc_mat"]
        a, b = mc(f), mc(t)
        for i in range(3):
            assert -16.2 <= a[i] <= 32.2 and -16.2 <= b[i] <= 32.2, (ob.name, a, b)
        a = [max(-16, min(32, v)) for v in a]; b = [max(-16, min(32, v)) for v in b]
        elements.append({"name": ob.name, "from": a, "to": b,
                         "faces": {k: {"uv": face_uv_world(m, k, f, t), "texture": "#0"}
                                   for k in ("north", "south", "east", "west", "up", "down")}})
    model = {"credit": "Crafting The Dao - modelled in Blender", "ambientocclusion": False, "texture_size": [W, W],
             "textures": {"0": f"ctdmod:block/formed/{texture}", "particle": f"ctdmod:block/formed/{texture}"},
             "elements": elements}
    with open(f"{RES}/models/block/formed/{out}.json", "w") as fh: json.dump(model, fh, indent=2)
    return len(elements)

def _oct(dx, dz, h, ch):
    return dx < h and dz < h and not (dx > h - ch and dz > h - ch)

def pot(layers, wall, cx=8, cz=8):
    """A pot from layers (name, y0, y1, outer, chamfer, mat, hollow), bottom to top. Each hollow layer
    is a ring whose opening follows its own outline `wall` inside, and stays under the layer above
    (1 unit inside it), so the inside is round and nothing shows through from above. The first
    hollow layer gets a 1-unit floor."""
    out, floor_done = [], False
    for i, (name, y0, y1, o, c, m, hollow) in enumerate(layers):
        holes = []
        if hollow:
            holes.append((o - wall, max(0, round((c - 0.6 * wall) * 2) / 2)))
            if i + 1 < len(layers):
                _, _, _, o2, c2, _, _ = layers[i + 1]
                holes.append((o2 - 1, c2))
        ths = {o, o - c} | {h for h, _ in holes} | {h - ch for h, ch in holes}
        xs = sorted({cx + s * v for v in ths for s in (-1, 1)})
        def ring(dx, dz):
            if not _oct(dx, dz, o, c): return False
            return not (holes and all(_oct(dx, dz, h, ch) for h, ch in holes))
        def opening(dx, dz):
            return bool(holes) and all(_oct(dx, dz, h, ch) for h, ch in holes)
        def cells(pred):
            cols = {}
            for xa, xb in zip(xs, xs[1:]):
                for za, zb in zip(xs, xs[1:]):
                    if pred(abs((xa + xb) / 2 - cx), abs((za + zb) / 2 - cz)):
                        st = cols.setdefault((xa, xb), [])
                        if st and st[-1][1] == za: st[-1][1] = zb
                        else: st.append([za, zb])
            return [((xa, xb), z) for (xa, xb), sts in sorted(cols.items()) for z in sts]
        if hollow and not floor_done:
            for k, ((xa, xb), (za, zb)) in enumerate(cells(opening)):
                out.append((f"{name}_floor_{k}", [xa, y0, za], [xb, y0 + 1, zb], "inner"))
            floor_done = True
        for k, ((xa, xb), (za, zb)) in enumerate(cells(ring)):
            out.append((f"{name}_{k}", [xa, y0, za], [xb, y1, zb], m))
    return out
