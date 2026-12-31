"""The fort of the frontier: a palisade, watchtowers, the barracks, the mine, the horses of the road."""
from dress import dressed, stocked
from kit import mirrored
W = "framed_ochre_plaster"
LOG, BARK = "dark_oak_log", "dark_oak_wood"
RED = ("red_terracotta", "terracotta", "orange_terracotta", "brown_terracotta", "terracotta", "red_sandstone")


def stakes(s, points, h=4):
    """Logs side by side, sharpened, of uneven heights."""
    for (xa, za), (xb, zb) in zip(points, points[1:]):
        for x in range(min(xa, xb), max(xa, xb) + 1):
            for z in range(min(za, zb), max(za, zb) + 1):
                stake(s, x, z, h)


def stake(s, x, z, h=4, y=0):
    top = y + h + ((x * 5 + z * 3) % 4 == 0)
    s.fill(x, y, z, x, top, z, LOG, axis="y"), s.put(x, top + 1, z, "murim_fence")


def lean_to(s, x0, z0, x1, z1, y, face="S"):
    """A low roof of two rows against a wall. face: where it goes down."""
    for x in range(x0, x1 + 1):
        s.put(x, y, z0, "gray_gentle_roof_slope", facing="north", half="top"), s.put(x, y, z0 + 1, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, y - 1, z0 + 2, "gray_roof_eave", facing="north", half="top")


def guard_house(s):
    """One room, thick posts, a stack of wood."""
    s.base(0, 0, 8, 6), s.walls(0, 0, 8, 6, 1, 4, wall=W, every=4, sill="stone_bricks")
    s.door(2, 6, double=False), s.window(5, 7, 6, kind="diamond"), s.window(5, 6, 0, "N", "diamond"), s.window(2, 4, 0, "W", "diamond"), s.roof(0, 0, 8, 6, 5, wall=W), s.steps(2, 2, 8), s.arm(1, 4, 7), s.arm(4, 4, 7)
    s.items("floor_mattress 7 1 2 S;floor_mattress 6 1 2 S;murim_trunk 5 1 1;sword_rack 4 1 1;brick_stove 1 1 1 E;murim_counter 1 1 2 E;bowls 1 2 2 E;hanging_food 1 4 3 E;murim_low_table 4 1 4;teapot 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W;rice_sacks 7 1 5 W")
    s.lamp(4, 4, 3), s.mark(3, 1, 3, "villager")
    for z in (1, 2, 3, 4):
        s.fill(9, 0, z, 9, 0, z, "stone_bricks"), s.put(9, 1, z, "stripped_spruce_log", axis="x"), s.put(9, 2, z, "stripped_spruce_log", axis="x") if z < 4 else None


def long_house(s):
    """Two families under one long roof, a gallery before them."""
    s.base(0, 0, 14, 8), s.walls(0, 0, 14, 6, 1, 4, wall=W, every=7, sill="stone_bricks"), s.fill(7, 1, 1, 7, 4, 5, W)
    for x in (0, 5, 9, 14):
        s.fill(x, 1, 8, x, 3, 8, "murim_pillar", axis="y"), s.put(x, 4, 7, "murim_beam", axis="z")
    s.fill(0, 4, 8, 14, 4, 8, "murim_beam", axis="x")
    for x in (1, 2, 12, 13):
        s.put(x, 1, 8, "murim_balustrade")
    for x in (0, 7):
        s.door(x + 4, 6, double=False), s.window(x + 1, x + 2, 6, kind="diamond"), s.window(x + 2, x + 5, 0, "N", "diamond"), s.lamp(x + 4, 4, 3), s.lamp(x + 3, 3, 8), s.mark(x + 4, 1, 4, "villager")
        s.items(f"floor_mattress {x + 1} 1 2 S;floor_mattress {x + 2} 1 2 S;murim_wardrobe {x + 3} 1 1;brick_stove {x + 6} 1 1 W;murim_counter {x + 6} 1 2 W;steamer_baskets {x + 6} 2 2 W;murim_low_table {x + 3} 1 4;bowls {x + 3} 2 4;blue_cushion {x + 2} 1 4 E;rice_sacks {x + 6} 1 5 W")
    s.roof(0, 0, 14, 6, 5, over=(2, 4), wall=W), s.steps(4, 10, 10), s.items("murim_bench 1 1 7 S;wine_jar 13 1 7;wine_jar 12 1 7;barrel 7 1 7")


