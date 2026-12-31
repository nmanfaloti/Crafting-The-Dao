"""The ten houses. Each one: ground at y = 0, street towards z+."""

def small(s):
    """One room, a bed, a stove."""
    s.base(0, 0, 6, 6)
    s.walls(0, 0, 6, 6, 1, 4)
    s.door(3, 6, double=False)
    s.window(1, 2, 6), s.window(4, 5, 6), s.window(2, 4, 0, "N"), s.window(4, 5, 0, "W"), s.window(4, 5, 6, "E")
    s.roof(0, 0, 6, 6, 5, over=(2, 2))
    s.steps(3, 3, 8), s.arm(1, 4, 7), s.arm(5, 4, 7)
    s.items("floor_mattress 1 1 2 S;murim_trunk 2 1 1;books 3 1 1;brick_stove 5 1 1 W;murim_counter 5 1 2 W;bowls 5 2 2 W;hanging_food 4 4 1 S;"
            "murim_low_table 3 1 3;teapot 3 2 3;blue_cushion 2 1 3 E;blue_cushion 4 1 3 W;rice_sacks 1 1 5 E;murim_stool 5 1 4 W")
    s.lamp(3, 4, 3)
    s.items("wine_jar 7 1 7 S;wine_jar 7 1 6 E")
    s.mark(3, 1, 4, "villager")


def timber(s):
    """Timbered ochre walls, a lean-to for the wood."""
    s.base(0, 0, 8, 6)
    s.walls(0, 0, 8, 6, 1, 4, wall="framed_ochre_plaster", every=4)
    s.door(2, 6, double=False)
    s.window(5, 7, 6, kind="diamond"), s.window(5, 7, 0, "N", "diamond"), s.window(2, 4, 0, "W", "diamond")
    s.roof(0, 0, 8, 6, 5, wall="framed_ochre_plaster")
    s.base(9, 1, 11, 5, rim=0, floor="andesite")
    for z in (1, 5):
        s.fill(11, 1, z, 11, 2, z, "murim_pillar", axis="y")
    s.fill(11, 3, 1, 11, 3, 5, "murim_beam", axis="z")
    for x, h in ((12, None), (11, "bottom"), (10, "top"), (9, "bottom")):
        for z in range(0, 7):
            if h is None:
                s.put(x, 3, z, "gray_roof_eave", facing="west", half="top")
            else:
                s.put(x, 4 if x > 9 else 5, z, "gray_gentle_roof_slope", facing="west", half=h)
    s.fill(9, 1, 1, 10, 1, 4, "stripped_spruce_log", axis="x"), s.fill(9, 2, 1, 9, 2, 4, "stripped_spruce_log", axis="x"), s.fill(9, 2, 2, 10, 2, 3, "stripped_spruce_log", axis="x")
    s.steps(2, 2, 8), s.arm(1, 4, 7), s.arm(4, 4, 7, lamp=False)
    s.items("floor_mattress 7 1 2 S;floor_mattress 6 1 2 S;murim_trunk 5 1 1;murim_wardrobe 4 1 1;loom 1 1 2 E;murim_stool 2 1 2 W;brick_stove 7 1 5 W;murim_counter 6 1 5 N;steamer_baskets 6 2 5 N;"
            "murim_low_table 4 1 4;bowls 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W;rice_sacks 1 1 5 E")
    s.lamp(4, 4, 3), s.items("wine_jar 5 1 7 S;murim_bench 7 1 7 S")
    s.mark(3, 1, 3, "villager")


