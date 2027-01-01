"""The dojos of towns and cities: a sect there has more than one court."""
from city import wing

R = "red_lacquer"
EAST, WEST = "E", "W"


def hall(s, x0, z0, x1, z1, lofts=1, every=4):
    """A great hall on a terrace of two steps, open in the middle of its front; each loft is a narrower storey over the roof of the one below.
    Returns the height of its floor."""
    c = (x0 + x1) // 2
    s.fill(x0 - 2, 1, z0 - 2, x1 + 2, 1, z1 + 4, "stone_bricks"), s.fill(x0 - 1, 2, z0 - 1, x1 + 1, 2, z1 + 2, "stone_bricks"), s.fill(x0, 2, z0, x1, 2, z1, R + "_planks")
    s.steps(c - 3, c + 3, z1 + 5, y=1), s.steps(c - 3, c + 3, z1 + 3, y=2)
    s.walls(x0, z0, x1, z1, 3, 8, R, every=every, beam="painted_beam")
    for x in range(x0 + 1, x1):
        if (x - x0) % every and abs(x - c) > 2:
            s.window(x, x, z1, kind="court", y0=4, y1=6)
    for z in range(z0 + 1, z1):
        if (z - z0) % every:
            s.window(z, z, x0, "W", "court", 4, 6), s.window(z, z, x1, "E", "court", 4, 6)
    s.fill(c - 2, 3, z1, c + 2, 6, z1, None), s.fill(c - 2, 7, z1, c + 2, 7, z1, R + "_planks")
    for x in (c - 3, c + 3):
        s.fill(x, 3, z1, x, 7, z1, R + "_pillar", axis="y")
    s.roof(x0, z0, x1, z1, 9, side=2, hip=3 if lofts == 0 else 9, wood=R, great=True)
    for x in range(x0, x1 + 1, every):
        s.put(x, 8, z1 + 1, R + "_bracket", facing="south")
    s.arm(c - 3, 7, z1 + 1, wood=R), s.arm(c + 3, 7, z1 + 1, wood=R)
    y = 9
    for _ in range(lofts):
        s.tile()
        x0, z0, x1, z1 = x0 + 3, z0 + 3, x1 - 3, z1 - 3
        # the ceiling of the storey below
        s.fill(x0, y, z0, x1, y, z1, R + "_planks"), s.walls(x0, z0, x1, z1, y + 1, y + 5, R, every=every, beam="painted_beam")
        for x in range(x0 + 1, x1):
            if (x - x0) % every:
                s.window(x, x, z1, "S", "court", y + 3, y + 4), s.window(x, x, z0, "N", "court", y + 3, y + 4)
        y += 6
        s.roof(x0, z0, x1, z1, y, side=2, hip=2, wood=R, great=True)
    return 3


def tower(s, x, z, what, ladder):
    """A stone base and a platform under a roof of its own. ladder: the side it is climbed from."""
    s.fill(x, 1, z, x + 4, 4, z + 4, "stone_bricks"), s.fill(x, 4, z, x + 4, 4, z + 4, R + "_planks")
    at = x + 5 if ladder == EAST else x - 1
    for y in range(1, 5):
        s.put(at, y, z + 2, "ladder", facing="east" if ladder == EAST else "west")
    for a in (x, x + 4):
        for b in (z, z + 4):
            s.fill(a, 5, b, a, 8, b, R + "_pillar", axis="y")
    way = x + 4 if ladder == EAST else x
    for a in (1, 2, 3):
        for b in (z, z + 4):
            s.put(x + a, 5, b, R + "_balustrade")
        for b in (x, x + 4):
            if b != way or a != 2:
                s.put(b, 5, z + a, R + "_balustrade")
    for a in range(5):
        for b in (0, 4):
            s.put(x + a, 8, z + b, "painted_beam", axis="x")
            if 0 < a < 4:
                s.put(x + b, 8, z + a, "painted_beam", axis="z")
    s.roof(x, z, x + 4, z + 4, 9, side=2, hip=3, wood=R, great=True), s.item(f"{what} {x + 2} 5 {z + 2} S"), s.lamp(x + 2, 8, z + 2)


def stage(s, x0, z0, x1, z1):
    """Where two fight in front of all."""
    c = (x0 + x1) // 2
    s.fill(x0, 1, z0, x1, 1, z1, "stone_bricks"), s.fill(x0 + 1, 1, z0 + 1, x1 - 1, 1, z1 - 1, "polished_andesite")
    s.steps(c - 1, c + 1, z1 + 1, y=1), s.steps(c - 1, c + 1, z0 - 1, "N", y=1)


def front(s, width, depth, c, mast="mont_hua_banner"):
    """The wall all around, and the great gate under the name of the sect."""
    s.low_wall([(0, depth), (0, 0), (width, 0), (width, depth), (0, depth)], height=3), s.gate(c - 3, c + 3, depth, R, y=5, great=True)
    s.fill(c - 2, 0, depth, c + 2, 0, depth, "murim_paving"), s.fill(c - 2, 5, depth, c + 2, 5, depth, R + "_beam", axis="x"), s.put(c, 5, depth + 1, "dojo_sign", facing="south", hanging=False)
    s.arm(c - 2, 6, depth + 1, wood=R), s.arm(c + 2, 6, depth + 1, wood=R), s.fill(c - 5, 0, depth + 1, c + 5, 0, depth + 2, "murim_paving")
    for x in (c - 5, c + 5):
        s.put(x, 1, depth + 2, mast, facing="south", mast=True, great=True)


