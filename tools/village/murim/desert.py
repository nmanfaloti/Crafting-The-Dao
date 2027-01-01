"""The silk road: houses of earth with a roof to live on, the caravanserai, the bazaar, the oasis."""
from halls import CITIES, TOWNS
from dress import dressed, stocked
from houses import stairs
from kit import mirrored
from town import climb
E = "rammed_earth"
CLOTHS = ("red", "green", "ochre", "blue")


def box(s, x0, z0, x1, z1, y=1, h=4, floor="murim_planks", wall=E):
    """Four walls of earth, a flat roof with its rim, which is the floor of what is built on it."""
    s.fill(x0, y - 1, z0, x1, y + h + 1, z1, None)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rx, rz = x in (x0, x1), z in (z0, z1)
            s.put(x, y - 1, z, ("cut_sandstone" if y == 1 else E) if rx or rz else floor)
            s.put(x, y + h, z, "smooth_sandstone" if rx or rz else E)
            if rx or rz:
                s.fill(x, y, z, x, y + h - 1, z, wall)
                s.put(x, y + h + 1, z, E)
                if rx and rz:
                    s.put(x, y + h + 2, z, "smooth_sandstone_slab", type="bottom")


def vigas(s, xs, z, y, side="S"):
    """The ends of the beams that hold the roof."""
    d = 1 if side in "SE" else -1
    for a in xs:
        s.put(*((a, y, z + d) if side in "NS" else (z + d, y, a)), "murim_bracket", facing={"N": "north", "S": "south", "E": "east", "W": "west"}[side])


def way_in(s, x, z, side="S", double=False, y=1):
    s.door(x, z, side, double, y)
    for i in range(2 if double else 1):
        s.put(*((x + i, y + 2, z) if side in "NS" else (x, y + 2, z + i)), "murim_beam", axis="x" if side in "NS" else "z")


def slits(s, side, at, *spots, y=2, h=2):
    for a in spots:
        s.window(a, a, at, side, "diamond", y, y + h - 1)


def shade(s, x0, z0, x1, z1, y, cloth, h=2, lamp=True):
    """A cloth stretched between two beams, on four posts."""
    for x in (x0, x1):
        for z in (z0, z1):
            s.fill(x, y, z, x, y + h - 1, z, "murim_pillar", axis="y")
    s.fill(x0 + 1, y + h, z0, x1 - 1, y + h, z1, cloth + "_canvas")
    for x in (x0, x1):
        s.fill(x, y + h, z0, x, y + h, z1, "murim_beam", axis="z")
    if lamp:
        s.item(f"lantern {x0 + 1} {y} {z0}")


def ladder(s, x, z, face, y0, y1):
    for y in range(y0, y1 + 1):
        s.put(x, y, z, "ladder", facing=face)


def awning(s, x0, x1, z, y, cloth):
    for x in range(x0, x1 + 1):
        s.put(x, y, z, cloth + "_awning", facing="north", half="top"), s.put(x, y, z + 1, cloth + "_awning", facing="north", half="bottom")


def earth_small(s):
    """One room, and its roof under a cloth."""
    box(s, 0, 0, 7, 6), way_in(s, 2, 6), slits(s, "S", 6, 4, 5), slits(s, "N", 0, 3), slits(s, "W", 0, 3)
    vigas(s, (1, 3, 5, 7 - 1), 6, 4), ladder(s, 6, 1, "west", 1, 5)
    s.items("floor_mattress 1 1 2 S;murim_trunk 2 1 1;brick_stove 6 1 5 W;murim_counter 6 1 4 W;bowls 6 2 4 W;rice_sacks 1 1 5 E;murim_low_table 3 1 3;teapot 3 2 3;red_cushion 2 1 3 E;red_cushion 4 1 3 W;wine_jar 4 1 1")
    s.lamp(3, 4, 4), s.mark(4, 1, 4, "villager")
    shade(s, 1, 2, 4, 5, 6, "red"), s.items("floor_mattress 2 6 4 S;wine_jar 6 6 5;wine_jar 5 6 5;fabric_rolls 5 6 2")


def earth_steps(s):
    """A second room on half of the roof, the other half is a terrace."""
    box(s, 0, 0, 10, 7), box(s, 0, 0, 5, 7, 6)
    way_in(s, 7, 7), slits(s, "S", 7, 2, 4), slits(s, "N", 0, 2, 7), slits(s, "E", 10, 3), slits(s, "W", 0, 4)
    way_in(s, 5, 3, "E", y=6), slits(s, "S", 7, 2, 3, y=7), slits(s, "N", 0, 2, 3, y=7), slits(s, "W", 0, 3, 4, y=7)
    vigas(s, (1, 3, 5, 9), 7, 4), vigas(s, (1, 2, 3, 4), 7, 9), ladder(s, 9, 1, "west", 1, 5), ladder(s, 1, 1, "east", 6, 10)
    s.items("brick_stove 1 1 1;murim_counter 2 1 1;steamer_baskets 2 2 1;rice_sacks 1 1 6;wine_jar 2 1 6;murim_low_table 4 1 4;bowls 4 2 4;red_cushion 3 1 4 E;red_cushion 5 1 4 W;loom 8 1 4 W;fabric_rolls 9 1 6 W;murim_trunk 5 1 1"
            ";floor_mattress 3 6 5 S;floor_mattress 2 6 5 S;murim_wardrobe 3 6 1;murim_dresser 1 6 6 E")
    s.lamp(4, 4, 3), s.lamp(8, 4, 3), s.lamp(3, 9, 4), s.mark(6, 1, 4, "villager")
    shade(s, 6, 4, 9, 6, 6, "green"), s.items("murim_low_table 8 6 5;teapot 8 7 5;blue_cushion 7 6 5 E;wine_jar 3 11 6;wine_jar 2 11 6;lantern 4 11 1;rice_sacks 4 11 5")