def porch(s):
    """A wooden porch all along the front."""
    s.base(0, 0, 8, 8)
    s.walls(0, 0, 8, 6, 1, 4, every=4)
    s.door(4, 6, double=False), s.window(1, 3, 6), s.window(5, 7, 6), s.window(2, 6, 0, "N"), s.window(2, 3, 0, "W"), s.window(2, 3, 8, "E")
    for x in (0, 4, 8):
        s.fill(x, 1, 8, x, 3, 8, "murim_pillar", axis="y")
    s.fill(0, 4, 8, 8, 4, 8, "murim_beam", axis="x")
    for x in (0, 4, 8):
        s.put(x, 4, 7, "murim_beam", axis="z")
    for x in (1, 2, 6, 7):
        s.put(x, 1, 8, "murim_balustrade")
    s.roof(0, 0, 8, 6, 5, over=(2, 4))
    s.steps(4, 4, 10), s.lamp(2, 3, 8), s.lamp(6, 3, 8)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_wardrobe 4 1 1;murim_dresser 5 1 1;murim_mirror 5 2 1;murim_clothes_rack 6 1 1;brick_stove 7 1 1 W;murim_counter 7 1 2 W;bowls 7 2 2 W;"
            "wine_jar 7 1 3 W;murim_low_table 3 1 4;wine_cups 3 2 4;blue_cushion 2 1 4 E;red_cushion 4 1 4 W;books 1 1 5 E;murim_low_table 6 1 7;teapot 6 2 7;blue_cushion 7 1 7 W")
    s.lamp(4, 4, 3)
    s.mark(3, 1, 3, "villager")


def two_rooms(s):
    """A kitchen and a bedroom on both sides of an open hall."""
    s.base(0, 0, 12, 6)
    s.walls(0, 0, 12, 6, 1, 4, every=4)
    s.walls(4, 0, 8, 6, 1, 4, every=9)
    s.fill(5, 1, 6, 7, 3, 6, None), s.fill(5, 1, 0, 7, 3, 0, "white_plaster"), s.window(5, 7, 0, "N", "court")
    s.door(4, 3, "E", double=False), s.door(8, 3, "W", double=False)
    s.window(1, 3, 6), s.window(9, 11, 6), s.window(2, 4, 0, "W"), s.window(2, 4, 12, "E")
    s.roof(0, 0, 12, 6, 5)
    s.steps(5, 7, 8), s.arm(4, 4, 7), s.arm(8, 4, 7)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 3 1 1;murim_dresser 1 1 5 E;murim_mirror 1 2 5 E;murim_clothes_rack 3 1 5 N;"
            "brick_stove 11 1 1;brick_stove 10 1 1;murim_counter 9 1 1;steamer_baskets 9 2 1;hanging_food 10 4 2;hanging_food 11 4 2;rice_sacks 11 1 5 W;wine_jar 11 1 4 W;wine_jar 9 1 5 N;"
            "murim_low_table 6 1 3;teapot 6 2 3;blue_cushion 5 1 3 E;blue_cushion 7 1 3 W;blue_cushion 6 1 2 S;ink_scroll 6 2 1 S;go_board 7 1 5 W")
    s.lamp(6, 4, 3), s.lamp(2, 4, 4), s.lamp(10, 4, 4)
    s.mark(6, 1, 4, "villager")


def hipped(s):
    """A wider house, its roof turning around the ends: for an old family."""
    s.base(0, 0, 10, 8)
    s.walls(0, 0, 10, 8, 1, 4, every=5)
    s.door(4, 8), s.put(6, 1, 8, "white_plaster")
    s.window(1, 3, 8, kind="court"), s.window(7, 9, 8, kind="court"), s.window(2, 8, 0, "N"), s.put(5, 2, 0, "murim_pillar", axis="y"), s.put(5, 3, 0, "murim_pillar", axis="y"), s.window(2, 3, 0, "W"), s.window(6, 7, 0, "W"), s.window(2, 3, 10, "E"), s.window(6, 7, 10, "E")
    s.fill(1, 1, 4, 3, 4, 4, "framed_white_plaster"), s.fill(7, 1, 4, 9, 4, 4, "framed_white_plaster")
    s.roof(0, 0, 10, 8, 5, side=2, hip=3)
    s.steps(4, 5, 10)
    for x in (0, 3, 7, 10):
        s.put(x, 4, 9, "murim_bracket", facing="south")
    s.arm(2, 4, 9), s.arm(8, 4, 9)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_wardrobe 1 1 3 E;floor_mattress 9 1 2 S;murim_trunk 8 1 1;murim_dresser 9 1 3 W;murim_mirror 9 2 3 W;ancestor_tablet 5 2 1;murim_counter 5 1 1;fruit_offering 4 2 1;murim_counter 4 1 1;murim_counter 6 1 1;books 6 2 1;"
            "brick_stove 1 1 5;murim_counter 1 1 6 E;bowls 1 2 6 E;rice_sacks 1 1 7 E;murim_low_table 5 1 5;teapot 5 2 5;murim_low_table 6 1 5;bowls 6 2 5;blue_cushion 4 1 5 E;blue_cushion 7 1 5 W;blue_cushion 5 1 4 S;blue_cushion 6 1 4 S;"
            "murim_scholar_desk 9 1 6 E;murim_stool 8 1 6 E;murim_display_case 9 1 5 S;pipa 9 1 7 W")
    s.lamp(5, 4, 3), s.lamp(3, 4, 6), s.lamp(8, 4, 6), s.lamp(2, 4, 3), s.lamp(8, 4, 3)
    s.mark(3, 1, 6, "villager"), s.mark(8, 1, 7, "villager")


