"""The village of the great cold: low houses close to one another, stone at their feet, chimneys that smoke, snow on all the roofs."""
import math

from halls import CITIES, TOWNS
from dress import PLANTS, dressed, stocked
from kit import mirrored

# Water that the cold does not take: a light is in it
WARM = ("light", {"level": 9, "waterlogged": True})
ROCKS = ["stone_bricks"] * 4 + ["cobblestone", "andesite"]
# What a yard is made of: under the sky, it becomes what snow does not hold on
YARD = {"stone_bricks": ("murim_paving", {}), "andesite": ("murim_paving", {}), "murim_planks": ("murim_paving", {}), "gravel": ("zen_gravel", {"pattern": "smooth"})}
LOGS = "stripped_spruce_wood"
# Snow lies on these where nothing is over them
BARE = ("grass_block", "podzol", "_leaves", "hay_block", "_wall", "spruce_log")


def feet(s, high=1, low=1):
    """The foot of the walls is of stone."""
    for (x, y, z), (name, *_) in list(s.b.items()):
        if low <= y < low + high and name.endswith(("_plaster", LOGS)):
            s.put(x, y, z, s.r.choice(ROCKS))


def snow(s):
    """On the ground, on the trees and on the low walls: not where one walks."""
    top = {}
    for x, y, z in s.b:
        top[x, z] = max(y, top.get((x, z), y))
    for (x, z), y in top.items():
        name = s.b[x, y, z][0]
        if y <= 0 and name.split(":")[-1] in YARD:
            floor, how = YARD[name.split(":")[-1]]
            s.put(x, y, z, floor, **how)
        if name.endswith(PLANTS):
            del s.b[x, y, z]
            y -= 1
            name = s.b.get((x, y, z), ("",))[0]
        if name.endswith(BARE):
            if name.endswith("grass_block"):
                s.put(x, y, z, "grass_block", snowy=True)
            s.put(x, y + 1, z, "snow", layers=1 if name.endswith("_wall") else s.r.choice([1, 1, 2, 2, 3]))


def chimney(s, x, z, y=1):
    """Of stone, from the stove to over the roof, and the fire that smokes in it."""
    s.tile()
    top = max(b for a, b, c in s.b if abs(a - x) < 2 and abs(c - z) < 2) + 1
    for h in range(y, top + 1):
        s.put(x, h, z, s.r.choice(ROCKS))
    s.put(x, top + 1, z, "campfire", lit=True, facing="north")
    for dx, dz, face in ((0, -1, "north"), (0, 1, "south"), (-1, 0, "west"), (1, 0, "east")):
        s.put(x + dx, top + 1, z + dz, "spruce_trapdoor", facing=face, open=True, half="bottom")


def kang(s, x0, x1, z=1):
    """The brick bed that the stove warms."""
    s.fill(x0, 1, z, x1, 1, z + 1, "bricks")
    for x in range(x0, x1 + 1):
        s.item(f"floor_mattress {x} 2 {z + 1} S")


def logs(s, x0, x1, z, high=2):
    s.fill(x0, 1, z, x1, high, z, "spruce_log", axis="z")


def cold(draw, high=2, flat=False):
    """Its walls, its tiles and its ground as the cold makes them."""
    def drawn(s):
        draw(s), s.tile(), feet(s, high)
        s.b = {p: (n.replace("ctdmod:gray_", "ctdmod:snowy_"), *m) for p, (n, *m) in s.b.items()}
        snow(s)
        for x, z in {(x, z) for x, y, z in s.b} - {(x, z) for x, y, z in s.b if y <= 0}:  # under the eaves
            if (x, int(flat), z) not in s.b:
                s.put(x, int(flat), z, "snow", layers=1)
    return drawn


# --- The five houses