def earth_court(s):
    """Around a closed court, with a stair to the roof."""
    s.fill(0, 0, 0, 13, 0, 13, "smooth_sandstone")
    box(s, 0, 0, 13, 5), box(s, 0, 5, 5, 13)
    s.fill(1, 1, 5, 4, 4, 5, E), s.fill(3, 1, 5, 3, 2, 5, None), s.fill(1, 5, 5, 4, 5, 5, E), s.fill(1, 6, 5, 4, 7, 5, None), s.put(3, 0, 5, "murim_planks")
    way_in(s, 8, 5), way_in(s, 5, 8, "E"), slits(s, "S", 5, 10, 11), slits(s, "N", 0, 3, 7, 10), slits(s, "W", 0, 3, 9), slits(s, "S", 13, 2, 3), slits(s, "E", 13, 3)
    vigas(s, (7, 9, 11), 5, 4), vigas(s, (7, 9, 11), 5, 4, "E"), vigas(s, (1, 3), 13, 4)
    # the court
    for a in range(6, 14):
        s.fill(a, 1, 13, a, 3, 13, E), s.put(a, 4, 13, "smooth_sandstone_slab", type="bottom")
        s.fill(13, 1, a, 13, 3, a, E), s.put(13, 4, a, "smooth_sandstone_slab", type="bottom")
    s.fill(8, 1, 13, 9, 3, 13, None), s.fill(7, 1, 13, 7, 4, 13, "murim_pillar", axis="y"), s.fill(10, 1, 13, 10, 4, 13, "murim_pillar", axis="y"), s.fill(7, 4, 13, 10, 4, 13, "murim_beam", axis="x")
    for k in range(5):
        s.fill(12, 1, 10 - k, 12, 1 + k, 10 - k, E), s.put(12, 1 + k, 10 - k, "smooth_sandstone_stairs", facing="north")
    s.put(12, 6, 5, None), s.put(12, 5, 5, E)
    s.put(7, 0, 11, "grass_block"), palm(s, 7, 1, 11, 5), s.items("wine_jar 6 1 7;murim_bench 9 1 12 N;lantern 11 1 12;rice_sacks 6 1 6")
    s.items("floor_mattress 12 1 2 S;floor_mattress 11 1 2 S;murim_wardrobe 9 1 1;murim_dresser 8 1 1;murim_low_table 7 1 3;teapot 7 2 3;red_cushion 6 1 3 E;brick_stove 1 1 1;murim_counter 2 1 1;bowls 2 2 1;hanging_food 1 4 3;rice_sacks 1 1 4;floor_mattress 1 1 11 S;loom 4 1 12 W;fabric_rolls 1 1 12;murim_trunk 1 1 7 E")
    s.lamp(9, 4, 3), s.lamp(3, 4, 3), s.lamp(3, 4, 9), s.mark(8, 1, 2, "villager"), s.mark(3, 1, 10, "villager")
    shade(s, 1, 8, 4, 11, 6, "ochre"), shade(s, 6, 1, 9, 3, 6, "red"), s.items("floor_mattress 2 6 10 S;murim_low_table 8 6 2;wine_cups 8 7 2;wine_jar 1 6 1;wine_jar 2 6 1")


def earth_twins(s):
    """Two families: a bridge from roof to roof, over the lane."""
    for x, c, b in ((0, "blue", 6), (9, "red", 10)):
        box(s, x, 0, x + 6, 7), way_in(s, x + 3, 7), slits(s, "S", 7, x + 1, x + 5), slits(s, "N", 0, x + 3), vigas(s, (x + 1, x + 3, x + 5), 7, 4), ladder(s, x + 1, 1, "east", 1, 5)
        s.items(f"floor_mattress {x + 4} 1 2 S;floor_mattress {x + 5} 1 2 S;murim_trunk {x + 3} 1 1;brick_stove {x + 5} 1 6 W;murim_counter {x + 5} 1 5 W;bowls {x + 5} 2 5 W;murim_low_table {x + 2} 1 4;teapot {x + 2} 2 4;red_cushion {x + 1} 1 4 E;rice_sacks {x + 1} 1 6 E")
        s.lamp(x + 3, 4, 4), s.mark(x + 3, 1, 4, "villager"), shade(s, x + 2, 1, x + 5, 3, 6, c), s.items(f"wine_jar {x + 1} 6 6;murim_bench {x + 4} 6 6 N")
    s.fill(6, 5, 5, 9, 5, 5, "murim_planks"), s.put(6, 6, 5, None), s.put(9, 6, 5, None)
    s.fill(7, 0, 0, 8, 0, 7, "smooth_sandstone"), s.put(7, 4, 5, "murim_beam", axis="x"), s.put(8, 4, 5, "murim_beam", axis="x")
    for x in (7, 8):
        s.put(x, 5, 4, "murim_beam", axis="x"), s.put(x, 5, 6, "murim_beam", axis="x"), s.put(x, 6, 4, "murim_balustrade"), s.put(x, 6, 6, "murim_balustrade")
    s.lamp(7, 3, 5)


