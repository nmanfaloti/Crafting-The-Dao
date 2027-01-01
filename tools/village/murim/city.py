"""What only the great village has: its wall and gates, the greatest inn, the treasure pavilion, the house of music, two manors."""
from town import climb, eaves

R = "red_lacquer"
WALL = 6  # height of the town wall, whose walk is on its last layer


def stone(s, x0, y0, z0, x1, y1, z1):
    """Of the town wall: worn, darker at its foot."""
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                s.put(x, y, z, s.r.choice(["polished_andesite", "andesite", "stone_bricks"] if y < 2 else ["stone_bricks"] * 9 + ["cracked_stone_bricks", "andesite", "mossy_stone_bricks" if y < 5 else "stone_bricks"]))


def crenels(s, x0, x1, z, y, tall=True):
    """The side of the enemy has merlons, the other a low parapet."""
    for x in range(x0, x1 + 1):
        s.put(x, y, z, "stone_bricks" if tall else "stone_brick_wall")
        if tall and x % 3 != 1:
            s.put(x, y + 1, z, "stone_brick_slab", type="bottom")


def loft(s, x0, z0, x1, z1, y, over=(2, 2), side=2, floor="murim_planks"):
    """A skirt of tiles around a storey whose roof would be under y, and the floor of the next, one block smaller."""
    s.roof(x0, z0, x1, z1, y, over=over, side=side, hip=9, wood=R, great=True), s.tile()
    s.fill(x0 + 1, y, z0 + 1, x1 - 1, y + 9, z1 - 1, None)
    s.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, floor)


def city_gate(s):
    """A mass of stone the street goes through, and a guard hall with two roofs on it."""
    top = WALL + 1
    stone(s, 0, 0, 2, 26, WALL, 6), stone(s, 1, 0, 0, 25, top, 8)
    s.fill(9, 1, 0, 17, 5, 8, None), s.fill(9, 0, -2, 17, 0, 10, "murim_paving")
    for z in range(9):
        s.put(9, 5, z, "stone_brick_stairs", facing="west", half="top"), s.put(17, 5, z, "stone_brick_stairs", facing="east", half="top")
    # its leaves stay open
    for x in (9, 17):
        s.fill(x, 1, 3, x, 4, 6, R + "_planks"), s.fill(x, 1, 7, x, 4, 7, R + "_pillar", axis="y"), s.fill(x, 1, 2, x, 4, 2, R + "_pillar", axis="y")
    for z in (2, 6):
        s.fill(9, 6, z, 17, 6, z, R + "_beam", axis="x"), s.lamp(11, 5, z), s.lamp(15, 5, z)
    s.fill(8, 6, 9, 18, 6, 9, "painted_beam", axis="x")
    for x in (8, 18):
        s.fill(x, 0, 9, x, 5, 9, R + "_pillar", axis="y"), s.lamp(x + (1 if x < 13 else -1), 5, 9)
    for x in range(8, 19):
        s.put(x, 7, 9, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, 6, 10, "gray_roof_eave", facing="north", half="top")
    crenels(s, 1, 7, 8, top + 1), crenels(s, 19, 25, 8, top + 1), crenels(s, 8, 18, 8, top + 1, False), crenels(s, 3, 23, 0, top + 1, False)
    for x, f in ((0, "east"), (26, "west")):
        for z in (3, 4, 5):
            s.put(x, top, z, "stone_brick_stairs", facing=f)
        s.put(x, top, 6, "stone_bricks"), s.put(x, top, 2, "stone_brick_wall")
    # up from the street
    for k in range(top):
        for x, f in ((8 - k, "west"), (18 + k, "east")):
            for z in (-1, -2):
                stone(s, x, 0, z, x, k, z), s.put(x, k + 1, z, "stone_brick_stairs", facing=f)
    for x in (1, 25):
        for z in (-1, -2):
            stone(s, x, 0, z, x, top, z)
        s.put(x, top + 1, -2, "stone_brick_wall")
    s.put(2, top, -1, "stone_bricks"), s.put(2, top, -2, "stone_bricks"), s.put(24, top, -1, "stone_bricks"), s.put(24, top, -2, "stone_bricks")
    # the hall of the guards
    s.fill(5, top, 1, 21, top, 7, R + "_planks")
    s.walls(5, 1, 21, 7, 8, 12, R, every=4, beam="painted_beam")
    for a in (5, 9, 13, 17):
        s.window(a + 1, a + 3, 7, kind="court", y0=9, y1=11), s.window(a + 1, a + 3, 1, "N", "court", 9, 11)
    s.door(5, 4, "W", False, 8), s.door(21, 4, "E", False, 8)
    s.roof(5, 1, 21, 7, 13, over=(2, 2), side=2, hip=9, wood=R, great=True), s.tile(), s.fill(6, 13, 2, 20, 22, 6, None)
    s.walls(6, 2, 20, 6, 13, 16, R, every=7, beam="painted_beam")
    for a in (7, 14):
        s.window(a, a + 5, 6, kind="court", y0=14, y1=15), s.window(a, a + 5, 2, "N", "court", 14, 15)
    s.roof(6, 2, 20, 6, 17, side=2, hip=3, wood=R, great=True)
    s.items("war_drum 13 8 6 N;sword_rack 8 8 6 N;sword_rack 9 8 6 N;sword_rack 17 8 6 N;murim_trunk 19 8 6 N;murim_low_table 9 8 3;bowls 9 9 3;blue_cushion 8 8 3 E;blue_cushion 10 8 3 W;floor_mattress 17 8 2 E;floor_mattress 19 8 2 E;murim_low_table 13 8 2;books 13 9 2;barrel 7 8 2")
    for x in (9, 13, 17):
        s.put(x, 16, 4, R + "_beam", axis="x"), s.put(x, 15, 4, "chain", axis="y"), s.put(x, 14, 4, "chain", axis="y"), s.put(x, 13, 4, "chain", axis="y"), s.lamp(x, 12, 4)
    s.fill(7, 16, 4, 19, 16, 4, R + "_beam", axis="x")
    s.items("stone_lantern 7 1 10;stone_lantern 19 1 10")