def frost_small(s):
    """One room around its stove."""
    s.base(0, 0, 6, 6), s.walls(0, 0, 6, 6, 1, 4, wall=LOGS, every=6)
    s.door(3, 6, double=False), s.window(1, 1, 6, kind="diamond"), s.window(5, 5, 6, kind="diamond"), s.window(3, 4, 6, "E", "diamond")
    s.roof(0, 0, 6, 6, 5, wall=LOGS), s.steps(3, 3, 8), s.arm(1, 4, 7), s.arm(5, 4, 7), s.arm(2, 4, -1, "N"), kang(s, 1, 2)
    s.items("murim_trunk 3 1 1;brick_stove 5 1 2 W;murim_counter 5 1 3 W;bowls 5 2 3 W;murim_low_table 3 1 4;teapot 3 2 4;red_cushion 2 1 4 E;red_cushion 4 1 4 W;rice_sacks 1 1 5 E;hanging_food 4 4 2 S")
    s.lamp(3, 4, 3), s.mark(3, 1, 3, "villager"), logs(s, 7, 7, 2), logs(s, 7, 7, 3), chimney(s, 5, 1)


def frost_porch(s):
    """Its door is behind another one, that keeps the wind out."""
    s.base(0, 0, 10, 6), s.walls(0, 0, 10, 6, 1, 4, every=5), s.base(3, 7, 7, 9, rim=0), s.walls(3, 6, 7, 9, 1, 4, wall=LOGS, every=4)
    s.fill(4, 1, 6, 6, 3, 6, None), s.door(5, 9, double=False), s.door(5, 6, double=False), s.put(4, 1, 6, "white_plaster"), s.put(6, 1, 6, "white_plaster"), s.fill(4, 2, 6, 4, 3, 6, "white_plaster"), s.fill(6, 2, 6, 6, 3, 6, "white_plaster"), s.fill(5, 3, 6, 5, 3, 6, "murim_beam", axis="x")
    s.window(1, 1, 6), s.window(9, 9, 6), s.window(2, 4, 0, "W"), s.window(2, 4, 10, "E"), s.window(6, 7, 0, "N")
    s.roof(0, 0, 10, 6, 5), s.roof(3, 6, 7, 9, 5, "z", over=(1, 1), side=1, wall=LOGS), s.steps(5, 5, 11), s.lamp(5, 4, 8), kang(s, 1, 3)
    s.items("murim_wardrobe 4 1 1;brick_stove 9 1 2 W;murim_counter 9 1 3 W;steamer_baskets 9 2 3 W;murim_low_table 5 1 3;bowls 5 2 3;red_cushion 4 1 3 E;red_cushion 6 1 3 W;loom 8 1 5 N;rice_sacks 1 1 5 E;wine_jar 2 1 5 N;murim_clothes_rack 6 1 1;hanging_food 8 4 2 S")
    s.lamp(5, 4, 3), s.lamp(8, 4, 4), s.lamp(2, 4, 4), s.mark(6, 1, 4, "villager"), s.mark(3, 1, 4, "villager"), chimney(s, 9, 1)


def frost_shed(s):
    """A woodcutter: the wood is under a long roof, against the wall."""
    s.base(0, 0, 7, 6), s.walls(0, 0, 7, 6, 1, 4, wall="framed_white_plaster", every=7), s.door(2, 6, double=False), s.window(4, 5, 6), s.window(2, 4, 0, "W"), s.window(3, 4, 0, "N")
    s.base(8, 1, 11, 6, rim=0, floor="andesite"), s.roof(0, 0, 11, 6, 5, wall="framed_white_plaster")
    for z in (0, 6):
        s.fill(11, 1, z, 11, 3, z, "murim_pillar", axis="y"), s.put(11, 0, z, "stone_bricks"), s.fill(8, 4, z, 11, 4, z, "murim_beam", axis="x"), s.fill(8, 5, z, 11, 5, z, None)
    s.fill(11, 4, 1, 11, 4, 5, "murim_beam", axis="z"), s.fill(8, 1, 0, 10, 3, 0, "murim_planks"), s.fill(8, 1, 1, 10, 2, 2, "spruce_log", axis="z"), s.fill(8, 3, 1, 9, 3, 1, "spruce_log", axis="z")
    s.steps(2, 2, 8), s.arm(1, 4, 7), s.arm(4, 4, 7, lamp=False), kang(s, 1, 2)
    s.items("murim_trunk 3 1 1;brick_stove 6 1 2 W;murim_counter 6 1 3 W;bowls 6 2 3 W;murim_low_table 3 1 4;wine_cups 3 2 4;red_cushion 2 1 4 E;red_cushion 4 1 4 W;rice_sacks 6 1 5 W;minecraft:stonecutter 10 1 5 N;barrel 10 1 3;hanging_food 5 4 2 S")
    s.lamp(3, 4, 3), s.lamp(9, 3, 6), s.mark(4, 1, 3, "villager"), chimney(s, 6, 1)