def earth_tower(s):
    """A merchant: the shop, the home over it, and one room on top."""
    box(s, 0, 0, 8, 7), box(s, 0, 0, 8, 6, 6), box(s, 4, 0, 8, 5, 11, 3)
    s.fill(3, 1, 7, 7, 3, 7, None), way_in(s, 1, 7), s.fill(3, 3, 7, 7, 3, 7, "murim_beam", axis="x"), awning(s, 2, 8, 8, 3, "red")
    vigas(s, (1, 3, 5, 7), 7, 4), vigas(s, (1, 3, 5, 7), 6, 9), slits(s, "N", 0, 3, 5), slits(s, "S", 6, 2, 3, 5, 6, y=7), slits(s, "N", 0, 3, 5, y=7), slits(s, "W", 0, 3, y=7), slits(s, "E", 8, 3, y=7), slits(s, "S", 5, 6, y=12), slits(s, "E", 8, 3, y=12)
    ladder(s, 1, 1, "east", 1, 5), ladder(s, 1, 1, "east", 6, 10), way_in(s, 4, 2, "W", y=11)
    s.items("murim_counter 3 1 7;murim_counter 4 1 7;murim_counter 6 1 7;murim_counter 7 1 7;fabric_rolls 3 2 7;merchant_scale 4 2 7;fabric_rolls 6 2 7;jewel_stand 7 2 7;fabric_rolls 7 1 1;fabric_rolls 6 1 1;fabric_rolls 7 2 1;murim_display_case 4 1 1;rice_sacks 7 1 3 W;murim_stool 5 1 4"
            ";floor_mattress 7 6 2 S;floor_mattress 6 6 2 S;murim_wardrobe 7 6 4 W;brick_stove 1 6 5 E;murim_counter 2 6 5 N;bowls 2 7 5;murim_low_table 4 6 3;teapot 4 7 3;red_cushion 3 6 3 E;red_cushion 5 6 3 W;murim_scholar_desk 7 11 1 W;books 5 11 1;murim_stool 6 11 1 E;floor_mattress 6 11 4 W")
    s.lamp(4, 4, 4), s.lamp(4, 9, 4), s.lamp(6, 13, 3), s.mark(5, 1, 5, "villager"), s.mark(4, 6, 4, "villager"), s.items("wine_jar 1 11 5;wine_jar 2 11 5;lantern 3 11 4")


def palm(s, x, y, z, h=6):
    bend = s.r.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
    for i in range(h):
        k = 1 if i > h // 2 else 0
        s.put(x + bend[0] * k, y + i, z + bend[1] * k, "jungle_log", axis="y")
    x, z, y = x + bend[0], z + bend[1], y + h
    s.put(x, y, z, "jungle_leaves", persistent=True)
    for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for k, d in ((1, 0), (2, 0), (3, -1)):
            if (x + a * k, y + d, z + c * k) not in s.b:
                s.put(x + a * k, y + d, z + c * k, "jungle_leaves", persistent=True)
    for a, c in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        for k, d in ((1, 0), (2, -1)):
            if (x + a * k, y + d, z + c * k) not in s.b:
                s.put(x + a * k, y + d, z + c * k, "jungle_leaves", persistent=True)


def arches(s, x, zs, y0, y1, side="E"):
    """Openings of a wing towards its court."""
    for a, b in zs:
        for z in range(a, b + 1):
            s.fill(x, y0, z, x, y1, z, None)
        for z, f in ((a, "north"), (b, "south")):
            s.put(x, y1, z, "smooth_sandstone_stairs", facing=f, half="top")


def manger(s, x, z0, z1):
    for z in range(z0, z1 + 1):
        s.put(x, 1, z, "hay_block" if z % 3 else "water_cauldron", **({"axis": "y"} if z % 3 else {"level": 3}))


def camel(s, x, z):
    """Tied to a post."""
    s.put(x - 1, 1, z, "murim_fence"), s.mark(x, 1, z, "minecraft:camel")


