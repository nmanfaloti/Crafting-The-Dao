"""What is not a house: inn, shops, temple, dojo, square and fields."""
from houses import stairs
from kit import mirrored

TIMBER = {"white_plaster": "framed_white_plaster", "square_lattice": "diamond_lattice"}
OCHRE = {"white_plaster": "framed_ochre_plaster", "court_lattice": "diamond_lattice"}


def inn(s):
    """Tables below, rooms above with a gallery over the street."""
    s.base(0, 0, 14, 10)
    s.base(0, 9, 14, 12)
    s.walls(0, 0, 14, 8, 1, 4, "red_lacquer", every=4, beam="painted_beam")
    s.fill(0, 5, 0, 14, 5, 10, "murim_planks")
    s.door(6, 8), s.window(1, 3, 8, kind="diamond"), s.window(9, 11, 8, kind="diamond"), s.put(5, 2, 8, "diamond_lattice"), s.put(5, 3, 8, "diamond_lattice")
    s.window(2, 3, 0, "W", "diamond"), s.window(5, 7, 0, "W", "diamond"), s.window(5, 7, 14, "E", "diamond"), s.window(1, 3, 0, "N", "diamond")
    for x in (0, 5, 9, 14):
        s.fill(x, 1, 10, x, 3, 10, "red_lacquer_pillar", axis="y"), s.put(x, 4, 9, "red_lacquer_beam", axis="z")
        s.fill(x, 6, 10, x, 8, 10, "red_lacquer_pillar", axis="y"), s.put(x, 9, 9, "red_lacquer_beam", axis="z")
    s.fill(0, 4, 10, 14, 4, 10, "painted_beam", axis="x"), s.fill(0, 9, 10, 14, 9, 10, "painted_beam", axis="x")
    s.walls(0, 0, 14, 8, 6, 9, "red_lacquer", every=4, beam="painted_beam")
    for a in (2, 6, 11):
        s.door(a, 8, double=False, y=6)
    s.window(3, 3, 8, kind="court", y0=7, y1=8), s.window(9, 10, 8, kind="court", y0=7, y1=8), s.window(1, 3, 0, "N", y0=7, y1=8), s.window(5, 7, 0, "N", y0=7, y1=8), s.window(9, 11, 0, "N", y0=7, y1=8), s.window(2, 3, 14, "E", y0=7, y1=8), s.window(5, 6, 0, "W", y0=7, y1=8)
    for x in range(0, 15):
        if x not in (0, 5, 9, 14):
            s.put(x, 6, 10, "red_lacquer_balustrade")
    for z in (9,):
        s.put(0, 6, z, "red_lacquer_balustrade"), s.put(14, 6, z, "red_lacquer_balustrade")
    for x in range(-1, 16):
        s.put(x, 5, 11, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, 4, 12, "gray_roof_eave", facing="north", half="top")
    s.roof(0, 0, 14, 8, 10, over=(2, 4), side=2, hip=3, wood="red_lacquer")
    s.steps(5, 8, 13), s.fill(-1, 0, 12, 15, 0, 12, "stone_bricks")
    # upstairs: a passage behind three rooms
    s.fill(1, 6, 4, 13, 9, 4, "white_plaster"), s.fill(5, 6, 5, 5, 9, 7, "white_plaster"), s.fill(9, 6, 5, 9, 9, 7, "white_plaster")
    for a in (3, 7, 11):
        s.door(a, 4, double=False, y=6)
    stairs(s, 9, 1, 1, 5, "red_lacquer")
    for x in range(9, 13):
        s.put(x, 6, 2, "red_lacquer_balustrade")
    s.items("red_lacquer_counter 2 1 3 S;red_lacquer_counter 3 1 3 S;red_lacquer_counter 4 1 3 S;red_lacquer_counter 5 1 3 S;red_lacquer_counter 5 1 2 E;abacus 3 2 3 S;wine_cups 5 2 3 S;books 2 2 3 S;wine_jar 1 1 1;wine_jar 2 1 1;wine_jar 1 2 1;wine_jar 3 1 1;red_lacquer_key_rack 4 2 1;red_lacquer_key_rack 5 2 1;red_lacquer_display_case 4 1 1 S;"
            "brick_stove 7 1 1;brick_stove 8 1 1;hanging_food 7 4 1;hanging_food 8 4 1;red_lacquer_low_table 2 1 6;bowls 2 2 6;red_cushion 1 1 6 E;red_cushion 3 1 6 W;red_cushion 2 1 5 S;red_cushion 2 1 7 N;red_lacquer_low_table 10 1 5;steamer_baskets 10 2 5;red_lacquer_low_table 11 1 5;wine_cups 11 2 5;red_cushion 9 1 5 E;red_cushion 12 1 5 W;red_cushion 10 1 6 N;red_cushion 11 1 6 N;red_cushion 11 1 4 S;"
            "pipa 13 1 7 W;red_lacquer_stool 13 1 6 W;folding_screen 13 1 3 W;floor_mattress 2 6 6 E;red_lacquer_low_table 4 6 7;teapot 4 7 7;red_lacquer_trunk 1 6 5 E;floor_mattress 8 6 6 S;red_lacquer_low_table 8 6 7 S;books 8 7 7;red_lacquer_trunk 6 6 5 E;"
            "red_lacquer_canopy_bed 13 6 6 S;red_lacquer_wardrobe 10 6 5 S;red_lacquer_dresser 13 6 7 W;red_lacquer_mirror 13 7 7 W;red_lacquer_bench 2 1 10 S;red_lacquer_bench 12 1 10 S;wine_jar 1 1 10;wine_jar 13 1 10;ink_scroll 5 7 1 S")
    s.lamp(3, 4, 5), s.lamp(11, 4, 5), s.lamp(7, 4, 5), s.lamp(3, 9, 6), s.lamp(7, 9, 6), s.lamp(11, 9, 6), s.lamp(3, 9, 2), s.lamp(11, 9, 2), s.lamp(7, 9, 2)
    for x in (2, 12):
        s.lamp(x, 3, 10), s.lamp(x, 8, 10)
    s.mark(4, 1, 5, "villager"), s.mark(7, 6, 6, "villager")
    s.put(7, 4, 11, "inn_sign", facing="south", hanging=False), s.put(5, 3, 11, "inn_sign", facing="south", hanging=True), s.lamp(4, 8, 10), s.lamp(10, 8, 10)