def frost_twins(s):
    """Two families, one wall between them, one roof lower than the other."""
    s.base(0, 0, 12, 7, rim=1), s.walls(0, 1, 6, 7, 1, 4, wall=LOGS, every=6), s.walls(6, 0, 12, 6, 1, 5, every=6), s.fill(7, 0, 7, 12, 0, 7, "stone_bricks")
    s.door(2, 7, double=False), s.door(9, 6, double=False), s.window(4, 5, 7, kind="diamond"), s.window(11, 11, 6), s.window(7, 7, 6), s.window(3, 5, 0, "W", "diamond"), s.window(3, 4, 12, "E"), s.window(9, 10, 0, "N"), s.window(3, 4, 1, "N", "diamond")
    s.roof(0, 1, 6, 7, 5, wall=LOGS), s.roof(6, 0, 12, 6, 6), s.steps(2, 2, 9), s.steps(9, 9, 8), s.arm(1, 4, 8), s.arm(10, 5, 7)
    s.fill(1, 1, 2, 2, 1, 3, "bricks"), s.items("floor_mattress 1 2 3 S;floor_mattress 2 2 3 S;brick_stove 5 1 3 W;murim_counter 5 1 4 W;bowls 5 2 4 W;murim_low_table 3 1 5;teapot 3 2 5;blue_cushion 4 1 5 W;rice_sacks 1 1 6 E")
    s.fill(7, 1, 1, 8, 1, 2, "bricks"), s.items("floor_mattress 7 2 2 S;floor_mattress 8 2 2 S;murim_trunk 9 1 1;brick_stove 11 1 2 W;murim_counter 11 1 3 W;steamer_baskets 11 2 3 W;murim_low_table 9 1 4;bowls 9 2 4;red_cushion 8 1 4 E;red_cushion 10 1 4 W;wine_jar 11 1 5 W")
    s.lamp(3, 4, 4), s.lamp(9, 5, 3), s.mark(3, 1, 4, "villager"), s.mark(9, 1, 3, "villager"), chimney(s, 5, 2), chimney(s, 11, 1)


def frost_loft(s):
    """Stone below, wood above: the hunter's family sleeps where it is warm."""
    from town import climb
    s.base(0, 0, 8, 8), s.walls(0, 0, 8, 8, 1, 4, wall="stone_bricks", every=8), s.fill(0, 5, 0, 8, 5, 8, "murim_planks")
    s.door(4, 8, double=False), s.window(1, 2, 8, kind="diamond"), s.window(6, 7, 8, kind="diamond"), s.window(3, 5, 0, "W", "diamond"), s.window(3, 5, 8, "E", "diamond")
    s.walls(0, 0, 8, 8, 6, 8, wall=LOGS, every=4)
    for a, at, side in ((1, 8, "S"), (5, 8, "S"), (1, 0, "N"), (5, 0, "N"), (1, 0, "W"), (5, 8, "E")):
        s.window(a + 1, a + 1, at, side, "diamond", 7, 7)
    s.roof(0, 0, 8, 8, 9, wall=LOGS), climb(s, 1, 1, 1, 0, 5), s.steps(4, 4, 10), s.arm(3, 4, 9), s.arm(5, 4, 9), s.arm(1, 4, -1, "N"), s.arm(7, 4, -1, "N")
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.items("brick_stove 7 1 2 W;murim_counter 7 1 3 W;bowls 7 2 3 W;hanging_food 6 4 1 S;hanging_food 6 4 2 S;murim_low_table 3 1 5;teapot 3 2 5;red_cushion 2 1 5 E;red_cushion 4 1 5 W;rice_sacks 7 1 7 W;wine_jar 1 1 7 E;drying_rack 1 1 4 E;floor_mattress 7 6 6 N;floor_mattress 6 6 6 N;murim_wardrobe 1 6 7 E;murim_low_table 4 6 5;bowls 4 7 5;red_cushion 3 6 5 E;books 3 6 7 N")
    s.lamp(4, 4, 4), s.lamp(4, 8, 4), s.mark(5, 1, 4, "villager"), s.mark(4, 6, 6, "villager"), logs(s, 9, 9, 2), logs(s, 9, 9, 3), chimney(s, 7, 1)


