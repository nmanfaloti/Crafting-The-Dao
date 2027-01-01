"""The town and its harbor: white walls on feet of stone, a quay, piers, a junk that one can board."""
from halls import CITIES, TOWNS
from dress import dressed, stocked
from frost import feet
from kit import mirrored

WHITE = {"ochre_plaster": "white_plaster", "framed_ochre_plaster": "framed_white_plaster", "red_awning": "blue_awning"}
# The top of the sea, under the quay
SEA = -1


def net(s, x0, x1, y, z):
    """Hung to dry between two posts."""
    for x in (x0, x1):
        s.fill(x, y, z, x, y + 2, z, "murim_fence")
    for x in range(x0 + 1, x1):
        s.put(x, y + 2, z, "murim_fence"), s.put(x, y + 1, z, "cobweb")


def boards(s, x0, z0, x1, z1):
    s.fill(x0, 0, z0, x1, 0, z1, "spruce_planks")


# --- The five houses

def shell(s, x0, z0, x1, z1, y=0, every=3):
    s.base(x0, z0, x1, z1, y), s.walls(x0, z0, x1, z1, y + 1, y + 4, every=every)


def quay_small(s):
    """A fisher's: one room, and nets in front."""
    shell(s, 0, 0, 7, 6), s.door(2, 6, double=False), s.window(4, 6, 6, kind="court"), s.window(2, 4, 0, "W"), s.window(2, 4, 7, "E"), s.window(3, 4, 0, "N"), s.roof(0, 0, 7, 6, 5), s.steps(2, 2, 8), s.fill(-1, 0, 8, 1, 0, 10, "gravel"), s.fill(3, 0, 8, 8, 0, 10, "gravel"), s.fill(2, 0, 9, 2, 0, 10, "gravel")
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 4 1 1;brick_stove 6 1 1 W;murim_counter 6 1 2 W;hanging_food 5 4 2;murim_low_table 4 1 4;bowls 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W;barrel 8 1 9;wine_jar 8 1 10"), net(s, 4, 7, 1, 9)
    s.lamp(4, 4, 3), s.arm(0, 4, 7), s.arm(7, 4, 7), s.mark(3, 1, 3, "villager")


def quay_shop(s):
    """Dried fish, salt and ropes, sold from the front."""
    shell(s, 0, 0, 8, 8, every=4), s.fill(1, 1, 8, 7, 3, 8, None), s.fill(4, 1, 8, 4, 3, 8, "murim_pillar", axis="y"), s.fill(1, 1, 4, 7, 3, 4, "white_plaster"), s.door(6, 4, double=False), s.window(2, 4, 4, kind="court"), s.window(3, 5, 0, "N"), s.window(5, 7, 0, "W"), s.window(2, 3, 8, "E"), s.roof(0, 0, 8, 8, 5, side=2, hip=2), s.steps(2, 6, 10)
    s.fill(1, 3, 9, 7, 3, 9, "blue_awning", facing="south")
    s.items("murim_counter 1 1 7 S;murim_counter 2 1 7 S;merchant_scale 1 2 7;abacus 2 2 7;murim_counter 7 1 7 S;bowls 7 2 7;barrel 1 1 5;barrel 1 2 5;barrel 2 1 5;drying_rack 7 1 5;hanging_food 2 4 6;hanging_food 6 4 6;floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;brick_stove 4 1 1;murim_trunk 7 1 1;murim_wardrobe 7 1 3 W")
    s.lamp(4, 4, 6), s.lamp(5, 4, 2), s.mark(4, 1, 6, "villager"), s.mark(5, 1, 3, "villager")