def stairs(s, x, z, dx, floor, wood="murim_planks"):
    """Up to a floor at y = floor, along x."""
    for k in range(1, floor + 1):
        a = x + dx * (k - 1)
        s.put(a, k, z, "spruce_stairs", facing="east" if dx > 0 else "west")
        if 1 < k < floor:
            s.put(a, floor, z, None)
        if 1 < k:
            s.put(a, k - 1, z, "spruce_planks")


def tall(s):
    """A workshop on the street, the family above it."""
    s.base(0, 0, 8, 6)
    s.walls(0, 0, 8, 6, 1, 4, every=4)
    s.fill(0, 5, 0, 8, 5, 6, "murim_planks")
    s.fill(5, 1, 6, 7, 3, 6, None), s.door(2, 6, double=False), s.window(2, 4, 0, "W"), s.window(2, 4, 8, "E"), s.window(5, 7, 0, "N")
    s.walls(0, 0, 8, 6, 6, 9, wall="framed_white_plaster", every=4)
    s.window(1, 3, 6, kind="court", y0=7, y1=8), s.window(5, 7, 6, kind="court", y0=7, y1=8), s.window(1, 3, 0, "N", y0=7, y1=8), s.window(2, 4, 8, "E", y0=7, y1=8), s.window(2, 4, 0, "W", y0=7, y1=8)
    s.roof(0, 0, 8, 6, 10)
    for x in range(-1, 10):
        s.put(x, 5, 7, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, 4, 8, "gray_roof_eave", facing="north", half="top")
    for x in (0, 4, 8):
        s.put(x, 4, 7, "murim_bracket", facing="south")
    s.steps(2, 2, 8), s.steps(5, 7, 8), s.arm(2, 4, 7), s.arm(6, 4, 7)
    stairs(s, 1, 1, 1, 5)
    s.items("loom 7 1 1 W;loom 7 1 3 W;fabric_rolls 6 1 1;murim_counter 5 1 5 S;fabric_rolls 7 1 5 S;murim_counter 6 1 5 S;fabric_rolls 6 2 5 S;abacus 5 2 5 S;murim_stool 6 1 3 E;barrel 1 1 3 E;rice_sacks 1 1 4 E;"
            "floor_mattress 7 6 2 S;floor_mattress 6 6 2 S;murim_wardrobe 7 6 5 W;murim_clothes_rack 7 6 4 W;murim_low_table 3 6 4;bowls 3 7 4;blue_cushion 2 6 4 E;blue_cushion 4 6 4 W;brick_stove 1 6 5 E;murim_counter 1 6 4 E;steamer_baskets 1 7 4 E")
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.lamp(4, 4, 4), s.lamp(4, 9, 4)
    s.mark(3, 1, 4, "villager"), s.mark(5, 6, 4, "villager")