# --- What only the cold has

def pool(s, cx, cz, rx, rz, y=0, edge="stone"):
    """Hot water between rocks."""
    wet = set()
    for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1):
        for z in range(math.floor(cz - rz), math.ceil(cz + rz) + 1):
            if ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + .1 * math.sin(x * 2.1 + z * 1.3) < 1:
                wet.add((x, z))
    for x, z in wet:
        s.put(x, y, z, WARM[0], **WARM[1]), s.put(x, y - 1, z, "hot_spring_stone")
        for a in (-1, 0, 1):
            for c in (-1, 0, 1):
                if (x + a, z + c) not in wet:
                    s.put(x + a, y, z + c, s.r.choice(["smooth_stone", "stone", "andesite", "polished_andesite"]) if edge == "stone" else edge), s.put(x + a, y - 1, z + c, "stone")
    return wet


def rocks(s, *points):
    for x, z, h in points:
        s.fill(x, 1, z, x, h, z, "stone")


def baths(s, roofed=False):
    """A hall to undress and to rest, and the hot water behind it, under the sky or under a roof."""
    s.fill(0, 0, 0, 18, 0, 12, "grass_block"), s.fill(-1, 0, 12, 19, 0, 20, "murim_paving"), s.fill(0, 0, 13, 18, 0, 19, "murim_planks")
    s.walls(0, 13, 18, 19, 1, 4, "red_lacquer", every=6), s.roof(0, 13, 18, 19, 5, wood="red_lacquer", side=2, hip=3)
    for x in (6, 12):
        s.fill(x, 1, 14, x, 4, 18, "framed_white_plaster"), s.fill(x, 1, 16, x, 2, 16, None)
    s.door(8, 19), s.door(8, 13, "N"), s.window(2, 4, 19, kind="court"), s.window(14, 16, 19, kind="court"), s.window(2, 4, 13, "N", "court"), s.window(14, 16, 13, "N", "court"), s.window(15, 17, 0, "W", "court"), s.window(15, 17, 18, "E", "court")
    s.arm(7, 4, 20, wood="red_lacquer"), s.arm(11, 4, 20, wood="red_lacquer")
    s.items("murim_clothes_rack 1 1 14;murim_clothes_rack 2 1 14;murim_trunk 4 1 14;murim_trunk 5 1 14;murim_wash_stand 1 1 18 N;murim_mirror 1 1 16 E;murim_bench 3 1 18 N;murim_bench 4 1 18 N;murim_counter 10 1 15 S;abacus 10 2 15 S;murim_counter 11 1 15 S;wine_jar 11 1 14;books 10 1 14;blue_cushion 11 1 17 W;"
            "murim_low_table 15 1 16;teapot 15 2 16;red_cushion 14 1 16 E;red_cushion 16 1 16 W;red_cushion 15 1 17 N;floor_mattress 17 1 15 S;brick_stove 13 1 14;go_board 16 1 18 W;folding_screen 13 1 18 N;ink_scroll 15 2 14 S")
    s.lamp(3, 4, 16), s.lamp(9, 4, 16), s.lamp(15, 4, 16), s.mark(9, 1, 15, "villager")
    s.low_wall([(0, 12), (0, 0), (18, 0), (18, 12)], height=2, wall="framed_white_plaster")
    pool(s, 9, 5, 6.4, 3.4)
    s.fill(8, 0, 9, 9, 0, 12, "murim_paving"), s.fill(1, 0, 11, 17, 0, 12, "murim_paving")
    if roofed:
        for x in range(1, 18):
            for z in range(1, 11):
                if s.b[x, 0, z][0].endswith("grass_block"):
                    s.put(x, 0, z, "gravel")
        for x in (2, 16):
            for z in (1, 9):
                s.put(x, 0, z, "stone_bricks"), s.fill(x, 1, z, x, 4, z, "red_lacquer_pillar", axis="y")
        s.fill(2, 5, 1, 16, 5, 1, "red_lacquer_beam", axis="x"), s.fill(2, 5, 9, 16, 5, 9, "red_lacquer_beam", axis="x"), s.fill(2, 5, 2, 2, 5, 8, "red_lacquer_beam", axis="z"), s.fill(16, 5, 2, 16, 5, 8, "red_lacquer_beam", axis="z"), s.fill(9, 5, 2, 9, 5, 8, "red_lacquer_beam", axis="z")
        s.roof(2, 1, 16, 9, 6, wood="red_lacquer", side=1, hip=3), s.lamp(9, 4, 3), s.lamp(9, 4, 7), s.lamp(4, 4, 1), s.lamp(14, 4, 1), s.lamp(4, 4, 9), s.lamp(14, 4, 9)
    else:
        rocks(s, (2, 2, 2), (3, 1, 1), (15, 1, 2), (16, 2, 1), (16, 8, 1), (2, 7, 1)), s.tree(16, 1, 10, "pine", 5, 2)
        s.items("stone_lantern 1 1 4;stone_lantern 17 1 5;stone_lantern 9 1 1;stone_lantern 5 1 9;stone_lantern 12 1 9")
    s.items("water_cauldron 3 1 11;murim_bench 12 1 11 N;murim_bench 13 1 11 N;barrel 1 1 11"), s.put(3, 1, 11, "water_cauldron", level=3), chimney(s, 13, 13)