def quay_twins(s):
    """Two roofs, a yard to mend the nets."""
    s.fill(-1, 0, 0, 15, 0, 13, "gravel"), s.base(0, 0, 14, 5, rim=0), s.base(0, 6, 5, 12, rim=0), s.walls(0, 0, 14, 5, 1, 4, every=4), s.walls(0, 5, 5, 12, 1, 4), s.fill(1, 1, 5, 4, 4, 5, None), s.fill(1, 4, 5, 4, 4, 5, "murim_beam", axis="x")
    s.door(9, 5), s.window(11, 13, 5, kind="court"), s.window(2, 3, 12, kind="court"), s.window(8, 10, 5, "E", "court"), s.window(7, 9, 0, "W"), s.window(3, 5, 0, "N"), s.window(9, 11, 0, "N"), s.window(2, 3, 14, "E"), s.roof(0, 0, 14, 5, 5, over=(2, 1)), s.roof(0, 5, 5, 12, 5, "z", over=(2, 1), side=1)
    net(s, 8, 12, 1, 12), net(s, 14, 14, 1, 9)
    s.items("floor_mattress 13 1 2 S;floor_mattress 12 1 2 S;murim_wardrobe 10 1 1;murim_trunk 8 1 1;brick_stove 1 1 1;murim_counter 2 1 1;bowls 2 2 1;hanging_food 1 4 3;murim_low_table 6 1 3;teapot 6 2 3;blue_cushion 5 1 3 E;blue_cushion 7 1 3 W;loom 1 1 8 E;fabric_rolls 1 1 10 E;murim_bench 3 1 10 N;barrel 7 1 7;barrel 7 1 8;stone_lantern 7 1 12;murim_bench 11 1 10 S;stone_lantern 14 1 12")
    s.lamp(3, 4, 3), s.lamp(10, 4, 3), s.lamp(3, 4, 9), s.mark(6, 1, 2, "villager"), s.mark(3, 1, 8, "villager")


def quay_loft(s):
    """The captain's: he sees the sea from his gallery."""
    from town import climb
    s.base(0, 0, 9, 8), s.walls(0, 0, 9, 8, 1, 4, wall="stone_bricks", every=9), s.door(4, 8), s.window(1, 2, 8), s.window(7, 8, 8), s.window(4, 6, 9, "E"), s.window(4, 6, 0, "W"), s.steps(4, 5, 10)
    s.fill(0, 5, 0, 9, 5, 10, "murim_planks"), s.walls(0, 0, 9, 7, 6, 9, wood="red_lacquer", every=3), s.door(4, 7, y=6), s.window(1, 2, 7, "S", "court", 7, 8), s.window(7, 8, 7, "S", "court", 7, 8), s.window(3, 5, 0, "W", "court", 7, 8), s.window(3, 5, 9, "E", "court", 7, 8), s.window(4, 5, 0, "N", "court", 7, 8)
    for x in (0, 3, 6, 9):
        s.fill(x, 6, 10, x, 8, 10, "red_lacquer_pillar", axis="y")
    s.fill(0, 9, 10, 9, 9, 10, "red_lacquer_beam", axis="x")
    for x in range(10):
        if x % 3:
            s.put(x, 6, 10, "red_lacquer_balustrade")
    for x in (0, 9):
        for z in (8, 9):
            s.put(x, 6, z, "red_lacquer_balustrade"), s.put(x, 9, z, "red_lacquer_beam", axis="z")
    s.roof(0, 0, 9, 10, 10, side=2, hip=3), climb(s, 1, 1, 1, 0, 5)
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.items("rice_sacks 8 1 1 W;barrel 8 1 2;barrel 8 2 2;brick_stove 8 1 5 W;murim_counter 8 1 6 W;bowls 8 2 6 W;murim_low_table 5 1 5;wine_cups 5 2 5;red_cushion 4 1 5 E;red_cushion 6 1 5 W;wine_jar 1 1 7;red_lacquer_canopy_bed 8 6 3 S;red_lacquer_wardrobe 8 6 5 W;red_lacquer_scholar_desk 2 6 4 S;red_lacquer_stool 2 6 3 S;scroll_rack 1 6 5 E;red_lacquer_trunk 7 6 6 N;tea_table 7 6 9")
    s.lamp(5, 4, 3), s.lamp(3, 4, 6), s.lamp(5, 9, 4), s.arm(2, 4, 9), s.arm(7, 4, 9), s.arm(1, 4, -1, "N"), s.arm(8, 4, -1, "N"), s.mark(4, 1, 4, "villager"), s.mark(5, 6, 5, "villager")