def caravan_small(s):
    """One hall, and a yard for a few camels."""
    s.fill(0, 0, 0, 16, 0, 15, "smooth_sandstone"), box(s, 0, 0, 16, 6)
    way_in(s, 7, 6, double=True), slits(s, "S", 6, 2, 4, 11, 13), slits(s, "N", 0, 3, 7, 13), slits(s, "W", 0, 3), slits(s, "E", 16, 3), vigas(s, (1, 3, 5, 10, 12, 14), 6, 4)
    s.fill(10, 1, 1, 10, 4, 5, E), s.fill(10, 1, 4, 10, 2, 4, None), ladder(s, 1, 1, "east", 1, 5)
    for z in range(7, 16):
        for x in (0, 16):
            s.fill(x, 1, z, x, 3, z, E), s.put(x, 4, z, "smooth_sandstone_slab", type="bottom")
    for x in range(0, 17):
        s.fill(x, 1, 15, x, 3, 15, E), s.put(x, 4, 15, "smooth_sandstone_slab", type="bottom")
    s.gate(5, 11, 15, "red_lacquer", y=4), s.fill(6, 0, 15, 10, 0, 15, "murim_paving"), s.put(8, 4, 16, "inn_sign", facing="south", hanging=False), s.lamp(8, 4, 15)
    shade(s, 1, 8, 4, 13, 1, "ochre", 3, False), manger(s, 1, 9, 12), shade(s, 12, 8, 15, 13, 1, "red", 3, False), s.lamp(4, 3, 10), s.lamp(12, 3, 10), camel(s, 3, 11)
    s.items("murim_low_table 13 1 9;teapot 13 2 9;red_cushion 12 1 9 E;red_cushion 14 1 9 W;murim_low_table 13 1 12;bowls 13 2 12;red_cushion 12 1 12 E;red_cushion 14 1 12 W;barrel 5 1 14;rice_sacks 4 1 14;murim_trunk 12 1 14 N;fabric_rolls 13 1 14 N;wine_jar 6 1 7;wine_jar 5 1 7"
            ";murim_counter 4 1 2 S;murim_counter 5 1 2 S;murim_counter 6 1 2 S;abacus 5 2 2;wine_cups 6 2 2;brick_stove 3 1 1;wine_jar 5 1 1;wine_jar 6 1 1;hanging_food 4 4 1;murim_low_table 3 1 4;bowls 3 2 4;red_cushion 2 1 4 E;red_cushion 4 1 4 W;murim_low_table 8 1 3;teapot 8 2 3;red_cushion 7 1 3 E;red_cushion 9 1 3 W"
            ";floor_mattress 12 1 2 S;floor_mattress 13 1 2 S;floor_mattress 14 1 2 S;floor_mattress 15 1 2 S;murim_trunk 15 1 5 N;murim_wash_stand 14 1 5 N")
    s.lamp(4, 4, 3), s.lamp(8, 4, 4), s.lamp(13, 4, 4), s.mark(5, 1, 3, "villager"), s.mark(9, 1, 5, "villager")
    shade(s, 3, 1, 7, 4, 6, "green"), s.items("murim_low_table 5 6 2;teapot 5 7 2;red_cushion 4 6 2 E;red_cushion 6 6 2 W;wine_jar 10 6 1;wine_jar 11 6 1;fabric_rolls 13 6 3;rice_sacks 14 6 4")