def shop(s, sign, awning, wood="murim", w=8, wall="white_plaster", beam=None):
    """The shell of a shop: a counter open to the street under its awning, a door beside it."""
    s.base(0, 0, w, 8)
    s.walls(0, 0, w, 8, 1, 4, wood, wall, every=4, beam=beam)
    s.door(2, 8, double=False)
    s.fill(5, 1, 8, w - 1, 3, 8, None)
    s.roof(0, 0, w, 8, 5, wall=wall, wood=wood)
    for x in range(4, w + 1):
        s.put(x, 3, 9, awning + "_awning", facing="north", half="top"), s.put(x, 3, 10, awning + "_awning", facing="north", half="bottom")
    s.put(1, 3, 9, sign, facing="south", hanging=False)
    s.arm(2, 4, 9, wood=wood), s.steps(2, 2, 10), s.put(0, 3, 9, sign, facing="south", hanging=True)


def apothecary(s, awning="green"):
    s.loot = "apothecary"
    shop(s, "apothecary_sign", awning, w=9)
    s.window(2, 4, 0, "W"), s.window(2, 3, 9, "E"), s.window(1, 3, 0, "N")
    s.fill(1, 1, 4, 3, 4, 4, "framed_white_plaster"), s.fill(4, 1, 1, 4, 4, 4, "framed_white_plaster"), s.fill(3, 1, 4, 3, 2, 4, None)
    s.items("murim_counter 5 1 8 S;murim_counter 6 1 8 S;murim_counter 7 1 8 S;murim_counter 8 1 8 S;merchant_scale 6 2 8 S;abacus 8 2 8 S;books 5 2 8 S;apothecary_cabinet 5 1 1;apothecary_cabinet 6 1 1;apothecary_cabinet 7 1 1;apothecary_cabinet 8 1 1;apothecary_cabinet 5 2 1;apothecary_cabinet 6 2 1;apothecary_cabinet 7 2 1;pill_shelf 8 2 1;"
            "alchemy_cauldron 7 1 4;herb_rack 8 1 3 W;drying_rack 8 1 5 W;mortar 5 1 4;murim_stool 6 1 6 N;floor_mattress 1 1 2 S;murim_trunk 3 1 1;books 2 1 1;penjing 1 1 6 E;murim_low_table 2 1 6;teapot 2 2 6")
    s.lamp(6, 4, 5), s.lamp(2, 4, 2), s.lamp(7, 4, 2), s.mark(7, 1, 6, "villager")


def smithy(s):
    """Half of it an open forge."""
    s.loot = "smithy"
    s.base(0, 0, 11, 8, floor="stone_bricks"), s.fill(1, 0, 1, 4, 0, 7, "murim_planks")
    s.walls(0, 0, 11, 8, 1, 4, wall="framed_ochre_plaster", every=5)
    s.fill(5, 1, 1, 5, 4, 7, "framed_ochre_plaster"), s.fill(5, 1, 5, 5, 2, 5, None)
    s.fill(6, 1, 8, 10, 3, 8, None), s.fill(11, 1, 4, 11, 3, 7, None), s.put(11, 1, 4, "murim_pillar", axis="y"), s.fill(11, 1, 4, 11, 3, 4, "murim_pillar", axis="y")
    s.door(2, 8, double=False), s.window(3, 4, 8, kind="diamond"), s.window(2, 5, 0, "W", "diamond"), s.window(2, 3, 0, "N", "diamond")
    s.roof(0, 0, 11, 8, 5, wall="framed_ochre_plaster")
    s.fill(8, 1, 1, 10, 4, 2, "bricks"), s.put(9, 1, 2, "blast_furnace", facing="south", lit=True), s.put(9, 2, 2, "iron_bars", east=True, west=True), s.put(10, 2, 2, "bricks")
    s.fill(9, 5, 1, 9, 8, 1, "bricks"), s.put(9, 9, 1, "brick_wall")
    s.items("great_bellows 7 1 2 S;minecraft:anvil 8 1 5 E;minecraft:grindstone 10 1 6;minecraft:smithing_table 6 1 1;smith_rack 6 2 1 S;minecraft:cauldron 10 1 4;sword_rack 6 1 7 E;minecraft:raw_iron_block 6 1 3;minecraft:barrel 6 1 4;minecraft:coal_block 10 1 3;"
            "floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_wardrobe 4 1 1;murim_trunk 3 1 1;brick_stove 1 1 7 E;murim_counter 1 1 6 E;bowls 1 2 6 E;murim_low_table 3 1 5;teapot 3 2 5;blue_cushion 2 1 5 E;blue_cushion 3 1 4 S")
    s.put(8, 1, 5, "anvil", facing="east"), s.put(10, 1, 6, "grindstone", face="floor", facing="west"), s.put(10, 1, 4, "water_cauldron", level=3)
    s.arm(2, 4, 9), s.arm(5, 4, 9), s.mark(8, 1, 6, "villager"), s.arm(9, 4, 9), s.steps(2, 2, 10), s.steps(6, 10, 10), s.lamp(3, 4, 4), s.lamp(8, 4, 6), s.arm(6, 4, -1, "N"), s.arm(11, 4, -1, "N")
    s.put(1, 3, 9, "forge_sign", facing="south", hanging=False), s.put(0, 3, 9, "forge_sign", facing="south", hanging=True)


