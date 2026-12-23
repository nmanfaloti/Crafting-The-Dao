"""
Bakes the texture of the formed Bronze Cauldron (body + lid) and rewrites the UVs of its two models.

Every visible face gets its own place in the texture and is painted from where it is in the
cauldron, so motifs run on across cubes and around corners (friezes follow the outline of their
layer, with a period that divides it exactly: no seam, no stretching). Faces hidden inside other
cubes are dropped from the model.

Only the textures and UVs change: the cubes (shape, collision) stay as the Blender generator made
them. Run it again after regenerating the models.

    python tools/cauldron_models/bake_bronze.py
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from motifs import MEANDER, SCALES, square_spiral  # noqa: E402

# ----------------------------------------------------------------------------- PALETTE
HOLLOW = "#1A120D"       # creux, contours
DARKEST = "#2E2018"      # bronze très sombre
BASE = "#4F3622"         # bronze de base
WARM = "#7A5230"         # bronze chaud éclairé
EDGE = "#B07D45"         # reflets, arêtes usées
SILVER = "#8C8279"       # motifs en relief, métal argenté vieilli
SILVER_HI = "#B8ADA0"    # reflets argentés
# Lid: grey bronze, between the aged silver and the bronze
LID_DARK = "#3B322B"
LID = "#5E5248"
LID_LIGHT = SILVER
LID_HI = SILVER_HI

# ----------------------------------------------------------------------------- SETTINGS
ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "ctdmod")
MODELS = ["bronze_cauldron", "bronze_cauldron_lid"]
TEXTURE = "bronze_cauldron"
PX = 4                   # pixels per model unit (64 px per block)
ATLAS = 1024
PAD = 2                  # pixels repeated around each face against bleeding in mipmaps
CENTRE = 8.0
HIDDEN_KEY = "ctdmod_hidden_elements"   # ignored by Minecraft

# Layers of the pot (y0, y1, outer half-size, chamfer), as in the Blender generator
LAYERS = {"base": (-8, -6, 9, 3), "bottom": (-6, -3, 11.5, 4), "lower": (-3, -1, 13, 4),
          "belly": (-1, 6, 13.5, 5), "clouds": (6, 10, 13, 5), "upper": (10, 12, 11.5, 4),
          "shoulder": (12, 14, 9.5, 3), "neck": (14, 17, 7, 2), "lip": (17, 18, 7.5, 2),
          "lid_rim": (18, 20, 8, 3)}


def rgb(hex_colour):
    return tuple(int(hex_colour[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


# ----------------------------------------------------------------------------- GEOMETRY
FACES = ("north", "south", "west", "east", "up", "down")
NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0),
          "up": (0, 1, 0), "down": (0, -1, 0)}


def face_size(face, f, t):
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    return {"north": (dx, dy), "south": (dx, dy), "west": (dz, dy), "east": (dz, dy),
            "up": (dx, dz), "down": (dx, dz)}[face]


def point_on_face(face, f, t, fu, fv):
    """World point at (fu, fv) in 0..1 across the face, in Minecraft's UV orientation."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    lx, ly, lz = x1 - x0, y1 - y0, z1 - z0
    return {"north": (x1 - fu * lx, y1 - fv * ly, z0), "south": (x0 + fu * lx, y1 - fv * ly, z1),
            "west": (x0, y1 - fv * ly, z0 + fu * lz), "east": (x1, y1 - fv * ly, z1 - fu * lz),
            "up": (x0 + fu * lx, y1, z0 + fv * lz), "down": (x0 + fu * lx, y0, z1 - fv * lz)}[face]


def inside(p, f, t, eps=1e-4):
    return all(f[i] + eps < p[i] < t[i] - eps for i in range(3))


def hidden(face, f, t, others):
    """A face is hidden when points just outside it all fall inside other cubes."""
    n = NORMAL[face]
    for fu, fv in ((0.5, 0.5), (0.1, 0.1), (0.9, 0.1), (0.1, 0.9), (0.9, 0.9)):
        p = point_on_face(face, f, t, fu, fv)
        q = tuple(p[i] + n[i] * 0.01 for i in range(3))
        if not any(inside(q, f2, t2) for f2, t2 in others):
            return False
    return True


def outline(outer, chamfer):
    """Corners of a layer's outline (square with notched corners), going round once."""
    a, b, c = outer, outer - chamfer, CENTRE
    pts = [(-b, -a), (b, -a), (b, -b), (a, -b), (a, b), (b, b), (b, a), (-b, a), (-b, b), (-a, b), (-a, -b),
           (-b, -b)]
    return [(c + x, c + z) for x, z in pts]


