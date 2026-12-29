"""Builds the alchemist's house, once for each kind of village.

    python tools/village/alchemist_house.py

One plan, five sets of materials. x = 0 is the doorstep, facing the street; the cauldron stands at the back,
over a campfire set in the floor. No other job site inside (barrel, lectern...): the villager must become an alchemist.
"""
from structure import OUT, jigsaw, save

SX, SY, SZ = 9, 9, 7
MID = 3

WOOD = lambda w, log=None: dict(floor=f"{w}_planks", wall=f"{w}_planks", post=log or f"stripped_{w}_log", base="cobblestone",
                                stairs=f"{w}_stairs", ridge=f"{w}_planks", door=f"{w}_door", step="cobblestone_stairs",
                                window="glass_pane")
STYLES = {
    "plains": dict(WOOD("oak"), stairs="dark_oak_stairs", ridge="dark_oak_planks", bed="green_bed"),
    "desert": dict(WOOD("jungle"), floor="smooth_sandstone", wall="smooth_sandstone", post="cut_sandstone", base="sandstone",
                   stairs="smooth_sandstone_stairs", ridge="smooth_sandstone", step="sandstone_stairs", window="air", bed="cyan_bed"),
    "savanna": dict(WOOD("acacia"), wall="yellow_terracotta", bed="orange_bed"),
    "snowy": dict(WOOD("spruce"), wall="snow_block", bed="blue_bed"),
    "taiga": dict(WOOD("spruce"), bed="green_bed"),
}


def build(style, m):
    blocks = {}

    def put(x, y, z, name, nbt=None, **props):
        blocks[x, y, z] = (f"minecraft:{name}" if ":" not in name else name, props, nbt)

    def stairs(x, y, z, name, facing):
        put(x, y, z, name, facing=facing, half="bottom", shape="straight", waterlogged="false")

    for x in range(1, SX):
        for z in range(SZ):
            edge = x in (1, SX - 1) or z in (0, SZ - 1)
            corner = x in (1, SX - 1) and z in (0, SZ - 1)
            put(x, 0, z, m["base"] if edge else m["floor"])
            for y in (1, 2, 3):
                if corner:
                    put(x, y, z, m["post"], **({"axis": "y"} if m["post"].endswith("_log") else {}))
                else:
                    put(x, y, z, m["wall"] if edge else "air")
            # Gable roof along x: each row one block higher, until the ridge
            height = 4 + min(z, SZ - 1 - z)
            for y in range(4, height):
                put(x, y, z, m["wall"] if x in (1, SX - 1) else "air")
            if z == MID:
                put(x, height, z, m["ridge"])
            else:
                stairs(x, height, z, m["stairs"], "south" if z < MID else "north")

    # Front: doorstep, door, a torch on each side
    put(0, 0, MID, "jigsaw", jigsaw("building_entrance", "minecraft:empty", f"minecraft:{m['step']}[facing=east]", "aligned"),
        orientation="west_up")
    for y, half in ((1, "lower"), (2, "upper")):
        put(1, y, MID, m["door"], facing="east", half=half, hinge="left", open="false", powered="false")
    for z in (MID - 1, MID + 1):
        put(0, 2, z, "wall_torch", facing="west")
    for x in (3, 6):
        for z in (0, SZ - 1):
            if m["window"] == "air":
                put(x, 2, z, "air")
            else:
                put(x, 2, z, m["window"], east="true", west="true", north="false", south="false", waterlogged="false")

    # Workshop: the cauldron over its fire, in a stone hearth
    for x in (5, 6, 7):
        for z in (2, 3, 4):
            put(x, 0, z, "polished_andesite")
    put(6, 0, MID, "campfire", facing="west", lit="true", signal_fire="false", waterlogged="false")
    put(6, 1, MID, "ctdmod:alchemy_cauldron", formed="false")
    put(7, 1, 1, "chest", {"id": "minecraft:chest", "LootTable": "ctdmod:chests/alchemist_house"},
        facing="west", type="single", waterlogged="false")
    for y in (1, 2):
        put(7, y, 5, "bookshelf")
    put(6, 1, 5, "potted_azalea_bush")
    put(4, 5, MID, "lantern", hanging="true", waterlogged="false")
    # Room: bed, and the villager who lives here
    put(2, 1, 5, m["bed"], facing="west", part="head", occupied="false")
    put(3, 1, 5, m["bed"], facing="west", part="foot", occupied="false")
    put(3, 0, MID, "jigsaw", jigsaw("bottom", f"minecraft:village/{style}/villagers", f"minecraft:{m['floor']}", "rollable"),
        orientation="up_north")
    put(4, 6, MID, m["ridge"])
    put(2, 1, 1, "potted_fern")
    return blocks


for style, materials in STYLES.items():
    save(OUT / style / "alchemist_house.nbt", (SX, SY, SZ), build(style, materials))
print("houses:", ", ".join(STYLES))
