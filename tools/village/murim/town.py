"""What the middle village has more than the small one: a tall inn, a market, tea and noodles, the escort, houses of the street, a gate."""
from kit import mirrored
from shops import TIMBER


def climb(s, x, z, dx, low, high):
    """Stairs along x between two floors."""
    for k in range(1, high-low+1):
        a = x+dx*(k-1);s.put(a, low+k, z, "spruce_stairs", facing="east" if dx>0 else "west")
        if 1<k<high-low: s.put(a, high, z, None)
        if 1<k: s.put(a, low+k-1, z, "spruce_planks")


def eaves(s, x0, x1, z, y):
    """A small roof over the street, between two floors."""
    for x in range(x0, x1+1): s.put(x, y, z, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, y-1, z+1, "gray_roof_eave", facing="north", half="top")


def inn_tall(s):
    """The hall below, rooms above it, and a room for feasts under the roof."""
    R="red_lacquer"
    s.base(0, 0, 18, 10), s.base(0, 9, 18, 12)
    s.walls(0, 0, 18, 8, 1, 4, R, every=6, beam="painted_beam")
    s.fill(0, 5, 0, 18, 5, 10, "murim_planks")
    s.door(8, 8), s.put(10, 1, 8, "white_plaster"), s.window(10, 11, 8, kind="diamond"), s.put(7, 2, 8, "diamond_lattice"), s.put(7, 3, 8, "diamond_lattice")
    for a in (1, 13): s.window(a, a+4, 8, kind="diamond")
    for a in (1, 7, 13): s.window(a+1, a+3, 0, "N", "diamond")
    s.window(2, 3, 0, "W", "diamond"), s.window(5, 6, 0, "W", "diamond"), s.window(2, 3, 18, "E", "diamond"), s.window(5, 6, 18, "E", "diamond")
    posts = (0, 6, 12, 18)
    for x in posts:
        for y in (1, 6): s.fill(x, y, 10, x, y+2, 10, R+"_pillar", axis="y"), s.put(x, y+3, 9, R+"_beam", axis="z")
    s.fill(0, 4, 10, 18, 4, 10, "painted_beam", axis="x"), s.fill(0, 9, 10, 18, 9, 10, "painted_beam", axis="x")
    s.walls(0, 0, 18, 8, 6, 9, R, every=6, beam="painted_beam")
    for a in (3, 8, 15): s.door(a, 8, double=False, y=6)
    for a, b in ((1, 2), (4, 5), (10, 11), (13, 14), (16, 17)): s.window(a, b, 8, kind="court", y0=7, y1=8)
    for a in (1, 7, 13): s.window(a+1, a+3, 0, "N", y0=7, y1=8)
    for w, e in ((0, "W"), (18, "E")):s.window(2, 3, w, e, y0=7, y1=8), s.window(5, 6, w, e, y0=7, y1=8)
    for x in range(19):
        if x not in posts: s.put(x, 6, 10, R+"_balustrade")
    s.put(0, 6, 9, R+"_balustrade"), s.put(18, 6, 9, R+"_balustrade")
    eaves(s, -1, 19, 11, 5)
    s.roof(0, 0, 18, 8, 10, over=(2, 4), side=2, hip=9, wood=R, great=True), s.tile()
    s.fill(1, 11, 1, 17, 18, 7, None), s.fill(1, 10, 1, 17, 10, 7, "murim_planks")
    s.walls(1, 1, 17, 7, 11, 15, R, every=4, beam="painted_beam")
    for a in (2, 6, 10, 14): s.window(a, a+2, 7, kind="court", y0=13, y1=14), s.window(a, a+2, 1, "N", "court", 13, 14)
    s.window(3, 5, 1, "W", "court", 13, 14), s.window(3, 5, 17, "E", "court", 13, 14)
    s.roof(1, 1, 17, 7, 16, side=2, hip=3, wood=R, great=True)
    s.steps(7, 10, 13), s.fill(-1, 0, 12, 19, 0, 12, "stone_bricks")
    # rooms of the first floor
    s.fill(1, 6, 4, 17, 9, 4, "white_plaster")
    for x in (6, 12): s.fill(x, 6, 5, x, 9, 7, "white_plaster")
    for a in (3, 8, 15): s.door(a, 4, double=False, y=6)
    climb(s, 11, 1, 1, 0, 5), climb(s, 9, 2, -1, 5, 10)
    for x in range(11, 15): s.put(x, 6, 2, R+"_balustrade")
    for x in range(6, 9): s.put(x, 11, 3, R+"_balustrade")
    s.items("""red_lacquer_counter 2 1 3 S;red_lacquer_counter 3 1 3 S;red_lacquer_counter 4 1 3 S;red_lacquer_counter 5 1 3 S;red_lacquer_counter 6 1 3 S;abacus 3 2 3 S;wine_cups 5 2 3 S;books 2 2 3 S
        wine_jar 1 1 1;wine_jar 2 1 1;wine_jar 1 2 1;wine_jar 3 1 1;red_lacquer_key_rack 4 2 1;red_lacquer_key_rack 5 2 1;red_lacquer_display_case 6 1 1 S;red_lacquer_display_case 5 1 1 S
        brick_stove 8 1 1;brick_stove 9 1 1;hanging_food 8 4 1;hanging_food 9 4 1;rice_sacks 17 1 1 W;wine_jar 17 1 2
        red_lacquer_low_table 2 1 6;bowls 2 2 6;red_cushion 1 1 6 E;red_cushion 3 1 6 W;red_cushion 2 1 5 S;red_cushion 2 1 7 N
        red_lacquer_low_table 5 1 6;teapot 5 2 6;red_cushion 4 1 6 E;red_cushion 6 1 6 W
        red_lacquer_low_table 13 1 5;steamer_baskets 13 2 5;red_lacquer_low_table 14 1 5;wine_cups 14 2 5;red_cushion 12 1 5 E;red_cushion 15 1 5 W;red_cushion 13 1 6 N;red_cushion 14 1 6 N;red_cushion 13 1 4 S;red_cushion 14 1 4 S
        pipa 17 1 7 W;red_lacquer_stool 17 1 6 W;folding_screen 17 1 4 W;red_lacquer_bench 2 1 10 S;red_lacquer_bench 4 1 10 S;red_lacquer_bench 14 1 10 S;red_lacquer_bench 16 1 10 S;wine_jar 1 1 10;wine_jar 17 1 10
        floor_mattress 1 6 6 E;red_lacquer_low_table 4 6 7;teapot 4 7 7;red_lacquer_trunk 1 6 5 E;red_lacquer_wardrobe 5 6 5 S;floor_mattress 11 6 6 S;red_lacquer_low_table 10 6 7 N;books 10 7 7;red_lacquer_trunk 7 6 5 E;red_lacquer_wash_stand 7 6 7 E
        red_lacquer_canopy_bed 17 6 6 S;red_lacquer_wardrobe 13 6 5 S;red_lacquer_dresser 13 6 7 E;red_lacquer_mirror 13 7 7 E
        red_lacquer_low_table 11 11 4;red_lacquer_low_table 12 11 4;red_lacquer_low_table 13 11 4;steamer_baskets 11 12 4;bowls 12 12 4;wine_cups 13 12 4
        red_cushion 10 11 4 E;red_cushion 14 11 4 W;red_cushion 11 11 5 N;red_cushion 12 11 5 N;red_cushion 13 11 5 N;red_cushion 11 11 3 S;red_cushion 12 11 3 S;red_cushion 13 11 3 S
        guqin_table 16 11 4 W;folding_screen 16 11 6 W;floor_lamp 16 11 2;dance_drum 2 11 6 E;wine_jar 2 11 5 E;red_lacquer_low_table 4 11 6;teapot 4 12 6;red_cushion 3 11 6 E;red_cushion 5 11 6 W""")
    for x, y, z in ((3, 4, 5), (9, 4, 5), (14, 4, 3), (6, 4, 2), (3, 9, 6), (9, 9, 6), (15, 9, 6), (3, 9, 2), (10, 9, 3), (16, 9, 2), (5, 15, 4), (12, 15, 4)): s.lamp(x, y, z)
    for x in (3, 9, 15): s.lamp(x, 3, 10), s.lamp(x, 8, 10)
    s.mark(4, 1, 5, "villager"), s.mark(9, 6, 6, "villager"), s.mark(8, 11, 5, "villager")
    s.put(9, 4, 11, "inn_sign", facing="south", hanging=False), s.put(6, 3, 11, "inn_sign", facing="south", hanging=True), s.put(12, 3, 11, "inn_sign", facing="south", hanging=True)