def caravan(s, storey=False):
    """A great court between four wings: camels on one side, rooms on the other, the hall at its end."""
    s.fill(0, 0, 0, 28, 0, 26, "murim_paving")
    box(s, 0, 0, 28, 7), box(s, 0, 7, 6, 26, floor="coarse_dirt"), box(s, 22, 7, 28, 26), box(s, 6, 20, 11, 26), box(s, 17, 20, 22, 26)
    # what the wings share stays walls, their rims go
    for x0, x1 in ((1, 5), (23, 27)):
        s.fill(x0, 6, 7, x1, 7, 7, None), s.fill(x0, 5, 7, x1, 5, 7, E), s.fill(x0, 1, 7, x1, 4, 7, E)
    for x in (6, 22):
        s.fill(x, 6, 21, x, 7, 25, None), s.fill(x, 5, 21, x, 5, 25, E)
    # the hall
    way_in(s, 14, 7, double=True), s.fill(9, 1, 1, 9, 4, 6, E), s.fill(20, 1, 1, 20, 4, 6, E), s.fill(9, 1, 4, 9, 2, 4, None), s.fill(20, 1, 4, 20, 2, 4, None)
    slits(s, "S", 7, 8, 11, 12, 17, 18, 20), slits(s, "N", 0, 3, 6, 12, 14, 16, 23, 25), slits(s, "W", 0, 3), slits(s, "E", 28, 3)
    # camels
    arches(s, 6, ((9, 11), (13, 15), (17, 19)), 1, 3), manger(s, 1, 9, 18), camel(s, 3, 12), camel(s, 3, 16), slits(s, "W", 0, 10, 14, 18, y=3, h=1)
    for z in (10, 14, 18):
        s.lamp(4, 4, z)
    s.fill(1, 1, 20, 5, 4, 20, E), s.fill(3, 1, 20, 3, 2, 20, None), s.items("hay_block 1 1 25;hay_block 2 1 25;hay_block 1 2 25;hay_block 1 1 24;rice_sacks 4 1 25;barrel 5 1 25"), s.lamp(3, 4, 23)
    way_in(s, 11, 22, "E"), s.fill(6, 1, 22, 6, 2, 22, None), s.items("murim_trunk 7 1 25 N;murim_trunk 8 1 25 N;fabric_rolls 7 1 21;fabric_rolls 8 1 21;fabric_rolls 8 2 21;wine_jar 10 1 21;merchant_scale 9 1 25"), s.lamp(8, 4, 23), slits(s, "S", 26, 3, 8)
    # rooms
    for z in (11, 15, 19):
        s.fill(23, 1, z + 1, 27, 4, z + 1, E) if z < 19 else s.fill(23, 1, 20, 27, 4, 20, E)
    for i, z in enumerate((8, 13, 17, 23)):
        way_in(s, 22, z + (1 if i < 1 else 0), "W") if i < 3 else None
        s.items(f"floor_mattress 26 1 {z + 1} W;murim_trunk 27 1 {z} W;murim_low_table 24 1 {z + 1};teapot 24 2 {z + 1}"), s.lamp(25, 4, z + 1), slits(s, "E", 28, z + 1)
    way_in(s, 17, 22, "W"), s.fill(22, 1, 22, 22, 2, 22, None), s.items("murim_scholar_desk 20 1 24 N;murim_stool 20 1 23 S;scroll_rack 18 1 25 N;scroll_rack 19 1 25 N;sword_rack 21 1 25 N"), s.lamp(20, 4, 23), slits(s, "S", 26, 20, 25)
    # the gate, tiles over it
    s.fill(11, 1, 20, 11, 9, 26, E), s.fill(17, 1, 20, 17, 9, 26, E), s.fill(12, 5, 20, 16, 5, 26, "red_lacquer_planks"), way_in(s, 11, 22, "E"), way_in(s, 17, 22, "W"), s.fill(11, 6, 21, 11, 7, 21, None), s.fill(17, 6, 21, 17, 7, 21, None)
    s.walls(11, 20, 17, 26, 6, 10, "red_lacquer", every=3, beam="painted_beam"), s.fill(11, 6, 24, 11, 7, 24, None), s.fill(17, 6, 24, 17, 7, 24, None)
    for a, z in (("S", 26), ("N", 20)):
        s.window(12, 13, z, a, "court", 7, 9), s.window(15, 16, z, a, "court", 7, 9), s.fill(12, 4, z, 16, 4, z, "painted_beam", axis="x")
    s.roof(11, 20, 17, 26, 11, side=2, hip=3, wood="red_lacquer", great=True), s.items("war_drum 14 6 23 S;murim_low_table 13 6 22;teapot 13 7 22;red_cushion 12 6 22 E"), s.lamp(14, 9, 23), s.lamp(14, 4, 23)
    s.put(14, 4, 27, "inn_sign", facing="south", hanging=False), s.lamp(12, 3, 26), s.lamp(16, 3, 26)
    vigas(s, (8, 10, 12, 16, 18, 20), 7, 4), vigas(s, (1, 3, 5, 8, 10, 18, 20, 23, 25, 27), 26, 4)
    # the court
    s.fill(12, 0, 12, 16, 0, 16, "cut_sandstone"), s.fill(13, 0, 13, 15, 0, 15, "water"), s.fill(13, -1, 13, 15, -1, 15, "cut_sandstone")
    for x, z in ((10, 11), (18, 17)):
        s.put(x, 0, z, "grass_block"), palm(s, x, 1, z, 7)
    shade(s, 17, 9, 20, 13, 1, "red", 3, False), s.items("murim_low_table 18 1 10;bowls 18 2 10;red_cushion 17 1 10 E;red_cushion 19 1 10 W;murim_low_table 19 1 12;teapot 19 2 12;red_cushion 18 1 12 E;red_cushion 20 1 12 W;murim_trunk 9 1 18 S;barrel 10 1 18;barrel 9 1 19;rice_sacks 8 1 19;fabric_rolls 8 1 18;stone_lantern 12 1 18;stone_lantern 16 1 11;wine_jar 7 1 8;wine_jar 8 1 8"), s.lamp(17, 3, 11)
    # inside the hall
    s.items("""murim_counter 11 1 2;murim_counter 12 1 2;murim_counter 13 1 2;abacus 12 2 2;wine_cups 13 2 2;murim_display_case 11 1 1;wine_jar 12 1 1;wine_jar 13 1 1;murim_low_table 17 1 3;bowls 17 2 3;red_cushion 16 1 3 E;red_cushion 18 1 3 W;red_cushion 17 1 4 N;murim_low_table 12 1 5;teapot 12 2 5;red_cushion 11 1 5 E;red_cushion 13 1 5 W;pipa 19 1 6 W;dance_drum 18 1 6
        brick_stove 1 1 1;brick_stove 2 1 1;murim_counter 3 1 1;steamer_baskets 3 2 1;murim_counter 4 1 1;bowls 4 2 1;hanging_food 2 4 2;hanging_food 4 4 2;rice_sacks 1 1 5 E;rice_sacks 1 1 6 E;wine_jar 8 1 1;wine_jar 7 1 1;wine_jar 7 2 1
        floor_mattress 22 1 2 S;floor_mattress 24 1 2 S;floor_mattress 26 1 2 S;murim_trunk 23 1 1;murim_trunk 25 1 1;murim_clothes_rack 27 1 5 W;murim_wash_stand 24 1 6 N""")
    s.lamp(4, 4, 4), s.lamp(12, 4, 4), s.lamp(17, 4, 5), s.lamp(24, 4, 4), s.mark(12, 1, 3, "villager"), s.mark(5, 1, 3, "villager"), s.mark(20, 1, 22, "villager")
    if storey:
        # rooms on the roof of the hall, a gallery before them
        box(s, 0, 0, 28, 5, 6), s.fill(1, 5, 6, 27, 5, 6, "murim_planks")
        for x in (9, 18):
            s.fill(x, 6, 1, x, 9, 4, E)
        for x in (4, 13, 23):
            way_in(s, x, 5, y=6), slits(s, "N", 0, x, x + 1, y=7), slits(s, "S", 5, x + 2, x - 2, y=7)
            s.items(f"red_lacquer_canopy_bed {x + 3} 6 2 S;murim_wardrobe {x - 2} 6 1;murim_low_table {x} 6 2;teapot {x} 7 2;red_cushion {x - 1} 6 2 E;red_cushion {x + 1} 6 2 W;floor_lamp {x + 1} 6 1"), s.lamp(x, 9, 3)
        vigas(s, (2, 5, 8, 11, 14, 17, 20, 23, 26), 5, 9), awning(s, 12, 16, 6, 9, "green")
        # up to their own roof
        ladder(s, 10, 6, "south", 6, 10), s.put(10, 11, 5, None)
        for x in range(1, 28):
            s.put(x, 6, 7, "murim_balustrade") if x not in (1, 2, 3, 4, 5, 23, 24, 25, 26, 27) else None
        shade(s, 1, 9, 5, 13, 6, "blue"), shade(s, 23, 10, 27, 14, 6, "ochre")
    else:
        shade(s, 10, 1, 18, 5, 6, "red"), shade(s, 1, 10, 5, 16, 6, "ochre"), s.items("murim_low_table 13 6 3;teapot 13 7 3;red_cushion 12 6 3 E;red_cushion 14 6 3 W;floor_mattress 3 6 12 S;floor_mattress 4 6 12 S")
    # up from the court, against the hall
    for k in range(5):
        s.fill(21, 1, 12 - k, 21, 1 + k, 12 - k, E), s.put(21, 1 + k, 12 - k, "smooth_sandstone_stairs", facing="north")
    s.fill(21, 5, 7, 21, 5, 7, E), s.put(21, 6, 7, None), s.put(21, 6, 8, None), s.fill(22, 1, 9, 22, 2, 9, E), s.fill(22, 3, 9, 22, 3, 9, E)
    s.fill(23, 1, 12, 23, 2, 12, None)
    s.items("wine_jar 26 6 24;wine_jar 25 6 24;fabric_rolls 24 6 22;lantern 27 6 20;lantern 1 6 20;lantern 10 6 24;lantern 18 6 24;rice_sacks 3 6 23")