def bent(s, garden=False):
    """In an L around a closed court."""
    s.fill(-1, 0, -1, 14, 0, 13, "grass_block")
    s.base(0, 0, 13, 6), s.base(0, 6, 6, 12)
    s.walls(0, 0, 13, 6, 1, 4, every=4), s.walls(0, 6, 6, 12, 1, 4, every=3)
    s.fill(1, 1, 6, 5, 3, 6, "white_plaster"), s.fill(3, 1, 6, 3, 2, 6, None), s.put(6, 1, 6, "murim_pillar", axis="y")
    s.door(9, 6), s.door(6, 9, "E", double=False)
    s.window(7, 8, 6), s.window(11, 12, 6), s.window(1, 3, 0, "N"), s.window(5, 7, 0, "N"), s.window(9, 11, 0, "N"), s.window(2, 4, 12), s.window(8, 10, 0, "W"), s.window(2, 4, 13, "E")
    s.roof(0, 0, 13, 6, 5), s.roof(0, 6, 6, 12, 5, "z", over=(2, 2))
    s.fill(7, 1, 1, 7, 3, 5, "framed_white_plaster"), s.fill(7, 4, 1, 7, 4, 5, "murim_beam", axis="z"), s.fill(7, 1, 3, 7, 2, 3, None)
    s.steps(9, 10, 8), s.arm(8, 4, 7), s.arm(11, 4, 7), s.arm(7, 4, 10, "E")
    s.fill(7, 0, 8, 13, 0, 12, "murim_paving" if not garden else "zen_gravel", **({"pattern": "straight", "facing": "north"} if garden else {}))
    s.steps(9, 10, 8), s.low_wall([(14, 0), (14, 14), (-1, 14)]), s.fill(8, 0, 13, 13, 0, 13, "grass_block")
    s.gate(9, 12, 14), s.fill(10, 0, 9, 11, 0, 14, "murim_paving"), s.fill(-1, 0, 13, 7, 0, 13, "grass_block")
    s.items("floor_mattress 12 1 2 S;floor_mattress 11 1 2 S;murim_wardrobe 9 1 1;murim_dresser 8 1 1;murim_mirror 8 2 1;murim_clothes_rack 12 1 5 W;murim_low_table 9 1 3;teapot 9 2 3;blue_cushion 8 1 3 E;blue_cushion 10 1 3 W;"
            "brick_stove 1 1 1;brick_stove 2 1 1;murim_counter 3 1 1;steamer_baskets 3 2 1;murim_counter 4 1 1;bowls 4 2 1;hanging_food 2 4 2;hanging_food 3 4 2;rice_sacks 1 1 4 E;wine_jar 1 1 5 E;wine_jar 6 1 5 W;murim_low_table 4 1 4;bowls 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W;"
            "floor_mattress 1 1 10 E;loom 1 1 8 E;murim_stool 2 1 8 W;murim_trunk 5 1 11 W;books 4 1 11 N;murim_scholar_desk 1 1 11 E;murim_stool 2 1 11 W")
    s.lamp(10, 4, 3), s.lamp(4, 4, 3), s.lamp(3, 4, 9), s.mark(10, 1, 4, "villager"), s.mark(4, 1, 3, "villager")
    if garden:
        s.tree(12, 1, 10, "cherry", 4, 2), s.items("stone_lantern 8 1 12;penjing 7 1 8 E;flowering_azalea 13 1 12"), s.put(12, 0, 10, "grass_block")
    else:
        s.items("wine_jar 13 1 8 W;wine_jar 13 1 9 W;wine_jar 13 2 8 W;wine_jar 12 1 8 S;murim_bench 7 1 12 E;composter 13 1 12")
        s.fill(12, 1, 11, 12, 2, 11, None)


def bent_garden(s):
    bent(s, True)