def postern(s):
    """The small gate: a door in the wall, a roof over the walk."""
    stone(s, 0, 0, 0, 12, WALL, 6)
    s.fill(4, 1, 0, 8, 4, 6, None), s.fill(4, 0, -1, 8, 0, 8, "murim_paving")
    for x in (4, 8):
        s.fill(x, 1, 2, x, 4, 5, "murim_planks"), s.fill(x, 1, 0, x, 4, 1, "murim_pillar", axis="y"), s.fill(x, 1, 6, x, 4, 6, "murim_pillar", axis="y")
    s.fill(4, 5, 0, 8, 5, 0, "murim_beam", axis="x"), s.fill(4, 5, 6, 8, 5, 6, "murim_beam", axis="x"), s.lamp(6, 4, 3), s.lamp(6, 4, 6), s.lamp(6, 4, 0)
    crenels(s, 0, 12, 6, 7), crenels(s, 0, 12, 0, 7, False)
    for x in (2, 10):
        for z in (1, 5):
            s.fill(x, 7, z, x, 9, z, "murim_pillar", axis="y")
        s.fill(x, 10, 2, x, 10, 4, "murim_beam", axis="z")
    for z in (1, 5):
        s.fill(2, 10, z, 10, 10, z, "murim_beam", axis="x")
    s.roof(2, 1, 10, 5, 11, side=2, hip=2), s.lamp(4, 9, 1), s.lamp(8, 9, 1), s.lamp(4, 9, 5), s.lamp(8, 9, 5)
    s.items("murim_bench 6 7 4 N;barrel 9 7 4;sword_rack 3 7 4 N;stone_lantern 2 1 8;stone_lantern 10 1 8")


def watchtower(s):
    """At each corner of the wall. The walk comes in from the two sides that are not outside."""
    stone(s, 0, 0, 0, 10, WALL, 10)
    for x, z in ((0, 0), (10, 0), (0, 10), (10, 10)):
        stone(s, x, 7, z, x, 7, z)
    s.fill(1, WALL, 1, 9, WALL, 9, R + "_planks")
    s.walls(1, 1, 9, 9, 7, 11, R, every=4, beam="painted_beam", sill="stone_bricks")
    for a in (2, 6):
        for at, side in ((9, "S"), (9, "E")):
            s.window(a, a + 2, at, side, "court", 8, 10)
    s.door(1, 5, "W", False, 7), s.door(5, 1, "N", False, 7), s.window(2, 4, 1, "N", "court", 8, 10), s.window(6, 8, 1, "N", "court", 8, 10), s.window(2, 4, 1, "W", "court", 8, 10), s.window(6, 8, 1, "W", "court", 8, 10)
    loft(s, 1, 1, 9, 9, 12, floor=R + "_planks")
    s.walls(2, 2, 8, 8, 13, 16, R, every=3, beam="painted_beam")
    for a, b in ((3, 4), (6, 7)):
        for at, side in ((8, "S"), (2, "N"), (8, "E"), (2, "W")):
            s.window(a, b, at, side, "court", 14, 15)
    s.roof(2, 2, 8, 8, 17, side=2, hip=2, wood=R, great=True)
    for y in range(7, 13):
        s.put(8, y, 8, "ladder", facing="north")
    s.put(8, 13, 8, R + "_pillar", axis="y"), s.put(7, 12, 7, None)
    for y in range(7, 13):
        s.put(8, y, 8, None), s.put(7, y, 7, "ladder", facing="north"), s.put(7, y, 8, R + "_planks")
    s.items("war_drum 5 13 5 S;sword_rack 3 7 8 N;sword_rack 4 7 8 N;barrel 8 7 2;barrel 7 7 2;murim_low_table 4 7 4;teapot 4 8 4;blue_cushion 3 7 4 E;blue_cushion 5 7 4 W")
    s.lamp(5, 11, 5), s.lamp(4, 16, 5), s.lamp(6, 16, 5)