def tanner(s):
    """Hides and leather: the shop, and its yard behind stakes."""
    s.fill(-1, 0, -1, 14, 0, 10, "coarse_dirt"), s.base(0, 0, 7, 6), s.walls(0, 0, 7, 6, 1, 4, wall=W, every=4, sill="stone_bricks")
    s.door(3, 6, double=False), s.window(5, 6, 6, kind="diamond"), s.window(1, 1, 6, kind="diamond"), s.window(2, 4, 0, "W", "diamond"), s.window(2, 3, 0, "N", "diamond"), s.door(7, 3, "E", double=False), s.roof(0, 0, 7, 6, 5, wall=W), s.steps(3, 3, 8), s.arm(1, 4, 7), s.arm(5, 4, 7), s.steps(3, 3, 9, "E")
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 3 1 1;murim_clothes_rack 5 1 1;brick_stove 1 1 5 E;murim_counter 1 1 4 E;bowls 1 2 4 E;murim_low_table 4 1 4;teapot 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W"), s.lamp(3, 4, 3), s.mark(4, 1, 3, "villager")
    stakes(s, [(8, -1), (14, -1), (14, 9), (12, 9)], 2), stakes(s, [(8, 9), (9, 9)], 2), s.fill(10, 0, 9, 11, 0, 9, "coarse_dirt")
    for z, c in ((2, "brown"), (5, "white"), (7, "brown")):
        s.fill(11, 1, z, 11, 2, z, "murim_fence"), s.fill(13, 1, z, 13, 2, z, "murim_fence"), s.fill(11, 3, z, 13, 3, z, "murim_beam", axis="x"), s.put(12, 2, z, c + "_wool")
    s.put(9, 1, 0, "water_cauldron", level=3), s.put(10, 1, 0, "water_cauldron", level=3), s.items("minecraft:barrel 12 1 0;minecraft:barrel 13 1 0;stone_lantern 13 1 8;stone_lantern 8 1 8")


def high_house(s):
    """A stone storey, a wooden one that goes past it."""
    s.base(0, 0, 8, 8), s.walls(0, 0, 8, 8, 1, 4, wall="stone_bricks", every=8), s.fill(-1, 5, -1, 9, 5, 9, "murim_planks")
    s.door(3, 8), s.window(6, 7, 8, kind="diamond"), s.window(1, 1, 8, kind="diamond"), s.window(3, 4, 0, "W", "diamond"), s.window(3, 4, 8, "E", "diamond")
    s.walls(-1, -1, 9, 9, 6, 9, wall=W, every=5), s.roof(-1, -1, 9, 9, 10, wall=W)
    for a in (0, 5):
        for at, side in ((9, "S"), (-1, "N"), (-1, "W"), (9, "E")):
            s.window(a + 1, a + 2, at, side, "diamond", 7, 8)
    from town import climb
    climb(s, 1, 1, 1, 0, 5), s.steps(3, 4, 10)
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    for x in (1, 7):
        s.lamp(x, 4, 9)
    s.lamp(1, 4, -1), s.lamp(7, 4, -1), s.lamp(-1, 4, 4), s.lamp(9, 4, 4)
    s.items("sword_rack 7 1 1;murim_trunk 7 1 2 W;brick_stove 7 1 6 W;murim_counter 7 1 5 W;bowls 7 2 5 W;murim_low_table 3 1 5;teapot 3 2 5;blue_cushion 2 1 5 E;blue_cushion 4 1 5 W;rice_sacks 1 1 7 E;wine_jar 1 1 6 E;floor_mattress 8 6 2 S;floor_mattress 7 6 2 S;murim_wardrobe 8 6 5 W;murim_scholar_desk 1 6 8 N;books 3 6 8 N;murim_low_table 4 6 5;wine_cups 4 7 5;blue_cushion 3 6 5 E;blue_cushion 5 6 5 W")
    s.lamp(4, 4, 4), s.lamp(4, 9, 4), s.lamp(7, 9, 7), s.mark(5, 1, 4, "villager"), s.mark(5, 6, 6, "villager")