def quay_store(s):
    """Below, what the boats brought; behind, two rooms for those who carry it."""
    shell(s, 0, 0, 11, 7, every=4), s.fill(5, 1, 1, 5, 3, 6, "white_plaster"), s.put(5, 1, 4, None), s.put(5, 2, 4, None), s.fill(1, 1, 7, 3, 3, 7, None), s.door(8, 7, double=False), s.window(6, 7, 7), s.window(9, 10, 7), s.window(2, 4, 0, "W"), s.window(2, 4, 11, "E"), s.window(7, 9, 0, "N"), s.roof(0, 0, 11, 7, 5, over=(2, 1), side=2), s.steps(1, 3, 9), s.steps(8, 8, 9)
    s.items("barrel 1 1 1;barrel 1 2 1;barrel 2 1 1;barrel 1 1 2;rice_sacks 4 1 1;rice_sacks 4 1 2;wine_jar 3 1 1;hay_block 4 1 6;floor_mattress 10 1 2 S;floor_mattress 9 1 2 S;floor_mattress 8 1 2 S;brick_stove 6 1 1;murim_low_table 8 1 5;bowls 8 2 5;blue_cushion 7 1 5 E;blue_cushion 9 1 5 W;murim_trunk 10 1 6 W")
    s.lamp(3, 4, 4), s.lamp(8, 4, 3), s.mark(7, 1, 3, "villager"), s.mark(9, 1, 4, "villager")


# --- What only the harbor has

def fish_hall(s, X=16, wood="murim"):
    """A hall open on all sides: ice, scales, and what the night has brought."""
    s.fill(0, 0, 0, X, 0, 12, "murim_paving")
    for x in range(1, X, 7):
        for z in (1, 6, 11):
            s.fill(x, 1, z, x, 4, z, wood + "_pillar", axis="y")
    for z in (1, 6, 11):
        s.fill(1, 5, z, X - 1, 5, z, wood + "_beam", axis="x")
    s.roof(1, 1, X - 1, 11, 6, side=2, hip=4, wood=wood)
    for x in range(2, X - 1):
        if x % 7 not in (1, 5):
            for z in (3, 9):
                s.put(x, 1, z, "barrel", facing="up") if x % 3 else s.item(f"murim_counter {x} 1 {z}"), s.put(x, 2, z, s.r.choice(["white_carpet", "light_blue_carpet", "white_carpet"])) if x % 3 else s.item(f"merchant_scale {x} 2 {z}")
    for x in range(3, X - 1, 3):
        s.item(f"hanging_food {x} 4 6")
    s.put(2, 1, 6, "packed_ice"), s.put(3, 1, 6, "packed_ice"), s.put(2, 2, 6, "blue_ice"), s.put(6, 1, 6, "water_cauldron", level=3), s.put(7, 1, 6, "water_cauldron", level=3)
    s.items(f"wine_jar {X - 3} 1 6;barrel {X - 4} 1 6;stone_lantern 0 1 0;stone_lantern {X} 1 0;stone_lantern 0 1 12;stone_lantern {X} 1 12"), net(s, 4, 7, 1, 12)
    for x in (4, 11):
        for z in (4, 8):
            s.put(x, 5, z, "murim_beam", axis="z"), s.lamp(x, 4, z)
    s.mark(4, 1, 4, "villager"), s.mark(9, 1, 8, "villager")


PROFILE = [1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 3, 3, 3]