GOODS = (("fabric_rolls", "jewel_stand", "fabric_rolls"), ("teapot", "merchant_scale", "wine_cups"), ("steamer_baskets", "bowls", "steamer_baskets"), ("books", "abacus", "jewel_stand"), ("bowls", "merchant_scale", "bowls"), ("fabric_rolls", "wine_cups", "fabric_rolls"))
BEHIND = ("fabric_rolls", "wine_jar", "brick_stove", "scroll_rack", "rice_sacks", "murim_trunk")


def bazaar(s, n=4):
    """Two rows of niches in the earth, and a lane between them under cloths."""
    s.loot = "market"
    w = 5 * n
    s.fill(0, 0, 0, w, 0, 16, "murim_paving")
    for side, z0, z1, front in ((0, 0, 4, 4), (1, 12, 16, 12)):
        box(s, 0, z0, w, z1, floor="smooth_sandstone")
        for i in range(n):
            x = 5 * i
            if i:
                s.fill(x, 1, z0 + 1, x, 4, z1 - 1, E)
            s.fill(x + 1, 1, front, x + 4, 3, front, None), s.put(x + 1, 3, front, "smooth_sandstone_stairs", facing="west", half="top"), s.put(x + 4, 3, front, "smooth_sandstone_stairs", facing="east", half="top")
            f, k = ("S", (i + 3 * side) % 6) if side == 0 else ("N", (i + 3 * side) % 6)
            d = 1 if side == 0 else -1
            for a, g in zip((2, 3, 4), GOODS[k]):
                s.item(f"murim_counter {x + a} 1 {front} {f}"), s.item(f"{g} {x + a} 2 {front} {f}")
            s.item(f"{BEHIND[k]} {x + 2} 1 {z0 + 1 if side == 0 else z1 - 1} {f}"), s.item(f"{BEHIND[k]} {x + 4} 1 {z0 + 1 if side == 0 else z1 - 1} {f}")
            s.lamp(x + 3, 4, z0 + 2), slits(s, "N" if side == 0 else "S", z0 if side == 0 else z1, x + 3, y=3, h=1)
            vigas(s, (x + 1, x + 4), front, 4, f)
    for i in range(n + 1):  # the cloths are stretched from beam to beam
        s.fill(5 * i, 6, 5, 5 * i, 6, 11, "murim_beam", axis="z"), s.lamp(5 * i, 5, 8)
        if i < n:
            s.fill(5 * i + 1, 6, 5, 5 * i + 4, 6, 11, CLOTHS[i % 4] + "_canvas")
    for z in (1, 13):
        ladder(s, 1, z, "east", 1, 5)
    s.mark(3, 1, 3, "villager"), s.mark(8, 1, 13, "villager"), s.mark(w - 2, 1, 3, "villager")
    s.items(f"wine_jar 3 6 2;wine_jar 4 6 2;rice_sacks 8 6 3;fabric_rolls 7 6 14;wine_jar 12 6 14;lantern {w - 1} 6 1;lantern {w - 1} 6 15;lantern 1 6 3;lantern 1 6 15;stone_lantern 0 1 6;stone_lantern {w} 1 10;barrel 10 1 5;barrel 11 1 5;rice_sacks 5 1 11")