def furrier(s):
    """Furs at the counter; meat and fish over the smoke, in the yard."""
    s.loot = "market"
    from shops import shop
    shop(s, "inn_sign", "ochre", w=8, wall="framed_white_plaster")
    for p in ((1, 3, 9), (0, 3, 9)):
        s.put(*p, None)
    s.window(2, 4, 0, "W"), s.window(1, 3, 0, "N")
    s.items("murim_counter 5 1 8 S;murim_counter 6 1 8 S;murim_counter 7 1 8 S;fabric_rolls 5 2 8 S;merchant_scale 7 2 8 S;fabric_rolls 7 1 1;fabric_rolls 6 1 1;fabric_rolls 6 2 1;murim_trunk 5 1 1;drying_rack 7 1 4 W;murim_low_table 3 1 5;bowls 3 2 5;red_cushion 2 1 5 E;rice_sacks 1 1 7 E")
    s.put(6, 2, 8, "brown_carpet"), kang(s, 1, 2), s.lamp(4, 4, 4), s.lamp(6, 4, 6), s.mark(6, 1, 6, "villager"), s.mark(4, 1, 3, "villager")
    s.fill(10, 0, 0, 18, 0, 9, "gravel")
    # the smokehouse
    s.fill(13, 0, 0, 17, 0, 4, "stone_bricks"), s.walls(13, 0, 17, 4, 1, 4, wall=LOGS, every=4), s.door(15, 4, double=False), s.roof(13, 0, 17, 4, 5, "z", over=(1, 1), wall=LOGS)
    s.items("hanging_food 14 4 1 S;hanging_food 14 4 2 S;hanging_food 16 4 2 S;hanging_food 14 4 3 S;barrel 14 1 1;hanging_food 16 4 3 S"), s.lamp(15, 4, 2)
    # the racks
    for z in (6, 8):
        for x in (11, 14, 17):
            s.fill(x, 1, z, x, 2, z, "murim_fence")
        s.fill(11, 3, z, 17, 3, z, "murim_beam", axis="x")
        for x in (12, 13, 15, 16):
            s.item(f"hanging_food {x} 2 {z} S")
    for x in (12, 15):
        s.put(x, 4, 6, "white_carpet"), s.put(x + 1, 4, 8, "brown_carpet")
    s.items("barrel 10 1 1;barrel 11 1 1;barrel 10 2 1;stone_lantern 10 1 4;stone_lantern 18 1 9"), logs(s, 18, 18, 1), logs(s, 18, 18, 2), logs(s, 18, 18, 3), chimney(s, 16, 1)