def horseshoe(s):
    """In a U: three wings, the court open to the street behind its gate."""
    s.fill(-1, 0, -1, 19, 0, 13, "murim_paving")
    s.base(0, 0, 18, 6), s.base(0, 6, 4, 12), s.base(14, 6, 18, 12)
    s.walls(0, 0, 18, 6, 1, 4, every=3), s.walls(0, 6, 4, 12, 1, 4, every=3), s.walls(14, 6, 18, 12, 1, 4, every=3)
    s.fill(1, 1, 6, 3, 3, 6, "white_plaster"), s.fill(15, 1, 6, 17, 3, 6, "white_plaster"), s.fill(2, 1, 6, 2, 2, 6, None), s.fill(16, 1, 6, 16, 2, 6, None)
    s.door(8, 6), s.window(5, 5, 6), s.window(7, 7, 6), s.fill(10, 1, 6, 11, 3, 6, "white_plaster"), s.window(10, 11, 6), s.window(13, 13, 6), s.window(4, 5, 0, "N"), s.window(7, 8, 0, "N"), s.window(10, 11, 0, "N"), s.window(13, 14, 0, "N")
    s.door(4, 9, "E", False), s.door(14, 9, "W", False), s.window(10, 11, 4, "E"), s.window(10, 11, 14, "W"), s.window(1, 2, 12), s.window(16, 17, 12), s.window(7, 8, 0, "W"), s.window(7, 8, 18, "E")
    s.roof(0, 0, 18, 6, 5), s.roof(0, 6, 4, 12, 5, "z", over=(2, 2)), s.roof(14, 6, 18, 12, 5, "z", over=(2, 2))
    s.fill(5, 1, 1, 5, 4, 5, "framed_white_plaster"), s.fill(5, 1, 3, 5, 2, 3, None), s.fill(13, 1, 1, 13, 4, 5, "framed_white_plaster"), s.fill(13, 1, 3, 13, 2, 3, None)
    s.steps(8, 9, 8), s.arm(7, 4, 7), s.arm(11, 4, 7)
    s.low_wall([(5, 13), (13, 13)]), s.gate(7, 11, 13), s.fill(8, 0, 13, 10, 0, 13, "murim_paving")
    s.items("murim_low_table 9 1 3;teapot 9 2 3;murim_low_table 10 1 3;bowls 10 2 3;blue_cushion 8 1 3 E;blue_cushion 11 1 3 W;blue_cushion 9 1 2 S;blue_cushion 10 1 2 S;murim_counter 9 1 1;ancestor_tablet 9 2 1;murim_display_case 7 1 1;murim_display_case 11 1 1;pipa 12 1 5 W;"
            "floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_wardrobe 4 1 1;murim_trunk 4 1 5 N;murim_dresser 1 1 5 E;murim_mirror 1 2 5 E;floor_mattress 17 1 2 S;floor_mattress 16 1 2 S;murim_wardrobe 14 1 1;murim_clothes_rack 14 1 5 N;"
            "brick_stove 1 1 8 E;brick_stove 1 1 9 E;murim_counter 1 1 10 E;steamer_baskets 1 2 10 E;hanging_food 2 4 8 E;rice_sacks 1 1 11 E;wine_jar 3 1 11 N;loom 17 1 8 W;murim_stool 16 1 8 E;fabric_rolls 17 1 10 W;murim_scholar_desk 17 1 11 W;"
            "wine_jar 5 1 12 E;wine_jar 6 1 12 N;wine_jar 5 2 12 E;murim_bench 5 1 9 E;penjing 13 1 7 W;stone_lantern 13 1 12")
    s.lamp(9, 4, 4), s.lamp(3, 4, 3), s.lamp(15, 4, 3), s.lamp(2, 4, 9), s.lamp(16, 4, 9)
    s.mark(9, 1, 4, "villager"), s.mark(12, 1, 4, "villager")