def captain(s):
    """The house of an officer, its yard behind stakes."""
    s.fill(-2, 0, -1, 14, 0, 13, "coarse_dirt"), s.base(0, 0, 12, 6), s.walls(0, 0, 12, 6, 1, 4, wall=W, every=4, sill="stone_bricks")
    s.door(5, 6), s.window(1, 3, 6, kind="diamond"), s.window(9, 11, 6, kind="diamond"), s.window(1, 3, 0, "N", "diamond"), s.window(9, 11, 0, "N", "diamond"), s.window(2, 4, 0, "W", "diamond"), s.window(2, 4, 12, "E", "diamond")
    s.fill(8, 1, 1, 8, 4, 5, W), s.fill(8, 1, 3, 8, 2, 3, None), s.roof(0, 0, 12, 6, 5, side=2, hip=3, wall=W), s.steps(5, 6, 8), s.arm(4, 4, 7), s.arm(8, 4, 7)
    stakes(s, [(-2, 12), (-2, -1)], 3), stakes(s, [(14, -1), (14, 12)], 3), stakes(s, [(-2, 12), (3, 12)], 3), stakes(s, [(8, 12), (14, 12)], 3), s.fill(4, 0, 7, 7, 0, 13, "murim_paving"), s.base(0, 0, 12, 6), s.steps(5, 6, 8), s.gate(3, 8, 12, y=4), s.lamp(5, 4, 12), s.fill(4, 0, 12, 7, 0, 12, "murim_paving")
    s.items("murim_scholar_desk 2 1 2 S;murim_armchair 2 1 1;scroll_rack 1 1 1;scroll_rack 3 1 1;murim_gong 1 1 5 E;murim_display_case 4 1 1;sword_rack 6 1 1;sword_rack 7 1 1;murim_low_table 6 1 3;teapot 6 2 3;blue_cushion 5 1 3 E;blue_cushion 7 1 3 W;murim_canopy_bed 11 1 2 S;murim_wardrobe 9 1 1;brick_stove 11 1 5 W;murim_counter 10 1 5 N;bowls 10 2 5 N"
            ";wooden_dummy 11 1 10 W;balance_post 12 1 8;wine_jar -1 1 8;wine_jar -1 1 9;murim_bench 1 1 11 N;stone_lantern -1 1 11;stone_lantern 13 1 11;barrel 13 1 0")
    s.lamp(3, 4, 3), s.lamp(6, 4, 4), s.lamp(10, 4, 3), s.mark(4, 1, 4, "villager"), s.mark(9, 1, 3, "villager")


def lookout(s):
    """On four legs: a ladder, a floor with a rail, a roof."""
    for x in (0, 6):
        for z in (0, 6):
            s.put(x, 0, z, "stone_bricks"), s.fill(x, 1, z, x, 12, z, LOG, axis="y")
    for y in (4,):
        for a in range(1, 6):
            s.put(a, y, 0, "murim_beam", axis="x"), s.put(a, y, 6, "murim_beam", axis="x"), s.put(0, y, a, "murim_beam", axis="z"), s.put(6, y, a, "murim_beam", axis="z")
    s.fill(-1, 8, -1, 7, 8, 7, "murim_planks")
    for a in range(-1, 8):
        for p in ((a, -1), (a, 7), (-1, a), (7, a)):
            s.put(p[0], 9, p[1], "murim_balustrade")
    for x in (0, 6):
        for z in (0, 6):
            s.fill(x, 9, z, x, 11, z, "murim_pillar", axis="y")
    for a in range(0, 7):
        s.put(a, 12, 0, "murim_beam", axis="x"), s.put(a, 12, 6, "murim_beam", axis="x")
        if 0 < a < 6:
            s.put(0, 12, a, "murim_beam", axis="z"), s.put(6, 12, a, "murim_beam", axis="z")
    s.fill(3, 1, 0, 3, 7, 0, LOG, axis="y")
    for y in range(1, 9):
        s.put(3, y, 1, "ladder", facing="south")
    s.roof(0, 0, 6, 6, 13, over=(2, 2), side=2, hip=9)
    s.items("war_drum 5 9 5 S;sword_rack 1 9 5 N;barrel 5 9 1;murim_stool 1 9 1"), s.lamp(3, 11, 3), s.lamp(3, 7, 4), s.mark(4, 9, 3, "disciple")