def ice_pond(s, long=False):
    """Frozen: one fishes through holes, that the lanterns keep open."""
    X, Z = (23, 11) if long else (16, 15)
    cx, cz, rx, rz = X / 2, Z / 2, X / 2 - .4, Z / 2 - .4
    for x in range(X + 1):
        for z in range(Z + 1):
            d = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + .1 * math.sin(x * 1.7 + z * 2.3)
            s.put(x, 0, z, s.r.choice(["packed_ice"] * 5 + ["blue_ice", "snow_block"]) if d < .8 else "gravel" if d < .95 else "grass_block")
    for x, z in ((6, 3), (17, 7), (12, 3)) if long else ((4, 5), (9, 11), (12, 6)):
        s.put(x, 0, z, WARM[0], **WARM[1]), s.put(x, -1, z, "stone"), s.items(f"stone_lantern {x + 1} 1 {z - 1};murim_stool {x} 1 {z + 1} N;barrel {x - 1} 1 {z + 1}")
    # a hut on the ice, around its own hole
    hx, hz = (9, 5) if long else (6, 6)
    s.fill(hx, 0, hz, hx + 4, 0, hz + 4, "murim_planks"), s.walls(hx, hz, hx + 4, hz + 4, 1, 3, wall=LOGS, every=4), s.door(hx + 2, hz + 4, double=False), s.window(hx + 2, hx + 2, hz, "N", "diamond", 2, 2)
    s.roof(hx, hz, hx + 4, hz + 4, 4, over=(1, 1), wall=LOGS), s.put(hx + 1, 0, hz + 1, WARM[0], **WARM[1]), s.put(hx + 1, -1, hz + 1, "stone")
    s.items(f"barrel {hx + 3} 1 {hz + 1};hanging_food {hx + 3} 3 {hz + 2} S;murim_stool {hx + 1} 1 {hz + 2} N"), s.lamp(hx + 2, 3, hz + 2)
    s.items(f"stone_lantern 0 1 0;stone_lantern {X} 1 {Z};barrel {X} 1 {Z - 1};barrel {X - 1} 1 {Z}")