def junk(s, sail="red_wool"):
    """Moored along its pier: the hold, the deck, and a cabin under the high stern. The gangway is in front."""
    C, L = 5, len(PROFILE)
    for x, w in enumerate(PROFILE):
        stern = max(0, x - 16)
        for z in range(C - w, C + w + 1):
            side = abs(z - C) == w or x in (0, L - 1)
            if abs(z - C) < w:
                s.put(x, -3, z, "dark_oak_planks")
            for y in range(-2, 1):
                s.put(x, y, z, "dark_oak_planks" if side or y == -2 else "air")
            s.put(x, 1, z, "spruce_planks")
            if side:
                s.put(x, 2, z, "stripped_dark_oak_wood")
        if x < 3:
            for z in (C - w, C + w):
                s.put(x, 3, z, "stripped_dark_oak_wood")
    # an eye on each side of the bow
    for z in (C - 4, C + 4):
        s.put(3, 1, z, "white_concrete")
    # the stern: a cabin, and a deck over it
    s.fill(18, 2, 2, 25, 5, 8, "air"), s.walls(18, 2, 25, 8, 2, 5, wood="red_lacquer", every=7), s.door(18, 5, "W", double=False, y=2), s.window(20, 23, 8, "S", "court", 3, 4), s.window(20, 23, 2, "N", "court", 3, 4), s.window(4, 6, 25, "E", "court", 3, 4), s.fill(17, 6, 1, 25, 6, 9, "spruce_planks")
    for x in range(17, 26):
        s.put(x, 7, 1, "red_lacquer_balustrade"), s.put(x, 7, 9, "red_lacquer_balustrade")
    for z in range(2, 9):
        s.put(25, 7, z, "red_lacquer_balustrade")
        s.put(17, 7, z, "red_lacquer_balustrade") if z != 2 else None
    for k in range(5):
        s.put(12 + k, 2 + k, 2, "spruce_stairs", facing="east")
        for y in range(2, 2 + k):
            s.put(12 + k, y, 2, "spruce_planks")
    # down to the hold
    s.fill(14, 1, 6, 15, 1, 6, "air")
    for k in range(3):
        s.put(13 + k, -1 + 0 * k, 6, "air")
    s.put(14, 1, 6, "air"), s.fill(15, 1, 6, 16, 1, 6, "air"), s.put(16, 1, 6, "spruce_stairs", facing="east"), s.put(15, 0, 6, "spruce_stairs", facing="east"), s.put(14, -1, 6, "spruce_stairs", facing="east"), s.put(16, 0, 6, "spruce_planks"), s.put(16, -1, 6, "spruce_planks"), s.put(15, -1, 6, "spruce_planks"), s.put(13, 1, 6, "air")
    for x in (13, 14, 15):
        s.put(x, 2, 7, "murim_balustrade")
    # masts, and their sails of mats
    for x, h, w in ((6, 13, 3), (12, 17, 4)):
        s.fill(x, -1, C, x, h, C, "stripped_spruce_wood")
        for y in range(5, h - 1):
            for a in range(-w, w + 1):
                if a or y == h - 2:
                    s.put(x + a, y, C + 1, "murim_beam", axis="x") if (y - 5) % 3 == 0 else s.put(x + a, y, C + 1, sail)
                else:
                    s.put(x, y, C + 1, "murim_beam", axis="x") if (y - 5) % 3 == 0 else s.put(x, y, C + 1, sail)
        s.put(x, h + 1, C, "murim_fence")
    # the gangway
    for x in (9, 10):
        s.put(x, 2, C + 4, None), s.put(x, 1, C + 5, "spruce_stairs", facing="north"), s.put(x, 0, C + 5, "spruce_planks"), s.put(x, 0, C + 6, "spruce_planks")
    s.items("barrel 3 -1 4;barrel 3 -1 5;barrel 4 -1 4;rice_sacks 7 -1 3;rice_sacks 8 -1 3;wine_jar 10 -1 2;wine_jar 9 -1 2;barrel 18 -1 3;barrel 18 -1 4;murim_trunk 20 -1 5 W;floor_mattress 10 -1 7 W;floor_mattress 7 -1 7 W;barrel 4 2 3;wine_jar 4 2 7;red_lacquer_canopy_bed 23 2 4 W;red_lacquer_scholar_desk 23 2 7 N;red_lacquer_stool 22 2 7 E;red_lacquer_trunk 20 2 7 N;scroll_rack 20 2 3 S;murim_gong 23 7 4 W")
    s.put(8, 1, 5, "murim_planks"), s.lamp(8, 0, 5), s.lamp(17, 0, 5), s.lamp(4, 0, 6), s.lamp(21, 5, 5), s.fill(19, 5, 5, 24, 5, 5, "red_lacquer_beam", axis="x"), s.lamp(21, 4, 5)
    s.put(17, 5, 4, "red_lacquer_beam", axis="x"), s.lamp(17, 4, 4), s.put(17, 5, 7, "red_lacquer_beam", axis="x"), s.lamp(17, 4, 7), s.items("lantern 2 2 5;lantern 21 7 8"), s.mark(9, 2, 7, "villager")