def booth(s, x, z, goods, side=1):
    """A counter and what is sold on it; side 1: it looks to the street."""
    f="S" if side>0 else "N"
    for i, g in enumerate(goods): s.item(f"murim_counter {x+i} 1 {z} {f}"), s.item(f"{g} {x+i} 2 {z} {f}")


def market_hall(s):
    """A great roof on posts: four stalls below it, one walks through."""
    s.loot="market"
    s.fill(-1, 0, -1, 17, 0, 11, "murim_paving")
    for x in (0, 4, 8, 12, 16):
        for z in (0, 5, 10):
            if z!=5 or x in (4, 8, 12): s.put(x, 0, z, "stone_bricks"), s.fill(x, 1, z, x, 4, z, "red_lacquer_pillar", axis="y")
    for z in (0, 10): s.fill(0, 5, z, 16, 5, z, "painted_beam", axis="x")
    for x in (0, 16): s.fill(x, 5, 1, x, 5, 9, "painted_beam", axis="z")
    s.fill(1, 5, 5, 15, 5, 5, "red_lacquer_beam", axis="x")
    s.roof(0, 0, 16, 10, 6, side=2, hip=3, wood="red_lacquer")
    for x, z, g, k in ((1, 2, ("steamer_baskets", "bowls", "steamer_baskets"), 1), (9, 2, ("fabric_rolls", "jewel_stand", "fabric_rolls"), 1), (5, 8, ("teapot", "wine_cups", "merchant_scale"), 1), (13, 8, ("abacus", "books", "jewel_stand"), 1)):booth(s, x, z, g, k)
    s.items("brick_stove 1 1 1;hanging_food 2 1 1;rice_sacks 3 1 1;rice_sacks 9 1 1;fabric_rolls 10 1 1;fabric_rolls 11 1 1;wine_jar 5 1 6;wine_jar 6 1 6;wine_jar 5 2 6;scroll_rack 13 1 6;scroll_rack 14 1 6;barrel 15 1 6;rice_sacks 1 1 9 E;rice_sacks 1 1 8 E;barrel 2 1 9;composter 15 1 1;hay_block 14 1 1;red_parasol 9 1 9;murim_bench 7 1 10 S;stone_lantern -1 1 11;stone_lantern 17 1 11")
    s.item("barrel 2 1 1")
    for x in (2, 6, 10, 14): s.lamp(x, 4, 5), s.lamp(x, 4, 10), s.lamp(x, 4, 0)
    s.mark(2, 1, 3, "villager"), s.mark(11, 1, 3, "villager")