def inn_great(s):
    """Three storeys of galleries around one hall, and the feasts over them, under the roof."""
    s.base(0, 0, 24, 14)
    posts = (0, 6, 12, 18, 24)
    for f in (0, 5, 10):
        s.walls(0, 0, 24, 12, f + 1, f + 4, R, every=6, beam="painted_beam")
        if f:
            s.fill(0, f, 0, 24, f, 14, "murim_planks"), s.fill(9, f, 5, 15, f, 8, None)
            for x in range(25):
                if x not in posts:
                    s.put(x, f + 1, 14, R + "_balustrade")
            s.put(0, f + 1, 13, R + "_balustrade"), s.put(24, f + 1, 13, R + "_balustrade")
        for x in posts:
            s.fill(x, f + 1, 14, x, f + 3, 14, R + "_pillar", axis="y"), s.put(x, f + 4, 13, R + "_beam", axis="z")
        s.fill(0, f + 4, 14, 24, f + 4, 14, "painted_beam", axis="x")
        for a in (0, 6, 12, 18):
            s.window(a + 1, a + 5, 0, "N", "diamond", f + 2, f + 3)
        for a in (0, 18) if f else (0, 6, 12, 18):
            s.window(a + 2, a + 4, 12, kind="diamond" if f == 0 else "court", y0=f + 2, y1=f + 3)
        for a, b in ((2, 5), (7, 10)):
            s.window(a, b, 0, "W", "diamond", f + 2, f + 3), s.window(a, b, 24, "E", "diamond", f + 2, f + 3)
        for x in (3, 9, 15, 21):
            s.lamp(x, f + 3, 14)
    s.fill(11, 1, 12, 13, 4, 12, None), s.put(11, 4, 12, "painted_beam", axis="x"), s.put(12, 4, 12, "painted_beam", axis="x"), s.put(13, 4, 12, "painted_beam", axis="x")
    s.put(13, 1, 12, "white_plaster"), s.put(13, 2, 12, "diamond_lattice"), s.put(13, 3, 12, "diamond_lattice")
    s.door(11, 12), s.window(11, 12, 12, kind="diamond", y0=3, y1=3)
    for f in (5, 10):
        s.door(9, 12, "S", True, f + 1), s.door(14, 12, "S", True, f + 1), eaves(s, -1, 25, 15, f)
    loft(s, 0, 0, 24, 12, 15, (2, 4))
    s.walls(1, 1, 23, 11, 16, 20, R, every=4, beam="painted_beam")
    for a in (1, 5, 9, 13, 17):
        s.window(a + 1, a + 3, 11, kind="court", y0=18, y1=19), s.window(a + 1, a + 3, 1, "N", "court", 18, 19)
    s.window(20, 22, 11, kind="court", y0=18, y1=19), s.window(4, 8, 1, "W", "court", 18, 19), s.window(4, 8, 23, "E", "court", 18, 19)
    s.roof(1, 1, 23, 11, 21, side=2, hip=4, wood=R, great=True)
    s.steps(9, 15, 16), s.fill(-1, 0, 15, 25, 0, 15, "stone_bricks")
    # rooms on both sides of the galleries
    for f in (5, 10):
        for x in (6, 18):
            s.fill(x, f + 1, 1, x, f + 4, 11, "white_plaster")
            s.door(x, 3, "E" if x < 12 else "W", False, f + 1), s.door(x, 9, "E" if x < 12 else "W", False, f + 1)
        s.fill(1, f + 1, 6, 5, f + 4, 6, "white_plaster"), s.fill(19, f + 1, 6, 23, f + 4, 6, "white_plaster")
        for x in range(8, 17):
            s.put(x, f + 1, 4, R + "_balustrade"), s.put(x, f + 1, 9, R + "_balustrade")
        for z in range(5, 9):
            s.put(8, f + 1, z, R + "_balustrade"), s.put(16, f + 1, z, R + "_balustrade")
        u = f + 1
        s.items(f"""{R}_canopy_bed 1 {u} 2 S;{R}_wardrobe 4 {u} 1 S;{R}_low_table 3 {u} 4;teapot 3 {u + 1} 4;red_cushion 2 {u} 4 E;{R}_trunk 1 {u} 5 E
            floor_mattress 1 {u} 8 S;floor_mattress 2 {u} 8 S;{R}_low_table 3 {u} 10;wine_cups 3 {u + 1} 10;red_cushion 2 {u} 10 E;{R}_wash_stand 5 {u} 11 N
            {R}_canopy_bed 23 {u} 2 S;{R}_dresser 20 {u} 1 S;{R}_mirror 20 {u + 1} 1 S;folding_screen 21 {u} 4 S;{R}_trunk 23 {u} 5 W
            floor_mattress 23 {u} 8 S;floor_mattress 22 {u} 8 S;{R}_scholar_desk 21 {u} 11 N;books 23 {u} 11 W;{R}_trunk 23 {u} 10 W""")
        for x, z in ((3, 3), (3, 9), (21, 3), (21, 9), (7, 6), (17, 6), (12, 11)):
            s.lamp(x, f + 4, z)
        s.mark(4, u, 3, "villager")
    climb(s, 9, 1, 1, 0, 5, R), climb(s, 13, 2, -1, 5, 10, R), climb(s, 9, 3, 1, 10, 15, R)
    for x in range(10, 14):
        s.put(x, 16, 4, R + "_balustrade"), s.put(x, 16, 2, R + "_balustrade")
    # the light in the middle of the hall
    for x, low in ((10, 11), (12, 7), (14, 9)):
        for y in range(low + 1, 15):
            s.put(x, y, 7, "chain", axis="y")
        s.lamp(x, low, 7)
    s.items(f"""{R}_counter 2 1 4 S;{R}_counter 3 1 4 S;{R}_counter 4 1 4 S;{R}_counter 5 1 4 S;abacus 3 2 4 S;wine_cups 4 2 4 S;books 2 2 4 S;wine_jar 1 1 1;wine_jar 2 1 1;wine_jar 1 2 1;{R}_display_case 4 1 1 S;{R}_display_case 5 1 1 S;{R}_key_rack 3 2 1
        brick_stove 19 1 1;brick_stove 20 1 1;brick_stove 21 1 1;hanging_food 19 4 1;hanging_food 21 4 1;rice_sacks 23 1 1 W;rice_sacks 23 1 2 W;{R}_counter 19 1 4 S;{R}_counter 20 1 4 S;{R}_counter 21 1 4 S;steamer_baskets 20 2 4;bowls 21 2 4
        {R}_low_table 3 1 9;bowls 3 2 9;red_cushion 2 1 9 E;red_cushion 4 1 9 W;red_cushion 3 1 8 S;red_cushion 3 1 10 N;{R}_low_table 8 1 9;teapot 8 2 9;red_cushion 7 1 9 E;red_cushion 9 1 9 W
        {R}_low_table 17 1 9;wine_cups 17 2 9;red_cushion 16 1 9 E;red_cushion 18 1 9 W;{R}_low_table 21 1 9;steamer_baskets 21 2 9;red_cushion 20 1 9 E;red_cushion 22 1 9 W;red_cushion 21 1 8 S;red_cushion 21 1 10 N
        {R}_low_table 8 1 6;bowls 8 2 6;red_cushion 7 1 6 E;red_cushion 9 1 6 W;guqin_table 16 1 5 S;pipa 15 1 5 S;red_cushion 16 1 6 N;floor_lamp 6 1 1;floor_lamp 18 1 1
        {R}_bench 3 1 14 S;{R}_bench 6 1 13 S;{R}_bench 18 1 13 S;{R}_bench 21 1 14 S;wine_jar 23 1 14;{R}_low_table 3 6 13;teapot 3 7 13;{R}_low_table 21 6 13;teapot 21 7 13""")
    for x, z in ((3, 6), (21, 6), (3, 2), (21, 2), (7, 10), (17, 10), (12, 10)):
        s.lamp(x, 4, z)
    s.items("".join(f"{R}_low_table {x} 16 7;red_cushion {x} 16 6 S;red_cushion {x} 16 8 N;" for x in range(6, 19)) + "".join(f"{p} {x} 17 7;" for x, p in zip(range(6, 19, 2), ("bowls", "steamer_baskets", "wine_cups", "bowls", "teapot", "steamer_baskets", "bowls"))) +
            f"guqin_table 21 16 5 W;dance_drum 21 16 8 W;pipa 22 16 7 W;folding_screen 2 16 6 E;folding_screen 2 16 7 E;wine_jar 2 16 10;wine_jar 3 16 10;floor_lamp 2 16 2;floor_lamp 22 16 2;floor_lamp 22 16 10")
    for x in (5, 12, 19):
        s.lamp(x, 20, 5), s.lamp(x, 20, 8)
    s.mark(4, 1, 6, "villager"), s.mark(20, 1, 6, "villager"), s.mark(12, 16, 9, "villager")
    s.put(12, 4, 15, "inn_sign", facing="south", hanging=False), s.put(6, 3, 15, "inn_sign", facing="south", hanging=True), s.put(18, 3, 15, "inn_sign", facing="south", hanging=True)