def herbalist(s):
    """The stall of the herbalist, and a small field."""
    s.fill(0, 0, 0, 10, 0, 8, "grass_block")
    s.fill(1, 0, 1, 5, 0, 5, "farmland", moisture=7), s.fill(3, 0, 1, 3, 0, 5, "water")
    for x, herb in ((1, "ginseng"), (2, "spirit_dew_grass"), (4, "ginseng"), (5, "millennial_ginger")):
        for z in range(1, 6):
            if s.r.random() < .7:
                s.put(x, 1, z, "ctdmod:" + herb, age=s.r.randint(1, 2))
    for x in range(0, 11):
        for z in (0, 8):
            s.put(x, 1, z, "murim_fence")
    for z in range(0, 9):
        s.put(0, 1, z, "murim_fence"), s.put(10, 1, z, "murim_fence")
    s.fill(2, 0, 6, 8, 0, 8, "dirt_path"), s.put(5, 1, 8, "murim_fence_gate", facing="south"), s.fill(6, 0, 1, 9, 0, 7, "dirt_path")
    for x in (6, 9):
        for z in (1, 4):
            s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
    s.fill(6, 4, 1, 9, 4, 1, "murim_beam", axis="x"), s.fill(6, 4, 4, 9, 4, 4, "murim_beam", axis="x")
    s.roof(6, 0, 9, 4, 5, over=(1, 1))
    s.items("drying_rack 8 1 1 S;herb_rack 7 1 1 S;rice_sacks 9 1 2 W;minecraft:composter 1 1 7;stone_lantern 9 1 7;wine_jar 8 1 7"), s.lamp(8, 3, 4)
    s.b[7, 1, 3] = ("ctdmod:herb_stall", {"facing": "south", "season": "spring"}, {"id": "ctdmod:herb_stall", "Claim": 1})
    s.item("floor_mattress 9 1 3 S"), s.mark(8, 1, 3, "villager")


def temple(s, leaves="cherry_leaves", wood="cherry_wood"):
    """A shrine on its terrace, and the tree people hang their wishes on."""
    s.fill(-1, 0, -1, 12, 0, 13, "murim_paving")
    s.fill(1, 1, 0, 11, 1, 6, "stone_bricks"), s.fill(2, 1, 1, 10, 1, 5, "red_lacquer_planks"), s.steps(5, 7, 7, y=1)
    s.walls(3, 1, 9, 5, 2, 5, "red_lacquer", every=9, beam="painted_beam")
    s.fill(4, 2, 5, 8, 4, 5, None), s.window(2, 4, 3, "W", "court", 3, 4), s.window(2, 4, 9, "E", "court", 3, 4)
    s.roof(3, 1, 9, 5, 6, side=2, hip=3, wood="red_lacquer", great=True)
    s.items("arhat_statue 6 2 2 S;red_lacquer_counter 5 2 2;red_lacquer_counter 7 2 2;fruit_offering 5 3 2;lotus_vase 7 3 2;incense_burner 6 1 9;prayer_cushion 5 2 4 N;prayer_cushion 7 2 4 N;stone_lantern 3 1 8;stone_lantern 9 1 8")
    s.lamp(4, 5, 4), s.lamp(8, 5, 4), s.arm(4, 5, 6, wood="red_lacquer"), s.arm(8, 5, 6, wood="red_lacquer")
    s.fill(0, 0, 9, 3, 0, 12, "grass_block")
    for i in range(5):
        s.put(1, 1 + i, 11, wood, axis="y")
    for dx, dz, y in ((1, 0, 4), (-1, 0, 5), (0, 1, 4), (0, -1, 5)):
        for k in (1, 2):
            s.put(1 + dx * k, y, 11 + dz * k, wood, axis="x" if dx else "z")
        s.lamp(1 + dx * 2, y - 1, 11 + dz * 2)
    for a in range(-3, 4):
        for b in range(-3, 4):
            for c in range(5, 9):
                if a * a + b * b + ((c - 5) * 1.3) ** 2 <= 11 - 2 * s.r.random() and (1 + a, c, 11 + b) not in s.b:
                    s.put(1 + a, c, 11 + b, leaves, persistent=True)
    s.items("minecraft:pink_petals 3 1 10;minecraft:pink_petals 0 1 9;red_cushion 2 1 9 S"), s.put(11, 1, 9, "bell", attachment="floor", facing="south")