def market_row(s):
    """Five booths under one long roof, their cloths over the street."""
    s.loot="market"
    s.fill(-1, 0, -1, 21, 0, 7, "murim_paving")
    for x in (0, 4, 8, 12, 16, 20):
        for z in (0, 4): s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
        s.fill(x, 4, 1, x, 4, 3, "murim_beam", axis="z")
        if 0<x<20: s.fill(x, 1, 1, x, 3, 2, "framed_white_plaster")
    for z in (0, 4): s.fill(0, 4, z, 20, 4, z, "murim_beam", axis="x")
    for x in range(1, 20):
        if x%4: s.fill(x, 1, 0, x, 3, 0, "framed_white_plaster")
    for x in (0, 20): s.fill(x, 1, 1, x, 3, 2, "framed_white_plaster")
    s.roof(0, 0, 20, 4, 5)
    G = ((("steamer_baskets", "bowls", "steamer_baskets"), "red", "brick_stove"), (("teapot", "wine_cups", "teapot"), "green", "wine_jar"), (("jewel_stand", "abacus", "jewel_stand"), "blue", "fabric_rolls"), (("bowls", "merchant_scale", "bowls"), "ochre", "rice_sacks"), (("books", "pipa", "books"), "red", "scroll_rack"))
    for i, (g, c, b) in enumerate(G):
        x = 4*i+1
        for k, q in enumerate(g):
            s.item(f"murim_counter {x+k} 1 4 S")
            if q!="pipa":s.item(f"{q} {x+k} 2 4 S")
            if k!=1: s.item(f"{b} {x+k} 1 1 S")
        for a in range(x, x+3): s.put(a, 3, 5, c+"_awning", facing="north", half="top"), s.put(a, 3, 6, c+"_awning", facing="north", half="bottom")
        s.lamp(x+1, 3, 2)
        s.fill(x+3, 1, 3, x+3, 3, 3, None) if i<4 else None
    s.fill(20, 1, 3, 20, 3, 3, None), s.fill(0, 1, 3, 0, 3, 3, None)
    for x in (0, 8, 12, 20): s.arm(x, 4, 5)
    for x in (4, 10, 16): s.arm(x, 4, -1, 'N')
    s.items("rice_sacks 21 1 6 W;barrel 21 1 5;stone_lantern -1 1 7"), s.mark(6, 1, 3, "villager"), s.mark(14, 1, 3, "villager")


def noodles(s):
    """The kitchen behind, and tables on the terrace under a cloth."""
    s.fill(-1, 0, -1, 11, 0, 11, "murim_paving"), s.base(0, 0, 10, 4)
    s.walls(0, 0, 10, 4, 1, 4, every=5, wall="framed_ochre_plaster")
    s.fill(1, 1, 4, 4, 3, 4, None), s.fill(6, 1, 4, 7, 3, 4, None), s.door(8, 4, double=False), s.put(9, 1, 4, "framed_ochre_plaster")
    s.window(2, 3, 0, "N", "diamond"), s.window(7, 8, 0, "N", "diamond"), s.window(2, 2, 10, "E", "diamond")
    s.roof(0, 0, 10, 4, 5, wall="framed_ochre_plaster")
    s.items("""brick_stove 1 1 1;brick_stove 2 1 1;brick_stove 3 1 1;hanging_food 1 4 2;hanging_food 3 4 2;rice_sacks 6 1 1 S;rice_sacks 7 1 1 S;wine_jar 5 1 1;murim_counter 1 1 4;murim_counter 2 1 4;murim_counter 3 1 4;murim_counter 4 1 4;murim_counter 6 1 4;murim_counter 7 1 4
        bowls 1 2 4;steamer_baskets 2 2 4;steamer_baskets 4 2 4;bowls 6 2 4;wine_cups 7 2 4;floor_mattress 9 1 2 S;cooking_pot 4 1 1""")
    for x in (0, 5, 10): s.fill(x, 1, 10, x, 3, 10, "murim_pillar", axis="y")
    s.fill(0, 4, 10, 10, 4, 10, "murim_beam", axis="x")
    for x in (0, 5, 10):
        s.fill(x, 4, 7, x, 4, 9, "murim_beam", axis="z")
    for x in range(1, 10):
        if x!=5: s.fill(x, 4, 7, x, 4, 9, ("red" if x<5 else "ochre")+"_canvas")
    s.items("""murim_low_table 2 1 8;bowls 2 2 8;blue_cushion 1 1 8 E;blue_cushion 3 1 8 W;blue_cushion 2 1 7 S;blue_cushion 2 1 9 N;murim_low_table 7 1 8;steamer_baskets 7 2 8;murim_low_table 8 1 8;bowls 8 2 8;blue_cushion 6 1 8 E;blue_cushion 9 1 8 W;blue_cushion 7 1 9 N;blue_cushion 8 1 9 N;blue_cushion 7 1 7 S
        stone_lantern 11 1 11;wine_jar -1 1 6;wine_jar -1 1 7;rice_sacks 11 1 6 W;murim_bench 3 1 10 S""")
    s.lamp(3, 4, 3), s.lamp(7, 4, 3), s.lamp(2, 3, 10), s.lamp(8, 3, 10), s.lamp(5, 3, 8), s.mark(5, 1, 2, "villager")