def treasure_pavilion(s):
    """An auction hall below, what is for sale above it, and what is not at the top."""
    s.loot = "market"
    s.base(0, 0, 16, 12, floor=R + "_planks")
    s.walls(0, 0, 16, 12, 1, 4, R, every=4, beam="painted_beam")
    s.door(7, 12), s.put(9, 1, 12, "white_plaster"), s.window(9, 11, 12, kind="court"), s.put(5, 1, 12, "white_plaster"), s.window(5, 6, 12, kind="court")
    s.window(1, 3, 12, kind="court"), s.window(13, 15, 12, kind="court")
    for a in (1, 5, 9, 13):
        s.window(a, a + 2, 0, "N", "court")
    for a in (1, 5, 9):
        s.window(a, a + 2, 0, "W", "court"), s.window(a, a + 2, 16, "E", "court")
    loft(s, 0, 0, 16, 12, 5)
    s.walls(1, 1, 15, 11, 6, 9, R, every=7, beam="painted_beam")
    for a in (2, 9):
        s.window(a, a + 5, 11, kind="court", y0=7, y1=8), s.window(a, a + 5, 1, "N", "court", 7, 8)
    for a, b in ((2, 5), (7, 10)):
        s.window(a, b, 1, "W", "court", 7, 8), s.window(a, b, 15, "E", "court", 7, 8)
    loft(s, 1, 1, 15, 11, 10)
    s.walls(2, 2, 14, 10, 11, 14, R, every=6, beam="painted_beam")
    for a in (3, 9):
        s.window(a, a + 4, 10, kind="court", y0=12, y1=13), s.window(a, a + 4, 2, "N", "court", 12, 13)
    s.window(3, 9, 2, "W", "court", 12, 13), s.window(3, 9, 14, "E", "court", 12, 13)
    s.roof(2, 2, 14, 10, 15, side=2, hip=4, wood=R, great=True)
    climb(s, 6, 2, 1, 0, 5, R), climb(s, 9, 3, -1, 5, 10, R)
    s.steps(6, 9, 14), s.arm(4, 4, 13, wood=R), s.arm(12, 4, 13, wood=R), s.put(8, 4, 13, "treasure_sign", facing="south", hanging=False)
    # the sale
    s.fill(1, 1, 4, 3, 1, 9, R + "_planks")
    s.items(f"""{R}_low_table 2 2 6;jewel_stand 2 3 6;{R}_gong 2 2 8 E;folding_screen 1 2 5 E;folding_screen 1 2 6 E;folding_screen 1 2 7 E;red_cushion 6 1 5 W;red_cushion 6 1 7 W;red_cushion 6 1 9 W;red_cushion 8 1 5 W;red_cushion 8 1 7 W;red_cushion 8 1 9 W
        {R}_armchair 10 1 5 W;{R}_armchair 10 1 7 W;{R}_armchair 10 1 9 W;{R}_display_case 15 1 3 W;{R}_display_case 15 1 5 W;{R}_display_case 15 1 7 W;{R}_display_case 15 1 9 W;{R}_counter 13 1 1 S;merchant_scale 13 2 1 S;{R}_counter 12 1 1 S;abacus 12 2 1 S;floor_lamp 15 1 11;floor_lamp 1 1 11;floor_lamp 1 1 1;lotus_vase 15 1 1
        {R}_display_case 2 6 4 E;{R}_display_case 2 6 6 E;{R}_display_case 2 6 8 E;{R}_display_case 14 6 4 W;{R}_display_case 14 6 6 W;{R}_display_case 14 6 8 W;sword_rack 5 6 10 N;sword_rack 6 6 10 N;scroll_rack 11 6 10 N;scroll_rack 10 6 10 N;pill_shelf 12 6 10 N;fabric_rolls 13 6 10 N
        {R}_counter 7 6 7;{R}_counter 8 6 7;{R}_counter 9 6 7;jewel_stand 7 7 7;penjing 8 7 7;jewel_stand 9 7 7
        {R}_trunk 3 11 4 E;{R}_trunk 3 11 5 E;{R}_trunk 3 11 8 E;{R}_display_case 13 11 4 W;{R}_display_case 13 11 8 W;{R}_scholar_desk 12 11 6 W;{R}_armchair 13 11 6 W;{R}_low_table 8 11 7;jewel_stand 8 12 7;incense_burner 8 11 9;books 10 11 9 N;scroll_rack 5 11 9 N;scroll_rack 6 11 9 N""")
    for x, y, z in ((4, 4, 7), (8, 4, 7), (12, 4, 7), (12, 4, 3), (4, 4, 3), (5, 9, 6), (11, 9, 6), (12, 9, 3), (5, 14, 6), (11, 14, 6)):
        s.lamp(x, y, z)
    s.mark(5, 1, 6, "villager"), s.mark(11, 6, 7, "villager")
    s.items("stone_lantern 4 1 15;stone_lantern 12 1 15")