def lookout_twin(s):
    """Lower and wider, its sides closed by planks."""
    lookout(s), s.tile()
    for a in range(0, 7):
        for p in ((a, 0), (a, 6), (0, a), (6, a)):
            for y in (5, 6, 7):
                if (p[0], y, p[1]) not in s.b:
                    s.put(p[0], y, p[1], "murim_planks")
    s.lamp(3, 7, 4), s.lamp(2, 3, 5)


def barracks(s):
    """A long dormitory, and the yard where the guards train."""
    s.loot = "dojo"
    s.fill(-1, 0, -1, 24, 0, 21, "coarse_dirt"), s.base(0, 0, 23, 7), s.walls(0, 0, 23, 7, 1, 5, wall=W, every=5, sill="stone_bricks", beam="painted_beam")
    s.door(7, 7), s.door(18, 7), s.fill(15, 1, 1, 15, 5, 6, W), s.fill(15, 1, 3, 15, 2, 3, None)
    for a in (1, 11, 16):
        s.window(a, a + (2 if a != 16 else 0), 7, kind="diamond")
    for a in (1, 6, 11, 17):
        s.window(a + 1, a + 2, 0, "N", "diamond", 3, 4)
    s.window(3, 4, 0, "W", "diamond"), s.window(3, 4, 23, "E", "diamond"), s.window(21, 22, 7, kind="diamond")
    s.roof(0, 0, 23, 7, 6, over=(2, 1), side=2, hip=3, wall=W)
    s.steps(7, 8, 9), s.steps(18, 19, 9), s.arm(6, 5, 8), s.arm(10, 5, 8), s.arm(20, 5, 8), s.arm(15, 5, 8)
    for x in (1, 3, 5, 9, 11, 13):
        s.items(f"floor_mattress {x} 1 2 S;murim_trunk {x} 1 5 N") if x not in (7, 8) else None
    s.items("sword_rack 7 1 1;sword_rack 8 1 1;murim_low_table 17 1 3;bowls 17 2 3;murim_low_table 18 1 3;steamer_baskets 18 2 3;murim_low_table 19 1 3;wine_cups 19 2 3;blue_cushion 16 1 3 E;blue_cushion 20 1 3 W;blue_cushion 17 1 2 S;blue_cushion 18 1 2 S;blue_cushion 19 1 2 S;blue_cushion 17 1 4 N;blue_cushion 19 1 4 N;brick_stove 22 1 1 W;brick_stove 22 1 2 W;murim_counter 22 1 3 W;hanging_food 21 5 1;wine_jar 22 1 6;rice_sacks 21 1 6")
    s.lamp(4, 5, 4), s.lamp(11, 5, 4), s.lamp(18, 5, 4), s.lamp(21, 5, 4)
    # the yard
    s.fill(3, 0, 11, 14, 0, 18, "sand")
    s.items("wooden_dummy 4 1 12 S;wooden_dummy 7 1 12 S;wooden_dummy 10 1 12 S;wooden_dummy 13 1 12 S;balance_post 4 1 17;balance_post 5 1 17;balance_post 5 2 17;balance_post 6 1 16;balance_post 7 1 17;balance_post 7 2 17;sword_rack 1 1 10 S;sword_rack 2 1 10 S;murim_gong 16 1 10 S;war_drum 12 1 17 W;murim_bench 15 1 13 W;murim_bench 15 1 14 W;stone_lantern 2 1 19;stone_lantern 16 1 19;stone_lantern 23 1 10")
    for x in (18, 21):  # to shoot at, before bales of straw
        s.fill(x, 1, 11, x + 1, 2, 11, "hay_block", axis="z"), s.put(x, 2, 12, "target"), s.put(x, 1, 12, "hay_block", axis="z")
    for a in (18, 21):
        s.put(a, 0, 19, "stone_bricks")
    stakes(s, [(-1, 20), (-1, 9)], 2), stakes(s, [(24, 9), (24, 20)], 2), stakes(s, [(-1, 20), (7, 20)], 2), stakes(s, [(12, 20), (24, 20)], 2), s.gate(7, 12, 20, y=4), s.lamp(9, 4, 20), s.lamp(10, 4, 20), s.fill(8, 0, 20, 11, 0, 21, "coarse_dirt")
    s.mark(9, 1, 14, "disciple"), s.mark(19, 1, 16, "disciple"), s.mark(8, 1, 4, "villager"), s.put(9, 4, 21, "dojo_sign", facing="south", hanging=False)