def well(s, wood="red_lacquer", tree=None):
    s.fill(0, 0, 0, 4, 0, 4, "murim_paving"), s.fill(1, 0, 1, 3, 1, 3, "stone_bricks"), s.fill(1, 1, 1, 3, 1, 3, "stone_brick_wall"), s.fill(2, -3, 2, 2, 0, 2, "water"), s.put(2, 1, 2, None)
    for x in (0, 4):
        s.fill(x, 1, 2, x, 3, 2, wood + "_pillar", axis="y")
    s.fill(0, 4, 2, 4, 4, 2, wood + "_beam", axis="x"), s.put(2, 3, 2, "chain", axis="y")
    s.put(4, 1, 4, "water_cauldron", level=3), s.item("stone_lantern 0 1 4")
    if tree:
        s.put(4, 0, 0, "grass_block"), s.tree(4, 1, 0, tree, 6, 3)
    else:
        s.roof(0, 1, 4, 3, 5, over=(1, 1))


def stall(cloth, goods):
    def draw(s):
        s.loot = "market"
        for x in (0, 4):
            s.fill(x, 0, 0, x, 2, 0, "murim_fence"), s.fill(x, 0, 2, x, 1, 2, "murim_fence")
        s.fill(0, 3, 0, 4, 3, 0, "murim_beam", axis="x")
        for x in range(0, 5):
            s.put(x, 3, 1, cloth + "_awning", facing="north", half="top"), s.put(x, 3, 2, cloth + "_awning", facing="north", half="bottom")
        s.items("murim_counter 1 0 2;murim_counter 2 0 2;murim_counter 3 0 2;" + goods), s.lamp(2, 2, 0)
    return draw