def music_house(s):
    """A hall with galleries around the dancers, and a stage on a pond before it."""
    s.fill(-1, 0, -1, 23, 0, 30, "grass_block")
    s.base(0, 0, 22, 12, floor=R + "_planks")
    s.walls(0, 0, 22, 12, 1, 4, R, every=11, beam="painted_beam")
    for a in (1, 12):
        s.window(a, a + 9, 0, "N", "court")
    s.window(1, 9, 12, kind="court"), s.window(13, 21, 12, kind="court")
    s.fill(10, 1, 12, 12, 3, 12, None), s.fill(10, 1, 12, 10, 3, 12, R + "_pillar", axis="y"), s.fill(13, 1, 12, 13, 3, 12, R + "_pillar", axis="y"), s.door(11, 12)
    s.window(1, 11, 0, "W", "court"), s.window(1, 11, 22, "E", "court")
    loft(s, 0, 0, 22, 12, 5, floor=R + "_planks")
    s.walls(1, 1, 21, 11, 6, 9, R, every=5, beam="painted_beam")
    for a in (2, 7, 12, 17):
        s.window(a, a + 3, 11, kind="court", y0=7, y1=8), s.window(a, a + 3, 1, "N", "court", 7, 8)
    s.window(2, 10, 1, "W", "court", 7, 8), s.window(2, 10, 21, "E", "court", 7, 8)
    s.roof(1, 1, 21, 11, 10, side=2, hip=4, wood=R, great=True)
    s.fill(8, 5, 5, 14, 5, 8, None)
    for x in range(7, 16):
        s.put(x, 6, 4, R + "_balustrade"), s.put(x, 6, 9, R + "_balustrade")
    for z in range(5, 9):
        s.put(7, 6, z, R + "_balustrade"), s.put(15, 6, z, R + "_balustrade")
    climb(s, 16, 2, 1, 0, 5, R)
    s.fill(8, 1, 2, 14, 1, 5, "murim_planks")
    s.items(f"""dance_drum 11 2 4 S;guqin_table 9 2 3 S;pipa 13 2 3 S;red_cushion 9 2 2 S;folding_screen 10 2 2 S;folding_screen 11 2 2 S;folding_screen 12 2 2 S;floor_lamp 8 1 6;floor_lamp 14 1 6
        {R}_low_table 9 1 8;wine_cups 9 2 8;red_cushion 8 1 8 E;red_cushion 10 1 8 W;{R}_low_table 13 1 8;teapot 13 2 8;red_cushion 12 1 8 E;red_cushion 14 1 8 W;{R}_low_table 3 1 9;bowls 3 2 9;red_cushion 2 1 9 E;red_cushion 4 1 9 W;{R}_low_table 19 1 9;wine_cups 19 2 9;red_cushion 18 1 9 E;red_cushion 20 1 9 W
        {R}_low_table 3 1 5;steamer_baskets 3 2 5;red_cushion 2 1 5 E;red_cushion 4 1 5 W;{R}_counter 2 1 2 S;{R}_counter 3 1 2 S;wine_jar 1 1 1;wine_jar 2 1 1 S;wine_jar 1 2 1;wine_cups 3 2 2;{R}_clothes_rack 5 1 1 S;{R}_dresser 6 1 1 S;{R}_mirror 6 2 1 S
        {R}_low_table 4 6 8;teapot 4 7 8;red_cushion 3 6 8 E;red_cushion 5 6 8 W;go_board 4 6 3;red_cushion 3 6 3 E;red_cushion 5 6 3 W;{R}_low_table 18 6 8;wine_cups 18 7 8;red_cushion 17 6 8 E;red_cushion 19 6 8 W;guqin_table 11 6 2 S;penjing 2 6 10;penjing 20 6 10;lotus_vase 2 6 2;folding_screen 5 6 6 W;folding_screen 17 6 6 E""")
    for x, y, z in ((4, 4, 7), (18, 4, 7), (11, 4, 10), (4, 4, 3), (11, 4, 3), (4, 9, 6), (18, 9, 6), (11, 9, 3), (11, 9, 10)):
        s.lamp(x, y, z)
    s.steps(10, 13, 14)
    # the stage on the water
    s.fill(1, -1, 16, 21, -1, 27, "stone_bricks"), s.fill(1, 0, 16, 21, 0, 27, "stone_bricks"), s.fill(2, 0, 17, 20, 0, 26, "water")
    for x, z in ((3, 18), (4, 24), (19, 20), (18, 25), (17, 18), (3, 21)):
        s.put(x, 1, z, "lily_pad")
    s.fill(7, 0, 18, 15, 0, 25, "murim_planks"), s.fill(10, 0, 15, 12, 0, 28, "murim_planks")
    for x in (7, 15):
        for z in (18, 25):
            s.fill(x, 1, z, x, 4, z, R + "_pillar", axis="y")
        s.fill(x, 5, 19, x, 5, 24, "painted_beam", axis="z")
        for z in range(19, 25):
            s.put(x, 1, z, R + "_balustrade")
    for z in (18, 25):
        s.fill(7, 5, z, 15, 5, z, "painted_beam", axis="x")
        for x in (8, 9, 13, 14):
            s.put(x, 1, z, R + "_balustrade")
        s.lamp(9, 4, z), s.lamp(13, 4, z)
    s.roof(7, 18, 15, 26, 6, over=(2, 2), side=2, hip=3, wood=R, great=True)
    for x in (7, 15):
        s.put(x, 5, 25, "painted_beam", axis="z"), s.put(x, 5, 26, "painted_beam", axis="z")
    s.fill(7, 5, 26, 15, 5, 26, "painted_beam", axis="x"), s.fill(7, 0, 26, 15, 0, 26, "murim_planks")
    for x in (7, 15):
        s.fill(x, 1, 25, x, 4, 25, None), s.put(x, 1, 25, R + "_balustrade"), s.fill(x, 1, 26, x, 4, 26, R + "_pillar", axis="y")
    for x in (8, 9, 13, 14):
        s.put(x, 1, 25, None), s.put(x, 1, 26, R + "_balustrade")
    for x in (9, 13):
        s.put(x, 4, 25, None), s.lamp(x, 4, 26)
    s.items("dance_drum 9 1 22 E;pipa 13 1 20 W;guqin_table 13 1 23 W;red_cushion 14 1 23 W")
    s.low_wall([(23, -1), (23, 30), (-1, 30), (-1, -1), (23, -1)], height=2), s.gate(8, 14, 30, R, y=4, great=True), s.fill(9, 0, 28, 13, 0, 30, "murim_paving"), s.fill(10, 0, 13, 13, 0, 15, "murim_paving")
    s.tree(1, 1, 28, "cherry", 5, 3), s.tree(21, 1, 28, "cherry", 4, 2), s.tree(21, 1, 15, "cherry", 4, 2)
    s.items("stone_lantern 6 1 28;stone_lantern 16 1 28;stone_lantern 8 1 15;stone_lantern 15 1 15;stone_lantern 1 1 14;flowering_azalea 3 1 28;flowering_azalea 18 1 28;flowering_azalea 2 1 14;azalea 18 1 14")
    s.mark(11, 1, 7, "villager"), s.mark(18, 6, 6, "villager"), s.mark(11, 1, 22, "villager")