def rich(s):
    """Red lacquer, a main house and its study around a garden with a pond."""
    s.fill(-1, 0, -1, 17, 0, 16, "grass_block")
    s.base(0, 0, 12, 8, floor="red_lacquer_planks")
    s.walls(0, 0, 12, 8, 1, 4, "red_lacquer", every=4, beam="painted_beam")
    s.door(5, 8), s.put(7, 1, 8, "white_plaster"), s.window(1, 3, 8, kind="court"), s.window(9, 11, 8, kind="court"), s.put(7, 2, 8, "court_lattice"), s.put(7, 3, 8, "court_lattice")
    s.window(1, 3, 0, "N", "court"), s.window(9, 11, 0, "N", "court"), s.window(2, 3, 0, "W", "court"), s.window(6, 6, 0, "W", "court"), s.window(2, 3, 12, "E", "court"), s.window(5, 6, 12, "E", "court")
    s.fill(4, 1, 1, 4, 4, 7, "framed_white_plaster"), s.fill(4, 1, 5, 4, 2, 5, None), s.fill(8, 1, 1, 8, 4, 7, "framed_white_plaster"), s.fill(8, 1, 5, 8, 2, 5, None)
    s.roof(0, 0, 12, 8, 5, side=2, hip=3, wood="red_lacquer")
    for x in (0, 4, 8, 12):
        s.put(x, 4, 9, "red_lacquer_bracket", facing="south")
    s.steps(5, 6, 10), s.arm(3, 4, 9, wood="red_lacquer"), s.arm(9, 4, 9, wood="red_lacquer")
    s.base(12, 11, 16, 15, floor="red_lacquer_planks", rim=0)
    s.walls(12, 11, 16, 15, 1, 4, "red_lacquer", every=9, beam="painted_beam")
    s.fill(12, 1, 12, 12, 3, 14, None), s.window(13, 15, 11, "N", "court"), s.window(13, 15, 15, "S", "court"), s.window(12, 14, 16, "E", "court")
    s.roof(12, 11, 16, 15, 5, over=(1, 1), hip=2, wood="red_lacquer")
    s.low_wall([(17, -1), (17, 17), (-1, 17), (-1, -1)]), s.gate(4, 7, 17, "red_lacquer"), s.fill(5, 0, 11, 6, 0, 17, "murim_paving"), s.fill(7, 0, 13, 11, 0, 13, "murim_paving")
    s.fill(0, 0, 12, 3, 0, 15, "stone_bricks"), s.fill(1, 0, 13, 2, 0, 14, "water"), s.put(1, 1, 13, "lily_pad"), s.fill(1, -1, 13, 2, -1, 14, "stone_bricks")
    s.tree(9, 1, 15, "cherry", 4, 2), s.items("stone_lantern 3 1 12;stone_lantern 8 1 11;flowering_azalea 0 1 11;azalea 10 1 11;flowering_azalea 14 1 9;penjing 4 1 9 S;penjing 7 1 9 S")
    s.items("red_lacquer_canopy_bed 1 1 2 S;red_lacquer_wardrobe 3 1 1;red_lacquer_dresser 1 1 6 E;red_lacquer_mirror 1 2 6 E;red_lacquer_clothes_rack 2 1 7 N;red_lacquer_wash_stand 3 1 7 N;red_lacquer_trunk 1 1 4 E;"
            "red_lacquer_low_table 6 1 4;teapot 6 2 4;red_cushion 5 1 4 E;red_cushion 7 1 4 W;red_cushion 6 1 3 S;red_lacquer_display_case 5 1 1;red_lacquer_display_case 7 1 1;red_lacquer_counter 6 1 1;ancestor_tablet 6 2 1;"
            "floor_mattress 11 1 2 S;floor_mattress 10 1 2 S;red_lacquer_wardrobe 9 1 1;brick_stove 11 1 7 W;brick_stove 11 1 6 W;red_lacquer_counter 11 1 5 W;steamer_baskets 11 2 5 W;rice_sacks 10 1 7 N;wine_jar 9 1 7 N;"
            "guqin_table 14 1 13 W;red_cushion 13 1 13 E;red_lacquer_scholar_desk 15 1 12 W;books 15 1 14 W;floor_lamp 13 1 14")
    s.lamp(6, 4, 6), s.lamp(2, 4, 5), s.lamp(10, 4, 4), s.lamp(14, 4, 13)
    s.mark(6, 1, 5, "villager"), s.mark(9, 1, 5, "villager")


HOUSES = {"small": small, "timber": timber, "porch": porch, "two_rooms": two_rooms, "hipped": hipped, "tall": tall, "bent": bent, "bent_garden": bent_garden, "horseshoe": horseshoe, "rich": rich}