def dojo(s, tree="cherry", court="zen_sand"):
    """A court to train in, the hall of the sect at its end, a drum on its tower, an old tree."""
    s.loot = "dojo"
    s.fill(0, 0, 0, 20, 0, 23, "murim_paving")
    if court == "stage":  # to fight in front of all
        s.fill(7, 1, 13, 13, 1, 19, "stone_bricks"), s.fill(8, 1, 14, 12, 1, 18, "polished_andesite"), s.steps(9, 11, 20, y=1), s.steps(9, 11, 12, "N", y=1)
    else:
        s.fill(5, 0, 11, 15, 0, 20, court, pattern="straight", facing="north")
    s.low_wall([(0, 23), (0, 0), (20, 0), (20, 23), (0, 23)], height=2)
    s.gate(8, 12, 23, "red_lacquer", y=4, great=True), s.fill(9, 0, 23, 11, 0, 23, "murim_paving")
    s.put(10, 4, 24, "dojo_sign", facing="south", hanging=False), s.fill(9, 4, 23, 11, 4, 23, "red_lacquer_beam", axis="x"), s.arm(9, 5, 24, wood="red_lacquer"), s.arm(11, 5, 24, wood="red_lacquer")
    # the hall
    s.fill(3, 1, 1, 17, 1, 9, "stone_bricks"), s.fill(4, 1, 2, 16, 1, 9, "red_lacquer_planks"), s.fill(3, 1, 9, 17, 1, 9, "stone_bricks"), s.steps(8, 12, 10, y=1)
    s.walls(4, 2, 16, 8, 2, 6, "red_lacquer", every=4, beam="painted_beam")
    s.fill(9, 2, 8, 11, 4, 8, None), s.fill(9, 5, 8, 11, 5, 8, "red_lacquer_planks"), s.window(5, 7, 8, kind="court", y0=3, y1=5), s.window(13, 15, 8, kind="court", y0=3, y1=5), s.window(4, 6, 4, "W", "court", 3, 5), s.window(4, 6, 16, "E", "court", 3, 5)
    s.roof(4, 2, 16, 8, 7, side=2, hip=3, wood="red_lacquer", great=True)
    for x in (4, 8, 12, 16):
        s.put(x, 6, 9, "red_lacquer_bracket", facing="south")
    s.arm(6, 6, 9, wood="red_lacquer"), s.arm(14, 6, 9, wood="red_lacquer"), s.put(10, 5, 9, "dojo_sign", facing="south", hanging=False)
    for x in range(7, 14):
        for z in range(4, 8):
            s.put(x, 2, z, "tatami", facing="east" if (x + z) % 2 else "south")
    s.items("red_lacquer_armchair 10 2 3 S;red_lacquer_counter 8 2 3;red_lacquer_counter 12 2 3;incense_burner 8 3 3;lotus_vase 12 3 3;sword_rack 5 2 3 S;sword_rack 6 2 3 S;scroll_rack 14 2 3 S;scroll_rack 15 2 3 S;scroll_rack 14 3 3 S;floor_mattress 5 2 6 S;floor_mattress 6 2 6 S;red_lacquer_wardrobe 5 2 4 E;red_lacquer_low_table 14 2 6;teapot 14 3 6;red_cushion 13 2 6 E;red_cushion 15 2 6 W")
    s.lamp(8, 6, 6), s.lamp(12, 6, 6), s.lamp(5, 6, 5), s.lamp(15, 6, 5)
    # court
    s.items("wooden_dummy 2 1 12 E;wooden_dummy 2 1 14 E;balance_post 17 1 13;balance_post 18 1 14;balance_post 18 2 14;balance_post 17 1 15;balance_post 18 1 16;balance_post 18 2 16;sword_rack 4 1 10 S;red_lacquer_gong 15 1 10 S;stone_lantern 7 1 22;stone_lantern 13 1 22;red_lacquer_bench 1 1 16 E;red_lacquer_bench 1 1 17 E")
    s.fill(17, 1, 11, 17, 3, 11, "red_lacquer_pillar", axis="y"), s.fill(19, 1, 11, 19, 3, 11, "red_lacquer_pillar", axis="y"), s.fill(17, 4, 11, 19, 4, 11, "red_lacquer_beam", axis="x"), s.item("punching_bag 18 3 11 S")
    # drum tower
    s.fill(1, 1, 18, 5, 3, 22, "stone_bricks"), s.fill(1, 3, 18, 5, 3, 22, "red_lacquer_planks")
    for y in (1, 2, 3):
        s.put(6, y, 20, "ladder", facing="east")
    for x in (1, 5):
        for z in (18, 22):
            s.fill(x, 4, z, x, 6, z, "red_lacquer_pillar", axis="y")
    for a in (2, 3, 4):
        s.put(a, 4, 18, "red_lacquer_balustrade"), s.put(a, 4, 22, "red_lacquer_balustrade"), s.put(1, 4, a + 17, "red_lacquer_balustrade")
        s.fill(a, 7, 18, a, 7, 18, "painted_beam", axis="x"), s.put(a, 7, 22, "painted_beam", axis="x"), s.put(1, 7, a + 17, "painted_beam", axis="z"), s.put(5, 7, a + 17, "painted_beam", axis="z")
    s.put(5, 4, 18, "red_lacquer_pillar", axis="y"), s.put(5, 4, 19, "red_lacquer_balustrade"), s.put(5, 4, 21, "red_lacquer_balustrade")
    for x in (1, 5):
        for z in (18, 22):
            s.put(x, 7, z, "painted_beam", axis="x")
    s.roof(1, 18, 5, 22, 8, over=(2, 2), side=2, hip=3, wood="red_lacquer", great=True), s.item("war_drum 3 4 20 S"), s.lamp(4, 7, 20)
    s.tree(17, 1, 19, tree, 6, 3), s.fill(16, 0, 18, 18, 0, 20, "grass_block")
    s.fill(7, 0, 24, 13, 0, 25, "murim_paving")
    for x, z in ((8, 15), (12, 15), (10, 5)):
        s.mark(x, 2 if z == 5 or court == "stage" else 1, z, "expert" if z == 5 else "disciple")
    s.put(7, 1, 25, "mont_hua_banner", facing="south", mast=True, great=True), s.put(13, 1, 25, "mont_hua_banner", facing="south", mast=True, great=True)