def shipyard(s, wood="murim"):
    """A hull on its blocks under a high roof."""
    s.fill(0, 0, 0, 22, 0, 15, "gravel"), s.fill(2, 0, 2, 20, 0, 11, "spruce_planks")
    for x in (1, 8, 15, 21):
        for z in (1, 12):
            s.put(x, 0, z, "stone_bricks"), s.fill(x, 1, z, x, 8, z, wood + "_pillar", axis="y")
    for z in (1, 12):
        s.fill(1, 9, z, 21, 9, z, wood + "_beam", axis="x")
    for x in (1, 8, 15, 21):
        s.fill(x, 9, 2, x, 9, 11, wood + "_beam", axis="z")
    s.roof(1, 1, 21, 12, 10, over=(2, 1), side=2, wood=wood)
    # the keel, the ribs, and the first boards
    s.fill(3, 2, 6, 19, 2, 6, "stripped_dark_oak_wood"), s.fill(5, 1, 6, 5, 1, 6, "spruce_log"), s.fill(11, 1, 6, 11, 1, 6, "spruce_log"), s.fill(17, 1, 6, 17, 1, 6, "spruce_log")
    for x in range(4, 19):
        w = min(3, x - 3, 21 - x)
        for y in range(3, 6):
            q = min(w, y - 2 + (w > 2))
            for z in (6 - q, 6 + q):
                if x % 2 == 0 or y == 3 or x < 12 and z < 6 and y < 5:
                    s.put(x, y, z, "stripped_dark_oak_wood" if x % 2 == 0 else "dark_oak_planks")
        if x % 2 == 0:
            s.fill(x, 3, 6 - min(w, 2), x, 3, 6 + min(w, 2), "stripped_dark_oak_wood")
    s.put(3, 3, 6, "stripped_dark_oak_wood"), s.put(2, 4, 6, "stripped_dark_oak_wood"), s.put(19, 3, 6, "stripped_dark_oak_wood"), s.put(20, 4, 6, "stripped_dark_oak_wood")
    for x in range(2, 7):
        s.put(x, 1, 14, "spruce_log", axis="x"), s.put(x, 1, 15, "spruce_log", axis="x")
    for x in range(3, 6):
        s.put(x, 2, 14, "spruce_log", axis="x")
    s.put(17, 1, 14, "crafting_table"), s.put(18, 1, 14, "fletching_table"), s.put(20, 1, 14, "smithing_table"), s.items("barrel 21 1 14;murim_bench 19 1 14 N;stone_lantern 0 1 13;stone_lantern 22 1 13;stone_lantern 9 1 15;stone_lantern 13 1 15;stone_lantern 0 1 0;stone_lantern 22 1 0;stone_lantern 7 1 10;stone_lantern 15 1 10;stone_lantern 7 1 2;stone_lantern 15 1 2")
    s.lamp(8, 8, 6), s.lamp(15, 8, 6), s.mark(11, 1, 13, "villager")