def noodles_bar(s):
    """All sides open: one eats at the counter, around the cook."""
    s.fill(-1, 0, -1, 11, 0, 9, "murim_paving")
    for x in (0, 5, 10):
        for z in (0, 8): s.fill(x, 1, z, x, 3, z, "red_lacquer_pillar", axis="y")
    for z in (0, 8): s.fill(0, 4, z, 10, 4, z, "red_lacquer_beam", axis="x")
    for x in (0, 10): s.fill(x, 4, 1, x, 4, 7, "red_lacquer_beam", axis="z")
    s.roof(0, 0, 10, 8, 5, hip=3, side=2, wood="red_lacquer")
    for x in range(3, 8): s.item(f"red_lacquer_counter {x} 1 5 S")
    for z in (3, 4): s.item(f"red_lacquer_counter 3 1 {z} W"), s.item(f"red_lacquer_counter 7 1 {z} E")
    s.items("""brick_stove 4 1 2;brick_stove 5 1 2;brick_stove 6 1 2;hanging_food 4 4 3;hanging_food 6 4 3;bowls 3 2 5;steamer_baskets 4 2 5;bowls 5 2 5;steamer_baskets 6 2 5;wine_cups 7 2 5;bowls 3 2 3;bowls 7 2 3;teapot 7 2 4
        red_lacquer_stool 3 1 6 N;red_lacquer_stool 4 1 6 N;red_lacquer_stool 5 1 6 N;red_lacquer_stool 6 1 6 N;red_lacquer_stool 7 1 6 N;red_lacquer_stool 2 1 3 E;red_lacquer_stool 2 1 4 E;red_lacquer_stool 8 1 3 W;red_lacquer_stool 8 1 4 W
        rice_sacks 1 1 1;wine_jar 2 1 1;wine_jar 9 1 1;wine_jar 8 1 1;wine_jar 9 2 1;stone_lantern -1 1 9;stone_lantern 11 1 9;red_parasol 11 1 7""")
    for x in (2, 5, 8): s.lamp(x, 3, 8)
    s.lamp(5, 4, 4), s.lamp(1, 4, 4), s.lamp(9, 4, 4), s.lamp(3, 3, 0), s.lamp(7, 3, 0), s.mark(5, 1, 4, "villager")
    for x in range(1, 10):
        if x!=5: s.put(x, 3, 9, "red_awning", facing="north", half="top")