def souk(s):
    """Stalls on carpets below one great cloth."""
    s.loot = "market"
    s.fill(0, 0, 0, 14, 0, 12, "murim_paving")
    for x in (0, 7, 14):
        for z in (0, 6, 12):
            s.put(x, 0, z, "cut_sandstone"), s.fill(x, 1, z, x, 4, z, "murim_pillar", axis="y")
        s.fill(x, 5, 0, x, 5, 12, "murim_beam", axis="z"), s.lamp(x, 4, 3), s.lamp(x, 4, 9)
    s.fill(1, 5, 0, 6, 5, 12, CLOTHS[0] + "_canvas"), s.fill(8, 5, 0, 13, 5, 12, CLOTHS[2] + "_canvas")
    for (x, z, f), g, b in zip(((2, 2, "S"), (9, 2, "S"), (2, 9, "N"), (9, 9, "N")), GOODS, BEHIND):
        d = -1 if f == "S" else 1
        for a, k in enumerate(g):
            s.item(f"murim_counter {x + a} 1 {z} {f}"), s.item(f"{k} {x + a} 2 {z} {f}")
        s.item(f"{b} {x} 1 {z + 2 * d if z + 2 * d >= 0 else 0} {f}"), s.item(f"{b} {x + 2} 1 {z + 2 * d if z + 2 * d >= 0 else 0} {f}")
    s.items("murim_low_table 4 1 6;teapot 4 2 6;red_cushion 3 1 6 E;red_cushion 5 1 6 W;murim_low_table 11 1 6;bowls 11 2 6;red_cushion 10 1 6 E;red_cushion 12 1 6 W;stone_lantern 0 1 4;stone_lantern 14 1 8;barrel 14 1 1;rice_sacks 14 1 2;wine_jar 0 1 10;wine_jar 0 1 11"), s.mark(4, 1, 4, "villager"), s.mark(11, 1, 7, "villager")


def oasis(s, long=False):
    """Water, palms and gardens, where the plains have paddies."""
    X, Z = (23, 11) if long else (16, 16)
    cx, cz, rx, rz = X / 2, Z / 2, (8 if long else 4.6), (2.6 if long else 4.2)
    for x in range(X + 1):
        for z in range(Z + 1):
            d = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + .12 * ((x * 7 + z * 3) % 5 - 2) / 2
            s.put(x, 0, z, "water" if d < 1 else "grass_block" if d < 2.1 else "sand")
            if d < 1:
                s.put(x, -1, z, "sand"), s.put(x, 1, z, "lily_pad") if s.r.random() < .08 else None
            elif d < 1.5 and s.r.random() < .3:
                s.fill(x, 1, z, x, s.r.randint(1, 3), z, "sugar_cane")
            elif d < 2.1 and s.r.random() < .3:
                s.put(x, 1, z, s.r.choice(["short_grass", "fern", "blue_orchid"]))
    beds = ((1, 1), (17, 1), (1, 8), (17, 8)) if long else ((1, 1), (11, 1), (1, 13), (11, 13))
    for i, (x0, z0) in enumerate(beds):
        crop = ("carrots", "wheat", "beetroots", "potatoes")[i]
        for x in range(x0, x0 + 5):
            for z in range(z0, z0 + 3):
                s.fill(x, 1, z, x, 3, z, None)
                if z == z0 + 1:
                    s.put(x, 0, z, "water"), s.put(x, -1, z, "sand")
                else:
                    s.put(x, 0, z, "farmland", moisture=7), s.put(x, 1, z, crop, age=3 if crop == "beetroots" else 7)
    for x, z, h in ((7, 1, 7), (15, 2, 6), (8, 10, 8), (14, 10, 6)) if long else ((2, 6, 7), (14, 5, 8), (13, 11, 6), (4, 11, 7), (8, 2, 6)):
        s.fill(x, 0, z, x, 0, z, "grass_block"), s.fill(x, 1, z, x, 3, z, None), palm(s, x, 1, z, h)
    for x, z in ((9, 1), (13, 10), (12, 1)) if long else ((9, 1), (8, 14)):
        s.fill(x, 0, z, x, 0, z, "grass_block"), s.fill(x, 1, z, x, 3, z, None), s.item(f"stone_lantern {x} 1 {z}")
    s.items(f"stone_lantern 0 1 {Z // 2};stone_lantern {X} 1 {Z // 2};murim_bench 0 1 {Z // 2 + 2} E;wine_jar {X} 1 {Z // 2 + 1}")