def barge(s, x, z, along="z"):
    """A small boat of blocks, half in the water, its mat over it."""
    def at(a, b, y, name, **props):
        s.put(*((x + b, y, z + a) if along == "z" else (x + a, y, z + b)), name, **props)
    for a in range(6):
        for b in (-1, 0, 1):
            if a not in (0, 5) or b == 0:
                at(a, b, SEA, "dark_oak_planks" if b else "spruce_planks")
            if abs(b) == 1 and 0 < a < 5 or a in (0, 5) and b == 0:
                at(a, b, 0, "dark_oak_slab", type="bottom")
    at(2, 0, 0, "barrel", facing="up"), at(4, 0, 0, "lantern", hanging=False)


def pier(s, Z=18, right=True):
    """From the quay, which is in front, out over the sea. Boats wait on its sides."""
    boards(s, 0, 0, 3, Z - 1), boards(s, -3, 0, 6, 2)
    for z in range(1, Z, 4):
        for x in (0, 3):
            s.fill(x, -5, z, x, 0, z, "spruce_log", axis="y"), s.put(x, 1, z, "murim_fence")
            if z % 8 == 1:
                s.put(x, 2, z, "lantern", hanging=False)
    for x in (-3, 6):
        s.fill(x, -5, 1, x, 0, 1, "spruce_log", axis="y"), s.put(x, 1, 1, "murim_fence"), s.put(x, 2, 1, "lantern", hanging=False)
    side = 6 if right else -3
    barge(s, side, 5), s.mark(-2 if right else 5, 0, 8, "minecraft:boat"), s.mark(-2 if right else 5, 0, 13, "minecraft:boat"), s.items(f"barrel {1 if right else 2} 1 0;barrel {2 if right else 1} 1 0;wine_jar 3 1 {Z - 4}")


SAME = ("dojo", "dojo_pine", *TOWNS, *CITIES, "temple", "pagoda", "well", "well_tree", "inn", "inn_timber", "inn_tall", "inn_tall_timber", "inn_great", "apothecary", "apothecary_house", "smithy", "smithy_yard", "herbalist_wide", "herbalist_left", "stall_food", "stall_cloth", "stall_tea",
        "noodles", "noodles_bar", "tea_house", "tea_garden", "escort", "escort_ochre", "town_weaver", "town_balcony", "town_jut", "vegetables", "paifang", "treasure_pavilion", "music_house", "manor", "manor_garden", "city_gate", "postern", "watchtower")


def footed(draw):
    def drawn(s):
        draw(s), s.tile(), feet(s)
    return drawn


def harbor(old):
    new = {"quay_small": quay_small, "quay_shop": quay_shop, "quay_twins": quay_twins, "quay_loft": quay_loft, "quay_store": quay_store,
           "fish_hall": fish_hall, "fish_hall_red": mirrored(lambda s: fish_hall(s, 16, "red_lacquer")), "junk": junk, "junk_pale": mirrored(lambda s: junk(s, "white_wool")), "shipyard": shipyard, "shipyard_red": mirrored(lambda s: shipyard(s, "red_lacquer")),
           "pier": pier, "pier_long": lambda s: pier(s, 22, False)}
    lands = {**{"harbor_" + n: dressed(old[n], WHITE) if "harbor_" + n in ON_WALL else footed(dressed(old[n], WHITE)) for n in SAME}, **new}
    return {n: stocked(d, "harbor", ("house", "market")) for n, d in lands.items()}


FLAT = {"quay_twins", "fish_hall", "fish_hall_red", "junk", "junk_pale", "shipyard", "shipyard_red", "pier", "pier_long"}
ON_WALL = {"harbor_city_gate": 6, "harbor_postern": 5, "harbor_watchtower": 6}