def tea_house(s):
    """Open below, a balcony above to watch the street."""
    s.base(0, 0, 12, 10)
    s.walls(0, 0, 12, 8, 1, 4, every=4, beam="painted_beam")
    s.fill(1, 1, 8, 3, 3, 8, None), s.fill(5, 1, 8, 7, 3, 8, None), s.fill(9, 1, 8, 11, 3, 8, None)
    for x in (1, 2, 3, 9, 10, 11): s.put(x, 1, 8, "murim_balustrade")
    s.window(1, 3, 0, "N", "court"), s.window(9, 11, 0, "N", "court"), s.window(1, 3, 0, "W", "court"), s.window(5, 7, 0, "W", "court"), s.window(1, 3, 12, "E", "court"), s.window(5, 7, 12, "E", "court")
    s.fill(0, 5, 0, 12, 5, 10, "murim_planks"), eaves(s, -1, 13, 11, 5)
    for x in (0, 4, 8, 12): s.fill(x, 1, 10, x, 3, 10, "murim_pillar", axis="y"), s.put(x, 4, 9, "murim_beam", axis="z"), s.fill(x, 6, 10, x, 8, 10, "murim_pillar", axis="y"), s.put(x, 9, 9, "murim_beam", axis="z")
    s.fill(0, 4, 10, 12, 4, 10, "painted_beam", axis="x"), s.fill(0, 9, 10, 12, 9, 10, "painted_beam", axis="x")
    for x in range(1, 12):
        if x%4: s.put(x, 6, 10, "murim_balustrade")
    s.put(0, 6, 9, "murim_balustrade"), s.put(12, 6, 9, "murim_balustrade")
    s.walls(0, 0, 12, 8, 6, 9, every=4, beam="painted_beam")
    s.fill(5, 6, 8, 7, 8, 8, None), s.window(1, 3, 8, kind="court", y0=7, y1=8), s.window(9, 11, 8, kind="court", y0=7, y1=8)
    for a in (1, 9): s.window(a, a+2, 0, "N", "court", 7, 8)
    for a in (1, 5): s.window(a, a+2, 0, "W", "court", 7, 8), s.window(a, a+2, 12, "E", "court", 7, 8)
    s.roof(0, 0, 12, 8, 10, over=(2, 4), side=2, hip=3, great=True)
    s.steps(5, 7, 12), climb(s, 4, 1, 1, 0, 5)
    for x in range(4, 8): s.put(x, 6, 2, "murim_balustrade")
    s.items("""murim_counter 1 1 3 S;murim_counter 2 1 3 S;murim_counter 3 1 3 S;teapot 1 2 3;teapot 3 2 3;merchant_scale 2 2 3;murim_display_case 1 1 1;murim_display_case 2 1 1;brick_stove 3 1 1;rice_sacks 11 1 1 W
        tea_table 2 1 6;blue_cushion 1 1 6 E;blue_cushion 3 1 6 W;blue_cushion 2 1 5 S;tea_table 10 1 6;blue_cushion 9 1 6 E;blue_cushion 11 1 6 W;blue_cushion 10 1 5 S;tea_table 10 1 3;blue_cushion 9 1 3 E;blue_cushion 11 1 3 W
        guqin_table 10 6 2 S;red_cushion 10 6 1 S;folding_screen 11 6 4 W;tea_table 2 6 4;blue_cushion 1 6 4 E;blue_cushion 3 6 4 W;blue_cushion 2 6 3 S;tea_table 2 6 7;blue_cushion 1 6 7 E;blue_cushion 3 6 7 W;tea_table 10 6 7;blue_cushion 9 6 7 E;blue_cushion 11 6 7 W
        floor_mattress 1 6 1 E;go_board 6 6 5;blue_cushion 5 6 5 E;blue_cushion 7 6 5 W;penjing 1 6 9 S;penjing 11 6 9 S;ink_scroll 3 7 1 S;murim_bench 2 1 10 S;murim_bench 10 1 10 S;penjing 1 1 10;penjing 11 1 10""")
    for x, y, z in ((2, 4, 5), (6, 4, 5), (10, 4, 5), (10, 4, 2), (2, 4, 2), (2, 9, 5), (6, 9, 5), (10, 9, 5), (2, 9, 2), (10, 9, 2)): s.lamp(x, y, z)
    for x in (2, 6, 10): s.lamp(x, 8, 10)
    s.lamp(2, 3, 10), s.lamp(10, 3, 10), s.put(6, 4, 11, "tea_sign", facing="south", hanging=False), s.put(4, 3, 11, "tea_sign", facing="south", hanging=True)
    s.mark(2, 1, 2, "villager"), s.mark(8, 6, 4, "villager")


def tea_garden(s):
    """A low house at the end of a garden, where one drinks outside."""
    s.fill(-1, 0, -1, 17, 0, 16, "grass_block"), s.base(0, 0, 16, 6)
    s.walls(0, 0, 16, 6, 1, 4, every=4, wall="white_plaster")
    s.fill(5, 1, 6, 7, 3, 6, None), s.fill(9, 1, 6, 11, 3, 6, None), s.door(2, 6, double=False), s.window(13, 15, 6, kind="court")
    for a in (1, 5, 9, 13): s.window(a, a+2, 0, "N", "court")
    s.window(2, 4, 0, "W", "court"), s.window(2, 4, 16, "E", "court"), s.fill(4, 1, 1, 4, 4, 5, "framed_white_plaster"), s.fill(4, 1, 3, 4, 2, 3, None)
    s.roof(0, 0, 16, 6, 5, side=2, hip=3), s.steps(5, 11, 8), s.steps(2, 2, 8)
    for x in (4, 8, 12): s.put(x, 4, 7, "murim_bracket", facing="south")
    s.arm(3, 4, 7), s.arm(6, 4, 7), s.arm(10, 4, 7), s.arm(14, 4, 7), s.put(8, 3, 7, "tea_sign", facing="south", hanging=False)
    s.low_wall([(17, -1), (17, 16), (-1, 16), (-1, -1), (17, -1)]), s.gate(6, 10, 16), s.fill(7, 0, 8, 9, 0, 16, "murim_paving"), s.put(6, 3, 17, "tea_sign", facing="south", hanging=True)
    s.fill(0, 0, 9, 5, 0, 15, "zen_gravel", pattern="straight", facing="north"), s.fill(11, 0, 12, 15, 0, 14, "stone_bricks"), s.fill(12, 0, 13, 14, 0, 13, "water"), s.put(12, 1, 13, "lily_pad"), s.fill(12, -1, 13, 14, -1, 13, "stone_bricks")
    s.tree(1, 1, 14, "cherry", 4, 2), s.put(1, 0, 14, "grass_block")
    s.items("""tea_table 3 1 11;red_cushion 2 1 11 E;red_cushion 4 1 11 W;red_parasol 5 1 10;tea_table 13 1 10;blue_cushion 12 1 10 E;blue_cushion 14 1 10 W;paper_parasol 15 1 9;stone_lantern 5 1 15;stone_lantern 11 1 15;stone_lantern 16 1 8;flowering_azalea 16 1 12;azalea 0 1 9;flowering_azalea 16 1 15
        murim_counter 13 1 3 S;murim_counter 14 1 3 S;murim_counter 15 1 3 S;teapot 13 2 3;merchant_scale 15 2 3;murim_display_case 13 1 1;murim_display_case 14 1 1;brick_stove 15 1 1;tea_table 6 1 3;blue_cushion 5 1 3 E;blue_cushion 7 1 3 W;tea_table 10 1 3;blue_cushion 9 1 3 E;blue_cushion 11 1 3 W;guqin_table 8 1 1 S;ink_scroll 9 2 1 S
        floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_wardrobe 3 1 1;murim_trunk 1 1 5 E""")
    s.lamp(2, 4, 3), s.lamp(7, 4, 3), s.lamp(11, 4, 3), s.lamp(14, 4, 2), s.mark(12, 1, 4, "villager"), s.mark(3, 1, 3, "villager")