def inn_court(s):
    """All on one floor, in an L: the hall is open on a court where one also eats."""
    s.fill(-1, 0, -1, 17, 0, 14, "murim_paving")
    s.base(0, 0, 16, 6), s.base(0, 6, 6, 12)
    s.walls(0, 0, 16, 6, 1, 4, "red_lacquer", every=4, beam="painted_beam"), s.walls(0, 6, 6, 12, 1, 4, "red_lacquer", every=3, beam="painted_beam")
    s.fill(1, 1, 6, 5, 3, 6, "white_plaster"), s.fill(3, 1, 6, 3, 2, 6, None), s.put(6, 1, 6, "red_lacquer_pillar", axis="y")
    s.fill(9, 1, 6, 11, 3, 6, None), s.fill(13, 1, 6, 15, 3, 6, None), s.window(7, 7, 6, kind="diamond")
    s.window(1, 3, 0, "N", "diamond"), s.window(9, 11, 0, "N", "diamond"), s.window(2, 4, 16, "E", "diamond"), s.window(1, 2, 12, kind="diamond"), s.window(4, 5, 12, kind="diamond"), s.window(8, 10, 0, "W", "diamond")
    s.door(6, 10, "E", double=False)
    s.roof(0, 0, 16, 6, 5, wood="red_lacquer", hip=3, side=2), s.roof(0, 6, 6, 12, 5, "z", over=(2, 2), wood="red_lacquer")
    s.steps(9, 11, 8), s.steps(13, 15, 8), s.arm(8, 4, 7, wood="red_lacquer"), s.arm(12, 4, 7, wood="red_lacquer"), s.arm(16, 4, 7, wood="red_lacquer"), s.arm(7, 4, 9, "E", wood="red_lacquer"), s.steps(10, 10, 8, "E")
    s.put(10, 4, 7, "inn_sign", facing="south", hanging=False), s.put(3, 3, 13, "inn_sign", facing="south", hanging=False), s.arm(1, 4, 13, wood="red_lacquer"), s.arm(5, 4, 13, wood="red_lacquer")
    s.items("red_lacquer_counter 1 1 3 S;red_lacquer_counter 2 1 3 S;red_lacquer_counter 3 1 3 S;red_lacquer_counter 4 1 3 S;abacus 2 2 3 S;wine_cups 4 2 3 S;wine_jar 1 1 1;wine_jar 2 1 1;wine_jar 1 2 1;red_lacquer_key_rack 3 2 1;red_lacquer_display_case 5 1 1;"
            "brick_stove 7 1 1;brick_stove 8 1 1;hanging_food 7 4 2;hanging_food 8 4 2;rice_sacks 9 1 1 S;red_lacquer_low_table 10 1 4;steamer_baskets 10 2 4;red_cushion 9 1 4 E;red_cushion 11 1 4 W;red_cushion 10 1 3 S;"
            "red_lacquer_low_table 14 1 3;bowls 14 2 3;red_cushion 13 1 3 E;red_cushion 15 1 3 W;red_cushion 14 1 2 S;dance_drum 15 1 1 S;pipa 13 1 1 S;"
            "floor_mattress 1 1 9 S;floor_mattress 2 1 9 S;red_lacquer_trunk 3 1 7;floor_mattress 2 1 11 E;red_lacquer_wardrobe 5 1 8 W;folding_screen 4 1 11 N;"
            "red_lacquer_low_table 10 1 11;teapot 10 2 11;red_cushion 9 1 11 E;red_cushion 11 1 11 W;red_lacquer_low_table 14 1 11;wine_cups 14 2 11;red_cushion 13 1 11 E;red_cushion 15 1 11 W;red_parasol 12 1 9;wine_jar 16 1 9;wine_jar 17 1 9;stone_lantern 8 1 13;stone_lantern 16 1 13")
    s.lamp(3, 4, 3), s.lamp(10, 4, 3), s.lamp(14, 4, 4), s.lamp(3, 4, 9), s.lamp(5, 4, 4)
    s.mark(3, 1, 4, "villager"), s.mark(4, 1, 9, "villager")


def apothecary_house(s):
    """The shop on the street, the family above it."""
    s.loot = "apothecary"
    s.base(0, 0, 8, 6)
    s.walls(0, 0, 8, 6, 1, 4, every=4)
    s.fill(0, 5, 0, 8, 5, 6, "murim_planks")
    s.fill(5, 1, 6, 7, 3, 6, None), s.door(2, 6, double=False), s.window(2, 4, 0, "W"), s.window(2, 4, 8, "E")
    s.walls(0, 0, 8, 6, 6, 9, wall="framed_white_plaster", every=4)
    s.window(1, 3, 6, kind="court", y0=7, y1=8), s.window(5, 7, 6, kind="court", y0=7, y1=8), s.window(1, 3, 0, "N", y0=7, y1=8), s.window(2, 4, 8, "E", y0=7, y1=8), s.window(2, 4, 0, "W", y0=7, y1=8)
    s.roof(0, 0, 8, 6, 10)
    for x in range(4, 9):
        s.put(x, 3, 7, "green_awning", facing="north", half="top"), s.put(x, 3, 8, "green_awning", facing="north", half="bottom")
    s.steps(2, 2, 8), s.arm(2, 4, 7), s.put(1, 3, 7, "apothecary_sign", facing="south", hanging=False), s.put(0, 3, 7, "apothecary_sign", facing="south", hanging=True), s.arm(4, 9, 7), s.lamp(4, 8, 7)
    stairs(s, 1, 1, 1, 5)
    s.items("murim_counter 5 1 6 S;murim_counter 6 1 6 S;murim_counter 7 1 6 S;merchant_scale 5 2 6 S;abacus 7 2 6 S;apothecary_cabinet 7 1 1;apothecary_cabinet 6 1 1;apothecary_cabinet 7 2 1;apothecary_cabinet 6 2 1;pill_shelf 7 3 1;"
            "alchemy_cauldron 4 1 3;herb_rack 7 1 3 W;mortar 7 1 4 W;drying_rack 1 1 3 E;rice_sacks 1 1 5 E;"
            "floor_mattress 7 6 2 S;floor_mattress 6 6 2 S;murim_wardrobe 7 6 5 W;murim_low_table 4 6 4;teapot 4 7 4;blue_cushion 3 6 4 E;blue_cushion 5 6 4 W;brick_stove 1 6 5 E;murim_counter 1 6 4 E;books 1 7 4 E")
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.lamp(4, 4, 4), s.lamp(4, 9, 4), s.mark(6, 1, 4, "villager")