def wing(s, x0, z0, x1, z1, door, side, wood=R, cut=None):
    """One room on the side of a court."""
    s.base(x0, z0, x1, z1, floor=wood + "_planks", rim=0)
    s.walls(x0, z0, x1, z1, 1, 4, wood, every=4, beam="painted_beam")
    at = x1 if side == "E" else x0
    for z in range(z0 + 1, z1):
        if (z - z0) % 4 and z1 - z >= 1 and z not in (door, door + 1):
            s.window(z, z, at, side, "court")
    s.door(at, door, side)
    s.roof(x0, z0, x1, z1, 5, "z", over=(1, 1), side=1, wood=wood)


def manor(s):
    """Three houses in a row and two courts, one behind the other: guests do not see the second."""
    s.fill(-1, 0, -1, 27, 0, 37, "murim_paving")
    s.base(5, 0, 21, 8, floor=R + "_planks")
    s.walls(5, 0, 21, 8, 1, 5, R, every=4, beam="painted_beam")
    for a in (6, 18):
        s.window(a, a + 2, 8, kind="court", y0=2, y1=4)
    for a in (10, 14):
        s.window(a, a + 2, 8, kind="court", y0=2, y1=4)
    s.fill(12, 1, 8, 14, 4, 8, None), s.fill(14, 1, 8, 14, 4, 8, R + "_pillar", axis="y"), s.door(12, 8), s.fill(12, 3, 8, 13, 4, 8, "court_lattice")
    for a in (6, 10, 14, 18):
        s.window(a, a + 2, 0, "N", "court", 2, 4)
    s.fill(9, 1, 1, 9, 5, 7, "framed_white_plaster"), s.fill(9, 1, 5, 9, 2, 5, None), s.fill(17, 1, 1, 17, 5, 7, "framed_white_plaster"), s.fill(17, 1, 5, 17, 2, 5, None)
    s.roof(5, 0, 21, 8, 6, side=2, hip=3, wood=R, great=True), s.steps(11, 14, 10)
    for x in (5, 9, 17, 21):
        s.put(x, 5, 9, R + "_bracket", facing="south")
    s.arm(11, 5, 9, wood=R), s.arm(15, 5, 9, wood=R)
    wing(s, 0, 11, 4, 19, 14, "E"), wing(s, 22, 11, 26, 19, 14, "W")
    # the house between the two courts
    s.base(7, 21, 19, 25, floor=R + "_planks"), s.walls(7, 21, 19, 25, 1, 4, R, every=4, beam="painted_beam")
    s.fill(12, 1, 21, 14, 3, 21, None), s.fill(12, 1, 25, 14, 3, 25, None), s.window(8, 10, 25, kind="court"), s.window(16, 18, 25, kind="court"), s.window(8, 10, 21, "N", "court"), s.window(16, 18, 21, "N", "court")
    s.roof(7, 21, 19, 25, 5, side=2, hip=2, wood=R), s.steps(12, 14, 27), s.steps(12, 14, 19, "N")
    s.low_wall([(-1, 23), (6, 23)], height=2), s.low_wall([(20, 23), (27, 23)], height=2)
    # the front court, and those who serve
    wing(s, 0, 26, 4, 34, 29, "E", "murim"), wing(s, 22, 26, 26, 34, 29, "W", "murim")
    s.low_wall([(27, -1), (27, 37), (-1, 37), (-1, -1), (27, -1)], height=2), s.gate(9, 17, 37, R, y=5, great=True)
    s.fill(10, 0, 37, 16, 0, 37, "murim_paving")
    s.fill(11, 1, 33, 15, 3, 33, "white_plaster"), s.fill(11, 4, 33, 15, 4, 33, "gray_roof_ridge", axis="x"), s.put(13, 2, 34, "ink_scroll", facing="south")
    s.tree(9, 1, 14, "cherry", 5, 3), s.fill(8, 0, 13, 10, 0, 15, "grass_block"), s.fill(16, 0, 13, 18, 0, 15, "stone_bricks"), s.put(17, 0, 14, "water"), s.put(17, -1, 14, "stone_bricks"), s.put(17, 1, 14, "lily_pad")
    s.fill(7, 0, 29, 8, 0, 31, "grass_block"), s.tree(7, 1, 30, "pine", 4, 2), s.fill(18, 0, 29, 19, 0, 31, "zen_sand")
    s.items(f"""{R}_canopy_bed 6 1 2 S;{R}_wardrobe 8 1 1 S;{R}_dresser 6 1 6 E;{R}_mirror 6 2 6 E;{R}_trunk 6 1 4 E;{R}_clothes_rack 7 1 7 N
        {R}_low_table 13 1 4;teapot 13 2 4;red_cushion 12 1 4 E;red_cushion 14 1 4 W;{R}_armchair 12 1 1 S;{R}_armchair 14 1 1 S;{R}_counter 13 1 1 S;ancestor_tablet 13 2 1 S;incense_burner 11 1 1;lotus_vase 15 1 1;{R}_display_case 10 1 3 E;{R}_display_case 16 1 3 W;floor_lamp 10 1 1;floor_lamp 16 1 1
        {R}_scholar_desk 19 1 3 S;{R}_armchair 19 1 2 S;books 18 1 1;scroll_rack 20 1 1;scroll_rack 19 1 1;go_board 20 1 6;red_cushion 19 1 6 E;guqin_table 18 1 7 N
        floor_mattress 1 1 13 S;floor_mattress 2 1 13 S;{R}_wardrobe 1 1 18 E;{R}_low_table 3 1 17;teapot 3 2 17;red_cushion 2 1 17 E;{R}_trunk 3 1 12 W
        {R}_canopy_bed 25 1 13 S;{R}_wardrobe 25 1 18 W;{R}_dresser 23 1 12 S;{R}_mirror 23 2 12 S;loom 24 1 17 W
        sword_rack 8 1 22 S;{R}_display_case 9 1 22 S;{R}_bench 10 1 24 N;{R}_display_case 17 1 22 S;lotus_vase 18 1 22;{R}_bench 16 1 24 N
        brick_stove 1 1 27 S;brick_stove 2 1 27 S;hanging_food 1 4 28;rice_sacks 1 1 33 E;wine_jar 2 1 33;murim_counter 1 1 30 E;steamer_baskets 1 2 30 E;murim_counter 1 1 31 E;bowls 1 2 31 E
        floor_mattress 25 1 28 S;floor_mattress 24 1 28 S;floor_mattress 25 1 32 S;murim_trunk 23 1 33 N;murim_wardrobe 25 1 33 W
        stone_lantern 10 1 11;stone_lantern 16 1 11;stone_lantern 7 1 18;stone_lantern 19 1 18;stone_lantern 10 1 28;stone_lantern 16 1 28;stone_lantern 8 1 35;stone_lantern 18 1 35;stone_lantern 1 1 21;stone_lantern 25 1 21;stone_lantern 1 1 5;stone_lantern 25 1 5;stone_lantern 1 1 24;stone_lantern 25 1 24
        penjing 11 1 9 S;penjing 15 1 9 S;flowering_azalea 8 1 13;azalea 10 1 15;flowering_azalea 7 1 29;{R}_bench 7 1 16 E""")
    s.lamp(7, 5, 4), s.lamp(13, 5, 5), s.lamp(19, 5, 4), s.lamp(2, 4, 15), s.lamp(24, 4, 15), s.lamp(9, 4, 23), s.lamp(13, 4, 23), s.lamp(17, 4, 23), s.lamp(2, 4, 30), s.lamp(24, 4, 30)
    s.mark(13, 1, 6, "villager"), s.mark(3, 1, 15, "villager"), s.mark(23, 1, 15, "villager"), s.mark(24, 1, 30, "villager")