def escort(s):
    """The office across a yard, the stable on its side, crates that wait for the road."""
    s.fill(-1, 0, -1, 23, 0, 18, "murim_paving"), s.fill(8, 0, 9, 20, 0, 17, "dirt_path")
    s.base(0, 0, 14, 8)
    s.walls(0, 0, 14, 8, 1, 4, every=5, wall="framed_white_plaster", beam="painted_beam")
    s.door(7, 8), s.window(1, 4, 8, kind="diamond"), s.window(11, 12, 8, kind="diamond"), s.window(1, 4, 0, "N", "diamond"), s.window(6, 9, 0, "N", "diamond"), s.window(2, 4, 0, "W", "diamond"), s.window(2, 4, 14, "E", "diamond")
    s.fill(10, 1, 1, 10, 4, 7, "framed_white_plaster"), s.fill(10, 1, 5, 10, 2, 5, None)
    s.roof(0, 0, 14, 8, 5, wall="framed_white_plaster", side=2, hip=3), s.steps(7, 8, 10), s.arm(5, 4, 9), s.arm(10, 4, 9), s.put(7, 4, 9, "escort_sign", facing="south", hanging=False)
    # stable
    for z in (1, 5, 9, 13): s.fill(22, 1, z, 22, 3, z, "murim_pillar", axis="y"), s.fill(17, 1, z, 17, 3, z, "murim_pillar", axis="y"), s.fill(18, 4, z, 21, 4, z, "murim_beam", axis="x")
    for z in range(1, 14):
        s.put(17, 4, z, "murim_beam", axis="z"), s.put(22, 4, z, "murim_beam", axis="z"), s.fill(18, 0, z, 21, 0, z, "coarse_dirt")
        if (z-1)%4:
            s.fill(22, 1, z, 22, 3, z, "murim_planks")
            s.put(17, 1, z, "murim_fence") if z%4 !=3 else s.put(17, 1, z, "murim_fence_gate", facing="west")
    for z in (1, 13): s.fill(18, 1, z, 21, 3, z, "murim_planks")
    for z in (5, 9): s.fill(18, 1, z, 21, 1, z, "murim_fence")
    s.roof(17, 1, 22, 13, 5, "z", over=(1, 2), wall="murim_planks")
    s.items("hay_block 21 1 2;hay_block 21 1 6;hay_block 21 2 2;hay_block 21 1 12;hay_block 20 1 12"), s.put(21, 1, 4, "water_cauldron", level=3), s.put(21, 1, 8, "water_cauldron", level=3), s.put(21, 1, 10, "water_cauldron", level=3)
    for z in (3, 7, 11): s.lamp(19, 3, z)
    # yard
    s.low_wall([(23, -1), (23, 18), (-1, 18), (-1, -1), (23, -1)], height=2), s.gate(5, 11, 18, y=4), s.fill(6, 0, 18, 10, 0, 18, "murim_paving"), s.fill(5, 0, 10, 9, 0, 17, "murim_paving")
    s.put(8, 4, 19, "escort_sign", facing="south", hanging=False)
    s.items("""barrel 1 1 12;barrel 2 1 12;barrel 1 2 12;rice_sacks 1 1 13 E;rice_sacks 1 1 14 E;wine_jar 2 1 14;murim_trunk 1 1 16 E;murim_trunk 2 1 16 S;murim_trunk 1 2 16 E;sword_rack 3 1 10 S;wooden_dummy 13 1 12 S;stone_lantern 4 1 17;stone_lantern 12 1 17;stone_lantern 16 1 15;stone_lantern 16 1 1;stone_lantern 0 1 10
        murim_scholar_desk 5 1 3 S;books 3 1 1;scroll_rack 1 1 1;scroll_rack 2 1 1;scroll_rack 1 2 1;murim_armchair 5 1 2 S;murim_display_case 7 1 1;sword_rack 8 1 1 S;sword_rack 9 1 1 S;murim_low_table 3 1 6;teapot 3 2 6;blue_cushion 2 1 6 E;blue_cushion 4 1 6 W;murim_counter 9 1 4 W;merchant_scale 9 2 4 W;abacus 9 2 3 W;murim_counter 9 1 3 W
        floor_mattress 11 1 2 S;floor_mattress 12 1 2 S;floor_mattress 13 1 2 S;murim_wardrobe 13 1 7 W;murim_trunk 13 1 4 W""")
    s.lamp(3, 4, 4), s.lamp(8, 4, 4), s.lamp(12, 4, 4), s.mark(7, 1, 5, "villager"), s.mark(12, 1, 5, "villager")
    # the cart
    for z in (12, 15):
        for x in (11, 14): s.put(x, 1, z, "murim_fence")
    s.fill(11, 2, 12, 14, 2, 15, "spruce_slab", type="bottom"), s.items("barrel 12 3 13;rice_sacks 13 3 13;barrel 12 3 14;murim_trunk 13 3 14 S")
    s.put(13, 1, 12, None), s.put(13, 2, 12, "spruce_slab", type="bottom")