def smithy_yard(s):
    """The forge under its own roof beside the house, with the whole yard to work in."""
    s.loot = "smithy"
    s.fill(-1, 0, -1, 15, 0, 9, "stone_bricks"), s.base(0, 0, 6, 6)
    s.walls(0, 0, 6, 6, 1, 4, wall="framed_ochre_plaster")
    s.door(3, 6, double=False), s.window(1, 2, 6, kind="diamond"), s.window(4, 5, 6, kind="diamond"), s.window(2, 4, 0, "N", "diamond"), s.window(2, 4, 0, "W", "diamond")
    s.roof(0, 0, 6, 6, 5, wall="framed_ochre_plaster"), s.steps(3, 3, 8), s.arm(1, 4, 7), s.arm(5, 4, 7)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 3 1 1;murim_wardrobe 5 1 1;brick_stove 5 1 5 W;murim_counter 5 1 4 W;bowls 5 2 4 W;murim_low_table 2 1 4;teapot 2 2 4;blue_cushion 1 1 4 E;blue_cushion 3 1 4 W"), s.lamp(3, 4, 3)
    for x in (9, 14):
        for z in (0, 6):
            s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
    s.fill(9, 4, 0, 14, 4, 0, "murim_beam", axis="x"), s.fill(9, 4, 6, 14, 4, 6, "murim_beam", axis="x"), s.fill(9, 4, 1, 9, 4, 5, "murim_beam", axis="z"), s.fill(14, 4, 1, 14, 4, 5, "murim_beam", axis="z")
    s.roof(9, 0, 14, 6, 5, wall="framed_ochre_plaster", over=(1, 1))
    s.fill(10, 1, 0, 13, 3, 0, "stone_bricks"), s.fill(11, 1, 1, 13, 3, 1, "bricks"), s.put(12, 1, 1, "blast_furnace", facing="south", lit=True), s.put(12, 2, 1, "iron_bars", east=True, west=True)
    s.items("great_bellows 10 1 1 S;smith_rack 11 2 1 S;sword_rack 9 1 3 E;minecraft:coal_block 14 1 2;minecraft:raw_iron_block 14 1 1;minecraft:barrel 9 1 1;minecraft:smithing_table 14 1 4;stone_lantern 8 1 8;stone_lantern 15 1 8")
    s.put(11, 1, 4, "anvil", facing="east"), s.put(13, 1, 5, "grindstone", face="floor", facing="west"), s.put(13, 1, 3, "water_cauldron", level=3), s.lamp(12, 4, 3), s.lamp(10, 4, 4)
    s.fill(11, 1, 1, 11, 1, 1, "bricks"), s.put(12, 3, 7, "forge_sign", facing="south", hanging=True), s.put(12, 4, 7, "murim_beam", axis="z"), s.mark(12, 1, 4, "villager")


def herbalist_wide(s):
    """The stall between two fields."""
    s.fill(0, 0, 0, 14, 0, 9, "grass_block"), s.fill(5, 0, 1, 9, 0, 9, "dirt_path")
    for x0 in (1, 11):
        s.fill(x0, 0, 1, x0 + 2, 0, 7, "farmland", moisture=7), s.fill(x0 + 1, 0, 1, x0 + 1, 0, 7, "water")
        for x, herb in ((x0, "ginseng"), (x0 + 2, "spirit_dew_grass" if x0 == 1 else "millennial_ginger")):
            for z in range(1, 8):
                if s.r.random() < .7:
                    s.put(x, 1, z, "ctdmod:" + herb, age=s.r.randint(1, 2))
    for x in range(0, 15):
        for z in (0, 9):
            s.put(x, 1, z, "murim_fence")
    for z in range(0, 10):
        s.put(0, 1, z, "murim_fence"), s.put(14, 1, z, "murim_fence")
    s.put(7, 1, 9, "murim_fence_gate", facing="south")
    for x in (5, 9):
        for z in (1, 5):
            s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
    s.fill(5, 4, 1, 9, 4, 1, "murim_beam", axis="x"), s.fill(5, 4, 5, 9, 4, 5, "murim_beam", axis="x"), s.roof(5, 1, 9, 5, 5, over=(1, 1))
    s.items("drying_rack 6 1 1 S;herb_rack 7 1 1 S;drying_rack 8 1 1 S;rice_sacks 5 1 3 E;floor_mattress 9 1 3 S;stone_lantern 5 1 8;stone_lantern 9 1 8;minecraft:composter 9 1 7"), s.lamp(7, 3, 4)
    s.b[7, 1, 4] = ("ctdmod:herb_stall", {"facing": "south", "season": "spring"}, {"id": "ctdmod:herb_stall", "Claim": 1})
    s.mark(8, 1, 4, "villager")


def pagoda(s):
    """A small tower of two roofs."""
    s.fill(-1, 0, -1, 11, 0, 12, "murim_paving"), s.fill(1, 1, 0, 9, 1, 8, "stone_bricks"), s.fill(2, 1, 1, 8, 1, 7, "red_lacquer_planks"), s.steps(4, 6, 9, y=1)
    s.walls(2, 1, 8, 7, 2, 5, "red_lacquer", every=9, beam="painted_beam"), s.fill(4, 2, 7, 6, 4, 7, None), s.window(3, 5, 2, "W", "court", 3, 4), s.window(3, 5, 8, "E", "court", 3, 4)
    s.roof(2, 1, 8, 7, 6, side=2, hip=9, wood="red_lacquer", great=True), s.tile()
    s.walls(4, 3, 6, 5, 7, 11, "red_lacquer", every=9, beam="painted_beam"), s.window(5, 5, 5, "S", "court", 9, 10), s.window(5, 5, 3, "N", "court", 9, 10), s.window(4, 4, 4, "W", "court", 9, 10), s.window(4, 4, 6, "E", "court", 9, 10), s.put(5, 10, 4, "lantern", hanging=False), s.put(5, 9, 4, "red_lacquer_planks")
    s.roof(4, 3, 6, 5, 12, side=2, hip=9, wood="red_lacquer", great=True)
    s.items("arhat_statue 5 2 2 S;red_lacquer_counter 4 2 2;red_lacquer_counter 6 2 2;fruit_offering 4 3 2;lotus_vase 6 3 2;incense_burner 5 1 11;prayer_cushion 4 2 5 N;prayer_cushion 6 2 5 N;stone_lantern 2 1 10;stone_lantern 8 1 10;stone_lantern -1 1 -1;stone_lantern 11 1 -1")
    s.lamp(5, 5, 5), s.arm(3, 5, 8, wood="red_lacquer"), s.arm(7, 5, 8, wood="red_lacquer")
    s.fill(-1, 0, 9, 1, 0, 11, "grass_block"), s.tree(0, 1, 10, "cherry", 4, 2), s.lamp(1, 3, 10)