def manor_garden(s):
    """A house of two storeys at the back, a study, and a garden with a pavilion on its pond."""
    s.fill(-1, 0, -1, 29, 0, 33, "grass_block")
    s.base(0, 0, 14, 8, floor=R + "_planks")
    s.walls(0, 0, 14, 8, 1, 4, "murim", every=7, beam="painted_beam")
    s.window(1, 5, 8, kind="court"), s.window(9, 13, 8, kind="court"), s.door(7, 8), s.window(1, 6, 0, "N", "court"), s.window(8, 13, 0, "N", "court"), s.window(2, 6, 0, "W", "court")
    loft(s, 0, 0, 14, 8, 5)
    s.walls(1, 1, 13, 7, 6, 9, "murim", every=4, beam="painted_beam")
    for a, b in ((2, 4), (6, 8), (10, 12)):
        s.window(a, b, 7, kind="court", y0=7, y1=8), s.window(a, b, 1, "N", "court", 7, 8)
    s.window(3, 5, 1, "W", "court", 7, 8), s.window(3, 5, 13, "E", "court", 7, 8)
    s.roof(1, 1, 13, 7, 10, side=2, hip=3, great=True)
    s.fill(10, 1, 1, 10, 4, 7, "framed_white_plaster"), s.fill(10, 1, 5, 10, 2, 5, None), climb(s, 4, 2, 1, 0, 5, R), s.steps(6, 9, 10)
    s.fill(9, 6, 2, 9, 9, 6, "white_plaster"), s.door(9, 4, "W", False, 6)
    s.arm(5, 4, 9), s.arm(10, 4, 9)
    # a covered way to the study
    s.fill(15, 0, 3, 19, 0, 5, "murim_planks"), s.fill(14, 1, 4, 14, 2, 4, None), s.door(14, 4, "E", False), s.window(5, 6, 14, "E", "court")
    s.base(20, 0, 28, 8, floor="murim_planks", rim=0), s.walls(20, 0, 28, 8, 1, 4, "murim", every=4, beam="painted_beam")
    s.window(21, 23, 8, kind="court"), s.window(25, 27, 0, "N", "court"), s.window(21, 23, 0, "N", "court"), s.door(25, 8), s.door(20, 4, "W", False), s.window(2, 3, 28, "E", "court"), s.window(5, 7, 28, "E", "court")
    s.roof(20, 0, 28, 8, 5, side=1, hip=3)
    for x in (16, 18):
        for z in (2, 6):
            s.put(x, 0, z, "stone_bricks"), s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
        s.fill(x, 4, 2, x, 4, 6, "murim_beam", axis="z")
    for x in (15, 16, 17, 18, 19):
        for z, f in ((2, "south"), (6, "north")):
            s.put(x, 5, z, "gray_gentle_roof_slope", facing=f, half="bottom")
        s.put(x, 5, 3, "gray_gentle_roof_slope", facing="south", half="top"), s.put(x, 5, 5, "gray_gentle_roof_slope", facing="north", half="top"), s.put(x, 6, 4, "gray_roof_ridge", axis="x"), s.put(x, 5, 4, "gray_roof_tiles", facing="north")
        s.put(x, 4, 1, "gray_roof_eave", facing="south", half="top"), s.put(x, 4, 7, "gray_roof_eave", facing="north", half="top")
    s.lamp(16, 3, 4), s.lamp(18, 3, 4)
    # the pond
    for x in range(9, 28):
        for z in range(12, 29):
            d = ((x - 18.5) / 8.6) ** 2 + ((z - 20) / 7.4) ** 2 + .12 * ((x * 7 + z * 3) % 5 - 2) / 2
            if d < 1:
                s.put(x, 0, z, "water"), s.put(x, -1, z, "stone_bricks")
            elif d < 1.35:
                s.put(x, 0, z, s.r.choice(["stone_bricks", "andesite", "mossy_cobblestone", "grass_block"]))
    s.fill(17, 0, 18, 21, 0, 22, "murim_planks")
    for x in (17, 21):
        for z in (18, 22):
            s.fill(x, 1, z, x, 3, z, R + "_pillar", axis="y")
        s.fill(x, 4, 18, x, 4, 22, "painted_beam", axis="z")
        for z in (19, 21) if x == 17 else (19, 20, 21):
            s.put(x, 1, z, R + "_balustrade")
    for z in (18, 22):
        s.fill(18, 4, z, 20, 4, z, "painted_beam", axis="x"), s.fill(18, 1, z, 20, 1, z, R + "_balustrade")
    s.roof(17, 18, 21, 22, 5, side=2, hip=2, wood=R, great=True), s.lamp(19, 4, 20)
    s.items(f"{R}_low_table 19 1 20;teapot 19 2 20;red_cushion 18 1 20 E;red_cushion 20 1 20 W;red_cushion 19 1 21 N")
    s.fill(7, 0, 20, 16, 0, 20, "murim_planks"), s.fill(9, 1, 19, 16, 1, 19, None)
    for x in range(9, 17):
        s.put(x, 0, 19, "murim_planks"), s.put(x, 1, 19, R + "_balustrade")
    for x, z in ((12, 17), (14, 24), (23, 17), (24, 22), (19, 26), (22, 25), (18, 15)):
        s.put(x, 1, z, "lily_pad")
    # paths, walls, trees
    s.fill(6, 0, 10, 8, 0, 33, "murim_paving"), s.fill(8, 0, 10, 26, 0, 10, "murim_paving"), s.fill(25, 0, 9, 26, 0, 10, "murim_paving")
    s.low_wall([(29, -1), (29, 33), (-1, 33), (-1, -1), (29, -1)], height=2), s.gate(4, 10, 33, R, y=4, great=True), s.fill(5, 0, 33, 9, 0, 33, "murim_paving")
    s.tree(2, 1, 15, "cherry", 6, 3), s.tree(26, 1, 29, "pine", 5, 3), s.tree(13, 1, 30, "cherry", 4, 2), s.fill(0, 0, 23, 4, 0, 29, "zen_sand"), s.put(2, 1, 26, "mossy_cobblestone"), s.put(1, 1, 25, "andesite")
    s.items(f"""{R}_low_table 5 1 6;teapot 5 2 6;red_cushion 4 1 6 E;red_cushion 6 1 6 W;{R}_armchair 1 1 4 E;{R}_counter 1 1 5 E;ancestor_tablet 1 2 5 E;{R}_armchair 1 1 6 E;{R}_display_case 1 1 1 S;lotus_vase 2 1 1;{R}_display_case 9 1 1 S;floor_lamp 9 1 7
        brick_stove 11 1 1 S;brick_stove 12 1 1 S;hanging_food 11 4 1;murim_counter 13 1 1 S;steamer_baskets 13 2 1;rice_sacks 13 1 7 N;wine_jar 12 1 7;wine_jar 11 1 7
        {R}_canopy_bed 12 6 3 S;{R}_wardrobe 10 6 2 S;{R}_dresser 12 6 6 N;{R}_mirror 12 7 6 N;floor_mattress 2 6 3 S;floor_mattress 2 6 6 S;{R}_wardrobe 3 6 6 N;{R}_low_table 6 6 5;go_board 6 7 5;red_cushion 5 6 5 E;red_cushion 7 6 5 W
        murim_scholar_desk 24 1 3 S;murim_armchair 24 1 2 S;scroll_rack 21 1 1 S;scroll_rack 22 1 1 S;books 26 1 1 S;books 27 1 1 S;scroll_rack 27 1 2 W;guqin_table 22 1 6 N;blue_cushion 22 1 7 N;penjing 27 1 6 W;floor_lamp 21 1 7;murim_low_table 27 1 4;incense_burner 27 2 4
        stone_lantern 5 1 12;stone_lantern 9 1 12;stone_lantern 5 1 22;stone_lantern 9 1 24;stone_lantern 3 1 31;stone_lantern 11 1 31;stone_lantern 24 1 11;stone_lantern 27 1 20;stone_lantern 20 1 30;stone_lantern 16 1 11;stone_lantern 1 1 11
        flowering_azalea 4 1 14;azalea 3 1 18;flowering_azalea 10 1 28;flowering_azalea 27 1 13;azalea 23 1 30;""")
    for x, y, z in ((3, 4, 4), (7, 4, 5), (12, 4, 4), (24, 4, 5), (4, 9, 5), (11, 9, 4)):
        s.lamp(x, y, z)
    s.mark(7, 1, 5, "villager"), s.mark(4, 6, 5, "villager"), s.mark(24, 1, 6, "villager")


CITY = {"city_gate": city_gate, "postern": postern, "watchtower": watchtower, "inn_great": inn_great, "treasure_pavilion": treasure_pavilion, "music_house": music_house, "manor": manor, "manor_garden": manor_garden}
# What stands on the wall of the town: rows from its front to the middle of that wall
ON_WALL = {"city_gate": 6, "postern": 5, "watchtower": 6}