def along_outline(x, z, outer, chamfer, tol=0.3):
    """Distance along the outline of the point (x, z), or None when it is not on the outline."""
    pts = outline(outer, chamfer)
    s = 0.0
    for (ax, az), (bx, bz) in zip(pts, pts[1:] + pts[:1]):
        length = abs(bx - ax) + abs(bz - az)
        if ax == bx and abs(x - ax) < tol and min(az, bz) - tol <= z <= max(az, bz) + tol:
            return s + abs(z - az)
        if az == bz and abs(z - az) < tol and min(ax, bx) - tol <= x <= max(ax, bx) + tol:
            return s + abs(x - ax)
        s += length
    return None


def period_for(perimeter_px, wanted):
    """The motif width closest to `wanted` that fits the outline a whole number of times."""
    return min((p for p in range(max(4, wanted - wanted // 2), wanted * 2) if perimeter_px % p == 0),
               key=lambda p: abs(p - wanted), default=wanted)


def h(a, b, seed=0):
    """Deterministic hash, for the patina placed in cells."""
    v = (a * 73856093) ^ (b * 19349663) ^ (seed * 83492791)
    return (v ^ (v >> 13)) & 0xFFFF


# ----------------------------------------------------------------------------- PARTS
def part_of(name):
    if "floor" in name:
        return "floor"
    for prefix, part in (("lid_rim", "lid_rim"), ("lid_key", "lid_key"), ("lid_", "lid"), ("finial", "finial"),
                         ("d_head", "dragon_head"), ("d_jaw", "dragon_head"), ("d_mane", "mane"),
                         ("d_horn", "horn"), ("d_", "dragon"), ("ring", "ring"), ("mask", "knee"),
                         ("shin", "shin"), ("paw", "paw")):
        if name.startswith(prefix):
            return part
    layer = name.split("_")[0]
    return layer if layer in LAYERS else "body"


class Px:
    """What a painter knows about one pixel."""

    def __init__(self, part, face, p, row, col, rows, cols, name, f, t):
        self.part, self.face, self.p = part, face, p
        self.row, self.col, self.rows, self.cols = row, col, rows, cols
        self.name, self.f, self.t = name, f, t
        self.side = face not in ("up", "down")

    @property
    def gx(self):
        """Horizontal pixel coordinate in the world, for patterns on faces that are not friezes."""
        x, _, z = self.p
        return int((x if self.face in ("north", "south", "up", "down") else z) * PX)

    @property
    def gy(self):
        x, y, z = self.p
        return int((z if self.face in ("up", "down") else -y) * PX)


def patina(px, colour, darker, lighter, cell=12, seed=0):
    """Sparse little streaks and spots of patina, placed in cells (not uniform noise)."""
    cx, cy = px.gx // cell, px.gy // cell
    v = h(cx, cy, seed)
    ox, oy = v % cell, (v >> 4) % cell
    dx, dy = px.gx - cx * cell, px.gy - cy * cell
    if v % 5 == 0 and dy == oy and ox <= dx < ox + 3:
        return darker
    if v % 5 == 1 and dy == oy and ox <= dx < ox + 2:
        return lighter
    return colour


def staged(levels, y_px, x_px):
    """Colour by height, in clear steps."""
    for top, colour in levels:
        if y_px >= top:
            return colour
    return levels[-1][1]


def frieze_s(px, layer):
    """Position along the layer's outline, in pixels, or None."""
    _, _, outer, chamfer = LAYERS[layer]
    s = along_outline(px.p[0], px.p[2], outer, chamfer)
    return None if s is None else int(s * PX)


def emboss(grid, r, c, line, bg, light, shadow):
    """Raised motif: lit top edge, shadow under it."""
    rows, cols = len(grid), len(grid[0])
    on = lambda rr, cc: 0 <= rr < rows and grid[rr][cc % cols] in (1, "X")
    if on(r, c):
        return light if not on(r - 1, c) else line
    if on(r - 1, c):
        return shadow
    return bg


SPIRAL = square_spiral(11)
BELLY_SPIRAL = square_spiral(9)


def paint(px):
    part, face, (x, y, z) = px.part, px.face, px.p
    y_px = int(y * PX)
    top_row = px.side and px.row == 0
    bottom_row = px.side and px.row == px.rows - 1
    is_pot_layer = part in LAYERS and part != "lid_rim"

    # Inside of the pot: soot
    if part == "floor":
        return patina(px, HOLLOW, HOLLOW, DARKEST, seed=1)
    if is_pot_layer and px.side and frieze_s(px, part) is None:
        return patina(px, HOLLOW if y < 6 else DARKEST, HOLLOW, DARKEST, seed=2)

    if part == "clouds":                                  # silver thunder spirals on very dark bronze
        if not px.side:
            return DARKEST
        s = frieze_s(px, part)
        perimeter = int(8 * LAYERS[part][2] * PX)
        period = period_for(perimeter, 14)
        r = int((LAYERS[part][1] - y) * PX)
        if r >= 14:
            return HOLLOW                                 # dark line at the bottom
        if r == 0:
            return BASE
        c = s % period
        grid_r = r - 1
        if c < 11 and grid_r < 11:
            # silver relief; only the top edge of the frieze catches the bright light
            return emboss(SPIRAL, grid_r, c, SILVER, DARKEST, SILVER_HI if grid_r == 0 else SILVER, HOLLOW)
        if grid_r == 10 or (grid_r == 11 and c >= 11):   # baseline joining the spirals
            return SILVER if grid_r == 10 else HOLLOW
        return DARKEST

    if part in ("base", "bottom", "lower", "belly", "upper", "shoulder"):
        levels = [(int(10 * PX), WARM), (int(4 * PX), BASE), (int(-1 * PX), BASE), (int(-3 * PX), DARKEST),
                  (-10 ** 6, DARKEST)]
        if not px.side:
            colour = BASE if y >= -1 else DARKEST
            return patina(px, colour, DARKEST if colour != DARKEST else HOLLOW, WARM)
        s = frieze_s(px, part)
        colour = staged(levels, y_px, s)
        if part == "base":
            colour = DARKEST
        if top_row:
            return EDGE if colour == WARM else WARM if colour == BASE else BASE
        if bottom_row:
            return HOLLOW
        if part == "belly":                               # discreet engraved spirals, tone on tone
            perimeter = int(8 * LAYERS[part][2] * PX)
            period = period_for(perimeter, 48)
            r = int((LAYERS[part][1] - y) * PX) - 8
            c = s % period - (period - 9) // 2
            if 0 <= r < 9 and 0 <= c < 9 and BELLY_SPIRAL[r][c]:
                return DARKEST
        dark = HOLLOW if colour == DARKEST else DARKEST
        return patina(px, colour, dark, EDGE if colour == WARM else WARM, seed=3)

    if part == "neck":
        if top_row:
            return EDGE
        if bottom_row:
            return HOLLOW
        return patina(px, DARKEST, HOLLOW, BASE, seed=4)
    if part == "lip":
        if not px.side:
            return WARM
        return EDGE if top_row else BASE

    if part == "lid_rim":                                 # grey-bronze lid with a running meander
        if not px.side:
            return patina(px, LID, LID_DARK, LID_LIGHT, seed=5)
        s = frieze_s(px, part)
        if s is None:
            return LID_DARK
        r = int((LAYERS[part][1] - y) * PX)
        if r == 0:
            return LID_HI
        if r >= 7:
            return LID_DARK
        if 1 <= r <= 5:
            m = MEANDER[r - 1][s % 8]
            if m == "X":
                return HOLLOW
            if r >= 2 and MEANDER[r - 2][s % 8] == "X":
                return LID_LIGHT                          # bevel under the incised line
        return LID
    if part in ("lid", "lid_key"):
        if top_row:
            return LID_HI
        if part == "lid_key" and px.side:
            return LID_LIGHT
        return patina(px, LID, LID_DARK, LID_LIGHT, seed=6)
    if part == "finial":                                  # near-black point, one light edge per facet
        if not px.side:
            return DARKEST
        return EDGE if top_row else HOLLOW

    if part == "dragon":                                  # dark bronze body with scales
        if not px.side:
            return patina(px, DARKEST, HOLLOW, BASE, seed=7)
        if top_row:
            return BASE
        sc = SCALES[px.gy % 6][px.gx % 8]
        return BASE if sc == "h" else DARKEST
    if part == "dragon_head":
        if px.side and face in ("north", "south"):
            west = x < CENTRE
            ex = px.f[0] + 1.0 if west else px.t[0] - 1.5
            if ex <= x < ex + 0.5 and px.t[1] - 1.5 <= y < px.t[1] - 1.0:
                return SILVER_HI                          # eye
            if ex <= x < ex + 0.5 and px.t[1] - 1.0 <= y < px.t[1] - 0.75:
                return HOLLOW                             # brow
        if top_row or face == "up":
            return WARM
        return patina(px, BASE, DARKEST, WARM, cell=8, seed=8)
    if part == "mane":
        if face == "up":
            return BASE
        return (HOLLOW, DARKEST, BASE)[px.gx % 3]
    if part == "horn":
        return EDGE if (top_row or face == "up") else DARKEST

    if part == "ring":
        if face == "up":
            return EDGE
        return WARM if top_row else DARKEST

    if part == "knee":                                    # beast mask: highlight on top
        if face == "up":
            border = px.row in (0, px.rows - 1) or px.col in (0, px.cols - 1)
            return EDGE if border else WARM
        if px.side and px.row < 2:
            return WARM
        return patina(px, DARKEST, HOLLOW, BASE, cell=8, seed=9)
    if part == "shin":
        if not px.side:
            return DARKEST
        return BASE if top_row else patina(px, DARKEST, HOLLOW, BASE, cell=8, seed=10)
    if part == "paw":                                     # three claws at the bottom
        if not px.side:
            return DARKEST
        if px.row >= px.rows - 4:
            third = max(1, px.cols // 3)
            k = px.col % third
            if k == 0:
                return HOLLOW
            if px.row == px.rows - 4:
                return WARM
            return DARKEST if k < third - 1 else HOLLOW
        return EDGE if top_row else DARKEST
    return BASE


# ----------------------------------------------------------------------------- BAKE
def main():
    models = {}
    faces = []
    for model in MODELS:
        path = os.path.join(ROOT, "models", "block", "formed", f"{model}.json")
        with open(path, encoding="utf-8") as fh:
            data = json.load(fh)
        # Cubes hidden on an earlier run are kept aside: they still hide the faces against them
        data["elements"] += data.pop(HIDDEN_KEY, [])
        models[model] = (path, data)
        boxes = [(e["from"], e["to"]) for e in data["elements"]]
        for i, element in enumerate(data["elements"]):
            f, t = element["from"], element["to"]
            others = boxes[:i] + boxes[i + 1:]
            element["faces"] = {}
            for face in FACES:
                if hidden(face, f, t, others):
                    continue
                w, hgt = face_size(face, f, t)
                cols, rows = max(1, round(w * PX)), max(1, round(hgt * PX))
                faces.append((rows, cols, model, element, face))

    # Shelf packing, tallest first
    faces.sort(key=lambda e: (-e[0], -e[1]))
    img = Image.new("RGBA", (ATLAS, ATLAS), rgb(HOLLOW))
    x = y = shelf = 0
    for rows, cols, model, element, face in faces:
        if x + cols + 2 * PAD > ATLAS:
            x, y, shelf = 0, y + shelf, 0
        if y + rows + 2 * PAD > ATLAS:
            raise SystemExit(f"texture full: {len(faces)} faces do not fit in {ATLAS}x{ATLAS}")
        u0, v0 = x + PAD, y + PAD
        part = part_of(element["name"])
        tile = [[None] * cols for _ in range(rows)]
        for r in range(rows):
            for c in range(cols):
                p = point_on_face(face, element["from"], element["to"], (c + 0.5) / cols, (r + 0.5) / rows)
                tile[r][c] = rgb(paint(Px(part, face, p, r, c, rows, cols, element["name"],
                                          element["from"], element["to"])))
        for r in range(-PAD, rows + PAD):
            for c in range(-PAD, cols + PAD):
                img.putpixel((u0 + c, v0 + r), tile[min(max(r, 0), rows - 1)][min(max(c, 0), cols - 1)])
        scale = 16 / ATLAS
        element["faces"][face] = {"uv": [round(u0 * scale, 5), round(v0 * scale, 5),
                                         round((u0 + cols) * scale, 5), round((v0 + rows) * scale, 5)],
                                  "texture": "#0"}
        x += cols + 2 * PAD
        shelf = max(shelf, rows + 2 * PAD)

    out = os.path.join(ROOT, "textures", "block", "formed", f"{TEXTURE}.png")
    img.save(out)
    for path, data in models.values():
        # A cube whose faces are all hidden draws nothing (Minecraft refuses a cube without faces)
        data[HIDDEN_KEY] = [dict(e, faces={}) for e in data["elements"] if not e["faces"]]
        data["elements"] = [e for e in data["elements"] if e["faces"]]
        data["texture_size"] = [ATLAS, ATLAS]
        with open(path, "w", encoding="utf-8", newline="\n") as fh:
            json.dump(data, fh, indent=2)
    print(f"{len(faces)} visible faces, atlas filled to row {y + shelf}/{ATLAS} -> {out}")


if __name__ == "__main__":
    main()