SAND = {"white_plaster": E, "ochre_plaster": E, "framed_white_plaster": "framed_ochre_plaster", "stone_bricks": "cut_sandstone", "andesite": "sandstone", "polished_andesite": "smooth_sandstone", "cracked_stone_bricks": "sandstone", "mossy_stone_bricks": "cut_sandstone",
        "stone_brick_stairs": "smooth_sandstone_stairs", "stone_brick_wall": "sandstone_wall", "stone_brick_slab": "smooth_sandstone_slab", "grass_block": "sand", "dirt_path": "smooth_sandstone"}
RAMPART = {**SAND, "stone_bricks": E, "cracked_stone_bricks": E, "mossy_stone_bricks": "packed_mud", "andesite": "packed_mud", "polished_andesite": "cut_sandstone", "stone_brick_slab": "smooth_sandstone_slab"}


def plastered(draw):
    """Ochre plaster over the earth, but for the foot of the walls and their rim."""
    def drawn(s):
        draw(s), s.tile()
        top = {}
        for (x, y, z), (name, *_) in s.b.items():
            if name == "ctdmod:rammed_earth":
                top[x, z] = max(top.get((x, z), 0), y)
        for (x, y, z), (name, *_) in list(s.b.items()):
            below = s.b.get((x, y - 1, z), ("",))[0]
            if name == "ctdmod:rammed_earth" and y > 1 and below != "ctdmod:smooth" and y % 5 != 0 and y % 5 != 1:
                s.put(x, y, z, "ochre_plaster")
    return drawn


def desert(old):
    tiled = {n: dressed(old[n], SAND, tiles="brown") for n in ("dojo", "dojo_stage", *TOWNS, *CITIES, "temple", "pagoda", "well", "well_wood", "paifang", "treasure_pavilion", "music_house")}
    flat = {n: dressed(old[n], {**SAND, "framed_white_plaster": E, "framed_ochre_plaster": E}, True, "brown") for n in ("apothecary", "smithy", "smithy_yard", "herbalist_wide", "noodles", "tea_house", "escort", "stall_food", "stall_cloth", "stall_tea", "town_weaver", "town_balcony", "manor", "manor_garden", "vegetables")}
    wall = {n: dressed(old[n], RAMPART, tiles="brown") for n in ("city_gate", "postern", "watchtower")}
    lands = {**{"desert_" + n: d for n, d in {**tiled, **flat, **wall}.items()},
            "earth_small": plastered(earth_small), "earth_steps": earth_steps, "earth_court": plastered(earth_court), "earth_twins": earth_twins, "earth_tower": plastered(earth_tower),
            "caravan_small": plastered(dressed(caravan_small, {}, tiles="brown")), "caravan": plastered(dressed(caravan, {}, tiles="brown")), "caravan_storey": plastered(dressed(lambda s: caravan(s, True), {}, tiles="brown")), "bazaar": bazaar, "souk": souk, "oasis": oasis, "oasis_long": lambda s: oasis(s, True),
            "tree_palm": lambda s: palm(s, 0, 1, 0, 7), "tree_palm_small": lambda s: palm(s, 0, 1, 0, 5)}
    return {n: stocked(d, "desert", ("house", "market")) for n, d in lands.items()}


FLAT = {"earth_small", "earth_steps", "earth_court", "earth_twins", "earth_tower", "caravan_small", "caravan", "caravan_storey", "bazaar", "souk", "oasis", "oasis_long"}
ON_WALL = {"desert_city_gate": 6, "desert_postern": 5, "desert_watchtower": 6}
# One comes up there
ROOFS = {"earth_small": 6, "earth_steps": 11, "earth_court": 6, "earth_twins": 6, "earth_tower": 11, "caravan_small": 6, "caravan": 6, "caravan_storey": 11, "bazaar": 6}