def paifang(s):
    """The gate of the village: one goes under it, nothing closes it."""
    R="red_lacquer"
    for x, h in ((0, 5), (3, 8), (13, 8), (16, 5)):
        s.fill(x, 0, -1, x, 0, 1, "stone_bricks"), s.fill(x, 1, -1, x, 1, 1, "stone_bricks"), s.fill(x, 1, 0, x, h, 0, R+"_pillar", axis="y")
        for z in (-1, 1): s.put(x, 1, z, "stone_brick_stairs", facing="north" if z>0 else "south")
    s.fill(4, 6, 0, 12, 6, 0, "painted_beam", axis="x"), s.fill(4, 7, 0, 12, 7, 0, "white_plaster"), s.fill(3, 8, 0, 13, 8, 0, "painted_beam", axis="x"), s.window(5, 6, 0, kind="court", y0=7, y1=7), s.window(10, 11, 0, kind="court", y0=7, y1=7)
    for a in (1, 14): s.fill(a, 4, 0, a+1, 4, 0, "painted_beam", axis="x")
    s.fill(0, 5, 0, 2, 5, 0, R+"_beam", axis="x"), s.fill(14, 5, 0, 16, 5, 0, R+"_beam", axis="x"), s.fill(1, 4, 0, 2, 4, 0, "painted_beam", axis="x")
    s.roof(3, 0, 13, 0, 9, over=(2, 2), side=2, wood=R, great=True, wall="red_lacquer_planks"), s.roof(0, 0, 2, 0, 6, over=(2, 2), side=1, wood=R), s.roof(14, 0, 16, 0, 6, over=(2, 2), side=1, wood=R), s.tile()
    s.fill(3, 1, 0, 3, 8, 0, R+"_pillar", axis="y"), s.fill(13, 1, 0, 13, 8, 0, R+"_pillar", axis="y")
    for x in (5, 11):
        for z in (-1, 1): s.put(x, 6, z, R+"_beam", axis="z"), s.lamp(x, 5, z)
    s.lamp(8, 5, 0)


def town(s, w, goods, wall="white_plaster", up="framed_white_plaster", wood="murim", awn=None, balcony=False, sign=None, kind="court", jut=0):
    """A narrow house of the street: work below, home above. jut: how far the upper floor goes over the street."""
    s.base(0, 0, w, 8), s.walls(0, 0, w, 8, 1, 4, wood, wall, every=9)
    s.door(1, 8, double=False), s.fill(3, 1, 8, w-1, 3, 8, None), s.window(2, 4, 0, "W", kind) if w>7 else None
    front = 8+jut
    s.fill(0, 5, 0, w, 5, max(front, 10 if balcony else 0), "murim_planks")
    s.walls(0, 0, w, front if not balcony else 6, 6, 9, wood, up, every=9)
    f = 6 if balcony else front
    if balcony:
        s.door(1, 6, double=False, y=6), s.window(3, w-1, 6, kind=kind, y0=7, y1=8)
        for x in (0, w): s.fill(x, 6, 8, x, 8, 8, wood+"_pillar", axis="y"), s.put(x, 9, 7, wood+"_beam", axis="z"), s.put(x, 6, 7, wood+"_balustrade")
        s.fill(0, 9, 8, w, 9, 8, wood+"_beam", axis="x"), s.fill(0, 5, 9, w, 5, 10, None)
        for x in range(1, w): s.put(x, 6, 8, wood+"_balustrade")
        s.roof(0, 0, w, 6, 10, wall=up, over=(2, 4), wood=wood)
    else:
        s.window(1, w-1, f, kind=kind, y0=7, y1=8), s.roof(0, 0, w, front, 10, wall=up, wood=wood)
    s.window(3, 4, 0, "W", kind, 7, 8), s.window(3, 4, w, "E", kind, 7, 8), s.window(3, 4, w, "E", kind, 2, 3)
    s.window(2, w-2, 0, "N", kind, 7, 8)
    if awn:
        for x in range(2, w+1): s.put(x, 3, 9, awn+"_awning", facing="north", half="top"), s.put(x, 3, 10, awn+"_awning", facing="north", half="bottom")
    s.steps(1, 1, 10), climb(s, 1, 1, 1, 0, 5), s.arm(0, 4, -1, 'N', wood=wood), s.arm(w, 4, -1, 'N', wood=wood)
    for x in range(1, 6): s.put(x, 6, 2, wood+"_balustrade") if x<w else None
    s.lamp(3, 4, 4), s.lamp(3, 9, 4), s.lamp(w-1, 4, 6), s.items(goods)
    if sign: s.put(0, 3, 9, sign, facing="south", hanging=False)