def greenhouse(s):
    """Glass over warm earth: the herbs of the apothecary do not know that it snows."""
    s.loot = "apothecary"
    X, Z = 12, 8
    s.fill(-1, 0, -1, X + 1, 0, Z + 1, "murim_paving"), s.fill(0, 0, 0, X, 0, Z, "stone_bricks")
    s.walls(0, 0, X, Z, 1, 4, wall="glass", every=3, sill="stone_bricks"), s.door(6, Z, double=False)
    for x in range(0, X + 1):
        for z in range(0, Z + 1):
            y = 5 + min(z, Z - z) // 2
            if x % 3 == 0:
                s.put(x, y, z, "murim_beam", axis="z")
            else:
                s.put(x, y, z, "murim_beam" if z == Z // 2 else "glass", **({"axis": "x"} if z == Z // 2 else {}))
            if x in (0, X):
                s.fill(x, 5, z, x, y - 1, z, "glass") if y > 5 else None
            if z in (2, 6, 4) and x % 3:  # upright, where the roof goes up a step
                s.put(x, y - 1, z, "glass")
    for z0 in (1, 6):
        for x in range(1, X):
            if x == 6 and z0 == 6:
                continue
            for z in (z0, z0 + 1):
                if z0 == 1 or abs(x - 6) > 1:
                    wet = x in (3, 9) and z == z0
                    s.put(x, 0, z, "water" if wet else "farmland", **({} if wet else {"moisture": 7})), s.put(x, -1, z, "stone")
                    if not wet:
                        s.put(x, 1, z, s.r.choice(["carrots", "beetroots", "potatoes"]), age=3)
                    if not wet and (x + z) % 3:
                        s.put(x, 0, z, "podzol"), s.put(x, 1, z, s.r.choice(["fern", "blue_orchid", "allium", "lily_of_the_valley", "poppy"]))
    s.items("brick_stove 11 1 4 W;murim_counter 1 1 4 E;mortar 1 2 4 E;herb_rack 1 1 5 E;penjing 11 1 5 W"), s.lamp(4, 5, 4), s.lamp(8, 5, 4), s.mark(5, 1, 4, "villager")
    for x in (1, 11):
        s.items(f"stone_lantern {x} 1 {Z + 1}")


def snowy_pine(s, h):
    """Its branches are heavy with snow."""
    for y in range(h):
        s.put(0, y, 0, "spruce_log", axis="y")
    for y in range(2, h + 1):
        r = max(1, round((h - y) * .42 + (y % 2) * .9)) if y < h else 1
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if (x or z or y == h) and abs(x) + abs(z) <= r + (r > 1) * .5:
                    s.put(x, y, z, "spruce_leaves", persistent=True)
    s.put(0, h + 1, 0, "spruce_leaves", persistent=True), s.put(0, 0, 0, "spruce_log", axis="y")
    top = {}
    for x, y, z in s.b:
        top[x, z] = max(y, top.get((x, z), -9))
    for (x, z), y in top.items():
        s.put(x, y + 1, z, "snow", layers=s.r.choice([1, 2, 2, 3]))


ICE = {"ochre_plaster": "white_plaster", "framed_ochre_plaster": "framed_white_plaster", "dirt_path": "gravel", "zen_sand": "snow_block", "cherry_leaves": "spruce_leaves", "cherry_wood": "spruce_wood", "oak_leaves": "spruce_leaves", "oak_wood": "spruce_wood"}
SAME = ("dojo", "dojo_pine", *TOWNS, *CITIES, "temple", "pagoda", "well", "well_wood", "inn", "inn_timber", "inn_tall", "inn_tall_timber", "inn_great", "apothecary", "apothecary_house", "smithy", "smithy_yard", "herbalist_wide", "herbalist_left", "stall_food", "stall_cloth", "stall_tea",
        "market_hall", "market_row", "noodles", "noodles_bar", "tea_house", "tea_garden", "escort", "escort_ochre", "town_weaver", "town_balcony", "town_jut", "paifang", "treasure_pavilion", "music_house", "manor", "manor_garden", "city_gate", "postern", "watchtower")


def frost(old, is_flat):
    """is_flat: whether the first layer of one of the old ones is the ground."""
    new = {"frost_small": frost_small, "frost_porch": frost_porch, "frost_shed": frost_shed, "frost_twins": frost_twins, "frost_loft": frost_loft,
           "baths": baths, "baths_roofed": mirrored(lambda s: baths(s, True)), "furrier": furrier, "furrier_left": mirrored(furrier, {"ochre_awning": "blue_awning", "framed_white_plaster": "white_plaster"}),
           "ice_pond": ice_pond, "ice_pond_long": lambda s: ice_pond(s, True), "greenhouse": greenhouse, "greenhouse_left": mirrored(greenhouse, {"murim_pillar": "red_lacquer_pillar", "murim_beam": "red_lacquer_beam"})}
    lands = {**{"snowy_" + n: cold(dressed(old[n], ICE), 1, is_flat(n)) for n in SAME}, **{n: cold(d, flat=n in FLAT) for n, d in new.items()},
             "tree_snowy": lambda s: snowy_pine(s, 9), "tree_snowy_small": lambda s: snowy_pine(s, 6)}
    return {n: stocked(d, "snowy", ("house", "market")) for n, d in lands.items()}


FLAT = {"baths", "baths_roofed", "ice_pond", "ice_pond_long", "greenhouse", "greenhouse_left"}
ON_WALL = {"snowy_city_gate": 6, "snowy_postern": 5, "snowy_watchtower": 6}
