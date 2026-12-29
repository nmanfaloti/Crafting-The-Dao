"""Builds the herbalist's field, once for each kind of village.

    python tools/village/herb_field.py

x = 0 is the street. The stall stands in front, then come the fenced beds on both sides of a channel, and at the back an
open shed where the herbalist sleeps. The stall claims all the herbs that grow there, see HerbStallEntity.
"""
from structure import OUT, jigsaw, save

SX, SY, SZ = 12, 6, 9
MID = 4
BEDS_X, BEDS_Z = (3, 4, 6, 7), (1, 2, 3, 5, 6, 7)
CHANNEL = 5


def wood(w, bed, **more):
    return dict(dict(plank=f"{w}_planks", log=f"stripped_{w}_log", fence=f"{w}_fence", slab=f"{w}_slab", path="dirt_path", edge=f"stripped_{w}_log",
                     step="cobblestone_stairs", bed=f"{bed}_bed"), **more)


STYLES = {
    "plains": wood("oak", "green", slab="dark_oak_slab"),
    "desert": wood("jungle", "cyan", path="smooth_sandstone", edge="cut_sandstone", step="sandstone_stairs"),
    "savanna": wood("acacia", "orange"),
    "snowy": wood("spruce", "blue"),
    "taiga": wood("spruce", "green"),
}
# Row by row, what grows at first and for how many centuries: . is bare
HERBS = {"g": "ginseng", "m": "millennial_ginger", "d": "spirit_dew_grass"}
PLANTED = ("g0 g1 d0 d1", "g1 .. d1 d0", "m0 m1 g0 ..", "m1 g0 d0 g1", ".. m0 d1 d0", "g1 m1 .. g0")


def build(style, m):
    blocks = {}

    def put(x, y, z, name, nbt=None, **props):
        blocks[x, y, z] = (f"minecraft:{name}" if ":" not in name else name, props, nbt)

    def log(x, y, z, name, axis):
        put(x, y, z, name, **({"axis": axis} if name.endswith("_log") else {}))

    def lantern(x, y, z, hanging):
        put(x, y, z, "lantern", hanging=hanging, waterlogged="false")

    for x in range(1, SX):
        for z in range(SZ):
            for y in range(1, SY):
                put(x, y, z, "air")
            put(x, 0, z, m["path"] if x < 9 else m["plank"])

    # The beds, their edge, and the channel with a plank across
    for x in range(2, 9):
        for z in (0, SZ - 1):
            log(x, 0, z, m["edge"], "x")
    for x in (2, 8):
        for z in range(1, SZ - 1):
            if z != MID:
                log(x, 0, z, m["edge"], "z")
    for z in range(1, SZ - 1):
        if z == MID:
            put(CHANNEL, 0, z, m["plank"])
            continue
        put(CHANNEL, 0, z, m["slab"], type="bottom", waterlogged="true")  # its floor: the ground below may be hollow
        for column, x in enumerate(BEDS_X):
            put(x, 0, z, "farmland", moisture="7")
            herb, age = PLANTED[BEDS_Z.index(z)].split()[column]
            if herb != ".":
                put(x, 1, z, f"ctdmod:{HERBS[herb]}", age=age)

    # Fences, open on the path; a lantern on each corner keeps the channel from freezing
    fenced = {(x, z) for x in range(2, 9) for z in (0, SZ - 1)} | {(x, z) for x in (2, 8) for z in range(SZ) if abs(z - MID) > 0}
    for x, z in fenced:
        near = {"east": (x + 1, z), "west": (x - 1, z), "south": (x, z + 1), "north": (x, z - 1)}
        put(x, 1, z, m["fence"], waterlogged="false", **{side: str(at in fenced).lower() for side, at in near.items()})
    for x in (2, CHANNEL, 8):
        for z in (0, SZ - 1):
            lantern(x, 2, z, "false")

    # In front: the way in, and the stall
    put(0, 0, MID, "jigsaw", jigsaw("building_entrance", "minecraft:empty", f"minecraft:{m['step']}[facing=east]", "aligned"), orientation="west_up")
    put(1, 0, 2, m["plank"])
    put(1, 1, 2, "ctdmod:herb_stall", {"id": "ctdmod:herb_stall", "Claim": 1}, facing="west", season="spring")

    # The shed: open to the field
    for x, z in ((9, 0), (9, SZ - 1), (11, 0), (11, SZ - 1)):
        for y in (1, 2, 3):
            log(x, y, z, m["log"], "y")
    for z in range(1, SZ - 1):
        for y in (1, 2, 3):
            put(11, y, z, m["plank"])
    for y in (1, 2, 3):
        for z in (0, SZ - 1):
            put(10, y, z, m["plank"])
    for x in range(8, SX):
        for z in range(SZ):
            put(x, 4, z, m["slab"], type="bottom", waterlogged="false")
    put(10, 1, 1, m["bed"], facing="north", part="head", occupied="false")
    put(10, 1, 2, m["bed"], facing="north", part="foot", occupied="false")
    for z in (5, 6):
        put(10, 1, z, "ctdmod:drying_rack", facing="west")
    put(10, 1, 7, "hay_block", axis="y")
    put(10, 1, 3, "potted_fern")
    lantern(10, 3, MID, "true")
    put(9, 0, MID, "jigsaw", jigsaw("bottom", f"minecraft:village/{style}/villagers", f"minecraft:{m['plank']}", "rollable"), orientation="up_north")
    return blocks


for style, materials in STYLES.items():
    save(OUT / style / "herb_field.nbt", (SX, SY, SZ), build(style, materials))
print("fields:", ", ".join(STYLES))