def mine(s, seed=0):
    """A mound of red earth, a gallery into it, held by timber and closed by a fall of stones."""
    import math
    X, Z = 18, 17
    for x in range(X + 1):
        for z in range(Z + 1):
            d = math.hypot((x - 9) / 9.4, (z - 7) / 8.6)
            h = round(7.6 * max(0, 1 - d ** 3.2) + 1.1 * math.sin(x * .9 + z * .6 + seed) + .7 * math.sin(z * 1.4 - x * .5)) if d < 1 else 0
            s.put(x, 0, z, "red_sand" if z > 13 else "terracotta")
            for y in range(1, h + 1):
                s.put(x, y, z, RED[(y * 2 + (x + z) // 9 + seed) % 6] if y < h else "red_sand" if d < .55 else "terracotta")
    s.fill(4, 1, 13, 14, 9, 17, None)
    for x in range(4, 15):  # the face, cut straight
        for y in range(1, 7):
            if y <= 6 - abs(x - 9) // 2:
                s.put(x, y, 12, s.r.choice(["terracotta", "red_sandstone", "stone", "andesite"]))
    s.fill(8, 1, 1, 10, 3, 12, None), s.fill(7, 1, 1, 11, 3, 1, "terracotta"), s.fill(8, 0, 1, 10, 0, 16, "gravel")
    for z in (12, 9, 6, 3):
        s.fill(8, 4, z, 10, 4, z, "murim_beam", axis="x"), s.fill(7, 1, z, 7, 4, z, "murim_pillar", axis="y"), s.fill(11, 1, z, 11, 4, z, "murim_pillar", axis="y"), s.lamp(9 if z != 12 else 8, 3, z) if z != 12 else None
    for z in range(1, 13):
        for x in (7, 11):
            if (x, 1, z) not in s.b:
                s.fill(x, 1, z, x, 3, z, "terracotta")
        for x in range(7, 12):
            if (x, 4, z) not in s.b:
                s.put(x, 4, z, "terracotta")
    for z in range(4, 17):
        s.put(9, 1, z, "rail", shape="north_south")
    s.items("minecraft:cobblestone 8 1 2;minecraft:gravel 9 1 2;minecraft:cobblestone 10 1 2;minecraft:cobblestone 9 2 2;minecraft:gravel 10 1 3;minecraft:cobblestone 8 2 2;minecraft:cobblestone 9 1 3")
    for x, y, z, o in ((7, 2, 5, "coal"), (11, 1, 7, "iron"), (11, 2, 8, "coal"), (7, 1, 10, "copper"), (7, 2, 11, "coal")):
        s.put(x, y, z, o + "_ore")
    # a porch before it, and what was brought out
    for x in (6, 12):
        s.fill(x, 1, 14, x, 4, 14, "murim_pillar", axis="y"), s.put(x, 5, 13, "murim_beam", axis="z")
    s.fill(6, 5, 14, 12, 5, 14, "murim_beam", axis="x"), s.fill(6, 5, 12, 12, 5, 12, "murim_beam", axis="x"), s.roof(6, 12, 12, 14, 6, over=(1, 1)), s.lamp(8, 4, 14), s.lamp(10, 4, 14)
    s.items("minecraft:raw_iron_block 14 1 15;minecraft:coal_block 15 1 15;minecraft:coal_block 14 1 14;minecraft:raw_copper_block 15 1 14;minecraft:coal_block 14 2 15;barrel 13 1 15;barrel 4 1 14;barrel 5 1 14;smith_rack 7 2 13 S;stone_lantern 4 1 16;stone_lantern 15 1 17;murim_trunk 4 1 15 E;minecraft:hopper 13 1 16")
    s.put(7, 2, 13, None), s.items("murim_bench 12 1 15 S"), s.mark(11, 1, 15, "villager")


def relay(s):
    """Two rows of boxes for horses, hay above them, carts in the yard."""
    s.fill(0, 0, 0, 24, 0, 18, "coarse_dirt")
    s.base(0, 0, 6, 6, rim=0), s.walls(0, 0, 6, 6, 1, 4, wall=W, every=3, sill="stone_bricks"), s.door(3, 6, double=False), s.window(1, 2, 6, kind="diamond"), s.window(4, 5, 6, kind="diamond"), s.window(2, 4, 0, "W", "diamond"), s.window(2, 4, 0, "N", "diamond"), s.roof(0, 0, 6, 6, 5, wall=W, over=(1, 1)), s.arm(1, 4, 7), s.arm(5, 4, 7)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 3 1 1;murim_scholar_desk 5 1 2 W;scroll_rack 5 1 1;brick_stove 1 1 5 E;murim_low_table 4 1 4;teapot 4 2 4;blue_cushion 5 1 4 W;blue_cushion 3 1 4 E"), s.lamp(3, 4, 3), s.mark(3, 1, 3, "villager"), s.put(3, 3, 7, "escort_sign", facing="south", hanging=False)
    for x in range(8, 24, 5):
        for z in (0, 5):
            s.fill(x, 1, z, x, 4, z, LOG, axis="y")
        s.fill(x, 1, 1, x, 2, 4, "murim_planks"), s.fill(x, 5, 1, x, 5, 4, "murim_beam", axis="z")
    s.fill(8, 5, 0, 23, 5, 0, "murim_beam", axis="x"), s.fill(8, 5, 5, 23, 5, 5, "murim_beam", axis="x")
    for x in range(9, 23):
        if (x - 8) % 5:
            s.fill(x, 1, 0, x, 4, 0, "murim_planks"), s.put(x, 1, 5, "murim_fence" if (x - 8) % 5 != 2 else "murim_fence_gate", **({"facing": "south"} if (x - 8) % 5 == 2 else {}))
    for x in (9, 14, 19):
        s.items(f"hay_block {x} 1 1;hay_block {x + 3} 1 1"), s.put(x + 1, 1, 1, "water_cauldron", level=3), s.lamp(x + 1, 4, 3)
    s.fill(8, 1, 1, 8, 4, 4, "murim_planks"), s.fill(23, 1, 1, 23, 4, 4, "murim_planks")
    s.roof(8, 0, 23, 5, 6, over=(2, 1), wall="murim_planks")
    for x0, z0, load in ((2, 11, "barrel {0} 3 {1};rice_sacks {2} 3 {1};barrel {0} 3 {3}"), (9, 11, "hay_block {0} 3 {1};hay_block {2} 3 {1};hay_block {0} 3 {3};hay_block {2} 3 {3};hay_block {0} 4 {1}")):
        for x in (x0, x0 + 3):
            for z in (z0, z0 + 3):
                s.put(x, 1, z, "murim_fence")
        s.fill(x0, 2, z0, x0 + 3, 2, z0 + 3, "spruce_slab", type="bottom"), s.items(load.format(x0 + 1, z0 + 1, x0 + 2, z0 + 2)), s.fill(x0 + 1, 2, z0 + 4, x0 + 1, 2, z0 + 5, "murim_fence")
    for z in range(10, 15):  # to tie them up
        s.put(19, 1, z, "murim_fence") if z in (10, 14) else None
    s.fill(19, 2, 10, 19, 2, 14, "murim_beam", axis="z"), s.put(21, 1, 11, "water_cauldron", level=3), s.put(21, 1, 12, "water_cauldron", level=3), s.put(21, 1, 13, "hay_block", axis="y")
    stakes(s, [(0, 18), (0, 8)], 2), stakes(s, [(24, 0), (24, 18)], 2), stakes(s, [(0, 18), (6, 18)], 2), stakes(s, [(13, 18), (24, 18)], 2), s.gate(6, 13, 18, y=4), s.lamp(8, 4, 18), s.lamp(11, 4, 18), s.fill(7, 0, 18, 12, 0, 18, "coarse_dirt"), s.put(9, 4, 19, "escort_sign", facing="south", hanging=False)
    s.items("stone_lantern 1 1 9;stone_lantern 23 1 9;stone_lantern 15 1 16;barrel 1 1 16;wine_jar 1 1 15;sword_rack 23 1 16 W"), s.mark(15, 1, 9, "villager"), s.mark(11, 1, 3, "minecraft:horse"), s.mark(16, 1, 3, "minecraft:horse")


def wings(s, xs, z):
    """Where the palisade comes to a gate, under its roof."""
    for x in xs:
        s.fill(x, 0, z, x, 5, z, LOG, axis="y"), s.put(x, 6, z, "murim_fence")


def fort_gate(s):
    """Two square towers of logs, a walk with a roof between them."""
    for x0 in (0, 13):
        for x in range(x0, x0 + 6):
            for z in range(0, 6):
                if x in (x0, x0 + 5) or z in (0, 5):
                    s.fill(x, 0, z, x, 6, z, LOG if (x in (x0, x0 + 5) and z in (0, 5)) else BARK if (x + z) % 2 else "dark_oak_planks", **({"axis": "y"} if (x in (x0, x0 + 5) and z in (0, 5)) or (x + z) % 2 else {}))
                else:
                    s.put(x, 0, z, "murim_planks")
        s.fill(x0 + 2, 1, 0, x0 + 3, 2, 0, None), s.lamp(x0 + 2, 4, 3), s.items(f"sword_rack {x0 + 4} 1 4 N;barrel {x0 + 1} 1 4;barrel {x0 + 4} 1 3")
        for y in range(1, 8):
            s.put(x0 + 1, y, 2, "ladder", facing="east")
    s.fill(0, 7, 0, 18, 7, 5, "murim_planks")
    for x0 in (0, 13):
        s.put(x0 + 1, 7, 2, "ladder", facing="east")
    s.fill(6, 6, 0, 12, 6, 5, "murim_beam", axis="z"), s.fill(6, 0, -1, 12, 0, 6, "coarse_dirt")
    for a in range(19):
        for z in (0, 5):
            s.put(a, 8, z, "murim_planks" if z == 5 and a % 3 else "murim_balustrade")
    for z in range(1, 5):
        s.put(0, 8, z, "murim_balustrade"), s.put(18, 8, z, "murim_balustrade")
    for x in (0, 5, 13, 18):
        for z in (0, 5):
            s.fill(x, 8, z, x, 11, z, "murim_pillar", axis="y")
    s.fill(0, 12, 0, 18, 12, 0, "murim_beam", axis="x"), s.fill(0, 12, 5, 18, 12, 5, "murim_beam", axis="x")
    for x in (0, 5, 13, 18):
        s.fill(x, 12, 1, x, 12, 4, "murim_beam", axis="z")
    s.roof(0, 0, 18, 4, 13, over=(2, 2), side=2, hip=3)
    s.fill(5, 12, 5, 13, 12, 5, "murim_beam", axis="x")
    for x in (6, 12):  # its leaves stay open
        s.fill(x, 1, 1, x, 5, 4, "dark_oak_planks")
    s.lamp(9, 5, 0), s.lamp(9, 5, 5), s.lamp(9, 5, 3), s.lamp(3, 11, 3), s.lamp(9, 11, 3), s.lamp(15, 11, 3), s.items("war_drum 9 8 4 S;sword_rack 7 8 1;barrel 11 8 1;murim_bench 14 8 1")
    s.fill(9, 12, 1, 9, 12, 4, "murim_beam", axis="z"), s.fill(3, 12, 1, 3, 12, 4, "murim_beam", axis="z"), s.fill(15, 12, 1, 15, 12, 4, "murim_beam", axis="z")
    wings(s, (-2, -1, 19, 20), 2), s.items("stone_lantern 5 1 7;stone_lantern 13 1 7"), s.put(5, 0, 7, "stone_bricks"), s.put(13, 0, 7, "stone_bricks")


def acacia(s, h, r):
    for i in range(h):
        s.put(i // 3, 1 + i, 0, "acacia_wood")
    c = (h - 1) // 3
    for x in range(-r, r + 1):
        for z in range(-r, r + 1):
            if x * x + z * z <= r * r + 1:
                s.put(c + x, h + 1, z, "acacia_leaves", persistent=True)
                if x * x + z * z <= (r - 1) ** 2:
                    s.put(c + x, h + 2, z, "acacia_leaves", persistent=True)


def fort_postern(s):
    """The back way out."""
    for x in (0, 6):
        s.fill(x, 0, 0, x, 5, 0, LOG, axis="y"), s.fill(x, 0, 2, x, 5, 2, LOG, axis="y"), s.put(x, 5, 1, "murim_beam", axis="z")
    for x in (1, 5):
        s.fill(x, 0, 1, x, 4, 1, "dark_oak_planks")
    s.fill(0, 0, 1, 0, 4, 1, "dark_oak_planks"), s.fill(6, 0, 1, 6, 4, 1, "dark_oak_planks"), s.fill(1, 0, 0, 5, 0, 2, "coarse_dirt"), s.fill(0, 5, 1, 6, 5, 1, "murim_beam", axis="x"), s.roof(0, 0, 6, 2, 6, over=(1, 1)), wings(s, (-1, 7), 1), s.lamp(3, 4, 1)


DRY = {"white_plaster": "ochre_plaster", "framed_white_plaster": W, "grass_block": "red_sand", "zen_sand": "zen_gravel", "dirt_path": "coarse_dirt"}
# The gates of a great fort
TIMBER = {**DRY, "stone_bricks": LOG, "cracked_stone_bricks": BARK, "mossy_stone_bricks": LOG, "andesite": BARK, "polished_andesite": "dark_oak_planks", "stone_brick_stairs": "dark_oak_stairs", "stone_brick_wall": "murim_fence", "stone_brick_slab": "dark_oak_slab"}


def fort(old):
    same = {"fort_" + n: dressed(old[n], DRY) for n in ("dojo", "dojo_pine", "temple", "pagoda", "well", "well_wood", "inn", "inn_tall", "apothecary", "smithy", "smithy_yard", "herbalist_wide", "noodles", "market_hall", "market_row", "escort", "tea_house", "stall_food", "stall_tea", "vegetables", "town_weaver", "town_balcony", "town_jut", "inn_great", "treasure_pavilion", "music_house", "manor", "manor_garden")}
    wall = {"fort_" + n: dressed(old[n], TIMBER) for n in ("city_gate", "watchtower")} | {"fort_city_postern": dressed(old["postern"], TIMBER)}
    lands = {**same, **wall, "guard_house": guard_house, "long_house": long_house, "tanner": tanner, "high_house": high_house, "captain": captain,
            "lookout": lookout, "lookout_closed": lookout_twin, "barracks": barracks, "barracks_left": mirrored(barracks), "mine": mine, "mine_left": mirrored(lambda s: mine(s, 2)), "relay": relay, "relay_left": mirrored(relay),
            "tree_acacia": lambda s: acacia(s, 5, 3), "tree_acacia_small": lambda s: acacia(s, 4, 2),
            "fort_gate": fort_gate, "fort_postern": fort_postern}
    return {n: stocked(d, "fort", ("house", "market", "smithy", "dojo")) for n, d in lands.items()}


FLAT = {"tanner", "captain", "lookout", "lookout_closed", "barracks", "barracks_left", "mine", "mine_left", "relay", "relay_left", "fort_gate", "fort_postern"}
# Rows from their front to the middle of the palisade
ON_WALL = {"fort_gate": 5, "fort_postern": 2, "fort_city_gate": 6, "fort_city_postern": 5, "fort_watchtower": 6}