def paddy(s, crops=("wheat",), wide=2, deep=2):
    """Rice in steps of water, between low banks."""
    X, Z = 7 * wide, 5 * deep
    s.fill(0, 0, 0, X, 0, Z, "grass_block")
    for x0 in range(1, X, 7):
        for z0 in range(1, Z, 5):
            s.fill(x0, 0, z0, x0 + 5, 0, z0 + 3, "farmland", moisture=7), s.fill(x0, 0, z0 + 1, x0 + 5, 0, z0 + 1, "water")
            crop = s.r.choice(crops)
            for x in range(x0, x0 + 6):
                for z in range(z0, z0 + 4):
                    if s.b[x, 0, z][0].endswith("farmland"):
                        s.put(x, 1, z, crop, age=s.r.choice([1, 2, 3] if crop == "beetroots" else [5, 6, 7]))
    for x in range(7, X, 7):
        s.fill(x, 0, 0, x, 0, Z, "dirt_path")
    for z in range(5, Z, 5):
        s.fill(0, 0, z, X, 0, z, "dirt_path")
    s.items(f"stone_lantern 0 1 0;minecraft:hay_block {X} 1 0;minecraft:composter {X} 1 {Z};stone_lantern {X} 1 {Z - 1}")


def tea(wide, rows):
    def draw(s):
        """Rows of tea on small steps."""
        s.fill(0, 0, 0, wide, 0, 2 * rows, "grass_block")
        for z in range(1, 2 * rows, 2):
            for x in range(1, wide):
                if x != wide // 2:
                    s.put(x, 1, z, "flowering_azalea_leaves" if s.r.random() < .15 else "azalea_leaves", persistent=True)
        s.fill(wide // 2, 0, 0, wide // 2, 0, 2 * rows, "dirt_path"), s.items(f"rice_sacks 0 1 0;stone_lantern {wide} 1 {2 * rows}")
    return draw


def tree(kind, h, r):
    return lambda s: s.tree(0, 1, 0, kind, h, r)


# Three of each
SHOPS = {
    "inn": inn, "inn_timber": mirrored(inn, TIMBER), "inn_court": inn_court,
    "apothecary": apothecary, "apothecary_timber": mirrored(lambda s: apothecary(s, "ochre"), OCHRE), "apothecary_house": apothecary_house,
    "smithy": smithy, "smithy_white": mirrored(smithy, {"framed_ochre_plaster": "framed_white_plaster", "diamond_lattice": "square_lattice"}), "smithy_yard": smithy_yard,
    "herbalist": herbalist, "herbalist_left": mirrored(herbalist), "herbalist_wide": herbalist_wide,
    "temple": temple, "temple_gold": mirrored(lambda s: temple(s, "ctdmod:golden_maple_leaves", "dark_oak_wood")), "pagoda": pagoda,
    "well": well, "well_wood": lambda s: well(s, "murim"), "well_tree": lambda s: well(s, "murim", "cherry"),
    "dojo": dojo, "dojo_pine": mirrored(lambda s: dojo(s, "pine", "zen_gravel")), "dojo_stage": lambda s: dojo(s, "oak", "stage"),
    "paddy": paddy, "paddy_long": lambda s: paddy(s, wide=3, deep=1), "vegetables": lambda s: paddy(s, ("carrots", "potatoes", "beetroots"), 2, 2),
    "tea": tea(12, 4), "tea_long": tea(16, 3), "tea_square": tea(10, 5),
    "stall_food": stall("red", "steamer_baskets 1 1 2;bowls 2 1 2;steamer_baskets 3 1 2;brick_stove 1 0 0 S;rice_sacks 3 0 0"),
    "stall_cloth": stall("blue", "jewel_stand 2 1 2;books 1 1 2;abacus 3 1 2;fabric_rolls 1 0 0;fabric_rolls 3 0 0"),
    "stall_tea": stall("ochre", "teapot 1 1 2;wine_cups 2 1 2;merchant_scale 3 1 2;wine_jar 1 0 0;wine_jar 3 0 0;wine_jar 3 1 0"),
    "tree_cherry": tree("cherry", 5, 3), "tree_cherry_small": tree("cherry", 4, 2), "tree_oak": tree("oak", 5, 3), "tree_pine": tree("pine", 6, 2)}