def throne(s, c, z, y):
    """Where the master receives, and the mats in front of them."""
    s.items(f"""{R}_armchair {c} {y} {z} S;{R}_counter {c - 2} {y} {z};{R}_counter {c + 2} {y} {z};incense_burner {c - 2} {y + 1} {z};lotus_vase {c + 2} {y + 1} {z};floor_lamp {c - 4} {y} {z};floor_lamp {c + 4} {y} {z}""")
    for x in range(c - 3, c + 4):
        for b in range(z + 2, z + 6):
            s.put(x, y, b, "tatami", facing="east" if (x + b) % 2 else "south")


def posts(s, x, z):
    s.items(f"balance_post {x} 1 {z};balance_post {x + 1} 1 {z + 1};balance_post {x + 1} 2 {z + 1};balance_post {x} 1 {z + 2};balance_post {x + 1} 1 {z + 3};balance_post {x + 1} 2 {z + 3}")


def dojo_town(s, tree="cherry", court="zen_sand"):
    """One wide court between two wings, and a hall of two roofs."""
    s.loot = "dojo"
    w, d, c = 32, 36, 16
    s.fill(0, 0, 0, w, 0, d, "murim_paving"), front(s, w, d, c)
    y = hall(s, 8, 3, 24, 11)
    throne(s, c, 4, y)
    s.items(f"sword_rack 10 {y} 4 S;sword_rack 9 {y} 4 S;scroll_rack 22 {y} 4 S;scroll_rack 23 {y} 4 S;{R}_low_table 21 {y} 9;teapot 21 {y + 1} 9;red_cushion 20 {y} 9 E;red_cushion 22 {y} 9 W;{R}_gong 10 {y} 9 S")
    for x in (10, c, 22):
        s.lamp(x, 7, 7)
    # the disciples sleep on one side, study on the other
    wing(s, 2, 14, 6, 24, 19, EAST), wing(s, 26, 14, 30, 24, 19, WEST)
    s.items(f"""floor_mattress 3 1 16 S;floor_mattress 4 1 16 S;floor_mattress 3 1 22 S;floor_mattress 4 1 22 S;{R}_wardrobe 3 1 18 E;{R}_trunk 3 1 20 E
        {R}_scholar_desk 29 1 17 W;scroll_rack 29 1 15 W;scroll_rack 29 1 20 W;books 29 1 21;{R}_low_table 28 1 22;red_cushion 27 1 22 E;go_board 28 1 15""")
    for x in (4, 28):
        s.lamp(x, 4, 17), s.lamp(x, 4, 21)
    if court == "stage":
        stage(s, 11, 20, 21, 28)
    else:
        s.fill(10, 0, 19, 22, 0, 29, court, pattern="straight", facing="north")
    tower(s, 2, 29, "war_drum", EAST)
    s.fill(26, 0, 28, 30, 0, 32, "grass_block"), s.tree(28, 1, 30, tree, 7, 4)
    s.items(f"wooden_dummy 8 1 20 E;wooden_dummy 8 1 23 E;wooden_dummy 8 1 26 E;sword_rack 24 1 18 W;stone_lantern 11 1 34;stone_lantern 21 1 34;stone_lantern 8 1 17;stone_lantern 24 1 17;{R}_bench 24 1 26 W;{R}_bench 24 1 27 W")
    posts(s, 23, 20)
    for x, z in ((13, 22), (19, 22), (13, 26), (19, 26)):
        s.mark(x, 2 if court == "stage" else 1, z, "disciple")
    s.mark(c, y, 8, "expert"), s.mark(4, 1, 19, "disciple"), s.mark(28, 1, 19, "disciple")