def town_weaver(s):
    town(s, 7, "murim_counter 3 1 8;murim_counter 4 1 8;murim_counter 5 1 8;murim_counter 6 1 8;fabric_rolls 3 2 8;fabric_rolls 5 2 8;abacus 6 2 8;loom 6 1 4 W;murim_stool 5 1 4 E;fabric_rolls 6 1 2 W;floor_mattress 1 6 5 E;brick_stove 6 6 4 W;murim_low_table 4 6 4;teapot 4 7 4;blue_cushion 3 6 4 E;blue_cushion 5 6 4 W;murim_wardrobe 1 6 7 E;murim_trunk 6 6 7 W", awn="blue"), s.mark(4, 1, 6, "villager"), s.mark(4, 6, 6, "villager")


def town_jut(s):
    town(s, 8, "murim_counter 3 1 8;murim_counter 4 1 8;murim_counter 5 1 8;murim_counter 6 1 8;murim_counter 7 1 8;wine_cups 3 2 8;wine_cups 6 2 8;wine_jar 7 1 2;wine_jar 6 1 2;wine_jar 7 2 2;wine_jar 7 1 3;wine_jar 7 1 5;floor_mattress 1 6 5 E;floor_mattress 1 6 6 E;brick_stove 7 6 4 W;murim_counter 7 6 5 W;bowls 7 7 5 W;murim_low_table 5 6 5;teapot 5 7 5;blue_cushion 4 6 5 E;blue_cushion 6 6 5 W;murim_wardrobe 1 6 9 E;murim_trunk 7 6 9 W;murim_scholar_desk 4 6 9 N", wall="ochre_plaster", up="framed_ochre_plaster", jut=2, kind="diamond"), s.mark(4, 1, 6, "villager"), s.mark(4, 6, 7, "villager")
    for x in (0, 4, 8): s.put(x, 4, 9, "murim_bracket", facing="south")
    s.arm(2, 4, 9), s.arm(6, 4, 9), s.steps(3, 7, 10), s.lamp(4, 9, 8)


def town_balcony(s):
    town(s, 8, "murim_counter 4 1 8;murim_counter 5 1 8;murim_counter 6 1 8;paper_parasol 7 1 6 W;red_parasol 7 1 4 W;books 5 2 8;jewel_stand 4 2 8;murim_scholar_desk 5 1 4 S;murim_stool 5 1 3 S;scroll_rack 7 1 2 W;floor_mattress 7 6 2 S;murim_wardrobe 7 6 4 W;murim_low_table 4 6 4;bowls 4 7 4;blue_cushion 3 6 4 E;blue_cushion 5 6 4 W;brick_stove 1 6 4 E;penjing 4 6 7;penjing 7 6 7", balcony=True, awn="red"), s.lamp(3, 8, 8), s.lamp(6, 8, 8), s.mark(5, 1, 6, "villager"), s.mark(4, 6, 5, "villager")


def town_red(s):
    town(s, 9, "red_lacquer_counter 3 1 8;red_lacquer_counter 4 1 8;red_lacquer_counter 5 1 8;red_lacquer_counter 6 1 8;red_lacquer_counter 7 1 8;red_lacquer_counter 8 1 8;jewel_stand 3 2 8;jewel_stand 5 2 8;merchant_scale 7 2 8;red_lacquer_display_case 8 1 2 W;red_lacquer_display_case 8 1 4 W;red_lacquer_low_table 5 1 4;teapot 5 2 4;red_cushion 4 1 4 E;red_cushion 6 1 4 W;red_lacquer_canopy_bed 8 6 2 S;red_lacquer_wardrobe 8 6 4 W;red_lacquer_dresser 1 6 4 E;red_lacquer_mirror 1 7 4 E;red_lacquer_low_table 5 6 4;wine_cups 5 7 4;red_cushion 4 6 4 E;red_cushion 6 6 4 W;penjing 3 6 7;penjing 6 6 7", wood="red_lacquer", up="white_plaster", balcony=True), s.lamp(3, 8, 8), s.lamp(7, 8, 8), s.mark(5, 1, 6, "villager"), s.mark(4, 6, 5, "villager")
    s.arm(2, 4, 9, wood="red_lacquer"), s.arm(5, 4, 9, wood="red_lacquer"), s.arm(8, 4, 9, wood="red_lacquer")


# Two of each, but for the gate
TOWN = {"inn_tall":inn_tall, "inn_tall_timber":mirrored(inn_tall, TIMBER), "market_hall":market_hall, "market_row":market_row, "noodles":noodles, "noodles_bar":noodles_bar, "tea_house":tea_house, "tea_garden":tea_garden,
 "escort":escort, "escort_ochre":mirrored(escort, {"framed_white_plaster":"framed_ochre_plaster", "white_plaster":"ochre_plaster", "diamond_lattice":"square_lattice"}), "paifang":paifang, "town_weaver":town_weaver, "town_jut":town_jut, "town_balcony":town_balcony, "town_red":town_red}