def dojo_city(s, tree="cherry", court="stage"):
    """Two courts, one behind the other: all may come and see the fights of the first; over it the hall of three roofs, and behind it the garden of the elders."""
    s.loot = "dojo"
    w, d, c = 44, 56, 22
    s.fill(0, 0, 0, w, 0, d, "murim_paving"), front(s, w, d, c)
    y = hall(s, 11, 16, 33, 28, lofts=2)
    throne(s, c, 18, y)
    s.items(f"""sword_rack 13 {y} 17 S;sword_rack 14 {y} 17 S;sword_rack 15 {y} 17 S;scroll_rack 29 {y} 17 S;scroll_rack 30 {y} 17 S;scroll_rack 31 {y} 17 S;{R}_gong 13 {y} 26 S;war_drum 31 {y} 26 S
        {R}_low_table 15 {y} 22;teapot 15 {y + 1} 22;red_cushion 14 {y} 22 E;red_cushion 16 {y} 22 W;{R}_low_table 29 {y} 22;go_board 29 {y + 1} 22;red_cushion 28 {y} 22 E;red_cushion 30 {y} 22 W""")
    for x in (14, c, 30):
        for z in (20, 25):
            s.lamp(x, 7, z)
    # the first court
    for x0, door, side in ((2, 39, EAST), (38, 39, WEST)):
        wing(s, x0, 33, x0 + 4, 45, door, side)
        for z in (36, 42):
            s.lamp(x0 + 2, 4, z)
    s.items(f"""floor_mattress 3 1 35 S;floor_mattress 4 1 35 S;floor_mattress 3 1 43 S;floor_mattress 4 1 43 S;{R}_wardrobe 3 1 37 E;{R}_trunk 3 1 38 E;{R}_trunk 3 1 41 E
        floor_mattress 41 1 35 S;floor_mattress 40 1 35 S;floor_mattress 41 1 43 S;floor_mattress 40 1 43 S;{R}_wardrobe 41 1 37 W;{R}_trunk 41 1 38 W;{R}_trunk 41 1 41 W""")
    stage(s, 15, 37, 29, 47)
    tower(s, 2, 49, "war_drum", EAST), tower(s, 38, 49, f"{R}_gong", WEST)
    s.items(f"wooden_dummy 9 1 36 E;wooden_dummy 9 1 39 E;wooden_dummy 9 1 42 E;wooden_dummy 9 1 45 E;stone_lantern 14 1 53;stone_lantern 30 1 53;stone_lantern 12 1 36;stone_lantern 32 1 36;stone_lantern 12 1 48;stone_lantern 32 1 48;{R}_bench 31 1 40 W;{R}_bench 31 1 41 W;{R}_bench 31 1 43 W;{R}_bench 13 1 40 E;{R}_bench 13 1 41 E;{R}_bench 13 1 43 E;sword_rack 35 1 34 S")
    posts(s, 34, 37), posts(s, 34, 43)
    # on both sides of the hall: weapons, and books
    wing(s, 2, 17, 6, 27, 22, EAST), wing(s, 38, 17, 42, 27, 22, WEST)
    for x in (4, 40):
        s.lamp(x, 4, 20), s.lamp(x, 4, 25)
    s.items(f"""sword_rack 3 1 19 E;sword_rack 3 1 20 E;sword_rack 3 1 22 E;sword_rack 3 1 24 E;smith_rack 3 1 26 E;{R}_trunk 4 1 18 S
        scroll_rack 41 1 19 W;scroll_rack 41 1 20 W;scroll_rack 41 1 21 W;scroll_rack 41 1 23 W;scroll_rack 41 1 24 W;{R}_scholar_desk 40 1 26 N;books 41 1 18""")
    # the garden behind, and the house of the master
    s.fill(1, 0, 1, 12, 0, 12, "grass_block"), s.fill(32, 0, 1, 43, 0, 12, "grass_block")
    s.base(15, 2, 29, 8, floor=R + "_planks", rim=1), s.walls(15, 2, 29, 8, 1, 5, R, every=7, beam="painted_beam")
    for a in (16, 25):
        s.window(a, a + 3, 8, kind="court", y0=2, y1=4)
    s.door(21, 8), s.roof(15, 2, 29, 8, 6, side=2, hip=2, wood=R, great=True)
    s.items(f"{R}_canopy_bed 27 1 4 S;{R}_wardrobe 28 1 3 S;{R}_scholar_desk 18 1 5 S;{R}_armchair 18 1 4 S;scroll_rack 16 1 3 S;scroll_rack 17 1 3 S;guqin_table 23 1 4 S;incense_burner 21 1 3;floor_lamp 25 1 3")
    s.lamp(18, 5, 6), s.lamp(26, 5, 6), s.lamp(22, 5, 5)
    s.tree(6, 1, 6, tree, 7, 4), s.tree(38, 1, 5, "pine", 6, 3)
    s.fill(33, 0, 8, 37, 0, 11, "zen_sand", pattern="waves", facing="north"), s.items(f"prayer_cushion 9 1 10 E;prayer_cushion 9 1 8 E;stone_lantern 13 1 11;stone_lantern 31 1 11;stone_lantern 3 1 3;stone_lantern 9 1 3;stone_lantern 3 1 10;stone_lantern 35 1 2;stone_lantern 41 1 2;stone_lantern 41 1 8;stone_lantern 36 1 7;{R}_bench 40 1 10 N;penjing 15 1 11 S;penjing 29 1 11 S")
    for x, z in ((18, 40), (26, 40), (18, 44), (26, 44)):
        s.mark(x, 2, z, "disciple")
    for x, z in ((8, 41), (36, 41), (8, 22), (36, 22)):
        s.mark(x, 1, z, "disciple")
    s.mark(c, y, 24, "expert"), s.mark(20, y, 24, "expert")


HALLS = {"dojo_town": dojo_town, "dojo_town_stage": lambda s: dojo_town(s, "oak", "stage"), "dojo_city": dojo_city, "dojo_city_pine": lambda s: dojo_city(s, "pine")}
# What the lands that dress the buildings of the others take
TOWNS, CITIES = ("dojo_town", "dojo_town_stage"), ("dojo_city", "dojo_city_pine")
